package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The driver stage: the boy drives a small open yellow car along a long side scrolling city road, with his companion on
 * the seat beside him. Four rides: wave at the passenger (big pin), stop in the glowing zone, then drive 2 to 3 screens to the
 * place in the bubble and stop inside its glowing zone. Hold the right half to go, release to brake, tap the left half to honk.
 * Everything is eased: throttle, brake, soft stops for red lights and crossing people and animals, camera. No game over: a child who does
 * nothing gets an autopilot that drives slowly and stops at the right places.
 */
final class TaxiStage extends Stage {
    static final int RIDES = 4;
    // places
    static final int BAKERY = 0, PARK = 1, SCHOOL = 2, HOSPITAL = 3, ZOO = 4, BEACH = 5;
    static final int IDS = 6;
    static final String[] EN = {"BAKERY", "PARK", "SCHOOL", "HOSPITAL", "ZOO", "BEACH"};
    static final String[] ES = {"PANADERÍA", "PARQUE", "ESCUELA", "HOSPITAL", "ZOOLÓGICO", "PLAYA"};
    static final String[] PT_LINE = {"QUERO PÃO QUENTINHO!", "VAMOS AO PARQUE!", "PARA A ESCOLA!", "PARA O HOSPITAL, RÁPIDO!",
        "VOU VER A GIRAFA!", "PARA A PRAIA, POR FAVOR!"};
    // passenger types
    static final int GRANDMA = 0, BRIEFCASE = 1, KID = 2, DOG_LADY = 3, WORKER = 4, CLOWN = 5, CHEF = 6, TYPES = 7;
    static final String[] TYPE_LINE = {"OBRIGADA, MEU QUERIDO!", "ESTOU ATRASADO!", "OLHA O MEU BALÃO!", "MEU CACHORRO TEM PRESSA!",
        "CUIDADO COM O CAPACETE!", "HIHIHI! BEM RÁPIDO!", "A SOPA VAI ESFRIAR!"};

    static final float VMAX = 90f, AUTO_V = 46f, ACCEL = 54f, BRAKE = 30f, STRONG = 62f, YIELD_DEC = 55f, BACK_V = 20f;
    static final float STOP_V = 6f, PICK_ZONE = 50f, DROP_ZONE = 62f, ASSIST = 120f, AUTO_AFTER = 4f, FRONT = 28f;
    static final float CROSS_SEE = 200f, WAVE_T = 1.4f, OTHER_V = 42f, MIN_RIDE = 880f, RIDE_SPREAD = 160f, GAP = 250f;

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

    static final class Bump {
        final float x;
        boolean used;

        Bump(float x) {
            this.x = x;
        }
    }

    // crossing kinds: the four animals first (index into ANIMAL_EN / ANIMAL_ES), then the pedestrian
    static final int DUCK = 0, GIRAFFE = 1, HIPPO = 2, LION = 3, PERSON = 4, ANIMALS = 4;
    static final String[] ANIMAL_EN = {"DUCK", "GIRAFFE", "HIPPO", "LION"};
    static final String[] ANIMAL_ES = {"PATO", "JIRAFA", "HIPOPÓTAMO", "LEÓN"};
    static final float[] CROSS_BASE = {3.0f, 3.6f, 3.8f, 3.4f, 2.4f};

    /** The text on screen for a crossing animal: the font has no slash, so a dash joins the two languages. */
    static String label(int kind) {
        return ANIMAL_EN[kind] + " - " + ANIMAL_ES[kind];
    }

    /** A crossing: a pedestrian or an animal (family) walking over the road. dur is the 2 to 4 seconds it takes. */
    static final class Crossing {
        final float x, dur;
        final int kind, look;
        float t = -1, after;
        boolean done, waited;

        Crossing(float x, int kind, float dur, int look) {
            this.x = x;
            this.kind = kind;
            this.dur = dur;
            this.look = look;
        }

        boolean onRoad() {
            return t >= 0 && !done;
        }

        boolean animal() {
            return kind < ANIMALS;
        }

        /** 0 on the near grass where they wait, 1 on the far sidewalk. */
        float progress() {
            return t < 0 ? 0f : Math.min(1f, t / dur);
        }
    }

    static final class Coin {
        final float x, y;
        boolean taken;

        Coin(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }

