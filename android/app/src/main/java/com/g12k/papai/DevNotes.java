package com.g12k.papai;

import com.g12k.papai.notes.NoteButtonLayout;
import com.g12k.papai.notes.NoteContext;

/**
 * The NOTA button and the requests of the -dev build: it owns the finger that went down on the button (the game under it
 * never hears that finger), and a lift on the button asks for a note. The view loop takes the request, captures the frame
 * and hands it to the app. Inert unless the game is the -dev build. No Android classes.
 */
final class DevNotes {
    private int finger = -1;
    private boolean pressed;
    private volatile NoteContext pending;
    private volatile boolean shareAsked;

    /** True when this finger went down on the button and now belongs to it. */
    boolean down(Game g, int id, float x, float y) {
        if (!g.dev || finger >= 0 || !NoteButtonLayout.hit(g.safeL, Game.H, x, y)) return false;
        finger = id;
        pressed = true;
        return true;
    }

    boolean owns(int id) {
        return finger >= 0 && finger == id;
    }

    /** The finger of the button lifted: a lift on the button asks for the note. */
    void up(Game g, int id, float x, float y) {
        if (!owns(id)) return;
        finger = -1;
        pressed = false;
        if (NoteButtonLayout.hit(g.safeL, Game.H, x, y)) pending = new NoteContext(g.devScreenTag(), g.devSubject());
    }

    void cancel() {
        finger = -1;
        pressed = false;
    }

    boolean pressed() {
        return pressed;
    }

    /** Takes the request (once); null when there is none. */
    NoteContext take() {
        NoteContext n = pending;
        pending = null;
        return n;
    }

    void askShare() {
        shareAsked = true;
    }

    boolean takeShare() {
        boolean s = shareAsked;
        shareAsked = false;
        return s;
    }
}
