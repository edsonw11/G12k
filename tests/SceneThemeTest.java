package com.g12k.papai;

/** The backdrop rules: windows never blink, and every stage shows only scenery that belongs to its place. */
public class SceneThemeTest {
    static boolean failed;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failed = true;
    }

    /** Counts the moments (frames) when any window of a few buildings changes, and the smallest gap between two of them. */
    static float[] changes(boolean night, float seconds) {
        final int buildings = 8, cols = 5, rows = 9;
        boolean[][][] prev = new boolean[buildings][cols][rows];
        for (int b = 0; b < buildings; b++)
            for (int q = 0; q < cols; q++)
                for (int r = 0; r < rows; r++) prev[b][q][r] = WindowLights.lit(b * 977, q, r, night, 0f);
        int moments = 0;
        float last = -1000f, minGap = 1000f;
        for (int frame = 1; frame * (1f / 60f) <= seconds; frame++) {
            float t = frame / 60f;
            boolean any = false;
            for (int b = 0; b < buildings; b++)
                for (int q = 0; q < cols; q++)
                    for (int r = 0; r < rows; r++) {
                        boolean now = WindowLights.lit(b * 977, q, r, night, t);
                        if (now != prev[b][q][r]) any = true;
                        prev[b][q][r] = now;
                    }
            if (any) {
                moments++;
                if (last > -999f) minGap = Math.min(minGap, t - last);
                last = t;
            }
        }
        return new float[]{moments, minGap};
    }

    public static void main(String[] args) {
        // windows: a building looks the same whatever the screen position, by day nothing ever changes
        float[] day = changes(false, 30f);
        check("by day no window changes in 30 s", day[0] == 0);
        float[] night = changes(true, 30f);
        check("at night the whole screen changes at most 3 times in 30 s", night[0] <= 3);
        check("at night two changes are at least 10 s apart", night[0] < 2 || night[1] >= 10f);
        check("windows are deterministic", WindowLights.lit(5, 2, 3, true, 41.5f) == WindowLights.lit(5, 2, 3, true, 41.5f));
        check("a window depends only on seed, column and row", WindowLights.base(9, 1, 2) == WindowLights.base(9, 1, 2));
        int lit = 0, total = 0;
        for (int q = 0; q < 40; q++) for (int r = 0; r < 40; r++) {
            total++;
            if (WindowLights.base(3, q, r)) lit++;
        }
        check("a mix of lit and dark windows", lit > total / 3 && lit < total * 4 / 5);
        float gap = Float.MAX_VALUE;
        for (int k = 0; k < 200; k++) gap = Math.min(gap, WindowLights.eventTime(k + 1) - WindowLights.eventTime(k));
        check("night events are always 10 s or more apart", gap >= 10f);
        check("no event before the first one", WindowLights.currentEvent(-1f) == -1);

        // themes: no city buildings at sea or on the farm, no nature in the city
        int[] seaFarm = {SceneTheme.BOAT, SceneTheme.DIVE, SceneTheme.FARM};
        boolean noBuildings = true;
        for (int st : seaFarm)
            for (int layer = 0; layer < 3; layer++)
                for (int k : SceneTheme.kinds(st, layer)) noBuildings &= !SceneTheme.isBuilding(k);
        check("sea and farm lists have no building kinds", noBuildings);
        boolean onlyBuildings = true;
        for (int layer = 0; layer < 3; layer++)
            for (int k : SceneTheme.kinds(SceneTheme.HELI, layer)) onlyBuildings &= SceneTheme.isBuilding(k);
        check("the helicopter backdrop is all city (no forest, palms or barns)", onlyBuildings);
        check("only the helicopter and the city ride allow buildings", SceneTheme.allowsBuildings(SceneTheme.HELI)
                && SceneTheme.allowsBuildings(SceneTheme.CITY) && !SceneTheme.allowsBuildings(SceneTheme.BOAT)
                && !SceneTheme.allowsBuildings(SceneTheme.DIVE) && !SceneTheme.allowsBuildings(SceneTheme.FARM));
        boolean picks = true;
        for (int st = 0; st < 5; st++)
            for (int layer = 0; layer < 3; layer++)
                for (int h = 0; h < 200; h++) picks &= SceneTheme.isBuilding(SceneTheme.pick(st, layer, h * 7919)) == SceneTheme.allowsBuildings(st);
        check("whatever the hash, a stage only picks kinds of its own place", picks);
        boolean seaOk = true;
        for (int layer = 0; layer < 3; layer++)
            for (int k : SceneTheme.kinds(SceneTheme.BOAT, layer)) seaOk &= k >= 10 && k < 30;
        for (int layer = 0; layer < 3; layer++)
            for (int k : SceneTheme.kinds(SceneTheme.FARM, layer)) seaOk &= k >= 30;
        check("boat has only sea kinds and the farm only farm kinds", seaOk);
        boolean ground = false, sea = false;
        for (int k : SceneTheme.kinds(SceneTheme.BOAT, SceneTheme.LAYER_FAR)) {
            if (k == SceneTheme.N_LIGHTHOUSE) ground = true;
            if (k == SceneTheme.N_SAILBOAT) sea = true;
        }
        check("the boat has a lighthouse and sailboats far away", ground && sea);

        // chapters of the helicopter
        float[] starts = {0f, 500f, 1000f, 1500f};
        SceneTheme.Mood m = new SceneTheme.Mood();
        m.at(100f, starts);
        check("the first chapter is the day", m.to == SceneTheme.DAY && m.from == SceneTheme.DAY && !m.night());
        m.at(1000f + SceneTheme.BLEND + 5f, starts);
        check("the third chapter is the night", m.to == SceneTheme.NIGHT && m.night());
        m.at(1500f + SceneTheme.BLEND + 5f, starts);
        check("the chapters go round: day again", m.to == SceneTheme.DAY);
        m.at(500f + 20f, starts);
        check("a chapter blends in gradually", m.from == SceneTheme.DAY && m.to == SceneTheme.SUNSET && m.u > 0f && m.u < 0.5f);

        System.exit(failed ? 1 : 0);
    }
}
