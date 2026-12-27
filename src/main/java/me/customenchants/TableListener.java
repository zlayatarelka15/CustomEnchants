package me.customenchants;

import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.ThreadLocalRandom;

/** Стол зачарования и наковальня. */
public final class TableListener implements Listener {
    private final Plugin plugin;
    private final Items items;

    public TableListener(Plugin plugin, Items items) {
        this.plugin = plugin;
        this.items = items;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        var inventory = event.getInventory();
        double scale = Math.min(1.0, event.getExpLevelCost() / 30.0);

        // Ждём тик, чтобы сервер сначала наложил обычные чары
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            ItemStack item = inventory.getItem(0);
            if (item == null || item.getType().isAir()) return;
            boolean changed = false;

            for (Enchant e : Enchant.values()) {
                if (!e.fits(item.getType()) || !roll(e.id, scale)) continue;
                int level = 1;
                if (e.maxLevel > 1 && ThreadLocalRandom.current().nextDouble(100)
                        < plugin.getConfig().getDouble("level-two-chance")) {
                    level = 2;
                }
                items.set(item, e, level);
                changed = true;
            }

            // Повышенные уровни: только там, где уже выпал этот обычный чар
            for (Vanilla v : Vanilla.values()) {
                // Эффективность выше V из стола не выпадает
                if (v == Vanilla.EFFICIENCY || v.level(item) == 0 || !roll(v.id, scale)) continue;
                int level = v.maxLevel;
                v.apply(item, level);
                changed = true;
            }

            if (changed) inventory.setItem(0, item);
        });
    }

    private boolean roll(String id, double scale) {
        return ThreadLocalRandom.current().nextDouble(100)
                < plugin.getConfig().getDouble("table-chance." + id) * scale;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAnvil(PrepareAnvilEvent event) {
        AnvilInventory inv = event.getInventory();
        // Убираем "Слишком дорого!": клиент пишет это начиная с 40 уровней
        inv.setMaximumRepairCost(10000);
        merge(event, inv);
        ItemStack result = event.getResult();
        if (result != null && !result.getType().isAir() && inv.getRepairCost() > 39) {
            inv.setRepairCost(39);
        }
    }

    private void merge(PrepareAnvilEvent event, AnvilInventory inv) {
        ItemStack left = inv.getItem(0);
        ItemStack right = inv.getItem(1);
        if (left == null || right == null || left.getAmount() != 1) return;
        boolean book = right.getType() == Material.ENCHANTED_BOOK;
        if (!book && right.getType() != left.getType()) return;

        ItemStack vanilla = event.getResult();
        boolean hasVanilla = vanilla != null && !vanilla.getType().isAir();
        ItemStack result = hasVanilla ? vanilla.clone() : left.clone();
        boolean changed = false;

        for (Enchant e : Enchant.values()) {
            int a = items.level(left, e);
            int b = items.level(right, e);
            if ((a == 0 && b == 0) || !e.fits(left.getType())) continue;
            int level = a == b ? Math.min(e.maxLevel, a + 1) : Math.max(a, b);
            if (level != a) changed = true;
            items.set(result, e, level);
        }

        // Два одинаковых уровня дают следующий; обычная наковальня высокие уровни обрезает
        for (Vanilla v : Vanilla.values()) {
            int a = v.level(left);
            int b = v.level(right);
            if ((a == 0 && b == 0) || !v.fits(left)) continue;
            int level = a == b ? Math.min(v.maxLevel, a + 1) : Math.max(a, b);
            level = Math.max(level, a);
            if (level <= v.type.getMaxLevel()) continue;
            if (v.level(result) != level) v.apply(result, level);
            if (level != a) changed = true;
        }

        if (!changed && !hasVanilla) return;
        event.setResult(result);
        if (!hasVanilla) inv.setRepairCost(10);
    }
}
