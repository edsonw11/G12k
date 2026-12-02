package com.g12k.papai.finale;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The party in the school: confetti bursts on their own now and then (timing from the seed) and on every tap with a cheer,
 * then the group photo with its flash. Enough taps or enough time moves the party to the photo. No Android classes, no link to the game class.
 */
public final class CelebrationRules {
    public enum State { PARTY, PHOTO, DONE }

    public static final int TAPS_FOR_PHOTO = 5, TAP_PIECES = 26, AUTO_PIECES = 14, COLORS = 5;
    public static final float PARTY_MAX = 14f, PHOTO_TIME = 3.2f, FLASH_TIME = 0.5f, GRAVITY = 70f;
    public static final float AUTO_MIN = 0.9f, AUTO_MAX = 1.8f;

    /** One piece of confetti. */
    public static final class Piece {
        public float x, y, vx, vy, life;
        public int color;
    }

    private final Random rnd;
    private final float width, height;
    private final List<Piece> pieces = new ArrayList<>();
    private State state = State.PARTY;
    private float time, nextAuto, photoTime;
    private int taps, cheers, pendingCheers;
    private boolean photoShot;

    public CelebrationRules(long seed, float width, float height) {
        this.rnd = new Random(seed);
        this.width = width;
        this.height = height;
        nextAuto = interval();
    }

    private float interval() {
        return AUTO_MIN + rnd.nextFloat() * (AUTO_MAX - AUTO_MIN);
    }

    private void burst(float x, float y, int n) {
        for (int i = 0; i < n; i++) {
            Piece p = new Piece();
            p.x = x;
            p.y = y;
            double a = rnd.nextDouble() * Math.PI * 2;
            float speed = 25 + rnd.nextFloat() * 55;
            p.vx = (float) Math.cos(a) * speed;
            p.vy = (float) Math.sin(a) * speed - 30;
            p.life = 2.2f + rnd.nextFloat() * 1.2f;
            p.color = rnd.nextInt(COLORS);
            pieces.add(p);
        }
    }

    /** A tap in the party: a burst under the finger and a cheer. False when the party is over (nothing happens). */
    public boolean tap(float x, float y) {
        if (state != State.PARTY) return false;
        taps++;
        cheers++;
        pendingCheers++;
        burst(x, y, TAP_PIECES);
        return true;
    }

    public void update(float dt) {
        time += dt;
        for (int i = pieces.size() - 1; i >= 0; i--) {
            Piece p = pieces.get(i);
            p.life -= dt;
            if (p.life <= 0 || p.y > height + 6) {
                pieces.remove(i);
                continue;
            }
            p.vy += GRAVITY * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
        }
        if (state == State.PARTY) {
            nextAuto -= dt;
            if (nextAuto <= 0) {
                nextAuto += interval();
                burst(8 + rnd.nextFloat() * (width - 16), 20 + rnd.nextFloat() * 50, AUTO_PIECES);
            }
            if (taps >= TAPS_FOR_PHOTO || time >= PARTY_MAX) {
                state = State.PHOTO;
                photoTime = 0;
                photoShot = true;
            }
        } else if (state == State.PHOTO) {
            photoTime += dt;
            if (photoTime >= PHOTO_TIME) state = State.DONE;
        }
    }

    public State state() {
        return state;
    }

    public boolean done() {
        return state == State.DONE;
    }

    public int taps() {
        return taps;
    }

    public int cheers() {
        return cheers;
    }

    public List<Piece> pieces() {
        return pieces;
    }

    /** 1 at the moment of the photo, down to 0 in FLASH_TIME; 0 in the party. */
    public float flash() {
        if (state == State.PARTY) return 0;
        return Math.max(0, 1 - photoTime / FLASH_TIME);
    }

    /** True once after the photo is taken (for the camera click sound). */
    public boolean takePhotoShot() {
        boolean s = photoShot;
        photoShot = false;
        return s;
    }

    /** Cheers heard since the last call (taps), for the sounds. */
    public int takeCheers() {
        int n = pendingCheers;
        pendingCheers = 0;
        return n;
    }
}
