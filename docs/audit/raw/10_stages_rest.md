# 10 Stages audit (rest): Bottle, Monsters, Boss, Space, Moon, Farm ride, City ride, Fine, on-foot RUN

Read-only audit, 2026-12-01. No git, build, test or emulator was run. Code read directly; screenshots checked: `dist/preview/render/16_stage_3.png` (bottle), `16_stage_9.png` (city ride, moto), `16_stage_15.png` (moon).
Base path: `android/app/src/main/java/com/g12k/papai/` (shortened to `papai/`). Tests live in `tests/`.
Labels: VERIFIED (read in code), PROVEN PROBLEM (follows from code, no device needed), HYPOTHESIS (needs a device or playtest), RECOMMENDATION, NEEDS USER DECISION.
Design rules applied to every proposal: no brands or copyrighted characters, boys never shirtless, no blood, cartoon only, no game over (STAGE_GUIDE rule, VERIFIED `docs/STAGE_GUIDE.md`).

Naming note (VERIFIED): "monsters/zombies run stage" has two parts. (a) `MonsterStage` (`Stages.MONSTERS = 11`, "CAÇA MONSTROS"). (b) ZOMBIE and MONSTER `Thing` kinds inside the on-foot RUN (`Game.java:71`, `1389-1394`, `1472`). Both are covered below (MONSTERS in section 2, the RUN things in section 9).

Duration facts used (from constants, not measured): FarmRide `LENGTH_SECONDS = 70` (FarmRideStage:29), CityRide `SECONDS = 66` (CityRideStage:24), Fine `TOTAL = 21.5 s` (sum of `DUR`, FineStage:19), Space about 95 s (sum of phase constants SpaceStage:19-21 plus 2200/40 = 55 s outbound: HYPOTHESIS for the real play time), Moon `LENGTH 4100 / WALK 52` = up to 79 s on foot, shorter with rover and truck (MoonStage:29-35, HYPOTHESIS), Monsters 7 waves of 3+wave monsters = 42 monsters, 2.4 s pauses (MonsterStage:13, 233-239, HYPOTHESIS 80 to 110 s), Boss 24 hits, ammo 3, recharge 2 s (BossStage:19-23, minimum about 48 s, plus 7 s defeat), Bottle 5 floors (BottleStage:21, no time constant; HYPOTHESIS 60 to 100 s).

---

## 1. BOTTLE stage ("A MAMADEIRA", class `BottleStage`, view `BottleStageView`)

1. How it works today (VERIFIED): side view toy room, ground plus 4 tilted planks (`BottleStage.java:21-26`), ladders join them. The companion walks, jumps, climbs and drops down (`:12-17`). A cat at the top rolls ball, orange, duck, wind-up car (`:40-43`). Controls: hold left or right quarter to walk, big JUMP circle bottom right, big DOWN circle bottom left, swipe down (`:12-15`, `:191-201`, `:280-291`). Jump over a toy: 1 coin. Pillow power-up bonks toys 6 s (`:35`). A hit costs coins via `BottlePenalty` and the companion stumbles one plank down for the first 3 hits (`:15-16`). Idle child: companion climbs alone with `IDLE_HELP = 6 s` and `HELP_JUMP_CHANCE 0.75` (`:37`). Ending: grab milk, return, give (`PLAY, GRAB, RETURN, GIVE`, `:46`, end timer `:785`). Learning: BALL/PELOTA, ORANGE/NARANJA, DUCK/PATO, CAR/COCHE spoken once (`:43`, `:519-520`), MILK/LECHE at end (`:722-723`).
2. Problem:
   - PROVEN PROBLEM: hold zones for walking (left and right quarters, `:287-291`) overlap the DOWN and JUMP circles (screenshot `16_stage_3.png` shows both circles inside the zones); `onUp` of any finger clears `hold` (`05_controls.md` f.1). A thumb on JUMP lifting stops the walk.
   - PROVEN PROBLEM: no on-screen EN/ES text for the toy names, voice only (`04_learning.md` line 144). The screenshot shows no word card.
   - HYPOTHESIS: 5 floors of the same "dodge rolling things" loop is long for a 4 to 5 year old and is the same dodge verb as City/Farm ride (obstacle comes, jump).
   - HYPOTHESIS: the child controls the companion, not the boy; identification is weak.
3. Keep: toy-room look, tilted planks and ladders, DOWN button idea, pillow power-up, companion stumble instead of restart, milk reward and the "hungry boy" story.
4. Improve: cut to 3 floors; give each toy a word card (EN big, ES small) when it first appears; make the pillow a visible pickup every floor; unify touch so DOWN and JUMP are exclusive of walk zones (shrink walk zones to the middle band between the circles).
5. Remove: the swipe-down duplicate of DOWN (two ways to do one thing), and the 4th and 5th floors (HYPOTHESIS that they add length, not variety).
6. New gameplay proposal (RECOMMENDATION). Main mechanic: CLIMB AND COLLECT A SEQUENCE (a vertical platform climb with a tidy-up goal, no hazard timing). Goal: the cat has scattered 4 toys on 3 shelves; the companion must bring each toy to the toy box in the order of a picture strip at the top (ball, duck, car, orange). Carrying a toy slows the climb a little. Rolling toys become soft bumpers that only push back one plank. Gentle failure: a bump drops the toy (not the coins), it bounces back to its shelf and the strip stays. Duration 60 to 75 s. Distinct from the others because it is the only stage where the goal is ORDER and CARRY, not speed or survival.
7. EN/ES: the strip shows each toy picture with EN word big and ES word small; the companion's voice says the word when the toy is picked and when it lands in the box (EN then ES). End: "MILK / LECHE" with the bottle. RECOMMENDATION: also use the strip as a one-word request ("BALL?") the child must find, which turns exposure into recall.
8. Technical changes: `BottleStage.java` (replace the end phases with a carry state, M), `BottleStageView.java` (strip HUD, word card, L-M), new `BottleOrder.java` (pure rule: next wanted toy, drop and respawn, S), touch cleanup in `BottleStage.onDown/onUp` (S). Overall M. Risks: the 793-line class is already dense; the stumble-one-plank rule interacts with carrying; existing tests `BottleStageTest` and `BottlePenalty` assertions must be updated.
9. Tests: `BottleOrderTest` (order enforced, wrong toy ignored, drop returns toy to its shelf, strip completes), extend `BottleStageTest` (idle child still finishes under `Stage.MAX_IDLE`, 3 floors reachable, a lifted JUMP finger does not clear a walk hold), word card shown once per toy.

