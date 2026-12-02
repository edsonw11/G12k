package com.g12k.papai;

import android.graphics.Canvas;

import com.g12k.papai.combat.BossPhases;
import com.g12k.papai.combat.EnemyFish;
import com.g12k.papai.combat.HarpoonRules;

/** Draws the coral reef dive: water, far rocks, the whale shark, sand and coral, the creatures, the divers and the HUD. */
final class DiveStageView implements StageView {
    private static final SceneTheme.Mood MOOD = new SceneTheme.Mood();

    @Override
    public void draw(Canvas c, Pix px, Stage stage) {
        DiveStage s = (DiveStage) stage;
        int w = s.viewW;
        float cam = Math.round(s.x - s.boyScreenX());
        DiveArt.water(c, px, w, s.time);
        farRocks(c, px, w, cam);
        surface(c, px, w, cam, s.time);
        ScenicArt.layer(c, px, SceneTheme.DIVE, SceneTheme.LAYER_FAR, w, cam, 0.15f, 120f, 150f, 0.75f, s.time, MOOD, false);
        ScenicArt.layer(c, px, SceneTheme.DIVE, SceneTheme.LAYER_MID, w, cam, 0.45f, 96f, 154f, 1f, s.time, MOOD, true);
        if (s.sharkT >= 0) DiveArt.whaleShark(c, px, s.sharkX(), 52, s.time);
        DiveArt.sand(c, px, w, cam);
        ScenicArt.layer(c, px, SceneTheme.DIVE, SceneTheme.LAYER_NEAR, w, cam, 1f, 210f, 160f, 1f, s.time, MOOD, true);
        reef(c, px, w, cam);
        things(c, px, s, cam, true);
        divers(c, px, s);
        things(c, px, s, cam, false);
        combat(c, px, s, cam);
        bubbles(c, px, w, s.time);
        pops(c, px, s, cam);
        if (s.inkTime > 0) {
            int a = (int) (0x99 * Math.min(1f, s.inkTime * 2.5f));
            px.rect(c, 0, 0, w, 180, a << 24 | 0x140C2E);
        }
        hints(c, px, s, w);
        hud(c, px, s, w);
        combatHud(c, px, s, w);
        wordCard(c, px, s, w);
    }

    /** The sea surface seen from below: a bright wavy band and the dark hulls of boats far above, drifting slowly. */
    private void surface(Canvas c, Pix px, int w, float cam, float t) {
        for (int sx = 0; sx < w; sx += 4) {
            float y = 2f + (float) Math.sin((sx + cam * 0.2f) * 0.07f + t * 0.8f) * 1.5f;
            px.rect(c, sx, 0, 4, y + 2, 0x66FFFFFF);
        }
        float off = cam * 0.1f;
        for (int i = (int) Math.floor(off / 360f) - 1; i * 360f - off < w + 80; i++) {
            if (WindowLights.hash(i, 3, 1) % 2 == 0) continue;
            float x = i * 360f - off + 120 + (float) Math.sin(t * 0.3f + i) * 4f;
            px.poly(c, 0x7A1B5C8E, x - 22, 3, x + 22, 3, x + 15, 11, x - 15, 11);
            px.rect(c, x - 1, 11, 2, 5, 0x551B5C8E);
        }
    }

    private void farRocks(Canvas c, Pix px, int w, float cam) {
        float par = cam * 0.3f;
        for (int i = -1; i < w / 70 + 2; i++) {
            float bx = i * 70 - par % 70;
            int h = 20 + ((i + (int) Math.floor(par / 70)) * 37 & 15);
            px.oval(c, bx + 30, 150, 34, h, 0xFF1B64A8);
            px.oval(c, bx + 44, 150, 18, h + 10, 0xFF195A9A);
        }
    }

    private void reef(Canvas c, Pix px, int w, float cam) {
        int first = (int) Math.floor(cam / 28f) - 1;
        int last = (int) Math.ceil((cam + w) / 28f) + 1;
        for (int cell = first; cell <= last; cell++) {
            int h = cell * 2654435 + 12345;
            if (((h >>> 4) & 7) > 4) continue;
            float wx = cell * 28 + ((h >>> 12) & 15);
            DiveArt.reef(c, px, wx - cam, DiveStage.floorY(wx) + 3, cell);
        }
    }

