# 17 Phase 1 causes (owner bug notes, Monday)

Scope: read-only audit. No code, test or resource changed. No build, test or emulator run.
Paths below are relative to `android/app/src/main/java/com/g12k/papai/` (abbreviated as `papai/`).

Labels: VERIFIED = read in code. HYPOTHESIS = inferred, not reproduced. UNKNOWN = not found or not checked.

Phase 1 nodes (VERIFIED, `Chapter.java:46-55`, number 1): ACORDAR (WAKE), RUA (RUN), BOTTLE adventure, RUA 2 (RUN2), TAXI adventure, ESCOLA (SCHOOL, traffic crossing), AULA, ALMOCO, NOITE. Phase 1 has no MORNING node.

---

## 1. MAP: forward arrow moves the marker backward

**Verdict:** the forward arrow code sends a target to the walker and the walker moves toward it. The sign logic is consistent in code. The backward move is possible only when the target is behind the marker. Exact trigger: UNKNOWN until a device run or a saved-flags case is checked.

| Step | Location | What it does | Status |
|---|---|---|---|
| Forward arrow hit | `Game.java:784` | `wk.press(map.frontier())` | VERIFIED |
| Back arrow hit | `Game.java:782` | `wk.press(0)` | VERIFIED |
| Path tap | `Game.java:790` | `wk.press(l.nearest(px, py))` | VERIFIED |
| No guard on forward press | `Game.java:776-792` | forward press does not check `canOn`; it only checks the hit rect | VERIFIED |
| Target is absolute | `MapWalker.java:45-49` | `press(toward)` stores `target = clamp(toward)` | VERIFIED |
| Direction sign | `MapWalker.java:78-81` | `d = target - pos`; `way = d > 0 ? 1 : -1` | VERIFIED |
| Dir stored | `MapWalker.java:91` | `dir = way` (+1 forward along path index, -1 back) | VERIFIED |
| Clamp | `MapWalker.java:108-110` | clamp to `[0, max]`, `max` = frontier | VERIFIED |
| Frontier | `MapState.java:90-94` | `frontier()` = `next()` (or `size()-1` if openAll) | VERIFIED |
| Next | `MapState.java:75-78` | `next()` = FIRST unflagged index (not "after the last flagged") | VERIFIED |
| Max set | `MapState.java:54, 86, 114` | `walker.max = frontier()` | VERIFIED |

**Candidate mechanism (HYPOTHESIS):** if `pos > frontier()`, then `d < 0`, the forward press sets `target = frontier < pos`, and the marker walks BACK. `next()` returns the first unflagged node, so a flagged node after an unflagged one gives `frontier < pos`. Reachability (flags with gaps, secret doors, saved flags) is UNKNOWN. The forward arrow is drawn grey in that state (`MapView.java:259-262`, `canOn` false), but the press still runs.

**Visual candidate (HYPOTHESIS):** the path is a winding curve (`MapView.java:7`). "Forward" means higher node index, which can be screen-left on some segments. Sprite facing is `face = wk.dir * l.headingX(wk.pos)` (`MapView.java:164`, `MapLayout.java:86-95`), so the sprite faces its screen travel direction. The child may read a leftward segment as "backward".

**Other sign-related code (VERIFIED):**
- `MapView.java:261` back arrow `way = -1`, `MapView.java:262` forward arrow `way = 1`. Arrow glyphs point the right way (`MapView.java:276-283`).
- Hit rects: back at `MapLayout.java:139-141` (left), forward at `MapLayout.java:143-146` (right). They do not overlap.
- Hint hand: `MapState.java:185-187` `hintAt = to > walker.pos ? 1 : -1`; `MapView.java:294` maps `>0` to forward rect. Consistent.
- Companion and kid placement: `MapView.java:172-173` companion at `-7*face`, kid at `+7*face`. Consistent with walking the way the marker faces.

---

## 2. TRAFFIC crossing: top-lane car faces one way, moves the other

**Verdict:** in code, direction is set in one place (lane to `dir()`), and both movement and facing read it. No sign disagreement found by reading. The owner's observation is UNKNOWN from code alone; it needs a device or screenshot check.

