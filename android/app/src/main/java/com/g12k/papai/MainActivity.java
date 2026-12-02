package com.g12k.papai;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.window.OnBackInvokedDispatcher;

import com.g12k.papai.progress.LanguageChoice;
import com.g12k.papai.progress.ProgressStore;

import java.io.File;

/** Full screen, landscape, one view. No permissions, no network, no ads. */
public final class MainActivity extends Activity implements GameView.Host {
    private static final String PREFS = "papai", KEY_MUTED = "muted", KEY_HD = "hd", KEY_BEST = "best_chapter", KEY_CHAPTER = "chapter";
    /** The map flags of phase n are saved under KEY_FLAGS + n (bit i = node i); the coins under KEY_COINS. */
    private static final String KEY_FLAGS = "map_flags_", KEY_COINS = "coins";
    /** The secret doors played (bit i = node i of phase n) and the words completed that gave the keys. */
    private static final String KEY_DOORS = "secret_doors_", KEY_WORDS = "secret_words_";
    /** How often the game is checked for new progress to save (a flag, a phase, coins). */
    private static final long SAVE_CHECK_MS = 1000;

    private final Game game = new Game();
    private Sounds sounds;
    private GameView view;
    private String devScreen;
    private int savedVersion = -1;
    /** Saves as soon as a flag goes up, so closing the app (or a crash) never loses progress. */
    private final Runnable saveCheck = new Runnable() {
        @Override
        public void run() {
            if (game.saveVersion != savedVersion) save();
            if (view != null) view.postDelayed(this, SAVE_CHECK_MS);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        ProgressStore store = new SharedPrefsProgressStore(prefs);
        Lines.install(new LineCatalog(new AssetLineSource(getAssets()), LanguageChoice.read(store).code)); // the lines of the people: assets/lines
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        game.language = LanguageChoice.read(store);
        game.languageListener = lang -> { // the title chip: save the choice and read the lines of the new language at once
            lang.write(store);
            Lines.install(new LineCatalog(new AssetLineSource(getAssets()), lang.code));
        };
        game.goals.attachStore(store);
        game.muted = prefs.getBoolean(KEY_MUTED, false);
        game.hd = prefs.getBoolean(KEY_HD, false);
        game.dev = getResources().getBoolean(R.bool.dev_menu); // the -dev build for validation
        if (game.dev) prefs.edit().putInt(KEY_BEST, Chapter.COUNT).apply(); // every phase open in the -dev build
        game.bestChapter = Math.max(1, Math.min(Chapter.COUNT, prefs.getInt(KEY_BEST, 1)));
        game.chapterNo = Math.max(1, Math.min(game.bestChapter, prefs.getInt(KEY_CHAPTER, 1)));
        for (int n = 1; n <= Chapter.COUNT; n++) {
            game.flags[n] = prefs.getInt(KEY_FLAGS + n, 0);
            game.secretDoors.load(n, prefs.getInt(KEY_DOORS + n, 0));
            game.secretKeys.loadWordBits(n, prefs.getInt(KEY_WORDS + n, 0));
        }
        game.coins = Math.max(0, prefs.getInt(KEY_COINS, 0));
        savedVersion = game.saveVersion;
        if (game.dev && getIntent() != null) { // automated checks: adb shell am start -n ... --ei bits 32 --es screen bonus:3
            int bits = getIntent().getIntExtra("bits", 0);
            if (bits == 16 || bits == 32) game.hd = bits == 32;
            devScreen = getIntent().getStringExtra("screen");
        }
        sounds = new Sounds(this);
        sounds.setMuted(game.muted);
        view = new GameView(this, game, sounds, this);
        // the screen is built only once the surface gives the real width, or its backdrop would stop at the default 320
        if (devScreen != null) view.afterFirstSurface = () -> DevLaunch.apply(game, devScreen);
        if (game.dev) installNotes();
        setContentView(view);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, view::back);
        }
    }

    /** The -dev build only: notes saved in the app's own external folder (no permission), shared through NotesShareProvider. */
    private void installNotes() {
        File base = getExternalFilesDir(null);
        if (base == null) base = getFilesDir();
        NoteFiles files = new NoteFiles(new File(base, "notes"), System::currentTimeMillis);
        game.noteStore = files;
        String version = "?";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
            // the version stays unknown in the notes
        }
        view.noteSink = new DevNotesUi(this, files, game, version);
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
        view.removeCallbacks(saveCheck);
        view.postDelayed(saveCheck, SAVE_CHECK_MS);
    }

    @Override
    protected void onPause() {
        view.removeCallbacks(saveCheck);
        save();
        sounds.onPause();
        view.stop();
        super.onPause();
    }

    /** The phase reached, the map flags of every phase, the coins and the 16 / 32 bit choice. */
    private void save() {
        savedVersion = game.saveVersion;
        SharedPreferences.Editor e = getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putBoolean(KEY_HD, game.hd).putInt(KEY_BEST, game.bestChapter).putInt(KEY_CHAPTER, game.chapterNo)
                .putInt(KEY_COINS, game.coins);
        for (int n = 1; n <= Chapter.COUNT; n++) {
            e.putInt(KEY_FLAGS + n, game.flags[n]);
            e.putInt(KEY_DOORS + n, game.secretDoors.bits(n));
            e.putInt(KEY_WORDS + n, game.secretKeys.wordBits(n));
        }
        e.apply();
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
