package ashore.audio;

import ashore.gfx.Files;
import ashore.gfx.V;
import ashore.sim.World;

/** All sound: effects from assets/sounds.bin and the songs from assets/songs.bin. render runs on the audio thread, a helper reads the songs ahead, the rest is called by the game. */
public final class Sound {
    public static final int RATE = 48000, FROM = 32000;
    // the songs, in the order of art/songs.py
    static final int ASHORE = 0, LOWTIDE = 1, CLAWS = 8, TEETH = 9, FACE = 10, LANTERN = 11, HANDS = 12, HOME = 13;
    /** What goes on: menus, play, the story, a fight, a card after a stretch, a card after losing, the last page. */
    public static final int MENU = 0, PLAY = 1, TALE = 2, FIGHT = 3, WON = 4, LOST = 5, END = 6;
    private String[] names; private volatile short[][] rec; private byte[] songs; private int[] start;
    private static final int Q = 128; private final int[] qId = new int[Q]; private final float[] qGain = new float[Q], qPan = new float[Q], qRate = new float[Q], qIn = new float[Q]; private volatile int qHead, qTail;
    private static final int N = 40; private final short[][] vd = new short[N][]; private final double[] vp = new double[N], vs = new double[N]; private final float[] vl = new float[N], vr = new float[N], vw = new float[N], vt = new float[N];
    private volatile boolean fxOn = true, musicOn = true, quiet; /** Another app plays music; ours then keeps silent. */ public volatile boolean otherMusic;
    private volatile int scene, land; private volatile float heat, sea; private volatile boolean tender;

    public void load(Files f) {
        if (rec != null) return; byte[] b = f.file("sounds.bin"); int o = 4, n = big(b, 0); names = new String[n]; int[] len = new int[n]; for (int i = 0; i < n; i++) { int l = big(b, o); names[i] = new String(b, o + 4, l); o += 4 + l; len[i] = big(b, o); o += 4; }
        short[][] r = new short[n][]; for (int i = 0; i < n; i++) { short[] a = new short[len[i] + 2]; for (int k = 0; k < len[i]; k++, o += 2) a[k] = (short) (b[o] & 255 | b[o + 1] << 8); r[i] = a; } songs = f.file("songs.bin"); lines = f.file("voices.bin"); start = Song.starts(songs); rec = r;
        Thread t = new Thread("songs") { public void run() { while (true) { try { read(); Thread.sleep(25); } catch (InterruptedException e) { return; } } } }; t.setDaemon(true); t.setPriority(Thread.NORM_PRIORITY + 1); t.start();
    }
    private static int big(byte[] b, int o) { return (b[o] & 255) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | b[o + 3] & 255; }
    private int id(String s) { for (int i = 0; i < names.length; i++) if (names[i].equals(s)) return i; throw new IllegalArgumentException(s); }
    public void on(boolean sound, boolean music) { fxOn = sound; musicOn = music; }
    private byte[] lines; private volatile Voice voice; private volatile boolean voicesOn = true; private float talk;
    public void voices(boolean on) { voicesOn = on; if (!on) voice = null; }
    /** Somebody says these words now, instead of what was being said. Returns how many seconds that takes, 0 if nothing is heard. */
    public float voice(String who, String words) { voice = null; if (rec == null || !voicesOn || !fxOn || words.length() == 0) return 0; Voice v = Voice.find(lines, who, words); if (v == null) return 0; voice = v; return v.seconds(); }
    public boolean talking() { return voice != null; }
    public void hush() { voice = null; }
    public void quiet(boolean q) { quiet = q; }
    public void scene(int s, int l) { land = l; scene = s; }
    /** The story scene now is a warm one, or a sad one. */
    public void mood(boolean warm) { tender = warm; }
    /** How dangerous it is, 0 to 1, which brings in the second layer of a song; and whether the sea is in. */
    public void heat(float h, float in) { heat = h; sea = in; }

