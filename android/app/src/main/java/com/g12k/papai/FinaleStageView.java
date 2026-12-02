package com.g12k.papai;

import android.graphics.Canvas;

import com.g12k.papai.finale.CelebrationRules;
import com.g12k.papai.finale.CreditsRoll;
import com.g12k.papai.finale.FinaleLayout;
import com.g12k.papai.finale.PlayAgainChoice;

/** Draws the finale: the school hall with the group, the party and the photo, the end credits, and the play again question. */
final class FinaleStageView implements StageView {
    private static final int WALL = 0xFFFFE6A8, WALL_D = 0xFFF2CE82, FLOOR = 0xFFC98B54, FLOOR_D = 0xFFA8703F, NIGHT = 0xFF1B1840, NIGHT_TOP = 0xFF2C2670;
    private static final int[] CONFETTI = {0xFFFF5A5A, 0xFFFFD23A, 0xFF4ED06A, 0xFF4AA8FF, 0xFFFF7AD0};
    private static final float FLOOR_Y = 140f;

    @Override
    public void draw(Canvas c, Pix px, Stage stage) {
        FinaleStage s = (FinaleStage) stage;
        int w = s.viewW;
        switch (s.step) {
            case ENTER: hall(c, px, s, w); group(c, px, s, w, 1f - Math.min(1f, s.stepTime / FinaleStage.ENTER_TIME)); break;
            case CELEBRATE: party(c, px, s, w); break;
            case CREDITS: credits(c, px, s, w); break;
            default: ask(c, px, s, w);
        }
    }

    private void hall(Canvas c, Pix px, FinaleStage s, int w) {
        px.rect(c, 0, 0, w, FLOOR_Y, WALL);
        px.rect(c, 0, FLOOR_Y - 14, w, 14, WALL_D);
        px.rect(c, 0, FLOOR_Y, w, 180 - FLOOR_Y, FLOOR);
        for (int x = 0; x < w; x += 24) px.rect(c, x, FLOOR_Y, 2, 180 - FLOOR_Y, FLOOR_D);
        for (int i = 0; i < 3; i++) { // windows with a blue sky
            float wx = w * (0.2f + i * 0.3f) - 16;
            px.rect(c, wx - 2, 28, 36, 44, 0xFF8A5A2B);
            px.rect(c, wx, 30, 32, 40, 0xFF9ADCFF);
            px.rect(c, wx + 15, 30, 2, 40, 0xFF8A5A2B);
        }
        px.rect(c, w / 2f - 40, 6, 80, 16, 0xFF3D7BE0); // the banner of the school
        px.text(c, "PARABÉNS!", w / 2f, 10, 1, 0xFFFFFFFF);
    }

    /** The group in a row; `slide` is how far it still is from its place (1: outside to the left, 0: arrived). */
    private void group(Canvas c, Pix px, FinaleStage s, int w, float slide) {
        c.save();
        c.translate(-slide * w, 0);
        FamilyArt.line(c, px, w, FLOOR_Y + 30, slide > 0.02f ? s.time : s.time * 0.6f, FinaleStage.photoGroup(s.game.companion));
        c.restore();
    }

    private void party(Canvas c, Pix px, FinaleStage s, int w) {
        hall(c, px, s, w);
        group(c, px, s, w, 0f);
        for (CelebrationRules.Piece p : s.party.pieces()) px.rect(c, p.x, p.y, 3, 2, CONFETTI[p.color % CONFETTI.length]);
        CelebrationRules.State st = s.party.state();
        if (st == CelebrationRules.State.PARTY) {
            if (((int) (s.time * 2)) % 2 == 0) px.text(c, "TOQUE PARA FESTEJAR!", w / 2f, 164, 1, 0xFFFFFFFF);
        } else {
            px.rect(c, 4, 4, w - 8, 2, 0xFFFFFFFF); // the photo frame
            px.rect(c, 4, 174, w - 8, 2, 0xFFFFFFFF);
            px.rect(c, 4, 4, 2, 172, 0xFFFFFFFF);
            px.rect(c, w - 6, 4, 2, 172, 0xFFFFFFFF);
            px.text(c, "FOTO!", w / 2f, 36, 3, 0xFFFFD23A);
            float f = s.party.flash();
            if (f > 0) px.rect(c, 0, 0, w, 180, ((int) (f * 255) << 24) | 0xFFFFFF);
        }
    }

    private void credits(Canvas c, Pix px, FinaleStage s, int w) {
        px.rect(c, 0, 0, w, 180, NIGHT);
        px.rect(c, 0, 0, w, 50, NIGHT_TOP);
        for (int i = 0; i < 24; i++) { // twinkling stars
            if (((int) (s.time * 2) + i) % 3 == 0) continue;
            px.rect(c, (i * 97) % w, (i * 53) % 170 + 4, 2, 2, 0xFFFFFFFF);
        }
        CreditsRoll r = s.credits;
        c.save();
        c.clipRect(0, 0, w, FinaleLayout.CREDITS_BOTTOM); // the scrolling lines stay above the hint row
        for (int i = 0; i < r.count(); i++) {
            if (!r.visible(i)) continue;
            CreditsRoll.Line l = r.line(i);
            if (l.text.isEmpty()) continue;
            float y = r.y(i);
            switch (l.kind) {
                case CreditsRoll.TITLE: px.text(c, l.text, w / 2f, y, 2, 0xFFFFD23A); break;
                case CreditsRoll.HEADING: px.text(c, l.text, w / 2f, y, 1, 0xFF8FD0FF); break;
                case CreditsRoll.THANKS: px.text(c, l.text, w / 2f, y, 2, 0xFFFF9AD8); break;
                default: px.text(c, l.text, w / 2f, y, 1, 0xFFFFFFFF);
            }
        }
        c.restore();
        float[] hint = FinaleLayout.creditsHint(w);
        px.rect(c, hint[0], hint[1], hint[2], hint[3], NIGHT_TOP);
        px.text(c, r.fast() ? "TOQUE: PULAR" : "TOQUE: MAIS RÁPIDO", w / 2f, hint[1] + 4, 1, 0xFFB8B8D8);
    }

    private void ask(Canvas c, Pix px, FinaleStage s, int w) {
        px.rect(c, 0, 0, w, 180, NIGHT);
        px.rect(c, 0, 0, w, 50, NIGHT_TOP);
        for (int i = 0; i < 14; i++) {
            float a = s.time * 0.8f + i;
            px.sparkle(c, (i * 61) % w, 10 + (i * 37) % 60 + (float) Math.sin(a) * 4, s.time + i);
        }
        float[] q = FinaleLayout.questionPlate(w);
        px.rect(c, q[0], q[1], q[2], q[3], NIGHT_TOP); // dark plate: the stars stay behind the question
        px.text(c, "JOGAR DE NOVO?", w / 2f, FinaleLayout.QUESTION_TITLE_Y, 2, 0xFFFFD23A);
        button(c, px, PlayAgainChoice.yesRect(w), 0xFF3DAA4A, "SIM");
        button(c, px, PlayAgainChoice.noRect(w), 0xFFE07A2B, "NÃO");
    }

    private static void button(Canvas c, Pix px, float[] r, int color, String word) {
        px.roundBox(c, r[0], r[1], r[2], r[3], 8, color);
        px.text(c, word, r[0] + r[2] / 2f, r[1] + r[3] / 2f - 7, 2, 0xFFFFFFFF);
    }
}
