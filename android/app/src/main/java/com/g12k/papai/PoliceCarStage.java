package com.g12k.papai;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The police car bonus: the boy drives a friendly police car seen from inside, with a dashboard of big round buttons
 * (siren, lights, wipers, horn, brake) and a steering wheel. A mission in 3 parts: 1) patrol (a lost puppy, a cat in a
 * tree, a red light), 2) rain (wipers) and night (lights), 3) a cartoon raccoon thief in a little cart who gives up when
 * the siren is on and gives the coins back. No game over: a hit costs 1 coin. A child who does nothing is driven by
 * the car itself, slowly, and the buttons help by themselves after some idle seconds.
 * The road is a pseudo 3D road: an object at distance z ahead is drawn smaller and higher.
 */
final class PoliceCarStage extends Stage {
    static final float END = 800f, PART2 = 270f, PART3 = 540f, Z_FAR = 70f;
    static final int SIREN = 0, LIGHTS = 1, WIPERS = 2, HORN = 3, BRAKE = 4, BUTTONS = 5;
    static final float DASH_Y = 114f, WHEEL_R = 24f, WHEEL_Y = 150f, BTN_R = 15f;
    static final int CAR = 0, PUPPY = 1, CAT = 2, LIGHT = 3, THIEF = 4;
    static final float IDLE_AFTER = 3f, SPEED_IDLE = 5.5f, SPEED_PLAY = 11f;

    /** Something on the road, in meters ahead of the start. lane is 0..2 (a float while it moves). */
    static final class Obj {
        int type, state, color;
        float pos, lane, targetLane, speed, t, x, stopT, laneTimer;
        boolean moved, passed, hit, rewarded;
    }

    final List<Obj> objs = new ArrayList<>();
    /** Rain drops on the glass: {x 0..1, y 0..1, size 1..2}. */
    final List<float[]> drops = new ArrayList<>();
    final long look;

    int lane = 1;
    float lanePos = 1f;
    float dist, speed, wobble, hurt, idleTime, horn, bladeX, rainF, nightF, bannerT, lineT, pressure, chaseT, ladderT;
    int bladeDir = 1;
    boolean sirenOn, lightsOn, wipersOn, brakeHeld, wheelDrag;
    int stars, overtaken, hits, part = 1;
    String banner = "", banner2 = "", thiefLine = "";
    Obj thief;

    private final boolean rainFirst;
    private final float aEnd, bEnd;
    private float wheelRef, dropAcc, steerCool;
    private boolean autoWipers, rainSaid, nightSaid, wetSeen, lightsPaid, intro1, intro2;
    private int pressed = -1;

    PoliceCarStage(Game game, long seed) {
        super(game, seed);
        look = seed * 7919L + 13;
        long mix = seed * 0x9E3779B97F4A7C15L;
        mix ^= mix >>> 29;
        mix *= 0xBF58476D1CE4E5B9L;
        rainFirst = ((mix >>> 33) & 1) == 0;
        aEnd = 405f + rnd.nextInt(15);
        bEnd = 515f + rnd.nextInt(15);
        boolean puppyFirst = ((mix >>> 41) & 1) == 0;
        float first = 68f + rnd.nextInt(24), second = 188f + rnd.nextInt(28);
        addEvent(PUPPY, puppyFirst ? first : second);
        addEvent(CAT, puppyFirst ? second : first);
        addLight(128f + rnd.nextInt(10));
        addLight(335f + rnd.nextInt(10));
        addLight(470f + rnd.nextInt(10));
        float p = 38f;
        while (p < END - 40) {
            if (!nearStop(p)) {
                Obj c = new Obj();
                c.type = CAR;
                c.pos = p;
                c.lane = c.targetLane = rnd.nextInt(3);
                c.speed = 2.5f + rnd.nextFloat() * 2f;
                c.color = rnd.nextInt(5);
                objs.add(c);
            }
            p += 26f + rnd.nextInt(22);
        }
    }

