package com.terranova.questtracker.quests;

import java.util.UUID;

public class QuestProgress {

    private final UUID playerId;
    private final String questId;
    private int currentProgress;
    private long startTime;
    private boolean completed;

    // For parkour quests - track the best time
    private long parkourStartTime;
    private int bestParkourTime; // in milliseconds

    public QuestProgress(UUID playerId, String questId) {
        this.playerId = playerId;
        this.questId = questId;
        this.currentProgress = 0;
        this.startTime = System.currentTimeMillis();
        this.completed = false;
        this.parkourStartTime = 0;
        this.bestParkourTime = Integer.MAX_VALUE;
    }

    public QuestProgress(UUID playerId, String questId, int currentProgress, long startTime, boolean completed) {
        this.playerId = playerId;
        this.questId = questId;
        this.currentProgress = currentProgress;
        this.startTime = startTime;
        this.completed = completed;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getQuestId() {
        return questId;
    }

    public int getCurrentProgress() {
        return currentProgress;
    }

    public void setCurrentProgress(int currentProgress) {
        this.currentProgress = currentProgress;
    }

    public void incrementProgress() {
        this.currentProgress++;
    }

    public void incrementProgress(int amount) {
        this.currentProgress += amount;
    }

    public long getStartTime() {
        return startTime;
    }

    public void setStartTime(long startTime) {
        this.startTime = startTime;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public long getParkourStartTime() {
        return parkourStartTime;
    }

    public void setParkourStartTime(long parkourStartTime) {
        this.parkourStartTime = parkourStartTime;
    }

    public int getBestParkourTime() {
        return bestParkourTime;
    }

    public void setBestParkourTime(int bestParkourTime) {
        this.bestParkourTime = bestParkourTime;
    }

    public boolean checkCompletion(Quest quest) {
        if (quest.getType() == QuestType.PARKOUR_TIME) {
            // For parkour, completion is handled separately when finishing the course
            return completed;
        }
        return currentProgress >= quest.getTargetAmount();
    }

    public double getProgressPercentage(Quest quest) {
        if (quest.getType() == QuestType.PARKOUR_TIME) {
            return completed ? 100.0 : 0.0;
        }
        if (quest.getTargetAmount() == 0) return 100.0;
        return Math.min(100.0, (currentProgress * 100.0) / quest.getTargetAmount());
    }

    public String getProgressBar(Quest quest, int length) {
        double percentage = getProgressPercentage(quest);
        int filled = (int) ((percentage / 100.0) * length);
        int empty = length - filled;

        StringBuilder bar = new StringBuilder();
        bar.append("§a");
        for (int i = 0; i < filled; i++) {
            bar.append("█");
        }
        bar.append("§7");
        for (int i = 0; i < empty; i++) {
            bar.append("█");
        }
        return bar.toString();
    }
}
