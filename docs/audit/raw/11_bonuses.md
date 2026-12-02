# 11. Bonus screens audit (19 kinds)

Read-only audit, 2026-12-01. Nothing was run (no git, build, tests, emulator). Sources read: `itensAresolver.md` (sections 1, 7), `01_inventory.md`, `04_learning.md`, `05_controls.md`, `docs/BONUS_GUIDE.md`, `docs/research/INTERACTIVITY_AUDIT.md`, `Bonuses.java`, `Bonus.java`, `BonusFlow.java`, `BonusViews.java`, and the header docs and constants of every `XxxBonus.java`. Screenshots opened: `dist/preview/render/16_bonus_9.png` (MEMORY) and `16_bonus_18.png` (POP) only; the other 17 were NOT viewed.

Evidence labels: VERIFIED (read in code or docs), PROVEN PROBLEM (a defect shown by code or a number), HYPOTHESIS (needs a device or a child to confirm), RECOMMENDATION, NEEDS USER DECISION.

Units: 1 vpx = 0.353 mm (VERIFIED in 05_controls: 2400x1080 phone, about 431 ppi). Touch sizes below come from 05_controls section b.7 and from the constants in each Bonus class. The mm values are the physical size on that reference phone.

## 1. Structure (VERIFIED)

- 19 kinds in 16 classes: `MealBonus` serves BREAKFAST, LUNCH and DINNER; `LanguageBonus` serves "en" and "es". 16 views, 10137 lines in all `*Bonus*.java` files.
- Contract in `Bonus.java`: progress 0..1 never goes back, hint hand after 4 s idle, help() only runs in tests (`autoHelp`), so in the game the screen waits for the child forever. A wrong answer never punishes.
- Day cycle in `BonusFlow`: WAKE first node of every phase; ROUTINE (7 kinds, one per morning, phases 2 to 5, breakfast in phase 2); SCHOOL (8 kinds, one per phase, "fresh first" pick); SECRET (POP first, then the learning kinds); LUNCH; SLEEP (DINNER first in the last phase).
- A phase today shows about 5 bonus nodes (WAKE, morning, lesson, lunch, SLEEP). HYPOTHESIS: about 2.5 to 4 minutes of bonus per phase at 20 to 40 s each.
- Only POP reaches the "dynamic" mood of section 1 of `itensAresolver.md`. The rest are calm, scene-based tasks. This is a design fact, not a bug.

## 2. Table, one row per bonus

Interaction column: ACTIVE = a child action at least every 3 s (per INTERACTIVITY_AUDIT, estimated from the code, not measured on a device, so HYPOTHESIS for the rate; the step list is VERIFIED). Duration is the guide's 20 to 40 s target (VERIFIED as the rule), the real time is HYPOTHESIS unless a constant is given.

