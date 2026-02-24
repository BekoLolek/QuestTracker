package dev.bekololek.questtracker.quests;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.util.List;

public class Quest {

    private final String id;
    private final String name;
    private final String description;
    private final QuestCategory category;
    private final QuestDifficulty difficulty;
    private final QuestType type;

    // Task-specific data
    private Material targetMaterial;   // For COLLECT_ITEM
    private EntityType targetEntity;   // For KILL_MOB, KILL_BOSS
    private int targetAmount;          // Amount to collect, jumps, kills, etc.

    // Rewards
    private double moneyReward;
    private int pointsReward;
    private List<String> rewardCommands;

    // Display
    private Material displayMaterial;
    private List<String> lore;

    public Quest(String id, String name, String description, QuestCategory category,
                 QuestDifficulty difficulty, QuestType type) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.difficulty = difficulty;
        this.type = type;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public QuestCategory getCategory() { return category; }
    public QuestDifficulty getDifficulty() { return difficulty; }
    public QuestType getType() { return type; }
    public Material getTargetMaterial() { return targetMaterial; }
    public EntityType getTargetEntity() { return targetEntity; }
    public int getTargetAmount() { return targetAmount; }
    public double getMoneyReward() { return moneyReward; }
    public int getPointsReward() { return pointsReward; }
    public List<String> getRewardCommands() { return rewardCommands; }
    public List<String> getLore() { return lore; }

    public Material getDisplayMaterial() {
        return displayMaterial != null ? displayMaterial : category.getIcon();
    }

    public void setTargetMaterial(Material targetMaterial) { this.targetMaterial = targetMaterial; }
    public void setTargetEntity(EntityType targetEntity) { this.targetEntity = targetEntity; }
    public void setTargetAmount(int targetAmount) { this.targetAmount = targetAmount; }
    public void setMoneyReward(double moneyReward) { this.moneyReward = moneyReward; }
    public void setPointsReward(int pointsReward) { this.pointsReward = pointsReward; }
    public void setRewardCommands(List<String> rewardCommands) { this.rewardCommands = rewardCommands; }
    public void setDisplayMaterial(Material displayMaterial) { this.displayMaterial = displayMaterial; }
    public void setLore(List<String> lore) { this.lore = lore; }

    public String getColoredName() {
        return difficulty.getColor() + name;
    }

    public String getProgressDescription(int current) {
        return switch (type) {
            case COLLECT_ITEM -> "Harvest " + targetMaterial.name().toLowerCase().replace("_", " ") +
                    ": " + current + "/" + targetAmount;
            case JUMP -> "Jumps: " + current + "/" + targetAmount;
            case RUN_DISTANCE -> "Distance run: " + current + "/" + targetAmount + " blocks";
            case SWIM_DISTANCE -> "Distance swam: " + current + "/" + targetAmount + " blocks";
            case CROUCH_DISTANCE -> "Distance crouched: " + current + "/" + targetAmount + " blocks";
            case KILL_MOB, KILL_BOSS -> "Kill " + targetEntity.name().toLowerCase().replace("_", " ") +
                    ": " + current + "/" + targetAmount;
        };
    }

    @Override
    public String toString() {
        return "Quest{id='" + id + "', name='" + name + "', category=" + category +
                ", difficulty=" + difficulty + ", type=" + type + "}";
    }
}
