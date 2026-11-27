package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Make the bed: a messy bed seen from the front, a crumpled blanket pulled to one side, a pillow and 2 or 3 toys on the
 * floor. Drag the blanket edge across the bed, drag the pillow to the head of the bed, drag each toy into the toy box.
 * Rules only, no Android classes: the drawing lives in BedBonusView.
 */
final class BedBonus extends Bonus {
    static final int TOY_TEDDY = 0, TOY_BALL = 1, TOY_CAR = 2;
    static final int GRAB_NONE = 0, GRAB_BLANKET = 1, GRAB_PILLOW = 2, GRAB_TOY = 3;
    static final float BED_W = 180;
    static final float BED_TOP = 96, BED_BOTTOM = 132;
    static final float KNOB_Y = 104, HEAD_Y = 110;
    static final float HIT = 14;          // half size of each touch box: 28 virtual pixels
    static final float SNAP = 24;         // the pillow snaps to the head of the bed when it is this close
    static final float BLANKET_STEP = 20; // help() pulls the blanket this far
    static final float W_BLANKET = 0.4f, W_PILLOW = 0.2f, W_TOYS = 0.4f;

    final float cx, bedL, bedR;
    final float startEdge, targetEdge; // blanket edge: where it starts, and where it covers the whole bed
    float blanketX;
    boolean blanketDone;
    private float wheel;               // blanket distance pulled since the last whoosh sound
    float pillowX, pillowY, pillowShake, pillowSpark;
    boolean pillowSnapped;
    final int toyCount;
    final int[] toyKind;
    final float[] toyX, toyY, toyShake, toySpark;
    final boolean[] toyIn;             // true once the toy is inside the toy box
    final float[] wrinkle = new float[3];
    int grab = GRAB_NONE, grabIndex;
    private float offX, offY;          // finger to object offset, so the object does not jump under the finger

    BedBonus(Game game, long seed) {
        super(game, seed);
        cx = viewW / 2f;
        bedL = cx - BED_W / 2;
        bedR = cx + BED_W / 2;
        startEdge = cx + 20;
        targetEdge = bedL + 12;
        blanketX = startEdge;
        for (int i = 0; i < wrinkle.length; i++) wrinkle[i] = 0.2f + rnd.nextFloat() * 0.6f;

        List<float[]> placed = new ArrayList<>();
        float[] pillow = freeSpot(placed);
        pillowX = pillow[0];
        pillowY = pillow[1];

        toyCount = 2 + rnd.nextInt(2);
        List<Integer> kinds = new ArrayList<>();
        kinds.add(TOY_TEDDY);
        kinds.add(TOY_BALL);
        kinds.add(TOY_CAR);
        Collections.shuffle(kinds, rnd);
        toyKind = new int[toyCount];
        toyX = new float[toyCount];
        toyY = new float[toyCount];
        toyShake = new float[toyCount];
        toySpark = new float[toyCount];
        toyIn = new boolean[toyCount];
        for (int i = 0; i < toyCount; i++) {
            toyKind[i] = kinds.get(i);
            float[] spot = freeSpot(placed);
            toyX[i] = spot[0];
            toyY[i] = spot[1];
        }
    }

    @Override
    String title() {
        return "ARRUMAR A CAMA";
    }

    /** Where the pillow goes: the head of the bed. */
    float headX() {
        return bedL + 26;
    }

    /** 0 when the blanket is pulled to the side, 1 when it covers the whole bed. */
    float stretch() {
        return (startEdge - blanketX) / (startEdge - targetEdge);
    }

    int toysInBox() {
        int n = 0;
        for (boolean in : toyIn) if (in) n++;
        return n;
    }

    /** The first toy not in the box, or -1. */
    int nextToy() {
        for (int i = 0; i < toyCount; i++) if (!toyIn[i]) return i;
        return -1;
    }

    /** Where the hint hand points: the next thing to drag, or null when everything is done. */
    float[] nextTarget() {
        if (!blanketDone) return new float[]{blanketX, KNOB_Y};
        if (!pillowSnapped) return new float[]{pillowX, pillowY};
        int i = nextToy();
        return i < 0 ? null : new float[]{toyX[i], toyY[i]};
    }

    @Override
    float progress() {
        if (blanketDone && pillowSnapped && toysInBox() == toyCount) return 1f;
        float p = W_BLANKET * stretch() + (pillowSnapped ? W_PILLOW : 0) + W_TOYS * toysInBox() / (float) toyCount;
        return Math.min(0.99f, p); // 1 only when everything is done, so float rounding cannot finish it early
    }

