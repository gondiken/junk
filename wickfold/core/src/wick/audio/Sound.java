package wick.audio;

import wick.sim.Kind;

/**
 * All sound. Animals, feet, cloth and instruments are recordings (see assets/SOUND-CREDITS.txt); the tunes were written for the
 * game and are played on those instruments while it runs. render is called from the audio thread, everything else from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    /** The places of the recordings in assets/sounds.bin, in the order of tools/sounds.py. */
    public static final int TAP = 0, WOOD = 1, WOLF = 2, FALL = 3, BARK = 4, HOP = 5, STAMP = 6, SPLASH = 7, HOWL = 8, CLOTH = 9;
    private static final int PAW = 10, PADDLE = 12, SHEEP = 13, GOAT = 17, HONK = 18, ROBIN = 19, OWL = 20, CROW = 21;
    private static final int BELL = 22, GUITAR = 23, FLUTE = 30, BASS = 37, DULCIMER = 41, PIZZ = 42, FRAME = 43, DARBUKA = 44, JINGLE = 45, SHAKE = 46;
    private static final float[] LEVEL = {0.5f, 0.5f, 0.6f, 0.6f, 0.42f, 0.3f, 0.5f, 0.4f, 0.4f, 0.32f};

    public volatile boolean on = true, music = true;
    /** Another app is playing: its music goes first. */
    public volatile boolean otherMusic;
    /** Off while the game is out of sight. */
    public volatile boolean awake = true;

    // ---- Recordings ----------------------------------------------------------------------------------------------------

    private volatile short[][] data = new short[0][];
    private int[] rate = new int[0], note = new int[0];
    private float[] even = new float[0];

    /** Takes assets/sounds.bin: a count, then name, length, channels and rate of each recording, then all the samples. */
    public void load(byte[] b) {
        int n = word(b, 0), at = 4 + n * 28;
        short[][] d = new short[n][];
        int[] r = new int[n], m = new int[n];
        float[] e = new float[n];
        for (int i = 0; i < n; i++) {
            int o = 4 + i * 28, len = word(b, o + 16) * word(b, o + 20);
            r[i] = word(b, o + 24);
            d[i] = new short[len];
            for (int k = 0; k < len; k++, at += 2) d[i][k] = (short) (b[at] & 255 | b[at + 1] << 8);
            e[i] = 1;
            if (i >= BELL) {
                m[i] = i == BELL ? 60 : i == DULCIMER ? 69 : i == PIZZ ? 60 : i >= FRAME ? 0 : (b[o + 1] - '0') * 10 + b[o + 2] - '0';
                if (i >= FRAME) continue;
                // The notes were recorded at different strengths; here they sound alike.
                double sum = 0;
                int w = Math.min(len, r[i] * 3 / 4);
                for (int k = 0; k < w; k++) sum += d[i][k] * (double) d[i][k];
                e[i] = (float) Math.min(2.2, 0.17 * 32768 / Math.sqrt(sum / w));
            }
        }
        rate = r;
        note = m;
        even = e;
        data = d;
    }

    private static int word(byte[] b, int o) { return b[o] & 255 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | b[o + 3] << 24; }

    // ---- What the game asks for: a small ring between the two threads ----------------------------------------------------------

    private static final int ASK = 64, WIN = 100, HOME = 101, FAIL = 102, VOICE = 200;
    private final int[] askWhat = new int[ASK];
    private final float[] askLoud = new float[ASK], askPitch = new float[ASK], askPan = new float[ASK];
    private volatile int asked, heard;

    public void play(int what, float loud, float pitch, float pan) {
        int i = asked;
        if (i - heard >= ASK) return;
        askWhat[i & ASK - 1] = what;
        askLoud[i & ASK - 1] = loud;
        askPitch[i & ASK - 1] = pitch;
        askPan[i & ASK - 1] = pan;
        asked = i + 1;
    }

    /** One more is in: the bell at the gate, a step higher each time, so that the last one closes the tune. */
    public void home(int n, int all) { play(HOME, n, all, 0.1f); }

    public void bleat(Kind k, float loud, float pitch, float pan) {
        int what = k == Kind.GOAT ? GOAT : k == Kind.GOOSE ? HONK : -1;
        play(VOICE + (what < 0 ? 0 : what), loud * (k == Kind.LAMB ? 0.8f : 1), pitch * (k == Kind.LAMB ? 1.45f : k == Kind.RAM ? 0.72f : k == Kind.DARK ? 0.92f : 1), pan);
    }

    /** Every one of them, or enough of them. */
    public void win(boolean all) { play(WIN, all ? 1 : 0, 1, 0); }

    public void fail() { play(FAIL, 1, 1, 0); }

    private volatile float pawV, pawPan;
    private volatile boolean pawWet;

    /** The dog's own feet, for as long as it moves. */
    public void paws(float v, boolean wet, float pan) {
        pawV = v;
        pawWet = wet;
        pawPan = pan;
    }

    private volatile int place = 6;
    private volatile boolean playing;

    /** Which region's tune: 0 to 5, or 6 for the road and the box. */
    public void place(int region, boolean playing) {
        place = Math.max(0, Math.min(6, region));
        this.playing = playing;
        if (!playing) pawV = 0;
    }

    // ---- Voices --------------------------------------------------------------------------------------------------------------

    private static final int VOICES = 40;
    private final short[][] vData = new short[VOICES][];
    private final double[] vAt = new double[VOICES], vStep = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES], vEcho = new float[VOICES];
    /** Loudness now, and how it changes each frame: in, then out after so many frames. */
    private final float[] vNow = new float[VOICES], vIn = new float[VOICES], vOut = new float[VOICES];
    private final int[] vLeft = new int[VOICES], vKind = new int[VOICES];

    private void voice(int kind, int sample, float loud, double pitch, float pan, float in, float hold, float out, float echo) {
        if (sample >= data.length) return;
        int free = -1;
        double most = -1;
        for (int i = 0; i < VOICES; i++) {
            if (vData[i] == null) { free = i; break; }
            // None left: the one nearest its end goes.
            double done = vKind[i] == 2 ? 0 : vAt[i] / vData[i].length;
            if (done > most) { most = done; free = i; }
        }
        int i = free;
        vData[i] = data[sample];
        vAt[i] = 0;
        vStep[i] = pitch * rate[sample] / RATE;
        double a = (pan + 1) * Math.PI / 4;
        vL[i] = loud * even[sample] * (float) Math.cos(a) * 1.3f / 32768;
        vR[i] = loud * even[sample] * (float) Math.sin(a) * 1.3f / 32768;
        vEcho[i] = echo;
        vNow[i] = in <= 0 ? 1 : 0;
        vIn[i] = in <= 0 ? 1 : 1 / (in * RATE);
        vOut[i] = 1 / (out * RATE);
        vLeft[i] = (int) (hold * RATE);
        vKind[i] = kind;
    }

    /** One note on the instrument whose recordings start at first, from the nearest one there is. */
    private void tone(int first, int count, int midi, float loud, float pan, float in, float hold, float out, float echo) {
        int best = nearest(first, count, midi);
        if (best >= note.length) return;
        voice(1, best, loud, Math.pow(2, (midi - note[best]) / 12.0), pan, in, hold, out, echo);
    }

    private int nearest(int first, int count, int midi) {
        int best = first;
        for (int i = first; i < first + count && i < note.length; i++) if (Math.abs(note[i] - midi) < Math.abs(note[best] - midi)) best = i;
        return best;
    }

    // ---- The tunes -------------------------------------------------------------------------------------------------------------

    /** For each place: eighths a minute, eighths to a bar, the home note, then the seven steps of its scale. */
    private static final int[][] SCALE = {
        {318, 6, 55, 0, 2, 4, 5, 7, 9, 11}, {212, 8, 53, 0, 2, 4, 5, 7, 9, 11}, {228, 8, 50, 0, 2, 3, 5, 7, 9, 10}, {342, 6, 57, 0, 2, 4, 5, 7, 9, 10},
        {190, 8, 52, 0, 2, 3, 5, 7, 8, 11}, {264, 6, 50, 0, 2, 3, 5, 7, 9, 10}, {300, 6, 50, 0, 2, 4, 5, 7, 9, 10},
    };
    /** Two tunes of eight bars for each place: steps of the scale as digits (a is 10), a dot lets the note ring. */
    private static final String[][] LINE = {
        {"0.24.5|4.210.|1.24.3|2.1...|0.24.5|7.54.2|3.24.1|0.....", "7.7654|5.7...|4.4543|2.4...|3.3234|5.421.|1.2.31|0....."},
        {"0.2.4.21|3...2...|1.3.5.32|4.......|5.4.2.4.|3.2.1.2.|1.2.3.1.|0.......", "7..6.5.4|5..4.3..|4..3.2.1|2.......|3.4.5.7.|6.5.4.2.|1.2.4.1.|0......."},
        {"0.0.3210|4...3...|3.3.5432|4.......|7.6.5.4.|5.4.3.2.|3.2.1.2.|0.......", "4.4.7654|6...5...|3.3.6543|5...4...|2.2.5432|4.3.2.1.|3.1.2.1.|0......."},
        {"4.24.2|5.42..|3.13.1|4.21..|4.24.2|5.67..|6.4.21|0.....", "7.6.54|6.5.4.|5.4.32|4.....|3.4.56|7.5.42|3.1.2.|0....."},
        {"0...2.1.|0.......|4...5.4.|3.......|0...2.1.|4...3.2.|1.2.1...|0.......", "7...6.5.|4.......|5...4.3.|2.......|3.2.1.3.|2.1.0.2.|1...4...|0......."},
        {"4..5.4|2.....|3..4.3|1.....|2..4.5|7..6.4|5.4.3.|4.....", "9..8.7|8.7.5.|7..5.4|5.....|4..5.7|5.4.2.|3.2.1.|0....."},
        {"0.47.6|5.42..|3.56.5|4.....|0.47.6|5.46.4|3.21.2|0.....", "7.6.54|5.7...|4.3.21|2.4...|3.4.56|7.5.4.|3.2.12|0....."},
    };
    /** The chord under each bar, as the step of the scale it stands on. */
    private static final String[][] UNDER = {
        {"00400340", "03003340"}, {"03105340", "53003040"}, {"00340360", "06332060"}, {"03600360", "06303060"}, {"00030540", "00523040"}, {"00360030", "36030360"}, {"03300360", "03003060"},
    };
    /** Who carries the tune: guitar, flute, dulcimer, plucked fiddle, or the flute with the dulcimer. */
    private static final int G = 0, F = 1, D = 2, P = 3, FD = 4;
    private static final int[][] CAST = {{G, FD, G, F}, {G, F, D, F}, {D, G, FD, D}, {P, FD, G, P}, {P, G, F, P}, {F, G, D, F}, {D, G, FD, G}};
    /** What the drums do in a bar: B low skin, t light hand, j bells of the tambourine, s its shake. */
    private static final String[] DRUMS = {"B.tj.t", "B..tj.t.", "B.tB..j.", "B.tj.s", "B.....t.", "B..t..", "B.tj.t"};

    private int tick = -1, verse, tune = 6;
    private double toTick = 0.7 * RATE;
    private float loudMusic, loudAll;
    private int seed = 7;

    private float chance() {
        seed = seed * 1103515245 + 12345;
        return (seed >>> 8 & 0xFFFF) / 65536f;
    }

    private static int scale(int tune, int step) { return SCALE[tune][2] + 12 * (step / 7) + SCALE[tune][3 + step % 7]; }

    private void guitar(int midi, float loud, float pan, float hold) { tone(GUITAR, 7, midi, loud, pan, 0, hold, 0.35f, 0.2f); }

    private void lead(int who, int midi, float loud, float secs) {
        if (who == G) guitar(midi + 12 > 79 ? midi : midi + 12, loud * 0.62f, -0.2f, secs + 0.25f);
        if (who == F || who == FD) tone(FLUTE, 7, midi + 12 < 60 ? midi + 24 : midi + 12, loud * 0.24f, 0.25f, 0.02f, Math.min(1.1f, secs * 0.86f), 0.12f, 0.35f);
        if (who == D || who == FD) voice(1, DULCIMER, loud * (who == D ? 0.6f : 0.34f), Math.pow(2, (midi + 12 - note[DULCIMER]) / 12.0), -0.3f, 0, 1.2f, 0.4f, 0.3f);
        if (who == P) voice(1, PIZZ, loud * 0.7f, Math.pow(2, (midi + 12 - note[PIZZ]) / 12.0), -0.15f, 0, 1, 0.2f, 0.35f);
    }

    private void drum(int what, float loud, float pan) { voice(1, what, loud, 0.97 + 0.06 * chance(), pan, 0, 2, 0.1f, 0.18f); }

    private void beat() {
        tick++;
        int bars = 8, per = SCALE[tune][1];
        // Eight bars of a tune, and after every fourth verse two bars for the drums alone.
        boolean rest = verse % 5 == 4;
        if (tick >= per * (rest ? 2 : bars)) {
            tick = 0;
            verse++;
            rest = verse % 5 == 4;
        }
        if (tick % per == 0 && tune != place) {
            tune = place;
            per = SCALE[tune][1];
            tick = 0;
            verse = 0;
            rest = false;
        }
        double each = RATE * 60.0 / SCALE[tune][0];
        // The second of each pair comes a little late, as hands do.
        toTick += each * (per == 8 ? tick % 2 == 0 ? 1.08 : 0.92 : tick % 3 == 0 ? 1.06 : 0.97);
        int bar = tick / per, in = tick % per, turn = verse % 5, half = turn == 2 ? 1 : 0;
        char hit = DRUMS[tune].charAt(in);
        float feel = 0.88f + 0.2f * chance(), full = verse == 0 && bar < 4 ? 0.6f : 1;
        if (hit == 'B') drum(FRAME, 0.42f * feel * full, 0);
        if (hit == 't') drum(DARBUKA, 0.26f * feel * full, 0.3f);
        if (hit == 'j' && (verse > 0 || rest)) drum(JINGLE, 0.13f * feel, -0.35f);
        if (hit == 's' && verse > 0) drum(SHAKE, 0.11f * feel, -0.35f);
        if (rest) {
            if (in == per - 2 || in == per - 1) drum(DARBUKA, 0.22f * feel, 0.3f);
            return;
        }
        int root = UNDER[tune][half].charAt(bar) - '0', low = SCALE[tune][2] - 12 + (SCALE[tune][3 + root]);
        if (in == 0) tone(BASS, 4, low > 48 ? low - 12 : low, 0.30f * full, 0.05f, 0, (float) (each / RATE) * per * 0.6f, 0.2f, 0.1f);
        else if (in == per / 2 && per == 8) tone(BASS, 4, (low > 48 ? low - 12 : low) + (chance() < 0.5f ? 7 : 0), 0.22f, 0.05f, 0, 0.4f, 0.2f, 0.1f);
        // Two plucked strings on the light beats.
        if (per == 6 ? in == 2 || in == 5 : in == 2 || in == 6) {
            guitar(scale(tune, root + 2), 0.17f * feel, 0.35f, 0.3f);
            guitar(scale(tune, root + 4), 0.15f * feel, 0.4f, 0.3f);
        }
        String line = LINE[tune][half];
        char c = line.charAt(bar * (per + 1) + in);
        if (c == '.') return;
        int to = 1;
        while (in + to < per && line.charAt(bar * (per + 1) + in + to) == '.') to++;
        int step = c >= 'a' ? c - 'a' + 10 : c - '0', who = CAST[tune][turn % 4];
        lead(who, scale(tune, step), (in == 0 ? 1 : 0.84f) * feel, (float) (each / RATE) * to);
    }

    // ---- Single birds, with long quiet between ---------------------------------------------------------------------------------

    private static final int[] AIRS = {ROBIN, ROBIN, CROW, ROBIN, OWL, OWL, -1};
    private double toAir = 9 * RATE;

    private void air() {
        toAir += RATE * (14 + 16 * chance());
        int what = AIRS[place];
        if (what >= 0) voice(0, what, 0.13f, 0.96 + 0.08 * chance(), chance() * 1.4f - 0.7f, 0, 9, 0.1f, 0.6f);
    }

    private double toStep;
    private int foot;

    private void steps(int frames) {
        float v = pawV;
        toStep -= frames;
        if (v < 0.6f || toStep > 0) return;
        if (pawWet) voice(0, PADDLE, 0.12f, 0.9 + 0.2 * chance(), pawPan, 0, 1, 0.05f, 0.1f);
        else voice(0, PAW + (foot++ & 1), 0.05f + 0.012f * Math.min(8, v), 1.15 + 0.15 * chance(), pawPan, 0, 1, 0.05f, 0.05f);
        toStep = RATE * (pawWet ? 0.42 : Math.max(0.085, 0.24 - 0.02 * v)) * (0.9 + 0.2 * chance());
    }

    // ---- Mixing ------------------------------------------------------------------------------------------------------------------

    /** The room behind the screen answers: four echoes that feed each other, losing their brightness as they go. */
    private static final int[] BACK = {3547, 4231, 5381, 6317};
    private final float[][] line = {new float[BACK[0]], new float[BACK[1]], new float[BACK[2]], new float[BACK[3]]};
    private final int[] lineAt = new int[4];
    private final float[] dull = new float[4];
    private float limit = 1;

    private void take(int i) {
        int what = askWhat[i];
        float loud = askLoud[i];
        int home = SCALE[tune][2] + 12;
        if (what == HOME) {
            int[] up = {0, 2, 4, 7, 9};
            int n = Math.max(0, (int) loud - 1), all = (int) askPitch[i], s = Math.max(0, 9 - all) + n;
            boolean minor = SCALE[tune][5] == 3;
            int h = home + 12 * Math.min(1, s / 5) + (s >= 10 ? 12 : up[s % 5]);
            if (minor && s < 10 && s % 5 == 2) h--;
            voice(0, BELL, 0.34f, Math.pow(2, (h - note[BELL]) / 12.0), askPan[i], 0, 1.4f, 0.8f, 0.4f);
            voice(0, WOOD, 0.12f, 1.2, askPan[i], 0, 1, 0.05f, 0.1f);
        } else if (what == WIN) {
            int[] up = {0, 4, 2, 4, 7, 9};
            int count = loud > 0 ? 6 : 4;
            double now = 0.05;
            for (int k = 0; k < count; k++) {
                int m = SCALE[tune][2] + 12 * (up[k] / 7) + SCALE[tune][3 + up[k] % 7] + 12;
                later(GUITAR, m, 0.42f, now, -0.2f);
                later(DULCIMER, m, 0.32f, now, 0.2f);
                later(FRAME, 0, 0.32f, now, 0);
                now += k == 1 || k == 3 ? 0.3 : 0.15;
            }
            later(BELL, home + 12, 0.34f, now + 0.05, 0);
            later(JINGLE, 0, 0.3f, now + 0.05, 0);
            // The band steps back for it, and starts again from the top.
            toTick = Math.max(toTick, RATE * 3.2);
            tick = -1;
            verse = 0;
        } else if (what == FAIL) {
            later(GUITAR, scale(tune, 4), 0.42f, 0.1, 0);
            later(GUITAR, scale(tune, 2), 0.4f, 0.5, 0);
            later(GUITAR, scale(tune, 0), 0.42f, 0.95, 0);
            later(FRAME, 0, 0.4f, 0.95, 0);
            toTick = Math.max(toTick, RATE * 2.8);
            tick = -1;
            verse = 0;
        } else if (what >= VOICE) {
            int s = what - VOICE;
            float level = s == HONK ? 0.24f : 0.27f;
            // Never the same sheep twice in a row.
            if (s == 0) {
                lastSheep = (lastSheep + 1 + (int) (chance() * 3)) % 4;
                s = SHEEP + lastSheep;
                if (lastSheep == 0) level = 0.18f;
            }
            voice(0, s, level * loud, askPitch[i] * (0.95 + 0.1 * chance()), askPan[i], 0, 9, 0.05f, 0.12f);
        } else voice(0, what, loud * LEVEL[what], askPitch[i] * (0.97 + 0.06 * chance()), askPan[i], 0, 9, 0.05f, what == HOWL ? 0.7f : 0.1f);
    }

    private int lastSheep;
    private static final int LATE = 24;
    private final int[] lateNote = new int[LATE], lateWhat = new int[LATE];
    private final float[] lateLoud = new float[LATE], latePan = new float[LATE];
    private final double[] lateAt = new double[LATE];

    private void later(int what, int midi, float loud, double secs, float pan) {
        for (int i = 0; i < LATE; i++) if (lateLoud[i] == 0) {
            lateWhat[i] = what;
            lateNote[i] = midi;
            lateLoud[i] = loud;
            latePan[i] = pan;
            lateAt[i] = secs * RATE;
            return;
        }
    }

    private float[] mixL = new float[0], mixR = mixL, mixE = mixL;

    /** Fills frames of 16-bit stereo. */
    public void render(short[] out, int frames) {
        if (mixL.length < frames) {
            mixL = new float[frames];
            mixR = new float[frames];
            mixE = new float[frames];
        }
        for (int i = 0; i < frames; i++) mixL[i] = mixR[i] = mixE[i] = 0;
        while (heard != asked) {
            take(heard & ASK - 1);
            heard = heard + 1;
        }
        boolean tunes = music && !otherMusic && awake;
        if (tunes || loudMusic > 0.01f) {
            toTick -= frames;
            if (toTick <= 0) beat();
        }
        for (int i = 0; i < LATE; i++) if (lateLoud[i] > 0 && (lateAt[i] -= frames) <= 0) {
            // Answers to the player: they play as sounds even with the music off.
            int s = lateWhat[i];
            if (s == GUITAR) s = nearest(GUITAR, 7, lateNote[i]);
            voice(0, s, lateLoud[i], lateNote[i] == 0 ? 1 : Math.pow(2, (lateNote[i] - note[s]) / 12.0), latePan[i], 0, 2.4f, 0.4f, 0.4f);
            lateLoud[i] = 0;
        }
        steps(frames);
        toAir -= frames;
        if (toAir <= 0 && awake) air();
        float wantMusic = tunes ? playing ? 0.78f : 1 : 0, wantAll = on && awake ? 1 : 0, ease = Math.min(1, frames / (RATE * 0.35f));
        float m0 = loudMusic, a0 = loudAll;
        loudMusic += (wantMusic - loudMusic) * ease;
        loudAll += (wantAll - loudAll) * ease;
        for (int v = 0; v < VOICES; v++) if (vData[v] != null) mix(v, frames, vKind[v] == 1 ? m0 : a0, vKind[v] == 1 ? loudMusic : loudAll);
        for (int i = 0; i < frames; i++) {
            float in = mixE[i], a = 0, b = 0, sum = 0;
            for (int k = 0; k < 4; k++) {
                float x = line[k][lineAt[k]];
                dull[k] += (x - dull[k]) * 0.32f;
                sum += dull[k];
            }
            for (int k = 0; k < 4; k++) {
                float x = line[k][lineAt[k]];
                line[k][lineAt[k]] = in + (dull[k] - sum * 0.5f) * 0.80f;
                if (++lineAt[k] == BACK[k]) lineAt[k] = 0;
                if ((k & 1) == 0) a += x; else b += x;
            }
            float l = mixL[i] + a * 0.22f, r = mixR[i] + b * 0.22f, top = Math.max(Math.abs(l), Math.abs(r)) * limit;
            if (top > 0.89f) limit *= 0.89f / top; else limit += (1 - limit) * 0.00004f;
            out[i * 2] = (short) (l * limit * 32767);
            out[i * 2 + 1] = (short) (r * limit * 32767);
        }
    }

    private void mix(int v, int frames, float from, float to) {
        short[] d = vData[v];
        double at = vAt[v], step = vStep[v];
        float now = vNow[v], l = vL[v], r = vR[v], e = vEcho[v] * 0.5f * (l + r), g = from, dg = (to - from) / frames;
        int left = vLeft[v], end = d.length - 2;
        for (int i = 0; i < frames; i++) {
            int k = (int) at;
            if (k >= end) {
                vData[v] = null;
                return;
            }
            if (left > 0) {
                left--;
                if (now < 1) now = Math.min(1, now + vIn[v]);
            } else {
                now -= vOut[v];
                if (now <= 0) {
                    vData[v] = null;
                    return;
                }
            }
            // Recordings end in the middle of a sound now and then: the last hundredth fades.
            float s = (d[k] + (d[k + 1] - d[k]) * (float) (at - k)) * now * g, tail = (end - k) * 0.004f;
            if (tail < 1) s *= tail;
            mixL[i] += s * l;
            mixR[i] += s * r;
            mixE[i] += s * e;
            g += dg;
            at += step;
        }
        vAt[v] = at;
        vNow[v] = now;
        vLeft[v] = left;
    }
}
