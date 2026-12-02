# 08 Stages audit: Taxi, Traffic light, Dive, Wooden bridge

Scope: read-only audit. Files are in android/app/src/main/java/com/g12k/papai (abbreviated JP/). Screenshots viewed: dist/preview/render/16_stage_2 (taxi), 16_stage_10 (bridge), 16_stage_13 (dive), 16_stage_16 (traffic). Owner wishes: itensAresolver.md sections 6.1 to 6.4.
Constraints for every proposal (RECOMMENDATION): no brands or copyrighted characters, boys never shirtless, no blood, cartoon only, no game over, a child who does nothing finishes in less than Stage.MAX_IDLE (240 s, Stage.java:16).
Screens: 240 to 420 wide x 180 virtual px, top right 30x26 free (STAGE_GUIDE).
Not run: nothing was built or executed (by rule). Tests are described, not run.

Class names found: TaxiStage/TaxiStageView/TaxiArt; TrafficLightStage/Rules/Traffic/Life/StageView/Art; DiveStage/DiveStageView/DiveArt (the "mergulho"; BoatStage is a separate flappy boat stage, not the dive); BridgeStage/BridgeStageView/BridgeArt/BridgeTaps.
Reusable parts (VERIFIED they exist): LivesRules (3 hearts, 1.5 s blink), PopShooter (cooldown 0.4 s, shots, homing), PopTargetRules (answer rounds by chapter), BossStage/BossArt, CarCounter, StageKit test harness.

---------------------------------------------------------------------
## 1. TaxiStage (Stages.TAXI = 2, chapter 1 second stage)

1. How it works today (VERIFIED)
- One lane, side view. Hold right half = gas, release = brake, tap left half = honk (TaxiStage.java:335-355, 357-375).
- 4 rides: stop in a glowing pick-up zone (pickUp :511), drive 880 to 1040 px (MIN_RIDE/RIDE_SPREAD :30, build :189-199) and stop in the drop zone (dropOff :524). Stops need speed <= 6 (STOP_V, stops() :505).
- Nothing can be hit. "Events" are soft stops: red lights and crossing animals/people cap the speed smoothly (softCap :465-484, capFor :480); the child gets a coin for waiting (road :555-563, finishCrossing :628-642). Speed bumps: speed > 62 costs 1 coin, else +1 (:573-591).
- Other cars (`others`) only slide left at 42 px/s and can be honked for +1; no collision, no lane (road :599-616, honk :357-375).
- Coins on a straight line at y 12/17 (build :234-237), picked by x distance only (:592-598).
- Autopilot after 4 s idle (AUTO_AFTER :29, tick :386-387, drive :437-438).
- Brake assist and "back up" if you overshoot the zone (drive :420-435, nearTarget :460, brakingDistance :487) make the stop precise for the player.
- Screenshot: flat side road, yellow cab, person waiting, coin boxes on the sidewalk strip (not on the road).

2. Problem
- PROVEN PROBLEM: no steering at all and no obstacle the player can hit or dodge. Cars, animals and lights stop the car automatically (softCap), so the only skill is "release near the zone". This matches the owner's complaint "the vehicle just goes forward" (itensAresolver 6.1).
- PROVEN PROBLEM: the only speed feeling is the camera and parallax; speed range is 0 to 90 px/s (VMAX :28) and the road has a single lane, so there is no sense of racing.
- PROVEN PROBLEM: coin boxes in the screenshot sit on the sidewalk strip, above the car, unreachable by driving: line y 12 is read only against carX (:593), so lane/height is meaningless (looks like items you cannot reach). VERIFIED in code, the screenshot placement is HYPOTHESIS about rendering.
- HYPOTHESIS: 4 ride legs of about 11 to 13 s each of low-skill driving is the most repetitive stretch of chapter 1.
- VERIFIED: safe for kids (no fail), but also no tension.

