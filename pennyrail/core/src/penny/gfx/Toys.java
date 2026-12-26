package penny.gfx;

import java.util.HashMap;
import java.util.Map;
import penny.gfx.Mesh.Rib;

/** Every loose tin part: engines, wagons, keys, houses, discs. Lengths in cells; cars run along +x and stand on y = 0. */
public final class Toys {
    public static final int ENGINES = 8, WAGONS = 8, KEYS = 8;
    /** The trains' colours: star, moon, clover, anchor, crown, bell. */
    public static final float[][] TINT = {
        {.89f, .27f, .19f}, {.20f, .42f, .74f}, {.27f, .60f, .33f}, {.97f, .93f, .84f}, {.55f, .32f, .62f}, {.27f, .25f, .27f}};
    static final float LE = .78f, LW = .625f, HW = .185f;
    private final Map<String, float[]> parts = new HashMap<String, float[]>();
    /** The little signs of the first layouts. */
    public final Mesh[] words = new Mesh[15];
    private final Mesh[] engines = new Mesh[ENGINES], wagons = new Mesh[WAGONS], keys = new Mesh[KEYS], emblems = new Mesh[6], masters = new Mesh[6], signs = new Mesh[6];
    public final Mesh windup = new Mesh(), house = new Mesh(), houseTop = new Mesh(), gate = new Mesh(), post = new Mesh(), stop = new Mesh(), spot = new Mesh(),
        mouth = new Mesh(), burst = new Mesh(), token = new Mesh(), tokenDone = new Mesh(), rim = new Mesh(), goldStar = new Mesh(), greyStar = new Mesh(), back = new Mesh(), sign = new Mesh(), bell = new Mesh(),
        needWagon = new Mesh(), dot = new Mesh(), sheet = new Mesh(), table = new Mesh(), wings = new Mesh(), fins = new Mesh();
    public final Mesh[] numbers = new Mesh[10];

    public Toys(String list) {
        for (String l : list.trim().split("\n")) {
            String[] t = l.trim().split(" ");
            float x = Float.parseFloat(t[1]), y = Float.parseFloat(t[2]), w = Float.parseFloat(t[3]), h = Float.parseFloat(t[4]);
            // Half a pixel inside, so that neighbours on the sheet never show.
            parts.put(t[0], new float[] {(x + 1) / 2048, (y + 1) / 2048, (x + w - 1) / 2048, (y + h - 1) / 2048});
        }
        for (int i = 0; i < 6; i++) {
            emblems[i] = new Mesh().plate(0, 0, 0, 1, 28, part("emblem" + i), true);
            signs[i] = new Mesh().plate(0, .02f, 0, 1, 32, part("emblem" + i), true)
                .turned(0, 0, 0, 0, new float[] {.98f, .02f, 1.03f, .045f, 1.09f, .02f, 1.09f, -.03f, 1.0f, -.06f, 0, -.06f}, 28, part("brass"));
            float[] r = Stage.people(part("master" + i));
            masters[i] = new Mesh().quad(Mesh.v(-.5f, 1.75f, 0), Mesh.v(.5f, 1.75f, 0), Mesh.v(.5f, 0, 0), Mesh.v(-.5f, 0, 0), r)
                .quad(Mesh.v(.5f, 1.75f, -.02f), Mesh.v(-.5f, 1.75f, -.02f), Mesh.v(-.5f, 0, -.02f), Mesh.v(.5f, 0, -.02f), new float[] {r[2], r[1], r[0], r[3]});
        }
        small();
    }

    public float[] part(String n) {
        float[] r = parts.get(n);
        if (r == null) throw new IllegalArgumentException(n);
        return r;
    }

    private static float[] some(float[] r, float u0, float v0, float u1, float v1) {
        return new float[] {r[0] + (r[2] - r[0]) * u0, r[1] + (r[3] - r[1]) * v0, r[0] + (r[2] - r[0]) * u1, r[1] + (r[3] - r[1]) * v1};
    }

    public Mesh emblem(int i) {
        return emblems[i];
    }

    public Mesh sign(int i) {
        return signs[i];
    }

    public Mesh master(int i) {
        return masters[i];
    }

    public Mesh engine(int i) {
        if (engines[i] == null) engines[i] = makeEngine(i);
        return engines[i];
    }

    public Mesh wagon(int i) {
        if (wagons[i] == null) wagons[i] = makeWagon(i);
        return wagons[i];
    }

    public Mesh key(int i) {
        if (keys[i] == null) keys[i] = makeKey(i);
        return keys[i];
    }

