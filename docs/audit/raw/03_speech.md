# TASK 3: Speech and bubbles inventory (G12K, read-only audit)

Date: 2026-12-01. Scope: `android/app/src/main/java/com/g12k/papai/` and `android/app/src/main/assets/lines/`.
Method: source reading only. No code edited, no build, no emulator. Tags: VERIFIED = backed by a file:line I read or grepped. HYPOTHESIS = my judgment or estimate.

## (a) How the bubbles and the voice work

### a.1 Two line sources, one speech queue

| Piece | Where | What it does | Tag |
|---|---|---|---|
| `Speech.Line` (who, text, time, started) | `Speech.java:8-13` | One bubble. `who` 0 = companion, 1 = boy, 2 = third person in the trio (Bia in code, see a.6). | VERIFIED |
| `Speech.say(who, text, seconds)` | `Speech.java:22-28` | Appends to a FIFO list. No cap on length. | VERIFIED |
| `Speech.update(dt)` | `Speech.java:47-56` | Only the head line ticks. On first tick it adds a blip sfx `S_TALK_LO` (who 0) or `S_TALK_HI` (others). Removes the head when `time <= 0`. | VERIFIED |
| `Stage.talk(who, text)` | `Stage.java:101-103` | Bubble with default `1.4 s`. Used by all on-foot / vehicle stages and by `BossStage.tip`. | VERIFIED |
| `Game.speech.say(...)` direct calls | `Game.java:844-846, 855, 1769-1770`; `Pranks.java:209-210, 260-261, 275, 315-317, 330-331, 353-354, 369, 407, 444-445`; `SkateRide.java:204-206, 379-380, 552-554`; `RunGoals.java:115, 183, 215` | Same queue, custom seconds (0.7 to 1.8 s). | VERIFIED |
| `Game.updateTalk(dt)` | `Game.java:860-866`, called from `Game.update` at `Game.java:1157` | Ticks the queue. It runs after the transition gate at `Game.java:1145-1148`, so a transition pauses it too. | VERIFIED |
| `Game.currentLine()` | `Game.java:868-870` | Returns the head of the queue. | VERIFIED |
| Queue clears (cut the current line) | `Game.java:262, 596, 843, 854, 1768`; `Pranks.java:208, 259, 274, 314, 329, 352, 368, 443`; `SkateRide.java:203, 378, 551`; `RunGoals.java:114, 182, 214` | Every new companion reaction, vehicle boarding, prank step and skate trick calls `clear()` first. A line showing at that moment is cut off. | VERIFIED |
| Reaction gate | `Game.java:851-858` | `react(event)` returns while `reactCooldown > 0`. Sets cooldown 3 s, and 1.3 s on the line. Other calls set their own cooldown: 3.6 s in `vehicleTalk` (`Game.java:847`), 3.2 s on foot (`Game.java:1771`), and 1.5 to 3 s in `Pranks.java:211, 262, 276, 318, 355, 370, 446`. | VERIFIED |
| Reaction triggers | `Game.java:1412` (spring), `1428` (boost), `1524` (stomp), `1644` (bump) | Event sources for the companion reaction bubble. | VERIFIED |

### a.2 Drawing the bubble

- Drawn only in `Mode.PLAY` and when phase is not `CLEAR`: `Renderer.java:209`.
- Position (`Renderer.java:1233-1246`): in `DRIVE`/`STAGE` phases, or while boarding, the bubble sits at the top of the screen at `y=34`, at 33% / 67% / 50% of the width for who 0 / 1 / 2. On foot it sits above the character: `feetY - height - 6` (`who 0` uses companion height, `who 1` uses 20 px).
- Shape (`Renderer.java:1248-1265`): one line of pixel font, white rounded box with outline and a small tail. No wrapping. It is clamped to the screen edges, so a long line runs past the box edge.
- It is ~15 px high (`th = 15`, line 1249). It does not block input.

### a.3 Voice (TTS) for bubbles and for words

- `GameView.java:214-215`: every frame it plays `game.voice` (word cues, see a.5) and `talk.poll(game)` (bubble cues) through `Sounds.say`.
- `CharacterTalk.java:26-39`: returns a `Cue` once per new `Speech.Line` object (`line != lastLine`). Also returns the picker name as a cue when the game leaves `Mode.PICK` (lines 29-31). So every bubble is spoken once, in the same frame it appears.
- `Sounds.java:117-119` passes a `VoiceProfile` to `Voice.say`.
- `Voice.java:77-103`: skips if muted or not ready (line 78). Skips the same text within 1.5 s (line 80). Queue cap `MAX_QUEUE = 3`, then flush (lines 19-20, 97). Speaks lower-cased text (line 99). Speech rate and pitch come from the profile (lines 94-95).
- Language and voice choice: `Voice.java:41-43` maps `en` to en-US, `es` to es-ES, `pt` to pt-BR. Engine voice chosen by `profile.slot` (line 88). `VoicePicker.java:37-67` keeps only offline, installed, best-quality voices of the same country.
- The TTS never blocks play. Bubble timing (Speech) is independent of speech length: a line can vanish while its audio is still playing, and a long audio queue can lag behind the screen.

### a.4 Who has which voice

- `VoiceProfile.java:25` narrator (neutral). `:27-36` one profile per companion (papai, mamae, vovo_a, vovo_b, vovo, tia, pedro, bia). `:37` boy.
- `VoiceProfile.java:53-57` `ofBubble(bubbleWho, companion)`: who 1 = boy, who 2 = Bia (`Game.C_BIA`), who 0 = the picked companion, and Pedro's voice when the trio is picked (`C_TRIO` maps to `C_PEDRO`).
- Stage.java:100 comment says "2 is Beatriz (in the trio)". The code and `VoiceProfile.java:50-51` say Bia. The companion list has `BIA` (Companions.java:13) and `PRIMOS` labelled "OS 3" (Companions.java:14). Naming mismatch, not a bug in playback. VERIFIED.

### a.5 Words (voice only, no bubble)

- `Stage.say(lang, text)` (`Stage.java:96-98`) and `Bonus.say(lang, text)` (`Bonus.java:105-107`) add `{lang, text}` to `game.voice`. `GameView.java:214` speaks it as narration (no person profile, `Sounds.java:112-114`). No bubble. This is the EN/ES learning path.
- The EN/ES word strings are hard-coded in Java, not in the lines files. Literal `say("en"|"es", ...)` sites: 54 (grep count). Examples: `BoatStage.java:638`, `FlightStage.java:929-930`, `MonsterStage.java:262, 278`, `TaxiStage.java:534-535`.
- Learning word labels are drawn on screen with a timer next to these calls (for example `BoatStage.java:673-676` `labelEn/labelEs/labelT`, `DiveStage.java:503-506`, `BridgeStage.java:544-547`, `SpaceStage.java:997-1000`). These word labels are not in the lines catalog. VERIFIED.

### a.6 The lines catalog

- File: `assets/lines/lines_pt.properties`. 343 physical lines, 274 `key=value` entries (grep count after removing `#` comments). `lines_en.properties` and `lines_es.properties` also have exactly 274 keys, the same key set as pt (diff, VERIFIED).
- Parser: `LineCatalog.parse` (`LineCatalog.java:75-89`): skips blanks and `#`, splits on the first `=`.
- Lookup: `LineCatalog.get(key)` (`LineCatalog.java:32-36`): own language, then Portuguese, else the key string itself. Placeholders `{name}` filled by `fill` (`:55-72`).
- Install: `MainActivity.java:41` installs `new LineCatalog(new AssetLineSource(getAssets()), LineCatalog.DEFAULT_LANG)`. `DEFAULT_LANG = "pt"` (`LineCatalog.java:15`). So the app only ever loads `lines_pt.properties`. The `lines_en` and `lines_es` files are read only by `tests/LinesFilesTest.java:41-44, 143`. VERIFIED. Consequence: the English and Spanish translations of the bubbles exist but are never shown. Bubbles are always Portuguese in the app.
- Access: `Lines.get(key, pairs...)` (`Lines.java:26-35`). Desktop/test fallback reads the same files from `android/app/src/main/assets/lines` (`Lines.java:22`, `FileLineSource.java:11`).
- Companion lines: `Companions.java:5-15` gives each person four keys (spring, stomp, boost, bump). `Companion.line(event)` (`Companion.java:39-41`) resolves them. Event ids `Game.java:56`: `E_SPRING=0, E_STOMP=1, E_BOOST=2, E_BUMP=3`.

### a.7 Other speech mechanisms (not via the Speech queue)

