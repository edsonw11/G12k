# 20 Lines review: lines_en.properties and lines_es.properties

Read-only first-pass review. Nothing was changed except this file. No tests, builds or emulator were run.
Reference: `android/app/src/main/assets/lines/lines_pt.properties`. Line numbers are the same in pt, en and es.

## Summary

**Keys per file:** pt 370, en 370, es 370. Same key set in all three (no missing or extra keys).

**Problem counts (en / es):**

| # | Problem type | en | es | Notes |
|---|---|---|---|---|
| 1 | More than 6 words | 0 | 0 | Checked on every value, placeholders counted as one word. |
| 2 | Wrong language (PT words, or same as pt) | 16 | 16 | Hard errors: PT words reach en/es through placeholders. The "same as pt" rule has 0 problems (see section 2b). |
| 3 | Glyphs the pixel font cannot draw, or `% ( ) / =` | 0 | 0 | Checked against `FontOrder.CHARS` plus `PixelFont.ACCENTED`. |
| 4 | Unnatural or wrong Spanish/English (CHECK) | 1 | 7 | First pass only, a human must confirm the Spanish. |
| 5 | Brand, real person, violence or blood | 5 | 4 | Brand: JEEP. Violence-adjacent: SMASH, HARPOON. No real person, no blood. |

Other facts:
- Font glyph set (`FontOrder.CHARS`): A-Z, 0-9, `! ? : x + - . ` ' ^ ~ ,` and space. Accent capitals in `PixelFont.ACCENTED`: `ÀÁÂÃÉÊÍÓÔÕÚÇÑ`. The Spanish `¿` and `¡` are not drawable, so the es file correctly leaves them out. `Ü` is not drawable either (not used).
- `tests/LinesFilesTest.java` already enforces: same keys, at most 6 words, no PT stop words, no value copied from pt except sounds, glyph set, same placeholders. Its `PT_STOP_WORDS` and `SAME_AS_PT_OK` lists are consistent with this review. It does NOT check placeholder values coming from Java (see problem 2).
- The pt reference itself has 3 lines above 6 words (`stage.dive.shark_swims_away` 7, `stage.flight.lets_try_again_the_gap` 8, `stage.traffic.the_last_street_school_is` 8). Not in scope (pt is the reference), noted for awareness.
- Concurrent edit noticed: `FlightStage.java` changed while I was reviewing (`tower()` now resolves the word through `Lines.get(wordKey)`). The earlier concern about `stage.flight.tower_pt` leaking Portuguese is resolved by that change. I did not review the rest of the Java changes.

### 15 worst lines

| Rank | Key | Line (en / es) | Problem | Value (en / es) |
|---|---|---|---|---|
| 1 | bonus.meal.want | 34 / 34 | 2: PT food name | en `I WANT ARROZ.` (Java passes PT `NAME[]` from `MealBonus`) |
| 2 | game.ride.lets_walk_call | 122 / 122 | 2: PT kinship word `FILHO` injected (15 keys, see 2a) | en `LET'S WALK, FILHO!` |
| 3 | bonus.math.take_many | 26 / 26 | 4: wrong grammar | es `VOLARON {b}.` |
| 4 | stage.flight.go_around_line | 422 / 422 | 4: wrong meaning, same text as go_again | es `OTRA VUELTA!` |
| 5 | stage.moon.phew_it_missed_us | 306 / 306 | 4: unnatural | es `UF! PASÓ LEJOS!` |
| 6 | bonus.math.missing | 22 / 22 | 4: odd word order | es `{a} MÁS CUÁNTO DA {sum}?` |
| 7 | stage.drive.overtakes | 386 / 386 | 4: passive, odd | es `ADELANTADOS {n} DE {total}` |
| 8 | stage.city.wow | 242 / 242 | 4: a dog bark for "wow" | es `GUAU!` |
| 9 | stage.traffic.yes_you_waited_for_green | 358 / 358 | 4: drops "green" (es keeps it) | en `YES! YOU WAITED!` |
| 10 | stage.farm.jumped | 255 / 255 | 4: tense | es `SALTO!` |
| 11 | stage.dive.use_harpoon | 248 / 248 | 5: violence-adjacent (weapon on an animal) | en `USE THE HARPOON!` / es `USA EL ARPÓN!` |
| 12 | stage.city.smash_everything | 239 / 239 | 5: violence-adjacent | en `SMASH IT ALL!` / es `APLASTA TODO!` |
| 13 | stage.drive.jeep | 371 / 371 | 5: brand (Jeep trademark) | en `JEEP!` / es `JEEP!` |
| 14 | game.ride.riiight_name | 123 / 123 | 2 (name, CHECK): PT names | en `YES, PAPAI!` / es `SÍ, PAPAI!` |
| 15 | game.banner.ride_jeep | 116 / 116 | 5: brand | en `LET'S TAKE THE JEEP!` / es `A SUBIR AL JEEP!` |

## 1. More than 6 words

None in en or es.

## 2. Wrong language

### 2a. Hard errors: Portuguese words reach en and es through placeholders (16 keys per file)

The Java passes Portuguese values into the placeholders, so the English and Spanish text shows Portuguese.

- `{food}` comes from `MealBonus.NAME` (`LEITE, PÃO, ARROZ, ...`, all PT). Affects `bonus.meal.want`.
- `{call}` comes from `Companion.call` (`FILHO`, `NETINHO`, `SOBRINHO`, `PRIMO`, all PT kinship words). Affects 15 keys, same line numbers in en and es:

