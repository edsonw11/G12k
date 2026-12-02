package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/**
 * Draws the chapter map like a console overworld: the chapter backdrop, the winding dirt path with its dots (lit behind
 * the flags, faded ahead), the big numbered level pads (flag on the finished ones, the next one pulsing, the locked ones
 * dimmed), the boy and his companion on the path (walking only while the child holds, idle shows when left alone), the
 * flag raise with its coin burst, and the bottom bar (hold arrows, ENTRAR). Only Pix shapes and Renderer sprites, so the
 * 32 bit look applies to everything.
 */
final class MapView {
    private static final int GOLD = 0xFFFFD23A, GREEN = 0xFF3CB44B, BLUE = 0xFF3D7BE0, ORANGE = 0xFFFF8A3A;
    private static final int PAD_DONE = 0xFF6FD06A, PAD_NEXT = 0xFFFFF1A8, PAD_LOCKED = 0xFF9AA0AE, PAD_EDGE = 0xFF8A6A3A;
    private final float[] q = new float[2], q2 = new float[2];
    /** The way the marker faces (+1 right, -1 left), kept while it stands still. */
    private int face = 1;

    void draw(Canvas c, Pix px, Game g) {
        MapState m = g.map;
        if (m == null) return;
        MapLayout l = g.mapLayout();
        Chapter ch = g.chapter != null && g.chapter.number == m.chapter ? g.chapter : Chapter.of(m.chapter);
        MapArt.backdrop(c, px, ch, l, m.time);
        path(c, px, l, m, ch);
        for (int i = 0; i < m.size(); i++) pad(c, px, l, m, i);
        for (int i = 0; i < m.size(); i++) if (m.flagged(i)) flag(c, px, l, m, i);
        secrets(c, px, l, m);
        puffs(c, px, l, m);
        marker(c, px, l, m, g);
        burst(c, px, l, m);
        top(c, px, l, m, g);
        if (g.mode == Game.Mode.MAP) bottom(c, px, l, m);
        if (g.mode == Game.Mode.END) confetti(c, px, g.viewW, m.time);
    }

    // ------------------------------------------------------------------ path and pads

    private void path(Canvas c, Pix px, MapLayout l, MapState m, Chapter ch) {
        MapArt.Theme th = MapArt.theme(ch.number);
        int n = m.size();
        for (int k = 0; k < n - 1; k++) {
            float lit = litPart(m, k);
            boolean ahead = k >= m.frontier();
            for (float f = 0; f <= 1.001f; f += 0.05f) { // the dirt road
                l.point(k + f, q);
                px.circle(c, q[0], q[1] + 1, 5.5f, ahead ? MapArt.alpha(th.pathEdge, 110) : th.pathEdge);
                px.circle(c, q[0], q[1], 4.5f, ahead ? MapArt.alpha(th.path, 120) : th.path);
            }
            for (float f = 0.2f; f < 0.85f; f += 0.2f) { // the dots
                l.point(k + f, q);
                int dot = f <= lit ? GOLD : ahead ? 0x66FFFFFF : 0xCCFFFFFF;
                px.rect(c, q[0] - 1, q[1] - 1, 2, 2, dot);
            }
        }
    }

    /** How much of the path after pad k shines (0..1): behind a flag it is lit, the new flag lights it up bit by bit. */
    private static float litPart(MapState m, int k) {
        if (!m.flagged(k)) return -1;
        if (m.flagNode == k && m.flagFresh) return Math.min(1f, Math.max(0, (m.flagTime - 0.8f) / 0.8f));
        return 1;
    }

