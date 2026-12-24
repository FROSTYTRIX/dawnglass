package net.frostytrix.weatherglass.core;

import java.util.List;
import java.util.function.Predicate;

public final class Reach {
    public static final int SIZE = 5;

    private Reach() {
    }

    public static List<Cell> of(Cell pane, Side front, Predicate<Cell> isFullBlock) {
        return List.of();
    }
}
