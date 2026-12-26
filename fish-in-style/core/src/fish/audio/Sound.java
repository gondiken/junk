package fish.audio;

import java.util.HashMap;
import fish.gfx.Assets;
import fish.sim.*;

/** Mixes the recordings: single sounds, the reel and the creaking rod as a fish pulls, and music whose parts join in as a fight heats up. */
public final class Sound {
    public static final int RATE = 32000;
    public static final int PLAY = 0, CALM = 1;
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
    private final Part[][] tunes = {new Part[4], new Part[1]};
    private final Voice[] voices = new Voice[14];
    private int turn, tune = -1, roll = 3;
    public volatile boolean soundOn = true, musicOn = true, otherMusic, away;
    private float limit = 1, outL, outR;

    public Sound() {
        byte[] f = Assets.source.read("sounds.bin");
        int n = Assets.le(f, 0);
        float[] pan = {0, -0.25f, 0.30f, 0.12f};
        for (String s : new String(f, 4, n).split("\n")) {
            String[] q = s.split(" ");
            Part p = new Part();
            p.b = f;
            p.len = Integer.parseInt(q[1]);
            p.from = 4 + n + Integer.parseInt(q[2]);
            if (q[0].charAt(0) == '%') {
                int k = q[0].charAt(q[0].length() - 1) - '0';
                p.pan = pan[k];
                tunes[q[0].startsWith("%play") ? 0 : 1][k] = p;
            } else {
                short[] c = new short[p.len + 1];
                for (int i = 0; i < p.len; i++) c[i] = (short) p.next();
                clips.put(q[0], c);
            }
        }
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

    /** PLAY, CALM, or -1 for none. */
    public synchronized void music(int t) {
        if (t == tune) return;
        tune = t;
        if (t >= 0) tunes[t][0].aim = 1;
        // From the start, all parts together; or on from where they are, if the tune has not quite died away.
        if (t >= 0 && tunes[t][0].vol < 0.001f) for (Part p : tunes[t]) { p.at = 0; p.p = 0; p.ix = 0; }
    }

    /** How many parts play along, 0..1. */
    public synchronized void lively(float v) {
        if (tune < 0) return;
        Part[] p = tunes[tune];
        p[0].aim = 1;
        if (p.length == 1) return;
        p[1].aim = U.step(0.05f, 0.30f, v);
        p[3].aim = U.step(0.25f, 0.50f, v);
        p[2].aim = U.step(0.45f, 0.75f, v);
    }

    private float next() { return U.hash(roll++); }

    private float clickWait, creakWait = 1, lapWait = 2, hum;
    private float lastX, lastY;

    /** The tackle at work: the reel clicks as line runs out, the rod creaks under load, water laps now and then. */
    public void work(Pond p, float dt) {
        Tackle t = p.you;
        float d = U.len(t.x - t.tipX, t.y - t.tipY), out = dt > 0 ? (d - lastX) / dt : 0;
        lastX = d;
        if (t.state == Tackle.FIGHT || t.state == Tackle.WATER) {
            float v = U.clamp(U.abs(out), 0, 5);
            clickWait -= dt * v * 5.5f;
            if (clickWait <= 0 && v > 0.25f) {
                clickWait = Math.max(0, clickWait + 1);
                play(out > 0 ? "click" : "wind", (t.state == Tackle.FIGHT ? 0.16f : 0.05f) + 0.05f * v, 0.95f + 0.1f * next(), -0.15f);
            }
        }
        if (t.state == Tackle.FIGHT) {
            creakWait -= dt * (0.2f + 2.2f * U.sat(t.tension - 0.55f) + 5 * t.strain);
            if (creakWait <= 0) {
                creakWait = 0.8f + 0.7f * next();
                play(next() < 0.5f ? "creak0" : "creak1", 0.12f + 0.35f * U.sat(t.tension - 0.5f), 0.9f + 0.5f * t.strain + 0.15f * next(), -0.1f);
            }
            if (t.strain > 0.3f) {
                hum -= dt;
                if (hum <= 0) {
                    hum = 0.30f - 0.16f * t.strain;
                    play("strain", 0.12f + 0.35f * t.strain, 0.9f + 0.6f * t.strain, 0);
                }
            }
        }
        lapWait -= dt;
        if (lapWait <= 0 && p.water.on != Water.ICE) {
            lapWait = 1.8f + 2.4f * next();
            play("lap" + (int) (next() * 2.99f), 0.07f + 0.06f * next(), 0.85f + 0.3f * next(), next() - 0.6f);
        }
    }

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
                if (!on && ps[0].vol < 0.0005f) continue;
                for (Part p : ps) {
                    float aim = on ? p.aim : 0;
                    p.vol += (aim - p.vol) * (on ? 0.00004f : 0.0001f);
                    // All parts keep running so that they stay together.
                    float x = p.next() * p.vol * 0.50f;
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