1. **Boss bubble** (`BossStage.java:224-228` `bossSays`): only sets `line1`, `line2`, `lineT`. No sound, no voice call. Drawn by `BossStageView.java:175-187` at the top. So boss lines are shown but NOT spoken. Callers: `BossStage.java:238, 670, 672, 692, 716` (laugh, taunt, angry, defeat, retreat). VERIFIED.
2. **Taxi passenger bubble** (`TaxiStage.java:21-26` `PT_LINE`, `TYPE_LINE`, hard-coded Portuguese; `:161-162`, `:519-520`, `:542` set `bubble` and `bubbleT`). Drawn by `TaxiStageView.java:315-319`. Not in the catalog, not spoken. VERIFIED.
3. **Transition caption card** (`Transition.java:8-79`): closes the screen in 0.45 s, holds 1.0 s with the caption, opens in 0.45 s. Total 2.9 s (`:9-10`). Caption drawn by `Renderer.java:246-260`. While `transition.active()` the whole `Game.update` returns early (`Game.java:1145-1148`), so this is the only blocking speech-like element. Callers: `Game.java:322, 538, 558, 561, 763, 1744`, `Game.java:775` (stage names), `BonusFlow.java:52-108` (`launch` at `:157`). VERIFIED.
4. **Prank shout** (`PrankView.java:10-17`): the victim's shout text drawn in the scene for 1.6 s after firing (`Pranks.fireTime`). Not spoken, not a bubble. Keys `prank.*.shout` come from `PrankKind.java:9-15`. VERIFIED.
5. **Prank walk stop** (`Game.java:1253-1254`): `speed = 0` while `pranks.target != null && grounded` ("waiting in front of the prank"). The child must tap. This is a gameplay stop, not caused by the bubble, but the plan bubbles appear during it. VERIFIED.
6. **Screen title and prompt text** (on screen, not spoken): `Renderer.java:140` draws `b.title()` at the top of every bonus. `PopBonusView.java:70-71` draws `b.prompt()`. `PopBonus.java:40, 52` supply the keys. VERIFIED.
7. **Drive and stage banners** (hard-coded Portuguese, not in the catalog): `Drive.java:323-334, 372-377, 1248, 1302, 1430, 1482, 1499, 1527` ("DECOLAR!", "JIPE!", "FAIXA FECHADA!", ...). `Drive.java:1844-1847` `say(en, es)` adds voice words. Not part of the lines catalog. VERIFIED.

### a.8 Hard-coded text outside the catalog (count)

- Portuguese strings spoken or shown without the catalog: `say("pt", "...")` sites in `PopBonus.java:130-133`, `MoonStage.java:819`, `SpaceStage.java:214`, `MealBonus.java:344, 375`, plus `shout("...")` banners in `SkateRide.java:202, 513, 523, 526`. VERIFIED.
- Other hard-coded text: taxi passenger lines (a.7.2), Drive banners (a.7.7), stage word labels, `FlightStage` landMsg ("OUTRA VOLTA!", "POUSO PERFEITO!"), pop-up text (`FarmRideStage.java:328` "+2", `Pranks.java:157` "RISCA!", `Pranks.java:304` payoff). VERIFIED by grep.
- Consequence for translation: the lines catalog covers 274 keys, but a meaningful share of the on-screen and spoken words sits in Java.


## (b) Every line key, grouped by prefix

Generated from `grep -rnF` over `android/app/src/main/java/com/g12k/papai` for each of the 274 keys in `lines_pt.properties` (VERIFIED). Columns: key, Portuguese text, Java call site(s) as file:line, screen, speaker (who: companion = the picked person, boy, Bia = trio third voice, narrator, boss, victim), output (bubble, spoken, both, or silent), and whether the line blocks play. Keys with no call site would show NO JAVA SITE: none found.

Count check: the grep over all Java files finds a call site for all 274 keys. The lines of `Lines.java` and `LineCatalog.java` are doc comments and are excluded.

| Prefix | Keys |
|---|---|
| bonus | 36 |
| companion | 36 |
| flow | 7 |
| game | 12 |
| prank | 35 |
| run | 4 |
| skate | 9 |
| stage | 135 |
| **total** | **274** |

### bonus (36 keys)

