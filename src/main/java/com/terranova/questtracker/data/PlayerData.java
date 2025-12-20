package com.terranova.questtracker.data;

import com.terranova.questtracker.quests.QuestCategory;
import com.terranova.questtracker.quests.QuestProgress;

import java.util.*;

public class PlayerData {

    private final UUID playerId;

    // Active quests - one per category
    private final Map<QuestCategory, QuestProgress> activeQuests;

    // Completed quest IDs
    private final Set<String> completedQuests;

    // Available quests per category (the 3 shown in menu)
    private final Map<QuestCategory, List<String>> availableQuests;

    // Statistics - total
    private int totalQuestsCompleted;
    private int totalPoints;

    // Statistics - per category points
    private final Map<QuestCategory, Integer> categoryPoints;

    // Abandon cooldowns - timestamp when cooldown expires
    private final Map<QuestCategory, Long> abandonCooldowns;

    // Tracking for movement quests
    private double lastX;
    private double lastY;
    private double lastZ;
    private String lastWorld;
    private boolean trackingMovement;

    public PlayerData(UUID playerId) {
        this.playerId = playerId;
        this.activeQuests = new EnumMap<>(QuestCategory.class);
        this.completedQuests = new HashSet<>();
        this.availableQuests = new EnumMap<>(QuestCategory.class);
        this.categoryPoints = new EnumMap<>(QuestCategory.class);
        this.abandonCooldowns = new EnumMap<>(QuestCategory.class);
        this.totalQuestsCompleted = 0;
        this.totalPoints = 0;
        this.trackingMovement = false;

        // Initialize maps for each category
        for (QuestCategory category : QuestCategory.values()) {
            availableQuests.put(category, new ArrayList<>());
            categoryPoints.put(category, 0);
        }
    }

    public UUID getPlayerId() {
        return playerId;
    }

    // Active Quest Methods
    public QuestProgress getActiveQuest(QuestCategory category) {
        return activeQuests.get(category);
    }

    public void setActiveQuest(QuestCategory category, QuestProgress progress) {
        activeQuests.put(category, progress);
    }

    public void removeActiveQuest(QuestCategory category) {
        activeQuests.remove(category);
    }

    public boolean hasActiveQuest(QuestCategory category) {
        return activeQuests.containsKey(category);
    }

    public Map<QuestCategory, QuestProgress> getActiveQuests() {
        return new EnumMap<>(activeQuests);
    }

    // Completed Quest Methods
    public Set<String> getCompletedQuests() {
        return new HashSet<>(completedQuests);
    }

    public void addCompletedQuest(String questId) {
        completedQuests.add(questId);
        totalQuestsCompleted++;
    }

    public boolean hasCompletedQuest(String questId) {
        return completedQuests.contains(questId);
    }

    public void setCompletedQuests(Set<String> quests) {
        completedQuests.clear();
        completedQuests.addAll(quests);
    }

    // Available Quests Methods
    public List<String> getAvailableQuests(QuestCategory category) {
        return new ArrayList<>(availableQuests.getOrDefault(category, new ArrayList<>()));
    }

    public void setAvailableQuests(QuestCategory category, List<String> questIds) {
        availableQuests.put(category, new ArrayList<>(questIds));
    }

    public void clearAvailableQuests(QuestCategory category) {
        availableQuests.put(category, new ArrayList<>());
    }

    // Total Statistics Methods
    public int getTotalQuestsCompleted() {
        return totalQuestsCompleted;
    }

    public void setTotalQuestsCompleted(int total) {
        this.totalQuestsCompleted = total;
    }

    public int getTotalPoints() {
        return totalPoints;
    }

    public void setTotalPoints(int points) {
        this.totalPoints = points;
    }

    public void addPoints(int points) {
        this.totalPoints += points;
    }

    // Category Points Methods
    public int getCategoryPoints(QuestCategory category) {
        return categoryPoints.getOrDefault(category, 0);
    }

    public void setCategoryPoints(QuestCategory category, int points) {
        categoryPoints.put(category, points);
    }

    public void addCategoryPoints(QuestCategory category, int points) {
        int current = categoryPoints.getOrDefault(category, 0);
        categoryPoints.put(category, current + points);
        // Also add to total
        this.totalPoints += points;
    }

    public Map<QuestCategory, Integer> getAllCategoryPoints() {
        return new EnumMap<>(categoryPoints);
    }

    // Abandon Cooldown Methods
    public void setAbandonCooldown(QuestCategory category, long cooldownEndTime) {
        abandonCooldowns.put(category, cooldownEndTime);
    }

    public long getAbandonCooldownEnd(QuestCategory category) {
        return abandonCooldowns.getOrDefault(category, 0L);
    }

    public boolean isOnAbandonCooldown(QuestCategory category) {
        long cooldownEnd = abandonCooldowns.getOrDefault(category, 0L);
        return System.currentTimeMillis() < cooldownEnd;
    }

    public long getRemainingCooldown(QuestCategory category) {
        long cooldownEnd = abandonCooldowns.getOrDefault(category, 0L);
        long remaining = cooldownEnd - System.currentTimeMillis();
        return Math.max(0, remaining);
    }

    public String getFormattedCooldown(QuestCategory category) {
        long remaining = getRemainingCooldown(category);
        if (remaining <= 0) return null;

        long hours = remaining / (1000 * 60 * 60);
        long minutes = (remaining % (1000 * 60 * 60)) / (1000 * 60);
        long seconds = (remaining % (1000 * 60)) / 1000;

        if (hours > 0) {
            return String.format("%dh %dm %ds", hours, minutes, seconds);
        } else if (minutes > 0) {
            return String.format("%dm %ds", minutes, seconds);
        } else {
            return String.format("%ds", seconds);
        }
    }

    public void clearAbandonCooldown(QuestCategory category) {
        abandonCooldowns.remove(category);
    }

    public Map<QuestCategory, Long> getAllAbandonCooldowns() {
        return new EnumMap<>(abandonCooldowns);
    }

    // Movement Tracking Methods
    public void setLastLocation(double x, double y, double z, String world) {
        this.lastX = x;
        this.lastY = y;
        this.lastZ = z;
        this.lastWorld = world;
    }

    public double getLastX() {
        return lastX;
    }

    public double getLastY() {
        return lastY;
    }

    public double getLastZ() {
        return lastZ;
    }

    public String getLastWorld() {
        return lastWorld;
    }

    public boolean isTrackingMovement() {
        return trackingMovement;
    }

    public void setTrackingMovement(boolean tracking) {
        this.trackingMovement = tracking;
    }

    public double calculateDistance(double newX, double newY, double newZ, String newWorld) {
        if (lastWorld == null || !lastWorld.equals(newWorld)) {
            return 0;
        }
        double dx = newX - lastX;
        double dy = newY - lastY;
        double dz = newZ - lastZ;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
