package nail.sim;

import java.util.ArrayList;

/**
 * One battle: every filing counts and is simulated. Fixed steps of 1/30 s, no chance: the same fingers give the same battle.
 * Filings circle a pole or stand in a chain between two poles. Chains hold rust back and wear it down; a closed ring of chains wins over what is inside.
 */
public final class Field {
    public static final float DT = 1 / 30f, W = 10;
    public final float h;
    public static final int MOST = 1500;
    // ---- Filings
    public int n;
    public final float[] x = new float[MOST], y = new float[MOST], ox = new float[MOST], oy = new float[MOST], life = new float[MOST], dizzy = new float[MOST], dirX = new float[MOST], dirY = new float[MOST];
    /** 0 iron, 1 rust, 2 lying about. */
    public final byte[] side = new byte[MOST];
    /** The pole or chain it belongs to; -1: none. */
    public final int[] home = new int[MOST], link = new int[MOST], seed = new int[MOST];
    /** How brightly it still shines after having been won over. */
    public final float[] shine = new float[MOST];
    /** While a ring draws them in: seconds left and where to. */
    public final float[] tug = new float[MOST], tugX = new float[MOST], tugY = new float[MOST];
    /** 1: a splinter of rust, thin and fast, after tins and caps. */
    public final byte[] breed = new byte[MOST];
    private int seeds = 1;
    public Perks perks = new Perks();
    public final ArrayList<Pole> poles = new ArrayList<Pole>();
    public final ArrayList<Link> links = new ArrayList<Link>();
    private final Link[] byId = new Link[64];
    public float time; public int ticks;
    /** What happened, for sounds, sparks and the story: {what, x, y, more}. */
    public final ArrayList<float[]> news = new ArrayList<float[]>();
    public static final int KILL = 0, LOST = 1, SNAP = 2, TAUT = 3, CLOSED = 4, WON = 5, CLEANED = 6, BROKEN = 7, RUSTED = 8, TOOK = 9, FELL = 10, TACKED = 11, TRICK = 12, NESTGONE = 13, PICK = 14, NOTRICK = 15, SPLASH = 16, LOSTTIN = 17, WARN = 18;
    /** Counts for the end of a battle. */
    public int won, killed, lost, ringed;
    /** Of those lost: how many stood around a captain without any chain; how often a captain rusted; nests worn down and won over. */
    public int alone, rusted, ground, taken;
    public boolean tacks = true;
    /** Slows everything rust does; below 1 on easier settings. */
    public float rustHand = 1;
    /** How much rust comes at a time, set by the place in the story and the difficulty. */
    public float thick = 1;
    /** Above 1: nests give way sooner to plain fighting. */
    public float soft = 1;
    /** Rust stops growing by itself when there is this much of it. */
    public static final int FULL = 420;
    private int free;
    public int maxTacks = 4;

    // ---- Ground: squares of a quarter. Water 0..1; rings by side.
    public static final int CELL = 4;
    public final int cw = (int) (W * CELL), ch;
    public final float[] water, stain;
    public final byte[] inside;
    /** How far the closing of the ring has come, for each square, 0 to 1. */
    public final float[] gleam;
    private final int[] stack; private final byte[] wall; private final int[] group;
    /** Rings now closing: side, progress, middle. */
    public final float[] ringAt = new float[32]; public int rings;
    private final float[] ringX = new float[32], ringY = new float[32], ringAt0 = new float[32], ringX0 = new float[32], ringY0 = new float[32]; private final int[] ringSide = new int[32], ringSide0 = new int[32]; private int rings0;

    public Field(float h) {
        this.h = h; ch = (int) Math.ceil(h * CELL);
        water = new float[cw * ch]; stain = new float[cw * ch]; inside = new byte[cw * ch]; gleam = new float[cw * ch]; stack = new int[cw * ch * 2]; wall = new byte[cw * ch]; group = new int[cw * ch];
    }

    // ---- Setting things up -----------------------------------------------------------------------------------------------------------------------

    private int nextPole;
    public Pole pole(int kind, int who, int side, float px, float py) { Pole p = new Pole(nextPole++, kind, who, side, px, py); poles.add(p); return p; }
    public Pole captain(int who, int side, float px, float py, int filings) { Pole p = pole(Pole.CAPTAIN, who, side, px, py); learnt(p); around(p, Math.min(p.hold(), filings)); return p; }
    /** What a captain has learnt counts only on the side of iron. */
    private void learnt(Pole p) { p.holdMore = (perks.is(p, 0, 1) ? Who.HOLD[p.who] / 4 : 0) + (p.side == 0 && perks.back[p.who] ? Who.HOLD[p.who] / 5 : 0); p.speedMore = perks.is(p, 0, 2) ? 1.2f : 1; p.reachMore = perks.is(p, 2, 1) ? 0.9f : 0; }
    public void splinters(float px, float py, int k, float r) { int a = n; flakes(px, py, k, r); for (int i = a; i < n; i++) { breed[i] = 1; life[i] = 0.55f; } }
    public Pole lump(float px, float py) { return pole(Pole.LUMP, 0, 1, px, py); }
    /** A fridge magnet: plucks filings off captains and out of chains. */
    public Pole magnet(float px, float py) { return pole(Pole.MAGNET, 0, 1, px, py); }
    /** A rusty wing nut that hops over chains; where it will land shows on the ground first. */
    public Pole hopper(float px, float py) { Pole p = pole(Pole.HOPPER, 0, 1, px, py); p.wait = 1.4f; return p; }
    /** What moves by itself and is no filing: a battle isn't over before these are gone. */
    public int beasts() { int k = 0; for (Pole p : poles) if (p.side == 1 && !p.gone && (p.kind == Pole.LUMP || p.kind == Pole.MAGNET || p.kind == Pole.HOPPER)) k++; return k; }
    /** A penny that rolls in with a speed; copper, so no magnet holds it. */
    public Pole coin(float px, float py, float vx, float vy) { Pole p = pole(Pole.COIN, 0, 1, px, py); p.vx = vx; p.vy = vy; return p; }
    public void around(Pole p, int k) { for (int i = 0; i < k; i++) { float a = i * 2.39996f, r = 0.3f + 0.12f * (float) Math.sqrt(i); grain(p.x + r * cos(a), p.y + r * sin(a), p.side, p.id); } }
    public void loose(float px, float py, int k, float r) { for (int i = 0; i < k; i++) { float a = i * 2.39996f, q = r * (float) Math.sqrt((i + 0.5f) / k); grain(in(px + q * cos(a), 0.4f, W - 0.4f), in(py + q * sin(a), 0.4f, h - 0.4f), 2, -1); } }
    /** Free flakes of rust that make for the nearest iron. */
    public void flakes(float px, float py, int k, float r) { k = Math.round(k * thick); for (int i = 0; i < k; i++) { float a = i * 2.39996f, q = r * (float) Math.sqrt((i + 0.5f) / k); grain(in(px + q * cos(a), 0.2f, W - 0.2f), in(py + q * sin(a), 0.2f, h - 0.2f), 1, -1); } }
    public int grain(float gx, float gy, int s, int hm) {
        if (n >= MOST) return -1;
        int i = n++; x[i] = ox[i] = gx; y[i] = oy[i] = gy; side[i] = (byte) s; home[i] = hm; link[i] = -1; life[i] = 1; dizzy[i] = 0; seed[i] = seeds++; shine[i] = 0; dirX[i] = 1; dirY[i] = 0; breed[i] = 0; tug[i] = 0; return i;
    }
    private void drop(int i) {
        int j = --n; if (i == j) return;
        x[i] = x[j]; y[i] = y[j]; ox[i] = ox[j]; oy[i] = oy[j]; side[i] = side[j]; home[i] = home[j]; link[i] = link[j]; life[i] = life[j]; dizzy[i] = dizzy[j]; seed[i] = seed[j]; shine[i] = shine[j]; breed[i] = breed[j]; tug[i] = tug[j]; tugX[i] = tugX[j]; tugY[i] = tugY[j]; dirX[i] = dirX[j]; dirY[i] = dirY[j];
    }
    public Pole find(int id) { for (int i = 0; i < poles.size(); i++) if (poles.get(i).id == id) return poles.get(i); return null; }
    public Pole captain(int who) { for (Pole p : poles) if (p.kind == Pole.CAPTAIN && p.who == who && !p.gone) return p; return null; }
    public void clearFilings() { n = 0; for (int i = links.size() - 1; i >= 0; i--) { links.get(i).gone = true; byId[links.get(i).id] = null; } links.clear(); won = killed = lost = alone = 0; }
    /** Takes away what is gone at once. */
    public void sweep() { for (int i = poles.size() - 1; i >= 0; i--) if (poles.get(i).gone) poles.remove(i); }
    public int count(int kind, int s) { int k = 0; for (Pole p : poles) if (p.kind == kind && p.side == s && !p.gone) k++; return k; }
    public int filings(int s) { int k = 0; for (int i = 0; i < n; i++) if (side[i] == s) k++; return k; }
    /** Filings a captain could spend: around them or lent to their chains. */
    public int strength(Pole p) { return p.count + p.lent / 2; }

