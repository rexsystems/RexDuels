---
title: Commands
description: Every command.
sidebar:
  order: 1
---

Aliases: `/duel`, `/duels`, `/rduel`, `/rexduels`

| Command | Permission | What it does |
|---|---|---|
| `/duel <player> [kit] [wager]` | `rexduels.use` | Challenge a player. With no kit, the kit menu opens |
| `/duel accept [player]` | `rexduels.use` | Accept the newest request, or the one from a player |
| `/duel deny [player]` | `rexduels.use` | Decline a request |
| `/duel cancel [player]` | `rexduels.use` | Take back your request |
| `/duel forfeit` | `rexduels.use` | Give up, counts as a loss |
| `/duel stats [player]` | `rexduels.use` | Wins, losses, draws, win rate and streaks |
| `/duel top` | `rexduels.use` | Most wins |
| `/duel kits` | `rexduels.use` | List kits |
| `/duel toggle` | `rexduels.toggle` | Turn incoming requests on or off |
| `/duel arena create\|setspawn\|delete\|enable\|disable\|tp\|list` | `rexduels.admin` | Arenas |
| `/duel kit save\|delete\|list <name>` | `rexduels.admin` | Kits |
| `/duel stop <player>` | `rexduels.admin` | End that player's duel, money back |
| `/duel reload` | `rexduels.admin` | Reload config, kits and arenas |
