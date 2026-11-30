package com.g12k.papai;

/**
 * The harmless pranks of the trio. Each one has the same three beats: SETUP (sneak up, a glowing tap icon),
 * ACTION (one tap, a choice of two icons, or a short tap tap tap rhythm) and PAYOFF (a funny cartoon reaction,
 * everybody laughs, then the HIDE moment behind a bush).
 */
enum PrankKind {
    DOORBELL("VIZINHO", 1, false, Game.S_DOORBELL, "DIM DOM!", "prank.doorbell.shout", "prank.doorbell.plan_pedro", "prank.doorbell.plan_boy", "", ""),
    WHOOPEE("SENHOR DO BANCO", 1, false, Game.S_BOING, "PRRRT!", "prank.whoopee.shout", "prank.whoopee.plan_pedro", "prank.whoopee.plan_boy", "", ""),
    SPIDER("DONA PASSEANDO", 1, false, Game.S_TALK_HI, "AAAH!", "prank.spider.shout", "prank.spider.plan_pedro", "prank.spider.plan_boy", "", ""),
    BALLOON("JARDINEIRO", 1, true, Game.S_BREAK, "SPLASH!", "prank.balloon.shout", "prank.balloon.plan_pedro", "prank.balloon.plan_boy", "BALÃO", "ESPUMA"),
    MIME("ESTÁTUA", 1, false, Game.S_WHOOSH, "FIIIU!", "prank.mime.shout", "prank.mime.plan_pedro", "prank.mime.plan_boy", "", ""),
    CHALK("POMBOS", 3, false, Game.S_TWEET, "PRU PRU!", "prank.chalk.shout", "prank.chalk.plan_pedro", "prank.chalk.plan_boy", "", ""),
    SPRINKLER("SENHOR NA CADEIRA", 1, false, Game.S_WHOOSH, "CHUAAA!", "prank.sprinkler.shout", "prank.sprinkler.plan_pedro", "prank.sprinkler.plan_boy", "", "");

    final String victim;
    /** How many taps the action needs (the rhythm kinds ask for three). */
    final int taps;
    final boolean choice;
    final int sound;
    /** shout, planPedro and planBoy are keys of the lines files (Lines.get); payoff is a sound word shown over the victim. */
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
