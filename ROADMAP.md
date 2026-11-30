# Roadmap (updated 2026-11-30)

Done after v4.5: the chapter map (docs/MAP_FLOW.md). Every thing the child plays is a node of the map (ACORDAR, MANHÃ, RUA, AVENTURA, RUA 2, AVENTURA, ESCOLA with the traffic light stage, AULA, ALMOÇO, NOITE); no bonus, stage or scene starts in the middle of a run any more (the tests run in strict mode and prove it). Hold to walk marker with idle shows, flags with coins, replays, saved progress, SAIR back to the map.

Done after v4.4: bonus screens follow the day and never show inside a phase (ACORDAR before the picker, phase 1 runs at once; at the school one learning screen then lunch; between phases BOA NOITE, DORMIR, NO DIA SEGUINTE, ACORDAR and one morning routine; after the last phase dinner then DORMIR).

Done in v4.4: fixed story per phase (only the bonus screens are drawn at random), iris passage with a caption between screens, the 7 routine screens redone with the big cartoon boy (BoyArt), big cartoon family on the 32 bit title (FamilyArt), close up screens drawn at 4x in 32 bits, hand tuned 32 bit sprites (tools/hd_art.py), Enduro style car drive (day, sunset, night, snow, rain, fog, tunnels with the headlight bulb, speed steps, overtakes), longer and smoother taxi, faster moon with pads, race, meteor shower and crystal cave, a simpler boss, the fine scene with the car really used, Beatriz in the title line with hops, better phone voice, police chase stage removed, two APKs: full and -dev (validation menu with every bonus and its frequency, each phase in order, every stage and the drives).


Done in v4.3: 5 phases with PRÓXIMA FASE and saved progress, random adventures per phase (11 stages on foot plus flight, fine scene and boss), weather and time of day, random car roads, world landmarks, all the requested vehicles (horse cart, ox cart, tractor, bike, tricycle, motorbike, monster truck, super pickup, helicopter, boats, rocket, moon rover, moon truck), rope bridge with fish, monster hunt, boss before school, the police fine scene, math / letters / numbers bonus screens, single bonus stops that the child must complete, the 16 / 32 bit option.

Still open:
- Recorded family voices instead of the phone voice (ask the owner to record them).
- More language rounds: clothes, vehicles, simple sentences (I AM HUNGRY, WHERE IS THE DOG?).
- Tune the new stages after the child plays them (length, difficulty) and look at each one on a real phone in 32 bits.
- Refactor the rest of Game.java (vehicle flow, crossing) and Renderer.java into smaller classes; the old in-run crossing is only used by the journey tests now (the real crossing is the ESCOLA traffic light stage).
- Look at the map on a real phone in 16 and 32 bits (pad size, the hold arrows, the idle shows) and tune the walk speed.
- The map could get a small secret pad for replays and its own walking sound.

Rules that stay: one tap to jump, screen halves to steer, no game over in the stages; boys never shirtless; no brands or copyrighted characters; code and docs in English, UI in Portuguese.
