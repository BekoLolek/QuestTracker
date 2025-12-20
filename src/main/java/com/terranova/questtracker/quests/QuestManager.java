package com.terranova.questtracker.quests;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.config.ConfigManager;
import com.terranova.questtracker.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class QuestManager {

    private final QuestTracker plugin;
    private final Map<String, Quest> quests;
    private final Map<QuestCategory, Map<QuestDifficulty, List<Quest>>> questsByCategory;

    public QuestManager(QuestTracker plugin) {
        this.plugin = plugin;
        this.quests = new HashMap<>();
        this.questsByCategory = new EnumMap<>(QuestCategory.class);

        // Initialize category maps
        for (QuestCategory category : QuestCategory.values()) {
            Map<QuestDifficulty, List<Quest>> difficultyMap = new EnumMap<>(QuestDifficulty.class);
            for (QuestDifficulty difficulty : QuestDifficulty.values()) {
                difficultyMap.put(difficulty, new ArrayList<>());
            }
            questsByCategory.put(category, difficultyMap);
        }
    }

    public void loadQuests() {
        quests.clear();
        for (QuestCategory category : QuestCategory.values()) {
            for (QuestDifficulty difficulty : QuestDifficulty.values()) {
                questsByCategory.get(category).get(difficulty).clear();
            }
        }

        FileConfiguration config = plugin.getConfigManager().getQuestsConfig();
        ConfigurationSection questsSection = config.getConfigurationSection("quests");

        if (questsSection == null) {
            plugin.getLogger().warning("No quests found in quests.yml!");
            return;
        }

        for (String questId : questsSection.getKeys(false)) {
            ConfigurationSection questSection = questsSection.getConfigurationSection(questId);
            if (questSection == null) continue;

            try {
                Quest quest = loadQuest(questId, questSection);
                if (quest != null) {
                    quests.put(questId, quest);
                    questsByCategory.get(quest.getCategory())
                            .get(quest.getDifficulty())
                            .add(quest);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to load quest: " + questId);
                e.printStackTrace();
            }
        }

        plugin.getLogger().info("Loaded " + quests.size() + " quests!");
    }

    private Quest loadQuest(String id, ConfigurationSection section) {
        String name = section.getString("name", id);
        String description = section.getString("description", "No description");

        QuestCategory category = QuestCategory.fromString(section.getString("category"));
        QuestDifficulty difficulty = QuestDifficulty.fromString(section.getString("difficulty"));
        QuestType type = QuestType.fromString(section.getString("type"));

        if (category == null || difficulty == null || type == null) {
            plugin.getLogger().warning("Invalid category, difficulty, or type for quest: " + id);
            return null;
        }

        Quest quest = new Quest(id, name, description, category, difficulty, type);

        // Load type-specific data
        String target = section.getString("target");
        int amount = section.getInt("amount", 1);
        int timeLimit = section.getInt("time-limit", 0);

        quest.setTargetAmount(amount);
        quest.setTimeLimit(timeLimit);

        switch (type) {
            case COLLECT_ITEM -> {
                try {
                    Material material = Material.valueOf(target.toUpperCase());
                    quest.setTargetMaterial(material);
                } catch (Exception e) {
                    plugin.getLogger().warning("Invalid material for quest " + id + ": " + target);
                    return null;
                }
            }
            case KILL_MOB, KILL_BOSS -> {
                try {
                    EntityType entityType = EntityType.valueOf(target.toUpperCase());
                    quest.setTargetEntity(entityType);
                } catch (Exception e) {
                    plugin.getLogger().warning("Invalid entity type for quest " + id + ": " + target);
                    return null;
                }
            }
            case PARKOUR_TIME -> quest.setParkourCourse(target);
            case JUMP, RUN_DISTANCE, SWIM_DISTANCE, CROUCH_DISTANCE -> {
                // No target needed, just amount
            }
        }

        // Load display item
        String displayItemStr = section.getString("display-item");
        if (displayItemStr != null) {
            try {
                quest.setDisplayMaterial(Material.valueOf(displayItemStr.toUpperCase()));
            } catch (Exception e) {
                // Use default
            }
        }

        // Load rewards
        ConfigurationSection rewardsSection = section.getConfigurationSection("rewards");
        if (rewardsSection != null) {
            quest.setMoneyReward(rewardsSection.getDouble("money", 0));
            quest.setPointsReward(rewardsSection.getInt("points", 0));
            quest.setRewardCommands(rewardsSection.getStringList("commands"));
        }

        // Load lore
        quest.setLore(section.getStringList("lore"));

        return quest;
    }

    public Quest getQuest(String id) {
        return quests.get(id);
    }

    public Collection<Quest> getAllQuests() {
        return quests.values();
    }

    public List<Quest> getQuestsByCategory(QuestCategory category) {
        List<Quest> result = new ArrayList<>();
        for (QuestDifficulty difficulty : QuestDifficulty.values()) {
            result.addAll(questsByCategory.get(category).get(difficulty));
        }
        return result;
    }

    public List<Quest> getQuestsByCategoryAndDifficulty(QuestCategory category, QuestDifficulty difficulty) {
        return new ArrayList<>(questsByCategory.get(category).get(difficulty));
    }

    /**
     * Generate random available quests for a player in a category
     * One quest from each difficulty
     */
    public List<String> generateAvailableQuests(UUID playerId, QuestCategory category) {
        List<String> available = new ArrayList<>();
        Random random = new Random();

        for (QuestDifficulty difficulty : QuestDifficulty.values()) {
            List<Quest> questPool = questsByCategory.get(category).get(difficulty);
            if (!questPool.isEmpty()) {
                Quest selected = questPool.get(random.nextInt(questPool.size()));
                available.add(selected.getId());
            }
        }

        // Save to player data
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);
        data.setAvailableQuests(category, available);

        return available;
    }

    /**
     * Get available quests for a player, generating if needed
     */
    public List<Quest> getAvailableQuestsForPlayer(UUID playerId, QuestCategory category) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);
        List<String> availableIds = data.getAvailableQuests(category);

        // Generate if empty
        if (availableIds.isEmpty()) {
            availableIds = generateAvailableQuests(playerId, category);
        }

        return availableIds.stream()
                .map(this::getQuest)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * Accept a quest for a player
     */
    public boolean acceptQuest(Player player, Quest quest) {
        UUID playerId = player.getUniqueId();
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);

        // Check if on abandon cooldown
        if (data.isOnAbandonCooldown(quest.getCategory())) {
            String cooldown = data.getFormattedCooldown(quest.getCategory());
            player.sendMessage(plugin.getConfigManager().getMessage("on-cooldown")
                    .replace("%time%", cooldown));
            return false;
        }

        // Check if already has quest in this category
        if (data.hasActiveQuest(quest.getCategory())) {
            player.sendMessage(plugin.getConfigManager().getMessage("already-have-quest"));
            return false;
        }

        // Create progress and set active
        QuestProgress progress = new QuestProgress(playerId, quest.getId());
        data.setActiveQuest(quest.getCategory(), progress);

        // Initialize movement tracking if needed
        if (quest.getType() == QuestType.RUN_DISTANCE ||
            quest.getType() == QuestType.SWIM_DISTANCE ||
            quest.getType() == QuestType.CROUCH_DISTANCE) {
            data.setLastLocation(player.getLocation().getX(),
                    player.getLocation().getY(),
                    player.getLocation().getZ(),
                    player.getWorld().getName());
            data.setTrackingMovement(true);
        }

        // Send message
        String message = plugin.getConfigManager().getMessage("quest-accepted")
                .replace("%quest%", quest.getColoredName());
        player.sendMessage(message);

        // Play sound
        player.playSound(player.getLocation(),
                plugin.getConfigManager().getQuestAcceptSound(),
                1.0f, 1.0f);

        return true;
    }

    /**
     * Complete a quest for a player
     */
    public void completeQuest(Player player, Quest quest) {
        UUID playerId = player.getUniqueId();
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);

        // Remove active quest
        data.removeActiveQuest(quest.getCategory());
        data.addCompletedQuest(quest.getId());

        // Give rewards
        giveRewards(player, quest);

        // Add points to category (which also adds to total)
        data.addCategoryPoints(quest.getCategory(), quest.getPointsReward());

        // Generate new available quests for this category
        generateAvailableQuests(playerId, quest.getCategory());

        // Send message
        String message = plugin.getConfigManager().getMessage("quest-completed")
                .replace("%quest%", quest.getColoredName());
        player.sendMessage(message);

        // Play sound
        player.playSound(player.getLocation(),
                plugin.getConfigManager().getQuestCompleteSound(),
                1.0f, 1.0f);
    }

    /**
     * Abandon a quest for a player
     */
    public void abandonQuest(Player player, QuestCategory category) {
        UUID playerId = player.getUniqueId();
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);

        QuestProgress progress = data.getActiveQuest(category);
        if (progress == null) {
            player.sendMessage(plugin.getConfigManager().getMessage("no-active-quest"));
            return;
        }

        Quest quest = getQuest(progress.getQuestId());
        data.removeActiveQuest(category);

        // Reset movement tracking
        data.setTrackingMovement(false);

        // Set abandon cooldown (24 hours by default, configurable)
        long cooldownDuration = plugin.getConfigManager().getAbandonCooldown();
        long cooldownEnd = System.currentTimeMillis() + cooldownDuration;
        data.setAbandonCooldown(category, cooldownEnd);

        // Format cooldown for message
        long hours = cooldownDuration / (1000 * 60 * 60);

        // Send message
        String message = plugin.getConfigManager().getMessage("quest-abandoned")
                .replace("%quest%", quest != null ? quest.getColoredName() : progress.getQuestId());
        player.sendMessage(message);
        player.sendMessage(plugin.getConfigManager().getMessage("cooldown-applied")
                .replace("%time%", hours + "h")
                .replace("%category%", category.getDisplayName()));

        // Play sound
        player.playSound(player.getLocation(),
                plugin.getConfigManager().getQuestAbandonSound(),
                1.0f, 1.0f);
    }

    private void giveRewards(Player player, Quest quest) {
        // Give money via Vault (if available)
        if (quest.getMoneyReward() > 0) {
            if (plugin.hasEconomy()) {
                plugin.getVaultHook().depositMoney(player, quest.getMoneyReward());
                String message = plugin.getConfigManager().getMessageRaw("reward-money")
                        .replace("%amount%", String.format("%.2f", quest.getMoneyReward()));
                player.sendMessage(ConfigManager.colorize(message));
            }
            // If no economy, money rewards are silently skipped
        }

        // Show points message
        if (quest.getPointsReward() > 0) {
            String message = plugin.getConfigManager().getMessageRaw("reward-points")
                    .replace("%amount%", String.valueOf(quest.getPointsReward()));
            player.sendMessage(ConfigManager.colorize(message));
        }

        // Execute reward commands
        if (quest.getRewardCommands() != null) {
            for (String command : quest.getRewardCommands()) {
                String parsedCommand = command.replace("%player%", player.getName());
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsedCommand);
            }
        }
    }

    /**
     * Update quest progress and check completion
     */
    public void updateProgress(Player player, QuestCategory category, int amount) {
        UUID playerId = player.getUniqueId();
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);

        QuestProgress progress = data.getActiveQuest(category);
        if (progress == null) return;

        Quest quest = getQuest(progress.getQuestId());
        if (quest == null) return;

        progress.incrementProgress(amount);

        // Check completion
        if (progress.checkCompletion(quest)) {
            completeQuest(player, quest);
        } else {
            // Show progress message
            String message = plugin.getConfigManager().getMessage("quest-progress")
                    .replace("%current%", String.valueOf(progress.getCurrentProgress()))
                    .replace("%target%", String.valueOf(quest.getTargetAmount()))
                    .replace("%percent%", String.format("%.0f", progress.getProgressPercentage(quest)));
            player.sendMessage(message);
        }
    }

    /**
     * Check if a player has an active quest of a specific type
     */
    public boolean hasActiveQuestOfType(UUID playerId, QuestType type) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);

        for (QuestProgress progress : data.getActiveQuests().values()) {
            Quest quest = getQuest(progress.getQuestId());
            if (quest != null && quest.getType() == type) {
                return true;
            }
        }
        return false;
    }

    /**
     * Get active quest of a specific type
     */
    public QuestProgress getActiveQuestOfType(UUID playerId, QuestType type) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);

        for (QuestProgress progress : data.getActiveQuests().values()) {
            Quest quest = getQuest(progress.getQuestId());
            if (quest != null && quest.getType() == type) {
                return progress;
            }
        }
        return null;
    }
}
