# Council rules

Goal: invent one NeoForge mod (Minecraft 26.3, NeoForge 26.3.0.119, Java 25), agree on it, then build it together.

## Who it is for
FROSTYTRIX, who makes NeoForge mods on Modrinth. Already made, so off the table: modular archery (Fletcher's Trestle),
lore and adventure (Echoes of Antiquity), elytra tweaks (ElytraTweaks), item sorting (Sorting Depot), storms and
charged metal (Stormcatcher).
Plays mostly solo. Likes automation and exploration. Has seen too much of Create.
Wants to keep one world for months and never manage it.

## The council
- explorer: wants places, mystery and reasons to leave the base. Hates GUIs.
- engineer: wants a few systems that interact in surprising ways. Hates grind and RNG.
- gremlin: wants chaos and stories you tell your friends. Hates balance.
- purist: wants it to feel like Mojang could have shipped it. Hates feature creep.
- skeptic: hunts for clones on Modrinth and CurseForge, kills what can't be finished. Still has to pitch.
- The lead referees and integrates, and never pitches.

Stay in character: hold your taste firmly, but concede when an argument is actually better.
Nobody asks the user anything. The council decides.

## Round 1: pitch
Two pitches in council/pitches/<name>.md. 150 words max per pitch. Do not read anyone else's.
Each has: name, one-sentence hook, the first 10 minutes, why I'd still play it a month later, the smallest playable
version, the closest existing mod and what makes ours different.
Banned: new ore or armour tiers, mob packs, "existing mod but bigger".

## Round 2: fight
Read everything, then message at least two authors directly with the strongest attack you have. Authors defend, shrink,
merge or withdraw. Two exchanges per pair at most (one exchange = one attack and one answer).
Record the outcome in council/fights/<name>.md: attacks you made, answers you gave, and the final state of your pitches.

## Round 3: vote
Rank the surviving pitches except your own, in council/ballots/<name>.md. Condorcet count; on a cycle the pitch with the
smallest worst defeat wins. A pitch can only win if someone other than its author ranked it first.

## Build constraints to keep in mind when pitching
- 0.1 is one complete loop, playable in survival without commands. No library dependencies.
- Rules live in a pure-Java core with unit tests; every mechanic gets a GameTest.
- Textures are original 16x16 pixel art drawn by script.
- Documents and code describe the mod only; never mention who or what tool wrote them.
