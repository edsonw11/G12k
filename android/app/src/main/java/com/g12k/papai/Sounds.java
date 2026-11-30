package com.g12k.papai;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;

/** Music (one track on foot, one for driving, one for flying), short effects and the engine loop. Everything stays silent while muted. */
final class Sounds {
    // same order as the Game.S_* constants
    private static final int[] RAW = {
        R.raw.sfx_coin, R.raw.sfx_fruit, R.raw.sfx_jump, R.raw.sfx_bump, R.raw.sfx_steal, R.raw.sfx_button,
        R.raw.sfx_green, R.raw.sfx_hooray, R.raw.sfx_boing, R.raw.sfx_stomp, R.raw.sfx_dash, R.raw.sfx_unlock,
        R.raw.sfx_honk, R.raw.sfx_skid, R.raw.sfx_break, R.raw.sfx_whoosh, R.raw.sfx_beep, R.raw.sfx_go,
        R.raw.sfx_ticket, R.raw.sfx_tweet, R.raw.sfx_talk_lo, R.raw.sfx_talk_hi, R.raw.sfx_doorbell, R.raw.sfx_meow,
        R.raw.sfx_crash, R.raw.sfx_ticket_police, R.raw.sfx_laugh,
    };
    private static final float[] VOLUME = {0.5f, 0.6f, 0.4f, 0.6f, 0.7f, 0.6f, 0.8f, 0.8f, 0.6f, 0.6f, 0.6f, 0.8f, 0.5f, 0.4f, 0.6f, 0.35f, 0.6f, 0.7f, 0.6f, 0.5f, 0.55f, 0.55f, 0.7f, 0.6f, 0.6f, 0.7f, 0.7f};

    private final SoundPool pool;
    private final int[] ids = new int[RAW.length];
    private final int engineId, sirenId;
    private final MediaPlayer[] music = new MediaPlayer[3];
    private int engineStream, sirenStream;
    private int track = 0;
    private boolean muted, resumed;

    Sounds(Context ctx) {
        voice = new Voice(ctx);
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attrs).build();
        for (int i = 0; i < RAW.length; i++) ids[i] = pool.load(ctx, RAW[i], 1);
        engineId = pool.load(ctx, R.raw.sfx_engine, 1);
        sirenId = pool.load(ctx, R.raw.sfx_siren, 1);
        music[0] = MediaPlayer.create(ctx, R.raw.music);
        music[1] = MediaPlayer.create(ctx, R.raw.music_drive);
        music[2] = MediaPlayer.create(ctx, R.raw.music_fly);
        for (MediaPlayer m : music) {
            if (m == null) continue;
            m.setLooping(true);
            m.setVolume(0.34f, 0.34f);
        }
    }

    void play(int sound) {
        if (!muted && resumed && sound >= 0 && sound < ids.length) pool.play(ids[sound], VOLUME[sound], VOLUME[sound], 1, 0, 1f);
    }

    /** Called every frame from the game thread: picks the music track and drives the engine sound. */
    void sync(boolean engine, float rate, int wantedTrack, boolean siren) {
        if (wantedTrack != track) {
            MediaPlayer old = music[track];
            if (old != null && old.isPlaying()) old.pause();
            track = wantedTrack;
            if (music[track] != null) music[track].seekTo(0);
            updateMusic();
        }
        boolean on = engine && !muted && resumed;
        if (on && engineStream == 0) engineStream = pool.play(engineId, 0.35f, 0.35f, 2, -1, rate);
        if (!on && engineStream != 0) {
            pool.stop(engineStream);
            engineStream = 0;
        }
        if (engineStream != 0) pool.setRate(engineStream, Math.max(0.5f, Math.min(2f, rate)));
        boolean wee = siren && !muted && resumed;
        if (wee && sirenStream == 0) sirenStream = pool.play(sirenId, 0.45f, 0.45f, 3, -1, 1f);
        if (!wee && sirenStream != 0) {
            pool.stop(sirenStream);
            sirenStream = 0;
        }
    }

    void setMuted(boolean value) {
        muted = value;
        updateMusic();
    }

    void onResume() {
        resumed = true;
        updateMusic();
    }

    void onPause() {
        resumed = false;
        if (engineStream != 0) {
            pool.stop(engineStream);
            engineStream = 0;
        }
        if (sirenStream != 0) {
            pool.stop(sirenStream);
            sirenStream = 0;
        }
        updateMusic();
    }

    private void updateMusic() {
        boolean should = resumed && !muted;
        for (int i = 0; i < music.length; i++) {
            MediaPlayer m = music[i];
            if (m == null) continue;
            boolean play = should && i == track;
            if (play && !m.isPlaying()) m.start();
            if (!play && m.isPlaying()) m.pause();
        }
    }

    private Voice voice;

    void say(String lang, String text) {
        if (voice != null) voice.say(lang, text, muted || !resumed);
    }

    /** A person talks: the text is spoken with the voice color of that person. */
    void say(String lang, String text, VoiceProfile who) {
        if (voice != null) voice.say(lang, text, muted || !resumed, who);
    }

    void release() {
        if (voice != null) voice.release();
        voice = null;
        pool.release();
        for (MediaPlayer m : music) if (m != null) m.release();
    }
}
