package hoop.gfx;

import hoop.M;
import hoop.sim.Ball;
import hoop.sim.Court;
import hoop.sim.Man;

/** Lays a whole picture of the court: place, sheets, hoop, people and ball, from far to near. */
public final class Scene {
    /** How far a shadow reaches for each metre of height. */
    private static final float LX = .42f, LZ = -.30f;
    public final Paper p;
    public final Eye eye = new Eye();
    public final Figure figure;
    public Place place;
    public float clock;
    /** People beside the court are this glad, 0..1. */
    public float cheer;
    /** The line shines while the ball has to be brought out. */
    public float lineGlow;
    /** The sheet that somebody stands on is picked out: id, and how much. */
    public int stoodOn = -1;
    public float stood;
    /** Sheets just taken: drawn with their old number until they have flown off. */
    public final float[] fresh = new float[32];
    public int ballColor = 0xEE8130, ballInk = 0x2A1A2A;
    private final Cut round = Cut.round(22, 1, 1, .04f, 2), disc = Cut.round(16, 1, 1, .1f, 5);
    private Cut[] sheets = new Cut[0];
    private Court court;
    private Cut lineCut, lineWide;
    private final Cut boardCut = Cut.sheet(1.8f, 1.05f, .02f, 3), square = Cut.sheet(.62f, .47f, .015f, 4), squareIn = Cut.sheet(.50f, .35f, .015f, 5), borderCut = Cut.sheet(1.92f, 1.17f, .03f, 6);
    private final float[] q = new float[96];

    public Scene(Paper p) {
        this.p = p;
        figure = new Figure(p);
    }

    public void court(Court c) {
        court = c;
        sheets = new Cut[c.sheets.size()];
        for (int i = 0; i < sheets.length; i++) {
            float[] l = c.sheets.get(i).line, o = new float[l.length];
            for (int k = 0; k < l.length; k += 2) { o[k] = l[k]; o[k + 1] = -l[k + 1]; }
            sheets[i] = Cut.of(o);
        }
        lineCut = arcStrip(.045f);
        lineWide = arcStrip(.13f);
    }

    /** The three-point line as one strip of paper. */
    private static Cut arcStrip(float half) {
        int n = 40;
        float[] o = new float[n * 4];
        float most = M.PI - .27f;
        for (int i = 0; i < n; i++) {
            float a = M.lerp(-1, 1, i / (n - 1f));
            // Down to the baseline on both sides.
            float x, z, nx, nz;
            if (Math.abs(a) > .8f) { float s = Math.signum(a), k = (Math.abs(a) - .8f) / .2f, start = Court.HOOP_Z + M.sqrt(Court.ARC * Court.ARC - Court.CORNER * Court.CORNER); x = s * Court.CORNER; z = M.lerp(start, 0, k); nx = s; nz = 0; }
            else { float t = a / .8f * (float) Math.asin(Court.CORNER / Court.ARC); x = M.sin(t) * Court.ARC; z = Court.HOOP_Z + M.cos(t) * Court.ARC; nx = M.sin(t); nz = M.cos(t); }
            o[i * 2] = x + nx * half;
            o[i * 2 + 1] = -(z + nz * half);
            int j = 2 * n - 1 - i;
            o[j * 2] = x - nx * half;
            o[j * 2 + 1] = -(z - nz * half);
        }
        return Cut.of(o);
    }

    public void begin() {
        p.shadeR = (place.shade >> 16 & 255) / 255f;
        p.shadeG = (place.shade >> 8 & 255) / 255f;
        p.shadeB = (place.shade & 255) / 255f;
        p.shadeA = place.shadeA;
        p.begin(place.sky);
    }

    // ---- Shadows ------------------------------------------------------------------------------------------------

