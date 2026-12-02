package com.g12k.papai;

/** The JUMP and TURBO buttons: small see-through circles (about 11.5 mm), no plate, touch area bigger than the drawing. */
public class MotoButtonLayoutTest {
    static boolean failed;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed = true;
    }

    public static void main(String[] args) {
        boolean inside = true, apart = true, hitInside = true, hitApart = true;
        for (int w = 240; w <= 420; w += 10) {
            for (int safe = 0; safe <= 8; safe += 4) {
                float[][] circles = {MotoButtonLayout.jumpCircle(w, safe), MotoButtonLayout.gasCircle(w, safe)};
                for (float[] r : circles) inside &= r[0] >= 0 && r[1] >= 0 && r[0] + r[2] <= w - safe && r[1] + r[3] <= Game.H;
                apart &= !MotoButtonLayout.overlap(circles[0], circles[1]);
                Game g = GameTest.started();
                g.viewW = w;
                g.safeR = safe;
                Drive d = new Drive(g, Drive.CLASSIC_CAR);
                float[] j = d.jumpRect(), t = d.gasRect();
                hitInside &= j[0] + j[2] <= w - safe && t[0] >= 0;
                hitApart &= j[0] >= t[0] + t[2] - 0.01f; // the two touch areas do not share a pixel column
            }
        }
        check("both circles stay inside the screen for viewW 240..420", inside);
        check("the two circles never overlap each other", apart);
        float mm = MotoButtonLayout.visibleMm();
        check("the visible diameter is about 11 to 12 mm (" + mm + ")", mm >= 11f && mm <= 12f);
        check("the drawing radius is the one the ride uses", Drive.MOTO_BTN_R == MotoButtonLayout.RADIUS);
        check("at rest the button is see-through (alpha about 0.3) and brighter when pressed",
                Math.abs(MotoButtonLayout.alpha(false) - 0.3f) < 0.05f && MotoButtonLayout.alpha(true) > MotoButtonLayout.alpha(false) + 0.2f);
        check("the touch area is bigger than the drawing", Drive.MOTO_BTN_HIT > MotoButtonLayout.RADIUS * 1.2f);
        check("the touch areas stay on screen and apart from each other", hitInside && hitApart);
        System.out.println(failed ? "MOTO BUTTON LAYOUT FAILED" : "MOTO BUTTON LAYOUT PASSED");
        if (failed) System.exit(1);
    }
}