    static float cos(float a) { return (float) Math.cos(a); }
    static float sin(float a) { return (float) Math.sin(a); }
    static float in(float v, float a, float b) { return v < a ? a : v > b ? b : v; }
    public static float dist(float ax, float ay, float bx, float by) { float dx = ax - bx, dy = ay - by; return (float) Math.sqrt(dx * dx + dy * dy); }
    public static float dist(Pole a, Pole b) { return dist(a.x, a.y, b.x, b.y); }
    private void tell(int what, float px, float py, float more) { news.add(new float[]{what, px, py, more}); }

    public int cell(float px, float py) { return (int) in(px * CELL, 0, cw - 1) + (int) in(py * CELL, 0, ch - 1) * cw; }
    public boolean wet(float px, float py) { return water[cell(px, py)] > 0.5f; }
    /** A puddle: 1 in the middle, 0 at twice its size. */
    public void puddle(float px, float py, float rx, float ry) {
        for (int j = 0; j < ch; j++) for (int i = 0; i < cw; i++) { float a = ((i + 0.5f) / CELL - px) / rx, b = ((j + 0.5f) / CELL - py) / ry, q = 1.5f - (float) Math.sqrt(a * a + b * b); int o = j * cw + i; if (q > water[o]) water[o] = Math.min(1, q); }
    }

    // ---- One step -----------------------------------------------------------------------------------------------------------------------------------

    // Squares for finding neighbours, half a unit wide.
    private static final int BW = 20; private int[] first = new int[0], next = new int[MOST];
    private int bin(float px, float py) { int a = (int) (px * 2), b = (int) (py * 2), bh = first.length / BW; if (a < 0) a = 0; if (a >= BW) a = BW - 1; if (b < 0) b = 0; if (b >= bh) b = bh - 1; return b * BW + a; }
    private void sort() {
        int bh = (int) (h * 2) + 1; if (first.length != BW * bh) first = new int[BW * bh];
        java.util.Arrays.fill(first, -1);
        for (int i = 0; i < n; i++) { int b = bin(x[i], y[i]); next[i] = first[b]; first[b] = i; }
    }
    /** The nearest filing of another side within r (at most half a unit); -1 if none. */
    private int foe(int i, float r) {
        float best = r * r; int who = -1; float px = x[i], py = y[i]; int bh = first.length / BW, s = 1 - side[i];
        int a0 = Math.max(0, (int) ((px - r) * 2)), a1 = Math.min(BW - 1, (int) ((px + r) * 2)), b0 = Math.max(0, (int) ((py - r) * 2)), b1 = Math.min(bh - 1, (int) ((py + r) * 2));
        for (int b = b0; b <= b1; b++) for (int a = a0; a <= a1; a++) for (int j = first[b * BW + a]; j >= 0; j = next[j]) if (side[j] == s) { float dx = x[j] - px, dy = y[j] - py, q = dx * dx + dy * dy; if (q < best) { best = q; who = j; } }
        return who;
    }
    /** How many filings of a side are within r. */
    public int near(float px, float py, float r, int s) {
        int k = 0, bh = first.length / BW; if (bh == 0) return 0;
        int a0 = Math.max(0, (int) ((px - r) * 2)), a1 = Math.min(BW - 1, (int) ((px + r) * 2)), b0 = Math.max(0, (int) ((py - r) * 2)), b1 = Math.min(bh - 1, (int) ((py + r) * 2));
        for (int b = b0; b <= b1; b++) for (int a = a0; a <= a1; a++) for (int j = first[b * BW + a]; j >= 0; j = next[j]) if (side[j] == s) { float dx = x[j] - px, dy = y[j] - py; if (dx * dx + dy * dy < r * r) k++; }
        return k;
    }

    public final Mind mind = new Mind(this);
    /** Bars across the way: two ends and 1 while they are shut. */
    public final ArrayList<float[]> bars = new ArrayList<float[]>();
    public static final int CAPLOST = 19, CAPHOME = 20, FLED = 21, BOUNCE = 22, ROLLED = 23, GREW = 24;
    private boolean barred(float x0, float y0, float x1, float y1) { for (int i = 0; i < bars.size(); i++) { float[] b = bars.get(i); if (b[4] > 0 && cross(x0, y0, x1, y1, b[0], b[1], b[2], b[3])) return true; } return false; }

    public void step() {
        ticks++; time += DT;
        System.arraycopy(x, 0, ox, 0, n); System.arraycopy(y, 0, oy, 0, n);
        sort();
        mind.step();
        movePoles();
        chains();
        if (ticks % 3 == 0) rings();
        gleam();
        moveFilings();
        fight();
        tend();
        for (int i = poles.size() - 1; i >= 0; i--) if (poles.get(i).gone) poles.remove(i);
    }

    private void movePoles() {
        for (int k = 0; k < poles.size(); k++) {
            Pole p = poles.get(k);
            p.trick = Math.max(0, p.trick - DT); p.stun = Math.max(0, p.stun - DT); p.locked = Math.max(0, p.locked - DT);
            if (p.kind == Pole.SMALL) { small(p); continue; }
            if (p.kind == Pole.LUMP) { lump(p); continue; }
            if (p.kind == Pole.COIN) { coin(p); continue; }
            if (p.kind == Pole.MAGNET) { magnet(p); continue; }
            if (p.kind == Pole.HOPPER) { hopper(p); continue; }
            if (p.kind == Pole.NEST && p.roams) { roam(p); continue; }
            if (!p.captain()) continue;
            if (p.leap > 0) {
                p.leap = Math.max(0, p.leap - DT); float t = 1 - p.leap / LEAP; p.x = p.lx0 + (p.lx - p.lx0) * t; p.y = p.ly0 + (p.ly - p.ly0) * t;
                if (p.leap == 0) { land(p); }
                continue;
            }
            float vx = 0, vy = 0;
            if (p.busy() && p.stun == 0 && !p.fixed) {
                float dx = p.px[p.at] - p.x, dy = p.py[p.at] - p.y, d = (float) Math.sqrt(dx * dx + dy * dy);
                float v = Who.SPEED[p.who] * p.speedMore * (p.side == 1 ? 0.88f * (0.6f + 0.4f * rustHand) : 1);
                int crowd = near(p.x, p.y, 0.8f, 1 - p.side); v /= 1 + crowd * 0.07f;
                if (p.who == Who.LOCK && p.trick > 0) v = 0;
                float go = v * DT;
                while (d <= go && p.at < p.path) { p.x += dx; p.y += dy; go -= d; p.at++; if (p.at < p.path) { dx = p.px[p.at] - p.x; dy = p.py[p.at] - p.y; d = (float) Math.sqrt(dx * dx + dy * dy); } else d = 0; }
                if (d > 1e-4f) { vx = dx / d * v; vy = dy / d * v; }
            }
            p.vx += (vx - p.vx) * 0.35f; p.vy += (vy - p.vy) * 0.35f;
            float nx = p.x + p.vx * DT, ny = p.y + p.vy * DT;
            // A chain of the other side stops everybody except those who cut it.
            for (int l = 0; l < links.size(); l++) {
                Link q = links.get(l); if (q.side == p.side || !q.whole) continue;
                float s = along(q, nx, ny); if (s < 0 || s > 1) continue;
                float o = off(q, nx, ny), was = off(q, p.x, p.y);
                if (Math.abs(o) < 0.42f || o * was < 0) {
                    if (p.who == Who.SCISSORS && !q.locked()) { snap(q); tell(SNAP, nx, ny, q.side); continue; }
                    float to = was >= 0 ? 0.42f : -0.42f, ux = -(q.b.y - q.a.y) / q.len, uy = (q.b.x - q.a.x) / q.len; nx += ux * (to - o) * 0.5f; ny += uy * (to - o) * 0.5f;
                }
            }
            if (barred(p.x, p.y, nx + (nx - p.x) * 6, ny + (ny - p.y) * 6)) { nx = p.x; ny = p.y; }
            for (int m = 0; m < poles.size(); m++) { Pole o = poles.get(m); if (o == p) continue; float min = o.captain() ? 0.85f : o.kind == Pole.TACK ? 0.45f : 0.62f, dx = nx - o.x, dy = ny - o.y, d = (float) Math.sqrt(dx * dx + dy * dy); if (d < min) { if (d < 0.01f) { dx = 0.01f * (p.id > o.id ? 1 : -1); d = 0.01f; } nx += dx / d * (min - d) * 0.3f; ny += dy / d * (min - d) * 0.3f; } }
            if (wet(nx, ny) && !wet(p.x, p.y)) {
                // Slide along the shore.
                if (!wet(nx, p.y)) ny = p.y; else if (!wet(p.x, ny)) nx = p.x; else { nx = p.x; ny = p.y; }
            }
            p.x = in(nx, 0.75f, W - 0.75f); p.y = in(ny, 0.75f, h - 0.75f);
            float sp = (float) Math.sqrt(p.vx * p.vx + p.vy * p.vy);
            // They lean into the way they go and waddle a little.
            float want = in(p.vx * 0.16f, -0.5f, 0.5f) + (sp > 0.3f ? 0.13f * sin(time * 9 + p.id) * Math.min(1, sp) : 0.05f * sin(time * 1.3f + p.id * 2)); p.turn += (want - p.turn) * 0.25f;
        }
    }

