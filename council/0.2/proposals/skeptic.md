# Skeptic: two additions

## 1. Frog Glass

A tadpole that grows up in a pane's reach becomes that climate's frog. Fetch one cold and one dry pane, and one pond at home makes all three froglights.

| Pane | Frog | Froglight |
|---|---|---|
| cold | cold | verdant |
| dry | warm | pearlescent |
| wet, clear, or cold and dry together | the biome's own | as vanilla |

**Month three:** froglights are the late build light, and today they mean hauling tadpoles across the world.

**Cost:** one new event class, `ClimateEffects`, two tooltips, two game tests. No art.

**Against:** a cold pane freezes the tadpoles' open water unless it is lit to 10 or covered. A new player may ice their first pond.

## 2. Resting Pane

A pane with a redstone signal rests: no pulse, no part in mixtures. It keeps its climate. Put a lever by the wet pane or the cold one, and the same cauldron gives powder snow, water or nothing.

| Signal | Pane |
|---|---|
| none | works as in 0.1 |
| any | rests; a clear pane still learns at dawn |

**Month three:** the farm is built, and now you want to choose what it makes. Today the only off switch is a pickaxe.

**Cost:** `WeatherglassBlock` (one `powered` property), the block entity, `ClimateEffects.reachedBy`, blockstate JSON, a tooltip, three game tests.

**Against:** it gives no reason to travel. It's a switch, not a discovery.

---

## Checked in the 26.3 sources

- `Tadpole.ageUp` converts to a frog, then calls `Frog.finalizeSpawn`, which picks the variant from the biome at that spot.
- `spawns_cold_variant_frogs` holds the snowy biomes, `spawns_warm_variant_frogs` desert, savanna and badlands. It also holds jungle and mangrove swamp, which is why wet changes nothing: "wet" has no frog of its own.
- `loot_table/entities/magma_cube.json`: warm gives pearlescent, cold gives verdant, temperate gives ochre.
- NeoForge's `LivingConversionEvent.Post` fires *before* `finalizeSpawn`, so a variant set there is overwritten. Note the frog there and set `FROG_VARIANT` in `EntityJoinLevelEvent`, which comes after. `Entity.setComponent` is public; `Frog.setVariant` is private.
- Resting copies `HopperBlock`: `neighborChanged`, `hasNeighborSignal`, one boolean property.
- "Three froglights" assumes the home biome gives temperate frogs. A base in a desert or in snow gets two.

---

## After round 2

### Frog Glass

| Panes reaching the tadpole as it grows up | Frog | Froglight |
|---|---|---|
| cold | cold | verdant |
| dry | warm | pearlescent |
| cold and dry together | the biome's own | as vanilla |
| wet or clear, or no pane | the biome's own | as vanilla |

Agreed as written in `frogs.md`. It is my round 1 rule.

Final: MERGED INTO Frog glass (`frogs.md`)

### Resting Pane

Withdrawn after the purist's attack. My claim that "the only off switch is a pickaxe" was wrong. A piston pushing a full block in front of the pane already shuts it off, mixtures included, and you can see it. `DESIGN.md` cut redstone control for that reason. A lever would only save one piston, and that doesn't earn a block state.

The rule, for the record: a powered pane rests, an unpowered one works as in 0.1.

Quiet Glass stands alone in `engineer.md`. Its comparator signal can drive that piston, so the loop closes without this.

Final: WITHDRAWN

## Name

**Farpane** (`farpane`): a pane that holds somewhere far away, in one short word that never says "weather".
