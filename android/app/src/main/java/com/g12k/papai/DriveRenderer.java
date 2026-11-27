package com.g12k.papai;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;

/**
 * Draws the vehicle courses: each segment is projected to the screen (classic pseudo 3D), from near to far for the
 * ground and from far to near for the sprites, so hills hide what is behind them. Things in the air (birds, balloons,
 * coins in the sky, clouds) are lifted by their height and are not hidden by hills.
 */
final class DriveRenderer {
    private static final int GRASS_A = 0xFF73BF2E, GRASS_B = 0xFF65B026, ROAD_A = 0xFF6B6F76, ROAD_B = 0xFF63676E;
    private static final int RUMBLE_A = 0xFFE53935, RUMBLE_B = 0xFFFFFFFF, LANE = 0xFFFFFFFF;
    private static final int FIELD_A = 0xFF8CCB3C, FIELD_B = 0xFF5FAE36, RIVER_A = 0xFF3D9BE0, RIVER_B = 0xFF4AA8EA,
            SAND = 0xFFE6D08A, RUNWAY = 0xFF55595F;
    private static final int DIRT_A = 0xFFB07A44, DIRT_B = 0xFFA3703C, DIRT_EDGE = 0xFF7A5230, WOOD_A = 0xFF4E9A2E, WOOD_B = 0xFF468C29;
    // a plane's middle sits about this high above its wheels (world units): things in the sky are centered here
    private static final float PLANE_MID = 210f;

    final Bitmap[] cars = new Bitmap[3];
    private final Bitmap[] policeFront = new Bitmap[2];
    private final Bitmap[] policeRear = new Bitmap[2];
    private final Bitmap fuscaRear;
    private final Bitmap truckRear, jeepRear, planeRear, cone, ramp, tree, lamp, lightRed, lightGreen, school, airport,
            mountain, balloon, cloud, rock, ticket, sign, bush;
    private final Bitmap[] houses = new Bitmap[2];
    private final Bitmap[] buildings = new Bitmap[2];
    private final Bitmap[] birds = new Bitmap[2];
    private final Renderer r;
    private final Path path = new Path();
    private final Rect dst = new Rect();
    private final Paint p;
    private final Paint bmp;

    DriveRenderer(Resources res, Renderer r) {
        this.r = r;
        this.p = r.p;
        this.bmp = r.bmp;
        cars[0] = Renderer.load(res, R.drawable.car_0);
        cars[1] = Renderer.load(res, R.drawable.car_1);
        cars[2] = Renderer.load(res, R.drawable.car_2);
        truckRear = Renderer.load(res, R.drawable.truck_rear);
        fuscaRear = Renderer.load(res, R.drawable.fusca_rear);
        policeFront[0] = Renderer.load(res, R.drawable.police_front_0);
        policeFront[1] = Renderer.load(res, R.drawable.police_front_1);
        policeRear[0] = Renderer.load(res, R.drawable.police_rear_0);
        policeRear[1] = Renderer.load(res, R.drawable.police_rear_1);
        jeepRear = Renderer.load(res, R.drawable.jeep_rear);
        planeRear = Renderer.load(res, R.drawable.plane_rear);
        cone = Renderer.load(res, R.drawable.cone);
        ramp = Renderer.load(res, R.drawable.ramp);
        tree = Renderer.load(res, R.drawable.tree_d);
        lamp = Renderer.load(res, R.drawable.lamp_d);
        lightRed = Renderer.load(res, R.drawable.light_red);
        lightGreen = Renderer.load(res, R.drawable.light_green);
        school = Renderer.load(res, R.drawable.school_d);
        airport = Renderer.load(res, R.drawable.airport);
        mountain = Renderer.load(res, R.drawable.mountain);
        balloon = Renderer.load(res, R.drawable.balloon);
        cloud = Renderer.load(res, R.drawable.cloud_d);
        rock = Renderer.load(res, R.drawable.rock);
        ticket = Renderer.load(res, R.drawable.ticket);
        sign = Renderer.load(res, R.drawable.sign_plane);
        bush = Renderer.load(res, R.drawable.bush_d);
        birds[0] = Renderer.load(res, R.drawable.bird_0);
        birds[1] = Renderer.load(res, R.drawable.bird_1);
        houses[0] = Renderer.load(res, R.drawable.house_d0);
        houses[1] = Renderer.load(res, R.drawable.house_d1);
        buildings[0] = Renderer.load(res, R.drawable.building_d0);
        buildings[1] = Renderer.load(res, R.drawable.building_d1);
    }

