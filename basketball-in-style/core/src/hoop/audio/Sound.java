package hoop.audio;

import java.util.HashMap;
import hoop.M;
import hoop.gfx.Assets;

/** Mixes the recordings: single sounds, tunes that take turns on the pages, and a beat during play that grows as the score gets close to the end. */
public final class Sound {
    public static final int RATE = 32000;
    public static final int MENU = 0, PLAY = 1, AFTER = 2;
    private static final int[] INDEX = {-1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8};
    private static final int[] STEP = {7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130,
        143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066,
        2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350,
        22385, 24623, 27086, 29794, 32767};

    /** Music is unpacked while it plays. */
    private static final class Part {
        byte[] b;
        int from, len, at, p, ix;
        float vol, aim, pan;

        int next() {
            if (at == len) { at = 0; p = 0; ix = 0; }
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
    /** Every tune is made of parts; the pages and play have three tunes, the result has two. */
    private final Part[][] tunes = new Part[8][];
    private static final String[] NAMES = {"menu0", "menu1", "menu2", "play0", "play1", "after0", "after1", "play2"};
    private final Voice[] voices = new Voice[18];
    private int turn, tune = -1, kind = -1, lastMenu = -1, lastPlay, lastAfter;
    public volatile boolean soundOn = true, musicOn = true, otherMusic, away;
    private boolean hush;
    private float limit = 1, outL, outR;

    public Sound() {
        byte[] f = Assets.source.read("sounds.bin");
        int n = (f[0] & 255) | (f[1] & 255) << 8 | (f[2] & 255) << 16 | (f[3] & 255) << 24;
        String[] all = new String(f, 4, n).split("\n");
        for (int t = 0; t < NAMES.length; t++) tunes[t] = new Part[t == 3 || t == 4 || t == 7 ? 3 : 1];
        for (String s : all) {
            String[] q = s.split(" ");
            Part p = new Part();
            p.b = f;
            p.len = Integer.parseInt(q[1]);
            p.from = 4 + n + Integer.parseInt(q[2]);
            if (q[0].charAt(0) == '%') {
                for (int t = 0; t < NAMES.length; t++) if (q[0].startsWith("%" + NAMES[t])) tunes[t][q[0].charAt(q[0].length() - 1) - '0'] = p;
            } else {
                short[] c = new short[p.len + 1];
                for (int i = 0; i < p.len; i++) c[i] = (short) p.next();
                clips.put(q[0], c);
            }
        }
        for (int i = 0; i < voices.length; i++) voices[i] = new Voice();
        lastMenu = (int) (System.nanoTime() / 1000000 % 3);
    }

    public synchronized void play(String name, float vol, float rate, float pan) {
        short[] s = clips.get(name);
        if (s == null || !soundOn || away) return;
        Voice v = voices[turn];
        turn = (turn + 1) % voices.length;
        v.s = s;
        v.at = 0;
        v.rate = rate;
        v.l = vol * Math.min(1, 1 - pan);
        v.r = vol * Math.min(1, 1 + pan);
    }

    /** MENU, PLAY, AFTER, or -1 for none. A place never gets the same tune twice running. */
    public synchronized void music(int k) {
        if (k == kind) return;
        kind = k;
        if (k == MENU) start(lastMenu = (lastMenu + 1) % 3);
        else if (k == PLAY) start((lastPlay = (lastPlay + 1) % 3) == 2 ? 7 : 3 + lastPlay);
        else if (k == AFTER) start(5 + (lastAfter = 1 - lastAfter));
        else tune = -1;
    }

    private void start(int t) {
        tune = t;
        for (Part p : tunes[t]) { p.at = 0; p.p = 0; p.ix = 0; p.aim = 0; }
        tunes[t][0].aim = 1;
    }

    /** How much of the beat plays along, 0..1. */
    public synchronized void lively(float v) {
        if (kind != PLAY || tune < 0) return;
        Part[] p = tunes[tune];
        p[0].aim = v <= .02f ? 0 : v < .15f ? .35f : 1;
        p[1].aim = M.smooth(.38f, .50f, v);
        p[2].aim = M.smooth(.62f, .78f, v);
    }

    /** Music steps back while the game waits. */
    public synchronized void hush(boolean on) { hush = on; }

    /** Fills the next frames, left and right in turn. */
    public synchronized void render(short[] out, int frames) {
        boolean m = musicOn && !otherMusic && !away;
        for (int n = 0; n < frames; n++) {
            outL = outR = 0;
            for (Voice v : voices) {
                if (v.s == null) continue;
                int i = (int) v.at;
                if (i >= v.s.length - 1) { v.s = null; continue; }
                float f = (float) (v.at - i), x = v.s[i] + (v.s[i + 1] - v.s[i]) * f;
                outL += x * v.l;
                outR += x * v.r;
                v.at += v.rate;
            }
            for (int t = 0; t < tunes.length; t++) {
                boolean on = t == tune && m;
                Part[] ps = tunes[t];
                if (!on && ps[0].vol < .0005f) continue;
                float loud = t == 3 || t == 4 ? .34f : .50f;
                for (Part p : ps) {
                    float aim = on ? p.aim * (hush ? .25f : 1) : 0;
                    p.vol += (aim - p.vol) * (on ? .0002f : .00012f);
                    float x = p.next() * p.vol * loud;
                    outL += x;
                    outR += x;
                }
                // When a page's tune has come round, the next one takes over.
                if (on && kind == MENU && ps[0].at == ps[0].len) start(lastMenu = (lastMenu + 1) % 3);
            }
            // Loud moments are pressed down softly instead of cracking.
            float a = Math.max(Math.abs(outL), Math.abs(outR)) * limit;
            if (a > 27000) limit *= 27000 / a;
            else limit += (1 - limit) * .00006f;
            out[n * 2] = (short) M.clamp(outL * limit, -32767, 32767);
            out[n * 2 + 1] = (short) M.clamp(outR * limit, -32767, 32767);
        }
    }
}
