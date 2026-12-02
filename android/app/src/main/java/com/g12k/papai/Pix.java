package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;

/**
 * Small drawing kit for the bonus screens: flat pixel art shapes with a dark outline, the pixel font, and the game sprites
 * (the boy, the companions, fruits, coin, star, heart, dog, cat). Everything is in virtual pixels (viewW x 180).
 */
final class Pix {
    static final int OUTLINE = 0xFF2B1D1A, WHITE = 0xFFFFFFFF;

    final Paint p = new Paint();
    final Paint bmp = new Paint();
    final PixelFont font;
    final Path path = new Path();
    private final RectF rf = new RectF();
    private final Rect dst = new Rect();

    // sprites (faces right)
    final Bitmap kid0, kid1, kidJump, coin, star, heart, dog0, dog1, cat0, cat1;
    final Bitmap[] fruit;     // 0 apple, 1 banana, 2 orange, 3 strawberry
    final Bitmap[][] comp;    // [Game.C_*][0, 1 running, 2 jump]
    /** The family's own cars seen from the side (set by the Renderer): the same pictures as on the road. */
    Bitmap truckSide, classicCarSide;

    Pix(PixelFont font, Bitmap kid0, Bitmap kid1, Bitmap kidJump, Bitmap coin, Bitmap star, Bitmap heart, Bitmap dog0, Bitmap dog1,
        Bitmap cat0, Bitmap cat1, Bitmap[] fruit, Bitmap[][] comp) {
        this.font = font;
        this.kid0 = kid0;
        this.kid1 = kid1;
        this.kidJump = kidJump;
        this.coin = coin;
        this.star = star;
        this.heart = heart;
        this.dog0 = dog0;
        this.dog1 = dog1;
        this.cat0 = cat0;
        this.cat1 = cat1;
        this.fruit = fruit;
        this.comp = comp;
        p.setAntiAlias(false);
        bmp.setFilterBitmap(false);
    }

    /** Anti-alias for round shapes on the 32 bit canvas; hard pixel edges in 16 bits (and for plain rectangles, always). */
    private void smooth(Canvas c) {
        p.setAntiAlias(c instanceof HdCanvas);
    }

    /** A filled rectangle. On the 32 bit canvas the small ones (dots, windows, dashes, nails) get soft rounded corners. */
    void rect(Canvas c, float x, float y, float w, float h, int color) {
        p.setColor(color);
        if (c instanceof HdCanvas && isSmallShape(w, h)) {
            float r = Math.min(w, h) * 0.35f;
            p.setAntiAlias(true);
            rf.set(x, y, x + w, y + h);
            c.drawRoundRect(rf, r, r, p);
            return;
        }
        p.setAntiAlias(false);
        c.drawRect(x, y, x + w, y + h, p);
    }

    /** Small decoration shapes: dots, windows and dashes (1 to 24 pixels), and short bars (2 to 6 thick, up to 48 long). Big fills and hairlines stay plain rectangles. */
    static boolean isSmallShape(float w, float h) {
        float lo = Math.min(w, h), hi = Math.max(w, h);
        return (lo >= 1f && hi <= 24f) || (lo >= 2f && lo <= 6f && hi <= 48f);
    }

    /** A filled rectangle with a 1 pixel dark outline. */
    void box(Canvas c, float x, float y, float w, float h, int color) {
        if (c instanceof HdCanvas && Math.min(w, h) >= 2) { // 32 bits: soft corners and a half pixel of light and shade
            softBox(c, x, y, w, h, color);
            return;
        }
        rect(c, x - 1, y - 1, w + 2, h + 2, OUTLINE);
        rect(c, x, y, w, h, color);
    }

    /** The 32 bit box: rounded corners, a light top edge and a darker bottom edge, so it never looks like a hard pixel block. */
    private void softBox(Canvas c, float x, float y, float w, float h, int color) {
        float r = Math.min(1.5f, Math.min(w, h) / 2.5f);
        roundBox(c, x, y, w, h, r, color);
        round(c, x + r * 0.6f, y + 0.4f, w - r * 1.2f, 0.6f, 0.3f, 0x40FFFFFF);
        round(c, x + r * 0.6f, y + h - 1.0f, w - r * 1.2f, 0.6f, 0.3f, 0x26000000);
    }

