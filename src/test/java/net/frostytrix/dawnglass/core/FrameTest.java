package net.frostytrix.dawnglass.core;

import static net.frostytrix.dawnglass.core.Frame.BOTTOM;
import static net.frostytrix.dawnglass.core.Frame.BOTTOM_EAST;
import static net.frostytrix.dawnglass.core.Frame.BOTTOM_WEST;
import static net.frostytrix.dawnglass.core.Frame.EAST;
import static net.frostytrix.dawnglass.core.Frame.TOP;
import static net.frostytrix.dawnglass.core.Frame.TOP_EAST;
import static net.frostytrix.dawnglass.core.Frame.TOP_WEST;
import static net.frostytrix.dawnglass.core.Frame.WEST;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class FrameTest {
    private static final Set<Frame> ALL = EnumSet.allOf(Frame.class);

    @ParameterizedTest
    @EnumSource(Side.class)
    void aLonePaneHasItsWholeFrame(Side front) {
        assertEquals(ALL, shown(front));
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void aPaneInTheMiddleOfAWallHasNone(Side front) {
        assertEquals(Set.of(), shown(front, Frame.values()));
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void besideOnePaneOnlyTheSharedBarGoes(Side front) {
        assertEquals(EnumSet.complementOf(EnumSet.of(WEST)), shown(front, WEST));
        assertEquals(EnumSet.complementOf(EnumSet.of(TOP)), shown(front, TOP));
    }

    /** Three panes in an L: the one at the bend keeps the corner between the two others. */
    @ParameterizedTest
    @EnumSource(Side.class)
    void theCornerInsideABendStays(Side front) {
        assertEquals(EnumSet.of(BOTTOM, EAST, TOP_WEST, TOP_EAST, BOTTOM_WEST, BOTTOM_EAST), shown(front, TOP, WEST));
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void theCornerOfASquareKeepsItsOutsideOnly(Side front) {
        assertEquals(EnumSet.of(BOTTOM, EAST, TOP_EAST, BOTTOM_WEST, BOTTOM_EAST), shown(front, TOP, WEST, TOP_WEST));
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void aPaneThatOnlyTouchesByItsCornerJoinsNothing(Side front) {
        assertEquals(ALL, shown(front, TOP_WEST));
    }

    /** What joins is beside the pane, never in front of it or behind it. */
    @ParameterizedTest
    @EnumSource(Side.class)
    void theEightPlacesAreAroundThePaneInItsPlane(Side front) {
        Set<Cell> plane = new HashSet<>();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    boolean inPlane = x * front.dx + y * front.dy + z * front.dz == 0;
                    if (inPlane && (x != 0 || y != 0 || z != 0)) {
                        plane.add(new Cell(x, y, z));
                    }
                }
            }
        }
        assertEquals(plane, Arrays.stream(Frame.values()).map(part -> part.cell(front)).collect(Collectors.toSet()));
    }

    /** As the block state file turns the model: y 90 for east, x 90 and y 180 for down, and so on. */
    @Test
    void topAndWestFollowTheModel() {
        assertPlaces(Side.NORTH, new Cell(0, 1, 0), new Cell(-1, 0, 0));
        assertPlaces(Side.EAST, new Cell(0, 1, 0), new Cell(0, 0, -1));
        assertPlaces(Side.SOUTH, new Cell(0, 1, 0), new Cell(1, 0, 0));
        assertPlaces(Side.WEST, new Cell(0, 1, 0), new Cell(0, 0, 1));
        assertPlaces(Side.DOWN, new Cell(0, 0, 1), new Cell(1, 0, 0));
        assertPlaces(Side.UP, new Cell(0, 0, -1), new Cell(1, 0, 0));
    }

    private static void assertPlaces(Side front, Cell top, Cell west) {
        assertEquals(top, TOP.cell(front), front + " top");
        assertEquals(west, WEST.cell(front), front + " west");
    }

    private static Set<Frame> shown(Side front, Frame... neighbours) {
        Set<Cell> there = Arrays.stream(neighbours).map(part -> part.cell(front)).collect(Collectors.toSet());
        return Frame.shown(front, there::contains);
    }
}
