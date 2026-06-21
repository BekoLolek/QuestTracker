# QuestTracker

A Minecraft Paper plugin with a multi-category quest system featuring item collection, movement, and combat challenges with scaling rewards, GUI menus, leaderboards, and Discord integration.

**Paper 1.21.4+ | Java 21**

## Features

- **Three Quest Categories** — Item (collecting, harvesting), Movement (running, swimming, jumping, crouching), and Combat (killing mobs and bosses).
- **Eight Quest Types** — `COLLECT_ITEM`, `KILL_MOB`, `KILL_BOSS`, `RUN_DISTANCE`, `SWIM_DISTANCE`, `JUMP`, `CROUCH_DISTANCE`, `PARKOUR_TIME`.
- **Three Difficulty Tiers** — Easy ($1,000 + 1 pt), Medium ($5,000 + 3 pts), Hard ($20,000 + 7 pts).
- **GUI Quest Menu** — Browse available quests per category, accept quests, and track progress through an inventory-based interface.
- **Quest Progress Tracking** — Real-time progress bars with percentages via action bar and commands.
- **Points System** — Global and per-category point tracking with leaderboards.
- **Monthly Winners** — Automatic snapshots of top performers each month.
- **Economy Integration** — Money rewards on completion via Vault.
- **Custom Command Rewards** — Run any console command on completion (vanilla *or* other plugins) with placeholder support, e.g. give items, grant XP, run crate keys, broadcast messages.
- **Discord Webhooks** — Weekly leaderboard posts and monthly winner announcements.
- **Statistics & Leaderboards** — Tracks total points, quests completed, per-category points, money earned, and more.
- **PlaceholderAPI Support** — 40+ placeholders for scoreboards, holograms, and displays.
- **Abandon & Cooldown** — Abandon active quests with a configurable cooldown (default 24 hours).
- **Hot-Reload** — Reload config and quest definitions without restarting.

## Commands

### Player Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/quest` | Open the quest menu | `questtracker.use` |
| `/quest menu` | Open the quest menu | `questtracker.use` |
| `/quest progress` | View active quest progress | `questtracker.use` |
| `/quest abandon <category>` | Abandon quest (24h cooldown) | `questtracker.use` |
| `/quest leaderboard [category] [page]` | View rankings | `questtracker.use` |
| `/quest stats` | View your own stats | `questtracker.stats` |
| `/quest stats <player>` | View another player's stats | `questtracker.stats.others` |
| `/quest stats top [stat]` | View top 10 leaderboard | `questtracker.stats` |
| `/quest help` | Show help | `questtracker.use` |

**Aliases:** `/questtracker`, `/qt`

### Admin Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/quest admin list` | List all loaded quests | `questtracker.admin` |
| `/quest admin info <questId>` | Show quest details | `questtracker.admin` |
| `/quest admin reset <player>` | Reset player data | `questtracker.admin` |
| `/quest admin setpoints <player> <amount>` | Set player points | `questtracker.admin` |
| `/quest admin winners [month]` | View monthly winners | `questtracker.admin` |
| `/quest admin recordwinners` | Force record winners | `questtracker.admin` |
| `/quest admin testdiscord` | Test Discord webhook | `questtracker.admin` |
| `/quest reload` | Reload config and quests | `questtracker.reload` |

## Permissions

| Permission | Description | Default |
|------------|-------------|---------|
| `questtracker.use` | Basic quest commands and menus | Everyone |
| `questtracker.admin` | Admin quest management | OP |
| `questtracker.reload` | Reload config and quests | OP |
| `questtracker.stats` | View own statistics | Everyone |
| `questtracker.stats.others` | View other players' stats | OP |

## Configuration

```yaml
quests:
  quests-per-category: 3         # Quests shown per category (one per difficulty)
  allow-abandon: true
  abandon-cooldown-hours: 24
  save-interval: 5               # Minutes between auto-saves

gui:
  main-menu-title: "&8&lQuest Menu"
  menu-size: 27                  # 9, 18, 27, 36, 45, or 54

sounds:
  menu-open: "BLOCK_CHEST_OPEN"
  quest-accept: "ENTITY_PLAYER_LEVELUP"
  quest-complete: "UI_TOAST_CHALLENGE_COMPLETE"
  quest-abandon: "ENTITY_VILLAGER_NO"

discord:
  enabled: false
  webhook-url: "https://discord.com/api/webhooks/..."
  server-name: "BekoLolek"

leaderboard:
  entries-per-page: 10
  cache-duration: 60             # Seconds
```

All messages fully customizable with `&` color codes.

