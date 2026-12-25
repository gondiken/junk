/* The animals. Each has a shape and its paint; scheme 1 is the second coat a player can win. */
#define AZ float az = fabsf(P.z); V keep = P; P.z = az;
#define ZA P = keep;
#define WHITE 0xf4ead2
#define INK 0x231c22

static void elephant(void) { int b = 0x2f7fc1;
    AZ ov(-.1f, .92f, 0, .74f, .52f, .5f, 0, b, 0); ov(-.02f, 1.12f, 0, .55f, .3f, .4f, 0, b, .2f);
    leg(-.5f, .24f, .85f, .21f, .22f, b, .1f); leg(.3f, .24f, .85f, .2f, .22f, b, .1f);
    ov(.68f, 1.06f, 0, .36f, .37f, .33f, 0, b, .1f); ov(.4f, 1.02f, .36f, .27f, .36f, .06f, .12f, 0x3f93d6, .02f);
    bend(.92f, .98f, 0, 1.22f, .85f, 0, 1.1f, .4f, 0, .17f, .09f, b, .12f); ca(1.1f, .4f, 0, 1.24f, .3f, 0, .09f, .08f, b, .05f);
    ca(.86f, .82f, .2f, 1.08f, .72f, .24f, .055f, .03f, WHITE, .01f); ca(-.8f, 1.05f, 0, -.93f, .68f, 0, .045f, .035f, b, .05f); ov(-.95f, .62f, 0, .055f, .09f, .055f, 0, 0xe8483b, .01f); ZA flat(0);
}
static void elephantP(V *c, V p, V n, int s) {
    int cloth = s ? 0x1f8a70 : 0xe0412f, trim = s ? 0xf6c445 : 0xffc93c, pet = s ? 0xf58fb0 : WHITE;
    if (s) *c = mul(*c, 1.f), dab(c, 0x8c5bb5, ss(.0f, .05f, c->z - c->x * 1.2f - .1f));
    float d = fmaxf(fabsf(p.x + .16f) - .37f, .78f - .1f * cosf(p.x * 17) - p.y); int head = p.x > .22f && n.z > -.5f;
    if (!head) { dab(c, trim, in(d - .055f)); dab(c, cloth, in(d)); 
        if (d < .06f) { flower(c, -.16f, 1.02f, .17f, 7, .2f, pet, trim); dots(c, -.48f, .86f, -.16f, .74f, .16f, .86f, 7, .026f, trim); leaf(c, -.42f, 1.02f, -.42f, 1.3f, .05f, pet); leaf(c, .1f, 1.02f, .1f, 1.3f, .05f, pet); } }
    if (p.y < .13f) dab(c, WHITE, in(p.y - .1f - .03f * cosf(p.x * 55)));
    if (p.y < .5f && p.y > .1f && p.x < .6f) { dots(c, -.68f, .3f, -.5f, .26f, -.3f, .3f, 4, .025f, trim); dots(c, .12f, .3f, .3f, .26f, .5f, .3f, 4, .025f, trim); }
    dab(c, s ? 0xf58fb0 : 0xf2a3a8, in(len(v3((p.x - .41f) / 1, (p.y - 1.0f) / 1.5f, 0)) - .12f) * (p.z > .3f));
    for (int i = 0; i < 5; i++) { float y = .84f - i * .1f; if (p.x > .95f) line(c, 1.0f, y, 1.32f, y + .03f, .012f, trim); }
    flower(c, .72f, 1.28f, .1f, 6, 0, trim, cloth);
}
static Model Elephant = {"elephant", elephant, elephantP, -1.05f, -.05f, 1.4f, 1.55f, 512, 2, 1, {{.83f, 1.12f, .075f, 0x2f7fc1}}, 1.5f};

static void tortoise(void) { int s = 0x9cc24a;
    AZ leg(-.42f, .26f, .4f, .13f, .15f, s, 0); leg(.4f, .26f, .4f, .13f, .15f, s, .03f);
    ov(0, .3f, 0, .66f, .16f, .46f, 0, s, .06f);
    { float d = fmaxf(dEll(sub(P, v3(0, .3f, 0)), v3(.7f, .56f, .52f)), .3f - P.y); put(d - .02f, 0x1f7a55, .01f); }
    ca(.58f, .34f, 0, .84f, .5f, 0, .12f, .12f, s, .06f); ov(.93f, .56f, 0, .2f, .16f, .15f, .1f, s, .06f); ca(-.6f, .27f, 0, -.8f, .2f, 0, .06f, .02f, s, .05f); ZA flat(0);
}
static void tortoiseP(V *c, V p, V n, int s) {
    int a = s ? 0xd8432f : 0x1f7a55, b = s ? 0xffe3a0 : 0xf7a823, w = WHITE;
    if (p.y > .3f && fabsf(p.x) < .74f && !(p.x > .55f && p.y < .75f && p.z < .15f && p.y < .3f + .5f * sqrtf(fmaxf(0, 1 - p.x * p.x / .49f)) - .1f)) {
        if (c->y > .1f && c->x < .1f) {
        dab(c, a, 1);
        /* Six-sided plates. */
        float u = p.x / .15f, v = (p.y - .33f) / .13f, best = 9, bx = 0, by = 0;
        for (int j = -1; j < 5; j++) for (int i = -6; i < 7; i++) { float hx = (i + (j & 1) * .5f) * 1.9f, hy = j * 1.65f, d = (hx - u) * (hx - u) + (hy - v) * (hy - v); if (d < best) { best = d; bx = u - hx; by = v - hy; } }
        float h = fmaxf(fabsf(bx), fabsf(bx) * .5f + fabsf(by) * .87f);
        dab(c, w, in((h - .78f) * .14f)); dab(c, b, in((h - .6f) * .14f)); dab(c, a, in((h - .2f) * .14f));
        }
    }
    dab(c, s ? 0xffe3a0 : 0xf7a823, in(fabsf(p.y - .315f) - .03f) * (fabsf(p.x) < .73f));
    if (p.x > .7f) { line(c, .78f, .62f, .76f, .34f, .014f, 0xe0412f); line(c, .72f, .6f, .7f, .32f, .014f, 0xe0412f); curve(c, .98f, .49f, 1.05f, .47f, 1.12f, .53f, .012f, INK); spot(c, .97f, .53f, .035f, 0xf0857a); }
    if (p.y < .2f) dots(c, -.55f, .1f, 0, .1f, .53f, .1f, 9, .022f, WHITE);
}
static Model Tortoise = {"tortoise", tortoise, tortoiseP, -.85f, -.05f, 1.18f, .95f, 512, 2, 1, {{.98f, .62f, .058f, 0x9cc24a}}, 1.1f};

