package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Draws the farm ride: parallax hills and fields, a fenced dirt road, the vehicle with the family, farm animals and the HUD. */
final class FarmRideStageView implements StageView {
    private static final SceneTheme.Mood MOOD = new SceneTheme.Mood();
    static final float BASE = 152f, ROAD_TOP = 141f, ROAD_BOTTOM = 166f, MEADOW_Y = 138f;

    @Override
    public void draw(Canvas c, Pix px, Stage s) {
        FarmRideStage f = (FarmRideStage) s;
        int w = f.viewW;
        float cam = f.carX - f.screenX();
        sky(c, px, f, w, cam);
        hills(c, px, f, w, cam);
        fields(c, px, f, w, cam);
        meadow(c, px, f, w, cam);
        road(c, px, w, cam);
        roadThings(c, px, f, w, cam);
        vehicle(c, px, f);
        foreground(c, px, f, w, cam);
        pops(c, px, f, w, cam);
        label(c, px, f, w);
        hud(c, px, f, w);
        controls(c, px, f, w);
    }

    private static float sx(float wx, float cam) {
        return wx - cam;
    }

    // ---------------------------------------------------------------- background

    private void sky(Canvas c, Pix px, FarmRideStage f, int w, float cam) {
        px.rect(c, 0, 0, w, 40, 0xFF6EC4F2);
        px.rect(c, 0, 40, w, 36, 0xFF92D6F6);
        px.rect(c, 0, 76, w, 40, 0xFFB8E6F8);
        px.circle(c, w - 58, 46, 10, 0xFFFFE27A);
        float cc = cam * 0.08f + f.time * 3f;
        for (int i = (int) Math.floor(cc / 120f) - 1; i < (cc + w) / 120f + 1; i++) {
            float x = i * 120f + FarmRideArt.hash(i) % 60 - cc;
            float y = 34 + FarmRideArt.hash(i + 99) % 30;
            px.oval(c, x, y, 17, 5, 0xFFFFFFFF);
            px.oval(c, x + 10, y - 4, 11, 5, 0xFFFFFFFF);
        }
        float bx = f.time * 14f;
        for (int i = 0; i < 2; i++) {
            float x = ((bx + i * 160f) % (w + 80)) - 40;
            float y = 56 + i * 12 + (float) Math.sin(f.time * 3 + i) * 3;
            float fl = (float) Math.sin(f.time * 12 + i) * 2;
            px.line(c, x - 4, y + fl, x, y, 1, 0xFF3A2E2A);
            px.line(c, x, y, x + 4, y + fl, 1, 0xFF3A2E2A);
        }
    }

    private void hills(Canvas c, Pix px, FarmRideStage f, int w, float cam) {
        float far = cam * 0.15f;
        for (int i = (int) Math.floor(far / 110f) - 1; i < (far + w) / 110f + 2; i++) {
            float h = 20 + FarmRideArt.hash(i) % 16;
            px.oval(c, i * 110f - far, 108, 78, h, 0xFF9CD08A);
        }
        // far farm life on the far hills: windmills, silos, barns, cows, tree lines (no city buildings)
        ScenicArt.layer(c, px, SceneTheme.FARM, SceneTheme.LAYER_FAR, w, cam, 0.15f, 170f, 100f, 0.5f, f.time, MOOD, true);
        float mid = cam * 0.3f;
        for (int i = (int) Math.floor(mid / 90f) - 1; i < (mid + w) / 90f + 2; i++) {
            float h = 12 + FarmRideArt.hash(i + 40) % 14;
            px.oval(c, i * 90f - mid + 20, 116, 64, h, 0xFF72BE5A);
        }
        ScenicArt.layer(c, px, SceneTheme.FARM, SceneTheme.LAYER_MID, w, cam, 0.4f, 150f, 113f, 0.75f, f.time, MOOD, true);
    }