| Item | Location | Value | Status |
|---|---|---|---|
| Direction by lane | `TrafficLightTraffic.java:35-37` | `dir() = lane == 0 ? 1 : -1` | VERIFIED |
| Lane 0 spawn | `TrafficLightTraffic.java:99` | `x = -8` (enters from left, drives right) | VERIFIED |
| Lane 1 spawn | `TrafficLightTraffic.java:99` | `x = viewW + 8` (enters from right, drives left) | VERIFIED |
| Movement | `TrafficLightTraffic.java:188-202` | `c.x += dir * step` | VERIFIED |
| Wheel spin | `TrafficLightTraffic.java:203` | `c.wheel += step` (always positive, ignores dir) | VERIFIED |
| Rows | `TrafficLightTraffic.java:21` | `FAR_BASE = 113`, `NEAR_BASE = 138` | VERIFIED |
| Road bands | `TrafficLightStageView.java:16` | `ROAD_TOP 92`, `MID 117`, `ROAD_BOTTOM 142` | VERIFIED |
| Top lane | derived | FAR lane (`lane == 1`, base 113, upper band 92-117). It drives LEFT (`dir = -1`) | VERIFIED (by reading) |
| Row choice when drawing | `TrafficLightStageView.java:172-177` | `base = lane == 0 ? NEAR_BASE : FAR_BASE`; `vehicle(..., car.dir(), ...)` | VERIFIED |
| Facing flip | `TrafficLightArt.java:34-41` | `if (dir < 0) c.scale(-1, 1, lo + len/2, 0)`; art faces right by default | VERIFIED |
| Default art faces right | `TrafficLightArt.java:111, 126, 141, 162, 200` | `lights(front = x + ...)` on the right side | VERIFIED |
| Painted arrows | `TrafficLightStageView.java:128-129` | near lane arrow `dir 1` at NEAR_BASE-8; far lane arrow `dir -1` at FAR_BASE-8 | VERIFIED |

**Where they could disagree (HYPOTHESIS, none confirmed):**
- Wheel rotation uses `c.wheel += step` with no sign. The mirror flip reverses the rotation sense for lane 1, so the wheels should look right. This is reasoning from the flip math, not a run.
- `TrafficLightArt.java:52` draws `"ESCOLAR"` text in the bus path. If that call is inside the `scale(-1,1)` block of `vehicle()` (block starts line 38), the text is mirrored for lane 1 cars. Not checked line by line.
- Person sprites (`TrafficLightStageView.java:79`, `k.dir`) and birds (`:53, :115`, `b.vx`) use separate direction sources. They are not cars, so they do not explain a car.

---

## 3. VOICE overlap: triggers in the RUN and CLEAR screens

**Mechanics (VERIFIED):**
- Bubble lines: `Speech.java` queues one line at a time. Each line's start plays a sound (`S_TALK_LO` or `S_TALK_HI`, `Speech.java` update, `who == 0 ? LO : HI`). Bubbles do not stack visually.
- TTS: `CharacterTalk.java:33-37` returns a cue for each newly started bubble line. `GameView.java:224` speaks it. `GameView.java:223` speaks every `game.voice` item in the same frame. Both are drained every frame, in any screen.
- `Voice.java` (TTS): same text within 1500 ms is dropped (`Voice.say`, "the same word twice in a row"). Up to `MAX_QUEUE = 3` waiting utterances, then `QUEUE_FLUSH`. Nothing in `Voice.say` stops speech on a screen change. `Voice.release()` exists; its callers are UNKNOWN.
- Laugh `S_LAUGH = 26` (`Game.java:88`) is a sound sample, not TTS. It plays at the same time as TTS.

### RUN screen (`Renderer.java:189-194` else branch; logic in `Game.updateRun`, `Game.java:1412`)

