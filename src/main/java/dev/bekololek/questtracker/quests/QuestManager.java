package dev.bekololek.questtracker.quests;

import com.terranova.versionadapter.api.Materials;
import dev.bekololek.questtracker.Main;
import dev.bekololek.questtracker.config.ConfigManager;
import dev.bekololek.questtracker.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class QuestManager {

    private final Main plugin;
    private final Map<String, Quest> quests;
    private final Map<QuestCategory, Map<QuestDifficulty, List<Quest>>> questsByCategory;

    public QuestManager(Main plugin) {
        this.plugin = plugin;
        this.quests = new HashMap<>();
        this.questsByCategory = new EnumMap<>(QuestCategory.class);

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

        String target = section.getString("target");
        int amount = section.getInt("amount", 1);
        quest.setTargetAmount(amount);

        switch (type) {
            case COLLECT_ITEM -> {
                // Use VersionAdapter for material lookup
                Material material = Materials.get(target);
                if (material == null) {
                    plugin.getLogger().warning("Invalid material for quest " + id + ": " + target);
                    return null;
                }
                quest.setTargetMaterial(material);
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
            case JUMP, RUN_DISTANCE, SWIM_DISTANCE, CROUCH_DISTANCE -> {
                // No target needed, just amount
            }
        }

        // Load display item using VersionAdapter
        String displayItemStr = section.getString("display-item");
        if (displayItemStr != null) {
            Material displayMat = Materials.get(displayItemStr);
            if (displayMat != null) {
                quest.setDisplayMaterial(displayMat);
            }
        }

        // Load rewards
        ConfigurationSection rewardsSection = section.getConfigurationSection("rewards");
        if (rewardsSection != null) {
            quest.setMoneyReward(rewardsSection.getDouble("money", 0));
            quest.setPointsReward(rewardsSection.getInt("points", 0));
            quest.setRewardCommands(rewardsSection.getStringList("commands"));
        }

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

    /** Generate random available quests for a player in a category (one per difficulty). */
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

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);
        data.setAvailableQuests(category, available);

        return available;
    }

    /** Get available quests for a player, generating if needed. */
    public List<Quest> getAvailableQuestsForPlayer(UUID playerId, QuestCategory category) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);
        List<String> availableIds = data.getAvailableQuests(category);

        if (availableIds.isEmpty()) {
            availableIds = generateAvailableQuests(playerId, category);
        }

        return availableIds.stream()
                .map(this::getQuest)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /** Accept a quest for a player. */
    public boolean acceptQuest(Player player, Quest quest) {
        UUID playerId = player.getUniqueId();
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);

        if (data.isOnAbandonCooldown(quest.getCategory())) {
            String cooldown = data.getFormattedCooldown(quest.getCategory());
            player.sendMessage(plugin.getConfigManager().getMessage("on-cooldown")
                    .replace("%time%", cooldown));
            return false;
        }

        if (data.hasActiveQuest(quest.getCategory())) {
            player.sendMessage(plugin.getConfigManager().getMessage("already-have-quest"));
            return false;
        }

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

        String message = plugin.getConfigManager().getMessage("quest-accepted")
                .replace("%quest%", quest.getColoredName());
        player.sendMessage(message);

        player.playSound(player.getLocation(),
                plugin.getConfigManager().getQuestAcceptSound(),
                1.0f, 1.0f);

        return true;
    }

    /** Complete a quest for a player. */
    public void completeQuest(Player player, Quest quest) {
        UUID playerId = player.getUniqueId();
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);

        data.removeActiveQuest(quest.getCategory());
        data.addCompletedQuest(quest.getId());

        giveRewards(player, quest);

        data.addCategoryPoints(quest.getCategory(), quest.getPointsReward());

        // Track stats
        plugin.getStatsManager().recordQuestComplete(player, quest);

        generateAvailableQuests(playerId, quest.getCategory());

        String message = plugin.getConfigManager().getMessage("quest-completed")
                .replace("%quest%", quest.getColoredName());
        player.sendMessage(message);

        player.playSound(player.getLocation(),
                plugin.getConfigManager().getQuestCompleteSound(),
                1.0f, 1.0f);
    }

    /** Abandon a quest for a player. */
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
        data.setTrackingMovement(false);

        long cooldownDuration = plugin.getConfigManager().getAbandonCooldown();
        long cooldownEnd = System.currentTimeMillis() + cooldownDuration;
        data.setAbandonCooldown(category, cooldownEnd);

        long hours = cooldownDuration / (1000 * 60 * 60);

        // Track stats
        plugin.getStatsManager().recordQuestAbandon(player);

        String message = plugin.getConfigManager().getMessage("quest-abandoned")
                .replace("%quest%", quest != null ? quest.getColoredName() : progress.getQuestId());
        player.sendMessage(message);
        player.sendMessage(plugin.getConfigManager().getMessage("cooldown-applied")
                .replace("%time%", hours + "h")
                .replace("%category%", category.getDisplayName()));

        player.playSound(player.getLocation(),
                plugin.getConfigManager().getQuestAbandonSound(),
                1.0f, 1.0f);
    }

    private void giveRewards(Player player, Quest quest) {
        if (quest.getMoneyReward() > 0) {
            if (plugin.hasEconomy()) {
                plugin.getVaultHook().depositMoney(player, quest.getMoneyReward());
                String message = plugin.getConfigManager().getMessageRaw("reward-money")
                        .replace("%amount%", String.format("%.2f", quest.getMoneyReward()));
                player.sendMessage(ConfigManager.colorize(message));
            }
        }

        if (quest.getPointsReward() > 0) {
            String message = plugin.getConfigManager().getMessageRaw("reward-points")
                    .replace("%amount%", String.valueOf(quest.getPointsReward()));
            player.sendMessage(ConfigManager.colorize(message));
        }

        executeRewardCommands(player, quest);
    }

    /**
     * Run the quest's reward commands from the server console. Supports vanilla and
     * other-plugin commands. Each line may use built-in placeholders (see
     * {@link #applyRewardPlaceholders}) plus any PlaceholderAPI placeholder when that
     * plugin is installed. A leading slash is optional and stripped automatically.
     */
    private void executeRewardCommands(Player player, Quest quest) {
        List<String> commands = quest.getRewardCommands();
        if (commands == null || commands.isEmpty()) return;

        // Console dispatch must happen on the main thread.
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(plugin, () -> runRewardCommands(player, quest, commands));
        } else {
            runRewardCommands(player, quest, commands);
        }
    }

    private void runRewardCommands(Player player, Quest quest, List<String> commands) {
        for (String raw : commands) {
            if (raw == null || raw.isBlank()) continue;

            String command = applyRewardPlaceholders(raw.trim(), player, quest);

            // PlaceholderAPI resolves anything our built-in placeholders didn't.
            if (plugin.hasPlaceholderAPI()) {
                command = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, command);
            }

            // dispatchCommand expects no leading slash.
            if (command.startsWith("/")) {
                command = command.substring(1);
            }
            if (command.isBlank()) continue;

            try {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to run reward command for quest '"
                        + quest.getId() + "': " + command);
                e.printStackTrace();
            }
        }
    }

    /** Replace the built-in reward placeholders that don't depend on PlaceholderAPI. */
    private String applyRewardPlaceholders(String command, Player player, Quest quest) {
        return command
                .replace("%player%", player.getName())
                .replace("%player_name%", player.getName())
                .replace("%player_uuid%", player.getUniqueId().toString())
                .replace("%quest%", quest.getName())
                .replace("%quest_id%", quest.getId())
                .replace("%category%", quest.getCategory().getDisplayName())
                .replace("%difficulty%", quest.getDifficulty().getDisplayName())
                .replace("%points%", String.valueOf(quest.getPointsReward()))
                .replace("%money%", String.format("%.2f", quest.getMoneyReward()));
    }

    /** Update quest progress and check completion. */
    public void updateProgress(Player player, QuestCategory category, int amount) {
        UUID playerId = player.getUniqueId();
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);

        QuestProgress progress = data.getActiveQuest(category);
        if (progress == null) return;

        Quest quest = getQuest(progress.getQuestId());
        if (quest == null) return;

        progress.incrementProgress(amount);

        if (progress.checkCompletion(quest)) {
            completeQuest(player, quest);
        } else {
            String message = plugin.getConfigManager().getMessage("quest-progress")
                    .replace("%current%", String.valueOf(progress.getCurrentProgress()))
                    .replace("%target%", String.valueOf(quest.getTargetAmount()))
                    .replace("%percent%", String.format("%.0f", progress.getProgressPercentage(quest)));
            player.sendMessage(message);
        }
    }

    /** Check if a player has an active quest of a specific type. */
    public boolean hasActiveQuestOfType(UUID playerId, QuestType type) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);
        for (QuestProgress progress : data.getActiveQuests().values()) {
            Quest quest = getQuest(progress.getQuestId());
            if (quest != null && quest.getType() == type) return true;
        }
        return false;
    }

    /** Get active quest of a specific type. */
    public QuestProgress getActiveQuestOfType(UUID playerId, QuestType type) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(playerId);
        for (QuestProgress progress : data.getActiveQuests().values()) {
            Quest quest = getQuest(progress.getQuestId());
            if (quest != null && quest.getType() == type) return progress;
        }
        return null;
    }
}
