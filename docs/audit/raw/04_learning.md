# TASK 4: Learning system inventory (G12K)

Read-only audit. No code edited, no git, no build, no emulator. Only this file was written.

Conventions:
- `JP/` = `android/app/src/main/java/com/g12k/papai/`. `TESTS/` = `tests/`.
- Tags: **VERIFIED** = read in the source or confirmed by grep (file:line given). **HYPOTHESIS** = inference, not proven by code.
- "NOT PRESENT" = searched by grep across `JP/*.java` and `docs/`, nothing found.
- Unless said otherwise, counts were taken by hand from the listed sources. The word-bank counts for `Words.java` and
  the PopTargetRules usable-word counts were re-derived with a read-only parse of `Words.java` (VERIFIED).

---

## Summary

- The learning content is a fixed bank of 55 words (PT/EN/ES) plus small per-screen lists in the stage files. There are no
  levels or difficulty tags on words (`JP/Words.java:16-33`). Difficulty is only the chapter number (1 to 5).
- EN and ES are taught by 2 dedicated bonus screens (`ENGLISH`, `SPANISH`), by number, letter and pop screens, and as
  incidental voice/text in all 16 stages (voice, text or both). The child cannot choose the language. Both languages are always in the pools.
- No spaced repetition, no per-word mastery, no word album, no age bands, no adaptive learning difficulty, no per-language
  progress save, no EN/ES commands, no EN/ES sentences, no EN/ES dialogues (VERIFIED by grep, section (c)).
- The EN and ES line files (`assets/lines/lines_en.properties`, `lines_es.properties`) are never loaded at runtime:
  `MainActivity` always uses `LineCatalog.DEFAULT_LANG = "pt"` (`JP/MainActivity.java:41`, `JP/LineCatalog.java:15`) (VERIFIED).

---

## (a) Content model

### a1. `JP/Words.java`: the word bank

- 55 entries. Each entry: `id`, `pic` (picture id drawn by WordArt), `pt`, `en`, `es`, `cat` (`JP/Words.java:16-33`).
  There is no level, difficulty or age field (VERIFIED).
- Categories (`JP/Words.java:14` constants, entries at lines 42-101):

| Category | Count | Words (EN) |
| --- | --- | --- |
| ANIMAL | 8 | dog, cat, bird, fish, cow, horse, duck, pig |
| FOOD | 7 | apple, banana, orange, strawberry, milk, bread, water |
| COLOR | 9 | red, blue, yellow, green, orange, purple, pink, black, white |
| NUMBER | 5 | one, two, three, four, five |
| BODY | 6 | hand, foot, nose, eyes, mouth, ear |
| THING | 8 | car, ball, house, sun, moon, tree, book, shoe |
| FAMILY | 5 | mom, dad, grandma, grandpa, brother |
| PHRASE | 7 | good morning, good night, hello, thank you, i love you, bye bye, please |

- Helpers: `nouns()` = ANIMAL+FOOD+BODY+THING+FAMILY = 34; `colors()` = 9; `numbers()` = 5; `phrases()` = 7 (`JP/Words.java:120-135`) (VERIFIED).
- Languages: PT, EN, ES, all upper case (`JP/Words.java:9`). The language is chosen by code, never by the player (VERIFIED).
- Notes (VERIFIED): `orange` is in FOOD and in COLOR (`c_orange`, same strings). ES equals PT for 7 entries: cat/GATO,
  house/CASA, nose/NARIZ, mouth/BOCA, duck/PATO, cow/VACA, sun/SOL. Only `PopTargetRules` filters those pairs out.

### a2. `JP/WordPicker.java`: the word of each run

- One word per phase, spelled by the letters collected in a run: ESCOLA (SCHOOL / ESCUELA), CASA (HOUSE / CASA),
  BOLA (BALL / PELOTA), PAPAI (DAD / PAPÁ), MAMÃE (MOM / MAMÁ) (`JP/WordPicker.java:29-30`, `IDS`/`PT`) (VERIFIED).
- `spoken()` maps Ã/Ê/Ç to A/E/C for the voice (`JP/WordPicker.java:~45-52`) (VERIFIED).

### a3. `JP/PopTargetRules.java`: the learning rounds of pop screens

- `HITS = 3` correct answers per round, 2 rounds per screen (`:18`). `MAX_LEN = 8` (`:21`). A wrong target changes nothing (VERIFIED).
- Language by chapter (`langFor`, `:53-57`): ch1-2 = PT letters (ch1 round 0 uses vowels only, `pool()`); ch3 = EN words;
  ch4 = ES words; ch5 = EN/ES alternating by round number.
