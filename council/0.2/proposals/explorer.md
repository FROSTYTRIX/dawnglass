# Explorer: additions for 0.2

## 1. Blooming glass

**Trip:** a flower forest, which gives nothing today. Stand the pane among the flowers you want; at dawn it takes that spot's flower.

**You see:** that flower opening on the grass in front of it, one per pulse. The tooltip names it.

| Climate | Block it touches | Becomes |
|---|---|---|
| bloom | air above grass, no flower on its four sides | the pane's flower |

Vanilla's `flower_flower_forest` picks one of 11 by position. No chance.

**Month three:** pistons make a dye garden, and each colour is another walk through the forest.

**Cost:** `Climate`, all of `block/`, `ClimateEffects`; a flower stored on block and item; biome tag, loot, art, lang, tests.

**Against:** bone meal on plains grass already gives 9 of the 11. No mixture.

Final: SHRUNK to one flower per pane, after gremlin's attack: the flower came from where the pane hung, not from the trip.

| Climate | Learned at dawn, under open sky, in | Block it touches | Becomes |
|---|---|---|---|
| bloom, with one flower | a flower forest (biome tag); the flower that forest grows at the pane's spot | air above grass, no flower on its four sides | that flower |

## 2. Cave glass

**Trip:** down. In dripstone or sulfur caves a pane learns at dawn without sky.

**You see:** spikes on your ceiling growing longer.

| Climate | Block it touches | Becomes |
|---|---|---|
| cave | hanging pointed dripstone under a dripstone block with a water source on top | one longer, up to 8 |
| cave | hanging sulfur spike under a sulfur block | one longer, up to 3 |

Vanilla grows both under these conditions, slowly, by chance, to those lengths.

**Month three:** a piston farm for dripstone and sulfur, and a pane worth carrying underground.

**Cost:** the same files as Blooming glass, plus the exception to the sky rule.

**Against:** it bends 0.1's clearest rule, open sky, and few players need much dripstone.

Final: WITHDRAWN (no rule). Engineer: it only speeds up a farm that vanilla already runs under the same conditions. Skeptic: the trip already fills your bag with what the pane makes.

## Name

**Dawnglass** (id `dawnglass`): the glass takes its place in at dawn, and that is the moment you wait for.
