package dig.audio;

/**
 * All sound. Sand, water, glass and instruments are recordings (assets/sound-credits.txt); the tunes were written for the game and are
 * played on them while it runs: with a beat among the shelves, thinned out to a few slow notes while a bottle is dug.
 * render is called from the sound thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int TAP = 0, SCRAPE = 1, BUMP = 2, POUR = 3, SIP = 4, BLOOM = 5, HISS = 6, CRACK = 7, YELP = 8, CORK = 9, TURN = 10, BACK = 11, AGAIN = 12, PRIZE = 13, NO = 14, OPEN = 15, GLASS = 16, LEAF = 17, SPLASH = 18, SPONGE = 19;
    private static final int GRAIN = 20, STREAM = 24, PLINK = 28, KEYS = 29, GUITAR = 30, VIBES = 31, KALIMBA = 32, PAN = 33, MARIMBA = 34, BASS = 35, KICK = 36, BRUSH = 37, RIM = 38, HAT = 39, SHAKE = 40, SNAP = 41;
    private static final float[] LEVEL = {0.5f, 0.3f, 0.55f, 0.42f, 0.45f, 0.55f, 0.30f, 0.45f, 0.32f, 0.7f, 0.5f, 0.45f, 0.45f, 0.5f, 0.4f, 0.4f, 0.4f, 0.45f, 0.45f, 0.4f};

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

    // ---- What the game asks for: a ring between the two threads --------------------------------------------------------------------

    private static final int ASK = 64;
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

    /** The five tunes come back in other keys. */
    private static final int[] KEYED = {0, -3, 2, -5};
    private volatile int key;
    private volatile int place;
    private volatile boolean dig;
    private volatile float water, rub;

    /** Which shelf's tune, and whether a bottle is being dug. */
    public void place(int place, boolean dig) { this.place = place % 5; key = KEYED[place / 5 % KEYED.length]; this.dig = dig; }
    /** How strongly water runs and sand is rubbed just now, 0 to 1. */
    public void flow(float water, float rub) { this.water = water; this.rub = rub; }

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
        if (s < note.length) voice(s, loud, Math.pow(2, (midi + key - note[s]) / 12.0), pan, hold, 0.34f);
    }

    // ---- The tunes -------------------------------------------------------------------------------------------------------------------------

    private static final float[] SIXTEENTH = {0.168f, 0.176f, 0.162f, 0.182f, 0.171f};
    private static final int[] KEY = {75, 69, 67, 73, 74}, LEAD = {PAN, KALIMBA, MARIMBA, VIBES, GUITAR}, SCALE = {0, 2, 4, 5, 7, 9, 11};
    /** Eight chords: the bass and four notes. */
    private static final int[][][] CHORD = {
        {{44, 60, 63, 67, 70}, {43, 58, 62, 65, 70}, {36, 58, 62, 63, 67}, {46, 56, 60, 63, 65}, {44, 60, 63, 67, 70}, {46, 58, 62, 65, 68}, {36, 58, 62, 63, 67}, {43, 58, 62, 65, 67}},
        {{38, 57, 61, 64, 66}, {40, 56, 59, 61, 64}, {42, 57, 61, 64, 68}, {37, 56, 59, 64, 68}, {47, 57, 61, 62, 66}, {37, 56, 59, 64, 68}, {38, 57, 61, 64, 66}, {40, 57, 59, 62, 66}},
        {{36, 59, 62, 64, 67}, {47, 57, 62, 66, 69}, {40, 59, 62, 66, 67}, {45, 59, 60, 64, 67}, {36, 59, 62, 64, 67}, {38, 57, 60, 64, 66}, {40, 59, 62, 66, 67}, {43, 57, 59, 62, 66}},
        {{46, 56, 60, 61, 65}, {42, 58, 61, 65, 68}, {37, 56, 60, 63, 65}, {44, 56, 61, 63, 65}, {39, 58, 61, 65, 66}, {42, 58, 61, 65, 68}, {46, 56, 60, 61, 65}, {44, 56, 61, 63, 65}},
        {{40, 59, 62, 66, 67}, {45, 59, 62, 64, 67}, {38, 57, 61, 64, 66}, {47, 57, 61, 62, 66}, {43, 57, 59, 62, 66}, {42, 57, 61, 64, 69}, {40, 59, 62, 66, 67}, {45, 59, 62, 64, 67}},
    };
    /** Four bars of sixteen steps, a step of the scale for each, . for none. */
    private static final String[] SONG = {
        "4..2..4...7...6. ....4..2........ 5..4..2...1...2. ................",
        "..0.2.4..5..4... 2.......1.2..... ..0.2.4..7..6... 4...............",
        "7..6..4.....2... 4..2..1......... 2..4..5.....4... 6...4...2.......",
        "4.....2..4...... 5.....4..2...... 1.....2..4...... 2...............",
        "2..4..6..4..7... ......6...4..... 2..4..5..4..2... ......1...0.....",
    };
    private static final String[] KICKS = {"x.....x...x.....", "x..x......x..x..", "x.......x.x.....", "x.........x.....", "x..x..x...x....."};
    private final int[][] song = new int[5][64];
    private int tune = -1, bar, step;
    private boolean dug;
    private double wait = 0.4;
    private int odd = 7;

    public Sound() {
        for (int p = 0; p < 5; p++) {
            String t = SONG[p].replace(" ", "");
            for (int i = 0; i < 64; i++) song[p][i] = t.charAt(i) == '.' ? -1 : t.charAt(i) - '0';
        }
    }

    private float roll() { odd = odd * 1103515245 + 12345; return (odd >>> 8 & 0xffff) / 65536f; }

    /** A step of the tune's scale; on the beat it moves to the nearest note of the chord. */
    private int pitch(int p, int s, int[] on) {
        int m = KEY[p] + SCALE[s % 7] + 12 * (s / 7), best = m, far = 99;
        if (on == null) return m;
        for (int i = 1; i < on.length; i++) for (int o = 0; o <= 36; o += 12) {
            int q = Math.abs(on[i] + o - m);
            if (q < far) { far = q; best = on[i] + o; }
        }
        return best;
    }

    private float duck = 1;

    private void beat() {
        int p = place;
        boolean quiet = dig;
        if (p != tune || quiet != dug) { tune = p; dug = quiet; bar = step = 0; }
        int round = bar / 4 % 4;
        int[] c = CHORD[p][round == 2 ? 4 + bar % 4 : bar % 4];
        if (quiet) still(p, c); else full(p, c, round);
        if (++step >= 16) { step = 0; bar++; }
    }

    /** Among the shelves: everybody plays. */
    private void full(int p, int[] c, int round) {
        float soft = (0.60f + 0.05f * roll()) * duck;
        if (step == 0 || step == 6 && bar % 2 == 1) for (int i = 1; i < 5; i++) tone(KEYS, c[i], (step == 0 ? 0.17f : 0.11f) * soft, -0.3f + 0.15f * i, step == 0 ? 2.0f : 0.8f);
        if (step == 0) tone(BASS, c[0], 0.36f * soft, 0, 0.7f);
        if (step == 7) tone(BASS, c[0] + 12 > 52 ? c[0] : c[0] + 12, 0.20f * soft, 0, 0.18f);
        if (step == 10) tone(BASS, c[0], 0.28f * soft, 0, 0.45f);
        int s = round == 2 ? -1 : song[p][bar % 4 * 16 + step];
        if (s >= 0) tone(LEAD[p], pitch(p, s + (round == 3 ? 2 : 0), step % 4 == 0 ? c : null), 0.23f * soft * (LEAD[p] == VIBES ? 0.7f : 1), 0.25f, 1.3f);
        // While the tune rests, a broken chord runs instead.
        if (round == 2 && step % 3 == 0) tone(MARIMBA, c[1 + step / 3 % 4] + 12, 0.10f * soft, -0.4f + 0.05f * step, 0.5f);
        if (bar < 1) return;
        if (KICKS[p].charAt(step) == 'x') voice(KICK, 0.55f * soft, 1, 0, 9, 0.03f);
        if (step == 4 || step == 12) { voice(p % 2 == 0 ? SNAP : RIM, 0.17f * soft, 1, 0.12f, 9, 0.28f); voice(BRUSH, 0.16f * soft, 1, 0.1f, 9, 0.15f); }
        if (step % 2 == 0) voice(HAT, (step % 4 == 2 ? 0.11f : 0.05f) * soft, 1 + 0.04 * roll(), -0.25f, 9, 0.02f);
        else if (round > 0) voice(SHAKE, (0.035f + 0.03f * roll()) * soft, 1.05 + 0.05 * roll(), 0.35f, 9, 0);
    }

    /** While a bottle is dug: long chords, a note here and there, and whole lines of nothing. */
    private void still(int p, int[] c) {
        float soft = 0.42f * duck;
        int turn = bar % 12;
        if (turn >= 8) return;
        if (step == 0) { for (int i = 1; i < 5; i++) tone(KEYS, c[i], 0.15f * soft, -0.3f + 0.15f * i, 3.0f); tone(BASS, c[0], 0.26f * soft, 0, 1.0f); }
        int s = song[p][bar % 4 * 16 + step];
        if (s >= 0 && step % 4 == 0 && roll() < 0.75f) tone(LEAD[p], pitch(p, s, c), 0.20f * soft * (LEAD[p] == VIBES ? 0.7f : 1), roll() - 0.5f, 2.0f);
    }

    private void answer(int what, float loud, float pitch, float pan) {
        if (what == BLOOM) duck = Math.min(duck, 0.5f);
        if (what == PRIZE) duck = 0.2f;
        voice(what, loud * LEVEL[what], pitch, pan, 9, what == BLOOM || what == PRIZE || what == LEAF || what == SIP ? 0.4f : 0.10f);
    }

    private float grainWait, streamWait, plinkWait;
    private int turn;

    /** Sand and water: many short pieces, never the same twice running. */
    private void ground(float dt) {
        float r = rub, w = water;
        if ((grainWait -= dt) <= 0 && r > 0.03f) {
            grainWait = 0.050f + 0.03f * roll();
            voice(GRAIN + (turn++ * 3 + (int) (roll() * 2)) % 4, 0.05f + 0.16f * r, 0.85 + 0.4 * roll(), roll() * 0.4f - 0.2f, 9, 0.03f);
        }
        if ((streamWait -= dt) <= 0 && w > 0.05f) {
            streamWait = 0.27f + 0.08f * roll();
            voice(STREAM + turn++ % 4, 0.04f + 0.13f * w, 0.9 + 0.25 * roll(), roll() * 0.6f - 0.3f, 9, 0.12f);
        }
        if ((plinkWait -= dt) <= 0 && w > 0.05f) {
            plinkWait = 0.06f + 0.22f * roll();
            voice(PLINK, 0.07f + 0.08f * roll(), 0.8 + 0.7 * roll(), roll() - 0.5f, 9, 0.3f);
        }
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
            if (on) answer(askWhat[i], askLoud[i], askPitch[i], askPan[i]);
            heard++;
        }
        if (music && !otherMusic && data.length > 0) {
            wait -= n / (double) RATE;
            if (wait <= 0) { wait += SIXTEENTH[place] * (dig ? 1.16 : 1) * (step % 2 == 0 ? 1.10 : 0.90); beat(); }
        }
        if (on && data.length > 0) ground(n / (float) RATE);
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