| Bonus (id) | Purpose | How it plays | Interaction quality | Touch targets (vpx / mm) | Learning (EN/ES/PT, math, letters) | Duration | Problem | Recommendation | Size |
|---|---|---|---|---|---|---|---|---|---|
| TEETH (0) | Daily routine, hygiene | Drag a brush over dirty teeth until they shine, then drag a glass to the mouth to rinse | ACTIVE, about 15 actions per 30 s, continuous strokes. VERIFIED | Tooth drawn 12x12 (4.2 mm), touch box 18x24 (6.4x8.5 mm); glass 36x36 (12.7 mm) | None: no words, no voice (04_learning). VERIFIED | 20 to 40 s (HYPOTHESIS) | HYPOTHESIS: tooth box is small for a 4 year old (under 7 mm), but scrubbing is forgiving by distance | Keep. Add a PT/EN/ES word for "TEETH / DIENTES" (spoken once) | S |
| BED (1) | Routine, tidy the bed | Tap the boy to wake him, tap 3 toys into a box (ToyTidy), drag blanket, pillow, teddy, tap the cat | ACTIVE, 12 to 14 actions. Wake intro up to 3 s (`WAKE_TIME`). VERIFIED | Pillow and teddy touch 30x30 (10.6 mm); blanket drag | PT line only, no EN/ES (04_learning). VERIFIED | 25 to 45 s (HYPOTHESIS) | 10.6 mm is the guide's minimum 24 vpx plus 6, acceptable. HYPOTHESIS: 3 s intro is a wait | Keep. Merge idea with SLEEP, see section 4 | M |
| SHOWER (2) | Routine, hygiene | Drag soap on 5 to 8 mud spots, tap the handle, sweep the shower head, drag the towel | ACTIVE, about 15 actions. Three stages. VERIFIED | Towel 40x56 (14x20 mm); spot reach 12 and 14 (4.2 to 4.9 mm reach, scrubbing by distance) | None (no words) | 30 to 50 s (HYPOTHESIS) | Reach of 12 vpx is small, HYPOTHESIS that a thick finger finds it hard | Keep. Share scrub code with TEETH and HAIR | M |
| HAIR (3) | Routine, grooming | Drag a comb over 8 to 12 tufts (2 strokes each), then tap the mirror | ACTIVE, about 20 actions, the most per 30 s. VERIFIED | Tuft 40x40 (14.1 mm), mirror r 28 (19.8 mm) | PT line "pretty"; no EN/ES | 20 to 30 s (HYPOTHESIS) | Nearly the same loop as TEETH and SHOWER stage 1. VERIFIED (same drag-scrub mechanic) | Improve or merge with TEETH and SHOWER (section 4) | S |
| DRESS (4) | Routine, get dressed | Drag 6 pieces (shirt, shorts, socks, shoes, cap, bag); socks, shoes and cap offer 3 colors; the boy turns after each | ACTIVE, 8 to 9 actions, a real choice for 3 pieces. VERIFIED | Piece grab 32x32 (11.3 mm), drop zone 92 wide (32.5 mm) | PT clothing words spoken (CAMISA, SHORT, MEIAS, TÊNIS, BONÉ, MOCHILA); no EN/ES. VERIFIED. Vocabulary value is high but only in PT | 30 to 45 s (HYPOTHESIS) | PROVEN PROBLEM (learning gap): clothing words are the best EN/ES vocabulary on the routine side and are PT only | Improve: add EN and ES voice. Natural base for the Friday bag | M |
| MEAL (5) breakfast | Routine, food vocabulary | Each person shows a wish bubble; drag the food to that person, then a dessert round | ACTIVE, 8 to 10 actions. VERIFIED | Food 30 (36 box, 12.7 mm); drop is the person's face/chest | PT voice; EN and ES shown as TEXT in the bubble (a non-reader cannot use it). VERIFIED | 40 to 60 s, two rounds (HYPOTHESIS) | PROVEN PROBLEM: EN/ES only as text for a child who cannot read (04_learning, MealBonusView 296 to 312) | Improve: speak EN or ES per phase | M |
| PETS (6) | Routine, care and animals | Drag the food bag 3 times, the water bottle, wait for eating, then tap the dog to pet it | Borderline: 6 actions per 30 s, walks and an eating wait of 2.4 s plus 1.8 s petting. VERIFIED (INTERACTIVITY_AUDIT) | Bag/bottle 40x40 (14.1 mm), dog tap 72x84 (25x30 mm) | DOG/PERRO as text and spoken. VERIFIED | 40 to 60 s (HYPOTHESIS) | HYPOTHESIS: waits dilute the action | Keep, shorten waits | S |
| ENGLISH (7) | Vocabulary | 5 rounds from LISTEN / LEARN / COLOR / COUNT / PHRASE: voice says the word, tap the picture | 8 actions per 30 s, borderline; voice before every round. VERIFIED | Answer cell up to 70x88 (24.7x31 mm) but cells touch, gap 0; speaker 40x30 (14x10.6 mm); continue 44x44 | EN nouns, colors, numbers, phrases with picture, voice and a PT echo. Best EN content. VERIFIED | 30 to 50 s (HYPOTHESIS) | PROVEN PROBLEM: cells touch each other, no gap (05_controls), a near-edge tap is ambiguous. Random words, no spaced review (04_learning, NOT PRESENT) | Improve: gap between cells, repeat missed words | M |
| SPANISH (8) | Vocabulary | Same class as ENGLISH with "es" | Same | Same | ES equivalent. VERIFIED | Same | Same as ENGLISH | Merge into one configurable language screen (already one class) | S |
| MEMORY (9) | Memory, attention | Cards peek 2 s, then flip pairs; mismatch shows 0.9 s | ACTIVE, about 12 actions. VERIFIED | Card 48x58 (17x20.5 mm), gap 8 (2.8 mm) | None: pictures only, no words, no voice (04_learning). The screenshot shows family members and the dog. VERIFIED | 30 to 60 s (HYPOTHESIS) | PROVEN PROBLEM (learning gap): zero language on a screen that has 55 words available. Cards are the family and pets, no words | Improve: say the name (EN or ES) when a card flips | S |
| CAR (10) | Puzzle, fine motor, vehicles | Drag 6 to 8 pieces onto glowing spots; car honks and drives off. Gives SHIELD | ACTIVE, about 10 actions. VERIFIED | Grab at least 32x32 (11.3 mm), snap 34 | EN and ES name only after the car is built, passive (04_learning). VERIFIED | 40 to 60 s (HYPOTHESIS) | PROVEN PROBLEM: the vocabulary arrives after the task, passive. Largest view file (689 lines) | Improve: name the vehicle at the start. Reuse as a "toy car" for Friday | M |
| MATH (11) | Counting and adding | 3 rounds: tap every object to count it, then a number button; levels 1 to 5 by phase | 12 to 14 actions. VERIFIED | Buttons min(64, ...) x 46 (22.6x16.2 mm), gap 6 (2.1 mm); object box 24x24 min | Math yes (count to 5, 10, add, take, missing). Questions spoken in PT only; EN/ES only as an echo (04_learning). VERIFIED | 30 to 50 s (ADVANCE_AT and FLY_AT 2.2 s, constants) | PROVEN PROBLEM: language value low (PT question); 2.1 mm gap between buttons | Improve: gap, EN/ES number echo before the answer | M |
| NUMBERS (12) | Numbers EN or ES with PT bridge | 3 or 4 rounds: hear and tap a digit, count and tap a digit, pop balloons in order; 1 to 5 up to 1 to 20 | About 8 actions, borderline. VERIFIED | LISTEN: 3 buttons 72x76 (25x27 mm) or 2 buttons 104x56; gap 6 (2.1 mm); balloon hit r 18 (12.7 mm) | Strong: EN/ES numbers with text, voice and pictures. VERIFIED | 30 to 45 s (HYPOTHESIS) | OVERLAP: heavy overlap with MATH (count objects, tap number) and with the ENGLISH COUNT round. Gap 2.1 mm | Merge with MATH (section 4) | M |
| LETTERS (13) | Letters and first sounds | 3 rounds (random language each round): letter to picture, picture to letter, first syllable (PT/ES); then trace the big letter | 8 to 10 actions. Trace after the answer, with an 8 s timeout (`TRACE_MAX`). VERIFIED | Cards 76x84 (27x30 mm); buttons 64x48 (22.6x17 mm); speaker 26x24 (9x8.5 mm); gap 6 (2.1 mm) | Letters in three languages, sounds, tracing. Unique reading-readiness content. VERIFIED | 40 to 60 s (HYPOTHESIS) | PROVEN PROBLEM: the language changes randomly per round with no signal to the child (HYPOTHESIS that it confuses a 4 year old). Speaker is the smallest target in the set | Improve: fix the language for the whole screen, bigger speaker | M |
| LUNCH (14) | Meal at school | MealBonus, cafeteria | Same as MEAL | Same | Same | Same | Same as MEAL | Keep as one class (VERIFIED) | S |
| DINNER (15) | Meal at home, family | MealBonus, more people at the table | Same | Same | Same | Same, longer with more diners (HYPOTHESIS) | Same | Keep | S |
| WAKE (16) | Day opening | Tap the clock, tap the boy, drag the curtains, tap birds, sun and clock for 3 joys | ACTIVE, 10 to 12 actions after the 2026-11-30 fix. VERIFIED | Clock 52x60 (18x21 mm), curtains 88x72 (31x25 mm), bed area wide | Text trio and voice trio: DESPERTADOR, SOL, BOM DIA. VERIFIED | 30 to 40 s (HYPOTHESIS) | PROVEN PROBLEM: the same animation every morning, in every phase (the brief, section 7, forbids it); only the card caption changes from phase 2 | Improve: one wake variant per weekday (section 5) | M |
| SLEEP (17) | Day closing | Drag pajamas, teddy, blanket; 3 story page taps; tap the lamp | Mostly watching, 5 to 6 actions per 30 s, long scenes (`T_END` 4.2 s, `WORD_TIME` 2.8 s). VERIFIED | Pajamas 44x36 (15.5x12.7 mm); lamp 52x60 (18x21 mm) | Words SOL, LUA, ESTRELA, BOA NOITE in three languages (text and voice). VERIFIED | 45 to 75 s (HYPOTHESIS) | PROVEN PROBLEM: the weakest bonus in INTERACTIVITY_AUDIT. Same bedroom, same clothing every night (brief asks to change clothes and the way of sleeping) | Improve: weekday variants (section 5) | M |
| POP (18) | Letters and words, action | Balloons, cloud monsters and robots float up with a letter or word; tap fires a homing cannon; 3 right pops make a round, 2 rounds | ACTIVE, 10 to 14 actions, the only bonus with timing and moving targets. VERIFIED | Whole play area is the target, nearest wins (homing); balloon about 12.7 mm | Letters in phases 1 and 2, EN words in 3, ES in 4, both in 5. Voice says the foreign word. VERIFIED | About 30 to 40 s (6 right pops, HYPOTHESIS) | HYPOTHESIS: the prompt banner is text for a child who cannot read (the voice repeats it, `REPEAT_EVERY` 9 s). Screenshot checked: clear, big targets, readable letters (VERIFIED) | Keep, expand: candidate base for a configurable game | S |

