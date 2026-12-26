package slip.android;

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
import java.nio.ByteBuffer;
import java.util.Collections;
import javax.microedition.khronos.egl.EGL10;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.egl.EGLDisplay;
import javax.microedition.khronos.opengles.GL10;
import slip.game.App;
import slip.game.Platform;

/** The Android shell: a full-screen drawing surface, touch input, sound, vibration and one save file. */
public final class MainActivity extends Activity implements Platform, GLSurfaceView.Renderer {
    private GLSurfaceView view;
    private App app;
    private Speaker speaker;
    private Vibrator vibrator;
    private long last;
    private float step = 1 / 60f;
    /** Drawing pixels per screen pixel. Very sharp screens, and phones that cannot keep up, draw a little coarser. */
    private volatile float scale = 1;
    private float refresh = 60, lateness;
    private int frames;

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

        slip.gfx.Assets.source = new slip.gfx.Assets.Source() {
            public byte[] read(String name) { return asset(name); }
            public byte[] picture(String name, int[] size) { return pixels(name, size); }
        };
        app = new App(this);
        speaker = new Speaker(app.sound);
        view = new Surface(this);
        view.setEGLContextClientVersion(3);
        view.setEGLConfigChooser(new Chooser());
        view.setPreserveEGLContextOnPause(true);
        view.setRenderer(this);
        setContentView(view);
        fullScreen();
        refresh = getWindowManager().getDefaultDisplay().getRefreshRate();
        android.graphics.Point s = new android.graphics.Point();
        getWindowManager().getDefaultDisplay().getRealSize(s);
        // Takes effect once the view has been laid out and its size is known.
        if (Math.min(s.x, s.y) > 1080) wanted = 1080f / Math.min(s.x, s.y);
    }

    /** Sets how finely the game is drawn. The screen enlarges the result, and touches are converted to match. */
    private void size(float k) {
        wanted = k;
        if (view.getWidth() > 0) view.getHolder().setFixedSize(Math.round(view.getWidth() * k), Math.round(view.getHeight() * k));
    }

    private volatile float wanted = 1;

    /** Lowers the drawing size, at most twice, if frames keep missing the 60 a second steering needs to feel direct. */
    private void watch(float raw) {
        if (raw > 0.1f || frames < 0) return;
        frames++;
        lateness += raw;
        if (frames < 150) return;
        float mean = lateness / frames;
        frames = 0;
        lateness = 0;
        if (mean < 1 / Math.min(refresh, 60f) * 1.18f) return;
        final float k = wanted * 0.78f;
        if (k < 0.45f) {
            frames = -1;
            return;
        }
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                size(k);
            }
        });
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
        if (focus) {
            fullScreen();
            app.foreground();
        } else app.background();
    }

    @Override
    protected void onResume() {
        super.onResume();
        last = 0;
        // Leave the person's own music alone: the game's music stays out of its way.
        app.sound.otherMusic = ((AudioManager) getSystemService(Context.AUDIO_SERVICE)).isMusicActive();
        app.foreground();
        view.onResume();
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
        scale = view.getWidth() > 0 ? w / (float) view.getWidth() : 1;
        app.insets(insetTop * scale, insetBottom * scale);
        app.resized(w, h);
    }

    @Override
    public void onDrawFrame(GL10 g) {
        long n = System.nanoTime();
        float raw = last == 0 ? step : (n - last) / 1e9f;
        last = n;
        watch(raw);
        // Frames are shown at even intervals even when this callback is not, so follow the average.
        if (raw > 0.05f) step = Math.min(raw, 0.1f);
        else step += (raw - step) * 0.12f;
        app.frame(step);
        if (raw > 0.05f) step = 1 / 60f;
    }

    /** 24-bit depth, a stencil for the shadows, and 4x smoothing where the phone has it. */
    private static final class Chooser implements GLSurfaceView.EGLConfigChooser {
        @Override
        public EGLConfig chooseConfig(EGL10 egl, EGLDisplay d) {
            int[][] tries = {{24, 8, 4}, {16, 8, 4}, {24, 8, 2}, {24, 8, 0}, {16, 8, 0}, {16, 0, 0}};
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

    private volatile float insetTop, insetBottom;

    /** Sends every touch sample straight to the game, without waiting for the next screen refresh. */
    private final class Surface extends GLSurfaceView {
        Surface(Context c) {
            super(c);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int action = e.getActionMasked(), i = e.getActionIndex();
            float s = scale;
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                    requestUnbufferedDispatch(e);
                    app.touch(App.DOWN, e.getPointerId(0), e.getX() * s, e.getY() * s);
                    break;
                case MotionEvent.ACTION_POINTER_DOWN:
                    app.touch(App.DOWN, e.getPointerId(i), e.getX(i) * s, e.getY(i) * s);
                    break;
                case MotionEvent.ACTION_MOVE:
                    for (int k = 0; k < e.getPointerCount(); k++) {
                        int id = e.getPointerId(k);
                        for (int h = 0; h < e.getHistorySize(); h++)
                            app.touch(App.MOVE, id, e.getHistoricalX(k, h) * s, e.getHistoricalY(k, h) * s);
                        app.touch(App.MOVE, id, e.getX(k) * s, e.getY(k) * s);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_POINTER_UP:
                    app.touch(App.UP, e.getPointerId(i), e.getX(i) * s, e.getY(i) * s);
                    break;
                case MotionEvent.ACTION_CANCEL:
                    for (int k = 0; k < e.getPointerCount(); k++) app.touch(App.CANCEL, e.getPointerId(k), 0, 0);
                    break;
                default:
            }
            return true;
        }

        @Override
        public WindowInsets onApplyWindowInsets(WindowInsets in) {
            float top = 0, bottom = 0;
            if (Build.VERSION.SDK_INT >= 28) {
                try {
                    Object cut = WindowInsets.class.getMethod("getDisplayCutout").invoke(in);
                    if (cut != null) {
                        top = (Integer) cut.getClass().getMethod("getSafeInsetTop").invoke(cut);
                        bottom = (Integer) cut.getClass().getMethod("getSafeInsetBottom").invoke(cut);
                    }
                } catch (ReflectiveOperationException e) {
                    top = in.getStableInsetTop();
                }
            }
            float d = getResources().getDisplayMetrics().density;
            insetTop = Math.max(top, 14 * d);
            insetBottom = Math.max(bottom, 10 * d);
            app.insets(insetTop * scale, insetBottom * scale);
            return in;
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            if (changed && wanted < 1) post(new Runnable() {
                @Override
                public void run() {
                    size(wanted);
                }
            });
            if (Build.VERSION.SDK_INT < 29) return;
            try {
                // A thumb steering close to the edge is not the system's back gesture.
                View.class.getMethod("setSystemGestureExclusionRects", java.util.List.class)
                    .invoke(this, Collections.singletonList(new Rect(0, (b - t) / 2, r - l, b - t)));
            } catch (ReflectiveOperationException e) {
                // Edge swipes then behave as the system decides.
            }
        }
    }

    // ---- Platform ----------------------------------------------------------------------------------------------

    private byte[] asset(String name) {
        try (InputStream in = getAssets().open(name)) {
            return all(in);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /** Decodes a picture to plain bytes: red, green, blue, cover. */
    private byte[] pixels(String name, int[] size) {
        byte[] f = asset(name);
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inPremultiplied = false;
        o.inPreferredConfig = Bitmap.Config.ARGB_8888;
        o.inScaled = false;
        Bitmap b = BitmapFactory.decodeByteArray(f, 0, f.length, o);
        size[0] = b.getWidth();
        size[1] = b.getHeight();
        // Stored as red, green, blue, cover already.
        ByteBuffer d = ByteBuffer.allocate(b.getByteCount());
        b.copyPixelsToBuffer(d);
        b.recycle();
        return d.array();
    }

    private static byte[] all(InputStream in) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[65536];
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
        if (!t.renameTo(f)) android.util.Log.w("Slipstitch", "Could not store progress");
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
