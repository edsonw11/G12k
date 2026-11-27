package com.g12k.papai;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** English and Spanish bonus: the word bank, the rounds, the voice and the touch targets. */
public final class LanguageBonusTest {
    private static final String ALLOWED = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 !?:x+-.,'^~ÀÁÂÃÉÊÍÓÔÕÚÇÑ";
    private static final String ART = "android/app/src/main/java/com/g12k/papai/WordArt.java";

    public static void main(String[] args) throws Exception {
        BonusKit k = new BonusKit();
        k.contract("english", (g, s) -> new LanguageBonus(g, s, "en"));
        k.contract("spanish", (g, s) -> new LanguageBonus(g, s, "es"));
        wordBank(k);
        pictures(k);
        for (String lang : new String[]{"en", "es"}) {
            for (int w : new int[]{240, 420}) {
                playRight(k, lang, w);
                touchTargets(k, lang, w);
            }
            wrongTap(k, lang);
            varietyAndVoice(k, lang);
        }
        k.finish("LanguageBonusTest");
    }

    static void wordBank(BonusKit k) {
        Set<String> ids = new HashSet<>();
        boolean filled = true, chars = true, unique = true;
        for (Words.Word w : Words.all()) {
            unique &= ids.add(w.id);
            for (String s : new String[]{w.pt, w.en, w.es}) {
                filled &= s != null && !s.isEmpty();
                for (char ch : s.toCharArray()) chars &= ALLOWED.indexOf(ch) >= 0;
            }
            filled &= w.pic != null && !w.pic.isEmpty();
        }
        k.check(filled, "every word has a picture and pt, en and es");
        k.check(chars, "every word uses only font characters");
        k.check(unique, "word ids are unique");
        k.check(Words.all().size() >= 50, "the bank has " + Words.all().size() + " entries");
        k.check(Words.numbers().size() == 5 && Words.colors().size() == 9 && Words.phrases().size() == 7, "5 numbers, 9 colors, 7 phrases");
    }

    static void pictures(BonusKit k) throws Exception {
        String src = new String(Files.readAllBytes(Paths.get(ART)), "UTF-8");
        List<String> ids = Words.pictureIds();
        String missing = "";
        for (String id : ids) if (!src.contains("case \"" + id + "\"")) missing += " " + id;
        k.check(missing.isEmpty(), "WordArt draws all " + ids.size() + " pictures" + (missing.isEmpty() ? "" : ", missing:" + missing));
    }

    static LanguageBonus make(String lang, int w, long seed) {
        return new LanguageBonus(BonusKit.game(w), seed, lang);
    }

    static void run(Bonus b, float seconds) {
        for (float t = 0; t < seconds; t += BonusKit.DT) b.update(BonusKit.DT);
    }

    static void tap(Bonus b, float[] r) {
        b.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
    }

    /** Gets past the learn screen when the round starts with one. */
    static void pastLearn(LanguageBonus b) {
        if (b.phase == LanguageBonus.P_LEARN) tap(b, b.continueRect());
    }

    static void playRight(BonusKit k, String lang, int w) {
        boolean steps = true, finished = true, distinct = true;
        for (long seed = 1; seed <= 8; seed++) {
            LanguageBonus b = make(lang, w, seed);
            Set<String> seen = new HashSet<>();
            for (int r = 0; r < LanguageBonus.ROUNDS; r++) {
                run(b, 1f);
                pastLearn(b);
                run(b, 1f);
                distinct &= seen.add(b.target.id);
                float before = b.progress();
                tap(b, b.cellRect(b.correct));
                run(b, 4f);
                steps &= Math.abs(b.progress() - (r + 1) / (float) LanguageBonus.ROUNDS) < 1e-4f && b.progress() > before;
            }
            finished &= b.done();
        }
        k.check(steps, lang + " w" + w + ": every right tap moves the progress by one round");
        k.check(finished, lang + " w" + w + ": five right answers finish the bonus");
        k.check(distinct, lang + " w" + w + ": no word twice in one screen");
    }

