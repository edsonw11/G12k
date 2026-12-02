# 15 Architecture: modular and reusable base (section 18.9)

Scope: read-only analysis on 2026-12-01. No code edited, no git, no build, no emulator, tests not run.
Inputs: `arquiteturaModular.md` (section 18), `itensAresolver.md` (sections 12 and 13), `docs/audit/raw/01_inventory.md`,
`02_tests.md`, `07_coupling_metrics.md`, the key classes (Game, Stage, Bonus, Stages, StageViews, Bonuses, BonusViews,
Chapter, GameView, TouchTracker, Speech, MainActivity, Renderer excerpts) and the sibling project `../G11k`.
Source path abbreviated `papai/` = `android/app/src/main/java/com/g12k/papai/`; `corrida/` = `../G11k/android/app/src/main/java/com/g11k/corrida/`.

Tags: **VERIFIED** (read in a file or measured by grep/wc), **PROVEN PROBLEM** (a defect or risk shown by the code itself or by a
recorded incident), **HYPOTHESIS** (inferred, not checked by running), **RECOMMENDATION**, **NEEDS USER DECISION**.

---

## 0. Executive summary

1. VERIFIED: G12k is one Gradle module, one Java package (`com.g12k.papai`), 186 classes. 111 classes have no Android import;
   52 of those also do not depend on the game core (07_coupling_metrics). That is a good starting point: the rules are already
   mostly separated from drawing, and the whole rule set runs on a plain JVM (`scripts/test.sh`).
2. PROVEN PROBLEM: `Game` (1842 lines, about 120 instance fields, 112 methods, VERIFIED by grep) is a god object: run physics,
   crossing, cars, map, nodes, secrets, dev menu, touch routing, hit rectangles, sound ids, companions, persistence state. 33
   classes reference it directly, including `Stage` and `Bonus` base classes.
3. VERIFIED, and the key enabler: stages and bonuses use a very small slice of `Game`. Over all `*Stage.java` and `*Bonus.java`
   the only members used are `who` (14), `coins` (12), `companion` (9), `trio` (5), `chapterNo` (5), `viewW` (3), `speech` (3),
   `voice` (2), `sounds` (2), `addFruit` (1). A narrow interface can replace `Game` in their constructors without touching their rules.
4. PROVEN PROBLEM: `StageViews` and `BonusViews` are `instanceof` chains returning `null` on a miss; the traffic light stage once
   drew a blank screen because of it (`tools/test_project_rules.py` line 3 says so, VERIFIED). `Stages.create` returns `null` and
   `Bonuses.create` silently returns `TeethBonus` for unknown kinds (01_inventory, VERIFIED).
5. PROVEN PROBLEM: G11k already copied (and diverged) shared code from G12k: `HdCanvas` (75 vs 84 lines), `PixelFont` (90 vs 135),
   `FontOrder` (identical). `Sounds`, `Voice`, `GameView`, `MainActivity`, `DevMenu`, `Weather`, `Powers` exist in both under
   the same name (VERIFIED). This is exactly the duplication section 18.10 forbids.
6. VERIFIED: G11k is the better structured sibling: 11 packages (`track car input player race game look progress edu render android`),
   a `test.sh` that fails when a pure package imports Android (`-Xlint:all -Werror`), and a `ProgressStore` interface with a
   `PrefsProgressStore` adapter and a tolerant `ProgressCodec`. RECOMMENDATION: copy G11k's package and test-gate style into G12k
   first, then extract shared modules from both.
7. RECOMMENDATION: monorepo first (a sibling `G12Base/gamekit/` folder of plain Java sources compiled by both games' `test.sh`
   and added as a Gradle `sourceSets` dir), library extraction (versioned AAR or JAR) only when a third game exists.

---

## 1. Reusable vs game-specific vs needs redesign

### 1.1 Reusable as they are (android free, no game core dependency, generic meaning)

