# TASK 2: Test inventory (G12K)

Scope: read-only audit. No code edited, no git, no build, no emulator, test suite not run.
Labels: **VERIFIED** = checked in file content during this audit; **HYPOTHESIS** = inferred, not executed.
Paths are relative to the repo root `tasks/active/G12Base/G12k/`.
Check counts are **static call sites** (`k.check(` or local `check(`), not executed assertions.

---

## (a) How tests run

**VERIFIED** `scripts/test.sh` (25 lines):
1. `cd` to repo root, `rm -rf build/test-classes`.
2. Compiles every file in `android/app/src/main/java/com/g12k/papai/*.java` **except** files that contain `import android.` and except names ending in `View.java` / `Views.java`, together with `tests/*.java`, with plain `javac` (no Android jar).
3. Runs 5 Python checks: `tools/test_32bit_rules.py`, `tools/test_render_audit.py`, `tools/test_big_font.py`, `tools/test_bia_original.py`, `tools/test_project_rules.py`.
4. Runs every `tests/*Test.java` as `java -cp build/test-classes com.g12k.papai.<Name>`. Exit status is 1 if any fails.
5. `scripts/build-apk.sh` line 10 calls `bash scripts/test.sh` (VERIFIED).

**StageKit / BonusKit helpers** (VERIFIED):
- `tests/BonusKit.java`: `check(ok, what)` collects PASS/FAIL lines; `finish(suite)` prints and `System.exit(1)` on failure. Sets `Bonus.autoHelp = true` in a static block. `contract(name, factory)` runs each bonus at widths 240, 320, 420 and seeds 1..5: upper case title, title fits, starts not done, idle child finishes within 150 s, progress never decreases.
- `tests/StageKit.java` (58 lines): `DT = 1/60`, `game(viewW)`, `idle(stage)` (no touch, up to `Stage.MAX_IDLE + 5` s), and `contract(name, factory)` which runs widths 240, 320, 420 and seeds 1..3. Checks: upper case title, starts at beginning, ends by itself when idle, progress in [0,1], coins never below 0.
- `tests/MapBot.java` is a scripted child for the map (not a test). `tests/DevLaunchTest.java` etc. are normal tests.

