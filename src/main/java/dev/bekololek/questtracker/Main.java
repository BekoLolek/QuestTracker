package dev.bekololek.questtracker;

import dev.bekololek.questtracker.commands.QuestTrackerCommand;
import dev.bekololek.questtracker.config.ConfigManager;
import dev.bekololek.questtracker.data.PlayerDataManager;
import dev.bekololek.questtracker.discord.DiscordWebhookManager;
import dev.bekololek.questtracker.discord.WeeklySnapshotManager;
import dev.bekololek.questtracker.gui.GUIManager;
import dev.bekololek.questtracker.hooks.VaultHook;
import dev.bekololek.questtracker.leaderboard.LeaderboardManager;
import dev.bekololek.questtracker.leaderboard.MonthlyWinnersManager;
import dev.bekololek.questtracker.listeners.CombatListener;
import dev.bekololek.questtracker.listeners.GUIListener;
import dev.bekololek.questtracker.listeners.ItemListener;
import dev.bekololek.questtracker.listeners.MovementListener;
import dev.bekololek.questtracker.listeners.PlayerListener;
import dev.bekololek.questtracker.managers.StatsManager;
import dev.bekololek.questtracker.quests.QuestManager;
import dev.bekololek.questtracker.stats.QuestTrackerExpansion;
import org.bukkit.plugin.java.JavaPlugin;

public class Main extends JavaPlugin {

    private ConfigManager configManager;
    private PlayerDataManager playerDataManager;
    private QuestManager questManager;
    private GUIManager guiManager;
    private LeaderboardManager leaderboardManager;
    private MonthlyWinnersManager monthlyWinnersManager;
    private WeeklySnapshotManager weeklySnapshotManager;
    private DiscordWebhookManager discordWebhookManager;
    private StatsManager statsManager;

    private VaultHook vaultHook;
    private boolean placeholderApiEnabled;

    @Override
    public void onEnable() {
        // Check for VersionAdapter
        if (getServer().getPluginManager().getPlugin("VersionAdapter") == null) {
            getLogger().severe("VersionAdapter not found! Disabling QuestTracker.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Initialize config
        configManager = new ConfigManager(this);
        configManager.loadConfigs();

        // Initialize managers
        questManager = new QuestManager(this);
        playerDataManager = new PlayerDataManager(this);
        guiManager = new GUIManager(this);
        leaderboardManager = new LeaderboardManager(this);
        monthlyWinnersManager = new MonthlyWinnersManager(this);
        weeklySnapshotManager = new WeeklySnapshotManager(this);
        discordWebhookManager = new DiscordWebhookManager(this, weeklySnapshotManager);
        statsManager = new StatsManager(this);

        // Load quests from config
        questManager.loadQuests();

        // Load stats
        statsManager.load();
        statsManager.startAutoSave();

        // Initialize hooks
        setupHooks();

        // Register listeners
        registerListeners();

        // Register commands
        registerCommands();

        getLogger().info("Enabling QuestTracker.v1.1 - BL");
    }

    @Override
    public void onDisable() {
        // Save all player data
        if (playerDataManager != null) {
            playerDataManager.saveAllData();
        }

        // Save stats synchronously
        if (statsManager != null) {
            statsManager.saveSync();
        }

        getLogger().info("QuestTracker has been disabled!");
    }

    private void setupHooks() {
        // Vault hook (optional - for economy rewards)
        if (getServer().getPluginManager().getPlugin("Vault") != null) {
            vaultHook = new VaultHook(this);
            if (vaultHook.setupEconomy()) {
                getLogger().info("Vault hook enabled - economy rewards active!");
            } else {
                vaultHook = null;
                getLogger().info("Vault found but no economy plugin detected - money rewards disabled.");
            }
        } else {
            getLogger().info("Vault not found (optional) - money rewards disabled.");
        }

        // PlaceholderAPI hook (optional - for holograms/scoreboards)
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new QuestTrackerExpansion(this, statsManager).register();
            placeholderApiEnabled = true;
            getLogger().info("PlaceholderAPI hook enabled - placeholders registered!");
        } else {
            getLogger().info("PlaceholderAPI not found (optional) - placeholders disabled.");
        }
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new GUIListener(this), this);
        getServer().getPluginManager().registerEvents(new ItemListener(this), this);
        getServer().getPluginManager().registerEvents(new MovementListener(this), this);
        getServer().getPluginManager().registerEvents(new CombatListener(this), this);
    }

    private void registerCommands() {
        QuestTrackerCommand cmd = new QuestTrackerCommand(this);
        getCommand("questtracker").setExecutor(cmd);
        getCommand("questtracker").setTabCompleter(cmd);
    }

    public boolean hasEconomy() {
        return vaultHook != null && vaultHook.isEnabled();
    }

    public boolean hasPlaceholderAPI() {
        return placeholderApiEnabled;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    public QuestManager getQuestManager() {
        return questManager;
    }

    public GUIManager getGUIManager() {
        return guiManager;
    }

    public LeaderboardManager getLeaderboardManager() {
        return leaderboardManager;
    }

    public MonthlyWinnersManager getMonthlyWinnersManager() {
        return monthlyWinnersManager;
    }

    public WeeklySnapshotManager getWeeklySnapshotManager() {
        return weeklySnapshotManager;
    }

    public DiscordWebhookManager getDiscordWebhookManager() {
        return discordWebhookManager;
    }

    public StatsManager getStatsManager() {
        return statsManager;
    }

    public VaultHook getVaultHook() {
        return vaultHook;
    }
}
