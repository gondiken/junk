package trip.audio;

/**
 * All sound. Doors, paper and the like are recordings, and so is every note of the band (assets/sound-credits.txt); the tunes were written for
 * the game and are played while it runs. Everybody on the bus adds an instrument and a line of their own, so each journey sounds like the
 * people on it. People also mumble on their instrument.
 * render is called from the sound thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int TAP = 0, PAPER = 1, HORN = 2, PUNCH = 3, SIT = 4, PICK = 5, NO = 6, HELP = 7, WASH = 8, RUB = 9, CRANK = 10, ENGINE = 11, ROPE = 12, CHALK = 13, STAMP = 14, SNOW = 15, MEH = 16, BELL = 17, DOOR = 18, WAVE = 19, MATCH = 20, BUMP = 21, WHEE = 22, TOM0 = 30;
    private static final int KICK = 23, SNARE = 24, CLAP = 25, HAT = 26, OPEN = 27, TAMB = 28, CRASH = 29, TOM = 30, CONGA = 31, COW = 32, RIM = 33, SNAP = 34, SHAKE = 35, DRIP = 36;
    /** The instruments, in the order of art/sounds.py. Nothing is played higher than TOP: up there it turns shrill. */
    private static final int BASS = 1, NYLON = 2, ELECTRIC = 3, PIANO = 4, ORGAN = 5, SAX = 6, TROMBONE = 7, TRUMPET = 8, CLARINET = 9, BASSOON = 10, TUBA = 11, HORNS = 12, CELLO = 13, HARP = 14, STEEL = 15, CONTRABASS = 16, HARMONIUM = 17;
    private static final int[] TOP = {0, 55, 72, 72, 74, 72, 74, 67, 72, 72, 64, 57, 65, 64, 72, 72, 57, 70};
    private static final float[] LEVEL = {0.5f, 0.35f, 0.42f, 0.6f, 0.5f, 0.45f, 0.45f, 0.42f, 0.42f, 0.35f, 0.5f, 0.5f, 0.35f, 0.45f, 0.55f, 0.4f, 0.5f, 0.28f, 0.4f, 0.4f, 0.30f};

    /** Up in the air: 1 thins the music out until she lands. */
    public volatile float lift;
    public volatile boolean on = true, music = true;
    /** Another app is playing: its music goes first. */
    public volatile boolean otherMusic;
    public volatile boolean awake = true;

    private volatile short[][] data = new short[0][];
    private float[] note = new float[0];
    private int[] group = new int[0];
    private static final int FILE_RATE = 24000;

    private static int word(byte[] b, int o) { return b[o] & 255 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | b[o + 3] << 24; }

    /** Takes assets/sounds.bin. */
    public void load(byte[] b) {
        int n = word(b, 0), at = 4 + n * 12;
        short[][] d = new short[n][];
        float[] m = new float[n];
        int[] g = new int[n];
        for (int i = 0; i < n; i++) {
            d[i] = new short[word(b, 4 + i * 12)];
            m[i] = word(b, 8 + i * 12) / 100f;
            g[i] = word(b, 12 + i * 12);
            for (int k = 0; k < d[i].length; k++, at += 2) d[i][k] = (short) (b[at] & 255 | b[at + 1] << 8);
        }
        note = m;
        group = g;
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

    /** Who is on board (a bit each), where the bus is, and how lively it is: 0 thinking, 1 driving, 2 the last dance, 3 the first page, 4 in the dark, 5 somebody talks, 6 somebody plays, and the band waits. */
    public void band(int riders, int land, int busy) { this.riders = riders; this.land = land; this.busy = busy; }

    private int spoken;
    /** One syllable of somebody's voice, on their own instrument. */
    public void say(int who, int syllable) {
        int[] v = VOICE[who < VOICE.length ? who : 0];
        if (who == GOAT) { if (syllable % 6 == 0) play(MEH, 0.8f, 0.95f + 0.02f * (syllable % 5), 0); return; }
        // Five notes that fit every chord of the tune, going up and down as talk does.
        int[] step = {0, 2, 4, 2, 7, 4, 9, 7};
        spoken = spoken + 3 + syllable % 3;
        int n = v[1] + (key + 12 - v[1] % 12) % 12 + step[(spoken + who) & 7];
        while (n > v[1] + 12 || n > TOP[v[0]]) n -= 12;
        play(100 + v[0], 0.20f, n, 0.1f);
    }
    /** Somebody plays or hums a note on their own instrument, in the key of the tune. */
    public void sing(int who, int midi) { if (who >= VOICE.length) return; int v = VOICE[who][0], n = midi + key; while (n > TOP[v]) n -= 12; play(200 + v, 0.42f, n, 0.1f); }

    // ---- Voices ------------------------------------------------------------------------------------------------------------------------

    private static final int VOICES = 64;
    private final short[][] vData = new short[VOICES][];
    private final double[] vAt = new double[VOICES], vStep = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES], vEcho = new float[VOICES], vNow = new float[VOICES], vOut = new float[VOICES], vFrom = new float[VOICES], vShake = new float[VOICES], vTurn = new float[VOICES];
    private final int[] vLeft = new int[VOICES], vAge = new int[VOICES];

    /** from: half tones away from the note at which a player slides into it. late: seconds until it starts. */
    private void voice(int s, float loud, double pitch, float pan, float hold, float echo, float from, float shake, float late) {
        if (s >= data.length) return;
        int free = -1;
        double most = -1;
        for (int i = 0; i < VOICES; i++) {
            if (vData[i] == null) { free = i; break; }
            double done = vAt[i] / vData[i].length;
            if (done > most) { most = done; free = i; }
        }
        vStep[free] = pitch * FILE_RATE / RATE;
        vAt[free] = -late * RATE * vStep[free];
        double a = (pan + 1) * Math.PI / 4;
        vL[free] = loud * (float) Math.cos(a) * 1.3f / 32768;
        vR[free] = loud * (float) Math.sin(a) * 1.3f / 32768;
        vEcho[free] = echo;
        vNow[free] = 1;
        vLeft[free] = (int) ((hold + late) * RATE);
        vOut[free] = 1 / (0.12f * RATE);
        vFrom[free] = from; vShake[free] = shake; vTurn[free] = 1; vAge[free] = 0;
        vData[free] = data[s];
    }
    private void voice(int s, float loud, double pitch, float pan, float hold, float echo) { voice(s, loud, pitch, pan, hold, echo, 0, 0, 0); }

    private int near(int in, float midi) { int best = -1; float far = 99; for (int i = 0; i < group.length; i++) if (group[i] == in && Math.abs(note[i] - midi) < far) { far = Math.abs(note[i] - midi); best = i; } return best; }
    /** A note of an instrument, from the recording that is nearest to it. */
    private void tone(int in, float midi, float loud, float pan, float hold, float late) {
        int best = near(in, midi);
        boolean blown = in >= SAX && in <= CELLO;
        if (best >= 0) voice(best, loud, Math.pow(2, (midi - note[best]) / 12.0), pan, hold, in == BASS ? 0.04f : 0.16f, blown ? -0.35f - 0.5f * roll() : 0, blown && hold > 0.3f ? 0.22f : 0, late);
    }

    // ---- The tunes -------------------------------------------------------------------------------------------------------------------------

    private static final int GOAT = 13;
    /** Everybody's instrument, their lowest note, and two bars of theirs: a step of the chord for each sixteenth, . for none. Index as in story.txt. */
    private static final int[][] VOICE = {
        {BASSOON, 45}, {CLARINET, 53}, {HARMONIUM, 52}, {TRUMPET, 55}, {STEEL, 50}, {NYLON, 52}, {CONTRABASS, 40}, {PIANO, 52}, {CELLO, 45}, {HARP, 52}, {CLARINET, 53}, {ELECTRIC, 52}, {PIANO, 55}, {TUBA, 38}, {STEEL, 48}, {CONTRABASS, 38}, {HARMONIUM, 50},
        {TROMBONE, 46}, {CLARINET, 53}, {HARP, 53}, {PIANO, 55}, {TUBA, 38}, {CLARINET, 52}, {CELLO, 45}, {NYLON, 55}, {ELECTRIC, 52}, {BASSOON, 45}, {SAX, 52}, {HARP, 53}};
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
        new Tune(126, 64, true, 0.03f, DISCO, "Em7 G C D", "C D Bm7 Em7", "7.7.6.4...4.6... 7..7..6.4....... 5.5.4.2...2.4... 6..6..4.3.......", "9...8.7.......7. 8...7.6.......6. 6...5.4.......4. 7..6..4.7.......", "0..0..8.0..5..7.", "x...x...x...x...", ELECTRIC, "x.xx..x.x.xx..x.", TRUMPET, SAX),
        new Tune(150, 70, false, 0.10f, SKA, "Bb Gm Cm F7", "Eb F7 Bb Gm", "4.4.4.5.4.2..... 5.5.5.6.5.4..... 3.3.3.4.3.1..... 1.2.3.4.6.......", "7...7.6.5...3... 8...8.7.6...4... 7.6.5.4.2...4... 5...4...2.......", "0...3...5...3...", "....x.......x...", ORGAN, "..x...x...x...x.", TROMBONE, SAX),
        new Tune(114, 62, true, 0.08f, FUNKY, "Dm7 G7 Dm7 G7", "Bb C Dm7 A7", "0..2..3.4..3..0. ..2.3.2.0....... 0..2..3.4..6..7. 6.4.3.2.0.......", "5..5..4.5....... 6..6..5.6....... 7..6..4.2..3..4. 4..3..2.1.......", "0..0...8.70.5.7.", "x..x..x...x..x..", ELECTRIC, "x.x..xx.x..x.xx.", SAX, TROMBONE),
        new Tune(140, 60, false, 0.06f, SOUL, "C Am F G", "F G Em Am", "2.2...4...2.1.0. 5.5...4...2..... 3.3...5...3.2.1. 4...3...2...1...", "5...6.7.....7.5. 4...5.6.....6.4. 2...4.6...4.2... 2.1.0...0.2.4...", "0...0.3.5...5.3.", "x.....x.x.......", PIANO, "x...x...x...x...", SAX, CLARINET),
        new Tune(122, 69, true, 0.02f, LATIN, "Am Dm E7 Am", "F G C E7", "4.4..4.5..4.2... 3.3..3.4..3.1... 1.1..1.2..1.4... 0.....2.4.......", "7..7.6.5..4.5... 6..6.5.4..3.4... 7..6.4.2..4..... 4..3..1..4......", "0.....5...8...0.", "x.......x.....x.", NYLON, "x.x..x.x..x.x..x", CLARINET, TRUMPET),
        new Tune(128, 65, true, 0f, DISCO, "Fm7 Db Ab Eb", "Bbm7 Db Eb Fm", "4...4.3.4...7... 5...5.4.5...7... 4...4.2.4...6... 6...5.4.3.......", "3..3..5...3.2.0. 5..5..7...5.4.2. 6..6..8...6.5.4. 7.....7.7.......", "0.8.0.8.0.8.0.8.", "x...x...x...x...", NYLON, "..x...x...x..xx.", TROMBONE, SAX),
        new Tune(134, 63, false, 0.12f, SOUL, "Eb Ab Bb7 Eb", "Ab Eb F7 Bb7", "0.0.2...4.4.5... 5.5.7...5.3..... 4.4.6...4.3.1... 2...1...0.......", "7...5...7...5.3. 4...2...4...2.0. 5..5..4..5...... 6.5.4.3.1.......", "0...5...3...5.7.", "x..x..x.x.......", ORGAN, "..x...x...x...x.", TRUMPET, TROMBONE),
        new Tune(118, 71, true, 0.09f, FUNKY, "Bm7 E7 Bm7 F#7", "G A Bm7 F#7", "0...0.3.4...3... 6..4..3...2..... 0...0.3.4...6... 7..8..4.........", "4..5..4...2..... 5..6..5...3..... 7...6.4...3.2... 1.......4.......", "0.....0..7.8..5.", "x.....x...x.....", PIANO, "x.....x...x..x..", SAX, ELECTRIC),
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

    /** How far down an instrument takes the tune, so that all of it stays warm. */
    private int down(int in) { int top = 0; for (int i = 0; i < 64; i++) top = Math.max(top, Math.max(tune.sa[i], tune.sb[i])); int o = 0; while (pitch(top, null) - o > TOP[in]) o += 12; return o; }

    /** One sixteenth. A song: a groove, its verse twice, its chorus, a rider alone, verse, chorus with everybody, and a break that leads on. One tune at a time: whoever plays it, the
     * others only answer in its gaps. The beat never stops, also while people think or talk; then the tune waits, and the band plays more softly. */
    private void beat() {
        int b = busy; boolean special = b == 2 || b == 3, whole = was == 2 || was == 3;
        if (tune == null || special != whole || special && b != was || !special && land != there && step == 0 && bar % 4 == 0 || bar >= 60) { next(); there = land; }
        was = b;
        int part = bar / 4; part = part == 0 ? 0 : part < 8 ? part : 1 + (part - 8) % 7;   // 0 groove, 1 2 verse, 3 chorus, 4 a rider, 5 verse, 6 chorus, 7 break
        if (b == 2) part = new int[]{1, 3, 5, 6}[bar / 4 % 4]; if (b == 3 && part == 0) part = 1;
        boolean second = part == 3 || part == 6;
        int[] c = (second ? tune.b : tune.a)[bar % 4];
        float soft = (0.60f + 0.04f * roll()) * duck;
        if (b == 6) { count(); return; }
        if (b == 4) { dark(c, soft * 2.2f); count(); return; }
        up += ((lift > 0.5f ? 1 : 0) - up) * 0.5f;
        if (up > 0.5f) { air(c, soft); count(); return; }
        if (landed) { landed = false; voice(CRASH, 0.24f * soft, 1, 0.2f, 9, 0.1f); voice(KICK, 0.6f * soft, 1, 0, 9, 0); }
        boolean go = b != 0 && b != 5, talk = b == 5;
        if (talk) soft *= 0.55f; else if (!go) soft *= 0.8f;
        // Bass and chords.
        char q = tune.bass.charAt(step);
        if (q != '.') { int n = c[0] + (q == '5' ? 7 : q == '7' ? seventh(c) : q == '8' ? 12 : q == '3' ? (c[2] - c[1] + 24) % 12 == 3 ? 3 : 4 : 0); tone(BASS, n, 0.62f * soft * (step % 4 == 0 ? 1.05f : 0.9f), 0, tune.sixteenth * (tune.style == SKA || tune.style == SOUL ? 2.2f : 1.4f), 0); }
        if (tune.hits.charAt(step) == 'x' && (part != 7 || bar % 4 < 2)) {
            boolean guitar = tune.comp == NYLON || tune.comp == ELECTRIC, held = tune.comp == PIANO;
            for (int i = 1; i < 5; i++) tone(tune.comp, c[i], (tune.comp == ORGAN ? 0.075f : 0.115f) * soft * (step % 4 == 0 ? 1.1f : 0.85f + 0.1f * roll()), -0.40f + 0.06f * i, held ? tune.sixteenth * 1.8f : tune.sixteenth * 0.8f, guitar ? 0.007f * i : 0);
        }
        // The tune. In the second verse and the last chorus another horn joins below it; the last note before a gap is held.
        int s = (second ? tune.sb : tune.sa)[bar % 4 * 16 + step];
        boolean sung = go ? part != 0 && part != 4 && part != 7 : !talk && (part == 1 || part == 3 || part == 5);
        if (s >= 0 && sung) {
            int l = !go ? NYLON : part == 3 || part == 5 ? tune.second : tune.lead, m = pitch(s, step % 4 == 0 ? c : null);
            int len = 1; while (len < 7 && step + len < 16 && (second ? tune.sb : tune.sa)[bar % 4 * 16 + step + len] < 0) len++;
            float v = (l == TROMBONE ? 0.72f : l == NYLON || l == ELECTRIC ? 0.56f : 0.47f) * soft * (step % 4 == 0 ? 1.06f : 0.92f), h = tune.sixteenth * (len == 1 ? 0.8f : len * 0.85f);
            tone(l, m - down(l), v, 0.10f, h, 0.004f * roll());
            if (go && (part == 2 || part == 6)) { int o = l == tune.second ? tune.lead : tune.second, k = pitch(Math.max(0, s - 2), c) - down(o); tone(o, k, v * 0.55f, -0.30f, h, 0.008f + 0.006f * roll()); }
        }
        // Horns answer in the gaps of the chorus.
        if (go && second && s < 0 && (bar % 4 == 1 || bar % 4 == 3) && (step == 12 || step == 14)) for (int i = 1; i < 4; i++) tone(i == 2 ? SAX : TROMBONE, c[i] > 66 ? c[i] - 12 : c[i], 0.15f * soft, 0.35f, step == 12 ? 0.07f : 0.13f, 0.003f * i);
        if (!talk && (part == 0 || part == 4)) people(c, soft);
        drums(go, talk, part, soft);
        count();
    }
    /** The seventh of a chord that is in the key. */
    private int seventh(int[] c) { for (int s : tune.minor ? SCALE_MINOR : SCALE) if ((c[0] + 10 - tune.root - s) % 12 == 0) return 10; for (int i = 1; i < 5; i++) if ((c[i] - c[0] - 10) % 12 == 0) return 10; return 11; }
    private void count() { if (++step >= 16) { step = 0; bar++; } }
    private void drums(boolean go, boolean talk, int part, float soft) {
        int y = tune.style; boolean back = step == 4 || step == 12, last = bar % 4 == 3, fill = go && last && step >= 12, breaks = part == 7 && go;
        if (tune.kick.charAt(step) == 'x' || breaks && step % 4 == 0) voice(KICK, 0.62f * soft, 1, 0, 9, 0);
        if (!go) { if (back) voice(talk ? RIM : SNAP, 0.26f * soft, 1, 0.1f, 9, 0.08f); if (step % 4 == 2) voice(HAT, 0.10f * soft, 1, -0.25f, 9, 0.02f); if (step % 2 == 0) voice(SHAKE, (step % 4 == 2 ? 0.10f : 0.05f) * soft, 1, 0.3f, 9, 0.02f); return; }
        if (back && !fill || y == SOUL && step % 4 == 0 && !fill) voice(y == LATIN ? RIM : SNARE, (back ? 0.48f : 0.27f) * soft, 1 + 0.01 * roll(), 0.05f, 9, 0.08f);
        if (back && (y == DISCO || part == 6 || breaks)) voice(CLAP, 0.30f * soft, 1, -0.05f, 9, 0.10f);
        if (y == FUNKY && (step == 7 || step == 9) && roll() < 0.7f) voice(SNARE, 0.08f * soft, 1.02, 0.05f, 9, 0.04f);
        if (y == DISCO) { if (step % 4 == 2) voice(OPEN, 0.22f * soft, 1, -0.25f, 0.10f, 0.02f); else if (step % 2 == 0) voice(HAT, 0.15f * soft, 1, -0.25f, 9, 0.02f); }
        else if (y == SKA) { if (step % 4 == 2) voice(HAT, 0.27f * soft, 1, -0.25f, 9, 0.02f); }
        else if (step % 2 == 0) voice(HAT, (step % 4 == 0 ? 0.21f : 0.15f) * soft * (0.9f + 0.2f * roll()), 1, -0.25f, 9, 0.02f);
        if (y == SOUL && step % 4 == 2 || part == 6 && back) voice(TAMB, 0.17f * soft, 1, 0.35f, 9, 0.04f);
        if (y == LATIN || breaks) { if ("x..x.xx.x..xx.x.".charAt(step) == 'x') voice(CONGA, 0.26f * soft, step % 8 < 4 ? 1.12 : step == 14 ? 0.8 : 0.94, 0.4f, 9, 0.05f); }
        if (fill) voice(step == 12 ? SNARE : TOM, 0.40f * soft, step == 13 ? 1.5 : step == 14 ? 1.25 : 1, (step - 13.5f) * 0.25f, 9, 0.06f);
        if (step == 0 && bar % 4 == 0 && (second(part) || part == 1)) voice(CRASH, 0.16f * soft, 1, 0.25f, 9, 0.08f);
    }
    private static boolean second(int part) { return part == 3 || part == 6; }
    private boolean landed;
    private int high;
    /** While the bus is in the air nothing is below: the horns hold a chord, a guitar runs up, and the drum rolls until she lands. */
    private void air(int[] c, float soft) {
        if (!landed) high = 0;
        landed = true;
        if (high % 16 == 0) for (int i = 1; i < 4; i++) tone(i == 2 ? SAX : TROMBONE, c[i] > 66 ? c[i] - 12 : c[i], 0.20f * soft, -0.3f + 0.2f * i, 1.0f, 0.004f * i);
        int n = high % 12, up = c[1 + n % 4] - 12 + 12 * (n / 4); while (up > TOP[NYLON]) up -= 12; tone(NYLON, up, 0.34f * soft, 0.3f * (float) Math.sin(high), 0.25f, 0);
        voice(SNARE, (0.05f + Math.min(0.16f, high * 0.010f)) * soft, 1.05, 0, 9, 0.06f);
        high++;
    }

    /** A passenger's own line; every four bars it is somebody else's turn. */
    private void people(int[] c, float soft) {
        int n = Integer.bitCount(riders), k = 0;
        if (n == 0) return;
        int first = (bar / 4 + turn) % n;
        for (int i = 0; i < 29; i++) {
            if ((riders >> i & 1) == 0 || k++ != first) continue;
            char q = LINE[i].charAt(bar % 2 * 16 + step);
            if (q == '.') return;
            int s = q - '0', m = c[1 + s % 4] + 12 * (s / 4), lo = VOICE[i][1], in = VOICE[i][0];
            while (m < lo) m += 12;
            while (m > lo + 17 || m > TOP[in]) m -= 12;
            tone(in, m, 0.40f * soft, (i % 5 - 2) * 0.14f, tune.sixteenth * 2.4f, 0.004f * roll());
            return;
        }
    }

    /** In the tunnel: long low notes, and water. */
    private void dark(int[] c, float soft) {
        if (step == 0 && bar % 2 == 0) { tone(CELLO, c[0] + 12, 0.42f * soft, -0.2f, 1.4f, 0); tone(PIANO, c[2] - 12, 0.30f * soft, 0.2f, 3, 0); }
        if (step == 8 && bar % 2 == 1) tone(HARP, c[1 + bar / 2 % 4], 0.22f * soft, 0.4f, 2, 0);
        if ((step == 5 || step == 14) && roll() < 0.45f) voice(DRIP, 0.14f, 0.8 + 0.4 * roll(), roll() - 0.5f, 9, 0.6f);
    }

    private void answer(int what, float loud, float pitch, float pan) {
        if (what >= 200) { tone(what - 200, pitch, loud, pan, 0.24f, 0); return; }
        // A mumble: each syllable slides up or down into its note.
        if (what >= 100) { int k = near(what - 100, pitch); if (k >= 0) voice(k, loud, Math.pow(2, (pitch - note[k]) / 12.0), pan, 0.07f + 0.05f * roll(), 0.10f, roll() < 0.5f ? -2.5f : 2, 0, 0); return; }
        if (what == HELP || what == WASH || what == MATCH) pitch *= Math.pow(2, key / 12.0);
        if (what == HELP || what == WASH) duck = Math.min(duck, 0.6f);
        voice(what, loud * (what < LEVEL.length ? LEVEL[what] : what == BUMP ? 0.75f : 0.40f), pitch, pan, 9, what == HELP || what == MATCH || what == WASH || what == BELL ? 0.22f : 0.08f);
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
                if ((vAge[v]++ & 31) == 0 && (vFrom[v] != 0 || vShake[v] != 0)) { float w = vAge[v] / (float) RATE; vTurn[v] = 1 + 0.0578f * (vFrom[v] * (float) Math.exp(-w * 32) + (w > 0.22f ? vShake[v] * Math.min(1, (w - 0.22f) * 5) * (float) Math.sin(w * 34) : 0)); }
                if (vAt[v] < 0) { vAt[v] += vStep[v]; vLeft[v]--; continue; }
                int i = (int) vAt[v];
                if (i + 1 >= d.length || vNow[v] <= 0) { vData[v] = null; continue; }
                float x = (float) (vAt[v] - i), s = (d[i] + (d[i + 1] - d[i]) * x) * vNow[v];
                if (--vLeft[v] < 0) vNow[v] -= vOut[v];
                vAt[v] += vStep[v] * vTurn[v];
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