| Class (lines) | Proposed module | Why it is generic | Tag |
|---|---|---|---|
| TouchTracker (112) | `input` | Multi-touch by pointer id, primary/latest finger, rect and half-screen queries; no game names | VERIFIED code read |
| HdChoice (17) | `render.core` | Picks 1x/2x/4x twin by magnification | VERIFIED 01_inventory |
| LineSource (7), LineCatalog (90), FileLineSource (31), Lines (36) | `text` (i18n) | Key/value lines with placeholders and PT fallback; source is an interface | VERIFIED 07 metrics, 02 tests |
| VoiceProfile (68), VoicePicker (74) | `audio.voice` | Pitch/voice choice, deterministic | VERIFIED 07 metrics (no deps) |
| Transition (84) | `flow` | Screen transition timer with callback | VERIFIED no deps; no direct test (02_tests) |
| Exit (via Game) | `flow` | Exit confirm, freeze, countdown | HYPOTHESIS generic: Exit depends on Game (07 list) |
| LivesRules (89), CheckpointRules (69) | `rules.progress` | Hearts, blink protection, flags at 1/3 and 2/3 | VERIFIED no deps |
| LevelResult (39), ClearCard (86), RunTally (40) | `rules.score` | Stars from finish/coins/hits; clear card timeline | VERIFIED no game core deps |
| TapTargets (118), TapSpot (40), CountTaps (47) | `input.tap` | Drifting tap targets, hit test, ordered counting | VERIFIED no deps |
| IdleAnim (23), IdleAnimPicker (34), Blink (21) | `anim` | Idle animation picking, blink scheduling by contract, not by character name | VERIFIED no deps |
| Weather (155) | `scene` | Sections and cycle, seeded | VERIFIED no deps (G11k has its own 18-line Weather: name clash) |
| LetterShapes (56), LetterTrace (94), LetterSet (79), WordPicker | `edu.letters` | Letter tracing and letters of a run | VERIFIED; WordPicker has phase specific first word ESCOLA (HYPOTHESIS: needs config) |
| PopTargetRules (191), PopTarget (71), PopShooter (192) | `edu.pop` | Learning rounds with prompts, judging, seeded; 6 users | VERIFIED 07 metrics |
| MapLayout (152), MapWalker (111) | `map` | Node layout and walker; no core deps | VERIFIED 07 metrics |
| SecretDoors (40), SecretKeys (55) | `progress` | Bitmask per chapter, load/save as ints | VERIFIED |
| FontOrder (8) | `render.font` | Identical in G11k | VERIFIED diff = 0 lines |

### 1.2 Reusable after a small redesign (Android or core coupled)

| Class | Problem | Redesign | Tag |
|---|---|---|---|
| Stage (113), Bonus (113) | Constructor takes `Game`; `sound(Game.S_HOORAY)`, `game.sounds.add`, `game.voice.add`, `game.speech.say`, `game.coins` | Take a `StageHost` / `BonusHost` interface (see 2.2); the base classes become a generic "screen with tick, progress, finish, touch" contract | VERIFIED usage list in summary point 3 |
| Speech (57) | Uses `Game.S_TALK_LO/HI` constants | Pass the two sound ids in the constructor | VERIFIED |
| Sounds (127), Voice (109) | Android, map `int` index to `R.raw` by array position (lines 12-16) | Keep Android adapter per game; the shared part is an `AudioOut` interface plus a `SoundId` table given by the game | VERIFIED order-based mapping; PROVEN PROBLEM only as fragility (a reordered array changes every sound), not as a recorded bug |
| HdCanvas (84), PixelFont (135), Pix (243) | Android; Pix holds game sprites (`kid0`, `comp[Game.C_*]`, `truckSide`) | Split Pix into a generic `PixKit` (shapes, outline, font, round) and a game `G12Sprites` bundle | VERIFIED Pix fields |
| GameView (282) | Fixed 60 Hz loop, input queue, sound/voice outbox, virtual resolution scaling: generic; but calls `game.touchDown`, `game.sounds`, `game.voice`, `CharacterTalk`, `game.detail()` directly | Extract a `LoopView` that drives a `GameLoop` interface (`update`, `render`, `input`, `drainOutbox`) | VERIFIED code read |
| MainActivity persistence (150) | Raw SharedPreferences keys, no test | Adopt G11k's `ProgressStore` + codec pattern | VERIFIED; missing test is 02_tests (f) item 1 |
| DevMenu, DevLaunch | Same idea in both games, different code | Shared "screen catalog" contract fed by the registries (see 2.3) | HYPOTHESIS that they can share; VERIFIED both exist |
| BonusFlow (224) | Clock seeded `new Random(System.nanoTime())` (line 31), picks from pools | Inject `Random`; `Bonuses.pick` is already generic | VERIFIED 02_tests (e) |

### 1.3 Game-specific (stay in the game package)

VERIFIED by name and javadoc (01_inventory): every concrete stage (14 classes, about 11k lines), every concrete bonus (16),
their views and `*Art` classes (26 art files, 9,206 lines), `Chapter` content (5 chapters with names in Portuguese),
`Stages`/`Bonuses` content lists, Pranks, Companions, CharacterTalk text, Landmarks list, PlaceTheme, SceneTheme, Drive (2106)
and DriveRenderer (1648), SkateRide (571), RunGoals, TrailPlanner, Level, and the side scrolling run inside `Game`.

### 1.4 Needs redesign before anything else

| Item | Reason | Tag |
|---|---|---|
| Game | God object; see section 2 | PROVEN PROBLEM |
| StageViews / BonusViews / Stages.create / Bonuses.create | Four parallel lists to keep in sync by hand, silent `null` / wrong-type fallbacks | PROVEN PROBLEM (traffic light blank screen) |
| `Game` int constant families | About 400 uses of `Game.S_*` and 161 of `Game.C_*` across files (VERIFIED grep); they make every class depend on Game for numbers | PROVEN PROBLEM (coupling), see 2.4 |
| Renderer (1442) | Dispatches on `g.mode`/`g.phase` with long boolean chains (lines 187-215, VERIFIED) | RECOMMENDATION: one `ScreenView` per mode, same registry as stages |
| HUD duplication | `px.text(c, String.valueOf(s.game.coins), ...)` coin counter copy-pasted in 10 stage views (VERIFIED grep) | RECOMMENDATION: one `CoinHud.draw(pix, c, coins, x, y)` |