    private void fields(Canvas c, Pix px, FarmRideStage f, int w, float cam) {
        px.rect(c, 0, 112, w, 28, 0xFF7ACB5A);
        float p = cam * 0.6f;
        int[] crop = {0xFFE0C04A, 0xFF4FA83F, 0xFF9A6A3A, 0xFF8FD060};
        for (int i = (int) Math.floor(p / 70f) - 1; i < (p + w) / 70f + 1; i++) {
            int k = FarmRideArt.hash(i + 7) % 4;
            float x = i * 70f - p;
            px.rect(c, x, 118, 70, 16, crop[k]);
            for (int r = 0; r < 4; r++) px.rect(c, x, 119 + r * 4, 70, 1, k == 2 ? 0xFF7A4E28 : 0xFF3F8A32);
        }
        px.rect(c, 0, 117, w, 1, Pix.OUTLINE);
        // farm things in tiles of 260 px
        for (int i = (int) Math.floor(p / 260f) - 1; i < (p + w) / 260f + 2; i++) {
            int h = FarmRideArt.hash(i * 3 + 1);
            float x = i * 260f + 40 + h % 120 - p;
            float yb = 126;
            switch (h % 7) {
                case 0:
                    FarmRideArt.barn(px, c, x, yb);
                    FarmRideArt.hayBale(px, c, x + 34, yb);
                    break;
                case 1:
                    FarmRideArt.windmill(px, c, x, yb, f.time);
                    FarmRideArt.bush(px, c, x + 20, yb);
                    break;
                case 2:
                    FarmRideArt.tree(px, c, x, yb, true, i);
                    FarmRideArt.tree(px, c, x + 30, yb, false, i);
                    break;
                case 3:
                    FarmRideArt.pond(px, c, x, yb + 2, f.time);
                    break;
                case 4:
                    FarmRideArt.hayBale(px, c, x, yb);
                    FarmRideArt.hayBale(px, c, x + 18, yb);
                    FarmRideArt.hayBale(px, c, x + 9, yb - 11);
                    break;
                case 5:
                    for (int j = 0; j < 5; j++) FarmRideArt.sunflower(px, c, x + j * 9, yb, f.time);
                    break;
                default:
                    FarmRideArt.tree(px, c, x, yb, false, i);
                    FarmRideArt.bush(px, c, x + 22, yb);
                    break;
            }
        }
    }

    /** The roadside strip: fence at the same speed as the road, the farm animals and the apple trees. */
    private void meadow(Canvas c, Pix px, FarmRideStage f, int w, float cam) {
        px.rect(c, 0, 132, w, 10, 0xFF6CC04E);
        px.rect(c, 0, 131, w, 1, Pix.OUTLINE);
        for (int i = (int) Math.floor(cam / 20f) - 1; i < (cam + w) / 20f + 1; i++) FarmRideArt.fence(px, c, i * 20f - cam, MEADOW_Y - 1);
        for (FarmRideStage.Item it : f.items) {
            if (it.type != FarmRideStage.IT_APPLE) continue;
            float x = sx(it.x, cam);
            if (x > -20 && x < w + 20) FarmRideArt.tree(px, c, x + 7, MEADOW_Y + 3, false, 0);
        }
        for (FarmRideStage.Animal a : f.animals) {
            float x = sx(a.x, cam);
            if (x < -20 || x > w + 20) continue;
            switch (a.kind) {
                case FarmRideStage.K_COW:
                    FarmRideArt.cow(px, c, x, MEADOW_Y + 4, f.time);
                    break;
                case FarmRideStage.K_PIG:
                    FarmRideArt.pig(px, c, x, MEADOW_Y + 4, f.time);
                    break;
                default:
                    FarmRideArt.sheep(px, c, x, MEADOW_Y + 4, f.time);
                    break;
            }
        }
        for (FarmRideStage.Gate g : f.gates) {
            float x = sx(g.x, cam);
            if (x < -30 || x > w + 30) continue;
            FarmRideArt.farmer(px, c, x + 26, MEADOW_Y + 4, f.time, g.open || g.wait > 0.1f);
        }
    }

