# Engineer: round 2

## Attacks made
- **skeptic, Gnomon:** a merge offer, with one flaw: the sun moves in one east-west plane, so the cache can be found by trenching a line. Reply: skeptic proposed the same merge (messages crossed), and added that a solid pillar's afternoon shadow latches until sunset instead of pulsing. Accepted. In the second exchange skeptic asked that only the ruin's own capstone open the seal, and that the stone visibly darken. Both adopted. Closed.
- **purist, Slow Water:** the barrel travels while unloaded but the farms and hoppers at each end don't run, so it ferries nothing. Reply: conceded and shrunk to hauls: you fill barrels on a trip, push them off and keep exploring, and they reach home by elapsed time. I accepted. Closed.
- **gremlin, Not Now:** chain breaks make stockpiling irrational, which kills the automation. Reply: conceded and shrunk; stored jars are inert, placed full jars are a fuse, an empty jar is the firebreak. I accepted, and pointed out that several jars breaking at once defeat one empty jar; proposed fix: a blast breaks only the nearest full jar, one at a time. Closed.
- **explorer, One Camp Ahead:** five gifts, five outputs, nothing combines; the traveller is spawned by the player's walking. Reply: the traveller carries the last four items and walks by elapsed time; pickaxe plus lantern plus a ridge gives a lit tunnel. Conceded that it doesn't touch automation. I accepted, and pointed out that placed stone can't be told from natural stone; proposed fix: skip chunks with high inhabited time and stop at block entities. Closed.

## Attacks received (all on Long Shadows)
- **purist:** vanilla draws no moving shadow, so the wiring is invisible; hills give false triggers at dusk. **Answer:** shrunk. Chalk cut; the stone's top face shows the shadow edge, from the same rays as the signal. Rays stop 16 blocks out horizontally.
- **gremlin:** one dimension, same minute forever, a daylight detector with masonry. **Answer:** conceded the single axis; defended feedback: walls raised by stones shade the next stones, so a wave crosses the base, and a stone can hold itself on.
- **explorer:** one axis, unloaded far end, no reason to leave home. **Answer:** conceded the axis; committed to 16 blocks, last state kept if the neighbouring chunk is unloaded; the reason to travel depends on the Gnomon merge.

- **explorer, second round:** the sealed stone opens for a dirt block placed beside it. **Answer:** adopted the carved hour and the unminable seal. The final rule, from skeptic, replaces my first fix (a check on the previous sun position): only the ruin's own capstone counts, and only at the carved hour. Build note from skeptic: the hour is a window, not a single tick. Closed.

## Best insult heard
gremlin: "You invented the world's largest alarm clock."

## Final state
### 1. Long Shadows: MERGED with skeptic's Gnomon (signed by both authors)
**Long Shadows** (engineer and skeptic)

**Hook:** Your buildings' real shadows are redstone, and old ruins open only when a shadow arrives on time.

**First 10 minutes:** Place a shade stone east of a pillar. Its face darkens as the shadow slides across; covered, it powers until sunset. Further away fires later. Find a broken pillar, its fallen capstone, and a seal carved with an hour.

**A month later:** Each east-west row is a program. A wall raised by one stone shades the next, so the base rises in waves. Floating beams make pulses. Moonlight runs a night shift. Ruins keep me travelling.

**Smallest version:** Shade stone (16-block reach, sun and moon), one ruin, one unminable cache. It opens only when its own capstone shades it at the carved hour.

**Closest:** [Sundials](https://modrinth.com/mod/sundials) tells and changes time; [Sun Compass](https://modrinth.com/mod/suncompass) finds north. Search listings showed no shadow-driven redstone.

### 2. Downhill: WITHDRAWN
Nobody attacked it. Scent flow needs a spreading simulation plus new behaviour for several animals, too much for a 0.1, and Long Shadows is the stronger pitch.
