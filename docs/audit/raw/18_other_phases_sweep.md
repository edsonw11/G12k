# 18. Other phases sweep: stages and bonuses (read only)

Scope: the 10 stages (FarmRideStage with its View and Art, BridgeStage, BoatStage, DiveStage with DiveCombat, CityRideStage, MonsterStage, SpaceStage, MoonStage, BossStage, FineStage) and the bonus classes from `Bonuses.create` (switch at `Bonuses.java:30-48`). Paths below are relative to `android/app/src/main/java/com/g12k/papai/` unless marked otherwise.

Bonus class mapping (from `Bonuses.java`): PETS = `FeedPetsBonus`, ENGLISH and SPANISH = `LanguageBonus` (en / es), CAR = `CarPuzzleBonus`. Extra class found in the same switch, not requested but swept: `LettersBonus` (`Bonuses.java:47`).

Legend:
- Status is `OK`, `PROBLEM` or `UNKNOWN`. Each row is tagged `VERIFIED` (read in code, by grep or by viewing the lines) or `UNKNOWN`.
- (a) Button style: a big or opaque plate, or a button with Portuguese text, instead of the small see-through round style (`MotoButtonLayout`, `ControlsOverlay`, `input/ActionButtonLayout`).
- (b) Pixel text or sprites in 32 bit mode.
- (c) Hard-coded Portuguese UI or speech text, not from `assets/lines`.
- (d) Two or more speech, voice or sound calls issued in the same code block (same frame). Voice queues words (`Voice.say`, queue mode, `MAX_QUEUE`), so they play back to back, and speech bubbles queue in `Speech`.
- (e) A gameplay that is a single tap or a single repeated action. Duration is given when a constant exists in code.

Method notes: greps over the 70 files listed in the scope, plus reads of `ControlsOverlay.java`, `MotoButtonLayout.java`, `Speech.java`, `Voice.java`, `PixelFont.java`, `Renderer.java:158-180`, `HdCanvas.java` and the drawing code of the answer buttons. The `(e)` judgement comes from each class javadoc (read) and is marked as such. Resource check: `res/drawable-nodpi` listing (514 files).

Global findings for (b):
- VERIFIED: `PixelFont.java:105` draws every text in an `HdCanvas` with the smooth atlas (`if (smooth != null && c instanceof HdCanvas)`), so `Pix.text` (`Pix.java:203`) is smooth in 32 bit mode on every screen. Caveat: the branch depends on `smooth != null`; the loader was not read, so a null case is UNKNOWN.
- VERIFIED: `Renderer.java:158-177` loads every sprite through `load()`, which attaches `_hd` and `_hd4` twins. Listing of `res/drawable-nodpi`: every base sprite has both twins. The only names without a `_hd` / `_hd4` twin are `font`, `font_x4`, `font_x8` (font atlases, used by `PixelFont`).
- VERIFIED: no other `BitmapFactory` decode of sprites in the papai package, except `DevPanelView.java:109` and `NoteEditorActivity.java:65` (dev and note tools, not game screens).
- Therefore (b) is OK for every screen in scope.

Global finding for (c) lines:
- VERIFIED: stage titles are returned as hard-coded strings by `title()` (`Renderer.java:141` draws `b.title()`). Bonus titles do come from lines (`assets/lines/lines_pt.properties:4-19`, keys `bonus.*.title`). Stage titles are not from lines.

---

## Stages

### 1. FarmRideStage (FarmRideStage.java, FarmRideStageView.java, FarmRideArt.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | PROBLEM, VERIFIED | Bell button `FarmRideArt.java:436-446` is an opaque ball, `px.ball(c, cx, cy, 14, 0xFF4A5A8A)` at `:437`, not see-through; drawn from `FarmRideStageView.java:328` (`FarmRideArt.bell(px, c, bx, by, ...)`), with a halo `0x33FFE04A` at `:331`. No text. |
| (b) | OK, VERIFIED | Global (see above). |
| (c) | PROBLEM, VERIFIED | Title `FarmRideStage.java:206` `"TRATOR!" : "CARROÇA!"`; pops `:339` `"CÓ CÓ CÓ!"`, `:456` `"FORTE! +1"`, `:504` `"OVO! +2"`, `:509` `"MAÇÃ!" : "CENOURA!"`; view `FarmRideStageView.java:276` `"BIP BIP!" : "DLIM DLIM!"`. Speech lines do come from `Lines.get` (`:329-489`). |
| (d) | PROBLEM, VERIFIED | `FarmRideStage.java:371-372` `say("en", EN[labelKind])` and `say("es", ES[labelKind])` in the same block. |
| (e) | OK, judgement from javadoc | Hold right to go faster, tap left to hop, bell tap. `LENGTH_SECONDS = 70f` (`FarmRideStage.java:24`). |

