package com.g12k.papai;

import java.util.HashMap;
import java.util.Map;

/** The line catalog: parsing, placeholders, the fallback to Portuguese and the key itself, the keys list. */
public final class LineCatalogTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    /** A source made of two strings, so no file is needed. */
    private static LineSource source(String pt, String en) {
        return lang -> "pt".equals(lang) ? pt : "en".equals(lang) ? en : null;
    }

    private static Map<String, String> args(String... pairs) {
        Map<String, String> m = new HashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) m.put(pairs[i], pairs[i + 1]);
        return m;
    }

    public static void main(String[] argv) {
        parsing();
        placeholders();
        fallbacks();
        keysList();
        holder();
        if (failures > 0) {
            System.out.println("LineCatalogTest FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("LineCatalogTest PASSED");
    }

    static void parsing() {
        Map<String, String> m = LineCatalog.parse("# comment\n\na.b=UM\r\n  c.d = DOIS: TRÊS=4 \nsem igual\n=vazio\nlast=FIM");
        check(m.size() == 3, "parse: comments, blanks, lines without = and empty keys are skipped: " + m);
        check("UM".equals(m.get("a.b")), "parse: a CRLF line ends cleanly");
        check("DOIS: TRÊS=4".equals(m.get("c.d")), "parse: only the first = splits, the value is trimmed and keeps : and =");
        check("FIM".equals(m.get("last")), "parse: the last line needs no line break");
        check(LineCatalog.parse(null).isEmpty() && LineCatalog.parse("").isEmpty(), "parse: nothing in, nothing out");
        check("X".equals(LineCatalog.parse("﻿k=X").get("k")), "parse: a BOM at the start is ignored");
        check("ÉÊÇÃÕ".equals(LineCatalog.parse("k=ÉÊÇÃÕ").get("k")), "parse: accents stay as they are");
        check(new java.util.ArrayList<>(LineCatalog.parse("z=1\na=2\nm=3").keySet()).equals(java.util.Arrays.asList("z", "a", "m")), "parse: keeps the order of the file");
    }

    static void placeholders() {
        check("OLÁ, FILHO!".equals(LineCatalog.fill("OLÁ, {call}!", args("call", "FILHO"))), "fill: one placeholder");
        check("PAPAI E FILHO".equals(LineCatalog.fill("{a} E {b}", args("a", "PAPAI", "b", "FILHO"))), "fill: two placeholders");
        check("FILHO FILHO".equals(LineCatalog.fill("{a} {a}", args("a", "FILHO"))), "fill: the same placeholder twice");
        check("OLÁ, {call}!".equals(LineCatalog.fill("OLÁ, {call}!", args("name", "X"))), "fill: a placeholder without argument stays");
        check("SEM NADA".equals(LineCatalog.fill("SEM NADA", args("a", "b"))), "fill: no placeholder, same text");
        check("A { B".equals(LineCatalog.fill("A { B", args("a", "b"))), "fill: a lonely brace does not crash");
        check("{x".equals(LineCatalog.fill("{x", args("x", "1"))), "fill: an unclosed placeholder stays");
        check("1{}".equals(LineCatalog.fill("{x}{}", args("x", "1"))), "fill: an empty placeholder stays");
        LineCatalog c = new LineCatalog(source("k=VAMOS, {call}!\n", ""), "pt");
        check("VAMOS, NETINHO!".equals(c.get("k", args("call", "NETINHO"))), "catalog: get with arguments");
        check("VAMOS, {call}!".equals(c.get("k")), "catalog: get without arguments keeps the placeholder");
        check("VAMOS, {call}!".equals(c.get("k", null)), "catalog: null arguments are fine");
        check("k".equals(c.get("k", args("call", "X")).isEmpty() ? "" : "k"), "catalog: arguments never empty the line");
    }

    static void fallbacks() {
        LineCatalog en = new LineCatalog(source("a=UM\nb=DOIS\n", "a=ONE\n"), "en");
        check("ONE".equals(en.get("a")), "en: the language wins when it has the key");
        check("DOIS".equals(en.get("b")), "en: a key missing in en falls back to pt");
        check("nope.key".equals(en.get("nope.key")), "en: a key missing everywhere gives the key, no crash");
        check(en.has("a") && en.has("b") && !en.has("nope.key"), "has: known in en or pt only");
        check("en".equals(en.language()), "language is kept");
        LineCatalog es = new LineCatalog(source("a=UM\n", "a=ONE\n"), "es");
        check("UM".equals(es.get("a")), "a language without a file falls back to pt for every key");
        LineCatalog none = new LineCatalog(lang -> null, "pt");
        check("a.b".equals(none.get("a.b")) && none.keys().isEmpty(), "no files at all: keys come back as they are, no keys");
        LineCatalog pt = new LineCatalog(source("a=UM\n", "a=ONE\n"), "pt");
        check("UM".equals(pt.get("a")), "pt reads the pt file, not another one");
        check("FIM {x}".equals(new LineCatalog(source("a=FIM {x}\n", ""), "en").get("a")), "placeholders survive the fallback");
        check("ONE 2".equals(new LineCatalog(source("a=UM\n", "a=ONE {n}\n"), "en").get("a", args("n", "2"))), "arguments work on the language text");
    }

    static void keysList() {
        LineCatalog en = new LineCatalog(source("b=2\na=1\n", "c=3\na=x\n"), "en");
        check(new java.util.ArrayList<>(en.keys()).equals(java.util.Arrays.asList("a", "b", "c")), "keys: pt and language together, sorted: " + en.keys());
        boolean readOnly = false;
        try {
            en.keys().add("z");
        } catch (UnsupportedOperationException e) {
            readOnly = true;
        }
        check(readOnly, "keys: the set cannot be changed from outside");
    }

    static void holder() {
        LineCatalog before = Lines.catalog();
        try {
            Lines.install(new LineCatalog(source("x.y=OI, {name}!\nplain=SIM\n", ""), "pt"));
            check("SIM".equals(Lines.get("plain")), "Lines: get through the installed catalog");
            check("OI, ANA!".equals(Lines.get("x.y", "name", "ANA")), "Lines: get with name and value pairs");
            check("OI, {name}!".equals(Lines.get("x.y", "name")), "Lines: an odd pair is ignored");
        } finally {
            Lines.install(before);
        }
        check(Lines.get("companion.dad.spring").equals("UHUU!"), "Lines: the project files are the default catalog");
    }
}
