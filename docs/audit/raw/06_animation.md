# Task 6: Animation audit (people, arms, expressions, moto)

Paths are relative to the G12k repo. J = android/app/src/main/java/com/g12k/papai. Every claim is VERIFIED (read in code) unless marked HYPOTHESIS. Screenshots (dist/preview/render/32_bonus_0.png, 32_drive_3.png) were only used to confirm the look; 32_drive_3 shows the car, not the moto, so moto look is judged from code.

## (a) How a person is represented

There are THREE parallel representations of the same people. They do not share a skeleton.

### 1. Pre rendered pixel sprites (main run, most stages, map)
- Built by tools/gen_assets.py as ASCII row art: a TOP block (head + torso + arms, rows) glued to a LEGS block: `frame(top, legs)` = `sprite(top + legs)` (gen_assets.py:1292), `psprite(top + legs[i], ...)` for family (gen_assets.py:1266-1272).
- Frames per person: exactly 3: `<name>_0`, `<name>_1` (two leg frames) and `<name>_jump` (gen_assets.py:1268-1270). Jump falls back to legs[0] when a person has no jump legs (vovo_b, tia, pedro, bia: gen_assets.py:1080-1100 `None`). Boy: `kid_0`, `kid_1`, `kid_jump` (gen_assets.py:1362-1370, KID_LEGS 2 frames + KID_JUMP_LEGS).
- Extras: `kid_tank_0/1`, `pedro_tank_0/1` (shirt swing prank, gen_assets.py:1273-1276); `pedro_skate_0..2` (tools/skate_art.py:352); zombie/dog/cat/etc 2 frames each.
- The TOP block is IDENTICAL in frame 0, 1 and jump. Only the leg rows change. Proof: `out[f"{name}_{i}"] = psprite(top + legs[i], ...)` (gen_assets.py:1268-1269). Arms are the `KAK` columns of the torso rows (e.g. DAD_TOP rows 18-19, gen_assets.py:118-119) and never move. This is the root cause of the owner's complaint. VERIFIED.
- 32 bit: every sprite has a `_hd` (2x) and `_hd4` (4x) twin. People twins are `stylize(sprites[name])` of the 16 bit sprite (tools/hd_art.py:693-697, CHARACTER_NAMES hd_art.py:668-672), so they inherit the static arms. Twins are swapped at draw time by HdCanvas (HdCanvas.java:12-16, Renderer.java:173-176). Tests force the 2x footprint to match (tools/test_hd_art.py:36-45), so a twin cannot deviate from the 16 bit pose. 526 files in res/drawable-nodpi, 174 `_hd4`.
- Sizes: boy 12x20, adults 16x32 (KID_TOP 15 rows + 5 legs; DAD_TOP 23 + 9).
- Loaded in Renderer.java:52-54 (boy), :82-92 (`comp[8][3]`), :93-96 (tank). Public handles via Pix (`kid0, kid1, kidJump, comp`; Pix.java:25-36).

