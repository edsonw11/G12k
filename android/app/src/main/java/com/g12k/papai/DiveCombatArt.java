package com.g12k.papai;

import android.graphics.Canvas;

import com.g12k.papai.combat.BossPhases;
import com.g12k.papai.combat.EnemyFish;
import com.g12k.papai.combat.HarpoonRules;

/** Vector drawing of the dive combat: the friendly cartoon shark, the grumpy puffer fish, the harpoon, hearts, the button and the treasure. */
final class DiveCombatArt {
    static final int SHARK = 0xFF6F93C0, SHARK_DARK = 0xFF54759F, BELLY = 0xFFEAF2FA, CHEEK = 0xFFFF9DB5;
    static final int PUFFER = 0xFFFFB347, PUFFER_DARK = 0xFFE58A1F;

    private DiveCombatArt() {
    }

    /** A round, toothless cartoon shark about 44 wide. dir -1 faces left. flash lights it up (the telegraph), dizzy shows stars and swirly eyes. */
    static void shark(Canvas c, Pix px, float cx, float cy, int dir, float time, boolean flash, boolean dizzy, float spin) {
        if (spin != 0f) {
            dir = Math.sin(spin) > 0 ? 1 : -1;
            cy += (float) Math.sin(spin * 2f) * 3f;
        }
        int body = flash ? 0xFFFFF3B0 : SHARK, dark = flash ? 0xFFFFD23F : SHARK_DARK;
        float wag = (float) Math.sin(time * 6f) * 2f;
        // tail and fins
        px.poly(c, Pix.OUTLINE, cx - dir * 17, cy, cx - dir * 29, cy - 12 + wag, cx - dir * 25, cy + 1, cx - dir * 29, cy + 12 + wag);
        px.poly(c, dark, cx - dir * 18, cy, cx - dir * 27, cy - 10 + wag, cx - dir * 24, cy + 1, cx - dir * 27, cy + 10 + wag);
        px.poly(c, Pix.OUTLINE, cx - dir * 4, cy - 10, cx + dir * 4, cy - 10, cx - dir * 6, cy - 22);
        px.poly(c, dark, cx - dir * 4, cy - 9, cx + dir * 3, cy - 9, cx - dir * 5, cy - 19);
        // body and belly
        px.oval(c, cx, cy, 22, 13, Pix.OUTLINE);
        px.oval(c, cx, cy, 21, 12, body);
        px.oval(c, cx + dir * 3, cy + 5, 15, 6, BELLY);
        px.poly(c, dark, cx - dir * 2, cy + 8, cx - dir * 10, cy + 15, cx + dir * 2, cy + 11);
        // face: a big sparkly eye, a rosy cheek and a gentle smile (no teeth)
        float ex = cx + dir * 11;
        px.ball(c, ex, cy - 4, 4, 0xFFFFFFFF);
        if (dizzy) {
            px.circle(c, ex, cy - 4, 2.6f, 0xFF4A4A8C);
            px.circle(c, ex, cy - 4, 1.6f, 0xFFFFFFFF);
            px.circle(c, ex + (float) Math.cos(time * 9) * 0.8f, cy - 4 + (float) Math.sin(time * 9) * 0.8f, 0.8f, 0xFF4A4A8C);
        } else {
            px.circle(c, ex + dir * 0.8f, cy - 4, 2.2f, Pix.OUTLINE);
            px.rect(c, ex - 0.5f, cy - 5.5f, 1.2f, 1.2f, 0xFFFFFFFF);
        }
        px.circle(c, cx + dir * 14, cy + 1.5f, 2f, CHEEK);
        px.line(c, cx + dir * 12, cy + 4.5f, cx + dir * 19, cy + 4f - (dizzy ? 1.5f : 0f), 1f, Pix.OUTLINE);
        if (dizzy) stars(c, px, cx + dir * 6, cy - 19, time);
    }

    /** Three little stars circling above a dizzy head. */
    static void stars(Canvas c, Pix px, float cx, float cy, float time) {
        for (int i = 0; i < 3; i++) {
            double a = time * 4 + i * 2.094;
            px.sprite(c, px.star, cx + (float) Math.cos(a) * 11 - 3, cy + (float) Math.sin(a) * 3 - 3, 1);
        }
    }

