/* The players: big carnival heads on a paper ruff. scheme is the mood: 0 calm, 1 glad, 2 shocked, 3 sulking. */
static void ruff(int a, int b) {
    float t = atan2f(P.z, P.x), r = sqrtf(P.x * P.x + P.z * P.z);
    float w = .035f * sinf(t * 14); 
    put(fmaxf(fabsf(P.y - .07f - w * ss(.1f, .4f, r)) - .045f, r - .52f) * .6f, a, 0);
    ov(0, .16f, 0, .3f, .12f, .28f, 0, b, .03f);
}
static void ruffP(V *c, V p, int dot) { if (p.y < .17f && c->x > -1) { float t = atan2f(p.z, p.x), r = sqrtf(p.x * p.x + p.z * p.z); if (r > .4f) dab(c, dot, in(fabsf(r - .47f) - .025f)); } }
/* Brows, nose and lips around the middle of a face; z is how far out the face lies there. */
static void face(float x, float y, float z, float k, int brow, int nose, float nr) {
    V q = P; P = mul(sub(P, v3(x, y, z)), 1 / k); float d0 = g.d; G save = g; g.d = 1e9f;
    float in1 = scheme == 3 ? .1f : scheme == 2 ? .27f : .2f, out1 = scheme == 3 ? .235f : scheme == 2 ? .24f : scheme == 1 ? .2f : .175f;
    float ax = fabsf(P.x); V w = P; P.x = ax;
    ca(.075f, in1, .06f, .235f, out1, -.02f, .026f, .02f, brow, 0);
    if (scheme == 1) ov(.235f, -.045f, -.02f, .075f, .06f, .06f, 0, 0, .0f), g.c = save.c;
    P = w; ov(0, -.02f, .07f, nr, nr * .9f, nr * 1.2f, 0, nose, 0);
    G f = g; g = save; P = q;
    float d = f.d * k, h = clampf(.5f + .5f * (g.d - d) / .02f, 0, 1);
    if (wantColour && h > .5f) g.c = f.c;
    g.d = mixf(g.d, d, h) - .02f * h * (1 - h);
}
static void faceP(V *c, float x, float y, float k, int cheek) {
    V q = P; float so = soft; P = mul(sub(P, v3(x, y, 0)), 1 / k); soft /= k; int lip = 0xc22f3a;
    if (P.z * k > .0f) {
    spot(c, -.25f, -.05f, .06f, cheek); spot(c, .25f, -.05f, .06f, cheek);
    if (scheme == 0) { curve(c, -.13f, -.12f, 0, -.21f, .13f, -.12f, .02f, INK); }
    if (scheme == 1) { float d = fmaxf(len(v3(P.x, (P.y + .1f) * .95f, 0)) - .155f, P.y + .1f); dab(c, INK, in(d)); dab(c, 0xe8566f, in(fmaxf(d + .02f, len(v3(P.x, P.y + .26f, 0)) - .085f))); dab(c, WHITE, in(fmaxf(d + .018f, -.14f - P.y))); }
    if (scheme == 2) { dab(c, lip, in(len(v3(P.x * 1.15f, (P.y + .17f), 0)) - .1f)); dab(c, INK, in(len(v3(P.x * 1.15f, (P.y + .17f), 0)) - .072f)); }
    if (scheme == 3) { curve(c, -.12f, -.2f, 0, -.09f, .12f, -.2f, .02f, INK); }
    }
    P = q; soft = so;
}
#define EYES(x, y, k, lid) {{(x) - .125f * (k), (y) + .075f * (k), .078f * (k), lid}, {(x) + .125f * (k), (y) + .075f * (k), .078f * (k), lid}}

static void sun(void) { ruff(0xe0412f, 0x2b6cb8);
    { float x = P.x, y = P.y - .68f, r = sqrtf(x * x + y * y), t = atan2f(y, x), w = fabsf(fmodf(t + 6.2832f + .196f, .3927f) - .196f) / .196f; int big = ((int) floorf((t + 6.2832f + .196f) / .3927f)) & 1;
      float d = fmaxf(fabsf(P.z) - .055f, r - (big ? .60f : .52f) + .17f * w) * .55f; put(d, big ? 0xe8632b : 0xf0932b, .01f); }
    ov(0, .68f, 0, .4f, .4f, .25f, 0, 0xffc62e, .02f); face(0, .68f, .24f, 1, 0xb5482a, 0xf0932b, .06f); }
