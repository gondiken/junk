package shine.audio;

import shine.gfx.Files;
import shine.sim.World;

/** All sound: recordings from assets/sounds.bin, and a band that plays the tunes written here. render runs on the audio thread, the rest is called by the game. */
public final class Sound {
    public static final int RATE = 48000, FROM = 32000;
    private String[] names; private float[][] rec; private float[] key, even;
    private static final int V = 56; private final float[][] d = new float[V][]; private final double[] pos = new double[V], step = new double[V]; private final float[] gl = new float[V], gr = new float[V], wet = new float[V]; private final byte[] kind = new byte[V];
    private static final int Q = 128; private final int[] qId = new int[Q]; private final float[] qGain = new float[Q], qPan = new float[Q], qRate = new float[Q], qIn = new float[Q]; private volatile int qHead; private volatile int qTail; private final double[][] due = new double[64][]; private double clock;
    private volatile boolean fxOn = true, musicOn = true, quiet; /** Another app plays music; ours then keeps silent. */ public volatile boolean otherMusic;
    private volatile int scene, land; private volatile boolean fresh; private volatile float heat; private float master, musicLevel, duck = 1, pump = 1; private int turn; private volatile int keyNow = 57;
    private final float[][] room = {new float[1187], new float[1601], new float[2053], new float[2411]}; private final int[] at = new int[4]; private final float[] damp = new float[4];

    public void load(Files f) {
        byte[] b = f.file("sounds.bin"); int o = 4, n = i32(b, 0); names = new String[n]; float[][] r = new float[n][]; key = new float[n]; even = new float[n];
        for (int i = 0; i < n; i++) { int l = i32(b, o); StringBuilder s = new StringBuilder(); for (int k = 0; k < l; k++) s.append((char) b[o + 4 + k]); o += 4 + l; int m = i32(b, o); key[i] = Math.round(Float.intBitsToFloat(i32(b, o + 4))); o += 8; float[] a = new float[m + 1]; for (int k = 0; k < m; k++) a[k] = (short) (b[o + k * 2] & 255 | b[o + k * 2 + 1] << 8) / 32768f; o += m * 2; names[i] = s.toString(); r[i] = a; double e = 0; int c = Math.min(m, FROM * 3 / 10); for (int k = 0; k < c; k++) e += a[k] * a[k]; even[i] = (float) Math.max(.45, Math.min(2.6, .17 / Math.sqrt(e / c + 1e-9))); }
        for (Tune t : TUNES) { t.li = id(t.lead); t.ai = id(t.arp); t.bi = id(t.bass); t.pi = id(t.pad); } for (int i = 0; i < DRUM.length; i++) DI[i] = id(DRUM[i]); rec = r;
    }
    private static int i32(byte[] b, int o) { return (b[o] & 255) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | b[o + 3] & 255; }
    private int id(String s) { for (int i = 0; i < names.length; i++) if (names[i].equals(s)) return i; throw new IllegalArgumentException(s); }

    public void on(boolean sound, boolean music) { fxOn = sound; musicOn = music; }
    public void quiet(boolean q) { quiet = q; }
    /** 0 menus, 1 a room, 2 running from the dark, 3 a great one, 4 the wall that tells. */
    public void scene(int s, int l) { if (s != scene || l != land) { scene = s; land = l; fresh = true; } }
    /** How dangerous it is just now, 0 to 1: the band adds players. */
    public void heat(float h) { heat = h; }

