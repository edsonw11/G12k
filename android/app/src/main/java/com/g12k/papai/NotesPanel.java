package com.g12k.papai;

import com.g12k.papai.notes.NoteEntry;
import com.g12k.papai.notes.NoteStore;
import com.g12k.papai.notes.PanelRow;

import java.util.ArrayList;
import java.util.List;

/**
 * NOTAS: the saved notes, newest first. A tap opens one to read (read only) with an APAGAR button; ENVIAR NOTAS zips every
 * note and picture and opens the share sheet. No Android classes.
 */
final class NotesPanel extends DevPanel {
    private final NoteStore store;
    /** The note being read, null while the list shows. */
    NoteEntry viewing;
    private int buttonDown; // 0 none, 1 send, 2 delete

    NotesPanel(NoteStore store) {
        this.store = store;
        reload();
    }

    void reload() {
        List<PanelRow> list = new ArrayList<>();
        for (NoteEntry e : store.list()) {
            list.add(new PanelRow(PanelRow.Kind.LINE, "note:" + e.id, e.type.name() + " " + e.id, e.text, -1));
        }
        setRows(list);
    }

    @Override
    String title() {
        return viewing == null ? "NOTAS (" + rows.size() + ")" : "NOTA " + viewing.id;
    }

    static float[] sendRect(int viewW, int safeR) {
        return new float[]{viewW - safeR - 84, 3, 80, 16};
    }

    static float[] deleteRect(int viewW, int safeR) {
        return new float[]{viewW - safeR - 64, 3, 60, 16};
    }

    @Override
    void activate(Game g, PanelRow row) {
        viewing = store.get(row.subject.substring("note:".length()));
    }

    @Override
    void down(Game g, float x, float y) {
        float[] btn = viewing == null ? sendRect(g.viewW, g.safeR) : deleteRect(g.viewW, g.safeR);
        buttonDown = Game.inside(btn, x, y) ? (viewing == null ? 1 : 2) : 0;
        if (buttonDown == 0 && viewing == null) super.down(g, x, y);
    }

    @Override
    void move(float y) {
        if (viewing == null) super.move(y);
    }

    @Override
    void up(Game g, float x, float y) {
        if (buttonDown != 0) {
            int which = buttonDown;
            buttonDown = 0;
            float[] btn = which == 1 ? sendRect(g.viewW, g.safeR) : deleteRect(g.viewW, g.safeR);
            if (!Game.inside(btn, x, y)) return;
            if (which == 1) {
                g.devNotes.askShare();
            } else if (viewing != null) {
                store.delete(viewing.id);
                viewing = null;
                reload();
            }
            return;
        }
        if (viewing != null) {
            if (Game.inside(backRect(g.safeL), x, y)) viewing = null; // the BACK chip leaves the note, not the panel
            return;
        }
        super.up(g, x, y);
    }

    @Override
    boolean back(Game g) {
        if (viewing != null) {
            viewing = null;
            return true;
        }
        return super.back(g);
    }
}
