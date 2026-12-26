package knot.android;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.media.AudioManager;
import android.opengl.GLSurfaceView;
import android.os.Build;
import android.os.Bundle;
import android.os.Vibrator;
import android.util.Log;
import android.view.Display;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.microedition.khronos.egl.EGL10;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.egl.EGLDisplay;
import javax.microedition.khronos.opengles.GL10;
import knot.audio.Sound;
import knot.game.App;
import knot.game.Platform;

/** The Android shell: one full-screen surface, touches, sound, vibration and the save file. */
public final class MainActivity extends Activity implements Platform {
    private static final String TAG = "Knothole";
    private GameView view;
    private Sound sound;
    private Speaker speaker;
    private Vibrator vibrator;
    private float refresh = 60;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams p = getWindow().getAttributes();
        fastestMode(p);
        if (Build.VERSION.SDK_INT >= 28) {
            // Draw beside the camera cut-out; the game keeps its signs clear of it.
            try { WindowManager.LayoutParams.class.getField("layoutInDisplayCutoutMode").setInt(p, 1); } catch (Exception e) { Log.w(TAG, "cutout", e); }
        }
        getWindow().setAttributes(p);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        sound = new Sound(asset("sounds.bin"));
        speaker = new Speaker(sound);
        view = new GameView(this);
        setContentView(view);
        fullScreen();
    }

    /** Asks for the highest refresh rate the screen offers at its current size. */
    private void fastestMode(WindowManager.LayoutParams p) {
        Display d = getWindowManager().getDefaultDisplay();
        Display.Mode now = d.getMode(), best = now;
        for (Display.Mode m : d.getSupportedModes())
            if (m.getPhysicalWidth() == now.getPhysicalWidth() && m.getPhysicalHeight() == now.getPhysicalHeight() && m.getRefreshRate() > best.getRefreshRate() + 1 && m.getRefreshRate() < 125) best = m;
        p.preferredDisplayModeId = best.getModeId();
        refresh = best.getRefreshRate();
    }

    private void fullScreen() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override public void onWindowFocusChanged(boolean has) { super.onWindowFocusChanged(has); if (has) fullScreen(); }

    @Override
    protected void onResume() {
        super.onResume();
        // The person's own music goes on; the game's tunes stay out of its way.
        sound.otherMusic = ((AudioManager) getSystemService(Context.AUDIO_SERVICE)).isMusicActive();
        speaker.start();
        view.onResume();
    }

    @Override
    protected void onPause() {
        // Saved on the drawing thread before it stops.
        view.leave();
        view.onPause();
        speaker.stop();
        super.onPause();
    }

    @Override public void onBackPressed() { view.push(GameView.BACK, 0, 0, 0); }

    // ---- What the game asks for ------------------------------------------------------------------------------

    private static byte[] all(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream o = new ByteArrayOutputStream(Math.max(1024, in.available()));
            byte[] b = new byte[16384];
            for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
            return o.toByteArray();
        } finally { in.close(); }
    }

    public byte[] asset(String n) {
        try { return all(getAssets().open(n)); } catch (IOException e) { throw new RuntimeException(n, e); }
    }

    public byte[] picture(String name, int[] size) {
        byte[] f = asset(name);
        BitmapFactory.Options q = new BitmapFactory.Options();
        q.inScaled = false;
        Bitmap b = BitmapFactory.decodeByteArray(f, 0, f.length, q);
        int w = size[0] = b.getWidth(), h = size[1] = b.getHeight();
        int[] row = new int[w];
        byte[] o = new byte[w * h * 3];
        for (int y = 0, n = 0; y < h; y++) {
            b.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) { int c = row[x]; o[n++] = (byte) (c >> 16); o[n++] = (byte) (c >> 8); o[n++] = (byte) c; }
        }
        b.recycle();
        return o;
    }

    public String load() {
        File f = new File(getFilesDir(), "save.txt");
        if (!f.exists()) return null;
        try { return new String(all(new FileInputStream(f)), "UTF-8"); } catch (IOException e) { Log.w(TAG, "load", e); return null; }
    }

    public void save(String text) {
        // Written beside the old file and swapped in, so a crash can never leave half a save.
        File f = new File(getFilesDir(), "save.txt"), t = new File(getFilesDir(), "save.new");
        try {
            FileOutputStream o = new FileOutputStream(t);
            try { o.write(text.getBytes("UTF-8")); o.getFD().sync(); } finally { o.close(); }
            if (!t.renameTo(f)) Log.w(TAG, "could not replace the save");
        } catch (IOException e) { Log.w(TAG, "save", e); }
    }

    private java.lang.reflect.Method oneShot, buzz;

    public void tick(float strength) {
        if (vibrator == null) return;
        long ms = 4 + Math.round(14 * strength);
        try {
            if (Build.VERSION.SDK_INT < 26) { vibrator.vibrate(ms); return; }
            if (oneShot == null) {
                Class<?> c = Class.forName("android.os.VibrationEffect");
                buzz = Vibrator.class.getMethod("vibrate", c);
                oneShot = c.getMethod("createOneShot", long.class, int.class);
            }
            buzz.invoke(vibrator, oneShot.invoke(null, ms, Math.max(1, Math.min(255, Math.round(40 + 200 * strength)))));
        } catch (Exception e) { vibrator = null; }
    }

    public void exit() { runOnUiThread(new Runnable() { public void run() { moveTaskToBack(true); } }); }

    // ---- The surface -----------------------------------------------------------------------------------------

    private final class GameView extends GLSurfaceView implements GLSurfaceView.Renderer {
        static final int BACK = 4;
        // Touches wait here from the moment they happen until the next frame starts.
        private static final int Q = 512;
        private final int[] kind = new int[Q], finger = new int[Q];
        private final float[] qx = new float[Q], qy = new float[Q];
        private int head, tail;
        private final Object lock = new Object();
        private volatile App game;
        private long last;
        private float scale = 1, slow, cutTop, cutBottom;
        private int sw, sh, frames;

        GameView(Context c) {
            super(c);
            setEGLContextClientVersion(3);
            setEGLConfigChooser(new Chooser());
            setPreserveEGLContextOnPause(true);
            setRenderer(this);
            setOnApplyWindowInsetsListener(new OnApplyWindowInsetsListener() {
                public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                    if (Build.VERSION.SDK_INT >= 28) try {
                        Object cut = WindowInsets.class.getMethod("getDisplayCutout").invoke(in);
                        final float t = cut == null ? 0 : (Integer) cut.getClass().getMethod("getSafeInsetTop").invoke(cut), l = cut == null ? 0 : (Integer) cut.getClass().getMethod("getSafeInsetBottom").invoke(cut);
                        queueEvent(new Runnable() { public void run() { cutTop = t; cutBottom = l; insets(); } });
                    } catch (Exception e) { Log.w(TAG, "insets", e); }
                    return in;
                }
            });
        }

        /** In the game's units, 400 to the width. */
        private void insets() {
            if (game == null || getWidth() <= 0) return;
            float k = 400f / getWidth();
            game.insets(Math.max(8, cutTop * k), Math.max(10, cutBottom * k));
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); fit(w, h); keepEdges(w, h); }

        /** Pulls can start or end near the edges, so the system's back swipe must not take them there. */
        private void keepEdges(int w, int h) {
            if (Build.VERSION.SDK_INT < 29) return;
            int e = (int) (64 * getResources().getDisplayMetrics().density), t = (int) (h * 0.45f);
            List<Rect> r = new ArrayList<Rect>();
            r.add(new Rect(0, t, e, h));
            r.add(new Rect(w - e, t, w, h));
            try { View.class.getMethod("setSystemGestureExclusionRects", List.class).invoke(this, r); } catch (Exception x) { Log.w(TAG, "edges", x); }
        }

        /** Very dense screens gain nothing from more than 1080 across; slower phones step down until play is smooth. */
        private void fit(int w, int h) {
            if (w <= 0 || h <= 0) return;
            float k = Math.min(1, 1080f / w) * scale;
            getHolder().setFixedSize(Math.round(w * k), Math.round(h * k));
        }

        void push(int k, int id, float x, float y) {
            synchronized (lock) {
                int n = (tail + 1) % Q;
                if (n == head) return;
                kind[tail] = k; finger[tail] = id; qx[tail] = x; qy[tail] = y;
                tail = n;
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int i = e.getActionIndex();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    // Every later movement is delivered at once instead of being held for the next frame.
                    requestUnbufferedDispatch(e);
                    push(App.DOWN, e.getPointerId(i), e.getX(i), e.getY(i));
                    break;
                case MotionEvent.ACTION_POINTER_DOWN: push(App.DOWN, e.getPointerId(i), e.getX(i), e.getY(i)); break;
                case MotionEvent.ACTION_MOVE: for (int k = 0; k < e.getPointerCount(); k++) push(App.MOVE, e.getPointerId(k), e.getX(k), e.getY(k)); break;
                case MotionEvent.ACTION_UP: case MotionEvent.ACTION_POINTER_UP: push(App.UP, e.getPointerId(i), e.getX(i), e.getY(i)); break;
                case MotionEvent.ACTION_CANCEL: push(App.CANCEL, 0, 0, 0); break;
                default:
            }
            return true;
        }

        private void drain(App g) {
            float r = getWidth() > 0 ? sw / (float) getWidth() : 1;
            while (true) {
                int k, id;
                float x, y;
                synchronized (lock) {
                    if (head == tail) return;
                    k = kind[head]; id = finger[head]; x = qx[head] * r; y = qy[head] * r;
                    head = (head + 1) % Q;
                }
                if (k == BACK) g.back(); else g.touch(k, id, x, y);
            }
        }

        void leave() {
            final App g = game;
            if (g == null) return;
            final CountDownLatch done = new CountDownLatch(1);
            queueEvent(new Runnable() { public void run() { try { g.pause(); } finally { done.countDown(); } } });
            try { done.await(700, TimeUnit.MILLISECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }

        public void onSurfaceCreated(GL10 gl, EGLConfig c) {
            // The system may take the graphics memory back while we are away: then only the pictures are made again.
            App g = game == null ? new App(MainActivity.this, sound) : game;
            g.created(new AndroidGl());
            game = g;
            last = 0;
        }

        public void onSurfaceChanged(GL10 gl, int w, int h) {
            sw = w; sh = h;
            game.resized(w, h);
            insets();
            slow = 0; frames = -30;
            if (Build.VERSION.SDK_INT >= 30) try { Surface.class.getMethod("setFrameRate", float.class, int.class).invoke(getHolder().getSurface(), refresh, 0); } catch (Exception e) { Log.w(TAG, "rate", e); }
        }

        public void onDrawFrame(GL10 gl) {
            long now = System.nanoTime();
            float dt = last == 0 ? 1 / refresh : (now - last) / 1e9f;
            last = now;
            watch(dt);
            // Frames are shown on screen refreshes, so round the measured time to whole refreshes.
            float per = 1 / refresh, n = Math.round(dt / per);
            if (n >= 1 && n <= 4 && Math.abs(dt - n * per) < per * 0.35f) dt = n * per;
            drain(game);
            game.frame(dt);
        }

        /** Draws fewer pixels if this phone cannot hold about 52 frames a second. */
        private void watch(float dt) {
            if (dt > 0.2f || scale < 0.6f) return;
            if (++frames <= 0) return;
            slow += dt;
            if (frames < 150) return;
            float each = slow / frames;
            slow = 0; frames = 0;
            if (each < 1 / 52f) return;
            scale -= 0.14f;
            post(new Runnable() { public void run() { fit(getWidth(), getHeight()); } });
        }
    }

    /** Four-sample smoothing, or the nearest thing the phone has. */
    private static final class Chooser implements GLSurfaceView.EGLConfigChooser {
        public EGLConfig chooseConfig(EGL10 egl, EGLDisplay d) {
            for (int[] t : new int[][]{{24, 4}, {16, 4}, {24, 2}, {24, 0}, {16, 0}}) {
                int[] want = {EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, t[0], EGL10.EGL_SAMPLE_BUFFERS, t[1] > 0 ? 1 : 0,
                    EGL10.EGL_SAMPLES, t[1], EGL10.EGL_RENDERABLE_TYPE, 0x40, EGL10.EGL_NONE};
                int[] n = new int[1];
                EGLConfig[] c = new EGLConfig[64];
                if (!egl.eglChooseConfig(d, want, c, 64, n) || n[0] == 0) continue;
                // Ten-bit and see-through modes come first on some phones: take plain 8-bit colour when there is one.
                for (int i = 0; i < n[0]; i++) if (get(egl, d, c[i], EGL10.EGL_RED_SIZE) == 8 && get(egl, d, c[i], EGL10.EGL_ALPHA_SIZE) == 0) return c[i];
                for (int i = 0; i < n[0]; i++) if (get(egl, d, c[i], EGL10.EGL_RED_SIZE) == 8) return c[i];
                return c[0];
            }
            throw new RuntimeException("This phone has no suitable graphics mode");
        }

        private static int get(EGL10 egl, EGLDisplay d, EGLConfig c, int what) {
            int[] v = new int[1];
            return egl.eglGetConfigAttrib(d, c, what, v) ? v[0] : 0;
        }
    }
}
