package me.rexsystems.rexDuels.stats;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatsBookTest {

    @Test
    void streakGrowsAndResetsOnLoss() {
        DuelStats stats = new DuelStats(UUID.randomUUID(), "Alex");
        stats.win();
        stats.win();
        stats.draw();
        stats.win();
        assertEquals(3, stats.streak());
        stats.lose();
        assertEquals(0, stats.streak());
        assertEquals(3, stats.bestStreak());
        assertEquals(5, stats.played());
        assertEquals(60.0, stats.winRate());
    }

    @Test
    void topSortsByWinsThenFewerLosses() {
        StatsBook book = new StatsBook();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        book.recordWin(a, "A", b, "B");
        book.recordWin(a, "A", c, "C");
        book.recordWin(c, "C", b, "B");
        book.recordWin(b, "B", c, "C");
        List<DuelStats> top = book.top(10);
        assertEquals("A", top.get(0).name());
        assertEquals(3, top.size());
        assertEquals(1, book.top(1).size());
    }
}
