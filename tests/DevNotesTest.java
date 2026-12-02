package com.g12k.papai;

import com.g12k.papai.notes.NoteContext;
import com.g12k.papai.notes.NoteEntry;
import com.g12k.papai.notes.NoteType;
import com.g12k.papai.notes.NoteButtonLayout;

/** The NOTA button and the dev list screens inside the game: ownership of the finger, requests, tags, panels and the inert release build. */
public final class DevNotesTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    private static Game game(boolean dev) {
        Game g = new Game();
        g.viewW = 320;
        g.dev = dev;
        return g;
    }

    private static void tap(Game g, int id, float x, float y) {
        g.touchDown(id, x, y);
        g.touchUp(id, x, y);
    }

    private static PanelRowFinder find(DevPanel p) {
        return new PanelRowFinder(p);
    }

    /** Finds a row by subject and taps it where it is drawn. */
    static final class PanelRowFinder {
        final DevPanel p;

        PanelRowFinder(DevPanel p) {
            this.p = p;
        }

        void tapSubject(Game g, String subject) {
            for (int i = 0; i < p.rows.size(); i++) {
                if (p.rows.get(i).subject.equals(subject)) {
                    while (p.scroll.rowTop(i) + DevPanel.ROW_H > Game.H - DevPanel.LIST_TOP) { // drag until the row shows
                        p.scroll.down(100);
                        p.scroll.move(40);
                        p.scroll.up();
                    }
                    tap(g, 1, 100, DevPanel.LIST_TOP + p.scroll.rowTop(i) + 5);
                    return;
                }
            }
            throw new IllegalStateException(subject);
        }
    }

    public static void main(String[] args) {
        float[] r = NoteButtonLayout.rect(0, Game.H);
        float bx = r[0] + 2, by = r[1] + 2;

        Game rel = game(false);
        tap(rel, 3, bx, by);
        check(rel.devNotes.take() == null && !rel.devNotes.owns(3), "release build: the NOTA button does nothing");

        Game g = game(true);
        g.touchDown(7, bx, by);
        check(g.devNotes.owns(7) && g.devNotes.pressed() && !g.touch.any(), "the button takes its finger: the game never sees it");
        g.touchMove(7, bx + 1, by);
        g.touchUp(7, bx, by);
        NoteContext n = g.devNotes.take();
        check(n != null && n.screen.startsWith("TITLE") && n.subject.isEmpty() && !g.devNotes.pressed(), "a lift on the button asks for a note with the screen id");
        check(g.devNotes.take() == null, "the request is taken once");
        g.touchDown(8, bx, by);
        g.touchUp(8, 250, 20);
        check(g.devNotes.take() == null, "a finger that slid off the button asks nothing");
        g.touchDown(1, bx, by);
        g.touchDown(2, bx, by);
        check(g.devNotes.owns(1) && !g.devNotes.owns(2), "one finger owns the button at a time");
        g.touchCancel();
        check(!g.devNotes.owns(1), "a cancel frees the button");

        Game m = game(true);
        m.mode = Game.Mode.DEV;
        m.chapterNo = 2;
        check(m.devScreenTag().equals("DEV chapter2 TUE"), "the tag names mode, chapter and weekday: " + m.devScreenTag());
        m.devPlayBonus(Bonuses.WAKE);
        m.devPlayWakeDay(3);
        check(m.devScreenTag().startsWith("PLAY") && m.devScreenTag().contains("WED"), "the tag of a played screen: " + m.devScreenTag());

        Game p = game(true);
        p.mode = Game.Mode.DEV;
        p.devOpenPanel(new LinesPanel(Lines.catalog()));
        check(p.devScreenTag().contains("BALOES") && p.devSubject().isEmpty(), "the panel names the screen, nothing picked yet");
        String key = Lines.catalog().keys().iterator().next();
        find(p.devPanel).tapSubject(p, "line:" + key);
        check(p.voice.size() == 1 && p.voice.get(0)[1].equals(Lines.get(key)) && p.voice.get(0)[0].equals(Lines.catalog().language()), "a tap on a line says it in the current language");
        check(p.devSubject().equals("line:" + key), "the picked line is the subject of the note");
        tap(p, 1, 100, 10); // the VOLTAR chip is at the top left
        check(p.devPanel != null, "a tap away from the chip keeps the panel");
        tap(p, 1, DevPanel.backRect(0)[0] + 2, DevPanel.backRect(0)[1] + 2);
        check(p.devPanel == null && p.mode == Game.Mode.DEV, "VOLTAR returns to the menu");

        p.devOpenPanel(new AudioPanel(Lines.catalog()));
        p.sounds.clear();
        find(p.devPanel).tapSubject(p, "sound:S_HONK");
        check(p.sounds.contains(Game.S_HONK) && p.devSubject().equals("sound:S_HONK"), "a tap on a sound plays it and picks it");
        check(!p.onBack() && p.devPanel == null, "the system back closes the panel, not the menu");

        Game q = game(true);
        q.mode = Game.Mode.DEV;
        q.noteStore.save(new NoteEntry("n1", NoteType.BUG, "oi", "TITLE", "", "pt", "v", "t"));
        NotesPanel np = new NotesPanel(q.noteStore);
        q.devOpenPanel(np);
        check(np.rows.size() == 1 && np.rows.get(0).subject.equals("note:n1"), "the notes list shows each note");
        find(np).tapSubject(q, "note:n1");
        check(np.viewing != null && np.viewing.text.equals("oi"), "a tap opens the note to read");
        q.onBack();
        check(np.viewing == null && q.devPanel == np, "back leaves the note, then the list");
        find(np).tapSubject(q, "note:n1");
        float[] del = NotesPanel.deleteRect(q.viewW, q.safeR);
        tap(q, 1, del[0] + 2, del[1] + 2);
        check(np.viewing == null && np.rows.isEmpty() && q.noteStore.list().isEmpty(), "APAGAR deletes the note");
        float[] send = NotesPanel.sendRect(q.viewW, q.safeR);
        tap(q, 1, send[0] + 2, send[1] + 2);
        check(q.devNotes.takeShare() && !q.devNotes.takeShare(), "ENVIAR NOTAS asks to share once");

        Game t = game(true);
        t.mode = Game.Mode.DEV;
        t.devMenu.page = 6;
        float[] it = t.devMenu.toolRect(1, t.viewW);
        check(it[0] + it[2] <= t.viewW && it[1] + it[3] <= DevMenu.TOP - 2, "the tool chips sit at the top right, above the tabs");
        float[] tab = t.devMenu.tabRect(0, t.viewW);
        check(it[1] + it[3] <= tab[1], "the chips do not cover the tabs");
        tap(t, 1, it[0] + 3, it[1] + 3);
        check(t.devPanel instanceof AudioPanel, "the menu item opens the audio screen");
        if (failures > 0) {
            System.out.println("DevNotesTest FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("DevNotesTest PASSED");
    }
}
