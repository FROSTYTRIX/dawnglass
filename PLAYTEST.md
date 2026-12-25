# Playtest: fifteen minutes in survival

`./gradlew runClient`, new world, survival, no cheats, seed **`7971`**. You spawn in snowy plains near -48, -16, and a swamp
starts about 50 blocks north, around -38, -60. This was checked in a generated world.

You need 4 copper ingots, 2 glass panes and a cauldron (7 iron). The panes take 6 sand and give 16. Three wool for a bed
saves you the night. Finding the ore is ordinary Minecraft and the least predictable part: if it drags on, skip the
cauldron and steps 8 and 9.

| Time | Do | You should see |
|---|---|---|
| 0:00 | Gather wood, stone, copper, sand, and wool if you see sheep | Picking up a copper ingot unlocks the dawnglass recipe |
| 5:00 | 1. Craft copper, glass pane, copper in a column, twice | Two clear dawnglasses that stack. The tooltip says to leave one under open sky, somewhere snowy, swampy or scorching |
| 5:30 | 2. Stand one in the snow, nothing above it, not even leaves | Copper frame towards you, green frame on the far side, streaked glass. Within a few seconds, snowflakes fall onto its top edge: this place will work |
| 6:00 | 3. Walk north and stand the other in the swamp, clear of the trees | The same pane, with drips falling onto it. Under a tree nothing falls, and nothing would be learned |
| 6:30 | Until dark: in the swamp, build a small hut with a roof and a bare floor, at least 5 blocks deep. No torches inside | Snow settles only on a bare floor in dim light, and water outside in the snow would freeze by itself |
| 10:30 | 4. Sleep. The game doesn't let you any earlier | The swamp pane chimes if you're near it. Drops now hang on its glass, and water falls from its front |
| 11:00 | 5. Break it, go and break the one in the snow | They drop without silk touch, as Misted and Frosted Dawnglass. They don't stack together, and each tooltip mentions the other |
| 12:00 | 6. From inside the hut, set the frosted pane in a wall, one block above the floor | The copper side faces you, and that's the side that works. One layer of snow every 5 seconds, nearest first, at most 5 blocks away |
| 12:30 | 7. Dig a small pool in the floor in front of it and fill it | The water freezes before any more snow falls. A torch right beside it stops that |
| 13:00 | 8. Hang the misted pane two blocks along, with the cauldron on the floor between them, one block out | The cauldron fills with powder snow, one level every few seconds. If the misted pane was first and there was water in it, the water turns to powder snow |
| 14:30 | 9. Take the powder snow with a bucket | The cauldron starts again by itself |
| 15:00 | 10. Put a solid block right in front of the frosted pane | It stops. That's the off switch, and a piston can do it |

Later: the misted pane keeps farmland dark and wet with no water nearby. A pane from a desert, savanna or badlands dries wet
sponges and turns mud to clay.

## New in 0.2: five more minutes

Any world with a frosted pane will do; creative is fine.

| Do | You should see |
|---|---|
| 11. Leave a gap in a roof, at most 5 blocks above the floor. Stand under it, sneak, look up and place the pane | It hangs flat, copper side down, and snowflakes fall into the room. Without sneaking it stands upright |
| 12. Put water in the floor below it | It freezes, nearest first |
| 13. Put a comparator against a working pane, and run redstone dust to a lamp a few blocks away. Right beside a frosted pane, the lamp's own light would stop it | The lamp is on while blocks change and goes out when the pane has nothing left to do |
| 14. Light a small pond (or it freezes), hang the frosted pane by it, and let a tadpole grow up there. It takes 20 minutes, less with slimeballs | A cold frog, green, even in a warm biome |

## New in 0.4: a tour in creative

New world in creative, any seed. Search "dawnglass" in the inventory: eight panes and eight casements. "Pressed" means the block is right in front
of the copper side.

| Do | You should see |
|---|---|
| 1. Hold Shift over a pane in the inventory | One plain line becomes a few short facts |
| 2. Hang a kilned pane against the side of a furnace, copper side to the furnace, and put raw iron in it | It burns with no fuel, and a comparator on the pane reads 15 |
| 3. Point another at a cobblestone wall | It turns to stone, one block every 5 seconds. It can't be undone |
| 4. Point a salted pane at concrete powder, then at copper | All the powder sets at once. The copper ages one block at a time, evenly |
| 5. Hang a salted pane under water, switch to survival and swim near it | You breathe, see and dig as with a conduit, within 16 blocks |
| 6. Hang a hushed pane in a dark room, in survival, at night | No monster appears within 16 blocks. Phantoms still can |
| 7. Put ice beside a lamp in front of a stilled pane | It doesn't melt. Take the pane down, and it does |
| 8. Press a misted and a sunbaked pane on the same cobblestone, from two sides | Gravel, then sand |
| 9. Press a frosted and a sunbaked pane on ice | Packed ice |
| 10. Set fire to planks in front of a misted pane | The fire goes out within a second. Netherrack keeps burning |
| 11. Press a frosted pane on a skeleton spawner, then a clear one | The mob in the cage becomes a stray, then a skeleton again |
| 12. Craft a pane with a copper trapdoor, hang the casement in a wall and use it | It swings open and its climate stops. A lever does the same |
| 13. Sneak and use a pane with both hands empty, three times | It lies on the floor, then hangs in the middle of its block, then stands up facing you |
| 14. Use shears on nine panes in a 3 by 3 square | One big window with one frame |
| 15. Put vanilla glass panes beside an upright pane | They reach out and touch its frame |
| 16. Craft with one casement alone | Its pane, climate included, and the trapdoor stays in the grid |
| 17. In plains or a forest, leave a clear pane under open sky until morning | Pale mist drifts off it towards the nearest snowy, swampy or scorching place, until the next dawn |
| 18. Put sand on top of a stone block in front of a stilled pane, then break the stone | The sand stays up. Break the pane: it still hangs, until something next to it changes |
| 19. Put coral blocks in front of a stilled pane, on land | They keep their colour |
| 20. Shut a few cows or a villager in front of a hushed pane | You don't hear them. A zombie, you do |
| 21. Put dirt right against a misted pane | Mud |
| 22. Aim a dispenser of empty buckets at a cauldron that a misted pane fills, and power it when the comparator lamp goes out | A water bucket appears in the dispenser |

