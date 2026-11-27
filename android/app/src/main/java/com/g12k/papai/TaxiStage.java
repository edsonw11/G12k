package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The taxi driver stage: the boy drives a small yellow car alone, picks up random passengers at the curb and takes them to
 * the place shown in their speech bubble. Hold the right half to go, release to brake, tap the left half to honk.
 * Five rides and he goes back to walking. No game over: a child who does nothing gets an autopilot that stops at the right places.
 */
final class TaxiStage extends Stage {
    static final int RIDES = 5;
    // place identities: 0..3 houses (red, blue, yellow, green), then the landmarks
    static final int H_RED = 0, H_BLUE = 1, H_YELLOW = 2, H_GREEN = 3, HOSPITAL = 4, PARK = 5, BEACH = 6, SCHOOL = 7, BAKERY = 8, ZOO = 9;
    static final int IDS = 10;
    static final String[] EN = {"RED HOUSE", "BLUE HOUSE", "YELLOW HOUSE", "GREEN HOUSE", "HOSPITAL", "PARK", "BEACH", "SCHOOL", "BAKERY", "ZOO"};
    static final String[] ES = {"CASA ROJA", "CASA AZUL", "CASA AMARILLA", "CASA VERDE", "HOSPITAL", "PARQUE", "PLAYA", "ESCUELA", "PANADERÍA", "ZOOLÓGICO"};
    static final String[] PT_LINE = {"PARA A CASA VERMELHA!", "PARA A CASA AZUL!", "PARA A CASA AMARELA!", "PARA A CASA VERDE!",
        "PARA O HOSPITAL, RÁPIDO!", "VAMOS AO PARQUE!", "PARA A PRAIA, POR FAVOR!", "PARA A ESCOLA!", "QUERO PÃO QUENTINHO!", "VOU VER A GIRAFA!"};
    // passenger types
    static final int GRANDMA = 0, BRIEFCASE = 1, KID = 2, DOG_LADY = 3, WORKER = 4, CLOWN = 5, CHEF = 6, TYPES = 7;
    static final String[] TYPE_LINE = {"OBRIGADA, MEU QUERIDO!", "ESTOU ATRASADO!", "OLHA O MEU BALÃO!", "MEU CACHORRO TEM PRESSA!",
        "CUIDADO COM O CAPACETE!", "HIHIHI! BEM RÁPIDO!", "A SOPA VAI ESFRIAR!"};

    static final float VMAX = 56f, AUTO_VMAX = 30f, ACCEL = 40f, BRAKE = 20f, STRONG = 42f, ASSIST = 45f;
    static final float STOP_V = 4f, PICK_R = 22f, DROP_R = 24f, AUTO_AFTER = 4f;
    static final float SLOT0 = 330f, SLOT_GAP = 150f;

    static final class Place {
        final float x;
        final int id;

        Place(float x, int id) {
            this.x = x;
            this.id = id;
        }
    }

    static final class Light {
        final float x, phase;
        boolean rewarded;

        Light(float x, float phase) {
            this.x = x;
            this.phase = phase;
        }
    }

    static final class Spot {
        final float x;
        boolean used;

        Spot(float x) {
            this.x = x;
        }
    }

    static final class Pigeon {
        final float x;
        float fly = -1;

