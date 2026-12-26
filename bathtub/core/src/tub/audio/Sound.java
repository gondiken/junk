package tub.audio;

/**
 * All sound. Everything but the organ is a recording (assets/sound-credits.txt); the tunes were written for the game and are played on
 * the recordings while it runs. Mr. Bell's waltz on the title grows by one note with every solved night.
 * render is called from the sound thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    private static final String[] NAMES = {"tap", "snore", "up", "step", "bare", "stair", "no", "chime", "find", "night", "puff", "lamp", "board", "picture", "clock", "plant", "tin", "cat", "bird", "lantern", "wrong", "solved", "fail", "page", "dog", "drip", "boing", "gasp", "swish", "pop"};
    private static final float[] LEVEL = {0.45f, 0.22f, 0.4f, 0.34f, 0.4f, 0.34f, 0.4f, 0.4f, 0.42f, 0.5f, 0.45f, 0.5f, 0.6f, 0.45f, 0.45f, 0.4f, 0.5f, 0.34f, 0.32f, 0.42f, 0.4f, 0.5f, 0.45f, 0.4f, 0.3f, 0.3f, 0.8f, 0.8f, 0.5f, 0.7f};
    private static final int DRIP = 25, FELT = 30, KEYS = 31, VIBES = 32, CELESTA = 33, PIZZ = 34, BASS = 35, GUITAR = 36, MARIMBA = 37, ORGAN = 38, KICK = 39, BRUSH = 40, RIM = 41, HAT = 42, SHAKE = 43, SNAP = 44,
        HARPSI = 45, MUTED = 46, BANJO = 47, REED = 48, XYLO = 49, BRASS = 50, BELL = 51, CLAP = 52, SNARE = 53, CONGA = 54, SLAP = 55, OPEN = 56;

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

    /** How near the player is to the answer, 0 to 1: the day's band fills up with it. */
    public volatile float near;
    /** Which music: the waltz of the title, a groove by day, the caper at night, a story page, or the organ. */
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
    /**
     * One tune: its speed, how late the second of two steps comes, and its key; eight bars of chords, each a distance from the key and a kind;
     * the figure of the bass and of the chords; bars of melody by letter, in half steps from the key, and the order of those bars.
     * Bass figures: r root, 5 fifth, 7 seventh, o octave, 3 third, a half a step below the next root. A dot is silence.
     */
    private static final class Tune {
        final int bpm, key, lead, second, comp, beat; final double swing; final int[] root = new int[8]; final char[] kind = new char[8]; final String bass, stab, order; final int[][] melody;
        Tune(int bpm, double swing, int key, int lead, int second, int comp, int beat, String chords, String bass, String stab, String order, String... bars) {
            this.bpm = bpm; this.swing = swing; this.key = key; this.lead = lead; this.second = second; this.comp = comp; this.beat = beat; this.bass = bass; this.stab = stab; this.order = order;
            String[] c = chords.split(" "); for (int i = 0; i < 8; i++) { root[i] = Integer.parseInt(c[i].substring(0, c[i].length() - 1)); kind[i] = c[i].charAt(c[i].length() - 1); }
            melody = new int[bars.length][16]; for (int i = 0; i < bars.length; i++) { String[] n = bars[i].trim().split(" +"); if (n.length != 16) throw new IllegalArgumentException(bars[i]); for (int k = 0; k < 16; k++) melody[i][k] = n[k].equals(".") ? NONE : Integer.parseInt(n[k]); }
        }
    }
    private static final int NONE = -99;
    private static int[] kind(char k) { return k == 'm' ? new int[]{0, 3, 7, 10, 14} : k == 'M' ? new int[]{0, 4, 7, 11, 14} : new int[]{0, 4, 7, 10, 14}; }
    private static final Tune[] TUNES = {
        // 0 The Umbrella Caper
        new Tune(112, 0.10, 50, HARPSI, VIBES, REED, 0, "0m 0m 5d 5d 0m 0m 8d 7d", "r . . r . . o . r . 5 . 7 . o .", ". . . x . . . . . . x . . x . .", "abcbabde",
            "0 . 3 . . 5 . 6 7 . . . 10 . 7 .", ". . 5 . 3 . 0 . . . -2 . 0 . . .", "9 . 5 . . 3 . 5 9 . . . 12 . 9 .", "12 . 8 . . 6 . 3 . . 6 . 8 . 6 .", "7 . 11 . . 5 . 2 . . -1 . 2 . . ."),
        // 1 Hot Handle
        new Tune(104, 0.04, 45, MUTED, REED, KEYS, 1, "0m 5d 0m 5d 0m 5d 8d 7d", "r . . r . . 7 o . . r . 5 . 7 .", ". . x . . . . x . . . . x . . .", "abacabde",
            ". . 0 3 . 5 . 3 0 . . . -2 . 0 .", ". . 5 . . 9 . 5 3 . 5 . 0 . . .", "12 . . 9 . 5 . 3 5 . . 3 . 0 . .", "8 . . 8 . 12 . 8 6 . . 3 . . 6 .", "7 . . 7 . 11 . 7 5 . . 2 . . -1 ."),
        // 2 Over the Landing
        new Tune(126, 0.16, 40, MARIMBA, HARPSI, PIZZ, 2, "0m 5d 0m 5d 8M 7d 0m 7d", "r . . . 3 . . . 5 . . . a . . .", ". . . . x . . . . . . x . . . .", "abacdeaf",
            "7 . . . 10 . . 7 . . 5 . 3 . . .", "9 . . 5 . . 3 . . . 0 . . . . .", "9 . 12 . . 9 . . 5 . 3 . 5 . . .", "8 . . . 12 . . 7 . . 8 . 3 . . .", "7 . . . 11 . . 5 . . 2 . -1 . . .", "2 . . 5 . . 7 . 11 . . . . . . ."),
        // 3 Mind the Third Step
        new Tune(118, 0.12, 43, VIBES, BANJO, KEYS, 0, "0d 0d 5d 5d 0d 9d 2d 7d", "r . . 5 . . 7 . o . . 7 . 5 3 .", "x . . . . . x . . . x . . . . .", "abcdaefg",
            "0 . 4 . 7 . 9 . 10 . 9 . 7 . 4 .", ". . 3 4 . 0 . . . . 7 . . . 4 .", "9 . . 5 . 9 . 12 . . 9 . 5 . 3 .", ". . 3 5 . 0 . . . . 9 . . . 5 .", "9 . 13 . 9 . 7 . 4 . . . 1 . 4 .", "6 . 9 . 12 . 9 . 6 . . . 2 . 6 .", "5 . 7 . 11 . 7 . 5 . 2 . -1 . . ."),
        // 4 Seven Flights Down
        new Tune(138, 0.18, 48, PIZZ, XYLO, MUTED, 2, "0m 0m 5m 5m 8d 7d 0m 7d", "r . . . 5 . . . 7 . . . a . . .", ". . . . x . . x . . . . x . . .", "abcdefag",
            "0 . 2 3 . . 7 . . . 3 . 0 . . .", ". . 0 . 3 . 7 . 10 . . . 7 . . .", "5 . 7 8 . . 12 . . . 8 . 5 . . .", ". . 5 . 8 . 12 . 15 . . . 12 . . .", "12 . . 8 . . 6 . 3 . 6 . 8 . . .", "11 . . 7 . . 5 . 2 . 5 . 7 . . .", "7 . 11 . 14 . . . 7 . . . . . . ."),
        // 5 Who Goes There
        new Tune(120, 0.06, 41, REED, MARIMBA, BRASS, 1, "0m 0m 3d 3d 5m 5m 8d 7d", "r . r . . o . r . . r . 7 . o .", ". . . . . . x . . . . . . x x .", "abcdefgh",
            "0 . . 0 3 . 0 . 5 . . 3 . . 0 .", ". . . 0 3 . 0 . -2 . . 0 . . . .", "3 . . 3 7 . 3 . 10 . . 7 . . 3 .", ". . . 3 7 . 3 . 1 . . 3 . . . .", "5 . . 5 8 . 5 . 12 . . 8 . . 5 .", ". . . 5 8 . 5 . 3 . . 5 . . . .", "8 . 12 . 8 . 6 . 3 . . . 6 . 8 .", "7 . 11 . 7 . 5 . 2 . . . . . . ."),
        // 6 Porter on the Move
        new Tune(108, 0.14, 46, BANJO, HARPSI, REED, 3, "0d 0d 5d 5d 0d 7d 5d 7d", "r . . . 5 . . 7 r . . . 3 . 5 .", ". . x . . . x . . . x . . . x .", "abcdabef",
            "0 . 3 4 . . 7 . . . 4 . 7 . 9 .", "10 . 9 . 7 . 4 . . . 0 . . . . .", "5 . 8 9 . . 12 . . . 9 . 5 . 3 .", ". . 5 . 9 . 12 . . . 9 . . . . .", "9 . 5 . 3 . 5 . 9 . . . 12 . . .", "11 . 7 . 5 . 2 . 7 . . . . . . ."),
        // 7 Long Legs, Short Lift
        new Tune(132, 0.08, 43, XYLO, HARPSI, MUTED, 1, "0m 0m 0m 0m 8M 10d 0m 7d", "r . r . 7 . o . r . . 5 . 7 . a", "x . . x . . x . . . x . . . x .", "abacdeaf",
            "7 . 7 . . 3 . 7 . . 10 . 7 . . .", ". . 5 . . 3 . 0 . . -2 . 0 . . .", "12 . . 10 . 7 . . 5 . . 3 . 0 . .", "8 . 8 . . 12 . 15 . . 12 . 8 . . .", "10 . 10 . . 14 . 17 . . 14 . 10 . . .", "7 . 11 . . 14 . . 11 . . 7 . . . ."),
        // 8 Coffee for the Porter
        new Tune(96, 0.14, 48, KEYS, GUITAR, FELT, 3, "0M 9m 2m 7d 0M 9m 2m 7d", "r . . . . . 5 . r . . 3 . . 5 .", "x . . . . . x . . . . . . . . .", "abcdefcd",
            "7 . . 4 . . 11 . . . 7 . 4 . . .", "7 . . 4 . . 0 . . . -3 . 0 . . .", "9 . . 5 . . 12 . . . 9 . 5 . . .", "7 . . 5 . . 2 . . . -1 . . . . .", "11 . . 12 . . 7 . . . 4 . 7 . . .", "12 . . 9 . . 7 . . . 4 . 0 . . ."),
    };
    /** Kick, snare or brush, hat, extra, over sixteen steps, for each way of drumming. */
    private static final String[][] DRUMS = {{"x . . . . . x . . . x . . . . .", ". . . . x . . . . . . . x . . g", "x . x . x . x . x . x . x . o .", ". . . c . . c . . . . c . . C C"},
        {"x . . x . . . . . . x . . x . .", ". . . . x . . g . g . . x . . .", "x x x x x x x x x x x x x x o .", "b . . . b . . . b . . . b . . b"},
        {"x . . . . . . . x . . . . . x .", ". . . . s . . . . . . . s . . .", "x . . . x . x . x . . . x . x .", ". . c . . . . C . . c . . . . ."},
        {"x . . . . . . x . . x . . . . .", ". . . . x . . . . . . . x . . .", "x . x . x . x . x . x . x . x .", ". . . t . . . t . . . t . . t t"}};
    /** What can come up in each place. */
    private static final int[][] LIST = {{0, 3, 1}, {0, 3, 1, 6}, {2, 5, 4, 7}, {8, 6}, {}, {6, 8, 3}};
    private final int[] barAt = new int[7], tuneAt = new int[7], nightAt = {-1, -1, -1, -1, -1, -1, -1}; private int nightNow = -1; private boolean kept;
    private final int[] turn = new int[LIST.length]; private int tune;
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
        if (i >= fresh) { mood = DAY; return 0.7; }
        boolean end = i == fresh - 1; int n = WALTZ[i * 2]; tone(FELT, n, end ? 0.34f : 0.2f, 0, 2.2f); if (end) { tone(CELESTA, n + 12, 0.26f, 0.2f, 2.2f); tone(KEYS, n - 12, 0.14f, -0.2f, 2.2f); }
        return WALTZ[i * 2 + 1] * 0.27;
    }

    /** Plays one step and says how long it lasts. */
    private double beat() {
        int m = mood;
        if (m != was) { // Within one night each tune goes on where it was; the next night has others.
            if (was >= 0) { barAt[was] = (bar + 1) / 2 * 2; tuneAt[was] = tune; nightAt[was] = nightNow; }
            nightNow = tuneOf; step = at_ = tick = left = 0; boolean same = (m == DAY || m == NIGHT) && nightAt[m] == tuneOf && barAt[m] > 0; bar = same ? barAt[m] : 0; if (same) tune = tuneAt[m]; kept = same; was = m;
        }
        if (m == FRESH) return latest();
        if (m == PLAYS || m == TITLE && notes >= 6 && (tick < 96 || bar >= 24)) { if (bar >= 24) { bar = tick = 0; } return waltz(m == PLAYS); }
        // Another tune each time, and after a good while in one place too.
        if (step == 0 && bar % 40 == 0 && !kept) { int[] l = LIST[m]; if (turn[m] == 0) turn[m] = 1 + tuneOf % l.length; int next = l[(turn[m]++ - 1) % l.length]; if (next == tune) next = l[(turn[m]++ - 1) % l.length]; tune = next; bar = 0; } kept = false;
        Tune t = TUNES[tune]; band(t, m); double s = 15.0 / t.bpm * (step % 2 == 0 ? 1 + t.swing : 1 - t.swing); if (++step >= 16) { step = 0; bar++; } return s;
    }
    /** One step of a tune. By day the players come in as the answer comes nearer; at night all of them play. */
    private void band(Tune t, int m) {
        int b = bar % 8, round = bar / 8 % 5; boolean night = m == NIGHT || m == TITLE, soft = m == STORY; float full = night ? 1 : m == DAY ? Math.min(1, near + bar * 0.02f) : soft ? 0.4f : 0.75f, v = duck * (soft ? 0.7f : m == NIGHT ? 1.3f : 0.9f) * (0.9f + 0.1f * roll());
        int root = t.key + t.root[b]; if (root - t.key > 6) root -= 12; int[] c = kind(t.kind[b]); boolean stop = b == 7 && step >= 12 && round % 2 == 1;
        char k = t.bass.charAt(step * 2); if (stop) k = '.';
        if (k != '.') { int n = k == 'r' ? root : k == '5' ? root + 7 : k == '7' ? root + 10 : k == 'o' ? root + 12 : k == '3' ? root + c[1] : t.key + t.root[(b + 1) % 8] - (t.root[(b + 1) % 8] > 6 ? 13 : 1); if (k == '7' && t.kind[b] == 'M') n = root + 9; while (n > 54) n -= 12; while (n < 28) n += 12; { tone(BASS, n, (m == NIGHT ? 0.36f : 0.46f) * v, 0, 0.26f); if (m == NIGHT) tone(MUTED, n + 12, 0.10f * v, -0.15f, 0.2f); } }
        // The chords, short and off the beat.
        if (!stop && t.stab.charAt(step * 2) == 'x' && (full > 0.25f)) { boolean loud = t.comp == BRASS; for (int i = 1; i < 4; i++) { int n = t.key + t.root[b] + c[i] + 12; while (n > 70) n -= 12; while (n < 55) n += 12; tone(t.comp, n, (loud ? 0.09f : t.comp == MUTED ? 0.15f : 0.12f) * v, -0.4f, soft ? 0.7f : 0.16f); } }
        // The tune: first time, again on another instrument, then a stretch for the rhythm alone, then both together.
        int n = t.melody[t.order.charAt(b) - 'a'][step]; boolean sings = round != 2 && (full > 0.12f || b >= 4);
        if (n != NONE && sings && !stop) { int lead = round == 1 || round == 4 ? t.second : t.lead, high = t.key + n + 24; while (high < 64) high += 12; float w = (step % 4 == 0 ? 1.1f : 0.95f) * v * (lead == XYLO ? 0.13f : lead == HARPSI ? 0.17f : lead == VIBES || lead == KEYS ? 0.24f : lead == BANJO ? 0.19f : 0.25f) * (round == 0 && !night ? 0.85f : 1);
            tone(lead, high, w, 0.2f, 0.45f); if (round == 3 && full > 0.5f) tone(t.second, high - 12, 0.6f * w, -0.25f, 0.4f); }
        if (round == 2 && b % 2 == 1 && step % 3 == 0 && full > 0.4f) tone(t.second, t.key + t.root[b] + c[1 + (step / 3 + b) % 4] + 24, 0.13f * v, 0.35f, 0.25f);
        if (soft && bar < 2) return;
        String[] d = DRUMS[t.beat]; int q = step * 2; float dv = v * (soft ? 0.6f : 1);
        if (stop) { if (step % 2 == 0) voice(SNARE, (0.12f + 0.03f * (step - 12)) * dv, 1.05, 0, 9, 0.15f); return; }
        if (step == 4 || step == 12) voice(SNAP, 0.24f * dv, 1, 0.15f, 9, 0.35f);
        if (full > 0.2f && d[0].charAt(q) == 'x') voice(KICK, 0.62f * dv, 1.05, 0, 9, 0.03f);
        k = d[1].charAt(q); if (k == 'x' && full > 0.45f) { voice(SNARE, 0.26f * dv, 1, 0.05f, 9, 0.16f); if (night && round > 0) voice(CLAP, 0.16f * dv, 1, -0.1f, 9, 0.25f); } else if (k == 'g' && full > 0.45f) voice(BRUSH, 0.14f * dv, 1.1, 0.05f, 9, 0.1f); else if (k == 's') voice(BRUSH, 0.28f * dv, 1, 0.05f, 9, 0.2f);
        k = d[2].charAt(q); if (k == 'x') voice(HAT, (step % 4 == 2 ? 0.13f : 0.075f) * dv, 1 + 0.03 * roll(), -0.3f, 9, 0.02f); else if (k == 'o' && full > 0.6f) voice(OPEN, 0.09f * dv, 1, -0.3f, 0.12f, 0.02f);
        k = d[3].charAt(q); if (full > 0.6f && k != '.') { if (k == 'c') voice(SLAP, 0.22f * dv, 1.1, 0.4f, 9, 0.1f); else if (k == 'C') voice(CONGA, 0.24f * dv, 1.1, 0.4f, 9, 0.1f); else if (k == 'b') voice(BELL, 0.07f * dv, 1.3, 0.35f, 9, 0.05f); else voice(SHAKE, 0.14f * dv, 1, 0.35f, 9, 0.02f); }
        if (step == 0 && b == 0 && bar > 0 && full > 0.5f) voice(BRASS, 0.10f * dv, Math.pow(2, (t.key + 12 - 55) / 12.0 + (t.key < 43 ? 1 : 0)), 0.1f, 0.4f, 0.3f);
    }
    /** One beat of the waltz. What is known of the tune is played; where it stops, only the band goes on. */
    private double waltz(boolean whole) {
        int b = tick / 3 % 16, q = tick % 3, know = whole ? 99 : notes; int[] c = UNDER[b]; float v = 0.8f + 0.1f * roll();
        if (tick % 48 == 0) { at_ = 0; left = 0; }
        if (left == 0 && at_ * 2 < WALTZ.length) {
            int n = WALTZ[at_ * 2]; left = WALTZ[at_ * 2 + 1];
            if (at_ < know) { if (whole) { tone(ORGAN, n, 0.17f * v, 0.05f, left * 0.38f); tone(ORGAN, n - 12, 0.08f * v, -0.1f, left * 0.38f); } else { tone(CELESTA, n + 12, 0.20f * v, 0.2f, 1.6f); tone(FELT, n, 0.20f * v, 0.1f, 1.8f); } }
            at_++;
        }
        left--; int round = tick / 48;
        if (whole) { if (q == 0) { tone(ORGAN, c[0], 0.15f, 0, 1.2f); for (int i = 1; i < 4; i++) tone(ORGAN, c[i], 0.05f, -0.3f + 0.2f * i, 1.25f); if (round > 0) tone(VIBES, c[1 + b % 3] + 12, 0.12f, 0.4f, 2); } }
        else {
            if (q == 0) tone(BASS, c[0], 0.34f * v, 0, 0.8f); else for (int i = 1; i < 4; i++) tone(KEYS, c[i], (q == 1 ? 0.085f : 0.06f) * v, -0.3f + 0.12f * i, 0.45f);
            if (round % 2 == 1 && q != 0 && b % 2 == 1) tone(GUITAR, c[q] + 12, 0.10f * v, -0.45f, 1.2f);
            if (round > 0 || b >= 8) { if (q == 0) voice(KICK, 0.45f * v, 1, 0, 9, 0.03f); else { voice(BRUSH, (q == 1 ? 0.24f : 0.13f) * v, 1, 0.15f, 9, 0.2f); if (q == 2) voice(SNAP, 0.16f * v, 1, -0.2f, 9, 0.3f); } }
            if (round > 0 && roll() < 0.8f) voice(HAT, 0.05f * v, 1 + 0.04 * roll(), -0.3f, 9, 0.02f);
        }
        tick++; return whole ? 0.40 : q == 0 ? 0.33 : 0.31;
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
            int w = askWhat[i]; if (w == 6 || w == 20 || w == 21 || w == 22 || w >= 26) duck = Math.min(duck, 0.45f);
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
