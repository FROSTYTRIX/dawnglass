# Explorer: places that give nothing today

Four new climates and one help for finding them. Each new climate has a home that gives nothing in 0.3.

**Shared rule, so no old base changes.** Only panes placed from 0.4 on can learn the new climates or show Morning Wind. The
exact rule is in `dark_rooms.md`.
Unless said otherwise, a new climate uses the usual 5x5x5 reach, comparator signal, signs, tooltip and flat hanging.

## 1. Morning Wind: a clear pane that points the way

**Job:** exploring. You want a swamp or a desert and have no idea which way to walk. Vanilla has an answer, but only from a
village: cartographers sell maps to swamp huts, jungle temples and desert, savanna or snowy villages, for emeralds and a
compass. On your first days, or far from a village, you pick a direction and hope.

| Clear pane, open sky, at a dawn that gives it nothing | Until the next dawn |
|---|---|
| a place with a climate lies within 2048 blocks | flakes, drips or dust drift away from the pane, towards the nearest one |
| several climates in range | the nearest of each takes turns |
| none in range | nothing |

**You see:** camp for a night, and in the morning flakes stream north and sand streams east. Walk, camp, look again.
**Different from First Signs:** signs fall straight down onto the glass; the wind moves sideways along the ground.
**How:** the server samples biomes in rings, as `BiomeSource.findBiomeHorizontal` does: at most 4225 samples at a
64-block step, spread over many ticks, one result shared by all panes in the same 64 blocks. The direction goes to the
client with the block entity. Dust ignores the speed it is given, so it is drawn as grains appearing further and further out.

**Costs:** `core/Rings` (pure, unit tested), block entity, `animateTick`, one line in the clear tooltip. **Size:** medium.
**Against:** cartographers already do part of this, and finding the place is the adventure. Answer: it needs no village, and it
gives a direction, never a distance, and still costs a night in each camp. A 64-block step can also miss a tiny biome.

