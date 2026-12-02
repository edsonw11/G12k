package com.g12k.papai;

/** The bonus factory: every known kind builds its own screen, and an unknown kind is an error, never a silent TeethBonus. */
public final class BonusesTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        boolean ownScreens = true;
        for (int kind = 0; kind <= Bonuses.POP; kind++) {
            Bonus b = Bonuses.create(kind, BonusKit.game(320), 1);
            ownScreens &= b != null && (kind == Bonuses.TEETH || !(b instanceof TeethBonus));
        }
        k.check(ownScreens, "every kind from 0 to POP builds its own screen (only TEETH builds a TeethBonus)");
        k.check(Bonuses.create(Bonuses.TEETH, BonusKit.game(320), 1) instanceof TeethBonus, "the teeth kind still builds the teeth screen");
        for (int kind : new int[]{Bonuses.POP + 1, 99, -1}) {
            boolean threw = false;
            String message = null;
            try {
                Bonuses.create(kind, BonusKit.game(320), 1);
            } catch (IllegalArgumentException e) {
                threw = true;
                message = e.getMessage();
            }
            k.check(threw && message != null && message.contains(String.valueOf(kind)),
                    "unknown kind " + kind + " throws IllegalArgumentException with the kind in the message" + (message == null ? "" : " (" + message + ")"));
        }
        k.finish("BonusesTest");
    }
}
