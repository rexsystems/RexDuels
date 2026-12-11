package me.rexsystems.rexDuels.duel;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import me.rexsystems.rexDuels.RexDuels;
import me.rexsystems.rexDuels.config.Settings;
import me.rexsystems.rexDuels.util.Health;
import me.rexsystems.rexDuels.util.SchedulerUtils;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.projectiles.ProjectileSource;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class DuelListener implements Listener {

    private final RexDuels plugin;

    public DuelListener(RexDuels plugin) {
        this.plugin = plugin;
    }

    private DuelManager duels() {
        return plugin.duels();
    }

    private Settings settings() {
        return plugin.getConfigManager().settings();
    }

    // ---------------------------------------------------------------- join, quit, death

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (duels().snapshots().has(player.getUniqueId()) && !duels().inActiveDuel(player.getUniqueId())) {
            SchedulerUtils.runForPlayerLater(plugin, player, () -> {
                duels().restore(player);
                duels().send(player, "items-returned", Map.of());
            }, 10L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        duels().requests().removeAll(id);
        Duel duel = duels().duelOf(id);
        if (duel == null || !duel.active()) {
            return;
        }
        if (duel.state() == DuelState.PREPARING) {
            duels().end(duel, null, EndReason.CANCELLED);
        } else {
            duels().end(duel, duel.opponent(id), EndReason.QUIT);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        Duel duel = duels().duelOf(player.getUniqueId());
        if (duel == null) {
            return;
        }
        // Kit items never drop; the saved inventory comes back after respawn.
        event.getDrops().clear();
        event.setDroppedExp(0);
        event.setKeepInventory(false);
        event.setKeepLevel(false);
        if (!duel.active()) {
            return;
        }
        if (duel.state() == DuelState.PREPARING) {
            duels().end(duel, null, EndReason.CANCELLED);
        } else {
            duels().end(duel, duel.opponent(player.getUniqueId()), EndReason.KILL);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (duels().inActiveDuel(player.getUniqueId())) {
            return;
        }
        SnapshotStore.Entry entry = duels().snapshots().get(player.getUniqueId());
        if (entry == null) {
            return;
        }
        Location back = duels().backLocation(entry.snapshot());
        if (back != null) {
            event.setRespawnLocation(back);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPostRespawn(PlayerPostRespawnEvent event) {
        Player player = event.getPlayer();
        if (duels().snapshots().has(player.getUniqueId()) && !duels().inActiveDuel(player.getUniqueId())) {
            SchedulerUtils.runForPlayerLater(plugin, player, () -> duels().restore(player), 1L);
        }
    }

    // ---------------------------------------------------------------- damage

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        Player attacker = attacker(event.getDamager());
        Duel attackerDuel = attacker == null ? null : duels().duelOf(attacker.getUniqueId());
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        Duel victimDuel = duels().duelOf(victim.getUniqueId());
        if (victimDuel == null && attackerDuel == null) {
            return;
        }
        if (attacker == null) {
            return;
        }
        if (attacker.getUniqueId().equals(victim.getUniqueId())) {
            // Hitting yourself, for example with your own arrow or pearl, is fine.
            return;
        }
        // Outsiders can't hit duelists, and duelists can only hit their opponent.
        if (victimDuel == null || victimDuel != attackerDuel) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        Duel duel = duels().duelOf(victim.getUniqueId());
        if (duel == null) {
            return;
        }
        if (!duel.fighting()) {
            event.setCancelled(true);
            return;
        }
        if (!settings().preventDeath()) {
            return;
        }
        double left = victim.getHealth() + victim.getAbsorptionAmount();
        if (event.getFinalDamage() < left || holdsTotem(victim.getInventory())) {
            return;
        }
        event.setCancelled(true);
        victim.setHealth(Health.max(victim));
        victim.setFireTicks(0);
        duels().end(duel, duel.opponent(victim.getUniqueId()), EndReason.KILL);
    }

    private static boolean holdsTotem(PlayerInventory inventory) {
        return inventory.getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING
                || inventory.getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING;
    }

    private static Player attacker(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }
        if (damager instanceof Projectile projectile) {
            ProjectileSource shooter = projectile.getShooter();
            if (shooter instanceof Player player) {
                return player;
            }
        }
        return null;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Duel duel = duels().duelOf(player.getUniqueId());
        if (duel == null) {
            return;
        }
        boolean losing = event.getFoodLevel() < player.getFoodLevel();
        if (losing && (!duel.fighting() || !settings().hunger())) {
            event.setCancelled(true);
        }
    }

    // ---------------------------------------------------------------- rules inside a duel

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!settings().freezeCountdown() || !event.hasChangedPosition()) {
            return;
        }
        Duel duel = duels().duelOf(event.getPlayer().getUniqueId());
        if (duel == null || duel.state() != DuelState.COUNTDOWN) {
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        Location frozen = from.clone();
        frozen.setYaw(to.getYaw());
        frozen.setPitch(to.getPitch());
        event.setTo(frozen);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Settings s = settings();
        Player player = event.getPlayer();
        if (!s.blockCommands() || !duels().inActiveDuel(player.getUniqueId())
                || player.hasPermission("rexduels.bypass.commands")) {
            return;
        }
        String root = root(event.getMessage());
        if (root.isEmpty() || s.commandAllowed(root) || isOwnCommand(root)) {
            return;
        }
        event.setCancelled(true);
        duels().send(player, "command-blocked", Map.of());
    }

    private boolean isOwnCommand(String root) {
        var command = plugin.getCommand("rexduels");
        if (command == null) {
            return false;
        }
        if (command.getName().equalsIgnoreCase(root)) {
            return true;
        }
        for (String alias : command.getAliases()) {
            if (alias.equalsIgnoreCase(root)) {
                return true;
            }
        }
        return false;
    }

    static String root(String message) {
        String text = message == null ? "" : message.trim();
        if (text.startsWith("/")) {
            text = text.substring(1);
        }
        int space = text.indexOf(' ');
        String root = space < 0 ? text : text.substring(0, space);
        int colon = root.indexOf(':');
        if (colon >= 0) {
            root = root.substring(colon + 1);
        }
        return root.toLowerCase(Locale.ROOT);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (!settings().allowItemDrop() && duels().duelOf(event.getPlayer().getUniqueId()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!settings().allowBuild() && duels().duelOf(event.getPlayer().getUniqueId()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!settings().allowBuild() && duels().duelOf(event.getPlayer().getUniqueId()) != null) {
            event.setCancelled(true);
        }
    }
}
