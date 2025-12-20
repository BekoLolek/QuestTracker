package com.terranova.questtracker.discord;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.leaderboard.LeaderboardManager;
import com.terranova.questtracker.quests.QuestCategory;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

public class WeeklySnapshotManager {

    private final QuestTracker plugin;
    private final File snapshotFile;
    private YamlConfiguration snapshotConfig;

    // Cached previous week data: leaderboardType -> (uuid -> SnapshotEntry)
    private final Map<String, Map<UUID, SnapshotEntry>> previousSnapshot = new HashMap<>();

    public WeeklySnapshotManager(QuestTracker plugin) {
        this.plugin = plugin;
        this.snapshotFile = new File(plugin.getDataFolder(), "weekly-snapshot.yml");
        loadSnapshot();
    }

    private void loadSnapshot() {
        if (!snapshotFile.exists()) {
            try {
                snapshotFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create weekly-snapshot.yml!");
                e.printStackTrace();
            }
        }
        snapshotConfig = YamlConfiguration.loadConfiguration(snapshotFile);

        // Load previous snapshot into memory
        loadLeaderboardSnapshot("total");
        for (QuestCategory category : QuestCategory.values()) {
            loadLeaderboardSnapshot(category.name().toLowerCase());
        }
    }

    private void loadLeaderboardSnapshot(String leaderboardType) {
        Map<UUID, SnapshotEntry> entries = new HashMap<>();
        ConfigurationSection section = snapshotConfig.getConfigurationSection(leaderboardType);

        if (section != null) {
            for (String uuidStr : section.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    String name = section.getString(uuidStr + ".name");
                    int points = section.getInt(uuidStr + ".points");
                    int rank = section.getInt(uuidStr + ".rank");

                    entries.put(uuid, new SnapshotEntry(uuid, name, points, rank));
                } catch (IllegalArgumentException ignored) {
                    // Skip invalid UUIDs (like metadata keys)
                }
            }
        }

        previousSnapshot.put(leaderboardType, entries);
    }

    public void saveSnapshot() {
        // Clear old data
        for (String key : snapshotConfig.getKeys(false)) {
            snapshotConfig.set(key, null);
        }

        // Save timestamp
        snapshotConfig.set("last-snapshot", LocalDateTime.now().toString());

        // Save total leaderboard
        saveLeaderboardSnapshot("total", plugin.getLeaderboardManager().getTopTotal(10));

        // Save category leaderboards
        for (QuestCategory category : QuestCategory.values()) {
            String key = category.name().toLowerCase();
            List<LeaderboardManager.LeaderboardEntry> top =
                    plugin.getLeaderboardManager().getTopCategory(category, 10);
            saveLeaderboardSnapshot(key, top);
        }

        try {
            snapshotConfig.save(snapshotFile);
            plugin.getLogger().info("Weekly snapshot saved successfully.");
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save weekly-snapshot.yml!");
            e.printStackTrace();
        }

        // Reload into memory for next week's comparison
        loadSnapshot();
    }

    private void saveLeaderboardSnapshot(String leaderboardType,
                                         List<LeaderboardManager.LeaderboardEntry> entries) {
        for (int i = 0; i < entries.size(); i++) {
            LeaderboardManager.LeaderboardEntry entry = entries.get(i);
            int rank = i + 1;
            String basePath = leaderboardType + "." + entry.getPlayerId().toString();

            snapshotConfig.set(basePath + ".name", entry.getPlayerName());
            snapshotConfig.set(basePath + ".points", entry.getPoints());
            snapshotConfig.set(basePath + ".rank", rank);
        }
    }

    /**
     * Get the rank change indicator for a player
     * Returns: "▲X" for moved up, "▼X" for moved down, "━" for no change, "🆕" for new
     */
    public String getRankChange(String leaderboardType, UUID playerId, int currentRank) {
        Map<UUID, SnapshotEntry> lastWeek = previousSnapshot.get(leaderboardType);

        if (lastWeek == null || lastWeek.isEmpty()) {
            return "🆕";
        }

        SnapshotEntry previousEntry = lastWeek.get(playerId);

        if (previousEntry == null) {
            return "🆕";
        }

        int previousRank = previousEntry.getRank();
        int change = previousRank - currentRank;

        if (change > 0) {
            return "▲" + change;
        } else if (change < 0) {
            return "▼" + Math.abs(change);
        } else {
            return "━";
        }
    }

    /**
     * Check if there's a previous snapshot available
     */
    public boolean hasPreviousSnapshot() {
        return snapshotConfig.contains("last-snapshot");
    }

    /**
     * Get the date of the last snapshot
     */
    public String getLastSnapshotDate() {
        return snapshotConfig.getString("last-snapshot", "Never");
    }

    /**
     * Snapshot entry data class
     */
    public static class SnapshotEntry {
        private final UUID playerId;
        private final String playerName;
        private final int points;
        private final int rank;

        public SnapshotEntry(UUID playerId, String playerName, int points, int rank) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.points = points;
            this.rank = rank;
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

        public int getRank() {
            return rank;
        }
    }
}
