package ashore.gfx;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

/** Paints a picture. Plain shapes are drawn small and out of sight; a guide of flat colours is made from them; then every bit of the picture is laid down as a loose stroke after that guide, from broad to fine, and rough lines go round it all. */
public final class Paint {
    /** How a place looks: sky, sun, air and ground. */
    public static final class Look {
        /** Seven rows: six colours from the sun outwards; then where the sun stands (turn, height), how much height darkens, how fast it goes. */
        public final float[] sky = new float[28];
        public float sunTurn = 2.4f, sunHigh = .5f, sun = 1; public float[] air = {.55f, .3f, .4f, .012f}; public float dunes = 1.2f, patch = .16f, wet; public int sand = Mat.SAND; public float bright = 1;
        public Look sky(float turn, float high, float up, float fast, int... rgb) { for (int i = 0; i < 6; i++) { int c = rgb[Math.min(i, rgb.length - 1)]; sky[i * 4] = (c >> 16 & 255) / 255f; sky[i * 4 + 1] = (c >> 8 & 255) / 255f; sky[i * 4 + 2] = (c & 255) / 255f; sky[i * 4 + 3] = 1; } sky[24] = turn; sky[25] = high; sky[26] = up; sky[27] = fast; return this; }
        public Look sun(float turn, float high, float strong) { sunTurn = turn; sunHigh = high; sun = strong; return this; }
        public Look air(int rgb, float thick) { air = new float[]{(rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, thick}; return this; }
        public Look bed(int m, float d, float p, float w) { sand = m; dunes = d; patch = p; wet = w; return this; }
    }
    /** What something is, which decides how finely it is painted and whether lines are drawn round it. */
    public static final int GROUND = 0, PLACE = 1, HER = 2, THING = 3, BEAST = 4, FOLK = 5;
    /** Something drawn this frame. */
    static final class Item { Body b; float[] bones; float[] map; float x, y, z, loose; boolean shadow; int kind, id; float far; }
    /** Something that moves: its number and how it stood last time. */
    private static final class Mover { int id; long seen; final float[] was = new float[12]; }

    public Look look = new Look();
    /** ghost: a sea that is only drawn, its brim in parts of 540 from the top (-1: none). The water's height, how strongly it shows, and the time; glitch 0 to 1 loosens everything; duo 1 or 2 shows three or two colours only, 3 ink on paper; tear pulls the colours apart. */
    public float ghost = -1, sea = -99, seaShow, time, glitch, bright = 1, grey, tear; public int duo; /** Is there sand, or only depth? */ public boolean ground = true;
    /** A gap in what stands before her: middle, size (0 is none) how far she is, and how high her feet are. */
    public final float[] her = new float[3], gap = new float[5];
    /** Less on a slow phone: 1 is all. */
    public float detail = 1;
    public final float[] eye = new float[3], vp = new float[16]; private final float[] view = new float[16], inv = new float[16], sm = new float[16], sunDir = new float[3];
    private float B2, sx, sy, fwdx, fwdz; public int w, h; private float midX, midZ;
    private Gl g; private boolean up; private int spr, pal, font, none; private int[] shadow; private int quad, bed, bedB, eight; private static final int SM = 1024, BED = 72;
    // pictures out of sight: shapes, guide, flow (two), mask, strokes (two), the painting
    private int[] shapes, guide, flow, flow2, mask, live, live2, canvas; private int gw, gh, fw, fh, cw, ch, kw, kh, lh; private float uh, made = -1; private long madeFor;
    private P wash, washB, washG, washH, shade, shadeB, bedW, guideP, flowP, blurP, maskP, liveP, strokeP, underP, showP, line, lineW, lineZ, text;
    private final List<Item> items = new ArrayList<Item>(); private int used; private final ArrayList<Item> list = new ArrayList<Item>();
    private final IdentityHashMap<Object, Mover> movers = new IdentityHashMap<Object, Mover>(); private final Object[] seats = new Object[54]; private final float[] moves = new float[54 * 12]; private long frame; private int tick = -1; private boolean fresh = true;
    /** Lines in the world, hidden by what stands before them; lines of the picture itself over everything; then, sharp on top: lines, letters. */
    public final Lines world = new Lines(), wild = new Lines(), over = new Lines(), letters = new Lines(), top = new Lines(), topLetters = new Lines();
    /** The hand gone wild, over the picture. */ public final Wild hand = new Wild(wild);
    public final Letters type; private final byte[] sprites;
    // outlines
    private Rim rim; private byte[] rimPic; private final List<List<Rim.Loop>> rims = new ArrayList<List<Rim.Loop>>(); /** Parts of bodies on the picture, in parts of 540: where they are now, where they were when the outlines were asked for, whose they are and which. */ private static final int PARTS = 720; private final float[] pNow = new float[PARTS * 2], pAsked = new float[PARTS * 2], pThen = new float[PARTS * 2], gone = new float[PARTS * 2]; private final int[] kNow = new int[PARTS], kAsked = new int[PARTS], kThen = new int[PARTS], wNow = new int[PARTS], wAsked = new int[PARTS], wThen = new int[PARTS], slot = new int[54 * 64]; private int nNow, nAsked, nThen, cuts, cutsAsked; /** Where she, the creature and somebody else are, to carry their outlines along: x, y in pixels. */ public final float[] here = new float[8];
    /** How deep in the picture the place just behind her is. */ public float behind = -1;
    /** How wild the lines are round her, creatures and people: 0 to 1; and whether they are drawn at all. */
    public final float[] stir = new float[3]; public float rimWidth = 1;

