package penny.audio;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import penny.gfx.Assets;

/** Mixes the effects and a small tin-toy band into one stereo stream. */
public final class Sound {
    public static final int RATE = 48000;
    private static final int VOICES = 40;

    private static final class Clip {
        String name;
        int note;
        short[] data;
    }

    private static final class Voice {
        Clip clip;
        double at, step;
        float left, right;
        boolean music;
    }

    private static final class Piece {
        String name;
        double tempo, length;
        double[] beat = new double[256];
        Clip[] ins = new Clip[256];
        float[] note = new float[256], loud = new float[256];
        int n;
    }

    private static final class Ask {
        String name;
        float vol, pan, pitch;
    }

    private final Map<String, Clip> clips = new HashMap<String, Clip>();
    private Piece[] pieces;
    private final Voice[] voices = new Voice[VOICES];
    private final ConcurrentLinkedQueue<Ask> asks = new ConcurrentLinkedQueue<Ask>();
    /** The sound switch: 0 all, 1 no music, 2 silent. */
    public volatile int level;
    /** Another app is playing: the game's own music stays out of its way. */
    public volatile boolean otherMusic;
    /** Time running backwards bends the band down; a crash stops it for a moment. */
    public volatile float bend = 1;
    private volatile int wanted = -1;
    private int piece = -1, next;
    private double beat;
    private float gain, slur = 1;
    private float[] mix = new float[0];
    private final float[] echoL = new float[2399], echoR = new float[3121];
    private int el, er;
    private Assets assets;

    public Sound(Assets a) {
        assets = a;
        for (int i = 0; i < VOICES; i++) voices[i] = new Voice();
    }

    private void load() {
        byte[] b = assets.bytes("sounds.bin");
        int[] p = {0};
        int n = integer(b, p);
        for (int i = 0; i < n; i++) {
            Clip c = new Clip();
            int l = integer(b, p);
            char[] name = new char[l];
            for (int k = 0; k < l; k++) name[k] = (char) b[p[0]++];
            c.name = new String(name);
            c.note = integer(b, p);
            c.data = decode(b, p, integer(b, p));
            clips.put(c.name, c);
        }
        java.util.List<Piece> l = new java.util.ArrayList<Piece>();
        Piece q = null;
        for (String line : assets.text("music.txt").trim().split("\n")) {
            String[] t = line.split(" ");
            if (t[0].equals("piece")) {
                q = new Piece();
                q.name = t[1];
                q.tempo = Double.parseDouble(t[2]);
                q.length = Double.parseDouble(t[3]);
                l.add(q);
                continue;
            }
            if (q.n == q.beat.length) {
                q.beat = java.util.Arrays.copyOf(q.beat, q.n * 2);
                q.ins = java.util.Arrays.copyOf(q.ins, q.n * 2);
                q.note = java.util.Arrays.copyOf(q.note, q.n * 2);
                q.loud = java.util.Arrays.copyOf(q.loud, q.n * 2);
            }
            q.beat[q.n] = Double.parseDouble(t[0]);
            q.ins[q.n] = clips.get(t[1]);
            q.note[q.n] = Float.parseFloat(t[2]);
            q.loud[q.n++] = Float.parseFloat(t[3]);
        }
        pieces = l.toArray(new Piece[0]);
        assets = null;
    }

    private static int integer(byte[] b, int[] p) {
        int v = 0;
        for (int i = 0; i < 4; i++) v = v << 8 | b[p[0]++] & 255;
        return v;
    }

    private static final int[] STEP = {7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107,
        118, 130, 143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411,
        1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635,
        13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767};

    private static short[] decode(byte[] b, int[] p, int n) {
        short[] out = new short[n];
        int v = 0, i = 0;
        for (int k = 0; k < n; k++) {
            int c = (k & 1) == 0 ? b[p[0]] & 15 : b[p[0]++] >> 4 & 15, s = STEP[i], d = s >> 3;
            if ((c & 4) != 0) d += s;
            if ((c & 2) != 0) d += s >> 1;
            if ((c & 1) != 0) d += s >> 2;
            v = Math.max(-32768, Math.min(32767, (c & 8) != 0 ? v - d : v + d));
            i = Math.max(0, Math.min(88, i + ((c & 4) == 0 ? -1 : ((c & 3) + 1) * 2)));
            out[k] = (short) v;
        }
        if ((n & 1) != 0) p[0]++;
        return out;
    }

