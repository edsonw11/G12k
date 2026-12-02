# G12K plan: phase 1 (Monday) and the bonus screens

Source: 33 owner notes from the v5.5-dev APK (`bugs/notes-20261202-170829-701`, 12 on the wake/care bonuses, 21 on Monday) merged with the earlier audit (`raw/11` bonuses, `raw/10` stages, `G12K_NOVA_EXPERIENCIA_DE_JOGO.md`). Labels: VERIFIED (seen in a note or a capture), MAPPED (already in the audit), RECOMMENDATION.

Bonus ids in the notes: `#0` TEETH, `#1` BED, `#2` SHOWER, `#3` HAIR, `#4` DRESS, `#5` MEAL, `#6` PETS, `#8` SPANISH, `#10` CAR, `#12` NUMBERS, `#13` LETTERS, `#14` LUNCH, `#16` WAKE, `#17` SLEEP, `#18` POP. Stage letters seen in captures: `x` BOTTLE, `y2` FLIGHT, `n7` TAXI, `x7` TRAFFIC.

## A. Cross-cutting problems (fix first, they hit many screens)

| # | Problem | Evidence | Plan | Size |
|---|---|---|---|---|
| A1 | Pixel (16 bit) art and letters inside the 32 bit look: cat (BED, SPANISH, BOTTLE), characters (SPANISH), digits 3,4,5,2 (NUMBERS), umbrella letters (LETTERS), a sprite (SLEEP), the weekday letters (WAKE, "all wake screens") | VERIFIED, 8 notes | Find every sprite or text path that ignores the 32 bit twin or the smooth font; a script lists drawables drawn without `_hd`/`_hd4` and text drawn through the pixel font in 32 bit; fix the list and add a project rule. Decide with the owner: in 32 bit all text should use the smooth font | M |
| A2 | Portuguese in the learning flow: letters, words and audio in phase 1 RUN, CLEAR, LUNCH, SLEEP | VERIFIED, 6 notes | One language per day (EN or ES) for text and voice; no PT in teaching screens; the letter names spoken in the day language (partly done for POP and LETTERS) | M |
| A3 | Too many audios at once ("aha há há", then "easy" on top) | VERIFIED, 2 notes | One voice channel with priority and a short queue: a new line waits or replaces a lower priority one; effects duck while a voice speaks | M |
| A4 | Bonus screens too simple, silly | VERIFIED, 12 notes | See section C: each bonus gets a real task sequence, not a single tap | L |
| A5 | Dev APK map not open | VERIFIED; the walking limit was set before the open flag | FIXED in this round (`MapState.setOpenAll`, regression test) | done |

## B. Phase 1 screens (Monday)

| Screen | Owner notes | Plan |
|---|---|---|
| RUN (walk) | many audios at once, PT words and letters | A2 and A3; fewer talking props |
| CLEAR (stage end) | tiny PT words; laugh then "easy" overlap; show the collected photos | rebuild the screen: big words in the day language, one voice line, photo strip of what was collected in the drive |
| MAP | arrow forward goes backward | reproduce with the marker; probable direction sign in the map joystick; regression test |
| BOTTLE (`x`) | ugly big buttons (DESCER/PULAR in PT), more meaningful tasks, cat in 16 bit | MAPPED (raw/10): replace the 5 floor dodge by "carry the toys in order" with the new joystick and the small see-through jump; EN/ES toy words; A1 for the cat |
| FLIGHT (`y2`) | idea: pass between buildings like the pipes of Flappy Bird; hit means back to the start of that building, difficulty ramps | RECOMMENDATION: gate rows between towers with a gap that narrows, hit returns to the last gate row; word on each gate (EN/ES: UP, DOWN, LEFT, RIGHT or numbers); fix `tower_pt` |
| TAXI (`n7`) | silly, crashes must show damage, needs challenges | MAPPED (race done): damage states on the car (dents, smoke, a wheel wobble), obstacle variety, a clear goal and a timer; passenger asks for a place in the day language |
| TRAFFIC (`x7`) | rethink if the aim is to teach; a car on the top lane faces one way and moves the other | VERIFIED direction bug; redo as "the light commands" (GO, STOP, SLOW, JUMP in EN/ES), see the earlier proposal |
| DRIVE moto | cluttered: tilted barrier overlaps the rider, many banners at once (HOLE!, MOTO tag, ESCOLA, ULTRAPASSE in PT), stars | VERIFIED in the capture; one banner at a time, rider always on top, obstacle sprites behind the rider, translate "ULTRAPASSE", add the photo gallery idea (owner) |
| DRIVE photos | collect photos, then show them at the end | feeds the CLEAR photo strip |

## C. Bonus screens: what each one becomes