    private void addEvent(int type, float pos) {
        Obj o = new Obj();
        o.type = type;
        o.pos = pos;
        o.x = rnd.nextBoolean() ? -1.7f : 3.7f;   // the side where it starts (lane units)
        objs.add(o);
    }

    private void addLight(float pos) {
        Obj o = new Obj();
        o.type = LIGHT;
        o.pos = pos;
        objs.add(o);
    }

    private boolean nearStop(float p) {
        for (Obj o : objs) if (o.type != CAR && Math.abs(o.pos - p) < 14f) return true;
        return false;
    }

    @Override
    String title() {
        return "CARRO DE POLÍCIA!";
    }

    @Override
    float progress() {
        if (finished()) return 1f;
        return Math.max(0f, Math.min(0.99f, dist / END));
    }

    @Override
    boolean engine() {
        return true;
    }

    @Override
    float engineRate() {
        return 0.8f + Math.min(1f, speed / 14f) * 0.7f;
    }

    @Override
    int music() {
        return 1;
    }

    @Override
    boolean siren() {
        return sirenOn;
    }

    // ---------- dashboard geometry ----------

    float wheelX() {
        return viewW / 2f;
    }

    float btnX(int i) {
        float x0 = 4f, x1 = viewW / 2f - WHEEL_R - 6f;
        float left = x0 + BTN_R + 2f, right = x1 - BTN_R - 2f;
        switch (i) {
            case SIREN: return left;
            case LIGHTS: return right;
            case HORN: return left;
            case BRAKE: return right;
            default: return viewW / 2f + WHEEL_R + 6f + BTN_R + 4f;   // WIPERS
        }
    }

    float btnY(int i) {
        return (i == HORN || i == BRAKE) ? 164f : 133f;
    }

    // ---------- touch ----------

    @Override
    void onDown(float x, float y) {
        idleTime = 0;
        for (int i = 0; i < BUTTONS; i++) {
            if (Math.hypot(x - btnX(i), y - btnY(i)) <= BTN_R + 3f) {
                press(i);
                pressed = i;
                return;
            }
        }
        if (Math.hypot(x - wheelX(), y - WHEEL_Y) <= WHEEL_R + 4f) {
            wheelDrag = true;
            wheelRef = x;
            if (Math.abs(x - wheelX()) > 4f) setLane(x < wheelX() ? lane - 1 : lane + 1);
            return;
        }
        if (y < DASH_Y) setLane(x < viewW / 2f ? lane - 1 : lane + 1);
    }

    @Override
    void onMove(float x, float y) {
        if (!wheelDrag) return;
        idleTime = 0;
        float dx = x - wheelRef;
        if (Math.abs(dx) >= 14f) {
            setLane(lane + (dx > 0 ? 1 : -1));
            wheelRef = x;
        }
    }

    @Override
    void onUp(float x, float y) {
        brakeHeld = false;
        wheelDrag = false;
        pressed = -1;
    }

    void setLane(int l) {
        int n = Math.max(0, Math.min(2, l));
        if (n != lane) {
            lane = n;
            sound(Game.S_WHOOSH);
        }
    }

    void press(int i) {
        sound(Game.S_BUTTON);
        switch (i) {
            case SIREN:
                sirenOn = !sirenOn;
                if (sirenOn) talk(1, "UIU UIU UIU!");
                break;
            case LIGHTS:
                lightsOn = !lightsOn;
                break;
            case WIPERS:
                wipersOn = !wipersOn;
                autoWipers = false;
                bladeDir = wipersOn ? 1 : -1;
                break;
            case HORN:
                horn = 0.5f;
                sound(Game.S_HONK);
                for (Obj c : objs) {
                    float rel = c.pos - dist;
                    if (c.type == CAR && rel > 0 && rel < 35f && Math.abs(c.lane - lanePos) < 0.9f) shoo(c);
                }
                break;
            default:
                brakeHeld = true;
                break;
        }
    }