    /** Height of the roof where the emblem lies, and how far forward. */
    public static float roof(int engine) {
        return new float[] {.475f, .475f, .46f, .485f, .475f, .455f, .475f, .47f}[engine];
    }

    public static float roofAt(int engine) {
        return new float[] {-.20f, 0, -.12f, 0, -.21f, -.13f, -.20f, -.13f}[engine];
    }

    public static float wagonRoof(int w) {
        return new float[] {.43f, .43f, .47f, .45f, .385f, .44f, .43f, .43f}[w];
    }

    private void wheels(Mesh m, float len, float rad) {
        float[] ink = part("ink"), steel = part("steel");
        for (int s = -1; s <= 1; s += 2)
            for (int k = -1; k <= 1; k += 2) {
                float x = k * len * .29f, z = s * .145f;
                m.turned(x, rad, z, 2, s > 0 ? new float[] {0, .035f, rad * .35f, .036f, rad * .4f, .022f, rad * .8f, .022f, rad * .86f, .034f, rad, .03f, rad, 0, rad * 1.18f, -.004f, rad * 1.18f, -.016f, 0, -.016f}
                    : new float[] {0, .016f, rad * 1.18f, .016f, rad * 1.18f, .004f, rad, 0, rad, -.03f, rad * .86f, -.034f, rad * .8f, -.022f, rad * .4f, -.022f, rad * .35f, -.036f, 0, -.035f}, 16, steel);
            }
        m.box(-len * .43f, rad * .9f, -.12f, len * .43f, rad * 1.7f, .12f, ink);
        // Couplings: a hook bent from the frame.
        m.box(-len * .5f - .035f, rad * 1.05f, -.022f, len * .5f + .035f, rad * 1.35f, .022f, steel);
    }

    /** A box-like body with softly bent ends; front and back close it. */
    private void shell(Mesh m, float x0, float x1, float half, float low, float high, float sq, float u0, float u1, float[] wrap, float[] front, float[] back) {
        float b = .022f;
        Rib a = new Rib(x0, half - b, low, high - b, sq, u0), z = new Rib(x1, half - b, low, high - b, sq, u1);
        m.body(new Rib[] {a, new Rib(x0 + b * .4f, half - b * .3f, low, high - b * .3f, sq, u0), new Rib(x0 + b * 1.3f, half, low, high, sq, u0 + (u1 - u0) * .03f),
            new Rib(x1 - b * 1.3f, half, low, high, sq, u1 - (u1 - u0) * .03f), new Rib(x1 - b * .4f, half - b * .3f, low, high - b * .3f, sq, u1), z}, wrap);
        if (back != null) m.cap(a, back, false);
        if (front != null) m.cap(z, front, true);
    }

    /** A roof plate that stands over the walls a little, with a rolled edge. */
    private void lid(Mesh m, float x0, float x1, float half, float y, float rise, float[] r) {
        m.body(new Rib[] {new Rib(x0, half, y, y + rise, .35f, .0f), new Rib(x1, half, y, y + rise, .35f, 1)}, r);
        m.cap(new Rib(x0, half, y, y + rise, .35f, 0), r, false);
        m.cap(new Rib(x1, half, y, y + rise, .35f, 0), r, true);
        for (int s = -1; s <= 1; s += 2)
            m.wire(new float[][] {{x0, y + .003f, s * half}, {x1, y + .003f, s * half}}, .011f, 6, part("brass"), false);
    }

    private void stack(Mesh m, float x, float y, float h, float r, float[] c) {
        m.turned(x, y, 0, 0, new float[] {r * 1.35f, 0, r, .02f, r * .86f, h * .72f, r * 1.0f, h * .8f, r * 1.42f, h * .86f, r * 1.42f, h, r * 1.05f, h, r * .9f, h * .84f, 0, h * .8f}, 18, c);
    }

    private void dome(Mesh m, float x, float y, float h, float r, float[] c) {
        m.turned(x, y, 0, 0, new float[] {r * 1.25f, 0, r, h * .14f, r, h * .55f, r * .86f, h * .8f, r * .5f, h * .95f, 0, h}, 18, c);
    }

