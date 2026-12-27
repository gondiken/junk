package heist.audio;

import heist.gfx.Files;
import heist.gfx.V;
import heist.sim.State;

/** All sound: effects from assets/sounds.bin and the songs from assets/songs.bin. render runs on the audio thread, a helper reads the songs ahead, the rest is called by the game. */
public final class Sound {
    public static final int RATE = 48000, FROM = 32000;
    // the songs, in the order of art/songs.py: the gang, one for every house, then two for the story
    static final int CREW = 0, HOUSE = 1, TALE_SONG = 9, BACK = 10;
    /** What goes on: menus, planning, the gang on its way, the story, a job done. */
    public static final int MENU = 0, PLAN = 1, FILM = 2, TALE = 3, WON = 4;
    private String[] names; private volatile short[][] rec; private byte[] songs; private int[] start;
    private static final int Q = 128; private final int[] qId = new int[Q]; private final float[] qGain = new float[Q], qPan = new float[Q], qRate = new float[Q], qIn = new float[Q]; private volatile int qHead, qTail;
    private static final int N = 40; private final short[][] vd = new short[N][]; private final double[] vp = new double[N], vs = new double[N]; private final float[] vl = new float[N], vr = new float[N], vw = new float[N], vt = new float[N];
    private volatile boolean fxOn = true, musicOn = true, quiet; /** Another app plays music; ours then keeps silent. */ public volatile boolean otherMusic;
    private volatile int scene, land; private volatile boolean tender;

    public void load(Files f) {
        if (rec != null) return; byte[] b = f.file("sounds.bin"); int o = 4, n = big(b, 0); names = new String[n]; int[] len = new int[n]; for (int i = 0; i < n; i++) { int l = big(b, o); names[i] = new String(b, o + 4, l); o += 4 + l; len[i] = big(b, o); o += 4; }
        short[][] r = new short[n][]; for (int i = 0; i < n; i++) { short[] a = new short[len[i] + 2]; for (int k = 0; k < len[i]; k++, o += 2) a[k] = (short) (b[o] & 255 | b[o + 1] << 8); r[i] = a; } songs = f.file("songs.bin"); start = Song.starts(songs); rec = r;
        Thread t = new Thread("songs") { public void run() { while (true) { try { read(); Thread.sleep(25); } catch (InterruptedException e) { return; } } } }; t.setDaemon(true); t.setPriority(Thread.NORM_PRIORITY + 1); t.start();
    }
    private static int big(byte[] b, int o) { return (b[o] & 255) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | b[o + 3] & 255; }
    private int id(String s) { for (int i = 0; i < names.length; i++) if (names[i].equals(s)) return i; throw new IllegalArgumentException(s); }
    public void on(boolean sound, boolean music) { fxOn = sound; musicOn = music; }
    public void quiet(boolean q) { quiet = q; }
    public void scene(int s, int l) { land = l; scene = s; }
    /** The story turns out well: another song. */
    public void mood(boolean warm) { tender = warm; }

