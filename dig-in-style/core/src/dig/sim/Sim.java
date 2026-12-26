package dig.sim;

import java.util.Arrays;

/**
 * The inside of a bottle: a grid of grains. Everything is decided here, a step at a time and always the same way for the same digging,
 * so a robot can prove a bottle and a rub can be taken back.
 *
 * Packed sand holds: small tunnels stay open, a wide roof crumbles into an arch, and a piece cut off from the rest drops. Loose sand
 * always runs. Water runs down, and finds its level in bends. Row 0 is the top as drawn; `down` turns round with the bottle.
 */
public final class Sim {
    public static final int W = 144, H = 272, N = W * H;
    public static final byte AIR = 0, WALL = 1, PACK = 2, LOOSE = 3, WATER = 4, SLAB = 5, BALL = 6, ICE = 7, EMBER = 8, POT = 9, STEAM = 10, FOX = 11, MOSS = 12, GATE = 13, LAVA = 14, GLASS = 15;
    /** Colours of water. MIX is the orange that red and yellow make together. */
    public static final byte BLUE = 0, RED = 1, YELLOW = 2, MIX = 3, GREEN = 4, PURPLE = 5;
    /** What two of the first three make, and what the others are made of. */
    static byte blend(int a, int b) { return a + b == 3 ? MIX : a + b == 2 ? GREEN : PURPLE; }
    static boolean part(byte of, byte h) { return of > YELLOW && h <= YELLOW && h != (of == MIX ? BLUE : of == GREEN ? RED : YELLOW); }
    /** Half the widest roof that holds. */
    static final int ARCH = 26;

    public final byte[] mat = new byte[N], hue = new byte[N], wet = new byte[N];
    /** Where in the picture each grain of sand was poured, so that it takes its colour along. */
    public final short[] from = new short[N];
    /** How long a drop has not fallen; how long steam has been stuck. */
    private final byte[] rest = new byte[N];
    private final byte[] way = new byte[N];
    public int down = 1, tick, dug;
    /** Steps since anything last ran or fell. */
    public int still;
    private int odd = 12345;
    private boolean cut;

    public static final class Ball {
        public int x, y, r;
        public boolean cork;
        /** Rolled so far, in cells. */
        public float turn;
        public int speed, way = 1, wait;
        /** How hard it struck in the last step, for the sound. */
        public int knock;
        int[] dx, dy;
    }

    public static final class Plant {
        /** Middle of the bowl's rim, and which way is up for it (1: the bottle as it first stands). */
        public int x, y, up = 1, need, had;
        public byte hue;
        public boolean full() { return had >= need; }
        public float share() { return Math.min(1, had / (float) need); }
    }

    public static final class Fox {
        public int x, y, wet;
        public boolean awake() { return wet > SOAK; }
    }
    public static final int SOAK = 10;

    /** Dry moss drinks any water it touches until it has had enough; then it is green, and water runs past it. */
    public static final class Moss {
        public int[] cells;
        public int need, had;
        public boolean full() { return had >= need; }
    }
    /** A bar that is gone once its plant blooms. */
    public static final class Gate {
        public float x0, y0, x1, y1, r;
        public int plant;
        public boolean open;
        int[] cells;
    }

    public Ball[] balls = new Ball[0];
    public Plant[] plants = new Plant[0];
    public Fox[] foxes = new Fox[0];
    public Moss[] mosses = new Moss[0];
    public Gate[] gates = new Gate[0];
    /** A plant with molten glass in its bowl. */
    public boolean burnt;
    /** The bottle is won: whatever still runs wakes nobody. */
    public boolean safe;
    /** For sounds: what happened since the game last looked. */
    public int fell, ran, hissed, drunk, crumbled, melted, soaked, opened, set;

    // ---- Shapes the level is made of ----------------------------------------------------------------------------------------------

    public static final int BOWL = 9, DEEP = 7;

    /** Pots are bowls: walls and a floor. */
    public void setPlant(Plant p) {
        for (int j = -14; j <= DEEP + 2; j++) for (int i = -BOWL - 1; i <= BOWL + 1; i++) {
            int x = p.x + i, y = p.y + j * p.up;
            if (!in(x, y) || mat[y * W + x] == WALL) continue;
            int a = Math.abs(i);
            byte m = -1;
            if (j < 0) { if (a <= 8 - Math.max(0, -j - 9)) m = AIR; }
            else if (j < DEEP) m = a > BOWL - 1 - j / 3 && a <= BOWL + 1 - j / 3 ? POT : a <= BOWL - 1 - j / 3 ? AIR : -1;
            else if (a <= BOWL - 2) m = POT;
            if (m >= 0) mat[y * W + x] = m;
        }
    }

