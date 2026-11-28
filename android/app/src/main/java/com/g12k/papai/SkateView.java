package com.g12k.papai;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;

/**
 * Draws Pedro's skate ride: the glowing pickup, the street props (hydrants, trash cans, cones, the barking dog, fences,
 * benches, ramps), the glowing targets with their harmless tags, Pedro on the board with the boy and Beatriz running behind,
 * the counter "ALVOS 3 DE 6" and the cheering banner. The rules are in SkateRide.
 */
final class SkateView {
    private static final int GOLD = 0xFFFFD23A, GLOW = 0xFFFFE066;
    /** The sprite of Pedro on the board has one blank row under the wheels. */
    private static final int WHEEL_ROW = 32;

    private final Bitmap[] pedro = new Bitmap[3], dog = new Bitmap[2], pigeons = new Bitmap[2], fly = new Bitmap[2], neighbor = new Bitmap[3];
    private final Bitmap board, hydrant, trash, cone, fence, bench, ramp, mailbox, statue, sticker, balloon, splash, chalk;

    SkateView(Resources res) {
        pedro[0] = Renderer.load(res, R.drawable.pedro_skate_0);
        pedro[1] = Renderer.load(res, R.drawable.pedro_skate_1);
        pedro[2] = Renderer.load(res, R.drawable.pedro_skate_2);
        dog[0] = Renderer.load(res, R.drawable.sk_dog_0);
        dog[1] = Renderer.load(res, R.drawable.sk_dog_1);
        pigeons[0] = Renderer.load(res, R.drawable.sk_pigeons_0);
        pigeons[1] = Renderer.load(res, R.drawable.sk_pigeons_1);
        fly[0] = Renderer.load(res, R.drawable.sk_pigeon_fly_0);
        fly[1] = Renderer.load(res, R.drawable.sk_pigeon_fly_1);
        neighbor[0] = Renderer.load(res, R.drawable.sk_neighbor_0);
        neighbor[1] = Renderer.load(res, R.drawable.sk_neighbor_1);
        neighbor[2] = Renderer.load(res, R.drawable.sk_neighbor_2);
        board = Renderer.load(res, R.drawable.sk_board);
        hydrant = Renderer.load(res, R.drawable.sk_hydrant);
        trash = Renderer.load(res, R.drawable.sk_trash);
        cone = Renderer.load(res, R.drawable.sk_cone);
        fence = Renderer.load(res, R.drawable.sk_fence);
        bench = Renderer.load(res, R.drawable.sk_bench);
        ramp = Renderer.load(res, R.drawable.sk_ramp);
        mailbox = Renderer.load(res, R.drawable.sk_mailbox);
        statue = Renderer.load(res, R.drawable.sk_statue);
        sticker = Renderer.load(res, R.drawable.sk_sticker);
        balloon = Renderer.load(res, R.drawable.sk_balloon);
        splash = Renderer.load(res, R.drawable.sk_splash);
        chalk = Renderer.load(res, R.drawable.sk_chalk);
    }

    // ------------------------------------------------------------------ the street

    /** The pickup and the whole course, behind the trio. cam is the left edge of the screen in the world. */
    void world(Pix px, Canvas c, Game g, float cam) {
        SkateRide s = g.skate;
        if (s.pickupOn) pickup(px, c, g, s.pickupX - cam);
        if (s.phase == SkateRide.Phase.IDLE) return;
        for (SkateRide.Item it : s.items) {
            float sx = it.x - cam;
            if (sx > g.viewW + 10 || sx + it.w < -10) continue;
            switch (it.kind) {
                case SkateRide.OBSTACLE: obstacle(px, c, g, it, sx); break;
                case SkateRide.RAIL: rail(px, c, g, it, sx); break;
                case SkateRide.RAMP: px.sprite(c, ramp, sx, Game.GROUND - ramp.getHeight(), 1); break;
                default: target(px, c, g, it, sx, cam); break;
            }
        }
    }

    private void glow(Pix px, Canvas c, float cx, float cy, float r) {
        px.circle(c, cx, cy, r + 5, 0x22FFE066);
        px.circle(c, cx, cy, r, 0x44FFE066);
        px.circle(c, cx, cy, r * 0.6f, 0x44FFF3B0);
    }

    private void pickup(Pix px, Canvas c, Game g, float sx) {
        if (sx < -30 || sx > g.viewW + 30) return;
        float bob = (float) Math.sin(g.time * 5) * 2;
        float pulse = (float) Math.abs(Math.sin(g.time * 4)) * 4;
        glow(px, c, sx, Game.GROUND - 10, 15 + pulse);
        px.sprite(c, board, sx - board.getWidth() / 2f, Game.GROUND - 13 + bob, 1);
        px.sparkle(c, sx, Game.GROUND - 10, (g.time * 0.9f) % 1f);
        float ay = Game.GROUND - 40 + bob; // a golden arrow pointing down at it
        px.poly(c, Pix.OUTLINE, sx - 7, ay - 2, sx + 7, ay - 2, sx, ay + 10);
        px.poly(c, GOLD, sx - 5, ay, sx + 5, ay, sx, ay + 7);
    }

