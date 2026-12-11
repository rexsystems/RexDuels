package me.rexsystems.rexDuels.duel;

import me.rexsystems.rexDuels.util.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Money rules for a wager. Both players put up the same amount; the winner takes the pot minus tax.
 */
public final class Wager {

    public enum Check {
        OK,
        TOO_LOW,
        TOO_HIGH
    }

    private Wager() {
    }

    public static BigDecimal pot(BigDecimal stake) {
        if (stake == null || stake.signum() <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.DOWN);
        }
        return stake.multiply(BigDecimal.valueOf(2)).setScale(2, RoundingMode.DOWN);
    }

    public static BigDecimal payout(BigDecimal stake, BigDecimal taxPercent) {
        return Money.afterTax(pot(stake), taxPercent);
    }

    /**
     * @param max zero or less means no upper limit
     */
    public static Check check(BigDecimal stake, BigDecimal min, BigDecimal max) {
        if (stake == null || stake.signum() <= 0) {
            return Check.TOO_LOW;
        }
        if (min != null && stake.compareTo(min) < 0) {
            return Check.TOO_LOW;
        }
        if (max != null && max.signum() > 0 && stake.compareTo(max) > 0) {
            return Check.TOO_HIGH;
        }
        return Check.OK;
    }
}
