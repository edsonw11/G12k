# The map flow

The owner's rule: nothing may start by itself in the middle of what the child is playing. So the whole day is a map,
like a console overworld, and everything the child plays is a node of it.

## Screens

TITLE (tap) → PICK (who takes me) → MAP of the phase → a node (PLAY) → back to the MAP with a new flag → ... → all nodes
flagged → END card (FASE n COMPLETA!, PRÓXIMA FASE) → the next MAP. After the last phase: VOCÊ COMPLETOU TUDO! and
JOGAR NOVAMENTE (every flag goes, phase 1 again).

## Nodes (Chapter.nodes, NodeKind + Node)

| # | Node | Plays |
| --- | --- | --- |
| 1 | ACORDAR | WAKE bonus ("NO DIA SEGUINTE..." from phase 2) |
| 2 | MANHÃ | one morning routine (breakfast in phase 2, then the others in turn); not in phase 1 |
| 3 | RUA | the run on foot from the house to the park (it ends where the first stage used to start) |
| 4 | AVENTURA | the first stage of the phase (Chapter.first) |
| 5 | RUA 2 | from the park to the school stop: the pickup, the airport flight, the jeep, the police fine |
| 6 | AVENTURA | the second stage (Chapter.second) |
| 7 | ESCOLA | the traffic light stage (Stages.TRAFFIC), the boss in phase 5, then the walk to the school door |
| 8 | AULA | one learning screen ("NA ESCOLA!") |
| 9 | ALMOÇO | lunch |
| 10 | NOITE | DORMIR ("BOA NOITE!"); in phase 5 dinner first |

A node only opens what it announces (`Node.announces`). The runs announce only the scenes of their own ride: the airport
flight and the police fine, each behind a passage with its name. In the tests `Game.strict` makes any other bonus or stage
start throw (`Game.guardScreen`), so MapFlowTest and StageJourneyTest prove that nothing comes out of nowhere.
Pranks and Pedro's skate stay inside the runs as optional play (no screen change).

## The map screen (MapView, MapArt)

A winding dirt path in two rows (MapLayout), big numbered pads with an icon, a flag on the finished ones, the next one
pulsing, the locked ones dimmed, the path lit behind the flags and faded ahead. The backdrop follows the phase (sky,
two far landmarks, theme props, the home on the left, the school next to the ESCOLA pad). Only Pix shapes and the
existing sprites: the 32 bit look comes from HdCanvas, no new sprite was needed.

The marker (the boy and his companion) never walks by itself (MapWalker): it walks along the path only while a finger is
held on the walk on arrow (bottom right), the walk back arrow (bottom left) or on the path ahead, and stops when the
finger goes up. It never passes the next node, stops a moment on every pad, and walking back over finished nodes is
allowed. On a pad the big ENTRAR button shows (or tap the pad under the marker). A tap on another pad only shows a hint
hand (a locked pad shakes). Left alone for 2 s the two put on random little shows (IdleAnimPicker: somersault, spin jump,
dance, wave, stretch, look around, foot tap, a yawn in the night phases; never the same twice in a row).

After a node: the passage opens on the map, a cheer, the flag rises out of the pad, coins burst (Game.NODE_COINS, a replay
gives the coins but no new flag).

## Secret doors

Finishing a run node (RUA, RUA 2) with the word complete (`SecretKeys`, written by the run) makes a secret door pop out on the
map (`SecretPad`, kept in `MapState.secrets`): a small wooden door with a "?" and two sparkles, hanging in the band between the
two rows next to its run node. It is optional: it never locks a node and `MapState.next()`, `unlocked` and the flags ignore it
(MapFlowTest and SecretPadTest play every phase with the doors showing). With the marker standing on its node, a tap on the door
(too far: only the hint hand toward its node) plays one random screen of the POP and learning pool (card PORTA SECRETA!), then
a star over the door and `SecretPad.COINS` extra coins. A replay gives coins and no new star. SAIR inside gives nothing.
`Game.strict` lets the door open only bonuses of `Bonuses.SECRET` (`Game.secretIn`).

## Exit and saving

SAIR (house chip or back button) inside a node goes back to the map without a flag; on the map it goes to the title.
MainActivity saves the phase, the flags of every phase (`map_flags_n`, bit i = node i), the secret words and doors (`secret_words_n`, `secret_doors_n`, same bits) and the coins as soon as
`Game.saveVersion` changes (checked every second) and in onPause; JOGAR goes back to the map where the child was.

## Inside the runs and the clear card (RunGoals)

RUA and RUA 2 (on foot, before the garage) have, besides the road: the **letters** of the word of the phase (WordPicker:
ESCOLA, then CASA, BOLA, PAPAI, MAMÃE), one in each stretch of the run, floating with a glow; the letter name is spoken, the
caught ones light up the strip at the top left, the whole word gives confetti, +10 coins, a fourth star and a key
(`Game.secretKeys.setWordComplete(chapter, node)`, saved with the flags, read by the secret doors). A missed letter comes back
ahead. **Coin trails** (TrailPlanner) show the way: an arc over a crate, hole or puddle, a line to every letter, low lines and
waves over empty stretches; never inside an obstacle. **Checkpoint flags** at 1/3 and 2/3 of the stretch (CheckpointRules):
after SAIR or a restart of the same node the run goes on from the last flag with its letters; a finished node starts from the
beginning again (the flags are kept while the app runs, not saved on the phone).
Every RUA, RUA 2 and ADVENTURE ends with the **level clear card** (phase `Game.Phase.CLEAR`, ClearCard, ClearCardView): the
flag drops, stars light up one by one (LevelResult: 1 for finishing, +1 coins or half the letters, +1 at most one hit, +1 the
word), the coins count up, the letters show; a tap skips ahead and it ends by itself in 6 s. RunTally watches the coin counter,
so stages and cars count without a hook. Fingers are tracked by pointer id (TouchTracker, `Game.touch`, `Game.touchDown/Move/Up`):
lifting one of two fingers leaves the other down.

## Validation

Dev menu: every phase page has JOGAR A FASE (its map with no flag) and MAPA DA FASE (its map with the flags).
DevLaunch: `map` (the saved phase), `map:N` and `secret:N` (the map with its secret doors showing); tools/test_render_modes.py visits `map` and `map:3`.

## For the tests only

`Game.playWholeRun()` plays RUA as the old continuous run from the house to the school (the journey tests of GameTest
use it, with the old in-run crossing). `bonuses.on = false` and `stagesOn = false` make those nodes pass at once.
