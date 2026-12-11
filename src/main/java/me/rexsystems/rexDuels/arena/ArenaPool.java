package me.rexsystems.rexDuels.arena;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Picks a free arena at random so the same one isn't used every time.
 */
public final class ArenaPool {

    private ArenaPool() {
    }

    /**
     * @param ready names of arenas that are enabled and have both spawns
     * @param busy  names of arenas in use
     * @return a free name, or {@code null} if all are busy
     */
    public static String pick(Collection<String> ready, Set<String> busy, Random random) {
        List<String> free = new ArrayList<>();
        for (String name : ready) {
            if (name != null && !busy.contains(name)) {
                free.add(name);
            }
        }
        if (free.isEmpty()) {
            return null;
        }
        return free.get(random.nextInt(free.size()));
    }
}
