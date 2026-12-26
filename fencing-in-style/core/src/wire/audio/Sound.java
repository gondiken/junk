package wire.audio;

import wire.gfx.Files;

/** All sound: recordings from assets/sounds.bin, and a small swinging band that plays tunes written here. render runs on the audio thread, the rest is called by the game. */
public final class Sound {
    public static final int RATE = 48000;
    private static final String[] NAMES = {"clash_a", "clash_b", "clash_c", "touch", "spring", "swish", "leap", "tell", "hop", "land", "step_a", "step_b", "fall", "ring", "tap", "wear", "no", "meow", "purr", "vibes", "bass", "keys", "piano", "guitar", "glock", "kick", "brush", "hat", "rim", "shake", "clap"};
    private static final int CLASH = 0, TOUCH = 3, SPRING = 4, SWISH = 5, LEAP = 6, TELL = 7, HOP = 8, LAND = 9, STEP = 10, FALL = 12, RING = 13, TAP = 14, WEAR = 15, NO = 16, MEOW = 17, PURR = 18, VIBES = 19, BASS = 20, KEYS = 21, PIANO = 22, GUITAR = 23, GLOCK = 24, KICK = 25, BRUSH = 26, HAT = 27, RIM = 28, SHAKE = 29, CLAP = 30;
    /** The note at which each instrument was recorded. */
    private static final float[] KEY = new float[NAMES.length];
    static { KEY[VIBES] = 65; KEY[BASS] = 50; KEY[KEYS] = 60; KEY[PIANO] = 72; KEY[GUITAR] = 52; KEY[GLOCK] = 84; }
    private final float[][] rec = new float[NAMES.length][];
    private static final int V = 48; private final float[][] d = new float[V][]; private final double[] pos = new double[V], step = new double[V]; private final float[] gl = new float[V], gr = new float[V], wet = new float[V]; private final boolean[] mus = new boolean[V];
    private static final int Q = 128; private final int[] qId = new int[Q]; private final float[] qGain = new float[Q], qPan = new float[Q], qRate = new float[Q], qIn = new float[Q]; private volatile int qHead; private int qTail; private final double[][] due = new double[64][]; private double clock;
    private volatile boolean fxOn = true, musicOn = true, quiet; /** Another app plays music; ours then keeps silent. */ public volatile boolean otherMusic;
    private volatile int scene, place; private volatile float heat; private float master, musicLevel, duck = 1; private int turn;
    private final float[][] room = {new float[1187], new float[1601], new float[2053], new float[2411]}; private final int[] at = new int[4]; private final float[] damp = new float[4];

    public void load(Files f) {
        byte[] b = f.file("sounds.bin"); int[] o = {0}; int n = i32(b, o); for (int i = 0; i < n; i++) { int l = i32(b, o); StringBuilder s = new StringBuilder(); for (int k = 0; k < l; k++) s.append((char) b[o[0] + k]); o[0] += l; int m = i32(b, o); float[] a = new float[m + 1]; for (int k = 0; k < m; k++) a[k] = (short) (b[o[0] + k * 2] & 255 | b[o[0] + k * 2 + 1] << 8) / 32768f; o[0] += m * 2; for (int k = 0; k < NAMES.length; k++) if (NAMES[k].contentEquals(s)) rec[k] = a; }
    }
    private static int i32(byte[] b, int[] o) { int i = o[0]; o[0] += 4; return b[i] & 255 | (b[i + 1] & 255) << 8 | (b[i + 2] & 255) << 16 | b[i + 3] << 24; }

    public void on(boolean sound, boolean music) { fxOn = sound; musicOn = music; }
    public void quiet(boolean q) { quiet = q; }
    /** 0 is the menus, 1 a fight; the place chooses the tune. */
    public void scene(int s, int p) { place = Math.max(0, Math.min(5, p)); scene = s; }
    /** How near the fight is to its end, 0 to 1. */
    public void heat(float h) { heat = h; }

