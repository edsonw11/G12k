package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The farm ride stage: a side scrolling ride on a dirt road through a farm. A horse or two oxen pull a wooden cart, or a
 * green tractor pulls the family. Hold the right half to go faster, tap the left half to hop over mud, rocks and logs, tap
 * the bell button to ask the farmer to open the gate. Pick up coins, apples, carrots and eggs. Chickens flap away, nobody
 * is ever hurt. No game over: a hit costs 1 to 3 coins, and a child who does nothing still arrives (the cart rolls slowly,
 * hops by itself after a few idle seconds and the farmer opens the gate alone).
 */
final class FarmRideStage extends Stage {
    static final int HORSE_CART = 0, OX_CART = 1, TRACTOR = 2;
    static final int OB_MUD = 0, OB_ROCK = 1, OB_LOG = 2, OB_BIGROCK = 3;
    static final int IT_COIN = 0, IT_APPLE = 1, IT_CARROT = 2, IT_EGG = 3;
    // learning kinds
    static final int K_HORSE = 0, K_COW = 1, K_CHICKEN = 2, K_PIG = 3, K_SHEEP = 4, K_TRACTOR = 5, K_OX = 6;
    static final String[] EN = {"HORSE", "COW", "CHICKEN", "PIG", "SHEEP", "TRACTOR", "OX"};
    static final String[] ES = {"CABALLO", "VACA", "GALLINA", "CERDO", "OVEJA", "TRACTOR", "BUEY"};

    static final float[] VMAX = {50f, 38f, 58f};
    static final float IDLE_FACTOR = 0.4f, LENGTH_SECONDS = 70f, ACCEL = 45f, BRAKE = 70f;
    static final float[] JUMP_TS = {0.8f, 0.95f, 0.75f};
    static final float JUMP_H = 24f, FRONT = 50f, GATE_WAIT = 3.5f, AUTO_AFTER = 5f;

    static final class Obs {
        final float x, w, h;
        final int type, cost;
        boolean used, cleared;

        Obs(float x, int type) {
            this.x = x;
            this.type = type;
            this.w = type == OB_MUD ? 26 : type == OB_ROCK ? 12 : type == OB_LOG ? 18 : 16;
            this.h = type == OB_MUD ? 0 : type == OB_ROCK ? 8 : type == OB_LOG ? 7 : 10;
            this.cost = type == OB_MUD ? 1 : type == OB_BIGROCK ? 3 : 2;
        }
    }

    static final class Item {
        final float x, h;
        final int type;
        boolean taken;

        Item(float x, float h, int type) {
            this.x = x;
            this.h = h;
            this.type = type;
        }
    }

    static final class Chicken {
        float x;
        final float dir;
        float fly = -1;

        Chicken(float x, float dir) {
            this.x = x;
            this.dir = dir;
        }
    }

    static final class Animal {
        final float x;
        final int kind;

        Animal(float x, int kind) {
            this.x = x;
            this.kind = kind;
        }
    }

    static final class Gate {
        final float x;
        boolean open, passed, byHonk;
        float wait, openT;