    /** Broad to fine: width, length for width, cover, paint, blur of the guide, turn, colour, only where there is detail. Counted in parts of 540 across. */
    private static final float[][] LAY = {{38, 4.6f, 2.6f, 1, 3.6f, .13f, .035f, 0}, {16, 6, 2.4f, 1, 2.4f, .18f, .06f, 0}, {7, 6, 2.4f, .95f, 1.1f, .18f, .08f, 1}, {3.3f, 7, 2.6f, .95f, 0, .15f, .08f, 1}};
    private final float[] ly = new float[16], lw = new float[16], lj = new float[16]; private int total;

    /** A program with the places of what it needs. */
    private final class P {
        final int p, vp, sm, eye, sun, air, sea, duo, look, land, sky, b, map, mid, iv, scr, hole, low, id, id2, gs, view, tk, un, ly, lw, lj, mv, la, fx, gho;
        P(String v, String f, String... a) {
            p = g.program(v, f, a); vp = g.uniform(p, "VP"); sm = g.uniform(p, "SM"); eye = g.uniform(p, "Eye"); sun = g.uniform(p, "Sun"); air = g.uniform(p, "Air"); sea = g.uniform(p, "Sea"); duo = g.uniform(p, "Duo"); look = g.uniform(p, "Look"); land = g.uniform(p, "Land"); sky = g.uniform(p, "Sky"); b = g.uniform(p, "B"); map = g.uniform(p, "Map");
            mid = g.uniform(p, "Mid"); iv = g.uniform(p, "IV"); scr = g.uniform(p, "Scr"); hole = g.uniform(p, "Hole"); low = g.uniform(p, "Low"); id = g.uniform(p, "Id"); id2 = g.uniform(p, "Id2"); gs = g.uniform(p, "Gs"); view = g.uniform(p, "View"); tk = g.uniform(p, "Tk"); un = g.uniform(p, "Un"); ly = g.uniform(p, "Ly"); lw = g.uniform(p, "Lw"); lj = g.uniform(p, "Lj"); mv = g.uniform(p, "Mv"); la = g.uniform(p, "La"); fx = g.uniform(p, "Fx"); gho = g.uniform(p, "Gh");
        }
        /** Which picture each name reads, by unit. */
        P reads(Object... q) { g.use(p); for (int i = 0; i < q.length; i += 2) g.sampler(g.uniform(p, (String) q[i]), (Integer) q[i + 1]); return this; }
        void on() {
            g.use(p); g.set4(hole, gap[0], gap[1], gap[2], gap[3]); g.set4(low, gap[4], her[0], her[1], her[2]); g.setMatrix(vp, Paint.this.vp); g.setMatrix(sm, Paint.this.sm); g.set4(eye, Paint.this.eye[0], Paint.this.eye[1], Paint.this.eye[2], h); g.set4(sun, sunDir[0], sunDir[1], sunDir[2], Paint.this.look.sun); float[] a = Paint.this.look.air; g.set4(air, a[0], a[1], a[2], a[3]); g.set4(sea, Paint.this.sea, seaShow, time, glitch);
            g.set4(duo, 0, 0, bright * Paint.this.look.bright, grey); g.set4(look, B2, sy, tick, w); g.set4(land, Paint.this.look.dunes, Paint.this.look.sand, Paint.this.look.patch, Paint.this.look.wet); g.set4v(sky, 7, Paint.this.look.sky); g.set4(mid, midX, midZ, 300, 0);
        }
    }

    public Paint(Files f) { sprites = brush(); type = new Letters(f); for (int i = 0; i < 3; i++) rims.add(new ArrayList<Rim.Loop>()); }