    static final class Other {
        final float spawnAt;
        final int color;
        float x, replyT, beepT;
        boolean spawned, gone, honked;

        Other(float spawnAt, int color) {
            this.spawnAt = spawnAt;
            this.color = color;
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

    static final int[] CAR_COLORS = {0xFFE04848, 0xFF4A7BE0, 0xFF4CB85A, 0xFFB86AE0, 0xFFFF8A1A, 0xFFF4F4F8};

    final List<Place> places = new ArrayList<>();
    final List<Light> lights = new ArrayList<>();
    final List<Bump> bumps = new ArrayList<>();
    final List<Crossing> crossings = new ArrayList<>();
    final List<Coin> coins = new ArrayList<>();
    final List<Other> others = new ArrayList<>();
    final List<Pop> pops = new ArrayList<>();
    final float[] pickX = new float[RIDES];
    final float[] destX = new float[RIDES];
    final int[] destId = new int[RIDES];
    final int[] ptype = new int[RIDES];
    final String[] line = new String[RIDES];
    float endX;

    float carX, speed, cam, throttle, brakeF = BRAKE, lean;
    boolean hold, auto, backing;
    float idle;
    int rides;
    boolean riding;
    float rideT, rideDist;
    int face = 3;
    int honks, answered, stars, coinsTaken, duckFamilies, animalsCrossed, peopleCrossed, lastGain, bumpsOk, bumpsHit;
    float honkT, wobbleT, hopT, slowT, honkCool, backBeep;
    String bubble = "";
    float bubbleT;
    float best;
    // animations for the view
    float pickT = -1, pickFrom;
    float dropT = -1, dropX;
    int dropType, dropDest;
    int nameKind = -1;
    float nameT;
    int learnId = -1;
    float learnT;
    private boolean started;

    TaxiStage(Game game, long seed) {
        super(game, seed);
        build();
        cam = carX - carScreenX();
    }

    private void build() {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < IDS; i++) ids.add(i);
        Collections.shuffle(ids, rnd);
        List<Integer> types = new ArrayList<>();
        for (int i = 0; i < TYPES; i++) types.add(i);
        Collections.shuffle(types, rnd);
        List<Float> reserved = new ArrayList<>();
        float x = 110f + rnd.nextFloat() * 20f;
        for (int i = 0; i < RIDES; i++) {
            destId[i] = ids.get(i);
            ptype[i] = types.get(i);
            pickX[i] = x;
            destX[i] = x + MIN_RIDE + rnd.nextFloat() * RIDE_SPREAD;
            line[i] = rnd.nextBoolean() ? PT_LINE[destId[i]] : TYPE_LINE[ptype[i]];
            places.add(new Place(destX[i], destId[i]));
            reserved.add(pickX[i]);
            reserved.add(destX[i]);
            x = destX[i] + GAP + rnd.nextFloat() * 50f;
        }
        endX = destX[RIDES - 1] + 220f;
        // the unused landmarks stand along the road as scenery
        endX = Math.max(endX, 600f);
        for (int n = RIDES; n < IDS; n++) {
            float px = freeSpot(reserved, 300f, endX - 100f, 140f);
            if (px > 0) places.add(new Place(px, ids.get(n)));
        }
        // each ride has 3 events in shuffled order along the road: a crossing animal, a traffic light and a pedestrian
        // crossing or a second light, plus a speed bump. Every animal kind shows up once per game.
        List<Integer> animals = new ArrayList<>();
        for (int i = 0; i < ANIMALS; i++) animals.add(i);
        Collections.shuffle(animals, rnd);
        List<Integer> withPerson = new ArrayList<>();
        for (int i = 0; i < RIDES; i++) withPerson.add(i);
        Collections.shuffle(withPerson, rnd);
        int personRides = 2 + rnd.nextInt(2);
        for (int i = 0; i < RIDES; i++) {
            List<Integer> kinds = new ArrayList<>();
            kinds.add(animals.get(i));
            kinds.add(-1);
            kinds.add(-2);
            kinds.add(withPerson.indexOf(i) < personRides ? PERSON : -1);
            Collections.shuffle(kinds, rnd);
            float from = pickX[i] + 150f, to = destX[i] - 170f, slot = (to - from) / kinds.size();
            for (int k = 0; k < kinds.size(); k++) {
                float sx = from + slot * (k + 0.5f) + (rnd.nextFloat() - 0.5f) * Math.min(40f, slot * 0.3f);
                int kind = kinds.get(k);
                if (kind == -1) lights.add(new Light(sx, rnd.nextFloat() * 9f));
                else if (kind == -2) bumps.add(new Bump(sx));
                else {
                    float dur = Math.max(2.1f, Math.min(3.9f, CROSS_BASE[kind] + (rnd.nextFloat() - 0.5f) * 0.6f));
                    crossings.add(new Crossing(sx, kind, dur, rnd.nextInt(TYPES)));
                }
            }
            for (int g = 0; g < 3; g++) {
                float gx = pickX[i] + 90f + rnd.nextFloat() * (destX[i] - pickX[i] - 220f);
                for (int c = 0; c < 3; c++) coins.add(new Coin(gx + c * 16f, 12f + (c == 1 ? 5f : 0f)));
            }
            for (int o = 0; o < 3; o++) others.add(new Other(pickX[i] + rnd.nextFloat() * (destX[i] - pickX[i]), CAR_COLORS[rnd.nextInt(CAR_COLORS.length)]));
        }
        Collections.sort(others, (a, b) -> Float.compare(a.spawnAt, b.spawnAt));
    }