    private void obstacle(Pix px, Canvas c, Game g, SkateRide.Item it, float sx) {
        switch (it.sub) {
            case SkateRide.HYDRANT: px.sprite(c, hydrant, sx, Game.GROUND - hydrant.getHeight(), 1); break;
            case SkateRide.TRASH: px.sprite(c, trash, sx, Game.GROUND - trash.getHeight(), 1); break;
            case SkateRide.CONE: px.sprite(c, cone, sx, Game.GROUND - cone.getHeight(), 1); break;
            default: { // the dog barks when the trio comes close
                boolean bark = it.seen && !it.done && ((int) (g.time * 7)) % 2 == 0;
                px.sprite(c, dog[bark ? 1 : 0], sx, Game.GROUND - dog[0].getHeight(), 1);
                break;
            }
        }
    }

    private void rail(Pix px, Canvas c, Game g, SkateRide.Item it, float sx) {
        Bitmap b = it.sub == SkateRide.FENCE ? fence : bench;
        px.sprite(c, b, sx, Game.GROUND - b.getHeight(), 1);
        if (!it.done && g.skate.grind != it) { // a golden twinkle marks where to start the grind
            float pulse = (float) Math.abs(Math.sin(g.time * 6)) * 2;
            px.circle(c, sx + 3, Game.GROUND - it.h - 4, 2 + pulse, 0xBBFFE066);
        }
    }

    // ------------------------------------------------------------------ the targets and their tags

    private void target(Pix px, Canvas c, Game g, SkateRide.Item it, float sx, float cam) {
        float cx = sx + it.w / 2f;
        float t = it.t;
        boolean fresh = !it.done && t < 0;
        if (fresh) { // glowing: it asks to be tagged
            float pulse = (float) Math.abs(Math.sin(g.time * 5)) * 3;
            glow(px, c, cx, Game.GROUND - it.h / 2f, it.h / 2f + 6 + pulse);
            for (int i = 0; i < 3; i++) {
                double a = g.time * 3 + i * 2.1;
                px.sprite(c, px.star, cx + (float) Math.cos(a) * (it.w / 2f + 6) - 3, Game.GROUND - it.h / 2f + (float) Math.sin(a) * (it.h / 3f) - 3, 1);
            }
        }
        float top = Game.GROUND - it.h;
        switch (it.sub) {
            case SkateRide.MAILBOX:
                px.sprite(c, mailbox, sx, top, 1);
                if (t >= 0.3f) px.sprite(c, sticker, sx + 3, top + 3, 1); // the funny sticker on the box
                break;
            case SkateRide.STATUE:
                px.sprite(c, statue, sx, top, 1);
                if (t >= 0.3f) px.sprite(c, chalk, sx + 3, top + 7, 1); // a chalk smile on the stone face
                break;
            case SkateRide.NEIGHBOR: {
                int frame = t >= 0.3f ? 2 : ((int) (g.time * 1.5f)) % 2;
                px.sprite(c, neighbor[frame], sx, top, 1);
                if (t < 0) { // snoring
                    float up = (g.time * 12) % 12;
                    px.text(c, "Z", sx + 22, top - 2 - up, 1, Pix.WHITE);
                } else if (t >= 0.3f && t < 1.8f) {
                    px.sprite(c, splash, sx + 2, top + 4, 1);
                    for (int i = 0; i < 4; i++) px.circle(c, sx + 4 + i * 5, top + 2 + (t - 0.3f) * 14 + (i % 2) * 3, 1.2f, 0xFF78C8FF);
                }
                break;
            }
            default: { // the pigeons
                if (t < 0.3f) {
                    px.sprite(c, pigeons[((int) (g.time * 2)) % 2], sx, Game.GROUND - pigeons[0].getHeight(), 1);
                } else if (t < 2.6f) { // they flap away
                    for (int i = 0; i < 3; i++) {
                        float k = t - 0.3f;
                        px.sprite(c, fly[((int) (g.time * 10) + i) % 2], sx + i * 9 + k * (30 + i * 8), Game.GROUND - 12 - k * (36 + i * 10), 1);
                    }
                }
                break;
            }
        }
        if (t >= 0 && t < 0.3f) projectile(px, c, g, it, cx, top, t / 0.3f, cam);
    }

    /** The thing Pedro throws flies from the board to the target. */
    private void projectile(Pix px, Canvas c, Game g, SkateRide.Item it, float cx, float top, float k, float cam) {
        float x0 = g.x + 6 - cam, y0 = Game.GROUND - 22 - g.skate.h;
        float x = x0 + (cx - x0) * k, y = y0 + (top + it.h * 0.4f - y0) * k - (float) Math.sin(k * Math.PI) * 14;
        switch (SkateRide.tagOf(it.sub)) {
            case SkateRide.STICKER: px.sprite(c, sticker, x - 5, y - 5, 1); break;
            case SkateRide.CHALK: px.ball(c, x, y, 1.5f, Pix.WHITE); break;
            case SkateRide.SPLASH: px.ball(c, x, y, 3f, 0xFF78C8FF); break;
            default: px.sprite(c, balloon, x - 6, y - 9, 1); break;
        }
    }