    /** The graphics are new: everything is made again. */
    public void created(Gl gl) {
        g = gl; g.depth(true, true); spr = g.texture(256, 768, 2, sprites, true); pal = g.texture(4, 128, 4, Mat.table(), false); font = g.texture(type.w, type.h, 1, type.pic, true); none = g.texture(1, 1, 1, new byte[1], false); shadow = g.depthTarget(SM);
        String[] v = {"p", "n", "m"}, vb = {"p", "n", "m", "bi", "bw", "uv"};
        wash = new P(Shaders.wash(false), Shaders.WASH_F, v).reads("Sh", 1, "Face", 0); washB = new P(Shaders.wash(true), Shaders.WASH_F, vb).reads("Sh", 1, "Face", 0); washG = new P(Shaders.wash(false), Shaders.WASH_GAP_F, v).reads("Sh", 1, "Face", 0); washH = new P(Shaders.wash(true), Shaders.WASH_GAP_F, vb).reads("Sh", 1, "Face", 0);
        shade = new P(Shaders.shade(false), Shaders.NOTHING_F, v); shadeB = new P(Shaders.shade(true), Shaders.NOTHING_F, vb); bedW = new P(Shaders.BED, Shaders.BED_F, "p").reads("Sh", 1);
        guideP = new P(Shaders.FULL, Shaders.GUIDE_F, "p").reads("A", 0, "B", 1, "Z", 2, "Pal", 3); flowP = new P(Shaders.FULL, Shaders.FLOW_F, "p").reads("A", 0, "B", 1, "N", 2, "Z", 3); blurP = new P(Shaders.FULL, Shaders.BLUR_F, "p").reads("A", 0, "B", 1); maskP = new P(Shaders.FULL, Shaders.MASK_F, "p").reads("A", 0);
        liveP = new P(Shaders.FULL, Shaders.LIVE_F, "p").reads("Was", 0, "A", 1, "B", 2, "C", 3, "Z", 4, "I", 5); strokeP = new P(Shaders.STROKE, Shaders.STROKE_F, "a").reads("Was", 0, "Cs", 1, "As", 2, "Spr", 3); underP = new P(Shaders.FULL, Shaders.UNDER_F, "p").reads("A", 0); showP = new P(Shaders.FULL, Shaders.SHOW_F, "p").reads("A", 0);
        line = new P(Shaders.LINE, Shaders.LINE_F, "p", "u", "c").reads("Spr", 0); lineW = new P(Shaders.LINE, Shaders.LINE_W_F, "p", "u", "c").reads("Spr", 0, "A", 1, "Z", 2); lineZ = new P(Shaders.LINE, Shaders.LINE_Z_F, "p", "u", "c").reads("Spr", 0, "Z", 1); text = new P(Shaders.LINE, Shaders.TEXT_F, "p", "u", "c").reads("Spr", 0);
        quad = g.buffer(new float[]{-1, -1, 3, -1, -1, 3}, 6, false); eight = g.buffer(new float[]{0, 1, 2, 3, 4, 5, 6, 7}, 8, false);
        float[] q = new float[(BED + 1) * (BED + 1) * 2]; for (int i = 0; i <= BED; i++) for (int j = 0; j <= BED; j++) { q[(i * (BED + 1) + j) * 2] = j * 2f / BED - 1; q[(i * (BED + 1) + j) * 2 + 1] = i * 2f / BED - 1; } bed = g.buffer(q, q.length, false);
        short[] t = new short[BED * BED * 6]; int k = 0; for (int i = 0; i < BED; i++) for (int j = 0; j < BED; j++) { int o = i * (BED + 1) + j; t[k++] = (short) o; t[k++] = (short) (o + 1); t[k++] = (short) (o + BED + 2); t[k++] = (short) o; t[k++] = (short) (o + BED + 2); t[k++] = (short) (o + BED + 1); } bedB = g.places(t, t.length);
        shapes = guide = flow = flow2 = mask = live = live2 = canvas = null; madeFor = 0; up = true;
    }
    /** Makes the pictures out of sight, when the screen or how much is painted has changed. */
    private void ready() {
        long key = w * 100003L + h; if (key == madeFor && made == detail) return; if (shapes != null) for (int[] c : new int[][]{shapes, guide, flow, flow2, mask, live, live2, canvas}) g.freeCanvas(c); madeFor = key; made = detail;
        float d = V.clamp(detail, .5f, 1); gw = Math.min(540, w); gw = Math.round(Math.min(540, gw) * (.6f + .4f * d)) & ~1; gh = Math.round(gw * h / (float) w) & ~1; fw = gw / 2; fh = gh / 2; cw = Math.round(w * (.55f + .45f * d)); ch = Math.round(h * (.55f + .45f * d)); kw = 180; kh = Math.max(8, Math.round(180f * h / w)); uh = 540f * h / w;
        shapes = g.canvas(gw, gh, new int[]{Gl.PLAIN, Gl.PLAIN}, true); guide = g.canvas(gw, gh, new int[]{Gl.STEPS, Gl.SMOOTH}, false); flow = g.canvas(fw, fh, new int[]{Gl.FINE, Gl.SMOOTH}, false); flow2 = g.canvas(fw, fh, new int[]{Gl.FINE, Gl.SMOOTH}, false); mask = g.canvas(kw, kh, new int[]{Gl.PLAIN}, false); canvas = g.canvas(cw, ch, new int[]{Gl.SMOOTH}, false);
        total = 0; for (int i = 0; i < 4; i++) { float[] l = LAY[i]; float st = l[0] * (float) Math.sqrt(l[1] / l[2]); int nx = (int) (540 / st) + 2, ny = (int) (uh / st) + 2; int k = i * 4; ly[k] = total; ly[k + 1] = nx * ny; ly[k + 2] = nx; ly[k + 3] = ny; lw[k] = st; lw[k + 1] = l[0]; lw[k + 2] = Math.max(0, l[4] + (float) (Math.log(gw / 540f) / Math.log(2))); lw[k + 3] = l[7]; lj[k] = l[5]; lj[k + 1] = l[6]; total += nx * ny; while (total % 7919 == 0) total++; }
        lh = (total + 255) / 256; live = g.canvas(256, lh, new int[]{Gl.MARKS, Gl.PLAIN, Gl.PLAIN}, false); live2 = g.canvas(256, lh, new int[]{Gl.MARKS, Gl.PLAIN, Gl.PLAIN}, false); fresh = true; rim = new Rim(kw, kh); rimPic = new byte[kw * kh * 4];
    }
    /** The view has jumped: nothing of the old picture goes on. */
    public void cut() { fresh = true; cuts++; for (List<Rim.Loop> l : rims) l.clear(); }
    public Gl gl() { return g; }
    public void size(int w, int h) { this.w = w; this.h = h; hand.s = w / 540f; hand.high = 540f * h / w; }

