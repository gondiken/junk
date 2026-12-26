package rule.audio;

import rule.game.Sfx;

/**
 * All sound. Everything is recorded (assets/sound-credits.txt); the six tunes were written for the game and are played on recorded
 * instruments while it runs: with a gentle beat in the menus, thinned out to slow chords with long rests while a carpet is woven.
 * render is called from the sound thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    private static final int FELT = Sfx.COUNT, KEYS = FELT + 1, GUITAR = FELT + 2, VIBES = FELT + 3, KALIMBA = FELT + 4, PLUCK = FELT + 5, MARIMBA = FELT + 6, BASS = FELT + 7, KICK = FELT + 8, BRUSH = FELT + 9, RIM = FELT + 10, HAT = FELT + 11, SHAKE = FELT + 12, CONGA = FELT + 13;
    private static final float[] LEVEL = {0.42f, 0.50f, 0.55f, 0.20f, 0.30f, 0.30f, 0.25f, 0.60f, 0.45f, 0.65f, 0.28f, 0.60f, 0.55f, 0.5f, 0.45f, 0.5f, 0.45f, 0.45f, 0.34f, 0.42f, 0.42f, 0.42f, 0.38f, 0.42f, 0.35f, 0.20f, 0.45f};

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

    private volatile boolean table;
    private volatile float late;

    /** Whether a carpet is on the loom (1) or a page is open (0), and how much of it is done: towards the end the tunes grow a little fuller. */
    public void place(int place, float late) { table = place >= 1; this.late = late; }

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

    /** Kinds of chords: four notes above the root. */
    private static final int[][] SORT = {{4, 7, 11, 14}, {3, 7, 10, 14}, {5, 7, 10, 14}, {4, 7, 9, 14}, {4, 9, 10, 14}, {3, 7, 10, 17}};
    /** One tune: its key, seconds a sixteenth, swing, who sings and who plays the chords, eight chords as root and kind, and four bars of melody in steps of the scale. */
    private static final class Tune {
        final int key, lead, base; final float pace, swing; final int[] chord; final int[] song = new int[64]; final String kick; final int[] scale;
        Tune(int key, boolean minor, float pace, float swing, int lead, int base, String kick, String melody, int... chord) {
            this.key = key; this.pace = pace; this.swing = swing; this.lead = lead; this.base = base; this.kick = kick; this.chord = chord;
            scale = minor ? new int[]{0, 2, 3, 5, 7, 9, 10} : new int[]{0, 2, 4, 5, 7, 9, 11};
            String t = melody.replace(" ", "");
            for (int i = 0; i < 64; i++) song[i] = t.charAt(i) == '.' ? -1 : t.charAt(i) - '0';
        }
    }
    private static final Tune[] ALL = {
        new Tune(65, false, 0.172f, 0.10f, VIBES, FELT, "x.....x...x.....", "4...2.1.....2... 4...5.4......... 7...6.4.....2... 1.......2.......", 5, 0, 2, 1, 7, 1, 0, 2, 10, 0, 9, 1, 7, 1, 0, 2),
        new Tune(67, false, 0.158f, 0.06f, GUITAR, KEYS, "x..x......x.....", "2.4...5.4...2... 1...2.....4..... 7.6...4.5...4... 2...1...0.......", 7, 0, 4, 1, 0, 0, 2, 2, 7, 0, 11, 1, 9, 1, 2, 4),
        new Tune(62, true, 0.180f, 0.14f, KALIMBA, FELT, "x.......x.x.....", "..0.2...4..4.... ..6.4...2....... ..0.2...4..7.... 6...4...2.......", 2, 1, 7, 4, 2, 1, 0, 3, 10, 0, 5, 0, 7, 1, 9, 2),
        new Tune(70, false, 0.166f, 0.04f, PLUCK, KEYS, "x.....x.....x...", "4.4...5...2..... 4.4...7...6..... 5.5...4...2..... 1...2...0.......", 10, 0, 7, 5, 3, 0, 5, 2, 7, 1, 2, 1, 3, 0, 5, 4),
        new Tune(64, true, 0.190f, 0.08f, MARIMBA, FELT, "x..x..x...x.....", "4.....2.4....... 6.....4.2....... 4.....2.0...1... 2...............", 4, 1, 9, 4, 0, 0, 2, 3, 9, 1, 2, 4, 7, 0, 11, 2),
        new Tune(68, false, 0.162f, 0.12f, VIBES, GUITAR, "x...x.....x.....", "2...3.4......... 6...5.4...2..... 4...3.2...1..... 0.......4.......", 8, 0, 1, 0, 5, 1, 3, 4, 1, 0, 0, 5, 10, 1, 3, 2)};
    private int tune = -1, bar, step, rest;
    private boolean was;
    private double wait = 0.4;
    private int odd = (int) System.nanoTime() | 1;
    private float roll() { odd = odd * 1103515245 + 12345; return (odd >>> 8 & 0xffff) / 65536f; }

    /** A note of the chord in the middle of the keyboard. */
    private static int note(int root, int up, int low) { int n = root + up; while (n < low) n += 12; while (n >= low + 12) n -= 12; return n; }

    private static int pitch(Tune t, int s, int root, int kind, boolean on) {
        int m = t.key + t.scale[s % 7] + 12 * (s / 7), best = m, far = 3;
        if (!on) return m;
        for (int u : SORT[kind]) { int n = note(root, u, m - 6), q = Math.abs(n - m); if (q < far) { far = q; best = n; } }
        return best;
    }

    private float duck = 1;

    /** A new tune, never the one just heard. */
    private void other() { int n; do n = (int) (roll() * ALL.length) % ALL.length; while (n == tune); tune = n; bar = step = 0; }

    private double beat() {
        boolean t = table;
        if (tune < 0) other();
        if (t != was) { was = t; rest = 0; other(); return 0.6; }
        if (rest > 0) { rest--; return 0.5; }
        Tune q = ALL[tune];
        int k = bar % 8, root = q.chord[k * 2], kind = q.chord[k * 2 + 1];
        if (t) still(q, root, kind); else full(q, root, kind);
        double w = q.pace * (t ? 1.25 - 0.1 * late : 1) * (step % 2 == 0 ? 1 + q.swing : 1 - q.swing);
        if (++step >= 16) {
            step = 0;
            bar++;
            // While weaving, a tune of about a minute and then as long a silence.
            if (bar >= (t ? 16 : 32)) { rest = t ? 40 + (int) (roll() * 40) : 5; other(); }
        }
        return w;
    }

    /** In the menus: everybody plays. */
    private void full(Tune q, int root, int kind) {
        float soft = (0.62f + 0.05f * roll()) * duck;
        int part = bar / 4 % 8, low = note(root, 0, 33);
        if (step == 0 || step == 6 && bar % 2 == 1 || step == 10 && part % 3 == 2) for (int i = 0; i < 4; i++) tone(q.base, note(root, SORT[kind][i], 57), (step == 0 ? 0.19f : 0.12f) * soft, -0.3f + 0.2f * i, step == 0 ? 2.0f : 0.8f);
        if (part > 0) {
            if (step == 0) tone(BASS, low, 0.42f * soft, 0, 0.8f);
            if (step == 7) tone(BASS, low + 7, 0.22f * soft, 0, 0.2f);
            if (step == 10) tone(BASS, low + (bar % 2 == 0 ? 12 : 0), 0.30f * soft, 0, 0.5f);
        }
        boolean sings = part == 1 || part == 2 || part == 4 || part == 6 || part == 7;
        int s = sings ? q.song[bar % 4 * 16 + step] : -1;
        if (s >= 0) tone(q.lead, pitch(q, s + (part >= 6 ? 2 : 0), root, kind, step % 4 == 0), 0.25f * soft, 0.25f, 1.4f);
        // Between the verses a broken chord runs, each time on another instrument.
        if (!sings && part != 0 && step % 3 == 0) tone(part == 3 ? MARIMBA : KALIMBA, note(root, SORT[kind][(step / 3 + bar) % 4], 69), 0.11f * soft, -0.4f + 0.05f * step, 0.5f);
        if (part < 1) return;
        if (q.kick.charAt(step) == 'x') voice(KICK, 0.50f * soft, 1, 0, 9, 0.03f);
        if (step == 4 || step == 12) { voice(tune % 2 == 0 ? RIM : BRUSH, 0.15f * soft, 1, 0.12f, 9, 0.28f); voice(BRUSH, 0.13f * soft, 1, 0.1f, 9, 0.15f); }
        if (step % 2 == 0) voice(HAT, (step % 4 == 2 ? 0.09f : 0.04f) * soft, 1 + 0.04 * roll(), -0.25f, 9, 0.02f);
        else if (part > 2) voice(SHAKE, (0.03f + 0.025f * roll()) * soft, 1.05 + 0.05 * roll(), 0.35f, 9, 0);
        if (part > 3 && (step == 3 || step == 11 || step == 14)) voice(CONGA, 0.12f * soft, step == 14 ? 1.2 : 1, -0.35f, 9, 0.1f);
    }

    /** While a carpet is woven: long chords, a note here and there. */
    private void still(Tune q, int root, int kind) {
        float soft = (0.40f + 0.10f * late) * duck;
        if (step == 0 && bar % 2 == 0 || step == 0 && late > 0.6f) { for (int i = 0; i < 4; i++) tone(q.base, note(root, SORT[kind][i], 57), 0.16f * soft, -0.3f + 0.2f * i, 3.2f); tone(BASS, note(root, 0, 33), 0.28f * soft, 0, 1.2f); }
        int s = q.song[bar % 4 * 16 + step];
        if (s >= 0 && bar >= 2 && (step % 4 == 0 || late > 0.6f) && roll() < 0.8f) tone(q.lead, pitch(q, s, root, kind, true), 0.21f * soft, roll() - 0.5f, 2.2f);
    }

    private void answer(int what, float loud, float pitch, float pan) {
        if (what == Sfx.WIN || what == Sfx.LOSS || what == Sfx.WONDER) duck = 0.2f;
        voice(what, loud * LEVEL[what], pitch, pan, 9, what == Sfx.TOWN || what == Sfx.GROW || what == Sfx.LEARN || what == Sfx.GIFT || what == Sfx.FRIEND || what >= Sfx.WONDER && what <= Sfx.LOSS ? 0.4f : 0.10f);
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
