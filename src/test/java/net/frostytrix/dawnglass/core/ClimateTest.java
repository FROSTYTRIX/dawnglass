package net.frostytrix.dawnglass.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ClimateTest {
    private static final boolean SNOWS = true;
    private static final boolean RAINS = true;

    @Test
    void snowWinsOverEverything() {
        assertEquals(Climate.COLD, Climate.of(SNOWS, RAINS, 0.95F, 0.9F));
        assertEquals(Climate.COLD, Climate.of(SNOWS, !RAINS, 2.0F, 0.0F));
    }

    @Test
    void coldNumbersWithoutSnowAreNotCold() {
        assertEquals(Climate.CLEAR, Climate.of(!SNOWS, RAINS, -0.7F, 0.9F));
    }

    @Test
    void wetStartsAtExactlyItsThresholds() {
        assertEquals(Climate.WET, Climate.of(!SNOWS, RAINS, 0.8F, 0.8F));
        assertEquals(Climate.CLEAR, Climate.of(!SNOWS, RAINS, Math.nextDown(0.8F), 0.8F));
        assertEquals(Climate.CLEAR, Climate.of(!SNOWS, RAINS, 0.8F, Math.nextDown(0.8F)));
    }

    @Test
    void wetNeedsRain() {
        assertEquals(Climate.CLEAR, Climate.of(!SNOWS, !RAINS, 0.8F, 1.0F));
    }

    @Test
    void dryStartsAtExactlyItsThreshold() {
        assertEquals(Climate.DRY, Climate.of(!SNOWS, !RAINS, 1.0F, 0.0F));
        assertEquals(Climate.CLEAR, Climate.of(!SNOWS, !RAINS, Math.nextDown(1.0F), 0.0F));
    }

    @Test
    void dryNeedsNoRain() {
        assertEquals(Climate.CLEAR, Climate.of(!SNOWS, RAINS, 2.0F, 0.0F));
    }

    @ParameterizedTest(name = "evaporates {0}, deep dark {1}, end {2}, ocean {3}, sky {4}")
    @CsvSource({
            "true,  false, false, false, false, KILNED",
            "true,  false, false, false, true,  KILNED",
            "false, true,  false, false, false, HUSHED",
            "false, true,  false, false, true,  HUSHED",
            "false, false, true,  false, true,  STILLED",
            "false, false, true,  false, false, CLEAR",
            "false, false, false, true,  true,  SALTED",
            "false, false, false, true,  false, CLEAR",
            "false, false, false, false, true,  CLEAR",
            "false, false, false, false, false, CLEAR",
    })
    void eachPlaceGivesItsOwnClimate(boolean evaporates, boolean deepDark, boolean end, boolean ocean, boolean sky, Climate expected) {
        assertEquals(expected, Climate.ofPlace(evaporates, deepDark, end, ocean, sky));
    }

    /** A modded biome can be several of these at once. */
    @ParameterizedTest
    @CsvSource({
            "true,  true,  true,  true,  KILNED",
            "false, true,  true,  true,  HUSHED",
            "false, false, true,  true,  STILLED",
    })
    void placesAreCheckedInAFixedOrder(boolean evaporates, boolean deepDark, boolean end, boolean ocean, Climate expected) {
        assertEquals(expected, Climate.ofPlace(evaporates, deepDark, end, ocean, true));
    }

    // Vanilla 26.3 overworld values: temperature, downfall, has_precipitation. None of these see snow at sea level.
    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "swamp,                    0.8,  0.9, true,  WET",
            "mangrove_swamp,           0.8,  0.9, true,  WET",
            "jungle,                   0.95, 0.9, true,  WET",
            "bamboo_jungle,            0.95, 0.9, true,  WET",
            "sparse_jungle,            0.95, 0.8, true,  WET",
            "mushroom_fields,          0.9,  1.0, true,  WET",
            "desert,                   2.0,  0.0, false, DRY",
            "savanna,                  2.0,  0.0, false, DRY",
            "savanna_plateau,          2.0,  0.0, false, DRY",
            "windswept_savanna,        2.0,  0.0, false, DRY",
            "badlands,                 2.0,  0.0, false, DRY",
            "eroded_badlands,          2.0,  0.0, false, DRY",
            "wooded_badlands,          2.0,  0.0, false, DRY",
            "plains,                   0.8,  0.4, true,  CLEAR",
            "sunflower_plains,         0.8,  0.4, true,  CLEAR",
            "beach,                    0.8,  0.4, true,  CLEAR",
            "forest,                   0.7,  0.8, true,  CLEAR",
            "flower_forest,            0.7,  0.8, true,  CLEAR",
            "dark_forest,              0.7,  0.8, true,  CLEAR",
            "pale_garden,              0.7,  0.8, true,  CLEAR",
            "birch_forest,             0.6,  0.6, true,  CLEAR",
            "dappled_forest,           0.6,  0.6, true,  CLEAR",
            "cherry_grove,             0.5,  0.8, true,  CLEAR",
            "meadow,                   0.5,  0.8, true,  CLEAR",
            "taiga,                    0.25, 0.8, true,  CLEAR",
            "old_growth_pine_taiga,    0.3,  0.8, true,  CLEAR",
            "old_growth_spruce_taiga,  0.25, 0.8, true,  CLEAR",
            "windswept_hills,          0.2,  0.3, true,  CLEAR",
            "stony_shore,              0.2,  0.3, true,  CLEAR",
            "stony_peaks,              1.0,  0.3, true,  CLEAR",
            "river,                    0.5,  0.5, true,  CLEAR",
            "ocean,                    0.5,  0.5, true,  CLEAR",
            "warm_ocean,               0.5,  0.5, true,  CLEAR",
    })
    void vanillaBiomesWithoutSnow(String biome, float temperature, float downfall, boolean rains, Climate expected) {
        assertEquals(expected, Climate.of(!SNOWS, rains, temperature, downfall));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "snowy_plains,   0.0, 0.5",
            "ice_spikes,     0.0, 0.5",
            "snowy_taiga,   -0.5, 0.4",
            "snowy_beach,   0.05, 0.3",
            "frozen_river,   0.0, 0.5",
            "grove,         -0.2, 0.8",
            "snowy_slopes,  -0.3, 0.9",
            "jagged_peaks,  -0.7, 0.9",
            "frozen_peaks,  -0.7, 0.9",
    })
    void vanillaBiomesWithSnow(String biome, float temperature, float downfall) {
        assertEquals(Climate.COLD, Climate.of(SNOWS, RAINS, temperature, downfall));
    }
}