## 3. Cross-cutting findings

1. PROVEN PROBLEM: the gap between answer buttons is 6 vpx (2.1 mm) in MATH, NUMBERS and LETTERS and 0 in LANGUAGE (05_controls f.2). A near-edge tap on a different cell is likely for a 4 year old. Fix is a layout constant, size S.
2. PROVEN PROBLEM: language is spread unevenly. Per 04_learning: TEETH, SHOWER, HAIR, MEMORY have no language at all; BED, HAIR, MATH are PT only; MEAL shows EN/ES as text a non-reader cannot use; CAR gives the name after the task. Only ENGLISH, SPANISH, NUMBERS, LETTERS, POP, PETS, WAKE, SLEEP speak EN/ES. The product goal ("learn without feeling they study") is only met by about 8 of 19 kinds.
3. PROVEN PROBLEM: no review. `history` in `BonusFlow` records screen kinds, not words, and is not saved (04_learning). A word met in POP is not asked again in ENGLISH.
4. VERIFIED: bonuses are self contained (only the `Bonus` contract). This is deliberate (BONUS_GUIDE "reusable bonus screens module") and should be kept when merging.
5. VERIFIED: the bonus rule "never finishes by itself" is implemented; the real game waits for the child. HYPOTHESIS: a distracted child can sit on a screen forever (hint hand only).
6. HYPOTHESIS: ROUTINE is 7 kinds but only 4 mornings (phases 2 to 5), with breakfast fixed in phase 2 (BonusFlow.morning), so at most 3 other routine kinds are seen per full game; 3 of the 7 are never seen in a game.
7. HYPOTHESIS: duration. Nothing was timed on a device; the 20 to 40 s figures are the guide's target, not a measurement.