    /** Sets the eye. fov is the angle across the narrower side. */
    /** Nothing closer to the eye than this is drawn. */
    public float near = .15f;
    public void camera(float[] e, float[] t, float fov, float roll) {
        System.arraycopy(e, 0, eye, 0, 3); float asp = w / (float) h, fy = asp < 1 ? 2 * (float) Math.atan(Math.tan(fov / 2) / asp) : fov; if (fy > 1.45f) fy = 1.45f; float n = near, f = 600; float[] m = V.look(e, t, roll), p = V.eyes(fy, asp, n, f); System.arraycopy(m, 0, view, 0, 16); V.mul4(p, m, vp); V.invert(vp, inv); B2 = 2 * n * f / (f - n); sx = p[0]; sy = p[5];
        float fx = t[0] - e[0], fz = t[2] - e[2], l = Math.max(.01f, V.hyp(fx, fz)); fwdx = fx / l; fwdz = fz / l; midX = t[0]; midZ = t[2];
        float a = look.sunTurn, y = look.sunHigh; sunDir[0] = V.sin(a) * V.cos(y); sunDir[1] = V.sin(y); sunDir[2] = V.cos(a) * V.cos(y); used = 0; list.clear();
    }
    /** Middle of the shadows: near the hero. */
    public void shadows(float x, float y, float z, float r) { float[] c = {x, y, z}, e = {x + sunDir[0] * 60, y + sunDir[1] * 60, z + sunDir[2] * 60}; V.mul4(r > 5 ? V.flat(r, 1, 140) : V.flat(r, 60 - 5 * r, 60 + 5 * r), V.look(e, c, 0), sm); }
    /** A place in the world to pixels: x, y, depth and how many pixels a metre takes there. False behind the eye. */
    public boolean spot(float x, float y, float z, float[] o) { float cw = vp[3] * x + vp[7] * y + vp[11] * z + vp[15]; if (cw < .1f) return false; o[0] = ((vp[0] * x + vp[4] * y + vp[8] * z + vp[12]) / cw * .5f + .5f) * w; o[1] = (.5f - (vp[1] * x + vp[5] * y + vp[9] * z + vp[13]) / cw * .5f) * h; o[2] = (vp[2] * x + vp[6] * y + vp[10] * z + vp[14]) / cw - .02f * B2 / (cw * Math.max(.1f, cw - .02f)); o[3] = h * .5f * sy / cw; return true; }
    /** How far in front of the eye a place is. */
    public float away(float x, float y, float z) { return vp[3] * x + vp[7] * y + vp[11] * z + vp[15]; }
    /** The way from the eye through a point of the picture. */
    public void ray(float px, float py, float[] o) { float a = px / w * 2 - 1, b = 1 - py / h * 2; float[] q = new float[4]; for (int r = 0; r < 4; r++) q[r] = inv[r] * a + inv[4 + r] * b + inv[8 + r] + inv[12 + r]; for (int i = 0; i < 3; i++) o[i] = q[i] / q[3] - eye[i]; V.unit(o, 0); }

