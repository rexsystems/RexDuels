---
title: Kits
description: Writing and saving kits.
sidebar:
  order: 2
---

Kits live in `kits.yml`. There are two ways to make one.

## Save your inventory

Put the items on yourself, armor and off hand included, hold the item you want as the menu icon, and run:

```
/duel kit save <name>
```

The kit is stored exactly, with enchantments, names and everything else. Saving again with the same name replaces the items and keeps the display name, slot and permission.

## Write it by hand

```yaml
kits:
  sword:
    display-name: "<aqua>Sword"
    icon: DIAMOND_SWORD
    slot: 11
    permission: ""
    items:
      - "DIAMOND_SWORD sharpness:1 unbreakable"
      - "GOLDEN_APPLE 4"
    armor:
      helmet: "DIAMOND_HELMET protection:1"
      chestplate: DIAMOND_CHESTPLATE
      leggings: DIAMOND_LEGGINGS
      boots: DIAMOND_BOOTS
    offhand: SHIELD
```

An item line is the item name, then any of:

| Part | Example |
|---|---|
| amount | `GOLDEN_APPLE 6` |
| enchantment | `sharpness:2` |
| potion type | `potion:strong_healing` |
| name, `_` becomes a space | `name:<gold>Magic_Stick` |
| unbreakable | `unbreakable` |

Items fill the hotbar first, then the rest of the inventory.

| Key | What it does |
|---|---|
| `display-name` | Shown in messages and the menu |
| `icon` | Item in the kit menu |
| `slot` | Menu slot, `-1` for the next free one |
| `permission` | Needed to pick the kit, empty for everyone |
