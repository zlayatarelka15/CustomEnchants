package me.customenchants;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;

/** Обычные чары, для которых подняты максимальные уровни. */
public enum Vanilla {
    EFFICIENCY("efficiency", Enchantment.EFFICIENCY, 10),
    UNBREAKING("unbreaking", Enchantment.UNBREAKING, 4),
    PROTECTION("protection", Enchantment.PROTECTION, 5);

    public final String id;
    public final Enchantment type;
    public final int maxLevel;

    Vanilla(String id, Enchantment type, int maxLevel) {
        this.id = id;
        this.type = type;
        this.maxLevel = maxLevel;
    }

    public static Vanilla byId(String id) {
        for (Vanilla v : values()) {
            if (v.id.equalsIgnoreCase(id)) return v;
        }
        return null;
    }

    public int level(ItemStack item) {
        if (item.getItemMeta() instanceof EnchantmentStorageMeta meta) {
            return meta.getStoredEnchantLevel(type);
        }
        return item.getEnchantmentLevel(type);
    }

    /** Подходит ли предмет и нет ли на нём несовместимых чар. */
    public boolean fits(ItemStack item) {
        boolean book = item.getType() == Material.BOOK || item.getType() == Material.ENCHANTED_BOOK;
        if (!book && !type.canEnchantItem(item)) return false;
        var present = item.getItemMeta() instanceof EnchantmentStorageMeta meta
                ? meta.getStoredEnchants().keySet() : item.getEnchantments().keySet();
        return present.stream().noneMatch(o -> !o.equals(type) && type.conflictsWith(o));
    }

    public void apply(ItemStack item, int level) {
        if (item.getItemMeta() instanceof EnchantmentStorageMeta meta) {
            meta.addStoredEnchant(type, level, true);
            item.setItemMeta(meta);
        } else {
            item.addUnsafeEnchantment(type, level);
        }
    }
}
