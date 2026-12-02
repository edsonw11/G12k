# Papai Vai Me Levar à Escola

A small, fast 2D pixel art Android game for children aged 4 and 5. First the boy picks **who takes him to school**: dad, mom, one of the two grandmas, grandpa, the aunt or cousin Pedro. Then they run to school: they collect fruits and coins, bounce on funny monsters, fly on springs, dash on boost pads, cross the street on green, and, with enough fruits, **drive on in an electric pickup** on a road with curves and hills. With 6 golden **plane tickets** from the road they stop at the **airport**, **fly a plane** over a river (dodging mountains, birds and balloons), **land**, and take a **jeep** on a dirt road to school. About 2 to 3 minutes, no game over.

The original brief is [analiseDeMercado.md](analiseDeMercado.md). Mario and Sonic are used only as references for pace and mechanics (no characters, sprites or music copied). The pickup is an angular electric truck drawn here, without any brand name or logo.

## How to play (no reading needed)

**Title screen**: the whole family walks in a row holding hands, the boy between mom and dad.

**v4.3: 5 phases, random adventures, weather, the world, 16 / 32 bits**
- **5 phases** ("FASE 1" ... "FASE 5"). At the school the button says **PRÓXIMA FASE**; after phase 5 it says JOGAR NOVAMENTE. The phase reached is saved; on the title the orange **FASE n** chip picks any unlocked phase. Each phase is harder (more traffic, more zombies, monsters and boxes).
- **Random adventures**: every phase draws two adventures on foot from 11 (bottle climb, taxi driver, police car buttons, farm ride with horse cart / ox cart / tractor, city ride with bike / tricycle / motorbike / monster truck / super pickup, rope bridge with fish, monster hunt, boat trip to the Statue of Liberty, scuba diving, spaceship to another galaxy and back to Earth, walk on the Moon with the rover and the moon truck), never the ones just played. The plane or helicopter flight comes with the airport. **Phase 5** ends with the boss (Doutor Parafuso) at the school gate.
- **The police fine** is a scene: the officer gets out, the family gets out, the ticket, a tow truck takes the car away, and they go on foot.
- **Weather**: day, sunset, night (stars, moon), rain, snow, storm with lightning, on foot and in the cars. **The car roads** bend and climb differently every trip.
- **Famous places** far behind the houses, 4 different ones every trip (Eiffel Tower, Colosseum, Statue of Liberty, New York, Big Ben, pyramids, Christ the Redeemer, Pisa, Sydney Opera, Taj Mahal, Great Wall, Mount Fuji, Sagrada Família, Arc de Triomphe, Dutch windmills, Golden Gate): the name shows and the voice says it in English and Spanish.
- **The map (v4.6)**: after the picker comes the **map of the phase**, a winding path like a console overworld. Every thing the child plays is a numbered pad on it, in the order of the day: ACORDAR, MANHÃ (from phase 2), RUA (house to the park), the first adventure, RUA 2 (park to the school: pickup, airport, jeep), the second adventure, ESCOLA (the traffic light crossing, the boss in phase 5, the school door), AULA (one learning screen), ALMOÇO, NOITE (DORMIR, dinner first in phase 5). **Nothing starts by itself in the middle of anything.** Hold the big arrow (or a finger on the path) and the boy walks with his companion along the path; let go and he stops; on a pad the big **ENTRAR** button plays it. A finished pad gets a flag, a cheer and coins; any finished pad can be played again (coins, no new flag). Left alone the two put on little shows (somersault, dance, wave...). All pads flagged: FASE n COMPLETA! and the next map. Progress is saved at once: closing the app and opening it again returns to the map. The house chip (SAIR) inside a pad goes back to the map without a flag; on the map it goes to the title. **The child must do the task to go on**: the hand shows what to do, the screen never finishes by itself. See [docs/MAP_FLOW.md](docs/MAP_FLOW.md).
- **16 BITS / 32 BITS** chip on the title (remembered): 32 bits draws at twice the resolution with smoother sprites made by tools/hd_upscale.py.
- Every vehicle shows who is inside (pickup and little car rear windows, jeep, plane, boats, rocket dome).

