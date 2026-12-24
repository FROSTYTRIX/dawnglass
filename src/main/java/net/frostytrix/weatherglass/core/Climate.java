package net.frostytrix.weatherglass.core;

public enum Climate {
    CLEAR, COLD, WET, DRY;

    // Biome values are floats: comparing them with a double 0.8 would leave out biomes at exactly 0.8.
    private static final float WET_DOWNFALL = 0.8F;
    private static final float WET_TEMPERATURE = 0.8F;
    private static final float DRY_TEMPERATURE = 1.0F;

    public static Climate of(boolean snowsHere, boolean hasPrecipitation, float temperature, float downfall) {
        if (snowsHere) {
            return COLD;
        }
        if (hasPrecipitation) {
            return downfall >= WET_DOWNFALL && temperature >= WET_TEMPERATURE ? WET : CLEAR;
        }
        return temperature >= DRY_TEMPERATURE ? DRY : CLEAR;
    }
}
