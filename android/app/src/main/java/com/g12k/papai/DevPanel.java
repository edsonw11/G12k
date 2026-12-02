package com.g12k.papai;

import com.g12k.papai.notes.ListScroll;
import com.g12k.papai.notes.PanelRow;

import java.util.ArrayList;
import java.util.List;

/**
 * A scrollable list screen of the validation menu (speech lines, sounds, notes): drag moves the list, a tap picks a row.
 * The picked row is the subject of the next note. The BACK chip at the top left returns to the menu. No Android classes.
 */
abstract class DevPanel {
    static final float LIST_TOP = 24, ROW_H = 20;

    final ListScroll scroll = new ListScroll(ROW_H, Game.H - LIST_TOP);
    List<PanelRow> rows = new ArrayList<>();
    int selected = -1;
    private boolean backDown;

    abstract String title();

    /** A tap on a selectable row (already selected). */
    abstract void activate(Game g, PanelRow row);

    static float[] backRect(int safeL) {
        return new float[]{safeL + 4, 3, 40, 16};
    }

    void setRows(List<PanelRow> list) {
        rows = list;
        selected = -1;
        scroll.setRows(rows.size());
    }

    /** The subject of the picked row, "" when none. */
    String selectedSubject() {
        return selected >= 0 && selected < rows.size() ? rows.get(selected).subject : "";
    }

    void down(Game g, float x, float y) {
        backDown = Game.inside(backRect(g.safeL), x, y);
        if (!backDown) scroll.down(y - LIST_TOP);
    }

    void move(float y) {
        if (!backDown) scroll.move(y - LIST_TOP);
    }

    void up(Game g, float x, float y) {
        if (backDown) {
            backDown = false;
            if (Game.inside(backRect(g.safeL), x, y)) g.devClosePanel();
            return;
        }
        if (!scroll.up()) return;
        int r = scroll.rowAt(y - LIST_TOP);
        if (r < 0 || r >= rows.size() || !rows.get(r).selectable()) return;
        selected = r;
        activate(g, rows.get(r));
    }

    /** The system back button: true when the panel handled it. */
    boolean back(Game g) {
        g.devClosePanel();
        return true;
    }
}