3. Keep
- Passenger/destination loop with words (BAKERY, PARK... EN+ES voice at :534-535) and the 7 passenger types and speech bubbles (:24-26).
- Animals crossing with EN/ES naming (startCrossing :619-626), autopilot for non-playing child, the companion on the seat, honk reply (:357-375).
- The "no game over, coins lost never below zero" rule.

4. Improve
- RECOMMENDATION: three lanes (up/down by tap on top/bottom half or drag), obstacles that occupy lanes (cones, slow vans, puddles), coin lines per lane, a speed boost pad, overtaking of the cars that now are decoration.
- RECOMMENDATION: speed rises over the ride, camera shake and speed lines, tire skid sound (Game.S_SKID exists), engine pitch already tied to speed (:275).
- RECOMMENDATION: keep passengers as "checkpoints" (a 1 s stop at the curb), not 4 long stops.

5. Remove
- RECOMMENDATION: the automatic yielding of the player car to lights/animals/people as the only interaction (softCap for crossings :470-476); turn them into lane events with a warning (they walk, the child changes lane or slows).
- RECOMMENDATION: the "back up if overshoot" logic (drive :422-435) once stops are only timing windows.
- NEEDS USER DECISION: whether to keep the stop-in-zone passenger mechanic at all.

6. New gameplay proposal (RECOMMENDATION, "CORRIDA DO TÁXI", top-down-ish side lane runner)
- Main mechanic: 3 lanes. Left thumb zone: tap upper or lower part = move one lane (or drag). Right thumb: hold = turbo (uses a small boost bar that refills with coins). Auto speed always forward, rising from about 60 to 130 px/s.
- Goal: carry the passenger to the place (distance bar). Collect coins and "fuel stars" in lane lines, dodge cones/puddles/slow vans/crossing animals (they walk across lanes with a warning mark), pass 3 checkpoint gates (little flag banners) for bonus.
- Gentle fail: touching an obstacle = a wobble, 1 to 2 coins fall (addCoins never below 0), 1.2 s invulnerable blink, speed halves for 1 s. Never restart (STAGE_GUIDE rule). After 3 hits in a row the lanes widen and one obstacle type is removed for 15 s.
- Duration: 75 to 90 s (one passenger, 6 to 8 obstacle waves, a finish line with 1 to 3 stars). Variant: 2 short rides of 45 s.
- Idle child: autopilot keeps the middle lane and dodges slowly (a bot exists in the test style).

7. EN/ES learning integration (RECOMMENDATION)
- Lane gates show words the child hears (EN+ES say(), existing): LEFT/IZQUIERDA, RIGHT/DERECHA, FAST/RÁPIDO, SLOW/LENTO, STOP/ALTO, GO/VAMOS. The words are on road signs the child passes, never a quiz that blocks.
- Destination chosen by a sign picture + EN word (BAKERY etc.); "coin line" in the lane of the matching picture gives bonus (soft: wrong lane is still fine).
- Keep animal names for crossing animals. Numbers 1 2 3 for checkpoint gates.

8. Technical changes (RECOMMENDATION)
- New TaxiRaceRules.java (pure: lanes, obstacle waves, speed, hits, seed), edit TaxiStage.java (replace drive/softCap/others sections, about 300 lines rewritten), TaxiStageView.java (lanes, speed lines; 391 lines, about 50 percent rewritten), TaxiArt.java (cone, puddle, van sprites by Pix shapes to avoid PNG twins). Size: M to L.
- Risks: input conflict, Game.touchUp calls onUp for any finger (05_controls "any lift calls stage.onUp") so multi-touch turbo/lane needs per-finger tracking; two-half layout already splits at viewW/2; FP: chapter flow tests (GameTest/MapFlowTest) reference Stages.TAXI; preserve public fields used by tests (rides, riding, inZone).