### 2. Vector "parts" figures (routine/bonus screens, 32 bit family line, picker cards)
- `BoyArt.figure(...)` (BoyArt.java:245) and `FamilyArt.figure(...)` (FamilyArt.java:197) draw legs, shorts, torso, arms, head with Pix shapes (circle/line/roundBox). Not bitmaps.
- Rig data: `BoyArt.Look` (BoyArt.java:30-37): `hair, mouth, eyes, outfit, pajama, backpack, lookX, lookY, armL, armR, legL, legR, reachL[], reachR[]`. `FamilyArt.Pose` (FamilyArt.java:20-23): `legL, legR, armL, armR, reachL, reachR` and a per person `Style` (FamilyArt.java:26-37, STYLES table :41-100).
- Arm math: shoulder at fixed offset, one straight segment, angle `armL/armR` from 0 (down) upward, hand at `sx + s*sin(a)*22u`, `sy + cos(a)*22u` (BoyArt.java:~300-310, FamilyArt.java:247-262). `reach` = hand goes to a point, arm stretches up to 34u. No elbow, no forearm, no shoulder motion. Single `limb()` line with outline (BoyArt.java:57-64).
- No torso lean, no hip/shoulder rotation, no head tilt parameter. The head is drawn at a fixed point above the torso (BoyArt.java:`head(c, px, cx, headY, r, lk, time)` at end of figure). VERIFIED (no such field in Look/Pose).
- Faces (BoyArt.head, :102-125): eyes AUTO/HAPPY/CLOSED, `lookX/lookY` pupils, mouth SMILE/OPEN/GIGGLE/YAWN/SLEEP/NONE/OH (BoyArt.java:21-24), brows are fixed and only rise a little for YAWN/OH (BoyArt.java:~150). No sad, angry, scared, worried, concentrating, pain, tongue out. Sad is faked in BottleStageView by painting pixels on the sprite (BottleStageView.java:112-119).
- FamilyArt faces: ONE fixed mouth per person (`openMouth` flag in Style, FamilyArt.java:33, :424) and the only eye state is Blink (FamilyArt.java:405-420). Family members have NO expressions at all in the vector rig. The boy expressions are passed through BoyArt.head only for the boy (and in card lines: Renderer.java:1210-1218 builds a BoyArt.Look for the boy only).
- Same code runs in 16 and 32 bit: `Pix.smooth(c)` only toggles anti alias for `HdCanvas` (Pix.java:51-53). So in 16 bit the vector figure is drawn with hard edges, in 32 bit smooth. Used in 16 bit bonus screens and 32 bit family line; the 16 bit family line uses sprites (Renderer.java:741-770 vs 741-743).

### 3. Small per stage procedural figures (rect/ball shapes, a few pixels)
- DiveArt.diver (DiveArt.java:~38-120): side swimmer, rect arm, no stroke animation, kick = sine on one leg offset; lean tilts head/feet only.
- MoonArt.astronaut (MoonArt.java:38-70): 3 frames (stand, 2 walk, air). Arm swings by 1-2 px, air raises arms.
- Hand overlays on sprites: SpaceStageView.person draws a sprite plus a waving line arm (SpaceStageView.java:211-217), BoatArt.family does the same (BoatArt.java:44-62), CityRideArt.waver draws two skin balls (CityRideArt.java:324-331). These are the only places an "extra arm layer" already exists on top of a sprite.
- CityRideArt (bike/trike/motorbike) uses a HYBRID: crop of the sprite as torso (`torso(px, c, bitmap, hipX, hipY, 0.6f)`) + drawn `leg()`, `arm()` lines + drawn `helmet()` (CityRideArt.java:60-72, :215-240). This is the closest thing to a mixed rig in the codebase.

### Blink and per person Look
- `Blink.closed(time, who)`: 10 slots (who 0..8, boy = slot 9), 4.2 s cycle, 0.42 s slot, 0.12 s blink (Blink.java:7-22). Used by BoyArt.eyes and FamilyArt.eyes only. Sprites have no blink at all: eyes are static pixels (gen_assets TOP rows `E/e`, e.g. DAD_TOP row 5-6 `K` eye pixel).
- Per person "Look" for sprites = palette dict in `PEOPLE` (gen_assets.py:1080-1103). For vector: `FamilyArt.Style` per `Game.C_*` (hair style, outfit detail, glasses, cape, hem...).

