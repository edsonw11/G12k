package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The city ride stage: a side scrolling ride through the city on a bicycle, a tricycle, a scooter style motorbike or a
 * monster truck. Hold the right half to go faster, tap the left half to jump. Ramps give big jumps with a spin.
 * Obstacles cost 1 to 3 coins and a wobble, never the stage. The monster truck crushes boxes and junk for coins.
 * A child who does nothing still arrives: the ride keeps rolling at half speed and after some seconds it jumps by itself.
 */
final class CityRideStage extends Stage {
    static final int BIKE = 0, TRICYCLE = 1, MOTORBIKE = 2, MONSTER_TRUCK = 3, SUPER_PICKUP = 4, VEHICLES = 5;
    static final float[] VMAX = {40f, 34f, 52f, 38f, 46f};
    static final float[] JUMP_VY = {110f, 105f, 115f, 125f, 125f};
    static final float[] RAMP_VY = {160f, 150f, 170f, 185f, 200f};
    static final float GRAVITY = 260f, ACCEL = 30f, BASE_FACTOR = 0.5f, SECONDS = 66f, AUTO_AFTER = 5f;
    static final String[] TITLE = {"BICICLETA!", "TRICICLO!", "MOTO!", "MONSTRÃO!", "SUPER PICAPE!"};

    // obstacle kinds
    static final int CONE = 0, POTHOLE = 1, SKATER = 2, PUDDLE = 3, BOX = 4, JUNK = 5;
    // landmark words
    static final int L_BICYCLE = 0, L_MOTORCYCLE = 1, L_TRUCK = 2, L_BUS = 3, L_PARK = 4, L_LIGHT = 5, L_PICKUP = 6, LANDMARKS = 7;
    static final String[] EN = {"BICYCLE", "MOTORCYCLE", "TRUCK", "BUS", "PARK", "TRAFFIC LIGHT", "PICKUP TRUCK"};
    static final String[] ES = {"BICICLETA", "MOTO", "CAMIÓN", "AUTOBÚS", "PARQUE", "SEMÁFORO", "CAMIONETA"};
    // pickup kinds
    static final int COIN = 0, FRUIT = 1, STAR = 2;

    static final class Obstacle {
        float x;
        final int kind;
        final float hw, h;
        boolean done;
        float doneT;

        Obstacle(float x, int kind) {
            this.x = x;
            this.kind = kind;
            switch (kind) {
                case CONE:
                    hw = 3;
                    h = 9;
                    break;
                case POTHOLE:
                    hw = 7;
                    h = 3;
                    break;
                case SKATER:
                    hw = 5;
                    h = 10;
                    break;
                case PUDDLE:
                    hw = 9;
                    h = 3;
                    break;
                case BOX:
                    hw = 6;
                    h = 12;
                    break;
                default:
                    hw = 12;
                    h = 14;
                    break;
            }
        }
    }

    static final class Ramp {
        final float x;
        boolean used;

        Ramp(float x) {
            this.x = x;
        }
    }

    static final class Pickup {
        final float x, y;
        final int kind, fruit;
        boolean taken;

        Pickup(float x, float y, int kind, int fruit) {
            this.x = x;
            this.y = y;
            this.kind = kind;
            this.fruit = fruit;
        }
    }

    static final class Pigeon {
        final float x;
        float fly = -1;

        Pigeon(float x) {
            this.x = x;
        }
    }

    static final class Landmark {
        final float x;
        final int id;
        boolean shown;