### 2. BridgeStage (BridgeStage.java, BridgeStageView.java, BridgeArt.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code in the Bridge files (grep). Hint `BridgeStageView.java:237` is text, not a button. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | Title `BridgeStage.java:109` `"A PONTE!"`; pop `:375` `"TCHIBUM!"`; `word("FISH", "PEZ", true)` at `:240`, `:395`, `word("BIRD", "PÁJARO", true)` `:255`, `:489`, `word("BRIDGE", "PUENTE", true)` `:290`, `word("WATER", "AGUA", true)` `:378`, `word("TURTLE", "TORTUGA", true)` `:401`, `word("CRAB", "CANGREJO", true)` `:513`. View hint `BridgeStageView.java:237` `"TAP"` is English, hard-coded. |
| (d) | PROBLEM, VERIFIED | `BridgeStage.java:563-564` `say("en", en)` and `say("es", es)` in the same block (inside `word`). |
| (e) | PROBLEM, judgement from javadoc | "One tap jumps"; hold longer for a higher jump. Single tap or hold action. Duration: UNKNOWN (length from `PLANKS`, value not read, `:23-25`). |

### 3. BoatStage (BoatStage.java, BoatStageView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button in the boat files (grep). |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | `BoatStage.java:20` `TITLES = {"LANCHA!", "VELEIRO!", "BALSA!"}`; `:133` `word("BOAT", boat == SAILBOAT ? "VELERO" : "BARCO")`; `:134` `"MAR"`; `:647-656` `"DELFÍN"`, `"PEZ"`, `"TORTUGA"`, `"BALLENA"`; view `BoatStageView.java:237-238` `"ESTÁTUA DA LIBERDADE"`, `"NOVA YORK"`. |
| (d) | PROBLEM, VERIFIED | `BoatStage.java:638-639` `say("en", "THE STATUE OF LIBERTY")` / `say("es", ...)` in the same block; `:676-677` `say("en", w[0])` / `say("es", w[1])`. |
| (e) | PROBLEM, judgement from javadoc | "Every tap is a jump (a flap on the water)"; one action only. Duration: UNKNOWN (no seconds total; `AUTO_AFTER = 4f` at `:37` is the idle hop). |

### 4. DiveStage and DiveCombat (DiveStage.java, DiveStageView.java, DiveCombat.java, DiveCombatArt.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | PROBLEM, VERIFIED | Harpoon button `DiveCombatArt.java:108-117`: opaque ball `px.ball(c, cx, cy, 15, face)` at `:110`, solid faces, Portuguese label `px.text(c, "ARPÃO", cx, cy + 5, 1, 0xFFFFFFFF)` at `:115`. Placed by `DiveStageView.java:198` (`fireButton(c, px, w - 26, 150, ...)`). |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | Title `DiveStage.java:77` `"MERGULHO!"`; words `DiveStage.java:504-516` `"ESTRELA DE MAR"`, `"CABALLITO DE MAR"` (PT column), `:469` `showWord("SHARK", "TIBURÓN")`; `DiveCombat.java:92` `"ARPÓN"`, `:162` `"PEZ GLOBO"`, `:175` `"TIBURÓN"`, `:237` `"TESORO"`; art `DiveCombatArt.java:131` `"TUBARÃO"`. |
| (d) | PROBLEM, VERIFIED | `DiveStage.java:526-527` `say("en", en)` / `say("es", es)` in the same block. |
| (e) | PROBLEM, judgement from javadoc | First half: "every tap is one swim stroke up" (single repeated action). Second half: one harpoon shot button (`DiveCombat.java:244`). Duration: UNKNOWN (`LENGTH = 1500f` is distance, `RIDE_TIME = 5f` is a ride, not a total). |

