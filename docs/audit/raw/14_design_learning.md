# TASK 14: Learning system design (G12K)

Date: 2026-12-01. Design only. No code, git, build or emulator was touched. Only this file was written.

Tags: VERIFIED = read in a file this session (source is `docs/audit/raw/03_speech.md`, `04_learning.md`, `Words.java`, `MainActivity.java`, `LineCatalog.java`, `itensAresolver.md`). HYPOTHESIS = my inference, unproven. RECOMMENDATION = what I propose. NEEDS USER DECISION = the owner must choose.
Paths: `JP/` = `android/app/src/main/java/com/g12k/papai/`.

---

## 0. Summary

1. VERIFIED starting point: 55 words (PT/EN/ES, 8 categories, no level, no age) in `JP/Words.java`; about 54 hard-coded `say("en"|"es", ...)` sites and many per-stage word labels live outside the bank; no mastery, no spaced repetition, no album, no age band, no language choice, no per-language save (04_learning.md). `lines_en/es.properties` are never loaded (`MainActivity.java:41`, `LineCatalog.DEFAULT_LANG = "pt"`).
2. RECOMMENDATION: a pure Java module `learn` (no `android.*`, no `java.awt`, no file or clock access except through 3 tiny interfaces) with 5 parts: Lexicon (data), Profile (per child, per language), Scheduler (Leitner), Planner (picks words for a stage or bonus), Album + Parent view (read models).
3. RECOMMENDATION: stages stop calling `say("en", "DOG")`. They call `learning.expose(wordId, Context)` and `learning.recordOutcome(wordId, outcome)`. The module decides what to show and say. Fewer bubbles, because exposure is a word card, not a dialogue (section 8).
4. RECOMMENDATION: migrate in 9 small steps (section 13); step 1 and 2 change no behaviour.
5. HYPOTHESIS everywhere about learning effect (section 14). Nothing here is claimed to teach English or Spanish until measured.

---

## 1. Goals and non-goals

Goals (from the owner brief, `itensAresolver.md` sections 4 and 11, VERIFIED): learning happens inside the action; few or no bubbles; EN and ES; levels; vocabulary progression; spaced repetition; adaptation by age band; a child, a young person and an adult must all be served; no traditional exercise app.

Non-goals (RECOMMENDATION): no accounts, no network, no ads, no analytics upload (the app has "No permissions, no network, no ads", `MainActivity.java` class comment, VERIFIED, and this design keeps it). No leaderboards. No streak guilt, no timers that punish, no loss of items, no "come back" nags. No brand names or licensed characters in any word, picture or example.

Design rules (RECOMMENDATION, "no dark patterns"):
- Mastery only goes up visibly. A forgotten word drops a Leitner box internally but the album never shows a loss, never removes a sticker, never shows a counter of failures to the child.
- No variable-ratio rewards, no loot boxes, no purchases, no countdown pressure tied to learning.
- No rewards for time spent; rewards only for discovering a word (first correct meeting).
- The child can mute or skip any language screen without penalty (bonus screens are currently blocking, VERIFIED `Bonus.java:7-12`; whether to keep them blocking is NEEDS USER DECISION, D6).
- Parent view is local, behind a simple adult gate (not a purchase wall).

---

## 2. Module boundary and contract

### 2.1 Where it lives

RECOMMENDATION: package `com.g12k.papai.learn` (sub-directory `JP/learn/`), classes public only where the game must call them. Reason: the existing code is one flat package with package-private classes (VERIFIED: `final class Words`, `final class LineCatalog`). A sub-package makes the dependency direction visible: game code imports `learn`, `learn` imports nothing from the game. Whether the build scripts and the tests runner (`tests/`, 76 files, compiled to `build/test-classes`) accept sub-packages was NOT checked (HYPOTHESIS that it works). Step 1 of the migration verifies it. If it does not work, fallback: same package, prefix `Learn*`, and a test that fails if any `Learn*` class imports a game class (see test T-ARCH).

Hard rules for the module:
- No `android.*`, no `java.awt.*`, no `System.currentTimeMillis()`, no `Random` created inside, no `File`, no `SharedPreferences`.
- Time comes from `Clock`, randomness from a seeded `java.util.Random` passed in, storage through `LearnStore`, lexicon text through `LexiconSource` (same idea as `LineSource`, which already exists and is VERIFIED to be pure: `LineCatalog` "Pure: the text comes from a LineSource").
- Fits the project's character set rule: strings upper case with only font characters (`Words.java` class comment, VERIFIED). The lexicon keeps a display form (font safe, upper case) and a speech form (for TTS, may contain accents; today `WordPicker.spoken()` maps Ã/Ê/Ç to ASCII for the voice, VERIFIED, so speech form is its own field).

### 2.2 Ports (interfaces the game implements)

```java
public interface Clock { long nowDay(); }                 // days since epoch, local; tests pass a fake
public interface LearnStore {                              // key/value text, one blob per (profile, language)
    String read(String key);                                // null if absent
    void write(String key, String value);
}
public interface LexiconSource { String load(String name); } // same shape as LineSource
```

### 2.3 Public facade

