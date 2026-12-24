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

## 0.3: first signs

Eight new tests on `climateAtDawn(Level, BlockPos)`, the rule that signs and dawn share. All but the last two rows check the
sign, let dawn come, and check that the pane learned the same thing. All eight hold, and the full suite passes: 125 of 125.

| Test (`break_`) | Attack | Expected | Result | Owner to fix |
|---|---|---|---|---|
| `sign_at_snow_line` | Taiga, panes on the last block of rain and the first of snow | Nothing below, cold above | held (0.3, run 2); run 1 failed in the test's own setup (see below) | skeptic (test) |
| `sign_at_biome_border` | Nine panes in a row from desert to swamp | Each follows the biome of its own block | held (0.3, run 1) | explorer |
| `sign_under_one_leaf` | Sky light 14 under one leaf, 15 beside it | Nothing at 14, wet at 15 | held (0.3, run 1) | explorer |
| `sign_world_top` | Desert, highest layer | Dry | held (0.3, run 1) | explorer |
| `sign_world_bottom` | Desert, lowest layer: one pane buried, one in an open shaft | Nothing buried, dry in the shaft | held (0.3, run 1) | explorer |
| `sign_under_water` | One block of water above the pane | Nothing: water dims the sky to 14 | held (0.3, run 1) | explorer |
| `sign_at_night_in_rain` | Midnight in a storm, no dawn afterwards | Still wet | held (0.3, run 1) | explorer |
| `sign_nether_and_end` | The rule asked in the real Nether and End, no pane placed | Nothing in either | held (0.3, run 1) | explorer |

Why `sign_at_snow_line` failed: it used windswept hills, where the first snow lies between y -13 and 2 in the test world,
depending on the place (300,000 places sampled). Rooms start at y 4, so it already snowed where the test began to look, and
it stopped before asking for a sign. That run said nothing about the mod. It now uses taiga, where the first snow lies
between y 27 and 42, above any room, and looks for the line from the room upward. It also checks that both panes see the
sky, so that "nothing" on the lower one can only come from its climate.

Read in the 26.3 sources:

- **Night and rain don't change the sign.** `canSeeSky` asks for stored sky light of 15. The darkening of night and storms is
  kept apart (`getSkyDarken`) and only subtracted by other methods. The client doesn't override either `canSeeSky` or the light it reads.
- **The client has the same climate numbers.** The server sends temperature, downfall, precipitation and sea level, after any
  biome changes made by other mods. The noise that moves the snow line has a fixed seed.
- **The tests ask the server.** They show that the shared rule is right, not that particles appear. The client was checked
  by eye.

Seen in the client:

- Drips, dust and flakes land on upright and flat clear panes.
- Stacked panes, and glass right on top of a pane, drew nothing odd.
- At night in rain, a wet pane's drips can't be told from the rain itself.
- A pane under a leaf couldn't be judged from the pictures. Only `sign_under_one_leaf` covers it.

## 0.4: wave 1

Attacks on learning and the mark, hushed, stilled and salted glass, firebreak, pressing and spawners. They ran
with wave 2 already in the code.

