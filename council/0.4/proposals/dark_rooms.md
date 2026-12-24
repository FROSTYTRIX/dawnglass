# Dark rooms (merge of explorer's Hush and skeptic's Still glass)

Pen: explorer. Name: **Hush glass**, the hushed dawnglass.

**Job:** defending and lighting. In the Overworld one spot at block light 0 is enough for monsters, so halls, attics, barns and
roofs get torches everywhere, or lamps hidden under carpets. Nothing in vanilla keeps a room dark and safe.

| Rule | |
|---|---|
| Learns | in the deep dark, at a dawn, with or without sky. Only new panes, see below |
| Does | no monster spawns naturally within 16 blocks of it in any direction, through walls, whichever way it faces |
| Leaves alone | spawners, raids, patrols, spawn eggs, wardens called by shriekers, animals, and monsters that walk in |
| Comparator | 0: it never changes a block |

**Settled:**
- **Deep dark, not the End.** It is the only Overworld biome with an empty spawn list (`MobSpawnSettings.NO_SPAWNS`), so the glass
  brings home what the place is really like. It also comes before the dragon, when a base still needs lighting. The End
  stays free for Stillness.
- **16 blocks, not 5x5x5.** At five blocks a single torch does better. Silence isn't poured out of a side, so walls and facing
  don't matter: it is the one pane that works all around.

**You see:** a room that stays dark. Slow sculk-coloured motes hang around the pane. On a clear pane in the deep dark they
fall onto the glass, as other signs do. Tooltip: "Nothing hostile appears within 16 blocks. Keep it away from a monster farm".
A dawn counts while the chunk is unloaded, so you set it down, sneak out, and fetch it later.

**How:** `MobSpawnEvent.PositionCheck`, spawn reason `NATURAL` and mob category `MONSTER` only. It then looks through the block
entities of the loaded chunks within 16 blocks, as `ClimateEffects.reachedBy` does; no saved list. No mixin.
**Costs:** `world/HushGlass.java`, one climate, texture, texts, `HushTests` (inside, just outside, spawner, egg, wall between).
**Size:** medium.
**Against:** hung too close, it stops the player's own monster farm, and other mods sell this as a torch. Answer: the tooltip says
the distance, taking the pane down undoes it at once, and what we add is the trip.

## Which panes may learn a new climate (for every new climate of 0.4)

No clear pane already standing in an old base may change by itself. So the permission sits on the placed block, never on the item.

`placed_since_0_4` is a true/false property of the pane block, false by default. (Other files may still call it `learns_new`.)

| Case | `placed_since_0_4` | Can learn |
|---|---|---|
| placed before 0.4 (the saved block has no such property) | false | cold, wet, dry, as in 0.3 |
| placed by hand in 0.4, from any clear item, also one crafted or picked up in 0.3 | true | everything |
| an old pane broken in 0.4 | the item carries no mark | everything, once placed again |
| an old pane moved by a structure block or `/clone`, or placed by a command | copied, or false | as the block says |
| a clear pane that learns at dawn | keeps its value | nothing more |
| a filled pane placed by hand in 0.4 | true | nothing: it already learned. Gremlin's Born under Glass and Weathered Spawners read the mark here |

- `getStateForPlacement` sets it. The loot table copies only `climate`, so clear items from any version still stack together.
- No model depends on it. Born under Glass and Weathered Spawners ask it too, so an old breeder or spawner stays as it is.
- `climateAtDawn` asks it, so the client's signs and the dawn agree with no packet. Order: the 0.3 climates first, exactly as
  today; only if they give nothing and `placed_since_0_4` is true, the new places.
- The same mark decides whether a clear pane shows Morning Wind.
- Any other block that learns like a pane (a bell, a casement) is new in 0.4, so it needs no mark: it learns everything.
- Tests: an old pane in each new place stays clear after dawn; the same item placed again learns; old and new clear items stack.
- Limit: a later version that adds more climates needs a new mark of its own.

Skeptic agreed to the deep dark and asked for the 16 blocks.

Final: MERGED (Hush + Still glass). The two rule tables above are final.
