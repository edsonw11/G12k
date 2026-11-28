package com.g12k.papai;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.HashMap;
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
    private final Map<String, android.speech.tts.Voice> best = new HashMap<>();
    private String lastText = "";
    private long lastAt;
    private int waiting;

    Voice(Context ctx) {
        tts = new TextToSpeech(ctx.getApplicationContext(), status -> {
            ready = status == TextToSpeech.SUCCESS;
            if (ready) pickVoices();
        });
    }

    private static Locale locale(String lang) {
        return "en".equals(lang) ? Locale.US : "es".equals(lang) ? Locale.forLanguageTag("es-ES") : Locale.forLanguageTag("pt-BR");
    }

    /** The clearest offline voice of each language (the phone default is often a low quality one). */
    private void pickVoices() {
        Set<android.speech.tts.Voice> all;
        try {
            all = tts.getVoices();
        } catch (RuntimeException e) {
            return;
        }
        if (all == null) return;
        for (String lang : new String[]{"en", "es", "pt"}) {
            Locale want = locale(lang);
            android.speech.tts.Voice pick = null;
            for (android.speech.tts.Voice v : all) {
                if (v.getLocale() == null || !v.getLocale().getLanguage().equals(want.getLanguage())) continue;
                if (v.isNetworkConnectionRequired()) continue;
                if (v.getFeatures() != null && v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
                boolean sameCountry = want.getCountry().equals(v.getLocale().getCountry());
                if (pick == null || score(v, sameCountry) > score(pick, want.getCountry().equals(pick.getLocale().getCountry()))) pick = v;
            }
            if (pick != null) best.put(lang, pick);
        }
    }

    private static int score(android.speech.tts.Voice v, boolean sameCountry) {
        return v.getQuality() + (sameCountry ? 1000 : 0) - v.getLatency();
    }

    /** lang is "en", "es" or "pt". */
    void say(String lang, String text, boolean muted) {
        if (!ready || muted || tts == null || text == null || text.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (text.equals(lastText) && now - lastAt < 1500) return; // the same word twice in a row is noise
        lastText = text;
        lastAt = now;
        android.speech.tts.Voice v = best.get(lang);
        int ok = v != null ? tts.setVoice(v) : tts.setLanguage(locale(lang));
        if (v == null && (ok == TextToSpeech.LANG_MISSING_DATA || ok == TextToSpeech.LANG_NOT_SUPPORTED)) return;
        tts.setSpeechRate(0.9f); // a bit slower for a small child
        tts.setPitch(1.08f); // a little brighter and friendlier
        if (!tts.isSpeaking()) waiting = 0;
        int mode = waiting >= MAX_QUEUE ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD;
        waiting = mode == TextToSpeech.QUEUE_FLUSH ? 1 : waiting + 1;
        tts.speak(text.toLowerCase(locale(lang)), mode, null, "w" + now);
    }

    void release() {
        if (tts != null) tts.shutdown();
        tts = null;
    }
}
