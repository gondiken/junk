package heist.game;

import heist.gfx.Thing;
import heist.gfx.V;

/** What everything looks like from the inside. All stand on y = 0, a room is about a metre wide. */
final class Things {
    private Things() { }
    static final int M = Thing.METAL, P = Thing.PLASTIC, G = Thing.GLASS, D = Thing.DENSE, W = Thing.WOOD, F = Thing.FOOD, C = Thing.WALL, A = Thing.PAPER;

    static float[] coil(float x, float y, float z, float r, float dx, float dy, int turns, int each) { int n = turns * each + 1; float[] p = new float[n * 3]; for (int i = 0; i < n; i++) { double a = i * 2 * Math.PI / each; p[i * 3] = x + dx * i / (n - 1) + (dy != 0 ? r * V.cos(a) : 0); p[i * 3 + 1] = y + dy * i / (n - 1) + (dy != 0 ? 0 : r * V.cos(a)); p[i * 3 + 2] = z + r * V.sin(a); } return p; }
    static float[] arc(float x, float y, float z, float rx, float ry, float a, float b, int n) { float[] p = new float[(n + 1) * 3]; for (int i = 0; i <= n; i++) { float t = a + (b - a) * i / n; p[i * 3] = x + rx * V.cos(t); p[i * 3 + 1] = y + ry * V.sin(t); p[i * 3 + 2] = z; } return p; }
    static Thing hoop(Thing t, float x, float y, float z, float rx, float rz, float r) { float[] p = new float[17 * 3]; for (int i = 0; i <= 16; i++) { p[i * 3] = x + rx * V.cos(i * Math.PI / 8); p[i * 3 + 1] = y; p[i * 3 + 2] = z + rz * V.sin(i * Math.PI / 8); } return t.rod(r, p); }
    static Thing legs(Thing t, float w, float d, float h, float r) { for (int i = 0; i < 4; i++) { float x = i % 2 == 0 ? -w : w, z = i < 2 ? -d : d; t.rod(r, x, 0, z, x, h, z); } return t; }

    static void wardrobe(Thing t) {
        t.of(W, 1.1f).box(0, 1, 0, .92f, 1.94f, .56f, .026f).box(0, 1, .28f, .012f, 1.86f, .02f); t.of(W, 1).rod(.016f, -.42f, 1.74f, 0, .42f, 1.74f, 0); t.of(M, 2).rod(.012f, -.05f, .92f, .31f, -.05f, 1.10f, .31f).rod(.012f, .05f, .92f, .31f, .05f, 1.10f, .31f);
        t.of(M, 2.2f); for (int i = 0; i < 4; i++) { float x = -.33f + i * .07f + (i > 1 ? .38f : 0); t.rod(.005f, x, 1.68f, -.16f, x, 1.60f, 0, x, 1.68f, .16f).rod(.005f, x, 1.60f, 0, x, 1.74f, 0); } t.of(A, .5f).box(-.30f, 1.24f, 0, .07f, .80f, .36f, .012f).box(.32f, 1.28f, 0, .09f, .70f, .36f, .012f); t.of(M, 2); for (int i = 0; i < 4; i++) t.ball(-.30f, .98f + i * .15f, .18f, .012f, .012f, .012f, 0);
    }
    static void vase(Thing t) { t.of(G, .8f).turned(0, 0, 0, 30, .024f, .01f, .01f, .24f, .01f, .28f, .05f, .38f, .22f, .46f, .46f, .48f, .70f, .43f, .94f, .32f, 1.12f, .24f, 1.24f, .24f, 1.34f, .31f, 1.42f); }
    static void safe(Thing t) {
        t.of(M, .5f).box(0, .62f, 0, .96f, 1.16f, .74f, .06f); t.of(M, .9f).disc(0, .64f, .36f, .30f, .345f, .09f, 32, 0); t.of(M, 3).gear(-.10f, .74f, .37f, .13f, 12, .03f, .2f).gear(.11f, .69f, .37f, .08f, 9, .03f, .5f).gear(.0f, .53f, .37f, .10f, 10, .03f, .9f);
        t.of(M, 2); for (int i = 0; i < 8; i++) { float a = i * (float) Math.PI / 4; t.rod(.018f, .30f * V.cos(a), .64f + .30f * V.sin(a), .36f, .40f * V.cos(a), .64f + .40f * V.sin(a), .36f); } legs(t, .4f, .3f, .05f, .03f);
    }
    static void stand(Thing t, boolean heavy) { if (heavy) { t.of(W, .8f).box(0, .11f, 0, .80f, .20f, .56f, .022f); return; } t.of(W, .9f).box(0, .33f, 0, .42f, .62f, .40f, .02f).box(0, .66f, 0, .52f, .05f, .48f); t.of(W, 1).box(0, .03f, 0, .50f, .06f, .46f); }
    static void bars(Thing t) { t.of(D, .55f); for (int i = 0; i < 3; i++) for (int k = 0; k < 3 - i; k++) t.box(-.13f + .13f * k + .065f * i, .035f + .062f * i, 0, .115f, .052f, .22f); }