9. Tests to add (pure JVM, tests/TaxiStageTest.java + new TaxiRaceRulesTest.java, StageKit.contract)
- Lane change clamps to 0..2; hitting an obstacle costs at most 2 coins, never negative, blink prevents double hit.
- Every wave leaves at least one free lane (fairness, seeded loop 200 seeds).
- Idle child finishes under MAX_IDLE; a bot dodging finishes faster than idle.
- Speed ramp monotonic and capped; boost bar drains and refills; coins collected only in matching lane.
- Works at viewW 240/320/420; progress() in 0..1; no completion without reaching the finish.
- Regression: destination word EN/ES spoken once on arrival.

Recommendation: REPLACE the driving mechanic (keep passenger/words wrapper). Cost: M to L (about 3 to 4 days). If budget is short, the minimum viable version is lanes + obstacles + coin lines (M).

---------------------------------------------------------------------
## 2. TrafficLightStage (Stages.TRAFFIC = 16, school gate crossing, SCHOOL node)

1. How it works today (VERIFIED)
- Three rounds (ROUNDS TrafficLightRules.java:~21). Light cycle CAR_GREEN, YELLOW 1.6 s, ALL_RED 0.8 s, WALK 7 s (TrafficLightRules.java:22-27, tickLight :170-205).
- Child taps left third / right third (look, TrafficLightStage.java:207-212, 225-228) then the middle VAI (tapGo TrafficLightRules.java:~120-135). The pair crosses by itself in 3.2 s (CROSS_TIME). Early VAI = wobble 0.9 s, loses that round's star, a car honks (TrafficLightStage.java:231-236).
- The walk light waits until the zebra is clear (tickLight ALL_RED needs zebraClear), so no car can ever be on the zebra when crossing: safe by construction (tests: "no car ever on the zebra").
- Idle help: hint hand after 3 s, companion looks and walks after 12 s or 2 nags (TrafficLightRules.java tickWait :~215-245).
- Side activity: tap passing cars in the top band to count them aloud in PT only (CarCounter, TrafficLightStage.java:122-131, numbers 0 to 12 :21-22). Word cards GREEN/YELLOW/RED/BUS in PT+EN+ES (:14-19, showWord :156-167).
- Rounds 2/3 add a second lane and the school bus (TrafficLightTraffic.java:65-80). Rewards: 2 coins + 1 perfect + 5 at the end (:23, onArrived :174).
- Screenshot: street, big light, cars with "BI BI!", big eye buttons bottom corners, VAI button bottom center.

2. Problem
- PROVEN PROBLEM: the crossing itself is not played. After VAI, the pair walks by itself for 3.2 s with zero hazards, because the walk light guarantees a clear zebra. The "challenge" is only: wait, tap look-left, look-right, VAI. This is exactly what the owner described as "wait for the sign and press a button" (6.2).
- PROVEN PROBLEM: looking left/right does nothing: it just sets two flags (tapLook, TrafficLightRules.java:~100-110). No car, no information, no decision depends on what was seen.
- PROVEN PROBLEM: no collectibles, no dodge, no surprise events during the crossing; the player can stop playing for 3.2 s.
- PROVEN PROBLEM (learning): traffic numbers are PT only (04_learning.md line 98, NUMBERS array :21-22), and commands (WAIT, GO, LOOK) are PT only (04_learning.md line 189).
- HYPOTHESIS: 3 identical rounds feel repetitive within 60 s.
- VERIFIED strength: very safe, very well tested, good teaching of "wait for green and look".

3. Keep
- Light cycle and its word cards in 3 languages, the pair/companion holding hands, school bus and moto kinds, street life (birds, neighbor, TrafficLightLife), the car honking, star rating (1 to 3), the idle help and "never cross on red" safety invariant, the 16/32 bit Art rule.

4. Improve
- RECOMMENDATION: make the crossing an active walk: the child steers the pair left/right on the zebra and decides the moment; the green no longer guarantees an empty street.
- RECOMMENDATION: make "look" informative: the arrow tap reveals cars coming from that side (they are blurred or hidden otherwise).
- RECOMMENDATION: add coins on the zebra stripes, a stray ball/pet/bike rolling in, a late car that rushes the yellow (it stops in time, visual only).