    private void pad(Canvas c, Pix px, MapLayout l, MapState m, int i) {
        float x = l.padX(i), y = l.padY(i);
        if (m.shakeNode == i && m.shakeTime > 0) x += (float) Math.sin(m.shakeTime * 60) * 2;
        boolean next = i == m.next(), done = m.flagged(i);
        float r = MapLayout.PAD_R + (next ? (float) Math.abs(Math.sin(m.time * 3.5f)) * 1.8f : 0);
        int fill = done ? PAD_DONE : next ? PAD_NEXT : PAD_LOCKED;
        px.oval(c, x, y + 5, r + 2, 4, 0x55000000); // shadow
        px.ball(c, x, y + 2, r, PAD_EDGE); // the side of the pad
        px.ball(c, x, y, r, fill);
        px.circle(c, x, y, r - 3, done ? 0xFF8FE08A : next ? 0xFFFFFBDD : 0xFFB4B9C4);
        if (next) {
            float ring = (m.time * 1.2f) % 1f; // a ring that grows out of the next pad
            px.line(c, x - r - 2 - ring * 5, y, x - r - ring * 5 + 1, y, 1.5f, MapArt.alpha(0xFFFFFF, (int) (220 * (1 - ring))));
            px.line(c, x + r + ring * 5 - 1, y, x + r + 2 + ring * 5, y, 1.5f, MapArt.alpha(0xFFFFFF, (int) (220 * (1 - ring))));
        }
        MapArt.icon(c, px, m.node(i), x, y, done ? 0xFF8FE08A : next ? 0xFFFFFBDD : 0xFFB4B9C4);
        if (!done && !next) px.circle(c, x, y, r, 0x8830344A); // locked: dimmed
        // the number
        px.ball(c, x - r + 2, y - r + 3, 4.5f, done ? GREEN : next ? ORANGE : 0xFF6E7486);
        px.text(c, String.valueOf(i + 1), x - r + 2.5f, y - r - 0.5f, 1, Pix.WHITE);
    }

    /** The flag on a finished pad; the new one rises out of the pad with a wave. */
    private void flag(Canvas c, Pix px, MapLayout l, MapState m, int i) {
        float x = l.padX(i) + 7, y = l.padY(i) - 2;
        float up = 1;
        if (m.flagNode == i && m.flagFresh) up = Math.min(1f, m.flagTime / 0.6f);
        if (up <= 0) return;
        float h = 20 * up, top = y - h;
        px.line(c, x, y, x, top, 1.5f, Pix.OUTLINE);
        px.circle(c, x, top, 1.5f, GOLD);
        float wave = (float) Math.sin(m.time * 6 + i) * 1.5f;
        int cloth = m.chapter % 2 == 0 ? 0xFFE04A3A : 0xFFFF5A5A;
        px.poly(c, Pix.OUTLINE, x, top + 1, x + 11, top + 4 + wave, x, top + 8);
        px.poly(c, cloth, x + 0.5f, top + 2, x + 9.5f, top + 4.4f + wave, x + 0.5f, top + 7);
        px.rect(c, x + 2, top + 4, 2, 1, Pix.WHITE);
    }

    /** The coins that fly out of the pad when its flag goes up, and the sparkles. */
    private void burst(Canvas c, Pix px, MapLayout l, MapState m) {
        if (!m.celebrating()) return;
        float t = m.flagTime - 0.5f;
        if (t < 0) return;
        float x = l.padX(m.flagNode), y = l.padY(m.flagNode);
        for (int k = 0; k < 8; k++) {
            double a = -Math.PI / 2 + (k - 3.5) * 0.32;
            float sp = 55 + (k % 3) * 12;
            float bx = x + (float) Math.cos(a) * sp * t, by = y + (float) Math.sin(a) * sp * t + 90 * t * t;
            if (t < 1.1f) px.sprite(c, px.coin, bx - 4, by - 4, 1);
        }
        if (t < 0.9f) px.sparkle(c, x, y - 6, Math.min(1f, t / 0.9f));
        px.text(c, "+" + Game.NODE_COINS, x, y - 34 - t * 10, 1, GOLD);
        if (m.flagFresh && t < 1.2f) px.text(c, "MUITO BEM!", x, y - 46 - t * 6, 1, Pix.WHITE);
    }

