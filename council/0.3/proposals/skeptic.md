# Skeptic: proposals for 0.3

Both come from `WALKTHROUGH.md`, which was read from the code, not played.

## 1. First Signs

A clear pane shows at once what it would take at dawn. You no longer find out by losing a night.

| Clear pane | Player sees, on the pane |
|---|---|
| sees the sky, snowy place | now and then a snowflake |
| sees the sky, wet place | now and then a drip |
| sees the sky, hot dry place | now and then a grain of dust |
| under a leaf or a roof, or in a mild place | nothing |

It is the dawn rule, asked early: same climate, same sky check. Learning still takes a dawn. The signs are sparse and slide
down both faces; a filled pane pours from its front only.

**Finding out:** carry a clear pane anywhere, set it down and look. Moving it out from under a tree makes the drips start.
The clear tooltip gains "Falling flakes, drips or dust are a good sign".

**Month three:** a clear pane becomes the tool for finding where a new climate starts, on a mountain or in modded land.

**Cost:** `DawnglassBlock.animateTick`, `DawnglassBlockEntity` (its climate check becomes shared by client and server), one
tooltip, tests of the shared check. No art, no saved data, no network. The client already has each biome's climate and the
sky light.

**Against:** it takes some mystery out of the first morning, and game tests can't see particles.

Final: MERGED INTO First Signs (`first_signs.md`, explorer holds the pen). The table there is the final rule;
it adds one row to mine: a dimension without a clock shows nothing.

## 2. Show the Work

Every block a pane changes gives a small puff of that climate, where it changed. The tooltips name the side and the reach.

| Pulse | Player sees |
|---|---|
| changed a block | a few flakes, drips or dust grains at that block |
| changed nothing (finished, blocked, too bright) | no puff |
| watered farmland | no puff: the soil darkens by itself |

| Tooltip | New words |
|---|---|
| every filled pane | "Works up to five blocks out from its copper side" |
| frosted | "torches stop it" instead of "away from bright light" |

**Finding out:** the puffs draw the reach, block by block, from the first pulse. No puffs on the frosted side, and the tooltip
says why.

**Month three:** at a glance you see which pane in a big build is working, without a comparator.

**Cost:** `ClimateEffects` (one call per change), `en_us.json`, `DawnglassItem`. No art, no saved data.

**Against:** a lit room still leaves the pane idle; this explains it, it doesn't fix it. The tooltips get longer. Only a look
in the client can check the puffs.

Final: SHRUNK to the two tooltip changes, in `show_the_work.md`, with the engineer. The table there is the final rule. The
puffs are gone: gremlin showed that they stay silent exactly when the player needs help.

If only one ships, it should be First Signs: it comes first in the game, and it costs a night when it's missing.
