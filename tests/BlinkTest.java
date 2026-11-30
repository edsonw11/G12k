package com.g12k.papai;

/** The family never blinks together: over a minute at most 2 of the 9 people (the boy included) have closed eyes at once. */
public final class BlinkTest {
    public static void main(String[] args) {
        int worst = 0, together = 0;
        boolean[] ever = new boolean[9];
        for (float t = 0; t < 60; t += 0.01f) {
            int closed = 0;
            for (int who = -1; who < 8; who++) {
                if (Blink.closed(t, who)) {
                    closed++;
                    ever[who + 1] = true;
                }
            }
            worst = Math.max(worst, closed);
            if (closed > 1) together++;
        }
        boolean all = true;
        for (boolean e : ever) all &= e;
        if (worst > 1 || !all) {
            System.out.println("FAIL: blink worst=" + worst + " everyoneBlinks=" + all);
            System.exit(1);
        }
        System.out.println("BlinkTest OK: at most " + worst + " closed at once, everybody blinks");
    }
}
