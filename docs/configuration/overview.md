---
title: Settings
description: The options in config.yml.
sidebar:
  order: 1
---

| Option | Default | What it does |
|---|---|---|
| `settings.request-timeout-seconds` | `60` | How long a request waits for an answer |
| `settings.kit-menu` | `true` | `/duel <player>` without a kit opens the kit menu |
| `settings.default-kit` | `sword` | Kit used when the menu is off and no kit is given |
| `settings.disabled-worlds` | `[]` | Worlds where requests can't be sent or accepted |
| `settings.top-size` | `10` | Lines in `/duel top` |
| `duel.countdown-seconds` | `5` | Countdown before the fight |
| `duel.freeze-during-countdown` | `true` | Players can look around but not walk |
| `duel.time-limit-seconds` | `300` | The duel is a draw after this long, `0` for no limit |
| `duel.end-delay-seconds` | `3` | Time in the arena after the duel ends |
| `duel.prevent-death` | `true` | The losing hit ends the duel without a death screen. A held totem still works |
| `duel.allow-item-drop` | `false` | Players can drop kit items |
| `duel.allow-build` | `false` | Players can place and break blocks |
| `duel.hunger` | `true` | Hunger goes down during the fight |
| `duel.block-commands` | `true` | Only `allowed-commands` and `/duel` work in a duel |
| `duel.broadcast-result` | `true` | Tell the server who won |
| `wager.enabled` | `true` | Allow money on duels |
| `wager.min` / `wager.max` | `10` / `0` | Limits, `0` max means none |
| `wager.tax-percent` | `0` | Taken from the pot before the winner is paid |

Titles, the kit menu layout, sounds, and every message can be changed in the same file.

Outsiders can't hit players in a duel, and players in a duel can only hit their opponent.
