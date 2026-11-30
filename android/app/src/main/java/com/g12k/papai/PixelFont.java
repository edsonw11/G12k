package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.util.SparseArray;

/** Draws text with the 5x7 pixel font (font.png), including the Portuguese accents. */
final class PixelFont {
    private static final String ACCENTED = "ÀÁÂÃÉÊÍÓÔÕÚÇÑ";
    private static final String BASE = "AAAAEEIOOOUCN";
    private static final String MARK = "`'^~'^''^~' ~";

    private final Bitmap atlas;
    /** The 32 bit text: the same glyphs 4x bigger with rounded corners (font_x4.png), used on the 32 bit canvas. */
    private final Bitmap smooth;
    private final SparseArray<Paint> paints = new SparseArray<>();
    private final SparseArray<Paint> softPaints = new SparseArray<>();
    private final Rect src = new Rect();
    private final Rect dst = new Rect();

    PixelFont(Bitmap atlas) {
        this(atlas, null);
    }

    PixelFont(Bitmap atlas, Bitmap smooth) {
        this.atlas = atlas;
        this.smooth = smooth;
    }

    static int width(String text, int scale) {
        return text.length() * 6 * scale - scale;
    }

    void drawCentered(Canvas c, String text, float cx, float y, int scale, int color, int shadow) {
        draw(c, text, cx - width(text, scale) / 2f, y, scale, color, shadow);
    }

    void draw(Canvas c, String text, float x, float y, int scale, int color, int shadow) {
        if (shadow != 0) drawRaw(c, text, x + scale, y + scale, scale, shadow);
        drawRaw(c, text, x, y, scale, color);
    }

    private void drawRaw(Canvas c, String text, float x, float y, int scale, int color) {
        Paint p = paint(color);
        int px = Math.round(x);
        int py = Math.round(y);
        for (int i = 0; i < text.length(); i++) {
            char ch = Character.toUpperCase(text.charAt(i));
            if (ch == 'X' && text.charAt(i) == 'x') ch = 'x';
            int a = ACCENTED.indexOf(ch);
            if (a >= 0) {
                glyph(c, BASE.charAt(a), px, py, scale, p, color);
                if (MARK.charAt(a) != ' ') glyph(c, MARK.charAt(a), px, py - 8 * scale, scale, p, color);
            } else if (ch != ' ') {
                glyph(c, ch, px, py, scale, p, color);
            }
            px += 6 * scale;
        }
    }

    private void glyph(Canvas c, char ch, int x, int y, int scale, Paint p, int color) {
        int idx = FontOrder.CHARS.indexOf(ch);
        if (idx < 0) return;
        dst.set(x, y, x + 5 * scale, y + 7 * scale);
        if (smooth != null && c instanceof HdCanvas) { // 32 bits: every text, in every screen, gets the smooth letters
            src.set(idx * 24, 0, idx * 24 + 20, 28);
            c.drawBitmap(smooth, src, dst, softPaint(color)); // not a twin: HdCanvas draws it as it is, filtered so big letters stay smooth
            return;
        }
        src.set(idx * 6, 0, idx * 6 + 5, 7);
        c.drawBitmap(atlas, src, dst, p);
    }

    /** The paint for the smooth letters: bilinear filtered, so a huge "1" or a big word has soft edges, not big square blocks. */
    private Paint softPaint(int color) {
        Paint p = softPaints.get(color);
        if (p == null) {
            p = new Paint(paint(color));
            p.setFilterBitmap(true);
            softPaints.put(color, p);
        }
        return p;
    }

    private Paint paint(int color) {
        Paint p = paints.get(color);
        if (p == null) {
            p = new Paint();
            p.setFilterBitmap(false);
            p.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
            paints.put(color, p);
        }
        return p;
    }
}
