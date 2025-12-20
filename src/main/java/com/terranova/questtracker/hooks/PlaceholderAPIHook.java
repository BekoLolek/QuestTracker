package com.terranova.questtracker.hooks;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.data.PlayerData;
import com.terranova.questtracker.leaderboard.LeaderboardManager;
import com.terranova.questtracker.leaderboard.MonthlyWinnersManager;
import com.terranova.questtracker.quests.Quest;
import com.terranova.questtracker.quests.QuestCategory;
import com.terranova.questtracker.quests.QuestProgress;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlaceholderAPIHook extends PlaceholderExpansion {

    private final QuestTracker plugin;

    // Pattern for leaderboard placeholders: top_<category>_<position>_<name|points>
    private static final Pattern TOP_PATTERN = Pattern.compile("top_(total|item|movement|combat)_(\\d+)_(name|points)");

    // Pattern for monthly winner placeholders: monthly_<category>_<position>_<name|points>
    private static final Pattern MONTHLY_PATTERN = Pattern.compile("monthly_(total|item|movement|combat)_(\\d+)_(name|points)");

    public PlaceholderAPIHook(QuestTracker plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "questtracker";
    }

    @Override
    public @NotNull String getAuthor() {
        return "TerraNova";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        // Check for leaderboard placeholders first (works without player)
        String leaderboardResult = handleLeaderboardPlaceholder(params);
        if (leaderboardResult != null) {
            return leaderboardResult;
        }

        // Check for monthly winner placeholders (works without player)
        String monthlyResult = handleMonthlyWinnerPlaceholder(params);
        if (monthlyResult != null) {
            return monthlyResult;
        }

        if (player == null || !player.isOnline()) {
            return null;
        }

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        return switch (params.toLowerCase()) {
            // === Total Statistics ===
            case "points" -> String.valueOf(data.getTotalPoints());
            case "completed" -> String.valueOf(data.getTotalQuestsCompleted());

            // === Category Points ===
            case "points_item" -> String.valueOf(data.getCategoryPoints(QuestCategory.ITEM));
            case "points_movement" -> String.valueOf(data.getCategoryPoints(QuestCategory.MOVEMENT));
            case "points_combat" -> String.valueOf(data.getCategoryPoints(QuestCategory.COMBAT));

            // === Active Quest Names ===
            case "active_item" -> getActiveQuestName(data, QuestCategory.ITEM);
            case "active_movement" -> getActiveQuestName(data, QuestCategory.MOVEMENT);
            case "active_combat" -> getActiveQuestName(data, QuestCategory.COMBAT);

            // === Progress Strings (current/target) ===
            case "progress_item" -> getProgressString(data, QuestCategory.ITEM);
            case "progress_movement" -> getProgressString(data, QuestCategory.MOVEMENT);
            case "progress_combat" -> getProgressString(data, QuestCategory.COMBAT);

            // === Percentage ===
            case "percent_item" -> getPercentString(data, QuestCategory.ITEM);
            case "percent_movement" -> getPercentString(data, QuestCategory.MOVEMENT);
            case "percent_combat" -> getPercentString(data, QuestCategory.COMBAT);

            // === Progress Bars ===
            case "bar_item" -> getProgressBar(data, QuestCategory.ITEM);
            case "bar_movement" -> getProgressBar(data, QuestCategory.MOVEMENT);
            case "bar_combat" -> getProgressBar(data, QuestCategory.COMBAT);

            // === Current Progress (just the number) ===
            case "current_item" -> getCurrentProgress(data, QuestCategory.ITEM);
            case "current_movement" -> getCurrentProgress(data, QuestCategory.MOVEMENT);
            case "current_combat" -> getCurrentProgress(data, QuestCategory.COMBAT);

            // === Target Amount (just the number) ===
            case "target_item" -> getTargetAmount(data, QuestCategory.ITEM);
            case "target_movement" -> getTargetAmount(data, QuestCategory.MOVEMENT);
            case "target_combat" -> getTargetAmount(data, QuestCategory.COMBAT);

            // === Quest Description/Task ===
            case "task_item" -> getTaskDescription(data, QuestCategory.ITEM);
            case "task_movement" -> getTaskDescription(data, QuestCategory.MOVEMENT);
            case "task_combat" -> getTaskDescription(data, QuestCategory.COMBAT);

            // === Rewards ===
            case "reward_item" -> getRewardString(data, QuestCategory.ITEM);
            case "reward_movement" -> getRewardString(data, QuestCategory.MOVEMENT);
            case "reward_combat" -> getRewardString(data, QuestCategory.COMBAT);

            // === Cooldowns ===
            case "cooldown_item" -> getCooldownString(data, QuestCategory.ITEM);
            case "cooldown_movement" -> getCooldownString(data, QuestCategory.MOVEMENT);
            case "cooldown_combat" -> getCooldownString(data, QuestCategory.COMBAT);

            // === Player Ranks ===
            case "rank_total" -> String.valueOf(plugin.getLeaderboardManager().getPlayerTotalRank(player.getUniqueId()));
            case "rank_item" -> String.valueOf(plugin.getLeaderboardManager().getPlayerCategoryRank(player.getUniqueId(), QuestCategory.ITEM));
            case "rank_movement" -> String.valueOf(plugin.getLeaderboardManager().getPlayerCategoryRank(player.getUniqueId(), QuestCategory.MOVEMENT));
            case "rank_combat" -> String.valueOf(plugin.getLeaderboardManager().getPlayerCategoryRank(player.getUniqueId(), QuestCategory.COMBAT));

            default -> null;
        };
    }

    /**
     * Handle leaderboard placeholders: top_<category>_<position>_<name|points>
     */
    private String handleLeaderboardPlaceholder(String params) {
        Matcher matcher = TOP_PATTERN.matcher(params.toLowerCase());
        if (!matcher.matches()) {
            return null;
        }

        String categoryStr = matcher.group(1);
        int position = Integer.parseInt(matcher.group(2));
        String field = matcher.group(3);

        if (position < 1 || position > 100) {
            return "Invalid";
        }

        QuestCategory category = switch (categoryStr) {
            case "total" -> null;
            case "item" -> QuestCategory.ITEM;
            case "movement" -> QuestCategory.MOVEMENT;
            case "combat" -> QuestCategory.COMBAT;
            default -> null;
        };

        // For "total", category is null which means total points
        if (categoryStr.equals("total")) {
            LeaderboardManager.LeaderboardEntry entry = plugin.getLeaderboardManager().getEntryAtPosition(null, position);
            if (entry == null) {
                return field.equals("name") ? "---" : "0";
            }
            return field.equals("name") ? entry.getPlayerName() : String.valueOf(entry.getPoints());
        }

        LeaderboardManager.LeaderboardEntry entry = plugin.getLeaderboardManager().getEntryAtPosition(category, position);
        if (entry == null) {
            return field.equals("name") ? "---" : "0";
        }
        return field.equals("name") ? entry.getPlayerName() : String.valueOf(entry.getPoints());
    }

    private String getActiveQuestName(PlayerData data, QuestCategory category) {
        QuestProgress progress = data.getActiveQuest(category);
        if (progress == null) return "None";

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        return quest != null ? quest.getName() : "Unknown";
    }

    private String getProgressString(PlayerData data, QuestCategory category) {
        QuestProgress progress = data.getActiveQuest(category);
        if (progress == null) return "N/A";

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null) return "N/A";

        return progress.getCurrentProgress() + "/" + quest.getTargetAmount();
    }

    private String getPercentString(PlayerData data, QuestCategory category) {
        QuestProgress progress = data.getActiveQuest(category);
        if (progress == null) return "0%";

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null) return "0%";

        return String.format("%.0f%%", progress.getProgressPercentage(quest));
    }

    private String getProgressBar(PlayerData data, QuestCategory category) {
        QuestProgress progress = data.getActiveQuest(category);
        if (progress == null) return "§7██████████";

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null) return "§7██████████";

        return progress.getProgressBar(quest, 10);
    }

    private String getCurrentProgress(PlayerData data, QuestCategory category) {
        QuestProgress progress = data.getActiveQuest(category);
        if (progress == null) return "0";

        return String.valueOf(progress.getCurrentProgress());
    }

    private String getTargetAmount(PlayerData data, QuestCategory category) {
        QuestProgress progress = data.getActiveQuest(category);
        if (progress == null) return "0";

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null) return "0";

        return String.valueOf(quest.getTargetAmount());
    }

    private String getTaskDescription(PlayerData data, QuestCategory category) {
        QuestProgress progress = data.getActiveQuest(category);
        if (progress == null) return "No active quest";

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null) return "No active quest";

        return quest.getDescription();
    }

    private String getRewardString(PlayerData data, QuestCategory category) {
        QuestProgress progress = data.getActiveQuest(category);
        if (progress == null) return "N/A";

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null) return "N/A";

        StringBuilder rewards = new StringBuilder();
        if (quest.getMoneyReward() > 0) {
            rewards.append("$").append(String.format("%.0f", quest.getMoneyReward()));
        }
        if (quest.getPointsReward() > 0) {
            if (!rewards.isEmpty()) rewards.append(" + ");
            rewards.append(quest.getPointsReward()).append(" pts");
        }

        return rewards.isEmpty() ? "None" : rewards.toString();
    }

    private String getCooldownString(PlayerData data, QuestCategory category) {
        if (!data.isOnAbandonCooldown(category)) {
            return "None";
        }
        return data.getFormattedCooldown(category);
    }

    /**
     * Handle monthly winner placeholders: monthly_<category>_<position>_<name|points>
     * Uses the previous month's data
     */
    private String handleMonthlyWinnerPlaceholder(String params) {
        Matcher matcher = MONTHLY_PATTERN.matcher(params.toLowerCase());
        if (!matcher.matches()) {
            return null;
        }

        String categoryStr = matcher.group(1);
        int position = Integer.parseInt(matcher.group(2));
        String field = matcher.group(3);

        if (position < 1 || position > 10) {
            return "Invalid";
        }

        MonthlyWinnersManager manager = plugin.getMonthlyWinnersManager();
        String monthKey = manager.getPreviousMonthKey();

        List<MonthlyWinnersManager.WinnerEntry> winners = manager.getMonthlyWinners(monthKey, categoryStr);

        if (position > winners.size()) {
            return field.equals("name") ? "---" : "0";
        }

        MonthlyWinnersManager.WinnerEntry entry = winners.get(position - 1);
        return field.equals("name") ? entry.getPlayerName() : String.valueOf(entry.getPoints());
    }
}