5. Remove
- RECOMMENDATION: the auto-walk with zero input (CROSSING state of 3.2 s run by stateTime, TrafficLightRules.java:~190).
- RECOMMENDATION: counting cars as a separate tap game in the top band (it competes with the main action); fold it into scanning (see 6).
- NEEDS USER DECISION: remove the 3-round structure in favor of 1 long crossing with 3 streets.

6. New gameplay proposal (RECOMMENDATION, "TRAVESSIA ATENTA")
- Main mechanic: the street is a timing lane puzzle. 3 streets in a row. In each: (a) the child taps the eye arrows to scan; scanning highlights arriving cars with a big arrow and a number of seconds (eyes only reveal, a hidden car honks late); (b) when it is green the child holds/drags to walk the pair along the zebra and may stop or step back on the median island to avoid a ball/bike/runaway shopping cart (cartoon, generic) that crosses; (c) collect 3 coins/stars on the zebra.
- Goal: reach the school gate across 3 streets, collecting stars; 3 stars = no early step on red.
- Gentle fail: stepping out on red or into a moving obstacle = pair steps back to the curb with a short wobble, a car honk "BI BI", lose 1 star (never coins below 0), no restart; the companion shows after 2 mistakes (existing help). Zebra remains physically safe: cars always stop before it (invariant kept).
- Duration: 70 to 90 s (about 25 s per street).
- Surprise events: ambulance light with siren (all cars pull aside, bonus tap to wave), school bus that opens its stop sign, a dog on a leash.

7. EN/ES learning integration (RECOMMENDATION)
- Commands on the buttons: WAIT/ESPERA, LOOK/MIRA, GO/VAMOS, STOP/ALTO in EN+ES voice at the exact moment (a sign on the arrows and VAI). PT stays for the banner.
- Numbers counted in EN/ES for seconds on the walking timer and cars (ONE/UNO ...).
- Traffic signs as scenery: STOP, SCHOOL/ESCUELA, BUS/AUTOBÚS, CROSSWALK/PASO DE PEATONES. Colors already exist; keep.
- Never a blocking quiz.

8. Technical changes (RECOMMENDATION)
- TrafficLightRules.java: add a walkable position (x on zebra), obstacle list, visibility flag from look; keep light cycle. About 150 lines new.
- TrafficLightTraffic.java: reveal/hidden cars and runaway obstacle spawn (226 lines, +80).
- TrafficLightStage.java and TrafficLightStageView.java/Art: drag control, coins, number/word labels (+150 lines).
- TrafficLightStage: remove or integrate CarCounter use.
- Size: M. Risks: the "zebraClear" safety invariant must be preserved (test at 200 seeds); drag vs the three-zone tap layout (05_controls: any lift calls onUp); keep Art 16/32 bit branches (TrafficLightArtTest).

9. Tests to add (tests/TrafficLightStageTest.java + TrafficLightRulesTest.java)
- No car ever overlaps the zebra while the pair is on it (keep, extended with obstacle spawns).
- Looking left reveals only left-lane cars with seconds; unscanned cars are still safe (fairness).
- Stepping on red = back to curb, star lost, never a failure, no negative coins.
- An obstacle that crosses can always be avoided: a bot that waits 1 s finishes.
- Idle child finishes under MAX_IDLE through the companion help (existing, adapt).
- Per-round words spoken in EN and ES once; numbers EN/ES.
- Works at viewW 240/320/420 (StageKit.contract).

Recommendation: ADAPT (keep rules, lights, safety and art; add an active walk and scan). Cost: M (about 3 days).

---------------------------------------------------------------------
## 3. DiveStage (Stages.DIVE = 13, chapter 3 second stage; shark boss + harpoon wanted)

