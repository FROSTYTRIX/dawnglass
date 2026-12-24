package net.frostytrix.weatherglass.core;

public enum Climate {
    CLEAR, COLD, WET, DRY;

    public static Climate of(boolean snowsHere, boolean hasPrecipitation, float temperature, float downfall) {
        return CLEAR;
    }
}
