package me.rexsystems.rexDuels.kit;

import me.rexsystems.rexDuels.util.ItemCodec;
import me.rexsystems.rexDuels.util.TextParser;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Kits from {@code kits.yml}. Kits can be written by hand as item lines, or saved from an
 * admin's inventory with {@code /duel kit save}.
 */
public final class KitManager {

    private static final String[] ARMOR_KEYS = {"boots", "leggings", "chestplate", "helmet"};

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, Kit> kits = new LinkedHashMap<>();

    public KitManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "kits.yml");
    }

    public synchronized void load() {
        if (!file.exists()) {
            plugin.saveResource("kits.yml", false);
        }
        kits.clear();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("kits");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (entry == null) {
                continue;
            }
            Kit kit = read(key.toLowerCase(Locale.ROOT), entry);
            if (kit != null) {
                kits.put(kit.id(), kit);
            }
        }
    }

    private Kit read(String id, ConfigurationSection entry) {
        boolean saved = entry.isList("contents");
        ItemStack[] contents;
        if (saved) {
            contents = ItemCodec.decodeAll(entry.getStringList("contents"), Kit.SIZE);
        } else {
            contents = new ItemStack[Kit.SIZE];
            int slot = 0;
            for (String line : entry.getStringList("items")) {
                if (slot >= 36) {
                    plugin.getLogger().warning("Kit " + id + " has more than 36 items; the rest were skipped.");
                    break;
                }
                ItemStack item = build(id, line);
                if (item != null) {
                    contents[slot++] = item;
                }
            }
            ConfigurationSection armor = entry.getConfigurationSection("armor");
            if (armor != null) {
                for (int i = 0; i < ARMOR_KEYS.length; i++) {
                    contents[36 + i] = build(id, armor.getString(ARMOR_KEYS[i]));
                }
            }
            contents[40] = build(id, entry.getString("offhand"));
        }
        return new Kit(
                id,
                entry.getString("display-name", id),
                entry.getString("icon", "IRON_SWORD"),
                entry.getInt("slot", -1),
                entry.getString("permission", ""),
                contents,
                saved);
    }

    private ItemStack build(String kitId, String line) {
        ItemSpec spec = ItemSpec.parse(line);
        if (spec == null) {
            return null;
        }
        Material material = Material.matchMaterial(spec.material());
        if (material == null || material.isAir() || !material.isItem()) {
            plugin.getLogger().warning("Kit " + kitId + ": unknown item \"" + spec.material() + "\".");
            return null;
        }
        ItemStack item = new ItemStack(material, Math.min(spec.amount(), material.getMaxStackSize()));
        for (Map.Entry<String, Integer> enchant : spec.enchants().entrySet()) {
            Enchantment enchantment = enchantment(enchant.getKey());
            if (enchantment == null) {
                plugin.getLogger().warning("Kit " + kitId + ": unknown enchantment \"" + enchant.getKey() + "\".");
                continue;
            }
            item.addUnsafeEnchantment(enchantment, enchant.getValue());
        }
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (spec.name() != null) {
                meta.displayName(TextParser.parse(spec.name()));
            }
            if (spec.unbreakable()) {
                meta.setUnbreakable(true);
            }
            if (spec.potion() != null && meta instanceof PotionMeta potionMeta) {
                PotionType type = potionType(spec.potion());
                if (type == null) {
                    plugin.getLogger().warning("Kit " + kitId + ": unknown potion \"" + spec.potion() + "\".");
                } else {
                    potionMeta.setBasePotionType(type);
                }
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private static Enchantment enchantment(String name) {
        NamespacedKey key = NamespacedKey.fromString(name.toLowerCase(Locale.ROOT));
        return key == null ? null : Registry.ENCHANTMENT.get(key);
    }

    private static PotionType potionType(String name) {
        NamespacedKey key = NamespacedKey.fromString(name.toLowerCase(Locale.ROOT));
        return key == null ? null : Registry.POTION.get(key);
    }

    public synchronized Kit get(String id) {
        return id == null ? null : kits.get(id.toLowerCase(Locale.ROOT));
    }

    public synchronized Collection<Kit> all() {
        return List.copyOf(kits.values());
    }

    public synchronized List<String> ids() {
        return new ArrayList<>(kits.keySet());
    }

    /**
     * Saves the player's current inventory as a kit, replacing one with the same name.
     */
    public synchronized Kit saveFrom(Player player, String id) {
        String key = id.toLowerCase(Locale.ROOT);
        ItemStack[] contents = new ItemStack[Kit.SIZE];
        ItemStack[] current = player.getInventory().getContents();
        for (int i = 0; i < current.length && i < Kit.SIZE; i++) {
            contents[i] = current[i] == null || current[i].getType().isAir() ? null : current[i].clone();
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        Kit old = kits.get(key);
        String icon = hand.getType().isAir() ? (old == null ? "IRON_SWORD" : old.icon()) : hand.getType().name();
        Kit kit = new Kit(key,
                old == null ? "<white>" + id : old.displayName(),
                icon,
                old == null ? -1 : old.slot(),
                old == null ? "" : old.permission(),
                contents,
                true);
        kits.put(key, kit);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        String base = "kits." + key;
        yaml.set(base, null);
        yaml.set(base + ".display-name", kit.displayName());
        yaml.set(base + ".icon", kit.icon());
        yaml.set(base + ".slot", kit.slot());
        yaml.set(base + ".permission", kit.permission());
        yaml.set(base + ".contents", ItemCodec.encodeAll(contents));
        write(yaml);
        return kit;
    }

    public synchronized boolean delete(String id) {
        String key = id.toLowerCase(Locale.ROOT);
        if (kits.remove(key) == null) {
            return false;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set("kits." + key, null);
        write(yaml);
        return true;
    }

    private void write(YamlConfiguration yaml) {
        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save kits.yml: " + ex.getMessage());
        }
    }
}
