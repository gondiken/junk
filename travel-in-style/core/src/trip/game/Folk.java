package trip.game;

import java.util.HashMap;
import java.util.Map;
import trip.gfx.Ink;

/**
 * Draws people. Everybody is made of strips of tape: the head is a pile of them (assets/folk.txt), the body a bundle, arms and legs are ribbons.
 * Nothing holds the pile together but its weight, so it leans, bounces and comes apart in the air. Sizes are in design points for somebody of size 1:
 * feet at 0, 0, up is negative.
 */
public final class Folk {
    static final int BLACK = 0x17132a, WHITE = 0xfbf7ea, THICK = 15;

    static final class Strip { float w, dx, w2, dx2; int c, c2; char on = ' '; }
    static final class Look { float size; int skin, shade, shoe; int[] coat, legs; Strip[] head; }
    private final Map<String, Look> looks = new HashMap<String, Look>();

    private static int hex(String s) { return Integer.parseInt(s, 16); }
    static int colour(char c, int skin, int shade) {
        switch (c) {
            case 'x': return skin; case 'z': return shade;
            case 'K': return 0x4b3a80; case 'E': return 0x6d7196; case 'e': return 0xa9afc6; case 'l': return 0xd3c9ee; case 'w': return WHITE;
            case 'y': return 0xffc21a; case 'o': return 0xff7a1a; case 'r': return 0xf0302f; case 's': return 0xff74b1; case 'S': return 0xd0206f;
            case 'P': return 0x6a35d0; case 'p': return 0x9a6cf5; case 'b': return 0x2f74ff; case 'B': return 0x1d4fd0; case 't': return 0x1fc7be; case 'T': return 0x10908c;
            case 'g': return 0x25b062; case 'G': return 0x138048; case 'n': return 0xb06a34; case 'N': return 0x7d4420;
            default: throw new IllegalArgumentException("no colour " + c);
        }
    }

    Folk(String text) {
        Look l = null; java.util.List<Strip> rows = null;
        for (String raw : text.split("\n")) {
            String q = raw.trim();
            if (q.isEmpty() || q.startsWith("#")) continue;
            String[] p = q.split("\\|");
            if (p.length == 5) {
                l = new Look();
                String[] a = p[0].trim().split(" "), s = p[1].trim().split(" ");
                l.size = Float.parseFloat(a[1]); l.skin = hex(s[0]); l.shade = hex(s[1]);
                l.coat = colours(p[2], l); l.legs = colours(p[3], l); l.shoe = colour(p[4].trim().charAt(0), 0, 0);
                looks.put(a[0], l);
                continue;
            }
            String[] w = q.split(" ");
            l.head = new Strip[w.length];
            for (int i = 0; i < w.length; i++) {
                Strip o = l.head[w.length - 1 - i] = new Strip();      // from the chin up
                String t = w[i]; int plus = t.indexOf('+');
                if (plus > 0) { float[] v = strip(t.substring(plus + 1)); o.w2 = v[0]; o.c2 = colour((char) v[1], l.skin, l.shade); o.dx2 = v[2]; t = t.substring(0, plus); }
                int c = t.indexOf(':'); if (c > 0) { o.on = t.charAt(c + 1); t = t.substring(0, c); }
                float[] v = strip(t); o.w = v[0]; o.c = colour((char) v[1], l.skin, l.shade); o.dx = v[2];
            }
        }
    }
    private static float[] strip(String t) { int s = t.indexOf('/'); String a = s < 0 ? t : t.substring(0, s); int n = a.length() - 1; return new float[]{Float.parseFloat(a.substring(0, n)), a.charAt(n), s < 0 ? 0 : Float.parseFloat(t.substring(s + 1))}; }
    private static int[] colours(String t, Look l) { String[] w = t.trim().split(" "); int[] o = new int[w.length]; for (int i = 0; i < o.length; i++) o[i] = colour(w[i].charAt(0), l.skin, l.shade); return o; }