    // ---- what happens ----------------------------------------------------------------------------------------------------
    private int turn;
    private void play(String s, float gain, float pan, float rate, float in) { if (rec == null || !fxOn) return; int h = qHead, n = (h + 1) % Q; if (n == qTail) return; qId[h] = id(s); qGain[h] = gain; qPan[h] = pan; qRate[h] = rate; qIn[h] = in; qHead = n; }
    private float vary() { turn++; return .94f + .03f * (turn * 7 % 5); }
    public void on(int e, float k, float p, int l) {
        if (rec == null) return; switch (e) {
            case World.THROW: play("throw", .6f, p, vary(), 0); break; case World.CATCH_GRIP: play("grip", .6f, p, vary(), 0); break; case World.GRAB: play("grab", .5f, p, vary(), 0); break; case World.LETGO: play("letgo", .5f, p, 1.1f, 0); break;
            case World.LAND: play(k > 11 ? "land_h" : l == 2 ? "land_w" : "land_s", V.clamp(k * .06f, .15f, .8f), p, vary(), 0); break; case World.STEP: play((k > 0 ? l == 2 || l == 6 ? "stepm" : "stepw" : "steps") + (turn++ % 3), .42f, p, vary(), 0); break;
            case World.HURT: play("hurt", .8f, p, vary(), 0); break; case World.TOSS: play("toss", .6f, p, vary(), 0); break; case World.BUMP: play("bump", .5f * V.clamp(k, .2f, 1), p, vary(), 0); break; case World.BREAK: play("break", .7f * V.clamp(k, .3f, 1), p, vary(), 0); break;
            case World.SIGN: play("sign", .8f, 0, 1, 0); play("seacall", .22f, 0, .8f, .6f); break; case World.WAVE: play("wave", .95f, 0, 1, 0); break; case World.EBB: play("ebb", .6f, 0, 1, 0); break; case World.FLIP: play("flip", .6f, p, vary(), 0); break; case World.SNAP: play("snap", .6f, p, vary(), 0); break;
            case World.FOUND: play("found", .8f, p, 1, 0); break; case World.LIT: play("lit", .7f, p, 1, 0); play("clear", .3f, p, 1.5f, .1f); break; case World.BELL: play("bell", .85f, p, 1, 0); break; case World.LOST: play("lost", .7f, p, 1, 0); break; case World.SAVED: play("saved", .55f, p, 1 + .06f * (turn++ % 5), 0); break;
            case World.PLATE_ON: play("plate", .7f, p, 1, 0); break; case World.DOOR: play("door", .7f, p, 1, .1f); break; case World.BOUNCE: play("bounce", .7f, p, vary(), 0); break; case World.ROAR: play(l == 6 ? "seacall" : "roar", V.clamp(.35f + k * .5f, .3f, .9f), p, ROAR[Math.max(0, Math.min(6, l))] * vary(), 0); break;
            case World.TEAR: play("tear", .9f, p, 1, 0); break; case World.FREE: play("free", .9f, 0, 1, 0); break; case World.SLAM: play("slam", .85f * V.clamp(k, .4f, 1), p, vary(), 0); break; case World.JUMP: play("jump", .4f, p, vary(), 0); break; case World.CREAK: play("creak", .3f * V.clamp(k, .2f, 1), p, vary(), 0); break;
            case World.WASHED: play("washed", .95f, 0, 1, 0); under = 1.6f; break; case World.HEAL: play("heal", .6f, p, 1, 0); break; case World.IRON_GIVES: play("iron", .9f, p, 1, 0); play("found", .4f, p, .75f, .15f); break; case World.NO: play("no", .6f, p, 1, 0); break; case World.GLIDE: play("glide", .3f, p, vary(), 0); break;
            case World.INK: play("ink", .7f, p, 1, 0); break; case World.SPARK: play("spark", .7f, p, vary(), 0); break; case 100: play("page", .4f, 0, vary(), 0); break; case 101: play("tap", .5f, 0, vary(), 0); break; case 102: play("clear", .8f, 0, 1, 0); break; case 103: play("over", .8f, 0, 1, 0); break; case 104: play(k > 0 ? "seacall" : "wave", .8f, 0, 1, 0); break; default:
        }
    }
    private static final float[] ROAR = {1, 1, 1.25f, .8f, .65f, 1.5f, 1};
    private volatile float under;