    /** Bottle caps cannot fight; they roll along their way and hope for the best. */
    private void small(Pole p) {
        int foes = near(p.x, p.y, 0.55f, 1);
        if (foes > 0) { p.health -= DT * 0.05f * Math.min(8, foes); if (p.health <= 0) { p.gone = true; tell(CAPLOST, p.x, p.y, 0); return; } }
        if (p.busy() && !p.fixed) { float dx = p.px[p.at] - p.x, dy = p.py[p.at] - p.y, d = (float) Math.sqrt(dx * dx + dy * dy), v = 0.85f / (1 + foes * 0.25f); if (d < 0.1f) p.at++; else { p.vx = dx / d * v; p.vy = dy / d * v; p.x += p.vx * DT; p.y += p.vy * DT; p.turn += p.vx * DT * 2.2f; }
            if (!p.busy()) { p.gone = true; tell(CAPHOME, p.x, p.y, 0); } }
    }

    /** A lump of rust rolls at the nearest iron. A chain holds it for a while, then tears; plain filings hardly scratch it. */
    private void lump(Pole p) {
        Pole to = null; float bd = 1e9f; for (int k = 0; k < poles.size(); k++) { Pole q = poles.get(k); if (q.side != 0 || q.leap > 0 || q.steady || q.kind == Pole.TACK || q.kind == Pole.MAGNET) continue; float d = dist(p, q); if (d < bd) { bd = d; to = q; } }
        float v = 1.05f * (0.5f + 0.5f * rustHand); if (p.stun > 0) v = 0; float dx = 0, dy = 0; if (to != null && bd > 0.6f) { dx = (to.x - p.x) / bd; dy = (to.y - p.y) / bd; }
        p.vx += (dx * v - p.vx) * 0.12f; p.vy += (dy * v - p.vy) * 0.12f; float nx = p.x + p.vx * DT, ny = p.y + p.vy * DT; boolean held = false;
        for (int l = links.size() - 1; l >= 0; l--) { Link q = links.get(l); if (q.side == 1 || !q.whole) continue; float s = along(q, nx, ny); if (s < 0 || s > 1) continue; float o = off(q, nx, ny), was = off(q, p.x, p.y); if (Math.abs(o) < 0.62f || o * was < 0) { held = true; float t = was >= 0 ? 0.62f : -0.62f, ux = -(q.b.y - q.a.y) / Math.max(0.1f, q.len), uy = (q.b.x - q.a.x) / Math.max(0.1f, q.len); nx += ux * (t - o) * 0.6f; ny += uy * (t - o) * 0.6f; p.health -= DT * 0.05f; p.bump += DT; if (p.bump > 3.2f && !q.locked()) { p.bump = 0; tell(SNAP, p.x, p.y, 0); snap(q); } } }
        if (!held) p.bump = Math.max(0, p.bump - DT);
        p.x = in(nx, 0.6f, W - 0.6f); p.y = in(ny, 0.6f, h - 0.6f); p.turn += p.vx * DT * 1.6f + p.vy * DT * 0.8f;
        int foes = 0; for (int i = 0; i < n; i++) if (side[i] == 0) { float d = dist(x[i], y[i], p.x, p.y); if (d < 0.75f) { foes++; if ((seed[i] + ticks) % 9 == 0) life[i] -= link[i] >= 0 ? 0.05f : 0.16f; } }
        p.health -= DT * 0.0062f * Math.min(24, foes);
        if (p.health <= 0) { p.gone = true; tell(NESTGONE, p.x, p.y, 2); flakes(p.x, p.y, 10, 0.6f); }
    }
    /** A penny rolls straight on, bounces off chains and rims of water, and drops off the table in the end. Iron can't harm it. */
    private void coin(Pole p) {
        if (p.fixed) return;
        float nx = p.x + p.vx * DT, ny = p.y + p.vy * DT;
        for (int l = 0; l < links.size(); l++) { Link q = links.get(l); if (!q.whole) continue; float s = along(q, nx, ny); if (s < -0.05f || s > 1.05f) continue; float o = off(q, nx, ny), was = off(q, p.x, p.y);
            if (Math.abs(o) < 0.55f && o * (o - was) < 0 || o * was < 0) { float ux = -(q.b.y - q.a.y) / Math.max(0.1f, q.len), uy = (q.b.x - q.a.x) / Math.max(0.1f, q.len), k = p.vx * ux + p.vy * uy; p.vx -= 2 * k * ux; p.vy -= 2 * k * uy; nx = p.x; ny = p.y; q.taut = 1; tell(BOUNCE, p.x, p.y, 0); break; } }
        p.x = nx; p.y = ny; p.turn += (float) Math.sqrt(p.vx * p.vx + p.vy * p.vy) * DT * 1.8f;
        for (int i = 0; i < n; i++) if (link[i] < 0 && side[i] < 2) { float d = dist(x[i], y[i], p.x, p.y); if (d < 0.62f) { life[i] -= DT * 2.4f; dizzy[i] = Math.max(dizzy[i], 0.5f); } }
        for (int k = 0; k < poles.size(); k++) { Pole q = poles.get(k); if (q.kind == Pole.SMALL && dist(p, q) < 0.8f) q.health -= DT * 1.2f; else if (q.kind == Pole.TACK && dist(p, q) < 0.7f && !q.fixed) q.health -= DT * 2; else if (q.captain() && q.leap == 0 && dist(p, q) < 0.95f) q.stun = Math.max(q.stun, 0.25f); }
        if (p.x < -0.6f || p.y < -0.6f || p.x > W + 0.6f || p.y > h + 0.6f) { p.gone = true; tell(ROLLED, in(p.x, 0, W), in(p.y, 0, h), 0); }
    }

    /** The nearest captain of iron, or any tin that is nearer. */
    private Pole mark(Pole p, boolean tins) { Pole b = null; float bd = 1e9f; for (int k = 0; k < poles.size(); k++) { Pole q = poles.get(k); if (q.side != 0 || q.leap > 0 || q.steady && q.fixed || !q.captain() && !(tins && q.kind == Pole.TIN)) continue; float d = dist(p, q); if (d < bd) { bd = d; b = q; } } return b; }
    /** Rust or iron that stands against one of these things wears it down, slowly. */
    private void wear(Pole p, float much) { int foes = near(p.x, p.y, 0.85f, 0); p.health -= DT * much * Math.min(20, foes); if (p.health <= 0) { p.gone = true; for (int i = 0; i < n; i++) if (home[i] == p.id) home[i] = -1; killed++; tell(NESTGONE, p.x, p.y, 2); } }
    /** Slides after the captain it is nearest to and plucks at everything that isn't locked. Won over, it stays and plucks at rust. */
    private void magnet(Pole p) {
        int foe = 1 - p.side; if (p.stun > 0) return; Pole to = p.side == 1 ? mark(p, false) : null; float v = 0.62f * (0.5f + 0.5f * rustHand), dx = 0, dy = 0; if (to != null) { float d = dist(p, to); if (d > 1.7f) { dx = (to.x - p.x) / d * v; dy = (to.y - p.y) / d * v; } }
        p.vx += (dx - p.vx) * 0.08f; p.vy += (dy - p.vy) * 0.08f; float nx = p.x + p.vx * DT, ny = p.y + p.vy * DT; held(p, nx, ny, 0.6f); p.turn += p.vx * DT * 0.4f;
        if (ticks % 5 == 0 && p.count < p.hold()) { int best = -1; float bd = 2.3f; for (int i = 0; i < n; i++) if (side[i] == foe && tug[i] <= 0) { float d = dist(x[i], y[i], p.x, p.y); if (d >= bd) continue; if (link[i] >= 0) { Link l = byId[link[i]]; if (l == null || l.locked()) continue; } else if (home[i] >= 0) { Pole q = find(home[i]); if (q != null && (q.kind == Pole.TIN || q.captain() && (q.who == Who.LOCK && q.trick > 0 || q.locked > 0))) continue; } bd = d; best = i; }
            if (best >= 0) { side[best] = (byte) p.side; link[best] = -1; home[best] = p.id; life[best] = 1; dizzy[best] = 0; p.count++; if (p.side == 1) { lost++; tell(LOST, x[best], y[best], 0); } else { won++; shine[best] = 1; } } }
        // Full: it lets them go, and they are rust now.
        if (p.side == 1 && p.count >= p.hold()) for (int i = 0; i < n; i++) if (home[i] == p.id) home[i] = -1;
        if (p.side == 0 && p.count >= p.hold()) { Pole c = mark(p, true); if (c != null && dist(c, p) < 2.6f) for (int i = 0; i < n; i++) if (home[i] == p.id) home[i] = c.id; }
        if (p.side == 1) wear(p, 0.0045f);
    }
    /** Moves a thing unless a chain of iron is in the way. */
    private void held(Pole p, float nx, float ny, float r) { for (int l = 0; l < links.size(); l++) { Link q = links.get(l); if (q.side == p.side || !q.whole) continue; float s = along(q, nx, ny); if (s < 0 || s > 1) continue; float o = off(q, nx, ny), was = off(q, p.x, p.y); if (Math.abs(o) < r || o * was < 0) { float t = was >= 0 ? r : -r, ux = -(q.b.y - q.a.y) / Math.max(0.1f, q.len), uy = (q.b.x - q.a.x) / Math.max(0.1f, q.len); nx += ux * (t - o) * 0.5f; ny += uy * (t - o) * 0.5f; } } if (wet(nx, ny) && !wet(p.x, p.y)) { nx = p.x; ny = p.y; } p.x = in(nx, 0.7f, W - 0.7f); p.y = in(ny, 0.7f, h - 0.7f); }
    /** Sits, marks its next place, hops there over everything and shakes what it lands on. */
    private void hopper(Pole p) {
        if (p.leap > 0) { p.leap = Math.max(0, p.leap - DT); float t = 1 - p.leap / HOP; p.x = p.lx0 + (p.lx - p.lx0) * t; p.y = p.ly0 + (p.ly - p.ly0) * t; if (p.leap > 0) return;
            for (int i = 0; i < n; i++) if (side[i] == 0 && dist(x[i], y[i], p.x, p.y) < 1.15f) { life[i] -= 0.55f; dizzy[i] = 0.8f; } for (int i = links.size() - 1; i >= 0; i--) { Link l = links.get(i); if (l.side == 0 && l.whole && !l.locked()) { float s = in(along(l, p.x, p.y), 0, 1); if (dist(p.x, p.y, l.a.x + (l.b.x - l.a.x) * s, l.a.y + (l.b.y - l.a.y) * s) < 0.7f) { tell(SNAP, p.x, p.y, 0); snap(l); } } }
            tell(HOPPED, p.x, p.y, 1); p.wait = 2.5f / (0.5f + 0.5f * rustHand); return; }
        if (p.stun > 0) return; p.wait -= DT; if (p.wait > 0.9f) p.ready = 0;
        else if (p.ready == 0) { Pole to = mark(p, true); if (to == null) { p.wait = 1; return; } float d = Math.max(0.1f, dist(p, to)), go = Math.min(3.2f, d); p.lx = in(p.x + (to.x - p.x) / d * go, 0.8f, W - 0.8f); p.ly = in(p.y + (to.y - p.y) / d * go, 0.8f, h - 0.8f); p.ready = 1; }
        else if (p.wait <= 0) { p.lx0 = p.x; p.ly0 = p.y; p.leap = HOP; p.ready = 0; tell(HOPPED, p.x, p.y, 0); return; }
        wear(p, 0.011f);
    }
    public static final float HOP = 0.5f; public static final int HOPPED = 25;
    /** A lid that rolls about and sheds rust wherever it goes. */
    private void roam(Pole p) { Pole to = p.stun > 0 ? null : mark(p, true); float v = 0.55f * (0.5f + 0.5f * rustHand), dx = 0, dy = 0; if (to != null) { float d = dist(p, to); if (d > 2.0f) { dx = (to.x - p.x) / d * v; dy = (to.y - p.y) / d * v; } else { dx = -(to.y - p.y) / d * v * 0.7f; dy = (to.x - p.x) / d * v * 0.7f; } } p.vx += (dx - p.vx) * 0.06f; p.vy += (dy - p.vy) * 0.06f; held(p, p.x + p.vx * DT, p.y + p.vy * DT, 0.6f); p.turn += p.vx * DT * 1.3f + p.vy * DT * 0.5f; }

