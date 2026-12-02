package com.g12k.papai;

import com.g12k.papai.progress.LanguageChoice;
import com.g12k.papai.progress.ProgressStore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The language chip of the title: the default, the cycle order, the layout on widths 240..420, the tap, and the lines in the chosen language. */
public final class LanguageChipTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    private static boolean overlap(float[] a, float[] b) {
        return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
    }

    private static float hGap(float[] a, float[] b) {
        return Math.max(b[0] - (a[0] + a[2]), a[0] - (b[0] + b[2]));
    }

    public static void main(String[] args) {
        check(LanguageChoice.DEFAULT == LanguageChoice.EN && new Game().language == LanguageChoice.EN, "English is the default language");
        check(LanguageChoice.EN.next() == LanguageChoice.ES && LanguageChoice.ES.next() == LanguageChoice.PT && LanguageChoice.PT.next() == LanguageChoice.EN,
                "the chip goes EN, ES, PT, EN");
        check("EN".equals(LanguageChoice.EN.label()) && "ES".equals(LanguageChoice.ES.label()) && "PT".equals(LanguageChoice.PT.label()), "the chip text is EN, ES or PT");
        Map<String, String> m = new HashMap<>();
        ProgressStore store = new ProgressStore() {
            public String get(String k) {
                return m.get(k);
            }

            public void put(String k, String v) {
                m.put(k, v);
            }
        };
        check(LanguageChoice.read(store) == LanguageChoice.EN, "nothing saved: English");
        LanguageChoice.PT.write(store);
        check(LanguageChoice.read(store) == LanguageChoice.PT, "Portuguese stays selectable and saved");

        check(!Exit.chipVisible(Game.Mode.TITLE), "the exit chip is not on the title (the language chip still keeps clear of its place)");
        String bad = null;
        for (int viewW = 240; viewW <= 420; viewW++) {
            for (int safeR = 0; safeR <= 40; safeR += 10) {
                Game g = new Game();
                g.viewW = viewW;
                g.safeL = safeR;
                g.safeR = safeR;
                g.dev = true;
                float[] r = g.languageRect();
                String where = "viewW " + viewW + " safe " + safeR;
                if (r[3] < 7 / 0.353f || r[2] < 7 / 0.353f) bad = where + " too small";
                if (r[0] < 0 || r[0] + r[2] > viewW - safeR) bad = where + " outside";
                float[] mute = g.muteRect();
                if (hGap(r, mute) < ChoiceLayout.MIN_GAP - 1e-3f) bad = where + " too close to the sound button";
                float[] ex = Exit.chipRect(viewW, safeR);
                if (hGap(r, ex) < ChoiceLayout.MIN_GAP - 1e-3f) bad = where + " too close to the exit chip place";
                for (float[] o : new float[][]{g.hdRect(), g.chapterRect(), g.devRect(), g.buttonRect()}) {
                    if (overlap(r, o)) bad = where + " overlaps a chip";
                }
            }
        }
        check(bad == null, "the chip fits, is 7 mm, keeps 4 mm from the sound button and overlaps nothing on widths 240..420: " + bad);

        Game g = new Game();
        g.mode = Game.Mode.TITLE;
        List<LanguageChoice> heard = new ArrayList<>();
        g.languageListener = heard::add;
        float[] r = g.languageRect();
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        check(g.language == LanguageChoice.ES && heard.size() == 1 && heard.get(0) == LanguageChoice.ES && g.mode == Game.Mode.TITLE,
                "a tap on the chip goes to ES, tells the app and stays on the title");
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        g.onDown(r[0] + r[2] / 2, r[1] + r[3] / 2);
        check(g.language == LanguageChoice.EN && heard.size() == 3, "three taps come back to EN");

        FileLineSource source = FileLineSource.ofProject();
        for (int i = 0; i < TaxiStage.DEST_LINE.length; i++) {
            String key = TaxiStage.DEST_LINE[i];
            LineCatalog pt = new LineCatalog(source, "pt"), en = new LineCatalog(source, "en"), es = new LineCatalog(source, "es");
            check(pt.has(key) && !en.get(key).equals(pt.get(key)) && !es.get(key).equals(pt.get(key)), "taxi place line " + key + " differs in en, es and pt");
        }
        for (String key : TaxiStage.TYPE_LINE) {
            LineCatalog pt = new LineCatalog(source, "pt"), en = new LineCatalog(source, "en"), es = new LineCatalog(source, "es");
            check(pt.has(key) && !en.get(key).equals(pt.get(key)) && !es.get(key).equals(pt.get(key)), "taxi passenger line " + key + " differs in en, es and pt");
        }
        Lines.install(new LineCatalog(source, "en"));
        check(Lines.catalog().language().equals("en") && Lines.get(TaxiStage.DEST_LINE[0]).equals("TO THE BAKERY!"), "the catalog reloads in English at once");
        Lines.install(new LineCatalog(source, "pt"));

        if (failures > 0) {
            System.out.println("LanguageChipTest FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("LanguageChipTest PASSED");
    }
}