    /** What is worth stealing. Small ones are about 30 cm, heavy ones a metre. */
    static void loot(Thing t, int look) {
        switch (look) {
            case 0: t.of(D, 1.2f).turned(0, 0, 0, 8, 0, .005f, 0, .20f, .20f, .13f, .28f, .005f, .28f); break;
            case 1: { t.of(M, 2.6f); hoop(t, 0, .04f, 0, .15f, .13f, .018f); hoop(t, 0, .09f, 0, .155f, .135f, .012f); for (int i = 0; i < 8; i++) { float a = i * (float) Math.PI / 4, x = .155f * V.cos(a), z = .135f * V.sin(a); t.of(M, 2.6f).rod(.011f, x, .05f, z, x * 1.15f, .25f, z * 1.15f); t.of(D, 2).ball(x * 1.15f, .27f, z * 1.15f, .022f, .022f, .022f, 0); } break; }
            case 2: { t.of(W, 2.2f).ball(0, .11f, 0, .115f, .11f, .05f, .012f).ball(0, .27f, 0, .09f, .085f, .05f, .012f).box(0, .19f, 0, .12f, .1f, .08f, .010f); t.of(W, 5).rod(.014f, 0, .30f, .03f, 0, .60f, .0f); t.of(M, 5); for (int i = -1; i < 2; i++) t.rod(.0028f, i * .012f, .08f, .06f, i * .010f, .60f, .02f); t.of(M, 4).ball(0, .63f, 0, .022f, .035f, .02f, 0).rod(.005f, -.05f, .60f, 0, .05f, .60f, 0); break; }
            case 3: { t.of(M, 1.2f).turned(0, 0, 0, 20, .02f, .10f, 0, .09f, .04f, .025f, .08f, .025f, .15f, .10f, .22f, .15f, .32f, .16f, .42f); t.of(M, 2.4f).rod(.012f, arc(-.17f, .32f, 0, .07f, .08f, 1.2f, 5.2f, 10)).rod(.012f, arc(.17f, .32f, 0, .07f, .08f, -2, 2, 10)); break; }
            case 4: { t.of(F, .24f).ball(0, .15f, 0, .13f, .15f, .12f, .02f).ball(0, .36f, 0, .11f, .10f, .10f, .02f).ball(-.09f, .46f, 0, .04f, .04f, .03f, .01f).ball(.09f, .46f, 0, .04f, .04f, .03f, .01f).ball(-.15f, .22f, .02f, .08f, .04f, .04f, .01f).ball(.15f, .22f, .02f, .08f, .04f, .04f, .01f).ball(-.09f, .03f, .06f, .05f, .05f, .09f, .01f).ball(.09f, .03f, .06f, .05f, .05f, .09f, .01f); t.of(P, 4).ball(-.04f, .38f, .10f, .014f, .014f, .01f, 0).ball(.04f, .38f, .10f, .014f, .014f, .01f, 0); t.of(D, 1.4f).turned(0, .09f, 0, 8, 0, .003f, 0, .06f, .06f, .04f, .085f, .003f, .085f); break; }
            case 5: { t.of(M, 1.4f).hose(.055f, .010f, -.24f, .42f, 0, .02f, .30f, 0).hose(.042f, .010f, .0f, .31f, 0, .22f, .20f, 0); t.of(G, 5).disc(-.24f, .42f, 0, 0, .05f, .03f, 12, 0); t.of(M, 2.4f).rod(.010f, 0, .30f, 0, -.16f, 0, .08f).rod(.010f, 0, .30f, 0, .16f, 0, .08f).rod(.010f, 0, .30f, 0, 0, 0, -.14f); break; }
            case 6: { t.of(W, 2).box(0, .09f, 0, .34f, .17f, .24f, .014f); t.of(M, 2.6f).hose(.045f, .010f, -.12f, .09f, 0, .08f, .09f, 0); for (int i = 0; i < 14; i++) t.rod(.004f, -.11f + i * .014f, .135f, 0, -.11f + i * .014f, .155f, 0); t.of(M, 3).rod(coilR(), coil(.12f, .05f, 0, .03f, 0, .08f, 5, 8)); t.of(A, 3).turned(0, .18f, 0, 10, 0, .06f, 0, .012f, .12f, .02f, .16f, .004f, .24f).ball(0, .26f, 0, .024f, .028f, .024f, 0); break; }
            case 7: { t.of(G, .5f).ball(0, .22f, 0, .17f, .17f, .17f, .02f); t.of(W, 2).turned(0, 0, 0, 16, .02f, .16f, 0, .14f, .07f, .11f, .09f); t.of(P, 3).turned(.0f, .10f, 0, 8, 0, .07f, 0, .003f, .13f).turned(0, .16f, 0, 8, 0, .05f, 0, .003f, .13f); break; }
            case 8: { t.of(W, 2.6f).ball(0, .24f, 0, .13f, .20f, .05f, .02f); t.of(M, 3).rod(.012f, arc(-.05f, .30f, .06f, .035f, .02f, 0, 6.28f, 8)).rod(.012f, arc(.05f, .30f, .06f, .035f, .02f, 0, 6.28f, 8)).rod(.012f, arc(0, .16f, .06f, .05f, .03f, 0, 6.28f, 8)); t.of(D, 1); for (int i = -2; i < 3; i++) t.rod(.008f, i * .04f, .42f, 0, i * .07f, .56f, 0); break; }
            case 9: { t.of(M, 2).disc(0, .20f, 0, .14f, .17f, .06f, 24, 0); t.of(M, 3.4f).gear(-.04f, .23f, 0, .07f, 12, .02f, 0).gear(.06f, .16f, 0, .045f, 9, .02f, .3f); t.of(M, 4).rod(.006f, 0, .20f, .03f, 0, .30f, .03f).rod(.006f, 0, .20f, .03f, .07f, .24f, .03f).rod(.012f, -.08f, .06f, 0, -.12f, 0, 0).rod(.012f, .08f, .06f, 0, .12f, 0, 0).ball(-.09f, .39f, 0, .05f, .035f, .04f, .012f).ball(.09f, .39f, 0, .05f, .035f, .04f, .012f); break; }
            // a tin frog with a key in its side
            case 31: { t.of(M, .9f).ball(0, .11f, 0, .13f, .09f, .10f, .012f).ball(.10f, .17f, 0, .07f, .06f, .08f, .012f); t.of(D, 2).ball(.12f, .24f, .04f, .025f, .025f, .025f, 0).ball(.12f, .24f, -.04f, .025f, .025f, .025f, 0); t.of(M, 2.4f).rod(.013f, -.08f, .07f, .1f, -.16f, .15f, .1f, -.10f, .012f, .1f, -.02f, .012f, .1f).rod(.013f, .08f, .07f, .1f, .10f, .012f, .1f, .16f, .012f, .1f); t.of(M, 3.4f).gear(-.03f, .11f, 0, .045f, 9, .02f, 0).rod(.004f, coil(.04f, .06f, 0, .025f, 0, .08f, 5, 7)); t.rod(.008f, -.12f, .12f, 0, -.20f, .12f, 0).rod(.008f, arc(-.225f, .12f, 0, .02f, .035f, 0, 6.28f, 8)); break; }
            // heavy
            case 20: { t.of(D, .22f).box(0, .12f, 0, .36f, .24f, .30f); t.of(D, .16f).turned(0, .24f, 0, 14, 0, .14f, 0, .24f, .10f, .25f, .18f, .09f, .28f, .07f, .36f, .12f, .44f, .13f, .54f, .10f, .64f, .01f, .67f); t.of(D, .2f).ball(.13f, .74f, 0, .035f, .04f, .03f, 0); break; }
            case 21: { t.of(M, .9f).turned(0, .10f, 0, 24, .05f, .36f, 0, .34f, .10f, .26f, .30f, .22f, .58f, .12f, .72f, .01f, .74f); t.of(M, 2).rod(.02f, 0, .72f, 0, 0, .28f, 0).ball(0, .22f, 0, .06f, .07f, .06f, 0).rod(.024f, arc(0, .86f, 0, .06f, .06f, 0, 6.28f, 12)); break; }
            case 22: { t.of(W, 1.4f).box(0, .55f, 0, .92f, .16f, .52f, .02f).box(0, .82f, -.12f, .92f, .40f, .26f, .02f); legs(t.of(W, 2), .40f, .20f, .48f, .03f); t.of(M, 3); for (int i = 0; i < 16; i++) t.rod(.003f, -.40f + i * .053f, .66f, -.12f, -.34f + i * .046f, 1.0f, -.12f); t.of(P, 2); for (int i = 0; i < 12; i++) t.box(-.39f + i * .071f, .645f, .18f, .045f, .02f, .14f); break; }
            case 23: { t.of(M, 1).box(0, .32f, 0, .62f, .44f, .40f, .04f); t.of(M, 2); for (int i = 0; i < 4; i++) t.hose(.055f, .012f, -.22f + i * .147f, .5f, 0, -.22f + i * .147f, .74f, 0).rod(.016f, -.22f + i * .147f, .22f, 0, -.22f + i * .147f, .5f + .08f * (i % 2), 0); t.of(M, 2.6f).gear(.38f, .30f, .1f, .14f, 14, .04f, 0).rod(.02f, -.36f, .22f, 0, .40f, .22f, 0); break; }
            case 24: { t.of(F, .09f).turned(0, .1f, 0, 18, 0, .40f, 0, .42f, .22f, .40f, .24f, .30f, .25f, .31f, .46f, .20f, .48f, .20f, .68f, .01f, .70f); t.of(P, 2); for (int i = 0; i < 6; i++) t.rod(.010f, .14f * V.cos(i), .78f, .1f * V.sin(i), .14f * V.cos(i), .90f, .1f * V.sin(i)); t.of(D, 1).box(-.05f, .22f, 0, .26f, .08f, .12f).box(.08f, .32f, 0, .20f, .08f, .12f); break; }
            default: bars(t);
        }
    }
    private static float coilR() { return .006f; }
    static final int BAR = 30;

