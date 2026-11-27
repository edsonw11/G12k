package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Take a shower: a big boy in swim trunks with 5 to 8 mud spots on his face, arms and legs.
 * Stage 1: drag the soap over the spots (scrubbing) and each spot turns into foam.
 * Stage 2: tap the shower handle to turn the water on, then drag the shower head from side to side to rinse the foam away.
 * Progress covers both stages: each spot counts once for its foam and once for its rinse.
 * Rules only, no Android classes. The drawing lives in ShowerBonusView.
 */
final class ShowerBonus extends Bonus {
    static final int SPOTS_MIN = 5, SPOTS_MAX = 8;
    static final int MUD = 0, FOAM = 1, CLEAN = 2;
    static final int STAGE_SOAP = 1, STAGE_RINSE = 2;
    static final float SOAP_REACH = 12f;     // the soap must be this close to a spot to scrub it
    static final float SCRUB_PER_SPOT = 20f; // pixels of soap movement over a spot that turn its mud into foam
    static final float RINSE_REACH = 14f;    // the spray reaches this far to each side of the shower head
    static final float RINSE_PER_SPOT = 20f; // pixels the head sweeps over a foam spot to rinse it
    static final float SPOT_GAP = 14f;       // two spots are never closer than this
    static final float HEAD_MIN_X = 40f;
    static final float HEAD_Y = 36f;         // top of the shower head
    static final float FLOOR_Y = 170f;
    static final float HANDLE_X = 8f, HANDLE_Y = 96f, HANDLE_W = 24f, HANDLE_H = 22f;

    final float cx;
    final int spotCount;
    final float[] spotX, spotY;
    final int[] state;
    final float[] scrub, wash, shine;
    int soaped, rinsed;
    int stage = STAGE_SOAP;
    float soapX, soapY, headX;
    boolean soapDown, headDown, water;
    private float dropClock, waterClock;
    final List<float[]> drops = new ArrayList<>();   // x, y, falling speed
    final List<float[]> bubbles = new ArrayList<>(); // x, y, life

    ShowerBonus(Game game, long seed) {
        super(game, seed);
        cx = viewW / 2f;
        spotCount = SPOTS_MIN + rnd.nextInt(SPOTS_MAX - SPOTS_MIN + 1);
        spotX = new float[spotCount];
        spotY = new float[spotCount];
        state = new int[spotCount];
        scrub = new float[spotCount];
        wash = new float[spotCount];
        shine = new float[spotCount];
        for (int i = 0; i < spotCount; i++) {
            float[] p = randomSpot();
            for (int t = 0; t < 200 && !farFromSpots(p, i); t++) p = randomSpot();
            spotX[i] = p[0];
            spotY[i] = p[1];
        }
        soapX = viewW - 30f;
        soapY = 150f;
        headX = cx;
    }

    /** A spot on the face, an arm or a leg of the boy. */
    private float[] randomSpot() {
        float jitter = rnd.nextFloat() * 2 - 1; // -1 to 1
        switch (rnd.nextInt(5)) {
            case 0: return new float[]{cx + jitter * 9, 64 + rnd.nextFloat() * 12};        // face
            case 1: return new float[]{cx - 23 + jitter * 3, 96 + rnd.nextFloat() * 24};   // left arm
            case 2: return new float[]{cx + 23 + jitter * 3, 96 + rnd.nextFloat() * 24};   // right arm
            case 3: return new float[]{cx - 10 + jitter * 3, 140 + rnd.nextFloat() * 24};  // left leg
            default: return new float[]{cx + 10 + jitter * 3, 140 + rnd.nextFloat() * 24}; // right leg
        }
    }

    private boolean farFromSpots(float[] p, int n) {
        for (int j = 0; j < n; j++) {
            if (Math.hypot(spotX[j] - p[0], spotY[j] - p[1]) < SPOT_GAP) return false;
        }
        return true;
    }

    @Override
    String title() {
        return "TOMAR BANHO";
    }

    /** Each spot counts once for its foam and once for its rinse. */
    @Override
    float progress() {
        return (soaped + rinsed) / (2f * spotCount);
    }

    /** The first spot in the given state, or -1. */
    int firstWith(int s) {
        for (int i = 0; i < spotCount; i++) if (state[i] == s) return i;
        return -1;
    }

    boolean near(int i, float x, float y, float reach) {
        return Math.hypot(spotX[i] - x, spotY[i] - y) <= reach;
    }