**Bonus screens (v4.1)**: the morning of phases 2 to 5 has **one routine task** (breakfast first, then the others in turn) (brush the teeth, make the bed, take a shower, comb the hair, get dressed for the weather, breakfast/lunch/dinner with healthy food, feed the dog/cat/both). At the school comes one learning screen, for example an **English or Spanish** one (5 mixed rounds: listen and tap the picture, learn a word, tap the balloon of a color, count apples, match a phrase like GOOD MORNING / BUENOS DÍAS; the phone voice says each word, then the Portuguese one). The memory game and the car puzzle are school screens too (their power only lasts into the next run). Every screen shows a pointing hand after 4 s without progress and helps by itself after 18 s, so it can never be failed. Each one gives 5 coins. The screens shown last time are left out of the next pick, and the pick changes every time the app opens.

**Who takes me?** After JOGAR, seven cards: PAPAI, MAMÃE, VOVÓ, VOVÓ, VOVÔ, TIA, PEDRO (drawn from family photos). Each one reacts in their own way: the grandmas shake with fright and say "AI, MEU DEUS!" on springs and boosts, grandpa holds his back after a bump ("AI, MINHAS COSTAS!"), the aunt cheers. Every new ride starts with the catchphrase: "É ISSO AÍ, NÉ FILHO?" "NÉÉÉ, PAPAI!" (NETINHO for the grandparents, SOBRINHO for the aunt, PRIMO for Pedro).

**With cousin Pedro** the two boys get up to mischief: they knock over trash cans (a cat jumps out), ring doorbells and run (the neighbor opens the door: "EI, MENINOS!"), spin their shirts like helicopters (white tank tops underneath) and ride a tricycle together.

**Police!** In the pickup, three bumps in a short time bring a police car behind you: siren, red and blue flashes and the police car in the rear view mirror. Drive well (or stop at the red light) to get away ("UFA!"). Bump again and it is a ticket ("MULTA!", 10 coins): the pickup is taken away and they go on foot. With 8 more fruits a little pistachio green car is waiting, and they drive again.

**On foot** (side view, they run by themselves):
- **Tap = jump** (hold for a higher jump).
- **Land on** the zombie, the monster or a crate: they puff into stars or break, and coins come out. The dog is only jumped over.
- **Springs** launch them high (fruits up there), **blue arrows** give a speed boost.
- A bump costs up to 3 coins, which **scatter and can be caught again**. The raccoon takes 5 coins if not jumped over (or stomped: then he drops his coins).
- **Crossing**: they stop on their own, tapping presses the button, and they cross only on green (automatic after 5 s).
- **Fruit meter** (top left): at **12 fruits** the pickup is unlocked ("UAU!"). After the crossing it is waiting with flashing lights; they jump in.

**In the pickup** (behind view, the road bends and climbs):
- **Tap the left half or the right half** to change lane (arrows show it at the start).
- Catch coins and fruits; avoid cones and cars (a bump = a spin and up to 3 coins); ramps make the truck jump; blue pads boost.
- At the red light the truck stops by itself and goes on green.
- Catch the golden **tickets** (ticket meter, top left). With **6 tickets** "AVIÃO!" shows and the pickup stops at the airport. Without them it drives past the airport to the school.

**In the plane** (same left/right taps): take off from the runway, fly over the river, dodge mountains, birds (they swing between two lanes) and hot air balloons, catch the coins in the sky, glide down and land ("POUSO!").

**In the jeep**: a dirt road with sharper curves and steeper hills; avoid the rocks (or jump them on a ramp) up to the school.

Without 12 fruits they keep running to school through a final neighborhood. At school the boy runs to the door, confetti, "MUITO BEM! VOCÊ CHEGOU À ESCOLA!", fruits and coins, and a big **JOGAR NOVAMENTE** button. Top right: sound on or off (remembered). Back: to the title, then out.

## Install on the phone

1. Send the APK to Telegram: `bash scripts/send-apk.sh` (shows the chat, asks `[y/N]`).
2. On the phone, tap the file in Telegram, download it, tap it again and install. Allow "install unknown apps" for Telegram when asked.
3. New versions install over the old one (same signing key, higher `versionCode`).

The APK is in **`dist/papai-escola-v<version>.apk`**.

## Make a new version

```
# 1. change the code or tools/gen_assets.py (art and sounds)
# 2. bump gameVersionCode and gameVersionName in android/app/build.gradle
bash scripts/build-apk.sh      # assets + rule tests + release APK into dist/
bash scripts/send-apk.sh       # optional: Telegram
```