The four new climates are learned in the Nether, on an ocean, in the deep dark and in the End: hang a clear pane there and wait
for a morning. The Nether and the End go by the Overworld's mornings, so sleeping counts, and the Nether and the deep dark need no sky.

## What was tested

- **Rules:** 184 unit tests on climates, dawn, reach, pulse, search rings and window frames.
- **Mechanics:** 358 game tests on a real server, all passing, including a chunk unloaded over a dawn, a full inventory, two
  players on one pane and one cauldron, explosions, pistons, the world's top and bottom, and the clock turned back.
- **New in 0.2:** panes hung flat, the signal through a real comparator and across a chunk unload, a pane switching itself with a
  piston, and frogs under cold, dry, both, wet and no panes.
- **New in 0.3:** what a clear pane shows matches what it learns, at the snow line, at a biome border, under a leaf, under water,
  at the top and bottom of the world, and at night in the rain. Nothing shows in the Nether or the End. In the client, flakes,
  drips and dust were filmed landing on clear panes.
- **New in 0.4:** every row of every table in the design has a test, and each part was attacked by someone who didn't write it.
  That found four real defects, all fixed: slow blast furnaces, heat running out between pulses, a floor pane pushing heads into a
  low ceiling, and monsters spawning on floor glass. In the client: all eight panes with their particles, upright, flat and in the
  floor; a furnace, a cobblestone wall and concrete powder at work; casements open and shut; trimmed windows of every shape; glass
  panes touching the frame; and the morning mist after a real dawn.
- **In the client:** flat panes from below, above and inside a room, with their particles; textures front and back, icons, a wall with both panes running for 1600 ticks, a pane left waiting
  across a real quit and reopen, and both climates collected on this seed's own terrain. No errors from the mod and no
  missing textures in the log. The scenes were set up with commands.
- **Two real clients in one world:** the second player hung a frosted pane by sneaking and looking up. Both saw it flat,
  both saw the pool freeze, and both saw a clear pane learn a swamp at dawn.
- **Cost, measured on an Apple M5:** a pulse takes about 0.01 ms for a finished pane and 0.24 ms with 40 panes around one
  cauldron. 200 panes would add about 0.03 ms to each 50 ms tick, or 0.5 ms if all were crowded like that.
- **New in 0.5, by game tests and by script in the real client:** a pane turned through its three positions; sand, gravel, concrete powder
  and dry coral kept by a stilled pane, next to a set without one that fell and died; a pane broken by hand, after which the sand hung
  until its next update; dirt to mud to clay; a dispenser that kept its bucket when fired early and gave a water bucket when the
  cauldron was full; stacks of casements taken apart with a click and with Shift-click, every trapdoor back.
- **Quiet glass,** by logging what the client plays: door, cow and villager in front of the pane muted; the same door through an open
  casement, a door behind the pane, a zombie, a note block, lit TNT and its blast all played.
- **A real night:** after 5000 ticks, 30 monsters on a dark platform and none on the same platform with a hushed pane.
- **A client on a dedicated server,** on one machine: panes placed, turned and trimmed, a swamp learned at dawn, stone baked, a door muted.
  No errors on either side.
- **A survival run by script, in the real client:** seven panes crafted at a table, placed in snow, a swamp, a desert, an ocean, the deep
  dark, the Nether and the End, one night slept in a bed, all seven filled and collected. Materials and travel came from commands.
- **Cost of 0.4, same machine:** a world without stilled glass pays about 5 ns per random tick, and a base with 25 stilled panes
  about 3 µs per random tick near them. A hushed pane costs 0.1 to 1.5 µs per monster spawn attempt. The morning search takes 0.24 ms
  a tick for about 3 seconds, once per placed pane.

## What nobody tested

- **This run, by hand, in survival.** The timings are estimates. Every step works on its own, but no one has played them in
  a row.
- **Two players far apart.** Two real clients shared one world on one machine, so no real lag. Breaking a pane was only tested
  with mock players.
- **All of the 0.4 tour by hand.** Part of it was played in creative on 0.4.0; that led to 0.4.1. The rest was only scripted.
- **The 0.2 steps by hand.** Sneaking to hang a pane was only done by scripts, and tadpoles were set one tick short of
  growing up.
- **How it feels:** whether a new player understands the signs on a clear pane; whether 5 seconds is too slow, whether snow indoors gets annoying, whether the tooltips are enough.
- **Sound.** The chime and the sponge were never heard; the game ran muted. For 0.5, only which sounds play was checked, not how a quiet base feels.
- **Other mods:** modded biomes, dimensions and clocks, shaders, minimaps, recipe viewers.
- **Months in one world.** The longest a pane has run is a few in-game minutes.
