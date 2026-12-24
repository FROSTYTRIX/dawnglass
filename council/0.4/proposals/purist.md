# Purist: 0.4

Checked in the 26.3 sources unless a line says otherwise. Every new block keeps the climate of the pane it was made from: vanilla's
`crafting_transmute` recipe, the one that dyes shulker boxes, copies the item's components.

## 1. Bell Glass
**Job: building.** Green copper roofs and hard concrete. Vanilla lets a copper block try to age about once a game day, and
copper of the same age nearby slows it down. Concrete powder has to be set in water and mined out, block by block.

**What it is:** a glass bell with a copper knob, made from a dawnglass and a copper block. It works only on the block under it.

| Bell | Block right under it | Becomes, one step per pulse |
|---|---|---|
| misted | unwaxed copper | the next stage, up to oxidized |
| misted | concrete powder | concrete of that colour |
| misted | dirt, coarse dirt, rooted dirt | mud |
| sunbaked | mud, wet sponge | clay, sponge |

Copper doors, chests and statues are left out: they have two halves or hold data. Frosted does nothing yet. A clear bell learns
at dawn like a pane. A comparator reads it like a pane, so pistons can swap the block at the stage you want.

**Player sees:** copper turning green under glass, a stage every five seconds.
**Old objection:** Clay Weather and concrete were refused because a pane would change builds that merely stood in reach. A bell
touches one block, and you put it there.
**Cost:** one block and item, a block entity shared with the pane, a one-block rule in `world`, 8 or so textures, tests.
**Size:** medium.
**Against:** a water bottle, a bucket or a pane already does every row but copper. Copper is the reason to build it.

## 2. Casement

**Job: building and automating.** A window you can open. Today a pane is a wall: to walk through, or to stop its climate, you
break it or hide a piston in front.

**What it is:** a dawnglass on hinges, made from a dawnglass and a copper trapdoor. It opens by hand or by redstone.

| Casement | Climate | Way through |
|---|---|---|
| closed | works exactly like a pane, copper side out | blocked |
| open | rests: no pulse, no part in mixtures, no frogs | open, the glass stands against the side |

**Player sees:** the window swing aside, and the snow stop. The off switch is something you can see.

**Month three:** one lever changes a cauldron from powder snow to water. A door sensor or a daylight detector runs a window.

**Old objection:** Resting Pane was refused, by me too, because a piston does it and its off state was invisible. This one is a
real window with a second job, and open looks open.

**Cost:** one block and item, an `open` and a `powered` property, a check in `ClimateEffects`, models that reuse the pane's
textures, tests. **Size:** medium.
**Against:** a player can still get most of it with one sticky piston. One block high, it's a hatch: you need two for a doorway.

## 3. Floor Glass

**Job: farming and building.** Tall greenhouses and halls. Reach is five blocks, so a skylight in a ceiling six or more above
the floor does nothing there, and a wall pane shows.

**What it does:** sneak and look mostly down while placing, and the pane lies flat with its copper front up.

| Placed | Front | Reach |
|---|---|---|
| sneaking, looking mostly down | up | the same 5x5x5 cube, above the pane |
| any other way | as in 0.2 | as in 0.2 |

It lies level with the floor, so you walk on it. The climate rises through it into the room.

**Player sees:** a glass floor with flakes, drops or dust rising. A misted one under the path between two raised beds waters both.

**Cost:** `facing` gains `up`, and with it `Side`, `Reach`, shape, placement, blockstates, one model, a tooltip, tests. Panes
already placed keep their state. **Size:** small.
**Against:** a 0.3 player who sneaks and looks down to place an upright pane gets a flat one. The tooltip has to say it.

## 4. Open Frames

**Job: building.** Big windows. Nine panes in a wall are nine copper frames with a double bar at every joint, so the view is
a grid.

**What it does:** use shears on a pane to trim its frame. Use them again to put it back.

| Two trimmed panes side by side, same facing, in the same plane | Shared edge |
|---|---|
| both trimmed | no frame between them, the glass runs through |
| one trimmed, one not | both frames stay, as today |

Only the look changes. Each pane keeps its own climate, reach and signal.

**Player sees:** one big window with a single copper frame around it.

**Vanilla:** shears already trim blocks through a hook NeoForge offers to every block (`SHEARS_TRIM`).

**Cost:** a `trimmed` property and four edge properties, a multipart blockstate, glass textures without a frame, tests of the
edges. **Size:** medium, mostly art.
**Against:** it does nothing but look better, and in 0.3 I said each frame is one memory. It's a choice here, not the default.