```java
public final class Learning {
    public Learning(LexiconSource lex, LearnStore store, Clock clock, long seed);

    // setup
    public void selectProfile(String profileId);            // "p1"; default "p1"
    public void setTarget(Lang lang);                       // EN or ES (NEEDS USER DECISION D1: one at a time or both)
    public Lang target();
    public void setAgeBand(AgeBand band);                   // KID, TEEN, ADULT (D2)
    public void setUiMode(UiMode mode);                     // hint language: PT only, PT+target, target only

    // while playing
    public List<WordRef> pick(Slot slot, int count);        // words for a stage or bonus, see 6
    public Exposure expose(String wordId, Surface surface); // returns what to show and say, see 8
    public void record(String wordId, Outcome outcome);     // FIRST_MEET, SEEN, CORRECT, CORRECT_FAST, WRONG, SKIPPED
    public Phrase phrase(String phraseId);                  // short phrases, see 9
    public Dialogue dialogue(String dialogueId);

    // read models
    public Album album();                                   // see 7
    public ParentReport report();                           // see 10

    // lifecycle
    public int version();                                   // bumps on any change, like Game.saveVersion
    public void flush();                                    // writes through LearnStore
}
```

`Surface` = how the word is met (CARD, VOICE_ONLY, LABEL_ONLY, CHOICE). `Slot` = (stageId or bonusKind, themes, maxNew, mode). `Outcome` is the only way the game reports what the child did. Contract: the module never throws on an unknown id (returns an empty result and counts it in `report().unknownIds`), the same philosophy as `LineCatalog` (VERIFIED: "a typo never crashes the game").

`version()` mirrors `Game.saveVersion` and the 1 s save check in `MainActivity` (VERIFIED `SAVE_CHECK_MS = 1000`), so persistence needs one extra line there.

---

## 3. Vocabulary model

### 3.1 Entry (data-driven)

One entry per concept, not per language. Fields:

