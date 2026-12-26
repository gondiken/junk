package hoop.gfx;

import hoop.M;

/** Things to cut out for the places: leaves, houses, sails, hills, people watching. All are one unit tall with their foot at 0. */
public final class Shapes {
    private Shapes() {}

    /** A swaying leaf with round fingers on both sides. */
    public static Cut frond(int n, float wide, float bend, int seed) {
        float[] p = new float[(n * 8 + 3) * 2];
        int k = 0;
        float h = .92f / n;
        for (int s = 0; s < 2; s++)
            for (int j = 0; j < n; j++) {
                int i = s == 0 ? j : n - 1 - j;
                float y = .06f + i * h + (s == 0 ? 0 : h * .28f), w = wide * M.sin(.45f + 2.35f * (i + .5f) / n) * (.85f + .3f * M.hash(i + s * 20, seed)), g = s == 0 ? 1 : -1, stem = .035f + .02f * (1 - i / (float) n);
                float[][] q = {{stem, y}, {w * .72f, y + h * .16f}, {w, y + h * .48f}, {w * .70f, y + h * .74f}};
                for (int m = 0; m < 4; m++) { float[] v = q[s == 0 ? m : 3 - m]; p[k++] = g * v[0] + bend * v[1] * v[1]; p[k++] = v[1]; }
                if (s == 0 && j == n - 1) { p[k++] = bend * .98f + .03f; p[k++] = 1.0f; p[k++] = bend - .03f; p[k++] = 1.0f; }
            }
        return Cut.curve(2, java.util.Arrays.copyOf(p, k));
    }

    public static Cut leaf(float wide) { return Cut.curve(3, 0, 0, wide * .7f, .22f, wide, .52f, wide * .55f, .82f, 0, 1, -wide * .5f, .80f, -wide * .92f, .48f, -wide * .6f, .2f); }

    /** Three palm fingers in one cut, fanned out. */
    public static Cut palm(int n, int seed) {
        float[] p = new float[n * 6 + 4];
        int k = 0;
        for (int i = 0; i < n; i++) {
            float a = M.lerp(-.35f, M.PI + .35f, i / (float) (n - 1)), l = .5f * (.85f + .3f * M.hash(i, seed)), d = .16f, droop = Math.abs(M.cos(a)) * .16f;
            p[k++] = M.cos(a - d) * l * .55f; p[k++] = .5f + M.sin(a - d) * l * .55f;
            p[k++] = M.cos(a) * l; p[k++] = .5f + M.sin(a) * l - droop;
            p[k++] = M.cos(a + d) * l * .5f; p[k++] = .5f + M.sin(a + d) * l * .5f + .02f;
        }
        p[k++] = -.08f; p[k++] = .42f; p[k++] = .08f; p[k++] = .42f;
        return Cut.curve(2, java.util.Arrays.copyOf(p, k));
    }

    /** A hill line w wide with bumps. */
    public static Cut hill(int bumps, float rough, int seed) {
        float[] p = new float[(bumps + 3) * 2];
        int k = 0;
        p[k++] = .5f; p[k++] = 0; p[k++] = -.5f; p[k++] = 0;
        for (int i = 0; i <= bumps; i++) { p[k++] = -.5f + i / (float) bumps; p[k++] = 1 - rough * M.hash(i, seed); }
        return Cut.of(refine(p));
    }