    boolean touchesHandle(float x, float y) {
        return x >= HANDLE_X - 4 && x <= HANDLE_X + HANDLE_W + 4 && y >= HANDLE_Y - 4 && y <= HANDLE_Y + HANDLE_H + 4;
    }

    float clampHead(float x) {
        return Math.max(HEAD_MIN_X, Math.min(viewW - HEAD_MIN_X, x));
    }

    @Override
    void onDown(float x, float y) {
        if (stage == STAGE_SOAP) {
            soapDown = true;
            soapX = x;
            soapY = y;
            sound(Game.S_WHOOSH);
        } else if (touchesHandle(x, y)) {
            if (!water) {
                water = true;
                sound(Game.S_BEEP);
                progressed();
            }
        } else {
            headDown = true;
            if (!water) sound(Game.S_BOING);
            headX = clampHead(x);
        }
    }

    @Override
    void onMove(float x, float y) {
        int before = soaped + rinsed;
        if (stage == STAGE_SOAP) {
            moveSoap(x, y);
        } else {
            moveHead(x);
        }
        if (soaped + rinsed > before) progressed();
    }

    private void moveSoap(float x, float y) {
        if (!soapDown) return;
        float dist = (float) Math.hypot(x - soapX, y - soapY);
        soapX = x;
        soapY = y;
        if (rnd.nextFloat() < 0.5f) bubbles.add(new float[]{x + rnd.nextFloat() * 12 - 6, y + rnd.nextFloat() * 8 - 4, 0.8f});
        for (int i = 0; i < spotCount; i++) {
            if (state[i] != MUD || !near(i, x, y, SOAP_REACH)) continue;
            scrub[i] += dist;
            if (scrub[i] >= SCRUB_PER_SPOT) foam(i);
        }
    }

    /** The head follows the finger. With the water on, the spray rinses the foam it sweeps over. */
    private void moveHead(float x) {
        if (!headDown) return;
        float old = headX;
        headX = clampHead(x);
        float moved = Math.abs(headX - old);
        if (!water || moved == 0) return;
        for (int i = 0; i < spotCount; i++) {
            if (state[i] != FOAM || Math.abs(spotX[i] - headX) > RINSE_REACH) continue;
            wash[i] += moved;
            if (wash[i] >= RINSE_PER_SPOT) rinse(i);
        }
    }

    private void foam(int i) {
        state[i] = FOAM;
        soaped++;
        sound(Game.S_BUTTON);
        if (soaped == spotCount) {
            stage = STAGE_RINSE;
            soapDown = false;
            sound(Game.S_UNLOCK);
        }
    }

    private void rinse(int i) {
        state[i] = CLEAN;
        shine[i] = 0.6f;
        rinsed++;
        sound(Game.S_FRUIT);
    }

    @Override
    void onUp(float x, float y) {
        soapDown = false;
        headDown = false;
    }

    /** One small step for the child: foam one spot, or turn the water on, or rinse one spot. */
    @Override
    void help() {
        if (stage == STAGE_SOAP) {
            int i = firstWith(MUD);
            if (i >= 0) foam(i);
        } else if (!water) {
            water = true;
            sound(Game.S_BEEP);
        } else {
            int i = firstWith(FOAM);
            if (i >= 0) {
                headX = clampHead(spotX[i]);
                rinse(i);
            }
        }
    }

    @Override
    void tick(float dt) {
        for (int i = 0; i < spotCount; i++) shine[i] = Math.max(0, shine[i] - dt);
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            float[] b = bubbles.get(i);
            b[1] -= 10 * dt;
            b[2] -= dt;
            if (b[2] <= 0) bubbles.remove(i);
        }
        if (water) {
            dropClock += dt * 40;
            while (dropClock >= 1) {
                dropClock -= 1;
                drops.add(new float[]{headX - 12 + rnd.nextFloat() * 24, HEAD_Y + 10, 120 + rnd.nextFloat() * 60});
            }
            waterClock += dt;
            if (waterClock >= 0.9f) {
                waterClock = 0;
                sound(Game.S_WHOOSH);
            }
        }
        for (int i = drops.size() - 1; i >= 0; i--) {
            float[] d = drops.get(i);
            d[1] += d[2] * dt;
            if (d[1] >= FLOOR_Y) drops.remove(i);
        }
    }
}
