package com.g12k.papai;

/** Everybody on the picker, in the order of Game.C_*. */
final class Companions {
    static final Companion[] ALL = {
        new Companion("PAPAI", "FILHO", new String[]{"UHUU!", "BOA, FILHO!", "VOAAA!", "OPA!"}, 32, false, false, false),
        new Companion("MAMÃE", "FILHO", new String[]{"AI, FILHO!", "CUIDADO!", "DEVAGAR!", "TUDO BEM?"}, 32, false, false, false),
        new Companion("VOVÓ", "NETINHO", new String[]{"AI, MEU DEUS!", "MINHA NOSSA!", "DEVAGAR, MENINO!", "AI, AI, AI!"}, 34, true, false, false),
        new Companion("VOVÓ", "NETINHO", new String[]{"SOCORRO!", "CREDO, MENINO!", "NÃO CORRE!", "AI, MINHA NOSSA!"}, 25, true, false, false),
        new Companion("VOVÔ", "NETINHO", new String[]{"OPA, OPA!", "ISSO AÍ, CAMPEÃO!", "EITA!", "AI, MINHAS COSTAS!"}, 32, false, true, false),
        new Companion("TIA", "SOBRINHO", new String[]{"IRADO!", "UHUUL!", "VAMOS!", "UPS!"}, 32, false, false, false),
        new Companion("PEDRO", "PRIMO", new String[]{"ÉÉÉ!", "TOMA!", "CORRE!", "HAHAHA!"}, 24, false, false, true),
        new Companion("BIA", "PRIMO", new String[]{"UHUUL!", "TOMA ESSA!", "SUPER PODER!", "OPA!"}, 24, false, false, true),
        new Companion("PRIMOS", "PRIMO", new String[]{"BAGUNÇA!", "TOMA!", "CORRE, GENTE!", "HAHAHA!"}, 24, false, false, true, true, "OS 3"),
    };

    private Companions() {
    }

    static Companion get(int i) {
        return ALL[i];
    }
}
