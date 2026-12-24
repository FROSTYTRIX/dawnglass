package net.frostytrix.dawnglass.block;

import java.util.Locale;

import net.frostytrix.dawnglass.core.Climate;
import net.minecraft.util.StringRepresentable;

public enum GlassClimate implements StringRepresentable {
    CLEAR, COLD, WET, DRY, KILNED, SALTED, HUSHED, STILLED;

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
