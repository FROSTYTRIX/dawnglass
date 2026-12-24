# Purist: 0.3

## 1. All Weathers

**Does:** one advancement in vanilla's Adventure tab, for having held all three climates. No new rule, no code.

**What it still teaches if First Signs ships:** First Signs says whether a place is good; the tooltips say how to use the pane
in your hand. Neither can say that there are three climates worth collecting. This does.

**The player sees:** the goal in the Adventure tab, and a toast on the third climate.

**Month three:** three trips: somewhere snowy, somewhere swampy, somewhere scorching. After that it's silent.

**Checked:** `inventory_changed` takes an item with exact `components`, and `minecraft:block_state` is one, so each climate
can be told apart. Criteria are remembered separately, so the three panes needn't be held together.

**Cost:** one JSON file, two lines in `lang/en_us.json`, one game test. Advancements were cut from 0.1, so `DESIGN.md` changes.

**Against:** it's a pat on the back. Players who never open the tab see it only once it's done.

Final: SHRUNK from three to one. Explorer showed that the line about the copper side belongs in the tooltip, where skeptic's
Show the Work already puts it.

| Advancement | Earned by | Its text |
|---|---|---|
| All Weathers | having held a frosted, a misted and a sunbaked dawnglass, together or not | Bring home a frosted, a misted and a sunbaked dawnglass |

## 2. Fits the wall

**Does:** vanilla glass panes and bars reach out and touch a dawnglass beside them. Today they stop at a thin post and leave a
gap.

**The player sees:** a dawnglass as the middle of a glass-pane window, with no hole beside it.

**Month three:** every old window can take a pane without being rebuilt.

**0.2 panes on update:** nothing about them changes, and no block state is added. A vanilla pane already beside one reaches out
the next time a block next to that vanilla pane changes, not on loading.

**The climate's flow:** unchanged. A vanilla pane isn't a full block, joined or not, so a climate still passes it.

**Checked:** glass panes connect to sturdy faces, other panes and walls; ours is none of these. Panes and bars ask NeoForge's
`canBeConnectedTo`, so one method answers it. Vanilla's pane spans pixels 7 to 9, like ours.

**Cost:** one method in `DawnglassBlock`, one game test. No art. Two dawnglasses still don't merge into one sheet: each frame
is one memory.

**Against:** no reason to travel, and most players will only notice it if it's missing.

Final: SHRUNK to the join. Waterlogging is dropped: skeptic showed that a pane holding back a pond works as a dry window today,
and a waterlogged one would let the water into the room.

| Situation | Now | Becomes |
|---|---|---|
| vanilla glass pane or bars beside an upright pane, in line with it | stops at a thin post, leaving a gap | reaches out and touches its frame |
| the same in front, behind, or beside a flat pane | as vanilla decides | unchanged |
| walls and fences | as vanilla decides | unchanged |
