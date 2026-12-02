# TASK 5: Controls inventory (read-only audit)

Scope: touch input of the G12K Android game (`android/app/src/main/java/com/g12k/papai/`).
No code was edited, no build, no emulator, no git. Only this file was written.
Evidence labels: **VERIFIED** = read in the code at the cited lines. **HYPOTHESIS** = inference that needs a device test.

Source paths below are relative to `android/app/src/main/java/com/g12k/papai/` unless marked otherwise.

---

## 0. Unit conversion (used in every mm figure)

- Virtual pixel ("vpx") mapping: `GameView.java:86-87` sets `viewW = round(180 * w / h)`, clamped to 240..420. `GameView.java:153-154` maps touch `x * viewW / screenW`, `y * 180 / screenH`.
- On a 2400 x 1080 landscape screen: `viewW = round(180 * 2400 / 1080) = 400`, so **1 vpx = 6 screen px** (matches the brief).
- Assumed density for a "typical 6.1 inch 20:9" phone at 2400 x 1080: diagonal = sqrt(2400^2 + 1080^2) = 2632 px, 2632 / 6.1 in = **431 ppi**, so 1 px = 0.0589 mm and **1 vpx = 0.353 mm, 1 mm = 2.83 vpx**.
- Sensitivity to density: at 2340 x 1080 (422 ppi, a common 6.1 inch 19.5:9 panel) 1 vpx = 0.364 mm (about 3 percent larger). All mm figures below are for 431 ppi.
- Owner threshold used: 7 mm = **19.8 vpx**.
- Phone long side = 180 vpx = **63.5 mm** tall; 400 vpx = **141 mm** wide.

---

## (a) Touch pipeline

### a.1 Android to game thread
- `GameView.onTouchEvent` (`GameView.java:128-146`) runs on the UI thread and only queues events. It does not call the game directly:
  - `ACTION_DOWN`: pushes `RESET` (forgets fingers whose release was lost), then `DOWN` for pointer `getActionIndex()`.
  - `ACTION_POINTER_DOWN`: `DOWN` for the new pointer.
  - `ACTION_MOVE`: `MOVE` for **every** pointer in the event (`:139`).
  - `ACTION_UP` / `ACTION_POINTER_UP`: `UP` for that pointer only. One finger lifting leaves the others down (`:140-141`).
  - `ACTION_CANCEL`: `CANCEL`.
  - `BACK` comes from `GameView.back()` (`:148-150`).
- `push()` (`:152-170`) converts to virtual px and coalesces consecutive `MOVE`s per pointer id. Queue holds 64 events (`:36`); extra events are dropped silently (`:164`).
- `drainInput()` (`:172-195`) runs at the start of each game-loop tick on the `game` thread and calls `game.touchDown / touchMove / touchUp / touchCancel`, or `game.touch.clear()` for `RESET`. A `BACK` event calls `game.onBack()` (`:185-186`).
- Loop is fixed 60 Hz (`GameView.java:26`, `:203-211`), drawn at about 16 ms per frame.
- VERIFIED.

### a.2 TouchTracker (multi touch state)
- `TouchTracker.java`: up to `MAX = 10` pointers (`:8`), stores id, x, y and a down-order counter (`:10-15`).
- `primary()` (`:87-93`) = the finger that has been down **the longest** still on screen. Its doc says so explicitly.
- `latest()` = most recent finger. `countIn(rect)` counts fingers in a rect (`:105-108`). `downOnSide()` exists but is not used by Game (checked by grep).
- `down()` of a known id only moves it. `up()` removes it by swapping with the last slot.
- VERIFIED.

### a.3 Game dispatch (Game.java)
- `touchDown(id, x, y)` (`:1081-1084`): `touch.down`, then `onDown(x, y)` for **every** finger, not only the primary one.
- `touchMove(id, x, y)` (`:1087-1089`): `onMove` is called **only if `id == touch.primary()`**. Moves of a second finger never reach the screens.
- `touchUp(id, x, y)` (`:1095-1105`):
  - Last finger up: `onUp(x, y)` (`:1119-1124`): `bonuses.onUp`, `stage.onUp` (if in stage), then `onUp()` which clears `holding`, `backHeld` and map state.
  - Other fingers still down: only `bonuses.onUp` and `stage.onUp` run (`:1101-1103`). `holding` / `backHeld` are NOT cleared, except `backHeld` is dropped when no finger is left on the back rect (`:1104`).
- `touchCancel()` (`:1108-1111`): clears all fingers, then `onUp()`.
- `onDown(x, y)` (`:976-1078`) order of checks, for every finger:
  1. If the exit confirm is open (`exit.freezing()`): only the two confirm buttons act (`:977-983`).
  2. Exit chip (PLAY or MAP only) opens the confirm (`:984-987`).
  3. Mute rect toggles sound, in **every** mode (`:988-991`).
  4. Then by `mode`: TITLE, MAP, PICK, PLAY, DEV, END (`:992-1077`). Details in section (b).
- VERIFIED.

### a.4 How each kind of screen gets its events
| Screen kind | onDown | onMove | onUp | Source |
|---|---|---|---|---|
| RUN (on foot), PLAY/RUN | `Game.onDown` body (jump / back) | not used | `onUp()` only when last finger | Game.java:1043-1067, 1126-1131 |
| CLEAR card | `clearCard.tap()` | no | no | Game.java:1025-1027 |
| Bonus (`BonusFlow`) | `current.onDown` | `current.onMove` | `current.onUp` | BonusFlow.java:213-223 |
| Stage (`Stage`) | `stage.onDown` | `stage.onMove` (primary only) | `stage.onUp` (every finger) | Game.java:1033-1035; Stage.java:43-50 |
| Drive (TRUCK/PLANE/JEEP/FUSCA) | `drive.tapAt` then `drive.tap(side)` | not used | not used | Game.java:1037-1041 |
| MAP | `mapDown` | `onMove` retargets walker if `mapFollow` | `mapUp` | Game.java:1012-1014, 666-720, 1126-1128 |
| PICK | `start(i)` on card hit | no | no | Game.java:1015-1023 |
| TITLE | any tap opens the story (after chips) | no | no | Game.java:992-1011 |
| END | next chapter on button after 1 s | no | no | Game.java:1074-1076 |
- Stages and bonuses have no own hit testing of the global exit chip or mute: Game checks those first (`:984-991`). So the top right corner is dead for game input on every screen. VERIFIED.
- Stage and bonus handlers are abstract hooks with empty defaults: `Stage.java:43-50`, `Bonus.java:47-54`. VERIFIED.

