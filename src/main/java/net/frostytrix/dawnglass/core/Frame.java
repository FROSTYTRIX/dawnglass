package net.frostytrix.dawnglass.core;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The frame of a trimmed pane, in four bars and four corners. Panes that touch in the same plane share no bar, so a wall of
 * them reads as one sheet with a frame around it.
 *
 * <p>Top, bottom, west and east are those of the model, which is drawn with its front to the north. {@link #cell} says where
 * they end up once the model is turned, as the block state file turns it.
 */
public enum Frame {
    TOP(0, 1),
    BOTTOM(0, -1),
    WEST(-1, 0),
    EAST(1, 0),
    TOP_WEST(-1, 1),
    TOP_EAST(1, 1),
    BOTTOM_WEST(-1, -1),
    BOTTOM_EAST(1, -1);

    private final int right;
    private final int up;

    Frame(int right, int up) {
        this.right = right;
        this.up = up;
    }

    /**
     * The parts to draw for a pane with this front. A bar goes when there is a pane to join on its side. A corner goes only
     * when both its bars are gone and the pane across it is there too: otherwise the frame around a bend would have a hole.
     *
     * @param joins whether a place, counted from the pane, holds a trimmed pane with the same front
     */
    public static Set<Frame> shown(Side front, Predicate<Cell> joins) {
        Set<Frame> shown = EnumSet.noneOf(Frame.class);
        for (Frame part : values()) {
            if (!part.isJoined(front, joins)) {
                shown.add(part);
            }
        }
        return Collections.unmodifiableSet(shown);
    }

    private boolean isJoined(Side front, Predicate<Cell> joins) {
        boolean corner = right != 0 && up != 0;
        return joins.test(cell(front))
                && (!corner || joins.test(cell(front, right, 0)) && joins.test(cell(front, 0, up)));
    }

    /** The place this part borders, counted from the pane. */
    public Cell cell(Side front) {
        return cell(front, right, up);
    }

    /** From the model's east and up to the world's. */
    private static Cell cell(Side front, int right, int up) {
        return switch (front) {
            case NORTH -> new Cell(right, up, 0);
            case SOUTH -> new Cell(-right, up, 0);
            case EAST -> new Cell(0, up, right);
            case WEST -> new Cell(0, up, -right);
            case DOWN -> new Cell(-right, 0, up);
            case UP -> new Cell(-right, 0, -up);
        };
    }
}
