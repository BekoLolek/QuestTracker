package dev.bekololek.questtracker.managers;

import dev.bekololek.questtracker.Main;
import dev.bekololek.questtracker.quests.Quest;
import dev.bekololek.questtracker.quests.QuestCategory;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class StatsManager {

    private final Main plugin;
    private final File statsFile;
    private final Map<UUID, PlayerStats> players = new HashMap<>();

    // ── Stat schema ────────────────────────────────────────────────────────────
    // Defines every stat the website can render. Order here = display order.
    // Types: "int", "double", "string" — must match what is stored in the file.

    private static final List<StatDef> PLAYER_SCHEMA = List.of(
            new StatDef("quests_completed",   "Quests Completed",      "int",    null,       true),
            new StatDef("quests_abandoned",    "Quests Abandoned",      "int",    null,       true),
            new StatDef("total_points",        "Total Points",          "int",    null,       true),
            new StatDef("item_points",         "Item Points",           "int",    null,       true),
            new StatDef("movement_points",     "Movement Points",       "int",    null,       true),
            new StatDef("combat_points",       "Combat Points",         "int",    null,       true),
            new StatDef("money_earned",        "Money Earned",          "double", "currency", true),
            new StatDef("favorite_category",   "Favorite Category",     "string", null,       false)
    );

    private static final List<StatDef> GLOBAL_SCHEMA = List.of(
            new StatDef("total_quests_completed",  "Total Quests Completed",  "int",    null,       false),
            new StatDef("total_points_awarded",    "Total Points Awarded",    "int",    null,       false),
            new StatDef("total_money_rewarded",    "Total Money Rewarded",    "double", "currency", false),
            new StatDef("most_active_player",      "Most Active Player",      "string", null,       false),
            new StatDef("most_popular_category",   "Most Popular Category",   "string", null,       false)
    );

    record StatDef(String key, String label, String type, String unit, boolean leaderboard) {}

    public StatsManager(Main plugin) {
        this.plugin = plugin;
        this.statsFile = new File(plugin.getDataFolder(), "stats.yml");
    }

    // ── Data class ─────────────────────────────────────────────────────────────

    public static class PlayerStats {
        String name;
        int questsCompleted;
        int questsAbandoned;
        int totalPoints;
        int itemPoints;
        int movementPoints;
        int combatPoints;
        double moneyEarned;

        String favoriteCategory() {
            int max = Math.max(itemPoints, Math.max(movementPoints, combatPoints));
            if (max == 0) return "None";
            if (max == itemPoints) return "Item";
            if (max == movementPoints) return "Movement";
            return "Combat";
        }
    }

    // ── Load / Save ────────────────────────────────────────────────────────────

    public void load() {
        if (!statsFile.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(statsFile);

        ConfigurationSection playersSection = yaml.getConfigurationSection("players");
        if (playersSection == null) return;

        for (String uuidStr : playersSection.getKeys(false)) {
            UUID uuid;
            try { uuid = UUID.fromString(uuidStr); }
            catch (IllegalArgumentException e) { continue; }

            ConfigurationSection sec = playersSection.getConfigurationSection(uuidStr);
            if (sec == null) continue;

            PlayerStats ps = new PlayerStats();
            ps.name = sec.getString("name", "Unknown");
            ps.questsCompleted = sec.getInt("quests_completed", 0);
            ps.questsAbandoned = sec.getInt("quests_abandoned", 0);
            ps.totalPoints = sec.getInt("total_points", 0);
            ps.itemPoints = sec.getInt("item_points", 0);
            ps.movementPoints = sec.getInt("movement_points", 0);
            ps.combatPoints = sec.getInt("combat_points", 0);
            ps.moneyEarned = sec.getDouble("money_earned", 0);
            players.put(uuid, ps);
        }
        plugin.getLogger().info("Loaded stats for " + players.size() + " players.");
    }

    public void save() {
        saveToYaml(true);
    }

    /** Synchronous save — use during onDisable when async tasks cannot be scheduled. */
    public void saveSync() {
        saveToYaml(false);
    }

    private void saveToYaml(boolean async) {
        YamlConfiguration yaml = new YamlConfiguration();

        // ── Plugin identity ────────────────────────────────────────────────────
        yaml.set("plugin", "QuestTracker");
        yaml.set("version", 1);

        // ── Schema (player stats) ──────────────────────────────────────────────
        for (StatDef def : PLAYER_SCHEMA) {
            String base = "schema.player." + def.key();
            yaml.set(base + ".label", def.label());
            yaml.set(base + ".type", def.type());
            if (def.unit() != null) yaml.set(base + ".unit", def.unit());
            yaml.set(base + ".leaderboard", def.leaderboard());
        }

        // ── Schema (global stats) ──────────────────────────────────────────────
        for (StatDef def : GLOBAL_SCHEMA) {
            String base = "schema.global." + def.key();
            yaml.set(base + ".label", def.label());
            yaml.set(base + ".type", def.type());
            if (def.unit() != null) yaml.set(base + ".unit", def.unit());
        }

        // ── Global values (pre-computed, raw typed) ────────────────────────────
        yaml.set("global.total_quests_completed", players.values().stream().mapToInt(p -> p.questsCompleted).sum());
        yaml.set("global.total_points_awarded", players.values().stream().mapToInt(p -> p.totalPoints).sum());
        yaml.set("global.total_money_rewarded", players.values().stream().mapToDouble(p -> p.moneyEarned).sum());
        yaml.set("global.most_active_player", computeMostActivePlayer());
        yaml.set("global.most_popular_category", computeMostPopularCategory());

        // ── Player data (raw typed, matches schema) ────────────────────────────
        for (var entry : players.entrySet()) {
            String path = "players." + entry.getKey().toString();
            PlayerStats ps = entry.getValue();
            yaml.set(path + ".name", ps.name);
            yaml.set(path + ".quests_completed", ps.questsCompleted);
            yaml.set(path + ".quests_abandoned", ps.questsAbandoned);
            yaml.set(path + ".total_points", ps.totalPoints);
            yaml.set(path + ".item_points", ps.itemPoints);
            yaml.set(path + ".movement_points", ps.movementPoints);
            yaml.set(path + ".combat_points", ps.combatPoints);
            yaml.set(path + ".money_earned", ps.moneyEarned);
            yaml.set(path + ".favorite_category", ps.favoriteCategory());
        }

        if (async) {
            new BukkitRunnable() {
                @Override
                public void run() {
                    try {
                        yaml.save(statsFile);
                    } catch (IOException e) {
                        plugin.getLogger().log(Level.SEVERE, "Failed to save stats.yml", e);
                    }
                }
            }.runTaskAsynchronously(plugin);
        } else {
            try {
                yaml.save(statsFile);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save stats.yml", e);
            }
        }
    }

    public void startAutoSave() {
        new BukkitRunnable() {
            @Override
            public void run() { save(); }
        }.runTaskTimer(plugin, 6000L, 6000L); // every 5 minutes
    }

    // ── Recording ──────────────────────────────────────────────────────────────

    private PlayerStats getOrCreate(Player player) {
        PlayerStats ps = players.computeIfAbsent(player.getUniqueId(), k -> new PlayerStats());
        ps.name = player.getName();
        return ps;
    }

    public void recordQuestComplete(Player player, Quest quest) {
        PlayerStats ps = getOrCreate(player);
        ps.questsCompleted++;
        ps.totalPoints += quest.getPointsReward();
        ps.moneyEarned += quest.getMoneyReward();

        switch (quest.getCategory()) {
            case ITEM -> ps.itemPoints += quest.getPointsReward();
            case MOVEMENT -> ps.movementPoints += quest.getPointsReward();
            case COMBAT -> ps.combatPoints += quest.getPointsReward();
        }
    }

    public void recordQuestAbandon(Player player) {
        PlayerStats ps = getOrCreate(player);
        ps.questsAbandoned++;
    }

    /** Update cached name on join. */
    public void updateName(Player player) {
        PlayerStats ps = players.get(player.getUniqueId());
        if (ps != null) ps.name = player.getName();
    }

    // ── Per-player stat access (formatted for in-game display) ─────────────────

    public Object getPlayerStat(UUID uuid, String statName) {
        PlayerStats ps = players.get(uuid);
        if (ps == null) return statDefault(statName);
        return switch (statName.toLowerCase()) {
            case "quests_completed" -> ps.questsCompleted;
            case "quests_abandoned" -> ps.questsAbandoned;
            case "total_points" -> ps.totalPoints;
            case "item_points" -> ps.itemPoints;
            case "movement_points" -> ps.movementPoints;
            case "combat_points" -> ps.combatPoints;
            case "money_earned" -> String.format("%.2f", ps.moneyEarned);
            case "favorite_category" -> ps.favoriteCategory();
            default -> 0;
        };
    }

    private Object statDefault(String statName) {
        return switch (statName.toLowerCase()) {
            case "favorite_category" -> "None";
            case "money_earned" -> "0.00";
            default -> 0;
        };
    }

    // ── Global stat access (formatted for in-game display) ─────────────────────

    public Object getGlobalStat(String statName) {
        return switch (statName.toLowerCase()) {
            case "total_quests_completed" -> players.values().stream().mapToInt(p -> p.questsCompleted).sum();
            case "total_points_awarded" -> players.values().stream().mapToInt(p -> p.totalPoints).sum();
            case "total_money_rewarded" -> String.format("%.2f", players.values().stream().mapToDouble(p -> p.moneyEarned).sum());
            case "most_active_player" -> computeMostActivePlayer();
            case "most_popular_category" -> computeMostPopularCategory();
            default -> 0;
        };
    }

    private String computeMostActivePlayer() {
        return players.values().stream()
                .max((a, b) -> Integer.compare(a.questsCompleted, b.questsCompleted))
                .map(ps -> ps.name)
                .orElse("None");
    }

    private String computeMostPopularCategory() {
        int item = players.values().stream().mapToInt(p -> p.itemPoints).sum();
        int movement = players.values().stream().mapToInt(p -> p.movementPoints).sum();
        int combat = players.values().stream().mapToInt(p -> p.combatPoints).sum();

        int max = Math.max(item, Math.max(movement, combat));
        if (max == 0) return "None";
        if (max == item) return "Item";
        if (max == movement) return "Movement";
        return "Combat";
    }

    // ── Leaderboard ────────────────────────────────────────────────────────────

    /** Returns top players sorted descending by the given stat. Each entry is name -> value. */
    public List<Map.Entry<String, Number>> getTopPlayers(String statName, int limit) {
        List<Map.Entry<String, Number>> list = new ArrayList<>();
        for (var entry : players.entrySet()) {
            PlayerStats ps = entry.getValue();
            Number value = switch (statName.toLowerCase()) {
                case "quests_completed" -> ps.questsCompleted;
                case "quests_abandoned" -> ps.questsAbandoned;
                case "total_points" -> ps.totalPoints;
                case "item_points" -> ps.itemPoints;
                case "movement_points" -> ps.movementPoints;
                case "combat_points" -> ps.combatPoints;
                case "money_earned" -> ps.moneyEarned;
                default -> 0;
            };
            list.add(new AbstractMap.SimpleEntry<>(ps.name, value));
        }
        list.sort((a, b) -> Double.compare(b.getValue().doubleValue(), a.getValue().doubleValue()));
        return list.subList(0, Math.min(limit, list.size()));
    }

    /** Valid stat names for leaderboard display (derived from schema). */
    public static List<String> leaderboardStats() {
        return PLAYER_SCHEMA.stream().filter(StatDef::leaderboard).map(StatDef::key).toList();
    }

    /** Human-readable label for a stat name (derived from schema). */
    public static String statLabel(String statName) {
        for (StatDef def : PLAYER_SCHEMA) {
            if (def.key().equals(statName.toLowerCase())) return def.label();
        }
        for (StatDef def : GLOBAL_SCHEMA) {
            if (def.key().equals(statName.toLowerCase())) return def.label();
        }
        return statName;
    }
}
