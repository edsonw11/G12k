package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/**
 * Numbers bonus: hear, count and pop, in English and Spanish at five levels. The screen never finishes by itself, so the
 * idle child check of BonusKit.contract is not used: a bot that taps the highlighted right answer plays instead.
 */
public final class NumbersBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        contract(k);
        wordsAreSpelledRight(k);
        levelFollowsTheChapter(k);
        rightAnswerAdvances(k);
        wrongAnswerDoesNotAdvance(k);
        rightAnswerIsSaidInThreeLanguages(k);
        numbersStayInRangePerLevel(k);
        answersAreDistinctAndHaveTheRightOne(k);
        popsInOrder(k);
        countingSaysEveryNumber(k);
        helpOnlyHints(k);
        k.finish("NumbersBonusTest");
    }

    static NumbersBonus make(int level, long seed, int w) {
        Game g = BonusKit.game(w);
        g.chapterNo = level;
        return new NumbersBonus(g, seed);
    }

    static NumbersBonus make(int level, long seed) {
        return make(level, seed, 320);
    }

    static void run(NumbersBonus b, float seconds) {
        for (float t = 0; t < seconds; t += BonusKit.DT) b.update(BonusKit.DT);
    }

    static void tapButton(NumbersBonus b, int i) {
        float[] r = b.buttonRect(i);
        b.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
    }

    /** Does the current round the right way, like a child who plays. */
    static void doRound(NumbersBonus b) {
        if (b.kind == NumbersBonus.POP) {
            for (int s = 0; s < b.pn; s++) {
                int i = b.nextBalloon();
                b.onDown(b.balloonX(i), b.balloonY(i));
                run(b, 0.05f);
            }
        } else {
            tapButton(b, b.correct);
        }
        run(b, b.advanceAt + 0.1f);
    }

    /** The bot taps what the hint highlights: the right answer. Stops by itself after a lot of time. */
    static boolean botFinishes(NumbersBonus b) {
        for (int guard = 0; guard < 40 && !b.done(); guard++) doRound(b);
        return b.done();
    }

    /** The shared contract without the idle child check: the child has to really do the task. */
    static void contract(BonusKit k) {
        for (int w : new int[]{240, 320, 420}) {
            for (int level = 1; level <= 5; level++) {
                for (long seed = 1; seed <= 5; seed++) {
                    NumbersBonus b = make(level, seed, w);
                    String id = " (level " + level + " w" + w + " seed " + seed + ")";
                    k.check("NÚMEROS!".equals(b.title()) && b.title().length() * 6 - 1 <= w - 8, "title fits" + id);
                    k.check(b.progress() == 0 && !b.done(), "starts not done" + id);
                    float last = 0;
                    boolean monotonic = true;
                    boolean fit = true;
                    for (int r = 0; r < 12 && !b.done(); r++) {
                        for (int i = 0; i < b.n; i++) {
                            float[] rc = b.buttonRect(i);
                            fit &= rc[2] >= 24 && rc[3] >= 24 && rc[0] >= 0 && rc[0] + rc[2] <= w && rc[1] >= Bonus.TOP && rc[1] + rc[3] <= 180;
                        }
                        for (int i = 0; b.kind == NumbersBonus.POP && i < b.pn; i++) {
                            fit &= b.balloonX(i) - NumbersBonus.BALLOON_R >= 0 && b.balloonX(i) + NumbersBonus.BALLOON_R <= w
                                    && b.balloonY(i) - NumbersBonus.BALLOON_R > Bonus.TOP && b.balloonY(i) + NumbersBonus.BALLOON_R < 180;
                        }
                        doRound(b);
                        monotonic &= b.progress() >= last - 1e-4f;
                        last = b.progress();
                    }
                    k.check(b.done() && b.progress() >= 1, "a child who plays finishes" + id);
                    k.check(monotonic, "progress never goes back" + id);
                    k.check(fit, "touch targets are big enough and on screen" + id);
                }
            }
        }
    }

    static void wordsAreSpelledRight(BonusKit k) {
        String[] en = {"ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE", "TEN", "ELEVEN", "TWELVE", "THIRTEEN",
                "FOURTEEN", "FIFTEEN", "SIXTEEN", "SEVENTEEN", "EIGHTEEN", "NINETEEN", "TWENTY"};
        String[] es = {"UNO", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE", "OCHO", "NUEVE", "DIEZ", "ONCE", "DOCE", "TRECE",
                "CATORCE", "QUINCE", "DIECISÉIS", "DIECISIETE", "DIECIOCHO", "DIECINUEVE", "VEINTE"};
        boolean ok = NumbersBonus.EN.length == 21 && NumbersBonus.ES.length == 21 && NumbersBonus.PT.length == 21;
        for (int v = 1; v <= 20; v++) {
            ok &= NumbersBonus.EN[v].equals(en[v - 1]) && NumbersBonus.ES[v].equals(es[v - 1]);
            ok &= NumbersBonus.word("en", v).equals(en[v - 1]) && NumbersBonus.word("es", v).equals(es[v - 1]);
        }
        k.check(ok, "every number word is right for 1..20 in English and Spanish");
        k.check("VINTE".equals(NumbersBonus.PT[20]) && "CINCO".equals(NumbersBonus.PT[5]) && "DEZESSEIS".equals(NumbersBonus.PT[16]),
                "the Portuguese bridge words are right");
        boolean font = true;
        String allowed = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!?:x+-.,' ÀÁÂÃÉÊÍÓÔÕÚÇÑ";
        for (int v = 0; v <= 20; v++) {
            for (String w : new String[]{NumbersBonus.EN[v], NumbersBonus.ES[v], NumbersBonus.PT[v]}) {
                for (char ch : w.toCharArray()) font &= allowed.indexOf(ch) >= 0;
            }
        }
        for (char ch : "NÚMEROS!".toCharArray()) font &= allowed.indexOf(ch) >= 0;
        k.check(font, "every word and the title use only letters the pixel font has");
    }

    static void levelFollowsTheChapter(BonusKit k) {
        k.check(make(1, 1).level == 1 && make(4, 1).level == 4, "the level is the chapter number");
        k.check(make(0, 1).level == 1 && make(9, 1).level == 5, "the level is clamped between 1 and 5");
        k.check(NumbersBonus.maxNumber(1) == 5 && NumbersBonus.maxNumber(2) == 10 && NumbersBonus.maxNumber(3) == 10
                && NumbersBonus.maxNumber(4) == 15 && NumbersBonus.maxNumber(5) == 20, "levels go 5, 10, 10, 15, 20");
        k.check(make(1, 1).rounds() == 3 && make(5, 1).rounds() == 4, "there are 3 or 4 rounds");
        k.check(NumbersBonus.buttonsFor(3) > NumbersBonus.buttonsFor(2), "level 3 has more buttons than level 2");
        k.check(make(2, 1).reward() == Game.POWER_NONE, "no power as a reward");
        Set<Integer> kinds = new HashSet<>();
        for (long seed = 1; seed <= 20; seed++) {
            NumbersBonus b = make(3, seed);
            for (int r = 0; r < 3; r++) {
                kinds.add(b.kind);
                doRound(b);
            }
        }
        k.check(kinds.size() == 3, "all three round types appear");
    }

    static void rightAnswerAdvances(BonusKit k) {
        NumbersBonus b = make(2, 5);
        k.check(b.progress() == 0 && b.roundsDone == 0, "starts at zero");
        doRoundNoWait(b);
        k.check(b.roundsDone == 1 && b.answered && b.progress() > 0.3f, "the right answer counts and the bar moves");
        k.check(b.game.sounds.contains(Game.S_FRUIT), "a right answer plays the fruit sound");
        run(b, b.advanceAt + 0.1f);
        k.check(!b.answered && b.roundsDone == 1, "after the celebration a new round comes");
        k.check(botFinishes(b), "the right answers finish the screen");
    }

    static void doRoundNoWait(NumbersBonus b) {
        if (b.kind == NumbersBonus.POP) {
            for (int s = 0; s < b.pn; s++) {
                int i = b.nextBalloon();
                b.onDown(b.balloonX(i), b.balloonY(i));
            }
        } else {
            tapButton(b, b.correct);
        }
    }

    static NumbersBonus withKind(int kind, int level) {
        for (long seed = 1; seed < 200; seed++) {
            NumbersBonus b = make(level, seed);
            if (b.kind == kind) return b;
        }
        throw new IllegalStateException("no round of kind " + kind);
    }

    static void wrongAnswerDoesNotAdvance(BonusKit k) {
        NumbersBonus b = withKind(NumbersBonus.LISTEN, 2);
        int wrong = (b.correct + 1) % b.n;
        tapButton(b, wrong);
        k.check(b.roundsDone == 0 && !b.answered && b.progress() == 0, "a wrong answer does not advance");
        k.check(b.game.sounds.contains(Game.S_BOING) && !b.game.sounds.contains(Game.S_FRUIT), "a wrong answer plays the soft boing");
        k.check(b.shake[wrong] > 0, "the wrong button shakes");
        run(b, 2);
        int said = 0;
        for (String[] v : b.game.voice) if (v[0].equals(b.lang) && v[1].equals(NumbersBonus.word(b.lang, b.answer))) said++;
        k.check(said >= 2, "the number is repeated after a wrong answer");
        tapButton(b, b.correct);
        k.check(b.roundsDone == 1, "after a wrong try the right answer works");

        NumbersBonus c = withKind(NumbersBonus.COUNT, 2);
        tapButton(c, (c.correct + 1) % c.n);
        k.check(c.roundsDone == 0 && !c.answered && c.shake[(c.correct + 1) % c.n] > 0, "a wrong count does not advance and shakes");

        NumbersBonus p = withKind(NumbersBonus.POP, 2);
        int wrongB = -1;
        for (int i = 0; i < p.pn; i++) if (p.bval[i] != p.start) wrongB = i;
        p.onDown(p.balloonX(wrongB), p.balloonY(wrongB));
        k.check(p.next == 0 && !p.popped[wrongB] && p.bshake[wrongB] > 0 && p.game.sounds.contains(Game.S_BOING), "a wrong balloon stays and shakes");
    }

    static void rightAnswerIsSaidInThreeLanguages(BonusKit k) {
        NumbersBonus b = withKind(NumbersBonus.LISTEN, 1);
        int a = b.answer;
        b.game.voice.clear();
        tapButton(b, b.correct);
        run(b, 3.5f);
        boolean pt = false, en = false, es = false;
        for (String[] v : b.game.voice) {
            pt |= v[0].equals("pt") && v[1].equals(NumbersBonus.PT[a]);
            en |= v[0].equals("en") && v[1].equals(NumbersBonus.EN[a]);
            es |= v[0].equals("es") && v[1].equals(NumbersBonus.ES[a]);
        }
        k.check(pt && en && es, "a right answer is said in Portuguese, English and Spanish");
        NumbersBonus q = withKind(NumbersBonus.LISTEN, 1);
        run(q, 1);
        boolean asked = false;
        for (String[] v : q.game.voice) asked |= v[0].equals(q.lang) && v[1].equals(NumbersBonus.word(q.lang, q.answer));
        k.check(asked, "the voice says the number in the round language");
    }

    static void numbersStayInRangePerLevel(BonusKit k) {
        for (int level = 1; level <= 5; level++) {
            int max = NumbersBonus.maxNumber(level);
            boolean ok = true;
            Set<Integer> seen = new HashSet<>();
            for (long seed = 1; seed <= 60; seed++) {
                NumbersBonus b = make(level, seed);
                for (int r = 0; r < b.rounds(); r++) {
                    boolean good = b.lang.equals("en") || b.lang.equals("es");
                    if (b.kind == NumbersBonus.POP) {
                        for (int i = 0; i < b.pn; i++) {
                            good &= b.bval[i] >= 1 && b.bval[i] <= max;
                            seen.add(b.bval[i]);
                        }
                        good &= b.start >= 1 && b.start + b.pn - 1 <= max;
                        if (level <= 3) good &= b.start == 1;
                    } else {
                        good &= b.answer >= 1 && b.answer <= max;
                        seen.add(b.answer);
                        for (int i = 0; i < b.n; i++) good &= b.opt[i] >= 1 && b.opt[i] <= max;
                        if (b.kind == NumbersBonus.COUNT) {
                            good &= b.no == b.answer && b.no <= NumbersBonus.MAX_OBJ;
                            for (int i = 0; i < b.no; i++) good &= b.ox[i] >= 0 && b.ox[i] <= b.viewW && b.oy[i] > Bonus.TOP && b.oy[i] < 180;
                        }
                    }
                    ok &= good;
                    doRound(b);
                }
            }
            k.check(ok, "level " + level + " numbers, answers and objects stay in range 1.." + max);
            k.check(seen.size() == max, "level " + level + " uses every number from 1 to " + max + ": " + seen.size());
        }
    }

    static void answersAreDistinctAndHaveTheRightOne(BonusKit k) {
        boolean ok = true;
        Set<Integer> spots = new HashSet<>();
        for (int level = 1; level <= 5; level++) {
            for (long seed = 1; seed <= 30; seed++) {
                NumbersBonus b = make(level, seed);
                for (int r = 0; r < b.rounds(); r++) {
                    if (b.kind != NumbersBonus.POP) {
                        Set<Integer> vals = new HashSet<>();
                        for (int i = 0; i < b.n; i++) vals.add(b.opt[i]);
                        ok &= vals.size() == b.n && b.n == NumbersBonus.buttonsFor(level) && b.opt[b.correct] == b.answer;
                        if (level == 2 && b.kind == NumbersBonus.LISTEN) spots.add(b.correct);
                    } else {
                        Set<Integer> vals = new HashSet<>();
                        for (int i = 0; i < b.pn; i++) vals.add(b.bval[i]);
                        ok &= vals.size() == b.pn && vals.contains(b.start);
                    }
                    doRound(b);
                }
            }
        }
        k.check(ok, "answers are distinct, the right one is among them and buttons match the level");
        k.check(spots.size() == 3, "the right answer moves between the buttons");
    }

    static void popsInOrder(BonusKit k) {
        NumbersBonus b = withKind(NumbersBonus.POP, 1);
        b.game.voice.clear();
        int first = b.nextBalloon();
        b.onDown(b.balloonX(first), b.balloonY(first));
        k.check(b.popped[first] && b.next == 1 && b.progress() == 0, "popping the right balloon moves to the next number");
        k.check(b.game.sounds.contains(Game.S_FRUIT), "a popped balloon plays the fruit sound");
        run(b, 1.5f);
        boolean said = false;
        for (String[] v : b.game.voice) said |= v[0].equals(b.lang) && v[1].equals(NumbersBonus.word(b.lang, b.start + 1));
        k.check(said, "the voice asks for the next number");
        for (int s = 1; s < b.pn; s++) {
            int i = b.nextBalloon();
            b.onDown(b.balloonX(i), b.balloonY(i));
        }
        k.check(b.answered && b.roundsDone == 1, "popping all balloons in order finishes the round");
    }

    static void countingSaysEveryNumber(BonusKit k) {
        NumbersBonus b = withKind(NumbersBonus.COUNT, 5);
        int n = b.no;
        b.game.voice.clear();
        tapButton(b, b.correct);
        run(b, b.advanceAt - 0.2f);
        int next = 1;
        for (String[] v : b.game.voice) if (v[0].equals(b.lang) && v[1].equals(NumbersBonus.word(b.lang, next)) && next <= n) next++;
        k.check(next == n + 1, "the voice counts 1.." + n + " out loud, one by one, in " + b.lang);
        k.check(b.roundsDone == 1, "counting happens after the right answer");
    }

    static void helpOnlyHints(BonusKit k) {
        boolean never = true, glows = true, voice = true;
        for (int level = 1; level <= 5; level++) {
            for (long seed = 1; seed <= 6; seed++) {
                NumbersBonus b = make(level, seed);
                b.game.voice.clear();
                b.help();
                glows &= b.glow;
                voice &= !b.game.voice.isEmpty();
                run(b, 160);
                never &= !b.done() && b.roundsDone == 0 && b.progress() == 0;
            }
        }
        k.check(glows, "help highlights the right answer");
        k.check(voice, "help repeats the number");
        k.check(never, "a child who does nothing never finishes: help never answers");
        NumbersBonus b = make(1, 3);
        run(b, 5);
        k.check(b.showHint() || (b.idle > Bonus.HINT_AFTER), "the hint hand shows after a few idle seconds");
        float[] h = b.hintAt();
        k.check(h[0] > 0 && h[0] < b.viewW && h[1] > Bonus.TOP && h[1] < 180, "the hint points inside the screen");
    }
}