    private Mesh makeEngine(int i) {
        Mesh m = new Mesh();
        float[] w = part("engine" + i), f = part("face" + i), t = part("tail0"), ink = part("ink"), brass = part("brass"), red = part("red"), steel = part("steel");
        // The upper part of a wrap's roof band, as plain metal in the train's colour.
        float e = LE / 2, low = .1f;
        wheels(m, LE, .075f);
        m.box(-e, .1f, -.175f, e, .125f, .175f, ink);
        for (int s = -1; s <= 1; s += 2) for (int k = -1; k <= 1; k += 2)
            m.turned(k * e, .13f, s * .11f, 1, k > 0 ? new float[] {.016f, -.02f, .016f, .022f, .036f, .024f, .032f, .036f, 0, .04f} : new float[] {0, -.04f, .032f, -.036f, .036f, -.024f, .016f, -.022f, .016f, .02f}, 12, steel);
        if (i == 0 || i == 4 || i == 6) {
            float bh = i == 4 ? .345f : .365f;
            Rib nose = new Rib(e - .02f, .148f, low, bh, 0, 0);
            m.body(new Rib[] {new Rib(-.06f, .16f, low, bh + .01f, 0, i == 4 ? .62f : .56f), new Rib(e - .05f, .16f, low, bh + .01f, 0, .01f), new Rib(e - .028f, .157f, low, bh + .006f, 0, .005f), nose}, w);
            m.cap(nose, f, true);
            shell(m, -e + .01f, -.03f, HW, low, .415f, .8f, 1, i == 4 ? .66f : .62f, w, some(f, .3f, .1f, .35f, .15f), t);
            lid(m, -e - .015f, .0f, HW + .02f, .405f, .06f, some(w, .66f, .1f, .98f, .9f));
            if (i == 0) {
                stack(m, e - .11f, bh, .16f, .042f, ink);
                dome(m, .1f, bh - .005f, .085f, .05f, brass);
                m.turned(e - .02f, bh + .02f, 0, 1, new float[] {0, -.03f, .03f, -.03f, .036f, .02f, .028f, .028f, 0, .03f}, 14, brass);
            } else if (i == 4) {
                stack(m, e - .1f, bh, .27f, .032f, ink);
                for (float q = .06f; q < .24f; q += .07f) m.turned(e - .1f, bh + q, 0, 0, new float[] {.036f, 0, .042f, .008f, .036f, .016f}, 14, brass);
                dome(m, .09f, bh - .005f, .12f, .042f, brass);
            } else {
                stack(m, e - .12f, bh, .12f, .05f, red);
                dome(m, .08f, bh - .005f, .07f, .055f, brass);
                // The plough: two bent blades meeting in front.
                for (int s = -1; s <= 1; s += 2) {
                    float[][][] p = new float[6][7][], uv = new float[6][7][];
                    for (int j = 0; j < 6; j++) for (int k = 0; k < 7; k++) {
                        float a = j / 5f, b = k / 6f;
                        p[j][k] = Mesh.v(e + .13f - .15f * b - .05f * (float) Math.sin(a * 2.6f), .035f + .2f * a, s * (.2f * b));
                        uv[j][k] = Mesh.v(part("stripes")[0] + (part("stripes")[2] - part("stripes")[0]) * (s > 0 ? b : 1 - b), part("stripes")[3] + (part("stripes")[1] - part("stripes")[3]) * a);
                    }
                    m.grid(p, uv, s > 0);
                    m.grid(p, uv, s < 0);
                }
            }
        } else if (i == 1) {
            shell(m, -e + .01f, e - .01f, HW, low, .415f, .72f, 0, 1, w, f, f);
            lid(m, -e + .0f, e - .0f, HW + .012f, .4f, .035f, some(w, 0, .1f, 1, .9f));
            lid(m, -.27f, .27f, .1f, .43f, .04f, some(w, .1f, .3f, .9f, .7f));
            m.wire(new float[][] {{-.18f, .46f, 0}, {-.3f, .57f, 0}, {-.4f, .66f, 0}}, .009f, 6, steel, false);
            m.turned(-.41f, .665f, 0, 2, new float[] {0, -.012f, .022f, -.012f, .022f, .012f, 0, .012f}, 10, brass);
            stripe(m, e);
        } else if (i == 2 || i == 7) {
            boolean moon = i == 7;
            int n = 16;
            Rib[] r = new Rib[n + 2];
            float back = -e + .01f, front = e + (moon ? .06f : .03f);
            r[0] = new Rib(back, moon ? .13f : .15f, low, moon ? .34f : .38f, .3f, 0);
            r[1] = new Rib(back + .04f, moon ? .16f : .182f, low, moon ? .40f : .44f, moon ? 0 : .3f, .05f);
            for (int k = 0; k < n; k++) {
                float a = k / (n - 1f), x = -.04f + (front + .04f) * a, q = (float) Math.sqrt(Math.max(0, 1 - Math.pow(a, moon ? 1.9 : 2.4)));
                r[k + 2] = new Rib(x, Math.max(.004f, (moon ? .175f : .185f) * q), low + (moon ? .12f * (1 - q) : 0), Math.max(low + (moon ? .125f : .01f), low + (moon ? .02f : 0) + (moon ? .33f : .345f) * (float) Math.pow(Math.max(q, .001f), moon ? 1 : .8f)), moon ? 0 : .3f, .5f + .5f * a);
            }
            m.body(r, w);
            m.cap(r[0], moon ? part("tail1") : t, false);
            if (moon) {
                for (int s = -1; s <= 1; s++) {
                    float[] a = {-.13f, .3f, s * .12f}, b = {-e + .02f, .3f, s * .12f}, c = {-e - .05f, s == 0 ? .6f : .2f, s * .25f}, d = {-e + .06f, s == 0 ? .56f : .22f, s * .235f};
                    if (s == 0) { a[1] = b[1] = .42f; }
                    m.quad(b, a, d, c, red);
                    m.quad(a, b, c, d, red);
                }
                dome(m, .1f, .41f, .1f, .075f, part("cream"));
                m.turned(-e, .24f, 0, 1, new float[] {.06f, -.05f, .1f, -.06f, .075f, .01f}, 16, brass);
            } else {
                m.quad(Mesh.v(-e + .03f, .56f, 0), Mesh.v(-.05f, .43f, 0), Mesh.v(-.05f, .40f, 0), Mesh.v(-e + .03f, .40f, 0), red);
                m.quad(Mesh.v(-.05f, .43f, 0), Mesh.v(-e + .03f, .56f, 0), Mesh.v(-e + .03f, .40f, 0), Mesh.v(-.05f, .40f, 0), red);
                m.turned(e - .03f, .27f, 0, 1, new float[] {.05f, -.02f, .052f, .03f, .036f, .045f, 0, .05f}, 16, brass);
            }
        } else if (i == 3) {
            shell(m, .1f, e - .01f, .15f, low, .315f, .45f, .67f, 1, w, f, null);
            shell(m, -e + .01f, -.1f, .15f, low, .315f, .45f, 0, .33f, w, null, f);
            shell(m, -.14f, .14f, HW, low, .425f, .75f, .335f, .665f, w, some(f, 0, .1f, 1, .5f), some(f, 0, .1f, 1, .5f));
            lid(m, -.165f, .165f, HW + .02f, .415f, .06f, some(w, .34f, .1f, .66f, .9f));
            for (int s = -1; s <= 1; s += 2) {
                m.wire(new float[][] {{s * .27f, .32f, -.08f}, {s * .2f, .42f, -.08f}, {s * .27f, .52f, -.1f}, {s * .27f, .52f, .1f}, {s * .2f, .42f, .08f}, {s * .27f, .32f, .08f}}, .009f, 6, red, false);
                m.box(s * .27f - .012f, .515f, -.14f, s * .27f + .012f, .533f, .14f, steel);
            }
        } else {
            shell(m, -e + .01f, .19f, HW, low, .425f, .72f, 0, .78f, w, null, t);
            Rib a = new Rib(.17f, HW - .004f, low, .42f, .72f, .74f), b = new Rib(.27f, HW - .005f, low, .335f, .7f, .86f), c = new Rib(e - .03f, .172f, low, .315f, .6f, .97f), d = new Rib(e - .005f, .155f, low, .29f, .55f, 1);
            m.body(new Rib[] {a, b, c, d}, w);
            m.cap(d, f, true);
            for (int k = 0; k < 3; k++) m.turned(-.28f + k * .15f, .418f, 0, 0, new float[] {.06f, 0, .06f, .02f, .045f, .024f, .04f, .012f, 0, .012f}, 16, steel);
            for (int s = -1; s <= 1; s += 2) m.turned(.2f, .425f, s * .1f, 1, new float[] {0, -.05f, .012f, -.05f, .014f, .03f, .03f, .07f, 0, .06f}, 10, brass);
        }
        return m;
    }

