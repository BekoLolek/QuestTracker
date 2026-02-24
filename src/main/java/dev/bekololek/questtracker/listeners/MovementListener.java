package dev.bekololek.questtracker.listeners;

import dev.bekololek.questtracker.Main;
import dev.bekololek.questtracker.data.PlayerData;
import dev.bekololek.questtracker.quests.*;
import org.bukkit.Location;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerStatisticIncrementEvent;

public class MovementListener implements Listener {

    private final Main plugin;

    public MovementListener(Main plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Location from = event.getFrom();
        Location to = event.getTo();

        if (to == null) return;

        // Ignore head rotation only
        if (from.getBlockX() == to.getBlockX() &&
                from.getBlockY() == to.getBlockY() &&
                from.getBlockZ() == to.getBlockZ()) {
            return;
        }

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        QuestProgress movementProgress = data.getActiveQuest(QuestCategory.MOVEMENT);
        if (movementProgress != null) {
            Quest quest = plugin.getQuestManager().getQuest(movementProgress.getQuestId());
            if (quest != null) {
                switch (quest.getType()) {
                    case RUN_DISTANCE -> handleRunDistance(player, data, quest, movementProgress, to);
                    case SWIM_DISTANCE -> handleSwimDistance(player, data, quest, movementProgress, to);
                    case CROUCH_DISTANCE -> handleCrouchDistance(player, data, quest, movementProgress, to);
                    default -> {}
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStatisticIncrement(PlayerStatisticIncrementEvent event) {
        if (event.getStatistic() != Statistic.JUMP) return;

        Player player = event.getPlayer();
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        QuestProgress jumpProgress = data.getActiveQuest(QuestCategory.MOVEMENT);
        if (jumpProgress != null) {
            Quest quest = plugin.getQuestManager().getQuest(jumpProgress.getQuestId());
            if (quest != null && quest.getType() == QuestType.JUMP) {
                handleJump(player, quest, jumpProgress);
            }
        }
    }

    private void handleRunDistance(Player player, PlayerData data, Quest quest,
                                   QuestProgress progress, Location newLocation) {
        double distance = data.calculateDistance(
                newLocation.getX(), newLocation.getY(), newLocation.getZ(),
                newLocation.getWorld().getName());

        data.setLastLocation(newLocation.getX(), newLocation.getY(), newLocation.getZ(),
                newLocation.getWorld().getName());

        if (player.isOnGround() && !player.isSwimming() && !player.isSneaking() && distance > 0 && distance < 10) {
            int distanceInt = (int) Math.floor(distance);
            if (distanceInt > 0) {
                updateDistanceProgress(player, quest, progress, distanceInt);
            }
        }
    }

    private void handleSwimDistance(Player player, PlayerData data, Quest quest,
                                    QuestProgress progress, Location newLocation) {
        double distance = data.calculateDistance(
                newLocation.getX(), newLocation.getY(), newLocation.getZ(),
                newLocation.getWorld().getName());

        data.setLastLocation(newLocation.getX(), newLocation.getY(), newLocation.getZ(),
                newLocation.getWorld().getName());

        if (player.isSwimming() && distance > 0 && distance < 10) {
            int distanceInt = (int) Math.floor(distance);
            if (distanceInt > 0) {
                updateDistanceProgress(player, quest, progress, distanceInt);
            }
        }
    }

    private void handleCrouchDistance(Player player, PlayerData data, Quest quest,
                                      QuestProgress progress, Location newLocation) {
        double distance = data.calculateDistance(
                newLocation.getX(), newLocation.getY(), newLocation.getZ(),
                newLocation.getWorld().getName());

        data.setLastLocation(newLocation.getX(), newLocation.getY(), newLocation.getZ(),
                newLocation.getWorld().getName());

        if (player.isSneaking() && player.isOnGround() && distance > 0 && distance < 10) {
            int distanceInt = (int) Math.floor(distance);
            if (distanceInt > 0) {
                updateDistanceProgress(player, quest, progress, distanceInt);
            }
        }
    }

    private void updateDistanceProgress(Player player, Quest quest, QuestProgress progress, int distance) {
        progress.incrementProgress(distance);

        if (progress.getCurrentProgress() >= quest.getTargetAmount()) {
            plugin.getQuestManager().completeQuest(player, quest);
        } else {
            int interval = quest.getTargetAmount() <= 100 ? 25 :
                           quest.getTargetAmount() <= 500 ? 100 : 500;
            if (progress.getCurrentProgress() % interval == 0) {
                sendProgressMessage(player, quest, progress);
            }
        }
    }

    private void handleJump(Player player, Quest quest, QuestProgress progress) {
        progress.incrementProgress();

        if (progress.getCurrentProgress() >= quest.getTargetAmount()) {
            plugin.getQuestManager().completeQuest(player, quest);
        } else {
            int interval = quest.getTargetAmount() <= 150 ? 25 :
                           quest.getTargetAmount() <= 500 ? 100 : 500;
            if (progress.getCurrentProgress() % interval == 0) {
                sendProgressMessage(player, quest, progress);
            }
        }
    }

    private void sendProgressMessage(Player player, Quest quest, QuestProgress progress) {
        String message = plugin.getConfigManager().getMessage("quest-progress")
                .replace("%current%", String.valueOf(progress.getCurrentProgress()))
                .replace("%target%", String.valueOf(quest.getTargetAmount()))
                .replace("%percent%", String.format("%.0f", progress.getProgressPercentage(quest)));
        player.sendMessage(message);
    }
}
