package dev.bekololek.questtracker.listeners;

import dev.bekololek.questtracker.Main;
import dev.bekololek.questtracker.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerListener implements Listener {

    private final Main plugin;

    public PlayerListener(Main plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        plugin.getPlayerDataManager().loadPlayerData(player.getUniqueId());

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        data.setLastLocation(
                player.getLocation().getX(),
                player.getLocation().getY(),
                player.getLocation().getZ(),
                player.getWorld().getName()
        );

        // Update cached name in stats
        plugin.getStatsManager().updateName(player);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        plugin.getPlayerDataManager().unloadPlayerData(player.getUniqueId());
        plugin.getGUIManager().clearGUIData(player.getUniqueId());
    }
}
