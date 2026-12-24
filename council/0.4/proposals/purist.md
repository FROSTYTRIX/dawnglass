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

**Final: MERGED** into `copper_and_concrete.md`, vote B. The bell stays, for copper on the spot and for stacks in a chest or barrel.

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

**Engineer's attack, accepted in full:** the month-three example is wrong. A wet pane fills only an empty cauldron or a water one, so
the powder snow stays until someone empties it. What a lever can choose is what the *next empty* cauldron fills with.
**What does it do by redstone that a sticky piston doesn't?** In logic, nothing. The difference is where the machine goes. The piston
and its block have to stand right in front of the glass, in the room and in the view. For a skylight that means hanging from the
ceiling. A casement needs only a powered block beside it. By hand, it's a window and a hatch, which a piston never is.
**It hangs flat too:** engineer is right that skylights need it most. That is now in the rule.

**Final: KEPT, widened to skylights**

| Casement | Rule |
|---|---|
| placing | like a pane: upright, or flat with the front down when sneaking and looking mostly up |
| closed | everything a pane does, learning included |
| open, by hand or redstone | swings against the side of its block. No pulse, mixtures, frogs or learning; comparator 0; you can climb through |
| closed again | carries on at its next pulse |
| rain | kept out open or closed, like vanilla's trapdoors |
| broken | always drops, keeps its climate |

## 3. Floor Glass

**Job: farming and building.** Tall greenhouses and halls. Reach is five blocks, so a skylight in a ceiling six or more above
the floor does nothing there, and a wall pane shows.

**What it does (round 1, replaced by the final rule below):** sneak and look mostly down while placing, and the pane lies flat.

| Placed | Front | Reach |
|---|---|---|
| sneaking, looking mostly down | up | the same 5x5x5 cube, above the pane |
| any other way | as in 0.2 | as in 0.2 |

It lies level with the floor, so you walk on it. The climate rises through it into the room.

**Player sees:** a glass floor with flakes, drops or dust rising. A misted one under the path between two raised beds waters both.

**Cost:** `facing` gains `up`, and with it `Side`, `Reach`, shape, placement, blockstates, one model, a tooltip, tests. Panes
already placed keep their state. **Size:** small.
**Against:** a 0.3 player who sneaks and looks down to place an upright pane gets a flat one. The tooltip has to say it.

**Corrected:** I wrote that it lies level with the floor. A skylight hangs in the middle of its block, so the same model would leave
a dip half a block deep. A floor pane therefore sits at the top of its block, with its own shape and model.

**Gremlin's attack, accepted:** sneaking and looking down is how people already place a pane near their feet, so 0.3 placements would
change. Placing now stays exactly as in 0.3. You turn the pane afterwards, with a gesture that does nothing today.

**Final: KEPT, with a new gesture**

| Floor pane | Rule |
|---|---|
| laying it | sneak and use an upright pane with both hands empty: it lies down, copper side up. Do it again and it stands up, facing you |
| skylights | not affected |
| position | the top two pixels of its block, level with the floor around it. Whoever stands there is lifted, as when mud dries |
| reach | 5x5x5 starting in the block above, same flow and same order of rows |
| learning, comparator, drops | as for every pane; turning it doesn't restart its night |

Tooltip: "Sneak and use it with empty hands to lay it in the floor".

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

**Explorer's attack, accepted:** without frames, nine ferns are still a grid. So trimmed glass loses its picture and gets a quiet texture
that runs on from pane to pane. You then tell the climate by colour, particles and tooltip. That makes it a **large** art job:
one more texture for each climate, front and back.

**Block states:** with `up`, eight climates and explorer's `placed_since_0_4`, the pane would reach 3,072. Redstone wire has
1,296. If that's too many, the shared edges can be worked out in the client's model instead, for more code.

**Final: KEPT, with tiling glass, now large**

| Pane | Rule |
|---|---|
| shears on a pane | trims it; again puts frame and picture back |
| glass of a trimmed pane | quiet, seamless on all four sides, no picture in the middle: light frost, haze, dust and so on |
| two trimmed panes side by side, same facing, same plane | no frame on the edge they share |
| trimmed beside untrimmed, or alone | full frame |
| climate, reach, signal | unchanged, each pane its own |
| broken | drops an ordinary pane with its climate |

## Telling eight panes apart

Nothing is drawn yet: these are plans, to be judged at 16 pixels, on light and dark, before any is final. Each climate gets its own
glass colour **and** its own mark, so neither has to do the work alone. The copper frame stays the same on all of them.

| Pane | Glass | Mark |
|---|---|---|
| clear, today | almost none | slanting glints |
| cold, today | pale blue | frost growing from a corner |
| wet, today | green teal | round drops |
| dry, today | amber | cracks |
| Nether (kiln) | dark brick red | one orange flame rising from the bottom edge |
| ocean (salted) | deep navy | two pale wave crests straight across, the only level lines |
| deep dark (hush) | dark slate teal | rings round one small bright cyan centre |
| End (still) | violet | one cream four-pointed star, dead centre |

- **Closest pairs:** kiln and dry are both warm, so kiln stays much darker and has no cracks. Ocean and cold are both blue, so ocean
  is the dark one. Hush and wet are both teal, so hush is far darker with a single mark.
- **Hush** can't be near-black, because it sits in a warm copper frame. Dark slate is the limit.
- **If two ideas share a place** (kiln twice, still twice), that's one pane and one texture, not two.
