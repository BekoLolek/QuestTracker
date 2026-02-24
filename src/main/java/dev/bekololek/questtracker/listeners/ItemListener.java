package dev.bekololek.questtracker.listeners;

import dev.bekololek.questtracker.Main;
import dev.bekololek.questtracker.data.PlayerData;
import dev.bekololek.questtracker.quests.*;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ItemListener implements Listener {

    private final Main plugin;

    // Tracks player-placed blocks (format: "world:x:y:z")
    private final Set<String> playerPlacedBlocks = new HashSet<>();

    // Maps quest target materials to the blocks that yield them
    private static final Map<Material, Set<Material>> ITEM_TO_BLOCKS = new HashMap<>();

    // All block types we track for quests
    private static final Set<Material> TRACKED_BLOCKS = new HashSet<>();

    // Materials that require the crop to be fully grown
    private static final Set<Material> AGEABLE_CROPS = new HashSet<>();

    static {
        AGEABLE_CROPS.add(Material.WHEAT);
        AGEABLE_CROPS.add(Material.CARROTS);
        AGEABLE_CROPS.add(Material.POTATOES);
        AGEABLE_CROPS.add(Material.BEETROOTS);

        // Crops
        addItemBlock(Material.WHEAT, Material.WHEAT);
        addItemBlock(Material.CARROT, Material.CARROTS);
        addItemBlock(Material.POTATO, Material.POTATOES);
        addItemBlock(Material.BEETROOT, Material.BEETROOTS);

        // Flowers
        addItemBlock(Material.POPPY, Material.POPPY);
        addItemBlock(Material.DANDELION, Material.DANDELION);
        addItemBlock(Material.BLUE_ORCHID, Material.BLUE_ORCHID);
        addItemBlock(Material.ALLIUM, Material.ALLIUM);
        addItemBlock(Material.CORNFLOWER, Material.CORNFLOWER);
        addItemBlock(Material.LILY_OF_THE_VALLEY, Material.LILY_OF_THE_VALLEY);
        addItemBlock(Material.SUNFLOWER, Material.SUNFLOWER);

        // Logs
        addItemBlock(Material.OAK_LOG, Material.OAK_LOG);
        addItemBlock(Material.BIRCH_LOG, Material.BIRCH_LOG);
        addItemBlock(Material.SPRUCE_LOG, Material.SPRUCE_LOG);
        addItemBlock(Material.JUNGLE_LOG, Material.JUNGLE_LOG);
        addItemBlock(Material.ACACIA_LOG, Material.ACACIA_LOG);
        addItemBlock(Material.DARK_OAK_LOG, Material.DARK_OAK_LOG);
        addItemBlock(Material.CHERRY_LOG, Material.CHERRY_LOG);
        addItemBlock(Material.MANGROVE_LOG, Material.MANGROVE_LOG);

        // Stone types
        addItemBlock(Material.COBBLESTONE, Material.STONE);
        addItemBlock(Material.COBBLESTONE, Material.COBBLESTONE);
        addItemBlock(Material.NETHERRACK, Material.NETHERRACK);

        // Ores — raw materials from ore blocks
        addItemBlock(Material.RAW_IRON, Material.IRON_ORE);
        addItemBlock(Material.RAW_IRON, Material.DEEPSLATE_IRON_ORE);
        addItemBlock(Material.COAL, Material.COAL_ORE);
        addItemBlock(Material.COAL, Material.DEEPSLATE_COAL_ORE);
        addItemBlock(Material.RAW_COPPER, Material.COPPER_ORE);
        addItemBlock(Material.RAW_COPPER, Material.DEEPSLATE_COPPER_ORE);
        addItemBlock(Material.QUARTZ, Material.NETHER_QUARTZ_ORE);
        addItemBlock(Material.RAW_GOLD, Material.GOLD_ORE);
        addItemBlock(Material.RAW_GOLD, Material.DEEPSLATE_GOLD_ORE);
        addItemBlock(Material.RAW_GOLD, Material.NETHER_GOLD_ORE);
        addItemBlock(Material.DIAMOND, Material.DIAMOND_ORE);
        addItemBlock(Material.DIAMOND, Material.DEEPSLATE_DIAMOND_ORE);
    }

    private static void addItemBlock(Material item, Material block) {
        ITEM_TO_BLOCKS.computeIfAbsent(item, k -> new HashSet<>()).add(block);
        TRACKED_BLOCKS.add(block);
    }

    public ItemListener(Main plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Block block = event.getBlock();
        Material blockType = block.getType();

        // Don't track crops — farming IS planting seeds and harvesting
        if (AGEABLE_CROPS.contains(blockType)) return;

        if (!TRACKED_BLOCKS.contains(blockType)) return;

        playerPlacedBlocks.add(getBlockKey(block.getLocation()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        String blockKey = getBlockKey(block.getLocation());

        boolean wasPlayerPlaced = playerPlacedBlocks.remove(blockKey);
        if (wasPlayerPlaced) return;

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        QuestProgress progress = data.getActiveQuest(QuestCategory.ITEM);

        if (progress == null) return;

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null || quest.getType() != QuestType.COLLECT_ITEM) return;

        Material targetMaterial = quest.getTargetMaterial();
        Material blockType = block.getType();

        if (!isValidBlockForItem(targetMaterial, blockType)) return;

        // For crops, check if fully grown
        if (AGEABLE_CROPS.contains(blockType)) {
            BlockData blockData = block.getBlockData();
            if (blockData instanceof Ageable ageable) {
                if (ageable.getAge() < ageable.getMaximumAge()) {
                    return;
                }
            }
        }

        int oldProgress = progress.getCurrentProgress();
        progress.incrementProgress(1);
        int newProgress = progress.getCurrentProgress();
        int targetAmount = quest.getTargetAmount();

        if (newProgress >= targetAmount) {
            plugin.getQuestManager().completeQuest(player, quest);
        } else {
            sendProgressMessage(player, quest, progress, oldProgress);
        }
    }

    private String getBlockKey(Location loc) {
        return loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
    }

    private boolean isValidBlockForItem(Material targetItem, Material blockType) {
        Set<Material> validBlocks = ITEM_TO_BLOCKS.get(targetItem);
        return validBlocks != null && validBlocks.contains(blockType);
    }

    private void sendProgressMessage(Player player, Quest quest, QuestProgress progress, int oldProgress) {
        double percentage = progress.getProgressPercentage(quest);
        double previousPercentage = (oldProgress * 100.0) / quest.getTargetAmount();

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