    static int mix(int a, int b, float t) { int o = 0; for (int s = 0; s <= 16; s += 8) o |= Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t) << s; return o; }
    static int tint(int c, int light) { return light == 0xffffff ? c : (c >> 16 & 255) * (light >> 16 & 255) / 255 << 16 | (c >> 8 & 255) * (light >> 8 & 255) / 255 << 8 | (c & 255) * (light & 255) / 255; }

    // ---- Drawing ----------------------------------------------------------------------------------------------------------------------------------

    /** Without legs, for somebody whose legs are drawn elsewhere. */
    boolean half;
    private Ink ink; private float ox, oy, s, alpha; private int light;
    private void set(Ink i, float x, float y, float s, int light, float a) { ink = i; ox = x; oy = y; this.s = s; this.light = light; alpha = a; }
    private void bar(float x, float y, float w, float h, float r, int c) { ink.bar(ox + x * s, oy + y * s, w * s, h * s, r * s, 0, tint(c, light), alpha); }
    private final float[] pt = new float[10];
    private void path(float r, int n, float... v) { for (int i = 0; i < n; i++) { pt[i * 2] = ox + v[i * 2] * s; pt[i * 2 + 1] = oy + v[i * 2 + 1] * s; } ink.bent(pt, n, r * s); }
    private void bands(int[] c, float w, float dim) { float t = w * c.length * s; for (int i = 0; i < c.length; i++) ink.band((i + 0.5f) * w * s - t / 2, (w - 1.6f) * s, tint(dim > 0 ? mix(c[i], BLACK, dim) : c[i], light), alpha); }

    boolean goat(String n) { return n.equals("goat"); }
    float size(String n) { return looks.get(n).size; }
    /** How high a head is, from chin to top. */
    float high(String n) { return looks.get(n).head.length * THICK + 14; }
    /** Where the chin is above the feet. */
    static float chin(World.Body b) { return b.sit ? 238 : 270; }

    /**
     * The pile, chin at x, y. f looks right (1), left (-1) or ahead (0); shear pushes each strip further than the one below, gap parts them.
     */
    /** How much of the pile is laid already, 0 to 1. */
    private float made = 1;
    private void pile(Look l, float x, float y, float f, String mood, float open, boolean blink, float shear, float gap, float wave, float t) {
        float yy = y;
        boolean wow = mood.equals("wow"), sad = mood.equals("sad"), glad = mood.equals("glad");
        boolean eyed = false;
        for (int j = 0; j < l.head.length; j++) {
            Strip q = l.head[j];
            float h = THICK, in = made >= 1 ? 1 : Math.max(0, Math.min(1, (made - 0.35f - 0.45f * j / l.head.length) / 0.2f)); if (in <= 0) break;
            boolean eyes = q.on == 'e' || q.on == 'g' || q.on == 'q' || q.on == 'j', mouth = q.on == 'm';
            if (mouth) h = Math.max(THICK * (wow ? 2.0f : glad ? 1.55f : 1.1f), THICK * (1 + 1.3f * open));
            if (eyes) h = THICK * (wow ? 2.4f : 1.85f);
            float cx = x + (1 - in) * (1 - in) * (j % 2 == 0 ? 190 : -190) + shear * j + wave * (float) Math.sin(j * 0.62f + t * 8), dx = q.dx * f, mid = yy - h / 2;
            if (q.w2 > 0) bar(cx + q.dx2 * (f == 0 ? 0 : f), mid, q.w2, h - 1.6f, 3, q.c2);
            bar(cx + dx, mid, q.w, h - 1.6f, 3, q.c);
            float at = cx + f * 17;
            if (mouth) {
                float w = wow ? 26 : glad ? 52 : sad ? 28 : 36, o = Math.max(open, wow ? 1 : glad ? 0.55f : 0);
                if (o < 0.12f) bar(at, mid + (sad ? 3 : 0), w, 5, 2, BLACK);
                else { bar(at, mid, w * (1 - 0.25f * open), h - 5, 5, BLACK); if (glad || open > 0.5f && !wow) bar(at, mid - h / 2 + 5.5f, w * (1 - 0.25f * open) - 6, 5, 1, WHITE); }
            }
            if (eyes) {
                eyed = true;
                for (int d = -1; d <= 1; d += 2) {
                    float ex = at + d * 22;
                    if (q.on == 'q') { bar(ex, mid, 40, h - 6, 7, BLACK); bar(ex + 8, mid - 5, 9, 4, 1, WHITE); continue; }
                    if (q.on == 'g' || q.on == 'j' && d == 1) { bar(ex, mid, 39, h + 5, 9, q.on == 'j' ? 0xffc21a : WHITE); bar(ex, mid, 29, h - 4, 6, q.c); }
                    if (blink) bar(ex, mid + 2, 17, 4.5f, 2, BLACK);
                    else if (glad) { bar(ex, mid - 3, 17, 5, 2, BLACK); bar(ex - 7.5f, mid + 1.5f, 5, 9, 2, BLACK); bar(ex + 7.5f, mid + 1.5f, 5, 9, 2, BLACK); }
                    else { float eh = (h - 6) * (sad ? 0.62f : 1); bar(ex, mid + (h - 6 - eh) / 2, 13, eh, 5, BLACK); bar(ex + 3 * f, mid - eh / 2 + 6 + (h - 6 - eh) / 2, 5, 5, 2, WHITE); }
                }
                if (q.on == 'g' || q.on == 'q') bar(at, mid - 1, 10, 4, 1, q.on == 'q' ? BLACK : WHITE);
            }
            yy -= h + gap + (wow && eyed ? 2.5f : 0);
        }
    }

    /** Only the head, with a bit of collar: x, y is its middle, s 1 makes it about 150 high. */
    void portrait(Ink ink, String n, float x, float y, float s, float a, int over, String mood) {
        Look l = looks.get(n);
        float h = l.head.length * THICK + 14, k = s * 150 / Math.max(200, h + 24);
        set(ink, x, y + (h + 22) / 2 * k, k, 0xffffff, a);
        Look q = l;
        if (over >= 0) { q = new Look(); q.head = new Strip[l.head.length]; for (int i = 0; i < q.head.length; i++) { Strip o = q.head[i] = new Strip(), p = l.head[i]; o.w = p.w; o.dx = p.dx; o.c = o.c2 = over; o.w2 = p.w2; o.dx2 = p.dx2; } q.coat = new int[]{over}; }
        float w = 17 * l.coat.length; for (int i = 0; i < l.coat.length; i++) bar(-w / 2 + (i + 0.5f) * 17, -7, 15.4f, 16, 2, over >= 0 ? over : l.coat[i]);
        made = 1; pile(q, 3, -18, 1, mood, 0, false, 0, 0, 0, 0);
    }

    private float ex, ey;
    /** Where an elbow goes between a shoulder and a hand; side says to which side it bends. */
    private void elbow(float sx, float sy, float hx, float hy, float side) {
        float dx = hx - sx, dy = hy - sy, d = Math.max(1, (float) Math.hypot(dx, dy)), l = 56, o = (float) Math.sqrt(Math.max(0, l * l - Math.min(l * 2, d) * Math.min(l * 2, d) / 4));
        ex = (sx + hx) / 2 - dy / d * o * side; ey = (sy + hy) / 2 + dx / d * o * side;
    }
    private void arm(Look l, float sx, float sy, float hx, float hy, float side, boolean back) {
        elbow(sx, sy, hx, hy, side);
        path(22, 3, sx, sy, ex, ey, hx, hy);
        int c = l.coat[0];
        ink.band(0, 24 * s, tint(mix(c, BLACK, 0.55f), light), alpha);
        ink.band(0, 18 * s, tint(back ? mix(c, BLACK, 0.28f) : c, light), alpha);
        bar(hx, hy, 27, 27, 9, back ? l.shade : l.skin);
    }
    private void leg(Look l, float x0, float y0, float kx, float ky, float fx, float fy, boolean back) {
        path(28, 3, x0, y0, kx, ky, fx, fy);
        bands(l.legs, 15, back ? 0.30f : 0);
        bar(fx + 15, fy + 6, 62, 17, 4, back ? mix(l.shoe, BLACK, 0.30f) : l.shoe);
    }

    /** Somebody with everything on: feet at x, y. */
    void draw(Ink ink, World.Body b, String name, float x, float y, float size, float time, int light) {
        Look l = looks.get(name);
        set(ink, x, y, size * l.size, light, b.shown);
        if (goat(name) && !b.sit) { goat(l, b, time); return; }
        float t = time + b.phase, breath = 1.6f * (float) Math.sin(t * 2.1f), bend = b.bend, air = b.air;
        boolean seat = b.sit && !b.dance;
        float hx = seat ? -30 : 0, hip = seat ? -122 : -142 + (b.dance ? 8 * (float) Math.abs(Math.sin(b.beat * Math.PI)) : 0);
        float face = Math.abs(b.face) < 0.35f ? 0 : b.face < 0 ? -1 : 1;
        float f = b.side || b.mood.equals("sad") || b.mood.equals("wow") ? b.face : b.glance;
        // Legs first; those of whoever sits point the way the bus goes.
        if (half) { }
        else if (seat) {
            float kick = b.act != null && b.act.equals("cheer") ? 26 * (float) Math.sin(time * 11 + b.phase) : 0, lift = air * 34;
            for (int i = 0; i < 2; i++) {
                float w = b.idle(i, time) + kick * (i == 0 ? 1 : -1) + air * (26 * (float) Math.sin(t * 3 + i * 2.2f) + 18), k = 52 + i * 6;
                leg(l, hx - 6, hip + 8 + i * 4 - lift * 0.2f, k, hip + 2 + i * 7 - lift * (0.6f + 0.4f * i), k - 6 + w, -14 - Math.abs(w) * 0.22f - lift * 1.4f, i == 0);
            }
        } else {
            float go = b.walk, st = (float) Math.sin(b.stride);
            for (int i = 0; i < 2; i++) {
                float q = i == 0 ? st : -st, up = Math.max(0, (float) Math.cos(b.stride) * (i == 0 ? 1 : -1)) * go;
                float fx = -20 + i * 26 + q * 40 * go, fy = -14 - up * 26;
                if (b.dance) { fx = -26 + i * 40 + 10 * (float) Math.sin(b.beat * Math.PI + i * 2.5f); fy = -14 - 24 * Math.max(0, (float) Math.sin(b.beat * Math.PI + i * Math.PI)); }
                leg(l, hx - 10 + i * 20, hip, (hx - 10 + i * 20 + fx) / 2 + 8 * go + (b.dance ? 10 : 2), hip / 2 + fy / 2, fx, fy, i == 0);
            }
        }
        made = b.made; if (made <= 0.02f) return;
        float top = hip - 110 * Math.min(1, made * 3) - breath, sx = hx + bend, sy = top + 20;
        arm(l, sx - 6 + 14 * face, sy, sx + b.hand[2], sy + b.hand[3], face < 0 ? -1 : 1, true);
        path(60, 3, hx, hip + 16, hx + bend * 0.30f, hip - 48, hx + bend, top);
        bands(l.coat, 17, 0);
        bar(hx + bend, top - 3, 36, 16, 2, l.shade);
        float open = b.talking ? 0.5f + 0.5f * (float) Math.sin(b.flap * 21) : 0; if (b.talking && Math.sin(b.flap * 5.3f) > 0.75f) open = 0;
        String m = b.mood.equals("talk") ? "calm" : b.mood;
        boolean horn = b.trumpet && (b.dance ? b.role == World.HORN : b.act != null && b.act.equals("play"));
        if (horn) open = 0;
        if (horn || b.act != null && b.act.equals("play")) m = "blink";
        // The pile leans on, and is a little late with everything the body does.
        pile(l, hx + bend + 4 * f, top - 10, f, m, open, b.blink < 0 || m.equals("blink"), b.shear + (m.equals("sad") ? 1.1f * f : 0), b.gap, b.wave, time);
        arm(l, sx + 6 * face, sy, sx + b.hand[0], sy + b.hand[1], face < 0 ? -1 : 1, false);
        if (horn) trumpet(b, sx + b.hand[0], sy + b.hand[1], time); else if (b.act != null && b.act.equals("read")) { float q = Math.min(1, b.acted * 5); for (int i = 0; i < 4; i++) bar(sx + b.hand[0] - 10, sy + b.hand[1] - 34 + i * 13, 92 * q, 11.4f, 2, i % 2 == 0 ? WHITE : 0xffc21a); }
    }
    /** Up and over whoever sits next to him. */
    private void trumpet(World.Body b, float hx, float hy, float time) {
        float f = b.face < 0 ? -1 : 1;
        ink.turn(-f * (0.95f + 0.06f * (float) Math.sin(time * 9)), ox + (hx - f * 24) * s, oy + hy * s);
        for (int i = 0; i < 3; i++) bar(hx + f * (22 + i * 3), hy - 8 + i * 9, 92 + i * 4, 7.5f, 2, i == 1 ? 0xff7a1a : 0xffc21a);
        for (int i = 0; i < 4; i++) bar(hx + f * (72 + i * 10), hy + 1, 9, 30 + i * 13, 2, i % 2 == 0 ? 0xffc21a : 0xff7a1a);
        ink.undo();
    }
    /** The goat on her own four feet. */
    private void goat(Look l, World.Body b, float time) {
        float f = b.face < 0 ? -1 : 1, st = (float) Math.sin(b.stride), up = b.dance ? 20 * (float) Math.abs(Math.sin(b.beat * Math.PI)) : 0;
        for (int i = 0; i < 4; i++) { float x = f * (-84 + i * 46 + (i > 1 ? 24 : 0)), w = (i % 2 == 0 ? st : -st) * 26 * b.walk; path(5, 2, x, -90 - up, x + w, -10); bands(new int[]{i % 2 == 0 ? 0xd3c9ee : WHITE, 0xa9afc6}, 9, i % 2 == 0 ? 0.25f : 0); bar(x + w + 4 * f, -7, 24, 13, 3, l.shoe); }
        for (int i = 0; i < 6; i++) bar(f * (-8 + (i == 0 ? 6 : 0)), -84 - up - i * 13.5f, 190 - Math.abs(i - 3) * 8, 12, 4, i % 2 == 0 ? WHITE : 0xd3c9ee);
        path(12, 3, -f * 98, -140 - up, -f * 120, -160 - up, -f * (118 + 10 * (float) Math.sin(time * 7)), -186 - up); ink.band(0, 12 * s, tint(WHITE, light), alpha);
        path(10, 2, f * 70, -120 - up, f * 96, -176 - up); bands(new int[]{WHITE, 0xd3c9ee, WHITE}, 14, 0);
        float open = b.talking ? 0.5f + 0.5f * (float) Math.sin(b.flap * 17) : 0;
        pile(l, f * 100, -172 - up, f, b.mood.equals("talk") ? "calm" : b.mood, open, b.blink < 0, b.shear, b.gap, b.wave, time);
    }
}