    private static float[] refine(float[] p) {
        int n = p.length / 2;
        float[] q = new float[p.length * 3];
        int k = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n, a = (i + n - 1) % n, b = (i + 2) % n;
            boolean curve = i >= 2 && j >= 2;
            for (int s = 0; s < 3; s++) {
                float t = s / 3f;
                for (int e = 0; e < 2; e++) {
                    float pb = p[i * 2 + e], pc = p[j * 2 + e], pa = i == 2 ? pb : p[a * 2 + e], pd = j == n - 1 ? pc : p[b * 2 + e];
                    q[k++] = curve ? pb + .5f * t * (pc - pa + t * (2 * pa - 5 * pb + 4 * pc - pd + t * (3 * (pb - pc) + pd - pa))) : M.lerp(pb, pc, t);
                }
            }
        }
        return q;
    }

    /** A band with a waving upper edge, for water. */
    public static Cut wave(int n, float deep) {
        float[] p = new float[(n * 2 + 3) * 2];
        int k = 0;
        p[k++] = .5f; p[k++] = 0; p[k++] = -.5f; p[k++] = 0;
        for (int i = 0; i <= n * 2; i++) { p[k++] = -.5f + i / (float) (n * 2); p[k++] = i % 2 == 0 ? 1 : 1 - deep; }
        return Cut.of(refine(p));
    }

    public static Cut cloud(int seed) { return Cut.curve(3, -.9f, .05f, -.4f, 0, .5f, .02f, .95f, .1f, .8f, .42f, .45f, .5f, .3f, .85f, -.1f, 1, -.35f, .7f, -.62f, .72f, -.72f, .42f, -1, .3f); }

    /** A sun with cut rays. */
    public static Cut sun(int rays, float deep) {
        float[] p = new float[rays * 4];
        for (int i = 0; i < rays * 2; i++) { float a = i * M.PI / rays + .1f, r = i % 2 == 0 ? .5f : .5f - deep; p[i * 2] = M.cos(a) * r; p[i * 2 + 1] = .5f + M.sin(a) * r; }
        return Cut.of(p);
    }

    public static Cut star(int seed) {
        float[] p = new float[16];
        for (int i = 0; i < 8; i++) { float a = i * M.PI / 4 + .2f * M.hash(seed, 1), r = i % 2 == 0 ? .5f : .17f; p[i * 2] = M.cos(a) * r; p[i * 2 + 1] = M.sin(a) * r; }
        return Cut.of(p);
    }

    public static Cut bird() { return Cut.curve(2, -1, .35f, -.45f, .55f, 0, .12f, .45f, .6f, 1, .4f, .5f, .32f, .12f, -.12f, -.1f, -.12f, -.5f, .3f); }
    public static Cut house(float gable) { return Cut.of(-.5f, 0, .5f, 0, .5f, 1 - gable, 0, 1, -.5f, 1 - gable); }
    public static Cut sail() { return Cut.curve(3, 0, 0, .55f, .02f, .42f, .4f, 0, 1, -.02f, .5f); }
    public static Cut hull() { return Cut.of(-.6f, 1, .6f, 1, .38f, 0, -.42f, 0); }
    public static Cut lantern() { return Cut.curve(2, -.18f, 0, .18f, 0, .42f, .3f, .42f, .65f, .18f, 1, -.18f, 1, -.42f, .65f, -.42f, .3f); }
    public static Cut shirt() { return Cut.of(-.30f, 0, .30f, 0, .30f, .62f, .52f, .52f, .60f, .76f, .28f, 1, .12f, .93f, -.12f, .93f, -.28f, 1, -.60f, .76f, -.52f, .52f, -.30f, .62f); }
    public static Cut pot() { return Cut.of(-.36f, 0, .36f, 0, .5f, .82f, .56f, .82f, .56f, 1, -.56f, 1, -.56f, .82f, -.5f, .82f); }

    /** Somebody watching: shoulders, head, hair. */
    public static final Cut BUST = Cut.curve(3, -.42f, 0, .42f, 0, .40f, .36f, .27f, .50f, .10f, .54f, -.10f, .54f, -.27f, .50f, -.40f, .36f);
    public static final Cut HEAD = Cut.curve(3, 0, 1.0f, -.155f, .92f, -.175f, .74f, -.10f, .55f, 0, .52f, .10f, .55f, .175f, .74f, .155f, .92f);
    public static final Cut HAIR = Cut.curve(3, .19f, .76f, .13f, .86f, -.05f, .84f, -.14f, .88f, -.19f, .74f, -.20f, .95f, -.06f, 1.08f, .10f, 1.07f, .21f, .94f), TALL = Cut.curve(2, .2f, .78f, .10f, .87f, -.10f, .87f, -.2f, .78f, -.30f, .92f, -.24f, 1.16f, 0, 1.28f, .24f, 1.16f, .30f, .92f);
    public static final Cut ARM = Cut.of(-.055f, 0, .055f, 0, .045f, .42f, .07f, .52f, .03f, .60f, -.05f, .58f, -.045f, .42f);
}
