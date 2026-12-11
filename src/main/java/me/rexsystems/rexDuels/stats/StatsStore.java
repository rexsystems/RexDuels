package me.rexsystems.rexDuels.stats;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Reads and writes {@code stats.yml}.
 */
public final class StatsStore {

    private final File file;
    private final Logger logger;
    private final Object writeLock = new Object();

    public StatsStore(File file, Logger logger) {
        this.file = file;
        this.logger = logger;
    }

    public void load(StatsBook book) {
        List<DuelStats> loaded = new ArrayList<>();
        if (file.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            ConfigurationSection section = yaml.getConfigurationSection("players");
            if (section != null) {
                for (String key : section.getKeys(false)) {
                    ConfigurationSection entry = section.getConfigurationSection(key);
                    if (entry == null) {
                        continue;
                    }
                    UUID id;
                    try {
                        id = UUID.fromString(key);
                    } catch (IllegalArgumentException ex) {
                        continue;
                    }
                    DuelStats value = new DuelStats(id, entry.getString("name", "?"));
                    value.restore(entry.getInt("wins"), entry.getInt("losses"), entry.getInt("draws"),
                            entry.getInt("streak"), entry.getInt("best-streak"));
                    loaded.add(value);
                }
            }
        }
        book.load(loaded);
    }

    public void save(StatsBook book) {
        synchronized (writeLock) {
            YamlConfiguration yaml = new YamlConfiguration();
            for (DuelStats value : book.all()) {
                String base = "players." + value.id();
                yaml.set(base + ".name", value.name());
                yaml.set(base + ".wins", value.wins());
                yaml.set(base + ".losses", value.losses());
                yaml.set(base + ".draws", value.draws());
                yaml.set(base + ".streak", value.streak());
                yaml.set(base + ".best-streak", value.bestStreak());
            }
            try {
                File parent = file.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    throw new IOException("Could not create " + parent);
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
