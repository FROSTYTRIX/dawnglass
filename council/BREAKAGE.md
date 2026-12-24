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

## 0.2: skylights, signal, frogs

Sixteen new tests. In the first 0.2 run, without `FrogTests`, fifteen held. The other failed through its own fault (see below)
and was fixed. Since then the full suite, frogs included, has passed three times in a row: 111 of 111.

| Test (`break_`) | Attack | Expected | Result | Owner to fix |
|---|---|---|---|---|
| `pane_saved_by_0_1` | Block state and data as 0.1 wrote them: facing north, no `working` | Loads, not lit, then fills a cauldron and lights | held (0.2, run 1) | explorer |
| `signal_over_chunk_unload` | The chunk really unloads while the pane is working | Comparator stays at 15 through the reload and the next pulse | held (0.2, run 1) | explorer |
| `signal_through_solid_block` | Comparator two blocks behind the pane, stone between | Rises to 15, falls to 0 | held (0.2, run 1) | explorer |
| `pane_behind_solid_block_destroyed` | The same, and the working pane is destroyed | Falls to 0 | held (0.2, run 1) | explorer |
| `working_pane_set_to_clear` | The same, and the working pane is set to clear by a command | Falls to 0 | held (0.2, run 1) | explorer |
| `two_signals_one_cauldron` | Cold and wet panes fill one cauldron | Each lights for its own work, both dark once it is full | held (0.2, run 1) | gremlin, explorer |
| `flat_pane_world_top` | Flat cold pane at the highest layer | Snows below, no crash | held (0.2, run 1) | gremlin |
| `flat_pane_world_bottom` | Flat panes on the lowest layer, then one layer up | Nothing on the lowest; one up, mud becomes clay | held (0.2, run 1) | gremlin, engineer |
| `flat_pane_piston_push` | Piston pushes a flat pane | Piston doesn't extend, pane stays | held (0.2, run 1) | lead (block properties) |
| `flat_pane_explosion` | Eight flat panes round a blast | All eight drop, with their climates | held (0.2, run 1) | purist (loot table) |
| `flat_panes_stacked` | Cold pane right above a wet one, cauldron on the floor | Both reach it: powder snow 1, then 2 | held (0.2, run 1) | engineer, gremlin |
| `flat_pane_keeps_rain_out` | Height where rain lands, under a flat pane | The pane, not the floor | held (0.2, run 1) | purist (block tag) |
| `frog_full_mob_cap` | A tadpole grows up among 40 pigs | Warm frog | held (0.2, run 1) | gremlin |
| `frog_keeps_name_and_leash` | A named, leashed tadpole grows up | Warm frog, same name, same leash | held (0.2, run 1) | gremlin |
| `frog_beside_unloaded_chunk` | The frog lookup for a block right beside an unloaded chunk | Finds the pane, loads nothing | held after the fix; run 1 failed on the test's own setup (see below) | gremlin |
| `two_frogs_one_tick` | Two tadpoles grow up back to back, by a cold and a dry pane | One cold frog, one warm | held (0.2, run 1) | gremlin |

Found by reading the 26.3 sources, before the code was written:

- **Comparator stuck at 15.** Vanilla updates comparators through a solid block only when the new block has a comparator
  output, and air has none. Fixed in `DawnglassBlock.affectNeighborsAfterRemoval`.
- **Rain through a skylight.** Where rain lands is decided by a block tag, not by shape. Fixed with
  `blocks_motion_no_leaves`.
- **A clear pane could keep a signal** for good, since it never pulses. Fixed: clear always reads 0.
- **Particles of a flat pane** would have crashed the client: `getClockWise` throws for `down`. Fixed in `animateTick`. No game
  test covers it, since they run on a server. Checked in the client instead: filled flat panes of all three climates showed
  their particles for roughly 20 seconds (about 400 ticks) without a crash.

What these tests don't show:

- Vanilla doesn't let players leash a tadpole. The test forces a leash, to check that the conversion still carries it.
- The frog tests set a tadpole's age directly. It is the same code as growing up, without the wait.
- Conversion ignores the mob cap in vanilla, so that test guards against a future change more than a present risk.
- The unloaded-chunk test calls the lookup, not a real tadpole: tadpoles only tick where the neighbouring chunks are loaded.

Why `frog_beside_unloaded_chunk` failed: it put water on the chunk's last column. Changing a block updates its neighbours, and
reading the neighbour across the border loads that chunk. The test's guard caught this before the lookup ran, so that run said
nothing about the mod. The test now sets nothing on that column and only asks about it. It has held since.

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
