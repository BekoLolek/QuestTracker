package dev.bekololek.questtracker.config;

import com.terranova.versionadapter.api.Sounds;
import dev.bekololek.questtracker.Main;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

public class ConfigManager {

    private final Main plugin;

    private FileConfiguration config;
    private FileConfiguration questsConfig;

    private File configFile;
    private File questsFile;

    public ConfigManager(Main plugin) {
        this.plugin = plugin;
    }

    public void loadConfigs() {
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

        // Save configtool.yml
        File configtoolFile = new File(plugin.getDataFolder(), "configtool.yml");
        if (!configtoolFile.exists()) {
            plugin.saveResource("configtool.yml", false);
        }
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

    /** Get the abandon cooldown duration in milliseconds. */
    public long getAbandonCooldown() {
        int hours = config.getInt("quests.abandon-cooldown-hours", 24);
        return hours * 60L * 60L * 1000L;
    }

    public String getMainMenuTitle() {
        return colorize(config.getString("gui.main-menu-title", "&8&lQuest Menu"));
    }

    public String getCategoryMenuTitle(String category) {
        return colorize(config.getString("gui.category-menu-title", "&8&l%category% Quests")
                .replace("%category%", category));
    }

    public String getActiveQuestTitle() {
        return colorize(config.getString("gui.active-quest-title", "&8&lActive Quest"));
    }

    // Sound getters using VersionAdapter
    public Sound getMenuOpenSound() {
        return getSound("sounds.menu-open", Sounds.CHEST_OPEN);
    }

    public Sound getQuestAcceptSound() {
        return getSound("sounds.quest-accept", Sounds.LEVEL_UP);
    }

    public Sound getQuestCompleteSound() {
        return getSound("sounds.quest-complete", Sounds.get("UI_TOAST_CHALLENGE_COMPLETE"));
    }

    public Sound getQuestAbandonSound() {
        return getSound("sounds.quest-abandon", Sounds.get("ENTITY_VILLAGER_NO"));
    }

    private Sound getSound(String path, Sound defaultSound) {
        String soundName = config.getString(path);
        if (soundName != null) {
            Sound resolved = Sounds.get(soundName);
            if (resolved != null) return resolved;
        }
        return defaultSound;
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
