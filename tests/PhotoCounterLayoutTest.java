package com.g12k.papai;

/** The safari photo counter must never sit under the exit chip (bug: it showed "FOTOS [chip] E 8"). */
public final class PhotoCounterLayoutTest {
    public static void main(String[] args) {
        StageKit k = new StageKit();
        for (int w = 240; w <= 420; w += 20) {
            for (int safeR : new int[]{0, 8, 24}) {
                for (int digits = 1; digits <= 2; digits++) {
                    String t = "FOTOS " + (digits == 1 ? "3" : "10") + " DE " + (digits == 1 ? "8" : "12");
                    float tw = t.length() * 6f; // the 5x7 font advances 6 pixels per letter
                    float[] f = PhotoCounterLayout.frame(w, safeR, tw);
                    float[] chip = Exit.chipRect(w, safeR);
                    boolean apart = f[1] >= chip[1] + chip[3] || f[0] + f[2] <= chip[0] - 1f;
                    k.check(apart, "photo counter clear of the exit chip at width " + w + " safeR " + safeR + " text " + t);
                    k.check(f[0] >= 0, "photo counter stays on screen at width " + w + " safeR " + safeR);
                }
            }
        }
        k.finish("PhotoCounterLayoutTest");
    }
}
