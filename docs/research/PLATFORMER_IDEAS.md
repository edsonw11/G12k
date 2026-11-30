# Platformer ideas: levels, animations and dynamics

Research notes from general knowledge of classic side scrolling platformers (barrel and jungle style games, plumber style
overworld games). Only generic mechanics are used: no characters, art, names or music are copied. Everything is
adapted to this game: a 5 year old, no reading, one tap, never a hard game over.

State of the game (read from README, ROADMAP, STAGE_GUIDE, BONUS_GUIDE, Stages.java, Bonuses.java, Powers.java):
- On foot run (Game.java, Renderer.java), 15 stage kinds in Stages.java (bottle, taxi, farm ride, city ride, bridge,
  monsters, boat, dive, space, moon, flight, fine, boss), 18 bonus kinds in Bonuses.java, 2 powers (magnet, shield).
- Stage and bonus contracts: new files only, `extends Stage` / `extends Bonus`, no `android.*` in rules, tests with
  StageKit / BonusKit. The lead registers in Stages.java, Bonuses.java and the view lists.
- docs/MAP_FLOW.md does not exist yet: the overworld map (flags, hold to walk, idle animations) is being built by another
  agent. Ideas that touch the map are marked MAP and must wait for that file.

Rules that stay: one tap to jump, screen halves to steer, no game over, boys never shirtless, no brands or copyrighted
characters, text only in the font set, code and docs in English, UI in Portuguese. Effort: S = about a day,
M = a few days (new stage or bonus with test), L = a week or more.

## 1. The 15 ideas

### 1. Character idle animations and reactions
- Original: the hero shows personality when the player stops (looks around, yawns, taps a foot) and reacts to events.
- Ours: after 3 s still, the boy looks left and right, then scratches his head; after 8 s he sits on the backpack. At
  night he yawns and rubs his eyes. Victory dance (spin and thumbs up) at the school door and after a stomp chain.
  Stumble: a wobble with a star ring on a bump. Each companion has their own idle (grandma fans herself, aunt claps).
- Teaches: emotions and body words, EN/ES by voice ("SLEEPY", "SUEÑO").
- Effort: S to M (needs a few new frames per sprite in tools/gen_assets.py and tools/hd_art.py).
- Touches: Game.java (idle timer, reaction hooks), Renderer.java, Pix.java sprites, Companion.java, FamilyArt, BoyArt.
  The map agent also does idle animations: share the same helper (one `IdleAnim` class) to avoid two systems.
- Risks: more sprite frames in 16 and 32 bit; keep the idle from fighting the run cycle; never shirtless when stretching.

### 2. Collectible letter set: spell a word across a level
- Original: four letters hidden along a level, collect all in order for a bonus.
- Ours: the word of the day (ESCOLA, PAPAI, MAMÃE, CASA, SOL, LUA) floats as big letters over the run, one at a time and
  in order. A letter HUD at top left shows the slots, grey until caught, and the voice says each letter (PT, then the
  word in EN/ES when complete: SCHOOL, ESCUELA). Complete word gives a confetti burst and 10 coins. A missed letter
  circles back later in the same level, so the word is always completable.
- Teaches: letters, spelling, first words, recognizing a word shape.
- Effort: M.
- Touches: new `LetterTrail` helper used by Game.java on foot first, then by stages (CityRideStage, FarmRideStage);
  Words.java and WordArt.java already exist and give the word list and drawing. Reuses LettersBonus voice lines.
- Risks: HUD crowding with the fruit meter; letters must be big and slow; font has no lower case (fine, upper only).

### 3. Secret bonus door hidden in a level
- Original: a hidden barrel or door sends the player to a small optional bonus room.
- Ours: a curious door, a hole in a hedge, a toy chest or a fridge appears at the edge of a run, shaking a little. Tap
  or jump into it to enter a 15 s bonus pad room (coin rain, a bouncing cloud room, a pet party). Never required,
  never punishing, back to the run exactly where it was left.
- Teaches: curiosity, exploration, noticing details, counting coins.
- Effort: M.
- Touches: new `SecretRoomStage` (stage contract), a spawn hook in Game.java, the BONUS_GUIDE "not in the flow" list is
  empty so rooms are a new kind. MAP: the map can show a small star on levels whose secret was found.
- Risks: the run must pause cleanly and resume; rooms must not trigger inside a bonus stop (rule: never in the middle of
  a phase for the day bonuses, but this one is an optional detour, so it needs an explicit exception in BonusFlow).

