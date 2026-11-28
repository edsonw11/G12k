package com.g12k.papai;

/**
 * The harmless pranks of the trio. Each one has the same three beats: SETUP (sneak up, a glowing tap icon),
 * ACTION (one tap, a choice of two icons, or a short tap tap tap rhythm) and PAYOFF (a funny cartoon reaction,
 * everybody laughs, then the HIDE moment behind a bush).
 */
enum PrankKind {
    DOORBELL("VIZINHO", 1, false, Game.S_DOORBELL, "DIM DOM!", "QUEM É? NINGUÉM?!", "UMA CAMPAINHA!", "TOCA E CORRE!", "", ""),
    WHOOPEE("SENHOR DO BANCO", 1, false, Game.S_BOING, "PRRRT!", "UI! QUE BARULHO!", "UMA ALMOFADA DE PUM!", "SENTA AQUI, SENHOR!", "", ""),
    SPIDER("DONA PASSEANDO", 1, false, Game.S_TALK_HI, "AAAH!", "ARANHA DE BRINQUEDO!", "UMA ARANHA NO FIO!", "SOBE E DESCE!", "", ""),
    BALLOON("JARDINEIRO", 1, true, Game.S_BREAK, "SPLASH!", "ESTOU TODO MOLHADO!", "O JARDINEIRO!", "QUAL EU USO?", "BALÃO", "ESPUMA"),
    MIME("ESTÁTUA", 1, false, Game.S_WHOOSH, "FIIIU!", "A ESTÁTUA ESTÁ VIVA!", "UMA ESTÁTUA...", "ESPUMA NELA!", "", ""),
    CHALK("POMBOS", 3, false, Game.S_TWEET, "PRU PRU!", "UM MONSTRO! FUGIU!", "VAMOS DESENHAR!", "RISCA, RISCA, RISCA!", "", ""),
    SPRINKLER("SENHOR NA CADEIRA", 1, false, Game.S_WHOOSH, "CHUAAA!", "QUE FRESQUINHO!", "O REGADOR!", "LIGA O INTERRUPTOR!", "", "");

    final String victim;
    /** How many taps the action needs (the rhythm kinds ask for three). */
    final int taps;
    final boolean choice;
    final int sound;
    final String payoff, shout, planPedro, planBoy, choiceA, choiceB;

    PrankKind(String victim, int taps, boolean choice, int sound, String payoff, String shout, String planPedro, String planBoy,
              String choiceA, String choiceB) {
        this.victim = victim;
        this.taps = taps;
        this.choice = choice;
        this.sound = sound;
        this.payoff = payoff;
        this.shout = shout;
        this.planPedro = planPedro;
        this.planBoy = planBoy;
        this.choiceA = choiceA;
        this.choiceB = choiceB;
    }
}
