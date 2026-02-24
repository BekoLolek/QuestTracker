package dev.bekololek.questtracker.gui;

import dev.bekololek.questtracker.Main;
import dev.bekololek.questtracker.data.PlayerData;
import dev.bekololek.questtracker.quests.*;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class GUIManager {

    private final Main plugin;
    private final Map<UUID, GUIType> openGUIs;
    private final Map<UUID, QuestCategory> selectedCategory;

    public GUIManager(Main plugin) {
        this.plugin = plugin;
        this.openGUIs = new HashMap<>();
        this.selectedCategory = new HashMap<>();
    }

    public enum GUIType {
        MAIN_MENU,
        CATEGORY_QUESTS,
        ACTIVE_QUEST
    }

    public void openMainMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27,
                plugin.getConfigManager().getMainMenuTitle());

        inv.setItem(11, createCategoryItem(QuestCategory.ITEM, player));
        inv.setItem(13, createCategoryItem(QuestCategory.MOVEMENT, player));
        inv.setItem(15, createCategoryItem(QuestCategory.COMBAT, player));

        fillEmptySlots(inv, Material.GRAY_STAINED_GLASS_PANE);

        player.openInventory(inv);
        openGUIs.put(player.getUniqueId(), GUIType.MAIN_MENU);
    }

    public void openCategoryMenu(Player player, QuestCategory category) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        if (data.hasActiveQuest(category)) {
            openActiveQuestMenu(player, category);
            return;
        }

        if (data.isOnAbandonCooldown(category)) {
            openCooldownMenu(player, category);
            return;
        }

        String title = plugin.getConfigManager().getCategoryMenuTitle(category.getDisplayName());
        Inventory inv = Bukkit.createInventory(null, 27, title);

        List<Quest> availableQuests = plugin.getQuestManager()
                .getAvailableQuestsForPlayer(player.getUniqueId(), category);

        availableQuests.sort(Comparator.comparingInt(q -> q.getDifficulty().getLevel()));

        int[] slots = {11, 13, 15};
        for (int i = 0; i < availableQuests.size() && i < slots.length; i++) {
            inv.setItem(slots[i], createQuestItem(availableQuests.get(i), null));
        }

        inv.setItem(22, createBackButton());
        fillEmptySlots(inv, Material.GRAY_STAINED_GLASS_PANE);

        player.openInventory(inv);
        openGUIs.put(player.getUniqueId(), GUIType.CATEGORY_QUESTS);
        selectedCategory.put(player.getUniqueId(), category);
    }

    public void openCooldownMenu(Player player, QuestCategory category) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        String title = ChatColor.DARK_RED + "" + ChatColor.BOLD + "Category on Cooldown";
        Inventory inv = Bukkit.createInventory(null, 27, title);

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

        inv.setItem(22, createBackButton());
        fillEmptySlots(inv, Material.RED_STAINED_GLASS_PANE);

        player.openInventory(inv);
        openGUIs.put(player.getUniqueId(), GUIType.CATEGORY_QUESTS);
        selectedCategory.put(player.getUniqueId(), category);
    }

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

        inv.setItem(13, createQuestItem(quest, progress));

        if (plugin.getConfigManager().allowAbandon()) {
            inv.setItem(11, createAbandonButton());
        }

        inv.setItem(22, createBackButton());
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

        int categoryPoints = data.getCategoryPoints(category);
        lore.add(ChatColor.AQUA + "Points: " + ChatColor.WHITE + categoryPoints);
        lore.add("");

        if (data.isOnAbandonCooldown(category)) {
            lore.add(ChatColor.RED + "ON COOLDOWN");
            lore.add(ChatColor.GRAY + "Time remaining: " + ChatColor.YELLOW + data.getFormattedCooldown(category));
            lore.add("");
            lore.add(ChatColor.DARK_GRAY + "You abandoned a quest in this category.");
            lore.add(ChatColor.DARK_GRAY + "Wait for cooldown to expire.");
        } else if (data.hasActiveQuest(category)) {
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
        meta.setDisplayName(quest.getDifficulty().getColor() + quest.getName());

        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + quest.getDescription());
        lore.add("");
        lore.add(ChatColor.WHITE + "Difficulty: " + quest.getDifficulty().getColoredName());

        if (progress != null) {
            lore.add("");
            lore.add(ChatColor.YELLOW + "Progress:");
            lore.add(ChatColor.WHITE + "  " + quest.getProgressDescription(progress.getCurrentProgress()));
            lore.add(ChatColor.GRAY + "  " + progress.getProgressBar(quest, 10) +
                    ChatColor.GRAY + " " + String.format("%.0f%%", progress.getProgressPercentage(quest)));
        } else {
            lore.add("");
            lore.add(ChatColor.YELLOW + "Task:");
            lore.add(ChatColor.WHITE + "  " + quest.getProgressDescription(0));
        }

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

    public GUIType getOpenGUI(UUID playerId) { return openGUIs.get(playerId); }
    public QuestCategory getSelectedCategory(UUID playerId) { return selectedCategory.get(playerId); }

    public void clearGUIData(UUID playerId) {
        openGUIs.remove(playerId);
        selectedCategory.remove(playerId);
    }

    public boolean hasOpenGUI(UUID playerId) { return openGUIs.containsKey(playerId); }
}