    void draw(Canvas c, Game g, Drive d) {
        int w = g.viewW, h = Game.H;
        float half = w / 2f, halfH = h / 2f;
        sky(c, w, d);

        int n = d.segs.size();
        int base = d.segIndex(d.z);
        Drive.Seg baseSeg = d.segs.get(base);
        float basePercent = (d.z % Drive.SEG) / Drive.SEG;
        float camY = d.playerY() + d.camHeight();
        float camX = d.playerX * Drive.ROAD_W;
        float x = 0, dx = -(baseSeg.curve * basePercent);
        float maxy = h;

        for (int i = 0; i < Drive.DRAW; i++) {
            int idx = base + i;
            if (idx >= n) break;
            Drive.Seg s = d.segs.get(idx);
            float z1 = idx * Drive.SEG - d.z, z2 = (idx + 1) * Drive.SEG - d.z;
            s.clip = maxy;
            s.visible = false;
            s.scale = z1 > 1 ? Drive.CAM_DEPTH / z1 : 0;
            if (z1 <= Drive.CAM_DEPTH) {
                x += dx;
                dx += s.curve;
                continue;
            }
            float sc2 = Drive.CAM_DEPTH / z2;
            float sx1 = half + s.scale * (x - camX) * half;
            float sy1 = halfH - s.scale * (s.y1 - camY) * halfH;
            float sw1 = s.scale * Drive.ROAD_W * half;
            float sx2 = half + sc2 * (x + dx - camX) * half;
            float sy2 = halfH - sc2 * (s.y2 - camY) * halfH;
            float sw2 = sc2 * Drive.ROAD_W * half;
            s.sx = sx1;
            s.sy = sy1;
            s.sw = sw1;
            x += dx;
            dx += s.curve;
            if (sy2 >= sy1 || sy2 >= maxy) continue;
            s.visible = true;
            if (sy1 > h + 40 && sy2 > h) continue; // far below the screen (seen from the plane)
            segment(c, w, idx, d, sx1, sy1, sw1, sx2, sy2, sw2);
            maxy = sy2;
        }

        // sprites, far to near; from the plane, things already behind it are not drawn (they would fill the screen)
        int behind = d.kind == Drive.PLANE ? d.segIndex(d.z + Drive.PLAYER_Z) : 0;
        for (int i = Drive.DRAW - 1; i > 0; i--) {
            int idx = base + i;
            if (idx >= n || idx < behind) continue;
            Drive.Seg s = d.segs.get(idx);
            if (s.scale <= 0) continue;
            for (Drive.Item it : s.items) {
                if (it.gone) continue;
                float sx = s.sx + s.scale * it.offset * Drive.ROAD_W * half;
                item(c, w, d, it, s, sx, half, halfH);
            }
            for (Drive.Traffic t : d.traffic) {
                if (d.segIndex(t.z) != idx) continue;
                float sx = s.sx + s.scale * t.offset * Drive.ROAD_W * half;
                sprite(c, w, cars[t.color], 480, s, sx, half, 0);
            }
        }

        if (d.police == Drive.P_STOPPED) pulledOver(c, g, d, half);
        if (d.kind == Drive.PLANE) plane(c, g, d, half);
        else vehicle(c, g, d, half, baseSeg);
        effects(c, g, d, w);
        if (d.police != Drive.P_NONE) police(c, g, d, w);
        signals(c, g, d, half);
        banner(c, g, d, w);
    }

