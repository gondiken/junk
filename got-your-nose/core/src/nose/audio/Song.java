package nose.audio;

import io.github.jaredmdobson.concentus.OpusDecoder;
import io.github.jaredmdobson.concentus.OpusException;

/** One recorded song while it plays, read a little ahead by a helper thread. How the file looks is said in art/songs.py. */
final class Song {
    private static final int SKIP = 312, FRAME = 960, RING = 1 << 15;
    private final byte[] file; private final int length, end; private int at, made = -SKIP; private final OpusDecoder reader; private final byte[] packet = new byte[1600]; private final short[] pcm = new short[FRAME * 2], ring = new short[RING * 2];
    /** Samples ready and samples played, each written by one thread only. */
    private volatile int ready, played;

    Song(byte[] file, int start) { this.file = file; length = word(file, start + 12); at = start + 20; end = at + word(file, start + 16); try { reader = new OpusDecoder(Sound.RATE, 2); } catch (OpusException e) { throw new IllegalStateException(e); } }
    static int word(byte[] b, int o) { return b[o] & 255 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | b[o + 3] << 24; }
    /** Where each song of the file begins. */
    static int[] starts(byte[] b) { int[] o = new int[word(b, 0)]; int p = 4; for (int i = 0; i < o.length; i++) { o[i] = p; p += 20 + word(b, p + 16); } return o; }

    /** Reads on until enough is ready. Called by the helper only. */
    void fill(int ahead) {
        while (ready < length && ready - played < ahead) {
            if (at >= end) java.util.Arrays.fill(pcm, (short) 0); else { int n = file[at] & 255 | (file[at + 1] & 255) << 8; System.arraycopy(file, at + 2, packet, 0, n); at += 2 + n; try { reader.decode(packet, 0, n, pcm, 0, FRAME, false); } catch (OpusException e) { java.util.Arrays.fill(pcm, (short) 0); } }
            for (int k = Math.max(0, -made); k < FRAME; k++) { int o = (made + k & RING - 1) * 2; ring[o] = pcm[k * 2]; ring[o + 1] = pcm[k * 2 + 1]; } made += FRAME; ready = Math.min(length, Math.max(0, made));
        }
    }
    /** Whether the next n samples have been read, or all that are left. */
    boolean can(int n) { return ready - played >= n || ready >= length; }
    boolean over() { return played >= length; }
    float side(int s) { return ring[(played & RING - 1) * 2 + s] / 32768f; }
    void step() { played++; }
}
