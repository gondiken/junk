package gilt.audio;

/**
 * All sound. Everything heard starts from a recording in assets/sounds; the music is a slow modern groove (electric piano, marimba,
 * bass, pad and a drum machine, with a koto now and then) from tunes written here. render is called from the audio thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final String[] FILES = {"clack_a", "clack_b", "clack_c", "smash", "tick", "topple", "over", "throw", "flick", "tap", "gather", "koto", "marimba", "keys", "bass", "pad", "kick", "clap", "hat", "bell", "bowl", "hum"};
    private static final int SMASH = 3, TICK = 4, TOPPLE = 5, OVER = 6, THROW = 7, FLICK = 8, TAP = 9, GATHER = 10, KOTO = 11, MARIMBA = 12, KEYS = 13, BASS = 14, PAD = 15, KICK = 16, CLAP = 17, HAT = 18, BELL = 19, BOWL = 20, HUM = 21;
    private static final float[] KEY = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 62, 62, 62, 38, 62, 36, 39, 42, 72, 57, 0};

    private final float[][] rec = new float[FILES.length][];
    private static final int V = 48;
    private final float[][] d = new float[V][];
    private final double[] pos = new double[V], step = new double[V];
    private final float[] gl = new float[V], gr = new float[V], wet = new float[V]; private final boolean[] mus = new boolean[V];
    private static final int Q = 128;
    private final int[] qId = new int[Q]; private final float[] qGain = new float[Q], qPan = new float[Q], qRate = new float[Q], qIn = new float[Q];
    private volatile int qHead; private int qTail;
    private final double[][] due = new double[64][];
    private double clock;

    private volatile boolean fxOn = true, musicOn = true, quiet;
    /** Set while another app plays music; ours then keeps silent. */
    public volatile boolean otherMusic;
    private volatile int place; private volatile boolean fight; private volatile float heat;
    private final float[] humSpin = new float[2], humLean = new float[2], humPan = new float[2], humLevel = new float[2], humRate = {0.3f, 0.3f}; private final double[] humAt = new double[2];
    private float master, musicLevel, duck = 1;
    // A small room of wood and paper: four short echoes feeding each other.
    private final float[][] line = {new float[1187], new float[1601], new float[2053], new float[2411]}; private final int[] at = new int[4]; private final float[] damp = new float[4];

    /** A mono 16-bit WAV with a plain 44-byte header, at 44.1 kHz. */
    public void recording(int i, byte[] wav) { int n = (wav.length - 44) / 2; float[] o = new float[n + 1]; for (int k = 0; k < n; k++) o[k] = (short) (wav[44 + k * 2] & 255 | wav[45 + k * 2] << 8) / 32768f; rec[i] = o; }

    public void on(boolean sound, boolean music) { fxOn = sound; musicOn = music; }
    public void quiet(boolean q) { quiet = q; if (q) { humSpin[0] = humSpin[1] = 0; } }
    public void place(int p) { place = p; }
    public void scene(boolean f) { fight = f; }
    /** How close the fight is to its end, 0 while none is on. */
    public void beat(float h) { heat = h; }
    public void hum(int i, float spin, float lean, float pan) { humSpin[i] = spin; humLean[i] = lean; humPan[i] = pan; }

    private void play(int id, float gain, float pan, float rate, float in) { int n = (qHead + 1) % Q; if (n == qTail) return; qId[qHead] = id; qGain[qHead] = gain; qPan[qHead] = pan; qRate[qHead] = rate; qIn[qHead] = in; qHead = n; }
    private int turn;
    public void hit(float s, float pan, int a, int b) {
        turn++; float v = 0.94f + 0.03f * (turn * 7 % 5);
        if (s < 0.10f) { play(TICK, 0.10f + 1.4f * s, pan, v, 0); return; }
        play((turn + a + b) % 3, 0.18f + 0.72f * s, pan, v * (a == 3 || b == 3 || a == 2 ? 0.90f : 1) * (1.06f - 0.12f * s), 0);
        if (s > 0.5f) play(SMASH, (s - 0.35f) * 1.35f, pan, 1.02f - 0.08f * s, 0);
    }
    public void scrape(float s, float pan, boolean done) { play(TICK, (done ? 0.10f : 0.16f) + 0.35f * s, pan, 0.80f + 0.05f * (++turn % 4), 0); }
    public void fell(boolean mine) { play(TOPPLE, 0.8f, 0, mine ? 0.92f : 1.04f, 0); }
    public void out(boolean mine) { play(OVER, 0.95f, 0, mine ? 0.92f : 1.03f, 0.16f); }
    public void whoosh(float p) { play(THROW, 0.30f + 0.40f * p, 0, 0.9f + 0.25f * p, 0); }
    public void tap() { play(TAP, 0.55f, 0, 1, 0); }
    public void pick() { play(TAP, 0.45f, 0, 1.25f, 0); play(TICK, 0.3f, 0, 0.8f, 0.05f); }
    public void no() { play(TAP, 0.5f, 0, 0.7f, 0); play(TAP, 0.4f, 0, 0.7f, 0.10f); }
    public void gather() { play(GATHER, 0.6f, 0, 1, 0.38f); }
    private void note(int inst, int key, float gain, float in) { play(inst, gain, (key % 5 - 2) * 0.12f, (float) Math.pow(2, (key - KEY[inst]) / 12.0), in); }
    public void point() { note(KICK, 36, 0.7f, 0.25f); note(KEYS, 69, 0.6f, 0.30f); note(KEYS, 74, 0.6f, 0.42f); note(KEYS, 78, 0.5f, 0.42f); }
    public void miss() { note(KEYS, 62, 0.55f, 0.35f); note(KEYS, 57, 0.55f, 0.60f); }
    public void lose() { int[] k = {69, 67, 62, 57}; for (int i = 0; i < k.length; i++) note(KEYS, k[i], 0.5f, 0.16f * i); note(KICK, 36, 0.7f, 0.64f); }
    public void win() { int[] k = {62, 64, 67, 69, 71, 74, 76, 79}; for (int i = 0; i < k.length; i++) { note(MARIMBA, k[i], 0.50f, 0.10f + 0.075f * i); if (i % 2 == 1) note(KEYS, k[i], 0.40f, 0.10f + 0.075f * i); } note(KICK, 36, 0.9f, 0.1f); note(KICK, 36, 0.7f, 0.72f); }
    public void gain() { int[] k = {69, 74, 81}; for (int i = 0; i < 3; i++) note(KEYS, k[i], 0.5f, 0.05f + 0.07f * i); }
    public void gilt() { note(BELL, 74, 0.45f, 0); note(BELL, 81, 0.35f, 0.10f); note(KEYS, 74, 0.6f, 0); note(KEYS, 78, 0.5f, 0.02f); note(KEYS, 81, 0.5f, 0.04f); note(KICK, 36, 0.8f, 0); note(BOWL, 50, 0.5f, 0); }

    private void voice(int f, float gain, float pan, float rate, float echo, boolean music) {
        if (rec[f] == null) return; int best = 0; double old = -1;
        for (int i = 0; i < V; i++) { if (d[i] == null) { best = i; break; } double k = pos[i] / d[i].length - (mus[i] ? 0 : 0.3); if (k > old) { old = k; best = i; } }
        pan = Math.max(-0.7f, Math.min(0.7f, pan)); d[best] = rec[f]; pos[best] = 0; step[best] = rate * 44100.0 / RATE;
        gl[best] = gain * (float) Math.sqrt(0.5 - pan / 2) * 1.41f; gr[best] = gain * (float) Math.sqrt(0.5 + pan / 2) * 1.41f; wet[best] = echo; mus[best] = music;
    }
    private void tone(int inst, int key, float gain, float pan) { voice(inst, fight ? gain * 0.8f : gain * 1.6f, pan, (float) Math.pow(2, (key - KEY[inst]) / 12.0), 0.22f, true); }

    // ---- Music --------------------------------------------------------------------------------------------------------
    /** Five-note scales, one for each place: open ones for grass and plum, minor ones for waves, pine and storm. */
    private static final int[][] SCALE = {{0, 2, 4, 7, 9}, {0, 3, 5, 7, 10}, {0, 2, 4, 7, 9}, {0, 2, 3, 7, 10}, {0, 3, 5, 7, 10}};
    private static final int[] ROOT = {62, 64, 60, 62, 59};
    private static int degree(int p, int s) { int o = Math.floorDiv(s, 5); return ROOT[p] + SCALE[p][s - o * 5] + 12 * o; }
    private static final int R = -99;
    /** Riffs for the marimba, two bars of eight; three each, played by FORM. */
    private static final int[][][] RIFF = {
        {{0, R, 2, 3, R, 2, R, R, 3, R, 4, 3, R, R, 0, R}, {5, R, R, 3, R, 4, R, R, 4, 3, 2, R, 3, R, R, R}, {0, R, R, 2, R, 3, 2, R, R, -1, 0, R, 2, R, R, R}},
        {{0, R, R, 1, 2, R, R, R, 0, R, -1, R, 0, R, R, R}, {3, R, 4, 3, R, R, 1, 2, 3, R, R, R, 1, R, 0, R}, {5, R, R, 4, R, 3, R, R, 3, R, 2, 1, R, R, R, R}},
        {{0, R, 3, R, 4, R, 3, R, R, R, 2, R, 0, R, 2, R}, {5, R, 4, R, R, 6, 5, R, 4, R, 2, R, 4, R, R, R}, {2, R, R, 3, R, 4, R, R, 2, R, 0, R, R, 0, -1, R}},
        {{0, R, R, 2, 3, R, R, R, 3, 2, 0, R, R, R, R, R}, {4, R, 5, R, R, 3, R, 2, 3, R, R, 4, R, R, 0, R}, {0, R, 0, R, 3, R, 2, R, R, R, 0, R, 4, R, 3, R}},
        {{0, R, 1, 0, R, R, 2, 1, R, 0, 1, R, R, 3, R, R}, {5, R, 4, R, R, 3, 4, R, R, 3, R, 1, 2, R, 0, R}, {0, R, 3, R, R, 4, R, R, 5, R, 4, R, 2, 1, R, R}}};
    private static final int[] FORM = {0, 0, 1, 0, 2, 2, 1, 0};
    /** The bass note and the chord above it for each of four turns, as steps of the scale. */
    private static final int[][] CHORD = {{0, 2, 4, 6}, {-2, 1, 3, 5}, {-1, 2, 3, 6}, {-3, 0, 2, 5}};
    /** Sixteenths of a bar. */
    private static final String[] DRUM = {"x.....x...x.....", "x..x......x.....", "x.....x...x..x..", "x.........xx....", "x..x..x...x..x.."}, LINE = {"x.....x...x...x.", "x..x....x.x.....", "x.....x.x.....x.", "x......xx.......", "x..x..x.x..x..x."};
    private int beat, bar; private double wait = 0.8; private boolean was;

    /** The next sixteenth. */
    private void tune() {
        int p = place;
        if (fight != was) { was = fight; beat = 0; bar = 0; wait += 0.25; return; }
        int s = beat % 16, half = (bar % 2 * 16 + s) / 2, turn = bar / 2 % 4; int[] c = CHORD[turn]; double pace;
        if (fight) {
            float h = heat; boolean on = h > 0; int part = FORM[bar / 2 % 8]; float g = on ? 1 : 0.6f;
            if (DRUM[p].charAt(s) == 'x' && (on || s == 0)) tone(KICK, 36, (s == 0 ? 0.62f : 0.48f) * g, 0);
            if (on && s % 8 == 4) tone(CLAP, 39, 0.20f + 0.08f * h, 0.08f);
            if (s % 4 == 2 || on && s % 2 == 0 || h > 0.6f) tone(HAT, 42, (s % 4 == 2 ? 0.13f : 0.07f) * g, 0.3f);
            if (LINE[p].charAt(s) == 'x' && (on || s == 0)) tone(BASS, degree(p, c[0]) - 24 + (s == 14 ? 12 : 0), 0.46f * g, -0.05f);
            if (s == 0 && bar % 2 == 0) for (int k = 1; k < 4; k++) tone(PAD, degree(p, c[k]), 0.085f, (k - 2) * 0.4f);
            if (on && (s == 3 || s == 10)) for (int k = 1; k < 4; k++) tone(KEYS, degree(p, c[k]), 0.12f, -0.25f + 0.05f * k);
            if (s % 2 == 0) { int n = RIFF[p][part][half]; if (n != R && (on || bar % 4 < 2)) tone(MARIMBA, degree(p, n) + 12, 0.24f * g * (s % 4 == 0 ? 1.1f : 0.9f), 0.15f); }
            if (h > 0.5f && s % 2 == 1) { int[] up = {0, 2, 3, 5, 7, 5, 3, 2}; tone(KEYS, degree(p, up[s / 2]) + 12, 0.09f, -0.35f); }
            pace = 96 + 3 * p + 14 * Math.max(0, h - 0.4);
        } else {
            // Over the table: slow chords on the electric piano, a soft beat, and now and then the koto.
            if (s == 0) { tone(BASS, degree(p, c[0]) - 24, 0.28f, 0); if (bar % 2 == 0) for (int k = 1; k < 4; k++) tone(PAD, degree(p, c[k]), 0.08f, (k - 2) * 0.4f); }
            if (s == 10) tone(BASS, degree(p, c[0]) - 24, 0.18f, 0);
            if (s < 8 && s % 2 == 0) tone(KEYS, degree(p, c[s / 2]), 0.17f, -0.2f + 0.1f * s / 2);
            if (s == 11) tone(KEYS, degree(p, c[2]) + 12, 0.10f, 0.25f);
            if (bar % 8 >= 2) { if (s == 0 || s == 10) tone(KICK, 36, 0.20f, 0); if (s % 8 == 4) tone(CLAP, 39, 0.05f, 0.1f); if (s % 4 == 2) tone(HAT, 42, 0.045f, 0.3f); }
            int[] song = {5, R, R, 7, R, 6, R, R, 4, R, R, 5, R, 3, R, R}; if (bar % 8 >= 4 && bar % 8 < 6 && s % 2 == 0 && song[half] != R) tone(KOTO, degree(p, song[half]), 0.13f, 0.3f);
            pace = 78;
        }
        if (++beat % 16 == 0) bar++;
        // A little swing: every second sixteenth comes late.
        wait += 60 / pace / 4 * (s % 2 == 0 ? 1.12 : 0.88);
    }

    /** Fills buf with n stereo frames. */
    public void render(short[] buf, int n) {
        while (qTail != qHead) {
            int i = qTail; if (fxOn) { if (qIn[i] <= 0) voice(qId[i], qGain[i], qPan[i], qRate[i], 0.20f, false); else for (int k = 0; k < due.length; k++) if (due[k] == null) { due[k] = new double[]{clock + qIn[i], qId[i], qGain[i], qPan[i], qRate[i]}; break; } }
            qTail = (qTail + 1) % Q;
        }
        double dt = n / (double) RATE; clock += dt;
        for (int i = 0; i < due.length; i++) if (due[i] != null && due[i][0] <= clock) { double[] q = due[i]; if (fxOn) voice((int) q[1], (float) q[2], (float) q[3], (float) q[4], 0.24f, false); due[i] = null; }
        boolean m = musicOn && !otherMusic && !quiet; if (m) { wait -= dt; int guard = 0; while (wait <= 0 && guard++ < 4) tune(); }
        float[] want = new float[2], rate = new float[2];
        for (int k = 0; k < 2; k++) { float s = humSpin[k]; want[k] = fxOn && !quiet && s > 40 ? (k == 0 ? 0.050f : 0.028f) * Math.min(1, s / 260) * (1 - 0.35f * Math.min(1, humLean[k] * 2.5f) * (0.5f + 0.5f * (float) Math.sin(clock * s * 0.12))) : 0; rate[k] = 0.10f + 0.00085f * s * (k == 0 ? 1 : 1.13f); }
        float[] hm = rec[HUM];
        for (int i = 0; i < n; i++) {
            float l = 0, r = 0, e = 0; master += ((quiet ? 0 : 1) - master) * 0.0008f; musicLevel += ((m ? 0.80f : 0) - musicLevel) * 0.0002f;
            for (int k = 0; k < V; k++) {
                float[] a = d[k]; if (a == null) continue; int j = (int) pos[k]; if (j >= a.length - 1) { d[k] = null; continue; }
                float f = (float) (pos[k] - j), s = a[j] + (a[j + 1] - a[j]) * f; if (mus[k]) s *= musicLevel; pos[k] += step[k]; l += s * gl[k]; r += s * gr[k]; e += s * (gl[k] + gr[k]) * 0.5f * wet[k];
            }
            if (hm != null) for (int k = 0; k < 2; k++) {
                humLevel[k] += (want[k] - humLevel[k]) * 0.0009f; humRate[k] += (rate[k] - humRate[k]) * 0.0006f; if (humLevel[k] < 0.0003f) continue;
                int len = hm.length - 1, j = (int) humAt[k]; float s = (hm[j] + (hm[j + 1 >= len ? 0 : j + 1] - hm[j]) * (float) (humAt[k] - j)) * humLevel[k]; humAt[k] += humRate[k] * 44100.0 / RATE; if (humAt[k] >= len) humAt[k] -= len;
                float p = Math.max(-0.6f, Math.min(0.6f, humPan[k])); l += s * (1 - p); r += s * (1 + p);
            }
            float a0 = line[0][at[0]], a1 = line[1][at[1]], a2 = line[2][at[2]], a3 = line[3][at[3]], h = (a0 + a1 + a2 + a3) * 0.5f;
            in(0, e + (a0 - h) * 0.62f); in(1, e + (a1 - h) * 0.62f); in(2, e + (a2 - h) * 0.62f); in(3, e + (a3 - h) * 0.62f);
            l += (a0 + a2) * 0.40f; r += (a1 + a3) * 0.40f;
            buf[i * 2] = out(l * master); buf[i * 2 + 1] = out(r * master);
        }
    }
    private void in(int k, float v) { damp[k] += (v - damp[k]) * 0.5f; line[k][at[k]] = damp[k]; if (++at[k] == line[k].length) at[k] = 0; }
    /** Rounds off peaks instead of cutting them. */
    private static short out(float v) { v *= 0.85f; float a = Math.abs(v); if (a > 0.7f) v = Math.signum(v) * (0.7f + 0.29f * (float) Math.tanh((a - 0.7f) / 0.29f)); return (short) (v * 32700); }
}
