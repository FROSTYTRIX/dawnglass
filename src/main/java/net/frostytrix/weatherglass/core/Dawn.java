package net.frostytrix.weatherglass.core;

public final class Dawn {
    public static final long DAY = 24000;

    private Dawn() {
    }

    public static boolean passed(long placedAt, long now) {
        return Math.floorDiv(now, DAY) > Math.floorDiv(placedAt, DAY);
    }
}
