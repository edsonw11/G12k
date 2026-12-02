# TASK 13: Design of controls and character animation (read-only design)

Inputs read: `/home/edson-silva/Downloads/itensAresolver.md` (sections 5 and 8), `docs/audit/raw/05_controls.md`, `docs/audit/raw/06_animation.md`, `Game.java` lines 1075-1135 (touchDown / touchMove / touchUp / onUp / onMove), `TouchTracker.java`, `docs/audit/raw/02_tests.md` (test runner facts).
No code, git, build or emulator was used. Nothing here is implemented.

Labels: **VERIFIED** (read in code or the audit files), **HYPOTHESIS** (inference, needs a device or a spike), **RECOMMENDATION** (my design choice), **NEEDS USER DECISION** (owner must choose).
Content rules applied everywhere: boys are never shirtless (every pose, bath, swim, sleep and ride keeps a shirt, pajama top, rash guard or towel over the torso), no brands or logos, cartoon style only.

Units: 1 mm = 2.83 vpx, 1 vpx = 0.353 mm (owner's phone, from 05_controls.md section 0). viewW 240..420, height 180 vpx = 63.5 mm. Owner threshold 7 mm = 19.8 vpx. All mm figures change about 3 percent on a 422 ppi phone.

---

## PART A. Control redesign

### A.0 Facts the design must respect (all VERIFIED in 05_controls.md and Game.java)
1. `Game.touchDown` sends every finger to `onDown` (Game.java:1081-1084). In RUN any new finger jumps (Game.java:1043-1067).
2. `touchMove` forwards only `touch.primary()` (the finger down longest) (Game.java:1087-1089). Moves of a second finger are lost.
3. `touchUp` with other fingers still down still calls `stage.onUp` and `bonuses.onUp` (Game.java:1101-1103). Taxi, Farm, City, Bottle, Boss, Flight, Space and Bridge clear their hold or touching flag in `onUp` (05 f.6). So any lift cuts a hold that belongs to another finger.
4. `GameView` already queues events with pointer ids and the `TouchTracker` is pure Java, no android imports (TouchTracker.java header). So the new logic can live in the JVM-compiled set that `scripts/test.sh` builds (it excludes only files with `import android.` or names ending in `View.java` / `Views.java`).
5. The top-right corner (exit chip 20x20 at y 3..23, mute 23x20) is consumed by Game before any stage (Game.java:984-991). Safe insets `safeL` / `safeR` exist but stages ignore them (05 a.6).

### A.1 Layout and sizes (RECOMMENDATION)

Left side: floating joystick (semi transparent).
- Activation zone: x from `safeL` to `safeL + 0.42 * viewW` (about 100..176 vpx wide, 35..62 mm), y from 56 to 180 vpx (below the exit chip and title band). A thumb that lands inside the zone creates the joystick centre at the landing point, clamped so the whole ring stays inside the screen and 6 mm (17 vpx) from the edge. This is "floating": no fixed base, the child never has to aim at a drawn target.
- Ring (base) diameter 22 mm = 62 vpx. Knob diameter 11 mm = 31 vpx. Max travel radius 11 mm = 31 vpx. Touch capture is the whole zone, not the ring.
- Dead zone 12 percent of the max radius (about 1.3 mm), then a response curve `out = ((m - dz) / (1 - dz))^1.3` (RECOMMENDATION, a little gentler near the centre for small hands; tune on a device, HYPOTHESIS).
- Look: ring alpha 0.25, knob alpha 0.45, drawn only while touched (plus a faint "ghost" ring at the last position for 1.5 s on the first 3 plays so a new child learns where to press). Outline 1 vpx dark so it reads on bright and dark scenery. Cartoon style, no icons from any brand.
- Safe area: the zone starts at `safeL`; ring centre is clamped to `x >= safeL + 17 + 31` (so the ring never touches the cutout).
- Dynamic recentre ("drag the base"): if the thumb goes beyond max radius, the base follows at 100 percent of the overshoot (so the child never runs out of travel). RECOMMENDATION; this is the standard fix for thumbs that creep.

Right side: contextual buttons. Visual diameters, touch diameters (touch is larger than visual), minimum gap between touch circles 4 mm = 11 vpx.
| Button | Visual | Touch | vpx visual / touch | Place (centre) |
|---|---|---|---|---|
| Primary (PRIMARY) | 14 mm | 17 mm | 40 / 48 | x = viewW - safeR - 17 - 24, y = 138 |
| Secondary (SECOND) | 11 mm | 14 mm | 31 / 40 | x = viewW - safeR - 17 - 24 - 54, y = 150 (left-low of primary), or above primary at y = 84 when a stage needs a vertical stack |
| Tertiary (THIRD) | 10 mm | 13 mm | 28 / 37 | above primary at y = 84 (x same as primary) |
Check: primary touch circle radius 24, secondary radius 20, distance between centres 54 + 12 vpx diagonal is about 55: gap about 11 vpx = 3.9 mm. OK. Exit chip occupies y 3..23, THIRD touch top = 84 - 18.5 = 65: clear by 42 vpx (14.8 mm).
- Maximum 3 buttons visible at once (RECOMMENDATION). Most stages need 1 or 2.
- Buttons appear with a 0.15 s scale-in when a stage declares them (contextual), and disappear when not available, never greyed out clutter.
- Labels: pictogram only (arrow up for jump, star for action, fruit for throw, horn for honk). No text, so Portuguese, English and Spanish are not an issue. Optional tiny word under the first-time hint for the language learning goal (NEEDS USER DECISION: show the English or Spanish verb "JUMP" / "SALTAR" as a learning hook under the button?).

Left or right handed (NEEDS USER DECISION for default; RECOMMENDATION implementation): a setting `controlsMirrored` in the title screen settings chip (or the pause/exit confirm). When true: joystick zone mirrors to the right (`viewW - safeR - 0.42 * viewW .. viewW - safeR`), buttons mirror to the left from `safeL`. The router only uses a `Layout` object (rects), so mirroring is one `Layout.mirror(viewW, safeL, safeR)` call and fully unit testable. Default: right handed layout (joystick left), matching the owner's brief.

Hold versus tap rules (RECOMMENDATION):
- Tap = pressed edge within 0.25 s and lifted (or just the down edge for "instant" actions: jump, honk, throw). Instant actions use the down edge, not the up edge, for response speed.
- Hold = the button reports `down == true` while its own pointer is down. Used for gas, auto-fire and charge actions. Lifting a different finger never changes it (fixes the f.6 bug class).
- Buffered tap: an edge pressed up to 0.10 s before the action becomes legal is remembered and fires when legal (jump buffer); a late press 0.08 s after leaving a ledge still jumps (coyote time). Both numbers HYPOTHESIS to tune; they help small children a lot.

### A.2 Stage by stage plan (RECOMMENDATION unless marked)

Legend: J = joystick axes used (X, Y, XY, none), buttons: tap / hold. "Legacy touch" = the old whole-screen touch stays until migrated (A.6).

| Screen / stage | Joystick | Buttons (right side) | Notes |
|---|---|---|---|
| RUN on foot | X only: left = walk back (replaces the back arrow, speed 0.75 RUN), right = optional faster walk (NEEDS USER DECISION: does the boy keep auto-forward) | PRIMARY = JUMP (hold up to 0.22 s = higher, as HOLD_MAX today). SECOND = ACT, appears only for Cross, Pranks, Skate prompts (tap) | Tapping the scenery no longer jumps. NEEDS USER DECISION: keep "tap anywhere = jump" as an accessibility option for toddlers. |
| Skate (inside RUN) | X only | PRIMARY = OLLIE (tap), SECOND = GRIND appears near a rail (tap) | replaces "any tap" decision tree in SkateRide.java:396-420 |
| MAP | X along the path (right = forward, left = back), replaces the two hold arrows | PRIMARY = ENTER (appears when the marker stands on a playable pad; replaces the ENTRAR box) | Path drag stays as a legacy gesture. |
| TITLE, PICK, END, CLEAR | none | none | These stay tap targets. Fix PICK gaps (0.7 mm) separately. |
| Taxi | none | PRIMARY = GAS (hold), SECOND = HONK (tap) | Right half hold today. Needs the per-button hold so honk lift does not cut the gas. |
| Farm ride | none | PRIMARY = GAS (hold), SECOND = JUMP (tap), THIRD = BELL (tap) | Bell no longer sits in the gas zone (fixes f.3). |
| City ride (bike, moto, trike, monster truck, pickup) | none | PRIMARY = GAS (hold), SECOND = JUMP (tap) | Joystick Y could lean the rider in air later (HYPOTHESIS, not needed for v1). |
| Drive (truck, plane, jeep, fusca) | X: flick left or right past 60 percent = one lane change (edge trigger, re-arm when back under 30 percent) | optional THIRD = BULB, SECOND = PHOTO (only while `photoOpen()`) | Keep tap halves as legacy. Photo and bulb stop competing with steering. |
| FLIGHT (plane) | none | tap anywhere stays (Flappy-like, owner references simplicity, itensAresolver line 44) | Joystick would make a simple game harder. NEEDS USER DECISION if the owner still wants a stick here. |
| HELICOPTER | Y only (up = rise, down = sink) | PRIMARY = FIRE (hold = repeat fire) | Today steer is tap-hold plus FIRE. |
| BOTTLE | X walk, Y up on ladder, Y down = drop | PRIMARY = JUMP | Removes walk zones, DOWN circle and swipe down. Fixes second-finger overwrite (05 f.1). |
| BOSS | X walk | PRIMARY = THROW (tap) | Removes the 0.25 s hold delay and the shared `holdT` bug. |
| MONSTERS | X walk (NEEDS USER DECISION: today tap = aim and shoot toward the tap) | PRIMARY = FIRE | If the owner prefers tap aiming, leave as legacy. |
| SPACE | XY, ship velocity (or absolute follow, NEEDS USER DECISION) | PRIMARY = FIRE (hold = auto fire), SECOND = SUPER (tap) | Replaces the "3 taps in 1 s" super shot. |
| DIVE | XY, free swim in all directions (owner asked "all directions") | none, or PRIMARY = BOOST (tap) | Keeps tap-stroke as legacy until migrated. |
| BOAT, BRIDGE, MOON (walk) | BOAT none; BRIDGE none; MOON X walk | BOAT tap anywhere; BRIDGE PRIMARY = JUMP; MOON PRIMARY = JUMP, SECOND = BOARD / FLAG when prompted | One-tap stages stay tap anywhere unless the owner wants buttons. |
| FINE (both), TRAFFIC | none | none | Target tapping (beats, cars) is the gameplay; no overlay. |
| Bonuses (all 19 kinds incl. LUNCH, DINNER) | none | none | Drag and tap on objects. Only fix: multi touch routing (second finger drag) and small gaps. |
| Exit chip and mute | n/a | stay top-right, 20x20 and 23x20 vpx; RECOMMENDATION grow touch to 8 mm = 23 vpx without changing the art | Joystick zone never reaches y < 56, buttons never above y = 65. |

Conflicts removed (list from 05 section e): items 1, 2, 3 (global router), 4 (back arrow replaced), 5 and 12 (Bottle zones and Map arrows removed after migration), 6 (bell, photo become buttons with reserved places), 7 and 8 (halves no longer used once migrated), 13 and 14 (per-role release), 15 (per stage opt in).

### A.3 How the three named bugs are avoided

Core idea (RECOMMENDATION): a **pointer ownership router** sits in front of `onDown/onMove/onUp`. At finger down it decides a role for that pointer id and keeps it until that pointer lifts: `JOY`, `BTN(id)`, or `LEGACY`. Owned pointers are never sent to the old screen code, and the old screen code never sees a pointer it does not own.

1. **"Any tap jumps in RUN".** In a migrated RUN, a pointer in the joystick zone becomes `JOY` and a pointer inside a button touch circle becomes `BTN(JUMP)`; neither calls `onDown`. A pointer elsewhere becomes `LEGACY` and, for RUN, the legacy jump is disabled by the stage profile (flag `tapAnywhereJump = false`). Unmigrated stages keep `tapAnywhereJump = true`, so nothing changes until each stage opts in. Test: joystick pointer down then up produces zero jumps (A.5).
2. **"Finger lift clears holds".** Buttons and the joystick report state by pointer id. `up(id)` only affects the role owned by `id`. The stage reads `ControlState` each tick (`axisX`, `axisY`, `held(PRIMARY)`, `pressed(PRIMARY)`), so there is no `onUp` that applies to "whoever". For legacy stages the router still calls `stage.onUp` but only when the lifted pointer was `LEGACY` (a JOY or BTN lift is swallowed). This directly stops Taxi, Farm, City, Bottle, Flight and Space from losing holds when a jump thumb lifts.
3. **"Second finger moves dropped".** The router receives moves for every pointer id (GameView already queues all pointers per MOVE, GameView.java:139) and applies them by id. Only `LEGACY` pointers use the old `primary()` rule; to be safe the router defines `legacyPrimary` as the oldest `LEGACY` pointer only, so a held joystick finger can never hide the legacy primary and vice versa.
Additional protections: cancel (`ACTION_CANCEL`) clears every role and releases every axis and button (`router.cancelAll()`); `RESET` on a fresh `ACTION_DOWN` also clears roles (matches GameView.java:132-135 behaviour).

Accidental commands (RECOMMENDATION):
- No button within 4 mm of another button's touch circle.
- A pointer that starts in the joystick zone never becomes a button, even if it slides into a button circle. A pointer that starts in a button never turns into joystick.
- A button fires on down (for instant actions) but cancels if the pointer is the same one that already owns the joystick (not possible by construction).
- The exit chip and mute keep priority in their rect; joystick zone excludes y < 56 and the top-right 80x30 vpx.
- Palm rejection (HYPOTHESIS): ignore a pointer whose first sample is in the outer 3 vpx (about 1 mm) of the screen edge for non-button roles. Needs a device check.

### A.4 JoystickModel and router contracts (pure logic, no android imports)

All classes live in `android/app/src/main/java/com/g12k/papai/` and have no `View` suffix, so `scripts/test.sh` compiles and tests them on the JVM (VERIFIED rule from 02_tests.md).

```java
/** One floating stick. Units: virtual px. No android classes. */
final class JoystickModel {
    JoystickModel(Layout zone, float ringRadius /*31*/, float deadZone /*0.12*/, float curve /*1.3*/);

    /** True if (x,y) is inside the activation zone and no pointer owns the stick. */
    boolean canCapture(float x, float y);
    /** Capture: centre is the landing point clamped to the safe zone. Returns false if already captured. */
    boolean down(int pointerId, float x, float y);
    /** Only acts when pointerId equals the owner. Returns true if it was the owner. */
    boolean move(int pointerId, float x, float y);
    /** Only releases when pointerId equals the owner; resets axes to 0. */
    boolean up(int pointerId);
    /** Everything off (cancel, stage change). */
    void reset();

    boolean active();
    int owner();                 // -1 when none
    float axisX();               // -1..1 after dead zone and curve; 0 when inactive
    float axisY();               // -1..1, +1 = down on screen
    float magnitude();           // 0..1
    float centreX(); float centreY(); float knobX(); float knobY();   // for drawing
    /** Edge helpers for discrete use (lane change, ladder). Threshold 0.6 arm, 0.3 re-arm. */
    int flickX();                // -1, 0, +1 once per crossing; consumed by the call
    int flickY();
}
```
Rules the model must satisfy: `axis*` always in [-1, 1]; magnitude monotonic with finger distance; a move by a non owner pointer changes nothing; `up` of a non owner changes nothing; centre never leaves the safe area (including `safeL`, `safeR`) and never overlaps the button rects; with dynamic recentre the knob offset never exceeds `ringRadius`.

```java
/** Round or rect button with an owner pointer. */
final class ActionButton {
    ActionButton(int id, Layout rect /*touch circle*/);
    boolean down(int pointerId, float x, float y);   // true if captured
    boolean up(int pointerId);
    boolean held();
    boolean pressedEdge();     // true once after down, consumed by the call
    boolean releasedEdge();
    void reset();
}

/** Role of a pointer, decided at down, kept until up. */
final class TouchRouter {
    enum Role { NONE, JOY, BUTTON, LEGACY }
    TouchRouter(JoystickModel joy, List<ActionButton> buttons, Layout layout);
    /** Returns the role. Caller sends the event to old screen code only when LEGACY. */
    Role down(int id, float x, float y);
    Role move(int id, float x, float y);
    Role up(int id);
    void cancelAll();
    void setProfile(ControlProfile p);   // which stick axes and buttons are live for this stage
    int legacyPrimary();                 // oldest LEGACY pointer, -1 if none
}

/** Declared by a stage; null means "legacy only". */
interface ControlProfile {
    boolean stickEnabled(); boolean stickX(); boolean stickY();
    ButtonSpec[] buttons();              // slot, pictogram id, hold or tap
    boolean tapAnywhere();               // old whole screen touch still active
}
```
`ControlState` (read by stages each tick): `axisX()`, `axisY()`, `held(slot)`, `consumePressed(slot)`, with jump buffer and coyote helpers living in a separate `JumpBuffer` class (pure, 20 lines).

### A.5 Migration path (small steps, old controls keep working)
Each step is one commit sized change, and the full test suite must stay green after it. Nothing is deleted before its stage is migrated.
1. **Step 1, router only, no behaviour change.** Add `TouchRouter` with the profile "all pointers are LEGACY". `Game.touchDown/Move/Up` call it, and only forward LEGACY events exactly as today. Tests: replay of old event streams gives identical `onDown/onMove/onUp` calls (golden test).
2. **Step 2, fix the multi touch bugs for legacy stages.** Add per pointer release routing: `stage.onUp` called only for the lifted LEGACY pointer, and `onMove` per pointer for stages that opt in (`Stage.perPointer()` default false). This fixes f.6 bugs 1 to 4 without any visual change. Risky for the stages with shared timers (Boss, Bottle); migrate those two later.
3. **Step 3, JoystickModel and ActionButton with tests** (not wired to the screen).
4. **Step 4, overlay renderer** `ControlsOverlayView.java` (android, draws ring, knob, buttons with alpha). Wired but hidden when the profile is null.
5. **Step 5, pilot: RUN.** Profile: stick X (back walk) and JUMP plus ACT. Feature flag `controlsV2Run` (default on in dev build, off in release until the owner approves on device). The back arrow is hidden when the flag is on.
6. **Step 6, MAP** (stick X + ENTER), then **Taxi / Farm / City** (GAS, JUMP, HONK, BELL).
7. **Step 7, Bottle and Boss** (these also need their shared state split by role).
8. **Step 8, Space, Dive, Helicopter, Moon, Bridge, Drive** (flick lanes).
9. **Step 9, left handed mirror** and the first time ghost hint.
10. **Step 10, remove** each legacy zone code only after its stage has been on devices for one release.
A stage migrates by overriding `Stage.controls()` to return a `ControlProfile`; default is null (legacy). Both modes can coexist in the same build (VERIFIED feasible: stage hooks are abstract with empty defaults, Stage.java:43-50).

### A.6 Risks and open items
- Thumb placement and the left zone width (42 percent) are HYPOTHESIS; test on 3 screen sizes (viewW 240, 320, 420). At viewW 240 the zone is 100 vpx = 35 mm, still enough for a 22 mm ring.
- The joystick adds an extra finger load for the youngest children. RECOMMENDATION: keep the legacy tap controls selectable per child profile (NEEDS USER DECISION).
- `viewW = 240` leaves 240 - 2*17 - zone 100 = 106 vpx in the middle for the scenery. Buttons plus ring cover about 45 percent of the width at that size (HYPOTHESIS, check visually).
- Overlay hides scenery: alpha and the "only while touched" rule keep it discreet (owner asked "discreto").

---

## PART B. Animation redesign

### B.0 Facts (VERIFIED in 06_animation.md)
- Three separate representations: pre rendered sprites (arms are pixels inside the TOP block, identical in `_0`, `_1`, `_jump`), vector figures (BoyArt / FamilyArt, one segment limbs, boy only has expressions), per stage procedural figures.
- Sprites have 2x (`_hd`) and 4x (`_hd4`) twins generated from the 16 bit art with silhouette tests (test_hd_art.py MIN_COVER 0.85, MAX_EXTRA 0.15).
- No lean, no head tilt, no family expressions, no anticipation or follow through, no blink on sprites. `Pix.smooth(c)` only toggles anti alias.
- One moto with boy driving and the companion behind does not exist as a layered rig; the owner wants it (itensAresolver "motocicleta").
- Interpretation of "detail 1 vs 2/4": detail 1 is the 16 bit look (sprites at 1x, nearest neighbour, no AA), detail 2 and 4 are the 32 bit twins (`_hd`, `_hd4`) drawn through `HdCanvas`. The twin naming is VERIFIED; the exact meaning of the numeric detail setting in code was not re-read here (HYPOTHESIS, confirm in `HdChoice.java` / `HdCanvas.java` before phase 1).

### B.1 Target pose model (applies to every option, and is the unit under test)
```java
final class Pose {                 // all angles in radians, offsets in vpx units of the rig
    float lean;                    // torso lean, + = forward
    float torsoTwist;              // for side view foreshortening, -1..1
    float headTilt, headNod;       // head rotation
    float shoulderL, elbowL, shoulderR, elbowR;   // two segment arms
    float hipL, kneeL, hipR, kneeR;               // two segment legs
    float bodyY, bodyX;            // vertical bob, small shifts
    float squashX, squashY;        // body squash and stretch
    Expr  expr;                    // eyes, brows, mouth enums
    float lookX, lookY;
    float hairSwing, capeSwing;    // follow through outputs
}
```
Expressions (new set for every person, not only the boy): NEUTRAL, HAPPY, GIGGLE, SURPRISED (OH), WORRIED, SAD, SCARED, DETERMINED, YAWN, SLEEP, EFFORT (cheeks puff), PROUD. Eyes: OPEN, HAPPY_ARC, CLOSED, WIDE; brows: UP, DOWN, SLANT_IN, SLANT_OUT. No blood, no violence, cartoon only.

Animation state machine (pure logic, `AnimationState`): inputs per tick `speed`, `vy`, `grounded`, `action` events (throw, hit, win, fail, sleep, wake, honk), `vehicle` kind, `lean` target. Outputs `Pose`.
- Locomotion: IDLE, WALK, RUN, JUMP_ANTICIPATE (0.06 s crouch, only when the jump button is pressed and not buffered), JUMP_UP, JUMP_APEX, FALL, LAND (squash 0.10 s), HURT, WIN, FAIL.
- Walk: arm swing opposite to the leg, amplitude proportional to speed, with a one frame delay on the forearm (follow through). Run: lean forward 0.18 rad, arms pumped.
- Vehicle: DRIVE (hands on wheel, head look into the curve, torso lean from steer), RIDE_BIKE (driver: hands on grips; passenger: hands on driver waist, delayed lean 0.10 s, rises on jump), SWIM (stroke cycle with arms alternating), SEATED (cart, tractor, taxi: hold on, bump reaction).
- Reaction layer (additive): surprise on hit, look at target, wave, laugh. Additive poses use `PoseInterpolator.blend(a, b, w)`.
- Follow through: `SpringFollow` (critically damped second order, stiffness k, damping c) feeds `hairSwing`, `capeSwing`, passenger lean and held item tilt from the driving signal.
- Anticipation and settle: ease curves `EASE_OUT_BACK` (overshoot 0.1) for jump launch and `EASE_OUT_QUAD` for landing; arm settle after a throw takes 0.12 s.

### B.2 Options compared

| | A: overlay arms on sprites | B: layered vector rig with canvas transforms | C: pre rendered frames |
|---|---|---|---|
| Idea | Remove arms from the sprite body or draw arms on top; rotate a 2-3 px arm line around the shoulder pixel (pattern already in SpaceStageView.java:211-217, BoatArt.java:55-60, CityRideArt.arm :69-72) | One skeleton drawn from parts (hips, torso, head, 2 segment arms and legs, hair layers); poses are numbers | Offline script renders N frames per animation into `_0..n` sprites and 2x/4x twins |
| What moves | Arms only; legs by 2 to 4 frames; no torso or head | Everything, continuous angles | Everything, but only the baked frames |
| Expressions | none new | yes, for all 9 people | one per baked face set, large frame count |
| Moto, driver plus passenger | poor (passenger reaction needs combinations) | good: layers inside `DriveRenderer.bike()` | needs 8 companions x frames baked |
| 16 bit fidelity | best, hand drawn pixels | risk: needs integer snapping, AA off, optional offscreen cache | exact |
| 32 bit | needs twin art for arms (3 sizes) | same code, AA on, no twins for people | script makes twins |
| Asset count | +9 people x arm sets x 3 sizes (about 80 files) | near zero new bitmaps; can remove people twins later | 160+ files (VERIFIED estimate in 06 option C), res already 526 |
| Runtime reaction (lean, delay) | none | yes | no |
| Effort | S proof of concept, M all | L (3 to 5 weeks, HYPOTHESIS from 06) in phases | M for walk/run/jump, L for everything |
| Test surface | sprite names, hd twin silhouette tests | pure `Pose` / `AnimationState` JVM tests | file existence and silhouette tests |

**RECOMMENDATION: Option B in phases, with Option A as the bridge in phase 0.** It is the only option that gives lean, head tilt, expressions for the family and a layered moto from one data model, and its core (Pose, clips, state machine, springs) is pure logic testable on the JVM. Option C remains a fallback for 16 bit only if the vector look fails the check in phase 2.

### B.3 Phases, sizes, risks, tests

| Phase | Content | Size | Risk | Exit test |
|---|---|---|---|---|
| 0 Quick win (bridge) | Main run only: arm overlay swing opposite to legs on sprite people using the existing `arm` line pattern; add anticipation and land squash values in `Renderer` | S | arms at 12x20 may read badly (HYPOTHESIS); doubled arms if body sprite keeps its own | visual check on 3 characters in the render audit |
| 1 Pure model | `Pose`, `Expr`, `Clip`, `Keyframe`, `PoseInterpolator`, `Easing`, `SpringFollow`, `AnimationState` with JVM tests. No drawing. | S to M | scope creep; keep it data only | all JVM tests (section C.2) green |
| 2 Rig renderer, boy only | New `RigDrawer` (android file, `*View`-free name except it imports android; mark with `import android` so test.sh excludes it) draws the boy from `Pose`: side view, then front view. Boy always wears shirt (rule). 16 bit: draw to an offscreen bitmap at sprite resolution, AA off, integer pivots, nearest scale, cache by quantised pose. 32 bit: direct draw with AA. Compare against the existing sprite in a render audit. | M | the 16 bit look could differ from the beloved pixel art ("not the same character", VERIFIED risk in 06) | owner approves 16 bit look on one character before phase 3 |
| 3 Family, expressions | 8 family and companion styles on the same rig (Style table from FamilyArt reused), shared face code, 12 expressions | M | per person art tuning, 9 characters | face coverage test, silhouette sanity (section C.2) |
| 4 Stages: run, bonuses | Main run, map idle shows, bonus views (merge `BoyArt.Look` and `FamilyArt.Pose` into `Pose`, touches about 10 bonus views, VERIFIED in 06 risks) | M to L | many call sites (about 25 figure sites, 14 sprite views) | per stage smoke tests still pass |
| 5 Vehicles | One moto: bike body from the existing pen pipeline (`draw_moto_single`), driver and passenger as rig layers in `DriveRenderer.bike()`; CityRide hybrid replaced; Taxi and Farm hands on wheel and bump reaction | L | Drive tests pin two bikes (tests/DriveTest.java:34, :418-436) and must be rewritten | updated DriveTest plus ride pose tests |
| 6 Special: dive stroke, throw, aim, fall, sleep, win, fail | Clips only (data) once phases 1 to 3 exist | M | low | clip table tests |
| 7 Cleanup | Retire people sprite twins only when no stage uses them; keep heads in windows (Flight, Boat, Space dome) as sprites | S | assets still referenced by tests (test_hd_art.py REQUIRED list) | test_hd_art updated |

Cost of drawing (HYPOTHESIS, no profiling data exists): about 40 primitives per person versus one bitmap blit. A scene with the boy, 2 companions and the moto passenger is below 150 primitives, small for Android at 60 Hz, but must be benchmarked on a low end device in phase 2. Mitigation is the offscreen pose cache in 16 bit and reducing outline passes.

### B.4 16 bit versus 32 bit (detail 1 versus 2 and 4)
- **Shared data.** Both looks use the same `Pose` and clips. Only the rasteriser differs (RECOMMENDATION): detail 1 uses integer pivots, 1 vpx outline, AA off, limited palette (the person's `PEOPLE` palette, VERIFIED to exist in gen_assets.py:1080-1103), and nearest scaling; detail 2 and 4 use the same shapes with AA on and sub pixel pivots.
- **Quantisation.** Detail 1 snaps angles to 15 degree steps and positions to whole art pixels, which also gives a retro stepped feel and keeps the pose cache small (about 8 values per angle). Detail 2 and 4 use continuous angles.
- **Draw size.** The boy is 12x20 art px in 16 bit; a two segment arm at that size is 3 px per segment, so elbows are visible only at larger sizes. Decision (NEEDS USER DECISION): in 16 bit keep one segment arms with a 1 px hand and use the elbow only in 32 bit.
- **Twins.** The sprite twins exist because the old pipeline needs bitmaps; with the rig the people twins disappear in the end (fewer files, no MIN_COVER constraints). Until phase 7 both coexist.
- **Faces.** At detail 1 expressions use at most 3 eye pixels and a 3 px mouth; so SAD, WORRIED, SCARED must be distinguishable by brow slope and mouth shape in a 3 px cell. Render audit must check that each expression differs from NEUTRAL by at least 4 pixels at detail 1 (test in C.2).
- **Risk.** If 16 bit vector looks too clean, fall back to Option C only for the 16 bit raster (render the rig offline into sprite sheets with the same Python script), while detail 2 and 4 keep the live rig. This still uses the same `Pose`, so the logic tests keep their value.

### B.5 Content rules in the rig (VERIFIED requirement, RECOMMENDATION implementation)
- Every boy `Pose` includes a torso garment layer; the shower, swim, dive, sleep and dress bonuses use pajama top, towel wrap that covers the chest, rash guard or t-shirt. A rig test fails if any boy outfit lacks a torso layer (C.2).
- No brand names, logos or real world marks on any layer (shirt prints are generic shapes). Add a lint on the style table text fields (no non-generic names).
- Cartoon proportions only: large head, no realistic anatomy, no gore for fall or fail (dizzy stars, sweat drop, slump).

---

## PART C. Test plan

### C.1 Controls tests (JVM, no android; place in `tests/JoystickModelTest.java`, `TouchRouterTest.java`, `ControlStateTest.java`, following `BonusKit.check` style; picked up automatically by `scripts/test.sh`, VERIFIED mechanism)
1. **Joystick math.** For distances 0, dead zone edge, half, max, beyond max: axes in [-1, 1], dead zone returns exactly 0, monotonic, direction sign matches the finger offset (8 directions).
2. **Floating centre.** Landing point inside the zone sets the centre; landing near an edge clamps to the safe rect for viewW 240, 320, 420 with `safeL`, `safeR` in {0, 20, 40}.
3. **Dynamic recentre.** Drag past max radius, then back: knob offset never exceeds the ring, centre moved in the right direction, the return to centre gives 0.
4. **Pointer ownership.** Second pointer move does not change the stick; owner `up` resets axes; non owner `up` changes nothing; a second `down` while captured returns false.
5. **Roles.** Down in zone gives JOY, in a button circle gives BUTTON, elsewhere LEGACY; a pointer that slides from the zone into a button circle stays JOY; cancelAll clears all.
6. **The three bugs as regression tests** (rule "every bug gets a test", from memory 2026-11-30):
   - Joystick press plus lift produces 0 jump events in a RUN stub with `tapAnywhereJump = false`; a LEGACY tap produces exactly 1 with the old profile.
   - Hold PRIMARY (gas) with pointer 1, press and lift SECOND with pointer 2: `held(PRIMARY)` stays true the whole time.
   - Pointer 1 down first (LEGACY, still), pointer 2 JOY moves: axes follow pointer 2; and the reverse order.
7. **Golden replay.** Record old event streams (tap, hold back arrow, two fingers) and assert the legacy path gets the same calls as before step 1 of migration.
8. **Hit rects.** For every button, touch circle >= 13 mm (37 vpx) and gap between any two >= 4 mm (11 vpx) for all viewW from 240 to 420 and for the mirrored layout; no rect intersects the exit chip, mute, back arrow or title chips; every rect lies inside the safe area.
9. **Mirroring.** `Layout.mirror` twice returns the original; mirrored layout satisfies tests 2 and 8.
10. **Buffers.** `JumpBuffer`: press 0.1 s before landing fires on landing; press 0.12 s before does not; coyote 0.08 s after leaving ground still jumps once.
11. **Stage contracts with `StageKit`.** Existing contract (idle child ends the stage, progress in [0,1]) re-run for migrated stages with the profile on; a scripted child using stick and buttons (like `MapBot`) completes each migrated stage in widths 240, 320, 420.
12. **Flick lanes (Drive).** Crossing 0.6 gives one lane change, staying held gives no more, return below 0.3 re-arms.

Device checks (cannot be automated, listed as a manual checklist; HYPOTHESIS items from 05):
- Cutout touches on a 2400x1080 phone; two thumb reliability; the overlay legibility on bright and dark scenes; real 7 mm comfort for the owner's child; latency from touch to jump below about 100 ms.

### C.2 Animation tests (JVM, pure logic)
1. **Interpolation.** `PoseInterpolator.lerp` at t = 0, 0.5, 1 for every field; angles take the shortest path (359 to 1 degree); `blend(a, b, 0)` equals a.
2. **Easing.** Each easing: f(0) = 0, f(1) = 1, `EASE_OUT_BACK` overshoots at most 0.1 and ends at 1, monotone where claimed.
3. **Clips.** Keyframe times strictly increasing; loops are continuous (pose at t = 0 equals pose at t = duration for walk and run); sampling at any t in [0, duration] gives finite numbers.
4. **Walk arm swing.** For a walk clip, the arm and opposite leg angles are in phase (sign test over the cycle); arm amplitude scales with speed; at speed 0 arm swing is 0 (idle uses its own clip).
5. **Jump sequence.** `AnimationState` driven by a scripted `grounded / vy` timeline goes IDLE or RUN, then JUMP_ANTICIPATE (only when the press is not buffered), JUMP_UP, JUMP_APEX, FALL, LAND, then back; no illegal transition; LAND lasts 0.10 s; no state change flicker (minimum dwell 0.04 s).
6. **Anticipation and follow through.** On a jump start, `squashY` goes below 1 before `bodyY` rises; after a throw the arm angle overshoots by at most 0.2 rad then settles within 0.25 s.
7. **SpringFollow.** Step response: no overshoot for critical damping, settles within a tolerance; stable for dt in {1/30, 1/60, 1/120}; never NaN for large dt (clamped).
8. **Expressions.** Every `Expr` has a mapping to eyes, brows, mouth; each non NEUTRAL expression differs from NEUTRAL in at least one channel; table is complete for all 9 people (no null).
9. **Rig content rules.** For every boy style and every outfit in the style table, the torso layer exists and its colour is not the skin colour (never shirtless); no style name contains a banned brand list; every person has a shirt, dress or jacket layer.
10. **Passenger delay.** For a driver lean step of 0.3 rad, the passenger lean reaches 63 percent after about 0.10 s (within tolerance) and never exceeds 0.3 plus overshoot allowance.
11. **Determinism.** The same inputs give the same `Pose` sequence (needed for render audit golden files).
12. **Clip table coverage.** For every owner list item (walk, run, jump, fall, swim, drive, equipment, attack, interact, win, fail, sleep, wake) there is a named clip; adding an item without a clip fails the test.

Render checks (Python, existing `tools/render_audit.py` style, run offline): same pose rendered at detail 1, 2, 4 has a matching silhouette within the existing MIN_COVER / MAX_EXTRA bounds; each expression differs by at least 4 px at detail 1; 3 characters (boy, dad, one companion) in 5 key poses are diffed against reviewed reference PNGs. Performance (manual, device): frame time with boy, 2 companions and moto on a low end phone under 8 ms of draw time (HYPOTHESIS target).

### C.3 Order of work (RECOMMENDATION)
1. Step 1 and 2 of controls (router, multi touch fixes) plus their tests: biggest bug payoff, no visual change.
2. Animation phase 1 (pure model and tests) in parallel, since it has no UI dependency.
3. Controls pilot on RUN (step 5) and animation phase 0 (arm swing bridge) for a first visible result on the owner's phone.
4. Owner checkpoints (NEEDS USER DECISION): approve the joystick and button feel on device; approve the 16 bit rig look on one character; approve the one moto design.

## Decisions needed from the owner (summary)
1. Keep "tap anywhere = jump" as a toddler option in RUN? (A.2)
2. Does the boy keep auto-forward in RUN, or does the stick move him both ways? (A.2)
3. Default hand layout and where the mirror toggle lives (A.1).
4. Space and Dive: relative joystick or absolute follow finger; Monsters: aim by tap or stick + FIRE (A.2).
5. Show verbs ("JUMP", "SALTAR") under buttons as learning hooks? (A.1)
6. 16 bit arms: one segment (pixel faithful) or two segments (B.4).
7. Confirm what "detail 1 vs 2/4" maps to in code before phase 1 (B.0).
