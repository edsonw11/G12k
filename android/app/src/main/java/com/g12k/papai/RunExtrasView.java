package com.g12k.papai;

import android.graphics.Canvas;

/**
 * Drawing of what RunGoals adds to a run: the checkpoint flags, the floating letters with a soft glow, and the HUD strip
 * with the letters of the word (grey until caught). Only Pix shapes and text, so the 32 bit look comes from the canvas.
 */
final class RunExtrasView {
    private static final int GOLD = 0xFFFFD23A, BLUE = 0xFF3D7BE0, GREY = 0xFF5A5F78;

    /** In the world (after the things, before the pair): the flags and the letters. */
    void world(Pix pix, Canvas c, Game g, float cam) {
        CheckpointRules cp = g.goals.checkpoints;
        if (cp != null) for (int i = 0; i < cp.count(); i++) flag(pix, c, cp.at(i) - cam, cp.passed(i), g.time, g.viewW);
        LetterSet ls = g.goals.letters;
        if (ls == null) return;
        for (int i = 0; i < ls.size(); i++) {
            if (ls.got(i)) continue;
            float sx = ls.x[i] - cam;
            if (sx < -20 || sx > g.viewW + 20) continue;
            letter(pix, c, ls.letter(i), sx, RunGoals.LETTER_TOP, g.time + i * 0.7f);
        }
    }

    /** A checkpoint: a pole and a flag, grey and low before, bright and waving at the top once passed. */
    private void flag(Pix pix, Canvas c, float sx, boolean passed, float time, int viewW) {
        if (sx < -20 || sx > viewW + 20) return;
        float base = Game.GROUND;
        pix.rect(c, sx - 1, base - 44, 3, 44, Pix.OUTLINE);
        pix.rect(c, sx, base - 43, 1, 42, 0xFFE8E8F0);
        pix.circle(c, sx + 0.5f, base - 45, 3, GOLD);
        float top = passed ? base - 42 : base - 26;
        float wave = passed ? (float) Math.sin(time * 6) * 1.5f : 0;
        int color = passed ? 0xFFE53935 : 0xFFB8BCC8;
        pix.poly(c, Pix.OUTLINE, sx + 1, top - 1, sx + 20 + wave, top + 5 - 1, sx + 1, top + 11 + 1);
        pix.poly(c, color, sx + 1, top, sx + 18 + wave, top + 5, sx + 1, top + 10);
        if (passed) pix.rect(c, sx + 2, top + 1, 8, 1, 0x66FFFFFF);
    }

    /** One floating letter: a soft glow that breathes, a gentle bob, a blue tile with a white glyph. */
    private void letter(Pix pix, Canvas c, String s, float sx, float top, float t) {
        float bob = (float) Math.sin(t * 3) * 2f;
        float glow = 11 + (float) Math.sin(t * 4) * 1.5f;
        pix.circle(c, sx, top + 7 + bob, glow + 4, 0x22FFE04A);
        pix.circle(c, sx, top + 7 + bob, glow, 0x44FFE04A);
        pix.roundBox(c, sx - 7, top - 1 + bob, 14, 16, 3, BLUE);
        pix.round(c, sx - 5, top + bob, 10, 2, 1, 0x55FFFFFF);
        pix.text(c, s, sx, top + 1 + bob, 2, Pix.WHITE);
    }

    /** The strip of the word at the top left (under the coins): every letter caught lights up. */
    void hud(Pix pix, Canvas c, Game g) {
        LetterSet ls = g.goals.letters;
        if (ls == null) return;
        float x0 = 4 + g.safeL, y = 16;
        boolean party = g.goals.wordTime < 2.5f && ((int) (g.time * 6)) % 2 == 0;
        for (int i = 0; i < ls.size(); i++) {
            boolean got = ls.got(i);
            float pop = got && i == ls.lastIndex && ls.lastTime < 0.4f ? -2f : 0;
            float x = x0 + i * 14;
            pix.roundBox(c, x, y + pop, 12, 14, 2, got ? (party ? 0xFFFF8A3A : GOLD) : GREY);
            pix.text(c, ls.letter(i), x + 6, y + 4 + pop, 1, got ? Pix.OUTLINE : 0xFF9AA0B8);
        }
    }
}
