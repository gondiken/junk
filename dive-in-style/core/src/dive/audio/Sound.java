package dive.audio;

/**
 * All sound. Water, wood, cloth, crowd and instruments are recordings (see assets/SOUND-CREDITS.txt); the tunes were written for the game
 * and are played on them while it runs. render is called from the audio thread, everything else from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    /** The places of the recordings in assets/sounds.bin, in the order of tools/sounds.py. */
    public static final int TAP = 0, CROUCH = 1, CURL = 2, TWIST = 3, LEAP = 4, PLANK = 5, OPEN = 6, HOOP = 7, GULL = 8, RISE = 9, TURN = 10;
    private static final int RIP = 11, SMALL = 12, PLUNGE = 13, BIG = 14, BUBBLES = 15, CLAP = 16, CHEER = 17, LAUGH = 18;
    private static final int BASS = 19, KEYS = 20, MARIMBA = 21, HARP = 22, GUITAR = 23, MUTED = 24, PIANO = 25, BELL = 26;
    private static final int KICK = 27, SNARE = 28, HANDS = 29, HAT = 30, SHAKER = 31, CONGA = 32, MUTE = 33, DRUM = 34;
    private static final int[] NOTE = {28, 60, 72, 72, 57, 52, 72, 72};
    private static final float[] LEVEL = {0.45f, 0.16f, 0.30f, 0.34f, 0.42f, 0.46f, 0.20f, 0.42f, 0.5f, 0.34f, 0.10f};

    public volatile boolean on = true, music = true;
    /** Another app is playing: its music goes first. */
    public volatile boolean otherMusic;
    /** Off while the game is out of sight. */
    public volatile boolean awake = true;

    private volatile short[][] data = new short[0][];
    private int[] rate = new int[0];

    /** Takes assets/sounds.bin: a count, then name, length and rate of each recording, then all the samples. */
    public void load(byte[] b) {
        int n = word(b, 0), at = 4 + n * 16;
        short[][] d = new short[n][];
        int[] r = new int[n];
        for (int i = 0; i < n; i++) {
            int len = word(b, 4 + i * 16 + 8);
            r[i] = word(b, 4 + i * 16 + 12);
            d[i] = new short[len];
            for (int k = 0; k < len; k++, at += 2) d[i][k] = (short) (b[at] & 255 | b[at + 1] << 8);
        }
        rate = r;
        data = d;
    }

    private static int word(byte[] b, int o) { return b[o] & 255 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | b[o + 3] << 24; }

    // ---- What the game asks for: a small ring between the two threads -------------------------------------------------------------

    private static final int ASK = 64, SPLASH = 100, HALF = 110, RESULT = 120, ENDED = 130, TIED = 131;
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

    /** how: 0 flop to 3 perfect. */
    public void splash(int how, float loud, float pan) { play(SPLASH + how, loud, 1, pan); }
    /** One more half turn: a step up the scale each time. */
    public void turn(int n) { play(HALF, 1, n, 0); }
    public void result(int how, boolean more, boolean mine) { play(RESULT + how, mine ? 1 : 0.55f, more ? 2 : 1, 0); }
    public void tie() { play(TIED, 1, 1, 0); }
    public void end(boolean won) { play(ENDED, won ? 1 : 0, 1, 0); }

    private volatile boolean flying;

    /** In the air the band holds its breath. */
    public void air(boolean up) { flying = up; }

    private volatile int place = -1;
    private volatile boolean playing;

    /** Which tune: -1 for the menus, or the pot being played. */
    public void place(int place) {
        this.place = place;
        playing = place >= 0;
        if (!playing) flying = false;
    }

    // ---- Voices -------------------------------------------------------------------------------------------------------------------

    private static final int VOICES = 44;
    private final short[][] vData = new short[VOICES][];
    private final double[] vAt = new double[VOICES], vStep = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES], vEcho = new float[VOICES], vNow = new float[VOICES], vOut = new float[VOICES];
    private final int[] vLeft = new int[VOICES], vWait = new int[VOICES];
    private final boolean[] vTune = new boolean[VOICES];

    private void voice(boolean tune, int sample, float loud, double pitch, float pan, float wait, float hold, float out, float echo) {
        if (sample >= data.length) return;
        int free = -1;
        double most = -1;
        for (int i = 0; i < VOICES; i++) {
            if (vData[i] == null) { free = i; break; }
            double done = vAt[i] / vData[i].length;
            if (done > most) { most = done; free = i; }
        }
        int i = free;
        vData[i] = data[sample];
        vAt[i] = 0;
        vStep[i] = pitch * rate[sample] / RATE;
        double a = (Math.max(-1, Math.min(1, pan)) + 1) * Math.PI / 4;
        vL[i] = loud * (float) Math.cos(a) * 1.3f / 32768;
        vR[i] = loud * (float) Math.sin(a) * 1.3f / 32768;
        vEcho[i] = echo;
        vNow[i] = 1;
        vOut[i] = 1 / (out * RATE);
        vLeft[i] = (int) (hold * RATE);
        vWait[i] = (int) (wait * RATE);
        vTune[i] = tune;
    }

    private void tone(boolean tune, int who, int midi, float loud, float pan, float wait, float hold, float echo) {
        voice(tune, who, loud, Math.pow(2, (midi - NOTE[who - BASS]) / 12.0), pan, wait, hold, who == BASS || who == MUTED ? 0.05f : 0.22f, echo);
    }

    // ---- The tunes ----------------------------------------------------------------------------------------------------------------------

    /** A tune: pace, home note, seven steps of its scale, a chord for each of eight bars, and patterns of sixteenths. */
    private static final class Tune {
        int pace, home;
        int[] scale;
        String chords, bass, keys, kick, snare, hat, extra, pluck;
        String[] lead;
        int who, second;
        float swing;
    }

    private static Tune tune(int pace, int home, int[] scale, String chords, String bass, String keys, String kick, String snare, String hat, String extra, String pluck, int who, int second, float swing, String... lead) {
        Tune t = new Tune();
        t.pace = pace; t.home = home; t.scale = scale; t.chords = chords; t.bass = bass; t.keys = keys; t.kick = kick; t.snare = snare; t.hat = hat; t.extra = extra; t.pluck = pluck;
        t.who = who; t.second = second; t.swing = swing; t.lead = lead;
        return t;
    }

    private static final int[] SUNNY = {0, 2, 4, 5, 7, 9, 10}, DORIAN = {0, 2, 3, 5, 7, 9, 10}, MINOR = {0, 2, 3, 5, 7, 8, 10}, MAJOR = {0, 2, 4, 5, 7, 9, 11};

    /** Bass: 1 root, 5 fifth, 8 octave. Pluck and lead: steps of the scale (a = 10); a dot lets ring, a dash rests. Two eighths' letters a beat in the lead. */
    private static final Tune[] TUNES = {
        // The menus: easy, warm.
        tune(92, 50, DORIAN, "03460343", "1--1---5--1---8-", "--x---x---x---x-", "x-----x---x-----", "----x-------x---", "x-xxx-xxx-xxx-xx", "------c---c-----", "0-2-4-2-0-2-4-7-", GUITAR, HARP, 0.10f,
            "4...7.6.|5.4.2...|3...5.4.|2.1.0...|4...7.8.|9.7.5...|6.5.4.2.|0.......", "--4.5.7.|--7.5.4.|--3.4.6.|--4.2.1.|--4.5.7.|9.8.7.5.|6...4...|0......."),
        // By day: sun on the harbour.
        tune(112, 55, SUNNY, "00330364", "1--1--8-1--5--8-", "--x--x----x--x--", "x---x---x---x---", "----x-------x---", "--x---x---x---x-", "x--c--c---c-c---", "0-4-7-4-2-4-7-4-", MARIMBA, GUITAR, 0.05f,
            "7.4.5.7.|9.7.5.4.|3.5.7.5.|4...2...|7.4.5.7.|9.b.9.7.|6.8.6.5.|4.......", "--7.7.9.|7.5.4...|--5.5.7.|5.3.2...|--7.7.9.|b.9.7.9.|8.6.4.6.|7......."),
        // By night: cooler, deeper.
        tune(104, 52, DORIAN, "00550344", "1-----1-8--1--5-", "x-----x-----x---", "x-----x---x-----", "----x-------x--x", "x-x-x-x-x-x-x-xx", "---c--c----c--c-", "0-4-2-7-4-2-4-9-", KEYS, HARP, 0.08f,
            "4..5..7.|4...2...|5..7..9.|7...5...|4..5..7.|9..7..5.|4.2.1.2.|0.......", "9...7...|5..4..2.|7...9...|a..9..7.|9...b...|9..7..5.|8.6.4.6.|7......."),
        // Among serpents and gods: driving.
        tune(122, 57, MINOR, "00550364", "1-1-8-1-1-1-8-5-", "x--x--x---x--x--", "x---x---x---x---", "----x-------x-x-", "x-xxx-xxx-xxx-xx", "c--c--c-c--c-c-c", "0-4-7-9-7-4-2-4-", HARP, MARIMBA, 0f,
            "7.7.9.7.|4.5.4.2.|5.5.7.5.|9...7...|7.7.9.b.|9.7.5.3.|6.8.6.4.|7.......", "b...9.7.|9...7.4.|9...7.5.|7.9.b...|c...b.9.|7.5.7.9.|8.6.4.6.|7......."),
    };
    private static final int[] FOR = {1, 1, 1, 2, 3, 1, 2, 3};

    private int tick = -1, verse, now = 0;
    private double toTick = 0.5 * RATE;
    private float loudMusic, loudAll, closed;
    private int seed = 7;

    private float chance() {
        seed = seed * 1103515245 + 12345;
        return (seed >>> 8 & 0xFFFF) / 65536f;
    }

    private static int note(Tune t, int step) { return t.home + 12 * (step / 7) + t.scale[step % 7]; }

    private void beat() {
        int want = place < 0 ? 0 : FOR[place % 8];
        tick++;
        if (tick >= 128) {
            tick = 0;
            verse++;
        }
        if (want != now && tick % 16 == 0) {
            now = want;
            tick = 0;
            verse = 0;
        }
        Tune t = TUNES[now];
        double each = RATE * 60.0 / t.pace / 4;
        toTick += each * (tick % 2 == 0 ? 1 + t.swing : 1 - t.swing);
        int bar = tick / 16, in = tick % 16, form = verse % 4;
        float feel = 0.90f + 0.2f * chance(), sixteenth = (float) (each / RATE);
        boolean thin = verse == 0 && bar < 4 || form == 3 && bar < 4;
        int root = t.chords.charAt(bar) - '0';
        int low = t.home + t.scale[root % 7];
        while (low > 45) low -= 12;
        while (low < 33) low += 12;
        if (t.kick.charAt(in) == 'x') voice(true, KICK, 0.62f * feel, 1, 0, 0, 1, 0.05f, 0);
        if (t.snare.charAt(in) == 'x' && !thin) {
            voice(true, HANDS, 0.20f * feel, 1, 0.1f, 0, 1, 0.05f, 0.12f);
            voice(true, SNARE, 0.17f * feel, 1, -0.05f, 0, 1, 0.05f, 0.08f);
        }
        if (t.hat.charAt(in) == 'x') voice(true, in % 4 == 2 ? HAT : SHAKER, (in % 4 == 2 ? 0.10f : 0.11f) * feel, 0.97 + 0.06 * chance(), 0.35f, 0, 1, 0.03f, 0);
        if (t.extra.charAt(in) == 'c' && verse > 0) voice(true, (tick / 3) % 2 == 0 ? CONGA : MUTE, 0.19f * feel, in % 8 < 4 ? 1.0 : 1.19, -0.4f, 0, 1, 0.05f, 0.1f);
        char b = t.bass.charAt(in);
        if (b != '-') tone(true, BASS, b == '1' ? low : b == '5' ? low + 7 : low + 12, 0.46f * feel, 0, 0, sixteenth * 2.2f, 0);
        if (t.keys.charAt(in) == 'x') for (int i = 0; i < 3; i++) {
            int m = note(t, root + (i == 0 ? 2 : i == 1 ? 4 : 6)) + 12;
            while (m > 74) m -= 12;
            tone(true, KEYS, m, 0.105f * feel, -0.25f + 0.1f * i, i * 0.004f, sixteenth * 1.7f, 0.15f);
        }
        char q = t.pluck.charAt(in);
        if (q != '-' && (form == 1 || form == 3 || now == 0)) {
            int m = note(t, root + q - '0') + 12;
            while (m > 80) m -= 12;
            tone(true, MUTED, m, 0.12f * feel, 0.45f, 0, 0.35f, 0.2f);
        }
        // The song itself: twice, an answer, and a rest.
        if (in % 2 != 0 || form == 3 && bar < 4) return;
        String line = t.lead[form == 2 ? 1 : 0];
        int at = bar * 9 + in / 2;
        char c = line.charAt(at);
        if (c == '.' || c == '-') return;
        int to = 1;
        while (in / 2 + to < 8 && line.charAt(at + to) == '.') to++;
        int step = c >= 'a' ? c - 'a' + 10 : c - '0', m = note(t, step) + 12;
        int who = form == 1 || form == 3 ? t.second : t.who;
        float hold = sixteenth * 2 * to;
        tone(true, who, m, (who == KEYS ? 0.26f : who == MARIMBA ? 0.34f : who == GUITAR ? 0.36f : 0.30f) * feel, 0.08f, 0, hold + 0.1f, 0.30f);
    }

    // ---- Mixing -------------------------------------------------------------------------------------------------------------------------------

    /** The hollow of a big jar answers: four echoes that feed each other and lose their brightness. */
    private static final int[] BACK = {2917, 3691, 4603, 5557};
    private final float[][] line = {new float[BACK[0]], new float[BACK[1]], new float[BACK[2]], new float[BACK[3]]};
    private final int[] lineAt = new int[4];
    private final float[] dull = new float[4];
    private float limit = 1, lowL, lowR;

    private void take(int i) {
        int what = askWhat[i];
        float loud = askLoud[i], pan = askPan[i];
        Tune t = TUNES[now];
        if (what >= SPLASH && what < SPLASH + 4) {
            int how = what - SPLASH;
            double v = 0.96 + 0.08 * chance();
            voice(false, how == 3 ? RIP : how == 2 ? SMALL : how == 1 ? PLUNGE : BIG, loud * (how == 3 ? 0.62f : how == 2 ? 0.55f : how == 1 ? 0.62f : 0.95f), v, pan, 0, 9, 0.05f, 0.18f);
            if (how == 3) voice(false, SMALL, loud * 0.16f, 1.25, pan, 0.02f, 9, 0.05f, 0.1f);
            voice(false, BUBBLES, loud * 0.24f, v, pan, 0.18f, 9, 0.05f, 0.1f);
        } else if (what == HALF) {
            int n = (int) askPitch[i];
            int[] up = {0, 2, 4, 7, 9, 11, 14, 16, 18, 21};
            tone(false, MARIMBA, note(t, up[Math.min(up.length - 1, n)]) + 12, 0.42f, 0.1f, 0, 1, 0.4f);
        } else if (what >= RESULT && what < RESULT + 4) {
            int how = what - RESULT;
            boolean more = askPitch[i] > 1.5f;
            if (how >= 2) {
                int[] up = {0, 2, 4, 7};
                for (int k = how == 3 ? 0 : 2; k < 4; k++) tone(false, how == 3 ? BELL : PIANO, note(t, up[k]) + 12, 0.26f * loud, -0.2f + k * 0.14f, 0.16f + (k - (how == 3 ? 0 : 2)) * 0.085f, 1.6f, 0.5f);
            }
            if (more) {
                tone(false, HARP, note(t, 9) + 12, 0.3f * loud, 0.3f, 0.42f, 1.2f, 0.4f);
                tone(false, HARP, note(t, 11) + 12, 0.3f * loud, 0.35f, 0.50f, 1.2f, 0.4f);
            }
            if (how == 3) voice(false, CLAP, 0.24f * loud, 1, 0.2f, 0.25f, 1.6f, 0.9f, 0.1f);
            if (how == 0) {
                tone(false, MUTED, t.home + 7, 0.4f * loud, 0, 0.30f, 0.3f, 0.2f);
                tone(false, MUTED, t.home + 1, 0.4f * loud, 0, 0.46f, 0.3f, 0.2f);
                if (loud < 0.9f) voice(false, LAUGH, 0.12f, 1, -0.3f, 0.35f, 1.0f, 0.5f, 0.1f);
            }
        } else if (what == TIED) {
            // The same two notes from either side, left open.
            for (int k = 0; k < 4; k++) tone(false, k % 2 == 0 ? PIANO : MARIMBA, note(t, k < 2 ? 4 : 5) + 12, 0.34f, k % 2 == 0 ? -0.5f : 0.5f, 0.25f + k * 0.18f, 0.9f, 0.4f);
        } else if (what == ENDED) {
            if (loud > 0.5f) {
                int[] up = {0, 2, 4, 7, 6, 7, 9, 11};
                float[] when = {0, 0.13f, 0.26f, 0.39f, 0.65f, 0.78f, 0.91f, 1.17f};
                for (int k = 0; k < 8; k++) {
                    tone(false, PIANO, note(t, up[k]) + 12, 0.34f, -0.1f, 0.05f + when[k], 1.2f, 0.4f);
                    tone(false, BELL, note(t, up[k]) + 12, 0.17f, 0.2f, 0.05f + when[k], 1.8f, 0.5f);
                }
                voice(false, DRUM, 0.5f, 1, 0, 0.05f, 9, 0.2f, 0.3f);
                voice(false, DRUM, 0.6f, 1.5, 0, 1.22f, 9, 0.2f, 0.3f);
                voice(false, CHEER, 0.30f, 1, 0, 0.2f, 2.2f, 1.2f, 0.1f);
            } else {
                int[] down = {4, 3, 2, 0};
                for (int k = 0; k < 4; k++) tone(false, PIANO, note(t, down[k]) + 12, 0.30f, 0, 0.1f + k * 0.24f, 0.9f, 0.4f);
            }
            toTick = Math.max(toTick, RATE * (loud > 0.5f ? 2.6 : 1.6));
            tick = -1;
            verse = 0;
        } else if (what < LEVEL.length) voice(false, what, loud * LEVEL[what], askPitch[i] * (0.97 + 0.06 * chance()), pan, 0, 9, 0.05f, 0.1f);
    }

    private float[] mixL = new float[0], mixR = mixL, mixE = mixL, tuneL = mixL, tuneR = mixL;

    /** Fills frames of 16-bit stereo. */
    public void render(short[] out, int frames) {
        if (mixL.length < frames) {
            mixL = new float[frames];
            mixR = new float[frames];
            mixE = new float[frames];
            tuneL = new float[frames];
            tuneR = new float[frames];
        }
        for (int i = 0; i < frames; i++) mixL[i] = mixR[i] = mixE[i] = tuneL[i] = tuneR[i] = 0;
        while (heard != asked) {
            take(heard & ASK - 1);
            heard = heard + 1;
        }
        boolean tunes = music && !otherMusic && awake;
        if ((tunes || loudMusic > 0.01f) && data.length > 0) {
            toTick -= frames;
            if (toTick <= 0) beat();
        }
        float ease = Math.min(1, frames / (RATE * 0.12f));
        float m0 = loudMusic, a0 = loudAll, wantMusic = tunes ? playing ? 0.72f : 0.95f : 0;
        loudMusic += (wantMusic - loudMusic) * ease;
        loudAll += ((on && awake ? 1 : 0) - loudAll) * ease;
        for (int v = 0; v < VOICES; v++) if (vData[v] != null) mix(v, frames, vTune[v] ? m0 : a0, vTune[v] ? loudMusic : loudAll);
        // While someone is in the air the band sounds from far away, as under water; the splash brings it back.
        float wantClosed = flying ? 1 : 0, step = (wantClosed - closed) * Math.min(1, frames / (RATE * 0.10f)) / frames;
        for (int i = 0; i < frames; i++) {
            closed += step;
            float k = 1 - 0.955f * closed, level = 1 - 0.35f * closed;
            lowL += (tuneL[i] - lowL) * k;
            lowR += (tuneR[i] - lowR) * k;
            mixL[i] += lowL * level;
            mixR[i] += lowR * level;
            float in = mixE[i], a = 0, b = 0, sum = 0;
            for (int q = 0; q < 4; q++) {
                float x = line[q][lineAt[q]];
                dull[q] += (x - dull[q]) * 0.34f;
                sum += dull[q];
            }
            for (int q = 0; q < 4; q++) {
                float x = line[q][lineAt[q]];
                line[q][lineAt[q]] = in + (dull[q] - sum * 0.5f) * 0.78f;
                if (++lineAt[q] == BACK[q]) lineAt[q] = 0;
                if ((q & 1) == 0) a += x; else b += x;
            }
            float l = mixL[i] + a * 0.24f, r = mixR[i] + b * 0.24f, top = Math.max(Math.abs(l), Math.abs(r)) * limit;
            if (top > 0.89f) limit *= 0.89f / top; else limit += (1 - limit) * 0.00004f;
            out[i * 2] = (short) (l * limit * 32767);
            out[i * 2 + 1] = (short) (r * limit * 32767);
        }
    }

    private void mix(int v, int frames, float from, float to) {
        short[] d = vData[v];
        double at = vAt[v], step = vStep[v];
        float env = vNow[v], l = vL[v], r = vR[v], e = vEcho[v] * 0.5f * (l + r), g = from, dg = (to - from) / frames;
        float[] ol = vTune[v] ? tuneL : mixL, or = vTune[v] ? tuneR : mixR;
        int left = vLeft[v], end = d.length - 2, i = 0;
        if (vWait[v] > 0) {
            i = Math.min(frames, vWait[v]);
            vWait[v] -= i;
            g += dg * i;
        }
        for (; i < frames; i++) {
            int k = (int) at;
            if (k >= end) {
                vData[v] = null;
                return;
            }
            if (left > 0) left--;
            else if ((env -= vOut[v]) <= 0) {
                vData[v] = null;
                return;
            }
            float s = (d[k] + (d[k + 1] - d[k]) * (float) (at - k)) * env * g, tail = (end - k) * 0.004f;
            if (tail < 1) s *= tail;
            ol[i] += s * l;
            or[i] += s * r;
            mixE[i] += s * e;
            g += dg;
            at += step;
        }
        vAt[v] = at;
        vNow[v] = env;
        vLeft[v] = left;
    }
}
