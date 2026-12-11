package me.rexsystems.rexDuels.arena;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;

/**
 * A location stored by world name, so it can be read before the world loads.
 */
public record SavedLocation(String world, double x, double y, double z, float yaw, float pitch) {

    public static SavedLocation of(Location location) {
        if (location == null || location.getWorld() == null) {
            return null;
        }
        return new SavedLocation(location.getWorld().getName(), location.getX(), location.getY(), location.getZ(),
                location.getYaw(), location.getPitch());
    }

    /**
     * @return the location, or {@code null} if the world isn't loaded
     */
    public Location toLocation() {
        World loaded = Bukkit.getWorld(world);
        if (loaded == null) {
            return null;
        }
        return new Location(loaded, x, y, z, yaw, pitch);
    }

    public void write(ConfigurationSection section) {
        section.set("world", world);
        section.set("x", x);
        section.set("y", y);
        section.set("z", z);
        section.set("yaw", (double) yaw);
        section.set("pitch", (double) pitch);
    }

    public static SavedLocation read(ConfigurationSection section) {
        if (section == null) {
            return null;
        }
        String world = section.getString("world");
        if (world == null || world.isBlank()) {
            return null;
        }
        return new SavedLocation(world, section.getDouble("x"), section.getDouble("y"), section.getDouble("z"),
                (float) section.getDouble("yaw"), (float) section.getDouble("pitch"));
    }

    public String describe() {
        return world + " " + Math.round(x) + ", " + Math.round(y) + ", " + Math.round(z);
    }
}
