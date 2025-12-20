package com.terranova.questtracker.leaderboard;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.data.PlayerDataManager;
import com.terranova.questtracker.quests.QuestCategory;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class LeaderboardManager {

    private final QuestTracker plugin;

    // Cached leaderboards
    private List<LeaderboardEntry> totalLeaderboard;
    private final Map<QuestCategory, List<LeaderboardEntry>> categoryLeaderboards;

    // Cache update time
    private long lastCacheUpdate = 0;
    private static final long CACHE_DURATION = 60000; // 1 minute cache

    public LeaderboardManager(QuestTracker plugin) {
        this.plugin = plugin;
        this.categoryLeaderboards = new EnumMap<>(QuestCategory.class);
        this.totalLeaderboard = new ArrayList<>();

        for (QuestCategory category : QuestCategory.values()) {
            categoryLeaderboards.put(category, new ArrayList<>());
        }

        // Schedule periodic cache refresh
        new BukkitRunnable() {
            @Override
            public void run() {
                refreshCache();
            }
        }.runTaskTimerAsynchronously(plugin, 20L * 60, 20L * 60); // Refresh every minute
    }

    /**
     * Refresh all leaderboard caches
     */
    public void refreshCache() {
        // Update total leaderboard
        List<PlayerDataManager.LeaderboardEntry> totalData =
                plugin.getPlayerDataManager().getLeaderboardData(null);
        totalLeaderboard = convertEntries(totalData);

        // Update category leaderboards
        for (QuestCategory category : QuestCategory.values()) {
            List<PlayerDataManager.LeaderboardEntry> categoryData =
                    plugin.getPlayerDataManager().getLeaderboardData(category);
            categoryLeaderboards.put(category, convertEntries(categoryData));
        }

        lastCacheUpdate = System.currentTimeMillis();

        if (plugin.getConfigManager().isDebugMode()) {
            plugin.getLogger().info("Leaderboard cache refreshed");
        }
    }

    private List<LeaderboardEntry> convertEntries(List<PlayerDataManager.LeaderboardEntry> entries) {
        List<LeaderboardEntry> result = new ArrayList<>();
        for (PlayerDataManager.LeaderboardEntry entry : entries) {
            OfflinePlayer player = Bukkit.getOfflinePlayer(entry.getPlayerId());
            String name = player.getName() != null ? player.getName() : "Unknown";
            result.add(new LeaderboardEntry(entry.getPlayerId(), name, entry.getPoints()));
        }
        return result;
    }

    /**
     * Get the total points leaderboard
     */
    public List<LeaderboardEntry> getTotalLeaderboard() {
        checkCacheValidity();
        return new ArrayList<>(totalLeaderboard);
    }

    /**
     * Get a category-specific leaderboard
     */
    public List<LeaderboardEntry> getCategoryLeaderboard(QuestCategory category) {
        checkCacheValidity();
        return new ArrayList<>(categoryLeaderboards.getOrDefault(category, new ArrayList<>()));
    }

    /**
     * Get top N entries from total leaderboard
     */
    public List<LeaderboardEntry> getTopTotal(int limit) {
        List<LeaderboardEntry> leaderboard = getTotalLeaderboard();
        return leaderboard.subList(0, Math.min(limit, leaderboard.size()));
    }

    /**
     * Get top N entries from a category leaderboard
     */
    public List<LeaderboardEntry> getTopCategory(QuestCategory category, int limit) {
        List<LeaderboardEntry> leaderboard = getCategoryLeaderboard(category);
        return leaderboard.subList(0, Math.min(limit, leaderboard.size()));
    }

    /**
     * Get a player's rank in total leaderboard
     */
    public int getPlayerTotalRank(UUID playerId) {
        List<LeaderboardEntry> leaderboard = getTotalLeaderboard();
        for (int i = 0; i < leaderboard.size(); i++) {
            if (leaderboard.get(i).getPlayerId().equals(playerId)) {
                return i + 1;
            }
        }
        return -1;
    }

    /**
     * Get a player's rank in a category leaderboard
     */
    public int getPlayerCategoryRank(UUID playerId, QuestCategory category) {
        List<LeaderboardEntry> leaderboard = getCategoryLeaderboard(category);
        for (int i = 0; i < leaderboard.size(); i++) {
            if (leaderboard.get(i).getPlayerId().equals(playerId)) {
                return i + 1;
            }
        }
        return -1;
    }

    private void checkCacheValidity() {
        if (System.currentTimeMillis() - lastCacheUpdate > CACHE_DURATION) {
            refreshCache();
        }
    }

    /**
     * Display leaderboard to a player
     */
    public void displayLeaderboard(Player player, QuestCategory category, int page) {
        int perPage = 10;
        List<LeaderboardEntry> leaderboard = category == null ?
                getTotalLeaderboard() : getCategoryLeaderboard(category);

        int totalPages = (int) Math.ceil(leaderboard.size() / (double) perPage);
        if (totalPages == 0) totalPages = 1;
        page = Math.max(1, Math.min(page, totalPages));

        int startIndex = (page - 1) * perPage;
        int endIndex = Math.min(startIndex + perPage, leaderboard.size());

        String title = category == null ? "Total Points" : category.getDisplayName() + " Points";

        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "═══════════ " + ChatColor.YELLOW + title + " Leaderboard" +
                ChatColor.GOLD + " ═══════════");
        player.sendMessage(ChatColor.GRAY + "Page " + page + "/" + totalPages);
        player.sendMessage("");

        if (leaderboard.isEmpty()) {
            player.sendMessage(ChatColor.GRAY + "No entries yet!");
        } else {
            for (int i = startIndex; i < endIndex; i++) {
                LeaderboardEntry entry = leaderboard.get(i);
                int rank = i + 1;

                ChatColor rankColor = switch (rank) {
                    case 1 -> ChatColor.GOLD;
                    case 2 -> ChatColor.GRAY;
                    case 3 -> ChatColor.RED;
                    default -> ChatColor.WHITE;
                };

                String rankPrefix = switch (rank) {
                    case 1 -> "§6§l1st";
                    case 2 -> "§7§l2nd";
                    case 3 -> "§c§l3rd";
                    default -> rankColor + "#" + rank;
                };

                boolean isPlayer = entry.getPlayerId().equals(player.getUniqueId());
                String nameColor = isPlayer ? ChatColor.GREEN.toString() : ChatColor.WHITE.toString();

                player.sendMessage(rankPrefix + " " + nameColor + entry.getPlayerName() +
                        ChatColor.GRAY + " - " + ChatColor.AQUA + entry.getPoints() + " pts");
            }
        }

        // Show player's rank if not in top 10
        int playerRank = category == null ?
                getPlayerTotalRank(player.getUniqueId()) :
                getPlayerCategoryRank(player.getUniqueId(), category);

        if (playerRank > endIndex || playerRank == -1) {
            player.sendMessage("");
            if (playerRank > 0) {
                player.sendMessage(ChatColor.GRAY + "Your rank: " + ChatColor.GREEN + "#" + playerRank);
            }
        }

        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "════════════════════════════════════════");
    }

    /**
     * Get leaderboard entry at position (for placeholders)
     */
    public LeaderboardEntry getEntryAtPosition(QuestCategory category, int position) {
        List<LeaderboardEntry> leaderboard = category == null ?
                getTotalLeaderboard() : getCategoryLeaderboard(category);

        if (position < 1 || position > leaderboard.size()) {
            return null;
        }
        return leaderboard.get(position - 1);
    }

    /**
     * Leaderboard entry data class
     */
    public static class LeaderboardEntry {
        private final UUID playerId;
        private final String playerName;
        private final int points;

        public LeaderboardEntry(UUID playerId, String playerName, int points) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.points = points;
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
