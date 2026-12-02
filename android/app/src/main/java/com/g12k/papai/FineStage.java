package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * The fine: a short side view cutscene (about 20 s) played when the police stopped the family car. A police car pulls over
 * behind it, the officer gets out, the passengers get out, the officer writes a ticket, a tow truck hooks the car and takes
 * it away, and the family goes on foot. Taps make the current step go faster; tapping the vehicles honks them.
 * It never touches the coins: the game already took them.
 */
final class FineStage extends Stage {
    static final int ARRIVE = 0, OFFICER_OUT = 1, PASSENGERS_OUT = 2, TICKET = 3, TOW_ARRIVE = 4, HOOK = 5, TOW_AWAY = 6,
            FAREWELL = 7, STEPS = 8;
    static final float[] DUR = {2.2f, 2.0f, 2.0f, 4.0f, 2.8f, 2.2f, 2.8f, 3.5f};
    static final float TOTAL;

    static {
        float t = 0;
        for (float d : DUR) t += d;
        TOTAL = t;
    }

    /** Lanes: the baseline (wheels) of the curb lane, the far lane and the feet on the sidewalk. */
    static final float BASE = 148f, FAR = 134f, FEET = 170f;
    static final float CAR_LEN = 60f, POLICE_LEN = 50f, TOW_LEN = 62f, TILT_MAX = 13f;
    static final int[] TOW_COLORS = {0xFFF2C230, 0xFFF6D04A, 0xFFE9B21E};

    final boolean classicCar;
    /** Companion sprite indexes shown (Pedro and Bia for the trio); the boy always comes after them. */
    final int[] comps;
    final int people;
    final boolean mustache;
    final int towColor;
    /** Random numbers for the scenery (house colors, sizes, tree spots), drawn once. */
    final int[] scn = new int[64];

    // step machine
    int step;
    float stepT;
    float boost;
    float sinceTap = 3f;
    float scroll;
    private final boolean[] fired = new boolean[24];
    final List<float[]> sparks = new ArrayList<>();

    // layout, recomputed every tick
    final float carHome, policeHome, towHome, doorX, standX;
    float carL, carTilt, policeL, towX, towY, cableLower, cableX, cableY, attachX, attachY, tipX, tipY;
    boolean towOn, towMoving, lights, doorPoliceOpen, doorCarOpen, carOn;
    boolean officerShown;
    float officerX, officerFeet;
    int officerDir = 1, officerPose;
    static final int POSE_STAND = 0, POSE_WALK = 1, POSE_WRITE = 2, POSE_HAND = 3, POSE_WAVE = 4;
    final float[] pX, pFeet;
    final int[] pDir;
    final boolean[] pOut, pMoving;
    boolean waving;
    boolean ticketOn;
    float ticketX, ticketY;
    private float honkCool;
    final FineBeats beats = new FineBeats();
    /** Seconds the last beat feedback has been showing, for the view. */
    float beatFlash = 9f;

    FineStage(Game game, long seed) {
        this(game, seed, false);
    }

    FineStage(Game game, long seed, boolean classicCar) {
        super(game, seed);
        this.classicCar = classicCar;
        this.comps = game.companion == Game.C_TRIO ? new int[]{Game.C_PEDRO, Game.C_BIA} : new int[]{game.companion};
        this.people = comps.length + 1;
        this.mustache = rnd.nextBoolean();
        this.towColor = TOW_COLORS[rnd.nextInt(TOW_COLORS.length)];
        for (int i = 0; i < scn.length; i++) scn[i] = rnd.nextInt(1 << 20);
        carHome = Math.round(viewW * 0.40f);
        policeHome = carHome - 54f;
        towHome = carHome + CAR_LEN + 8f;
        doorX = policeHome + 26f;
        standX = carHome + 6f;
        pX = new float[people];
        pFeet = new float[people];
        pDir = new int[people];
        pOut = new boolean[people];
        pMoving = new boolean[people];
        enter(ARRIVE);
        layout();
    }

    @Override
    String title() {
        return "MULTA!";
    }

