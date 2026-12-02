package com.g12k.papai;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.Set;

/**
 * Letters bonus test. The base contract "idle child finishes" is NOT used: the parent's rule is that the screen ends only
 * when the child really answers, so help() only hints. The same checks run here with a bot that taps the hinted answer,
 * plus a check that an idle child never finishes and never gets an answer.
 */
public final class LettersBonusTest {
    public static void main(String[] args) {
        BonusKit k = new BonusKit();
        for (int level = 1; level <= 5; level++) contract(k, level);
        idleChildNeverFinishes(k);
        helpOnlyHints(k);
        rightAnswerAdvances(k);
        wrongAnswerDoesNotAdvance(k);
        everyWordStartsWithItsLetter(k);
        levelOneUsesOnlyVowels(k);
        levelsUseTheirLetters(k);
        optionsAreDistinctAndHaveTheRightOne(k);
        syllablesOnlyAtHighLevels(k);
        tappingTheLetterRepeatsTheSound(k);
        voiceSpeaksTheRoundLanguage(k);
        tracingAfterTheAnswer(k);
        k.finish("LettersBonusTest");
    }

    static LettersBonus make(int level, long seed, int w) {
        Game g = BonusKit.game(w);
        g.chapterNo = level;
        return new LettersBonus(g, seed);
    }

    static LettersBonus make(int level, long seed) {
        return make(level, seed, 320);
    }

    static void tap(LettersBonus b, int i) {
        float[] r = b.rect(i);
        b.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
    }

    static void run(LettersBonus b, float seconds) {
        for (float t = 0; t < seconds; t += BonusKit.DT) b.update(BonusKit.DT);
    }

    /** Traces the big letter with one stroke over every dot, then waits for the cheer to end. */
    static void afterAnswer(LettersBonus b) {
        if (b.tracing()) traceIt(b);
        run(b, LettersBonus.ADVANCE_AT + 0.1f);
    }

    static void traceIt(LettersBonus b) {
        LetterTrace t = b.trace;
        b.onDown(t.x[0], t.y[0]);
        for (int i = 1; i < t.size() && b.tracing(); i++) b.onMove(t.x[i], t.y[i]);
        b.onUp(0, 0);
    }