    // ---- what happens ----------------------------------------------------------------------------------------------------
    private int turn;
    private void play(String s, float gain, float pan, float rate, float in) { if (rec == null || !fxOn) return; int h = qHead, n = (h + 1) % Q; if (n == qTail) return; qId[h] = id(s); qGain[h] = gain; qPan[h] = pan; qRate[h] = rate; qIn[h] = in; qHead = n; }
    private float vary() { turn++; return .94f + .03f * (turn * 7 % 5); }
    /** e: what happened, as in State from 1 on, or one of the numbers from 200 on; where: -1 left to 1 right. */
    public void event(int e, float p) {
        if (rec == null) return; boolean go = scene == FILM; float k = go ? 1 : .7f; switch (e) {
            case State.E_BEEP: play("beep", .55f * k, p, 1, 0); break; case State.E_HIP: play("hip", .5f * k, p, 1, 0); break; case State.E_PICK: play("pick", .6f * k, p, vary(), 0); break; case State.E_DOOR: play("door", .4f * k, p, vary(), 0); break; case State.E_TAKE: play("take", .7f * k, p, 1, 0); break; case State.E_SAFE: play("safe", .8f * k, p, 1, 0); break;
            case State.E_SWITCH: play("switch", .7f * k, p, 1, 0); play("shutter", .5f * k, p, 1, .12f); break; case State.E_RING: play("ring", .5f * k, p, 1, 0); break; case State.E_CLOCK: play("clock", .6f * k, p, 1, 0); break; case State.E_TEA: play("kettle", .3f * k, p, 1, 0); play("tea", .4f * k, p, 1, .5f); break; case State.E_HIDE: play("hide", .6f * k, p, vary(), 0); break; case State.E_KEY: play("key", .7f * k, p, 1, 0); break;
            case State.E_BAIT: play("grab", .6f * k, p, .8f, 0); break; case State.E_CAUGHT: play("caught", .75f, p * .5f, 1, 0); break; case State.E_ALERT: play("alert", .6f * k, p, 1, 0); break; case State.E_FLUSH: play("flush", .35f * k, p, 1, .3f); break; case State.E_OUT: play("out", .75f * k, p, 1, 0); break; case State.E_BARK: play("munch", .5f * k, p, 1, 0); break; case State.E_LIFT: play("lift", .4f * k, p, 1, 0); break;
            case State.E_CHAT: play("chat", .5f * k, p, vary(), 0); break; case State.E_SCARED: play("scared", .6f * k, p, 1, 0); break; case 200: play("grab", .4f, p, vary(), 0); break; case 201: play("locked", .5f, p, vary(), 0); break; case 202: play("undo", .5f, p, 1, 0); break; case 203: play("go", .8f, 0, 1, 0); break; case 204: play("win", .85f, 0, 1, 0); break;
            case 205: play("page", .4f, 0, vary(), 0); break; case 206: play("press", .5f, 0, vary(), 0); break; case 207: play("robbed", .8f, 0, 1, 0); break; case 208: play("set", .6f, 0, vary(), 0); break; case 209: play("step" + (turn++ % 3), go ? .22f : .10f, p, vary(), 0); break; case 210: play("duct", go ? .3f : .14f, p, vary(), 0); break; case 211: play("stair", go ? .28f : .12f, p, vary(), 0); break; case 212: play("growl", .7f, p, 1, 0); break; default:
        }
    }

    // ---- the songs: four decks, each remembers where it was ------------------------------------------------------------
    private final Song[] deck = new Song[4]; private final float[] loud = new float[4]; private final int[] turns = new int[4], of = {-1, -1, -1, -1}; private final float[] rest = new float[4]; private volatile int active;
    /** The next song of a deck, never the same twice running: the menu starts with the song of the gang and goes round, a house starts with its own. */
    private int next(int d) { int n = turns[d]++, l = of[d]; switch (d) { case 0: return n % 2 == 0 ? CREW : HOUSE + (n * 5 / 2 + 1) % 8; case 1: return HOUSE + (l + (n % 3 == 0 ? 0 : n * 3 + 1)) % 8; default: return (n + l) % 2 == 0 ? TALE_SONG : BACK; } }
    private void read() {
        if (start == null) return; int s = scene, d = s == PLAN || s == FILM || s == WON ? 1 : s == TALE ? 2 : 0, want = d == 0 ? 0 : d == 2 ? tender ? 1 : 0 : land;
        if ((of[d] != want) && (d != 2 || deck[d] == null || loud[d] <= 0)) { if (loud[d] <= .01f || d != active) { of[d] = want; turns[d] = 0; deck[d] = open(next(d)); } else if (d == active) { of[d] = want; turns[d] = 0; Song q = open(next(d)); swap = q; } }
        active = d; Song a = deck[d]; if (a != null && a.over()) { rest[d] += .025f; if (rest[d] > 1.0f) { rest[d] = 0; deck[d] = open(next(d)); } } for (Song q : deck) if (q != null) q.fill(24000);
    }
    /** A song that takes over as soon as the one that plays has faded. */ private volatile Song swap;
    private Song open(int k) { Song q = new Song(songs, start[k], k); q.fill(9600); return q; }