    public void shadows(Body[] men, Ball b) {
        p.shadows();
        for (Body m : men) if (m != null) figure.shadow(eye, m.world, m.look, LX, LZ);
        if (b != null) {
            float s = Ball.R;
            if (p.stand(disc, eye, b.x + LX * b.y, .002f, b.z + LZ * b.y, s, 0, 0, LX * s * .6f, 0, -s, 1)) p.shade(disc, 0, 0, Math.max(1.5f, eye.scale(eye.depth) * (.012f + .02f * b.y)), 0xffffff, 1 - .10f * Math.min(4, b.y));
        }
        // The hoop throws one too.
        if (p.stand(boardCut, eye, LX * 3.4f, .002f, Court.BOARD_Z + LZ * 3.4f, 1, 0, 0, LX, 0, LZ, 1)) p.shade(boardCut, 0, 0, 5, 0xffffff, .72f);
        if (p.stand(Cut2.POLE, eye, 0, .002f, -.55f, .1f, 0, 0, LX * 3.1f, 0, LZ * 3.1f, 1)) p.shade(Cut2.POLE, 0, 0, 3, 0xffffff, .8f);
        p.shadowsDone();
    }

    private static final class Cut2 { static final Cut POLE = Cut.of(-1, 0, 1, 0, 1, 1, -1, 1); }

    // ---- The place ----------------------------------------------------------------------------------------------

    public void backdrop() {
        boolean floorDone = false;
        for (Place.Prop o : place.props) {
            if (!floorDone && o.z > -4.7f) { ground(); floorDone = true; }
            float lean = o.lean, x = o.x, y = o.y;
            if (o.speed == -9) {
                // The big wheel turns about its middle.
                float a = clock * .12f, cy = o.y + o.sy * .5f, cs = M.cos(a), sn = M.sin(a);
                if (p.stand(o.c, eye, x + sn * o.sy * .5f, cy - cs * o.sy * .5f, o.z, cs * o.sx, sn * o.sx, 0, -sn * o.sy, cs * o.sy, 0, o.seed)) p.lay(o.c, o.color, 1);
                continue;
            }
            if (o.sway > 0) lean += o.sway * M.sin(clock * o.speed + o.seed);
            if (o.drift > 0) x = ((x + clock * o.drift + 22) % 44 + 44) % 44 - 22;
            if (o.drift < 0) { x += .5f * M.sin(clock * o.speed + o.seed); y += .08f * M.sin(clock * o.speed * 1.4f + o.seed); }
            if (o.side != 0) {
                float cs = M.cos(lean), sn = M.sin(lean) * o.side, at = o.along + (x - o.x) * o.side;
                if (o.side * M.sin(eye.yaw) < -.6f || !p.stand(o.c, eye, o.x, y, at, 0, -M.sin(lean) * o.sx, o.side * cs * o.sx, 0, cs * o.sy, sn * o.sy, o.seed) || !shown(o.c.x.length)) continue;
                float s = eye.scale(eye.depth);
                p.shade(o.c, s * .06f, s * .09f, s * .09f, place.shade, .30f);
                p.lay(o.c, o.color, 1);
                continue;
            }
            // A long wall may reach past the eye when we look from the side: there it is cut off, and throws no shadow.
            Cut c = o.c;
            float sy = M.sin(eye.yaw), dz = (eye.z - o.z) * M.cos(eye.yaw), wide = Math.abs(o.sx) * o.c.half();
            if (dz - Math.abs(sy) * (wide + Math.abs(x - eye.x)) < 3 && Math.abs(sy) > .01f) {
                float at = (eye.x + (3 - dz) / sy - x) / o.sx;
                if (sy * o.sx > 0 ? at >= o.c.half() : at <= -o.c.half()) continue;
                if (at > -o.c.half() && at < o.c.half()) {
                    c = new Cut(o.c.x.clone(), o.c.y, o.c.end, o.c.tri);
                    for (int i = 0; i < c.x.length; i++) c.x[i] = sy * o.sx > 0 ? Math.max(at, c.x[i]) : Math.min(at, c.x[i]);
                }
            }
            if (!p.upright(c, eye, x, y, o.z, o.sx, o.sy, lean, o.seed)) continue;
            if (!shown(o.c.x.length)) continue;
            float s = eye.scale(eye.depth);
            if (c == o.c) p.shade(c, s * .06f, s * .09f, s * .09f, place.shade, .30f);
            p.lay(c, o.color, 1);
        }
        if (!floorDone) ground();
        for (Place.Fan f : place.fans) if (f.z <= .5f) fan(f);
    }

