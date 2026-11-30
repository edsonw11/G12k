# Writing a special stage

A stage is a longer special part of the journey (60 to 120 s) with its own rules and full screen: the flight, the taxi
driver phase, the bottle climb, the police car, the boss. The player is a 4 to 5 year old boy who **cannot read**.
It must be fun, exciting and not babyish, with real challenges that grow over time, but **no game over**.

Every stage is new files only:

| File | What |
| --- | --- |
| `android/app/src/main/java/com/g12k/papai/XxxStage.java` | rules, `extends Stage`, **no `android.*` imports** |
| `android/app/src/main/java/com/g12k/papai/XxxStageView.java` | drawing, `implements StageView`, uses only `Pix` (and `android.graphics.Canvas`) |
| `tests/XxxStageTest.java` | plain JVM test with `main`, uses `tests/StageKit.java` |

You may add more new files whose names start with your stage name (e.g. `XxxArt.java` for drawing helpers).
**Never edit any other file.** Other people are working on other stages at the same time. The lead registers your
stage in `Stages.java` / `StageViews.java` and hooks it into the journey afterwards.

## Read first

- `Stage.java`: the base class and its rules.
- `Pix.java`: the drawing kit (rect, box, roundBox, circle, ball, oval, poly, line, text, sprite, spriteFlipped, hand,
  sparkle) and the sprites: `kid0 kid1 kidJump coin star heart dog0 dog1 cat0 cat1 fruit[0..3]` and
  `comp[Game.companion][0 standing, 1 running, 2 jump]` (about 12 to 16 wide, 24 to 34 tall; draw them at scale 1 or 2).
  The boy's companion is `game.companion` (`Game.C_PAPAI`, `C_MAMAE`, ... `C_BIA`, `C_TRIO`); for `C_TRIO` draw
  `comp[Game.C_PEDRO]` and `comp[Game.C_BIA]`. `game.who().name` / `.call` give the companion's name and how they
  call the boy ("FILHO", "NETINHO", ...).
- `TeethBonusView.java`: an example of drawing with Pix.

## Rules

- Screen: `viewW` (240 to 420) x 180 virtual pixels, 1 virtual pixel = 6 real pixels. It must look right at 240 and 420.
  Keep the top right 30x26 pixels free (sound button). Draw your own small HUD: coins (`game.coins`) and a progress bar.
- Controls a 4 year old can use: taps, hold, drag. Big touch zones (whole screen halves are best). Show the controls
  with simple arrows or a pointing hand `px.hand(c, x, y)` for the first seconds and whenever the child is idle.
- No game over: a hit costs 1 to 3 coins (`addCoins(-n)`, it never goes below 0), a short wobble and blink. Never restart
  the stage. A child who does nothing must still finish by itself in less than `Stage.MAX_IDLE` (240) seconds:
  the world keeps moving forward, or after some idle seconds help kicks in.
- Rewards: coins (`addCoins(1)`), fruits (`addFruit()`). Feedback on everything: sounds, sparkles, floating text.
- Variety: use `rnd` for every random choice; obstacle patterns, scenery order and positions change every time.
- Talk: `talk(0, "...")` the companion, `talk(1, "...")` the boy, `talk(2, "...")` Beatriz in the trio. Short Portuguese
  lines, upper case, fun. Use them at key moments (start, a near miss, a big win, the end).
- Learning: when it fits naturally, `say("en", "BIRD")` / `say("es", "PÁJARO")` names a thing aloud (the phone speaks).
- `title()` short Portuguese upper case. `progress()` 0..1. Call `finish()` once at the end.
- Text: the font has only `A-Z 0-9 ! ? : x + - . , ' ^ ~` and `À Á Â Ã É Ê Í Ó Ô Õ Ú Ç Ñ` (no lower case, no `¿ ¡`).
- Sounds (`sound(Game.S_X)`): S_COIN S_FRUIT S_JUMP S_BUMP S_BUTTON S_HOORAY S_BOING S_STOMP S_DASH S_UNLOCK S_HONK
  S_SKID S_BREAK S_WHOOSH S_BEEP S_GO S_TWEET S_TALK_LO S_TALK_HI S_DOORBELL S_MEOW S_CRASH S_POLICE.
  Override `engine()`, `engineRate()`, `music()` (0 foot, 1 drive, 2 flight), `siren()` when they fit.
- Code, comments and names in English. Comments use `:` and never ` - ` dashes. No copyrighted characters or brands.
- Pixel art look: flat colors, 1 pixel dark outline (`Pix.OUTLINE`), bright and friendly. Parallax layers for depth.
- Keep the rules testable: expose package-private fields and small methods the test can call.

## Example: the crossing (Stages.TRAFFIC = 16, `stage:16`)