    private void road(Canvas c, Pix px, int w, float cam) {
        px.rect(c, 0, ROAD_TOP - 1, w, ROAD_BOTTOM - ROAD_TOP + 2, Pix.OUTLINE);
        px.rect(c, 0, ROAD_TOP, w, ROAD_BOTTOM - ROAD_TOP, 0xFFC9A06A);
        px.rect(c, 0, ROAD_TOP, w, 3, 0xFFD8B27C);
        for (int i = (int) Math.floor(cam / 24f) - 1; i < (cam + w) / 24f + 1; i++) {
            int h = FarmRideArt.hash(i + 5);
            px.rect(c, i * 24f - cam + h % 10, 154 + h % 5, 6, 2, 0xFFA9824F);
            px.rect(c, i * 24f - cam + 10 + h % 7, 146 + h % 3, 3, 2, 0xFFE0C090);
        }
        px.rect(c, 0, 155, w, 2, 0xFFB08A58);
        px.rect(c, 0, ROAD_BOTTOM, w, 180 - ROAD_BOTTOM, 0xFF5CB84A);
    }

    private void roadThings(Canvas c, Pix px, FarmRideStage f, int w, float cam) {
        for (FarmRideStage.Gate g : f.gates) {
            float x = sx(g.x, cam);
            if (x > -30 && x < w + 30) FarmRideArt.gate(px, c, x, BASE + 3, g.openT);
        }
        for (FarmRideStage.Obs o : f.obstacles) {
            float x = sx(o.x, cam);
            if (x < -30 || x > w + 30) continue;
            if (o.type == FarmRideStage.OB_MUD) FarmRideArt.mud(px, c, x, BASE + 2, o.used);
            else if (o.type == FarmRideStage.OB_LOG) FarmRideArt.log(px, c, x, BASE + 3);
            else FarmRideArt.rock(px, c, x, BASE + 3, o.type == FarmRideStage.OB_BIGROCK);
        }
        for (FarmRideStage.Chicken ch : f.chickens) {
            float x = sx(ch.x, cam);
            if (x > -30 && x < w + 30) FarmRideArt.chicken(px, c, x, BASE + 2, ch.fly, ch.dir, f.time);
        }
        for (FarmRideStage.Item it : f.items) {
            if (it.taken) continue;
            float x = sx(it.x, cam);
            if (x < -10 || x > w + 10) continue;
            float y = BASE - 6 - it.h + (float) Math.sin(f.time * 5 + it.x) * 1.2f;
            switch (it.type) {
                case FarmRideStage.IT_COIN:
                    px.sprite(c, px.coin, x - px.coin.getWidth() / 2f, y - px.coin.getHeight() / 2f, 1);
                    break;
                case FarmRideStage.IT_APPLE:
                    px.sprite(c, px.fruit[0], x - px.fruit[0].getWidth() / 2f, y - px.fruit[0].getHeight() / 2f, 1);
                    break;
                case FarmRideStage.IT_CARROT:
                    FarmRideArt.carrot(px, c, x, y + 2);
                    break;
                default:
                    FarmRideArt.egg(px, c, x, y + 1);
                    break;
            }
        }
    }

    // ---------------------------------------------------------------- vehicle and family

    private void vehicle(Canvas c, Pix px, FarmRideStage f) {
        boolean blink = f.wobbleT > 0 && ((int) (f.time * 14)) % 2 == 0;
        float v = Math.min(1f, f.speed / FarmRideStage.VMAX[f.vehicle]);
        float x0 = f.screenX() + (f.wobbleT > 0 ? (float) Math.sin(f.wobbleT * 45) * 1.5f : 0f);
        float jump = f.jumpH();
        float bob = (float) Math.sin(f.carX * 0.55f) * 0.8f * v;
        float base = BASE - jump + bob;
        float phase = f.carX * (f.vehicle == FarmRideStage.HORSE_CART ? 0.11f : 0.09f);
        // shadow and dust
        px.oval(c, x0 + 20, BASE + 5, 40 - jump * 0.5f, 2.2f, 0x33000000);
        if (f.speed > 6) {
            for (int i = 0; i < 4; i++) {
                float k = (f.time * 2.2f + i * 0.25f) % 1f;
                px.circle(c, x0 - 18 - k * 14, BASE + 1 - k * 7, 1.5f + k * 2.2f, 0xFFD8BC8C);
            }
        }
        if (blink) return;
        if (f.vehicle == FarmRideStage.HORSE_CART) {
            FarmRideArt.horse(px, c, x0 + 46, base, x0, phase * 2, f.time, v);
        } else if (f.vehicle == FarmRideStage.OX_CART) {
            FarmRideArt.oxen(px, c, x0 + 52, base, x0, phase * 1.4f, f.time);
        } else {
            FarmRideArt.tractor(px, c, x0 + 52, base, x0, phase * 2, f.time, v);
        }
        FarmRideArt.cartBack(px, c, x0, base);
        family(c, px, f, x0, base, bob);
        FarmRideArt.cartFront(px, c, x0, base, phase * 2);
        if (f.vehicle == FarmRideStage.TRACTOR) FarmRideArt.tractorFront(px, c, x0 + 52, base);
        if (f.honkT > 0) honk(c, px, f, x0, base);
        if (f.finished()) px.sparkle(c, x0 + 10, base - 40, (f.finishedTime * 1.5f) % 1f);
    }