static void sunP(V *c, V p, V n, int s) { ruffP(c, p, WHITE); if (p.y > .3f && p.z > .1f) { float r = len(v3(p.x, p.y - .68f, 0)), t = atan2f(p.y - .68f, p.x); for (int i = 0; i < 16; i++) { float a = i * .3927f; spot(c, .355f * cosf(a), .68f + .355f * sinf(a), .017f, 0xe0412f); } flower(c, 0, .97f, .06f, 6, 0, 0xe0412f, WHITE); } faceP(c, 0, .68f, 1, 0xf0713c); }
static Model Sun = {"sun", sun, sunP, -.66f, -.02f, .66f, 1.3f, 512, 4, 2, EYES(0, .68f, 1, 0xffc62e), 1};

static void pear(void) { ruff(0xf39a2d, 0x8f3b57); ov(0, .52f, 0, .43f, .36f, .36f, 0, 0xa9c53a, 0); ov(0, .9f, 0, .26f, .3f, .24f, 0, 0xa9c53a, .22f); ca(0, 1.15f, 0, .06f, 1.33f, 0, .03f, .035f, 0x6b3f22, .02f); ov(.2f, 1.27f, .0f, .15f, .06f, .025f, .35f, 0x2f8f4e, .01f); face(0, .66f, .32f, .95f, 0x4d6b1f, 0xc8d94f, .06f); }
static void pearP(V *c, V p, V n, int s) { ruffP(c, p, 0xffe3a0); if (p.z > 0 && p.y > .25f) { dots(c, -.18f, 1.02f, 0, 1.1f, .18f, 1.02f, 5, .018f, 0xe0412f); for (int i = 0; i < 9; i++) spot(c, -.36f + .09f * i, .36f + .03f * ((i * 7) % 3), .012f, 0x6b8f1f); line(c, .1f, 1.24f, .3f, 1.31f, .007f, 0xd9e88a); } faceP(c, 0, .66f, .95f, 0xf0933c); }
static Model Pear = {"pear", pear, pearP, -.55f, -.02f, .55f, 1.4f, 512, 4, 2, EYES(0, .66f, .95f, 0xa9c53a), 1};

static void tomato(void) { ruff(WHITE, 0x2f8f4e); ov(0, .6f, 0, .5f, .42f, .42f, 0, 0xd8322a, 0); { float t = atan2f(P.z, P.x), r = sqrtf(P.x * P.x + P.z * P.z); g.d += .018f * fabsf(cosf(t * 2.5f)) * ss(0, .3f, r) * ss(.3f, .9f, P.y); }
    for (int i = 0; i < 6; i++) { float a = i * 1.047f + .3f; bend(0, 1.0f, 0, .15f * cosf(a), 1.08f, .15f * sinf(a), .3f * cosf(a), .96f, .3f * sinf(a), .045f, .015f, 0x2f8f4e, .02f); } ca(0, 1.0f, 0, .02f, 1.17f, 0, .035f, .04f, 0x2f8f4e, .02f); face(0, .64f, .37f, 1, 0x6b1a1a, 0xef5a45, .065f); }
static void tomatoP(V *c, V p, V n, int s) { ruffP(c, p, 0xe0412f); if (p.y > .2f && p.y < .9f) for (int i = -1; i <= 1; i += 2) { curve(c, i * .42f, .75f, i * .47f, .6f, i * .4f, .42f, .014f, 0xf7a04a); } faceP(c, 0, .64f, 1, 0xf58a5a); }
static Model Tomato = {"tomato", tomato, tomatoP, -.56f, -.02f, .56f, 1.25f, 512, 4, 2, EYES(0, .64f, 1, 0xd8322a), 1};

