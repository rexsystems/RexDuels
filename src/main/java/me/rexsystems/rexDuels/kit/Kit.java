package me.rexsystems.rexDuels.kit;

import me.rexsystems.rexDuels.util.ItemCodec;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * A duel loadout. {@code contents} uses player inventory slots: 0-35 main, 36 boots, 37 leggings,
 * 38 chestplate, 39 helmet, 40 off hand.
 *
 * @param saved true when the kit came from {@code /duel kit save} and is stored as items, not text
 */
public record Kit(String id, String displayName, String icon, int slot, String permission, ItemStack[] contents,
                  boolean saved) {

    public static final int SIZE = 41;

    public boolean allowed(Player player) {
        return permission == null || permission.isBlank() || player.hasPermission(permission);
    }

    public ItemStack[] copyContents() {
        return ItemCodec.copy(contents);
    }
}