Needs JDK 17+ and the Android SDK at `~/Android/Sdk` (the same setup as FINANCE-GOAL-1300K). Gradle runs from the wrapper. Only the rule tests: `bash scripts/test.sh` (plain Java, takes a second); `bash scripts/test.sh --only=TaxiStageTest,ChapterTest` runs just the listed test classes and skips the Python checks.

## Technology and why

| Choice | Why |
|---|---|
| Native Android, Java, one `SurfaceView` with a fixed 60 Hz loop | Godot is not installed on this machine. A Canvas game needs no engine, no WebView, no libraries: **APK 0.8 MB**, starts instantly, works on old phones (minSdk 21, Android 5). |
| The scene is drawn at 180 px high, then scaled up without smoothing | Real pixel art look at any resolution. The width follows the screen (240 to 420 px), so 4:3, 16:9 and 20:9 all fill the screen with nothing cut off. |
| Art and sounds generated by [tools/gen_assets.py](tools/gen_assets.py) (Python + Pillow) | All original. Characters are text pixel maps, so the style stays consistent. The boy follows the reference photo: brown hair, red jersey with a blue stripe, black shorts, blue sneakers, plus a yellow backpack. The music is an original chiptune loop, and the effects are synthesized. |
| No permissions, no internet, no ads, no purchases | Checked with `aapt2 dump badging`: zero `uses-permission`. |

Code map (`android/app/src/main/java/com/g12k/papai/`):

```
Game.java          rules on foot, the companion picker, speech bubbles, pranks, vehicle hand overs, police ticket, the ending (no Android classes: tested on a plain JVM)
Drive.java         the vehicle courses (pickup, little green car, plane, jeep) and the police chase: segments with curves and hills, lanes, items, traffic, red light, take off and landing (no Android classes)
Renderer.java      draws the side view, HUD and screens
DriveRenderer.java projects the courses (pseudo 3D): road, river and runway, dirt road; things in the sky
GameView.java    loop, touch, scaling, screen notch margins
Sounds.java      three music loops, 26 effects, engine and siren loops, engine sound that follows the speed, mute
PixelFont.java   5x7 pixel font with Portuguese accents
MainActivity     full screen landscape, Back, saves the mute choice, the phase, the map flags and the coins
MapState.java    the chapter map rules: nodes, flags, next node, replays (MapWalker: hold to walk, MapIdle/IdleAnimPicker: idle shows, MapLayout: geometry; no Android classes)
MapView.java     draws the map (MapArt: chapter backdrops and pad icons)
FontOrder.java   generated by gen_assets.py
```

## Test report (v4.0, 2026-11-27)

**Rule tests** (`bash scripts/test.sh`): 75 JVM test files (`tests/*Test.java`) plus the Python rule checks in `tools/`, all passing.
- With each of the 7 companions the bot reaches the school (162 to 166 s).
- The catchphrase on every new ride; the grandmas get scared, grandpa hurts his back.
- Police: 3 bumps bring the police, driving well gets away, more bumps mean a ticket, the pickup is lost, 8 fruits bring the little green car and they still reach the school.
- Pedro: trash cans, doorbells with the neighbor, shirt helicopter, tricycle, and the school.
- A child who never taps: still finishes in 133 s. All v3 checks still pass (plane, jeep, red light, crossing...).

**Android emulator** (Pixel 7 image, Android 15): picker screen, Pedro run with the new zombies, the police chase with the mirror, the speech bubble and the ticket, checked in screenshots. No crash.

**Not tested:** a real phone and a notched screen.

What comes next is in [ROADMAP.md](ROADMAP.md).

## Dev notes (-dev build only)

The -dev APK shows a faint NOTA button on every screen: it captures the frame and opens a dialog (BUG, IDEIA, AUDIO). Notes are saved in the app external files folder (notes/<time>.txt and .png). The dev menu tab TELAS has BALOES (every speech line, tap to hear it), AUDIO (every sound and voice line) and NOTAS (read, delete, ENVIAR NOTAS zips and shares through a provider declared only in android/app/src/dev/AndroidManifest.xml). In the release build the flag game.dev is false: no button, no panels, no provider.