    static void kettle(Thing t) { legs(t.of(W, 1.2f), .26f, .18f, .70f, .022f); t.box(0, .72f, 0, .62f, .04f, .44f); t.at(t.X() - .05f, t.Y() + .74f, 0); t.of(M, 1).turned(0, 0, 0, 18, .014f, .02f, .004f, .15f, .01f, .16f, .08f, .13f, .18f, .05f, .23f, .02f, .24f, .02f, .27f); t.of(M, 2).rod(.012f, arc(0, .20f, 0, .13f, .13f, .2f, 2.94f, 12)).hose(.018f, .006f, .13f, .10f, 0, .20f, .15f, 0, .23f, .22f, 0); t.of(M, 3).rod(.006f, coil(-.08f, .03f, 0, .02f, .16f, 0, 7, 6)); t.of(P, 1.2f).turned(.24f, 0, .08f, 12, .012f, .03f, 0, .05f, .02f, .055f, .09f); }
    static void loo(Thing t) { t.of(A, 1.4f).turned(0, 0, .02f, 18, .03f, .14f, 0, .12f, .08f, .13f, .22f, .20f, .38f, .22f, .42f).box(0, .62f, -.22f, .42f, .38f, .18f, .022f); t.of(P, 1.6f).ball(-.06f, .62f, -.22f, .06f, .05f, .05f, .012f); t.of(M, 3).rod(.007f, -.02f, .60f, -.22f, .12f, .60f, -.22f, .12f, .46f, -.22f).rod(.010f, .16f, .76f, -.13f, .26f, .74f, -.13f); t.of(A, 2).hose(.05f, .02f, .36f, .72f, -.1f, .46f, .72f, -.1f); }
    static void phone(Thing t) { legs(t.of(W, 1.2f), .18f, .14f, .74f, .02f); t.box(0, .76f, 0, .44f, .04f, .34f); t.of(P, .9f).box(0, .83f, 0, .24f, .10f, .20f, .014f); t.of(M, 3).ball(-.05f, .83f, 0, .035f, .025f, .03f, .01f).ball(.05f, .83f, 0, .035f, .025f, .03f, .01f).disc(0, .84f, .11f, .03f, .05f, .02f, 14, 0); t.of(M, 2.4f).rod(.005f, coil(.13f, .84f, 0, .018f, .10f, 0, 9, 6)); }
    static void receiver(Thing t) { t.of(P, 2).rod(.018f, arc(0, -.02f, 0, .13f, .07f, .3f, 2.84f, 10)); t.of(M, 3).disc(-.12f, .0f, 0, 0, .035f, .03f, 10, 0).disc(.12f, 0, 0, 0, .035f, .03f, 10, 0); }
    static void clock(Thing t) { t.of(W, .7f).box(0, .98f, 0, .50f, 1.92f, .34f, .024f); t.of(M, 1).disc(0, 1.60f, .14f, .17f, .20f, .03f, 32, 0); t.of(M, 3).gear(-.05f, 1.64f, .05f, .11f, 14, .03f, 0).gear(.08f, 1.53f, .05f, .07f, 9, .03f, .3f).gear(-.08f, 1.50f, 0, .05f, 8, .03f, 0); t.of(D, .5f).rod(.028f, -.11f, .72f, 0, -.11f, .98f, 0).rod(.028f, .12f, .88f, 0, .12f, 1.14f, 0); t.of(M, 2).rod(.004f, -.11f, .98f, 0, -.11f, 1.5f, 0).rod(.004f, .12f, 1.14f, 0, .12f, 1.5f, 0); }
    static void pendulum(Thing t) { t.of(M, 3).rod(.008f, 0, 0, 0, 0, -.86f, 0).disc(0, -.90f, 0, 0, .075f, .03f, 16, 0); }
    static void hands(Thing t) { t.of(D, 2).rod(.009f, 0, 0, .18f, 0, .13f, .18f); }
    static void lightSwitch(Thing t) { t.of(P, 1.4f).box(0, 1.12f, .02f, .15f, .22f, .06f, .012f); t.of(M, 3).box(0, 1.12f, .03f, .04f, .06f, .03f); }
    static void lever(Thing t) { t.of(M, .9f).box(0, .52f, 0, .34f, .18f, .28f, .02f).rod(.02f, 0, 0, 0, 0, .46f, 0); t.of(M, 1).box(0, .02f, 0, .26f, .04f, .22f); t.of(M, 3).gear(0, .52f, .02f, .07f, 9, .03f, 0); }
    static void handle(Thing t) { t.of(M, 2.6f).rod(.016f, 0, 0, 0, 0, .38f, 0); t.of(P, 3).ball(0, .42f, 0, .045f, .045f, .045f, 0); }
    static void plate(Thing t) { t.of(M, 1.2f).box(0, .035f, 0, .74f, .03f, .54f); t.of(M, 3); for (int i = 0; i < 4; i++) t.rod(.006f, coil(i % 2 == 0 ? -.26f : .26f, -.045f, i < 2 ? -.18f : .18f, .03f, 0, .07f, 3, 7)); }
    static void fridge(Thing t) { t.of(P, .55f).box(0, .72f, 0, .60f, 1.40f, .52f, .024f); t.of(M, 1.6f); for (int i = 0; i < 3; i++) for (int k = 0; k < 6; k++) t.rod(.004f, -.27f, .42f + i * .32f, -.2f + k * .08f, .27f, .42f + i * .32f, -.2f + k * .08f); t.of(M, 2).rod(.012f, coil(-.22f, .16f, -.1f, .06f, .44f, 0, 6, 8)); t.of(G, 1.2f).turned(-.16f, .44f, 0, 12, .012f, .045f, 0, .05f, .16f, .02f, .21f, .02f, .26f).turned(-.05f, .44f, 0, 12, .012f, .045f, 0, .05f, .16f, .02f, .21f, .02f, .26f); t.of(F, .8f).ball(.14f, .84f, 0, .08f, .05f, .06f, 0); }
    static void sausage(Thing t, int n) { t.of(F, 1.5f); for (int i = 0; i < n; i++) t.rod(.026f, arc(-.13f * (n - 1) / 2 + i * .13f, .05f, 0, .07f, .035f, .35f, 2.8f, 6)); }
    static void hook(Thing t) { t.of(M, 2).disc(0, 0, 0, .02f, .05f, .03f, 12, 0); }

