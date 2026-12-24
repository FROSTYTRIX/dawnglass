# Breakage

Attacks on the rules in DESIGN.md. Tests are in `BreakItTests.java`, all named `break_...`.
Owner is who fixes the mod if the attack succeeds, by file. A test that is wrong itself goes back to skeptic.

| Test (`break_`) | Attack | Expected | Result | Owner to fix |
|---|---|---|---|---|
| `saved_before_dawn` | Pane saved in the evening with `saveWithFullMetadata`, loaded with `loadStatic` after dawn | Learns: the time it was placed is saved | held (run 1) | explorer |
| `chunk_unloaded_over_dawn` | The chunk really unloads in the evening and comes back after dawn | Learns | held (run 2); run 1 failed on the test's own timing (see below) | skeptic (test) |
| `moved_after_dawn` | Clear pane picked up in the evening, set down the next morning | Stays clear until the following dawn | held (run 1) | explorer |
| `clock_turned_back` | Placed on day 1, clock set back to day 0 | Stays clear at first, then learns at the next dawn | held (run 1) | explorer |
| `reach_over_unloaded_chunk` | Pulse two blocks from an unloaded chunk, in all three climates | Works on the loaded side, never loads the other | held (run 1) | gremlin |
| `full_inventory` | Cold and wet panes held, no free slot, more panes picked up | Wet joins wet, dry doesn't fit and isn't lost | held (run 1) | explorer |
| `two_players_one_pane` | Two players break the same pane in one tick | One pane drops, with its climate | held (run 1) | explorer, purist (loot table) |
| `two_players_one_cauldron` | Two buckets used on one full powder snow cauldron in one tick | One bucket filled, panes start again at level 1 | held (run 1) | gremlin |
| `facing_panes_wet_first` | Panes inside each other's reach, wet hung and pulsed first | Water 1, then powder snow 1, 2, 3, and it stays at 3 | held (run 1) | gremlin |
| `facing_panes_cold_first` | The same, cold first | Empty, then powder snow 1, 2, 3, and it stays at 3 | held (run 1) | gremlin |
| `partner_destroyed` | Cold pane destroyed after the first mixed pulse | Cauldron stays at powder snow 1 for two more pulses | held (run 1) | gremlin |
| `replaced_by_stone` | Pane overwritten by stone between pulses | No block entity left, nothing more happens | held (run 1) | explorer |
| `replaced_by_other_climate` | Wet pane's state changed to dry in place | Dries the mud, never fills the cauldron | held (run 1) | explorer |
| `explosion` | Eight panes round a blast with vanilla's drop decay on | All eight drop: four clear, four wet | run 1: **broken**, 3 of 4 clear panes dropped; fixed, held (run 2) | purist (loot table) |
| `piston_push` | Piston pushes a pane | Piston doesn't extend, pane stays | held (run 1) | lead (block properties) |
| `sticky_piston_pull` | Sticky piston pulls a pane | Pane stays | held (run 1) | lead (block properties) |
| `world_top` | Cold pane at the highest layer, half its cube outside the world | Snows on the last layer, no crash | held (run 1) | gremlin |
| `world_bottom` | Dry pane at the lowest layer | Mud becomes clay, no crash | held (run 1) | gremlin |
| `hopper` | Dropped dry pane above a hopper, and a placed pane above another | Item collected with its climate, placed pane left alone | held (run 1) | explorer |
| `dispenser` | Dispenser holding a wet pane is powered | Thrown out as an item with its climate, not placed | held (run 1) | explorer |

## What the tests can and can't show

- **Real chunk unload.** Run 1 showed that the test server really unloads a released chunk: the old block entity was
  removed and a different one came back. The test still failed, because it counted ticks. The server ran its 1202 ticks in
  under two seconds while the chunk loaded on other threads, and nothing checked that the pane had ticked before the
  unload. A pane notes its placing time on its first tick, so one that never ticked has none to save, and starts waiting
  after the dawn it should have learned from. That is the likely cause, not a proven one: run 1 didn't log it. The new
  version waits until the chunk ticks, and checks the placing time on both sides of the unload. It passed.
- **Unloaded border.** That test calls the pulse directly. In normal play a ticking chunk's direct neighbours are loaded,
  so this guards the lookup itself, not a situation players should reach.
- **Mock players.** They aren't connected clients. Lag and what each player sees aren't covered.
- **Item pickup.** `full_inventory` adds to the inventory directly instead of walking over a dropped item.
- **Crashes.** An exception thrown by the mod while ticking stops the whole server, not just one test. If the run ends
  early, read the crash report before trusting any result.

## Second attack, by reading

Engineer, who wrote neither the pane nor the effects, checked both against the 26.3 sources: sleep, separate clocks,
changed day speed, pistons mid-pulse, comparators, sponge loops, a lake, chunk borders and 50 panes on one cauldron. No
defect a survival player can reach. The cost of 50 panes was estimated, not measured.