    // ---- the songs: four decks, each remembers where it was ------------------------------------------------------------
    private final Song[] deck = new Song[4]; private final float[] loud = new float[4]; private final int[] turns = new int[4], of = {-1, -1, -1, -1}; private final float[] rest = new float[4]; private volatile int active;
    /** The next song of a deck, never the same twice running. */
    private int next(int d) {
        int n = turns[d]++, l = of[d]; switch (d) { case 0: return l == END ? n % 2 == 0 ? HOME : ASHORE : n % 3 == 2 ? HANDS : n % 3 == 1 ? LOWTIDE + n % 7 : ASHORE; case 1: return n % 4 == 0 || n % 4 == 2 ? LOWTIDE + l : n % 4 == 1 ? l == 0 ? LOWTIDE + 1 : LOWTIDE : ASHORE; case 2: return l == 1 ? n % 2 == 0 ? HANDS : LANTERN : n % 2 == 0 ? LANTERN : HANDS; default: return l == 6 ? n % 2 == 0 ? FACE : CLAWS : (l + n) % 2 == 0 ? CLAWS : TEETH; }
    }
    private void read() {
        Voice say = voice; if (say != null && say.ready < say.pcm.length) say.fill(); if (start == null) return; int s = scene, d = s == PLAY || s == WON || s == LOST ? 1 : s == TALE ? 2 : s == FIGHT ? 3 : 0, want = d == 0 ? s : d == 2 ? tender ? 1 : 0 : land;
        if ((of[d] != want) && (d != 2 || deck[d] == null || loud[d] <= 0)) { if (loud[d] <= .01f || d != active) { of[d] = want; turns[d] = d == 0 && want == MENU ? 0 : turns[d] / 4 * 4; deck[d] = open(next(d)); } else if (d == active) { of[d] = want; Song q = open(next(d)); swap = q; } }
        active = d; Song a = deck[d]; if (a != null && a.over()) { rest[d] += .025f; if (rest[d] > 1.0f) { rest[d] = 0; deck[d] = open(next(d)); } } for (Song q : deck) if (q != null) q.fill(24000);
    }
    /** A song that takes over as soon as the one that plays has faded. */ private volatile Song swap;
    private Song open(int k) { Song q = new Song(songs, start[k], k); q.fill(9600); return q; }

