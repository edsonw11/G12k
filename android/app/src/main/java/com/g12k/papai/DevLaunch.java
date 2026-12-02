package com.g12k.papai;

/**
 * Opens one screen straight from a launch extra in the -dev build, so an automated check can visit every screen in 16 and 32 bits
 * without tapping through the menus. Specs: "title", "pick", "map" (the phase saved) or "map:N",
 * "bonus:N", "stage:N", "drive:N", "moto" (a drive already riding the motorbike), "skate", "finale:N" (N 0 to 3: school entrance, party, credits, question) or "dive:boss" (the dive, already at the shark arena) or "secret:N" (the map of phase N with its secret doors showing). No Android classes.
 */
final class DevLaunch {
    static final int NONE = -1, TITLE = 0, PICK = 1, BONUS = 2, STAGE = 3, DRIVE = 4, SKATE = 5, MAP = 6, SECRET = 7, MOTO = 8, FINALE = 9, DIVE_BOSS = 10;

    private DevLaunch() {
    }

    /** {type, kind} for a spec, or {NONE, 0} when it is not understood. */
    static int[] parse(String spec) {
        if (spec == null) return new int[]{NONE, 0};
        String[] p = spec.trim().toLowerCase().split(":");
        int kind = 0;
        if (p[0].equals("dive") && p.length > 1 && p[1].equals("boss")) return new int[]{DIVE_BOSS, 0};
        if (p.length > 1) {
            try {
                kind = Integer.parseInt(p[1]);
            } catch (NumberFormatException e) {
                return new int[]{NONE, 0};
            }
        }
        switch (p[0]) {
            case "title": return new int[]{TITLE, 0};
            case "pick": return new int[]{PICK, 0};
            case "bonus": return new int[]{BONUS, kind};
            case "stage": return new int[]{STAGE, kind};
            case "drive": return new int[]{DRIVE, kind};
            case "moto": return new int[]{MOTO, Drive.CLASSIC_CAR};
            case "skate": return new int[]{SKATE, 0};
            case "map": return new int[]{MAP, kind};
            case "finale": return new int[]{FINALE, kind};
            case "secret": return new int[]{SECRET, kind};
            default: return new int[]{NONE, 0};
        }
    }

    /** Opens the screen; false when the spec is not understood. */
    static boolean apply(Game g, String spec) {
        int[] s = parse(spec);
        switch (s[0]) {
            case TITLE: return true;
            case PICK: g.mode = Game.Mode.PICK; return true;
            case BONUS: g.devPlayBonus(s[1]); return true;
            case STAGE: g.devPlayStage(s[1]); return true;
            case DRIVE: g.devPlayDrive(s[1]); return true;
            case MOTO: g.devPlayDrive(s[1], true); return true;
            case SKATE: g.devPlaySkate(); return true;
            case MAP: g.devOpenMap(s[1] > 0 ? s[1] : g.chapterNo); return true;
            case DIVE_BOSS: g.devPlayDiveBoss(); return true;
            case FINALE: g.devPlayFinale(s[1]); return true;
            case SECRET: g.devOpenSecretMap(s[1] > 0 ? s[1] : g.chapterNo); return true;
            default: return false;
        }
    }
}
