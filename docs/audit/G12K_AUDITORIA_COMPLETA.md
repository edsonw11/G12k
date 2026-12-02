# G12K Full Audit (phase 1, no code changed)

Date: 2026-12-01. Scope: the whole G12K project (game title: "Papai Vai Me Levar à Escola").
Detail for every item lives in `docs/audit/raw/01..15`. This file is the consolidated view.

Labels used everywhere: **VERIFIED** (read in code or file), **PROVEN PROBLEM** (verified and wrong), **HYPOTHESIS** (estimate, not measured), **RECOMMENDATION**, **NEEDS USER DECISION**.

## 1. Inventory (VERIFIED, raw/01)

- 186 Java classes, about 49,300 lines. Largest: Drive 2106, Game 1842, DriveRenderer 1648, Renderer 1442, FlightStage 1385, MoonStage 1168, SpaceStage 1015.
- 16 stages, 19 bonus screens, 5 chapters, 73 test files plus 3 helpers, Python tests for 32-bit, render audit, project rules, big font.
- 111 classes are android-free; 52 of those do not depend on the game core (raw/07). Game is referenced by 33 classes.
- 274 speech keys per language (pt, en, es). The app loads only pt.

## 2. Proven problems (all verified)

| # | Problem | Where | Area |
|---|---|---|---|
| 1 | Any finger lift calls `stage.onUp`, clearing holds of the other finger (Taxi, Farm, City, Bottle, Boss, Space) | Game.java:1102 | controls |
| 2 | Second-finger moves are dropped | Game.java:1088 | controls |
| 3 | On foot RUN: any tap jumps (blocks the joystick plan) | Game.java:1043-1067 | controls |
| 4 | Answer buttons: gap 2.1 mm (Math, Numbers, Letters), 0 gap (English, Spanish), Pick cards 0.7 mm | bonus views | controls |
| 5 | `lines_en` and `lines_es` are never loaded (always "pt") | MainActivity.java:41 | learning |
| 6 | Checkpoints live only in a HashMap, lost when the app closes | RunGoals | progress |
| 7 | Math questions are PT only; NumbersBonus never asks ZERO; BossStage.FRUIT_ES unused | learning | learning |
| 8 | Helicopter shooting does not count for finishing the stage; needs two thumbs; 3 lost hearts restart the screen | FlightStage | gameplay |
| 9 | Taxi: the car cannot steer or hit anything; lights, animals and people stop it by themselves | TaxiStage.java:465-484, 599-616 | gameplay |
| 10 | Traffic light: after VAI the pair crosses alone for 3.2 s; the look taps only set flags | TrafficLightStage | gameplay |
| 11 | Dive: no combat, no boss, no ending; the shark is a background decoration | DiveStage.java:441-456 | gameplay |
| 12 | Bridge: static hazards, one tap only | BridgeStage.java:116-134 | gameplay |
| 13 | Drive has no jump input, yet a comment says logs are "jumped" | Drive.java:866, 1623 | gameplay |
| 14 | Jeep safari forces a crawl while the animal card shows | Drive | gameplay |
| 15 | Farm ride and City ride share the same controls and obstacle loop; Space and Moon are back to back and similar; Space duplicates Flight | stages | variety |
| 16 | `Drive.PLANE` and side-view `FlightStage` are two planes | Drive, FlightStage | duplication |
| 17 | Bonuses TEETH, SHOWER, HAIR are the same scrub mechanic; MATH, NUMBERS, ENGLISH, LETTERS are the same "hear and tap"; DRESS, CAR, BED, SLEEP are the same drag. Only about 8 of 19 bonuses speak EN or ES. WAKE and SLEEP are identical every day. SLEEP is mostly watching. | bonuses | variety |
| 18 | Game is a god object: 1842 lines, about 120 fields, 112 methods. StageViews and BonusViews use `instanceof` chains (caused the blank traffic stage). `Bonuses.create` silently falls back to TeethBonus. | architecture | design |
| 19 | G11k already copied and diverged HdCanvas and PixelFont | G11k | duplication |
| 20 | Release is signed with the debug key; no proguard-rules.pro; hidden stale `scripts/.t_flight.sh`; no test has a timeout; Chapter.java:100 has an always-true ternary | build | quality |
| 21 | Test gaps: MainActivity save/restore, GameView touch mapping, HUD layout across viewW 240-420, Renderers; nanoTime seed at BonusFlow.java:31; README says 95 tests (stale) | tests | quality |
| 22 | Brand name `FUSCA` / "FUSQUINHA" in code and strings (FineStage, Node, Stages.FINE_FUSCA, DevMenu) | content rule | content |