| Test (`break_`) | Attack | Expected | Result | Owner to fix |
|---|---|---|---|---|
| `pane_of_0_3_by_the_sea` | A clear pane read from the state and data 0.3 saved, in an ocean over a dawn; then broken and hung again | Stays clear, no mark. Hung again, it learns salted at the next dawn | held (0.4, run 1) | explorer |
| `learning_over_chunk_unload` | A marked clear pane by the sea and a changed spawner, chunk really unloaded over dawn | Learns salted and keeps its mark; the spawner still holds strays | held (0.4, run 1) | explorer, gremlin (spawner) |
| `learning_in_the_real_end` | Marked and unmarked panes in the real End, only the End's clock moved past dawn | Marked learns stilled, unmarked stays clear | held (0.4, run 1) | explorer |
| `marked_pane_full_inventory` | One free slot, one old and one marked cold pane broken | Both go into the same stack | held (0.4, run 1) | explorer, purist (loot table) |
| `wet_and_salted_on_one_wall` | The two panes side by side, a cauldron and concrete powder in reach | Each does its own job; both signals end | held (0.4, run 1) | gremlin |
| `two_still_panes_one_removed` | Two panes hold one block; one goes, then the other, then one comes back | Held, held, free, held | held (0.4, run 1) | engineer |
| `still_pane_replaced` | Gone within a tick, replaced by a wet pane, turned away, overwritten in the chunk without `setRemoved`, replaced by stone | Free at once each time | held (0.4, run 1) | engineer |
| `hush_over_chunk_edge` | Zombie 16 blocks away on two axes in another chunk; the pane's chunk really unloads and comes back | Stopped, allowed, stopped again; asking loads nothing | held (0.4, run 1) | explorer |
| `spawner_minecart` | Cold pane pressed on a spawner minecart | Nothing changes, no signal | held (0.4, run 1) | gremlin |
| `copper_chest_half_unloaded` | Salted pane, double chest with its other half in an unloaded chunk, then loaded | Waits and loads nothing; then both halves age and keep their items | held (0.4, run 1) | gremlin |
| `copper_chest_two_players` | Two players look into a copper chest, one leaves | Waits until both have left | held (0.4, run 1) | gremlin |
| `powered_copper_doors_age` | A door held open by redstone and one opened by hand, aged to the end | Neither moves; the first closes when the power goes | held (0.4, run 1) | gremlin |
| `struck_lightning_rod_ages` | A rod ages in the tick lightning strikes it | Still gives its signal, then stops | held (0.4, run 1) | gremlin |
| `fire_beside_unloaded_chunk` | Wet pane, wall at the edge of the loaded world, fire on the near side | That fire goes out, no chunk is loaded | held (0.4, run 1) | gremlin |
| `two_burning_players` | Two burning players in reach, a third behind the pane | The two are put out, the third burns on | held (0.4, run 1) | gremlin |
| `pressed_pair_fed_by_piston` | A piston pushes cobblestone between a wet and a dry pane, twice | Sand both times; the first is pushed out | held (0.4, run 1) | gremlin |
| `pressed_pair_in_one_tick` | Both panes pulse in one tick, in either order | One step each: gravel, then sand | held (0.4, run 1) | gremlin |

Reading the code against the 26.3 sources turned up no defect. What it settled, without a test of its own:

- **Old saves.** A property missing from a saved state gets the default, so the default of `placed_since_0_4` must stay false.
- **Still glass.** It looks at the block again on every question, so an outdated entry in its list can't hold anything.
- **Hushed glass.** Mobs that come with a new chunk have another spawn reason and return before any chunk is looked up.
- **Drowned and strays.** Vanilla waives the water and open sky they need when a spawner makes them.

## 0.4: defects found and fixed

All four were found by gremlin, who wrote none of the code concerned.

| Defect | Fix | Test | Result | Fixed by |
|---|---|---|---|---|
| A blast furnace or smoker heated by a pane, and never fuelled, cooked at half speed: vanilla only sets the speed when fuel is lit | Each heating pulse sets the speed the furnace has with fuel, and rescales what is already cooking | `break_kiln_blast_furnace_is_fast`, `break_kiln_smoker_is_fast` | holds since the fix | skeptic (`KilnGlass`) |
| Heat ran out between pulses when the heating pane was lost or its pulse came late, so the furnace went out or lit its own coal | Each pulse tops the furnace up to two pulses of heat | `break_kiln_second_pane_takes_over`, `break_kiln_reload_costs_no_fuel` | holds since the fix | skeptic (`KilnGlass`) |
| Laying a pane in the floor of a passage two blocks high pushed the head of whoever stood there into the ceiling | The pane doesn't turn while someone in it has no room on top | `break_floor_under_a_low_ceiling`, `pane_waits_for_who_has_no_room_on_top` | holds since the fix | explorer (`DawnglassBlock`) |
| Monsters could spawn on floor glass, unlike on vanilla's glass | No mob counts the pane as a valid floor | `break_floor_glass_spawns_no_monsters` | holds since the fix | lead (`ModContent`) |

Also seen in 0.4:

- **A real 0.3 world.** A world made with 0.3.0 was opened in 0.4 with a client. Its panes kept their climate and direction,
  did no new job after a dawn, and stacked with new ones.
- **`hushed_pane_stops_monsters_in_range` failed in one run.** Most likely another test had left a hushed pane in range; this
  wasn't proven. The Hush tests now take down every other hushed pane in reach first, and have passed four full runs in a row.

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