---

## 2. MONSTERS stage ("CAÇA MONSTROS", class `MonsterStage`, view `MonsterStageView`)

1. How it works today (VERIFIED): city park, 7 waves over 4 areas (`MonsterStage.java:13`). Tap anywhere shoots a bubble toward the tap (`:91-112` per `05_controls.md`); a monster goes POOF into a coin and a star (`:7-10`). Big ones need 2 or 3 taps and split (`:9`). A monster reaching the family steals 1 coin and bounces away. Wave size `3 + wave` (`:233-239`); the spawn gap shrinks to 0.55 s (`:316`). Power star and jar pickups (`:34`, `:322-330`). Colors unlock per wave: RED, BLUE, GREEN, YELLOW, PURPLE EN/ES (`:17-18`, `:262-263`). Counting 1, 2, 3 EN/ES after each wave (`:270-279`). Idle child: companion zaps by itself (`:16`).
   On-foot zombie/monster `Thing`: walk at 14 to 16 px/s toward the pair when the pair is within 380 px; stomp by landing on top, else `bump` (`Game.java:1389-1394`, `1472-1486`).
2. Problem:
   - PROVEN PROBLEM: tap anywhere shoots, so there is one verb for 7 waves (`05_controls.md` line 186); the 7th wave differs from the 1st only in count.
   - PROVEN PROBLEM: the color unlock is only a banner; colors never matter to the rule (the shot does not need the matching color), so the learning is decoration.
   - PROVEN PROBLEM: "SUPER SPLASH" is EN only (`:150`), and every instruction line is PT.
   - HYPOTHESIS: 42 monsters over 7 waves is too long for the single verb (80 to 110 s).
   - HYPOTHESIS: the word "monster" and the zombie sprite may read as scary; owner wants cartoon only. Screenshots of the monster art were not opened in this audit, so tone is NEEDS USER DECISION.
3. Keep: POOF-into-coin (no harm), big monster that splits, the park scenery in 4 areas, colors as words, idle companion help, the "stomp from above" rule in RUN.
4. Improve: make color matter (see 6); cut to 4 waves; aim animation for the boy (HYPOTHESIS from `06_animation.md` line 98: boy does not aim); add EN/ES to the SUPER SPLASH banner.
5. Remove: waves 5 to 7 and the jar pickup if the color mechanic is added (HYPOTHESIS that two pickup kinds muddy the rule). Rename zombie to "sleepy goof" visuals in RUN if the owner agrees (NEEDS USER DECISION).
6. New gameplay proposal (RECOMMENDATION). Main mechanic: MATCH THE COLOR (a sorting shooter). Goal: each goofy monster has a color; a paint-pot meter at the bottom shows the "call" color ("RED!"). Only a bubble tinted with the called color pops monsters of that color; the child taps one of 3 big color pots (left to right) to load the shot, then taps monsters. Wrong color: the monster just blinks and giggles (no loss). The call changes every 3 pops. Gentle failure: reaching monsters still cost at most 1 coin and the call becomes easier (only 2 colors on screen after 3 misses). Duration 55 to 70 s, 4 waves. Distinct: the only color-selection and word-recognition shooter.
7. EN/ES: the call is spoken and shown in EN big and ES small ("RED / ROJO"); wave 1 uses 2 colors, wave 4 uses 5. After each wave the pot row says the colors in the other language (EN wave 1, ES wave 2) as a mini review. Reuse `PopTargetRules` logic (the guide says it is reusable, `docs/STAGE_GUIDE.md` helicopter section) instead of copying it.
8. Technical changes: `MonsterStage.java` (pots, call state, tinted shot, M), new `MonsterColorCall.java` pure rule (S), `MonsterStageView.java` pots HUD (M), `WAVES = 4` (S). Overall M. Risks: three pot touch targets compete with "tap anywhere to shoot" (must be placed in the bottom band and excluded from shoot); `MonsterStageTest` expectations of 7 waves change.
9. Tests: `MonsterColorCallTest` (call rotates after 3 pops, wrong color never costs coins, easier mode after 3 misses, only called color pops), `MonsterStageTest` update (4 waves, idle child finishes, pot tap does not shoot, big monster still splits).

---

## 3. BOSS stage ("O VILÃO", class `BossStage`, view `BossStageView`, art `BossArt`)