        Landmark(float x, int id) {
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

    final int vehicle;
    /** Super pickup paint: 0 shiny red, 1 metallic blue grey. */
    final int paint;
    final float len;
    final List<Obstacle> obstacles = new ArrayList<>();
    final List<Ramp> ramps = new ArrayList<>();
    final List<Pickup> pickups = new ArrayList<>();
    final List<Pigeon> pigeons = new ArrayList<>();
    final List<Landmark> landmarks = new ArrayList<>();
    final List<Pop> pops = new ArrayList<>();

    float x, speed, h, vy, airT, airTotal, spinAngle;
    boolean hold, rampJump, auto;
    float idle, jumpBuf, wobbleT, invuln, splashT, crashT, burstT, wordT, pedal;
    int hits, lost, crushed, rampJumps, stars, pigeonsFlown, jumps, coinsGot, lostLast;
    int wordId = -1;
    private boolean started, talkedHit, talkedRamp, talkedCrush;
    private float prevX;

    CityRideStage(Game game, long seed) {
        this(game, seed, -1);
    }

    CityRideStage(Game game, long seed, int vehicle) {
        super(game, seed);
        this.vehicle = vehicle >= 0 && vehicle < VEHICLES ? vehicle : rnd.nextInt(VEHICLES);
        this.len = VMAX[this.vehicle] * SECONDS;
        this.paint = (int) ((rnd.nextLong() >>> 24) & 1L);
        build();
    }

    private void build() {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < LANDMARKS; i++) ids.add(i);
        Collections.shuffle(ids, rnd);
        if (vehicle == SUPER_PICKUP) Collections.swap(ids, 0, ids.indexOf(L_PICKUP));
        for (int i = 0; i < LANDMARKS; i++) landmarks.add(new Landmark(len * (i + 0.7f) / (LANDMARKS + 0.4f), ids.get(i)));
        float px = 170f;
        float end = len - 140f;
        int sinceRamp = 0;
        while (px < end) {
            float p = px / len;
            float gap = 135f - 70f * p + rnd.nextFloat() * 45f;
            boolean ramp = sinceRamp >= 2 && rnd.nextInt(4) == 0 && px < end - 150f;
            if (ramp) {
                ramps.add(new Ramp(px));
                float peak = px + VMAX[vehicle] * 0.4f;
                pickups.add(new Pickup(peak, 38f + rnd.nextInt(8), STAR, 0));
                for (int i = -1; i <= 1; i += 2) pickups.add(new Pickup(peak + i * 14f, 28f, COIN, 0));
                px += 130f + rnd.nextFloat() * 30f;
                sinceRamp = 0;
                continue;
            }
            sinceRamp++;
            Obstacle o = new Obstacle(px, pickKind(p));
            obstacles.add(o);
            // a coin arc over the obstacle, a few coins or a fruit before it on the ground
            for (int i = -1; i <= 1; i++) pickups.add(new Pickup(px + i * 11f, 8f + (i == 0 ? 14f : 6f), COIN, 0));
            if (rnd.nextInt(5) == 0) pickups.add(new Pickup(px - 36f, 8f, FRUIT, rnd.nextInt(4)));
            else if (rnd.nextBoolean()) pickups.add(new Pickup(px - 36f, 7f, COIN, 0));
            px += gap;
        }
        for (int n = 0; n < 8; n++) pigeons.add(new Pigeon(130f + rnd.nextFloat() * (len - 260f)));
    }

    private int pickKind(float p) {
        if (isBig()) {
            int r = rnd.nextInt(10);
            if (r < 3) return BOX;
            if (r < 5) return JUNK;
            if (r < 6) return CONE;
            if (r < 7) return POTHOLE;
            if (r < 8) return PUDDLE;
            return p > 0.25f ? SKATER : BOX;
        }
        int r = rnd.nextInt(p > 0.25f ? 10 : 7);
        if (r < 3) return CONE;
        if (r < 5) return PUDDLE;
        if (r < 7) return POTHOLE;
        return SKATER;
    }

    @Override
    String title() {
        return TITLE[vehicle];
    }

    @Override
    float progress() {
        if (finished()) return 1f;
        return Math.max(0f, Math.min(0.99f, x / len));
    }

    @Override
    boolean engine() {
        return (vehicle == MOTORBIKE || isBig()) && speed > 0.5f;
    }

    @Override
    float engineRate() {
        float r = Math.min(1f, speed / VMAX[vehicle]);
        if (vehicle == MOTORBIKE) return 1.0f + r * 0.7f;
        return vehicle == SUPER_PICKUP ? 0.8f + r * 0.5f : 0.7f + r * 0.5f;
    }

    @Override
    int music() {
        return 1;
    }

    /** The monster truck and the super pickup crush boxes and junk. */
    boolean isBig() {
        return vehicle == MONSTER_TRUCK || vehicle == SUPER_PICKUP;
    }

    float riderScreenX() {
        return Math.max(60f, viewW * 0.28f);
    }

