package com.g12k.papai;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class LandmarksTest {
    static final String ALLOWED = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 !?:x+-.,'^~ÀÁÂÃÉÊÍÓÔÕÚÇÑ";
    static boolean failed;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed = true;
    }

    static boolean clean(String s) {
        if (s == null || s.trim().isEmpty()) return false;
        for (char ch : s.toCharArray()) if (ALLOWED.indexOf(ch) < 0) return false;
        return true;
    }

    public static void main(String[] args) {
        boolean names = true, sizes = true;
        for (int i = 0; i < Landmarks.COUNT; i++) {
            boolean n = clean(Landmarks.place(i)) && clean(Landmarks.city(i)) && clean(Landmarks.en(i)) && clean(Landmarks.es(i));
            if (!n) System.out.println("bad names at " + i);
            names &= n;
            int w = Landmarks.width(i), h = Landmarks.height(i);
            sizes &= w >= 36 && w <= 120 && h >= 30 && h <= 90;
        }
        check("names non empty and only font letters", names);
        check("sizes in range", sizes);
        Random r = new Random(7);
        boolean distinct = true;
        for (int n = 0; n <= Landmarks.COUNT; n++) {
            for (int t = 0; t < 20; t++) {
                int[] p = Landmarks.pick(r, n);
                Set<Integer> s = new HashSet<>();
                for (int id : p) s.add(id);
                distinct &= p.length == n && s.size() == n;
                for (int id : p) distinct &= id >= 0 && id < Landmarks.COUNT;
            }
        }
        check("pick gives n distinct valid ids for 0..COUNT", distinct);
        check("pick above COUNT is limited", Landmarks.pick(r, 99).length == Landmarks.COUNT);
        Set<Integer> first = new HashSet<>();
        for (int t = 0; t < 50; t++) first.add(Landmarks.pick(r, 1)[0]);
        check("pick varies", first.size() > 5);
        boolean themed = true;
        for (int i = 0; i < Landmarks.COUNT; i++) themed &= PlaceTheme.of(i) != null;
        check("every landmark has a place theme", themed);
        if (failed) {
            System.out.println("LandmarksTest FAILED");
            System.exit(1);
        }
        System.out.println("LandmarksTest PASSED");
    }
}
