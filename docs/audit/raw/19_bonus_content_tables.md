# Bonus content tables (raw 19)

Purpose: content data for rebuilding the home and school bonus screens as real life task sequences (plan section C in `docs/audit/G12K_PLANO_FASE1_E_BONUS.md`). Data only: no code or test was changed.

Sources read: `MealBonus.java` (NAME, EN, ES lists), `Words.java` (word bank style), `assets/lines/lines_en.properties` and `lines_es.properties` (style: upper case, short), `PixelFont.java` and `FontOrder.java` (drawable characters).

## How to read the tables

| Column | Meaning |
|---|---|
| ID | Stable key. Prefix per bonus: `bf` breakfast, `lu` lunch, `dn` dinner, `ds` dessert, `prep` cooking, `teeth`, `shower`, `hair`, `bed`, `wx` weather, `cl` clothes, `cat` pets |
| PT | Portuguese name (the developer column, the one the bubbles show today) |
| EN | English word |
| ES | Spanish word, Latin American as the game already uses (JUGO, PLÁTANO, FRIJOLES) |
| Role / Step | Role in the meal (drink, main, side, fruit, dessert), or the step number in the sequence (1 is first). `-` means the step does not apply, for example a menu item the child picks at the table |
| Status | OK or CHECK. CHECK rows are explained in section 5 |

Spanish is written in the imperative tú form when it is a command (for example `AGARRA EL CEPILLO`), like the existing lines (`AGARRA LA FRUTA!`).

## Rules applied to every word

- Upper case in all three languages.
- Only characters the pixel font draws (section 6). Spanish uses Á É Í Ó Ú Ñ only. Portuguese keeps the accents the font draws and the game already uses (Ã Õ Ç Ê Â Ô, as in PÃO and FEIJÃO). If you want Portuguese without accents, tell me and it is a simple replacement.
- Not used: ¿ ¡ Ü (the font cannot draw them; Spanish lines drop the opening marks, as the existing lines do), and the characters % ( ) / =.
- No brand names. No blood or injury in any step. No religious items.
- Boys are never shirtless. In the SHOWER scene the boy is drawn in shorts. In the DRESS scene he always wears a shirt.
- Child safety: CUT uses a plastic knife with an adult close by. GEL and PERFUME are a small, child-size amount, put on with an adult's help and sprayed away from the face.

---

## 1. MEALS (BREAKFAST, LUNCH, DINNER)

### 1a. BREAKFAST menu: 9 items (3 drinks, 6 foods, no dessert)

| ID | PT | EN | ES | Role | Step | Status |
|---|---|---|---|---|---|---|
| bf.milk | LEITE | MILK | LECHE | drink | - | OK |
| bf.juice | SUCO | JUICE | JUGO | drink | - | OK |
| bf.water | ÁGUA | WATER | AGUA | drink | - | OK |
| bf.bread | PÃO | BREAD | PAN | food | - | OK |
| bf.cereal | CEREAL | CEREAL | CEREAL | food | - | OK |
| bf.egg | OVO | EGG | HUEVO | food | - | OK |
| bf.banana | BANANA | BANANA | PLÁTANO | fruit | - | OK |
| bf.apple | MAÇÃ | APPLE | MANZANA | fruit | - | OK |
| bf.yogurt | IOGURTE | YOGURT | YOGUR | food | - | CHECK |

### 1b. LUNCH menu: 8 items (main, side, drink; dessert is in 1d)

| ID | PT | EN | ES | Role | Step | Status |
|---|---|---|---|---|---|---|
| lu.chicken | FRANGO | CHICKEN | POLLO | main | - | OK |
| lu.fish | PEIXE | FISH | PESCADO | main | - | OK |
| lu.rice | ARROZ | RICE | ARROZ | side | - | OK |
| lu.beans | FEIJÃO | BEANS | FRIJOLES | side | - | OK |
| lu.salad | SALADA | SALAD | ENSALADA | side | - | OK |
| lu.water | ÁGUA | WATER | AGUA | drink | - | OK |
| lu.juice | SUCO | JUICE | JUGO | drink | - | OK |
| lu.milk | LEITE | MILK | LECHE | drink | - | OK |