    // ---- What the game asks for --------------------------------------------------------------------------------------

    public void play(String name, float vol, float pan, float pitch) {
        if (level == 2 || asks.size() > 30) return;
        Ask a = new Ask();
        a.name = name;
        a.vol = vol;
        a.pan = pan;
        a.pitch = pitch;
        asks.add(a);
    }

    /** The tune of a world, or -1 for quiet. */
    public void tune(int i) {
        wanted = i;
    }

    // ---- The sound thread --------------------------------------------------------------------------------------------

    private void start(Clip c, float vol, float pan, double step, boolean music) {
        if (c == null) return;
        Voice v = null;
        double most = -1;
        for (Voice k : voices) {
            if (k.clip == null) {
                v = k;
                break;
            }
            double done = k.at / k.clip.data.length;
            if (done > most) {
                most = done;
                v = k;
            }
        }
        v.at = 0;
        v.step = step * 32000 / RATE;
        v.left = vol * (float) Math.sqrt(.5f * (1 - pan));
        v.right = vol * (float) Math.sqrt(.5f * (1 + pan));
        v.music = music;
        v.clip = c;
    }

    public void render(short[] out, int frames) {
        if (assets != null) load();
        if (mix.length < frames * 2) mix = new float[frames * 2];
        java.util.Arrays.fill(mix, 0, frames * 2, 0);
        for (Ask a = asks.poll(); a != null; a = asks.poll()) start(clips.get(a.name), a.vol, a.pan, a.pitch, false);
        boolean on = level == 0 && !otherMusic && wanted >= 0;
        float goal = on && wanted == piece ? .5f : 0;
        if (gain < .01f && wanted != piece) {
            piece = wanted;
            next = 0;
            beat = -.5;
        }
        slur += (bend - slur) * .05f;
        if (piece >= 0 && on) {
            Piece q = pieces[piece];
            beat += frames / (double) RATE * q.tempo / 60 * Math.max(0, slur);
            while (next < q.n && q.beat[next] <= beat) {
                float pan = q.ins[next].name.equals("bass") ? 0 : ((next * 7) % 5 - 2) * .14f;
                start(q.ins[next], q.loud[next] * .62f, pan, Math.pow(2, (q.note[next] - q.ins[next].note) / 12), true);
                next++;
            }
            if (beat >= q.length) {
                beat -= q.length;
                next = 0;
            }
        }
        float g0 = gain, g1 = gain + (goal - gain) * Math.min(1, frames / (RATE * .12f));
        if (Math.abs(goal - g1) < .004f) g1 = goal;
        gain = g1;
        for (Voice v : voices) {
            if (v.clip == null) continue;
            short[] d = v.clip.data;
            double at = v.at, step = v.step * (v.music ? .5 + .5 * Math.min(1, slur) : 1);
            for (int i = 0; i < frames; i++) {
                int k = (int) at;
                if (k + 1 >= d.length) {
                    v.clip = null;
                    break;
                }
                float f = (float) (at - k), s = (d[k] + (d[k + 1] - d[k]) * f) / 32768f;
                if (v.music) s *= g0 + (g1 - g0) * i / frames;
                mix[i * 2] += s * v.left;
                mix[i * 2 + 1] += s * v.right;
                at += step;
            }
            v.at = at;
        }
        for (int i = 0; i < frames; i++) {
            float l = mix[i * 2], r = mix[i * 2 + 1], a = echoL[el], b = echoR[er];
            // A small room.
            echoL[el] = (l + b * .5f) * .55f;
            echoR[er] = (r + a * .5f) * .55f;
            el = (el + 1) % echoL.length;
            er = (er + 1) % echoR.length;
            out[i * 2] = soft(l + a * .16f);
            out[i * 2 + 1] = soft(r + b * .16f);
        }
    }

    private static short soft(float x) {
        x *= 1.1f;
        float a = Math.abs(x);
        if (a > .6f) a = .6f + .4f * (1 - 1 / (1 + (a - .6f) * 2.5f));
        return (short) (Math.signum(x) * a * 32000);
    }
}