    // ---------- rules ----------

    /** What the buttons should invite the child to press now, or -1. */
    int hint() {
        if (thiefActive() && !sirenOn) return SIREN;
        if (rainF > 0.25f && drops.size() >= 12 && !wipersOn) return WIPERS;
        if (nightF > 0.3f && !lightsOn) return LIGHTS;
        if (redAhead() != null) return BRAKE;
        if (time < 8f && !sirenOn) return SIREN;
        if (idleTime > IDLE_AFTER && !sirenOn) return SIREN;
        return -1;
    }

    boolean showHand() {
        return hint() >= 0 && (idleTime > IDLE_AFTER || time < 6f);
    }

    boolean thiefActive() {
        return thief != null && thief.state == 0;
    }

    Obj redAhead() {
        for (Obj o : objs) {
            float gap = o.pos - dist;
            if (o.type == LIGHT && o.state == 1 && gap > 0 && gap < 45f) return o;
        }
        return null;
    }

    boolean rainWindow() {
        return rainFirst ? (dist >= PART2 + 10 && dist < aEnd) : (dist >= aEnd && dist < bEnd);
    }

    boolean nightWindow() {
        return rainFirst ? (dist >= aEnd && dist < bEnd) : (dist >= PART2 + 10 && dist < aEnd);
    }

    float visibility() {
        return 1f - 0.7f * Math.min(1f, drops.size() / 45f);
    }

    /** How far ahead (meters) the child can see: rain on the glass and the dark shorten it. */
    float visibleRange() {
        return Z_FAR * visibility() * (1f - 0.55f * nightF * (lightsOn ? 0f : 1f));
    }

    private void bannerText(String a, String b) {
        banner = a;
        banner2 = b;
        bannerT = 2.2f;
    }

    @Override
    void tick(float dt) {
        idleTime += dt;
        wobble = Math.max(0, wobble - dt);
        hurt = Math.max(0, hurt - dt);
        horn = Math.max(0, horn - dt);
        bannerT = Math.max(0, bannerT - dt);
        lineT = Math.max(0, lineT - dt);
        steerCool = Math.max(0, steerCool - dt);
        intro();
        autoHelp();
        weather(dt);
        wipers(dt);
        autoSteer();
        lanePos += Math.max(-4f * dt, Math.min(4f * dt, lane - lanePos));
        drive(dt);
        dist += speed * dt;
        stages();
        if (sirenOn) {
            for (Obj c : objs) {
                float rel = c.pos - dist;
                if (c.type == CAR && !c.moved && rel > 0 && rel < 45f) shoo(c);
            }
        }
        Iterator<Obj> it = objs.iterator();
        while (it.hasNext()) {
            Obj o = it.next();
            update(o, dt);
            if (o.type == CAR && o.pos < dist - 30f) it.remove();
        }
    }

    private void intro() {
        if (!intro1 && time > 1.2f) {
            intro1 = true;
            talk(0, "LIGA A SIRENE, " + game.who().call + "!");
        }
        if (!intro2 && time > 4f) {
            intro2 = true;
            talk(1, "VAMOS PATRULHAR!");
        }
    }

    private void autoHelp() {
        if (idleTime > 6f && !wipersOn && rainF > 0.25f && drops.size() >= 18) {
            wipersOn = true;
            autoWipers = true;
            bladeDir = 1;
            sound(Game.S_BUTTON);
        }
        if (autoWipers && wipersOn && rainF < 0.05f && drops.isEmpty()) {
            wipersOn = false;
            autoWipers = false;
        }
        if (idleTime > 5f && !lightsOn && nightF > 0.4f) {
            lightsOn = true;
            sound(Game.S_BUTTON);
        }
        if (idleTime > 8f && !sirenOn && thiefActive()) {
            sirenOn = true;
            sound(Game.S_BUTTON);
        }
    }

