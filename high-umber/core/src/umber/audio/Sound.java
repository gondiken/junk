package umber.audio;

/**
 * All sound. Hands, shoes, rope, birds and instruments are recordings (see assets/SOUND-CREDITS.txt); the tunes were written for
 * the game and are played on those instruments while it runs. render is called from the audio thread, everything else from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int GRAB = 0, STEP = 1, SLIP = 2, CATCH = 3, CLIP = 4, KNIFE = 5, TAP = 6, CLOTH = 7, CREAK = 8, WEAR = 9;
    private static final int HARP = 10, GUITAR = 17, CELLO = 24, AIR = 30;
    private static final int BIRDS = AIR, GULLS = AIR + 1, CRICKETS = AIR + 2, RIVER = AIR + 3, OWL = AIR + 4, CHIMES = AIR + 5;
    private static final float[] LEVEL = {0.55f, 0.42f, 0.5f, 0.6f, 0.45f, 0.30f, 0.45f, 0.30f, 0.35f, 0.4f};

    public volatile boolean on = true, music = true;
    /** Another app is playing: its music goes first. */
    public volatile boolean otherMusic;
    /** Off while the game is out of sight. */
    public volatile boolean awake = true;

    // ---- Recordings ----------------------------------------------------------------------------------------------------

    private volatile short[][] data = new short[0][];
    private int[] rate = new int[0], note = new int[0];
    private float[] even = new float[0];

    /** Takes assets/sounds.bin: a count, then name, length, channels and rate of each recording, then all the samples. */
    public void load(byte[] b) {
        int n = word(b, 0), at = 4 + n * 28;
        short[][] d = new short[n][];
        int[] r = new int[n], m = new int[n];
        float[] e = new float[n];
        for (int i = 0; i < n; i++) {
            int o = 4 + i * 28, len = word(b, o + 16) * word(b, o + 20);
            r[i] = word(b, o + 24);
            d[i] = new short[len];
            for (int k = 0; k < len; k++, at += 2) d[i][k] = (short) (b[at] & 255 | b[at + 1] << 8);
            e[i] = 1;
            if (i >= HARP && i < AIR) {
                m[i] = (b[o + 1] - '0') * 10 + b[o + 2] - '0';
                // The notes were recorded at different strengths; here they sound alike.
                double sum = 0;
                int w = Math.min(len, r[i] * 3 / 4);
                for (int k = 0; k < w; k++) sum += d[i][k] * (double) d[i][k];
                e[i] = (float) Math.min(2.2, 0.17 * 32768 / Math.sqrt(sum / w));
            }
        }
        rate = r;
        note = m;
        even = e;
        data = d;
    }

    private static int word(byte[] b, int o) { return b[o] & 255 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | b[o + 3] << 24; }

    // ---- What the game asks for: a small ring between the two threads ----------------------------------------------------------

    private static final int ASK = 64, WIN = 100, CHORD = 101;
    private final int[] askWhat = new int[ASK];
    private final float[] askLoud = new float[ASK], askPitch = new float[ASK], askPan = new float[ASK];
    private volatile int asked, heard;

    public void play(int what, float loud, float pitch, float pan) {
        int i = asked;
        if (i - heard >= ASK) return;
        askWhat[i & ASK - 1] = what;
        askLoud[i & ASK - 1] = loud;
        askPitch[i & ASK - 1] = pitch;
        askPan[i & ASK - 1] = pan;
        asked = i + 1;
    }

    /** A climb is done: a few rising notes, more of them without a fall. */
    public void win(boolean clean) { play(WIN, clean ? 1 : 0, 1, 0); }

    /** A hand took hold: one note of the tune's chord, higher up the higher the climber is. */
    public void chord(int step) { play(CHORD, 1, step, 0); }

    private volatile int place;
    private volatile float height;
    private volatile boolean climbing;

    public void place(int place, float height, boolean climbing) {
        this.place = Math.max(0, Math.min(9, place));
        this.height = height;
        this.climbing = climbing;
    }

    // ---- Voices --------------------------------------------------------------------------------------------------------------

    private static final int VOICES = 40;
    private final short[][] vData = new short[VOICES][];
    private final double[] vAt = new double[VOICES], vStep = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES], vEcho = new float[VOICES];
    /** Loudness now, and how it changes each frame: in, then out after so many frames. */
    private final float[] vNow = new float[VOICES], vIn = new float[VOICES], vOut = new float[VOICES];
    private final int[] vLeft = new int[VOICES], vKind = new int[VOICES];

    private void voice(int kind, int sample, float loud, double pitch, float pan, float in, float hold, float out, float echo) {
        if (sample >= data.length) return;
        int free = -1;
        double most = -1;
        for (int i = 0; i < VOICES; i++) {
            if (vData[i] == null) { free = i; break; }
            // None left: the one nearest its end goes.
            double done = vKind[i] == 2 ? 0 : vAt[i] / vData[i].length;
            if (done > most) { most = done; free = i; }
        }
        int i = free;
        vData[i] = data[sample];
        vAt[i] = 0;
        vStep[i] = pitch * rate[sample] / RATE;
        double a = (pan + 1) * Math.PI / 4;
        vL[i] = loud * even[sample] * (float) Math.cos(a) * 1.3f / 32768;
        vR[i] = loud * even[sample] * (float) Math.sin(a) * 1.3f / 32768;
        vEcho[i] = echo;
        vNow[i] = in <= 0 ? 1 : 0;
        vIn[i] = in <= 0 ? 1 : 1 / (in * RATE);
        vOut[i] = 1 / (out * RATE);
        vLeft[i] = (int) (hold * RATE);
        vKind[i] = kind;
    }

    /** One note on the instrument whose recordings start at first, from the nearest one there is. */
    private void tone(int first, int count, int midi, float loud, float pan, float in, float hold, float out, float echo) {
        int best = first;
        for (int i = first; i < first + count && i < note.length; i++) if (Math.abs(note[i] - midi) < Math.abs(note[best] - midi)) best = i;
        if (best >= note.length) return;
        voice(1, best, loud, Math.pow(2, (midi - note[best]) / 12.0), pan, in, hold, out, echo);
    }

    private void harp(int midi, float loud, float pan) { tone(HARP, 7, midi, loud, pan, 0, 2.2f, 1.2f, 0.5f); }
    private void guitar(int midi, float loud, float pan) { tone(GUITAR, 7, midi, loud, pan, 0, 1.6f, 0.7f, 0.35f); }
    private void cello(int midi, float loud, float secs) { tone(CELLO, 6, midi, loud, 0.12f, 0.35f, Math.min(secs, 1.9f), 0.7f, 0.45f); }

    // ---- The tunes -------------------------------------------------------------------------------------------------------------

    /** For each place: beats a minute, home note, and the steps of its scale. */
    private static final int[][] SCALE = {
        {66, 50, 0, 2, 4, 7, 9}, {56, 45, 0, 2, 3, 7, 10}, {60, 47, 0, 2, 5, 7, 9}, {70, 48, 0, 4, 5, 7, 11}, {62, 52, 0, 2, 4, 6, 9}, {50, 45, 0, 3, 5, 7, 10}, {58, 50, 0, 2, 5, 7, 11},
        {64, 49, 0, 2, 3, 7, 9}, {72, 52, 0, 2, 4, 7, 9}, {54, 47, 0, 2, 4, 6, 7},
    };
    /** Four chords to a tune, as a bass step and three more notes above home, in half tones. */
    private static final int[][][] CHORDS = {
        {{0, 7, 16, 21}, {-3, 4, 12, 16}, {5, 12, 16, 21}, {7, 14, 19, 23}},
        {{0, 7, 15, 22}, {-4, 3, 8, 15}, {3, 10, 15, 19}, {-2, 5, 14, 17}},
        {{0, 7, 14, 17}, {-2, 5, 14, 17}, {5, 9, 12, 21}, {0, 7, 12, 14}},
        {{0, 7, 16, 23}, {5, 12, 16, 21}, {-3, 4, 12, 19}, {5, 9, 16, 19}},
        {{0, 7, 14, 16}, {2, 9, 14, 18}, {-3, 4, 12, 16}, {0, 9, 14, 18}},
        {{0, 7, 15, 19}, {5, 12, 15, 20}, {-4, 3, 12, 15}, {0, 7, 14, 19}},
        {{0, 7, 14, 19}, {-5, 2, 11, 14}, {-3, 4, 12, 16}, {5, 12, 16, 19}},
        {{0, 7, 15, 21}, {5, 9, 14, 17}, {-2, 5, 14, 19}, {0, 7, 14, 15}},
        {{0, 7, 16, 19}, {7, 14, 19, 23}, {-3, 4, 16, 19}, {5, 12, 17, 21}},
        {{0, 7, 16, 18}, {2, 9, 14, 18}, {-5, 2, 11, 16}, {0, 7, 11, 16}},
    };
    /** Melodies for the guitar over four bars of six: steps of the scale, 9 is a rest. */
    private static final int[][] LINE = {
        {4, 9, 5, 6, 9, 9, 5, 9, 4, 2, 9, 9, 3, 9, 4, 5, 9, 7, 6, 9, 9, 9, 9, 9},
        {7, 9, 9, 6, 5, 9, 4, 9, 9, 9, 9, 9, 5, 9, 9, 4, 3, 9, 2, 9, 9, 9, 9, 9},
        {5, 6, 9, 5, 9, 4, 5, 9, 9, 9, 9, 9, 3, 4, 9, 5, 9, 2, 3, 9, 9, 9, 9, 9},
        {7, 9, 6, 9, 5, 9, 6, 9, 9, 4, 9, 9, 5, 9, 4, 9, 3, 9, 4, 9, 9, 9, 9, 9},
        {5, 9, 9, 7, 9, 8, 7, 9, 9, 9, 9, 5, 6, 9, 9, 5, 9, 4, 3, 9, 9, 9, 9, 9},
        {5, 9, 9, 9, 6, 9, 4, 9, 9, 9, 9, 9, 3, 9, 9, 9, 5, 9, 2, 9, 9, 9, 9, 9},
        {4, 9, 5, 9, 7, 9, 6, 9, 9, 5, 9, 9, 4, 9, 5, 9, 3, 9, 4, 9, 9, 9, 9, 9},
        {5, 5, 9, 7, 9, 6, 9, 5, 9, 9, 9, 9, 4, 4, 9, 6, 9, 5, 9, 3, 9, 9, 9, 9},
        {5, 6, 7, 9, 8, 9, 7, 9, 5, 9, 9, 9, 6, 7, 8, 9, 7, 9, 5, 9, 9, 9, 9, 9},
        {8, 9, 7, 9, 5, 9, 9, 6, 9, 5, 9, 9, 7, 9, 5, 9, 4, 9, 9, 3, 9, 9, 9, 9},
    };
    private static final int[][] ROLL = {{0, 2, 1, 3, 2, 1}, {0, 9, 1, 2, 9, 3}, {0, 1, 2, 9, 3, 2}, {0, 9, 2, 1, 3, 9}};
    /** Six eighths to a bar, eight bars to a verse, then two of quiet. */
    private int tick = -1, verse, tune;
    private double toTick = 1.2 * RATE;
    private float loudMusic, loudAll;
    private int[] chordNow = CHORDS[0][0];
    private int seed = 7;

    private float chance() {
        seed = seed * 1103515245 + 12345;
        return (seed >>> 8 & 0xFFFF) / 65536f;
    }

    private static int scale(int tune, int step) { return SCALE[tune][1] + 12 * (step / 5) + SCALE[tune][2 + step % 5]; }

    private void beat() {
        tick++;
        if (tick >= 60) {
            tick = 0;
            verse++;
        }
        // The tune changes with the place, at the start of a bar.
        if (tick % 6 == 0 && tune != place) {
            tune = place;
            tick = 0;
            verse = 0;
        }
        toTick += RATE * 30.0 / SCALE[tune][0] * (1 + 0.03 * Math.sin(tick * 0.5));
        int bar = tick / 6, in = tick % 6, home = SCALE[tune][1];
        if (bar >= 8) return;
        chordNow = CHORDS[tune][bar / 2 % 4];
        boolean low = !climbing || height < 0.3f, high = climbing && height > 0.62f;
        float swell = 0.85f + 0.15f * (float) Math.sin((bar + in / 6f) * 0.785f);
        // The harp rolls the chord, a little differently each verse; low on the wall only every other bar moves.
        int k = ROLL[(verse + bar / 4 + tune) % 4][in];
        if (k < 9 && (bar % 2 == 0 || !low || in == 0)) harp(home + 12 + chordNow[k], (in == 0 ? 0.34f : 0.24f) * swell * (0.9f + 0.2f * chance()), -0.35f + 0.12f * k);
        if (in == 0 && bar % 2 == 0) guitar(home + chordNow[0] - (home + chordNow[0] > 51 ? 12 : 0), 0.26f, 0.2f);
        // The guitar sings in every second verse, and always near the top.
        int s = LINE[tune > 6 || (tune + verse / 2) % 7 == tune || verse % 4 < 2 ? tune : (tune + 3) % 7][tick % 24];
        if (s < 9 && (verse % 2 == 1 || high) && (bar < 4 || !low)) guitar(scale(tune, s) + 12, 0.34f * swell, 0.25f);
        if (in == 0 && bar % 2 == 0 && (!low || verse % 2 == 1)) {
            int n = home + chordNow[0];
            cello(n > 52 ? n - 12 : n, high ? 0.20f : 0.15f, 2);
            if (high) cello(home + chordNow[1] > 62 ? home + chordNow[1] - 12 : home + chordNow[1], 0.13f, 2);
        }
    }

    // ---- The air of a place: now and then, with quiet between ------------------------------------------------------------------

    private static final int[][] AIRS = {{BIRDS, BIRDS}, {GULLS, RIVER}, {CRICKETS, CHIMES}, {RIVER, BIRDS}, {GULLS, BIRDS}, {OWL, CRICKETS}, {BIRDS, OWL}, {CRICKETS, BIRDS}, {CHIMES, GULLS}, {RIVER, RIVER}};
    private double toAir = 2.5 * RATE;
    private int airTurn;

    private void air() {
        int what = AIRS[place][airTurn++ % 2];
        if (what >= data.length) return;
        float secs = data[what].length / (float) rate[what], hold = Math.min(secs - 3.2f, 7 + 6 * chance());
        float loud = what == RIVER ? 0.8f : what == CRICKETS ? 0.22f : what == OWL ? 0.24f : 0.34f;
        voice(2, what, loud, 1, chance() * 1.2f - 0.6f, 1.5f, Math.max(1.5f, hold), 1.6f, 0.4f);
        toAir += RATE * (Math.max(3, hold) + 8 + 9 * chance());
    }

    // ---- Mixing ------------------------------------------------------------------------------------------------------------------

    /** The cliffs answer: four echoes that feed each other, losing their brightness as they go. */
    private static final int[] BACK = {3547, 4231, 5381, 6317};
    private final float[][] line = {new float[BACK[0]], new float[BACK[1]], new float[BACK[2]], new float[BACK[3]]};
    private final int[] lineAt = new int[4];
    private final float[] dull = new float[4];
    private float limit = 1;

    private void take(int i) {
        int what = askWhat[i];
        float loud = askLoud[i];
        if (what == WIN) {
            int home = SCALE[tune][1];
            int[] up = {0, 2, 4, 5, 7, 9, 10};
            double now = 0;
            for (int k = 0; k < (loud > 0 ? 7 : 5); k++) {
                later(home + 12 * (up[k] / 5) + SCALE[tune][2 + up[k] % 5] + 12, 0.42f, now);
                now += 0.15;
            }
            cello(home > 52 ? home - 12 : home, 0.28f, 2);
            guitar(home > 51 ? home - 12 : home, 0.4f, 0);
            // The tune steps back for it.
            toTick = Math.max(toTick, RATE * 2.6);
            tick = 47;
        } else if (what == CHORD) {
            int step = (int) askPitch[i];
            if (loudMusic > 0.05f) harp(SCALE[tune][1] + 24 + chordNow[1 + step % 3], 0.16f, 0.1f);
        } else voice(0, what, loud * LEVEL[what], askPitch[i] * (0.97 + 0.06 * chance()), askPan[i], 0, 9, 0.05f, what == CLIP || what == CATCH || what == GRAB ? 0.16f : 0.07f);
    }

    private final int[] lateNote = new int[8];
    private final float[] lateLoud = new float[8];
    private final double[] lateAt = new double[8];

    private void later(int midi, float loud, double secs) {
        for (int i = 0; i < 8; i++) if (lateLoud[i] == 0) {
            lateNote[i] = midi;
            lateLoud[i] = loud;
            lateAt[i] = secs * RATE;
            return;
        }
    }

    private float[] mixL = new float[0], mixR = mixL, mixE = mixL;

    /** Fills frames of 16-bit stereo. */
    public void render(short[] out, int frames) {
        if (mixL.length < frames) {
            mixL = new float[frames];
            mixR = new float[frames];
            mixE = new float[frames];
        }
        for (int i = 0; i < frames; i++) mixL[i] = mixR[i] = mixE[i] = 0;
        while (heard != asked) {
            take(heard & ASK - 1);
            heard = heard + 1;
        }
        boolean tunes = music && !otherMusic && awake;
        if (tunes || loudMusic > 0.01f) {
            toTick -= frames;
            if (toTick <= 0) beat();
        }
        for (int i = 0; i < 8; i++) if (lateLoud[i] > 0 && (lateAt[i] -= frames) <= 0) {
            // The win is an answer to the player, so it plays as a sound even with the music off.
            int best = HARP;
            for (int k = HARP; k < GUITAR && k < note.length; k++) if (Math.abs(note[k] - lateNote[i]) < Math.abs(note[best] - lateNote[i])) best = k;
            if (best < note.length) voice(0, best, lateLoud[i], Math.pow(2, (lateNote[i] - note[best]) / 12.0), i * 0.1f - 0.3f, 0, 2.4f, 1.2f, 0.5f);
            lateLoud[i] = 0;
        }
        toAir -= frames;
        if (toAir <= 0 && awake) air();
        float wantMusic = tunes ? 1 : 0, wantAll = on && awake ? 1 : 0, ease = Math.min(1, frames / (RATE * 0.35f));
        float m0 = loudMusic, a0 = loudAll;
        loudMusic += (wantMusic - loudMusic) * ease;
        loudAll += (wantAll - loudAll) * ease;
        for (int v = 0; v < VOICES; v++) if (vData[v] != null) mix(v, frames, vKind[v] == 1 ? m0 : a0, vKind[v] == 1 ? loudMusic : loudAll);
        for (int i = 0; i < frames; i++) {
            float in = mixE[i], a = 0, b = 0, sum = 0;
            for (int k = 0; k < 4; k++) {
                float x = line[k][lineAt[k]];
                dull[k] += (x - dull[k]) * 0.32f;
                sum += dull[k];
            }
            for (int k = 0; k < 4; k++) {
                float x = line[k][lineAt[k]];
                line[k][lineAt[k]] = in + (dull[k] - sum * 0.5f) * 0.80f;
                if (++lineAt[k] == BACK[k]) lineAt[k] = 0;
                if ((k & 1) == 0) a += x; else b += x;
            }
            float l = mixL[i] + a * 0.22f, r = mixR[i] + b * 0.22f, top = Math.max(Math.abs(l), Math.abs(r)) * limit;
            if (top > 0.89f) limit *= 0.89f / top; else limit += (1 - limit) * 0.00004f;
            out[i * 2] = (short) (l * limit * 32767);
            out[i * 2 + 1] = (short) (r * limit * 32767);
        }
    }

    private void mix(int v, int frames, float from, float to) {
        short[] d = vData[v];
        double at = vAt[v], step = vStep[v];
        float now = vNow[v], l = vL[v], r = vR[v], e = vEcho[v] * 0.5f * (l + r), g = from, dg = (to - from) / frames;
        int left = vLeft[v], end = d.length - 2;
        for (int i = 0; i < frames; i++) {
            int k = (int) at;
            if (k >= end) {
                vData[v] = null;
                return;
            }
            if (left > 0) {
                left--;
                if (now < 1) now = Math.min(1, now + vIn[v]);
            } else {
                now -= vOut[v];
                if (now <= 0) {
                    vData[v] = null;
                    return;
                }
            }
            // Recordings end in the middle of a sound now and then: the last hundredth fades.
            float s = (d[k] + (d[k + 1] - d[k]) * (float) (at - k)) * now * g, tail = (end - k) * 0.004f;
            if (tail < 1) s *= tail;
            mixL[i] += s * l;
            mixR[i] += s * r;
            mixE[i] += s * e;
            g += dg;
            at += step;
        }
        vAt[v] = at;
        vNow[v] = now;
        vLeft[v] = left;
    }
}
