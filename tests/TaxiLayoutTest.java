package com.g12k.papai;

/** The taxi boost plate stays on screen and clear of the hint arrows for every view width; the bubble and arrow rules show one thing at a time. */
public class TaxiLayoutTest {
    static boolean failed;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed = true;
    }

    public static void main(String[] args) {
        boolean inside = true, covers = true, labelIn = true, arrowsClear = true, coinsHidden = true, coinsFarVisible = true;
        for (int w = 240; w <= 420; w += 10) {
            for (int safe = 0; safe <= 8; safe += 4) {
                float[] p = TaxiLayout.plate(w, safe), b = TaxiLayout.boost(w, safe), l = TaxiLayout.label(w, safe);
                inside &= p[0] >= 0 && p[1] >= 0 && p[0] + p[2] <= w - safe && p[1] + p[3] <= Game.H;
                covers &= p[0] <= b[0] && p[1] < b[1] && p[0] + p[2] >= b[0] + b[2] && p[1] + p[3] >= b[1] + b[3];
                labelIn &= l[1] >= p[1] && l[1] + 7 <= b[1] && l[0] > p[0] && l[0] < p[0] + p[2];
                coinsHidden &= TaxiLayout.coinUnderPlate(w, safe, b[0] + b[2] / 2, b[1] + 5, 6);
                coinsFarVisible &= !TaxiLayout.coinUnderPlate(w, safe, p[0] - 20, b[1] + 5, 6);
                for (int lane = 0; lane < 3; lane++) {
                    float cy = TaxiStage.laneY(lane) - 14, cx = Math.max(72f, w * 0.30f);
                    for (int dir = -1; dir <= 1; dir += 2) {
                        if (!TaxiLayout.arrowUseful(lane, dir)) continue;
                        float[] a = TaxiLayout.arrow(cx, cy, dir);
                        arrowsClear &= a[1] - 8 > 114f /* the road top */ && a[1] + 8 < 174 && a[0] + 8 < p[0];
                    }
                }
            }
        }
        check("the plate stays inside the screen for viewW 240..420", inside);
        check("the plate covers the whole button", covers);
        check("the TURBO label sits inside the plate above the button", labelIn);
        check("a coin under the plate is hidden and one beside it is not", coinsHidden && coinsFarVisible);
        check("the arrows stay on the road, clear of the sidewalk and of the plate", arrowsClear);
        check("no up arrow on the top lane, no down arrow on the bottom lane", !TaxiLayout.arrowUseful(0, -1) && !TaxiLayout.arrowUseful(2, 1)
            && TaxiLayout.arrowUseful(1, -1) && TaxiLayout.arrowUseful(1, 1));

        check("one bubble: the drop off card wins", TaxiHintRules.bubble(true, true, true) == TaxiHintRules.LEARN);
        check("one bubble: the animal name beats the passenger line", TaxiHintRules.bubble(false, true, true) == TaxiHintRules.ANIMAL);
        check("one bubble: the passenger line alone", TaxiHintRules.bubble(false, false, true) == TaxiHintRules.LINE);
        check("no bubble when nothing is on", TaxiHintRules.bubble(false, false, false) == TaxiHintRules.NONE);
        check("no arrows while boarding", !TaxiHintRules.showArrows(true, false, false, false, 1f, 0f));
        check("no arrows while the passenger line is up", !TaxiHintRules.showArrows(false, true, false, true, 3f, 0f));
        check("arrows once boarding ends and the line is gone", TaxiHintRules.showArrows(false, true, false, false, 5f, 0f));
        check("arrows go away later but come back when the child is idle", !TaxiHintRules.showArrows(false, true, false, false, 20f, 0f)
            && TaxiHintRules.showArrows(false, true, false, false, 20f, 3f));
        check("no arrows after the finish", !TaxiHintRules.showArrows(false, true, true, false, 5f, 3f));
        System.out.println(failed ? "TAXI LAYOUT FAILED" : "TAXI LAYOUT PASSED");
        if (failed) System.exit(1);
    }
}