---

## 2. Game god object: decomposition plan

### 2.1 What `Game` does today (VERIFIED from its field and method list)

1. Screen flow: `Mode {TITLE, PICK, MAP, PLAY, END, DEV}`, `Phase {BONUS, STAGE, RUN, BOARD, DRIVE, ENDING, CLEAR}`, transitions, exit.
2. Map and nodes: `openMap`, `enterNode`, `runNode`, `schoolNode`, `nodeDone`, `leaveNode`, `mapDown/mapUp`, secrets.
3. Side scrolling run: physics constants (`JUMP_V`, `GRAVITY`...), `updateRun`, `updateThings`, `stomp`, `bump`, `steal`, `hitbox`, `overlap`.
4. Crossing and cars: `Cross` enum, `updateCrossing`, `updateCars`.
5. Vehicles: truck, fusca, boarding, `Drive` courses (`nextCourse`, `finishDrive`, `loseRide`).
6. Companions and talk: `companion`, `who()`, `trio()`, `react`, `updateTalk`.
7. Economy and progress: `coins`, `fruits`, `tickets`, `flags[]`, `bestChapter`, `secretKeys`, `secretDoors`, `saveVersion`.
8. UI layout: `muteRect`, `backRect`, `hdRect`, `chapterRect`, `buttonRect`, `pickRect`, `devRect`.
9. Input routing: `touchDown/Move/Up/Cancel`, `onDown` (about 100 lines, 976-1080).
10. Output queues: `sounds`, `voice` lists drained by GameView (this outbox is already a good event pattern, VERIFIED GameView.run).
11. Dev build entry points: `devPlayBonus`, `devPlayStage`, `devPlayDrive`, `devPlaySkate`, `devOpenMap`...

### 2.2 Small safe steps (each step keeps every test green; RECOMMENDATION)

Rule for every step: move code, do not change behavior; run `scripts/test.sh` after each; one commit per step (only when the owner authorizes commits).

| Step | Change | Size | Risk | Safety net |
|---|---|---|---|---|
| S1 | Add `interface GameOutbox { void sound(int id); void say(String lang, String text); void talk(int who, String text); }` implemented by Game (delegates to the existing lists). Stage and Bonus `sound/say/talk` call it. | about 30 lines | Very low | 30 stage/bonus tests + StageKit/BonusKit contracts |
| S2 | Add `interface StageHost extends GameOutbox { int viewW(); int coins(); void addCoins(int n); void addFruit(); Companion who(); int companion(); boolean trio(); int chapterNo(); }`. Game implements it. Change `Stage.game` type to `StageHost`, fix the about 50 call sites (`game.coins` to `host.coins()`). Views that read `s.game.coins` read `s.host.coins()`. | about 60 call sites | Low (compile errors find every site) | same tests; StageKit keeps `new Game()` as the host |
| S3 | Same for `BonusHost` (smaller: `chapterNo`, `companion`, `viewW` only, VERIFIED). | about 15 sites | Low | BonusKit contract, 16 bonus tests |
| S4 | Tests: add a `FakeHost` in `tests/` so stage and bonus tests no longer build a full `Game`. Keep existing `new Game()` tests as integration tests. | new 40-line helper | None | proves the boundary |
| S5 | Move the constant families out of Game into their own types (see 2.4): `Sfx`, `Who`, `ThingKind`, `Particle`, `DecorKind`. Keep `Game.S_COIN = Sfx.COIN` aliases for one step, then remove. | mechanical | Low | grep that `Game.S_` count goes to 0 |
| S6 | Extract `RunWorld` (side scrolling run: position, physics constants, things, stomp, bump, steal, hitbox, crossing, cars). Game holds `final RunWorld run`. This is the largest chunk (about lines 1218-1832). | about 600 lines moved | Medium | GameTest (~146 checks), TrailPlannerTest, MapFlowTest, LivesRulesTest; add a RunWorld test with a fake host before moving |
| S7 | Extract `JourneyFlow` (map, nodes, secrets, chapter, clear card, `afterStage`): lines about 375-740. | about 360 lines | Medium | MapFlowTest, MapStateTest, ChapterTest, StageJourneyTest, SecretPadTest |
| S8 | Extract `HudLayout` (all `*Rect()` methods and `inside`) as a pure class taking `viewW, safeL, safeR`. | about 60 lines | Low | new layout test at widths 240..420 (fills 02_tests (f) item 4) |
| S9 | Extract `DevEntry` (all `dev*` methods). Only the `dev` flavor menu calls it. | about 70 lines | Low | DevLaunchTest |
| S10 | Extract `InputRouter` (`onDown` and `touch*`, routing by mode/phase to the current screen). | about 150 lines | Medium | TouchTrackerTest game-level checks, ExitTest |
| S11 | Extract `SaveState` value object (flags, coins, chapter, best, doors, words, hd, muted) and a `SaveCodec` + `ProgressStore` like G11k. MainActivity only maps prefs to the store. | about 120 lines | Medium (child progress) | new round-trip test, fills 02_tests (f) item 1; must read old keys (NEEDS USER DECISION: keep old prefs format or migrate once) |