    private boolean shown(int n) { return p.within(n); }

    private void fan(Place.Fan f) {
        float up = cheer * Math.max(0, M.sin(clock * (7 + 2 * M.hash(f.seed, 1)) + f.seed)) * .22f, sway = .05f * M.drift(clock * .8f, f.seed), y = .10f + up, s = f.size * 1.15f, arms = cheer * (M.hash(f.seed, 2) > .35f ? 1 : 0);
        for (int k = -1; k <= 1; k += 2) if (arms > .05f && p.upright(Shapes.ARM, eye, f.x + k * .30f * s, y + .38f * s, f.z - .01f, s, s * M.lerp(.3f, 1.1f, arms), k * (.35f + .25f * M.sin(clock * 9 + f.seed + k)) * -1 * -1, f.seed)) p.lay(Shapes.ARM, f.skin, 1);
        if (!p.upright(Shapes.BUST, eye, f.x, y - .35f, f.z, s, s * 1.6f, sway, f.seed)) return;
        if (!p.within(Shapes.BUST.x.length)) return;
        float q = eye.scale(eye.depth);
        p.shade(Shapes.BUST, q * .03f, q * .05f, q * .05f, place.shade, .35f);
        p.lay(Shapes.BUST, f.shirt, 1);
        float hx = f.x + sway * .9f * s, look = M.clamp((lookX - f.x) * .02f, -.05f, .05f);
        p.upright(Shapes.HEAD, eye, hx, y, f.z + .01f, s, s, sway * 1.4f, f.seed + 1);
        p.lay(Shapes.HEAD, f.skin, 1);
        for (int k = -1; k <= 1; k += 2) if (p.upright(disc, eye, hx + (look * 1.4f + k * .062f) * s, y + .77f * s, f.z + .02f, .019f * s, .026f * s, 0, 2)) p.lay(disc, 0x1d1424, 1);
        if (p.upright(disc, eye, hx + look * 1.4f * s, y + .645f * s, f.z + .02f, .045f * s, (.010f + .030f * cheer) * s, 0, 2)) p.lay(disc, 0x5a1826, 1);
        Cut h = f.style == 1 ? Shapes.TALL : Shapes.HAIR;
        p.upright(h, eye, hx, y, f.z + .03f, f.style == 2 ? -s : s, s, sway * 1.4f, f.seed + 2);
        p.lay(h, f.hair, 1);
    }
    public float lookX;

    private final Cut apron = Cut.sheet(Court.WIDE * 2 + .7f, Court.DEEP + .7f, .12f, 8);

    public int sheetColor(Court.Sheet s, int value) { int[] c = place.sheet[M.PI > 0 ? Math.max(1, Math.min(5, value)) : 1]; return c[s.id % c.length]; }