Not found: the word "Cybertruck" (checked with grep in `android/app/src` and `assets`; the owner's rule was already applied).

## 3. Speech bubbles (raw/03)

- VERIFIED: bubbles never block play. They are one queue, 1.1 to 1.7 s each. Only 2.9 s transition cards and the prank stop interrupt play.
- 274 keys: learning 28, story 107, flavor 111, system 28.
- RECOMMENDATION: remove or replace by icon or sound about 32 companion reactions and about 53 stage interjections; keep the 28 learning lines.
- HYPOTHESIS: 4 to 7 bubbles per minute (175 to 275 per full game).
- Boss lines (`bossSays`) and taxi passenger lines are hard coded and never spoken.

## 4. Per stage audit (nine fields each, in the raw files)

| Stage | Today | Recommendation | Size | Raw |
|---|---|---|---|---|
| Taxi | auto-stop driving, decoration traffic | replace driving (3 lanes, obstacles, coins, boost), keep passengers and words; or retire (NEEDS USER DECISION) | M-L | 08 |
| Traffic light | crossing is automatic | adapt: scan reveals cars, child walks the zebra | M | 08 |
| Dive | reef only, no combat | replace second half: sunken ship plus 3 phase shark boss with harpoon, no blood | L | 08 |
| Boat vs Dive (chapter 3) | two flappy taps in a row | merge? (NEEDS USER DECISION) | - | 08 |
| Bridge | static hazards | replace gameplay: moving and tilting planks, variable jump, checkpoints | M-L | 08 |
| Truck, jeep | steering only, no jump | adapt (jump or ramps, photo by tapping animals) | M each | 09 |
| Plane (Drive.PLANE) | duplicate of FlightStage | discard after checking `stagesOn` | M | 09 |
| Flight, helicopter | helicopter needs two thumbs | adapt (shooting counts, gentler hearts) | M each | 09 |
| Moto | two bikes | one bike, boy pilots, companion on back | M (L if baked per companion) | 09 |
| Bottle | carry stuff | adapt: carry toys in order | M | 10 |
| Monsters | shoot | adapt: match the called colour | M | 10 |
| Boss | one verb, 24 taps | replace combat: repeat a fruit recipe | L | 10 |
| Space | similar to Flight and Moon | adapt/trim: deliver crates to named planets | L | 10 |
| Moon | jump platformer | adapt: charge jump height | L | 10 |
| Farm ride | same as City | replace: match food to the animal | M | 10 |
| City ride | same as Farm | adapt: read the sign and pick a lane | L | 10 |
| Fine | punishment cutscene, PT only | replace: road-sign quiz | M | 10 |
| RUN on foot | any tap jumps | adapt: joystick plus stomp chain | M | 10 |

Bonuses (raw/11): nothing is recommended for removal. Extract small helpers `ChoiceRound`, `ScrubSpots`, `DragToSpot`; merge MATH with NUMBERS; fix gaps between buttons; give WAKE and SLEEP weekday variants.

## 5. Audit limits (honest)

- No emulator, build or test was run in this phase. Test names are proposals.
- Screenshots: agents opened only 2 to 4 images each. Visual judgement of most screens is not done.
- All durations come from code constants, not measured. Learning effects are HYPOTHESIS.
- The age band goal (teens and adults) is not written in the repository, only the 4-5 year old target.
