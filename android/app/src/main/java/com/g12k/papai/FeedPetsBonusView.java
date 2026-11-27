package com.g12k.papai;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/** Draws the kitchen floor, the dog and the cat with their bowls, the food bag, the water bottle and the hearts. */
final class FeedPetsBonusView implements BonusView {
    private static final int FLOOR = 0xFFE9C79B;
    private static final int FOOD_BOWL = 0xFFE0463C, WATER_BOWL = 0xFF3DA9F5, EMPTY = 0xFF5A3A2A;
    private static final int EMPTY_WATER = 0xFF2A4A6A, KIBBLE = 0xFF9A5A2A, WATER = 0xFF8FD8FF;
    private static final int BAG = 0xFFF2A93B, BAG_TOP = 0xFFD9822B, BOTTLE = 0xFF2FBF71, CAP = 0xFFE0463C;
    private static final int WHITE = 0xFFFFFFFF;

    @Override
    public void draw(Canvas c, Pix px, Bonus bonus) {
        FeedPetsBonus b = (FeedPetsBonus) bonus;
        px.rect(c, 0, FeedPetsBonus.BOWL_Y + 6, b.viewW, Game.H - FeedPetsBonus.BOWL_Y - 6, FLOOR);
        // the pets, hopping and alternating frames while they eat, with their food and water bowls
        for (int p = 0; p < b.pets; p++) {
            boolean dog = b.kind[p] == FeedPetsBonus.DOG;
            boolean eating = b.eatT[p] > 0;
            Bitmap still = dog ? px.dog0 : px.cat0;
            Bitmap chew = dog ? px.dog1 : px.cat1;
            Bitmap pic = eating && ((int) (b.time * 6)) % 2 == 0 ? chew : still;
            float hop = eating ? -Math.abs((float) Math.sin(b.time * 12)) * 4 : 0;
            float w = pic.getWidth() * 3f, h = pic.getHeight() * 3f;
            px.sprite(c, pic, b.petX[p] - w / 2, FeedPetsBonus.PET_BOTTOM - h + hop, 3);
            foodBowl(c, px, b.bowlX(p), b.food[p]);
            waterBowl(c, px, b.bowlX(b.pets + p), b.water[p]);
        }
        // the food bag and the water bottle, shaking after a wrong drop
        float bx = b.bagX + (b.bagShake > 0 ? (float) Math.sin(b.bagShake * 60) * 3 : 0), by = b.bagY;
        px.roundBox(c, bx - 11, by - 12, 22, 24, 4, BAG);
        px.rect(c, bx - 10, by - 11, 20, 5, BAG_TOP);
        px.rect(c, bx - 6, by - 1, 12, 2, WHITE);
        px.ball(c, bx - 6, by - 1, 2, WHITE);
        px.ball(c, bx + 6, by - 1, 2, WHITE);
        float tx = b.bottleX + (b.bottleShake > 0 ? (float) Math.sin(b.bottleShake * 60) * 3 : 0), ty = b.bottleY;
        px.roundBox(c, tx - 8, ty - 11, 16, 23, 5, BOTTLE);
        px.box(c, tx - 4, ty - 15, 8, 4, CAP);
        px.rect(c, tx - 5, ty - 2, 10, 6, WHITE);
        // the hearts of a pet that ate
        for (float[] h : b.hearts) px.sprite(c, px.heart, h[0] - px.heart.getWidth(), h[1] - px.heart.getHeight(), 2);
        // the hint hand: on the bag while there is food to pour, otherwise on the bottle
        if (b.showHint()) {
            float wiggle = (float) Math.sin(b.time * 8) * 4;
            if (b.foodLeft()) px.hand(c, b.bagX + wiggle, b.bagY - 12);
            else if (b.waterLeft()) px.hand(c, b.bottleX + wiggle, b.bottleY - 15);
        }
    }

    private static void foodBowl(Canvas c, Pix px, float cx, int level) {
        float cy = FeedPetsBonus.BOWL_Y;
        px.oval(c, cx, cy, 13, 7, Pix.OUTLINE);
        px.oval(c, cx, cy - 1, 12, 6, FOOD_BOWL);
        px.oval(c, cx, cy - 2, 9, 3, EMPTY);
        for (int k = 0; k < level; k++) px.circle(c, cx - 6 + k * 6, cy - 4, 2.5f, KIBBLE);
    }

    private static void waterBowl(Canvas c, Pix px, float cx, boolean full) {
        float cy = FeedPetsBonus.BOWL_Y;
        px.oval(c, cx, cy, 13, 7, Pix.OUTLINE);
        px.oval(c, cx, cy - 1, 12, 6, WATER_BOWL);
        px.oval(c, cx, cy - 2, 9, 3, full ? WATER : EMPTY_WATER);
    }
}