    private void sky(Canvas c, int w, Drive d) {
        if (!r.weatherSky(c, d.game, w, 84)) {
            c.drawColor(Renderer.SKY);
            r.rect(c, 0, 0, w, 12, Renderer.SKY_HI);
        }
        float off = d.skyOffset * 400;
        for (int k = (int) Math.floor(off / 26) - 1; k < off / 26 + w / 26f + 2; k++) {
            float cx = k * 26 - off;
            p.setColor(Renderer.CLOUD);
            c.drawCircle(cx, 70, 11 + Math.floorMod(k * 7, 8), p);
        }
        r.rect(c, 0, 70, w, 14, Renderer.CLOUD);
        float cOff = d.skyOffset * 700;
        if (d.cityCar()) { // city skyline
            for (int k = (int) Math.floor(cOff / 20) - 1; k < cOff / 20 + w / 20f + 2; k++) {
                float bx = k * 20 - cOff;
                int bh = 8 + Math.floorMod(k * 37, 16);
                r.rect(c, bx, 92 - bh, 18, bh, Renderer.CITY);
            }
        } else { // far blue mountains (plane) or green hills (jeep)
            int color = d.kind == Drive.PLANE ? 0xFF7FA6C9 : 0xFF5DA83A;
            p.setColor(color);
            for (int k = (int) Math.floor(cOff / 34) - 1; k < cOff / 34 + w / 34f + 2; k++) {
                float bx = k * 34 - cOff;
                int bh = 10 + Math.floorMod(k * 53, 14);
                path.reset();
                path.moveTo(bx - 24, 92);
                path.lineTo(bx, 92 - bh);
                path.lineTo(bx + 24, 92);
                path.close();
                c.drawPath(path, p);
            }
        }
        int ground = d.kind == Drive.PLANE ? FIELD_A : d.kind == Drive.JEEP ? WOOD_A : GRASS_A;
        r.rect(c, 0, 90, w, Game.H - 90, ground);
    }

    private void segment(Canvas c, int w, int idx, Drive d, float x1, float y1, float w1, float x2, float y2, float w2) {
        boolean light = (idx / 3) % 2 == 0;
        if (d.kind == Drive.PLANE) {
            planeGround(c, w, idx, d, light, x1, y1, w1, x2, y2, w2);
            return;
        }
        boolean jeep = d.kind == Drive.JEEP;
        r.rect(c, 0, y2, w, y1 - y2 + 1, jeep ? (light ? WOOD_A : WOOD_B) : (light ? GRASS_A : GRASS_B));
        float r1 = w1 / 6, r2 = w2 / 6;
        int edge = jeep ? DIRT_EDGE : (light ? RUMBLE_A : RUMBLE_B);
        poly(c, x1 - w1 - r1, y1, x1 - w1, y1, x2 - w2, y2, x2 - w2 - r2, y2, edge);
        poly(c, x1 + w1 + r1, y1, x1 + w1, y1, x2 + w2, y2, x2 + w2 + r2, y2, edge);
        poly(c, x1 - w1, y1, x1 + w1, y1, x2 + w2, y2, x2 - w2, y2, jeep ? (light ? DIRT_A : DIRT_B) : (light ? ROAD_A : ROAD_B));
        if (idx == d.lightSeg || idx == d.lightSeg + 1) {
            poly(c, x1 - w1, y1, x1 + w1, y1, x2 + w2, y2, x2 - w2, y2, 0xFFF2F2F2); // stop line
        } else if (jeep) { // two darker tire tracks
            float l1 = w1 / 14, l2 = w2 / 14;
            for (int k = -1; k <= 1; k += 2) {
                float c1 = x1 + k * w1 / 2.2f, c2 = x2 + k * w2 / 2.2f;
                poly(c, c1 - l1, y1, c1 + l1, y1, c2 + l2, y2, c2 - l2, y2, DIRT_EDGE);
            }
        } else if (light) {
            float l1 = w1 / 28, l2 = w2 / 28;
            for (int k = -1; k <= 1; k += 2) {
                float c1 = x1 + k * w1 / 3, c2 = x2 + k * w2 / 3;
                poly(c, c1 - l1, y1, c1 + l1, y1, c2 + l2, y2, c2 - l2, y2, LANE);
            }
        }
    }