        Pigeon(float x) {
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

    final List<Place> places = new ArrayList<>();
    final List<Light> lights = new ArrayList<>();
    final List<Spot> cones = new ArrayList<>();
    final List<Spot> puddles = new ArrayList<>();
    final List<Pigeon> pigeons = new ArrayList<>();
    final List<Pop> pops = new ArrayList<>();
    final float[] pickX = new float[RIDES];
    final int[] destId = new int[RIDES];
    final int[] ptype = new int[RIDES];
    final String[] line = new String[RIDES];
    float endX;

    float carX, speed;
    boolean hold, auto, backing;
    float idle;
    int rides;
    boolean riding;
    float rideT, rideDist;
    int face = 3;
    int wrongStops, honks, stars, pigeonsFlown, lastGain;
    float honkT, splashT, wobbleT, wrongCool, honkCool, backBeep;
    String bubble = "";
    float bubbleT;
    // animations for the view
    float pickT = -1, pickFrom;
    float dropT = -1, dropX;
    int dropType, dropDest;
    private boolean started;

    TaxiStage(Game game, long seed) {
        super(game, seed);
        build();
    }

    private void build() {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < IDS; i++) ids.add(i);
        Collections.shuffle(ids, rnd);
        List<Integer> types = new ArrayList<>();
        for (int i = 0; i < TYPES; i++) types.add(i);
        Collections.shuffle(types, rnd);
        int[] slot = new int[RIDES];
        slot[0] = 0;
        slot[1] = 1;
        for (int i = 2; i < RIDES; i++) slot[i] = slot[i - 1] + 2 + rnd.nextInt(2);
        int slots = slot[RIDES - 1] + 2;
        List<Float> reserved = new ArrayList<>();
        int extra = RIDES;
        for (int j = 0; j < slots; j++) {
            int id = -1;
            for (int i = 0; i < RIDES; i++) if (slot[i] == j) id = ids.get(i);
            if (id < 0 && extra < IDS) id = ids.get(extra++);
            if (id < 0) continue;
            places.add(new Place(SLOT0 + SLOT_GAP * j, id));
            reserved.add(SLOT0 + SLOT_GAP * j);
        }
        for (int i = 0; i < RIDES; i++) {
            destId[i] = ids.get(i);
            ptype[i] = types.get(i);
            pickX[i] = i == 0 ? 110 + rnd.nextFloat() * 40 : SLOT0 + SLOT_GAP * slot[i - 1] + 45 + rnd.nextFloat() * 20;
            reserved.add(pickX[i]);
            line[i] = rnd.nextBoolean() ? PT_LINE[destId[i]] : TYPE_LINE[ptype[i]];
        }
        endX = SLOT0 + SLOT_GAP * slot[RIDES - 1] + 220;
        for (int n = 0; n < 4; n++) {
            float x = free(reserved, 260, endX - 80, 75);
            if (x > 0) lights.add(new Light(x, rnd.nextFloat() * 10f));
        }
        for (int n = 0; n < 3; n++) {
            float x = free(reserved, 600, endX - 60, 50);
            if (x > 0) cones.add(new Spot(x));
        }
        for (int n = 0; n < 4; n++) {
            float x = free(reserved, 240, endX - 60, 55);
            if (x > 0) puddles.add(new Spot(x));
        }
        for (int n = 0; n < 6; n++) pigeons.add(new Pigeon(160 + rnd.nextFloat() * (endX - 200)));
    }

    private float free(List<Float> reserved, float from, float to, float gap) {
        for (int tries = 0; tries < 40; tries++) {
            float x = from + rnd.nextFloat() * (to - from);
            boolean ok = true;
            for (float r : reserved) if (Math.abs(r - x) < gap) ok = false;
            if (ok) {
                reserved.add(x);
                return x;
            }
        }
        return -1;
    }

    @Override
    String title() {
        return "MOTORISTA!";
    }

    @Override
    float progress() {
        if (finished()) return 1f;
        return Math.min(0.99f, (rides + (riding ? 0.5f : 0f) + (riding ? 0.4f * Math.min(1f, carX / Math.max(1f, destPlace().x)) : 0f)) / RIDES);
    }

    @Override
    boolean engine() {
        return Math.abs(speed) > 0.5f;
    }

    @Override
    float engineRate() {
        return 0.75f + Math.min(1f, Math.abs(speed) / VMAX) * 0.85f;
    }

    @Override
    int music() {
        return 1;
    }

    float carScreenX() {
        return Math.max(60f, viewW * 0.28f);
    }

    boolean hasTarget() {
        return rides < RIDES;
    }

    Place destPlace() {
        return placeById(destId[Math.min(rides, RIDES - 1)]);
    }

    Place placeById(int id) {
        for (Place p : places) if (p.id == id) return p;
        return null;
    }