    void round(Canvas c, float x, float y, float w, float h, float r, int color) {
        smooth(c);
        p.setColor(color);
        rf.set(x, y, x + w, y + h);
        c.drawRoundRect(rf, r, r, p);
    }

    /** A rounded rectangle with a 1 pixel dark outline. */
    void roundBox(Canvas c, float x, float y, float w, float h, float r, int color) {
        round(c, x - 1, y - 1, w + 2, h + 2, r + 1, OUTLINE);
        round(c, x, y, w, h, r, color);
    }

    void circle(Canvas c, float cx, float cy, float r, int color) {
        smooth(c);
        p.setColor(color);
        c.drawCircle(cx, cy, r, p);
    }

    /** A filled circle with a 1 pixel dark outline. */
    void ball(Canvas c, float cx, float cy, float r, int color) {
        circle(c, cx, cy, r + 1, OUTLINE);
        circle(c, cx, cy, r, color);
    }

    void oval(Canvas c, float cx, float cy, float rx, float ry, int color) {
        smooth(c);
        p.setColor(color);
        rf.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawOval(rf, p);
    }

    void line(Canvas c, float x1, float y1, float x2, float y2, float width, int color) {
        smooth(c);
        p.setColor(color);
        p.setStrokeWidth(width);
        c.drawLine(x1, y1, x2, y2, p);
        p.setStrokeWidth(0);
    }

    /** A picket for fences: on the 32 bit canvas a soft outlined plank with a rounded pointed top, a light left edge and a shaded right edge; in 16 bits the plain boxed rectangle. */
    void picket(Canvas c, float x, float y, float w, float h, int color) {
        if (!(c instanceof HdCanvas)) {
            box(c, x, y, w, h, color);
            return;
        }
        float tip = Math.min(w * 0.6f, h / 2f), cx = x + w / 2f;
        poly(c, OUTLINE, x - 1, y + h + 1, x - 1, y + tip, cx, y - 1.4f, x + w + 1, y + tip, x + w + 1, y + h + 1);
        circle(c, cx, y - 0.2f, 1.3f, OUTLINE);
        poly(c, color, x, y + h, x, y + tip, cx, y - 0.3f, x + w, y + tip, x + w, y + h);
        circle(c, cx, y + 0.5f, 0.9f, color);
        round(c, x + 0.4f, y + tip, 0.8f, h - tip - 0.6f, 0.4f, 0x45FFFFFF);
        round(c, x + w - 1.2f, y + tip, 0.8f, h - tip - 0.6f, 0.4f, 0x2A000000);
    }

    /** A horizontal rail or soft band: on the 32 bit canvas a rounded bar with a light top and a shaded bottom; in 16 bits a plain rectangle. */
    void rail(Canvas c, float x, float y, float w, float h, int color) {
        if (!(c instanceof HdCanvas)) {
            rect(c, x, y, w, h, color);
            return;
        }
        round(c, x, y, w, h, h / 2f, color);
        round(c, x + h / 2f, y + 0.2f, w - h, h * 0.3f, h * 0.15f, 0x40FFFFFF);
        round(c, x + h / 2f, y + h * 0.7f, w - h, h * 0.25f, h * 0.12f, 0x30000000);
    }

