package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Feed the dog while the cat drinks its milk. The dog sits and looks at its empty bowl. Drag the food bag over the dog's
 * bowls: it pours in 3 steps. Drag the water bottle over them: one pour fills the water bowl. Then the dog eats (the cat
 * drinks), and the last step is a tap on the dog: the boy pets it and it jumps and barks.
 * The boy does it himself: the bag is in his right hand and the bottle in his left hand. When the child drags one of
 * them he walks along, then tips it over the bowl. The drop area is the whole space around the dog and its bowls.
 * Rules only, no Android classes. The drawing lives in FeedPetsBonusView.
 */
final class FeedPetsBonus extends Bonus {
    static final int FOOD_STEPS = 3;
    static final int STEPS = FOOD_STEPS + 3;  // 3 pours, the water, the meal, the petting
    static final float EAT_TIME = 2.4f, PET_TIME = 1.8f, PERK_TIME = 0.6f;
    static final float BOWL_Y = 154f, DOG_FEET = 146f;
    static final float BOWL_OFFSET = 20f;     // the food bowl is this far left of the dog, the water bowl this far right
    static final float DROP_PAD = 34f;        // the drop area reaches this far beyond the two bowls, sideways
    static final float DROP_TOP = 62f, DROP_BELOW = 26f; // and from this high above the floor bowls to this far below
    static final float ITEM_HIT = 20f;        // an item is grabbed this close (each axis) to its center
    static final float DOG_HIT_X = 36f, DOG_TOP = 72f, DOG_BOTTOM = 156f; // the area of a tap on the dog
    static final float BOY_FEET = 170f, BOY_H = 100f; // see BoyArt.figure
    static final float BOY_HOME_X = 38f, BOY_MIN_X = 28f, BOY_SPEED = 240f;
    static final float BAG_DX = 27f, BOTTLE_DX = -27f, HAND_Y = 132f; // what he holds, relative to the middle of the boy
    static final float POUR_TIME = 0.8f;      // seconds the bag or the bottle stays over the bowl while it pours
    static final float SHAKE = 0.4f;          // seconds an item shakes after a wrong drop
    static final float HOME_AFTER = 0.5f;     // the boy walks back home this long after pouring
    static final int NONE = -1, BAG = 0, BOTTLE = 1;

    final float dogX, catX, milkX;
    int food;                                  // pours so far, 0 to FOOD_STEPS
    boolean water, eaten, petted;
    float eatT, petT, perkT, wordT, catT;     // seconds left of the meal, the petting, an ear perk, the DOG PERRO word, the cat lapping
    float boyX = BOY_HOME_X, walk;             // the boy's middle x, and a phase that grows while he walks
    float bagX, bagY, bottleX, bottleY;
    int pouring = NONE;                        // BAG or BOTTLE while it is over a bowl
    float pourT, homeT;
    boolean walking;
    float bagShake, bottleShake;
    final List<float[]> hearts = new ArrayList<>(); // x, y, life
    int held = NONE;
    private float grabX, grabY;

    FeedPetsBonus(Game game, long seed) {
        super(game, seed);
        dogX = 142f + (viewW - 240f) * 0.6f;
        catX = Math.max(dogX + 52f, viewW - 60f);
        milkX = Math.min(catX + 22f, viewW - 14f);
        bagX = bagHomeX();
        bagY = HAND_Y;
        bottleX = bottleHomeX();
        bottleY = HAND_Y;
    }

    @Override
    String title() {
        return Lines.get("bonus.pets.title");
    }

    /** Where the bag rests: in his right hand. */
    float bagHomeX() {
        return boyX + BAG_DX;
    }

    /** Where the bottle rests: in his left hand. */
    float bottleHomeX() {
        return boyX + BOTTLE_DX;
    }

    float foodX() {
        return dogX - BOWL_OFFSET;
    }

    float waterX() {
        return dogX + BOWL_OFFSET;
    }

    /** Never 1 before the last step, the petting. */
    @Override
    float progress() {
        float p = units() / (float) STEPS;
        return petted ? 1f : Math.min(0.99f, p);
    }

    int units() {
        return food + (water ? 1 : 0) + (eaten ? 1 : 0) + (petted ? 1 : 0);
    }

    boolean fed() {
        return eaten;
    }

    /** The dog may be petted when it has eaten and finished its meal. */
    boolean petReady() {
        return eaten && eatT <= 0 && !petted;
    }

    /** The big forgiving drop area around the dog and both bowls: anywhere inside counts. */
    boolean inDropArea(float x, float y) {
        return x >= foodX() - DROP_PAD && x <= waterX() + DROP_PAD && y >= DROP_TOP && y <= BOWL_Y + DROP_BELOW;
    }

    boolean onDog(float x, float y) {
        return Math.abs(x - dogX) <= DOG_HIT_X && y >= DOG_TOP && y <= DOG_BOTTOM;
    }

    boolean near(float cx, float cy, float x, float y) {
        return Math.abs(x - cx) <= ITEM_HIT && Math.abs(y - cy) <= ITEM_HIT;
    }

    boolean foodLeft() {
        return food < FOOD_STEPS;
    }

    boolean waterLeft() {
        return !water;
    }

