package com.g12k.papai;

import com.g12k.papai.finale.FinaleLayout;
import com.g12k.papai.finale.PlayAgainChoice;

/** The finale texts fit every view width: the credits hint row sits at the bottom under the scrolling credits, the question plate covers its title, and the answer buttons are roomy and apart. */
public class FinaleLayoutTest {
    static boolean failed;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed = true;
    }

    public static void main(String[] args) {
        boolean hintFull = true, hintBottom = true, hintBelowText = true;
        boolean plateFull = true, plateCovers = true, buttonsInside = true, buttonsRoomy = true, buttonsApart = true;
        for (int w = 240; w <= 420; w += 10) {
            float[] h = FinaleLayout.creditsHint(w), q = FinaleLayout.questionPlate(w);
            float[] yes = PlayAgainChoice.yesRect(w), no = PlayAgainChoice.noRect(w);
            hintFull &= h[0] == 0 && h[2] == w;
            hintBottom &= h[1] + h[3] == FinaleLayout.SCREEN_H;
            hintBelowText &= h[1] >= FinaleLayout.CREDITS_BOTTOM && h[1] + 4 + 7 <= FinaleLayout.SCREEN_H;
            plateFull &= q[0] == 0 && q[2] == w;
            plateCovers &= q[1] <= FinaleLayout.QUESTION_TITLE_Y && q[1] + q[3] >= FinaleLayout.QUESTION_TITLE_Y + 14;
            buttonsInside &= yes[0] >= 0 && no[0] + no[2] <= w && yes[1] + yes[3] <= FinaleLayout.SCREEN_H;
            buttonsRoomy &= yes[2] >= 84f && no[2] >= 84f;
            buttonsApart &= yes[0] + yes[2] < no[0];
        }
        check("credits hint: the full width of the screen, at the bottom", hintFull && hintBottom);
        check("credits hint: below the scrolling credits, text inside the screen", hintBelowText);
        check("question plate: full width and covers the question title row", plateFull && plateCovers);
        check("answer buttons: inside the screen, roomy for the tilde of NAO, and apart", buttonsInside && buttonsRoomy && buttonsApart);
        System.out.println(failed ? "FINALE LAYOUT FAILED" : "FINALE LAYOUT PASSED");
        if (failed) System.exit(1);
    }
}
