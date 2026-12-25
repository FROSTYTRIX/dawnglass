# Dawnglass 0.4

0.1 is everything outside the sections "New in 0.2" to "New in 0.4". Its rules and pace don't change.

Leave a glass pane somewhere overnight, and it brings that place's climate home.

NeoForge 26.3.0.119, Minecraft 26.3, Java 25. Mod id `dawnglass`, package `net.frostytrix.dawnglass`.

## The loop

1. **Craft** a clear dawnglass: copper ingot, glass pane, copper ingot in a column.
2. **Travel**, and stand it under open sky in a place with a strong climate.
3. **Wait for dawn** (or sleep). The glass chimes and takes the climate: frosted, misted or sunbaked.
4. **Bring it home.** It breaks quickly, always drops, and keeps its climate for good.
5. **Set it in a wall.** The climate pours out of its front and works on the blocks there.
6. **Make two climates overlap**, and a cauldron does something neither pane can do alone. Go and find the other one.

No GUI, no fuel, no wear, no chance.

## Rules

**Block.** A thin upright pane, two pixels thick, facing one of four ways. The front faces the player who places it.
Pistons can't move it. State: `facing`, `climate` (`clear`, `cold`, `wet`, `dry`).

**Taking a climate.** Only a clear pane learns, and it learns once. At the first dawn after it was placed, if it sees the
sky, it takes the climate of the biome at its position:

| Climate | Condition, checked in this order | Vanilla biomes |
|---|---|---|
| cold | it snows at that exact height | snowy biomes, high peaks |
| wet | it rains, downfall is 0.8 or more and temperature is 0.8 or more | swamp, mangrove, all jungles, mushroom fields |
| dry | it never rains or snows, and temperature is 1.0 or more | desert, savanna, badlands |
| clear | anything else: no change, tried again next dawn | plains, forest, taiga, ocean |

A dawn is a change of day number on the dimension's clock, so sleeping counts, and so does a dawn that passed while the
chunk was unloaded. If the clock was turned back, the pane starts again from the new time.

Seeing the sky means full sky light: a clear glass roof is fine, a solid one is not. The Nether has no sky, so it gives
nothing yet. A dawn spent under a roof is used up; the pane tries again at the next one.

**Reach.** A cube five blocks deep, five wide and five tall in front of the pane, level with it at the centre. The climate
flows from the block in front of the pane through anything that isn't a full block, one step at a time, nearest first.
A full block is touched but not passed. Full means a full collision shape (`isCollisionShapeFullBlock`), and farmland and
mud count as full too, so those floors don't leak. Doors, soul sand and dirt paths do. So walls hold a climate in, and a piston pushing a block across is
an off switch.

**Pulse.** Every 100 ticks a pane changes one block: the first row below that applies anywhere in reach, on the nearest
block it applies to. More panes work faster. Watering farmland is upkeep, not a change: it is free and covers all of it.

| Climate | Block it touches | Becomes |
|---|---|---|
| cold and wet both reach it | water cauldron | powder snow cauldron at the same level |
| cold and wet both reach it | empty cauldron, or powder snow cauldron that isn't full | one more level of powder snow |
| cold | still water with air above, block light under 10 | ice |
| cold | air above a surface that holds snow, block light under 10 | one layer of snow |
| wet, free | all farmland in reach, every pulse | moisture 7 |
| wet | empty cauldron, or water cauldron that isn't full | one more level of water |
| dry | wet sponge with no water on any side | sponge |
| dry | mud | clay |

Either of the two panes can do the mixed step, so the order they were hung in never matters. Every result is something
vanilla already does somewhere in the world.

**Feel.** Each climate has its own tint and a few vanilla particles drifting from the front. Item names say the climate;
each tooltip says in one line what to do with it, and the
frosted and misted ones hint at each other. The tooltips are the whole tutorial.

## New in 0.2

Chosen by the council (`council/0.2/VERDICT.md`). They work with each other and with every climate 0.1 has.

**Skylight.** Sneak and look mostly up while placing a pane, and it hangs flat with its copper front down. Any other way of
placing works as in 0.1.