    private float freeSpot(List<Float> reserved, float from, float to, float gap) {
        for (int tries = 0; tries < 60; tries++) {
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
        best = Math.max(best, Math.min(0.99f, Math.max(0f, carX) / endX));
        return best;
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
        return Math.max(72f, viewW * 0.30f);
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
        return riding ? destX[rides] : pickX[rides];
    }

    float zoneR() {
        return riding ? DROP_ZONE : PICK_ZONE;
    }

    float distToTarget() {
        return Math.abs(targetX() - carX);
    }

    /** Distance shown in the HUD, in meters (8 pixels each). */
    int meters() {
        return Math.round(distToTarget() / 8f);
    }

    /** Where the current leg started (for the shrinking bar in the HUD). */
    float legStart() {
        if (riding) return pickX[Math.min(rides, RIDES - 1)];
        return rides == 0 ? 0f : destX[rides - 1];
    }

    boolean inZone() {
        return hasTarget() && distToTarget() <= zoneR();
    }

    boolean isRed(Light l) {
        return (time + l.phase) % 9f < 3.2f;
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
        Other near = null;
        for (Other o : others) {
            if (!o.spawned || o.gone || o.honked) continue;
            if (o.x > carX - 20f && o.x < carX + viewW && (near == null || o.x < near.x)) near = o;
        }
        if (near != null) {
            near.honked = true;
            near.replyT = 0.5f;
            answered++;
            addCoins(1);
            pops.add(new Pop("+1", near.x, 118, 0xFFFFD84A));
        }
    }

    // ---------------------------------------------------------------- rules

    @Override
    void tick(float dt) {
        if (!started) {
            started = true;
            talk(1, Lines.get("stage.taxi.i_am_the_driver"));
            talk(0, Lines.get("stage.taxi.hold_on_tight_call", "call", game.who().call));
        }
        if (!hold) idle += dt;
        auto = idle >= AUTO_AFTER;
        honkT = Math.max(0, honkT - dt);
        honkCool = Math.max(0, honkCool - dt);
        wobbleT = Math.max(0, wobbleT - dt);
        hopT = Math.max(0, hopT - dt);
        bubbleT = Math.max(0, bubbleT - dt);
        learnT = Math.max(0, learnT - dt);
        nameT = Math.max(0, nameT - dt);
        if (pickT >= 0) pickT = pickT + dt > 0.8f ? -1 : pickT + dt;
        if (dropT >= 0) dropT = dropT + dt > 1.8f ? -1 : dropT + dt;
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.t += dt;
            if (p.t > 1.3f) pops.remove(i);
        }
        float v0 = speed;
        drive(dt);
        lean += ((speed - v0) / Math.max(dt, 0.0001f) / 60f - lean) * Math.min(1f, 6f * dt);
        camera(dt);
        if (riding) {
            rideT += dt;
            float par = rideDist / 50f + 8f;
            face = rideT <= par ? 3 : rideT <= par * 1.8f ? 2 : 1;
        }
        stops();
        road(dt);
    }

