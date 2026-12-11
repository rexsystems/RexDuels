package me.rexsystems.rexDuels.command;

import me.rexsystems.rexDuels.RexDuels;
import me.rexsystems.rexDuels.arena.Arena;
import me.rexsystems.rexDuels.arena.ArenaManager;
import me.rexsystems.rexDuels.arena.SavedLocation;
import me.rexsystems.rexDuels.config.Settings;
import me.rexsystems.rexDuels.duel.Duel;
import me.rexsystems.rexDuels.duel.DuelManager;
import me.rexsystems.rexDuels.duel.DuelRequest;
import me.rexsystems.rexDuels.duel.DuelState;
import me.rexsystems.rexDuels.duel.EndReason;
import me.rexsystems.rexDuels.kit.Kit;
import me.rexsystems.rexDuels.menu.KitMenu;
import me.rexsystems.rexDuels.stats.DuelStats;
import me.rexsystems.rexDuels.util.MessageService;
import me.rexsystems.rexDuels.util.Money;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import static me.rexsystems.rexDuels.duel.DuelManager.vars;

public final class DuelCommand implements CommandExecutor, TabCompleter {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    private static final List<String> SUBCOMMANDS = List.of("accept", "deny", "cancel", "forfeit", "stats", "top",
            "kits", "toggle", "help");
    private static final List<String> ADMIN_SUBCOMMANDS = List.of("arena", "kit", "stop", "reload");
    private static final List<String> WAGER_HINTS = List.of("100", "1k", "10k");

    private final RexDuels plugin;

    public DuelCommand(RexDuels plugin) {
        this.plugin = plugin;
    }

    private Settings settings() {
        return plugin.getConfigManager().settings();
    }