static void onion(void) { ruff(0x55c3c9, 0xffc93c); ov(0, .58f, 0, .47f, .4f, .4f, 0, 0x9b4d96, 0); ca(0, .85f, 0, 0, 1.12f, 0, .15f, .045f, 0x9b4d96, .2f); { float t = atan2f(P.z, P.x); if (P.y > .3f) g.d += .006f * cosf(t * 20) * ss(1.2f, .8f, P.y); } bend(0, 1.1f, 0, -.05f, 1.25f, 0, -.16f, 1.34f, 0, .035f, .015f, 0x7fae3c, .03f); bend(0, 1.1f, 0, .04f, 1.28f, 0, .15f, 1.38f, 0, .035f, .015f, 0x7fae3c, .03f); face(0, .62f, .36f, 1, 0x43184a, 0xc27abf, .06f); }
static void onionP(V *c, V p, V n, int s) { ruffP(c, p, WHITE); if (p.y > .2f && p.y < 1.12f && p.z > 0) { for (int i = -4; i <= 4; i++) { float x0 = i * .115f; float w = .47f * sqrtf(fmaxf(0, 1 - powf((p.y - .58f) / .5f, 2))) ; if (abs(i) >= 3 || p.y > .88f) dab(c, 0xe3b1df, in(fabsf(p.x - x0 * w * 2.0f) - .006f)); } } faceP(c, 0, .62f, 1, 0xf08aa8); }
static Model Onion = {"onion", onion, onionP, -.55f, -.02f, .55f, 1.43f, 512, 4, 2, EYES(0, .62f, 1, 0x9b4d96), 1};

static void teapot(void) { int b = 0x2f8fb3; ruff(0xffc93c, 0xe0412f); ov(0, .58f, 0, .42f, .37f, .38f, 0, b, 0); bend(.36f, .5f, 0, .56f, .55f, 0, .6f, .85f, 0, .09f, .055f, b, .05f); bend(-.36f, .78f, 0, -.68f, .82f, 0, -.6f, .52f, 0, .045f, .045f, 0xffc93c, .03f); bend(-.6f, .53f, 0, -.56f, .42f, 0, -.38f, .42f, 0, .045f, .045f, 0xffc93c, .03f); ov(0, .92f, 0, .25f, .075f, .25f, 0, 0xffc93c, .03f); ov(0, 1.04f, 0, .07f, .08f, .07f, 0, 0xe0412f, .02f); face(0, .62f, .34f, .95f, 0x123c52, 0xe0412f, .055f); }
static void teapotP(V *c, V p, V n, int s) { ruffP(c, p, WHITE); if (p.z > 0 && p.y > .2f && fabsf(p.x) < .43f && p.y < .9f) { flower(c, -.31f, .77f, .07f, 5, 0, WHITE, 0xe0412f); flower(c, .31f, .77f, .07f, 5, 0, WHITE, 0xe0412f); dots(c, -.32f, .34f, 0, .24f, .32f, .34f, 9, .02f, WHITE); } faceP(c, 0, .62f, .95f, 0xf2a7a0); }
static Model Teapot = {"teapot", teapot, teapotP, -.7f, -.02f, .7f, 1.15f, 512, 4, 2, EYES(0, .62f, .95f, 0x2f8fb3), 1};

static void cactus(void) { int b = 0x2c9a63; ruff(0xb8276a, 0xffc93c); ca(0, .3f, 0, 0, .96f, 0, .33f, .31f, b, 0); { float t = atan2f(P.z, P.x); g.d += .02f * fabsf(cosf(t * 6)) * ss(.25f, .5f, P.y); } bend(.28f, .5f, 0, .58f, .5f, 0, .55f, .82f, 0, .1f, .09f, b, .05f); bend(-.28f, .62f, 0, -.56f, .62f, 0, -.54f, .98f, 0, .09f, .085f, b, .05f);
    for (int i = 0; i < 5; i++) ov(.05f + .08f * cosf(i * 1.257f), 1.3f + .07f * sinf(i * 1.257f), .05f, .065f, .05f, .04f, i * 1.257f, 0xf2607d, .01f); ov(.05f, 1.3f, .08f, .04f, .04f, .04f, 0, 0xffc93c, .01f); face(0, .78f, .3f, .95f, 0x0f4a2e, 0x59bd7a, .055f); }