**Helper or non-runnable files in tests/** (VERIFIED): `BonusKit.java`, `StageKit.java`, `MapBot.java` (no `*Test` suffix, not run by test.sh).

**Android-importing files excluded from javac** (VERIFIED by grep on `^import android\.` in the src folder): 75 files. Plus 61 files named `*View.java` / `*Views.java` (of which 29 files have no android import but are excluded by name: e.g. `BonusViews.java`, `StageViews.java`, `StageView.java`, `BonusView.java`, `WeatherView.java`, `GameView.java`, `MapView.java`). Total excluded: 117 (the 75 import-android files already include most views).
- Rules files compiled: 109 (list via the same filter).
- Heuristic check (VERIFIED): searched code lines (not comment lines) of the 109 rules files for names of the 117 excluded classes. Only hits were in comments (`// the boy (see BoyArt.figure)`, `// see FoodArt`, `(BoyArt.PAJAMA)` in `BedBonus.java:52`). No code dependency found, so the rules set should compile. Not compiled (no build allowed): **HYPOTHESIS** it compiles.

**Tests that import no android but read android source text** (VERIFIED, they depend on cwd = repo root, which test.sh guarantees):
- `tests/DriveTest.java:18-19,92,191,420` reads `DriveRenderer.java` and `res/drawable-nodpi`.
- `tests/LanguageBonusTest.java:12,54` reads `WordArt.java`.
- `tests/LinesFilesTest.java:22,68` reads the android source folder and `assets/lines/lines_pt.properties`.
- `tests/TrafficLightArtTest.java:16-24` reads `TrafficLightArt.java`, `TrafficLightStageView.java`, `TrafficLightStage.java`.
- `tests/CarCounterTest.java:56` only a comment about `TrafficLightStageView.BUTTON_Y`.

**Scripts not in test.sh** (VERIFIED):
- `scripts/test_render.sh`: starts emulator, installs `dist/*-dev.apk`, runs `tools/test_apk_twins.py` and `tools/test_render_modes.py`. Emulator needed. Not called by test.sh or build-apk.sh.
- `scripts/.t_flight.sh` (hidden): a copy of test.sh that writes to `/tmp/tc_flight` and runs only `test_32bit_rules.py`, not the other 4 Python checks. Drift risk (VERIFIED).

---

## (b) Inventory

Counts: **k.check** = number of `k.check(` call sites. **bare ~N** = number of `check(` call sites using a local `check` helper (approximate, grep-based). Descriptions from the first doc line of each file (VERIFIED).

### b1. tests/*Test.java (73 files, all have `main`, all in package `com.g12k.papai`)

| # | Test | Covers (one phrase) | Checks |
|---|---|---|---|
| 1 | BedBonusTest | bed bonus: bonus contract, wake up, blanket, pillow, teddy | 32 k.check |
| 2 | BlinkTest | family never blinks together (over 60 s) | 1 (print + exit) |
| 3 | BoatStageTest | boat trip: boats, lanes, hits, chests, statue, bot vs idle | 31 |
| 4 | BossStageTest | final boss: throws, hold walk, 3 phases, announced attacks, idle | 41 |
| 5 | BottleStageTest | bottle climb: ladders, jumps, pillow power, ending | 71 |
| 6 | BridgeStageTest | rope bridge: cracked planks, falls, rescue, coins | 41 |
| 7 | BridgeTapsTest | tap hit areas of fish and gulls on the bridge | 10 |
| 8 | CarCounterTest | counting cars by tapping, order, each car once | 14 |
| 9 | CarPuzzleBonusTest | car puzzle bonus: snap pieces, wrong drops, finale | 29 |
| 10 | ChapterTest | 5 phases: same story order, boss last, next button | ~11 bare |
| 11 | CheckpointRulesTest | checkpoint flags at 1/3 and 2/3, restart from last | 18 |
| 12 | CityRideStageTest | city ride: 5 vehicles, ramps, obstacles, bot vs idle | 32 |
| 13 | ClearCardTest | clear card timeline, auto end at most 6 s, tap skips | 12 |
| 14 | CountTapsTest | counting by touch, order, no duplicates | 12 |
| 15 | DevLaunchTest | launch spec of automated screen checks, opens the screen | ~19 bare |
| 16 | DiveStageTest | coral reef dive: swim, jellyfish, ink, turtle ride, bot | 44 |
| 17 | DressBonusTest | dress bonus: contract plus rules | 32 |
| 18 | DriveTest | drive: traffic, lanes, hazards, goals, jungle animals, idle child, source text of DriveRenderer | ~55 bare |
| 19 | ExitTest | exit option: chip, confirm, frozen game, back button, SAIR routes | ~41 bare |
| 20 | FarmRideStageTest | farm ride: vehicles, hits, pickups, gate, bot vs idle | 55 |
| 21 | FeedPetsBonusTest | feed the dog: bag, bottle, dog eats, cat drinks | 28 |
| 22 | FineBeatsTest | tap beats of the fine cutscene: hits, hint, assist | 15 |
| 23 | FineStageTest | fine cutscene: steps in order, taps speed up, coins safe | 24 |
| 24 | FlightStageTest | plane and helicopter: controls, sky band, hits, zones, two-thumb regression comment at line 82 | 111 |
| 25 | GameTest | game state machine (modes, phases, map, stage start), largest test; touch checks are in TouchTrackerTest | ~146 bare |
| 26 | HairBonusTest | comb the hair: contract, tufts, comb | 13 |
| 27 | HdDetailTest | 32 bit look: pixels per game pixel (Game.detail), HdChoice twin | ~13 bare |
| 28 | LandmarksTest | landmark rules | ~6 bare |
| 29 | LanguageBonusTest | EN and ES bonus: word bank, rounds, voice, targets; reads WordArt.java | 21 |
| 30 | LettersBonusTest | letters bonus: pops and rounds | 56 |
| 31 | LetterSetTest | letters of a run: any order, checkpoint keeps the mask, word once | 13 |
| 32 | LetterTraceTest | letter shapes and finger tracing | 18 |
| 33 | LevelResultTest | stars of the clear card (finish, coins, hits, word) | 18 |
| 34 | LineCatalogTest | line catalog: parsing, placeholders, PT fallback, keys | ~36 bare |
| 35 | LinesFilesTest | lines files: keys match, letters in pixel font; reads lines_pt.properties and source | ~21 bare |
| 36 | LivesRulesTest | hearts: 3, one hit costs one, blink protects, pickups heal | 17 |
| 37 | MapFlowTest | map flow: title, picker, map, node play, replay, save reopen (copies flags array), idle whole game, every bonus kind shows over 2 games | 47 |
| 38 | MapStateTest | unlock order, flags, replays, chapter complete, save and restore (pure MapState), layout | ~55 bare |
| 39 | MathBonusTest | math bonus: count, add, take away, 5 levels | 55 |
| 40 | MealBonusTest | breakfast, lunch, dinner bonus | 45 |
| 41 | MemoryBonusTest | memory pairs, peek, reward | 15 |
| 42 | MonsterStageTest | monster hunt: taps, big monsters, stolen coins, waves | 20 |
| 43 | MoonStageTest | Moon: landing, low gravity jumps, craters, meteors, countdown | 76 |
| 44 | NumbersBonusTest | numbers bonus | 44 |
| 45 | PhotoCounterLayoutTest | regression: safari photo counter never under the exit chip | 2 |
| 46 | PlaceThemeTest | place faded out before next one shows (540 px spacing) | ~15 bare |
| 47 | PopBonusTest | pop the letter or word: prompt, pops, cannon, pools | 25 |
| 48 | PopFieldTest | floating targets: lanes, answer always there, no duplicates | 12 |
| 49 | PopShooterTest | cannon: cooldown, ammo, 3 shot kinds, foam | 19 |
| 50 | PopTargetRulesTest | learning rounds: chapters, prompts, judging, seeds, Words | 20 |
| 51 | PranksTest | trio pranks: beats, variety, spacing, skippable | ~19 bare |
| 52 | RunGoalsTest | run goals and rewards | 51 |
| 53 | SceneThemeTest | backdrop: windows do not blink, scenery per stage | ~18 bare |
| 54 | SecretKeysTest | word keys: one flag per node and phase, saved as number per phase | 11 |
| 55 | SecretPadTest | secret pad (keys) entry rules | 50 |
| 56 | ShowerBonusTest | shower: foam, rinse, spots | 17 |
| 57 | SkateRideTest | Pedro's skate ride: pickup, ollie, grind, idle child | ~53 bare |
| 58 | SleepBonusTest | good night: order of steps, drops, progress cap | 43 |
| 59 | SpaceStageTest | space trip: steering, shots, meteors, planets, bot | 40 |
| 60 | StageJourneyTest | sweep of stages over a journey (checkSweep) | 7 |
| 61 | TapTargetsTest | drifting tap targets: motion, hit test, pop timer | 12 |
| 62 | TaxiStageTest | taxi: driving, pickup and drop zones, bot vs idle | 61 |
| 63 | TeethBonusTest | brush teeth bonus and random pick of screens (Bonuses.pick) | 16 |
| 64 | TouchTrackerTest | multi-touch: primary finger, lift, move, cancel | 23 |
| 65 | ToyTidyTest | toys into box, cat spot cooldown | 13 |
| 66 | TrafficLightArtTest | crossing art uses Pix only; reads source files | 7 |
| 67 | TrafficLightStageTest | crossing: light cycle, green window, idle and bot | 44 |
| 68 | TrailPlannerTest | coin trails over obstacles and letters; 60 random level seeds; real levels (nanoTime seeded, see e) | 20 |
| 69 | VoiceProfileTest | 9 voices differ, pitch playable, deterministic voice choice | ~30 bare |
| 70 | WakeBonusTest | wake up bonus: steps, taps, words | 41 |
| 71 | WakeFriendsTest | morning friends: birds, sun, clock, joys | 11 |
| 72 | WeatherTest | weather: sections and cycle (seeded Random(42)) | ~11 bare |
| 73 | WordPickerTest | word of each phase: ESCOLA first, font letters | 10 |

Totals (approximate): k.check = **1,666** sites in tests/*.java (VERIFIED by grep); bare check ~**549** in 17 files; plus 1 print-based (BlinkTest). Roughly **2,200** static check sites.

**README mismatch** (VERIFIED): `README.md:95` says "Rule tests: 95 checks, all passing". Static count is about 2,200. The README number is stale.

### b2. tools/test_*.py (9 files)

| Python test | In test.sh? | Covers | Checks |
|---|---|---|---|
| test_32bit_rules.py | yes | every sprite has a 2x and 4x twin, big text on 8x atlas, keep.xml keeps twins, no bitmap calls bypass HdCanvas (grep on Renderer.java, PixelFont.java) | one pass, error list (per sprite) |
| test_render_audit.py | yes | render_audit tells 16 bit pixel look from 32 bit smooth look on synthetic screens; splash detection | 13 check() calls (VERIFIED) |
| test_big_font.py | yes | 32 bit big font: outline on all sides, counters of 3 and 2 open, glyphs at scale 3, 4, 8 | 3 error classes, loop over glyphs |
| test_bia_original.py | yes | Bia palette far from old superhero costume, 16 and 32 bit sprites | 3 check() + 1 assert |
| test_project_rules.py | yes | every Stages.java stage has a view, app_name official (main and dev), title official; dev launch waits for surface width | 3 rules + self test |
| test_apk_twins.py | no (test_render.sh) | APK has all sprite pictures (count only, shrinker renames) | 1 |
| test_hd_art.py | **no** | hd_art sprites: alpha, silhouette cover and extra, colours | 8 asserts |
| test_hd_upscale.py | **no** | hd_upscale: square pixel, outline closed, dir round trip, all generated sprites | 17 asserts in 5 functions |
| test_render_modes.py | no (test_render.sh, needs emulator) | every screen (44 specs: 5 + 19 bonus + 16 stage + 3 drive + skate) in 16 and 32 bit, on device | 44 x 2 = 88 screen checks. Without device prints SKIP and returns 0 (VERIFIED lines 68-71) |

Note: `test_hd_art.py` and `test_hd_upscale.py` have "Run:" headers and are not in test.sh (VERIFIED by grep of all references in repo).

Dependencies (VERIFIED imports): test_32bit_rules, test_big_font, test_hd_art, test_hd_upscale, test_render_audit, test_render_modes, render_audit use **Pillow (PIL)**. test.sh does not check for PIL. README mentions Pillow only for gen_assets (README line 74). HYPOTHESIS: a machine without Pillow fails test.sh at step 3.

---

## (c) Coverage by area

Status: **covered** = rule-level tests exist for the whole area; **partial** = some parts tested; **missing** = no test.

| Area | Status | Evidence |
|---|---|---|
| Unit rules of each stage | covered | All 15 stage classes in `Stages.create` (Flight, Helicopter via FlightStage, Taxi, Bottle, Boss, Monster, Bridge, Fine, FineFusca via FineStage, FarmRide, CityRide, Boat, Dive, Space, Moon, TrafficLight) have a `*StageTest` (VERIFIED `Stages.java`, tests list). |
| Bonuses (19 kinds, 16 classes) | covered | All 16 bonus classes (Bed, Shower, Hair, Dress, Meal, Wake, Sleep, FeedPets, Language, Memory, CarPuzzle, Math, Numbers, Letters, Pop, Teeth) have tests; Bonuses.create maps 19 kinds (VERIFIED `Bonuses.java:30-48`). Contract used by 16 test files. |
| Movement / physics | partial | Per stage (Flight, Taxi, Moon jumps, Drive, Skate). No shared physics unit tests; Drive physics tested with `Drive` class (DriveTest) only partly, most DriveTest checks are grep of DriveRenderer source (VERIFIED). |
| Collisions | partial | Per stage hit checks (Flight, Lives, Bottle, Bridge, City, Farm, Taxi, Monster). No general collision/hit-box test; `TapTargets` and `BridgeTaps` cover tap hit tests. |
| Progression between nodes / chapters (map) | covered | MapStateTest (unlock order, complete), MapFlowTest (flow, replay, two full games via MapBot), ChapterTest (5 phases), StageJourneyTest. |
| Save and restore: MainActivity prefs | **missing** | `MainActivity.java:44-61` reads and `:102-110` writes SharedPreferences (KEY_FLAGS, KEY_DOORS, KEY_WORDS, KEY_COINS, KEY_CHAPTER, KEY_BEST, KEY_HD, KEY_MUTED). No test touches MainActivity (0 references, VERIFIED). |
| Save and restore: MapState / Game model | partial | MapStateTest.saveAndRestore (line 93-102) and SecretKeysTest test pure rules. MapFlowTest.progressIsSavedAndComesBack (line 245-262) copies `flags` array into a new Game, not the prefs path. Secret doors, hd, muted, bestChapter not round-tripped. |
| Learning content (Words, WordPicker, lines files) | covered | WordPickerTest, PopTargetRulesTest (Words), LineCatalogTest, LinesFilesTest (keys and properties text), LanguageBonusTest. Weak point: LinesFilesTest and LanguageBonusTest parse source text. |
| Controls at different resolutions (viewW 240..420) | partial | Stage and bonus contracts run widths 240, 320, 420 (StageKit.java, BonusKit.java). Views (GameView, MapView, ExitView, HUD layout) have no tests. Only PhotoCounterLayoutTest and DevLaunchTest touch layout. Widths between 240 and 420 are not tested (VERIFIED list of widths used). |
| Touch handling (TouchTracker) | partial | TouchTrackerTest (23 checks), including game-level checks at TouchTrackerTest.java:59-64 (VERIFIED). `GameView.onTouchEvent` (GameView.java:130-146: DOWN, POINTER_DOWN, MOVE over all pointers, UP, POINTER_UP, CANCEL) is not tested. |
| Rendering 16 / 32 bit (render audit) | partial | Covered by py checks in test.sh (test_32bit_rules, test_render_audit, test_big_font, test_bia_original) and HdDetailTest (HdChoice). On-screen rendering only in test_render_modes.py (emulator), not run by test.sh. |
| Regression tests (project rules) | partial | Only `PhotoCounterLayoutTest` names a bug (line 3). `test_project_rules.py` covers 3 rules with comments "(bug: ...)". `FlightStageTest.java:82` names a bug in a comment. No rule enforces a test per bug fix (the user's memory rule "every bug gets a test" is not enforced in the repo, VERIFIED no check script). |
| Idle child finishing every stage | covered | StageKit.contract for 14 stage tests (Boat, Boss, Bottle, Bridge, CityRide, Dive, FarmRide, Fine, Flight, Monster, Moon, Space, Taxi, TrafficLight), BonusKit.contract for 16 bonus tests, DriveTest.idleChildFinishesBothRoads (line 272), SkateRideTest.idleChildFinishes (line 215), MapFlowTest.idleChildFinishesTheWholeGameThroughTheMap (line 262). |

---

## (d) Android-dependent classes with NO automated test

Scope: 75 files import `android.*` (VERIFIED), 23,444 lines total.
- Views, renderers, activity, GameView and similar: 43 files, 13,511 lines.
- Art (pixel art data and draw code): 26 files, 9,206 lines.
- Other (Sounds, Voice, PixelFont, Pix, HdCanvas, AssetLineSource, Renderer, etc.): 6 files, 727 lines.

No Java test references any of them (`grep -w` in tests/*.java returns 0 except as comments or as source-text reads, VERIFIED). The only automated checks of these files are:
- text greps by Python and Java tests (listed below), and
- the emulator script `test_render_modes.py` (not in test.sh).

Largest without any test (lines):
- `DriveRenderer.java` 1648 (DriveTest reads it as text, lines 92, 191, 420)
- `Renderer.java` 1442 (no test; test_32bit_rules.py greps it as text)
- `CarPuzzleBonusView.java` 689, `CityRideArt.java` 611, `FamilyArt.java` 596, `LandmarkArt.java` 575, `FeedPetsBonusView.java` 528, `WakeBonusView.java` 521, `WordArt.java` 513 (LanguageBonusTest reads as text), `TaxiArt.java` 505, `FlightStageView.java` 499, `BedBonusView.java` 450, `MealBonusView.java` 449, `TeethBonusView.java` 448, `TrafficLightArt.java` 447 (text test), `FarmRideArt.java` 445, `SpaceArt.java` 443, `SleepBonusView.java` 435, `MoonArt.java` 430, `MoonStageView.java` 424, `DiveArt.java` 409, `BoatArt.java` 404, `PlaceArt.java` 396, `TaxiStageView.java` 391, `ScenicArt.java` 388, `MapArt.java` 383, `BoyArt.java` 370
- `MapView.java` 308 (map node hit tests and layout), `GameView.java` 282 (touch to TouchTracker), `MainActivity.java` 150 (prefs, dev intent), `Sounds.java` 127, `Voice.java` 109 (voice asset name mapping), `ExitView.java` 52, `ClearCardView.java` 85, `PrankView.java` 86, `WeatherView.java` 90, `HdCanvas.java` 84, `AssetLineSource.java` 29

Rules-side classes with **no direct reference** in any test (VERIFIED `grep -w`; may be covered indirectly, HYPOTHESIS): `BonusFlow.java` (224 lines, bonus pick and history, used by Game), `Level.java` (163, harder() extra obstacles), `Transition.java` (84), `Powers.java` (36), `Decor.java` (13). `FileLineSource.java` only through LineCatalog (indirect).

---

## (e) Flaky or seed-dependent tests

Grep results (VERIFIED):
- `System.nanoTime`, `currentTimeMillis`, `Math.random`, `Thread`, `sleep`: **none in tests/*.java**.
- `new Random(` in tests: all have explicit seeds (CarCounter 2/3/4, Drive 7, Landmarks 7, PopField 1..4, PopShooter 1, ToyTidy 5, TrafficLightStage 1/2/5, TrailPlanner seed*31, WakeFriends 3/4, Weather 42, StageJourney, TrailPlanner levelSeed).
- `tools/test_render_audit.py` uses `random.Random(1)` and `Random(2)` (seeded). `tools/gen_assets.py` `random.seed(7)` is set only inside `build_sounds()` (line 1576); the unseeded `random.uniform` at line 1458 is in `tone()` used for sounds, not called by the tests (VERIFIED by function names).

Game code used by tests:
1. **BonusFlow.java:31** `Random rnd = new Random(System.nanoTime());` (VERIFIED). Consumers (VERIFIED): `Game.java:291-292` (weather and tripSeed in the reset path, method starts at line 222), `Game.java:423` (MapState seed), `Game.java:769` (stage seed), `Game.java:1709` (course), `Level.java:100` (harder), `RunGoals.java:93`, `BonusFlow.java:120,130,138,159`.
   - Tests that call `new Game()` then `reset()` or map code **without** reseeding `g.bonuses.rnd`:
     - `TrailPlannerTest.realLevels(k, -1)` (line 16) and `realLevelsCounts` (lines 196-199 call `g.reset()` without seed). Checks: `total > 0`, `tooMany == 0`, `arcsOverPuddle > 50`. Result depends on the clock. **HYPOTHESIS**: low to moderate flake risk on the thresholds (`arcsOverPuddle > 50`, `tooMany == 0`).
     - `MapFlowTest` line 294 "every bonus kind shows over two full games" (`missing.isEmpty()`): MapFlowTest never sets `bonuses.rnd` (grep VERIFIED), so the random pick is clock seeded. **HYPOTHESIS**: may flake if the picker does not always reach every kind in two games; not run.
     - Tests that do seed (StageJourneyTest line 22, TrailPlannerTest line 158 when levelSeed >= 0) are deterministic.
2. `FlightStage.java:142` `new Random()` (unseeded) is re-seeded in the constructor (`trnd.setSeed(seed ^ 0x7A12F3L)`, lines 176, 752). **VERIFIED not flaky**.
3. `Game.java:196` `Random rnd = new Random(3)` fixed. `Stage.java:31`, `Bonus.java:35`, `Weather.java:40`, `IdleAnimPicker.java:17`, `TrailPlanner.java:123`, `PopTargetRules.java:63`, `Drive.java:317,490` take seeds from callers. **VERIFIED**.
4. `tools/test_render_modes.py` uses `time.sleep` (line 48) and needs a real emulator. Timing-dependent by design. Not in test.sh.

Other risk (VERIFIED): `DriveTest`, `LanguageBonusTest`, `LinesFilesTest`, `TrafficLightArtTest` and `test_32bit_rules.py` depend on the current working directory being the repo root. test.sh sets it, but running a single test by hand from another folder fails.

---

## (f) Prioritized missing tests (max 12)

1. **MainActivity SharedPreferences round trip** (MainActivity.java:44-61 and 102-110). Save and load of flags, doors, words, coins, chapter, best, HD, muted. Reason: this is the only persistence of child progress and has no test. Needs a pure snapshot class or Robolectric (HYPOTHESIS: Robolectric not present in the repo).
2. **Inject the RNG into BonusFlow** (BonusFlow.java:31 uses nanoTime) and make TrailPlannerTest.realLevels(-1) and MapFlowTest:294 use a fixed seed. Reason: the current tests depend on the clock; a fixed seed makes failures reproducible.
3. **GameView.onTouchEvent mapping** (GameView.java:130-146) into a pure mapper, with tests for POINTER_UP index, MOVE over all pointers, and CANCEL. Reason: touch is the only input a 4-year-old has; TouchTracker is tested but not the real event feed.
4. **HUD and button layout at viewW 240, 320, 420 and between** (GameView, MapView, ExitView, WeatherView). Reason: the stage and bonus contracts test widths, but the on-screen controls and chip positions are not tested (PhotoCounterLayoutTest was a real bug in this area).
5. **MapView hit test and node layout** (MapView.java, 308 lines, 0 tests). Reason: a child taps the map to walk; the rules (MapWalker, MapLayout) are tested but the view's hit rect is not.
6. **Renderer.java and DriveRenderer.java draw code** (1442 + 1648 lines, no Java test, only text greps). Reason: largest untested code. At least a test that every drawn bonus or stage kind has a draw path (similar to TrafficLightArtTest), replacing grep on text.
7. **test_render_modes.py must fail, not SKIP, when called from test_render.sh** (lines 68-71 return 0 when no device). Reason: a missing emulator makes the render gate pass silently.
8. **Add test_hd_art.py and test_hd_upscale.py to scripts/test.sh** (they are not run anywhere, VERIFIED). Reason: asset pipeline checks (25 asserts) are not gated.
9. **Direct test of BonusFlow pick rules**: no repeat in a morning, history across replays, unseen first (BonusFlow.java lines 120-160). Reason: only indirect via MapFlowTest and TeethBonusTest.
10. **Level.harder() extra obstacles per phase** (Level.java:97-110): direct test of counts by phase and no obstacle on the crossing. Reason: currently only indirect through TrailPlanner sweep (comment in TrailPlannerTest line 15).
11. **Voice.java and Sounds.java asset name mapping**: test that each voice and sound name exists as a file in res or assets. Reason: a wrong name is silent at runtime; VoiceProfileTest covers pitch, not file names.
12. **Transition.java and Powers.java** (84 and 36 lines, no direct test). Reason: screen transitions and power-ups are child-visible; no test names them.

---

## Limits of this audit (VERIFIED)
- Nothing was compiled or run. Counts are static. Flake statements are HYPOTHESIS until someone runs the suite with a fixed clock.
- The "rules compile" claim is a text heuristic (comments excluded). A real `javac` run is needed to confirm.
- Test-side coverage judged from doc comments, check labels and grep; not from line coverage.
