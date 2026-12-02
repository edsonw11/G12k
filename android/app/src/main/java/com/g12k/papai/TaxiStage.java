package com.g12k.papai;

import com.g12k.papai.racing.RaceEvent;
import com.g12k.papai.racing.RaceObstacle;
import com.g12k.papai.racing.TaxiRaceRules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The taxi race: the boy picks up a passenger at the curb, then races down a three lane road to the place in the bubble.
 * Swipe up or down, or tap above or below the car, to change lane; hold the boost button for a short burst. Cones, slow cars,
 * crossing animals and red lights cost a few coins and a short stagger, coin lines pay for good lanes, and at the end the
 * passenger gets out and the place is named in English and Spanish. The rules live in TaxiRaceRules; this class glues them
 * to the touch, the sounds, the coins and the words. No game over: a child who does not touch the screen gets an autopilot.
 */
final class TaxiStage extends Stage {
    // places
    static final int BAKERY = 0, PARK = 1, SCHOOL = 2, HOSPITAL = 3, ZOO = 4, BEACH = 5;
    static final int IDS = 6;
    static final String[] EN = {"BAKERY", "PARK", "SCHOOL", "HOSPITAL", "ZOO", "BEACH"};
    static final String[] ES = {"PANADERÍA", "PARQUE", "ESCUELA", "HOSPITAL", "ZOOLÓGICO", "PLAYA"};
    /** Catalog keys of what a passenger says for each place (the text is in assets/lines). */
    static final String[] DEST_LINE = {"stage.taxi.dest_bakery", "stage.taxi.dest_park", "stage.taxi.dest_school", "stage.taxi.dest_hospital",
        "stage.taxi.dest_zoo", "stage.taxi.dest_beach"};
    // passenger types
    static final int GRANDMA = 0, BRIEFCASE = 1, KID = 2, DOG_LADY = 3, WORKER = 4, CLOWN = 5, CHEF = 6, TYPES = 7;
    /** Catalog keys of what each kind of passenger says. */
    static final String[] TYPE_LINE = {"stage.taxi.type_grandma", "stage.taxi.type_briefcase", "stage.taxi.type_kid", "stage.taxi.type_dog_lady",
        "stage.taxi.type_worker", "stage.taxi.type_clown", "stage.taxi.type_chef"};

    // crossing animals (index into ANIMAL_EN / ANIMAL_ES, the same numbers the race rules use)
    static final int DUCK = 0, GIRAFFE = 1, HIPPO = 2, LION = 3, ANIMALS = 4;
    static final String[] ANIMAL_EN = {"DUCK", "GIRAFFE", "HIPPO", "LION"};
    static final String[] ANIMAL_ES = {"PATO", "JIRAFA", "HIPOPÓTAMO", "LEÓN"};

    static final float BOARD_TIME = 1.6f, WAVE_TIME = 0.5f, WALK_TIME = 0.8f, AUTO_AFTER = 4f, SWIPE = 12f, TAP_BAND = 9f;
    static final float LANE_Y0 = 132f, LANE_STEP = 18f;
    static final float PICK_X = 44f;

    /** The text on screen for a crossing animal: the font has no slash, so a dash joins the two languages. */
    static String label(int kind) {
        return ANIMAL_EN[kind] + " - " + ANIMAL_ES[kind];
    }

    /** Where the wheels of a car in lane position pos (0..2) touch the road. */
    static float laneY(float pos) {
        return LANE_Y0 + LANE_STEP * pos;
    }

    static final class Place {
        final float x;
        final int id;

        Place(float x, int id) {
            this.x = x;
            this.id = id;
        }
    }

    static final class Pop {
        final String text;
        final float x, y;
        final int color;
        float t;

