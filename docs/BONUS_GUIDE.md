# Writing a bonus screen

A bonus screen is a short mini game, one node of the chapter map (never in the middle of a run). The player is a 4 to 5 year old boy who **cannot read**.
Every bonus is 3 new files and nothing else:

| File | What |
| --- | --- |
| `android/app/src/main/java/com/g12k/papai/XxxBonus.java` | rules, `extends Bonus`, **no `android.*` imports** |
| `android/app/src/main/java/com/g12k/papai/XxxBonusView.java` | drawing, `implements BonusView`, uses only `Pix` |
| `tests/XxxBonusTest.java` | plain JVM test with `main`, uses `tests/BonusKit.java` |

**Never edit any other file.** Other people are editing other bonuses at the same time. The registration in
`Bonuses.java` / `BonusViews.java` is done afterwards by the lead.

## Where it shows

Every bonus is a node of the chapter map (see docs/MAP_FLOW.md): the child walks the marker to the node and taps ENTRAR.
A screen never starts by itself in the middle of anything (`BonusFlow` plays the node, `Game.guardScreen` checks it):

- `Bonuses.WAKE` (ACORDAR): the first node of every phase ("NO DIA SEGUINTE..." from phase 2 on).
- `Bonuses.ROUTINE` (teeth, shower, hair, dress, bed, pets, breakfast): the MANHÃ node of phases 2 to 5 (breakfast in
  phase 2, then the others in turn, never the one of the last morning).
- `Bonuses.SCHOOL` (letters, English, Spanish, math, numbers, memory, car puzzle, pop it): the AULA node, after ESCOLA ("NA ESCOLA!").
- `Bonuses.SECRET` (the pop it screen first, then the learning screens): a secret door of the map (see below), card "PORTA SECRETA!".
- `Bonuses.LUNCH`: the ALMOÇO node.
- `Bonuses.SLEEP` (DORMIR, "BOA NOITE!"): the NOITE node; in the last phase `DINNER` comes first.

`WAKE`, `SLEEP`, `LUNCH` and `DINNER` are in no random pool. Add your kind to the pool that fits it; the kinds never shown
come first, so every kind shows over two full games. The dev menu (BÔNUS page) opens each kind directly.

## ESTOURA A LETRA / ESTOURA A PALAVRA (`Bonuses.POP`)

Balloons, cloud monsters and robots with a letter or a word float up from the bottom (`PopField`, lanes, the answer is always
on screen, never the same item twice). The banner names one ("ESTOURE A LETRA A", "ESTOURE A PALAVRA APPLE"); a tap fires the
confetti cannon (`PopShooter`) at the nearest target, which homes in so a small child always hits what he points at. A right
pop bursts into confetti and the voice says it; a wrong one only wobbles ("TENTE OUTRA") and the prompt stays. 3 right pops make
a round, 2 rounds make the screen (rules from `PopTargetRules`: letters in phases 1 and 2, English words in 3, Spanish in 4, both
in 5). Idle child: after 4 s a hint hand and a glowing answer, after 6 s slower targets, and the prompt is repeated aloud; like
every bonus it waits for the child (the tests turn on `help()`). Files: `PopBonus` (rules), `PopField` (the floating targets),
`PopBonusView`, `PopBonusTest`, `PopFieldTest`; art from `TargetArt`, no new sprite. Dev: `bonus:18`.

## The secret door

A run node (RUA, RUA 2) whose word was completed (`SecretKeys`) makes a small wooden door with a "?" pop out on the map, in the
free band between the two rows of pads (`MapLayout.secretX`, `MapArt.secretDoor`). It is optional and never locks the path.
With the marker standing on its node, a tap on the door plays one random screen of `Bonuses.SECRET` (`BonusFlow.secret`), then
the door wears a gold star and gives `SecretPad.COINS`; it can be played again (coins, no new star). `Game.guardScreen` lets a
door open only its own pool (`SecretPad.announces`). Saved with the map flags (`secret_doors_n`, `secret_words_n`).
Dev: `secret:N` opens the map of phase N with its doors showing; the dev menu phase pages have MAPA COM PORTA SECRETA.

## Not in the flow (kept for the bonus module)

None right now: every bonus is used by the flow above. If one stops fitting the day, take it out of its pool in
`Bonuses.java` but never delete it: keep its classes, view, art and test, keep it in the dev menu and list it here. The
bonuses stay self contained (only the `Bonus` contract, no new dependency on `Game` internals) because they will move to
a reusable bonus screens module.

## Read first

- `Bonus.java`: the base class and its rules (hint after 4 s idle, auto help after 18 s, never fail for good).
- `TeethBonus.java` + `TeethBonusView.java` + `tests/TeethBonusTest.java`: the reference bonus. Copy its shape.
- `Pix.java`: the drawing kit (rect, box, roundBox, ball, oval, poly, line, text, sprite, hand, sparkle) and the sprites
  you may use: `kid0 kid1 kidJump coin star heart dog0 dog1 cat0 cat1 fruit[0..3]` (apple, banana, orange, strawberry)
  and `comp[companion][0..2]`. Sprites are small (about 12x16): draw them with scale 2 or 3.

## Rules

- Screen: `viewW` (240 to 420) x 180 virtual pixels, 1 virtual pixel = 6 real pixels. Everything you place must fit
  in 240 wide: center on `viewW / 2`. The top `Bonus.TOP` (24) pixels are the title bar: draw nothing important there.
