package com.g12k.papai;

import android.graphics.Canvas;

/**
 * The pictures of the chapter map, drawn only with Pix shapes (flat pixel art in 16 bits, soft shapes on the 32 bit canvas):
 * the backdrop of each chapter theme (sky, far landmarks, ground, little scenery) and the icons on the level pads.
 */
final class MapArt {
    private static final int OUT = Pix.OUTLINE, WHITE = Pix.WHITE;

    /** The colors of one chapter: sky top and bottom, ground, ground shade, the dirt path and its lit dots. */
    static final class Theme {
        final int skyTop, skyBottom, ground, shade, path, pathEdge;
        final boolean night;

        Theme(int skyTop, int skyBottom, int ground, int shade, int path, int pathEdge, boolean night) {
            this.skyTop = skyTop;
            this.skyBottom = skyBottom;
            this.ground = ground;
            this.shade = shade;
            this.path = path;
            this.pathEdge = pathEdge;
            this.night = night;
        }
    }

    private static final Theme[] THEMES = {
        new Theme(0xFF6CC8F5, 0xFFC4ECFF, 0xFF7CCB4A, 0xFF5BA83A, 0xFFE8C07A, 0xFFB58A4A, false), // 1 the neighborhood
        new Theme(0xFF7A62C9, 0xFFFFB067, 0xFFB5C957, 0xFF93A845, 0xFFD9A15C, 0xFF9C6A35, false), // 2 the farm at sunset
        new Theme(0xFF5CC4F2, 0xFFCDF2FF, 0xFFF3DC92, 0xFFDDC27A, 0xFFFFF3D0, 0xFFC9A860, false), // 3 the beach
        new Theme(0xFF101A44, 0xFF2D3F7E, 0xFF5B6684, 0xFF485270, 0xFFB9BCCB, 0xFF7E8296, true),  // 4 the big city at night
        new Theme(0xFF0B0C2A, 0xFF2A2366, 0xFFE6EEF8, 0xFFC4D2E6, 0xFFA9BEDB, 0xFF7088AE, true),  // 5 space and snow
    };

    static final float HORIZON = 38f;

    private MapArt() {
    }

    static Theme theme(int chapter) {
        return THEMES[Math.max(1, Math.min(THEMES.length, chapter)) - 1];
    }

    // ------------------------------------------------------------------ backdrop

    /** Sky, stars or clouds, two far landmarks of the chapter, hills, the ground and its scenery. */
    static void backdrop(Canvas c, Pix px, Chapter ch, MapLayout l, float t) {
        Theme th = theme(ch.number);
        int w = l.w;
        int bands = 6;
        for (int i = 0; i < bands; i++) {
            float y0 = HORIZON * i / bands;
            px.rect(c, 0, y0, w, HORIZON / bands + 1, mix(th.skyTop, th.skyBottom, i / (float) (bands - 1)));
        }
        if (th.night) {
            for (int i = 0; i < 26; i++) {
                float sx = (i * 53 + 17) % w, sy = 3 + (i * 29) % 30;
                boolean on = ((int) (t * 2 + i) % 5) != 0;
                px.rect(c, sx, sy, 1, 1, on ? 0xFFFFF6C0 : 0xFF8E96C8);
            }
            if (ch.number == 5) { // a ringed planet far away
                px.ball(c, w * 0.82f, 16, 6, 0xFFE08A5A);
                px.line(c, w * 0.82f - 11, 19, w * 0.82f + 11, 13, 1.5f, 0xFFFFD27A);
            } else {
                px.ball(c, w * 0.85f, 13, 6, 0xFFFFF1B0); // the moon
                px.circle(c, w * 0.85f + 3, 11, 5, th.skyTop);
            }
        } else {
            for (int i = 0; i < 3; i++) { // slow clouds
                float cx = ((i * 97 + t * 4) % (w + 60)) - 30, cy = 10 + i * 7;
                px.oval(c, cx, cy, 11, 4, 0xEEFFFFFF);
                px.oval(c, cx + 7, cy - 2, 7, 4, 0xEEFFFFFF);
            }
        }
        if (ch.landmarks.length > 0) LandmarkArt.draw(c, px, ch.landmarks[0], w * 0.56f, HORIZON, 0.32f, th.night);
        if (ch.landmarks.length > 1) LandmarkArt.draw(c, px, ch.landmarks[1], w * 0.08f, HORIZON, 0.26f, th.night);
        // hills on the horizon, then the ground
        for (int i = 0; i < 6; i++) px.oval(c, i * w / 5f, HORIZON + 4, w / 7f, 9, th.shade);
        px.rect(c, 0, HORIZON, w, Game.H - HORIZON, th.ground);
        for (int i = 0; i < 40; i++) { // grass tufts, sand grains, snow sparkles
            float gx = (i * 61 + 13) % w, gy = HORIZON + 8 + (i * 37) % (Game.H - HORIZON - 10);
            px.rect(c, gx, gy, 2, 1, th.shade);
        }
        if (ch.number == 3) sea(c, px, w, t);
        scenery(c, px, ch, l, t);
    }