### a.5 Multi touch support: summary
- Yes, up to 10 fingers are tracked (`TouchTracker.java:8`), and a second finger **is** delivered as a new `onDown` (`Game.java:1081-1083`). So a second finger in RUN triggers a jump (see section f).
- Moves are followed only for the primary finger (`Game.java:1088`). A child who holds the joystick with finger B while finger A (down first) rests somewhere loses all `onMove` for B. VERIFIED from code, device impact HYPOTHESIS.
- Any lift, even of a non-last finger, calls `stage.onUp` (`Game.java:1103`). Several stages clear their hold state on any `onUp` (see f.6). VERIFIED.
- Bonus screens and stages with drag keep the grab through `onMove`; a second finger cannot grab a second object (only the primary moves). VERIFIED.

### a.6 Safe area
- `GameView.onApplyWindowInsets` (`GameView.java:62-70`) reads `DisplayCutout` safe insets (SDK 28+) into `cutL` / `cutR`.
- `surfaceChanged` converts them to virtual px into `game.safeL` / `game.safeR` (`GameView.java:95-97`). Default 0 in `Game.java:93`.
- Used by: title chips (`hdRect`, `chapterRect`, `devRect`, Game.java:916-923, 303-305), mute (`muteRect`, Game.java:896), exit chip (`Exit.chipRect`, Exit.java:21, also PhotoCounterLayout.java:17), back arrow on RUN (`backRect`, Game.java:901), map layout (`MapLayout` arguments, Game.java:432-433).
- Drive uses it only for the safari photo button (`photoX() = 30 + game.safeL`, Drive.java:1436-1437). Checked by grep: the other stage and bonus rect code does not read `safeL` / `safeR` (only SkateView and Drive/DriveRenderer reference it).
- Consequence: stage and bonus content ignores the notch; the back arrow is only protected by `safeL`. VERIFIED by grep. A device with a left notch would still receive touches in the cutout area (`GameView` takes all touches): HYPOTHESIS.

---

## (b) Screen-by-screen inventory

Columns: **input** = what the child does; **hit rect** = the real rect used in code, virtual px, then mm on the assumed phone. "Whole screen" = no rect, any touch counts.

### b.1 Run on foot (RUA), the walk
Rules: the boy and dad walk forward automatically (`Game.java:1260` `speed = RUN` when grounded). The only forward input is none. Jump and back are the only inputs.

| Element | Input style | What it does | Hit rect (vpx) | mm | Evidence |
|---|---|---|---|---|---|
| Whole screen (default) | **tap** | jump; a longer press (up to HOLD_MAX 0.22 s) gives a higher jump; no hold-to-jump | whole screen; jump not allowed while `bumpTime > 0` or in intro | n/a | Game.java:1043-1067, 25 (HOLD_MAX) |
| Back arrow (bottom-left) | **hold** | walks back at 0.75 x RUN while held; only if `backAllowed()` | x = safeL+4 .. safeL+34, y = 153..178 (30 x 25) | 10.6 x 8.8 | Game.java:900-902, 1052-1055, 904-907, 1255-1256 |
| Exit chip (top right, left of sound) | **tap** | opens the exit confirm | x = viewW-safeR-48 .. -28, y = 3..23 (20 x 20) | 7.1 x 7.1 | Exit.java:19-22, Game.java:984 |
| Sound (mute) | **tap** | toggles mute | x = viewW-safeR-26 .. -3, y = 3..23 (23 x 20) | 8.1 x 7.1 | Game.java:895-897, 988 |
- Spacing: chip and mute are 2 vpx apart (0.7 mm).
- Whether hands overlap: a one-thumb game. The back arrow is at the bottom-left, the natural resting spot of a left thumb in landscape. A second finger on the screen jumps (see f.1).
- Accidental risks: any touch jumps; a stray tap while walking back jumps; a finger held on the back corner walks back and keeps walking until it lifts (`backHeld` stays until the finger leaves the rect, `Game.java:1104`).
- Crossing the road (`Cross`): while waiting at the curb (`Cross.WAIT` after 0.3 s), **any tap** presses the button (`Game.java:1056-1059`, `press()` at 1133-1137). No rect. VERIFIED.
- Pranks (stopped in front of a neighbour prank): **any tap** does it; right half picks the second icon for choice kinds (`Game.java:1048-1051`, `Pranks.java:148-151`). VERIFIED.
- Skate (the skateboard ride, inside RUN): **any tap**: grind if near a rail, tag a target ahead, else an ollie (`SkateRide.java:396-420`, `Game.java:1044-1046`). No hold. VERIFIED.
- Bike/moto/car ride is not in RUN; see b.5.

### b.2 Chapter map (MAP)
| Element | Input | What it does | Hit rect (vpx) | mm | Evidence |
|---|---|---|---|---|---|
| Level pad (node) | **tap** | tap on the pad the marker stands on = enter; tap elsewhere = hint hand | box = centre +/- 16 (32 x 32); drawn radius 12 (24 vpx) | box 11.3 square; drawn 8.5 | MapLayout.java:10, 133-136; Game.java:715-720 |
| Path | **drag / hold** | a finger on the path walks the marker to the nearest point; release on a pad = walk stops there | nearest point along path (no rect) | n/a | MapLayout.java:95-109; Game.java:682-686, 1126-1128 |
| Back arrow (bottom-left) | **hold** | walks marker back while held | x = safeL+4 .. +50, y = 140..176 (46 x 36) | 16.2 x 12.7 | MapLayout.java:139-141; Game.java:676-677 |
| Forward arrow (bottom-right) | **hold** | walks marker forward while held | x = viewW-safeR-50 .. -4, y = 140..176 (46 x 36) | 16.2 x 12.7 | MapLayout.java:144-146; Game.java:678-679 |
| ENTRAR (centre bottom) | **tap** | enters the pad the marker is on, when it is playable | x = 148..252, y = 146..174 (104 x 28) | 36.7 x 9.9 | MapLayout.java:149-150; Game.java:674-675 |
| Secret pad | **tap** (enter if ready), tap shows hand otherwise | enters a secret door or shows which arrow to hold | box = centre +/- 13 (26 x 26) | 9.2 square | MapLayout.java:12, 128-130; Game.java:680, 696-705 |
| Exit chip, sound | as b.1 | same | same | same | Game.java:984, 988 |
- Pad spacing: 2 rows; pads of the top row are spaced `(374-26)/(ceil(n/2)-1)` vpx (for example 87 vpx = 31 mm for 5 pads). Row 1 y=60 and row 2 y=112 (MapLayout.java:13). Pad hit boxes (32 vpx) never overlap the other row (52 vpx apart) and two pads in one row are far apart. VERIFIED arithmetic.
- Hands: bottom row arrows and ENTRAR are the thumb zone of both hands; the path is the top 2/3 of the screen. Both thumbs can use hold arrows at the same time (back AND forward) but `MapWalker` has one `press`: HYPOTHESIS that the second press just re-targets.
- Accidental risks: a finger that drifts along the path walks the marker (`mapFollow`). Arrow holds 1.4 mm from the screen edge (safeL+4) are easy to hit by accident.

