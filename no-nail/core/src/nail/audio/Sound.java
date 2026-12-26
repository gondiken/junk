package nail.audio;

import nail.game.Sfx;

/**
 * All sound. Everything is recorded (assets/sound-credits.txt). The tunes were written for the game and are played while it runs by a small
 * band: bass, guitar, keys, and a kitchen full of things to hit. In a battle the band follows it: the closer the rust, the more of them play.
 * render is called from the sound thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    private static final int KEYS = Sfx.COUNT, MUTED = KEYS + 1, GUITAR = KEYS + 2, VIBES = KEYS + 3, MARIMBA = KEYS + 4, PIZZ = KEYS + 5, BOX = KEYS + 6, ROUND = KEYS + 7, UPRIGHT = KEYS + 8, REED = KEYS + 9,
        KICK = KEYS + 10, SNARE = KEYS + 11, RIM = KEYS + 12, HAT = KEYS + 13, OPEN = KEYS + 14, TAMB = KEYS + 15, PAN = KEYS + 16, SPOON = KEYS + 17, POT = KEYS + 18, CLAP = KEYS + 19, GLASS = KEYS + 20;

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

    /** 0: menus, 1: battle, 2: the map, 3: a tale. */
    public static final int MENU = 0, BATTLE = 1, MAP = 2, TALE = 3;
    private volatile int place; private volatile float heat;
    public void place(int place, float late) { this.place = place; if (place == BATTLE) heat = 0.3f; }
    /** How hard the battle is just now, 0 to 1. */
    public void heat(float h) { heat = h; }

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

    /** Kinds of chords: minor seventh, dominant ninth, major seventh, sixth, suspended. */
    private static final int[][] SORT = {{3, 7, 10, 14}, {4, 10, 14, 16}, {4, 7, 11, 14}, {4, 7, 9, 14}, {5, 7, 10, 14}};
    /**
     * One tune: key, minor or not, beats a minute, swing, where it plays (bits: menu, battle, map), who plays bass, riff, chords and tune; four chords as steps above the key and kind, twice (verse, turn);
     * two bars of bass (0 root, 1 octave, 2 fifth, 3 seventh, 4 third, 5 a step below), two of riff (steps of the chord), four of tune (steps of the scale), one of chords, two of junk (P pan, S spoon, O pot, G glass, C clap).
     */
    private static final class Tune {
        final int key, where, bass, riffer, chords, lead; final float pace, swing; final int[] chord; final String low, riff, song, stab, junk, kick; final int[] scale;
        Tune(int where, int key, boolean minor, int bpm, float swing, int bass, int riffer, int chords, int lead, int[] chord, String low, String riff, String song, String stab, String kick, String junk) {
            this.where = where; this.key = key; this.pace = 15f / bpm; this.swing = swing; this.bass = bass; this.riffer = riffer; this.chords = chords; this.lead = lead; this.chord = chord; this.low = low.replace(" ", ""); this.riff = riff.replace(" ", ""); this.song = song.replace(" ", ""); this.stab = stab.replace(" ", ""); this.kick = kick.replace(" ", ""); this.junk = junk.replace(" ", "");
            scale = minor ? new int[]{0, 2, 3, 5, 7, 9, 10} : new int[]{0, 2, 4, 5, 7, 9, 11}; if (this.low.length() != 32 || this.riff.length() != 32 || this.song.length() != 64 || this.stab.length() != 16 || this.kick.length() != 16 || this.junk.length() != 32) throw new IllegalStateException("tune " + key + " " + bpm);
        }
    }
    private static final Tune[] ALL = {
        // Pots and pans, strutting.
        new Tune(5, 57, true, 104, 0.16f, UPRIGHT, MUTED, KEYS, VIBES, new int[]{0, 0, 0, 0, 5, 1, 3, 4, 0, 0, 8, 2, 7, 1, 0, 0}, "0..0..2.0...3.5. 0..0..1.2...4.5.", "0.2...1...2.3... 0.2...3.2.1.....", "4..4..3.2...4... 0.......2...3... 4..4..6.4...3... 2.......0.......", "....x.....x.....", "x.....x...x.....", "P..S..P.G..SP... P..S..P.G.OSP.O."),
        new Tune(5, 62, false, 112, 0.10f, ROUND, GUITAR, REED, MARIMBA, new int[]{0, 3, 9, 0, 5, 2, 7, 1, 0, 3, 4, 0, 5, 2, 7, 4}, "0...2.0...0.1... 0...2.0...3.2.5.", "0..1..2...1..3.. 0..1..2.3.2.1...", "4.5.4...2..1.... 4.5.7...5..4.... 7.6.5...4..2.... 1.2.1...0.......", "x.....x...x.....", "x...x...x...x...", "S.S.P..SS.S.P.G. S.S.P..SS.O.P.C."),
        new Tune(1, 55, true, 96, 0.22f, UPRIGHT, PIZZ, KEYS, REED, new int[]{0, 0, 5, 1, 0, 0, 10, 2, 8, 2, 7, 1, 0, 0, 5, 1}, "0.....0.2...5... 0.....0.3.2.4.5.", "0...2...1..2.... 3...2...1..0....", "2...3.4.......4. 6...4.......2... 5...4.3.......2. 1...2...0.......", "..x.....x..x....", "x..x......x.....", "S..P..S.S..P..G. S..P..S.S.OP.OG."),
        // Battle: quick and driving.
        new Tune(2, 52, true, 126, 0.04f, ROUND, MUTED, KEYS, REED, new int[]{0, 0, 0, 0, 3, 4, 10, 2, 0, 0, 8, 2, 10, 3, 7, 1}, "0.00.0.10.00.3.2 0.00.0.10.0.4.5.", "0.0.2.0.3.0.2.1. 0.0.2.0.3.2.1.2.", "4...4.5.4...2... 0...2...3.2..... 4...4.6.7...6... 4...3...2.......", "x..x..x.....x...", "x...x...x...x...", "S.PSS.PS S.PSS.PO S.PSS.PS S.PSO.PO"),
        new Tune(2, 50, true, 132, 0.02f, ROUND, GUITAR, REED, MARIMBA, new int[]{0, 0, 10, 2, 5, 1, 0, 0, 3, 2, 5, 1, 8, 2, 7, 1}, "0..0..0.1..1..2. 0..0..0.3..2..5.", "0.2.3.2.0.2.3.1. 0.2.3.2.1.3.2.0.", "0.2.4...4.3.2... 0.2.4...6.5.4... 7...6.4.5...4.2. 3...2.1.0.......", "x.......x.....x.", "x...x...x...x.x.", "P.SS.SP.P.SS.SPG P.SS.SP.P.SO.SOO"),
        new Tune(2, 55, true, 118, 0.10f, UPRIGHT, PIZZ, KEYS, VIBES, new int[]{0, 0, 7, 0, 3, 2, 5, 1, 0, 0, 7, 0, 8, 2, 10, 1}, "0.0...1.0.3...2. 0.0...1.2.4.5...", "0.12..3.0.12..1. 0.12..3.2.1..0..", "7..6..4.......2. 3..2..0......... 7..6..4...6..7.. 9...7...6.......", "....x..x....x...", "x..x..x.x..x..x.", "S.S.C.S.S.PSC.S. S.S.C.S.S.PSC.OO"),
        new Tune(2, 57, true, 122, 0.06f, ROUND, MUTED, REED, GUITAR, new int[]{0, 0, 5, 1, 0, 0, 5, 1, 8, 2, 10, 3, 0, 0, 7, 1}, "0...0.2.0.0.3.1. 0...0.2.0.4.5.5.", "0..0.2.0..0.3.2. 0..0.2.0.3.2.1..", "4.......3.2..... 4...6...4....... 7.......6.4..... 5.4.3...2.......", "x.x.......x.....", "x...x...x...x...", "SPS.SPSGSPS.SPS. SPS.SPSGSPS.SOSO"),
        new Tune(2, 54, true, 114, 0.18f, UPRIGHT, MUTED, KEYS, MARIMBA, new int[]{0, 0, 0, 0, 10, 2, 8, 2, 3, 2, 10, 2, 8, 2, 7, 1}, "0..00...1..0..2. 0..00...3..2..5.", "0...3.2...0.1... 0...3.2.1.2.3...", "0..2..3.4....... 4..3..2.0....... 0..2..4.6...7... 6..4..3.2.......", "x.....x..x......", "x..x....x.x.....", "O..S.PS.O.S..PS. O..S.PS.O.SGGPOG")};
    private int tune = -1, bar, step, rest, was = -1;
    private double wait = 0.4;
    private int odd = (int) System.nanoTime() | 1;
    private float roll() { odd = odd * 1103515245 + 12345; return (odd >>> 8 & 0xffff) / 65536f; }

    /** A note of the chord in the octave above low. */
    private static int note(int root, int up, int low) { int n = root + up; while (n < low) n += 12; while (n >= low + 12) n -= 12; return n; }
    private float duck = 1, warm;

    /** Another tune for this place, never the one just heard. */
    private void other(int p) { int n, k = 0; int bit = p == BATTLE ? 2 : p == MAP ? 4 : 1; do n = (int) (roll() * ALL.length) % ALL.length; while ((ALL[n].where & bit) == 0 || n == tune && k++ < 40); tune = n; bar = step = 0; }

    private double beat() {
        int p = place;
        if (p != was) { boolean same = was == MENU && p == MAP || was == MAP && p == MENU; was = p; rest = 0; if (!same || tune < 0) { other(p == TALE ? MENU : p); warm = 0.3f; return 0.5; } }
        if (rest > 0) { rest--; return 0.5; }
        Tune q = ALL[tune]; warm += (heat - warm) * 0.05f; band(q, p);
        double w = q.pace * (p == TALE ? 1.7 : 1) * (step % 2 == 0 ? 1 + q.swing : 1 - q.swing);
        if (++step >= 16) { step = 0; bar++; if (bar >= (p == TALE ? 16 : p == BATTLE ? 56 : 40)) { rest = p == BATTLE ? 4 : 6; other(p == TALE ? MENU : p); } }
        return w;
    }
    private void band(Tune q, int p) {
        int k = bar / 8 % 2 * 4 + bar % 8 / 2, root = q.key + q.chord[k * 2], kind = q.chord[k * 2 + 1], two = bar % 2 * 16 + step, part = bar / 4 % 10; float soft = 0.62f * duck, hum = 0.94f + 0.12f * roll();
        if (p == TALE) { // Only a music box and a few long notes.
            if (step == 0 && bar % 2 == 0) { for (int i = 0; i < 3; i++) tone(VIBES, note(root, SORT[kind][i], 57), 0.16f * soft, -0.3f + 0.3f * i, 3); tone(UPRIGHT, note(root, 0, 33), 0.30f * soft, 0, 1.6f); }
            char s = q.song.charAt(bar % 4 * 16 + step); if (s != '.') tone(BOX, step(q, s - 48) + 12, 0.24f * soft * hum, 0.15f, 2.2f); return; }
        boolean fight = p == BATTLE; float hot = fight ? warm : 0.6f;
        boolean drums = fight ? bar > 0 : part > 0, bass = drums, riff = fight ? part % 5 != 4 || hot > 0.5f : part != 0 && part != 5, stabs = fight ? hot > 0.35f : part > 1, sings = fight ? part == 2 || part == 3 || part == 6 || part == 7 : part == 2 || part == 3 || part == 5 || part == 7 || part == 8; boolean gap = !fight && part == 5;
        // Four bars of build up, a stop on the last beat before something new begins.
        boolean stop = bar % 8 == 7 && step >= 12; if (stop) { if (step == 12 || step == 14) { voice(SNARE, 0.30f * soft, 1, 0, 9, 0.12f); voice(KICK, 0.5f * soft, 1, 0, 9, 0.02f); } if (step == 15) voice(OPEN, 0.12f * soft, 1, 0.2f, 9, 0.1f); return; }
        if (drums && !gap) {
            if (q.kick.charAt(step) == 'x') voice(KICK, 0.62f * soft * hum, 1, 0, 9, 0.02f);
            if (step == 4 || step == 12) voice(hot > 0.4f ? SNARE : RIM, (hot > 0.4f ? 0.36f : 0.30f) * soft * hum, 1, 0.05f, 9, 0.10f); else if (hot > 0.65f && (step == 7 || step == 10) && roll() < 0.5f) voice(SNARE, 0.09f * soft, 1, 0.05f, 9, 0.05f);
            if (step % 2 == 0) voice(HAT, (step % 4 == 2 ? 0.15f : 0.08f) * soft * hum, 1 + 0.03 * roll(), -0.25f, 9, 0.02f); if (step == 14 && bar % 2 == 1) voice(OPEN, 0.10f * soft, 1, -0.25f, 9, 0.04f);
            if (hot > 0.55f && step % 4 == 2) voice(TAMB, 0.13f * soft * hum, 1, 0.4f, 9, 0.06f);
        }
        char j = q.junk.charAt(two); if (j != '.' && (!fight || bar > 0 || true)) { int s = j == 'P' ? PAN : j == 'S' ? SPOON : j == 'O' ? POT : j == 'G' ? GLASS : CLAP; voice(s, (j == 'S' ? 0.14f : j == 'G' ? 0.13f : j == 'C' ? 0.26f : 0.20f) * soft * hum, j == 'O' ? (two % 4 == 0 ? 0.9 : 1.1) : 1, j == 'P' ? 0.45f : j == 'S' ? -0.5f : j == 'O' ? -0.15f : 0.2f, 9, 0.12f); }
        if (bass) { char b = q.low.charAt(two); if (b != '.') { int n = note(root, 0, 31); n += b == '1' ? 12 : b == '2' ? 7 : b == '3' ? 10 : b == '4' ? SORT[kind][0] < 5 ? SORT[kind][0] : 5 : b == '5' ? -2 : 0; tone(q.bass, n, 0.55f * soft * hum, 0, 0.28f); } }
        if (riff) { char r = q.riff.charAt(two); if (r != '.') tone(q.riffer, note(root, SORT[kind][r - 48], 55), (q.riffer == GUITAR ? 0.17f : 0.22f) * soft * hum, -0.45f, 0.5f); }
        if (stabs && q.stab.charAt(step) == 'x') for (int i = 0; i < 4; i++) tone(q.chords, note(root, SORT[kind][i], 58), 0.105f * soft * hum, 0.1f + 0.1f * i, step == 0 ? 0.7f : 0.22f);
        if (sings) { char s = q.song.charAt(bar % 4 * 16 + step); if (s != '.') { int m = step(q, s - 48 + (fight && part > 5 || part == 8 ? 2 : 0)), best = m; if (step % 8 == 0) { int far = 2; for (int i = -1; i < 4; i++) { int n = note(root, i < 0 ? 0 : SORT[kind][i], m - 6); if (Math.abs(n - m) < far) { far = Math.abs(n - m); best = n; } } } tone(q.lead, best, (q.lead == VIBES ? 0.27f : 0.24f) * soft * hum, 0.28f, 1.0f); } }
    }
    private static int step(Tune t, int s) { int m = t.key + t.scale[s % 7] + 12 * (s / 7); while (m < 67) m += 12; return m; }

    private void answer(int what, float loud, float pitch, float pan) {
        if (what == Sfx.WIN || what == Sfx.LOSS || what == Sfx.WON) duck = 0.2f;
        voice(what, loud * 0.5f, pitch, pan, 9, what >= Sfx.WIN && what <= Sfx.LOSS ? 0.4f : 0.10f);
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
