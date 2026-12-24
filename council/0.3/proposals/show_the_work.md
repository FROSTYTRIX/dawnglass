# Show the Work

Authors: skeptic (pen), engineer. Both agree to this text.

The tooltips of filled panes say which side works, how far, and what stops the cold. That is all of it: two lines of text.

| Tooltip | Now | Becomes |
|---|---|---|
| every filled pane | says nothing about side or reach | new line: "Works up to five blocks out from its copper side" |
| frosted | "Freezes and snows, away from bright light" | "Freezes and snows. Torches stop it" |

The rest of each tooltip stays.

**What it fixes:** the player hangs the pane the right way round, within five blocks, away from torches, because they read it
before they hang it. Points 2 and 3 of `WALKTHROUGH.md`.

**What round 2 cut**

- **The tap** (engineer): a frosted pane beside a torch would have filled the bright blocks with snowflakes, right where nothing
  can freeze. Engineer gave it up for that reason.
- **The puffs** (skeptic): gremlin showed that they mark a block that has just visibly changed, and say nothing when the pane is
  blocked, finished or too bright. The player who needs help would have seen nothing.

**Month three:** nothing new. It matters in the first hour.

**Cost:** `en_us.json`, `DawnglassItem` if the new line gets its own key. No art, no state, no particles.

**Tests:** `ItemTests` can check the lines; reading them in the client is the real test.

**Against:** a placed pane has no tooltip, and a frosted pane in a lit room still drifts snowflakes while it does nothing. This
warns about that; it doesn't fix it.

Final: SHRUNK to the tooltips. The table above is the final rule.
