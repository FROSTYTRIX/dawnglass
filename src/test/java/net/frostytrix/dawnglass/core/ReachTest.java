package net.frostytrix.dawnglass.core;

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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class ReachTest {
    private static final Cell PANE = new Cell(-3, 64, 7);
    private static final Predicate<Cell> OPEN = cell -> false;

    @ParameterizedTest
    @EnumSource(value = Side.class, names = {"DOWN", "UP"}, mode = EnumSource.Mode.EXCLUDE)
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
    @EnumSource(value = Side.class, names = {"DOWN", "UP"}, mode = EnumSource.Mode.EXCLUDE)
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
    @EnumSource(value = Side.class, names = {"DOWN", "UP"}, mode = EnumSource.Mode.EXCLUDE)
    void aFullFirstBlockIsAllItTouches(Side front) {
        Cell first = at(front, 1, 0, 0);
        assertEquals(List.of(first), Reach.of(PANE, front, first::equals));
    }

    @ParameterizedTest
    @EnumSource(value = Side.class, names = {"DOWN", "UP"}, mode = EnumSource.Mode.EXCLUDE)
    void aWallAcrossIsTouchedButNotPassed(Side front) {
        List<Cell> reached = Reach.of(PANE, front, cell -> depth(front, cell) == 3);
        assertEquals(75, reached.size());
        assertTrue(reached.contains(at(front, 3, 2, -2)));
        assertTrue(reached.stream().allMatch(cell -> depth(front, cell) <= 3));
    }

    @ParameterizedTest
    @EnumSource(value = Side.class, names = {"DOWN", "UP"}, mode = EnumSource.Mode.EXCLUDE)
    void aGapInAWallLetsItThrough(Side front) {
        Cell gap = at(front, 3, 2, 2);
        List<Cell> reached = Reach.of(PANE, front, cell -> depth(front, cell) == 3 && !cell.equals(gap));
        assertEquals(125, reached.size());
        // Straight ahead it is four steps away; through the gap it is twelve, so it comes near the end.
        assertTrue(reached.indexOf(at(front, 4, 0, 0)) > reached.indexOf(at(front, 4, 2, 2)));
    }

    @ParameterizedTest
    @EnumSource(value = Side.class, names = {"DOWN", "UP"}, mode = EnumSource.Mode.EXCLUDE)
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
    @EnumSource(value = Side.class, names = {"DOWN", "UP"}, mode = EnumSource.Mode.EXCLUDE)
    void aTurnedRoomGivesTheSameOrder(Side front) {
        List<Cell> expected = Reach.of(PANE, Side.NORTH, OPEN).stream().map(cell -> relative(Side.NORTH, cell)).toList();
        List<Cell> turned = Reach.of(PANE, front, OPEN).stream().map(cell -> relative(front, cell)).toList();
        assertEquals(expected, turned);
    }

    @ParameterizedTest
    @EnumSource(value = Side.class, names = {"DOWN", "UP"}, mode = EnumSource.Mode.EXCLUDE)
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

    /** Checksums of every cell in order, recorded from 0.1: adding DOWN must not change what upright panes do. */
    @ParameterizedTest
    @CsvSource({
            "NORTH, 7563236980907396720, -2426399980296807047",
            "SOUTH, -3479968505530441342, 2687620420071614891",
            "WEST, 1487872644858871484, 7860074159627928875",
            "EAST, 2595395830518083894, -7598853719853121031",
    })
    void uprightPanesReachWhatTheyDidBefore(Side front, long inTheOpen, long amongBlocks) {
        Predicate<Cell> scattered = cell -> Math.floorMod(cell.x() * 7 + cell.y() * 3 + cell.z() * 5, 4) == 0;
        assertEquals(inTheOpen, checksum(Reach.of(PANE, front, OPEN)));
        assertEquals(amongBlocks, checksum(Reach.of(PANE, front, scattered)));
    }

    @Test
    void hangingFlatItFillsExactlyTheCubeBelow() {
        Set<Cell> cube = new HashSet<>();
        for (int depth = 1; depth <= 5; depth++) {
            for (int east = -2; east <= 2; east++) {
                for (int south = -2; south <= 2; south++) {
                    cube.add(below(depth, east, south));
                }
            }
        }
        List<Cell> reached = Reach.of(PANE, Side.DOWN, OPEN);
        assertEquals(125, reached.size());
        assertEquals(cube, new HashSet<>(reached));
    }

    @Test
    void hangingFlatTheOrderIsFixedAndNearestFirst() {
        List<Cell> reached = Reach.of(PANE, Side.DOWN, OPEN);
        assertEquals(List.of(below(1, 0, 0), below(2, 0, 0), below(1, 0, -1), below(1, 0, 1), below(1, -1, 0), below(1, 1, 0)),
                reached.subList(0, 6));
        int previous = 0;
        for (Cell cell : reached) {
            int steps = Math.abs(cell.x() - PANE.x()) + PANE.y() - cell.y() + Math.abs(cell.z() - PANE.z());
            assertTrue(steps >= previous, cell + " comes too late");
            previous = steps;
        }
        assertEquals(reached, Reach.of(PANE, Side.DOWN, OPEN));
    }

    @Test
    void hangingFlatAFloorStopsIt() {
        List<Cell> reached = Reach.of(PANE, Side.DOWN, cell -> cell.y() == PANE.y() - 3);
        assertEquals(75, reached.size());
        assertTrue(reached.contains(below(3, 2, -2)));
        assertTrue(reached.stream().allMatch(cell -> cell.y() >= PANE.y() - 3));
    }

    @Test
    void hangingFlatAHoleInTheFloorLetsItThrough() {
        Cell hole = below(3, 2, 2);
        List<Cell> reached = Reach.of(PANE, Side.DOWN, cell -> cell.y() == PANE.y() - 3 && !cell.equals(hole));
        assertEquals(125, reached.size());
        assertTrue(reached.indexOf(below(4, 0, 0)) > reached.indexOf(below(4, 2, 2)));
    }

    @Test
    void hangingFlatAFullFirstBlockIsAllItTouches() {
        Cell first = below(1, 0, 0);
        assertEquals(List.of(first), Reach.of(PANE, Side.DOWN, first::equals));
    }

    /** Lying in the floor is hanging flat turned over: the same cells in the same order, going up. */
    @Test
    void lyingInTheFloorMirrorsHangingFlat() {
        Predicate<Cell> scattered = cell -> Math.floorMod(cell.x() * 7 + cell.y() * 3 + cell.z() * 5, 4) == 0;
        for (Predicate<Cell> room : List.of(OPEN, scattered)) {
            List<Cell> down = Reach.of(PANE, Side.DOWN, room);
            List<Cell> up = Reach.of(PANE, Side.UP, cell -> room.test(turnedOver(cell)));
            assertEquals(down.stream().map(ReachTest::turnedOver).toList(), up);
        }
        List<Cell> reached = Reach.of(PANE, Side.UP, OPEN);
        assertEquals(125, reached.size());
        assertEquals(new Cell(PANE.x(), PANE.y() + 1, PANE.z()), reached.getFirst());
        assertTrue(reached.stream().allMatch(cell -> cell.y() > PANE.y() && cell.y() <= PANE.y() + 5));
    }

    /** Checksums recorded from 0.3: adding UP must not change what flat panes do. */
    @Test
    void hangingFlatReachesWhatItDidBefore() {
        Predicate<Cell> scattered = cell -> Math.floorMod(cell.x() * 7 + cell.y() * 3 + cell.z() * 5, 4) == 0;
        assertEquals(-8770191200432760526L, checksum(Reach.of(PANE, Side.DOWN, OPEN)));
        assertEquals(-8391192971084737169L, checksum(Reach.of(PANE, Side.DOWN, scattered)));
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void theCubeIsWhatOpenAirReaches(Side front) {
        Set<Cell> reached = new HashSet<>(Reach.of(PANE, front, OPEN));
        for (int x = -6; x <= 6; x++) {
            for (int y = -6; y <= 6; y++) {
                for (int z = -6; z <= 6; z++) {
                    Cell cell = new Cell(PANE.x() + x, PANE.y() + y, PANE.z() + z);
                    assertEquals(reached.contains(cell), Reach.inCube(PANE, front, cell), cell.toString());
                }
            }
        }
    }

    private static Cell turnedOver(Cell cell) {
        return new Cell(cell.x(), 2 * PANE.y() - cell.y(), cell.z());
    }

    private static Cell below(int depth, int east, int south) {
        return new Cell(PANE.x() + east, PANE.y() - depth, PANE.z() + south);
    }

    private static long checksum(List<Cell> cells) {
        long sum = cells.size();
        for (Cell cell : cells) {
            sum = sum * 31 + cell.x() * 961L + cell.y() * 31L + cell.z();
        }
        return sum;
    }

    private static Cell at(Side front, int depth, int across, int up) {
        return switch (front) {
            case NORTH -> new Cell(PANE.x() + across, PANE.y() + up, PANE.z() - depth);
            case SOUTH -> new Cell(PANE.x() - across, PANE.y() + up, PANE.z() + depth);
            case WEST -> new Cell(PANE.x() - depth, PANE.y() + up, PANE.z() - across);
            case EAST -> new Cell(PANE.x() + depth, PANE.y() + up, PANE.z() + across);
            case DOWN, UP -> throw new IllegalArgumentException("use below()");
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
            case DOWN, UP -> throw new IllegalArgumentException("only for upright panes");
        };
    }

    private static int depth(Side front, Cell cell) {
        return relative(front, cell).z();
    }
}