- Modes: LETTER (`pt`), HIT_WORD (round even, "ACERTE A PALAVRA"), CATCH_WORD (round odd, "PEGUE A PALAVRA") (VERIFIED, `:~60-70`).
- Word pool = `Words.nouns()` only (`:88-100`), so colours, numbers and phrases are never targets.
- Usable word counts after the filter (`pt.length() <= 8`, `foreign.length() <= 8`, `pt != foreign`), derived read-only:
  **EN = 32** (excludes BANANA pt=en and STRAWBERRY length 10), **ES = 27** (excludes the 7 PT=ES pairs above).
- Letters: all of A-Z from ch2 on (`ALPHABET`, `:20`), not from the word bank.

### a4. `JP/LetterSet.java` and `JP/LetterShapes.java`

- `LetterSet`: the letters of one run (positions, collected bits, checkpoints). No language content (VERIFIED).
- `LetterShapes`: 26 pixel grids 5x7 (A-Z) used for tracing in LettersBonus. No language content (VERIFIED, `:7-27`).

### a5. `JP/LettersBonus.java`: letters and letter sounds

- Level = `chapterNo` clamped 1-5 (`:110`). Pools (`pool(level)`, `:~150`): level 1 = AEIOU, level 2 = BCDFGLMNPSTV,
  level 3+ = A-Z. Only letters with at least one word in the language are asked (`available()`).
- Bank: 34 nouns from `Words.nouns()` + 6 extras (`x_star` ESTRELA/STAR/ESTRELLA, `x_grapes` UVA, `x_egg` OVO/EGG/HUEVO,
  `x_igloo` IGLU/IGLOO/IGLÚ, `x_umbrella` SOMBRINHA/UMBRELLA/PARAGUAS, `x_icecream` SORVETE/ICE CREAM/HELADO) = 40 items per language (`:27-52`) (VERIFIED).
- Letters that have a word (VERIFIED, computed from the bank): PT 14 (A,B,C,E,G,I,L,M,N,O,P,S,U,V);
  EN 17 (A,B,C,D,E,F,G,H,I,M,N,O,P,S,T,U,W); ES 17 (A,B,C,E,F,G,H,I,L,M,N,O,P,S,U,V,Z).
- Effective consonant pool at level 2: PT 9 (B,C,G,L,M,N,P,S,V), EN 10 (B,C,D,F,G,M,N,P,S,T), ES 10 (B,C,F,G,L,M,N,P,S,V).
  Letters with no word in a language are never asked there (J, K, Q, R, X, Y, Z in EN; D, F, H, J, K, Q, R, T, W, X, Y, Z in PT).
- Round kinds (`pickKind`, `:221-230`): LETTER (big letter, tap the picture that starts with it), PICTURE (picture, tap its
  letter), SYLLABLE (picture, tap first syllable; PT and ES only, 30% at level 4, 50% at level 5). 3 rounds per screen.
  Language random per round, never the same twice in a row (`newRound`).
- Voice (`phrase()`): LETTER = "A. A IS FOR APPLE" (EN) / "A. A DE MAÇÃ" (PT); PICTURE asks in the round language (VERIFIED).

### a6. Math and numbers

- `JP/MathBonus.java`: level = chapterNo (`:61`). Levels (header `:9-11`): 1 count to 5, 2 count to 10, 3 add to 5 or MORE,
  4 ADD/TAKE to 10, 5 ADD/MISSING to 10. Number words in arrays `PT`, `EN`, `ES` (`:25-27`, ZERO-TEN).
  **All questions are spoken in PT** (`say("pt", ...)`, `:166-196`). EN and ES appear only as an echo after a right answer
  (`:418-420`, `later(0.7f,"en",...)`, `later(1.4f,"es",...)`) (VERIFIED).
- `JP/NumbersBonus.java`: level = chapterNo (`:65`); `maxNumber` 5 / 10 / 10 / 15 / 20 (`:75`). Language per round:
  EN or ES, random (`:118`). Kinds LISTEN, COUNT, POP (`:84-90` area). Answers are `1 + rnd.nextInt(max)` (`:125`), so
  **ZERO is never a target** even though `EN`/`ES` arrays start at 0 (`:23-26`) (VERIFIED). After a right answer the voice
  says PT, then EN (1.2 s later), then ES (2.4 s later) (`:299-301`) (VERIFIED).
- Numbers in other screens: traffic light counts cars aloud in PT only, 0 to 12 (`JP/TrafficLightStage.java:21-22`, `:127`).

---

## (b) Screen table

Legend: "Act" = the child must do something for the word to be shown or heard. "Blocks" = the screen cannot be left until
done (`Bonus.java:7-12`: the screen never finishes by itself) or the stage blocks progress. "Association" = picture, sound,
meaning (PT translation) present together. Learning effect is HYPOTHESIS.

