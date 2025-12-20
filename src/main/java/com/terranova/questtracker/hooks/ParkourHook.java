package com.terranova.questtracker.hooks;

import com.terranova.questtracker.QuestTracker;
import com.terranova.questtracker.data.PlayerData;
import com.terranova.questtracker.quests.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

/**
 * Hook for steve4744's Parkour plugin
 * https://github.com/A5H73Y/Parkour
 *
 * This hooks into the Parkour plugin events to track parkour quest completion.
 * Uses reflection to avoid compile-time dependency on Parkour.
 */
public class ParkourHook {

    private final QuestTracker plugin;
    private Plugin parkourPlugin;
    private boolean hooked = false;

    public ParkourHook(QuestTracker plugin) {
        this.plugin = plugin;
        this.parkourPlugin = Bukkit.getPluginManager().getPlugin("Parkour");
    }

    public void registerListeners() {
        if (parkourPlugin == null) {
            plugin.getLogger().warning("Parkour plugin not found!");
            return;
        }

        // Register our listener that catches Parkour events via Bukkit event system
        Bukkit.getPluginManager().registerEvents(new ParkourEventListener(), plugin);
        hooked = true;
        plugin.getLogger().info("Registered Parkour event listener!");
    }

    public boolean isHooked() {
        return hooked;
    }

    /**
     * Handle parkour completion for a player
     */
    public void handleParkourCompletion(Player player, String courseName, long timeMillis) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        // Check for parkour quest
        QuestProgress progress = data.getActiveQuest(QuestCategory.MOVEMENT);
        if (progress == null) return;

        Quest quest = plugin.getQuestManager().getQuest(progress.getQuestId());
        if (quest == null || quest.getType() != QuestType.PARKOUR_TIME) return;

        // Check if this is the right course
        String targetCourse = quest.getParkourCourse();
        if (targetCourse != null && !targetCourse.equalsIgnoreCase(courseName) &&
                !targetCourse.equals("*") && !targetCourse.equalsIgnoreCase("any")) {
            return;
        }

        // Check if time is within limit
        int timeLimitSeconds = quest.getTimeLimit();
        double timeSeconds = timeMillis / 1000.0;

        if (timeSeconds <= timeLimitSeconds) {
            // Quest completed!
            progress.setCompleted(true);
            plugin.getQuestManager().completeQuest(player, quest);
        } else {
            // Time too slow
            player.sendMessage(plugin.getConfigManager().getPrefix() +
                    "§cYou completed the parkour in §e" + String.format("%.2f", timeSeconds) +
                    "§c seconds. You need to complete it in under §e" + timeLimitSeconds + "§c seconds!");
        }
    }

    /**
     * Generic event listener that catches Parkour plugin events using reflection
     */
    private class ParkourEventListener implements Listener {

        public ParkourEventListener() {
            // Also register for the Parkour-specific event if available
            registerParkourEvent();
        }

        private void registerParkourEvent() {
            try {
                // Try to find the PlayerFinishCourseEvent class
                Class<?> eventClass = null;
                String[] possiblePackages = {
                        "io.github.a5h73y.parkour.event.PlayerFinishCourseEvent",
                        "me.a5h73y.parkour.event.PlayerFinishCourseEvent"
                };

                for (String className : possiblePackages) {
                    try {
                        eventClass = Class.forName(className);
                        break;
                    } catch (ClassNotFoundException ignored) {}
                }

                if (eventClass != null) {
                    // Register a dynamic listener for the Parkour event
                    final Class<?> finalEventClass = eventClass;
                    Bukkit.getPluginManager().registerEvent(
                            (Class<? extends org.bukkit.event.Event>) eventClass,
                            this,
                            EventPriority.MONITOR,
                            (listener, event) -> {
                                try {
                                    handleParkourEvent(event, finalEventClass);
                                } catch (Exception e) {
                                    plugin.getLogger().warning("Error handling Parkour event: " + e.getMessage());
                                }
                            },
                            plugin,
                            true
                    );
                    plugin.getLogger().info("Successfully registered for Parkour finish events!");
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Could not register Parkour event listener: " + e.getMessage());
            }
        }

        private void handleParkourEvent(org.bukkit.event.Event event, Class<?> eventClass) {
            try {
                // Use reflection to get event data
                Method getPlayer = eventClass.getMethod("getPlayer");
                Method getCourseName = eventClass.getMethod("getCourseName");
                Method getTime = eventClass.getMethod("getTime");

                Player player = (Player) getPlayer.invoke(event);
                String courseName = (String) getCourseName.invoke(event);
                long time = (Long) getTime.invoke(event);

                handleParkourCompletion(player, courseName, time);

            } catch (Exception e) {
                plugin.getLogger().warning("Error extracting Parkour event data: " + e.getMessage());
            }
        }

        /**
         * Fallback: Listen for parkour-related commands as a backup detection method
         * This won't track time accurately but can serve as a last resort
         */
        @EventHandler(priority = EventPriority.MONITOR)
        public void onCommand(PlayerCommandPreprocessEvent event) {
            // This could be used to detect manual course completion
            // but the event-based approach above is preferred
        }
    }
}
