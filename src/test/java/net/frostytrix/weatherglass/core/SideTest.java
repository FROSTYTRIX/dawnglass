package net.frostytrix.weatherglass.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SideTest {
    @ParameterizedTest
    @CsvSource({"NORTH, 0, -1", "SOUTH, 0, 1", "WEST, -1, 0", "EAST, 1, 0"})
    void offsetsMatchTheGame(Side side, int dx, int dz) {
        assertEquals(dx, side.dx);
        assertEquals(dz, side.dz);
    }
}