    @Override
    void onDown(float x, float y) {
        grab = GRAB_NONE;
        if (!blanketDone && Math.abs(x - blanketX) <= HIT && Math.abs(y - KNOB_Y) <= HIT) {
            grab = GRAB_BLANKET;
            wheel = 0;
            sound(Game.S_BUTTON);
            return;
        }
        if (!pillowSnapped && Math.abs(x - pillowX) <= HIT + 4 && Math.abs(y - pillowY) <= HIT) {
            grab = GRAB_PILLOW;
            offX = pillowX - x;
            offY = pillowY - y;
            sound(Game.S_BUTTON);
            return;
        }
        for (int i = 0; i < toyCount; i++) {
            if (toyIn[i]) continue;
            if (Math.abs(x - toyX[i]) <= HIT && Math.abs(y - toyY[i]) <= HIT) {
                grab = GRAB_TOY;
                grabIndex = i;
                offX = toyX[i] - x;
                offY = toyY[i] - y;
                sound(Game.S_BUTTON);
                return;
            }
        }
    }

    @Override
    void onMove(float x, float y) {
        if (grab == GRAB_BLANKET) {
            if (stretchTo(Math.max(x, targetEdge))) progressed();
        } else if (grab == GRAB_PILLOW) {
            pillowX = x + offX;
            pillowY = y + offY;
            if (Math.hypot(pillowX - headX(), pillowY - HEAD_Y) <= SNAP) {
                snapPillow();
                progressed();
            }
        } else if (grab == GRAB_TOY) {
            toyX[grabIndex] = clamp(x + offX, 4, viewW - 4);
            toyY[grabIndex] = clamp(y + offY, Bonus.TOP + 4, Game.H - 4);
        }
    }

    @Override
    void onUp(float x, float y) {
        if (grab == GRAB_PILLOW) {
            if (Math.hypot(pillowX - headX(), pillowY - HEAD_Y) <= SNAP) {
                snapPillow();
                progressed();
            } else {
                pillowShake = 0.4f;
                sound(Game.S_BOING);
            }
        } else if (grab == GRAB_TOY) {
            int i = grabIndex;
            if (inToyBox(toyX[i], toyY[i])) {
                toyIn[i] = true;
                toySpark[i] = 0.6f;
                sound(Game.S_COIN);
                progressed();
            } else {
                toyShake[i] = 0.4f;
                sound(Game.S_BOING);
            }
        }
        grab = GRAB_NONE;
    }

    @Override
    void help() {
        if (!blanketDone) {
            stretchTo(Math.max(targetEdge, blanketX - BLANKET_STEP));
            return;
        }
        if (!pillowSnapped) {
            snapPillow();
            return;
        }
        int i = nextToy();
        if (i >= 0) {
            toyIn[i] = true;
            toySpark[i] = 0.6f;
            sound(Game.S_COIN);
        }
    }

    @Override
    void tick(float dt) {
        pillowShake = Math.max(0, pillowShake - dt);
        pillowSpark = Math.max(0, pillowSpark - dt);
        for (int i = 0; i < toyCount; i++) {
            toyShake[i] = Math.max(0, toyShake[i] - dt);
            toySpark[i] = Math.max(0, toySpark[i] - dt);
        }
    }

    float toyBoxCx() {
        return cx - 82;
    }

    boolean inToyBox(float x, float y) {
        return x >= cx - 102 && x <= cx - 62 && y >= 134 && y <= 176;
    }

    /** Pulls the blanket edge left to newX. Only ever to the left, so the progress never goes back. Returns true if it moved. */
    private boolean stretchTo(float newX) {
        if (newX >= blanketX) return false;
        wheel += blanketX - newX;
        blanketX = newX;
        if (wheel >= 10) {
            wheel = 0;
            sound(Game.S_WHOOSH);
        }
        if (!blanketDone && blanketX <= targetEdge) {
            blanketDone = true;
            blanketX = targetEdge;
            sound(Game.S_UNLOCK);
        }
        return true;
    }

    private void snapPillow() {
        pillowSnapped = true;
        pillowX = headX();
        pillowY = HEAD_Y;
        grab = GRAB_NONE;
        pillowSpark = 0.6f;
        sound(Game.S_TWEET);
    }

    /** A random free spot on the floor, in front of the bed and right of the toy box, far from the things already placed. */
    private float[] freeSpot(List<float[]> placed) {
        float[] spot = null;
        for (int tries = 0; tries < 200; tries++) {
            spot = new float[]{cx - 34 + rnd.nextFloat() * 118, 146 + rnd.nextFloat() * 20};
            boolean clear = true;
            for (float[] o : placed) {
                if (Math.hypot(spot[0] - o[0], spot[1] - o[1]) < 26) {
                    clear = false;
                    break;
                }
            }
            if (clear) break;
        }
        placed.add(spot);
        return spot;
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