### 5. CityRideStage (CityRideStage.java, CityRideStageView.java, CityRideArt.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button in city files (grep). |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | Titles `CityRideStage.java:19` `"BICICLETA!"`, `"TRICICLO!"`, `"MOTO!"`, `"MONSTRÃO!"`, `"SUPER PICAPE!"`; pops `:398` `"GIRO! +2"`, `:431` `"CRASH! +"`, `:441` `"SPLASH!"`; view `CityRideStageView.java:211` `"CRASH!"`, `CityRideArt.java:404` `"UI!"`. |
| (d) | PROBLEM, VERIFIED | `CityRideStage.java:504-505` `say("en", EN[l.id])` and `say("es", ES[l.id])` in the same block. |
| (e) | OK, judgement from javadoc | Hold right to go faster, tap left to jump. `SECONDS = 66f` (`CityRideStage.java:18`). |

### 6. MonsterStage (MonsterStage.java, MonsterStageView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button in monster files (grep). |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | Title `MonsterStage.java:60` `"CAÇA MONSTROS!"`; floats `:172` `"BONK!"`, `:190` `"POOF!"`, `:384` `"HIHI!"`. |
| (d) | PROBLEM, VERIFIED | `MonsterStage.java:262-263` `say("en", EN_COLORS[color])` / `say("es", ES_COLORS[color])`; `:278-279` `say("en", en.toString())` / `say("es", es.toString())`. |
| (e) | PROBLEM, judgement from javadoc | "A tapped monster goes POOF"; the only action is tap (big ones 2 or 3 taps). Duration: UNKNOWN (7 waves, no constant read). |

### 7. SpaceStage (SpaceStage.java, SpaceStageView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button in space files (grep). |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | Title `SpaceStage.java:87` `"NAVE ESPACIAL!"`; floats `:151` `"SUPER!"`, `:744` `"POOF!"`, `:924` `"META!"`, `:938` `"ESCUDO!"`, `:944` `"NAVE AMIGA!"`; words `:222` `word("ROCKET", "COHETE")`, `:276` `"GALAXIA"`, `:287` `"EXTRATERRESTRE"`, `:310` `"TIERRA"`, `:528` `"LUNA"`, `:543` `"SOL"`, `:649` `"METEORITO"`, `:676` `"PLANETA"`; view `SpaceStageView.java:254` `"SUPER!"`. |
| (d) | PROBLEM, VERIFIED | Countdown `SpaceStage.java:214-216`: `say("pt", "TRÊS, DOIS, UM!")`, `say("en", ...)`, `say("es", ...)` in the same block (three voices queued). Also `:1000-1001`. |
| (e) | OK, judgement from javadoc | Drag or hold to move, auto shoot. Constants: `COUNT_T = 3.9f`, `LIFT_T = 2.6f`, `LAND_T = 6f` (`SpaceStage.java:17-18`); total duration UNKNOWN. |

### 8. MoonStage (MoonStage.java, MoonStageView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | Jump button uses the good style: `MoonStageView.java:41` `ControlsOverlay.draw(..., "PULAR")` draws `ControlsOverlay.java` button (see-through disc, arrow, no label). Note: the `"PULAR"` argument is not drawn (`ControlsOverlay.button` ignores `label`), so the Portuguese string is dead code. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | Title `MoonStage.java:169` `"NA LUA!"`; `:560` `"VRUUM!"`, `:664` `"COMBO!"`, `:906` `"BOING!"`; words `:673` `"ESTRELLA"`, `:676` `"ROCA"`, `:770` `"COHETE"`, `:788` `"LUNA"`, `:868` `"CAMIONETA LUNAR"`, `:965-1214` (ASTRONAUTA, TIERRA, CRÁTER, CRISTAL, METEORO, ESPACIO); view `MoonStageView.java:296` `"CUIDADO!"`, `:297` `"METEOROS! PULA!"`, `:381` `"PICAPE LUNAR!"`, `:412` `"COMBO"`. |
| (d) | PROBLEM, VERIFIED | Countdown `MoonStage.java:883-885`: `say("pt", "TRÊS, DOIS, UM!")`, `say("en", ...)`, `say("es", ...)` in the same block. Also `:626-627` `say("en", wordEn)` / `say("es", wordEs)`. |
| (e) | OK, judgement from javadoc | Walk, jump, pads, combos, rover. Constants `LAND_T = 3f`, `RIDE_T = 7.5f`, `TRUCK_T = 9f`, `LENGTH = 4100f`; total UNKNOWN. |