### b1. Bonus kinds (`JP/Bonuses.java:3-17`, 19 kinds)

| Kind | What is taught | Presentation | Child acts to learn? | Association | Blocks? |
| --- | --- | --- | --- | --- | --- |
| TEETH | nothing (no words, no voice) | picture action | no | none | yes (bonus) |
| BED | PT line "bonus.bed.good_morning" (`BedBonus.java:287`) | voice PT | no | none in EN/ES | yes |
| SHOWER | nothing | action | no | none | yes |
| HAIR | PT line "bonus.hair.pretty" (`HairBonus.java:134`) | voice PT | no | none in EN/ES | yes |
| DRESS | 6 clothes in PT (CAMISA, SHORT, MEIAS, TÊNIS, BONÉ, MOCHILA), spoken when placed (`DressBonus.java:15,117`) | voice PT, drag | yes (drag) | picture + PT sound | yes |
| MEAL (breakfast) | 17 foods: PT spoken (`MealBonus.java:280`); EN and ES name shown as text in the bubble (`MealBonusView.java:296-312`) | voice PT + text trio, child feeds | yes (drag food) | picture + PT sound + EN/ES text | yes |
| PETS | "DOG" / "PERRO" shown as text and spoken (`FeedPetsBonus.java:229-230`, `FeedPetsBonusView.java:487-488`) | voice EN/ES + text, child feeds dog/cat | yes | picture + EN/ES sound+text | yes |
| ENGLISH | 34 EN nouns, 9 colours, 5 numbers, 7 phrases; 5 rounds of LISTEN / LEARN / COLOR / COUNT / PHRASE (`LanguageBonus.java:17,~60-90`) | voice EN; text on LEARN and PHRASE; text label after right answer; PT spoken after right answer (`LanguageBonus.java` `choose`) | yes: tap the right card (modal choice) | picture + EN sound + text + PT sound | yes |
| SPANISH | same as ENGLISH with ES strings | same | yes | same | yes |
| MEMORY | nothing: pictures (4 fruit sprites + game sprites), no words, no voice (`MemoryBonus.java`, `MemoryBonusView.java:10-11`) | picture pairs | yes (pairs) | picture only | yes |
| CAR (car puzzle) | 8 vehicles EN + ES: CAR, PICKUP, JEEP, RACE CAR, BUS, FIRE TRUCK, ICE CREAM, TRACTOR / COCHE, CAMIONETA, JEEP, COCHE DE CARRERAS, AUTOBÚS, BOMBEROS, HELADOS, TRACTOR (`CarPuzzleBonus.java:17-18`) | voice EN + ES and text (EN big, ES small) only after the car is built (`CarPuzzleBonus.java:211-212`, `CarPuzzleBonusView.java:604-605`) | no (passive at the end) | picture of the built car + EN/ES text and sound | yes |
| MATH | numbers 0-10 in PT (question), EN/ES only as echo after right answer (`MathBonus.java:418-420`); count, add, more, take, missing | voice PT + digits + pictures, modal answer buttons | yes (count and tap) | picture + PT sound; EN/ES echo | yes |
| NUMBERS | EN or ES numbers 1-20 (by level), PT echo after answer | voice EN/ES, number word text on screen (`NumbersBonusView.java:25`, WORD_Y), digits, objects, balloons pop in order | yes (tap digit / pop balloon) | picture (objects) + word text + sound + PT echo | yes |
| LETTERS | PT / EN / ES letters, letter sound, words starting with the letter | voice says "A. A IS FOR APPLE" / "A. A DE MAÇÃ", big letter text, picture, buttons; after right answer the child traces the letter | yes (tap, then trace) | picture + letter + sound (+ tracing) | yes; trace or 8 s timeout (`LettersBonus.java:~TRACE_MAX`) |
| LUNCH | same as MEAL (`Bonuses.java:12`, MealBonus LUNCH) | same as MEAL | yes | same as MEAL | yes |
| DINNER | same as MEAL (MealBonus DINNER) | same as MEAL | yes | same as MEAL | yes |
| WAKE (ACORDAR) | BOM DIA / GOOD MORNING / BUENOS DÍAS; SOL / SUN / SOL; DESPERTADOR / ALARM CLOCK / DESPERTADOR (`WakeBonus.java:21-23`) | banner text trio (`WakeBonusView.java:516-518`) + voice PT, EN, ES each time (`WakeBonus.java:283-289`) | yes: child jumps to wake (`WakeBonus.java:87,109-112`) | picture (sun, clock, morning) + text trio + sound trio | yes |
| SLEEP (DORMIR) | SOL / SUN / SOL, LUA / MOON / LUNA, ESTRELA / STAR / ESTRELLA (story pages); BOA NOITE / GOOD NIGHT / BUENAS NOCHES (`SleepBonus.java:26-30`) | text (big PT, small EN/ES) + voice trio (`SleepBonusView.java:320-321`, `SleepBonus.java:364-380`) | yes: 3 page taps, tuck, lamp | picture + text + sound | yes |
| POP (ESTOURA) | PT letters (ch1-2), EN nouns (ch3), ES nouns (ch4), both (ch5) (see a3) | banner text prompt in the foreign word, balloons with PT label (big) + foreign word (small), voice says the foreign word | yes: tap balloon, "TENTE OUTRA" if wrong | PT label + foreign word text + foreign sound | yes (2 rounds) |

