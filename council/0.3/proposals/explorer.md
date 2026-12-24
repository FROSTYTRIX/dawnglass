# Explorer: 0.3 proposals

## 1. The glass tells you

**What it does:** a clear pane that would learn at the next dawn shows it while it waits.

| Clear pane | What drifts around it |
|---|---|
| sees the sky, in a place with a climate | a few of that climate's particles: snow, drops or dust |
| under a roof, or in a place with no climate | nothing |

**The player sees:** they set a pane down in a swamp, and drops gather in front of still-clear glass. In a forest, nothing.
Today both look the same, and the only way to find out is to spend a night: 29 of the 52 Overworld surface biomes give
nothing at normal height.

**Month three:** carry one clear pane as a compass. Walk up a mountain and set it down until snow gathers: that is where it
starts to snow.

**Vanilla check:** biomes send temperature, rain and downfall to the client (`Biome.NETWORK_CODEC`), and it knows sky light
and sea level. The pane can use the exact function that decides at dawn, so the two can't disagree.

**Cost:** `DawnglassBlock`, `DawnglassBlockEntity` (share that function), one tooltip line, one game test on the function.
The particles need eyes, not a test.

**Against:** it adds nothing to do, and it takes away the surprise of the first dawn. A wrong place also stays silent about
why.

Final: MERGED INTO First Signs (`first_signs.md`), with skeptic and engineer. The final rule table is there.

## 2. Reef glass

**What it does:** a fifth climate, from the warm ocean, which gives nothing today. Stand the pane on a post above the reef.

| Climate | Block it touches | Becomes |
|---|---|---|
| reef | still water on top of a living coral block | that block's own coral: brain on brain, fire on fire |

**The player sees:** a bare coral block in a tank at home, and a coral opening on it. The block they chose decides which.

**Month three:** an aquarium that fills itself, and corals to cut again and again with silk touch, far from any reef. A
comparator reads when the tank is full. On the way there: shipwrecks, ocean ruins and the reef itself.

**Vanilla check:** bone meal grows coral only in biomes tagged `produces_corals_from_bonemeal`, and only the warm ocean is
in it (`BoneMealItem.growWaterPlant`). Elsewhere it gives seagrass. So this does something no room at home can do. Vanilla
picks the coral at random; here the block underneath picks, which is one of vanilla's possible results.

**Cost:** `Climate`, `GlassClimate`, `DawnglassBlockEntity`, `ClimateEffects`; textures, models, lang, tests. The biggest
part is the art.

**Against:** corals are only decoration, need silk touch twice, and this climate mixes with no other.

Final: WITHDRAWN (no rule). Gremlin: to get the coral block you stand in a field of corals with silk touch in hand, so the
trip already fills your bag with what the pane makes. Cave glass fell to the same argument. Skeptic added that a piston or water can't harvest coral at home.

## The Nether and the End: checked, not proposed

- **Nether:** every Nether biome is hot and rainless, so by our table it would only give a sunbaked pane, which a desert
  gives sooner. It has no clock and no sky light, so it needs two exceptions. What it does by itself is evaporate water and
  melt ice; a sponge already drains a room.
- **End:** it has a clock and sky light, but its biomes have no climate in our table. Chorus already grows on end stone
  anywhere, so a pane would only speed it up, which is why Cave glass was withdrawn.

I'd rather leave both empty than send someone there for nothing.