    static void camera(Thing t) { t.of(P, 1).box(0, 0, 0, .30f, .13f, .13f, .014f); t.of(M, 1.4f).hose(.045f, .010f, .13f, 0, 0, .23f, 0, 0); t.of(G, 6).disc(.18f, 0, 0, 0, .04f, .03f, 10, 0); t.of(M, 3).box(-.05f, 0, 0, .14f, .06f, .05f, .02f); }
    static void key(Thing t, int shape) {
        t.of(D, 3.4f); if (shape == 0) t.disc(-.20f, 0, 0, .055f, .105f, .05f, 18, 0); else if (shape == 1) { t.box(-.29f, 0, 0, .035f, .20f, .05f).box(-.11f, 0, 0, .035f, .20f, .05f).box(-.20f, .085f, 0, .16f, .035f, .05f).box(-.20f, -.085f, 0, .16f, .035f, .05f); } else t.rod(.022f, -.10f, 0, 0, -.18f, .10f, 0, -.27f, .10f, 0, -.30f, .03f, 0, -.20f, -.01f, 0).rod(.022f, -.10f, 0, 0, -.18f, -.10f, 0, -.27f, -.10f, 0, -.30f, -.03f, 0, -.20f, .01f, 0);
        t.box(.06f, 0, 0, .34f, .035f, .05f).box(.20f, -.055f, 0, .035f, .09f, .05f).box(.13f, -.045f, 0, .03f, .07f, .05f);
    }
    static void hip(Thing t) { t.of(D, 1.4f).ball(0, .02f, 0, .034f, .034f, .034f, 0).rod(.015f, 0, .02f, 0, -.05f, -.03f, 0, -.055f, -.20f, 0); t.of(M, 3).ball(.012f, .035f, 0, .046f, .046f, .046f, .012f); }
    static void aid(Thing t) { t.of(M, 5).rod(.013f, 0, .03f, 0, .0f, .045f, -.022f, 0, .01f, -.034f).ball(0, 0, .0f, .018f, .018f, .018f, 0); }
    static void cap(Thing t) { t.of(W, 1.3f).turned(0, 0, -.01f, 18, .02f, .098f, 0, .10f, .035f, .135f, .085f, .12f, .10f, .01f, .11f).box(0, .005f, .13f, .16f, .012f, .10f); }
    static void badge(Thing t) { t.of(M, 5); for (int i = 0; i < 5; i++) { float a = 1.571f + i * 1.2566f; t.flat(.012f, 0, 0, .014f * V.cos(a - .63f), .014f * V.sin(a - .63f), .036f * V.cos(a), .036f * V.sin(a), .014f * V.cos(a + .63f), .014f * V.sin(a + .63f)); } }
    static void belt(Thing t) { t.of(M, 1.6f); hoop(t, 0, 0, 0, .165f, .125f, .012f); t.of(M, 4).box(0, 0, .125f, .05f, .04f, .012f); }
    static void torch(Thing t) { t.of(P, 2.2f).hose(.026f, .010f, 0, 0, -.06f, 0, 0, .12f); t.turnedZ(.12f, .026f, .20f, .055f, .016f); t.of(M, 3).rod(.018f, 0, 0, -.04f, 0, 0, .02f).rod(.018f, 0, 0, .03f, 0, 0, .09f); }
    static void flatCap(Thing t) { t.of(W, 1.6f).ball(0, .01f, .02f, .105f, .05f, .135f, .014f).box(0, -.005f, .15f, .13f, .010f, .07f); }
    static void stethoscope(Thing t) { t.of(M, 3).rod(.007f, -.08f, 0, 0, -.075f, -.16f, .10f, 0, -.24f, .13f, .075f, -.16f, .10f, .08f, 0, 0).rod(.007f, 0, -.24f, .13f, 0, -.36f, .14f); t.of(D, 2).turned(0, -.40f, .14f, 12, 0, .03f, 0, .03f, .02f, .01f, .03f); }
    static void picks(Thing t) { t.of(M, 4).rod(.006f, arc(0, 0, 0, .05f, .05f, 0, 6.28f, 12)); for (int i = 0; i < 4; i++) { float a = -2.2f + i * .42f; t.rod(.006f, .05f * V.cos(a), .05f * V.sin(a), 0, .17f * V.cos(a), .17f * V.sin(a), 0); } }
    static void tail(Thing t) { t.of(Thing.FLESH, 1.6f).ball(0, 0, -.13f, .035f, .04f, .06f, 0); for (int i = 0; i < 7; i++) { float a = (i - 3) * .016f, b = (i % 3 - 1) * .018f; t.rod(.0065f, a * .3f, .01f, -.15f, a, -.07f, -.215f + b, a * 1.7f, -.16f, -.225f + b, a * 1.1f, -.25f, -.20f + b * .5f); } t.of(M, 4); hoop(t, 0, -.005f, -.135f, .04f, .02f, .008f); }
    static void pack(Thing t) { t.of(W, .7f).box(0, 0, -.17f, .28f, .34f, .14f, .014f); t.of(W, 1.2f).rod(.010f, coil(0, -.12f, -.17f, .085f, 0, .14f, 6, 10)); t.of(M, 3).rod(.012f, .02f, .12f, -.17f, .10f, .12f, -.17f, .10f, .08f, -.17f); }
    static void magnet(Thing t) { t.of(D, 1.1f).rod(.028f, -.07f, -.10f, 0, -.07f, -.02f, 0, -.045f, .04f, 0, 0, .06f, 0, .045f, .04f, 0, .07f, -.02f, 0, .07f, -.10f, 0); }
    static void bun(Thing t) { t.of(Thing.FLESH, 1.8f).ball(0, .055f, -.10f, .055f, .055f, .05f, 0).ball(0, .02f, -.02f, .10f, .10f, .115f, .01f); t.of(M, 5).rod(.004f, -.08f, .09f, -.10f, .08f, .02f, -.10f).rod(.004f, .07f, .10f, -.10f, -.07f, .03f, -.11f).rod(.004f, 0, .12f, -.06f, 0, .0f, -.13f); }
    static void glasses(Thing t) { t.of(M, 3).rod(.005f, arc(-.033f, 0, .085f, .028f, .024f, 0, 6.28f, 12)).rod(.005f, arc(.033f, 0, .085f, .028f, .024f, 0, 6.28f, 12)).rod(.005f, -.06f, 0, .085f, -.075f, .005f, -.01f).rod(.005f, .06f, 0, .085f, .075f, .005f, -.01f); }
    static void stick(Thing t) { t.of(W, 5).rod(.013f, 0, -.72f, 0, 0, .02f, 0, 0, .05f, .02f, 0, .05f, .07f, 0, .02f, .09f); }
    static void bag(Thing t) { t.of(P, .55f).box(0, -.30f, 0, .16f, .24f, .30f, .012f); t.of(P, 3).rod(.009f, 0, -.18f, -.10f, 0, -.02f, -.05f, 0, -.02f, .05f, 0, -.18f, .10f); t.of(M, 4).rod(.005f, -.02f, -.40f, -.10f, .03f, -.16f, .13f).rod(.005f, .02f, -.40f, .10f, -.02f, -.17f, -.12f); t.of(A, 1.6f).ball(0, -.33f, 0, .06f, .055f, .06f, 0); t.of(Thing.TOOTH, 2.4f).rod(.010f, -.02f, -.23f, -.06f, .02f, -.24f, -.08f, -.02f, -.25f, -.06f); }
    static void braces(Thing t) { t.of(M, 3); for (int s = -1; s < 2; s += 2) { t.box(s * .075f, .06f, .135f, .03f, .02f, .01f).box(s * .075f, .40f, .12f, .03f, .02f, .01f); } }
    static void phones(Thing t) { t.of(P, 2).rod(.010f, arc(0, .05f, 0, .095f, .13f, 0, 3.14f, 12)); t.of(M, 3).ball(-.095f, .03f, 0, .02f, .04f, .04f, 0).ball(.095f, .03f, 0, .02f, .04f, .04f, 0); }
    static void papers(Thing t) { t.of(P, 2).box(0, 0, .02f, .13f, .01f, .20f); }

