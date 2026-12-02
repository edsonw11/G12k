package com.g12k.papai.racing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Builds the whole road from a seed: the same seed always gives the same waves of obstacles and coin lines. */
public final class RaceSchedule {
    public static final float FIRST_WAVE = 620f, SPACING = 620f, SPACING_SPREAD = 140f, END_MARGIN = 700f;
    public static final int COINS_PER_LINE = 5;
    public static final float COIN_GAP = 28f;

    public final List<RaceObstacle> obstacles = new ArrayList<>();
    public final List<RaceCoin> coins = new ArrayList<>();
    public int waves;

    public RaceSchedule(long seed, float length) {
        Random r = new Random(seed);
        List<RaceObstacle.Kind> bag = new ArrayList<>();
        float x = FIRST_WAVE;
        while (x < length - END_MARGIN) {
            if (bag.isEmpty()) {
                Collections.addAll(bag, RaceObstacle.Kind.values());
                Collections.shuffle(bag, r);
            }
            int mask = addWave(bag.remove(0), x, waves, r);
            addCoinLine(x - 330f, mask, r);
            waves++;
            x += SPACING + r.nextFloat() * SPACING_SPREAD;
        }
    }

    /** Adds one wave and returns the lanes it blocks. Never more than two lanes. */
    private int addWave(RaceObstacle.Kind kind, float x, int wave, Random r) {
        int lane = r.nextInt(LaneControl.LANES);
        List<RaceObstacle> added = new ArrayList<>();
        switch (kind) {
            case CONE:
                added.add(new RaceObstacle.Cone(x, lane, wave));
                if (r.nextBoolean()) added.add(new RaceObstacle.Cone(x + 18f, (lane + 1 + r.nextInt(2)) % LaneControl.LANES, wave));
                break;
            case SLOW_CAR:
                // it drifts forward while the car comes, so it starts a little behind where they will meet
                added.add(new RaceObstacle.SlowCar(x - RaceObstacle.SlowCar.SPEED * (x / 85f), lane, wave));
                break;
            case ANIMAL: {
                int from = r.nextInt(LaneControl.LANES);
                int to = from == 1 ? (r.nextBoolean() ? 0 : 2) : 1;
                added.add(new RaceObstacle.Animal(x, from, to, r.nextInt(4), wave));
                break;
            }
            default:
                added.add(new RaceObstacle.Light(x, lane, r.nextFloat() * RaceObstacle.Light.PERIOD, wave));
                break;
        }
        int mask = 0;
        for (RaceObstacle o : added) mask |= o.laneMask();
        obstacles.addAll(added);
        return mask;
    }

    /** Five coins in a lane the wave leaves free. */
    private void addCoinLine(float x, int blockedMask, Random r) {
        List<Integer> free = new ArrayList<>();
        for (int l = 0; l < LaneControl.LANES; l++) if ((blockedMask & (1 << l)) == 0) free.add(l);
        int lane = free.get(r.nextInt(free.size()));
        for (int i = 0; i < COINS_PER_LINE; i++) coins.add(new RaceCoin(x + i * COIN_GAP, lane));
    }
}
