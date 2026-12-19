<p align="center">
  <img src=".github/icon.png" alt="RexDuels logo" width="128">
</p>

# RexDuels

1v1 duels for Paper, Purpur, and Folia. Challenge a player with `/duel <player>`, pick a kit, and fight in an arena. Inventories are saved before the duel and given back after it, even if the server crashes.

<p>
  <img src="https://img.shields.io/badge/Minecraft-1.21%2B-62B47A?style=for-the-badge" alt="Minecraft 1.21+">
  <img src="https://img.shields.io/badge/Java-21-blue?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21">
</p>

## Features

- Requests with clickable Accept and Deny buttons, and a timeout
- Kit menu, or pick a kit in the command
- Kits written in `kits.yml` or saved from your own inventory with `/duel kit save`
- Several arenas with two spawns each; a free one is picked at random
- Countdown with titles while players can't walk
- Inventory, location, health, hunger, XP, effects and game mode are saved and given back
- Saved state is kept on disk, so a crash or a quit never loses items
- Optional Vault wager both players put up, with min, max and tax
- No death screen: the losing hit ends the duel (a held totem still works)
- Outsiders can't hit duelists, and commands are blocked during a duel
- Time limit with a draw
- Stats: wins, losses, draws, win rate, current and best streak, `/duel top`
- PlaceholderAPI placeholders, including a top list
- Folia safe

## Requirements

- Java 21
- Paper, Purpur, or Folia 1.21+
- Vault and an economy plugin, only for wagers
- PlaceholderAPI, only for placeholders

## Install

1. Put the jar in `plugins/`
2. Restart
3. `/duel arena create main`, then `/duel arena setspawn main 1` and `/duel arena setspawn main 2` on the two spawns
4. Edit `plugins/RexDuels/kits.yml` or save kits with `/duel kit save <name>`
5. Run `/duel reload`

## Commands

| Command | Permission |
|---|---|
| `/duel <player> [kit] [wager]` | `rexduels.use` |
| `/duel accept\|deny [player]` | `rexduels.use` |
| `/duel cancel [player]` | `rexduels.use` |
| `/duel forfeit` | `rexduels.use` |
| `/duel stats [player]` | `rexduels.use` |
| `/duel top` | `rexduels.use` |
| `/duel kits` | `rexduels.use` |
| `/duel toggle` | `rexduels.toggle` |
| `/duel arena create\|setspawn\|delete\|enable\|disable\|tp\|list` | `rexduels.admin` |
| `/duel kit save\|delete\|list` | `rexduels.admin` |
| `/duel stop <player>` | `rexduels.admin` |
| `/duel reload` | `rexduels.admin` |

Aliases: `/rexduels`, `/duels`, `/rduel`

## Placeholders

`%rexduels_wins%`, `%rexduels_losses%`, `%rexduels_streak%`, `%rexduels_best_streak%`, `%rexduels_win_rate%`, `%rexduels_in_duel%`, `%rexduels_opponent%`, `%rexduels_top_1_name%` and more. See `docs/reference/placeholders.md`.

## Building

```
mvn clean package
```

The jar is in `target/`.

## License

Licensed under the [GNU Affero General Public License v3.0](LICENSE).