    /** A porter's trolley with a case big enough for somebody. x ahead. */
    static void trolley(Thing t) {
        t.of(M, .8f).box(.0f, .20f, 0, .94f, .04f, .62f); t.of(M, 1.6f).rod(.018f, -.47f, .20f, .2f, -.52f, 1.02f, .2f, -.58f, 1.06f, .2f).rod(.018f, -.47f, .20f, -.2f, -.52f, 1.02f, -.2f, -.58f, 1.06f, -.2f).rod(.018f, -.58f, 1.06f, -.2f, -.58f, 1.06f, .2f);
        t.of(W, 1.15f).box(0, .60f, 0, .86f, .74f, .54f, .022f); t.of(W, 1.8f).box(-.26f, .60f, 0, .06f, .76f, .56f, .02f).box(.26f, .60f, 0, .06f, .76f, .56f, .02f); t.of(M, 2.4f).box(-.26f, .84f, .28f, .08f, .08f, .02f).box(.26f, .84f, .28f, .08f, .08f, .02f);
        t.of(W, .8f).turned(.1f, .98f, 0, 16, .012f, .15f, 0, .16f, .15f, .01f, .16f); t.of(A, 1).box(-.18f, 1.10f, 0, .34f, .24f, .34f, .012f).box(-.14f, 1.36f, 0, .30f, .24f, .30f, .012f).box(-.18f, 1.62f, 0, .34f, .24f, .30f, .012f); t.of(M, 2).gear(-.16f, 1.36f, 0, .07f, 9, .03f, 0); t.of(G, 1).turned(-.18f, 1.54f, 0, 10, .012f, .04f, 0, .06f, .06f, .02f, .12f, .03f, .15f);
    }
    static void wheel(Thing t) { t.of(P, 1.6f).disc(0, 0, 0, .03f, .078f, .05f, 16, 0); t.of(M, 4).disc(0, 0, 0, 0, .025f, .07f, 10, 0).box(0, .05f, 0, .012f, .03f, .05f); }

