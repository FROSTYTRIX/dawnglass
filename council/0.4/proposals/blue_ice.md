# Blue ice (gremlin holds the pen, with engineer)

Merged from gremlin's Deep Ice and engineer's Ice in the case. Engineer withdrew the case, so its water bucket row went with it.

**Job:** ice roads for boats, item streams, and ice as a building block.
**Today:** one blue ice is 9 packed ice, or 81 ice. All three drop only to silk touch, so pistons can't harvest any of them.
A road of 64 blue ice is 5,184 ice, mined by hand, or a trip to strip an iceberg.

**The price.** Deep Ice made one ice into one blue ice. That was too cheap: it made vanilla's two recipes pointless. The packed to
blue step is gone. Blue ice is still crafted from 9 packed ice, so it costs 9 ice instead of 81, two climates, and time.

| For 64 blue ice | Blocks to mine | Pressing time |
|---|---|---|
| today | 5,184 | none |
| with this | 576 | 24 minutes for one pair of panes, unattended if pistons feed it |

A pane is pressed on a block when that block is right in front of its copper side. Either pane does the step.

**You see:** clear ice go white and solid between two panes. Packed ice doesn't melt beside a lamp, so it is worth having for itself.
**Month three:** a frosted pane freezes a pool, pistons push the ice between the pair, and you collect packed ice. A boat road of
packed ice needs 64 ice for 64 blocks, not 576.
**Finding out:** frosted tooltip: "Pressed on ice with a sunbaked pane: packed ice".
**The old objection:** Dry Cold (0.3) stopped snow in existing bases, and its result was something not happening. This leaves the snow
and ice rows alone and makes a block you can hold.
**Old bases:** changes something only if a cold and a dry pane already press the same ice block.
**Cost:** one row in `ClimateEffects`, one text, tests. Small, once the pressed rule exists.
**Against:** still nine times cheaper than vanilla, and you still need silk touch and your own hands to collect it.

Final: KEPT, at 9 ice for one blue ice

| Cold and dry panes pressed on the same block | Becomes |
|---|---|
| ice | packed ice, one block per step |
| anything else, packed ice included | nothing |
