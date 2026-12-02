package com.g12k.papai;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Build;
import android.util.Log;
import android.view.DisplayCutout;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.WindowInsets;

/** The game loop: fixed 60 Hz updates, draws a 180 pixel tall image and scales it to the screen. */
@SuppressLint("ViewConstructor")
final class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    interface Host {
        void onExitRequested();

        void onMuteChanged(boolean muted);
    }

    /** The -dev build only: receives a NOTA request with the frame as it was drawn, and the ask to share the notes. Called on the UI thread. */
    interface NoteSink {
        void onNote(com.g12k.papai.notes.NoteContext context, Bitmap frame);

        void onShare();
    }

    NoteSink noteSink;

    private static final float STEP = 1f / 60f;
    private static final int DOWN = 0, UP = 1, BACK = 2, MOVE = 3, CANCEL = 4, RESET = 5;

    private final Game game;
    private final Renderer renderer;
    private final Sounds sounds;
    private final CharacterTalk talk = new CharacterTalk();
    private final Host host;
    private final Paint scale = new Paint();
    private final Rect dst = new Rect();
    private final int[] queue = new int[64];
    private final int[] qid = new int[64];
    private final float[] qx = new float[64];
    private final float[] qy = new float[64];
    private int queued;

    private Thread thread;
    private volatile boolean running;
    private Bitmap low;
    private Canvas lowCanvas;
    private int frameK;
    private int screenW, screenH, cutL, cutR;
    private int frames;
    private long drawNanos, sceneNanos, statsAt = System.nanoTime();

    GameView(Context ctx, Game game, Sounds sounds, Host host) {
        super(ctx);
        this.game = game;
        this.sounds = sounds;
        this.host = host;
        this.renderer = new Renderer(ctx.getResources());
        scale.setFilterBitmap(false);
        getHolder().addCallback(this);
        setFocusable(true);
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= 28) {
            DisplayCutout cut = insets.getDisplayCutout();
            cutL = cut == null ? 0 : cut.getSafeInsetLeft();
            cutR = cut == null ? 0 : cut.getSafeInsetRight();
        }
        return super.onApplyWindowInsets(insets);
    }

    // ------------------------------------------------------------------ surface

    /** Work that needs the real screen width (the dev launch of a given screen), run once when the surface is first sized. */
    Runnable afterFirstSurface;

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
        synchronized (this) {
            screenW = w;
            screenH = h;
            int vw = Math.round(Game.H * (float) w / h);
            vw = Math.max(240, Math.min(420, vw));
            game.viewW = vw;
            if (afterFirstSurface != null) {
                Runnable r = afterFirstSurface;
                afterFirstSurface = null;
                r.run();
            }
            frame();
            float k = (float) vw / w;
            game.safeL = Math.round(cutL * k);
            game.safeR = Math.round(cutR * k);
        }
        start();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        stop();
    }

    void start() {
        if (running || low == null) return;
        running = true;
        thread = new Thread(this, "game");
        thread.start();
    }

    void stop() {
        running = false;
        if (thread != null) {
            try {
                thread.join(500);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            thread = null;
        }
    }

    // ------------------------------------------------------------------ input (UI thread -> game thread)

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int i = e.getActionIndex();
        if (action == MotionEvent.ACTION_DOWN) { // a new touch starts with no finger down: forget any finger whose release was lost
            push(RESET, 0, 0, 0);
            push(DOWN, e.getPointerId(i), e.getX(i), e.getY(i));
        } else if (action == MotionEvent.ACTION_POINTER_DOWN) {
            push(DOWN, e.getPointerId(i), e.getX(i), e.getY(i));
        } else if (action == MotionEvent.ACTION_MOVE) {
            for (int k = 0; k < e.getPointerCount(); k++) push(MOVE, e.getPointerId(k), e.getX(k), e.getY(k));
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
            push(UP, e.getPointerId(i), e.getX(i), e.getY(i)); // one finger of two lifts: the other stays down
        } else if (action == MotionEvent.ACTION_CANCEL) {
            push(CANCEL, 0, 0, 0);
        }
        return true;
    }

    void back() {
        push(BACK, 0, 0, 0);
    }

    private synchronized void push(int type, int id, float x, float y) {
        float vx = screenW == 0 ? 0 : x * game.viewW / screenW;
        float vy = screenH == 0 ? 0 : y * Game.H / screenH;
        if (type == MOVE) { // keep only the latest position of each finger
            for (int i = queued - 1; i >= 0 && queue[i] == MOVE; i--) {
                if (qid[i] == id) {
                    qx[i] = vx;
                    qy[i] = vy;
                    return;
                }
            }
        }
        if (queued == queue.length) return;
        queue[queued] = type;
        qid[queued] = id;
        qx[queued] = vx;
        qy[queued] = vy;
        queued++;
    }

    private synchronized void drainInput() {
        boolean wasMuted = game.muted;
        for (int i = 0; i < queued; i++) {
            if (queue[i] == DOWN) {
                game.touchDown(qid[i], qx[i], qy[i]);
            } else if (queue[i] == UP) {
                game.touchUp(qid[i], qx[i], qy[i]);
            } else if (queue[i] == MOVE) {
                game.touchMove(qid[i], qx[i], qy[i]);
            } else if (queue[i] == CANCEL) {
                game.touchCancel();
            } else if (queue[i] == RESET) {
                game.touch.clear();
            } else if (game.onBack()) {
                post(host::onExitRequested);
            }
        }
        queued = 0;
        if (wasMuted != game.muted) {
            sounds.setMuted(game.muted);
            final boolean m = game.muted;
            post(() -> host.onMuteChanged(m));
        }
    }

    // ------------------------------------------------------------------ loop

    @Override
    public void run() {
        long last = System.nanoTime();
        float acc = 0;
        while (running) {
            long now = System.nanoTime();
            acc += Math.min(0.1f, (now - last) / 1e9f);
            last = now;
            drainInput();
            while (acc >= STEP) {
                game.update(STEP);
                acc -= STEP;
            }
            for (int s : game.sounds) sounds.play(s);
            game.sounds.clear();
            for (String[] v : game.voice) sounds.say(v[0], v[1]);
            for (CharacterTalk.Cue c : talk.poll(game)) sounds.say(Lines.catalog().language(), c.text, c.who);
            game.voice.clear();
            sounds.sync(game.engineOn(), game.engineRate(), game.musicTrack(), game.sirenOn());
            frames++;
            if (now - statsAt > 10_000_000_000L) { // a line every 10 s in logcat, to check the speed on a real phone
                Log.i("PapaiEscola", "fps=" + frames / 10 + String.format(java.util.Locale.ROOT, " frame_ms=%.1f scene_ms=%.1f",
                        drawNanos / 1e6 / Math.max(1, frames), sceneNanos / 1e6 / Math.max(1, frames)));
                sceneNanos = 0;
                frames = 0;
                drawNanos = 0;
                statsAt = now;
            }
            long drawStart = System.nanoTime();
            render();
            drawNanos += System.nanoTime() - drawStart;
            deliverNotes();
            long spare = 16_000_000L - (System.nanoTime() - now);
            if (spare > 1_000_000L) {
                try {
                    Thread.sleep(spare / 1_000_000L);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }
    }

    /** A NOTA tap or a share ask of the -dev build: the frame just drawn is copied and handed to the app on the UI thread. */
    private void deliverNotes() {
        final NoteSink sink = noteSink;
        com.g12k.papai.notes.NoteContext n = game.devNotes.take();
        boolean share = game.devNotes.takeShare();
        if (sink == null) return;
        if (n != null) {
            final Bitmap shot;
            synchronized (this) {
                shot = low == null ? null : low.copy(Bitmap.Config.ARGB_8888, false);
            }
            final com.g12k.papai.notes.NoteContext ctx = n;
            post(() -> sink.onNote(ctx, shot));
        }
        if (share) post(sink::onShare);
    }

    /**
     * The image the game draws into: 180 pixels tall, twice that with the smoother sprites of the 32 bit look, and
     * four times that on the close up screens (title, routine) where the big cartoon boy shows his face.
     */
    private void frame() {
        int k = game.detail();
        if (low != null && low.getWidth() == game.viewW * k && frameK == k) return;
        low = Bitmap.createBitmap(game.viewW * k, Game.H * k, Bitmap.Config.ARGB_8888);
        lowCanvas = k > 1 ? new HdCanvas(low) : new Canvas(low);
        frameK = k;
    }

    private void render() {
        SurfaceHolder holder = getHolder();
        Canvas c = null;
        try {
            c = Build.VERSION.SDK_INT >= 26 ? holder.lockHardwareCanvas() : holder.lockCanvas();
            if (c == null) return;
            synchronized (this) {
                long t0 = System.nanoTime();
                frame();
                lowCanvas.save();
                if (frameK > 1) lowCanvas.scale(frameK, frameK);
                renderer.draw(lowCanvas, game);
                lowCanvas.restore();
                sceneNanos += System.nanoTime() - t0;
                dst.set(0, 0, c.getWidth(), c.getHeight());
                c.drawBitmap(low, null, dst, scale);
            }
        } catch (IllegalStateException | IllegalArgumentException ignored) {
            // the surface went away between frames: the next surfaceChanged restarts the loop
        } finally {
            if (c != null) {
                try {
                    holder.unlockCanvasAndPost(c);
                } catch (IllegalStateException | IllegalArgumentException ignored) {
                    // same as above
                }
            }
        }
    }
}
