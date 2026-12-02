package com.g12k.papai;

import com.g12k.papai.finale.PlayAgainChoice;
import com.g12k.papai.finale.PlayAgainChoice.Answer;

/** The play again question: two buttons, one answer, a timeout that means no. */
public final class PlayAgainChoiceTest {
    private static float[] mid(float[] r) {
        return new float[]{r[0] + r[2] / 2, r[1] + r[3] / 2};
    }

    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        for (int w : new int[]{240, 320, 420}) {
            float[] y = PlayAgainChoice.yesRect(w), n = PlayAgainChoice.noRect(w);
            k.check(y[0] + y[2] <= n[0] && y[0] >= 0 && n[0] + n[2] <= w, "play again: both buttons fit side by side (w" + w + ")");
            PlayAgainChoice c = new PlayAgainChoice();
            k.check(c.answer() == Answer.NONE && !c.decided(), "play again: no answer at first");
            c.tap(5, 5, w);
            k.check(!c.decided(), "play again: a tap off the buttons answers nothing");
            k.check(c.tap(mid(y)[0], mid(y)[1], w) == Answer.YES && c.decided(), "play again: SIM answers yes (w" + w + ")");
            c.tap(mid(n)[0], mid(n)[1], w);
            k.check(c.answer() == Answer.YES, "play again: the first answer stays");
            PlayAgainChoice d = new PlayAgainChoice();
            k.check(d.tap(mid(n)[0], mid(n)[1], w) == Answer.NO, "play again: NÃO answers no (w" + w + ")");
        }
        PlayAgainChoice idle = new PlayAgainChoice();
        idle.update(PlayAgainChoice.IDLE_LIMIT - 1);
        k.check(!idle.decided(), "play again: it waits for the child");
        idle.update(2);
        k.check(idle.answer() == Answer.NO, "play again: a child who left the tablet is answered no");
        k.finish("PlayAgainChoiceTest");
    }
}
