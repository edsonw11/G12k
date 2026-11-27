package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Particles: sparkles, dust, floating text, confetti, flying planks and junk (kinds Game.P_*). Drawn by the renderer. */
final class Fx {
    static final class Particle {
        int kind, color;
        float x, y, vx, vy, life, max;
        String text;
    }

    final List<Particle> list = new ArrayList<>();
    private final Random rnd;

    Fx(Random rnd) {
        this.rnd = rnd;
    }

    Particle particle(int kind, float px, float py, float vx, float vy, float life, int color) {
        Particle p = new Particle();
        p.kind = kind;
        p.x = px;
        p.y = py;
        p.vx = vx;
        p.vy = vy;
        p.life = life;
        p.max = life;
        p.color = color;
        list.add(p);
        return p;
    }

    void sparkle(float px, float py, float spread) {
        particle(Game.P_SPARKLE, px, py, rnd.nextFloat() * spread - spread / 2, -rnd.nextFloat() * spread * 0.8f - 10, 0.5f, 0);
    }

    void dust(float px, float py, int n) {
        for (int i = 0; i < n; i++) particle(Game.P_DUST, px, py - 2, -20 - rnd.nextFloat() * 30, -rnd.nextFloat() * 15, 0.35f, 0);
    }

    /** Floating text, never over the HUD. */
    void text(float px, float py, String s) {
        particle(Game.P_TEXT, px, Math.max(40, py), 0, -25, 0.9f, 0).text = s;
    }

    void confetti(float left, float width, int n) {
        for (int i = 0; i < n; i++) {
            particle(Game.P_CONFETTI, left + rnd.nextFloat() * width, -5 - rnd.nextFloat() * 30,
                    rnd.nextFloat() * 30 - 15, 30 + rnd.nextFloat() * 30, 4f, rnd.nextInt(5));
        }
    }

    void clear() {
        list.clear();
    }

    void update(float dt) {
        for (int i = list.size() - 1; i >= 0; i--) {
            Particle p = list.get(i);
            p.life -= dt;
            if (p.life <= 0) {
                list.remove(i);
                continue;
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.kind == Game.P_LOST_COIN || p.kind == Game.P_SPARKLE || p.kind == Game.P_PLANK) p.vy += 300 * dt;
        }
    }
}
