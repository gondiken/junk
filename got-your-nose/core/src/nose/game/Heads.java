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
        Head body(String c, String s) { collar = c; shoulder = s; return this; }
        Head lashes() { lashes = true; return this; }
    }
    public static Head of(String n) {
        Head h = new Head(n);
        if (n.equals("pineapple")) return h.eyes(.50f, .38f, .43f, .88f).nose(-.10f, 1).cheeks(.94f, -.44f, 1).mouth(-1.04f, .74f, .50f).hair(1.39f, 0, 1).brows("brow-chili", 1.13f, 1).ears("ear-mushroom").lashes();
        if (n.equals("lemon")) return h.eyes(.44f, .36f, .35f, 1).nose(.02f, 1.15f).cheeks(.80f, -.36f, .72f).mouth(-.56f, .46f, .36f).hair(1.48f, .05f, 1).brows("brow-green", .86f, .82f).skin(.60f, .012f, .010f, .95f, .62f, .02f);
        if (n.equals("potato")) return h.eyes(.46f, .36f, .34f, 1.12f).nose(-.02f, 1.05f).cheeks(.86f, -.40f, .92f).mouth(-.86f, .60f, .40f).hair(1.42f, .05f, 1).brows("brow-green", .86f, 1.1f).skin(.50f, .16f, .10f, .52f, .32f, .13f).body("collar-cabbage", "shoulder-beet");
        if (n.equals("strawberry")) return h.eyes(.46f, .34f, .42f, 1).nose(-.10f, .8f).cheeks(.86f, -.42f, .80f).mouth(-.90f, .50f, .42f).hair(1.40f, .05f, 1).brows("brow-green", .98f, .8f).skin(.86f, .10f, .22f, .92f, .40f, .46f).lashes().body("collar-leaf", "shoulder-tomato");
        if (n.equals("onion")) return h.eyes(.50f, .26f, .44f, 1).nose(-.18f, 1.1f).cheeks(.96f, -.46f, .84f).mouth(-.86f, .52f, .32f).hair(1.40f, .15f, 1).brows("brow-chili", .92f, .85f).skin(.62f, .06f, .20f, .55f, .16f, .40f).lashes().body("collar-radicchio", "shoulder-beet");
        if (n.equals("pepper")) return h.eyes(.46f, .44f, .38f, .85f).nose(.02f, 1.1f).cheeks(.94f, -.32f, .86f).mouth(-.88f, .72f, .46f).hair(1.32f, 0, 1.05f).brows("brow-green", .96f, 1.15f).skin(.66f, .03f, .012f, .90f, .44f, .02f).body("collar-gold", "shoulder-tomato");
        if (n.equals("broccoli")) return h.eyes(.42f, .30f, .33f, 1).nose(-.08f, 1).cheeks(.80f, -.42f, .82f).mouth(-.92f, .58f, .34f).hair(1.12f, .05f, 1.30f).brows("brow-green", .78f, 1).skin(.72f, .22f, .16f, .34f, .52f, .16f).body("collar-cabbage", "shoulder-pumpkin");
        if (n.equals("eggplant")) return h.eyes(.44f, .40f, .40f, 1).nose(-.06f, .95f).cheeks(.96f, -.46f, .94f).mouth(-1.06f, .64f, .60f).hair(1.60f, -.05f, .92f).brows("brow-chili", 1.02f, .8f).skin(.82f, .02f, .10f, .16f, .52f, .56f).lashes().ears("ear-mushroom").body("collar-gold", "shoulder-eggplant");
        if (n.equals("garlic")) return h.eyes(.46f, .20f, .37f, 1).nose(-.24f, 1).cheeks(.96f, -.50f, .78f).mouth(-.86f, .54f, .34f).hair(1.62f, -.28f, .85f).brows("brow-chili", .76f, 1.05f).skin(.45f, .008f, .05f, .40f, .22f, .42f).body("collar-radicchio", "shoulder-eggplant");
        if (n.equals("pumpkin")) return h.eyes(.56f, .34f, .43f, 1.1f).nose(-.16f, 1.15f).cheeks(1.10f, -.36f, .86f).mouth(-.82f, .84f, .42f).hair(1.12f, .05f, 1).brows("brow-green", .98f, 1.1f).skin(.74f, .22f, .02f, .80f, .30f, .02f).body("collar-leaf", "shoulder-pumpkin");
        if (n.equals("melon")) return h.eyes(.50f, .38f, .42f, .92f).nose(-.06f, 1).cheeks(1.0f, -.40f, .92f).mouth(-.96f, .66f, .46f).hair(1.40f, 0, 1.05f).brows("brow-chili", 1.02f, 1).skin(.90f, .10f, .10f, .12f, .40f, .10f).lashes().body("collar-cabbage", "shoulder-tomato");
        if (n.equals("banana")) return h.eyes(.38f, .46f, .34f, 1).nose(.04f, 1).cheeks(.76f, -.36f, .78f).mouth(-.90f, .50f, .34f).hair(1.66f, .05f, .9f).brows("brow-chili", 1.0f, .85f).skin(.56f, .26f, .03f, .86f, .58f, .05f).body("collar-gold", "shoulder-eggplant");
        if (n.equals("coconut")) return h.eyes(.50f, .30f, .40f, .8f).nose(-.12f, 1.05f).cheeks(1.0f, -.42f, .88f).mouth(-.90f, .62f, .42f).hair(1.26f, .05f, 1.05f).brows("brow-chili", .92f, 1.2f).skin(.60f, .30f, .16f, .24f, .12f, .05f).ears("ear-mushroom").body("collar-leaf", "shoulder-pear");
        if (n.equals("artichoke")) return h.eyes(.46f, .28f, .42f, 1).nose(-.12f, 1).cheeks(.96f, -.46f, .84f).mouth(-.94f, .54f, .36f).hair(1.30f, 0, 1).brows("brow-green", .90f, 1).skin(.52f, .12f, .24f, .22f, .36f, .12f).body("collar-cabbage", "shoulder-pear");
        if (n.equals("grape")) return h.eyes(.46f, .38f, .43f, .86f).nose(-.06f, 1).cheeks(.92f, -.38f, .88f).mouth(-.94f, .56f, .40f).hair(1.24f, 0, 1.10f).brows("brow-green", .98f, 1).skin(.74f, .10f, .34f, .34f, .10f, .34f).body("collar-leaf", "shoulder-eggplant");
        if (n.equals("dragon")) return h.eyes(.50f, .36f, .43f, .94f).nose(-.08f, 1.1f).cheeks(1.0f, -.44f, .94f).mouth(-1.0f, .70f, .50f).hair(1.40f, 0, 1.06f).brows("brow-green", 1.04f, 1.15f).skin(.94f, .72f, .10f, .22f, .56f, .30f).ears("ear-mushroom").body("collar-gold", "shoulder-beet");
        return h;
    }
}