Notes on the bonus table (VERIFIED):
- The school screen (AULA) is one kind per phase, picked by `fresh(Bonuses.SCHOOL)` (`JP/BonusFlow.java:76`): kinds not yet
  shown in the session come first. `history` is an instance field (`BonusFlow.java:26`), not saved, so it resets on app start.
- SECRET doors play POP first then the learning screens (`Bonuses.java:23`, `BonusFlow.java:83`).

### b2. Stages (`JP/Stages.java`, 16 stages, ids in `Stages.java:3-4` and `ALL` at `:31`)

| Stage | What is taught | Presentation | Child acts? | Blocks? |
| --- | --- | --- | --- | --- |
| FLIGHT (AVIÃO) | tower words PT+EN+ES: NUVEM/CLOUD/NUBE (`FlightStage.java:581`), PISTA/RUNWAY/PISTA (`:780`), POUSO/LANDING/ATERRIZAJE (`:798`); zone names CITY, FOREST, BEACH, FARM, MOUNTAIN in EN+ES (`:928-929`) | tower voice PT then EN, ES (`:242-246`); zone label EN big + ES small text (`FlightStageView.java:447-448`) | no (passive while flying) | no |
| HELICOPTER | letters (ch1-2), EN nouns (ch3), ES nouns (ch4), both (ch5) (PopTargetRules) | banner text prompt (`FlightStageView.java:481-483`), foreign word voice on each hit (`FlightStage.java:347-370`) | yes: shoot the right target (FIRE or tap) | **no**: `roundsDone` is only incremented (`FlightStage.java:146,372`), never checked for completion |
| TAXI (MOTORISTA DE TÁXI) | place names EN+ES on drop-off: BAKERY, PARK, SCHOOL, HOSPITAL, ZOO, BEACH (`TaxiStage.java:19-20`, voice at `:524-535`); animal crossings DUCK, GIRAFFE, HIPPO, LION (`:63-64`, voice `:624-625`) | voice EN/ES; PT passenger lines spoken; PT label text (`TaxiStageView.java:297-299`) | drive to the place (act to arrive) | no (autopilot) |
| BOTTLE (A MAMADEIRA) | BALL/PELOTA, ORANGE/NARANJA, DUCK/PATO, CAR/COCHE once each (`BottleStage.java:43`, voice `:519-520`); MILK/LECHE at end (`:722-723`) | voice EN/ES only; no name text found in `BottleStageView` (VERIFIED by grep) | no | no |
| BOSS (O VILÃO) | fruits APPLE, BANANA, ORANGE, STRAWBERRY, voice EN only, max 4 times, 50% per hit (`BossStage.java:33,655-662`) | voice EN only | no | no; ES names declared (`BossStage.java:34`) but never used (VERIFIED) |
| FINE and FINE_FUSCA (MULTA) | POLICE/POLICÍA, TOW TRUCK/GRÚA (`FineStage.java:244-253`) | voice EN/ES at the step; on-screen text for the words not verified | no | no |
| FARM_RIDE (CARROÇA E TRATOR) | HORSE, COW, CHICKEN, PIG, SHEEP, TRACTOR, OX (EN+ES, `FarmRideStage.java:20-21`) | EN big + ES small label for each animal (`FarmRideStageView.java:307-308`) + voice EN/ES (`FarmRideStage.java:371-372`) | no | no |
| CITY_RIDE (BICICLETA, MOTO, PICAPE) | BICYCLE, MOTORCYCLE, TRUCK, BUS, PARK, TRAFFIC LIGHT, PICKUP TRUCK (EN+ES, `CityRideStage.java:25-26`) | EN + ES text (`CityRideStageView.java:271`), voice EN/ES (`CityRideStage.java:504-505`) | no | no |
| BRIDGE (A PONTE) | FISH/PEZ, BIRD/PÁJARO, BRIDGE/PUENTE, WATER/AGUA, TURTLE/TORTUGA, CRAB/CANGREJO (`BridgeStage.java:224-497`) | `word()` sets on-screen word and speaks EN+ES (`BridgeStage.java:542-548`) | no | no |
| MONSTERS (CAÇA MONSTROS) | colours RED, BLUE, GREEN, YELLOW, PURPLE (`MonsterStage.java:17-18`); "SUPER SPLASH" EN only (`:150`) | banner EN big + ES small + colour ball (`MonsterStageView.java:172-177`); voice EN/ES once per colour (`MonsterStage.java:255-263`) | no (zapping is game) | no |
| BOAT (O BARCO) | BOAT/VELEIRO or BARCO, SEA/MAR, ISLAND/ISLA, LIGHTHOUSE/FARO, DOLPHIN/DELFÍN, FISH/PEZ, TURTLE/TORTUGA, WHALE/BALLENA; THE STATUE OF LIBERTY (EN/ES voice only) (`BoatStage.java:133-134,631-656,638-639`) | EN + ES labels, queued (`BoatStage.java:661-677`) | no | no |
| DIVE (MERGULHO) | FISH/PEZ, OCTOPUS/PULPO, TURTLE/TORTUGA, STARFISH/ESTRELLA DE MAR, JELLYFISH/MEDUSA, SEAHORSE/CABALLITO DE MAR, TREASURE/TESORO; SHARK/TIBURÓN (`DiveStage.java:449,484-496`) | `showWord` sets EN + ES and speaks both (`DiveStage.java:502-507`) | no | no |
| SPACE (NAVE ESPACIAL) | countdown THREE, TWO, ONE / TRES, DOS, UNO (`SpaceStage.java:214-216`); ROCKET/COHETE, GALAXY/GALAXIA, ALIEN/EXTRATERRESTRE, EARTH/TIERRA, MOON/LUNA, SUN/SOL, METEOR/METEORITO, PLANET/PLANETA, SATURN, MARS, JUPITER, STAR/ESTRELLA (`:222-678,921`) | EN big + ES small (`SpaceStageView.java:272-273`), voice EN/ES (`SpaceStage.java:1000-1001`) | no | no |
| MOON (NA LUA) | countdown (`MoonStage.java:819-821`); STAR, ROCK/ROCA, ROCKET/COHETE, MOON/LUNA, MOON TRUCK/CAMIONETA LUNAR, ASTRONAUT, EARTH, CRATER/CRÁTER, CRYSTAL/CRISTAL, METEOR, SPACE/ESPACIO (`MoonStage.java:563-574, 620-1150`) | EN big + ES small via `word()`/`pumpWords()` (`MoonStage.java:563-574`); on-screen rendering not checked | no | no |
| TRAFFIC (O SEMÁFORO) | GREEN/VERDE, YELLOW/AMARILLO, RED/ROJO, BUS/AUTOBÚS (`TrafficLightStage.java:14-19`); numbers 0-12 in PT when counting (`:21-22,127`) | card PT+EN+ES text on each light change; voice trio the first time, then PT only (`TrafficLightStage.java:155-165`, `TrafficLightStageView.java:256-266`) | yes: tap cars to count (`:121-128`), tap GO on the walk light; tapping GO on the wrong light wobbles (`TrafficLightRules.java`, `tapGo`) | **yes**: crossing is gated by the light and the GO tap |