- Touch targets at least 24x24 virtual pixels. Taps and drags only (`onDown`, `onMove`, `onUp`, coordinates already
  virtual).
- Lasts about 20 to 40 s for a child who plays, never more than 150 s for one who does nothing.
- Call `progressed()` every time the child makes progress. `progress()` goes from 0 to 1 and never goes back.
- `help()` does one small step for the child (the base class calls it when the child is stuck).
- `showHint()` true means: draw `px.hand(c, x, y)` pointing at what to touch next (wiggle it with `Math.sin(b.time * 8)`).
- Wrong answers never punish: a soft `S_BOING` and a shake, then try again. Right answers: `S_FRUIT`, `S_COIN` or
  `S_UNLOCK`, sparkles. The base class plays `S_HOORAY` at the end and the game draws "MUITO BEM!".
- Use `rnd` (seeded) for every random choice, so each time it looks different: random items, positions, order, colors.
- Text: Portuguese for the title (upper case, at most 38 letters). The font has only
  `A-Z 0-9 ! ? : x + - . , ' ^ ~` and the accented `À Á Â Ã É Ê Í Ó Ô Õ Ú Ç Ñ` (no `¿ ¡`, no lower case).
- Voice: `say("en", "DOG")`, `say("es", "PERRO")`, `say("pt", "CACHORRO")` speaks a word aloud (phone text to speech).
  Use it for every English or Spanish word, and to repeat the word when the child taps the speaker or the picture.
- Sounds (`sound(Game.S_X)`): S_COIN S_FRUIT S_JUMP S_BUMP S_BUTTON S_HOORAY S_BOING S_STOMP S_DASH S_UNLOCK S_HONK
  S_WHOOSH S_BEEP S_TWEET S_TALK_LO S_TALK_HI S_DOORBELL S_MEOW.
- `reward()` returns `Game.POWER_NONE` unless your brief says otherwise.
- Code, comments and names in English. Comments use `:` and never ` - ` dashes. No copyrighted characters or brands.
- Pixel art look: flat colors, 1 pixel dark outline (`px.box`, `px.ball`, `px.roundBox` add it), bright and friendly.

## The test

Your `XxxBonusTest.main` must:

```java
BonusKit k = new BonusKit();
k.contract("name", XxxBonus::new);   // idle child finishes, progress never goes back, title fits, works on 240/320/420
// + tests of your own rules: a right action makes progress, a wrong one does not, etc.
k.finish("XxxBonusTest");
```

## Compile and run (use your own temp folders, never `build/`)

```bash
cd /home/edson-silva/Documents/DowJones/ProjetosPollux/tasks/active/G12Base/G12k
S=android/app/src/main/java/com/g12k/papai
o=$(mktemp -d); javac -d $o $S/Game.java $S/Drive.java $S/Bonus.java $S/Bonuses.java $S/TeethBonus.java \
  $S/XxxBonus.java tests/BonusKit.java tests/XxxBonusTest.java && java -cp $o com.g12k.papai.XxxBonusTest
o2=$(mktemp -d); javac -nowarn -cp ~/Android/Sdk/platforms/android-36/android.jar:$o -d $o2 \
  $S/Pix.java $S/PixelFont.java $S/FontOrder.java $S/BonusView.java $S/XxxBonusView.java && echo VIEW_OK
```

Both must pass. Do not run `scripts/test.sh`, gradle or the emulator.

## Lines and translations

What the people of the game say (speech bubbles, the companion reactions, the card sentences between screens, bonus titles) lives in `android/app/src/main/assets/lines/lines_pt.properties`, `lines_en.properties` and `lines_es.properties` (UTF-8, `key=TEXT`). Portuguese is the game language and the fallback; a key missing in en or es shows the Portuguese text, a key missing everywhere shows the key (never a crash).

To add a line:

1. Pick a key by theme: `companion.dad.spring`, `bonus.meal.title_lunch`, `flow.night.title`, `stage.boat.look_at_the_sea_call`. Allowed first words are in `LinesFilesTest.KEY` (`companion`, `bonus`, `flow`, `game`, `prank`, `run`, `skate`, `stage`).
2. Add the same key to all three files with the text. Upper case, only characters of the pixel font (see `FontOrder`, plus the accented capitals; no `%`, `(`, `)`, `/`, `=`). Placeholders are written `{call}` and must be the same in the three files.
3. Use it in Java with the key written as a plain literal (the test scans for it): `Lines.get("flow.night.title")`, or with values `Lines.get("stage.taxi.lets_go_call", "call", game.who().call)` (pairs of placeholder name and value). In a stage, `talk(0, Lines.get("..."))`.
4. Never build a key by joining strings: `LinesFilesTest` checks that every key used in Java exists in the files and that every key of the files is used.
5. Do not leave the sentence in Java: the same test fails when a literal equal to a moved line comes back.

Pure code reads lines through `Lines` (default: the project files, so plain JVM tests work); `MainActivity` installs the catalog that reads the app assets (`AssetLineSource`, the only Android class of this feature). `CharacterTalk` speaks the text already stored in `Speech.Line`, so a line is translated once, where it is said. The teaching words (`Words`, the three-language word arrays) and the dev menu labels stay in Java.