1. How it works today (VERIFIED): DOUTOR PARAFUSO in a flying machine at the school gate (`BossStage.java:7-11`). Tap anywhere throws a fruit with auto aim (flight 0.55 s, cooldown 0.3 s, ammo 3, recharge 2 s, `:17-21`); hold left or right half to walk (`TAP_TIME 0.25`, `:25`). 3 phases of 8 hits (`PHASE_HP`, `:18-19`): toy balls, falling gears, angry dives (`:31`). Every attack is announced with a blink and a ground ring (`MIN_WARN 0.8`, `:22`). A hit costs 1 coin (`:26`). States intro, fight, taunt, defeat (`:29`); he floats away on an umbrella (`:11`, `DEFEAT_END 7 s`). Idle help after 5 s and `IDLE_MERCY 8 s` (`:23`).
2. Problem:
   - PROVEN PROBLEM: "tap anywhere throws, auto aim always finds him" (`:8-9`), so skill is only timing of the ammo; the walk is only for dodging and is delayed 0.25 s (`05_controls.md` line 195).
   - PROVEN PROBLEM: a quick lift of a second finger can throw a fruit meant as a step (`05_controls.md` line 298).
   - PROVEN PROBLEM: FRUIT_EN is spoken at 50% per hit, max 4 times; FRUIT_ES never used (`04_learning.md` lines 145, 261).
   - HYPOTHESIS: auto aim plus 24 hits of the same throw feels like a chore after phase 1; the three attack kinds are only scenery for walking left or right.
   - HYPOTHESIS: the boss appears once (chapter 5 only, `Chapter` `boss = true`, `01_inventory.md` section f) so the investment is seen by few sessions.
3. Keep: ring-on-ground warnings (readable and fair), 3 phases, cartoon defeat with umbrella, the boss as a named inventor character (original), no game over, the warning blink.
4. Improve: make the child choose the fruit; make the 3 phases require 3 different verbs (dodge, catch, throw); add a quick "dodge roll" tap zone; speak ES for fruits.
5. Remove: the auto aim "always finds him" rule for phase 3 only (replace by a timing window), the 0.25 s walk delay (it is the reason walking is unresponsive), the duplicate tap-to-step (`05_controls.md` line 180).
6. New gameplay proposal (RECOMMENDATION). Main mechanic: PATTERN ANSWER (a call and response boss, rhythm-lite). Goal: the boss shows a 3 symbol "bad recipe" on a board (for example apple, banana, strawberry as pictures); the child must throw those fruits in the same order from a 4 fruit belt at the bottom (tap the fruit, it flies). Right order breaks one gear of his machine; wrong fruit bounces off with a "BOING" and the board repeats. In between, ground rings still appear, and the child steps out of them by holding left or right half. Gentle failure: after 2 wrong orders the board shows the first fruit highlighted; a hit still costs only 1 coin. Duration 70 to 90 s, 8 recipes instead of 24 throws. Distinct: the only memory and sequence boss.
7. EN/ES: each recipe fruit is named when the board appears (EN then ES) and when thrown. A final "recipe" at phase 3 shows only the word (text, no picture) for stronger readers; picture-only for younger. Words: APPLE/MANZANA, BANANA/PLÁTANO, ORANGE/NARANJA, STRAWBERRY/FRESA (already in `:33-34`).
8. Technical changes: `BossStage.java` (replace auto throw with fruit-belt and recipe state, L), new `BossRecipe.java` pure rule (S), `BossStageView.java` (board and belt, M), `BossArt.java` fruit icons (S). Overall L. Risks: most complex rule change of the list; interacts with existing attack scheduler; layout of belt must avoid the top-right 30x26 area and stay inside one thumb reach; `BossStageTest` rewritten.
9. Tests: `BossRecipeTest` (right order progresses, wrong fruit resets only the board, hint after 2 failures, seeded recipes differ), `BossStageTest` update (stage always finishes when idle under `Stage.MAX_IDLE`, a hit costs exactly 1 coin and never below 0, attack warning is at least `MIN_WARN` before landing, second finger lift does not throw).

---

## 4. SPACE stage ("NAVE ESPACIAL", class `SpaceStage`, view `SpaceStageView`, art `SpaceArt`)

1. How it works today (VERIFIED): rocket countdown 3, 2, 1 (`SpaceStage.java:19`, `:214-217`), lift-off, fly out past Moon and planets (SATURN, MARS, JUPITER, ICE) to a galaxy with friendly aliens, turn, fly back, re-entry, soft landing, a waving end (phases `P_COUNT...P_WAVE`, `:19`). Ship moves in 2D toward the finger; star lasers fire by themselves (`:9-12`). Meteors, silly robot ships (POOF into stars), comets cost 1 to 3 coins at most (`:11`). `GOAL_STARS = 20` (`:23`). Power-ups shield and buddy ship (`:44`). Idle: world scrolls, autopilot dodges (`:12`). 1015 lines.
2. Problem:
   - PROVEN PROBLEM: the stage is a free-flight shooter very close to FLIGHT and HELICOPTER (also 2D flight with shooting, `FlightStage` 1385 lines); two "fly and shoot" stages in one game.
   - PROVEN PROBLEM: SPACE and MOON are placed back to back in chapter 5 (`Chapter` table, `01_inventory.md` section f) and share countdown, rocket, astronaut look and word lists (MOON/LUNA, ROCKET/COHETE are in both, `04_learning.md` lines 153-154).
   - PROVEN PROBLEM: the stage has 9 phases and about 95 s (HYPOTHESIS for real time); 4 of them (count, lift, turn, reentry, land, wave) are passive scenes.
   - HYPOTHESIS: the "auto fire" means taps do nothing, so the child's only verb is dragging.
