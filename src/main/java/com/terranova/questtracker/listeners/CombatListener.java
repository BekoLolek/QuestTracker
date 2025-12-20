package com.terranova.questtracker.listeners;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.data.PlayerData;
import com.terranova.questtracker.quests.*;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

public class CombatListener implements Listener {

    private final QuestTracker plugin;

    public CombatListener(QuestTracker plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        Player killer = entity.getKiller();

        if (killer == null) return;

        EntityType killedType = entity.getType();

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(killer.getUniqueId());

        // Check for combat quest
        QuestProgress progress = data.getActiveQuest(QuestCategory.COMBAT);
        if (progress == null) return;

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null) return;

        // Check if this is the right type of kill quest
        if (quest.getType() != QuestType.KILL_MOB && quest.getType() != QuestType.KILL_BOSS) {
            return;
        }

        // Check if the killed entity matches the target
        if (quest.getTargetEntity() != killedType) {
            return;
        }

        // Increment progress
        progress.incrementProgress();

        // Check completion
        if (progress.getCurrentProgress() >= quest.getTargetAmount()) {
            plugin.getQuestManager().completeQuest(killer, quest);
        } else {
            sendProgressMessage(killer, quest, progress);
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
