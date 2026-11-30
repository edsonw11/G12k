package com.g12k.papai;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Says words aloud in English, Spanish or Portuguese with the phone's own text to speech (offline, no permission).
 * Picks the best quality offline voice of each language, speaks a bit slower and warmer for a small child, and queues
 * the words (one word never cuts the one before in the middle). When a language is missing the word is only shown.
 */
final class Voice {
    /** At most this many words wait in line: old ones are dropped so the voice never lags behind the game. */
    private static final int MAX_QUEUE = 3;

    private TextToSpeech tts;
    private boolean ready;
    /** For each language, the best group of engine voices (deterministic order): a character takes one by its slot. */
    private final Map<String, List<android.speech.tts.Voice>> best = new HashMap<>();
    private String lastText = "";
    private long lastAt;
    private int waiting;

    Voice(Context ctx) {
        try {
            tts = new TextToSpeech(ctx.getApplicationContext(), status -> {
                ready = status == TextToSpeech.SUCCESS;
                if (ready) pickVoices();
            });
        } catch (RuntimeException e) {
            tts = null; // no engine on this phone: the game is silent but never blocked
        }
    }

    private static Locale locale(String lang) {
        return "en".equals(lang) ? Locale.US : "es".equals(lang) ? Locale.forLanguageTag("es-ES") : Locale.forLanguageTag("pt-BR");
    }

    /** The clearest offline voices of each language (the phone default is often a low quality one). */
    private void pickVoices() {
        try {
            Set<android.speech.tts.Voice> set = tts.getVoices();
            if (set == null) return;
            List<android.speech.tts.Voice> all = new ArrayList<>(set);
            List<VoicePicker.Option> options = new ArrayList<>();
            for (int i = 0; i < all.size(); i++) {
                android.speech.tts.Voice v = all.get(i);
                Locale l = v.getLocale();
                if (l == null) continue;
                boolean missing = v.getFeatures() != null && v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED);
                options.add(new VoicePicker.Option(i, v.getName(), l.getLanguage(), l.getCountry(), v.getQuality(),
                        v.getLatency(), v.isNetworkConnectionRequired(), missing));
            }
            for (String lang : new String[]{"en", "es", "pt"}) {
                Locale want = locale(lang);
                List<android.speech.tts.Voice> group = new ArrayList<>();
                for (int id : VoicePicker.shortlist(options, want.getLanguage(), want.getCountry())) group.add(all.get(id));
                if (!group.isEmpty()) best.put(lang, group);
            }
        } catch (RuntimeException e) {
            best.clear(); // a broken engine: the plain language voice is used
        }
    }

    /** lang is "en", "es" or "pt". Narration: the neutral voice. */
    void say(String lang, String text, boolean muted) {
        say(lang, text, muted, VoiceProfile.NARRATOR);
    }

    /** Says the text with the voice color of a person. Never throws: a missing or broken engine is just silence. */
    void say(String lang, String text, boolean muted, VoiceProfile who) {
        if (!ready || muted || tts == null || text == null || text.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (text.equals(lastText) && now - lastAt < 1500) return; // the same word twice in a row is noise
        lastText = text;
        lastAt = now;
        try {
            VoiceProfile p = who == null ? VoiceProfile.NARRATOR : who;
            List<android.speech.tts.Voice> group = best.get(lang);
            int ok = TextToSpeech.SUCCESS;
            if (group != null && !group.isEmpty()) {
                ok = tts.setVoice(group.get(Math.floorMod(p.slot, group.size())));
            }
            if (group == null || group.isEmpty() || ok != TextToSpeech.SUCCESS) {
                ok = tts.setLanguage(locale(lang));
                if (ok == TextToSpeech.LANG_MISSING_DATA || ok == TextToSpeech.LANG_NOT_SUPPORTED) return;
            }
            tts.setSpeechRate(p.rate);
            tts.setPitch(p.pitch);
            if (!tts.isSpeaking()) waiting = 0;
            int mode = waiting >= MAX_QUEUE ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD;
            waiting = mode == TextToSpeech.QUEUE_FLUSH ? 1 : waiting + 1;
            tts.speak(text.toLowerCase(locale(lang)), mode, null, "w" + now);
        } catch (RuntimeException e) {
            // the engine died: the game goes on without voice
        }
    }

    void release() {
        if (tts != null) tts.shutdown();
        tts = null;
    }
}