3. Keep: countdown spoken in PT, EN, ES, planets as named scenery, friendly aliens, robot POOF, 3 hit cost cap, Earth return and soft landing (strong story arc), shield and buddy power-ups.
4. Improve: merge the first half into a shorter "launch and planets" and drop the return trip (see 6); let taps fire a special; make the planet names part of the goal.
5. Remove: the return flight, re-entry and landing phases (or move them to a cutscene after MOON, since MOON already ends with a rocket lift-off to Earth: `MoonStage.java:819-821`, `LIFTOFF`), auto fire, the comets (a third hazard type next to meteors).
6. New gameplay proposal (RECOMMENDATION). Main mechanic: PLANET DELIVERY (route and delivery, no shooting). Goal: the ship carries 3 labeled gift crates (for the alien friends); the child steers to the named planet shown on a mini map card (PLANET1, then 2, then 3) and taps to drop the crate into its ring when inside. Meteors are soft rocks that push the ship (no coins lost) and can be tilted away by drag. Gentle failure: a crate dropped outside the ring floats back; after 10 s idle an arrow glows toward the planet. Duration 60 to 70 s. Distinct: the only navigation and delivery task, no combat.
7. EN/ES: the delivery card says the planet and the crate color ("SATURN / SATURNO"). Directions are taught by an arrow with "UP / ARRIBA" and "DOWN / ABAJO" labels (new vocabulary, none exists, `04_learning.md` line 189). Countdown stays spoken.
8. Technical changes: `SpaceStage.java` (strip phases to P_COUNT, P_LIFT, P_OUT, P_GALAXY, P_WAVE; add deliveries, L), new `SpaceRoute.java` pure rule (S), `SpaceStageView.java` map card (M). Overall L (largest class after Moon). Risks: removing the return phases changes `progress()` mapping; Chapter 5 flow and `StageJourneyTest` may assume the old end.
9. Tests: `SpaceRouteTest` (next planet logic, drop inside ring counts, outside returns crate, hint after idle), `SpaceStageTest` update (idle finishes, progress monotonic 0..1, no negative coins, works at 240/320/420 via `StageKit.contract`).

---

## 5. MOON stage ("NA LUA", class `MoonStage`, view `MoonStageView`, art `MoonArt`)

1. How it works today (VERIFIED): rocket lands (3 s), the family runs right in astronaut suits through low gravity; one tap gives a very high jump (`JUMP_V 120, G_UP 110, G_DOWN 52`, `MoonStage.java:36-38`), trampoline pads throw higher (`:40`), stars in the air build a combo and a speed boost (`:7-8`). Events every 3 to 4 s: rover (tap to board, `ROVER_X 230`), friendly alien race (`RACE_A 1180`), meteor shower with warning and shadows (`SHOWER_X 1590`), moon truck (`TRUCK_X 2000`), crystal cave (`CAVE_X 3380`), flag plant (`FLAG_X 3840`), countdown, lift-off (`:29-35`, `:43-46`). `LENGTH 4100`. Learning: ROCK, CRYSTAL, CRATER, ASTRONAUT, EARTH, METEOR, SPACE, MOON TRUCK EN/ES (`04_learning.md` line 154). No game over, idle walks and rover auto-starts (`:11-14`).
2. Problem:
   - PROVEN PROBLEM: one input only ("tap anywhere"; `05_controls.md` line 190), reused with different meanings per phase (jump, board, hop, plant), so a tap can mean different things in the same second.
   - PROVEN PROBLEM: 1168 lines and 7 event types in one stage: the guide says 60 to 120 s (`Stage.java` javadoc), and the walking time alone can reach 79 s (HYPOTHESIS for play time).
   - PROVEN PROBLEM: moon rover and truck duplicate the "ride a vehicle and hop craters" idea of FARM_RIDE and CITY_RIDE (same hop, hold, coin loop).
   - PROVEN PROBLEM: the screenshot shows the word card "MOON / LUNA" overlapping a speech bubble and the top HUD (`16_stage_15.png`), clipping the word.
   - HYPOTHESIS: the Earth-at-the-end arc duplicates the return of SPACE.
3. Keep: low gravity high jump (the best feeling in the list), trampoline pads, star combo, friendly alien race, cave with shiny things, flag plant moment, meteor shower with ground shadows (same readable-warning idea as Boss).
4. Improve: use 4 events instead of 7; make the star arcs the main verb; fix the overlap of word card and bubble; show a word for each event.
5. Remove: the moon truck and one of the vehicles (keep the rover only), the second countdown (SPACE already has one), the long on-foot gaps between events.
6. New gameplay proposal (RECOMMENDATION). Main mechanic: LOW GRAVITY JUMP PUZZLE (platforming with big jumps and a star path). Goal: collect 5 "moon rocks" placed on floating ledges at different heights; hold the tap to charge jump height (short tap = hop, long hold = super jump with a visible arc preview), the child chooses how high to go. Crater pits are soft landings (the family bounces out). Gentle failure: a missed ledge lands back on the ground, the rock stays; no coin loss in this stage at all. Duration 60 to 75 s. Distinct: the only variable-height jump (charge) mechanic, relevant to the owner's platformer request (`itensAresolver.md` section 2: "saltos precisos").
7. EN/ES: each rock type is named when collected (CRYSTAL/CRISTAL, ROCK/ROCA, STAR/ESTRELLA); jump height words HIGH/ALTO, LOW/BAJO shown on the charge meter. Directions UP/ARRIBA appear in the arc preview.
8. Technical changes: `MoonStage.java` (remove vehicles and race, add charge jump and ledges, L), `MoonStageView.java` (charge meter, arc preview, M), `MoonArt.java` (ledge sprite from Pix primitives, S). Overall L. Risks: the existing world builder zones (`Z_WALK..Z_CAVE`, `:53`) are tied to the removed events; `MoonStageTest` and `StageJourneyTest` rely on phases; the `Chapter` flow expects `LIFTOFF` hand-over.
9. Tests: `MoonJumpTest` (charge time to height mapping, max height clamp, arc preview matches the landing point, short tap equals a hop), `MoonStageTest` update (rock count reachable, idle child finishes with help hops, no coin loss, works at 240/420 wide).

