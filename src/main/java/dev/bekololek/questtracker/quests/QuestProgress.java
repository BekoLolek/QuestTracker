package dev.bekololek.questtracker.quests;

import java.util.UUID;

public class QuestProgress {

    private final UUID playerId;
    private final String questId;
    private int currentProgress;
    private long startTime;
    private boolean completed;

    public QuestProgress(UUID playerId, String questId) {
        this.playerId = playerId;
        this.questId = questId;
        this.currentProgress = 0;
        this.startTime = System.currentTimeMillis();
        this.completed = false;
    }

    public QuestProgress(UUID playerId, String questId, int currentProgress, long startTime, boolean completed) {
        this.playerId = playerId;
        this.questId = questId;
        this.currentProgress = currentProgress;
        this.startTime = startTime;
        this.completed = completed;
    }

    public UUID getPlayerId() { return playerId; }
    public String getQuestId() { return questId; }
    public int getCurrentProgress() { return currentProgress; }
    public void setCurrentProgress(int currentProgress) { this.currentProgress = currentProgress; }
    public long getStartTime() { return startTime; }
    public void setStartTime(long startTime) { this.startTime = startTime; }
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public void incrementProgress() {
        this.currentProgress++;
    }

    public void incrementProgress(int amount) {
        this.currentProgress += amount;
    }

    public boolean checkCompletion(Quest quest) {
        return currentProgress >= quest.getTargetAmount();
    }

    public double getProgressPercentage(Quest quest) {
        if (quest.getTargetAmount() == 0) return 100.0;
        return Math.min(100.0, (currentProgress * 100.0) / quest.getTargetAmount());
    }

    public String getProgressBar(Quest quest, int length) {
        double percentage = getProgressPercentage(quest);
        int filled = (int) ((percentage / 100.0) * length);
        int empty = length - filled;

        StringBuilder bar = new StringBuilder();
        bar.append("\u00a7a");
        for (int i = 0; i < filled; i++) bar.append("\u2588");
        bar.append("\u00a77");
        for (int i = 0; i < empty; i++) bar.append("\u2588");
        return bar.toString();
    }
}