- `facing` gains `down` (vanilla's `FACING_HOPPER` property). Panes from 0.1 keep their state.
- The reach is the same 5x5x5 cube, five deep below the pane. Same flow, same order of rows, nearest first.
- It learns like any pane: open sky, first dawn. Flat, it is two pixels thick in the middle of its block.

**Rain.** A pane keeps rain and snow out like vanilla's glass pane does, hung flat or upright (vanilla's
`blocks_motion_no_leaves` block tag). It changes nothing about learning, which goes by sky light.

**Working signal.** A comparator reads a pane:

| Pane | Comparator |
|---|---|
| its last pulse changed a block (watering farmland doesn't count) | 15 |
| finished, blocked, clear, or not pulsed yet | 0 |

The value is saved, so a reload never makes a false edge. It changes at most once per pulse. A pane whose own signal
pushes a block in front of it reads 0 at the next pulse and opens again: it cycles, on purpose.

**Frogs.** A tadpole that grows up where a pane reaches takes that pane's climate, whatever biome the pond is in:

| Panes reaching it as it grows up | Frog |
|---|---|
| cold, no dry | cold |
| dry, no cold | warm |
| both, wet, clear, or none | the biome's own, as in vanilla |

Only tadpoles growing up count: eggs, spawned frogs and other conversions are untouched. The variant is set when the frog
joins the level, because vanilla picks one from the biome after the conversion event.

**Tooltips.** Filled panes get a line about hanging flat and comparators; frosted and sunbaked ones mention tadpoles.

## New in 0.3

Chosen by the council (`council/0.3/VERDICT.md`). No rule changes: both make the first hour readable.

**First signs.** A clear pane shows what it would take if dawn came now:

| Clear pane | What the player sees |
|---|---|
| in a dimension with a clock, at full sky light, where dawn would give a climate | now and then one flake (cold), drip (wet) or grain of dust (dry) falls from above and lands on the glass |
| anywhere else | nothing |

- Signs land on the glass; a filled pane pours out of its copper side. The two must never look alike.
- One shared function decides both the signs and what dawn gives. The client asks it, with no packet and no saved data.
- An upright pane with a block right above it shows no signs, because nothing can fall onto its edge. It still learns.
- Limits: a roof built before dawn stops the signs and the learning together. With the daylight cycle stopped, signs show and
  no dawn comes. The client's light can lag for a moment after a block changes.

**Tooltips.** Filled panes say which side works and how far. The frosted one says that torches stop it. The clear one says what
signs mean.

### Owners in 0.3

Unchanged. Explorer: the signs in `block/` and their tests in `CollectingTests`. Purist: the tooltip checks in `ItemTests`.
Skeptic: `BreakItTests`. Lead: the texts.

```java
DawnglassBlockEntity.climateAtDawn(Level, BlockPos)   // GlassClimate; CLEAR when the pane would learn nothing here
```

## New in 0.4

Chosen by the council (`council/0.4/VERDICT.md`). Panes hung before 0.4 do exactly what they did, with one exception: old misted
panes also put out fire.

**Four new climates.** Learned once, at a dawn, by a clear pane, and only where the 0.3 climates give nothing:

| Climate (id) | Where, checked in this order | Sky |
|---|---|---|
| `kilned` | where water evaporates: the Nether | not needed |
| `hushed` | the deep dark biome | not needed |
| `stilled` | biomes tagged `is_end` | open |
| `salted` | biomes tagged `is_ocean` | open |

New panes in the Nether, which has no clock, and in the End, whose clock no sleeper moves, go by the Overworld's dawns. Signs work as in 0.3.

| Climate | What it does | Comparator |
|---|---|---|
| kilned, a furnace, blast furnace or smoker right in front | if it can cook and has room, the pane keeps it burning, at the speed it has with fuel. Each pulse tops it up to two pulses of heat, so a lost pane or an unloaded chunk never leaves a gap; it goes out within 10 seconds of the last one. Coal in it isn't used while the pane heats it. If it lights its own coal first, the pane waits until that piece can't last to the next pulse | 15 while it heats |
| kilned, anything else in front | bakes the nearest block in the usual reach that is in the block tag `dawnglass:bakes`: cobblestone, cobbled deepslate, sand, red sand, clay. The result is the furnace recipe's | 15 if it changed one |
| salted | sets all concrete powder in reach at once, and ages the least aged unwaxed copper in reach by one stage, nearest first. Both halves of doors and double chests together; open chests wait. Bulbs, waxed copper and statues are left alone | 15 if a block changed |
| salted | gives Conduit Power for 13 seconds to players whose eyes are under water within 16 blocks, through walls | never |
| hushed | no monster spawns naturally within 16 blocks in any direction, through walls. Spawners, raids, patrols, eggs, wardens and visitors are untouched | 0 |
| stilled | blocks in reach get no random tick. Fluids, scheduled ticks, bone meal and blocks outside the reach are untouched | 0 |

"Within 16 blocks" means at most 16 on each axis.

**Pressed.** A pane is pressed on a block that is right in front of its copper side. Either does the step.

| Pressed on the same block | Becomes |
|---|---|
| wet and dry | cobblestone to gravel, gravel to sand |
| cold and dry | ice to packed ice |

| A pane pressed on a spawner of | cold | wet | dry | clear |
|---|---|---|---|---|
| skeleton, stray, bogged, parched | stray | bogged | parched | skeleton |
| zombie, husk, drowned | nothing | drowned | husk | zombie |

The change lasts through spawns and reloads. Trial spawners and other mobs are untouched. A clear pane's comparator stays 0.

**Firebreak.** Every 20 ticks a wet pane puts out fire in its reach, or touching a block it reaches, if rain could put it out and
fire spread is on there; and burning players in its reach. Free, so never a signal. Netherrack fire, soul fire, campfires and mobs burn on.

**Morning wind.** A clear pane under open sky whose first dawn gives nothing looks for the nearest place with a 0.3
climate within 2048 blocks: rings 64 blocks apart, first match wins, once per placed pane, at most 64 points a tick for the whole
server. Until the next dawn, pale mist drifts off the glass that way. Saved with the pane. The search asks
the world generator from the top of the world, judges snow at sea level, skips places outside the world border, and never loads a
chunk. An open casement keeps its first dawn for when it is closed.

**Floor glass.** `facing` gains `up`. Sneak and use an upright pane with both hands empty: it lies down, copper side up, in the bottom
two pixels of its block, flat on the floor (since 0.4.1; the top before). Again, and it stands up facing you. Whoever stands there is lifted onto it, and if someone wouldn't fit under
the ceiling the pane doesn't turn. Standing it back up moves nobody, like a door closing on someone: they can walk out. Mobs walk
over it like a closed trapdoor, even over a hole. Nothing spawns on it, as on vanilla's glass. Reach is the same cube, upwards.

**Casement.** A pane (keeps its climate) and a copper trapdoor. Placed like a pane, upright or hung flat, never on the floor. Hung flat, it opens
against the wall it was placed on, or else against the side you look towards, like a trapdoor; `hinge` saves that side, and an
upright one always saves `north`. Opens by
hand or redstone.
Closed, it is a pane in every way, learning included. Open: no pulse, no part in any climate, no
learning, comparator 0, and you can pass. It keeps rain out either way.

**Open frames.** Shears trim a pane's frame and picture; again puts them back. Two trimmed panes side by side, same facing and
plane, show no frame between them. Only the look changes. The shared edges are worked out in the client's model: the block
state gains one property, `trimmed`. It drops an ordinary pane.

**Fits the wall.** Vanilla glass panes and bars in line with an upright pane reach out and touch its frame. A vanilla pane already
there does so at its next update.

**Rinse.** Removed in 0.5.

**Tooltips.** One plain line saying what the pane does, plus "Hold Shift for more". Shift shows the rest, a fact a line. How to place and trim is
only on the clear pane, which everyone holds first. All texts are in `en_us.json`.

**Limits.** Hushed glass doesn't stop phantoms, which vanilla spawns another way, high above players under open sky · a frozen
ocean gives cold where it snows at that exact spot and salted elsewhere · stilled glass lets lava's random ticks through on purpose ·
mirroring a structure doesn't mirror the side an upright casement opens to. · clicking the
casement recipe in the book takes the first pane it finds, whatever its climate, so look at the result. · a resource pack that
repaints only the ordinary pane doesn't change trimmed ones, which have their own textures.

### Waves

1. New climates and their jobs, pressed, firebreak, spawners, fits the wall, tooltips.
2. Floor glass, casement, open frames, morning wind.
3. Everyone breaks someone else's work.

### Owners in 0.4

The tables below still hold, plus:

| Owner | New files |
|---|---|
| explorer | `world/HushGlass.java`, `gametest/HushTests.java`; wave 2: `core`-free part of the wind in `world/MorningWind.java`, `gametest/WindTests.java` |
| engineer | `world/StillGlass.java`, `mixin/*`, `gametest/StillTests.java`, `gametest/WallTests.java`; wave 2: `core/Rings.java`, `client/*` (trimmed model) |
| gremlin | `world/SpawnerGlass.java`, `gametest/PressedTests.java` |
| skeptic | `world/KilnGlass.java`, `world/TideGlass.java`, `gametest/KilnTests.java`, `gametest/TideTests.java` |
| purist | every new resource except lang; wave 2: `block/CasementBlock.java`, `gametest/CasementTests.java` |
| lead | `dawnglass.mixins.json`, `META-INF/accesstransformer.cfg` |

```java
enum Climate { CLEAR, COLD, WET, DRY, KILNED, SALTED, HUSHED, STILLED;   // of(...) unchanged
    static Climate ofPlace(boolean waterEvaporates, boolean deepDark, boolean end, boolean ocean, boolean openSky) }
enum Side { ..., UP }                                      // dy = 1; Reach mirrors DOWN
// block (explorer)
DawnglassBlock.PLACED_SINCE_0_4                            // BooleanProperty "placed_since_0_4"
DawnglassBlock.isAtWork(BlockState)                        // a pane holding a climate, and not an open casement
DawnglassBlockEntity.climateAtDawn(Level, BlockPos)        // same signature
// each pulse, on the server: panes, clear ones included, ask SpawnerGlass first; filled ones then ClimateEffects.pulse
SpawnerGlass.press(ServerLevel, BlockPos pane, Direction front, Climate)          // boolean, changed the spawner (gremlin)
ClimateEffects.putOutFire(ServerLevel, BlockPos pane, Direction front)            // void; every 20 ticks, wet panes (gremlin)
StillGlass.hold(ServerLevel, BlockPos) / release(ServerLevel, BlockPos)           // on load or learning / on removal or unload (engineer)
StillGlass.holds(ServerLevel, BlockPos target)                                    // boolean, asked by the mixin
// package-private in ClimateEffects, for the other classes in world (gremlin)
record Touched(BlockPos pos, BlockState state); static List<Touched> touched(ServerLevel, BlockPos pane, Direction front);
static void change(ServerLevel, BlockPos, BlockState); static BlockState stateAt(ServerLevel, BlockPos)
KilnGlass.pulse(ServerLevel, BlockPos pane, Direction front, List<Touched> reach) // boolean, called by ClimateEffects (skeptic)
TideGlass.pulse(ServerLevel, BlockPos pane)                                       // void, called by ClimateEffects (skeptic)
```

## Known limits

- With the daylight cycle stopped, or in a dimension with no clock, a clear pane never learns.
- A datapack that changes how many ticks a day has puts the pane's dawn out of step with sunrise.
- Structure blocks and `/clone` copy the time a pane was placed, so an old clear pane can learn at once. Creative only.
- Soul sand and dirt path floors let a climate through to the room below.

## Cut from 0.1

Ice glass feeding hoppers (ice drops nothing without silk touch, so the pitch's claim was false) · more climates (Nether,
End, ocean, thunder) · dry mixtures · wiping or re-teaching a pane · panes joining like vanilla glass ·
waterlogging · a redstone off switch (blocking the flow does it) · effects on mobs, crops' growth speed, copper or fire · hardening
concrete powder ·
config · advancements beyond the recipe unlock · custom sounds and particles.

## Files and owners

Exactly one owner each. Need a change in someone else's file? Ask its owner.

| Owner | Files (under `src/main/java/net/frostytrix/dawnglass/` unless a path is given) |
|---|---|
| lead | all Gradle files, `src/main/templates`, `Dawnglass.java`, `ModContent.java`, `lang/en_us.json`, `src/gametest/.../gametest/TestIndex.java`, `src/gametest/resources`, every `.md` at the root |
| engineer | `core/*`, `src/test/java/**` |
| everyone, 0.2 | see "Owners in 0.2" below |
| explorer | `block/DawnglassBlock.java`, `block/DawnglassBlockEntity.java`, `block/GlassClimate.java`, `block/DawnglassItem.java`, `src/gametest/.../gametest/CollectingTests.java` |
| gremlin | `world/*`, `src/gametest/.../gametest/EffectTests.java` |
| purist | `tools/draw_textures.py`, everything in `src/main/resources` except lang, `src/gametest/.../gametest/ItemTests.java` |
| skeptic | `src/gametest/.../gametest/BreakItTests.java`, `council/BREAKAGE.md` |

## Attacked before code

Skeptic's review changed these: a cauldron filled by the wet pane alone could never take powder snow (now it converts) ·
farmland refilled at moisture 3 looked dry (now free, at every pulse) · a sponge touching water starved the pane · sparse
jungle gave nothing · floors leaked · nothing told the player about light, climates or cauldrons. The lead added water
before snow, so a snowy floor never delays an ice farm.

### Owners in 0.2

The table above still holds, plus: engineer owns `gametest/SignalTests.java`, explorer `gametest/SkylightTests.java`, gremlin
`world/FrogGlass.java` and `gametest/FrogTests.java`.

```java
enum Side { ..., DOWN }                         // gains public final int dy
ClimateEffects.pulse(...)                       // now true only if a block changed; watering farmland no longer counts
ClimateEffects.reaches(ServerLevel, BlockPos target, Climate)   // does a loaded pane of this climate reach this block?
DawnglassBlockEntity.isWorking()                // last pulse changed a block; saved as "working"
```

## Contracts between files

`core` is plain Java with no Minecraft imports.

```java
enum Climate { CLEAR, COLD, WET, DRY;
    static Climate of(boolean snowsHere, boolean hasPrecipitation, float temperature, float downfall) }
final class Dawn { static final long DAY = 24000; static boolean passed(long placedAt, long now) }
record Cell(int x, int y, int z) {}
enum Side { NORTH, SOUTH, WEST, EAST }                       // same offsets as Minecraft's Direction
final class Reach { static final int SIZE = 5;
    static List<Cell> of(Cell pane, Side front, Predicate<Cell> isFullBlock) }   // nearest first, fixed order
final class Pulse { static final int PERIOD = 100; static boolean due(long gameTime, long salt) }
```
```java
// block (explorer)
enum GlassClimate implements StringRepresentable { CLEAR, COLD, WET, DRY; Climate core(); static GlassClimate of(Climate c) }
class DawnglassBlock { static final EnumProperty<Direction> FACING; static final EnumProperty<GlassClimate> CLIMATE; }
// world (gremlin)
final class ClimateEffects { static boolean pulse(ServerLevel level, BlockPos pane, Direction front, Climate climate) }
// lead
final class ModContent { DeferredBlock<DawnglassBlock> DAWNGLASS; DeferredItem<DawnglassItem> DAWNGLASS_ITEM;
    Supplier<BlockEntityType<DawnglassBlockEntity>> DAWNGLASS_ENTITY; }
// gametest: each class has  static void addTo(TestIndex index)  and calls
//   index.test(name, function, maxTicks)    runs beside others, must not touch the clock
//   index.alone(name, function, maxTicks)   own batch, may call helper.setTime
```

The climate travels on the item as vanilla's `minecraft:block_state` component. A clear pane must drop **without** that
component, or used and new clear panes won't stack.

## New in 0.5

Where this section differs from an older one, this one wins. 0.5 makes the mod simpler before it adds anything.

**One rule for every pane.** The mark (`placed_since_0_4`) is gone, from the code, the block states, the contracts and the tests. No version
was ever released, so there are no old panes to protect. Every pane has every job.

**No more rinse.** The recipe is gone. A new pane costs two copper ingots and a glass pane, and rinse could wipe a pane from the End.

**A casement comes apart.** Crafted alone, it gives back the pane, climate included, and the copper trapdoor.

**One gesture.** Sneak and use a pane with both hands empty to turn it: upright, floor, ceiling, upright again, facing you. Laying
it down lifts whoever stands there onto the glass, and is skipped if they wouldn't fit. The ceiling position is skipped if anyone is in
the way. Standing it up always works and moves nobody. So a click always goes to the next position that works. Placing with sneak and a look up
still hangs it flat at once. Casements don't turn.

**Still glass holds sand.** Blocks that fall when nothing is under them (vanilla's `FallingBlock`, so sand, gravel, concrete powder, and
anvils) stay up while a still pane reaches them. When the pane goes, only the block right in front of it falls. The rest hangs until
something updates it, and then each that falls updates the next, so a whole ceiling can come down. Suspicious sand and gravel still fall: they aren't a `FallingBlock`. Blocks already falling pass through. In the same way, coral out of water (blocks, plants and fans) stays alive in its reach, and dies at
its next update once the pane is gone. Every other scheduled tick still runs. An open casement holds nothing.

**Hushed glass is quiet.** On the client, sounds of blocks, animals and villagers (sources `BLOCKS` and `NEUTRAL`) that start in the usual
reach of a hushed pane make no sound. Monsters, players, music, records, note blocks (vanilla files them with
records), weather and the interface stay audible, and so do sounds
already playing. Looping sounds that follow something, like a bee or a minecart, stay audible too: they start once, and a loop stopped here
would stay silent everywhere. It never hides danger: explosions, lit TNT, the sculk
shrieker, the raid horn, a growling wolf, a warning polar bear, a goat about to ram and a trial spawner's ominous item are heard as
always, although vanilla files them under blocks or animals. Sculk, comparators and mobs notice nothing: only the player's ears change.

**Mud.** A wet pane pressed on a block in the tag `minecraft:convertible_to_mud` (dirt, coarse dirt, rooted dirt) turns it into mud, one step a
pulse, with a signal. A dry pane reaching the same block then makes clay, as it always did.

**Buckets.** A dispenser holding an empty bucket and facing a full water or powder snow cauldron takes the contents, if a closed wet or
cold pane reaches that cauldron. The filled bucket goes back as vanilla does for water, the cauldron is left empty. If such a cauldron isn't full
yet, the dispenser only clicks and keeps its bucket: vanilla would throw it out. On a clock, the dispenser also throws out
filled buckets, as vanilla does when they have nowhere to go: put a hopper under them. Any other case is
passed on untouched to the behaviour that was there before.

**Tooltips.** The clear pane says where to go without Shift. Panes with a signal say "A comparator detects when it works". The paired jobs
say which side has to touch.

**Out, and why.** Items in hoppers or chests: the work would be hidden. Blue ice: it would skip vanilla's price. Brewing stands: blaze powder
would be pointless. Coral on salted glass: stilled glass does it with the hook it already needs. No ninth climate, no more pairs.

### Contracts and owners in 0.5

| Who | What |
|---|---|
| lead | `ModContent`, `Dawnglass`, `TestIndex`, `en_us.json`, mixins, access transformer, documents |
| explorer | `DawnglassBlock` (mark out, `turn`), `DawnglassBlockEntity`, `DawnglassItem`, new `client/HushedSound`; `Collecting`, `Skylight`, `Hush`, `WindTests` |
| engineer | `StillGlass`, `ServerLevelMixin`, new `world/CauldronBuckets`; `Still`, `Signal`, `Wall`, new `BucketTests` |
| gremlin | `ClimateEffects` (mud), `SpawnerGlass`; `Effect`, `Pressed`, `Frog` and the other `Break*` tests |
| skeptic | `KilnGlass`, `TideGlass`; `Kiln`, `Tide`, `BreakItTests` |
| purist | recipes, loot, tags, advancements, `CasementBlock`; `Item`, `CasementTests` |

```java
DawnglassBlock.isMarked, PLACED_SINCE_0_4   // gone; delete every use
CauldronBuckets.register()                  // called by the lead once, in common setup, on the main thread
HushedSound                                 // subscribes by itself, client only
```
