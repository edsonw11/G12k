package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Scuba diving in a coral reef: the boy and his companion swim to the right under water (side view); the current carries
 * them by itself. Flappy style: every tap is one swim stroke up, the diver slowly sinks, the sink speed is capped (holding a
 * finger strokes again and again). After IDLE_HINT seconds without a tap an auto pilot strokes gently so the diver floats
 * around the middle of the reef. The sea surface bumps softly (1 coin), the sand is a soft rest. Fish schools part around the
 * boy, a friendly octopus squirts harmless ink (the screen gets dark for a second, 1 coin), jellyfish bounce him (1 coin,
 * a wobble), a big sea turtle gives a fast ride, a treasure chest on the sand opens with coins, clams hold pearls, starfish
 * and seahorses are coins too, air bubble rings give coins. Streams push forward, currents push up or down. A whale shark
 * passes slowly in the background. It gets harder: more jellyfish and currents.
 * After the reef comes the second half (see DiveCombat): a sunken ship with small hostile fish (a harpoon shot makes them
 * flip away), a chest, then a three phase shark boss and its treasure. The HARPOON button sits at the bottom right.
 * No game over: a child who does nothing is carried to the end (an autopilot dodges and shoots), losing all hearts only
 * restarts the current boss phase.
 */
final class DiveStage extends Stage {
    static final float LENGTH = 1500f, GOAL = DiveCombat.ARENA_X;
    static final float BASE = 25f, SWIM = 52f, RIDE_MUL = 2.1f, RIDE_TIME = 5f, STREAM_MUL = 1.7f, PUSH = 30f;
    static final float TOP = 30f, BOTTOM = 146f, HALF = 90f;
    static final float BLINK = 1.6f, INK_TIME = 1f, IDLE_HINT = 4f;
    static final float SINK = 55f, MAX_SINK = 28f, STROKE = 66f, HOLD_STROKE = 0.55f, AUTO_Y = 84f, AUTO_PACE = 0.9f;
    /** Thing kinds. */
    static final int FISH = 0, OCTOPUS = 1, JELLY = 2, TURTLE = 3, CHEST = 4, CLAM = 5, STARFISH = 6, SEAHORSE = 7, RING = 8,
            STREAM = 9, CURRENT = 10, SHIP = 11, KINDS = 12;
    /** Where the school fish swim around the school center. */
    static final float[] FX = {0, 11, -10, 20, -18, 7}, FY = {0, -8, 8, 3, -6, 11};

    static final class Thing {
        int kind;
        float x, y, y0, t, len, dir, seed;
        boolean flag, done;
        final float[] off = new float[FX.length];
    }

    static final class Pop {
        float x, y, t;
        String text;
        boolean sparkle;
    }

    final List<Thing> things = new ArrayList<>();
    final List<Pop> pops = new ArrayList<>();

    // the boy (x is the world position, y the depth on the screen)
    float x = 0, y = 80, vy;
    float wobble, blink, inkTime, rideTime, bounceVx;
    int hits, inks, rides;
    Thing riding;

    // the companions follow the boy
    final float[] compY = {80, 80};

    // input and flow
    boolean touching, auto;
    int strokes, bumps;
    float holdT, autoCool, bumpCool;
    float idle, wordTime, sharkT = -1, sharkAt;
    String wordEn = "", wordEs = "";
    final boolean[] saidKind = new boolean[KINDS];
    boolean saidShark, saidStart, saidRide;
    final DiveCombat combat;

    DiveStage(Game game, long seed) {
        super(game, seed);
        sharkAt = 0.36f + rnd.nextFloat() * 0.1f;
        build();
        combat = new DiveCombat(this);
    }

    @Override
    String title() {
        return "MERGULHO!";
    }

    @Override
    int music() {
        return 2;
    }

    @Override
    float progress() {
        return Math.max(0, Math.min(1, combat.progress()));
    }

    /** 0..1 along the reef: more jellyfish and more currents. */
    float difficulty() {
        return Math.max(0, Math.min(1, x / LENGTH));
    }

    /** Screen x of the boy. */
    float boyScreenX() {
        return viewW * 0.3f;
    }

    /** Height of the sand at a world x. */
    static float floorY(float wx) {
        return 156f + 4f * (float) Math.sin(wx * 0.03f) + 3f * (float) Math.sin(wx * 0.011f + 1f);
    }

    // the reef

    Thing add(int kind, float tx, float ty) {
        Thing t = new Thing();
        t.kind = kind;
        t.x = tx;
        t.y = ty;
        t.y0 = ty;
        t.seed = rnd.nextFloat() * 6.28f;
        t.len = kind == STREAM || kind == CURRENT ? 150f : 0;
        t.dir = rnd.nextBoolean() ? 1 : -1;
        things.add(t);
        return t;
    }

