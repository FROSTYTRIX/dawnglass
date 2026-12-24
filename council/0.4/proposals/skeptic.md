# Skeptic: proposals for 0.4

Vanilla claims were read in the 26.3 sources. Nothing here has been tried in game.

## The chores, and which ones a pane can honestly remove

| Chore, month after month | Can a pane remove it? |
|---|---|
| Finding fuel for furnaces | Yes: idea 1 |
| Torches everywhere, so nothing spawns in or around the base | Yes: idea 2 |
| Setting concrete powder beside water, then mining it; waiting for copper to turn green | Yes: idea 3 |
| Going back for more panes of a climate you already found | Yes: idea 4 |
| A frosted pane that does nothing in a lit room | Yes, already today, and nobody says so: idea 5 |
| Replanting, sorting, repairing, travelling | No. Vanilla or the rules cover them, or no climate explains it |
| Our pulse, one block every 5 seconds | Not worth a rule. Panes hung close together share most of their reach, and each adds its own pulse. Say it in the tooltip of idea 5 |

Ideas 1 to 3 are new climates, so no base built with 0.1 to 0.3 holds such a pane. The exception is a clear pane already
standing in one of the new places: it learns at its next dawn, as clear panes do.

## 1. Kilned glass: furnaces without fuel

**Job:** smelting. Today every furnace needs coal, a bamboo or kelp farm, or lava buckets, and hoppers to deliver them.

| Rule | |
|---|---|
| Learns | where water evaporates (the Nether), with lava anywhere in its reach. No sky needed |
| When | at the Overworld's next dawn, because the Nether has no clock |
| Each pulse | the nearest furnace, blast furnace or smoker that is out and has something it can cook burns for 100 ticks |
| Leaves alone | a furnace burning its own fuel, an empty one, one with a full output slot |

A pulse is 100 ticks, so **one pane keeps one furnace burning**. Four furnaces need four panes. It takes no fuel from the slot.

**Player sees:** the furnace lights by itself and small flames drift from the pane. In the Nether, embers fall on a clear pane
that looks over lava. Comparator 15 while it feeds a furnace.

**Cost:** `Climate`, `GlassClimate`, `climateAtDawn`, the pane's clock, `ClimateEffects`, an access transformer (the furnace's
two burn timers are private), texture, texts, game tests. The effect must also set the furnace's `lit` state: vanilla only
updates it when burning starts or ends inside its own tick. **Medium to large.**

**Against:** free heat for ever is strong. But automatic bamboo already gives that; this costs a Nether trip and one pane per
furnace. It also breaks "it sees the sky", so the Nether becomes a special case in the rule.

Final: MERGED INTO Kiln glass (`nether.md`), which I hold. Changes: the furnace must be right in front of the pane, lava is no
longer needed to learn, and raw blocks bake in place. The final rule tables are there.

## 2. Still glass: dark rooms where nothing spawns

**Job:** lighting. In the Overworld one spot at block light 0 is enough for monsters, so builders cover halls, roofs and gardens
in torches or hide lamps under carpets.

| Rule | |
|---|---|
| Learns | in an End biome (`#is_end`), under open sky, at the End's own dawn |
| Does | no monster spawns naturally within 16 blocks of it in any direction, through walls |
| Leaves alone | spawners, raids, spawn eggs, breeding, animals, and monsters that walk in |

**Player sees:** a room that can stay dark. The tooltip says "Nothing hostile appears within 16 blocks". A few End particles
drift from it. Comparator 0: it never changes a block.

**Cost:** as above for the climate, plus one listener on NeoForge's `MobSpawnEvent.PositionCheck`, for natural spawns only, and
a list of loaded still panes per level. **Medium.**

**Against:** three things. It ignores the 5x5x5 reach every other pane has; at that size a torch would beat it. Hung too close, it
stops the player's own monster farm, so the tooltip must give the distance. And other mods already sell this as a torch; ours
adds only the trip.

Final: MERGED INTO `dark_rooms.md` (explorer holds the pen). The deep dark is the better place: its spawn list is empty in
vanilla. The final rule table is there.

## 3. Salted glass: concrete that sets, copper that ages

**Job:** building. Concrete powder must touch water, so you pile it by a pool, mine it, and place it a second time. Copper
ages by chance: a lone block takes about three loaded days to go green, and a big wall far longer, because neighbours of the
same age slow each other.