### b.3 Title (TITLE) and pick (PICK)
| Element | Input | What it does | Hit rect (vpx) | mm | Evidence |
|---|---|---|---|---|---|
| Whole title screen | **tap** | opens the story (any tap not on a chip) | whole screen | n/a | Game.java:1009-1010 |
| HD switch (16 BITS / 32 BITS) | tap | toggles 32 bit look | x = safeL+4 .. +60, y = 4..22 (56 x 18) | 19.8 x 6.4 | Game.java:916-918, 994-998 |
| Phase chooser | tap | next unlocked phase | x = safeL+4 .. +60, y = 26..44 (56 x 18) | 19.8 x 6.4 | Game.java:921-923, 1004-1008 |
| DEV menu chip (dev build only) | tap | opens dev menu | x = safeL+4 .. +60, y = 48..66 (56 x 18) | 19.8 x 6.4 | Game.java:303-305, 999-1003 |
| Title button (drawn only) | none | any tap already starts the story; the drawn button is decorative | 100 x 28 at (viewW/2-50, 80) | 35.3 x 9.9 | Game.java:925-927 |
| Companion picker (PICK) | **tap** after 0.3 s | starts the walk with that companion | 9 cards, each 38 x 112 at y=40, pitch 40 vpx | 13.4 x 39.6 each; gap 2 vpx = 0.7 mm | Game.java:52, 874-878, 1015-1023 |
- Title: spacing between HD (ends y=22) and phase chooser (starts y=26) is 4 vpx = 1.4 mm.
- PICK: the 9 cards are one row of 360 vpx; a child can easily touch two cards at once (0.7 mm gaps). A tap before 0.3 s is ignored (`:1016`).

### b.4 Exit confirm (overlay in PLAY and MAP)
| Element | Input | What it does | Hit rect | mm | Evidence |
|---|---|---|---|---|---|
| CONTINUAR | tap | resume, 1 s grace | x = 108..192, y = 48..132 (84 x 84) | 29.7 square | Exit.java:14, 29-31, 66 |
| SAIR | tap | leave node to map, or map to title | x = 208..292, y = 48..132 (84 x 84) | 29.7 square | Exit.java:33-35, 67 |
- Gap between them: 16 vpx = 5.6 mm. Game is frozen while open (`Game.java:1143`).
- Other taps are swallowed (`Exit.java:64-69`). VERIFIED.

### b.5 Vehicle stages on the road (Drive, CityRide moto, Farm ride, Taxi)

**Drive (Drive.java; Game drive phase)**. Kinds `TRUCK=0, PLANE=1, JEEP=2, FUSCA=3` (Drive.java:16). Game starts them at Game.java:1685-1728.
- Input: **tap only**. Left half of the screen = one lane left, right half = one lane right; each tap is one lane change, 3 lanes (`Drive.java:1160-1167`, `Game.java:1040`). No hold, no drag (`Drive` has no `onMove`/`onUp`). The same rule applies to TRUCK, PLANE, JEEP and FUSCA (the same `tap`).
- Headlight bulb (TRUCK/FUSCA while the bulb is on): tap box centre (viewW/2, 46) +/- 30 = 60 x 60 vpx = **21.2 mm**. A bulb tap does not steer (`Drive.java:161, 1971-1979`).
- Photo (JEEP safari, only while `photoOpen()`): centre (30 + safeL, 140), tap radius 34 = 68 x 68 vpx = **24 mm** box; it takes priority over steering (`Drive.java:125, 1412-1414, 1436-1438, 1971-1973`).
- Tilt: none. Grep for `SensorManager` / `accelerometer` in the whole source returned no file. VERIFIED.
- Spacing: photo box and the left steer half overlap; the bulb is in the middle of the top third.
- Hands: one thumb is enough. A child may tap both halves with two thumbs (two lane changes). HYPOTHESIS for the feel.
- Accidental risks: a tap meant for the photo at the bottom-left, if the photo is not open, is a lane change; a tap in the middle near the bulb while it is off is a lane change (no protection).

**MOTO = CityRide MOTORBIKE (CityRideStage.java:14, 261-277)**
- Input: **hold on right half = gas (hold = accelerate); tap on left half = jump** (`onDown: tx >= viewW/2 ? hold = true : jump()`). Release clears hold. Same for BIKE, TRICYCLE, MONSTER_TRUCK, SUPER_PICKUP (the stage is one class; vehicle chosen at construction, `:148-150`).
- No rects. The whole half of the screen is the control.
- Spacing and hands: right thumb = gas, left thumb = jump. This is already a two-thumb layout (joystick-like on the right). VERIFIED.
- Accidental risks: `onMove` sets `hold = tx >= viewW/2` for the primary finger only (`:268-271`): a finger sliding across the midline releases the gas.

