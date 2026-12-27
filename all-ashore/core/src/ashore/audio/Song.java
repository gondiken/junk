package ashore.audio;

import io.github.jaredmdobson.concentus.OpusDecoder;
import io.github.jaredmdobson.concentus.OpusException;

/** One recorded song while it plays: its two layers, read a little ahead by a helper thread. How the file looks is said in art/songs.py. */
final class Song {
    static final int SKIP = 312, FRAME = 960;
    private static final int RING = 1 << 15;
    final int number, bar;
    /** Samples of a sixteenth. */
    final double sixteenth;
    private final int length;
    private final byte[] file;
    private final int[] at = new int[2], end = new int[2];
    private final OpusDecoder[] reader = new OpusDecoder[2];
    private final byte[] packet = new byte[1600];
    private final short[] pcm = new short[FRAME * 2];
    private final short[][] ring = new short[2][RING * 2];
    /** Samples ready and samples played, each written by one thread only. */
    private volatile int ready, played;
    private int made = -SKIP;

    Song(byte[] file, int start, int number) {
        this.file = file; this.number = number;
        sixteenth = Sound.RATE * 60.0 / word(file, start + 12); bar = word(file, start + 16); length = word(file, start + 20);
        at[0] = start + 40; end[0] = at[1] = at[0] + word(file, start + 24); end[1] = at[1] + word(file, start + 32);
        try { for (int i = 0; i < 2; i++) reader[i] = new OpusDecoder(Sound.RATE, 2); } catch (OpusException e) { throw new IllegalStateException(e); }
    }
    static int word(byte[] b, int o) { return b[o] & 255 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | b[o + 3] << 24; }
    /** Where each song of the file begins. */
    static int[] starts(byte[] b) { int[] o = new int[word(b, 0)]; int p = 4; for (int i = 0; i < o.length; i++) { o[i] = p; p += 40 + word(b, p + 24) + word(b, p + 32); } return o; }

    /** Reads on until enough is ready. Called by the helper only. */
    void fill(int ahead) {
        while (ready < length && ready - played < ahead) {
            for (int i = 0; i < 2; i++) {
                if (at[i] >= end[i]) { java.util.Arrays.fill(pcm, (short) 0); } else {
                    int n = file[at[i]] & 255 | (file[at[i] + 1] & 255) << 8;
                    System.arraycopy(file, at[i] + 2, packet, 0, n); at[i] += 2 + n;
                    try { reader[i].decode(packet, 0, n, pcm, 0, FRAME, false); } catch (OpusException e) { java.util.Arrays.fill(pcm, (short) 0); }
                }
                for (int k = Math.max(0, -made); k < FRAME; k++) { int o = (made + k & RING - 1) * 2; ring[i][o] = pcm[k * 2]; ring[i][o + 1] = pcm[k * 2 + 1]; }
            }
            made += FRAME; ready = Math.min(length, Math.max(0, made));
        }
    }

    /** Whether the next n samples have been read, or all that are left. */
    boolean can(int n) { return ready - played >= n || ready >= length; }
    int position() { return played; }
    boolean over() { return played >= length; }
    float low(int side) { return ring[0][(played & RING - 1) * 2 + side] / 32768f; }
    float top(int side) { return ring[1][(played & RING - 1) * 2 + side] / 32768f; }
    void step() { played++; }
}
