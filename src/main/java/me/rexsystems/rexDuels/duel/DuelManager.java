package me.rexsystems.rexDuels.duel;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.rexsystems.rexDuels.RexDuels;
import me.rexsystems.rexDuels.arena.Arena;
import me.rexsystems.rexDuels.arena.ArenaManager;
import me.rexsystems.rexDuels.arena.SavedLocation;
import me.rexsystems.rexDuels.config.Settings;
import me.rexsystems.rexDuels.config.SoundSpec;
import me.rexsystems.rexDuels.economy.VaultHook;
import me.rexsystems.rexDuels.kit.Kit;
import me.rexsystems.rexDuels.stats.StatsBook;
import me.rexsystems.rexDuels.stats.StatsStore;
import me.rexsystems.rexDuels.util.Health;
import me.rexsystems.rexDuels.util.MessageService;
import me.rexsystems.rexDuels.util.SchedulerUtils;
import me.rexsystems.rexDuels.util.TextParser;
import me.rexsystems.rexDuels.util.TimeFormat;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Requests, running duels, and getting players their items back.
 */
public final class DuelManager {

    private static final Set<String> RAW_KEYS = Set.of("kit");

    private final RexDuels plugin;
    private final RequestBook requests = new RequestBook();
    private final Map<UUID, Duel> byPlayer = new ConcurrentHashMap<>();
    private final SnapshotStore snapshots;
    private final StatsBook stats = new StatsBook();
    private final StatsStore statsStore;
    private final NamespacedKey toggleKey;
    private ScheduledTask expiryTask;

    public DuelManager(RexDuels plugin) {
        this.plugin = plugin;
        this.snapshots = new SnapshotStore(new java.io.File(plugin.getDataFolder(), "snapshots.yml"), plugin.getLogger());
        this.statsStore = new StatsStore(new java.io.File(plugin.getDataFolder(), "stats.yml"), plugin.getLogger());
        this.toggleKey = new NamespacedKey(plugin, "requests-off");
    }

    public void load() {
        snapshots.load();
        statsStore.load(stats);
        expiryTask = SchedulerUtils.runSyncRepeating(plugin, this::expireRequests, 20L, 20L);
    }

    private Settings settings() {
        return plugin.getConfigManager().settings();
    }

    private ArenaManager arenas() {
        return plugin.arenas();
    }

    public RequestBook requests() {
        return requests;
    }

    public StatsBook stats() {
        return stats;
    }

    public SnapshotStore snapshots() {
        return snapshots;
    }

    public Duel duelOf(UUID player) {
        return player == null ? null : byPlayer.get(player);
    }

    /**
     * True while the player is preparing, counting down or fighting.
     */
    public boolean inActiveDuel(UUID player) {
        Duel duel = duelOf(player);
        return duel != null && duel.active();
    }

    /**
     * True if the player can't start a duel now: in one, or still waiting for items back.
     */
    public boolean busy(UUID player) {
        return byPlayer.containsKey(player) || snapshots.has(player);
    }

    public Set<Duel> activeDuels() {
        Set<Duel> found = new LinkedHashSet<>();
        for (Duel duel : byPlayer.values()) {
            if (duel.active()) {
                found.add(duel);
            }
        }
        return found;
    }

    // ---------------------------------------------------------------- toggle

    public boolean acceptsRequests(Player player) {
        Byte value = player.getPersistentDataContainer().get(toggleKey, PersistentDataType.BYTE);
        return value == null || value == 0;
    }

    /**
     * @return true if the player now accepts requests
     */
    public boolean toggleRequests(Player player) {
        boolean nowOn = !acceptsRequests(player);
        if (nowOn) {
            player.getPersistentDataContainer().remove(toggleKey);
        } else {
            player.getPersistentDataContainer().set(toggleKey, PersistentDataType.BYTE, (byte) 1);
        }
        return nowOn;
    }

    // ---------------------------------------------------------------- requests

