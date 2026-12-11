package me.rexsystems.rexDuels;

import me.rexsystems.rexDuels.arena.ArenaManager;
import me.rexsystems.rexDuels.command.DuelCommand;
import me.rexsystems.rexDuels.config.ConfigManager;
import me.rexsystems.rexDuels.duel.DuelListener;
import me.rexsystems.rexDuels.duel.DuelManager;
import me.rexsystems.rexDuels.economy.VaultHook;
import me.rexsystems.rexDuels.kit.KitManager;
import me.rexsystems.rexDuels.menu.MenuListener;
import me.rexsystems.rexDuels.papi.RexDuelsPlaceholders;
import me.rexsystems.rexDuels.util.SchedulerUtils;
import org.bstats.bukkit.Metrics;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class RexDuels extends JavaPlugin {

    private static final int BSTATS_PLUGIN_ID = 36008;

    private ConfigManager configManager;
    private KitManager kits;
    private ArenaManager arenas;
    private DuelManager duels;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.configManager.load();

        this.kits = new KitManager(this);
        this.kits.load();
        this.arenas = new ArenaManager(new File(getDataFolder(), "arenas.yml"), getLogger());
        this.arenas.load();
        this.duels = new DuelManager(this);
        this.duels.load();

        getServer().getPluginManager().registerEvents(new DuelListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);

        DuelCommand command = new DuelCommand(this);
        PluginCommand pluginCommand = getCommand("rexduels");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new RexDuelsPlaceholders(this).register();
        }

        new Metrics(this, BSTATS_PLUGIN_ID);

        // Vault economies often register late, so check once the server has finished starting.
        SchedulerUtils.runSyncLater(this, () -> {
            if (!VaultHook.available()) {
                getLogger().info("No Vault economy found. Duels work, but wagers are off until one is installed.");
            }
        }, 20L);

        getLogger().info("RexDuels enabled with " + kits.all().size() + " kit(s) and "
                + arenas.all().size() + " arena(s).");
    }

    @Override
    public void onDisable() {
        if (duels != null) {
            duels.shutdown();
        }
        getLogger().info("RexDuels disabled.");
    }

    public void reloadPlugin() {
        configManager.reload();
        kits.load();
        arenas.load();
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public KitManager kits() {
        return kits;
    }

    public ArenaManager arenas() {
        return arenas;
    }

    public DuelManager duels() {
        return duels;
    }
}
