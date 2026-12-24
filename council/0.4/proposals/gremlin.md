# Gremlin: 0.4 proposals

Three of these share one rule, **pressed**: a pane is pressed on a block when that block is right in front of its copper side.
A full block there stops the flow, so today a pressed pane does nothing, unless it is mud, a wet sponge or farmland. That keeps
old bases safe: overlapping climates in a room never trigger these rows. Two panes can press the same block from two sides,
and the other four stay free for pistons. Either pane can do the step, so a pair does two steps every 100 ticks, and the
comparator says when. If the slot is empty, the climates flow on into the room as they do today, so build walls round it.

## 1. Weathering (wet + dry)

**Job:** getting sand and gravel for concrete, glass and TNT, and aged copper for building.
**Today:** you dig up deserts and river beds. Nothing in survival makes sand from another block; the only sellers are
wandering traders. Copper ages by random ticks, with a 5.7% roll and then a second one that fails more often next to fresh
copper, so a roof takes many game days.

| Wet and dry panes pressed on | Becomes |
|---|---|
| cobblestone | gravel |
| gravel | sand |
| copper that can still age, if it is a full block | its next stage |
| waxed copper, anything else | nothing |

**You see:** cobblestone crumble to gravel, then sand, with the block's own break particles. A copper block turns green in steps.
**Month three:** a cobblestone generator, two pistons and two panes give about 720 sand an hour with nobody digging. Stop
copper at the exact stage you want, then cut it into stairs and slabs.
**Finding out:** misted tooltip: "Pressed on a block with a sunbaked pane: weathers stone and copper".
**Vanilla:** `WeatheringCopper.getNext` gives the next stage, through NeoForge's data map, so other mods' copper works too.
**Old bases:** changes only where a wet and a dry pane already press the same one of these blocks, where they do nothing today.
**Cost:** `ClimateEffects`, one text, `EffectTests`. The pressed check is shared with 2 and 3. Medium.
**Against:** endless sand takes away a reason to go to the desert. But the player has to go there, and to a swamp, to get it.

## 2. Deep Ice (cold + dry)

**Job:** ice roads for boats, the fastest way to travel far on the ground, and blue ice for building.
**Today:** one blue ice is 9 packed ice, or 81 ice. A road of 64 blocks takes 5,184 ice, mined with silk touch, or a trip to
strip an iceberg.

| Cold and dry panes pressed on | Becomes |
|---|---|
| ice | packed ice |
| packed ice | blue ice |

**You see:** ice go cloudy, then deep blue.
**Month three:** a frosted pane freezes a pool, pistons push the ice along, and the pair turns it blue: one every 5 seconds. A
frosted pane becomes the start of a transport network, and packed ice doesn't melt under lamps as ice does.
**Finding out:** frosted tooltip: "Pressed on ice with a sunbaked pane: packed ice, then blue".
**The old objection:** Dry Cold (0.3) was withdrawn because it stopped snow in existing bases, and because its result was
something *not* happening. This one leaves the snow and ice rows alone and makes a block you can hold.
**Old bases:** changes only if a cold and a dry pane already press the same ice block. An ice farm with one climate is untouched.
**Cost:** `ClimateEffects`, one text, `EffectTests`. Small once 1 exists.
**Against:** one ice for one blue ice is 81 times cheaper than crafting it. Time and two trips are the price instead.

## 3. Weathered Spawners

**Job:** getting something better out of the skeleton or zombie dungeon near the base.
**Today:** a dungeon gives skeletons, zombies or spiders and never changes in survival. Slowness arrows come from strays, poison
from bogged, weakness from parched, each hunted in its own biome. Tridents come only from drowned.

| One pane pressed on a spawner of | cold | wet | dry |
|---|---|---|---|
| skeleton, stray, bogged or parched | stray | bogged | parched |
| zombie, husk or drowned | nothing | drowned | husk |
| anything else, and trial spawners | nothing | nothing | nothing |