    /** A little house icon for progress bars: on the 32 bit canvas a smooth roofed house with a door, in 16 bits the old blocks. */
    void miniHouse(Canvas c, float x, float y, int color) {
        if (!(c instanceof HdCanvas)) {
            rect(c, x, y + 3, 8, 6, OUTLINE);
            rect(c, x + 1, y + 4, 6, 4, color);
            rect(c, x + 1, y + 1, 6, 2, OUTLINE);
            rect(c, x + 3, y, 2, 1, OUTLINE);
            return;
        }
        round(c, x - 0.2f, y + 3.2f, 8.4f, 6.4f, 1.6f, OUTLINE);
        round(c, x + 0.7f, y + 4.2f, 6.6f, 4.6f, 1.0f, color);
        poly(c, OUTLINE, x - 1.4f, y + 4.4f, x + 4, y - 1.2f, x + 9.4f, y + 4.4f);
        poly(c, (color & 0xFF000000) | (((color >> 16 & 0xFF) * 3 / 4) << 16) | (((color >> 8 & 0xFF) * 3 / 4) << 8) | ((color & 0xFF) * 3 / 4),
                x - 0.2f, y + 3.9f, x + 4, y - 0.1f, x + 8.2f, y + 3.9f);
        round(c, x + 3.1f, y + 5.8f, 1.8f, 3f, 0.8f, 0xFFFFFFFF);
        round(c, x + 1.2f, y + 4.6f, 5.6f, 0.6f, 0.3f, 0x40FFFFFF);
    }

    /** The runner marker of progress bars: a smooth little kid pin on the 32 bit canvas, hard blocks in 16 bits. */
    void marker(Canvas c, float cx, float y) {
        if (!(c instanceof HdCanvas)) {
            rect(c, cx - 3, y, 6, 8, OUTLINE);
            rect(c, cx - 2, y + 1, 4, 3, 0xFF7A4A26);
            rect(c, cx - 2, y + 4, 4, 3, 0xFFDC2830);
            return;
        }
        round(c, cx - 3.4f, y - 0.4f, 6.8f, 8.8f, 3.2f, OUTLINE);
        round(c, cx - 2.4f, y + 0.6f, 4.8f, 3.4f, 1.8f, 0xFF7A4A26);
        round(c, cx - 2.4f, y + 3.4f, 4.8f, 3.8f, 1.6f, 0xFFDC2830);
        round(c, cx - 1.4f, y + 4f, 1.2f, 2f, 0.6f, 0x55FFFFFF);
    }

    /** A closed polygon from x,y pairs. */
    void poly(Canvas c, int color, float... xy) {
        path.reset();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
        path.close();
        smooth(c);
        p.setColor(color);
        c.drawPath(path, p);
    }

    /** Text centered at cx, top at y. scale 1 is 5x7 pixels per letter (6 with spacing), 2 is double. */
    void text(Canvas c, String s, float cx, float y, int scale, int color) {
        font.drawCentered(c, s, cx, y, scale, color, OUTLINE);
    }

    static int textWidth(String s, int scale) {
        return PixelFont.width(s, scale);
    }

    /** Draws a sprite with its top left at x,y, scaled by a whole number (1, 2, 3) to keep the pixels sharp. */
    void sprite(Canvas c, Bitmap b, float x, float y, int scale) {
        dst.set(Math.round(x), Math.round(y), Math.round(x) + b.getWidth() * scale, Math.round(y) + b.getHeight() * scale);
        c.drawBitmap(b, null, dst, bmp);
    }

    /** Same, mirrored (faces left). */
    void spriteFlipped(Canvas c, Bitmap b, float x, float y, int scale) {
        c.save();
        c.scale(-1, 1, x + b.getWidth() * scale / 2f, 0);
        sprite(c, b, x, y, scale);
        c.restore();
    }

    /** A pointing hand whose fingertip is at x,y: the hint for "touch here" or "drag like this". */
    void hand(Canvas c, float x, float y) {
        int skin = 0xFFF6CCA6;
        rect(c, x - 2, y - 1, 5, 9, OUTLINE);
        rect(c, x - 1, y, 3, 8, skin);
        roundBox(c, x - 5, y + 7, 12, 10, 3, skin);
        rect(c, x - 3, y + 9, 1, 3, 0xFFD9A070);
        rect(c, x + 2, y + 9, 1, 3, 0xFFD9A070);
    }

    /** Little sparkle burst, for feedback when something is done. t in 0..1. */
    void sparkle(Canvas c, float cx, float cy, float t) {
        float r = 4 + t * 10;
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + t;
            sprite(c, star, cx + (float) Math.cos(a) * r - 3, cy + (float) Math.sin(a) * r - 3, 1);
        }
    }
}