    /** The secret doors: a dotted branch from the run node, the door popping out, its star, and the coin burst after it was played. */
    private void secrets(Canvas c, Pix px, MapLayout l, MapState m) {
        for (SecretPad p : m.secrets) {
            float x = l.secretX(p.anchor), y = l.secretY(p.anchor);
            float k = Math.min(1f, p.reveal / SecretPad.REVEAL_TIME);
            if (k <= 0f) continue;
            float ax = l.padX(p.anchor), ay = l.padY(p.anchor);
            float dir = y > ay ? 1 : -1;
            float sy = ay + dir * (MapLayout.PAD_R + 2), ey = dir > 0 ? y - 14 : y + 10;
            for (int d = 1; d <= 3; d++) { // the little trail from the node to the door
                float f = d / 4f * k;
                px.rect(c, ax + (x - ax) * f - 1, sy + (ey - sy) * f - 1, 2, 2, 0xCCFFFFFF);
            }
            MapArt.secretDoor(c, px, x, y + 8, m.time, k, p.opened);
            if (p.revealing()) px.sparkle(c, x, y - 4, k);
            if (m.secretNode == p.anchor && m.secretTime < MapState.FLAG_TIME) secretBurst(c, px, m, x, y);
        }
    }

    private void secretBurst(Canvas c, Pix px, MapState m, float x, float y) {
        float t = m.secretTime;
        for (int k = 0; k < 8; k++) {
            double a = -Math.PI / 2 + (k - 3.5) * 0.4;
            float sp = 50 + (k % 3) * 12;
            if (t < 1.2f) px.sprite(c, px.coin, x + (float) Math.cos(a) * sp * t - 4, y + (float) Math.sin(a) * sp * t + 80 * t * t - 4, 1);
        }
        px.text(c, "+" + SecretPad.COINS, x, y - 34 - t * 8, 1, GOLD);
        if (m.secretFresh && t < 1.4f) px.text(c, Lines.get("stage.city.star"), x, y - 46 - t * 5, 1, Pix.WHITE);
    }

    // ------------------------------------------------------------------ the boy and his companion

    private void puffs(Canvas c, Pix px, MapLayout l, MapState m) {
        for (float[] p : m.walker.puffs) {
            l.point(p[0], q);
            float k = p[1] / MapWalker.PUFF_LIFE;
            px.circle(c, q[0] - 6 * face - k * 4 * face, q[1] + 1 - k * 3, 1.5f + k * 2.5f, MapArt.alpha(0xFFFFFF, (int) (170 * (1 - k))));
        }
    }

    private void marker(Canvas c, Pix px, MapLayout l, MapState m, Game g) {
        MapWalker wk = m.walker;
        l.point(wk.pos, q);
        if (wk.moving) face = wk.dir * l.headingX(wk.pos);
        boolean walking = wk.moving;
        int step = (int) (wk.walkTime * 8) % 2;
        float hop = walking ? (float) Math.abs(Math.sin(wk.walkTime * Math.PI * 4)) * 3 : 0;
        float fy = q[1] + 3;
        int who = Math.max(0, Math.min(px.comp.length - 1, g.companion));
        Bitmap[] cs = px.comp[who];
        Bitmap compB = walking ? cs[step] : cs[0], kidB = walking ? (step == 0 ? px.kid0 : px.kid1) : px.kid0;
        actor(c, px, compB, cs[2], q[0] - 7 * face, fy, hop, m.idle.anim[MapIdle.COMPANION], m.idle.progress(MapIdle.COMPANION), m.time);
        actor(c, px, kidB, px.kidJump, q[0] + 7 * face, fy, walking ? (float) Math.abs(Math.sin(wk.walkTime * Math.PI * 4 + 1)) * 3 : 0,
                m.idle.anim[MapIdle.BOY], m.idle.progress(MapIdle.BOY), m.time);
    }

