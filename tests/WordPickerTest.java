package com.g12k.papai;

import java.util.HashSet;
import java.util.Set;

/** The word of each phase: ESCOLA first, the others from the family and house words, always upper case font letters. */
public final class WordPickerTest {
    public static void main(String[] args) {
        StageKit k = new StageKit();
        WordPicker.Pick p = WordPicker.forChapter(1);
        k.check(p.word.equals("ESCOLA") && p.length() == 6, "phase 1 spells ESCOLA");
        k.check(p.letter(0).equals("E") && p.letter(5).equals("A"), "its letters are E S C O L A");
        k.check(p.en.equals("SCHOOL") && p.es.equals("ESCUELA"), "ESCOLA is also said in English and Spanish");
        String[] want = {"ESCOLA", "CASA", "BOLA", "PAPAI", "MAMÃE"};
        Set<String> seen = new HashSet<>();
        String font = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789ÀÁÂÃÉÊÍÓÔÕÚÇÑ";
        for (int c = 1; c <= Chapter.COUNT; c++) {
            WordPicker.Pick w = WordPicker.forChapter(c);
            k.check(w.word.equals(want[c - 1]), "phase " + c + " spells " + want[c - 1] + " (" + w.word + ")");
            k.check(seen.add(w.word), "phase " + c + " has its own word");
            boolean ok = w.length() >= 4 && w.length() <= 6;
            for (int i = 0; i < w.length(); i++) ok &= font.contains(w.letter(i));
            k.check(ok, "phase " + c + ": 4 to 6 letters, all in the font");
            k.check(!w.en.isEmpty() && !w.es.isEmpty() && w.en.equals(w.en.toUpperCase()) && w.es.equals(w.es.toUpperCase()), "phase " + c + " has an English and a Spanish word");
        }
        boolean inWords = true;
        for (int c = 2; c <= Chapter.COUNT; c++) {
            boolean found = false;
            for (Words.Word w : Words.all()) found |= w.pt.equals(WordPicker.forChapter(c).word);
            inWords &= found;
        }
        k.check(inWords, "phases 2 to 5 use words of the word bank (Words), with its English and Spanish");
        k.check(WordPicker.forChapter(0).word.equals("ESCOLA") && WordPicker.forChapter(99).word.equals("MAMÃE"), "a phase outside 1 to 5 is clamped");
        k.check(WordPicker.spoken("Ã").equals("A") && WordPicker.spoken("E").equals("E") && WordPicker.spoken("Ç").equals("C"), "accented letters are spoken by their base letter");
        k.finish("WordPickerTest");
    }
}
