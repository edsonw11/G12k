package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Famous world landmarks drawn far away in the background of the journey: names (Portuguese, English, Spanish),
 * sizes and a random pick. Rules only, the drawing is in LandmarkArt.
 */
final class Landmarks {
    static final int EIFFEL_TOWER = 0, COLOSSEUM = 1, STATUE_OF_LIBERTY = 2, NEW_YORK_SKYLINE = 3, BIG_BEN = 4, PYRAMIDS = 5,
            CHRIST_REDEEMER = 6, LEANING_TOWER_PISA = 7, SYDNEY_OPERA = 8, TAJ_MAHAL = 9, GREAT_WALL = 10, MOUNT_FUJI = 11,
            SAGRADA_FAMILIA = 12, ARC_DE_TRIOMPHE = 13, WINDMILLS_HOLLAND = 14, GOLDEN_GATE = 15, COUNT = 16;

    private static final String[] PLACE = {
        "TORRE EIFFEL", "COLISEU", "ESTÁTUA DA LIBERDADE", "NOVA YORK", "BIG BEN", "PIRÂMIDES", "CRISTO REDENTOR",
        "TORRE DE PISA", "ÓPERA DE SYDNEY", "TAJ MAHAL", "GRANDE MURALHA", "MONTE FUJI", "SAGRADA FAMÍLIA",
        "ARCO DO TRIUNFO", "MOINHOS", "PONTE GOLDEN GATE"};
    private static final String[] CITY = {
        "PARIS", "ROMA", "NOVA YORK", "NOVA YORK", "LONDRES", "EGITO", "RIO DE JANEIRO", "PISA", "SYDNEY", "ÍNDIA", "CHINA",
        "JAPÃO", "BARCELONA", "PARIS", "HOLANDA", "SÃO FRANCISCO"};
    private static final String[] EN = {
        "THE EIFFEL TOWER IN PARIS", "THE COLOSSEUM IN ROME", "THE STATUE OF LIBERTY IN NEW YORK", "NEW YORK CITY",
        "BIG BEN IN LONDON", "THE PYRAMIDS IN EGYPT", "CHRIST THE REDEEMER IN RIO", "THE LEANING TOWER OF PISA",
        "THE OPERA HOUSE IN SYDNEY", "THE TAJ MAHAL IN INDIA", "THE GREAT WALL OF CHINA", "MOUNT FUJI IN JAPAN",
        "THE SAGRADA FAMILIA IN BARCELONA", "THE ARC DE TRIOMPHE IN PARIS", "THE WINDMILLS IN HOLLAND",
        "THE GOLDEN GATE BRIDGE"};
    private static final String[] ES = {
        "LA TORRE EIFFEL EN PARÍS", "EL COLISEO EN ROMA", "LA ESTATUA DE LA LIBERTAD EN NUEVA YORK", "NUEVA YORK",
        "EL BIG BEN EN LONDRES", "LAS PIRÁMIDES EN EGIPTO", "EL CRISTO REDENTOR EN RÍO", "LA TORRE DE PISA",
        "LA ÓPERA DE SÍDNEY", "EL TAJ MAHAL EN LA INDIA", "LA GRAN MURALLA EN CHINA", "EL MONTE FUJI EN JAPÓN",
        "LA SAGRADA FAMILIA EN BARCELONA", "EL ARCO DEL TRIUNFO EN PARÍS", "LOS MOLINOS EN HOLANDA",
        "EL PUENTE GOLDEN GATE"};
    private static final int[] W = {50, 90, 40, 100, 44, 108, 50, 40, 90, 80, 100, 80, 70, 56, 90, 112};
    private static final int[] H = {90, 44, 80, 70, 80, 50, 76, 62, 40, 60, 44, 50, 88, 56, 56, 62};

    private Landmarks() {
    }

    private static int ok(int id) {
        return Math.max(0, Math.min(COUNT - 1, id));
    }

    /** Portuguese name, upper case. */
    static String place(int id) {
        return PLACE[ok(id)];
    }

    /** Portuguese city or country, upper case. */
    static String city(int id) {
        return CITY[ok(id)];
    }

    /** English phrase for the voice. */
    static String en(int id) {
        return EN[ok(id)];
    }

    /** Spanish phrase for the voice. */
    static String es(int id) {
        return ES[ok(id)];
    }

    /** Width in virtual pixels at scale 1. */
    static int width(int id) {
        return W[ok(id)];
    }

    /** Height in virtual pixels at scale 1. */
    static int height(int id) {
        return H[ok(id)];
    }

    /** n different random ids (n is limited to 0..COUNT). */
    static int[] pick(Random r, int n) {
        n = Math.max(0, Math.min(COUNT, n));
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < COUNT; i++) all.add(i);
        Collections.shuffle(all, r);
        int[] out = new int[n];
        for (int i = 0; i < n; i++) out[i] = all.get(i);
        return out;
    }
}