### Animation inventory per person
| Animation | Boy | Family (7 + trio) | Evidence |
|---|---|---|---|
| idle | static sprite or vector with sway `0.3+sin` arms (bonuses) | static sprite; 32 bit line: hop + hand swing | Renderer.java:744-770, FamilyArt.java:144-195 |
| walk | 2 leg frames (sprite) / `legL,legR` sine (vector) | same | Renderer.java:863, FamilyArt.walk :107-111 |
| run | same 2 frames at higher rate (frame = `time*10`) | same | Renderer.java:835, 863-866 |
| jump | `kid_jump` (legs spread, arms unchanged) | `<name>_jump` or leg 0 fallback | gen_assets.py:1270 |
| ride | whole sprite pasted on a vehicle, leaned as a block (rotate/translate) | same | TaxiArt.java:461-463, FarmRideStageView.java:230-265 |
| sleep | vector, closed eyes, MOUTH_SLEEP (boy only) | none | BedBonusView.java:312-330, SleepBonusView.java:179-235 |
| wake | vector: stretch arms 0.25 to 2.9 rad, yawn mouth (boy only) | none | WakeBonusView.java:121-186 |
| eat | boy: chew mouth alternation, MOUTH_OH; family seated: arms cheer only | MealBonusView.java:198-252 |
| dress | boy: held item lookX, reach arms | none | DressBonusView.java:63-99 |
| brush teeth | close up face only, arms not shown | none | TeethBonusView.java:221-231 (own eye drawing), screenshot 32_bonus_0.png |
| shower | boy: arms 0.9 wet, reach to soap | none | ShowerBonusView.java:26-52 |
| hair | boy | none | HairBonusView.java:26-32 |
| feed pets | boy reach to bag and dog | none | FeedPetsBonusView.java:358-394 |
| idle show on map | whole sprite transform: rotate, scale, flip (somersault, spin, dance, wave, stretch, look around, foot tap, yawn) | same | MapView.java:188-201, IdleAnim.java |
| shirt swing prank | 2 sprites tank top, plus a drawn shirt | Pedro only | Renderer.java:866, 898-905 |

## (b) Owner list: exists / partial / missing, arms?

"Arms move" = arm angle or position changes with the animation.

| Item | Status | Arms move? | Evidence / comment |
|---|---|---|---|
| Walking | PARTIAL | NO in sprites; vector: arms sway only in bonus idle, not coupled to legs | Sprite top block identical in `_0/_1` (gen_assets.py:1268). Vector: `FamilyArt.walk` sets ONLY legs (FamilyArt.java:107-111). Arms stay 0.3 (FamilyArt.java:162). Arm counter swing with legs does not exist anywhere |
| Running | PARTIAL | NO | Same 2 frames, only faster (Renderer.java:835). No lean forward, no arm pump |
| Jumping | PARTIAL | NO in sprites (arms down in jump); vector yes: `hop` raises arms 2.2 rad (FamilyArt.java:114-119) | Squash/stretch only as a bitmap scale (Renderer.java:855-862). No anticipation (crouch) frame, no landing frame |
| Falling | PARTIAL | NO | Reuses kid_jump or rotated sprite (grandpa: `c.rotate(14,...)` Renderer.java:880-884; Bridge FALLING uses kidJump BridgeStageView.java:187-188). No fall pose |
| Swimming | PARTIAL | YES but weak: near arm is a fixed rect, no stroke cycle (DiveArt.java:~108-114); kick = sine | Boat: not swimming, heads only (BoatArt.java:44) |
| Driving | PARTIAL | NO | Taxi: sprite pasted at `cx + lean` (TaxiArt.java:461-463); the steering wheel is drawn in front but hands do not touch it (TaxiArt.java:~488). Drive (car): people not visible except heads in the window (screenshot 32_drive_3.png). Moto: arms baked in sprite (see d) |
| Using equipment | PARTIAL | NO | Monster stage: bubble blaster box drawn over the sprite at fixed place, the boy does not aim (MonsterStageView.java:125-137). Skate: pure sprite `pedro_skate_0..2` (skate_art.py:352) |
| Attacks | PARTIAL | NO | Boss: `throwAnim` draws a fruit sprite at x+f*9, the body does not move (BossStageView.java:142-146). Pop shooter / monster: shots from effects, not from the person |
| Interactions | PARTIAL | YES (vector only): `reachL/reachR` hands to items (BedBonusView.java:380, FeedPetsBonusView.java:384-392, ShowerBonusView.java:37), joined hands (FamilyArt.java:164-169). Sprites: a 2 px skin rect as "hand" (Renderer.java:848-852, TrafficLightStageView.java:~217) |
| Victory | PARTIAL | YES in bonuses: arms 2.5 rad plus sine (DressBonusView.java:73, WakeBonusView.java:185). In stages: sprite hop + star effects; no arms | Boy in stages: Renderer ending `kidRunning`... no victory pose |
| Failure | PARTIAL | NO | Dizzy stars above head (Renderer.java dizzy call at end of draw), sad pixel face in Bottle only (BottleStageView.java:112-119), grandpa holding back = rotate 14 deg (Renderer.java:880). No slump or head drop |
| Sleeping | EXISTS (boy only) | arms at 0.25 rest | BedBonusView.java:312-330, SleepBonusView.java:179-235 |
| Waking | EXISTS (boy only) | YES (stretch) | WakeBonusView.java:139-148 |
| Torso lean | MISSING | n/a | No lean field in Look/Pose. Only block level rotate of the whole sprite: bike() in DriveRenderer.java:1090-1092, TaxiArt rider `+ lean` is a horizontal shift (TaxiArt.java:462) |
| Head movement | MISSING (only eye `lookX/lookY` in vector boy) | n/a | BoyArt.java:34 |
| Facial expressions | PARTIAL: boy 7 mouths + 3 eye states; family 0 | n/a | BoyArt.java:21-24 vs FamilyArt.java:424 |
| Anticipation / follow through | MISSING | n/a | No frame or easing code for it: jump arcs are physics only (Game / Renderer.java:855-862), squash is a 3 value bitmap scale (sqX/sqY 1.15/0.82/0.92/1.1). Hair and cape sway exist only in the vector family (FamilyArt.java:546-548 cape sine) and `crownSpikes` sine (BoyArt.java:~175) |
| Motorbike, one bike, driver + passenger | MISSING (today two bikes) | see (d) | Drive.java:128-131 |