---

## 6. FARM RIDE stage ("CARROÇA E TRATOR", class `FarmRideStage`, view `FarmRideStageView`, art `FarmRideArt`)

1. How it works today (VERIFIED): horse cart, ox cart or tractor on a dirt road (`FarmRideStage.java:9-15`). Hold right half = gas, tap left half = hop over mud, rocks, logs (`:9-11`, `VMAX {50,38,58}`, `JUMP_H 24`, `:29-31`); bell button top right asks the farmer to open the gate (`GATE_WAIT 3.5`, `:31`, `05_controls.md` line 183). Pickups: coin, apple, carrot, egg (`:19`). Hit costs 1 to 3 coins (`Obs.cost`, `:36-42`). Length 70 s (`LENGTH_SECONDS`, `:29`). Idle: slow roll, auto hop after 5 s (`AUTO_AFTER`, `:31`). Learning: HORSE, COW, CHICKEN, PIG, SHEEP, TRACTOR, OX (`:20-21`); EN big and ES small label (`04_learning.md` line 147).
2. Problem:
   - PROVEN PROBLEM: the bell sits at x `viewW-46..-4`, inside the right-half gas zone, so the gas thumb can ring it (`05_controls.md` line 324, VERIFIED geometry).
   - PROVEN PROBLEM: releasing any finger clears `hold` (gas stops when the jump thumb lifts, `05_controls.md` line 296).
   - PROVEN PROBLEM: FARM_RIDE and CITY_RIDE share the same controls and the same obstacle rule (hold right, tap left, cost coins); two stages of the same shape in the same game (and TAXI too, `01_inventory.md` section d).
   - HYPOTHESIS: 70 s of mud and rock dodging is long; animals are shown only as labels.
3. Keep: horse, ox and tractor variety (different top speeds), the farmer opening the gate, animals as scenery with labels, low coin cost, idle auto-hop, farm look.
4. Improve: remove the bell from the gas zone (use a gate-area tap prompt); have the animals interact (a cow moos when passed); cut 70 s to 50 s.
5. Remove: the log and big rock hazards (keep mud only, since logs and rocks repeat City ride cones and potholes), gas hold (replace by auto speed; see 6).
6. New gameplay proposal (RECOMMENDATION). Main mechanic: DELIVERY BY LISTENING (animal feeding route). Goal: the cart auto rolls; at 5 farm stops (pen, coop, barn, stable, field) an animal asks for its food by sound and a picture bubble; the child taps the matching food from 3 big crates on the cart (apple, carrot, egg, corn, milk). Right food: animal happy dance and 1 coin; wrong: it sniffs and the crates shuffle, no loss. Between stops the child only taps left to hop mud (optional bonus coin). Duration 50 to 60 s. Distinct: the only "listen and match" stage, with no hold control at all.
7. EN/ES: each animal says its name in EN then ES when it asks ("COW / VACA"); the food crate labels show EN and ES; sentence frame "THE COW EATS HAY" kept short and spoken only, no text.
8. Technical changes: `FarmRideStage.java` (stops, crate choice, auto speed, M), new `FarmFeedRules.java` pure rule (S), `FarmRideStageView.java` (crates, animal bubbles, M), remove bell state (S). Overall M. Risks: `FarmRideStageTest` obstacle tests change; animal-food mapping needs art for 2 new foods (can reuse `Pix` shapes).
9. Tests: `FarmFeedRulesTest` (each animal maps to exactly one correct food, wrong food shuffles but never costs coins, hint after 6 s idle, 5 stops reachable), `FarmRideStageTest` update (idle finishes, auto speed ends the road, mud hop gives bonus only).

---

## 7. CITY RIDE stage ("BICICLETA, MOTO, PICAPE", class `CityRideStage`, view `CityRideStageView`, art `CityRideArt`)

1. How it works today (VERIFIED): side scrolling ride on bicycle, tricycle, scooter-style motorbike, monster truck or super pickup (`CityRideStage.java:9-15`). Hold right = gas, tap left = jump, ramps give a big jump with a spin (`:9-11`). Obstacles: cone, pothole, skater, puddle, box, junk (`:30`); hit costs 1 to 3 coins (`:10-11`). The monster truck crushes boxes and junk for coins (`:11`, `:434`). Length 66 s (`SECONDS`, `:24`). Idle: half speed, auto jump after 5 s. Landmark words BICYCLE, MOTORCYCLE, TRUCK, BUS, PARK, TRAFFIC LIGHT, PICKUP TRUCK EN/ES (`:25-26`, `:504-505`).
2. Problem:
   - PROVEN PROBLEM: same controls and same loop as FARM_RIDE (see section 6); also the owner's note about the motorbike is a design fact: the motorbike pairs a companion in front and the boy behind, roles reversed from the owner's wish (`06_animation.md` line 115, `itensAresolver.md` section 6.6).
   - PROVEN PROBLEM: the screenshot shows the hint arrows and hands over the gas and jump zones; there is no lane concept, everything is on one line (`16_stage_9.png`).
   - PROVEN PROBLEM: the same motorbike appears in `Drive` too (`Drive.java` is 2106 lines), so there are two moto implementations (`06_animation.md` line 115).
   - HYPOTHESIS: 5 vehicle variants share one skill; 66 s of single-line hop is repetitive.