static void croc(void) { int b = 0x27a077, y = 0xf3cf5b;
    AZ leg(-.5f, .22f, .3f, .11f, .14f, b, 0); leg(.38f, .22f, .3f, .11f, .14f, b, .02f);
    ca(-.55f, .34f, 0, .4f, .34f, 0, .2f, .19f, b, .06f); bend(-.55f, .33f, 0, -1.05f, .3f, 0, -1.4f, .5f, 0, .18f, .035f, b, .08f);
    ov(.62f, .37f, 0, .27f, .19f, .2f, 0, b, .07f); bx(1.0f, .4f, 0, .42f, .07f, .13f, .06f, -.03f, b, .05f); bx(.96f, .27f, 0, .4f, .05f, .12f, .04f, .0f, y, .02f);
    ov(.6f, .53f, .1f, .1f, .09f, .08f, 0, b, .04f); ov(1.36f, .47f, .05f, .055f, .04f, .05f, 0, b, .03f); ZA flat(0);
}
static void crocP(V *c, V p, V n, int s) {
    int zig = s ? 0xf6c445 : 0xe9f2d0, dot = s ? 0xf2607d : 0xf7a823;
    if (s && c->y > c->x) dab(c, 0x3f63c4, 1);
    float t = fabsf(p.x * 6 - floorf(p.x * 6) - .5f) * 2;
    if (p.x < .52f && p.y < .27f + .05f * t && p.y > .12f) dab(c, 0xf3cf5b, in(p.y - .2f - .06f * t));
    if (p.x < .5f && p.x > -1.3f) { float top = .43f + .0f * p.x; dab(c, zig, in(fabsf(p.y - top - .06f * (t - .5f) - (p.x < -.6f ? -.13f * (p.x + .6f) - .05f : 0)) - .014f)); }
    dots(c, -1.0f, .335f, -.4f, .31f, .45f, .33f, 9, .033f, dot); dots(c, -1.0f, .335f, -.4f, .31f, .45f, .33f, 9, .014f, zig);
    if (p.x > .62f) { float u = p.x * 9, w = fabsf(u - floorf(u) - .5f) * 2; dab(c, WHITE, in(fabsf(p.y - .325f) - .035f * w)); curve(c, .55f, .3f, .6f, .36f, .72f, .325f, .012f, INK); }
    if (p.y < .1f) dots(c, -.6f, .05f, 0, .05f, .5f, .05f, 11, .018f, WHITE);
    for (int i = 0; i < 4; i++) leaf(c, .82f + i * .13f, .45f, .88f + i * .13f, .4f, .02f, dot);
}
static Model Croc = {"croc", croc, crocP, -1.48f, -.05f, 1.48f, .7f, 512, 2, 1, {{.63f, .55f, .062f, 0x27a077}}, 1.0f};

static void pig(void) { int b = 0xf29aa5;
    AZ ov(-.06f, .62f, 0, .62f, .41f, .42f, 0, b, 0); ov(-.1f, .82f, 0, .45f, .2f, .3f, 0, b, .15f);
    leg(-.38f, .22f, .42f, .13f, .12f, b, .06f); leg(.26f, .22f, .42f, .13f, .12f, b, .06f);
    ov(.5f, .68f, 0, .29f, .28f, .28f, 0, b, .09f); ca(.68f, .62f, 0, .84f, .6f, 0, .14f, .15f, 0xf7b7bb, .04f);
    ov(.44f, .95f, .17f, .1f, .17f, .045f, -.45f, 0xe2607c, .03f); bend(-.66f, .68f, 0, -.88f, .62f, 0, -.8f, .84f, .02f, .035f, .03f, b, .03f); ZA flat(0);
}
static void pigP(V *c, V p, V n, int s) {
    int a = s ? 0x2b6cb8 : 0xd6245c, h = s ? 0xffd24a : 0xffd24a, l = s ? 0x36a07c : 0x2f9c6d;
    if (p.x < .32f) { curve(c, -.6f, .62f, -.3f, .45f, 0, .66f, .02f, l); curve(c, 0, .66f, .15f, .78f, .28f, .6f, .018f, l);
        leaf(c, -.34f, .55f, -.44f, .42f, .04f, l); leaf(c, -.12f, .58f, -.02f, .43f, .04f, l); leaf(c, .1f, .72f, .16f, .88f, .035f, l);
        flower(c, -.4f, .74f, .15f, 6, 0, a, h); flower(c, -.02f, .84f, .13f, 6, .3f, a, h); flower(c, .16f, .52f, .11f, 6, .8f, a, h); flower(c, -.22f, .38f, .09f, 6, .1f, a, h);
        dots(c, -.6f, .9f, -.3f, 1.08f, .1f, 1.0f, 6, .02f, WHITE); }
    if (p.x > .86f) { dab(c, a, in(len(v3(0, (p.y - .66f), 0)) - .028f) * .8f); dab(c, a, in(fabsf(p.y - .55f) - .028f) * .8f); }
    curve(c, .56f, .5f, .66f, .44f, .76f, .5f, .013f, INK); spot(c, .47f, .57f, .06f, s ? 0xf26a7a : 0xe8566f);
    if (p.y < .12f) dab(c, a, in(p.y - .09f));
}
static Model Pig = {"pig", pig, pigP, -.95f, -.05f, 1.05f, 1.2f, 512, 2, 1, {{.6f, .76f, .062f, 0xf29aa5}}, 1.0f};