1. How it works today (VERIFIED)
- Flappy swim: each tap = one stroke up (stroke() DiveStage.java:180-184, onDown :187-193), hold = repeated stroke every 0.55 s (:247-252), the diver sinks at SINK 55 capped at MAX_SINK 28 (:23, :264). Forward speed is automatic, BASE 25 px/s, LENGTH 2100 px, so about 80 to 85 s (:19-20, speed :290-297).
- Items: fish schools that part around the boy (school :419-431), ring bubbles +1, starfish/seahorse +1, clam +2, chest +5 (:370-378), turtle ride 5 s of 2.1x speed (:348-369), streams and currents push (:257-262). Hazards: jellyfish -1 and bounce (:335-347), octopus ink -1 (:318-334), the surface bump -1 (:278-287). Ship and chest near the end (:171-174).
- The shark is only a whale shark crossing the background: sharkT/sharkX (:441-456) with a word card SHARK/TIBURÓN. No collision, no attack, no player attack (VERIFIED).
- No harpoon, no enemies chase, no boss, no ending event except reaching GOAL then finish() (:240-243). The idle autopilot floats at y 84 (:253-256).
- Screenshot: 2 side-view divers with a long diagonal object (likely an air hose or tank pipe, HYPOTHESIS), school of fish, reef, sand.
- Words: FISH, OCTOPUS, TURTLE, STARFISH, JELLYFISH, SEAHORSE, TREASURE, SHARK with EN+ES voice (wordOf :481-500).

2. Problem
- PROVEN PROBLEM: no combat, no boss, no ending, no goal beyond "swim until the x counter ends". The owner asks for shark fight, harpoon, fish enemies, treasure (6.3). None of these exist except the treasure chest.
- PROVEN PROBLEM: only one verb (stroke); sinking and one-button flappy control is also the only mechanic of the BoatStage (same chapter 3 stage 1, so the chapter has two flappy stages in a row, 01_inventory chapter table: BOAT then DIVE). HYPOTHESIS that this repetition hurts, needs playtest.
- PROVEN PROBLEM: hazards cost coins silently (jelly/octopus/bump) without agency; the diver animation has fixed arm and kick sine only (06_animation.md line 28, 66).
- VERIFIED strength: calm, readable, colorful, safe; ring paths and treasure ship are good seeds for the boss arena.

3. Keep
- Reef scenery, parallax, fish schools, turtle ride, chest/clam/rings/starfish, current/stream mechanics, EN/ES word cards, the companions following the boy (compY :458-461), the sunken ship near the end as the boss arena, idle autopilot.

4. Improve
- RECOMMENDATION: add a vertical drag/hold control (hold = swim up, release = sink, keeps one-finger rule) so aiming is possible. Keep tap stroke as is for small children.
- RECOMMENDATION: jellyfish become shootable obstacles (stun bubble pops) and octopus ink becomes a dodgeable shot, so hazards are active.
- RECOMMENDATION: diver stroke animation and a visible harpoon (arm rig, 06_animation Phase 2).

5. Remove
- RECOMMENDATION: the surface bump coin penalty (bump() :278-287) for a soft invisible ceiling.
- RECOMMENDATION: the pure whale shark background only (or keep it as ambience, but the boss shark must be a different, clearly friendly-cartoon design).