3. Keep: the hybrid rider rig (best rig in the game, `06_animation.md` line 31), ramps with spin, the monster truck crush (a destruction fantasy without violence), coin and fruit pickups, landmark word signs.
4. Improve: add 2 lanes with a lane-change swipe; the passenger reacts to jumps; one bike only with boy as pilot (owner request).
5. Remove: TRICYCLE and SUPER_PICKUP variants (keep BIKE, MOTORBIKE, MONSTER_TRUCK), plain potholes and puddles (duplicate hop obstacles), the gas hold.
6. New gameplay proposal (RECOMMENDATION). Main mechanic: LANE SWITCHING TO A MARKED ROUTE (a two or three lane runner with a shop-delivery goal). Goal: the road has 3 lanes drawn in perspective bands; a sign upstream says a place (BAKERY, PARK, SCHOOL); the child swipes up or down to enter the lane that has that place's arrow at each junction; reaching 4 right junctions finishes. Hop is automatic over cones; ramps stay as bonus lanes. Gentle failure: a wrong lane just goes the longer way (a short detour with extra coins, no loss). Duration 55 to 65 s. Distinct: the only lane choice and route reading stage (vertical decisions rather than hop timing).
7. EN/ES: each junction sign shows the place with a picture, EN big, ES small ("BAKERY / PANADERÍA", "PARK / PARQUE", "SCHOOL / ESCUELA", "HOSPITAL / HOSPITAL"); the companion voice reads the word and the child chooses the picture; lane directions UP/DOWN named (UP / ARRIBA).
8. Technical changes: `CityRideStage.java` (3 lanes, junctions, swipe handling, L), new `CityRoute.java` pure rule (S), `CityRideStageView.java` lane bands (M), `CityRideArt.java` (keep rig, remove tricycle and pickup, S). Overall L. Risks: swipe may conflict with the joystick plan in `05_controls.md`; lane art needs new scale of vehicles; `CityRideStageTest` rewritten.
9. Tests: `CityRouteTest` (right lane picks the shortest path, wrong lane adds a detour but never costs coins, 4 junctions end, seeded places differ), `CityRideStageTest` update (idle finishes via auto lane, a vehicle jump does not break a lane change, progress monotonic).

---

## 8. FINE / POLICE stage (class `FineStage(false)` = "MULTA: CAMINHONETE", `FineStage(true)` = "MULTA: FUSQUINHA"; view `FineStageView`, art `FineArt`, rules `FineBeats`)

1. How it works today (VERIFIED): a 21.5 s cutscene when the police stop the family car: police car arrives, officer out, passengers out, ticket, tow truck arrives, hook, tow away, farewell (8 steps, `FineStage.java:17-24`). From step 1 every step waits for one big tap on a glowing target: OI, ABRIR, CARIMBA, BIBI, GANCHO, VAI, TCHAU (`FineBeats.java:12-13`). Hint hand after 2 s, assist after 7 s (`:14`). It never touches coins (the game already took them, `:6-7`). Learning: POLICE/POLICÍA, TOW TRUCK/GRÚA (`:244-253`). The trigger is tied to the car (FUSCA after 8 fruits or truck).
2. Problem:
   - PROVEN PROBLEM: it is a punishment cutscene: the player loses the vehicle. `FineStage` never gives coins back and the game "already took them" (`FineStage.java:6-7`); the child's only verb is "tap the glowing circle" 7 times (no choice).
   - PROVEN PROBLEM: two registered kinds for one class (`FINE`, `FINE_FUSCA`) and two labels in the dev menu (`Stages.java:9-10`, `ALL`).
   - PROVEN PROBLEM: no EN/ES text on beat labels, which are PT only (`FineBeats.LABEL`).
   - HYPOTHESIS: police and tow "ticket" scene may feel scary or unfair for 4 to 5 years old (loss of the car), NEEDS USER DECISION on tone.
3. Keep: the tap beats with hint hand and assist (a good pattern for "cannot fail"), the friendly look of the officer, the tow truck hook gag, short length (21.5 s), POLICE and TOW TRUCK words.
4. Improve: make it a mini-game (see 6) so it is not a pure loss; label beats in EN/ES; merge the two variants into one class with a flag (already the case) and one dev entry.
5. Remove: the "tickets cost coins" framing in the story (the cutscene could skip the loss), and the second dev menu entry.
6. New gameplay proposal (RECOMMENDATION). Main mechanic: SPOT THE ROAD SIGN (a quick quiz game with a friendly officer). Goal: instead of a ticket, the officer holds up 3 road-sign cards (STOP, GO, SLOW, picture only) and asks "which one means STOP?"; the child taps the right card 3 times. Each right answer stamps a "GOOD DRIVER" sticker; the family drives on with the car (no towing). Gentle failure: a wrong card wiggles and the officer repeats slower with a pointing hand. Duration 20 to 30 s. Distinct: the only teaching quiz in the stage list, and it replaces punishment with a reward.
7. EN/ES: STOP/ALTO, GO/SIGA, SLOW/DESPACIO, WAIT/ESPERA, LEFT/IZQUIERDA, RIGHT/DERECHA (the missing command vocabulary, `04_learning.md` line 189). The officer says the word in EN, then ES. Keep POLICE/POLICÍA and add OFFICER/OFICIAL.
8. Technical changes: `FineStage.java` (replace steps 3 to 6 with a sign quiz, M), new `FineSignQuiz.java` pure rule (S), `FineStageView.java` sign cards (M), `FineBeats.java` kept for the arrive and farewell beats (S). Overall M. Risks: the game logic that triggers FINE and takes coins (`Game.java` around 1600, `fuscaFruits` / `FRUITS_FOR_FUSCA`) is outside this stage; if the loss story is kept, the stage is only a retelling (NEEDS USER DECISION).
9. Tests: `FineSignQuizTest` (3 rounds, right card advances, wrong card never costs coins, hint after 3 s, assist at 7 s), `FineStageTest` update (idle finishes within 30 s, coins unchanged after the stage, both `fusca` variants finish).

