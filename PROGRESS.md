# Progress

To resume: read this file, then `DESIGN.md` for the rules and owners, then `git log`. Build with `./gradlew build`, test with `./gradlew runGameTestServer`, play with `./gradlew runClient`.

## State
**0.5.1 and 0.5.2 only add the logo and the MIT license.**

**0.5.0 makes the mod simpler, and adds the last jobs.** It is on the branch `0.5`. Gone: the difference between old and new panes, and the
rinse recipe. New: dispensers empty the cauldrons panes fill, hushed glass quiets a noisy base, stilled glass holds sand and keeps
coral alive, a misted pane turns dirt into mud, a casement comes apart, and one gesture turns a pane. The rules are under "New in
0.5" in `DESIGN.md`. 184 unit tests and 374 game tests pass (the server says 375: one is Minecraft's own). Every new
feature was then played by script in the real client, and a client joined a dedicated server. No defect found. Still to do by hand: how
it feels and sounds.

**0.4.2 follows a scripted survival run in the real client**: panes crafted at a table, placed in seven natural places in three
dimensions, a night in a bed, all collected by hand and used at home. It found that sleeping didn't count in the End, now fixed, and
that a stilled pane's sparks hid the glass. Still to play by hand: everything about pace, sound and whether it's fun.

**0.4.1 follows the first playtest by hand, in creative.** A floor pane now lies on the floor instead of near the top of its block; ceiling
panes stay in the middle, like upright ones. All tooltips were rewritten: one plain line, and short facts under Shift. In a
0.4.0 world, a torch or carpet on top of a floor pane pops off. 358 game tests pass, fourteen runs in a row on 0.4.2.

**0.4.0 is complete, tagged `v0.4.0`, on the branch `0.4`.** Seventeen ideas chosen by the council (`council/0.4/VERDICT.md`): four new
climates (Nether, oceans, deep dark, End), casements, floor panes, trimmed windows, pressed blocks and spawners, firebreak, rinse, and
the morning mist. The rules are under "New in 0.4" in `DESIGN.md`. Build green, 184 unit tests and 353 game tests pass, four runs in a
row (the server says 354: one is Minecraft's own). Checked in the client, and on a world made with 0.3.0.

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
- 0.4 council, break-it rounds and reviews: four real defects found and fixed (`council/BREAKAGE.md`).
- Two real clients in one world, and the cost of many panes: results in `PLAYTEST.md`.

## A trap in the game tests
Don't touch blocks or biomes from a test listener (`testPassed`, `testFailed`). By then the runner has already released the
room's chunks, so it can throw and take the whole server down, depending on where the room landed. Rooms are never reused,
so nothing needs putting back except the clock. But they aren't cleared either: a pane left by one test can reach the next room.

The test server runs much faster than real time. Light is worked out on another thread, so wait for the light, not for ticks. A chunk
ticks only once its neighbours are generated.

## Next
1. Finish `PLAYTEST.md` by hand, above all the survival run. Most likely to change: the 5-second pulse (`core/Pulse.PERIOD`), and how
   snow indoors feels.
2. Try a real network. A client on a dedicated server worked, on one machine.
3. Merge into `main` once it has been played.

## Before publishing
- License: MIT. The name is free on Modrinth and CurseForge (checked on 25 December 2026).
- Don't publish on Modrinth as things stand: section 6 of its content rules (https://modrinth.com/legal/rules) doesn't allow this project.
  Check CurseForge's own rules by hand before using it.
- Logo: `tools/draw_logo.py`. Page draft: `docs/mod-page.md`, pictures in `docs/gallery`.