    /** The ship and the creatures. Back pass: things that sit on the sand or swim behind the divers. */
    private void things(Canvas c, Pix px, DiveStage s, float cam, boolean back) {
        for (DiveStage.Thing t : s.things) {
            if (t.done) continue;
            boolean isBack = t.kind == DiveStage.SHIP || t.kind == DiveStage.CHEST || t.kind == DiveStage.CLAM
                    || t.kind == DiveStage.STARFISH || t.kind == DiveStage.FISH || t.kind == DiveStage.TURTLE
                    || t.kind == DiveStage.STREAM || t.kind == DiveStage.CURRENT;
            if (isBack != back) continue;
            float sx = t.x - cam;
            if (sx < -90 - t.len || sx > s.viewW + 90) continue;
            switch (t.kind) {
                case DiveStage.FISH:
                    for (int i = 0; i < DiveStage.FX.length; i++) {
                        DiveArt.fish(c, px, s.fishX(t, i) - cam, s.fishY(t, i), 1, s.time, DiveArt.FISH_COLORS[((int) (t.seed * 3) + i) % DiveArt.FISH_COLORS.length], i);
                    }
                    break;
                case DiveStage.OCTOPUS:
                    if (t.flag) DiveArt.ink(c, px, sx - 10, t.y, t.t);
                    DiveArt.octopus(c, px, sx, t.y, s.time, t.flag);
                    break;
                case DiveStage.JELLY:
                    DiveArt.jelly(c, px, sx, t.y, s.time, t.seed);
                    break;
                case DiveStage.TURTLE:
                    DiveArt.turtle(c, px, sx, t.y, s.time);
                    break;
                case DiveStage.CHEST:
                    DiveArt.chest(c, px, sx, DiveStage.floorY(t.x) + 3, t.flag ? t.t + 0.01f : 0, s.time);
                    break;
                case DiveStage.CLAM:
                    DiveArt.clam(c, px, sx, DiveStage.floorY(t.x) + 2, DiveStage.clamOpen(t, s.x) || t.flag, !t.flag, s.time);
                    break;
                case DiveStage.STARFISH:
                    if (!t.flag) DiveArt.starfish(c, px, sx, t.y);
                    break;
                case DiveStage.SEAHORSE:
                    if (!t.flag) DiveArt.seahorse(c, px, sx, t.y, s.time);
                    break;
                case DiveStage.RING:
                    if (!t.flag) DiveArt.ring(c, px, sx, t.y, s.time, t.seed);
                    break;
                case DiveStage.SHIP:
                    DiveArt.ship(c, px, sx, DiveStage.floorY(t.x) + 3);
                    break;
                case DiveStage.STREAM:
                    stream(c, px, s, t, sx);
                    break;
                case DiveStage.CURRENT:
                    current(c, px, s, t, sx);
                    break;
                default:
                    break;
            }
        }
    }

    /** A stream: pale streaks that run forward through a band of water. */
    private void stream(Canvas c, Pix px, DiveStage s, DiveStage.Thing t, float sx) {
        for (int i = 0; i < 6; i++) {
            float lx = sx + ((i * 31 + s.time * 60) % t.len);
            float ly = t.y - 14 + (i * 7) % 28;
            px.rect(c, lx, ly, 10, 1, 0x88FFFFFF);
            px.rect(c, lx + 3, ly + 1, 5, 1, 0x55FFFFFF);
        }
    }

    /** A current: bubbles that drift up or down, drawn over the whole depth. */
    private void current(Canvas c, Pix px, DiveStage s, DiveStage.Thing t, float sx) {
        for (int i = 0; i < 7; i++) {
            float lx = sx + i * (t.len / 7f) + 6;
            float ly = ((i * 41 + s.time * 40 * t.dir) % 130 + 130) % 130 + 25;
            px.circle(c, lx, ly, 1.3f, 0x99FFFFFF);
            px.rect(c, lx - 0.5f, ly + (t.dir > 0 ? -4 : 2), 1, 3, 0x55FFFFFF);
        }
    }

    private void divers(Canvas c, Pix px, DiveStage s) {
        float sx = s.boyScreenX();
        boolean trio = s.game.companion == Game.C_TRIO;
        if (trio) {
            DiveArt.diver(c, px, sx - 70, s.compY[1], Game.C_BIA, s.time + 1.1f, lean(s, s.compY[1]), 0);
            DiveArt.diver(c, px, sx - 38, s.compY[0], Game.C_PEDRO, s.time + 0.5f, lean(s, s.compY[0]), 0);
            DiveArt.mouthBubbles(c, px, sx - 70 + 15, s.compY[1], s.time, 0.3f);
            DiveArt.mouthBubbles(c, px, sx - 38 + 15, s.compY[0], s.time, 0.6f);
        } else {
            DiveArt.diver(c, px, sx - 40, s.compY[0], s.game.companion, s.time + 0.5f, lean(s, s.compY[0]), 0);
            DiveArt.mouthBubbles(c, px, sx - 40 + 15, s.compY[0], s.time, 0.4f);
        }
        boolean visible = s.blink <= 0 || ((int) (s.blink * 12)) % 2 == 0;
        if (visible) DiveArt.diver(c, px, sx, s.y, -1, s.time, Math.max(-1, Math.min(1, s.vy / 50f)), s.wobble);
        DiveArt.mouthBubbles(c, px, sx + 15, s.y, s.time, 0f);
    }