    private void camera(float dt) {
        float goal = carX - carScreenX() + speed * 0.32f;
        cam += (goal - cam) * (1f - (float) Math.exp(-3.2f * dt));
    }

    private void drive(float dt) {
        float target = targetX();
        if (hasTarget() && !backing && carX > target + zoneR() + 30f) {
            backing = true;
            talk(1, Lines.get("stage.taxi.whoa_i_made_it"));
        }
        if (backing) {
            if (speed > 0) speed = Math.max(0f, speed - 60f * dt);
            else speed += (-BACK_V - speed) * Math.min(1f, 2f * dt);
            throttle = 0;
            backBeep -= dt;
            if (backBeep <= 0) {
                backBeep = 0.5f;
                sound(Game.S_BEEP);
            }
            if (carX <= target + zoneR() * 0.5f) backing = false;
        } else {
            boolean go = auto ? wantsToGo(AUTO_V) : hold;
            float vmax = auto ? AUTO_V : VMAX;
            throttle += ((go ? 1f : 0f) - throttle) * Math.min(1f, 6f * dt);
            brakeF += ((nearTarget() ? STRONG : BRAKE) - brakeF) * Math.min(1f, 5f * dt);
            if (speed < 0) {
                speed = Math.min(0f, speed + 70f * dt);
            } else {
                float a = throttle * ACCEL * (1f - 0.45f * speed / VMAX) - (1f - throttle) * brakeF;
                float next = speed + a * dt;
                if (a > 0) next = Math.min(next, Math.max(vmax, speed));
                if (speed > vmax) next = Math.max(vmax, speed - 40f * dt);
                speed = Math.max(0f, next);
            }
        }
        if (slowT > 0) {
            slowT = Math.max(0, slowT - dt);
            if (speed > 0) speed -= speed * 0.9f * dt / 0.4f * 0.5f;
        }
        float cap = softCap();
        if (speed > cap) speed = Math.max(cap, speed - 95f * dt);
        carX += speed * dt;
    }

    private boolean nearTarget() {
        return hasTarget() && !backing && distToTarget() < ASSIST && carX < targetX() + zoneR();
    }

    /** Gentle speed limit: red lights and crossing people and animals stop the car smoothly at their line. */
    private float softCap() {
        float cap = 1e9f, front = carX + FRONT;
        for (Light l : lights) {
            if (isRed(l)) cap = Math.min(cap, capFor(l.x - 22f - front));
        }
        for (Crossing k : crossings) {
            if (k.onRoad()) {
                float c = capFor(k.x - 42f - front);
                if (c < cap) cap = c;
                if (c < 12f) k.waited = true;
            }
        }
        return cap;
    }

    private float capFor(float d) {
        if (d < -8f || d > 240f) return 1e9f;
        if (speed * speed / (2f * YIELD_DEC) > d + 14f) return 1e9f;
        return (float) Math.sqrt(2f * YIELD_DEC * Math.max(0f, d));
    }

    /** Distance needed to stop when braking now, with the stronger help inside the last ASSIST pixels. */
    static float brakingDistance(float v, float dist) {
        float lag = v * 0.22f;
        if (dist <= ASSIST) return lag + v * v / (2 * STRONG);
        float x1 = dist - ASSIST;
        float v1 = v * v - 2 * BRAKE * x1;
        if (v1 <= 0) return lag + v * v / (2 * BRAKE);
        return lag + x1 + v1 / (2 * STRONG);
    }

    /** Should the pedal stay down to reach the next stop (used by the autopilot and by the test bot)? */
    boolean wantsToGo(float vcap) {
        if (!hasTarget()) return false;
        float d = targetX() - 10f - carX;
        if (d <= 0) return false;
        if (speed >= vcap) return false;
        return d > brakingDistance(speed, d) + 4f;
    }

    private void stops() {
        if (!hasTarget() || backing || speed > STOP_V || !inZone()) return;
        if (!riding) pickUp();
        else dropOff();
    }

    private void pickUp() {
        riding = true;
        rideT = 0;
        face = 3;
        pickFrom = pickX[rides];
        pickT = 0;
        rideDist = destX[rides] - carX;
        sound(Game.S_DOORBELL);
        bubble = line[rides];
        bubbleT = 3.2f;
        talk(0, Lines.get("stage.taxi.lets_go_call", "call", game.who().call));
    }