static void cat(void) { int b = 0x35323d;
    AZ ov(-.02f, .38f, 0, .36f, .4f, .32f, 0, b, 0); leg(.0f, .1f, .16f, .32f, .33f, b, .05f); ov(.0f, .66f, 0, .23f, .25f, .22f, 0, b, .1f);
    ov(.02f, 1.02f, 0, .29f, .25f, .25f, 0, b, .04f); ca(.18f, .5f, .22f, .2f, .08f, .3f, .085f, .09f, b, .04f);
    ZA
    { V q = P; for (int i = -1; i <= 1; i += 2) { P = q; ca(.02f + i * .18f, 1.16f, .02f, .02f + i * .24f, 1.38f, .0f, .1f, .03f, b, .04f); } P = q; }
    ca(-.02f, .5f, .24f, -.06f, .08f, .3f, .085f, .09f, b, .04f);
    ov(.03f, .93f, .22f, .1f, .075f, .07f, 0, WHITE, .03f); bend(-.3f, .12f, -.05f, -.72f, .06f, 0, -.66f, .5f, 0, .075f, .055f, b, .05f); flat(0);
}
static void catP(V *c, V p, V n, int s) {
    int a = s ? 0x25a6a0 : 0xe8483b, y = 0xffc93c; 
    if (s && c->x < .1f) dab(c, 0xe98a2b, 1);
    dab(c, WHITE, in(len(v3((p.x - .06f) / 1, (p.y - .52f) / 1.7f, 0)) - .125f) * (p.z > .1f));
    if (p.y < .8f && p.y > .68f && fabsf(p.x) < .4f) { dab(c, a, in(fabsf(p.y - .755f) - .04f)); }
    spot(c, .04f, .7f, .055f, y); 
    if (p.x < -.4f) for (int i = 0; i < 4; i++) dab(c, a, in(fabsf(p.y - .2f - i * .1f) - .02f));
    dab(c, a, in(.46f - p.y) * (p.x < -.55f));
    dab(c, 0xf08a8f, in(dCap(v3(p.x, p.y, 0), v3(-.17f, 1.2f, 0), v3(-.2f, 1.33f, 0), .05f, .01f)) * (p.z > .04f)); dab(c, 0xf08a8f, in(dCap(v3(p.x, p.y, 0), v3(.21f, 1.2f, 0), v3(.24f, 1.33f, 0), .05f, .01f)) * (p.z > .04f));
    leaf(c, .02f, 1.26f, .02f, 1.1f, .03f, y); leaf(c, -.07f, 1.24f, -.05f, 1.12f, .02f, y); leaf(c, .11f, 1.24f, .09f, 1.12f, .02f, y);
    spot(c, .03f, .965f, .032f, a); curve(c, .03f, .94f, .0f, .88f, -.05f, .905f, .01f, INK); curve(c, .03f, .94f, .06f, .88f, .11f, .905f, .01f, INK);
    for (int i = 0; i < 3; i++) { line(c, -.1f, .94f - i * .03f, -.24f, .97f - i * .05f, .006f, y); line(c, .16f, .94f - i * .03f, .29f, .97f - i * .05f, .006f, y); }
    if (p.x < -.08f && p.y < .6f) { flower(c, -.2f, .34f, .1f, 5, .3f, a, y); dots(c, -.33f, .5f, -.36f, .3f, -.27f, .14f, 4, .02f, y); }
    if (p.y < .09f) dab(c, WHITE, in(p.y - .075f) * (p.x > -.16f && p.z > .2f));
}
static Model Cat = {"cat", cat, catP, -.82f, -.05f, .52f, 1.45f, 512, 2, 2, {{-.09f, 1.06f, .062f, 0x35323d}, {.14f, 1.06f, .062f, 0x35323d}}, .9f};

static void giraffe(void) { int b = 0xf4b93a;
    AZ ov(-.05f, .84f, 0, .46f, .25f, .26f, .08f, b, 0); leg(-.36f, .14f, .85f, .085f, .1f, b, .06f); leg(.24f, .14f, .85f, .085f, .1f, b, .06f);
    ca(.26f, .92f, 0, .5f, 1.62f, 0, .17f, .1f, b, .1f); ov(.6f, 1.72f, 0, .19f, .14f, .13f, -.1f, b, .05f); ca(.7f, 1.7f, 0, .86f, 1.65f, 0, .1f, .09f, 0xfbdc9a, .04f);
    ca(.52f, 1.82f, .06f, .5f, 1.96f, .07f, .025f, .04f, 0xb5482a, .01f); ov(.42f, 1.78f, .12f, .1f, .05f, .03f, .3f, b, .02f);
    ca(-.48f, .9f, 0, -.6f, .6f, 0, .035f, .025f, b, .03f); ov(-.61f, .55f, 0, .04f, .07f, .04f, 0, 0xb5482a, .01f); ZA flat(0);
}
static void giraffeP(V *c, V p, V n, int s) {
    int a = s ? 0x2f8f9d : 0xc4502b, w = s ? 0xfff1c7 : 0xfff1c7;
    if (s && c->x > .5f && c->z < .3f) dab(c, 0xf7d9a8, 1);
    if (p.y > .35f && p.x < .62f && !(p.y > 1.6f)) { float best = 9, d2 = 9; V q = mul(p, 5.6f); int bi = floorf(q.x), bj = floorf(q.y);
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { float ox = bi + i + .2f + .6f * hash(bi + i, bj + j, 3), oy = bj + j + .2f + .6f * hash(bi + i, bj + j, 8), d = sqrtf((ox - q.x) * (ox - q.x) + (oy - q.y) * (oy - q.y)); if (d < best) { d2 = best; best = d; } else if (d < d2) d2 = d; }
        dab(c, a, in((.16f - (d2 - best)) * .18f)); dab(c, w, in((best - .17f) * .18f)); }
    if (p.y < .14f) dab(c, a, in(p.y - .11f));
    spot(c, .6f, 1.66f, .04f, 0xef7f6b); curve(c, .72f, 1.63f, .82f, 1.57f, .92f, 1.63f, .01f, INK); spot(c, .9f, 1.7f, .014f, INK);
    if (p.x < .4f && p.y > .3f && p.y < .36f) dab(c, w, in(fabsf(p.y - .33f) - .012f));
}
static Model Giraffe = {"giraffe", giraffe, giraffeP, -.68f, -.05f, 1.0f, 2.05f, 512, 2, 1, {{.63f, 1.76f, .05f, 0xf4b93a}}, .9f};