    private Item item() { if (used == items.size()) items.add(new Item()); Item i = items.get(used++); list.add(i); return i; }
    private int kind = THING;
    /** What everything added from now on is. */
    public Paint as(int k) { kind = k; return this; }
    /** Adds something that stands still. */
    public void add(Body b, boolean shadow) { Item i = item(); i.b = b; i.bones = null; i.map = null; i.x = b.cx; i.y = b.cy; i.z = b.cz; i.loose = 0; i.shadow = shadow; i.kind = PLACE; }
    /** Adds something with bones; x, y, z is its middle. loose: how wildly it is painted. */
    public void add(Body b, float[] bones, float[] map, float x, float y, float z, float loose) { Item i = item(); i.b = b; i.bones = bones; i.map = map; i.x = x; i.y = y; i.z = z; i.loose = loose; i.shadow = true; i.kind = kind; }

    private boolean seen(Item i, float grow) { float r = i.b.reach * grow, cw = vp[3] * i.x + vp[7] * i.y + vp[11] * i.z + vp[15]; if (cw < -r) return false; float cx = vp[0] * i.x + vp[4] * i.y + vp[8] * i.z + vp[12], cy = vp[1] * i.x + vp[5] * i.y + vp[9] * i.z + vp[13]; float q = Math.max(cw, 0); return Math.abs(cx) < q + r * (sx + 1) && Math.abs(cy) < q + r * (sy + 1); }
    private static final float[] NOMAP = new float[16];
    private void bones(P p, Item i) { if (i.bones == null) return; g.set4v(p.b, i.bones.length / 4, i.bones); g.set4v(p.map, 4, i.map == null ? NOMAP : i.map); }
    /** How far everything that moves has gone since the last frame, so that strokes can go with it. */
    /** Where the parts of everybody in view are. */
    private void parts(List<Item> see) {
        nNow = 0; float s = 540f / w; for (Item i : see) { if (i.bones == null || i.kind != HER && i.kind != BEAST && i.kind != FOLK) continue; float[] m = i.b.mids(), b = i.bones; if (m == null) continue;
            for (int k = 0; k * 4 < m.length && k * 12 < b.length && nNow < PARTS; k++) { if (m[k * 4 + 3] < 1) continue; float a = m[k * 4], c = m[k * 4 + 1], d = m[k * 4 + 2]; int q = k * 12; if (!spot(b[q] * a + b[q + 1] * c + b[q + 2] * d + b[q + 3], b[q + 4] * a + b[q + 5] * c + b[q + 6] * d + b[q + 7], b[q + 8] * a + b[q + 9] * c + b[q + 10] * d + b[q + 11], part)) continue; pNow[nNow * 2] = part[0] * s; pNow[nNow * 2 + 1] = part[1] * s; kNow[nNow] = i.kind; wNow[nNow++] = i.id * 64 + k; } }
    }
    private final float[] part = new float[4];
    private void moved(List<Item> see) {
        frame++; java.util.Arrays.fill(moves, 0); for (int i = 0; i < 54; i++) moves[i * 12] = moves[i * 12 + 5] = moves[i * 12 + 10] = 1; int still = 0;
        for (Item i : see) {
            if (i.bones == null) { i.id = 54 + still++ % 200; continue; } Mover m = movers.get(i.bones);
            if (m == null) { m = new Mover(); m.id = 0; for (int s = 1; s < 54; s++) { Mover o = seats[s] == null ? null : movers.get(seats[s]); if (o == null || o.seen < frame - 2) { if (seats[s] != null) movers.remove(seats[s]); seats[s] = i.bones; m.id = s; break; } } if (m.id == 0) { i.id = 53; continue; } movers.put(i.bones, m); }
            else if (m.seen == frame - 1) turned(m.was, i.bones, moves, m.id * 12);
            System.arraycopy(i.bones, 0, m.was, 0, 12); m.seen = frame; i.id = m.id;
        }
    }
    /** o = now * (was turned back) */
    private static void turned(float[] a, float[] b, float[] o, int k) {
        float d = a[0] * (a[5] * a[10] - a[6] * a[9]) - a[1] * (a[4] * a[10] - a[6] * a[8]) + a[2] * (a[4] * a[9] - a[5] * a[8]); if (Math.abs(d) < 1e-9f) return; float[] v = {(a[5] * a[10] - a[6] * a[9]) / d, (a[2] * a[9] - a[1] * a[10]) / d, (a[1] * a[6] - a[2] * a[5]) / d, (a[6] * a[8] - a[4] * a[10]) / d, (a[0] * a[10] - a[2] * a[8]) / d, (a[2] * a[4] - a[0] * a[6]) / d, (a[4] * a[9] - a[5] * a[8]) / d, (a[1] * a[8] - a[0] * a[9]) / d, (a[0] * a[5] - a[1] * a[4]) / d};
        for (int r = 0; r < 3; r++) { for (int c = 0; c < 3; c++) o[k + r * 4 + c] = b[r * 4] * v[c] + b[r * 4 + 1] * v[3 + c] + b[r * 4 + 2] * v[6 + c]; o[k + r * 4 + 3] = b[r * 4 + 3] - (o[k + r * 4] * a[3] + o[k + r * 4 + 1] * a[7] + o[k + r * 4 + 2] * a[11]); }
    }
    /** Counts for checks. */
    public int drawnStrokes, drawnTris;

