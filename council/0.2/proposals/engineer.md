# Engineer: 0.2 proposals

## 1. Quiet Glass

**Does and sees:** put a comparator against a pane. It lights while the climate is changing blocks.

| Pane | Comparator reads |
|---|---|
| last pulse changed a block (watering farmland doesn't count) | 15 |
| finished, blocked, clear or not pulsed yet | 0 |

**Month three:** an ice farm runs itself. When the signal falls, the pool is done and the pistons fire once. If the pane is
blocked from the start, the signal never rises, so nothing fires.

**Cost:** `WeatherglassBlock`, `WeatherglassBlockEntity`, `ClimateEffects`, game tests, one tooltip phrase.

**Against:** no new reason to travel; snow on the floor counts as work too; the signal can be five seconds late.

Final: KEPT, with the signal flipped. The table above is the final rule.

- It used to light when nothing was left to change. Gremlin showed that this looks the same as "blocked".
- Skeptic withdrew Resting Pane, so there is no merge. A piston pushing a full block in front of the pane rests it, and this
  signal can drive that piston.
- Needs a test: a pane whose own signal closes that piston reads 0 at its next pulse and opens again, so it cycles.
- In an ice farm the signal falls only after the pane has also snowed every tile it can reach. The pool should fill the
  pane's reach, or the player waits for snow.

## 2. Clay Weather

Misted and sunbaked panes facing the same dirt would have turned it to mud, then clay.

**Why it's gone:** explorer showed that it kills plants. Clay isn't in `supports_vegetation`, so flowers and saplings on
dirt pop once it becomes clay, in any base where the two climates happen to overlap.

Final: WITHDRAWN

## Name

**Dawnglass** (`dawnglass`): the glass takes in a place's climate at dawn and never forgets it. No Modrinth search result
has the name, and a web search found no mod called that.
