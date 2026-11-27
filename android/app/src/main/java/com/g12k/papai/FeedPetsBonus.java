package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Feed the pets: a dog, a cat, or both. Each pet has a food bowl and a water bowl.
 * Drag the food bag onto a food bowl: it pours in 3 steps. Drag the water bottle onto a water bowl: one drop fills it.
 * When a pet has food and water, it eats, with a sound and hearts.
 * Rules only, no Android classes. The drawing lives in FeedPetsBonusView.
 */
final class FeedPetsBonus extends Bonus {
    static final int DOG = 0, CAT = 1, BOTH = 2;
    static final int FOOD_STEPS = 3;
    static final float EAT_TIME = 1.6f;
    static final float BOWL_Y = 146f;
    static final float PET_BOTTOM = 136f;
    static final float BOWL_OFFSET = 16f; // a pet's food bowl is this far left of it, its water bowl this far right
    static final float BOWL_HIT = 18f;    // an item dropped this close (each axis) to a bowl center lands in it
    static final float ITEM_HIT = 20f;    // an item is grabbed this close (each axis) to its center
    static final float ZONE_LEFT = 6f;
    static final float SHAKE = 0.4f;      // seconds an item shakes after a wrong drop
    static final int NONE = -1, BAG = 0, BOTTLE = 1;

    final int pets;
    final int[] kind;      // DOG or CAT for each pet
    final float[] petX;    // center x of each pet
    final int[] food;      // pours so far, 0 to FOOD_STEPS
    final boolean[] water, eaten;
    final float[] eatT;    // seconds left in the eating animation
    final float bagHomeX, bagHomeY, bottleHomeX, bottleHomeY;
    float bagX, bagY, bottleX, bottleY;
    float bagShake, bottleShake;
    final List<float[]> hearts = new ArrayList<>(); // x, y, life
    private final String heading;
    private int held = NONE;
    private float grabX, grabY;

    FeedPetsBonus(Game game, long seed) {
        super(game, seed);
        int mode = rnd.nextInt(3);
        pets = mode == BOTH ? 2 : 1;
        kind = mode == BOTH ? new int[]{DOG, CAT} : new int[]{mode};
        heading = mode == DOG ? "DAR COMIDA PARA O CACHORRO" : mode == CAT ? "DAR COMIDA PARA O GATO" : "DAR COMIDA PARA OS DOIS";
        food = new int[pets];
        water = new boolean[pets];
        eaten = new boolean[pets];
        eatT = new float[pets];
        petX = new float[pets];
        float zoneW = viewW - 48f - ZONE_LEFT;
        for (int p = 0; p < pets; p++) petX[p] = ZONE_LEFT + zoneW * (2 * p + 1) / (2 * pets);
        bagHomeX = viewW - 36f;
        bagHomeY = 104f;
        bottleHomeX = viewW - 36f;
        bottleHomeY = 146f;
        bagX = bagHomeX;
        bagY = bagHomeY;
        bottleX = bottleHomeX;
        bottleY = bottleHomeY;
    }

    @Override
    String title() {
        return heading;
    }

    /** Each pet has 5 steps: 3 pours, the water and the meal. */
    @Override
    float progress() {
        return units() / (float) ((FOOD_STEPS + 2) * pets);
    }

    int units() {
        int n = 0;
        for (int p = 0; p < pets; p++) {
            n += food[p];
            if (water[p]) n++;
            if (eaten[p]) n++;
        }
        return n;
    }

    /** Bowl index: 0 to pets-1 are the food bowls, pets to 2*pets-1 are the water bowls. */
    float bowlX(int b) {
        return b < pets ? petX[b] - BOWL_OFFSET : petX[b - pets] + BOWL_OFFSET;
    }

    /** The bowl under a point (within BOWL_HIT on each axis), nearest first, or -1. */
    int bowlAt(float x, float y) {
        int best = -1;
        float bestD = Float.MAX_VALUE;
        for (int b = 0; b < 2 * pets; b++) {
            float dx = Math.abs(x - bowlX(b)), dy = Math.abs(y - BOWL_Y);
            if (dx > BOWL_HIT || dy > BOWL_HIT) continue;
            float d = dx * dx + dy * dy;
            if (d < bestD) {
                bestD = d;
                best = b;
            }
        }
        return best;
    }

