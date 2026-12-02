package com.g12k.papai;

import com.g12k.papai.crossing.CrossingLight;
import com.g12k.papai.crossing.CrossingRules;
import com.g12k.papai.input.ControlPad;

import java.util.ArrayList;
import java.util.List;

/**
 * The street crossing at the school gate: two lanes and a zebra. The child walks the pair with the stick to the far side,
 * but only when the walkers have their light (the cars are on red) and no car is near. The lamp shows its color with the
 * word in the chosen language, a small see-through eye button looks sideways and shows the cars that hide at the ends of the
 * street, and a wrong step bumps the pair gently back to the curb with a hint. Three streets, each quicker. Glue only: the
 * rules (crossing package), the cars and the street life live in their own classes. No Android classes.
 */
final class TrafficLightStage extends Stage {
    static final int COINS_PER_CROSSING = 2, COINS_PERFECT = 1, COINS_END = 5;
    static final float SPEAK_GAP = 1.2f, WORD_TIME = 2.2f;

    static final class Pop {
        float x, y, t;
        String text;
        boolean sparkle;
    }

    final CrossingRules rules = new CrossingRules();
    final TrafficLightTraffic traffic;
    final TrafficLightLife life;
    final ControlPad pad;
    final List<Pop> pops = new ArrayList<>();
    /** The color word flashes beside the lamp for this long after the light changes. */
    float wordTime;
    /** The pair shakes and the stars spin while this runs (after a bump). */
    float bumpTime;
    /** The threat the last look showed: the cars in danger are marked while the look lasts. */
    float lastThreat = CrossingRules.NO_THREAT;
    /** When the current street started (for the fade in). */
    float roundStart;
    private float speakCool, honkCool;
    private boolean saidNoCars;

    TrafficLightStage(Game g, long seed) {
        super(g, seed);
        traffic = new TrafficLightTraffic(rnd, viewW);
        life = new TrafficLightLife(rnd, viewW);
        pad = new ControlPad(viewW, game.safeL, game.safeR);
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

    /** The word of the lamp now, in the catalog language. */
    String lampWord() {
        return CrossingWords.color(Lines.catalog(), rules.light.color());
    }

    @Override
    void tick(float dt) {
        if (speakCool > 0) speakCool -= dt;
        if (honkCool > 0) honkCool -= dt;
        if (wordTime > 0) wordTime -= dt;
        if (bumpTime > 0) bumpTime -= dt;
        traffic.tick(dt, rules.light.phase, rules.round);
        life.tick(dt, rules.light.walk());
        float threat = traffic.threat(rules.light.walk());
        int lane = CrossingRules.laneAt(rules.t);
        boolean hit = lane >= 0 && traffic.carOnZebra(lane);
        boolean lookedBefore = rules.look.active();
        float tBefore = rules.t;
        int ev = rules.tick(dt, -pad.stick.axisY(), threat, traffic.zebraClear(), hit);
        lastThreat = threat;
        if (tBefore < CrossingRules.STEP_OFF && rules.t >= CrossingRules.STEP_OFF && (ev & CrossingRules.EV_BUMP) == 0) talk(1, Lines.get("stage.traffic.lets_go"));
        if (rules.lateCarDue() && traffic.spawnLate()) rules.lateCarSent();
        if (lookedBefore && !rules.look.active() && threat >= CrossingRules.DANGER && !saidNoCars) {
            saidNoCars = true;
            talk(1, Lines.get("stage.traffic.no_cars_coming"));
        }
        if ((ev & CrossingRules.EV_LIGHT) != 0) onLight();
        if ((ev & CrossingRules.EV_WALK) != 0) onWalk();
        if ((ev & CrossingRules.EV_ASSIST) != 0) talk(0, Lines.get("stage.traffic.look_with_me_left_right"));
        if ((ev & CrossingRules.EV_BUMP) != 0) onBump();
        if ((ev & CrossingRules.EV_ARRIVED) != 0) onArrived();
        if ((ev & CrossingRules.EV_ROUND) != 0) onRound();
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.t += dt;
            p.y -= dt * 14;
            if (p.t > 1.2f) pops.remove(i);
        }
        if ((ev & CrossingRules.EV_DONE) != 0) {
            addCoins(COINS_END);
            finish();
        }
    }

    // ------------------------------------------------------------------ events

    /** The lamp changed: its word is shown and said in the language the child chose. */
    private void onLight() {
        wordTime = WORD_TIME;
        if (rules.light.phase == CrossingLight.P_YELLOW) sound(Game.S_BEEP);
        if (speakCool <= 0) {
            say(Lines.catalog().language(), lampWord());
            speakCool = SPEAK_GAP;
        }
        saidNoCars = false;
    }

    private void onWalk() {
        sound(Game.S_GREEN);
        talk(0, CrossingWords.walkNow(Lines.catalog()));
        if (rules.round == 0 && rules.bumps == 0 && rules.crossed == 0) talk(1, Lines.get("stage.traffic.look_tip"));
    }

    private void onBump() {
        sound(Game.S_SKID);
        bumpTime = 0.9f;
        pop(traffic.zebraX, 148, "!", false);
        talk(0, CrossingWords.bumpHint(Lines.catalog(), rules.light.color(), rules.bumpReason));
        if (rules.bumpReason == CrossingRules.R_CAR && honkCool <= 0) {
            TrafficLightTraffic.Car c = traffic.honkNearest();
            if (c != null) sound(Game.S_HONK);
            honkCool = 0.8f;
            life.scare();
        }
    }

    private void onArrived() {
        boolean good = rules.perfect && rules.looked;
        int n = COINS_PER_CROSSING + (good ? COINS_PERFECT : 0);
        addCoins(n);
        sound(Game.S_FRUIT);
        pop(traffic.zebraX, 54, "+" + n, true);
        if (rules.crossed >= CrossingRules.ROUNDS) talk(0, Lines.get("stage.traffic.we_arrived_at_school_well"));
        else talk(0, good ? Lines.get("stage.traffic.yes_you_waited_for_green") : Lines.get("stage.traffic.well_done_we_crossed"));
    }

    private void onRound() {
        traffic.setRound(rules.round);
        roundStart = time;
        life.newNeighbor();
        saidNoCars = false;
        if (rules.round == 1) talk(0, Lines.get("stage.traffic.cars_faster"));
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

    @Override
    boolean fingerDown(int id, float x, float y) {
        ControlPad.Role role = pad.down(id, x, y, true, true);
        if (role == ControlPad.Role.NONE) return false;
        if (role == ControlPad.Role.BUTTON && rules.lookAround()) sound(Game.S_WHOOSH);
        return true;
    }

    @Override
    boolean fingerMove(int id, float x, float y) {
        return pad.move(id, x, y);
    }

    @Override
    boolean fingerUp(int id) {
        return pad.up(id) != ControlPad.Role.NONE;
    }

    @Override
    void fingersCancel() {
        pad.reset();
    }
}
