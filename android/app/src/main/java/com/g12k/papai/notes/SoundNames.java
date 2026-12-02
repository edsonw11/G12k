package com.g12k.papai.notes;

import java.util.ArrayList;
import java.util.List;

/** A readable name for every sound effect, in the order of the S_ sound constants of the game (a test keeps the two in step). No Android classes. */
public final class SoundNames {
    public static final String[] NAMES = {
        "S_COIN: MOEDA", "S_FRUIT: FRUTA", "S_JUMP: PULO", "S_BUMP: BATIDA", "S_STEAL: ROUBO", "S_BUTTON: BOTAO",
        "S_GREEN: SINAL VERDE", "S_HOORAY: VITORIA", "S_BOING: BOING", "S_STOMP: PISAO", "S_DASH: ARRANCADA",
        "S_UNLOCK: DESBLOQUEIO", "S_HONK: BUZINA", "S_SKID: DERRAPADA", "S_BREAK: QUEBRA", "S_WHOOSH: VENTO",
        "S_BEEP: BIP", "S_GO: VAI", "S_TICKET: BILHETE", "S_TWEET: PASSARINHO", "S_TALK_LO: FALA GRAVE",
        "S_TALK_HI: FALA AGUDA", "S_DOORBELL: CAMPAINHA", "S_MEOW: MIAU", "S_CRASH: BATIDA FORTE",
        "S_POLICE: SIRENE CURTA", "S_LAUGH: RISADA"};

    private SoundNames() {
    }

    /** The constant name of a sound number ("S_COIN"). */
    public static String constant(int sound) {
        String n = NAMES[sound];
        return n.substring(0, n.indexOf(':'));
    }

    /** One SOUND row per effect. */
    public static List<PanelRow> rows() {
        List<PanelRow> out = new ArrayList<>();
        out.add(new PanelRow(PanelRow.Kind.HEADER, "", "EFEITOS SONOROS (" + NAMES.length + ")", "", -1));
        for (int i = 0; i < NAMES.length; i++) out.add(new PanelRow(PanelRow.Kind.SOUND, "sound:" + constant(i), constant(i), NAMES[i].substring(NAMES[i].indexOf(':') + 2), i));
        return out;
    }
}
