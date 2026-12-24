# Kiln glass: the Nether

Merges explorer's Kiln glass (bakes blocks in place) and skeptic's Kilned glass (runs a furnace). Skeptic holds the pen.

**Jobs:** building in stone without smelting stacks of cobblestone first, and furnaces that never ask for fuel. Today both
cost coal, a bamboo or kelp farm, or lava buckets.

**Both jobs, never at once.** What is right in front of the copper side decides, and the player chose that. A furnace is a
full block, so it stops the flow: a pane hung against one can't bake the kitchen round it.

| Right in front of the kiln pane | Each pulse (100 ticks) |
|---|---|
| a furnace, blast furnace or smoker that is out, with something it can cook and room for the result | it burns for 100 ticks |
| the same, but empty, full, or burning its own fuel | nothing. Its fuel is never taken |
| anything else | the nearest raw block in the usual reach is baked |

| Raw block in reach | Becomes |
|---|---|
| cobblestone, cobbled deepslate | stone, deepslate |
| sand, red sand | glass |
| clay | terracotta |
| anything else | nothing |

- **One pane keeps one furnace burning,** because a pulse lasts as long as the heat it gives. A second pane against the same
  furnace finds it burning and does nothing.
- **A list, not every recipe.** Vanilla also smelts coloured terracotta into glazed, stone bricks into cracked ones and stone into
  smooth stone. Baking those would ruin finished walls. The list is a block tag, so packs and mods can add to it; the
  result comes from the furnace recipe.
- **Learning:** anywhere water evaporates (the Nether), no sky needed, at the first Overworld dawn, because the Nether has no
  clock. Only panes placed from 0.4 on, by the rule in `dark_rooms.md`.

**The player sees:** embers falling on a clear pane in the Nether. At home, a cobblestone wall turning smooth block by block, or a
furnace lighting by itself. Comparator 15 while either happens. After the sunbaked pane: mud, clay, terracotta.

**Tooltip:** "Bakes raw blocks. Against a furnace, it burns without fuel"

**Cost:** one climate and its texture, the learning rule, `ClimateEffects`, a block tag, texts, tests, and an access transformer
for the furnace's two private burn timers. The effect must set the furnace's `lit` state itself: vanilla changes it only when
burning starts or ends inside its own tick. It must also top up the heat a tick or two early, or the furnace goes out for a
moment at each pulse. **Size:** medium for baking, and small to medium more for the furnace.

**Against:** it is free heat for ever. Automatic bamboo already gives that, and this takes a Nether trip and one pane per
furnace. It also bakes every listed block in reach, finished or not, and that can't be undone: a cobblestone wall, the one most
players have, turns to stone, and a sand floor to glass.

**Engineer's attack:** a pane needs walls, and baking rewrites them. Stone bricks, sandstone and terracotta are safe, because they
aren't on the list, and a pane hung for a furnace touches nothing else. A finished cobblestone, sand or clay wall in front of
the pane still changes. That is the job, and the tooltip says so. No old base is touched, and one block at a time (the bell's
way) would mean handling every block twice.

**If the council wants only half:** baking stands alone. It has no private fields and nothing in vanilla does it.

Final: KEPT, with both jobs. The two tables above are the final rule.
