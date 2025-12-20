package com.terranova.questtracker.gui;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.config.ConfigManager;
import com.terranova.questtracker.data.PlayerData;
import com.terranova.questtracker.quests.*;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class GUIManager {

    private final QuestTracker plugin;

    // Track which GUI players have open
    private final Map<UUID, GUIType> openGUIs;
    private final Map<UUID, QuestCategory> selectedCategory;

    public GUIManager(QuestTracker plugin) {
        this.plugin = plugin;
        this.openGUIs = new HashMap<>();
        this.selectedCategory = new HashMap<>();
    }

    public enum GUIType {
        MAIN_MENU,
        CATEGORY_QUESTS,
        ACTIVE_QUEST
    }

    /**
     * Open the main quest menu (category selection)
     */
    public void openMainMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27,
                plugin.getConfigManager().getMainMenuTitle());

        // Add category items
        inv.setItem(11, createCategoryItem(QuestCategory.ITEM, player));
        inv.setItem(13, createCategoryItem(QuestCategory.MOVEMENT, player));
        inv.setItem(15, createCategoryItem(QuestCategory.COMBAT, player));

        // Fill empty slots with glass panes
        fillEmptySlots(inv, Material.GRAY_STAINED_GLASS_PANE);

        player.openInventory(inv);
        openGUIs.put(player.getUniqueId(), GUIType.MAIN_MENU);
    }

    /**
     * Open the quest selection menu for a category
     */
    public void openCategoryMenu(Player player, QuestCategory category) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        // Check if player has active quest in this category
        if (data.hasActiveQuest(category)) {
            openActiveQuestMenu(player, category);
            return;
        }

        // Check if on cooldown
        if (data.isOnAbandonCooldown(category)) {
            openCooldownMenu(player, category);
            return;
        }

        String title = plugin.getConfigManager().getCategoryMenuTitle(category.getDisplayName());
        Inventory inv = Bukkit.createInventory(null, 27, title);

        // Get available quests for this category
        List<Quest> availableQuests = plugin.getQuestManager()
                .getAvailableQuestsForPlayer(player.getUniqueId(), category);

        // Sort by difficulty
        availableQuests.sort(Comparator.comparingInt(q -> q.getDifficulty().getLevel()));

        // Place quests in slots 11, 13, 15 (Easy, Medium, Hard)
        int[] slots = {11, 13, 15};
        for (int i = 0; i < availableQuests.size() && i < slots.length; i++) {
            Quest quest = availableQuests.get(i);
            inv.setItem(slots[i], createQuestItem(quest, null));
        }

        // Back button
        inv.setItem(22, createBackButton());

        // Fill empty slots
        fillEmptySlots(inv, Material.GRAY_STAINED_GLASS_PANE);

        player.openInventory(inv);
        openGUIs.put(player.getUniqueId(), GUIType.CATEGORY_QUESTS);
        selectedCategory.put(player.getUniqueId(), category);
    }

    /**
     * Open the cooldown menu for a category
     */
    public void openCooldownMenu(Player player, QuestCategory category) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        String title = ChatColor.DARK_RED + "" + ChatColor.BOLD + "Category on Cooldown";
        Inventory inv = Bukkit.createInventory(null, 27, title);

        // Cooldown info item in center
        ItemStack cooldownItem = new ItemStack(Material.CLOCK);
        ItemMeta meta = cooldownItem.getItemMeta();
        meta.setDisplayName(ChatColor.RED + "Cooldown Active");
        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.add(ChatColor.GRAY + "You abandoned a quest in the");
        lore.add(category.getColoredName() + ChatColor.GRAY + " category.");
        lore.add("");
        lore.add(ChatColor.YELLOW + "Time remaining:");
        lore.add(ChatColor.WHITE + "  " + data.getFormattedCooldown(category));
        lore.add("");
        lore.add(ChatColor.DARK_GRAY + "Come back later to accept new quests.");
        meta.setLore(lore);
        cooldownItem.setItemMeta(meta);
        inv.setItem(13, cooldownItem);

        // Back button
        inv.setItem(22, createBackButton());

        // Fill empty slots
        fillEmptySlots(inv, Material.RED_STAINED_GLASS_PANE);

        player.openInventory(inv);
        openGUIs.put(player.getUniqueId(), GUIType.CATEGORY_QUESTS);
        selectedCategory.put(player.getUniqueId(), category);
    }

    /**
     * Open the active quest view
     */
    public void openActiveQuestMenu(Player player, QuestCategory category) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        QuestProgress progress = data.getActiveQuest(category);

        if (progress == null) {
            openCategoryMenu(player, category);
            return;
        }

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null) {
            data.removeActiveQuest(category);
            openCategoryMenu(player, category);
            return;
        }

        String title = plugin.getConfigManager().getActiveQuestTitle();
        Inventory inv = Bukkit.createInventory(null, 27, title);

        // Quest info in center
        inv.setItem(13, createQuestItem(quest, progress));

        // Abandon button (if allowed)
        if (plugin.getConfigManager().allowAbandon()) {
            inv.setItem(11, createAbandonButton());
        }

        // Back button
        inv.setItem(22, createBackButton());

        // Fill empty slots
        fillEmptySlots(inv, Material.GRAY_STAINED_GLASS_PANE);

        player.openInventory(inv);
        openGUIs.put(player.getUniqueId(), GUIType.ACTIVE_QUEST);
        selectedCategory.put(player.getUniqueId(), category);
    }

    private ItemStack createCategoryItem(QuestCategory category, Player player) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        ItemStack item = new ItemStack(category.getIcon());
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(category.getColoredName() + " Quests");

        List<String> lore = new ArrayList<>();
        lore.add("");

        // Show category points
        int categoryPoints = data.getCategoryPoints(category);
        lore.add(ChatColor.AQUA + "Points: " + ChatColor.WHITE + categoryPoints);
        lore.add("");

        // Check if on cooldown
        if (data.isOnAbandonCooldown(category)) {
            lore.add(ChatColor.RED + "ON COOLDOWN");
            lore.add(ChatColor.GRAY + "Time remaining: " + ChatColor.YELLOW + data.getFormattedCooldown(category));
            lore.add("");
            lore.add(ChatColor.DARK_GRAY + "You abandoned a quest in this category.");
            lore.add(ChatColor.DARK_GRAY + "Wait for cooldown to expire.");
        }
        // Check for active quest
        else if (data.hasActiveQuest(category)) {
            QuestProgress progress = data.getActiveQuest(category);
            Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());

            lore.add(ChatColor.YELLOW + "Active Quest:");
            if (quest != null) {
                lore.add(ChatColor.WHITE + "  " + quest.getName());
                lore.add(ChatColor.GRAY + "  " + progress.getProgressBar(quest, 10) +
                        ChatColor.GRAY + " " + String.format("%.0f%%", progress.getProgressPercentage(quest)));
            }
            lore.add("");
            lore.add(ChatColor.YELLOW + "Click to view!");
        } else {
            lore.add(ChatColor.GRAY + "No active quest");
            lore.add("");
            lore.add(ChatColor.YELLOW + "Click to view!");
        }

        meta.setLore(lore);
        item.setItemMeta(meta);

        return item;
    }

    private ItemStack createQuestItem(Quest quest, QuestProgress progress) {
        ItemStack item = new ItemStack(quest.getDisplayMaterial());
        ItemMeta meta = item.getItemMeta();

        // Name with difficulty color
        meta.setDisplayName(quest.getDifficulty().getColor() + quest.getName());

        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + quest.getDescription());
        lore.add("");

        // Difficulty
        lore.add(ChatColor.WHITE + "Difficulty: " + quest.getDifficulty().getColoredName());

        // Progress (if active)
        if (progress != null) {
            lore.add("");
            lore.add(ChatColor.YELLOW + "Progress:");
            lore.add(ChatColor.WHITE + "  " + quest.getProgressDescription(progress.getCurrentProgress()));
            lore.add(ChatColor.GRAY + "  " + progress.getProgressBar(quest, 10) +
                    ChatColor.GRAY + " " + String.format("%.0f%%", progress.getProgressPercentage(quest)));
        } else {
            // Task info
            lore.add("");
            lore.add(ChatColor.YELLOW + "Task:");
            lore.add(ChatColor.WHITE + "  " + quest.getProgressDescription(0));
        }

        // Rewards
        lore.add("");
        lore.add(ChatColor.GOLD + "Rewards:");
        if (quest.getMoneyReward() > 0) {
            if (plugin.hasEconomy()) {
                lore.add(ChatColor.GREEN + "  $" + String.format("%.2f", quest.getMoneyReward()));
            } else {
                lore.add(ChatColor.GRAY + "  $" + String.format("%.2f", quest.getMoneyReward()) + " (Vault required)");
            }
        }
        if (quest.getPointsReward() > 0) {
            lore.add(ChatColor.AQUA + "  " + quest.getPointsReward() + " Quest Points");
        }

        // Action
        lore.add("");
        if (progress != null) {
            lore.add(ChatColor.GRAY + "Quest in progress...");
        } else {
            lore.add(ChatColor.GREEN + "Click to accept!");
        }

        meta.setLore(lore);
        item.setItemMeta(meta);

        return item;
    }

    private ItemStack createBackButton() {
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.RED + "Back");
        meta.setLore(Collections.singletonList(ChatColor.GRAY + "Return to previous menu"));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createAbandonButton() {
        ItemStack item = new ItemStack(Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.RED + "Abandon Quest");
        meta.setLore(Arrays.asList(
                ChatColor.GRAY + "Click to abandon this quest",
                ChatColor.DARK_RED + "Warning: Progress will be lost!"
        ));
        item.setItemMeta(meta);
        return item;
    }

    private void fillEmptySlots(Inventory inv, Material material) {
        ItemStack filler = new ItemStack(material);
        ItemMeta meta = filler.getItemMeta();
        meta.setDisplayName(" ");
        filler.setItemMeta(meta);

        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null) {
                inv.setItem(i, filler);
            }
        }
    }

    public GUIType getOpenGUI(UUID playerId) {
        return openGUIs.get(playerId);
    }

    public QuestCategory getSelectedCategory(UUID playerId) {
        return selectedCategory.get(playerId);
    }

    public void clearGUIData(UUID playerId) {
        openGUIs.remove(playerId);
        selectedCategory.remove(playerId);
    }

    public boolean hasOpenGUI(UUID playerId) {
        return openGUIs.containsKey(playerId);
    }
}