    // ---- mixing ------------------------------------------------------------------------------------------------------------
    private static final int ROOM = 1 << 14; private final float[] rl = new float[ROOM], rr = new float[ROOM]; private int at; private float dl, dr, gain, top, low = 1, duck = 1, mus;
    private static float to(float x, float g, float s) { return x < g ? Math.min(g, x + s) : Math.max(g, x - s); }
    public void render(short[] out, int n) {
        short[][] r = rec; if (r == null) { java.util.Arrays.fill(out, 0, n * 2, (short) 0); return; }
        while (qTail != qHead) { int i = qTail; int v = 0; double best = -1; for (int k = 0; k < N; k++) { if (vd[k] == null) { v = k; break; } double u = vp[k] / vd[k].length; if (u > best) { best = u; v = k; } } vd[v] = r[qId[i]]; vp[v] = 0; vs[v] = qRate[i] * FROM / (double) RATE; float g = qGain[i] / 32768f; vl[v] = g * V.cos((qPan[i] + 1) * .7854f) * 1.3f; vr[v] = g * V.sin((qPan[i] + 1) * .7854f) * 1.3f; vw[v] = .16f; vt[v] = qIn[i] * RATE; if (qGain[i] > .75f) duck = Math.min(duck, .72f); qTail = (i + 1) % Q; }
        int s = scene; float wantTop = s == FILM ? 1 : s == MENU ? .55f : s == TALE ? .5f : 0, wantLow = s == WON ? .5f : s == TALE ? .75f : s == PLAN ? .85f : 1, q1 = 1f / ((wantTop > top ? .3f : .9f) * RATE), q2 = 1f / (.8f * RATE); boolean wish = musicOn && !otherMusic; int act = active; Song next = swap; duck = Math.min(1, duck + n / (float) RATE * .4f); float awake = quiet ? 0 : 1; boolean[] can = new boolean[4]; for (int d = 0; d < 4; d++) can[d] = deck[d] != null && deck[d].can(n);
        Song[] dk = {deck[0], deck[1], deck[2], deck[3]};
        for (int f = 0; f < n; f++) {
            float l = 0, rrr = 0, el = 0, er = 0; for (int v = 0; v < N; v++) { short[] d = vd[v]; if (d == null) continue; if (vt[v] > 0) { vt[v]--; continue; } int i = (int) vp[v]; if (i + 1 >= d.length) { vd[v] = null; continue; } float x = (float) (vp[v] - i), a = d[i] + (d[i + 1] - d[i]) * x; vp[v] += vs[v]; float b = a * vl[v], c = a * vr[v]; l += b; rrr += c; el += b * vw[v]; er += c * vw[v]; }
            int m = ROOM - 1; float wl = rl[at - 2371 & m] * .4f + rr[at - 5907 & m] * .36f, wr = rr[at - 3389 & m] * .4f + rl[at - 7603 & m] * .36f; dl += (wl - dl) * .4f; dr += (wr - dr) * .4f; rl[at] = el + dl; rr[at] = er + dr; at = at + 1 & m; l += dl * 1.3f; rrr += dr * 1.3f;
            top = to(top, wantTop, q1); low = to(low, wantLow, q1); mus = to(mus, wish ? 1 : 0, q2); float ml = 0, mr = 0;
            for (int d = 0; d < 4; d++) { boolean on = d == act && mus > 0 && !(d == act && next != null); loud[d] = to(loud[d], on ? 1 : 0, q2); Song q = dk[d]; if (q == null || loud[d] <= 0 || !can[d] || q.over()) continue; float g = loud[d]; ml += (q.low(0) * low + q.top(0) * top) * g; mr += (q.low(1) * low + q.top(1) * top) * g; q.step(); }
            float g = duck * mus * 1.15f; l += ml * g; rrr += mr * g;
            gain += (awake - gain) * .0008f; out[f * 2] = (short) (soft(l * gain) * 32000); out[f * 2 + 1] = (short) (soft(rrr * gain) * 32000);
        }
        if (next != null && loud[act] <= 0) { deck[act] = next; swap = null; }
    }
    /** Loud moments are rounded off, not cut off. */
    private static float soft(float x) { float a = Math.abs(x); return a < .6f ? x : Math.signum(x) * (.6f + .4f * (1 - (float) Math.exp(-(a - .6f) / .4f))); }
}
