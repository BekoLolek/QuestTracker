package dev.bekololek.questtracker.stats;

import dev.bekololek.questtracker.Main;
import dev.bekololek.questtracker.data.PlayerData;
import dev.bekololek.questtracker.leaderboard.LeaderboardManager;
import dev.bekololek.questtracker.leaderboard.MonthlyWinnersManager;
import dev.bekololek.questtracker.managers.StatsManager;
import dev.bekololek.questtracker.quests.Quest;
import dev.bekololek.questtracker.quests.QuestCategory;
import dev.bekololek.questtracker.quests.QuestProgress;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class QuestTrackerExpansion extends PlaceholderExpansion {

    private final Main plugin;
    private final StatsManager statsManager;

    // Pattern for leaderboard placeholders: top_<category>_<position>_<name|points>
    private static final Pattern TOP_PATTERN = Pattern.compile("top_(total|item|movement|combat)_(\\d+)_(name|points)");

    // Pattern for monthly winner placeholders: monthly_<category>_<position>_<name|points>
    private static final Pattern MONTHLY_PATTERN = Pattern.compile("monthly_(total|item|movement|combat)_(\\d+)_(name|points)");

    public QuestTrackerExpansion(Main plugin, StatsManager statsManager) {
        this.plugin = plugin;
        this.statsManager = statsManager;
    }

    @Override public @NotNull String getIdentifier() { return "questtracker"; }
    @Override public @NotNull String getAuthor()     { return "Lolek"; }
    @Override public @NotNull String getVersion()    { return plugin.getDescription().getVersion(); }
    @Override public boolean persist()               { return true; }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {

        // ── BekoLolek standard stat_ / global_ / top_ / topvalue_ placeholders ──

        // %questtracker_stat_<name>%
        if (params.startsWith("stat_") && player != null) {
            String statName = params.substring(5);
            return String.valueOf(statsManager.getPlayerStat(player.getUniqueId(), statName));
        }

        // %questtracker_global_<name>%
        if (params.startsWith("global_")) {
            String statName = params.substring(7);
            return String.valueOf(statsManager.getGlobalStat(statName));
        }

        // %questtracker_top_<name>_<pos>%  -- returns player name
        if (params.startsWith("top_") && !params.startsWith("topvalue_")) {
            // First try the BekoLolek standard top_ pattern (stat leaderboard)
            String statResult = parseStatLeaderboardEntry(params.substring(4), false);
            if (statResult != null) return statResult;

            // Then try the quest-specific leaderboard pattern: top_<category>_<pos>_<name|points>
            String lbResult = handleLeaderboardPlaceholder(params);
            if (lbResult != null) return lbResult;

            return null;
        }

        // %questtracker_topvalue_<name>_<pos>%  -- returns value
        if (params.startsWith("topvalue_")) {
            return parseStatLeaderboardEntry(params.substring(9), true);
        }

        // ── Quest-specific leaderboard placeholders ────────────────────────────

        // Monthly winner placeholders (works without player)
        String monthlyResult = handleMonthlyWinnerPlaceholder(params);
        if (monthlyResult != null) return monthlyResult;

        // ── Player-specific placeholders (require online player) ───────────────

        if (player == null || !player.isOnline()) return null;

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

    // ── BekoLolek standard stat leaderboard parsing ────────────────────────────

    private String parseStatLeaderboardEntry(String rest, boolean valueOnly) {
        // rest = "quests_completed_1" — last segment after last _ is position
        int lastUnderscore = rest.lastIndexOf('_');
        if (lastUnderscore < 0) return null;
        String statName = rest.substring(0, lastUnderscore);
        int position;
        try { position = Integer.parseInt(rest.substring(lastUnderscore + 1)); }
        catch (NumberFormatException e) { return null; }
        if (position < 1) return null;

        // Check if this is a valid stat leaderboard key
        if (!StatsManager.leaderboardStats().contains(statName)) return null;

        List<Map.Entry<String, Number>> top = statsManager.getTopPlayers(statName, position);
        if (position > top.size()) return valueOnly ? "0" : "-";
        Map.Entry<String, Number> entry = top.get(position - 1);
        if (valueOnly) {
            Number val = entry.getValue();
            if (val instanceof Double d) return String.format("%.2f", d);
            return String.valueOf(val);
        }
        return entry.getKey();
    }

    // ── Quest leaderboard placeholders ─────────────────────────────────────────

    /**
     * Handle leaderboard placeholders: top_<category>_<position>_<name|points>
     */
    private String handleLeaderboardPlaceholder(String params) {
        Matcher matcher = TOP_PATTERN.matcher(params.toLowerCase());
        if (!matcher.matches()) return null;

        String categoryStr = matcher.group(1);
        int position = Integer.parseInt(matcher.group(2));
        String field = matcher.group(3);

        if (position < 1 || position > 100) return "Invalid";

        QuestCategory category = switch (categoryStr) {
            case "item" -> QuestCategory.ITEM;
            case "movement" -> QuestCategory.MOVEMENT;
            case "combat" -> QuestCategory.COMBAT;
            default -> null;
        };

        LeaderboardManager.LeaderboardEntry entry = plugin.getLeaderboardManager().getEntryAtPosition(category, position);
        if (entry == null) return field.equals("name") ? "---" : "0";
        return field.equals("name") ? entry.getPlayerName() : String.valueOf(entry.getPoints());
    }

    // ── Monthly winner placeholders ────────────────────────────────────────────

    /**
     * Handle monthly winner placeholders: monthly_<category>_<position>_<name|points>
     * Uses the previous month's data.
     */
    private String handleMonthlyWinnerPlaceholder(String params) {
        Matcher matcher = MONTHLY_PATTERN.matcher(params.toLowerCase());
        if (!matcher.matches()) return null;

        String categoryStr = matcher.group(1);
        int position = Integer.parseInt(matcher.group(2));
        String field = matcher.group(3);

        if (position < 1 || position > 10) return "Invalid";

        MonthlyWinnersManager manager = plugin.getMonthlyWinnersManager();
        String monthKey = manager.getPreviousMonthKey();

        List<MonthlyWinnersManager.WinnerEntry> winners = manager.getMonthlyWinners(monthKey, categoryStr);

        if (position > winners.size()) return field.equals("name") ? "---" : "0";

        MonthlyWinnersManager.WinnerEntry entry = winners.get(position - 1);
        return field.equals("name") ? entry.getPlayerName() : String.valueOf(entry.getPoints());
    }

    // ── Player-specific helper methods ─────────────────────────────────────────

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
        if (progress == null) return "\u00a77\u2588\u2588\u2588\u2588\u2588\u2588\u2588\u2588\u2588\u2588";

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null) return "\u00a77\u2588\u2588\u2588\u2588\u2588\u2588\u2588\u2588\u2588\u2588";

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
        if (!data.isOnAbandonCooldown(category)) return "None";
        return data.getFormattedCooldown(category);
    }
}
