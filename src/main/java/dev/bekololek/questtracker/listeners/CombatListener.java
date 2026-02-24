package dev.bekololek.questtracker.listeners;

import dev.bekololek.questtracker.Main;
import dev.bekololek.questtracker.data.PlayerData;
import dev.bekololek.questtracker.quests.*;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

public class CombatListener implements Listener {

    private final Main plugin;

    public CombatListener(Main plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        Player killer = entity.getKiller();

        if (killer == null) return;

        EntityType killedType = entity.getType();

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(killer.getUniqueId());

        QuestProgress progress = data.getActiveQuest(QuestCategory.COMBAT);
        if (progress == null) return;

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null) return;

        if (quest.getType() != QuestType.KILL_MOB && quest.getType() != QuestType.KILL_BOSS) return;
        if (quest.getTargetEntity() != killedType) return;

        progress.incrementProgress();

        if (progress.getCurrentProgress() >= quest.getTargetAmount()) {
            plugin.getQuestManager().completeQuest(killer, quest);
        } else {
            String message = plugin.getConfigManager().getMessage("quest-progress")
                    .replace("%current%", String.valueOf(progress.getCurrentProgress()))
                    .replace("%target%", String.valueOf(quest.getTargetAmount()))
                    .replace("%percent%", String.format("%.0f", progress.getProgressPercentage(quest)));
            killer.sendMessage(message);
        }
    }
}