    /** The beach: the sea at the bottom with moving waves. */
    private static void sea(Canvas c, Pix px, int w, float t) {
        px.rect(c, 0, 174, w, 6, 0xFF3BA7E0);
        for (int x = 0; x < w; x += 14) px.rect(c, x + (t * 6) % 14, 174, 6, 1, 0xFFE8FAFF);
    }

    /** Home on the left (the day starts and ends there), the school next to the ESCOLA pad, themed bits in between. */
    private static void scenery(Canvas c, Pix px, Chapter ch, MapLayout l, float t) {
        float gapY = (MapLayout.ROW1 + MapLayout.ROW2) / 2f + 2;
        home(c, px, l.padX(0) - 2, gapY + 8);
        int school = ch.indexOf(NodeKind.SCHOOL);
        float sx = school >= 0 ? l.padX(school) : -100;
        if (school >= 0) schoolHouse(c, px, sx, gapY + 8);
        float right = l.padX(l.topRow() - 1);
        for (float x = l.padX(0) + 30; x < right - 18; x += 34) {
            if (Math.abs(x - sx) < 24) continue;
            prop(c, px, ch.number, x, gapY + 6, (int) (x / 34));
        }
        for (float x = 16; x < l.w - 10; x += 52) prop(c, px, ch.number, x + 10, 138 - 2, (int) (x / 52) + 3); // the bottom edge
    }