    @Override
    float progress() {
        float done = 0;
        for (int i = 0; i < step; i++) done += DUR[i];
        done += Math.min(stepT, DUR[step]);
        return Math.max(0f, Math.min(1f, done / TOTAL));
    }

    @Override
    int music() {
        return 0;
    }

    @Override
    boolean siren() {
        return lights && !finished();
    }

    @Override
    boolean engine() {
        return towMoving && !finished();
    }

    @Override
    float engineRate() {
        return step == TOW_AWAY ? 1.2f : 0.9f;
    }

    /** How fast the current step runs: 1 normally, up to 3.2 right after a tap. */
    float rate() {
        return 1f + 2.2f * Math.min(1f, boost);
    }

    boolean idle() {
        return sinceTap > 2.5f;
    }

    /** True while the scene stands still waiting for the child's tap. */
    boolean holding() {
        return beats.waiting(step, stepT);
    }

    float targetX() {
        switch (step) {
            case OFFICER_OUT:
            case TICKET:
                return officerX;
            case PASSENGERS_OUT:
                return carHome + 30f;
            case FAREWELL:
                return restX(0);
            default:
                return towX + 24f;
        }
    }

    float targetY() {
        switch (step) {
            case OFFICER_OUT:
                return officerFeet - 14f;
            case TICKET:
                return FEET - 16f;
            case PASSENGERS_OUT:
                return BASE - 14f;
            case FAREWELL:
                return FEET - 16f;
            default:
                return towY - 14f;
        }
    }

    @Override
    void onDown(float x, float y) {
        sinceTap = 0f;
        boost = holding() ? 0f : 1f;
        sparks.add(new float[]{x, y, 0f});
        if (beats.tap(step, stepT, x, y, targetX(), targetY())) {
            sound(step == TICKET ? Game.S_BUMP : step == TOW_ARRIVE ? Game.S_HONK : Game.S_FRUIT);
            beatFlash = 0f;
            return;
        }
        if (honkCool <= 0f) {
            if (towHit(x, y)) {
                sound(Game.S_HONK);
                honkCool = 0.4f;
            } else if (policeHit(x, y)) {
                sound(Game.S_POLICE);
                honkCool = 0.4f;
            }
        }
    }

    boolean policeHit(float x, float y) {
        return policeL > -POLICE_LEN && policeL < viewW && x >= policeL - 3 && x <= policeL + POLICE_LEN + 3 && y >= BASE - 32 && y <= BASE + 6;
    }

    boolean towHit(float x, float y) {
        return towOn && x >= towX - 14 && x <= towX + TOW_LEN + 2 && y >= towY - 36 && y <= towY + 6;
    }

    @Override
    void tick(float dt) {
        sinceTap += dt;
        honkCool -= dt;
        boost = Math.max(0f, boost - dt / 1.2f);
        for (int i = sparks.size() - 1; i >= 0; i--) {
            float[] s = sparks.get(i);
            s[2] += dt / 0.5f;
            if (s[2] >= 1f) sparks.remove(i);
        }
        beatFlash += dt;
        float d = dt * rate();
        stepT += d;
        if (beats.blocks(step, stepT)) {
            stepT = FineBeats.HOLD[step];
            d = 0f;
            if (beats.update(dt, step, stepT)) {
                sound(Game.S_BUTTON);
                beatFlash = 0f;
            }
        }
        if (step == FAREWELL && stepT > 1.7f) scroll += d * 35f * Math.min(1f, (stepT - 1.7f) * 2f);
        events();
        if (stepT >= DUR[step]) {
            if (step == STEPS - 1) {
                stepT = DUR[step];
                layout();
                finish();
                return;
            }
            stepT -= DUR[step];
            enter(++step);
        }
        layout();
    }

    private boolean once(int id) {
        if (fired[id]) return false;
        fired[id] = true;
        return true;
    }

