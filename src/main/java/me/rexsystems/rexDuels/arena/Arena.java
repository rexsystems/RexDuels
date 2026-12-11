package me.rexsystems.rexDuels.arena;

/**
 * A place where two players fight. The first spawn is for the player who sent the request.
 */
public final class Arena {

    private final String name;
    private volatile SavedLocation spawn1;
    private volatile SavedLocation spawn2;
    private volatile boolean enabled;

    public Arena(String name, SavedLocation spawn1, SavedLocation spawn2, boolean enabled) {
        this.name = name;
        this.spawn1 = spawn1;
        this.spawn2 = spawn2;
        this.enabled = enabled;
    }

    public String name() {
        return name;
    }

    public SavedLocation spawn1() {
        return spawn1;
    }

    public SavedLocation spawn2() {
        return spawn2;
    }

    public SavedLocation spawn(int index) {
        return index == 1 ? spawn1 : spawn2;
    }

    public void spawn(int index, SavedLocation location) {
        if (index == 1) {
            spawn1 = location;
        } else {
            spawn2 = location;
        }
    }

    public boolean enabled() {
        return enabled;
    }

    public void enabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean complete() {
        return spawn1 != null && spawn2 != null;
    }

    public boolean ready() {
        return enabled && complete();
    }
}
