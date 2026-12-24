# Gremlin: round 2

## Attacks made
- **engineer, Long Shadows:** the sun's arc is fixed east-west, so plates are one-dimensional daylight detectors, and vanilla draws no block shadows to see. **Reply:** conceded the single axis and the "every tower rewires something" line; cut the chalk, and the stone's top face now shows the shadow edge. Defended with a contraption: shaded stones lift walls that shade the next stone, so the base rises in a wave, and a wall that shades its own stone acts as memory. **My verdict:** the attack is answered. Output changing input is something a daylight detector can't do, and I would tell a friend about the wave. **Open hole, not sent because our two exchanges are used:** shadows lengthen without limit towards sunset, so one pillar eventually shades the whole row by itself, and a knocked-out wall only delays the wave. A maximum shadow distance would fix it.
- **purist, Heartwood:** about 11 notes after a month of an hour a day, wild trunks have no history to play, and nothing to do in week two. **Reply:** conceded two points and shrunk: one ring per day (about 90 notes), no slices from wild trees; added a comparator signal that follows the rings. **My second message:** the first two fixes work; the comparator is a bolt-on, since repeaters do it faster and weather only counts while the tree is loaded. Advised cutting it and backing Slow Water. Purist's final decision: not yet received.
- **skeptic, Gnomon:** a fixed arc makes every cache a lookup table; what remains duplicates Long Shadows. **Reply:** conceded in full. Gnomon is withdrawn as a separate pitch and merges into Long Shadows with engineer, wording pending. The buried cache becomes a visible sealed stone that opens when its line to the sun hits the ruin's restored capstone, and shade stones darken visibly.

## Attacks received
- **engineer, on Not Now:** stored jars that can go off kill the stockpile, and the automation with it; asked what breaks a jar and what stops a chain. **Answer:** conceded and shrunk. Jars are inert in any container; they break only when thrown, or when placed and reached by a blast; the nearest empty placed jar within 4 blocks swallows a blast and stops the chain. **Engineer's verdict:** attack answered, with one hole: a blast reaching several full jars at once would fill the empty jar and then break it. **Accepted fix (engineer's):** a blast breaks only the nearest full jar, and breaks resolve one at a time, a few ticks apart. An empty jar in range always goes first. **Note on the proposed GameTest** (three full, one empty, exactly one full at the end): that count is right only when the jars stand in a line with the empty one in range of the last full jar alone. If the empty jar is in range of the first blast, it swallows it and three jars end up full.
- **skeptic, on Not Now:** blast mining is just TNT, a launch is close to a wind charge, and [Blackwolf's More Creepers](https://modrinth.com/mod/blackwolfs-more-creepers) already jars a creeper; asked for one week-five build that needs a jar. **Answer:** conceded blast mining and cut it. Falls are now the main system: a jar stores the exact height and gives it back, so a shaft becomes a lift, and falling animals charge jars automatically. Blasts stay as defence. Matching jars stack. **Skeptic's verdict:** the cow survives and the TNT insult is withdrawn for the fall jar, with two gaps and one suggestion. **All accepted:** (1) a hopper can't collect a placed block, so a jar pops off as an item when filled and a dispenser sets down the next empty one; (2) a bubble column is already a free lift at home, so the selling point is climbing where there is no column; (3) blasts, and the chain rule with them, are cut from 0.1. **Build warning:** solve the launch against gravity and drag so that 60 really reaches 60, and unit test it.

## Best insult heard
"You have invented a warehouse whose only feature is the insurance claim." (engineer)

Runner-up: "A bottled creeper blast is TNT with a pottery hobby." (skeptic)

## Final state
### Not Now: SHRUNK
**Hook:** A clay jar swallows your fall, and gives back exactly that height when it breaks.

**First 10 minutes:** Craft a jar from clay and string. Jump off a cliff onto it: no damage, and it pops off holding that height. Throw it at your feet and fly back up.

**A month later:** At home, a cow circles a bubble column and a drop. Dispensers set down empty jars, hoppers collect full ones. You carry those jars out to climb cliffs and leave ravines. Throw one at a creeper and it leaves too. Miss your ledge and you have a story. No chance involved, and matching jars stack.

**Smallest version:** One jar: catch, pop off, throw, launch whatever it hits; dispensers place empties and throw full ones.

**Closest:** [Stored Fall Damage](https://skinmc.net/project/stored-fall-damage) keeps a lethal fall in your hearts. Ours is an item you automate and aim. Listing only, not tested.

### Tall Tales: KEPT
**Hook:** Villagers exaggerate what you did, and whatever they end up believing becomes true.

**First 10 minutes:** Kill a zombie near a village. At the bell, a villager mutters: "Big as a house, it was." Next night, a house-sized zombie comes looking for you.

**A month later:** Wandering traders carry tales between villages, and each retelling grows one detail: bigger, more of them, on fire, riding something. A chicken you killed in week one returns as a flaming flock. Beat a tale and its trophy names the original deed. Farmers can breed tales on purpose, by choosing who witnesses what.

**Smallest version:** Kills only, four exaggerations, retelling at bells, one trophy.

**Closest:** [Tavern Talk](https://www.curseforge.com/minecraft/mc-mods/tavern-talk) adds village rumours and gossip about you. Ours mutates real deeds and spawns the lie. I found no mod doing that; search results only, pages not opened.
