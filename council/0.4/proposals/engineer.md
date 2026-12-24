# Engineer, 0.4: panes that hoppers can feed

A pane works on blocks where they stand. Nothing in a hopper line can use it. Four of these five give a pane a way into
hopper lines; the fifth stops blocks changing. Ideas 2, 3 and 4 need idea 1, but each gets its own vote.
All five are opt-in: a new block, or honeycomb on a pane, which does nothing today. No old base changes.
Vanilla claims were read in the 26.3 sources (`net/minecraft/...`); times are computed, not measured.

## 1. Dawnglass case

**Job:** process stacks in a hopper line. Today concrete powder hardens only as a placed block touching water
(`ConcretePowderBlock`), so a wall's worth is placed and mined by hand. Drying sponges and kelp costs furnace fuel.

**Block:** a small copper and glass case. Craft: any pane + a hopper. It keeps the pane's climate for good and never learns.

| Case | In | Out, one item per pulse (100 ticks) |
|---|---|---|
| wet | concrete powder | concrete of that colour |
| wet | dirt, coarse dirt, rooted dirt | mud |
| dry | mud | clay |
| dry | wet sponge | sponge |
| dry | kelp | dried kelp |
| clear | nothing | nothing |

- Hoppers put in from the top and sides and take results from below, like a furnace. It refuses items it can't use.
- By hand: click with items to put them in, with an empty hand to take results, then input. No GUI. Breaking it drops all.
- Results full: it waits. Comparator: 15 while results wait, else 0. It affects no block around it.

**The player sees:** the item behind the glass, changing. The tooltip lists what this climate takes. Wet case, hopper, dry case: dirt in, clay out.
**Files:** `core/CaseWork` (when to work, when to wait) + unit tests, `CaseBlock`, `CaseBlockEntity` (`WorldlyContainer`),
a client renderer, model, texture, recipe (`TransmuteRecipe` keeps the pane's climate), loot, `CaseTests`. **Size:** large.
**Against:** it's a machine. A pane pours a place into a room; a case is close to a furnace that runs on glass.

## 2. Ice in the case (needs 1)

**Job:** blue ice for boat roads and item streams. One blue ice is 81 ice (two 3x3 recipes, `VanillaRecipeProvider:289, 1387`),
and ice drops only to silk touch (`VanillaBlockLoot:1329`), so pistons can't harvest it. The other source is the wandering
trader, at 6 emeralds a block. It's hours of mining by hand.

| Case | In | Out |
|---|---|---|
| cold | water bucket | ice + the empty bucket |

- If the ice or the bucket has no room, nothing is used.
- Vanilla dispensers already fill buckets from a water source, and crafters already pack ice. This is the missing step.
- 81 pulses make one blue ice: 6 min 45 s per case. Ten cases: about 89 an hour.

**The player sees:** ice behind the glass, and an empty bucket to send back round.
**Files:** one row with two results, tests. **Size:** small after 1.
**Against:** it makes a tedious thing plentiful, and silk touch trips to frozen oceans lose their point. Returning buckets
needs a sorted hopper line, which is the player's problem to build.

## 3. Aged copper (needs 1)

**Job:** green roofs. A copper block tries to age about every 20 minutes loaded, then rolls against its neighbours: any
younger copper within 4 blocks stops it, and same-age ones cut the chance (`ChangeOverTimeBlock`). So a wall ages in
patches over many days, and builders spread copper over fields to beat the rule.

| Case | In | Out |
|---|---|---|
| wet | unwaxed copper that has a next stage | the same block, one stage older |
| wet | waxed or fully oxidized copper | refused |

- One case is one stage. Three in a row give full green, and stopping at one or two gives the shade you want.
- Every shape works, and modded copper too: the stages come from NeoForge's oxidizable data map (`WeatheringCopper.getNext`).

**The player sees:** the block turning greener. **Files:** one lookup, tests. **Size:** small after 1.
**Against:** it doesn't help copper that is already built, and waiting for copper is part of its charm for some players.

## 4. Case on a cauldron (needs 1)

**Job:** lava as endless fuel. Dripstone fills a cauldron with lava, on average every 19 minutes or so
(`PointedDripstoneBlock:92`), but dispensers can't empty it: they scoop only `BucketPickup` blocks and no cauldron is one
(`DispenseItemBehavior:171`). So the player walks round with a bucket. The same goes for the powder snow our own panes make.

| Case, any climate, right under a cauldron | In | Out |
|---|---|---|
| the cauldron is full (lava, water or powder snow) | empty bucket | the filled bucket; the cauldron is emptied |
| not full, or no cauldron | empty bucket | waits |

- Dripstone, cauldron, case, hopper, in one column. Empty buckets come in from a side.
- Filled buckets don't stack, so the case scoops one at a time and waits for the hopper to take it.
- With idea 2: a wet pane fills the cauldron, a case scoops it, a cold case freezes it. Ice with no water source.

**The player sees:** the cauldron above empties and the bucket behind the glass fills.
**Files:** one check above the case, tests. **Size:** small after 1.
**Against:** it's plumbing. Any case does it, so the place the glass remembers plays no part.

## 5. Stillness: honeycomb on a pane

**Job:** keep a build as built. Ice and snow melt in torchlight (`IceBlock:48`, `SnowLayerBlock:99`), saplings used as
bushes become trees, vines and grass spread, copper turns. Today each has its own trick (wax every block, trim every vine)
and I know of none for saplings or ice in bright light.

| Pane | In its reach |
|---|---|
| waxed, any climate | blocks get no random ticks: no melting, growing, spreading, ageing or leaf decay |
| waxed, any climate | this pane's own climate does nothing, and a clear one doesn't learn |
| scraped with an axe | as before, climate intact |

- Honeycomb already means "stay as you are" on copper. Same sound and particles. The item stays waxed when broken.
- Other panes still work there. Coral still dies and water still flows: those use scheduled ticks.
- Side effect to accept: crops there stop too, so the tooltip says "Nothing grows, melts or ages in front of it".

**The player sees:** a duller frame and no drifting particles. It's also a pane you can use as a plain window.
**Files:** `waxed` state (default false, so old panes load unchanged), one mixin where `ServerLevel` calls `randomTick`
(`ServerLevel:553`), an index of waxed panes so each tick stays cheap, texture, tooltip, `StillTests`. **Size:** medium.
**Against:** the mod's first mixin, on a hot path. If the index is ever stale, a farm stops and nobody knows why.

## Looked at and dropped

- **Misted panes hardening concrete or ageing copper in the wall:** old bases would change by themselves.
- **Faster crops:** vanilla farms already scale by adding rows, and a growth multiplier is a number to optimise.
- **Snow layers as an ice source:** a layer drops snowballs only when an entity breaks it (`VanillaBlockLoot`), so pistons get none.
