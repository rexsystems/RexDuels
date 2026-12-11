package me.rexsystems.rexDuels.duel;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.rexsystems.rexDuels.arena.Arena;
import me.rexsystems.rexDuels.kit.Kit;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * One running duel. Player one sent the request and spawns at the arena's first spawn.
 */
public final class Duel {

    private final UUID one;
    private final String oneName;
    private final UUID two;
    private final String twoName;
    private final Arena arena;
    private final Kit kit;
    private final BigDecimal wager;
    private final AtomicReference<DuelState> state = new AtomicReference<>(DuelState.PREPARING);
    private final AtomicInteger ready = new AtomicInteger();
    private volatile ScheduledTask countdownTask;
    private volatile ScheduledTask limitTask;
    private volatile long fightStartedAt;

    public Duel(UUID one, String oneName, UUID two, String twoName, Arena arena, Kit kit, BigDecimal wager) {
        this.one = one;
        this.oneName = oneName;
        this.two = two;
        this.twoName = twoName;
        this.arena = arena;
        this.kit = kit;
        this.wager = wager == null ? BigDecimal.ZERO : wager;
    }

    public UUID one() {
        return one;
    }

    public UUID two() {
        return two;
    }

    public String oneName() {
        return oneName;
    }

    public String twoName() {
        return twoName;
    }

    public Arena arena() {
        return arena;
    }

    public Kit kit() {
        return kit;
    }

    public BigDecimal wager() {
        return wager;
    }

    public DuelState state() {
        return state.get();
    }

    public boolean move(DuelState from, DuelState to) {
        return state.compareAndSet(from, to);
    }

    /**
     * Moves to {@link DuelState#ENDED} once.
     *
     * @return false if it had already ended
     */
    public boolean finish() {
        while (true) {
            DuelState current = state.get();
            if (current == DuelState.ENDED) {
                return false;
            }
            if (state.compareAndSet(current, DuelState.ENDED)) {
                return true;
            }
        }
    }

    public boolean active() {
        return state.get() != DuelState.ENDED;
    }

    public boolean fighting() {
        return state.get() == DuelState.FIGHTING;
    }

    public int markReady() {
        return ready.incrementAndGet();
    }

    public boolean has(UUID player) {
        return one.equals(player) || two.equals(player);
    }

    public UUID opponent(UUID player) {
        return one.equals(player) ? two : one;
    }

    public String name(UUID player) {
        return one.equals(player) ? oneName : twoName;
    }

    /**
     * 1 for the player who sent the request, 2 for the other.
     */
    public int side(UUID player) {
        return one.equals(player) ? 1 : 2;
    }

    public void countdownTask(ScheduledTask task) {
        this.countdownTask = task;
    }

    public void limitTask(ScheduledTask task) {
        this.limitTask = task;
    }

    public void cancelTasks() {
        ScheduledTask countdown = countdownTask;
        if (countdown != null) {
            countdown.cancel();
        }
        ScheduledTask limit = limitTask;
        if (limit != null) {
            limit.cancel();
        }
    }

    public void markFightStart() {
        this.fightStartedAt = System.currentTimeMillis();
    }

    public long fightSeconds() {
        long start = fightStartedAt;
        return start == 0 ? 0 : Math.max(0, (System.currentTimeMillis() - start) / 1000);
    }
}