    private void play(int id, float gain, float pan, float rate, float in) { int n = (qHead + 1) % Q; if (n == qTail) return; qId[qHead] = id; qGain[qHead] = gain; qPan[qHead] = pan; qRate[qHead] = rate; qIn[qHead] = in; qHead = n; }
    private float vary() { turn++; return 0.95f + 0.025f * (turn * 7 % 5); }
    public void clash(float pan) { play(CLASH + turn % 3, 0.95f, pan, vary(), 0); }
    public void hit(float pan, boolean mine) { play(TOUCH, 0.95f, pan, mine ? 1.04f : 0.90f, 0); }
    public void fall(float pan) { play(FALL, 0.9f, pan, 1, 0); play(MEOW, 0.4f, -0.5f, 1.05f, 0.5f); }
    public void swish(float pan, float r) { play(SWISH, 0.38f, pan, vary() * r, 0); }
    public void leap(float pan, boolean run) { play(LEAP, 0.55f, pan, vary() * (run ? 0.8f : 1), 0); }
    public void wind(int who, float pan) { if (who == 1) play(TELL, 0.34f, pan, vary(), 0); else play(SWISH, 0.16f, pan, 0.8f, 0); }
    public void hop(float pan) { play(HOP, 0.5f, pan, vary(), 0); play(LAND, 0.42f, pan, vary(), 0.30f); }
    public void step(float pan, float pace) { play(STEP + turn % 2, 0.13f + 0.05f * Math.min(2, pace), pan, vary(), 0); }
    /** A ring is hung on its hook. */
    public void ring(int who) { play(RING, 0.55f, who == 1 ? 0.3f : -0.3f, who == 1 ? 0.84f : 1.0f, 0); }
    public void tap() { play(TAP, 0.6f, 0, 1, 0); }
    public void wear() { play(WEAR, 0.6f, 0, 1, 0); play(SPRING, 0.25f, 0, 1.3f, 0.03f); }
    public void no() { play(NO, 0.5f, 0, 1, 0); }
    public void go() { play(TAP, 0.45f, 0, 0.7f, 0); }
    private void note(int inst, int key, float gain, float in) { play(inst, gain, (key % 5 - 2) * 0.12f, (float) Math.pow(2, (key - KEY[inst]) / 12.0), in); }
    public void good() { note(GLOCK, 79, 0.28f, 0); note(GLOCK, 84, 0.30f, 0.09f); }
    public void end(boolean won, boolean prize) {
        if (won) { int[] k = {60, 64, 67, 69, 72, 76}; for (int i = 0; i < k.length; i++) { note(VIBES, k[i] + 5, 0.55f, 0.10f + 0.10f * i); if (i % 2 == 1) note(PIANO, k[i] + 17, 0.4f, 0.10f + 0.10f * i); } note(BASS, 41, 0.7f, 0.1f); note(BASS, 48, 0.7f, 0.40f); note(BASS, 53, 0.8f, 0.70f); play(CLAP, 0.5f, 0, 1, 0.70f); play(KICK, 0.8f, 0, 1, 0.70f); if (prize) { note(GLOCK, 89, 0.30f, 0.85f); note(GLOCK, 96, 0.25f, 0.97f); } play(PURR, 0.4f, -0.5f, 1, 1.4f); }
        else { int[] k = {65, 63, 60, 56}; for (int i = 0; i < k.length; i++) note(VIBES, k[i], 0.5f, 0.15f + 0.20f * i); note(BASS, 44, 0.7f, 0.75f); play(MEOW, 0.35f, -0.5f, 0.85f, 1.1f); }
    }

    private void voice(int f, float gain, float pan, float rate, float echo, boolean music) {
        if (rec[f] == null) return; int best = 0; double old = -1; for (int i = 0; i < V; i++) { if (d[i] == null) { best = i; break; } double k = pos[i] / d[i].length - (mus[i] ? 0 : 0.3); if (k > old) { old = k; best = i; } }
        pan = Math.max(-0.7f, Math.min(0.7f, pan)); d[best] = rec[f]; pos[best] = 0; step[best] = rate * 44100.0 / RATE; gl[best] = gain * (float) Math.sqrt(0.5 - pan / 2) * 1.41f; gr[best] = gain * (float) Math.sqrt(0.5 + pan / 2) * 1.41f; wet[best] = echo; mus[best] = music;
    }

