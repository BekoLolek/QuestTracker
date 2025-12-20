package com.terranova.questtracker.config;

import com.terranova.questtracker.QuestTracker;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

public class ConfigManager {

    private final QuestTracker plugin;

    private FileConfiguration config;
    private FileConfiguration questsConfig;

    private File configFile;
    private File questsFile;

    public ConfigManager(QuestTracker plugin) {
        this.plugin = plugin;
    }

    public void loadConfigs() {
        // Create plugin folder if not exists
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        // Load config.yml
        configFile = new File(plugin.getDataFolder(), "config.yml");
        if (!configFile.exists()) {
            plugin.saveResource("config.yml", false);
        }
        config = YamlConfiguration.loadConfiguration(configFile);

        // Load quests.yml
        questsFile = new File(plugin.getDataFolder(), "quests.yml");
        if (!questsFile.exists()) {
            plugin.saveResource("quests.yml", false);
        }
        questsConfig = YamlConfiguration.loadConfiguration(questsFile);
    }

    public void reloadConfigs() {
        config = YamlConfiguration.loadConfiguration(configFile);
        questsConfig = YamlConfiguration.loadConfiguration(questsFile);
    }

    public void saveConfig() {
        try {
            config.save(configFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save config.yml!");
            e.printStackTrace();
        }
    }

    public void saveQuestsConfig() {
        try {
            questsConfig.save(questsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save quests.yml!");
            e.printStackTrace();
        }
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public FileConfiguration getQuestsConfig() {
        return questsConfig;
    }

    // Helper methods for common config values

    public String getPrefix() {
        return colorize(config.getString("settings.prefix", "&6[&eQuests&6] &r"));
    }

    public boolean isDebugMode() {
        return config.getBoolean("settings.debug", false);
    }

    public int getSaveInterval() {
        return config.getInt("quests.save-interval", 5);
    }

    public boolean allowAbandon() {
        return config.getBoolean("quests.allow-abandon", true);
    }

    /**
     * Get the abandon cooldown duration in milliseconds
     */
    public long getAbandonCooldown() {
        int hours = config.getInt("quests.abandon-cooldown-hours", 24);
        return hours * 60L * 60L * 1000L; // Convert hours to milliseconds
    }

    public String getMainMenuTitle() {
        return colorize(config.getString("gui.main-menu-title", "&8&lQuest Menu"));
    }

    public String getCategoryMenuTitle(String category) {
        return colorize(config.getString("gui.category-menu-title", "&8&l%category% Quests")
                .replace("%category%", category));
    }

    public String getQuestMenuTitle() {
        return colorize(config.getString("gui.quest-menu-title", "&8&lSelect a Quest"));
    }

    public String getActiveQuestTitle() {
        return colorize(config.getString("gui.active-quest-title", "&8&lActive Quest"));
    }

    public int getMenuSize() {
        return config.getInt("gui.menu-size", 27);
    }

    // Sound getters
    public Sound getMenuOpenSound() {
        return getSound("sounds.menu-open", Sound.BLOCK_CHEST_OPEN);
    }

    public Sound getQuestAcceptSound() {
        return getSound("sounds.quest-accept", Sound.ENTITY_PLAYER_LEVELUP);
    }

    public Sound getQuestCompleteSound() {
        return getSound("sounds.quest-complete", Sound.UI_TOAST_CHALLENGE_COMPLETE);
    }

    public Sound getQuestAbandonSound() {
        return getSound("sounds.quest-abandon", Sound.ENTITY_VILLAGER_NO);
    }

    private Sound getSound(String path, Sound defaultSound) {
        String soundName = config.getString(path, defaultSound.name());
        try {
            return Sound.valueOf(soundName);
        } catch (IllegalArgumentException e) {
            return defaultSound;
        }
    }

    // Message getters
    public String getMessage(String key) {
        String message = config.getString("messages." + key, "&cMessage not found: " + key);
        return getPrefix() + colorize(message);
    }

    public String getMessageRaw(String key) {
        return colorize(config.getString("messages." + key, "&cMessage not found: " + key));
    }

    public static String colorize(String message) {
        if (message == null) return "";
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}