### b3. Other screens and roads

| Screen | What is taught | Presentation | Child acts? | Blocks? |
| --- | --- | --- | --- | --- |
| Map (`JP/MapView.java`, `MapArt.java`) | PT node names ACORDAR, MANHÃ, RUA, AVENTURA, RUA 2, ESCOLA, AULA, ALMOÇO, NOITE (`MapView.java:244-254`); numbered pads 1..N (`MapView.java:85`); "ENTRAR" (`:270`) | PT text only | walk to a pad, tap ENTRAR | the child must finish a pad to go on (per README) |
| Run letters (RunGoals) | PT letters of the phase word (ESCOLA, CASA, BOLA, PAPAI, MAMÃE): letter spoken in PT when collected (`RunGoals.java:164`); whole word PT, then EN, then ES at completion (`RunGoals.java:181-186`) | letters float as text (`RunGoals.java:165`), word text + confetti (`:181`) | collects by running through them; no task | no (letters are collected passively) |
| Landmarks (run and drive) | 16 famous places: PT place + city on a sign (`Renderer.java:1300`); EN and ES full name spoken once (`Game.java:1222-1227`) | sign text PT, voice EN/ES | no | no |
| Jeep safari (`JP/Drive.java`, JEEP kind only per `Drive.java:527-529`) | 8 jungle animals: MONKEY/MACACO/MONO, TOUCAN/TUCANO/TUCÁN, ELEPHANT/ELEFANTE, JAGUAR/ONÇA/JAGUAR, GIRAFFE/GIRAFA/JIRAFA, ZEBRA/ZEBRA/CEBRA, CROCODILE/CROCODILO/COCODRILO, LION/LEÃO/LEÓN (`Drive.java:107-109`) | the animal is watched 1.5 s, then a card with PT, EN, ES lines for 3.4 s (`Drive.java:110,1454-1459`, `DriveRenderer.java:1550-1566`), voice PT, EN, ES; photo button optional (`Drive.java:1417-1427`, counter `FOTOS n DE m` `DriveRenderer.java:1588`) | no: card and wave run on timers; the photo is optional | no |
| Drive roads (`Drive.java`) | TRAIN/TREN, BRIDGE/PUENTE, TUNNEL/TÚNEL (`Drive.java:1825-1827,1844-1846`); MOTORBIKE/MOTO (`:1903`) | EN + ES voice, PT banner | no | no |