**FARM_RIDE (CARROÇA E TRATOR), FarmRideStage.java:255-299**
- Input: left half tap = jump; right half hold = gas; bell box = honk.
- Bell: x = viewW-46 .. viewW-4, y = 32..70 = 38 x 38 vpx = **13.4 mm square** (`:259-261`). A bell tap is checked before the half test (`:279-280`).
- The bell is in the right half, so a child on the gas with the same thumb can hit it: a gas thumb that drifts up 1-2 mm honks.
- `onUp` on any finger sets `hold = false` (`:296-298`): see f.6.

**TAXI (MOTORISTA DE TÁXI), TaxiStage.java:336-355**
- Input: right half hold = gas, left half tap = honk. No rects.
- `onUp` on any finger sets `hold = false` (`:352-354`): see f.6.
- Pick/drop is automatic from the speed and the zone (`:300-327`).

### b.6 Other stages (Stages.java, 16 kinds)
Stages list: `Stages.java:5-9` (kinds), `:15-35` (labels), `:41-61` (factory). All 16 kinds below.

| Stage (kind) | Input style | What each input does | Hit rect (vpx) | mm | Evidence |
|---|---|---|---|---|---|
| FLIGHT (AVIÃO) | **tap and hold** anywhere | tap flaps; holding keeps flapping; landing: tap lifts | whole screen | n/a | FlightStage.java:278-307, 651-653 |
| HELICOPTER | tap-hold anywhere (steer) + **FIRE** button | steer thumb flaps; FIRE shoots (aim: enemy first, then answer target) | FIRE x = viewW-48 .. viewW-8, y = 106..140 (40 x 34); touch box +6 each side = 52 x 46 | FIRE 14.1 x 12.0; touch 18.4 x 16.2 | FlightStage.java:61, 315-322; 280-288 |
| TAXI | **hold** right half (gas) / **tap** left half (honk) | see b.5 | none | n/a | TaxiStage.java:336-355 |
| BOTTLE (A MAMADEIRA) | **tap**, **hold** side quarters, **big round buttons**, **swipe down** | middle tap = jump; hold left quarter = walk left; hold right quarter = walk right; DOWN circle = drop; JUMP circle = jump (climb on ladder); swipe down = drop; ladder UP button = climb | DOWN circle centre (20, 150) r 17, touch r 21; JUMP circle (viewW-20, 150) r 17, touch r 21; UP at ladder (r 13, touch +/-19 box); walk zones x<viewW/4 and x>3viewW/4 | circle visual 12.0 mm diam.; touch 14.8 mm diam.; UP touch 13.4 mm box; walk zones 35 mm wide each side | BottleStage.java:33-34, 176-204, 232-291 |
| BOSS (O VILÃO) | **tap** (throw) / **hold** (walk) anywhere | tap throws a fruit at the boss; tap in left 35% / right 65% also steps; hold >= 0.25 s walks toward the touched side | whole screen | n/a | BossStage.java:25, 249-279 |
| FINE (MULTA: CAMINHONETE) | **tap** on beat targets; **tap** on police / tow vehicle (honk) | a tap inside a beat ring (radius 30) counts; tapping the police or tow honks | beat ring radius 30 (diam. 60 = 21.2 mm); police box x policeL..+POLICE_LEN, y BASE-32..BASE+6 (38 tall); tow box x towX-14..towX+TOW_LEN+2, y towY-36..towY+6 | ring 21.2 mm; police/tow boxes 13.4 mm tall | FineStage.java:169-195; FineBeats.java:13, 47-53 |
| FINE_FUSCA (MULTA: FUSQUINHA) | same as FINE | same | same | same | Stages.java:7; FineStage.java |
| FARM_RIDE (CARROÇA E TRATOR) | **hold** right, **tap** left, **tap** bell | see b.5 | bell 38 x 38 at top-right | 13.4 mm square | FarmRideStage.java:259-299 |
| CITY_RIDE (BICICLETA, MOTO, PICAPE) | **hold** right, **tap** left | see b.5 | none | n/a | CityRideStage.java:261-277 |
| BRIDGE (A PONTE) | **tap** anywhere | tap jumps; a tap on a fish (r 17) or gull (r 19) collects it; a hazard just ahead also gets a jump | whole screen; critters by radius 17 / 19 | fish 9.7 mm diam., gull 10.8 mm diam. | BridgeStage.java:197-209; BridgeTaps.java:11 |
| MONSTERS (CAÇA MONSTROS) | **tap** anywhere = shoot toward the tap | pickups near the tap are collected; monsters hit within radius 14 | pickup box +/-14 (28 x 28) | 9.9 mm square | MonsterStage.java:91-112 |
| BOAT (O BARCO) | **tap** anywhere = flap | each tap flaps; no hold effect | whole screen | n/a | BoatStage.java:239-257, 193-197 |
| DIVE (MERGULHO) | **tap** anywhere = stroke up | each tap is one stroke; holding only slows the sink | whole screen | n/a | DiveStage.java:9, 187-202, 247 |
| SPACE (NAVE ESPACIAL) | **drag / hold** (ship follows the finger), **tap** shoots | ship moves toward the finger in 2D (absolute position); 3 taps in 1 s = super shot | whole screen; ship clamped x 18..viewW-18, y 30..166 | n/a | SpaceStage.java:9, 20, 137-172 |
| MOON (NA LUA) | **tap** anywhere | walking: tap jumps; rover waiting: tap boards; riding: tap hops (after 0.6 s); flag waiting: tap plants the flag | whole screen | n/a | MoonStage.java:456-479 |
| TRAFFIC (O SEMÁFORO) | **tap** cars (top band), **tap** left / right third (look), **tap** middle (go) | tap a car counts it; tap left 30% = look left; tap right 30% = look right; middle 40% = go (wait for green) | cars in the top band above y=146 (CarCounter.AREA_BOTTOM); look zones x<30% and x>70% | car tap box per car; look zones 30% of width (about 106 mm each) | TrafficLightStage.java:208-245; CarCounter.java:10, 40-48 |

Notes on "stage" rules:
- Stages use `viewW` only; they ignore `safeL` / `safeR` (verified by grep). Only the top-right 30 x 26 is kept free by stage design (`Stage.java:12`), and the global mute/chip still wins that corner (Game.java:984-991).
- Hold timing: BossStage waits 0.25 s before walking (`BossStage.java:25, 272`), so every boss walk starts with a delay.