    /**
     * Checks everything and sends a challenge. Used by the command and the kit menu.
     */
    public boolean sendRequest(Player sender, Player target, Kit kit, BigDecimal wager) {
        Settings s = settings();
        if (!s.enabled()) {
            send(sender, "disabled", Map.of());
            return false;
        }
        if (target == null || !target.isOnline()) {
            send(sender, "player-offline", Map.of());
            return false;
        }
        if (sender.getUniqueId().equals(target.getUniqueId())) {
            send(sender, "self", Map.of());
            return false;
        }
        if (busy(sender.getUniqueId())) {
            send(sender, "you-busy", Map.of());
            return false;
        }
        if (busy(target.getUniqueId())) {
            send(sender, "target-busy", vars("player", target.getName()));
            return false;
        }
        if (!acceptsRequests(target)) {
            send(sender, "target-toggled", vars("player", target.getName()));
            return false;
        }
        if (s.worldDisabled(sender.getWorld().getName())) {
            send(sender, "world-disabled", Map.of());
            return false;
        }
        if (arenas().readyCount() == 0) {
            send(sender, "no-arenas", Map.of());
            return false;
        }
        if (kit == null) {
            send(sender, "unknown-kit", vars("kit", "?"));
            return false;
        }
        if (!kit.allowed(sender)) {
            send(sender, "kit-no-permission", vars("kit", kit.displayName()));
            return false;
        }
        BigDecimal stake = wager == null ? BigDecimal.ZERO : wager;
        if (stake.signum() > 0) {
            if (!s.wagerEnabled()) {
                send(sender, "wager-disabled", Map.of());
                return false;
            }
            if (!sender.hasPermission("rexduels.wager")) {
                send(sender, "wager-no-permission", Map.of());
                return false;
            }
            Wager.Check check = Wager.check(stake, s.wagerMin(), s.wagerMax());
            if (check == Wager.Check.TOO_LOW) {
                send(sender, "wager-min", vars("amount", s.money(s.wagerMin())));
                return false;
            }
            if (check == Wager.Check.TOO_HIGH) {
                send(sender, "wager-max", vars("amount", s.money(s.wagerMax())));
                return false;
            }
            if (!VaultHook.available()) {
                send(sender, "economy-missing", Map.of());
                return false;
            }
            if (!VaultHook.has(sender, stake)) {
                send(sender, "wager-not-enough", vars("amount", s.money(stake)));
                return false;
            }
        }

        long now = System.currentTimeMillis();
        DuelRequest request = new DuelRequest(sender.getUniqueId(), sender.getName(), target.getUniqueId(),
                target.getName(), kit.id(), stake, now, now + s.requestTimeoutSeconds() * 1000L);
        requests.put(request);

        Map<String, String> values = vars(
                "player", sender.getName(),
                "target", target.getName(),
                "kit", kit.displayName(),
                "wager", s.money(stake),
                "seconds", String.valueOf(s.requestTimeoutSeconds()));
        send(sender, "request-sent", values);
        send(target, "request-received", values);
        if (stake.signum() > 0) {
            send(target, "request-wager", values);
        }
        playSound(target, "request");
        return true;
    }

    private void expireRequests() {
        for (DuelRequest request : requests.expire(System.currentTimeMillis())) {
            Player sender = Bukkit.getPlayer(request.sender());
            Player target = Bukkit.getPlayer(request.target());
            if (sender != null) {
                send(sender, "request-expired-sender", vars("player", request.targetName()));
            }
            if (target != null) {
                send(target, "request-expired-target", vars("player", request.senderName()));
            }
        }
    }

    // ---------------------------------------------------------------- start

