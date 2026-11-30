package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The 32 bit look: the frame is drawn at twice (or four times) the resolution and every sprite is swapped for its smoother
 * twin (made by tools/gen_hd.py) at the same place and size. The twin is chosen by the real magnification on the screen
 * buffer (HdChoice): the 2x twin for sprites drawn about 1x to 2x, the 4x twin when they are blown up more than that.
 * The game code does not know about it.
 */
final class HdCanvas extends Canvas {
    /** Low resolution sprite: its 2x twin. Filled when the sprites are loaded. */
    static final Map<Bitmap, Bitmap> TWINS = new IdentityHashMap<>();
    /** Low resolution sprite: its 4x twin. */
    static final Map<Bitmap, Bitmap> TWINS4 = new IdentityHashMap<>();

    private final Rect srcT = new Rect();
    private final RectF at = new RectF();
    private final Matrix m = new Matrix();
    private final float[] v = new float[9];
    private final Paint smooth = new Paint();

    HdCanvas(Bitmap target) {
        super(target);
    }

    @Override
    public void drawBitmap(Bitmap b, Rect src, Rect dst, Paint p) {
        float w = src != null ? src.width() : b.getWidth();
        draw(b, src, dst.left, dst.top, dst.right, dst.bottom, w, p, null, dst);
    }

    @Override
    public void drawBitmap(Bitmap b, Rect src, RectF dst, Paint p) {
        float w = src != null ? src.width() : b.getWidth();
        draw(b, src, dst.left, dst.top, dst.right, dst.bottom, w, p, dst, null);
    }

    @Override
    public void drawBitmap(Bitmap b, float left, float top, Paint p) {
        if (!TWINS.containsKey(b)) {
            super.drawBitmap(b, left, top, p);
            return;
        }
        at.set(left, top, left + b.getWidth(), top + b.getHeight());
        draw(b, null, at.left, at.top, at.right, at.bottom, b.getWidth(), p, at, null);
    }

    private void draw(Bitmap b, Rect src, float l, float t, float r, float bt, float srcW, Paint p, RectF dstF, Rect dstI) {
        Bitmap twin2 = TWINS.get(b);
        if (twin2 == null) {
            if (dstF != null) super.drawBitmap(b, src, dstF, p);
            else super.drawBitmap(b, src, dstI, p);
            return;
        }
        getMatrix(m);
        m.getValues(v);
        float scale = (float) Math.hypot(v[Matrix.MSCALE_X], v[Matrix.MSKEW_Y]);
        int pick = HdChoice.pick(srcW <= 0 ? 1 : Math.abs(r - l) * scale / srcW);
        Bitmap twin = pick == 4 && TWINS4.containsKey(b) ? TWINS4.get(b) : twin2;
        int k = twin == twin2 ? 2 : 4;
        Paint paint = p;
        if (k == 4 && src == null) { // blown up: soften the edges of the 4x twin (a sub rectangle would bleed into its neighbour)
            smooth.set(p != null ? p : smooth);
            smooth.setFilterBitmap(true);
            paint = smooth;
        }
        Rect s = null;
        if (src != null) {
            srcT.set(src.left * k, src.top * k, src.right * k, src.bottom * k);
            s = srcT;
        }
        if (dstF != null) super.drawBitmap(twin, s, dstF, paint);
        else super.drawBitmap(twin, s, dstI, paint);
    }
}
