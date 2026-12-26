package sis.audio;

/**
 * All sound. Everything heard starts from a recording in assets/sounds; the music is a small carnival band (marimba, steel drum, guitar, bass, congas)
 * playing tunes written here. render is called from the audio thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final String[] FILES = {"knock_a", "knock_b", "knock_c", "base", "fell", "tap", "touch", "pick", "turn", "no", "go", "sheet", "spring", "stick", "prick", "steps", "paint", "sit", "cheer", "party",
        "marimba", "steel", "guitar", "keys", "bass", "pizz", "bell", "kick", "clap", "hat", "conga", "slap",
        "v_elephant", "v_pig", "v_bear", "v_cat", "v_dachs", "v_frog", "v_hen", "v_monkey", "v_camel", "v_toy", "v_penguin", "snore", "gasp"};
    private static final int BASE = 3, FELL = 4, TAP = 5, TOUCH = 6, PICK = 7, TURN = 8, NO = 9, GO = 10, SHEET = 11, SPRING = 12, STICK = 13, PRICK = 14, STEPS = 15, PAINT = 16, SIT = 17, CHEER = 18, PARTY = 19,
        MARIMBA = 20, STEEL = 21, GUITAR = 22, KEYS = 23, BASS = 24, PIZZ = 25, BELL = 26, KICK = 27, CLAP = 28, HAT = 29, CONGA = 30, SLAP = 31, VOICE = 32;
    /** The voice of each animal in saved order, counted from VOICE. */
    private static final int[] CALL = {0, 1, 9, 2, 9, 9, 3, 9, 4, 10, 9, 5, 9, 9, 8, 6, 9, 7};
    private static final float[] CALL_RATE = {1, 1, .62f, 1, 1.35f, .5f, 1, .75f, 1, 1, .9f, 1, .7f, 1.6f, 1, 1, 1.15f, 1};

    private final float[][] rec = new float[FILES.length][];
    private static final int V = 44;
    private final float[][] d = new float[V][];
    private final double[] pos = new double[V], step = new double[V];
    private final float[] gl = new float[V], gr = new float[V], wet = new float[V];
    private final boolean[] mus = new boolean[V];
    private static final int Q = 128;
    private final int[] qId = new int[Q];
    private final float[] qGain = new float[Q], qPan = new float[Q], qRate = new float[Q], qIn = new float[Q];
    private volatile int qHead;
    private int qTail;
    private final double[][] due = new double[64][];
    private double clock;

    private volatile boolean fxOn = true, musicOn = true, quiet;
    /** Set while another app plays music; ours then keeps silent. */
    public volatile boolean otherMusic;
    private volatile int place;
    private volatile boolean playing;
    private volatile float heat, hush;
    private float master, musicLevel;
    // A small hall: four short echoes feeding each other.
    private final float[][] line = {new float[1187], new float[1601], new float[2053], new float[2411]};
    private final int[] at = new int[4];
    private final float[] damp = new float[4];

    /** A mono 16-bit WAV with a plain 44-byte header, at 44.1 kHz. */
    public void recording(int i, byte[] wav) {
        int n = (wav.length - 44) / 2;
        float[] o = new float[n + 1];
        for (int k = 0; k < n; k++) o[k] = (short) (wav[44 + k * 2] & 255 | wav[45 + k * 2] << 8) / 32768f;
        rec[i] = o;
    }

    public void on(boolean sound, boolean music) { fxOn = sound; musicOn = music; }
    public void quiet(boolean q) { quiet = q; }
    public void place(int p) { place = p; }
    public void playing(boolean p) { playing = p; heat = 0; hush = 0; }
    /** How precarious the pile is, 0 to 1: the band thins out to a heartbeat as it grows. */
    public void heat(float h) { heat = h; }

    private synchronized void play(int id, float gain, float pan, float rate, float in) {
        int n = (qHead + 1) % Q;
        if (n == qTail) return;
        qId[qHead] = id; qGain[qHead] = gain; qPan[qHead] = pan; qRate[qHead] = rate; qIn[qHead] = in;
        qHead = n;
    }

    private int turn;
    /** A knock: how fast, where, and how heavy (3 is the base). */
    public void knock(float s, float pan, float mass) {
        turn++;
        float v = 0.94f + 0.03f * (turn * 7 % 5), g = Math.min(0.95f, 0.10f + 0.16f * s);
        if (mass >= 2.9f) { play(BASE, g * 0.7f, pan, v, 0); return; }
        play(turn % 3, g, pan, v * (1.22f - 0.32f * Math.min(1, mass)), 0);
    }
    public void fell(float pan) { play(FELL, 0.85f, pan, 0.96f + 0.03f * (++turn % 4), 0); }
    public void call(int animal, float pan, float gain) { if (animal < CALL.length) play(VOICE + CALL[animal], gain, pan, CALL_RATE[animal] * (0.97f + 0.02f * (++turn % 4)), 0); }
    public void snore(float pan) { play(FILES.length - 2, 0.13f, pan, 1.1f + 0.08f * (++turn % 5), 0); }
    public void wake(int animal, float pan) { play(FILES.length - 1, 0.35f, pan, 1.3f, 0); call(animal, pan, 0.4f); }
    /** Two rising notes: that was right. */
    public void good() { note(BELL, 67, 0.4f, 0); note(BELL, 74, 0.45f, 0.10f); }
    public void tap() { play(TAP, 0.6f, 0, 1, 0); }
    public void touch() { play(TOUCH, 0.5f, 0, 1, 0); }
    public void pick() { play(PICK, 0.5f, 0, 1.1f, 0); }
    public void turn() { play(TURN, 0.6f, 0, 0.95f + 0.04f * (++turn % 4), 0); }
    public void no() { play(NO, 0.5f, 0, 0.9f, 0); }
    public void letGo() { play(GO, 0.45f, 0, 0.9f, 0); }
    public void sheet() { play(SHEET, 0.55f, 0, 1.1f, 0); }
    public void hop(float pan) { play(SPRING, 0.5f, pan, 1.1f, 0); }
    public void stick(float pan) { play(STICK, 0.5f, pan, 1.1f, 0); }
    public void prick(float pan) { play(PRICK, 0.4f, pan, 1.5f, 0); play(SPRING, 0.35f, pan, 1.5f, 0.02f); }
    public void walk(float pan) { play(STEPS, 0.45f, pan, 1, 0); }
    public void paint() { play(PAINT, 0.4f, 0, 1.1f, 0); }
    public void sit(int seat) { play(SIT, 0.6f, 0, 1, 0); note(PIZZ, 64 - 4 * Math.min(3, seat), 0.6f, 0.02f); }
    public void bell() { for (int i = 0; i < 6; i++) note(BELL, i % 2 == 0 ? 72 : 76, 0.6f - 0.07f * i, 0.16f * i); }
    private void note(int inst, int key, float gain, float in) { play(inst, gain, (key % 5 - 2) * 0.12f, (float) Math.pow(2, (key - base(inst)) / 12.0), in); }
    private static int base(int inst) { return inst == BASS ? 36 : inst == BELL ? 72 : 60; }
    public void prize() { int[] k = {60, 64, 67, 72, 76}; for (int i = 0; i < 5; i++) note(BELL, k[i], 0.4f, 0.07f * i); play(PARTY, 0.5f, 0, 1, 0); }
    public void win() {
        hush = 2.4f;
        int[] k = {60, 62, 64, 67, 69, 72, 74, 76, 79, 84};
        for (int i = 0; i < k.length; i++) { note(MARIMBA, k[i], 0.6f, 0.08f * i); if (i % 2 == 1) note(STEEL, k[i], 0.45f, 0.08f * i); }
        for (int i = 0; i < 3; i++) note(GUITAR, 60 + i * 4 - i / 2, 0.5f, 0.88f);
        play(KICK, 0.8f, 0, 1, 0.88f); play(CLAP, 0.6f, 0, 1, 0.88f); play(CHEER, 0.35f, 0, 1, 0.5f); play(PARTY, 0.55f, -0.3f, 1, 0.5f); play(PARTY, 0.45f, 0.4f, 1.2f, 0.72f);
    }
    public void lose() { hush = 2.4f; int[] k = {67, 66, 65, 64, 60}; for (int i = 0; i < 5; i++) note(PIZZ, k[i] - 5, 0.65f, 0.3f + 0.17f * i + (i == 4 ? 0.12f : 0)); play(SLAP, 0.6f, 0, 0.8f, 1.12f); }

    private void voice(int f, float gain, float pan, float rate, float echo, boolean music) {
        if (rec[f] == null) return;
        int best = 0;
        double old = -1;
        for (int i = 0; i < V; i++) {
            if (d[i] == null) { best = i; break; }
            double k = pos[i] / d[i].length - (mus[i] ? 0 : 0.3);
            if (k > old) { old = k; best = i; }
        }
        pan = Math.max(-0.7f, Math.min(0.7f, pan));
        d[best] = rec[f]; pos[best] = 0; step[best] = rate * 44100.0 / RATE;
        gl[best] = gain * (float) Math.sqrt(0.5 - pan / 2) * 1.41f; gr[best] = gain * (float) Math.sqrt(0.5 + pan / 2) * 1.41f;
        wet[best] = echo; mus[best] = music;
    }
    private void tone(int inst, int key, float gain, float pan) { voice(inst, gain, pan, (float) Math.pow(2, (key - base(inst)) / 12.0), 0.16f, true); }
    private void drum(int inst, float gain, float pan, float rate) { voice(inst, gain, pan, rate, 0.10f, true); }

    // ---- Music --------------------------------------------------------------------------------------------------------
    /** Each place has its key, its chords (root and whether minor), its lead and its pace. */
    private static final int[] KEY = {60, 62, 57, 65, 63, 58}, LEAD = {MARIMBA, STEEL, GUITAR, STEEL, BELL, MARIMBA}, PACE = {108, 100, 104, 114, 98, 110};
    /** Chord roots as steps of the major scale, two bars of each four. */
    private static final int[][] TURNS = {{0, 3, 4, 0, 5, 3, 1, 4}, {0, 5, 3, 4, 0, 5, 1, 4}, {5, 3, 0, 4, 5, 3, 1, 2}, {0, 4, 5, 3, 0, 4, 3, 4}, {0, 2, 3, 0, 5, 2, 3, 4}, {5, 4, 3, 2, 5, 4, 3, 4}};
    private static final int[] MAJOR = {0, 2, 4, 5, 7, 9, 11};
    private static final int R = -99;
    /** Tunes for the lead, in steps of the scale above the key, an eighth each: a call of two bars and an answer of two. */
    private static final int[][][] TUNE = {
        {{4, R, 4, 5, 4, 2, R, 0, R, 2, R, 3, 5, R, 3, R}, {4, R, 6, R, 4, 2, 1, R, 2, R, 0, R, 0, R, R, R}, {7, R, 5, R, 7, 5, 4, R, 5, R, 3, R, 5, 3, 1, R}, {R, 1, 3, 4, R, 6, 4, R, 7, R, R, 4, R, R, R, R}},
        {{0, R, R, 2, R, 4, R, R, 5, R, R, 4, R, 2, R, R}, {3, R, R, 5, R, 7, R, 5, 4, R, 1, R, R, R, R, R}, {7, R, R, 6, R, 4, R, R, 5, 4, R, 2, R, 0, R, R}, {1, R, 3, R, 5, R, 3, R, 4, R, R, R, 6, R, R, R}},
        {{5, 4, 2, R, 5, R, 7, R, 3, R, 5, 3, R, 0, R, R}, {4, 2, 0, R, 4, R, 7, R, 6, R, 4, R, R, 1, R, R}, {9, R, 7, 5, R, 4, 5, R, 7, R, 5, 3, R, 5, R, R}, {3, R, 1, 3, R, 5, 3, R, 4, R, 6, R, 8, R, R, R}},
        {{7, R, 4, 7, R, 4, 9, R, 8, R, 6, 8, R, 4, R, R}, {5, R, 9, R, 7, 5, R, 7, 5, R, 3, R, 5, R, 7, R}, {7, 7, R, 4, R, 2, 4, R, 6, 6, R, 4, R, 1, 4, R}, {5, R, 5, 3, R, 5, 7, R, 8, R, 6, R, 4, R, R, R}},
        {{4, R, R, R, 7, R, 6, R, 4, R, 2, R, R, R, R, R}, {5, R, R, 4, 3, R, 5, R, 4, R, R, R, 2, R, R, R}, {7, R, R, 9, R, 7, R, R, 6, R, 4, R, 2, R, R, R}, {3, R, 5, R, 7, R, 5, R, 4, R, R, R, 1, R, R, R}},
        {{5, R, 5, 7, R, 5, 4, R, 6, R, 4, R, 1, R, R, R}, {5, R, 3, 5, R, 7, 5, R, 4, R, 2, R, 6, R, 4, R}, {9, R, 7, 9, R, 7, 5, R, 8, R, 6, R, 4, R, 6, R}, {7, R, 5, 3, R, 5, 7, R, 8, R, R, 6, 4, R, R, R}}};
    private int beat;
    private double wait = 0.6;
    private boolean was;

    private static int step(int p, int s) { int o = Math.floorDiv(s, 7); return KEY[p] + 12 * o + MAJOR[s - 7 * o]; }

    /** The next sixteenth. In a match the lead rests most of the time, and the band thins as the pile gets shaky. */
    private void tune() {
        int p = place;
        if (playing != was) { was = playing; beat = 0; wait += 0.3; return; }
        int s = beat % 16, bar = beat / 16 % 16, root = TURNS[p][bar % 8];
        float h = playing ? heat : 0, g = playing ? 0.62f : 0.92f, thin = Math.max(0, 1 - 1.3f * h);
        String low = p % 2 == 0 ? "x..x..x...x.x..." : "x.....x.x...x.x.";
        if (s % 8 == 0 || h < 0.75f && s == 6) drum(KICK, (s == 0 ? 0.55f : 0.36f) * g, 0, 1);
        if (h < 0.75f && low.charAt(s) == 'x') { int r = step(p, root) - 24; tone(BASS, (r > 41 ? r - 12 : r) + (s == 12 ? 7 : 0), 0.52f * g, 0); }
        if (thin > 0.05f) {
            if (s % 4 == 2) drum(HAT, 0.24f * g * thin, 0.35f, 1); else if (s % 2 == 0) drum(HAT, 0.12f * g * thin, 0.35f, 1.1f);
            if (s == 4 || s == 12) drum(CLAP, 0.16f * g * thin, 0.1f, 1);
            if (s == 3 || s == 11 || s == 14) drum(s == 14 ? SLAP : CONGA, 0.26f * g * thin, -0.35f, s == 11 ? 1.18f : 1);
            // The guitar or the electric piano answers off the beat.
            if (s == 2 || s == 6 || s == 10 || playing && s == 13) for (int k = 0; k < 3; k++) { int n = step(p, root + 2 * k); while (n > 70) n -= 12; tone(p == 4 || p == 1 ? KEYS : GUITAR, n, 0.13f * g * thin, -0.25f + 0.1f * k); }
        }
        boolean sing = !playing || bar >= 8 && bar < 12;
        if (sing && s % 2 == 0) {
            int n = TUNE[p][(bar / 2) % 4][(bar % 2 * 16 + s) / 2];
            if (n != R) { int key = step(p, n) + (KEY[p] < 60 ? 12 : 0); tone(LEAD[p], key, (LEAD[p] == BELL ? 0.24f : LEAD[p] == STEEL ? 0.30f : 0.42f) * g * Math.max(0.3f, thin), 0.12f); if (!playing && bar >= 8) tone(PIZZ, key - 12, 0.20f * g, -0.2f); }
        }
        // While you think, a marimba keeps a small figure going.
        if (playing && !sing && thin > 0.3f && s % 4 == (bar % 2 == 0 ? 0 : 2)) tone(MARIMBA, step(p, root + new int[]{0, 4, 2, 4}[s / 4]) + (KEY[p] < 60 ? 12 : 0), 0.20f * thin, 0.25f);
        beat++;
        wait += 60.0 / (PACE[p] - (playing ? 8 : 0)) / 4 * (s % 2 == 0 ? 1.14 : 0.86);
    }

    /** Fills buf with n stereo frames. */
    public void render(short[] buf, int n) {
        while (qTail != qHead) {
            int i = qTail;
            if (fxOn) {
                if (qIn[i] <= 0) voice(qId[i], qGain[i], qPan[i], qRate[i], 0.14f, false);
                else for (int k = 0; k < due.length; k++) if (due[k] == null) { due[k] = new double[]{clock + qIn[i], qId[i], qGain[i], qPan[i], qRate[i]}; break; }
            }
            qTail = (qTail + 1) % Q;
        }
        double dt = n / (double) RATE;
        clock += dt;
        if (hush > 0) hush = (float) Math.max(0, hush - dt);
        for (int i = 0; i < due.length; i++) if (due[i] != null && due[i][0] <= clock) { double[] q = due[i]; if (fxOn) voice((int) q[1], (float) q[2], (float) q[3], (float) q[4], 0.18f, false); due[i] = null; }
        boolean m = musicOn && !otherMusic && !quiet;
        if (m) { wait -= dt; int guard = 0; while (wait <= 0 && guard++ < 4) tune(); }
        float goal = m ? hush > 0 ? 0.05f : 0.62f : 0;
        for (int i = 0; i < n; i++) {
            float l = 0, r = 0, e = 0;
            master += ((quiet ? 0 : 1) - master) * 0.0008f; musicLevel += (goal - musicLevel) * 0.0003f;
            for (int k = 0; k < V; k++) {
                float[] a = d[k];
                if (a == null) continue;
                int j = (int) pos[k];
                if (j >= a.length - 1) { d[k] = null; continue; }
                float f = (float) (pos[k] - j), s = a[j] + (a[j + 1] - a[j]) * f;
                if (mus[k]) s *= musicLevel;
                pos[k] += step[k];
                l += s * gl[k]; r += s * gr[k]; e += s * (gl[k] + gr[k]) * 0.5f * wet[k];
            }
            float a0 = line[0][at[0]], a1 = line[1][at[1]], a2 = line[2][at[2]], a3 = line[3][at[3]], h = (a0 + a1 + a2 + a3) * 0.5f;
            in(0, e + (a0 - h) * 0.58f); in(1, e + (a1 - h) * 0.58f); in(2, e + (a2 - h) * 0.58f); in(3, e + (a3 - h) * 0.58f);
            l += (a0 + a2) * 0.36f; r += (a1 + a3) * 0.36f;
            buf[i * 2] = out(l * master); buf[i * 2 + 1] = out(r * master);
        }
    }
    private void in(int k, float v) { damp[k] += (v - damp[k]) * 0.5f; line[k][at[k]] = damp[k]; if (++at[k] == line[k].length) at[k] = 0; }
    /** Rounds off peaks instead of cutting them. */
    private static short out(float v) { v *= 0.85f; float a = Math.abs(v); if (a > 0.7f) v = Math.signum(v) * (0.7f + 0.29f * (float) Math.tanh((a - 0.7f) / 0.29f)); return (short) (v * 32700); }
}