    /**
     * Starts the duel for an accepted request. Called on the accepting player's thread.
     */
    public void start(Player target, DuelRequest request) {
        Settings s = settings();
        requests.remove(request.sender(), request.target());
        Player sender = Bukkit.getPlayer(request.sender());
        if (sender == null || !sender.isOnline()) {
            send(target, "player-offline", Map.of());
            return;
        }
        if (busy(sender.getUniqueId()) || busy(target.getUniqueId())) {
            send(target, "target-busy", vars("player", sender.getName()));
            return;
        }
        if (s.worldDisabled(target.getWorld().getName())) {
            send(target, "world-disabled", Map.of());
            return;
        }
        Kit kit = plugin.kits().get(request.kitId());
        if (kit == null) {
            send(target, "unknown-kit", vars("kit", request.kitId()));
            return;
        }
        Arena arena = arenas().claim();
        if (arena == null) {
            Map<String, String> values = vars("player", sender.getName());
            send(target, "no-free-arena", values);
            send(sender, "no-free-arena", vars("player", target.getName()));
            return;
        }

        Duel duel = new Duel(sender.getUniqueId(), sender.getName(), target.getUniqueId(), target.getName(),
                arena, kit, request.wager());
        if (byPlayer.putIfAbsent(sender.getUniqueId(), duel) != null) {
            arenas().release(arena);
            send(target, "target-busy", vars("player", sender.getName()));
            return;
        }
        if (byPlayer.putIfAbsent(target.getUniqueId(), duel) != null) {
            byPlayer.remove(sender.getUniqueId(), duel);
            arenas().release(arena);
            send(target, "you-busy", Map.of());
            return;
        }

        BigDecimal stake = duel.wager();
        if (stake.signum() > 0) {
            String failed = null;
            if (!VaultHook.available()) {
                send(target, "economy-missing", Map.of());
                send(sender, "economy-missing", Map.of());
                cleanup(duel);
                return;
            }
            if (!VaultHook.withdraw(sender, stake)) {
                failed = sender.getName();
            } else if (!VaultHook.withdraw(target, stake)) {
                VaultHook.deposit(sender, stake);
                failed = target.getName();
            }
            if (failed != null) {
                Map<String, String> values = vars("player", failed, "amount", s.money(stake));
                send(sender, "wager-cant-pay", values);
                send(target, "wager-cant-pay", values);
                cleanup(duel);
                return;
            }
        }

        requests.removeAll(sender.getUniqueId());
        requests.removeAll(target.getUniqueId());

        send(sender, "starting", startVars(duel, sender.getUniqueId()));
        send(target, "starting", startVars(duel, target.getUniqueId()));
        playSound(sender, "accept");
        playSound(target, "accept");

        prepare(duel, sender, 1);
        prepare(duel, target, 2);
    }

    private void cleanup(Duel duel) {
        duel.finish();
        byPlayer.remove(duel.one(), duel);
        byPlayer.remove(duel.two(), duel);
        arenas().release(duel.arena());
    }

    private Map<String, String> startVars(Duel duel, UUID viewer) {
        Settings s = settings();
        return vars(
                "opponent", duel.name(duel.opponent(viewer)),
                "kit", duel.kit().displayName(),
                "arena", duel.arena().name(),
                "wager", s.money(duel.wager()));
    }

    private void prepare(Duel duel, Player player, int side) {
        UUID id = player.getUniqueId();
        SchedulerUtils.runForPlayer(plugin, player, () -> {
            if (!player.isOnline() || player.isDead() || duel.state() != DuelState.PREPARING) {
                end(duel, null, EndReason.CANCELLED);
                return;
            }
            SavedLocation spawn = duel.arena().spawn(side);
            Location location = spawn == null ? null : spawn.toLocation();
            if (location == null) {
                end(duel, null, EndReason.CANCELLED);
                return;
            }
            snapshots.put(id, PlayerSnapshot.capture(player), duel.wager());
            saveSnapshotsAsync();
            resetForFight(player, duel.kit());
            player.teleportAsync(location).whenComplete((ok, error) -> {
                if (error != null || ok == null || !ok) {
                    end(duel, null, EndReason.CANCELLED);
                    return;
                }
                if (duel.markReady() == 2) {
                    beginCountdown(duel);
                }
            });
        }, () -> end(duel, null, EndReason.CANCELLED));
    }

