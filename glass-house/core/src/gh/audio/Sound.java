package gh.audio;

/**
 * All sound. Everything heard starts from a recording in assets/sounds; the music is played on recorded glasses, harp, bells and a
 * singing bowl from tunes written here. render is called from the audio thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int TURN = 0, LET_GO = 1, CLACK = 2, CLACK_HARD = 3, CLACK_SOFT = 4, OUT = 5, STOP = 6, POINT = 7, PIP = 8, WIN = 9, LOSE = 10, REWIND = 11, TAP = 12;
    public static final String[] FILES = {"turn", "go", "clack", "clack_hard", "clack_soft", "out", "stop", "hand_bell", "wine_glass", "harp", "singing_bowl", "rewind", "tap",
        "dulcimer", "slide", "sweep_a", "sweep_b", "robin", "hoot", "flap", "church_bell", "honk"};
    private static final float[] LEVEL = {0.5f, 0.7f, 1, 1.05f, 0.8f, 0.6f, 0.5f, 0.5f, 0.5f, 0.6f, 0.6f, 0.5f, 0.5f, 0.45f, 1, 0.36f, 0.34f, 0.10f, 0.12f, 0.10f, 0.07f, 0.09f};
    private static final int BELL = 7, GLASS = 8, HARP = 9, BOWL = 10, DULC = 13, SLIDE = 14, SWEEP = 15;
    /** Pitch of each recorded note, as a MIDI number. */
    private static final float[] KEY = {0, 0, 0, 0, 0, 0, 0, 72, 79, 72, 57, 0, 0, 69};

    private final float[][] fx = new float[FILES.length][];
    private static final int V = 32;
    private final float[][] d = new float[V][];
    private final double[] pos = new double[V], step = new double[V];
    private final float[] gl = new float[V], gr = new float[V], wet = new float[V];
    private final boolean[] mus = new boolean[V];
    private final int[] qId = new int[64];
    private final float[] qGain = new float[64], qPan = new float[64], qRate = new float[64];
    private volatile int qHead;
    private int qTail;

    private volatile boolean fxOn = true, musicOn = true, quiet;
    /** Set while another app plays music; ours then keeps silent. */
    public volatile boolean otherMusic;
    public volatile int hall;
    public volatile boolean inPlay, menu;
    private volatile float speed, sweep;
    private float slideLevel, slideRate = 1, master, musicLevel, swept;
    private double slideAt, sweepAt;
    private boolean side;
    // A stone hall: four long echoes feeding each other.
    private final float[][] line = {new float[2903], new float[3541], new float[4211], new float[4967]};
    private final int[] at = new int[4];
    private final float[] damp = new float[4];

    /** A mono 16-bit WAV with a plain 44-byte header, at 44.1 kHz. */
    public void recording(int i, byte[] wav) {
        int n = (wav.length - 44) / 2;
        float[] o = new float[n + 1];
        for (int k = 0; k < n; k++) o[k] = (short) (wav[44 + k * 2] & 255 | wav[45 + k * 2] << 8) / 32768f;
        fx[i] = o;
    }

    public void on(boolean sound, boolean music) { fxOn = sound; musicOn = sound && music; }
    public void quiet(boolean q) { quiet = q; if (q) { speed = 0; sweep = 0; } }
    public void slide(float v, float s) { speed = v; sweep = s; }

    public void play(int id, float gain, float pan, float rate) {
        int n = (qHead + 1) & 63;
        if (n == qTail) return;
        qId[qHead] = id; qGain[qHead] = gain; qPan[qHead] = pan; qRate[qHead] = rate;
        qHead = n;
    }

    private void voice(int f, float gain, float pan, float rate, float echo, boolean music) {
        if (fx[f] == null) return;
        int best = 0;
        double old = -1;
        for (int i = 0; i < V; i++) {
            if (d[i] == null) { best = i; break; }
            double k = pos[i] / d[i].length;
            if (k > old) { old = k; best = i; }
        }
        pan = Math.max(-0.8f, Math.min(0.8f, pan));
        d[best] = fx[f]; pos[best] = 0; step[best] = rate * 44100.0 / RATE;
        gl[best] = gain * LEVEL[f] * (float) Math.sqrt(0.5 - pan / 2) * 1.41f; gr[best] = gain * LEVEL[f] * (float) Math.sqrt(0.5 + pan / 2) * 1.41f;
        wet[best] = echo; mus[best] = music;
    }

    private void note(int inst, float midi, float gain, float pan, boolean music) {
        voice(inst, gain, pan, (float) Math.pow(2, (midi - KEY[inst]) / 12), music ? 0.45f : 0.35f, music);
    }

    /** Notes waiting to sound: time, instrument, pitch, gain, pan. */
    private final double[][] due = new double[48][];
    private double clock;

    private void later(double in, int inst, float midi, float gain, float pan) {
        for (int i = 0; i < due.length; i++) if (due[i] == null) { due[i] = new double[]{clock + in, inst, midi, gain, pan}; return; }
    }

    private void start(int id, float gain, float pan, float rate) {
        int[] key = SCALE[hall];
        switch (id) {
            case POINT: later(0, BELL, 72, gain * .8f, 0); later(0.13, BELL, 76, gain * .8f, 0); later(0.26, BELL, 79, gain * .8f, 0); break;
            case PIP: note(GLASS, ROOT[hall] + 24 + key[Math.min(6, Math.round((rate - 1) / 0.12f) * 2 % 7)] + (rate > 1.4f ? 12 : 0), gain, 0, false); break;
            case WIN:
                int[] up = {0, 4, 7, 12, 16, 19, 24};
                for (int i = 0; i < up.length; i++) later(0.12 * i, i % 2 == 0 ? BELL : HARP, 60 + up[i], gain * .8f, (i - 3) * .12f);
                later(0.95, BOWL, 60, gain * .8f, 0);
                break;
            case LOSE: later(0, HARP, 67, gain * .7f, 0); later(0.24, HARP, 64, gain * .7f, 0); later(0.48, HARP, 57, gain * .7f, 0); later(0.7, BOWL, 53, gain * .5f, 0); break;
            default: voice(id, gain, pan, rate, id == TAP || id == TURN ? 0.12f : 0.30f, false);
        }
    }

    // ---- Music: a slow tune for each hall ------------------------------------------------------------------------------

    private static final int[] ROOT = {60, 62, 57, 65, 59, 64};
    private static final int[][] SCALE = {{0, 2, 4, 5, 7, 9, 11}, {0, 2, 4, 6, 7, 9, 11}, {0, 2, 3, 5, 7, 8, 10}, {0, 2, 4, 5, 7, 9, 10}, {0, 2, 3, 5, 7, 9, 10}, {0, 2, 4, 7, 9, 11, 12}};
    /** Chord roots, one a bar, as steps of the scale. */
    private static final int[][] BARS = {{0, 5, 3, 4, 0, 3, 1, 4}, {0, 1, 5, 4, 3, 1, 4, 0}, {0, 5, 3, 0, 5, 2, 3, 4}, {0, 6, 3, 0, 4, 3, 6, 0}, {0, 3, 0, 4, 5, 3, 6, 0}, {0, 3, 4, 1, 0, 4, 3, 0}};
    /** Tunes: 6 beats a bar, a step of the scale above the root or -9 for a rest. */
    private static final int R = -9;
    private static final int[][] TUNE = {
        {4, R, R, 2, R, 4, 5, R, R, 4, R, R, 3, R, 5, R, 7, R, 6, R, 4, R, R, R, 7, R, R, 6, R, 4, 5, R, 3, R, R, R, 1, R, 3, R, 5, R, 4, R, R, R, R, R},
        {2, R, 4, R, 6, R, 5, R, R, 3, R, R, 4, R, 2, R, 0, R, 1, R, R, R, R, R, 5, R, 7, R, 6, R, 5, R, 3, R, R, R, 4, R, 6, R, 4, R, 7, R, R, R, R, R},
        {4, R, R, R, 2, R, 0, R, R, 2, R, R, 3, R, 2, R, 0, R, 2, R, R, R, R, R, 7, R, R, 5, R, R, 6, R, 4, R, R, R, 3, R, R, 5, R, 3, 4, R, R, R, R, R},
        {0, R, 2, R, 4, R, 6, R, R, 5, R, 3, 5, R, R, R, 3, R, 4, R, R, R, R, R, 8, R, 6, R, 4, R, 5, R, 3, R, R, R, 6, R, 5, R, 3, R, 4, R, R, R, R, R},
        {7, R, R, 6, R, 4, 5, R, 3, R, R, R, 4, R, R, 2, R, R, 4, R, R, R, R, R, 5, R, 7, R, 9, R, 8, R, 7, R, 5, R, 6, R, 4, R, R, R, 7, R, R, R, R, R},
        {4, R, 3, R, 2, R, 3, R, R, R, R, R, 5, R, 4, R, 3, R, 4, R, R, R, R, R, 7, R, 5, R, 4, R, 6, R, R, 5, R, R, 3, R, 4, R, 2, R, 0, R, R, R, R, R}};
    private int beat, round;
    private double wait = 1.2;

    private float pitch(int h, int s) { int o = Math.floorDiv(s, 7); return ROOT[h] + SCALE[h][s - o * 7] + 12 * o; }

    private void tune() {
        int h = hall, bars = 8, bar = beat / 6, b = beat % 6, c = BARS[h][bar];
        float soft = 0.8f + 0.2f * (float) Math.sin(beat * 0.26);
        if (b == 0) note(BOWL, pitch(h, c) - 12, 0.50f * soft, -0.1f, true);
        int[] broken = {0, 2, 4, 7, 4, 2};
        boolean thin = round % 3 == 2 && bar < 4;
        if (!thin && (b != 0 || round % 2 == 1)) note(h == 3 || h == 4 ? DULC : HARP, pitch(h, c + broken[b]) - (ROOT[h] > 62 ? 12 : 0), 0.30f * soft * (b % 2 == 0 ? 1 : 0.75f), b * 0.12f - 0.3f, true);
        int t = TUNE[h][beat];
        if (t != R && (round % 2 == 0 || bar >= 4)) note(round % 4 == 2 ? BELL : GLASS, pitch(h, t) + (ROOT[h] > 62 ? 0 : 12), 0.34f * soft, 0.2f, true);
        wait += b == 5 ? 0.62 : 0.52;
        if (++beat == bars * 6) { beat = 0; round++; if (round % 2 == 0) wait += 7; }
    }

    // ---- Now and then, something from outside --------------------------------------------------------------------------

    private static final int[][] LIFE = {{17, 19, 20}, {17, 17, 19}, {18, 20, 18}, {21, 19, 21}, {19, 20, 17}, {18, 19, 20}};
    private double lifeIn = 9;
    private int life;

    /** Fills buf with n stereo frames. */
    public void render(short[] buf, int n) {
        while (qTail != qHead) { if (fxOn) start(qId[qTail], qGain[qTail], qPan[qTail], qRate[qTail]); qTail = (qTail + 1) & 63; }
        double dt = n / (double) RATE;
        clock += dt;
        for (int i = 0; i < due.length; i++) if (due[i] != null && due[i][0] <= clock) { if (fxOn) note((int) due[i][1], (float) due[i][2], (float) due[i][3], (float) due[i][4], false); due[i] = null; }
        boolean m = musicOn && !otherMusic && !quiet;
        if (m) { wait -= dt; while (wait <= 0) tune(); }
        lifeIn -= dt;
        if (lifeIn <= 0) {
            int[] l = LIFE[hall];
            if (fxOn && !quiet) voice(l[life % l.length], 1, life % 2 == 0 ? -0.6f : 0.5f, 0.95f + 0.05f * (life % 3), 0.85f, false);
            life++;
            lifeIn = 17 + (life * 7 % 5) * 5;
        }
        // The broom: one stroke this way, one that way.
        float sw = sweep;
        if (sw > 0.12f && fxOn) {
            sweepAt -= dt * (0.6 + sw);
            if (sweepAt <= 0) { voice(side ? SWEEP : SWEEP + 1, 0.35f + 0.65f * sw, side ? -0.15f : 0.15f, 0.95f + 0.10f * sw, 0.10f, false); side = !side; sweepAt = 0.30; }
        } else sweepAt = 0;
        float v = speed, wantLevel = fxOn && v > 0.02f ? Math.min(0.34f, 0.05f + 0.115f * v) : 0, wantRate = 0.62f + 0.17f * Math.min(3.4f, v);
        float mg = inPlay ? 0.62f : 1f;
        float[] sl = fx[SLIDE];
        for (int i = 0; i < n; i++) {
            float l = 0, r = 0, e = 0;
            master += ((quiet ? 0 : 1) - master) * 0.0008f;
            musicLevel += ((m ? mg : 0) - musicLevel) * 0.0001f;
            slideLevel += (wantLevel - slideLevel) * 0.0006f;
            slideRate += (wantRate - slideRate) * 0.0004f;
            for (int k = 0; k < V; k++) {
                float[] a = d[k];
                if (a == null) continue;
                int j = (int) pos[k];
                if (j >= a.length - 1) { d[k] = null; continue; }
                float f = (float) (pos[k] - j), s = a[j] + (a[j + 1] - a[j]) * f;
                if (mus[k]) s *= musicLevel;
                pos[k] += step[k];
                l += s * gl[k]; r += s * gr[k];
                e += s * (gl[k] + gr[k]) * 0.5f * wet[k];
            }
            if (sl != null && slideLevel > 0.0005f) {
                int len = sl.length - 1;
                int j = (int) slideAt;
                float s = sl[j] + (sl[j + 1 >= len ? 0 : j + 1] - sl[j]) * (float) (slideAt - j);
                slideAt += slideRate * 44100.0 / RATE;
                if (slideAt >= len) slideAt -= len;
                s *= slideLevel;
                l += s; r += s; e += s * 0.25f;
            }
            float a0 = line[0][at[0]], a1 = line[1][at[1]], a2 = line[2][at[2]], a3 = line[3][at[3]];
            float h = (a0 + a1 + a2 + a3) * 0.5f;
            in(0, e + (a0 - h) * 0.80f); in(1, e + (a1 - h) * 0.80f); in(2, e + (a2 - h) * 0.80f); in(3, e + (a3 - h) * 0.80f);
            l += (a0 + a2) * 0.42f; r += (a1 + a3) * 0.42f;
            buf[i * 2] = out(l * master); buf[i * 2 + 1] = out(r * master);
        }
    }

    private void in(int k, float v) {
        damp[k] += (v - damp[k]) * 0.42f;
        line[k][at[k]] = damp[k];
        if (++at[k] == line[k].length) at[k] = 0;
    }

    /** Rounds off peaks instead of cutting them. */
    private static short out(float v) {
        v *= 0.9f;
        float a = Math.abs(v);
        if (a > 0.7f) v = Math.signum(v) * (0.7f + 0.29f * (float) Math.tanh((a - 0.7f) / 0.29f));
        return (short) (v * 32700);
    }
}
