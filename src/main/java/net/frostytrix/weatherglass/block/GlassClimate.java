package net.frostytrix.weatherglass.block;

import java.util.Locale;

import net.frostytrix.weatherglass.core.Climate;
import net.minecraft.util.StringRepresentable;

public enum GlassClimate implements StringRepresentable {
    CLEAR, COLD, WET, DRY;

    public Climate core() {
        return Climate.valueOf(name());
    }

    public static GlassClimate of(Climate climate) {
        return valueOf(climate.name());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