### 4. Cannon launch segments
- Original: a barrel cannon that launches the hero along a chain of cannons.
- Ours: playground pipes or soft pillow cannons ("TCHIBUM!"). Tap to enter, it rotates, tap again (or auto after 3 s)
  to fly to the next one over a gap full of coins. Missing the next cannon just drops softly onto a trampoline.
- Teaches: timing, cause and effect, counting the cannons (1, 2, 3).
- Effort: M.
- Touches: new stage `CannonStage` or a segment type inside Game.java run; reuse the spring code in Game.java.

### 5. Rolling vehicle rides (mine cart style)
- Original: a cart on rails, jump and dodge on a fixed track at speed.
- Ours: a toy wagon on a farm rail, a sled on a hill, a shopping cart in the supermarket aisles (no brand), a roller
  coaster at the amusement park. The vehicle runs by itself, tap jumps gaps, hold ducks under signs.
- Teaches: rhythm, counting stops, words for places and parts (WHEEL, RUEDA).
- Effort: M.
- Touches: new stage `CartRideStage`; reuses FarmRideStage track code and CityRideArt wheels.
- Risks: too similar to existing farm and city rides; make the track vertical (up and down hills) to feel different.

### 6. Rope and vine swinging
- Original: grab a swinging vine, release at the right time to reach the next one.
- Ours: playground rope swings, a clothesline, a beach palm rope. The boy holds a rope while it swings, tap releases
  toward a ledge. Missing lands in a soft haystack or a splash, 1 coin lost at most, then back on the ledge.
- Teaches: timing, left and right, pendulum feel, words (ROPE, CUERDA).
- Effort: M to L (physics of the swing).
- Touches: new stage `SwingStage` (plus art); could reuse BridgeStage background.
- Risks: harder timing than the one tap rule; auto release after the second swing as help.

### 7. Animal buddy rides with a power
- Original: a rideable animal that gives a special move (faster, higher jump).
- Ours: the family dog (fast run, sniffs out coins), a pony at the farm (high jump), a turtle at the beach (safe over
  water), a goat on hills (bounce). The buddy waits in a crate or a field, tap to ride, a bump makes the buddy run away
  (not hurt) and the boy keeps going. The animal appears on the map as a friend icon after rescue.
- Teaches: animal names EN/ES, kindness to pets (feed it after the level).
- Effort: M.
- Touches: Powers.java (new `RIDE` power with a timer), Game.java, FeedPetsBonus (feeding follows the ride), Pix.java
  dog and cat sprites.

### 8. Slippery and bouncy surfaces
- Original: ice slides, bouncy mushrooms or tires.
- Ours: wet floor after the rain (slides a little), sofa cushions and trampolines (bounce higher), sand dunes (slow),
  soap bubbles in the bath area. Surface changes are shown by color and a puff when stepped on.
- Teaches: cause and effect, textures (WET, SLIPPERY, SOFT), weather link to existing Weather.java.
- Effort: S.
- Touches: Game.java (surface tag on the run and a friction/jump multiplier), Weather.java rain sets puddles,
  Renderer.java draws puddles. Springs already exist.
- Risks: unexpected sliding frustrates a 5 year old: keep the slide very short and never toward a hazard.

### 9. Moving platforms
- Original: platforms that slide, rise, or fall slowly.
- Ours: school lifts, a ferry on the river, floating logs, a hot air balloon basket, a cloud. They wait for the boy and
  start only after he lands (never carry him into danger).
- Teaches: up and down, near and far, counting (3 floors).
- Effort: M.
- Touches: Game.java platform list, BridgeStage (logs), BoatStage (ferry); new art in PlaceArt.
- Risks: collision rules on the single tap jump; keep platforms wide and slow.

### 10. A trail of coins that shows the path
- Original: a line of bananas shows the route, jumps and secrets.
- Ours: coins and fruits form arrows, arcs over gaps and a ladder up to a high spring, so the child learns where to jump
  by looking, not by reading. A short gold glow marks the first coin of a secret route.
- Teaches: visual guidance, shapes (arc, line, zigzag), counting each trail.
- Effort: S.
- Touches: Game.java run generation (placement patterns), Level.java, Thing.java. No new art.

### 11. Checkpoints and a level clear card
- Original: a midway marker; a card at the end counts the items collected.
- Ours: a crayon flag or a bus stop sign midway; a soft reset point if the boy falls into water or a pit. At the end a
  card shows the coins, fruits, stomps and letters as big icons filling in one by one with a counter voice
  ("UM, DOIS, TRÊS" then EN and ES), and up to 3 stars (always at least 1).
