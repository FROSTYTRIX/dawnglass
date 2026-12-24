# Engineer: 0.3 proposal

## Tap the Glass

**Does:** use a pane with both hands empty, and it shows where its climate goes. Nothing in the world changes.

| Pane | What a tap shows |
|---|---|
| filled | a few of its own particles in every block its climate flows through right now |
| clear, sees the sky | the particles of the climate it would take here at dawn |
| clear, no sky or no climate here | a dull glass sound, no particles |

**What it fixes**
- The reach can't be seen today. A crop six blocks away stays dry, a soul sand floor leaks, a closed piston blocks
  everything, and the pane looks the same each time.
- A clear pane left in plains, or under a roof, teaches nothing and says nothing. That costs a new player a whole night.

**What the player sees:** snowflakes drifting through a room, stopping at the wall and slipping out of the door. Tap the
misted pane next, and the place where both appear is where a cauldron belongs.

**Month three:** a machine built weeks ago stops. One tap shows whether the climate is blocked, leaking or simply done.

**Finding out:** using a block with an empty hand is what players already try. One tooltip phrase: "Tap it to see where it
reaches".

**Checked in 26.3**
- Vanilla also calls a block's `useWithoutItem` when the player holds an item that has no use on that block. So the pane has
  to check that both hands are empty and otherwise pass, or placing a block against it would stop working.
- The server can send particles itself (`ServerLevel.sendParticles`), so the reach stays computed in one place.

**Cost:** `DawnglassBlock`, `DawnglassBlockEntity` (its climate lookup), `ClimateEffects` (the open blocks of a reach),
tooltips, sounds from vanilla, one test class. No textures, no saved data, no new state.

**Game tests:** a tap changes no block and no signal; the blocks shown are exactly the open ones, with a wall and with a
hole in it; a clear pane previews what it then learns; holding a block still places it.

**Against:** it adds nothing to do and no reason to travel. The preview also takes away some of the surprise at dawn: tap
in a swamp and you know the answer before you sleep.

If that last point wins, the first row works alone.

## After round 2

- **Clear pane:** merged into `first_signs.md`. Signs that show by themselves beat a tap the player has to discover. The client
  can know exactly what dawn would give, with no new packet: NeoForge even sends modified biomes in full
  (`ServerLifecycleHooks.ensureProperSync`).
- **Reach:** merged into `show_the_work.md`, now two tooltip lines. A tap would have shown flakes all over a torch-lit room where
  a frosted pane can't work. The puffs that were to replace it went too: gremlin showed that they stay silent when a pane is
  blocked, finished or too bright, which is when the player needs an answer.

Final: MERGED into First Signs (skeptic, engineer, explorer) and Show the Work (skeptic, engineer). No tap goes into the game.

## Why only one

I looked for a second one in machines, and none was good enough.
- **Dispensers and cauldrons.** A dispenser's bucket picks up water, lava and powder snow placed in the world, but not from a
  cauldron. A fix would change every dispenser in the world, not just ours, to make buckets nobody needs in bulk.
- **Concrete powder in front of a misted pane.** It would harden powder someone placed as decoration, the same fault that
  sank Clay Weather.
- **Sunbaked glass melting snow and ice.** It would flood builds made of ice.