**Skeptic's attack:** the wind undoes First Signs. The same flakes would mean "wait here" on one pane and "leave" on the next,
and drips can't blow sideways at all. **Answer:** true on both counts, so the wind no longer uses climate particles. It is
always pale mist (vanilla's `CLOUD`, which keeps the sideways speed it is given and drifts 2 to 4 blocks). So the pair is easy to
tell apart: something lands on the glass, stay; mist leaves the glass, follow it. It no longer says which climate lies there.

**Engineer's attack:** the search never stops early, runs again every morning for an answer that never changes, and clear windows
would stream for ever. **Answer:** all taken. One nearest place means the search ends at its first match; the pane saves the
result; and the mist blows for one morning only.

| Final rule: a clear pane with `placed_since_0_4`, under open sky, at the first dawn after it was placed | Until the next dawn |
|---|---|
| it learns nothing, and a place with a 0.3 climate lies within 2048 blocks | now and then, mist drifts off the glass towards the nearest one |
| none in range, the pane learned, or it stands where it could learn | no mist |
| every later day | no mist. Break it and place it again to ask again |

- The search reads biomes in rings, 64 blocks apart, and stops at the first match: 4225 points at the very worst, once per
  placed pane. A server-wide limit of 64 points a tick, shared by all panes, spreads that over about 3 seconds.
- The pane saves the direction, so a reload in the middle of the morning doesn't search again.

Tooltip: "If mist drifts off it, follow the mist to a better place".

Final: SHRUNK (one direction, one neutral particle, one morning).

## 2. Kiln glass: the Nether

**Job:** building. A stone wall means smelting stacks of cobblestone: fuel, furnaces, hauling, then placing it all.
Kiln glass bakes the blocks where they stand, so you build with cobblestone and leave.

| Climate | Block it touches | Becomes |
|---|---|---|
| kiln | a full block whose furnace recipe gives another full block | that block, one per pulse |
| kiln | a block that is itself the result of a furnace recipe | nothing, so stone never goes on to smooth stone |

So cobblestone becomes stone, clay terracotta, sand glass, sandstone smooth sandstone, and stone bricks crack. Ores, logs and
netherrack don't count: their results are items. It reads the recipes, so other mods' blocks work.
**Learning:** anywhere in the Nether, no sky needed, at the first Overworld dawn, because the Nether has no clock.
**You see:** a grey wall turning smooth block by block. After the dry pane: mud, clay, terracotta, with no furnace at all.
**Speed:** one block every 5 seconds; a furnace takes 10 and burns fuel. A piston line makes it an automatic kiln.

**Costs:** `ClimateEffects`, learning rule, one climate and its texture, tests. **Size:** medium.
**Against:** free smelting, and it bakes the floor and walls you forgot were in reach. Answer: only building blocks, never
ore, charcoal or food; the frosted pane already asks you to mind what it faces; full blocks stop the flow.

Final: MERGED into `nether.md` (skeptic).

## 3. Hush glass: the deep dark

**Job:** defending and lighting. Every dark corner, attic, barn and moody hall needs torches, slabs or carpet, or monsters
spawn in it. Nothing in vanilla lets a room stay dark, unmarked and safe.

| Climate | What happens in its reach |
|---|---|
| hush | monsters don't spawn there naturally |
| hush | spawners, raids, eggs, wardens called by shriekers and monsters walking in: unchanged |

**Learning:** in the deep dark, without sky, at a dawn. It is the only Overworld biome with an empty spawn list
(`MobSpawnSettings.NO_SPAWNS`), so the pane brings home what that place is really like. A dawn counts while the chunk is
unloaded, so you can set it down, sneak out and come back later.
**You see:** slow sculk-coloured motes in its reach. No comparator signal: nothing is changed, only prevented.
**How:** NeoForge's `MobSpawnEvent.PositionCheck`, for natural spawns of monsters only, then the `reaches` check the frogs
already use. No mixin.

**Costs:** `world/HushGlass.java`, learning rule, one climate and its texture, tests. **Size:** small to medium.
**Against:** torches are cheap and one pane covers only 5x5x5. Answer: it isn't for caves, it is for rooms whose look torches
spoil. Cave glass fell because it sped up a farm vanilla already runs; vanilla has no version of this one.

Final: MERGED into `dark_rooms.md` (explorer).

## 4. Tide glass: the oceans

**Job:** building underwater. Today: potions that run out, doors and air pockets, or a conduit, which needs a heart of the sea
and at least 16 prismarine-type blocks around it.

| Climate | Who it touches | Gets |
|---|---|---|
| tide | a player in water or rain, in its reach | Conduit Power for 13 seconds, renewed while they stay |

The effect, its length and the "in water or rain" condition are the conduit's own. It gives breath, sight and faster digging.
**Learning:** under open sky in any biome tagged `is_ocean`, unless 0.3 already gives a climate there (frozen ocean: cold).
A pane on a post or a boat dock works.
**You see:** nautilus-like motes drifting out of the pane, and clear water. You carry it: set it on the wall you're building,
work, move it on. Thirteen seconds is enough to swim to the next pane, so a few panes mark a safe path to a sunken door.
**Reef glass's objection answered:** the trip there already handed you the coral. No ocean trip hands you this.

**Costs:** `world/TideGlass.java`, learning rule, one climate and its texture, tests. **Size:** small to medium.
**Against:** it makes the first conduit less special, and it acts on players, which 0.1 cut. Answer: a conduit reaches at
least 32 blocks and, at full size, kills monsters; this covers one work site. 0.1 cut it for size, not on principle.

**Gremlin's attack:** a 5x5x5 box is too small for building underwater; a potion wins on small jobs and a conduit on big ones.
**Answer:** true, so the range changes. Hush already set the principle: what changes blocks is poured out of the copper side, what
acts on creatures works 16 blocks all around. One pane then covers a 15-block dome, and four cover a 58 by 58 monument, one
layer 33 blocks high, with no moving and no bottles. A conduit still reaches 32 to 96 blocks and kills monsters at full size.
Over 16 blocks, "water or rain" would mean free fast digging on land in every shower, so it now asks for eyes under water.

| Final rule: salted glass, the ocean's one climate | Gets |
|---|---|
| a player whose eyes are under water, within 16 blocks in any direction, through walls | Conduit Power for 13 seconds, renewed on each pulse |
| a player on land, in rain or wading; mobs | nothing |

Comparator: this row never sets it. The same glass also sets concrete powder in its usual reach; that rule is in
`copper_and_concrete.md`, and each row has its own vote. If only this one passes, the glass is still worth its trip.
Tooltip: "Breathe and see under water within 16 blocks".

Final: MERGED into the ocean's one climate, as a row with its own vote. The rule table above is final.

## 5. Still glass: the End

**Job:** building with things that won't stay as you put them. Snow and ice melt beside lamps, coral dies out of water, small
saplings become trees, vines, kelp and bamboo outgrow their place, copper turns green, grass creeps over a path's edge.
Vanilla has a trick for some (wax for copper, shears for vines) and none for snow, ice, dry coral or saplings.

| Climate | Block it touches | What happens |
|---|---|---|
| still | anything that changes by random tick | it doesn't |
| still | living coral out of water | it doesn't die |
| still | redstone, fluids, falling blocks, bone meal, other panes | unchanged |

**Learning:** under open sky in the End, at a dawn; the End has its own clock and sky light, so today's rule works there.
**You see:** faint End motes hanging without moving. A lit snow garden, a dry reef on a shelf, crops held at the prettiest age.
**How:** a small mixin where `BlockState.randomTick` is called and one in the coral blocks, asking a set of held positions
that each pane refreshes on its pulse. The set must be cheap, because every random tick in the world asks it.

**Costs:** `world/StillGlass.java`, a first mixin, learning rule, one climate and its texture, tests. **Size:** large.
**Against:** a first mixin on a hot path, and a farm in its reach silently stops. Answer: it's a pane you fetched from the End
for exactly that, its motes mark the reach, and moving it starts everything again.

Final: MERGED into `stillness.md` (engineer).

## My order

Hush, Tide, Kiln, Morning Wind, Still. Blooming and Cave glass stay out: bone meal still gives 9 of 11 flowers, and vanilla
still grows its own dripstone.