    private DuelManager duels() {
        return plugin.duels();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                             @NotNull String[] args) {
        if (args.length == 0) {
            return help(sender);
        }
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help" -> help(sender);
            case "accept" -> accept(sender, args);
            case "deny", "decline" -> deny(sender, args);
            case "cancel" -> cancel(sender, args);
            case "forfeit", "leave", "surrender" -> forfeit(sender);
            case "stats" -> stats(sender, args);
            case "top", "leaderboard" -> top(sender);
            case "kits" -> kits(sender);
            case "toggle" -> toggle(sender);
            case "arena" -> arena(sender, args);
            case "kit" -> kit(sender, args);
            case "stop" -> stop(sender, args);
            case "reload" -> reload(sender);
            default -> challenge(sender, args);
        };
    }

    private boolean help(CommandSender sender) {
        Settings s = settings();
        send(sender, "help-header", Map.of());
        for (String line : s.help()) {
            MessageService.send(sender, s.withPrefix(line));
        }
        if (sender.hasPermission("rexduels.admin")) {
            for (String line : s.adminHelp()) {
                MessageService.send(sender, s.withPrefix(line));
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- player commands

    private boolean challenge(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        if (!player.hasPermission("rexduels.use")) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null || !player.canSee(target)) {
            send(sender, "unknown-player", vars("player", args[0]));
            return true;
        }
        Settings s = settings();
        Kit kit = null;
        BigDecimal wager = BigDecimal.ZERO;
        if (args.length >= 2) {
            kit = plugin.kits().get(args[1]);
            if (kit == null) {
                BigDecimal parsed = Money.parse(args[1]);
                if (parsed == null) {
                    send(sender, "unknown-kit", vars("kit", args[1]));
                    return true;
                }
                wager = parsed;
            }
        }
        if (args.length >= 3) {
            BigDecimal parsed = Money.parse(args[2]);
            if (parsed == null) {
                send(sender, "wager-invalid", vars("amount", args[2]));
                return true;
            }
            wager = parsed;
        }
        if (kit == null) {
            if (s.kitMenu() && !plugin.kits().all().isEmpty()) {
                if (quickChecks(player, target)) {
                    KitMenu.open(plugin, player, target, wager);
                }
                return true;
            }
            kit = plugin.kits().get(s.defaultKit());
            if (kit == null && !plugin.kits().all().isEmpty()) {
                kit = plugin.kits().all().iterator().next();
            }
            if (kit == null) {
                send(sender, "no-kits", Map.of());
                return true;
            }
        }
        duels().sendRequest(player, target, kit, wager);
        return true;
    }

    /**
     * The checks worth doing before showing the kit menu, so a player doesn't pick a kit for nothing.
     */
    private boolean quickChecks(Player player, Player target) {
        if (player.getUniqueId().equals(target.getUniqueId())) {
            send(player, "self", Map.of());
            return false;
        }
        if (duels().busy(player.getUniqueId())) {
            send(player, "you-busy", Map.of());
            return false;
        }
        if (duels().busy(target.getUniqueId())) {
            send(player, "target-busy", vars("player", target.getName()));
            return false;
        }
        if (!duels().acceptsRequests(target)) {
            send(player, "target-toggled", vars("player", target.getName()));
            return false;
        }
        return true;
    }

    private boolean accept(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        if (!player.hasPermission("rexduels.use")) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        DuelRequest request = incoming(player, args);
        if (request == null) {
            return true;
        }
        if (!settings().enabled()) {
            send(sender, "disabled", Map.of());
            return true;
        }
        duels().start(player, request);
        return true;
    }

    private boolean deny(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        DuelRequest request = incoming(player, args);
        if (request == null) {
            return true;
        }
        duels().requests().remove(request.sender(), request.target());
        send(player, "request-denied", vars("player", request.senderName()));
        Player challenger = Bukkit.getPlayer(request.sender());
        if (challenger != null) {
            send(challenger, "request-denied-sender", vars("player", player.getName()));
            duels().playSound(challenger, "deny");
        }
        return true;
    }

    private DuelRequest incoming(Player player, String[] args) {
        long now = System.currentTimeMillis();
        List<DuelRequest> requests = duels().requests().incoming(player.getUniqueId(), now);
        if (args.length >= 2) {
            for (DuelRequest request : requests) {
                if (request.senderName().equalsIgnoreCase(args[1])) {
                    return request;
                }
            }
            send(player, "request-none-from", vars("player", args[1]));
            return null;
        }
        if (requests.isEmpty()) {
            send(player, "request-none", Map.of());
            return null;
        }
        return requests.get(0);
    }

    private boolean cancel(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        List<DuelRequest> outgoing = duels().requests().outgoing(player.getUniqueId(), System.currentTimeMillis());
        DuelRequest request = null;
        if (args.length >= 2) {
            for (DuelRequest candidate : outgoing) {
                if (candidate.targetName().equalsIgnoreCase(args[1])) {
                    request = candidate;
                }
            }
        } else if (!outgoing.isEmpty()) {
            request = outgoing.get(0);
        }
        if (request == null) {
            send(player, "request-none-sent", Map.of());
            return true;
        }
        duels().requests().remove(request.sender(), request.target());
        send(player, "request-cancelled", vars("player", request.targetName()));
        Player target = Bukkit.getPlayer(request.target());
        if (target != null) {
            send(target, "request-cancelled-target", vars("player", player.getName()));
        }
        return true;
    }

    private boolean forfeit(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        Duel duel = duels().duelOf(player.getUniqueId());
        if (duel == null || !duel.active()) {
            send(player, "not-in-duel", Map.of());
            return true;
        }
        if (duel.state() == DuelState.PREPARING) {
            send(player, "wait-for-start", Map.of());
            return true;
        }
        duels().end(duel, duel.opponent(player.getUniqueId()), EndReason.FORFEIT);
        return true;
    }

    private boolean stats(CommandSender sender, String[] args) {
        Settings s = settings();
        UUID id;
        String name;
        if (args.length >= 2) {
            if (!sender.hasPermission("rexduels.stats.others")) {
                send(sender, "no-permission", Map.of());
                return true;
            }
            Player online = Bukkit.getPlayerExact(args[1]);
            OfflinePlayer offline = online != null ? online : Bukkit.getOfflinePlayerIfCached(args[1]);
            if (offline == null) {
                send(sender, "unknown-player", vars("player", args[1]));
                return true;
            }
            id = offline.getUniqueId();
            name = offline.getName() == null ? args[1] : offline.getName();
        } else if (sender instanceof Player player) {
            id = player.getUniqueId();
            name = player.getName();
        } else {
            send(sender, "players-only", Map.of());
            return true;
        }
        DuelStats value = duels().stats().find(id);
        Map<String, String> values = vars(
                "player", name,
                "wins", String.valueOf(value == null ? 0 : value.wins()),
                "losses", String.valueOf(value == null ? 0 : value.losses()),
                "draws", String.valueOf(value == null ? 0 : value.draws()),
                "played", String.valueOf(value == null ? 0 : value.played()),
                "streak", String.valueOf(value == null ? 0 : value.streak()),
                "best_streak", String.valueOf(value == null ? 0 : value.bestStreak()),
                "win_rate", String.valueOf(value == null ? 0D : value.winRate()));
        for (String line : s.statsLines()) {
            MessageService.send(sender, DuelManager.fill(s.withPrefix(line), values));
        }
        return true;
    }

    private boolean top(CommandSender sender) {
        Settings s = settings();
        List<DuelStats> top = duels().stats().top(s.topSize());
        send(sender, "top-header", Map.of());
        if (top.isEmpty()) {
            send(sender, "top-empty", Map.of());
            return true;
        }
        int rank = 1;
        for (DuelStats value : top) {
            send(sender, "top-entry", vars(
                    "rank", String.valueOf(rank++),
                    "player", value.name(),
                    "wins", String.valueOf(value.wins()),
                    "losses", String.valueOf(value.losses()),
                    "best_streak", String.valueOf(value.bestStreak())));
        }
        return true;
    }

    private boolean kits(CommandSender sender) {
        List<String> names = new ArrayList<>();
        for (Kit kit : plugin.kits().all()) {
            if (!(sender instanceof Player player) || kit.allowed(player)) {
                names.add(kit.id());
            }
        }
        if (names.isEmpty()) {
            send(sender, "no-kits", Map.of());
            return true;
        }
        send(sender, "kits-list", vars("kits", String.join(", ", names)));
        return true;
    }

    private boolean toggle(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        if (!player.hasPermission("rexduels.toggle")) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        send(player, duels().toggleRequests(player) ? "toggle-on" : "toggle-off", Map.of());
        return true;
    }

    // ---------------------------------------------------------------- admin commands

    private boolean admin(CommandSender sender) {
        if (sender.hasPermission("rexduels.admin")) {
            return true;
        }
        send(sender, "no-permission", Map.of());
        return false;
    }

    private boolean arena(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return true;
        }
        ArenaManager arenas = plugin.arenas();
        if (args.length < 2) {
            send(sender, "arena-usage", Map.of());
            return true;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("list")) {
            if (arenas.all().isEmpty()) {
                send(sender, "arena-list-empty", Map.of());
                return true;
            }
            send(sender, "arena-list-header", Map.of());
            for (Arena arena : arenas.all()) {
                String status = !arena.complete() ? settings().message("arena-status-incomplete")
                        : !arena.enabled() ? settings().message("arena-status-disabled")
                        : arenas.inUse(arena.name()) ? settings().message("arena-status-busy")
                        : settings().message("arena-status-ready");
                MessageService.send(sender, DuelManager.fill(settings().prefixed("arena-list-entry"), vars(
                        "arena", arena.name(),
                        "spawn1", arena.spawn1() == null ? "-" : arena.spawn1().describe(),
                        "spawn2", arena.spawn2() == null ? "-" : arena.spawn2().describe()))
                        .replace("{status}", status));
            }
            return true;
        }
        if (args.length < 3) {
            send(sender, "arena-usage", Map.of());
            return true;
        }
        String name = args[2];
        switch (action) {
            case "create" -> {
                if (!NAME.matcher(name).matches()) {
                    send(sender, "invalid-name", Map.of());
                    return true;
                }
                if (arenas.create(name) == null) {
                    send(sender, "arena-exists", vars("arena", name));
                    return true;
                }
                arenas.save();
                send(sender, "arena-created", vars("arena", name.toLowerCase(Locale.ROOT)));
            }
            case "setspawn", "spawn" -> {
                if (!(sender instanceof Player player)) {
                    send(sender, "players-only", Map.of());
                    return true;
                }
                Arena arena = arenas.get(name);
                if (arena == null) {
                    send(sender, "arena-unknown", vars("arena", name));
                    return true;
                }
                int index = args.length >= 4 && args[3].equals("2") ? 2 : 1;
                if (args.length < 4 || !(args[3].equals("1") || args[3].equals("2"))) {
                    send(sender, "arena-usage", Map.of());
                    return true;
                }
                arena.spawn(index, SavedLocation.of(player.getLocation()));
                arenas.save();
                send(sender, "arena-spawn-set", vars("arena", arena.name(), "spawn", String.valueOf(index)));
                if (arena.complete()) {
                    send(sender, "arena-ready", vars("arena", arena.name()));
                }
            }
            case "delete", "remove" -> {
                if (arenas.get(name) == null) {
                    send(sender, "arena-unknown", vars("arena", name));
                    return true;
                }
                if (!arenas.delete(name)) {
                    send(sender, "arena-busy", vars("arena", name));
                    return true;
                }
                arenas.save();
                send(sender, "arena-deleted", vars("arena", name.toLowerCase(Locale.ROOT)));
            }
            case "enable", "disable" -> {
                Arena arena = arenas.get(name);
                if (arena == null) {
                    send(sender, "arena-unknown", vars("arena", name));
                    return true;
                }
                arena.enabled(action.equals("enable"));
                arenas.save();
                send(sender, arena.enabled() ? "arena-enabled" : "arena-disabled", vars("arena", arena.name()));
            }
            case "tp", "teleport" -> {
                if (!(sender instanceof Player player)) {
                    send(sender, "players-only", Map.of());
                    return true;
                }
                Arena arena = arenas.get(name);
                if (arena == null) {
                    send(sender, "arena-unknown", vars("arena", name));
                    return true;
                }
                int index = args.length >= 4 && args[3].equals("2") ? 2 : 1;
                SavedLocation spawn = arena.spawn(index);
                Location location = spawn == null ? null : spawn.toLocation();
                if (location == null) {
                    send(sender, "arena-no-spawn", vars("arena", arena.name(), "spawn", String.valueOf(index)));
                    return true;
                }
                player.teleportAsync(location);
            }
            default -> send(sender, "arena-usage", Map.of());
        }
        return true;
    }

    private boolean kit(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return true;
        }
        if (args.length >= 2 && args[1].equalsIgnoreCase("list")) {
            return kits(sender);
        }
        if (args.length < 3) {
            send(sender, "kit-usage", Map.of());
            return true;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        String name = args[2];
        switch (action) {
            case "save", "create" -> {
                if (!(sender instanceof Player player)) {
                    send(sender, "players-only", Map.of());
                    return true;
                }
                if (!NAME.matcher(name).matches()) {
                    send(sender, "invalid-name", Map.of());
                    return true;
                }
                Kit kit = plugin.kits().saveFrom(player, name);
                send(sender, "kit-saved", vars("kit", kit.displayName(), "id", kit.id()));
            }
            case "delete", "remove" -> {
                if (!plugin.kits().delete(name)) {
                    send(sender, "unknown-kit", vars("kit", name));
                    return true;
                }
                send(sender, "kit-deleted", vars("id", name.toLowerCase(Locale.ROOT)));
            }
            default -> send(sender, "kit-usage", Map.of());
        }
        return true;
    }

    private boolean stop(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return true;
        }
        if (args.length < 2) {
            send(sender, "stop-usage", Map.of());
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        Duel duel = target == null ? null : duels().duelOf(target.getUniqueId());
        if (duel == null || !duel.active()) {
            send(sender, "stop-none", vars("player", args[1]));
            return true;
        }
        duels().end(duel, null, EndReason.CANCELLED);
        send(sender, "stopped", vars("player", duel.oneName(), "opponent", duel.twoName()));
        return true;
    }

    private boolean reload(CommandSender sender) {
        if (!admin(sender)) {
            return true;
        }
        plugin.reloadPlugin();
        send(sender, "reload", Map.of());
        return true;
    }

    private void send(CommandSender sender, String key, Map<String, String> values) {
        duels().send(sender, key, values);
    }

    // ---------------------------------------------------------------- tab completion

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        List<String> options = new ArrayList<>();
        boolean admin = sender.hasPermission("rexduels.admin");
        if (args.length == 1) {
            options.addAll(SUBCOMMANDS);
            if (admin) {
                options.addAll(ADMIN_SUBCOMMANDS);
            }
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (!(sender instanceof Player player) || (player.canSee(online) && !player.equals(online))) {
                    options.add(online.getName());
                }
            }
            return filter(options, args[0]);
        }
        String first = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            switch (first) {
                case "accept", "deny", "decline" -> {
                    if (sender instanceof Player player) {
                        for (DuelRequest request : duels().requests().incoming(player.getUniqueId(),
                                System.currentTimeMillis())) {
                            options.add(request.senderName());
                        }
                    }
                }
                case "cancel" -> {
                    if (sender instanceof Player player) {
                        for (DuelRequest request : duels().requests().outgoing(player.getUniqueId(),
                                System.currentTimeMillis())) {
                            options.add(request.targetName());
                        }
                    }
                }
                case "stats", "stop" -> Bukkit.getOnlinePlayers().forEach(online -> options.add(online.getName()));
                case "arena" -> {
                    if (admin) {
                        options.addAll(List.of("create", "setspawn", "delete", "enable", "disable", "list", "tp"));
                    }
                }
                case "kit" -> {
                    if (admin) {
                        options.addAll(List.of("save", "delete", "list"));
                    }
                }
                case "help", "forfeit", "leave", "surrender", "top", "leaderboard", "kits", "toggle", "reload" -> {
                }
                default -> {
                    options.addAll(plugin.kits().ids());
                    options.addAll(WAGER_HINTS);
                }
            }
            return filter(options, args[1]);
        }
        if (args.length == 3) {
            if (first.equals("arena") && admin && !args[1].equalsIgnoreCase("create")) {
                options.addAll(plugin.arenas().names());
            } else if (first.equals("kit") && admin && args[1].equalsIgnoreCase("delete")) {
                options.addAll(plugin.kits().ids());
            } else if (!SUBCOMMANDS.contains(first) && !ADMIN_SUBCOMMANDS.contains(first)) {
                options.addAll(WAGER_HINTS);
            }
            return filter(options, args[2]);
        }
        if (args.length == 4 && first.equals("arena") && admin) {
            options.addAll(List.of("1", "2"));
            return filter(options, args[3]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(prefix) && !matches.contains(option)) {
                matches.add(option);
            }
        }
        return matches;
    }
}
