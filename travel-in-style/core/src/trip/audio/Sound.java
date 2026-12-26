package trip.audio;

/**
 * All sound. Doors, paper and the like are recordings (assets/sound-credits.txt); the tunes were written for the game and are played while
 * it runs. Everybody on the bus adds an instrument and a line of their own, so each journey sounds like the people on it. People also
 * speak on their instrument.
 * render is called from the sound thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int TAP = 0, PAPER = 1, HORN = 2, PUNCH = 3, SIT = 4, PICK = 5, NO = 6, HELP = 7, WASH = 8, RUB = 9, CRANK = 10, ENGINE = 11, ROPE = 12, CHALK = 13, STAMP = 14, SNOW = 15, MEH = 16, BELL = 17, DOOR = 18, WAVE = 19, MATCH = 20, BUMP = 67, WHEE = 68, TOM0 = 64;
    private static final int KEYS = 21, BASS = 22, GUITAR = 23, VIBES = 24, KALIMBA = 25, MARIMBA = 26, CELESTA = 27, MUTED = 28, CLARINET = 29, FLUTE = 30, BASSOON = 31, PIZZ = 32, HARP = 33, JAZZ = 34, GLOCK = 35, WOOD = 36, CELLO = 37, OBOE = 38, TUBA = 39, STEEL = 40, PIANO = 41, KICK = 42, BRUSH = 43, RIM = 44, HAT = 45, SHAKE = 46, SNAP = 47, DRIP = 48;
    /** The road band, from art/band.py. */
    private static final int SLAP = 49, CLAV = 50, BRASS = 51, ORGAN = 52, SAX = 53, TRUMPET = 54, STRINGS = 55, FUNK = 56, BOOM = 57, SNARE = 58, CLAP = 59, TICK = 60, OPEN = 61, TAMB = 62, CRASH = 63, TOM = 64, CONGA = 65, COW = 66;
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

    private static final int VOICES = 56;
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
        if (s < note.length) voice(s, loud, Math.pow(2, (midi - note[s]) / 12.0), pan, hold, s >= SLAP || s == BASS ? 0.10f : 0.24f);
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

    /**
     * A tune: beats a minute, the step 0 of its melody, minor or not, how it swings, chords of both parts, melody of both parts (a step of the scale
     * for each sixteenth), bass (0 root, 5 fifth, 7 seventh, 8 octave, 3 third), kick, what plays the chords and when, and who has the melody.
     */
    private static final class Tune {
        final float sixteenth, swing; final int root, style, comp, lead, second; final boolean minor; final int[][] a, b; final int[] sa, sb; final String bass, kick, hits;
        Tune(int bpm, int root, boolean minor, float swing, int style, String a, String b, String sa, String sb, String bass, String kick, int comp, String hits, int lead, int second) {
            sixteenth = 15f / bpm; this.root = root; this.minor = minor; this.swing = swing; this.style = style; this.a = chords(a); this.b = chords(b); this.sa = steps(sa); this.sb = steps(sb);
            this.bass = bass; this.kick = kick; this.comp = comp; this.hits = hits; this.lead = lead; this.second = second;
        }
    }
    private static int[] steps(String t) { t = t.replace(" ", ""); int[] o = new int[64]; for (int i = 0; i < 64; i++) o[i] = i >= t.length() || t.charAt(i) == '.' ? -1 : t.charAt(i) - '0'; return o; }
    /** Bass note and four notes round the middle of the keyboard, for names like F#m7. */
    private static int[][] chords(String t) {
        String[] w = t.split(" "); int[][] o = new int[4][5];
        for (int i = 0; i < 4; i++) {
            int r = "C D EF G A B".indexOf(w[i].charAt(0)), k = 1; if (k < w[i].length() && (w[i].charAt(k) == '#' || w[i].charAt(k) == 'b')) r += w[i].charAt(k++) == '#' ? 1 : -1;
            String q = w[i].substring(k); int[] n = q.equals("m") ? new int[]{0, 3, 7, 12} : q.equals("m7") ? new int[]{0, 3, 7, 10} : q.equals("7") ? new int[]{0, 4, 7, 10} : q.equals("9") ? new int[]{2, 4, 7, 9} : new int[]{0, 4, 7, 12};
            r = (r + 12) % 12; o[i][0] = 28 + (r + 8) % 12;
            for (int j = 0; j < 4; j++) { int m = 48 + r + n[j]; while (m < 57) m += 12; while (m > 70) m -= 12; o[i][j + 1] = m; }
        }
        return o;
    }
    private static final int FUNKY = 0, DISCO = 1, SKA = 2, SOUL = 3, LATIN = 4;
    private static final Tune[] TUNES = {
        new Tune(126, 64, true, 0.03f, DISCO, "Em7 G C D", "C D Bm7 Em7", "7.7.6.4...4.6... 7..7..6.4....... 5.5.4.2...2.4... 6..6..4.3.......", "9...8.7.......7. 8...7.6.......6. 6...5.4.......4. 7..6..4.7.......", "0..0..8.0..5..7.", "x...x...x...x...", FUNK, "x.xx..x.x.xx..x.", TRUMPET, STRINGS),
        new Tune(150, 70, false, 0.10f, SKA, "Bb Gm Cm F7", "Eb F7 Bb Gm", "4.4.4.5.4.2..... 5.5.5.6.5.4..... 3.3.3.4.3.1..... 1.2.3.4.6.......", "7...7.6.5...3... 8...8.7.6...4... 7.6.5.4.2...4... 5...4...2.......", "0...3...5...3...", "....x.......x...", ORGAN, "..x...x...x...x.", BRASS, CLARINET),
        new Tune(114, 62, true, 0.08f, FUNKY, "Dm7 G7 Dm7 G7", "Bb C Dm7 A7", "0..2..3.4..3..0. ..2.3.2.0....... 0..2..3.4..6..7. 6.4.3.2.0.......", "5..5..4.5....... 6..6..5.6....... 7..6..4.2..3..4. 4..3..2.1.......", "0..0...8.70.5.7.", "x..x..x...x..x..", CLAV, "x.x..xx.x..x.xx.", SAX, TRUMPET),
        new Tune(140, 60, false, 0.06f, SOUL, "C Am F G", "F G Em Am", "2.2...4...2.1.0. 5.5...4...2..... 3.3...5...3.2.1. 4...3...2...1...", "5...6.7.....7.5. 4...5.6.....6.4. 2...4.6...4.2... 2.1.0...0.2.4...", "0...0.3.5...5.3.", "x.....x.x.......", PIANO, "x...x...x...x...", SAX, STRINGS),
        new Tune(122, 69, true, 0.02f, LATIN, "Am Dm E7 Am", "F G C E7", "4.4..4.5..4.2... 3.3..3.4..3.1... 1.1..1.2..1.4... 0.....2.4.......", "7..7.6.5..4.5... 6..6.5.4..3.4... 7..6.4.2..4..... 4..3..1..4......", "0.....5...8...0.", "x.......x.....x.", PIANO, "x.x..x.x..x.x..x", FLUTE, BRASS),
        new Tune(128, 65, true, 0f, DISCO, "Fm7 Db Ab Eb", "Bbm7 Db Eb Fm", "4...4.3.4...7... 5...5.4.5...7... 4...4.2.4...6... 6...5.4.3.......", "3..3..5...3.2.0. 5..5..7...5.4.2. 6..6..8...6.5.4. 7.....7.7.......", "0.8.0.8.0.8.0.8.", "x...x...x...x...", CLAV, "..x...x...x..xx.", STRINGS, ORGAN),
        new Tune(134, 63, false, 0.12f, SOUL, "Eb Ab Bb7 Eb", "Ab Eb F7 Bb7", "0.0.2...4.4.5... 5.5.7...5.3..... 4.4.6...4.3.1... 2...1...0.......", "7...5...7...5.3. 4...2...4...2.0. 5..5..4..5...... 6.5.4.3.1.......", "0...5...3...5.7.", "x..x..x.x.......", ORGAN, "..x...x...x...x.", TRUMPET, CLARINET),
        new Tune(118, 71, true, 0.09f, FUNKY, "Bm7 E7 Bm7 F#7", "G A Bm7 F#7", "0...0.3.4...3... 6..4..3...2..... 0...0.3.4...6... 7..6..4.........", "4..5..4...2..... 5..6..5...3..... 7...6.4...3.2... 1.......4.......", "0.....0..7.8..5.", "x.....x...x.....", KEYS, "x.....x...x..x..", SAX, VIBES),
    };
    private static final int[] SCALE = {0, 2, 4, 5, 7, 9, 11}, SCALE_MINOR = {0, 2, 3, 5, 7, 8, 10};
    /** Which tunes belong to which place: village mill lake houses town forest hut snow gorge tunnel lemon harbour sea. */
    private static final int[][] PLACE = {{0, 3, 6}, {6, 1, 3}, {4, 0, 2}, {3, 1, 5}, {5, 7, 2}, {7, 2, 4}, {6, 1, 0}, {5, 3, 7}, {2, 4, 6}, {7, 2}, {4, 1, 3}, {2, 0, 1}, {0, 5, 3}};
    private Tune tune;
    private int playing = -1, before = -1, turn, there = -1, bar, step, was = -1;
    private double wait = 0.4;
    private int odd = 7;

    private float roll() { odd = odd * 1103515245 + 12345; return (odd >>> 8 & 0xffff) / 65536f; }

    /** A step of the tune's scale; on the beat it moves to the nearest note of the chord. */
    private int pitch(int s, int[] on) {
        int m = tune.root + (tune.minor ? SCALE_MINOR : SCALE)[s % 7] + 12 * (s / 7), best = m, far = 99;
        if (on == null) return m;
        for (int i = 1; i < on.length; i++) for (int o = -12; o <= 36; o += 12) { int q = Math.abs(on[i] + o - m); if (q < far) { far = q; best = on[i] + o; } }
        return far <= 2 ? best : m;
    }

    private float duck = 1, up;
    /** Another tune of this place, never the one that was just played. */
    private void next() {
        int[] l = PLACE[land % 13]; int k = playing;
        if (busy == 2 || busy == 3) k = busy == 2 || playing != 0 ? 0 : 6; else for (int i = 0; i < l.length; i++) { int c = l[(turn + i) % l.length]; if (c != playing) { k = c; turn += i + 1; break; } }
        playing = k; tune = TUNES[k]; bar = step = 0;
        int major = (tune.root + (tune.minor ? 3 : 0)) % 12; key = major > 6 ? major - 12 : major;
    }

    /** One sixteenth. The arrangement changes every four bars: groove, melody, the riders' own lines, second part with brass, a break, and all of it. */
    private void beat() {
        int b = busy; boolean special = b == 2 || b == 3, whole = was == 2 || was == 3;
        if (tune == null || special != whole || special && b != was || !special && land != there && step == 0 && bar % 4 == 0 || bar >= 56) { next(); there = land; }
        was = b;
        int part = bar / 4 % 7;                                              // 0 groove, 1 melody, 2 riders, 3 second part, 4 break, 5 melody, 6 all
        if (b == 2) part = new int[]{1, 3, 5, 6}[bar / 4 % 4]; if (b == 3 && part == 0) part = 1;
        boolean second = part == 3 || part == 6;
        int[] c = (second ? tune.b : tune.a)[bar % 4];
        float soft = (0.62f + 0.04f * roll()) * duck;
        if (b == 4) { dark(c, soft * 1.5f); count(); return; }
        up += ((lift > 0.5f ? 1 : 0) - up) * 0.5f;
        if (up > 0.5f) { air(c, soft); count(); return; }
        if (landed) { landed = false; voice(CRASH, 0.30f * soft, 1, 0.2f, 9, 0.2f); }
        boolean go = b != 0;
        float full = go ? 1 : 0.8f; if (!go) soft *= 1.35f;
        // Bass and chords.
        char q = tune.bass.charAt(step);
        if (q != '.' && (go || step % 8 == 0 || step == 6)) { int n = c[0] + (q == '5' ? 7 : q == '7' ? 10 : q == '8' ? 12 : q == '3' ? c[2] % 12 - c[1] % 12 == 3 || (c[2] - c[1] + 24) % 12 == 3 ? 3 : 4 : 0); tone(tune.style == SKA || tune.style == LATIN ? BASS : SLAP, n + (n < 32 ? 12 : 0), 0.33f * soft * (go ? 1 : 0.75f), 0, 0.10f + (tune.style == SKA ? 0.12f : 0.04f)); }
        if (tune.hits.charAt(step) == 'x' && (part != 4 || !go)) for (int i = 1; i < 5; i++) tone(tune.comp, c[i], (tune.comp == FUNK || tune.comp == CLAV ? 0.085f : tune.comp == ORGAN ? 0.060f : 0.080f) * soft * (step % 4 == 0 ? 1.1f : 0.9f) * full, -0.35f + 0.08f * i, tune.comp == ORGAN ? 0.06f : tune.comp == KEYS ? 0.3f : 0.09f);
        if (go && (part == 3 || part >= 5) && step == 0) for (int i = 2; i < 5; i++) tone(STRINGS, c[i] + 12, 0.045f * soft, 0.15f * i, tune.sixteenth * 14);
        // Brass answers in the second part.
        if (go && (second || part == 4 && bar % 4 == 3) && tune.lead != BRASS && (bar % 2 == 1 ? step == 6 || step == 8 || step == 14 : step == 10)) for (int i = 1; i < 5; i += 1) tone(BRASS, c[i], 0.075f * soft, 0.4f, 0.07f);
        // The melody.
        int s = (second ? tune.sb : tune.sa)[bar % 4 * 16 + step];
        if (go && s >= 0 && (part == 1 || part == 3 || part >= 5)) {
            int l = part == 5 || part == 3 ? tune.second : tune.lead, m = pitch(s, step % 4 == 0 ? c : null) + (l == STRINGS || l == FLUTE || l == VIBES ? 12 : 0); float v = l == STRINGS ? 0.12f : l == ORGAN ? 0.13f : l == BRASS ? 0.17f : l == VIBES ? 0.19f : 0.18f;
            int len = 1; while (len < 6 && step + len < 16 && (second ? tune.sb : tune.sa)[bar % 4 * 16 + step + len] < 0) len++;
            while (m > 86) m -= 12;
            tone(l, m, v * soft, 0.12f, tune.sixteenth * len * 0.75f);
            if (part == 6) tone(tune.second, m - (m > 72 ? 12 : 0), v * 0.6f * soft, -0.2f, tune.sixteenth * len * 0.75f);
        }
        people(c, soft * (part == 2 || part == 0 ? 0.95f : 0.45f), !go ? 2 : part == 2 ? 3 : part == 0 ? 1 : b == 2 ? 2 : 1, bar / 8);
        drums(go, part, soft);
        count();
    }
    private void count() { if (++step >= 16) { step = 0; bar++; } }
    private void drums(boolean go, int part, float soft) {
        int y = tune.style; boolean last = bar % 4 == 3, back = step == 4 || step == 12;
        if (!go) { if (step == 0 || step == 10 || y == DISCO && step % 4 == 0) voice(BOOM, 0.32f * soft, 1, 0, 9, 0.02f); if (step % 4 == 2 || y == SKA && step % 4 == 0) voice(TICK, 0.08f * soft, 1, -0.2f, 9, 0.05f); if (back) voice(SNAP, 0.15f * soft, 1, 0.1f, 9, 0.2f); return; }
        if (tune.kick.charAt(step) == 'x') voice(BOOM, 0.46f * soft, 1, 0, 9, 0.02f);
        boolean fill = last && step >= 12;
        if (back && !fill || y == SOUL && step % 4 == 0 && !fill) voice(SNARE, (back ? 0.36f : 0.22f) * soft, 1 + 0.01 * roll(), 0.05f, 9, 0.12f);
        if (back && y == DISCO || back && part == 4) voice(CLAP, 0.26f * soft, 1, -0.05f, 9, 0.15f);
        if (y == FUNKY && (step == 7 || step == 9 || step == 15) && roll() < 0.7f) voice(SNARE, 0.07f * soft, 1.02, 0.05f, 9, 0.05f);
        if (y == DISCO) { if (step % 4 == 2) voice(OPEN, 0.17f * soft, 1, -0.25f, 0.11f, 0.03f); else voice(TICK, (step % 2 == 0 ? 0.11f : 0.06f) * soft, 1, -0.25f, 9, 0.02f); }
        else if (y == SKA) { if (step % 4 == 2) voice(TICK, 0.17f * soft, 1, -0.25f, 9, 0.02f); }
        else if (step % 2 == 0 || y == FUNKY) voice(TICK, (step % 4 == 0 ? 0.13f : step % 2 == 0 ? 0.10f : 0.05f) * soft * (0.9f + 0.2f * roll()), 1, -0.25f, 9, 0.02f);
        if (y == SOUL && step % 4 == 2 || part >= 5 && back) voice(TAMB, 0.13f * soft, 1, 0.35f, 9, 0.05f);
        if (y == LATIN || part == 4) { String g = "x..x.xx.x..xx.x."; if (g.charAt(step) == 'x') voice(CONGA, 0.20f * soft, step % 8 < 4 ? 1.12 : step == 14 ? 0.8 : 0.94, 0.4f, 9, 0.06f); }
        if ((y == LATIN || part == 6) && (step == 0 || step == 3 || step == 6 || step == 10 || step == 12)) voice(COW, 0.07f * soft, 1.1, -0.4f, 9, 0.04f);
        if (fill) voice(step == 12 ? SNARE : TOM, 0.36f * soft, step == 13 ? 1.3 : step == 14 ? 1.1 : step == 15 ? 0.9 : 1, (step - 13.5f) * 0.25f, 9, 0.08f);
        if (step == 0 && bar % 8 == 0 && bar > 0) voice(CRASH, 0.20f * soft, 1, 0.25f, 9, 0.12f);
    }
    private boolean landed;
    /** While the bus is in the air there is nothing below: strings, and a bright line that climbs. */
    private void air(int[] c, float soft) {
        landed = true;
        if (step == 0) for (int i = 1; i < 5; i++) tone(STRINGS, c[i] + 12, 0.075f * soft, -0.4f + 0.2f * i, tune.sixteenth * 15);
        if (step % 2 == 0) { int i = step / 2 % 8, n = i < 5 ? i : 8 - i; tone(VIBES, c[1 + n % 4] + 12 + 12 * (n / 4), 0.10f * soft, 0.3f * (float) Math.sin(step), 0.5f); }
        if (step % 4 == 2) voice(TICK, 0.06f * soft, 1.1, 0, 9, 0.2f);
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
        voice(what, loud * (what < LEVEL.length ? LEVEL[what] : what == BUMP ? 0.75f : 0.40f), pitch, pan, 9, what == HELP || what == MATCH || what == WASH || what == BELL ? 0.35f : 0.10f);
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
            if (wait <= 0) { wait += 0; beat(); wait += (busy == 2 ? 0.11 : busy == 4 ? 0.16 : tune.sixteenth) * (step % 2 == 1 ? 1 + tune.swing : 1 - tune.swing); }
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
