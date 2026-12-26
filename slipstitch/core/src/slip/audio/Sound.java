package slip.audio;

import java.util.HashMap;
import slip.gfx.Assets;
import slip.sim.Course;
import slip.sim.Skier;
import slip.sim.U;

/** Mixes the recordings: single sounds, the skis on the snow, and music whose parts join in as a run goes well. */
public final class Sound {
    public static final int RATE = 32000;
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

    private static final class Loop {
        short[] s;
        double at;
        float vol, aim, rate = 1, rateAim = 1, pan, panAim;
    }

    private final HashMap<String, short[]> clips = new HashMap<String, short[]>();
    private final Part[][] tunes = new Part[3][];
    private final Voice[] voices = new Voice[14];
    private int turn;
    private final Loop edge = new Loop(), slide = new Loop(), flap = new Loop();
    private int tune = -1;
    private float musicVol, duck = 1;
    public volatile boolean soundOn = true, musicOn = true, otherMusic, away;
    private float limit = 1;

    public Sound() {
        byte[] f = Assets.source.read("sounds.bin");
        int n = Assets.le(f, 0);
        String[] l = new String(f, 4, n).split("\n");
        tunes[0] = new Part[4];
        tunes[1] = new Part[4];
        tunes[2] = new Part[1];
        float[] pan = {0, -0.35f, 0.25f, 0.1f};
        for (String s : l) {
            String[] q = s.split(" ");
            int len = Integer.parseInt(q[1]), from = 4 + n + Integer.parseInt(q[2]);
            Part p = new Part();
            p.b = f;
            p.from = from;
            p.len = len;
            if (q[0].charAt(0) == '%') {
                int k = q[0].charAt(q[0].length() - 1) - '0';
                p.pan = pan[k];
                tunes[q[0].startsWith("%day") ? 0 : q[0].startsWith("%night") ? 1 : 2][k] = p;
            } else {
                short[] c = new short[len + 1];
                for (int i = 0; i < len; i++) c[i] = (short) p.next();
                clips.put(q[0], c);
            }
        }
        edge.s = clips.get("~edge");
        slide.s = clips.get("~slide");
        flap.s = clips.get("~flap");
        for (int i = 0; i < voices.length; i++) voices[i] = new Voice();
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

    private static final int[] SCALE = {0, 2, 4, 7, 9, 12, 14, 16};

    /** Gates in a row climb a scale that fits the music. */
    public void gate(int run) {
        int k = SCALE[run < 1 ? 0 : run <= 8 ? run - 1 : 4 + (run - 9) % 4];
        float base = tune == 1 ? 0.6674f : 1;
        // In the night tune the same steps start on G.
        play("note", 0.50f, base * (float) Math.pow(2, k / 12f), 0);
        play("turn", 0.35f, 1.1f, 0);
    }

    /** A clean landing after so many tricks: as many bright steps up. */
    public void trick(int n) {
        for (int i = 0; i < Math.min(4, n + 1); i++) play("bell", 0.55f - 0.06f * i, (tune == 1 ? 0.8909f : 1) * (float) Math.pow(2, SCALE[i + 1] / 12f), 0);
        play("boost", 0.6f, 1.12f, 0);
    }

    private float airy;

    /** 0 on the snow .. 1 high in the air: the music holds its breath and drops back in on landing. */
    public synchronized void airy(float v) { airyAim = v; }

    private float airyAim, lowL, lowR;

    /** 0 the daylight tune, 1 the night tune, 2 the menus, -1 none. */
    public synchronized void music(int t) {
        if (t == tune) return;
        tune = t;
        if (t >= 0) for (Part p : tunes[t]) if (p.vol < 0.001f) { p.at = 0; p.p = 0; p.ix = 0; }
    }

    /** How many parts play along, 0..1. */
    public synchronized void lively(float v) {
        if (tune < 0) return;
        Part[] p = tunes[tune];
        p[0].aim = 1;
        if (p.length == 1) return;
        p[1].aim = U.step(0.10f, 0.35f, v);
        p[2].aim = U.step(0.20f, 0.45f, v);
        p[3].aim = U.step(0.50f, 0.80f, v);
    }

    /** The skis: silent while they run flat, a low crunch when an edge bites, rougher when they slide. */
    public synchronized void ski(Skier s, Course c, float dt) {
        if (s != null && s.on != null && s.on.kind == Course.RAIL && !s.air) {
            edge.aim = 0.35f;
            edge.rateAim = 1.7f;
            slide.aim = 0.12f;
            return;
        }
        if (s == null || s.state == Skier.STAND || s.air) {
            edge.aim = slide.aim = 0;
            flap.aim = s != null && s.air ? 0.22f : 0;
            return;
        }
        float v = s.speed(), bite = U.step(0.22f, 0.95f, U.abs(s.lean)) * U.sat(v / 16), p = c.powder(s.x, s.z);
        edge.aim = 0.52f * bite * (1 - 0.6f * p);
        edge.rateAim = 0.72f + 0.020f * v;
        edge.panAim = -U.clamp(s.lean * 0.35f, -0.4f, 0.4f);
        slide.aim = U.sat(s.skid * 1.5f) * 0.65f * U.sat(v / 10) + 0.16f * p * U.sat(v / 14);
        if (s.state == Skier.TUMBLE) slide.aim = 0.5f * U.sat(v / 8);
        slide.rateAim = 0.70f + 0.016f * v;
        slide.panAim = edge.panAim;
        // At speed the scarf can be heard.
        flap.aim = 0.13f * U.sat((v - 17) / 12) * (s.finished ? 0 : 1);
        flap.rateAim = 0.8f + 0.012f * v;
    }

    public synchronized void quiet() { edge.aim = slide.aim = flap.aim = 0; }

    private float outL, outR;

    private void loop(Loop l) {
        l.vol += (l.aim * (soundOn ? 1 : 0) - l.vol) * 0.00035f;
        if (l.vol < 0.0008f) return;
        l.rate += (l.rateAim - l.rate) * 0.0003f;
        l.pan += (l.panAim - l.pan) * 0.0003f;
        int i = (int) l.at;
        float f = (float) (l.at - i), v = (l.s[i] + (l.s[i + 1 >= l.s.length - 1 ? 0 : i + 1] - l.s[i]) * f) * l.vol;
        outL += v * Math.min(1, 1 - l.pan);
        outR += v * Math.min(1, 1 + l.pan);
        l.at += l.rate;
        if (l.at >= l.s.length - 1) l.at -= l.s.length - 1;
    }

    public synchronized void render(short[] out, int frames) {
        boolean m = musicOn && !otherMusic && !away;
        for (int n = 0; n < frames; n++) {
            outL = outR = 0;
            if (!away) { loop(edge); loop(slide); loop(flap); }
            for (Voice v : voices) {
                if (v.s == null) continue;
                int i = (int) v.at;
                if (i >= v.s.length - 1) { v.s = null; continue; }
                float f = (float) (v.at - i), x = v.s[i] + (v.s[i + 1] - v.s[i]) * f;
                outL += x * v.l;
                outR += x * v.r;
                v.at += v.rate;
            }
            float dryL = outL, dryR = outR;
            outL = outR = 0;
            for (int t = 0; t < 3; t++) {
                boolean on = t == tune && m;
                Part[] ps = tunes[t];
                if (!on && ps[0].vol < 0.0005f) continue;
                for (Part p : ps) {
                    float aim = on ? p.aim : 0;
                    p.vol += (aim - p.vol) * (on ? 0.00006f : 0.0001f);
                    // All parts keep running so that they stay together.
                    float x = p.next() * p.vol * 0.62f;
                    outL += x * Math.min(1, 1 - p.pan);
                    outR += x * Math.min(1, 1 + p.pan);
                }
            }
            airy += (airyAim - airy) * (airyAim > airy ? 0.00025f : 0.0012f);
            float open = 1 - airy * 0.965f;
            lowL += (outL - lowL) * open;
            lowR += (outR - lowR) * open;
            outL = dryL + lowL * (1 + 0.5f * airy);
            outR = dryR + lowR * (1 + 0.5f * airy);
            // Loud moments are pressed down softly instead of cracking.
            float a = Math.max(U.abs(outL), U.abs(outR)) * limit;
            if (a > 27000) limit *= 27000 / a;
            else limit += (1 - limit) * 0.00006f;
            out[n * 2] = (short) U.clamp(outL * limit, -32767, 32767);
            out[n * 2 + 1] = (short) U.clamp(outR * limit, -32767, 32767);
        }
    }
}
