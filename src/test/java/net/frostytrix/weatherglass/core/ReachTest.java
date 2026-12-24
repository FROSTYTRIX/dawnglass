package net.frostytrix.weatherglass.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ReachTest {
    private static final Cell PANE = new Cell(-3, 64, 7);
    private static final Predicate<Cell> OPEN = cell -> false;

    @ParameterizedTest
    @EnumSource(Side.class)
    void openAirFillsExactlyTheCubeInFront(Side front) {
        Set<Cell> cube = new HashSet<>();
        for (int depth = 1; depth <= 5; depth++) {
            for (int across = -2; across <= 2; across++) {
                for (int up = -2; up <= 2; up++) {
                    cube.add(at(front, depth, across, up));
                }
            }
        }
        List<Cell> reached = Reach.of(PANE, front, OPEN);
        assertEquals(125, reached.size());
        assertEquals(cube, new HashSet<>(reached));
        assertFalse(reached.contains(PANE));
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void nearestCellsComeFirst(Side front) {
        List<Cell> reached = Reach.of(PANE, front, OPEN);
        assertEquals(at(front, 1, 0, 0), reached.getFirst());
        int previous = 0;
        for (Cell cell : reached) {
            int steps = Math.abs(cell.x() - PANE.x()) + Math.abs(cell.y() - PANE.y()) + Math.abs(cell.z() - PANE.z());
            assertTrue(steps >= previous, cell + " comes too late");
            previous = steps;
        }
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void aFullFirstBlockIsAllItTouches(Side front) {
        Cell first = at(front, 1, 0, 0);
        assertEquals(List.of(first), Reach.of(PANE, front, first::equals));
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void aWallAcrossIsTouchedButNotPassed(Side front) {
        List<Cell> reached = Reach.of(PANE, front, cell -> depth(front, cell) == 3);
        assertEquals(75, reached.size());
        assertTrue(reached.contains(at(front, 3, 2, -2)));
        assertTrue(reached.stream().allMatch(cell -> depth(front, cell) <= 3));
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void aGapInAWallLetsItThrough(Side front) {
        Cell gap = at(front, 3, 2, 2);
        List<Cell> reached = Reach.of(PANE, front, cell -> depth(front, cell) == 3 && !cell.equals(gap));
        assertEquals(125, reached.size());
        // Straight ahead it is four steps away; through the gap it is twelve, so it comes near the end.
        assertTrue(reached.indexOf(at(front, 4, 0, 0)) > reached.indexOf(at(front, 4, 2, 2)));
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void aWallCannotBeWalkedAroundOutsideTheCube(Side front) {
        Set<Cell> wall = new HashSet<>();
        for (int across = -2; across <= 2; across++) {
            for (int up = -2; up <= 2; up++) {
                wall.add(at(front, 2, across, up));
            }
        }
        List<Cell> reached = Reach.of(PANE, front, wall::contains);
        assertEquals(50, reached.size());
        assertFalse(reached.contains(at(front, 3, 0, 0)));
    }

    @Test
    void aFloorIsTouchedButNothingUnderIt() {
        List<Cell> reached = Reach.of(PANE, Side.EAST, cell -> cell.y() == PANE.y() - 1);
        assertTrue(reached.contains(at(Side.EAST, 5, 2, -1)));
        assertTrue(reached.stream().allMatch(cell -> cell.y() >= PANE.y() - 1));
        assertEquals(100, reached.size());
    }

    @Test
    void theOrderIsAlwaysTheSame() {
        Predicate<Cell> room = cell -> (cell.x() * 7 + cell.y() * 3 + cell.z() * 5) % 4 == 0;
        assertEquals(Reach.of(PANE, Side.SOUTH, room), Reach.of(PANE, Side.SOUTH, room));
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void aTurnedRoomGivesTheSameOrder(Side front) {
        List<Cell> expected = Reach.of(PANE, Side.NORTH, OPEN).stream().map(cell -> relative(Side.NORTH, cell)).toList();
        List<Cell> turned = Reach.of(PANE, front, OPEN).stream().map(cell -> relative(front, cell)).toList();
        assertEquals(expected, turned);
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void eachCellIsAskedAtMostOnceAndNeverThePane(Side front) {
        Map<Cell, Integer> asked = new HashMap<>();
        List<Cell> reached = Reach.of(PANE, front, cell -> {
            asked.merge(cell, 1, Integer::sum);
            return depth(front, cell) == 4;
        });
        assertTrue(asked.values().stream().allMatch(times -> times == 1));
        assertTrue(reached.containsAll(asked.keySet()));
        assertFalse(asked.containsKey(PANE));
    }

    private static Cell at(Side front, int depth, int across, int up) {
        return switch (front) {
            case NORTH -> new Cell(PANE.x() + across, PANE.y() + up, PANE.z() - depth);
            case SOUTH -> new Cell(PANE.x() - across, PANE.y() + up, PANE.z() + depth);
            case WEST -> new Cell(PANE.x() - depth, PANE.y() + up, PANE.z() - across);
            case EAST -> new Cell(PANE.x() + depth, PANE.y() + up, PANE.z() + across);
        };
    }

    /** The cell as (across, up, depth) seen from the pane. */
    private static Cell relative(Side front, Cell cell) {
        int x = cell.x() - PANE.x();
        int up = cell.y() - PANE.y();
        int z = cell.z() - PANE.z();
        return switch (front) {
            case NORTH -> new Cell(x, up, -z);
            case SOUTH -> new Cell(-x, up, z);
            case WEST -> new Cell(-z, up, -x);
            case EAST -> new Cell(z, up, x);
        };
    }

    private static int depth(Side front, Cell cell) {
        return relative(front, cell).z();
    }
}
