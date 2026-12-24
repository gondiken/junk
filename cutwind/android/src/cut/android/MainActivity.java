package cut.android;

import android.app.Activity;
import android.content.Context;
import android.graphics.Rect;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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
import cut.audio.Sound;
import cut.game.App;
import cut.game.Platform;

/** The Android shell: a full-screen drawing surface, touch input, sound, vibration and one save file. */
public final class MainActivity extends Activity implements Platform, GLSurfaceView.Renderer {
    private Surface view;
    private App app;
    private Sound sound;
    private Speaker speaker;
    private Vibrator vibrator;
    private AndroidGl gl;
    private boolean fresh;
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

        sound = new Sound();
        widest = getSharedPreferences("screen", 0).getInt("widest", 1080);
        app = new App(this, sound);
        // The recordings are large; the first screen does not wait for them.
        new Thread(new Runnable() {
            @Override
            public void run() {
                sound.load(asset("sounds.bin"));
            }
        }, "recordings").start();
        speaker = new Speaker(sound);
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
        if (focus) fullScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        last = 0;
        // Leave the person's own music alone: the game's music stays out of its way.
        sound.otherMusic = ((AudioManager) getSystemService(Context.AUDIO_SERVICE)).isMusicActive();
        view.onResume();
        sound.awake = true;
        speaker.start();
    }

    @Override
    protected void onPause() {
        app.away();
        sound.awake = false;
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
        gl = new AndroidGl();
        fresh = true;
    }

    @Override
    public void onSurfaceChanged(GL10 g, int w, int h) {
        gl.size(w, h);
        app.resized(w, h);
        if (fresh) app.created(gl);
        fresh = false;
    }

    @Override
    public void onDrawFrame(GL10 g) {
        long n = System.nanoTime();
        float raw = last == 0 ? step : (n - last) / 1e9f;
        last = n;
        // Frames are shown at even intervals even when this callback is not, so follow the average.
        if (raw > 0.05f) step = Math.min(raw, 0.1f);
        else step += (raw - step) * 0.12f;
        app.frame(step);
        pace(raw);
        if (raw > 0.05f) step = 1 / 60f;
    }

    private float slow;
    private int frames, wanted;

    /** Draws fewer pixels on a phone that cannot keep up; the screen enlarges them. */
    private void pace(float raw) {
        if (raw < 0.1f && !app.covered()) {
            slow += (raw - slow) * 0.02f;
            if (++frames > 240 && slow > 1 / 50f && widest > 720) wanted = widest > 900 ? 900 : 720;
        }
        // The change of size can be seen, so it is made behind the curtain, and kept for the next time.
        if (wanted == 0 || !app.covered()) return;
        frames = 0;
        slow = 1 / 60f;
        final int less = wanted;
        wanted = 0;
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                widest = less;
                getSharedPreferences("screen", 0).edit().putInt("widest", less).apply();
                view.fit(view.getWidth(), view.getHeight());
            }
        });
    }

    /** Plain colour: the edges of the paper are drawn smooth by the game itself. */
    private static final class Chooser implements GLSurfaceView.EGLConfigChooser {
        @Override
        public EGLConfig chooseConfig(EGL10 egl, EGLDisplay d) {
            int[] want = {EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, 0,
                EGL10.EGL_STENCIL_SIZE, 0, EGL10.EGL_RENDERABLE_TYPE, 0x40, EGL10.EGL_NONE};
            EGLConfig[] out = new EGLConfig[1];
            int[] n = new int[1];
            if (egl.eglChooseConfig(d, want, out, 1, n) && n[0] > 0) return out[0];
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
                    app.touch(App.DOWN, e.getPointerId(0), e.getX() * shrink, e.getY() * shrink);
                    break;
                case MotionEvent.ACTION_POINTER_DOWN:
                    app.touch(App.DOWN, e.getPointerId(i), e.getX(i) * shrink, e.getY(i) * shrink);
                    break;
                case MotionEvent.ACTION_MOVE:
                    for (int k = 0; k < e.getPointerCount(); k++) {
                        int id = e.getPointerId(k);
                        for (int h = 0; h < e.getHistorySize(); h++)
                            app.touch(App.MOVE, id, e.getHistoricalX(k, h) * shrink, e.getHistoricalY(k, h) * shrink);
                        app.touch(App.MOVE, id, e.getX(k) * shrink, e.getY(k) * shrink);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_POINTER_UP:
                    app.touch(App.UP, e.getPointerId(i), e.getX(i) * shrink, e.getY(i) * shrink);
                    break;
                case MotionEvent.ACTION_CANCEL:
                    for (int k = 0; k < e.getPointerCount(); k++) app.touch(App.CANCEL, e.getPointerId(k), 0, 0);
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
            app.insets(insetTop * shrink, insetBottom * shrink);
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
            app.insets(insetTop * shrink, insetBottom * shrink);
            return in;
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            fit(r - l, b - t);
            if (Build.VERSION.SDK_INT < 29) return;
            try {
                // Drags near the edge fly the kite; they are not the system's back gesture.
                View.class.getMethod("setSystemGestureExclusionRects", java.util.List.class)
                    .invoke(this, Collections.singletonList(new Rect(0, (b - t) * 2 / 3, r - l, b - t)));
            } catch (ReflectiveOperationException e) {
                // Edge swipes then behave as the system decides.
            }
        }
    }

    // ---- Platform ----------------------------------------------------------------------------------------------

    @Override
    public byte[] picture(String name, int[] size) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        // The colours under clear parts matter: they carry the light and the rims.
        o.inPremultiplied = false;
        o.inScaled = false;
        o.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap b;
        if (name.equals("prints")) {
            File f = new File(getFilesDir(), "prints.png");
            b = f.exists() ? BitmapFactory.decodeFile(f.getPath(), o) : null;
        } else {
            byte[] raw = asset(name);
            b = BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
        }
        if (b == null) return null;
        size[0] = b.getWidth();
        size[1] = b.getHeight();
        ByteBuffer out = ByteBuffer.allocate(size[0] * size[1] * 4);
        b.copyPixelsToBuffer(out);
        b.recycle();
        return out.array();
    }

    @Override
    public void keep(String name, int side, byte[] rgba) {
        Bitmap b = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
        b.copyPixelsFromBuffer(ByteBuffer.wrap(rgba));
        File f = new File(getFilesDir(), name + ".png"), t = new File(getFilesDir(), name + ".tmp");
        try (FileOutputStream o = new FileOutputStream(t)) {
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
        } catch (IOException e) {
            return;
        }
        if (!t.renameTo(f)) android.util.Log.w("Cutwind", "Could not store the prints");
    }

    @Override
    public byte[] asset(String name) {
        try (InputStream in = getAssets().open(name)) {
            return all(in);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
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
        if (!t.renameTo(f)) android.util.Log.w("Cutwind", "Could not store progress");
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
