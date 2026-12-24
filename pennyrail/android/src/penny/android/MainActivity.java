package penny.android;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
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
import java.nio.charset.Charset;
import java.util.Collections;
import javax.microedition.khronos.egl.EGL10;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.egl.EGLDisplay;
import javax.microedition.khronos.opengles.GL10;
import penny.game.App;
import penny.game.Platform;
import penny.gfx.Assets;
import penny.gfx.Picture;

/** The Android shell: a full-screen drawing surface, touch input, sound, vibration and one save file. */
public final class MainActivity extends Activity implements Platform, GLSurfaceView.Renderer, SensorEventListener {
    private GLSurfaceView view;
    private App app;
    private Speaker speaker;
    private Vibrator vibrator;
    private SensorManager sensors;
    private long last;
    private float step = 1 / 60f;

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
        sensors = (SensorManager) getSystemService(Context.SENSOR_SERVICE);

        app = new App(this, new Files());
        speaker = new Speaker(app.sound);
        view = new Surface(this);
        view.setEGLContextClientVersion(2);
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
        else app.background();
    }

    @Override
    protected void onResume() {
        super.onResume();
        last = 0;
        // Leave the person's own music alone: the game's music stays out of its way.
        app.sound.otherMusic = ((AudioManager) getSystemService(Context.AUDIO_SERVICE)).isMusicActive();
        view.onResume();
        speaker.start();
        Sensor lean = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (lean != null) sensors.registerListener(this, lean, SensorManager.SENSOR_DELAY_GAME);
    }

    @Override
    protected void onPause() {
        app.background();
        speaker.stop();
        sensors.unregisterListener(this);
        view.onPause();
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        app.back();
    }

    /** How the phone is usually held; the light follows only what differs from that. */
    private float usualX, usualY;
    private boolean held;

    @Override
    public void onSensorChanged(SensorEvent e) {
        float x = e.values[0] / 9.81f, y = e.values[1] / 9.81f;
        if (!held) {
            held = true;
            usualX = x;
            usualY = y;
        }
        usualX += (x - usualX) * .004f;
        usualY += (y - usualY) * .004f;
        app.leanX = Math.max(-1, Math.min(1, usualX - x));
        app.leanY = Math.max(-1, Math.min(1, y - usualY));
    }

    @Override
    public void onAccuracyChanged(Sensor s, int accuracy) { }

    // ---- Drawing -----------------------------------------------------------------------------------------------

    @Override
    public void onSurfaceCreated(GL10 g, EGLConfig c) {
        app.created(new AndroidGl());
    }

    /** Picture pixels per screen pixel, lowered in two steps if a phone cannot keep up. */
    private volatile float detail = 1;
    private float slow, insetTop, insetBottom;

    @Override
    public void onSurfaceChanged(GL10 g, int w, int h) {
        app.resized(w, h);
        if (view.getWidth() > 0) detail = w / (float) view.getWidth();
        app.insets(insetTop * detail, insetBottom * detail);
        slow = -2;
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
        if (raw > 0.05f) step = 1 / 60f;
        // Smooth movement matters more than the last grain of the print.
        if (raw < 0.2f) slow = raw > 0.0205f ? slow + raw : Math.max(Math.min(slow, 0), slow - raw * 2);
        if (slow > 2.5f && detail > 0.7f) {
            slow = -2;
            final float d = detail * 0.8f;
            runOnUiThread(new Runnable() {
                @Override
                public void run() { view.getHolder().setFixedSize(Math.round(view.getWidth() * d), Math.round(view.getHeight() * d)); }
            });
        }
        if (slow < 0) slow = Math.min(0, slow + raw);
    }

    /** Smooth edges and a fine depth where the phone has them, step by step less where it has not. */
    private static final class Chooser implements GLSurfaceView.EGLConfigChooser {
        @Override
        public EGLConfig chooseConfig(EGL10 egl, EGLDisplay d) {
            int[][] tries = {{4, 24}, {4, 16}, {2, 16}, {0, 24}, {0, 16}};
            for (int[] t : tries) {
                int[] want = {EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, t[1], EGL10.EGL_RENDERABLE_TYPE, 4,
                    EGL10.EGL_SAMPLE_BUFFERS, t[0] > 0 ? 1 : 0, EGL10.EGL_SAMPLES, t[0], EGL10.EGL_NONE};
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
                    app.touch(App.DOWN, e.getPointerId(0), e.getX() * detail, e.getY() * detail);
                    break;
                case MotionEvent.ACTION_POINTER_DOWN:
                    app.touch(App.DOWN, e.getPointerId(i), e.getX(i) * detail, e.getY(i) * detail);
                    break;
                case MotionEvent.ACTION_MOVE:
                    for (int k = 0; k < e.getPointerCount(); k++) {
                        int id = e.getPointerId(k);
                        for (int h = 0; h < e.getHistorySize(); h++)
                            app.touch(App.MOVE, id, e.getHistoricalX(k, h) * detail, e.getHistoricalY(k, h) * detail);
                        app.touch(App.MOVE, id, e.getX(k) * detail, e.getY(k) * detail);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_POINTER_UP:
                    app.touch(App.UP, e.getPointerId(i), e.getX(i) * detail, e.getY(i) * detail);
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
            app.insets(insetTop * detail, insetBottom * detail);
            return in;
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            if (Build.VERSION.SDK_INT < 29) return;
            try {
                // Turning a disc near the edge is not the system's back gesture.
                View.class.getMethod("setSystemGestureExclusionRects", java.util.List.class)
                    .invoke(this, Collections.singletonList(new Rect(0, (b - t) / 2, r - l, b - t)));
            } catch (ReflectiveOperationException e) {
                // Edge swipes then behave as the system decides.
            }
        }
    }

    // ---- Platform ----------------------------------------------------------------------------------------------

    /** The game's files inside the app. */
    private final class Files implements Assets {
        @Override
        public byte[] bytes(String name) {
            try (InputStream in = getAssets().open(name)) {
                return all(in);
            } catch (IOException e) {
                throw new RuntimeException(name, e);
            }
        }

        @Override
        public String text(String name) {
            return new String(bytes(name), Charset.forName("UTF-8"));
        }

        @Override
        public Picture picture(String name) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            // The numbers in the files are used as they are: nothing is to be mixed with transparency.
            o.inPremultiplied = false;
            o.inScaled = false;
            o.inPreferredConfig = Bitmap.Config.ARGB_8888;
            byte[] file = bytes(name);
            Bitmap b = BitmapFactory.decodeByteArray(file, 0, file.length, o);
            ByteBuffer d = ByteBuffer.allocate(b.getByteCount());
            b.copyPixelsToBuffer(d);
            Picture p = new Picture(b.getWidth(), b.getHeight(), 4, d.array());
            b.recycle();
            return p;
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
        if (!t.renameTo(f)) android.util.Log.w("Pennyrail", "Could not store progress");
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
