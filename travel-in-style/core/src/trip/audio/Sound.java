package trip.audio;

/**
 * All sound. Doors, paper and the like are recordings (assets/sound-credits.txt); the tunes were written for the game and are played while
 * it runs. Everybody on the bus adds an instrument and a line of their own, so each journey sounds like the people on it. People also
 * speak on their instrument.
 * render is called from the sound thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int TAP = 0, PAPER = 1, HORN = 2, PUNCH = 3, SIT = 4, PICK = 5, NO = 6, HELP = 7, WASH = 8, RUB = 9, CRANK = 10, ENGINE = 11, ROPE = 12, CHALK = 13, STAMP = 14, SNOW = 15, MEH = 16, BELL = 17, DOOR = 18, WAVE = 19, MATCH = 20, BUMP = 18, WHEE = 9;
    private static final int KEYS = 21, BASS = 22, GUITAR = 23, VIBES = 24, KALIMBA = 25, MARIMBA = 26, CELESTA = 27, MUTED = 28, CLARINET = 29, FLUTE = 30, BASSOON = 31, PIZZ = 32, HARP = 33, JAZZ = 34, GLOCK = 35, WOOD = 36, CELLO = 37, OBOE = 38, TUBA = 39, STEEL = 40, PIANO = 41, KICK = 42, BRUSH = 43, RIM = 44, HAT = 45, SHAKE = 46, SNAP = 47, DRIP = 48;
    private static final float[] LEVEL = {0.5f, 0.35f, 0.42f, 0.6f, 0.5f, 0.45f, 0.45f, 0.42f, 0.42f, 0.35f, 0.5f, 0.5f, 0.35f, 0.45f, 0.55f, 0.4f, 0.5f, 0.28f, 0.4f, 0.4f, 0.42f};

    /** Up in the air: 1 thins the music out until she lands. */
    public volatile float lift;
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

    private volatile int riders, land, busy = 3;
    private volatile int key;

    /** Who is on board (a bit each), where the bus is, and how lively it is: 0 thinking, 1 driving, 2 the last dance, 3 the first page, 4 in the dark. */
    public void band(int riders, int land, int busy) { this.riders = riders; this.land = land; this.busy = busy; }

    private int spoken;
    /** One syllable of somebody's voice, on their own instrument. */
    public void say(int who, int syllable) {
        int[] v = VOICE[who < VOICE.length ? who : 0];
        if (who == GOAT) { if (syllable % 6 == 0) play(MEH, 0.8f, 0.95f + 0.02f * (syllable % 5), 0); return; }
        // Five notes that fit every chord of the tune, going up and down as talk does.
        int[] step = {0, 2, 4, 2, 7, 4, 9, 7};
        spoken = spoken + 3 + syllable % 3;
        int n = v[1] + key + step[(spoken + who) & 7];
        while (n < v[1] - 4) n += 12;
        play(100 + v[0], 0.13f, (float) Math.pow(2, (n - note(v[0])) / 12.0), 0.1f);
    }
    /** Somebody plays or hums a note on their own instrument, in the key of the tune. */
    public void sing(int who, int midi) { if (who >= VOICE.length) return; int v = VOICE[who][0]; while (midi - note(v) > 9) midi -= 12; play(200 + v, 0.24f, (float) Math.pow(2, (midi + key - note(v)) / 12.0), 0.1f); }
    private int note(int i) { return i < note.length ? note[i] : 60; }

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

    private static final int GOAT = 13;
    /** Everybody's instrument, their lowest note, and two bars of theirs: a step of the chord for each sixteenth, . for none. Index as in story.txt. */
    private static final int[][] VOICE = {
        {BASSOON, 48}, {CLARINET, 60}, {GLOCK, 72}, {MUTED, 60}, {MARIMBA, 60}, {GUITAR, 60}, {PIZZ, 48}, {PIANO, 60}, {CELLO, 48}, {HARP, 60}, {FLUTE, 72}, {VIBES, 60}, {JAZZ, 55}, {TUBA, 43}, {WOOD, 72}, {BASS, 43}, {STEEL, 60},
        {MUTED, 55}, {FLUTE, 67}, {CELESTA, 72}, {PIANO, 67}, {TUBA, 43}, {CLARINET, 62}, {CELLO, 45}, {GLOCK, 72}, {JAZZ, 57}, {BASSOON, 45}, {OBOE, 64}, {VIBES, 65}};
    private static final String[] LINE = {
        "0.....2.........0.....1.........", "....4..3..2.........2..3..4.....", "4.....6.....5.......6.....4.....", "......3.4.......2.......3.2.....", "0.2.4.2.0.2.4.2.1.2.4.2.1.2.3.2.",
        "0..2..4..3..2..10..2..4..5..4..2", "0...2...0...2...1...2...1...2...", "..4...3...2.......4...5...3.....", "0...............2.......1.......", "....2.3.4...........4.3.2.......", "4.......5...6...4...............",
        "..3..4......5.....3..2......4...", "0..0..2.....0...0..0..3.....2...", "0.......0.......0.......0...0...", "..2...2...2...2...3...3...2...2.", "0.......0.......0.......0.......", "3..4..5.........5..4..3.........",
        "........3..2..3.........4..3..2.", "5...4...3...........3...4...5...", "4.5.6.5.4.......4.5.6.7.5.......", "2...4...3...5...2...4...3...6...", "0.....0...0.....0.....0...0.....", "..2.3.4.3.........4.3.2.3.......",
        "0.......2.......4...............", "..........6.7...........7.6.5...", "0.23..0.23......0.23..0.24......", "0...0...........1...1...........", "4.......3.......2.......3.......", "..5.......4.......3.......5....."};
    private static final float[] SIXTEENTH = {0.172f, 0.156f, 0.150f, 0.190f, 0.182f};
    private static final int[] KEY = {72, 74, 67, 69, 76}, SCALE = {0, 2, 4, 5, 7, 9, 11}, SCALE_MINOR = {0, 2, 3, 5, 7, 8, 10};
    /** Who plays the tune. */
    private static final int[] LEAD = {MUTED, GUITAR, VIBES, CLARINET, CELESTA};
    /** Eight chords: the bass and four notes. */
    private static final int[][][] CHORD = {
        {{36, 59, 62, 64, 67}, {45, 60, 62, 64, 67}, {41, 57, 60, 64, 67}, {43, 57, 60, 62, 64}, {40, 59, 62, 64, 67}, {45, 60, 64, 67, 71}, {38, 57, 60, 64, 65}, {43, 57, 59, 64, 65}},
        {{38, 57, 61, 64, 66}, {43, 57, 59, 62, 66}, {40, 59, 62, 66, 67}, {45, 59, 61, 64, 66}, {42, 57, 61, 64, 69}, {47, 57, 61, 62, 66}, {43, 59, 62, 66, 69}, {45, 57, 59, 62, 64}},
        {{43, 59, 62, 66, 69}, {40, 59, 62, 64, 67}, {36, 59, 62, 64, 67}, {38, 57, 60, 64, 66}, {47, 57, 62, 66, 69}, {40, 59, 62, 66, 67}, {45, 59, 60, 64, 67}, {38, 57, 60, 64, 67}},
        {{45, 60, 64, 67, 71}, {38, 60, 64, 65, 69}, {43, 59, 62, 65, 69}, {36, 59, 62, 64, 67}, {41, 57, 60, 64, 67}, {38, 57, 60, 64, 65}, {40, 59, 62, 64, 67}, {40, 56, 62, 65, 67}},
        {{40, 59, 62, 66, 67}, {36, 59, 62, 64, 67}, {43, 57, 59, 62, 66}, {38, 57, 61, 64, 66}, {45, 59, 60, 64, 67}, {40, 59, 62, 66, 67}, {36, 59, 62, 66, 67}, {47, 57, 62, 64, 66}},
    };
    /** Eight bars of sixteen steps, a step of the scale for each. The first is the slow one that they danced to on Fridays. */
    private static final String[] SONG = {
        "4...4...2....... 1...2...0....... 5...5...3....... 4..3..2.1....... 4...4...7....... 6...5...4....... 3...2...1..2.... 1...............",
        "..0.2.4..5..4... 2.......1.2..... ..0.2.4..7..6... 4............... 6..5..4.....2... 5..4..2......... 1..2..4.....5... 4...............",
        "4..2..4...5..... 4..2..1......... 2..4..7...6..4.. 5............... 7..6..4...6..... 4..2..4......... 2..1..2...4..... 1...............",
        "4.......2..3..4. 3.......0....... 2.......6..5..4. 2............... 5.......4..3..2. 3.......5....... 4..3..2.....1... 1...............",
        "4.....2..4...... 5.....4..2...... 6.....5..4...... 1............... 2.....4..6...... 4.....2......... 5...4...2....... 1...............",
    };
    /** village mill lake houses town forest hut snow gorge tunnel lemon harbour sea */
    private static final int[] TUNE = {0, 1, 1, 2, 3, 3, 4, 4, 2, 4, 1, 2, 0}, SHIFT = {0, 0, 3, 0, 0, -2, 0, 2, -3, 0, -2, 2, 2};
    private static final String[] KICKS = {"x.....x...x.....", "x..x......x..x..", "x..x..x...x.....", "x.........x.....", "x.......x.x....."};
    private final int[][] song = new int[5][128];
    private int tune = -1, bar, step, was;
    private double wait = 0.4;
    private int odd = 7;

    public Sound() {
        for (int p = 0; p < 5; p++) { String t = SONG[p].replace(" ", ""); for (int i = 0; i < 128; i++) song[p][i] = t.charAt(i) == '.' ? -1 : t.charAt(i) - '0'; }
    }

    private float roll() { odd = odd * 1103515245 + 12345; return (odd >>> 8 & 0xffff) / 65536f; }

    /** A step of the tune's scale; on the beat it moves to the nearest note of the chord. */
    private int pitch(int p, int s, int[] on) {
        int[] scale = p == 3 || p == 4 ? SCALE_MINOR : SCALE;
        int m = KEY[p] + scale[s % 7] + 12 * (s / 7), best = m, far = 99;
        if (on == null) return m;
        for (int i = 1; i < on.length; i++) for (int o = 0; o <= 36; o += 12) { int q = Math.abs(on[i] + o - m); if (q < far) { far = q; best = on[i] + o; } }
        return best;
    }

    private float duck = 1;

    private void beat() {
        int b = busy, p = b == 2 || b == 3 ? 0 : TUNE[land % 13];
        if (p != tune || b >= 2 != was >= 2 || b == 2 != (was == 2)) { tune = p; bar = step = 0; key = b == 2 ? 2 : b == 3 ? 0 : SHIFT[land % 13]; }
        was = b;
        int[] c = CHORD[p][bar % 8];
        float soft = (0.60f + 0.05f * roll()) * duck * (b == 0 ? 0.72f : 1);
        if (b == 4) dark(c, soft);
        else {
            boolean go = b == 1 || b == 2, night = p == 3;
            int round = bar / 8;
            if (step == 0 || step == 6 && bar % 2 == 1 && b > 0) for (int i = 1; i < 5; i++) tone(KEYS, c[i], (step == 0 ? 0.15f : 0.10f) * soft, -0.3f + 0.15f * i, step == 0 ? 2.0f : 0.8f);
            if (step == 0) tone(BASS, c[0] < 40 ? c[0] + 12 : c[0], 0.34f * soft, 0, 0.8f);
            if (go && step == 10) tone(BASS, c[0] < 40 ? c[0] + 12 : c[0], 0.26f * soft, 0, 0.45f);
            if (go && step == 7 && bar % 2 == 1) tone(BASS, c[0] + 12, 0.18f * soft, 0, 0.18f);
            boolean tuneNow = b >= 2 || go && round % 3 == 1;
            int s = song[p][bar % 8 * 16 + step];
            if (tuneNow && s >= 0) { int l = b == 3 ? VIBES : b == 2 && round % 2 == 1 ? CLARINET : LEAD[p]; tone(l, pitch(p, s, step % 4 == 0 ? c : null) - (l == MUTED || l == CLARINET ? 12 : 0), (l == VIBES || l == CELESTA ? 0.16f : 0.20f) * soft, 0.2f, 1.1f); }
            people(c, soft * (b == 0 ? 0.75f : tuneNow ? 0.65f : 1), b == 2 ? 5 : b == 0 ? 2 : 3, round);
            if (go && (bar > 0 || b == 2)) {
                if (KICKS[p].charAt(step) == 'x') voice(KICK, 0.50f * soft, 1, 0, 9, 0.03f);
                if (step == 4 || step == 12) { voice(p % 2 == 0 ? SNAP : RIM, (night ? 0.09f : 0.15f) * soft, 1, 0.12f, 9, 0.28f); voice(BRUSH, 0.15f * soft, 1, 0.1f, 9, 0.15f); }
                if (step % 2 == 0) voice(HAT, (step % 4 == 2 ? 0.10f : 0.045f) * soft, 1 + 0.04 * roll(), -0.25f, 9, 0.02f);
                else if (round > 0 && !night) voice(SHAKE, (0.03f + 0.03f * roll()) * soft, 1.05 + 0.05 * roll(), 0.35f, 9, 0);
            }
        }
        if (++step >= 16) { step = 0; bar++; }
    }

    /** The passengers' own lines, a few of them at a time; every four bars somebody else comes in. */
    private void people(int[] c, float soft, int most, int round) {
        int n = Integer.bitCount(riders), k = 0;
        if (n == 0) return;
        int first = bar / 4 % n;
        for (int i = 0; i < 29; i++) {
            if ((riders >> i & 1) == 0) continue;
            int turn = (k++ - first + n) % n;
            if (turn >= most) continue;
            char q = LINE[i].charAt(bar % 2 * 16 + step);
            if (q == '.') continue;
            int s = q - '0', m = c[1 + s % 4] + 12 * (s / 4), lo = VOICE[i][1], in = VOICE[i][0];
            while (m < lo) m += 12;
            while (m > lo + 19) m -= 12;
            float l = in == GLOCK || in == CELESTA || in == FLUTE || in == HARP || in == OBOE ? 0.07f : in == WOOD || in == STEEL || in == MUTED || in == CLARINET ? 0.09f : 0.13f;
            tone(in, m, l * soft, (i % 5 - 2) * 0.22f, in == CELLO || in == OBOE || in == FLUTE ? 1.1f : 0.6f);
        }
    }

    /** In the tunnel: long low notes, and water. */
    private void dark(int[] c, float soft) {
        if (step == 0 && bar % 2 == 0) { tone(CELLO, c[0] + 12 > 52 ? c[0] : c[0] + 12, 0.16f * soft, -0.2f, 1.4f); tone(KEYS, c[2], 0.10f * soft, 0.2f, 3); }
        if (step == 8 && bar % 2 == 1) tone(CELESTA, c[1 + bar / 2 % 4] + 24, 0.07f * soft, 0.4f, 2);
        if ((step == 5 || step == 14) && roll() < 0.45f) voice(DRIP, 0.10f, 0.8 + 0.5 * roll(), roll() - 0.5f, 9, 0.8f);
    }

    private void answer(int what, float loud, float pitch, float pan) {
        if (what >= 200) { voice(what - 200, loud, pitch, pan, 0.22f, 0.20f); return; }
        if (what >= 100) { voice(what - 100, loud, pitch, pan, 0.10f, 0.20f); return; }
        if (what == HELP || what == WASH) duck = Math.min(duck, 0.6f);
        voice(what, loud * LEVEL[what], pitch, pan, 9, what == HELP || what == MATCH || what == WASH || what == BELL ? 0.35f : 0.10f);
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
            if (wait <= 0) { wait += SIXTEENTH[busy == 2 || busy == 3 ? 0 : TUNE[land % 13]] * (busy == 2 ? 0.86 : busy == 0 || busy == 4 ? 1.08 : 1) * (step % 2 == 0 ? 1.10 : 0.90); beat(); }
        }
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
            // A small warm room.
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
