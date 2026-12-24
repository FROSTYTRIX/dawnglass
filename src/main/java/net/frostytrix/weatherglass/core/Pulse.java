package net.frostytrix.weatherglass.core;

public final class Pulse {
    public static final int PERIOD = 100;

    private Pulse() {
    }

    public static boolean due(long gameTime, long salt) {
        return Math.floorMod(gameTime, PERIOD) == Math.floorMod(salt, PERIOD);
    }
}