    private float freeY() {
        return 44 + rnd.nextInt(84);
    }

    private void build() {
        List<Integer> bag = new ArrayList<>();
        float p = 170;
        boolean first = true;
        while (p < LENGTH - 120) {
            if (bag.isEmpty()) {
                for (int k : new int[]{FISH, RING, JELLY, STARFISH, SEAHORSE, CLAM, OCTOPUS, TURTLE, CHEST, STREAM}) bag.add(k);
                Collections.shuffle(bag, rnd);
            }
            int kind = first ? FISH : bag.remove(0);
            first = false;
            float d = p / LENGTH;
            switch (kind) {
                case FISH:
                    add(FISH, p, freeY());
                    break;
                case RING:
                    float ry = 50 + rnd.nextInt(60);
                    for (int i = 0; i < 4; i++) add(RING, p + i * 26, ry + (float) Math.sin(i * 1.2f) * 18);
                    break;
                case JELLY:
                    for (int i = 0, n = 1 + (d > 0.4f ? 1 : 0); i < n; i++) add(JELLY, p + i * 46, freeY());
                    break;
                case STARFISH:
                    add(STARFISH, p, floorY(p) - 3);
                    if (rnd.nextBoolean()) add(STARFISH, p + 34, floorY(p + 34) - 3);
                    break;
                case SEAHORSE:
                    add(SEAHORSE, p, 60 + rnd.nextInt(60));
                    break;
                case CLAM:
                    add(CLAM, p, floorY(p) - 4);
                    break;
                case OCTOPUS:
                    add(OCTOPUS, p, 70 + rnd.nextInt(60));
                    break;
                case TURTLE:
                    add(TURTLE, p, 50 + rnd.nextInt(70));
                    break;
                case CHEST:
                    add(CHEST, p, floorY(p) - 6);
                    break;
                default:
                    add(STREAM, p, 50 + rnd.nextInt(70));
                    break;
            }
            // more jellyfish and currents as the reef goes on
            if (rnd.nextFloat() < 0.15f + 0.55f * d) add(JELLY, p + 70, freeY());
            if (d > 0.25f && rnd.nextFloat() < 0.15f + 0.45f * d) add(CURRENT, p + 20, 90);
            p += 135 + rnd.nextInt(40);
        }
        // the sunken ship section: a wreck at the start, a ring path, the chest, and the wreck behind the shark arena
        float sx = LENGTH + 150;
        add(SHIP, sx, floorY(sx));
        for (int i = 0; i < 5; i++) add(RING, sx + 80 + i * 28, 70 + (float) Math.sin(i * 0.9f) * 20);
        add(CHEST, DiveCombat.ARENA_X - 150, floorY(DiveCombat.ARENA_X - 150) - 6);
        add(SHIP, DiveCombat.ARENA_X + 95, floorY(DiveCombat.ARENA_X + 95));
    }

    // input

    /** One swim stroke up (a flap). */
    void stroke(float strength) {
        vy = -STROKE * strength;
        strokes++;
        sound(Game.S_WHOOSH);
    }

    @Override
    boolean fingerPerJob() {
        return combat.fighting();
    }

    @Override
    void onDown(float tx, float ty) {
        if (combat.fighting() && DiveCombat.inFire(tx, ty, viewW)) {
            idle = 0;
            auto = false;
            combat.fire();
            return;
        }
        touching = true;
        idle = 0;
        auto = false;
        holdT = 0;
        stroke(1f);
    }

    @Override
    void onMove(float tx, float ty) {
    }

    @Override
    void onUp(float tx, float ty) {
        if (combat.fighting() && DiveCombat.inFire(tx, ty, viewW)) return; // the firing thumb lifted: the swimming thumb stays down
        touching = false;
    }

    boolean showHint() {
        return (time < 6 || idle > IDLE_HINT);
    }

    // rules