    /** Under the plane: fields and a winding river, and the runway at both ends. */
    private void planeGround(Canvas c, int w, int idx, Drive d, boolean light, float x1, float y1, float w1, float x2, float y2, float w2) {
        r.rect(c, 0, y2, w, y1 - y2 + 1, (idx / 6) % 2 == 0 ? FIELD_A : FIELD_B);
        if (d.isRunway(idx)) {
            poly(c, x1 - w1 * 1.1f, y1, x1 + w1 * 1.1f, y1, x2 + w2 * 1.1f, y2, x2 - w2 * 1.1f, y2, RUNWAY);
            float e1 = w1 / 30, e2 = w2 / 30;
            for (int k = -1; k <= 1; k += 2) {
                float c1 = x1 + k * w1, c2 = x2 + k * w2;
                poly(c, c1 - e1, y1, c1 + e1, y1, c2 + e2, y2, c2 - e2, y2, LANE);
            }
            if (light) poly(c, x1 - e1, y1, x1 + e1, y1, x2 + e2, y2, x2 - e2, y2, LANE);
            return;
        }
        float k1 = w1 * 0.8f, k2 = w2 * 0.8f, b1 = w1 / 8, b2 = w2 / 8;
        poly(c, x1 - k1 - b1, y1, x1 + k1 + b1, y1, x2 + k2 + b2, y2, x2 - k2 - b2, y2, SAND);
        poly(c, x1 - k1, y1, x1 + k1, y1, x2 + k2, y2, x2 - k2, y2, light ? RIVER_A : RIVER_B);
    }

    private void poly(Canvas c, float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, int color) {
        path.reset();
        path.moveTo(ax, ay);
        path.lineTo(bx, by);
        path.lineTo(cx, cy);
        path.lineTo(dx, dy);
        path.close();
        p.setColor(color);
        c.drawPath(path, p);
    }

    private void item(Canvas c, int w, Drive d, Drive.Item it, Drive.Seg s, float sx, float half, float halfH) {
        boolean sky = d.kind == Drive.PLANE;
        switch (it.kind) {
            case Drive.I_COIN:
                if (sky) air(c, w, r.coin, 160, s, sx, half, halfH, it.height + PLANE_MID);
                else sprite(c, w, r.coin, 140, s, sx, half, 0.6f);
                break;
            case Drive.I_FRUIT: sprite(c, w, r.fruit[it.variant + (s.index % 2) * 2], 170, s, sx, half, 0.6f); break;
            case Drive.I_TICKET: {
                float bob = (float) Math.sin(d.time * 6 + s.index) * 0.15f;
                sprite(c, w, ticket, 200, s, sx, half, 0.9f + bob);
                break;
            }
            case Drive.I_CONE: sprite(c, w, cone, 190, s, sx, half, 0); break;
            case Drive.I_ROCK: sprite(c, w, rock, 300, s, sx, half, 0); break;
            case Drive.I_RAMP: sprite(c, w, ramp, 520, s, sx, half, 0); break;
            case Drive.I_BOOST: boostPad(c, s, sx, half, d.time); break;
            case Drive.I_MOUNTAIN: sprite(c, w, mountain, 1450, s, sx, half, 0); break;
            case Drive.I_PEAK: sprite(c, w, mountain, 2800, s, sx, half, 0); break;
            case Drive.I_BIRD: {
                int frame = ((int) (d.time * 8 + it.phase)) % 2;
                air(c, w, birds[frame], 300, s, sx, half, halfH, it.height + PLANE_MID);
                break;
            }
            case Drive.I_BALLOON: air(c, w, balloon, 480, s, sx, half, halfH, it.height + PLANE_MID); break;
            case Drive.I_CLOUD: air(c, w, cloud, 1600, s, sx, half, halfH, it.height); break;
            case Drive.I_TREE: sprite(c, w, tree, 760, s, sx, half, 0); break;
            case Drive.I_BUSH: sprite(c, w, bush, 500, s, sx, half, 0); break;
            case Drive.I_HOUSE: sprite(c, w, houses[it.variant], 1300, s, sx, half, 0); break;
            case Drive.I_BUILDING: sprite(c, w, buildings[it.variant], 1000, s, sx, half, 0); break;
            case Drive.I_LAMP: sprite(c, w, lamp, 230, s, sx, half, 0); break;
            case Drive.I_LIGHT: sprite(c, w, d.lightGreen ? lightGreen : lightRed, 340, s, sx, half, 0); break;
            case Drive.I_SCHOOL: sprite(c, w, school, 3400, s, sx, half, 0); break;
            case Drive.I_AIRPORT: sprite(c, w, airport, 3000, s, sx, half, 0); break;
            case Drive.I_SIGN: sprite(c, w, sign, 330, s, sx, half, 0); break;
            default: break;
        }
    }

