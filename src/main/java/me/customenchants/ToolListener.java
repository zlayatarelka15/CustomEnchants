package me.customenchants;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.TileState;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;

/** Бур, магнит и автоплавка. */
public final class ToolListener implements Listener {
    private final Items items;
    private final Set<UUID> drilling = new HashSet<>();

    public ToolListener(Items items) {
        this.items = items;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();

        if (items.level(tool, Enchant.MAGNET) > 0 && event.getExpToDrop() > 0) {
            player.giveExp(event.getExpToDrop(), true);
            event.setExpToDrop(0);
        }

        int level = items.level(tool, Enchant.DRILL);
        // Shift отключает бур. drilling защищает от бесконечной цепочки.
        if (level == 0 || player.isSneaking() || drilling.contains(player.getUniqueId())) return;

        Block origin = event.getBlock();
        if (!suits(tool, origin)) return;
        BlockFace face = player.getTargetBlockFace(6);
        if (face == null) return;

        float hardness = origin.getType().getHardness();
        drilling.add(player.getUniqueId());
        try {
            // Бур I = 3x3x1, Бур II = 3x3x2 (вглубь от игрока)
            for (int i = 0; i < 9 * level; i++) {
                int a = i % 3 - 1;
                int b = i / 3 % 3 - 1;
                int depth = i / 9;
                if (a == 0 && b == 0 && depth == 0) continue;
                Block center = origin.getRelative(face.getOppositeFace(), depth);
                Block block = switch (face) {
                    case UP, DOWN -> center.getRelative(a, 0, b);
                    case NORTH, SOUTH -> center.getRelative(a, b, 0);
                    default -> center.getRelative(0, b, a);
                };
                // Инструмент мог сломаться по пути
                if (items.level(player.getInventory().getItemInMainHand(), Enchant.DRILL) == 0) return;
                float h = block.getType().getHardness();
                if (h < 0 || h > hardness + 3 || block.getState() instanceof TileState) continue;
                if (!suits(tool, block)) continue;
                // breakBlock уважает приваты, прочность, удачу и шёлковое касание
                player.breakBlock(block);
            }
        } finally {
            drilling.remove(player.getUniqueId());
        }
    }

    private boolean suits(ItemStack tool, Block block) {
        Material type = block.getType();
        if (type.isAir()) return false;
        if (tool.getType().name().endsWith("_PICKAXE")) {
            return Tag.MINEABLE_PICKAXE.isTagged(type) && block.isPreferredTool(tool);
        }
        return Tag.MINEABLE_SHOVEL.isTagged(type);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;
        ItemStack tool = player.getInventory().getItemInMainHand();

        // Сначала плавим, потом магнит забирает уже готовое. Шёлковое касание не плавим
        if (items.level(tool, Enchant.AUTOSMELT) > 0 && !tool.containsEnchantment(Enchantment.SILK_TOUCH)) {
            for (Item drop : event.getItems()) {
                ItemStack stack = drop.getItemStack();
                Material result = smelted(stack.getType());
                if (result != null) drop.setItemStack(new ItemStack(result, stack.getAmount()));
            }
        }

        if (items.level(tool, Enchant.MAGNET) == 0) return;

        Iterator<Item> it = event.getItems().iterator();
        while (it.hasNext()) {
            Item drop = it.next();
            var left = player.getInventory().addItem(drop.getItemStack());
            if (left.isEmpty()) {
                it.remove();
            } else {
                drop.setItemStack(left.values().iterator().next());
            }
        }
    }

    private Material smelted(Material type) {
        return switch (type) {
            case RAW_IRON -> Material.IRON_INGOT;
            case RAW_GOLD -> Material.GOLD_INGOT;
            case RAW_COPPER -> Material.COPPER_INGOT;
            case ANCIENT_DEBRIS -> Material.NETHERITE_SCRAP;
            case COBBLESTONE -> Material.STONE;
            case COBBLED_DEEPSLATE -> Material.DEEPSLATE;
            case SAND, RED_SAND -> Material.GLASS;
            default -> null;
        };
    }
}