    boolean airborne() {
        return h > 0.01f || vy > 0f;
    }

    /** True for the things the monster truck rolls over for coins. */
    boolean crushable(Obstacle o) {
        return isBig() && (o.kind == CONE || o.kind == BOX || o.kind == JUNK);
    }

    /** True for an obstacle that would hurt right now if it were reached on the ground. */
    boolean hazard(Obstacle o) {
        return !o.done && !crushable(o) && o.kind != PUDDLE;
    }

    // ---------------------------------------------------------------- input

    @Override
    void onDown(float tx, float ty) {
        idle = 0;
        if (tx >= viewW / 2f) hold = true;
        else jump();
    }

    @Override
    void onMove(float tx, float ty) {
        idle = 0;
        hold = tx >= viewW / 2f;
    }

    @Override
    void onUp(float tx, float ty) {
        hold = false;
        idle = 0;
    }

    /** A small jump now, or remembered for a moment if the vehicle is still in the air. */
    void jump() {
        if (airborne()) {
            jumpBuf = 0.18f;
            return;
        }
        vy = JUMP_VY[vehicle];
        h = 0.02f;
        airT = 0;
        airTotal = 2f * vy / GRAVITY;
        rampJump = false;
        jumps++;
        jumpBuf = 0;
        sound(Game.S_JUMP);
    }

    private void launch() {
        vy = RAMP_VY[vehicle];
        h = 0.02f;
        airT = 0;
        airTotal = 2f * vy / GRAVITY;
        rampJump = true;
        rampJumps++;
        sound(Game.S_WHOOSH);
        sound(Game.S_JUMP);
        pop(Lines.get("stage.city.wow"), x + 10, 70, 0xFFFFE27A);
        if (!talkedRamp) {
            talkedRamp = true;
            talk(1, Lines.get("stage.city.i_flew"));
        }
    }

    // ---------------------------------------------------------------- rules

    @Override
    void tick(float dt) {
        if (!started) {
            started = true;
            talk(0, Lines.get("stage.city.lets_go_for_a_ride", "call", game.who().call));
            sound(vehicle == BIKE || vehicle == TRICYCLE ? Game.S_BEEP : Game.S_HONK);
        }
        if (!hold) idle += dt;
        auto = idle >= AUTO_AFTER;
        wobbleT = Math.max(0, wobbleT - dt);
        invuln = Math.max(0, invuln - dt);
        splashT = Math.max(0, splashT - dt);
        crashT = Math.max(0, crashT - dt);
        burstT = Math.max(0, burstT - dt);
        wordT = Math.max(0, wordT - dt);
        jumpBuf = Math.max(0, jumpBuf - dt);
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.t += dt;
            if (p.t > 1.3f) pops.remove(i);
        }
        for (Pigeon g : pigeons) if (g.fly >= 0) g.fly += dt;

        if (auto && !airborne()) assistJump();
        move(dt);
        physics(dt);
        if (jumpBuf > 0 && !airborne()) jump();
        ramps();
        collisions(dt);
        pickups();
        scenery();
        if (x >= len) {
            talk(0, Lines.get("stage.city.we_arrived_what_a_ride"));
            finish();
        }
    }

    /** Idle help: after a few seconds without touch the vehicle hops over what is ahead. */
    private void assistJump() {
        for (Obstacle o : obstacles) {
            if (!hazard(o)) continue;
            float d = o.x - x;
            if (d > 3f && d < 14f + speed * 0.12f) {
                jump();
                return;
            }
        }
    }

    private void move(float dt) {
        float vmax = VMAX[vehicle];
        float target = hold ? vmax : vmax * BASE_FACTOR;
        if (wobbleT > 0) target *= 0.55f;
        if (splashT > 0) target *= 0.75f;
        float d = target - speed;
        float step = ACCEL * dt;
        speed += Math.max(-step * 2f, Math.min(step, d));
        prevX = x;
        x += speed * dt;
        pedal += speed * dt * 0.35f;
        for (Obstacle o : obstacles) {
            if (o.kind == SKATER && !o.done && o.x - x < 220f && o.x - x > -20f) o.x -= 14f * dt;
            if (o.done) o.doneT += dt;
        }
    }