| Trigger | File:line | Speech or voice | Condition | Status |
|---|---|---|---|---|
| Ride start talk (3 lines) | `Game.java:953-958` `vehicleTalk()` | bubbles `call`, `name`, trio line | only caller found: `Pranks.java:421` | VERIFIED call; trigger UNKNOWN |
| Reaction bubble | `Game.java:962-973` `react(event)` | 1 bubble, `reactCooldown` 3 s | callers not searched | UNKNOWN |
| Walk-on call (2 lines) | `Game.java:1949-1952` | `lets_walk_call`, `grab_some_fruit` | function name not captured | VERIFIED text; caller UNKNOWN |
| Checkpoint back | `RunGoals.java:146-148` | bubble `run.back_to_the_flag` (clears queue first) | `s != null && checkpoints.reached() >= 0` | VERIFIED |
| Letter collected | `RunGoals.java:193-197` | `voice.add` pt word | each collected letter | VERIFIED |
| Word complete | `RunGoals.java:201, 205-219` | S_HOORAY, bubble `word_well_done`, voice pt + en + es | `letters.complete()` once | VERIFIED |
| Flag / almost there | `RunGoals.java:242-249` | S_UNLOCK, bubble `a_flag` or `almost_there` | checkpoint reached | VERIFIED |
| Landmark sign | `Game.java:1399-1408` `spotLandmarks()` | `voice.add` en + es | once per landmark (`landmarkSaid`), called from `Game.java:1472` | VERIFIED |
| Prank setup | `Pranks.java:209-210, 260-261, 275` | bubbles `shhh_on_tiptoes`, plan lines, `come_back_later` | prank scene (trio or mischief) | VERIFIED; companion set UNKNOWN |
| Prank laughs | `Pranks.java:315-317` | bubbles `hahaha`, `hehehe`, `hohoho` | prank | VERIFIED |
| Prank laugh helper | `Pranks.java:442-445` `laugh()` (clears queue, 2 bubbles) | called by `Pranks.java:394, 406` | prank payoff | VERIFIED |
| Prank payoff sample | `Pranks.java:302` | `S_LAUGH` + `k.sound` | prank payoff | VERIFIED |
| Prank splash | `Pranks.java:407` | bubble `it_got_everything_wet` | after `laugh()` at 406 | VERIFIED |
| Skate start | `SkateRide.java:204-206` | bubbles `lets_skate`, `yaaay`, `wait_for_me` | skate ride active (only in RUN, `Game.java:1017, 1428, 1446, 1476`) | VERIFIED; start site in phase 1 UNKNOWN |
| Skate crash (the "laugh then easy" case) | `SkateRide.java:374-380` | S_BUMP, text `UPA!`, bubbles `skate.whoa_easy` (line 0) then `skate.hahaha` (line 1) | bump in skate | VERIFIED |
| Skate laugh sample | `SkateRide.java:496` | `S_LAUGH` (with `HIHI!`/`QUE FRESQUINHO!` text at 492, 497) | skate pickup, SPLASH kind | VERIFIED |
| Skate end talk | `SkateRide.java:552-554` | bubbles `i_hit_everything` or `that_was_radical`, `again`, `can_i_have_a_turn` | skate end | VERIFIED |
| Bonus voice | `Bonus.java:106` | `voice.add` | bonus screens (Phase.BONUS), not RUN | VERIFIED; not in scope |

**Overlap in RUN (VERIFIED by code, timing HYPOTHESIS):**
- Skate crash: `S_BUMP`, then bubble 0 `whoa_easy` (TTS), then bubble 1 `hahaha` (TTS), plus `S_LAUGH` if a splash pickup is collected at the same time (`SkateRide.java:496`). A sound sample and TTS can play together.
- Prank payoff: `S_LAUGH` sample (`Pranks.java:302`) plus `laugh()` TTS lines (`:442-445`) plus the next bubble (`:407`). `laugh()` clears the queue, but TTS already speaking is not stopped.
- Word complete: bubble `word_well_done` (TTS) and voice pt/en/es (`RunGoals.java:217-219`) in the same frame. Voice queue then speaks three words in a row.
- Landmarks: en + es voice (`Game.java:1407-1408`) can land in the same frame as a bubble or a letter word.

### CLEAR screen (`Renderer.java:195-196` to `ClearCardView`; state in `Game.java:699-719`)

| Trigger | File:line | Speech or voice | Status |
|---|---|---|---|
| Open clear card | `Game.java:699-707` `openClearCard()` | `speech.clear()` (queue emptied), S_UNLOCK | VERIFIED |
| Each new star | `Game.java:713` | S_FRUIT | VERIFIED |
| All stars and letters shown | `Game.java:714-716` | S_HOORAY + confetti | VERIFIED |
| Card end, back to map | `Game.java:718, 721-749` `nodeDone()` | S_HOORAY (748), S_UNLOCK if secret door (745) | VERIFIED |
| Speech in clear card code | `ClearCard.java`, `ClearCardView.java` | none (grep: no say, no voice, no S_LAUGH) | VERIFIED |

