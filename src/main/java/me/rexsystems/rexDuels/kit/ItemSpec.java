package me.rexsystems.rexDuels.kit;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * One hand-written kit line, for example {@code "DIAMOND_SWORD sharpness:2 unbreakable"} or
 * {@code "SPLASH_POTION 8 potion:strong_healing"}. Turning it into an item happens in {@link KitManager}.
 *
 * <ul>
 *     <li>first word: the material</li>
 *     <li>a bare number: the amount</li>
 *     <li>{@code potion:<type>}: the potion type</li>
 *     <li>{@code name:<text>}: the item name, underscores become spaces</li>
 *     <li>{@code unbreakable}: makes the item unbreakable</li>
 *     <li>any other {@code key:level}: an enchantment</li>
 * </ul>
 */
public record ItemSpec(String material, int amount, Map<String, Integer> enchants, String potion, String name,
                       boolean unbreakable) {

    public static ItemSpec parse(String line) {
        if (line == null || line.isBlank()) {
            return null;
        }
        String[] parts = line.trim().split("\\s+");
        String material = parts[0].toUpperCase(Locale.ROOT);
        int amount = 1;
        Map<String, Integer> enchants = new LinkedHashMap<>();
        String potion = null;
        String name = null;
        boolean unbreakable = false;
        for (int i = 1; i < parts.length; i++) {
            String part = parts[i];
            if (part.equalsIgnoreCase("unbreakable")) {
                unbreakable = true;
                continue;
            }
            int colon = part.indexOf(':');
            if (colon < 0) {
                try {
                    amount = Math.max(1, Math.min(99, Integer.parseInt(part)));
                } catch (NumberFormatException ignored) {
                    // unknown word, skip it
                }
                continue;
            }
            String key = part.substring(0, colon).toLowerCase(Locale.ROOT);
            String value = part.substring(colon + 1);
            if (value.isEmpty()) {
                continue;
            }
            switch (key) {
                case "potion" -> potion = value.toLowerCase(Locale.ROOT);
                case "name" -> name = value.replace('_', ' ');
                case "amount" -> {
                    try {
                        amount = Math.max(1, Math.min(99, Integer.parseInt(value)));
                    } catch (NumberFormatException ignored) {
                        // keep the old amount
                    }
                }
                default -> {
                    try {
                        enchants.put(key, Math.max(1, Integer.parseInt(value)));
                    } catch (NumberFormatException ignored) {
                        // not an enchantment level
                    }
                }
            }
        }
        return new ItemSpec(material, amount, Collections.unmodifiableMap(enchants), potion, name, unbreakable);
    }
}
