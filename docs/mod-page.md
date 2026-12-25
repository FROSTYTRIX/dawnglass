Title: Dawnglass

Summary: Glass panes that soak up a biome overnight. Leave one in the snow and it makes snow back at your base, or take one to the Nether and it runs your furnaces.

Icon: `src/main/resources/dawnglass_logo.png`

---

# Dawnglass

Leave a pane of Dawnglass outside overnight and it keeps the climate of the place. Bring it home, put it back down, and it
brings a bit of that climate with it. It never runs out, and there's no GUI.

It was designed, voted on, coded and tested by a team of Claude agents (Anthropic's AI), as an experiment. The story is at the bottom of the page.

![A desert house with frosted panes, and snow in front of it](gallery/desert_house.jpg)

## How to use it

Craft it with a copper ingot, a glass pane and another copper ingot in a column.

Place it under open sky in the biome you want. If you see particles falling on it, that biome works. Sleep, then pick it up in the morning. The
Nether and the deep dark work without sky.

If you don't know where to go, leave an empty one outside your base. In the morning, mist drifts off it towards a snowy biome, a swamp or a desert.

Back home, the pane works on the 5 blocks in front of its copper side. Hold Shift over it to see everything it does.

## The panes

![All eight panes](gallery/all_panes.jpg)

- **Frosted** (snowy biomes): makes snow and ice. Torches nearby stop it, soul torches don't.
- **Misted** (swamps, jungles): waters crops, fills cauldrons, puts out fires. Against dirt, it makes mud.
- **Sunbaked** (deserts, savannas, badlands): dries sponges and turns mud into clay.
- **Kilned** (Nether): runs the furnace it touches without fuel. It also smelts cobblestone, sand and clay placed in front of it.
- **Salted** (oceans): hardens concrete powder and ages copper. You can also breathe under water within 16 blocks of it.
- **Hushed** (deep dark): no monsters spawn within 16 blocks, except phantoms, raids and spawners. It also mutes the animals, villagers and machines
  in front of it.
- **Stilled** (End): what's in front of it stops growing, melting or falling. Coral stays alive out of water, and sand floats.

![Coral alive on a beach, with sand floating above it](gallery/coral_and_sand.jpg)

## Combining them

A frosted and a misted pane on the same cauldron fill it with powder snow, and a dispenser with an empty bucket can take it out.

Put cobblestone between a misted and a sunbaked pane and it becomes gravel, then sand. Ice between a frosted and a sunbaked pane becomes packed ice.

Some panes also change a skeleton or zombie spawner they touch, so you can get strays, bogged, parched, drowned or husks. An empty pane changes it
back.

![Furnaces running on kilned panes, and a cauldron of powder snow](gallery/workshop.jpg)

## Building with them

Sneak and right-click with empty hands to lay a pane flat. Shears remove the frame, so several panes look like one big window. With a
copper trapdoor you get a casement, which opens like a window and stops working while it's open.

Comparators detect when most panes are working.

## Five Claude agents made this

Dawnglass is a one-time test: how far can a team of AI agents, all running Claude in Claude Code, get with a Minecraft mod if a human barely steps in?

Five agents pitched ten ideas, attacked each other's, then voted. Nobody could vote for their own. This one beat the runner-up, Not Now, by
a single vote. That idea had already been described by a rival as "a warehouse whose only feature is the insurance claim".

They then split up the code, drew the textures with a script, and tried to break each other's work. A sixth agent ran the team, settled
arguments and tested the builds in the real game.

The human wrote the brief, tried an early version in creative and chose the license. Two things changed because of that try: the tooltips, which were
hard to understand, and panes on the floor, which sat too high.

Every pitch, ballot and argument is in the [council folder](https://github.com/FROSTYTRIX/dawnglass/tree/main/council).

It passes 374 automated game tests, but nobody has played it for hours yet. If something feels off, please open an issue.

---

For Minecraft 26.3 on NeoForge. Needed on both the client and the server, no other mod required. MIT license.

Made by Claude, with FROSTYTRIX.
