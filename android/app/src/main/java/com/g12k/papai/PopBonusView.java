package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Draws the pop it screen: grass and a confetti cannon at the bottom, the floating targets (TargetArt), the shots and
 * confetti, the banner with the prompt and its stars, the round dots, the try another message after a wrong pop, a glow and a hint hand
 * on the answer when the child waits. Pix shapes only, so 32 bits changes everything by itself.
 */
final class PopBonusView implements BonusView {
    private static final int GRASS = 0xFF6BCB5B, GRASS_DARK = 0xFF4FA845, GOLD = 0xFFFFE04A, ORANGE = 0xFFFF8A3A;
    private static final int CANNON = 0xFF4A66C4, CANNON_LIGHT = 0xFF7F9BF0, WHITE = 0xFFFFFFFF;

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        PopBonus b = (PopBonus) bonus;
        float cx = b.viewW / 2f;
        ground(c, px, b);
        PopTarget answer = b.answerTarget();
        for (PopTarget t : b.field.targets) {
            if (b.glow() && t == answer) glow(c, px, t, b.time);
            TargetArt.target(c, px, t, t.x, b.time);
        }
        cannon(c, px, cx, b);
        if (!b.done()) {
            for (PopShooter.Shot s : b.gun.shots) TargetArt.shot(c, px, s, s.x, b.time);
            for (PopShooter.Bit bit : b.gun.bits) TargetArt.bit(c, px, bit, bit.x);
            banner(c, px, b);
            if (b.wrongTime > 0f) wrong(c, px, b, cx);
            if (b.showHint() && answer != null) {
                px.hand(c, answer.x + (float) Math.sin(b.time * 8) * 3, answer.y + answer.hh * 0.5f + 4);
            }
        }
        rounds(c, px, b);
        if (b.roundFlash > 0f) px.sparkle(c, cx, 100, 1f - b.roundFlash / 1.2f);
    }

    private static void ground(Canvas c, Pix px, PopBonus b) {
        px.rect(c, 0, 168, b.viewW, 12, GRASS);
        px.rect(c, 0, 168, b.viewW, 2, GRASS_DARK);
        for (float x = 6; x < b.viewW; x += 22) {
            px.rect(c, x, 165, 1, 3, GRASS_DARK);
            px.rect(c, x + 2, 166, 1, 2, GRASS_DARK);
        }
    }

    /** The cannon aims at the last tapped target, and kicks back a little after a shot. */
    private static void cannon(Canvas c, Pix px, float cx, PopBonus b) {
        float dx = b.aimX - cx, dy = -120f;
        float d = (float) Math.sqrt(dx * dx + dy * dy);
        float kick = b.gun.cooldown > 0f ? b.gun.cooldown / PopShooter.COOLDOWN * 2f : 0f;
        float len = 11f - kick;
        float ex = cx + dx / d * len, ey = 164f + dy / d * len;
        px.line(c, cx, 164, ex, ey, 9, Pix.OUTLINE);
        px.line(c, cx, 164, ex, ey, 7, CANNON);
        px.line(c, cx - 1, 164, ex - 1, ey, 2, CANNON_LIGHT);
        px.ball(c, ex, ey, 4.5f, GOLD);
        px.roundBox(c, cx - 11, 163, 22, 11, 4, CANNON);
        px.rect(c, cx - 8, 165, 6, 2, CANNON_LIGHT);
        px.ball(c, cx - 7, 175, 3.5f, ORANGE);
        px.ball(c, cx + 7, 175, 3.5f, ORANGE);
    }

    private static void glow(Canvas c, Pix px, PopTarget t, float time) {
        float pulse = 1f + (float) Math.sin(time * 7f) * 1.5f;
        px.oval(c, t.x, t.y + 2, t.hw + 5 + pulse, t.hh + 6 + pulse, 0x66FFE04A);
        px.oval(c, t.x, t.y + 2, t.hw + 2 + pulse, t.hh + 3 + pulse, 0x77FFF4A0);
    }

    private static void banner(Canvas c, Pix px, PopBonus b) {
        String text = b.prompt();
        float w = TargetArt.bannerWidth(text);
        TargetArt.banner(c, px, text, (b.viewW - w) / 2f, Bonus.TOP + 3, b.rules.hits(), PopTargetRules.HITS);
    }

    private static void wrong(Canvas c, Pix px, PopBonus b, float cx) {
        float shake = (float) Math.sin(b.time * 50f) * 1.5f * (b.wrongTime / PopBonus.WRONG_TIME);
        px.text(c, b.tryOtherText, cx + shake, Bonus.TOP + 35, 2, ORANGE);
    }

    /** Two dots at the right: which round the child is in (lit when the round is done). */
    private static void rounds(Canvas c, Pix px, PopBonus b) {
        for (int i = 0; i < PopBonus.ROUNDS; i++) {
            float x = b.viewW - 14 - (PopBonus.ROUNDS - 1 - i) * 11f;
            boolean done = b.rules.completed() > i;
            px.ball(c, x, 34, 3.6f, done ? GOLD : i == b.round() ? WHITE : 0xFF9AA3C0);
        }
    }
}
