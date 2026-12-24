package net.frostytrix.weatherglass.core;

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
        Cell first = new Cell(pane.x() + front.dx, pane.y(), pane.z() + front.dz);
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
        return List.of(
                new Cell(cell.x() + dx, cell.y(), cell.z() + dz),
                new Cell(cell.x(), cell.y() - 1, cell.z()),
                new Cell(cell.x(), cell.y() + 1, cell.z()),
                new Cell(cell.x() + dz, cell.y(), cell.z() - dx),
                new Cell(cell.x() - dz, cell.y(), cell.z() + dx),
                new Cell(cell.x() - dx, cell.y(), cell.z() - dz));
    }

    private static boolean inCube(Cell pane, Side front, Cell cell) {
        int x = cell.x() - pane.x();
        int y = cell.y() - pane.y();
        int z = cell.z() - pane.z();
        int depth = x * front.dx + z * front.dz;
        int across = x * front.dz - z * front.dx;
        return depth >= 1 && depth <= SIZE && Math.abs(across) <= HALF && Math.abs(y) <= HALF;
    }
}