## (c) Where a person is drawn, per stage and bonus

| Place | Pose / animation used | Main limitation | Evidence |
|---|---|---|---|
| Main run (platform) | sprite `kid_0/1/jump`, companion `comp[who][0..2]` | arms frozen; hands held via 2 px rect | Renderer.java:826-905 |
| Title / pick / cards | 32 bit vector figure with walk + hop; 16 bit sprites | 16 bit and 32 bit look different in motion | Renderer.java:741-770, :1198-1220 |
| Map (walk + idle shows) | sprites, idle = rotate/scale/flip | idle shows are transforms, nothing articulated | MapView.java:171-224, IdleAnim.java |
| Drive (car, jeep, truck) | people only as heads in a window, sprite baked into `truck_rear` etc | no individual person animation | DriveRenderer (vehicle sprites), screenshot 32_drive_3.png |
| Drive moto | `moto_boy_*`, `moto_dad_*` baked sprite (rider inside) | 2 frames, only tire tread changes; lean = whole bitmap rotate | DriveRenderer.java:1062-1111, road_art.py:114-215 |
| Taxi | sprites seated, `lean` shifts X | no arms on wheel, no turning head | TaxiArt.java:461-505 |
| Boat | heads and shoulders sprites behind rail + one waving line arm | no body | BoatArt.java:44-62 |
| Dive | procedural diver, 1 frame + kick sine | arm fixed rect | DiveArt.java:38-120, DiveStageView.java:149-162 |
| Flight (plane, helicopter) | heads cropped in windows | only heads | FlightArt.java:208-236 |
| Space | busts in dome (13 rows); on ground a sprite + waving line arm | sprite upright | SpaceArt.java:33-40, :92-102; SpaceStageView.java:211-230 |
| Moon | procedural astronaut 3 frames | tiny, arms 1-2 px | MoonArt.java:38-70, :100-107 |
| Bottle (toddler) | boy sprite on cushion, sad face painted on pixels, companion sprite with squash and 3 frames | face edit hardcoded for sprite coordinates | BottleStageView.java:101-148 |
| Boss | pair of sprites, fruit sprite for throw | no throw motion | BossStageView.java:123-146 |
| Monsters | sprites + blaster box | boy does not aim | MonsterStageView.java:116-137 |
| Bridge | sprite, kidJump for falling and riding | single air pose | BridgeStageView.java:170-198 |
| Farm ride (cart/tractor) | sprites seated, hop = abs sine | no hold on, no reaction to bumps beyond `airborne` frame 2 | FarmRideStageView.java:230-262 |
| City ride (bike, trike, moto, monster truck, pickup) | HYBRID: sprite crop torso + drawn legs/arm/helmet; others sprite `peek` through windows | best rig in the game, but only for 4 vehicles and arms are 1 line | CityRideArt.java:46-72, :162-240, :245-310 |
| Traffic light | sprites, joined hand rect, flip for looking | turning head = mirror whole body | TrafficLightStageView.java:200-244 |
| Fine (police) | sprites | static | FineStageView.java:108-109 |
| Skate | boy/Bia sprites running + `pedro_skate_*` 3 frames | one pose per state | SkateView.java:170-200 |
| Bonuses wake/bed/sleep/meal/dress/shower/hair/feed/car puzzle | vector BoyArt (MealBonusView also FamilyArt) | richest animation, but boy only (family only in meal) and no torso/head motion | files listed in (a) |
| Teeth | close up face, own eye drawing, no body | duplicated face code (TeethBonusView.java:221) | screenshot 32_bonus_0.png |

