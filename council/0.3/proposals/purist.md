# Purist: 0.3

## 1. Vanilla's own guidebook

**Does:** three advancements in vanilla's Adventure tab. They name the next step when the player is ready for it. No new
rule, no code: data files and text.

| Advancement | Earned by | Its text tells the player |
|---|---|---|
| Leave It Out Overnight | having a clear dawnglass | stand it under open sky and wait for morning, somewhere snowy, swampy or scorching |
| A Piece of Elsewhere | having any filled one | set it in a wall or a roof: the copper side is the side that works |
| All Weathers | having held frosted, misted and sunbaked | hang frosted and misted over one cauldron |

**The player sees:** a toast on crafting, then the next goal in the tab. A pane left in a plains biome does nothing and says
nothing; today only the item's tooltip explains it, and you can't read that on a placed pane.

**Month three:** All Weathers is a travel goal. After that it's silent, as it should be.

**Checked:** `inventory_changed` takes an item with exact `components`, and `minecraft:block_state` is one, so each climate
can be told apart. Several criteria are remembered separately, so the three panes needn't be held together.

**Cost:** three JSON files, `lang/en_us.json`, one game test class. Explicitly cut from 0.1, so `DESIGN.md` changes too.

**Against:** the tooltips already say most of it, and a player who never opens the tab only gets the toast.

## 2. Fits the wall

**Does:** a pane behaves like the glass around it.

| Situation | Now | Becomes |
|---|---|---|
| vanilla glass pane or bars beside an upright pane, in line with it | stops at a thin post, leaving a gap | reaches out and touches its frame |
| the same, in front, behind, or beside a flat pane | as vanilla decides | unchanged |
| placed in water | pushes the water out and leaves a dry gap | waterlogged, like vanilla's pane |
| waterlogged, under open sky | | learns only at full sky light, the same check as now |

**The player sees:** a dawnglass as the middle of a glass-pane window, and one set in the side of a frog pond or aquarium
with water on both sides.

**Month three:** every old window can take a pane without being rebuilt, and frogs, water and glass share one tank.

**Checked:** glass panes connect to sturdy faces, other panes and walls; ours is none of these. NeoForge's
`canBeConnectedTo` is asked by panes and bars, so one method answers it. Vanilla's pane spans pixels 7 to 9, exactly like
ours. `SimpleWaterloggedBlock` does the water. Panes already placed get `waterlogged=false` and don't change.

**Cost:** `DawnglassBlock`, two game tests. No art, no new blockstate variants.

**Not included:** two dawnglasses merging into one big sheet. Each frame is one memory.

**Against:** it gives no reason to travel, and most players will only notice it if it's missing.