### b.7 Bonus screens (Bonuses.java, 19 kinds incl. LUNCH / DINNER variants)
Kinds: `Bonuses.java:9-17`. Factory: `:28-50`. Pools: ROUTINE, SCHOOL, SECRET (`:18-23`). Top 24 vpx is the title and progress bar (`Bonus.java:21`).

| Bonus (kind) | Input style | What each input does | Hit rect (vpx) | mm | Evidence |
|---|---|---|---|---|---|
| TEETH (brush teeth) | **drag** over teeth; **drag** glass to mouth (rinse stage) | brush: each dirt level needs scrub distance; rinse: drag glass to mouth (reach 40) | tooth box = tooth +3 / +6 (tooth 12 x 12, box 18 x 24); glass +/-18 (36 x 36); mouth centre y=102 | tooth drawn 4.2 mm, box 6.4 x 8.5; glass 12.7 mm | TeethBonus.java:13-17, 97-99, 112-152, 175-185 |
| BED (make bed) | **drag** pillow / teddy / blanket, **tap** toy / cat / boy | drag pillow or teddy to its place (snap); tap toy to tidy; tap cat; drag blanket to stretch | pillow / teddy touch +/-15 (30 x 30; teddy +4 down) | 10.6 mm square | BedBonus.java:15, 137-235 |
| SHOWER | **drag** towel (towel stage); **drag** soap over spots; **tap** handle, **drag** head | towel rubs boy; soap scrubs spots (reach 12); tap handle turns water on; drag head to rinse (reach 14) | towel box +/-20 x +/-28 (40 x 56); head x +/-20; spot reach 12 / 14 | towel 14.1 x 19.8 mm; soap reach 4.2 mm | ShowerBonus.java:20-27, 112-257 |
| HAIR (combing) | **drag** comb over tufts; **tap** mirror | comb stroke scrubs a tuft; tap mirror = look | tuft +/-20 (40 x 40); mirror circle r 28 at (cx+84, 112) | tuft 14.1 mm; mirror 19.8 mm diam. | HairBonus.java:12-16, 120-126, 160-190 |
| DRESS (dress the boy) | **drag** clothing pieces to the boy | drag piece; drop on boy (x within 46 vpx of middle, y 30 down to feet) = dressed; else returns | piece grab box +/-16 (32 x 32; drawn 26 vpx = 9.2 mm); drop zone 92 vpx wide (32.5 mm) | grab 11.3 mm; drop zone 32.5 mm | DressBonus.java:17-20, 97-157 |
| MEAL (LUNCH, DINNER, BREAKFAST) | **drag** food to a diner | drag food; drop on a person's face/chest above table = eat | food grab box +/-18 (36 x 36; drawn 30 vpx = 10.6 mm); diner drop = halfW around each seat | grab 12.7 mm | MealBonus.java:17, 239-270, 293-323 |
| PETS (feed pets) | **drag** bottle / bag; **tap** dog | drag bottle or bag to dog bowls; drop in drop area (big zone around dog and bowls); tap dog to pet it | bottle / bag box +/-20 (40 x 40); dog tap box x +/-36, y 72..156 (72 x 84); drop area = big zone | bottle/bag 14.1 mm; dog 25.4 x 29.7 mm | FeedPetsBonus.java:22-23, 105-176 |
| ENGLISH / SPANISH (LanguageBonus) | **tap** answer; **tap** speaker; **tap** picture / continue | learn phase: picture repeats the word, continue button; ask phase: tap answer card (repeat word with speaker) | answer cell width = min(70, or 112 for phrases, (viewW-8)/n) x height 88 at y=78; **cells touch each other (no gap)**; speaker 40 x 30 at (viewW/2-20, 29); learn picture 100 x 100; continue 44 x 44 at (viewW-52, 70) | answer cell 24.7 x 31.1 mm (phrase 39.5 mm wide); speaker 14.1 x 10.6 mm; continue 15.5 mm square | LanguageBonus.java:19, 140-166, 192-214 |
| MEMORY (pairs) | **tap** two cards | tap card reveals; second tap matches or resets after a short show | card 48 x 58 at pitch 56 (GAP 8); hit box extends GAP/2 each side | card 17.0 x 20.5 mm; gap 2.8 mm | MemoryBonus.java:15, 51-67, 92-96, 100-116 |
| CAR (car puzzle) | **drag** pieces to slots | drag piece; drop in right slot = snap; wrong spot = hop back | piece grab box = max(half size, GRAB 16) = at least 32 x 32; snap 34 | at least 11.3 mm box | CarPuzzleBonus.java:38, 130-194 |
| MATH | **tap** count button; **tap** objects; **tap** picture for question | tap a number button (only after counting); tap objects to count; repeat question | buttons: width min(64, (viewW-8-(n-1)*6)/n), height 46 at y=127 (BTN_H), gap 6; object taps in AREA y 30..98 | button 22.6 x 16.2 mm; **gap 2.1 mm** | MathBonus.java:20, 257-262, 361-392 |
| NUMBERS | **tap** answer button; **tap** balloon (POP kind); **tap** picture / speaker | choose answer; pop balloon (radius 14 + 4 = 18); repeat | LISTEN: 3 buttons 72 x 76 at y=66 or 2 buttons 104 x 56 at y=50/112 (gap 6); POP balloon hit r 18 | 3-button 25.4 x 26.8 mm; 2-button 36.7 x 19.8 mm; **gap 2.1 mm**; balloon 12.7 mm diam. | NumbersBonus.java:18, 208-214, 261-282 |
| LETTERS (trace, letter, syllable) | **drag** to trace letter; **tap** card / button; **tap** speaker or big letter | trace: drag along the letter (cell 9); tap option; repeat sound | cards 76 x 84 at y=84 (only for LETTER kind) or buttons 64 x 48 at y=122; speaker 26 x 24 at (8, 30); big letter 56 x 50 at (viewW/2-28, 28); gap 6 | cards 26.8 x 29.7 mm; buttons 22.6 x 16.9 mm; speaker 9.2 x 8.5 mm; **gap 2.1 mm** | LettersBonus.java:23-27, 270-292, 312-360 |
| POP (ESTOURA A LETRA / PALAVRA) | **tap** anywhere above y=168 | aim cannon at the balloon nearest the tap; shot pops what the child pointed at | whole play area (y >= 24); cannon at (viewW/2, 168) | n/a | PopBonus.java:15, 71-81 |
| WAKE (morning, day cycle) | **tap** friends (bird / sun / clock), **tap** bed, **drag** curtains, **tap** clock | tap sun or bird makes a joy; tap bed starts waking; drag curtain open (pull 46); tap clock stops alarm | clock box +/-26 x +/-30 (52 x 60 at clockX); curtains x = gx+48..gx+136, y = 24..96 (88 x 72); bed x = bedL-8..bedR+8, y 60..140 | clock 18.4 x 21.2 mm; curtains 31.1 x 25.4 mm | WakeBonus.java:14-19, 120-183 |
| SLEEP (going to sleep, lamp) | **drag** pajamas, teddy, blanket; **tap** story page; **tap** lamp | pajamas / teddy to boy (snap); drag blanket up or sideways; tap page turn (y >= 24); tap lamp to switch off | pajamas touch +/-22 x +/-18 (HIT+4, HIT); teddy HIT 18 (+4 down); lamp box +/-26 x +/-30 (52 x 60); bed box x bedL-4..bedR+4, y 66..130 | pajamas 15.5 x 12.7 mm; lamp 18.4 x 21.2 mm | SleepBonus.java:15-20, 147-234 |

