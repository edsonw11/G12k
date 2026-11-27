package com.g12k.papai;

/** Builds the side scrolling path: where every house, tree, coin, fruit, crate, zombie, spring and prank goes. */
final class Level {
    private final Game g;

    Level(Game g) {
        this.g = g;
    }

    /** The whole path from home to school: scenery, coins, fruits, friends to stomp, springs, boosts, pranks. */
    void build() {
        g.things.clear();
        g.decor.clear();
        g.decor.add(new Decor(Game.D_HOME, 0, 0));
        // neighborhood
        for (int i = 0; i < 7; i++) g.decor.add(new Decor(Game.D_HOUSE, 180 + i * 250, i % 3));
        for (float t : new float[]{330, 830, 1130, 1480}) g.decor.add(new Decor(Game.D_TREE, t, 0));
        g.decor.add(new Decor(Game.D_BUSH, 1556, 1));
        coinRow(180, 5);
        fruit(300, 0);
        add(Game.BOX, 420); coinArc(412);
        fruit(520, 1);
        coinRow(600, 4);
        add(Game.SPRING, 720); fruitHigh(760, 2); fruitHigh(790, 3); fruitHigh(820, 0);
        add(Game.PUDDLE, 940);
        fruit(1040, 2);
        coinRow(1120, 4);
        add(Game.ZOMBIE, 1000).variant = 1;
        add(Game.ZOMBIE, 1330);
        add(Game.BOOST, 1360); coinRow(1410, 6);
        add(Game.THIEF, 1560);
        fruit(1680, 3); add(Game.FRUIT, 1760).y = Game.GROUND - 52;
        add(Game.BOX, 1840); coinArc(1832);
        // park
        for (float t = 1950; t < 3460; t += 150) g.decor.add(new Decor(Game.D_TREE, t, 1));
        for (float t = 2020; t < 3460; t += 300) g.decor.add(new Decor(Game.D_BUSH, t, 0));
        fruit(1950, 0); coinRow(2000, 4);
        add(Game.DOG, 2300);
        add(Game.SPRING, 2300); fruitHigh(2340, 1); fruitHigh(2370, 2); fruitHigh(2400, 3);
        fruit(2520, 0);
        add(Game.MONSTER, 2700);
        add(Game.HOLE, 2760); coinArc(2754);
        add(Game.BOOST, 2860); coinRow(2910, 6);
        fruit(3050, 1);
        add(Game.SPRING, 3150); fruitHigh(3190, 2); fruitHigh(3220, 3);
        add(Game.ZOMBIE, 2580).variant = 2;
        add(Game.ZOMBIE, 3330).variant = 3;
        fruit(3380, 0); coinRow(3420, 3);
        // street and crossing
        for (float t : new float[]{3510, 3590, 3665, 3920, 4000, 4140}) g.decor.add(new Decor(Game.D_BUILDING, t, (int) (t / 7) % 3));
        g.decor.add(new Decor(Game.D_LAMP, 3560, 0));
        fruit(3600, 1); coinRow(3640, 4);
        fruit(3950, 2);
        // final neighborhood (only walked when the truck was not unlocked)
        for (int i = 0; i < 11; i++) g.decor.add(new Decor(Game.D_HOUSE, 4230 + i * 270, (i + 1) % 3));
        for (float t : new float[]{4500, 5040, 5580, 6120, 6660}) g.decor.add(new Decor(Game.D_TREE, t, 0));
        coinRow(4250, 5); fruit(4300, 1);
        add(Game.BOX, 4420); coinArc(4412);
        fruit(4480, 2); fruit(4540, 3);
        add(Game.SPRING, 4650); fruitHigh(4690, 0); fruitHigh(4720, 1); fruitHigh(4750, 2);
        fruit(4880, 1); fruit(5180, 2); fruit(5330, 3); fruit(5600, 0);
        add(Game.DOG, 5000);
        add(Game.BOOST, 5050); coinRow(5100, 6);
        add(Game.ZOMBIE, 5450).variant = 3;
        add(Game.ZOMBIE, 6250).variant = 2;
        add(Game.MONSTER, 5700);
        add(Game.PUDDLE, 5820);
        fruit(5900, 0);
        add(Game.HOLE, 6100); coinArc(6094);
        coinRow(6300, 4);
        add(Game.SPRING, 6500); coinHigh(6540); coinHigh(6570); coinHigh(6600);
        add(Game.BOX, 6800); coinArc(6792);
        fruit(6950, 1); coinRow(7000, 4);
        g.decor.add(new Decor(Game.D_SCHOOL, Game.SCHOOL_X, 0));
        if (g.trio()) { // the three cousins: twice the trash cans and doorbells, and more puddles to jump in
            for (float t : new float[]{860, 1700, 2620, 4580, 5560, 6680}) add(Game.TRASH, t);
            for (float t : new float[]{715, 1465, 4535, 5135, 6205}) add(Game.DOORBELL, t);
            for (float t : new float[]{1600, 3080, 4960, 6000}) add(Game.PUDDLE, t);
            for (float t : new float[]{2550, 5960}) add(Game.BALL, t);
            add(Game.HOSE, 3150);
            for (float t : new float[]{1900, 4400, 6560}) add(Game.PIGEONS, t);
        }
        if (g.mischief()) { // more things to do: kick a ball into a window, the garden hose, pigeons to scare
            for (float t : new float[]{1080, 4700, 6150}) add(Game.BALL, t);
            for (float t : new float[]{2240, 5380}) add(Game.HOSE, t);
            for (float t : new float[]{2450, 3250, 5750, 6900}) add(Game.PIGEONS, t);
        }
        if (g.mischief()) { // the two cousins get up to mischief
            for (float t : new float[]{560, 1240, 2160, 4360, 5260, 6420}) add(Game.TRASH, t);
            for (float t : new float[]{465, 1215, 4805, 5885}) add(Game.DOORBELL, t);
            add(Game.TRIKE, 2050);
        }
        harder();
    }