    static void touchTargets(BonusKit k, String lang, int w) {
        boolean big = true, inside = true;
        for (long seed = 1; seed <= 12; seed++) {
            LanguageBonus b = make(lang, w, seed);
            for (int r = 0; r < LanguageBonus.ROUNDS; r++) {
                for (int phase = 0; phase < 2; phase++) {
                    run(b, 0.5f);
                    for (float[] t : b.targets()) {
                        big &= t[2] >= 24 && t[3] >= 24;
                        inside &= t[0] >= 0 && t[1] >= Bonus.TOP && t[0] + t[2] <= w && t[1] + t[3] <= Game.H;
                    }
                    if (b.phase == LanguageBonus.P_LEARN) tap(b, b.continueRect());
                }
                tap(b, b.cellRect(b.correct));
                run(b, 4f);
            }
        }
        k.check(big, lang + " w" + w + ": touch targets are at least 24 px");
        k.check(inside, lang + " w" + w + ": touch targets are inside the screen");
    }

    static void wrongTap(BonusKit k, String lang) {
        boolean stays = true, shakes = true, says = true, boing = true;
        for (long seed = 1; seed <= 8; seed++) {
            LanguageBonus b = make(lang, 240, seed);
            run(b, 1f);
            pastLearn(b);
            run(b, 1f);
            int wrong = (b.correct + 1) % b.n;
            b.game.voice.clear();
            b.game.sounds.clear();
            tap(b, b.cellRect(wrong));
            stays &= b.progress() == 0 && !b.answered;
            shakes &= b.shake[wrong] > 0;
            boing &= b.game.sounds.contains(Game.S_BOING) && !b.game.sounds.contains(Game.S_COIN);
            says &= b.game.voice.size() == 1 && b.game.voice.get(0)[0].equals(lang) && b.game.voice.get(0)[1].equals(b.target.in(lang));
            tap(b, b.cellRect(b.correct));
            run(b, 4f);
            stays &= b.progress() > 0;
        }
        k.check(stays, lang + ": a wrong tap does not progress and the child can still answer");
        k.check(shakes, lang + ": the wrong picture shakes");
        k.check(boing, lang + ": a wrong tap plays a soft boing, not the coin");
        k.check(says, lang + ": a wrong tap repeats the word in " + lang);
    }

    static void varietyAndVoice(BonusKit k, String lang) {
        boolean langs = true, saidWord = true, saidPt = true, speaker = true, coin = true;
        Set<String> sequences = new HashSet<>();
        for (long seed = 1; seed <= 10; seed++) {
            LanguageBonus b = make(lang, 320, seed);
            sequences.add(java.util.Arrays.toString(b.types));
            run(b, 1f);
            boolean found = false;
            for (String[] v : b.game.voice) found |= v[0].equals(lang) && v[1].equals(b.target.in(lang));
            saidWord &= found;
            pastLearn(b);
            run(b, 1f);
            b.game.voice.clear();
            tap(b, b.speakerRect());
            speaker &= b.game.voice.size() == 1 && b.game.voice.get(0)[0].equals(lang) && b.game.voice.get(0)[1].equals(b.target.in(lang));
            Words.Word t = b.target;
            b.game.sounds.clear();
            b.game.voice.clear();
            tap(b, b.cellRect(b.correct));
            coin &= b.game.sounds.contains(Game.S_COIN);
            run(b, 4f);
            boolean pt = false, word = false;
            for (String[] v : b.game.voice) {
                langs &= v[0].equals(lang) || v[0].equals("pt");
                pt |= v[0].equals("pt") && v[1].equals(t.pt);
                word |= v[0].equals(lang) && v[1].equals(t.in(lang));
            }
            saidPt &= pt;
            saidWord &= word;
        }
        k.check(langs, lang + ": the voice only speaks " + lang + " and Portuguese");
        k.check(saidWord, lang + ": the voice says the word in " + lang + " at the start and after a right answer");
        k.check(saidPt, lang + ": after a right answer the voice also says the Portuguese word");
        k.check(speaker, lang + ": the speaker button repeats the word");
        k.check(coin, lang + ": a right answer plays the coin");
        k.check(sequences.size() >= 5, lang + ": round types differ between games (" + sequences.size() + " different)");
    }
}
