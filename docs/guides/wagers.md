---
title: Wagers
description: Money on duels.
sidebar:
  order: 2
---

```
/duel Steve sword 500
/duel Steve 2.5k
```

The second form opens the kit menu with the wager already set.

- The challenger needs the money when sending, and both players need it when the duel starts
- Both pay when the duel starts. If either can't pay, nobody is charged
- The winner gets both stakes, minus `wager.tax-percent`
- A draw, a cancelled duel, `/duel stop`, or a server stop gives both players their money back
- Leaving the server during a duel counts as a loss

The money held during a duel is written to `snapshots.yml`, so a crash refunds it on the next join.
