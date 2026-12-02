# 01 Inventory: G12k (Papai Vai Me Levar à Escola)

Scope: read-only inventory on 2026-12-01. No git, no builds, no emulator, no code edits.
Evidence tags: **VERIFIED** = read in the file; **HYPOTHESIS** = inferred from class name, file name or pattern only.
Base path for the Java sources: `android/app/src/main/java/com/g12k/papai/` (abbreviated `papai/` below).

---

## (a) Directory structure (2 levels)

| Path | What it is | Evidence |
|---|---|---|
| `android/` | Gradle project (`build.gradle`, `settings.gradle`, `gradlew`, `gradle/`, `gradle.properties`) | VERIFIED (ls) |
| `android/app/` | The only Gradle module: `build.gradle`, `src/`, `build/` (Gradle output) | VERIFIED (ls) |
| `android/app/src/main/java/com/g12k/papai/` | All game code: 186 `.java` files, one package | VERIFIED (find + wc) |
| `android/app/src/main/assets/lines/` | Text lines per language: `lines_en.properties`, `lines_es.properties`, `lines_pt.properties` | VERIFIED (ls) |
| `android/app/src/main/res/` | Android resources: 567 files, 531 of them PNG; mipmap-*, drawable-nodpi, raw, values | VERIFIED (find) |
| `android/app/src/dev/res/` | Resources of the `dev` flavor only (launcher icon of the dev build) | VERIFIED (ls) |
| `tests/` | 76 `.java` files: 73 `*Test.java` plus 3 helpers (`BonusKit.java`, `StageKit.java`, `MapBot.java`); run on a plain JVM by `scripts/test.sh` | VERIFIED (find, scripts/test.sh) |
| `scripts/` | Shell entry points: build, send, test, emulator checks (see g) | VERIFIED (ls) |
| `tools/` | Python asset generators, render checks, and their self tests, plus `send-apk.mjs` (see g) | VERIFIED (ls) |
| `docs/` | Design and how-to docs, research notes, Play Store review dumps, `audit/raw/` (empty before this file) | VERIFIED (ls) |
| `dist/` | Built APKs: `papai-escola-v4.3.apk` to `v5.0.apk`, plus `-dev` variants; `dist/preview/` (`render/`, `sheet.png`) | VERIFIED (ls) |
| `build/` | `build/test-classes/`: output of `scripts/test.sh` (javac) | VERIFIED (ls) |
| repo root | `README.md`, `ROADMAP.md` (updated 2026-11-30), `analiseDeMercado.md` (463 lines, original brief and market analysis) | VERIFIED (ls, head) |

---

## (b) Tech stack

Facts from `android/app/build.gradle` and `scripts/build-apk.sh`.