    boolean near(float cx, float cy, float x, float y) {
        return Math.abs(x - cx) <= ITEM_HIT && Math.abs(y - cy) <= ITEM_HIT;
    }

    boolean foodLeft() {
        for (int p = 0; p < pets; p++) if (food[p] < FOOD_STEPS) return true;
        return false;
    }

    boolean waterLeft() {
        for (int p = 0; p < pets; p++) if (!water[p]) return true;
        return false;
    }

    @Override
    void onDown(float x, float y) {
        if (held != NONE) return;
        if (near(bottleX, bottleY, x, y)) {
            held = BOTTLE;
            grabX = bottleX - x;
            grabY = bottleY - y;
        } else if (near(bagX, bagY, x, y)) {
            held = BAG;
            grabX = bagX - x;
            grabY = bagY - y;
        }
    }

    @Override
    void onMove(float x, float y) {
        follow(x, y);
    }

    private void follow(float x, float y) {
        if (held == BAG) {
            bagX = x + grabX;
            bagY = y + grabY;
        } else if (held == BOTTLE) {
            bottleX = x + grabX;
            bottleY = y + grabY;
        }
    }

    @Override
    void onUp(float x, float y) {
        if (held == NONE) return;
        follow(x, y);
        int before = units();
        if (held == BAG) dropBag();
        else dropBottle();
        held = NONE;
        if (units() > before) progressed();
    }

    /** The bag pours into a food bowl that is not full. Anything else: a soft boing, and the bag goes back. */
    private void dropBag() {
        int b = bowlAt(bagX, bagY);
        bagX = bagHomeX;
        bagY = bagHomeY;
        if (b < 0 || b >= pets || food[b] >= FOOD_STEPS) {
            bagShake = SHAKE;
            sound(Game.S_BOING);
            return;
        }
        food[b]++;
        sound(food[b] == FOOD_STEPS ? Game.S_FRUIT : Game.S_WHOOSH);
        checkEat(b);
    }

    /** The bottle fills a water bowl that is empty. Anything else: a soft boing, and the bottle goes back. */
    private void dropBottle() {
        int b = bowlAt(bottleX, bottleY);
        bottleX = bottleHomeX;
        bottleY = bottleHomeY;
        if (b < pets || water[b - pets]) {
            bottleShake = SHAKE;
            sound(Game.S_BOING);
            return;
        }
        water[b - pets] = true;
        sound(Game.S_COIN);
        checkEat(b - pets);
    }

    private void checkEat(int p) {
        if (eaten[p] || food[p] < FOOD_STEPS || !water[p]) return;
        eaten[p] = true;
        eatT[p] = EAT_TIME;
        sound(kind[p] == DOG ? Game.S_TALK_LO : Game.S_MEOW);
        for (int k = 0; k < 3; k++) hearts.add(new float[]{petX[p] - 6 + k * 6, PET_BOTTOM - 34 - k * 3, 1.2f});
    }

    /** One small step for the child: one pour, or one water fill. */
    @Override
    void help() {
        for (int p = 0; p < pets; p++) {
            if (food[p] < FOOD_STEPS) {
                food[p]++;
                sound(food[p] == FOOD_STEPS ? Game.S_FRUIT : Game.S_WHOOSH);
                checkEat(p);
                return;
            }
        }
        for (int p = 0; p < pets; p++) {
            if (!water[p]) {
                water[p] = true;
                sound(Game.S_COIN);
                checkEat(p);
                return;
            }
        }
    }

    @Override
    void tick(float dt) {
        for (int p = 0; p < pets; p++) eatT[p] = Math.max(0, eatT[p] - dt);
        bagShake = Math.max(0, bagShake - dt);
        bottleShake = Math.max(0, bottleShake - dt);
        for (int i = hearts.size() - 1; i >= 0; i--) {
            float[] h = hearts.get(i);
            h[1] -= 14 * dt;
            h[2] -= dt;
            if (h[2] <= 0) hearts.remove(i);
        }
    }
}