    private void enter(int s) {
        step = s;
        switch (s) {
            case OFFICER_OUT:
                sound(Game.S_BUTTON);
                say("en", "POLICE");
                say("es", "POLICÍA");
                break;
            case PASSENGERS_OUT:
                sound(Game.S_BUTTON);
                break;
            case TOW_ARRIVE:
                sound(Game.S_HONK);
                say("en", "TOW TRUCK");
                say("es", "GRÚA");
                break;
            case TOW_AWAY:
                sound(Game.S_WHOOSH);
                break;
            default:
                break;
        }
    }

    private void events() {
        float t = stepT;
        switch (step) {
            case ARRIVE:
                if (t > 1.4f && once(0)) sound(Game.S_SKID);
                break;
            case PASSENGERS_OUT:
                for (int i = 0; i < people; i++) {
                    if (t > 0.2f + i * 0.4f + 0.9f && once(1 + i)) sound(Game.S_JUMP);
                }
                break;
            case TICKET:
                if (t > 0.3f && once(5)) talk(0, Lines.get("stage.fine.sorry_officer"));
                if (t > 0.8f && once(6)) sound(Game.S_BOING);
                if (t > 1.3f && once(7)) sound(Game.S_BUMP);
                if (t > 2.4f && once(8)) sound(Game.S_TALK_LO);
                break;
            case TOW_ARRIVE:
                if (t > 1.7f && once(9)) sound(Game.S_BEEP);
                if (t > 2.0f && once(10)) sound(Game.S_BEEP);
                if (t > 2.3f && once(11)) sound(Game.S_BEEP);
                break;
            case HOOK:
                if (t > 0.9f && once(12)) sound(Game.S_BUMP);
                if (t > 1.0f && once(13)) talk(1, Lines.get("stage.fine.oh_no_our_car"));
                break;
            case FAREWELL:
                if (t > 0.3f && once(14)) talk(0, Lines.get("stage.fine.lets_walk_call", "call", game.who().call));
                if (t > 1.7f && once(15)) sound(Game.S_GO);
                break;
            default:
                break;
        }
    }

    /** True while the officer's own speech bubble is on screen. */
    boolean officerSays() {
        return step == TICKET && stepT > 2.4f;
    }

    static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    static float smooth(float t) {
        t = clamp01(t);
        return t * t * (3f - 2f * t);
    }

    float restX(int i) {
        return carHome + 30f + i * 16f;
    }

    /** Where the passenger sits inside the car (the window). */
    float seatX(int i) {
        return carHome + (classicCar ? 20f : 34f) + i * 8f;
    }

