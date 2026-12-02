# 12 Design: Mon-Fri week, rewards and retention, fewer bubbles, age bands (G12K)

Date: 2026-12-01. Read-only design. No code, no git, no build, no emulator. This is the only file written.

Tags: **VERIFIED** = read in a source file or in raw audit files 01, 03, 04 (file named). **HYPOTHESIS** = my estimate, not measured. **RECOMMENDATION** = what I would do. **NEEDS USER DECISION** = the owner decides.

Sources read: `/home/edson-silva/Downloads/itensAresolver.md` (owner wishes), `docs/audit/raw/01_inventory.md`, `03_speech.md`, `04_learning.md`, `docs/research/PLATFORMER_IDEAS.md` (headings and header), `Chapter.java`, `MapState.java`, `MapLayout.java`, `CheckpointRules.java`, `ClearCard.java`, `RunGoals.java`, `MainActivity.java` (save/load), `Powers.java`, `Bonuses.java`. `analiseDeMercado.md` was not re-read: its goals are quoted from 04_learning.md section (f) (age 4-5, no lives, no game over, learns to play almost alone).

Content rules applied everywhere below: no brands or copyrighted characters, boys never shirtless, no religious statues, cartoon only, no blood. See section E for two spots that need the owner.

---

## 0. What the code already gives us (the base the design stands on)

