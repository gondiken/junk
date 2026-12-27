package ashore.audio;

import io.github.jaredmdobson.concentus.OpusDecoder;
import io.github.jaredmdobson.concentus.OpusException;

/** One spoken line, read by the helper thread and played by the audio thread. How the file looks is said in art/voices.py. */
final class Voice {
    private static final int FRAME = 960; private final byte[] file; private int at; private final int end; final short[] pcm; volatile int ready; int played; private int made = -Song.SKIP; private OpusDecoder reader;
    private Voice(byte[] file, int at, int end, int n) { this.file = file; this.at = at; this.end = end; pcm = new short[n]; }
    /** The line somebody says with these words, or nothing if nobody has recorded it. */
    static Voice find(byte[] b, String who, String words) { int k = (who + "|" + words).hashCode(), n = Song.word(b, 0), o = 4 + 12 * n; for (int i = 0; i < n; i++) { int q = 4 + 12 * i, l = Song.word(b, q + 8); if (Song.word(b, q) == k) return new Voice(b, o, o + l, Song.word(b, q + 4)); o += l; } return null; }
    float seconds() { return pcm.length / (float) Sound.RATE; }
    void fill() {
        try { if (reader == null) reader = new OpusDecoder(Sound.RATE, 1); short[] out = new short[FRAME]; byte[] p = new byte[1600];
            while (at < end && ready < pcm.length) { int n = file[at] & 255 | (file[at + 1] & 255) << 8; System.arraycopy(file, at + 2, p, 0, n); at += 2 + n; reader.decode(p, 0, n, out, 0, FRAME, false); for (int k = Math.max(0, -made); k < FRAME && made + k < pcm.length; k++) pcm[made + k] = out[k]; made += FRAME; ready = Math.min(pcm.length, Math.max(0, made)); }
        } catch (OpusException e) { /* A line that cannot be read stays silent; its words are on the screen. */ }
        ready = pcm.length;
    }
}
