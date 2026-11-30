package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Monster hunt in the city park: small goofy monsters invade and the boy and his companion zap them with a bubble blaster.
 * A tapped monster goes POOF (nobody is hurt): a puff of smoke, a coin and a little star. Big ones need 2 or 3 taps and
 * split into two small ones. A monster that reaches the family steals 1 coin and bounces away giggling. Seven waves cross
 * four park areas. An idle child still finishes: the companion zaps by itself, slowly.
 */
final class MonsterStage extends Stage {
    static final int WAVES = 7, AREAS = 4, COLORS = 5;
    static final int SLIME = 0, FUZZ = 1, BAT = 2, JELLY = 3;
    static final float BOY_X = 24f, COMP_X = 46f, FEET_Y = 152f, REACH_X = 62f;
    static final float IDLE_HELP_AFTER = 5f, HELP_EVERY = 2.2f, SPLASH_R = 30f, SUCK_R = 80f;
    static final String[] EN_COLORS = {"RED", "BLUE", "GREEN", "YELLOW", "PURPLE"};
    static final String[] ES_COLORS = {"ROJO", "AZUL", "VERDE", "AMARILLO", "MORADO"};
    static final String[] EN_NUM = {"ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN"};
    static final String[] ES_NUM = {"UNO", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE"};

    static final class Monster {
        int type, color, hp;
        boolean big;
        float x, y, baseY, vx, t, hitT, r;
        int state; // 0 comes, 1 flees giggling, 2 sucked by the jar
    }

    static final class Puff { float x, y, t; }
    static final class Flyer { float x, y, vx, vy, t; }
    static final class Shot { float x0, y0, x1, y1, t; }
    static final class Splash { float x, y, r, t; }
    static final class Float2 { float x, y, t; String text; int color; }
    static final class Pickup { int kind; float x, y, t, life; } // 0 power star, 1 jar

    final List<Monster> monsters = new ArrayList<>();
    final List<Puff> puffs = new ArrayList<>();
    final List<Flyer> flyers = new ArrayList<>();
    final List<Shot> shots = new ArrayList<>();
    final List<Splash> splashes = new ArrayList<>();
    final List<Float2> floats = new ArrayList<>();
    final List<Pickup> pickups = new ArrayList<>();

    int wave = -1;            // index of the current wave
    int waveTotal, waveSpawned;
    float spawnTimer, pause = 1.6f;
    boolean waveActive;
    int zapped, stolen, helperZaps, taps;
    float lastTap, helpTimer, wobble, scroll, powerT, suckT, suckX, suckY, countT, bannerT, endTimer, hintT;
    int bannerColor = -1, countWave = -1, unlockedColors;
    float progMax;
    int[] seenColor = new int[COLORS];

    MonsterStage(Game game, long seed) {
        super(game, seed);
    }

    @Override
    String title() {
        return "CAÇA MONSTROS!";
    }

    @Override
    int music() {
        return 1;
    }

    @Override
    float progress() {
        if (finished()) return 1f;
        float done = Math.max(0, wave);
        float frac = 0;
        if (waveActive && waveTotal > 0) frac = Math.min(0.95f, Math.max(0, waveSpawned - monsters.size()) / (float) (waveTotal * 1.5f));
        else if (!waveActive && wave >= 0) done = wave + 1;
        float p = Math.min(0.999f, (done + (waveActive ? frac : 0)) / WAVES);
        progMax = Math.max(progMax, p);
        return progMax;
    }

    int area() {
        return Math.max(0, Math.min(AREAS - 1, wave * AREAS / WAVES));
    }

    float speedMul() {
        return 1f + 0.13f * Math.max(0, wave);
    }

    // ---------------------------------------------------------------- input

    @Override
    void onDown(float x, float y) {
        taps++;
        lastTap = time;
        helpTimer = 0;
        for (Pickup p : pickups) {
            if (Math.abs(p.x - x) < 14 && Math.abs(p.y - y) < 14) {
                collect(p);
                pickups.remove(p);
                return;
            }
        }
        shoot(BOY_X + 12, 128, x, y);
        Monster m = nearest(x, y, 14f);
        if (powerT > 0) {
            splash(x, y);
        } else if (m != null) {
            hit(m);
        } else {
            sound(Game.S_WHOOSH);
            Splash s = new Splash();
            s.x = x; s.y = y; s.r = 6; s.t = 0;
            splashes.add(s);
        }
    }

    private Monster nearest(float x, float y, float extra) {
        Monster best = null;
        float bd = 1e9f;
        for (Monster m : monsters) {
            if (m.state != 0) continue;
            float d = (float) Math.hypot(m.x - x, m.y - y);
            if (d < m.r + extra && d < bd) {
                bd = d;
                best = m;
            }
        }
        return best;
    }

    private void shoot(float x0, float y0, float x1, float y1) {
        Shot s = new Shot();
        s.x0 = x0; s.y0 = y0; s.x1 = x1; s.y1 = y1;
        shots.add(s);
    }

    private void splash(float x, float y) {
        Splash s = new Splash();
        s.x = x; s.y = y; s.r = SPLASH_R; s.t = 0;
        splashes.add(s);
        sound(Game.S_WHOOSH);
        List<Monster> in = new ArrayList<>();
        for (Monster m : monsters) if (m.state == 0 && Math.hypot(m.x - x, m.y - y) < SPLASH_R + m.r) in.add(m);
        for (Monster m : in) hit(m);
    }

    private void collect(Pickup p) {
        sound(Game.S_COIN);
        if (p.kind == 0) {
            powerT = 8f;
            say("en", "SUPER SPLASH");
            talk(0, Lines.get("stage.monsters.giant_splash"));
        } else {
            suckT = 1.1f;
            suckX = p.x;
            suckY = p.y;
            sound(Game.S_DASH);
            for (Monster m : monsters) if (m.state == 0 && Math.hypot(m.x - p.x, m.y - p.y) < SUCK_R) m.state = 2;
            talk(1, Lines.get("stage.monsters.slurp"));
        }
        Splash s = new Splash();
        s.x = p.x; s.y = p.y; s.r = 12; s.t = 0;
        splashes.add(s);
    }

    /** One zap on a monster. Returns true if it vanished. */
    boolean hit(Monster m) {
        m.hp--;
        if (m.hp > 0) {
            m.hitT = 0.4f;
            m.x += 6;
            sound(Game.S_STOMP);
            addFloat(m.x, m.y - m.r - 4, "BONK!", 0xFFFFFFFF);
            return false;
        }
        pop(m, true);
        return true;
    }

    private void pop(Monster m, boolean allowSplit) {
        monsters.remove(m);
        zapped++;
        Puff pf = new Puff();
        pf.x = m.x; pf.y = m.y;
        puffs.add(pf);
        Flyer f = new Flyer();
        f.x = m.x; f.y = m.y; f.vx = -40 - rnd.nextFloat() * 20; f.vy = -70 - rnd.nextFloat() * 20;
        flyers.add(f);
        sound(Game.S_BOING);
        addCoins(1);
        addFloat(m.x, m.y - 6, "POOF!", 0xFFFFE14A);
        if (m.big && allowSplit) {
            for (int i = 0; i < 2; i++) {
                Monster c = make(m.type, m.color, false);
                c.x = m.x + (i == 0 ? -7 : 7);
                c.baseY = m.baseY;
                c.y = m.y;
                c.vx *= 1.1f;
                monsters.add(c);
            }
        }
    }

    private void addFloat(float x, float y, String text, int color) {
        Float2 f = new Float2();
        f.x = x; f.y = y; f.text = text; f.color = color;
        floats.add(f);
    }

    // ---------------------------------------------------------------- monsters and waves

    Monster make(int type, int color, boolean big) {
        Monster m = new Monster();
        m.type = type;
        m.color = color;
        m.big = big;
        m.hp = big ? (wave >= 4 ? 3 : 2) : 1;
        m.r = big ? 13f : 8f;
        m.vx = -(19f + rnd.nextFloat() * 6f + (type == BAT ? 5 : 0)) * speedMul() * (big ? 0.85f : 1f) * viewW / 320f;
        m.x = viewW + 16;
        m.baseY = type == BAT ? 66 + rnd.nextFloat() * 44 : FEET_Y - m.r;
        m.y = m.baseY;
        m.t = rnd.nextFloat() * 6f;
        return m;
    }

    /** Adds a monster at a place (the test uses this too). */
    Monster spawn(int type, int color, boolean big, float x) {
        Monster m = make(type, color, big);
        m.x = x;
        monsters.add(m);
        return m;
    }

    private void startWave() {
        wave++;
        waveActive = true;
        waveSpawned = 0;
        waveTotal = 3 + wave;
        spawnTimer = 0.6f;
        if (wave < COLORS) {
            unlockedColors = wave + 1;
        } else {
            unlockedColors = COLORS;
        }
        if (wave == 0) talk(0, Lines.get("stage.monsters.look_little_monsters_in_the"));
        else if (wave == 3) talk(1, Lines.get("stage.monsters.more_monsters"));
        else if (wave == WAVES - 1) talk(0, Lines.get("stage.monsters.the_last_wave"));
    }

    private void spawnOne() {
        int color = waveSpawned == 0 && wave < COLORS ? wave : rnd.nextInt(unlockedColors);
        int type = rnd.nextInt(4);
        boolean big = wave >= 1 && waveSpawned > 0 && rnd.nextFloat() < 0.2f + 0.04f * wave;
        Monster m = make(type, color, big);
        monsters.add(m);
        waveSpawned++;
        sound(Game.S_BOING);
        if (seenColor[color] == 0) {
            seenColor[color] = 1;
            bannerColor = color;
            bannerT = 2.2f;
            say("en", EN_COLORS[color]);
            say("es", ES_COLORS[color]);
        }
    }

    private void waveCleared() {
        waveActive = false;
        countWave = wave;
        countT = 3.2f;
        int n = Math.min(wave + 1, 3);
        StringBuilder en = new StringBuilder(), es = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) { en.append(", "); es.append(", "); }
            en.append(EN_NUM[i]);
            es.append(ES_NUM[i]);
        }
        say("en", en.toString());
        say("es", es.toString());
        sound(Game.S_HOORAY);
        addCoins(1);
        if (wave == WAVES - 1) {
            endTimer = 2.4f;
            talk(0, Lines.get("stage.monsters.we_cleaned_the_park"));
        } else {
            pause = 2.4f;
        }
    }

    // ---------------------------------------------------------------- tick

    @Override
    void tick(float dt) {
        wobble = Math.max(0, wobble - dt);
        powerT = Math.max(0, powerT - dt);
        bannerT = Math.max(0, bannerT - dt);
        countT = Math.max(0, countT - dt);
        float target = area() * viewW;
        scroll += (target - scroll) * Math.min(1f, dt * 1.2f);

        if (wave == WAVES - 1 && !waveActive && wave >= 0 && monsters.isEmpty()) {
            endTimer -= dt;
            if (endTimer <= 0) finish();
        } else if (!waveActive) {
            pause -= dt;
            if (pause <= 0) startWave();
        } else {
            if (waveSpawned < waveTotal) {
                spawnTimer -= dt;
                if (spawnTimer <= 0) {
                    spawnOne();
                    spawnTimer = Math.max(0.55f, 1.5f - 0.1f * wave) * (0.8f + rnd.nextFloat() * 0.4f);
                }
            } else if (monsters.isEmpty()) {
                waveCleared();
            }
            maybePickup(dt);
        }

        updateMonsters(dt);
        helper(dt);
        updateEffects(dt);
        hintT = time - lastTap;
    }

    private float pickupTimer = 6f;

    private void maybePickup(float dt) {
        pickupTimer -= dt;
        if (pickupTimer > 0 || !pickups.isEmpty() || monsters.size() < 2) return;
        pickupTimer = 9f + rnd.nextFloat() * 5f;
        Pickup p = new Pickup();
        p.kind = rnd.nextInt(2);
        p.x = viewW * 0.45f + rnd.nextFloat() * (viewW * 0.45f - 20);
        p.y = 84 + rnd.nextFloat() * 36;
        p.life = 7f;
        pickups.add(p);
    }

    private void updateMonsters(float dt) {
        List<Monster> gone = new ArrayList<>();
        for (Monster m : new ArrayList<>(monsters)) {
            m.t += dt;
            m.hitT = Math.max(0, m.hitT - dt);
            if (m.state == 2) {
                float dx = suckX - m.x, dy = suckY - m.y;
                float d = (float) Math.hypot(dx, dy);
                if (d < 5 || suckT <= 0) {
                    pop(m, false);
                    continue;
                }
                m.x += dx / d * 120 * dt;
                m.y += dy / d * 120 * dt;
                continue;
            }
            if (m.state == 1) {
                m.x += 48 * dt;
                m.y = FEET_Y - m.r - Math.abs((float) Math.sin(m.t * 9)) * 16;
                if (m.x > viewW + 20) gone.add(m);
                continue;
            }
            m.x += m.vx * dt;
            switch (m.type) {
                case BAT: m.y = m.baseY + (float) Math.sin(m.t * 3.2f) * 9; break;
                case JELLY: m.y = FEET_Y - m.r - Math.abs((float) Math.sin(m.t * 4f)) * 14; break;
                case FUZZ: m.y = FEET_Y - m.r - Math.abs((float) Math.sin(m.t * 7f)) * 3; break;
                default: m.y = FEET_Y - m.r;
            }
            if (m.type == BAT && m.baseY < 100) m.baseY += 4 * dt; // bats swoop down to the family
            if (m.x - m.r < REACH_X) steal(m);
        }
        monsters.removeAll(gone);
        suckT = Math.max(0, suckT - dt);
    }

    private void steal(Monster m) {
        m.state = 1;
        m.t = 0;
        stolen++;
        if (game.coins > 0) addCoins(-1);
        wobble = 0.5f;
        sound(Game.S_BUMP);
        addFloat(REACH_X + 8, 110, "-1", 0xFFFF6A5A);
        addFloat(m.x + 8, m.y - 14, "HIHI!", 0xFFFFFFFF);
    }

    /** Idle help: after some seconds without a tap the companion zaps the closest monster, slowly. */
    private void helper(float dt) {
        if (time - lastTap < IDLE_HELP_AFTER) return;
        helpTimer += dt;
        if (helpTimer < HELP_EVERY) return;
        helpTimer = 0;
        Monster best = null;
        for (Monster m : monsters) if (m.state == 0 && (best == null || m.x < best.x)) best = m;
        if (best == null || best.x > viewW - 10) return;
        helperZaps++;
        shoot(COMP_X + 8, 126, best.x, best.y);
        hit(best);
    }

    private void updateEffects(float dt) {
        for (int i = puffs.size() - 1; i >= 0; i--) if ((puffs.get(i).t += dt) > 0.6f) puffs.remove(i);
        for (int i = flyers.size() - 1; i >= 0; i--) {
            Flyer f = flyers.get(i);
            f.t += dt;
            f.x += f.vx * dt;
            f.y += f.vy * dt;
            f.vy += 120 * dt;
            if (f.t > 0.9f) flyers.remove(i);
        }
        for (int i = shots.size() - 1; i >= 0; i--) if ((shots.get(i).t += dt / 0.18f) >= 1f) shots.remove(i);
        for (int i = splashes.size() - 1; i >= 0; i--) if ((splashes.get(i).t += dt) > 0.45f) splashes.remove(i);
        for (int i = floats.size() - 1; i >= 0; i--) {
            Float2 f = floats.get(i);
            f.t += dt;
            f.y -= 14 * dt;
            if (f.t > 0.9f) floats.remove(i);
        }
        for (int i = pickups.size() - 1; i >= 0; i--) {
            Pickup p = pickups.get(i);
            p.t += dt;
            if (p.t > p.life) pickups.remove(i);
        }
    }
}
