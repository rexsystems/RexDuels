package me.rexsystems.rexDuels.stats;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * All players' duel records, kept in memory. {@link StatsStore} writes it to disk.
 */
public final class StatsBook {

    public static final Comparator<DuelStats> BY_WINS = Comparator
            .comparingInt(DuelStats::wins).reversed()
            .thenComparingInt(DuelStats::losses)
            .thenComparing(DuelStats::name, String.CASE_INSENSITIVE_ORDER);

    private final Map<UUID, DuelStats> stats = new ConcurrentHashMap<>();

    public DuelStats get(UUID id, String name) {
        DuelStats value = stats.computeIfAbsent(id, key -> new DuelStats(key, name));
        value.name(name);
        return value;
    }

    public DuelStats find(UUID id) {
        return stats.get(id);
    }

    public void recordWin(UUID winner, String winnerName, UUID loser, String loserName) {
        get(winner, winnerName).win();
        get(loser, loserName).lose();
    }

    public void recordDraw(UUID a, String aName, UUID b, String bName) {
        get(a, aName).draw();
        get(b, bName).draw();
    }

    /**
     * Players with at least one win, most wins first.
     */
    public List<DuelStats> top(int limit) {
        List<DuelStats> sorted = new ArrayList<>();
        for (DuelStats value : stats.values()) {
            if (value.wins() > 0) {
                sorted.add(value);
            }
        }
        sorted.sort(BY_WINS);
        return limit > 0 && sorted.size() > limit ? List.copyOf(sorted.subList(0, limit)) : List.copyOf(sorted);
    }

    public Collection<DuelStats> all() {
        return List.copyOf(stats.values());
    }

    public void load(Collection<DuelStats> loaded) {
        stats.clear();
        for (DuelStats value : loaded) {
            stats.put(value.id(), value);
        }
    }
}
