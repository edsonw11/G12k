# G12K Reusable Modular Architecture (reference for future games)

Based on the owner's section 18 and raw/07, raw/15. Principle: extract only with a clear boundary and concrete benefit. No premature framework.

## 1. Layers

| Layer | Content | Android allowed |
|---|---|---|
| core | pure rules: timers, pose math, seeded random, ids | no |
| modules | reusable: input, progress, text and font, flow, edu (`learn`), audio contracts, animation | adapter only |
| game (G12k) | stages, bonuses, characters, story | yes |
| assets | images, sounds, lines | n/a |
| config | data the game gives to modules (lexicon, control profiles, chapters) | n/a |

Proposed Java packages inside the current Gradle layout: `core`, `modules.input`, `modules.progress`, `modules.text`, `modules.flow`, `modules.learn`, `game`, `android`. First as packages in G12k, then a shared `gamekit` folder used by G12k and G11k (monorepo style), then a versioned library only if a third game appears.

## 2. Reusable vs specific (VERIFIED in raw/07)

- Reusable now (52 classes independent of the core): pure rules such as seed and trail planners, line catalog, voice picker, layout helpers.
- Needs redesign first: Game (host interface), StageViews/BonusViews (registry), progress saving (store plus codec).
- Game-specific: stages, characters, story, chapters, art.
- G11k duplicates HdCanvas and PixelFont (PROVEN PROBLEM): first candidates to share. FontOrder is identical.

## 3. Communication

Interfaces and small events. Examples: `StageHost`, `Clock`, `LearnStore`, `LexiconSource`, `ControlProfile`. The game injects data; modules never import the game.

## 4. Forbidden dependencies

Modules must not know `Game`, a character name, a stage, or `android.*` (except adapters). The joystick does not know the main character; audio does not know the story; inventory does not know a stage; save does not know a screen.

## 5. Extraction order

1. Host boundary (StageHost). 2. Kind registries. 3. Progress (store plus codec). 4. Input (`JoystickModel`, `TouchRouter`, `ActionButton`). 5. Text. 6. Font (shared with G11k). 7. Flow. 8. Edu (`learn`). 9. RunWorld and JourneyFlow.

## 6. Module contract template

Each module: responsibility, interface, unit tests, usage example, dependencies, known limits, configuration notes. A module is not reusable just because it is in a folder: a JVM test must use it without any G12k class.

## 7. Independent testing

Plain JVM tests under the same `scripts/test.sh`, with a check that blocks `android.*` and `Game` imports in pure packages (copy the G11k approach).

## 8. New game onboarding (example)

1. Copy or reference `gamekit`. 2. Implement `StageHost`. 3. Provide a `LexiconSource` TSV and `ControlProfile`. 4. Register stage kinds in an enum. 5. Reuse `learn`, input, progress. 6. Add game-specific stages only.

## 9. Standing rule

Before writing new code, search for an equivalent shared component. If it exists, reuse or extend it; if none and real reuse is likely, create it modularly.
