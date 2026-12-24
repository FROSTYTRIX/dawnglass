# Walkthrough of PLAYTEST.md as a new player

**Read from the code, the tooltips and the 26.3 sources. Nobody played this.** Light and timing results are worked out, not
measured. "The player" knows only what the game shows: names, tooltips, particles, the recipe book.

## What would confuse or annoy them, worst first

### 1. A pane that learns nothing says nothing
The first pane goes up at home. In plains, forest or taiga it stays clear in the morning: no sound, no particle, no message.
It looks exactly like a pane that hasn't finished.

- The same silence follows a pane hung **under a tree**. Learning needs sky light 15 (`canSeeSky`), and one leaf block
  already takes some. Swamps and jungles, two of the places the mod sends you to, are full of leaves.
- Each mistake costs a night, or most of a 20-minute day, and nothing says which mistake it was. The likely conclusion is
  "the mod is broken".

### 2. A frosted pane in a normal base looks dead
Freezing and snowing need block light under 10. A torch gives 14, so everything within 4 blocks of one is too bright. In a
lit room the frosted pane often does nothing, **while its snowflakes keep drifting as if it worked**. The particles depend
only on the climate, never on whether the pane can work.

The tooltip does say "away from bright light", but nothing points back to it when it goes wrong.

### 3. Nothing says which side works, or how far
The climate leaves through the copper side, and that side faces the player who hangs the pane. No tooltip says so. Hang it
from outside and it snows in the garden. The five-block limit isn't written anywhere in the game either: a skylight six blocks
above a pool simply never freezes it. Particles start at the pane and stop there, so they don't show where it acts.

### 4. A comparator lamp can switch its own pane off
Step 13, with a frosted pane: the lamp gives light 15, and glass and comparator let it through. With the lamp right behind
the comparator, the blocks nearest the pane get 12, 11 and 10. That is too bright to freeze. The pane then works further
away or goes idle, the lamp goes out, and it starts again. The player sees a blinking lamp and ice in odd places.

### 5. Small things
- A change every 5 seconds, often without a sound, is easy to miss. Mud and sponges are the exception for the sunbaked pane;
  the sponge makes a sound.
- Farmland that is already wet shows no change, so a misted pane by a watered field looks idle.
- The frosted pane whitens the whole floor in reach, up to 25 tiles in about two minutes. Expected from the tooltip, but
  only a torch or a wall limits it.
- The tooltip says "swampy". Jungles and mushroom fields work too, and nothing hints at it.

## Mistakes in PLAYTEST.md itself

| Step | It says | What the code and vanilla say |
|---|---|---|
| 4 | At 6:30, sleep | In clear weather you can't sleep until about 10:30 after a new world starts. Everything after step 4 moves back about 4 minutes |
| 6 | Build a wall and see a layer of snow every 5 seconds | The spawn is snowy plains. Snow can't settle on a thin snow layer, so on ground that is already white the pane has nothing to do. Clear the floor first, or build elsewhere |
| 7 | The water freezes | In snowy plains, water under open sky also freezes by itself, so this proves nothing there. Do it under a roof, or in the swamp |
| 11 | Put the pane in a roof gap | Works, but the floor pool must be at most five blocks below the pane |
| 13 | A lamp behind the comparator | Use redstone dust and put the lamp a few blocks away (see 4) |
| 14 | A tadpole grows up there | 20 minutes without slimeballs. A torch by the pond is needed, as it says |

Steps 1, 2, 3, 5, 8, 9, 10 and 12 match the code.
