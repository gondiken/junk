package far.audio;

/**
 * All sound. Ball, net, post, whistle and crowd are recordings (assets/sounds), and so are the birds; the paper and stamp noises
 * and a dance for a small band written for the game are made while it runs. render is called from the audio thread; everything else may be called from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int KICK = 0, SHOT = 1, TOUCH = 2, BOUNCE = 3, POST = 4, NET = 5, SAVE = 6, CHEER = 7, SIGH = 8, WHISTLE = 9, TAP = 10, GOAL = 11, STAMP = 12, REWIND = 13, PAGE = 14, COUNT = 15;
    /** Voices of the islands, heard now and then with quiet between them; three calls of a robin, and crickets at night. */
    private static final int CALLS = 4;
    private final float[][] calls = new float[CALLS][];
    private double callIn = 3;

    private final float[][] fx = new float[COUNT][];
    private final float[][] other = new float[COUNT][];
    private final float[] level = new float[COUNT];
    private int turn;
    private static final int VOICES = 56;
    private final float[][] vData = new float[VOICES][];
    private final double[] vPos = new double[VOICES], vRate = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES];
    private final boolean[] vMusic = new boolean[VOICES];
    // Requests cross threads through a small ring.
    private final int[] qId = new int[64];
    private final float[] qGain = new float[64], qPan = new float[64], qRate = new float[64];
    private volatile int qHead;
    private int qTail;

    public volatile float effects = 1, ambience = 0.7f, music = 0.6f, master = 1;
    /** Set while another app is playing music; the game's own music then stays silent. */
    public volatile boolean otherMusic;
    public volatile int place = -1;
    private float masterNow, musNow;
    private int placeNow = -1, seed = 12345;
    private double t, wait;
    private int step;
    private final float[] echoL = new float[17280], echoR = new float[23040];
    private int eL, eR;
    private final float[] pluck, chop, bass, wood, block, drum, clap;
    private static final float PLUCK = 220;
    private final double[] padF = new double[1];
    private double padP, padNow;
    private float padA, padWant;

    public Sound() {
        fx[KICK] = thump(0.85f, 150, 0.055f, 0.55f);
        fx[SHOT] = thump(1.0f, 120, 0.085f, 0.85f);
        fx[TOUCH] = thump(0.6f, 190, 0.035f, 0.35f);
        fx[BOUNCE] = thump(0.6f, 130, 0.05f, 0.25f);
        fx[POST] = bell(0.34f, new float[]{612, 1507, 2380}, 0.35f, 0);
        fx[NET] = brush(0.6f, 0.17f, 2600);
        fx[SAVE] = thump(0.9f, 105, 0.06f, 1.1f);
        fx[CHEER] = crowd(2.8f, true);
        fx[SIGH] = crowd(1.3f, false);
        fx[WHISTLE] = whistle();
        fx[TAP] = bell(0.17f, new float[]{587, 1174}, 0.05f, 0);
        fx[GOAL] = bell(0.24f, new float[]{440, 554.37f, 659.26f, 880}, 0.7f, 0.10f);
        fx[STAMP] = thump(1.1f, 88, 0.075f, 0.7f);
        fx[REWIND] = reel();
        fx[PAGE] = brush(0.35f, 0.07f, 3200);
        pluck = string(); chop = chop(); bass = bass(); wood = wood(); block = block(); drum = drum(); clap = clap();
        java.util.Arrays.fill(level, 1);
    }

    /** File names of the recordings and what they are for: effect, loudness. A second take of the same effect is used in turn. */
    public static final String[] FILES = {"kick", "kick_b", "shot", "shot_b", "kick_c", "bounce", "post", "net", "save", "cheer", "aww", "whistle", "bird_a", "bird_b", "bird_c", "crickets"};
    private static final int[] USE = {KICK, KICK, SHOT, SHOT, TOUCH, BOUNCE, POST, NET, SAVE, CHEER, SIGH, WHISTLE};
    private static final float[] LEVEL = {1.0f, 1.0f, 1.05f, 1.05f, 0.9f, 1.0f, 0.75f, 0.9f, 0.95f, 0.55f, 0.6f, 0.45f};

    /** Takes the recording FILES[i]: a mono 16-bit WAV with a plain 44-byte header, at 44.1 kHz. */
    public void recording(int i, byte[] wav) {
        int n = (wav.length - 44) / 2;
        float[] d = new float[(int) (n * (RATE / 44100.0)) - 1];
        for (int k = 0; k < d.length; k++) {
            double at = k * (44100.0 / RATE);
            int j = Math.min(n - 2, (int) at);
            float a = (short) (wav[44 + j * 2] & 255 | wav[45 + j * 2] << 8), b = (short) (wav[46 + j * 2] & 255 | wav[47 + j * 2] << 8);
            d[k] = (a + (b - a) * (float) (at - j)) / 32768;
        }
        if (i >= USE.length) { calls[i - USE.length] = tail(d); return; }
        int id = USE[i];
        level[id] = LEVEL[i];
        if (i > 0 && USE[i - 1] == id) other[id] = tail(d); else fx[id] = tail(d);
    }

    private float noise() {
        seed = seed * 1103515245 + 12345;
        return seed * 4.6566129e-10f;
    }

    /** Boot on leather, or a palm, or turf: a falling low note with a short burst of grit. */
    private float[] thump(float gain, float f, float dec, float grit) {
        float[] o = new float[RATE / 3];
        float l = 0, l2 = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            l += (noise() - l) * 0.30f; l2 += (l - l2) * 0.4f;
            o[i] = gain * Math.min(1, s * 1500) * ((float) Math.sin(2 * Math.PI * (f * s + 2.1 * (1 - Math.exp(-s * 55)))) * (float) Math.exp(-s / dec) + l2 * grit * 1.5f * (float) Math.exp(-s / 0.016));
        }
        return tail(o);
    }

    private float[] brush(float gain, float dec, float f) {
        float[] o = new float[(int) (RATE * dec * 5)];
        float l = 0, h = 0, k = (float) (1 - Math.exp(-2 * Math.PI * f / RATE));
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            l += (noise() - l) * k; h += (l - h) * 0.03f;
            o[i] = gain * (l - h) * (float) Math.exp(-s / dec) * Math.min(1, s * 220) * (0.75f + 0.25f * (float) Math.sin(s * 170));
        }
        return tail(o);
    }

    private float[] bell(float gain, float[] f, float dec, float gap) {
        float[] o = new float[(int) (RATE * (dec * 4.5f + gap * f.length))];
        for (int k = 0; k < f.length; k++) for (int i = (int) (k * gap * RATE), a = i; i < o.length; i++) {
            float s = (i - a) / (float) RATE;
            o[i] += gain * Math.min(1, s * 300) * (float) (Math.sin(2 * Math.PI * f[k] * s) * Math.exp(-s / dec) + 0.2 * Math.sin(2 * Math.PI * f[k] * 2.76 * s) * Math.exp(-s / (dec * 0.2)));
        }
        return tail(o);
    }

    /** A few dozen voices by the rail, not a stadium. */
    private float[] crowd(float secs, boolean glad) {
        float[] o = new float[(int) (RATE * secs)];
        for (int v = 0; v < 16; v++) {
            double f = (v % 2 == 0 ? 150 : 235) * (1 + 0.05 * noise() + 0.03 * v / 16), p = 0;
            float a = 0, b = 0, c = 0, d = 0, start = Math.abs(noise()) * 0.16f, vib = 4 + 2 * noise();
            for (int i = 0; i < o.length; i++) {
                float s = i / (float) RATE - start;
                if (s < 0) continue;
                double bend = glad ? 1 + 0.32 * (1 - Math.exp(-s * 5)) - 0.10 * s : 1.12 - 0.26 * Math.min(1, s);
                p += f * bend * (1 + 0.012 * Math.sin(s * vib * 6)) / RATE;
                float src = (float) ((p % 1) * 2 - 1) * 0.6f + noise() * 0.30f;
                float w = glad ? 0.105f : 0.062f;
                a += w * (src - a - b * 0.35f); b += w * a;
                c += w * 2.1f * (src - c - d * 0.3f); d += w * 2.1f * c;
                float env = Math.min(1, s * (glad ? 9 : 6)) * (float) Math.exp(-Math.max(0, s - (glad ? 0.9f : 0.15f)) * (glad ? 1.9f : 4));
                o[i] += (a * 0.7f + c * 0.35f) * env * 0.14f;
            }
        }
        return tail(o);
    }

    private float[] whistle() {
        float[] o = new float[(int) (RATE * 0.42f)];
        float l = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE, env = Math.min(1, s * 60) * Math.min(1, (0.42f - s) * 18), trill = 0.65f + 0.35f * (float) Math.sin(s * 2 * Math.PI * 34);
            l += (noise() - l) * 0.35f;
            o[i] = env * trill * ((float) Math.sin(2 * Math.PI * 2350 * s) * 0.16f + (float) Math.sin(2 * Math.PI * 2790 * s) * 0.10f + l * 0.05f);
        }
        return o;
    }

    private float[] reel() {
        float[] o = new float[(int) (RATE * 0.5f)];
        float l = 0;
        double p = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            p += (300 + 900 * s) / RATE;
            l += (noise() - l) * 0.2f;
            o[i] = (l * 0.35f + 0.12f * (float) Math.sin(2 * Math.PI * p)) * (0.5f + 0.5f * (float) Math.sin(2 * Math.PI * (18 * s + 22 * s * s))) * Math.min(1, s * 40) * Math.min(1, (0.5f - s) * 8);
        }
        return o;
    }

    /** One plucked gut string, three seconds long; other notes are this one played faster or slower. */
    private float[] string() {
        int n = Math.round(RATE / PLUCK);
        float[] d = new float[n], o = new float[RATE * 3];
        float l = 0;
        for (int i = 0; i < n; i++) { l += (noise() - l) * 0.38f; d[i] = l; }
        float mean = 0;
        for (float q : d) mean += q / n;
        for (int i = 0; i < n; i++) d[i] -= mean;
        for (int i = 0, k = 0; i < o.length; i++) {
            int j = k + 1 == n ? 0 : k + 1;
            o[i] = d[k];
            d[k] = 0.9968f * (d[k] * 0.56f + d[j] * 0.44f);
            k = j;
        }
        // A wooden box around it.
        float a = 0, b = 0, peak = 0;
        for (int i = 0; i < o.length; i++) { a += 0.028f * (o[i] - a - b * 0.25f); b += 0.028f * a; o[i] = o[i] * 0.75f + a * 0.9f; peak = Math.max(peak, Math.abs(o[i])); }
        for (int i = 0; i < o.length; i++) o[i] *= 0.8f / peak;
        return tail(o);
    }

    private static float[] tail(float[] o) {
        int n = Math.min(900, o.length);
        for (int i = 0; i < n; i++) o[o.length - 1 - i] *= i / (float) n;
        return o;
    }

    public void play(int id, float gain, float pan, float rate) {
        int h = qHead;
        qId[h & 63] = id; qGain[h & 63] = gain; qPan[h & 63] = pan; qRate[h & 63] = rate;
        qHead = h + 1;
    }

    private int voice(float[] d, float gain, float pan, double rate, boolean mus) {
        int slot = 0;
        double far = -1;
        for (int i = 0; i < VOICES; i++) {
            if (vData[i] == null) { slot = i; break; }
            if (vPos[i] > far) { far = vPos[i]; slot = i; }
        }
        if (mus) gain *= led;
        vData[slot] = d; vPos[slot] = 0; vRate[slot] = rate; vMusic[slot] = mus;
        float p = Math.max(-1, Math.min(1, pan)) * 0.7f;
        vL[slot] = gain * (float) Math.sqrt((1 - p) / 2) * 1.25f;
        vR[slot] = gain * (float) Math.sqrt((1 + p) / 2) * 1.25f;
        return slot;
    }

    /** Fills interleaved stereo samples. */
    public void render(short[] out, int frames) {
        int h = qHead;
        if (h - qTail > 60) qTail = h - 60;
        while (qTail < h) { int k = qTail++ & 63; int id = qId[k]; voice(other[id] != null && (turn++ & 1) == 1 ? other[id] : fx[id], qGain[k] * level[id], qPan[k], qRate[k], false); }
        float fxGain = effects;
        for (int i = 0; i < frames; i++) {
            masterNow += (master - masterNow) * 0.0003f;
            float l = 0, r = 0, ml = 0, mr = 0;
            for (int v = 0; v < VOICES; v++) {
                float[] d = vData[v];
                if (d == null) continue;
                if (vPos[v] < 0) { vPos[v] += vRate[v]; continue; }
                int p = (int) vPos[v];
                if (p + 1 >= d.length) { vData[v] = null; continue; }
                float f = (float) (vPos[v] - p), s = d[p] + (d[p + 1] - d[p]) * f;
                if (vMusic[v]) { s *= musNow; ml += s * vL[v]; mr += s * vR[v]; } else { s *= fxGain; l += s * vL[v]; r += s * vR[v]; }
                vPos[v] += vRate[v];
            }
            if ((i & 63) == 0) call(64f / RATE);
            if ((i & 63) == 0) tune(64f / RATE);
            // Somebody whistling along, with a slide from note to note.
            padA += (padWant - padA) * (padWant > padA ? 0.0012f : 0.0005f);
            if (padA > 0.001f) {
                padNow += (padF[0] - padNow) * 0.0016;
                padP += padNow * (1 + 0.006 * Math.sin(t * 34)) / RATE;
                if (padP > 1) padP -= 1;
                float q = (float) (Math.sin(2 * Math.PI * padP) + 0.06 * Math.sin(4 * Math.PI * padP)) * padA * 0.13f * musNow;
                ml += q * 0.9f; mr += q * 1.1f;
            } else padNow = padF[0];
            float wet = (l + r) * 0.08f, el = echoL[eL], er = echoR[eR];
            l += ml * 0.42f + el * 0.6f; r += mr * 0.42f + er * 0.6f;
            echoL[eL] = (ml * 0.24f + wet) * 0.6f + er * 0.38f;
            echoR[eR] = (mr * 0.24f + wet) * 0.6f + el * 0.38f;
            if (++eL == echoL.length) eL = 0;
            if (++eR == echoR.length) eR = 0;
            t += 1.0 / RATE;
            out[i * 2] = clip(l * masterNow);
            out[i * 2 + 1] = clip(r * masterNow);
        }
    }

    /** Lets something on the island be heard, near or far, and then waits. No constant rush of sea or wind: through a phone that is only noise. */
    private void call(float dt) {
        if (placeNow != place) { placeNow = place; callIn = 2.5; }
        if (placeNow < 0 || ambience < 0.01f || (callIn -= dt) > 0) return;
        boolean night = placeNow == 7;
        // Few birds in the snow and by the volcano.
        float rare = placeNow == 6 || placeNow == 4 ? 2.6f : 1, r = 0.5f + 0.5f * noise();
        float[] d = calls[night ? 3 : Math.min(2, (int) (r * 3))];
        if (d == null) { callIn = 10; return; }
        float near = 0.5f + 0.5f * noise();
        voice(d, ambience * (night ? 0.10f + 0.06f * near : 0.07f + 0.13f * near * near), noise() * 0.9f, night ? 0.96 + 0.05 * near : 0.82 + 0.04 * placeNow % 0.2 + 0.08 * near, false);
        callIn = rare * (night ? 3.5 + 4 * near : r > 0.55f ? 1.1 + near : 6 + 9 * near);
    }

    private static short clip(float v) {
        v *= 0.9f;
        v = v / (1 + Math.abs(v) * 0.35f);
        return (short) (Math.max(-1, Math.min(1, v)) * 32000);
    }

    // ---- The tune ----------------------------------------------------------------------------------------------

    /**
     * A dance for a small island band, written for Football in Style: strummed strings off the beat, a round bass, a wooden drum and claps,
     * and a tune handed from the wooden bars to a whistler. Sixteen steps a bar, eight bars a part.
     */
    private static final int REST = 99;
    /** Chords by their root and whether they are minor: the walk, and the lift. */
    private static final int[][] WALK = {{0, 0}, {7, 0}, {9, 1}, {5, 0}, {0, 0}, {5, 0}, {7, 0}, {7, 0}}, LIFT = {{5, 0}, {7, 0}, {0, 0}, {9, 1}, {5, 0}, {7, 0}, {0, 0}, {0, 0}};
    /** Tunes in quavers, eight a bar, as semitones over the key. */
    private static final int[] TUNE = {
        16, 99, 19, 16, 99, 14, 12, 99, 14, 99, 11, 14, 99, 11, 7, 99, 12, 99, 16, 21, 99, 19, 16, 99, 17, 99, 21, 24, 99, 21, 17, 99,
        19, 99, 16, 19, 99, 24, 99, 19, 21, 99, 17, 21, 99, 24, 99, 21, 19, 17, 99, 14, 99, 17, 14, 99, 11, 14, 19, 99, 99, 99, 14, 99};
    private static final int[] SONG = {
        21, 99, 99, 21, 24, 99, 21, 99, 19, 99, 99, 19, 23, 99, 19, 99, 24, 99, 99, 19, 16, 99, 19, 24, 28, 99, 26, 24, 99, 21, 99, 99,
        21, 99, 99, 21, 24, 99, 26, 99, 26, 99, 99, 23, 19, 99, 23, 26, 24, 99, 28, 24, 99, 19, 16, 99, 12, 99, 99, 12, 14, 99, 16, 99};
    /** What each part is played with: 0 strings and bass, 1 the walk on wood, 2 the same with claps, 3 the lift, 4 a breath. */
    private static final int[] PARTS = {0, 1, 3, 2, 4, 1, 3, 3};
    private static final int[] BASS = {1, 0, 0, 0, 0, 0, 2, 0, 0, 0, 1, 0, 3, 0, 0, 2}, STRUM = {0, 0, 0, 0, 2, 0, 0, 1, 0, 0, 1, 0, 2, 0, 1, 0};
    /** Key in semitones from A, and beats a minute, for each island. */
    private static final int[] KEY = {-2, 0, -5, 3, -4, 5, -7, -2};
    private static final float[] PACE = {112, 108, 120, 118, 106, 124, 110, 104};

    /** Where the music is: with the whole band in the menus, with only drums under a match, and with the band again for a goal. */
    public static final int MENU = 0, MATCH = 1, PARTY = 2;
    public volatile int scene;
    private float band = 1, led = 1;

    /** How much is going on in the match, from 0 to 1: the drum and the claps follow it. */
    public volatile float heat = 0.7f;
    private float heatNow = 0.7f;
    /** Asks for the lift at the next bar, for a goal. */
    public void lift() { lifted = true; }
    private volatile boolean lifted;
    private int part;

    private void tune(float dt) {
        musNow += ((otherMusic ? 0 : music) - musNow) * 0.008f;
        heatNow += (heat - heatNow) * 0.004f;
        // The band leaves off at the kick-off and is back at once for a goal.
        float w = scene == MATCH ? 0 : 1;
        band += (w - band) * (w > band ? 0.03f : 0.0022f);
        if (musNow < 0.02f) return;
        wait -= dt;
        if (wait > 0) return;
        int at = step & 15, bar = step >> 4;
        if (at % 4 == 0 && lifted) { lifted = false; if (PARTS[part] != 3 || scene != MATCH && band < 0.9f) { part = 2; step = at = bar = 0; } }
        else if (at == 0 && bar == 8) { part = (part + 1) % PARTS.length; step = bar = 0; }
        int k = placeNow < 0 ? 0 : placeNow, kind = PARTS[part];
        // The second of each pair of steps comes a little late, which is what makes it dance.
        wait += 15 / PACE[k] * (at % 2 == 0 ? 1.12f : 0.88f);
        if (wait < 0) wait = 0;
        double key = 220 * Math.pow(2, KEY[k] / 12.0);
        led = 1;
        if (scene == MATCH && band < 0.35f) { pulse(at, bar, key); step++; return; }
        led = Math.min(1, band * 1.1f);
        int[] c = (kind == 3 ? LIFT : WALK)[bar];
        int third = c[1] == 1 ? 3 : 4, root = c[0] > 6 ? c[0] - 12 : c[0];
        boolean breath = kind == 4;
        float h = heatNow;
        // Bass: root, fifth and the octave.
        int b = BASS[at];
        if (b > 0 && (!breath || at == 0)) voice(bass, b == 1 ? 0.50f : 0.38f, 0, key / 4 * Math.pow(2, (root + (b == 2 ? 7 : b == 3 ? 12 : 0)) / 12.0) / 55, true);
        // Strings, down on the beat and up in between.
        int m = STRUM[at];
        if (m > 0 && !breath) for (int i = 0; i < 4; i++) {
            int o = m == 2 ? i : 3 - i, n = root + new int[]{0, third, 7, 12}[o];
            later(chop, (m == 2 ? 0.52f : 0.34f) * (o == 3 ? 0.8f : 1), -0.35f + 0.06f * o, key * Math.pow(2, n / 12.0) / PLUCK, i * (m == 2 ? 0.011f : 0.007f));
        } else if (breath && at % 2 == 0) note(key * Math.pow(2, (root + new int[]{0, 7, 12, 12 + third, 19, 12 + third, 12, 7}[at / 2]) / 12.0), 0.62f, (at - 7) * 0.05f);
        // The tune.
        if (at % 2 == 0) {
            int n = (kind == 3 ? SONG : TUNE)[bar * 8 + at / 2];
            if (n != REST && kind > 0 && !breath) {
                double f = key * Math.pow(2, n / 12.0);
                voice(wood, kind == 3 ? 0.62f : 0.92f, 0.3f, f / 440, true);
                // Somebody whistles along in the lift; the second time round the strings go with the walk.
                if (kind == 3) { padF[0] = f * 2; padWant = 1; } else if (kind == 2) note(f / 2, 0.55f, 0.1f);
            } else if (kind == 3 && at % 8 == 6) padWant = 0;
        }
        if (kind != 3) padWant = 0;
        // Drum, block and claps; more of them the more is going on.
        if (!breath) {
            if (at == 0 || at == 10 && h > 0.3f || at == 7 && kind == 3) voice(drum, 0.42f * (0.55f + 0.45f * h), 0, 1, true);
            if ((at == 4 || at == 12) && kind >= 2) voice(clap, 0.62f * h, 0.15f, 1, true);
            else if (at == 4 || at == 12) voice(block, 0.34f * (0.4f + 0.6f * h), 0.4f, 1, true);
            if ((at == 3 || at == 6 || at == 11 || at == 14) && h > 0.45f) voice(block, 0.15f * h, 0.5f, at == 14 ? 1.12 : 1.33, true);
            // Into the next part with a little roll.
            if (bar == 7 && at >= 12) voice(drum, 0.18f + 0.06f * (at - 12), 0.2f * (at - 13), 1.5 + 0.12 * (15 - at), true);
        }
        step++;
    }

    /** Under a match: a hand drum and a low string, no tune; it thins out while a line is being drawn and gathers when the ball moves. */
    private void pulse(int at, int bar, double key) {
        float h = heatNow;
        padWant = 0;
        if (at == 0 || at == 6 && h > 0.42f || at == 10 && h > 0.6f) voice(drum, (at == 0 ? 0.26f : 0.18f) * (0.5f + 0.5f * h), 0, at == 0 ? 0.92 : 1.05, true);
        if (at == 8 && h > 0.3f) voice(drum, 0.13f, 0.1f, 1.35, true);
        if ((at == 4 || at == 12) && h > 0.7f) voice(block, 0.12f * h, 0.4f, 1, true);
        if (h > 0.8f && at % 4 == 2) voice(block, 0.06f, -0.4f, 1.33, true);
        if (at == 0 && bar % 2 == 0) voice(bass, 0.30f, 0, key / 4 / 55, true);
        if (at == 10 && bar % 2 == 1 && h > 0.5f) voice(bass, 0.20f, 0, key / 4 * Math.pow(2, 7 / 12.0) / 55, true);
    }

    private void note(double f, float gain, float pan) { voice(pluck, gain, pan, f / PLUCK, true); }

    /** Starts a voice a moment from now. */
    private void later(float[] d, float gain, float pan, double rate, float secs) { vPos[voice(d, gain, pan, rate, true)] = -secs * RATE * rate; }

    /** The low string of a big wooden bass, at 55 Hz. */
    private float[] bass() {
        float[] o = new float[(int) (RATE * 0.9f)];
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE, e = (float) Math.exp(-s / 0.26f);
            double p = 2 * Math.PI * 55 * s;
            // Enough of the higher partials for a phone's small speaker to carry the line.
            o[i] = Math.min(1, s * 260) * 0.62f * e * (float) (0.7 * Math.sin(p) + 0.85 * Math.sin(2 * p) * Math.exp(-s / 0.22) + 0.45 * Math.sin(3 * p) * Math.exp(-s / 0.12) + 0.28 * Math.sin(4 * p) * Math.exp(-s / 0.07) + 0.12 * Math.sin(6 * p) * Math.exp(-s / 0.03));
        }
        return tail(o);
    }

    /** A wooden bar struck with a soft mallet, at 440 Hz. */
    private float[] wood() {
        float[] o = new float[(int) (RATE * 0.8f)];
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            double p = 2 * Math.PI * 440 * s;
            o[i] = Math.min(1, s * 700) * 0.55f * (float) (Math.sin(p) * Math.exp(-s / 0.20) + 0.30 * Math.sin(3.98 * p) * Math.exp(-s / 0.055) + 0.10 * Math.sin(9.6 * p) * Math.exp(-s / 0.014));
        }
        return tail(o);
    }

    private float[] block() {
        float[] o = new float[RATE / 8];
        for (int i = 0; i < o.length; i++) { float s = i / (float) RATE; o[i] = Math.min(1, s * 1200) * 0.6f * (float) ((Math.sin(2 * Math.PI * 940 * s) + 0.5 * Math.sin(2 * Math.PI * 1510 * s)) * Math.exp(-s / 0.022)); }
        return tail(o);
    }

    private float[] drum() {
        float[] o = new float[RATE / 3];
        float l = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            l += (noise() - l) * 0.25f;
            o[i] = Math.min(1, s * 900) * (0.85f * (float) (Math.sin(2 * Math.PI * (82 * s + 1.5 * (1 - Math.exp(-s * 42)))) * Math.exp(-s / 0.075)) + 0.30f * (float) (Math.sin(2 * Math.PI * 205 * s) * Math.exp(-s / 0.045)) + l * 0.35f * (float) Math.exp(-s / 0.008));
        }
        return tail(o);
    }

    /** Four pairs of hands, never quite together. */
    private float[] clap() {
        float[] o = new float[RATE / 5];
        for (int q = 0; q < 4; q++) {
            float a = 0, b = 0, w = 0.13f + 0.02f * q;
            int from = (int) (RATE * 0.0065f * q);
            for (int i = from; i < o.length; i++) {
                float s = (i - from) / (float) RATE;
                a += w * (noise() - a - b * 0.55f); b += w * a;
                o[i] += a * 0.9f * Math.min(1, s * 2500) * (float) Math.exp(-s / (q == 3 ? 0.028f : 0.007f));
            }
        }
        return tail(o);
    }

    /** The plucked string again, stopped by the hand soon after. */
    private float[] chop() {
        float[] o = java.util.Arrays.copyOf(pluck, (int) (RATE * 0.34f));
        for (int i = 0; i < o.length; i++) { float s = i / (float) RATE; o[i] *= (float) Math.exp(-Math.max(0, s - 0.05f) / 0.075f); }
        return tail(o);
    }
}