static void dachs(void) { int b = 0xb9562c;
    AZ ca(-.72f, .42f, 0, .66f, .42f, 0, .22f, .22f, b, 0); leg(-.74f, .13f, .4f, .1f, .12f, b, .05f); leg(.62f, .13f, .4f, .1f, .12f, b, .05f);
    ca(.72f, .52f, 0, .92f, .74f, 0, .16f, .15f, b, .08f); ov(.98f, .78f, 0, .2f, .17f, .17f, 0, b, .05f); ca(1.08f, .74f, 0, 1.32f, .69f, 0, .1f, .07f, b, .06f); ov(1.39f, .73f, 0, .05f, .045f, .05f, 0, INK, .01f);
    ov(.86f, .67f, .17f, .09f, .2f, .045f, .15f, 0x7c3320, .02f); ca(-.92f, .5f, 0, -1.18f, .74f, 0, .05f, .025f, b, .05f); ZA flat(0);
}
static void dachsP(V *c, V p, V n, int s) {
    int a = s ? 0xd9385a : 0x1c9aa8, y = 0xffd24a, w = WHITE;
    if (s && c->x > c->z && p.x < 1.3f && c->x > .15f) dab(c, 0x44464f, 1);
    float e = fabsf(p.x + .04f) - .52f;
    if (p.y > .28f) { dab(c, y, in(e - .035f)); dab(c, a, in(e)); if (e < 0) { float t = p.x * 4.6f, u = fabsf(t - floorf(t) - .5f) * 2; dab(c, w, in(fabsf(p.y - .43f - .1f * (u - .5f)) - .018f)); dots(c, -.47f, .58f, 0, .58f, .45f, .58f, 8, .02f, y); dots(c, -.47f, .3f, 0, .3f, .45f, .3f, 8, .02f, y); } }
    if (p.x > .66f && p.x < .95f && p.y < .75f && p.z < .15f) dab(c, a, in(dCap(v3(p.x, p.y, 0), v3(.68f, .72f, 0), v3(.93f, .55f, 0), .03f, .03f)));
    curve(c, 1.1f, .68f, 1.2f, .62f, 1.32f, .66f, .011f, INK); if (p.y < .1f) dab(c, w, in(p.y - .08f));
    spot(c, 1.03f, .89f, .025f, 0xe89a5c);
}
static Model Dachs = {"dachs", dachs, dachsP, -1.25f, -.05f, 1.48f, 1.02f, 512, 2, 1, {{1.04f, .83f, .05f, 0xb9562c}}, 1.0f};

static void bear(void) { int b = 0x8a4a2f;
    AZ ov(0, .5f, 0, .46f, .5f, .4f, 0, b, 0); leg(0, 0, .2f, .4f, .42f, b, .06f); ov(.0f, 1.14f, 0, .35f, .31f, .31f, 0, b, .05f); 
    ZA
    { V q = P; for (int i = -1; i <= 1; i += 2) { P = q; P.x = i * q.x; ov(.27f, 1.38f, 0, .11f, .11f, .07f, 0, b, .03f); ca(.36f, .74f, .1f, .46f, .42f, .28f, .12f, .11f, b, .05f); ca(.26f, .13f, .3f, .32f, .13f, .5f, .13f, .13f, b, .04f); } P = q; }
    ov(0, 1.05f, .28f, .15f, .115f, .1f, 0, 0xe9c79a, .03f); flat(0);
}
static void bearP(V *c, V p, V n, int s) {
    int a = s ? 0x3d7fc9 : 0xe0412f, y = 0xffc93c, w = WHITE; V o = P;
    if (s && c->x > c->z && c->x < .4f) dab(c, 0xe7dcc8, 1);
    if (p.z > .15f) { dab(c, w, in(len(v3(p.x, (p.y - .5f) / 1.2f, 0)) - .27f)); dab(c, a, in(len(v3(p.x, (p.y - .5f) / 1.2f, 0)) - .235f));
        if (p.y > .2f && p.y < .82f) { flower(c, 0, .5f, .17f, 8, 0, w, y); for (int i = 0; i < 8; i++) { float t = i * .785f + .39f; spot(c, .2f * cosf(t), .5f + .235f * sinf(t), .018f, y); } } }
    spot(c, 0, 1.11f, .05f, INK); line(c, 0, 1.1f, 0, 1.03f, .009f, INK); curve(c, 0, 1.03f, -.04f, .97f, -.09f, 1.0f, .01f, INK); curve(c, 0, 1.03f, .04f, .97f, .09f, 1.0f, .01f, INK);
    spot(c, -.22f, 1.05f, .05f, 0xe2725b); spot(c, .22f, 1.05f, .05f, 0xe2725b);
    for (int i = -1; i <= 1; i += 2) { spot(c, i * .28f, 1.38f, .06f, a); if (p.z > .4f && p.y < .3f) { spot(c, i * .32f, .12f, .065f, y); for (int k = -1; k <= 1; k++) spot(c, i * .32f + k * .06f, .215f, .022f, y); } }
    leaf(c, 0, 1.42f, 0, 1.22f, .035f, y); leaf(c, -.1f, 1.4f, -.07f, 1.25f, .025f, a); leaf(c, .1f, 1.4f, .07f, 1.25f, .025f, a);
}
static Model Bear = {"bear", bear, bearP, -.66f, -.05f, .66f, 1.55f, 512, 2, 2, {{-.13f, 1.2f, .058f, 0x8a4a2f}, {.13f, 1.2f, .058f, 0x8a4a2f}}, 1.1f};