    private void weather(float dt) {
        rainF = approach(rainF, rainWindow() ? 1f : 0f, dt * 0.5f);
        nightF = approach(nightF, nightWindow() ? 1f : 0f, dt * 0.5f);
        if (rainF > 0.25f && !rainSaid) {
            rainSaid = true;
            say("en", "RAIN");
            say("es", "LLUVIA");
            bannerText("RAIN", "LLUVIA");
            talk(0, "CHUVA! LIGA O LIMPADOR, " + game.who().call + "!");
        }
        if (nightF > 0.35f && !nightSaid) {
            nightSaid = true;
            say("en", "NIGHT");
            say("es", "NOCHE");
            bannerText("NIGHT", "NOCHE");
            talk(0, "ANOITECEU! ACENDE AS LUZES!");
        }
        if (nightF > 0.35f && lightsOn && !lightsPaid) {
            lightsPaid = true;
            addCoins(1);
            say("en", "LIGHTS");
            say("es", "LUCES");
        }
        if (rainF > 0.05f) {
            dropAcc += dt * 18f * rainF;
            while (dropAcc >= 1f && drops.size() < 90) {
                drops.add(new float[]{0.04f + 0.94f * rnd.nextFloat(), rnd.nextFloat(), 1 + rnd.nextInt(2)});
                dropAcc -= 1f;
            }
            if (drops.size() >= 90) dropAcc = 0;
        } else if (!drops.isEmpty() && (int) (time * 4) != (int) ((time - dt) * 4)) {
            drops.remove(drops.size() - 1);
        }
        if (drops.size() >= 12) wetSeen = true;
    }

    private void wipers(float dt) {
        boolean moving = false;
        if (wipersOn) {
            bladeX += bladeDir * dt * 1.1f;
            if (bladeX >= 1f) {
                bladeX = 1f;
                bladeDir = -1;
            } else if (bladeX <= 0f) {
                bladeX = 0f;
                bladeDir = 1;
            }
            moving = true;
        } else if (bladeX > 0f) {
            bladeX = Math.max(0f, bladeX - dt * 1.1f);
            moving = true;
        }
        if (moving) {
            Iterator<float[]> it = drops.iterator();
            while (it.hasNext()) if (Math.abs(it.next()[0] - bladeX) < 0.1f) it.remove();
        }
        if (wipersOn && wetSeen && drops.size() <= 2) {
            wetSeen = false;
            addCoins(1);
        }
    }

    /** When the child does nothing, the car keeps out of the way of the cars ahead. */
    private void autoSteer() {
        if (idleTime < IDLE_AFTER || steerCool > 0) return;
        if (!carAhead(lane, 16f)) return;
        int[] order = lane == 1 ? new int[]{0, 2} : new int[]{1, lane == 0 ? 2 : 0};
        for (int l : order) {
            if (!carAhead(l, 24f)) {
                lane = l;
                steerCool = 1f;
                sound(Game.S_WHOOSH);
                return;
            }
        }
    }

    /** A car near the given lane, within the next `range` meters. */
    boolean carAhead(int l, float range) {
        for (Obj c : objs) {
            float rel = c.pos - dist;
            if (c.type == CAR && !c.hit && rel > -3f && rel < range && Math.abs(c.lane - l) < 0.9f) return true;
        }
        return false;
    }

    private void drive(float dt) {
        float cruise = idleTime > IDLE_AFTER ? SPEED_IDLE : SPEED_PLAY;
        if (sirenOn) cruise *= 1.25f;
        float target = brakeHeld ? 0f : cruise;
        for (Obj o : objs) {
            float gap = o.pos - dist;
            if (gap < -1f || gap > 24f) continue;
            float stopGap;
            if (o.type == PUPPY && o.state < 2) stopGap = 5f;
            else if (o.type == CAT && o.state < 3) stopGap = 7f;
            else if (o.type == LIGHT && o.state == 1 && idleTime > IDLE_AFTER) stopGap = 7f;
            else if (o.type == THIEF && o.state >= 1 && o.state < 2) stopGap = 6f;
            else continue;
            target = Math.min(target, Math.max(0f, gap - stopGap) * 0.8f);
        }
        speed = approach(speed, target, (target < speed ? 9f : 4f) * dt);
    }

