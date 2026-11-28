package com.g12k.papai;

public class PlaceThemeTest {
    static boolean failed;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed = true;
    }

    public static void main(String[] args) {
        boolean all = true, valid = true;
        for (int i = 0; i < Landmarks.COUNT; i++) {
            PlaceTheme t = PlaceTheme.of(i);
            all &= t != null;
            valid &= t != null && t.far != PlaceTheme.FAR_NONE && t.mid != PlaceTheme.MID_NONE && t.skyAlpha > 0 && t.skyAlpha <= 1
                    && t.groundAlpha > 0 && t.groundAlpha <= 1;
        }
        check("every landmark has a theme", all);
        check("every theme has far layer, props, sky and ground", valid);
        check("out of range ids are clamped", PlaceTheme.of(-5) == PlaceTheme.of(0) && PlaceTheme.of(99) == PlaceTheme.of(Landmarks.COUNT - 1));

        PlaceTheme lib = PlaceTheme.of(Landmarks.STATUE_OF_LIBERTY);
        check("Statue of Liberty is New York with water and taxis", lib.far == PlaceTheme.FAR_TOWERS && lib.water && lib.mid == PlaceTheme.MID_TAXIS);
        check("pyramids are a desert with palms", PlaceTheme.of(Landmarks.PYRAMIDS).far == PlaceTheme.FAR_DUNES
                && PlaceTheme.of(Landmarks.PYRAMIDS).mid == PlaceTheme.MID_PALMS);
        check("Big Ben has red buses", PlaceTheme.of(Landmarks.BIG_BEN).mid == PlaceTheme.MID_BUS);
        check("Holland has tulips", PlaceTheme.of(Landmarks.WINDMILLS_HOLLAND).mid == PlaceTheme.MID_TULIPS);
        check("Golden Gate has fog", PlaceTheme.of(Landmarks.GOLDEN_GATE).fog);
        check("Fuji has cherry trees", PlaceTheme.of(Landmarks.MOUNT_FUJI).mid == PlaceTheme.MID_CHERRY);

        for (int vw : new int[]{240, 320, 420}) {
            float wd = 80;
            boolean far = PlaceTheme.weight(vw + PlaceTheme.FADE + 1, wd, vw) == 0 && PlaceTheme.weight(-wd - PlaceTheme.FADE - 1, wd, vw) == 0
                    && PlaceTheme.weight(5000, wd, vw) == 0 && PlaceTheme.weight(-5000, wd, vw) == 0;
            check("weight is 0 far from the landmark (width " + vw + ")", far);
            boolean full = true;
            for (float sx = -wd; sx <= vw; sx += 1) full &= PlaceTheme.weight(sx, wd, vw) == 1f;
            check("weight is 1 while the landmark is on screen (width " + vw + ")", full);
            boolean smooth = true, mono = true, range = true;
            float prev = PlaceTheme.weight(vw + PlaceTheme.FADE + 20, wd, vw);
            for (float sx = vw + PlaceTheme.FADE + 20; sx >= -wd - PlaceTheme.FADE - 20; sx -= 1) {
                float v = PlaceTheme.weight(sx, wd, vw);
                range &= v >= 0 && v <= 1;
                smooth &= Math.abs(v - prev) < 0.02f;
                if (sx > vw / 2f) mono &= v >= prev - 1e-6f;
                else mono &= v <= prev + 1e-6f;
                prev = v;
            }
            check("weight fades smoothly in 0..1 in and out (width " + vw + ")", smooth && mono && range);
        }
        boolean between = true;
        float mid = PlaceTheme.weight(440, 80, 320);
        between &= mid > 0f && mid < 1f;
        check("weight is partial inside the fade zone", between);

        // Game puts the places of a phase 540 apart: a place has faded out before the one after the next shows up
        check("two places two steps apart are never both on", PlaceTheme.FADE * 2 + 80 < 1080);
        boolean chapters = true;
        for (int n = 1; n <= Chapter.COUNT; n++) {
            for (int id : Chapter.of(n).landmarks) chapters &= PlaceTheme.of(id) != null && id >= 0 && id < Landmarks.COUNT;
        }
        check("every landmark of every phase has a theme", chapters);

        if (failed) {
            System.out.println("PlaceThemeTest FAILED");
            System.exit(1);
        }
        System.out.println("PlaceThemeTest PASSED");
    }
}
