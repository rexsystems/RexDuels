package me.rexsystems.rexDuels.util;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Stores items as Base64 strings using Paper's versioned item format, so they survive server updates.
 */
public final class ItemCodec {

    private ItemCodec() {
    }

    public static String encode(ItemStack item) {
        if (item == null || item.getType().isAir() || item.getAmount() <= 0) {
            return "";
        }
        return Base64.getEncoder().encodeToString(item.serializeAsBytes());
    }

    public static ItemStack decode(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return ItemStack.deserializeBytes(Base64.getDecoder().decode(value));
        } catch (Exception ex) {
            return null;
        }
    }

    public static List<String> encodeAll(ItemStack[] items) {
        List<String> encoded = new ArrayList<>();
        if (items == null) {
            return encoded;
        }
        for (ItemStack item : items) {
            encoded.add(encode(item));
        }
        return encoded;
    }

    public static ItemStack[] decodeAll(List<String> values, int size) {
        ItemStack[] items = new ItemStack[size];
        if (values == null) {
            return items;
        }
        for (int i = 0; i < values.size() && i < size; i++) {
            items[i] = decode(values.get(i));
        }
        return items;
    }

    public static ItemStack[] copy(ItemStack[] items) {
        ItemStack[] copy = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            copy[i] = items[i] == null ? null : items[i].clone();
        }
        return copy;
    }
}