    // ---- What happens -------------------------------------------------------------------------------------------------
    private void play(String s, float gain, float pan, float rate, float in) { if (rec == null) return; int n = (qHead + 1) % Q; if (n == qTail) return; qId[qHead] = id(s); qGain[qHead] = gain; qPan[qHead] = pan; qRate[qHead] = rate; qIn[qHead] = in; qHead = n; }
    private float vary() { turn++; return 0.94f + 0.03f * (turn * 7 % 5); }
    /** A note of the tune that is playing: step n of its five friendliest. */
    private void ladder(String s, int n, float gain, float pan, float in) { int[] five = {0, 3, 5, 7, 10}; int k = keyNow + 12 + five[n % 5] + 12 * (n / 5); play(s, gain, pan, (float) Math.pow(2, (k - key[id(s)]) / 12.0), in); }
    private int streak; private double streakAt;
    public void on(int e, float k, float p) {
        if (rec == null) return;
        switch (e) {
            case World.THROW: play("throw", .55f, p, vary(), 0); break;
            case World.BOUNCE: ladder("bounce", 1 + (int) k * 2, .5f + .06f * k, p, 0); break;
            case World.HIT: play("hit", .5f + .08f * k, p, vary() * (.9f + .08f * k), 0); break;
            case World.FREE: if (clock - streakAt > 5) streak = 0; streakAt = clock; play("free", .55f, p, vary(), 0); ladder("glassy", streak, .42f, p, 0); ladder("glassy", streak + 2, .36f, p, .09f); streak = Math.min(9, streak + 1); break;
            case World.SECRET: play("free", .6f, p, 1, 0); for (int i = 0; i < 5; i++) ladder("celesta", i, .4f, p, .1f * i); break;
            case World.BACK: play("back", .32f, p, vary(), 0); break; case World.HURT: play("hurt", .9f, p, vary(), 0); break; case World.LAMP: play("lamp", .6f, p, 1, 0); ladder("bell", 2 + (int) k, .3f, p, .02f); break;
            case World.CLANG: play("clang", .55f * Math.max(.3f, k), p, vary(), 0); break; case World.STEAL: play("steal", .6f, p, 1, 0); break; case World.HOP: play("hop", .55f, p, vary(), 0); break; case World.SHARD: play("shard", k > 1 ? .6f : .4f, p, vary(), 0); break;
            case World.DOOR: play("door", .6f, p, 1, 0); break; case World.FALL: play("fall", .85f, p, 1, .12f); break; case World.STEP: play(turn++ % 2 == 0 ? "step_a" : "step_b", .16f, p, vary(), 0); break; case World.PASS: play("throw", .4f, p, 1.25f, 0); ladder("glassy", 4, .28f, p, 0); break;
            case World.RING: play("bell", .55f, p, .75f, 0); break; case World.SLAM: play("slam", .85f * k, p, vary(), 0); break; case World.GUARD: play("guard", .6f, p, 1, 0); break; case World.CALL: play("back", .4f, 0, 1.4f, 0); break; case World.OUT: play("out", .45f, p, 1, 0); break;
            case World.DRY: play("clang", .16f, p, 1.5f, 0); break; case World.TURN: play("turn", .45f, p, 1, 0); break; case World.KNEEL: play("big", .85f, 0, 1, 0); for (int i = 0; i < 8; i++) ladder("celesta", i, .35f, 0, .15f + .09f * i); break; case World.BREAK: play("break", .5f, p, vary(), 0); break; case World.HOVER: play("hover", .7f, p, 1, 0); break;
            case World.PLATE: play("plate", .7f, p, .7f, 0); break; case World.MANY: for (int i = 0; i < k + 1; i++) ladder("fm", i + 1, .3f, p, .05f * i); break; case World.HEAL: ladder("celesta", 3, .4f, p, .1f); ladder("celesta", 6, .4f, p, .2f); break; case World.RISE: play("rise", .45f, p, vary(), 0); break;
            case World.NET: play("net", .7f, p, 1, 0); break; case World.TOLL: play("toll", .65f, p, 1, 0); break; case World.DASH: play("dash", k > 0 ? .75f : .35f, p, k > 0 ? 1 : 1.5f, 0); break; case World.HANDHIT: play("hit", .8f, p, .7f, 0); play("break", .4f, p, 1.2f, .03f); break;
            case World.DAY: play("free", .4f, p, .8f, 0); for (int i = 0; i < 4; i++) ladder("fm", i * 2, .3f, p, .08f * i); break;
            case 100: for (int i = 0; i < 6; i++) ladder("celesta", i, .38f, 0, .07f * i); play("big", .35f, 0, 1.3f, 0); break; case 101: play("big", .55f, 0, 1.15f, 0); for (int i = 0; i < 6; i++) ladder("celesta", 2 + i, .38f, 0, .1f * i); break;
            case 102: play("toll", .5f, 0, .8f, 0); break; case 103: play("tap", .6f, 0, 1, 0); break; default:
        }
    }