    /** Later phases: more zombies, monsters and boxes on the way (never on the crossing or near a special stage). */
    private void harder() {
        if (g.chapter == null || g.chapter.number < 2) return;
        java.util.Random r = g.bonuses.rnd;
        int extra = (g.chapter.number - 1) * 3;
        int[] kinds = {Game.ZOMBIE, Game.MONSTER, Game.BOX, Game.PUDDLE};
        for (int i = 0; i < extra; i++) {
            float x = 500 + r.nextFloat() * (Game.STOP_X - 900);
            if (Math.abs(x - Game.BOTTLE_X) < 120 || Math.abs(x - Game.TAXI_X) < 120) continue;
            if (x > Game.ROAD_START - 400 && x < Game.GARAGE_X + 120) continue;
            Thing t = add(kinds[r.nextInt(kinds.length)], x);
            if (t.kind == Game.ZOMBIE) t.variant = r.nextInt(4);
        }
    }

    Thing add(int kind, float x) {
        Thing t = new Thing();
        t.kind = kind;
        t.x = x;
        switch (kind) {
            case Game.BOX: t.w = 12; t.h = 12; break;
            case Game.PUDDLE: t.w = 24; t.h = 4; break;
            case Game.HOLE: t.w = 20; t.h = 6; break;
            case Game.DOG: t.w = 18; t.h = 12; break;
            case Game.MONSTER: t.w = 14; t.h = 12; break;
            case Game.ZOMBIE: t.w = 14; t.h = 22; break;
            case Game.THIEF: t.w = 16; t.h = 20; break;
            case Game.SPRING: t.w = 14; t.h = 14; break;
            case Game.BOOST: t.w = 26; t.h = 4; break;
            case Game.LOOSE: t.w = 8; t.h = 8; break;
            case Game.TRASH: t.w = 12; t.h = 16; break;
            case Game.DOORBELL: t.w = 4; t.h = 4; break;
            case Game.TRIKE: t.w = 30; t.h = 20; break;
            case Game.BALL: t.w = 8; t.h = 8; break;
            case Game.HOSE: t.w = 16; t.h = 6; break;
            case Game.PIGEONS: t.w = 24; t.h = 6; break;
            default: t.w = 10; t.h = 10; break;
        }
        t.y = Game.GROUND - t.h;
        g.things.add(t);
        return t;
    }

    private void coinRow(float x0, int n) {
        for (int i = 0; i < n; i++) add(Game.COIN, x0 + i * 16).y = Game.GROUND - 16;
    }

    private void coinArc(float center) {
        for (int i = -2; i <= 2; i++) add(Game.COIN, center + i * 14).y = Game.GROUND - 58 - (2 - Math.abs(i)) * 6;
    }

    private void coinHigh(float x0) {
        add(Game.COIN, x0).y = Game.GROUND - 95;
    }

    private void fruit(float x0, int variant) {
        Thing t = add(Game.FRUIT, x0);
        t.variant = variant;
        t.y = Game.GROUND - 14;
    }

    private void fruitHigh(float x0, int variant) {
        Thing t = add(Game.FRUIT, x0);
        t.variant = variant;
        t.y = Game.GROUND - 95;
    }
}