After S1 to S11 (HYPOTHESIS on final size): `Game` becomes a coordinator of about 300 lines holding `mode`, `phase`, the modules and `update()` dispatch.

Do not do (RECOMMENDATION): an event bus, a dependency injection framework, or an ECS. The outbox lists plus 3 or 4 small
interfaces are enough for this size, and the per-frame path must stay allocation-free.

### 2.3 Replace instanceof chains and switch factories with one registry

PROVEN PROBLEM: four lists (constant in `Stages`, `case` in `Stages.create`, `case` in `Stages.label`, `instanceof` in `StageViews`)
plus `ALL` must match by hand. Same for bonuses (`Bonuses.create`, `BonusViews.of`, pools).

RECOMMENDATION (no reflection, no annotation processing, Android free part plus Android part):

```java
// pure (rules side): one entry per stage kind
enum StageKind {
    FLIGHT("AVIÃO", (h, s) -> new FlightStage(h, s, false)),
    HELICOPTER("HELICÓPTERO", (h, s) -> new FlightStage(h, s, true)),
    ...;
    final String label; final StageFactory factory;
}

// android side: view per kind, checked complete at startup
final class StageViewRegistry {
    private final EnumMap<StageKind, StageView> views = new EnumMap<>(StageKind.class);
    StageViewRegistry() {
        views.put(StageKind.FLIGHT, new FlightStageView());
        ...
        for (StageKind k : StageKind.values()) if (!views.containsKey(k)) throw new IllegalStateException("no view for " + k);
    }
    StageView of(Stage s) { return views.get(s.kind()); }
}
```

- Each `Stage` keeps its `StageKind kind` (given by the factory), so lookup is an `EnumMap` get, not an `instanceof` walk.
  This also works for `FlightStage` (2 kinds, 1 view) and `FineStage` (2 kinds, 1 view): both kinds map to the same view instance.
- The completeness check runs in a JVM test too (`for each kind, registry has a view`) once the view list is a plain
  `Map<StageKind, Supplier<StageView>>` built in a pure class; this replaces the text grep in `test_project_rules.py`.
- `Bonuses.create` default (`TeethBonus`) and `Stages.create` default (`null`) disappear: an enum cannot hold an unknown kind.
- Hot loop: `EnumMap.get` per frame is cheaper than up to 14 `instanceof` checks; no allocation. VERIFIED that the lookup runs
  per frame (Renderer.java lines 135 and 190).

Where object orientation fits (owner rule "OO where behavior varies by type, not in hot loops"):
- Stage/Bonus subclasses: already polymorphic, keep them (behavior varies a lot by type).
- Kind -> factory, label, view, pool membership: data, keep it in the enum.
- `Thing` kinds in the run (`COIN, FRUIT, BOX, PUDDLE...`, 18 kinds) are updated per frame for many objects: keep int kinds and
  a switch in `RunWorld` (RECOMMENDATION: do not turn them into a class hierarchy; HYPOTHESIS that it would add allocation and
  virtual calls in the hottest loop).

### 2.4 int constants vs enums

| Family | Count of uses (VERIFIED grep) | Recommendation |
|---|---|---|
| `Stages.*` kinds, `Bonuses.*` kinds | used in Chapter, Node, pools, saves | Enum (`StageKind`, `BonusKind`). Saves use ints today: map by a stable `id` field in the enum, never by `ordinal()` |
| `Game.Mode`, `Game.Phase`, `Game.Cross` | already enums | keep |
| `Game.S_*` sounds (27 ids, about 400 uses) | index into `R.raw` array by position | Enum `Sfx` with the raw name, or int constants in a `Sfx` class. NEEDS USER DECISION: enum is safer (no reorder bug), ints are zero-cost in the outbox `List<Integer>` (today it already boxes) |
| `Game.C_*` companions (161 uses) | indexes `Pix.comp[]` and `Companions` | Enum `Who` with an index field for the sprite array |
| `Game.COIN..PIGEONS` thing kinds, `P_*` particles, `D_*` decor | per-frame | Keep int, move to `ThingKind`/`Particle`/`DecorKind` holder classes so the run module does not depend on Game |
| `Landmarks.*`, `Weather.*` | data ids | Keep int for now; enum only when touched (RECOMMENDATION: no big-bang change) |

---

## 3. Proposed packages and directories

### 3.1 Inside the current Gradle layout (step A, no new Gradle module)

RECOMMENDATION: split the single package by layer, following G11k's proven style. Java package-private access is used heavily
today (fields like `game.coins` are package-private, VERIFIED), so moving to packages forces `public` on the API: that is the
point (the boundary becomes visible), but it is work. Do it per module, not in one move.

