package me.rexsystems.rexDuels.config;

import me.rexsystems.rexDuels.RexDuels;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ConfigManager {

    private static final String DEFAULT_PREFIX = "<dark_gray>[<red>Duels</red>]</dark_gray> ";

    private final RexDuels plugin;
    private volatile Settings settings;

    public ConfigManager(RexDuels plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        new ConfigAutoUpdater(plugin).update();
        plugin.reloadConfig();
        this.settings = read(plugin.getConfig());
    }

    public void reload() {
        load();
    }

    public Settings settings() {
        return settings;
    }

    private Settings read(FileConfiguration config) {
        Map<String, String> messages = new HashMap<>();
        ConfigurationSection messageSection = config.getConfigurationSection("messages");
        if (messageSection != null) {
            for (String key : messageSection.getKeys(false)) {
                if (messageSection.isString(key)) {
                    messages.put(key, messageSection.getString(key, ""));
                }
            }
        }
        messages.putIfAbsent("prefix", DEFAULT_PREFIX);

        BigDecimal wagerMin = decimal(config, "wager.min", "1");
        BigDecimal wagerMax = decimal(config, "wager.max", "0");
        BigDecimal wagerTax = decimal(config, "wager.tax-percent", "0").max(BigDecimal.ZERO).min(new BigDecimal("100"));

        return new Settings(
                config.getBoolean("settings.enabled", true),
                Math.max(5, config.getInt("settings.request-timeout-seconds", 60)),
                config.getString("settings.default-kit", ""),
                config.getBoolean("settings.kit-menu", true),
                config.getStringList("settings.disabled-worlds"),
                Math.max(0, Math.min(30, config.getInt("duel.countdown-seconds", 5))),
                config.getBoolean("duel.freeze-during-countdown", true),
                Math.max(0, config.getInt("duel.time-limit-seconds", 300)),
                Math.max(0, Math.min(30, config.getInt("duel.end-delay-seconds", 3))),
                config.getBoolean("duel.prevent-death", true),
                config.getBoolean("duel.allow-item-drop", false),
                config.getBoolean("duel.allow-build", false),
                config.getBoolean("duel.hunger", true),
                config.getBoolean("duel.block-commands", true),
                lower(config.getStringList("duel.allowed-commands")),
                config.getBoolean("duel.broadcast-result", true),
                config.getBoolean("wager.enabled", true),
                wagerMin.max(BigDecimal.ZERO),
                wagerMax,
                wagerTax,
                config.getBoolean("wager.compact-numbers", true),
                config.getString("wager.currency-format", "${amount}"),
                Math.max(1, Math.min(100, config.getInt("settings.top-size", 10))),
                config.getString("titles.countdown", "<yellow>{seconds}"),
                config.getString("titles.countdown-subtitle", "<gray>vs <white>{opponent}"),
                config.getString("titles.fight", "<red><bold>FIGHT!"),
                config.getString("titles.fight-subtitle", ""),
                readMenu(config),
                readSounds(config),
                messages,
                config.getStringList("messages.help"),
                config.getStringList("messages.help-admin"),
                config.getStringList("messages.stats"));
    }

    private MenuSpec readMenu(FileConfiguration config) {
        MenuSpec defaults = MenuSpec.defaults();
        List<String> lore = config.getStringList("menu.kit-lore");
        List<String> locked = config.getStringList("menu.locked-lore");
        return new MenuSpec(
                text(config, "menu.title", defaults.title()),
                config.getInt("menu.rows", defaults.rows()),
                text(config, "menu.filler", defaults.filler()),
                text(config, "menu.kit-name", defaults.kitName()),
                lore.isEmpty() ? defaults.kitLore() : List.copyOf(lore),
                locked.isEmpty() ? defaults.lockedLore() : List.copyOf(locked));
    }

    private Map<String, SoundSpec> readSounds(FileConfiguration config) {
        Map<String, SoundSpec> sounds = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("sounds");
        if (section == null) {
            return sounds;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection child = section.getConfigurationSection(key);
            if (child == null) {
                continue;
            }
            sounds.put(key.toLowerCase(Locale.ROOT), new SoundSpec(
                    child.getBoolean("enabled", false),
                    child.getString("sound", "ui.button.click"),
                    (float) child.getDouble("volume", 1.0),
                    (float) child.getDouble("pitch", 1.0)));
        }
        return sounds;
    }

    private static List<String> lower(List<String> values) {
        return values.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(value -> value.trim().toLowerCase(Locale.ROOT).replaceFirst("^/", ""))
                .toList();
    }

    private static String text(FileConfiguration config, String path, String fallback) {
        String value = config.getString(path);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static BigDecimal decimal(FileConfiguration config, String path, String fallback) {
        Object raw = config.get(path);
        if (raw == null) {
            return new BigDecimal(fallback);
        }
        try {
            return new BigDecimal(raw.toString());
        } catch (NumberFormatException ex) {
            return new BigDecimal(fallback);
        }
    }
}