    // ---- The band -----------------------------------------------------------------------------------------------------
    private void tone(int inst, int key, float gain, float pan) { voice(inst, gain, pan, (float) Math.pow(2, (key - KEY[inst]) / 12.0), 0.16f, true); }
    private static final int R = -99;
    /** Four chords for each place: root, then the kind (0 major seventh, 1 minor seventh, 2 seventh). */
    private static final int[][][] CHORDS = {{{53, 0}, {50, 1}, {55, 1}, {48, 2}}, {{55, 0}, {52, 1}, {57, 1}, {50, 2}}, {{50, 1}, {55, 2}, {48, 0}, {57, 2}}, {{57, 1}, {53, 0}, {50, 1}, {52, 2}}, {{52, 1}, {48, 0}, {45, 1}, {47, 2}}, {{48, 0}, {57, 1}, {50, 1}, {55, 2}}};
    private static final int[][] SHAPE = {{0, 4, 7, 11, 14}, {0, 3, 7, 10, 14}, {0, 4, 7, 10, 14}};
    /** Tunes in eighths over two bars, as steps of the chord; ten and more go an octave up. */
    private static final int[][][] SONG = {
        {{2, R, 3, 4, R, 3, R, 2, R, R, 1, 2, R, R, R, R}, {4, R, R, 3, R, 2, 3, R, 1, R, R, R, 2, R, 1, R}}, {{4, 3, R, 2, R, R, 3, R, 1, R, 2, R, R, R, R, R}, {2, R, 2, 3, R, 4, R, R, 3, R, 1, R, 2, R, R, R}}, {{1, R, R, 2, R, R, 3, R, 4, R, R, R, 3, 2, R, R}, {3, R, 4, R, R, 3, R, R, 2, R, R, 1, R, R, R, R}},
        {{4, R, 4, R, 3, R, 2, R, 3, R, 3, R, 1, R, R, R}, {1, 2, 3, R, 4, R, R, 3, 2, R, R, R, 1, R, R, R}}, {{2, R, R, R, 4, R, 3, R, R, R, 1, R, R, R, R, R}, {3, R, R, 2, R, R, 1, R, R, R, 2, R, R, R, R, R}}, {{4, R, 3, 4, R, 2, R, 3, 1, R, 2, R, 4, R, R, R}, {2, 3, 4, R, 3, R, 2, R, 1, R, R, 2, 3, R, R, R}}};
    private int beat; private double wait = 0.5; private int was = -1;
    /** The next eighth. The second of each pair comes late, as in swing. */
    private void tune() {
        int p = place, sc = scene, key = sc * 10 + p; if (key != was) { was = key; beat = 0; wait += 0.30; return; }
        int e = beat % 8, bar = beat / 8, c = bar % 4; int[] ch = CHORDS[p][c], sh = SHAPE[ch[1]]; int root = ch[0]; double pace;
        if (sc == 0) { // The menus: easy, with the tune on the vibraphone.
            pace = 104 + p * 2; if (e % 2 == 0) { int[] walk = {0, sh[2], 12, sh[3]}; tone(BASS, low(root + walk[e / 2]), 0.42f, -0.05f); voice(HAT, 0.10f, 0.3f, 1, 0.05f, true); } if (e == 2 || e == 6) voice(BRUSH, 0.20f, 0.1f, 1, 0.1f, true); if (e == 3 || e == 7) voice(HAT, 0.06f, 0.3f, 1.05f, 0.05f, true); if (e == 0) voice(KICK, 0.30f, 0, 1, 0.05f, true);
            if (e == 1 || e == 4 && bar % 2 == 1) for (int i = 1; i < 4; i++) tone(KEYS, mid(root + sh[i]), 0.115f, -0.3f); if (bar % 8 >= 2) { int n = SONG[p][bar / 2 % 2][(bar % 2) * 8 + e]; if (n != R) tone(VIBES, mid(root + sh[n]) + 12, 0.38f, 0.2f); }
        } else { // A fight: bass and drums drive, the tune only answers now and then, and all of it grows with the score.
            float h = heat; pace = 138 + p * 2 + 14 * h; int[] walk = {0, 0, sh[1], sh[2], 12, sh[3], sh[2], sh[1]}; if (e % 2 == 0 || e == 3 || h > 0.55f && e == 7) tone(BASS, low(root + walk[(e + bar) % 8]), e == 0 ? 0.60f : 0.48f, 0);
            if (e == 0 || e == 5 || h > 0.5f && e == 3) voice(KICK, 0.55f, 0, 1, 0.05f, true); if (e == 2 || e == 6) { voice(BRUSH, 0.34f, 0.1f, 1, 0.12f, true); if (h > 0.35f) voice(RIM, 0.20f, 0.1f, 1, 0.12f, true); } voice(HAT, e % 2 == 0 ? 0.13f : 0.09f, 0.35f, e % 4 == 3 ? 1.1f : 1, 0.05f, true); if (h > 0.6f) voice(SHAKE, 0.10f, -0.4f, 1, 0.05f, true);
            if (e == 1 || e == 4 && c % 2 == 1) for (int i = 1; i < 4; i++) tone(GUITAR, mid(root + sh[i]), 0.20f, -0.35f); if (bar % 4 == 3 || h > 0.7f && bar % 2 == 1) { int n = SONG[p][1][8 + e]; if (n != R) tone(VIBES, mid(root + sh[n]) + 12, 0.26f, 0.3f); } if (bar % 8 == 0 && e == 0) tone(PIANO, mid(root) + 12, 0.22f, 0.2f);
        }
        beat++; if (beat >= 64 * 8) beat = 0; wait += 60 / pace / 2 * (e % 2 == 0 ? 1.24 : 0.76);
    }
    private static int low(int k) { while (k > 55) k -= 12; while (k < 38) k += 12; return k; }
    private static int mid(int k) { while (k > 68) k -= 12; while (k < 55) k += 12; return k; }