    /** Where the car has to stop next: the waiting passenger or the place the passenger asked for. */
    float targetX() {
        if (!hasTarget()) return carX;
        return riding ? destPlace().x : pickX[rides];
    }

    boolean isRed(Light l) {
        return (time + l.phase) % 10f < 4f;
    }

    // ---------------------------------------------------------------- input

    @Override
    void onDown(float x, float y) {
        idle = 0;
        if (x >= viewW / 2f) {
            hold = true;
        } else {
            honk();
        }
    }

    @Override
    void onMove(float x, float y) {
        idle = 0;
        hold = x >= viewW / 2f;
    }

    @Override
    void onUp(float x, float y) {
        hold = false;
        idle = 0;
    }

    void honk() {
        if (honkCool > 0) return;
        honkCool = 0.45f;
        honkT = 0.5f;
        honks++;
        sound(Game.S_HONK);
        for (Pigeon p : pigeons) {
            if (p.fly < 0 && Math.abs(p.x - (carX + 20)) < 150) scare(p);
        }
    }

    private void scare(Pigeon p) {
        p.fly = 0;
        pigeonsFlown++;
        sound(Game.S_TWEET);
    }

    // ---------------------------------------------------------------- rules

    @Override
    void tick(float dt) {
        if (!started) {
            started = true;
            talk(1, "SOU O MOTORISTA!");
        }
        if (!hold) idle += dt;
        auto = idle >= AUTO_AFTER;
        honkT = Math.max(0, honkT - dt);
        honkCool = Math.max(0, honkCool - dt);
        splashT = Math.max(0, splashT - dt);
        wobbleT = Math.max(0, wobbleT - dt);
        wrongCool = Math.max(0, wrongCool - dt);
        bubbleT = Math.max(0, bubbleT - dt);
        if (pickT >= 0) pickT = pickT + dt > 0.6f ? -1 : pickT + dt;
        if (dropT >= 0) dropT = dropT + dt > 1.6f ? -1 : dropT + dt;
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.t += dt;
            if (p.t > 1.3f) pops.remove(i);
        }
        for (Pigeon p : pigeons) if (p.fly >= 0) p.fly += dt;

        drive(dt);
        if (riding) {
            rideT += dt;
            float par = rideDist / 45f + 3.5f;
            face = rideT <= par ? 3 : rideT <= par * 1.8f ? 2 : 1;
        }
        if (!backing) {
            stops();
            lightsAndObstacles();
        }
    }

    private void drive(float dt) {
        float target = targetX();
        if (hasTarget() && !backing && carX > target + 40f) {
            backing = true;
            talk(1, "OPA, PASSEI!");
        }
        if (backing) {
            speed = -24f;
            carX += speed * dt;
            backBeep -= dt;
            if (backBeep <= 0) {
                backBeep = 0.5f;
                sound(Game.S_BEEP);
            }
            if (carX <= target + 6f) {
                backing = false;
                speed = 0;
            }
            return;
        }
        boolean go = hold;
        float vmax = VMAX;
        if (auto) {
            vmax = AUTO_VMAX;
            go = autoGo();
        }
        if (go) {
            speed = speed > vmax ? Math.max(vmax, speed - BRAKE * dt) : Math.min(vmax, speed + ACCEL * dt);
        } else {
            speed = Math.max(0, speed - (assistNear() ? STRONG : BRAKE) * dt);
        }
        carX += speed * dt;
    }

    /** The gentle help near the place to stop: braking is stronger. */
    private boolean assistNear() {
        if (hasTarget() && Math.abs(targetX() - carX) < ASSIST) return true;
        for (Light l : lights) {
            float d = l.x - 14f - carX;
            if (isRed(l) && d > -4f && d < ASSIST) return true;
        }
        return false;
    }

