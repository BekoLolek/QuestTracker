package com.terranova.questtracker;

import com.terranova.questtracker.commands.QuestCommand;
import com.terranova.questtracker.config.ConfigManager;
import com.terranova.questtracker.data.PlayerDataManager;
import com.terranova.questtracker.discord.DiscordWebhookManager;
import com.terranova.questtracker.discord.WeeklySnapshotManager;
import com.terranova.questtracker.gui.GUIManager;
import com.terranova.questtracker.hooks.ParkourHook;
import com.terranova.questtracker.hooks.PlaceholderAPIHook;
import com.terranova.questtracker.hooks.VaultHook;
import com.terranova.questtracker.leaderboard.LeaderboardManager;
import com.terranova.questtracker.leaderboard.MonthlyWinnersManager;
import com.terranova.questtracker.listeners.CombatListener;
import com.terranova.questtracker.listeners.GUIListener;
import com.terranova.questtracker.listeners.ItemListener;
import com.terranova.questtracker.listeners.MovementListener;
import com.terranova.questtracker.listeners.PlayerListener;
import com.terranova.questtracker.quests.QuestManager;
import org.bukkit.plugin.java.JavaPlugin;

public class QuestTracker extends JavaPlugin {

    private static QuestTracker instance;

    private ConfigManager configManager;
    private PlayerDataManager playerDataManager;
    private QuestManager questManager;
    private GUIManager guiManager;
    private LeaderboardManager leaderboardManager;
    private MonthlyWinnersManager monthlyWinnersManager;
    private WeeklySnapshotManager weeklySnapshotManager;
    private DiscordWebhookManager discordWebhookManager;

    private VaultHook vaultHook;
    private PlaceholderAPIHook placeholderAPIHook;
    private ParkourHook parkourHook;

    @Override
    public void onEnable() {
        instance = this;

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

        // Load quests from config
        questManager.loadQuests();

        // Initialize hooks
        setupHooks();

        // Register listeners
        registerListeners();

        // Register commands
        registerCommands();

        getLogger().info("QuestTracker has been enabled!");
    }

    @Override
    public void onDisable() {
        // Save all player data
        if (playerDataManager != null) {
            playerDataManager.saveAllData();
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
            placeholderAPIHook = new PlaceholderAPIHook(this);
            placeholderAPIHook.register();
            getLogger().info("PlaceholderAPI hook enabled - placeholders registered!");
        } else {
            getLogger().info("PlaceholderAPI not found (optional) - placeholders disabled.");
        }

        // Parkour hook (optional - steve4744's Parkour plugin for parkour quests)
        if (getServer().getPluginManager().getPlugin("Parkour") != null) {
            parkourHook = new ParkourHook(this);
            getLogger().info("Parkour hook enabled - parkour quests active!");
        } else {
            getLogger().info("Parkour plugin not found (optional) - parkour quests disabled.");
        }
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new GUIListener(this), this);
        getServer().getPluginManager().registerEvents(new ItemListener(this), this);
        getServer().getPluginManager().registerEvents(new MovementListener(this), this);
        getServer().getPluginManager().registerEvents(new CombatListener(this), this);

        // Register parkour listener if available
        if (parkourHook != null) {
            parkourHook.registerListeners();
        }
    }

    private void registerCommands() {
        QuestCommand questCommand = new QuestCommand(this);
        getCommand("quest").setExecutor(questCommand);
        getCommand("quest").setTabCompleter(questCommand);
    }

    public static QuestTracker getInstance() {
        return instance;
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

    public VaultHook getVaultHook() {
        return vaultHook;
    }

    public PlaceholderAPIHook getPlaceholderAPIHook() {
        return placeholderAPIHook;
    }

    public ParkourHook getParkourHook() {
        return parkourHook;
    }

    /**
     * Check if economy (Vault) is available
     */
    public boolean hasEconomy() {
        return vaultHook != null && vaultHook.isEnabled();
    }

    /**
     * Check if PlaceholderAPI is available
     */
    public boolean hasPlaceholders() {
        return placeholderAPIHook != null;
    }

    /**
     * Check if Parkour plugin is available
     */
    public boolean hasParkour() {
        return parkourHook != null;
    }
}