    /** A small grumpy round puffer fish, about 14 wide. A flipped one spins and has swirly eyes. */
    static void puffer(Canvas c, Pix px, EnemyFish f, float sx, float time) {
        boolean flipped = f.state() == EnemyFish.State.FLIPPED;
        float cy = f.y();
        int dir = flipped ? (Math.cos(f.angle()) > 0 ? -1 : 1) : -1;
        float wag = (float) Math.sin(time * 10 + sx) * 1.5f;
        px.poly(c, PUFFER_DARK, sx - dir * 6, cy, sx - dir * 11, cy - 4 + wag, sx - dir * 11, cy + 4 + wag);
        for (int i = 0; i < 5; i++) {
            double a = -1.4 + i * 0.7;
            px.rect(c, sx + (float) Math.cos(a) * 6.5f - 0.5f, cy + (float) Math.sin(a) * 6.5f - 0.5f - 1, 1.5f, 1.5f, PUFFER_DARK);
        }
        px.ball(c, sx, cy, 6, PUFFER);
        px.oval(c, sx, cy + 2.5f, 4, 2.5f, 0xFFFFE3A8);
        px.ball(c, sx + dir * 2.5f, cy - 1.5f, 2, 0xFFFFFFFF);
        if (flipped) {
            px.circle(c, sx + dir * 2.5f, cy - 1.5f, 1.2f, 0xFF4A4A8C);
            stars(c, px, sx, cy - 10, time);
        } else {
            px.rect(c, sx + dir * 2.5f - 0.5f, cy - 2f, 1.4f, 1.4f, Pix.OUTLINE);
            px.line(c, sx + dir * 0.5f, cy - 4.5f, sx + dir * 4.5f, cy - 3.2f, 1f, Pix.OUTLINE);
            px.line(c, sx + dir * 2f, cy + 3f, sx + dir * 5f, cy + 2.4f, 1f, Pix.OUTLINE);
        }
    }

    /** A harpoon shot: a rope back to the boy, a short shaft and a soft round red tip, with a bubble trail. */
    static void shot(Canvas c, Pix px, HarpoonRules.Shot s, float sx, float boyX, float boyY, float time) {
        px.line(c, boyX + 12, boyY + 1, sx - 4, s.y, 0.8f, 0xAAFFFFFF);
        px.rect(c, sx - 8, s.y - 0.8f, 9, 1.6f, 0xFFB8C4D0);
        px.ball(c, sx + 2, s.y, 2.3f, 0xFFFF5A5A);
        px.circle(c, sx + 0.5f, s.y - 0.8f, 0.7f, 0xFFFFFFFF);
        for (int i = 0; i < 3; i++) px.circle(c, sx - 12 - i * 7, s.y - 2 - (float) Math.sin(time * 8 + i) * 1.5f, 1f, 0x88FFFFFF);
    }

    /** The warning stripe along the lane the shark is about to charge through. */
    static void lane(Canvas c, Pix px, float y, int w, float time) {
        int a = (int) (0x30 + 0x30 * Math.abs(Math.sin(time * 12)));
        px.rect(c, 0, y - 15, w, 30, a << 24 | 0xFF5A5A);
        px.text(c, "!", w - 12, y - 4, 2, 0xFFFFFFFF);
    }

    /** A row of hearts: full ones red, spent ones dim. */
    static void hearts(Canvas c, Pix px, float x, float y, int full, int max) {
        for (int i = 0; i < max; i++) {
            if (i < full) px.sprite(c, px.heart, x + i * 9, y, 1);
            else px.ball(c, x + i * 9 + 3, y + 3, 2, 0x66FFFFFF);
        }
    }

    /** The round HARPOON button, bottom right. ready is 0..1 (the cooldown). */
    static void fireButton(Canvas c, Pix px, float cx, float cy, float ready) {
        int face = ready >= 1f ? 0xFFFF7A3D : 0xFF9A6A55;
        px.ball(c, cx, cy, 15, face);
        px.circle(c, cx, cy - 4, 9, ready >= 1f ? 0xFFFF9A63 : 0xFFAD7C66);
        px.rect(c, cx - 9, cy - 2, 16, 2, 0xFFE8EEF4);
        px.poly(c, 0xFFE8EEF4, cx + 7, cy - 5, cx + 12, cy - 1, cx + 7, cy + 3);
        px.rect(c, cx - 11, cy - 3, 3, 4, 0xFF7C8794);
        px.text(c, "ARPÃO", cx, cy + 5, 1, 0xFFFFFFFF);
        px.rect(c, cx - 11, cy + 13, 22 * ready, 2, 0xFFFFE066);
    }

    /** The treasure that falls out of the shark: a small gold pile with a gem, shining. */
    static void treasure(Canvas c, Pix px, float cx, float cy, float time) {
        px.oval(c, cx, cy + 3, 9, 4, Pix.OUTLINE);
        px.oval(c, cx, cy + 3, 8, 3, DiveArt.GOLD);
        px.ball(c, cx - 3, cy, 3, 0xFFFFE066);
        px.ball(c, cx + 3, cy + 1, 3, 0xFFFFC23D);
        px.poly(c, 0xFF5FD8F0, cx - 2, cy - 6, cx + 2, cy - 6, cx + 4, cy - 3, cx, cy + 1, cx - 4, cy - 3);
        px.sparkle(c, cx, cy - 2, (time * 0.8f) % 1f);
    }

    /** The boss bar: the shark's hearts and the phase number. */
    static void bossBar(Canvas c, Pix px, float x, float y, BossPhases b) {
        px.text(c, "TUBARÃO", x + 22, y, 1, 0xFFFFFFFF);
        for (int i = 0; i < b.bossHeartsMax(); i++) {
            px.ball(c, x + 6 + i * 11, y + 14, 4, i < b.bossHearts() ? 0xFF7FB0E8 : 0x55FFFFFF);
        }
    }
}
