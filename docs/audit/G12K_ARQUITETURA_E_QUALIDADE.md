# G12K Architecture and Quality

Source: raw/02, raw/07, raw/15.

## Current state

- PROVEN PROBLEM: `Game` is a god object (1842 lines, about 120 fields, 112 methods, 33 dependents).
- VERIFIED: all stages and bonuses together use only 10 Game members: who, coins, companion, trio, chapterNo, viewW, speech, voice, sounds, addFruit.
- PROVEN PROBLEM: `StageViews`/`BonusViews` `instanceof` chains (caused the blank traffic light); silent fallback to TeethBonus.
- VERIFIED strengths: abstract Stage, pure rule classes, 111 android-free classes, many JVM tests.
- G11k (VERIFIED) is better structured: 11 packages, a test.sh that blocks android imports in pure packages, a ProgressStore plus codec.

## Decomposition plan (11 steps S1..S11, each green with existing tests)

1. `StageHost`/`BonusHost` interface (10 members). 2. `StageKind`/`BonusKind` enums with factory and label. 3. `EnumMap` view registry checked at startup, no silent null. 4. Progress store plus codec (closes the MainActivity save gap). 5. Input module. 6. Text/font. 7. Flow (chapters, map). 8. Edu (`learn`). 9. RunWorld and JourneyFlow. 10 and 11: shrink Game to a coordinator. Per-frame Thing kinds stay `int` (hot loops).

## OO guidance

Use OO where behaviour varies by type (stages, bonuses, controls profiles, animation states). Keep simple math and per-frame loops procedural. Composition over inheritance.

## Quality items

| Item | Status | Action |
|---|---|---|
| Debug signed release (both games) | PROVEN PROBLEM | real signing key |
| No proguard-rules.pro | low risk now (keep.xml covers getIdentifier loads) | add file |
| `scripts/.t_flight.sh` stale | PROVEN PROBLEM | delete |
| No test timeout | PROVEN PROBLEM | `timeout 60` per test |
| nanoTime seed BonusFlow.java:31 (TrailPlannerTest.realLevels(-1), MapFlowTest:294) | flaky risk | inject seed |
| test_hd_art, test_hd_upscale, test_render_modes not gated | gap | gate in test.sh |
| Missing tests: MainActivity prefs, GameView touch mapping, HUD layout across viewW 240-420, Renderer, DriveRenderer | gap | see raw/02 section (f) |
| Standing rule | every bug fix adds a regression test (tools/test_project_rules.py for source rules) | keep |

## Dependencies to avoid

Shared modules must not import `Game`, a stage, `android.*` (except an adapter layer), or content such as character names.

## Decisions

Where `gamekit` lives, signing, `.t_flight.sh`, save format, sound id enum vs int, config as code vs files, third game timing.
