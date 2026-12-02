package com.g12k.papai.input;

import com.g12k.papai.TouchTracker;

/**
 * Who owns each finger, decided when it goes down and kept until it lifts. A HOLD finger is the one a stage reads as a
 * held control (gas, steering); every other finger is a TAP finger (honk, jump, extra taps). A TAP finger never cuts
 * the hold of another finger: its lift and its moves are not told to a stage while a HOLD finger is still down.
 * Fingers are told apart by pointer id. No Android classes.
 */
public final class TouchRouter {
    public enum Owner { HOLD, TAP }

    private final int[] ids = new int[TouchTracker.MAX];
    private final Owner[] owners = new Owner[TouchTracker.MAX];
    private int n;

    private int slot(int id) {
        for (int i = 0; i < n; i++) if (ids[i] == id) return i;
        return -1;
    }

    /**
     * A finger went down. It becomes a HOLD finger when the screen wants a hold from it and no other HOLD finger is
     * down, or when every finger of the screen holds its own control (shareHolds); otherwise it is a TAP finger.
     */
    public void down(int id, boolean wantsHold, boolean shareHolds) {
        int s = slot(id);
        if (s < 0) {
            if (n == ids.length) return;
            s = n++;
            ids[s] = id;
        }
        owners[s] = wantsHold && (shareHolds || !holdDown()) ? Owner.HOLD : Owner.TAP;
    }

    /** The owner of a finger that is down, or null for an unknown finger. */
    public Owner ownerOf(int id) {
        int s = slot(id);
        return s < 0 ? null : owners[s];
    }

    /** True when the move of this finger belongs to the screen: it is a HOLD finger, or no HOLD finger is down. */
    public boolean move(int id) {
        int s = slot(id);
        if (s < 0) return false;
        return owners[s] == Owner.HOLD || !holdDown();
    }

    /**
     * A finger went up. True when the screen must hear about it: the lifting finger was a HOLD finger, or no other
     * HOLD finger is still down. False for a TAP finger while a HOLD finger remains, and for an unknown finger.
     */
    public boolean up(int id) {
        int s = slot(id);
        if (s < 0) return false;
        boolean owner = owners[s] == Owner.HOLD;
        n--;
        ids[s] = ids[n];
        owners[s] = owners[n];
        return owner || !holdDown();
    }

    /** The system cancelled the touch: every finger is gone. */
    public void clear() {
        n = 0;
    }

    private boolean holdDown() {
        for (int i = 0; i < n; i++) if (owners[i] == Owner.HOLD) return true;
        return false;
    }
}
