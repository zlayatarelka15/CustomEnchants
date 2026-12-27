package me.customenchants;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.List;

public final class CustomEnchants extends JavaPlugin {
    private Items items;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        items = new Items(this);
        var manager = getServer().getPluginManager();
        manager.registerEvents(new ToolListener(items), this);
        manager.registerEvents(new SwordListener(this, items), this);
        manager.registerEvents(new TableListener(this, items), this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) return false;
        String action = args[0].toLowerCase();

        if (action.equals("list")) {
            for (Enchant e : Enchant.values()) {
                sender.sendMessage(e.id + " - " + e.title + " (макс. " + e.maxLevel + ")");
            }
            return true;
        }

        if (action.equals("max")) {
            if (!(sender instanceof Player player)) return false;
            ItemStack item = player.getInventory().getItemInMainHand();
            if (item.getType().isAir()) {
                sender.sendMessage("Возьми инструмент в руку");
                return true;
            }
            for (Vanilla v : Vanilla.values()) {
                if (v.fits(item)) v.apply(item, v.maxLevel);
            }
            sender.sendMessage("Выданы максимальные уровни");
            return true;
        }

        // /ce ench <efficiency|unbreaking|protection> <уровень>
        if (action.equals("ench")) {
            if (!(sender instanceof Player player) || args.length < 3) return false;
            Vanilla v = Vanilla.byId(args[1]);
            ItemStack item = player.getInventory().getItemInMainHand();
            if (v == null || item.getType().isAir() || !v.fits(item)) {
                sender.sendMessage("Этот чар нельзя наложить на предмет в руке");
                return true;
            }
            int level;
            try {
                level = Integer.parseInt(args[2]);
            } catch (NumberFormatException ex) {
                return false;
            }
            level = Math.max(1, Math.min(v.maxLevel, level));
            v.apply(item, level);
            sender.sendMessage("Готово: " + v.id + " " + level);
            return true;
        }

        if ((!action.equals("add") && !action.equals("book")) || args.length < 2) return false;
        Enchant e = Enchant.byId(args[1]);
        if (e == null) {
            sender.sendMessage("Нет такого чара, смотри /ce list");
            return true;
        }
        int level = 1;
        if (args.length > 2) {
            try {
                level = Integer.parseInt(args[2]);
            } catch (NumberFormatException ex) {
                return false;
            }
        }
        level = Math.max(1, Math.min(e.maxLevel, level));

        Player target = args.length > 3 ? getServer().getPlayerExact(args[3])
                : sender instanceof Player p ? p : null;
        if (target == null) {
            sender.sendMessage("Игрок не найден");
            return true;
        }

        if (action.equals("book")) {
            ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
            items.set(book, e, level);
            target.getInventory().addItem(book).values()
                    .forEach(rest -> target.getWorld().dropItem(target.getLocation(), rest));
        } else {
            ItemStack item = target.getInventory().getItemInMainHand();
            if (item.getType().isAir() || !e.fits(item.getType())) {
                sender.sendMessage("Этот чар нельзя наложить на предмет в руке");
                return true;
            }
            items.set(item, e, level);
        }
        sender.sendMessage("Готово: " + e.title + " " + level);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("list", "add", "book", "ench", "max").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("add") || args[0].equalsIgnoreCase("book"))) {
            return Arrays.stream(Enchant.values()).map(e -> e.id)
                    .filter(s -> s.startsWith(args[1].toLowerCase())).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("ench")) {
            return Arrays.stream(Vanilla.values()).map(v -> v.id)
                    .filter(s -> s.startsWith(args[1].toLowerCase())).toList();
        }
        return null;
    }
}