### 9. BossStage (BossStage.java, BossStageView.java, BossArt.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button in boss files (grep). Tap anywhere throws. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | `BossStage.java:82` `String line1 = "MUAHAHA!"`; title `:117` `"O VILÃO!"`; `FRUIT_EN` / `FRUIT_ES` (`:33-34`) are EN and ES, not PT. |
| (d) | PROBLEM, VERIFIED (partial) | `BossStage.java:237` `sound(Game.S_LAUGH)` and `:243` `talk(0, s)` close together (laugh and speech bubble for the same event; the method was not fully read). Laugh gap guard `LAUGH_MIN_GAP = 4f` at `:94`. |
| (e) | OK, judgement from javadoc | Tap to throw (auto aim), hold to walk and dodge; `TAP_TIME = 0.25f` (`:25`). Total UNKNOWN. |

### 10. FineStage (FineStage.java, FineStageView.java, FineArt.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button in fine files (grep). Tapping vehicles honks. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | Title `FineStage.java:94` `"MULTA!"` (also `FineStageView.java:139` `"MULTA!"`); banner `FineStageView.java:150` `"DEVAGAR NA PRÓXIMA!"`. |
| (d) | PROBLEM, VERIFIED | `FineStage.java:244-245` `say("en", "POLICE")` / `say("es", "POLICÍA")`; `:252-253` `say("en", "TOW TRUCK")` / `say("es", "GRÚA")`. |
| (e) | PROBLEM, judgement from javadoc | Passive cutscene: "Taps make the current step go faster; tapping the vehicles honks them." Duration: VERIFIED, `DUR = {2.2f, 2.0f, 2.0f, 4.0f, 2.8f, 2.2f, 2.8f, 3.5f}` (`FineStage.java:15`), sum 21.5 s. |

---

## Bonuses

Titles of bonuses come from lines (`bonus.*.title`) for all of them, so titles are OK on (c). The rows below cover the rest of the screen text and speech.

### B1. TeethBonus (TeethBonus.java, TeethBonusView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code (grep). |
| (b) | OK, VERIFIED | Global. |
| (c) | OK, VERIFIED | No string literal in code (grep). |
| (d) | OK, VERIFIED | No `say` calls. |
| (e) | OK, judgement from javadoc | Drag brush, then drag glass. Duration: UNKNOWN. |

### B2. BedBonus (BedBonus.java, BedBonusView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code. |
| (b) | OK, VERIFIED | Global. |
| (c) | OK, VERIFIED | No PT literal (grep). |
| (d) | OK, VERIFIED | One `say` call (grep count 1), no multi-call block. |
| (e) | OK, judgement from javadoc | Drag blanket, pillow, teddy. Duration: UNKNOWN. |

### B3. ShowerBonus (ShowerBonus.java, ShowerBonusView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code. |
| (b) | OK, VERIFIED | Global. |
| (c) | OK, VERIFIED | No PT literal (grep). |
| (d) | OK, VERIFIED | No `say` calls. |
| (e) | OK, judgement from javadoc | Three stages: scrub, rinse, towel. Duration: UNKNOWN. |

### B4. HairBonus (HairBonus.java, HairBonusView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code. |
| (b) | OK, VERIFIED | Global. |
| (c) | OK, VERIFIED | No PT literal (grep). |
| (d) | OK, VERIFIED | One `say` call, no multi-call block. |
| (e) | PROBLEM, judgement from javadoc | One action repeated: comb strokes over tufts (`STROKES = 2`, `MIN_TUFTS = 8`, `MAX_TUFTS = 12` at `HairBonus.java:9-10`), then one tap on the mirror. Duration: UNKNOWN. |

### B5. DressBonus (DressBonus.java, DressBonusView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | PT names `DressBonus.java:15` `NAME = {"CAMISA", "SHORT", "MEIAS", "TÊNIS", "BONÉ", "MOCHILA"}`; spoken `DressBonus.java:117` `say("pt", NAME[piece])`. |
| (d) | OK, VERIFIED | One `say` per piece. |
| (e) | OK, judgement from javadoc | Drag pieces onto the boy, with colour choice. Duration: UNKNOWN. |