    /** Fills buf with n stereo frames. */
    public void render(short[] buf, int n) {
        while (qTail != qHead) { int i = qTail; if (fxOn) { if (qIn[i] <= 0) { voice(qId[i], qGain[i], qPan[i], qRate[i], 0.14f, false); if (qId[i] <= TOUCH || qId[i] == FALL) duck = 0.55f; } else for (int k = 0; k < due.length; k++) if (due[k] == null) { due[k] = new double[]{clock + qIn[i], qId[i], qGain[i], qPan[i], qRate[i]}; break; } } qTail = (qTail + 1) % Q; }
        double dt = n / (double) RATE; clock += dt; for (int i = 0; i < due.length; i++) if (due[i] != null && due[i][0] <= clock) { double[] q = due[i]; if (fxOn) voice((int) q[1], (float) q[2], (float) q[3], (float) q[4], 0.2f, false); due[i] = null; }
        boolean m = musicOn && !otherMusic && !quiet; if (m) { wait -= dt; int g = 0; while (wait <= 0 && g++ < 4) tune(); } float goal = m ? scene == 1 ? 0.50f : 0.80f : 0;
        for (int i = 0; i < n; i++) {
            float l = 0, r = 0, e = 0; master += ((quiet ? 0 : 1) - master) * 0.0008f; musicLevel += (goal - musicLevel) * 0.0002f; duck += (1 - duck) * 0.00004f;
            for (int k = 0; k < V; k++) { float[] a = d[k]; if (a == null) continue; int j = (int) pos[k]; if (j >= a.length - 1) { d[k] = null; continue; } float f = (float) (pos[k] - j), s = a[j] + (a[j + 1] - a[j]) * f; if (mus[k]) s *= musicLevel * duck; pos[k] += step[k]; l += s * gl[k]; r += s * gr[k]; e += s * (gl[k] + gr[k]) * 0.5f * wet[k]; }
            float a0 = room[0][at[0]], a1 = room[1][at[1]], a2 = room[2][at[2]], a3 = room[3][at[3]], h = (a0 + a1 + a2 + a3) * 0.5f; in(0, e + (a0 - h) * 0.66f); in(1, e + (a1 - h) * 0.66f); in(2, e + (a2 - h) * 0.66f); in(3, e + (a3 - h) * 0.66f); l += (a0 + a2) * 0.4f; r += (a1 + a3) * 0.4f;
            buf[i * 2] = out(l * master); buf[i * 2 + 1] = out(r * master);
        }
    }
    private void in(int k, float v) { damp[k] += (v - damp[k]) * 0.55f; room[k][at[k]] = damp[k]; if (++at[k] == room[k].length) at[k] = 0; }
    /** Rounds off peaks instead of cutting them. */
    private static short out(float v) { v *= 0.85f; float a = Math.abs(v); if (a > 0.7f) v = Math.signum(v) * (0.7f + 0.29f * (float) Math.tanh((a - 0.7f) / 0.29f)); return (short) (v * 32700); }
}
