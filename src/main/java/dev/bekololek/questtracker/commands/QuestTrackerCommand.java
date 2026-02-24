package dev.bekololek.questtracker.commands;

import dev.bekololek.questtracker.Main;
import dev.bekololek.questtracker.config.ConfigManager;
import dev.bekololek.questtracker.data.PlayerData;
import dev.bekololek.questtracker.leaderboard.MonthlyWinnersManager;
import dev.bekololek.questtracker.managers.StatsManager;
import dev.bekololek.questtracker.quests.Quest;
import dev.bekololek.questtracker.quests.QuestCategory;
import dev.bekololek.questtracker.quests.QuestProgress;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class QuestTrackerCommand implements CommandExecutor, TabCompleter {

    private final Main plugin;

    public QuestTrackerCommand(Main plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (args.length == 0) {
            // Open quest menu
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
                return true;
            }

            if (!player.hasPermission("questtracker.use")) {
                player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                return true;
            }

            plugin.getGUIManager().openMainMenu(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "menu" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
                    return true;
                }

                if (!player.hasPermission("questtracker.use")) {
                    player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                    return true;
                }

                plugin.getGUIManager().openMainMenu(player);
            }

            case "progress", "status" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
                    return true;
                }

                if (!player.hasPermission("questtracker.use")) {
                    player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                    return true;
                }

                showProgress(player);
            }

            case "abandon" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
                    return true;
                }

                if (!player.hasPermission("questtracker.use")) {
                    player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                    return true;
                }

                if (!plugin.getConfigManager().allowAbandon()) {
                    player.sendMessage(plugin.getConfigManager().getPrefix() +
                            ChatColor.RED + "Quest abandoning is disabled!");
                    return true;
                }

                if (args.length < 2) {
                    player.sendMessage(plugin.getConfigManager().getPrefix() +
                            ChatColor.RED + "Usage: /" + label + " abandon <item|movement|combat>");
                    return true;
                }

                QuestCategory category = QuestCategory.fromString(args[1]);
                if (category == null) {
                    player.sendMessage(plugin.getConfigManager().getPrefix() +
                            ChatColor.RED + "Invalid category! Use: item, movement, or combat");
                    return true;
                }

                plugin.getQuestManager().abandonQuest(player, category);
            }

            case "stats", "points" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
                    return true;
                }

                if (!player.hasPermission("questtracker.stats")) {
                    player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                    return true;
                }

                if (args.length >= 2) {
                    String statsArg = args[1].toLowerCase();

                    // /questtracker stats top [stat] [page]
                    if (statsArg.equals("top")) {
                        handleStatsTop(player, args);
                        return true;
                    }

                    // /questtracker stats <player> — view another player's stats
                    if (!player.hasPermission("questtracker.stats.others")) {
                        player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                        return true;
                    }

                    Player target = plugin.getServer().getPlayer(args[1]);
                    if (target == null) {
                        player.sendMessage(plugin.getConfigManager().getPrefix() +
                                ChatColor.RED + "Player not found: " + args[1]);
                        return true;
                    }

                    showStatsFor(player, target);
                    return true;
                }

                showStats(player);
            }

            case "leaderboard", "lb", "top" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
                    return true;
                }

                if (!player.hasPermission("questtracker.use")) {
                    player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                    return true;
                }

                handleLeaderboardCommand(player, args);
            }

            case "reload" -> {
                if (!sender.hasPermission("questtracker.reload")) {
                    sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                    return true;
                }

                plugin.getConfigManager().reloadConfigs();
                plugin.getQuestManager().loadQuests();
                sender.sendMessage(plugin.getConfigManager().getMessage("config-reloaded"));
            }

            case "admin" -> {
                if (!sender.hasPermission("questtracker.admin")) {
                    sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                    return true;
                }

                if (args.length < 2) {
                    sendAdminHelp(sender, label);
                    return true;
                }

                handleAdminCommand(sender, label, Arrays.copyOfRange(args, 1, args.length));
            }

            case "help" -> sendHelp(sender, label);

            default -> {
                sender.sendMessage(plugin.getConfigManager().getPrefix() +
                        ChatColor.RED + "Unknown command. Use /" + label + " help for help.");
            }
        }

        return true;
    }

    // ── Progress ───────────────────────────────────────────────────────────────

    private void showProgress(Player player) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "=========== " + ChatColor.YELLOW + "Quest Progress" +
                ChatColor.GOLD + " ===========");
        player.sendMessage("");

        for (QuestCategory category : QuestCategory.values()) {
            QuestProgress progress = data.getActiveQuest(category);

            if (progress == null) {
                player.sendMessage(category.getColoredName() + ChatColor.GRAY + ": No active quest");
            } else {
                Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
                if (quest != null) {
                    player.sendMessage(category.getColoredName() + ChatColor.WHITE + ": " +
                            quest.getDifficulty().getColor() + quest.getName());
                    player.sendMessage(ChatColor.GRAY + "  " + progress.getProgressBar(quest, 15) +
                            ChatColor.GRAY + " " + progress.getCurrentProgress() + "/" + quest.getTargetAmount() +
                            " (" + String.format("%.0f", progress.getProgressPercentage(quest)) + "%)");
                }
            }
        }

        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "====================================");
    }

    // ── Stats ──────────────────────────────────────────────────────────────────

    private void showStats(Player player) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "=========== " + ChatColor.YELLOW + "Quest Stats" +
                ChatColor.GOLD + " ===========");
        player.sendMessage("");
        player.sendMessage(ChatColor.AQUA + "Total Points: " + ChatColor.WHITE + data.getTotalPoints());
        player.sendMessage(ChatColor.GREEN + "Quests Completed: " + ChatColor.WHITE + data.getTotalQuestsCompleted());
        player.sendMessage("");
        player.sendMessage(ChatColor.YELLOW + "Points by Category:");
        for (QuestCategory category : QuestCategory.values()) {
            int points = data.getCategoryPoints(category);
            player.sendMessage("  " + category.getColoredName() + ChatColor.GRAY + ": " +
                    ChatColor.WHITE + points + " pts");
        }
        player.sendMessage("");

        // Show StatsManager stats
        UUID uuid = player.getUniqueId();
        StatsManager sm = plugin.getStatsManager();
        player.sendMessage(ChatColor.YELLOW + "Additional Stats:");
        player.sendMessage("  " + ChatColor.GRAY + "Quests Abandoned: " + ChatColor.WHITE +
                sm.getPlayerStat(uuid, "quests_abandoned"));
        player.sendMessage("  " + ChatColor.GRAY + "Money Earned: " + ChatColor.GREEN + "$" +
                sm.getPlayerStat(uuid, "money_earned"));
        player.sendMessage("  " + ChatColor.GRAY + "Favorite Category: " + ChatColor.WHITE +
                sm.getPlayerStat(uuid, "favorite_category"));

        player.sendMessage("");
        player.sendMessage(ChatColor.GRAY + "Use " + ChatColor.YELLOW + "/quest leaderboard" +
                ChatColor.GRAY + " to view rankings!");
        player.sendMessage(ChatColor.GOLD + "====================================");
    }

    private void showStatsFor(Player viewer, Player target) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(target.getUniqueId());

        viewer.sendMessage("");
        viewer.sendMessage(ChatColor.GOLD + "=========== " + ChatColor.YELLOW + target.getName() + "'s Stats" +
                ChatColor.GOLD + " ===========");
        viewer.sendMessage("");
        viewer.sendMessage(ChatColor.AQUA + "Total Points: " + ChatColor.WHITE + data.getTotalPoints());
        viewer.sendMessage(ChatColor.GREEN + "Quests Completed: " + ChatColor.WHITE + data.getTotalQuestsCompleted());
        viewer.sendMessage("");
        viewer.sendMessage(ChatColor.YELLOW + "Points by Category:");
        for (QuestCategory category : QuestCategory.values()) {
            int points = data.getCategoryPoints(category);
            viewer.sendMessage("  " + category.getColoredName() + ChatColor.GRAY + ": " +
                    ChatColor.WHITE + points + " pts");
        }

        UUID uuid = target.getUniqueId();
        StatsManager sm = plugin.getStatsManager();
        viewer.sendMessage("");
        viewer.sendMessage(ChatColor.YELLOW + "Additional Stats:");
        viewer.sendMessage("  " + ChatColor.GRAY + "Quests Abandoned: " + ChatColor.WHITE +
                sm.getPlayerStat(uuid, "quests_abandoned"));
        viewer.sendMessage("  " + ChatColor.GRAY + "Money Earned: " + ChatColor.GREEN + "$" +
                sm.getPlayerStat(uuid, "money_earned"));
        viewer.sendMessage("  " + ChatColor.GRAY + "Favorite Category: " + ChatColor.WHITE +
                sm.getPlayerStat(uuid, "favorite_category"));

        viewer.sendMessage("");
        viewer.sendMessage(ChatColor.GOLD + "====================================");
    }

    // ── Stats Top ──────────────────────────────────────────────────────────────

    private void handleStatsTop(Player player, String[] args) {
        // /questtracker stats top [stat]
        String statName = "total_points";
        if (args.length >= 3) {
            statName = args[2].toLowerCase();
        }

        if (!StatsManager.leaderboardStats().contains(statName)) {
            player.sendMessage(plugin.getConfigManager().getPrefix() +
                    ChatColor.RED + "Invalid stat! Available: " +
                    String.join(", ", StatsManager.leaderboardStats()));
            return;
        }

        String label = StatsManager.statLabel(statName);
        List<Map.Entry<String, Number>> top = plugin.getStatsManager().getTopPlayers(statName, 10);

        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "=========== " + ChatColor.YELLOW + "Top " + label +
                ChatColor.GOLD + " ===========");
        player.sendMessage("");

        if (top.isEmpty()) {
            player.sendMessage(ChatColor.GRAY + "No data yet!");
        } else {
            for (int i = 0; i < top.size(); i++) {
                Map.Entry<String, Number> entry = top.get(i);
                int rank = i + 1;

                ChatColor rankColor = switch (rank) {
                    case 1 -> ChatColor.GOLD;
                    case 2 -> ChatColor.GRAY;
                    case 3 -> ChatColor.RED;
                    default -> ChatColor.WHITE;
                };

                String value;
                Number val = entry.getValue();
                if (val instanceof Double d) {
                    value = String.format("%.2f", d);
                } else {
                    value = String.valueOf(val);
                }

                player.sendMessage(rankColor + "#" + rank + " " +
                        ChatColor.WHITE + entry.getKey() +
                        ChatColor.GRAY + " - " + ChatColor.AQUA + value);
            }
        }

        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "====================================");
    }

    // ── Leaderboard ────────────────────────────────────────────────────────────

    private void handleLeaderboardCommand(Player player, String[] args) {
        QuestCategory category = null;
        int page = 1;

        // Parse arguments: /quest leaderboard [category] [page]
        if (args.length >= 2) {
            String arg = args[1].toLowerCase();
            if (arg.equals("total") || arg.equals("all")) {
                category = null;
            } else {
                category = QuestCategory.fromString(arg);
                if (category == null) {
                    // Maybe it's a page number
                    try {
                        page = Integer.parseInt(arg);
                        category = null;
                    } catch (NumberFormatException e) {
                        player.sendMessage(plugin.getConfigManager().getPrefix() +
                                ChatColor.RED + "Invalid category! Use: total, item, movement, or combat");
                        return;
                    }
                }
            }
        }

        if (args.length >= 3) {
            try {
                page = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                // Ignore invalid page
            }
        }

        plugin.getLeaderboardManager().displayLeaderboard(player, category, page);
    }

    // ── Help ───────────────────────────────────────────────────────────────────

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage("");
        sender.sendMessage(ChatColor.GOLD + "=========== " + ChatColor.YELLOW + "Quest Help" +
                ChatColor.GOLD + " ===========");
        sender.sendMessage("");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + ChatColor.GRAY + " - Open quest menu");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " progress" + ChatColor.GRAY + " - View active quest progress");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " stats" + ChatColor.GRAY + " - View your quest statistics");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " stats top [stat]" + ChatColor.GRAY + " - View stat leaderboard");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " stats <player>" + ChatColor.GRAY + " - View another player's stats");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " leaderboard [category]" + ChatColor.GRAY + " - View leaderboards");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " abandon <category>" + ChatColor.GRAY + " - Abandon a quest (24h cooldown)");

        if (sender.hasPermission("questtracker.reload")) {
            sender.sendMessage(ChatColor.YELLOW + "/" + label + " reload" + ChatColor.GRAY + " - Reload configuration");
        }

        if (sender.hasPermission("questtracker.admin")) {
            sender.sendMessage(ChatColor.YELLOW + "/" + label + " admin" + ChatColor.GRAY + " - Admin commands");
        }

        sender.sendMessage("");
        sender.sendMessage(ChatColor.GOLD + "====================================");
    }

    // ── Admin ──────────────────────────────────────────────────────────────────

    private void sendAdminHelp(CommandSender sender, String label) {
        sender.sendMessage("");
        sender.sendMessage(ChatColor.GOLD + "=========== " + ChatColor.YELLOW + "Quest Admin" +
                ChatColor.GOLD + " ===========");
        sender.sendMessage("");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " admin list" + ChatColor.GRAY + " - List all quests");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " admin info <questId>" + ChatColor.GRAY + " - View quest info");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " admin reset <player>" + ChatColor.GRAY + " - Reset player data");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " admin setpoints <player> <amount>" +
                ChatColor.GRAY + " - Set player points");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " admin winners [month]" + ChatColor.GRAY + " - View monthly winners");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " admin recordwinners" + ChatColor.GRAY + " - Force record current month");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " admin testdiscord" + ChatColor.GRAY + " - Send test Discord webhook");
        sender.sendMessage("");
        sender.sendMessage(ChatColor.GOLD + "====================================");
    }

    private void handleAdminCommand(CommandSender sender, String label, String[] args) {
        if (args.length == 0) {
            sendAdminHelp(sender, label);
            return;
        }

        String adminCmd = args[0].toLowerCase();

        switch (adminCmd) {
            case "list" -> {
                sender.sendMessage(ChatColor.GOLD + "Loaded Quests:");
                for (Quest quest : plugin.getQuestManager().getAllQuests()) {
                    sender.sendMessage(ChatColor.GRAY + "- " + quest.getDifficulty().getColor() +
                            quest.getId() + ChatColor.GRAY + " (" + quest.getCategory().getDisplayName() + ")");
                }
            }

            case "info" -> {
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " admin info <questId>");
                    return;
                }

                Quest quest = plugin.getQuestManager().getQuest(args[1]);
                if (quest == null) {
                    sender.sendMessage(ChatColor.RED + "Quest not found: " + args[1]);
                    return;
                }

                sender.sendMessage(ChatColor.GOLD + "Quest Info: " + quest.getColoredName());
                sender.sendMessage(ChatColor.GRAY + "ID: " + ChatColor.WHITE + quest.getId());
                sender.sendMessage(ChatColor.GRAY + "Category: " + quest.getCategory().getColoredName());
                sender.sendMessage(ChatColor.GRAY + "Difficulty: " + quest.getDifficulty().getColoredName());
                sender.sendMessage(ChatColor.GRAY + "Type: " + ChatColor.WHITE + quest.getType().name());
                sender.sendMessage(ChatColor.GRAY + "Target Amount: " + ChatColor.WHITE + quest.getTargetAmount());
                sender.sendMessage(ChatColor.GRAY + "Money Reward: " + ChatColor.GREEN + "$" + quest.getMoneyReward());
                sender.sendMessage(ChatColor.GRAY + "Points Reward: " + ChatColor.AQUA + quest.getPointsReward());
            }

            case "reset" -> {
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " admin reset <player>");
                    return;
                }

                Player target = plugin.getServer().getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(ChatColor.RED + "Player not found: " + args[1]);
                    return;
                }

                // Create fresh player data
                plugin.getPlayerDataManager().loadPlayerData(target.getUniqueId());
                sender.sendMessage(ChatColor.GREEN + "Reset quest data for " + target.getName());
            }

            case "setpoints" -> {
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " admin setpoints <player> <amount>");
                    return;
                }

                Player target = plugin.getServer().getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(ChatColor.RED + "Player not found: " + args[1]);
                    return;
                }

                try {
                    int points = Integer.parseInt(args[2]);
                    PlayerData data = plugin.getPlayerDataManager().getPlayerData(target.getUniqueId());
                    data.setTotalPoints(points);
                    sender.sendMessage(ChatColor.GREEN + "Set " + target.getName() + "'s points to " + points);
                } catch (NumberFormatException e) {
                    sender.sendMessage(ChatColor.RED + "Invalid number: " + args[2]);
                }
            }

            case "winners" -> {
                handleWinnersCommand(sender, args);
            }

            case "recordwinners" -> {
                sender.sendMessage(ChatColor.YELLOW + "Recording monthly winners...");
                plugin.getMonthlyWinnersManager().forceRecordCurrentMonth();
                sender.sendMessage(ChatColor.GREEN + "Monthly winners recorded for " +
                        plugin.getMonthlyWinnersManager().getCurrentMonthKey());
            }

            case "testdiscord" -> {
                if (!plugin.getDiscordWebhookManager().isEnabled()) {
                    sender.sendMessage(ChatColor.RED + "Discord webhook is not enabled in config.yml!");
                    return;
                }
                sender.sendMessage(ChatColor.YELLOW + "Sending test Discord webhook...");
                plugin.getDiscordWebhookManager().sendTestPost();
                sender.sendMessage(ChatColor.GREEN + "Discord webhook sent! Check your Discord channel.");
            }

            default -> sendAdminHelp(sender, label);
        }
    }

    private void handleWinnersCommand(CommandSender sender, String[] args) {
        MonthlyWinnersManager manager = plugin.getMonthlyWinnersManager();

        // Get month to display
        String monthKey;
        if (args.length >= 2) {
            monthKey = args[1];
        } else {
            // Default to previous month
            monthKey = manager.getPreviousMonthKey();
        }

        // Check if month exists
        List<String> recordedMonths = manager.getRecordedMonths();
        if (!recordedMonths.contains(monthKey)) {
            sender.sendMessage(ChatColor.RED + "No winners recorded for " + monthKey);
            sender.sendMessage(ChatColor.GRAY + "Recorded months: " +
                    (recordedMonths.isEmpty() ? "None" : String.join(", ", recordedMonths)));
            return;
        }

        sender.sendMessage("");
        sender.sendMessage(ChatColor.GOLD + "=========== " + ChatColor.YELLOW + "Winners: " + monthKey +
                ChatColor.GOLD + " ===========");

        // Display Total leaderboard
        displayWinnerLeaderboard(sender, manager, monthKey, "total", "Total Points");

        // Display category leaderboards
        for (QuestCategory category : QuestCategory.values()) {
            displayWinnerLeaderboard(sender, manager, monthKey, category.name().toLowerCase(),
                    category.getDisplayName() + " Points");
        }

        sender.sendMessage("");
        sender.sendMessage(ChatColor.GOLD + "========================================");
    }

    private void displayWinnerLeaderboard(CommandSender sender, MonthlyWinnersManager manager,
                                          String monthKey, String type, String title) {
        List<MonthlyWinnersManager.WinnerEntry> winners = manager.getMonthlyWinners(monthKey, type);

        sender.sendMessage("");
        sender.sendMessage(ChatColor.AQUA + "> " + title + ":");

        if (winners.isEmpty()) {
            sender.sendMessage(ChatColor.GRAY + "  No data");
            return;
        }

        for (MonthlyWinnersManager.WinnerEntry entry : winners) {
            ChatColor rankColor = switch (entry.getRank()) {
                case 1 -> ChatColor.GOLD;
                case 2 -> ChatColor.GRAY;
                case 3 -> ChatColor.RED;
                default -> ChatColor.WHITE;
            };

            sender.sendMessage(rankColor + "  #" + entry.getRank() + " " +
                    ChatColor.WHITE + entry.getPlayerName() +
                    ChatColor.GRAY + " - " + ChatColor.AQUA + entry.getPoints() + " pts");
        }
    }

    // ── Tab Completion ─────────────────────────────────────────────────────────

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("menu", "progress", "status", "stats", "leaderboard", "top", "abandon", "help"));
            if (sender.hasPermission("questtracker.reload")) {
                completions.add("reload");
            }
            if (sender.hasPermission("questtracker.admin")) {
                completions.add("admin");
            }
        } else if (args.length == 2) {
            String sub = args[0].toLowerCase();

            if (sub.equals("abandon")) {
                completions.addAll(Arrays.asList("item", "movement", "combat"));

            } else if (sub.equals("leaderboard") || sub.equals("lb") || sub.equals("top")) {
                completions.addAll(Arrays.asList("total", "item", "movement", "combat"));

            } else if (sub.equals("stats") || sub.equals("points")) {
                completions.add("top");
                if (sender.hasPermission("questtracker.stats.others")) {
                    for (Player player : plugin.getServer().getOnlinePlayers()) {
                        completions.add(player.getName());
                    }
                }

            } else if (sub.equals("admin") && sender.hasPermission("questtracker.admin")) {
                completions.addAll(Arrays.asList("list", "info", "reset", "setpoints", "winners", "recordwinners", "testdiscord"));
            }
        } else if (args.length == 3) {
            String sub = args[0].toLowerCase();

            if (sub.equals("stats") && args[1].equalsIgnoreCase("top")) {
                completions.addAll(StatsManager.leaderboardStats());

            } else if (sub.equals("admin") && sender.hasPermission("questtracker.admin")) {
                String adminSub = args[1].toLowerCase();

                if (adminSub.equals("info")) {
                    for (Quest quest : plugin.getQuestManager().getAllQuests()) {
                        completions.add(quest.getId());
                    }
                } else if (adminSub.equals("reset") || adminSub.equals("setpoints")) {
                    for (Player player : plugin.getServer().getOnlinePlayers()) {
                        completions.add(player.getName());
                    }
                } else if (adminSub.equals("winners")) {
                    completions.addAll(plugin.getMonthlyWinnersManager().getRecordedMonths());
                }
            }
        }

        // Filter based on current input
        String currentArg = args[args.length - 1].toLowerCase();
        completions.removeIf(s -> !s.toLowerCase().startsWith(currentArg));

        return completions;
    }
}
