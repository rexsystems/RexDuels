package me.rexsystems.rexDuels.duel;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageFillTest {

    @Test
    void kitNameKeepsItsColorsButPlayerNamesAreEscaped() {
        String text = DuelManager.fill("{player} picked {kit}", Map.of("player", "<red>Bob", "kit", "<aqua>Sword"));
        assertTrue(text.endsWith("picked <aqua>Sword"));
        assertFalse(text.startsWith("<red>"));
    }

    @Test
    void commandRootIgnoresSlashNamespaceAndArgs() {
        assertEquals("msg", DuelListener.root("/minecraft:MSG Bob hi"));
        assertEquals("spawn", DuelListener.root("/spawn"));
    }
}