6. New gameplay proposal (RECOMMENDATION, "O TUBARÃO DO TESOURO")
- Structure (about 100 to 120 s): Act 1 reef (45 s, current stage, shorten to 900 px): swim, collect, shoot small enemies. Act 2 the sunken ship (30 s): spiny fish/sword fish ("peixe-espada") charge in telegraphed lines, dodge or shoot. Act 3 the shark boss (35 s) in the ship arena. Treasure chest opens at the end.
- Main mechanic: move (hold = up, release = sink) plus a big HARPOON button bottom right (cooldown 0.5 s, reuse PopShooter/cooldown pattern, 1 shot line forward, rope retracts, bubble effect). The harpoon fires a rubber/foam-tip bubble net "harpoon" in the visuals: cartoon, no wounds. Enemies that are hit get "dizzy" (stars over the head) and float away; never any blood or death.
- Boss shark: 3 phases with telegraph. Phase A: charges across, a warning arrow 1 s before (dodge up/down). Phase B: sends 3 small fish minions in a row (shoot them). Phase C: opens the mouth and shows a glowing weak spot for 2 s after a charge: harpoon hits count. 3 hits = "dizzy" and the shark swims off, gives the treasure map, chest opens (+10 coins, stars by hits taken).
- Gentle fail: a hit costs 1 heart of 3 hearts (reuse LivesRules, blink 1.5 s) and pushes the diver back; losing all 3 hearts = a bubble lifts the diver back to the start of the phase with hearts refilled (no coin loss) and the companion helps with a free shot; after 2 refills the shark hits are slower. Never a game over. Idle child: autopilot dodges slowly; the boss "gets tired" and gives up after 60 s idle (finish by itself under MAX_IDLE).
- Collect: pearls, treasure items (crown, gem, old map), they are decoration "collections" counted in the HUD.

7. EN/ES learning integration (RECOMMENDATION)
- Ocean words already used (FISH, OCTOPUS, TURTLE...) plus SHARK/TIBURÓN, SWORDFISH/PEZ ESPADA, HARPOON/ARPÓN, CRAB, WHALE, TREASURE/TESORO, SHELL/CONCHA, DEEP/PROFUNDO.
- Action verbs on the HUD at the moment of use (UP/ARRIBA, DOWN/ABAJO, SHOOT/DISPARA, DODGE/ESQUIVA) said in EN and ES; the boss weak spot shows a picture and an EN word and the shot says it back.
- Phase B bonus: shoot the minion that matches the spoken word (PopTargetRules pattern, wrong target is harmless). Always optional.

8. Technical changes (RECOMMENDATION)
- New pure classes: DiveBossRules.java (phases, telegraph, hits), DiveEnemies.java (swordfish, minions, jelly shooting), DiveHarpoon.java (shot, cooldown, collision, can reuse PopShooter if generalized, otherwise its own 80 lines). Edit DiveStage.java (glue, split build/update; 518 lines will grow, so extract), DiveStageView.java and DiveArt.java (shark art, harpoon, hearts HUD via LivesRules). Size: L (about 5 to 7 days).
- Risks: one-finger tap-anywhere conflicts with a fire button (05_controls item 15 "tap anywhere + overlay"), so the control scheme needs the right-side button zone and a hold-to-swim left side; DiveStageTest uses a bot with taps (311 lines) must be rewritten; 32-bit art twins avoided by using Pix shapes (as TargetArt does); keep the chapter 3 flow tests (ChapterTest, MapFlowTest).
- Artwork must stay friendly: round teeth-less cartoon shark with sparkly eyes, no blood, cartoon impact star; the diver wears a full swimsuit/shirt (boys never shirtless).

9. Tests to add (tests/DiveStageTest.java, DiveBossRulesTest.java, DiveHarpoonTest.java)
- Harpoon cooldown, range, hit detection, retract; wrong target harmless.
- Boss phases advance only on valid weak-spot hits; telegraph lasts at least 0.9 s before a charge (fairness); every charge can be dodged (lane vs diver y).
- Hearts: 3 hits triggers refill and phase reset, never a restart of the stage; coins never negative.
- Idle child still finishes under MAX_IDLE (boss gives up); bot that plays finishes faster.
- No spawn overlaps the player at start; seeded variety; contract at 240/320/420.
- Word events: SHARK/HARPOON said EN+ES exactly once.

Recommendation: REPLACE the second half (keep reef Act 1). Cost: L.

---------------------------------------------------------------------
## 4. BridgeStage (Stages.BRIDGE = 10, chapter 2 second stage)

