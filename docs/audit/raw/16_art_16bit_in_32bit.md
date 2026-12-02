# 16 bit art in the 32 bit look: audit (read only)

Scope: `android/app/src/main/res/drawable-nodpi` and the Java screens of the bonus games under `android/app/src/main/java/com/g12k/papai`. No code was changed for this report. Line numbers are from the files as they were read on 2026-12-02.

## How the 32 bit look works in the code (VERIFIED)

| Mechanism | Where | What it does |
|---|---|---|
| Twins are registered per bitmap | `Renderer.java:172-179` (`load`) | A bitmap loaded through `Renderer.load` gets `<name>_hd` into `HdCanvas.TWINS` and `<name>_hd4` into `HdCanvas.TWINS4`, when those drawables exist. |
| Twin is drawn on the 32 bit canvas | `HdCanvas.java:58-90` | If a bitmap has no entry in `TWINS`, the base bitmap is drawn as it is (16 bit look). If it has one, the 2x or 4x twin is picked by magnification (`HdChoice`). |
| Pixel font text on the 32 bit canvas | `PixelFont.java:98-108` | On an `HdCanvas`, every glyph is drawn from the smooth atlas `font_x4` (scale 1) or from `font_x8` (scale 2 and up). The pixel atlas `font` is only used on a canvas that is not an `HdCanvas`. |
| Which canvas is the 32 bit one | `GameView.java:276` | `lowCanvas = k > 1 ? new HdCanvas(low) : new Canvas(low)`. The source of `k` (around `GameView.java:273`) was not read in full. |

Consequence (VERIFIED by code): pixel font text is NOT drawn with the pixel glyphs in the 32 bit look, so "text uses the pixel font" is not the cause of a 16 bit look on that path. A bitmap without a twin IS drawn at 16 bit resolution.

## (a) Drawable base names without an `_hd` or `_hd4` twin (VERIFIED)

Checked every name in `drawable-nodpi` (base name = file name without extension and without `_hd` / `_hd4`).

| Base name | Missing `_hd` | Missing `_hd4` | Note |
|---|---|---|---|
| `font` | no | yes | Pixel font atlas, loaded by `Renderer.java:81`. Used by `PixelFont` directly, not through `load`. |
| `font_x4` | yes | yes | Smooth 4x text atlas, loaded by `Renderer.java:157-160` with `decodeResource`. Not a sprite. |
| `font_x8` | yes | yes | Big 8x text atlas, loaded by `Renderer.java:163-168` with `decodeResource`. Not a sprite. |

All other base names (sprites, cars, people, objects, icons) have both twins.

## (b) Pixel font text (`PixelFont`, `px.text`, `font.draw`) in the bonus screens (VERIFIED: the call exists at the listed lines)

Note: there is no `PetsBonus.java` and no `SpanishBonus.java` / `EnglishBonus.java` in the project. The cat is drawn in `BedBonusView.java`, the dog in `FeedPetsBonusView.java`, and Spanish and English are both `LanguageBonus` / `LanguageBonusView`.

### WakeBonus
| File | Lines | Call | Text |
|---|---|---|---|
| `WakeBonusView.java` | 66 | `px.text` scale 2 | weekday name (big plate) |
| `WakeBonusView.java` | 67 | `px.text` scale 1 | wake up line, rows |
| `WakeBonusView.java` | 230 | `px.text` scale 1 or 2 | "Z" |
| `WakeBonusView.java` | 553-555 | `px.text` scale 2 | pt / en / es banner words (`WordArt`-style banner) |

### BedBonus
No pixel font text in `BedBonusView.java`. The cat is a bitmap (see the cat case below).

### SleepBonus
| File | Lines | Call | Text |
|---|---|---|---|
| `SleepBonusView.java` | 171 | `px.text` scale 1 or 2 | "Z" |

### PetsBonus (the cat) and FeedPetsBonus (the dog)
| File | Lines | Call | Text |
|---|---|---|---|
| `FeedPetsBonusView.java` | 479 | `px.text` scale 2 | "?" bubble |
| `FeedPetsBonusView.java` | 487-488 | `px.text` scale 2 | "DOG" / "PERRO" |
| `FeedPetsBonusView.java` | 495 | `px.text` scale 1 | "AU AU!" |

### SpanishBonus / EnglishBonus (LanguageBonus)
| File | Lines | Call | Text |
|---|---|---|---|
| `LanguageBonusView.java` | 16 | `px.text` (fit scale) | phrase at the top |
| `LanguageBonusView.java` | 67, 93 | `WordArt.draw` | pictures of the words (bitmaps with twins, no pixel font) |
| `LanguageBonusView.java` | 35 | `px.text` (label scale 1 or 2) | labels (`label` helper) |
| `LanguageBonusView.java` | 94 | `px.text` (fit scale) | phrase in the main screen |