## Quest Definitions

Quests are defined in `quests.yml`. Each entry is keyed by a unique quest id:

```yaml
quests:
  collect_diamond_hard:
    name: "Diamond Master"          # Display name
    description: "Mine 30 diamond ore"
    category: ITEM                  # ITEM | MOVEMENT | COMBAT
    type: COLLECT_ITEM              # See quest types below
    difficulty: HARD                # EASY | MEDIUM | HARD
    target: DIAMOND                 # Material (COLLECT_ITEM) or entity (KILL_MOB/KILL_BOSS)
    amount: 30                      # How many to collect / kill / jumps / blocks
    display-item: DIAMOND           # Icon shown in the GUI (optional)
    rewards:
      money: 20000
      points: 7

  kill_zombie_easy:
    name: "Zombie Hunter"
    description: "Kill 10 zombies"
    category: COMBAT
    type: KILL_MOB
    difficulty: EASY
    target: ZOMBIE
    amount: 10
    display-item: ROTTEN_FLESH
    rewards:
      money: 1000
      points: 1
```

**Quest types:** `COLLECT_ITEM`, `KILL_MOB`, `KILL_BOSS`, `RUN_DISTANCE`, `SWIM_DISTANCE`, `JUMP`, `CROUCH_DISTANCE`.
Movement and jump quests need only `amount` (no `target`).

## Rewards

Every quest's `rewards` block supports three optional keys, all granted on completion:

| Key | Description |
|-----|-------------|
| `money` | Vault money deposited to the player (requires an economy plugin). |
| `points` | QuestTracker points added to the player's category and global totals. |
| `commands` | A list of commands run from the **server console** on completion. Works with vanilla commands **and any other plugin's commands**. A leading `/` is optional. |

```yaml
rewards:
  money: 1000
  points: 1
  commands:
    - "levels addxp 200 %player%"          # another plugin's command
    - "give %player% diamond 5"            # vanilla command
    - "/broadcast %player% finished %quest%!"   # leading slash is fine
```

### Reward command placeholders

Commands are run from console with full permissions. The following placeholders are replaced before execution:

| Placeholder | Replaced with |
|-------------|---------------|
| `%player%` / `%player_name%` | The completing player's name |
| `%player_uuid%` | The player's UUID |
| `%quest%` | The quest's display name |
| `%quest_id%` | The quest's config id |
| `%category%` | `ITEM` / `MOVEMENT` / `COMBAT` |
| `%difficulty%` | `Easy` / `Medium` / `Hard` |
| `%points%` | The quest's points reward |
| `%money%` | The quest's money reward |

If **PlaceholderAPI** is installed, any PlaceholderAPI placeholder (e.g. `%vault_eco_balance%`) is also resolved. Each command is run independently — a single failing command is logged and the rest still execute.

## Data Storage

- **Per-player YAML files** — Active quests, progress, completed history, points, cooldowns
- **Monthly winners** — `monthlywinners.yml` with category snapshots
- **Statistics** — `stats.yml` with leaderboard data
- Auto-save every 5 minutes (configurable)

## Placeholders

Requires [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/). 40+ placeholders available including:

| Placeholder | Description |
|-------------|-------------|
| `%questtracker_stat_total_points%` | Player's total quest points |
| `%questtracker_stat_quests_completed%` | Player's completed quests |
| `%questtracker_stat_item_points%` | Points from item quests |
| `%questtracker_stat_movement_points%` | Points from movement quests |
| `%questtracker_stat_combat_points%` | Points from combat quests |
| `%questtracker_global_total_quests_completed%` | Server-wide completions |
| `%questtracker_global_most_popular_category%` | Most popular category |
| `%questtracker_top_<stat>_<pos>%` | Leaderboard player name |
| `%questtracker_topvalue_<stat>_<pos>%` | Leaderboard value |

## Dependencies

| Dependency | Required |
|------------|----------|
| [VersionAdapter](https://github.com/BekoLolek/VersionAdapter) | Yes |
| [Vault](https://www.spigotmc.org/resources/vault.34315/) | No (required for money rewards) |
| [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) | No |

## Installation

1. Place `QuestTracker.v1.1-BL.jar` in your server's `plugins/` folder.
2. Ensure `VersionAdapter.jar` is also in the `plugins/` folder.
3. (Optional) Add Vault + an economy plugin for money rewards.
4. Restart the server.
5. Edit `plugins/QuestTracker/config.yml` and `quests.yml` to customize.

## Part of the BekoLolek Plugin Ecosystem

Built by **Lolek** for the BekoLolek Minecraft network.
