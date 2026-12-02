package com.g12k.papai;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The 16 / 32 bit rule for the crossing art: it draws with Pix only (no bitmaps of its own that could miss a 32 bit twin),
 * every drawing helper has its own 32 bit touch, and any crossing sprite in res/drawable-nodpi has its 2x and 4x twins.
 * Reads the sources, so it runs from the repository root (scripts/test.sh does).
 */
public final class TrafficLightArtTest {
    static final String SRC = "android/app/src/main/java/com/g12k/papai/";
    static final String DRAW = "android/app/src/main/res/drawable-nodpi/";

    public static void main(String[] args) throws IOException {
        BonusKit k = new BonusKit();
        String art = read(SRC + "TrafficLightArt.java");
        String view = read(SRC + "TrafficLightStageView.java");
        k.check(!art.isEmpty() && !view.isEmpty(), "the crossing sources are found");
        for (String name : new String[]{"TrafficLightArt.java", "TrafficLightStageView.java", "TrafficLightStage.java",
                "crossing/CrossingRules.java", "crossing/CrossingLight.java", "crossing/CrossingLook.java", "CrossingWords.java",
                "TrafficLightTraffic.java", "TrafficLightLife.java"}) {
            String s = read(SRC + name);
            boolean clean = !s.contains("decodeResource") && !s.contains(".drawBitmap(") && !s.contains("Bitmap.create")
                    && !s.contains(".drawText(") && !s.contains("new Canvas(");
            k.check(clean, name + " loads, copies or draws no bitmap and no text by itself");
            k.check(!comments(s).contains(" - "), name + " comments use : and never a dash");
        }
        // every helper of the art has a 32 bit branch
        Matcher m = Pattern.compile("static void (\\w+)\\(Canvas c[^)]*\\) \\{").matcher(art);
        int helpers = 0, withHd = 0;
        StringBuilder missing = new StringBuilder();
        while (m.find()) {
            helpers++;
            String body = body(art, m.end());
            if (body.contains("hd(c)") && body.contains("if (hd")) withHd++;
            else missing.append(' ').append(m.group(1));
        }
        k.check(helpers >= 20, "the crossing art has its helpers (" + helpers + ")");
        k.check(withHd == helpers, "every helper changes in 32 bits" + (missing.length() > 0 ? ":" + missing : ""));
        // the sprites the view uses are the shared ones (they all have twins); any own sprite needs both twins
        Matcher sp = Pattern.compile("px\\.(\\w+)\\b(?=[,)])").matcher(view);
        boolean shared = true;
        while (sp.find()) {
            String n = sp.group(1);
            if (!n.matches("coin|kid0|kid1|kidJump|dog0|dog1|cat0|cat1|star|heart|comp|fruit")) shared = false;
        }
        k.check(shared, "the view only draws the shared sprites");
        File dir = new File(DRAW);
        File[] files = dir.listFiles();
        boolean twins = true;
        int own = 0;
        if (files != null) {
            for (File f : files) {
                String n = f.getName();
                if (!(n.startsWith("traffic") || n.startsWith("tl_")) || n.endsWith("_hd.png") || n.endsWith("_hd4.png")) continue;
                own++;
                String base = n.substring(0, n.length() - 4);
                if (!new File(dir, base + "_hd.png").exists() || !new File(dir, base + "_hd4.png").exists()) twins = false;
            }
        }
        k.check(twins, "every crossing sprite has its 32 bit twins (" + own + " own sprites)");
        k.finish("TrafficLightArtTest");
    }

    static String read(String path) throws IOException {
        File f = new File(path);
        return f.exists() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8) : "";
    }

    /** Only the comment text of a source: line comments and the lines of block comments. */
    static String comments(String s) {
        StringBuilder out = new StringBuilder();
        for (String line : s.split("\n")) {
            String t = line.trim();
            int at = line.indexOf("//");
            if (t.startsWith("/*") || t.startsWith("*")) out.append(t).append('\n');
            else if (at >= 0) out.append(line.substring(at)).append('\n');
        }
        return out.toString();
    }

    /** The text of a method body that starts right after its opening brace. */
    static String body(String s, int from) {
        int depth = 1;
        for (int i = from; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '{') depth++;
            else if (ch == '}' && --depth == 0) return s.substring(from, i);
        }
        return s.substring(from);
    }
}
