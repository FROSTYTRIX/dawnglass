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

**The question that ends it:** a 0.2 base where a sunbaked and a frosted pane already overlap gets snow today, and would stop getting it after the update. That changes a 0.2 rule, and 0.3 may not. I looked for a way round it. Treating only newly hung panes this way would make two identical panes behave differently, which nobody could work out. Vanilla already has the cure as well: carpet or slabs on the floor.

**Explorer's attack, accepted:** the result is something not happening, so nobody would discover it, and it adds a second way for a frosted pane to look dead. A mixture should make something you can point at.

Final: WITHDRAWN. The snow row stays exactly as in 0.2:

| Climate | Block it touches | Becomes |
|---|---|---|
| cold, with or without dry | air above a surface that holds snow, block light under 10 | one layer of snow |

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

**Does it change a 0.2 base?** Only for a golem that would have been melting in front of a frosted pane, and that golem would already be dead. No block, climate or signal rule moves.

**Engineer's attack, accepted:** he dies by doing his job. `SnowGolem`'s ranged attack has a radius of 10, and he walks towards anything further away or out of sight. That takes him out of a 5x5 frost, and with 4 health he melts in about two seconds. Only a fence keeps him in, nothing in the game says so, and a base left alone overnight loses its guard. A wider safe zone would break the reach every pane shares.

Final: WITHDRAWN. Snow golems melt exactly as in vanilla, pane or no pane:

| Snow golem in a place that melts it | Result |
|---|---|
| with or without a frosted pane | melts, as in vanilla |