    private void stages() {
        if (part == 1 && dist >= PART2) {
            part = 2;
            talk(0, "O TEMPO VAI MUDAR, " + game.who().call + "!");
        }
        if (part == 2 && dist >= PART3) {
            part = 3;
            Obj t = new Obj();
            t.type = THIEF;
            t.pos = dist + 45f;
            t.lane = t.targetLane = 1;
            objs.add(t);
            thief = t;
            talk(1, "PEGA LADRÃO!");
            talk(0, "LIGA A SIRENE, " + game.who().call + "!");
            bannerText("PEGA O LADRÃO!", "");
        }
    }

    private void shoo(Obj c) {
        c.moved = true;
        if (Math.abs(c.lane - lanePos) >= 1.2f) return;
        int best = -1;
        float bd = 9f;
        for (int l = 0; l < 3; l++) {
            if (l == lane) continue;
            float d = Math.abs(l - c.lane);
            if (d < bd) {
                bd = d;
                best = l;
            }
        }
        c.targetLane = best;
    }

    private void update(Obj o, float dt) {
        float gap = o.pos - dist;
        switch (o.type) {
            case CAR:
                o.pos += o.speed * dt;
                o.lane += Math.max(-1.6f * dt, Math.min(1.6f * dt, o.targetLane - o.lane));
                if (o.hit) {
                    o.t += dt;
                    break;
                }
                if (hurt <= 0 && gap < 2.2f && gap > -1.2f && Math.abs(o.lane - lanePos) < 0.75f) bump(o);
                else if (gap < -1.2f && !o.passed) {
                    o.passed = true;
                    overtaken++;
                    if (overtaken % 3 == 0) {
                        addCoins(1);
                        talk(1, "ULTRAPASSEI!");
                    }
                }
                break;
            case PUPPY:
                updatePuppy(o, gap, dt);
                break;
            case CAT:
                updateCat(o, gap, dt);
                break;
            case LIGHT:
                updateLight(o, gap, dt);
                break;
            default:
                updateThief(o, gap, dt);
                break;
        }
    }

    private void bump(Obj c) {
        c.hit = true;
        hits++;
        hurt = 1.2f;
        wobble = 0.6f;
        speed *= 0.4f;
        addCoins(-1);
        sound(Game.S_BUMP);
        talk(0, "CUIDADO, " + game.who().call + "!");
        talk(1, "UI!");
    }

    private void updatePuppy(Obj o, float gap, float dt) {
        if (o.state == 0 && gap < 20f) {
            o.state = 1;
            o.speed = o.x < 0 ? 1f : -1f;
            say("en", "DOG");
            say("es", "PERRO");
            bannerText("DOG", "PERRO");
            talk(0, "UM CACHORRINHO PERDIDO!");
        }
        if (o.state == 1) {
            float dir = o.speed;
            o.x += dir * 1.2f * dt;
            if ((dir > 0 && o.x > 3.7f) || (dir < 0 && o.x < -1.7f)) {
                o.state = 2;
                addCoins(2);
                sound(Game.S_HOORAY);
                talk(1, "CACHORRINHO SALVO!");
            }
        }
    }

    private void updateCat(Obj o, float gap, float dt) {
        if (o.state == 0 && gap < 22f && o.t == 0) {
            o.t = 0.001f;
            say("en", "CAT");
            say("es", "GATO");
            bannerText("CAT", "GATO");
            talk(0, "UM GATINHO NA ÁRVORE!");
        }
        if (o.state == 0 && gap < 10f && speed < 1f) {
            o.state = 1;
            o.stopT = 0;
            sound(Game.S_MEOW);
        } else if (o.state == 1) {
            o.stopT += dt;
            ladderT = Math.min(1f, o.stopT / 1.6f);
            if (o.stopT > 3.2f) {
                o.state = 2;
                o.stopT = 0;
            }
        } else if (o.state == 2) {
            o.stopT += dt;
            if (o.stopT > 1.2f) {
                o.state = 3;
                addCoins(2);
                sound(Game.S_HOORAY);
                talk(1, "GATINHO SALVO!");
            }
        }
    }