static void whale(void) { int b = 0x274a8f;
    AZ { float d = fmaxf(dEll(sub(P, v3(.08f, .12f, 0)), v3(.92f, .66f, .56f)), -P.y); put(d, b, 0); } ov(.1f, .16f, 0, .86f, .17f, .52f, 0, 0xf4ead2, .05f);
    bend(-.7f, .32f, 0, -1.05f, .36f, 0, -1.12f, .72f, 0, .2f, .07f, b, .12f); ov(-1.26f, .82f, .02f, .2f, .075f, .12f, -.45f, b, .05f); ov(-.98f, .84f, .02f, .19f, .075f, .12f, .5f, b, .05f);
    ov(.16f, .16f, .5f, .22f, .06f, .08f, -.5f, b, .03f); ZA flat(0);
}
static void whaleP(V *c, V p, V n, int s) {
    int w = s ? 0xffd98a : 0xdcefef, a = s ? 0xf2607d : 0x55c3c9; 
    if (s && c->z > c->x) dab(c, 0x1d6f6a, 1);
    if (p.y > .3f) for (int j = 0; j < 4; j++) for (int i = 0; i < 8; i++) { float x = -.72f + i * .2f + (j & 1) * .1f, y = .4f + j * .11f; if (p.x > .45f || x > .4f) continue; curve(c, x - .08f, y, x, y + .13f, x + .08f, y, .013f, j & 1 ? a : w); }
    if (p.y < .3f && p.y > .02f) for (int i = 0; i < 6; i++) { float y = .06f + i * .042f; dab(c, 0xb9ae95, in(fabsf(p.y - y - .03f * p.x) - .006f) * (p.x > .1f)); }
    curve(c, .45f, .36f, .7f, .2f, .96f, .34f, .016f, INK); spot(c, .58f, .42f, .055f, 0xf0857a); flower(c, .2f, .67f, .08f, 5, 0, w, a);
    dots(c, -1.38f, .9f, -1.2f, .8f, -1.12f, .72f, 4, .018f, w); dots(c, -.85f, .92f, -1.0f, .82f, -1.08f, .72f, 4, .018f, w);
}
static Model Whale = {"whale", whale, whaleP, -1.48f, -.05f, 1.05f, 1.02f, 512, 2, 1, {{.62f, .52f, .06f, 0x274a8f}}, 1.7f};

static void rabbit(void) { int b = 0xefe4cf;
    AZ ov(-.04f, .3f, 0, .36f, .3f, .28f, 0, b, 0); leg(-.02f, 0, .14f, .3f, .3f, b, .04f); ov(.24f, .6f, 0, .22f, .19f, .19f, -.1f, b, .06f); 
    ov(-.38f, .3f, 0, .1f, .1f, .1f, 0, 0xf2a7b5, .02f); ca(.22f, .24f, .18f, .28f, .05f, .22f, .06f, .06f, b, .03f); ov(-.12f, .2f, .22f, .19f, .17f, .1f, 0, b, .03f);
    ca(.18f, .74f, .07f, .02f, 1.08f, .1f, .06f, .055f, b, .03f); ca(.26f, .74f, 0, .22f, 1.1f, 0, .055f, .05f, b, .02f); ZA flat(0);
}
static void rabbitP(V *c, V p, V n, int s) {
    int a = s ? 0x2e9e7b : 0x3b6fc4, r = s ? 0xf39a2d : 0xe85d75, y = 0xffc93c;
    if (s && c->x > .6f) dab(c, 0xf5c0b0, 1);
    line(c, .17f, .78f, .04f, 1.05f, .026f, r); flower(c, -.13f, .24f, .12f, 6, .2f, a, y); curve(c, -.3f, .42f, -.1f, .56f, .1f, .44f, .014f, a); leaf(c, -.22f, .47f, -.28f, .56f, .02f, r); leaf(c, -.08f, .5f, -.1f, .59f, .02f, r); leaf(c, .06f, .47f, .1f, .54f, .02f, r);
    spot(c, .45f, .61f, .028f, r); curve(c, .43f, .56f, .38f, .52f, .33f, .54f, .009f, INK); spot(c, .29f, .54f, .035f, 0xf2a7a0); if (p.y < .06f) dab(c, a, in(p.y - .045f));
}
static Model Rabbit = {"rabbit", rabbit, rabbitP, -.52f, -.05f, .52f, 1.18f, 512, 2, 1, {{.31f, .65f, .05f, 0xefe4cf}}, .8f};

static void snail(void) { int b = 0xe9a94b;
    AZ { float d = fmaxf(dCap(P, v3(-.62f, .07f, 0), v3(.5f, .1f, 0), .08f, .13f), -P.y); put(d, b, 0); } ca(.48f, .12f, 0, .62f, .42f, 0, .13f, .12f, b, .07f);
    ca(.6f, .5f, .06f, .56f, .72f, .1f, .03f, .025f, b, .02f); ca(.68f, .48f, .06f, .78f, .68f, .1f, .03f, .025f, b, .02f); ov(.56f, .74f, .1f, .06f, .06f, .05f, 0, WHITE, .005f); ov(.79f, .7f, .1f, .06f, .06f, .05f, 0, WHITE, .005f);
    ZA { V q = sub(P, v3(-.08f, .46f, 0)); float r = sqrtf(q.x * q.x + q.y * q.y), a = atan2f(q.y, q.x), sp = r * 14.5f - a, f = cosf(sp) * .5f + .5f; float d = dEll(q, v3(.4f, .38f, .27f)); put(d - .022f * f * ss(.02f, .1f, r), 0xd8432f, .02f); } flat(0);
}
static void snailP(V *c, V p, V n, int s) {
    int a = s ? 0x2f7fc1 : 0xd8432f, w = s ? 0xffe3a0 : 0xffe9b8, y = s ? 0xf2607d : 0x23967f;
    float x = p.x + .08f, yy = p.y - .46f, r = sqrtf(x * x + yy * yy), t = atan2f(yy, x), f = cosf(r * 14.5f - t);
    if (r < .43f && p.y > .12f) { dab(c, a, 1); dab(c, w, in((-.35f - f) * .05f)); float seg = (r * 14.5f - t) / 6.2832f; float turn = floorf(seg) * 6.2832f + t; float u = turn * 2.6f; float uu = u - floorf(u) - .5f, vv = (seg - floorf(seg)); vv = vv > .5f ? vv - 1 : vv; dab(c, y, in((sqrtf(uu * uu * .55f + vv * vv * 12) - .32f) * .1f) * (r > .1f)); }
    if (p.x > .5f && p.y < .5f) { curve(c, .62f, .37f, .68f, .32f, .74f, .39f, .01f, INK); spot(c, .57f, .36f, .03f, 0xef7f6b); }
    dots(c, -.6f, .06f, 0, .05f, .5f, .06f, 11, .02f, y); 
}
static Model Snail = {"snail", snail, snailP, -.75f, -.05f, .9f, .92f, 512, 2, 2, {{.57f, .74f, .045f, 0xe9a94b}, {.8f, .7f, .045f, 0xe9a94b}}, .8f};