---

## 9. On-foot RUN stage (the "RUA" nodes, logic in `Game.java:1231-1500`, helpers `RunGoals`, `RunTally`, `LetterSet`, `TrailPlanner`, `CheckpointRules`)

1. How it works today (VERIFIED): the boy and the companion walk forward automatically (`speed = RUN 88` when grounded, `Game.java:1260`; `05_controls.md` line 93). Input: any touch jumps (`Game.onDown`, `:1043-1067`); a back arrow bottom left (30 x 25 vpx) holds to walk back at 0.75 x RUN. The path to school is `START_X 70` to `STOP_X 7200`, with park, street, garage (`:33-43`). Things: coin, fruit, box, puddle, hole, dog, monster, zombie, thief, spring, boost, loose, trash, doorbell, trike, ball, hose, pigeons (`:71`). Stomp zombie, monster, box, thief by landing on top (`:1472-1486`); thief steals coins unless dodged (`:1481`, `:1484-1490`); monsters and zombies crawl toward the pair at 14 to 16 px/s once within 380 px (`:1389-1394`). Goals per run: 20 coins (`RUN_COIN_GOAL`), letters of the word of the phase (WORD_COINS 10, `RunGoals.java:20-21`), coin trails, checkpoint flags, level clear card.
2. Problem:
   - PROVEN PROBLEM: any touch jumps, including a resting or a second finger (`05_controls.md` line 272, 293), blocking the planned joystick.
   - PROVEN PROBLEM: there is no forward control, no speed change and no lane; the run is a one-button jump (distance 7130 vpx at 88 px/s is about 81 s per run if never slowed, HYPOTHESIS for real time with boosts).
   - PROVEN PROBLEM: RUN and RUN2 are two nodes per chapter (`Chapter.buildNodes()`), each with the same thing set, so a chapter has two long runs plus two adventures.
   - PROVEN PROBLEM: PT-only letters and word, with EN/ES only after the word is complete (`04_learning.md` line 162).
   - HYPOTHESIS: zombies and monsters walk toward the pair at near-zero speed; the threat is almost static; stomp reward is the only incentive.
3. Keep: stomp from above (a clean, cartoon way to defeat something, no violence), springs and boost pads, coin trails showing the way, checkpoint flags, the letter-collecting word goal, thief dodge ("UAU!" feedback), dog with "AU!".
4. Improve: guard the jump so it is only a tap (not a rest or second finger), make the speed variable by hold, slow down zombie and monster to a visible threat with a warning shadow, and show each word in 3 languages when the first letter is picked.
5. Remove: RUN2 as a second near-identical node (use it as a different stage kind, see 6), the back arrow if a joystick replaces it, the hose and trash items if they do not teach anything (HYPOTHESIS: they are visual gags).
6. New gameplay proposal (RECOMMENDATION). Main mechanic: THE STOMP CHAIN (Mario-like stomp combo adapted as an original "bounce parade"). Goal: the run is split into 3 stretches; each stretch asks the child to chain 3 bounces without touching the ground (stomp, spring, stomp) to open a gate flag; the combo counter lights stars. Items sit at heights that make the chain readable. Gentle failure: touching the ground only resets the chain count, never coins. Duration: each RUN node 45 to 60 s. Distinct: the only combo and air-chain stage and it uses the existing stomp rule.
7. EN/ES: the word of the stretch is shown with its picture and spoken PT, EN, ES when the first letter is collected (not only at the end); combo counter says "ONE, TWO, THREE" and "UNO, DOS, TRES" on each chained stomp, reusing the countdown vocabulary.
8. Technical changes: `Game.java` (touch guard and chain counter, M, high conflict with the controls plan), new `StompChain.java` pure rule (S), `RunGoals.java` (stretch gates, S), `Renderer.java` (combo HUD, M). Overall M. Risks: `Game.java` is 1842 lines and shared with every flow; controls changes (joystick) in `05_controls.md` must be decided first; `GameTest` and `RunGoalsTest` depend on the node structure.
9. Tests: `StompChainTest` (chain increments on stomp or spring, resets on ground contact, 3 chained opens the gate, no coin loss), `RunGoalsTest` extension (3 stretches reachable, letters PT, EN, ES spoken at first pick), `GameTest` (second finger does not jump when a first finger rests, zombie reaches the pair slower than the run speed).

---

## Table A: stages that are too long, too similar, or mergeable

