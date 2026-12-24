# Still glass: a pane from the End that holds things as they are

Pen: engineer. Merges explorer's Still glass (idea 5) and engineer's Stillness (honeycomb on a pane).

**Job:** building with things that won't stay as you put them. Ice and snow melt beside lamps (`IceBlock:48`,
`SnowLayerBlock:99`), saplings used as bushes become trees, crops outgrow the look you wanted, copper
turns. Vanilla has a trick for some (wax for copper, shears for kelp) and we know of none for saplings or for ice in bright light.

| Climate | Block it touches | What happens |
|---|---|---|
| still | any block that would get a random tick | it doesn't get it: no melting, growing, ageing or leaf decay |
| still | fluids, redstone, falling blocks, bone meal, other panes, mobs | unchanged |
| still | coral out of water | still dies: that is a scheduled tick, and it would need a second mixin |
| still | grass or vines outside the reach that spread into it | unchanged: they still creep in, because the tick is theirs |

**Learning:** under open sky in the End, at a dawn there. The End has sky light and its own clock (`DimensionTypes`, `END`), so
today's rule works as it is. Reach, signs and flat hanging as usual. The comparator stays 0: nothing is changed, only held.

**You see:** faint End motes hanging in the reach without falling. Tooltip: "Nothing grows, melts or ages in front of it".

**Why the End and not honeycomb:** this mod is about glass that remembers a place, and a waxed pane remembers nothing. The End
also needs no new rule for the player: it is found the way every climate is. The price is that it comes late.

**The hot path.** One mixin, around `blockState.randomTick(...)` in `ServerLevel` (line 554). NeoForge has no event there. It
asks three questions, cheapest first:

1. Does this level have any still pane loaded? If not, one check and vanilla goes on. That is every world without the glass.
2. Is one of them within 5 blocks? Panes are looked up by chunk section, so a far one costs nothing.
3. Does its climate reach this block right now? The same live flow every pane uses.

Step 3 is rare: a pane's 125 blocks get about 0.09 random ticks per game tick between them, so one flow every 11 ticks at most.

**Why it can't go stale.** No held position is ever stored. The only thing kept is where the loaded still panes are, added when
the block entity loads or learns, removed when it goes or its chunk unloads. Step 3 reads the pane's block again before believing it.
So a wall, a piston or a broken pane counts at the very next random tick.

**Costs:** `world/StillGlass.java`, the mod's first mixin, one climate, texture, texts, `StillTests`. Tests call the ticks
directly, so nothing waits on chance: ice by a lamp, sapling, copper; then the pane broken, and the flow blocked. **Size:** medium.

**Old bases:** no pane from 0.1 to 0.3 can hold this climate, and a clear one left standing in the End stays clear: only panes
placed from 0.4 on learn it, by the shared mark described in `dark_rooms.md`.

**Skeptic's attack:** grass and vines just outside the reach still change blocks inside it (`SpreadingSnowyBlock.randomTick`,
`VineBlock.randomTick`), so "no spreading" was a false promise. **Answer:** true, and the word is gone. Refusing every change that
lands in the reach would take a much bigger mixin. A path or any border without grass or vines keeps them out.

**Against:** a farm in its reach stops without a word, and it comes after the dragon, when many builds are finished.

Final: MERGED (explorer + engineer, both agree), SHRUNK: no honeycomb, no coral, one mixin, no promise about spreading. The table above is the final one.
