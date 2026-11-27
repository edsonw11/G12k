package com.g12k.papai;

import java.util.Random;

public class WeatherTest {
    static int fails;

    static void check(boolean ok, String name) {
        if (ok) System.out.println("PASS " + name);
        else {
            System.out.println("FAIL " + name);
            fails++;
        }
    }

    public static void main(String[] args) {
        boolean dark = true, inside = true, flashed = false, flashOk = true;
        for (int k = 0; k < Weather.KINDS; k++) {
            Weather w = new Weather(k, 7 + k);
            for (int i = 0; i < 5000; i++) {
                w.update(0.033f);
                float d = w.darkness(), f = w.flash();
                if (d < 0 || d > 1) dark = false;
                if (f < 0 || f > 1) flashOk = false;
                if (f > 0) flashed = true;
                for (int j = 0; j < w.count; j++)
                    if (!(w.x[j] >= 0 && w.x[j] <= 1 && w.y[j] >= 0 && w.y[j] <= 1)) inside = false;
            }
        }
        check(dark, "darkness in 0..1");
        check(flashOk, "flash in 0..1");
        check(inside, "drops stay in 0..1");
        check(flashed, "storm flashes");
        check(new Weather(Weather.RAIN, 1).wet() && new Weather(Weather.STORM, 1).wet() && !new Weather(Weather.DAY, 1).wet(), "wet");
        check(new Weather(Weather.SNOW, 1).snowy() && !new Weather(Weather.RAIN, 1).snowy(), "snowy");
        check(new Weather(Weather.DAY, 1).count == 0 && new Weather(Weather.RAIN, 1).count > 0, "drops only when it falls");

        Random r = new Random(42);
        boolean never = true;
        for (int i = 0; i < 500; i++) if (Weather.random(r, 5) == Weather.DAY) never = false;
        check(never, "chapter 5 never DAY");
        int day = 0;
        for (int i = 0; i < 500; i++) if (Weather.random(r, 1) == Weather.DAY) day++;
        check(day > 250, "chapter 1 mostly DAY (" + day + "/500)");
        boolean range = true;
        for (int ch = 1; ch <= 5; ch++) for (int i = 0; i < 200; i++) {
            int k = Weather.random(r, ch);
            if (k < 0 || k >= Weather.KINDS) range = false;
        }
        check(range, "random in range");

        boolean names = true;
        String ok = "[A-ZÀÁÂÃÉÊÍÓÔÕÚÇÑ ]+";
        for (int k = 0; k < Weather.KINDS; k++)
            for (String s : new String[] {Weather.namePt(k), Weather.nameEn(k), Weather.nameEs(k)})
                if (s == null || s.isEmpty() || !s.matches(ok)) names = false;
        check(names, "names valid");

        if (fails > 0) {
            System.out.println("WeatherTest FAILED");
            System.exit(1);
        }
        System.out.println("WeatherTest PASSED");
    }
}
