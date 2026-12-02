# G12K New Game Experience (proposal)

Everything here is RECOMMENDATION unless marked. Detail: raw/09 to raw/14.

## 1. Week structure (raw/12)

- The 5 existing chapters map one to one to Monday to Friday. Saved keys need no migration.
- A **week board** opens the map of each day. Each day has its own stage table; no two adjacent action stages share the same mechanic.
- **Friday = the finale (DECIDED by the owner, 2026-12-01):** a special stage, not a normal day. After the boy defeats the villain, he does NOT stop at the school gate: he enters the school with his little friends and the teachers, and they celebrate the victory together (interactive scene, e.g. confetti, cheering, a group photo). Then the game ends with **end credits** scrolling up like in films and classic games (English text, "cast" style: title, "Starring", characters, "Thank you for playing"), followed by the question **"Play again?"** (yes restarts the week, no returns to the title). Toy theme (choose a toy, pack the bag) stays only as a light optional opening, smallest scope.
- Finale parts: (1) boss fight, (2) walk into the school with friends and teachers, (3) celebration scene, (4) scrolling credits (data driven list, skippable by tap, no real brand or person names), (5) play again prompt. The credits scroller and the prompt are generic modules (reusable in G11k).
- FLIGHT and HELICOPTER belong to no chapter today. Use FLIGHT on Monday. RUA 2 is always a vehicle today: vary it (prank walk).
- About 10 to 12 min per day, about one hour per week (HYPOTHESIS), two parent stop points per day.
- Checkpoints persisted: `cp_<chapter>_<node>` plus `save_version`; a stage restarts from its start.

## 2. Map

Keep the Mario World / Donkey Kong style overworld already built (hold to walk, flags, idle animations, secret door). Add: week board, persisted checkpoints, a visible "today's wish" instead of daily missions.

## 3. Controls (raw/13)

- Left floating semi-transparent joystick (left 42% of the screen, ring 22 mm, knob 11 mm, alpha 0.25 to 0.45).
- Contextual right buttons: 14, 11, 10 mm visual (touch 17, 14, 13 mm), at least 4 mm apart.
- A `TouchRouter` fixes the owner of each finger at finger-down (JOY, BUTTON, LEGACY): this solves problems 1, 2, 3 of the audit.
- Left-handed mirror. Ten step migration; each stage opts in and keeps the old control until migrated.
- Contracts (pure Java): `JoystickModel`, `ActionButton`, `TouchRouter`, `ControlProfile`, `JumpBuffer`.

## 4. Animation (raw/13, raw/06)

Layered vector rig (option B) in 8 phases (0 to 7): arms, torso, head, 12 expressions, anticipation, follow-through springs, state machine. Phase 0 is a quick overlay-arm bridge on the main run. 16-bit uses integer snapping and a pose cache. Tests enforce: boys never shirtless, no brands.

## 5. One main mechanic per stage

| Stage | Main mechanic |
|---|---|
| Taxi | 3 lane racing with obstacles and boost (or retire) |
| Traffic light | scan, then lead the pair across the zebra |
| Dive | reef, sunken ship, 3 phase shark fight with harpoon (no blood), treasure |
| Bridge | moving and tilting planks, variable jump, checkpoints |
| Jeep | steer plus tap animals to photograph |
| Moto | one bike, boy pilots, companion on back with own animation |
| Helicopter | shooting counts, forgiving hearts |
| Bottle | carry toys in order |
| Monsters | match the called colour |
| Boss | repeat a fruit recipe |
| Space | deliver crates to named planets |
| Moon | charge jump height |
| Farm | match food to the animal |
| City | read the sign, pick a lane |
| Fine | road-sign quiz |
| RUN | stomp chain |

## 6. Learning system (raw/14)

- Pure Java package `learn` with `Learning` facade; game gives `Clock`, `LearnStore`, `LexiconSource`.
- Lexicon TSV (id, category, level, themes, PT/EN/ES, speech form, cognate flag), 55 words now, target 200 to 250 in waves.
- Leitner boxes 1 to 5, seeded planner (due words, new words, fillers), per profile and per language progress in SharedPreferences.
- Stages call `expose(wordId)` and `record(...)`; one shared word label, no extra bubbles; help fades as the word is mastered.
- Sticker album that never loses a word. Parent view read-only behind an adult gate, no network, no telemetry.
- Target language, bubble language and native language are separate settings.
- Short slot phrases and 3 turn dialogues, started small. All learning effect claims are HYPOTHESIS.

## 7. Speech

Three tiers: reaction (sound or expression), guidance (icon), learning word (label). Keep EN/ES voice. Remove about 85 flavor lines (see audit section 3).

## 8. Rewards and retention without dark patterns

Stickers, album, outfits, word cards, week poster. No streaks, no notifications by default, no ads, no loss timers. Optional reminders behind a parent gate.

## 9. Age bands

One game, three parameter layers (Explorer, Adventurer, Challenger): speed, assists, text, learning depth. Not different maps or saves. Names are NEEDS USER DECISION.

## 10. Which of your ideas to implement, adapt, replace, discard

| Idea | Verdict |
|---|---|
| Joystick plus contextual buttons | implement (migration in steps) |
| Five weekdays with toy Friday | implement, scope of Friday to decide |
| Taxi real racing | adapt (or retire) |
| Traffic light active | adapt |
| Dive shark boss with harpoon | implement (L) |
| Bridge redesign | implement |
| Better jeep feel | adapt |
| One moto, boy pilots | implement (M); reverses the earlier two-bike work |
| Fewer bubbles | implement |
| Animation with arms and expressions | implement in phases |
| Duplicate plane in Drive | discard |
| Boat plus Dive back to back | merge (decision) |

## 11. Decisions needed from you

See section 5 of `G12K_PLANO_DE_EXECUCAO.md`.