`TrafficLightStage` is the crossing at the school gate, split into small classes (a good model for a stage with more rules):

| File | What |
| --- | --- |
| `TrafficLightRules.java` | the light cycle (cars green, yellow, all red, the walking man), the pair at the curb, looking, VAI, the 3 rounds, hints and help |
| `TrafficLightTraffic.java` | the cars (sedan, hatch, pickup, ice cream van, motorbike, school bus): spawn, stop line, queue, the counter |
| `TrafficLightLife.java` | birds in the sky and on the wire, people and dogs on the far sidewalk, the neighbor who crosses towards us |
| `TrafficLightStage.java` | glue: events to sounds, talk, the word card (PT with EN and ES under it), counting aloud, coins |
| `TrafficLightStageView.java`, `TrafficLightArt.java` | drawing, Pix primitives only (no own bitmaps, so no twins needed); every Art helper has its own 32 bit branch |

How it plays: the left third of the screen looks left, the right third looks right, the middle is VAI. VAI on red is a
wobble back to the curb ("ESPERA O VERDE!", a car honks, that round loses its star) and never a failure. On the walking man
the child looks both ways and taps VAI. The hint hand shows after 3 s idle on the walking man; the companion helps after
12 s idle, after two VAI taps without looking, or from the second walking man missed. Round 2 and 3 have two lanes and the
school bus; round 3 ends at the school gate with 1 to 3 stars. Tests: `tests/TrafficLightStageTest.java` (rules, safety:
no car ever on the zebra while they cross) and `tests/TrafficLightArtTest.java` (the 16 / 32 bit rule for its art).

## The test

```java
StageKit k = new StageKit();
k.contract("name", XxxStage::new);   // idle finishes, progress in 0..1, no negative coins, works on 240/320/420
// + tests of your own rules (a hit costs coins, a pickup gives coins, controls move the player, it gets harder...)
// + a simple bot that plays well and finishes faster than the idle child
k.finish("XxxStageTest");
```

## Compile and run (your own temp folders, never `build/`; do not run gradle, the emulator or scripts/test.sh)

```bash
cd /home/edson-silva/Documents/DowJones/ProjetosPollux/tasks/active/G12Base/G12k
S=android/app/src/main/java/com/g12k/papai
o=$(mktemp -d); javac -encoding UTF-8 -nowarn -d $o -sourcepath android/app/src/main/java $S/XxxStage.java \
  tests/BonusKit.java tests/StageKit.java tests/XxxStageTest.java && java -cp $o com.g12k.papai.XxxStageTest
o2=$(mktemp -d); javac -encoding UTF-8 -nowarn -cp ~/Android/Sdk/platforms/android-36/android.jar:$o -d $o2 \
  -sourcepath android/app/src/main/java $S/XxxStageView.java && echo VIEW_OK
```

Both must pass. Report: the files, the last test lines, how it plays, and anything you could not do.

## Example: the bottle climb (BottleStage)
Moves: walk, jump, climb, and DOWN (big DESCER button bottom left or a swipe down) which drops through the plank to the one below, to dodge toys or step back down; toys roll on the ground and on every plank.
A hit (BottlePenalty) costs 2 coins at most (never below zero), the coins fly off, and for the first 3 hits the companion also stumbles one plank down; never a game over, the idle child still finishes.
Tests in tests/BottleStageTest.java cover the down rules, the penalty amounts, dodging by jump or drop, toys on all levels and the clumsy or idle child finishing.

## Example: helicopter shooting (FlightStage, `stage:1`)
Rules live in small pure classes: LivesRules (3 hearts, 1.5 s blink, heal cap, refill), PopTargetRules (rounds of 3 different answers by chapter: letters, EN words, ES words; wrong target harmless; seedable), PopTarget and PopShooter (cannon, cooldown 0.4 s, aim, foam balls, confetti); FlightStage only glues them.
Drawing is in TargetArt (Pix shapes, so 16 and 32 bits need no new PNG twins) and FlightStageView; the FIRE button sits at `fireX()`, right side, and a tap on a target aims.
Hits of every kind (gate, ground, enemy drone, foam ball) go through one `heartHit()`; the 3rd heart is the crash and restart, coins are never lost, and after 5 crashes the tower helps (soft hits, no enemy fire).
PopTargetRules is reusable for a later bonus screen ("ESTOURA A LETRA" / "ESTOURA A PALAVRA"): create `new PopTargetRules(seed, chapter)`, show `banner()`, call `judge(item)`; do not copy the logic.
Tests: LivesRulesTest, PopTargetRulesTest, PopShooterTest and the shooting part of FlightStageTest (bot fires with the right thumb and steers with the left).