static void cactusP(V *c, V p, V n, int s) { ruffP(c, p, 0xffc93c); if (p.y > .2f && c->y > c->x && c->y > .1f) for (int j = 0; j < 9; j++) for (int i = -4; i < 5; i++) { float x = i * .15f + (j & 1) * .075f, y = .3f + j * .105f; if (fabsf(x) < .24f && y > .5f && y < 1.08f) continue; line(c, x - .018f, y - .015f, x + .018f, y + .015f, .006f, WHITE); line(c, x - .018f, y + .015f, x + .018f, y - .015f, .006f, WHITE); } faceP(c, 0, .78f, .95f, 0xf08a5a); }
static Model Cactus = {"cactus", cactus, cactusP, -.68f, -.02f, .68f, 1.42f, 512, 4, 2, EYES(0, .78f, .95f, 0x2c9a63), 1};

static void mushroom(void) { ruff(0x2b6cb8, 0xffc93c); ov(0, .5f, 0, .33f, .38f, .31f, 0, 0xf4e3c2, 0); { V q = sub(P, v3(0, .8f, 0)); float d = fmaxf(dEll(q, v3(.6f, .5f, .5f)), -q.y - .02f + .06f * (q.x * q.x)); put(d - .02f, 0xd63a2f, .02f); } face(0, .56f, .29f, .88f, 0x8a5a35, 0xe9c79a, .055f); }
static void mushroomP(V *c, V p, V n, int s) { ruffP(c, p, WHITE); if (p.y > .78f && c->x > c->y * 2) { spot(c, -.3f, .98f, .085f, WHITE); spot(c, .02f, 1.1f, .1f, WHITE); spot(c, .34f, .95f, .075f, WHITE); spot(c, -.12f, 1.24f, .045f, WHITE); spot(c, .2f, 1.22f, .05f, WHITE); spot(c, -.5f, .88f, .045f, WHITE); spot(c, .52f, .87f, .04f, WHITE); spot(c, -.12f, .9f, .035f, WHITE); spot(c, .17f, .89f, .035f, WHITE); } faceP(c, 0, .56f, .88f, 0xf08a7a); }
static Model Mushroom = {"mushroom", mushroom, mushroomP, -.66f, -.02f, .66f, 1.36f, 512, 4, 2, EYES(0, .56f, .88f, 0xf4e3c2), 1};

static void snowman(void) { ruff(0xe0412f, 0xe0412f); ov(0, .58f, 0, .42f, .41f, .38f, 0, 0xe9f0f2, 0); { V q = P; ov(0, .93f, 0, .44f, .045f, .4f, 0, 0x2a3350, .01f); bx(0, 1.12f, 0, .27f, .2f, .25f, .06f, .0f, 0x2a3350, .02f); P = q; } ca(0, .62f, .36f, .05f, .6f, .62f, .05f, .012f, 0xf0832b, .01f); face(0, .62f, .34f, 1, 0x2a3350, 0xf0832b, .05f); }
static void snowmanP(V *c, V p, V n, int s) { ruffP(c, p, WHITE); if (p.y > .94f) { dab(c, 0xe0412f, in(fabsf(p.y - 1.0f) - .04f) * (fabsf(p.x) < .3f)); flower(c, .15f, 1.02f, .08f, 5, 0, WHITE, 0xffc93c); } else if (p.z > 0) dots(c, -.3f, .32f, 0, .22f, .3f, .32f, 7, .02f, 0x55a7c9); faceP(c, 0, .62f, 1, 0xf2a7a0); }
static Model Snowman = {"snowman", snowman, snowmanP, -.56f, -.02f, .56f, 1.36f, 512, 4, 2, EYES(0, .62f, 1, 0xe9f0f2), 1};

