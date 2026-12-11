package me.rexsystems.rexDuels.arena;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.logging.Logger;

/**
 * Arenas from {@code arenas.yml}, and which of them are in use.
 */
public final class ArenaManager {

    private final File file;
    private final Logger logger;
    private final Map<String, Arena> arenas = new TreeMap<>();
    private final Set<String> busy = new HashSet<>();
    private final Random random = new Random();

    public ArenaManager(File file, Logger logger) {
        this.file = file;
        this.logger = logger;
    }

    public synchronized void load() {
        arenas.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("arenas");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (entry == null) {
                continue;
            }
            String name = key.toLowerCase(Locale.ROOT);
            arenas.put(name, new Arena(name,
                    SavedLocation.read(entry.getConfigurationSection("spawn1")),
                    SavedLocation.read(entry.getConfigurationSection("spawn2")),
                    entry.getBoolean("enabled", true)));
        }
    }

    public synchronized void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Arena arena : arenas.values()) {
            String base = "arenas." + arena.name();
            yaml.set(base + ".enabled", arena.enabled());
            if (arena.spawn1() != null) {
                arena.spawn1().write(yaml.createSection(base + ".spawn1"));
            }
            if (arena.spawn2() != null) {
                arena.spawn2().write(yaml.createSection(base + ".spawn2"));
            }
        }
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new IOException("Could not create " + parent);
            }
            yaml.save(file);
        } catch (IOException ex) {
            logger.warning("Could not save " + file.getName() + ": " + ex.getMessage());
        }
    }

    public synchronized Arena get(String name) {
        return name == null ? null : arenas.get(name.toLowerCase(Locale.ROOT));
    }

    public synchronized Arena create(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        if (arenas.containsKey(key)) {
            return null;
        }
        Arena arena = new Arena(key, null, null, true);
        arenas.put(key, arena);
        return arena;
    }

    public synchronized boolean delete(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        if (busy.contains(key)) {
            return false;
        }
        return arenas.remove(key) != null;
    }

    public synchronized Collection<Arena> all() {
        return List.copyOf(arenas.values());
    }

    public synchronized List<String> names() {
        return new ArrayList<>(arenas.keySet());
    }

    public synchronized boolean inUse(String name) {
        return name != null && busy.contains(name.toLowerCase(Locale.ROOT));
    }

    public synchronized int readyCount() {
        int count = 0;
        for (Arena arena : arenas.values()) {
            if (arena.ready()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Reserves a free, ready arena whose worlds are loaded.
     *
     * @return the arena, or {@code null} if none is free
     */
    public synchronized Arena claim() {
        List<String> ready = new ArrayList<>();
        for (Arena arena : arenas.values()) {
            if (arena.ready() && arena.spawn1().toLocation() != null && arena.spawn2().toLocation() != null) {
                ready.add(arena.name());
            }
        }
        String picked = ArenaPool.pick(ready, busy, random);
        if (picked == null) {
            return null;
        }
        busy.add(picked);
        return arenas.get(picked);
    }

    public synchronized void release(Arena arena) {
        if (arena != null) {
            busy.remove(arena.name());
        }
    }
}