    /** Only what has been drawn by hand, on a dark ground. */
    public void frameFlat() { if (!up) return; g.into(-1); g.viewport(w, h); g.clear(.05f, .06f, .11f); g.blend(Gl.OVER); lines(wild, line, spr, w, h); front(); }
    private void front() { lines(over, line, spr, w, h); lines(letters, text, font, w, h); lines(top, line, spr, w, h); lines(topLetters, text, font, w, h); }
    private void full(P p) { g.bind(quad, new int[]{2}, 0, false); g.triangles(0, 3); }
    public void frame() {
        if (!up) return; ready(); drawnStrokes = total; drawnTris = 0; ArrayList<Item> see = new ArrayList<Item>(); int now = (int) Math.floor(time * 12); boolean step = now != tick || fresh; tick = now;
        for (Item i : list) { i.b.ready(g); i.far = V.len(i.x - eye[0], i.y - eye[1], i.z - eye[2]); }
        if (g.answer(rimPic) && cutsAsked == cuts) { nThen = nAsked; System.arraycopy(pAsked, 0, pThen, 0, nThen * 2); System.arraycopy(kAsked, 0, kThen, 0, nThen); System.arraycopy(wAsked, 0, wThen, 0, nThen); for (int k = 0; k < 3; k++) { List<Rim.Loop> l = rim.trace(rimPic, k); for (Rim.Loop q : l) Rim.fasten(q, pThen, kThen, nThen, k == 0 ? HER : k == 1 ? BEAST : FOLK); rims.set(k, l); } }
        // shadows
        g.blend(Gl.OFF); g.into(shadow[0]); g.viewport(SM, SM); g.clear(0, 0, 0); g.depth(true, true); for (int k = 0; k < 2; k++) { P p = k == 0 ? shade : shadeB; p.on(); for (Item i : list) if (i.shadow && (i.bones != null) == (k == 1)) { float x = sm[0] * i.x + sm[4] * i.y + sm[8] * i.z + sm[12], y = sm[1] * i.x + sm[5] * i.y + sm[9] * i.z + sm[13], r = i.b.reach * Math.abs(sm[0]) * 1.8f + i.b.reach * .03f; if (Math.abs(x) > 1 + r || Math.abs(y) > 1 + r) continue; bones(p, i); i.b.wash(g); } }
        // shapes
        for (Item i : list) if (seen(i, i.bones == null ? 1.05f : 1.3f)) see.add(i); moved(see); parts(see);
        java.util.Collections.sort(see, new java.util.Comparator<Item>() { public int compare(Item a, Item b) { boolean p = a.bones != null, q = b.bones != null; return p != q ? (p ? 1 : -1) : Float.compare(a.far, b.far); } });
        g.into(shapes[0]); g.viewport(gw, gh); g.clear(0, 0, 0); g.bindTexture(1, shadow[1]); g.bindTexture(0, none); g.depth(true, true); P was = null;
        for (Item i : see) { P p = gap[2] > 0 && i.kind != HER ? i.bones == null ? washG : washH : i.bones == null ? wash : washB; if (p != was) { p.on(); if (p.id2 >= 0) g.set4(p.id2, gw, gh, 0, 0); was = p; } bones(p, i); if (i.b.skin != null) g.bindTexture(0, i.b.skin.tex); g.set4(p.id, i.id, i.kind + 16 * Math.round(V.clamp(i.loose, 0, 1) * 15), i.b.skin != null ? 1 : 0, 0); i.b.wash(g); if (i.b.skin != null) g.bindTexture(0, none); drawnTris += i.b.nTris; }
        if (ground) { bedW.on(); g.bind(bed, new int[]{2}, 0, false); g.triangles(bedB, 0, BED * BED * 6); }
        // guide, the way shapes run
        g.depth(false, false); g.into(guide[0]); guideP.on(); g.setMatrix(guideP.iv, inv); g.set4(guideP.gs, gw, gh, uh * .5f, 0); g.set4(guideP.gho, ghost / 540, time, tick % 97, ghost >= 0 ? 1 : 0); g.bindTexture(0, shapes[1]); g.bindTexture(1, shapes[2]); g.bindTexture(2, shapes[3]); g.bindTexture(3, pal); full(guideP); g.mips(guide[1]);
        g.into(flow[0]); g.viewport(fw, fh); g.use(flowP.p); g.set4(flowP.gs, gw, gh, 0, 0); g.setMatrix(flowP.view, view); g.bindTexture(0, guide[1]); g.bindTexture(1, guide[2]); g.bindTexture(2, shapes[2]); g.bindTexture(3, shapes[3]); full(flowP);
        g.use(blurP.p); for (int k = 0; k < 2; k++) { int[] a = k == 0 ? flow : flow2, b = k == 0 ? flow2 : flow; g.into(b[0]); g.set4(blurP.gs, fw, fh, k == 0 ? 540f / gw / fw : 0, k == 0 ? 0 : 540f / gw / fh); g.bindTexture(0, a[1]); g.bindTexture(1, a[2]); full(blurP); }
        if (step) { g.into(mask[0]); g.viewport(kw, kh); g.use(maskP.p); g.set4(maskP.gs, kw, kh, 0, 0); g.bindTexture(0, shapes[1]); full(maskP); g.ask(mask[0], kw, kh); nAsked = nNow; cutsAsked = cuts; System.arraycopy(pNow, 0, pAsked, 0, nNow * 2); System.arraycopy(kNow, 0, kAsked, 0, nNow); System.arraycopy(wNow, 0, wAsked, 0, nNow); }
        // strokes go on, or are laid anew
        g.into(live2[0]); g.viewport(256, lh); g.use(liveP.p); g.setMatrix(liveP.vp, vp); g.setMatrix(liveP.iv, inv); g.set4(liveP.eye, eye[0], eye[1], eye[2], h); g.set4(liveP.tk, tick & 0xffff, step ? 1 : 0, glitch, fresh ? 1 : 0); g.set4(liveP.un, 540, uh, detail, 0); g.set4v(liveP.ly, 4, ly); g.set4v(liveP.lw, 4, swap(lw)); g.set4v(liveP.lj, 4, lj); g.set4v(liveP.mv, 162, moves);
        g.bindTexture(0, live[1]); g.bindTexture(1, guide[1]); g.bindTexture(2, flow[1]); g.bindTexture(3, flow[2]); g.bindTexture(4, shapes[3]); g.bindTexture(5, shapes[1]); full(liveP); int[] sw = live; live = live2; live2 = sw; fresh = false;
        // the painting
        g.into(canvas[0]); g.viewport(cw, ch); g.use(underP.p); g.bindTexture(0, guide[1]); full(underP); g.blend(Gl.OVER); g.use(strokeP.p); g.setMatrix(strokeP.vp, vp); g.set4(strokeP.eye, eye[0], eye[1], eye[2], h); g.set4(strokeP.un, 540, uh, 0, 0); g.bindTexture(0, live[1]); g.bindTexture(1, live[2]); g.bindTexture(2, live[3]); g.bindTexture(3, spr); g.bind(eight, new int[]{1}, 0, false);
        for (int i = 0; i < 4; i++) { g.set4(strokeP.la, ly[i * 4], LAY[i][0], LAY[i][1], LAY[i][3]); g.strips(8, (int) ly[i * 4 + 1]); }
        g.bindTexture(1, shapes[3]); lines(world, lineZ, spr, cw, ch); outlines(); lines(rimLines, line, spr, cw, ch); g.bindTexture(1, guide[1]); g.bindTexture(2, shapes[3]); lines(wild, lineW, spr, cw, ch);
        g.blend(Gl.OFF); g.into(-1); g.viewport(w, h); g.use(showP.p); g.set4(showP.fx, tear, duo, 0, 0); g.bindTexture(0, canvas[1]); full(showP); g.blend(Gl.OVER); front();
    }
    private final float[] lwo = new float[16];
    private float[] swap(float[] a) { for (int i = 0; i < 16; i += 4) { lwo[i] = a[i]; lwo[i + 1] = a[i + 1]; lwo[i + 2] = a[i + 2]; lwo[i + 3] = a[i + 3]; } return lwo; }
    /** The creature is as big as a hill: its edge is a horizon and gets no outline. */ public boolean vast; private final Lines rimLines = new Lines(); private static final int[] HERS = {0xf3e9d2, 0x0d0f1c}, HERS2 = {0xf3e9d2, 0xff3b2e, 0xd7f23a, 0x35e0d2}, BEASTS = {0xf3e9d2, 0xff3b2e, 0xff9a5a}, FOLKS = {0xf3e9d2, 0x0d0f1c, 0x0d0f1c};
    private void outlines() {
        rimLines.clear(); float s = w / 540f; java.util.Arrays.fill(slot, -1); for (int i = 0; i < nNow; i++) slot[wNow[i]] = i; for (int i = 0; i < nThen; i++) { int j = slot[wThen[i]]; gone[i * 2] = j < 0 ? Float.NaN : pNow[j * 2] - pThen[i * 2]; gone[i * 2 + 1] = j < 0 ? Float.NaN : pNow[j * 2 + 1] - pThen[i * 2 + 1]; }
        for (int k = 0; k < 3; k++) { List<Rim.Loop> l = rims.get(k); if (l.isEmpty() || k == 1 && vast) continue; for (Rim.Loop q : l) Rim.carry(q, gone); float t = Math.max(stir[k], glitch);
            float near = k == 0 && her[2] > 0 ? V.clamp(4.4f / her[2], .5f, 1) : 1; rim.draw(rimLines, l, s, (k == 1 ? 1.5f + 1.9f * t : (1.35f + 1.1f * t) * near) * rimWidth, k == 0 ? t > .5f ? HERS2 : HERS : k == 1 ? BEASTS : FOLKS, tick + k * 1000, k == 1 ? 2.2f + 4 * t : (1.1f + 2.4f * t) * near, 1 + (int) (2.4f * t), k == 1 ? .6f - .25f * t : .55f - .2f * t, t > .4f ? 6 * t * ((tick & 1) == 0 ? 1 : .3f) : 0); }
    }
    private void lines(Lines l, P p, int tex, int vw, int vh) { if (l.n == 0) return; int b = l.send(g); g.depth(false, false); g.use(p.p); g.set4(p.scr, 2f / w, 2f / h, 1f / vw, 1f / vh); g.bindTexture(0, tex); g.bind(b, Lines.KIND, 0, false); g.triangles(0, l.n / Lines.F); }
    /** Height of the bed of the sea; the same sum as in the shader. */
    public static float dune(float x, float z, float d) { float s = V.step(13, 42, Math.abs(x)); return d * s * (V.sin(x * .11 + 1.3 * Math.sin(z * .05)) + .7f * V.sin(z * .08 + x * .03) + 1.2f); }
    // letters and lines on top of everything
    public void topWrite(String q, float x, float y, float px, float where, int rgb) { topLetters.ink(rgb, 1); type.write(topLetters, q, x, y, px, where); }
    public void write(String q, float x, float y, float px, float where, int rgb, float a) { letters.ink(rgb, a); type.write(letters, q, x, y, px, where); }
    public void topLine(float x0, float y0, float x1, float y1, float width, int rgb) { top.ink(rgb, 1).seed(x0 + y1); top.straight(x0, y0, x1, y1, width, 0); }
    public void clearLines() { world.clear(); wild.clear(); over.clear(); letters.clear(); top.clear(); topLetters.clear(); }

