package wire.android;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Process;
import wire.audio.Sound;

/** Streams the game's sound with as little buffering as the phone allows. */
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

    @Override
    public void run() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);
        AudioTrack t = null;
        try {
            int min = AudioTrack.getMinBufferSize(Sound.RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT);
            AudioTrack.Builder b = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(Sound.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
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
                sound.render(buf, 192);
                if (t.write(buf, 0, buf.length) < 0) break;
            }
        } catch (RuntimeException e) {
            // The game stays playable when the phone cannot give it an audio stream.
            android.util.Log.w("FencingInStyle", "No sound", e);
        } finally {
            running = false;
            if (t != null) t.release();
        }
    }
}
