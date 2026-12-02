# G12K Execution Plan

Small independent steps. Every step: acceptance criteria, regression test for each bug, `bash scripts/test.sh` green, emulator render check only where visuals change. No commit or push without your explicit authorization.

Model guide (RECOMMENDATION): **haiku** = mechanical edits and lookups, **sonnet** = implementation and analysis, **opus** = architecture and cross-module design.

## P0: fix first (low risk, high benefit)

| ID | Step | Acceptance | Model | Size |
|---|---|---|---|---|
| P0-1 | One shared fix in `Game.touchUp`: only the owner finger clears its hold; route moves by pointer id | 3 regression tests (one per control bug) | sonnet | S-M |
| P0-2 | Spacing of answer buttons (Math, Numbers, Letters, Language, Pick) at least 4 mm | layout test across viewW 240-420 | haiku | S |
| P0-3 | Persist checkpoints (`cp_<chapter>_<node>`, `save_version`) | test: save, restart, restore; fills MainActivity save gap | sonnet | M |
| P0-4 | Rename `FUSCA`/"FUSQUINHA" to a generic name; add a project rule test against brand words | test_project_rules passes | haiku | S |
| P0-5 | Delete hidden `scripts/.t_flight.sh`; add `timeout 60` per test in `scripts/test.sh`; fix stale README count | suite runs green 3 times | haiku | S |
| P0-6 | Remove silent fallbacks: `Bonuses.create` default, `Chapter.java:100` ternary | tests for unknown kind | haiku | S |
| P0-7 | Load `lines_en/es` through a language setting (decision D-1) or remove dead files | test: catalog loads selected language | sonnet | S-M |
| P0-8 | Release signing with a real key and `proguard-rules.pro` | release builds; twins kept (test_apk_twins) | sonnet | M |

## P1: foundations

| ID | Step | Dependency | Model | Size |
|---|---|---|---|---|
| P1-1 | `StageHost`/`BonusHost` interface (stages use only 10 Game members) | none | opus design, sonnet code | M |
| P1-2 | `StageKind`/`BonusKind` enum registry replacing `instanceof` chains; startup check | P1-1 | sonnet | M |
| P1-3 | Controls: `JoystickModel`, `TouchRouter`, `ActionButton` pure classes with tests (no stage uses them yet) | P0-1 | sonnet | M |
| P1-4 | Migrate RUN to joystick plus jump button (removes tap-anywhere jump; toddler option stays, D-3) | P1-3 | sonnet | M |
| P1-5 | `learn` package steps 1 to 4 (no behaviour change): facade, lexicon TSV, store, Leitner | P0-7 | sonnet | M |
| P1-6 | One moto, boy pilots (Drive, DriveRenderer, road_art.py, hd_art.py, DriveTest 34/93/418-436, CityRideArt) | none | sonnet | M |
| P1-7 | Extract `ChoiceRound`, `ScrubSpots`, `DragToSpot`; merge MATH with NUMBERS | P0-2 | sonnet | M |

## P2: new gameplay (each stage separately)

Order by benefit per cost: Bridge (M-L), Traffic light (M), Helicopter fixes (M), Jeep photo tap (M), Dive shark boss (L), Taxi racing (M-L, or retire), Bottle, Monsters, Farm, Fine, Boss, City, Moon, Space. Each needs: own main mechanic, gentle fail, EN/ES words through `learn`, tests. Model: sonnet; Boss and Dive design reviewed by opus first.

## P2-F: Friday finale (owner decision 2026-12-01)

| ID | Step | Acceptance | Model | Size |
|---|---|---|---|---|
| F-1 | Boss defeated leads into the school entrance (no stop at the gate) | test: node after BOSS is SCHOOL_ENTER | sonnet | S |
| F-2 | Celebration scene inside the school: friends and teachers, interactive (tap for confetti, cheers, group photo) | strict-mode test, render check 16 and 32 bits | sonnet | M |
| F-3 | `CreditsRoll` pure module: data driven lines (English), scroll speed, tap to skip | JVM tests: timing, skip, end event | haiku scaffold, sonnet | S-M |
| F-4 | "Play again?" prompt: yes restarts the week (keeps album and words), no goes to the title | tests: both branches, saved progress not lost | sonnet | S |

Estimated 0.6 to 0.9 million tokens, 1 to 2 days (HYPOTHESIS). Depends on the boss redesign only for polish; F-1 to F-4 can use the current boss.

## P3: later

Animation rig phases 0 to 7, week board, album, parent view, age bands, `gamekit` shared with G11k, more words (up to 250), bubble cleanup.

## Risks

- Moto change reverses the earlier two bike work.
- Rig draw cost on low phones (HYPOTHESIS).
- Dive and Moon are large; split into phases.
- Joystick must not break the other stages: opt in per stage.

## Section 5: Decisions you must make (consolidated)

1. **Name:** project "G12K" vs game title "Papai Vai Me Levar à Escola"; keep both?
2. **Language (D-1):** show one language at a time or both? Enable `lines_en/es` and a selector?
3. **Tap-anywhere jump (D-3):** keep as toddler option? Boy keeps auto-forward in RUN?
4. **Moto:** one bike, boy pilots (reverses two bike work). Yes or no?
5. **Taxi:** replace with racing, or retire?
6. **Boat and Dive:** merge them in chapter 3?
7. **Friday toy day:** how big?
8. **Week board** vs one long map.
9. **Age band names and how the band is set (D-2).**
10. **Handedness default, arm segments in 16-bit, button labels (PULAR/SALTAR).**
11. **SAGRADA_FAMILIA:** keep or replace (religious building).
12. **Monster and zombie art tone.**
13. **Signing key, `.t_flight.sh` deletion, test timeouts (60 s).**
14. **Where `gamekit` lives; third game timing.**
15. **Shorten idle RUA 2 (up to 520 s) and trim fine/flight stages.**
