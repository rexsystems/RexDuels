---
title: RexDuels
description: 1v1 duels with kits, arenas and Vault wagers for Paper, Purpur, and Folia.
---

RexDuels lets two players fight a 1v1 duel in an arena with a set kit. A player's inventory, location, health, hunger, XP and effects are saved before the duel and given back after it, whatever happens.

Messages use MiniMessage. Legacy `&` codes, `&#RRGGBB`, and `#RRGGBB` also work.

## How a duel goes

1. `/duel Steve` opens the kit menu. Picking a kit sends Steve a request with clickable **[Accept]** and **[Deny]** buttons
2. Steve accepts. A free arena is picked at random
3. Both players' items are saved, they get the kit and are teleported to the two spawns
4. A countdown runs while they can't walk
5. The losing hit ends the duel. The winner gets a few seconds, then both players are sent back with their own items

## Files

```
plugins/RexDuels/
  config.yml      settings and messages
  kits.yml        kits
  arenas.yml      arenas, written by /duel arena
  stats.yml       wins, losses, draws and streaks
  snapshots.yml   saved items of players in a duel (only while one runs)
```

`snapshots.yml` is what keeps items safe. If the server stops or crashes during a duel, players get their items, location and any wager back the next time they join.

A reload that adds missing keys writes `config.yml.bak.<timestamp>` first. Values you already set stay as they are.
