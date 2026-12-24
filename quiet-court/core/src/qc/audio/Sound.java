package qc.audio;

import java.util.Random;

/**
 * All sound. Strikes, bounces, steps and places are recordings layered and varied beforehand (see art/sounds); the slow
 * music is made while the game runs. render is called from the audio thread; everything else may be called from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int HIT = 0, HIT_SOFT = 1, HIT_HARD = 2, BOUNCE = 3, BOUNCE_CLAY = 4, BOUNCE_GRASS = 5, BOUNCE_WOOD = 6, BOUNCE_CARPET = 7,
            NET = 8, CORD = 9, TAP = 10, POINT = 11, REST = 12, WIN = 13, STEP = 14, STEP_CLAY = 15, STEP_GRASS = 16, STEP_SNOW = 17,
            SLIDE = 18, SQUEAK = 19, SWING = 20, TARGET = 21, READY = 22, COUNT = 23;
    private static final String[] NAMES = {"hit", "hit_soft", "hit_hard", "bounce_hard", "bounce_clay", "bounce_grass", "bounce_wood", "bounce_carpet",
            "net", "cord", "tap", "clap", null, "clap_long", "step_hard", "step_clay", "step_grass", "step_snow",
            "slide", "squeak", "swing", null, null};
    /** Loops heard at each place, and how loud: two apiece. */
    private static final String[][] PLACES = {{"sea", "open"}, {"leaves", null}, {"leaves", "water"}, {"open", "crickets"},
            {"city", null}, {"open", null}, {"water", null}, {"peak", null}};
    private static final float[][] LOUD = {{0.62f, 0.15f}, {0.5f, 0}, {0.42f, 0.14f}, {0.36f, 0.05f}, {0.5f, 0}, {0.4f, 0}, {0.34f, 0}, {0.42f, 0}};

    private static final class Clip {
        float[] s;
        float rate;
    }

    private final java.util.HashMap<String, Clip[]> clips = new java.util.HashMap<String, Clip[]>();
    private final Clip[][] fx = new Clip[COUNT][];
    private final int[] last = new int[COUNT];

    private static final int VOICES = 32, FX = 0, MUSIC = 1, PLACE = 2;
    private final float[][] vData = new float[VOICES][];
    private final double[] vPos = new double[VOICES], vRate = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES], vDull = new float[VOICES], vLow = new float[VOICES];
    private final int[] vBus = new int[VOICES];
    // Requests cross threads through a small ring.
    private final int[] qId = new int[64];
    private final float[] qGain = new float[64], qPan = new float[64], qRate = new float[64], qFar = new float[64];
    private volatile int qHead;
    private int qTail;

    public volatile float effects = 1, ambience = 0.7f, music = 0.5f;
    /** Set while another app is playing music; the game's own music then stays silent. */
    public volatile boolean otherMusic;
    public volatile int place = -1;
    /** Fades everything out while the app is in the background or paused. */
    public volatile float master = 1;
    private float masterNow, ambNow, musNow;
    private int placeNow = -1;

    private final Random rnd = new Random(9);
    private double t;
    private final double[] loopAt = new double[4];
    private final Clip[] loop = new Clip[2];
    private final int[] loopOf = {-1, -1};
    private float callT = 1.5f;
    private final Tone[] tones = new Tone[20];
    private double beat;
    private int step;
    private float[] echoL = new float[21600], echoR = new float[27200];
    private int eL, eR;

    private static final class Tone {
        double ph, ph2, f, slide, vib;
        float a, dec, att, env, pan, fm;
        double left;
        boolean on;
    }

    public Sound() {
        for (int i = 0; i < tones.length; i++) tones[i] = new Tone();
        try {
            load(qc.gfx.Assets.get("sounds.bin"));
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
        for (int i = 0; i < COUNT; i++) if (NAMES[i] != null) fx[i] = clips.get(NAMES[i]);
    }

    private void load(byte[] file) throws java.io.IOException {
        java.io.DataInputStream in = new java.io.DataInputStream(new java.io.BufferedInputStream(new java.util.zip.InflaterInputStream(new java.io.ByteArrayInputStream(file)), 1 << 16));
        int n = in.readInt();
        for (int i = 0; i < n; i++) {
            byte[] name = new byte[in.readUnsignedByte()];
            in.readFully(name);
            Clip c = new Clip();
            c.rate = in.readInt() / (float) RATE;
            boolean packed = in.readBoolean();
            c.s = new float[in.readInt()];
            byte[] b = new byte[packed ? (c.s.length + 1) / 2 : c.s.length * 2];
            in.readFully(b);
            if (packed) unpack(b, c.s);
            else for (int k = 0; k < c.s.length; k++) c.s[k] = (short) (b[2 * k] & 255 | b[2 * k + 1] << 8) / 32768f;
            String key = new String(name, "US-ASCII");
            Clip[] old = clips.get(key), all = new Clip[old == null ? 1 : old.length + 1];
            if (old != null) System.arraycopy(old, 0, all, 0, old.length);
            all[all.length - 1] = c;
            clips.put(key, all);
        }
    }

    /** IMA ADPCM, four bits for each sample. */
    private static void unpack(byte[] b, float[] o) {
        int[] step = new int[89];
        // The usual table of step sizes
        String table = "7 8 9 10 11 12 13 14 16 17 19 21 23 25 28 31 34 37 41 45 50 55 60 66 73 80 88 97 107 118 130 143 157 173 190 209 230 253 279 307 337 371 408 449 494 544 598 658 724 796 876 963 1060 1166 1282 1411 1552 1707 1878 2066 2272 2499 2749 3024 3327 3660 4026 4428 4871 5358 5894 6484 7132 7845 8630 9493 10442 11487 12635 13899 15289 16818 18500 20350 22385 24623 27086 29794 32767";
        int at = 0;
        for (String q : table.split(" ")) step[at++] = Integer.parseInt(q);
        int p = 0, i = 0;
        for (int k = 0; k < o.length; k++) {
            int c = b[k >> 1] >> ((k & 1) * 4) & 15, st = step[i], r = st >> 3;
            if ((c & 4) != 0) r += st;
            if ((c & 2) != 0) r += st >> 1;
            if ((c & 1) != 0) r += st >> 2;
            p = Math.max(-32768, Math.min(32767, (c & 8) != 0 ? p - r : p + r));
            int m = c & 7;
            i = Math.max(0, Math.min(88, i + (m < 4 ? -1 : (m - 3) * 2)));
            o[k] = p / 32768f;
        }
    }

    public void play(int id, float gain, float pan, float rate) {
        play(id, gain, pan, rate, 0);
    }

    /** far: 0 beside the listener, 1 across the court, where the air takes the edge off. */
    public synchronized void play(int id, float gain, float pan, float rate, float far) {
        int h = qHead;
        qId[h & 63] = id;
        qGain[h & 63] = gain;
        qPan[h & 63] = pan;
        qRate[h & 63] = rate;
        qFar[h & 63] = far;
        qHead = h + 1;
    }

    private void take() {
        int h = qHead;
        if (h - qTail > 60) qTail = h - 60;
        while (qTail < h) {
            int k = qTail++ & 63, id = qId[k];
            float g = qGain[k];
            if (fx[id] != null) {
                // Never the same recording twice running
                int n = fx[id].length, v = n < 2 ? 0 : (last[id] + 1 + rnd.nextInt(n - 1)) % n;
                last[id] = v;
                voice(fx[id][v], g, qPan[k], qRate[k], qFar[k], FX, 0);
            }
            switch (id) {
                case POINT:
                    note("wood", 0, 0.30f * g, -0.1f, 0, FX);
                    note("wood", 7, 0.30f * g, 0.1f, 0.10f, FX);
                    break;
                case REST:
                    note("wood", -5, 0.26f * g, 0, 0, FX);
                    break;
                case WIN: {
                    int[] up = {-5, 0, 4, 7, 12};
                    for (int i = 0; i < 5; i++) note("wood", up[i], 0.34f * g, i * 0.12f - 0.25f, i * 0.15f, FX);
                    break;
                }
                case TARGET:
                    note("wood", 4, 0.34f * g, 0, 0, FX);
                    note("wood", 11, 0.30f * g, 0, 0.07f, FX);
                    break;
                case READY:
                    note("harp", -12, 0.20f * g, 0, 0, FX);
                    break;
                default:
            }
        }
    }

    /** An instrument's note, in semitones above its own pitch, after a wait in seconds. */
    private void note(String name, double up, float gain, float pan, float wait, int bus) {
        voice(clips.get(name)[0], gain, pan, (float) Math.pow(2, up / 12), 0, bus, wait);
    }

    private void voice(Clip c, float gain, float pan, float rate, float far, int bus, float wait) {
        int slot = 0;
        double most = -1;
        for (int i = 0; i < VOICES; i++) {
            if (vData[i] == null) { slot = i; break; }
            if (vPos[i] > most) { most = vPos[i]; slot = i; }
        }
        vData[slot] = c.s;
        vRate[slot] = rate * c.rate;
        vPos[slot] = -wait * RATE * vRate[slot];
        vBus[slot] = bus;
        vDull[slot] = 1 - 0.72f * far;
        vLow[slot] = 0;
        float p = Math.max(-1, Math.min(1, pan)) * 0.7f;
        vL[slot] = gain * (float) Math.sqrt((1 - p) / 2) * 1.25f;
        vR[slot] = gain * (float) Math.sqrt((1 + p) / 2) * 1.25f;
    }

    private static float at(float[] d, double p) {
        int i = (int) p;
        float a = d[i], b = d[i + 1 < d.length ? i + 1 : 0];
        return a + (b - a) * (float) (p - i);
    }

    private void tone(double f, double slide, float a, float att, float dec, double secs, float pan, float fm, double vib) {
        for (Tone q : tones) {
            if (q.on) continue;
            q.on = true;
            q.ph = q.ph2 = 0;
            q.f = f; q.slide = slide; q.a = a; q.att = att; q.dec = dec; q.left = secs; q.pan = pan; q.fm = fm; q.vib = vib;
            q.env = 0;
            return;
        }
    }

    /** Fills interleaved stereo samples. */
    public void render(short[] out, int frames) {
        take();
        float fxGain = effects * 1.3f;
        for (int i = 0; i < frames; i++) {
            masterNow += (master - masterNow) * 0.0003f;
            float l = 0, r = 0, ml = 0, mr = 0;
            for (int v = 0; v < VOICES; v++) {
                float[] d = vData[v];
                if (d == null) continue;
                double p = vPos[v];
                vPos[v] += vRate[v];
                if (p < 0) continue;
                if (p + 1 >= d.length) {
                    vData[v] = null;
                    continue;
                }
                vLow[v] += (at(d, p) - vLow[v]) * vDull[v];
                float q = vLow[v];
                if (vBus[v] == FX) {
                    l += q * vL[v] * fxGain;
                    r += q * vR[v] * fxGain;
                } else {
                    float g = vBus[v] == MUSIC ? musNow : ambNow;
                    ml += q * vL[v] * g;
                    mr += q * vR[v] * g;
                }
            }

            // The place, cross-faded when it changes. Each side hears another part of the loop, and the two drift apart.
            boolean same = placeNow == place;
            ambNow += ((same ? ambience : 0) - ambNow) * 0.00006f;
            if (!same && ambNow < 0.01f) placeNow = place;
            if (ambNow > 0.002f && placeNow >= 0) {
                for (int k = 0; k < 2; k++) {
                    String name = PLACES[placeNow][k];
                    if (name == null) continue;
                    if (loop[k] == null || loopOf[k] != placeNow) {
                        loop[k] = clips.get(name)[0];
                        loopOf[k] = placeNow;
                        loopAt[k * 2] = 0;
                        loopAt[k * 2 + 1] = loop[k].s.length * 0.47;
                    }
                    float[] d = loop[k].s;
                    float g = LOUD[placeNow][k] * ambNow * (0.8f + 0.2f * (float) Math.sin(t * 0.23 + k * 2)), h = 1.6f - g / (LOUD[placeNow][k] * ambNow);
                    l += at(d, loopAt[k * 2]) * g;
                    r += at(d, loopAt[k * 2 + 1]) * LOUD[placeNow][k] * ambNow * h;
                    loopAt[k * 2] += loop[k].rate * 0.985;
                    loopAt[k * 2 + 1] += loop[k].rate * 0.93;
                    if (loopAt[k * 2] >= d.length) loopAt[k * 2] -= d.length;
                    if (loopAt[k * 2 + 1] >= d.length) loopAt[k * 2 + 1] -= d.length;
                }
            }

            if ((i & 63) == 0) schedule(64f / RATE);
            float tl = ml, tr = mr;
            for (Tone q : tones) {
                if (!q.on) continue;
                q.left -= 1.0 / RATE;
                if (q.left > 0) q.env += (1 - q.env) * q.att;
                else q.env *= q.dec;
                if (q.left <= 0 && q.env < 0.0004f) {
                    q.on = false;
                    continue;
                }
                q.f += q.slide / RATE;
                double f = q.f * (1 + q.vib * Math.sin(q.ph2 * 0.02));
                q.ph += 2 * Math.PI * f / RATE;
                q.ph2 += 2 * Math.PI * 25 * 2 / RATE * 6;
                float s = (float) Math.sin(q.ph + q.fm * Math.sin(q.ph * 2)) * q.env * q.a;
                tl += s * (1 - q.pan);
                tr += s * (1 + q.pan);
            }
            // A soft pair of echoes for the music and the birds.
            float el = echoL[eL], er = echoR[eR];
            l += tl + el * 0.8f;
            r += tr + er * 0.8f;
            echoL[eL] = tl * 0.55f + er * 0.36f;
            echoR[eR] = tr * 0.55f + el * 0.36f;
            if (++eL == echoL.length) eL = 0;
            if (++eR == echoR.length) eR = 0;
            t += 1.0 / RATE;

            out[i * 2] = clip(l * masterNow);
            out[i * 2 + 1] = clip(r * masterNow);
        }
    }

    private static short clip(float v) {
        v *= 0.85f;
        // Gentle rounding instead of a hard edge when many things sound at once.
        v = v / (1 + Math.abs(v) * 0.35f);
        return (short) (Math.max(-1, Math.min(1, v)) * 32000);
    }

    private static final int[][] CHORDS = {{0, 7, 14, 16}, {-3, 4, 12, 19}, {-7, 5, 9, 16}, {-5, 2, 7, 14}, {-3, 4, 7, 12}, {-7, 0, 9, 12}};
    private static final int[] PENTA = {0, 2, 4, 7, 9, 12, 14, 16, 19, 21};

    private void schedule(float dt) {
        musNow += ((otherMusic ? 0 : music) - musNow) * 0.01f;
        if (musNow > 0.02f) {
            beat -= dt;
            if (beat <= 0) {
                beat = 1.15;
                // Slow broken chords on a harp, with a felt piano answering now and then
                int[] c = CHORDS[(step / 8 + step / 48) % CHORDS.length];
                if (step % 8 == 0) for (int k = 0; k < c.length; k++)
                    tone(196 * Math.pow(2, c[k] / 12.0), 0, 0.020f * musNow, 0.00002f, 0.99997f, 8.2, (k - 1.5f) * 0.35f, 0.10f, 0.0015);
                if (step % 8 < 4) note("harp", c[step % 4] - 17, 0.15f - 0.02f * (step % 4), step % 4 * 0.2f - 0.3f, rnd.nextFloat() * 0.03f, MUSIC);
                if (rnd.nextFloat() < 0.36f) note("felt", PENTA[rnd.nextInt(PENTA.length)] - 17, 0.10f + 0.05f * rnd.nextFloat(), rnd.nextFloat() - 0.5f, 0.02f + rnd.nextInt(2) * 0.57f, MUSIC);
                step++;
            }
        }
        if (ambNow < 0.05f || placeNow < 0) return;
        callT -= dt;
        if (callT > 0) return;
        float pan = rnd.nextFloat() * 1.4f - 0.7f;
        callT = 5 + rnd.nextFloat() * 11;
        // Birds in the woods, the garden, the fields and the glasshouse
        if (placeNow == 1 || placeNow == 2 || placeNow == 3 || placeNow == 6) {
            Clip[] b = clips.get("bird");
            voice(b[rnd.nextInt(b.length)], 0.10f + 0.10f * rnd.nextFloat(), pan, 0.72f + 0.22f * rnd.nextFloat(), 0.35f + 0.4f * rnd.nextFloat(), PLACE, 0);
            if (rnd.nextFloat() < 0.3f) callT = 1.2f + rnd.nextFloat();
        }
    }
}
