package com.terranova.questtracker.listeners;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.data.PlayerData;
import com.terranova.questtracker.quests.*;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

public class ItemListener implements Listener {

    private final QuestTracker plugin;

    public ItemListener(QuestTracker plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        checkItemQuest(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;

        // Skip if player was in quest GUI
        if (plugin.getGUIManager().hasOpenGUI(player.getUniqueId())) return;

        // Check item quest after inventory closes (crafting, trading, etc.)
        new BukkitRunnable() {
            @Override
            public void run() {
                checkItemQuest(player);
            }
        }.runTaskLater(plugin, 1L);
    }

    /**
     * Check if player has completed their item collection quest
     */
    private void checkItemQuest(Player player) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        QuestProgress progress = data.getActiveQuest(QuestCategory.ITEM);

        if (progress == null) return;

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null || quest.getType() != QuestType.COLLECT_ITEM) return;

        Material targetMaterial = quest.getTargetMaterial();
        int targetAmount = quest.getTargetAmount();

        // Count items in inventory
        int count = countItems(player, targetMaterial);

        // Update progress if changed
        if (count != progress.getCurrentProgress()) {
            int oldProgress = progress.getCurrentProgress();
            progress.setCurrentProgress(count);

            // Check completion
            if (count >= targetAmount) {
                plugin.getQuestManager().completeQuest(player, quest);
            } else if (count > oldProgress) {
                // Show progress only when gaining items
                sendProgressMessage(player, quest, progress);
            }
        }
    }

    private int countItems(Player player, Material material) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) {
                count += item.getAmount();
            }
        }
        return count;
    }

    private void sendProgressMessage(Player player, Quest quest, QuestProgress progress) {
        // Only send every 10% progress to avoid spam
        double percentage = progress.getProgressPercentage(quest);
        double previousPercentage = ((progress.getCurrentProgress() - 1) * 100.0) / quest.getTargetAmount();

        // Check if we crossed a 25% threshold
        int currentThreshold = (int) (percentage / 25);
        int previousThreshold = (int) (previousPercentage / 25);

        if (currentThreshold > previousThreshold && percentage < 100) {
            String message = plugin.getConfigManager().getMessage("quest-progress")
                    .replace("%current%", String.valueOf(progress.getCurrentProgress()))
                    .replace("%target%", String.valueOf(quest.getTargetAmount()))
                    .replace("%percent%", String.format("%.0f", percentage));
            player.sendMessage(message);
        }
    }
}