    // ---- The band -----------------------------------------------------------------------------------------------------
    /** One tune: speed, key, the chords (steps of the scale, one a bar), and lines in sixteenths. */
    private static final class Tune {
        final int bpm, root; final int[] scale; final String chords, drums, bassLine, arpLine; final String[] song; final String lead, arp, bass, pad; int li, ai, bi, pi; final float swing;
        Tune(int bpm, int root, int[] scale, String chords, String drums, String bassLine, String arpLine, String a, String b, String lead, String arp, String bass, String pad, float swing) { this.bpm = bpm; this.root = root; this.scale = scale; this.chords = chords; this.drums = drums; this.bassLine = bassLine; this.arpLine = arpLine; song = new String[]{a, b}; this.lead = lead; this.arp = arp; this.bass = bass; this.pad = pad; this.swing = swing; }
    }
    private static final int[] MIN = {0, 2, 3, 5, 7, 8, 10}, DOR = {0, 2, 3, 5, 7, 9, 10}, MAJ = {0, 2, 4, 5, 7, 9, 11}, MIX = {0, 2, 4, 5, 7, 9, 10}, PHR = {0, 1, 4, 5, 7, 8, 10};
    /** Drums, a letter each: kick, electric kick, snare, fat snare, clap, hat, electric hat, open hat, frame drum, darbuka, conga, short conga, cajon, shaker, tambourine, clave, tom, rim. */
    private static final String LETTER = "kKsScthofdgmjxbvyr"; private static final String[] DRUM = {"kick", "kick2", "snare", "snare2", "clap", "hat", "hat2", "open", "frame", "dar", "conga", "cmute", "cajon", "shake", "tamb", "clave", "tom", "rim", "crash", "riser"}; private static final int[] DI = new int[20]; private static final float[] LOUD = {.62f, .6f, .36f, .4f, .34f, .13f, .12f, .15f, .5f, .3f, .28f, .22f, .5f, .11f, .16f, .15f, .4f, .2f, .22f, .16f};
    // Four rows of drums: they come in one after another as it gets more dangerous.
    private static final Tune[] TUNES = {
        // menus
        new Tune(112, 57, DOR, "1 4 1 5 6 4 1 5", "k...k...k...k.../....c.......c.../x.xxx.xxx.xxx.xx/..o...o...o...o.", "1..1..1.5..1..8.", "1.3.5.3.8.5.3.5.", "8...7.5...3.5...7...5.3.1.......", "3.5.7...8...7.5.3...4.5...2.....", "kalimba", "marimba", "bass", "fm", .06f),
        new Tune(118, 60, MIX, "1 7 4 1 1 7 4 5", "k...k...k...k.../....s..r....s.../t.t.t.t.t.t.t.t./..b...b...b...b.", "1.1...5.1.1.8.5.", "8..5..3.8..5..3.", "5...6.5.3...5...8...6.5.........", "3.3.5.6...5.3...1...2.3...5.....", "steel", "kalimba", "bass", "pluck", 0),
        // the harbour
        new Tune(122, 57, DOR, "1 1 4 5 1 1 6 7", "f.....f...f...../....c.......c.../x.xxx.xxx.xxx.xx/..d.d..d..d.d.dd", "1..1..5.1..1.75.", "1.5.8.5.1.5.7.5.", "5.5.7.8...7.5.3.4...3.1.........", "8...8.7.5.7.8...5...4.3.1.......", "marimba", "pluck", "bass", "handpan", 0),
        new Tune(126, 52, MIN, "1 6 7 1 1 6 7 5", "k...k...k...k.../....c.......c.../..h...h...h...h./x.x.xx.xx.x.xx.x", "..11..11..11..18", "8.5.3.5.8.5.3.5.", "1.3.5...5.6.5...3.4.3...1.......", "8.7.5...3.5.7...8...7.5.........", "glassy", "muted", "bass", "fm", 0),
        // the river
        new Tune(128, 62, DOR, "1 7 4 1 1 7 4 5", "j..j..j...j...../....s.......s..s/xxxxxxxxxxxxxxxx/..g..g....g.gg..", "1..1.5..1..1.7..", "1.3.5.8.5.3.1.3.", "8..7..5.3..4..5.8..7..5.........", "3..4..5.7..5..3.1..3..4.5.......", "koto", "kalimba", "bass", "handpan", 0),
        new Tune(120, 59, MIN, "1 4 6 5 1 4 6 7", "k.....k...k...../....S.......S.../t.ttt.ttt.ttt.tt/m.gm.gm.m.gm.g.m", "1...1.8...1.5...", "5.8.5.3.5.8.7.5.", "5...8...7.5.7...4...5.4.3.......", "1.3.5.8...7.5...6...5.3.........", "pluck", "marimba", "reese", "fm", .08f),
        // the orchard
        new Tune(130, 55, MIX, "1 7 1 4 1 7 4 5", "k..k..k.k..k..k./....c.......c.../x.xxx.xxx.xxx.xx/b...b...b...b.bb", "1.8.1.8.1.8.5.7.", "8.5.6.5.3.5.6.5.", "5.6.8...8.6.5...3.5.6...5.......", "8.8.6.5.6...3...5.3.2...1.......", "dulci", "pizz", "bass", "pluck", 0),
        new Tune(124, 57, MIN, "1 3 7 4 1 3 6 7", "k...k...k...k.../....s.......s.../..o...o...o...o./hh.hh.hhhh.hh.hh", "1..1..1...1.1.3.", "1.5.8.3.8.5.1.5.", "3.4.5...8...7...5.4.3.4.5.......", "8...7.8.5...4...3...4.3.1.......", "saw", "muted", "reese", "fm", 0),
        // the theatre
        new Tune(132, 50, PHR, "1 1 2 1 1 7 2 1", "f..f..f...f...../....c.......c.../d.dd.dd.d.dd.ddd/..b...b...b...b.", "1.1.8.1.1.1.7.2.", "1.2.3.5.3.2.1.2.", "8.8.7.6.5...6.5.3...2.3.1.......", "5.6.5.3.2...3...5.6.7.6.5.......", "koto", "pizz", "bass", "dulci", 0),
        new Tune(128, 52, PHR, "1 2 1 7 1 2 3 2", "K...K...K...K.../....c..c....c.../..h...h...h...h./y..y..y.y..y..yy", "..1...1...1...2.", "5.3.2.1.5.6.5.3.", "1...2.3.5...3...6.5.3.2.1.......", "8...7...6.5.6...5...3.2.........", "glassy", "muted", "reese", "fm", 0),
        // the palace
        new Tune(134, 48, MIN, "1 6 3 7 1 6 4 5", "k...k...k...k.../....S.......S.../x.xxx.xxx.xxx.xx/t.t.t.ttt.t.t.tt", "1.1.1.1.1.1.1.8.", "8.5.3.8.5.3.8.5.", "5...5.7.8...7...5...3.4.5.......", "8.7.8...5...7...3.4.3...1.......", "saw", "glassy", "reese", "fm", 0),
        new Tune(126, 55, DOR, "1 4 1 7 1 4 6 5", "K..K..K...K...../....s..s....s.../hhhhhhhhhhhhhhhh/..g..g..g..g.g..", "1..1..8.1..1..7.", "1.3.5.7.8.7.5.3.", "7...8.7.5...4...5.4.3...1.......", "3.5.8...7.8.5...4.3.4...5.......", "fm", "pluck", "bass", "handpan", .05f),
        // the workshop
        new Tune(136, 50, MIN, "1 7 6 7 1 7 6 5", "k..k..k.k..k..k./....c.......c.../xxxxxxxxxxxxxxxx/f...f..ff...f.ff", "1.8.1.8.1.8.1.8.", "1.5.8.5.7.5.3.5.", "8...7...5...7...8...5.3.4.......", "5.7.8...8.7.5...3.4.5...1.......", "celesta", "glassy", "reese", "saw", 0),
        new Tune(130, 57, MIN, "1 6 4 5 1 6 7 1", "K...K...K...K.../....S..r....S.../..o...o...o...o./x.xxx.xxx.xxx.xx", "1..1..1.1..1..5.", "8.3.5.3.8.3.7.3.", "1.3.5.8.7...5...6...5.4.3.......", "8.7.5.3.4...5...6.5.3...1.......", "steel", "muted", "bass", "fm", 0),
        // running from the dark
        new Tune(152, 52, MIN, "1 1 6 7 1 1 4 5", "k...k...k...k.../..s...s...s...s./xxxxxxxxxxxxxxxx/y.y.yy.yy.y.yyyy", "1.1.1.1.1.1.8.7.", "1.5.1.8.1.7.1.5.", "8.8.7.8.5...7.5.3.3.4.5.........", "5.5.8.7.5...4...3.4.5.3.1.......", "saw", "muted", "reese", "fm", 0),
        new Tune(158, 57, PHR, "1 1 2 1 1 7 2 3", "f..f..f.f..f..f./....c.......c.../d.dd.dd.d.dd.ddd/K...K...K...K...", "1.1.1.2.1.1.1.7.", "5.3.2.1.5.3.2.1.", "8.7.6.5.6.5.3.2.3.5.3.2.1.......", "1.2.3.5.6...5...8...7.6.5.......", "koto", "pizz", "bass", "dulci", 0),
        // the great ones
        new Tune(140, 45, PHR, "1 1 2 2 1 1 7 2", "K..K..K...K...../....S.......S.../h.hhh.hhh.hhh.hh/y...y..yy...y.yy", "1.1.1.1.2.1.8.1.", "1...3.2.1...5.3.", "1...8...7.6.5...6...5.3.2.......", "5.5.6.5.3...2...3.2.1...........", "saw", "glassy", "reese", "fm", 0),
        new Tune(146, 50, MIN, "1 1 7 6 1 1 4 5", "k...k...k...k.../....c..c....c.../x.xxx.xxx.xxx.xx/f..f..f.f..f..ff", "1..1..1.8..1..7.", "8.7.5.3.8.7.5.3.", "5...8...7.8.7.5.4...5...3.......", "8...7.5.3...5...4.3.2...1.......", "dulci", "muted", "reese", "saw", 0),
        // the wall that tells
        new Tune(96, 57, DOR, "1 6 4 5 1 6 4 1", "f.......f......./........j......./x...x...x...x.../................", "1.......5.......", "1.3.5.8.7.5.3.5.", "8.......7...5...3.......4...5...", "5.......4...3...1...............", "celesta", "kalimba", "sub", "handpan", 0)};
    private static final int[][] MENU = {{0, 1}}, CHASE = {{14, 15}}, BOSS = {{16, 17}};
    private Tune now; private int beat; private double wait = 0.4, played; private final int[] next = new int[8]; private int was = -1;
    private int choose() { int s = scene, l = Math.min(5, land); switch (s) { case 1: { int k = next[1]++ % 2; return 2 + l * 2 + k; } case 2: return 14 + next[2]++ % 2; case 3: return 16 + next[3]++ % 2; case 4: return 18; default: return next[0]++ % 2; } }
    private void tone(int inst, int k, float gain, float pan, float echo) { voice(inst, gain * even[inst], pan, (float) Math.pow(2, (k - key[inst]) / 12.0), echo, 1); }
    private static int deg(char c) { return c >= '1' && c <= '9' ? c - '1' : -1; }
    private int pitch(Tune t, int chord, int step) { int q = chord + step; return t.root + t.scale[q % 7] + 12 * (q / 7); }
    /** The next sixteenth. */
    private void tune() {
        if (fresh || now == null || played > 95 && beat % 128 == 0) { fresh = false; played = 0; int k = choose(); if (was == k) k = choose(); was = k; now = TUNES[k]; beat = 0; keyNow = now.root; wait += .12; }
        Tune t = now; int s = beat % 16, bar = beat / 16, eight = bar % 8, part = bar / 8 % 4; float h = scene == 0 ? .45f : scene == 4 ? .1f : Math.max(.25f, heat); String[] ch = t.chords.split(" "); int c = ch[eight].charAt(0) - '1'; String[] dr = t.drums.split("/"); boolean brk = part == 2 && eight >= 6 && s >= 8;
        for (int r = 0; r < dr.length; r++) { if (r == 0 && (brk || bar < 1 && scene == 0) || r == 1 && bar < 2 || r == 2 && (bar < 1 || h < .2f) || r == 3 && (h < .5f && part != 1 && part != 3)) continue; char q = dr[r].charAt(s); int i = LETTER.indexOf(q); if (i < 0) continue; float g = LOUD[i] * (s % 4 == 0 ? 1 : .78f); if (i < 2 || i == 8 || i == 12) pump = .55f; voice(DI[i], g, i == 5 || i == 6 || i == 13 ? .3f : i >= 8 && i <= 11 ? -.25f : 0, 1, .06f, 1); }
        if (eight == 7 && s >= 12 && part % 2 == 1) voice(DI[LETTER.indexOf('y')], .28f + .05f * (s - 12), (s - 13) * .2f, 1.25f - .08f * (s - 12), .1f, 1); if (eight == 0 && s == 0 && bar > 0) voice(DI[18], LOUD[18], .2f, 1, .15f, 1);
        int b = deg(t.bassLine.charAt(s)); if (b >= 0 && bar >= 1) { int k = pitch(t, c, b); while (k > 50) k -= 12; while (k < 31) k += 12; tone(t.bi, k, s == 0 ? .5f : .42f, 0, .02f); }
        int a = deg(t.arpLine.charAt(s)); if (a >= 0 && (part != 2 || h > .6f)) { int k = pitch(t, c, a); while (k > 76) k -= 12; while (k < 58) k += 12; tone(t.ai, k, .15f + .05f * h, s % 8 < 4 ? -.4f : .4f, .22f); }
        if (s == 0 || scene != 4 && s == 10 && eight % 2 == 1) for (int i = 0; i < 3; i++) { int k = pitch(t, c, i * 2); while (k > 69) k -= 12; while (k < 55) k += 12; tone(t.pi, k, .10f, -.2f + .2f * i, .3f); }
        boolean sing = scene == 0 || scene == 4 ? bar % 16 >= 2 : scene == 1 ? part == 1 || part == 3 && eight < 4 || h > .75f && eight >= 4 : part % 2 == 1 || eight >= 4; if (sing) { int n = deg(t.song[bar / 2 % 2].charAt(bar % 2 * 16 + s)); if (n >= 0) { int k = t.root + t.scale[n % 7] + 12 * (n / 7); while (k < 67) k += 12; while (k > 86) k -= 12; tone(t.li, k, scene == 0 ? .30f : .24f, .12f, .3f); } }
        beat++; double six = 60.0 / t.bpm / 4; wait += six * (s % 2 == 0 ? 1 + t.swing : 1 - t.swing); played += six;
    }

