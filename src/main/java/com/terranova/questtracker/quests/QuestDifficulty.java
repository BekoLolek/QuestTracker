package com.terranova.questtracker.quests;

import org.bukkit.ChatColor;

public enum QuestDifficulty {
    EASY("Easy", ChatColor.GREEN, 1),
    MEDIUM("Medium", ChatColor.YELLOW, 2),
    HARD("Hard", ChatColor.RED, 3);

    private final String displayName;
    private final ChatColor color;
    private final int level;

    QuestDifficulty(String displayName, ChatColor color, int level) {
        this.displayName = displayName;
        this.color = color;
        this.level = level;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ChatColor getColor() {
        return color;
    }

    public int getLevel() {
        return level;
    }

    public String getColoredName() {
        return color + displayName;
    }

    public static QuestDifficulty fromString(String name) {
        for (QuestDifficulty difficulty : values()) {
            if (difficulty.name().equalsIgnoreCase(name) || difficulty.displayName.equalsIgnoreCase(name)) {
                return difficulty;
            }
        }
        return null;
    }

    public static QuestDifficulty fromLevel(int level) {
        for (QuestDifficulty difficulty : values()) {
            if (difficulty.level == level) {
                return difficulty;
            }
        }
        return null;
    }
}
