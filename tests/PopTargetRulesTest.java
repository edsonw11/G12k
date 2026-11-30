package com.g12k.papai;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Rules of the learning rounds: chapters, prompts, judging, no duplicates, seeds, words from Words, restart. */
public final class PopTargetRulesTest {
    private static final String FONT_OK = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 !?.,:ÀÁÂÃÉÊÍÓÔÕÚÇÑ";

    private static boolean fontSafe(String s) {
        for (char ch : s.toCharArray()) if (FONT_OK.indexOf(ch) < 0) return false;
        return true;
    }

    public static void main(String[] args) {
        StageKit k = new StageKit();

        // chapters: letters, English, Spanish, then both
        k.check("pt".equals(PopTargetRules.langFor(1, 0)) && "pt".equals(PopTargetRules.langFor(2, 3)), "chapters 1 and 2: letters");
        k.check("en".equals(PopTargetRules.langFor(3, 0)) && "en".equals(PopTargetRules.langFor(3, 5)), "chapter 3: English words");
        k.check("es".equals(PopTargetRules.langFor(4, 0)), "chapter 4: Spanish words");
        k.check("en".equals(PopTargetRules.langFor(5, 0)) && "es".equals(PopTargetRules.langFor(5, 1)), "chapter 5: English and Spanish alternate");

        PopTargetRules l1 = new PopTargetRules(1, 1);
        boolean vowels = true;
        for (PopTargetRules.Item it : l1.roundAnswers()) vowels &= "AEIOU".contains(it.label);
        k.check(l1.mode() == PopTargetRules.LETTER && vowels, "chapter 1 starts with vowels");
        k.check(l1.banner().equals("ACERTE A LETRA " + l1.answer().label), "banner of a letter: " + l1.banner());

        // rounds of every chapter: 3 different answers, items exist in Words, banners are font safe
        for (int ch = 1; ch <= Chapter.COUNT; ch++) {
            for (long seed = 1; seed <= 12; seed++) {
                PopTargetRules r = new PopTargetRules(seed, ch);
                for (int round = 0; round < 4; round++) {
                    Set<String> ids = new HashSet<>();
                    for (PopTargetRules.Item it : r.roundAnswers()) ids.add(it.id);
                    k.check(ids.size() == PopTargetRules.HITS && r.roundAnswers().size() == 3, "ch" + ch + " seed " + seed + " round " + round + ": 3 different answers");
                    for (int i = 0; i < 3; i++) {
                        k.check(fontSafe(r.banner()) && !r.banner().contains("%"), "banner is font safe: " + r.banner());
                        List<PopTargetRules.Item> opts = r.choices(3);
                        Set<String> labels = new HashSet<>();
                        boolean hasAnswer = false, wordsOk = true;
                        for (PopTargetRules.Item it : opts) {
                            labels.add(it.label);
                            hasAnswer |= r.isAnswer(it);
                            if (!it.sub.isEmpty()) {
                                boolean found = false;
                                for (Words.Word w : Words.all()) found |= w.pt.equals(it.label) && w.in(it.lang).equals(it.sub);
                                wordsOk &= found && fontSafe(it.label) && fontSafe(it.sub) && it.label.length() <= PopTargetRules.MAX_LEN;
                            } else {
                                wordsOk &= it.label.length() == 1 && PopTargetRules.ALPHABET.contains(it.label);
                            }
                        }
                        k.check(opts.size() == 3 && labels.size() == 3 && hasAnswer && wordsOk, "ch" + ch + " choices: 3 different, with the answer, all in Words");
                        r.judge(r.answer());
                    }
                }
            }
        }

        // modes: words alternate hit and catch, the banner says what to do
        PopTargetRules en = new PopTargetRules(2, 3);
        k.check(en.mode() == PopTargetRules.HIT_WORD && en.banner().startsWith("ACERTE A PALAVRA ") && en.banner().endsWith(en.answer().sub), "word to hit: " + en.banner());
        for (int i = 0; i < 3; i++) en.judge(en.answer());
        k.check(en.mode() == PopTargetRules.CATCH_WORD && en.banner().startsWith("PEGUE A PALAVRA ") && en.banner().endsWith(en.answer().sub), "word to catch: " + en.banner());

        // wrong hits are harmless
        PopTargetRules w = new PopTargetRules(3, 3);
        PopTargetRules.Item first = w.answer();
        int wrong = 0;
        for (PopTargetRules.Item it : w.choices(3)) {
            if (w.isAnswer(it)) continue;
            for (int i = 0; i < 50; i++) if (w.judge(it) == PopTargetRules.Verdict.WRONG) wrong++;
        }
        k.check(wrong == 100 && w.hits() == 0 && w.answer() == first && w.completed() == 0, "wrong targets change nothing (" + wrong + " wrong hits)");
        k.check(w.judge(null) == PopTargetRules.Verdict.WRONG, "a null target is wrong, not a crash");

        // 3 correct hits finish a round and start the next one
        PopTargetRules c = new PopTargetRules(4, 3);
        k.check(c.judge(c.answer()) == PopTargetRules.Verdict.CORRECT && c.hits() == 1, "a right hit moves on");
        k.check(c.judge(c.answer()) == PopTargetRules.Verdict.CORRECT && c.hits() == 2, "second right hit");
        k.check(c.judge(c.answer()) == PopTargetRules.Verdict.ROUND_COMPLETE && c.completed() == 1 && c.roundNo() == 1 && c.hits() == 0, "the third right hit completes the round");

        // an idle child (auto fire pops the answer again and again) finishes many rounds
        PopTargetRules idle = new PopTargetRules(5, 5);
        int rounds = 0;
        for (int i = 0; i < 60; i++) if (idle.judge(idle.answer()) == PopTargetRules.Verdict.ROUND_COMPLETE) rounds++;
        k.check(rounds == 20 && idle.completed() == 20, "answering only the prompt always makes progress (" + rounds + " rounds)");

        // seeds: the same seed gives the same rounds, other seeds differ
        PopTargetRules a = new PopTargetRules(9, 2), b = new PopTargetRules(9, 2);
        boolean same = true;
        for (int i = 0; i < 3; i++) same &= a.roundAnswers().get(i).id.equals(b.roundAnswers().get(i).id);
        k.check(same, "same seed, same round");
        Set<String> firsts = new HashSet<>();
        for (long seed = 1; seed <= 20; seed++) firsts.add(new PopTargetRules(seed, 2).answer().id);
        k.check(firsts.size() > 5, "other seeds give other letters (" + firsts.size() + ")");

        // restart: the same round number starts again from the first hit
        PopTargetRules rs = new PopTargetRules(6, 3);
        rs.judge(rs.answer());
        rs.judge(rs.answer());
        int round = rs.roundNo();
        rs.restart();
        k.check(rs.hits() == 0 && rs.roundNo() == round && rs.roundAnswers().size() == 3, "restart resets the hits of the round");
        k.finish("PopTargetRulesTest");
    }
}