    private void layout() {
        float u = clamp01(stepT / DUR[step]);
        float t = stepT;
        // police car
        if (step == ARRIVE) {
            float e = 1f - (1f - u) * (1f - u);
            policeL = lerp(-70f, policeHome, e);
        } else if (step < TOW_AWAY) {
            policeL = policeHome;
        } else if (step == TOW_AWAY) {
            float v = clamp01((u - 0.3f) / 0.7f);
            policeL = policeHome + (viewW + 120f - policeHome) * v * v;
        } else {
            policeL = viewW + 300f;
        }
        lights = policeL < viewW;
        doorPoliceOpen = false;
        doorCarOpen = false;

        // officer
        officerShown = false;
        officerDir = 1;
        officerPose = POSE_STAND;
        officerX = standX;
        officerFeet = FEET;
        switch (step) {
            case OFFICER_OUT:
                doorPoliceOpen = u > 0.05f && u < 0.7f;
                if (u >= 0.15f) {
                    officerShown = true;
                    officerPose = POSE_WALK;
                    if (u < 0.3f) {
                        float v = (u - 0.15f) / 0.15f;
                        officerX = doorX + 3f * v;
                        officerFeet = lerp(BASE - 6f, FEET, v);
                    } else {
                        officerX = lerp(doorX + 3f, standX, (u - 0.3f) / 0.7f);
                    }
                }
                break;
            case PASSENGERS_OUT:
                officerShown = true;
                break;
            case TICKET:
                officerShown = true;
                officerPose = t < 1.7f ? POSE_WRITE : t < 2.6f ? POSE_HAND : POSE_STAND;
                break;
            case TOW_ARRIVE:
                officerShown = true;
                break;
            case HOOK:
                doorPoliceOpen = u > 0.3f && u < 0.85f;
                if (u < 0.5f) {
                    officerShown = true;
                    officerPose = POSE_WALK;
                    officerDir = -1;
                    officerX = lerp(standX, doorX, u / 0.5f);
                }
                break;
            default:
                break;
        }

        // passengers
        waving = false;
        for (int i = 0; i < people; i++) {
            pMoving[i] = false;
            pDir[i] = -1;
            if (step < PASSENGERS_OUT) {
                pOut[i] = false;
                pX[i] = seatX(i);
                pFeet[i] = BASE - 8f;
                continue;
            }
            float pu = 1f;
            if (step == PASSENGERS_OUT) pu = clamp01((t - 0.2f - i * 0.4f) / 0.9f);
            pOut[i] = pu > 0f;
            pX[i] = lerp(seatX(i), restX(i), pu);
            pFeet[i] = lerp(BASE - 8f, FEET, pu) - 10f * (float) Math.sin(Math.PI * pu);
            pMoving[i] = step == PASSENGERS_OUT && pu > 0f && pu < 1f;
            if (pMoving[i]) pDir[i] = 1;
            if (step == FAREWELL) {
                pDir[i] = 1;
                waving = t < 1.7f;
                if (t >= 1.7f) {
                    float wu = clamp01((t - 1.7f) / (DUR[FAREWELL] - 1.7f));
                    pX[i] = restX(i) + 30f * wu * wu;
                    pMoving[i] = true;
                }
            }
        }
        doorCarOpen = step == PASSENGERS_OUT && t > 0.1f && t < 1.85f;

        // ticket
        ticketOn = false;
        if (step == TICKET && t >= 1.7f) {
            ticketOn = true;
            float v = smooth((t - 1.7f) / 0.8f);
            ticketX = lerp(officerX + 11f, pX[0] - 6f, v);
            ticketY = lerp(FEET - 19f, pFeet[0] - 14f, v);
        } else if (step > TICKET) {
            ticketOn = true;
            ticketX = pX[0] + pDir[0] * 6f;
            ticketY = pFeet[0] - 14f;
        }

        // tow truck and the family car
        towOn = step >= TOW_ARRIVE && step <= TOW_AWAY && towX < viewW + 100f;
        towMoving = false;
        towY = BASE;
        cableLower = 0f;
        carTilt = 0f;
        carL = carHome;
        carOn = true;
        if (step == TOW_ARRIVE) {
            towMoving = true;
            if (u < 0.55f) {
                float e = 1f - (1f - u / 0.55f) * (1f - u / 0.55f);
                towX = lerp(-90f, towHome + 36f, e);
                towY = FAR;
            } else if (u < 0.62f) {
                towX = towHome + 36f;
                towY = FAR;
            } else {
                float v = smooth((u - 0.62f) / 0.38f);
                towX = lerp(towHome + 36f, towHome, v);
                towY = lerp(FAR, BASE, v);
            }
        } else if (step == HOOK) {
            towX = towHome;
            cableLower = clamp01(t / 0.9f);
            carTilt = TILT_MAX * smooth((t - 0.9f) / 1.2f);
        } else if (step == TOW_AWAY) {
            towMoving = true;
            towX = towHome + (viewW + 150f - towHome) * u * u;
            cableLower = 1f;
            carTilt = TILT_MAX;
            carL = towX - 8f - CAR_LEN;
        } else if (step > TOW_AWAY) {
            towX = viewW + 400f;
            carL = viewW + 400f;
            carOn = false;
        } else {
            towX = -200f;
        }
        // cable: from the boom tip down to the hook point on the car front
        tipX = towX - 12f;
        tipY = towY - 30f;
        double a = Math.toRadians(carTilt);
        float dx = CAR_LEN - 5f - 10f, dy = -13f;
        attachX = carL + 10f + (float) (dx * Math.cos(a) + dy * Math.sin(a));
        attachY = BASE + (float) (-dx * Math.sin(a) + dy * Math.cos(a));
        cableX = lerp(tipX, attachX, cableLower);
        cableY = lerp(tipY, attachY, cableLower);
    }
}