    static String plain(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    /** The contract of BonusKit with a bot instead of an idle child: it taps the right option once the hint shows. */
    static void contract(BonusKit k, int level) {
        String name = "letters level " + level;
        for (int w : new int[]{240, 320, 420}) {
            for (long seed = 1; seed <= 5; seed++) {
                LettersBonus b = make(level, seed, w);
                k.check(b.title().equals("LETRAS E SONS!") && b.title().equals(b.title().toUpperCase()), name + " has an upper case title (w" + w + ")");
                k.check(b.title().length() * 6 - 1 <= w - 8, name + " title fits the screen (w" + w + ")");
                k.check(b.progress() >= 0 && b.progress() < 1, name + " starts not done (w" + w + " seed " + seed + ")");
                float last = b.progress();
                boolean monotonic = true, inside = true;
                float t = 0;
                for (; t < 150 && !b.done(); t += BonusKit.DT) {
                    b.update(BonusKit.DT);
                    if (b.progress() < last - 1e-4f) monotonic = false;
                    last = b.progress();
                    for (int i = 0; i < LettersBonus.N; i++) {
                        float[] r = b.rect(i);
                        if (r[0] < 0 || r[0] + r[2] > w || r[1] < Bonus.TOP || r[1] + r[3] > 180 || r[2] < 24 || r[3] < 24) inside = false;
                    }
                    if (b.showHint() && !b.answered) {
                        float[] h = b.hintAt();
                        b.onDown(h[0], h[1]);
                    }
                }
                k.check(b.done(), name + " finishes when a bot taps the hinted answer (w" + w + " seed " + seed + ", " + (int) t + " s)");
                k.check(monotonic, name + " progress never goes back (w" + w + " seed " + seed + ")");
                k.check(inside, name + " touch targets are 24x24 or more and inside the screen (w" + w + " seed " + seed + ")");
            }
        }
    }

    static void idleChildNeverFinishes(BonusKit k) {
        for (int level = 1; level <= 5; level++) {
            LettersBonus b = make(level, 7);
            run(b, 150);
            k.check(!b.done() && b.roundsDone == 0 && b.progress() == 0, "level " + level + ": a child who does nothing is never answered for");
        }
    }

    static void helpOnlyHints(BonusKit k) {
        LettersBonus b = make(3, 4);
        b.help();
        k.check(b.glow && !b.answered && b.roundsDone == 0, "help() only highlights the right answer");
        b.game.voice.clear();
        run(b, 30);
        k.check(!b.done() && b.roundsDone == 0, "after 30 s of help calls nothing is answered");
        k.check(!b.game.voice.isEmpty(), "help repeats the sound");
        float[] h = b.hintAt(), r = b.rect(b.correct);
        k.check(h[0] >= r[0] && h[0] <= r[0] + r[2] && h[1] >= r[1] && h[1] <= r[1] + r[3], "the hint points at the right answer");
    }

    static void rightAnswerAdvances(BonusKit k) {
        LettersBonus b = make(2, 5);
        k.check(b.progress() == 0 && b.roundsDone == 0, "starts at zero");
        tap(b, b.correct);
        k.check(b.roundsDone == 1 && b.answered, "the right answer counts");
        k.check(b.game.sounds.contains(Game.S_FRUIT), "the right answer plays the fruit sound");
        k.check(b.progress() > 0.15f, "the progress bar moves after a right answer");
        boolean saysWord = false;
        for (String[] v : b.game.voice) if (v[1].equals(b.target.text) && v[0].equals(b.lang)) saysWord = true;
        k.check(saysWord, "the voice says the word in its language");
        afterAnswer(b);
        k.check(!b.answered && b.roundsDone == 1, "after the celebration a new round comes");
        for (int r = 1; r < LettersBonus.ROUNDS; r++) {
            tap(b, b.correct);
            afterAnswer(b);
        }
        k.check(b.done(), "three right answers finish the screen");
        k.check(b.reward() == Game.POWER_NONE, "the reward is no power");
    }

    static void wrongAnswerDoesNotAdvance(BonusKit k) {
        for (int level = 1; level <= 5; level++) {
            LettersBonus b = make(level, 8);
            int wrong = (b.correct + 1) % LettersBonus.N;
            b.game.voice.clear();
            tap(b, wrong);
            k.check(b.roundsDone == 0 && !b.answered && b.progress() == 0, "level " + level + ": a wrong answer does not advance");
            k.check(b.game.sounds.contains(Game.S_BOING), "level " + level + ": a wrong answer plays the soft boing");
            k.check(b.shake[wrong] > 0, "level " + level + ": the wrong option shakes");
            k.check(!b.game.voice.isEmpty() && b.game.voice.get(0)[0].equals(b.lang), "level " + level + ": the voice repeats the sound in the round language");
            tap(b, b.correct);
            k.check(b.roundsDone == 1, "level " + level + ": after a wrong try the right answer works");
        }
    }

    static void everyWordStartsWithItsLetter(BonusKit k) {
        boolean bank = true;
        for (String lang : LettersBonus.LANGS) {
            for (LettersBonus.Item it : LettersBonus.bank(lang)) {
                char first = plain(it.text).charAt(0);
                if (first != it.letter() || LettersBonus.ALPHABET.indexOf(first) < 0) {
                    bank = false;
                    System.out.println("BAD WORD " + lang + " " + it.text);
                }
            }
        }
        k.check(bank, "every word of the bank starts with its letter in its language");
        boolean rounds = true, syl = true, text = true;
        for (int level = 1; level <= 5; level++) {
            for (long seed = 1; seed <= 60; seed++) {
                LettersBonus b = make(level, seed);
                for (int r = 0; r < LettersBonus.ROUNDS; r++) {
                    if (plain(b.target.text).charAt(0) != b.letter.charAt(0)) rounds = false;
                    if (b.kind == LettersBonus.SYLLABLE && !plain(b.target.text).startsWith(b.syllable)) syl = false;
                    if (!b.phrase().equals(b.phrase().toUpperCase())) { text = false; System.out.println("PHRASE " + b.phrase()); }
                    for (String s : b.optText) for (char ch : s.toCharArray()) if (" ABCDEFGHIJKLMNOPQRSTUVWXYZÀÁÂÃÉÊÍÓÔÕÚÇÑ".indexOf(ch) < 0) { text = false; System.out.println("CHAR " + ch + " " + s); }
                    tap(b, b.correct);
                    afterAnswer(b);
                }
            }
        }
        k.check(rounds, "in every round the right word starts with the round letter in the round language");
        k.check(syl, "in every syllable round the word starts with the syllable");
        k.check(text, "all texts are upper case and use font characters");
    }

    static void levelOneUsesOnlyVowels(BonusKit k) {
        boolean ok = true;
        for (long seed = 1; seed <= 80; seed++) {
            LettersBonus b = make(1, seed);
            for (int r = 0; r < LettersBonus.ROUNDS; r++) {
                if (LettersBonus.VOWELS.indexOf(b.letter) < 0 || b.kind == LettersBonus.SYLLABLE) ok = false;
                for (int i = 0; i < LettersBonus.N; i++) {
                    if (LettersBonus.VOWELS.indexOf(plain(b.optText[i]).charAt(0)) < 0) ok = false;
                }
                tap(b, b.correct);
                afterAnswer(b);
            }
        }
        k.check(ok, "level 1 uses only vowels, in the question and in the options");
    }

    static void levelsUseTheirLetters(BonusKit k) {
        boolean two = true, kinds = true;
        Set<Integer> seen = new HashSet<>();
        for (long seed = 1; seed <= 80; seed++) {
            LettersBonus b = make(2, seed);
            for (int r = 0; r < LettersBonus.ROUNDS; r++) {
                if (LettersBonus.CONSONANTS.indexOf(b.letter) < 0 || b.kind == LettersBonus.SYLLABLE) two = false;
                tap(b, b.correct);
                afterAnswer(b);
            }
        }
        for (int level = 4; level <= 5; level++) {
            for (long seed = 1; seed <= 80; seed++) {
                LettersBonus b = make(level, seed);
                for (int r = 0; r < LettersBonus.ROUNDS; r++) {
                    seen.add(b.kind);
                    tap(b, b.correct);
                    afterAnswer(b);
                }
            }
        }
        k.check(two, "level 2 uses only consonants");
        kinds = seen.contains(LettersBonus.LETTER) && seen.contains(LettersBonus.PICTURE) && seen.contains(LettersBonus.SYLLABLE);
        k.check(kinds, "levels 4 and 5 mix letter, picture and syllable rounds");
        Set<String> langs = new HashSet<>();
        for (long seed = 1; seed <= 200; seed++) langs.add(make(3, seed * 7919L).lang);
        k.check(langs.size() == 2 && langs.contains("en") && langs.contains("es") && !langs.contains("pt"), "the rounds use only the taught languages: English and Spanish");
    }

    static void optionsAreDistinctAndHaveTheRightOne(BonusKit k) {
        boolean distinct = true, hasRight = true, onlyRightMatches = true, pics = true;
        for (int level = 1; level <= 5; level++) {
            for (long seed = 1; seed <= 60; seed++) {
                LettersBonus b = make(level, seed);
                for (int r = 0; r < LettersBonus.ROUNDS; r++) {
                    Set<String> texts = new HashSet<>(), pic = new HashSet<>();
                    int match = 0;
                    for (int i = 0; i < LettersBonus.N; i++) {
                        texts.add(b.optText[i]);
                        if (b.optPic[i] != null) pic.add(b.optPic[i]);
                        String first = b.kind == LettersBonus.SYLLABLE ? b.optText[i] : plain(b.optText[i]).substring(0, 1);
                        String want = b.kind == LettersBonus.SYLLABLE ? b.syllable : b.letter;
                        if (b.kind == LettersBonus.LETTER ? plain(b.optText[i]).startsWith(want) : first.equals(want)) match++;
                    }
                    if (texts.size() != LettersBonus.N) distinct = false;
                    if (b.kind == LettersBonus.LETTER && pic.size() != LettersBonus.N) pics = false;
                    if (b.kind != LettersBonus.LETTER && b.optPic[0] != null) pics = false;
                    if (b.correct < 0 || b.correct >= LettersBonus.N) hasRight = false;
                    else {
                        String right = b.optText[b.correct];
                        if (b.kind == LettersBonus.LETTER ? !right.equals(b.target.text) : !right.equals(b.kind == LettersBonus.PICTURE ? b.letter : b.syllable)) hasRight = false;
                    }
                    if (match != 1) onlyRightMatches = false;
                    tap(b, b.correct);
                    afterAnswer(b);
                }
            }
        }
        k.check(distinct, "the three answers are distinct");
        k.check(pics, "picture options are three different pictures, letter options have no picture");
        k.check(hasRight, "the right answer is among the options");
        k.check(onlyRightMatches, "exactly one option matches the letter or the syllable");
    }

    static void syllablesOnlyAtHighLevels(BonusKit k) {
        boolean ok = true;
        for (int level = 1; level <= 3; level++) {
            for (long seed = 1; seed <= 60; seed++) {
                LettersBonus b = make(level, seed);
                for (int r = 0; r < LettersBonus.ROUNDS; r++) {
                    if (b.kind == LettersBonus.SYLLABLE) ok = false;
                    tap(b, b.correct);
                    afterAnswer(b);
                }
            }
        }
        k.check(ok, "levels 1 to 3 have no syllable rounds");
        boolean sylOk = true;
        for (int level = 4; level <= 5; level++) {
            for (long seed = 1; seed <= 60; seed++) {
                LettersBonus b = make(level, seed);
                for (int r = 0; r < LettersBonus.ROUNDS; r++) {
                    if (b.kind == LettersBonus.SYLLABLE && (b.syllable == null || b.syllable.length() != 2 || "en".equals(b.lang))) sylOk = false;
                    tap(b, b.correct);
                    afterAnswer(b);
                }
            }
        }
        k.check(sylOk, "syllable rounds are Portuguese or Spanish with a two letter syllable");
    }

    static void tappingTheLetterRepeatsTheSound(BonusKit k) {
        for (long seed = 1; seed <= 30; seed++) {
            LettersBonus b = make(1, seed);
            if (b.kind != LettersBonus.LETTER) continue;
            run(b, 1);
            b.game.voice.clear();
            float[] r = b.letterRect();
            b.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
            k.check(b.game.voice.size() == 1 && b.game.voice.get(0)[1].equals(b.phrase()) && !b.answered, "tapping the big letter repeats the sound without answering");
            String p = b.phrase();
            k.check(p.startsWith(b.letter + ". " + b.letter) && p.endsWith(b.target.text), "the sound phrase is like A. A IS FOR APPLE: " + p);
            return;
        }
        k.check(false, "found a letter round to tap");
    }

    static void voiceSpeaksTheRoundLanguage(BonusKit k) {
        LettersBonus b = make(3, 2);
        run(b, 1);
        k.check(!b.game.voice.isEmpty() && b.game.voice.get(0)[0].equals(b.lang) && b.game.voice.get(0)[1].equals(b.phrase()), "the round starts with the voice in the round language");
    }

    static void tracingAfterTheAnswer(BonusKit k) {
        LettersBonus b = make(2, 5);
        tap(b, b.correct);
        k.check(b.tracing() && b.trace != null && b.trace.letter == b.letter.charAt(0), "a right answer starts the tracing of its letter");
        k.check(LettersBonus.ADVANCE_AT <= 1.6f, "the cheer after the tracing is short");
        float p = b.progress();
        run(b, LettersBonus.ADVANCE_AT + 0.5f);
        k.check(b.answered && b.tracing(), "the screen waits for the tracing, it does not advance by itself yet");
        b.onDown(b.trace.x[0], b.trace.y[0]);
        k.check(b.trace.litCount >= 1 && b.progress() > p, "touching the letter lights dots and moves the bar");
        b.onMove(b.trace.x[1], b.trace.y[1] + 30); // moving away from the dots lights nothing more
        int lit = b.trace.litCount;
        b.onUp(0, 0);
        b.onMove(b.trace.x[3], b.trace.y[3]); // a move without a finger down does nothing
        k.check(b.trace.litCount == lit, "moves without a finger down do nothing");
        float last = b.progress();
        boolean mono = true;
        b.onDown(b.trace.x[0], b.trace.y[0]);
        for (int i = 1; i < b.trace.size() && b.tracing(); i++) {
            b.onMove(b.trace.x[i], b.trace.y[i]);
            mono &= b.progress() >= last - 1e-4f;
            last = b.progress();
        }
        k.check(!b.tracing() && b.traceEnded && mono, "tracing the whole letter ends the tracing and the bar only goes up");
        k.check(b.game.sounds.contains(Game.S_COIN), "a traced letter plays the coin sound");
        run(b, LettersBonus.ADVANCE_AT - 0.5f);
        k.check(b.answered, "the cheer lasts a moment");
        run(b, 0.7f);
        k.check(!b.answered && b.roundsDone == 1 && b.trace == null, "then the next round comes");
        // a child who does not trace is let go after a while, the answer already counted
        LettersBonus lazy = make(2, 6);
        tap(lazy, lazy.correct);
        run(lazy, LettersBonus.TRACE_MAX - 0.5f);
        k.check(lazy.tracing(), "the tracing waits for a while");
        run(lazy, 0.7f + LettersBonus.ADVANCE_AT + 0.2f);
        k.check(!lazy.answered && lazy.roundsDone == 1, "a child who does not trace goes on after TRACE_MAX");
        // the last round: the screen ends only after the cheer
        LettersBonus end = make(1, 3);
        for (int r = 0; r < LettersBonus.ROUNDS; r++) {
            tap(end, end.correct);
            if (r < LettersBonus.ROUNDS - 1) afterAnswer(end);
        }
        traceIt(end);
        k.check(!end.done() && end.progress() < 1f, "the last round does not end while the cheer runs");
        run(end, LettersBonus.ADVANCE_AT + 0.1f);
        k.check(end.done(), "the last round ends after the tracing and the cheer");
        // every letter the screen can ask for has a shape
        boolean shapes = true;
        for (String l : LettersBonus.LANGS) for (int lv = 1; lv <= 5; lv++) for (char ch : LettersBonus.available(l, lv)) shapes &= LetterShapes.has(ch);
        k.check(shapes, "every letter of every language and level can be traced");
    }
}
