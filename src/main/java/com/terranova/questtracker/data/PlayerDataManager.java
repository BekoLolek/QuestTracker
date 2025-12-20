package com.terranova.questtracker.data;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.quests.QuestCategory;
import com.terranova.questtracker.quests.QuestProgress;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class PlayerDataManager {

    private final QuestTracker plugin;
    private final Map<UUID, PlayerData> playerDataMap;
    private final File dataFolder;

    public PlayerDataManager(QuestTracker plugin) {
        this.plugin = plugin;
        this.playerDataMap = new HashMap<>();
        this.dataFolder = new File(plugin.getDataFolder(), "playerdata");

        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }

        // Start auto-save task
        startAutoSave();
    }

    private void startAutoSave() {
        int interval = plugin.getConfigManager().getSaveInterval() * 60 * 20; // Convert minutes to ticks
        new BukkitRunnable() {
            @Override
            public void run() {
                saveAllData();
            }
        }.runTaskTimerAsynchronously(plugin, interval, interval);
    }

    public PlayerData getPlayerData(UUID playerId) {
        if (!playerDataMap.containsKey(playerId)) {
            loadPlayerData(playerId);
        }
        return playerDataMap.get(playerId);
    }

    public void loadPlayerData(UUID playerId) {
        File playerFile = new File(dataFolder, playerId.toString() + ".yml");
        PlayerData data = new PlayerData(playerId);

        if (playerFile.exists()) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(playerFile);

            // Load statistics
            data.setTotalQuestsCompleted(config.getInt("statistics.quests-completed", 0));
            data.setTotalPoints(config.getInt("statistics.total-points", 0));

            // Load category points
            ConfigurationSection categoryPointsSection = config.getConfigurationSection("statistics.category-points");
            if (categoryPointsSection != null) {
                for (String categoryName : categoryPointsSection.getKeys(false)) {
                    QuestCategory category = QuestCategory.fromString(categoryName);
                    if (category != null) {
                        int points = categoryPointsSection.getInt(categoryName, 0);
                        data.setCategoryPoints(category, points);
                    }
                }
            }

            // Load completed quests
            List<String> completedList = config.getStringList("completed-quests");
            data.setCompletedQuests(new HashSet<>(completedList));

            // Load available quests per category
            ConfigurationSection availableSection = config.getConfigurationSection("available-quests");
            if (availableSection != null) {
                for (String categoryName : availableSection.getKeys(false)) {
                    QuestCategory category = QuestCategory.fromString(categoryName);
                    if (category != null) {
                        List<String> questIds = availableSection.getStringList(categoryName);
                        data.setAvailableQuests(category, questIds);
                    }
                }
            }

            // Load active quests
            ConfigurationSection activeSection = config.getConfigurationSection("active-quests");
            if (activeSection != null) {
                for (String categoryName : activeSection.getKeys(false)) {
                    QuestCategory category = QuestCategory.fromString(categoryName);
                    if (category != null) {
                        ConfigurationSection questSection = activeSection.getConfigurationSection(categoryName);
                        if (questSection != null) {
                            String questId = questSection.getString("quest-id");
                            int progress = questSection.getInt("progress", 0);
                            long startTime = questSection.getLong("start-time", System.currentTimeMillis());
                            boolean completed = questSection.getBoolean("completed", false);

                            QuestProgress questProgress = new QuestProgress(playerId, questId, progress, startTime, completed);
                            data.setActiveQuest(category, questProgress);
                        }
                    }
                }
            }

            // Load abandon cooldowns
            ConfigurationSection cooldownSection = config.getConfigurationSection("abandon-cooldowns");
            if (cooldownSection != null) {
                for (String categoryName : cooldownSection.getKeys(false)) {
                    QuestCategory category = QuestCategory.fromString(categoryName);
                    if (category != null) {
                        long cooldownEnd = cooldownSection.getLong(categoryName, 0);
                        if (cooldownEnd > System.currentTimeMillis()) {
                            data.setAbandonCooldown(category, cooldownEnd);
                        }
                    }
                }
            }
        }

        playerDataMap.put(playerId, data);
    }

    public void savePlayerData(UUID playerId) {
        PlayerData data = playerDataMap.get(playerId);
        if (data == null) return;

        File playerFile = new File(dataFolder, playerId.toString() + ".yml");
        YamlConfiguration config = new YamlConfiguration();

        // Save statistics
        config.set("statistics.quests-completed", data.getTotalQuestsCompleted());
        config.set("statistics.total-points", data.getTotalPoints());

        // Save category points
        for (QuestCategory category : QuestCategory.values()) {
            config.set("statistics.category-points." + category.name(), data.getCategoryPoints(category));
        }

        // Save completed quests
        config.set("completed-quests", new ArrayList<>(data.getCompletedQuests()));

        // Save available quests
        for (QuestCategory category : QuestCategory.values()) {
            List<String> available = data.getAvailableQuests(category);
            config.set("available-quests." + category.name(), available);
        }

        // Save active quests
        for (Map.Entry<QuestCategory, QuestProgress> entry : data.getActiveQuests().entrySet()) {
            QuestCategory category = entry.getKey();
            QuestProgress progress = entry.getValue();

            String path = "active-quests." + category.name();
            config.set(path + ".quest-id", progress.getQuestId());
            config.set(path + ".progress", progress.getCurrentProgress());
            config.set(path + ".start-time", progress.getStartTime());
            config.set(path + ".completed", progress.isCompleted());
        }

        // Save abandon cooldowns
        for (Map.Entry<QuestCategory, Long> entry : data.getAllAbandonCooldowns().entrySet()) {
            if (entry.getValue() > System.currentTimeMillis()) {
                config.set("abandon-cooldowns." + entry.getKey().name(), entry.getValue());
            }
        }

        try {
            config.save(playerFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save player data for " + playerId);
            e.printStackTrace();
        }
    }

    public void saveAllData() {
        for (UUID playerId : playerDataMap.keySet()) {
            savePlayerData(playerId);
        }
        if (plugin.getConfigManager().isDebugMode()) {
            plugin.getLogger().info("Saved all player data (" + playerDataMap.size() + " players)");
        }
    }

    public void unloadPlayerData(UUID playerId) {
        savePlayerData(playerId);
        playerDataMap.remove(playerId);
    }

    public boolean isPlayerLoaded(UUID playerId) {
        return playerDataMap.containsKey(playerId);
    }

    public Collection<PlayerData> getAllLoadedData() {
        return playerDataMap.values();
    }

    /**
     * Get all player data files for leaderboard calculations
     * This loads data from disk for offline players
     */
    public List<LeaderboardEntry> getLeaderboardData(QuestCategory category) {
        List<LeaderboardEntry> entries = new ArrayList<>();

        // Add loaded players
        for (PlayerData data : playerDataMap.values()) {
            int points = category == null ? data.getTotalPoints() : data.getCategoryPoints(category);
            entries.add(new LeaderboardEntry(data.getPlayerId(), points));
        }

        // Load data from files for offline players
        File[] files = dataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                try {
                    UUID playerId = UUID.fromString(file.getName().replace(".yml", ""));

                    // Skip if already loaded
                    if (playerDataMap.containsKey(playerId)) continue;

                    YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
                    int points;
                    if (category == null) {
                        points = config.getInt("statistics.total-points", 0);
                    } else {
                        points = config.getInt("statistics.category-points." + category.name(), 0);
                    }

                    entries.add(new LeaderboardEntry(playerId, points));
                } catch (IllegalArgumentException ignored) {
                    // Invalid UUID filename, skip
                }
            }
        }

        // Sort by points descending
        entries.sort((a, b) -> Integer.compare(b.getPoints(), a.getPoints()));

        return entries;
    }

    /**
     * Simple data class for leaderboard entries
     */
    public static class LeaderboardEntry {
        private final UUID playerId;
        private final int points;

        public LeaderboardEntry(UUID playerId, int points) {
            this.playerId = playerId;
            this.points = points;
        }

        public UUID getPlayerId() {
            return playerId;
        }

        public int getPoints() {
            return points;
        }
    }
}