    private void physics(float dt) {
        if (!airborne()) return;
        airT += dt;
        vy -= GRAVITY * dt;
        h += vy * dt;
        if (h <= 0f) {
            h = 0f;
            vy = 0f;
            land();
        }
    }

    private void land() {
        if (rampJump) {
            rampJump = false;
            addCoins(2);
            coinsGot += 2;
            stars++;
            burstT = 0.8f;
            pop("GIRO! +2", x + 6, 76, 0xFFFFE27A);
        }
        spinAngle = 0;
    }

    /** 0..2 pi spin during a ramp jump, 0 otherwise. */
    float spin() {
        if (!rampJump || airTotal <= 0) return 0f;
        return (float) (2 * Math.PI * Math.min(1f, airT / airTotal));
    }

    private void ramps() {
        for (Ramp r : ramps) {
            if (r.used) continue;
            if (x >= r.x && prevX <= r.x + 0.01f || x > r.x) {
                r.used = true;
                if (!airborne()) launch();
            }
        }
    }

    private void collisions(float dt) {
        for (Obstacle o : obstacles) {
            if (o.done) continue;
            if (Math.abs(o.x - x) >= o.hw + 4f || h >= o.h) continue;
            if (crushable(o)) {
                o.done = true;
                crushed++;
                int gain = o.kind == JUNK ? 3 : o.kind == BOX ? 2 : 1;
                addCoins(gain);
                coinsGot += gain;
                crashT = 0.6f;
                sound(Game.S_CRASH);
                pop("CRASH! +" + gain, o.x, 86, 0xFFFF9A4A);
                if (!talkedCrush) {
                    talkedCrush = true;
                    talk(1, Lines.get("stage.city.smash_everything"));
                }
            } else if (o.kind == PUDDLE) {
                if (airborne()) continue;
                o.done = true;
                splashT = 0.7f;
                sound(Game.S_WHOOSH);
                pop("SPLASH!", o.x, 92, 0xFF9AD8F6);
            } else if (invuln <= 0f) {
                o.done = true;
                hit(o);
            }
        }
    }

    private void hit(Obstacle o) {
        int base = o.kind == POTHOLE ? (isBig() ? 1 : 2) : o.kind == SKATER ? 2 : 1;
        int cost = Math.min(3, base + (x / len > 0.6f ? 1 : 0));
        int before = game.coins;
        addCoins(-cost);
        lostLast = before - game.coins;
        lost += lostLast;
        hits++;
        wobbleT = 0.7f;
        invuln = 1.4f;
        speed *= 0.5f;
        sound(Game.S_BUMP);
        pop("-" + cost, o.x, 90, 0xFFFF6A5A);
        if (!talkedHit) {
            talkedHit = true;
            talk(0, Lines.get("stage.city.whoa_jump_with_the_left"));
        }
    }

    private void pickups() {
        float cy = h + 8f;
        for (Pickup p : pickups) {
            if (p.taken || Math.abs(p.x - x) > 8f || Math.abs(p.y - cy) > 13f) continue;
            p.taken = true;
            if (p.kind == FRUIT) {
                addFruit();
                addCoins(1);
                coinsGot++;
                sound(Game.S_FRUIT);
            } else if (p.kind == STAR) {
                stars++;
                addCoins(2);
                coinsGot += 2;
                burstT = 0.6f;
                pop(Lines.get("stage.city.star"), p.x, 78, 0xFFFFE27A);
            } else {
                addCoins(1);
                coinsGot++;
            }
        }
    }

    private void scenery() {
        for (Pigeon g : pigeons) {
            if (g.fly < 0 && Math.abs(g.x - x) < 45f) {
                g.fly = 0;
                pigeonsFlown++;
                sound(Game.S_WHOOSH);
            }
        }
        for (Landmark l : landmarks) {
            if (!l.shown && x >= l.x - 60f) {
                l.shown = true;
                wordId = l.id;
                wordT = 3.2f;
                say("en", EN[l.id]);
                say("es", ES[l.id]);
                if (l.id == L_BUS) sound(Game.S_HONK);
                if (l.id == L_LIGHT) sound(Game.S_BEEP);
            }
        }
    }

    void pop(String text, float wx, float y, int color) {
        pops.add(new Pop(text, wx, y, color));
    }
}