    /** One little scenery piece of the chapter theme with its base at (x, base). */
    private static void prop(Canvas c, Pix px, int chapter, float x, float base, int variant) {
        switch (chapter) {
            case 2:
                if (variant % 2 == 0) { // a hay bale
                    px.roundBox(c, x - 6, base - 8, 12, 8, 3, 0xFFF1C84B);
                    px.rect(c, x - 4, base - 6, 8, 1, 0xFFC99A2A);
                } else { // a fence
                    for (int i = 0; i < 3; i++) px.picket(c, x - 7 + i * 6, base - 9, 2, 9, 0xFFFFF0D0);
                    px.rail(c, x - 8, base - 6, 16, 2, 0xFFFFF0D0);
                }
                break;
            case 3:
                if (variant % 2 == 0) { // a palm tree
                    px.box(c, x - 1, base - 14, 2, 14, 0xFFA8743A);
                    px.poly(c, 0xFF3FB34F, x, base - 15, x - 9, base - 11, x - 1, base - 17);
                    px.poly(c, 0xFF3FB34F, x, base - 15, x + 9, base - 11, x + 1, base - 17);
                    px.poly(c, 0xFF2E9A40, x, base - 16, x - 5, base - 21, x + 5, base - 21);
                } else { // a beach umbrella
                    px.line(c, x, base, x, base - 12, 1, 0xFF8A6A4A);
                    px.poly(c, 0xFFFF5A5A, x - 9, base - 11, x, base - 17, x + 9, base - 11);
                    px.poly(c, WHITE, x - 3, base - 11, x, base - 17, x + 3, base - 11);
                }
                break;
            case 4: { // a small building with lit windows
                int col = variant % 2 == 0 ? 0xFF3A4366 : 0xFF4A3D60;
                px.box(c, x - 6, base - 16, 12, 16, col);
                for (int r = 0; r < 3; r++) for (int k = 0; k < 2; k++) {
                    px.rect(c, x - 4 + k * 5, base - 14 + r * 5, 3, 3, (r + k + variant) % 3 == 0 ? 0xFF5C6488 : 0xFFFFE27A);
                }
                break;
            }
            case 5:
                if (variant % 2 == 0) { // a snowman
                    px.ball(c, x, base - 4, 4, WHITE);
                    px.ball(c, x, base - 10, 3, WHITE);
                    px.rect(c, x + 1, base - 10, 3, 1, 0xFFFF8A2A);
                } else { // a crater rock
                    px.oval(c, x, base - 3, 7, 3, 0xFFB5C4DA);
                    px.oval(c, x, base - 3, 4, 1.5f, 0xFF8FA2C0);
                }
                break;
            default:
                if (variant % 2 == 0) tree(c, px, x, base);
                else { // a bush with flowers
                    px.ball(c, x - 3, base - 4, 4, 0xFF4FB542);
                    px.ball(c, x + 3, base - 4, 4, 0xFF4FB542);
                    px.rect(c, x - 2, base - 6, 2, 2, 0xFFFF6FA0);
                    px.rect(c, x + 3, base - 7, 2, 2, 0xFFFFE04A);
                }
                break;
        }
    }

    private static void tree(Canvas c, Pix px, float x, float base) {
        px.box(c, x - 1.5f, base - 7, 3, 7, 0xFF8A5A2B);
        px.ball(c, x, base - 12, 6, 0xFF3FA544);
        px.circle(c, x - 2, base - 14, 2, 0xFF6CD26A);
    }

    /** The family house: the day starts and ends here. */
    static void home(Canvas c, Pix px, float cx, float base) {
        px.box(c, cx - 9, base - 12, 18, 12, 0xFFFFD9A0);
        px.poly(c, OUT, cx - 12, base - 11, cx, base - 21, cx + 12, base - 11);
        px.poly(c, 0xFFE0504D, cx - 10, base - 12, cx, base - 20, cx + 10, base - 12);
        px.box(c, cx - 2, base - 7, 4, 7, 0xFF9C5B2E);
        px.box(c, cx + 4, base - 9, 3, 3, 0xFF8FD8FF);
        px.box(c, cx - 7, base - 9, 3, 3, 0xFF8FD8FF);
    }

    /** The school: red walls, a roof, the bell and a little flag. */
    static void schoolHouse(Canvas c, Pix px, float cx, float base) {
        px.box(c, cx - 12, base - 13, 24, 13, 0xFFD9584A);
        px.poly(c, OUT, cx - 14, base - 12, cx, base - 20, cx + 14, base - 12);
        px.poly(c, 0xFF8E3A33, cx - 13, base - 13, cx, base - 19, cx + 13, base - 13);
        px.box(c, cx - 2.5f, base - 7, 5, 7, 0xFF6A3A22);
        for (int i = 0; i < 2; i++) {
            px.box(c, cx - 9 + i * 14, base - 10, 4, 4, 0xFFFFF3B0);
        }
        px.line(c, cx, base - 19, cx, base - 27, 1, OUT);
        px.poly(c, 0xFF3D7BE0, cx, base - 27, cx + 6, base - 25, cx, base - 23);
    }

    // ------------------------------------------------------------------ pad icons

    /** The picture on a pad, about 16 x 16, centered on cx, cy; bg is the pad color (the moon is cut from it). */
    static void icon(Canvas c, Pix px, Node n, float cx, float cy, int bg) {
        switch (n.kind) {
            case WAKE: bed(c, px, cx, cy); break;
            case MORNING: toothbrush(c, px, cx, cy); break;
            case RUN:
            case RUN2: street(c, px, cx, cy); break;
            case ADVENTURE: stageIcon(c, px, n.stage, cx, cy); break;
            case SCHOOL: schoolHouse(c, px, cx, cy + 8); break;
            case CLASS: book(c, px, cx, cy); break;
            case LUNCH: plate(c, px, cx, cy); break;
            default: moon(c, px, cx, cy, bg); break;
        }
    }