    static void van(Thing t) {
        t.of(M, .5f).box(-.45f, 1.02f, 0, 2.0f, 1.36f, 1.5f, .018f).box(.86f, .78f, 0, .66f, .86f, 1.4f, .018f); t.of(G, .5f).box(.52f, 1.42f, 0, .06f, .50f, 1.2f, .014f); t.of(M, 1.2f).box(-.10f, .30f, 0, 2.6f, .08f, .8f);
        t.of(M, 1.5f).box(.92f, .66f, 0, .36f, .34f, .5f, .04f); t.of(M, 3).gear(.92f, .66f, .3f, .13f, 12, .04f, 0).gear(1.08f, .56f, .3f, .07f, 9, .04f, 0); t.of(M, 2).rod(.022f, .3f, .34f, .2f, -1.3f, .30f, .2f).hose(.05f, .012f, -.9f, .30f, .25f, -1.3f, .30f, .25f); t.of(M, 3).rod(.012f, arc(.30f, 1.02f, .3f, .05f, .16f, 0, 6.28f, 14));
        t.of(W, 1.5f).box(.02f, .66f, 0, .42f, .10f, .8f).box(-.20f, .96f, 0, .08f, .56f, .8f); t.of(M, 3); for (int i = 0; i < 4; i++) t.rod(.004f, coil(-.12f + i * .09f, .50f, .2f, .022f, 0, .12f, 4, 6));
    }
    static void tyre(Thing t) { t.of(P, .8f).disc(0, 0, 0, .20f, .31f, .18f, 24, 0); t.of(M, 2).disc(0, 0, 0, .15f, .20f, .1f, 20, 0).disc(0, 0, 0, 0, .05f, .14f, 10, 0); for (int i = 0; i < 6; i++) { float a = i * 1.047f; t.rod(.012f, .05f * V.cos(a), .05f * V.sin(a), 0, .15f * V.cos(a), .15f * V.sin(a), 0); } }