Bonus notes:
- Bonuses share the same single-finger model: `BonusFlow` forwards `onDown/onMove/onUp` only to the current bonus (`BonusFlow.java:213-223`), and `onMove` is primary-only (`Game.java:1088`). So a drag that is started by the second finger is ignored.
- The tutorial hint hand is drawn but has no input (`Bonus.java:92-94`).
- Nothing on a bonus screen is a hold-to-walk; holds are only for drag. No joystick-like control exists on any bonus.

### b.8 Other states
- CLEAR (`clearCard`): **tap** after `TAP_GUARD` skips the animation or closes it (`ClearCard.java:77-81`). Whole screen. Game.java:1025-1027.
- BOARD (phase, the pair jumps into the vehicle, about 2.8 s): no input. `Game.onDown` returns early for any phase other than RUN/STAGE/DRIVE/BONUS/CLEAR (`Game.java:1043`). VERIFIED.
- ENDING and transition: no input; `transition.active()` blocks steering (`Game.java:1038`).
- DEV menu (dev build): `devMenu.onDown` (`Game.java:1070-1073`). Not part of the child game; skipped.

### b.9 Summary of inputs by style (all screens)
- **Tap anywhere (no rect)**: RUN jump, crossing press, prank, skate, MAP path tap (for hint), Flight steer, Boat, Dive, Monsters, Bridge, Moon, Boss throw, Fine beats/horn, Pops, Clear card, Title story, Drive steer (per half).
- **Hold**: RUN back arrow (rect), MAP back/forward arrows (rect), MAP path follow, Taxi gas, Farm gas, City gas, Bottle walk zones, Boss walk, Flight steer hold (keeps flapping), Dive (slows sink).
- **Drag**: Space ship, Teeth, Bed, Shower, Hair, Dress, Meal, Pets, Car puzzle, Letters trace, Sleep, Wake curtains, MAP path. (Memory is tap-only.)
- **Buttons with a rect**: Exit chip, Mute, Title chips, Pick cards, Exit confirm, End button, Map arrows, ENTRAR, Bottle DOWN/JUMP/UP circles, Farm bell, Flight FIRE, Drive bulb, Drive photo, Traffic cars, Math/Numbers/Letters answer buttons.
- **Tilt**: none (no sensor).

---

## (c) Where forward / back arrows or hold-to-walk exist today

| Where | Forward | Back | Hold-to-walk | Evidence |
|---|---|---|---|---|
| RUN (RUA on foot) | none: walks forward by itself | **hold** bottom-left corner (30 x 25 vpx, 10.6 x 8.8 mm) | yes, back only | Game.java:900-902, 1052-1055, 1255-1256 |
| MAP | **hold** bottom-right arrow (46 x 36, 16.2 x 12.7 mm) | **hold** bottom-left arrow (46 x 36) | yes, both; plus drag along the path | MapLayout.java:139-146; Game.java:676-679 |
| Boss stage | walk right by holding right side (touch at x > viewW/2 after 0.25 s) | walk left by holding left side | yes, whole screen by side | BossStage.java:264, 272, 329 |
| Bottle stage | walk right by holding right quarter | walk left by holding left quarter | yes, side zones | BottleStage.java:287-291 |
| Taxi | gas by holding right half | (none) | yes, right half | TaxiStage.java:336-355 |
| Farm ride | gas by holding right half | (none) | yes | FarmRideStage.java:277-299 |
| City ride (bike, moto, pickup) | gas by holding right half | (none) | yes | CityRideStage.java:261-277 |
| Drive (truck, plane, jeep, fusca) | no | no | no (tap steer only) | Drive.java:1160-1167 |
| Others (flight, boat, dive, space, moon, bridge, monsters, fine, traffic, bonus) | no walk; some hold-to-fly / hold-drag | no | no walk concept | per table in b.6, b.7 |

---

## (d) What already behaves like a joystick or contextual buttons

1. **Map hold arrows and path drag** (MapLayout.java:95-109, 139-146; Game.java:666-720): a finger held on the path walks the marker along it. This is the closest existing "press and steer".
2. **Right-half gas, left-half jump** (Taxi, FarmRide, CityRide; TaxiStage.java:336-355, FarmRideStage.java:277-299, CityRideStage.java:261-277): an existing two-thumb layout where the right thumb is a hold control and the left thumb a tap. This maps directly onto "joystick left / action right" but with the hold region = half of the screen and no visual.
3. **Bottle stage**: two round labelled buttons in the bottom corners: DOWN at (20, 150) and JUMP at (viewW-20, 150), radius 17 (visual 12 mm), with a touch radius 21 (BottleStage.java:176-204). Plus side-quarter walk zones and swipe down = drop. This is the only screen with real on-screen contextual buttons.
4. **Helicopter FIRE + steer**: a FIRE button at the right side (40 x 34 at (viewW-48, 106)), touch box 52 x 46, while the steer thumb can be anywhere on the screen (FlightStage.java:61, 279-322). A two-thumb layout with a right-side action button.
5. **Space ship drag**: an absolute joystick: the ship goes to the finger wherever it is (SpaceStage.java:157-172).
6. **Exit confirm**: two large 84 x 84 vpx buttons (29.7 mm) at the centre (Exit.java:14, 29-35).

