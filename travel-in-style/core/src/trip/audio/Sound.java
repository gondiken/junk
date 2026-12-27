package trip.audio;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * All sound. Doors, paper and the like are recordings (assets/sound-credits.txt). The songs were written and recorded for the game (art/songs.py), each
 * in two layers: tuba, off-beats and light drums, which go on by themselves while people talk, and above them the tune with the big drums.
 * People talk through wind instruments.
 * render is called from the sound thread, the rest from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int TAP = 0, PAPER = 1, HORN = 2, PUNCH = 3, SIT = 4, PICK = 5, NO = 6, HELP = 7, WASH = 8, RUB = 9, CRANK = 10, ENGINE = 11, ROPE = 12, CHALK = 13, STAMP = 14, SNOW = 15, MEH = 16, BELL = 17, DOOR = 18, WAVE = 19, MATCH = 20, BUMP = 21, WHEE = 22, TOM0 = 30;
    private static final int KICK = 23, SNARE = 24, CRASH = 29, DRIP = 36;
    private static final float[] LEVEL = {0.5f, 0.35f, 0.42f, 0.6f, 0.5f, 0.45f, 0.45f, 0.42f, 0.42f, 0.35f, 0.5f, 0.5f, 0.35f, 0.45f, 0.55f, 0.4f, 0.5f, 0.28f, 0.4f, 0.4f, 0.30f};

    /** Up in the air: 1 thins the music out until she lands. */
    public volatile float lift;
    public volatile boolean on = true, music = true;
    /** Another app is playing: its music goes first. */
    public volatile boolean otherMusic;
    public volatile boolean awake = true;

    private volatile short[][] data = new short[0][];
    private int[] group = new int[0];
    private static final int FILE_RATE = 24000;

    /** Takes assets/sounds.bin. */
    public void load(byte[] b) {
        int n = Song.word(b, 0), at = 4 + n * 8;
        short[][] d = new short[n][];
        int[] g = new int[n];
        for (int i = 0; i < n; i++) {
            d[i] = new short[Song.word(b, 4 + i * 8)];
            g[i] = Song.word(b, 8 + i * 8);
            for (int k = 0; k < d[i].length; k++, at += 2) d[i][k] = (short) (b[at] & 255 | b[at + 1] << 8);
        }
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

    private volatile int land, busy = 3, player;

    /** Where the bus is, and what goes on: 0 thinking, 1 driving, 2 the last dance, 3 the first page, 4 in the dark, 5 somebody talks, 6 somebody plays, and the band waits, 8 somebody talks in the dark. */
    public void band(int land, int busy) { this.land = land; this.busy = busy; }
    /** Who it is that plays or hums. */
    public void solo(int who) { player = who; }

    private static final int GOAT = 13;
    /** The voice of everybody (trombone, horn, tuba, trumpet, clarinet, saxophone, from 1) and how high it is. Index as in story.txt. */
    private static final int[] VOICE = {1, 5, 4, 4, 2, 5, 3, 6, 1, 6, 5, 2, 6, 3, 2, 3, 6, 1, 5, 4, 6, 3, 5, 2, 4, 6, 1, 6, 1};
    private static final float[] HIGH = {1, 1.05f, 1.2f, .95f, .9f, 1.15f, 1, .95f, .85f, 1.1f, .9f, 1, 1.2f, 1, 1.05f, .85f, .85f, .9f, 1, 1.25f, 1.1f, .95f, .85f, .9f, 1.1f, 1, 1.1f, .85f, .8f};
    /** One syllable of somebody's voice. */
    public void say(int who, int syllable) {
        if (busy == 6 && who == player) return;   // busy playing
        if (who == GOAT) { if (syllable % 6 == 0) play(MEH, 0.8f, 0.95f + 0.02f * (syllable % 5), 0); return; }
        int w = who < VOICE.length ? who : 0, k = (syllable * 5 + who + syllable / 6 * 2) % 6;
        play(100 + VOICE[w] * 10 + k, 0.24f, HIGH[w] * (1 + 0.03f * ((syllable * 7 + who) % 5 - 2)), 0.1f);
    }

    // ---- Voices ------------------------------------------------------------------------------------------------------------------------

    private static final int VOICES = 32;
    private final short[][] vData = new short[VOICES][];
    private final double[] vAt = new double[VOICES], vStep = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES], vEcho = new float[VOICES];

    private void voice(int s, float loud, double pitch, float pan, float echo) {
        if (s >= data.length) return;
        int free = -1;
        double most = -1;
        for (int i = 0; i < VOICES; i++) {
            if (vData[i] == null) { free = i; break; }
            double done = vAt[i] / vData[i].length;
            if (done > most) { most = done; free = i; }
        }
        vStep[free] = pitch * FILE_RATE / RATE;
        vAt[free] = 0;
        double a = (pan + 1) * Math.PI / 4;
        vL[free] = loud * (float) Math.cos(a) * 1.3f / 32768;
        vR[free] = loud * (float) Math.sin(a) * 1.3f / 32768;
        vEcho[free] = echo;
        vData[free] = data[s];
    }

    // ---- The songs ---------------------------------------------------------------------------------------------------------------------

    /** The songs in the order of art/songs.py: a brass band at a wedding, and the same people at a party with a beat. */
    private static final int WEDDING = 0, PARTY = 1, KOLO = 2, MARKET = 3, SEVEN = 4, STRUT = 5, FIDDLER = 6, DANCE = 7, TUNNEL = 8, TRUMPET = 9, SQUEEZE = 10, HUM = 11;
    /** Half tones from C to the key of each, for the fanfares. */
    private static final int[] KEY = {2, -3, 5, -5, 0, 2, 3, -5, 2, 2, 2, -3};
    /** KOLO belongs to the first page and DANCE to the last dance. Which songs belong to which place: village mill lake houses town forest hut snow gorge tunnel lemon harbour sea. */
    private static final int[][] PLACE = {{WEDDING, FIDDLER, STRUT}, {SEVEN, PARTY, WEDDING}, {STRUT, WEDDING, FIDDLER}, {MARKET, STRUT, PARTY}, {PARTY, FIDDLER, MARKET}, {SEVEN, STRUT, FIDDLER}, {WEDDING, SEVEN, FIDDLER},
        {FIDDLER, MARKET, SEVEN}, {MARKET, SEVEN, STRUT}, {STRUT, WEDDING, PARTY}, {PARTY, FIDDLER, WEDDING}, {MARKET, PARTY, SEVEN}, {FIDDLER, WEDDING, PARTY}};
    private final int[] heardAt = new int[8];
    { heardAt[(int) (System.currentTimeMillis() / 60000 % 7)] = 1; }   // not the same beginning every day
    private int count;

    private volatile byte[] songs;
    private int[] start;
    /** The song of the road waits while something special plays (first page, dance, tunnel, a solo), and then goes on where it was. */
    private volatile Song road, special;
    /** What the mixer wants next, for the helper to open; -1 when nothing. */
    private final AtomicInteger wantRoad = new AtomicInteger(-1), wantSpecial = new AtomicInteger(-1);
    private float loudRoad, loudSpecial, low, top;
    private double rest;
    private int scene = -1, key;
    private boolean fresh, holds, hushed;
    /** The first phrase of a solo, in samples. */
    private static final int PHRASE = (int) (14 * 0.27 * RATE), SOLO = (int) (30 * 0.27 * RATE);

    /** Takes assets/songs.bin. */
    public void loadSongs(byte[] b) { start = Song.starts(b); songs = b; }

    /** Opens and reads songs ahead of the mixer; to be called often, by one thread that isn't the mixer's. */
    public void prepare() {
        byte[] b = songs; if (b == null) return;
        int k = wantRoad.get(); if (k >= 0) { Song s = new Song(b, start[k], k); s.fill(9600); road = s; wantRoad.compareAndSet(k, -1); }
        k = wantSpecial.get(); if (k >= 0) { Song s = new Song(b, start[k], k); s.fill(9600); special = s; wantSpecial.compareAndSet(k, -1); }
        Song s = road; if (s != null) s.fill(24000);
        s = special; if (s != null) s.fill(24000);
    }

    /** The song of this place that was heard longest ago, never the one that just ended. */
    private int next() { int best = -1; for (int k : PLACE[land % 13]) if ((road == null || road.number != k) && (best < 0 || heardAt[k] < heardAt[best])) best = k; heardAt[best] = ++count; return best; }

    /** The special piece for what goes on, or -1 for the songs of the road. */
    private int wanted(int b) { return b == 2 ? DANCE : b == 3 ? KOLO : b == 4 || b == 8 ? TUNNEL : b == 6 ? player == 3 ? TRUMPET : player == 9 ? SQUEEZE : HUM : -1; }
    private int wanted = -1;

    /** What should play now, looked at once for every buffer. dt in seconds. */
    private void conduct(float dt) {
        int b = busy; if (b != 6) hushed = false; else if (scene >= TRUMPET && special != null && special.number == scene && special.position() > SOLO) hushed = true;
        if (hushed) b = 5;   // the player has ended, the talk goes on
        int want = wanted = wanted(b);
        Song p = special;
        // Whoever plays may finish the phrase, also when the talk has moved on.
        boolean phrase = scene >= TRUMPET && want < 0 && p != null && p.number == scene && p.position() < (p.position() < PHRASE + 4800 ? PHRASE : SOLO) && !p.over();
        if (want != scene && !phrase) {
            if (loudSpecial < 0.02f) { special = null; scene = want; fresh = true; if (want >= 0) wantSpecial.set(want); }
        } else if (want >= 0 && wantSpecial.get() < 0 && p != null && p.over() && b != 6) { fresh = true; wantSpecial.set(b == 3 ? p.number == KOLO ? DANCE : KOLO : b == 2 ? p.number == DANCE ? KOLO : DANCE : want); }
        // A new piece begins at once, with its first note; only what goes away is faded.
        if (fresh && scene >= 0 && wantSpecial.get() < 0 && special != null) { fresh = false; loudSpecial = 1; }
        holds = phrase;
        if (want < 0 && wantRoad.get() < 0 && (road == null || road.over())) { rest -= dt; if (rest <= 0) { wantRoad.set(next()); rest = 0.5; } }
        Song s = want >= 0 ? special : road;
        if (s != null) key = KEY[s.number];
    }
    private static float to(float x, float goal, float step) { return x < goal ? Math.min(goal, x + step) : Math.max(goal, x - step); }

    private float duck = 1, roll, sounding = -1;
    private boolean high;
    private int strokes, seed = 7;
    private float chance() { seed = seed * 1103515245 + 12345; return (seed >>> 8 & 0xffff) / 65536f; }

    /** The drummer follows the bus: a roll while she is in the air, a crash when she lands; and water drips in the tunnel. */
    private void drummer(float dt) {
        boolean up = lift > 0.5f && scene < 0;
        Song s = road;
        if (up && s != null) { int n = (int) (s.position() / s.sixteenth); if (!high) roll = 0; else if (n != strokes) { voice(SNARE, 0.05f + Math.min(0.17f, roll * 0.011f), 1 + 0.03 * chance(), 0, 0.06f); roll++; } strokes = n; }
        if (high && !up && scene < 0) { voice(CRASH, 0.26f, 1, 0.2f, 0.1f); voice(KICK, 0.6f, 1, 0, 0); }
        high = up;
        if (scene == TUNNEL && chance() < dt * 0.7f) voice(DRIP, 0.14f, 0.8 + 0.4 * chance(), chance() - 0.5f, 0.6f);
    }

    private void answer(int what, float loud, float pitch, float pan) {
        if (what >= 100) { int g = what / 10 - 10, k = what % 10; for (int i = 0; i < group.length; i++) if (group[i] == g && k-- == 0) { voice(i, loud, pitch, pan, 0.10f); return; } return; }
        if (what == HELP || what == WASH || what == MATCH) pitch *= Math.pow(2, key / 12.0);
        if (what == HELP || what == WASH) duck = Math.min(duck, 0.6f);
        voice(what, loud * (what < LEVEL.length ? LEVEL[what] : what == BUMP ? 0.75f : 0.40f), pitch, pan, what == HELP || what == MATCH || what == WASH || what == BELL ? 0.22f : 0.08f);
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
        if (sounding < 0) sounding = music && !otherMusic ? 1 : 0;
        boolean wish = music && !otherMusic, plays = (wish || sounding > 0) && songs != null && data.length > 0;
        if (plays) { conduct(n / (float) RATE); drummer(n / (float) RATE); }
        duck = Math.min(1, duck + n / (float) RATE * 0.35f);
        float to = awake ? 1 : 0;
        int b = hushed ? 5 : busy; boolean talk = b == 5 || b == 8, think = b == 0, air = lift > 0.5f;
        // While people talk the tune rests; while the player thinks it is there, but further away.
        float wantLow = talk ? 0.38f : think ? 0.85f : air ? 0.15f : 1, wantTop = talk ? 0 : think ? 0.55f : air ? 0.8f : 1;
        Song r1 = plays ? road : null, s1 = plays ? special : null;
        // Nothing starts before enough has been read; if reading ever falls behind, the song waits instead of stumbling.
        if (r1 != null && (scene >= 0 && loudRoad <= 0 || !r1.can(n))) r1 = null;
        if (s1 != null && !s1.can(n)) s1 = null;
        float quick = 1f / (0.35f * RATE), slow = 1f / (0.6f * RATE);
        boolean own = scene >= 0 && (scene == wanted || holds) && !fresh;
        for (int f = 0; f < n; f++) {
            float l = 0, r = 0, el = 0, er = 0;
            for (int v = 0; v < VOICES; v++) {
                short[] d = vData[v];
                if (d == null) continue;
                int i = (int) vAt[v];
                if (i + 1 >= d.length) { vData[v] = null; continue; }
                float x = (float) (vAt[v] - i), s = d[i] + (d[i + 1] - d[i]) * x;
                vAt[v] += vStep[v];
                float a = s * vL[v], c = s * vR[v];
                l += a; r += c;
                el += a * vEcho[v]; er += c * vEcho[v];
            }
            // A small warm room for everything but the songs, which were recorded in one.
            int m = ROOM - 1;
            float wl = roomL[at - 1871 & m] * 0.34f + roomR[at - 3907 & m] * 0.33f, wr = roomR[at - 2389 & m] * 0.34f + roomL[at - 4603 & m] * 0.33f;
            dampL += (wl - dampL) * 0.42f;
            dampR += (wr - dampR) * 0.42f;
            roomL[at] = el + dampL;
            roomR[at] = er + dampR;
            at = at + 1 & m;
            l += dampL * 1.2f; r += dampR * 1.2f;
            low = to(low, wantLow, quick); top = to(top, wantTop, quick);
            loudRoad = to(loudRoad, scene < 0 && wanted < 0 ? 1 : 0, quick); sounding = to(sounding, wish ? 1 : 0, quick); loudSpecial = to(loudSpecial, own ? 1 : 0, slow);
            if (r1 != null && !r1.over()) { float g = loudRoad * duck * sounding * MUSIC; l += (r1.low(0) * low + r1.top(0) * top) * g; r += (r1.low(1) * low + r1.top(1) * top) * g; r1.step(); }
            if (s1 != null && !s1.over()) { float g = loudSpecial * duck * sounding * MUSIC; float t = scene == TUNNEL ? top : 1; l += (s1.low(0) + s1.top(0) * t) * g; r += (s1.low(1) + s1.top(1) * t) * g; s1.step(); }
            gain += (to - gain) * 0.0008f;
            out[f * 2] = (short) (soft(l * gain * 1.05f) * 32000);
            out[f * 2 + 1] = (short) (soft(r * gain * 1.05f) * 32000);
        }
    }
    private static final float MUSIC = 1.05f;

    /** Loud moments are rounded off, not cut off. */
    private static float soft(float x) {
        float a = Math.abs(x);
        return a < 0.6f ? x : Math.signum(x) * (0.6f + 0.4f * (1 - (float) Math.exp(-(a - 0.6f) / 0.4f)));
    }
}
