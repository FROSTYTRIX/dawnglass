# Progress

To resume: read this file, then `DESIGN.md` for the rules and owners, then `git log`. Build with `./gradlew build`, test with `./gradlew runGameTestServer`, play with `./gradlew runClient`.

## State
**0.2 is being built on the branch `0.2`:** skylights, a comparator signal, frogs. Rules are in `DESIGN.md`.

**0.1.1 is complete and playable.** Build green, 103 unit tests and 60 game tests pass (the server says 61: one is
Minecraft's own). Nothing has been pushed or published.

## Done
- Council: pitches, fights, vote (`council/VERDICT.md`). Winner: Weatherglass, renamed
  Dawnglass in 0.1.1 because another popular mod already uses the id `weatherglass`.
- Design attacked and corrected before code.
- Core rules, the pane, the climate effects and mixture, textures, models, recipe, loot, names and tooltips.
- Break-it round (`council/BREAKAGE.md`): one real defect, panes lost to explosions, fixed and retested.
- Client run: log clean, textures checked in game, a waiting pane survives a real quit and reopen.
- `PLAYTEST.md`, on a seed checked in game.

## Next
1. Play `PLAYTEST.md` by hand. Nobody has yet. Most likely to change: the 5-second pulse (`core/Pulse.PERIOD`), and how
   snow indoors feels.
2. Try a dedicated server with two real players.
3. Then pick from 0.2 in `ROADMAP.md`.

## Before publishing
- `mod_license` is still All Rights Reserved: choose one.
- No logo, and no Modrinth page text.
