package hoop.android;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Process;
import hoop.audio.Sound;

/** Streams the game's sound at the phone's own rate, with as little buffering as it allows. */
final class Speaker implements Runnable {
    private final Sound sound;
    private volatile boolean running;
    private Thread thread;

    Speaker(Sound sound) {
        this.sound = sound;
    }

    void start() {
        if (running) return;
        running = true;
        thread = new Thread(this, "sound");
        thread.start();
    }

    void stop() {
        running = false;
        if (thread == null) return;
        try {
            thread.join(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        thread = null;
    }

    private final short[] in = new short[128 * 2];
    /** The four samples round the reading point, left and right in turn. */
    private final float[] near = new float[8];
    private int at = 128;
    private float part;

    /** The game mixes at its own rate; a smooth curve through its samples gives the phone's. */
    private void fill(short[] out, int frames, float step) {
        for (int i = 0; i < frames; i++) {
            part += step;
            while (part >= 1) {
                part--;
                if (at >= 128) { sound.render(in, 128); at = 0; }
                System.arraycopy(near, 2, near, 0, 6);
                near[6] = in[at * 2];
                near[7] = in[at * 2 + 1];
                at++;
            }
            for (int c = 0; c < 2; c++) {
                float a = near[c], b = near[c + 2], d = near[c + 4], e = near[c + 6], t = part;
                float v = b + 0.5f * t * (d - a + t * (2 * a - 5 * b + 4 * d - e + t * (3 * (b - d) + e - a)));
                out[i * 2 + c] = (short) Math.max(-32768, Math.min(32767, v));
            }
        }
    }

    @Override
    public void run() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);
        AudioTrack t = null;
        try {
            int rate = AudioTrack.getNativeOutputSampleRate(android.media.AudioManager.STREAM_MUSIC);
            if (rate < 32000 || rate > 96000) rate = 48000;
            int min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT);
            AudioTrack.Builder b = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(Math.max(min, 192 * 4 * 4));
            try {
                // Android 8 and later: PERFORMANCE_MODE_LOW_LATENCY.
                AudioTrack.Builder.class.getMethod("setPerformanceMode", int.class).invoke(b, 1);
            } catch (ReflectiveOperationException e) {
                // Older phones simply use the normal path.
            }
            t = b.build();
            short[] buf = new short[192 * 2];
            t.play();
            while (running) {
                fill(buf, 192, Sound.RATE / (float) rate);
                if (t.write(buf, 0, buf.length) < 0) break;
            }
        } catch (RuntimeException e) {
            // The game stays playable when the phone cannot give it an audio stream.
            android.util.Log.w("BasketballInStyle", "No sound", e);
        } finally {
            running = false;
            if (t != null) t.release();
        }
    }
}