        Pop(String text, float x, float y, int color) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.color = color;
        }
    }

    final TaxiRaceRules race;
    final List<Place> places = new ArrayList<>();
    final List<Pop> pops = new ArrayList<>();
    final int destId, ptype;
    final String line;

    float cam, lean;
    /** True while a finger is on the screen. */
    boolean hold;
    boolean boostHeld, auto, boarding = true, riding;
    float idle, boardT;
    /** Set when the passenger is ready to speak, until the boy's talk bubble is gone. */
    boolean linePending;
    int hits, coinsTaken;
    float wobbleT, bubbleT;
    String bubble = "";
    // animations for the view
    float dropT = -1, dropX;
    int nameKind = -1;
    float nameT;
    int learnId = -1;
    float learnT;
    int lastGain;
    private boolean started, gesture;
    private float gestureY;

    TaxiStage(Game game, long seed) {
        super(game, seed);
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < IDS; i++) ids.add(i);
        Collections.shuffle(ids, rnd);
        destId = ids.get(0);
        ptype = rnd.nextInt(TYPES);
        line = Lines.get(rnd.nextBoolean() ? DEST_LINE[destId] : TYPE_LINE[ptype]);
        race = new TaxiRaceRules(rnd.nextLong());
        places.add(new Place(TaxiRaceRules.LENGTH + 30f, destId));
        float x = 700f;
        for (int n = 1; n < IDS && x < TaxiRaceRules.LENGTH - 400f; n++) {
            places.add(new Place(x, ids.get(n)));
            x += 900f + rnd.nextFloat() * 700f;
        }
        cam = carX() - carScreenX();
    }

    @Override
    String title() {
        return "CORRIDA DO TÁXI!";
    }

    @Override
    float progress() {
        if (finished()) return 1f;
        return Math.min(0.99f, race.progress());
    }

    @Override
    boolean engine() {
        return riding && race.speed() > 0.5f;
    }

    @Override
    float engineRate() {
        return 0.75f + Math.min(1f, race.speed() / 120f) * 0.85f;
    }

    @Override
    int music() {
        return 1;
    }

    float carX() {
        return race.x();
    }

    float carScreenX() {
        return Math.max(72f, viewW * 0.30f);
    }

    float finishX() {
        return TaxiRaceRules.LENGTH;
    }

    /** The boost button in the bottom right corner: x, y, width, height. */
    float[] boostRect() {
        return TaxiLayout.boost(viewW, game.safeR);
    }

    boolean inBoostButton(float x, float y) {
        float[] r = boostRect();
        return x >= r[0] - 4 && x <= r[0] + r[2] + 4 && y >= r[1] - 4 && y <= r[1] + r[3] + 4;
    }

    // ---------------------------------------------------------------- input

    @Override
    void onDown(float x, float y) {
        idle = 0;
        hold = true;
        if (inBoostButton(x, y)) {
            boostHeld = true;
            race.setBoostHeld(true);
            return;
        }
        gesture = true;
        gestureY = y;
        // a tap above or below the car moves one lane that way; a tap on the car does nothing yet (it may start a swipe)
        float carY = laneY(race.lanePos()) - 14f;
        if (y < carY - TAP_BAND) move(-1);
        else if (y > carY + TAP_BAND) move(1);
    }

    @Override
    void onMove(float x, float y) {
        idle = 0;
        if (!gesture || boostHeld || Math.abs(y - gestureY) < SWIPE) return;
        move(y < gestureY ? -1 : 1);
        gestureY = y;
    }

    @Override
    void onUp(float x, float y) {
        hold = false;
        boostHeld = false;
        gesture = false;
        race.setBoostHeld(false);
        idle = 0;
    }

    private void move(int dir) {
        if (riding) race.changeLane(dir);
    }

    // ---------------------------------------------------------------- rules

    @Override
    void tick(float dt) {
        if (!started) {
            started = true;
            sound(Game.S_DOORBELL);
            talk(1, Lines.get("stage.taxi.i_am_the_driver"));
            talk(0, Lines.get("stage.taxi.hold_on_tight_call", "call", game.who().call));
        }
        if (!hold) idle += dt;
        auto = idle >= AUTO_AFTER;
        wobbleT = Math.max(0, wobbleT - dt);
        bubbleT = Math.max(0, bubbleT - dt);
        learnT = Math.max(0, learnT - dt);
        nameT = Math.max(0, nameT - dt);
        if (dropT >= 0) dropT = dropT + dt > 1.8f ? -1 : dropT + dt;
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.t += dt;
            if (p.t > 1.3f) pops.remove(i);
        }
        if (boarding) {
            boardT += dt;
            if (boardT >= BOARD_TIME) {
                boarding = false;
                riding = true;
                linePending = true;
                talk(0, Lines.get("stage.taxi.lets_go_call", "call", game.who().call));
            }
        } else if (!race.finished()) {
            if (auto) steer();
            float v0 = race.speed();
            race.tick(dt);
            lean += ((race.speed() - v0) / Math.max(dt, 0.0001f) / 60f - lean) * Math.min(1f, 6f * dt);
            for (RaceEvent e : race.drainEvents()) handle(e);
        }
        // the passenger speaks after the boy's bubble: one bubble at a time
        if (linePending && riding && game.speech.isEmpty()) {
            linePending = false;
            bubble = line;
            bubbleT = 3.2f;
        }
        float goal = carX() - carScreenX() + race.speed() * 0.25f;
        cam += (goal - cam) * (1f - (float) Math.exp(-3.2f * dt));
    }

    /** The autopilot of a child who does not touch the screen: it dodges slowly, one lane at a time. */
    private void steer() {
        int want = race.suggestedLane();
        if (want != race.lane()) race.changeLane(want < race.lane() ? -1 : 1);
    }

    private void handle(RaceEvent e) {
        switch (e.type) {
            case LANE:
                sound(Game.S_WHOOSH);
                break;
            case BOOST:
                sound(Game.S_DASH);
                break;
            case COIN:
                coinsTaken++;
                addCoins(1);
                break;
            case WARN:
                RaceObstacle.Animal a = (RaceObstacle.Animal) e.obstacle;
                nameKind = a.animal;
                nameT = 3.2f;
                say("en", ANIMAL_EN[a.animal]);
                say("es", ANIMAL_ES[a.animal]);
                break;
            case HIT:
                hits++;
                addCoins(-e.coins);
                wobbleT = 0.6f;
                sound(Game.S_BUMP);
                pops.add(new Pop(Lines.get("stage.taxi.bump_coins", "n", String.valueOf(e.coins)), carX(), 100, 0xFFFF6A5A));
                break;
            default:
                dropOff();
                break;
        }
    }

    private void dropOff() {
        int gain = 3 + (hits == 0 ? 2 : hits <= 2 ? 1 : 0);
        boolean tip = rnd.nextFloat() < 0.4f;
        if (tip) gain += 1 + rnd.nextInt(2);
        addCoins(gain);
        lastGain = gain;
        pops.add(new Pop("+" + gain, carX(), 100, 0xFFFFD84A));
        if (tip) pops.add(new Pop(Lines.get("stage.taxi.tip"), carX(), 86, 0xFFFFFFFF));
        sound(Game.S_UNLOCK);
        say("en", EN[destId]);
        say("es", ES[destId]);
        learnId = destId;
        learnT = 3.4f;
        dropT = 0;
        dropX = carX();
        bubble = Lines.get("stage.taxi.thanks");
        bubbleT = 1.6f;
        riding = false;
        talk(1, Lines.get("stage.taxi.now_i_walk_back"));
        finish();
    }
}
