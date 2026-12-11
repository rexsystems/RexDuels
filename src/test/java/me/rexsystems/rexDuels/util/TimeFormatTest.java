package me.rexsystems.rexDuels.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeFormatTest {

    @Test
    void clock() {
        assertEquals("0:05", TimeFormat.clock(5));
        assertEquals("1:15", TimeFormat.clock(75));
        assertEquals("1:02:05", TimeFormat.clock(3725));
    }
}