### B6. MealBonus (MealBonus.java, MealBonusView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | PT food names `MealBonus.java:24-27` (`"LEITE"`, `"PÃO"` ...); spoken `:280` `say("pt", NAME[food[i]])`, `:289` `say("pt", ... NAME[wantOf(d)])`, `:344` `say("pt", "SOBREMESA")`, `:375` `say("pt", "HUMMM")`; view `MealBonusView.java:292` `px.text(c, MealBonus.NAME[f], ...)`, `:420` `"HUMMM!"`, `:426` `"SOBREMESA!"`. |
| (d) | UNKNOWN | `say` calls at `:280` and `:289` are in different branches or methods (not read in full). |
| (e) | OK, judgement from javadoc | Drag food to each person, then dessert round. Duration: UNKNOWN. |

### B7. WakeBonus (WakeBonus.java, WakeBonusView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | `WakeBonus.java:21-23` `W_CLOCK = {"DESPERTADOR", ...}`, `W_SUN = {"SOL", ...}`, `W_MORNING = {"BOM DIA!", ...}`; banner `WakeBonusView.java:44` draws `b.words`; speech `WakeBonus.java:292` `say("pt", w[0])`. |
| (d) | PROBLEM, VERIFIED | `WakeBonus.java:290-292` `say("en", w[1])`, `say("es", w[2])`, `say("pt", w[0])` in the same block. |
| (e) | OK, judgement from javadoc | Tap clock, tap boy, drag curtains. `WORD_TIME` used at `WakeBonusView.java:44`, value UNKNOWN. |

### B8. SleepBonus (SleepBonus.java, SleepBonusView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | `SleepBonus.java:27-29` `"SOL"`, `"LUA"`, `"ESTRELA"` (PT column); `:30` `W_NIGHT = {"BOA NOITE!", ...}`. |
| (d) | PROBLEM, VERIFIED | `SleepBonus.java:378-380` `say("en", W_NIGHT[1])`, `say("es", W_NIGHT[2])`, `say("pt", W_NIGHT[0])` in the same block. |
| (e) | OK, judgement from javadoc | Drag pajamas, teddy, blanket, page taps, lamp tap. Duration: UNKNOWN. |

### B9. FeedPetsBonus (FeedPetsBonus.java, FeedPetsBonusView.java) (ENUM key PETS)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED (low) | Hard-coded speech and labels, not from lines: `FeedPetsBonus.java:229-230` `say("en", "DOG")`, `say("es", "PERRO")`; `FeedPetsBonusView.java:487-488` `px.text(c, "DOG", ...)`, `"PERRO"`; `:495` `"AU AU!"`. No PT word except the onomatopoeia. |
| (d) | PROBLEM, VERIFIED | `FeedPetsBonus.java:227-228` `sound(Game.S_TALK_LO)` and `sound(Game.S_MEOW)`, followed by `:229-230` say en/es, same block. `:142-143` `sound(Game.S_TALK_LO)` and `sound(Game.S_TALK_HI)` back to back. |
| (e) | OK, judgement from javadoc | Drag bag, drag bottle, tap dog. Duration: UNKNOWN. |

### B10. LanguageBonus (LanguageBonus.java, LanguageBonusView.java, WordArt.java) (ENUM keys ENGLISH and SPANISH)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code in the language files (grep). Picture cards are not action buttons. |
| (b) | OK, VERIFIED | Global. |
| (c) | UNKNOWN | Word table is in code: `Words.java:41` static block with PT, EN and ES columns (`Words.java:37` `add(cat, id, pic, pt, en, es)`). Speech uses only `en` and `es` (`LanguageBonus.java:195-224`). Whether the PT column is drawn: UNKNOWN (not read). |
| (d) | UNKNOWN | `say(lang, target.in(lang))` at `:195`, `:201`, `:218`, `:224` (one per branch); `:251` `say(l.lang, l.text)` is inside a loop (not read in full). |
| (e) | PROBLEM, judgement from class and rules | Five rounds (`ROUNDS = 5`, `LanguageBonus.java:16`), each round is "listen and tap" or "find the picture": one tap action per round. Duration: UNKNOWN. |

