package me.rexsystems.rexDuels.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MoneyTest {

    @Test
    void parsesPlainAndSuffixedAmounts() {
        assertEquals(new BigDecimal("2500.00"), Money.parse("2500"));
        assertEquals(new BigDecimal("1500.00"), Money.parse("1.5k"));
        assertEquals(new BigDecimal("3000000.00"), Money.parse("3M"));
        assertEquals(new BigDecimal("1234.56"), Money.parse("1,234.567"));
        assertEquals(new BigDecimal("2000000000.00"), Money.parse("2b"));
    }

    @Test
    void rejectsBadAmounts() {
        assertNull(Money.parse(null));
        assertNull(Money.parse(""));
        assertNull(Money.parse("abc"));
        assertNull(Money.parse("-5"));
        assertNull(Money.parse("0"));
        assertNull(Money.parse("0.001"));
        assertNull(Money.parse("k"));
    }

    @Test
    void formatsCompactAndFull() {
        assertEquals("999", Money.compact(new BigDecimal("999")));
        assertEquals("1.5K", Money.compact(new BigDecimal("1500")));
        assertEquals("2.34M", Money.compact(new BigDecimal("2345678")));
        assertEquals("1,234,567.89", Money.full(new BigDecimal("1234567.89")));
        assertEquals("100", Money.full(new BigDecimal("100.00")));
    }

    @Test
    void taxIsRoundedSoThePayoutNeverGrows() {
        assertEquals(new BigDecimal("950.00"), Money.afterTax(new BigDecimal("1000"), new BigDecimal("5")));
        assertEquals(new BigDecimal("0.00"), Money.tax(new BigDecimal("1000"), BigDecimal.ZERO));
        assertEquals(new BigDecimal("0.01"), Money.tax(new BigDecimal("0.10"), new BigDecimal("5")));
        assertEquals(new BigDecimal("0.00"), Money.afterTax(new BigDecimal("50"), new BigDecimal("250")));
    }
}
