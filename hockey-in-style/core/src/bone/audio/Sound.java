package bone.audio;

import java.util.HashMap;
import bone.gfx.Assets;
import bone.sim.U;

/** Mixes the recordings: single sounds, and music whose parts join in as a match grows. */
public final class Sound {
    public static final int RATE = 32000;
    /** Kinds of music; each has several tunes, and never plays the same one twice running. */
    public static final int PLAY = 0, MENU = 1, PARTY = 2;
    private static final String[] KIND = {"play", "menu", "party"};
    private static final int[] INDEX = {-1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8};
    private static final int[] STEP = {7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130,
        143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066,
        2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350,
        22385, 24623, 27086, 29794, 32767};

    /** Music is unpacked while it plays. */
    private static final class Part {
        byte[] b;
        int from, len, at, p, ix, rounds;
        float vol, aim, pan;

        void start() { at = 0; p = 0; ix = 0; }

        int next() {
            if (at == len) { start(); rounds++; }
            int o = from + (at >> 1), v = (at & 1) == 0 ? b[o] & 15 : b[o] >> 4 & 15, st = STEP[ix], q = st >> 3;
            if ((v & 4) != 0) q += st;
            if ((v & 2) != 0) q += st >> 1;
            if ((v & 1) != 0) q += st >> 2;
            p += (v & 8) != 0 ? -q : q;
            p = p > 32767 ? 32767 : p < -32768 ? -32768 : p;
            ix += INDEX[v];
            ix = ix < 0 ? 0 : ix > 88 ? 88 : ix;
            at++;
            return p;
        }
    }

    private static final class Voice {
        short[] s;
        double at;
        float rate, l, r;
    }

    private final HashMap<String, short[]> clips = new HashMap<String, short[]>();
    private final Part[][][] tunes = new Part[3][][];
    private final Voice[] voices = new Voice[16];
    private final int[] last = {-1, -1, -1};
    private int turn, kind = -1, tune = -1;
    private float livelyAt = 0.3f;
    public volatile boolean soundOn = true, musicOn = true, otherMusic, away;
    /** How far loud moments are pressed down now. */
    public float limit = 1;

    public Sound() {
        byte[] f = Assets.source.read("sounds.bin");
        int n = Assets.le(f, 0);
        String[] list = new String(f, 4, n).split("\n");
        for (int k = 0; k < 3; k++) {
            int most = 0;
            for (String s : list) if (s.startsWith("%" + KIND[k])) most = Math.max(most, s.charAt(KIND[k].length() + 1) - '0' + 1);
            tunes[k] = new Part[most][k == PLAY ? 3 : 1];
        }
        float[] pan = {0, -0.18f, 0.22f};
        for (String s : list) {
            String[] q = s.split(" ");
            Part p = new Part();
            p.b = f;
            p.len = Integer.parseInt(q[1]);
            p.from = 4 + n + Integer.parseInt(q[2]);
            if (q[0].charAt(0) == '%') {
                int c = q[0].length(), part = q[0].charAt(c - 1) - '0';
                p.pan = pan[part];
                for (int k = 0; k < 3; k++) if (q[0].startsWith("%" + KIND[k])) tunes[k][q[0].charAt(c - 3) - '0'][part] = p;
            } else {
                short[] c = new short[p.len + 1];
                for (int i = 0; i < p.len; i++) c[i] = (short) p.next();
                clips.put(q[0], c);
            }
        }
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

    /** PLAY, MENU, PARTY, or -1 for none. */
    public synchronized void music(int k) {
        if (k == kind) return;
        kind = k;
        if (k < 0) return;
        another();
    }

    /** On to the next tune of the same kind. */
    public synchronized void another() {
        int k = kind;
        if (k < 0) return;
        // The first tune of a day is a different one from time to time.
        if (last[k] < 0) last[k] = (int) (System.nanoTime() / 1000 % 997) % tunes[k].length;
        tune = last[k] = (last[k] + 1) % tunes[k].length;
        for (Part p : tunes[k][tune]) { p.start(); p.rounds = 0; }
        lively(livelyAt);
    }

    /** How many parts play along, 0..1. */
    public synchronized void lively(float v) {
        livelyAt = v;
        if (kind < 0) return;
        Part[] p = tunes[kind][tune];
        p[0].aim = 1;
        if (p.length == 1) return;
        // During play the tune itself waits until it gets exciting: beat and bass first.
        p[2].aim = 0.35f + 0.65f * U.step(0.2f, 0.5f, v);
        p[1].aim = U.step(0.4f, 0.8f, v);
    }

    /** For checks: which tune plays, as kind * 10 + number. */
    public int playing() { return kind * 10 + tune; }

    public synchronized void render(short[] out, int frames) {
        boolean m = musicOn && !otherMusic && !away;
        // In the menus a tune is played once and the next one follows; in a match, twice.
        if (kind >= 0 && tunes[kind][tune][0].rounds >= (kind == PLAY ? 2 : 1)) another();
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
            for (int k = 0; k < 3; k++) for (int t = 0; t < tunes[k].length; t++) {
                boolean on = k == kind && t == tune && m;
                Part[] ps = tunes[k][t];
                if (!on && ps[0].vol < 0.0005f) continue;
                for (Part p : ps) {
                    float aim = on ? p.aim : 0;
                    p.vol += (aim - p.vol) * (on ? 0.00006f : 0.00012f);
                    // All parts keep running so that they stay together.
                    float x = p.next() * p.vol * (k == PLAY ? 0.38f : 0.44f);
                    outL += x * Math.min(1, 1 - p.pan);
                    outR += x * Math.min(1, 1 + p.pan);
                }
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
