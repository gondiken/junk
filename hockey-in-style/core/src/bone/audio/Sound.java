package bone.audio;

import java.util.HashMap;
import bone.gfx.Assets;
import bone.sim.U;

/** Mixes the recordings, and the band (Band) that plays the songs (Song) while the game runs. */
public final class Sound {
    public static final int RATE = 32000;
    /** Kinds of music; each has several songs, and never plays the same one twice running. */
    public static final int PLAY = 0, MENU = 1, PARTY = 2;
    private static final int[] INDEX = {-1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8};
    private static final int[] STEP = {7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130,
        143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066,
        2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350,
        22385, 24623, 27086, 29794, 32767};

    /** What is packed at four bits a sample. */
    private static short[] unpack(byte[] b, int from, int len) {
        short[] c = new short[len + 1];
        int p = 0, ix = 0;
        for (int at = 0; at < len; at++) {
            int o = from + (at >> 1), v = (at & 1) == 0 ? b[o] & 15 : b[o] >> 4 & 15, st = STEP[ix], q = st >> 3;
            if ((v & 4) != 0) q += st;
            if ((v & 2) != 0) q += st >> 1;
            if ((v & 1) != 0) q += st >> 2;
            p += (v & 8) != 0 ? -q : q;
            p = p > 32767 ? 32767 : p < -32768 ? -32768 : p;
            ix += INDEX[v];
            ix = ix < 0 ? 0 : ix > 88 ? 88 : ix;
            c[at] = (short) p;
        }
        return c;
    }

    private static final class Voice {
        short[] s;
        double at;
        float rate, l, r;
    }

    private final HashMap<String, short[]> clips = new HashMap<String, short[]>();
    private final Voice[] voices = new Voice[16];
    private int turn;
    private final Band band;
    public volatile boolean soundOn = true, musicOn = true, otherMusic, away;
    /** How far loud moments are pressed down now. */
    public float limit = 1;
    private float loud;
    private final float[] two = new float[2];

    public Sound() {
        byte[] f = Assets.source.read("sounds.bin");
        int n = Assets.le(f, 0);
        for (String s : new String(f, 4, n).split("\n")) {
            String[] q = s.split(" ");
            clips.put(q[0], unpack(f, 4 + n + Integer.parseInt(q[2]), Integer.parseInt(q[1])));
        }
        band = new Band(clips);
        for (int i = 0; i < voices.length; i++) voices[i] = new Voice();
    }

    public synchronized void play(String name, float vol, float rate, float pan) {
        if (!soundOn || away) return;
        short[] s = clips.get(name);
        if (s == null) throw new RuntimeException("No sound " + name);
        Voice v = voices[turn];
        turn = (turn + 1) % voices.length;
        v.s = s;
        v.at = 0;
        v.rate = rate;
        v.l = vol * Math.min(1, 1 - pan);
        v.r = vol * Math.min(1, 1 + pan);
    }

    /** PLAY, MENU, PARTY, or -1 for none. After a party the song of the ice goes on where it was. */
    public synchronized void music(int k) { band.want(k); }

    /** On to the next song of the same kind. */
    public synchronized void another() { band.another(); }

    /** A new match has a new song. */
    public synchronized void fresh() { band.fresh(); }

    /** How much of the band plays along during a match, 0..1. */
    public synchronized void lively(float v) { band.lively = v; }

    /** For checks: which song plays, as kind * 10 + number, and its name. */
    public int playing() { return band.playing(); }
    public String title() { return band.title(); }

    public synchronized void render(short[] out, int frames) {
        boolean m = musicOn && !otherMusic && !away;
        for (int n = 0; n < frames; n++) {
            float outL = 0, outR = 0;
            for (Voice v : voices) {
                if (v.s == null) continue;
                int i = (int) v.at;
                if (i >= v.s.length - 1) { v.s = null; continue; }
                float f = (float) (v.at - i), x = v.s[i] + (v.s[i + 1] - v.s[i]) * f;
                outL += x * v.l;
                outR += x * v.r;
                v.at += v.rate;
            }
            loud += ((m ? 1 : 0) - loud) * 0.00012f;
            // Switched off, the band waits where it is.
            if (m || loud > 0.0005f) {
                band.next(two);
                outL += two[0] * loud;
                outR += two[1] * loud;
            }
            // Loud moments are pressed down softly instead of cracking.
            float a = Math.max(U.abs(outL), U.abs(outR)) * limit;
            if (a > 27000) limit *= 27000 / a;
            else limit += (1 - limit) * 0.00006f;
            out[n * 2] = (short) U.clamp(outL * limit, -32767, 32767);
            out[n * 2 + 1] = (short) U.clamp(outR * limit, -32767, 32767);
        }
    }
}
