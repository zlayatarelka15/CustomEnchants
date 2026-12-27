package me.customenchants;

import org.bukkit.Material;

public enum Enchant {
    DRILL("drill", "Бур", 2),
    MAGNET("magnet", "Магнит", 1),
    VAMPIRISM("vampirism", "Вампиризм", 2),
    POISON("poison", "Яд", 2),
    LIGHTNING("lightning", "Молния", 1),
    EXPERIENCE("experience", "Опыт", 2),
    AUTOSMELT("autosmelt", "Автоплавка", 1);

    public final String id;
    public final String title;
    public final int maxLevel;

    Enchant(String id, String title, int maxLevel) {
        this.id = id;
        this.title = title;
        this.maxLevel = maxLevel;
    }

    /** Можно ли наложить чар на этот предмет (книга принимает всё). */
    public boolean fits(Material m) {
        if (m == Material.BOOK || m == Material.ENCHANTED_BOOK) return true;
        String n = m.name();
        boolean sword = n.endsWith("_SWORD");
        return switch (this) {
            case DRILL -> n.endsWith("_PICKAXE") || n.endsWith("_SHOVEL");
            case MAGNET -> sword || n.endsWith("_PICKAXE") || n.endsWith("_SHOVEL")
                    || n.endsWith("_AXE") || n.endsWith("_HOE");
            case AUTOSMELT -> n.endsWith("_PICKAXE") || n.endsWith("_SHOVEL") || n.endsWith("_AXE");
            default -> sword;
        };
    }

    public static Enchant byId(String id) {
        for (Enchant e : values()) {
            if (e.id.equalsIgnoreCase(id)) return e;
        }
        return null;
    }
}