| Stages | Similar because | Length concern | Verdict |
| --- | --- | --- | --- |
| FARM_RIDE and CITY_RIDE (and TAXI, DRIVE outside scope) | Same controls (hold right, tap left), same hop-over-obstacle loop, same coin loop (`05_controls.md` b.5, VERIFIED) | 70 s and 66 s (VERIFIED constants) | MERGE the engine into one ride stage with 2 skins, or give them the two different mechanics in sections 6 and 7 (RECOMMENDATION) |
| SPACE and MOON | Back to back in chapter 5, countdown, rocket, astronaut, shared words (VERIFIED) | Space about 95 s, Moon up to 79 s (HYPOTHESIS) | TRIM Space to the planets half, move the Earth return into a cutscene after Moon, trim Moon to 4 events |
| SPACE and FLIGHT/HELICOPTER | Free 2D flight with shooting (VERIFIED) | Flight is 1385 lines, Space 1015 | REPLACE Space's combat with delivery (section 4) to differ |
| MONSTERS and BOSS | Both "tap to throw or shoot at a goofy enemy" (VERIFIED) | Monsters 42 monsters, Boss 24 hits | REPLACE Monsters' tap shoot with color match, Boss with recipe order (sections 2 and 3) |
| BOTTLE and RUN (on foot) | Both side view, jump over rolling or standing things | Bottle 5 floors | TRIM Bottle to 3 floors |
| FINE and FINE_FUSCA | Same class, 2 registered kinds | 21.5 s (short, fine) | MERGE the dev entries, keep the class |
| RUN and RUN2 | Same thing set twice per chapter (`Chapter.buildNodes()`, VERIFIED) | about 81 s each (HYPOTHESIS) | MAKE RUN2 a different stage kind or halve it |

## Table B: proposed main mechanics (variety check)

| Stage | Main mechanic (new) | Verb | Duration |
| --- | --- | --- | --- |
| Bottle | carry toys in order up a shelf climb | walk, climb, carry | 60 to 75 s |
| Monsters | match the called color before popping | choose then tap | 55 to 70 s |
| Boss | repeat the recipe order with fruits | tap fruits in sequence | 70 to 90 s |
| Space | deliver crates to named planets | steer and drop | 60 to 70 s |
| Moon | charge jump height to reach ledges | hold to charge | 60 to 75 s |
| Farm ride | listen to the animal and pick the food | tap the matching crate | 50 to 60 s |
| City ride | read the sign and pick the lane | swipe up or down | 55 to 65 s |
| Fine | road sign quiz with the officer | tap the right card | 20 to 30 s |
| On-foot RUN | chain stomps without touching the ground | tap to bounce | 45 to 60 s |

RECOMMENDATION: all nine verbs differ, none needs a game over, none shows blood or fear, and each gives a distinct EN/ES word family (toys, colors, fruits, planets, jump words, farm animals and food, places, road commands, numbers).
NEEDS USER DECISION: whether the nine redesigns can run in parallel (each is a separate file set, but Moon, Space and Boss are large) or in the order of the cost table below.

## Table C: recommendation per stage

| Stage | Recommendation | Cost | Why |
| --- | --- | --- | --- |
| Bottle | ADAPT (3 floors, carry order, fix touch zones) | M | Good base, overlapping touch and PT-only learning |
| Monsters | ADAPT (color match, 4 waves) | M | Reuses the shooter and color words; tone check needed |
| Boss | REPLACE the combat core, keep the character and warnings | L | One verb for 24 hits; highest payoff for the story ending |
| Space | ADAPT (delivery, drop the return trip) | L | Duplicates Flight; trimmed length fits chapter 5 |
| Moon | ADAPT (charge jump ledges, 4 events, drop the vehicles) | L | Best feel (low gravity) but overloaded; vehicles duplicate rides |
| Farm ride | REPLACE the hop loop with feeding stops | M | Same loop as City ride; keeps look and animals |
| City ride | ADAPT (lanes and route reading; one pilot bike per owner) | L | Best rig; ties into owner's moto request |
| Fine | REPLACE the punishment with the sign quiz (NEEDS USER DECISION on keeping the loss story) | M | Pure cutscene today; short and cheap to rework |
| On-foot RUN | ADAPT (stomp chain, touch guard) | M | Core of the game; depends on the controls decision |

Suggested order by value over cost (RECOMMENDATION): Fine (M, quick win), Farm ride (M), Monsters (M), Bottle (M), RUN (M, after the controls decision), then City ride, Moon, Space, Boss (L each).

## Cross-cutting facts to carry into other audits

- VERIFIED: every stage passes through `Stage` (`Stage.java:1-113`); the contract test `StageKit.contract` already checks idle finish, progress 0..1, no negative coins, 240/320/420 widths, so every new rule class can reuse it.
- VERIFIED: the guide forces `talk()` bubbles in PT (`docs/STAGE_GUIDE.md`, "Talk"), conflicting with the owner's wish to reduce balloons (`itensAresolver.md` section 4). RECOMMENDATION: replace most `talk()` lines in these nine stages with a sound plus a word card, keep one start line per stage.
- PROVEN PROBLEM: `lines_en` and `lines_es` are never loaded at runtime (`04_learning.md` line 22), so any EN/ES text in these stages must come from stage constants (as today) until that is fixed.
- PROVEN PROBLEM: multi-touch handling is the same defect in Bottle, Boss, Farm, City and Space (`05_controls.md` lines 296 to 300): any finger lift calls `stage.onUp`. A shared fix in `Game.touchUp` (pass the pointer id) would remove 5 bugs at once. RECOMMENDATION, cost S to M, touches `Game.java` (shared file; order it with the controls work).
- Tone check: the zombie and monster art was not opened (only `16_stage_3`, `16_stage_9`, `16_stage_15` were viewed). Whether it satisfies "cartoon only" is HYPOTHESIS and NEEDS USER DECISION.