    /** Distance needed to stop when braking now, with the stronger help inside the last ASSIST pixels. */
    static float brakingDistance(float v, float dist) {
        if (dist <= ASSIST) return v * v / (2 * STRONG);
        float x1 = dist - ASSIST;
        float v1 = v * v - 2 * BRAKE * x1;
        if (v1 <= 0) return v * v / (2 * BRAKE);
        return x1 + v1 / (2 * STRONG);
    }

    /** Should the car keep the pedal down to reach the next stop (used by the autopilot and by the test bot)? */
    boolean wantsToGo(float vcap) {
        if (!hasTarget()) return false;
        float stopAt = targetX() - 3f;
        for (Light l : lights) {
            float sx = l.x - 14f;
            if (isRed(l) && sx > carX - 1f && sx - carX < 120f) stopAt = Math.min(stopAt, sx);
        }
        float d = stopAt - carX;
        if (d <= 0) return false;
        if (speed >= vcap) return false;
        return d > brakingDistance(speed, d) + 2f;
    }

    private boolean autoGo() {
        return wantsToGo(AUTO_VMAX);
    }

    private void stops() {
        if (!hasTarget() || speed > STOP_V) return;
        if (!riding) {
            if (Math.abs(carX - pickX[rides]) <= PICK_R) pickUp();
            return;
        }
        Place d = destPlace();
        if (Math.abs(carX - d.x) <= DROP_R) {
            dropOff();
            return;
        }
        if (wrongCool > 0) return;
        for (Place p : places) {
            if (p != d && Math.abs(carX - p.x) <= DROP_R) {
                wrongStops++;
                wrongCool = 3.5f;
                bubble = "NÃO É AQUI!";
                bubbleT = 2f;
                sound(Game.S_BEEP);
                return;
            }
        }
    }

    private void pickUp() {
        riding = true;
        rideT = 0;
        face = 3;
        pickFrom = pickX[rides];
        pickT = 0;
        Place d = destPlace();
        rideDist = Math.abs(d.x - carX);
        sound(Game.S_DOORBELL);
        bubble = line[rides];
        bubbleT = 3.2f;
        say("en", EN[d.id]);
        say("es", ES[d.id]);
    }

    private void dropOff() {
        Place d = destPlace();
        int gain = 1 + face;
        boolean tip = rnd.nextFloat() < 0.4f;
        if (tip) gain += 1 + rnd.nextInt(2);
        addCoins(gain);
        lastGain = gain;
        pops.add(new Pop("+" + gain, carX, 98, 0xFFFFD84A));
        if (tip) pops.add(new Pop("GORJETA!", carX, 84, 0xFFFFFFFF));
        sound(Game.S_UNLOCK);
        dropT = 0;
        dropX = carX;
        dropType = ptype[rides];
        dropDest = d.id;
        bubble = "OBRIGADO!";
        bubbleT = 1.6f;
        riding = false;
        rides++;
        if (rides >= RIDES) {
            talk(1, "AGORA EU VOLTO A PÉ!");
            finish();
        }
    }

    private void lightsAndObstacles() {
        for (Light l : lights) {
            float d = l.x - carX;
            if (!l.rewarded && isRed(l) && speed <= STOP_V && d >= 8f && d <= 50f) {
                l.rewarded = true;
                stars++;
                addCoins(1);
                pops.add(new Pop("ESTRELA!", carX, 84, 0xFFFFFFFF));
            }
        }
        for (Spot c : cones) {
            if (!c.used && Math.abs(carX - c.x) < 8f && speed > 34f) {
                c.used = true;
                addCoins(-1);
                sound(Game.S_BUMP);
                wobbleT = 0.5f;
                speed *= 0.6f;
                pops.add(new Pop("-1", carX, 98, 0xFFFF6A5A));
            }
        }
        for (Spot p : puddles) {
            if (!p.used && Math.abs(carX - p.x) < 14f && speed > 12f) {
                p.used = true;
                splashT = 0.7f;
                sound(Game.S_WHOOSH);
            }
        }
        for (Pigeon p : pigeons) {
            if (p.fly < 0 && Math.abs(carX - p.x) < 20f && speed > 25f) scare(p);
        }
    }
}