### 1c. DINNER menu: 7 items (main, side, drink; dessert is in 1d)

| ID | PT | EN | ES | Role | Step | Status |
|---|---|---|---|---|---|---|
| dn.soup | SOPA | SOUP | SOPA | side | - | OK |
| dn.pasta | MACARRÃO | PASTA | PASTA | main | - | OK |
| dn.vegetables | LEGUMES | VEGETABLES | VERDURAS | side | - | OK |
| dn.bread | PÃO | BREAD | PAN | side | - | OK |
| dn.potatoes | BATATA | POTATOES | PAPAS | side | - | CHECK |
| dn.milk | LEITE | MILK | LECHE | drink | - | OK |
| dn.water | ÁGUA | WATER | AGUA | drink | - | OK |

### 1d. DESSERT round: lunch and dinner only (never after breakfast)

| ID | PT | EN | ES | Role | Step | Status |
|---|---|---|---|---|---|---|
| ds.ice_cream | SORVETE | ICE CREAM | HELADO | dessert | - | OK |
| ds.cupcake | BOLINHO | CUPCAKE | MAGDALENA | dessert | - | CHECK |
| ds.watermelon | MELANCIA | WATERMELON | SANDÍA | dessert | - | OK |
| ds.cookie | BISCOITO | COOKIE | GALLETA | dessert | - | OK |

### 1e. Prepare one dish: SALAD (4 steps)

| ID | PT | EN | ES | Role | Step | Status |
|---|---|---|---|---|---|---|
| prep.pick | ESCOLHER | PICK | ESCOGE | verb | 1 | CHECK |
| prep.cut | CORTAR | CUT | CORTA | verb | 2 | OK |
| prep.mix | MISTURAR | MIX | MEZCLA | verb | 3 | OK |
| prep.serve | SERVIR | SERVE | SIRVE | verb | 4 | OK |
| prep.pour | DESPEJAR | POUR | ECHA | verb, alternative for step 2 (cereal bowl) | 2 alt | OK |

Rows in section 1: 9 + 8 + 7 + 4 + 5 = 33.

---

## 2. ROUTINES: TEETH, SHOWER, HAIR, BED

### 2a. TEETH (5 steps)

| ID | PT | EN | ES | Role | Step | Status |
|---|---|---|---|---|---|---|
| teeth.1 | PEGAR A ESCOVA | GET THE BRUSH | AGARRA EL CEPILLO | step | 1 | OK |
| teeth.2 | PASTA DE DENTE | TOOTHPASTE | PASTA DE DIENTES | step | 2 | OK |
| teeth.3 | ESCOVAR A FRENTE | BRUSH THE FRONT | CEPILLA DELANTE | step | 3 | CHECK |
| teeth.4 | ESCOVAR ATRÁS | BRUSH THE BACK | CEPILLA ATRÁS | step | 4 | CHECK |
| teeth.5 | ENXAGUAR | RINSE | ENJUAGA | step | 5 | OK |

### 2b. SHOWER (6 steps)

| ID | PT | EN | ES | Role | Step | Status |
|---|---|---|---|---|---|---|
| shower.1 | ABRIR A ÁGUA | WATER ON | ABRE EL AGUA | step | 1 | OK |
| shower.2 | SABONETE | SOAP | JABÓN | step | 2 | OK |
| shower.3 | XAMPU | SHAMPOO | CHAMPÚ | step | 3 | OK |
| shower.4 | ENXAGUAR | RINSE | ENJUAGA | step | 4 | OK |
| shower.5 | TOALHA | TOWEL | TOALLA | step | 5 | OK |
| shower.6 | SECAR | DRY | SÉCATE | step | 6 | OK |