    /** Draws a sprite standing on the road at a segment, cut where a hill in front hides it. lift: fraction of its height above the road. */
    private void sprite(Canvas c, int w, Bitmap b, float worldW, Drive.Seg s, float sx, float half, float lift) {
        float dw = worldW * s.scale * half;
        if (dw < 1 || dw > w * 3) return;
        float dh = dw * b.getHeight() / b.getWidth();
        float top = s.sy - dh - dh * lift;
        if (top >= s.clip) return;
        dst.set(Math.round(sx - dw / 2), Math.round(top), Math.round(sx + dw / 2), Math.round(top + dh));
        if (dst.right < 0 || dst.left > w) return;
        c.save();
        c.clipRect(0, 0, w, s.clip);
        c.drawBitmap(b, null, dst, bmp);
        c.restore();
    }

    /** Draws a sprite floating in the air, centered at a height (world units) above the ground of its segment. */
    private void air(Canvas c, int w, Bitmap b, float worldW, Drive.Seg s, float sx, float half, float halfH, float height) {
        float dw = worldW * s.scale * half;
        if (dw < 1 || dw > w * 3) return;
        float dh = dw * b.getHeight() / b.getWidth();
        float cy = s.sy - s.scale * height * halfH;
        dst.set(Math.round(sx - dw / 2), Math.round(cy - dh / 2), Math.round(sx + dw / 2), Math.round(cy + dh / 2));
        if (dst.right < 0 || dst.left > w || dst.bottom < 0 || dst.top > Game.H) return;
        c.drawBitmap(b, null, dst, bmp);
    }

    private void boostPad(Canvas c, Drive.Seg s, float sx, float half, float time) {
        float dw = 520 * s.scale * half;
        if (dw < 2 || s.sy > s.clip + 2) return;
        float dh = Math.max(2, dw * 0.22f);
        r.rect(c, sx - dw / 2, s.sy - dh, dw, dh, 0xFF1FA9C9);
        int on = ((int) (time * 10)) % 3;
        for (int i = 0; i < 3; i++) {
            float ax = sx - dw / 2 + dw * (0.2f + i * 0.25f);
            r.rect(c, ax, s.sy - dh, Math.max(1, dw * 0.1f), dh, i == on ? 0xFFFFFFFF : 0xFF29E0FF);
        }
    }

    /** The pickup or the jeep, seen from behind at the bottom of the screen. */
    private void vehicle(Canvas c, Game g, Drive d, float half, Drive.Seg here) {
        boolean jeep = d.kind == Drive.JEEP, fusca = d.kind == Drive.FUSCA;
        Bitmap b = jeep ? jeepRear : fusca ? fuscaRear : truckRear;
        float k = jeep || fusca ? 1.6f : 1.45f;
        float tw = b.getWidth() * k, th = b.getHeight() * k;
        float steer = (Drive.LANES[d.lane] - d.playerX) * 50 - here.curve * 3;
        int rattle = jeep ? 12 : 18;
        float bounce = d.speed > 100 && ((int) (d.time * rattle)) % 2 == 0 ? (jeep ? 2 : 1) : 0;
        float cx = half + steer, bottom = Game.H - 3 - d.jumpY + bounce;
        r.oval(c, half + steer, Game.H - 3, tw / 2 - d.jumpY / 6, 3, 0x66000000);
        if (d.boostTime > 0) { // exhaust flames
            float f = ((int) (d.time * 20)) % 2 == 0 ? 6 : 3;
            r.rect(c, cx - 14, bottom - 2, 5, f, 0xFFFF9C2A);
            r.rect(c, cx + 9, bottom - 2, 5, f, 0xFFFF9C2A);
        }
        if (jeep && d.speed > 600) { // dust from the dirt road
            p.setColor(0xAAD8B88A);
            float t = (d.time * 6) % 1f;
            c.drawCircle(cx - tw / 2 + 2 - t * 6, bottom - 2 - t * 5, 2 + t * 4, p);
            c.drawCircle(cx + tw / 2 - 2 + t * 6, bottom - 2 - t * 5, 2 + t * 4, p);
        }
        c.save();
        if (d.spinTime > 0) c.rotate((float) Math.sin(d.time * 30) * 14, cx, bottom - th / 2);
        if (jeep) riders(c, g, d, cx - tw / 2, bottom - th, k);
        dst.set(Math.round(cx - tw / 2), Math.round(bottom - th), Math.round(cx + tw / 2), Math.round(bottom));
        c.drawBitmap(b, null, dst, bmp);
        if (!jeep) cabin(c, g, d, cx - tw / 2, bottom - th, k, fusca);
        c.restore();
        if (d.spinTime > 0) { // skid smoke
            p.setColor(0xCCFFFFFF);
            float t = (d.time * 9) % 1f;
            c.drawCircle(cx - tw / 2 - 2, bottom - 4 - t * 6, 3 + t * 3, p);
            c.drawCircle(cx + tw / 2 + 2, bottom - 4 - t * 6, 3 + t * 3, p);
            r.dizzy(c, g, cx, bottom - th - 4);
        }
    }