    public static final int[] FOX_TOP = {4, 6, 7, 8, 9, 9, 10, 10, 10, 10, 10, 9, 9, 9, 8, 8, 7, 6, 5, 4};
    public void setFox(Fox f) {
        for (int j = -16; j <= 0; j++) for (int i = -15; i <= 15; i++) {
            float e = i * i / 225f + j * j / 256f;
            int k = (f.y + j) * W + f.x + i;
            if (e <= 1 && mat[k] != WALL) mat[k] = AIR;
        }
        for (int i = 0; i < 20; i++) for (int j = 0; j < FOX_TOP[i]; j++) mat[(f.y - j) * W + f.x - 10 + i] = FOX;
    }

    public void setBall(Ball b) {
        int n = 0;
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 1) { b.dx = new int[n]; b.dy = new int[n]; n = 0; }
            for (int j = -b.r; j <= b.r; j++) for (int i = -b.r; i <= b.r; i++)
                if (i * i + j * j <= (b.r + 0.3f) * (b.r + 0.3f)) { if (pass == 1) { b.dx[n] = i; b.dy[n] = j; } n++; }
        }
        stamp(b, BALL);
    }
    private void stamp(Ball b, byte m) { for (int i = 0; i < b.dx.length; i++) mat[(b.y + b.dy[i]) * W + b.x + b.dx[i]] = m; }

    private static boolean in(int x, int y) { return x > 0 && y > 0 && x < W - 1 && y < H - 1; }
    private int roll() { odd = odd * 1103515245 + 12345; return odd >>> 16; }

    // ---- The finger -----------------------------------------------------------------------------------------------------------------

    /** Rubs from one point to another; a thinner groove costs as much as a finger's. Returns the grains taken; hard: 1 if it scraped stone, clay or coal. */
    public int rub(float x0, float y0, float x1, float y1, float r, int[] hard) { return rub(x0, y0, x1, y1, r, FINGER, hard); }

    /** What a tool takes: all sand; only loose sand, which then counts for nothing; only water. */
    public static final int FINGER = 0, BRUSH = 1, SPONGE = 2;

    public int rub(float x0, float y0, float x1, float y1, float r, int what, int[] hard) {
        int got = 0;
        float dx = x1 - x0, dy = y1 - y0, len = dx * dx + dy * dy;
        int ax = (int) Math.floor(Math.min(x0, x1) - r), bx = (int) Math.ceil(Math.max(x0, x1) + r);
        int ay = (int) Math.floor(Math.min(y0, y1) - r), by = (int) Math.ceil(Math.max(y0, y1) + r);
        for (int y = Math.max(1, ay); y <= Math.min(H - 2, by); y++) for (int x = Math.max(1, ax); x <= Math.min(W - 2, bx); x++) {
            float t = len == 0 ? 0 : ((x - x0) * dx + (y - y0) * dy) / len;
            t = t < 0 ? 0 : t > 1 ? 1 : t;
            float ex = x0 + t * dx - x, ey = y0 + t * dy - y;
            if (ex * ex + ey * ey > r * r) continue;
            int i = y * W + x;
            byte m = mat[i];
            if (what == SPONGE) { if (m == WATER || m == STEAM) { mat[i] = AIR; got++; } continue; }
            if (what == BRUSH && m != LOOSE) continue;
            if (m == PACK || m == LOOSE) { mat[i] = AIR; got++; }
            else if (m == ICE) { mat[i] = WATER; rest[i] = 0; melted++; still = 0; cut = true; }
            else if ((m == SLAB || m == POT || m == EMBER || m == BALL || m == MOSS || m == GATE || m == GLASS) && hard != null) hard[0] = 1;
        }
        if (got > 0) { if (what == FINGER) dug += r < 6 ? Math.round(got * 6 / r) : got; cut = true; still = 0; }
        return got;
    }

    public void turnOver() { down = -down; still = 0; cut = true; Arrays.fill(rest, (byte) 0); }

    public int water() {
        int n = 0;
        for (int i = 0; i < N; i++) if (mat[i] == WATER || mat[i] == ICE || mat[i] == STEAM) n++;
        return n;
    }
    public boolean bloomed() {
        for (Plant p : plants) if (!p.full()) return false;
        return true;
    }
    public boolean woken() {
        for (Fox f : foxes) if (f.awake()) return true;
        return burnt;
    }

    // ---- A step ------------------------------------------------------------------------------------------------------------------------

    /**
     * Whether too little water is left that could still get to the plants: it must have the right colour and lie higher than their bowls,
     * unless coal can lift it or the bottle can be turned.
     */
    public boolean dry(boolean turns) {
        // Coal lifts only water that lies no lower than the coal itself; molten glass can come to the water.
        boolean lava = false;
        int coal = -1;
        for (int i = 0; i < N; i++) { if (mat[i] == LAVA) lava = true; else if (mat[i] == EMBER) coal = down < 0 && coal >= 0 ? coal : i / W; }
        for (Plant p : plants) {
            if (p.full()) continue;
            int need = 0, have = 0, one = 0, two = 0, under = 0, beneath = 0, low = p.y + DEEP * p.up;
            // The thirsty plants of its colour that stand as high or higher take from the same water.
            for (Plant q : plants) if (q.hue == p.hue && !q.full() && (q.y - p.y) * down <= 0) need += q.need - q.had;
            for (int i = 0; i < N; i++) {
                byte m = mat[i];
                if (m != WATER && m != ICE && m != STEAM) continue;
                if (hue[i] != p.hue && !part(p.hue, hue[i])) continue;
                if (lava || turns || coal >= 0 && (i / W - coal) * down <= 1 || m == STEAM || (i / W - low) * down <= 0) { if (hue[i] == p.hue) have++; else if (hue[i] == (p.hue == MIX ? RED : BLUE)) one++; else two++; }
                else if (hue[i] != p.hue) { if (hue[i] == (p.hue == MIX ? RED : BLUE)) under++; else beneath++; }
            }
            // Two colours make a third in equal parts, and the one that falls lifts the one that lies below.
            int high = one;
            one += Math.min(under, two); two += Math.min(beneath, high);
            have += 2 * Math.min(one, two);
            if (have < need) return true;
        }
        return false;
    }

    /** Water of another colour that lies in a plant's bowl. The two that make its own are welcome. */
    public int wrong(Plant p) {
        int n = 0;
        for (int j = 0; j < DEEP; j++) for (int i = -BOWL + 1; i < BOWL; i++) {
            int k = (p.y + j * p.up) * W + p.x + i;
            if (k >= 0 && k < N && mat[k] == WATER && hue[k] != p.hue && !part(p.hue, hue[k])) n++;
        }
        return n;
    }

    /** A row of the finished picture closes again: sand where there was air, water or loose sand. */
    public void close(int y, int top) {
        if (y < top || y < 7 || y > H - 7) return;
        for (int i = y * W; i < y * W + W; i++) {
            byte m = mat[i];
            if (m == WALL || m == POT || m == SLAB || m == EMBER || m == BALL || m == FOX || m == MOSS) continue;
            mat[i] = PACK; from[i] = (short) i; wet[i] = 0;
        }
    }

    /** All water already lies still. */
    public void calm() { Arrays.fill(rest, (byte) 50); }

    /** Rows that hold anything that can run, with room for the steps until they are looked at again. */
    private final boolean[] live = new boolean[H];
    private void rows() {
        Arrays.fill(live, false);
        for (int y = 1; y < H - 1; y++) for (int i = y * W + 1; i < y * W + W - 1; i++) {
            byte m = mat[i];
            if (m != WATER && m != LOOSE && m != LAVA) continue;
            for (int k = Math.max(1, y - 9); k <= Math.min(H - 2, y + 9); k++) live[k] = true;
            break;
        }
    }

    public void step() {
        tick++;
        if (cut || tick % 8 == 0) rows();
        still++;
        grains();
        if (steamy) steam();
        lava();
        for (Ball b : balls) roll(b);
        level();
        drink();
        moss();
        if (cut || tick % 8 == 0) { islands(); cut = false; }
        if (tick % 3 == 0) arches();
        if (tick % 4 == 0) touch();
    }

    private void swap(int a, int b) {
        byte m = mat[a], h = hue[a], r = rest[a], v = way[a];
        short f = from[a];
        mat[a] = mat[b]; hue[a] = hue[b]; rest[a] = rest[b]; way[a] = way[b]; from[a] = from[b];
        mat[b] = m; hue[b] = h; rest[b] = r; way[b] = v; from[b] = f;
    }

    private void grains() {
        int g = down * W;
        for (int row = 1; row < H - 1; row++) {
            int y = down > 0 ? H - 1 - row : row, base = y * W;
            if (!live[y]) continue;
            boolean flip = (tick + row & 1) == 0;
            for (int c = 1; c < W - 1; c++) {
                int i = base + (flip ? c : W - 1 - c);
                byte m = mat[i];
                if (m == LOOSE) {
                    byte b = mat[i + g];
                    if (b == AIR || b == STEAM || b == WATER && (roll() & 1) == 0) { swap(i, i + g); fell++; still = 0; continue; }
                    if (b == WATER || (roll() & 3) == 0) continue;
                    int s = (roll() & 1) == 0 ? 1 : -1;
                    for (int k = 0; k < 2; k++, s = -s) {
                        byte a = mat[i + s], d = mat[i + s + g];
                        if ((a == AIR || a == WATER || a == STEAM) && (d == AIR || d == WATER || d == STEAM)) { swap(i, i + s + g); fell++; still = 0; break; }
                    }
                } else if (m == WATER) {
                    byte b = mat[i + g];
                    if (b == AIR || b == STEAM) { rest[i] = 0; swap(i, i + g); ran++; still = 0; continue; }
                    int s = way[i] == 0 ? (roll() & 1) == 0 ? 1 : -1 : way[i];
                    boolean gone = false;
                    for (int k = 0; k < 2 && !gone; k++, s = -s) {
                        if (open(i + s) && open(i + s + g)) { way[i] = (byte) s; swap(i, i + s + g); ran++; still = 0; gone = true; }
                    }
                    if (gone) continue;
                    if (rest[i] < 100) rest[i]++;
                    // Along the floor to the nearest edge it can fall from.
                    int best = 99, to = 0;
                    for (int k = 0; k < 2; k++, s = -s) {
                        for (int d = 1; d < 44 && d < best; d++) {
                            if (!open(i + s * d)) break;
                            if (open(i + s * d + g)) { best = d; to = s; break; }
                        }
                    }
                    if (to != 0) { way[i] = (byte) to; swap(i, i + to * Math.min(best, 3)); still = 0; if (!flip == to > 0) continue; c += Math.min(best, 3); }
                }
            }
        }
    }
    /** A drop that is falling, not resting. */
    public boolean loose(int i) { return rest[i] < 3; }
    private boolean open(int i) { return mat[i] == AIR || mat[i] == STEAM; }

    private boolean steamy;
    private void steam() {
        int g = down * W;
        steamy = false;
        for (int row = 1; row < H - 1; row++) {
            int y = down > 0 ? row : H - 1 - row, base = y * W;
            for (int c = 1; c < W - 1; c++) {
                int i = base + ((tick & 1) == 0 ? c : W - 1 - c);
                if (mat[i] != STEAM) continue;
                steamy = true;
                still = 0;
                if ((roll() & 3) == 0) continue;
                int s = (roll() & 1) == 0 ? 1 : -1;
                if (mat[i - g] == AIR) { swap(i, i - g); continue; }
                if (mat[i - g] == WATER) { swap(i, i - g); continue; }
                if (mat[i + s] == AIR && mat[i + s - g] == AIR) { swap(i, i + s - g); continue; }
                if (mat[i - s] == AIR && mat[i - s - g] == AIR) { swap(i, i - s - g); continue; }
                // Against a cold ceiling it turns back into drops.
                if (++rest[i] > 110) { mat[i] = WATER; rest[i] = 0; way[i] = 0; continue; }
                if (way[i] == 0) way[i] = (byte) s;
                if (mat[i + way[i]] == AIR) swap(i, i + way[i]); else way[i] = (byte) -way[i];
            }
        }
    }

    // ---- Water finds its level ------------------------------------------------------------------------------------------------------------

    private final int[] queue = new int[N], seen = new int[N];
    private int mark;
    /** How high the pool stands that a resting drop belongs to. */
    private final short[] crest = new short[N];

    private void level() {
        mark++;
        if (mark == 1) Arrays.fill(seen, 0);
        int g = down * W;
        for (int row = 1; row < H - 1; row++) {
            int y = down > 0 ? row : H - 1 - row;
            if (!live[y]) continue;
            for (int i = y * W + 1; i < y * W + W - 1; i++) {
                if (mat[i] != WATER || rest[i] < 3 || seen[i] == mark) continue;
                // The highest drop of a pool that has not been looked at: gather the pool.
                int a = 0, b = 0, holes = 0;
                queue[b++] = i;
                seen[i] = mark;
                int top = height(i), low = top;
                while (a < b) {
                    int q = queue[a++];
                    for (int k = 0; k < 4; k++) {
                        int n = q + (k == 0 ? -1 : k == 1 ? 1 : k == 2 ? -W : W);
                        if (seen[n] == mark) continue;
                        if (mat[n] == WATER && rest[n] >= 3) { seen[n] = mark; queue[b++] = n; }
                        else if (mat[n] == AIR && n != q + g && height(n) < top - 1) { seen[n] = mark; queue[N - ++holes] = n; }
                    }
                }
                for (int m = 0; m < b; m++) crest[queue[m]] = (short) top;
                if (holes == 0) continue;
                // The top of the pool fills the lowest gaps first, a few drops at a time.
                int moves = Math.min(holes, 3 + b / 40), m = 0;
                for (int go = 0; go < moves; go++) {
                    int best = -1, lowest = 9999;
                    for (int k = 1; k <= holes; k++) { int n = queue[N - k]; if (n >= 0 && height(n) < lowest) { lowest = height(n); best = k; } }
                    while (m < b && (height(queue[m]) < top - 1 || !clear(queue[m], g))) m++;
                    int t = m < b ? queue[m] : -1;
                    if (best < 0 || t < 0 || height(t) - 1 <= lowest) break;
                    m++;
                    int n = queue[N - best];
                    queue[N - best] = -1;
                    swap(t, n);
                    live[n / W] = true;
                    rest[n] = 3;
                    way[n] = 0;
                    still = 0;
                    ran++;
                }
            }
        }
    }
    private boolean clear(int t, int g) { return mat[t] == WATER && mat[t - g] != WATER; }
    private int height(int i) { int y = i / W; return down > 0 ? H - y : y; }

    // ---- Drinking, soaking, boiling ----------------------------------------------------------------------------------------------------------

    /** Its own water pushes water of another colour out of a plant's bowl, a drop at a time. */
    private void change(Plant p) {
        int in = -1, out = -1;
        for (int j = DEEP - 1; j >= 0 && in < 0; j--) for (int i = -BOWL + 1; i < BOWL; i++) {
            int k = (p.y + j * p.up) * W + p.x + i;
            if (k >= 0 && k < N && mat[k] == WATER && hue[k] != p.hue && !part(p.hue, hue[k])) { in = k; break; }
        }
        if (in < 0) return;
        for (int j = -1; j >= -14 && out < 0; j--) for (int i = -BOWL - 3; i <= BOWL + 3; i++) {
            int k = (p.y + j * p.up) * W + p.x + i;
            if (k >= 0 && k < N && mat[k] == WATER && (hue[k] == p.hue || part(p.hue, hue[k]))) { out = k; break; }
        }
        if (out < 0) return;
        byte h = hue[in]; hue[in] = hue[out]; hue[out] = h;
        still = 0;
    }

    private int[] line = new int[N], met = new int[N];
    private int round;

    /** Where orange, green or purple is wanted, the two waters it is made of that are joined to the bowl by water find each other: the nearest comes first. */
    private void stir(Plant p) {
        if ((tick & 7) != 0) return;
        int n = 0, spare = 0, swaps = 12;
        round++;
        for (int j = DEEP - 1; j >= 0; j--) for (int i = -BOWL + 1; i < BOWL; i++) {
            int k = (p.y + j * p.up) * W + p.x + i;
            if (k > W && k < N - W && mat[k] == WATER && part(p.hue, hue[k])) { line[n++] = k; met[k] = round; }
        }
        int bowl = n;
        for (int at = 0; at < n && n < 3000 && spare < bowl && swaps > 0; at++) {
            int c = line[at];
            for (int k = 0; k < 4; k++) {
                int q = c + (k == 0 ? -1 : k == 1 ? 1 : k == 2 ? -W : W);
                if (met[q] == round || mat[q] != WATER) continue;
                met[q] = round;
                line[n++] = q;
                if (spare >= bowl || swaps <= 0) continue;
                int in = line[spare];
                if (hue[q] == p.hue) { hue[q] = hue[in]; hue[in] = p.hue; }
                else if (hue[q] != hue[in] && part(p.hue, hue[q])) hue[q] = hue[in] = p.hue;
                else continue;
                spare++; swaps--; still = 0;
            }
        }
    }

    private void drink() {
        for (Plant p : plants) {
            if (p.full()) continue;
            int sips = 2;
            if (p.hue > YELLOW) stir(p);
            change(p); change(p);
            for (int j = DEEP + 1; j >= -14 && sips > 0; j--) for (int i = -BOWL - 3; i <= BOWL + 3 && sips > 0; i++) {
                int k = (p.y + j * p.up) * W + p.x + i;
                if (k < W || k >= N - W || p.x + i < 1 || p.x + i > W - 2) continue;
                byte m = mat[k];
                // Water has to lie in the bowl; steam is drunk by the leaves, wherever it drifts by.
                if ((m == WATER && j >= 0 && j < DEEP && i > -BOWL && i < BOWL && mat[k] != POT || m == STEAM) && hue[k] == p.hue) { mat[k] = AIR; p.had++; drunk++; sips--; still = 0; if (p.full()) break; }
            }
        }
    }

    private void touch() {
        for (int i = W; i < N - W; i++) {
            byte m = mat[i];
            if (m == EMBER) {
                for (int k = 0; k < 4; k++) {
                    int n = i + (k == 0 ? -1 : k == 1 ? 1 : k == 2 ? -W : W);
                    if (mat[n] == WATER) { mat[n] = STEAM; rest[n] = 0; way[n] = 0; steamy = true; hissed++; still = 0; }
                    else if (mat[n] == ICE && (roll() & 15) == 0) { mat[n] = WATER; melted++; still = 0; }
                }
            } else if (m == ICE) {
                // Warmth reaches a little further than the coal itself.
                if ((roll() & 63) == 0 && near(i, EMBER, 5)) { mat[i] = WATER; rest[i] = 0; melted++; still = 0; }
            } else if (m == WATER) {
                byte h = hue[i];
                for (int k = 0; k < 2; k++) {
                    int n = i + (k == 0 ? 1 : W);
                    if (mat[n] == WATER && hue[n] != h && h <= YELLOW && hue[n] <= YELLOW) { hue[n] = hue[i] = blend(h, hue[n]); break; }
                    // Colours spread into each other slowly.
                    if (mat[n] == WATER && hue[n] != h && (roll() & 1) == 0) { hue[i] = hue[n]; hue[n] = h; break; }
                }
                for (int k = 0; k < 4; k++) {
                    int n = i + (k == 0 ? -1 : k == 1 ? 1 : k == 2 ? -W : W);
                    if (mat[n] == PACK || mat[n] == LOOSE) wet[n] = 120;
                }
            }
            if (wet[i] > 0 && (tick & 31) == 0) wet[i]--;
        }
        for (Fox f : foxes) {
            if (safe) { for (int i = -14; i <= 14; i++) for (int j = 0; j < 24; j++) { int k = (f.y - j) * W + f.x + i; if (k > W && f.x + i > 0 && f.x + i < W && mat[k] == WATER) mat[k] = AIR; } continue; }
            if (f.awake()) continue;
            for (int i = -11; i <= 11; i++) for (int j = 0; j < 12; j++) {
                int k = (f.y - j) * W + f.x + i;
                if (mat[k] == WATER) f.wet++;
            }
        }
    }
    private boolean near(int i, byte m, int r) {
        int x = i % W, y = i / W;
        for (int k = 1; k <= r; k++) {
            if (x + k < W && mat[i + k] == m || x - k >= 0 && mat[i - k] == m) return true;
            if (y + k < H && mat[i + k * W] == m || y - k >= 0 && mat[i - k * W] == m) return true;
        }
        return false;
    }

    /** Molten glass creeps down and spreads; where water meets it, the water boils and the glass sets. */
    private boolean molten = true;
    private void lava() {
        if (!molten || tick % 3 != 0) return;
        molten = false;
        int g = down * W;
        for (int row = 1; row < H - 1; row++) {
            int y = down > 0 ? H - 1 - row : row, base = y * W;
            boolean flip = (tick / 3 + row & 1) == 0;
            for (int c = 1; c < W - 1; c++) {
                int i = base + (flip ? c : W - 1 - c);
                if (mat[i] != LAVA) continue;
                molten = true;
                boolean hard = false;
                for (int k = 0; k < 4; k++) {
                    int n = i + (k == 0 ? -1 : k == 1 ? 1 : k == 2 ? -W : W);
                    if (mat[n] == WATER) { mat[n] = STEAM; rest[n] = 0; way[n] = 0; steamy = true; hissed++; hard = true; }
                    else if (mat[n] == ICE) { mat[n] = WATER; rest[n] = 0; melted++; still = 0; }
                }
                if (hard) { mat[i] = GLASS; set++; still = 0; cut = true; continue; }
                if (open(i + g)) { swap(i, i + g); still = 0; continue; }
                // What lies still sets through and through, from its skin inwards.
                if ((mat[i - 1] == GLASS || mat[i + 1] == GLASS || mat[i - W] == GLASS || mat[i + W] == GLASS) && (roll() & 7) == 0) { mat[i] = GLASS; set++; still = 0; continue; }
                int s = way[i] == 0 ? (roll() & 1) == 0 ? 1 : -1 : way[i], best = 99, to = 0;
                for (int k = 0; k < 2; k++, s = -s) for (int d = 1; d < 40 && d < best; d++) {
                    if (!open(i + s * d)) break;
                    if (open(i + s * d + g)) { best = d; to = s; break; }
                }
                if (to != 0) { way[i] = (byte) to; swap(i, i + to); still = 0; if (!flip != to > 0) c++; }
            }
        }
        for (Plant p : plants) {
            int n = 0;
            for (int j = 0; j < DEEP; j++) for (int i = -BOWL + 1; i < BOWL; i++) if (mat[(p.y + j * p.up) * W + p.x + i] == LAVA) n++;
            if (n > 5 && !p.full()) burnt = true;
        }
        if (!safe) for (Fox f : foxes) for (int i = -11; i <= 11; i++) for (int j = 0; j < 12; j++) if (mat[(f.y - j) * W + f.x + i] == LAVA) f.wet += SOAK;
    }

    private void moss() {
        for (Moss m : mosses) {
            if (m.full()) continue;
            int sips = 10;
            for (int k = 0, n = m.cells.length, at = n == 0 ? 0 : (roll() & 0xffff) % n; k < n && sips > 0; k++) {
                int i = m.cells[(at + k) % n];
                for (int q = 0; q < 4 && sips > 0; q++) {
                    int o = i + (q == 0 ? -1 : q == 1 ? 1 : q == 2 ? -W : W);
                    if (mat[o] == WATER) { mat[o] = AIR; m.had++; soaked++; sips--; still = 0; if (m.full()) sips = 0; }
                }
            }
        }
        for (Gate q : gates) if (!q.open && plants[q.plant].full()) {
            q.open = true;
            opened++;
            for (int i : q.cells) if (mat[i] == GATE) mat[i] = AIR;
            cut = true;
            still = 0;
        }
    }

    // ---- What holds the sand up -------------------------------------------------------------------------------------------------------------------

    private void islands() {
        mark++;
        int a = 0, b = 0;
        for (int i = W; i < N - W; i++) {
            if (mat[i] != PACK) continue;
            if (firm(mat[i - 1]) || firm(mat[i + 1]) || firm(mat[i - W]) || firm(mat[i + W])) { seen[i] = mark; queue[b++] = i; }
        }
        while (a < b) {
            int q = queue[a++];
            for (int k = 0; k < 4; k++) {
                int n = q + (k == 0 ? -1 : k == 1 ? 1 : k == 2 ? -W : W);
                if (mat[n] == PACK && seen[n] != mark) { seen[n] = mark; queue[b++] = n; }
            }
        }
        for (int i = W; i < N - W; i++) if (mat[i] == PACK && seen[i] != mark) { mat[i] = LOOSE; crumbled++; still = 0; }
        if (set == 0) return;
        // Set glass that hangs on nothing is soft again. On a molten pool that lies on something it floats.
        mark++;
        a = b = 0;
        int g = down * W;
        for (int i = W; i < N - W; i++) {
            if (mat[i] != GLASS) continue;
            for (int k = 0; k < 4; k++) {
                byte m = mat[i + (k == 0 ? -1 : k == 1 ? 1 : k == 2 ? -W : W)];
                if (m == PACK || m != GLASS && firm(m)) { seen[i] = mark; queue[b++] = i; break; }
            }
            if (seen[i] == mark || mat[i + g] != LAVA) continue;
            int n = i + g;
            while (mat[n] == LAVA || mat[n] == GLASS) n += g;
            if (mat[n] == PACK || firm(mat[n])) { seen[i] = mark; queue[b++] = i; }
        }
        while (a < b) {
            int q = queue[a++];
            for (int k = 0; k < 4; k++) {
                int n = q + (k == 0 ? -1 : k == 1 ? 1 : k == 2 ? -W : W);
                if (mat[n] == GLASS && seen[n] != mark) { seen[n] = mark; queue[b++] = n; }
            }
        }
        for (int i = W; i < N - W; i++) if (mat[i] == GLASS && seen[i] != mark) { mat[i] = LAVA; molten = true; still = 0; }
    }
    private static boolean firm(byte m) { return m == WALL || m == SLAB || m == POT || m == EMBER || m == FOX || m == ICE || m == MOSS || m == GATE || m == GLASS; }

    private void arches() {
        int g = down * W;
        for (int y = 2; y < H - 2; y++) {
            int run = 0, base = y * W;
            for (int x = 1; x < W; x++) {
                boolean hole = mat[base + x + g] == AIR || mat[base + x + g] == STEAM;
                if (hole) { run++; continue; }
                if (run > ARCH * 2) for (int k = x - run + 2 + (roll() & 3), e = x - 2 - (roll() & 3); k < e; k++) {
                    int i = base + k;
                    if (mat[i] == PACK && (roll() & 7) < 3) { mat[i] = LOOSE; live[y] = true; crumbled++; still = 0; }
                }
                run = 0;
            }
        }
    }

    // ---- Stones and corks ----------------------------------------------------------------------------------------------------------------------------

    private boolean fits(Ball b, int mx, int my) {
        for (int i = 0; i < b.dx.length; i++) {
            int dx = b.dx[i] + mx, dy = b.dy[i] + my;
            if (dx * dx + dy * dy <= (b.r + 0.3f) * (b.r + 0.3f)) continue;
            byte m = mat[(b.y + dy) * W + b.x + dx];
            if (m != AIR && m != WATER && m != STEAM) return false;
        }
        return true;
    }

    /** A stone held up only by thin lips at its sides breaks them, so small stones fit through a finger's tunnel and large ones plug it. */
    private boolean grind(Ball b, int my) {
        for (int pass = 0; pass < 2; pass++) {
            int n = 0;
            for (int i = 0; i < b.dx.length; i++) {
                int dx = b.dx[i], dy = b.dy[i] + my;
                if (dx * dx + dy * dy <= (b.r + 0.3f) * (b.r + 0.3f)) continue;
                int k = (b.y + dy) * W + b.x + dx;
                if (mat[k] == AIR || mat[k] == WATER || mat[k] == STEAM) continue;
                // The middle rests on solid ground, unless that is only a crust.
                int deep = k + my * 5 * W;
                boolean crust = deep > 0 && deep < N && (mat[deep] == AIR || mat[deep] == WATER);
                if (mat[k] != PACK || Math.abs(dx) < b.r * 0.7f && !crust || ++n > (b.r <= 8 ? 10 : 4)) return false;
                if (pass == 1) mat[k] = AIR;
            }
        }
        return true;
    }

    private final byte[] pushed = new byte[2000], pushedHue = new byte[2000];

    private void move(Ball b, int mx, int my) {
        int n = 0;
        for (int i = 0; i < b.dx.length; i++) {
            int k = (b.y + b.dy[i] + my) * W + b.x + b.dx[i] + mx;
            if (mat[k] == WATER || mat[k] == STEAM) { pushed[n] = mat[k]; pushedHue[n++] = hue[k]; }
        }
        stamp(b, AIR);
        int ox = b.x, oy = b.y;
        b.x += mx;
        b.y += my;
        stamp(b, BALL);
        for (int i = 0; i < b.dx.length && n > 0; i++) {
            int k = (oy + b.dy[i]) * W + ox + b.dx[i];
            if (mat[k] != AIR) continue;
            mat[k] = pushed[--n];
            hue[k] = pushedHue[n];
            rest[k] = 0;
        }
        b.turn += mx;
        still = 0;
    }

    private void roll(Ball b) {
        b.knock = 0;
        int g = down;
        if (b.cork) {
            if ((tick & 1) == 0) return;
            // It floats half sunk, and a deeper pool behind it lifts it even out of a hole it plugs.
            int crest = -1;
            for (int i = 0; i < b.dx.length; i++) {
                int d = b.dx[i] * b.dx[i] + b.dy[i] * b.dy[i];
                if (d < (b.r - 1.2f) * (b.r - 1.2f)) continue;
                int k = (b.y + b.dy[i]) * W + b.x + b.dx[i];
                for (int q = 0; q < 4; q++) {
                    int n = k + (q == 0 ? 1 : q == 1 ? -1 : q == 2 ? W : -W);
                    if (mat[n] == WATER && rest[n] >= 3 && seen[n] != 0) crest = Math.max(crest, this.crest[n]);
                }
            }
            int at = down > 0 ? H - b.y : b.y;
            if (crest > at + 1) {
                b.speed = 0;
                if (fits(b, 0, -g)) { move(b, 0, -g); return; }
                for (int k = 0; k < 2; k++, b.way = -b.way) if (fits(b, b.way, -g)) { move(b, b.way, -g); return; }
                return;
            }
            if (crest > at - 2) { b.speed = 0; return; }
        }
        if (++b.wait < (b.speed > 24 ? 1 : b.speed > 8 ? 2 : 3)) return;
        b.wait = 0;
        if (fits(b, 0, g)) { move(b, 0, g); b.speed++; return; }
        for (int k = 0; k < 2; k++, b.way = -b.way) if (fits(b, b.way, g)) { move(b, b.way, g); b.speed++; return; }
        // A gentle slope: a few cells along, then down.
        for (int k = 0; k < 2; k++, b.way = -b.way) {
            for (int d = 1; d <= 3; d++) {
                if (!fits(b, b.way * d, 0)) break;
                if (fits(b, b.way * d, g)) { move(b, b.way, 0); if (b.speed < 12) b.speed++; return; }
            }
        }
        if (!b.cork && grind(b, g)) { move(b, 0, g); return; }
        if (b.speed > 3) b.knock = b.speed;
        b.speed = 0;
    }

    // ---- Taking back -------------------------------------------------------------------------------------------------------------------------------------

    /** Everything that changes, to return to later. */
    public static final class Kept {
        byte[] mat, hue, wet, rest, way;
        short[] from;
        public int down, tick, dug;
        int odd, still;
        int[] b, p, f, m;
        boolean[] g;
        boolean burnt;
    }

    public Kept keep() {
        Kept k = new Kept();
        k.mat = mat.clone(); k.hue = hue.clone(); k.wet = wet.clone(); k.rest = rest.clone(); k.way = way.clone(); k.from = from.clone();
        k.down = down; k.tick = tick; k.dug = dug; k.odd = odd; k.still = still;
        k.b = new int[balls.length * 6];
        for (int i = 0; i < balls.length; i++) {
            Ball b = balls[i];
            int[] v = {b.x, b.y, b.speed, b.way, b.wait, Float.floatToIntBits(b.turn)};
            System.arraycopy(v, 0, k.b, i * 6, 6);
        }
        k.p = new int[plants.length];
        for (int i = 0; i < plants.length; i++) k.p[i] = plants[i].had;
        k.f = new int[foxes.length];
        for (int i = 0; i < foxes.length; i++) k.f[i] = foxes[i].wet;
        k.m = new int[mosses.length];
        for (int i = 0; i < mosses.length; i++) k.m[i] = mosses[i].had;
        k.g = new boolean[gates.length];
        for (int i = 0; i < gates.length; i++) k.g[i] = gates[i].open;
        k.burnt = burnt;
        return k;
    }

    public void back(Kept k) {
        System.arraycopy(k.mat, 0, mat, 0, N); System.arraycopy(k.hue, 0, hue, 0, N); System.arraycopy(k.wet, 0, wet, 0, N);
        System.arraycopy(k.rest, 0, rest, 0, N); System.arraycopy(k.way, 0, way, 0, N); System.arraycopy(k.from, 0, from, 0, N);
        down = k.down; tick = k.tick; dug = k.dug; odd = k.odd; still = k.still;
        for (int i = 0; i < balls.length; i++) {
            Ball b = balls[i];
            b.x = k.b[i * 6]; b.y = k.b[i * 6 + 1]; b.speed = k.b[i * 6 + 2]; b.way = k.b[i * 6 + 3]; b.wait = k.b[i * 6 + 4];
            b.turn = Float.intBitsToFloat(k.b[i * 6 + 5]);
            b.knock = 0;
        }
        for (int i = 0; i < plants.length; i++) plants[i].had = k.p[i];
        for (int i = 0; i < foxes.length; i++) foxes[i].wet = k.f[i];
        for (int i = 0; i < mosses.length; i++) mosses[i].had = k.m[i];
        for (int i = 0; i < gates.length; i++) gates[i].open = k.g[i];
        burnt = k.burnt;
        molten = steamy = true;
        cut = true;
    }
}