Rule for these screens (VERIFIED): stages never block on words. Only the 19 bonus kinds and the TRAFFIC crossing make the
child act to progress. The helicopter shoot is the only stage where the child's answer is judged (right or wrong), and it is
optional for progress.

---

## (c) Presence or absence (grep and code evidence)

| Feature | Status | Evidence |
| --- | --- | --- |
| Spaced repetition / review of met words | NOT PRESENT | grep `spaced|leitner|review|revis|mastery|familiar|learned` in `JP/*.java`: no learning-related match. Only `history` in `BonusFlow.java:26,120-160` picks screen KINDS, not words. `used` sets in LanguageBonus and LettersBonus last one screen. |
| Per-word mastery tracking | NOT PRESENT | no per-word counter. The only saved learning record is `SecretKeys` word completion, one bit per node per phase (`SecretKeys.java` header, `MainActivity.java:54,108`). |
| Word collection / album | NOT PRESENT (words). PRESENT for animal photos only | `DriveRenderer.java:1584-1593` shows `FOTOS n DE m` for the jeep safari photos. No word or sticker album. |
| Difficulty by age | NOT PRESENT | grep `teen|adult|adolesc|idade|age band|year old` in `JP/*.java`: only a comment "5 year old" (`BossStage.java:8`) and "4 year old" (`Bonus.java:11`). No age-based branch. |
| Difficulty by knowledge | NOT PRESENT | no knowledge state. |
| Difficulty by chapter | PRESENT | `LettersBonus.java:110`, `NumbersBonus.java:65`, `MathBonus.java:61`, `FlightStage.java:175` (`new PopTargetRules(seed, game.chapterNo)`), `PopTargetRules.java` constructor, `Chapter.java:23,38` (speed `difficulty` only). |
| Adaptive difficulty | PRESENT for game physics and idle help only, NOT for learning | `FlightStage.java` header lines 9-12 and `HELP_AROUNDS`/`SOFT_AFTER`: gates widen after crashes, tower helps after 5. `Bonus.java:7-12`: hint after 4 s, help only with `autoHelp` (tests). None is based on the child's vocabulary. |
| Per-language progress persistence (MainActivity prefs) | NOT PRESENT | `MainActivity.java:16-20` keys: `muted`, `hd`, `best_chapter`, `chapter`, `map_flags_N`, `secret_doors_N`, `secret_words_N`, `coins`. No language key. Save at `MainActivity.java:102-110`. |
| Auditory comprehension (listen and choose) | PRESENT (PT, EN, ES, limited) | LanguageBonus LISTEN round (voice word, tap picture, `LanguageBonus.java` `startRound` default branch); NumbersBonus LISTEN (`later(0.5f, lang, word(lang, answer))`); LettersBonus PICTURE (voice asks the letter); MathBonus questions in PT (`MathBonus.java:166-196`); POP prompt voice (`PopBonus.java:111-133`). |
| Sentence building | NOT PRESENT | grep `sentence|frase` finds none. The 7 PHRASE items are fixed units recognised as a whole (`Words.java:97-103`). |
| Dialogues in EN/ES | NOT PRESENT | Dialogues use `Lines` with the PT file only (`MainActivity.java:41`). Roadmap lists "simple sentences" as open (`ROADMAP.md:14`). |
| Dialogues in PT | PRESENT | `Speech.java`, `CharacterTalk.java`, companion lines in `assets/lines/lines_pt.properties` (343 lines). |
| EN/ES commands (go, stop, wait, jump...) | NOT PRESENT | grep `say(...)` for WAIT/STOP/JUMP/GO/RUN/LOOK/HOLD/GET/TOUCH/TAP/PRESS returns none. Every instruction is PT (`TrafficLightStage.java` `talk(...)` uses PT keys). |
| Language selection by player | NOT PRESENT | see (d). |