### NumbersBonus
| File | Lines | Call | Text |
|---|---|---|---|
| `NumbersBonusView.java` | 25 | `px.text` scale 2 | word of the target |
| `NumbersBonusView.java` | 49 | `px.text` scale 2 | language chip |
| `NumbersBonusView.java` | 86 | `px.text` scale 2 | number on a lit balloon (digits) |
| `NumbersBonusView.java` | 107, 109 | `px.text` scale sc / 1 | digit and word on a button |
| `NumbersBonusView.java` | 111 | `px.text` scale sc | digit on a button |
| `NumbersBonusView.java` | 137 | `px.text` scale 1 | digit on a balloon |
| `NumbersBonusView.java` | 141 | `px.text` scale 2 | word on a result |

### LettersBonus (umbrella)
| File | Lines | Call | Text |
|---|---|---|---|
| `LettersBonusView.java` | 60 | `px.text` scale 1 | trace hint |
| `LettersBonusView.java` | 75 | `px.text` scale 2 | language chip |
| `LettersBonusView.java` | 92 | `px.text` scale 6 | the big target letter |
| `LettersBonusView.java` | 124 | `px.text` scale sc | letter on a card |
| `LettersBonusView.java` | 133-134 | `px.text` scale sc | syllable head and rest |

### BottleStage
| File | Lines | Call | Text |
|---|---|---|---|
| `BottleStageArt.java` | 29 | `px.text` scale 1 | "SUBIR" / "PULAR" |
| `BottleStageArt.java` | 41 | `px.text` scale 1 | "DESCER" |

`BottleStageView.java` has no `px.text` call (it draws sprites only).

## The six cases the owner reported

Verdict key: BITMAP NO TWIN = the drawn bitmap has no `_hd` / `_hd4` twin (VERIFIED). PIXEL FONT = drawn with a `px.text` call (VERIFIED). UNKNOWN = not verified by reading the code.

| # | Reported | File and line that draws it | Verdict |
|---|---|---|---|
| 1 | The cat (PetsBonus) | `BedBonusView.java:67` draws `px.cat0` / `px.cat1` at scale 2. `cat_0` and `cat_1` are loaded with `Renderer.load` (`Renderer.java:102-103`) and have `_hd` and `_hd4` twins. There is no `PetsBonus` class. | NOT a missing twin. Not pixel font. UNKNOWN cause. |
| 2 | Characters in the Spanish bonus | `LanguageBonusView.java:67` (option cards) and `:93` (learn screen) call `WordArt.draw`, which draws `px.comp[...]` at `WordArt.java:355-367`. `comp` is loaded with `Renderer.load` (`Renderer.java:93`) and has twins. | NOT a missing twin. Not pixel font. UNKNOWN cause. |
| 3 | Digits 3 4 5 2 in the numbers bonus | `NumbersBonusView.java:86, 107, 111, 137`: `px.text` digits. | PIXEL FONT call (VERIFIED). On the 32 bit canvas these glyphs come from `font_x4` / `font_x8` (`PixelFont.java:98-108`). UNKNOWN cause for the 16 bit look. |
| 4 | Umbrella letters in the letters bonus | The letter: `LettersBonusView.java:92` (`px.text` scale 6) and `:124`. The umbrella picture: `LettersBonus.java:66` `extra("x_umbrella", ...)`, drawn in `LettersBonusView.drawExtra` (case body not read in full). | Letters: PIXEL FONT call (VERIFIED), cause UNKNOWN. Umbrella picture: vector drawing, no bitmap (VERIFIED only for the extra key; body UNKNOWN). |
| 5 | A sprite in the sleep bonus | `SleepBonusView.java:287-289`: the companion `px.comp[...]` sprite, which has twins (`Renderer.java:93`). The "Z" letters are at `SleepBonusView.java:171` (PIXEL FONT). | The companion bitmap has twins: NOT a missing twin. UNKNOWN cause. |
| 6 | Weekday name in the wake bonus | `WakeBonusView.java:66`: `px.text(name, ..., 2, ...)`. | PIXEL FONT call (VERIFIED). Scale 2 uses the big smooth `font_x8` on the 32 bit canvas. UNKNOWN cause. |

Summary: none of the six items is explained by a bitmap without a twin, because every sprite they draw has its twins. The text items are pixel font calls, but on the 32 bit canvas the code draws them with the smooth atlases. The real cause is not established by reading the code. It could be a build or device issue, a canvas that is not `HdCanvas`, or a path not read here. Running the app in 32 bit mode would be needed to confirm (not done: read only task).

## Other things noticed (not changed)

- `Game.java:1670, 1717, 1788, 1795` and `SkateRide.java:353` also draw "UAU!" (out of scope).
- `MapView.java:148` draws "ESTRELA!" (out of scope).
- `tools/test_apk_twins.py` only counts pictures in the APK. It does not check that each sprite has its twins, so it would not catch the (a) list above.