1. How it works today (VERIFIED)
- Auto-walk right at 21 px/s (WALK :20), one tap = jump (jump :249-259, onDown :196-209, JUMP_V 150, air speed 56, GRAVITY 420). Bridge is 200 planks of 8 px (BridgeStage.java:16-18), about 76 s of walking.
- Planks: SOLID, GAP (missing), CRACKED (shakes within 52 px, drops when stepped on) (build :116-134, shaking :412). Gap width 1 to 3 planks by difficulty (maxGap :120), cracked width 1 to 2. Hazards are static, placed once with random spacing (:128).
- Fall: the boy tumbles (tumble :338-350), drops 46 px (WATER_DROP), splash costs 1 or 2 coins (splash :352-364 cost :355), a fish or turtle carries him to the next 2 solid planks, 1.3 s blink (startRide :366-388, ride :390-409). Cost in time: about 0.7 + 1.4 + extra seconds per fall (HYPOTHESIS about 3 to 4 s, computed from rideDur :373).
- Coins hang above hazards (addCoins :136-145), fish leap with a coin at the apex, gulls drop feathers for +2 (nature :423-484, collect :508-530), crabs on posts only decorate. Sway of deck by difficulty (:167-170) is visual only. Companion hops automatically (compLift :173-187).
- Tapping a fish/gull collects it and still jumps if a hazard is near (onDown :200-207), BridgeTaps.
- Screenshot: low flat bridge close to the sand, crab and coin ring, a WORD card BRIDGE/PUENTE.

2. Problem
- PROVEN PROBLEM: the entire game is "tap before the gap". Hazards are static and identical in kind; there is no moving plank, no timing, no choice, no collect route, no obstacle that appears suddenly (owner list 6.4). Auto-walk at 21 px/s with jump at 56 px/s gives long dead time between hazards (spacing 6 to 10 planks plus up to 5, about 50 to 120 px, i.e. 3 to 6 s).
- PROVEN PROBLEM: balance is not a mechanic: sway is only drawn (sway() used by the view), the jump is a single fixed arc, so "different jump distances" do not exist.
- PROVEN PROBLEM: cost of a fall is -1 to -2 coins and the animal ride; the owner calls it "not interesting". VERIFIED that the penalty is already mild, so the problem is the lack of a challenge, not excessive punishment. In the screenshot the water is far below the bridge and the bridge is nearly a flat strip (hypothesis: visually low stakes).
- HYPOTHESIS: 76 s of the same single tap with 3 to 6 s dead time is the most passive stage in chapter 2.

3. Keep
- Side view bridge with sea, the companion hop, the rescue animal (fish or turtle ride: a gentle, funny fail), gull feather and fish leap bonuses, word cards BRIDGE/FISH/BIRD/WATER/TURTLE/CRAB EN+ES (word :541-550), the beach finish with palm trees, idle hint.

4. Improve
- RECOMMENDATION: variable jump (hold = higher/longer, release = short), so distances matter; two speeds (hold right half to run faster).
- RECOMMENDATION: coin trails that create a risk/reward line (high jump arc coins vs low).
- RECOMMENDATION: visible telegraph of planks (shake, glow) a moment before they drop.

5. Remove
- RECOMMENDATION: the long dead stretches (shorten spacing and bridge to 140 planks or add content).
- RECOMMENDATION: the random coin penalty on falling (:355). Replace with "lose the coins you were carrying in the air only" or no loss at all and a fewer-stars rating.
- NEEDS USER DECISION: keep falling into the sea as a visible, funny part (the owner says it may stay).