    @Override
    void onDown(float x, float y) {
        if (held != NONE || pouring != NONE) return;
        if (!eaten && near(bottleX, bottleY, x, y)) {
            held = BOTTLE;
            grabX = bottleX - x;
            grabY = bottleY - y;
        } else if (!eaten && near(bagX, bagY, x, y)) {
            held = BAG;
            grabX = bagX - x;
            grabY = bagY - y;
        } else if (onDog(x, y)) {
            tapDog();
        }
    }

    /** A tap on the dog: the last step when it has eaten (it jumps and barks: the view animates it from doneTime), a perked ear and a soft whine before that. */
    private void tapDog() {
        if (petReady()) {
            petted = true;
            petT = PET_TIME;
            sound(Game.S_TALK_LO);
            sound(Game.S_TALK_HI);
            for (int k = 0; k < 4; k++) hearts.add(new float[]{dogX - 14 + k * 9, DOG_FEET - 70 - (k % 2) * 6, 1.4f});
            progressed();
        } else if (!eaten) {
            perkT = PERK_TIME;
            sound(Game.S_TALK_HI);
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

    /** The bag pours into the food bowl when it is dropped anywhere over the bowl area. Anything else: a soft boing, and it goes back to his hand. */
    private void dropBag() {
        if (!inDropArea(bagX, bagY) || food >= FOOD_STEPS) {
            bagX = bagHomeX();
            bagY = HAND_Y;
            bagShake = SHAKE;
            sound(Game.S_BOING);
            return;
        }
        food++;
        startPour(BAG);
        sound(food == FOOD_STEPS ? Game.S_FRUIT : Game.S_WHOOSH);
        checkEat();
    }

    /** The bottle fills the water bowl when it is dropped anywhere over the bowl area and the bowl is empty. */
    private void dropBottle() {
        if (!inDropArea(bottleX, bottleY) || water) {
            bottleX = bottleHomeX();
            bottleY = HAND_Y;
            bottleShake = SHAKE;
            sound(Game.S_BOING);
            return;
        }
        water = true;
        startPour(BOTTLE);
        sound(Game.S_COIN);
        checkEat();
    }

    /** The item stays tipped over its bowl for a moment while it pours, and the boy stands beside it. */
    private void startPour(int item) {
        pouring = item;
        pourT = POUR_TIME;
        if (item == BAG) {
            bagX = foodX() - 10;
            bagY = BOWL_Y - 34;
        } else {
            bottleX = waterX() + 14;
            bottleY = BOWL_Y - 34;
        }
    }

    private void checkEat() {
        if (eaten || food < FOOD_STEPS || !water) return;
        eaten = true;
        eatT = EAT_TIME;
        wordT = EAT_TIME + 1.2f;
        catT = EAT_TIME + 0.6f;
        sound(Game.S_TALK_LO);
        sound(Game.S_MEOW);
        say("en", "DOG");
        say("es", "PERRO");
        for (int k = 0; k < 3; k++) hearts.add(new float[]{dogX - 8 + k * 8, DOG_FEET - 66 - k * 3, 1.3f});
    }

    /** One small step, only when autoHelp is on (the tests): in the game the child does the feeding, help() only waits for the hint. */
    @Override
    void help() {
        if (!autoHelp) return;
        if (food < FOOD_STEPS) {
            food++;
            sound(food == FOOD_STEPS ? Game.S_FRUIT : Game.S_WHOOSH);
            checkEat();
        } else if (!water) {
            water = true;
            sound(Game.S_COIN);
            checkEat();
        } else if (petReady()) {
            tapDog();
        }
    }

    /** The boy walks along with what the child drags (or pours), then waits, then goes home. After the meal he goes to pet the dog. */
    private void moveBoy(float dt) {
        int active = held != NONE ? held : pouring;
        float target = boyX;
        if (active == BAG) target = bagX - BAG_DX;
        else if (active == BOTTLE) target = bottleX - BOTTLE_DX;
        float speed = BOY_SPEED;
        if (active == NONE) {
            if (eaten) {
                target = dogX - 48f;
            } else {
                homeT += dt;
                if (homeT > HOME_AFTER) {
                    target = BOY_HOME_X;
                    speed = BOY_SPEED * 0.5f;
                }
            }
        } else {
            homeT = 0;
        }
        target = Math.max(BOY_MIN_X, Math.min(viewW - BOY_MIN_X, target));
        float step = Math.min(Math.abs(target - boyX), speed * dt);
        walking = step > 0.01f;
        if (walking) walk += dt;
        boyX += Math.signum(target - boyX) * step;
        if (active != BAG) {
            bagX = bagHomeX();
            bagY = HAND_Y;
        }
        if (active != BOTTLE) {
            bottleX = bottleHomeX();
            bottleY = HAND_Y;
        }
    }

    @Override
    void tick(float dt) {
        if (pouring != NONE) {
            pourT -= dt;
            if (pourT <= 0) {
                pourT = 0;
                pouring = NONE;
            }
        }
        moveBoy(dt);
        eatT = Math.max(0, eatT - dt);
        petT = Math.max(0, petT - dt);
        perkT = Math.max(0, perkT - dt);
        wordT = Math.max(0, wordT - dt);
        catT = Math.max(0, catT - dt);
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
