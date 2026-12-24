package cut.audio;

/**
 * All sound. Paper, cloth, line and instruments are recordings (assets/sound-credits.txt); the tunes were written for the game and are
 * played on them while it runs, with more drums when lines are sawing. render is called from the sound thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int DART = 0, FLUTTER = 1, SAW = 2, SNAP = 3, STRAND = 4, BUMP = 5, TAP = 6, PAPER = 7, PRESS = 8, CHEER = 9, CROSS = 10, LAUNCH = 11, WEAR = 12, REEL = 13;
    private static final int KEYS = 14, FELT = 15, VIBES = 16, KALIMBA = 17, STEEL = 18, BASS = 19, KICK = 20, BRUSH = 21, RIM = 22, HAT = 23, SHAKE = 24, CLAP = 25, WILD = 26;
    private static final float[] LEVEL = {0.34f, 0.30f, 0.42f, 0.9f, 0.62f, 0.6f, 0.45f, 0.5f, 0.6f, 0.4f, 0.32f, 0.5f, 0.5f, 0.3f};

    public volatile boolean on = true, music = true;
    /** Another app is playing: its music goes first. */
    public volatile boolean otherMusic;
    public volatile boolean awake = true;

    private volatile short[][] data = new short[0][];
    private int[] note = new int[0];
    private static final int FILE_RATE = 32000;

    private static int word(byte[] b, int o) { return b[o] & 255 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | b[o + 3] << 24; }

    /** Takes assets/sounds.bin. */
    public void load(byte[] b) {
        int n = word(b, 0), at = 4 + n * 8;
        short[][] d = new short[n][];
        int[] m = new int[n];
        for (int i = 0; i < n; i++) {
            d[i] = new short[word(b, 4 + i * 8)];
            m[i] = word(b, 8 + i * 8);
            for (int k = 0; k < d[i].length; k++, at += 2) d[i][k] = (short) (b[at] & 255 | b[at + 1] << 8);
        }
        note = m;
        data = d;
    }

    // ---- What the game asks for: a ring between the two threads ----------------------------------------------------------------

    private static final int ASK = 64, WIN = 100, WON = 101, LOSE = 102;
    private final int[] askWhat = new int[ASK];
    private final float[] askLoud = new float[ASK], askPitch = new float[ASK], askPan = new float[ASK];
    private volatile int asked, heard;

    public void play(int what, float loud, float pitch, float pan) {
        int i = asked;
        if (i - heard >= ASK) return;
        askWhat[i & ASK - 1] = what;
        askLoud[i & ASK - 1] = loud;
        askPitch[i & ASK - 1] = pitch;
        askPan[i & ASK - 1] = Math.max(-1, Math.min(1, pan)) * 0.7f;
        asked = i + 1;
    }

    /** A rival's line is cut; all: that was the match. */
    public void win(boolean all) { play(all ? WON : WIN, 1, 1, 0); }
    public void lose() { play(LOSE, 1, 1, 0); }

    private volatile int place;
    private volatile boolean fight;
    private volatile float heat;

    public void place(int place, boolean fight, float heat) {
        this.place = place;
        this.fight = fight;
        this.heat = heat;
    }

    // ---- Voices --------------------------------------------------------------------------------------------------------------------

    private static final int VOICES = 36;
    private final short[][] vData = new short[VOICES][];
    private final double[] vAt = new double[VOICES], vStep = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES], vEcho = new float[VOICES], vNow = new float[VOICES], vOut = new float[VOICES];
    private final int[] vLeft = new int[VOICES];

    private void voice(int s, float loud, double pitch, float pan, float hold, float echo) {
        if (s >= data.length) return;
        int free = 0;
        double most = -1;
        for (int i = 0; i < VOICES; i++) {
            if (vData[i] == null) { free = i; break; }
            double done = vAt[i] / vData[i].length;
            if (done > most) { most = done; free = i; }
        }
        vData[free] = data[s];
        vAt[free] = 0;
        vStep[free] = pitch * FILE_RATE / RATE;
        double a = (pan + 1) * Math.PI / 4;
        vL[free] = loud * (float) Math.cos(a) * 1.3f / 32768;
        vR[free] = loud * (float) Math.sin(a) * 1.3f / 32768;
        vEcho[free] = echo;
        vNow[free] = 1;
        vLeft[free] = (int) (hold * RATE);
        vOut[free] = 1 / (0.18f * RATE);
    }

    private void tone(int s, int midi, float loud, float pan, float hold) {
        if (s < note.length) voice(s, loud, Math.pow(2, (midi - note[s]) / 12.0), pan, hold, 0.30f);
    }

    // ---- The tunes: slow beats, soft chords, a few notes on top. Each place has its own pace, chords and song ---------------------------

    /** Seconds for each sixteenth, the key, and the instrument of the song. */
    private static final float[] SIXTEENTH = {0.183f, 0.174f, 0.190f, 0.170f, 0.179f, 0.197f};
    private static final int[] KEY = {74, 77, 72, 67, 70, 73}, LEAD = {FELT, KALIMBA, VIBES, STEEL, FELT, VIBES}, SCALE = {0, 2, 4, 5, 7, 9, 11};
    /** Eight chords for each place: the bass and four notes. The first four come round three times out of four. */
    private static final int[][][] CHORD = {
        {{43, 59, 62, 66, 69}, {42, 57, 61, 64, 69}, {40, 59, 62, 66, 67}, {45, 59, 62, 64, 67}, {47, 57, 62, 66, 69}, {40, 59, 62, 66, 67}, {43, 59, 62, 66, 69}, {45, 59, 62, 64, 67}},
        {{41, 57, 60, 64, 67}, {38, 57, 60, 64, 65}, {46, 57, 62, 65, 69}, {36, 58, 62, 65, 67}, {45, 55, 60, 64, 67}, {38, 57, 60, 64, 65}, {43, 58, 62, 65, 69}, {36, 58, 62, 65, 67}},
        {{45, 55, 59, 60, 64}, {41, 57, 60, 64, 67}, {36, 55, 59, 64, 67}, {43, 55, 59, 62, 64}, {41, 57, 60, 64, 67}, {40, 55, 59, 62, 67}, {38, 57, 60, 64, 65}, {43, 55, 59, 62, 64}},
        {{40, 59, 62, 66, 67}, {36, 59, 64, 67, 71}, {45, 59, 60, 64, 67}, {47, 57, 62, 66, 69}, {36, 59, 64, 67, 71}, {38, 57, 59, 62, 66}, {40, 59, 62, 66, 67}, {40, 59, 62, 66, 67}},
        {{39, 58, 62, 67, 70}, {38, 57, 60, 65, 69}, {36, 58, 62, 63, 67}, {41, 58, 60, 63, 67}, {43, 58, 62, 65, 69}, {36, 58, 62, 63, 67}, {39, 58, 62, 67, 70}, {41, 58, 60, 63, 67}},
        {{37, 56, 60, 63, 65}, {46, 56, 60, 61, 65}, {42, 58, 61, 65, 68}, {44, 56, 60, 63, 65}, {41, 56, 60, 63, 68}, {46, 56, 60, 61, 65}, {42, 58, 61, 65, 68}, {44, 56, 60, 63, 65}},
    };
    /** Four bars of eighths, a step of the scale for each, - for none. */
    private static final String[] SONG = {
        "- - 4 - 6 - 5 4 - - - - - - - - - - 3 - 4 - 6 - 2 - 1 - - - - -",
        "4 - - 2 - - 0 - - - 2 3 4 - - - 5 - - 4 - - 2 - - - - - - - - -",
        "- 2 - 4 - - 6 - - - 5 - 4 - - - - 2 - 4 - - 1 - - - - - 0 1 2 -",
        "2 - - - 4 - 2 - - - - 1 2 - - - 5 - - - 4 - 2 - 1 - - - - - - -",
        "- - 4 5 - 4 - 2 - - - - - - - - - - 4 5 - 6 - 4 - - 2 - - - - -",
        "6 - - - 4 - - - - - 2 - - - - - 5 - - - 4 - 2 - - - - - - - - -",
    };
    private static final String[] KICKS = {"x......x..x.....", "x.....x...x.....", "x.........x..x..", "x..x......x.....", "x......x.x......", "x.........x....."};
    private final int[][] song = new int[6][];
    private int tune = -1, bar, step;
    private double wait = 0.4;
    private float wild = 9;
    private int odd = 7;

    public Sound() {
        for (int p = 0; p < 6; p++) {
            String[] t = SONG[p].split(" ");
            song[p] = new int[t.length];
            for (int i = 0; i < t.length; i++) song[p][i] = t[i].equals("-") ? -1 : Integer.parseInt(t[i]);
        }
    }

    private float roll() { odd = odd * 1103515245 + 12345; return (odd >>> 8 & 0xffff) / 65536f; }

    private int[] chord(int p) { return CHORD[p][bar / 4 % 4 == 2 ? 4 + bar % 4 : bar % 4]; }

    /** A step of the place's scale; on the beat it moves to the nearest note of the chord. */
    private int pitch(int p, int s, int[] on) {
        int m = KEY[p] + SCALE[s % 7] + 12 * (s / 7), best = m, far = 99;
        if (on == null) return m;
        for (int i = 1; i < on.length; i++) for (int o = 0; o <= 36; o += 12) {
            int q = Math.abs(on[i] + o - m);
            if (q < far) { far = q; best = on[i] + o; }
        }
        return best;
    }

    private void beat() {
        int p = place;
        if (p != tune) { tune = p; bar = step = 0; }
        boolean f = fight;
        float h = heat, soft = (0.56f + 0.06f * roll()) * duck;
        int[] c = chord(p);
        // Soft keys: the chord on the one, and an echo of its top late in the bar.
        if (step == 0) for (int i = 1; i < 5; i++) tone(KEYS, c[i], 0.17f * soft, -0.3f + 0.15f * i, 2.1f);
        if (step == 10 && bar % 2 == 1) for (int i = 2; i < 5; i++) tone(KEYS, c[i], 0.09f * soft, -0.3f + 0.15f * i, 0.7f);
        if (step == 0) tone(BASS, c[0], 0.34f * soft, 0, 0.75f);
        if (step == 10) tone(BASS, c[0], 0.24f * soft, 0, 0.4f);
        if (step == 14 && bar % 4 == 3) tone(BASS, c[0] + 7 > 50 ? c[0] - 5 : c[0] + 7, 0.2f * soft, 0, 0.25f);
        // The song rests while the other chords pass, and comes back a third higher at the end.
        int round = bar / 4 % 4, s = step % 2 == 0 && round != 2 ? song[p][bar % 4 * 8 + step / 2] : -1;
        if (s >= 0) tone(LEAD[p], pitch(p, s + (round == 3 ? 2 : 0), step % 4 == 0 ? c : null), (step == 0 ? 0.25f : 0.21f) * (LEAD[p] == VIBES ? 0.7f : 1) * soft, 0.25f, 1.4f);
        // Drums only in the match, softly; the harder the lines saw, the busier.
        if (f) {
            if (KICKS[p].charAt(step) == 'x') voice(KICK, 0.5f * soft, 1, 0, 9, 0.03f);
            if (step == 4 || step == 12) { voice(BRUSH, 0.26f * soft, 1, 0.1f, 9, 0.15f); voice(RIM, 0.13f * soft, 1, 0.15f, 9, 0.2f); }
            if (step % 2 == 0) voice(HAT, (step % 4 == 2 ? 0.12f : 0.07f) * soft, 1 + 0.04 * roll(), -0.25f, 9, 0.02f);
            else if (h > 0.35f) voice(SHAKE, (0.05f + 0.07f * h) * soft, 1.05 + 0.05 * roll(), 0.35f, 9, 0);
        } else if (step == 4 || step == 12) voice(RIM, 0.07f * soft, 1, 0.15f, 9, 0.35f);
        if (++step >= 16) { step = 0; bar++; }
    }

    /** One of the place's own voices, once in a while. */
    private void wild(float dt) {
        wild -= dt;
        if (wild > 0 || fight) return;
        wild = 14 + 16 * roll();
        int[] who = {0, 1, 0, 3, 2, 4};
        voice(WILD + who[place], 0.10f, 0.95 + 0.1 * roll(), roll() - 0.5f, 9, 0.5f);
    }

    private final int[] tuneAt = new int[24], tuneWhat = new int[24], tuneMidi = new int[24];
    private int tunes;

    private void later(float secs, int what, int midi) {
        if (tunes == tuneAt.length) return;
        tuneAt[tunes] = (int) (secs * RATE);
        tuneWhat[tunes] = what;
        tuneMidi[tunes++] = midi;
    }

    private float duck = 1;

    private void answer(int what, float loud, float pitch, float pan) {
        if (what < LEVEL.length) { voice(what, loud * LEVEL[what], pitch, pan, 9, what == SNAP || what == STRAND ? 0.35f : 0.12f); return; }
        int p = place;
        if (what == LOSE) {
            duck = 0.25f;
            int[] d = {4, 2, 1, 0};
            for (int i = 0; i < 4; i++) later(0.35f + i * 0.19f, KEYS, pitch(p, d[i], null) - 12);
            return;
        }
        duck = 0.3f;
        int[] u = what == WON ? new int[]{0, 2, 4, 7, 9, 11, 14} : new int[]{0, 2, 4, 7};
        for (int i = 0; i < u.length; i++) { later(0.3f + i * 0.085f, LEAD[p], pitch(p, u[i], null)); if (i % 2 == 0) later(0.3f + i * 0.085f, KICK, 0); }
        if (what == WON) {
            for (int i = 0; i < 3; i++) later(1.0f + i * 0.02f, KEYS, pitch(p, new int[]{0, 2, 4}[i], null));
            later(0.95f, CLAP, 0); later(1.15f, CLAP, 0); later(1.25f, CLAP, 0); later(1.45f, CLAP, 0);
            voice(CHEER, 0.30f, 1.12, 0, 9, 0.2f);
        }
    }

    // ---- Mixing ----------------------------------------------------------------------------------------------------------------------------

    private static final int ROOM = 1 << 15;
    private final float[] roomL = new float[ROOM], roomR = new float[ROOM];
    private int at;
    private float gain, dampL, dampR;

    /** Fills n frames of left and right. */
    public void render(short[] out, int n) {
        while (heard != asked) {
            int i = heard & ASK - 1;
            if (on) answer(askWhat[i], askLoud[i], askPitch[i], askPan[i]);
            heard++;
        }
        boolean playing = music && !otherMusic && data.length > 0;
        if (playing) {
            wait -= n / (double) RATE;
            if (wait <= 0) { wait += SIXTEENTH[place] * (fight ? 1 : 1.08) * (step % 2 == 0 ? 1.14 : 0.86); beat(); }
        }
        if (on && data.length > 0) wild(n / (float) RATE);
        duck = Math.min(1, duck + n / (float) RATE * 0.45f);
        for (int i = 0; i < tunes; i++) {
            tuneAt[i] -= n;
            if (tuneAt[i] > 0) continue;
            if (tuneMidi[i] > 0) tone(tuneWhat[i], tuneMidi[i], tuneWhat[i] == VIBES ? 0.15f : 0.34f, 0, 1.6f); else voice(tuneWhat[i], 0.42f, 1, 0, 9, 0.2f);
            tunes--;
            tuneAt[i] = tuneAt[tunes]; tuneWhat[i] = tuneWhat[tunes]; tuneMidi[i] = tuneMidi[tunes];
            i--;
        }
        float to = awake ? 1 : 0;
        for (int f = 0; f < n; f++) {
            float l = 0, r = 0, el = 0, er = 0;
            for (int v = 0; v < VOICES; v++) {
                short[] d = vData[v];
                if (d == null) continue;
                int i = (int) vAt[v];
                if (i + 1 >= d.length || vNow[v] <= 0) { vData[v] = null; continue; }
                float x = (float) (vAt[v] - i), s = (d[i] + (d[i + 1] - d[i]) * x) * vNow[v];
                if (--vLeft[v] < 0) vNow[v] -= vOut[v];
                vAt[v] += vStep[v];
                float a = s * vL[v], b = s * vR[v];
                l += a; r += b;
                el += a * vEcho[v]; er += b * vEcho[v];
            }
            // A small courtyard: four walls at different distances, each a little darker.
            int m = ROOM - 1;
            float wl = roomL[at - 2311 & m] * 0.36f + roomR[at - 4793 & m] * 0.32f, wr = roomR[at - 2917 & m] * 0.36f + roomL[at - 5591 & m] * 0.32f;
            dampL += (wl - dampL) * 0.35f;
            dampR += (wr - dampR) * 0.35f;
            roomL[at] = el + dampL;
            roomR[at] = er + dampR;
            at = at + 1 & m;
            gain += (to - gain) * 0.0008f;
            l = (l + dampL * 1.2f) * gain * 0.95f;
            r = (r + dampR * 1.2f) * gain * 0.95f;
            out[f * 2] = (short) (soft(l) * 32000);
            out[f * 2 + 1] = (short) (soft(r) * 32000);
        }
    }

    /** Loud moments are rounded off, not cut off. */
    private static float soft(float x) {
        float a = Math.abs(x);
        return a < 0.6f ? x : Math.signum(x) * (0.6f + 0.4f * (1 - (float) Math.exp(-(a - 0.6f) / 0.4f)));
    }
}