    private void updateLight(Obj o, float gap, float dt) {
        if (o.state == 0 && gap < 45f) {
            o.state = 1;
            o.t = 0;
            say("en", "RED LIGHT");
            say("es", "LUZ ROJA");
            bannerText("RED LIGHT", "LUZ ROJA");
            talk(0, "SINAL VERMELHO! PARA!");
        } else if (o.state == 1) {
            o.t += dt;
            if (gap > 0.5f && gap < 30f && speed < 0.4f) {
                o.stopT += dt;
                if (!o.rewarded && o.stopT >= 0.6f) {
                    o.rewarded = true;
                    stars++;
                    addCoins(1);
                    sound(Game.S_UNLOCK);
                    talk(1, "UMA ESTRELA!");
                }
                if (o.stopT >= 1.4f) green(o);
            } else if (gap < 0.5f) {
                if (!o.rewarded) talk(0, "OPA! ERA VERMELHO!");
                green(o);
            } else if (o.t > 10f) {
                green(o);
            }
        }
    }

    private void green(Obj o) {
        o.state = 2;
        say("en", "GREEN LIGHT");
        say("es", "LUZ VERDE");
        bannerText("GREEN LIGHT", "LUZ VERDE");
        sound(Game.S_GO);
    }

    private void updateThief(Obj o, float gap, float dt) {
        o.lane += Math.max(-1.6f * dt, Math.min(1.6f * dt, o.targetLane - o.lane));
        if (o.state == 0) {
            chaseT += dt;
            o.pos += (sirenOn ? 8f : 11.5f) * dt;
            o.laneTimer -= dt;
            if (o.laneTimer <= 0) {
                o.targetLane = rnd.nextInt(3);
                o.laneTimer = 1.2f + rnd.nextFloat() * 1.2f;
            }
            if (o.pos - dist > 55f) o.pos = dist + 55f;
            if (o.pos - dist < 3f) o.pos = dist + 3f;
            if (sirenOn && o.pos - dist < 28f && Math.abs(o.lane - lanePos) < 1.6f) pressure += dt;
            else pressure = Math.max(0f, pressure - dt * 0.5f);
            if (pressure >= 4.5f || chaseT > 38f || dist >= END) {
                o.state = 1;
                o.t = 0;
                thiefLine = "TÁ BOM, TÁ BOM!";
                lineT = 3.5f;
                sound(Game.S_BOING);
                talk(0, "PEGAMOS ELE!");
            }
        } else if (o.state == 1) {
            o.t += dt;
            if ((gap < 9f && speed < 0.8f) || o.t > 25f) {
                o.state = 2;
                o.t = 0;
                addCoins(6);
                say("en", "COINS");
                say("es", "MONEDAS");
                talk(1, "VALEU, LADRÃO!");
                bannerText("COINS", "MONEDAS");
            }
        } else if (o.state == 2) {
            o.t += dt;
            if (o.t > 3.5f) {
                o.state = 3;
                finish();
            }
        }
    }

    private static float approach(float v, float target, float step) {
        if (v < target) return Math.min(target, v + step);
        return Math.max(target, v - step);
    }

    /** Small helper for the drawing: deterministic hash for the scenery. */
    int hash(int n) {
        long h = (n * 73856093L) ^ look * 19349663L;
        h ^= h >>> 13;
        h *= 0x5bd1e995L;
        return (int) ((h ^ (h >>> 15)) & 0x7fffffff);
    }
}