```
android/app/src/main/java/com/g12k/papai/
  core/          pure: GameLoop contract, ScreenHost, Outbox, HudLayout, TouchTracker, Transition, Exit, seeded Rng helpers
  modules/
    input/       TouchTracker, TapTargets, TapSpot, CountTaps
    text/        LineSource, LineCatalog, FileLineSource, Lines
    audio/       Sfx ids contract, VoiceProfile, VoicePicker (pure parts)
    anim/        IdleAnim, IdleAnimPicker, Blink
    progress/    SaveState, SaveCodec, ProgressStore, SecretDoors, SecretKeys, CheckpointRules, LivesRules, LevelResult, ClearCard
    map/         MapLayout, MapWalker, MapIdle, MapState (after it stops depending on Game)
    edu/         LetterShapes, LetterTrace, LetterSet, PopTargetRules, PopTarget, PopShooter, Words contract
    scene/       Weather, WindowLights
  game/          G12k only: Game coordinator, RunWorld, JourneyFlow, Chapter, Node, NodeKind, StageKind, BonusKind,
    stage/       Stage base + 14 stages + helpers (TrafficLightRules, FineBeats, BridgeTaps...)
    bonus/       Bonus base + 16 bonuses + BonusFlow
    drive/       Drive, SkateRide
    pranks/      Pranks, PrankKind, Companions, CharacterTalk
  config/        pure data: chapter table, pools, difficulty, tuning constants (physics numbers now in Game)
  android/       MainActivity, GameView, Sounds, Voice, AssetLineSource, PrefsProgressStore
    render/      Renderer, HdCanvas, PixelFont, Pix kit, HdChoice adapter
    view/        StageViewRegistry, BonusViewRegistry, every *View and *Art (game art)
android/app/src/main/assets/   lines/*.properties (already there)
android/app/src/main/res/      sprites and sounds (already there; generated by tools/)
```

- `assets` stays where Android expects it (VERIFIED `assets/lines`, `res/drawable-nodpi`, `res/raw`). The generators in
  `tools/` (gen_assets.py and friends) stay game-specific; `hd_upscale.py`, `big_font.py`, `render_audit.py` are reusable
  (HYPOTHESIS by docstring) and can move to the shared folder later.
- `config` RECOMMENDATION: plain Java constants or small records first, not JSON/YAML. A file format is premature until a
  non-programmer edits it (section 18.7). NEEDS USER DECISION if the owner wants data files now.
- `scripts/test.sh` must change from "all files without `import android.`" to "all files of the pure packages", and fail when a
  pure package imports `android.` or `...android.*`/`...render.*` (copy the G11k check, VERIFIED in `G11k/scripts/test.sh`).

### 3.2 Monorepo first, shared folder second, library last

| Phase | Shape | When | Tag |
|---|---|---|---|
| A | Packages inside G12k (3.1) | now, step by step | RECOMMENDATION |
| B | `G12Base/gamekit/src/main/java/com/g12base/kit/...` plain Java folder (no Gradle module), added to both apps with `android { sourceSets { main { java.srcDirs += '../../gamekit/src/main/java' } } }`, and compiled by both `test.sh` scripts plus its own `gamekit/scripts/test.sh` and `gamekit/tests/` | when a class is used unchanged by both G12k and G11k | RECOMMENDATION |
| C | `gamekit` as a Gradle `java-library` module (pure) plus an `android-library` module (`gamekit-android`: LoopView, HdCanvas, PixelFont, SoundPool adapter) included via `includeBuild` or `settings.gradle` | when gamekit has its own tests and at least 5 shared modules | RECOMMENDATION |
| D | Versioned artifact (JAR/AAR), CHANGELOG, semantic versions | only with a third game or another developer | RECOMMENDATION; NEEDS USER DECISION (is there a third game planned) |

Caveat (HYPOTHESIS, git was not inspected per task rules): G12k and G11k appear to be separate GitHub repos (`edsonw11/G12k`,
`edsonw11/G11k`, from project notes), so `G12Base/` itself is not a shared repo. A shared folder needs a home: NEEDS USER DECISION between
(1) a third repo `gamekit` used as a git submodule or subtree, (2) a single monorepo holding G12k, G11k and gamekit,
(3) copying the folder with a version header (cheapest, but drift returns). Option 2 is the simplest to keep in sync for one owner.

### 3.3 Can G11k share modules? What it would take

VERIFIED facts: G11k package `com.g11k.corrida` has 164 main classes; duplicates by file name with G12k: `HdCanvas`, `PixelFont`,
`FontOrder`, `Sounds`, `Voice`, `GameView`, `MainActivity`, `DevMenu`, `Weather`, `Powers`, `Game`. HdCanvas and PixelFont differ
by about 78 changed lines each; FontOrder is identical.