    static float along(Link q, float px, float py) { float dx = q.b.x - q.a.x, dy = q.b.y - q.a.y; return ((px - q.a.x) * dx + (py - q.a.y) * dy) / Math.max(0.01f, dx * dx + dy * dy); }
    static float off(Link q, float px, float py) { float dx = q.b.x - q.a.x, dy = q.b.y - q.a.y; return (-(px - q.a.x) * dy + (py - q.a.y) * dx) / Math.max(0.1f, (float) Math.sqrt(dx * dx + dy * dy)); }

    // ---- Chains

    public Link between(Pole a, Pole b) { for (int i = 0; i < links.size(); i++) { Link l = links.get(i); if (l.a == a && l.b == b || l.a == b && l.b == a) return l; } return null; }
    private int degree(Pole p) { int k = 0; for (int i = 0; i < links.size(); i++) if (links.get(i).a == p || links.get(i).b == p) k++; return k; }
    private boolean crosses(Pole a, Pole b) {
        for (int i = 0; i < links.size(); i++) { Link l = links.get(i); if (l.side != a.side || l.a == a || l.b == a || l.a == b || l.b == b) continue; if (cross(a.x, a.y, b.x, b.y, l.a.x, l.a.y, l.b.x, l.b.y)) return true; }
        return false;
    }
    static boolean cross(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy) {
        float p = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax), q = (bx - ax) * (dy - ay) - (by - ay) * (dx - ax), r = (dx - cx) * (ay - cy) - (dy - cy) * (ax - cx), s = (dx - cx) * (by - cy) - (dy - cy) * (bx - cx);
        return p * q < 0 && r * s < 0;
    }
    /** How far the two may be apart and still hold a chain. */
    public static float reach(Pole a, Pole b) { return Math.max(a.reach(), b.reach()); }
    public static int need(float len) { return Math.max(3, Math.round(len * 4.6f)); }
    /** Filings a pole can still lend. */
    private int spare(Pole p) { return Math.max(0, p.count - (p.captain() ? 3 : p.kind == Pole.NEST ? 6 : 0)); }

    /** Who can give a filing to this chain: an end, or a captain further along the chains. */
    private Pole donor(Link l) {
        Pole p = spare(l.a) >= spare(l.b) ? l.a : l.b; if (spare(p) > 0) return p;
        Pole best = null; int most = 0; for (int i = 0; i < links.size(); i++) { Link q = links.get(i); if (q == l || q.side != l.side || !q.whole) continue; boolean t = q.a == l.a || q.a == l.b || q.b == l.a || q.b == l.b; if (!t) continue; if (spare(q.a) > most) { most = spare(q.a); best = q.a; } if (spare(q.b) > most) { most = spare(q.b); best = q.b; } }
        return best;
    }
    /** What a pole and those chained to it could lend. */
    private int means(Pole p) { int k = spare(p); if (k == 0) for (int i = 0; i < links.size(); i++) { Link q = links.get(i); if (q.whole && (q.a == p || q.b == p)) k = Math.max(k, spare(q.a == p ? q.b : q.a)); } return k; }

    private void snap(Link l) {
        if (l.gone) return; l.gone = true; links.remove(l); byId[l.id] = null;
        for (int i = 0; i < n; i++) if (link[i] == l.id) { link[i] = -1; Pole to = dist(x[i], y[i], l.a.x, l.a.y) < dist(x[i], y[i], l.b.x, l.b.y) && l.a.captain() || !l.b.captain() ? l.a : l.b; if (to.gone) to = to == l.a ? l.b : l.a; home[i] = to.gone || to.side != side[i] ? -1 : to.id; }
    }

    private void chains() {
        for (int k = 0; k < poles.size(); k++) { Pole p = poles.get(k); p.count = p.lent = 0; p.linked = false; }
        for (int i = 0; i < links.size(); i++) links.get(i).crew = 0;
        for (int i = 0; i < n; i++) if (link[i] >= 0) { Link l = byId[link[i]]; if (l == null) { link[i] = -1; home[i] = -1; } else l.crew++; } else if (home[i] >= 0) { Pole p = find(home[i]); if (p == null) home[i] = -1; else p.count++; }
        for (int i = links.size() - 1; i >= 0; i--) {
            Link l = links.get(i); l.len = dist(l.a, l.b); l.need = need(l.len);
            boolean over = l.a.gone || l.b.gone || l.a.side != l.b.side || l.len > reach(l.a, l.b) * 1.10f || l.len < 0.75f || l.a.leap > 0 || l.b.leap > 0;
            if (!over && l.whole && l.crew < l.need * 0.35f) { over = true; tell(SNAP, (l.a.x + l.b.x) / 2, (l.a.y + l.b.y) / 2, l.side); }
            if (over) { snap(l); continue; }
            l.a.lent += l.crew; l.b.lent += l.crew;
            // One more hand from the end that has more to give.
            for (int m = 0; m < 2 && l.crew < l.need; m++) {
                Pole p = donor(l); if (p == null) break;
                int best = -1; float bd = 1e9f; float mx = (l.a.x + l.b.x) / 2, my = (l.a.y + l.b.y) / 2;
                for (int g = 0; g < n; g++) if (link[g] < 0 && home[g] == p.id && dizzy[g] == 0) { float dx = x[g] - mx, dy = y[g] - my, d = dx * dx + dy * dy; if (d < bd) { bd = d; best = g; } }
                if (best < 0) break;
                link[best] = l.id; home[best] = -1; p.count--; l.crew++;
            }
            // Too many for a chain that has grown shorter.
            if (l.crew > l.need + 2) for (int g = 0; g < n; g++) if (link[g] == l.id) { link[g] = -1; home[g] = (l.a.captain() && (!l.b.captain() || l.a.count < l.b.count) ? l.a : l.b).id; l.crew--; break; }
            boolean w = l.crew >= l.need * (l.whole ? 0.5f : 0.75f); if (w && !l.whole) { tell(TAUT, (l.a.x + l.b.x) / 2, (l.a.y + l.b.y) / 2, l.side); l.taut = 1; } l.whole = w; if (w) l.a.linked = l.b.linked = true; l.taut = Math.max(0, l.taut - DT * 2);
        }
        if (ticks % 4 != 0) return;
        for (int s = 0; s < 2; s++) while (true) {
            Pole pa = null, pb = null; float bd = 1e9f;
            for (int i = 0; i < poles.size(); i++) { Pole a = poles.get(i); if (a.side != s || a.gone || a.kind >= Pole.SMALL || a.leap > 0 || a.stun > 0) continue;
                for (int j = i + 1; j < poles.size(); j++) { Pole b = poles.get(j); if (b.side != s || b.gone || b.kind >= Pole.SMALL || b.leap > 0 || b.stun > 0) continue;
                    if (s == 1 && a.kind == Pole.NEST && b.kind == Pole.NEST && !(a.fixed && b.fixed)) continue;
                    float d = dist(a, b); if (d > reach(a, b) || d < 0.95f || d >= bd) continue; if (means(a) + means(b) < need(d) * 0.8f || between(a, b) != null || degree(a) >= 4 || degree(b) >= 4 || crosses(a, b)) continue; pa = a; pb = b; bd = d; } }
            if (pa == null) break;
            int id = -1; for (int i = 0; i < byId.length; i++) if (byId[i] == null) { id = i; break; } if (id < 0) break;
            Link l = new Link(id, pa, pb); byId[id] = l; links.add(l); l.len = bd; l.need = need(bd);
        }
    }

    // ---- Rings: squares that can't be reached from the rim without crossing a chain.

    private void rings() {
        java.util.Arrays.fill(inside, (byte) 0);
        rings0 = rings; for (int r = 0; r < rings; r++) { ringAt0[r] = ringAt[r]; ringX0[r] = ringX[r]; ringY0[r] = ringY[r]; ringSide0[r] = ringSide[r]; } rings = 0;
        for (int s = 0; s < 2; s++) {
            int k = 0; for (int i = 0; i < links.size(); i++) if (links.get(i).side == s && links.get(i).whole) k++; if (k < 3) continue;
            java.util.Arrays.fill(wall, (byte) 0);
            for (int i = 0; i < links.size(); i++) { Link l = links.get(i); if (l.side != s || !l.whole) continue; int m = (int) (l.len * CELL * 3) + 1; for (int t = 0; t <= m; t++) { float f = t / (float) m; wall[cell(l.a.x + (l.b.x - l.a.x) * f, l.a.y + (l.b.y - l.a.y) * f)] = 1; } }
            int top = 0; for (int i = 0; i < cw; i++) { top = push(i, top); top = push(i + (ch - 1) * cw, top); } for (int j = 0; j < ch; j++) { top = push(j * cw, top); top = push(j * cw + cw - 1, top); }
            while (top > 0) { int c = stack[--top], a = c % cw, b = c / cw; if (a > 0) top = push(c - 1, top); if (a < cw - 1) top = push(c + 1, top); if (b > 0) top = push(c - cw, top); if (b < ch - 1) top = push(c + cw, top); }
            for (int c0 = 0; c0 < wall.length; c0++) if (wall[c0] == 0 && rings < 32) {
                // One room of the ring.
                top = 0; int size = 0; float sx = 0, sy = 0; wall[c0] = 3; stack[top++] = c0; int from = size;
                int[] list = group; while (top > 0) { int c = stack[--top], a = c % cw, b = c / cw; list[size++] = c; sx += a; sy += b; if (a > 0 && wall[c - 1] == 0) { wall[c - 1] = 3; stack[top++] = c - 1; } if (a < cw - 1 && wall[c + 1] == 0) { wall[c + 1] = 3; stack[top++] = c + 1; } if (b > 0 && wall[c - cw] == 0) { wall[c - cw] = 3; stack[top++] = c - cw; } if (b < ch - 1 && wall[c + cw] == 0) { wall[c + cw] = 3; stack[top++] = c + cw; } }
                if (size < 5) continue; sx = (sx / size + 0.5f) / CELL; sy = (sy / size + 0.5f) / CELL;
                if (opened(s, sx, sy)) for (int i = 0; i < n; i++) if (side[i] == 1 - s && home[i] < 0 && link[i] < 0) { float dx = sx - x[i], dy = sy - y[i], d = (float) Math.sqrt(dx * dx + dy * dy); if (d > 4.5f) continue; int c = cell(x[i], y[i]); if (has(list, size, c) || d > 0.1f && (has(list, size, cell(x[i] + dx / d * 0.6f, y[i] + dy / d * 0.6f)) || has(list, size, cell(x[i] + dx / d * GRAB, y[i] + dy / d * GRAB)))) { tug[i] = 0.9f; tugX[i] = sx; tugY[i] = sy; } }
                for (int i = 0; i < size; i++) inside[list[i]] = (byte) (s + 1);
                int foes = 0, big = 0; for (int i = 0; i < n; i++) if (side[i] == 1 - s && caught(i, list, size, sx, sy)) foes++;
                for (int i = 0; i < poles.size(); i++) { Pole p = poles.get(i); if (p.side != s && p.side != 2 && p.kind != Pole.COIN && within(list, size, p)) big++; }
                float was = 0, bd = 1.6f; for (int r = 0; r < rings0; r++) if (ringSide0[r] == s) { float d = dist(sx, sy, ringX0[r], ringY0[r]); if (d < bd) { bd = d; was = ringAt0[r]; } }
                if (foes + big == 0) { was = Math.max(0, was - 0.1f); if (was == 0) continue; }
                else { if (was == 0) tell(CLOSED, sx, sy, s); was += DT * 3 / (0.7f + foes * 0.015f + big * 0.6f); }
                int r = rings++; ringAt[r] = was; ringX[r] = sx; ringY[r] = sy; ringSide[r] = s;
                for (int i = 0; i < size; i++) gleam[list[i]] = Math.max(gleam[list[i]], Math.min(1, was) * 0.8f + 0.2f);
                if (was >= 1) { winOver(s, list, size, sx, sy, foes + big * 5); ringAt[r] = 0; }
            }
        }
    }
    /** How far outside a ring rust is still drawn in at the moment the ring closes. */
    private static final float GRAB = 1.25f;
    private boolean caught(int i, int[] list, int size, float sx, float sy) { return has(list, size, cell(x[i], y[i])) || tug[i] > 0 && Math.abs(tugX[i] - sx) + Math.abs(tugY[i] - sy) < 1; }
    /** Rings there were a moment ago: x, y, side, time, last breath. A ring draws in what is near when it closes, and again every few seconds while it stands. */
    private final ArrayList<float[]> known = new ArrayList<float[]>();
    private boolean opened(int s, float sx, float sy) { float[] b = null; float bd = 1.6f; for (int i = known.size() - 1; i >= 0; i--) { float[] k = known.get(i); if (time - k[3] > 1.0f) { known.remove(i); continue; } float d = dist(sx, sy, k[0], k[1]); if ((int) k[2] == s && d < bd) { bd = d; b = k; } } if (b != null) { b[0] = sx; b[1] = sy; b[3] = time; if (time - b[4] < BREATH) return false; b[4] = time; return true; } known.add(new float[]{sx, sy, s, time, time}); return true; }
    private static final float BREATH = 2.4f;
    private int push(int c, int top) { if (wall[c] != 0) return top; wall[c] = 2; stack[top++] = c; return top; }
    private final java.util.BitSet marks = new java.util.BitSet(); private int[] markOf; private int markSize = -1, markFirst = -1, markTick = -1;
    private boolean has(int[] list, int size, int c) {
        if (markOf != list || markSize != size || markFirst != list[0] || markTick != ticks) { marks.clear(); for (int i = 0; i < size; i++) marks.set(list[i]); markOf = list; markSize = size; markFirst = list[0]; markTick = ticks; }
        return marks.get(c);
    }
    /** A thing that lies under a chain belongs to the room next to it. */
    private boolean within(int[] list, int size, Pole p) { if (has(list, size, cell(p.x, p.y))) return true; return wall[cell(p.x, p.y)] == 1 && (has(list, size, cell(p.x + 0.35f, p.y)) || has(list, size, cell(p.x - 0.35f, p.y)) || has(list, size, cell(p.x, p.y + 0.35f)) || has(list, size, cell(p.x, p.y - 0.35f))); }
    public float ringNow(int s) { float b = 0; for (int r = 0; r < rings; r++) if (ringSide[r] == s) b = Math.max(b, ringAt[r]); return b; }

    private void winOver(int s, int[] list, int size, float sx, float sy, int much) {
        int k = 0;
        Pole take = null; float bd = 1e9f; for (int i = 0; i < poles.size(); i++) { Pole p = poles.get(i); if (p.side == s && p.captain()) { float d = dist(p.x, p.y, sx, sy) + (p.count >= p.hold() ? 5 : 0); if (d < bd) { bd = d; take = p; } } }
        for (int i = 0; i < n; i++) if (side[i] == 1 - s && caught(i, list, size, sx, sy)) {
            tug[i] = 0;
            if (link[i] >= 0) link[i] = -1; side[i] = (byte) s; life[i] = 1; shine[i] = 1; dizzy[i] = 0.3f; home[i] = take == null ? -1 : take.id; k++; }
        if (s == 0) { won += k; ringed++; }
        for (int i = 0; i < poles.size(); i++) { Pole p = poles.get(i); if (p.side == s || p.side == 2 || p.kind == Pole.COIN || !within(list, size, p)) continue;
            if (p.kind == Pole.NEST) { p.gone = true; Pole t = pole(Pole.TIN, 0, s, p.x, p.y); t.held = 1; if (s == 0) taken++; tell(NESTGONE, p.x, p.y, 1); }
            else if (p.kind == Pole.MAGNET) { for (int i2 = 0; i2 < n; i2++) if (home[i2] == p.id) { side[i2] = (byte) s; shine[i2] = 1; } p.side = s; p.stop(); if (s == 0) { taken++; tell(CLEANED + 100, p.x, p.y, 0); } }
            else if (p.kind == Pole.LUMP || p.kind == Pole.HOPPER) { p.gone = true; if (s == 0) { won += 22; taken++; } loose(p.x, p.y, 22, 0.8f); tell(NESTGONE, p.x, p.y, 2); }
            else if (p.shy) { p.gone = true; tell(FLED, p.x, p.y, p.who); }
            else if (!p.steady) turnOver(p, s); }
        tell(WON, sx, sy, Math.min(999, k) + s * 1000);
    }
    /** A captain, tack or tin goes over to the other side. */
    public void turnOver(Pole p, int s) {
        for (int i = links.size() - 1; i >= 0; i--) { Link l = links.get(i); if (l.a == p || l.b == p) snap(l); }
        for (int i = 0; i < n; i++) if (home[i] == p.id) { side[i] = (byte) s; shine[i] = 1; life[i] = 1; }
        p.side = s; if (p.captain()) learnt(p); p.cover = 0; p.stop(); p.stun = 0.8f; p.trick = 0; p.locked = 0; p.mark = -1; p.wait = 0; p.ready = 0;
        if (p.captain()) { if (s == 0) around(p, 8); if (s == 1) rusted++; tell(s == 0 ? CLEANED : RUSTED, p.x, p.y, p.who); } else tell(s == 0 ? TOOK : LOSTTIN, p.x, p.y, 0);
    }

    private void gleam() { for (int i = 0; i < gleam.length; i++) if (gleam[i] > 0) gleam[i] = Math.max(0, gleam[i] - DT * 2.2f); }

    // ---- Filings

    private final int[] turnOf = new int[256];
    private void moveFilings() {
        int[] slot = new int[Math.max(256, nextPole + 1)], on = new int[64];
        for (int i = 0; i < n; i++) {
            if (dizzy[i] > 0) dizzy[i] = Math.max(0, dizzy[i] - DT); if (shine[i] > 0) shine[i] = Math.max(0, shine[i] - DT * 0.8f);
            if (side[i] == 2) { pull(i); continue; }
            if (tug[i] > 0) { tug[i] -= DT; float q = 0.55f, a = seed[i] * 2.39996f, dx = tugX[i] + q * cos(a) - x[i], dy = tugY[i] + q * sin(a) - y[i], d = (float) Math.sqrt(dx * dx + dy * dy) + 1e-4f, go = Math.min(5.5f * DT, d * 0.3f); x[i] += dx / d * go; y[i] += dy / d * go; dirX[i] = dx / d; dirY[i] = dy / d; continue; }
            float tx, ty, most = 6.2f, gx, gy; Pole p = null; Link l = null;
            if (link[i] >= 0) {
                l = byId[link[i]]; int k = on[l.id]++, m = Math.max(1, l.crew); float f = (k + 0.5f) / m; f = 0.06f + f * 0.88f; float dx = l.b.x - l.a.x, dy = l.b.y - l.a.y, d = Math.max(0.1f, l.len);
                float b = (seed[i] % 5 - 2) * 0.075f * 4 * f * (1 - f); tx = l.a.x + dx * f - dy / d * b; ty = l.a.y + dy * f + dx / d * b; gx = dx / d; gy = dy / d; most = 8f;
            } else if (home[i] >= 0) {
                p = find(home[i]); int k = slot[p.id]++; float r = 0.44f + 0.112f * (float) Math.sqrt(k), a = k * 2.39996f + p.turn * 0.6f;
                if (p.kind == Pole.TIN || p.kind == Pole.NEST || p.kind == Pole.MAGNET) r += 0.22f;
                tx = p.x + r * cos(a); ty = p.y + r * sin(a); gx = x[i] - p.x; gy = y[i] - p.y;
                // Those at the edge lunge at rust that comes near.
                if (dizzy[i] == 0) { int f = foe(i, 0.5f); if (f >= 0 && dist(x[f], y[f], p.x, p.y) < r + 0.95f) { tx = x[f]; ty = y[f]; gx = x[f] - x[i]; gy = y[f] - y[i]; most = 3.2f; } }
            } else {
                Pole to = side[i] == 1 ? prey(i) : friend(i);
                if (to == null) { tx = x[i] + 0.2f * sin(time + seed[i]); ty = y[i] + 0.2f * cos(time * 0.8f + seed[i]); gx = 1; gy = 0; }
                else { float d = dist(x[i], y[i], to.x, to.y); tx = to.x; ty = to.y; gx = tx - x[i]; gy = ty - y[i];
                    // A loose crowd, not a line of ants.
                    float w = in(d * 0.35f, 0.3f, 1.1f), a = seed[i] * 2.39996f; tx += w * cos(a); ty += w * sin(a); }
                most = side[i] == 1 ? (1.65f + (seed[i] % 7) * 0.07f) * (0.5f + 0.5f * rustHand) * (breed[i] == 1 ? 1.9f : 1) : 3.5f;
                if (side[i] == 1) { int f = foe(i, 0.45f); if (f >= 0) { tx = x[f]; ty = y[f]; } }
                else if (to != null && dist(x[i], y[i], to.x, to.y) < 1.5f) home[i] = to.id;
            }
            if (dizzy[i] > 0) most *= 0.12f;
            float dx = tx - x[i], dy = ty - y[i], d = (float) Math.sqrt(dx * dx + dy * dy), go = Math.min(most * DT, d * 0.34f); if (home[i] < 0 && link[i] < 0) go = Math.min(most * DT, d);
            float nx = x[i], ny = y[i]; if (d > 1e-4f) { nx += dx / d * go; ny += dy / d * go; }
            // Nobody passes a chain of the other side.
            for (int q = 0; q < links.size(); q++) { Link e = links.get(q); if (e.side == side[i] || !e.whole) continue; float s = along(e, nx, ny); if (s < 0 || s > 1) continue; float o = off(e, nx, ny), was = off(e, x[i], y[i]);
                if (Math.abs(o) < 0.24f || o * was < 0 && Math.abs(was) < 0.6f) { float t = was >= 0 ? 0.24f : -0.24f, ux = -(e.b.y - e.a.y) / Math.max(0.1f, e.len), uy = (e.b.x - e.a.x) / Math.max(0.1f, e.len); nx += ux * (t - o); ny += uy * (t - o); } }
            if (p == null || p.leap == 0) if (wet(nx, ny) && !wet(x[i], y[i]) && side[i] == 0 && link[i] < 0) { nx = x[i] + (nx - x[i]) * 0.2f; ny = y[i] + (ny - y[i]) * 0.2f; }
            if (!bars.isEmpty() && barred(x[i], y[i], nx, ny)) { nx = x[i]; ny = y[i]; }
            x[i] = in(nx, 0.3f, W - 0.3f); y[i] = in(ny, 0.3f, h - 0.3f);
            float g = (float) Math.sqrt(gx * gx + gy * gy); if (g > 1e-3f) { gx /= g; gy /= g; if (gx * dirX[i] + gy * dirY[i] < 0 && home[i] < 0) { gx = -gx; gy = -gy; } dirX[i] += (gx - dirX[i]) * 0.3f; dirY[i] += (gy - dirY[i]) * 0.3f; }
        }
        // Flakes keep a little apart.
        for (int i = ticks % 2; i < n; i += 2) if (home[i] < 0 && link[i] < 0 && side[i] < 2) {
            float ax = 0, ay = 0; int k = 0; for (int j = first[bin(x[i], y[i])]; j >= 0 && k < 14; j = next[j]) if (j != i && j < n && side[j] == side[i] && home[j] < 0) { k++; float dx = x[i] - x[j], dy = y[i] - y[j], q = dx * dx + dy * dy; if (q < 0.0484f) { float d = (float) Math.sqrt(q) + 1e-4f, g = (0.22f - d) / d * 0.22f; if (d < 0.01f) { dx = 0.01f * cos(seed[i]); dy = 0.01f * sin(seed[i]); } ax += dx * g; ay += dy * g; } }
            x[i] = in(x[i] + in(ax, -0.09f, 0.09f), 0.3f, W - 0.3f); y[i] = in(y[i] + in(ay, -0.09f, 0.09f), 0.3f, h - 0.3f); }
    }
    /** Loose iron comes to a captain who passes. */
    private void pull(int i) {
        Pole best = null; float bd = 1e9f;
        for (int k = 0; k < poles.size(); k++) { Pole p = poles.get(k); if (!p.captain() || p.count + p.lent / 2 >= p.hold() || p.leap > 0) continue; float r = p.who == Who.SHOE ? (p.trick > 0 ? 3.6f : 2.2f) : 1.35f, d = dist(x[i], y[i], p.x, p.y); if (d < r && d - r < bd) { bd = d - r; best = p; } }
        if (best == null) return;
        float dx = best.x - x[i], dy = best.y - y[i], d = (float) Math.sqrt(dx * dx + dy * dy); float go = Math.min(3.4f * DT, d); x[i] += dx / d * go; y[i] += dy / d * go; dirX[i] = dx / d; dirY[i] = dy / d;
        if (d < 0.7f) { side[i] = (byte) best.side; home[i] = best.id; best.count++; if (best.side == 0) { shine[i] = 0.6f; tell(PICK, x[i], y[i], 0); } }
    }
    private Pole prey(int i) {
        Pole best = null; float bd = 1e9f; int g = -1 - home[i];
        for (int k = 0; k < poles.size(); k++) { Pole p = poles.get(k); if (p.side != 0 || p.leap > 0 || p.steady && p.fixed || p.kind == Pole.MAGNET) continue; float d = dist(x[i], y[i], p.x, p.y) * (p.kind == Pole.TACK ? 1.3f : p.kind == Pole.TIN ? 0.85f : p.kind == Pole.SMALL ? 0.7f : 1); if (breed[i] == 1 && (p.kind == Pole.TIN || p.kind == Pole.SMALL)) d *= 0.35f; if (d < bd) { bd = d; best = p; } }
        return best;
    }
    private Pole friend(int i) { Pole best = null; float bd = 1e9f; for (int k = 0; k < poles.size(); k++) { Pole p = poles.get(k); if (p.side != 0 || p.kind == Pole.TACK || p.kind >= Pole.SMALL) continue; float d = dist(x[i], y[i], p.x, p.y); if (d < bd) { bd = d; best = p; } } return best; }

    // ---- Blows

    private boolean bites(Pole p) { return p.who == Who.KEY && p.locked > 0 && perks.is(p, 1, 2); }
    private static final float BLOW = 0.55f;
    /** Plain fighting is slow on both sides: crowds last long enough to be shut in. */
    public static float IRONBLOW = 0.5f, RUSTBLOW = 0.6f;
    private void fight() {
        for (int i = 0; i < n; i++) {
            if (side[i] == 2 || dizzy[i] > 0 || tug[i] > 0) continue;
            int f = foe(i, link[i] >= 0 ? 0.40f : 0.32f); if (f < 0 || tug[f] > 0) continue;
            // Whoever is shut in neither strikes nor is struck: the ring decides.
            if (inside[cell(x[f], y[f])] == side[i] + 1 || inside[cell(x[i], y[i])] == side[f] + 1) continue;
            float d = BLOW * DT; if (link[i] >= 0) { d *= 1.2f; Link m = byId[link[i]]; if (m != null && m.locked() && (bites(m.a) || bites(m.b))) d *= 2; } else if (home[i] >= 0) { Pole m = find(home[i]); if (m != null && m.who == Who.LOCK && m.captain() && m.trick > 0 && perks.is(m, 1, 2)) d *= 2; } if (side[i] == 1) d *= RUSTBLOW * (0.75f + 0.25f * rustHand); else d *= IRONBLOW;
            if (link[f] >= 0) { Link l = byId[link[f]]; if (l != null) d *= l.locked() ? 0 : perks.is(l.a, 2, 2) || perks.is(l.b, 2, 2) ? 0.15f : 0.30f; }
            if (home[f] >= 0) { Pole p = find(home[f]); if (p != null) { if (p.who == Who.LOCK && p.captain() && p.trick > 0) d *= 0.2f; else if (p.linked) d *= 0.6f; } }
            life[f] -= d;
        }
        for (int i = n - 1; i >= 0; i--) if (life[i] <= 0) { if (side[i] == 1) killed++; else { lost++; if (link[i] < 0 && home[i] >= 0) { Pole p = find(home[i]); if (p != null && p.captain() && !p.linked) alone++; } } tell(side[i] == 1 ? KILL : LOST, x[i], y[i], 0); drop(i); }
    }

    // ---- What poles do

    private void tend() {
        free = 0; for (int i = 0; i < n; i++) if (side[i] == 1) free++;
        for (int k = 0; k < poles.size(); k++) {
            Pole p = poles.get(k); if (p.gone) continue;
            if (p.kind >= Pole.SMALL) continue;
            int foes = p.side == 2 ? 0 : near(p.x, p.y, 0.85f, 1 - p.side);
            if (p.kind == Pole.CAPTAIN) {
                boolean bare = p.count == 0 && p.leap == 0;
                if (bare && foes > 0 && !p.steady && !(p.side == 1 && p.dear)) {
                    if (p.cover == 0) tell(WARN, p.x, p.y, p.who + p.side * 100);
                    p.cover += DT * (0.12f + 0.012f * Math.min(12, foes)) * (p.side == 0 ? 1.1f : 0.8f);
                    if (p.cover >= 1) { if (p.side == 0) { turnOver(p, 1); for (int i = 0; i < n; i++) if (side[i] == 1 && home[i] < 0 && link[i] < 0 && dist(x[i], y[i], p.x, p.y) < 1.6f) home[i] = p.id; }
                        else if (p.kind == Pole.LUMP) { p.gone = true; loose(p.x, p.y, 22, 0.8f); tell(NESTGONE, p.x, p.y, 2); }
            else if (p.shy) { p.gone = true; tell(FLED, p.x, p.y, p.who); }
                        else { p.gone = true; for (int i = links.size() - 1; i >= 0; i--) { Link l = links.get(i); if (l.a == p || l.b == p) snap(l); } loose(p.x, p.y, 24, 0.9f); tell(BROKEN, p.x, p.y, p.who); } }
                } else p.cover = Math.max(0, p.cover - DT * 0.35f);
            } else if (p.kind == Pole.TACK) {
                if (foes > 0 && !p.steady) p.health -= DT * (p.grown > 0 ? 0.007f : 0.022f) * Math.min(12, foes); else p.health = Math.min(1, p.health + DT * 0.05f);
                if (p.health <= 0) { p.gone = true; tell(FELL, p.x, p.y, p.side); }
            } else if (p.kind == Pole.TIN) {
                if (p.side < 2) {
                    if (p.count < p.hold()) { p.make += DT * (p.side == 0 ? 0.8f : 0.7f) * (p.grown > 0 ? 2 : 1); if (p.make >= 1) { p.make -= 1; float a = seeds * 2.4f; grain(p.x + 0.3f * cos(a), p.y + 0.3f * sin(a), p.side, p.id); } }
                    // Hands filings to a captain who stops by, but keeps a guard.
                    if (ticks % 3 == 0 && foes == 0) for (int m = 0; m < poles.size(); m++) { Pole c = poles.get(m); if (c.captain() && c.side == p.side && p.count > 6 && c.count + c.lent / 2 < c.hold() && dist(c, p) < 1.7f) { give(p, c); break; } }
                    if (p.count == 0 && foes >= 3 && !p.steady) { p.held -= DT * 0.5f; if (p.held <= 0) { p.held = 0; turnOver(p, 1 - p.side); } } else p.held = Math.min(1, p.held + DT * 0.5f);
                } else {
                    int by = -1; for (int m = 0; m < poles.size(); m++) { Pole c = poles.get(m); if (c.captain() && c.side < 2 && dist(c, p) < 1.5f) by = by == -1 || by == c.side ? c.side : 2; }
                    if (by < 0 && near(p.x, p.y, 0.8f, 1) > 4) by = 1;
                    if (by >= 0 && by < 2) { p.held += DT * 1.1f; if (p.held >= 1) { p.side = by; tell(by == 0 ? TOOK : LOSTTIN, p.x, p.y, 0); around(p, 8); } } else p.held = Math.max(0, p.held - DT);
                }
            } else if (p.kind == Pole.NEST) {
                if (free < FULL) p.make += DT * rustHand * thick / p.pace; if (p.make >= 1) { p.make = 0; if (p.count < p.hold()) { float a = seeds * 2.4f; grain(p.x + 0.3f * cos(a), p.y + 0.3f * sin(a), 1, p.id); } }
                if (foes > 0) { p.health -= DT * 0.0024f * soft * Math.min(30, foes); if (p.health <= 0) { p.gone = true; for (int i = 0; i < n; i++) if (home[i] == p.id) home[i] = -1; ground++; tell(NESTGONE, p.x, p.y, 0); } } else p.health = Math.min(1, p.health + DT * 0.04f);
                if (p.count >= Math.min(p.hold() - 2, p.wave * (0.5f + 0.5f * thick)) && !p.fixed) { int left = p.count - 3; for (int i = 0; i < n && left > 0; i++) if (home[i] == p.id && link[i] < 0) { home[i] = -1; left--; } }
            }
        }
        for (Pole p : poles) if (p.kind == Pole.NEST) spread(p);
    }
    private void give(Pole a, Pole b) { int best = -1; float bd = 1e9f; for (int i = 0; i < n; i++) if (home[i] == a.id && link[i] < 0) { float d = dist(x[i], y[i], b.x, b.y); if (d < bd) { bd = d; best = i; } } if (best >= 0) { home[best] = b.id; a.count--; b.count++; } }
    /** The stain under a nest. */
    private void spread(Pole p) {
        if (ticks % 6 != p.id % 6) return; float R = 1.1f + 0.7f * p.health * Math.min(1, time / 20 + 0.4f);
        int a0 = Math.max(0, (int) ((p.x - 2.2f) * CELL)), a1 = Math.min(cw - 1, (int) ((p.x + 2.2f) * CELL)), b0 = Math.max(0, (int) ((p.y - 2.2f) * CELL)), b1 = Math.min(ch - 1, (int) ((p.y + 2.2f) * CELL));
        for (int b = b0; b <= b1; b++) for (int a = a0; a <= a1; a++) { float d = dist((a + 0.5f) / CELL, (b + 0.5f) / CELL, p.x, p.y), want = in(1.25f - d / R, 0, 1.1f); int o = b * cw + a; if (stain[o] < want) stain[o] = Math.min(want, stain[o] + 0.02f); }
    }

    // ---- Pouring filings into a tin or a tack makes it stronger

    public static final int TINCOST = 26, TACKCOST = 10;
    /** The captain near enough to pour, or null. */
    public Pole pourer(Pole t) { if (t.side != 0 || t.grown > 0 || t.kind != Pole.TIN && t.kind != Pole.TACK) return null; Pole b = null; int most = t.kind == Pole.TIN ? TINCOST : TACKCOST; for (int i = 0; i < poles.size(); i++) { Pole p = poles.get(i); if (p.captain() && p.side == 0 && dist(p, t) < 2.4f && p.count >= most) { most = p.count; b = p; } } return b; }
    public boolean grow(Pole t) { Pole p = pourer(t); if (p == null) return false; spend(p, t.kind == Pole.TIN ? TINCOST : TACKCOST); t.grown = 1; t.health = 1; if (t.kind == Pole.TACK) t.reachMore = 0.9f; tell(GREW, t.x, t.y, t.kind); return true; }

    // ---- Tricks

    public static final float LEAP = 0.42f;
    public int cost(Pole p) { return p.who == Who.NAIL && perks.is(p, 1, 2) ? 7 : Who.COST[p.who]; }
    public boolean canTrick(Pole p) { return p.captain() && !p.gone && p.leap == 0 && p.stun == 0 && strength(p) >= cost(p) && (p.who != Who.NAIL || tacks); }
    private void spend(Pole p, int k) { for (int j = 0; j < k; j++) { int best = -1; float bd = 1e9f; for (int i = 0; i < n; i++) if (home[i] == p.id && link[i] < 0) { float d = dist(x[i], y[i], p.x, p.y); if (d < bd) { bd = d; best = i; } }
        if (best >= 0) { drop(best); p.count--; continue; }
        // Then those lent to the chains.
        for (int i = 0; i < n; i++) if (link[i] >= 0) { Link l = byId[link[i]]; if (l == null || l.a != p && l.b != p) continue; float d = dist(x[i], y[i], p.x, p.y); if (d < bd) { bd = d; best = i; } } if (best < 0) return; drop(best); } }
    /** Where a dart or a jump would lead. */
    public float[] aim(Pole p) {
        float R = p.who == Who.NEEDLE ? perks.is(p, 1, 1) ? 5.4f : 3.6f : perks.is(p, 1, 2) ? 4.8f : 3.2f, bx = 0, by = 0, best = -1;
        // Towards most of the other side; if there is none, the way they were going.
        for (int k = 0; k < 24; k++) { float a = k * 6.28319f / 24, tx = p.x + R * cos(a), ty = p.y + R * sin(a); if (tx < 0.9f || ty < 0.9f || tx > W - 0.9f || ty > h - 0.9f || wet(tx, ty)) continue; float v = near(tx, ty, 1.1f, 1 - p.side) + (p.who == Who.NEEDLE ? near(p.x + R * 0.5f * cos(a), p.y + R * 0.5f * sin(a), 0.9f, 1 - p.side) : 0) + 0.4f * (p.vx * cos(a) + p.vy * sin(a)) + 0.01f * -ty; if (v > best || bx == 0) { best = v; bx = tx; by = ty; } }
        return bx == 0 ? new float[]{p.x, p.y} : new float[]{bx, by};
    }
    public boolean trick(Pole p) {
        if (!canTrick(p)) { tell(NOTRICK, p.x, p.y, p.who); return false; }
        int foe = 1 - p.side;
        if (p.who == Who.NAIL) {
            for (Pole q : poles) if (q.kind == Pole.TACK && dist(q, p) < 0.5f) { tell(NOTRICK, p.x, p.y, p.who); return false; }
            int k = 0; Pole old = null; for (Pole q : poles) if (q.kind == Pole.TACK && q.side == p.side && !q.fixed) { k++; if (old == null) old = q; }
            if (k >= (perks.is(p, 1, 2) ? 6 : maxTacks) && old != null) { old.gone = true; tell(FELL, old.x, old.y, 2); }
            spend(p, cost(p)); Pole t = pole(Pole.TACK, 0, p.side, p.x, p.y); if (perks.is(p, 1, 1)) { t.grown = 1; t.reachMore = 0.6f; } tell(TACKED, p.x, p.y, p.side); return true;
        }
        spend(p, cost(p));
        if (p.who == Who.KEY) p.locked = perks.is(p, 1, 1) ? 10 : 6;
        else if (p.who == Who.SHOE) { p.trick = 1.7f; }
        else if (p.who == Who.NEEDLE || p.who == Who.SPRING) { float[] t = aim(p); p.lx0 = p.x; p.ly0 = p.y; p.lx = t[0]; p.ly = t[1]; p.leap = LEAP; p.stop(); }
        else if (p.who == Who.BELL) { p.trick = 0.6f; float loud = perks.is(p, 1, 1) ? 4.2f : 3.1f; for (int i = 0; i < n; i++) if (side[i] == foe) { float d = dist(x[i], y[i], p.x, p.y); if (d < loud) { float k = (loud + 0.2f - d) / Math.max(0.2f, d) * 0.8f; if (link[i] < 0) { x[i] = in(x[i] + (x[i] - p.x) * k, 0.3f, W - 0.3f); y[i] = in(y[i] + (y[i] - p.y) * k, 0.3f, h - 0.3f); } dizzy[i] = perks.is(p, 1, 2) ? 5 : 2.6f; } }
            for (Pole q : poles) if (q.side == foe && (q.captain() || q.kind == Pole.LUMP || q.kind == Pole.HOPPER || q.kind == Pole.MAGNET || q.roams) && dist(q, p) < loud) q.stun = 2.2f; }
        else if (p.who == Who.SCISSORS) { p.trick = 0.5f; for (int i = links.size() - 1; i >= 0; i--) { Link l = links.get(i); if (l.side == foe && !l.locked()) { float s = in(along(l, p.x, p.y), 0, 1); if (dist(p.x, p.y, l.a.x + (l.b.x - l.a.x) * s, l.a.y + (l.b.y - l.a.y) * s) < (perks.is(p, 1, 1) ? 4 : 2.6f)) { tell(SNAP, (l.a.x + l.b.x) / 2, (l.a.y + l.b.y) / 2, l.side); snap(l); } } }
            hurt(p, perks.is(p, 1, 2) ? 2.0f : 1.5f, perks.is(p, 1, 2) ? 1.1f : 0.6f); }
        else if (p.who == Who.LOCK) p.trick = perks.is(p, 1, 1) ? 10 : 6;
        tell(TRICK, p.x, p.y, p.who + p.side * 100);
        return true;
    }
    private void hurt(Pole p, float r, float much) { for (int k = 0; k < poles.size(); k++) { Pole q = poles.get(k); if (q.side == 1 - p.side && (q.kind == Pole.LUMP || q.kind == Pole.NEST || q.kind == Pole.HOPPER || q.kind == Pole.MAGNET) && dist(p, q) < r + 0.4f) q.health -= much * 0.4f; } for (int i = 0; i < n; i++) if (side[i] == 1 - p.side && dist(x[i], y[i], p.x, p.y) < r) life[i] -= much; }
    private void land(Pole p) {
        if (p.who == Who.SPRING) { float big = perks.is(p, 1, 1) ? 1.5f : 1; hurt(p, 1.25f * big, 0.8f); for (int i = 0; i < n; i++) if (side[i] == 1 - p.side && dist(x[i], y[i], p.x, p.y) < 1.6f * big) dizzy[i] = 1.2f; }
        else for (int i = 0; i < n; i++) if (side[i] == 1 - p.side) { float dx = p.lx - p.lx0, dy = p.ly - p.ly0, q = dx * dx + dy * dy, s = q < 0.01f ? 0 : in(((x[i] - p.lx0) * dx + (y[i] - p.ly0) * dy) / q, 0, 1); if (dist(x[i], y[i], p.lx0 + dx * s, p.ly0 + dy * s) < (perks.is(p, 1, 2) ? 0.9f : 0.45f)) life[i] -= 1.1f; }
        for (int i = links.size() - 1; i >= 0; i--) { Link l = links.get(i); if (l.side != p.side && !l.locked() && p.who == Who.NEEDLE && cross(p.lx0, p.ly0, p.lx, p.ly, l.a.x, l.a.y, l.b.x, l.b.y)) { tell(SNAP, (l.a.x + l.b.x) / 2, (l.a.y + l.b.y) / 2, l.side); snap(l); } }
        // Those around him come along.
        for (int i = 0; i < n; i++) if (home[i] == p.id && dist(x[i], y[i], p.x, p.y) > 1.6f) { float a = seed[i] * 2.4f; x[i] = p.x + 0.8f * cos(a); y[i] = p.y + 0.8f * sin(a); ox[i] = x[i]; oy[i] = y[i]; }
        tell(TRICK, p.x, p.y, p.who + 50 + p.side * 100);
    }
    /** The horseshoe's pull on rust, called while it lasts. */
    void drag(Pole p) { for (int i = 0; i < n; i++) if (side[i] == 1 - p.side && link[i] < 0) { float dx = p.x - x[i], dy = p.y - y[i], d = (float) Math.sqrt(dx * dx + dy * dy); if (d < (perks.is(p, 1, 1) ? 4.6f : 3.4f) && d > 0.9f) { x[i] += dx / d * 2.6f * DT; y[i] += dy / d * 2.6f * DT; dizzy[i] = Math.max(dizzy[i], perks.is(p, 1, 2) ? 1.4f : 0.15f); } } }
}
