package chalk.audio;

import chalk.gfx.Files;
import chalk.sim.World;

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
        for (Tune t : TUNES) { t.li = id(t.lead); t.ci = id(t.second); t.ai = id(t.arp); t.bi = id(t.bass); t.pi = id(t.pad); } for (int i = 0; i < DRUM.length; i++) DI[i] = id(DRUM[i]); rec = r;
    }
    private static int i32(byte[] b, int o) { return (b[o] & 255) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | b[o + 3] & 255; }
    private int id(String s) { for (int i = 0; i < names.length; i++) if (names[i].equals(s)) return i; throw new IllegalArgumentException(s); }

    public void on(boolean sound, boolean music) { fxOn = sound; musicOn = music; }
    public void quiet(boolean q) { quiet = q; }
    public static final int MENU = 0, PLAY = 1, CHASE = 2, GREAT = 3, TALE = 4;
    /** Where we are; land says which of the lands' tunes to play. */
    public void scene(int s, int l) { if (s != scene || l != land) { scene = s; land = l; fresh = true; } }
    /** How dangerous it is just now, 0 to 1: the band adds players. */
    public void heat(float h) { heat = h; }

    // ---- What happens -------------------------------------------------------------------------------------------------
    private void play(String s, float gain, float pan, float rate, float in) { if (rec == null) return; int n = (qHead + 1) % Q; if (n == qTail) return; qId[qHead] = id(s); qGain[qHead] = gain; qPan[qHead] = pan; qRate[qHead] = rate; qIn[qHead] = in; qHead = n; }
    private float vary() { turn++; return 0.94f + 0.03f * (turn * 7 % 5); }
    /** A note of the tune that is playing: step n of its five friendliest. */
    private void ladder(String s, int n, float gain, float pan, float in) { int[] five = {0, 3, 5, 7, 10}; int k = (keyNow > 56 ? keyNow : keyNow + 12) + five[n % 5] + 12 * (n / 5); play(s, gain, pan, (float) Math.pow(2, (k - key[id(s)]) / 12.0), in); }
    private double scratched, rubbed, picked, stepped; private int run;
    /** Something happened: which (World's list), how strongly, and where between left and right. */
    public void on(int e, float k, float p) {
        if (rec == null) return;
        switch (e) {
            case World.SCRATCH: if (clock - scratched > .085) { scratched = clock; play("chalk" + turn % 4, .34f, p, vary(), 0); } break;
            case World.RUBBED: if (clock - rubbed > .11) { rubbed = clock; play("rub" + turn % 3, .5f, p, vary(), 0); } break;
            case World.STEP: if (k == 4) { ladder("xylo", turn % 5, .28f, p, 0); turn++; } else play(turn++ % 2 == 0 ? "step_a" : "step_b", .22f, p, vary(), 0); break;
            case World.HOP: play("hop", .3f + .3f * Math.min(1, k), p, vary(), 0); break;
            case World.LAND: play("land", .15f + .5f * Math.min(1, k), p, vary(), 0); break;
            case World.SPR: play("spring", .6f * k, p, vary(), 0); break;
            case World.RUSHED: play("rush", .55f, p, 1, 0); break;
            case World.WHEE: play("whee", .5f, p, vary(), 0); break;
            case World.GOT: if (clock - picked > .8) run = 0; if (clock - picked > .05) { picked = clock; ladder("kalimba", Math.min(9, run++), .22f, p, 0); } break;
            case World.GREEN: for (int i = 0; i < 3 + k; i++) ladder("glock", (int) k + i, .34f, p, .09f * i); break;
            case World.MARK: ladder("vibes", 0, .3f, p, 0); ladder("vibes", 2, .3f, p, .1f); break;
            case World.PART: play("part", .7f, p, vary(), 0); break;
            case World.GONE: play("gone", .7f, p, vary(), 0); ladder("glock", 1, .22f, p, .1f); ladder("glock", 3, .22f, p, .2f); break;
            case World.HIT: play("hit", .9f, p, vary(), 0); break;
            case World.FELL: play(k > 1 ? "wipe" : "fell", .7f, p, 1, 0); break;
            case World.BACK: play("back", .5f, p, 1, 0); break;
            case World.GROWL: if (k == 2) play("caw", .5f, p, vary(), 0); else if (k == 3) play("creak", .55f, p, 1.2f, 0); else play(k == 4 ? "hiss" : "growl", .5f, p, vary() * 1.2f, 0); break;
            case World.CRY: if (k < 2) play("yelp", .5f, p, vary(), 0); else play("creak", .5f, p, vary() * (k > 2 ? .7f : 1.1f), 0); break;
            case World.BONK: play("bonk", .75f * Math.min(1, k), p, vary(), 0); break;
            case World.DIZZY: play("dizzy", .5f, p, 1, .1f); break;
            case World.NOTE: ladder("xylo", 2 + ((int) k & 3), .4f, p, 0); break;
            case World.TICK: play(turn++ % 2 == 0 ? "tick" : "tock", .4f * k, p, 1, 0); break;
            case World.STAB: play("stab", .7f, p, vary(), 0); break;
            case World.SPLASH: play(k < .5f ? "drip" : "splash", .3f + .3f * Math.min(1.5f, k), p, vary(), 0); break;
            case World.SQUEEZE: play("drip", .35f, p, vary() * .8f, 0); break;
            case World.GATE: play("gate", .7f, p, 1, 0); for (int i = 0; i < 4; i++) ladder("celesta", i + 1, .3f, p, .08f * i); break;
            case World.DOT: ladder("celesta", Math.min(9, (int) (k * 9)), .32f, p, 0); break;
            case World.EMPTY: play("no", .5f, p, 1, 0); break;
            case World.NO: play("no", .3f, p, 1.2f, 0); break;
            case World.STOMP: play("stomp", .8f * Math.min(1, k), p, vary(), 0); break;
            case World.ROAR: play(k == 1 ? "trumpet" : k == 2 ? "clang" : "whale", .7f, p, vary(), 0); break;
            case World.SING: ladder("reed", (int) k, .5f, p, 0); break;
            case World.CHOICE: play("big", .7f, p, 1, 0); break;
            case World.FRIEND: play("big", .7f, p, 1.1f, 0); for (int i = 0; i < 6; i++) ladder("glock", i, .3f, p, .3f + .09f * i); break;
            case World.CALL: play("gone", .6f, p, 1.2f, 0); for (int i = 0; i < 4; i++) ladder("steel", i, .4f, 0, .07f * i); break;
            case World.EXIT: for (int i = 0; i < 7; i++) ladder("glock", i, .34f, 0, .08f * i); ladder("piano", 2, .4f, 0, .6f); ladder("piano", 4, .4f, 0, .6f); break;
            case 100: play("tap", .6f, 0, vary(), 0); break;
            case 101: play("yes", .5f, 0, 1, 0); break;
            case 102: play("wipe", .6f, p, 1, 0); break;
            case 103: play("big", .6f, 0, 1, 0); break;
            default:
        }
    }

    // ---- The band -----------------------------------------------------------------------------------------------------
    /** One tune: speed, key, four chords for the verse and four for the chorus (steps of the scale, one a bar), and lines in sixteenths. */
    private static final class Tune {
        final int bpm, root; final int[] scale; final String chords, drums, bassLine, arpLine, verse, chorus, lead, second, arp, bass, pad; final float swing; int li, ci, ai, bi, pi;
        Tune(int bpm, int root, int[] scale, String chords, String drums, String bassLine, String arpLine, String verse, String chorus, String lead, String second, String arp, String bass, String pad, float swing) { this.bpm = bpm; this.root = root; this.scale = scale; this.chords = chords; this.drums = drums; this.bassLine = bassLine; this.arpLine = arpLine; this.verse = verse; this.chorus = chorus; this.lead = lead; this.second = second; this.arp = arp; this.bass = bass; this.pad = pad; this.swing = swing; }
    }
    private static final int[] MIN = {0, 2, 3, 5, 7, 8, 10}, DOR = {0, 2, 3, 5, 7, 9, 10}, MAJ = {0, 2, 4, 5, 7, 9, 11}, MIX = {0, 2, 4, 5, 7, 9, 10}, PHR = {0, 1, 4, 5, 7, 8, 10};
    /** Drums, a letter each: kick, electric kick, snare, fat snare, clap, hat, electric hat, open hat, frame drum, darbuka, conga, short conga, cajon, shaker, tambourine, clave, tom, rim, snap, ride. */
    private static final String LETTER = "kKsScthofdgmjxbvyrnq"; private static final String[] DRUM = {"kick", "kick2", "snare", "snare2", "clap", "hat", "hat2", "open", "frame", "dar", "conga", "cmute", "cajon", "shake", "tamb", "clave", "tom", "rim", "snap", "ride", "crash", "riser"}; private static final int[] DI = new int[22]; private static final float[] LOUD = {.62f, .32f, .36f, .4f, .34f, .13f, .12f, .15f, .5f, .3f, .28f, .22f, .5f, .11f, .16f, .15f, .4f, .2f, .26f, .12f, .2f, .16f};
    // Four rows of drums: they come in one after another as it gets more dangerous.
    private static final Tune[] TUNES = {
        new Tune(118, 60, MAJ, "1 5 6 4 4 1 4 5", "k...k...k...k.../....c.......c.../x.xxx.xxx.xxx.xx/..n...n...n...n.", "1..1..1.5..1..8.", "1.3.5.3.8.5.3.5.",
            "5.5.6.5.3...1...2...2.3.5.......8.8.9.8.6...5...4.4.5.6.6.......",
            "6..6..6.5.4.6...5..5..5.4.3.1...6..6..6.8.8.6...9...8...7...5...", "piano", "vibes", "marimba", "pbass", "warm", .06f),
        new Tune(112, 55, MIX, "1 7 4 1 6 4 1 5", "k...k...k...k.../....s..r....s.../t.t.t.t.t.t.t.t./..n...n...n...n.", "1.1...5.1.1.8.5.", "8..5..3.8..5..3.",
            "1.3.5...5.6.5...4.5.4.2.........4.6.8...8.9.8...5...............",
            "8.8.7.6.5.6.....6.6.5.4.3.4.....5.5.3.5.8...5...7.7.6.5.5.......", "kalimba", "piano", "muted", "bass", "epiano", 0f),
        new Tune(120, 57, DOR, "1 4 1 7 3 7 4 5", "f.....f...f...../....c.......c.../x.xxx.xxx.xxx.xx/..d.d..d..d.d.dd", "1..1..5.1..1.75.", "1.5.8.5.1.5.7.5.",
            "1.1.3.1.5.5.4.3.4.4.6.4.8...6...5.5.4.3.1.1.3.1.c.2.4.2.c.......",
            "5...7...5.4.3...4...2...7.......6...8...6.5.4...5.6.5.4.2.......", "marimba", "piano", "muted", "pbass", "epiano", 0f),
        new Tune(126, 62, MAJ, "1 1 4 5 6 4 1 5", "k...k...k...k.../....c.......c.../..h...h...h...h./x.x.xx.xx.x.xx.x", "1..1..1...1.5...", "8.5.3.5.8.5.3.5.",
            "3.5.3.5.1.......3.5.3.5.8.......6.8.6.8.4...6...5.5.6.7.5.......",
            "8...6.8.3.......8...6.8.4.......5.3.5.8.5...3...2.3.2.c.a.......", "steel", "piano", "marimba", "bass", "warm", 0f),
        new Tune(128, 53, MAJ, "1 6 2 5 4 1 2 5", "k.......k......./....n.......n.../q...q.q.q...q.q./....s..r....s..r", "1...3...5...6...", "3.5.8.5.3.5.8.5.",
            "5.3.5.6.5...3...1.c.1.3.6.......4.2.4.6.4...2...7.6.5.4.2.......",
            "8.6...8.6...4...5.3...5.3...1...4.4.5.6...4.2...5...7...9.......", "piano", "vibes", "muted", "pbass", "reed", .2f),
        new Tune(138, 60, MIX, "1 1 4 1 5 4 1 5", "k...k...k...k.../....s.......s.../x.xxx.xxx.xxx.xx/..n...n...n...n.", "1.1.5.5.6.6.5.5.", "5...3...5...3...",
            "1.3.5.6.7.6.5.3.1.3.5.6.5.......4.6.8.9.8.6.4...3.2.1...........",
            "5.5.7.5.2...5...4.4.6.4.1...4...3.3.5.3.8.7.5.3.2...4...5.......", "piano", "marimba", "pizz", "bass", "reed", .1f),
        new Tune(132, 55, MAJ, "1 4 5 1 6 5 4 5", "j..j..j...j...../....s.......s..s/xxxxxxxxxxxxxxxx/..g..g....g.gg..", "1..1.5..1..1.5..", "1.3.5.8.5.3.1.3.",
            "1...3...5.3.5...6...6.5.4.......7.6.5...2...5...3.5.3.1.........",
            "8.8...6.8...6...7.7...5.7...5...6.6...4.6.5.4...5...6.7.9.......", "steel", "nylon", "kalimba", "bass", "warm", 0f),
        new Tune(124, 57, MIN, "1 6 3 7 4 1 6 7", "k.....k...k...../....S.......S.../t.ttt.ttt.ttt.tt/m.gm.gm.m.gm.g.m", "1...1.8...1.5...", "5.8.5.3.5.8.7.5.",
            "5.5.4.3.1...3...3.4.3.1.6.......5.5.6.7.5...3...2.3.2.c.........",
            "8...8.7.6...4...5...5.4.3...1...3.4.5.6.8...6...7...5.4.2.......", "nylon", "square", "marimba", "reese", "epiano", 0f),
        new Tune(116, 62, MAJ, "4 1 5 6 4 5 3 6", "K...K...K...K.../....n.......n.../..h...h...h...h./x.xxx.xxx.xxx.xx", "1.1...1.1.1...8.", "1.3.5.8.5.3.5.3.",
            "6.5.6.8.6.......5.3.5.8.5.......2.5.7.9.7...5...6.......3.......",
            "8.9.8.6.4...6...7.8.7.5.2...5...7...5.3.5...7...8...6...........", "epiano", "vibes", "kalimba", "reese", "warm", 0f),
        new Tune(128, 52, MIN, "1 7 6 7 6 7 1 1", "K...K...K...K.../....c.......c.../..o...o...o...o./t.t.t.ttt.t.t.tt", "1.1.1.1.1.1.1.8.", "8.5.3.8.5.3.8.5.",
            "1.5.8.5.3.......2.4.7.4.2.......1.3.6.3.8.7.6...7...5.4.2.......",
            "8.8.7.6.3...6...9.9.8.7.4...7...8...5...3...5...8.7.5.3.1.......", "piano", "steel", "kalimba", "reese", "warm", 0f),
        new Tune(134, 60, MAJ, "1 5 4 5 2 5 1 6", "k...k...k...k.../....c.......c.../b..b..b.b..b..b./t.t.t.t.t.t.t.t.", "1.1...5.1.1.8.5.", "1.5.3.5.1.5.3.5.",
            "1.2.3.4.5...3...2.3.4.5.7...5...6.5.4.3.4...6...5.4.3.2.2.......",
            "4.6.4.6.9...6...5.7.5.7.9...7...8.5.8.5.3...5...6.5.6.8.3.......", "marimba", "piano", "muted", "bass", "epiano", 0f),
        new Tune(130, 57, MIN, "1 4 7 3 6 7 1 5", "k..k..k.k..k..k./....s.......s.../x.xxx.xxx.xxx.xx/b...b...b...b.bb", "1.8.1.8.1.8.5.7.", "1.3.5.8.5.3.1.3.",
            "1.1.5.1.5...3...4.4.8.4.6...4...2.2.7.2.4...2...3.4.5.7.5.......",
            "8...6...3.4.6...7...4...2.4.7...8.7.8.5.3...1...2.4.5.7.9.......", "pizz", "piano", "muted", "bass", "reed", 0f),
        new Tune(140, 50, MIN, "1 3 7 4 6 3 7 1", "k...k...k...k.../....c.......c.../xxxxxxxxxxxxxxxx/..o...o...o...o.", "1..1..1.1..1..5.", "1.5.8.5.7.5.3.5.",
            "1.3.5...5.4.3...5.7.9...7.5.3...4.2.7...4.2.c...4.6.8.6.4.......",
            "8.8.9.8.6...3...7.7.8.7.5...3...9.9.8.7.4...2...8.......5.......", "piano", "saw", "muted", "reese", "warm", 0f),
        new Tune(152, 52, MIN, "1 1 6 7 4 6 7 1", "k...k...k...k.../....s.......s.../xxxxxxxxxxxxxxxx/y..y..y.y..y..yy", "1.1.1.1.1.1.8.7.", "1.5.1.8.1.7.1.5.",
            "1.1.3.1.5.1.3.1.5.5.4.3.1.......6.6.5.3.1.3.6...7.6.5.4.2.......",
            "8...6.8.4...6...8...6.8.3...6...9...7.9.4...7...8.8.7.5.1.......", "piano", "saw", "muted", "bass", "reed", 0f),
        new Tune(156, 57, MIN, "1 7 6 5 1 7 6 7", "K..K..K...K...../....S.......S.../h.hhh.hhh.hhh.hh/n...n...n...n...", "1..1..1.8..1..7.", "8.7.5.3.8.7.5.3.",
            "5.4.5.8.5.3.1...4.3.4.7.4.2.c...3.1.3.6.3...1...5.5.4.2.5.......",
            "8.8.8.7.5...3...7.7.7.5.4...2...6.6.6.5.3...1...2.4.5.7.9.......", "banjo", "square", "muted", "pbass", "reed", 0f),
        new Tune(140, 50, MIN, "1 6 7 1 4 4 1 5", "K..K..K...K...../....S.......S.../h.hhh.hhh.hhh.hh/y...y..yy...y.yy", "1.1.1.1.1.1.8.5.", "1...3.5.1...5.3.",
            "1...1.3.5.4.3...1...1.3.6.5.3...2...2.4.7.6.4...5.4.3.2.1.......",
            "6.6...4.8...6...4.6.8.9.8.6.4...5.5...3.8...5...7.6.5.4.5.......", "piano", "saw", "pizz", "reese", "warm", 0f),
        new Tune(148, 55, MIN, "1 7 4 5 6 7 1 1", "k...k...k...k.../....c..c....c.../x.xxx.xxx.xxx.xx/f..f..f.f..f..ff", "1..1..1.8..1..7.", "8.7.5.3.8.7.5.3.",
            "1.1...5...4.3...2.2...4...7.4...4.4...6...8.6...5.......2.......",
            "3.3.6.8...6.3...4.4.7.9...7.4...8...7.5.3...5...1.3.5.8.5.3.1...", "square", "piano", "muted", "reese", "reed", 0f),
        new Tune(96, 60, MAJ, "1 3 4 5 6 4 1 5", "f.......f......./........n......./x...x...x...x.../................", "1.......5.......", "1.3.5.8.7.5.3.5.",
            "5...3...1...3...7...5...3.......6...4...1...4...5...........2...",
            "8...6...3...6...6...8...4.......5...3...1.2.3...2.......5.......", "vibes", "piano", "kalimba", "bass", "warm", 0f),
    };
    private static final int LANDS = 2, RUNS = 13, FIGHTS = 15, STORY = 17;
    private Tune now; private int beat; private double wait = 0.4; private final int[] next = new int[8]; private int was = -1;
    private int choose() {
        switch (scene) {
            case PLAY: return Math.min(RUNS - 1, LANDS + Math.min(6, land) * 2 + (land >= 5 ? 0 : next[1]++ % 2));
            case CHASE: return RUNS + next[2]++ % 2;
            case GREAT: return FIGHTS + next[3]++ % 2;
            case TALE: return STORY;
            default: return next[0]++ % 2;
        }
    }
    private void tone(int inst, int k, float gain, float pan, float echo) { voice(inst, gain * even[inst], pan, (float) Math.pow(2, (k - key[inst]) / 12.0), echo, 1); }
    private static int deg(char c) { return c >= '1' && c <= '9' ? c - '1' : c >= 'a' && c <= 'c' ? c - 'a' - 3 : -99; }
    private static int pitch(Tune t, int step) { int o = Math.floorDiv(step, 7); return t.root + t.scale[step - 7 * o] + 12 * o; }
    /** The next sixteenth. A tune is four bars to come in, then verse and chorus twice, and a bar to breathe before the next one. */
    private void tune() {
        if (fresh || now == null || beat >= 37 * 16) { fresh = false; int k = choose(); if (was == k) k = choose(); was = k; now = TUNES[k]; beat = 0; keyNow = now.root; wait += .12; }
        Tune t = now; int s = beat % 16, bar = beat / 16, part = bar < 4 ? 0 : (bar - 4) / 8 % 2 + 1, in = bar < 4 ? bar : (bar - 4) % 8;
        boolean chorus = part == 2, end = bar >= 36; float h = scene == MENU ? .55f : scene == TALE ? .1f : Math.max(.3f, heat); String[] dr = t.drums.split("/"); int c = t.chords.charAt(((chorus ? 4 : 0) + in % 4) * 2) - '1';
        if (!end) for (int r = 0; r < dr.length; r++) {
            if (r == 0 && bar < 2 && scene != CHASE || r == 1 && bar < 4 && scene != CHASE || r == 2 && h < .2f || r == 3 && !chorus && h < .6f) continue;
            char q = dr[r].charAt(s); int i = LETTER.indexOf(q); if (i < 0) continue; if (r == 0) pump = .62f; voice(DI[i], LOUD[i] * (r == 0 ? 1 : .85f + .15f * h), (r - 1.5f) * .12f, 1, .05f, 1);
        }
        if (part > 0 && in == 0 && s == 0) voice(DI[20], LOUD[20], .2f, 1, .15f, 1);
        if (in == 7 && s >= 12 && !end) voice(DI[LETTER.indexOf('y')], .24f + .04f * (s - 12), (s - 13) * .2f, 1.25f - .08f * (s - 12), .1f, 1);
        int b = deg(t.bassLine.charAt(s)); if (b > -9 && (!end || s == 0)) { int k = pitch(t, end ? 0 : c + b); while (k > 50) k -= 12; while (k < 33) k += 12; tone(t.bi, k, s == 0 ? .5f : .42f, 0, .02f); }
        String mel = chorus ? t.chorus : t.verse; boolean sing = part > 0 && !end;
        int a = deg(t.arpLine.charAt(s)); if (a > -9 && !end) { int k = pitch(t, c + a); while (k > 69) k -= 12; while (k < 52) k += 12; tone(t.ai, k, sing ? .09f : .17f, s % 8 < 4 ? -.4f : .4f, .2f); }
        if (s == 0 || !end && scene != TALE && s == 10 && in % 2 == 1) for (int i = 0; i < 3; i++) { int k = pitch(t, (end ? 0 : c) + i * 2); while (k > 69) k -= 12; while (k < 55) k += 12; tone(t.pi, k, .11f, -.2f + .2f * i, .3f); }
        if (sing) { int n = deg(mel.charAt(in % 4 * 16 + s)); if (n > -9) { int up = 0; while (t.root + up < 53) up += 12; int k = pitch(t, n) + up; tone(chorus ? t.ci : t.li, k, .32f, .08f, .28f); if (chorus && in >= 4) tone(t.li, k - 12 < 52 ? k : k - 12, .14f, -.2f, .2f); } }
        if (end && s == 0) { int up = 0; while (t.root + up < 53) up += 12; tone(t.li, t.root + up, .32f, .08f, .4f); }
        beat++; double six = 60.0 / t.bpm / 4; wait += six * (s % 2 == 0 ? 1 + t.swing : 1 - t.swing);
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
        boolean m = musicOn && !otherMusic && !quiet; if (m) { wait -= dt; int g = 0; while (wait <= 0 && g++ < 4) tune(); } float goal = m ? scene == MENU || scene == TALE ? .78f : .64f : 0;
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