    /**
     * A secret door on the map (a small wooden door with a "?", sparkles around it; after it was played it wears a gold
     * star). Feet at x, y. reveal 0..1 pops it out with a little overshoot. Pix shapes only, so 32 bits upgrades it.
     */
    static void secretDoor(Canvas c, Pix px, float x, float y, float time, float reveal, boolean opened) {
        if (reveal <= 0f) return;
        float k = reveal >= 1f ? 1f : 1f + 2.2f * (float) Math.pow(reveal - 1f, 3) + 1.2f * (float) Math.pow(reveal - 1f, 2);
        float bob = (float) Math.sin(time * 3f) * 0.8f;
        px.oval(c, x, y + 1, 9, 3, 0x55000000);
        c.save();
        c.translate(x, y + bob);
        c.scale(k, k);
        px.roundBox(c, -7.5f, -20, 15, 21, 6, 0xFF8A5A2B);
        px.roundBox(c, -5.5f, -18, 11, 18, 4, 0xFFB57A3C);
        px.rect(c, -1, -15, 1, 14, 0xFF8A5A2B); // two planks
        px.ball(c, 3, -8, 1.6f, 0xFFFFD23A);
        px.text(c, "?", 0, -17, 1, Pix.WHITE);
        c.restore();
        if (opened) {
            TargetArt.star(c, px, x, y - 29 + bob, 5.5f, 0xFFFFD23A, 0f);
        } else if (reveal >= 1f) { // two sparkles orbit the door: a hint that something hides here
            for (int i = 0; i < 2; i++) {
                float a = time * 2.4f + i * 3.14f;
                float tw = 1.6f + 0.9f * (float) Math.sin(time * 6f + i * 2f);
                TargetArt.star(c, px, x + (float) Math.cos(a) * 11f, y - 11 + (float) Math.sin(a) * 9f, tw, 0xFFFFF2A8, a);
            }
        }
    }

    private static void bed(Canvas c, Pix px, float cx, float cy) {
        px.box(c, cx - 8, cy - 5, 2, 10, 0xFF9C5B2E);
        px.box(c, cx - 6, cy + 1, 14, 3, 0xFF9C5B2E);
        px.box(c, cx - 6, cy - 2, 14, 3, 0xFF4F8FE0);
        px.roundBox(c, cx - 6, cy - 4, 5, 3, 1, WHITE);
    }

    private static void toothbrush(Canvas c, Pix px, float cx, float cy) {
        px.box(c, cx - 8, cy + 1, 13, 2, 0xFF4FC3F7);
        px.box(c, cx + 2, cy - 3, 6, 3, WHITE);
        px.roundBox(c, cx + 2, cy - 6, 6, 3, 1.5f, 0xFF7ED957);
    }

    private static void street(Canvas c, Pix px, float cx, float cy) {
        px.box(c, cx - 8, cy - 5, 16, 10, 0xFF5A5F6E);
        for (int i = 0; i < 3; i++) px.rect(c, cx - 7 + i * 6, cy - 0.5f, 3, 1, 0xFFFFE04A);
        px.roundBox(c, cx - 3, cy - 8, 6, 3, 1, 0xFF3D7BE0); // a sneaker going
    }

    private static void book(Canvas c, Pix px, float cx, float cy) {
        px.box(c, cx - 8, cy - 5, 16, 11, 0xFF3D7BE0);
        px.rect(c, cx - 7, cy - 4, 6.5f, 9, WHITE);
        px.rect(c, cx + 0.5f, cy - 4, 6.5f, 9, WHITE);
        for (int i = 0; i < 3; i++) {
            px.rect(c, cx - 6, cy - 2 + i * 2.5f, 4, 1, 0xFF9AA4B8);
            px.rect(c, cx + 2, cy - 2 + i * 2.5f, 4, 1, 0xFF9AA4B8);
        }
        px.text(c, "A", cx - 4, cy - 12, 1, 0xFFFFE04A);
    }

