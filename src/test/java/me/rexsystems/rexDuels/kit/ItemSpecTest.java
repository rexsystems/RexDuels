package me.rexsystems.rexDuels.kit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemSpecTest {

    @Test
    void parsesAmountEnchantsAndFlags() {
        ItemSpec spec = ItemSpec.parse("diamond_sword 2 sharpness:3 unbreaking:1 unbreakable name:<gold>Big_Sword");
        assertEquals("DIAMOND_SWORD", spec.material());
        assertEquals(2, spec.amount());
        assertEquals(3, spec.enchants().get("sharpness"));
        assertEquals(1, spec.enchants().get("unbreaking"));
        assertTrue(spec.unbreakable());
        assertEquals("<gold>Big Sword", spec.name());
    }

    @Test
    void parsesPotionType() {
        ItemSpec spec = ItemSpec.parse("SPLASH_POTION potion:Strong_Healing");
        assertEquals("strong_healing", spec.potion());
        assertEquals(1, spec.amount());
        assertTrue(spec.enchants().isEmpty());
    }

    @Test
    void blankLineIsNothing() {
        assertNull(ItemSpec.parse("  "));
        assertNull(ItemSpec.parse(null));
    }
}