    // ------------------------------------------------------------------ the trio

    /** Pedro on the board (or off it after a hit) with the boy and Beatriz running right behind. */
    void rider(Pix px, Canvas c, Game g, float cam) {
        SkateRide s = g.skate;
        float rx = g.x + 6 - cam;
        float ground = Game.GROUND;
        float h = s.h;
        px.oval(c, rx, ground + 2, Math.max(3, 13 - h / 6), 2, 0x55000000);
        for (int i = 0; i < 3; i++) { // the wind
            float len = 10 + i * 4;
            float wx = rx - 30 - ((g.time * (150 + i * 40) + i * 37) % 60);
            px.rect(c, wx, ground - 8 - i * 9, len, 1, 0x66FFFFFF);
        }
        int f = ((int) (g.time * 14)) % 2;
        float hop = Math.max(0, h * 0.55f);
        float kx = rx - 31;
        px.sprite(c, f == 0 ? px.kid0 : px.kid1, kx, ground - 20 - hop, 1);
        if (g.trio()) px.sprite(c, px.comp[Game.C_BIA][f], kx - 15, ground - 24 - hop * 0.8f, 1);
        boolean blink = s.invuln > 0 && s.wobble <= 0 && ((int) (g.time * 12)) % 2 == 0;
        if (blink) px.bmp.setAlpha(120);
        if (s.wobble > 0) { // off the board for a moment: Pedro runs and the board rolls ahead
            float k = 1f - s.wobble / SkateRide.WOBBLE_TIME;
            px.sprite(c, px.comp[Game.C_PEDRO][f], rx - 6, ground - 24, 1);
            px.sprite(c, board, rx + 12 + k * 46, ground - 8, 1);
            for (int i = 0; i < 3; i++) {
                double a = g.time * 8 + i * 2.1;
                px.sprite(c, px.star, rx + 6 + (float) Math.cos(a) * 9 - 3, ground - 30 + (float) Math.sin(a) * 3 - 3, 1);
            }
        } else {
            int frame = h > 2 && s.grind == null ? 2 : s.grind != null ? 1 : ((int) (g.time * 9)) % 2;
            px.sprite(c, pedro[frame], rx - 13, ground - h - WHEEL_ROW, 1);
        }
        if (blink) px.bmp.setAlpha(255);
        int hint = s.hint();
        if (hint != 0) { // the pointing hand: tap now
            float pulse = (float) Math.abs(Math.sin(g.time * 6)) * 3;
            px.hand(c, rx + 24, ground - 62 + pulse);
        }
    }

    /** After the ride Pedro carries the board under his arm: dx is his left edge, feet the ground under him. */
    void carried(Pix px, Canvas c, float dx, float feet) {
        c.save();
        c.rotate(-70, dx + 10, feet - 11);
        px.sprite(c, board, dx - 1, feet - 15, 1);
        c.restore();
    }

    // ------------------------------------------------------------------ the HUD

    /** The counter "ALVOS 3 DE 6" with the time bar, and the cheering banner. */
    void hud(Pix px, Canvas c, Game g) {
        SkateRide s = g.skate;
        if (s.phase == SkateRide.Phase.IDLE) return;
        String count = "ALVOS " + s.tagged + " DE " + SkateRide.TARGETS;
        float mid = (g.viewW - 30) / 2f;
        if (s.phase == SkateRide.Phase.RIDING) {
            float l = 4 + g.safeL;
            float w = Pix.textWidth(count, 1) + 8;
            px.roundBox(c, l, 17, w, 11, 3, 0xFF27304A);
            px.text(c, count, l + w / 2f, 20, 1, s.tagged >= SkateRide.TARGETS ? GOLD : Pix.WHITE);
            px.rect(c, l, 30, w, 3, Pix.OUTLINE);
            px.rect(c, l + 1, 31, (w - 2) * Math.max(0, 1f - s.rideTime / SkateRide.RIDE_TIME), 1, GOLD);
        }
        if (s.bannerTime > 0) {
            float pop = s.bannerTime > 1.4f ? 1f + (s.bannerTime - 1.4f) * 5f : 1f;
            float y = 30 - (s.bannerTime < 0.3f ? (0.3f - s.bannerTime) * 40 : 0);
            int scale = pop > 1.3f ? 3 : 2;
            while (scale > 1 && Pix.textWidth(s.banner, scale) > g.viewW - 40) scale--;
            px.text(c, s.banner, mid, y, scale, GOLD);
            if (s.phase == SkateRide.Phase.DONE) px.text(c, count, mid, y + 22, 1, Pix.WHITE);
        }
    }
}