    // ---- mixing ------------------------------------------------------------------------------------------------------------
    private static final int ROOM = 1 << 14; private final float[] rl = new float[ROOM], rr = new float[ROOM]; private int at; private float dl, dr, gain, top, low = 1, duck = 1, seaL, uL, uR, mus; private double seaAt; private int seaId = -1;
    private static float to(float x, float g, float s) { return x < g ? Math.min(g, x + s) : Math.max(g, x - s); }
    public void render(short[] out, int n) {
        short[][] r = rec; if (r == null) { java.util.Arrays.fill(out, 0, n * 2, (short) 0); return; } if (seaId < 0) seaId = id("sea");
        while (qTail != qHead) { int i = qTail; int v = 0; double best = -1; for (int k = 0; k < N; k++) { if (vd[k] == null) { v = k; break; } double u = vp[k] / vd[k].length; if (u > best) { best = u; v = k; } } vd[v] = r[qId[i]]; vp[v] = 0; vs[v] = qRate[i] * FROM / (double) RATE; float g = qGain[i] / 32768f; vl[v] = g * V.cos((qPan[i] + 1) * .7854f) * 1.3f; vr[v] = g * V.sin((qPan[i] + 1) * .7854f) * 1.3f; vw[v] = .16f; vt[v] = qIn[i] * RATE; if (qGain[i] > .75f) duck = Math.min(duck, .72f); qTail = (i + 1) % Q; }
        int s = scene; float h = heat, wantTop = s == FIGHT || s == END ? 1 : s == PLAY ? .6f + .4f * V.step(.25f, .7f, h) : s == MENU ? .5f : 0, wantLow = s == WON || s == LOST ? .45f : s == TALE ? .7f : 1, q1 = 1f / (1.1f * RATE), q2 = 1f / (.8f * RATE); boolean wish = musicOn && !otherMusic; int act = active; Song next = swap; duck = Math.min(1, duck + n / (float) RATE * .4f); if (under > 0) under -= n / (float) RATE; float cut = under > 0 ? .05f : 1; float seaTo = fxOn ? sea * .5f : 0; short[] sd = r[seaId]; float awake = quiet ? 0 : 1; boolean[] can = new boolean[4]; for (int d = 0; d < 4; d++) can[d] = deck[d] != null && deck[d].can(n);
        Song[] dk = {deck[0], deck[1], deck[2], deck[3]};
        Voice say = voice; if (say != null && say.played >= say.pcm.length) { if (voice == say) voice = null; say = null; }
        for (int f = 0; f < n; f++) {
            float l = 0, rrr = 0, el = 0, er = 0; for (int v = 0; v < N; v++) { short[] d = vd[v]; if (d == null) continue; if (vt[v] > 0) { vt[v]--; continue; } int i = (int) vp[v]; if (i + 1 >= d.length) { vd[v] = null; continue; } float x = (float) (vp[v] - i), a = d[i] + (d[i + 1] - d[i]) * x; vp[v] += vs[v]; float b = a * vl[v], c = a * vr[v]; l += b; rrr += c; el += b * vw[v]; er += c * vw[v]; }
            seaL = to(seaL, seaTo, .000025f); if (seaL > 0) { int half = sd.length / 2; seaAt += FROM / (double) RATE; if (seaAt >= sd.length - 1) seaAt -= sd.length - 1; int a = (int) seaAt, b = (a + half) % (sd.length - 1); float u = a / (float) sd.length, wa = 1 - Math.abs(u * 2 - 1), z = (sd[a] * wa + sd[b] * (1 - wa)) / 32768f * seaL; l += z; rrr += z * .9f; }
            int m = ROOM - 1; float wl = rl[at - 2371 & m] * .4f + rr[at - 5907 & m] * .36f, wr = rr[at - 3389 & m] * .4f + rl[at - 7603 & m] * .36f; dl += (wl - dl) * .4f; dr += (wr - dr) * .4f; rl[at] = el + dl; rr[at] = er + dr; at = at + 1 & m; l += dl * 1.3f; rrr += dr * 1.3f;
            top = to(top, wantTop, q1); low = to(low, wantLow, q1); mus = to(mus, wish ? 1 : 0, q2); float ml = 0, mr = 0;
            for (int d = 0; d < 4; d++) { boolean on = d == act && mus > 0 && !(d == act && next != null); loud[d] = to(loud[d], on ? 1 : 0, q2); Song q = dk[d]; if (q == null || loud[d] <= 0 || !can[d] || q.over()) continue; float g = loud[d]; ml += (q.low(0) * low + q.top(0) * top) * g; mr += (q.low(1) * low + q.top(1) * top) * g; q.step(); }
            talk = to(talk, say != null ? 1 : 0, 1f / (.35f * RATE)); float g = duck * mus * 1.15f * (1 - .55f * talk); l += ml * g; rrr += mr * g; if (cut < 1 || Math.abs(uL - l) > 1e-6f) { float c = cut < 1 ? .05f : .9f; uL += (l - uL) * c; uR += (rrr - uR) * c; if (cut < 1) { l = uL; rrr = uR; } }
            if (say != null && say.played < say.ready) { float a = say.pcm[say.played++] / 32768f * 1.5f; l += a; rrr += a; }
            gain += (awake - gain) * .0008f; out[f * 2] = (short) (soft(l * gain) * 32000); out[f * 2 + 1] = (short) (soft(rrr * gain) * 32000);
        }
        if (next != null && loud[act] <= 0) { deck[act] = next; swap = null; }
    }
    /** Loud moments are rounded off, not cut off. */
    private static float soft(float x) { float a = Math.abs(x); return a < .6f ? x : Math.signum(x) * (.6f + .4f * (1 - (float) Math.exp(-(a - .6f) / .4f))); }
}