- `S_LAUGH` is not triggered in the clear card code path (VERIFIED by grep). A laugh from the RUN screen (`Pranks.java:302`, `SkateRide.java:496`) can still be playing when the card opens (HYPOTHESIS).
- TTS left over from RUN: items in `game.voice` and an utterance still speaking are not stopped on the phase change (VERIFIED: no flush in `openClearCard`). So a RUN word (`RunGoals.java:217-219`) can overlap the CLEAR sounds (HYPOTHESIS for timing).
- Note: the user's example "laugh then the word easy" fits the skate crash in RUN (`SkateRide.java:376-380`, `:496`). It is not a CLEAR trigger. Whether a skate ride happens in phase 1 is UNKNOWN. The text of `skate.whoa_easy` is in the lines file, not read (UNKNOWN content).

---

## 4. PORTUGUESE inventory (hard-coded in Java, not from lines files)

Scope: `papai/*.java`, excluding `DevMenu`, `DevPanel`, `DevNotes*`, `Notes*`, `NoteEditorActivity`, and tests. The grep was quoted-string based and is NOT exhaustive. Words absent from the list (ACERTE, PEGUE, VAMOS) returned no hits in Java code. `VAMOS DE BARCO!` only appears in a comment (`Transition.java:5`).

| File:line | Text | Kind |
|---|---|---|
| `ClearCardView.java:24` | "PALAVRA COMPLETA!", "MUITO BEM!" | clear card title |
| `ClearCardView.java:32` | "FOTOS x" + count | clear card photos |
| `MapView.java:118` | "MUITO BEM!" | map flag text |
| `MapView.java:148` | "ESTRELA!" | map secret text |
| `MapView.java:270` | "ENTRAR" | map button |
| `Renderer.java:147-148` | "MUITO BEM!" | bonus screen |
| `Renderer.java:482` | "ESCOLA" | sign on map |
| `Renderer.java:1370` | "A ESCOLA" (with accent) | title |
| `Renderer.java:1406-1407` | "MUITO BEM!", "FASE n COMPLETA!", "VOCE COMPLETOU TUDO!" (accent in source) | end panel (Mode.END) |
| `BottleStageArt.java:29` | "SUBIR", "PULAR" | button labels |
| `BottleStageArt.java:41` | "DESCER" | button label |
| `MoonStageView.java:41` | "PULAR" | control pad label |
| `MoonStageView.java:296` | "CUIDADO!" | warning |
| `FinaleStageView.java:40` | "PARABENS!" (accent in source) | finale |
| `FinaleStageView.java:57` | "TOQUE PARA FESTEJAR!" | finale |
| `FinaleStageView.java:94` | "TOQUE: PULAR", "TOQUE: MAIS RAPIDO" | finale hint |
| `FinaleStageView.java:107-108` | "SIM", "NAO" | buttons |
| `CityRideStage.java:483` | "ESTRELA!" | pop text |
| `BridgeStage.java:375` | "TCHIBUM!" | pop text |
| `Pranks.java:402` | "TCHIBUM!" | fx text |
| `PrankKind.java:11` | "DONA PASSEANDO", "AAAH!" (enum table) | prank labels |
| `MonsterStage.java:384` | "HIHI!" | float text |
| `SkateRide.java:376` | "UPA!" | fx text |
| `SkateRide.java:492` | "HIHI! +3" | fx text |
| `SkateRide.java:497` | "QUE FRESQUINHO! +3" | fx text |
| `TrafficLightArt.java:52` | "ESCOLAR" | bus text |
| `TrafficLightArt.java:364` | "ESCOLA" | school sign |
| `TrafficLightStageView.java:25` | "PADARIA", "FRUTAS", "FLORES", "SORVETE", "LIVROS" | shop names (FRUTAS found here) |
| `BossArt.java:255` | "ESCOLA" | boss screen |
| `DriveRenderer.java:1399` | "ULTRAPASSE " + n + " DE " | drive HUD |
| `Chapter.java:46-55` | "ACORDAR", "MANHA", "RUA", "RUA 2", "ESCOLA", "AULA", "ALMOCO", "NOITE" | node labels |
| `Chapter.java:69-81` | "O BAIRRO", "A FAZENDA", "A PRAIA", "CIDADE GRANDE", "O ESPACO" | chapter names |
| `Chapter.java:100` | "ESCOLA: SEMAFORO" + ", VILAO, FESTA" | intro label |
| `WordPicker.java:30` | "ESCOLA", "CASA", "BOLA", "PAPAI", "MAMAE" | word table (spoken pt) |
| `Words.java:97` | "BOM DIA" | word table |
| `WakeBonus.java:23` | "BOM DIA!" | wake bonus |
| `LettersBonus.java:62`, `SleepBonus.java:29` | "ESTRELA" | word tables |