static void hedgehog(void) { int b = 0xe9c79a;
    AZ ov(.0f, .28f, 0, .5f, .26f, .36f, 0, b, 0); leg(-.26f, .16f, .16f, .09f, .1f, 0x7c4a33, .02f); leg(.24f, .16f, .16f, .09f, .1f, 0x7c4a33, .02f); ca(.36f, .27f, 0, .62f, .23f, 0, .18f, .06f, b, .06f); ov(.69f, .24f, 0, .05f, .05f, .05f, 0, INK, .005f); ov(.36f, .45f, .16f, .07f, .07f, .04f, 0, b, .02f); ZA
    { V q = sub(P, v3(-.08f, .3f, 0)); float d = 9; 
      for (int j = 0; j < 4; j++) for (int i = 0; i < 9; i++) { float t = -.05f + (i + (j & 1) * .5f) * .37f, l = j * .42f; if (t > 2.95f - .0f || (t < .55f && j < 9)) continue;
        V u = v3(cosf(t) * cosf(l), sinf(t) * cosf(l) + .001f, sinf(l)); V a = v3(u.x * .42f, u.y * .32f, u.z * .3f), e = v3(u.x * .66f, u.y * .53f, u.z * .47f); d = fminf(d, dCap(q, a, e, .085f, .012f)); }
      put(d, 0x4a3560, .02f); }
    flat(0);
}
static void hedgehogP(V *c, V p, V n, int s) {
    int tip = s ? 0x8be0d0 : 0xff8b3d, mid = s ? 0x2a7f8f : 0xe03a5c; 
    if (c->x < .12f && c->z > c->y * 1.2f) { if (s) dab(c, 0x1c4360, 1); float r = len(v3((p.x + .08f) / .66f, (p.y - .3f) / .53f, p.z / .47f)); dab(c, mid, ss(.70f, .73f, r)); dab(c, tip, ss(.83f, .85f, r)); }
    curve(c, .5f, .19f, .56f, .15f, .63f, .19f, .009f, INK); spot(c, .42f, .22f, .04f, 0xef7f6b); spot(c, .36f, .45f, .035f, 0xef7f6b); if (p.y < .06f && p.y > 0) dab(c, tip, in(p.y - .05f) * (c->x < .3f));
}
static Model Hedgehog = {"hedgehog", hedgehog, hedgehogP, -.8f, -.05f, .8f, .9f, 512, 2, 1, {{.47f, .34f, .042f, 0xe9c79a}}, .8f};

static void penguin(void) { int b = 0x1f3658;
    AZ ov(0, .5f, 0, .34f, .5f, .3f, 0, b, 0); leg(0, 0, .16f, .27f, .28f, b, .05f); ov(.02f, 1.0f, 0, .25f, .23f, .23f, 0, b, .07f); ZA
    { V q = P; for (int i = -1; i <= 1; i += 2) { P = q; P.x = i * q.x; ov(.36f, .55f, .02f, .07f, .26f, .13f, .25f, b, .03f); ov(.15f, .045f, .28f, .13f, .05f, .16f, 0, 0xf39a2d, .01f); } P = q; }
    ca(.04f, .96f, .2f, .07f, .93f, .4f, .06f, .02f, 0xf39a2d, .01f); flat(0);
}
static void penguinP(V *c, V p, V n, int s) {
    int w = WHITE, r = s ? 0x8f4fb0 : 0xe0412f, y = 0xffc93c, ice = s ? 0xf2a7b5 : 0x9bd8e6;
    if (p.z > .02f && c->x < .2f) { dab(c, w, in(len(v3(p.x / .24f, (p.y - .42f) / .38f, 0)) * .24f - .24f)); dab(c, w, in(len(v3((p.x + .06f) / .1f, (p.y - 1.0f) / .13f, 0)) * .1f - .1f)); dab(c, w, in(len(v3((p.x - .11f) / .1f, (p.y - 1.0f) / .13f, 0)) * .1f - .1f)); }
    dab(c, r, in(fabsf(p.y - .8f) - .05f) * (p.y < .9f)); for (int i = -5; i < 6; i++) if (p.y < .9f && p.y > .7f) spot(c, i * .075f, .8f, .02f, y);
    if (p.z > .1f && p.y < .7f && p.y > .1f) for (int j = 0; j < 4; j++) for (int i = -1; i <= 1; i++) { float x = (i + (j & 1) * .5f - .25f) * .13f, yy = .2f + j * .12f; curve(c, x - .045f, yy, x, yy + .06f, x + .045f, yy, .009f, ice); }
    flower(c, .02f, 1.18f, .06f, 5, 0, r, y); spot(c, -.12f, .9f, .035f, 0xf2a7a0); spot(c, .19f, .9f, .035f, 0xf2a7a0);
}
static Model Penguin = {"penguin", penguin, penguinP, -.55f, -.05f, .55f, 1.3f, 512, 2, 2, {{-.06f, 1.02f, .045f, 0x1f3658}, {.12f, 1.02f, .045f, 0x1f3658}}, .9f};

static void frog(void) { int b = 0x5aa832;
    AZ ov(-.03f, .3f, 0, .42f, .27f, .36f, .3f, b, 0); leg(-.05f, 0, .12f, .32f, .33f, b, .05f); ov(.26f, .5f, 0, .28f, .19f, .27f, .05f, b, .08f); ov(-.24f, .22f, .27f, .25f, .19f, .12f, .35f, b, .03f); ov(-.1f, .05f, .36f, .24f, .055f, .1f, 0, b, .02f);
    ca(.24f, .3f, .22f, .32f, .05f, .3f, .07f, .06f, b, .04f); ov(.2f, .68f, .15f, .1f, .1f, .09f, 0, b, .03f); ZA flat(0);
}
static void frogP(V *c, V p, V n, int s) {
    int a = s ? 0xffd24a : 0xe9f07a, k = s ? 0x1e4fa0 : 0x1f6b3a, r = 0xf2607d;
    if (s && c->y > c->z) dab(c, 0xe5533d, 1);
    spot(c, -.24f, .25f, .11f, k); spot(c, -.24f, .25f, .075f, a); spot(c, -.24f, .25f, .035f, k); spot(c, -.12f, .5f, .055f, k); spot(c, -.12f, .5f, .03f, a); spot(c, .02f, .55f, .045f, k); spot(c, .02f, .55f, .024f, a); spot(c, -.33f, .42f, .04f, k); 
    if (c->y > .05f && p.z > -.2f) dab(c, a, in(len(v3((p.x - .4f) / .24f, (p.y - .27f) / .17f, 0)) * .17f - .17f)); curve(c, .12f, .45f, .32f, .37f, .52f, .48f, .013f, INK); spot(c, .2f, .5f, .04f, r); dots(c, -.4f, .05f, -.2f, .04f, .1f, .05f, 6, .02f, a);
}
static Model Frog = {"frog", frog, frogP, -.6f, -.05f, .62f, .85f, 512, 2, 1, {{.23f, .7f, .065f, 0x5aa832}}, .8f};

