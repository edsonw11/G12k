package com.g12k.papai;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import java.util.Locale;

/**
 * Says words aloud in English, Spanish or Portuguese with the phone's own text to speech (offline, no permission).
 * When a language is missing on the phone the word is only shown on screen.
 */
final class Voice {
    private TextToSpeech tts;
    private boolean ready;

    Voice(Context ctx) {
        tts = new TextToSpeech(ctx.getApplicationContext(), status -> ready = status == TextToSpeech.SUCCESS);
    }

    /** lang is "en", "es" or "pt". */
    void say(String lang, String text, boolean muted) {
        if (!ready || muted || tts == null) return;
        Locale loc = "en".equals(lang) ? Locale.US : "es".equals(lang) ? Locale.forLanguageTag("es-ES") : Locale.forLanguageTag("pt-BR");
        int ok = tts.setLanguage(loc);
        if (ok == TextToSpeech.LANG_MISSING_DATA || ok == TextToSpeech.LANG_NOT_SUPPORTED) return;
        tts.setSpeechRate(0.85f); // a bit slower for a small child
        tts.speak(text.toLowerCase(loc), TextToSpeech.QUEUE_FLUSH, null, "w");
    }

    void release() {
        if (tts != null) tts.shutdown();
        tts = null;
    }
}
