package net.frostytrix.weatherglass.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DawnTest {
    @Test
    void theSameDayIsNotADawn() {
        assertFalse(Dawn.passed(0, 0));
        assertFalse(Dawn.passed(0, Dawn.DAY - 1));
        assertFalse(Dawn.passed(Dawn.DAY, 2 * Dawn.DAY - 1));
    }

    @Test
    void dawnIsTheFirstTickOfTheNextDay() {
        assertTrue(Dawn.passed(Dawn.DAY - 1, Dawn.DAY));
        assertTrue(Dawn.passed(0, Dawn.DAY));
    }

    @Test
    void severalMissedDawnsCount() {
        assertTrue(Dawn.passed(18000, 18000 + 40 * Dawn.DAY));
    }

    @Test
    void aClockTurnedBackIsNotADawn() {
        assertFalse(Dawn.passed(100, 99));
        assertFalse(Dawn.passed(3 * Dawn.DAY, 0));
        assertFalse(Dawn.passed(0, -1));
    }

    @Test
    void negativeTimesHaveDawnsToo() {
        assertTrue(Dawn.passed(-1, 0));
        assertFalse(Dawn.passed(-Dawn.DAY, -1));
        assertTrue(Dawn.passed(-Dawn.DAY - 1, -Dawn.DAY));
    }
}
