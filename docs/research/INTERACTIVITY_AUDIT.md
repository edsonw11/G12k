# Interactivity audit: what the child does every 30 seconds

Read from the rules code (headers, step counts, timers) on 2026-11-30. "Actions" are meaningful child actions per 30 s for a
child who plays: a tap that changes something, a drag stroke on a target, a jump, a held steer. Numbers are estimates from the
step counts and the timers in the code (nothing was run on a device), good enough to rank the screens. Verdict:
**ok** = the child acts at least about every 3 s; **mostly watching** = long stretches of animation, voice or waiting
between actions (fewer than about 8 actions per 30 s, or a required wait of 3 s or more after each action).

## Bonuses (the screens behind the pads)

| Bonus | What the child does | Actions per 30 s | Verdict |
| --- | --- | --- | --- |
| WAKE (ACORDAR) | tap the clock, tap the boy, drag the curtains, tap birds, the sun and the clock for 3 joys (fixed 2026-11-30) | 10 to 12 | ok (was mostly watching) |
| TEETH | scrub the brush over dirty teeth, drag the glass | 15 (continuous strokes) | ok |
| BED | tap the boy to wake him (3 s intro at most), tap 3 toys into the box, drag blanket, pillow, teddy, tap the cat (fixed 2026-11-30) | 12 to 14 | ok (was mostly watching) |
| SHOWER | scrub spots, tap the shower, rinse, towel | 15 (continuous strokes) | ok |
| HAIR | 8 to 12 tufts, 2 strokes each | 20 | ok |
| DRESS | drag 6 pieces (socks, shoes and cap in 3 colors to choose from), the boy turns after each (fixed 2026-11-30) | 8 to 9 | ok (was mostly watching) |
| MEAL (café, almoço, jantar) | drag each wished food to each person, twice (dessert) | 8 to 10 | ok |
| PETS | 3 pours, water, meal, pet | 6, with walks in between | ok (borderline) |
| ENGLISH / SPANISH | 5 rounds, one tap each, voice before every round | 8 | ok (borderline) |
| MEMORY | flip cards to find pairs | 12 | ok |
| CAR | drag 6 to 8 pieces to glowing spots | 10 | ok |
| MATH | 3 rounds: tap every object to count it, then the answer; the wait is 2.2 s and the jumping objects can be tapped (fixed 2026-11-30) | 12 to 14 | ok (was mostly watching) |
| NUMBERS | 3 or 4 rounds, one is "pop balloons in order" | 8 | ok (borderline) |
| LETTERS | 3 rounds: answer, then trace the big dotted letter with a finger, a 1.5 s cheer (fixed 2026-11-30) | 8 to 10 | ok (was mostly watching) |
| SLEEP (DORMIR) | pajamas, teddy, blanket, 3 story page taps, lamp | 5 to 6, long scenes | mostly watching |
| POP (new) | tap balloons: 6 right pops, wrong ones allowed | 10 to 14 | ok |
| LUNCH / DINNER | same as MEAL | 8 to 10 | ok |

## Stages and rides

| Stage | What the child does | Actions per 30 s | Verdict |
| --- | --- | --- | --- |
| RUA / RUA 2 (the run) | jump taps over things, hold for dash and boosts, pranks | 10 to 15 | ok |
| DRIVE (truck, fusca, jeep) | steer and hold | continuous | ok |
| FLIGHT (plane) | flappy taps, then landing and braking hold | 30 | ok |
| HELICOPTER | flap taps plus FIRE or tap on targets | 35 | ok |
| TAXI | hold to go, honk, stop in glowing zones, 4 rides | 6 to 8, autopilot drives | ok (borderline) |
| BOTTLE | walk, jump, climb, drop down | 20 | ok |
| BOSS | tap to throw, hold to dodge | 20 | ok |
| MONSTERS | tap every monster, 2 or 3 taps for big ones | 25 | ok |
| BRIDGE | walking is automatic, one jump tap per hazard, plus tapping the leaping fish and the gulls for coins (fixed 2026-11-30) | 10 to 14 | ok (was mostly watching) |
| FARM_RIDE | hold to go, tap to hop, bell button | 8 | ok (borderline) |
| CITY_RIDE | hold to go, tap to jump, ramps | 8 | ok (borderline) |
| BOAT | flappy taps over obstacles | 25 | ok |
| DIVE | flappy strokes | 30 | ok |
| SPACE | drag the ship, lasers fire by themselves | continuous drag, 0 shots | ok |
| MOON | one tap per 3 to 4 s event, low gravity walking is automatic | 8 | ok (borderline) |
| TRAFFIC (semáforo) | per street: tap each passing car to count it (the voice says the number), look left, look right, tap VAI (fixed 2026-11-30) | 10 to 12 | ok (was mostly watching) |
| FINE / FINE_FUSCA | cutscene of about 21 s with 7 tap beats (wave, open the door, stamp the ticket, honk, press the hook, send it off, goodbye); an idle child is assisted after 7 s per beat (fixed 2026-11-30) | 9 to 11 | ok (was 0 required) |
| SKATE (Pedro) | optional hops and tricks inside the run | 8 | ok (borderline) |

