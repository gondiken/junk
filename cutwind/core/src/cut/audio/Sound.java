package cut.audio;

/**
 * All sound. Paper, cloth, line and instruments are recordings (assets/sound-credits.txt); the tunes were written for the game and are
 * played on them while it runs, busier when lines are sawing. render is called from the sound thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int DART = 0, FLUTTER = 1, SAW = 2, SNAP = 3, STRAND = 4, BUMP = 5, TAP = 6, PAPER = 7, PRESS = 8, CHEER = 9, CROSS = 10, LAUNCH = 11, WEAR = 12, REEL = 13;
    private static final int KOTO = 14, GUITAR = 15, DULCIMER = 16, BASS = 17, KALIMBA = 18, PIZZ = 19, BANJO = 20, HARP = 21, DUM = 22, TEK = 23, FRAME = 24, JINGLE = 25, SHAKE = 26, CLAP = 27, WILD = 28;
    private static final float[] LEVEL = {0.34f, 0.30f, 0.42f, 0.9f, 0.62f, 0.6f, 0.45f, 0.5f, 0.6f, 0.4f, 0.32f, 0.5f, 0.5f, 0.3f};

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

    // ---- What the game asks for: a ring between the two threads ----------------------------------------------------------------

    private static final int ASK = 64, WIN = 100, WON = 101, LOSE = 102;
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

    /** A rival's line is cut; all: that was the match. */
    public void win(boolean all) { play(all ? WON : WIN, 1, 1, 0); }
    public void lose() { play(LOSE, 1, 1, 0); }

    private volatile int place;
    private volatile boolean fight;
    private volatile float heat;

    public void place(int place, boolean fight, float heat) {
        this.place = place;
        this.fight = fight;
        this.heat = heat;
    }

    // ---- Voices --------------------------------------------------------------------------------------------------------------------

    private static final int VOICES = 36;
    private final short[][] vData = new short[VOICES][];
    private final double[] vAt = new double[VOICES], vStep = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES], vEcho = new float[VOICES], vNow = new float[VOICES], vOut = new float[VOICES];
    private final int[] vLeft = new int[VOICES];

    private void voice(int s, float loud, double pitch, float pan, float hold, float echo) {
        if (s >= data.length) return;
        int free = 0;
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
        if (s < note.length) voice(s, loud, Math.pow(2, (midi - note[s]) / 12.0), pan, hold, 0.30f);
    }

    // ---- The tunes. Each place has its own beat, scale and song -----------------------------------------------------------------------

    /** Seconds for each eighth, home note, instrument of the song, of its answer, and the scale. */
    private static final float[] EIGHTH = {0.205f, 0.200f, 0.215f, 0.190f, 0.200f, 0.225f};
    private static final int[] HOME = {62, 67, 60, 64, 62, 57}, LEAD = {KOTO, BANJO, GUITAR, DULCIMER, KOTO, KALIMBA}, SECOND = {GUITAR, PIZZ, PIZZ, HARP, GUITAR, HARP};
    private static final int[][] SCALE = {{0, 2, 4, 5, 7, 9, 10}, {0, 2, 4, 5, 7, 9, 11}, {0, 2, 4, 7, 9, 12, 14}, {0, 2, 3, 5, 7, 9, 10}, {0, 1, 4, 5, 7, 8, 10}, {0, 2, 3, 5, 7, 8, 10}};
    /** The strokes of a bar: D low, t high, . none. */
    private static final String[] BEAT = {"D.t.D.t.t", "D..t.tD..t.t", "D.t..tD.t.t.", "D..t.t.D..t.t.", "Dt.tD.t.Dt.tDtt.", "D..t..D.t.D..t.Dt.t."};
    /** Songs, a step of the scale for each eighth, - for none; the bars go A A B A C C B A. */
    private static final String[][] SONG = {
        {"0 - 2 - 4 - 5 4 2", "4 - 5 - 6 - 4 5 4", "7 - 6 - 5 - 4 2 0"},
        {"0 - 2 4 - 2 5 - 4 2 - 1", "4 - 5 7 - 5 4 - 2 1 - 0", "7 - 7 6 - 5 4 5 4 2 - 4"},
        {"0 - 1 - 2 3 - 2 - 1 2 -", "4 - 3 - 2 3 - 5 - 4 3 -", "5 - 6 - 5 4 3 4 - 3 2 1"},
        {"0 - - 2 - 4 - 3 - - 2 - 1 -", "4 - - 5 - 6 - 7 - - 6 - 4 -", "7 - 6 5 - 4 - 5 - 4 3 - 2 -"},
        {"0 1 2 - 2 3 2 1 0 - 1 - 2 1 0 -", "4 - 5 4 3 - 4 3 2 - 3 2 1 - 2 1", "7 - 6 5 4 - 5 4 3 4 3 2 1 2 1 0"},
        {"0 - - 2 - - 4 - 3 - 2 - - 1 - - 2 - - -", "4 - - 5 - - 7 - 6 - 5 - - 4 - - 3 - 2 -", "7 - 9 7 - 5 6 - 4 - 5 - 4 3 - 2 1 - 0 -"},
    };
    private static final int[] FORM = {0, 0, 1, 0, 2, 2, 1, 0}, ROOT = {0, 0, 3, 0, 4, 3, 4, 0};
    private final int[][][] song = new int[6][3][];
    private int tune = -1, bar, step;
    private double wait = 0.4;
    private float wild = 9;
    private int odd = 7;

    public Sound() {
        for (int p = 0; p < 6; p++) for (int s = 0; s < 3; s++) {
            String[] t = SONG[p][s].split(" ");
            song[p][s] = new int[t.length];
            for (int i = 0; i < t.length; i++) song[p][s][i] = t[i].equals("-") ? -1 : Integer.parseInt(t[i]);
        }
    }

    private float roll() { odd = odd * 1103515245 + 12345; return (odd >>> 8 & 0xffff) / 65536f; }

    private int pitch(int p, int s) { return HOME[p] + SCALE[p][s % 7] + 12 * (s / 7); }

    private void beat() {
        int p = place;
        if (p != tune) { tune = p; bar = step = 0; }
        boolean f = fight;
        float h = heat, swing = (0.88f + 0.12f * roll()) * duck;
        String b = BEAT[p];
        int n = b.length(), part = FORM[bar % 8], root = ROOT[bar % 8];
        int[] t = song[p][part];
        boolean second = bar / 8 % 2 == 1;
        int s = t[step % t.length];
        if (s >= 0) {
            tone(second ? SECOND[p] : LEAD[p], pitch(p, s), (f ? 0.24f : 0.27f) * swing * (step == 0 ? 1.15f : 1), -0.25f, 1.2f);
            // The answer, a third or a sixth below, on the longer notes.
            if (bar % 2 == 1 && step % 3 == 0) tone(second ? LEAD[p] : SECOND[p], pitch(p, s + 5) - 12, 0.12f * swing, 0.35f, 0.9f);
        }
        char c = b.charAt(step);
        if (c == 'D') {
            int m = HOME[p] - 24 + SCALE[p][root];
            if (step > 0 && step >= n / 2) m += 7;
            while (m < 33) m += 12;
            while (m > 48) m -= 12;
            tone(BASS, m, 0.30f * duck, 0, 0.5f);
        }
        if (f) {
            if (c == 'D') { voice(DUM, 0.42f * swing, 0.82, 0.05f, 9, 0.1f); if (step == 0) voice(FRAME, 0.30f, 1, 0, 9, 0.1f); }
            if (c == 't') voice(TEK, 0.24f * swing, 1.35, 0.3f, 9, 0.1f);
            if (c == '.' && h > 0.35f) voice(TEK, 0.13f * swing, 1.6, 0.4f, 9, 0.1f);
            if (step % 2 == 0) voice(SHAKE, 0.08f + 0.10f * h, 1.1 + 0.05 * roll(), -0.4f, 9, 0);
            if (h > 0.5f && c != '.') voice(JINGLE, 0.13f, 1, -0.3f, 9, 0.1f);
        } else if (c == 'D' && step == 0) voice(FRAME, 0.2f, 1, 0, 9, 0.2f);
        if (++step >= n) { step = 0; bar++; }
    }

    /** One of the place's own voices, once in a while. */
    private void wild(float dt) {
        wild -= dt;
        if (wild > 0 || fight) return;
        wild = 14 + 16 * roll();
        int[] who = {0, 1, 0, 3, 2, 4};
        voice(WILD + who[place], 0.10f, 0.95 + 0.1 * roll(), roll() - 0.5f, 9, 0.5f);
    }

    private final int[] tuneAt = new int[24], tuneWhat = new int[24], tuneMidi = new int[24];
    private int tunes;

    private void later(float secs, int what, int midi) {
        if (tunes == tuneAt.length) return;
        tuneAt[tunes] = (int) (secs * RATE);
        tuneWhat[tunes] = what;
        tuneMidi[tunes++] = midi;
    }

    private float duck = 1;

    private void answer(int what, float loud, float pitch, float pan) {
        if (what < LEVEL.length) { voice(what, loud * LEVEL[what], pitch, pan, 9, what == SNAP || what == STRAND ? 0.35f : 0.12f); return; }
        int p = place;
        if (what == LOSE) {
            duck = 0.25f;
            int[] d = {4, 2, 1, 0};
            for (int i = 0; i < 4; i++) later(0.35f + i * 0.17f, GUITAR, pitch(p, d[i]) - 12);
            return;
        }
        duck = 0.3f;
        int[] u = what == WON ? new int[]{0, 2, 4, 7, 9, 11, 14} : new int[]{0, 2, 4, 7};
        for (int i = 0; i < u.length; i++) { later(0.3f + i * 0.085f, LEAD[p], pitch(p, u[i])); if (i % 2 == 0) later(0.3f + i * 0.085f, DUM, 0); }
        if (what == WON) {
            for (int i = 0; i < 3; i++) later(1.0f + i * 0.02f, HARP, pitch(p, new int[]{7, 9, 11}[i]));
            later(0.95f, CLAP, 0); later(1.15f, CLAP, 0); later(1.25f, CLAP, 0); later(1.45f, CLAP, 0);
            voice(CHEER, 0.30f, 1.12, 0, 9, 0.2f);
        }
    }

    // ---- Mixing ----------------------------------------------------------------------------------------------------------------------------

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
        boolean playing = music && !otherMusic && data.length > 0;
        if (playing) {
            wait -= n / (double) RATE;
            if (wait <= 0) { wait += EIGHTH[place] * (fight ? 1 - 0.06 * heat : 1.18); beat(); }
        }
        if (on && data.length > 0) wild(n / (float) RATE);
        duck = Math.min(1, duck + n / (float) RATE * 0.45f);
        for (int i = 0; i < tunes; i++) {
            tuneAt[i] -= n;
            if (tuneAt[i] > 0) continue;
            if (tuneMidi[i] > 0) tone(tuneWhat[i], tuneMidi[i], 0.36f, 0, 1.6f); else voice(tuneWhat[i], 0.42f, 1, 0, 9, 0.2f);
            tunes--;
            tuneAt[i] = tuneAt[tunes]; tuneWhat[i] = tuneWhat[tunes]; tuneMidi[i] = tuneMidi[tunes];
            i--;
        }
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
            // A small courtyard: four walls at different distances, each a little darker.
            int m = ROOM - 1;
            float wl = roomL[at - 2311 & m] * 0.36f + roomR[at - 4793 & m] * 0.32f, wr = roomR[at - 2917 & m] * 0.36f + roomL[at - 5591 & m] * 0.32f;
            dampL += (wl - dampL) * 0.35f;
            dampR += (wr - dampR) * 0.35f;
            roomL[at] = el + dampL;
            roomR[at] = er + dampR;
            at = at + 1 & m;
            gain += (to - gain) * 0.0008f;
            l = (l + dampL * 1.2f) * gain * 0.95f;
            r = (r + dampR * 1.2f) * gain * 0.95f;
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
