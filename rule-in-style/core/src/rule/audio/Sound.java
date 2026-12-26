package rule.audio;

import rule.game.Sfx;

/**
 * All sound. Everything is recorded (assets/sound-credits.txt); the tunes were written for the game and are played on recorded
 * instruments while it runs. Each place has its own: the menus, a world at peace, a war, the last turns. A tune never plays twice running, and
 * each time other instruments sing it.
 * render is called from the sound thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    private static final int PIANO = Sfx.COUNT, KEYS = PIANO + 1, STEEL = PIANO + 2, MARIMBA = PIANO + 3, KALIMBA = PIANO + 4, PLUCK = PIANO + 5, GUITAR = PIANO + 6, VIBES = PIANO + 7, MALLET = PIANO + 8, BASS = PIANO + 9, GRIT = PIANO + 10,
        KICK = PIANO + 11, SNARE = PIANO + 12, CLAP = PIANO + 13, HAT = PIANO + 14, RING = PIANO + 15, SHAKE = PIANO + 16, BELLS = PIANO + 17, CONGA = PIANO + 18, TOM = PIANO + 19, DARBUKA = PIANO + 20, CRASH = PIANO + 21;
    private static final float[] LEVEL = {0.42f, 0.52f, 0.58f, 0.24f, 0.30f, 0.30f, 0.27f, 0.75f, 0.60f, 0.80f, 0.32f, 0.66f, 0.62f, 0.55f, 0.5f, 0.55f, 0.5f, 0.5f, 0.36f, 0.46f, 0.34f, 0.62f, 0.60f, 0.5f, 0.35f, 0.22f, 0.5f, 0.30f, 0.45f, 0.5f};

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

    public static final int MENU = 0, LESSON = 1, PEACE = 2, WAR = 3, LAST = 4;
    private volatile int place;
    private volatile float late;

    /** Where the player is, and how much of the world's time has gone: the longer it lasts, the fuller the band. */
    public void place(int place, float late) { this.place = place; this.late = late; }

    // ---- Voices ------------------------------------------------------------------------------------------------------------------------

    private static final int VOICES = 48;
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

    /** Kinds of chords, as four notes above the root: major and minor with a ninth, both with a seventh, hanging, dominant, minor without the ninth. */
    private static final int[][] SORT = {{4, 7, 12, 14}, {3, 7, 12, 14}, {4, 7, 11, 14}, {3, 7, 10, 14}, {5, 7, 12, 14}, {4, 7, 10, 14}, {3, 7, 10, 12}};
    /**
     * One tune. Everything is written in sixteenths: the kick and the chords (x), the bass (0 the root, 1 the fifth, 2 the octave), the runs
     * (0 to 3 the notes of the chord, 4 to 7 an octave higher) and two verses of four bars, in steps of the scale (0 to 9, a to c for the steps below).
     */
    private static final class Tune {
        final int key, beats, bassist; final float swing; final int[] chord, scale, players, song = new int[128]; final String kick, stab, bass, run;
        Tune(int key, boolean minor, int beats, float swing, int[] players, int bassist, String kick, String stab, String bass, String run, String one, String two, int... chord) {
            this.key = key; this.beats = beats; this.swing = swing; this.players = players; this.bassist = bassist; this.kick = kick; this.stab = stab; this.bass = bass; this.run = run; this.chord = chord;
            scale = minor ? new int[]{0, 2, 3, 5, 7, 8, 10} : new int[]{0, 2, 4, 5, 7, 9, 11};
            String t = (one + two).replace(" ", "");
            for (int i = 0; i < 128; i++) { char c = t.charAt(i); song[i] = c == '.' ? 99 : c >= 'a' ? 'a' - 1 - c : c - '0'; }
        }
    }
    private static final int[][] SING = {{STEEL, MARIMBA, MALLET}, {MALLET, PLUCK, VIBES}, {KALIMBA, STEEL, PIANO}, {GUITAR, MALLET, STEEL}};
    private static final Tune[] ALL = {
        // The menus.
        new Tune(60, false, 116, 0.05f, SING[0], BASS, "x...x...x...x...", "..x...x...x...x.", "0..0..2...0..01.", "0.2.1.3.4.3.1.2.",
            "4..4..5.4...2... 1..1..2.4....... 4..4..5.7...5... 4..2..1.2.......", "7...6.5.4...5... 4...2.1.2....... 7...6.5.7...8... 7..5..4.4.......", 0, 0, 7, 0, 9, 1, 5, 2),
        new Tune(65, false, 122, 0f, SING[2], BASS, "x...x...x...x..x", "x..x..x...x..x..", "0.0...02..0.1.2.", "0123412343210123",
            "2.2.4...2.2.5... 4.4.2...1....... 2.2.4...2.2.7... 5.4.2...4.......", "7..5..4..2..4... 5..4..2..1..2... 7..5..4..7..8... 9..7..5..4......", 5, 2, 7, 0, 4, 6, 9, 1),
        new Tune(62, false, 112, 0.10f, SING[1], BASS, "x..x..x...x.x...", "....x..x....x..x", "0..2..0.0..2..1.", "..0.2.4...0.3.5.",
            "0.2.4..2..4.5... 4.2.1..2....a... 0.2.4..2..4.7... 5.4.2..4........", "9..7.5..7..5.4.. 5..4.2..4..2.1.. 9..7.5..7..8.9.. 7..5.4..2.......", 9, 1, 5, 0, 0, 0, 7, 4),
        new Tune(67, false, 126, 0f, SING[3], BASS, "x...x...x...x...", "x.x...x.x.x...x.", "0.2.0.2.0.2.0.12", "4.2.0.2.4.2.0.2.",
            "4.....4.5.4.2... 1.....1.2.1.a... 4.....4.5.7.5... 4.2.1.2.0.......", "2.4.5.4.7....... 2.4.5.4.8....... 9.7.5.7.4...5... 4.2.1...2.......", 0, 0, 5, 2, 9, 3, 7, 5),
        // A world at peace.
        new Tune(64, false, 108, 0.08f, SING[2], BASS, "x.....x.x.......", "....x.......x...", "0.....0.2...0...", "0.2.3.1.4.2.3.1.",
            "2...4.5...4..... 1...2.4......... 2...4.7...5..... 4...2.1.........", "5..4..2...4..... 7..5..4...2..... 5..4..2...4.5... 4...............", 0, 2, 9, 1, 5, 2, 7, 4),
        new Tune(69, true, 114, 0.04f, SING[1], BASS, "x..x....x..x....", "..x.....x.....x.", "0..0..0.2..0..1.", "0.13.2.4.13.2.5.",
            "4..2..0...2..... 4..5..4...2..... 4..2..0...2.4... 5..4..2.........", "7...4...6..4..2. 4.......2....... 7...4...6..7..9. 7...............", 0, 1, 8, 2, 3, 0, 10, 0),
        new Tune(62, true, 118, 0f, SING[0], BASS, "x...x...x...x...", "...x...x...x...x", "0...0.2.0...0.1.", "0.0.2.2.4.4.2.2.",
            "0.2.4...4.2.4... 5.4.2...0....... 0.2.4...4.5.7... 6.5.4...2.......", "4.4...6.7...6... 4.4...2.4....... 4.4...6.7...9... 8.7...6.4.......", 0, 3, 5, 1, 10, 0, 3, 0),
        new Tune(67, false, 104, 0.14f, SING[3], BASS, "x.....xx..x.....", "x.....x.....x...", "0.....0...2.0.1.", "0..2..4..3..1...",
            "4.5.4.2...1.2... 4............... 4.5.4.2...4.5... 7...............", "9..7..5...7..... 5..4..2...4..... 9..7..5...4.2... 1...2...........", 5, 0, 4, 6, 2, 3, 7, 5),
        new Tune(65, false, 120, 0.03f, SING[0], BASS, "x...x..xx...x...", "..x..x....x..x..", "0..00.2...0.0.2.", "4.3.2.1.0.1.2.3.",
            "0..2..4..2..0... 1..2..4..5..4... 0..2..4..5..7... 5..4..2..1......", "7.7.5...4.4.2... 5.5.4...2....... 7.7.8...9.9.7... 8.7.5...4.......", 9, 3, 7, 0, 5, 2, 0, 0),
        // War.
        new Tune(62, true, 128, 0f, SING[1], GRIT, "x..x..x.x..x..x.", "x.......x..x....", "0.00.00.0.00.01.", "0.0.3.0.1.0.3.1.",
            "0..0..2.0...4... 5..4..2.1....... 0..0..2.0...4... 7..6..4.5...4...", "7.7.7...6.4.6... 7.......4....... 7.7.7...8.7.6... 4...............", 0, 1, 8, 0, 10, 0, 0, 1),
        new Tune(64, true, 132, 0f, SING[0], GRIT, "x.....x.x.x.....", "..x..x..x.....x.", "00.00.0200.00.12", "4.3.4.1.4.3.4.0.",
            "4...4.5.4.2.1... 2...0........... 4...4.5.7.5.4... 6...4...........", "9.8.7...7.6.4... 5.4.2...4....... 9.8.7...7.8.9... 7...............", 0, 1, 5, 1, 8, 2, 7, 6),
        new Tune(60, true, 124, 0.04f, SING[3], GRIT, "x..x....x.x.x...", "x..x..x.........", "0..00..2.0.00.2.", "0.4.0.3.0.2.0.1.",
            "2.2.0.2.4....... 2.2.0.2.5...4... 2.2.0.2.4...7... 6.4.5.2.4.......", "4..5..7..5..4... 2..4..5..4..2... 4..5..7..8..9... 7...7...7.......", 0, 1, 10, 0, 8, 2, 10, 4),
        // The last turns.
        new Tune(66, false, 132, 0f, SING[2], BASS, "x...x...x...x...", "x..x..x...x..x..", "0.2.0.2.0.2.0.22", "0123456701234567",
            "4.4.4.5.7...5... 4.4.4.2.4....... 4.4.4.5.7...8... 9...7...5.......", "9...8.7.5...7... 8...7.5.4....... 9...8.7.9...9... 9.8.7.8.9.......", 5, 0, 7, 0, 9, 1, 0, 0),
        new Tune(64, true, 130, 0f, SING[0], BASS, "x...x...x...x.x.", "..x...x...x...x.", "0..0..0.0..0..12", "0.2.4.6.5.4.3.1.",
            "0.2.4.2.7...6... 4.2.4.5.4....... 0.2.4.2.7...8... 9.8.7.6.7.......", "7.7...9.8.7..... 6.6...8.7.6..... 7.7...9.8.7.6... 4...6...7.......", 0, 1, 8, 2, 10, 0, 3, 0)};
    /** Which tunes belong to a place: from, to. */
    private static final int[][] OF = {{0, 4}, {4, 9}, {4, 9}, {9, 12}, {12, 14}};
    private final int[] heardLast = {-1, -1, -1, -1, -1};
    private int tune = -1, singer, bar, step, room = -1;
    private double wait = 0.4;
    private int odd = (int) System.nanoTime() | 1;
    private float roll() { odd = odd * 1103515245 + 12345; return (odd >>> 8 & 0xffff) / 65536f; }

    /** A note of the chord in a part of the keyboard. */
    private static int note(int root, int up, int low) { int n = root + up; while (n < low) n += 12; while (n >= low + 12) n -= 12; return n; }

    private static int pitch(Tune t, int s, int root, int kind, boolean on) {
        int oct = Math.floorDiv(s, 7), m = t.key + t.scale[s - oct * 7] + 12 * oct, best = m, far = 3;
        if (!on) return m;
        for (int i = -1; i < 4; i++) { int n = note(root, i < 0 ? 0 : SORT[kind][i], m - 6), q = Math.abs(n - m); if (q < far) { far = q; best = n; } }
        return best;
    }

    private float duck = 1;

    /** The next tune of this place, never the one it had last, and with another singer. */
    private void other(int p) {
        int from = OF[p][0], n = OF[p][1] - from, k = p == LESSON ? PEACE : p, t;
        do t = from + (int) (roll() * n) % n; while (t == heardLast[k]);
        heardLast[k] = tune = t;
        singer = (int) (roll() * 3) % 3;
        bar = step = 0;
    }

    /** One sixteenth; returns how long it lasts. */
    private double beat() {
        int p = place;
        // A new place is heard at the next beat, with a crash; peace waits for the end of a bar.
        if (room != p && (step % 4 == 0 && (p != PEACE || room == MENU) || step == 0)) {
            boolean same = room >= 0 && OF[room][0] == OF[p][0], first = room < 0;
            room = p;
            if (!same) { other(p); if (!first) voice(CRASH, 0.16f * duck, 1, 0.2f, 9, 0.2f); }
        }
        Tune q = ALL[tune];
        play(q, bar, step);
        double w = 15.0 / q.beats * (step % 2 == 0 ? 1 + q.swing : 1 - q.swing);
        if (++step >= 16) { step = 0; if (++bar >= 40) other(room); }
        return w;
    }

    /** The parts, eight bars each: a start, verse, second verse, a rest on runs alone, and everybody together. */
    private void play(Tune q, int bar, int step) {
        int part = bar / 8, k = bar % 4, root = q.key + q.chord[k * 2], kind = q.chord[k * 2 + 1];
        boolean menu = room == MENU, war = room == WAR, last = room == LAST, lesson = room == LESSON, quiet = part == 3, all = part == 4, fill = bar % 8 == 7 && step >= 12;
        float soft = (menu ? 0.60f : lesson ? 0.38f : room == PEACE ? 0.58f + 0.08f * Math.min(1, late * 1.5f) : 0.56f) * duck, low = quiet && !war && !last ? 0 : 1;
        // Chords: the piano where it is lively, softer keys at peace.
        int keys = menu && tune % 2 == 1 || last ? PIANO : war ? GUITAR : KEYS;
        if (q.stab.charAt(step) == 'x' && (part > 0 || bar >= 4) && !(quiet && step % 8 != 0)) for (int i = 0; i < (war ? 3 : 4); i++) tone(keys, note(root, SORT[kind][i], war ? 50 : 58), 0.165f * soft, -0.35f + 0.2f * i, quiet ? 1.6f : 0.16f);
        char b = q.bass.charAt(step);
        if (b != '.' && low > 0 && (part > 0 || bar >= 4 || war || last)) {
            // Doubled an octave up, for the small speakers of a phone.
            int m = note(root, 0, 31) + (b == '1' ? 7 : b == '2' ? 12 : 0);
            tone(q.bassist, m, (q.bassist == GRIT ? 0.24f : 0.30f) * soft, 0, 0.17f);
            tone(q.bassist, m + 12, (q.bassist == GRIT ? 0.22f : 0.24f) * soft, 0, 0.14f);
        }
        char r = q.run.charAt(step);
        if (r != '.' && (part == 0 || quiet || last || all && step % 2 == 0)) { int n = r - '0'; tone(part == 0 ? KALIMBA : war ? PLUCK : MARIMBA, note(root, SORT[kind][n % 4], 64) + (n >= 4 ? 12 : 0), (part == 0 || quiet ? 0.22f : 0.14f) * soft, -0.4f + 0.05f * step, 0.4f); }
        int s = part == 0 || quiet && !menu ? 99 : q.song[(part == 1 || quiet ? 0 : part == 2 ? 64 : bar / 4 % 2 * 64) + k * 16 + step];
        if (s != 99) {
            int m = pitch(q, s, root, kind, step % 4 == 0);
            tone(q.players[(singer + (all ? 1 : 0)) % 3], m + (m < 62 ? 12 : 0), (room == PEACE ? 0.29f : 0.36f) * soft, 0.2f, 0.5f);
            if (all && !lesson) tone(PLUCK, m + (m < 62 ? 24 : 12), 0.14f * soft, -0.3f, 0.3f);
        }
        // Drums.
        if (lesson && bar < 8) return;
        if (bar % 8 == 0 && step == 0 && bar > 0 && !quiet) voice(CRASH, 0.13f * soft, 1, 0.25f, 9, 0.15f);
        if (fill) { voice(war ? TOM : CONGA, 0.34f * soft, 1.35 - 0.12 * (step - 12), 0.3f - 0.2f * (step - 12), 9, 0.12f); if (step > 12) voice(SNARE, 0.16f * soft, 1, 0, 9, 0.1f); }
        if (low > 0 && q.kick.charAt(step) == 'x' && !(part == 0 && bar < 2)) voice(KICK, 0.50f * soft, 1, 0, 9, 0.02f);
        if (low > 0 && (step == 4 || step == 12) && (part > 0 || bar >= 4)) { voice(SNARE, (room == PEACE ? 0.22f : 0.34f) * soft, 1, 0.05f, 9, 0.12f); if (menu || last || all) voice(CLAP, 0.24f * soft, 1, -0.1f, 9, 0.2f); }
        if (step % 4 == 2) voice(all || last ? RING : HAT, (all || last ? 0.20f : 0.26f) * soft, 1, -0.25f, all || last ? 0.12f : 9, 0.02f);
        else if (step % 2 == 0 || last || war) voice(HAT, (0.10f + 0.05f * roll()) * soft, 1 + 0.03 * roll(), -0.25f, 9, 0.02f);
        if (part >= 1) voice(SHAKE, (step % 4 == 0 ? 0.13f : 0.07f + 0.03f * roll()) * soft, 1.05 + 0.05 * roll(), 0.35f, 9, 0);
        if (all && step % 8 == 4) voice(BELLS, 0.22f * soft, 1, 0.4f, 9, 0.1f);
        if (war) { if (step == 0 || step == 3 || step == 6 || step == 11) voice(TOM, (step == 0 ? 0.40f : 0.24f) * soft, step == 0 ? 0.8 : 1 + step * 0.03, -0.2f, 9, 0.15f); if (step == 10 || step == 14 || step == 15) voice(DARBUKA, 0.20f * soft, 1, 0.3f, 9, 0.1f); }
        else if (part >= 2 && (step == 3 || step == 6 || step == 11 || step == 14)) voice(CONGA, 0.15f * soft, step == 14 || step == 6 ? 1.2 : 1, -0.35f, 9, 0.08f);
    }

    private void answer(int what, float loud, float pitch, float pan) {
        if (what == Sfx.WIN || what == Sfx.LOSS || what == Sfx.WONDER) duck = 0.2f;
        voice(what, loud * LEVEL[what], pitch, pan, 9, what == Sfx.TOWN || what == Sfx.GROW || what == Sfx.LEARN || what == Sfx.GIFT || what == Sfx.FRIEND || what >= Sfx.WONDER && what <= Sfx.LOSS || what == Sfx.HORN ? 0.4f : 0.10f);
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
            if (wait <= 0) wait += beat();
        }
        duck = Math.min(1, duck + n / (float) RATE * 0.5f);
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