Other verified facts for (c):
- `Lines` for EN/ES: `LineCatalog.DEFAULT_LANG = "pt"` (`LineCatalog.java:15`) and `MainActivity.java:41` always passes it. So `lines_en.properties` and `lines_es.properties` are **never read at runtime** (VERIFIED). `docs/BONUS_GUIDE.md:115` describes them as used. Mismatch: the docs are out of date with the code.
- Voice: `Voice.java:41-42` maps lang to en-US, es-ES and pt-BR; `Voice.java:15-16` says a missing language only shows the word as text. So on a phone without EN/ES voices the words are text only (VERIFIED from comments; behaviour on a real phone HYPOTHESIS).

---

## (d) Language selection

- No settings screen for language. The only persisted options are `muted` and `hd` (`MainActivity.java:16,45-46`) (VERIFIED).
- EN and ES are both always in the pools: `Bonuses.SCHOOL` has ENGLISH and SPANISH (`Bonuses.java:21`), SECRET has both (`:23`), and the 8 school kinds are shown once per phase (`BonusFlow.java:76`). The child does not choose which one.
- Per round choices are random in code: LettersBonus picks pt/en/es per round (`LettersBonus.java` `newRound`, `LANGS` `:25`); NumbersBonus picks en/es per round (`NumbersBonus.java:118`); PopTargetRules picks by chapter (`langFor`, ch5 alternates).
- Chapter decides the language of POP and HELICOPTER: ch1-2 PT, ch3 EN, ch4 ES, ch5 both (`PopTargetRules.java:53-57`) (VERIFIED). Chapter 3 is the only chapter with EN-only POP and HELICOPTER rounds.
- Bonus screens are per language, not per child: ENGLISH always EN, SPANISH always ES (`Bonuses.java:40-41`) (VERIFIED).

---

## (e) Vocabulary coverage by theme (EN strings, hand count)

ES has a counterpart for almost every EN entry because the same source file carries both. Exceptions: FRUIT_ES (BossStage, never spoken), Weather ES names (`Weather.java:~127-131`, not called from anywhere; `Renderer` uses `namePt` only) (VERIFIED by grep), and clothes (EN/ES none).

| Theme | EN count | What is in it (source) |
| --- | --- | --- |
| Family | 5 | mom, dad, grandma, grandpa, brother (`Words.java` FAMILY) |
| Food and drink | 20 | Words FOOD 7 (apple, banana, orange, strawberry, milk, bread, water) + MealBonus 13 new (cereal, juice, rice, beans, chicken, salad, soup, pasta, vegetables, cupcake, ice cream, watermelon, cookie). CHICKEN is also counted under animals. |
| Animals (all) | 29 | Words ANIMAL 8 (dog, cat, bird, fish, cow, horse, duck, pig); farm 3 new (chicken, sheep, ox); taxi 3 new (hippo, giraffe, lion); jungle 6 new (monkey, toucan, elephant, jaguar, zebra, crocodile); sea 9 new (dolphin, turtle, whale, octopus, starfish, jellyfish, seahorse, crab, shark) |
| Vehicles and transport | 15 | car, pickup, jeep, race car, bus, fire truck, tractor, bicycle, motorcycle, truck, pickup truck, motorbike, moon truck, boat, rocket |
| Roads and traffic | 6 | traffic light, police, tow truck, train, bridge, tunnel (colours green/yellow/red are in Colours) |
| Colours | 9 | red, blue, yellow, green, orange, purple, pink, black, white (`Words.java` COLOR) |
| Numbers | 21 strings (ZERO-TWENTY) | Words ONE-FIVE; NumbersBonus ZERO-TWENTY (ZERO never asked); MathBonus ZERO-TEN. Traffic numbers are PT only. |
| Body | 6 | hand, foot, nose, eyes, mouth, ear (`Words.java` BODY) |
| Clothes | 0 | DressBonus has 6 PT names only (`DressBonus.java:15`). ROADMAP lists clothes as open (`ROADMAP.md:14`). |
| School and places | 14 | taxi 6 (bakery, park, school, hospital, zoo, beach); flight zones 4 new (city, forest, farm, mountain); boat 3 (sea, island, lighthouse); house (Words THING) |
| Landmarks | 16 sentences | e.g. "THE EIFFEL TOWER IN PARIS" (`Landmarks.java:24`), voice only |
| Sky and space | 16 | sun, moon, star, galaxy, alien, earth, meteor, planet, saturn, mars, jupiter, rock, astronaut, crater, crystal, space |
| Objects and toys | 5 | ball, tree, book, shoe, treasure |
| Phrases and routine | 7 + 1 | good morning, good night, hello, thank you, i love you, bye bye, please; alarm clock |
| Countdown | 3 | three, two, one (space and moon) |
| Commands, verbs, adjectives, sentences | 0 | NOT PRESENT |