## (d) The motorbike today and the change to one bike

Today (VERIFIED):
- Constants: `MOTO_RIDERS = {"BOY","DAD"}`, `MOTO_CONTROLLED = 0`, `MOTO_SPRITES = {moto_boy_0,1, moto_dad_0,1}` (Drive.java:128-131). `moto`, `motoTime`, `wheelie` state (Drive.java:293-297). Pickup `I_MOTO` (:47, :1550), `startMoto/endMoto` (:1897, :1913).
- Render: `motoRide` (DriveRenderer.java:1062-1077) draws two bikes: dad's `motoDad[fr]` at `mateX` (follows with 0.12 smoothing, side switches at +-40, offset 66 px) scale 1.65, then the boy's `motoBoy[fr]` scale 2.05 at `cx`. `bike(...)` (:1080-1111) draws shadow, dust, rotates the whole bitmap by `lean` (clamped +-24 deg, plus a 16 deg wobble on hit) and scales Y with `wheelie`, flames, tail light. The companion is ALWAYS drawn as "dad" (red helmet, blue jacket) whoever the companion is (Mamae, Bia, trio...). VERIFIED: `motoDad` is a single sprite set (DriveRenderer.java:66, :131).
- Sprite art: `draw_moto_boy` (road_art.py:114-156) and `draw_moto_dad` (road_art.py:159-205) are written against a "pen" API so the same shapes produce the 16 bit sprite (`_PilPen`, road_art.py:208-227) and the 32 bit twin (`_HdPen`, hd_art.py:594-634). 2 frames each (only the tire tread changes: `range(30 + frame, 33, 2)`). The arms are 4x8 px rectangles (`d.rectangle([4, 12, 7, 19]...)`, road_art.py:140-141). There are no head, hand or lean differences between frames.
- A single bike with two riders ALREADY EXISTS: `moto(frame)` "Dad drives, the boy rides behind" (road_art.py:51-101), exported as `moto_0/moto_1` (road_art.py:496-497). It is now used only as the pickup icon (DriveRenderer.java:127-128, :931) and as the "player look-alike" guard in the test (tests/DriveTest.java:93). It has the wrong role (dad drives, boy behind) and static body.
- CityRide motorbike is a different implementation: one bike, companion in front, boy behind, drawn from crops (CityRideArt.java:215-240). Note this one has the roles reversed from what the owner wants.
- Tests that pin two bikes: tests/DriveTest.java:34 and :418-436 (`MOTO_RIDERS.length == 2`, boy steered, draw order dad then boy).