- Teaches: counting, comparing, number words in three languages.
- Effort: S.
- Touches: Game.java end panel (now JOGAR NOVAMENTE / PRÓXIMA FASE), Renderer.java, a new `ClearCard` helper class.
- Risks: a card that blocks the child from going on; the card must auto advance in 6 s and be skippable by tap.

### 12. Map secrets (MAP)
- Original: hidden paths and alternate exits on the overworld.
- Ours: a wobbling bush, a cracked rock or a sparkling tree on the overworld map; holding the walk button near it opens
  a short path to a flower garden with a coin shower or a secret level. Marked with a small star after the first visit.
- Teaches: curiosity, memory of places, names of nature in EN/ES.
- Effort: M.
- Touches: depends on docs/MAP_FLOW.md (not yet written), SecretRoomStage from idea 3.

### 13. World themes, a boss per world and time of day
- Original: each world has its own theme and a boss; levels may change from day to night.
- Ours: worlds follow the story places: School Day (city), Farm, Beach, Space. Each ends with a friendly boss on the
  Boss stage (Doutor Parafuso, a grumpy crab, a space robot) who is solved by taps, not harmed. A time of day clock moves
  from morning to night across the five phases (Weather.java already has day, sunset, night).
- Teaches: places, day parts (MORNING, MAÑANA), cause and effect.
- Effort: L.
- Touches: PlaceTheme.java, SceneTheme.java, Weather.java, BossStage.java, Chapter.java, MAP (world nodes).

### 14. Underwater levels with currents
- Original: swimming levels with currents that push the hero along.
- Ours: extend DiveStage with gentle current streams that carry the boy past fish; tap to swim up, current lines show the
  direction. Fish named by voice (FISH, PEZ). A turtle friend is the ride in idea 7.
- Teaches: sea animals, directions (up, down, left, right).
- Effort: M.
- Touches: DiveStage.java, DiveArt.java; no new files if kept inside DiveStage (allowed as lead owned change).
- Risks: DiveStage is already a good fit; keep currents slow and visible.

### 15. Friendly sidekick called with a tap
- Original: a partner who can be switched in, with a team move.
- Ours: the companion (dad, mom, grandma, aunt, Pedro) has a one use "call" button after a stumble: tap and they come
  with a special help (dad lifts him over a gap, mom heals 3 coins, Pedro makes a prank that clears monsters). A big,
  readable icon of the companion face. Recharges by collecting 10 fruits.
- Teaches: asking for help, family members, kind teamwork.
- Effort: M.
- Touches: Game.java (companion hooks already exist for reactions), Companion.java, Powers.java (a `CALL` slot), HUD.
- Risks: HUD size; the call must never be required to pass.

## 2. Prioritized top 5 and order

| # | Idea | Effort | Why this order |
|---|---|---|---|
| 1 | 1. Idle animations and reactions | S to M | Makes the game feel alive at once, helps the map agent, no balance risk |
| 2 | 10. Coin trail guide | S | Free teaching of the path, improves every existing stage, almost no art |
| 3 | 11. Checkpoints and clear card | S | A satisfying end and a counting lesson; safe and visible |
| 4 | 2. Letter set (ESCOLA) | M | Strongest educational payoff and fits the school theme; uses Words.java |
| 5 | 3. Secret bonus door | M | Rewards curiosity; after the map secrets (idea 12) it gives the map its first extras |

Clashes with the rules (handle with care or skip):
- Idea 4 (cannons) and idea 6 (swing): rely on exact timing, which clashes with "one tap, no frustration". Only with
  auto fire and auto release defaults.
- Idea 8 slippery: a slide into hazards would feel like punishment. Keep very short and never toward a hazard.
- Idea 15 sidekick: must never block passing; the call is a bonus, not a gate.
- Idea 3 secret door: day bonuses are never shown in the middle of a phase, so the secret room needs a clear exception
  and must pause and resume the run without losing progress.
- Idea 1 idle: no shirtless stretching; keep the red jersey and shorts in every pose. No brand logos on boxes, carts or
  shops in idea 5 (shopping cart: use a plain cart, no store name).

## 3. Mini specs for the top 5

