package com.g12k.papai;

import com.g12k.papai.finale.CreditsCast;
import com.g12k.papai.finale.CreditsRoll;

/** The end credits: data driven lines, scroll as a function of time, speed up, skip, one finished event, English cast text. */
public final class CreditsRollTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        CreditsRoll r = new CreditsRoll(CreditsCast.lines(), 180);

        k.check(r.count() > 10 && !r.finished() && r.scroll() == 0, "credits: start at the beginning with lines");
        k.check(r.y(0) == 180 && !r.visible(0), "credits: the first line starts just below the screen");
        r.update(1f);
        k.check(Math.abs(r.scroll() - CreditsRoll.SLOW) < 1e-3, "credits: the scroll is the speed times the time");
        k.check(r.y(0) == 180 - CreditsRoll.SLOW && r.visible(0), "credits: the first line rolls up into view");

        CreditsRoll a = new CreditsRoll(CreditsCast.lines(), 180), b = new CreditsRoll(CreditsCast.lines(), 180);
        a.update(10f);
        for (int i = 0; i < 100; i++) b.update(0.1f);
        k.check(Math.abs(a.scroll() - b.scroll()) < 1e-2, "credits: the position depends on the time, not on the frame rate");

        CreditsRoll f = new CreditsRoll(CreditsCast.lines(), 180);
        f.update(1f);
        float before = f.scroll();
        f.tap();
        f.update(1f);
        k.check(f.fast() && f.scroll() - before > CreditsRoll.FAST - 1 && !f.finished(), "credits: the first tap speeds it up");
        f.tap();
        k.check(f.finished() && f.skipped(), "credits: the second tap skips to the end");
        k.check(f.takeFinished() && !f.takeFinished(), "credits: the finished event fires once");

        CreditsRoll idle = new CreditsRoll(CreditsCast.lines(), 180);
        float t = 0;
        while (!idle.finished() && t < 300) {
            idle.update(1f / 60f);
            t += 1f / 60f;
        }
        k.check(idle.finished() && Math.abs(t - idle.duration()) < 0.1f, "credits: left alone it ends after duration() (" + (int) t + " s)");
        k.check(idle.takeFinished(), "credits: the end event comes with no tap too");
        float s = idle.scroll();
        idle.update(5f);
        idle.tap();
        k.check(idle.scroll() == s && !idle.takeFinished(), "credits: nothing moves after the end");
        boolean none = true;
        for (int i = 0; i < idle.count(); i++) none &= !idle.visible(i);
        k.check(none, "credits: every line is gone at the end");

        CreditsRoll empty = new CreditsRoll(new java.util.ArrayList<>(), 180);
        empty.update(10f);
        k.check(empty.finished(), "credits: an empty list still ends");

        StringBuilder all = new StringBuilder();
        for (CreditsRoll.Line l : CreditsCast.lines()) all.append(l.text).append('\n');
        String text = all.toString();
        k.check(text.contains("STARRING") && text.contains("THANK YOU") && text.contains("FOR PLAYING") && text.contains("THE BOY"), "credits: cast style text in English");
        k.check(text.contains("PAPAI") && text.contains("PEDRO") && text.contains("BIA") && text.contains("DOUTOR PARAFUSO"), "credits: the characters of the game");
        boolean fontOk = true;
        for (char ch : text.toCharArray()) fontOk &= "%()/=".indexOf(ch) < 0 && ch == Character.toUpperCase(ch);
        k.check(fontOk, "credits: upper case and no character the font lacks");
        k.finish("CreditsRollTest");
    }
}
