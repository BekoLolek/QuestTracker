package com.terranova.questtracker.quests;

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
    private Material targetMaterial; // For COLLECT_ITEM
    private EntityType targetEntity; // For KILL_MOB, KILL_BOSS
    private String parkourCourse; // For PARKOUR_TIME
    private int targetAmount; // Amount to collect, jumps, kills, etc.
    private int timeLimit; // In seconds, for parkour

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

    // Getters
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public QuestCategory getCategory() {
        return category;
    }

    public QuestDifficulty getDifficulty() {
        return difficulty;
    }

    public QuestType getType() {
        return type;
    }

    public Material getTargetMaterial() {
        return targetMaterial;
    }

    public EntityType getTargetEntity() {
        return targetEntity;
    }

    public String getParkourCourse() {
        return parkourCourse;
    }

    public int getTargetAmount() {
        return targetAmount;
    }

    public int getTimeLimit() {
        return timeLimit;
    }

    public double getMoneyReward() {
        return moneyReward;
    }

    public int getPointsReward() {
        return pointsReward;
    }

    public List<String> getRewardCommands() {
        return rewardCommands;
    }

    public Material getDisplayMaterial() {
        return displayMaterial != null ? displayMaterial : category.getIcon();
    }

    public List<String> getLore() {
        return lore;
    }

    // Setters
    public void setTargetMaterial(Material targetMaterial) {
        this.targetMaterial = targetMaterial;
    }

    public void setTargetEntity(EntityType targetEntity) {
        this.targetEntity = targetEntity;
    }

    public void setParkourCourse(String parkourCourse) {
        this.parkourCourse = parkourCourse;
    }

    public void setTargetAmount(int targetAmount) {
        this.targetAmount = targetAmount;
    }

    public void setTimeLimit(int timeLimit) {
        this.timeLimit = timeLimit;
    }

    public void setMoneyReward(double moneyReward) {
        this.moneyReward = moneyReward;
    }

    public void setPointsReward(int pointsReward) {
        this.pointsReward = pointsReward;
    }

    public void setRewardCommands(List<String> rewardCommands) {
        this.rewardCommands = rewardCommands;
    }

    public void setDisplayMaterial(Material displayMaterial) {
        this.displayMaterial = displayMaterial;
    }

    public void setLore(List<String> lore) {
        this.lore = lore;
    }

    public String getColoredName() {
        return difficulty.getColor() + name;
    }

    public String getProgressDescription(int current) {
        return switch (type) {
            case COLLECT_ITEM -> "Collect " + targetMaterial.name().toLowerCase().replace("_", " ") +
                    ": " + current + "/" + targetAmount;
            case JUMP -> "Jumps: " + current + "/" + targetAmount;
            case RUN_DISTANCE -> "Distance run: " + current + "/" + targetAmount + " blocks";
            case SWIM_DISTANCE -> "Distance swam: " + current + "/" + targetAmount + " blocks";
            case CROUCH_DISTANCE -> "Distance crouched: " + current + "/" + targetAmount + " blocks";
            case PARKOUR_TIME -> "Complete " + parkourCourse + " in under " + timeLimit + "s";
            case KILL_MOB, KILL_BOSS -> "Kill " + targetEntity.name().toLowerCase().replace("_", " ") +
                    ": " + current + "/" + targetAmount;
        };
    }

    @Override
    public String toString() {
        return "Quest{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", category=" + category +
                ", difficulty=" + difficulty +
                ", type=" + type +
                '}';
    }
}