### Spec 1: Idle animations and reactions
- Inputs: the run state in Game.java (time without input, last event), `game.companion`, the weather and time of day.
- Rules:
  - Idle states: stand (0 to 3 s), look around (3 to 6 s), scratch head or yawn (6 to 10 s), sit on the backpack (over
    10 s). Any tap or movement returns to stand at once.
  - Night or a late phase: yawn and sleepy eyes instead of the backpack sit.
  - Reactions: victory dance (spin plus thumbs up, 1.2 s) after a stomp chain of 3 and at the school door; stumble
    (wobble plus a star ring, 0.6 s) after a bump; the companion reacts on their own timer (grandma fans herself).
  - The map uses the same `IdleAnim` states when the boy stands on a flag.
- Win and idle behavior: nothing to win; the idle animation must never block control or delay the run.
- Teaching moment: the voice names the action once per game: "SLEEPY", "SUEÑO" when the boy yawns at night, "DANCE".
- Test ideas: a new `IdleAnimTest` with a fake clock: the state machine moves in the order above, a tap resets it, night
  picks the yawn, a stomp chain of 3 triggers the dance, an idle child still finishes the stage in under `Stage.MAX_IDLE`.

### Spec 2: Coin trail guide
- Inputs: the run placement code (Game.java, the stages that spawn items), `rnd` seed.
- Rules:
  - Patterns: line (flat), arc (jump), zigzag (two lanes), ladder (up to a spring), gold start coin (secret route).
  - Each pattern shows its first coin 40 virtual pixels before an obstacle so the child sees it in time.
  - Coin cap per level (for example 40) so rewards stay balanced; the extra patterns replace single scattered coins.
- Win and idle behavior: following the trail never needs a perfect jump; a child who ignores it still finishes.
- Teaching moment: counting each trail (voice counts when the last coin is caught: "ONE, TWO, THREE ...") and shapes.
- Test ideas: patterns never spawn inside a hazard, the arc height fits the maximum jump height, the coin count per
  level stays below the cap over 200 seeds, a bot that follows the trail never misses a jump that a bot that ignores it
  also makes.

### Spec 3: Checkpoint and clear card
- Inputs: the run progress (0..1), items collected (coins, fruits, stomps, letters), `game.companion`.
- Rules:
  - A checkpoint flag appears at 50 percent of a stage; reaching it saves the position, and a fall (water, pit, bump
    chain) returns to the flag with at most 3 coins lost.
  - At the end the card shows icons filling in one by one (0.4 s each), then 1 to 3 stars: the first is always given,
    others for 10 coins and for all fruits of the level. The card auto advances after 6 s or on tap.
- Win and idle behavior: an idle child sees the card complete by itself and the next button already glowing.
- Teaching moment: the numbers are spoken in PT, then EN and ES ("THREE", "TRES") as each icon fills.
- Test ideas: the stars never fall below 1, a restart at the flag keeps progress, the card auto advances in 6 s, the
  counts match the game state, works at widths 240 / 320 / 420.

### Spec 4: Letter set (ESCOLA)
- Inputs: the word list in Words.java, `rnd` for the word of the day, tap or touch to collect (the boy runs through).
- Rules:
  - The slot HUD at top left shows N empty boxes; each caught letter fills its slot with a pop. Letters appear in order
    only (the next letter is always the next to catch).
  - A missed letter loops back after 8 s (never lost); at most 2 letters on screen at once.
  - Completing the word gives a burst, 10 coins, and the voice says the word in PT, EN, ES.
  - If the child never catches a letter, the final letter appears right in front of the boy near the end (help).
- Win and idle behavior: a pointing hand shows the next letter after 4 s without progress, like the bonus screens.
- Teaching moment: each letter is spoken on catch; the full word is shown big and spelled once at the end.
- Test ideas: the order is enforced, the missed letter returns, an idle child still gets the word in under 240 s, the
  word fits in the HUD at 240 px width, only letters in the font set are drawn.

### Spec 5: Secret bonus door
- Inputs: a tap on the door or a jump into it; the door spawns off the main path (above a hedge, behind a tree) with a
  gold sparkle and a small shake after 2 s in view.
- Rules:
  - At most 1 door per phase, in 40 percent of runs; never in the last 15 percent of a stage.
  - Entering swaps the screen with a short iris transition (Transition.java) to a 15 s room (coin rain, bouncing clouds,
    a pet party), then returns to the exact run position.
  - Leaving early is allowed (a big "back" door button).
- Win and idle behavior: a child who does nothing in the room gets all coins collected by the magnet after 10 s.
- Teaching moment: a word of the room is named in EN and ES (CLOUD, NUBE; PARTY, FIESTA).
- Test ideas: the run position and coins survive the round trip, at most one door per phase over 200 seeds, the door
  never spawns in the last 15 percent, idle exit still finishes, the room fits 240, 320 and 420 widths.
