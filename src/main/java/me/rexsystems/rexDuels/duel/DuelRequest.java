package me.rexsystems.rexDuels.duel;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * A pending challenge from {@code sender} to {@code target}. Times are epoch millis.
 */
public record DuelRequest(
        UUID sender,
        String senderName,
        UUID target,
        String targetName,
        String kitId,
        BigDecimal wager,
        long createdAt,
        long expiresAt
) {

    public DuelRequest {
        wager = wager == null ? BigDecimal.ZERO : wager;
    }

    public boolean expired(long now) {
        return now >= expiresAt;
    }

    public boolean hasWager() {
        return wager.signum() > 0;
    }

    public boolean involves(UUID player) {
        return sender.equals(player) || target.equals(player);
    }
}