        Gate(float x) {
            this.x = x;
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
    final List<Obs> obstacles = new ArrayList<>();
    final List<Item> items = new ArrayList<>();
    final List<Chicken> chickens = new ArrayList<>();
    final List<Animal> animals = new ArrayList<>();
    final List<Gate> gates = new ArrayList<>();
    final List<Pop> pops = new ArrayList<>();
    final List<Integer> queue = new ArrayList<>();
    final boolean[] said = new boolean[EN.length];
    float endX;

    float carX, speed;
    boolean hold, auto;
    float idle;
    float jumpT = -1;
    float wobbleT, honkT, honkCool, mudT, chickT, labelT, stepT, birdT = 5f;
    int labelKind;
    int hits, hops, coinsTaken, fruits, eggs, honks, gatesOpened, chickensFlown, mudPushed, lost;
    private boolean started, nearMissTold, hitTold;

    FarmRideStage(Game game, long seed) {
        this(game, seed, -1);
    }

    FarmRideStage(Game game, long seed, int vehicle) {
        super(game, seed);
        this.vehicle = vehicle >= 0 ? vehicle % 3 : rnd.nextInt(3);
        build();
    }

    // ---------------------------------------------------------------- world

    /** Gap between two things on the road: it shrinks as the ride goes on. pos is 0..1. */
    static float gapAt(float pos) {
        return 150f - 70f * Math.max(0f, Math.min(1f, pos));
    }

    private void build() {
        endX = VMAX[vehicle] * LENGTH_SECONDS;
        gates.add(new Gate(endX * 0.36f + (rnd.nextFloat() - 0.5f) * 80f));
        gates.add(new Gate(endX * 0.72f + (rnd.nextFloat() - 0.5f) * 80f));
        float x = 170f;
        while (x < endX - 180f) {
            boolean moved = false;
            for (Gate g : gates) {
                if (x > g.x - 110f && x < g.x + 70f) {
                    x = g.x + 70f;
                    moved = true;
                }
            }
            if (moved) continue;
            float pos = x / endX;
            float r = rnd.nextFloat();
            if (x < 330f) {
                coinLine(x);
            } else if (r < 0.50f) {
                obstacle(x, pos);
            } else if (r < 0.62f) {
                chickenGroup(x);
            } else if (r < 0.77f) {
                coinLine(x);
            } else if (r < 0.87f) {
                items.add(new Item(x, 20f, IT_APPLE));
                items.add(new Item(x + 14f, 20f, IT_APPLE));
            } else if (r < 0.94f) {
                for (int i = 0; i < 3; i++) items.add(new Item(x + i * 12f, 0f, IT_CARROT));
            } else {
                items.add(new Item(x, 0f, IT_EGG));
                items.add(new Item(x + 14f, 0f, IT_EGG));
            }
            x += gapAt(pos) + rnd.nextFloat() * 30f;
        }
        List<Integer> kinds = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            kinds.add(K_COW);
            kinds.add(K_PIG);
            kinds.add(K_SHEEP);
        }
        Collections.shuffle(kinds, rnd);
        float span = (endX - 560f) / kinds.size();
        for (int i = 0; i < kinds.size(); i++) animals.add(new Animal(300f + i * span + rnd.nextFloat() * span * 0.5f, kinds.get(i)));
    }

    private void coinLine(float x) {
        for (int i = 0; i < 4; i++) items.add(new Item(x + i * 14f, 0f, IT_COIN));
    }

    private void obstacle(float x, float pos) {
        float r = rnd.nextFloat();
        int type = r < 0.4f ? OB_MUD : r < 0.7f ? OB_ROCK : OB_LOG;
        if (pos > 0.6f && type == OB_ROCK && rnd.nextBoolean()) type = OB_BIGROCK;
        obstacles.add(new Obs(x, type));
        if (rnd.nextFloat() < 0.6f) {
            float[] arc = {0f, 14f, 22f, 14f, 0f};
            for (int i = 0; i < arc.length; i++) items.add(new Item(x - 24f + i * 12f, arc[i], IT_COIN));
        }
    }

    private void chickenGroup(float x) {
        int n = 2 + rnd.nextInt(2);
        for (int i = 0; i < n; i++) chickens.add(new Chicken(x + i * 16f, rnd.nextBoolean() ? 1f : -1f));
    }

    // ---------------------------------------------------------------- status for the game and the view

    @Override
    String title() {
        return vehicle == TRACTOR ? "TRATOR!" : "CARROÇA!";
    }

    @Override
    float progress() {
        if (finished()) return 1f;
        return Math.max(0f, Math.min(0.99f, carX / endX));
    }

    @Override
    boolean engine() {
        return vehicle == TRACTOR && speed > 0.5f;
    }

    @Override
    float engineRate() {
        return 0.75f + Math.min(1f, speed / VMAX[TRACTOR]) * 0.8f;
    }

    @Override
    int music() {
        return 1;
    }

    float screenX() {
        return Math.max(78f, viewW * 0.3f);
    }

    /** The point of the vehicle that meets things on the road. */
    float refX() {
        return carX + 12f;
    }

    /** How long a hop lasts: the slow oxen hop for longer. */
    float jumpTime() {
        return JUMP_TS[vehicle];
    }

    float jumpH() {
        if (jumpT < 0) return 0f;
        float u = jumpT / jumpTime();
        return 4f * JUMP_H * u * (1f - u);
    }

    boolean airborne() {
        return jumpT >= 0;
    }

    /** The kind of animal shown in the label for the vehicle. */
    int vehicleKind() {
        return vehicle == HORSE_CART ? K_HORSE : vehicle == OX_CART ? K_OX : K_TRACTOR;
    }

    boolean inBell(float x, float y) {
        return x >= viewW - 46f && x <= viewW - 4f && y >= 32f && y <= 70f;
    }

