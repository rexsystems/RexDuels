package me.rexsystems.rexDuels.util;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

/**
 * Reads max health by registry key, because the attribute was renamed in 1.21.3
 * ("generic.max_health" became "max_health").
 */
public final class Health {

    private static volatile Attribute maxHealth;

    private Health() {
    }

    public static double max(Player player) {
        Attribute attribute = attribute();
        if (attribute == null) {
            return 20D;
        }
        AttributeInstance instance = player.getAttribute(attribute);
        return instance == null ? 20D : instance.getValue();
    }

    private static Attribute attribute() {
        Attribute cached = maxHealth;
        if (cached != null) {
            return cached;
        }
        for (String key : new String[]{"max_health", "generic.max_health"}) {
            try {
                Attribute found = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(key));
                if (found != null) {
                    maxHealth = found;
                    return found;
                }
            } catch (Exception ignored) {
                // try the next name
            }
        }
        return null;
    }
}