**You see:** the little mob spinning in the cage change its clothes. That is the whole explanation.
**Month three:** the old bone farm also gives arrows of slowness, poison or weakness, and you switch by hanging another pane.
**Finding out:** try it, or read "Pressed on a spawner: changes its skeletons" (or zombies) in the tooltip.
**Vanilla:** a spawn egg already changes a spawner through `setEntityId`. Changing the spawner rather than each mob also keeps its
limit on nearby mobs right, because that limit counts the exact kind.
**Old bases:** only a pane already facing straight into a spawner changes it, and such a pane does nothing today. The change
stays when the pane goes, and nothing turns a stray spawner back into plain skeletons: the tooltip must say so.
**Cost:** `ClimateEffects`, texts, `EffectTests`. No new mob and no events. Medium.
**Against:** a drowned spawner is a slow trident farm: about 6% of them carry one. If that is too much, drop the drowned cell. Husks
and parched also don't burn in daylight, so a farm that kills with sunlight stops working if you do this to it.

## 4. Firebreak (wet)

**Job:** protecting a wooden house from fire: a fireplace, a lava lamp, lightning, a ghast at the portal.
**Today:** build in stone, turn fire spread off, or run for a bucket. Fire tells you nothing until the roof is gone.

| Where a wet pane reaches | Result |
|---|---|
| fire that rain could put out | out within 20 ticks |
| a burning player | put out within 20 ticks |
| fire on netherrack or magma, soul fire, campfires, candles, lava | keeps burning |
| fire where the fire spread rule is off, burning mobs and animals | keeps burning |

**You see:** fire hiss out in front of the glass, with vanilla's extinguishing sound. The netherrack fireplace burns on.
**Month three:** one misted skylight over each wooden room. You also run to it when a blaze has set you alight.
**Finding out:** misted tooltip: "Puts out fire, and you". The first fire near one shows it too.
**Vanilla:** `FireBlock` lets rain put out any fire except one on a block that feeds it for ever. A new fire first acts after 30 to
39 ticks, so one that is gone in 20 never spreads or burns a block.
**Old bases:** no lasting fire is touched, only fires that would burn out or burn something down. Mobs are left out so that no
farm that cooks or burns them changes.
**Cost:** a check every 20 ticks for wet panes in `DawnglassBlockEntity` and `ClimateEffects`, a text, tests. Free like watering
farmland: it never sets the comparator. Small to medium.
**Against:** five blocks is one room, so a big house needs several. It is insurance, so many players will never see it work.

## 5. Born under Glass (villagers)

**Job:** finding far places. A cartographer's maps depend on the clothes it was born with, so one village sells only some of them.
**Today:** a baby villager takes the biome's look half the time and a parent's otherwise. For another look you move two villagers
by boat for thousands of blocks, or breed them in that biome.

| Panes reaching the villager that gives birth | Baby's look | Maps its cartographer can sell |
|---|---|---|
| cold only | snow | swamp; plains and taiga villages |
| wet only | swamp | jungle; snowy and taiga villages |
| dry only | desert | jungle; plains and savanna villages |
| two climates, clear, or none | as in vanilla | as in vanilla |

**You see:** a baby in a fur hat, born in your plains village in front of a frosted window.
**Month three:** the maps lead to more glass. Frosted glass gives a snow villager, who can sell the map to a swamp, where the misted
pane is. The fisherman's last trade also asks for a different boat for each look.
**Finding out:** the baby is visibly different. Frosted, misted and sunbaked tooltips: "Villagers born in front of it dress for it".
**Vanilla:** `Villager.getBreedOffspring` picks the look from the biome; the level 2 cartographer trades check it. Breeding villagers
fire no baby event, so this sets the look as the baby joins the level, the way frogs do. Whether a newborn can be told
apart safely from a loaded or spawned one there must be proven first.
**Old bases:** adult villagers and their trades never change. In a breeder that already stands in front of a pane, new babies
get that pane's look instead of a random one. This is the one idea here that touches something old bases do.
**Cost:** one event class like `FrogGlass`, texts, tests like `FrogTests`. Small to medium.
**Against:** a cartographer picks two trades out of the ones it is allowed, so you may need to breed or reroll a few.
