package com.g12k.papai;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns what the game shows as a person talking (speech bubbles, the name chosen on the picker) into
 * lines to speak aloud with the voice color of that person. Pure: the view only plays the cues it gets.
 */
final class CharacterTalk {
    /** One thing to say: Portuguese text and who says it. */
    static final class Cue {
        final String text;
        final VoiceProfile who;

        Cue(String text, VoiceProfile who) {
            this.text = text;
            this.who = who;
        }
    }

    private Speech.Line lastLine;
    private Game.Mode lastMode;

    /** Call once per frame: returns the new cues (usually none). Every bubble line and every pick is spoken once. */
    List<Cue> poll(Game game) {
        List<Cue> cues = new ArrayList<>();
        if (game == null) return cues;
        if (lastMode == Game.Mode.PICK && game.mode != Game.Mode.PICK && game.companion >= 0 && game.companion < Companions.ALL.length) {
            cues.add(new Cue(Companions.get(game.companion).name, VoiceProfile.ofBubble(0, game.companion)));
        }
        lastMode = game.mode;
        Speech.Line line = game.currentLine();
        if (line != null && line.started && line != lastLine) {
            lastLine = line;
            cues.add(new Cue(line.text, VoiceProfile.ofBubble(line.who, game.companion)));
        }
        return cues;
    }
}