    @Override
    void tick(float dt) {
        if (!touching) idle += dt;
        auto = idle > IDLE_HINT;
        autoCool = Math.max(0, autoCool - dt);
        bumpCool = Math.max(0, bumpCool - dt);
        if (!saidStart && time > 0.4f) {
            saidStart = true;
            talk(0, Lines.get("stage.dive.lets_dive"));
        }
        swim(dt);
        move(dt);
        for (int i = 0; i < things.size(); i++) {
            Thing t = things.get(i);
            if (t.done || Math.abs(t.x - x) > viewW * 1.2f + t.len) continue;
            t.t += dt;
            update(t, dt);
        }
        combat.update(dt);
        shark(dt);
        words(dt);
        followers(dt);
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.t += dt;
            p.y -= 14 * dt;
            if (p.t > 1.3f) pops.remove(i);
        }
        wobble = Math.max(0, wobble - dt);
        blink = Math.max(0, blink - dt);
        inkTime = Math.max(0, inkTime - dt);
        if (combat.readyToFinish()) finish();
    }

    private void swim(float dt) {
        if (touching) {
            holdT += dt;
            if (holdT >= HOLD_STROKE) {
                holdT = 0;
                stroke(0.85f);
            }
        } else if (auto) {
            float want = combat.autoTargetY(AUTO_Y);
            combat.autoFire(want);
            if (autoCool <= 0 && y > want + 6 && vy > -6) {
                autoCool = 0.4f;
                stroke(0.7f);
            }
        }
        float push = 0;
        for (Thing t : things) {
            if (t.kind == CURRENT && x >= t.x && x <= t.x + t.len) push = t.dir * PUSH * 0.7f;
        }
        if (push < 0 && y < TOP + 16) push = 0;
        if (push > 0 && y > BOTTOM - 12) push = 0;
        float drift = (float) Math.sin(time * 1.7f) * 4f;
        vy = Math.min(MAX_SINK, vy + SINK * dt);
        y += (vy + push + drift) * dt;
        if (y < TOP) {
            y = TOP;
            vy = Math.max(vy, 14);
            bump();
        }
        if (y > BOTTOM) {
            y = BOTTOM;
            vy = Math.min(vy, 0);
        }
    }

    /** The sea surface: a soft bump that costs 1 coin (never in the first seconds). */
    private void bump() {
        if (bumpCool > 0 || blink > 0 || time < 6 || combat.fighting()) return;
        bumpCool = 1.6f;
        blink = 1f;
        wobble = 0.7f;
        bumps++;
        addCoins(-1);
        sound(Game.S_BUMP);
        pop(x, y + 4, "-1", false);
    }

    /** Forward speed in pixels per second: the current, a stream, a turtle ride, a bounce back. */
    float speed() {
        float mul = 1;
        for (Thing t : things) {
            if (t.kind == STREAM && x >= t.x && x <= t.x + t.len && Math.abs(y - t.y) < 18) mul = Math.max(mul, STREAM_MUL);
        }
        if (rideTime > 0) mul = Math.max(mul, RIDE_MUL);
        return BASE * mul * (auto ? AUTO_PACE : 1f) + bounceVx;
    }

    private void move(float dt) {
        x = Math.max(0, Math.min(DiveCombat.ARENA_X, x + speed() * dt));
        bounceVx = Math.min(0, bounceVx + 110 * dt);
        if (rideTime > 0) {
            rideTime -= dt;
            if (rideTime <= 0 && riding != null) {
                riding.flag = true;
                riding = null;
            }
        }
    }

    private void update(Thing t, float dt) {
        float dx = t.x - x, dy = t.y - y;
        switch (t.kind) {
            case FISH:
                t.x += 8 * dt;
                school(t, dt);
                break;
            case OCTOPUS:
                if (!t.flag) {
                    if (dx < 52 && dx > -10 && Math.abs(dy) < 50) {
                        t.flag = true;
                        t.t = 0;
                        inkTime = INK_TIME;
                        inks++;
                        addCoins(-1);
                        sound(Game.S_WHOOSH);
                        pop(x, y - 6, "-1", false);
                    }
                } else {
                    t.y -= 22 * dt;
                    t.x += 10 * dt;
                    if (t.y < -20) t.done = true;
                }
                break;
            case JELLY:
                t.y = t.y0 + (float) Math.sin(time * 1.3f + t.seed) * 14;
                if (blink <= 0 && Math.abs(dx) < 11 && Math.abs(dy) < 11) {
                    hits++;
                    addCoins(-1);
                    wobble = 0.9f;
                    blink = BLINK;
                    bounceVx = -55;
                    vy = (y >= t.y ? 1 : -1) * 75;
                    sound(Game.S_BOING);
                    pop(x, y - 8, "-1", false);
                }
                break;
            case TURTLE:
                if (t.flag) {
                    t.x += 26 * dt;
                    t.y -= 12 * dt;
                    if (t.y < -20) t.done = true;
                } else if (riding == t) {
                    t.x = x;
                    t.y += (y + 6 - t.y) * Math.min(1, 8 * dt);
                } else {
                    t.x += 10 * dt;
                    if (rideTime <= 0 && Math.abs(dx) < 15 && Math.abs(dy) < 11) {
                        riding = t;
                        rideTime = RIDE_TIME;
                        rides++;
                        sound(Game.S_WHOOSH);
                        if (!saidRide) {
                            saidRide = true;
                            talk(1, Lines.get("stage.dive.wow_a_turtle"));
                        }
                    }
                }
                break;
            case CHEST:
                if (!t.flag && Math.abs(dx) < 15 && Math.abs(dy) < 18) {
                    t.flag = true;
                    t.t = 0;
                    addCoins(5);
                    sound(Game.S_UNLOCK);
                    pop(t.x, t.y - 10, "+5", true);
                }
                break;
            case CLAM:
                if (!t.flag && Math.abs(dx) < 10 && Math.abs(dy) < 14 && Math.abs(t.x - x) < 55) {
                    t.flag = true;
                    addCoins(2);
                    pop(t.x, t.y - 8, "+2", true);
                }
                break;
            case STARFISH:
                if (!t.flag && Math.abs(dx) < 11 && Math.abs(dy) < 14) {
                    t.flag = true;
                    addCoins(1);
                    pop(t.x, t.y - 8, "+1", true);
                }
                break;
            case SEAHORSE:
                t.y = t.y0 + (float) Math.sin(time * 2 + t.seed) * 5;
                if (!t.flag && Math.abs(dx) < 10 && Math.abs(dy) < 12) {
                    t.flag = true;
                    addCoins(1);
                    pop(t.x, t.y - 8, "+1", true);
                }
                break;
            case RING:
                if (!t.flag && Math.abs(dx) < 11 && Math.abs(dy) < 13) {
                    t.flag = true;
                    addCoins(1);
                    pop(t.x, t.y - 8, "+1", true);
                }
                break;
            default:
                break;
        }
    }

    /** True when a clam is open: the boy is close. */
    static boolean clamOpen(Thing t, float boyX) {
        return !t.flag && Math.abs(t.x - boyX) < 55;
    }

    /** The school parts around the boy: each fish that comes too close swims over or under him. */
    private void school(Thing t, float dt) {
        for (int i = 0; i < FX.length; i++) {
            float dx = t.x + FX[i] - x;
            float dy = t.y + FY[i] + t.off[i] - y;
            float want = 0;
            if (Math.abs(dx) < 24) {
                float dir = dy > 0 ? 1 : dy < 0 ? -1 : (i % 2 == 0 ? 1 : -1);
                want = Math.abs(dy) < 17 ? t.off[i] + dir * (20 - Math.abs(dy)) : t.off[i];
            }
            float step = 70 * dt;
            t.off[i] += Math.max(-step, Math.min(step, want - t.off[i]));
        }
    }

    float fishX(Thing t, int i) {
        return t.x + FX[i];
    }

    float fishY(Thing t, int i) {
        return t.y + FY[i] + t.off[i];
    }

    private void shark(float dt) {
        if (sharkT < 0) {
            if (progress() >= sharkAt && !combat.fighting()) sharkT = 0;
            return;
        }
        sharkT += dt;
        if (!saidShark && wordTime <= 0) {
            saidShark = true;
            showWord("SHARK", "TIBURÓN");
        }
    }

    /** Screen x of the middle of the whale shark. */
    float sharkX() {
        return viewW + 80 - sharkT * 18;
    }

    private void followers(float dt) {
        compY[0] += (y - compY[0]) * Math.min(1, 2.2f * dt);
        compY[1] += (compY[0] - compY[1]) * Math.min(1, 2.2f * dt);
    }

    // words to learn

    private void words(float dt) {
        wordTime = Math.max(0, wordTime - dt);
        if (wordTime > 0) return;
        for (Thing t : things) {
            if (t.done || t.kind >= KINDS || saidKind[t.kind]) continue;
            String[] w = wordOf(t.kind);
            if (w == null) continue;
            float ahead = t.x - x;
            if (ahead > -10 && ahead < viewW * 0.55f) {
                saidKind[t.kind] = true;
                showWord(w[0], w[1]);
                return;
            }
        }
    }

    static String[] wordOf(int kind) {
        switch (kind) {
            case FISH:
                return new String[]{"FISH", "PEZ"};
            case OCTOPUS:
                return new String[]{"OCTOPUS", "PULPO"};
            case TURTLE:
                return new String[]{"TURTLE", "TORTUGA"};
            case STARFISH:
                return new String[]{"STARFISH", "ESTRELLA DE MAR"};
            case JELLY:
                return new String[]{"JELLYFISH", "MEDUSA"};
            case SEAHORSE:
                return new String[]{"SEAHORSE", "CABALLITO DE MAR"};
            case CHEST:
                return new String[]{"TREASURE", "TESORO"};
            default:
                return null;
        }
    }

    void showWord(String en, String es) {
        wordEn = en;
        wordEs = es;
        wordTime = 2.8f;
        say("en", en);
        say("es", es);
    }

    void pop(float px, float py, String text, boolean sparkle) {
        Pop p = new Pop();
        p.x = px;
        p.y = py;
        p.text = text;
        p.sparkle = sparkle;
        pops.add(p);
    }
}
