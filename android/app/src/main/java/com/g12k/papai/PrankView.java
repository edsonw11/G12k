package com.g12k.papai;

import android.graphics.Canvas;

/** Draws the prank on screen: the scene, the glowing tap icons, the hiding bush and the TRAVESSURA! banner. */
final class PrankView {
    private static final int GOLD = 0xFFFFD23A;

    /** The prank scene (props and victim) at the world position given as the screen x of its left edge. */
    void scene(Pix px, Canvas c, Game g, float sx) {
        PrankArt.scene(px, c, g.pranks, sx, g.time);
        Pranks pr = g.pranks;
        if (pr.fired && pr.phase != Pranks.Phase.IDLE && pr.fireTime < 1.6f) { // the victim's shout
            String s = Lines.get(pr.kind.shout);
            float w = Pix.textWidth(s, 1) / 2f + 3;
            float cx = Math.max(w, Math.min(g.viewW - 32 - w, sx + 22));
            px.text(c, s, cx, Game.GROUND - 68, 1, GOLD);
        }
    }

    /** The top banner, TRAVESSURA! or TRAVESSURA X2! after the combo. */
    void banner(Pix px, Canvas c, Game g) {
        Pranks pr = g.pranks;
        if (pr.bannerTime <= 0) return;
        float pop = pr.bannerTime > 2.0f ? 1f + (pr.bannerTime - 2.0f) * 4f : 1f;
        float y = 14 - (pr.bannerTime < 0.4f ? (0.4f - pr.bannerTime) * 30 : 0);
        px.text(c, pr.banner, (g.viewW - 30) / 2f, y, pop > 1.3f ? 3 : 2, GOLD);
    }

    /** What the trio waits for: the tap icon(s) over the victim, the rhythm dots, the hiding bush and the bush they hide behind. */
    void overlay(Pix px, Canvas c, Game g) {
        Pranks pr = g.pranks;
        if (pr.kind == null) return;
        float pulse = (float) Math.abs(Math.sin(g.time * 6)) * 2;
        float kidX = g.x - Math.round(g.camX());
        int hint = pr.tapHint();
        float mid = (g.viewW - 30) / 2f;
        switch (hint) {
            case 1:
                if (pr.kind.choice) {
                    button(px, c, pr.kind, false, mid - 40, 58, pulse + (((int) (g.time * 3)) % 2 == 0 ? 2 : 0));
                    button(px, c, pr.kind, true, mid + 40, 58, pulse + (((int) (g.time * 3)) % 2 == 1 ? 2 : 0));
                    px.text(c, pr.kind.choiceA, mid - 40, 76, 1, Pix.WHITE);
                    px.text(c, pr.kind.choiceB, mid + 40, 76, 1, Pix.WHITE);
                    px.hand(c, mid + (((int) (g.time * 2)) % 2 == 0 ? -34 : 46), 66 + pulse);
                } else {
                    float cx = Math.max(24, Math.min(g.viewW - 56, pr.sceneX + 22 - Math.round(g.camX())));
                    button(px, c, pr.kind, false, cx, 56, pulse);
                    px.hand(c, cx + 6, 66 + pulse);
                }
                px.text(c, "SHHH", kidX + 8, Game.GROUND - 62 + (((int) (g.time * 4)) % 2), 1, Pix.WHITE); // tiptoe
                break;
            case 2: { // tap tap tap: dots fill up
                float cx = Math.max(24, Math.min(g.viewW - 56, pr.sceneX + 22 - Math.round(g.camX())));
                button(px, c, pr.kind, false, cx, 56, pulse * 1.5f);
                for (int i = 0; i < pr.kind.taps; i++) px.circle(c, cx - 10 + i * 10, 76, 3.5f, i < pr.taps ? GOLD : 0xFF6A6A7A);
                px.hand(c, cx + 6, 66 + pulse);
                break;
            }
            case 3: { // hide: a bush button with a shrinking bar
                float left = pr.phase == Pranks.Phase.HIDE ? 1f - pr.phaseTime / Pranks.HIDE_TIME : 1f;
                PrankArt.bush(px, c, mid, 70, 30 + pulse, 20 + pulse, 0);
                px.text(c, "ESCONDE!", mid, 74, 1, Pix.WHITE);
                px.rect(c, mid - 20, 85, 40, 3, Pix.OUTLINE);
                px.rect(c, mid - 19, 86, 38 * Math.max(0, left), 1, GOLD);
                px.hand(c, mid + 12, 56 + pulse);
                break;
            }
            default:
                break;
        }
        if (pr.phase == Pranks.Phase.HIDE && pr.hid) { // they duck behind a bush, only the hats peek out
            PrankArt.bush(px, c, kidX + 14, Game.GROUND + 3, 66, 30, (float) Math.sin(g.time * 14) * 1.5f);
        }
        if (pr.fired && pr.phase == Pranks.Phase.PAYOFF) { // the giggle
            px.text(c, ((int) (g.time * 6)) % 2 == 0 ? "HI HI" : "HA HA", kidX + 8, Game.GROUND - 58, 1, Pix.WHITE);
        }
    }

    private void button(Pix px, Canvas c, PrankKind k, boolean alt, float cx, float cy, float pulse) {
        px.circle(c, cx, cy, 14 + pulse, Pix.OUTLINE);
        px.circle(c, cx, cy, 13 + pulse, GOLD);
        px.circle(c, cx, cy, 10, 0xFFFFF0A8);
        PrankArt.icon(px, c, k, alt, cx, cy);
    }
}
