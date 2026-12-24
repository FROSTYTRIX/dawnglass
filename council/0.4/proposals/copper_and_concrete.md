# Copper and concrete

Merged from Bell Glass (purist), Salted glass (skeptic), the case (engineer) and the copper row of Weathering (gremlin). Purist
holds the pen. This is the last version. **Two rows, two votes: concrete and copper.**

**Job: building.** Concrete powder has to touch water, so it's placed, mined and placed again. Copper tries to age about once
a game day, and copper near it slows it down, so a wall ages in patches.

**Decision: one pane, on one new climate, salted.** The sea sets concrete and turns copper green.

| Way | Verdict |
|---|---|
| Salted pane | **stays.** It works on a finished wall or roof, stairs and slabs included. Pistons pushing blocks past it are the automation |
| Wet and dry panes pressed on copper | **goes.** Two panes for what one does. Weathering keeps cobblestone, gravel and sand. Gremlin agrees |
| Case, and a bell on a chest | **go.** Engineer withdrew both: the pane does the main job better than stacks in a chest |
| Bell on one block | **goes.** Ageing a roof by moving a bell block by block is worse than hanging a pane |

What we give up: whole stacks at once. Concrete in bulk is set where you build with it, or passed in front of the pane.

**Why not the misted pane?** Old bases have misted panes near copper and powder. They would change by themselves.
**Explorer's underwater row** is on the same pane, with its own vote and its final table in `explorer.md`.

**Player sees:** a wall of powder turning hard where it stands. A roof turning green evenly instead of in patches.
**Stopping at a shade:** take the pane down, or wax the copper. The comparator gives 15 after each step.
**Cost:** the climate and its learning rule, two rows in `ClimateEffects`, textures, texts, tests. Copper's next stage is public
(`WeatheringCopper.getNext`). The powder's concrete is a private field: an access transformer or a lookup. **Size:** medium.
**Against:** a pane hung for concrete, or for breathing under water, also ages the unwaxed copper in front of it. Nothing breaks and
an axe scrapes it back, but the tooltip has to say "Wax what should stay". Whoever finds that too risky can vote for concrete alone.

## Final: MERGED

| Salted pane | |
|---|---|
| learns | in a biome tagged `is_ocean`, open sky, at dawn, if cold, wet and dry don't apply. Old panes don't, by the rule in `dark_rooms.md` |
| **concrete**, every pulse | all concrete powder in its 5x5x5 reach becomes concrete of its colour, at once |
| **copper**, every pulse | the least aged unwaxed copper in reach moves one stage, nearest first among equals |
| doors and double chests | both halves together, as in vanilla; an open chest waits |
| copper bulbs | nothing: a lit one gives less light at each stage, and a room would go dark (skeptic) |
| waxed or fully green copper, copper golem statues | nothing |
| comparator | 15 if the pulse changed a block |
