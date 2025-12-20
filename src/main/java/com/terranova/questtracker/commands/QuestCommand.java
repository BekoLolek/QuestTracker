package com.terranova.questtracker.commands;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.config.ConfigManager;
import com.terranova.questtracker.data.PlayerData;
import com.terranova.questtracker.leaderboard.MonthlyWinnersManager;
import com.terranova.questtracker.quests.Quest;
import com.terranova.questtracker.quests.QuestCategory;
import com.terranova.questtracker.quests.QuestProgress;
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

public class QuestCommand implements CommandExecutor, TabCompleter {

    private final QuestTracker plugin;

    public QuestCommand(QuestTracker plugin) {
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
                plugin.getGUIManager().openMainMenu(player);
            }

            case "progress", "status" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
                    return true;
                }
                showProgress(player);
            }

            case "abandon" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
                    return true;
                }

                if (!plugin.getConfigManager().allowAbandon()) {
                    player.sendMessage(plugin.getConfigManager().getPrefix() +
                            ChatColor.RED + "Quest abandoning is disabled!");
                    return true;
                }

                if (args.length < 2) {
                    player.sendMessage(plugin.getConfigManager().getPrefix() +
                            ChatColor.RED + "Usage: /quest abandon <item|movement|combat>");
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
                showStats(player);
            }

            case "leaderboard", "lb", "top" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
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
                    sendAdminHelp(sender);
                    return true;
                }

                handleAdminCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            }

            case "help" -> sendHelp(sender);

            default -> {
                sender.sendMessage(plugin.getConfigManager().getPrefix() +
                        ChatColor.RED + "Unknown command. Use /quest help for help.");
            }
        }

        return true;
    }

    private void showProgress(Player player) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "═══════════ " + ChatColor.YELLOW + "Quest Progress" +
                ChatColor.GOLD + " ═══════════");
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
        player.sendMessage(ChatColor.GOLD + "════════════════════════════════════");
    }

    private void showStats(Player player) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "═══════════ " + ChatColor.YELLOW + "Quest Stats" +
                ChatColor.GOLD + " ═══════════");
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
        player.sendMessage(ChatColor.GRAY + "Use " + ChatColor.YELLOW + "/quest leaderboard" +
                ChatColor.GRAY + " to view rankings!");
        player.sendMessage(ChatColor.GOLD + "════════════════════════════════════");
    }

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

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage(ChatColor.GOLD + "═══════════ " + ChatColor.YELLOW + "Quest Help" +
                ChatColor.GOLD + " ═══════════");
        sender.sendMessage("");
        sender.sendMessage(ChatColor.YELLOW + "/quest" + ChatColor.GRAY + " - Open quest menu");
        sender.sendMessage(ChatColor.YELLOW + "/quest progress" + ChatColor.GRAY + " - View active quest progress");
        sender.sendMessage(ChatColor.YELLOW + "/quest stats" + ChatColor.GRAY + " - View your quest statistics");
        sender.sendMessage(ChatColor.YELLOW + "/quest leaderboard [category]" + ChatColor.GRAY + " - View leaderboards");
        sender.sendMessage(ChatColor.YELLOW + "/quest abandon <category>" + ChatColor.GRAY + " - Abandon a quest (24h cooldown)");

        if (sender.hasPermission("questtracker.reload")) {
            sender.sendMessage(ChatColor.YELLOW + "/quest reload" + ChatColor.GRAY + " - Reload configuration");
        }

        if (sender.hasPermission("questtracker.admin")) {
            sender.sendMessage(ChatColor.YELLOW + "/quest admin" + ChatColor.GRAY + " - Admin commands");
        }

        sender.sendMessage("");
        sender.sendMessage(ChatColor.GOLD + "════════════════════════════════════");
    }

    private void sendAdminHelp(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage(ChatColor.GOLD + "═══════════ " + ChatColor.YELLOW + "Quest Admin" +
                ChatColor.GOLD + " ═══════════");
        sender.sendMessage("");
        sender.sendMessage(ChatColor.YELLOW + "/quest admin list" + ChatColor.GRAY + " - List all quests");
        sender.sendMessage(ChatColor.YELLOW + "/quest admin info <questId>" + ChatColor.GRAY + " - View quest info");
        sender.sendMessage(ChatColor.YELLOW + "/quest admin reset <player>" + ChatColor.GRAY + " - Reset player data");
        sender.sendMessage(ChatColor.YELLOW + "/quest admin setpoints <player> <amount>" +
                ChatColor.GRAY + " - Set player points");
        sender.sendMessage(ChatColor.YELLOW + "/quest admin winners [month]" + ChatColor.GRAY + " - View monthly winners");
        sender.sendMessage(ChatColor.YELLOW + "/quest admin recordwinners" + ChatColor.GRAY + " - Force record current month");
        sender.sendMessage(ChatColor.YELLOW + "/quest admin testdiscord" + ChatColor.GRAY + " - Send test Discord webhook");
        sender.sendMessage("");
        sender.sendMessage(ChatColor.GOLD + "════════════════════════════════════");
    }

    private void handleAdminCommand(CommandSender sender, String[] args) {
        if (args.length == 0) {
            sendAdminHelp(sender);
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
                    sender.sendMessage(ChatColor.RED + "Usage: /quest admin info <questId>");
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
                    sender.sendMessage(ChatColor.RED + "Usage: /quest admin reset <player>");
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
                    sender.sendMessage(ChatColor.RED + "Usage: /quest admin setpoints <player> <amount>");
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

            default -> sendAdminHelp(sender);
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
        sender.sendMessage(ChatColor.GOLD + "═══════════ " + ChatColor.YELLOW + "Winners: " + monthKey +
                ChatColor.GOLD + " ═══════════");

        // Display Total leaderboard
        displayWinnerLeaderboard(sender, manager, monthKey, "total", "Total Points");

        // Display category leaderboards
        for (QuestCategory category : QuestCategory.values()) {
            displayWinnerLeaderboard(sender, manager, monthKey, category.name().toLowerCase(),
                    category.getDisplayName() + " Points");
        }

        sender.sendMessage("");
        sender.sendMessage(ChatColor.GOLD + "════════════════════════════════════════");
    }

    private void displayWinnerLeaderboard(CommandSender sender, MonthlyWinnersManager manager,
                                          String monthKey, String type, String title) {
        List<MonthlyWinnersManager.WinnerEntry> winners = manager.getMonthlyWinners(monthKey, type);

        sender.sendMessage("");
        sender.sendMessage(ChatColor.AQUA + "▸ " + title + ":");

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
            if (args[0].equalsIgnoreCase("abandon")) {
                completions.addAll(Arrays.asList("item", "movement", "combat"));
            } else if (args[0].equalsIgnoreCase("leaderboard") || args[0].equalsIgnoreCase("lb") || args[0].equalsIgnoreCase("top")) {
                completions.addAll(Arrays.asList("total", "item", "movement", "combat"));
            } else if (args[0].equalsIgnoreCase("admin") && sender.hasPermission("questtracker.admin")) {
                completions.addAll(Arrays.asList("list", "info", "reset", "setpoints", "winners", "recordwinners", "testdiscord"));
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("admin")) {
            if (args[1].equalsIgnoreCase("info")) {
                for (Quest quest : plugin.getQuestManager().getAllQuests()) {
                    completions.add(quest.getId());
                }
            } else if (args[1].equalsIgnoreCase("reset") || args[1].equalsIgnoreCase("setpoints")) {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    completions.add(player.getName());
                }
            } else if (args[1].equalsIgnoreCase("winners")) {
                // Suggest recorded months
                completions.addAll(plugin.getMonthlyWinnersManager().getRecordedMonths());
            }
        }

        // Filter based on current input
        String currentArg = args[args.length - 1].toLowerCase();
        completions.removeIf(s -> !s.toLowerCase().startsWith(currentArg));

        return completions;
    }
}