    private void voice(int f, float gain, float pan, float rate, float echo, int what) {
        int best = 0; double old = -1; for (int i = 0; i < V; i++) { if (d[i] == null) { best = i; break; } double k = pos[i] / d[i].length + (kind[i] == 1 ? .2 : 0); if (k > old) { old = k; best = i; } }
        pan = Math.max(-0.7f, Math.min(0.7f, pan)); pos[best] = 0; step[best] = rate * (double) FROM / RATE; gl[best] = gain * (float) Math.sqrt(0.5 - pan / 2) * 1.41f; gr[best] = gain * (float) Math.sqrt(0.5 + pan / 2) * 1.41f; wet[best] = echo; kind[best] = (byte) what; d[best] = rec[f];
    }
    /** Fills buf with n stereo frames. */
    public void render(short[] buf, int n) {
        if (rec == null) { java.util.Arrays.fill(buf, 0, n * 2, (short) 0); return; }
        while (qTail != qHead) { int i = qTail; if (fxOn) { if (qIn[i] <= 0) { voice(qId[i], qGain[i], qPan[i], qRate[i], 0.12f, 0); if (qGain[i] > .7f) duck = 0.6f; } else for (int k = 0; k < due.length; k++) if (due[k] == null) { due[k] = new double[]{clock + qIn[i], qId[i], qGain[i], qPan[i], qRate[i]}; break; } } qTail = (qTail + 1) % Q; }
        double dt = n / (double) RATE; clock += dt; for (int i = 0; i < due.length; i++) if (due[i] != null && due[i][0] <= clock) { double[] q = due[i]; if (fxOn) voice((int) q[1], (float) q[2], (float) q[3], (float) q[4], 0.2f, 0); due[i] = null; }
        boolean m = musicOn && !otherMusic && !quiet; if (m) { wait -= dt; int g = 0; while (wait <= 0 && g++ < 4) tune(); } float goal = m ? scene == 0 || scene == 4 ? .78f : .62f : 0;
        for (int i = 0; i < n; i++) {
            float l = 0, r = 0, e = 0; master += ((quiet ? 0 : 1) - master) * 0.0008f; musicLevel += (goal - musicLevel) * 0.0002f; duck += (1 - duck) * 0.00004f; pump += (1 - pump) * .00016f; float mg = musicLevel * duck, pg = mg * pump;
            for (int k = 0; k < V; k++) { float[] a = d[k]; if (a == null) continue; int j = (int) pos[k]; if (j >= a.length - 1) { d[k] = null; continue; } float f = (float) (pos[k] - j), s = a[j] + (a[j + 1] - a[j]) * f; if (kind[k] == 1) s *= a.length > 9000 ? pg : mg; pos[k] += step[k]; l += s * gl[k]; r += s * gr[k]; e += s * (gl[k] + gr[k]) * 0.5f * wet[k]; }
            float a0 = room[0][at[0]], a1 = room[1][at[1]], a2 = room[2][at[2]], a3 = room[3][at[3]], h = (a0 + a1 + a2 + a3) * 0.5f; in(0, e + (a0 - h) * 0.72f); in(1, e + (a1 - h) * 0.72f); in(2, e + (a2 - h) * 0.72f); in(3, e + (a3 - h) * 0.72f); l += (a0 + a2) * 0.4f; r += (a1 + a3) * 0.4f;
            buf[i * 2] = out(l * master); buf[i * 2 + 1] = out(r * master);
        }
    }
    private void in(int k, float v) { damp[k] += (v - damp[k]) * 0.55f; room[k][at[k]] = damp[k]; if (++at[k] == room[k].length) at[k] = 0; }
    /** Rounds off peaks instead of cutting them. */
    private static short out(float v) { v *= 1.3f; float a = Math.abs(v); if (a > 0.7f) v = Math.signum(v) * (0.7f + 0.29f * (float) Math.tanh((a - 0.7f) / 0.29f)); return (short) (v * 32700); }
}
