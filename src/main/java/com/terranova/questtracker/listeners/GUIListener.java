package com.terranova.questtracker.listeners;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.data.PlayerData;
import com.terranova.questtracker.gui.GUIManager;
import com.terranova.questtracker.quests.Quest;
import com.terranova.questtracker.quests.QuestCategory;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class GUIListener implements Listener {

    private final QuestTracker plugin;

    public GUIListener(QuestTracker plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        GUIManager guiManager = plugin.getGUIManager();
        GUIManager.GUIType guiType = guiManager.getOpenGUI(player.getUniqueId());

        if (guiType == null) return;

        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        // Ignore glass pane fillers
        if (clicked.getType() == Material.GRAY_STAINED_GLASS_PANE) return;
        if (clicked.getType() == Material.RED_STAINED_GLASS_PANE) return;

        int slot = event.getRawSlot();

        switch (guiType) {
            case MAIN_MENU -> handleMainMenuClick(player, slot, clicked);
            case CATEGORY_QUESTS -> handleCategoryQuestsClick(player, slot, clicked);
            case ACTIVE_QUEST -> handleActiveQuestClick(player, slot, clicked);
        }
    }

    private void handleMainMenuClick(Player player, int slot, ItemStack clicked) {
        // Category slots: 11 (Item), 13 (Movement), 15 (Combat)
        QuestCategory category = switch (slot) {
            case 11 -> QuestCategory.ITEM;
            case 13 -> QuestCategory.MOVEMENT;
            case 15 -> QuestCategory.COMBAT;
            default -> null;
        };

        if (category != null) {
            plugin.getGUIManager().openCategoryMenu(player, category);
        }
    }

    private void handleCategoryQuestsClick(Player player, int slot, ItemStack clicked) {
        QuestCategory category = plugin.getGUIManager().getSelectedCategory(player.getUniqueId());
        if (category == null) return;

        // Back button
        if (slot == 22 && clicked.getType() == Material.ARROW) {
            plugin.getGUIManager().openMainMenu(player);
            return;
        }

        // Ignore clicks on cooldown info (CLOCK item)
        if (clicked.getType() == Material.CLOCK) {
            return;
        }

        // Check if player is on cooldown (shouldn't be able to accept quests)
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        if (data.isOnAbandonCooldown(category)) {
            return;
        }

        // Quest slots: 11, 13, 15
        int questIndex = switch (slot) {
            case 11 -> 0;
            case 13 -> 1;
            case 15 -> 2;
            default -> -1;
        };

        if (questIndex >= 0) {
            List<Quest> availableQuests = plugin.getQuestManager()
                    .getAvailableQuestsForPlayer(player.getUniqueId(), category);

            // Sort by difficulty
            availableQuests.sort((a, b) -> Integer.compare(
                    a.getDifficulty().getLevel(),
                    b.getDifficulty().getLevel()
            ));

            if (questIndex < availableQuests.size()) {
                Quest quest = availableQuests.get(questIndex);
                if (plugin.getQuestManager().acceptQuest(player, quest)) {
                    player.closeInventory();
                }
            }
        }
    }

    private void handleActiveQuestClick(Player player, int slot, ItemStack clicked) {
        QuestCategory category = plugin.getGUIManager().getSelectedCategory(player.getUniqueId());
        if (category == null) return;

        // Back button
        if (slot == 22 && clicked.getType() == Material.ARROW) {
            plugin.getGUIManager().openMainMenu(player);
            return;
        }

        // Abandon button
        if (slot == 11 && clicked.getType() == Material.BARRIER) {
            if (plugin.getConfigManager().allowAbandon()) {
                plugin.getQuestManager().abandonQuest(player, category);
                player.closeInventory();
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;

        plugin.getGUIManager().clearGUIData(player.getUniqueId());
    }
}
