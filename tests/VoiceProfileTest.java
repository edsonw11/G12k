package com.g12k.papai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The 9 people sound different, every pitch and rate is playable, and the engine voice choice is deterministic. */
public final class VoiceProfileTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        if (!ok) {
            failures++;
            System.out.println("FAIL: " + what);
        }
    }

    private static VoicePicker.Option opt(int id, String name, String lang, String country, int q, int lat, boolean net, boolean missing) {
        return new VoicePicker.Option(id, name, lang, country, q, lat, net, missing);
    }

    public static void main(String[] args) {
        List<VoiceProfile> people = new ArrayList<>();
        people.add(VoiceProfile.person(VoiceProfile.BOY));
        for (int c = 0; c < 8; c++) people.add(VoiceProfile.person(c));
        check(people.size() == VoiceProfile.PEOPLE, "nine people");
        for (VoiceProfile p : people) {
            check(p.inRange(), p.name + " pitch and rate in range");
            check(p != VoiceProfile.NARRATOR, p.name + " is not the narrator");
        }
        people.add(VoiceProfile.NARRATOR);
        for (int i = 0; i < people.size(); i++) {
            for (int j = i + 1; j < people.size(); j++) {
                check(VoiceProfile.distance(people.get(i), people.get(j)) >= 0.1f,
                        people.get(i).name + " and " + people.get(j).name + " sound too alike");
            }
        }
        check(VoiceProfile.NARRATOR.inRange(), "narrator in range");
        VoiceProfile boy = VoiceProfile.person(VoiceProfile.BOY), papai = VoiceProfile.person(Game.C_PAPAI);
        VoiceProfile vovo = VoiceProfile.person(Game.C_VOVO), bia = VoiceProfile.person(Game.C_BIA);
        VoiceProfile mamae = VoiceProfile.person(Game.C_MAMAE), pedro = VoiceProfile.person(Game.C_PEDRO);
        check(boy.pitch > papai.pitch, "the kid is higher than dad");
        check(vovo.pitch < papai.pitch && vovo.rate < papai.rate, "grandpa is the deepest and slowest");
        for (VoiceProfile p : people) if (p != vovo && p != VoiceProfile.NARRATOR) check(vovo.pitch < p.pitch && vovo.rate <= p.rate, "grandpa below " + p.name);
        check(boy.rate >= 1.0f && pedro.rate > mamae.rate, "kids fast, mom calm");
        check(bia.pitch > mamae.pitch, "Bia is higher than mom");
        check(VoiceProfile.person(Game.C_TRIO) == VoiceProfile.NARRATOR && VoiceProfile.person(99) == VoiceProfile.NARRATOR, "unknown is neutral");

        // who says a bubble
        check(VoiceProfile.ofBubble(1, Game.C_VOVO) == boy, "bubble 1 is the boy");
        check(VoiceProfile.ofBubble(0, Game.C_VOVO) == vovo, "bubble 0 is the companion");
        check(VoiceProfile.ofBubble(0, Game.C_TRIO) == pedro, "the trio talks with Pedro");
        check(VoiceProfile.ofBubble(2, Game.C_TRIO) == bia, "bubble 2 is Bia");

        // the engine voices
        List<VoicePicker.Option> all = Arrays.asList(
                opt(0, "pt-br-x-low", "pt", "BR", 200, 300, false, false),
                opt(1, "pt-br-x-b", "pt", "BR", 400, 200, false, false),
                opt(2, "pt-br-x-a", "pt", "BR", 400, 200, false, false),
                opt(3, "pt-br-net", "pt", "BR", 500, 100, true, false),
                opt(4, "pt-br-gone", "pt", "BR", 500, 100, false, true),
                opt(5, "pt-pt-x", "pt", "PT", 500, 100, false, false),
                opt(6, "en-us-x", "en", "US", 400, 100, false, false));
        List<Integer> pt = VoicePicker.shortlist(all, "pt", "BR");
        check(pt.equals(Arrays.asList(2, 1)), "best group only, offline, installed, same country, ties by name: " + pt);
        check(VoicePicker.shortlist(all, "pt", "BR").equals(pt), "deterministic");
        check(VoicePicker.shortlist(all, "es", "ES").isEmpty(), "no voice for the language: empty");
        check(VoicePicker.pick(VoicePicker.shortlist(all, "es", "ES"), 3) == -1, "empty shortlist picks -1 (fall back)");
        check(VoicePicker.pick(pt, 0) == 2 && VoicePicker.pick(pt, 1) == 1 && VoicePicker.pick(pt, 2) == 2 && VoicePicker.pick(pt, -1) == 1, "slot wraps around");
        check(VoicePicker.shortlist(null, "pt", "BR").isEmpty(), "null list is safe");
        List<VoicePicker.Option> onlyOther = Arrays.asList(opt(0, "pt-pt", "pt", "PT", 300, 100, false, false));
        check(VoicePicker.shortlist(onlyOther, "pt", "BR").equals(Arrays.asList(0)), "other country is still used when it is the only one");
        // with one voice every person still gets it (the pitch and rate make the difference)
        for (VoiceProfile p : people) check(VoicePicker.pick(onlyOther.isEmpty() ? null : Arrays.asList(0), p.slot) == 0, p.name + " one voice");

        // bubbles are spoken once, with the right person
        Game g = new Game();
        CharacterTalk talk = new CharacterTalk();
        check(talk.poll(g).isEmpty(), "nothing to say on the title");
        g.companion = Game.C_MAMAE;
        g.speech.say(0, "AI, FILHO!", 1f);
        g.speech.say(1, "OI MAMAE", 1f);
        g.speech.update(0.016f);
        List<CharacterTalk.Cue> cues = talk.poll(g);
        check(cues.size() == 1 && cues.get(0).who == mamae && cues.get(0).text.equals("AI, FILHO!"), "mom's bubble in mom's voice");
        g.speech.update(0.016f);
        check(talk.poll(g).isEmpty(), "the same bubble is not spoken twice");
        g.speech.update(1f);
        g.speech.update(0.016f);
        cues = talk.poll(g);
        check(cues.size() == 1 && cues.get(0).who == boy, "the boy's bubble in the boy's voice");

        Game g2 = new Game();
        CharacterTalk talk2 = new CharacterTalk();
        g2.mode = Game.Mode.PICK;
        check(talk2.poll(g2).isEmpty(), "picking: nothing yet");
        g2.companion = Game.C_VOVO;
        g2.mode = Game.Mode.MAP;
        cues = talk2.poll(g2);
        check(cues.size() == 1 && cues.get(0).who == vovo && cues.get(0).text.equals(Companions.get(Game.C_VOVO).name), "the picked name in the picked voice");
        check(talk2.poll(g2).isEmpty(), "the name is said once");

        if (failures > 0) System.exit(1);
        System.out.println("VoiceProfileTest OK: 9 distinct voices, picker deterministic, bubbles voiced by person");
    }
}