static void moon(void) { ruff(0x3a3f8f, 0xffc93c); { V q = sub(P, v3(0, .72f, 0)); float a = len(v3(q.x, q.y, 0)) - .52f, b = .4f - len(v3(q.x - .36f, q.y - .12f, 0)); float d2 = fmaxf(a, b), dz = fabsf(P.z) - .02f; float w = .22f; d2 += w * .8f; float d = len(v3(fmaxf(d2, 0), fmaxf(dz, 0), 0)) + fminf(fmaxf(d2, dz), 0) - w * .8f; put(d * .8f, 0xf2e2a8, .03f); }
    ca(-.28f, 1.16f, 0, -.52f, 1.12f, -.03f, .1f, .02f, 0x5a56b8, .03f); face(-.18f, .7f, .17f, .78f, 0x5a4a7a, 0xe8c76a, .075f); }
static void moonP(V *c, V p, V n, int s) { ruffP(c, p, 0xffc93c); if (p.y > .25f && c->x > .5f) { ring(c, .16f, .4f, .05f, .01f, 0xc9ae62); ring(c, -.16f, 1.05f, .04f, .01f, 0xc9ae62); spot(c, .28f, .36f, .02f, 0xc9ae62); spot(c, .02f, 1.14f, .025f, 0xc9ae62); flower(c, -.38f, .47f, .05f, 5, 0, 0x5a56b8, WHITE); } faceP(c, -.18f, .7f, .78f, 0xe89a7a); }
static Model Moon = {"moon", moon, moonP, -.62f, -.02f, .62f, 1.32f, 512, 4, 2, EYES(-.18f, .7f, .78f, 0xf2e2a8), 1};

static void pumpkin(void) { ruff(0x7a4fb0, 0x2f8f4e); ov(0, .58f, 0, .54f, .4f, .42f, 0, 0xe8761f, 0); { float t = atan2f(P.z, P.x * .8f), r = sqrtf(P.x * P.x + P.z * P.z); g.d += .045f * powf(fabsf(cosf(t * 4)), 3) * ss(.05f, .3f, r); } bend(0, .94f, 0, 0, 1.1f, 0, .1f, 1.18f, 0, .06f, .05f, 0x4d7a2a, .04f); bend(.05f, 1.02f, 0, .25f, 1.2f, 0, .3f, 1.02f, .05f, .02f, .015f, 0x4d7a2a, .01f); face(0, .62f, .37f, 1, 0x6b2f0f, 0xf6a13c, .06f); }
static void pumpkinP(V *c, V p, V n, int s) { ruffP(c, p, 0xffc93c); if (p.z > 0 && p.y > .22f && p.y < .95f) for (int i = -1; i <= 1; i += 2) { leaf(c, i * .42f, .75f, i * .47f, .45f, .025f, 0xffc93c); leaf(c, i * .33f, .84f, i * .39f, .72f, .018f, 0xffc93c); } faceP(c, 0, .62f, 1, 0xd8432f); }
static Model Pumpkin = {"pumpkin", pumpkin, pumpkinP, -.6f, -.02f, .6f, 1.27f, 512, 4, 2, EYES(0, .62f, 1, 0xe8761f), 1};

static void volcano(void) { int b = 0x6a4660; ruff(0xe0412f, 0xffc93c); { float r = sqrtf(P.x * P.x + P.z * P.z), h = P.y; float d = fmaxf((r - mixf(.54f, .2f, clampf((h - .15f) / .85f, 0, 1.1f))) * .85f, fmaxf(.12f - h, h - 1.02f)); d = fmaxf(d, .14f - len(sub(P, v3(0, 1.08f, 0)))); put(d - .04f, b, .02f); }
    for (int i = 0; i < 3; i++) { float a = 1.0f + i * .75f; } bend(-.02f, .98f, 0, -.06f, 1.2f, 0, -.22f, 1.3f, 0, .11f, .04f, 0xf0632b, .06f); bend(.02f, .98f, 0, .05f, 1.25f, 0, .02f, 1.42f, 0, .12f, .04f, 0xffb52e, .06f); bend(.05f, .98f, 0, .1f, 1.15f, 0, .26f, 1.24f, 0, .1f, .04f, 0xe0412f, .06f); face(0, .56f, .34f, 1, 0x2a1526, 0xf0832b, .065f); }