Note: the accents above were stripped in this table for ASCII. Source files contain the accented forms (for example "MUITO BEM!", "NÃO", "PARABÉNS!").

---

## 5. CLEAR screen (stage end, phase 1)

**Class that draws it:** `ClearCardView.java` (`draw(Pix, Canvas, Game)`, lines 16-44). Called from `Renderer.java:195-196` when `mode == PLAY && phase == CLEAR`. Timeline and state: `ClearCard.java`. Created in `Game.java:702`.

**What it shows today (VERIFIED):**

| Element | Location | Detail |
|---|---|---|
| Sky and field | `ClearCardView.java:21-23` | 9 bands, grass at y 144 |
| Flag | `ClearCardView.java:25`, `bigFlag` (~line 58+) | drops in over `FLAG_T 0.7 s` |
| Title | `ClearCardView.java:24-28` | "PALAVRA COMPLETA!" if `wordComplete()`, else "MUITO BEM!"; scale 3, or 2 if too wide; bounce for 1.2 s |
| Stars | `ClearCardView.java:29, 38-54` | `n = MAX_STARS` (or MAX-1 without letters); lit one by one, `STAR_T 0.55 s`; `MAX_STARS` value UNKNOWN (`LevelResult.java`) |
| Coins | `ClearCardView.java:30-31` | coin sprite + "x" + count, from `countStart`; count over `COUNT_T 0.8 s` |
| Photos | `ClearCardView.java:32` | "FOTOS x" + `r.photos`, only if `r.photos > 0`, at x = cx+60, y 87, size 1 |
| Letters | `ClearCardView.java:33, 57-66` | row at y 108, one tile per letter of the word, lit one by one, `LETTERS_T 0.8 s` |
| Hand | `ClearCardView.java:34` | at (w-28-safeR, 140) when all shown, blinking |
| Timing | `ClearCard.java:9-12, 14-18` | `FLAG_T .7`, `STAR_T .55`, `COUNT_T .8`, `LETTERS_T .8`, `HOLD_T 1.2`, `MAX 6` s, tap guard 0.8 s |

**Photo data at that point (VERIFIED):**
- `LevelResult.photos` (`LevelResult.java:12-20`) is set from `goals.result()`, which comes from `RunGoals.tally.photos`.
- `RunGoals.java:253-262` adds `Drive.photos` (`Drive.java:265`, incremented at `Drive.java:1482`) as the drive advances. This is the safari photo counter.
- Phase 1 node list (`Chapter.java:46-55`) has no DRIVE node. Whether a drive runs in phase 1 is UNKNOWN, so photos are likely 0 in phase 1 (HYPOTHESIS). Then "FOTOS" line never shows in phase 1.
- Album: `Game.java:653, 660` comments mention "the album" kept across weeks. No album store was read. Whether photos are saved to any album is UNKNOWN.
- No `album` or `PHOTO` constant was found in `ClearCard.java`, `ClearCardView.java`, or `LevelResult.java`.

---

## UNKNOWN list

1. Map: whether flags with gaps (frontier < marker) can happen in real saves or secret doors (needs a device run or save data).
2. Traffic: the actual on-screen result. Code agrees on direction; the owner's observation needs a device check or screenshot.
3. Voice: which companions have `mischief` and `trio` (prank frequency in phase 1); who calls `react()`; whether a skate ride starts in phase 1; what `Voice.release()` does and who calls it; the text in the lines file for `skate.whoa_easy`.
4. Portuguese inventory: non-exhaustive; lines files were not read (skipped by scope).
5. Clear card: `MAX_STARS` value (`LevelResult.java`); callers of `openClearCard` (not searched); whether a drive runs in phase 1.

No code was changed. Tests, builds and the emulator were not run.