These are the existing patterns the owner can copy. None of them uses a floating or transparent overlay: each one reads the whole screen or a fixed rect.

---

## (e) Constraints a joystick would meet in the current code

Each item says where the constraint is and what it would break.

1. **Every touch-down jumps in RUN.** `Game.onDown` (Game.java:1043-1067): `grounded && bumpTime <= 0` then `vy = -JUMP_V`. Any finger landing anywhere (including the joystick finger) jumps. A joystick would need a dedicated guard before line 1043.
2. **The whole screen is one input layer.** `touchDown` sends every DOWN to `onDown` (Game.java:1081-1083). There is no mechanism that consumes touches that belong to an on-screen overlay. A floating joystick therefore needs a new "consumed pointer" set in `TouchTracker`, or every screen will also react to it. HYPOTHESIS: the simplest route is to filter in `touchDown` / `touchMove` / `touchUp` by pointer id.
3. **Move is primary-only.** `touchMove` calls `onMove` only for `touch.primary()` (Game.java:1088). The primary finger is the one down the longest (TouchTracker.java:87-93). If the action button is pressed first and the joystick second, the joystick moves are dropped. A joystick must be handled by pointer id, not by `primary()`.
4. **Back arrow is in the bottom-left.** backRect = x safeL+4..safeL+34, y 153..178 (Game.java:900-902). A joystick placed in the bottom-left quadrant would overlap it, and the back hold would trigger when the joystick is used.
5. **Bottle walk zones cover the left quarter** (x < viewW/4 = 100 vpx = 35 mm). A joystick in the left quarter would also trigger walk-left in the Bottle stage, and the DOWN circle sits at (20, 150) in that same corner (BottleStage.java:186-188, 287-291).
6. **Farm bell and photo** sit in the corners the joystick would use: bell at the top right (viewW-46..-4, 32..70), photo at the bottom left (x 30+safeL +/-34, y 106..174) during the Drive safari (Drive.java:125, 1436, 1973; FarmRideStage.java:259).
7. **Left half = jump** in Farm, City and Taxi-honk (left half tap). A left-hand joystick would fire those jumps on every touch. Farm and City use the half split at `viewW / 2` (FarmRideStage.java:281-285, CityRideStage.java:263-264).
8. **Drive steer is "tap left half / tap right half"** (Game.java:1040). A joystick on the left would steer the truck on every press.
9. **Exit chip and mute** are the top-right corner, and the chip is the only global UI on RUN and MAP (Exit.java:19-22; Game.java:895-897). The joystick is not likely to reach there, but a thumb sliding up the right edge would hit them.
10. **Title chips** are at the top-left (safeL+4..+60, y 4..66) (Game.java:916-923, 303-305). Only a problem if the joystick is placed high on the left; a floating joystick that starts there would open the HD switch.
11. **Safe area**: `safeL` / `safeR` apply only to the chips, the back arrow and the map layout (section a.6). A joystick placed at the screen edge would need its own inset: no code provides it.
12. **Map** uses the bottom-left and bottom-right arrows as hold controls at 16.2 x 12.7 mm (MapLayout.java:139-146). A joystick on the map would overlap these.
13. **Multi-touch stops moves** for second fingers (see 3) and **any lift calls `stage.onUp`** (see f.6). A joystick plus action button would reset the Taxi/Farm/City gas on each action lift.
14. **Single-finger screens (Boss, Bottle)**: their hold timers and `touching` flags are shared by all fingers (BossStage.java:251-279, BottleStage.java:232-285). Two fingers corrupt them.
15. **Stages with a tap anywhere** (Flight, Boat, Dive, Monsters, Bridge, Moon, Pops, Fine, Boss, Clear card, Title): a joystick overlay on these screens would make every joystick press also throw, flap, shoot or jump, unless the overlay is excluded per screen. HYPOTHESIS for design: the owner must decide per screen whether the joystick is active.

---

## (f) Control problems provable from the code

### f.1 Overlaps and accidental triggers (VERIFIED from code)
- **RUN: touch anywhere jumps.** Game.java:1043-1067. Any resting thumb or second finger causes a jump. Proven by code; device impact HYPOTHESIS.
- **Second finger triggers a second action.** Game.touchDown calls onDown for every finger (Game.java:1081-1083). In RUN, a second finger on the back hold also jumps when it lands outside backRect (because backRect is checked first and only returns when inside; so a second finger elsewhere jumps while the back finger keeps walking back).
- **Bottle: second finger overwrites the walk.** BottleStage.java:232-262: `onDown` sets `touching`, `fromButton`, `hold` for the new finger. `onUp` of any finger sets `touching = false`, `hold = 0` (line 281-282). The walk stops when a jump thumb lifts.
- **Taxi, Farm, City: releasing any finger stops the gas.** TaxiStage.java:352-354, FarmRideStage.java:296-298, CityRideStage.java:274-276 set `hold = false` on any `onUp`, and `Game.touchUp` calls `stage.onUp` for every lift (Game.java:1102-1103). A jump thumb lifting cuts the gas for the gas thumb until the gas thumb moves again (`onMove` is primary-only, Game.java:1088).
- **Taxi, Farm, City: primary-only hold update.** `onMove` sets `hold = x >= viewW/2` only for the primary finger (Game.java:1088). If the gas finger is not primary (another finger went down earlier), its slide across the midline is never seen.
- **Boss: any lift of a second finger can throw.** BossStage.java:268-279: `onUp` runs `throwFruit` when `holdT < TAP_TIME`, and `holdT` is the timer of the last `onDown` (shared). A quick second-finger lift can throw a fruit that the child meant as a step.
- **Flight: any lift clears `touching`.** FlightStage.java:303-307 sets `touching = false` unless the lift was inside the FIRE area (line 304). So a second-finger lift on the steer side stops the flapping for the steer thumb.
- **Space: any lift sets `touching = false`** (SpaceStage.java:164-167). A second finger lifting stops the ship's "touching" state while the other finger still aims.
- **Teeth and Hair and Shower**: a drag is grabbed by `onDown` of any finger, but moves only follow the primary (Game.java:1088). Second-finger drags are ignored silently.