static void hen(void) { int b = 0xf6ead0;
    AZ ov(-.03f, .42f, 0, .42f, .34f, .33f, .1f, b, 0); leg(0, 0, .2f, .28f, .3f, b, .08f); ca(.24f, .55f, 0, .34f, .92f, 0, .2f, .14f, b, .1f); ov(.35f, .97f, 0, .16f, .15f, .14f, 0, b, .05f);
    ov(-.44f, .72f, 0, .2f, .13f, .09f, -.9f, b, .09f); ov(-.08f, .44f, .28f, .26f, .16f, .08f, .15f, 0xe8a53a, .02f); ca(.48f, .95f, 0, .6f, .92f, 0, .05f, .015f, 0xf39a2d, .01f); ov(.47f, .83f, 0, .045f, .07f, .035f, 0, 0xe0412f, .01f);
    ov(.25f, 1.12f, 0, .06f, .06f, .035f, 0, 0xe0412f, .02f); ov(.34f, 1.15f, 0, .065f, .075f, .035f, 0, 0xe0412f, .02f); ov(.43f, 1.11f, 0, .05f, .06f, .035f, 0, 0xe0412f, .02f); ZA flat(0);
}
static void henP(V *c, V p, V n, int s) {
    int a = s ? 0x8f4fb0 : 0x1f7a8c, y = s ? 0xf2607d : 0xe8a53a, r = 0xd8432f;
    if (s && c->x > .7f && c->z > .5f) dab(c, 0xf0b04a, 1);
    if (p.y > .3f && p.x < .35f) for (int j = 0; j < 5; j++) for (int i = 0; i < 4; i++) leaf(c, -.0f + i * .1f + (j & 1) * .05f, .84f - j * .07f, .02f + i * .1f + (j & 1) * .05f, .76f - j * .07f, .022f, a);
    if (p.z > .28f) { for (int i = 0; i < 4; i++) leaf(c, -.0f - i * .075f, .52f - .01f * i, -.12f - i * .075f, .36f - .01f * i, .035f, i & 1 ? r : a); dots(c, -.28f, .55f, -.08f, .62f, .14f, .54f, 6, .018f, WHITE); }
    if (p.x < -.3f && p.y > .55f) for (int i = 0; i < 3; i++) curve(c, -.34f - i * .04f, .6f + .02f * i, -.42f - i * .05f, .72f, -.48f - i * .05f, .9f - i * .06f, .015f, i & 1 ? a : r);
    dots(c, -.3f, .16f, 0, .08f, .3f, .16f, 7, .024f, r); spot(c, .33f, .9f, .035f, 0xf2a7a0);
}
static Model Hen = {"hen", hen, henP, -.65f, -.05f, .68f, 1.3f, 512, 2, 1, {{.39f, 1.0f, .042f, 0xf6ead0}}, .8f};

static void puffer(void) { int b = 0xf08a2c;
    ov(0, .42f, 0, .42f, .42f, .38f, 0, b, 0); { V q = P; P.z = fabsf(P.z); ov(-.49f, .44f, 0, .1f, .15f, .04f, .0f, 0xe0412f, .03f); ov(-.06f, .4f, .37f, .15f, .1f, .05f, .5f, 0xe0412f, .015f); ov(.415f, .37f, 0, .05f, .035f, .09f, 0, 0xd8325a, .01f); ov(.415f, .31f, 0, .045f, .03f, .08f, 0, 0xd8325a, .01f); ov(-.06f, .83f, 0, .13f, .055f, .03f, .1f, 0xe0412f, .02f); P = q; }
}
static void pufferP(V *c, V p, V n, int s) {
    int a = s ? 0xffe3a0 : 0x2a5fa8, w = WHITE; if (s && c->x > c->y && c->y > .15f) dab(c, 0x2a9d8f, 1); if (c->x > .6f && c->y < .1f) { for (int i = -2; i < 3; i++) { line(c, -.42f, .44f, -.6f, .44f + i * .06f, .008f, 0xffd24a); line(c, .04f, .47f, -.2f, .36f + i * .045f, .007f, 0xffd24a); } return; }
    if (p.x < .42f) { dab(c, w, in(p.y - .24f - .02f * cosf(p.x * 40))); for (int i = 0; i < 3; i++) { float x = -.3f + i * .19f; dab(c, a, in(fabsf(p.x - x - .16f * (p.y - .42f) * (p.y - .42f) * 4 * (x < 0 ? 1 : -.3f)) - .035f - .02f * (p.y - .4f)) * (p.y > .3f + .02f * cosf(p.x * 40))); } dots(c, -.3f, .15f, 0, .08f, .28f, .15f, 6, .02f, a); }
    spot(c, .3f, .33f, .045f, 0xf2607d); dots(c, -.26f, .7f, -.05f, .8f, .2f, .7f, 5, .018f, w);
}
static Model Puffer = {"puffer", puffer, pufferP, -.62f, -.05f, .5f, .92f, 512, 2, 1, {{.24f, .52f, .068f, 0xf08a2c}}, .9f};

