package kickabout.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Rect;
import android.opengl.GLSurfaceView;
import android.os.Build;
import android.os.Bundle;
import android.os.Vibrator;
import android.text.InputFilter;
import android.text.InputType;
import android.util.Log;
import android.view.Display;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;

import javax.microedition.khronos.egl.EGL10;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.egl.EGLDisplay;
import javax.microedition.khronos.opengles.GL10;

import kickabout.Game;
import kickabout.Platform;

/** One full-screen surface. Touches go straight from the system to the next frame. */
public final class MainActivity extends Activity implements Platform {
    interface Files { byte[] asset(String name); }

    private GameView view;
    private PhoneSound sound;
    private Vibrator vibrator;
    private float refresh = 60;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams p = getWindow().getAttributes();
        fastestMode(p);
        if (Build.VERSION.SDK_INT >= 28) {
            // Draw beside the camera cut-out; the game keeps its controls clear of it.
            try { WindowManager.LayoutParams.class.getField("layoutInDisplayCutoutMode").setInt(p, 1); } catch (Exception e) { Log.w("Kickabout", "cutout", e); }
        }
        getWindow().setAttributes(p);
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        sound = new PhoneSound(this, new Files() { public byte[] asset(String n) { return MainActivity.this.asset(n); } });
        view = new GameView(this);
        setContentView(view);
        immersive();
    }

    /** Ask for the highest refresh rate the screen offers at its current size. */
    private void fastestMode(WindowManager.LayoutParams p) {
        Display d = getWindowManager().getDefaultDisplay();
        Display.Mode now = d.getMode(), best = now;
        for (Display.Mode m : d.getSupportedModes())
            if (m.getPhysicalWidth() == now.getPhysicalWidth() && m.getPhysicalHeight() == now.getPhysicalHeight() && m.getRefreshRate() > best.getRefreshRate() + 1 && m.getRefreshRate() < 125) best = m;
        p.preferredDisplayModeId = best.getModeId();
        refresh = best.getRefreshRate();
    }

    private void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) immersive();
    }

    @Override protected void onResume() { super.onResume(); sound.resume(); view.onResume(); view.focus(true); }

    @Override protected void onPause() {
        // Save on the drawing thread before it stops, and wait for it.
        view.focus(false);
        view.onPause();
        sound.pause();
        super.onPause();
    }

    @Override protected void onDestroy() { sound.close(); super.onDestroy(); }
    @Override public void onBackPressed() { view.push(GameView.BACK, 0, 0, 0); }

    // ------------------------------------------------------------ Platform

    static byte[] all(InputStream in) throws IOException {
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

    private static final Charset UTF8 = Charset.forName("UTF-8");

    public String load(String key) {
        File f = new File(getFilesDir(), key + ".txt");
        if (!f.exists()) return null;
        try { return new String(all(new FileInputStream(f)), UTF8); } catch (IOException e) { Log.w("Kickabout", "load " + key, e); return null; }
    }

    public void save(String key, String value) {
        // Written beside the old file and swapped in, so a crash can never leave half a save.
        File f = new File(getFilesDir(), key + ".txt"), t = new File(getFilesDir(), key + ".new");
        try {
            FileOutputStream o = new FileOutputStream(t);
            try { o.write(value.getBytes(UTF8)); o.getFD().sync(); } finally { o.close(); }
            if (!t.renameTo(f)) Log.w("Kickabout", "could not replace " + key);
        } catch (IOException e) { Log.w("Kickabout", "save " + key, e); }
    }

    public void sound(int id, float v, float pitch) { sound.play(id, v, pitch); }
    public void loop(int layer, float v) { sound.loop(layer, v); }

    private java.lang.reflect.Method oneShot, buzz;

    public void vibrate(int ms, int strength) {
        if (vibrator == null) return;
        try {
            if (oneShot == null) {
                Class<?> c = Class.forName("android.os.VibrationEffect");
                buzz = Vibrator.class.getMethod("vibrate", c);
                oneShot = c.getMethod("createOneShot", long.class, int.class);
            }
            buzz.invoke(vibrator, oneShot.invoke(null, (long) ms, Math.max(1, Math.min(255, strength))));
        } catch (Exception e) { vibrator = null; }
    }

    public void askText(final String title, final String value, final int max) {
        runOnUiThread(new Runnable() {
            public void run() {
                final EditText e = new EditText(MainActivity.this);
                e.setText(value);
                e.setSelectAllOnFocus(true);
                e.setSingleLine(true);
                e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
                e.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_ACTION_DONE);
                e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
                FrameLayout f = new FrameLayout(MainActivity.this);
                int pad = (int) (20 * getResources().getDisplayMetrics().density);
                f.setPadding(pad, pad / 2, pad, 0);
                f.addView(e);
                AlertDialog d = new AlertDialog.Builder(MainActivity.this).setTitle(title).setView(f).setNegativeButton("Cancel", null)
                    .setPositiveButton("OK", new DialogInterface.OnClickListener() { public void onClick(DialogInterface x, int w) { view.text(e.getText().toString()); } }).create();
                if (d.getWindow() != null) d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
                d.show();
                e.requestFocus();
            }
        });
    }

    public void quit() { runOnUiThread(new Runnable() { public void run() { moveTaskToBack(true); } }); }

    // ------------------------------------------------------------ the surface

    private final class GameView extends GLSurfaceView implements GLSurfaceView.Renderer {
        static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3, BACK = 4;
        // Touch queue: written by the system thread, emptied at the start of every frame.
        private static final int Q = 512;
        private final int[] qk = new int[Q], qi = new int[Q];
        private final float[] qx = new float[Q], qy = new float[Q];
        private int qh, qt;
        private final Object lock = new Object();
        private volatile Game game;
        private long last;
        private float scale = 1, slow, cutL, cutR;
        private int sw, sh, slowN;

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
                        final float l = cut == null ? 0 : (Integer) cut.getClass().getMethod("getSafeInsetLeft").invoke(cut), r = cut == null ? 0 : (Integer) cut.getClass().getMethod("getSafeInsetRight").invoke(cut);
                        queueEvent(new Runnable() { public void run() { cutL = l; cutR = r; if (game != null && sw > 0) game.resize(sw, sh, cutL * ratio(), cutR * ratio()); } });
                    } catch (Exception e) { Log.w("Kickabout", "insets", e); }
                    return in;
                }
            });
        }

        /** Surface pixels per view pixel. */
        private float ratio() { return getHeight() > 0 ? sh / (float) getHeight() : 1; }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); fit(w, h); keepEdges(w, h); }

        /** Thumbs start near the screen edges, so the system's back swipe must not steal them there. */
        private void keepEdges(int w, int h) {
            if (Build.VERSION.SDK_INT < 29) return;
            int e = (int) (64 * getResources().getDisplayMetrics().density), top = (int) (h * 0.3f);
            java.util.List<Rect> r = new java.util.ArrayList<Rect>();
            r.add(new Rect(0, top, e, h)); r.add(new Rect(w - e, top, w, h));
            try { View.class.getMethod("setSystemGestureExclusionRects", java.util.List.class).invoke(this, r); } catch (Exception x) { Log.w("Kickabout", "edges", x); }
        }

        /** Very dense screens gain nothing from full resolution; slower phones step down until play is smooth. */
        private void fit(int w, int h) {
            if (w <= 0 || h <= 0) return;
            float k = Math.min(1, 1080f / h) * scale;
            getHolder().setFixedSize(Math.round(w * k), Math.round(h * k));
        }

        void push(int kind, int id, float x, float y) {
            synchronized (lock) {
                int n = (qt + 1) % Q;
                if (n == qh) return;
                qk[qt] = kind; qi[qt] = id; qx[qt] = x; qy[qt] = y;
                qt = n;
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked(), i = e.getActionIndex();
            switch (a) {
                case MotionEvent.ACTION_DOWN:
                    // Deliver every later movement at once instead of batching it to the next frame.
                    requestUnbufferedDispatch(e);
                    push(DOWN, e.getPointerId(i), e.getX(i), e.getY(i));
                    break;
                case MotionEvent.ACTION_POINTER_DOWN: push(DOWN, e.getPointerId(i), e.getX(i), e.getY(i)); break;
                case MotionEvent.ACTION_MOVE: for (int k = 0; k < e.getPointerCount(); k++) push(MOVE, e.getPointerId(k), e.getX(k), e.getY(k)); break;
                case MotionEvent.ACTION_UP: case MotionEvent.ACTION_POINTER_UP: push(UP, e.getPointerId(i), e.getX(i), e.getY(i)); break;
                case MotionEvent.ACTION_CANCEL: push(CANCEL, 0, 0, 0); break;
                default:
            }
            return true;
        }

        private void drain(Game g) {
            float r = ratio();
            while (true) {
                int k, id;
                float x, y;
                synchronized (lock) {
                    if (qh == qt) return;
                    k = qk[qh]; id = qi[qh]; x = qx[qh] * r; y = qy[qh] * r;
                    qh = (qh + 1) % Q;
                }
                if (k == DOWN) g.down(id, x, y); else if (k == MOVE) g.move(id, x, y); else if (k == UP) g.up(id, x, y); else if (k == CANCEL) g.cancelTouches(); else g.back();
            }
        }

        void focus(final boolean on) {
            final Game g = game;
            if (g == null) return;
            final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
            queueEvent(new Runnable() { public void run() { try { g.focus(on); } finally { done.countDown(); } } });
            if (!on) try { done.await(700, java.util.concurrent.TimeUnit.MILLISECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }

        void text(final String s) { queueEvent(new Runnable() { public void run() { if (game != null) game.textEntered(s); } }); }

        public void onSurfaceCreated(GL10 gl, EGLConfig c) {
            Game old = game, g = new Game(MainActivity.this, new PhoneGl());
            // The system took the graphics memory back while we were away: rebuild it and keep the match.
            if (old != null) g.adopt(old);
            game = g;
            last = 0;
        }

        public void onSurfaceChanged(GL10 gl, int w, int h) {
            sw = w; sh = h;
            game.resize(w, h, cutL * ratio(), cutR * ratio());
            if (Build.VERSION.SDK_INT >= 30) try { Surface.class.getMethod("setFrameRate", float.class, int.class).invoke(getHolder().getSurface(), refresh, 0); } catch (Exception e) { Log.w("Kickabout", "rate", e); }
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

        /** Lower the drawing resolution if this phone cannot hold about 50 frames a second. */
        private void watch(float dt) {
            if (dt > 0.2f || scale < 0.6f) return;
            slow += dt;
            if (++slowN < 180) return;
            float avg = slow / slowN;
            slow = 0; slowN = 0;
            if (avg < 1 / 50f) return;
            scale -= 0.15f;
            post(new Runnable() { public void run() { fit(getWidth(), getHeight()); } });
        }
    }

    /** Four-sample smoothing with a stencil buffer, or the nearest thing the phone has. */
    private static final class Chooser implements GLSurfaceView.EGLConfigChooser {
        public EGLConfig chooseConfig(EGL10 egl, EGLDisplay d) {
            int[][] tries = {{24, 4}, {16, 4}, {24, 2}, {24, 0}, {16, 0}};
            for (int[] t : tries) {
                int[] want = {EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, t[0], EGL10.EGL_STENCIL_SIZE, 8, EGL10.EGL_SAMPLE_BUFFERS, t[1] > 0 ? 1 : 0,
                    EGL10.EGL_SAMPLES, t[1], EGL10.EGL_RENDERABLE_TYPE, 0x40, EGL10.EGL_NONE};
                int[] n = new int[1];
                EGLConfig[] c = new EGLConfig[64];
                if (!egl.eglChooseConfig(d, want, c, 64, n) || n[0] == 0) continue;
                // Ten-bit and see-through modes sort first on some phones: take plain 8-bit colour when there is one.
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