    // a dog, in pieces that move
    static void dogBody(Thing t) {
        t.of(Thing.FLESH, 1).ball(-.02f, 0, 0, .34f, .13f, .11f, 0).ball(.20f, -.01f, 0, .15f, .16f, .12f, 0); t.of(Thing.BONE, 1); for (int i = 0; i < 15; i++) t.ball(-.33f + i * .045f, .075f + .02f * V.sin(i * .3f), 0, .017f, .022f, .02f, 0);
        for (int i = 0; i < 9; i++) { float x = .24f - i * .042f; t.rod(.0065f, x, .08f, .02f, x - .015f, .03f, .085f, x - .01f, -.06f, .08f, x + .02f, -.12f, .02f); t.rod(.0065f, x, .08f, -.02f, x - .015f, .03f, -.085f, x - .01f, -.06f, -.08f, x + .02f, -.12f, -.02f); } t.of(Thing.BONE, 1).ball(-.32f, .04f, 0, .055f, .045f, .07f, .01f).rod(.012f, .30f, -.10f, 0, .02f, -.13f, 0); t.of(Thing.HEART, 1).ball(.14f, -.03f, 0, .045f, .05f, .04f, 0); t.of(Thing.GUT, 1).ball(-.06f, -.04f, 0, .07f, .05f, .05f, 0);
    }
    static void dogHead(Thing t) { t.of(Thing.BONE, 1).ball(.05f, .02f, 0, .075f, .062f, .055f, .008f).rod(.020f, .10f, .015f, .012f, .22f, -.01f, .008f).rod(.020f, .10f, .015f, -.012f, .22f, -.01f, -.008f).rod(.010f, .04f, -.035f, .03f, .14f, -.055f, .015f, .20f, -.045f, 0); t.of(Thing.TOOTH, 2); for (int i = 0; i < 6; i++) t.rod(.004f, .11f + i * .018f, -.012f, .015f, .11f + i * .018f, -.034f, .015f); t.of(Thing.FLESH, 1).ball(.05f, .01f, 0, .095f, .08f, .07f, 0).ball(.17f, -.01f, 0, .075f, .045f, .04f, 0).ball(-.02f, .03f, .06f, .03f, .075f, .015f, 0).ball(-.02f, .03f, -.06f, .03f, .075f, .015f, 0); t.of(D, 3).ball(.235f, .005f, 0, .014f, .012f, .014f, 0); }
    static void dogNeck(Thing t) { t.of(Thing.BONE, 1); for (int i = 0; i < 6; i++) t.ball(0, .02f + i * .035f, 0, .018f, .016f, .018f, 0); t.of(Thing.FLESH, 1).rod(.07f, 0, -.04f, 0, 0, .24f, 0); t.of(M, 3); hoop(t, 0, .10f, 0, .078f, .075f, .010f); }
    /** One long bone hanging down, len long. */
    static void dogBone(Thing t, float len, float fat) { t.of(Thing.BONE, 1).rod(.013f, 0, 0, 0, 0, -len, 0).ball(0, 0, 0, .02f, .018f, .018f, 0).ball(0, -len, 0, .017f, .015f, .016f, 0); t.of(Thing.FLESH, 1).turned(0, -len, 0, 8, 0, fat * .5f, 0, fat * .8f, len * .5f, fat, len * .9f, fat * .4f, len * 1.1f); }
    static void dogTail(Thing t) { t.of(Thing.BONE, 1); for (int i = 0; i < 8; i++) t.ball(-i * .036f, .001f * i * i, 0, .013f, .009f, .009f, 0); t.of(Thing.FLESH, 1).rod(.022f, 0, 0, 0, -.27f, .06f, 0); }