    private void family(Canvas c, Pix px, FarmRideStage f, float x0, float base, float bob) {
        Bitmap[] people;
        if (f.game.companion == Game.C_TRIO) {
            people = new Bitmap[]{px.comp[Game.C_PEDRO][pose(f)], px.comp[Game.C_BIA][pose(f)], f.airborne() ? px.kidJump : px.kid0};
        } else {
            people = new Bitmap[]{px.comp[f.game.companion][pose(f)], f.airborne() ? px.kidJump : px.kid0};
        }
        int first = 0;
        float feet = base - 11;
        if (f.vehicle == FarmRideStage.TRACTOR) {
            Bitmap d = people[0];
            float dx = x0 + 52 - 8 - d.getWidth() / 2f;
            px.sprite(c, d, dx, base - 30 - d.getHeight() + bob, 1);
            first = 1;
        }
        int n = people.length - first;
        float gap = n == 3 ? 12f : n == 2 ? 15f : 0f;
        for (int i = 0; i < n; i++) {
            Bitmap b = people[first + i];
            float cx = x0 - 1 + (i - (n - 1) / 2f) * gap;
            float hop = f.airborne() ? 0f : (float) Math.abs(Math.sin(f.carX * 0.4f + i)) * 0.8f * Math.min(1f, f.speed / 30f);
            px.sprite(c, b, cx - b.getWidth() / 2f, feet - b.getHeight() - hop, 1);
        }
    }

    private int pose(FarmRideStage f) {
        return f.airborne() ? 2 : 0;
    }

    private void honk(Canvas c, Pix px, FarmRideStage f, float x0, float base) {
        float k = 1f - f.honkT / 0.6f;
        float hx = x0 + (f.vehicle == FarmRideStage.TRACTOR ? 70 : 40);
        for (int i = 0; i < 3; i++) {
            float r = 5 + i * 5 + k * 6;
            px.line(c, hx + r, base - 34 - r * 0.5f, hx + 2 + r, base - 34, 1, 0xFFFFFFFF);
            px.line(c, hx + 2 + r, base - 34, hx + r, base - 34 + r * 0.5f, 1, 0xFFFFFFFF);
        }
        px.text(c, f.vehicle == FarmRideStage.TRACTOR ? "BIP BIP!" : "DLIM DLIM!", hx + 14, base - 56, 1, 0xFFFFE27A);
    }

    private void foreground(Canvas c, Pix px, FarmRideStage f, int w, float cam) {
        float p = cam * 1.25f;
        for (int i = (int) Math.floor(p / 30f) - 1; i < (p + w) / 30f + 1; i++) {
            int h = FarmRideArt.hash(i + 21);
            float x = i * 30f - p + h % 20;
            float sw = (float) Math.sin(f.time * 2 + i) * 1.2f;
            px.line(c, x, 178, x + sw, 171, 1, 0xFF3F9A38);
            px.line(c, x + 2, 178, x + 3 + sw, 173, 1, 0xFF3F9A38);
            if (h % 3 == 0) {
                px.circle(c, x + 6, 175, 1.6f, h % 2 == 0 ? 0xFFFF8AB0 : 0xFFFFFFFF);
                px.circle(c, x + 6, 175, 0.6f, 0xFFFFD43B);
            }
        }
    }

