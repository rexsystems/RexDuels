package me.rexsystems.rexDuels.arena;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ArenaPoolTest {

    @Test
    void picksOnlyFreeArenas() {
        Random random = new Random(1);
        for (int i = 0; i < 20; i++) {
            assertEquals("c", ArenaPool.pick(List.of("a", "b", "c"), Set.of("a", "b"), random));
        }
    }

    @Test
    void nothingFreeGivesNull() {
        assertNull(ArenaPool.pick(List.of("a"), Set.of("a"), new Random()));
        assertNull(ArenaPool.pick(List.of(), Set.of(), new Random()));
    }
}
