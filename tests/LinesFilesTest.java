package com.g12k.papai;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The three lines files (pt, en, es) are complete and drawable, every key used in Java exists, every key is used,
 * and no Java file still holds a line that moved to the files.
 */
public final class LinesFilesTest {
    private static final String[] LANGS = {"pt", "en", "es"};
    private static final String SRC = "android/app/src/main/java/com/g12k/papai";
    /** A key written in Java: a string literal that starts with one of the line themes. */
    private static final Pattern KEY = Pattern.compile("\"((?:companion|bonus|flow|game|prank|run|skate|stage)\\.[a-z0-9_.]+)\"");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{[a-z]+}");
    /** The letters the pixel font draws: its glyphs plus the accented capitals PixelFont builds. */
    private static final String ACCENTED = "ÀÁÂÃÉÊÍÓÔÕÚÇÑ";
    /** Literals equal to a line that are still fine in Java: the word bank (three languages) and the short effect texts drawn on screen. */
    private static final Set<String> ALLOWED = new HashSet<>(java.util.Arrays.asList("BOM DIA!", "BOA NOITE!", "DEVAGAR!", "CUIDADO!", "DE NOVO!", "TCHIBUM!", "DECOLAR!", "MUITO BEM!", "VERMELHO"));

    private static int failures;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    public static void main(String[] args) throws IOException {
        FileLineSource source = FileLineSource.ofProject();
        Map<String, Map<String, String>> files = new java.util.LinkedHashMap<>();
        for (String lang : LANGS) {
            String text = source.load(lang);
            check(text != null && !text.isEmpty(), lang + ": lines file is there");
            files.put(lang, LineCatalog.parse(text));
        }
        sameKeys(files);
        valuesAreWellFormed(files);
        teachingLines(files);
        sameKeysSpelledInJava(files.get("pt").keySet());
        noOldPhrasesInJava(files.get("pt"));
        catalogsAnswer(source);
        if (failures > 0) {
            System.out.println("LinesFilesTest FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("LinesFilesTest PASSED");
    }

    static void sameKeys(Map<String, Map<String, String>> files) {
        Set<String> pt = files.get("pt").keySet();
        check(pt.size() >= 200, "pt has the moved lines: " + pt.size());
        for (String lang : LANGS) {
            Set<String> keys = files.get(lang).keySet();
            Set<String> missing = new TreeSet<>(pt), extra = new TreeSet<>(keys);
            missing.removeAll(keys);
            extra.removeAll(pt);
            check(missing.isEmpty() && extra.isEmpty(), lang + ": same keys as pt (missing " + missing + ", extra " + extra + ")");
        }
        String raw = read(new File("android/app/src/main/assets/lines/lines_pt.properties"));
        List<String> seen = new ArrayList<>();
        Set<String> dup = new TreeSet<>();
        for (String line : raw.split("\n")) {
            int eq = line.indexOf('=');
            if (eq > 0 && !line.startsWith("#") && !seen.add(line.substring(0, eq))) dup.add(line.substring(0, eq));
        }
        check(dup.isEmpty(), "pt: no key twice in the file " + dup);
    }

    static void valuesAreWellFormed(Map<String, Map<String, String>> files) {
        Map<String, String> pt = files.get("pt");
        for (String lang : LANGS) {
            List<String> empty = new ArrayList<>(), badChars = new ArrayList<>(), badPlaceholders = new ArrayList<>();
            for (Map.Entry<String, String> e : files.get(lang).entrySet()) {
                String v = e.getValue();
                if (v.trim().isEmpty()) empty.add(e.getKey());
                String bare = PLACEHOLDER.matcher(v).replaceAll("");
                for (char c : bare.toCharArray()) {
                    if (c != ' ' && FontOrder.CHARS.indexOf(c) < 0 && ACCENTED.indexOf(c) < 0) badChars.add(e.getKey() + " has '" + c + "'");
                }
                if (!placeholders(v).equals(placeholders(pt.get(e.getKey())))) badPlaceholders.add(e.getKey());
            }
            check(empty.isEmpty(), lang + ": no empty value " + empty);
            check(badChars.isEmpty(), lang + ": only upper case characters the pixel font draws " + badChars);
            check(badPlaceholders.isEmpty(), lang + ": same {placeholders} as pt " + badPlaceholders);
        }
        List<String> sameAsKey = new ArrayList<>();
        for (Map.Entry<String, String> e : pt.entrySet()) if (e.getValue().equals(e.getKey())) sameAsKey.add(e.getKey());
        check(sameAsKey.isEmpty(), "pt: no value is its own key " + sameAsKey);
    }

    /** Keys allowed to run past six words in en and es (none for now). */
    private static final Set<String> LONG_OK = new HashSet<>();
    /** Words that are the same in pt and en or es because they are sounds, not words. */
    private static final Set<String> SAME_AS_PT_OK = new HashSet<>(java.util.Arrays.asList("VERDE", "PISTA", "HAHAHA!", "HA HA HA!", "GLUB GLUB!", "SLURP!"));
    /** Portuguese function words that must not show up in the English or Spanish text (para and que are Spanish too, so they are out as well). */
    private static final String[] PT_STOP_WORDS = {" VOCE ", " VOCÊ ", " PARA ", " QUE ", " UMA ", " NAO ", " NÃO ", " MUITO ", " COM ", " TEM ", " OBRIGADO", " ESTÁ ", " MEU ", " MINHA "};

    /** The speech teaches: short, no Portuguese left over, nothing copied from pt but sounds. */
    static void teachingLines(Map<String, Map<String, String>> files) {
        Map<String, String> pt = files.get("pt");
        for (String lang : new String[]{"en", "es"}) {
            List<String> tooLong = new ArrayList<>(), stop = new ArrayList<>(), copied = new ArrayList<>();
            for (Map.Entry<String, String> e : files.get(lang).entrySet()) {
                String v = e.getValue().trim();
                if (v.split("\\s+").length > 6 && !LONG_OK.contains(e.getKey())) tooLong.add(e.getKey() + " = " + v);
                String padded = " " + v + " ";
                for (String w : PT_STOP_WORDS) {
                    if (lang.equals("es") && (w.equals(" ESTÁ ") || w.equals(" COM "))) continue; // plain Spanish words that look like pt
                    if (padded.contains(w)) stop.add(e.getKey() + " has" + w + "= " + v);
                }
                if (v.equals(pt.get(e.getKey())) && !SAME_AS_PT_OK.contains(v)) copied.add(e.getKey() + " = " + v);
            }
            check(tooLong.isEmpty(), lang + ": at most 6 words per line " + tooLong);
            check(stop.isEmpty(), lang + ": no Portuguese stop words " + stop);
            check(copied.isEmpty(), lang + ": no value copied from pt " + copied);
        }
        check(files.get("en").get("stage.drive.takeoff").equals("TAKE OFF!") && files.get("es").get("stage.drive.takeoff").equals("DESPEGA!"), "the drive banners are in the catalog in en and es");
    }

    private static Set<String> placeholders(String v) {
        Set<String> out = new TreeSet<>();
        if (v == null) return out;
        Matcher m = PLACEHOLDER.matcher(v);
        while (m.find()) out.add(m.group());
        return out;
    }

    /** Every key written in Java is in the files, and every key of the files is written somewhere in Java. */
    static void sameKeysSpelledInJava(Set<String> fileKeys) throws IOException {
        Set<String> used = new TreeSet<>();
        for (File f : javaFiles()) {
            Matcher m = KEY.matcher(read(f));
            while (m.find()) used.add(m.group(1));
        }
        check(used.size() >= 200, "Java names the keys: " + used.size());
        Set<String> unknown = new TreeSet<>(used), unused = new TreeSet<>(fileKeys);
        unknown.removeAll(fileKeys);
        unused.removeAll(used);
        check(unknown.isEmpty(), "every key used in Java exists in the files " + unknown);
        check(unused.isEmpty(), "every key of the files is used in Java " + unused);
    }

    /** Guard: a line that moved to the files must not come back as a literal in the game code. */
    static void noOldPhrasesInJava(Map<String, String> pt) throws IOException {
        StringBuilder all = new StringBuilder();
        for (File f : javaFiles()) all.append(read(f)).append('\n');
        String code = all.toString();
        List<String> back = new ArrayList<>();
        for (Map.Entry<String, String> e : pt.entrySet()) {
            String v = e.getValue();
            if (v.length() < 8 || ALLOWED.contains(v) || v.contains("{")) continue;
            if (code.contains("\"" + v + "\"")) back.add(e.getKey() + " = " + v);
        }
        check(back.isEmpty(), "no moved line is a literal in Java again " + back);
        for (String old : new String[]{"VAMOS DE JIPE!", "É ISSO AÍ, NÉ ", "NÉÉÉ, ", "VAMOS FAZER BAGUNÇA!", "HORA DO JANTAR!", "NO DIA SEGUINTE...", "AI, MINHAS COSTAS!", "A BALEIA ESTÁ DORMINDO!",
                "QUEM É? NINGUÉM?!", "RUMO À ESCOLA!", "NÃÃÃO! MINHA MÁQUINA!", "CHEGAMOS NA FAZENDA!",
                "FAIXA FECHADA!", "TONTO!", "PUF!", "CHEGADA!", "GORJETA!", "OBRIGADO!", "CARRINHO VERDE!", "JIPE!", "TENTE OUTRA", "RODADA COMPLETA!", "BUM! -", "ARREMETE!"}) {
            check(!code.contains("\"" + old), "the old phrase is gone from Java: " + old);
        }
    }

    /** The game reads the same text the file has, in every language. */
    static void catalogsAnswer(LineSource source) {
        LineCatalog pt = new LineCatalog(source, "pt"), en = new LineCatalog(source, "en"), es = new LineCatalog(source, "es");
        for (int i = 0; i < Companions.ALL.length; i++) {
            Companion c = Companions.get(i);
            check(c.lineKeys.length == 4, "companion " + i + " has the four reactions");
            for (String key : c.lineKeys) check(pt.has(key) && en.has(key) && es.has(key), "companion " + i + " line " + key + " in the three languages");
        }
        Lines.install(pt);
        Game g = new Game();
        g.companion = Game.C_PAPAI;
        check(g.who().line(Game.E_SPRING).equals("UHUU!") && g.who().line(Game.E_BUMP).equals("OPA!"), "Papai says the pt text of the file");
        g.companion = Game.C_VOVO;
        check(g.who().line(Game.E_BUMP).equals("AI, MINHAS COSTAS!"), "Vovo says his pt text");
        Lines.install(en);
        check(g.who().line(Game.E_BUMP).equals("OUCH, MY BACK!"), "the same person speaks English when the catalog is English");
        Lines.install(es);
        check(g.who().line(Game.E_BUMP).startsWith("AY, MI ESPALDA"), "and Spanish");
        Lines.install(pt);
        check(Lines.get("game.ride.thats_it_right_call", "call", "FILHO").equals("É ISSO AÍ, NÉ FILHO?"), "a line with a placeholder is filled: " + Lines.get("game.ride.thats_it_right_call", "call", "FILHO"));
        check(pt.get("flow.night.title").equals("BOA NOITE!") && pt.get("flow.meal.dinner").equals("HORA DO JANTAR!"), "the flow captions keep the exact pt text");
        Lines.install(new LineCatalog(source, "pt"));
    }

    private static List<File> javaFiles() {
        List<File> out = new ArrayList<>();
        File[] all = new File(SRC).listFiles((d, n) -> n.endsWith(".java"));
        if (all != null) for (File f : all) out.add(f);
        return out;
    }

    private static String read(File f) {
        try {
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