## 4. Similarity and merge candidates

| Group | Why similar | Verdict |
|---|---|---|
| TEETH, SHOWER (stage 1 and 2), HAIR | VERIFIED: all are "drag over N spots until clean" with `SCRUB_PER_*` constants, then a short finale | RECOMMENDATION: one small `ScrubSpots` rule helper (spots, reach, per-spot scrub, per-stroke progress). Keep the three scenes. Not one bonus. Size M |
| MATH, NUMBERS, ENGLISH (COUNT round), LETTERS | VERIFIED: "see or hear a prompt, tap one of 2 to 4 cards or buttons, voice echo, wrong = boing". Each has its own `Later`, `ADVANCE_AT`, button layout | RECOMMENDATION: one `ChoiceRound` helper (prompt, N options, layout with a safe gap, advance delay, echo). Fixes the gap problem once. Size M |
| MATH and NUMBERS | Both count objects and tap the digit; NUMBERS adds balloons in order | RECOMMENDATION: merge into one "NUMBERS" with a language setting (PT, EN, ES by phase). Size M |
| ENGLISH and SPANISH | VERIFIED: already one class with a language argument | Keep as is |
| MEAL x3 | VERIFIED: already one class with 3 scenes | Keep as is |
| DRESS, CAR, BED (pillow, teddy), SLEEP (pajamas, teddy) | VERIFIED: "drag a piece to a glowing spot, snap, wrong = bounce" | RECOMMENDATION: a small `DragToSpot` helper (grab box, snap, bounce back). Size M. Not a framework |
| BED and SLEEP | Same room, same objects (blanket, teddy, pillow) | HYPOTHESIS: they feel repetitive back to back (night then morning); the weekday variants of section 5 fix that |
| POP and MEMORY | Different | Keep both |

Rule from the brief: no premature framework. RECOMMENDATION: extract only `ChoiceRound` and `ScrubSpots` (each has 3 or more users today), do it when a bonus is next touched, and keep each helper pure (no `android.*`, like `TapTargets`, `TouchTracker`, `CountTaps` already are).

## 5. Weekday map and Friday toy day

