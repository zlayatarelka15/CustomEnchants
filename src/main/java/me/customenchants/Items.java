package me.customenchants;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

/** Хранит уровни кастомных чар прямо в предмете и рисует их в описании. */
public final class Items {
    private final Plugin plugin;

    public Items(Plugin plugin) {
        this.plugin = plugin;
    }

    private NamespacedKey key(Enchant e) {
        return new NamespacedKey(plugin, e.id);
    }

    public int level(ItemStack item, Enchant e) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return 0;
        return item.getItemMeta().getPersistentDataContainer()
                .getOrDefault(key(e), PersistentDataType.INTEGER, 0);
    }

    public void set(ItemStack item, Enchant e, int level) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(key(e), PersistentDataType.INTEGER, level);

        List<Component> lore = new ArrayList<>();
        if (meta.lore() != null) lore.addAll(meta.lore());
        lore.removeIf(line -> {
            String text = PlainTextComponentSerializer.plainText().serialize(line);
            return text.equals(e.title) || text.startsWith(e.title + " ");
        });
        String name = e.maxLevel == 1 ? e.title : e.title + (level == 1 ? " I" : " II");
        lore.add(Component.text(name, NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(true);
        item.setItemMeta(meta);
    }
}
