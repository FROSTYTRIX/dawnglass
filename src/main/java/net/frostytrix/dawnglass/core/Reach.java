package net.frostytrix.dawnglass.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public final class Reach {
    public static final int SIZE = 5;
    private static final int HALF = SIZE / 2;

    private Reach() {
    }

    public static List<Cell> of(Cell pane, Side front, Predicate<Cell> isFullBlock) {
        Cell first = step(pane, front.dx, front.dy, front.dz);
        List<Cell> reached = new ArrayList<>();
        Set<Cell> seen = new HashSet<>();
        reached.add(first);
        seen.add(first);
        // The list is also the queue: cells are appended nearest first while it is being read.
        for (int next = 0; next < reached.size(); next++) {
            Cell cell = reached.get(next);
            if (isFullBlock.test(cell)) {
                continue;
            }
            for (Cell neighbour : neighbours(cell, front)) {
                if (inCube(pane, front, neighbour) && seen.add(neighbour)) {
                    reached.add(neighbour);
                }
            }
        }
        return List.copyOf(reached);
    }

    /** Ordered relative to the front, so a room gives the same result whichever way it is turned. */
    private static List<Cell> neighbours(Cell cell, Side front) {
        int dx = front.dx;
        int dz = front.dz;
        if (front.dy != 0) {
            return List.of(
                    step(cell, 0, front.dy, 0),
                    step(cell, 0, 0, -1),
                    step(cell, 0, 0, 1),
                    step(cell, -1, 0, 0),
                    step(cell, 1, 0, 0),
                    step(cell, 0, -front.dy, 0));
        }
        return List.of(
                step(cell, dx, 0, dz),
                step(cell, 0, -1, 0),
                step(cell, 0, 1, 0),
                step(cell, dz, 0, -dx),
                step(cell, -dz, 0, dx),
                step(cell, -dx, 0, -dz));
    }

    private static Cell step(Cell cell, int dx, int dy, int dz) {
        return new Cell(cell.x() + dx, cell.y() + dy, cell.z() + dz);
    }

    /** Whether a cell is in the cube at all, walls or not. Much cheaper than {@link #of}, so worth asking first. */
    public static boolean inCube(Cell pane, Side front, Cell cell) {
        int x = cell.x() - pane.x();
        int y = cell.y() - pane.y();
        int z = cell.z() - pane.z();
        int depth = x * front.dx + y * front.dy + z * front.dz;
        return depth >= 1 && depth <= SIZE
                && (front.dx != 0 || Math.abs(x) <= HALF)
                && (front.dy != 0 || Math.abs(y) <= HALF)
                && (front.dz != 0 || Math.abs(z) <= HALF);
    }
}
