package com.comp2042;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class PowerUpStateTest {
    @Test
    void wrapLastsTenSecondsAndRefreshesWithoutStacking() {
        PowerUpState effects = new PowerUpState();
        assertFalse(effects.hasWrap());

        effects.activate(PowerUpType.WRAP);
        effects.advance(4);
        assertEquals(6, effects.getWrapSeconds(), 0.000001);

        effects.activate(PowerUpType.WRAP);
        assertEquals(10, effects.getWrapSeconds(), 0.000001);
        effects.advance(10);
        assertFalse(effects.hasWrap());
        assertEquals(0, effects.getWrapSeconds());

        effects.advance(1);
        assertEquals(0, effects.getWrapSeconds());
    }

    @Test
    void wrapExpiresAfterEightyFiveNormalSpeedTicks() {
        PowerUpState effects = new PowerUpState();
        effects.activate(PowerUpType.WRAP);

        for (int tick = 0; tick < 85; tick++) {
            effects.advance(1 / 8.5);
        }

        assertFalse(effects.hasWrap());
        assertEquals(0, effects.getWrapSeconds());
    }

    @Test
    void shieldHasOneChargeAndDoesNotExpireWithTime() {
        PowerUpState effects = new PowerUpState();
        effects.activate(PowerUpType.SHIELD);
        effects.activate(PowerUpType.SHIELD);
        effects.advance(100);

        assertTrue(effects.hasShield());
        assertTrue(effects.consumeShield());
        assertFalse(effects.hasShield());
        assertFalse(effects.consumeShield());
    }

    @Test
    void resetClearsBothEffects() {
        PowerUpState effects = new PowerUpState();
        effects.activate(PowerUpType.WRAP);
        effects.activate(PowerUpType.SHIELD);

        effects.reset();

        assertFalse(effects.hasWrap());
        assertFalse(effects.hasShield());
        assertEquals(0, effects.getWrapSeconds());
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void rejectsInvalidElapsedTime(double elapsed) {
        PowerUpState effects = new PowerUpState();
        effects.activate(PowerUpType.WRAP);

        assertThrows(IllegalArgumentException.class, () -> effects.advance(elapsed));
        assertEquals(10, effects.getWrapSeconds());
    }
}
