package dev.bekololek.questtracker.discord;

import dev.bekololek.questtracker.Main;
import dev.bekololek.questtracker.leaderboard.LeaderboardManager;
import dev.bekololek.questtracker.quests.QuestCategory;
import org.bukkit.scheduler.BukkitRunnable;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class DiscordWebhookManager {

    private final Main plugin;
    private final WeeklySnapshotManager snapshotManager;
    private final HttpClient httpClient;

    private static final int TOP_ENTRIES = 5;
    private static final int GOLD_COLOR = 16766720; // #FFD700

    public DiscordWebhookManager(Main plugin, WeeklySnapshotManager snapshotManager) {
        this.plugin = plugin;
        this.snapshotManager = snapshotManager;
        this.httpClient = HttpClient.newHttpClient();

        if (isEnabled()) {
            scheduleWeeklyTask();
            plugin.getLogger().info("Discord webhook enabled - weekly posts scheduled for Sunday midnight.");
        }
    }

    public boolean isEnabled() {
        return plugin.getConfigManager().getConfig().getBoolean("discord.enabled", false);
    }

    public String getWebhookUrl() {
        return plugin.getConfigManager().getConfig().getString("discord.webhook-url", "");
    }

    public String getServerName() {
        return plugin.getConfigManager().getConfig().getString("discord.server-name", "Server");
    }

    private void scheduleWeeklyTask() {
        new BukkitRunnable() {
            private LocalDateTime lastSent = null;

            @Override
            public void run() {
                LocalDateTime now = LocalDateTime.now();
                if (now.getDayOfWeek() == DayOfWeek.SUNDAY && now.getHour() == 0) {
                    if (lastSent == null || lastSent.getDayOfYear() != now.getDayOfYear()
                            || lastSent.getYear() != now.getYear()) {
                        plugin.getLogger().info("Sending weekly Discord leaderboard...");
                        sendWeeklyLeaderboard();
                        lastSent = now;
                    }
                }
            }
        }.runTaskTimerAsynchronously(plugin, 20L * 60, 20L * 60);
    }

    public void sendWeeklyLeaderboard() {
        if (!isEnabled()) return;

        String webhookUrl = getWebhookUrl();
        if (webhookUrl.isEmpty() || webhookUrl.contains("YOUR_WEBHOOK")) {
            plugin.getLogger().warning("Discord webhook URL is not configured!");
            return;
        }

        plugin.getLeaderboardManager().refreshCache();

        String json = buildEmbedJson();
        sendWebhook(webhookUrl, json);
        snapshotManager.saveSnapshot();
    }

    private String buildEmbedJson() {
        String serverName = getServerName();
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));
        String timestamp = ZonedDateTime.now().format(DateTimeFormatter.ISO_INSTANT);

        String combatField = buildLeaderboardField("combat", QuestCategory.COMBAT);
        String itemField = buildLeaderboardField("item", QuestCategory.ITEM);
        String movementField = buildLeaderboardField("movement", QuestCategory.MOVEMENT);
        String totalField = buildLeaderboardField("total", null);

        return """
            {
              "embeds": [
                {
                  "title": "WEEKLY LEADERBOARD - %s",
                  "description": "Week of %s",
                  "color": %d,
                  "fields": [
                    {
                      "name": "COMBAT",
                      "value": %s,
                      "inline": true
                    },
                    {
                      "name": "ITEM",
                      "value": %s,
                      "inline": true
                    },
                    {
                      "name": "\\u200b",
                      "value": "\\u200b",
                      "inline": false
                    },
                    {
                      "name": "MOVEMENT",
                      "value": %s,
                      "inline": true
                    },
                    {
                      "name": "TOTAL",
                      "value": %s,
                      "inline": true
                    }
                  ],
                  "footer": {
                    "text": "+ Moved up  - Moved down  = No change  NEW New entry"
                  },
                  "timestamp": "%s"
                }
              ]
            }
            """.formatted(
                serverName.toUpperCase(), dateStr, GOLD_COLOR,
                combatField, itemField, movementField, totalField, timestamp
        );
    }

    private String buildLeaderboardField(String leaderboardType, QuestCategory category) {
        List<LeaderboardManager.LeaderboardEntry> entries;
        if (category == null) {
            entries = plugin.getLeaderboardManager().getTopTotal(TOP_ENTRIES);
        } else {
            entries = plugin.getLeaderboardManager().getTopCategory(category, TOP_ENTRIES);
        }

        if (entries.isEmpty()) return jsonString("```\\nNo data yet\\n```");

        StringBuilder sb = new StringBuilder();
        sb.append("```\\n");
        for (int i = 0; i < entries.size() && i < TOP_ENTRIES; i++) {
            LeaderboardManager.LeaderboardEntry entry = entries.get(i);
            int rank = i + 1;
            String name = truncateName(entry.getPlayerName(), 12);
            String points = String.valueOf(entry.getPoints());
            String change = snapshotManager.getRankChange(leaderboardType, entry.getPlayerId(), rank);
            sb.append(String.format("%d. %-12s %4s %s\\n", rank, name, points, change));
        }
        sb.append("```");
        return jsonString(sb.toString());
    }

    private String truncateName(String name, int maxLength) {
        if (name.length() <= maxLength) return name;
        return name.substring(0, maxLength - 1) + "~";
    }

    private String jsonString(String value) {
        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                + "\"";
    }

    private void sendWebhook(String webhookUrl, String json) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(response -> {
                        if (response.statusCode() >= 200 && response.statusCode() < 300) {
                            plugin.getLogger().info("Weekly leaderboard posted to Discord!");
                        } else {
                            plugin.getLogger().warning("Discord webhook failed: HTTP " + response.statusCode());
                        }
                    })
                    .exceptionally(e -> {
                        plugin.getLogger().severe("Failed to send Discord webhook: " + e.getMessage());
                        return null;
                    });
        } catch (Exception e) {
            plugin.getLogger().severe("Error sending Discord webhook: " + e.getMessage());
        }
    }

    public void sendTestPost() {
        sendWeeklyLeaderboard();
    }
}