Principle: a short real-life sequence of 3 to 5 steps, one word of the day language per step, a gentle fail, a reward. Shared helpers only when 3 or more screens use them (`ScrubSpots`, `DragToSpot`, `ChoiceRound`, as already mapped in raw/11).

| Bonus | Notes | Plan |
|---|---|---|
| WAKE | weekday letters in 16 bit, make the day clear in a nice way | smooth letters, a different way to wake each weekday (already designed in raw/12), day language flag |
| MEAL / LUNCH / DINNER | too simple and fast, no cooking, no dessert after breakfast, follow the real menu | a real menu per meal (breakfast: milk or juice, bread or cereal, fruit; lunch and dinner: main, side, drink; dessert only after lunch or dinner); steps to prepare (pick, cut or pour, cook or mix, plate), each with its word |
| TEETH, SHOWER, HAIR | simple and silly; HAIR needs gel and perfume | `ScrubSpots` helper plus extras: TEETH (toothpaste, brush all sides, rinse, timer), SHOWER (water, soap, shampoo, rinse, towel), HAIR (comb, gel, perfume, mirror check) |
| DRESS | too simple | choose clothes by the weather word of the day, correct order, no brands |
| PETS | the cat was not fed or petted | feed, water, pet, play, with the cat state shown (hungry, happy); cat art in 32 bit (A1) |
| BED, SLEEP | simple, 16 bit sprite, PT word | a bedtime sequence (pajamas, brush, story, lights) varied by weekday |
| LETTERS, SPANISH, NUMBERS | 16 bit art, PT words | A1 and A2; merge MATH and NUMBERS as mapped |
| CAR | montage too simple | more parts, a test drive at the end |
| POP | simple | combos, power balloons, a chain bonus |

## D. Execution order and cost (RECOMMENDATION, estimates, the `nc-os status` panel is the truth)

| Wave | Content | Est. US$ |
|---|---|---|
| 1 | A1 (art audit and fixes), A3 (one voice channel), A2 for phase 1 | 8 to 12 |
| 2 | Home bonuses: MEAL/LUNCH/DINNER, PETS, TEETH/SHOWER/HAIR, DRESS | 10 to 14 |
| 3 | WAKE and SLEEP per weekday, BED, CLEAR screen with photos | 6 to 9 |
| 4 | Phase 1 stages: MAP bug, BOTTLE, FLIGHT, TAXI, TRAFFIC, moto clutter | 12 to 18 |
| 5 | School bonuses: LETTERS, SPANISH, NUMBERS/MATH, CAR, POP | 6 to 9 |

Total about US$ 42 to 62. Each wave ends with the full suite, the build, a render check in 16 and 32 bit, a new dev APK, and the owner validates with the notes before the next wave.

## E. Cross-check with the earlier pending list (2026-12-02, same day)

The earlier per-stage list (conversation) adds these items to phase 1, which section B did not cover. Phase 1 has a vehicle ride on RUN2 (the owner's notes show DRIVE and a moto on Monday); `raw/17` guessed no DRIVE in phase 1, that guess is WRONG, so photos can exist at CLEAR.

| Earlier item | Applies to phase 1 | Where it fits |
|---|---|---|
| Fine (multa) continuity: `Game.onFoot()` puts the pair back at the garage (`GARAGE_X + 90`), not where the car stopped | yes, police can stop the RUN2 ride | wave 4 (new item B9) |
| Different track per vehicle (green car vs fast car: `Drive.java:350` "same city road") | yes, RUN2 drive | wave 4 (new item B10) |
| Moto return portal (`endMoto()` has only sparkles) | yes | wave 4, with the moto clutter fix |
| One language per day | yes, all Monday text | wave 1 with A2 |
| Wake and sleep differ per weekday | yes, WAKE and SLEEP | wave 3 |
| Flat green hedges on the crossing (TRAFFIC) | yes | with the TRAFFIC redo, wave 4 |
| Bonus depth (19 bonuses) | yes, Monday bonuses | waves 2 and 5 |
| Voice bank with natural voices | yes, all | later, needs the owner's choice of voices |
| Pick screen: 9 cards in one row cannot keep a 12 vpx gap | yes, the first screen | wave 1 (new item A6) |
| Companion pick sends the game to 16 bit (new note, "tallest grandma") | yes, every phase | wave 1 (new item A7), see below |
| JEEP is a brand word in en and es lines | yes (drive vehicle) | wave 1 with A2 |
| `{call}` and `{food}` inject Portuguese names in en and es lines | yes | wave 1 with A2 |

Not phase 1 (kept for later): FARM (feed the animals), MONSTERS redo, DIVE harpoon button (`DiveCombatArt.java:110-115`, "ARPÃO", opaque), Moon bubble over the banner, Moon and Space triple countdown voices, Fine 21.5 s tap only cutscene, Boat/Dive merge decision.