    private void ground() {
        p.floor(true);
        // The ground reaches everywhere, but what lies behind the eye is cut off.
        float[] cx = {-24.85f, 24.85f, 24.85f, -24.85f}, cz = {-4.85f, -4.85f, 40, 40}, gx = new float[6], gy = new float[6];
        float sy = M.sin(eye.yaw), cy = M.cos(eye.yaw);
        int n = 0;
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            float fi = (cx[i] - eye.x) * sy + (eye.z - cz[i]) * cy - 1.2f, fj = (cx[j] - eye.x) * sy + (eye.z - cz[j]) * cy - 1.2f;
            if (fi > 0) { gx[n] = cx[i]; gy[n++] = -cz[i]; }
            if (fi > 0 != fj > 0) { float f = fi / (fi - fj); gx[n] = M.lerp(cx[i], cx[j], f); gy[n++] = -M.lerp(cz[i], cz[j], f); }
        }
        int[] tri = new int[Math.max(0, n - 2) * 3];
        for (int i = 0; i < n - 2; i++) { tri[i * 3] = 0; tri[i * 3 + 1] = i + 1; tri[i * 3 + 2] = i + 2; }
        Cut g = new Cut(java.util.Arrays.copyOf(gx, n), java.util.Arrays.copyOf(gy, n), new int[]{n}, tri);
        if (p.stand(g, eye, 0, 0, 0, 1, 0, 0, 0, 0, -1, 7)) p.lay(g, place.ground, 1);
        if (stand(apron, 0, Court.DEEP / 2)) p.lay(apron, place.base, 1);
        for (int i = 0; i < sheets.length; i++) {
            Court.Sheet s = court.sheets.get(i);
            if (!p.stand(sheets[i], eye, 0, 0, 0, 1, 0, 0, 0, 0, -1, 30 + i * 3 + s.value)) { near(i, s); continue; }
            int c = sheetColor(s, s.value);
            if (i == stoodOn) c = M.mix(c, 0xFFFFFF, .22f * stood);
            p.lay(sheets[i], c, 1);
        }
        if (lineGlow > 0 && lineWide != null && stand(lineWide, 0, 0)) p.lay(lineWide, 0xF7C531, lineGlow * (.75f + .25f * M.sin(clock * 9)));
        if (lineCut != null && stand(lineCut, 0, 0)) p.lay(lineCut, lineGlow > .3f ? 0xFFF3B0 : place.line, 1);
        for (int i = 0; i < sheets.length; i++) number(court.sheets.get(i), i == stoodOn ? stood : 0);
        p.floor(false);
    }

    /** A sheet that reaches behind the eye is cut off there. */
    private void near(int i, Court.Sheet s) {
        Cut c = sheets[i];
        float limit = -(eye.z - 1.2f);
        float[] o = new float[c.x.length * 2];
        for (int k = 0; k < c.x.length; k++) { o[k * 2] = c.x[k]; o[k * 2 + 1] = Math.max(limit, c.y[k]); }
        Cut d = new Cut(new float[c.x.length], new float[c.x.length], c.end, c.tri);
        for (int k = 0; k < c.x.length; k++) { d.x[k] = o[k * 2]; d.y[k] = o[k * 2 + 1]; }
        if (p.stand(d, eye, 0, 0, 0, 1, 0, 0, 0, 0, -1, 30 + i * 3 + s.value)) p.lay(d, sheetColor(s, s.value), 1);
    }

    private boolean stand(Cut c, float x, float z) {
        if (p.stand(c, eye, x, 0, z, 1, 0, 0, 0, 0, -1, 9)) return true;
        Cut d = new Cut(new float[c.x.length], new float[c.x.length], c.end, c.tri);
        for (int k = 0; k < c.x.length; k++) { d.x[k] = c.x[k]; d.y[k] = Math.max(z - (eye.z - 1.0f), c.y[k]); }
        return p.stand(d, eye, x, 0, z, 1, 0, 0, 0, 0, -1, 9);
    }

    public static int ink(int c) { float l = (c >> 16 & 255) * .3f + (c >> 8 & 255) * .6f + (c & 255) * .1f; return l > 128 ? 0x2A1A3C : 0xFFF6E0; }

    /** The number on a sheet, stretched away from us so that it reads upright. */
    private void number(Court.Sheet s, float up) {
        char ch = (char) ('0' + Math.min(9, s.value));
        Cut c = Letters.letter(Letters.BIG, ch);
        float w = Letters.width(Letters.BIG, ch), size = s.tall * (1 + .10f * up), deep = 1.55f;
        float x = s.x - w * size / 2, z = s.z + size * deep / 2;
        int back = sheetColor(s, s.value), col = M.mix(ink(back), back, s.value == 1 ? .55f : .22f - .22f * up);
        if (p.stand(c, eye, x, 0, z, size, 0, 0, 0, 0, -size * deep, s.id)) p.lay(c, col, 1);
    }

    // ---- Marks on the ground ------------------------------------------------------------------------------------

    /** A ring on the ground. */
    public void circle(float x, float z, float r, float thick, int color, float a) {
        int n = 0;
        for (int i = 0; i <= 26; i++) { float t = i * 2 * M.PI / 26; n = add(n, x + M.sin(t) * r, .01f, z + M.cos(t) * r); }
        eye.see(x, 0, z);
        float s = eye.scale(Math.max(1, eye.depth));
        p.ribbon(q, n, s * thick, s * thick, color, a);
    }

    /** The room round somebody with the ball: a gold sheet that grows when nobody is near and shrinks as they close in. */
    public void space(float x, float z, float room, float a) {
        float r = .34f + .72f * room;
        int c = room > .5f ? 0xF7B51F : M.mix(0xB8A88E, 0xF7B51F, room);
        if (p.stand(round, eye, x, .008f, z, r, 0, 0, 0, 0, -r, 5)) p.lay(round, c, a * (.30f + .25f * room), 0);
        circle(x, z, r, .055f, c, a);
    }

    /** A sheet comes off the court and flies to a place on the screen. f runs from 0 to 1. */
    public void peel(int sheet, float f, float x0, float y0, float x1, float y1, int value) {
        Court.Sheet s = court.sheets.get(sheet);
        Cut c = sheets[sheet];
        float up = M.smooth(0, .45f, f), go = M.smooth(.25f, 1, f), a0 = 1e9f, a1 = -1e9f, b0 = 1e9f, b1 = -1e9f;
        for (int i = 0; i < c.x.length; i++) { a0 = Math.min(a0, c.x[i]); a1 = Math.max(a1, c.x[i]); b0 = Math.min(b0, c.y[i]); b1 = Math.max(b1, c.y[i]); }
        if (!p.stand(c, eye, 0, 0, 0, 1, 0, 0, 0, 0, -1, 30 + sheet * 3 + value)) { eye.see(s.x, 0, s.z); }
        float mx = (x0 + x1) / 2, my = (y0 + y1) / 2;
        for (int i = 0; i < c.x.length; i++) {
            float nx = c.x[i], nz = -c.y[i], away = M.len(nx - s.x, nz - s.z) * .12f;
            // The middle lifts first and the corners follow, like something peeled.
            float h = up * 1.5f + M.sin(up * M.PI) * away * .8f, px, py;
            if (eye.see(M.lerp(nx, s.x + (nx - s.x) * .7f, up), h, Math.min(eye.z - 1.4f, M.lerp(nz, s.z + (nz - s.z) * .6f, up)))) { px = eye.px; py = eye.py; } else { px = p.w / 2f; py = p.h; }
            float tx = M.lerp(x0, x1, (c.x[i] - a0) / (a1 - a0)), ty = M.lerp(y1, y0, (c.y[i] - b0) / (b1 - b0));
            p.put(i, M.lerp(px, tx, go), M.lerp(py, ty, go) - M.sin(go * M.PI) * p.h * .06f, 1, nx * .2f, nz * .2f);
        }
        p.shade(c, 0, p.h * .02f * (1 - go), p.h * .02f, place.shade, .4f);
        p.lay(c, sheetColor(s, value), 1);
    }

    // ---- The hoop -----------------------------------------------------------------------------------------------

    public void hoop(Ball b) {
        // Pole and arm.
        int n = 0;
        float[][] pole = {{0, 0, -.60f}, {0, 1.6f, -.60f}, {0, 2.9f, -.52f}, {0, 3.35f, -.10f}, {0, 3.42f, .6f}, {0, 3.42f, 1.12f}};
        for (float[] v : pole) n = add(n, v[0], v[1], v[2]);
        float s = eye.scale(eye.depth);
        p.ribbon(q, n, s * .17f, s * .13f, 0x33264A, 1);
        if (p.stand(borderCut, eye, 0, 3.425f, Court.BOARD_Z - .03f, 1, 0, 0, 0, 1, 0, 4)) { p.shade(borderCut, s * .05f, s * .08f, s * .07f, place.shade, .35f); p.lay(borderCut, place.ring, 1); }
        if (p.stand(boardCut, eye, 0, 3.425f, Court.BOARD_Z, 1, 0, 0, 0, 1, 0, 5)) p.lay(boardCut, 0xFBF3E0, 1);
        if (p.stand(square, eye, 0, 3.34f, Court.BOARD_Z, 1, 0, 0, 0, 1, 0, 6)) p.lay(square, place.ring, 1);
        if (p.stand(squareIn, eye, 0, 3.34f, Court.BOARD_Z, 1, 0, 0, 0, 1, 0, 7)) p.lay(squareIn, 0xFBF3E0, 1);
        n = add(0, 0, Court.RIM, Court.BOARD_Z);
        n = add(n, 0, Court.RIM, Court.HOOP_Z - Court.RING);
        p.ribbon(q, n, s * .12f, s * .10f, place.ring, 1);
        boolean through = b != null && (b.in || (M.len(b.x, b.z - Court.HOOP_Z) < .3f && b.y < Court.RIM + .02f && b.y > Court.RIM - .6f));
        ring(b, true);
        net(b, true);
        if (through) ball(b);
        net(b, false);
        ring(b, false);
    }

    private int add(int n, float x, float y, float z) {
        eye.see(x, y, z);
        q[n * 3] = eye.px;
        q[n * 3 + 1] = eye.py;
        q[n * 3 + 2] = Math.max(.1f, eye.depth);
        return n + 1;
    }

    private float dip;

    private void ring(Ball b, boolean back) {
        int n = 0;
        if (back) dip += ((b != null ? Math.min(.05f, b.hitRim * .008f) : 0) - dip) * .3f;
        for (int i = 0; i <= 14; i++) {
            float a = (back ? M.PI : 0) + M.PI * i / 14f;
            n = add(n, M.cos(a) * Court.RING, Court.RIM - dip * (1 + M.sin(a)), Court.HOOP_Z + M.sin(a) * Court.RING);
        }
        float s = eye.scale(eye.depth);
        p.ribbon(q, n, Math.max(2.4f, s * .042f), Math.max(2.4f, s * .042f), back ? M.mix(place.ring, 0x2a1030, .25f) : place.ring, 1);
    }

    private static final float[] NET_R = {.225f, .185f, .150f, .130f}, NET_Y = {0, .15f, .29f, .41f};

    /** Strips of paper crossing each other; the ball pushes them out and pulls them down. */
    private void net(Ball b, boolean back) {
        int m = 12;
        float nx = b == null ? 0 : b.netX, nz = b == null ? 0 : b.netZ, ny = b == null ? 0 : M.clamp(b.netY, -.12f, .22f);
        for (int d = -1; d <= 1; d += 2)
            for (int i = 0; i < m; i++) {
                float mid = (i + d * .75f) * 2 * M.PI / m;
                if ((M.sin(mid) < 0) != back) continue;
                int n = 0;
                for (int r = 0; r < 4; r++) {
                    float a = (i + d * r * .5f) * 2 * M.PI / m, f = r / 3f, rad = NET_R[r] + .05f * M.clamp(ny * 5, 0, 1) * M.sin(f * M.PI);
                    n = add(n, M.cos(a) * rad + nx * f * f, Court.RIM - NET_Y[r] - ny * f + (1 - f) * -dip, Court.HOOP_Z + M.sin(a) * rad + nz * f * f);
                }
                float s = eye.scale(eye.depth);
                p.ribbon(q, n, Math.max(1.5f, s * .020f), Math.max(1.3f, s * .016f), back ? M.mix(0xFFFBEF, place.shade, .3f) : 0xFFFBEF, 1);
            }
    }

    // ---- The ball -----------------------------------------------------------------------------------------------

    public void ball(Ball b) {
        if (!eye.see(b.x, b.y, b.z)) return;
        ball(eye.px, eye.py, eye.scale(eye.depth) * Ball.R * 1.06f, b.turn, 1);
    }

    /** A ball anywhere on the screen, r pixels big; turn is how it lies. */
    public void ball(float x, float y, float r, float[] turn, float lift) {
        p.flat(round, x, y, r, 0, 3);
        if (lift > 0) p.shade(round, r * .10f * lift, r * .18f * lift, r * .2f * lift, 0x1a1330, .35f);
        p.lay(round, ballColor, 1, Math.max(1.3f, r * .09f));
        float ra = eye.rightX(), rz = eye.rightZ(), ax = -eye.aheadX(), ay = -eye.aheadY(), az = -eye.aheadZ(), ux = ay * rz, uy = az * ra - ax * rz, uz = -ay * ra;
        for (int k = 0; k < 4; k++) {
            int n = 0;
            for (int i = 0; i <= 28; i++) {
                float a = i * 2 * M.PI / 28, c = M.cos(a), s = M.sin(a), X, Y, Z;
                if (k == 0) { X = c; Y = s; Z = 0; } else if (k == 1) { X = 0; Y = c; Z = s; } else { float o = k == 2 ? .62f : -.62f; X = o * (.72f + .28f * Math.abs(s)); float w = M.sqrt(Math.max(0, 1 - X * X)); Y = c * w; Z = s * w; }
                float wx = turn[0] * X + turn[1] * Y + turn[2] * Z, wy = turn[3] * X + turn[4] * Y + turn[5] * Z, wz = turn[6] * X + turn[7] * Y + turn[8] * Z;
                float toward = wx * ax + wy * ay + wz * az;
                if (toward > .02f) {
                    q[n * 3] = x + (wx * ra + wz * rz) * r * .97f;
                    q[n * 3 + 1] = y - (wx * ux + wy * uy + wz * uz) * r * .97f;
                    q[n * 3 + 2] = 1;
                    n++;
                } else { if (n > 1) p.ribbon(q, n, r * .12f, r * .12f, ballInk, 1); n = 0; }
            }
            if (n > 1) p.ribbon(q, n, r * .12f, r * .12f, ballInk, 1);
        }
    }

    // ---- Everything on the court, far to near -------------------------------------------------------------------

    private final int[] order = new int[8];
    private final float[] far = new float[8];

    /** Order of drawing when there is no match: where the bodies stand. */
    public void players(Body[] men, Man[] who, Ball b) {
        int n = 0;
        for (int i = 0; i < men.length; i++) if (men[i] != null) { order[n] = i; far[i] = distance(who[i].x, who[i].z); n++; }
        order[n] = 6;
        far[6] = distance(0, Court.HOOP_Z);
        n++;
        boolean own = b != null && (b.in || (M.len(b.x, b.z - Court.HOOP_Z) < .3f && b.y < Court.RIM + .02f && b.y > Court.RIM - .6f));
        if (b != null && !own) { order[n] = 7; far[7] = distance(b.x, b.z) - (b.state == Ball.HELD ? .02f : 0); n++; }
        for (int i = 1; i < n; i++) for (int j = i; j > 0 && far[order[j]] > far[order[j - 1]]; j--) { int t = order[j]; order[j] = order[j - 1]; order[j - 1] = t; }
        for (int i = 0; i < n; i++) {
            int o = order[i];
            if (o == 6) hoop(b);
            else if (o == 7) ball(b);
            else { figure.swing = men[o].swing(); figure.draw(eye, men[o].world, men[o].look, men[o].mood, men[o].fist, 0); }
        }
        for (Place.Fan f : place.fans) if (f.z > .5f) fan(f);
    }

    private float distance(float x, float z) { return (x - eye.x) * M.sin(eye.yaw) + (eye.z - z) * M.cos(eye.yaw); }
}
