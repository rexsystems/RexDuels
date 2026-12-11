package me.rexsystems.rexDuels.duel;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Saved inventories of players who are in a duel or haven't been given their items back yet,
 * kept in {@code snapshots.yml} so a crash or a quit never loses items. The escrow is wager money
 * held for the player; it is refunded if the duel never finished.
 */
public final class SnapshotStore {

    public record Entry(PlayerSnapshot snapshot, BigDecimal escrow) {
    }

    private final File file;
    private final Logger logger;
    private final Map<UUID, Entry> entries = new ConcurrentHashMap<>();
    private final Object writeLock = new Object();

    public SnapshotStore(File file, Logger logger) {
        this.file = file;
        this.logger = logger;
    }

    public void load() {
        entries.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("players");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(key);
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException ex) {
                continue;
            }
            PlayerSnapshot snapshot = PlayerSnapshot.read(entry == null ? null : entry.getConfigurationSection("snapshot"));
            if (snapshot == null) {
                continue;
            }
            BigDecimal escrow;
            try {
                escrow = new BigDecimal(entry.getString("escrow", "0"));
            } catch (NumberFormatException ex) {
                escrow = BigDecimal.ZERO;
            }
            entries.put(id, new Entry(snapshot, escrow));
        }
        if (!entries.isEmpty()) {
            logger.info(entries.size() + " player(s) will get their items back from an unfinished duel when they join.");
        }
    }

    public Entry get(UUID player) {
        return entries.get(player);
    }

    public boolean has(UUID player) {
        return entries.containsKey(player);
    }

    public void put(UUID player, PlayerSnapshot snapshot, BigDecimal escrow) {
        entries.put(player, new Entry(snapshot, escrow == null ? BigDecimal.ZERO : escrow));
    }

    public void clearEscrow(UUID player) {
        entries.computeIfPresent(player, (key, entry) -> new Entry(entry.snapshot(), BigDecimal.ZERO));
    }

    public Entry remove(UUID player) {
        return entries.remove(player);
    }

    public Map<UUID, Entry> all() {
        return Map.copyOf(entries);
    }

    /**
     * Writes a snapshot of every entry. Calls are serialized so the newest state wins.
     */
    public void save() {
        synchronized (writeLock) {
            YamlConfiguration yaml = new YamlConfiguration();
            for (Map.Entry<UUID, Entry> entry : entries.entrySet()) {
                String base = "players." + entry.getKey();
                entry.getValue().snapshot().write(yaml.createSection(base + ".snapshot"));
                yaml.set(base + ".escrow", entry.getValue().escrow().toPlainString());
            }
            try {
                File parent = file.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    throw new IOException("Could not create " + parent);
                }
                if (entries.isEmpty()) {
                    Files.deleteIfExists(file.toPath());
                    return;
                }
                Path temp = new File(parent, file.getName() + ".tmp").toPath();
                Files.writeString(temp, yaml.saveToString(), StandardCharsets.UTF_8);
                try {
                    Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException atomicFailed) {
                    Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ex) {
                logger.warning("Could not save " + file.getName() + ": " + ex.getMessage());
            }
        }
    }
}