### 2c. HAIR (6 steps, child safe)

| ID | PT | EN | ES | Role | Step | Status |
|---|---|---|---|---|---|---|
| hair.1 | PEGAR O PENTE | GET THE COMB | AGARRA EL PEINE | step | 1 | OK |
| hair.2 | PENTEAR | COMB | PEINA | step | 2 | OK |
| hair.3 | GEL | GEL | GEL | step, small amount with an adult | 3 | OK |
| hair.4 | PERFUME | PERFUME | COLONIA | step, small amount with an adult | 4 | CHECK |
| hair.5 | ESPELHO | MIRROR | ESPEJO | step | 5 | OK |
| hair.6 | SORRIA | SMILE | SONRÍE | step | 6 | OK |

Note: the brief listed five words for six steps. Step 1 (GET THE COMB) was added so that COMB is a real action step.

### 2d. BED (5 steps)

| ID | PT | EN | ES | Role | Step | Status |
|---|---|---|---|---|---|---|
| bed.1 | PIJAMA | PAJAMAS | PIJAMA | step | 1 | OK |
| bed.2 | ESCOVAR OS DENTES | BRUSH TEETH | LÁVATE LOS DIENTES | step | 2 | OK |
| bed.3 | HISTÓRIA | STORY | CUENTO | step | 3 | OK |
| bed.4 | APAGAR A LUZ | LIGHTS OFF | APAGA LA LUZ | step | 4 | OK |
| bed.5 | BOA NOITE | GOOD NIGHT | BUENAS NOCHES | step | 5 | OK |

Rows in section 2: 5 + 6 + 6 + 5 = 22.

---

## 3. DRESS

### 3a. Weather words

| ID | PT | EN | ES | Role | Step | Status |
|---|---|---|---|---|---|---|
| wx.sunny | ENSOLARADO | SUNNY | SOLEADO | weather | - | OK |
| wx.rainy | CHUVOSO | RAINY | LLUVIOSO | weather | - | OK |
| wx.cold | FRIO | COLD | FRÍO | weather | - | OK |
| wx.hot | QUENTE | HOT | CALUROSO | weather | - | CHECK |

### 3b. Clothes by weather, with the put-on step

| ID | PT | EN | ES | Weather | Step | Status |
|---|---|---|---|---|---|---|
| cl.shirt | CAMISA | SHIRT | CAMISA | all | 1 | OK |
| cl.shorts | BERMUDA | SHORTS | SHORTS | sunny, hot | 2 | CHECK |
| cl.pants | CALÇA | PANTS | PANTALÓN | rainy, cold | 2 | OK |
| cl.socks | MEIA | SOCKS | CALCETINES | rainy, cold | 3 | OK |
| cl.sandals | SANDÁLIA | SANDALS | SANDALIAS | sunny, hot | 4 | OK |
| cl.boots | BOTA | BOOTS | BOTAS | rainy, cold | 4 | OK |
| cl.coat | CASACO | COAT | ABRIGO | cold | 5 | OK |
| cl.raincoat | CAPA DE CHUVA | RAINCOAT | IMPERMEABLE | rainy | 5 | OK |
| cl.scarf | CACHECOL | SCARF | BUFANDA | cold | 6 | OK |
| cl.gloves | LUVA | GLOVES | GUANTES | cold | 7 | OK |
| cl.hat | CHAPÉU | HAT | SOMBRERO | sunny, hot | 8 | CHECK |
| cl.wool_hat | GORRO | WOOL HAT | GORRO | cold | 8 | OK |
| cl.umbrella | GUARDA-CHUVA | UMBRELLA | PARAGUAS | rainy | 9 | OK |

Correct order of putting on: 1 shirt, 2 pants or shorts, 3 socks (only cold or rainy), 4 shoes (sandals or boots), 5 coat or raincoat, 6 scarf, 7 gloves, 8 hat, then 9 the umbrella is taken at the door (it is held, not worn). Outer layers always come after the shirt and the trousers.