    boolean waitingAtGate() {
        for (Gate g : gates) if (!g.open && carX >= g.x - FRONT - 8f && carX <= g.x) return true;
        return false;
    }

    /** The closed gate ahead, within the distance, or null. */
    Gate gateAhead(float dist) {
        for (Gate g : gates) if (!g.open && g.x - carX > -10f && g.x - carX < dist) return g;
        return null;
    }

    // ---------------------------------------------------------------- input

    @Override
    void onDown(float x, float y) {
        idle = 0;
        if (inBell(x, y)) {
            honk();
        } else if (x >= viewW / 2f) {
            hold = true;
        } else {
            jump();
        }
    }

    @Override
    void onMove(float x, float y) {
        idle = 0;
        if (inBell(x, y)) return;
        hold = x >= viewW / 2f;
    }

    @Override
    void onUp(float x, float y) {
        hold = false;
        idle = 0;
    }

    void jump() {
        if (jumpT >= 0 || finished()) return;
        jumpT = 0;
        hops++;
        sound(Game.S_JUMP);
    }

    void honk() {
        if (honkCool > 0) return;
        honkCool = 0.5f;
        honkT = 0.6f;
        honks++;
        sound(vehicle == TRACTOR ? Game.S_HONK : Game.S_BEEP);
        Gate g = gateAhead(170f);
        if (g != null) openGate(g, true);
        for (Chicken c : chickens) {
            if (c.fly < 0 && Math.abs(c.x - refX()) < 110f) scare(c, false);
        }
    }

    private void openGate(Gate g, boolean byHonk) {
        g.open = true;
        g.byHonk = byHonk;
        gatesOpened++;
        sound(Game.S_DOORBELL);
        if (byHonk) {
            addCoins(2);
            pops.add(new Pop("+2", g.x - 30f, 96f, 0xFFFFE04A));
            talk(0, Lines.get("stage.farm.the_farmer_opened_up"));
        } else {
            talk(0, Lines.get("stage.farm.the_farmer_saw_us"));
        }
    }

    private void scare(Chicken c, boolean slow) {
        c.fly = 0;
        chickensFlown++;
        sound(Game.S_TWEET);
        pops.add(new Pop("CÓ CÓ CÓ!", c.x, 112f, 0xFFFFFFFF));
        if (slow) chickT = 0.5f;
        queueKind(K_CHICKEN);
    }

    private void queueKind(int kind) {
        if (said[kind] || queue.contains(kind)) return;
        queue.add(kind);
    }

    // ---------------------------------------------------------------- rules

    @Override
    void tick(float dt) {
        if (!started) {
            started = true;
            talk(0, Lines.get("stage.farm.lets_ride_around_the_farm"));
        }
        if (time > 1.2f && !said[vehicleKind()]) queueKind(vehicleKind());
        if (time > 4.5f && time - dt <= 4.5f) talk(1, Lines.get("stage.farm.whooo_how_cool"));
        if (!hold) idle += dt;
        auto = idle >= AUTO_AFTER;
        wobbleT = Math.max(0, wobbleT - dt);
        honkT = Math.max(0, honkT - dt);
        honkCool = Math.max(0, honkCool - dt);
        mudT = Math.max(0, mudT - dt);
        chickT = Math.max(0, chickT - dt);
        if (labelT > 0) labelT = Math.max(0, labelT - dt);
        if (labelT <= 0 && !queue.isEmpty()) {
            labelKind = queue.remove(0);
            labelT = 2.6f;
            said[labelKind] = true;
            say("en", EN[labelKind]);
            say("es", ES[labelKind]);
        }
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.t += dt;
            if (p.t > 1.2f) pops.remove(i);
        }
        birdT -= dt;
        if (birdT <= 0) {
            birdT = 6f + rnd.nextFloat() * 6f;
            sound(Game.S_TWEET);
        }
        if (jumpT >= 0) {
            jumpT += dt;
            if (jumpT >= jumpTime()) jumpT = -1;
        }
        if (auto) autoHop();
        drive(dt);
        steps(dt);
        obstaclesAndItems();
        chickensAndAnimals(dt);
        if (carX >= endX) {
            carX = endX;
            talk(0, Lines.get("stage.farm.we_arrived_at_the_farm"));
            finish();
        }
    }

