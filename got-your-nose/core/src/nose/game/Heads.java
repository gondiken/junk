package nose.game;

/** The bare heads: where things sit on each, how large, and what hangs around it. Places are x to the right, y up, from the middle of the head. */
public final class Heads {
    private Heads() { }
    public static final class Head {
        public String name, ears, collar = "collar-radicchio", shoulder = "shoulder-eggplant", brow = "brow-chili", neck = "neck"; public boolean lashes;
        public float eyeX = .50f, eyeY = .38f, eyeR = .42f, eye2 = 1, noseY = -.10f, noseS = 1, cheekX = .94f, cheekY = -.44f, cheekS = 1, mouthY = -1.04f, mouthW = .62f, mouthH = .44f, hairY = 1.40f, hairZ = 0, hairS = 1, browY = .78f, browS = 1, pucker, chin = -1.55f;
        public float[] lips = {.72f, .012f, .007f}, lid = {.42f, .035f, .36f};
        Head(String n) { name = n; }
        Head eyes(float x, float y, float r, float second) { eyeX = x; eyeY = y; eyeR = r; eye2 = second; return this; }
        Head nose(float y, float s) { noseY = y; noseS = s; return this; }
        Head cheeks(float x, float y, float s) { cheekX = x; cheekY = y; cheekS = s; return this; }
        Head mouth(float y, float w, float h) { mouthY = y; mouthW = w; mouthH = h; return this; }
        Head hair(float y, float z, float s) { hairY = y; hairZ = z; hairS = s; return this; }
        Head brows(String b, float y, float s) { brow = b; browY = y; browS = s; return this; }
        Head skin(float lr, float lg, float lb, float ir, float ig, float ib) { lips = new float[]{lr, lg, lb}; lid = new float[]{ir, ig, ib}; return this; }
        Head ears(String e) { ears = e; return this; }
        Head lashes() { lashes = true; return this; }
    }
    public static Head of(String n) {
        Head h = new Head(n);
        if (n.equals("pineapple")) return h.eyes(.50f, .38f, .43f, .88f).nose(-.10f, 1).cheeks(.94f, -.44f, 1).mouth(-1.04f, .74f, .50f).hair(1.39f, 0, 1).brows("brow-chili", 1.13f, 1).ears("ear-mushroom").lashes();
        if (n.equals("lemon")) return h.eyes(.44f, .36f, .35f, 1).nose(.02f, 1.15f).cheeks(.80f, -.36f, .72f).mouth(-.56f, .46f, .36f).hair(1.48f, .05f, 1).brows("brow-green", .86f, .82f).skin(.60f, .012f, .010f, .95f, .62f, .02f);
        return h;
    }
}
