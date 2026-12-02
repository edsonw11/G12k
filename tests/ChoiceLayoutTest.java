package com.g12k.papai;

/** Answer cards: at least 12 vpx (4 mm) between two neighbours, every card inside the screen, on every width from 240 to 420. */
public final class ChoiceLayoutTest {
    static final float[] MAX_WIDTHS = {64f, 70f, 72f, 76f, 104f, 112f};
    static final float MIN_GAP = ChoiceLayout.MIN_GAP;

    /** The gap between card a and card b when b comes after a in the row (or below it when the rows are stacked). */
    static float gap(float[] a, float[] b) {
        return a[1] == b[1] ? b[0] - (a[0] + a[2]) : b[1] - (a[1] + a[3]);
    }

    static String describe(float[] r) {
        return "[" + r[0] + ", " + r[1] + ", " + r[2] + ", " + r[3] + "]";
    }

    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        String gapBad = null, insideBad = null;
        for (int viewW = 240; viewW <= 420; viewW++) {
            for (int n = 2; n <= 4; n++) {
                for (float maxW : MAX_WIDTHS) {
                    String where = "viewW " + viewW + ", " + n + " cards, max width " + maxW;
                    float[][] r = new float[n][];
                    for (int i = 0; i < n; i++) r[i] = ChoiceLayout.rect(i, n, viewW, maxW, 50, 56);
                    for (int i = 0; i < n; i++) {
                        boolean inside = r[i][2] > 0 && r[i][2] <= maxW && r[i][0] >= 0 && r[i][0] + r[i][2] <= viewW;
                        if (!inside && insideBad == null) insideBad = where + ", card " + i + " " + describe(r[i]);
                        if (i > 0 && gap(r[i - 1], r[i]) < MIN_GAP - 1e-3f && gapBad == null) {
                            gapBad = where + ", gap " + gap(r[i - 1], r[i]);
                        }
                    }
                }
            }
        }
        k.check(gapBad == null, "cards keep at least 12 vpx (4 mm) between neighbours from 240 to 420 wide" + (gapBad == null ? "" : " (first: " + gapBad + ")"));
        k.check(insideBad == null, "every card is inside the screen with a positive width" + (insideBad == null ? "" : " (first: " + insideBad + ")"));

        // the views use the layout: their answer rectangles keep the same gap
        for (int viewW : new int[]{240, 320, 420}) {
            MathBonus m = new MathBonus(BonusKit.game(viewW), 1);
            m.n = 4;
            float[] m0 = m.buttonRect(0), m1 = m.buttonRect(1), m3 = m.buttonRect(3);
            k.check(gap(m0, m1) >= MIN_GAP - 1e-3f && gap(m1, m.buttonRect(2)) >= MIN_GAP - 1e-3f && m3[0] + m3[2] <= viewW,
                    "math buttons keep 12 vpx between them (w" + viewW + ")");

            NumbersBonus nb = new NumbersBonus(BonusKit.game(viewW), 1);
            nb.kind = NumbersBonus.LISTEN;
            nb.n = 3;
            k.check(gap(nb.buttonRect(0), nb.buttonRect(1)) >= MIN_GAP - 1e-3f && gap(nb.buttonRect(1), nb.buttonRect(2)) >= MIN_GAP - 1e-3f,
                    "numbers: three word buttons keep 12 vpx between them (w" + viewW + ")");
            nb.n = 4;
            float[] top = nb.buttonRect(0), right = nb.buttonRect(1), below = nb.buttonRect(2);
            k.check(gap(top, right) >= MIN_GAP - 1e-3f && gap(top, below) >= MIN_GAP - 1e-3f,
                    "numbers: the 2 by 2 word grid keeps 12 vpx between the columns and the rows (w" + viewW + ")");

            LettersBonus lb = new LettersBonus(BonusKit.game(viewW), 1);
            lb.kind = LettersBonus.LETTER;
            k.check(gap(lb.rect(0), lb.rect(1)) >= MIN_GAP - 1e-3f && gap(lb.rect(1), lb.rect(2)) >= MIN_GAP - 1e-3f,
                    "letter cards keep 12 vpx between them (w" + viewW + ")");
            lb.kind = LettersBonus.PICTURE;
            k.check(gap(lb.rect(0), lb.rect(1)) >= MIN_GAP - 1e-3f && gap(lb.rect(1), lb.rect(2)) >= MIN_GAP - 1e-3f,
                    "letter buttons keep 12 vpx between them (w" + viewW + ")");

            LanguageBonus lg = new LanguageBonus(BonusKit.game(viewW), 1, "en");
            lg.type = LanguageBonus.COUNT;
            lg.n = 3;
            k.check(gap(lg.cellRect(0), lg.cellRect(1)) >= MIN_GAP - 1e-3f && gap(lg.cellRect(1), lg.cellRect(2)) >= MIN_GAP - 1e-3f,
                    "language cells keep 12 vpx between them (w" + viewW + ")");
        }
        k.finish("ChoiceLayoutTest");
    }
}
