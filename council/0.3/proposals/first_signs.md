# First Signs

By skeptic, engineer and explorer. It merges First Signs, the clear half of Tap the Glass, and The glass tells you.

**What it does:** a clear pane shows what it would take if dawn came now. Learning still waits for dawn.

| Clear pane | What the player sees |
|---|---|
| full sky light, and a climate at that exact spot and height | now and then one flake, drip or grain of dust falls from above and lands on the glass |
| under a leaf or a solid roof | nothing |
| a mild place | nothing |
| a dimension without a clock, such as the Nether | nothing: no dawn will come |

**Settled**

- **Now and then, with nothing to do.** A player who thinks the pane is broken won't know to tap it.
- **Falling onto it, not pouring out of it.** Purist showed that drips from the pane itself would read as "ready, take it",
  like a dripping bee nest. So signs start above the pane and land on it: the place falls onto the glass. A filled pane
  pours out of its copper side. "Done" stays what it is: the chime and the coloured glass.
- **It uses the dawn's own rule.** One shared function gives the climate from sky light, biome and height. The server asks it
  at dawn, the client asks it for the signs. Neither has a copy.
  Build note from engineer: one static function taking `Level`, for "sees the sky, then climate" together. Right after a block
  changes, the client's light may lag for a moment.
- **What a sign promises:** this place, as it is now. A roof built before dawn stops the signs and the learning together. It
  doesn't promise that dawn comes: with the daylight cycle stopped, signs show and the pane keeps waiting. That limit is
  already in `DESIGN.md`.
- **Client cost:** no packet and no saved data. The game already sends each biome's climate, with
  NeoForge's changes, plus the sky light, the sea level and the biome seed.
  The check runs only when the client picks that block for ambient particles.
- **The surprise:** a sign says the place works. The chime, the colour and the use still wait for morning. What it removes is
  a lost night, in the 29 of 52 surface biomes that give nothing.

**Finding out:** set a pane down and look. The clear tooltip gains: "If flakes, drips or dust fall onto it, wait for morning".

**Month three:** a clear pane finds the height where snow starts, or the edge of a climate in modded land.

**Cost:** `DawnglassBlock`, `DawnglassBlockEntity`, one tooltip, game tests on the shared function: each climate, a mild
biome, a leaf above, and agreement with what the same pane learns. The particles themselves need a look in the client.

**Against:** a player in a hurry may still take the pane too early, it adds nothing to do, and silence still doesn't say whether the place or the roof is wrong.

Agreed by: explorer, engineer, skeptic.

Final: MERGED (First Signs, the clear half of Tap the Glass, The glass tells you)

| Clear pane | What the player sees |
|---|---|
| in a dimension with a clock, at full sky light, where dawn would give a climate now | now and then one flake (cold), drip (wet) or grain of dust (dry) falls from above and lands on the glass |
| anywhere else | nothing |