    // hair colors seen from behind, in the order of Game.C_*
    private static final int[] HAIR = {0xFF28201C, 0xFFF0CE78, 0xFF1C1A1E, 0xFF54341F, 0xFFECECEC, 0xFF964228, 0xFF6E4628, 0xFFB27C4A, 0xFF6E4628};
    private static final int KID_HAIR = 0xFF7A4A26, BOW = 0xFFDE202C;

    /** The heads of who is in the open jeep, seen from behind: the companion drives, the boy sits beside (Beatriz in the middle). */
    private void riders(Canvas c, Game g, Drive d, float left, float top, float k) {
        float jig = ((int) (d.time * 8)) % 2 == 0 ? 0 : k * 0.6f; // bumpy dirt road
        head(c, left + 13 * k, top + 13 * k - jig, 5.2f * k, HAIR[g.companion], g.companion == Game.C_BIA);
        if (g.companion == Game.C_TRIO) head(c, left + 21 * k, top + 14 * k, 4.2f * k, HAIR[Game.C_BIA], true);
        head(c, left + 29 * k, top + 14 * k + jig, 4.4f * k, KID_HAIR, false);
    }

    /** The heads seen through the rear window of the pickup or the little green car, behind a light glass tint. */
    private void cabin(Canvas c, Game g, Drive d, float left, float top, float k, boolean fusca) {
        // window box in sprite pixels: pickup (7..38, 3..10), little car (12..27, 4..13)
        float wl = fusca ? 12 : 7, wr = fusca ? 27 : 38, wt = fusca ? 4 : 3, wb = fusca ? 13 : 10;
        c.save();
        c.clipRect(left + wl * k, top + wt * k, left + wr * k, top + wb * k);
        float jig = d.speed > 100 && ((int) (d.time * 6)) % 2 == 0 ? k * 0.4f : 0;
        float bottom = top + (wb + 1) * k;
        boolean trio = g.companion == Game.C_TRIO;
        float a = fusca ? 15.5f : 14, m = fusca ? 19.5f : 22.5f, b = fusca ? 23.5f : 31;
        head(c, left + a * k, bottom - jig, (fusca ? 3.4f : 3.8f) * k, HAIR[g.companion], g.companion == Game.C_BIA);
        if (trio) head(c, left + m * k, bottom, 3f * k, HAIR[Game.C_BIA], true);
        head(c, left + b * k, bottom + jig, (fusca ? 3f : 3.3f) * k, KID_HAIR, false);
        p.setColor(0x3390D8F0);
        c.drawRect(left + wl * k, top + wt * k, left + wr * k, top + wb * k, p);
        c.restore();
    }

    private void head(Canvas c, float cx, float bottom, float r, int hair, boolean bow) {
        float cy = bottom - r;
        p.setColor(Renderer.OUTLINE);
        c.drawCircle(cx, cy, r + 1, p);
        p.setColor(0xFFE8B48C); // ears and neck
        c.drawRect(cx - r - 1, cy, cx + r + 1, cy + r * 0.45f, p);
        c.drawRect(cx - r * 0.45f, cy, cx + r * 0.45f, bottom + 1, p);
        p.setColor(hair);
        c.drawCircle(cx, cy, r, p);
        if (bow) {
            p.setColor(BOW);
            c.drawRect(cx + r * 0.2f, cy - r - 1, cx + r + 1, cy - r * 0.3f, p);
        }
    }