### B11. MemoryBonus (MemoryBonus.java, MemoryBonusView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code. |
| (b) | OK, VERIFIED | Global. |
| (c) | OK, VERIFIED | No PT literal (grep). |
| (d) | OK, VERIFIED | No `say` calls. |
| (e) | PROBLEM, VERIFIED (constants) and judgement | Only action: tap a card, find pairs. `PEEK = 2f` (`MemoryBonus.java:12`), `MISMATCH_SHOW = 0.9f` (`:13`). Total duration UNKNOWN. |

### B12. CarPuzzleBonus (CarPuzzleBonus.java, CarPuzzleBonusView.java) (ENUM key CAR)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED (low) | Hard-coded EN and ES names, not lines: `CarPuzzleBonus.java:17-18` `NAME_EN`, `NAME_ES`; `:211` `say("en", NAME_EN[kind])`; view `CarPuzzleBonusView.java:251` `"BUS"`, `:476` `"BIP BIP!"`, `:604-605` name labels. No PT literal. |
| (d) | OK, VERIFIED | One `say` in its block (`:211`). |
| (e) | OK, judgement from javadoc | Drag pieces to the glowing spots. Duration: UNKNOWN. |

### B13. MathBonus (MathBonus.java, MathBonusView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | PROBLEM, VERIFIED (judgement) | Answer cards: opaque coloured plates `MathBonusView.java:165` `px.roundBox(c, r[0] + dx, r[1], r[2], r[3], 6, color)` with a number, not see-through. Digits only, not PT text. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | PT number words `MathBonus.java:25` `PT = {"ZERO", "UM", "DOIS", ...}`; spoken `:348`, `:416`, `:424`, `:486` `say("pt", PT[...])`. Questions use `Lines.get` (`:171-183`). |
| (d) | UNKNOWN | Two `say("pt", ...)` at `:416` and `:424` in one method; loop context not read. |
| (e) | PROBLEM, judgement from javadoc | Tap the answer; 3 rounds per screen. Duration: UNKNOWN. |

### B14. NumbersBonus (NumbersBonus.java, NumbersBonusView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | PROBLEM, VERIFIED (judgement) | Digit buttons: opaque plates `NumbersBonusView.java:101` `px.roundBox(c, r[0] + dx, r[1], r[2], r[3], 6, color)`, with words when `LISTEN`. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | Hard-coded speech `NumbersBonus.java:135` and `:281` `"CUÁNTOS HAY?"` / `"HOW MANY?"`; PT speech `:294` `say("pt", PT[answer])`; PT array `:21-22`; view `NumbersBonusView.java:44` `"ESPAÑOL"` / `"ENGLISH"`. |
| (d) | UNKNOWN | `:135` is a delayed `later(0.5f, ...)`; `:281` and `:294` in different branches (not read in full). |
| (e) | PROBLEM, judgement from javadoc | Hear and tap, count and tap, pop balloons: all tap actions. Duration: UNKNOWN. |

### B15. PopBonus (PopBonus.java, PopBonusView.java, PopField.java, PopShooter.java) (ENUM key POP)

| Type | Result | Evidence |
|---|---|---|
| (a) | OK, VERIFIED | No button code (grep); the cannon is a tap target. |
| (b) | OK, VERIFIED | Global. |
| (c) | OK, VERIFIED | No PT literal in code (grep); speech from lines (`say` count 5, lines count 5). |
| (d) | UNKNOWN | `say` count 5 in `PopBonus.java`; `FIRST_SAY = 0.7f`, `SAY_DELAY = 1.1f`, `REPEAT_EVERY = 9f` (`:17`) suggest timed spacing; not verified per call. |
| (e) | PROBLEM, VERIFIED (constants) and judgement | One tap fires the cannon at the nearest target; 2 rounds (`ROUNDS = 2`, `:16`). Duration: `CALM_AFTER = 6f`, `WRONG_TIME = 1.4f`; total UNKNOWN. |

### B16. LettersBonus (extra, from `Bonuses.java:47`) (LettersBonus.java, LettersBonusView.java)