To switch to ONE bike, boy driving, companion on the back (design, HYPOTHESIS for effort numbers):
1. Drive.java: `MOTO_RIDERS` becomes `{"BOY","PASSENGER"}` or is removed; `MOTO_SPRITES` lists the new names. Gameplay (`moto`, `lane`, `wheelie`, `spinTime`, `jumpY`) needs NO change since the boy already is the controlled rider. Optionally expose `Drive.jumpY` and `Drive.speed` to drive the passenger reaction (they are already public fields used by DriveRenderer: `d.jumpY`, `d.speed`, `d.boostTime`). Effort S.
2. DriveRenderer.motoRide (:1062-1077): delete `mateX/mateSide/mateLean` logic (:67, :175, :1068-1074), draw one bike via `bike(...)` once with the combined sprite or with layers: bike body (back layer), passenger, driver, driver arms/hands on grips (front layer). `bike()` already does shadow/dust/flames/lean; reuse it. Passenger reaction (rise on jump, lean back on wheelie, hands tightening) needs per layer transforms inside the `c.save()/rotate` block of `bike()` (:1090-1092). Companion identity: pass `g.companion` and draw hair/skin/helmet color from a table (the DiveArt.HAIR/SKIN tables, DiveArt.java:15-18, already hold per person colors) instead of the single "dad" sprite. Effort M.
3. road_art.py: add `draw_moto_single(d, frame)` that composes bike + driver boy + passenger, using the existing pen API so it renders in 16 bit and 32 bit from the same shapes (hd_art.py:594-637 needs only a new name in `MOTO_NAMES` and a call). Replace `moto_boy/moto_dad` exports (road_art.py:499-500). For per companion variation either bake N sprites (8 people x 2 frames, 8 more twin files x3 sizes = about 48 files) or draw the passenger as a separate sprite layer (recommended: 1 passenger layer sprite per person, or vector). Keep the `moto_0/1` pickup icon or make it equal to the new single bike. Effort M (L if baked per person).
4. hd_art.py: `MOTO_NAMES` (:637), `vehicle_sprites` (:646-650) and the `_HdPen` stays as is. If the passenger is a separate layer it can be `FamilyArt.figure` style vector in 32 bit and a sprite in 16 bit. Effort S.
5. Tests: update tests/DriveTest.java:34, :418-436 and the player guard :93; regenerate assets via tools/gen_assets.py + gen_hd.py; test_apk_twins.py checks twin files exist (tools/test_apk_twins.py).

