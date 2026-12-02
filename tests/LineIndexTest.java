package com.g12k.papai;

import com.g12k.papai.notes.ListScroll;
import com.g12k.papai.notes.LineIndex;
import com.g12k.papai.notes.NoteButtonLayout;
import com.g12k.papai.notes.PanelRow;
import com.g12k.papai.notes.SoundNames;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The catalog list (groups, rows), the sound names, the scrolling list and the NOTA button place. */
public final class LineIndexTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        LineIndex idx = new LineIndex(Arrays.asList("stage.b", "bonus.x.y", "stage.a", "lonely", "game.z"));
        check(idx.groupNames().equals(Arrays.asList("bonus", "game", "other", "stage")), "groups by first part, sorted, no dot gives other");
        check(idx.keysOf("stage").equals(Arrays.asList("stage.a", "stage.b")) && idx.keysOf("none").isEmpty(), "keys inside a group are sorted");
        Map<String, String> texts = new HashMap<>();
        texts.put("stage.a", "OI");
        List<PanelRow> rows = idx.rows(texts);
        check(rows.size() == idx.size() + 4 && rows.get(0).kind == PanelRow.Kind.HEADER && !rows.get(0).selectable(), "a header row per group");
        PanelRow a = rows.get(rows.size() - 2);
        check(a.kind == PanelRow.Kind.LINE && a.subject.equals("line:stage.a") && a.text.equals("OI") && a.label.equals("stage.a"), "a line row carries key and text");

        LineCatalog real = Lines.catalog();
        LineIndex all = new LineIndex(real.keys());
        check(all.size() == real.keys().size() && all.groupNames().contains("stage") && all.groupNames().contains("bonus") && all.groupNames().contains("game"),
                "the real catalog lists every key under stage, bonus and game");

        check(SoundNames.NAMES.length == Game.S_LAUGH + 1, "every Game.S_ constant has a readable name");
        check(SoundNames.constant(Game.S_COIN).equals("S_COIN") && SoundNames.constant(Game.S_LAUGH).equals("S_LAUGH"), "names follow the constant order");
        check(SoundNames.rows().size() == SoundNames.NAMES.length + 1 && SoundNames.rows().get(3).sound == 2, "one sound row per effect after the header");

        ListScroll s = new ListScroll(20, 100);
        s.setRows(10);
        check(s.maxOffset() == 100 && s.offset() == 0, "the list is longer than the view");
        s.down(80);
        s.move(30);
        check(s.offset() == 50 && !s.up(), "a drag scrolls and is not a tap");
        s.down(10);
        s.move(-500);
        s.up();
        check(s.offset() == 100, "the scroll stops at the end");
        s.down(0);
        s.move(500);
        s.up();
        check(s.offset() == 0, "the scroll stops at the start");
        s.down(45);
        s.move(46);
        check(s.up() && s.rowAt(45) == 2 && s.rowAt(101) == -1, "a small move is a tap on its row");
        s.setRows(2);
        check(s.maxOffset() == 0 && s.rowAt(60) == -1, "a short list never scrolls and has no row below it");

        float[] r = NoteButtonLayout.rect(0, 180);
        check(r[1] + r[3] <= 180 && r[0] >= 0 && r[2] * 0.353f < 15, "the NOTA button sits inside the screen and is small");
        check(NoteButtonLayout.hit(0, 180, r[0] + 1, r[1] + 1) && !NoteButtonLayout.hit(0, 180, 200, 50), "the button is hit only near itself");
        check(NoteButtonLayout.alpha(false) == 0.3f && NoteButtonLayout.alpha(true) == 0.7f, "see through at rest, brighter pressed");
        if (failures > 0) {
            System.out.println("LineIndexTest FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("LineIndexTest PASSED");
    }
}
