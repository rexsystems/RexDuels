package me.rexsystems.rexDuels.duel;

import me.rexsystems.rexDuels.arena.SavedLocation;
import me.rexsystems.rexDuels.util.Health;
import me.rexsystems.rexDuels.util.ItemCodec;
import org.bukkit.GameMode;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Everything a duel changes about a player, saved before the duel and put back after.
 */
public record PlayerSnapshot(
        ItemStack[] contents,
        SavedLocation location,
        double health,
        int food,
        float saturation,
        int level,
        float exp,
        String gameMode,
        List<PotionEffect> effects,
        int fireTicks,
        boolean allowFlight,
        boolean flying
) {

    public static final int SIZE = 41;

    public static PlayerSnapshot capture(Player player) {
        ItemStack[] current = player.getInventory().getContents();
        ItemStack[] contents = new ItemStack[SIZE];
        for (int i = 0; i < current.length && i < SIZE; i++) {
            contents[i] = current[i] == null ? null : current[i].clone();
        }
        return new PlayerSnapshot(
                contents,
                SavedLocation.of(player.getLocation()),
                player.getHealth(),
                player.getFoodLevel(),
                player.getSaturation(),
                player.getLevel(),
                player.getExp(),
                player.getGameMode().name(),
                new ArrayList<>(player.getActivePotionEffects()),
                Math.max(0, player.getFireTicks()),
                player.getAllowFlight(),
                player.isFlying());
    }

    /**
     * Puts the saved state back. Teleporting is done separately, since it is asynchronous.
     */
    public void apply(Player player) {
        player.closeInventory();
        player.getInventory().setContents(ItemCodec.copy(contents));
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
        for (PotionEffect effect : effects) {
            player.addPotionEffect(effect);
        }
        GameMode mode;
        try {
            mode = GameMode.valueOf(gameMode.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            mode = GameMode.SURVIVAL;
        }
        player.setGameMode(mode);
        player.setHealth(Math.max(0.5D, Math.min(health, Health.max(player))));
        player.setFoodLevel(food);
        player.setSaturation(saturation);
        player.setLevel(level);
        player.setExp(Math.max(0F, Math.min(1F, exp)));
        player.setFireTicks(fireTicks);
        player.setFallDistance(0F);
        player.setAllowFlight(allowFlight);
        if (allowFlight) {
            player.setFlying(flying);
        }
    }

    public void write(ConfigurationSection section) {
        section.set("contents", ItemCodec.encodeAll(contents));
        if (location != null) {
            location.write(section.createSection("location"));
        }
        section.set("health", health);
        section.set("food", food);
        section.set("saturation", (double) saturation);
        section.set("level", level);
        section.set("exp", (double) exp);
        section.set("gamemode", gameMode);
        section.set("effects", new ArrayList<>(effects));
        section.set("fire-ticks", fireTicks);
        section.set("allow-flight", allowFlight);
        section.set("flying", flying);
    }

    public static PlayerSnapshot read(ConfigurationSection section) {
        if (section == null) {
            return null;
        }
        List<PotionEffect> effects = new ArrayList<>();
        List<?> raw = section.getList("effects");
        if (raw != null) {
            for (Object value : raw) {
                if (value instanceof PotionEffect effect) {
                    effects.add(effect);
                }
            }
        }
        return new PlayerSnapshot(
                ItemCodec.decodeAll(section.getStringList("contents"), SIZE),
                SavedLocation.read(section.getConfigurationSection("location")),
                section.getDouble("health", 20D),
                section.getInt("food", 20),
                (float) section.getDouble("saturation", 5D),
                section.getInt("level", 0),
                (float) section.getDouble("exp", 0D),
                section.getString("gamemode", "SURVIVAL"),
                effects,
                section.getInt("fire-ticks", 0),
                section.getBoolean("allow-flight", false),
                section.getBoolean("flying", false));
    }
}