    private static void plate(Canvas c, Pix px, float cx, float cy) {
        px.oval(c, cx, cy + 1, 8, 5, OUT);
        px.oval(c, cx, cy + 1, 7, 4, WHITE);
        px.ball(c, cx - 3, cy, 2, 0xFF7ED957);
        px.ball(c, cx + 2, cy + 1, 2, 0xFFFF8A3D);
        px.ball(c, cx, cy - 2, 1.5f, 0xFFE04A3A);
        px.box(c, cx + 9, cy - 5, 1, 10, 0xFFB0B8C8);
    }

    private static void moon(Canvas c, Pix px, float cx, float cy, int bg) {
        px.ball(c, cx - 1, cy, 6, 0xFFFFE27A);
        px.circle(c, cx + 2, cy - 2, 5, bg);
        px.rect(c, cx + 5, cy + 3, 2, 2, WHITE);
        px.rect(c, cx + 6, cy - 6, 1, 1, WHITE);
    }

    /** The adventure icon of a stage. */
    static void stageIcon(Canvas c, Pix px, int stage, float cx, float cy) {
        switch (stage) {
            case Stages.BOTTLE:
                px.box(c, cx - 4, cy - 3, 8, 10, WHITE);
                px.box(c, cx - 4, cy - 5, 8, 2, 0xFF4FC3F7);
                px.roundBox(c, cx - 1.5f, cy - 9, 3, 4, 1.5f, 0xFFFFC48A);
                px.rect(c, cx - 3, cy + 1, 6, 1, 0xFFB0D8F0);
                break;
            case Stages.TAXI:
                car(c, px, cx, cy, 0xFFFFD23A);
                px.box(c, cx - 2, cy - 7, 4, 2, OUT);
                break;
            case Stages.FARM_RIDE:
                px.box(c, cx - 6, cy - 4, 9, 6, 0xFFE04A3A);
                px.box(c, cx - 2, cy - 8, 5, 4, 0xFF8FD8FF);
                px.ball(c, cx - 4, cy + 4, 4, OUT);
                px.ball(c, cx - 4, cy + 4, 1.5f, 0xFFB0B8C8);
                px.ball(c, cx + 5, cy + 5, 2.5f, OUT);
                break;
            case Stages.CITY_RIDE:
                px.ball(c, cx - 5, cy + 3, 3.5f, OUT);
                px.circle(c, cx - 5, cy + 3, 2, 0xFFE8E8E8);
                px.ball(c, cx + 5, cy + 3, 3.5f, OUT);
                px.circle(c, cx + 5, cy + 3, 2, 0xFFE8E8E8);
                px.line(c, cx - 5, cy + 3, cx, cy - 2, 1.5f, 0xFFE04A3A);
                px.line(c, cx, cy - 2, cx + 5, cy + 3, 1.5f, 0xFFE04A3A);
                px.line(c, cx, cy - 2, cx + 3, cy - 5, 1.5f, OUT);
                break;
            case Stages.BRIDGE:
                for (int i = 0; i < 5; i++) px.box(c, cx - 8 + i * 3.4f, cy + 1 + (float) Math.abs(i - 2) * -0.6f, 2, 4, 0xFFB5824A);
                px.line(c, cx - 9, cy - 4, cx + 9, cy - 4, 1, 0xFF8A5A2B);
                px.line(c, cx - 9, cy - 4, cx - 9, cy + 4, 1, 0xFF8A5A2B);
                px.line(c, cx + 9, cy - 4, cx + 9, cy + 4, 1, 0xFF8A5A2B);
                break;
            case Stages.MONSTERS:
                px.ball(c, cx, cy + 1, 7, 0xFF9B5BD0);
                px.ball(c, cx - 3, cy - 1, 2, WHITE);
                px.ball(c, cx + 3, cy - 1, 2, WHITE);
                px.rect(c, cx - 3, cy - 1, 1, 1, OUT);
                px.rect(c, cx + 3, cy - 1, 1, 1, OUT);
                px.rect(c, cx - 3, cy + 4, 6, 1, OUT);
                break;
            case Stages.BOAT:
                px.poly(c, OUT, cx - 9, cy + 1, cx + 9, cy + 1, cx + 6, cy + 6, cx - 6, cy + 6);
                px.poly(c, 0xFFE04A3A, cx - 8, cy + 2, cx + 8, cy + 2, cx + 5.5f, cy + 5, cx - 5.5f, cy + 5);
                px.line(c, cx, cy + 1, cx, cy - 9, 1, OUT);
                px.poly(c, WHITE, cx + 1, cy - 8, cx + 7, cy, cx + 1, cy);
                break;
            case Stages.DIVE:
                px.roundBox(c, cx - 8, cy - 3, 16, 7, 3, 0xFF3D7BE0);
                px.roundBox(c, cx - 6, cy - 2, 5, 5, 2, 0xFFBFEFFF);
                px.roundBox(c, cx + 1, cy - 2, 5, 5, 2, 0xFFBFEFFF);
                px.ball(c, cx + 6, cy - 7, 1.5f, 0xFFE8FAFF);
                px.ball(c, cx + 3, cy - 9, 1, 0xFFE8FAFF);
                break;
            case Stages.SPACE:
                px.poly(c, OUT, cx, cy - 10, cx + 4, cy - 3, cx + 4, cy + 5, cx - 4, cy + 5, cx - 4, cy - 3);
                px.poly(c, WHITE, cx, cy - 9, cx + 3, cy - 3, cx + 3, cy + 4, cx - 3, cy + 4, cx - 3, cy - 3);
                px.ball(c, cx, cy - 2, 1.5f, 0xFF4FC3F7);
                px.poly(c, 0xFFE04A3A, cx - 3, cy + 1, cx - 7, cy + 6, cx - 3, cy + 5);
                px.poly(c, 0xFFE04A3A, cx + 3, cy + 1, cx + 7, cy + 6, cx + 3, cy + 5);
                px.poly(c, 0xFFFFB13A, cx - 2, cy + 5, cx, cy + 9, cx + 2, cy + 5);
                break;
            case Stages.MOON:
                px.ball(c, cx, cy, 7, 0xFFD5D9E2);
                px.circle(c, cx - 3, cy - 2, 2, 0xFFAEB4C2);
                px.circle(c, cx + 3, cy + 2, 1.5f, 0xFFAEB4C2);
                px.line(c, cx + 4, cy - 6, cx + 4, cy - 12, 1, OUT);
                px.poly(c, 0xFFFFD23A, cx + 4, cy - 12, cx + 9, cy - 10.5f, cx + 4, cy - 9);
                break;
            default: // any other adventure: a big star
                px.sprite(c, px.star, cx - 7, cy - 7, 2);
                break;
        }
    }

    private static void car(Canvas c, Pix px, float cx, float cy, int color) {
        px.roundBox(c, cx - 8, cy - 2, 16, 6, 2, color);
        px.roundBox(c, cx - 4, cy - 6, 8, 4, 1.5f, color);
        px.rect(c, cx - 3, cy - 5, 6, 2, 0xFF8FD8FF);
        px.ball(c, cx - 5, cy + 4, 2, OUT);
        px.ball(c, cx + 5, cy + 4, 2, OUT);
    }

    // ------------------------------------------------------------------ helpers

    static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int ar = a >> 16 & 0xFF, ag = a >> 8 & 0xFF, ab = a & 0xFF;
        int br = b >> 16 & 0xFF, bg = b >> 8 & 0xFF, bb = b & 0xFF;
        return 0xFF000000 | (Math.round(ar + (br - ar) * t) << 16) | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
    }

    /** The same color with another alpha (0..255). */
    static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }
}