    /** The plane: on the runway its wheels touch the ground, in the air it banks into the turns and lane changes. */
    private void plane(Canvas c, Game g, Drive d, float half) {
        float k = 1.7f;
        float pw = planeRear.getWidth() * k, ph = planeRear.getHeight() * k;
        float wheels = Game.H / 2f + Drive.PLANE_CAM / Drive.CAM_H * Game.H / 2f; // where the plane's height projects
        float shift = (Drive.LANES[d.lane] - d.playerX) * 40;
        float cx = half + shift;
        float bob = d.altitude > 0 ? (float) Math.sin(d.time * 3) * 2 : 0;
        float bottom = wheels + 4 + bob;
        float ground = Game.H / 2f + (d.altitude + Drive.PLANE_CAM) / Drive.CAM_H * Game.H / 2f;
        if (ground < Game.H + 4) r.oval(c, cx, Math.min(Game.H - 2, ground + 3), pw / 2 * (1 - d.altitude / Drive.CRUISE * 0.6f), 3, 0x55000000);
        float bank = (Drive.LANES[d.lane] - d.playerX) * 55 + d.segs.get(d.segIndex(d.z + Drive.PLAYER_Z)).curve * 3;
        if (d.spinTime > 0) bank += (float) Math.sin(d.time * 26) * 18;
        c.save();
        c.rotate(bank, cx, bottom - ph / 2);
        dst.set(Math.round(cx - pw / 2), Math.round(bottom - ph), Math.round(cx + pw / 2), Math.round(bottom));
        c.drawBitmap(planeRear, null, dst, bmp);
        // spinning propeller blur in the middle
        p.setColor(((int) (d.time * 30)) % 2 == 0 ? 0x88FFFFFF : 0x44FFFFFF);
        c.drawCircle(cx, bottom - ph * 0.45f, 10, p);
        c.restore();
        if (d.altitude > 0 && d.speed > 3000) { // wing tip trails
            p.setColor(0x99FFFFFF);
            float t = (d.time * 5) % 1f;
            c.drawRect(cx - pw / 2 + 1, bottom - ph * 0.36f + t * 8, cx - pw / 2 + 3, bottom - ph * 0.36f + t * 8 + 6, p);
            c.drawRect(cx + pw / 2 - 3, bottom - ph * 0.36f + t * 8, cx + pw / 2 - 1, bottom - ph * 0.36f + t * 8 + 6, p);
        }
        if (d.spinTime > 0) r.dizzy(c, g, cx, bottom - ph - 2);
    }

    private void effects(Canvas c, Game g, Drive d, int w) {
        if (d.boostTime > 0) { // speed lines
            p.setColor(0xAAFFFFFF);
            for (int i = 0; i < 10; i++) {
                double a = (i * 0.63 + d.time * 0.7) % (Math.PI * 2);
                float k = (float) ((d.time * 3 + i * 0.37) % 1.0);
                float cx = w / 2f + (float) Math.cos(a) * (40 + k * 200);
                float cy = 90 + (float) Math.sin(a) * (20 + k * 90);
                c.drawRect(cx, cy, cx + 6 + k * 10, cy + 1, p);
            }
        }
        for (Drive.Fx f : d.fx) {
            if (f.kind == 0) r.sprite(c, r.star, f.x - 3, f.y - 3);
            else if (f.kind == 2) { // feathers
                p.setColor(0xFFFFFFFF);
                c.drawRect(f.x, f.y, f.x + 3, f.y + 1, p);
            } else {
                Bitmap b = f.kind == 3 ? rock : cone;
                c.save();
                c.rotate(f.life * 900, f.x, f.y);
                r.sprite(c, b, f.x - b.getWidth() / 2f, f.y - b.getHeight() / 2f);
                c.restore();
            }
        }
        if (d.hintTime > 0 && ((int) (d.time * 4)) % 2 == 0) { // tap left or right
            arrow(c, 14 + g.safeL, 100, -1);
            arrow(c, w - 14 - g.safeR, 100, 1);
        }
    }

