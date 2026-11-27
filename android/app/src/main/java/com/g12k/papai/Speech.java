package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/** The speech bubbles, one after the other: who 0 is the companion, 1 is the boy. */
final class Speech {
    static final class Line {
        int who;
        String text;
        float time;
        boolean started;
    }

    private final List<Line> lines = new ArrayList<>();
    private final List<Integer> sounds;

    Speech(List<Integer> sounds) {
        this.sounds = sounds;
    }

    void say(int who, String text, float seconds) {
        Line l = new Line();
        l.who = who;
        l.text = text;
        l.time = seconds;
        lines.add(l);
    }

    void clear() {
        lines.clear();
    }

    boolean isEmpty() {
        return lines.isEmpty();
    }

    /** Line i of the queue (for the tests). */
    Line get(int i) {
        return lines.get(i);
    }

    Line current() {
        return lines.isEmpty() ? null : lines.get(0);
    }

    void update(float dt) {
        if (lines.isEmpty()) return;
        Line l = lines.get(0);
        if (!l.started) {
            l.started = true;
            sounds.add(l.who == 0 ? Game.S_TALK_LO : Game.S_TALK_HI);
        }
        l.time -= dt;
        if (l.time <= 0) lines.remove(0);
    }
}