| Candidate | G12k side | G11k side | Effort to share | Tag |
|---|---|---|---|---|
| FontOrder | `papai/FontOrder` | `corrida/render/FontOrder` | trivial | VERIFIED identical |
| PixelFont + HdCanvas + big font tools | 135 + 84 lines | 90 + 75 lines | medium: merge the two forks, keep the G12k features (big smooth font) behind options | VERIFIED diverged |
| Loop view (fixed step, input queue, scale to screen) | GameView 282 | GameView 237 | medium: both need a `GameLoop` interface; G11k is portrait (`LaneInput`: "the screen is 180 wide"), G12k landscape (180 tall): virtual size must be config | VERIFIED; orientation difference VERIFIED by comments |
| Progress store + codec | missing (raw prefs) | `ProgressStore`, `ProgressCodec`, `SaveKeeper`, `PrefsProgressStore` | low: G12k adopts the G11k interface; codec content stays per game | VERIFIED |
| Sounds/Voice adapters (SoundPool, TTS) | 127 + 109 | 97 + 87 | medium: shared adapter, game passes its sound table | HYPOTHESIS same API shape, not diffed |
| Words / edu | `Words`, `WordPicker`, `PopTargetRules`, `LanguageBonus` | `edu/` 18 classes (WordBank, Word, ReviewQueue, Distractors, Difficulty) | high value, medium effort: G11k's `edu` is more general (review queue, distractors); 04_learning should decide the shared model | HYPOTHESIS (not diffed in detail) |
| TouchTracker vs LaneInput | multi-finger tracker | lane gesture on top of touches | low: LaneInput can consume TouchTracker | HYPOTHESIS |
| Dev menu | DevMenu 104 | DevMenu 166 | low/medium once both have kind registries | HYPOTHESIS |

---

## 4. Module communication and forbidden dependencies

### 4.1 Communication (RECOMMENDATION)

1. Downward calls through small interfaces owned by the module that needs them (dependency inversion):
   `StageHost`/`BonusHost` (game -> stage), `ProgressStore` (progress -> android), `LineSource` (text -> android, already exists, VERIFIED),
   `AudioOut` (core outbox -> android Sounds).
2. Upward signals through the outbox that already exists: rules append ids to `sounds` and `voice` lists, the view drains them once
   per frame (VERIFIED GameView.run). Formalize it as `Outbox` with `sound(id)`, `say(lang, text)`, `talk(who, text)`; keep the
   int/primitive payloads and reuse the lists (no allocation per frame beyond what exists today).
3. Completion via return values or `Runnable then` (already used by `startStage(s, then)`, VERIFIED). Keep it; no event bus.
4. Rendering reads state, never writes it: views get a read-only view of the rules object (today they read package-private
   fields like `s.game.coins`, VERIFIED). After S2 they read `s.host.coins()`.

### 4.2 Dependency rules (RECOMMENDATION, enforced by `test.sh` greps like G11k)

| From | May depend on | Must never depend on |
|---|---|---|
| `core`, `modules/*` | `java.*`, other `modules/*` listed in its README, `core` | `android.*`, `R`, `game/*`, `android/*`, `render/*`, any G12k name (Papai, Bia, Pedro, ESCOLA...) |
| `game/*` (rules) | `core`, `modules/*`, `config` | `android.*`, `R`, `render/*`, `view/*` |
| `config` | nothing but `java.*` and kinds enums | logic |
| `android/render`, `android/view` | everything above | being imported by any rules package |
| tests | anything pure | Android jar (stays plain JVM) |

PROVEN PROBLEM today: rules classes depend on `Game` for numbers only (`Game.H` 94 uses, `Game.GROUND` 99 uses, sound ids 400),
so even a pure helper cannot move out without dragging `Game`. Steps S5 and `config` fix this.

Also forbidden (RECOMMENDATION): static mutable globals in shared modules. Existing cases to remove when touched:
`Bonus.autoHelp` (test switch in production code, VERIFIED) and `Lines.install(...)` global catalog (VERIFIED MainActivity line 41)
should become constructor parameters inside gamekit.

---

## 5. Which modules to extract first (ranked)

Ranking = benefit (reuse now, risk removed) over risk and size. All sizes VERIFIED by wc unless marked.