Rows in section 3: 4 + 13 = 17.

---

## 4. PETS (the cat)

### 4a. Cat actions

| ID | PT | EN | ES | Role | Step | Status |
|---|---|---|---|---|---|---|
| cat.feed | DAR COMIDA | FEED | DALE COMIDA | action | 1 | OK |
| cat.water | DAR ÁGUA | WATER | DALE AGUA | action | 2 | OK |
| cat.pet | FAZER CARINHO | PET | ACARICIA | action | 3 | OK |
| cat.play | BRINCAR | PLAY | JUEGA | action | 4 | OK |
| cat.brush | ESCOVAR | BRUSH | CEPILLA | action | 5 | OK |

### 4b. Cat states (shown on the cat at all times)

| ID | PT | EN | ES | Role | Step | Status |
|---|---|---|---|---|---|---|
| cat.hungry | COM FOME | HUNGRY | HAMBRIENTO | state | - | OK |
| cat.happy | FELIZ | HAPPY | FELIZ | state | - | OK |
| cat.sleepy | COM SONO | SLEEPY | CON SUEÑO | state | - | CHECK |

Rows in section 4: 5 + 3 = 8.

---

## 5. CHECK rows: why and what to confirm

| ID | Why it is CHECK | Alternative to confirm |
|---|---|---|
| bf.yogurt | Regional: YOGUR is common in Latin America, YOGURT in other places | YOGUR (current) |
| dn.potatoes | Regional: PAPAS (most of Latin America) or PATATAS (Spain) | PAPAS, matching the Latin American dialect |
| ds.cupcake | MAGDALENA is a Spanish word for a muffin or cupcake; many countries say CUPCAKE or QUEQUITO | confirm with a native tester |
| prep.pick | ESCOGE is an adult word for choose; a child may understand AGARRA better | AGARRA or ESCOGE |
| teeth.3 | Short, but the phrase is not a common everyday form | CEPILLA LOS DE ADELANTE |
| teeth.4 | Short, but the phrase is not a common everyday form | CEPILLA POR DETRÁS |
| hair.4 | COLONIA means cologne; a child's perfume word is unclear | confirm with a native tester |
| cl.shorts | SHORTS is an English word used in Spanish; some say PANTALONETA or PANTALÓN CORTO | PANTALONETA or PANTALÓN CORTO |
| cl.hat | SOMBRERO is used in many places; GORRA is the word in Mexico | SOMBRERO or GORRA |
| wx.hot | CALUROSO is an adjective; children often say HACE CALOR | HACE CALOR (a phrase, not one word) |
| cat.sleepy | CON SUEÑO is the natural phrase for a person; a cat may sound better as a single word | confirm the phrase |

---

## 6. Font check (PixelFont and FontOrder)

Drawn by the pixel font (`FontOrder.CHARS`): A to Z, 0 to 9, ! ? : + - . ` ' ^ ~ , and the space.

Accented letters drawn (`PixelFont.ACCENTED`): Á É Í Ó Ú Ñ (Spanish) and À Â Ã Ê Ô Õ Ç (Portuguese).

Not drawn, so not used: Ü (not in `ACCENTED`), ¿ and ¡ (not in `FontOrder.CHARS`).

Forbidden by the rule, not used: % ( ) / =.

Used in this document: letters A to Z, the accents listed above, and the hyphen in GUARDA-CHUVA. No Ü, ¿, ¡, %, parentheses, slash or equal sign appear in any word.

Note: the game's words in `MealBonus.java` (LECHE, PAN, PLÁTANO, ARROZ, FRIJOLES, POLLO, ENSALADA, SOPA, PASTA, VERDURAS, AGUA, MAGDALENA, HELADO, SANDÍA, GALLETA) are reused here where the meaning fits.

Total rows in this document: 33 (meals) + 22 (routines) + 17 (dress) + 8 (pets) = 80. CHECK rows: 11.
