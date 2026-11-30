package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * The crossing at the school gate: three streets to cross holding hands. The big light cycles green, yellow, red;
 * the child waits for the walking man, looks left and right (the two eye arrows), then taps VAI and they cross on the zebra.
 * The colors are named in Portuguese, English and Spanish, the passing cars are counted aloud, round 2 brings two lanes and
 * the school bus. No fail state (see TrafficLightRules). Glue only: the rules, the cars and the street life live in their
 * own classes. No Android classes.
 */
final class TrafficLightStage extends Stage {
    static final String[][] WORDS = {
            {"VERDE", "GREEN", "VERDE"},
            {"AMARELO", "YELLOW", "AMARILLO"},
            {"VERMELHO", "RED", "ROJO"},
            {"ÔNIBUS", "BUS", "AUTOBÚS"},
    };
    static final int W_GREEN = 0, W_YELLOW = 1, W_RED = 2, W_BUS = 3;
    static final String[] NUMBERS = {"ZERO", "UM", "DOIS", "TRÊS", "QUATRO", "CINCO", "SEIS", "SETE", "OITO", "NOVE", "DEZ",
            "ONZE", "DOZE"};
    static final int COINS_PER_CROSSING = 2, COINS_PERFECT = 1, COINS_END = 5;
    static final float WORD_TIME = 2.6f, SPEAK_GAP = 1.6f;

    static final class Pop {
        float x, y, t;
        String text;
        boolean sparkle;
    }

    final TrafficLightRules rules;
    final TrafficLightTraffic traffic;
    final TrafficLightLife life;
    final CarCounter counter = new CarCounter();
    final List<Pop> pops = new ArrayList<>();
    /** The cars counted in this round, and a little bounce when it grows. */
    int counted;
    float countPop;
    /** The word card: index into WORDS while wordTime runs. */
    int word = -1;
    float wordTime;
    private final boolean[] trioSpoken = new boolean[WORDS.length];
    private float speakCool, honkCool;
    /** The "OLHA!" nudge on the arrows after a GO without looking. */
    float nagTime;
    boolean busSeen;
    private int lastState = TrafficLightRules.WAIT;
    /** When the current street started (for the fade in). */
    float roundStart;

    TrafficLightStage(Game g, long seed) {
        super(g, seed);
        rules = new TrafficLightRules(rnd);
        traffic = new TrafficLightTraffic(rnd, viewW);
        life = new TrafficLightLife(rnd, viewW);
        talk(0, Lines.get("stage.traffic.hold_my_hand_call", "call", game.who().call));
    }

    @Override
    String title() {
        return "O SEMÁFORO!";
    }

    @Override
    float progress() {
        return rules.progress();
    }

    @Override
    int music() {
        return 0;
    }