| Key | Line |
|---|---|
| game.ride.lets_walk_call | 122 |
| game.ride.thats_it_right_call | 124 |
| stage.boat.look_at_the_sea_call | 198 |
| stage.boss.come_on_call_throw_the | 206 |
| stage.bottle.i_am_coming_call | 223 |
| stage.city.lets_go_for_a_ride | 238 |
| stage.fine.lets_walk_call | 264 |
| stage.flight.careful_call | 268 |
| stage.flight.hold_on_tight_call | 269 |
| stage.flight.the_tower_will_help_call | 275 |
| stage.flight.well_done_call | 284 |
| stage.space.lets_go_to_space_call | 328 |
| stage.taxi.hold_on_tight_call | 335 |
| stage.taxi.lets_go_call | 337 |
| stage.traffic.hold_my_hand_call | 354 |

Suggested fix (not applied): resolve the call word per catalog language (for example `companion.call.son`, `companion.call.cousin` keys in each file, with Java reading them through `Lines.get`), and resolve `NAME[]` for food the same way (the `CarPuzzleBonus.NAME_EN` / `NAME_ES` pattern already exists in the code). The lines themselves can stay as they are.

### 2b. "Same value as pt" check

Seven values are equal to pt. All are sounds or a real cognate, so none is a problem:
- en: `companion.cousins.bump`, `companion.pedro.bump`, `prank.talk.hahaha`, `skate.hahaha` (HAHAHA!), `stage.boss.laugh` (HA HA HA!), `stage.bottle.glub_glub` (GLUB GLUB!), `stage.monsters.slurp` (SLURP!).
- es: `stage.traffic.word_green` (VERDE, real cognate), `stage.bottle.glub_glub`, `stage.monsters.slurp`.

### 2c. Names that are Portuguese (CHECK, owner decides)

Character names are PT in every file (`PAPAI`, `MAMÃE`, `PEDRO`, `BIA`). In es, `PAPAI` and `MAMÃE` are PT forms (Spanish would be `PAPÁ` / `MAMÁ`). Lines `game.ride.riiight_name` (123) and `stage.bottle.thank_you_name` (226) use `{name}`. Owner decides whether to keep the PT names in en/es.

## 3. Glyphs the pixel font cannot draw

None. No `% ( ) / =` and no character outside the glyph set in en or es. Spanish `¿` and `¡` are absent, which is correct because the font cannot draw them (for example `companion.mom.bump=ESTÁS BIEN?` has no `¿`, which is acceptable).

## 4. Unnatural or wrong grammar (CHECK, first pass)

| Key | Line | Value | Problem | Suggestion |
|---|---|---|---|---|
| bonus.math.take_many (es) | 26 | `VOLARON {b}.` | Wrong: a verb with a number, no subject. | `{b} SE FUERON VOLANDO!` |
| bonus.math.missing (es) | 22 | `{a} MÁS CUÁNTO DA {sum}?` | Understandable but odd. | `{a} MÁS CUÁNTO ES {sum}?` |
| stage.city.wow (es) | 242 | `GUAU!` | A dog bark, not "wow". | `UAU!` (used already in `stage.moon.wooow_so_high`) |
| stage.flight.go_around_line (es) | 422 | `OTRA VUELTA!` | Same text as `go_again`, but en means a landing abort ("GO AROUND"). | `VUELVE A SUBIR!` |
| stage.moon.phew_it_missed_us (es) | 306 | `UF! PASÓ LEJOS!` | Unnatural. | `UF! NO NOS TOCÓ!` |
| stage.drive.overtakes (es) | 386 | `ADELANTADOS {n} DE {total}` | Passive, odd for a child. | `ADELANTASTE {n} DE {total}` |
| stage.farm.jumped (es) | 255 | `SALTO!` | Reads as a noun ("a jump"); en is past tense `JUMPED!`. | `SALTÓ!` |
| stage.traffic.yes_you_waited_for_green (en) | 358 | `YES! YOU WAITED!` | Drops "green", so the lesson is lost (es keeps `ESPERASTE EL VERDE`). | `YES! YOU WAITED FOR GREEN!` |

## 5. Brand, real person, violence or blood

| Key | Line | en | es | Issue | Suggestion (owner decides) |
|---|---|---|---|---|---|
| stage.drive.jeep | 371 | `JEEP!` | `JEEP!` | Jeep is a trademark. | Generic name, for example `OFF-ROAD CAR!` / `4X4!` |
| game.banner.ride_jeep | 116 | `LET'S TAKE THE JEEP!` | `A SUBIR AL JEEP!` | Same brand. | Same as above |
| stage.dive.use_harpoon | 248 | `USE THE HARPOON!` | `USA EL ARPÓN!` | A weapon aimed at a shark. | Owner decides, for example a non-weapon tool |
| stage.city.smash_everything | 239 | `SMASH IT ALL!` | `APLASTA TODO!` | Destruction wording. | Softer, for example `KNOCK IT ALL DOWN!` / `TUMBA TODO!` |
| companion.pedro.stomp | 98 | `SMASH!` | `PUM!` | Destruction word in en only (es is a sound). | `SPLAT!` already used by cousins; owner decides |

No real person and no blood or gore found.

## Not checked

- Java code and tests were not run (per the brief).
- The Spanish is a first pass only: every CHECK item needs a native reviewer.