| Type | Result | Evidence |
|---|---|---|
| (a) | PROBLEM, VERIFIED (judgement) | Letter answer cards: opaque plates `LettersBonusView.java:120-126` `px.roundBox(...)` with a word, same style as B13 and B14. |
| (b) | OK, VERIFIED | Global. |
| (c) | PROBLEM, VERIFIED | PT words `LettersBonus.java:62-67` `extra("x_star", "ESTRELA", ...)`, `"UVA"`, `"OVO"`, `"IGLU"`, `"SOMBRINHA"`, `"SORVETE"`; speech `:254` `"COMO EMPIEZA?"`, `:255` `"COM QUE LETRA COMEÇA?"`, `"WHAT LETTER DOES IT START WITH?"`. |
| (d) | UNKNOWN | `:251` `say(l.lang, l.text)` is in a loop; not read in full. |
| (e) | OK, judgement from javadoc | Tap the answer, then trace the big letter with a finger. Duration: `TRACE_MAX`, `ADVANCE_AT` (values UNKNOWN). |

---

## Ranking

### 10 worst offenders

1. DiveStage (`DiveCombatArt.java:110-115`): opaque harpoon button with `"ARPÃO"` label, plus PT title `DiveStage.java:77` and PT word pairs. Hits (a), (c).
2. MoonStage (`MoonStage.java:883-885`, `MoonStageView.java:296-297`): triple voice countdown in PT, EN and ES, PT banners "CUIDADO!" and "METEOROS! PULA!". Hits (c), (d).
3. SpaceStage (`SpaceStage.java:214-216`): triple voice countdown, many PT floats and words. Hits (c), (d).
4. FineStage (`FineStage.java:15`): 21.5 s passive cutscene with taps only, PT title `FineStage.java:94`, en/es pairs `:244-253`. Hits (c), (d), (e).
5. MealBonus (`MealBonus.java:24-35`, `:344`, `:375`): PT names spoken and shown, "HUMMM!" and "SOBREMESA!" hard-coded. Hits (c).
6. WakeBonus (`WakeBonus.java:290-292`, `:21-23`): triple voice in EN, ES and PT, PT banner words. Hits (c), (d).
7. SleepBonus (`SleepBonus.java:378-380`, `:27-30`): triple voice, PT words. Hits (c), (d).
8. NumbersBonus (`NumbersBonus.java:135`, `:281`, `NumbersBonusView.java:44`): hard-coded speech and UI text, opaque digit plates. Hits (a), (c).
9. FarmRideStage (`FarmRideArt.java:437`, `FarmRideStage.java:206`, `:509`): opaque bell button, PT title and pops. Hits (a), (c), (d).
10. BossStage (`BossStage.java:82`, `:117`, `:237` and `:243`): hard-coded "MUAHAHA!" and "O VILÃO!", laugh and speech at the same event. Hits (c), (d).

Honourable mentions: BoatStage (`BoatStage.java:20`, `:647-656`, PT word pairs), MathBonus (`MathBonus.java:25`, PT speech, single tap), LanguageBonus (single tap, UNKNOWN on PT column).

### Defect types that repeat most

1. (c) hard-coded Portuguese text: 10 of 10 stages and about 9 bonuses (titles and labels in code, not lines).
2. (d) several voices or sounds in one block: 10 of 10 stages (en/es or pt/en/es pairs), plus WakeBonus, SleepBonus and FeedPetsBonus.
3. (e) single tap or single repeated action: 5 stages (Bridge, Boat, Monster, Fine, DiveStage first half) and 6 bonuses (Hair, Language, Memory, Math, Numbers, Pop).
4. (a) opaque or big buttons: 2 stage controls (FarmRide bell, Dive harpoon) and 3 answer-card screens (Math, Numbers, Letters). The Moon jump button is the good style.
5. (b) pixel text or sprites in 32 bit mode: none. Every screen uses the smooth text atlas and every sprite has `_hd` and `_hd4` twins.

### Counts

- Stages swept: 10 (including FarmRideStageView, FarmRideArt, DiveCombat, DiveCombatArt).
- Bonuses swept: 15 requested, plus LettersBonus (extra in `Bonuses.create`).
- UNKNOWN rows: LanguageBonus (c) and (d), MealBonus (d), NumbersBonus (d), MathBonus (d), PopBonus (d), LettersBonus (d), BossStage (d, partial), and most stage durations (e). Global (b) caveat: `PixelFont.java:105` depends on `smooth != null`.

No files were changed. No tests, builds or emulator were run.