static void monkey(void) { int b = 0xa8542c, f = 0xf2c592;
    AZ ov(0, .42f, 0, .28f, .32f, .25f, 0, b, 0); leg(0, 0, .15f, .24f, .26f, b, .05f); ZA ov(.02f, .92f, 0, .29f, .26f, .24f, 0, b, .05f);
    { V q = P; for (int i = -1; i <= 1; i += 2) { P = q; P.x = i * q.x; ov(.31f, .92f, 0, .1f, .11f, .05f, 0, f, .015f); bend(.2f, .62f, .05f, .55f, .62f, .1f, .56f, 1.02f, .06f, .075f, .06f, b, .04f); ov(.57f, 1.1f, .06f, .075f, .085f, .06f, 0, f, .02f); ov(.2f, .08f, .22f, .13f, .08f, .16f, 0, f, .02f); } P = q; }
    ov(.02f, .86f, .16f, .2f, .15f, .12f, 0, f, .02f); bend(-.2f, .15f, -.1f, -.62f, .05f, -.1f, -.6f, .4f, -.1f, .05f, .04f, b, .04f); flat(0);
}
static void monkeyP(V *c, V p, V n, int s) {
    int a = s ? 0xe0412f : 0x2aa198, y = 0xffd24a; if (s && c->x < .5f && c->x > .25f) dab(c, 0x6a4fa0, 1);
    if (p.y > .12f && p.y < .66f && fabsf(p.x) < .27f && p.z > .05f) { dab(c, a, in(fabsf(p.x) - .2f)); for (int i = 0; i < 4; i++) dab(c, y, in(fabsf(p.y - .2f - i * .12f) - .016f) * (fabsf(p.x) < .2f)); dab(c, y, in(fabsf(fabsf(p.x) - .2f) - .014f)); }
    dab(c, 0xf2c592, in(len(v3((fabsf(p.x - .02f) - .09f) / .1f, (p.y - .98f) / .1f, 0)) * .1f - .1f) * (p.z > .1f));
    curve(c, -.09f, .84f, .02f, .73f, .13f, .84f, .013f, INK); spot(c, -.01f, .9f, .012f, INK); spot(c, .05f, .9f, .012f, INK); spot(c, -.13f, .87f, .035f, 0xef7f6b); spot(c, .17f, .87f, .035f, 0xef7f6b);
    leaf(c, .02f, 1.17f, .02f, 1.05f, .025f, y); leaf(c, -.06f, 1.16f, -.03f, 1.06f, .02f, a); leaf(c, .1f, 1.16f, .07f, 1.06f, .02f, a);
}
static Model Monkey = {"monkey", monkey, monkeyP, -.72f, -.05f, .72f, 1.25f, 512, 2, 2, {{-.06f, .98f, .05f, 0xa8542c}, {.1f, .98f, .05f, 0xa8542c}}, .9f};

static void camel(void) { int b = 0xd99a4e;
    AZ ov(-.05f, .74f, 0, .56f, .26f, .28f, 0, b, 0); ov(-.32f, .98f, 0, .2f, .24f, .19f, .1f, b, .1f); ov(.2f, .98f, 0, .2f, .24f, .19f, -.1f, b, .1f); leg(-.42f, .15f, .75f, .1f, .12f, b, .06f); leg(.3f, .15f, .75f, .1f, .12f, b, .06f);
    bend(.42f, .74f, 0, .72f, .56f, 0, .78f, 1.12f, 0, .17f, .1f, b, .08f); ov(.84f, 1.2f, 0, .16f, .13f, .13f, 0, b, .05f); ca(.92f, 1.17f, 0, 1.08f, 1.12f, 0, .1f, .09f, 0xf0c68a, .04f); ov(.74f, 1.32f, .08f, .04f, .07f, .03f, .3f, b, .02f); ca(-.6f, .8f, 0, -.7f, .5f, 0, .035f, .03f, b, .03f); ZA flat(0);
}
static void camelP(V *c, V p, V n, int s) {
    int a = s ? 0x2b6cb8 : 0xb8276a, y = s ? 0xff9f43 : 0xffc93c, t = s ? 0xffe3a0 : 0x2aa198;
    float d = fabsf(p.x + .06f) - .17f - .35f * fmaxf(0, .95f - p.y); d = fmaxf(d, .56f - p.y); if (p.x < .45f) { dab(c, y, in(d - .035f)); dab(c, a, in(d)); if (d < 0) { for (int i = 0; i < 3; i++) { float yy = .86f - i * .12f; dab(c, i & 1 ? t : y, in(fabsf(p.y - yy) - .018f)); } for (int i = -3; i < 4; i++) { leaf(c, -.06f + i * .09f, .73f, -.06f + i * .09f, .63f, .025f, WHITE); spot(c, -.06f + i * .09f, .8f, .02f, WHITE); } } for (int i = -5; i < 6; i++) line(c, -.06f + i * .062f, .56f, -.06f + i * .062f, .5f, .012f, y); }
    if (p.y > .98f && p.x < .5f) { dab(c, t, in(1.12f - p.y)); } if (p.x > .66f) { line(c, .98f, 1.28f, .97f, 1.02f, .016f, a); line(c, .74f, 1.18f, .98f, 1.17f, .014f, a); } curve(c, 1.0f, 1.08f, 1.08f, 1.05f, 1.15f, 1.1f, .01f, INK); spot(c, 1.13f, 1.16f, .013f, INK); if (p.y < .1f) dab(c, a, in(p.y - .08f));
}
static Model Camel = {"camel", camel, camelP, -.8f, -.05f, 1.22f, 1.45f, 512, 2, 1, {{.87f, 1.25f, .045f, 0xd99a4e}}, 1.0f};

static void egg(void) { ov(0, .2f, 0, .165f, .2f, .165f, 0, 0xf6ead0, 0); }
static void eggP(V *c, V p, V n, int s) { dab(c, 0xe0412f, in(fabsf(p.y - .2f) - .035f)); for (int i = -3; i < 4; i++) spot(c, i * .06f, .2f, .015f, 0xffd24a); dots(c, -.12f, .29f, 0, .27f, .12f, .29f, 4, .014f, 0x1f7a8c); dots(c, -.12f, .11f, 0, .09f, .12f, .11f, 4, .014f, 0x1f7a8c); }
static Model Egg = {"egg", egg, eggP, -.22f, -.02f, .22f, .42f, 128, 1, 0, {{0}}, .8f};
#define ANIMALS &Elephant, &Tortoise, &Croc, &Pig, &Cat, &Giraffe, &Dachs, &Bear, &Whale, &Rabbit, &Snail, &Hedgehog, &Penguin, &Frog, &Hen, &Puffer, &Monkey, &Camel, &Egg