    /**
     * One actor: the plain pose, or an idle show made from the same sprites with squash, stretch, spins and flips (the
     * canvas transform keeps the 32 bit twins).
     */
    private void actor(Canvas c, Pix px, Bitmap b, Bitmap jump, float x, float feet, float hop, IdleAnim a, float t, float time) {
        float lift = hop, rot = 0, sx = 1, sy = 1;
        int flip = face;
        Bitmap s = b;
        if (a != null) {
            float arc = (float) Math.sin(Math.PI * t);
            switch (a) {
                case SOMERSAULT: lift = arc * 18; rot = 360 * smooth(t); s = jump; break;
                case SPIN_JUMP: lift = arc * 14; sx = (float) Math.cos(t * Math.PI * 4); s = jump; break;
                case DANCE: {
                    float beat = (float) Math.sin(t * Math.PI * 8);
                    rot = beat * 12;
                    lift = Math.abs(beat) * 3;
                    if (t > 0.5f) flip = -face;
                    break;
                }
                case WAVE: rot = (float) Math.sin(t * Math.PI * 6) * 4; break;
                case STRETCH: sy = 1 + 0.18f * arc; sx = 1 - 0.1f * arc; break;
                case LOOK_AROUND: flip = ((int) (t * 4)) % 2 == 1 ? -face : face; break;
                case FOOT_TAP: lift = ((int) (time * 7)) % 2 == 0 ? 1 : 0; sy = 1 - 0.04f * lift; break;
                case YAWN: sy = 1 + 0.1f * arc; sx = 1 + 0.04f * arc; break;
                default: break;
            }
        }
        int w = s.getWidth(), h = s.getHeight();
        if (Math.abs(sx) < 0.08f) sx = sx < 0 ? -0.08f : 0.08f; // never a zero width
        px.oval(c, x, feet + 1, 6 - Math.min(4, lift * 0.2f), 1.6f, 0x44000000); // the shadow stays on the ground
        c.save();
        c.translate(x, feet - lift);
        c.scale(flip * sx, sy); // squash and stretch from the feet
        if (rot != 0) {
            c.translate(0, -h / 2f);
            c.rotate(rot);
            c.translate(0, h / 2f);
        }
        px.sprite(c, s, -w / 2f, -h, 1);
        c.restore();
        if (a == IdleAnim.WAVE) { // a waving hand over the head
            float hx = x + face * 6 + (float) Math.sin(t * Math.PI * 8) * 2, hy = feet - h - 2;
            px.line(c, x + face * 3, feet - h + 8, hx, hy + 2, 1.5f, 0xFFF6CCA6);
            px.ball(c, hx, hy, 2, 0xFFF6CCA6);
        }
        if (a == IdleAnim.YAWN) px.text(c, t < 0.5f ? "Z" : "ZZ", x + face * 8, feet - h - 6 - t * 8, 1, 0xFFE8F0FF);
        if (a == IdleAnim.FOOT_TAP && lift == 0) px.rect(c, x + face * 4, feet, 2, 1, 0xCCFFFFFF);
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    // ------------------------------------------------------------------ HUD

    private void top(Canvas c, Pix px, MapLayout l, MapState m, Game g) {
        float x0 = g.safeL + 4;
        px.roundBox(c, x0, 4, 38, 14, 4, ORANGE);
        px.text(c, "FASE " + m.chapter, x0 + 19, 7.5f, 1, Pix.WHITE);
        px.sprite(c, px.coin, x0 + 43, 7, 1);
        String coins = "x" + g.coins;
        px.text(c, coins, x0 + 53 + Pix.textWidth(coins, 1) / 2f, 7.5f, 1, Pix.WHITE);
        int at = m.walker.pad() >= 0 ? m.walker.pad() : m.next();
        if (at < 0) at = m.size() - 1;
        Node n = m.node(at);
        float leftEnd = x0 + 60 + Pix.textWidth(coins, 1), rightEnd = l.w - g.safeR - 52;
        String name = (at + 1) + " " + n.label;
        if (Pix.textWidth(name, 1) > rightEnd - leftEnd - 12) name = (at + 1) + " " + shortName(n);
        float bw = Pix.textWidth(name, 1) + 12, cx = Math.max(leftEnd + bw / 2f, Math.min(rightEnd - bw / 2f, l.w / 2f));
        if (bw <= rightEnd - leftEnd + 2) {
            px.roundBox(c, cx - bw / 2f, 4, bw, 14, 4, 0xE627304A);
            px.text(c, name, cx, 7.5f, 1, m.flagged(at) ? 0xFFB8F0A8 : GOLD);
        }
    }

    private static String shortName(Node n) {
        return n.kind == NodeKind.ADVENTURE ? "AVENTURA" : n.label;
    }

    private void bottom(Canvas c, Pix px, MapLayout l, MapState m) {
        MapWalker wk = m.walker;
        boolean canBack = wk.pos > 0.001f, canOn = wk.pos < wk.max - 0.001f;
        float pulse = (float) Math.abs(Math.sin(m.time * 4));
        arrow(c, px, l.backRect(), -1, canBack, wk.pressed && wk.dir < 0 && wk.moving, 0);
        arrow(c, px, l.forwardRect(), 1, canOn, wk.pressed && wk.dir > 0 && wk.moving, canOn && m.enterable() < 0 ? pulse : 0);
        int e = m.enterable();
        if (e >= 0) {
            float[] r = l.enterRect();
            float grow = e == m.next() ? pulse * 2 : 0;
            px.roundBox(c, r[0] - grow, r[1] - grow, r[2] + grow * 2, r[3] + grow * 2, 6, GREEN);
            px.rect(c, r[0] + 4, r[1] + r[3] - 4, r[2] - 8, 2, 0xFF2A8A3A);
            ExitView.triangle(c, px, r[0] + 14, r[1] + r[3] / 2f, 0.6f);
            px.text(c, "ENTRAR", r[0] + r[2] / 2f + 6, r[1] + r[3] / 2f - 7, 2, Pix.WHITE);
        }
        hand(c, px, l, m);
    }

    /** A big rounded button with a fat arrow; it sinks a little while held. */
    private void arrow(Canvas c, Pix px, float[] r, int way, boolean on, boolean held, float pulse) {
        float sink = held ? 2 : 0, grow = pulse * 1.5f;
        int col = on ? (way > 0 ? BLUE : 0xFF8A6AD0) : 0xFF8A8F9C;
        px.roundBox(c, r[0] - grow, r[1] + sink - grow, r[2] + grow * 2, r[3] - sink + grow * 2, 7, col);
        float cx = r[0] + r[2] / 2f, cy = r[1] + r[3] / 2f + sink / 2f;
        int fill = on ? Pix.WHITE : 0xFFC4C8D0;
        px.poly(c, Pix.OUTLINE, cx - way * 11, cy - 4.5f, cx + way, cy - 4.5f, cx + way, cy - 11, cx + way * 13, cy, cx + way, cy + 11,
                cx + way, cy + 4.5f, cx - way * 11, cy + 4.5f);
        px.poly(c, fill, cx - way * 10, cy - 3.5f, cx + way * 2, cy - 3.5f, cx + way * 2, cy - 9, cx + way * 11.5f, cy, cx + way * 2, cy + 9,
                cx + way * 2, cy + 3.5f, cx - way * 10, cy + 3.5f);
    }

    /** The hint hand: after a tap on a pad, or when the child waits a while (it shows ENTRAR or the arrow to hold). */
    private void hand(Canvas c, Pix px, MapLayout l, MapState m) {
        int at;
        if (m.hintTime > 0) at = m.hintAt;
        else if (m.idle.still > 4f && !m.celebrating()) at = m.enterable() == m.next() && m.next() >= 0 ? 0 : m.walker.pos < m.walker.max ? 1 : 9;
        else return;
        float[] r = at == 0 ? l.enterRect() : at > 0 ? l.forwardRect() : at < 0 ? l.backRect() : null;
        if (r == null || (at == 0 && m.enterable() < 0)) return;
        float wig = (float) Math.sin(m.time * 8) * 2;
        px.hand(c, r[0] + r[2] / 2f, r[1] + r[3] / 2f + 4 + wig);
    }

    private void confetti(Canvas c, Pix px, int w, float t) {
        int[] cols = {0xFFFF5A5A, GOLD, 0xFF4FC3F7, 0xFF7ED957, 0xFFC27BFF};
        for (int i = 0; i < 40; i++) {
            float x = (i * 47 + 11) % w + (float) Math.sin(t * 2 + i) * 6;
            float y = ((t * (40 + i % 5 * 9) + i * 23) % (Game.H + 10)) - 5;
            px.rect(c, x, y, 3, 2, cols[i % cols.length]);
        }
    }
}
