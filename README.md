# QuestTracker

A comprehensive quest system plugin for Minecraft Paper/Spigot servers. QuestTracker provides an engaging progression system with multiple quest categories, rewards, leaderboards, and Discord integration.

## Features

- **Three Quest Categories**: Item Collection, Movement, and Combat quests
- **Difficulty Tiers**: Easy, Medium, and Hard quests with scaling rewards
- **Eight Quest Types**: Collect items, jump, run, swim, crouch, parkour time trials, kill mobs, and kill bosses
- **Interactive GUI**: Inventory-based menu system for browsing and accepting quests
- **Rewards System**: Money (via Vault), quest points, and custom command rewards
- **Leaderboards**: Track top players with multi-page leaderboards and monthly winners
- **Discord Integration**: Automatic weekly leaderboard posts via webhooks
- **PlaceholderAPI Support**: 40+ placeholders for scoreboards and holograms
- **Highly Configurable**: Customize quests, rewards, messages, and more

## Requirements

- **Minecraft Server**: Paper or Spigot 1.21.4+
- **Java**: 21 or higher
- **Maven**: 3.x (for building from source)

### Optional Dependencies

| Plugin | Purpose |
|--------|---------|
| [Vault](https://www.spigotmc.org/resources/vault.34315/) + Economy Plugin | Enable money rewards |
| [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) | Placeholder support for holograms/scoreboards |
| [Parkour](https://www.spigotmc.org/resources/parkour.23685/) | Parkour time trial quests |

## Installation

### Building from Source

```bash
git clone https://github.com/yourusername/QuestTracker.git
cd QuestTracker
mvn clean package
```

The compiled JAR will be at `target/QuestTracker-1.0.0.jar`

### Server Installation

1. Copy `QuestTracker-1.0.0.jar` to your server's `plugins/` folder
2. Start or restart the server
3. Edit configuration files in `plugins/QuestTracker/`
4. Run `/quest reload` to apply changes

## Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/quest` | Open the quest menu | questtracker.use |
| `/quest menu` | Open the quest menu | questtracker.use |
| `/quest progress` | View active quest progress | questtracker.use |
| `/quest stats` | View your statistics | questtracker.use |
| `/quest leaderboard [category] [page]` | View leaderboards | questtracker.use |
| `/quest abandon <category>` | Abandon an active quest | questtracker.use |
| `/quest help` | Show command help | questtracker.use |
| `/quest reload` | Reload configuration | questtracker.reload |
| `/quest admin` | Admin commands | questtracker.admin |

### Admin Commands

| Command | Description |
|---------|-------------|
| `/quest admin list` | List all loaded quests |
| `/quest admin info <questId>` | View quest details |
| `/quest admin reset <player>` | Reset player data |
| `/quest admin setpoints <player> <amount>` | Set player points |
| `/quest admin winners [month]` | View monthly winners |
| `/quest admin recordwinners` | Force record monthly winners |
| `/quest admin testdiscord` | Test Discord webhook |

## Permissions

| Permission | Description | Default |
|------------|-------------|---------|
| `questtracker.use` | Basic quest commands | All players |
| `questtracker.admin` | Admin commands | OP |
| `questtracker.reload` | Reload configuration | OP |

## Configuration

### config.yml

```yaml
settings:
  prefix: "&6[&eQuests&6] &r"
  debug: false

quests:
  quests-per-category: 3
  allow-abandon: true
  abandon-cooldown-hours: 24
  save-interval: 5

discord:
  enabled: false
  webhook-url: "YOUR_WEBHOOK_URL"
  server-name: "Your Server"
```

### Quest Configuration (quests.yml)

```yaml
kill_zombie_easy:
  name: "Zombie Hunter"
  description: "Kill 10 zombies"
  category: COMBAT
  difficulty: EASY
  type: KILL_MOB
  target: ZOMBIE
  amount: 10
  display-item: ROTTEN_FLESH
  rewards:
    money: 1000
    points: 1
```

### Quest Types

| Type | Description | Required Fields |
|------|-------------|-----------------|
| `COLLECT_ITEM` | Collect specific items | `target` (Material), `amount` |
| `JUMP` | Jump a number of times | `amount` |
| `RUN_DISTANCE` | Run a distance (blocks) | `amount` |
| `SWIM_DISTANCE` | Swim a distance | `amount` |
| `CROUCH_DISTANCE` | Crouch-walk a distance | `amount` |
| `PARKOUR_TIME` | Complete parkour course | `target` (course name), `time-limit` |
| `KILL_MOB` | Kill specific mobs | `target` (EntityType), `amount` |
| `KILL_BOSS` | Kill boss mobs | `target` (EntityType), `amount` |

## Placeholders

Requires [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/)

### Player Statistics
- `%questtracker_points%` - Total quest points
- `%questtracker_completed%` - Total quests completed
- `%questtracker_points_item%` - Item category points
- `%questtracker_points_movement%` - Movement category points
- `%questtracker_points_combat%` - Combat category points

### Active Quests
- `%questtracker_active_item%` - Active item quest name
- `%questtracker_active_movement%` - Active movement quest name
- `%questtracker_active_combat%` - Active combat quest name

### Progress
- `%questtracker_progress_item%` - Item quest progress (e.g., "5/10")
- `%questtracker_progress_movement%` - Movement quest progress
- `%questtracker_progress_combat%` - Combat quest progress

### Leaderboards
- `%questtracker_top_total_1_name%` - #1 player name (total points)
- `%questtracker_top_total_1_points%` - #1 player points
- `%questtracker_top_item_1_name%` - #1 player name (item category)
- `%questtracker_rank_total%` - Your rank (total points)

### Monthly Winners
- `%questtracker_monthly_total_1_name%` - Monthly #1 player name
- `%questtracker_monthly_total_1_points%` - Monthly #1 player points

## Project Structure

```
src/main/java/com/terranova/questtracker/
├── QuestTracker.java          # Main plugin class
├── commands/
│   └── QuestCommand.java      # Command handler
├── config/
│   └── ConfigManager.java     # Configuration management
├── data/
│   ├── PlayerData.java        # Player quest state
│   └── PlayerDataManager.java # Data persistence
├── quests/
│   ├── Quest.java             # Quest definition
│   ├── QuestType.java         # Quest type enum
│   ├── QuestCategory.java     # Category enum
│   ├── QuestDifficulty.java   # Difficulty enum
│   ├── QuestProgress.java     # Progress tracking
│   └── QuestManager.java      # Quest management
├── gui/
│   └── GUIManager.java        # Menu system
├── listeners/
│   ├── PlayerListener.java    # Join/quit events
│   ├── GUIListener.java       # Menu interactions
│   ├── ItemListener.java      # Item collection
│   ├── MovementListener.java  # Movement tracking
│   └── CombatListener.java    # Combat tracking
├── leaderboard/
│   ├── LeaderboardManager.java
│   └── MonthlyWinnersManager.java
├── discord/
│   ├── DiscordWebhookManager.java
│   └── WeeklySnapshotManager.java
└── hooks/
    ├── VaultHook.java
    ├── PlaceholderAPIHook.java
    └── ParkourHook.java
```

## Default Rewards

| Difficulty | Money | Points |
|------------|-------|--------|
| Easy | $1,000 | 1 |
| Medium | $5,000 | 3 |
| Hard | $20,000 | 7 |

## Discord Integration

QuestTracker can automatically post weekly leaderboards to Discord via webhooks.

1. Create a webhook in your Discord server
2. Add the webhook URL to `config.yml`
3. Enable Discord integration
4. Leaderboards post automatically every Sunday at midnight

Test your webhook with `/quest admin testdiscord`

## Support

For issues and feature requests, please open an issue on [GitHub](https://github.com/yourusername/QuestTracker/issues).

## License

This project is proprietary software developed for TerraNova.

## Version

- **Current Version**: 1.0.0
- **Minecraft Version**: 1.21.4
- **Java Version**: 21