    private void dropOff() {
        int id = destId[rides];
        int gain = 1 + face;
        boolean tip = rnd.nextFloat() < 0.4f;
        if (tip) gain += 1 + rnd.nextInt(2);
        addCoins(gain);
        lastGain = gain;
        pops.add(new Pop("+" + gain, carX, 120, 0xFFFFD84A));
        if (tip) pops.add(new Pop("GORJETA!", carX, 106, 0xFFFFFFFF));
        sound(Game.S_UNLOCK);
        say("en", EN[id]);
        say("es", ES[id]);
        learnId = id;
        learnT = 3.4f;
        dropT = 0;
        dropX = carX;
        dropType = ptype[rides];
        dropDest = id;
        bubble = "OBRIGADO!";
        bubbleT = 1.6f;
        riding = false;
        rides++;
        if (rides >= RIDES) {
            talk(1, Lines.get("stage.taxi.now_i_walk_back"));
            finish();
        }
    }

    /** Traffic, crossings, bumps, coins and other cars. */
    private void road(float dt) {
        float front = carX + FRONT;
        for (Light l : lights) {
            float d = l.x - 22f - front;
            if (!l.rewarded && isRed(l) && speed <= STOP_V && d >= -10f && d <= 50f) {
                l.rewarded = true;
                stars++;
                addCoins(1);
                pops.add(new Pop("PAROU! +1", carX, 112, 0xFFFFFFFF));
            }
        }
        for (Crossing k : crossings) {
            if (k.t < 0 && carX > k.x - CROSS_SEE && carX < k.x) startCrossing(k);
            if (k.onRoad()) {
                k.t += dt;
                if (k.t >= k.dur) finishCrossing(k);
            } else if (k.done) {
                k.after += dt;
            }
        }
        for (Bump b : bumps) {
            if (!b.used && carX >= b.x - 4f && carX <= b.x + 12f) {
                b.used = true;
                hopT = 0.5f;
                sound(Game.S_BOING);
                if (speed > 62f) {
                    bumpsHit++;
                    addCoins(-1);
                    wobbleT = 0.5f;
                    slowT = 0.4f;
                    sound(Game.S_BUMP);
                    pops.add(new Pop("BUM! -1", carX, 112, 0xFFFF6A5A));
                } else {
                    bumpsOk++;
                    addCoins(1);
                    pops.add(new Pop("DEVAGAR! +1", carX, 112, 0xFFFFFFFF));
                }
            }
        }
        for (Coin c : coins) {
            if (!c.taken && Math.abs(carX - c.x) < 14f) {
                c.taken = true;
                coinsTaken++;
                addCoins(1);
            }
        }
        for (Other o : others) {
            if (!o.spawned && carX >= o.spawnAt) {
                o.spawned = true;
                o.x = carX + viewW + 30f;
            }
            if (o.spawned && !o.gone) {
                o.x -= OTHER_V * dt;
                if (o.x < carX - viewW) o.gone = true;
            }
            o.beepT = Math.max(0f, o.beepT - dt);
            if (o.replyT > 0) {
                o.replyT -= dt;
                if (o.replyT <= 0) {
                    sound(Game.S_HONK);
                    o.beepT = 0.7f;
                }
            }
        }
    }

    private void startCrossing(Crossing k) {
        k.t = 0;
        if (!k.animal()) return;
        nameKind = k.kind;
        nameT = k.dur + 1.2f;
        say("en", ANIMAL_EN[k.kind]);
        say("es", ANIMAL_ES[k.kind]);
    }

    private void finishCrossing(Crossing k) {
        k.done = true;
        if (k.animal()) animalsCrossed++;
        else peopleCrossed++;
        if (k.kind == DUCK) duckFamilies++;
        if (!k.waited) return;
        sound(Game.S_HOORAY);
        if (k.animal()) {
            addCoins(2);
            pops.add(new Pop("ESPEROU! +2", k.x, 112, 0xFFFFE27A));
        } else {
            addCoins(1);
            pops.add(new Pop("DE NADA! +1", k.x, 112, 0xFFFFFFFF));
        }
    }
}
