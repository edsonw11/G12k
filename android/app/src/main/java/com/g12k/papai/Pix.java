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
    Bitmap truckSide, fuscaSide;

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

    void rect(Canvas c, float x, float y, float w, float h, int color) {
        p.setColor(color);
        c.drawRect(x, y, x + w, y + h, p);
    }

    /** A filled rectangle with a 1 pixel dark outline. */
    void box(Canvas c, float x, float y, float w, float h, int color) {
        rect(c, x - 1, y - 1, w + 2, h + 2, OUTLINE);
        rect(c, x, y, w, h, color);
    }

    void round(Canvas c, float x, float y, float w, float h, float r, int color) {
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
        p.setColor(color);
        c.drawCircle(cx, cy, r, p);
    }

    /** A filled circle with a 1 pixel dark outline. */
    void ball(Canvas c, float cx, float cy, float r, int color) {
        circle(c, cx, cy, r + 1, OUTLINE);
        circle(c, cx, cy, r, color);
    }

    void oval(Canvas c, float cx, float cy, float rx, float ry, int color) {
        p.setColor(color);
        rf.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawOval(rf, p);
    }

    void line(Canvas c, float x1, float y1, float x2, float y2, float width, int color) {
        p.setColor(color);
        p.setStrokeWidth(width);
        c.drawLine(x1, y1, x2, y2, p);
        p.setStrokeWidth(0);
    }

    /** A closed polygon from x,y pairs. */
    void poly(Canvas c, int color, float... xy) {
        path.reset();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
        path.close();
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
