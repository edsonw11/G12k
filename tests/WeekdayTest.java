package com.g12k.papai;

/** The weekday of a chapter: names in three languages, wake up lines, the look variation and the special Friday. */
public final class WeekdayTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        FileLineSource source = FileLineSource.ofProject();
        LineCatalog en = new LineCatalog(source, "en"), es = new LineCatalog(source, "es"), pt = new LineCatalog(source, "pt");
        String[] nEn = {"MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"};
        String[] nEs = {"LUNES", "MARTES", "MIÉRCOLES", "JUEVES", "VIERNES"};
        String[] nPt = {"SEGUNDA", "TERÇA", "QUARTA", "QUINTA", "SEXTA"};
        for (int ch = 1; ch <= 5; ch++) {
            Weekday d = new Weekday(ch);
            check(d.index() == ch - 1, "chapter " + ch + " is weekday index " + (ch - 1));
            check(nEn[ch - 1].equals(d.name(en)), "EN name of chapter " + ch + ": " + d.name(en));
            check(nEs[ch - 1].equals(d.name(es)), "ES name of chapter " + ch + ": " + d.name(es));
            check(nPt[ch - 1].equals(d.name(pt)), "PT name of chapter " + ch + ": " + d.name(pt));
            for (LineCatalog c : new LineCatalog[] {en, es, pt}) {
                String line = d.wakeLine(c);
                check(c.has(d.wakeKey()) && !line.equals(d.wakeKey()) && line.trim().split("\\s+").length <= 6,
                    "wake line of chapter " + ch + " in " + c.language() + " has at most 6 words: " + line);
            }
            check(d.special() == (ch == 5), "only Friday is special (chapter " + ch + ")");
        }
        check(new Weekday(0).index() == 0 && new Weekday(-3).index() == 0, "a chapter below 1 is Monday");
        check(new Weekday(9).index() == 4 && new Weekday(9).special(), "a chapter above 5 is Friday");
        java.util.Set<Integer> skies = new java.util.HashSet<>(), plates = new java.util.HashSet<>();
        java.util.Set<String> lines = new java.util.HashSet<>();
        for (int ch = 1; ch <= 5; ch++) {
            Weekday d = new Weekday(ch);
            skies.add(d.skyColor());
            plates.add(d.plateColor());
            lines.add(d.wakeLine(en));
            check(d.variation() == ch - 1, "variation id of chapter " + ch);
        }
        check(skies.size() == 5 && plates.size() == 5 && lines.size() == 5, "every weekday has its own sky, plate color and wake line");
        System.out.println(failures == 0 ? "WeekdayTest OK" : "WeekdayTest FAILED: " + failures);
        if (failures > 0) System.exit(1);
    }
}
