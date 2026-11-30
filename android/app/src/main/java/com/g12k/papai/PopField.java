package com.g12k.papai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The floating targets of the pop it bonus: balloons, cloud monsters and robots with a letter or a word rise from the bottom
 * in lanes, drift a little and float away at the top. The field always keeps the current answer on screen and never puts
 * two targets of the same item together. Rules only, no Android classes, seedable.
 */
final class PopField {
    static final float RISE = 20f, SPAWN_Y = Game.H + 16f, GONE_Y = Bonus.TOP - 20f, LANE_GAP = 46f;

    final List<PopTarget> targets = new ArrayList<>();
    private final int lanes;
    private final float laneW, left;
    private final Random rnd;
    private int made;

    PopField(int viewW, Random rnd) {
        this.rnd = rnd;
        this.lanes = lanesFor(viewW);
        this.laneW = (viewW - 16f) / lanes;
        this.left = 8f;
    }

    /** How many lanes fit a screen width (240 gives 4, 420 gives 7). */
    static int lanesFor(int viewW) {
        return Math.max(3, Math.min(7, (int) ((viewW - 16f) / 56f)));
    }

    /** How many targets float at the same time. */
    int wanted() {
        return Math.max(3, lanes - 1);
    }

    float laneX(int lane) {
        return left + laneW * (lane + 0.5f);
    }

    int laneOf(float x) {
        return Math.max(0, Math.min(lanes - 1, (int) ((x - left) / laneW)));
    }

    int lanes() {
        return lanes;
    }

    /** The first screen: the answer and the others already floating at different heights, so it is never empty. */
    void prime(PopTargetRules rules) {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < lanes; i++) free.add(i);
        java.util.Collections.shuffle(free, rnd);
        List<PopTargetRules.Item> others = distractors(rules, Math.min(wanted(), lanes) - 1);
        int n = Math.min(Math.min(wanted(), lanes), others.size() + 1);
        for (int i = 0; i < n; i++) {
            PopTargetRules.Item it = i == 0 ? rules.answer() : others.get(i - 1);
            PopTarget t = make(it, free.get(i));
            t.by = 62f + (i * 41f) % 90f + rnd.nextInt(10);
            t.y = t.by;
        }
    }

    /** Moves everything, removes what floated away or burst, and brings new ones up from the bottom. */
    void update(float dt, float calm, PopTargetRules rules) {
        for (int i = targets.size() - 1; i >= 0; i--) {
            PopTarget t = targets.get(i);
            t.by -= RISE * calm * dt;
            t.move(dt, calm);
            if (t.popped || t.by < GONE_Y) targets.remove(i);
        }
        if (answerTarget(rules) == null) {
            int lane = freeLane();
            make(rules.answer(), lane >= 0 ? lane : rnd.nextInt(lanes));
        }
        int guard = 0;
        while (targets.size() < wanted() && guard++ < 4) {
            int lane = freeLane();
            if (lane < 0) break;
            List<PopTargetRules.Item> d = distractors(rules, 1);
            if (d.isEmpty()) break;
            make(d.get(0), lane);
        }
    }

    /** The target that is the right answer now (not burst), or null. */
    PopTarget answerTarget(PopTargetRules rules) {
        for (PopTarget t : targets) if (!t.popped && rules.isAnswer(t.item)) return t;
        return null;
    }

    /** The target nearest to a point (null when none): a tap always aims at something, so a small child never misses. */
    PopTarget nearest(float x, float y) {
        PopTarget best = null;
        float bd = Float.MAX_VALUE;
        for (PopTarget t : targets) {
            if (t.popped) continue;
            float dx = Math.abs(x - t.x), dy = Math.abs(y - (t.y + t.hh * 0.5f));
            float d = dx * dx + dy * dy;
            if (d < bd) {
                bd = d;
                best = t;
            }
        }
        return best;
    }

    private PopTarget make(PopTargetRules.Item item, int lane) {
        PopTarget t = new PopTarget(made++ % 3, item, laneX(lane), SPAWN_Y);
        t.ph = rnd.nextFloat() * 6.28f;
        t.f = 1.1f + rnd.nextFloat() * 0.6f;
        targets.add(t);
        return t;
    }

    /** n items to float besides the answer: never the answer, never one already on screen. */
    private List<PopTargetRules.Item> distractors(PopTargetRules rules, int n) {
        Set<String> onScreen = new HashSet<>();
        for (PopTarget t : targets) if (t.item != null) onScreen.add(t.item.id);
        List<PopTargetRules.Item> out = new ArrayList<>();
        for (PopTargetRules.Item it : rules.choices(Math.max(n + 3, 5))) {
            if (rules.isAnswer(it) || onScreen.contains(it.id)) continue;
            out.add(it);
            if (out.size() >= n) break;
        }
        return out;
    }

    /** A lane with no target near the bottom (a random one among those), or the emptiest lane when all are busy. */
    private int freeLane() {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < lanes; i++) {
            boolean busy = false;
            for (PopTarget t : targets) busy |= laneOf(t.bx) == i && t.by > SPAWN_Y - LANE_GAP;
            if (!busy) free.add(i);
        }
        if (free.isEmpty()) return -1;
        return free.get(rnd.nextInt(free.size()));
    }
}
