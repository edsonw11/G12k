package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * The chapter map: its nodes in order, the flags planted on the finished ones, which node is next, the marker and the
 * flag raise. Rules: the nodes open one after the other (the next one is the first without a flag); a finished node can
 * be played again (no new flag, coins only); the chapter is complete when every node has its flag. The flags are a bit
 * mask (bit i = node i), which is also what the phone saves. No Android classes.
 */
final class MapState {
    /** The flag raise and coin burst after a node, before the map can be used again. */
    static final float FLAG_TIME = 1.8f;
    /** The hint hand after a tap on a node. */
    static final float HINT_TIME = 1.6f;

    final int chapter;
    final List<Node> nodes;
    private int flags;
    final MapWalker walker = new MapWalker();
    final MapIdle idle;
    /** The node whose flag is being raised (-1: none) and for how long; fresh: a new flag (not a replay). */
    int flagNode = -1;
    float flagTime;
    boolean flagFresh;
    /** The last flag made the chapter complete: the celebration comes after the flag raise. */
    boolean justCompleted;
    /** The hint hand: which control it points at (+1 the walk on arrow, -1 the walk back arrow, 0 ENTRAR) and for how long. */
    int hintAt;
    float hintTime;
    /** A locked pad shakes when tapped. */
    int shakeNode = -1;
    float shakeTime;
    float time;
    /** The secret pads of this map: one for every run node whose word was completed (never locks the main path). */
    final List<SecretPad> secrets = new ArrayList<>();
    /** The secret pad (its anchor node) that just gave its star and coins (-1: none) and for how long. */
    int secretNode = -1;
    float secretTime;
    boolean secretFresh;

    MapState(int chapter, List<Node> nodes, int flags, long seed, boolean night, SecretKeys keys, SecretDoors doors) {
        this(chapter, nodes, flags, seed, night);
        syncSecrets(keys, doors);
        for (SecretPad p : secrets) p.reveal = SecretPad.REVEAL_TIME; // already there when the map opens
    }

    MapState(int chapter, List<Node> nodes, int flags, long seed, boolean night) {
        this.chapter = chapter;
        this.nodes = nodes;
        this.flags = flags & ((1 << nodes.size()) - 1);
        idle = new MapIdle(seed, night);
        walker.max = frontier();
        walker.place(Math.max(0, next() < 0 ? size() - 1 : next() - 1)); // on the last node played
    }

    int size() {
        return nodes.size();
    }

    Node node(int i) {
        return nodes.get(i);
    }

    boolean flagged(int i) {
        return (flags >> i & 1) != 0;
    }

    int flags() {
        return flags;
    }

    /** The node to play now: the first without a flag, -1 when all are done. */
    int next() {
        for (int i = 0; i < size(); i++) if (!flagged(i)) return i;
        return -1;
    }

    /** The validation build: every pad can be entered without playing the ones before it. */
    boolean openAll;

    /** Turns the validation mode on or off and moves the walking limit with it (the marker may go to every pad). */
    void setOpenAll(boolean on) {
        openAll = on;
        walker.max = frontier();
    }

    /** The furthest pad the marker may reach. */
    int frontier() {
        if (openAll) return size() - 1;
        int n = next();
        return n < 0 ? size() - 1 : n;
    }

    /** A node can be entered when it has its flag (a replay) or it is the next one. */
    boolean unlocked(int i) {
        return i >= 0 && i < size() && (openAll || flagged(i) || i == next());
    }

    boolean allDone() {
        return next() < 0;
    }

    /** Count of planted flags. */
    int flagCount() {
        return Integer.bitCount(flags);
    }

    /** A node was played to the end: plants its flag the first time. Returns true when the flag is new. */
    boolean complete(int i) {
        boolean fresh = !flagged(i);
        flags |= 1 << i;
        walker.max = frontier();
        flagNode = i;
        flagTime = 0;
        flagFresh = fresh;
        justCompleted = fresh && allDone();
        walker.place(i);
        return fresh;
    }

    boolean celebrating() {
        return flagNode >= 0 && flagTime < FLAG_TIME || secretNode >= 0 && secretTime < FLAG_TIME;
    }

    /**
     * Shows the pads of the keys earned so far (a run node with its word completed) and their stars. A new pad pops out
     * (reveal 0). True when a new pad appeared.
     */
    boolean syncSecrets(SecretKeys keys, SecretDoors doors) {
        boolean added = false;
        for (int i = 0; i < size(); i++) {
            SecretPad p = secretOf(i);
            if (p == null && keys != null && node(i).isRun() && keys.wordComplete(chapter, i)) {
                p = new SecretPad(i, false);
                p.reveal = 0;
                secrets.add(p);
                added = true;
            }
            if (p != null && doors != null && doors.opened(chapter, i)) p.opened = true;
        }
        return added;
    }

    /** The secret pad hanging off node `anchor`, or null. */
    SecretPad secretOf(int anchor) {
        for (SecretPad p : secrets) if (p.anchor == anchor) return p;
        return null;
    }

    /** True when a tap on this pad goes in now: the marker stands next to it, still, and nothing is celebrating. */
    boolean secretReady(SecretPad p) {
        return p != null && !celebrating() && !p.revealing() && !walker.pressed && !walker.moving && p.near(walker.pos);
    }

    /** A tap on a secret pad that is not reachable yet: the hint hand shows the arrow that leads to its node. */
    void secretHint(SecretPad p) {
        hint(p.anchor);
    }

    /** The secret pad was played to the end: its star (the first time) and the coin burst. Returns true when the star is new. */
    boolean secretDone(SecretPad p) {
        boolean fresh = !p.opened;
        p.opened = true;
        secretNode = p.anchor;
        secretTime = 0;
        secretFresh = fresh;
        return fresh;
    }

    /** The pad the child can enter now with one tap (ENTRAR), or -1. */
    int enterable() {
        if (celebrating() || walker.pressed) return -1;
        int p = walker.pad();
        return unlocked(p) ? p : -1;
    }

    /** A tap on a pad: never walks; the hand shows which arrow to hold (or ENTRAR when the marker is already there). */
    void hint(int pad) {
        if (!unlocked(pad)) {
            shakeNode = pad;
            shakeTime = 0.4f;
        }
        int at = walker.pad();
        float to = Math.min(pad, frontier());
        hintAt = at >= 0 && Math.abs(to - at) < 1e-4f ? 0 : to > walker.pos ? 1 : -1;
        hintTime = HINT_TIME;
    }

    void update(float dt) {
        time += dt;
        if (flagNode >= 0) flagTime += dt;
        if (secretNode >= 0) secretTime += dt;
        for (SecretPad p : secrets) p.reveal = Math.min(SecretPad.REVEAL_TIME, p.reveal + dt);
        hintTime = Math.max(0, hintTime - dt);
        shakeTime = Math.max(0, shakeTime - dt);
        walker.update(dt);
        idle.update(dt, walker.pressed || walker.moving || celebrating());
    }
}
