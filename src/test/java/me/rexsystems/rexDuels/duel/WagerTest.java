package me.rexsystems.rexDuels.duel;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WagerTest {

    @Test
    void winnerTakesBothStakes() {
        assertEquals(new BigDecimal("1000.00"), Wager.payout(new BigDecimal("500"), BigDecimal.ZERO));
    }

    @Test
    void taxComesOffThePot() {
        assertEquals(new BigDecimal("900.00"), Wager.payout(new BigDecimal("500"), new BigDecimal("10")));
    }

    @Test
    void noStakeMeansNoPot() {
        assertEquals(0, Wager.pot(BigDecimal.ZERO).signum());
    }

    @Test
    void limits() {
        BigDecimal min = new BigDecimal("10");
        BigDecimal max = new BigDecimal("1000");
        assertEquals(Wager.Check.TOO_LOW, Wager.check(new BigDecimal("5"), min, max));
        assertEquals(Wager.Check.TOO_HIGH, Wager.check(new BigDecimal("1001"), min, max));
        assertEquals(Wager.Check.OK, Wager.check(new BigDecimal("1000"), min, max));
        assertEquals(Wager.Check.OK, Wager.check(new BigDecimal("1000000"), min, BigDecimal.ZERO));
    }
}
