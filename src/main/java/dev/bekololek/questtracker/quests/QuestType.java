package dev.bekololek.questtracker.quests;

public enum QuestType {
    // Item quests
    COLLECT_ITEM(QuestCategory.ITEM, "Harvest items by breaking blocks"),

    // Movement quests
    JUMP(QuestCategory.MOVEMENT, "Jump a number of times"),
    RUN_DISTANCE(QuestCategory.MOVEMENT, "Run a certain distance"),
    SWIM_DISTANCE(QuestCategory.MOVEMENT, "Swim a certain distance"),
    CROUCH_DISTANCE(QuestCategory.MOVEMENT, "Crouch walk a certain distance"),

    // Combat quests
    KILL_MOB(QuestCategory.COMBAT, "Kill a specific mob type"),
    KILL_BOSS(QuestCategory.COMBAT, "Kill a boss mob");

    private final QuestCategory category;
    private final String description;

    QuestType(QuestCategory category, String description) {
        this.category = category;
        this.description = description;
    }

    public QuestCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public static QuestType fromString(String name) {
        if (name == null) return null;
        for (QuestType type : values()) {
            if (type.name().equalsIgnoreCase(name)) {
                return type;
            }
        }
        return null;
    }
}
