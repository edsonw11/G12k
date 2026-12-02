package com.g12k.papai.racing;

import java.util.ArrayList;
import java.util.List;

/**
 * The rules of the taxi race, with no drawing and no Android: three lanes, a lane change with a cooldown, a road built from a seed,
 * hits that cost a few coins and a short stagger, a boost with a cooldown and the finish line. There is no game over:
 * a hit only slows the car for a moment and the race always ends at the finish.
 */
public final class TaxiRaceRules {
    public static final float LENGTH = 6800f;
    public static final float SPEED_START = 60f, SPEED_END = 110f, ACCEL = 140f;
    public static final float STAGGER_TIME = 1.0f, STAGGER_FACTOR = 0.5f, BLINK_TIME = 1.2f;
    public static final float HIT_HALF = 12f, LANE_REACH = 0.6f, COIN_HALF = 10f, LOOK_AHEAD = 190f;

    private final RaceSchedule schedule;
    private final LaneControl lanes = new LaneControl();
    private final BoostTimer boost = new BoostTimer();
    private final List<RaceEvent> events = new ArrayList<>();
    private float x, speed = SPEED_START, time, stagger, blink;
    private boolean boostHeld, finished;
    private int hits, coinsTaken, coinsLost;

    public TaxiRaceRules(long seed) {
        schedule = new RaceSchedule(seed, LENGTH);
    }

    // ---------------------------------------------------------------- input

    /** Asks for a lane change: -1 up, +1 down. */
    public boolean changeLane(int dir) {
        if (finished || !lanes.change(dir)) return false;
        events.add(new RaceEvent(RaceEvent.Type.LANE, null, 0));
        return true;
    }

    public void setBoostHeld(boolean held) {
        boostHeld = held;
    }

    // ---------------------------------------------------------------- rules

    public void tick(float dt) {
        if (finished) return;
        time += dt;
        stagger = Math.max(0f, stagger - dt);
        blink = Math.max(0f, blink - dt);
        lanes.tick(dt);
        if (boost.tick(dt, boostHeld)) events.add(new RaceEvent(RaceEvent.Type.BOOST, null, 0));
        float goal = baseSpeed() * boost.factor() * (stagger > 0f ? STAGGER_FACTOR : 1f);
        float step = ACCEL * dt;
        speed += Math.max(-step, Math.min(step, goal - speed));
        x += speed * dt;
        for (RaceObstacle o : schedule.obstacles) {
            if (o.approach(x, time)) events.add(new RaceEvent(RaceEvent.Type.WARN, o, 0));
            if (!o.spent) touch(o);
        }
        for (RaceCoin c : schedule.coins) {
            if (!c.taken && Math.abs(c.x - x) < COIN_HALF && Math.abs(c.lane - lanes.pos()) < 0.5f) {
                c.taken = true;
                coinsTaken++;
                events.add(new RaceEvent(RaceEvent.Type.COIN, null, 0));
            }
        }
        if (x >= LENGTH) {
            x = LENGTH;
            finished = true;
            events.add(new RaceEvent(RaceEvent.Type.FINISH, null, 0));
        }
    }

    /** The speed the road asks for: it rises from SPEED_START to SPEED_END along the race. */
    float baseSpeed() {
        return SPEED_START + (SPEED_END - SPEED_START) * Math.min(1f, x / LENGTH);
    }

    private void touch(RaceObstacle o) {
        if (Math.abs(o.xAt(time) - x) >= HIT_HALF || Math.abs(o.laneAt(time) - lanes.pos()) >= LANE_REACH) return;
        if (!o.dangerousAt(time)) return;
        o.spent = true;
        if (blink > 0f) return;
        hits++;
        coinsLost += o.coinCost();
        stagger = STAGGER_TIME;
        blink = BLINK_TIME;
        events.add(new RaceEvent(RaceEvent.Type.HIT, o, o.coinCost()));
        if (o.kind() == RaceObstacle.Kind.CONE || o.kind() == RaceObstacle.Kind.SLOW_CAR) veerAround(o);
    }

    /**
     * A cone or a slow car stays solid: after the hit the car veers into the nearest lane that neither this obstacle nor another
     * one close ahead blocks, so it never drives through it (the blink protects it from a second hit meanwhile).
     */
    private void veerAround(RaceObstacle hit) {
        int mask = hit.laneMask();
        for (RaceObstacle o : schedule.obstacles) {
            float d = o.xAt(time) - x;
            if (o != hit && !o.spent && d > -HIT_HALF && d < LOOK_AHEAD && o.dangerousAt(time)) mask |= o.laneMask();
        }
        int cur = lanes.lane(), best = cur;
        float bestD = 99f;
        for (int l = 0; l < LaneControl.LANES; l++) {
            if ((mask & (1 << l)) != 0) continue;
            float dist = Math.abs(l - cur) + (l == 1 ? 0f : 0.1f);
            if (dist < bestD) {
                bestD = dist;
                best = l;
            }
        }
        if (best != cur) lanes.veer(best);
    }

    /** Returns what happened since the last call and forgets it. */
    public List<RaceEvent> drainEvents() {
        List<RaceEvent> out = new ArrayList<>(events);
        events.clear();
        return out;
    }

    /**
     * The lane an autopilot (or a bot) should be in: it stays when its lane is safe, else goes to the nearest lane
     * with no obstacle in the next LOOK_AHEAD pixels.
     */
    public int suggestedLane() {
        int mask = 0;
        for (RaceObstacle o : schedule.obstacles) {
            float d = o.xAt(time) - x;
            if (o.spent || d < -HIT_HALF || d > LOOK_AHEAD) continue;
            if (!o.dangerousAt(time + Math.max(0f, d) / Math.max(speed, 1f))) continue;
            mask |= o.laneMask();
        }
        int cur = lanes.lane();
        if ((mask & (1 << cur)) == 0) return cur;
        int best = cur;
        float bestD = 99f;
        for (int l = 0; l < LaneControl.LANES; l++) {
            if ((mask & (1 << l)) != 0) continue;
            float dist = Math.abs(l - cur) + (l == 1 ? 0f : 0.1f);
            if (dist < bestD) {
                bestD = dist;
                best = l;
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- state

    public float x() {
        return x;
    }

    public float speed() {
        return speed;
    }

    public float time() {
        return time;
    }

    public boolean finished() {
        return finished;
    }

    /** 0..1 along the road. */
    public float progress() {
        return Math.min(1f, x / LENGTH);
    }

    public int lane() {
        return lanes.lane();
    }

    public float lanePos() {
        return lanes.pos();
    }

    public float laneCooldown() {
        return lanes.cooldown();
    }

    public boolean staggering() {
        return stagger > 0f;
    }

    public boolean blinking() {
        return blink > 0f;
    }

    public boolean boosting() {
        return boost.active();
    }

    /** 0..1: how ready the boost button is. */
    public float boostReady() {
        return boost.ready();
    }

    public int hits() {
        return hits;
    }

    public int coinsTaken() {
        return coinsTaken;
    }

    public int coinsLost() {
        return coinsLost;
    }

    public List<RaceObstacle> obstacles() {
        return schedule.obstacles;
    }

    public List<RaceCoin> coins() {
        return schedule.coins;
    }

    public int waves() {
        return schedule.waves;
    }
}
