package com.terranova.questtracker.leaderboard;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.quests.QuestCategory;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

public class MonthlyWinnersManager {

    private final QuestTracker plugin;
    private final File winnersFile;
    private YamlConfiguration winnersConfig;

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    public MonthlyWinnersManager(QuestTracker plugin) {
        this.plugin = plugin;
        this.winnersFile = new File(plugin.getDataFolder(), "monthly-winners.yml");
        loadWinnersFile();
        scheduleMonthlyTask();
    }

    private void loadWinnersFile() {
        if (!winnersFile.exists()) {
            try {
                winnersFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create monthly-winners.yml!");
                e.printStackTrace();
            }
        }
        winnersConfig = YamlConfiguration.loadConfiguration(winnersFile);
    }

    private void saveWinnersFile() {
        try {
            winnersConfig.save(winnersFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save monthly-winners.yml!");
            e.printStackTrace();
        }
    }

    /**
     * Schedule the monthly winner snapshot task
     * Runs at midnight on the last day of each month
     */
    private void scheduleMonthlyTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                checkAndRecordMonthlyWinners();
            }
        }.runTaskTimerAsynchronously(plugin, 20L * 60, 20L * 60); // Check every minute
    }

    private LocalDateTime lastCheck = null;

    /**
     * Check if it's time to record monthly winners
     */
    private void checkAndRecordMonthlyWinners() {
        LocalDateTime now = LocalDateTime.now();

        // Get the last day of the current month at 23:59
        LocalDateTime endOfMonth = now.with(TemporalAdjusters.lastDayOfMonth())
                .withHour(23).withMinute(59).withSecond(0);

        // Check if we're in the last minute of the month
        if (now.getMonthValue() != now.plusMinutes(1).getMonthValue()) {
            // We're in the last minute of the month
            String monthKey = now.format(MONTH_FORMAT);

            // Check if we already recorded this month
            if (!hasRecordedMonth(monthKey)) {
                plugin.getLogger().info("Recording monthly winners for " + monthKey);
                recordMonthlyWinners(monthKey);
            }
        }
    }

    /**
     * Check if a month has already been recorded
     */
    private boolean hasRecordedMonth(String monthKey) {
        return winnersConfig.contains(monthKey);
    }

    /**
     * Record the top 10 winners for all leaderboards
     */
    public void recordMonthlyWinners(String monthKey) {
        // Refresh leaderboard cache first
        plugin.getLeaderboardManager().refreshCache();

        // Record total leaderboard
        recordLeaderboard(monthKey, "total", plugin.getLeaderboardManager().getTopTotal(10));

        // Record category leaderboards
        for (QuestCategory category : QuestCategory.values()) {
            String categoryKey = category.name().toLowerCase();
            List<LeaderboardManager.LeaderboardEntry> top10 =
                    plugin.getLeaderboardManager().getTopCategory(category, 10);
            recordLeaderboard(monthKey, categoryKey, top10);
        }

        // Save timestamp
        winnersConfig.set(monthKey + ".recorded-at", System.currentTimeMillis());
        winnersConfig.set(monthKey + ".recorded-date", LocalDateTime.now().toString());

        saveWinnersFile();
        plugin.getLogger().info("Monthly winners recorded successfully for " + monthKey);
    }

    private void recordLeaderboard(String monthKey, String leaderboardType,
                                   List<LeaderboardManager.LeaderboardEntry> entries) {
        String basePath = monthKey + "." + leaderboardType;

        for (int i = 0; i < entries.size(); i++) {
            LeaderboardManager.LeaderboardEntry entry = entries.get(i);
            int rank = i + 1;

            winnersConfig.set(basePath + "." + rank + ".uuid", entry.getPlayerId().toString());
            winnersConfig.set(basePath + "." + rank + ".name", entry.getPlayerName());
            winnersConfig.set(basePath + "." + rank + ".points", entry.getPoints());
        }
    }

    /**
     * Get winners for a specific month and leaderboard type
     */
    public List<WinnerEntry> getMonthlyWinners(String monthKey, String leaderboardType) {
        List<WinnerEntry> winners = new ArrayList<>();
        String basePath = monthKey + "." + leaderboardType;

        ConfigurationSection section = winnersConfig.getConfigurationSection(basePath);
        if (section == null) return winners;

        for (String rankStr : section.getKeys(false)) {
            try {
                int rank = Integer.parseInt(rankStr);
                String uuidStr = section.getString(rankStr + ".uuid");
                String name = section.getString(rankStr + ".name");
                int points = section.getInt(rankStr + ".points");

                if (uuidStr != null && name != null) {
                    winners.add(new WinnerEntry(rank, UUID.fromString(uuidStr), name, points));
                }
            } catch (NumberFormatException ignored) {
                // Skip non-numeric keys like "recorded-at"
            }
        }

        winners.sort(Comparator.comparingInt(WinnerEntry::getRank));
        return winners;
    }

    /**
     * Get all recorded months
     */
    public List<String> getRecordedMonths() {
        List<String> months = new ArrayList<>();
        for (String key : winnersConfig.getKeys(false)) {
            if (key.matches("\\d{4}-\\d{2}")) {
                months.add(key);
            }
        }
        months.sort(Collections.reverseOrder()); // Most recent first
        return months;
    }

    /**
     * Get the previous month's key
     */
    public String getPreviousMonthKey() {
        return LocalDateTime.now().minusMonths(1).format(MONTH_FORMAT);
    }

    /**
     * Get the current month's key
     */
    public String getCurrentMonthKey() {
        return LocalDateTime.now().format(MONTH_FORMAT);
    }

    /**
     * Manually trigger winner recording (for admin use)
     */
    public void forceRecordCurrentMonth() {
        String monthKey = getCurrentMonthKey();
        recordMonthlyWinners(monthKey);
    }

    /**
     * Winner entry data class
     */
    public static class WinnerEntry {
        private final int rank;
        private final UUID playerId;
        private final String playerName;
        private final int points;

        public WinnerEntry(int rank, UUID playerId, String playerName, int points) {
            this.rank = rank;
            this.playerId = playerId;
            this.playerName = playerName;
            this.points = points;
        }

        public int getRank() {
            return rank;
        }

        public UUID getPlayerId() {
            return playerId;
        }

        public String getPlayerName() {
            return playerName;
        }

        public int getPoints() {
            return points;
        }
    }
}