    /** Twelve dry brush strokes: how much paint, and how light it is along each bristle. */
    private static byte[] brush() {
        int W = 256, H = 64, n = 12; byte[] o = new byte[W * H * n * 2]; java.util.Random r = new java.util.Random(3);
        for (int k = 0; k < n; k++) {
            float[] b = ramp(r, 26, H, 0, 1), end = ramp(r, 20, H, .60f, 1), st = ramp(r, 16, H, 0, .10f); float[][] g = new float[33][15]; for (float[] a : g) for (int i = 0; i < 15; i++) a[i] = r.nextFloat();
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                float u = x / (W - 1f), v = y / (H - 1f) * 2 - 1, gx = u * 13.99f, gy = y / 2f; int i = (int) gx, j = Math.min(31, (int) gy); float a = V.mix(V.mix(g[j][i], g[j][i + 1], gx - i), V.mix(g[j + 1][i], g[j + 1][i + 1], gx - i), gy - j), dry = b[y] * .75f + .25f * a;
                float al = V.step(0, .03f, u - st[y]) * V.step(0, .05f, end[y] - u) * V.step(0, .28f, dry + 1.05f - 1.15f * u * (.55f + .6f * (k % 3) / 2)); float e = 1 - (float) Math.pow(Math.abs(v + .10f * V.sin(u * 5 + k) * (k % 2)), 6); al *= V.step(0, .35f, e); int q = ((k * H + y) * W + x) * 2; o[q] = (byte) Math.round(al * 255); o[q + 1] = (byte) Math.round((.91f + .18f * b[y]) / 1.18f * 255);
            }
        }
        return o;
    }
    private static float[] ramp(java.util.Random r, int m, int n, float lo, float hi) { float[] a = new float[m + 1], o = new float[n]; for (int i = 0; i <= m; i++) a[i] = lo + (hi - lo) * r.nextFloat(); for (int i = 0; i < n; i++) { float x = i / (n - 1f) * (m - 1); int k = (int) x; o[i] = V.mix(a[k], a[k + 1], x - k); } return o; }
}
