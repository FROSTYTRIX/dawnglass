# Gremlin: 0.4 proposals

Three of these share one rule, **pressed**: a pane is pressed on a block when that block is right in front of its copper side.
A full block there stops the flow, so today a pressed pane does nothing, unless it is mud, a wet sponge or farmland. That keeps
old bases safe: overlapping climates in a room never trigger these rows. Two panes can press the same block from two sides,
and the other four stay free for pistons. Either pane can do the step, so a pair does two steps every 100 ticks, and the
comparator says when. If the slot is empty, the climates flow on into the room as they do today, so build walls round it.

## 1. Weathering (wet + dry)

**Job:** getting sand and gravel for concrete, glass and TNT.
**Today:** you dig up deserts and river beds. Nothing in survival makes sand from another block; the only sellers are
wandering traders.

**Round 2:** the copper row moved to `copper_and_concrete.md`. This idea is only stone now.
**You see:** cobblestone crumble to gravel, then sand, with the block's own break particles.
**Month three:** a cobblestone generator, pistons and two panes give about 720 sand an hour with nobody digging. The
pistons push the sand off a ledge onto a torch, where it breaks into items over a hopper.
**Finding out:** misted tooltip: "Pressed on cobblestone with a sunbaked pane: gravel, then sand".
**Old bases:** changes only where a wet and a dry pane already press the same one of these blocks, where they do nothing today.
**Cost:** `ClimateEffects`, one text, `EffectTests`. The pressed check is shared with 2 and 3. Medium.
**Against:** endless sand takes away a reason to go to the desert. But the player has to go there, and to a swamp, to get it.

**Skeptic's attack:** the trip already hands you sand, and with a very good shovel 720 sand is about a minute of digging.
**Answer:** true for one hour's sand, so this doesn't win on speed. It wins because it never runs out and you aren't there: ten hours of
play leave 7,200 sand in chests, without the flights, the full shulker boxes and the hole in the desert. Coral was a one-time
wish; sand and gravel go into every block of concrete, for as long as you build. Gravel isn't what those trips give, either.

Final: SHRUNK

| Wet and dry panes pressed on the same block | Becomes |
|---|---|
| cobblestone | gravel |
| gravel | sand |
| anything else | nothing |

## 2. Deep Ice (cold + dry)

Now in `blue_ice.md`, merged with engineer's Ice in the case, at a new price: 9 ice for one blue ice, not one for one.

Final: MERGED into `blue_ice.md`

## 3. Weathered Spawners

**Job:** getting something better out of the skeleton or zombie dungeon near the base.
**Today:** powder snow turns a dungeon's skeletons into strays and water turns its zombies into drowned, one mob at a time, inside the
farm. Bogged and parched can't be made: they are hunted in their biomes. Tridents come only from drowned that spawned as such.

| One pane pressed on a spawner of | cold | wet | dry | clear |
|---|---|---|---|---|
| skeleton, stray, bogged or parched | stray | bogged | parched | skeleton |
| zombie, husk or drowned | nothing | drowned | husk | zombie |
| anything else, and trial spawners | nothing | nothing | nothing | nothing |

**You see:** the little mob spinning in the cage change its clothes. That is the whole explanation.
**Month three:** the old bone farm also gives arrows of slowness, poison or weakness, and you switch by hanging another pane.
**Finding out:** try it, or read "Pressed on a spawner: changes its skeletons" (or zombies) in the tooltip.
**Vanilla:** a spawn egg already changes a spawner through `setEntityId`. Changing the spawner rather than each mob also keeps its
limit on nearby mobs right, because that limit counts the exact kind.
**Old bases:** only panes hung from 0.4 on do this (`placed_since_0_4`, in `dark_rooms.md`), so an old pane facing a spawner changes nothing. The
change stays when the pane goes, and a clear pane undoes it.
**Cost:** `ClimateEffects`, texts, `EffectTests`. No new mob and no events. Medium.
**Against:** a drowned spawner is a slow trident farm: about 6% of them carry one. If that is too much, drop the drowned cell. Husks
and parched also don't burn in daylight, so a farm that kills with sunlight stops working if you do this to it.

**Defence:** the trident is the one strong result. A spawner run flat out makes at most about 580 mobs an hour; 6% carry a trident and
8.5% of those drop it, so about three worn ones an hour with a player there killing. The cell can go without hurting the rest.

**Explorer's attack, accepted:** it was permanent, on a block a survival player can't replace. Now a clear pane pressed on the spawner
gives the plain mob back, so every try is free. The clear pane's comparator stays at 0, as today.

Final: KEPT, now with a way back

| One pane, hung from 0.4 on, pressed on a spawner of | cold | wet | dry | clear |
|---|---|---|---|---|
| skeleton, stray, bogged or parched | stray | bogged | parched | skeleton |
| zombie, husk or drowned | nothing | drowned | husk | zombie |
| anything else, and trial spawners | nothing | nothing | nothing | nothing |

## 4. Firebreak (wet)

**Job:** protecting a wooden house from fire: a fireplace, a lava lamp, lightning, a ghast at the portal.
**Today:** build in stone, turn fire spread off, or run for a bucket. Fire tells you nothing until the roof is gone.

| Where a wet pane reaches | Result |
|---|---|
| fire that rain could put out, also on the far side of a block it reaches | out within 20 ticks |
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

**Purist's attack, accepted:** lightning and ghasts light the outside, and a pane stops at the wall. So it now also puts out fire touching
any block it reaches. That covers the outside of a wall or roof one block thick, not two.

Final: KEPT, with purist's fix

| Where a wet pane reaches, every 20 ticks | Result |
|---|---|
| fire in its reach, or touching a block it reaches, that rain could put out, where fire spread is on | out |
| a burning player | put out |
| any other fire, flame or lava, and burning mobs or animals | unchanged |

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
fire no baby event, so this sets the look as the baby joins the level, the way frogs do.
**Old bases:** only panes hung from 0.4 on do this, using the mark in explorer's `dark_rooms.md` (`placed_since_0_4`). A breeder already in front of
a pane stays as it is until the player hangs that pane again. An old clear pane that learns a climate in 0.4 still counts as old.
**Cost:** one event class like `FrogGlass`, texts, tests like `FrogTests`. Small to medium.
**Against:** a cartographer picks two trades out of the ones it is allowed, so you may need to breed or reroll a few.

**Telling a newborn from the rest.** `VillagerMakeLove.breed` sets the parent's age to 6000 and the baby's to -24000, puts the baby at the
parent's exact position, then adds it. NeoForge's `EntityJoinLevelEvent` fires during that call, before anything ticks. A villager is
newborn when, on the server, all three hold:

1. `loadedFromDisk()` is false. `PersistentEntitySectionManager` passes true for entities loaded with a chunk.
2. Its age is exactly -24000. A baby that has aged at all fails this.
3. An adult villager of age 6000 stands at exactly the same position.

| Also joins the level | Stopped by |
|---|---|
| a villager loaded with its chunk | 1 |
| a baby through a portal, even one kept young with a golden dandelion | 3 |
| a cured zombie baby, a spawn egg, `/summon` | 3 |

What could still slip through is a baby placed by a command or egg on a parent's exact position in the very tick it bred.
This is read from the sources, not tested. The tests must cover a birth, a reload, a cure and a spawn egg.

Final: SHRUNK to panes hung from 0.4 on

| Panes hung from 0.4 on that reach the parent | Baby's look |
|---|---|
| cold only | snow |
| wet only | swamp |
| dry only | desert |
| two climates, clear, or none | as in vanilla |