    private void drive(float dt) {
        float vmax = VMAX[vehicle];
        float target = hold ? vmax : vmax * IDLE_FACTOR;
        if (mudT > 0) target *= vehicle == OX_CART ? 0.85f : 0.45f;
        if (chickT > 0) target *= 0.6f;
        if (wobbleT > 0) target *= 0.7f;
        speed = speed < target ? Math.min(target, speed + ACCEL * dt) : Math.max(target, speed - BRAKE * dt);
        float next = carX + speed * dt;
        for (Gate g : gates) {
            float stopAt = g.x - FRONT - 6f;
            if (!g.open && carX <= stopAt + 0.5f && next >= stopAt) {
                next = stopAt;
                speed = 0;
                g.wait += dt;
                if (g.wait >= GATE_WAIT) openGate(g, false);
            }
            if (g.open) g.openT = Math.min(1f, g.openT + dt * 2f);
            if (!g.passed && carX > g.x + 10f) g.passed = true;
        }
        carX = next;
    }

    /** Help for a child who does not touch the screen: the cart hops by itself over what is just ahead. */
    private void autoHop() {
        if (jumpT >= 0) return;
        for (Obs o : obstacles) {
            float dx = o.x - refX();
            if (!o.used && dx > 0 && dx <= 26f) {
                o.used = true;
                jump();
                pops.add(new Pop(Lines.get("stage.farm.jumped"), o.x, 100f, 0xFFFFFFFF));
                return;
            }
        }
    }

    private void steps(float dt) {
        if (vehicle == TRACTOR || speed < 3f) return;
        stepT -= dt * (0.4f + speed / VMAX[vehicle]);
        if (stepT <= 0) {
            stepT = vehicle == HORSE_CART ? 0.4f : 0.8f;
            sound(Game.S_STOMP);
        }
    }

    private void obstaclesAndItems() {
        float ref = refX(), h = jumpH();
        for (Obs o : obstacles) {
            if (o.used) continue;
            float d = Math.abs(ref - o.x);
            if (d < o.w / 2f + 2f && h < o.h + 4f) {
                o.used = true;
                if (o.type == OB_MUD && vehicle == OX_CART) {
                    mudT = 0.7f;
                    mudPushed++;
                    addCoins(1);
                    pops.add(new Pop("FORTE! +1", o.x, 100f, 0xFFFFE04A));
                    continue;
                }
                hit(o);
            } else if (ref > o.x + o.w / 2f + 2f && !o.cleared) {
                o.cleared = true;
                if (h > 3f && !nearMissTold) {
                    nearMissTold = true;
                    talk(1, Lines.get("stage.farm.i_jumped"));
                }
                if (h > 3f) pops.add(new Pop(Lines.get("stage.farm.jumped"), o.x, 100f, 0xFFFFFFFF));
            }
        }
        for (Item it : items) {
            if (it.taken) continue;
            if (Math.abs(ref - it.x) < 14f && Math.abs(h - it.h) < 14f) {
                it.taken = true;
                collect(it);
            }
        }
    }

    private void hit(Obs o) {
        hits++;
        lost += o.cost;
        addCoins(-o.cost);
        wobbleT = 0.7f;
        speed *= 0.5f;
        if (o.type == OB_MUD) mudT = 0.9f;
        sound(Game.S_BUMP);
        pops.add(new Pop("-" + o.cost, o.x, 100f, 0xFFFF6A5A));
        if (!hitTold) {
            hitTold = true;
            talk(0, o.type == OB_MUD ?  Lines.get("stage.farm.watch_out_for_the_mud")  :  Lines.get("stage.farm.whoa_tap_the_left_side"));
        }
    }

    private void collect(Item it) {
        float y = 128f - it.h;
        switch (it.type) {
            case IT_COIN:
                coinsTaken++;
                addCoins(1);
                pops.add(new Pop("+1", it.x, y, 0xFFFFE04A));
                break;
            case IT_EGG:
                eggs++;
                addCoins(2);
                pops.add(new Pop("OVO! +2", it.x, y, 0xFFFFFFFF));
                break;
            default:
                fruits++;
                addFruit();
                pops.add(new Pop(it.type == IT_APPLE ? "MAÇÃ!" : "CENOURA!", it.x, y, 0xFFFF8A6A));
                break;
        }
    }

    private void chickensAndAnimals(float dt) {
        float ref = refX();
        for (Chicken c : chickens) {
            if (c.fly >= 0) {
                c.fly += dt;
                continue;
            }
            c.x += c.dir * 5f * dt;
            if (Math.abs(c.x - ref) < 34f) scare(c, true);
        }
        for (Animal a : animals) {
            float d = a.x - carX;
            if (d > 0 && d < viewW * 0.55f) queueKind(a.kind);
        }
    }
}
