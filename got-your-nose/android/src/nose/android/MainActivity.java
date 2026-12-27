package nose.android;

import android.app.Activity;
import android.content.Context;
import android.graphics.Rect;
import android.media.AudioManager;
import android.opengl.GLSurfaceView;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.Vibrator;
import android.view.Display;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import javax.microedition.khronos.egl.EGL10;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.egl.EGLDisplay;
import javax.microedition.khronos.opengles.GL10;
import nose.game.App;
import nose.game.Platform;

/** The Android shell: a full-screen drawing surface, touch input, sound, vibration and one save file. */
public final class MainActivity extends Activity implements Platform, GLSurfaceView.Renderer {
    private Surface view;
    private App app;
    private Speaker speaker;
    private Vibrator vibrator;
    private long last;
    private float step = 1 / 60f;
    /** Pixels drawn for each pixel of the view, below 1 on very sharp screens. */
    private volatile float shrink = 1;
    private volatile int widest = 1080;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams p = w.getAttributes();
        if (Build.VERSION.SDK_INT >= 28) {
            try {
                // Draw behind the camera cut-out: LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES.
                WindowManager.LayoutParams.class.getField("layoutInDisplayCutoutMode").setInt(p, 1);
            } catch (ReflectiveOperationException e) {
                // Keeps the default letterboxing.
            }
        }
        p.preferredDisplayModeId = fastestMode();
        w.setAttributes(p);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);

        // The sharpness this phone could keep up with last time.
        widest = getPreferences(MODE_PRIVATE).getInt("widest", 1080);
        app = new App(this);
        speaker = new Speaker(app.sound);
        view = new Surface(this);
        view.setEGLContextClientVersion(3);
        view.setEGLConfigChooser(new Chooser());
        view.setPreserveEGLContextOnPause(true);
        view.setRenderer(this);
        setContentView(view);
        fullScreen();
    }

    /** The highest refresh rate available at the current resolution; 0 leaves the choice to the system. */
    private int fastestMode() {
        Display d = getWindowManager().getDefaultDisplay();
        Display.Mode now = d.getMode(), best = now;
        for (Display.Mode m : d.getSupportedModes())
            if (m.getPhysicalWidth() == now.getPhysicalWidth() && m.getPhysicalHeight() == now.getPhysicalHeight()
                    && m.getRefreshRate() > best.getRefreshRate() + 0.5f) best = m;
        return best == now ? 0 : best.getModeId();
    }

    private void fullScreen() {
        view.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) { fullScreen(); app.foreground(); }
        else app.background();
    }

    @Override
    protected void onResume() {
        super.onResume();
        last = 0;
        // Leave the person's own music alone: the game's music stays out of its way.
        app.sound.otherMusic = ((AudioManager) getSystemService(Context.AUDIO_SERVICE)).isMusicActive();
        view.onResume();
        app.foreground();
        speaker.start();
    }

    @Override
    protected void onPause() {
        app.background();
        speaker.stop();
        view.onPause();
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        app.back();
    }

    // ---- Drawing -----------------------------------------------------------------------------------------------

    @Override
    public void onSurfaceCreated(GL10 g, EGLConfig c) {
        app.created(new AndroidGl());
    }

    @Override
    public void onSurfaceChanged(GL10 g, int w, int h) {
        app.resized(w, h);
    }

    @Override
    public void onDrawFrame(GL10 g) {
        long n = System.nanoTime();
        float raw = last == 0 ? step : (n - last) / 1e9f;
        last = n;
        // Frames are shown at even intervals even when this callback is not, so follow the average.
        if (raw > 0.05f) step = Math.min(raw, 0.1f);
        else step += (raw - step) * 0.12f;
        double now = SystemClock.uptimeMillis() / 1000.0;
        app.clock(now);
        app.frame(step, now);
        if (raw > 0.05f) step = 1 / 60f;
        pace(raw);
    }

    private float paceTime;
    private int paceFrames;

    /** Draws fewer pixels when the phone cannot keep up, so that the picture stays smooth. */
    private void pace(float raw) {
        // Longer gaps are loading or a return to the game, not slow drawing.
        if (raw > 0.05f) return;
        paceTime += raw;
        if (++paceFrames < 120) return;
        float mean = paceTime / paceFrames;
        paceTime = 0; paceFrames = 0;
        if (mean < 1 / 52f || widest <= 540) return;
        widest = Math.max(540, widest * 4 / 5);
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                view.fit(view.getWidth(), view.getHeight());
                getPreferences(MODE_PRIVATE).edit().putInt("widest", widest).apply();
            }
        });
    }

    /** The scene is drawn straight onto the window, so the window itself needs depth and smooth edges. */
    private static final class Chooser implements GLSurfaceView.EGLConfigChooser {
        @Override
        public EGLConfig chooseConfig(EGL10 egl, EGLDisplay d) {
            int[][] tries = {{24, 0, 4}, {24, 0, 2}, {24, 0, 0}, {16, 0, 4}, {16, 0, 0}};
            for (int[] t : tries) {
                int[] want = {EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, t[0],
                    EGL10.EGL_STENCIL_SIZE, t[1], EGL10.EGL_RENDERABLE_TYPE, 0x40, EGL10.EGL_SAMPLE_BUFFERS, t[2] > 0 ? 1 : 0,
                    EGL10.EGL_SAMPLES, t[2], EGL10.EGL_NONE};
                EGLConfig[] out = new EGLConfig[1];
                int[] n = new int[1];
                if (egl.eglChooseConfig(d, want, out, 1, n) && n[0] > 0) return out[0];
            }
            throw new RuntimeException("No usable display configuration");
        }
    }

    /** Sends every touch sample straight to the game, without waiting for the next screen refresh. */
    private final class Surface extends GLSurfaceView {
        Surface(Context c) {
            super(c);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int action = e.getActionMasked(), i = e.getActionIndex();
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                    requestUnbufferedDispatch(e);
                    app.touch(App.DOWN, e.getPointerId(0), e.getX() * shrink, e.getY() * shrink, e.getEventTime() / 1000.0);
                    break;
                case MotionEvent.ACTION_POINTER_DOWN:
                    app.touch(App.DOWN, e.getPointerId(i), e.getX(i) * shrink, e.getY(i) * shrink, e.getEventTime() / 1000.0);
                    break;
                case MotionEvent.ACTION_MOVE:
                    for (int k = 0; k < e.getPointerCount(); k++) {
                        int id = e.getPointerId(k);
                        for (int h = 0; h < e.getHistorySize(); h++)
                            app.touch(App.MOVE, id, e.getHistoricalX(k, h) * shrink, e.getHistoricalY(k, h) * shrink, e.getHistoricalEventTime(h) / 1000.0);
                        app.touch(App.MOVE, id, e.getX(k) * shrink, e.getY(k) * shrink, e.getEventTime() / 1000.0);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_POINTER_UP:
                    app.touch(App.UP, e.getPointerId(i), e.getX(i) * shrink, e.getY(i) * shrink, e.getEventTime() / 1000.0);
                    break;
                case MotionEvent.ACTION_CANCEL:
                    for (int k = 0; k < e.getPointerCount(); k++) app.touch(App.CANCEL, e.getPointerId(k), 0, 0, 0);
                    break;
                default:
            }
            return true;
        }

        private float insetTop, insetBottom;

        /** Draws at most `widest` pixels across and lets the screen enlarge that. */
        void fit(int w, int h) {
            if (w <= 0 || h <= 0) return;
            int most = w > h ? widest * 2 : widest;
            shrink = Math.min(1, most / (float) w);
            if (shrink < 1) getHolder().setFixedSize(most, Math.round(h * shrink));
            else getHolder().setSizeFromLayout();
            app.density(getResources().getDisplayMetrics().density * shrink);
            app.insets(insetTop * shrink, insetBottom * shrink);
        }

        @Override
        public WindowInsets onApplyWindowInsets(WindowInsets in) {
            float left = 0, right = 0;
            if (Build.VERSION.SDK_INT >= 28) {
                try {
                    Object cut = WindowInsets.class.getMethod("getDisplayCutout").invoke(in);
                    if (cut != null) {
                        left = (Integer) cut.getClass().getMethod("getSafeInsetTop").invoke(cut);
                        right = (Integer) cut.getClass().getMethod("getSafeInsetBottom").invoke(cut);
                    }
                } catch (ReflectiveOperationException e) {
                    left = 0;
                }
            }
            float d = getResources().getDisplayMetrics().density;
            insetTop = left;
            insetBottom = right;
            app.insets(insetTop * shrink, insetBottom * shrink);
            return in;
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            fit(r - l, b - t);
            if (Build.VERSION.SDK_INT < 29) return;
            try {
                // Fingers that steer near the edge do not mean the system's back gesture.
                View.class.getMethod("setSystemGestureExclusionRects", java.util.List.class)
                    .invoke(this, Collections.singletonList(new Rect(0, (b - t) / 4, r - l, b - t)));
            } catch (ReflectiveOperationException e) {
                // Edge swipes then behave as the system decides.
            }
        }
    }

    // ---- Platform ----------------------------------------------------------------------------------------------

    @Override
    public byte[] file(String name) {
        try (InputStream in = getAssets().open(name)) {
            return all(in);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public byte[] picture(String name, int[] size) {
        byte[] f = file(name);
        android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
        o.inScaled = false;
        android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeByteArray(f, 0, f.length, o);
        size[0] = b.getWidth();
        size[1] = b.getHeight();
        java.nio.ByteBuffer d = java.nio.ByteBuffer.allocate(size[0] * size[1] * 4);
        // ARGB_8888 pictures lie in memory as red, green, blue, alpha.
        b.copyPixelsToBuffer(d);
        b.recycle();
        return d.array();
    }

    private static byte[] all(InputStream in) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
        return o.toByteArray();
    }

    @Override
    public String load() {
        File f = new File(getFilesDir(), "save.txt");
        if (!f.exists()) return null;
        try (InputStream in = new FileInputStream(f)) {
            return new String(all(in), "UTF-8");
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public void save(String text) {
        File f = new File(getFilesDir(), "save.txt"), t = new File(getFilesDir(), "save.tmp");
        try (FileOutputStream o = new FileOutputStream(t)) {
            o.write(text.getBytes("UTF-8"));
            o.getFD().sync();
        } catch (IOException e) {
            return;
        }
        // Replaces the old file in one move, so a crash cannot leave half a save.
        if (!t.renameTo(f)) android.util.Log.w("GotYourNose", "Could not store progress");
    }

    @Override
    public void tick(float strength) {
        if (vibrator == null || !vibrator.hasVibrator()) return;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                Class<?> c = Class.forName("android.os.VibrationEffect");
                Object e = c.getMethod("createOneShot", long.class, int.class).invoke(null, 12L, Math.max(1, Math.min(255, (int) (strength * 200))));
                Vibrator.class.getMethod("vibrate", c).invoke(vibrator, e);
                return;
            } catch (ReflectiveOperationException e) {
                // Falls through to the older call.
            }
        }
        vibrator.vibrate(10);
    }

    @Override
    public void exit() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                moveTaskToBack(true);
            }
        });
    }
}
