package net.frostytrix.dawnglass.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import net.frostytrix.dawnglass.core.Rings.Offset;
import org.junit.jupiter.api.Test;

class RingsTest {
    private static final List<Offset> ALL = IntStream.range(0, Rings.COUNT).mapToObj(Rings::at).toList();

    @Test
    void everyPointOfTheGridComesExactlyOnce() {
        Set<Offset> grid = new HashSet<>();
        for (int x = -2048; x <= 2048; x += 64) {
            for (int z = -2048; z <= 2048; z += 64) {
                grid.add(new Offset(x, z));
            }
        }
        assertEquals(4225, Rings.COUNT);
        assertEquals(4225, ALL.size());
        assertEquals(grid, new HashSet<>(ALL));
    }

    @Test
    void theCentreAndTheFirstRing() {
        assertEquals(List.of(
                new Offset(0, 0),
                new Offset(0, -64), new Offset(64, 0), new Offset(0, 64), new Offset(-64, 0),
                new Offset(64, -64), new Offset(64, 64), new Offset(-64, 64), new Offset(-64, -64)), ALL.subList(0, 9));
    }

    @Test
    void ringsNeverGoBack() {
        for (int i = 1; i < ALL.size(); i++) {
            assertTrue(ring(ALL.get(i)) >= ring(ALL.get(i - 1)), "point " + i);
        }
        assertEquals(2048, ring(ALL.getLast()));
    }

    @Test
    void withinARingTheNearestComeFirst() {
        for (int i = 1; i < ALL.size(); i++) {
            Offset before = ALL.get(i - 1);
            Offset now = ALL.get(i);
            if (ring(before) == ring(now)) {
                assertTrue(squaredDistance(now) >= squaredDistance(before), "point " + i);
            }
        }
    }

    /** As a search does it: a few points a tick, keeping only a number in between. */
    @Test
    void aPausedSearchMissesNothing() {
        List<Offset> seen = new ArrayList<>();
        int next = 0;
        while (next < Rings.COUNT) {
            int end = Math.min(next + 50, Rings.COUNT);
            for (; next < end; next++) {
                seen.add(Rings.at(next));
            }
        }
        assertEquals(ALL, seen);
    }

    @Test
    void thereIsNothingOutside() {
        assertThrows(IndexOutOfBoundsException.class, () -> Rings.at(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> Rings.at(Rings.COUNT));
    }

    private static int ring(Offset point) {
        return Math.max(Math.abs(point.x()), Math.abs(point.z()));
    }

    private static long squaredDistance(Offset point) {
        return (long) point.x() * point.x() + (long) point.z() * point.z();
    }
}
