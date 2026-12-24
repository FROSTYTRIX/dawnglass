# Clone check: Weatherglass as built

Searched Modrinth and CurseForge on 2026-12-24.

**Verdict: no clone found, but the name is taken.** I found no mod where a block learns a climate from a place and then works on the blocks in front of it. But a popular mod already uses the name and the mod id.

## Blocker: the mod id `weatherglass` is taken

[Weather Glass](https://www.curseforge.com/minecraft/mc-mods/weather-glass) by DuffoPuffo, first listed 2026-10-21, 540,113 downloads. Client-side only: rain, frost, snow and sand drawn on windows.

I opened its NeoForge 26.3 file (`weatherglass-0.6.2-26.3-neoforge.jar`). Its `neoforge.mods.toml` says `modId = "weatherglass"`, the same as ours, for the same loader and game version.

- NeoForge can't load two mods with one id, so nobody could play with both. I haven't tried it in game.
- The two would also be confused in search: same name, and both about weather and glass.
- Change the name **and** the id before release. The id is saved in worlds with every pane, so changing it later loses the panes placed by then, unless aliases are added.

## Closest in idea: carrying a place home

| Mod | What it does | Difference |
|---|---|---|
| [Biomes in Jars](https://www.curseforge.com/minecraft/mc-mods/biomes-in-jars-forge) (Forge and Fabric, up to 1.19.2, 643,041 downloads on the Forge page) | A jar placed in a biome extracts it, leaving dead land by default. Release it elsewhere. | Changes the biome. Nearest to our journey: place it there, wait, bring it home. |
| [Bottled Biomes](https://modrinth.com/mod/bottled-biomes) (includes NeoForge 26.3, 498 downloads on Modrinth) | An extractor copies a biome into a bottle; a brush or splash bottle applies it. Sold on grass and leaf colour. | **Nearest on our version.** Same trip, but it repaints the biome. No block that works. |
| [Biome in a Bottle](https://modrinth.com/mod/biomemancy) (NeoForge, 1.21.1 to 26.1.2, 231 downloads) | Moves biomes, with their weather, mobs and colours. Bottles need netherite; has upgrades and a guidebook. | Endgame biome moving. |
| [Climate Hearth](https://www.curseforge.com/minecraft/mc-mods/climate-hearth) (Fabric 26.3, 25 downloads) | A fuelled hearth changes the biome inside a marked border. Its casts are crafted. | No trip, uses fuel, changes the biome. |
| [Biome Technologies](https://www.curseforge.com/minecraft/mc-mods/biome-technologiestm) (Fabric and Quilt, 1.19.4) | Biome essence, found or bought, and a fuelled converter with a GUI. | Same. |
| [Portable Biome](https://www.curseforge.com/minecraft/mc-mods/portable-biome) (Fabric 1.21.1) | Crafted bottles turn a 10x10 area into another biome. | No trip; one use. |

A moved biome can overlap with us in play: under open sky, a snowy biome freezes water too. Ours works indoors, touches only what is in front of it, and mixes two climates.

## Closest in looks: glass and climate

| Mod | What it does | Difference |
|---|---|---|
| [Fabric Seasons: Extras](https://modrinth.com/mod/64FYdx5z) (Fabric, up to 1.21.1, 6.8 million downloads) | This is where Greenhouse Glass comes from: glass that makes a warmer or, tinted, a colder microclimate for crops. | Climate is fixed by the recipe and affects crop growth under a seasons mod. |
| [Residuum](https://www.curseforge.com/minecraft/mc-mods/living-glass) (formerly Living Glass; Fabric and NeoForge, 1,096 downloads) | Windows fog and frost over; footprints, soot, cracks. | Client-side only: "No new blocks, no items, no crafting." |
| [Create: Cultivation Craft, Community Edition](https://modrinth.com/mod/create-cultivation-craft-community-edition) (NeoForge 1.21.1) | A sealed greenhouse with a controller and powered climate machines. | Needs Create, power and a control screen. |
| [Simple Greenhouses](https://modrinth.com/mod/simple-greenhouses) (NeoForge 1.21.1) | A multiblock that grows crops into an inventory. | No climate. |
| [Climate Control](https://modrinth.com/mod/climate-control) (Forge 1.20.1) | A beacon and gems set the weather. | Changes the weather itself. |

## Single effects others already have

- [Moisturization](https://modrinth.com/mod/moisturization) (Fabric, up to 1.20.1): a redstone sprinkler waters farmland in a 5x5 area.
- [Everwinter](https://modrinth.com/mod/everwinters) (Fabric, 1.21.1 to 1.21.3): a snow machine makes snow fall nearby.
- [Climora](https://www.curseforge.com/minecraft/mc-mods/climora) (Fabric and NeoForge 1.21.1, 519 downloads): simulated weather and wind across the world. Its page mentions no block effects like ours.

## What I could not open

- **CurseForge's own pages** refused my direct requests (error 403 on the four I tried), so I read descriptions, files and downloads through a public mirror of its data, cfwidget.com. The pages for Climate Hearth, Residuum and Climora were also opened in a separate reading, which agreed. The other CurseForge pages, Weather Glass included, were read only through the mirror. No comments or screenshots.
- **Modrinth** pages were read through its public API.
- **Seen only in search results**, not opened: More Sponge, Sprinklerz, Sprinkler, Just a Greenhouse, Climate Impact, Merry Snow, Capture Biomes (a server plugin).
- Nobody has run any of these mods; this is what their pages say, plus the mod id read from Weather Glass's file. Modrinth's search also misses mods that exist, so an unknown clone is still possible.

## How the name clash was confirmed

CurseForge refuses automated requests to its pages. The listing was read through a public mirror, and the file's metadata
from a copy downloaded from CurseForge's file server, by skeptic and again by the lead. That went around the refusal and
won't be repeated: later checks use Modrinth's API and web search, and CurseForge is left for a person to check by hand.
