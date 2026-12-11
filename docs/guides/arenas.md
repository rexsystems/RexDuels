---
title: Arenas
description: Setting up arenas.
sidebar:
  order: 1
---

An arena is two spawn points. The player who sent the request goes to spawn 1.

```
/duel arena create desert
/duel arena setspawn desert 1
/duel arena setspawn desert 2
```

Spawns keep the direction you face. With several arenas, a free one is picked at random for each duel. If all are in use, the accept fails with a message and the request stays open, so the player can accept again.

| Command | What it does |
|---|---|
| `/duel arena list` | All arenas and whether they're ready, in use, off, or missing spawns |
| `/duel arena tp <name> [1\|2]` | Go to a spawn |
| `/duel arena disable <name>` | Stop using it for new duels |
| `/duel arena delete <name>` | Delete it, only when no duel is running there |

Build the arena somewhere players can't walk in, since RexDuels doesn't put walls around it. Outsiders can't hurt the duelists either way.
