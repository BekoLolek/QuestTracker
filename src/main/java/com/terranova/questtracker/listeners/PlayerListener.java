package com.terranova.questtracker.listeners;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerListener implements Listener {

    private final QuestTracker plugin;

    public PlayerListener(QuestTracker plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Load player data
        plugin.getPlayerDataManager().loadPlayerData(player.getUniqueId());

        // Initialize location tracking for movement quests
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        data.setLastLocation(
                player.getLocation().getX(),
                player.getLocation().getY(),
                player.getLocation().getZ(),
                player.getWorld().getName()
        );
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // Save and unload player data
        plugin.getPlayerDataManager().unloadPlayerData(player.getUniqueId());

        // Clear GUI data
        plugin.getGUIManager().clearGUIData(player.getUniqueId());
    }
}
