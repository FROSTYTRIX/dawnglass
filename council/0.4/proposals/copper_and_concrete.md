# Copper and concrete

Merged from Bell Glass (purist), Salted glass (skeptic), the case (engineer) and the copper row of Weathering (gremlin). Purist
holds the pen. **Two separate votes: A and B.**

**Job: building.** Concrete powder has to touch water, so it's placed, mined and placed again. Copper tries to age about once
a game day, and copper near it slows it down, so a wall ages in patches.

| Way | Verdict |
|---|---|
| Salted pane, concrete | **stays (A).** The wall sets where it stands. Nothing else removes the second handling |
| Salted pane, copper | **goes.** Skeptic withdrew it: every unwaxed roof in reach would turn. A pane hung for concrete must not do that |
| Bell on one block of copper | **stays (B).** It touches only what you put it on |
| Bell on a chest or barrel | **stays (B),** engineer's row. It does whole stacks, and vanilla has the slots, screen and hoppers already |
| Case | **gone.** Engineer dropped it for that row |
| Wet and dry panes pressed on copper or powder | **goes.** Gremlin is right that they need no new block, but they do one block at a time. The bell also does stacks, and one trip is enough. Weathering keeps cobblestone, gravel and sand |
| Bell on one block of powder, dirt, mud or sponge | **goes.** A, a water bottle or a pane does it |
| Kelp in a barrel | **goes.** It's food smelting, which Kiln glass covers |

## A. Salted pane: concrete sets in place

| Salted pane, the ocean's one climate | |
|---|---|
| learns | in a biome tagged `is_ocean`, open sky, at dawn, if cold, wet and dry don't apply. Old panes don't, by the rule in `dark_rooms.md` |
| every pulse | all concrete powder in its 5x5x5 reach becomes concrete of its colour, at once |
| comparator | 15 if the pulse set any |

**Player sees:** a wall of powder turning hard where it stands. Powder still falls, so it needs something under it.
**Why not the misted pane?** Old bases would change by themselves. Explorer's underwater row is on the same pane, with its own vote.
**Cost:** one row, plus the climate, which it shares with explorer. The powder's concrete is a private field, so an access
transformer or a lookup. **Size:** small to medium. **Against:** a new climate mostly for one block family.

**Final A: MERGED, SHRUNK to concrete.** The table above is final.

## B. Bell: copper on the spot, stacks in a barrel

A glass bell with a copper knob, made from a dawnglass and a copper block. It keeps the pane's climate; a clear one learns like a pane.

| Bell | Standing on | Each pulse |
|---|---|---|
| misted | an unwaxed copper block, stairs or slab | one stage older. Doors, statues and other two-part or data blocks: nothing |
| misted | a chest or barrel | one stack takes one step: concrete powder to concrete, dirt (coarse, rooted) to mud, unwaxed copper to its next stage |
| sunbaked | a chest or barrel | one stack takes one step: mud to clay, wet sponge to sponge |
| any | a container whose loot isn't rolled yet | nothing |
| any other climate | anything | nothing |

- **Order:** the first slot it can work on. Among copper, the least aged first, so a chest of copper stays one shade.
- **In a container every shape works,** copper doors and chests included: there they are plain items.
- **A copper chest is a chest:** the bell works on what's inside and never ages the chest.
- **Comparator:** 15 if the pulse changed something. 27 stacks of powder take 2 min 15 s.

**Player sees:** put a barrel of powder under the bell, open it later, and it's concrete. A bell isn't a full block, so a chest opens under it.
**Cost:** a block and item, a block entity, the container row, textures, tests. **Size:** medium to large.
**Against:** it works in batches. A hopper under the barrel also takes unfinished items, so the player empties it when it's done.
A finished roof is aged one block at a time, by moving the bell: the price of never ageing one by accident.

**Final B: MERGED.** The table above is final.