Rider animation that becomes possible once the driver is a layered figure (see (e)): hands on grips, torso lean into the curve (`lean` is already computed: DriveRenderer.java:1065-1067), head look into the curve, passenger swaying with a delay of ~0.1 s, lifting on `d.jumpY` > 0 and gripping the driver (arms to driver's waist), hair/scarf follow through.

## (e) Technical limits and alternatives

Limits of the current approach (VERIFIED):
- Arms are pixels inside the sprite: each pose must be redrawn by hand in ASCII (gen_assets.py:100-150) for 8 people x N poses, and the 2x/4x twins must match the silhouette (test_hd_art.py:36-45; MIN_COVER 0.85 / MAX_EXTRA 0.15). A new pose means 3 resolutions x 9 characters of art plus a test update.
- Direction is by mirror (`spriteFlipped`, Pix.java:218), so asymmetric props (watch, handbag) flip too.
- Anything else (lean, swing, squash) is a whole bitmap transform, so legs, head and arms always move together. Idle shows are these transforms (MapView.java:188-201).
- The vector rig (BoyArt/FamilyArt) is the only place with independent limbs, but it has 1 segment limbs, no torso/head rotation, no hands, no family expressions, is boy centric, and is side by side with the sprites rather than replacing them. Look and Pose duplicate the same fields (BoyArt.Look vs FamilyArt.Pose; FamilyArt copies fields into a Look at FamilyArt.java:177-186 and Renderer.java:1210-1218).
- Characters seen from the side vs from behind vs front all need separate art. Today the rig is front facing only (FamilyArt.figure is a front view). Side view is needed for run/swim/bike. The sprites are side view (face looks right).

### Option A: keep sprites, add separate arm layers (overlay arms) and extra frames
- How: split TOP into body (no arms) + arm sprites, or keep the sprite and draw an arm line over/under it with canvas rotate around the shoulder pixel (the existing pattern: SpaceStageView.java:211-217, BoatArt.java:55-60, CityRideArt.arm :69-72). Add 2-4 leg frames (walk 4 frame cycle) in gen_assets.
- Pros: smallest change, existing 8 people palette and hd twins keep working; arm swing opposite to legs becomes possible; works in both looks.
- Cons: arms must be hidden in the body sprite (needs "no arm" variants of all 9 characters x 3 sizes) or they double; arm layer art needs to match each outfit (sleeve color per person: `PEOPLE` palette `T`); still no torso lean or head tilt.
- Effort: S for a proof of concept on the boy (1 sprite + arms), M for all 9 characters in 16, 2x and 4x.
- 16 bit: arms as 2-3 px pixel strokes, rotation at 90 deg steps or hand drawn frames; rotating small bitmaps by arbitrary angle blurs in 16 bit (the draw path uses `setFilterBitmap(false)` Renderer.java:106-108, so rotation will look jagged; draw arms with `px.line` which is hard edged in 16 bit). 32 bit: smooth strokes (anti alias on `HdCanvas`), cheap.

### Option B: layered part rig drawn with canvas transforms (one skeleton for 16 and 32 bit)
- How: extend the existing vector figure into a real rig, using BoyArt/FamilyArt as base: parts = hips, torso, head, upper arm, forearm, hand, thigh, shin, foot, hair (as a back and front layer), each with a pivot; a pose = angles (+ lean, head tilt, expression id). Add a side view and back view variants (same part list, different geometry). Animations become keyframe tables (idle, walk, run, jump anticipation/air/land, fall, swim, ride, drive, hold on, throw, cheer, sad, sleep, wake) with easing and overshoot for anticipation and follow through. All stages call one `Person.draw(canvas, who, pose, facing)`. Unify Look/Pose and Style/Look (BoyArt.Look, FamilyArt.Pose). The CityRideArt hybrid and DiveArt diver would be replaced.
- Pros: arms/torso/head/face all independent; the same data drives 16 and 32 bit (Pix.smooth already switches AA: Pix.java:51-53, so the pixel look comes from hard edge shapes; add a `Pix.snap` for integer pivots to get clean pixel art); one moto driver and passenger for free; every person gets expressions; replaces a lot of per stage code; removes the need for hd twins of people (tests REQUIRED list shrinks).
- Cons: the 16 bit look currently is hand pixel art (outline 1 px, flat colors, 12x20 body); a vector rig scaled to 20-32 px high looks different unless drawn at a larger virtual size or snapped to pixels; risk of "not the same character" in 16 bit; each stage must be reworked (about 25 call sites: figure() 15 sites listed in (c), sprite sites in about 14 views); draws per frame grow (about 40 primitives per person vs 1 bitmap, trio plus boy plus moto fine for Android but should be benchmarked: HYPOTHESIS, no profiling data in repo); tests that assert sprite existence (REQUIRED in test_hd_art.py:20-29, DriveTest sprite checks) must be redone.
- Effort: L (about 3 to 5 weeks of work for a careful 9 character rig with side and back views, HYPOTHESIS).
- 16 bit: render the rig into a small offscreen bitmap at the sprite resolution (e.g. 16x32) with AA off and integer snapping, then blit with nearest neighbor: this keeps chunky pixel look and allows a cache by pose (key = pose quantized). 32 bit: draw at 2x/4x with AA straight to the HdCanvas.

### Option C: pre render extra frames from the rig (or by hand) and keep bitmap playback
- How: offline script (PIL, like gen_assets.py) with a small skeleton that renders N frames per animation (walk 6, run 6, jump 4: anticipation/up/down/land, fall 2, ride, cheer 4...) per person into the existing `_0, _1, _jump` naming scheme extended (`papai_walk_0..5`...), plus 2x/4x twins from the same script (as moto already does with the pen API: road_art.py:208, hd_art.py:594).
- Pros: runtime unchanged (bitmaps, cheap, identical 16 bit crispness); the pixel look is exact; good for the one bike, because rider+bike frames can be authored together; twin pipeline already exists.
- Cons: frame explosion (9 people x 6 poses x 3 sizes = 160+ files, apk size and `res` count already 526); each new animation needs an art pass; no runtime reaction (lean angle continuous, speed dependent arm swing); the passenger reaction to jumps depends on the combination boy x companion x pose, so pre rendering combinations multiplies by 8; hard to keep the test `MIN_COVER` constraints.
- Effort: M for walk/run/jump only (2 to 3 weeks of art per HYPOTHESIS), L if it covers all list items.
- 16 bit: exact pixel art. 32 bit: the same script at 2x/4x with anti alias, matches `_HdPen` idea.

## (f) Recommendation

Go with Option B (layered part rig), delivered incrementally, with Option A tricks as a bridge:
1. Phase 1 (S/M): add to the existing vector rig an elbow (2 segments), a `lean` and `headTilt` field and a brow/mouth expression set (sad, scared, determined) to BoyArt.Look and FamilyArt.Pose, unify them into one `Person`/`Pose` class (they share 90 percent of the fields: BoyArt.java:30-37 vs FamilyArt.java:20-23) and make FamilyArt use the same face code as BoyArt (FamilyArt faces have no expressions today, FamilyArt.java:424). Add a side view. Keyframe tables with easing for walk (arms opposite to legs), run (lean), jump (anticipation, air, landing squash), cheer, fail.
2. Phase 2 (M): replace the stage sprites with the rig in the stages where limbs matter most: main run, Drive moto, CityRide (replace the hybrid), Taxi/FarmRide (hands on wheel, reaction to bumps), Dive (stroke), Boss/Monsters (throw, aim). Keep sprites for heads in windows (Flight, Boat, Space dome) where nothing moves.
3. The single moto (d): build it as `draw_moto_single` for the bike body only (existing pen pipeline) and render driver and passenger as rig layers on top inside `DriveRenderer.bike()`, so lean, hands on grips, jump reaction and the companion's identity (hair, color) come from the same rig. This avoids baking 8 companions x frames.
4. 16 bit: render the rig through an integer snapped, AA off pass (optionally cached offscreen bitmap per quantized pose) so it keeps the pixel look; 32 bit uses the same code with AA on. Validate the 16 bit look with the existing render audit (tools/render_audit.py, dist/preview/render) on 3 characters before committing to all 9.
5. Quick win now (S, independent of the plan): add an overlay arm swing (opposite to the legs) to the sprite people in the main run using the existing `arm`/waving line pattern, to remove the "only legs move" feeling while the rig is built (HYPOTHESIS that it reads well at 12x20; needs a visual check).

Risks to track: 16 bit look fidelity; test suite expectations on sprite names/twins (test_hd_art.py REQUIRED, DriveTest.java:418-436); per frame cost with trio + boy on screen; the Look/Pose merge touches 10 bonus views.