| Rule | |
|---|---|
| Learns | in an ocean biome (`#is_ocean`) under open sky, if cold, wet and dry don't apply. Frozen oceans stay cold where it snows |
| Every pulse | all concrete powder in reach becomes concrete, at once, as water does it |
| One per pulse | the least aged unwaxed copper block in reach moves one stage on; nearest first among equals |
| Leaves alone | waxed copper. Wax it when you like the colour; an axe scrapes it back, as in vanilla |

**Player sees:** place powder where the wall goes, and it sets there. Copper turns evenly instead of in patches.

**Cost:** the climate, `ClimateEffects`, texture, texts, tests. Copper's next stage is a public call. Doors must be aged from the
lower half and double chests as a pair, as vanilla does. **Medium.**

**Against:** two unrelated effects on one pane, both only for builders. Powder still falls, so it needs something under it.
A player who forgets the wax finds the copper roof greener than planned.

Final: MERGED INTO `copper_and_concrete.md` (purist holds the pen). The ocean gives one climate, salted,
and Tide's effect becomes another row of it, voted on separately. The final rule table is there.

## 4. Copy and rinse (now Rinse)

**Job:** the second trip. You need three more misted panes, and the swamp is 3,000 blocks away.

| Craft | Gives |
|---|---|
| one filled pane and 1 to 8 clear panes | that many more panes of its climate, and the first one back |
| one filled pane alone | one clear pane |

Copying is how vanilla copies maps, with the same recipe type (`crafting_transmute`), which keeps the item's data. Both
recipes tell filled from clear with NeoForge's component ingredients.

**Player sees:** both in the recipe book, unlocked by the first filled pane.

**Cost:** recipe files, unlocks, item tests. Probably no code. **Small.**

**Against:** copying weakens the one thing the mod is about, the trip. My answer: the first trip per climate stays, and a stack of
clear panes can already learn together in one night. Copying only forgives the player who took too few. Rinsing saves two copper
and one glass pane, no more; it ships because it is nearly free, and the council can take it out without hurting the rest.

**Gremlin's attack, and I agree:** copies can be copied, 9, then 81, then 729. After one pane per climate no place matters again,
and each new climate of 0.4 would be worth one pane. The player who took too few is missing a sentence, not a recipe: clear
panes hung together all learn at the same dawn. **Copying is gone.** Rinsing stays, and the sentence replaces the rest.

| Craft | Gives |
|---|---|
| 1 filled pane, alone in the grid | 1 clear pane |
| a clear pane, or several panes | nothing |

| Text | Final words |
|---|---|
| clear | adds "Hang several: they all learn in one night" |

Final: SHRUNK to Rinse and one sentence. The tables just above are the final rule.

## 5. Soul light: the lit-room fix that already works

**Job:** an ice or snow room you can see in. A frosted pane needs block light under 10. A torch gives 14 and stops it for
several blocks around. Soul torches, soul lanterns and soul campfires give 10, so every block beside them has 9 at most.
**One soul lantern never stops a frosted pane, and monsters can't spawn where its light falls.** Nothing in the game says so.

| Text | Now | Proposed |
|---|---|---|
| frosted | "Freezes and snows. Torches stop it" | "Freezes and snows. Torches stop it, soul light doesn't" |
| every filled pane | reach line | adds "Several side by side work faster" |

**Cost:** two lines of text, and two tests: frosted pane beside a soul lantern, two panes side by side. **Tiny.** No rule changes.

**Why not change the light rule instead:** ice melts above block light 10 and snow above 11, so a pane working in torchlight
would fight the melting for ever.

**Against:** it is a sentence, not a feature. Longer tooltips get read less.

| Text | Final words |
|---|---|
| frosted | "Freezes and snows. Torches stop it, soul light doesn't" |
| every filled pane | adds "Several side by side work faster" |

Final: KEPT. The table above is the final rule.

## My order in round 1

4 and 5 first, because they are nearly free. Then 1, the biggest chore, then 3, then 2.

## The whole pile, in the first hour

New climates don't hurt it: they are far away. What does is Morning Wind, because "nothing falls" stops meaning "wrong place",
and new effects on the first three panes: four of gremlin's five ideas each add a line to the misted tooltip.
