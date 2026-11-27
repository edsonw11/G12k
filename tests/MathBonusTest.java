package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/** Math bonus: counting, adding and taking away at five levels, with a voice that counts after a wrong answer. */
public final class MathBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        k.contract("math", MathBonus::new);
        for (int level = 1; level <= 5; level++) {
            final int lv = level;
            k.contract("math level " + lv, (g, seed) -> {
                g.chapterNo = lv;
                return new MathBonus(g, seed);
            });
        }
        levelFollowsTheChapter(k);
        rightAnswerAdvances(k);
        wrongAnswerDoesNotAdvanceAndCounts(k);
        numbersStayInRange(k);
        levelOneAnswersOneToFive(k);
        levelFourHasTakeAway(k);
        buttonsAreDistinctAndHaveTheRightOne(k);
        voiceSaysTheNumberInThreeLanguages(k);
        helpHighlightsThenAnswers(k);
        k.finish("MathBonusTest");
    }

    static MathBonus make(int level, long seed) {
        Game g = BonusKit.game(320);
        g.chapterNo = level;
        return new MathBonus(g, seed);
    }

    static void tap(MathBonus b, int i) {
        float[] r = b.buttonRect(i);
        b.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
    }

    static void run(MathBonus b, float seconds) {
        for (float t = 0; t < seconds; t += BonusKit.DT) b.update(BonusKit.DT);
    }

    /** Solves the whole screen by tapping the right button, calling visit before each answer. */
    static void solveAll(MathBonus b, Runnable visit) {
        for (int r = 0; r < MathBonus.ROUNDS; r++) {
            visit.run();
            tap(b, b.correct);
            run(b, MathBonus.ADVANCE_AT + 0.1f);
        }
    }

    static void levelFollowsTheChapter(BonusKit k) {
        k.check(make(1, 1).level == 1 && make(4, 1).level == 4, "the level is the chapter number");
        k.check(make(0, 1).level == 1 && make(9, 1).level == 5, "the level is clamped between 1 and 5");
        k.check("VAMOS CONTAR!".equals(make(1, 1).title()) && "VAMOS CONTAR!".equals(make(2, 1).title()), "levels 1 and 2 count");
        k.check("VAMOS SOMAR!".equals(make(3, 1).title()) && "VAMOS SOMAR!".equals(make(5, 1).title()), "levels 3 to 5 add");
        MathBonus b = make(1, 3);
        b.level = 5;
        b.newQuestion();
        k.check(b.kind == MathBonus.ADD || b.kind == MathBonus.MISSING, "setting the level changes the next question");
    }

    static void rightAnswerAdvances(BonusKit k) {
        MathBonus b = make(2, 5);
        k.check(b.progress() == 0 && b.roundsDone == 0, "starts at zero");
        tap(b, b.correct);
        k.check(b.roundsDone == 1 && b.answered, "the right answer counts");
        k.check(b.progress() > 0.3f, "the progress bar moves after a right answer");
        run(b, MathBonus.ADVANCE_AT + 0.1f);
        k.check(!b.answered && b.roundsDone == 1, "after the celebration a new question comes");
        solveAll(b, () -> { });
        k.check(b.done(), "three right answers finish the screen");
    }

    static void wrongAnswerDoesNotAdvanceAndCounts(BonusKit k) {
        MathBonus b = make(2, 8);
        int wrong = (b.correct + 1) % b.n;
        b.onDown(0, 0);
        tap(b, wrong);
        k.check(b.roundsDone == 0 && !b.answered && b.progress() == 0, "a wrong answer does not advance");
        k.check(b.game.sounds.contains(Game.S_BOING), "a wrong answer plays the soft boing");
        k.check(b.shake[wrong] > 0, "the wrong button shakes");
        k.check(b.counting(), "the voice starts to count the objects");
        run(b, 1.2f);
        boolean someLit = false;
        for (float l : b.lit) if (l > 0) someLit = true;
        k.check(someLit, "the objects light up while the voice counts");
        run(b, 12);
        k.check(!b.counting(), "the counting ends");
        int counted = 0;
        for (String[] v : b.game.voice) if ("pt".equals(v[0]) && v[1].equals(MathBonus.PT[Math.min(10, counted + 1)])) counted++;
        k.check(counted >= b.no, "the voice says every number up to " + b.no + " in Portuguese");
        tap(b, b.correct);
        k.check(b.roundsDone == 1, "after a wrong try the right answer works");
    }

    static void numbersStayInRange(BonusKit k) {
        for (int level = 1; level <= 5; level++) {
            int max = MathBonus.maxValue(level);
            boolean ok = true;
            for (long seed = 1; seed <= 40; seed++) {
                MathBonus b = make(level, seed);
                for (int r = 0; r < MathBonus.ROUNDS; r++) {
                    boolean good = b.answer >= 1 && b.answer <= max && b.a >= 1 && b.a <= 10 && b.b >= 0 && b.b <= max
                            && b.sum >= 1 && b.sum <= 10 && b.no >= 1 && b.no <= MathBonus.MAX_OBJ;
                    if (b.kind == MathBonus.ADD || b.kind == MathBonus.MISSING) good &= b.sum <= max && b.a + b.b == b.sum;
                    if (b.kind == MathBonus.TAKE) good &= b.a - b.b == b.answer && b.b >= 1;
                    for (int i = 0; i < b.n; i++) good &= b.opt[i] >= 1 && b.opt[i] <= max;
                    for (int i = 0; i < b.no; i++) good &= b.ox[i] >= 0 && b.ox[i] <= b.viewW && b.oy[i] > Bonus.TOP && b.oy[i] < 180;
                    if (!good) ok = false;
                    tap(b, b.correct);
                    run(b, MathBonus.ADVANCE_AT + 0.1f);
                }
            }
            k.check(ok, "level " + level + " numbers, answers and objects stay in range 1.." + max);
        }
    }

    static void levelOneAnswersOneToFive(BonusKit k) {
        Set<Integer> seen = new HashSet<>();
        boolean ok = true;
        for (long seed = 1; seed <= 60; seed++) {
            MathBonus b = make(1, seed);
            solveAll(b, () -> {
                seen.add(b.answer);
                if (b.kind != MathBonus.COUNT || b.no != b.answer || b.n != 3) seen.add(-1);
            });
        }
        for (int v : seen) if (v < 1 || v > 5) ok = false;
        k.check(ok && seen.size() == 5, "level 1 counts 1 to 5 things with 3 buttons: " + seen);
    }

    static void levelFourHasTakeAway(BonusKit k) {
        boolean everyScreen = true, onlyKinds = true;
        for (long seed = 1; seed <= 30; seed++) {
            MathBonus b = make(4, seed);
            boolean take = false, add = false;
            for (int r = 0; r < MathBonus.ROUNDS; r++) {
                take |= b.kind == MathBonus.TAKE;
                add |= b.kind == MathBonus.ADD;
                onlyKinds &= b.kind == MathBonus.TAKE || b.kind == MathBonus.ADD;
                if (b.kind == MathBonus.TAKE) onlyKinds &= b.objType == MathBonus.BIRD && b.n == 4 && b.away >= 1 && b.answer == b.no - b.away;
                tap(b, b.correct);
                run(b, MathBonus.ADVANCE_AT + 0.1f);
            }
            everyScreen &= take && add;
        }
        k.check(everyScreen, "level 4 mixes take away questions with additions");
        k.check(onlyKinds, "level 4 has only add and take away, with birds and 4 buttons");
        MathBonus t = null;
        for (long seed = 1; t == null && seed < 50; seed++) {
            MathBonus b = make(4, seed);
            if (b.kind == MathBonus.TAKE) t = b;
        }
        t.update(BonusKit.DT);
        k.check(t.flyT < 0, "the birds still sit at the start");
        run(t, MathBonus.FLY_AT + 0.5f);
        k.check(t.flyT > 0, "then the birds fly away");
    }

    static void buttonsAreDistinctAndHaveTheRightOne(BonusKit k) {
        boolean ok = true;
        for (int level = 1; level <= 5; level++) {
            for (long seed = 1; seed <= 30; seed++) {
                MathBonus b = make(level, seed);
                for (int r = 0; r < MathBonus.ROUNDS; r++) {
                    Set<Integer> vals = new HashSet<>();
                    for (int i = 0; i < b.n; i++) vals.add(b.opt[i]);
                    boolean good = vals.size() == b.n && b.correct >= 0 && b.correct < b.n && b.opt[b.correct] == b.answer;
                    if (b.kind == MathBonus.MORE) good &= b.opt[b.correct] == Math.max(b.a, b.b) && b.a != b.b;
                    for (int i = 0; i < b.n; i++) {
                        float[] rc = b.buttonRect(i);
                        good &= rc[2] >= 24 && rc[3] >= 24 && rc[0] >= 0 && rc[0] + rc[2] <= b.viewW;
                    }
                    if (!good) ok = false;
                    tap(b, b.correct);
                    run(b, MathBonus.ADVANCE_AT + 0.1f);
                }
            }
        }
        k.check(ok, "buttons are distinct, big enough, on screen, and include the right answer");
        boolean positions = false;
        Set<Integer> spots = new HashSet<>();
        for (long seed = 1; seed <= 30; seed++) spots.add(make(2, seed).correct);
        positions = spots.size() == 3;
        k.check(positions, "the right answer moves between the buttons");
    }

    static void voiceSaysTheNumberInThreeLanguages(BonusKit k) {
        MathBonus b = make(1, 11);
        int answer = b.answer;
        tap(b, b.correct);
        run(b, 2.5f);
        boolean pt = false, en = false, es = false;
        for (String[] v : b.game.voice) {
            pt |= v[0].equals("pt") && v[1].equals(MathBonus.PT[answer]);
            en |= v[0].equals("en") && v[1].equals(MathBonus.EN[answer]);
            es |= v[0].equals("es") && v[1].equals(MathBonus.ES[answer]);
        }
        k.check(pt && en && es, "a right answer is said in Portuguese, English and Spanish");
        k.check(b.game.sounds.contains(Game.S_FRUIT), "a right answer plays the fruit sound");
        boolean question = false;
        for (String[] v : make(3, 2).game.voice) question |= v[0].equals("pt");
        k.check(!question, "nothing is said before the intro delay");
        MathBonus q = make(3, 2);
        run(q, 1);
        boolean said = false;
        for (String[] v : q.game.voice) said |= v[0].equals("pt") && v[1].length() > 8;
        k.check(said, "the voice reads the question");
        k.check(q.reward() == Game.POWER_NONE, "no power as a reward");
    }

    static void helpHighlightsThenAnswers(BonusKit k) {
        MathBonus b = make(5, 4);
        b.help();
        k.check(b.glow && !b.answered, "the first help highlights the right button");
        b.help();
        k.check(b.answered && b.roundsDone == 1, "the next help gives the answer");
    }
}
