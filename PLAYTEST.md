# Playtest: ten minutes in survival

`./gradlew runClient`, new world, survival, no cheats, seed **`7971`**. You spawn in snowy plains near -48, -16, and a swamp
starts about 50 blocks north, around -38, -60. This was checked in a generated world.

You need 4 copper ingots, 2 glass panes and a cauldron (7 iron). The panes take 6 sand and give 16. Three wool for a bed
saves you the night. Finding the ore is ordinary Minecraft and the least predictable part: if it drags on, skip the
cauldron and do steps 1 to 7 first.

| Time | Do | You should see |
|---|---|---|
| 0:00 | Gather wood, stone, copper, sand, and wool if you see sheep | Picking up a copper ingot unlocks the weatherglass recipe |
| 5:00 | 1. Craft copper, glass pane, copper in a column, twice | Two clear weatherglasses that stack. The tooltip says to leave one under open sky, somewhere snowy, swampy or scorching |
| 5:30 | 2. Stand one in the snow, under open sky | Copper frame towards you, green frame on the far side, streaked glass |
| 6:00 | 3. Walk north and stand the other in the swamp | The same pane |
| 6:30 | 4. Sleep, or wait for morning | The swamp pane chimes if you're near it. Drops now hang on its glass, and water falls from its front |
| 7:00 | 5. Break it, go back and break the one in the snow | They drop without silk touch, as Misted and Frosted Weatherglass. They don't stack together, and each tooltip mentions the other |
| 7:30 | 6. Put up a wall. Set the frosted pane in it, one block above the floor, standing on the side you want cold | Snowflakes on your side only. One layer of snow every 5 seconds, nearest first |
| 8:00 | 7. Dig a small pool in the floor in front of it and fill it | The water freezes before any more snow falls. A torch right beside it stops that |
| 8:30 | 8. Hang the misted pane two blocks along, with the cauldron on the floor between them, one block out | The cauldron fills with powder snow, one level every few seconds. If the misted pane was first and there was water in it, the water turns to powder snow |
| 9:30 | 9. Take the powder snow with a bucket | The cauldron starts again by itself |
| 10:00 | 10. Put a solid block right in front of the frosted pane | It stops. That's the off switch, and a piston can do it |

Later: the misted pane keeps farmland dark and wet with no water nearby. A pane from a desert, savanna or badlands dries wet
sponges and turns mud to clay.

## What was tested

- **Rules:** 103 unit tests on climates, dawn, reach and pulse.
- **Mechanics:** 60 game tests on a real server, all passing, including a chunk unloaded over a dawn, a full inventory, two
  players on one pane and one cauldron, explosions, pistons, the world's top and bottom, and the clock turned back.
- **In the client:** textures front and back, icons, a wall with both panes running for 1600 ticks, a pane left waiting
  across a real quit and reopen, and both climates collected on this seed's own terrain. No errors from the mod and no
  missing textures in the log. The scenes were set up with commands.

## What nobody tested

- **This run, by hand, in survival.** The timings are estimates. Every step works on its own, but no one has played them in
  a row.
- **Two real players.** Only mock players on one server, so no lag and nothing about what a second screen shows.
- **How it feels:** whether 5 seconds is too slow, whether snow indoors gets annoying, whether the tooltips are enough.
- **Sound.** The chime and the sponge were never heard; the game ran muted.
- **A dedicated server** with a remote client.
- **Other mods:** modded biomes, dimensions and clocks, shaders, minimaps, recipe viewers.
- **Months in one world.** The longest a pane has run is a few in-game minutes.
- **Large builds.** The cost of dozens of panes was never measured.