    // ---------------------------------------------------------------- texts and HUD

    private void pops(Canvas c, Pix px, FarmRideStage f, int w, float cam) {
        for (FarmRideStage.Pop p : f.pops) {
            float x = Math.max(28, Math.min(w - 28, sx(p.x, cam)));
            px.text(c, p.text, x, p.y - p.t * 24, 1, p.color);
        }
    }

    private void label(Canvas c, Pix px, FarmRideStage f, int w) {
        if (f.labelT <= 0) return;
        float u = f.labelT / 2.6f;
        float y = 40 + (1f - u) * -6f;
        px.text(c, FarmRideStage.EN[f.labelKind], w / 2f, y, 2, 0xFFFFFFFF);
        px.text(c, FarmRideStage.ES[f.labelKind], w / 2f, y + 17, 1, 0xFFFFE04A);
    }

    private void hud(Canvas c, Pix px, FarmRideStage f, int w) {
        px.sprite(c, px.coin, 4, 3, 1);
        px.text(c, "x" + f.game.coins, 28, 4, 1, 0xFFFFE04A);
        float bw = Math.min(150, w - 130);
        float bx = (w - bw) / 2f - 10 + 14;
        px.box(c, bx, 6, bw, 5, 0xFF5A4A3A);
        px.rect(c, bx, 6, bw * f.progress(), 5, 0xFF59C36A);
        px.rect(c, bx + bw - 1, 3, 2, 11, 0xFFFFFFFF);
        for (FarmRideStage.Gate g : f.gates) px.rect(c, bx + bw * (g.x / f.endX) - 0.5f, 4, 1, 9, g.open ? 0xFF59C36A : 0xFFD8A020);
        float mx = bx + bw * f.progress();
        px.ball(c, mx, 8.5f, 3, f.vehicle == FarmRideStage.TRACTOR ? 0xFF3FA84A : 0xFFB8793F);
    }

    private void controls(Canvas c, Pix px, FarmRideStage f, int w) {
        // the bell button, always there, pulsing when the gate is near
        FarmRideStage.Gate g = f.gateAhead(190f);
        float pulse = (float) Math.abs(Math.sin(f.time * 5));
        float bx = w - 25, by = 51;
        FarmRideArt.bell(px, c, bx, by, f.honkT > 0 ? (float) Math.sin(f.time * 40) : 0f);
        if (g != null && f.honkT <= 0) {
            px.circle(c, bx, by, 17 + pulse * 3, 0x33FFE04A);
            px.hand(c, bx - 2, by + 14 - pulse * 3);
        }
        boolean show = f.time < 6f || (f.idle > 2.5f && !f.finished());
        if (!show || f.hold) return;
        float rx = w * 0.75f, lx = w * 0.25f;
        px.rect(c, w / 2f, 168, w / 2f, 12, 0x30FFFFFF);
        px.rect(c, 0, 168, w / 2f, 12, 0x20FFFFFF);
        px.rect(c, w / 2f, 168, 1, 12, 0x55FFFFFF);
        float a = rx - 22 + pulse * 6;
        px.poly(c, Pix.OUTLINE, a - 1, 171, a + 19, 171, a + 19, 168, a + 33, 174, a + 19, 180, a + 19, 177, a - 1, 177);
        px.poly(c, 0xFF4CD860, a, 172, a + 20, 172, a + 20, 170, a + 31, 174, a + 20, 178, a + 20, 176, a, 176);
        px.hand(c, rx + 20, 160 - pulse * 3);
        // hop arrow: up
        float ux = lx, uy = 170 - pulse * 3;
        px.poly(c, Pix.OUTLINE, ux - 8, uy + 6, ux, uy - 5, ux + 8, uy + 6, ux + 4, uy + 6, ux + 4, uy + 11, ux - 4, uy + 11, ux - 4, uy + 6);
        px.poly(c, 0xFFFFD43B, ux - 6, uy + 5, ux, uy - 3, ux + 6, uy + 5, ux + 3, uy + 5, ux + 3, uy + 10, ux - 3, uy + 10, ux - 3, uy + 5);
        px.hand(c, lx + 16, 156 + pulse * 2);
    }
}
