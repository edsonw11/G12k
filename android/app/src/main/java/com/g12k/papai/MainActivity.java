package com.g12k.papai;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.window.OnBackInvokedDispatcher;

/** Full screen, landscape, one view. No permissions, no network, no ads. */
public final class MainActivity extends Activity implements GameView.Host {
    private static final String PREFS = "papai", KEY_MUTED = "muted", KEY_HD = "hd", KEY_BEST = "best_chapter", KEY_CHAPTER = "chapter";

    private final Game game = new Game();
    private Sounds sounds;
    private GameView view;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        game.muted = prefs.getBoolean(KEY_MUTED, false);
        game.hd = prefs.getBoolean(KEY_HD, false);
        game.dev = getResources().getBoolean(R.bool.dev_menu); // the -dev build for validation
        if (game.dev) prefs.edit().putInt(KEY_BEST, Chapter.COUNT).apply(); // every phase open in the -dev build
        game.bestChapter = Math.max(1, Math.min(Chapter.COUNT, prefs.getInt(KEY_BEST, 1)));
        game.chapterNo = Math.max(1, Math.min(game.bestChapter, prefs.getInt(KEY_CHAPTER, 1)));
        if (game.dev && getIntent() != null) { // automated checks: adb shell am start -n ... --ei bits 32 --es screen bonus:3
            int bits = getIntent().getIntExtra("bits", 0);
            if (bits == 16 || bits == 32) game.hd = bits == 32;
            DevLaunch.apply(game, getIntent().getStringExtra("screen"));
        }
        sounds = new Sounds(this);
        sounds.setMuted(game.muted);
        view = new GameView(this, game, sounds, this);
        setContentView(view);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, view::back);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        view.back(); // Android 12 and older
    }

    @Override
    protected void onResume() {
        super.onResume();
        immersive();
        sounds.onResume();
        view.start();
    }

    @Override
    protected void onPause() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit() // the phase reached and the 16 / 32 bit choice
                .putBoolean(KEY_HD, game.hd).putInt(KEY_BEST, game.bestChapter).putInt(KEY_CHAPTER, game.chapterNo).apply();
        sounds.onPause();
        view.stop();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        sounds.release();
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) immersive();
    }

    @Override
    public void onExitRequested() {
        finish();
    }

    @Override
    public void onMuteChanged(boolean muted) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_MUTED, muted).apply();
    }

    @SuppressWarnings("deprecation")
    private void immersive() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }
}