Base facts: VERIFIED that the game has 5 phases and 5 chapters; section 7 of the brief asks for 5 weekdays, each with its own wake-up, its own pajama and way of sleeping, no identical routine, and Friday as toy day. HYPOTHESIS: phase N is already the weekday N, so no structural change is needed, only content selection.

### Proposed mapping (RECOMMENDATION)

| Day | WAKE variant | Morning routine (1 kind) | School lesson | Language focus | SLEEP variant |
|---|---|---|---|---|---|
| Monday (phase 1) | Today's WAKE (alarm, curtains), introduces the structure | none (as now); optionally BREAKFAST so day 1 teaches the loop (NEEDS USER DECISION) | LETTERS (vowels, level 1) | PT letters | Today's SLEEP, blue pajamas |
| Tuesday (2) | New: the dog or the cat wakes him (tap the pet, no alarm) | MEAL breakfast (as now) | ENGLISH | EN | New: different pajamas, read a story |
| Wednesday (3) | New: the sun or birds wake him (tap sun and birds, drag curtains) | TEETH or SHOWER | SPANISH or NUMBERS in ES | ES | New: bath then pajamas, another position |
| Thursday (4) | New: the companion or dad shakes him, he stretches | DRESS or HAIR | MATH or MEMORY (with spoken names) | EN and ES | New: teddy tucked, lamp with a star |
| Friday (5) | New: wakes excited, runs, no alarm | Toy day (below) | POP with words (both languages), show-and-tell | EN and ES | Closing with the weekly reward |

Details:
- WAKE and SLEEP: the same class with a `variant` argument (0 to 4) that changes who or what wakes him and the clothes (RECOMMENDATION, size M each: 4 new animations). The brief demands this explicitly. The current code builds one scene (VERIFIED), so this is real new art.
- The SCHOOL pool stays random-with-memory, but RECOMMENDATION: fix one learning kind per weekday so the child can learn "Tuesday is English day", and keep the secret door as the free pool (POP first).
- The ROUTINE pool today never shows 3 of 7 kinds per game (finding 6): a fixed assignment per weekday removes the gap and the random repeat.

### Friday toy day (NEEDS USER DECISION on scope)

Nothing in the 19 kinds is a toy day (VERIFIED: grep of the Bonuses list). Proposed steps, built from existing pieces where possible:
1. Choose the toy: tap one of 3 toys (new picker, `ChoiceRound`, say the English or Spanish toy name). Size S to M.
2. Pack the bag: drag the toy and 2 items to the school bag (`DragToSpot`, reuses the DRESS bag piece). Size M.
3. Play with the toy: CAR puzzle becomes a "build your toy car" (reuse, only the framing changes) or a toy ball in a short tap game. Size M.
4. Show and tell at school: the toy appears in POP as a target ("pop the TOY"), and a card says the word in EN and ES. Size S.
5. Weekly reward: a cutscene or sticker after SLEEP on Friday (not a bonus kind; belongs to flow design). Size M. NEEDS USER DECISION: which toys, whether the toy is saved, whether a parent sees a "week complete" screen.

## 6. Priority list (RECOMMENDATION, by value per effort)

1. S: add a safe gap between answer buttons (MATH, NUMBERS, LETTERS, ENGLISH/SPANISH).
2. S: speak EN or ES in MEMORY (card flip), MEAL (the food), DRESS (clothes), CAR (before building), TEETH (one word).
3. S: fix the Letters language for the whole screen and enlarge the speaker.
4. M: extract `ChoiceRound` and merge MATH with NUMBERS.
5. M: weekday variants for WAKE and SLEEP (the brief's most explicit bonus requirement).
6. M: Friday toy bonuses.
7. M: `ScrubSpots` for TEETH, SHOWER, HAIR (only if one of them is changed anyway).
8. Remove: nothing. NEEDS USER DECISION only if the 8 pool kinds feel too many for 5 weekdays; the guide forbids deleting, so use pool removal.

## 7. Limits of this audit

- Only 2 of the 19 screenshots were opened. Visual quality of the other 17 is not judged.
- Durations and action counts are estimates from code constants and the INTERACTIVITY_AUDIT; no child or device timing exists (HYPOTHESIS).
- Touch sizes are taken from 05_controls and the constants; the reference phone is 6.1 inch, 2400x1080. On a smaller or lower density phone the mm values shrink (HYPOTHESIS).
- Tests in `tests/` were not read, so the claim "every bonus can be finished with help()" is VERIFIED only from the `Bonus.java` contract and BONUS_GUIDE, not from the test code.