6. New gameplay proposal (RECOMMENDATION, "PONTE MALUCA")
- Main mechanic: platformer segments. Hold-to-run right half, tap = jump (hold to jump higher). Plank types: (a) moving planks that slide up/down on ropes, (b) planks that flip or tilt on a rhythm (tilt shown 0.8 s before), (c) swinging barrel/log hanging from a rope across the path, (d) breaking planks that fall after a short step (cracked now), (e) a gap with a floating barrel platform to hop, (f) birds or waves splashing that push back softly.
- Segments: 3 sections of 25 s each with a checkpoint flag between them (CheckpointRules exists), the last has a short "wobble balance" part (tilt arrows nudge, tap left/right half to lean) and a goal chest on the beach.
- Goal: reach the beach with the stars: collect 5 shells/stars hidden above the risky paths, 3 stars at the end.
- Gentle fail: falling in the sea = splash, the animal friend carries the boy back to the last checkpoint flag (or the nearest solid plank), no more than 1 coin lost (or none), 1 s blink; the 3rd fall in the same section makes that section's hazards slower and widens plank width by 25 percent (assist). Never a restart.
- Duration: 80 to 100 s.
- Idle child: boy walks and a bubble/helper fish bridges gaps after 10 s idle (planks stop moving), finishing under MAX_IDLE.

7. EN/ES learning integration (RECOMMENDATION)
- Keep nature words. Add verbs and prepositions: JUMP/SALTA, UP/ARRIBA, DOWN/ABAJO, LEFT/RIGHT, FAST/SLOW, ROPE/CUERDA, PLANK/TABLA, GAP/HUECO shown on a hanging sign right before the hazard.
- Shells carry letters or words (A to Z or word icons) that are said in EN/ES on pickup; the final chest spells the words found (non-blocking).

8. Technical changes (RECOMMENDATION)
- New BridgePlankRules.java (pure: plank kinds, motion function y(t,i), tilt schedule, fairness check), BridgeSections.java (layout + checkpoints). Edit BridgeStage.java (551 lines: replace build and walk/fall logic; reuse standable()), BridgeStageView.java/BridgeArt.java (moving planks, ropes, barrels via Pix shapes), BridgeTaps.java untouched. Size: M to L.
- Risks: collision against moving plank needs a swept check at 60 Hz; jump hold vs the tap-anywhere critter collection (BridgeTaps) conflicts: critter tap logic must move to dedicated top band or be dropped; BridgeStageTest (311 lines) uses plank indexes and will need rewriting; sway() currently visual only.

9. Tests to add (tests/BridgeStageTest.java + BridgePlankRulesTest.java)
- Every generated section is passable: a reference bot with the maximum jump reaches the end for 300 seeds (no impossible gap; max gap <= jump length minus margin).
- Moving plank y(t) always provides a stand window of at least 0.8 s per cycle.
- Falling returns to the last checkpoint, loses at most 1 coin, never negative; third fall triggers the assist.
- Variable jump: hold longer gives a longer arc up to cap.
- Idle child finishes under MAX_IDLE; bot finishes faster.
- Coins reachable with a valid jump only (no unreachable coin).
- Contract at 240/320/420 and word events once.

Recommendation: REPLACE the gameplay (keep scenery, rescue animals, words). Cost: M to L (about 4 days).

---------------------------------------------------------------------
## Summary table (RECOMMENDATION)

| Stage | Verdict | Size | Main reason |
|---|---|---|---|
| Taxi | replace driving mechanic (lanes + obstacles + boost), keep passenger/words | M to L | no steering or hit risk (TaxiStage.java:465-484, 599-616) |
| Traffic light | adapt (active walk, scan reveals cars) | M | crossing is auto walk 3.2 s, look is just flags |
| Dive | replace second half with shark boss + harpoon, keep reef | L | no combat or ending (DiveStage.java:441-456) |
| Bridge | replace gameplay with moving/tilting planks + checkpoints | M to L | static hazards, one tap only (BridgeStage.java:116-134) |

Suggested order by value over cost: Bridge, Traffic (both M), Taxi, Dive (L, depends on harpoon/lives generalization). Dive and Taxi both benefit from a shared controls fix for multi-touch (05_controls items 13/15). NEEDS USER DECISION: whether stage count (chapter 3 has BOAT then DIVE, both flappy) should be reduced by merging Boat into the Dive act 1.
