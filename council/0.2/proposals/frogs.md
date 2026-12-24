# Frog glass

Authors: gremlin, purist, skeptic

A tadpole that grows up where a frosted or sunbaked pane reaches becomes that climate's frog, whatever biome the pond is in.

| Panes reaching the tadpole as it grows up | Frog | Froglight |
|---|---|---|
| cold | cold | verdant |
| dry | warm | pearlescent |
| cold and dry together | the biome's own | as vanilla |
| wet or clear, or no pane | the biome's own | as vanilla |

- **Wet decides nothing.** Swamp frogs are temperate but jungle and mangrove frogs are warm, and the glass is the same.
  A wet pane never cancels another one.
- **Several panes.** Count and distance don't matter: cold and dry cancel out, so there is no tie to break.

**Trip:** one snowy place and one hot, dry one. A base in a temperate biome then makes all three froglights at one pond.
A base in the desert or the snow has no temperate frog, so it makes two.

**Finding out:** an odd frog in the pond, and a few words in the frosted and sunbaked tooltips.

**Build:** `Tadpole.ageUp` fires `LivingConversionEvent.Post` before `Frog.finalizeSpawn`, which picks the variant from the
biome and would overwrite ours. So `Post` only notes the frog and its climate, and `EntityJoinLevelEvent`, which comes
after, sets `FROG_VARIANT` with the public `Entity.setComponent`, on noted frogs only. One event class, a lookup shared with `ClimateEffects`, tooltips, game tests. No mixin, no art.

**Against:** a cold pane freezes the pond unless it is lit to 10 or covered, and a tadpole in a bucket does this without a pane.

Final: KEPT, agreed by gremlin, purist and skeptic. The table above is the rule.
