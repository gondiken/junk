package farpost.android;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.SoundPool;
import android.util.Log;

import java.io.IOException;

import farpost.Mixer;
import farpost.game.Sfx;

/** Short effects through SoundPool; the loops through one mixed stream on its own thread. */
final class PhoneSound {
    private final SoundPool pool;
    private final int[] ids = new int[Sfx.NAMES.length];
    private final Mixer mixer = new Mixer();
    private final AudioAttributes attrs = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
    private volatile boolean running, loaded;
    private final Object gate = new Object();
    private Thread thread;
    private final AudioManager am;
    /** Someone listening to their own music keeps it: ours stays quiet. */
    private volatile boolean othersPlaying;

    PhoneSound(final Context c, final MainActivity.Files files) {
        am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        pool = new SoundPool.Builder().setMaxStreams(10).setAudioAttributes(attrs).build();
        for (int i = 0; i < ids.length; i++) {
            try {
                AssetFileDescriptor f = c.getAssets().openFd(Sfx.NAMES[i] + ".wav");
                ids[i] = pool.load(f, 1);
                f.close();
            } catch (IOException e) { Log.w("FarPost", "sound " + Sfx.NAMES[i], e); }
        }
        new Thread("decode") {
            @Override public void run() {
                for (int i = 0; i < Sfx.LOOPS.length; i++) mixer.load(i, files.asset(Sfx.LOOPS[i] + ".ima"));
                loaded = true;
            }
        }.start();
    }

    void play(int id, float v, float pitch, float pan) {
        if (ids[id] != 0) pool.play(ids[id], v * Math.min(1, 1 - pan), v * Math.min(1, 1 + pan), 1, 0, Math.max(0.5f, Math.min(2f, pitch)));
    }

    void loop(int layer, float v) {
        mixer.volume(layer, Sfx.music(layer) && othersPlaying ? 0 : v);
        if (v > 0) synchronized (gate) { gate.notifyAll(); }
    }

    void resume() {
        pool.autoResume();
        othersPlaying = am != null && am.isMusicActive();
        if (running) return;
        running = true;
        thread = new Thread("loops") { @Override public void run() { stream(); } };
        thread.start();
    }

    void pause() {
        running = false;
        pool.autoPause();
        synchronized (gate) { gate.notifyAll(); }
    }

    private void stream() {
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO);
        AudioTrack t = null;
        try {
            int min = AudioTrack.getMinBufferSize(Mixer.RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT);
            t = new AudioTrack(attrs, new AudioFormat.Builder().setSampleRate(Mixer.RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build(),
                Math.max(min, 8192) * 2, AudioTrack.MODE_STREAM, AudioManager.AUDIO_SESSION_ID_GENERATE);
            short[] buf = new short[2048];
            boolean on = false;
            while (running) {
                if (!loaded || mixer.silent()) {
                    if (on) { t.pause(); on = false; }
                    synchronized (gate) { gate.wait(200); }
                    continue;
                }
                if (!on) { t.play(); on = true; }
                mixer.mix(buf);
                if (t.write(buf, 0, buf.length) < 0) break;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            // Sound is never worth stopping the game for.
            Log.w("FarPost", "loops", e);
        } finally {
            if (t != null) t.release();
        }
    }

    void close() { pause(); pool.release(); }
}