| Rank | Module | Contents | Size | Benefit | Risk | Independent JVM test |
|---|---|---|---|---|---|---|
| 1 | Stage/Bonus host boundary (S1 to S4) | `GameOutbox`, `StageHost`, `BonusHost`, `FakeHost` | about 150 lines changed | Unlocks every later move; stage tests no longer need `Game` | Low | Existing 30 tests run with `FakeHost`; StageKit/BonusKit contracts unchanged |
| 2 | Kind registries (`StageKind`, `BonusKind`, view registries) | replaces Stages, Bonuses factories, StageViews, BonusViews | Stages 76 + Bonuses 71 + views 61 lines | Removes PROVEN blank-screen class of bug and silent fallbacks; new stage = one enum line + one view line | Low/medium (save ints must keep ids) | New `KindRegistryTest`: every kind creates, labels, has a pool rule; pure `ViewCatalog` map test replaces text grep |
| 3 | `progress` (SaveState + SaveCodec + ProgressStore, from G11k pattern) | flags, coins, chapter, best, doors, words, hd, muted | about 150 new lines; MainActivity shrinks | Fills the top missing test (02_tests f1); same contract as G11k: first truly shared module | Medium (child progress; old keys must still load) | Round-trip test with an in-memory `ProgressStore`; broken/old string never throws |
| 4 | `input` (TouchTracker + a pure `TouchEventMapper` from GameView.onTouchEvent) | 112 + about 60 lines | Shared with G11k (LaneInput on top); tests POINTER_UP index, MOVE all pointers, CANCEL (02_tests f3) | Low | Feed synthetic (action, index, ids[]) arrays |
| 5 | `text` (LineSource, LineCatalog, FileLineSource, Lines) | 164 lines | Already generic and tested; G11k has `LocalizedText`, can converge | Low | LineCatalogTest already exists; make it cwd independent (02_tests e) |
| 6 | `render.font` (FontOrder, PixelFont, HdCanvas merge) into `gamekit-android` | about 230 lines per game | Stops the G11k fork drift (PROVEN) | Medium (visual; needs the 16/32 bit render checks on device) | Pure part: glyph table/FontOrder tests; visual part stays in `test_render.sh` |
| 7 | `flow` (Transition, Exit, ClearCard, LevelResult, HudLayout) | about 300 lines | Common to all screens; HudLayout fills 02_tests f4 | Low | Timeline tests exist for ClearCard/LevelResult; add Transition and HudLayout tests |
| 8 | `edu` (letters, pop rounds, word bank) | about 700 lines | High strategic value (section 18.2 I) | Medium/high: depends on the learning design (04_learning) | Seeded round tests exist (PopTargetRulesTest, LetterTraceTest) |
| 9 | `RunWorld` and `JourneyFlow` out of Game (S6, S7) | about 950 lines moved | Biggest SRP win, still game-specific | Medium | GameTest, MapFlowTest, TrailPlannerTest (after seeding BonusFlow) |
| Later | Loop view (`gamekit-android`), audio adapters, dev menu | | only when both games are on the same gamekit folder | Medium | Android: smoke on emulator only |

Not first (RECOMMENDATION): movement/physics, collisions, AI, inventory and achievements from section 18.2 B, C, H, E. VERIFIED that
each stage has its own physics (02_tests (c) "no shared physics"), and G11k is a racer: there is no second user yet, so per 18.7
they stay in the game until a second game needs the same behavior.

### 5.1 Testing each module independently with plain JVM tests

RECOMMENDATION, extends the current `scripts/test.sh` approach (javac + `main` per test, no JUnit, no downloads, VERIFIED style):

1. Per module folder `gamekit/tests/<module>/*Test.java`, compiled only with that module's sources plus its declared dependencies.
   A module that compiles alone proves it has no hidden dependency (stronger than "it is in a separate folder", section 18.6).
2. A shared `Check` helper (G11k already has `tests/Check.java`, G12k has `BonusKit.check`): move one copy to gamekit tests.
3. Gate script order: (a) grep forbidden imports per pure package, (b) compile each module alone, (c) compile game rules,
   (d) run tests with a per-test timeout (see 6.5), (e) python asset checks.
4. Contract tests stay with the base classes: `StageKit.contract` and `BonusKit.contract` become `ScreenContract` in gamekit
   (idle finishes, progress in [0,1], title upper case) and any game can run them on its own screens.
5. Determinism rule: every module takes a seed or a `Random`; no `nanoTime` in rules (fixes BonusFlow, 02_tests e1).

---

## 6. Quality items

