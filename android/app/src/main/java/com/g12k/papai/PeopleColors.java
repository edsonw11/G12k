package com.g12k.papai;

/** The hair, skin and shirt colors of the family, by Game.C_* (papai, mamae, vovo a, vovo b, vovo, tia, pedro, bia). No Android classes. */
final class PeopleColors {
    static final int[] HAIR = {0xFF28201C, 0xFFF0CE78, 0xFF1C1A1E, 0xFF54341F, 0xFFECECEC, 0xFF964228, 0xFF6E4628, 0xFF2A2030};
    static final int[] SKIN = {0xFFEAB288, 0xFFF6CCA6, 0xFFE0A07A, 0xFFF6CCA6, 0xFFE0A07A, 0xFFEAB288, 0xFFF6CCA6, 0xFFF6CCA6};
    /** Rash guard colors for the boys and men (0 for the women, who use SUIT). */
    static final int[] TOP = {0xFFE5484D, 0, 0, 0, 0xFF1FB5A8, 0, 0xFF8E5CE0, 0};
    static final int[] SUIT = {0, 0xFF1FB5A8, 0xFF8E5CE0, 0xFFE8784A, 0, 0xFFF08A2E, 0, 0xFFFF7FB0};

    private PeopleColors() {
    }

    /** Who (Game.C_*) is a woman or a girl. */
    static boolean woman(int who) {
        return who == Game.C_MAMAE || who == Game.C_VOVO_A || who == Game.C_VOVO_B || who == Game.C_TIA || who == Game.C_BIA;
    }
}