    /** Things on the back wall that nobody needs: faint, so that they are never taken for something of use. */
    static void decor(Thing t, int k, float x, float y, boolean low) {
        t.at(x, y, -.62f); float g = .55f; switch (k) {
            case 0: t.of(Thing.WOOD, 1.3f * g).box(0, 1.62f, 0, .56f, .42f, .04f, .03f); t.of(Thing.PAPER, 1.2f * g).ball(-.06f, 1.62f, .02f, .10f, .13f, .01f, 0); break;
            case 1: t.of(Thing.METAL, 1.1f * g).rod(.007f, 0, 2.24f, .4f, 0, 1.98f, .4f); t.of(Thing.GLASS, .8f * g).turned(0, 1.76f, .4f, 16, .012f, .22f, 0, .16f, .10f, .05f, .22f); t.of(Thing.METAL, 2 * g).ball(0, 1.80f, .4f, .035f, .05f, .035f, 0); break;
            case 2: t.of(Thing.WOOD, 1.5f * g).box(0, 1.40f, .08f, .74f, .035f, .22f); for (int i = 0; i < 6; i++) t.of(i % 3 == 0 ? Thing.PLASTIC : Thing.PAPER, (i % 3 == 0 ? .5f : 1.5f) * g).box(-.29f + i * .085f, 1.55f - i % 2 * .02f, .08f, .06f, .26f - i % 2 * .04f, .16f); t.of(Thing.GLASS, .8f * g).turned(.29f, 1.42f, .08f, 12, .01f, .05f, 0, .05f, .14f, .02f, .19f, .02f, .24f); break;
            case 3: if (low) { t.of(Thing.WOOD, 1.2f * g).box(0, .44f, .1f, .34f, .035f, .34f).box(0, .74f, -.06f, .34f, .5f, .03f); for (int i = 0; i < 4; i++) t.box(i % 2 == 0 ? -.15f : .15f, .22f, i < 2 ? -.04f : .24f, .03f, .43f, .03f); break; }
            case 4: t.of(Thing.PLASTIC, .5f * g).box(0, 1.68f, .02f, .34f, .34f, .05f, .016f); t.of(Thing.METAL, 2 * g).gear(0, 1.68f, .03f, .09f, 9, .02f, 0).rod(.008f, 0, 1.68f, .06f, .09f, 1.74f, .06f).rod(.008f, 0, 1.68f, .06f, 0, 1.55f, .06f); break;
            case 5: if (low) { t.of(Thing.WOOD, 1.3f * g).turned(.2f, 0, .1f, 12, .014f, .11f, 0, .15f, .26f); t.of(Thing.PLASTIC, .5f * g); for (int i = 0; i < 7; i++) { float a = i * .9f; t.ball(.2f + .15f * V.cos(a), .45f + i * .07f, .1f + .1f * V.sin(a), .10f, .035f, .05f, .006f); } t.of(Thing.WOOD, 1.1f * g).rod(.012f, .2f, .2f, .1f, .2f, .9f, .1f); break; }
            default: t.of(Thing.METAL, .8f * g).hose(.035f, .008f, -.5f, 2.08f, .1f, .5f, 2.08f, .1f); t.of(Thing.METAL, 1.5f * g).ball(0, 2.02f, .1f, .05f, .05f, .05f, 0).rod(.01f, 0, 2.02f, .1f, 0, 1.94f, .1f);
        } t.at(0, 0, 0);
    }
    /** What lies in the ground under a house. */
    static void buried(Thing t, int k, float x, float y) {
        t.at(x, y, 0); float g = .7f; switch (k) {
            case 0: t.of(Thing.BONE, 1.6f * g).ball(.62f, .10f, 0, .17f, .10f, .07f, .02f).rod(.022f, .5f, .1f, 0, .2f, .16f, 0, -.2f, .14f, 0, -.6f, 0, 0, -.95f, -.02f, 0); for (int i = 0; i < 8; i++) { float a = .34f - i * .1f, h = .20f - Math.abs(i - 3) * .03f; t.rod(.010f, a, .15f, 0, a - .03f, .15f - h, .06f, a - .02f, .12f - h, .02f); } t.rod(.016f, .3f, .1f, 0, .4f, -.14f, 0, .52f, -.18f, 0).rod(.016f, -.3f, .1f, 0, -.22f, -.16f, 0, -.1f, -.2f, 0); break;
            case 1: t.of(Thing.WOOD, 1.8f * g).box(0, .16f, 0, .62f, .32f, .4f, .024f); t.of(Thing.METAL, 2.4f * g).box(-.2f, .18f, 0, .04f, .36f, .42f, .01f).box(.2f, .18f, 0, .04f, .36f, .42f, .01f); t.of(Thing.DENSE, 1.2f * g); for (int i = 0; i < 9; i++) t.ball(-.18f + i % 5 * .09f, .05f + i / 5 * .05f, 0, .04f, .014f, .04f, 0); break;
            case 2: t.of(Thing.BONE, 1.8f * g).rod(.030f, -.3f, 0, 0, .3f, .06f, 0).ball(-.32f, .03f, 0, .05f, .045f, .04f, .01f).ball(-.33f, -.03f, 0, .05f, .045f, .04f, .01f).ball(.32f, .10f, 0, .05f, .045f, .04f, .01f).ball(.33f, .03f, 0, .05f, .045f, .04f, .01f); break;
            case 3: t.of(Thing.METAL, 1.2f * g).turned(0, 0, 0, 16, .016f, .02f, 0, .12f, .03f, .16f, .16f, .10f, .26f, .10f, .30f); t.of(Thing.METAL, 2 * g).rod(.02f, .15f, .15f, 0, .28f, .24f, 0).rod(.014f, -.15f, .22f, 0, -.27f, .16f, 0, -.16f, .08f, 0); break;
            default: t.of(Thing.BONE, 1.3f * g); for (int i = 0; i < 22; i++) { float a = i * .52f, q = .06f + i * .012f; t.ball(q * V.cos(a), q * V.sin(a), 0, .035f + i * .001f, .035f + i * .001f, .03f, .008f); }
        } t.at(0, 0, 0);
    }
    /** What stands on a roof. */
    static void roof(Thing t, int k, float x, float y) {
        t.at(x, y, 0); float g = .75f; switch (k) {
            case 0: t.of(Thing.WOOD, 1.2f * g).box(0, .36f, 0, .42f, .72f, .42f, .05f); t.of(Thing.METAL, g).hose(.09f, .014f, 0, .7f, 0, 0, .98f, 0); break;
            case 1: t.of(Thing.METAL, 1.4f * g).rod(.014f, 0, 0, 0, 0, 1.15f, 0).rod(.010f, -.34f, 1.05f, 0, .34f, 1.05f, 0); for (int i = 0; i < 5; i++) t.rod(.008f, -.3f + i * .15f, 1.05f, -.22f + i * .02f, -.3f + i * .15f, 1.05f, .22f - i * .02f).rod(.008f, -.3f + i * .15f, .95f, 0, -.3f + i * .15f, 1.13f, 0); break;
            case 2: t.of(Thing.WOOD, 1.1f * g).turned(0, .3f, 0, 18, .024f, .42f, 0, .42f, .62f, .02f, .86f); t.of(Thing.GLASS, .35f * g).turned(0, .32f, 0, 18, 0, .39f, 0, .39f, .4f); t.of(Thing.METAL, 1.6f * g); for (int i = 0; i < 4; i++) t.rod(.016f, i % 2 == 0 ? -.3f : .3f, 0, i < 2 ? -.3f : .3f, i % 2 == 0 ? -.3f : .3f, .32f, i < 2 ? -.3f : .3f); break;
            default: t.of(Thing.FLESH, .10f).ball(0, .13f, 0, .27f, .13f, .13f, .03f).ball(.27f, .24f, 0, .10f, .09f, .08f, .02f); t.of(Thing.BONE, 1.4f * g).ball(.28f, .24f, 0, .075f, .06f, .055f, .010f).rod(.012f, .2f, .2f, 0, 0, .21f, 0, -.22f, .15f, 0, -.36f, .06f, 0, -.44f, .1f, 0, -.52f, .22f, 0).rod(.008f, .22f, .30f, .04f, .25f, .37f, .04f, .29f, .31f, .04f).rod(.008f, .30f, .30f, -.04f, .33f, .36f, -.04f, .34f, .29f, -.04f); for (int i = 0; i < 6; i++) t.rod(.007f, .12f - i * .06f, .20f, 0, .11f - i * .06f, .08f, .07f, .12f - i * .06f, .03f, 0); t.rod(.009f, .16f, .15f, .05f, .24f, .04f, .05f, .34f, .03f, .05f).rod(.009f, -.2f, .13f, .05f, -.08f, .06f, .06f, -.18f, .02f, .06f);
        } t.at(0, 0, 0);
    }
}
