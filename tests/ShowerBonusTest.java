package com.g12k.papai;

/** Shower bonus: the soap turns the mud into foam, the water rinses the foam, and the spots sit on the boy. */
public final class ShowerBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("shower", ShowerBonus::new);
        spotsAreOnTheBoy(k);
        soapTurnsMudIntoFoam(k);
        rinsingNeedsTheWaterOn(k);
        k.finish("ShowerBonusTest");
    }

    static void spotsAreOnTheBoy(BonusKit k) {
        boolean count = true, place = true;
        for (long seed = 1; seed <= 30; seed++) {
            ShowerBonus b = new ShowerBonus(BonusKit.game(320), seed);
            if (b.spotCount < 5 || b.spotCount > 8) count = false;
            for (int i = 0; i < b.spotCount; i++) {
                float x = b.spotX[i], y = b.spotY[i];
                if (x < 120 || x > 200 || y < 60 || y > 166) place = false;
            }
        }
        k.check(count, "every shower has 5 to 8 mud spots");
        k.check(place, "the mud spots are on the face, arms and legs of the boy, never under the title bar");
    }

    /** Drags the soap back and forth over one spot until its mud turns into foam. */
    static void scrub(ShowerBonus b, int i) {
        float x = b.spotX[i], y = b.spotY[i];
        b.onDown(x, y);
        for (int n = 0; n < 60 && b.state[i] == ShowerBonus.MUD; n++) {
            b.onMove(x + (n % 2 == 0 ? 6 : -6), y);
            b.update(BonusKit.DT);
        }
        b.onUp(x, y);
    }

    static void soapTurnsMudIntoFoam(BonusKit k) {
        ShowerBonus b = new ShowerBonus(BonusKit.game(320), 7);
        scrub(b, 0);
        k.check(b.state[0] == ShowerBonus.FOAM && b.soaped == 1, "scrubbing a mud spot with the soap turns it into foam");
        k.check(Math.abs(b.progress() - 1f / (2 * b.spotCount)) < 1e-4f, "one foam is one step of the progress bar (both stages count)");
        ShowerBonus far = new ShowerBonus(BonusKit.game(320), 7);
        far.onDown(5, 178);
        for (int n = 0; n < 40; n++) far.onMove(5 + (n % 2) * 6, 178);
        far.onUp(5, 178);
        k.check(far.progress() == 0 && far.soaped == 0, "the soap away from every spot does nothing");
    }

    static void rinsingNeedsTheWaterOn(BonusKit k) {
        ShowerBonus b = new ShowerBonus(BonusKit.game(320), 7);
        for (int i = 0; i < b.spotCount; i++) scrub(b, i);
        k.check(b.stage == ShowerBonus.STAGE_RINSE, "when all the mud is foam the second stage starts");

        b.onDown(b.headX, 60);
        for (float x = b.headX; x >= 40; x -= 4) b.onMove(x, 60);
        b.onUp(40, 60);
        k.check(Math.abs(b.progress() - 0.5f) < 1e-4f && b.rinsed == 0, "dragging the shower head with the water off rinses nothing");

        b.onDown(ShowerBonus.HANDLE_X + 12, ShowerBonus.HANDLE_Y + 10);
        b.onUp(ShowerBonus.HANDLE_X + 12, ShowerBonus.HANDLE_Y + 10);
        k.check(b.water, "tapping the shower handle turns the water on");

        b.onDown(b.headX, 60);
        for (float x = 40; x <= 280; x += 4) b.onMove(x, 60);
        b.onUp(280, 60);
        k.check(b.progress() >= 1f && b.rinsed == b.spotCount, "sweeping the head side to side with the water on rinses every spot");
        b.update(BonusKit.DT);
        k.check(b.done(), "the bonus is done after the last spot is rinsed");
    }
}
