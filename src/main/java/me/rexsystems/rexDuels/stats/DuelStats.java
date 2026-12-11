package me.rexsystems.rexDuels.stats;

import java.util.UUID;

/**
 * Lifetime duel record for one player.
 */
public final class DuelStats {

    private final UUID id;
    private String name;
    private int wins;
    private int losses;
    private int draws;
    private int streak;
    private int bestStreak;

    public DuelStats(UUID id, String name) {
        this.id = id;
        this.name = name == null ? "?" : name;
    }

    public synchronized void win() {
        wins++;
        streak++;
        bestStreak = Math.max(bestStreak, streak);
    }

    public synchronized void lose() {
        losses++;
        streak = 0;
    }

    /**
     * A draw does not break or extend the streak.
     */
    public synchronized void draw() {
        draws++;
    }

    public synchronized void restore(int wins, int losses, int draws, int streak, int bestStreak) {
        this.wins = Math.max(0, wins);
        this.losses = Math.max(0, losses);
        this.draws = Math.max(0, draws);
        this.streak = Math.max(0, streak);
        this.bestStreak = Math.max(this.streak, Math.max(0, bestStreak));
    }

    public UUID id() {
        return id;
    }

    public synchronized String name() {
        return name;
    }

    public synchronized void name(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
    }

    public synchronized int wins() {
        return wins;
    }

    public synchronized int losses() {
        return losses;
    }

    public synchronized int draws() {
        return draws;
    }

    public synchronized int streak() {
        return streak;
    }

    public synchronized int bestStreak() {
        return bestStreak;
    }

    public synchronized int played() {
        return wins + losses + draws;
    }

    /**
     * Share of played duels that were won, 0 to 100, rounded to one decimal.
     */
    public synchronized double winRate() {
        int played = wins + losses + draws;
        if (played == 0) {
            return 0D;
        }
        return Math.round(wins * 1000D / played) / 10D;
    }
}
