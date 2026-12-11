package me.rexsystems.rexDuels.duel;

public enum DuelState {
    /** Saving inventories and teleporting both players. */
    PREPARING,
    /** In the arena, frozen, counting down. */
    COUNTDOWN,
    /** Fighting. */
    FIGHTING,
    /** Over; waiting to send both players back. */
    ENDED
}