    private void stripe(Mesh m, float e) {
        for (int k = -1; k <= 1; k += 2) m.box(k * e - .014f, .085f, -.15f, k * e + .014f, .12f, .15f, part("red"));
    }

    private Mesh makeWagon(int i) {
        Mesh m = new Mesh();
        float[] w = part("wagon" + i), t = part("tail0"), r1 = part("tail1"), ink = part("ink"), brass = part("brass");
        float e = LW / 2, low = .1f;
        wheels(m, LW, .07f);
        m.box(-e, .095f, -.17f, e, .118f, .17f, ink);
        float[] lid = some(w, .02f, .1f, .98f, .9f);
        if (i == 0 || i == 6) {
            shell(m, -e + .01f, e - .01f, HW - .003f, low, .385f, .75f, 0, 1, w, t, t);
            lid(m, -e, e, HW + .014f, .375f, .05f, lid);
            if (i == 0) for (int k = -1; k <= 1; k += 2) dome(m, k * .21f, .42f, .03f, .024f, brass);
            else stack(m, -.2f, .41f, .09f, .02f, ink);
        } else if (i == 1) {
            shell(m, -e + .01f, e - .01f, HW - .003f, low, .37f, .85f, 0, 1, w, t, t);
            lid(m, -e, e, HW + .014f, .365f, .058f, lid);
        } else if (i == 2) {
            Rib a = new Rib(-e + .015f, .12f, .11f, .37f, 0, 0), b = new Rib(e - .015f, .12f, .11f, .37f, 0, 1);
            m.body(new Rib[] {a, new Rib(-e + .035f, .16f, .1f, .405f, 0, .03f), new Rib(-e + .06f, .17f, .1f, .415f, 0, .06f), new Rib(e - .06f, .17f, .1f, .415f, 0, .94f), new Rib(e - .035f, .16f, .1f, .405f, 0, .97f), b}, w);
            m.cap(a, r1, false).cap(b, r1, true);
            m.turned(0, .405f, 0, 0, new float[] {.125f, -.02f, .115f, .03f, .1f, .05f, 0, .056f}, 24, brass);
        } else if (i == 3) {
            shell(m, -e + .01f, e - .01f, HW - .003f, low, .37f, .85f, 0, 1, w, t, t);
            lid(m, -e, e, HW + .02f, .36f, .08f, lid);
            for (int k = -1; k <= 1; k += 2) for (int s = -1; s <= 1; s += 2) dome(m, k * (e - .02f), .365f, .06f, .02f, brass);
        } else if (i == 4) {
            shell(m, -e + .01f, e - .01f, HW, low, .30f, .95f, 0, 1, w, t, t);
            // The load: heaped gold tin.
            m.box(-e + .035f, .28f, -HW + .025f, e - .035f, .302f, HW - .025f, ink);
            for (int k = 0; k < 11; k++) {
                float x = -.23f + .046f * k, z = (k % 3 - 1) * .085f;
                if (Math.abs(x) > .15f || k % 3 != 1) dome(m, x, .285f, .075f, .05f, brass);
            }
            m.turned(0, .3f, 0, 0, new float[] {.13f, -.02f, .13f, .06f, .12f, .074f, 0, .076f}, 24, brass);
        } else if (i == 5) {
            shell(m, -e + .01f, e - .01f, HW - .003f, low, .395f, .6f, 0, 1, w, t, t);
            lid(m, -.24f, .24f, .125f, .38f, .055f, lid);
        } else {
            Rib a = new Rib(-e + .015f, .1f, .14f, .33f, 0, 0), b = new Rib(e - .015f, .1f, .14f, .33f, 0, 1);
            m.body(new Rib[] {a, new Rib(-e + .05f, .155f, .11f, .39f, 0, .06f), new Rib(-e + .13f, .185f, .1f, .425f, 0, .2f), new Rib(e - .13f, .185f, .1f, .425f, 0, .8f), new Rib(e - .05f, .155f, .11f, .39f, 0, .94f), b}, w);
            m.cap(a, r1, false).cap(b, r1, true);
        }
        return m;
    }

