package com.g12k.papai;

/**
 * Comb the hair: the boy's big face with 8 to 12 messy tufts sticking out on top. Drag the comb over a tuft: each tuft takes
 * two strokes to lie flat along the scalp (and sparkles). When every tuft is flat a mirror appears: tap it and the boy looks
 * at himself and smiles. Rules only, no Android classes: the drawing lives in HairBonusView.
 */
final class HairBonus extends Bonus {
    static final int MIN_TUFTS = 8, MAX_TUFTS = 12;
    static final int STROKES = 2;              // strokes of the comb to flatten one tuft
    static final float SCRUB_PER_STROKE = 30;  // pixels of combing over a tuft for one stroke
    static final float TUFT_HIT = 20;          // the comb this close to the middle of a tuft touches it
    static final float HEAD_Y = 104, HEAD_R = 56;            // the face of the boy (see BoyArt.head)
    static final float CAP_Y = 78, CAP_RX = 52, CAP_RY = 31; // the hair on top of the head: an ellipse
    static final float W_COMB = 0.9f;          // the mirror is the rest of the progress bar
    static final float MIRROR_DX = 84, MIRROR_Y = 112, MIRROR_HIT = 28; // the mirror, to the right of the face
    static final float SPAN = 2.4f;            // radians of hair the tufts are spread over, from one side to the other

    /** One tuft of hair. Its base is on the edge of the hair, its tip is messy until it is combed. */
    static final class Tuft {
        final float baseX, baseY;
        final float messyX, messyY;   // the tuft before combing, a vector from the base
        final float combedX, combedY; // the tuft lying flat, a vector from the base toward the crown
        int strokes = STROKES;        // strokes still needed
        float scrub;                  // pixels combed since the last stroke
        float spark;                  // a little sparkle after the tuft is flat

        Tuft(float baseX, float baseY, float messyX, float messyY, float combedX, float combedY) {
            this.baseX = baseX;
            this.baseY = baseY;
            this.messyX = messyX;
            this.messyY = messyY;
            this.combedX = combedX;
            this.combedY = combedY;
        }
    }

    final float cx;
    final Tuft[] tufts;
    float combX, combY;
    boolean combing, mirrored;
    float mirrorTime, giggle;

    HairBonus(Game game, long seed) {
        super(game, seed);
        cx = viewW / 2f;
        int n = MIN_TUFTS + rnd.nextInt(MAX_TUFTS - MIN_TUFTS + 1);
        tufts = new Tuft[n];
        // one tuft in each slice of the hair, at a random spot inside the slice, so they never pile up on one place
        float slice = SPAN / n;
        for (int i = 0; i < n; i++) {
            float theta = -SPAN / 2 + (i + 0.25f + 0.5f * rnd.nextFloat()) * slice;
            tufts[i] = makeTuft(theta);
        }
        combX = viewW - 40;
        combY = 150;
    }

    @Override
    String title() {
        return Lines.get("bonus.hair.title");
    }

    /** A tuft on the top of the head at angle theta (0 is the crown, negative is the left). */
    private Tuft makeTuft(float theta) {
        float bx = cx + CAP_RX * (float) Math.sin(theta);
        float by = CAP_Y - CAP_RY * (float) Math.cos(theta);
        // it sticks out from the hair, away from the head, with a random angle
        double a = Math.atan2(-Math.cos(theta) / CAP_RY, Math.sin(theta) / CAP_RX) + (rnd.nextFloat() * 2 - 1) * 0.7;
        float len = 14 + rnd.nextFloat() * 6;
        float mx = (float) Math.cos(a) * len, my = (float) Math.sin(a) * len;
        // lying flat: along the scalp, toward the crown (the tangent of the hair edge, pointing up)
        float tx = CAP_RX * (float) Math.cos(theta), ty = CAP_RY * (float) Math.sin(theta);
        float tl = (float) Math.hypot(tx, ty);
        float s = theta > 0 ? -1 : 1;
        float kx = s * tx / tl * 7, ky = s * ty / tl * 7;
        return new Tuft(bx, by, mx, my, kx, ky);
    }