    @Override
    void tick(float dt) {
        if (speakCool > 0) speakCool -= dt;
        if (honkCool > 0) honkCool -= dt;
        if (wordTime > 0) wordTime -= dt;
        if (countPop > 0) countPop -= dt;
        if (nagTime > 0) nagTime -= dt;
        counter.tick(dt);
        int passedNow = traffic.tick(dt, rules.light, rules.round);
        if (passedNow > 0) onCarsPassed();
        life.tick(dt, rules.walkGreen());
        int ev = rules.tick(dt, traffic.zebraClear());
        if ((ev & TrafficLightRules.EV_LIGHT) != 0) onLight();
        if ((ev & TrafficLightRules.EV_WALK) != 0) onWalk();
        if ((ev & TrafficLightRules.EV_ASSIST) != 0) talk(0, Lines.get("stage.traffic.look_with_me_left_right"));
        if ((ev & TrafficLightRules.EV_LOOK) != 0) sound(Game.S_WHOOSH);
        if (rules.state == TrafficLightRules.CROSSING && lastState != TrafficLightRules.CROSSING) onGo();
        lastState = rules.state;
        if ((ev & TrafficLightRules.EV_ARRIVED) != 0) onArrived();
        if ((ev & TrafficLightRules.EV_ROUND) != 0) onRound();
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.t += dt;
            p.y -= dt * 14;
            if (p.t > 1.2f) pops.remove(i);
        }
        if ((ev & TrafficLightRules.EV_DONE) != 0) {
            addCoins(COINS_END);
            finish();
        }
    }

    // ------------------------------------------------------------------ events

    private void onCarsPassed() {
        for (TrafficLightTraffic.Car c : traffic.passed) {
            if (c.kind == TrafficLightTraffic.BUS && !busSeen) {
                busSeen = true;
                showWord(W_BUS, true);
            }
            if (rules.state == TrafficLightRules.WAIT || rules.state == TrafficLightRules.WOBBLE) {
                // a friendly honk now and then while they wait (the birds on the wire fly off)
                if (honkCool <= 0 && rnd.nextInt(3) == 0) honk(c);
            }
        }
    }

    /** The child tapped a car: the next number, said aloud, shown on the car. */
    private void onCounted(TrafficLightTraffic.Car car) {
        counted = counter.count;
        countPop = 0.4f;
        pop((car.lo() + car.hi()) / 2f, car.lane == 0 ? 84 : 62, String.valueOf(counted), counted % 5 == 0);
        if (counted < NUMBERS.length) say("pt", NUMBERS[counted]);
        sound(counted % 5 == 0 ? Game.S_COIN : Game.S_FRUIT);
        if (counted == 3) talk(0, Lines.get("stage.traffic.so_many_cars"));
        if (honkCool <= 0 && rnd.nextInt(3) == 0) honk(car);
    }

    private void honk(TrafficLightTraffic.Car c) {
        if (c == null) return;
        c.honk = 1f;
        honkCool = 0.8f;
        sound(Game.S_HONK);
        life.scare();
    }

    private void onLight() {
        switch (rules.light) {
            case TrafficLightRules.CAR_GREEN: showWord(W_GREEN, false); break;
            case TrafficLightRules.CAR_YELLOW: showWord(W_YELLOW, false); sound(Game.S_BEEP); break;
            case TrafficLightRules.ALL_RED: showWord(W_RED, false); break;
            default: break;
        }
    }

    private void onWalk() {
        sound(Game.S_GREEN);
        talk(0, rules.round == 0 ?  Lines.get("stage.traffic.the_light_turned_green_look")  :  Lines.get("stage.traffic.green_light_look_both_ways"));
    }

    /** The word card, spoken: the first time a word shows it is said in the three languages, then in Portuguese only. */
    private void showWord(int w, boolean force) {
        word = w;
        wordTime = WORD_TIME;
        if (!force && speakCool > 0 && trioSpoken[w]) return;
        say("pt", WORDS[w][0]);
        if (!trioSpoken[w]) {
            say("en", WORDS[w][1]);
            say("es", WORDS[w][2]);
            trioSpoken[w] = true;
        }
        speakCool = SPEAK_GAP;
    }

    private void onGo() {
        sound(Game.S_GO);
        talk(1, Lines.get("stage.traffic.lets_go"));
    }

    private void onArrived() {
        int n = COINS_PER_CROSSING + (rules.perfect ? COINS_PERFECT : 0);
        addCoins(n);
        sound(Game.S_FRUIT);
        float y = 54;
        pop(traffic.zebraX, y, "+" + n, true);
        if (counted > 0) pop(traffic.zebraX, y + 14, counted + " CARROS", false);
        if (rules.crossed >= TrafficLightRules.ROUNDS) talk(0, Lines.get("stage.traffic.we_arrived_at_school_well"));
        else talk(0, rules.perfect ?  Lines.get("stage.traffic.yes_you_waited_for_green")  :  Lines.get("stage.traffic.well_done_we_crossed"));
    }

    private void onRound() {
        traffic.setRound(rules.round);
        roundStart = time;
        life.newNeighbor();
        counted = 0;
        counter.reset();
        busSeen = false;
        if (rules.round == 1) talk(0, Lines.get("stage.traffic.now_it_is_two_ways"));
        else talk(0, Lines.get("stage.traffic.the_last_street_school_is"));
    }

    private void pop(float x, float y, String text, boolean sparkle) {
        Pop p = new Pop();
        p.x = x;
        p.y = y;
        p.text = text;
        p.sparkle = sparkle;
        pops.add(p);
    }

    // ------------------------------------------------------------------ touch

    /** The three big zones: left third looks left, right third looks right, the middle is VAI. */
    int zoneOf(float x) {
        if (x < viewW * 0.3f) return -1;
        if (x > viewW * 0.7f) return 1;
        return 0;
    }

    @Override
    void onDown(float x, float y) {
        if (y < CarCounter.AREA_BOTTOM && rules.state != TrafficLightRules.ARRIVED && rules.state != TrafficLightRules.DONE) {
            TrafficLightTraffic.Car car = counter.tap(traffic, x, y);
            if (car != null) {
                onCounted(car);
                return;
            }
        }
        int z = zoneOf(x);
        if (z != 0) {
            boolean counts = rules.tapLook(z);
            if (rules.state == TrafficLightRules.WAIT) sound(counts ? Game.S_TWEET : Game.S_BUTTON);
            if (counts && rules.lookedLeft && rules.lookedRight) talk(1, Lines.get("stage.traffic.no_cars_coming"));
            return;
        }
        switch (rules.tapGo()) {
            case TrafficLightRules.EARLY:
                talk(0, Lines.get("stage.traffic.wait_for_green"));
                sound(Game.S_SKID);
                TrafficLightTraffic.Car c = traffic.honkNearest();
                if (c != null) honk(c);
                break;
            case TrafficLightRules.NEED_LOOK:
                nagTime = 1.6f;
                sound(Game.S_BUTTON);
                talk(0, rules.assisting ?  Lines.get("stage.traffic.look_with_me_left_right")  :  Lines.get("stage.traffic.first_look_both_ways"));
                break;
            default:
                break;
        }
    }
}
