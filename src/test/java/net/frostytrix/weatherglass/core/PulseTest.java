package net.frostytrix.weatherglass.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PulseTest {
    @ParameterizedTest
    @ValueSource(longs = {0, 1, 99, 100, 12345, -1, -100, -12345, Long.MIN_VALUE, Long.MAX_VALUE})
    void comesOncePerPeriodAndAlwaysAtTheSameInterval(long salt) {
        long first = firstDue(salt);
        for (long time = 0; time < 5 * Pulse.PERIOD; time++) {
            assertEquals((time - first) % Pulse.PERIOD == 0, Pulse.due(time, salt), "at tick " + time);
        }
    }

    @Test
    void saltsSpreadPanesOverTheWholePeriod() {
        Set<Long> ticks = new HashSet<>();
        for (long salt = -Pulse.PERIOD / 2; salt < Pulse.PERIOD / 2; salt++) {
            ticks.add(firstDue(salt));
        }
        assertEquals(Pulse.PERIOD, ticks.size());
    }

    @Test
    void hugeValuesDoNotOverflow() {
        assertTrue(Pulse.due(Long.MAX_VALUE, Long.MAX_VALUE));
        assertFalse(Pulse.due(Long.MAX_VALUE, Long.MAX_VALUE - 1));
    }

    private static long firstDue(long salt) {
        for (long time = 0; time < Pulse.PERIOD; time++) {
            if (Pulse.due(time, salt)) {
                return time;
            }
        }
        throw new AssertionError("no pulse in a whole period for salt " + salt);
    }
}