Totals (hand count, VERIFIED per theme, approximate overall): about **156** unique EN single words and phrases (CHICKEN is counted
twice in the sum, so 157 minus 1), plus 16 landmark sentences that are voice only. Of the 156, ZERO is never asked, so about 155 are used.

Word bank use per screen (VERIFIED): the 34 nouns feed ENGLISH, SPANISH, POP (32 EN / 27 ES) and LETTERS. The same few words
repeat in several screens, so a child meets the same ~34 nouns often. HYPOTHESIS: this is enough for repetition, but it has no
spacing or memory across days.

---

## (f) Gaps versus the owner's goals

Goals as written in the repo (VERIFIED):
- Target age 4 and 5 years old (`analiseDeMercado.md:6,264`).
- The child learns to play almost alone and focuses on fun, not on controls (`analiseDeMercado.md:10,135`).
- Version 1 has no lives, game over or rising difficulty (`analiseDeMercado.md:462`).
- Language inside the game: EN and ES words spoken, the child taps the picture (`README.md:21`, `docs/BONUS_GUIDE.md:82`).
- Roadmap: more language rounds (clothes, vehicles, simple sentences: "I AM HUNGRY", "WHERE IS THE DOG?") (`ROADMAP.md:14`).

Goals named in the task brief but NOT found as written in the repo: "learning inside the action", "comprehension of commands in another language", "progressive vocabulary", "age bands child / teen / adult". The repo has only the 4-5 year old band. No teen or adult material exists (grep `teen|adult` gives nothing relevant).

| Goal | Status | Gap |
| --- | --- | --- |
| Learning inside the action | PARTIAL | Words appear in stages (voice and text), but the child is not asked to use them there except the HELICOPTER shoot (`FlightStage.java:347-370`) and the TRAFFIC GO tap. Most stage words are incidental: PT labels and EN/ES voice, no check that the child heard or understood. |
| Comprehension of commands in EN/ES | NOT PRESENT | No EN/ES command vocabulary. All instructions and banners are PT. The closest are counting (THREE, TWO, ONE) and colour words. |
| Progressive vocabulary | PARTIAL | Progression is by chapter only (letters, numbers, math, pop, helicopter). No per-word progression, no review of earlier words, no record of what the child knows (`BonusFlow` history resets on app start). The bank is fixed at 55 words. |
| Age bands child / teen / adult | NOT PRESENT | Only the 4-5 band (`analiseDeMercado.md:6`). No teen or adult variant in code or docs. |
| Sentence building and dialogues in EN/ES | NOT PRESENT | `ROADMAP.md:14` lists them as open. |
| Clothes and vehicles in EN/ES | PARTIAL | Vehicles in EN/ES exist (CarPuzzle, CityRide, Drive, Moon). Clothes: none. |
| Per-language progress | NOT PRESENT | Only per-phase progress is saved (`MainActivity.java:16-20`). |
| Runtime EN/ES UI text | NOT PRESENT | `lines_en`/`lines_es` never loaded (`MainActivity.java:41`). |
| Unused code paths | NOTE | FRUIT_ES unused (`BossStage.java:34`); Weather EN/ES unused (`Weather.java:~127-131`); NumbersBonus ZERO never asked; BOSS speaks EN only. |

---

## Verification log (read-only)

- Read: `Words.java`, `WordPicker.java`, `LetterSet.java`, `LetterShapes.java`, `PopTargetRules.java`, `Bonuses.java`, `Stages.java`, `Bonus.java`, `LanguageBonus.java`, `LanguageBonusView.java`, `LettersBonus.java`, `NumbersBonus.java` (parts), `MathBonus.java` (parts), `FlightStage.java` (parts), `TrafficLightStage.java` (parts), `TrafficLightRules.java` (parts), `Drive.java` (parts), `RunGoals.java` (parts), `MainActivity.java`, `LineCatalog.java`, `BonusFlow.java`, `Bonus.java`, `docs/BONUS_GUIDE.md`, `ROADMAP.md`, `README.md`, `analiseDeMercado.md` (parts).
- Read-only parse of `Words.java` with `python3 -I -c` (inline, no file written): 55 entries, 34 nouns, 40 bank items per language, EN 17 / ES 17 / PT 14 letters with words, PopTargetRules usable words EN 32 / ES 27.
- Grep sweeps: learning-feature terms over `JP/*.java` and `docs/`; `say(` calls by language; `SharedPreferences` keys; `LineCatalog(` constructor calls.
- Not checked: exact on-screen rendering for MOON, DIVE, BRIDGE and BOTTLE word text (marked "not verified" where relevant); real-phone voice behaviour (no emulator, by rule).
