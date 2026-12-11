package me.rexsystems.rexDuels.papi;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.rexsystems.rexDuels.RexDuels;
import me.rexsystems.rexDuels.duel.Duel;
import me.rexsystems.rexDuels.stats.DuelStats;
import me.rexsystems.rexDuels.util.TextParser;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * %rexduels_wins%, %rexduels_top_1_name% and the rest. See docs/reference/placeholders.md.
 */
public final class RexDuelsPlaceholders extends PlaceholderExpansion {

    private final RexDuels plugin;

    public RexDuelsPlaceholders(RexDuels plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "rexduels";
    }

    @Override
    public @NotNull String getAuthor() {
        return "RexSystems";
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        String key = params.toLowerCase(Locale.ROOT);
        if (key.startsWith("top_")) {
            return top(key);
        }
        if (key.equals("active")) {
            return String.valueOf(plugin.duels().activeDuels().size());
        }
        if (player == null) {
            return "";
        }
        DuelStats stats = plugin.duels().stats().find(player.getUniqueId());
        Duel duel = plugin.duels().duelOf(player.getUniqueId());
        boolean fighting = duel != null && duel.active();
        return switch (key) {
            case "wins" -> String.valueOf(stats == null ? 0 : stats.wins());
            case "losses" -> String.valueOf(stats == null ? 0 : stats.losses());
            case "draws" -> String.valueOf(stats == null ? 0 : stats.draws());
            case "played" -> String.valueOf(stats == null ? 0 : stats.played());
            case "streak" -> String.valueOf(stats == null ? 0 : stats.streak());
            case "best_streak" -> String.valueOf(stats == null ? 0 : stats.bestStreak());
            case "win_rate" -> String.valueOf(stats == null ? 0D : stats.winRate());
            case "in_duel" -> String.valueOf(fighting);
            case "opponent" -> fighting ? duel.name(duel.opponent(player.getUniqueId())) : "";
            case "kit" -> fighting ? plain(duel.kit().displayName()) : "";
            case "arena" -> fighting ? duel.arena().name() : "";
            case "state" -> fighting ? duel.state().name().toLowerCase(Locale.ROOT) : "";
            default -> null;
        };
    }

    /**
     * top_&lt;n&gt;_name, top_&lt;n&gt;_wins, top_&lt;n&gt;_losses, top_&lt;n&gt;_best_streak
     */
    private String top(String key) {
        String[] parts = key.split("_", 3);
        if (parts.length < 3) {
            return null;
        }
        int position;
        try {
            position = Integer.parseInt(parts[1]);
        } catch (NumberFormatException ex) {
            return null;
        }
        List<DuelStats> top = plugin.duels().stats().top(Math.max(position, 1));
        DuelStats value = position >= 1 && position <= top.size() ? top.get(position - 1) : null;
        return switch (parts[2]) {
            case "name" -> value == null ? "-" : value.name();
            case "wins" -> value == null ? "0" : String.valueOf(value.wins());
            case "losses" -> value == null ? "0" : String.valueOf(value.losses());
            case "best_streak" -> value == null ? "0" : String.valueOf(value.bestStreak());
            default -> null;
        };
    }

    private static String plain(String miniMessage) {
        return PlainTextComponentSerializer.plainText().serialize(TextParser.parse(miniMessage));
    }
}