| Fact | Tag | Evidence |
|---|---|---|
| The game already has exactly 5 "phases" (`Chapter.COUNT = 5`) with a theme each: O BAIRRO, A FAZENDA, A PRAIA, CIDADE GRANDE, O ESPAÇO. Each is a map of 9 (phase 1) or 10 nodes. So "5 weekdays" can reuse the 5 chapters 1:1 (Mon=1 ... Fri=5). | VERIFIED | `Chapter.java` lines 13, 66-84 |
| Node order is fixed in every phase: WAKE, (MORNING from phase 2), RUN, ADVENTURE, RUN2, ADVENTURE, SCHOOL (traffic crossing), CLASS, LUNCH, NIGHT. The javadoc says on purpose "always the same story, in the same order (a small child needs to know what comes next)". Only the bonus screens are random. | VERIFIED | `Chapter.java` lines 8-10, 44-57 |
| The chapter after the first one has a "MANHÃ" node; phase 5 is the only one with the boss at the school gate. Difficulty is `1 + (n-1)*0.25` (1.0 to 2.0). | VERIFIED | `Chapter.java` lines 38-39, 47 |
| Map: nodes open one by one, finished nodes can be replayed (coins only), chapter complete when every node has a flag. Flags are a bit mask per chapter. Secret pads appear when the run word of a node is completed. | VERIFIED | `MapState.java` javadoc, `complete`, `syncSecrets` |
| Map layout is two winding rows, any `n` fits (`topRow = (n+1)/2`). 11 or 12 nodes would still fit. | VERIFIED | `MapLayout.java` lines 22-45 |
| Saved today: sound on/off, 16/32 bit, best chapter, current chapter, coins, per-chapter map flags, secret doors, secret word bits. Saved in `onPause` and when `game.saveVersion` changes. | VERIFIED | `MainActivity.java` lines 33, 91-93, 100-111 |
| The checkpoint flags (1/3 and 2/3 of a long run, with the letters collected) live in a `HashMap` inside `RunGoals` (`saved`). It is cleared when the node ends. It is never written to SharedPreferences. They are lost when the app process ends. | VERIFIED | `RunGoals.java` lines 33, 69, 87, 210; `CheckpointRules.java`; `MainActivity.save()` has no checkpoint key |
| Clear card: flag drops, up to 4 stars, coins count, word letters, ends alone in at most 6 s, tap skips. An idle child still gets 1 star. | VERIFIED | `ClearCard.java`, `LevelResult.java` lines 6-10 |
| Stage ids in use: BOTTLE, TAXI, FARM_RIDE, CITY_RIDE, BRIDGE, MONSTERS, BOAT, DIVE, SPACE, MOON, TRAFFIC, BOSS. FLIGHT and HELICOPTER exist (same class `FlightStage`) but are in no chapter. FINE is a cutscene. `SkateRide` (Pedro's skate ride) and `Pranks` exist as separate systems. | VERIFIED | `Chapter.java`, `Stages.java` via 01_inventory (e), (c) |
| Bonus pools: ROUTINE {TEETH, BED, SHOWER, HAIR, DRESS, MEAL, PETS}; SCHOOL {LETTERS, ENGLISH, SPANISH, MATH, NUMBERS, MEMORY, CAR, POP}; fixed WAKE, SLEEP, LUNCH, DINNER. | VERIFIED | `Bonuses.java` lines 19-21 |
| Two powers exist: magnet (25 s) and shield (3 hits), won in bonus puzzles. | VERIFIED | `Powers.java` |
| `RUN2` is always a vehicle ("RUA 2: CARRO OU JIPE") today. | VERIFIED | `Chapter.java` line 99 |
| The owner is unhappy with TAXI, TRAFFIC (crossing), BRIDGE, DIVE (needs action), jeep/truck feel, motorbike (two equal riders). These redesigns are not done yet. | VERIFIED (owner text) | `itensAresolver.md` section 6 |
| A `LivesRules` class exists but was not audited here. The design below assumes "no game over" (the repo goal) and does not depend on lives. | HYPOTHESIS (class not read) | 01_inventory (c); 04 (f) quotes "no lives, game over" |

Design principle (RECOMMENDATION): keep the predictable node skeleton, because a 4-5 year old needs to know what comes next. Make each day different through (1) the two adventure stages, (2) what "RUN2" is, (3) how the hero wakes and sleeps (animation, clothes), (4) vocabulary theme, (5) weather and time of day, (6) one new small story beat. Do not make five different map shapes.

---

## A. The week

### A.1 Structure: a week board plus the existing day map (RECOMMENDATION)

Option 1 (recommended): a small **week board** screen with 5 doors or day cards (Mon, Tue, Wed, Thu, Fri), each showing its theme icon, its sticker slots and a lock/open state. Tapping an open day opens the **existing chapter map** of that day (`MapState` + `MapLayout` unchanged). Day n = chapter n, so the saved keys (`map_flags_<n>`, `best_chapter`) keep working with no migration.
Option 2: one very long map with five regions. Needs a scrolling map, new `MapLayout`, and loses the "one screen, one day" clarity for a small child. Not recommended.

- Day order unlocks in sequence (existing `bestChapter` rule). Any finished day can be replayed at any time. **NEEDS USER DECISION:** should a parent setting "open all days" exist (today only the `-dev` build opens all, `MainActivity.java` line 48)? I recommend yes, in the parent area, so a sibling or a returning older player is never blocked.
- Weekday names are shown with a day-colored banner (RECOMMENDATION). Weekday names in EN/ES appear as learning words on the board (MONDAY / LUNES ...), spoken once when the card is first opened (see C).

### A.2 Mechanic categories (so "no two consecutive stages play alike" can be checked)

Categories used in the tables: **CARE** (touch routine), **RUN** (on-foot side run, collect, letters), **CLIMB** (vertical platform), **DRIVE3D** (pseudo-3D `Drive`), **LANE** (lane racer, redesigned taxi), **RIDE2D** (side-scroll vehicle), **FLAP** (tap flight, flappy style), **FLY** (tap flight/landing), **SWIM** (underwater action), **PLAT** (precision platform), **SHOOT** (bubble blaster / harpoon with foam tip), **TIMING** (traffic crossing), **PUZZLE** (memory, car puzzle, tracing), **TAPQ** (tap the picture / pop), **BOSS** (dodge and throw fruit), **SOCIAL** (talk, show, choose).
Rule (RECOMMENDATION): between two adjacent action stages the category must differ. Two CARE nodes in a row are allowed only as a calm start block (max 2) and must be different screens.

### A.3 Day plans

Duration columns are **HYPOTHESIS**: the only measured-from-code anchors are on-foot stage length "60 to 120 s" (`Stage.java:15`, cited in 03_speech (f)) and transition 2.9 s (`Transition.java:9-10`). A bonus screen is guessed at 30-60 s, the clear card at most 6 s. Phase length in 03 was estimated at 6-10 min.

Target (RECOMMENDATION): **10 to 12 minutes per day**, so a whole week is about 50 to 60 minutes. Reason (HYPOTHESIS, general child development knowledge, not from the repo): a 4-5 year old keeps one focus for roughly 10-15 minutes. Each day has **two parent stop points** (see A.5).

#### Monday: "O BAIRRO" (intro day, easiest, difficulty 1.0)
- Weather DAY (existing). Vocabulary theme: family, body, colors, routine words (Words categories FAMILY, BODY, COLOR exist, VERIFIED 04 (a1)).
- Story beat: the hero tells us the week plan: "Friday is toy day". A calendar on the wall shows 5 boxes; Monday's is ticked at night (RECOMMENDATION).
- Wake: the alarm clock rings (existing `WakeBonus`: "Morning bedroom view, alarm clock", VERIFIED 01). Night: pajamas A, normal bed sleep (existing `SleepBonus`).
- Phase 1 has no MORNING node today (VERIFIED), keep that for the gentlest start.

| # | Node | Stage or bonus (existing) | Category | Main mechanic | Approx. |
|---|---|---|---|---|---|
| 1 | ACORDAR | WakeBonus | CARE | tap the alarm, tap the curtains | 45 s |
| 2 | RUA | on-foot run | RUN | run, jump, collect word letters (ESCOLA) | 90 s |
| 3 | ADVENTURE 1 | BOTTLE (`BottleStage`) | CLIMB | climb up, companion fetches the milk bottle | 90 s |
| 4 | RUA 2 | redesigned taxi as LANE racer (new reskin of TaxiStage) or the current car Drive | LANE / DRIVE3D | change lanes, dodge cones, collect coins | 90 s |
| 5 | ADVENTURE 2 | FLIGHT (`FlightStage`, helicopter flag false) | FLY | tap flight over the neighborhood, land on the tower word | 90 s |
| 6 | ESCOLA | TRAFFIC (`TrafficLightStage`, redesigned) | TIMING | watch cars, cross at the safe moment | 60 s |
| 7 | AULA | one SCHOOL bonus (random, ch.1: letters vowels) | PUZZLE or TAPQ | trace or tap | 60 s |
| 8 | ALMOÇO | MealBonus(LUNCH) | CARE | feed and eat | 45 s |
| 9 | NOITE | SleepBonus | CARE | bed, lights out, calendar tick | 45 s |

Alternation check: CARE, RUN, CLIMB, LANE, FLY, TIMING, PUZZLE/TAPQ, CARE, CARE. Nodes 8 and 9 are two CARE in a row: allowed, it is the "winding down" block and they are different screens (VERIFIED they are different classes: MealBonus vs SleepBonus). Total about 10 min plus about 80 s of transitions and cards, so about 11 to 12 min (HYPOTHESIS).
Redesign dependency: nodes 4 and 6 are the owner's "not fun" stages. **NEEDS USER DECISION:** keep TAXI as a reskinned lane racer here, or retire TAXI and use the pseudo-3D car (`Drive`). If neither redesign is ready, the fallback is the current stage (VERIFIED it works technically per owner text: only "not fun").

#### Tuesday: "A FAZENDA" (difficulty 1.25)
- Weather SUNSET (existing). Vocabulary: farm animals and food (ANIMAL, FOOD categories exist: dog, cat, cow, horse, duck, pig; apple, milk, bread, VERIFIED 04 (a1)).
- Story beat: a small farm animal follows the hero and ends up in the school bag, then goes home (RECOMMENDATION). A sticker for each animal friend met.
- Wake: a friendly rooster or the pet jumps on the bed (WakeFriends class exists, HYPOTHESIS about its content). Different animation from Monday, same pajama A (as the owner asked: same pajama, different way of waking). Night: pajamas B, hero curls up reading a picture book (new animation).

| # | Node | Stage or bonus | Category | Main mechanic | Approx. |
|---|---|---|---|---|---|
| 1 | ACORDAR | WakeBonus, variant | CARE | animal wakes you, tap to open the window | 45 s |
| 2 | MANHÃ | MealBonus(BREAKFAST) | CARE | pick the food asked by the picture | 45 s |
| 3 | RUA | on-foot run (farm) | RUN | run, jump over hay, letters (CASA) | 90 s |
| 4 | ADVENTURE 1 | FARM_RIDE (`FarmRideStage`) | RIDE2D | cart or tractor, tap left and right side to dodge mud | 90 s |
| 5 | RUA 2 | prank walk (existing `Pranks`, harmless) | SOCIAL / tap | tap the target, hide, giggle (visual) | 60 s |
| 6 | ADVENTURE 2 | BRIDGE (`BridgeStage`, redesigned) | PLAT | moving and broken planks, jump distances, fall in water is soft (bounce back to last plank) | 90 s |
| 7 | ESCOLA | crossing variant: farm road with animals as traffic | TIMING | wait for the herd to pass | 45 s |
| 8 | AULA | SCHOOL bonus | PUZZLE or TAPQ | | 60 s |
| 9 | ALMOÇO | LUNCH | CARE | | 45 s |
| 10 | NOITE | SleepBonus variant | CARE | | 45 s |

Alternation: CARE, CARE, RUN, RIDE2D, SOCIAL, PLAT, TIMING, PUZZLE, CARE, CARE. Total about 10.5 to 12 min (HYPOTHESIS).
Change needed: "RUA 2" today is always a vehicle (VERIFIED), so a prank walk there is a code change in `Chapter`/`Game` (RECOMMENDATION). The prank walk is a stop-and-tap (walk stops at the target until the child taps, VERIFIED `Game.java:1253-1254`), so it adds interaction without a second ride in a row.

#### Wednesday: "A PRAIA" (difficulty 1.5)
- Weather DAY (existing). Vocabulary: sea animals, directions, actions (swim, up, down), numbers 1-5 (NUMBER exists). Sea animals are NOT in the bank (the bank ANIMAL list is 8 land animals, VERIFIED 04 (a1)); the dive stage uses its own lists (VERIFIED 04 (b2) pattern). Bank must grow (see C.5).
- Story beat: a bottle with a map or a shell lost by a friend; the hero gets the shell back from the reef (RECOMMENDATION). Sticker per sea friend.
- Wake: sun on the face, the hero stretches and rolls out of bed (new). Pajamas B? Use pajama A for the morning, beach shirt for the night; hero sleeps sitting with a sleepy yawn on the sofa (new). Boys never shirtless: wear a swim shirt or T-shirt at the beach (rule).

| # | Node | Stage or bonus | Category | Main mechanic | Approx. |
|---|---|---|---|---|---|
| 1 | ACORDAR | WakeBonus variant | CARE | | 45 s |
| 2 | MANHÃ | ROUTINE pick (TEETH, SHOWER, HAIR...) | CARE | | 45 s |
| 3 | RUA | on-foot run (beach path) | RUN | | 90 s |
| 4 | ADVENTURE 1 | BOAT (`BoatStage`) | FLAP | tap to bob over waves and rocks, collect treasure | 90 s |
| 5 | RUA 2 | jeep beach course (`Drive` JEEP, improved feel) | DRIVE3D | steer, jump dunes | 90 s |
| 6 | ADVENTURE 2 | DIVE (`DiveStage`, redesigned: foam-tip harpoon, big friendly shark "boss") | SWIM + SHOOT | swim in 4 directions, bonk fish that block the way, dodge the shark rush, final shark round | 100 s |
| 7 | ESCOLA | TRAFFIC variant (rain, umbrellas) | TIMING | | 45 s |
| 8 | AULA | SCHOOL bonus | | | 60 s |
| 9 | ALMOÇO | LUNCH | CARE | | 45 s |
| 10 | NOITE | SleepBonus variant | CARE | | 45 s |

Alternation: CARE, CARE, RUN, FLAP, DRIVE3D, SWIM, TIMING, PUZZLE, CARE, CARE. No two adjacent action stages alike.
The shark fight: fantasy only (RECOMMENDATION), the shark gets "bonked" by foam bubbles and swims away dizzy with stars; fish are never hurt with blood. Same as the owner's own rule "sem sangue" (itensAresolver section 6.3).

#### Thursday: "CIDADE GRANDE" (difficulty 1.75)
- Weather NIGHT (existing: city at night). Vocabulary: city, vehicles, traffic commands, clothes (clothes missing today, VERIFIED 04 (f)).
- Story beat: a power cut in the city, the hero and Pedro bring the lights back (RECOMMENDATION). The pair on the motorbike is the owner's wish: the boy pilots, the second character rides behind.
- Wake: the hero is already sitting up, calling the family (new). Night: the hero dresses in a third pajama (clothing change as in the owner text).

| # | Node | Stage or bonus | Category | Main mechanic | Approx. |
|---|---|---|---|---|---|
| 1 | ACORDAR | WakeBonus variant | CARE | | 45 s |
| 2 | MANHÃ | DressBonus | CARE | pick clothes by the weather word (EN/ES) | 45 s |
| 3 | RUA | on-foot run (city, street lights) | RUN | | 90 s |
| 4 | ADVENTURE 1 | CITY_RIDE, only the **motorbike** (`CityRideStage`, redesigned: pilot + passenger with own animations) | RIDE2D | lean, jump ramps, dodge | 100 s |
| 5 | RUA 2 | pranks or skate ride (existing `SkateRide`) | RIDE2D / tricks | | 60 s |
| 6 | ADVENTURE 2 | MONSTERS (`MonsterStage`, bubble blaster) | SHOOT | aim and tap, friendly monsters pop into confetti | 90 s |
| 7 | ESCOLA | TRAFFIC at night (lights, signs) | TIMING | | 45 s |
| 8 | AULA | SCHOOL bonus (ES words ch.4) | | | 60 s |
| 9 | ALMOÇO | LUNCH | CARE | | 45 s |
| 10 | NOITE | SleepBonus variant | CARE | | 45 s |

Alternation check: node 4 (motorbike) next to node 5 (skate) are both RIDE2D. RECOMMENDATION: use the prank walk at node 5 on Thursday and keep skate for a different day (or make skate the optional secret). Final suggestion: **node 5 = prank walk (SOCIAL)** on Thursday as well as Tuesday, but with a different prank kind each day (7 kinds exist, VERIFIED `PrankKind`). Alternation then: CARE, CARE, RUN, RIDE2D, SOCIAL, SHOOT, TIMING, PUZZLE, CARE, CARE.

#### Friday: "O DIA DO BRINQUEDO" (special day, difficulty 2.0, boss day)
- Today chapter 5 = SPACE + MOON + SNOW weather + boss at the school gate (VERIFIED). Recommendation: Friday keeps the boss (`BossStage`, DOUTOR PARAFUSO, cartoon, fruit throwing, "retreat" not hurt) and turns the space/moon part into the toy's imagination.
- Story beat: the hero chooses the toy to take to school, packs the bag, plays with it on the way (the toy becomes the vehicle in the dream/adventure), the boss tries to keep the school gate shut, and in class the hero shows the toy to classmates and says its name in three languages. At night: the week poster is complete.
- Wake: jumps up excited, opens the toy shelf (new). Night: a fourth pajama and the toy sleeps on the bed.

| # | Node | Stage or bonus | Category | Main mechanic | Approx. |
|---|---|---|---|---|---|
| 1 | ACORDAR | new excited wake | CARE | tap to open the toy shelf | 45 s |
| 2 | BRINQUEDO (new node kind TOY) | choose 1 of 4 toys | SOCIAL | tap a toy: hear its name in EN or ES, see it jump | 40 s |
| 3 | MOCHILA (replaces MANHÃ, new bonus; `ToyTidy` helper may be reusable, class exists, content not read: HYPOTHESIS) | pack the bag | PUZZLE | drag the toy and items into the bag by word cue | 45 s |
| 4 | RUA | on-foot run holding the toy | RUN | | 90 s |
| 5 | ADVENTURE 1 | SPACE (`SpaceStage`), the toy as the rocket or flyer | FLY | | 100 s |
| 6 | RUA 2 | skate ride (Pedro, `SkateRide`) | RIDE2D | tricks | 60 s |
| 7 | ADVENTURE 2 | MOON (`MoonStage`) | PLAT | run and jump, collect stars | 100 s |
| 8 | ESCOLA | BOSS at the gate (`BossStage`, replaces the crossing) | BOSS | dodge and throw fruit | 90 s |
| 9 | AULA: SHOW AND TELL (new) | show the toy to 3 classmates | SOCIAL / TAPQ | tap the classmate who asks for "the red car" in EN or ES | 60 s |
| 10 | ALMOÇO | LUNCH | CARE | | 45 s |
| 11 | NOITE | SleepBonus + week finale | CARE | week poster | 60 s |

Alternation: CARE, SOCIAL, PUZZLE, RUN, FLY, RIDE2D, PLAT, BOSS, SOCIAL, CARE, CARE. Eleven nodes, about 12-13 min (HYPOTHESIS). Map still fits (`MapLayout` takes any `n`, VERIFIED).
Toy choices (RECOMMENDATION, no brands, nothing copyrighted): rocket, robot, toy car, plush animal (dino or bear). Choice is cosmetic plus one tiny "friend power" (the existing magnet or shield power can be reused, VERIFIED `Powers`). **NEEDS USER DECISION:** cosmetic only, or a small power. I recommend cosmetic plus a tiny sticker perk to avoid any "pay-to-win" feel in a game without purchases.
Content rule check for Friday: classmates are cartoon children with clothes, no statues, boy is dressed in all scenes (shirt in the pool-like space scenes: astronaut suit already exists, VERIFIED `MoonStage`).

### A.4 Per-day overview

| Day | Map theme | Weather | Learning focus (EN/ES) | Story beat | Wake / sleep variation |
|---|---|---|---|---|---|
| Mon | Neighborhood | DAY | family, body, colors, greetings | week plan, calendar | alarm / bed |
| Tue | Farm | SUNSET | animals, food, "please/thank you" | animal friend in the bag | animal wake / book |
| Wed | Beach | DAY | sea animals, directions, numbers | find the lost shell | sun and stretch / sofa yawn |
| Thu | Big city | NIGHT | vehicles, traffic commands, clothes | lights come back | self wake / third pajama |
| Fri | Toy day | SNOW (space) then school | toys, school words, review of the week | share the toy | excited jump / toy in bed |

### A.5 Checkpoints and saving

What exists (VERIFIED, see section 0): two in-run flags per long run, kept only in memory; node flags and coins saved in SharedPreferences on pause or when `saveVersion` changes.

Problems (VERIFIED facts, consequence is HYPOTHESIS): closing the app in the middle of a long run or a parent taking the phone loses the in-run progress. The child restarts the node from the beginning, but the map position and flags are kept.

RECOMMENDATION, minimal and safe:
1. **Persist checkpoints.** Write one int per active run: key `cp_<chapter>_<node>` with value `reached` (2 bits suffices for -1..1) plus `lettersMask` (up to 6 letters, ESCOLA has 6, WordPicker VERIFIED). Pack as `(reached + 1) << 8 | lettersMask`. Write it when `CheckpointRules.update` returns a new flag (bump `saveVersion`, the save loop already reacts to that, VERIFIED `MainActivity` line 33) and delete the key when the node ends (same place `saved.remove` happens, `RunGoals.java:69`). Load into the `saved` map at startup.
2. **Stages are not resumed mid-stage.** A stage lasts 60-120 s (VERIFIED `Stage.java:15` cited in 03). Restart the stage from its start. Keep the map flag rule: leaving a node never costs coins or flags.
3. **Version key.** Add `save_version` to SharedPreferences, so new keys (stickers, words, toy, week count) can migrate without losing old ones.
4. **Atomic save points.** Save at: node end, every checkpoint, `onPause`, `onStop`. Today `save()` runs from `onPause` (VERIFIED). Add `onStop`/`onSaveInstanceState` coverage is a RECOMMENDATION (not verified whether needed).
5. **Test.** A JVM test in `tests/` for the packing and for "restart process keeps flag and letters" (the repo has `MapBot`, `StageKit` helpers, VERIFIED names). Every bug fixed gets a regression test (owner rule in memory).
6. **Profiles.** Today there is one save. **NEEDS USER DECISION:** one profile, or up to 3 profiles (siblings)? I recommend 1 profile for the first release and a parent reset button.

Two parent stop points per day (RECOMMENDATION): (a) **after ESCOLA** (arrival at school): the map shows a calm "school bell" card that says "good place to stop" with the hero waving; the day continues after the next tap. (b) **NOITE**: natural end of the day. A parent can also stop at any map screen with nothing lost.

---

## B. Rewards and retention without dark patterns

Principles (RECOMMENDATION, from the owner's own wording in section 14: "sem anúncios invasivos, punições artificiais, mecanismos que explorem crianças"): no ads, no purchases, no countdowns, no streak that is lost, no "you missed a day", no daily-login reward, no notifications, no leaderboard visible to a child, no random loot boxes, no "come back or the toy gets sad". Rewards are earned by playing and are never taken away. All data stays on the phone (HYPOTHESIS: this helps kids-app store policies; not verified. **NEEDS USER DECISION** whether the app is to be published in a Families program).

### B.1 What the child earns (RECOMMENDATION)

| Reward | Earned by | Shown where | Notes |
|---|---|---|---|
| Stickers | one per node flag (existing), plus one per full word, plus one for the 4th star | day page of the album | the clear card already shows stars, coins, letters (VERIFIED `ClearCard`), a sticker "pops" onto the album page there |
| Album (sticker book) | 5 day pages + a toy page + a words page | button on the week board | stickers are cartoon pictures of the friends, places and objects of the day; empty slots are outlines (an invitation, not a penalty) |
| Word cards ("my words") | a word is heard and then used correctly in action | words page | no score decay; a card never disappears |
| Outfits | sticker milestones (e.g. 5, 10, 20) | hero and companions pick screen | pajama sets and hats first (the owner wants new pajamas per day, VERIFIED itensAresolver section 7) |
| Vehicle colors and decorations | stickers or day complete | garage in the car puzzle bonus (exists, `CarPuzzleBonus`) | paint colors and stripes only |
| Friday toy skins | week complete | toy choice | e.g. gold rocket, spotted robot |
| Week poster | all 5 days done | NOITE of Friday, kept on the week board | a drawn poster with all stickers; can be shown to family |
| Free-play "weekend" | week complete | week board door | replay any stage; no pressure; new weather variants. **NEEDS USER DECISION:** build it or not |

Coins (already exist, VERIFIED, saved): keep as soft currency that buys nothing outside the game; recommendation: coins only fill the sticker meter, nothing can be bought with real money.

### B.2 "Today's wish" instead of daily missions (RECOMMENDATION)

The owner listed "missões diárias" (section 14). Real daily missions with expiry are a common dark pattern. Replace with **optional wishes that never expire**: a friendly card on the day map such as "Can you find the hidden star?" or "Say 3 sea words today?". They stay until done, no counters, no penalty. **NEEDS USER DECISION:** accept this change to the owner's request.

### B.3 Parent area and stop points

- A hidden **parent gate** (hold a corner for 3 seconds, RECOMMENDATION; a small child cannot do it by accident, but is not a security feature) opens: language of the interface (PT/EN/ES), age band (see D), sound, an optional "play-time reminder" (soft, ends at the next node boundary, never mid-stage), "open all days", reset, and a plain progress view (words learned, days done). No data leaves the phone.
- **Play-time reminder** (opt-in): at the chosen time the hero yawns and the map shows a "good night" card at the next node end. No sad faces, no guilt text.
- No pop-ups while playing, no interstitials, no rating prompts inside the child area (RECOMMENDATION).
- Sound and light: no flashing; effects limited per second (HYPOTHESIS: needs a check against accessibility guidance).

### B.4 What makes players come back (curiosity, evolution)

Hidden things (the secret pads and doors already exist, VERIFIED `SecretPad`, `SecretDoors`), new sticker slots on each day, a different wake/sleep animation each day, the Friday toy surprise, outfit unlocks, and the owner's "new areas" (weekend). Teens and adults get optional challenges (see D). Verified in code today: secrets, flags, stars, coins. Everything else in this section is RECOMMENDATION.

---

## C. Fewer speech bubbles, same learning

### C.1 Facts from 03_speech.md (all VERIFIED there)

- 274 line keys: 28 LEARNING, 107 STORY/GUIDANCE, 111 FLAVOR, 28 SYSTEM (03 (c)).
- Bubble estimate: about 35-55 bubbles per phase, about 4-7 per minute, 175-275 per full run (HYPOTHESIS, 03 (f)). Every bubble is also spoken by TTS (`CharacterTalk`, VERIFIED).
- The biggest source: companion reactions (36 keys, 3 s cooldown, four triggers) and on-foot talk in Moon, Flight, Traffic (03 (f)).
- The EN/ES learning words are NOT bubbles: they are voice cues from `Stage.say(lang, text)` and `Bonus.say(lang, text)`, 54 literal call sites, plus on-screen labels with timers (VERIFIED 03 a.5).
- `lines_en.properties` and `lines_es.properties` exist but are never loaded at runtime: the app is always Portuguese (VERIFIED 03 a.6; `MainActivity.java:41`).
- The 2.9 s passage `Transition` is the only real blocker (VERIFIED 03 a.7.3, (d)).
- Boss lines and taxi passenger lines are silent and hard-coded (VERIFIED 03 a.7).

### C.2 Three tiers (RECOMMENDATION)

| Tier | What | Delivery | Budget |
|---|---|---|---|
| T0 reaction | cheers, scares, jokes | expression, animation, sfx, pop-up text like "+2" or "SPLASH" (existing patterns: `fx.text`, VERIFIED 03 (e)) | no bubble, no voice |
| T1 guidance | "tap here", "careful", "wait" | pulsing hand, red triangle, icon, once per stage, then never again | no bubble; one icon per hint |
| T2 learning | EN/ES word, command, place name | a **word tag** (picture + word + small speaker pulse) near the thing, voiced once; no PT sentence | allowed, but at most one new word tag per 20-30 s while in action |

Cut targets (HYPOTHESIS, to be measured with a counter in the dev build): non-learning bubbles from about 4-7 per minute down to 1 or fewer per minute; the 111 FLAVOR keys removed or turned into T0; the 107 STORY/GUIDANCE keys turned into T1 icons, except the few that carry the story, which move to the passage cards (the card already has a caption slot, VERIFIED).
Keep 3-4 story captions per day on the **passage card** and the day-end card, not in the action. This keeps the "personality" of characters through animation (the owner wants better arms/expressions anyway, itensAresolver section 8).

### C.3 Learning without bubbles: the "see, hear, do" ladder (RECOMMENDATION)

For every word or command in an action stage, in this order across the week and across repeats:
1. **Meet:** word tag with picture and voice, once. (T2)
2. **Use with support:** the word is spoken and the matching object is highlighted; the child interacts with it (collect, bonk, steer toward) while the tag is smaller.
3. **Use without support:** the word is spoken only; the child must choose the right object or direction. Failing costs nothing and the correct object glows after a short wait.
4. **Review:** the word returns in a later day's bonus (silent spaced repetition: simple counters per word, new `word_seen`/`word_correct` bits, saved).
This is how traffic words ("STOP", "GO", "LEFT", "RIGHT"), sea words ("UP", "DOWN", "SHARK") and Friday classroom words ("RED CAR") become gameplay instead of captions. The only things in 04 that already do this are the helicopter shoot (`FlightStage.java:347-370`) and the traffic GO tap (VERIFIED 04 (f)). Everything else is incidental, so this ladder is new work.

### C.4 What must stay (VERIFIED in 03 (e))

The EN/ES word voice and labels in all stages, the language bonus screens and their titles, the pop prompts, math questions (voice-only), the letters title, the run word "ESCOLA", "TORRE" with EN/ES tower words, the statue pair in BOAT and the beach pair in FLIGHT, and the traffic safety commands (reduced to once per round with icons). Do not touch these when removing bubbles.

### C.5 Prerequisites and risks

- Move boss lines and taxi passenger lines out of Java strings into the catalog if any are kept (VERIFIED they are hard-coded).
- Decide the language model: today the whole UI is PT and the learning words are EN and ES at the same time (VERIFIED 04 summary: the child cannot choose the language). With fewer PT bubbles the PT support almost disappears, which suits "the child learns" but not the parent. **NEEDS USER DECISION:** UI language setting (PT/EN/ES) in the parent area. Recommended yes, it also serves adult learners.
- Vocabulary bank is 55 words and is too small for 5 themed days plus spaced review (VERIFIED 04 (a1)). RECOMMENDATION: grow the bank to about 150 words with per-word level and day-theme fields (HYPOTHESIS for the number: roughly 30 words per day). Add levels to `Words` entries.
- Measure first: add a counter of bubbles per minute in the dev build (HYPOTHESIS 03 (f) rests on code reading only).

---

## D. Age bands without separate games

Idea (RECOMMENDATION): **one game, one story, one set of days, three "bands" that change parameters, not content**. Chosen in the parent area, never visible to the child as a label like "baby". Names to avoid age stigma: **Explorer** (default, 4-5), **Adventurer** (about 6-9), **Challenger** (teens and adults). **NEEDS USER DECISION:** the names and the exact age ranges.

What the repo has today (VERIFIED): only a 4-5 band exists; difficulty by chapter number only (1.0 to 2.0); no age band, no adaptive level, no per-word mastery (04 (f)). There is no teen or adult material (grep says so in 04).

| Layer | Explorer (4-5) | Adventurer | Challenger |
|---|---|---|---|
| Speed, obstacle density | base x chapter difficulty (existing) | +20-30% | +50% plus rarer checkpoints |
| Hit boxes and assists | wide hit boxes, auto-catch ledges, soft falls (return to last plank), hint hand once | normal hit boxes, hints only on request | tight hit boxes, no hints |
| Fail cost | nothing lost, 1 star minimum (existing `LevelResult`) | stars drop with hits | optional "no-hit" star |
| Controls | one tap and screen halves (existing rule in PLATFORMER_IDEAS) ; joystick later is the owner's wish | adds joystick and action buttons (owner section 5) | same, plus precision options |
| Text on screen | picture-first, almost no text | picture + short word | word + short sentence |
| Learning | single words, EN or ES alternating, tap the picture | words and 2-3 word commands; EN and ES mixed | short sentences, listening-only rounds, spell-back, translation in both languages |
| Spaced repetition | silent, gentle | silent | visible "words to review" list |
| Extras | stickers, outfits | secret levels, gold stickers | time trial, "remix" modifiers (night, mirror, rain), optional personal best against yourself |
| Story tone | the same | the same | the same, with extra jokes in the day-end card |

Mechanism (RECOMMENDATION): a small immutable `Band` value with multipliers and flags, read where `Chapter.difficulty` is read today (VERIFIED field in `Chapter.java`), so stages ask the band instead of hard-coding. Learning content is selected by `Words` level and `Band` (needs the level field from C.5). No separate maps, no separate saves; the band is stored once.
Risks: balancing three sets of numbers triples the test matrix (HYPOTHESIS); mitigate by testing only the band parameters, not the stage logic. Teens may find the cartoon art childish; the owner said cartoon only, so the appeal for older players comes from challenge modes and language depth, not from changing art (HYPOTHESIS, **NEEDS USER DECISION** whether to accept this).
Auto-adaptation inside a band (a simple "3 fails in a row, make it slightly easier, silently") is RECOMMENDED for Explorer only, and it must never show a message.

---

## E. Content-rule check (VERIFIED only where read)

- **Brands:** the owner text names "Cybertruck" (itensAresolver 6.5). That is a brand. RECOMMENDATION: call it "the tough pickup" (generic). The existing vehicle class names are `Drive TRUCK/PLANE` and `jungle` jeep, not brand names as far as read (HYPOTHESIS: not all art checked).
- **Religious statues:** the existing landmark list has `SAGRADA_FAMILIA` in the beach chapter (VERIFIED `Chapter.java` line 76). It is a church building, not a statue, but it is religious architecture. **NEEDS USER DECISION:** keep or replace with a neutral landmark. No statue of a religious figure was found in the chapter landmark lists (Statue of Liberty is not religious, VERIFIED names only; the art itself was not inspected).
- **Boys never shirtless:** the beach day (Wed) and the dive must keep a shirt or swim shirt on the boy (RECOMMENDATION).
- **Real landmarks** (Eiffel Tower, Big Ben, etc.) are real places, not characters, and not copyrighted characters; no change proposed.

---

## F. Decisions the owner must make

1. Week board with the existing day maps (recommended) or one long map.
2. TAXI: keep as a redesigned lane racer, or retire it and use the pseudo-3D car.
3. "RUA 2" no longer always a vehicle (prank walk, skate) so that no two adjacent stages play alike: accept this change in `Chapter`.
4. Traffic crossing on every day with a day variant, or only on some days.
5. Friday toy: cosmetic only or a small power; which 4 toys (suggested: rocket, robot, toy car, plush animal).
6. Friday keeps the boss at the school gate (suggested yes).
7. Replace "daily missions" with non-expiring "today's wish" (suggested yes).
8. "Weekend" free-play door after the week: build or not.
9. Parent area contents and the gate type; opt-in play-time reminder.
10. Save profiles: 1 or up to 3.
11. Age-band names and ranges; whether Challenger exists in the first release.
12. UI language setting (PT/EN/ES) and whether the game must stop being Portuguese-only (today `lines_en`/`lines_es` are never loaded, VERIFIED).
13. Grow the word bank to about 150 words (who writes the EN/ES list and checks the translations, since 7 PT=ES coincidences exist in the current bank, VERIFIED 04 (a1)).
14. Keep or replace the Sagrada Familia landmark (religious building rule).
15. Whether the app is published in a Families/children category (decides the data and ads policy; this design assumes no ads, no purchases, no data collection).

## G. Suggested order of work (RECOMMENDATION, for the later plan)

1. Persist checkpoints and a `save_version` key (small, testable, P0 for trust).
2. Bubble counter in dev build, then T0/T1 changes (data-driven cuts, lowest risk).
3. Week board + day banners + wake/sleep variants (reuses `MapState`).
4. Sticker album and outfits (new save keys).
5. Redesigns: motorbike, dive/shark, bridge, taxi, traffic (owner priorities; each its own small step).
6. Friday toy nodes (TOY, MOCHILA, SHOW AND TELL, week poster).
7. Word bank growth and the see-hear-do ladder; age band parameters last, once stages read a single difficulty source.
