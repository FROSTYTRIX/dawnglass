# Progress

To resume: read this file, then `DESIGN.md` for the rules and owners, then `git log`. Build with `./gradlew build`, test with `./gradlew runGameTestServer`, play with `./gradlew runClient`.

## State
**0.4 is in the works, on the branch `0.4`. It isn't finished: the code may not compile yet.** The council chose 17 ideas
(`council/0.4/VERDICT.md`). Rules, owners, contracts and the three waves are under "New in 0.4" in `DESIGN.md`.

| Step | State |
|---|---|
| Council, design, texts, access transformer, mixin config | done |
| Wave 1: four new climates, the mark, pressed, firebreak, spawners, fits the wall, rinse, tooltips | done: 135 unit tests, 249 game tests |
| Wave 2: floor glass, casement, open frames, morning wind | being written |
| Wave 3: break-it round, code review, client pictures, cost of the mixin and of hushed glass, `PLAYTEST.md` | not started |

To continue wave 2: `git status` shows which files exist. Write the missing ones from the design, then build, then the game tests.

**0.3.0 is complete, tagged `v0.3.0`, on the branch `0.3`.** A clear pane shows whether its place will work, and the tooltips say which side
works, how far, and what stops it. No rule changed since 0.2. Build green, 113 unit tests and 124 game tests pass (the
server says 125: one is Minecraft's own).

**0.2.0 is tagged `v0.2.0`.** It adds skylights, a comparator signal, and frogs that take a pane's climate.
Build green, 113 unit tests and 110 game tests pass (the server says 111: one is Minecraft's own), three runs in a row.

**0.1.1 is on `main`, tagged `v0.1.1`**: the first version under its final name. Nothing has been pushed or published.

## Done
- Council: pitches, fights, vote (`council/VERDICT.md`). Winner: Weatherglass, renamed
  Dawnglass in 0.1.1 because another popular mod already uses the id `weatherglass`.
- Design attacked and corrected before code.
- Core rules, the pane, the climate effects and mixture, textures, models, recipe, loot, names and tooltips.
- Break-it round (`council/BREAKAGE.md`): one real defect, panes lost to explosions, fixed and retested.
- Client run: log clean, textures checked in game, a waiting pane survives a real quit and reopen.
- `PLAYTEST.md`, on a seed checked in game.
- 0.2 council (`council/0.2/VERDICT.md`): ten proposals, three built. Four holes in the design were found by reading and
  fixed before the first test run. Flat panes and their particles were checked in the client.
- 0.3 council (`council/0.3/VERDICT.md`), built from a walkthrough of the first hour (`council/0.3/WALKTHROUGH.md`).
- Two real clients in one world, and the cost of many panes: results in `PLAYTEST.md`.

## A trap in the game tests
Don't touch blocks or biomes from a test listener (`testPassed`, `testFailed`). By then the runner has already released the
room's chunks, so it can throw and take the whole server down, depending on where the room landed. Rooms are never reused,
so nothing needs putting back except the clock.

## Next
1. Play `PLAYTEST.md` by hand. Nobody has yet. Most likely to change: the 5-second pulse (`core/Pulse.PERIOD`), and how
   snow indoors feels.
2. Try a dedicated server and a real network. Two clients on one machine already worked.
3. Merge into `main` once it has been played.

## Before publishing
- Search CurseForge by hand for "Dawnglass". Nothing was found on Modrinth or by web search, but CurseForge refuses
  automated checks.
- `mod_license` is still All Rights Reserved: choose one.
- No logo, and no Modrinth page text.