| Field | Meaning | Example |
| --- | --- | --- |
| `id` | stable key, never renamed (matches today's `Words` ids so saved data and art keep working) | `dog` |
| `pic` | picture id for `WordArt` (today the `pic` field, VERIFIED) | `dog` |
| `cat` | category | `animal` |
| `themes` | stage themes where it fits, 0..n | `farm`, `safari` |
| `level` | 1..5, see 5 | `1` |
| `kind` | NOUN, VERB, ADJ, NUM, COLOR, PHRASE, COMMAND, PLACE | `NOUN` |
| `pt`, `en`, `es` | display form (font safe, upper case) | `CACHORRO`, `DOG`, `PERRO` |
| `sp_pt`, `sp_en`, `sp_es` | optional speech form (only when different) | `sp_pt=` empty |
| `audio` | optional recorded clip id per language, empty means TTS | none today |
| `cognate` | true when PT and target are equal (7 pairs today: GATO, CASA, NARIZ, BOCA, PATO, VACA, SOL; VERIFIED) | `es:true` |
| `tags` | flags: `needs_art`, `abstract`, `family_safe` | |
| `since` | lexicon version that added it | `1` |

Notes:
- `cognate` replaces the ad hoc filter in `PopTargetRules` (`pt != foreign`, VERIFIED) with data. HYPOTHESIS: cognates are easier, so give them a lower level, not exclusion.
- `audio` exists so a future recorded voice can replace TTS (TTS needs installed offline voices, `VoicePicker`, VERIFIED; a phone without EN/ES voices shows text only, per the `Voice.java:15-16` comment, behaviour on a real phone is HYPOTHESIS). The field is optional; no audio files are required for this design. Recording or licensing audio is NEEDS USER DECISION (D8).
- `orange` is in FOOD and COLOR today (VERIFIED). The data model keeps one concept with two cats via `cat=food` plus `cat2=color`. The id stays `orange`.

### 3.2 File format

Plain text, no library, parsed like `LineCatalog.parse`. File `assets/learn/lexicon_v1.tsv` (tab separated, `#` comments, header row). One row per concept:

```
# id	pic	cat	kind	level	themes	pt	en	es	sp_pt	sp_en	sp_es	flags
dog	dog	animal	NOUN	1	farm,home	CACHORRO	DOG	PERRO			
cat	cat	animal	NOUN	1	home	GATO	CAT	GATO			cognate_es
bird	bird	animal	NOUN	1	sky,farm	PASSARO	BIRD	PAJARO	pássaro		
```

Why TSV and not JSON: the project has no JSON dependency in the pure code path (HYPOTHESIS, I did not grep for one) and `LineCatalog` already shows the project's style: hand parser, tolerant, falls back instead of crashing. Phrases and dialogues use separate files (section 9).

RECOMMENDATION: the lexicon is validated by one test on the JVM (T-LEX-*). The current 55 entries are moved from Java code into this file by a generator step, so nothing is typed twice.

---

## 4. Language selection and the lines catalog

VERIFIED facts: there is no language selection; both EN and ES are always in the pools; per-round language is random in code; `lines_en.properties` and `lines_es.properties` have the same 274 keys as `lines_pt` but are never loaded.

Design: three separate settings, because they are different things.

| Setting | Values | Drives | Default |
| --- | --- | --- | --- |
| `native` | PT (fixed for now) | meaning hints, parent text | PT |
| `target` | EN, ES | which language the word exposures, commands and phrases use | NEEDS USER DECISION D1 |
| `bubbleLang` | PT, or `target` | which `lines_*.properties` the existing bubbles use | PT |

Findings and recommendations:
- The existing line files are not the learning channel. RECOMMENDATION: do not switch the bubbles to EN or ES wholesale. A child who cannot read English would see only unreadable bubbles; HYPOTHESIS that full-target bubbles hurt young children, and it conflicts with the owner's wish to reduce bubbles.
- RECOMMENDATION: keep `LineCatalog` as is and load `lines_<target>` as a second catalog used only for a small set of "bilingual shout" keys (greetings, thanks, praise: for example `game.praise`, companion events). That uses assets that already exist, at near zero cost. Which of the 274 keys qualify is an editorial pass (HYPOTHESIS: about 30 to 50 of them, not counted).
- Both-languages mode (D1): RECOMMENDATION default "one target at a time, switchable from the parent view or a small flag screen on the map", because Leitner boxes are per word per language and mixing two new languages for a child under 7 doubles load (HYPOTHESIS). Today ch3 = EN, ch4 = ES, ch5 = alternating (VERIFIED `PopTargetRules.langFor`). Proposed mapping: with a target set, chapters use the target; the owner can choose "both" to keep today's behaviour (also the only mode that keeps 100% of the existing content in play).
- When `target` is ES, the 7 cognate pairs (ES equals PT) are shown as "same word" with no extra drill (level 1, `cognate_es`).
- The two existing "EN only / ES only" screens (ENGLISH, SPANISH bonuses) stay; the one not in `target` is hidden when D1 = one language. NEEDS USER DECISION D1b.

---

## 5. Levels, progression and age bands

### 5.1 Word levels (data, not code)

| Level | Content (examples from the existing bank) | Count today (VERIFIED where noted) |
| --- | --- | --- |
| 1 | concrete, picture-friendly, short, many cognates: dog, cat, apple, mom, red, one..three, sun, hello | most of the 55 |
| 2 | colours, numbers to 10, body, food, simple places | |
| 3 | verbs and commands (go, stop, jump), more nouns by theme, polite words | none today (VERIFIED: no commands) |
| 4 | short phrases (3 to 5 words), adjectives, directions | 7 phrases today as fixed units |
| 5 | mini dialogues, question and answer, numbers to 20 and beyond | none today |

Level is assigned by hand in the lexicon file. HYPOTHESIS: the assignment is a judgment and is not validated by data. The report (section 10) can show, after real play, which words are missed most, so the owner can re-level (RECOMMENDATION: re-level using logged results, not guesses, but only after real use, and the data stays on device).

### 5.2 Progression rule ("unlock the next band of words")

- A "band" = words of one level. Level L+1 starts mixing in (at most 1 new word per exposure slot) when at least 70% of the words of level L that the child has met are in box 2 or higher, or when the child has met them all at least once. The 70% number is a starting guess (HYPOTHESIS), kept in a config file, not in code.
- Never a hard gate: if the child has met nothing new in a stage, the planner may still offer a level+1 word marked "preview". No progress is blocked by language performance (VERIFIED today: stages never block on words, only bonuses; keep that).
- The existing chapter number (1 to 5, VERIFIED as the only difficulty today) sets a floor and a ceiling for the level: chapter n allows levels 1..n. Mastery moves the pick inside that window. RECOMMENDATION: chapter caps the level so the story still gets harder in a known way; the module adds "personal" difficulty inside the cap.

### 5.3 Age bands

NEEDS USER DECISION D2: how the band is chosen. Options: (a) the parent picks in the parent view; (b) the game asks "how old are you" on first start; (c) infer from play. RECOMMENDATION: (a) with a default of KID, no birth date stored, no name stored. Inference (c) is HYPOTHESIS-level fragile and creepy for children, so avoid.

| Band | Intended | Differences (data in `bands.cfg`) |
| --- | --- | --- |
| KID (about 4 to 8) | | Only level 1..3 until the parent changes it; PT meaning always shown; slow, voice-first; no reading required to progress; large picture; max 1 new word per slot; choice screens with 2 options |
| TEEN (about 9 to 14) | | Levels 1..5; target text shown with PT on tap; 3 options; faster rounds; phrases from level 3 |
| ADULT | | Levels 1..5 with PT hint optional; target-only text allowed; 4 options; commands in target language only; spelling rounds |

The age ranges are labels for the parent, not a measured claim; the numbers come from common practice and are HYPOTHESIS, not tested for this game. The existing code only mentions "5 year old" and "4 year old" in comments (VERIFIED), so the current design target is roughly 4 to 5; the other bands are new products (the owner brief asks for them, `itensAresolver.md` section 11).

---

## 6. Per-word mastery and spaced repetition (Leitner)

### 6.1 State per word (per profile, per target language)

```
WordState { int box;        // 0 = unseen, 1..5
            int seen;       // exposures
            int right;      // correct answers
            int wrong;      // wrong answers
            long lastDay;   // Clock.nowDay at last update
            long dueDay;    // when it is due again
            byte flags; }   // bit0 = in album, bit1 = ever correct-fast
```

### 6.2 Boxes and intervals

| Box | Meaning | Due after (game days of play, see below) |
| --- | --- | --- |
| 0 | never met | n/a |
| 1 | just met or just failed | 0 (can come back in the same session, after other words) |
| 2 | | 1 day |
| 3 | | 3 days |
| 4 | | 7 days |
| 5 | known | 21 days |

Intervals are a starting guess (HYPOTHESIS). They are config, not code, in `learn.cfg`. Standard Leitner practice; whether these exact numbers help children is not established for this game.

Rules, kept small so the test list can prove them:
- FIRST_MEET: box 0 to 1, album bit set. Not a quiz. It is only "you found a new word".
- SEEN (passive exposure, no answer): increments `seen`; never changes the box. Reason: a word heard in the background is not evidence of knowing it (HYPOTHESIS that passive exposure helps recognition; it is not evidence of mastery, so it does not promote).
- CORRECT: box +1 (max 5), `dueDay = today + interval(box)`.
- CORRECT_FAST (answered before the hint timer): same as CORRECT, sets the flag. Does not skip boxes (keeps the rules simple).
- WRONG: box becomes max(1, box - 1) (not straight to 1: gentler for children; RECOMMENDATION). `dueDay = today`. The word is re-offered later in the same session, not immediately (planner spacing, 6.3).
- SKIPPED: no change. Skipping is free.
- A "day" is a calendar day from `Clock.nowDay()`. If the child plays 3 times in one day, due dates do not advance, so words in box 3+ appear no more than once per session even if due. That is a deliberate limit (RECOMMENDATION: a calendar-day clock is simpler and cannot be gamed; a play-time clock is NEEDS USER DECISION only if testing shows children play in rare long bursts).
- Clock going backwards (device date changed): treat `today < lastDay` as `today = lastDay`. No penalty.
- No decay display, no "you forgot" screens (dark pattern rule).

### 6.3 Planner: choosing words for a slot

`pick(slot, count)` fills `count` words with this priority (all deterministic given the seed, so testable):
1. Due words (box 1..5 with `dueDay <= today`), within the level window, not shown in the last N exposures (N = 3, spacing within a session), up to 40% of the slots.
2. New words (box 0) of the allowed level, matching `slot.themes`, up to `maxNew` (default 1 for KID, 2 for TEEN and ADULT).
3. Fillers: known words (box 4..5) that fit the theme, so a stage can still show its scenery words.
4. If the theme has too few words, relax the theme before relaxing the level.

Anti-repetition: the same word is never offered twice in a row; at most 2 of the 3 last exposures may be the same category (config, HYPOTHESIS).

Stage vocabulary that must stay (the stage shows a fixed word because the picture is the word, for example a dolphin in the boat stage): the stage passes `Slot.fixed(wordId)`. Then the module only records `SEEN` and updates the album; no choice. That is the migration path for the 54 `say` sites (section 12).

### 6.4 What the child answers, and where

VERIFIED today: only the 19 bonus kinds and the helicopter shoot make the child answer; stages never do. RECOMMENDATION: keep that, and add micro-checks only where the action already exists, for example "pick the lane that says STOP" in a driving stage, "tap the animal named in the target language" in a safari, "shoot the target that says RED". A micro-check is an `Outcome` report; failure has no penalty beyond the game's normal physics. HYPOTHESIS: in-action micro-checks give more useful practice than a separate quiz; this is not tested here.

---

## 7. Word album

- RECOMMENDATION: a "collection" screen (reachable from the map, not blocking). One page per category; each word is a sticker slot. Slot states: hidden silhouette (box 0), found (box 1+), shiny frame (box 5, see below).
- Found on FIRST_MEET. A word never leaves the album (dark pattern rule).
- "Shiny" (box 5) is a simple visual state only. No currency, no random draw.
- Tap a sticker: shows the picture, the PT word, the target word, speaks it (TTS). That makes the album a free listening tool. HYPOTHESIS: children use it for review; not tested.
- Read model: `Album` has `pages()`, each with `cells(wordId, state, pic, labelPt, labelTarget)`. No Android classes; the renderer is a new view in the game.
- Completion: percentage per category and total. RECOMMENDATION: show "12 of 55" style counts for found words only; no "you are missing X" nag.
- Today there is an animal photo counter for the jeep safari (`FOTOS n DE m`, VERIFIED). RECOMMENDATION: treat those 8 animals as album words so the photo is also an album entry (small integration, step 7).
- Album is per language: switching target shows that language's progress (section 11).

---

## 8. How every stage injects words without extra speech bubbles

VERIFIED: stages add words by `Stage.say(lang, text)` (voice only, no bubble) and draw their own label with a timer next to it (`labelEn/labelEs/labelT`, `DiveStage.java:503-506`, etc.). Word labels are not bubbles; the bubbles are the 274 PT line keys. So the injection can already be bubble-free, but it is scattered and untracked.

Design: one call site per exposure, one renderer for the label.

1. A stage declares its themes once: `learning.pick(Slot.of("dive", themes("sea"), maxNew=1), 6)` at stage start gives the 6 candidate words (due first, then new, then fillers). Stages with picture-bound words use `Slot.fixed(id)`.
2. When the scene event fires (a turtle swims in), the stage calls `Exposure e = learning.expose("turtle", Surface.CARD)`.
3. `Exposure` carries what to do: `text` (display forms by mode), `speak` list (lang plus speech form, in order), `holdSeconds`, `showPtHint` flag. The stage passes `speak` to `game.voice` (as today) and the label to a shared `WordChip` view (the label on screen near the object, no box, no tail, not queued in `Speech`, never cuts the companion line).
4. One word at a time on screen, global minimum gap (config, for example 2.5 s KID, 1.5 s ADULT; HYPOTHESIS values) enforced by the module, so a busy scene cannot spam labels. This also fixes the lag problem the audit saw (the voice queue caps at 3 and flushes, VERIFIED `Voice.MAX_QUEUE`).
5. Repetition without a quiz: when a due word is also in the scene (a "known" filler), the stage may show the word with the PT hint off (recall) or only voice. That is "repetition in context" with zero extra UI.
6. Surface choice by mastery (RECOMMENDATION): box 0 to 1 = CARD (picture, target, PT, voice both); box 2 to 3 = target text + voice only; box 4 to 5 = voice only or nothing, with a chance to be the answer of a micro-check. HYPOTHESIS: fading support with mastery helps and also removes clutter as the child learns.
7. Words that are commands (go, stop, wait, jump, left, right): the command is spoken and shown as a pictogram arrow or icon; the child learns it from the action result. No bubble.
8. Ending a stage: one "new words found" strip on the existing clear card (`ClearCard`), showing up to 3 stickers, no text screen, skippable. Optional (NEEDS USER DECISION D6: whether to touch ClearCard).
9. Bubbles that stay (companion reactions, 36 keys, VERIFIED) are not touched by this module. The bubble reduction itself is another task (03_speech.md); this design does not need a bubble to teach.

Rule for stage authors: a stage may not hold its own word arrays for teaching. It may hold ids. (Checked by test T-ARCH2, step 8.)

Per stage themes (RECOMMENDATION, derived from the words VERIFIED in 04_learning.md): FLIGHT: sky, city, tower; TAXI: places; BOTTLE: baby, toys; BOSS: fruit; FINE: police, vehicles; CITY_RIDE: transport, signs; BRIDGE: river animals; MONSTERS: colours; BOAT and DIVE: sea; SPACE and MOON: space; TRAFFIC: colours as lights, numbers, directions; Drive/jeep: safari; school bonuses: school, body, numbers, letters.

---

## 9. Short phrases and mini dialogues

VERIFIED: no sentence building, no EN/ES dialogues, no EN/ES commands. 7 fixed phrases exist (`PHRASE` category).

### 9.1 Phrases

File `assets/learn/phrases_v1.tsv`: `id, level, themes, pt, en, es, slots`. A phrase is built from words by slot: `I WANT {food}` / `EU QUERO {food}` / `QUIERO {food}`; `slots` names the category that fills it. This reuses the vocabulary (a word learned once fills many phrases) and keeps the file small. Slot filling is deterministic by seed.

Candidate starter set (RECOMMENDATION, 12 phrases, level 3..4, all kid-safe): hello, goodbye, please, thank you, yes, no, I want X, I see X, it is X (colour), where is X, come here, let us go. Wording per language must be reviewed by a speaker (NEEDS USER DECISION D8: who reviews EN and ES; no machine translation is assumed correct, HYPOTHESIS that the file is fine until reviewed).

### 9.2 Mini dialogues

- Structure: 2 to 4 turns, 2 speakers (companion or a stage character and the child). A turn is a line with an id; the child's turn is a choice among 2 or 3 phrase ids, not typed text.
- Example flow (shop in a bonus): character says "WHAT DO YOU WANT?" (voice, pictogram of a question); the child taps one of two food stickers; the character answers "AN APPLE, PLEASE" and the child hears it. No bubble: the character line is voice plus the word chip.
- Format `assets/learn/dialogues_v1.tsv`: `dlg_id, level, theme, turn, speaker, phraseId|text keys, choices`.
- Outcome mapping: a right pick = CORRECT for the words in the phrase; a wrong pick has an in-world result (the character gives the pear), no failure screen. 
- Limits: dialogues are the slowest, most expensive content (writing, review, voices). RECOMMENDATION: start with 3 dialogues, in the bonus screens only, and judge by use. Using the existing bubble system for them is explicitly NOT recommended (the owner wants fewer bubbles, VERIFIED in brief section 4).
- The `lines_en` and `lines_es` files can supply companion praise lines in the target language ("GOOD JOB", "MUY BIEN") at no new content cost (see section 4).

---

## 10. Parent view

RECOMMENDATION: a local, read-only report (plus language and age band settings), behind an adult gate. The gate: a simple "hold two corners for 3 seconds" or a small arithmetic question. No password storage, no email, no cloud.

Content (`ParentReport`, pure data; the screen is separate):
- Per language: words found, words known (box 4..5), words due, per-category bars.
- "Words to practise": the 5 words with the most wrong answers (neutral wording, no red scores).
- "Newest words": last 10 found.
- Settings: target language (D1), age band (D2), reset language progress (with a confirm), show or hide PT hints, mute voice.
- Plain statement on the screen: "Words found are not a test score." (honest limit, section 14).
- Optional export: copy a plain text summary to the clipboard (NEEDS USER DECISION D5, the project has no permissions and no network; clipboard needs no permission, but it is a new feature).
- Nothing leaves the device. No notification, no email report, no streak.

Honest limit: the report shows what the child met and answered in this game. It does not measure real language ability. Do not present it as an assessment (HYPOTHESIS that parents may read it as one; mitigate with the message above).

---

## 11. Persistence

### 11.1 Where and how

VERIFIED: current save is `SharedPreferences "papai"` with int keys such as `map_flags_N`, `coins`, saved when `game.saveVersion` changes (`MainActivity.java:16-20, 102-110`). No language key.

RECOMMENDATION: keep that mechanism and add keys that hold one text blob each. The module only sees `LearnStore`; the game adapts it to prefs (about 10 lines in `MainActivity`, step 4).

Keys:
- `learn_meta` : settings and profile list.
- `learn_<profile>_<lang>` : one blob per profile per target language, so EN and ES progress never collide, and switching language never loses data.

### 11.2 Text format (versioned, tolerant)

`learn_meta`:
```
v=1
profile=p1
p1.target=EN
p1.band=KID
p1.ui=PT_HINT
```
`learn_p1_EN`:
```
v=1
w=dog,3,5,1,20800,20803,1
w=cat,1,1,0,20801,20801,1
```
Fields: `id, box, seen, right, wrong, lastDay, dueDay, flags`... (wrong counts only for the parent view; right and wrong are capped at 255 to keep the file small).

Rules:
- Unknown version: ignore the blob, do not delete it (the app may be a downgrade), start empty in memory.
- Unknown word id (word removed or renamed): keep the line, ignore it; never crash. The word ids never change after release (hence the id stability rule in 3.1).
- Corrupt line: skip that line only.
- Size: 55 words at about 30 bytes is under 2 KB; 300 words about 9 KB. SharedPreferences is fine at that size (HYPOTHESIS; not measured).
- Single profile "p1" now; the format already allows several (siblings sharing a device) but the UI for it is not designed here (NEEDS USER DECISION D3).
- Backup/restore: the app has no backup policy known to this task; not examined (not VERIFIED either way).
- Privacy: no name, no birth date, no device id. Child data is only word ids and counts.

### 11.3 Migration of today's saved data

Nothing in the existing save maps to word mastery (VERIFIED: only `secret_words_N`, one bit per node, which is a story key and not a learning record). So the first launch creates empty learning state. No legacy conversion is needed. An optional convenience: words already in `SecretKeys` completed phases (ESCOLA, CASA, BOLA, PAPAI, MAMÃE) may be marked as met (box 1). That is NEEDS USER DECISION D7, small value, skip by default.

---

## 12. Integration points in the existing game

| Where (VERIFIED location) | Change |
| --- | --- |
| `JP/Words.java` | Becomes a thin adapter over the lexicon (same `Word` fields so the 5 or more users keep compiling), then is deleted in a later step. Users: `LanguageBonus`, `LettersBonus`, `PopTargetRules`, `WordArt` callers. |
| `JP/MainActivity.java:41, 54, 102-110` | Create `Learning` with an asset `LexiconSource`, a prefs `LearnStore`, a system `Clock`. Call `learning.flush()` inside `save()` when `learning.version()` changed. Keep `LineCatalog` install as is. |
| `JP/Game.java` | Holds `Learning learning`. Add to the 1 s save check: `if (learning.version() != lastLearnVersion) save()`. |
| `JP/Stage.java:96-98`, `Bonus.java:105-107` (`say(lang, text)`) | Keep for compatibility. Add `Stage.word(id, Surface)` that calls `learning.expose(...)` and feeds `game.voice` plus a `WordChip`. Old `say` sites migrate one stage at a time (54 sites, in 03 and 04 audits). |
| Stage label code (`BoatStage.java:673-676`, `DiveStage.java:503-506`, `BridgeStage.java:544-547`, `SpaceStage.java:997-1000`, `CityRideStage`, `MoonStage.java:563-574`, `MonsterStage.java`) | Replace per-stage `labelEn/labelEs/labelT` with the shared `WordChip` (new, in the view layer). |
| `JP/LanguageBonus.java` | Round words come from `learning.pick(Slot.bonus(ENGLISH), 5)`; each tap calls `learning.record(id, CORRECT|WRONG)`. Bonus kind is still hidden or shown by target (D1b). |
| `JP/LettersBonus.java:27-52` | Keep letters; the 34 nouns plus 6 extras come from the lexicon (the 6 extras `x_*` become normal entries). |
| `JP/NumbersBonus.java`, `MathBonus.java` | Numbers words from the lexicon, language from `target` (today NumbersBonus picks EN or ES at random per round, `:118`, VERIFIED). MathBonus: speak the question in the target language at KID level 5+ (NEEDS USER DECISION D4, today it is PT). |
| `JP/PopTargetRules.java:53-57, 88-100` | `langFor(chapter)` becomes `learning.target()` or "both"; pool comes from `learning.pick`; the `pt != foreign` filter becomes the `cognate` flag. |
| `JP/Bonuses.java:21, 23`, `JP/BonusFlow.java:76` | `fresh(SCHOOL)` is unchanged. Optionally bias toward the kind whose words are due. |
| `JP/Drive.java:107-110, 1454-1459` (jeep safari cards) | Cards use `expose`; photo counts as album sticker. |
| `JP/ClearCard*` | Optional "new words" strip (D6). |
| `JP/MapView` | Album entry point (small icon, never blocking). |
| `JP/LineCatalog` and `lines_en/es` | Optional second catalog for praise lines in the target language (section 4). |
| New | `JP/learn/*` (module), `WordChip`/`WordChipView`, `AlbumView`, `ParentView`, assets `assets/learn/*.tsv`, `learn.cfg`. |

HYPOTHESIS on effort: steps 1 to 4 are small (a day or less each for an engineer who knows the code), steps 5 to 9 are many small stage edits. I did not time anything.

---

## 13. Migration in small steps (each step compiles and passes the existing 76 tests; no behaviour change until step 5)

1. Create the module skeleton and the lexicon loader; generate `lexicon_v1.tsv` from the current `Words.java`; add tests T-LEX-*. Verify sub-package build works (see 2.1). No game change.
2. `Words.java` reads the lexicon behind the same API (an adapter); existing tests pass unchanged. Add a test that the adapter yields the same 55 ids and strings as before (golden test).
3. Add `Profile`, `Leitner`, `Planner` with T-LEITNER, T-PLAN tests. Still not wired.
4. Persistence: `LearnStore` prefs adapter, `version()` hook in `MainActivity`; tests with an in-memory store. First player-visible effect: none (state is saved but unused).
5. Wire the two language bonuses (`LanguageBonus`, `PopBonus` via `PopTargetRules`) to `pick` and `record`. Mastery now moves. Feature flag in `learn.cfg` (`planner=on|off`) so the owner can compare with the old random pick.
6. Add `target` setting plus the parent view with a minimal screen (language, age band). Decide D1, D2 first.
7. Add `WordChip` and `Stage.word`; migrate stages one at a time, each in its own change, starting with the simplest passive one (BRIDGE or DIVE). Remove the old label code in that stage in the same change.
8. Album screen; add safari photo link; T-ARCH2 forbids word arrays in stages.
9. Phrases and dialogues (3 dialogues first); micro-checks in 2 action stages; optional ClearCard strip.

Each step: owner review before the next (consistent with the phase-gate preference in the project memory, not re-checked here).

---

## 14. Honest limits and claims

All of these are HYPOTHESIS, not shown by this project:
- That Leitner boxes with these intervals improve retention for children aged 4 to 8, or for adults. Spaced repetition is well known in general, but the specific intervals and the "calendar day" clock are my starting values.
- That passive exposure (the voice and label in stages) teaches words. It may create familiarity; it is not proof of recall.
- That fading support with mastery helps.
- That micro-checks inside the action are better than separate quizzes.
- That the age bands match real children. No child was observed; band limits are guesses.
- That TTS pronunciation is good enough to teach from. It depends on the voices installed on each device (VERIFIED that the app picks offline installed voices; quality on real phones not measured, HYPOTHESIS that it varies).
- That the word levels are correct. They are a hand assignment.

What this design can claim: the module is testable, the data model is explicit, progress is saved per language, and the game can record what the child met and answered. It does not claim that the child will become fluent. A game of words and short phrases is vocabulary exposure and recognition; speaking, grammar and real conversation are not covered.

How to find out (RECOMMENDATION): before claiming anything, run a small, local, consented trial: a short pre and post list of words not shown in play (control words) versus words shown in play, with a few real children, parents present. Analyze only on device or by hand; do not add telemetry. Number of children and design are NEEDS USER DECISION D9.

Other limits:
- Dependence on lexicon quality: wrong PT/EN/ES strings teach wrong things. EN and ES must be reviewed by speakers.
- ES has regional variation (the current voice is es-ES, VERIFIED `Voice.java:41-43`; PLATANO vs BANANA for banana depends on region). NEEDS USER DECISION D8 on which regional form.
- Exact user-visible effects depend on the stage rework, which is a different task.
- Not examined: accessibility (dyslexia, colour vision), device storage limits, and whether the build tooling supports the new sub-package.

---

## 15. 55-word bank extension plan

Starting point: 55 words (VERIFIED: ANIMAL 8, FOOD 7, COLOR 9, NUMBER 5, BODY 6, THING 8, FAMILY 5, PHRASE 7). Plus 6 `x_*` letter words, plus roughly 100 or more ad hoc words inside stages that are not in the bank (examples VERIFIED in 04_learning.md section b2: OCTOPUS, TURTLE, DOLPHIN, ROCKET, PLANET, POLICE, BRIDGE, TUNNEL, BAKERY, HOSPITAL and many more; I did not count the total, HYPOTHESIS about 100).

Principle: first move what already exists into the bank (zero new art or audio decisions), then add by theme with only words that a stage or bonus can show. Never add a word without a picture id (`needs_art` flag marks pending).

| Wave | Content | Source | Approx. new | Notes |
| --- | --- | --- | --- | --- |
| W0 | The 6 letter extras and every word already spoken in stages (sea, space, city, safari, places, vehicles) moved into the lexicon with level and theme | existing Java arrays | about 100 (HYPOTHESIS, to be counted in step 1) | no new art; also fixes the "words only in code" problem |
| W1 | Numbers 6 to 10 (and 0), colours already complete at 9 | NumbersBonus arrays | 6 | arrays already exist (ZERO to TEN, VERIFIED) |
| W2 | Commands and verbs: go, stop, wait, jump, run, look, turn, left, right, up, down, open, close, eat, drink, sleep | new | 16 | level 3; pictograms or arrows; core of "language inside the action" |
| W3 | School: pencil, book, teacher, friend, desk, bag, paper, to read, to draw (check for overlap with `book`) | new | 8 | for the school bonus |
| W4 | Home and routine: bed, door, table, chair, bath, toothbrush, clothes (shirt, shorts, socks, hat, shoes) | DressBonus (PT only today, VERIFIED 6 clothes), TEETH, BED, SHOWER | 12 | links bonuses that teach nothing today |
| W5 | Food and shop (17 foods exist in MealBonus with EN/ES text, VERIFIED): move them; add prices words not needed | MealBonus | up to 17 | for shop dialogue |
| W6 | Weather and time: rain, cloud, day, night, morning, afternoon | Wake, Sleep | 6 | |
| W7 | Feelings and politeness: happy, sad, yes, no, sorry, help, hello, goodbye | new | 8 | for dialogues |
| W8 | Places and transport extras | Taxi, CityRide | included in W0 | |

Target size: about 200 to 250 words at level 1..5 (HYPOTHESIS that this is enough content for 5 chapters with variety; the owner decides, D10). Quality over count: each word needs a picture, a reviewed PT/EN/ES triple, and a level.

Each wave: (1) editorial list reviewed, (2) art checklist (`needs_art`), (3) TSV rows added, (4) lexicon tests pass (T-LEX-*), (5) one stage or bonus uses them. Rule: no brand, no licensed character, no product names as words; no words about violence, alcohol, or any adult topic (`family_safe` test).

---

## 16. Test list (all JVM, no emulator, same style as the 76 existing tests)

Lexicon
- T-LEX-1: every row has id, cat, level 1..5, non-empty pt, en, es.
- T-LEX-2: ids are unique and match `[a-z0-9_]+`.
- T-LEX-3: all display strings use only font characters and are upper case (reuse the existing font check, `FontOrder` area).
- T-LEX-4: golden test: the first 55 ids and strings equal the old `Words.java` content (guards the migration).
- T-LEX-5: every `pic` exists in `WordArt` or has `needs_art`.
- T-LEX-6: `cognate` flag matches `pt == target`.
- T-LEX-7: no forbidden words (family_safe list) and no brand list match.
- T-LEX-8: malformed row is skipped and reported, never throws.

Leitner and planner
- T-LEITNER-1: FIRST_MEET sets box 1 and album bit, no quiz needed.
- T-LEITNER-2: CORRECT x5 reaches box 5 and stops; interval table per box.
- T-LEITNER-3: WRONG from box 3 goes to 2; from 1 stays 1; dueDay = today.
- T-LEITNER-4: SEEN never changes the box; SKIPPED changes nothing.
- T-LEITNER-5: a fake Clock going back does not crash and does not move dueDay earlier than lastDay.
- T-PLAN-1: same seed, same state gives the same pick.
- T-PLAN-2: due words come first; at most 40% due; at most `maxNew` new.
- T-PLAN-3: no word twice in a row; spacing within the last N.
- T-PLAN-4: level window respects chapter cap and age band.
- T-PLAN-5: theme relaxed before level when few words.
- T-PLAN-6: `Slot.fixed` returns exactly that word and records SEEN only.
- T-PLAN-7: unknown id is counted in `unknownIds`, no exception.

Progression and bands
- T-PROG-1: level L+1 unlocks at the configured ratio; never hard-blocks.
- T-BAND-1: KID gets 2 choices and levels 1..3 only; TEEN and ADULT differ as in 5.3.

Language and persistence
- T-LANG-1: EN and ES states are independent; switching target loses nothing.
- T-LANG-2: with target ES, the 7 cognates are not drilled.
- T-STORE-1: round trip write then read gives equal state.
- T-STORE-2: unknown version is ignored and not deleted.
- T-STORE-3: unknown word id and corrupt line are skipped, rest loaded.
- T-STORE-4: counters capped at 255.
- T-STORE-5: `version()` increments only on a real change (so the 1 s save check does not write every second).

Album, report, exposure
- T-ALBUM-1: sticker states by box; a word never goes back to hidden.
- T-ALBUM-2: per-category completion counts.
- T-REPORT-1: practice list is the top wrong counts, ties by id order; no data when nothing recorded.
- T-EXPO-1: surface by box (CARD, text+voice, voice only).
- T-EXPO-2: global minimum gap between chips is enforced.
- T-EXPO-3: speech form is used for voice when set (fixes the Ã/Ê/Ç case).

Phrases and dialogues
- T-PHR-1: slot filled with the right category and level.
- T-DLG-1: every choice id exists; no dead end; max 4 turns.

Architecture
- T-ARCH: no class in `learn` imports `android.*`, `java.awt.*`, or a game class (scan sources, as a plain test).
- T-ARCH2 (step 8): stage sources contain no word arrays for teaching.
- T-DET: no use of `System.currentTimeMillis`, `new Random()` without a seed, or file IO inside `learn` (source scan).

Existing tests to keep green throughout: `LanguageBonusTest`, `LinesFilesTest` (it already compares en/es keys with pt, VERIFIED), `LineCatalogTest`.

---

## 17. Decisions needed from the owner

| Id | Decision | My recommendation |
| --- | --- | --- |
| D1 | Teach one target language at a time or both as today | one at a time, switchable; keep "both" as an option |
| D1b | Hide the bonus of the non-target language | yes when one language |
| D2 | How age band is set | parent picks, default KID, no birth date |
| D3 | Several child profiles on one device | defer; format already allows it |
| D4 | MathBonus question language (PT today) | target language only from older bands |
| D5 | Parent summary export to clipboard | skip first |
| D6 | Keep language bonuses blocking; touch ClearCard strip | make them skippable without penalty; strip optional |
| D7 | Mark finished secret words as met | no |
| D8 | Who reviews EN/ES text; which ES region; recorded audio or TTS only | a speaker reviews before release; keep TTS for now |
| D9 | Real-child trial to measure learning | yes, small and local, before any claim |
| D10 | Target lexicon size | about 200 to 250, in waves |

---

## 18. Risks

- Scope: the module is useless until stages call it; steps 7 and 8 touch many files. Mitigation: one stage per change, flag to fall back.
- Build: sub-package may not fit the current build and test scripts (not checked).
- Content: EN/ES errors; the existing lines translations were not reviewed here (HYPOTHESIS they are fine).
- Overbuilding: a Leitner system for 55 words may be more machinery than the child will ever notice at the first release. Mitigation: ship steps 1 to 5 and measure before doing the album and dialogues.
- Child safety: no personal data, no network (design keeps this); the parent gate is a convenience, not security.
