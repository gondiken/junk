package tub.audio;

/**
 * All sound. Everything but the organ is a recording (assets/sound-credits.txt); the tunes were written for the game and are played on
 * the recordings while it runs. Mr. Bell's waltz on the title grows by one note with every solved night.
 * render is called from the sound thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    private static final String[] NAMES = {"tap", "snore", "up", "step", "bare", "stair", "no", "chime", "find", "night", "puff", "lamp", "board", "picture", "clock", "plant", "tin", "cat", "bird", "lantern", "wrong", "solved", "fail", "page", "dog", "drip"};
    private static final float[] LEVEL = {0.45f, 0.22f, 0.4f, 0.34f, 0.4f, 0.34f, 0.4f, 0.4f, 0.42f, 0.5f, 0.45f, 0.5f, 0.6f, 0.45f, 0.45f, 0.4f, 0.5f, 0.34f, 0.32f, 0.42f, 0.4f, 0.5f, 0.45f, 0.4f, 0.3f, 0.3f};
    private static final int DRIP = 25, FELT = 26, KEYS = 27, VIBES = 28, CELESTA = 29, PIZZ = 30, BASS = 31, GUITAR = 32, MARIMBA = 33, ORGAN = 34, KICK = 35, BRUSH = 36, RIM = 37, HAT = 38, SHAKE = 39, SNAP = 40;

    public volatile boolean on = true, music = true;
    /** Another app is playing: its music goes first. */
    public volatile boolean otherMusic;
    public volatile boolean awake = true;
    /** How many nights are solved: so many notes of the waltz are known. */
    public volatile int notes;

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

    // ---- What the game asks for: a ring between the two threads --------------------------------------------------------------------

    private static final int ASK = 64;
    private final int[] askWhat = new int[ASK];
    private final float[] askLoud = new float[ASK], askPitch = new float[ASK], askPan = new float[ASK];
    private volatile int asked, heard;

    public void play(String name, float loud, float pan, float pitch) {
        int i = asked, what = -1; for (int k = 0; k < NAMES.length; k++) if (NAMES[k].equals(name)) what = k;
        if (what < 0) throw new IllegalArgumentException("No sound " + name);
        if (i - heard >= ASK) return;
        askWhat[i & ASK - 1] = what; askLoud[i & ASK - 1] = loud; askPitch[i & ASK - 1] = pitch; askPan[i & ASK - 1] = Math.max(-1, Math.min(1, pan)) * 0.7f;
        asked = i + 1;
    }

    /** Which music: the waltz of the title, quiet chords by day, tiptoe at night, a story page, or the organ. */
    public static final int TITLE = 0, DAY = 1, NIGHT = 2, STORY = 3, PLAYS = 4, LISTS = 5, FRESH = 6;
    private volatile int mood, tuneOf;
    private volatile boolean rain;
    private float drip = 1;
    /** Each night has its own tunes, so neighbouring nights do not sound the same. */
    public void mood(int m) { mood = m; }
    public void night(int number, boolean rain) { tuneOf = number; this.rain = rain; }

    // ---- Voices ------------------------------------------------------------------------------------------------------------------------

    private static final int VOICES = 40;
    private final short[][] vData = new short[VOICES][];
    private final double[] vAt = new double[VOICES], vStep = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES], vEcho = new float[VOICES], vNow = new float[VOICES], vOut = new float[VOICES];
    private final int[] vLeft = new int[VOICES];

    private void voice(int s, float loud, double pitch, float pan, float hold, float echo) {
        if (s >= data.length) return;
        int free = -1;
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
        if (s < note.length) voice(s, loud, Math.pow(2, (midi - note[s]) / 12.0), pan, hold, 0.34f);
    }

    // ---- The tunes -------------------------------------------------------------------------------------------------------------------------

    /** Mr. Bell's waltz: 43 notes, one for every night, as pairs of note and beats. */
    public static final int[] WALTZ = {72, 1, 69, 1, 65, 1, 67, 2, 69, 1, 70, 1, 67, 1, 62, 1, 64, 2, 60, 1, 65, 1, 69, 1, 72, 1, 74, 1, 76, 1, 72, 1, 69, 1, 67, 1, 69, 1, 67, 2, 72, 1,
        72, 1, 69, 1, 65, 1, 76, 1, 77, 1, 74, 1, 74, 1, 70, 1, 67, 1, 72, 1, 70, 1, 69, 1, 74, 1, 72, 1, 70, 1, 69, 1, 67, 1, 65, 1, 67, 1, 69, 1, 64, 1, 65, 3};
    private static final int[][] UNDER = {{41, 57, 60, 65}, {43, 58, 62, 65}, {43, 58, 62, 67}, {36, 58, 60, 64}, {41, 57, 60, 65}, {46, 58, 62, 65}, {38, 57, 60, 65}, {36, 58, 60, 64},
        {41, 57, 60, 65}, {38, 57, 62, 65}, {43, 58, 62, 67}, {45, 57, 60, 65}, {46, 58, 62, 65}, {38, 57, 62, 65}, {36, 58, 60, 64}, {41, 57, 60, 65}};
    /** Four bars of chords for each of the other tunes: the bass and four notes. */
    private static final int[][][] CHORD = {
        {{45, 60, 64, 67, 71}, {38, 60, 64, 65, 69}, {43, 59, 62, 65, 69}, {40, 59, 62, 64, 68}},
        {{38, 57, 60, 65, 69}, {46, 57, 62, 65, 69}, {43, 58, 62, 65, 69}, {45, 55, 61, 64, 70}},
        {{40, 59, 62, 67, 71}, {45, 60, 64, 67, 71}, {42, 57, 60, 64, 69}, {47, 57, 63, 66, 69}},
        {{36, 58, 62, 63, 67}, {44, 60, 63, 67, 70}, {41, 60, 63, 67, 68}, {43, 59, 62, 65, 68}},
        {{43, 58, 62, 65, 69}, {48, 58, 62, 64, 69}, {41, 57, 60, 64, 67}, {46, 57, 62, 65, 69}},
    };
    /** Tiptoe figures over sixteen steps: which note of the chord is plucked, 0 is the bass, . is silence. */
    private static final String[] TIPTOE = {"0..1..2.0...3.2.", "0.2...1.0..3..4.", "0...1.2...0.4.3.", "0..2..0.1...3...", "0.1.2.3...0...2."};
    private static final String[] TUNE = {"4...3.2.........", "..3...4...3.1...", "4.......2..3....", "....4.3.2.......", "2..3..4.....3..."};
    private int was = -1, bar, step, at_, tick, left;
    private double wait = 0.4;
    private int odd = 7;
    private float duck = 1;
    private float roll() { odd = odd * 1103515245 + 12345; return (odd >>> 8 & 0xffff) / 65536f; }

    /** The end of the waltz as far as it is known, with one more note; then the day's music goes on. */
    public void newNote(int known) { fresh = known; mood = FRESH; }
    private volatile int fresh;
    private double latest() {
        int from = Math.max(0, fresh - 6), i = from + tick++;
        if (i >= fresh) { mood = DAY; return 1.6; }
        boolean end = i == fresh - 1; int n = WALTZ[i * 2]; tone(FELT, n, end ? 0.34f : 0.2f, 0, 2.2f); if (end) { tone(CELESTA, n + 12, 0.26f, 0.2f, 2.2f); tone(KEYS, n - 12, 0.14f, -0.2f, 2.2f); }
        return WALTZ[i * 2 + 1] * 0.36;
    }

    /** Plays one step and says how long it lasts. */
    private double beat() {
        int m = mood; if (m != was) { was = m; bar = step = at_ = tick = left = 0; }
        if (m == FRESH) return latest();
        int t = (tuneOf * 2 + (m == NIGHT ? 1 : 0) + (m == LISTS ? 3 : 0)) % 5; double s;
        if (m == TITLE || m == PLAYS) return waltz(m == PLAYS);
        int[] c = CHORD[t][bar % 4]; if (m == NIGHT) tiptoe(t, c); else if (m == DAY) still(t, c); else lists(t, c, m == STORY);
        s = m == NIGHT ? 0.150 : m == DAY ? 0.21 : m == STORY ? 0.20 : 0.165; s *= step % 2 == 0 ? 1.12 : 0.88;
        if (++step >= 16) { step = 0; bar++; } return s;
    }
    /** One beat of the waltz. What is known of the tune is played; where it stops, only the band goes on. */
    private double waltz(boolean whole) {
        int b = tick / 3 % 16, q = tick % 3, know = whole ? 99 : notes; int[] c = UNDER[b]; float v = 0.8f + 0.1f * roll();
        if (tick % 48 == 0) { at_ = 0; left = 0; }
        if (left == 0 && at_ * 2 < WALTZ.length) {
            int n = WALTZ[at_ * 2]; left = WALTZ[at_ * 2 + 1];
            if (at_ < know) { if (whole) { tone(ORGAN, n, 0.17f * v, 0.05f, left * 0.42f); tone(ORGAN, n - 12, 0.08f * v, -0.1f, left * 0.42f); } else { tone(CELESTA, n + 12, 0.20f * v, 0.2f, 1.6f); tone(FELT, n, 0.20f * v, 0.1f, 1.8f); } }
            at_++;
        }
        left--; int round = tick / 48;
        if (whole) { if (q == 0) { tone(ORGAN, c[0], 0.15f, 0, 1.2f); for (int i = 1; i < 4; i++) tone(ORGAN, c[i], 0.05f, -0.3f + 0.2f * i, 1.25f); if (round > 0) tone(VIBES, c[1 + b % 3] + 12, 0.12f, 0.4f, 2); } }
        else {
            if (q == 0) tone(BASS, c[0], 0.34f * v, 0, 0.8f); else for (int i = 1; i < 4; i++) tone(KEYS, c[i], (q == 1 ? 0.085f : 0.06f) * v, -0.3f + 0.12f * i, 0.45f);
            if (round % 2 == 1 && q != 0 && b % 2 == 1) tone(GUITAR, c[q] + 12, 0.10f * v, -0.45f, 1.2f);
            if (round > 0 || b >= 8) { if (q == 0) voice(KICK, 0.30f * v, 1, 0, 9, 0.03f); else voice(BRUSH, (q == 1 ? 0.13f : 0.08f) * v, 1, 0.15f, 9, 0.2f); }
            if (round > 0 && roll() < 0.8f) voice(HAT, 0.05f * v, 1 + 0.04 * roll(), -0.3f, 9, 0.02f);
        }
        tick++; return whole ? 0.46 : q == 0 ? 0.43 : 0.41;
    }
    /** In the morning: a chord, a note, and then silence to think in. */
    private void still(int t, int[] c) {
        if (bar % 10 >= 6) return; float v = 0.45f * duck;
        if (step == 0) { for (int i = 1; i < 5; i++) tone(KEYS, c[i], 0.15f * v, -0.3f + 0.15f * i, 3); if (bar % 2 == 0) tone(BASS, c[0], 0.3f * v, 0, 1.2f); }
        char k = TUNE[t].charAt(step); if (k != '.' && roll() < 0.7f) tone(tuneOf % 2 == 0 ? VIBES : FELT, c[k - '0'] + 12, 0.17f * v, roll() - 0.5f, 2.2f);
    }
    /** While somebody creeps through the house. */
    private void tiptoe(int t, int[] c) {
        float v = duck * (0.85f + 0.15f * roll()); char k = TIPTOE[t].charAt(step);
        if (k == '0') tone(BASS, c[0], 0.36f * v, 0, 0.28f); else if (k != '.') tone(PIZZ, c[k - '0'], 0.26f * v, 0.25f, 0.4f);
        k = TUNE[(t + 2) % 5].charAt(step); if (bar % 4 >= 2 && k != '.') tone(MARIMBA, c[k - '0'] + 12, 0.13f * v, -0.35f, 0.5f);
        if (step == 4 || step == 12) voice(SNAP, 0.10f * v, 1, 0.1f, 9, 0.3f); if (step % 4 == 2) voice(BRUSH, 0.07f * v, 1.1, -0.1f, 9, 0.1f); if (step % 2 == 0) voice(HAT, 0.035f * v, 1 + 0.05 * roll(), -0.3f, 9, 0.02f);
        if (step == 10 && bar % 2 == 1) voice(RIM, 0.09f * v, 1, 0.3f, 9, 0.3f);
    }
    /** Among the lists, and softer under the story. */
    private void lists(int t, int[] c, boolean story) {
        float v = duck * (story ? 0.65f : 0.8f) * (0.9f + 0.1f * roll()); int r = bar / 4 % 3;
        if (step == 0 || step == 6 && bar % 2 == 1) for (int i = 1; i < 5; i++) tone(story ? FELT : KEYS, c[i], (step == 0 ? 0.14f : 0.08f) * v, -0.3f + 0.15f * i, 1.9f);
        if (step == 0 || step == 10) tone(BASS, c[0], 0.32f * v, 0, step == 0 ? 0.8f : 0.4f);
        char k = TUNE[(t + r) % 5].charAt(step); if (k != '.') tone(story ? GUITAR : VIBES, c[k - '0'] + (r == 1 ? 12 : 0), 0.18f * v, 0.25f, 1.6f);
        if (story || bar < 2) return;
        if (step == 0 || step == 7) voice(KICK, 0.4f * v, 1, 0, 9, 0.03f); if (step == 4 || step == 12) voice(BRUSH, 0.17f * v, 1, 0.1f, 9, 0.2f); if (step % 2 == 0) voice(HAT, (step % 4 == 2 ? 0.08f : 0.04f) * v, 1 + 0.04 * roll(), -0.25f, 9, 0.02f); if (step % 4 == 3) voice(SHAKE, 0.04f * v, 1, 0.35f, 9, 0);
    }

    // ---- Mixing --------------------------------------------------------------------------------------------------------------------------------

    private static final int ROOM = 1 << 15;
    private final float[] roomL = new float[ROOM], roomR = new float[ROOM];
    private int at;
    private float gain, dampL, dampR;

    /** Fills n frames of left and right. */
    public void render(short[] out, int n) {
        while (heard != asked) {
            int i = heard & ASK - 1;
            if (on) voice(askWhat[i], askLoud[i] * LEVEL[askWhat[i]], askPitch[i], askPan[i], 9, 0.16f);
            heard++;
        }
        if (music && !otherMusic && data.length > 0) {
            wait -= n / (double) RATE;
            if (wait <= 0) wait += beat();
        }
        if (on && rain && data.length > 0 && (drip -= n / (float) RATE) <= 0) { drip = 0.5f + 2.2f * roll(); voice(DRIP, 0.05f + 0.06f * roll(), 0.7 + 0.6 * roll(), roll() * 1.6f - 0.8f, 9, 0.5f); }
        duck = Math.min(1, duck + n / (float) RATE * 0.35f);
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
            // A small bright room.
            int m = ROOM - 1;
            float wl = roomL[at - 1871 & m] * 0.34f + roomR[at - 3907 & m] * 0.33f, wr = roomR[at - 2389 & m] * 0.34f + roomL[at - 4603 & m] * 0.33f;
            dampL += (wl - dampL) * 0.42f;
            dampR += (wr - dampR) * 0.42f;
            roomL[at] = el + dampL;
            roomR[at] = er + dampR;
            at = at + 1 & m;
            gain += (to - gain) * 0.0008f;
            l = (l + dampL * 1.2f) * gain * 1.05f;
            r = (r + dampR * 1.2f) * gain * 1.05f;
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