    private static float lean(DiveStage s, float y) {
        return Math.max(-1, Math.min(1, (y - s.y) * -0.1f));
    }

    /** The fish enemies, the shark boss, the harpoon shots and the treasure. */
    private void combat(Canvas c, Pix px, DiveStage s, float cam) {
        DiveCombat k = s.combat;
        for (EnemyFish f : k.fish) DiveCombatArt.puffer(c, px, f, f.x() - cam, s.time);
        BossPhases b = k.boss;
        if (b != null && !b.gone()) {
            boolean away = b.defeated();
            boolean dizzy = b.state() == BossPhases.State.DIZZY || away;
            int dir = away ? 1 : -1;
            DiveCombatArt.shark(c, px, b.x(), b.y(), dir, s.time, b.flashing(), dizzy, b.state() == BossPhases.State.HURT ? b.spin() : 0f);
            if (b.state() == BossPhases.State.TELEGRAPH) DiveCombatArt.lane(c, px, b.laneY(), s.viewW, s.time);
        }
        if (k.treasureOn) DiveCombatArt.treasure(c, px, k.treasureX - cam, k.treasureY, s.time);
        for (HarpoonRules.Shot sh : k.harpoon.shots()) DiveCombatArt.shot(c, px, sh, sh.x - cam, s.boyScreenX(), s.y, s.time);
    }

    /** Hearts, the boss bar and the harpoon button (only in the second half). */
    private void combatHud(Canvas c, Pix px, DiveStage s, int w) {
        DiveCombat k = s.combat;
        if (!k.fighting()) return;
        DiveCombatArt.hearts(c, px, 3, 14, k.hearts.hearts(), k.hearts.max());
        if (k.boss != null && !k.boss.defeated()) DiveCombatArt.bossBar(c, px, 3, 26, k.boss);
        DiveCombatArt.fireButton(c, px, w - 26, 150, k.harpoon.ready());
    }

    private void bubbles(Canvas c, Pix px, int w, float time) {
        for (int i = 0; i < 10; i++) {
            float ph = ((time * 0.12f + i * 0.1f) % 1f);
            float bx = (i * 53 + (float) Math.sin(time + i) * 4) % w;
            float by = 180 - ph * 185;
            px.circle(c, bx, by, 1 + (i % 3) * 0.5f, 0x66FFFFFF);
        }
    }

    private void pops(Canvas c, Pix px, DiveStage s, float cam) {
        for (DiveStage.Pop p : s.pops) {
            float sx = p.x - cam;
            if (p.sparkle) px.sparkle(c, sx, p.y + 6, Math.min(1, p.t));
            px.text(c, p.text, sx, p.y - 6, 1, p.text.startsWith("-") ? 0xFFFF8A8A : 0xFFFFD23F);
        }
    }

    private void hints(Canvas c, Pix px, DiveStage s, int w) {
        if (!s.showHint() || s.finished()) return;
        float pulse = (float) Math.sin(s.time * 6) * 2;
        float bx = s.boyScreenX();
        DiveArt.arrow(c, px, bx, Math.max(40f, s.y - 26f) + pulse, -1, 0xCCFFFFFF);
        px.hand(c, bx + 20, Math.min(150f, s.y + 22f + ((s.time % 1.2f) < 0.3f ? 4f : 0f)));
    }

    private void hud(Canvas c, Pix px, DiveStage s, int w) {
        px.sprite(c, px.coin, 3, 3, 1);
        px.text(c, String.valueOf(s.game.coins), 12 + Pix.textWidth(String.valueOf(s.game.coins), 1) / 2f, 4, 1, 0xFFFFFFFF);
        float bx = 40, bw = w - 40 - 48;
        px.box(c, bx, 5, bw, 5, 0xFF124C8A);
        px.rect(c, bx, 5, bw * s.progress(), 5, 0xFF7CE0A0);
        px.ball(c, bx + bw * s.progress(), 7.5f, 3, 0xFFFFC23D);
        // the chest at the end of the bar
        px.box(c, bx + bw + 6, 4, 8, 6, 0xFFB5702E);
        px.rect(c, bx + bw + 6, 6, 8, 1, DiveArt.GOLD);
    }

    private void wordCard(Canvas c, Pix px, DiveStage s, int w) {
        if (s.wordTime <= 0) return;
        float cw = Math.max(Pix.textWidth(s.wordEn, 2), Pix.textWidth(s.wordEs, 1)) + 14;
        float cx = w / 2f;
        px.roundBox(c, cx - cw / 2, 32, cw, 31, 4, 0xDD124C8A);
        px.text(c, s.wordEn, cx, 35, 2, 0xFFFFFFFF);
        px.text(c, s.wordEs, cx, 52, 1, 0xFFFFD23F);
    }
}