| Key | Portuguese text | Java call site(s) | Screen | Speaker | Output | Blocks play? |
|---|---|---|---|---|---|---|
| `bonus.bed.good_morning` | BOM DIA! | BedBonus.java:287 | Bonus screen: BedBonus | narrator | voice only (no bubble) | no |
| `bonus.bed.title` | ARRUMAR A CAMA | BedBonus.java:70 | Bonus screen: BedBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.car.title` | MONTAR O CARRO | CarPuzzleBonus.java:111 | Bonus screen: CarPuzzleBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.dress.title` | VESTIR A ROUPA | DressBonus.java:78 | Bonus screen: DressBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.hair.pretty` | QUE LINDO! | HairBonus.java:134 | Bonus screen: HairBonus | narrator | voice only (no bubble) | no |
| `bonus.hair.title` | PENTEAR O CABELO | HairBonus.java:61 | Bonus screen: HairBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.language.en_title` | INGLÊS: ACHE A FIGURA | LanguageBonus.java:53 | Bonus screen: LanguageBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.language.es_title` | ESPANHOL: ACHE A FIGURA | LanguageBonus.java:53 | Bonus screen: LanguageBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.letters.title` | LETRAS E SONS! | LettersBonus.java:116 | Bonus screen: LettersBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.math.add` | {a} MAIS {b}. QUANTOS SÃO? | MathBonus.java:171 | Bonus screen: MathBonus | narrator | voice only (question read aloud, no bubble) | no |
| `bonus.math.add_title` | VAMOS SOMAR! | MathBonus.java:67 | Bonus screen: MathBonus | narrator | voice only (question read aloud, no bubble) | no |
| `bonus.math.count` | QUANTOS TEM? | MathBonus.java:187 | Bonus screen: MathBonus | narrator | voice only (question read aloud, no bubble) | no |
| `bonus.math.count_title` | VAMOS CONTAR! | MathBonus.java:67 | Bonus screen: MathBonus | narrator | voice only (question read aloud, no bubble) | no |
| `bonus.math.missing` | {a} MAIS QUANTOS DÃO {sum}? | MathBonus.java:183 | Bonus screen: MathBonus | narrator | voice only (question read aloud, no bubble) | no |
| `bonus.math.more` | QUAL GRUPO TEM MAIS? | MathBonus.java:175 | Bonus screen: MathBonus | narrator | voice only (question read aloud, no bubble) | no |
| `bonus.math.nudge` | CONTA COMIGO! | MathBonus.java:378 | Bonus screen: MathBonus | narrator | voice only (question read aloud, no bubble) | no |
| `bonus.math.take_end` | QUANTOS FICARAM? | MathBonus.java:179 | Bonus screen: MathBonus | narrator | voice only (question read aloud, no bubble) | no |
| `bonus.math.take_many` | {b} VOARAM. | MathBonus.java:179 | Bonus screen: MathBonus | narrator | voice only (question read aloud, no bubble) | no |
| `bonus.math.take_one` | UM VOOU. | MathBonus.java:179 | Bonus screen: MathBonus | narrator | voice only (question read aloud, no bubble) | no |
| `bonus.math.take_start` | TINHAM {a} PASSARINHOS. | MathBonus.java:179 | Bonus screen: MathBonus | narrator | voice only (question read aloud, no bubble) | no |
| `bonus.meal.full` | JÁ COMI | MealBonus.java:289 | Bonus screen: MealBonus | narrator | voice only (no bubble) | no |
| `bonus.meal.title_breakfast` | CAFÉ DA MANHÃ | MealBonus.java:43 | Bonus screen: MealBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.meal.title_dinner` | JANTAR | MealBonus.java:43 | Bonus screen: MealBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.meal.title_lunch` | ALMOÇO | MealBonus.java:43 | Bonus screen: MealBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.meal.want` | EU QUERO {food} | MealBonus.java:289 | Bonus screen: MealBonus | narrator | voice only (no bubble) | no |
| `bonus.memory.title` | JOGO DA MEMÓRIA | MemoryBonus.java:58 | Bonus screen: MemoryBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.numbers.title` | NÚMEROS! | NumbersBonus.java:71 | Bonus screen: NumbersBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.pets.title` | DAR COMIDA PARA O CACHORRO | FeedPetsBonus.java:59 | Bonus screen: FeedPetsBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.pop.letter_prompt` | ESTOURE A LETRA {label} | PopBonus.java:52 | Bonus screen: PopBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.pop.letter_title` | ESTOURA A LETRA! | PopBonus.java:40 | Bonus screen: PopBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.pop.word_prompt` | ESTOURE A PALAVRA {word} | PopBonus.java:52 | Bonus screen: PopBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.pop.word_title` | ESTOURA A PALAVRA! | PopBonus.java:40 | Bonus screen: PopBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.shower.title` | TOMAR BANHO | ShowerBonus.java:93 | Bonus screen: ShowerBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.sleep.title` | HORA DE DORMIR | SleepBonus.java:65 | Bonus screen: SleepBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.teeth.title` | ESCOVAR OS DENTES | TeethBonus.java:56 | Bonus screen: TeethBonus | - | on-screen title or prompt (not spoken) | no |
| `bonus.wake.title` | HORA DE ACORDAR | WakeBonus.java:51 | Bonus screen: WakeBonus | - | on-screen title or prompt (not spoken) | no |

### companion (36 keys)

| Key | Portuguese text | Java call site(s) | Screen | Speaker | Output | Blocks play? |
|---|---|---|---|---|---|---|
| `companion.aunt.boost` | VAMOS! | Companions.java:11 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.aunt.bump` | UPS! | Companions.java:11 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.aunt.spring` | IRADO! | Companions.java:11 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.aunt.stomp` | UHUUL! | Companions.java:11 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.bia.boost` | SUPER PODER! | Companions.java:13 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.bia.bump` | OPA! | Companions.java:13 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.bia.spring` | UHUUL! | Companions.java:13 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.bia.stomp` | TOMA ESSA! | Companions.java:13 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.cousins.boost` | CORRE, GENTE! | Companions.java:14 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.cousins.bump` | HAHAHA! | Companions.java:14 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.cousins.spring` | BAGUNÇA! | Companions.java:14 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.cousins.stomp` | TOMA! | Companions.java:14 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.dad.boost` | VOAAA! | Companions.java:6 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.dad.bump` | OPA! | Companions.java:6 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.dad.spring` | UHUU! | Companions.java:6 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.dad.stomp` | BOA, FILHO! | Companions.java:6 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.grandma_a.boost` | DEVAGAR, MENINO! | Companions.java:8 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.grandma_a.bump` | AI, AI, AI! | Companions.java:8 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.grandma_a.spring` | AI, MEU DEUS! | Companions.java:8 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.grandma_a.stomp` | MINHA NOSSA! | Companions.java:8 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.grandma_b.boost` | NÃO CORRE! | Companions.java:9 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.grandma_b.bump` | AI, MINHA NOSSA! | Companions.java:9 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.grandma_b.spring` | SOCORRO! | Companions.java:9 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.grandma_b.stomp` | CREDO, MENINO! | Companions.java:9 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.grandpa.boost` | EITA! | Companions.java:10 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.grandpa.bump` | AI, MINHAS COSTAS! | Companions.java:10 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.grandpa.spring` | OPA, OPA! | Companions.java:10 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.grandpa.stomp` | ISSO AÍ, CAMPEÃO! | Companions.java:10 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.mom.boost` | DEVAGAR! | Companions.java:7 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.mom.bump` | TUDO BEM? | Companions.java:7 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.mom.spring` | AI, FILHO! | Companions.java:7 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.mom.stomp` | CUIDADO! | Companions.java:7 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.pedro.boost` | CORRE! | Companions.java:12 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.pedro.bump` | HAHAHA! | Companions.java:12 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.pedro.spring` | ÉÉÉ! | Companions.java:12 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |
| `companion.pedro.stomp` | TOMA! | Companions.java:12 | Companion reaction (any on-foot stage) | companion | bubble + spoken (companion reaction) | no |

### flow (7 keys)

| Key | Portuguese text | Java call site(s) | Screen | Speaker | Output | Blocks play? |
|---|---|---|---|---|---|---|
| `flow.meal.breakfast` | HORA DO CAFÉ! | BonusFlow.java:105 | Passage cards between bonus screens | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `flow.meal.dinner` | HORA DO JANTAR! | BonusFlow.java:107 | Passage cards between bonus screens | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `flow.meal.lunch` | HORA DO ALMOÇO! | BonusFlow.java:106 | Passage cards between bonus screens | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `flow.night.title` | BOA NOITE! | BonusFlow.java:97, BonusFlow.java:98, BonusFlow.java:108 | Passage cards between bonus screens | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `flow.school.title` | NA ESCOLA! | BonusFlow.java:76 | Passage cards between bonus screens | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `flow.secret.title` | PORTA SECRETA! | BonusFlow.java:83 | Passage cards between bonus screens | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `flow.wake.next_day` | NO DIA SEGUINTE... | BonusFlow.java:52 | Passage cards between bonus screens | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |

### game (12 keys)

| Key | Portuguese text | Java call site(s) | Screen | Speaker | Output | Blocks play? |
|---|---|---|---|---|---|---|
| `game.banner.arrived` | CHEGAMOS! | Game.java:561 | Game: vehicle boarding, ride, arrival, stage passage | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `game.banner.gate_open` | PORTÃO ABERTO! | Game.java:558 | Game: vehicle boarding, ride, arrival, stage passage | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `game.banner.on_foot` | VAMOS A PÉ! | Game.java:1744 | Game: vehicle boarding, ride, arrival, stage passage | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `game.banner.ride_car` | VAMOS DE CARRO! | Game.java:322 | Game: vehicle boarding, ride, arrival, stage passage | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `game.banner.ride_jeep` | VAMOS DE JIPE! | Game.java:322 | Game: vehicle boarding, ride, arrival, stage passage | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `game.banner.to_school` | VAMOS PARA A ESCOLA! | Game.java:538 | Game: vehicle boarding, ride, arrival, stage passage | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `game.banner.to_school_again` | RUMO À ESCOLA! | Game.java:538, Game.java:763 | Game: vehicle boarding, ride, arrival, stage passage | - | title card via transition (game paused about 2.9 s) | YES, about 2.9 s |
| `game.ride.grab_some_fruit` | PEGA FRUTA! | Game.java:1770 | Game: vehicle boarding, ride, arrival, stage passage | boy | bubble + spoken | no |
| `game.ride.lets_make_some_mess` | VAMOS FAZER BAGUNÇA! | Game.java:846 | Game: vehicle boarding, ride, arrival, stage passage | Bia (trio) | bubble + spoken | no |
| `game.ride.lets_walk_call` | VAMOS A PÉ, {call}! | Game.java:1769 | Game: vehicle boarding, ride, arrival, stage passage | companion | bubble + spoken | no |
| `game.ride.riiight_name` | NÉÉÉ, {name}! | Game.java:845 | Game: vehicle boarding, ride, arrival, stage passage | boy | bubble + spoken | no |
| `game.ride.thats_it_right_call` | É ISSO AÍ, NÉ {call}? | Game.java:844 | Game: vehicle boarding, ride, arrival, stage passage | companion | bubble + spoken | no |

### prank (35 keys)

| Key | Portuguese text | Java call site(s) | Screen | Speaker | Output | Blocks play? |
|---|---|---|---|---|---|---|
| `prank.balloon.plan_boy` | QUAL EU USO? | PrankKind.java:12 | Trio pranks on foot | boy | bubble + spoken (prank setup) | no |
| `prank.balloon.plan_pedro` | O JARDINEIRO! | PrankKind.java:12 | Trio pranks on foot | companion | bubble + spoken (prank setup) | no |
| `prank.balloon.shout` | ESTOU TODO MOLHADO! | PrankKind.java:12 | Trio pranks on foot | victim | in-scene text over victim (not spoken) | no |
| `prank.chalk.plan_boy` | RISCA, RISCA, RISCA! | PrankKind.java:14 | Trio pranks on foot | boy | bubble + spoken (prank setup) | no |
| `prank.chalk.plan_pedro` | VAMOS DESENHAR! | PrankKind.java:14 | Trio pranks on foot | companion | bubble + spoken (prank setup) | no |
| `prank.chalk.shout` | UM MONSTRO! FUGIU! | PrankKind.java:14 | Trio pranks on foot | victim | in-scene text over victim (not spoken) | no |
| `prank.doorbell.plan_boy` | TOCA E CORRE! | PrankKind.java:9 | Trio pranks on foot | boy | bubble + spoken (prank setup) | no |
| `prank.doorbell.plan_pedro` | UMA CAMPAINHA! | PrankKind.java:9 | Trio pranks on foot | companion | bubble + spoken (prank setup) | no |
| `prank.doorbell.shout` | QUEM É? NINGUÉM?! | PrankKind.java:9 | Trio pranks on foot | victim | in-scene text over victim (not spoken) | no |
| `prank.laugh.boy_giggle` | IUPII! | Pranks.java:406 | Trio pranks on foot | companion + boy | bubble + spoken (laugh) | no |
| `prank.mime.plan_boy` | ESPUMA NELA! | PrankKind.java:13 | Trio pranks on foot | boy | bubble + spoken (prank setup) | no |
| `prank.mime.plan_pedro` | UMA ESTÁTUA... | PrankKind.java:13 | Trio pranks on foot | companion | bubble + spoken (prank setup) | no |
| `prank.mime.shout` | A ESTÁTUA ESTÁ VIVA! | PrankKind.java:13 | Trio pranks on foot | victim | in-scene text over victim (not spoken) | no |
| `prank.spider.plan_boy` | SOBE E DESCE! | PrankKind.java:11 | Trio pranks on foot | boy | bubble + spoken (prank setup) | no |
| `prank.spider.plan_pedro` | UMA ARANHA NO FIO! | PrankKind.java:11 | Trio pranks on foot | companion | bubble + spoken (prank setup) | no |
| `prank.spider.shout` | ARANHA DE BRINQUEDO! | PrankKind.java:11 | Trio pranks on foot | victim | in-scene text over victim (not spoken) | no |
| `prank.sprinkler.plan_boy` | LIGA O INTERRUPTOR! | PrankKind.java:15 | Trio pranks on foot | boy | bubble + spoken (prank setup) | no |
| `prank.sprinkler.plan_pedro` | O REGADOR! | PrankKind.java:15 | Trio pranks on foot | companion | bubble + spoken (prank setup) | no |
| `prank.sprinkler.shout` | QUE FRESQUINHO! | PrankKind.java:15 | Trio pranks on foot | victim | in-scene text over victim (not spoken) | no |
| `prank.talk.hahaha` | HAHAHA! | Pranks.java:315, Pranks.java:394, Pranks.java:406 | Trio pranks on foot | companion / companion + boy | bubble + spoken; bubble + spoken (laugh) | no |
| `prank.talk.he_saw_us_haha` | ELE NOS VIU! HAHA! | Pranks.java:353 | Trio pranks on foot | companion | bubble + spoken | no |
| `prank.talk.hehehe` | HIHIHI! | Pranks.java:316, Pranks.java:394 | Trio pranks on foot | boy / companion + boy | bubble + spoken; bubble + spoken (laugh) | no |
| `prank.talk.hohoho` | HOHOHO! | Pranks.java:317 | Trio pranks on foot | Bia (trio) | bubble + spoken | no |
| `prank.talk.it_got_everything_wet` | MOLHOU TUDO! | Pranks.java:407 | Trio pranks on foot | Bia (trio) | bubble + spoken | no |
| `prank.talk.nobody_saw_us` | NINGUÉM NOS VIU! | Pranks.java:353 | Trio pranks on foot | companion | bubble + spoken | no |
| `prank.talk.on_tiptoes` | NA PONTINHA DO PÉ! | Pranks.java:209 | Trio pranks on foot | Bia (trio) | bubble + spoken | no |
| `prank.talk.psst_hide` | PSIU! ESCONDE! | Pranks.java:331 | Trio pranks on foot | companion | bubble + spoken | no |
| `prank.talk.run` | CORRE! | Pranks.java:354 | Trio pranks on foot | boy | bubble + spoken | no |
| `prank.talk.shhh_on_tiptoes` | SHHH... NA PONTINHA! | Pranks.java:210 | Trio pranks on foot | companion | bubble + spoken | no |
| `prank.talk.shoo_shoo` | XÔ, XÔ! | Pranks.java:369 | Trio pranks on foot | boy | bubble + spoken | no |
| `prank.talk.we_will_come_back_later` | DEPOIS A GENTE VOLTA! | Pranks.java:275 | Trio pranks on foot | companion | bubble + spoken | no |
| `prank.talk.whee_whee_hide` | FIU FIU! ESCONDE! | Pranks.java:330 | Trio pranks on foot | Bia (trio) | bubble + spoken | no |
| `prank.whoopee.plan_boy` | SENTA AQUI, SENHOR! | PrankKind.java:10 | Trio pranks on foot | boy | bubble + spoken (prank setup) | no |
| `prank.whoopee.plan_pedro` | UMA ALMOFADA DE PUM! | PrankKind.java:10 | Trio pranks on foot | companion | bubble + spoken (prank setup) | no |
| `prank.whoopee.shout` | UI! QUE BARULHO! | PrankKind.java:10 | Trio pranks on foot | victim | in-scene text over victim (not spoken) | no |

### run (4 keys)

| Key | Portuguese text | Java call site(s) | Screen | Speaker | Output | Blocks play? |
|---|---|---|---|---|---|---|
| `run.a_flag` | UMA BANDEIRA! | RunGoals.java:215 | Run phase goals | companion | bubble + spoken | no |
| `run.almost_there` | QUASE LÁ! | RunGoals.java:215 | Run phase goals | companion | bubble + spoken | no |
| `run.back_to_the_flag` | VOLTA DA BANDEIRA! | RunGoals.java:115 | Run phase goals | companion | bubble + spoken | no |
| `run.word_well_done` | {word}! MUITO BEM! | RunGoals.java:183 | Run phase goals | companion | bubble + spoken | no |

### skate (9 keys)

| Key | Portuguese text | Java call site(s) | Screen | Speaker | Output | Blocks play? |
|---|---|---|---|---|---|---|
| `skate.again` | DE NOVO! | SkateRide.java:553 | Skate ride with Pedro | boy | bubble + spoken | no |
| `skate.can_i_have_a_turn` | ME DÁ UMA VOLTA? | SkateRide.java:554 | Skate ride with Pedro | Bia (trio) | bubble + spoken | no |
| `skate.hahaha` | HAHAHA! | SkateRide.java:380 | Skate ride with Pedro | boy | bubble + spoken | no |
| `skate.i_hit_everything` | ACERTEI TUDO! | SkateRide.java:552 | Skate ride with Pedro | companion | bubble + spoken | no |
| `skate.lets_skate` | BORA DE SKATE! | SkateRide.java:204 | Skate ride with Pedro | companion | bubble + spoken | no |
| `skate.that_was_radical` | FOI RADICAL! | SkateRide.java:552 | Skate ride with Pedro | companion | bubble + spoken | no |
| `skate.wait_for_me` | ESPERA POR MIM! | SkateRide.java:206 | Skate ride with Pedro | Bia (trio) | bubble + spoken | no |
| `skate.whoa_easy` | UPA! CALMA! | SkateRide.java:379 | Skate ride with Pedro | companion | bubble + spoken | no |
| `skate.yaaay` | UHUUUL! | SkateRide.java:205 | Skate ride with Pedro | boy | bubble + spoken | no |

### stage (135 keys)

| Key | Portuguese text | Java call site(s) | Screen | Speaker | Output | Blocks play? |
|---|---|---|---|---|---|---|
| `stage.boat.a_treasure` | UM TESOURO! | BoatStage.java:608 | Boat ride (on-foot stage) | companion | bubble + spoken | no |
| `stage.boat.i_jumped` | PULEI! | BoatStage.java:557 | Boat ride (on-foot stage) | boy | bubble + spoken | no |
| `stage.boat.look_at_the_sea_call` | OLHA O MAR, {call}! | BoatStage.java:132 | Boat ride (on-foot stage) | companion | bubble + spoken | no |
| `stage.boat.look_at_the_statue_of` | OLHA A ESTÁTUA DA LIBERDADE! | BoatStage.java:640 | Boat ride (on-foot stage) | companion | bubble + spoken | no |
| `stage.boat.the_whale_is_sleeping` | A BALEIA ESTÁ DORMINDO! | BoatStage.java:582 | Boat ride (on-foot stage) | boy | bubble + spoken | no |
| `stage.boat.watch_out_for_the_rocks` | CUIDADO COM AS PEDRAS! | BoatStage.java:585 | Boat ride (on-foot stage) | companion | bubble + spoken | no |
| `stage.boat.we_arrived_in_new_york` | CHEGAMOS EM NOVA YORK! | BoatStage.java:350 | Boat ride (on-foot stage) | companion | bubble + spoken | no |
| `stage.boss.angry_1` | AGORA EU FIQUEI | BossStage.java:672 | Boss fight (last phase) | boss | boss-only bubble (NOT spoken) | no |
| `stage.boss.angry_2` | BRAVO! | BossStage.java:672 | Boss fight (last phase) | boss | boss-only bubble (NOT spoken) | no |
| `stage.boss.come_on_call_throw_the` | VAMOS, {call}! JOGA A FRUTA! | BossStage.java:111 | Boss fight (last phase) | companion | bubble + spoken | no |
| `stage.boss.defeat` | NÃÃÃO! MINHA MÁQUINA! | BossStage.java:692 | Boss fight (last phase) | boss | boss-only bubble (NOT spoken) | no |
| `stage.boss.he_is_angry_watch_out` | ELE TÁ BRAVO! CUIDADO! | BossStage.java:673 | Boss fight (last phase) | companion | bubble + spoken | no |
| `stage.boss.laugh` | HA HA HA! | BossStage.java:238 | Boss fight (last phase) | boss | boss-only bubble (NOT spoken) | no |
| `stage.boss.lets_go_guys` | BORA, GENTE! | BossStage.java:112 | Boss fight (last phase) | Bia (trio) | bubble + spoken | no |
| `stage.boss.now_to_school` | AGORA PRA ESCOLA! | BossStage.java:731 | Boss fight (last phase) | boy | bubble + spoken | no |
| `stage.boss.retreat` | GRRR! EU VOLTO! | BossStage.java:716 | Boss fight (last phase) | boss | boss-only bubble (NOT spoken) | no |
| `stage.boss.taunt` | HUM! TOMA ISSO! | BossStage.java:670 | Boss fight (last phase) | boss | boss-only bubble (NOT spoken) | no |
| `stage.boss.tip_circle` | CUIDADO COM O CÍRCULO! | BossStage.java:619 | Boss fight (last phase) | companion | bubble + spoken (tip, 6 s gap) | no |
| `stage.boss.tip_wait` | ESPERA UM POUQUINHO! | BossStage.java:288 | Boss fight (last phase) | companion | bubble + spoken (tip, 6 s gap) | no |
| `stage.boss.we_did_it` | CONSEGUIMOS! | BossStage.java:727 | Boss fight (last phase) | companion | bubble + spoken | no |
| `stage.boss.yaaay_we_won` | UHUUL! GANHAMOS! | BossStage.java:732 | Boss fight (last phase) | Bia (trio) | bubble + spoken | no |
| `stage.bottle.come_on_pedro` | FORÇA, PEDRO! | BottleStage.java:404 | Bottle climb (on-foot stage) | Bia (trio) | bubble + spoken | no |
| `stage.bottle.glub_glub` | GLUB GLUB! | BottleStage.java:775 | Bottle climb (on-foot stage) | boy | bubble + spoken | no |
| `stage.bottle.go_pedro` | VAI, PEDRO! | BottleStage.java:379, BottleStage.java:404 | Bottle climb (on-foot stage) | Bia (trio) | bubble + spoken | no |
| `stage.bottle.got_it` | PEGUEI! | BottleStage.java:724 | Bottle climb (on-foot stage) | companion | bubble + spoken | no |
| `stage.bottle.i_am_coming_call` | JÁ VOU, {call}! | BottleStage.java:376 | Bottle climb (on-foot stage) | companion | bubble + spoken | no |
| `stage.bottle.i_am_hungry` | TÔ COM FOME! | BottleStage.java:373 | Bottle climb (on-foot stage) | boy | bubble + spoken | no |
| `stage.bottle.phew` | UFA! | BottleStage.java:596 | Bottle climb (on-foot stage) | companion | bubble + spoken | no |
| `stage.bottle.thank_you_name` | OBRIGADO, {name}! | BottleStage.java:782 | Bottle climb (on-foot stage) | boy | bubble + spoken | no |
| `stage.bottle.whooo` | EBAAA! | BottleStage.java:783 | Bottle climb (on-foot stage) | Bia (trio) | bubble + spoken | no |
| `stage.bridge.a_friendly_fish` | UM PEIXE AMIGO! | BridgeStage.java:376 | Bridge (on-foot stage) | companion | bubble + spoken | no |
| `stage.bridge.a_turtle` | UMA TARTARUGA! | BridgeStage.java:382 | Bridge (on-foot stage) | companion | bubble + spoken | no |
| `stage.bridge.lets_cross` | VAMOS ATRAVESSAR! | BridgeStage.java:272 | Bridge (on-foot stage) | companion | bubble + spoken | no |
| `stage.bridge.splash` | TCHIBUM! | BridgeStage.java:358 | Bridge (on-foot stage) | boy | bubble + spoken | no |
| `stage.bridge.the_beach` | A PRAIA! | BridgeStage.java:504 | Bridge (on-foot stage) | boy | bubble + spoken | no |
| `stage.bridge.we_arrived_at_the_beach` | CHEGAMOS NA PRAIA! | BridgeStage.java:307 | Bridge (on-foot stage) | companion | bubble + spoken | no |
| `stage.bridge.yay_again` | OBA! DE NOVO! | BridgeStage.java:407 | Bridge (on-foot stage) | boy | bubble + spoken | no |
| `stage.city.i_flew` | VOEI! | CityRideStage.java:307 | City ride: bike, moto, pickup | boy | bubble + spoken | no |
| `stage.city.lets_go_for_a_ride` | VAMOS PASSEAR, {call}! | CityRideStage.java:317 | City ride: bike, moto, pickup | companion | bubble + spoken | no |
| `stage.city.smash_everything` | ESMAGA TUDO! | CityRideStage.java:434 | City ride: bike, moto, pickup | boy | bubble + spoken | no |
| `stage.city.we_arrived_what_a_ride` | CHEGAMOS! QUE PASSEIO! | CityRideStage.java:345 | City ride: bike, moto, pickup | companion | bubble + spoken | no |
| `stage.city.whoa_jump_with_the_left` | OPA! PULA COM A TELA ESQUERDA! | CityRideStage.java:464 | City ride: bike, moto, pickup | companion | bubble + spoken | no |
| `stage.dive.lets_dive` | VAMOS MERGULHAR! | DiveStage.java:218 | Dive (on-foot stage) | companion | bubble + spoken | no |
| `stage.dive.what_a_cool_dive` | QUE MERGULHO LEGAL! | DiveStage.java:241 | Dive (on-foot stage) | companion | bubble + spoken | no |
| `stage.dive.wow_a_turtle` | UAU, UMA TARTARUGA! | DiveStage.java:365 | Dive (on-foot stage) | boy | bubble + spoken | no |
| `stage.farm.i_jumped` | PULEI! | FarmRideStage.java:464 | Farm ride | boy | bubble + spoken | no |
| `stage.farm.lets_ride_around_the_farm` | VAMOS PASSEAR NA FAZENDA! | FarmRideStage.java:355 | Farm ride | companion | bubble + spoken | no |
| `stage.farm.the_farmer_opened_up` | O FAZENDEIRO ABRIU! | FarmRideStage.java:329 | Farm ride | companion | bubble + spoken | no |
| `stage.farm.the_farmer_saw_us` | O FAZENDEIRO NOS VIU! | FarmRideStage.java:331 | Farm ride | companion | bubble + spoken | no |
| `stage.farm.watch_out_for_the_mud` | CUIDADO COM A LAMA! | FarmRideStage.java:489 | Farm ride | companion | bubble + spoken | no |
| `stage.farm.we_arrived_at_the_farm` | CHEGAMOS NA FAZENDA! | FarmRideStage.java:395 | Farm ride | companion | bubble + spoken | no |
| `stage.farm.whoa_tap_the_left_side` | OPA! TOQUE NA ESQUERDA PARA PULAR! | FarmRideStage.java:489 | Farm ride | companion | bubble + spoken | no |
| `stage.farm.whooo_how_cool` | UHUU! QUE LEGAL! | FarmRideStage.java:358 | Farm ride | boy | bubble + spoken | no |
| `stage.fine.lets_walk_call` | VAMOS A PÉ, {call}! | FineStage.java:290 | Police fine (van or fusca) | companion | bubble + spoken | no |
| `stage.fine.oh_no_our_car` | ÔÔÔ, NOSSO CARRO! | FineStage.java:287 | Police fine (van or fusca) | boy | bubble + spoken | no |
| `stage.fine.sorry_officer` | DESCULPA, SEU GUARDA! | FineStage.java:275 | Police fine (van or fusca) | companion | bubble + spoken | no |
| `stage.flight.careful_call` | CUIDADO, {call}! | FlightStage.java:1053 | Flight or helicopter | companion | bubble + spoken | no |
| `stage.flight.hold_on_tight_call` | SEGURA FIRME, {call}! | FlightStage.java:598 | Flight or helicopter | companion | bubble + spoken | no |
| `stage.flight.lets_try_again_the_gap` | VAMOS DE NOVO, A PASSAGEM FICOU MAIS LARGA! | FlightStage.java:705 | Flight or helicopter | companion | bubble + spoken | no |
| `stage.flight.look_at_the_beach` | OLHA A PRAIA! | FlightStage.java:932 | Flight or helicopter | boy | bubble + spoken | no |
| `stage.flight.oops_lets_try_again` | UI! VAMOS DE NOVO! | FlightStage.java:709 | Flight or helicopter | companion | bubble + spoken | no |
| `stage.flight.phew` | UFA! | FlightStage.java:970 | Flight or helicopter | boy | bubble + spoken | no |
| `stage.flight.poof_nobody_got_hurt` | PUF! NINGUÉM SE MACHUCOU! | FlightStage.java:709 | Flight or helicopter | companion | bubble + spoken | no |
| `stage.flight.the_tower_will_help_call` | A TORRE VAI AJUDAR, {call}! | FlightStage.java:707 | Flight or helicopter | companion | bubble + spoken | no |
| `stage.flight.tower_again_you_can_do` | TORRE: DE NOVO, VOCÊ CONSEGUE! | FlightStage.java:782 | Flight or helicopter | companion | bubble + spoken | no |
| `stage.flight.tower_brake_hold_the_screen` | TORRE: FREIA! SEGURA A TELA! | FlightStage.java:837 | Flight or helicopter | companion | bubble + spoken | no |
| `stage.flight.tower_line` | TORRE: {line} | FlightStage.java:860 | Flight or helicopter | companion | bubble + spoken | no |
| `stage.flight.tower_pt` | TORRE: {pt}! | FlightStage.java:243 | Flight or helicopter | companion | bubble + spoken | no |
| `stage.flight.we_landed` | POUSAMOS! | FlightStage.java:915 | Flight or helicopter | boy | bubble + spoken | no |
| `stage.flight.well_done_call` | MUITO BEM, {call}! | FlightStage.java:375 | Flight or helicopter | companion | bubble + spoken | no |
| `stage.flight.whoo_a_ring` | UHUU, UM ANEL! | FlightStage.java:1008 | Flight or helicopter | boy | bubble + spoken | no |
| `stage.flight.whooo` | UHUUU! | FlightStage.java:599 | Flight or helicopter | Bia (trio) | bubble + spoken | no |
| `stage.flight.yay` | OBA! | FlightStage.java:916 | Flight or helicopter | Bia (trio) | bubble + spoken | no |
| `stage.monsters.giant_splash` | SPLASH GIGANTE! | MonsterStage.java:151 | Monster hunt in the park | companion | bubble + spoken | no |
| `stage.monsters.look_little_monsters_in_the` | OLHA, MONSTRINHOS NO PARQUE! | MonsterStage.java:245 | Monster hunt in the park | companion | bubble + spoken | no |
| `stage.monsters.more_monsters` | MAIS MONSTROS! | MonsterStage.java:246 | Monster hunt in the park | boy | bubble + spoken | no |
| `stage.monsters.slurp` | SLURP! | MonsterStage.java:158 | Monster hunt in the park | boy | bubble + spoken | no |
| `stage.monsters.the_last_wave` | A ULTIMA ONDA! | MonsterStage.java:247 | Monster hunt in the park | companion | bubble + spoken | no |
| `stage.monsters.we_cleaned_the_park` | LIMPAMOS O PARQUE! | MonsterStage.java:284 | Monster hunt in the park | companion | bubble + spoken | no |
| `stage.moon.a_crystal_cave` | UMA CAVERNA DE CRISTAL! | MoonStage.java:915 | Moon | companion | bubble + spoken | no |
| `stage.moon.a_giant_crystal` | UM CRISTAL GIGANTE! | MoonStage.java:597 | Moon | boy | bubble + spoken | no |
| `stage.moon.a_meteor` | UM METEORO! | MoonStage.java:889 | Moon | boy | bubble + spoken | no |
| `stage.moon.a_moon_buggy_tap_it` | UM CARRO LUNAR! TOCA NELE! | MoonStage.java:794 | Moon | companion | bubble + spoken | no |
| `stage.moon.an_alien_wants_to_race` | UM ALIENÍGENA QUER CORRER! | MoonStage.java:929 | Moon | companion | bubble + spoken | no |
| `stage.moon.back_to_the_rocket` | VOLTAMOS PRO FOGUETE! | MoonStage.java:818 | Moon | companion | bubble + spoken | no |
| `stage.moon.come_on_pickup` | VAMOS, PICAPE! | MoonStage.java:506 | Moon | boy | bubble + spoken | no |
| `stage.moon.how_pretty` | QUE LINDO! | MoonStage.java:734 | Moon | Bia (trio) | bubble + spoken | no |
| `stage.moon.jump_jump` | PULA! PULA! | MoonStage.java:971 | Moon | boy | bubble + spoken | no |
| `stage.moon.lets_plant_the_flag` | VAMOS PLANTAR A BANDEIRA! | MoonStage.java:810 | Moon | companion | bubble + spoken | no |
| `stage.moon.lets_win` | VAMOS GANHAR! | MoonStage.java:932 | Moon | boy | bubble + spoken | no |
| `stage.moon.look_a_moon_pickup_tap` | OLHA UMA PICAPE LUNAR! TOCA! | MoonStage.java:803 | Moon | companion | bubble + spoken | no |
| `stage.moon.look_at_the_earth_far` | OLHA A TERRA LÁ LONGE! | MoonStage.java:905 | Moon | boy | bubble + spoken | no |
| `stage.moon.phew_it_missed_us` | UFA! PASSOU! | MoonStage.java:982 | Moon | companion | bubble + spoken | no |
| `stage.moon.see_you_next_time_moon` | ATÉ A PRÓXIMA, LUA! | MoonStage.java:1142 | Moon | companion | bubble + spoken | no |
| `stage.moon.so_close_the_alien_is` | QUASE! O ALIENÍGENA É RÁPIDO! | MoonStage.java:943 | Moon | companion (talk(raceWon ? 1 : 0), so this line is the companion when the race is lost) | bubble + spoken | no |
| `stage.moon.super_combo` | SUPER COMBO! | MoonStage.java:612 | Moon | boy | bubble + spoken | no |
| `stage.moon.the_moon_is_ours` | A LUA É NOSSA! | MoonStage.java:1114 | Moon | boy | bubble + spoken | no |
| `stage.moon.vrooom` | VRUUUM! | MoonStage.java:506 | Moon | boy | bubble + spoken | no |
| `stage.moon.watch_out_meteor_shower` | CUIDADO! CHUVA DE METEOROS! | MoonStage.java:957 | Moon | companion | bubble + spoken | no |
| `stage.moon.we_are_on_the_moon` | ESTAMOS NA LUA! | MoonStage.java:733 | Moon | companion | bubble + spoken | no |
| `stage.moon.we_won` | GANHAMOS! | MoonStage.java:943 | Moon | boy (talk(raceWon ? 1 : 0), so this line is the boy when the race is won) | bubble + spoken | no |
| `stage.moon.what_a_cool_pickup` | QUE PICAPE LEGAL! | MoonStage.java:1097 | Moon | companion | bubble + spoken | no |
| `stage.moon.what_a_ride` | QUE PASSEIO! | MoonStage.java:1097 | Moon | companion | bubble + spoken | no |
| `stage.moon.what_a_streak` | QUE SEQUÊNCIA! | MoonStage.java:612 | Moon | boy | bubble + spoken | no |
| `stage.moon.whoa` | UI! | MoonStage.java:889, MoonStage.java:1008 | Moon | boy | bubble + spoken | no |
| `stage.moon.whoa_so_deep` | UI! QUE FUNDO! | MoonStage.java:868 | Moon | boy | bubble + spoken | no |
| `stage.moon.wooow_so_high` | UAAAU! QUE ALTO! | MoonStage.java:845 | Moon | boy | bubble + spoken | no |
| `stage.space.hello_friends` | OLÁ, AMIGOS! | SpaceStage.java:288 | Space | boy | bubble + spoken | no |
| `stage.space.hold_on_tight` | SEGURA FIRME! | SpaceStage.java:332 | Space | companion | bubble + spoken | no |
| `stage.space.lets_go_back_home` | VAMOS VOLTAR PARA CASA! | SpaceStage.java:292 | Space | companion | bubble + spoken | no |
| `stage.space.lets_go_to_space_call` | VAMOS PARA O ESPAÇO, {call}! | SpaceStage.java:217 | Space | companion | bubble + spoken | no |
| `stage.space.lift_off` | DECOLAR! | SpaceStage.java:223 | Space | boy | bubble + spoken | no |
| `stage.space.we_are_home` | CHEGAMOS EM CASA! | SpaceStage.java:369 | Space | companion | bubble + spoken | no |
| `stage.space.we_collected_all_the_stars` | JUNTAMOS TODAS AS ESTRELAS! | SpaceStage.java:925 | Space | companion | bubble + spoken | no |
| `stage.space.what_a_cool_trip` | QUE VIAGEM LEGAL! | SpaceStage.java:375 | Space | boy | bubble + spoken | no |
| `stage.space.wow_another_galaxy` | UAU! OUTRA GALÁXIA! | SpaceStage.java:277 | Space | companion | bubble + spoken | no |
| `stage.taxi.hold_on_tight_call` | SEGURA FIRME, {call}! | TaxiStage.java:384 | Taxi driver | companion | bubble + spoken | no |
| `stage.taxi.i_am_the_driver` | SOU O MOTORISTA! | TaxiStage.java:383 | Taxi driver | boy | bubble + spoken | no |
| `stage.taxi.lets_go_call` | VAMOS LÁ, {call}! | TaxiStage.java:521 | Taxi driver | companion | bubble + spoken | no |
| `stage.taxi.now_i_walk_back` | AGORA EU VOLTO A PÉ! | TaxiStage.java:547 | Taxi driver | boy | bubble + spoken | no |
| `stage.taxi.whoa_i_made_it` | OPA, PASSEI! | TaxiStage.java:424 | Taxi driver | boy | bubble + spoken | no |
| `stage.traffic.first_look_both_ways` | PRIMEIRO OLHA PROS DOIS LADOS! | TrafficLightStage.java:240 | Traffic light at school gate | companion | bubble + spoken | no |
| `stage.traffic.green_light_look_both_ways` | BONECO VERDE! OLHA OS DOIS LADOS! | TrafficLightStage.java:152 | Traffic light at school gate | companion | bubble + spoken | no |
| `stage.traffic.hold_my_hand_call` | SEGURA MINHA MÃO, {call}! | TrafficLightStage.java:57 | Traffic light at school gate | companion | bubble + spoken | no |
| `stage.traffic.lets_go` | VAMOS! | TrafficLightStage.java:171 | Traffic light at school gate | boy | bubble + spoken | no |
| `stage.traffic.look_with_me_left_right` | OLHA COMIGO: ESQUERDA, DIREITA! | TrafficLightStage.java:89, TrafficLightStage.java:240 | Traffic light at school gate | companion | bubble + spoken | no |
| `stage.traffic.no_cars_coming` | NÃO VEM CARRO! | TrafficLightStage.java:227 | Traffic light at school gate | boy | bubble + spoken | no |
| `stage.traffic.now_it_is_two_ways` | AGORA SÃO DUAS MÃOS: CARROS DOS DOIS LADOS! | TrafficLightStage.java:192 | Traffic light at school gate | companion | bubble + spoken | no |
| `stage.traffic.so_many_cars` | QUANTOS CARROS! | TrafficLightStage.java:129 | Traffic light at school gate | companion | bubble + spoken | no |
| `stage.traffic.the_last_street_school_is` | A ÚLTIMA RUA! A ESCOLA É LOGO ALI! | TrafficLightStage.java:193 | Traffic light at school gate | companion | bubble + spoken | no |
| `stage.traffic.the_light_turned_green_look` | O BONECO FICOU VERDE! OLHA PROS LADOS! | TrafficLightStage.java:152 | Traffic light at school gate | companion | bubble + spoken | no |
| `stage.traffic.wait_for_green` | ESPERA O VERDE! | TrafficLightStage.java:232 | Traffic light at school gate | companion | bubble + spoken | no |
| `stage.traffic.we_arrived_at_school_well` | CHEGAMOS NA ESCOLA! MUITO BEM! | TrafficLightStage.java:181 | Traffic light at school gate | companion | bubble + spoken | no |
| `stage.traffic.well_done_we_crossed` | MUITO BEM! ATRAVESSAMOS! | TrafficLightStage.java:182 | Traffic light at school gate | companion | bubble + spoken | no |
| `stage.traffic.yes_you_waited_for_green` | ISSO! ESPEROU O VERDE! | TrafficLightStage.java:182 | Traffic light at school gate | companion | bubble + spoken | no |

## (c) Classification of every group

Class key: LEARNING = teaches or introduces an EN/ES word or a command. STORY/GUIDANCE = tells the child what happens or what to do. FLAVOR = jokes, catchphrases, reactions. SYSTEM = banners, titles, passage cards.

Classification is my reading of the Portuguese text (VERIFIED text, from `lines_pt.properties`) plus the call site (VERIFIED). The class itself is judgment: HYPOTHESIS.

| Group (prefix or screen) | Keys | LEARNING | STORY / GUIDANCE | FLAVOR | SYSTEM | Notes |
|---|---|---|---|---|---|---|
| `bonus.*` titles (`*.title`, `*_title`, `meal.title_*`) | 21 | 7 (language x2, letters, math x2, pop x2) | 0 | 0 | 14 | Titles shown in the top bar (`Renderer.java:140`) or the passage card. |
| `bonus.*` prompts and voice (`math.*`, `pop.*_prompt`, `meal.*`, `bed.good_morning`, `hair.pretty`) | 15 | 11 (math x9 voice-only, pop prompts x2) | 1 (`meal.want`) | 3 | 0 | Math questions are read aloud, no bubble (`MathBonus.java:166-196`). |
| `companion.*` (9 people x spring, stomp, boost, bump) | 36 | 0 | 4 ("slow down" and "watch out": mom boost and stomp, grandma_a boost, grandma_b boost) | 32 | 0 | Reactions only. |
| `game.banner.*` | 7 | 0 | 0 | 0 | 7 | Passage captions (`Game.java:322, 538, 558, 561, 763, 1744`). |
| `game.ride.*` | 5 | 0 | 2 (`thats_it_right_call`, `lets_walk_call`) + 1 guidance (`grab_some_fruit`) | 2 | 0 | Vehicle boarding and on-foot start. |
| `flow.*` | 7 | 0 | 0 | 0 | 7 | Passage cards (`BonusFlow.java:52-108`). |
| `prank.*` shout (7) | 7 | 0 | 0 | 7 | 0 | Victim's text over the scene, not spoken (`PrankView.java:10-17`). |
| `prank.*` plan (`plan_pedro`, `plan_boy`, 7 kinds) | 14 | 0 | 14 | 0 | 0 | Setup lines (`Pranks.java:260-261`). |
| `prank.talk.*` and `prank.laugh.*` | 14 | 0 | 7 (`on_tiptoes`, `shhh_on_tiptoes`, `psst_hide`, `whee_whee_hide`, `run`, `shoo_shoo`, `we_will_come_back_later`) | 7 | 0 | Laughs and hide cues. |
| `run.*` | 4 | 1 (`word_well_done`) | 3 (flag and "almost there") | 0 | 0 | `RunGoals.java:115, 183, 215`. |
| `skate.*` | 9 | 0 | 2 (`lets_skate` start, `whoa_easy` calm down) | 7 | 0 | `SkateRide.java:204-554`. |
| `stage.boat` | 7 | 1 (`look_at_the_statue_of`, paired with EN "THE STATUE OF LIBERTY" at `BoatStage.java:638`) | 4 | 2 | 0 | |
| `stage.boss` | 14 | 0 | 6 | 8 | 0 | Laugh, taunt and angry lines are `bossSays` (silent). `tip_*` are bubbles. |
| `stage.bottle` | 9 | 0 | 3 | 6 | 0 | |
| `stage.bridge` | 7 | 0 | 5 | 2 | 0 | `a_friendly_fish`, `a_turtle` are narration. |
| `stage.city` | 5 | 0 | 4 | 1 | 0 | |
| `stage.dive` | 3 | 0 | 1 | 2 | 0 | |
| `stage.farm` | 8 | 0 | 6 | 2 | 0 | |
| `stage.fine` | 3 | 0 | 2 | 1 | 0 | |
| `stage.flight` | 17 | 2 (`tower_pt` with EN/ES tower words, `look_at_the_beach` with EN/ES BEACH at `FlightStage.java:929-930`) | 8 | 7 | 0 | Tower lines are guidance. |
| `stage.monsters` | 6 | 0 | 4 | 2 | 0 | |
| `stage.moon` | 28 | 0 | 14 | 14 | 0 | Largest group, 24 `talk()` sites in `MoonStage.java`. |
| `stage.space` | 9 | 0 | 6 | 3 | 0 | |
| `stage.taxi` | 5 | 0 | 4 | 1 | 0 | Passenger lines are NOT in this group (hard-coded, a.7.2). |
| `stage.traffic` | 14 | 6 (road-safety commands: look both ways, look left and right, wait for green) | 6 | 2 | 0 | `TrafficLightStage.java:89, 152, 182-193, 232, 240`. |
| **Totals** | **274** | **28** | **107** | **111** | **28** | 28 + 107 + 111 + 28 = 274 (checked). |

Notes on the totals: LEARNING counts 18 bonus keys (7 titles that name a lesson and 11 spoken or prompt lines), 1 run key, and 9 stage keys. Every LEARNING key that carries an EN/ES word is paired with a voice-only word cue (a.5). The PT bubble on those lines is a translation aid, not the learning itself.

## (d) Which groups interrupt play

| Group | Interrupts? | How (evidence) |
|---|---|---|
| `game.banner.*`, `flow.*` (14 keys, every passage) | YES, blocks | `Transition.java:9-10` (2.9 s total); `Game.java:1145-1148` returns early from `update` while the transition is active. Also freezes the timers of the speech queue (`updateTalk` at `Game.java:1157` is after the gate). |
| Prank walk stop (not a key) | YES, blocks walking | `Game.java:1253-1254`: `speed = 0` while `pranks.target != null && grounded`. The child must tap. The plan bubbles play during this wait. |
| Companion reactions (36 keys) | Ambient, but frequent | No block (`react` only sets cooldowns, `Game.java:851-858`). Clears the queue, so it cuts a line in progress (`Game.java:854`). Max one every 3 s (`Game.java:853`). |
| Vehicle boarding lines (`game.ride.*`) | Ambient, 2 to 3 bubbles at each boarding | `Game.java:842-847`; clears the queue (`:843`). Top of the screen in vehicles (`Renderer.java:1238-1239`). |
| Stage talk lines (`talk()`) | Ambient, cover the top of the screen in stage/vehicle phases | `Renderer.java:1233-1246`: `y=34` top in `DRIVE`/`STAGE`. On foot, above the head. |
| Boss lines (`bossSays`, 6 sites) | Covers the boss area, silent | `BossStageView.java:175-187` at the top of the boss view. |
| Taxi passenger bubble (hard-coded) | Covers the road at y=63 | `TaxiStageView.java:315-319`. |
| Prank shout (7 keys) | Covers the victim for 1.6 s | `PrankView.java:10-17`. |
| Bonus title and prompt (top bar) | Ambient, does not block | `Renderer.java:140`; `PopBonusView.java:70-71`. |
| Word cues (voice only, 54 literal EN/ES sites plus PT ones) | Ambient, no visual | `Stage.java:96-98`, `Bonus.java:105-107`. |

## (e) Candidate list

Legend: REMOVE = no bubble, no voice, nothing lost for learning. REPLACE = a non-verbal cue (concrete cue given). KEEP = must stay, with the reason.

| Decision | Keys | Non-verbal cue to use | Reason and evidence |
|---|---|---|---|
| REMOVE (highest impact) | `companion.*` FLAVOR (32) | Expression change on the companion sprite: a scared face for the grandmas on spring and boost (the fear timer already exists, `Game.java:856`), a wince for grandpa on bump (`Game.java:857`). Keep the existing sfx (`S_TALK_LO/HI`, `Speech.java:52`). | Most frequent source (4 triggers, 3 s cooldown, `Game.java:1412, 1428, 1524, 1644, 853`). Pure reactions. |
| REPLACE | `companion.mom.boost`, `companion.mom.stomp`, `companion.grandma_a.boost`, `companion.grandma_b.boost` (slow-down lines) | A warning sprite or a hand "stop" icon over the companion, once per walk. | Guidance. Keep the meaning, drop the speech. |
| REMOVE | `stage.*` FLAVOR (53): "UFA!", "UHUU!", "EBAAA!", "UAU", "SPLASH", "TCHIBUM", "GLUB GLUB", "SLURP", "VRUUUM", "QUE LINDO", "PULEI!", "OBA!" | Existing sfx per event plus the pop-up text pattern already in the code (`Pranks.java` `fx.text` calls such as "CABRUM!", "MIAU!", and `FarmRideStage.java:328` "+2"). | Reactions only. |
| REMOVE | `prank.talk.*` laughs (`hahaha`, `hehehe`, `hohoho`, `he_saw_us_haha`, `nobody_saw_us`, `it_got_everything_wet`) and `prank.laugh.boy_giggle` | The existing payoff sound (`PrankKind.sound`, `PrankKind.java:9-15`) and the payoff pop-up (`Pranks.java:304`). | FLAVOR only. `laugh()` also sets a cooldown (`Pranks.java:446`). |
| REPLACE | `prank.*.plan_pedro` and `prank.*.plan_boy` (14, STORY) | The glowing tap icon over the victim, already drawn (`PrankView.java`, "the tap icon(s) over the victim"). Keep the existing setup sfx (`Pranks.java:263`). | The tap icon already says what to do. The child stops at the target (`Game.java:1253`) until the tap. |
| REPLACE | `prank.talk.on_tiptoes`, `shhh_on_tiptoes` (sneak) | A tiptoe walk animation at lower speed. | Action is visible. |
| REPLACE | `prank.talk.psst_hide`, `whee_whee_hide` (hide) | The bush icon that already exists (`PrankView.java`, hiding bush). | The hide moment is visual. |
| REPLACE | `prank.talk.run`, `shoo_shoo` (run away) | Victim sprite running off (an exit animation). | Action is visible. |
| REMOVE | `prank.talk.we_will_come_back_later` (skip) | A thought-cloud or simply the walk-on animation. | The skip is already shown by the walk continuing (`Pranks.java:275-276`). |
| REMOVE | `game.ride.lets_walk_call` (`Game.java:1769`) | Nothing: the caption `game.banner.on_foot` ("VAMOS A PÉ!", `Game.java:1744`) already says it. | Exact duplicate in meaning. |
| REPLACE | `game.ride.thats_it_right_call`, `riiight_name`, `lets_make_some_mess` (boarding, 2 to 3 bubbles) | Companion wave animation plus the vehicle icon (the vehicle caption `game.banner.ride_car` / `ride_jeep` already exists). | Repeats at every boarding (`Game.java:1312, 1708-1731`). |
| REPLACE | `game.ride.grab_some_fruit` (guidance) | A fruit icon pulsing near the fruit pickup. | Visual target. |
| REMOVE | Arrival narration: `stage.*.we_arrived_*`, `we_are_home`, `we_landed`, `we_collected_all_the_stars`, `we_won`, `the_moon_is_ours`, `lift_off` | The arrival caption `game.banner.arrived` ("CHEGAMOS!", `Game.java:561`) is already shown on arrival. | Duplicate of an existing caption. |
| REPLACE | Narrated objects: `stage.bridge.a_turtle`, `a_friendly_fish`, `stage.moon.a_meteor`, `a_giant_crystal`, `a_crystal_cave`, `stage.boat.a_treasure`, `stage.bridge.the_beach`, `stage.boat.the_whale_is_sleeping` | A name tag above the object (the landmark sign already exists, `Renderer.java` `landmarkSign`). | The child needs to see the object, not read a sentence. |
| REPLACE | Hazard warnings: `stage.boat.watch_out_for_the_rocks`, `stage.farm.watch_out_for_the_mud`, `stage.city.whoa_jump_with_the_left`, `stage.moon.watch_out_meteor_shower`, `stage.flight.careful_call`, `stage.taxi.hold_on_tight_call`, `stage.space.hold_on_tight`, `stage.flight.hold_on_tight_call` | A red warning triangle over the hazard, plus its existing sfx. | Hazard is already drawn; the warning is redundant after the first time. |
| REPLACE | Tap hints: `stage.farm.whoa_tap_the_left_side`, `stage.moon.a_moon_buggy_tap_it`, `stage.moon.look_a_moon_pickup_tap`, `stage.moon.jump_jump`, `stage.flight.tower_brake_hold_the_screen` | A pulsing hand over the tap zone, shown once per stage. | The tap zone is a screen position, which a hand shows better than a sentence. |
| REPLACE | Boss guidance `stage.boss.tip_wait`, `tip_circle` (6 s cooldown, `BossStage.java:241-245`) | Circle-arrow icon for "tip_circle"; hourglass icon for "tip_wait". | Periodic interruption; icons need no reading. |
| REPLACE | `stage.boss.come_on_call_throw_the` ("JOGA A FRUTA!") | A fruit icon above the boss, shown once. | Target is visual. |
| REPLACE | Boss expression lines (`laugh`, `taunt`, `angry_1`, `angry_2`, `he_is_angry_watch_out`, `defeat`, `retreat`) (`BossStage.java:238, 670-673, 692, 716`) | Boss expressions and a shake; the existing `S_LAUGH` sound (`BossStage.java:238`). | These are silent already but cover the top of the boss view (`BossStageView.java:175-187`). |
| REMOVE | Boss celebration (`we_did_it`, `yaaay_we_won`, `now_to_school`, `lets_go_guys`) | The existing confetti (`BossStage.java` `CONFETTI`). | Celebration only. |
| REMOVE | Skate reactions FLAVOR (`hahaha`, `yaaay`, `again`, `i_hit_everything`, `that_was_radical`, `can_i_have_a_turn`, `wait_for_me`) | The skate banners already drawn (`SkateRide.java:513-526`: "TODOS OS ALVOS!", "MANOBRA!", "RADICAL!"). | Duplicated by the banners. |
| REMOVE | Bonus FLAVOR voice (`bonus.bed.good_morning`, `bonus.hair.pretty`, `bonus.meal.full`) | A sparkle or sun icon plus the existing sfx. | Pure reaction. |
| REPLACE | `bonus.meal.want` ("EU QUERO {food}") | A food thought bubble icon. | Voice-only, no interruption. Optional. |
| REMOVE | Traffic praise and feedback (`so_many_cars`, `well_done_we_crossed`, `yes_you_waited_for_green`) | A green flash and a star pop-up plus sfx. | Praise only. |
| REPLACE | `stage.fine.sorry_officer` (STORY), `stage.fine.oh_no_our_car` (FLAVOR) | A sad or scared face on the boy sprite. | Expression carries it. |
| KEEP | `bonus.language.en_title`, `bonus.language.es_title` ("INGLÊS: ACHE A FIGURA", "ESPANHOL: ACHE A FIGURA") plus the EN/ES word voice at `LanguageBonus.java:199-255` | Keep the title as a command card; optionally turn it into a picture-with-arrow cue. | The command is the lesson. The EN/ES word is spoken by `say(lang, ...)` (not a bubble). |
| KEEP | `bonus.pop.letter_prompt`, `bonus.pop.word_prompt`, and their titles; the voice at `PopBonus.java:111, 120, 133` | Keep the on-screen target (`PopBonusView.java:70-71`) and the spoken word. | Target word or letter is the lesson. |
| KEEP | `bonus.math.*` (9 voice questions, `MathBonus.java:166-196`); drop only the nudge `bonus.math.nudge` ("CONTA COMIGO!", `MathBonus.java:378`) in favour of a counting-finger animation | Keep the spoken question. | The question is PT numbers practice. It is voice-only, so it does not interrupt play. |
| KEEP | `bonus.letters.title` ("LETRAS E SONS!", `LettersBonus.java:116`) | Keep as title. | Names the lesson. |
| KEEP | `run.word_well_done` ("{word}! MUITO BEM!", `RunGoals.java:183`) | Keep the word. The praise can drop to a sfx plus star. | The word is the learning. |
| KEEP | `stage.flight.tower_pt` ("TORRE: {pt}!", `FlightStage.java:242-245`) with the EN/ES tower voice | Keep the EN/ES voice and the word label; the PT sentence can become a tower icon. | Teaches the runway word in three languages. |
| KEEP | `stage.flight.look_at_the_beach` with EN/ES BEACH (`FlightStage.java:929-932`) | Keep the EN/ES word; drop the PT sentence in favour of the beach label. | Learning pair. |
| KEEP | `stage.boat.look_at_the_statue_of` with EN "THE STATUE OF LIBERTY" (`BoatStage.java:635-640`) | Keep the EN word and its label; drop the PT sentence. | Learning pair. |
| KEEP (reduce) | Traffic road-safety commands: `first_look_both_ways`, `look_with_me_left_right`, `green_light_look_both_ways`, `the_light_turned_green_look`, `now_it_is_two_ways`, `wait_for_green` (6, `TrafficLightStage.java`) | Say once per round, then show left and right eye arrows plus a green or red light icon, no text. | Teaches safety commands at the right moment. Speaking every round is the part to cut. |
| KEEP | Hard-coded EN/ES word labels and voice (`BoatStage.java:673-676`, `DiveStage.java:503-506`, `BridgeStage.java:544-547`, `SpaceStage.java:997-1000`, `MonsterStage.java:262, 278`, `BottleStage.java:519, 722`, `TaxiStage.java:534-535`) | Keep. | These are the EN/ES learning. They are not in the 274 keys, so a catalog-based cut will miss them. |
| KEEP (check) | `stage.bridge.lets_cross` etc. where the PT text is the only instruction | Keep only if no icon covers it. | Judgment, HYPOTHESIS. |

Summary for the owner: about 107 keys (STORY/GUIDANCE) and 111 keys (FLAVOR) are candidates to remove or replace with cues. The 28 LEARNING keys and the hard-coded EN/ES labels must stay, and the spoken EN/ES word path (`Stage.say` and `Bonus.say`) is not in the catalog at all.

## (f) Bubbles per minute in a typical run (HYPOTHESIS)

Basis (all VERIFIED facts first):
- Run structure: 5 phases (`Chapter.java:13`, `Chapter.COUNT = 5`), each with 2 on-foot stages (`Chapter.java:9, 17`), plus traffic crossing, vehicle boardings, pranks, bonus screens (`BonusFlow.java:13-16`).
- On-foot stage length: 60 to 120 s for a child who plays (`Stage.java:15` doc comment).
- Line durations: 1.4 s default (`Stage.java:102`), 0.7 to 1.8 s on the other sites (`Game.java:844-846`, `Pranks.java:260-261`). Lines play back to back, so a burst of 3 lines takes about 4 to 5 s.
- Reaction gate: 3 s (`Game.java:853`). Spring, boost, stomp and bump are the four triggers (`Game.java:1412, 1428, 1524, 1644`).
- Static sites: about 120 `talk()` sites in 14 stage files (grep), and 33 direct `speech.say()` sites in `Game.java`, `Pranks.java`, `RunGoals.java` and `SkateRide.java` (grep).

Estimate per phase (HYPOTHESIS):
- On-foot stages: 2 stages x 5 to 10 lines = 10 to 20 bubbles. The count is 3 to 24 talk sites per stage (Dive 3, Moon 24), and many are one-shot gates.
- Companion reactions: 5 to 12 per phase, depending on how often the child jumps and bumps.
- Vehicle boardings: 2 to 4 boardings x 2 to 3 lines = 4 to 12.
- Pranks: 1 to 2 per walk x 4 to 6 lines = 4 to 12.
- Traffic crossing: 4 to 6 lines (12 `talk()` sites in `TrafficLightStage.java`, a few fire per crossing).
- Phase length: about 6 to 10 minutes, including the walk, the bonus screens and the transitions (HYPOTHESIS).

Result (HYPOTHESIS):
- About 35 to 55 bubbles per phase, so about 4 to 7 bubbles per minute on average, with bursts of 2 to 3 lines back to back.
- A full run of 5 phases: about 175 to 275 bubbles. Each is also spoken aloud (`CharacterTalk.java:34-36`), so about the same number of TTS utterances, with the queue capped at 3 and a 1.5 s dedupe (`Voice.java:19-20, 80, 97`).
- Blocking transitions: about 2.9 s each (`Transition.java:9-10`), roughly 3 to 5 per phase (two stage passages, and the bonus passages from `BonusFlow`): about 15 to 25 blocking pauses per run (HYPOTHESIS).

What would change the number most: the companion reactions (cooldown 3 s) and the on-foot talk lines of Moon, Flight and Traffic. Removing the FLAVOR and STORY groups from (e) would cut bubbles by roughly the share of those keys in the triggers, which I did not measure per trigger (HYPOTHESIS).

## Open points and limits (VERIFIED or flagged)

1. The app loads only `lines_pt.properties` (`MainActivity.java:41`, `LineCatalog.java:15`). `lines_en` and `lines_es` are used only by `tests/LinesFilesTest.java`. The English and Spanish lines are dead in the app (VERIFIED).
2. Several spoken or shown texts are not in the catalog (a.8). Any cut or translation of the catalog misses them (VERIFIED).
3. `bossSays` is silent, so boss lines never reach the voice path (VERIFIED). Taxi passenger lines are hard-coded and silent (VERIFIED).
4. Stage.java:100 comment says Beatriz, the code says Bia (VERIFIED naming mismatch, not a playback bug).
5. Per-trigger frequencies are HYPOTHESIS. I did not run the game, so the timers are read from code only.
6. The `.claude` scratch and `/tmp` files I created during this read were removed. This file is the only write.