| # | Item | Finding | Tag | Recommendation |
|---|---|---|---|---|
| 6.1 | Release signed with the debug key | `signingConfig signingConfigs.debug` in `release` (VERIFIED build.gradle), on purpose for sideload over old versions (comment). Same in G11k (VERIFIED line 25). | PROVEN PROBLEM only for store publishing (Play rejects debug-signed apps; the debug key is machine-local, so a new machine breaks upgrades) | NEEDS USER DECISION: if Play Store is a goal, create a release keystore outside the repo, read path/passwords from `~/.gradle/gradle.properties`, keep debug signing for the `dev` flavor. Back up the key (losing it blocks updates forever). |
| 6.2 | Missing proguard rules | No `proguard-rules.pro`; `minifyEnabled true`, `shrinkResources true` (VERIFIED). No reflection in code (`Class.forName`/`getDeclared` absent, VERIFIED grep). Resources by name: `Renderer.load` uses `res.getIdentifier(name + "_hd" / "_hd4")` (VERIFIED lines 173-175), protected by `res/raw/keep.xml` `tools:keep="@drawable/*_hd,@drawable/*_hd4"` (VERIFIED). | HYPOTHESIS: current release is safe; risk appears when gamekit adds reflection or a new name-loaded resource family | Add an explicit `proguard-rules.pro` (even if almost empty, with a comment on what is loaded by name) and list it in `proguardFiles`; keep `test_apk_twins.py` in the release gate; when gamekit becomes an AAR, ship `consumerProguardFiles`. |
| 6.3 | Hidden `scripts/.t_flight.sh` | Stale copy of `test.sh`: writes `/tmp/tc_flight`, runs only 1 of 5 python checks (VERIFIED diff by reading both). Not referenced anywhere (02_tests). | PROVEN PROBLEM (drift: a green run here hides failures caught by test.sh) | Delete it, or replace with `test.sh --only <pattern>` and an `OUT` env var. NEEDS USER DECISION: delete vs keep as a quick single-stage runner. |
| 6.4 | Test gaps (02_tests f) | Top items: MainActivity prefs round trip, BonusFlow clock seed, GameView touch mapping, HUD layout per width, MapView hit test, Renderer/DriveRenderer draw paths, render gate SKIP returns 0, `test_hd_art.py`/`test_hd_upscale.py` not run, BonusFlow/Level/Transition/Powers no direct tests | VERIFIED in 02_tests | Map them to modules: progress (rank 3) closes f1, `TouchEventMapper` (rank 4) closes f3, `HudLayout` (rank 7) closes f4, registry (rank 2) gives a draw-path completeness test (f6 partly), seeding BonusFlow is part of S6/S7. f7 and f8 are one-line script changes. |
| 6.5 | Test timeouts | `scripts/test.sh` runs each `java -cp ... <Test>` with no time limit; same in G11k (VERIFIED both scripts). Tests loop "until idle finishes" (StageKit `idle` up to MAX_IDLE + 5 s of simulated time, VERIFIED), so a rules bug that never finishes is bounded only if every loop has a cap. | HYPOTHESIS: a regression can hang the build instead of failing it (not observed) | Wrap each run: `timeout 60 java ...` (coreutils `timeout`, available on Linux; on macOS `gtimeout`), report "TIMEOUT <name>" and fail. Also print per-test duration to spot slow tests. |
| 6.6 | Text-reading tests depend on cwd | DriveTest, LanguageBonusTest, LinesFilesTest, TrafficLightArtTest read source files (VERIFIED 02_tests) | PROVEN PROBLEM for module extraction: moving files breaks them | Replace source greps with registry/constant checks during rank 2; keep cwd-relative paths in one `Paths` helper. |
| 6.7 | README stale test count | "95 checks" vs about 2,200 static checks (VERIFIED 02_tests) | PROVEN PROBLEM (docs) | Let test.sh print totals; README points to it. |
| 6.8 | Pillow not checked | test.sh python checks need PIL (02_tests) | HYPOTHESIS | Check `python3 -c "import PIL"` first with a clear message. |

---

## 7. New-game onboarding example (after ranks 1 to 5 are done)

Example: a small "Feed the Animals" tap game (fictional). RECOMMENDATION, shows the intended use, not existing code.

1. Create `G12Base/G13k/` from a template folder: `android/` (Gradle app with `sourceSets` pointing to `../gamekit`), `scripts/test.sh`
   (copy of the gamekit-aware one), `tests/`.
2. Declare its kinds and content in `game/` and `config/`:
   ```java
   enum ScreenKind { FEED_DOG("DAR COMIDA", FeedDog::new), FEED_CAT("O GATO", FeedCat::new); ... }
   ```
   Each `FeedDog extends Screen` (the gamekit base, ex-Bonus) and receives a `ScreenHost` (outbox, coins, viewW).
3. Reuse modules without writing them: `input.TouchTracker` + `TouchEventMapper` for taps, `input.TapTargets` for moving animals,
   `text.LineCatalog` with its own `assets/lines/*.properties`, `progress.ProgressStore` + its own small codec,
   `flow.Transition` and `flow.ClearCard` for the level end, `render.PixelFont`/`HdCanvas` for text and the 16/32 bit look,
   `audio` adapter with its own `Sfx` table.
4. Write only game-specific code: the 2 screens' rules, their views, the art, the content lists.
5. Tests from day one: run `ScreenContract.contract("FeedDog", FeedDog::new)` (idle child finishes, progress in [0,1], title
   upper case), plus its own rule tests; the gamekit tests run unchanged in the same `test.sh`.
6. Before writing anything new, check gamekit's module list (section 18.10). If a needed piece exists only inside G12k/G11k
   and is now needed by a third game, that is the moment to extract it (18.7 step 4).

---

## 8. Decisions for the owner (NEEDS USER DECISION, collected)

1. Where gamekit lives: monorepo with G12k + G11k + gamekit (recommended), submodule/subtree, or copy with a version header.
2. Release signing: keep debug-signed sideload builds, or prepare a Play Store keystore now.
3. `scripts/.t_flight.sh`: delete, or replace with a `--only` option in `test.sh`.
4. Save format: keep the current SharedPreferences keys forever, or migrate once to a single codec string like G11k (with a test
   that old keys still load).
5. Sound ids: enum (safer) or int holder class (zero boxing change); both remove the dependency on `Game`.
6. Config as Java constants now (recommended) vs data files (JSON/properties) now.
7. Whether a third game is planned soon; it decides when to go from shared folder (phase B) to versioned library (phase D).