    private static float[][] loop(float cx, float cz, float rx, float rz, float turn, int n) {
        float[][] p = new float[n][];
        float c = (float) Math.cos(turn), s = (float) Math.sin(turn);
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n;
            float x = (float) Math.cos(a) * rx, z = (float) Math.sin(a) * rz;
            p[i] = Mesh.v(cx + x * c - z * s, 0, cz + x * s + z * c);
        }
        return p;
    }

    /** The big key, flat in the x z plane with its shaft pointing down. */
    private Mesh makeKey(int i) {
        Mesh m = new Mesh();
        float[] c = part(new String[] {"brass", "steel", "red", "gold", "green", "brass", "steel", "gold"}[i]);
        float pi = (float) Math.PI;
        if (i == 0) for (int s = -1; s <= 1; s += 2) m.wire(loop(s * .56f, 0, .42f, .33f, 0, 40), .115f, 12, c, true);
        else if (i == 1) for (int s = -1; s <= 1; s += 2) m.wire(loop(s * .55f, 0, .46f, .22f, 0, 40), .12f, 12, c, true);
        else if (i == 2) for (int s = -1; s <= 1; s += 2) m.wire(loop(s * .42f, -.16f, .46f, .3f, s * -.7f, 40), .11f, 12, c, true);
        else if (i == 3) for (int k = 0; k < 3; k++) m.wire(loop((float) Math.sin(k * pi * 2 / 3) * .5f, -(float) Math.cos(k * pi * 2 / 3) * .5f, .33f, .33f, 0, 32), .1f, 12, c, true);
        else if (i == 4) for (int k = 0; k < 4; k++) m.wire(loop((float) Math.sin(k * pi / 2) * .5f, -(float) Math.cos(k * pi / 2) * .5f, .36f, .2f, k * pi / 2 + pi / 2, 32), .095f, 12, c, true);
        else if (i == 5) {
            m.wire(loop(0, 0, .85f, .85f, 0, 56), .11f, 12, c, true);
            for (int k = 0; k < 3; k++) m.wire(new float[][] {{(float) Math.cos(k * pi / 3) * .82f, 0, (float) Math.sin(k * pi / 3) * .82f}, {0, .03f, 0}, {-(float) Math.cos(k * pi / 3) * .82f, 0, -(float) Math.sin(k * pi / 3) * .82f}}, .075f, 10, c, false);
        } else if (i == 6) {
            float[][] p = new float[60][];
            for (int k = 0; k < 60; k++) {
                double a = 2 * Math.PI * k / 60;
                float r = .68f + .2f * (float) Math.cos(a * 6);
                p[k] = Mesh.v((float) Math.cos(a) * r, 0, (float) Math.sin(a) * r);
            }
            m.wire(p, .1f, 12, c, true);
            m.wire(new float[][] {{-.62f, 0, 0}, {0, .03f, 0}, {.62f, 0, 0}}, .09f, 10, c, false);
        } else for (int s = -1; s <= 1; s += 2) {
            m.wire(loop(s * .6f, 0, .4f, .4f, 0, 40), .095f, 12, c, true);
            m.wire(loop(s * .6f, 0, .2f, .2f, 0, 28), .07f, 10, part("red"), true);
            m.wire(new float[][] {{s * .2f, 0, 0}, {s * .4f, 0, 0}}, .07f, 10, c, false);
        }
        m.turned(0, 0, 0, 0, new float[] {.17f, -1.1f, .17f, -.2f, .2f, -.16f, .2f, .1f, .16f, .16f, .08f, .19f, 0, .19f}, 24, c);
        m.turned(0, 0, 0, 0, new float[] {.36f, -1.12f, .36f, -.98f, .31f, -.94f, .17f, -.93f}, 28, part("steel"));
        return m;
    }

    private void small() {
        float[] brass = part("brass"), steel = part("steel"), ink = part("ink"), red = part("red"), cream = part("cream"), stripes = part("stripes"), side = part("side"), front = part("front"), roof = part("roof");
        // The little key in an engine's flank, turning about z.
        for (int s = -1; s <= 1; s += 2) {
            float[][] p = loop(s * .042f, 0, .034f, .026f, 0, 18);
            for (float[] q : p) {
                q[1] = q[2];
                q[2] = .075f;
            }
            windup.wire(p, .0095f, 8, brass, true);
        }
        windup.turned(0, 0, 0, 2, new float[] {.012f, -.01f, .012f, .08f, .008f, .088f, 0, .09f}, 10, brass);

        // Wings of an express: three swept feathers of brass on each side, small ones for its wagons.
        float[] gold = part("brass");
        for (int s = -1; s <= 1; s += 2) {
            for (int k = 0; k < 3; k++) feather(wings, .12f - .13f * k, .22f + .06f * (2 - k), s * .12f, .52f - .09f * k, gold);
            for (int k = 0; k < 2; k++) feather(fins, .04f - .12f * k, .22f + .05f * (1 - k), s * .12f, .34f - .07f * k, gold);
        }

        // A station house one cell large, its door towards +x. The track enters at x = .5.
        float a = .36f, h = .5f;
        house.quad(Mesh.v(a, h, a), Mesh.v(a, h, -a), Mesh.v(a, 0, -a), Mesh.v(a, 0, a), front);
        house.quad(Mesh.v(-a, h, -a), Mesh.v(-a, h, a), Mesh.v(-a, 0, a), Mesh.v(-a, 0, -a), side);
        house.quad(Mesh.v(-a, h, a), Mesh.v(a, h, a), Mesh.v(a, 0, a), Mesh.v(-a, 0, a), side);
        house.quad(Mesh.v(a, h, -a), Mesh.v(-a, h, -a), Mesh.v(-a, 0, -a), Mesh.v(a, 0, -a), side);
        float o = .43f, ridge = .72f, ev = .47f;
        for (int s = -1; s <= 1; s += 2) {
            float[][][] p = new float[5][2][], uv = new float[5][2][];
            for (int j = 0; j < 5; j++) for (int i = 0; i < 2; i++) {
                float t = j / 4f, sag = .03f * (float) Math.sin(t * Math.PI);
                p[j][i] = Mesh.v(i == 0 ? -o : o, ridge + (ev - ridge) * t - sag, s * o * t);
                uv[j][i] = Mesh.v(roof[0] + (roof[2] - roof[0]) * i, roof[1] + (roof[3] - roof[1]) * t);
            }
            houseTop.grid(p, uv, s > 0);
            houseTop.wire(new float[][] {{-o, ev, s * o}, {o, ev, s * o}}, .016f, 8, cream, false);
            // Gable ends under the roof, with the tabs that hold it.
            float[] g = some(side, 0, .6f, 1, .82f);
            houseTop.quad(Mesh.v(s * a, h - .02f, s * a), Mesh.v(s * a, h - .02f, -s * a), Mesh.v(s * a, ridge - .02f, -s * .02f), Mesh.v(s * a, ridge - .02f, s * .02f), g);
            for (int k = -1; k <= 1; k += 2) house.box(k * .2f - .05f, 0, s * a - .012f, k * .2f + .05f, .022f, s * (a + .06f) + .012f * s, steel);
        }
        houseTop.wire(new float[][] {{-o, ridge, 0}, {o, ridge, 0}}, .02f, 8, cream, false);

        gate.box(-.022f, -.022f, -.02f, .022f, .022f, .56f, stripes);
        gate.turned(0, 0, 0, 1, new float[] {0, -.02f, .035f, -.02f, .035f, .02f, 0, .02f}, 12, ink);
        post.box(-.02f, 0, -.02f, .02f, .2f, .02f, ink).turned(0, .2f, 0, 0, new float[] {.028f, 0, .028f, .02f, 0, .035f}, 10, brass);

        // A buffer at the end of a line, facing +x: a striped beam wide enough to read from above, on bent legs, with two springs.
        for (int s = -1; s <= 1; s += 2) {
            stop.box(-.2f, 0, s * .13f - .025f, -.05f, .2f, s * .13f + .025f, ink);
            stop.turned(0, .19f, s * .1f, 1, new float[] {.022f, -.06f, .022f, .04f, .05f, .045f, .045f, .065f, 0, .07f}, 14, steel);
        }
        stop.box(-.2f, .13f, -.25f, -.05f, .26f, .25f, stripes);
        dome(stop, -.125f, .255f, .1f, .055f, red);

        // A tunnel mouth in a pressed hill, open towards +x.
        float[] hill = part("green"), stone = part("side");
        int n = 9;
        float[][][] p = new float[n][ARC + 1][], uv = new float[n][ARC + 1][];
        for (int j = 0; j < n; j++) for (int i = 0; i <= ARC; i++) {
            double an = Math.PI * i / ARC;
            float t = j / (n - 1f), k = (float) Math.sqrt(Math.max(0, 1 - t * t * t * t)), wob = 1 + .05f * (float) Math.sin(i * 1.7 + j * 2.1);
            p[j][i] = Mesh.v(.34f - 1.04f * t, .66f * k * (float) Math.sin(an) * wob, .47f * k * (float) Math.cos(an) * wob);
            uv[j][i] = Mesh.v(hill[0] + (hill[2] - hill[0]) * i / ARC, hill[1] + (hill[3] - hill[1]) * t);
        }
        mouth.grid(p, uv, false);
        mouth.quad(Mesh.v(.36f, .62f, .4f), Mesh.v(.36f, .62f, -.4f), Mesh.v(.36f, 0, -.4f), Mesh.v(.36f, 0, .4f), front);
        mouth.box(.30f, .6f, -.43f, .39f, .66f, .43f, cream);

        spot.quad(Mesh.v(-1, 0, -1), Mesh.v(1, 0, -1), Mesh.v(1, 0, 1), Mesh.v(-1, 0, 1), new float[] {0, 0, 1, 1});
        sheet.quad(Mesh.v(-1, 0, -1), Mesh.v(1, 0, -1), Mesh.v(1, 0, 1), Mesh.v(-1, 0, 1), new float[] {0, 0, 1, 1});

        starPlate(burst, 11, .55f, .1f, part("gold"), red);
        starPlate(goldStar, 5, .5f, .16f, part("gold"), brass);
        starPlate(greyStar, 5, .5f, .12f, part("steel"), part("steel"));
        float[] ring = {.86f, .03f, .92f, .1f, 1.0f, .09f, 1.04f, 0, 1.0f, -.1f, 0, -.1f};
        token.plate(0, .03f, 0, .9f, 36, part("token0"), true).turned(0, 0, 0, 0, ring, 36, steel);
        tokenDone.plate(0, .03f, 0, .9f, 36, part("token1"), true).turned(0, 0, 0, 0, ring, 36, brass);
        // An arrow bent from strip: the way back.
        back.wire(new float[][] {{.5f, 0, -.42f}, {-.32f, 0, 0}, {.5f, 0, .42f}}, .13f, 10, red, false);
        dot.turned(0, 0, 0, 0, new float[] {1, 0, .95f, .3f, .6f, .55f, 0, .62f}, 20, brass);
        bell.turned(0, 0, 0, 0, new float[] {.62f, 0, .56f, .1f, .42f, .3f, .36f, .6f, .22f, .8f, .08f, .86f, .08f, .95f, 0, .97f}, 28, brass).turned(0, 0, 0, 0, new float[] {.0f, -.14f, .12f, -.1f, .16f, 0, .1f, .1f}, 16, red);
        for (int i = 0; i < 10; i++) numbers[i] = new Mesh().plate(0, 0, 0, 1, 28, part("num" + i), true);
        table.quad(Mesh.v(-48, 0, -16), Mesh.v(48, 0, -16), Mesh.v(48, 0, 16), Mesh.v(-48, 0, 16), new float[] {-6, -2, 6, 2});
        for (int i = 0; i < words.length; i++) words[i] = new Mesh();
        for (int i = 0; i < words.length; i++) words[i].quad(Mesh.v(-1, 0, -.125f), Mesh.v(1, 0, -.125f), Mesh.v(1, 0, .125f), Mesh.v(-1, 0, .125f), new float[] {0, i / 16f, 1, (i + 1) / 16f});
        float[] u = {0, 0, 1, 1};
        sign.quad(Mesh.v(-1, .0f, -.36f), Mesh.v(1, .0f, -.36f), Mesh.v(1, .0f, .36f), Mesh.v(-1, .0f, .36f), u);
    }

    private static final int ARC = 24;

    private static void starPlate(Mesh m, int n, float inner, float high, float[] top, float[] side) {
        for (int i = 0; i < n * 2; i++) {
            double a = Math.PI * i / n - Math.PI / 2, b = Math.PI * (i + 1) / n - Math.PI / 2;
            float r = i % 2 == 0 ? 1 : inner, q = i % 2 == 0 ? inner : 1;
            float[] p = {(float) Math.cos(a) * r, 0, (float) Math.sin(a) * r}, s = {(float) Math.cos(b) * q, 0, (float) Math.sin(b) * q}, t = {0, high * 2, 0};
            // Each point of the star is folded along its middle.
            m.quad(t, p, s, s, top);
            m.quad(Mesh.v(p[0], 0, p[2]), Mesh.v(s[0], 0, s[2]), Mesh.v(s[0], -.12f, s[2]), Mesh.v(p[0], -.12f, p[2]), side);
        }
    }

    public Mesh[] all() {
        java.util.List<Mesh> l = new java.util.ArrayList<Mesh>();
        for (Mesh[] a : new Mesh[][] {engines, wagons, keys, emblems, masters, signs, numbers, words, {table, windup, house, houseTop, gate, post, stop, spot, mouth, burst, token, tokenDone, rim, goldStar, greyStar, back, sign, bell, needWagon, dot, sheet, wings, fins}})
            for (Mesh m : a) if (m != null) l.add(m);
        return l.toArray(new Mesh[0]);
    }

    private static void feather(Mesh m, float x, float y, float z, float long_, float[] uv) {
        float s = Math.signum(z);
        float[] root = Mesh.v(x + .09f, y, z), back = Mesh.v(x - .09f, y, z), tip = Mesh.v(x - long_ * .95f, y + long_ * .42f, z + s * long_ * .72f), edge = Mesh.v(x - long_ * .35f, y + long_ * .30f, z + s * long_ * .62f);
        m.quad(root, edge, tip, back, uv);
        m.wire(new float[][] {root, edge, tip}, .011f, 6, uv, false);
    }
}