### f.2 Tiny or inaccurate targets (under 7 mm = 19.8 vpx)
Only items whose hit box is below 7 mm in one dimension are listed. Dimensions are the real code rect, not the drawn size.
- **Title HD switch, phase chooser and DEV chip**: 56 x 18 vpx = **19.8 x 6.4 mm** (Game.java:916-923, 303-305). Height is under 7 mm.
- **Exit chip**: 20 x 20 = 7.1 x 7.1 mm (Exit.java:21). Just above 7 mm, but it is the only exit control on the screen.
- **Sound (mute)**: 23 x 20 = 8.1 x 7.1 mm (Game.java:896). Same.
- **Teeth (drawn tooth)**: 12 x 12 vpx = 4.2 mm drawn (TeethBonus.java:13). The touch box is 18 x 24 vpx = 6.4 x 8.5 mm (line 137-138), so the tooth is a hard target to hit on purpose, although the code is generous.
- **Monsters pickup**: box 28 x 28 vpx = 9.9 mm (MonsterStage.java:96). Above 7 mm but small for a moving pickup.
- **Speaker in Letters**: 26 x 24 vpx = 9.2 x 8.5 mm (LettersBonus.java:279-281). Above 7 mm.
- **Spacing 0.7 mm or 2.1 mm between buttons**:
  - Pick cards: 2 vpx gap (0.7 mm), see b.3.
  - Math buttons: gap 6 vpx = 2.1 mm (MathBonus.java:20).
  - Numbers buttons: gap 6 vpx = 2.1 mm (NumbersBonus.java:18).
  - Letters buttons: gap 6 vpx = 2.1 mm (LettersBonus.java:27).
  - Language answer cells: **no gap at all** (cellRect uses width = cellW and pitch = cellW, LanguageBonus.java:140-146, 148-151).
  - Memory cards: gap 8 vpx = 2.8 mm (MemoryBonus.java:15). Hit boxes extend GAP/2 into the gap, so adjacent hit boxes touch.
- **Title: HD and phase chooser**: 4 vpx = 1.4 mm between them (Game.java:916-923).
- **Chip and mute**: 2 vpx = 0.7 mm between them (Exit.java:21; Game.java:896).

### f.3 Buttons on both sides that conflict
- **Bottle**: DOWN (left corner) and JUMP (right corner) sit inside the walk zones on the same side. Code gives the buttons priority: a press on a button returns before `hold = zone(tx)` is set (BottleStage.java:240-258). VERIFIED priority; a mis-press between button and zone is HYPOTHESIS.
- **Farm, City, Taxi**: left half = jump or honk, right half = gas. A child who uses the right thumb for gas and the left thumb to jump gets a jump on every left touch; both thumbs are separated only by `viewW/2` (FarmRideStage.java:281-285).
- **Farm bell on the right** sits inside the gas half (x viewW-46..viewW-4 is right of viewW/2): a gas thumb can honk (FarmRideStage.java:279-280).
- **Drive**: photo (left) and steering halves overlap in the bottom-left: photo is checked first (Drive.java:1973), so a tap in that zone is not a lane change while the photo is open.
- **Flight (helicopter)**: FIRE on the right, steer anywhere on the left. A steer tap on the right of the FIRE button still flaps; a fire tap does not (FlightStage.java:279-288).

### f.4 Hit-rect and layout risks
- **Back arrow and screen edge**: backRect starts at safeL+4 (1.4 mm from the edge) (Game.java:900-902). Map arrows also 1.4 mm from the edge (MapLayout.java:139-146).
- **Map arrows at the bottom**: 36 vpx tall from y 140 to 176, 4 vpx (1.4 mm) above the bottom edge (MapLayout.java:139-146).
- **RUN back rect bottom**: 178 vs screen bottom 180, 2 vpx (0.7 mm) margin (Game.java:901).

### f.5 Things that are not wrong but matter for the joystick
- Hold-to-walk is already the model in RUN, MAP, Boss, Bottle, Taxi, Farm, City (section c).
- Drive has no hold: a joystick-style "hold to steer" would be a design change, not a fix.

### f.6 Multi-touch state bugs (proven in code)
1. Any lift calls `stage.onUp` (Game.java:1102-1103): clears `hold` in Taxi, Farm, City, Bottle (`hold = 0`), Boss `pressed` and Flight `touching`. A second finger lifting interrupts the first finger's action.
2. `onMove` is only for the primary finger (Game.java:1088): second-finger slides are lost everywhere.
3. `onDown` of a second finger rewrites the shared state (Bottle `hold`, `touching`, `fromButton`; Boss `pressed`, `holdT`, `downX`; Hair `combing`; Shower `headDown`). The first finger's state is overwritten.
4. Bridge `onUp` sets `touching = false` for any finger (BridgeStage.java:245-247).

---

## Open questions for the owner (not decided by code)
- Which screens should show the joystick: only RUN and MAP, or stages too? (section e.15)
- Left-hand thumb on RUN: today a left touch jumps, which conflicts with any left overlay (e.1, e.2).
- Real-device checks needed (HYPOTHESIS items): how a 2400 x 1080 phone reports cutout touches; whether a 2-finger joystick feels reliable with the primary-only move rule.

## File and line index (quick)
- `GameView.java`: 26, 62-70, 86-97, 128-170, 172-195, 203-211.
- `TouchTracker.java`: 8, 10-15, 87-93, 105-108.
- `Game.java`: 14, 52, 92-93, 143, 185, 227, 253, 304-305, 874-878, 895-930, 937-1130 (touch), 1133-1137 (press), 1141+ (update), 1244-1290 (run physics).
- `Exit.java`: 14, 19-35, 64-69.
- `Stage.java`: 43-50. `Stages.java`: 5-61. `Bonus.java`: 21, 47-54, 92-94. `Bonuses.java`: 9-23, 28-50.
- Drive: `Drive.java`: 16, 125, 161, 1160-1167, 1412-1438, 1971-1979.
- Map: `MapLayout.java`: 10-13, 95-109, 128-150; `MapWalker.java`: 16, 45-75.