static void volcanoP(V *c, V p, V n, int s) { ruffP(c, p, WHITE); if (p.y > .55f && p.y < 1.06f && c->x < .3f) { float e = .83f + .07f * sinf(p.x * 24) + .07f * sinf(p.x * 11 + 1); dab(c, 0xffb52e, in(e - .035f - p.y)); dab(c, 0xe0412f, in(e - p.y)); } if (p.y < .5f && p.z > 0) dots(c, -.44f, .3f, 0, .16f, .44f, .3f, 11, .02f, 0xffb52e); faceP(c, 0, .56f, 1, 0xe0613c); }
static Model Volcano = {"volcano", volcano, volcanoP, -.72f, -.02f, .72f, 1.48f, 512, 4, 2, EYES(0, .56f, 1, 0x6a4660), 1};

/* The coach: an owl with golden glasses. The brows and the beak carry the mood. */
static void owl(void) { int b = 0x7d5aa6; ruff(0xffc93c, 0x2f9c6d); ov(0, .62f, 0, .47f, .45f, .38f, 0, b, 0);
    for (int i = -1; i <= 1; i += 2) { float up = scheme == 3 ? -.10f : scheme == 2 ? .05f : 0; bend(i * .22f, .96f, .02f, i * .36f, 1.10f + up, .02f, i * .46f, 1.24f + up, 0, .10f, .025f, 0x5d3f87, .06f); ov(i * .19f, .70f, .32f, .165f, .165f, .055f, 0, 0xf6e6c4, .01f);
        V q = sub(P, v3(i * .19f, .70f, .385f)); float r = sqrtf(q.x * q.x + q.y * q.y) - .165f; put(sqrtf(r * r + q.z * q.z) - .020f, 0xf2b01e, 0);
        ov(i * .45f, .50f, .06f, .09f, .20f, .16f, i * .25f, 0x5d3f87, .03f); }
    { V q = sub(P, v3(0, .73f, .40f)); float d = fmaxf(fabsf(q.x) - .03f, fabsf(sqrtf(q.x * q.x + (q.y + .03f) * (q.y + .03f)) - .035f) - .012f); put(fmaxf(d, fabsf(q.z) - .02f), 0xf2b01e, 0); }
    float o = scheme == 1 ? .07f : scheme == 2 ? .05f : 0; ca(0, .62f, .36f, 0, .51f, .44f, .065f, .02f, 0xf0832b, .01f); if (o > 0) ca(0, .53f - o * .3f, .34f, 0, .47f - o, .40f, .045f, .015f, 0xd96a1c, .01f); }
static void owlP(V *c, V p, V n, int s) { ruffP(c, p, WHITE); if (p.z > 0 && p.y > .18f && p.y < .5f && fabsf(p.x) < .30f) for (int j = 0; j < 4; j++) for (int i = -2; i <= 2; i++) { float x = i * .13f + (j & 1) * .065f, y = .22f + j * .075f; if (fabsf(x) < .27f) curve(c, x - .04f, y + .02f, x, y - .035f, x + .04f, y + .02f, .010f, 0xf6e6c4); }
    if (p.z > 0 && p.y > .92f && c->x > .1f) { flower(c, 0, .98f, .06f, 6, 0, 0xffc93c, 0xe0412f); }
    if (scheme == 1 && p.z > 0) { spot(c, -.36f, .52f, .05f, 0xf08a8a); spot(c, .36f, .52f, .05f, 0xf08a8a); } }
static Model Owl = {"owl", owl, owlP, -.62f, -.02f, .62f, 1.32f, 512, 4, 2, {{-.18f, .70f, .125f, 0x7d5aa6}, {.18f, .70f, .125f, 0x7d5aa6}}, 1};
#define PEOPLE &Owl, &Sun, &Pear, &Tomato, &Onion, &Teapot, &Cactus, &Mushroom, &Snowman, &Moon, &Pumpkin, &Volcano