## The weakest 8, with a one line fix (all 8 implemented on 2026-11-30, see the table rows above)

1. FINE and FINE_FUSCA (0 required actions in 21 s): make each of the 7 steps wait for one big tap (stamp the ticket, press the tow hook, wave to the officer).
2. WAKE (4 to 5 actions, long animations): let the clock, the sun and the birds each take a tap that makes a happy sound, and shorten the stretch after the curtains.
3. BED (long intro, 3 drags): skip the jump out of bed after 2 s or let a tap on the boy make him jump; add a tap on the cat or toys to tidy them.
4. TRAFFIC (waiting between actions): count the passing cars by tapping each one (the voice already counts them), so the waiting turns into play.
5. MATH (4 to 5 actions, 3.4 s wait): let the child tap every object to count it (each tap lights it and the voice says the number) before choosing the answer.
6. LETTERS (4 to 5 actions, 3.2 s wait): add a "trace the big letter with a finger" step and cut ADVANCE_AT to 1.5 s once the answer is right.
7. BRIDGE (4 to 6 actions): add tappable fish and seagulls that give coins on a tap, between the jumps.
8. DRESS (4 to 5 actions): offer 2 or 3 pieces of every kind (shirt colors, shoe types) so every piece is a choice, and the boy turns when each lands.

Also borderline and worth a second look: SLEEP (a long scene with 3 page taps), PETS, TAXI, FARM_RIDE, CITY_RIDE and MOON.
The map itself is one hold or tap per node and is meant to be calm; the pad hint hand appears after 4 s idle.

## What was built for the weakest 8 (2026-11-30)

Each screen got one small pure rule class with its own tests, a thin hook in the screen rules and drawing only in the view.
Hints and assists stay kind: nothing can be lost for good, an idle child is always helped (stages assist by themselves, bonuses
keep their rule that only `help()` in the tests finishes the screen, the game shows hints).

| Screen | New pure rules | What the child does now |
| --- | --- | --- |
| FINE | `FineBeats` | the scene stops on 7 glowing targets; a tap goes on, hint hand after 2 s, assist after 7 s |
| WAKE | `WakeFriends`, `TapTargets` | birds fly through the room, the sun and the stopped clock are tappable; 3 joys end the cheer (shorter stretch, pause and cheer) |
| BED | `ToyTidy`, `TapSpot` | tap the boy to make him jump, tidy 3 toys into the box (a third of the progress), tap the cat for a meow |
| TRAFFIC | `CarCounter` | tap the passing cars (the near and far lane, forgiving boxes), each wears its number and the voice counts |
| MATH | `CountTaps` | tap every object to count it before the buttons work (a tap on a button first only calls to count); MORE keeps its two cards |
| LETTERS | `LetterShapes`, `LetterTrace` | after the right answer, trace the dotted 5x7 letter; after 8 s without a finger the child goes on |
| BRIDGE | `BridgeTaps` | fish and gulls come every 2 to 4 s and give a coin on a tap; a tap near a gap still jumps |
| DRESS | (rules in `DressBonus`) | 6 kinds: socks, shoes and cap offer 3 colors, the choice is what the boy wears, he turns around after each piece |

Still borderline and worth a second look later: SLEEP, PETS, TAXI, FARM_RIDE, CITY_RIDE and MOON.