    private void arrow(Canvas c, float x, float y, int dir) {
        path.reset();
        path.moveTo(x + dir * 10, y);
        path.lineTo(x - dir * 6, y - 13);
        path.lineTo(x - dir * 6, y + 13);
        path.close();
        p.setColor(0xCC2B1D1A);
        c.drawPath(path, p);
        path.reset();
        path.moveTo(x + dir * 7, y);
        path.lineTo(x - dir * 4, y - 9);
        path.lineTo(x - dir * 4, y + 9);
        path.close();
        p.setColor(0xEEFFD23A);
        c.drawPath(path, p);
    }

    private void signals(Canvas c, Game g, Drive d, float half) {
        if (!d.cityCar()) return;
        float pz = d.z + Drive.PLAYER_Z, light = d.lightSeg * Drive.SEG;
        boolean near = pz > light - 45 * Drive.SEG && pz < light + 4 * Drive.SEG;
        if (!near) return;
        if (!d.lightGreen || d.speed < d.maxSpeed * 0.5f) r.bigSignal(c, half, 46, d.lightGreen, false, false, g.time);
    }

    /** Police chase: red and blue flashes on the screen edges and the police car growing in the rear view mirror. */
    private void police(Canvas c, Game g, Drive d, int w) {
        int on = ((int) (d.time * 6)) % 2;
        int left = on == 0 ? 0x88FF3030 : 0x883060FF, right = on == 0 ? 0x883060FF : 0x88FF3030;
        r.rect(c, 0, 0, 4, Game.H, left);
        r.rect(c, w - 4, 0, 4, Game.H, right);
        if (d.police != Drive.P_CHASE) return;
        float mw = 64, mh = 30, mx = w / 2f - mw / 2, my = 20;
        r.rf.set(mx - 2, my - 2, mx + mw + 2, my + mh + 2);
        p.setColor(Renderer.OUTLINE);
        c.drawRoundRect(r.rf, 8, 8, p);
        r.rf.set(mx, my, mx + mw, my + mh);
        p.setColor(Renderer.SKY);
        c.drawRoundRect(r.rf, 7, 7, p);
        r.rect(c, mx + 4, my + mh * 0.55f, mw - 8, mh * 0.45f - 2, ROAD_A);
        float near = Math.max(0, Math.min(1, 1 - d.policeGap)); // 1 = right behind you
        float pw = 18 + near * 40, ph = pw * 32 / 44f;
        c.save();
        c.clipRect(mx + 2, my + 2, mx + mw - 2, my + mh - 2);
        dst.set(Math.round(w / 2f - pw / 2), Math.round(my + mh - 2 - ph), Math.round(w / 2f + pw / 2), Math.round(my + mh - 2));
        c.drawBitmap(policeFront[on], null, dst, bmp);
        c.restore();
        // how far the police is: a bar that fills up as you get away
        float bw = mw - 8;
        r.rect(c, mx + 4, my + mh + 4, bw, 4, Renderer.OUTLINE);
        r.rect(c, mx + 5, my + mh + 5, (bw - 2) * Math.max(0, Math.min(1, d.policeGap)), 2, 0xFF35C759);
    }

    /** The car is stopped and the police car parks beside it. */
    private void pulledOver(Canvas c, Game g, Drive d, float half) {
        int on = ((int) (d.time * 6)) % 2;
        float k = Math.min(1f, d.policeTime / 1.2f);
        float pw = policeRear[0].getWidth() * 1.45f, ph = policeRear[0].getHeight() * 1.45f;
        float cx = half + 70 + (1 - k) * 80, bottom = Game.H - 8;
        dst.set(Math.round(cx - pw / 2), Math.round(bottom - ph), Math.round(cx + pw / 2), Math.round(bottom));
        c.drawBitmap(policeRear[on], null, dst, bmp);
    }

    /** Big word in the middle of the sky: AVIÃO!, AEROPORTO!, DECOLAR!, POUSO!, JIPE! */
    private void banner(Canvas c, Game g, Drive d, int w) {
        if (d.bannerTime <= 0 || d.banner == null) return;
        float pop = Math.min(1f, (1.6f - d.bannerTime) * 6);
        int scale = pop < 1 ? 2 : 3;
        float y = 30 - (float) Math.abs(Math.sin(d.time * 5)) * 3;
        r.font.drawCentered(c, d.banner, w / 2f, y, scale, 0xFFFFD23A, Renderer.OUTLINE);
    }
}