    private void resetForFight(Player player, Kit kit) {
        player.closeInventory();
        player.leaveVehicle();
        player.getInventory().clear();
        player.getInventory().setContents(kit.copyContents());
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
        player.setGameMode(GameMode.SURVIVAL);
        player.setFlying(false);
        player.setAllowFlight(false);
        player.setHealth(Health.max(player));
        player.setFoodLevel(20);
        player.setSaturation(5F);
        player.setLevel(0);
        player.setExp(0F);
        player.setFireTicks(0);
        player.setFallDistance(0F);
    }

    private void beginCountdown(Duel duel) {
        if (!duel.move(DuelState.PREPARING, DuelState.COUNTDOWN)) {
            return;
        }
        Settings s = settings();
        int seconds = s.countdownSeconds();
        if (seconds <= 0) {
            fight(duel);
            return;
        }
        AtomicInteger left = new AtomicInteger(seconds);
        duel.countdownTask(Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            if (duel.state() != DuelState.COUNTDOWN) {
                task.cancel();
                return;
            }
            int value = left.getAndDecrement();
            if (value <= 0) {
                task.cancel();
                fight(duel);
                return;
            }
            for (UUID id : List.of(duel.one(), duel.two())) {
                Player player = Bukkit.getPlayer(id);
                if (player == null) {
                    continue;
                }
                Map<String, String> values = vars("seconds", String.valueOf(value),
                        "opponent", duel.name(duel.opponent(id)));
                SchedulerUtils.runForPlayer(plugin, player, () -> {
                    title(player, s.countdownTitle(), s.countdownSubtitle(), values);
                    playSound(player, "countdown");
                });
            }
        }, 1L, 20L));
    }

    private void fight(Duel duel) {
        if (!duel.move(DuelState.COUNTDOWN, DuelState.FIGHTING)) {
            return;
        }
        duel.markFightStart();
        Settings s = settings();
        for (UUID id : List.of(duel.one(), duel.two())) {
            Player player = Bukkit.getPlayer(id);
            if (player == null) {
                continue;
            }
            Map<String, String> values = startVars(duel, id);
            SchedulerUtils.runForPlayer(plugin, player, () -> {
                title(player, s.fightTitle(), s.fightSubtitle(), values);
                playSound(player, "start");
                send(player, "fight", values);
            });
        }
        if (s.timeLimitSeconds() > 0) {
            duel.limitTask(SchedulerUtils.runSyncLaterTask(plugin,
                    () -> end(duel, null, EndReason.TIME_LIMIT), s.timeLimitSeconds() * 20L));
        }
    }

    // ---------------------------------------------------------------- end

    /**
     * Ends a duel once. {@code winner} is null for a draw or a cancelled duel.
     */
    public void end(Duel duel, UUID winner, EndReason reason) {
        if (duel == null || !duel.finish()) {
            return;
        }
        duel.cancelTasks();
        Settings s = settings();
        UUID loser = winner == null ? null : duel.opponent(winner);

        BigDecimal stake = duel.wager();
        BigDecimal payout = BigDecimal.ZERO;
        if (stake.signum() > 0) {
            if (winner != null) {
                payout = Wager.payout(stake, s.wagerTaxPercent());
                if (!VaultHook.deposit(offline(winner), payout)) {
                    plugin.getLogger().warning("Could not pay " + payout.toPlainString() + " to " + duel.name(winner)
                            + " for a duel wager.");
                }
            } else {
                VaultHook.deposit(offline(duel.one()), stake);
                VaultHook.deposit(offline(duel.two()), stake);
            }
        }
        snapshots.clearEscrow(duel.one());
        snapshots.clearEscrow(duel.two());
        saveSnapshotsAsync();

        if (winner != null) {
            stats.recordWin(winner, duel.name(winner), loser, duel.name(loser));
            saveStatsAsync();
        } else if (reason == EndReason.TIME_LIMIT) {
            stats.recordDraw(duel.one(), duel.oneName(), duel.two(), duel.twoName());
            saveStatsAsync();
        }

        announce(duel, winner, loser, reason, payout);

        long delay = reason == EndReason.CANCELLED ? 1L : Math.max(1L, s.endDelaySeconds() * 20L);
        for (UUID id : List.of(duel.one(), duel.two())) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                SchedulerUtils.runForPlayerLater(plugin, player, () -> restore(player), delay);
            } else {
                byPlayer.remove(id, duel);
            }
        }
        SchedulerUtils.runSyncLater(plugin, () -> {
            byPlayer.remove(duel.one(), duel);
            byPlayer.remove(duel.two(), duel);
            arenas().release(duel.arena());
        }, delay + 2L);
    }

    private void announce(Duel duel, UUID winner, UUID loser, EndReason reason, BigDecimal payout) {
        Settings s = settings();
        Map<String, String> base = new HashMap<>();
        base.put("kit", duel.kit().displayName());
        base.put("arena", duel.arena().name());
        base.put("wager", s.money(duel.wager()));
        base.put("payout", s.money(payout));
        base.put("time", TimeFormat.clock(duel.fightSeconds()));

        if (winner == null) {
            String key = reason == EndReason.TIME_LIMIT ? "draw-time" : "cancelled";
            for (UUID id : List.of(duel.one(), duel.two())) {
                Player player = Bukkit.getPlayer(id);
                if (player != null) {
                    Map<String, String> values = new HashMap<>(base);
                    values.put("opponent", duel.name(duel.opponent(id)));
                    send(player, key, values);
                    if (duel.wager().signum() > 0) {
                        send(player, "wager-refunded", vars("amount", s.money(duel.wager())));
                    }
                }
            }
            return;
        }

        base.put("winner", duel.name(winner));
        base.put("loser", duel.name(loser));
        Player loserPlayer = Bukkit.getPlayer(loser);
        if (loserPlayer != null) {
            Map<String, String> values = new HashMap<>(base);
            values.put("opponent", duel.name(winner));
            send(loserPlayer, reason == EndReason.FORFEIT ? "lose-forfeit" : "lose", values);
            playSound(loserPlayer, "lose");
        }
        Player winnerPlayer = Bukkit.getPlayer(winner);
        Runnable report = () -> {
            Map<String, String> values = new HashMap<>(base);
            values.put("opponent", duel.name(loser));
            values.put("health", winnerPlayer == null ? "?" : hearts(winnerPlayer));
            if (winnerPlayer != null) {
                String key = switch (reason) {
                    case QUIT -> "win-quit";
                    case FORFEIT -> "win-forfeit";
                    default -> "win";
                };
                send(winnerPlayer, key, values);
                if (duel.wager().signum() > 0) {
                    send(winnerPlayer, "wager-won", values);
                }
                playSound(winnerPlayer, "win");
            }
            if (s.broadcastResult()) {
                String line = s.prefixed(duel.wager().signum() > 0 ? "broadcast-wager" : "broadcast");
                for (Player online : Bukkit.getOnlinePlayers()) {
                    MessageService.send(online, fill(line, values));
                }
            }
        };
        if (winnerPlayer != null) {
            SchedulerUtils.runForPlayer(plugin, winnerPlayer, report, report);
        } else {
            report.run();
        }
    }

    private static String hearts(Player player) {
        return String.format(Locale.ROOT, "%.1f", Math.max(0D, player.getHealth()) / 2D);
    }

    // ---------------------------------------------------------------- restore

    /**
     * Gives a player their saved items and sends them back. Must run on the player's thread.
     * Does nothing while the player is still fighting or dead.
     */
    public void restore(Player player) {
        UUID id = player.getUniqueId();
        Duel duel = byPlayer.get(id);
        if (duel != null && duel.active()) {
            return;
        }
        if (player.isDead() || !player.isOnline()) {
            return;
        }
        SnapshotStore.Entry entry = snapshots.remove(id);
        if (duel != null) {
            byPlayer.remove(id, duel);
        }
        if (entry == null) {
            return;
        }
        entry.snapshot().apply(player);
        if (entry.escrow().signum() > 0) {
            if (VaultHook.deposit(player, entry.escrow())) {
                send(player, "wager-refunded", vars("amount", settings().money(entry.escrow())));
            } else {
                snapshots.put(id, entry.snapshot(), entry.escrow());
                plugin.getLogger().warning("Could not refund " + entry.escrow().toPlainString() + " to "
                        + player.getName() + "; will try again on their next join.");
            }
        }
        saveSnapshotsAsync();
        Location back = backLocation(entry.snapshot());
        if (back != null) {
            player.teleportAsync(back);
        }
    }

    public Location backLocation(PlayerSnapshot snapshot) {
        Location back = snapshot.location() == null ? null : snapshot.location().toLocation();
        if (back != null) {
            return back;
        }
        List<World> worlds = Bukkit.getWorlds();
        return worlds.isEmpty() ? null : worlds.get(0).getSpawnLocation();
    }

    /**
     * Ends every duel as cancelled and gives items back where the thread allows it.
     * Anything that can't be done now is kept in snapshots.yml for the player's next join.
     */
    public void shutdown() {
        if (expiryTask != null) {
            expiryTask.cancel();
        }
        for (Duel duel : activeDuels()) {
            if (!duel.finish()) {
                continue;
            }
            duel.cancelTasks();
            if (duel.wager().signum() > 0) {
                VaultHook.deposit(offline(duel.one()), duel.wager());
                VaultHook.deposit(offline(duel.two()), duel.wager());
            }
            snapshots.clearEscrow(duel.one());
            snapshots.clearEscrow(duel.two());
        }
        for (UUID id : List.copyOf(byPlayer.keySet())) {
            Player player = Bukkit.getPlayer(id);
            SnapshotStore.Entry entry = snapshots.get(id);
            if (player == null || entry == null || player.isDead()) {
                continue;
            }
            try {
                entry.snapshot().apply(player);
                Location back = backLocation(entry.snapshot());
                if (back != null) {
                    player.teleport(back);
                }
                snapshots.remove(id);
            } catch (Throwable notOnThisThread) {
                // Folia: kept on disk and given back on the next join.
            }
        }
        byPlayer.clear();
        requests.clear();
        snapshots.save();
        statsStore.save(stats);
    }

    // ---------------------------------------------------------------- helpers

    private void saveSnapshotsAsync() {
        SchedulerUtils.runAsync(plugin, snapshots::save);
    }

    private void saveStatsAsync() {
        SchedulerUtils.runAsync(plugin, () -> statsStore.save(stats));
    }

    private static OfflinePlayer offline(UUID id) {
        return Bukkit.getOfflinePlayer(id);
    }

    public void send(CommandSender to, String key, Map<String, String> values) {
        if (to == null) {
            return;
        }
        MessageService.send(to, fill(settings().prefixed(key), values));
    }

    /**
     * Fills placeholders. Kit names are written by admins in MiniMessage, so they go in as is;
     * every other value is escaped so player names can't inject tags.
     */
    public static String fill(String template, Map<String, String> values) {
        String text = template == null ? "" : template;
        Map<String, String> rest = new HashMap<>(values);
        for (String raw : RAW_KEYS) {
            String value = rest.remove(raw);
            if (value != null) {
                text = text.replace("{" + raw + "}", value);
            }
        }
        return TextParser.apply(text, rest);
    }

    public void playSound(Player player, String key) {
        SoundSpec sound = settings().sound(key);
        if (sound != null) {
            sound.play(player);
        }
    }

    private void title(Player player, String title, String subtitle, Map<String, String> values) {
        player.showTitle(Title.title(
                TextParser.parse(fill(title, values)),
                TextParser.parse(fill(subtitle, values)),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(1100), Duration.ofMillis(250))));
    }

    public static Map<String, String> vars(String... pairs) {
        Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            values.put(pairs[i], pairs[i + 1] == null ? "" : pairs[i + 1]);
        }
        return values;
    }
}
