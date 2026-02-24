package dev.bekololek.questtracker.quests;

import org.bukkit.ChatColor;
import org.bukkit.Material;

public enum QuestCategory {
    ITEM("Item", Material.CHEST, ChatColor.GOLD),
    MOVEMENT("Movement", Material.LEATHER_BOOTS, ChatColor.AQUA),
    COMBAT("Combat", Material.IRON_SWORD, ChatColor.RED);

    private final String displayName;
    private final Material icon;
    private final ChatColor color;

    QuestCategory(String displayName, Material icon, ChatColor color) {
        this.displayName = displayName;
        this.icon = icon;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Material getIcon() {
        return icon;
    }

    public ChatColor getColor() {
        return color;
    }

    public String getColoredName() {
        return color + displayName;
    }

    public static QuestCategory fromString(String name) {
        if (name == null) return null;
        for (QuestCategory category : values()) {
            if (category.name().equalsIgnoreCase(name) || category.displayName.equalsIgnoreCase(name)) {
                return category;
            }
        }
        return null;
    }
}
