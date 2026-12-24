# Gremlin: 0.3 proposals

## 1. Dry Cold

A sunbaked pane keeps the snow off whatever a frosted pane is freezing. The second mixture, and it ends the frosted pane's most annoying habit.

| Climate | Block it touches | Change |
|---|---|---|
| cold, where dry doesn't reach | air above a surface that holds snow, block light under 10 | one layer of snow, as today |
| cold and dry both reach it | the same air | nothing |
| cold | still water with air above, block light under 10 | ice, as today, dry or not |

Snow already lying there stays. Dry never melts anything.

**You see:** a pool that freezes while the floor around it stays clean. Take the sunbaked pane away and the snow comes.

**Month three:** an indoor ice farm. Today its comparator signal falls only after the pane has also snowed every tile in reach; with dry air it falls when the pool is done, so the pistons fire on time. The frosted and sunbaked trips finally need each other.

**Finding out:** the frosted and misted tooltips already point at each other. The sunbaked one gets a few words: "With a frosted pane: ice without snow".

**Vanilla:** in `Biome`, `shouldFreeze` looks only at temperature and light, while `shouldSnow` also needs precipitation. So a cold biome without precipitation freezes water and never gets snow. No biome in vanilla's own data is like that; the rule is there, the place isn't.

**Cost:** the snow row in `ClimateEffects`, using the pane search that cauldrons and frogs share; one line in the lang file; two or three tests in `EffectTests`. No new block, state or art.

**Against:** carpet or slabs already keep snow off a floor, without a trip to the desert. It also changes a 0.2 base where the two climates happen to overlap: snow stops falling there.

## 2. Snowman's Shade

A snow golem doesn't melt where a frosted pane reaches it.

| Snow golem in a biome that melts it | Result |
|---|---|
| a frosted pane reaches it | no melting damage |
| no frosted pane reaches it, or it has walked out | melts, as in vanilla |
| on fire, in lava, wet or hit | hurt, as in vanilla |

**You see:** a snowman standing guard in a desert courtyard, under a frosted skylight, throwing snowballs at the night. Break the pane and he's gone.

**Month three:** snowballs and a guard in a base that could never have either, and a reason for desert players to make the long trip to the snow. In the Nether too, with a pane brought from home.

**Finding out:** players in hot places already know golems die there. A few words in the frosted tooltip: "Snow golems don't melt in front of it".

**Vanilla:** `SnowGolem.aiStep` hurts the golem when `SNOW_GOLEM_MELTS` is true at its position. The desert, savannas, badlands and the Nether set it; no other biome does.

**Cost:** one event class like `FrogGlass`, using `ClimateEffects.reaches`; one line in the lang file; three tests. Melting uses the same damage type as burning, so the class must check that the golem isn't actually on fire.

**Against:** he wanders. Without a fence he walks out of the 5x5 and melts, and the player may blame the pane. It also does nothing for anyone who doesn't live somewhere hot.