    /** 0 when messy, 1 when lying flat. */
    float flatness(Tuft t) {
        return (STROKES - t.strokes) / (float) STROKES;
    }

    float tipX(Tuft t) {
        float f = flatness(t);
        return t.baseX + t.messyX * (1 - f) + t.combedX * f;
    }

    float tipY(Tuft t) {
        float f = flatness(t);
        return t.baseY + t.messyY * (1 - f) + t.combedY * f;
    }

    float midX(Tuft t) {
        return (t.baseX + tipX(t)) / 2;
    }

    float midY(Tuft t) {
        return (t.baseY + tipY(t)) / 2;
    }

    int remainingStrokes() {
        int n = 0;
        for (Tuft t : tufts) n += t.strokes;
        return n;
    }

    @Override
    float progress() {
        if (mirrored) return 1f;
        return Math.min(0.99f, W_COMB * (1f - remainingStrokes() / (float) (tufts.length * STROKES)));
    }

    /** True when every tuft lies flat: the mirror is the last step. */
    boolean combed() {
        return remainingStrokes() == 0;
    }

    float mirrorX() {
        return cx + MIRROR_DX;
    }

    boolean onMirror(float x, float y) {
        return Math.hypot(x - mirrorX(), y - MIRROR_Y) <= MIRROR_HIT;
    }

    private void lookInMirror() {
        if (mirrored) return;
        mirrored = true;
        giggle = 1f;
        sound(Game.S_COIN);
        sound(Game.S_TWEET);
        say("pt", Lines.get("bonus.hair.pretty"));
        progressed();
    }

    /** The first tuft still messy, or null: where the hint hand points. */
    Tuft nextTuft() {
        for (Tuft t : tufts) if (t.strokes > 0) return t;
        return null;
    }

    /** The messy tuft whose middle is nearest to a point, within reach of the comb, or null. */
    Tuft tuftAt(float x, float y) {
        Tuft best = null;
        float bestD = TUFT_HIT;
        for (Tuft t : tufts) {
            if (t.strokes == 0) continue;
            float d = (float) Math.hypot(x - midX(t), y - midY(t));
            if (d <= bestD) {
                bestD = d;
                best = t;
            }
        }
        return best;
    }

    @Override
    void onDown(float x, float y) {
        if (combed()) {
            if (onMirror(x, y)) lookInMirror();
            return;
        }
        combing = true;
        combX = x;
        combY = y;
        sound(Game.S_BUTTON);
    }

    @Override
    void onMove(float x, float y) {
        if (!combing) return;
        float dist = (float) Math.hypot(x - combX, y - combY);
        combX = x;
        combY = y;
        Tuft t = tuftAt(x, y);
        if (t == null) return;
        t.scrub += dist;
        if (t.scrub >= SCRUB_PER_STROKE) {
            t.scrub = 0;
            stroke(t);
            progressed();
        }
    }

    @Override
    void onUp(float x, float y) {
        combing = false;
    }

    /** One stroke of the comb over a tuft: it lies a little flatter, and sparkles when it is flat. */
    private void stroke(Tuft t) {
        t.strokes--;
        giggle = 0.4f;
        if (t.strokes > 0) {
            sound(Game.S_WHOOSH);
        } else {
            t.spark = 0.6f;
            sound(Game.S_TWEET);
        }
    }

    /** One step, only when autoHelp is on (the tests): in the game the child must comb the hair, help() only waits for the hint. */
    @Override
    void help() {
        if (!autoHelp) return;
        Tuft t = nextTuft();
        if (t == null) {
            lookInMirror();
            return;
        }
        combX = midX(t);
        combY = midY(t);
        stroke(t);
    }

    @Override
    void tick(float dt) {
        giggle = Math.max(0, giggle - dt);
        if (mirrored) mirrorTime += dt;
        for (Tuft t : tufts) t.spark = Math.max(0, t.spark - dt);
    }
}