| Item | Value | Evidence |
|---|---|---|
| Namespace / applicationId | `com.g12k.papai` / `com.g12k.papaiescola` (dev adds `.dev`) | VERIFIED build.gradle |
| compileSdk / targetSdk / minSdk | 36 / 36 / 21 | VERIFIED build.gradle |
| Java source/target | 17 (`VERSION_17`) | VERIFIED build.gradle `compileOptions` |
| versionCode / versionName | 13 / `5.0` (dev adds `-dev`) | VERIFIED build.gradle |
| Flavors | Dimension `edition`: `full` (the child's game) and `dev` (same game plus the validation menu, `applicationIdSuffix '.dev'`, `versionNameSuffix '-dev'`) | VERIFIED build.gradle; comment in file |
| Shrinker | `minifyEnabled true`, `shrinkResources true`, `proguard-android-optimize.txt`. No project `proguard-rules.pro` exists (`find android/app -maxdepth 1` shows only `build.gradle`, `build`) | VERIFIED build.gradle, find |
| Signing | Release build signed with `signingConfigs.debug` (intentional, comment in file: sideload over old versions) | VERIFIED build.gradle |
| Lint | `abortOnError false` | VERIFIED build.gradle |
| Dependencies | No `dependencies {}` block in `app/build.gradle`: the app has no declared library dependencies | VERIFIED (full file read) |
| Assets | `assets/lines/*.properties` (3 languages) and `res/` PNG sprites (531) | VERIFIED |
| Build pipeline | `scripts/build-apk.sh`: check `ANDROID_HOME`, `python3 tools/gen_assets.py`, `python3 tools/gen_hd.py`, `bash scripts/test.sh`, then `gradlew assembleFullRelease assembleDevRelease`, copy to `dist/papai-escola-v<ver>.apk` and `-dev.apk` | VERIFIED build-apk.sh |
| Art generation | `tools/gen_assets.py` (1676 lines): "generates every asset of the game: pixel art sprites (PNG), the pixel font". It merges sprite sets from `jungle_art.py`, `road_art.py`, `skate_art.py` (their docstrings say "merged by gen_assets") | VERIFIED gen_assets.py docstring, road_art.py, jungle_art.py, skate_art.py docstrings |
| HD pass | `tools/gen_hd.py` (61 lines): writes `<name>_hd4.png` (exactly 4x, the 2x twin smoothed once more). 32-bit look helpers: `hd_art.py` (hand-tuned SNES-style sprites), `hd_upscale.py` (pixel-aware 2x upscaler), `big_font.py` (32-bit big font atlas) | VERIFIED docstrings |
| Tests | `scripts/test.sh`: javac on every rules file (those without `import android.`, and not `*View.java` or `*Views.java`) plus `tests/*.java`; runs 5 python checks and every `tests/*Test.java` on the JVM | VERIFIED scripts/test.sh |

---

## (c) Java classes grouped by role (186 files)

Role is from the class javadoc where it exists (VERIFIED). Rows marked HYPOTHESIS are by class name only. "Pure" means the file has no `import android.` line (VERIFIED with grep: 111 pure, 75 Android).

| Group | Classes | Notes |
|---|---|---|
| Flow and state (journey, phases, run state) | Game, Level, LevelResult, Chapter, Node, NodeKind, BonusFlow, Transition, Exit, ExitView, RunGoals, RunTally, ClearCard, LivesRules, CheckpointRules | Game = "All the rules of the side scrolling part" (VERIFIED). Chapter = 5 phases (VERIFIED). |
| Chapter map | MapState, MapLayout, MapWalker, MapIdle, MapView, MapArt, SecretPad, SecretDoors, SecretKeys | MapState/MapView/MapWalker/MapIdle javadoc VERIFIED. SecretDoors/SecretKeys are persisted (see Persistence). |
| Stage registry and base | Stage, Stages | Stages = constants and factory `create()`; Stage = base class (VERIFIED) |
| Stage classes (rules and logic) | FlightStage, TaxiStage, BottleStage, BossStage, MonsterStage, BridgeStage, FineStage, FarmRideStage, CityRideStage, BoatStage, DiveStage, SpaceStage, MoonStage, TrafficLightStage | Each has a javadoc (VERIFIED, see e). Helicopter is `FlightStage(…, true)` (VERIFIED Stages.java). |
| Stage views (Android drawing) | StageView, StageViews, FlightStageView, TaxiStageView, BottleStageView, BossStageView, MonsterStageView, BridgeStageView, FineStageView, FarmRideStageView, CityRideStageView, BoatStageView, DiveStageView, SpaceStageView, MoonStageView, TrafficLightStageView | Pairs one view per stage (name pattern VERIFIED; `test_project_rules.py` checks "every stage has a view", VERIFIED in test.sh comment) |
| Stage art and stage helpers | BottleStageArt, BottleArt, BottlePenalty, BossArt, BoatArt, BridgeArt, CityRideArt, DiveArt, FarmRideArt, FineArt, FlightArt, MonsterArt, MoonArt, SpaceArt, TaxiArt, TrafficLightArt, ScenicArt, TrafficLightRules, TrafficLightLife, TrafficLightTraffic, TrailPlanner, FineBeats, BridgeTaps | *Art = drawing with Pix or Canvas (name pattern, HYPOTHESIS for TaxiArt, FlightArt, MonsterArt, SpaceArt, BottleArt, BossArt, BridgeArt, DiveArt, FarmRideArt, FineArt, MoonArt; VERIFIED for CityRideArt, FamilyArt, LandmarkArt, WordArt, TargetArt docstrings). ScenicArt VERIFIED javadoc (shared scenery). TrafficLight* VERIFIED javadoc (no Android). FineBeats, BridgeTaps, TrailPlanner VERIFIED javadoc. |
| Drive and skate (road and vehicles) | Drive, DriveRenderer, SkateRide, SkateView | Drive = pseudo-3D vehicle courses (VERIFIED); DriveRenderer = projection drawing (VERIFIED); SkateRide = Pedro's skate ride (VERIFIED); SkateView = its drawing (VERIFIED) |
| Bonus registry and base | Bonus, Bonuses | Bonus = base class (VERIFIED); Bonuses = constants, `create()`, `pick()` (VERIFIED) |
| Bonus screens (logic) | BedBonus, ShowerBonus, HairBonus, DressBonus, MealBonus, TeethBonus, WakeBonus, SleepBonus, FeedPetsBonus, LanguageBonus, MemoryBonus, CarPuzzleBonus, MathBonus, NumbersBonus, LettersBonus, PopBonus | 16 classes, 19 kinds (MealBonus serves BREAKFAST, LUNCH, DINNER; LanguageBonus serves "en" and "es"). Javadoc VERIFIED for all 16. |
| Bonus views (Android drawing) | BonusView, BonusViews, BedBonusView, ShowerBonusView, HairBonusView, DressBonusView, MealBonusView, TeethBonusView, WakeBonusView, SleepBonusView, FeedPetsBonusView, LanguageBonusView, MemoryBonusView, CarPuzzleBonusView, MathBonusView, NumbersBonusView, LettersBonusView, PopBonusView | 16 views plus interface and registry (VERIFIED names; CarPuzzleBonusView, FeedPetsBonusView, WakeBonusView javadoc VERIFIED) |
| Bonus helpers (rules and pure data) | LetterSet, LetterTrace, LetterShapes, Words, WordPicker, CountTaps, ToyTidy, TouchTracker, TapTargets, TapSpot, CarCounter, PopShooter, PopTarget, PopTargetRules, PopField, PhotoCounterLayout | Javadoc VERIFIED for LetterSet, Words, WordPicker, CountTaps, ToyTidy, TouchTracker, TapTargets, PopShooter, PopTarget, PopTargetRules, PopField, CarCounter, LetterTrace. TapSpot, LetterShapes, PhotoCounterLayout: no javadoc, HYPOTHESIS. |
| Bonus art (sprites and pictures) | WordArt, TargetArt, BoyArt, FoodArt, FamilyArt, WildlifeArt | Javadoc VERIFIED (drawn with Pix) |
| Map, places and scenery | MapArt, LandmarkArt, Landmarks, PlaceArt, PlaceTheme, SceneTheme, Weather, WeatherView, WindowLights | Javadoc VERIFIED for LandmarkArt, Landmarks, PlaceArt, PlaceTheme, SceneTheme, Weather, WindowLights, MapArt. WeatherView: "The view draws it with WeatherView" (Weather.java, VERIFIED). |
| Rendering (canvas, pixel kit, 16/32 bit) | Renderer, GameView, RunExtrasView, ClearCardView, ExitView, HdCanvas, HdChoice, Pix, PixelFont, FontOrder, Fx | Renderer: `draw`, `backdrop`, `passage`, `bonusScreen` methods, used by `GameView` (VERIFIED). HdCanvas = 32 bit look (VERIFIED). HdChoice = pure rule picking the 1x, 2x or 4x sprite twin by magnification (VERIFIED). Pix = drawing kit (VERIFIED). PixelFont (VERIFIED class). Fx: no javadoc, HYPOTHESIS. FontOrder: no javadoc, HYPOTHESIS. |
| Characters, idle and companions | Companion, Companions, Thing, Blink, IdleAnim, IdleAnimPicker, WakeFriends, Powers, Decor, CharacterTalk | IdleAnimPicker VERIFIED javadoc. CharacterTalk VERIFIED javadoc. Companion, Companions, Thing, Blink, Decor, Powers, WakeFriends: no javadoc, HYPOTHESIS. |
| Pranks (side feature) | Pranks, PrankKind, PrankArt, PrankView | Pranks = "The trio's harmless pranks" (VERIFIED); PrankKind = enum (VERIFIED) |
| Audio, voice and text | Sounds, Speech, Voice, VoicePicker, VoiceProfile, Lines, LineCatalog, LineSource, AssetLineSource, FileLineSource | Voice = phone TTS (VERIFIED javadoc). Speech is pure (no Android import). Lines = the one LineCatalog (VERIFIED). |
| Persistence and app entry | MainActivity | Stores prefs in `getSharedPreferences("papai")`: keys `muted`, `hd`, `best_chapter`, `chapter`, `coins`, `map_flags_<n>`, `secret_doors_<n>`, `secret_words_<n>` (VERIFIED MainActivity.java lines 16-20, 44-132) |
| Dev validation build | DevMenu, DevLaunch | DevMenu = validation menu of the `-dev` build, DevLaunch = launch extras for automated checks (VERIFIED javadoc) |

---

## (d) 25 largest Java files (wc -l)

| # | Lines | File | What it does |
|---|---|---|---|
| 1 | 2106 | Drive.java | Vehicle courses in retro pseudo 3D: TRUCK, PLANE (VERIFIED javadoc) |
| 2 | 1842 | Game.java | All rules of the side scrolling part; hand-over to Drive (VERIFIED) |
| 3 | 1648 | DriveRenderer.java | Projects and draws the vehicle course segments (VERIFIED) |
| 4 | 1442 | Renderer.java | Main canvas renderer: sky, backdrop, passage, bonus screens (VERIFIED methods) |
| 5 | 1385 | FlightStage.java | Flight and helicopter stage over cities and beaches (VERIFIED) |
| 6 | 1168 | MoonStage.java | Moon stage: rocket landing, astronaut run (VERIFIED) |
| 7 | 1015 | SpaceStage.java | Space trip past the Moon and planets (VERIFIED) |
| 8 | 793 | BottleStage.java | Bottle climb for the milk bottle (VERIFIED) |
| 9 | 747 | BossStage.java | Final boss DOUTOR PARAFUSO at the school gate (VERIFIED) |
| 10 | 689 | CarPuzzleBonusView.java | Garage view for the car-build bonus (VERIFIED) |
| 11 | 689 | BoatStage.java | Boat flappy-style stage on the sea (VERIFIED) |
| 12 | 643 | TaxiStage.java | Taxi driver stage on a city road (VERIFIED) |
| 13 | 611 | CityRideArt.java | Drawing of the city ride vehicles and obstacles (VERIFIED docstring) |
| 14 | 596 | FamilyArt.java | Drawing of the family standing (VERIFIED docstring) |
| 15 | 575 | LandmarkArt.java | Far landmarks in the background (VERIFIED docstring) |
| 16 | 571 | SkateRide.java | Pedro's skateboard ride (VERIFIED) |
| 17 | 551 | BridgeStage.java | Rope bridge crossing (VERIFIED) |
| 18 | 529 | FarmRideStage.java | Farm ride on a dirt road with cart or tractor (VERIFIED) |
| 19 | 528 | FeedPetsBonusView.java | Porch and dog view for the feed-pets bonus (VERIFIED) |
| 20 | 521 | WakeBonusView.java | Morning bedroom view, alarm clock (VERIFIED) |
| 21 | 518 | DiveStage.java | Scuba dive in a coral reef (VERIFIED) |
| 22 | 515 | CityRideStage.java | City ride on bicycle, tricycle, scooter, motorbike (VERIFIED) |
| 23 | 513 | WordArt.java | Pictures of each word of the language bonus (VERIFIED docstring) |
| 24 | 506 | MathBonus.java | Counting and adding bonus with pictures (VERIFIED) |
| 25 | 505 | TaxiArt.java | Taxi sprites (no javadoc, HYPOTHESIS by name) |

---

## (e) Stages and bonus kinds

### Stage constants (`Stages.java`, VERIFIED)

| Const | Value | Class (via `Stages.create`) | Description (first sentence of the class javadoc) |
|---|---|---|---|
| FLIGHT | 0 | FlightStage(false) | Side view flight over cities, forests, beaches, farms |
| HELICOPTER | 1 | FlightStage(true) | Same class, helicopter flag (no own class) |
| TAXI | 2 | TaxiStage | Boy drives a small open yellow car along a city road |
| BOTTLE | 3 | BottleStage | Bottle climb: only the companion can fetch the milk bottle |
| (4) | 4 | none | Value 4 is not defined (gap, VERIFIED) |
| BOSS | 5 | BossStage | Final boss DOUTOR PARAFUSO guards the locked school gate |
| FINE | 6 | FineStage(false) | Short cutscene: police stop the family car (van label) |
| FINE_FUSCA | 7 | FineStage(true) | Same cutscene, small car variant (label "FUSQUINHA") |
| FARM_RIDE | 8 | FarmRideStage | Side scrolling ride on a dirt road through a farm |
| CITY_RIDE | 9 | CityRideStage | Side scrolling city ride on bicycle, tricycle, scooter or motorbike |
| BRIDGE | 10 | BridgeStage | Old rope bridge over a river near the beach |
| MONSTERS | 11 | MonsterStage | Monster hunt in the city park with a bubble blaster |
| BOAT | 12 | BoatStage | Boat trip on the sea, flappy style |
| DIVE | 13 | DiveStage | Scuba diving in a coral reef |
| SPACE | 14 | SpaceStage | Space trip: rocket launch, past the Moon and planets |
| MOON | 15 | MoonStage | The Moon: rocket lands, everybody runs in astronaut suits |
| TRAFFIC | 16 | TrafficLightStage | Crossing at the school gate: three streets, big light |

`Stages.ALL` (validation menu) has 16 entries; `ON_FOOT` has 10 (VERIFIED).

### Bonus constants (`Bonuses.java`, VERIFIED)

| Const | Value | Class (via `Bonuses.create`) | Pool |
|---|---|---|---|
| TEETH | 0 | TeethBonus | ROUTINE |
| BED | 1 | BedBonus | ROUTINE |
| SHOWER | 2 | ShowerBonus | ROUTINE |
| HAIR | 3 | HairBonus | ROUTINE |
| DRESS | 4 | DressBonus | ROUTINE |
| MEAL | 5 | MealBonus (BREAKFAST) | ROUTINE |
| PETS | 6 | FeedPetsBonus | ROUTINE |
| ENGLISH | 7 | LanguageBonus("en") | SCHOOL, SECRET |
| SPANISH | 8 | LanguageBonus("es") | SCHOOL, SECRET |
| MEMORY | 9 | MemoryBonus | SCHOOL, SECRET |
| CAR | 10 | CarPuzzleBonus | SCHOOL, SECRET |
| MATH | 11 | MathBonus | SCHOOL |
| NUMBERS | 12 | NumbersBonus | SCHOOL |
| LETTERS | 13 | LettersBonus | SCHOOL, SECRET |
| LUNCH | 14 | MealBonus (LUNCH) | fixed on map |
| DINNER | 15 | MealBonus (DINNER) | fixed on map |
| WAKE | 16 | WakeBonus | fixed (day cycle) |
| SLEEP | 17 | SleepBonus | fixed (day cycle) |
| POP | 18 | PopBonus | SCHOOL, SECRET |

`Bonuses.create` default branch returns `TeethBonus` for any unknown kind (VERIFIED, see Surprises).

---

## (f) Chapters and map nodes

Source: `Chapter.java` (VERIFIED). `Chapter.COUNT = 5`. Difficulty = `1 + (n-1)*0.25` (1.0 to 2.0). Only chapter 5 has `boss = true`.

| # | Name | Stage 1 (first) | Stage 2 (second) | Weather | Landmarks |
|---|---|---|---|---|---|
| 1 | O BAIRRO | BOTTLE | TAXI | DAY | SUGARLOAF, NEW_YORK_SKYLINE, EIFFEL_TOWER, BIG_BEN |
| 2 | A FAZENDA | FARM_RIDE | BRIDGE | SUNSET | WINDMILLS_HOLLAND, LEANING_TOWER_PISA, COLOSSEUM, MOUNT_FUJI |
| 3 | A PRAIA | BOAT | DIVE | DAY | STATUE_OF_LIBERTY, SYDNEY_OPERA, GOLDEN_GATE, SAGRADA_FAMILIA |
| 4 | CIDADE GRANDE | CITY_RIDE | MONSTERS | NIGHT | NEW_YORK_SKYLINE, ARC_DE_TRIOMPHE, TAJ_MAHAL, BIG_BEN |
| 5 | O ESPAÇO | SPACE | MOON | SNOW | PYRAMIDS, GREAT_WALL, EIFFEL_TOWER, SUGARLOAF |

Node order built by `Chapter.buildNodes()` (VERIFIED):
`WAKE` ("ACORDAR"), `MORNING` ("MANHÃ", only chapters 2 to 5), `RUN` ("RUA"), `ADVENTURE` (first stage), `RUN2` ("RUA 2"), `ADVENTURE` (second stage), `SCHOOL` ("ESCOLA", crossing = TRAFFIC), `CLASS` ("AULA"), `LUNCH` ("ALMOÇO"), `NIGHT` ("NOITE"). Chapter 1 has 9 nodes, the others 10.

`NodeKind` enum (VERIFIED, 9 kinds): WAKE, MORNING, RUN, ADVENTURE, RUN2, SCHOOL, CLASS, LUNCH, NIGHT.

---

## (g) docs/, scripts/, tools/ (one line each)

### docs/
- `BONUS_GUIDE.md` (125 lines): How to write a bonus screen.
- `MAP_FLOW.md` (89 lines): The chapter map flow.
- `STAGE_GUIDE.md` (105 lines): How to write a special stage.
- `PRANKS_RESEARCH.md` (33 lines): Research on what makes prank games fun (Google Play), in Portuguese.
- `research/DRIVE_JUNGLE.md` (19 lines): What makes endless drivers and safari games fun.
- `research/FLIGHT.md` (20 lines): What makes tap-control flight and landing fun.
- `research/INTERACTIVITY_AUDIT.md` (85 lines): What the child does every 30 seconds (audit).
- `research/MEALS.md` (12 lines): What keeps feeding and cooking games fun for small kids.
- `research/PLATFORMER_IDEAS.md` (249 lines): Platformer ideas: levels, animations, dynamics.
- `pranks_raw/`: raw Google Play data for the prank research (`gp_reviews_*.json` x6, `details.jsonl` 8 lines, `search.txt` 5 lines).
- `audit/raw/`: output folder for this audit (was empty).

### scripts/
- `build-apk.sh` (19 lines): Assets, rule tests, release APKs, copy to `dist/`.
- `send-apk.sh` (24 lines): Builds and sends the APKs to Telegram (per its header comment).
- `shot32.sh` (38 lines): Screenshots of the 32 bit look on a running emulator.
- `test_render.sh` (29 lines): Visits every screen of the dev build in 16 and 32 bit on an emulator.
- `test.sh` (25 lines): Runs the JVM rule tests (no Android, no emulator).
- `.t_flight.sh` (21 lines, hidden): Stale copy of `test.sh` (see Surprises).

### tools/
- `gen_assets.py` (1676 lines): Generates all sprites (PNG) and the pixel font.
- `gen_hd.py` (61 lines): Writes the 4x HD twins `<name>_hd4.png`.
- `hd_art.py` (768 lines): Hand-tuned SNES-style 32 bit sprites.
- `hd_upscale.py` (146 lines): Pixel-aware 2x upscaler for the 32 bit sprites.
- `big_font.py` (59 lines): 32 bit big text atlas and PIL twin of PixelFont.
- `jungle_art.py` (328 lines): Jeep jungle road sprites, merged by gen_assets.
- `road_art.py` (513 lines): Drive extras sprites (motorbike, road works, bus, barrels, boats), merged by gen_assets.
- `skate_art.py` (358 lines): Pedro's skate ride sprites, merged by gen_assets.
- `dev_icon.py` (40 lines): Gray launcher icon with a DEV band for the dev APK.
- `render_audit.py` (183 lines): Measures whether a screenshot is 16 bit (hard pixels) or 32 bit (smooth).
- `core-rules.txt` (28 lines): Not read in detail for this inventory (HYPOTHESIS: rules text).
- `send-apk.mjs` (45 lines): Node sender for the APKs (used by send flow).
- `test_32bit_rules.py`: Owner rule: 32 bit changes every sprite and text.
- `test_render_audit.py`: Self test of render_audit.
- `test_big_font.py`: Self test of the 32 bit big font.
- `test_bia_original.py`: Checks that the character does not use the old costume colors.
- `test_project_rules.py`: Project rules that broke before (every stage has a view, official names).
- `test_apk_twins.py` (24 lines): Checks that each sprite has 1x, 2x and 4x pictures in an APK.
- `test_hd_art.py`, `test_hd_upscale.py`: Plain-assert tests for hd_art and hd_upscale.
- `test_render_modes.py`: Emulator check of every dev-build screen in 16 and 32 bit.
- `__pycache__/`: Compiled Python bytecode (cpython-312) on disk.

---

## Surprises and findings (for later tasks)

1. **Stale hidden script** (VERIFIED): `scripts/.t_flight.sh` is a copy of `scripts/test.sh` with a different output dir (`/tmp/tc_flight` instead of `build/test-classes`) and without the four python checks (`test_render_audit.py`, `test_big_font.py`, `test_bia_original.py`, `test_project_rules.py`).
2. **Test count** (VERIFIED): `tests/` has 76 `.java` files, but only 73 are `*Test.java`. The other 3 are helpers (`BonusKit`, `StageKit`, `MapBot`).
3. **Dead ternary** (VERIFIED): `Chapter.java` line 100 `CROSSING != Node.NONE ? ...` is always true, because `CROSSING = Stages.TRAFFIC` (16) and `Node.NONE = -1`.
4. **Silent fallbacks** (VERIFIED): `Bonuses.create` default returns `TeethBonus`; `Stages.create` default returns `null`. Unknown kinds fail in different ways.
5. **Release signed with the debug key** (VERIFIED): `build.gradle` `signingConfigs.debug` for release. Intentional per the file comment, but it is not a store-ready configuration.
6. **No project ProGuard rules file** (VERIFIED): minify and shrink are on with the default optimize file only. Whether reflection or resource names break under shrinking is HYPOTHESIS (not tested).
7. **Stage ID gap at 4** (VERIFIED): `Stages` has no constant 4.
8. **Generated output on disk**: `build/`, `dist/`, `tools/__pycache__/` exist. Whether they are tracked by git was not checked (no git per task rules).
9. **Stage javadoc vs test naming**: `test_project_rules.py` enforces "every stage has a view" (VERIFIED in test.sh comment). I did not run it.
