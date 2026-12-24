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

## What was tested

- **Rules:** 113 unit tests on climates, dawn, reach and pulse.
- **Mechanics:** 124 game tests on a real server, all passing, including a chunk unloaded over a dawn, a full inventory, two
  players on one pane and one cauldron, explosions, pistons, the world's top and bottom, and the clock turned back.
- **New in 0.2:** panes hung flat, the signal through a real comparator and across a chunk unload, a pane switching itself with a
  piston, and frogs under cold, dry, both, wet and no panes.
- **New in 0.3:** what a clear pane shows matches what it learns, at the snow line, at a biome border, under a leaf, under water,
  at the top and bottom of the world, and at night in the rain. Nothing shows in the Nether or the End. In the client, flakes,
  drips and dust were filmed landing on clear panes.
- **In the client:** flat panes from below, above and inside a room, with their particles; textures front and back, icons, a wall with both panes running for 1600 ticks, a pane left waiting
  across a real quit and reopen, and both climates collected on this seed's own terrain. No errors from the mod and no
  missing textures in the log. The scenes were set up with commands.
- **Two real clients in one world:** the second player hung a frosted pane by sneaking and looking up. Both saw it flat,
  both saw the pool freeze, and both saw a clear pane learn a swamp at dawn.
- **Cost, measured on an Apple M5:** a pulse takes about 0.01 ms for a finished pane and 0.24 ms with 40 panes around one
  cauldron. 200 panes would add about 0.03 ms to each 50 ms tick, or 0.5 ms if all were crowded like that.

## What nobody tested

- **This run, by hand, in survival.** The timings are estimates. Every step works on its own, but no one has played them in
  a row.
- **Two players far apart.** Two real clients shared one world on one machine, so no real lag. Breaking a pane was only tested
  with mock players.
- **The 0.2 steps by hand.** Sneaking to hang a pane was only done by scripts, and tadpoles were set one tick short of
  growing up.
- **How it feels:** whether a new player understands the signs on a clear pane; whether 5 seconds is too slow, whether snow indoors gets annoying, whether the tooltips are enough.
- **Sound.** The chime and the sponge were never heard; the game ran muted.
- **A dedicated server** with a remote client.
- **Other mods:** modded biomes, dimensions and clocks, shaders, minimaps, recipe viewers.
- **Months in one world.** The longest a pane has run is a few in-game minutes.
