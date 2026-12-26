/* Small things: bows, seats, bell, prizes and the few signs that can be pressed. */
#define COL3(s) ((s) == 0 ? 0xe0412f : (s) == 1 ? 0x2b78c5 : 0x2f9c6d)
static void bow(void) { int c = COL3(scheme); V q = P; P.x = fabsf(P.x); P.y -= .5f; ov(.24f, .05f, 0, .23f, .14f, .1f, .3f, c, 0); ca(.05f, -.05f, 0, .22f, -.38f, .02f, .05f, .09f, c, .03f); ov(0, 0, .06f, .1f, .1f, .1f, 0, c, .02f); P = q; }
static void bowP(V *c, V p, V n, int s) { float x = fabsf(p.x), y = p.y - .5f; curve(c, .1f, .02f, .25f, .02f, .42f, .13f, .014f, WHITE); curve(c, -.1f, .02f, -.25f, .02f, -.42f, .13f, .014f, WHITE); spot(c, 0, .5f, .045f, 0xffc93c); for (int i = -1; i <= 1; i += 2) for (int k = 0; k < 3; k++) spot(c, i * (.1f + k * .055f), .37f - k * .1f, .018f, WHITE); }
static Model Bow = {"bow", bow, bowP, -.5f, 0, .5f, .8f, 256, 3, 0, {{0}}, 1};
/* A cushion where a fallen animal goes. */
static void seat(void) { int c = COL3(scheme); { float r = sqrtf(P.x * P.x + P.z * P.z * 1.4f); float d = fmaxf(dEll(sub(P, v3(0, .17f, 0)), v3(.5f, .17f, .4f)), -1); d += .05f * ss(.35f, 0, r) * (P.y > .17f); put(d, c, 0); } V q = P; P.x = fabsf(P.x); ov(.49f, .17f, 0, .06f, .06f, .06f, 0, 0xffc93c, .01f); P = q; }
static void seatP(V *c, V p, V n, int s) { if (fabsf(p.x) < .46f) { dab(c, WHITE, in(fabsf(p.y - .17f) - .013f)); for (int i = -3; i < 4; i++) leaf(c, i * .12f, .13f, i * .12f, .04f, .022f, 0xffc93c); } }
static Model Seat = {"seat", seat, seatP, -.56f, -.02f, .56f, .38f, 256, 3, 0, {{0}}, 1};
static void bell(void) { int b = 0xf2b632; float r = sqrtf(P.x * P.x + P.z * P.z), h = P.y; float w = .16f + .2f * powf(clampf(1 - (h - .15f) / .6f, 0, 1), 2) + .14f * ss(.0f, .25f, .75f - h); put(fmaxf(r - w, fmaxf(.12f - h, h - .72f)) * .7f - .03f, b, 0); ov(0, .1f, 0, .1f, .1f, .1f, 0, 0xc4502b, .01f); { V q = sub(P, v3(0, .84f, 0)); float a = sqrtf(q.x * q.x + q.y * q.y) - .08f; put(sqrtf(a * a + q.z * q.z) - .03f, b, .03f); } }
static void bellP(V *c, V p, V n, int s) { dab(c, 0xe0412f, in(fabsf(p.y - .26f) - .035f)); for (int i = -5; i < 6; i++) spot(c, i * .085f, .26f, .018f, WHITE); flower(c, 0, .5f, .11f, 6, 0, 0xe0412f, WHITE); }
static Model Bell = {"bell", bell, bellP, -.5f, -.02f, .5f, .98f, 256, 1, 0, {{0}}, 1};
/* Signs: thick shapes cut from board. */
static void slab(float d2, int col) { float r = .05f, a = d2 + r, b = fabsf(P.z) - .09f + r; put(len(v3(fmaxf(a, 0), fmaxf(b, 0), 0)) + fminf(fmaxf(a, b), 0) - r, col, 0); }
static float seg(float x, float y, float x2, float y2, float r) { return dCap(v3(P.x, P.y, 0), v3(x, y, 0), v3(x2, y2, 0), r, r); }
static void disc(int col) { slab(sqrtf(P.x * P.x + P.y * P.y) - .5f + .018f * cosf(atan2f(P.y, P.x) * 10), col); }
static void discP(V *c, int dot) { for (int i = 0; i < 20; i++) spot(c, .425f * cosf(i * .3142f), .425f * sinf(i * .3142f), .017f, dot); }
static void backS(void) { disc(0x2b6cb8); }
static void backP(V *c, V p, V n, int s) { discP(c, 0xffc93c); float d = fminf(seg(.2f, 0, -.18f, 0, .055f), fminf(seg(-.2f, 0, -.02f, .18f, .055f), seg(-.2f, 0, -.02f, -.18f, .055f))); dab(c, WHITE, in(d)); }
static void againS(void) { disc(0xe8761f); }
static void againP(V *c, V p, V n, int s) { discP(c, WHITE); float r = sqrtf(p.x * p.x + p.y * p.y), t = atan2f(p.y, p.x); if (!(t > .15f && t < .95f)) dab(c, WHITE, in(fabsf(r - .21f) - .05f)); V a = v3(p.x - .25f, p.y - .06f, 0); float d = fmaxf(-a.y - .0f, fabsf(a.x) + a.y * .8f - .15f); dab(c, WHITE, in(fmaxf(fabsf(a.x) - .15f + a.y * .85f, -a.y))); }
static void nextS(void) { disc(0x2f9c6d); }
static void nextP(V *c, V p, V n, int s) { discP(c, 0xffc93c); float d = fmaxf(-.14f - p.x, fabsf(p.y) * .87f + (p.x - .24f) * .5f - .0f); dab(c, WHITE, in(d)); }
static void soundS(void) { disc(0x8f4fb0); }
static void soundP(V *c, V p, V n, int s) { discP(c, 0xffc93c); float d = fminf(fmaxf(fabsf(p.x + .17f) - .06f, fabsf(p.y) - .07f), fmaxf(fabsf(p.x + .06f) - .08f, fabsf(p.y) - .12f - (p.x + .06f) * .9f)); dab(c, WHITE, in(d)); float r = len(v3(p.x + .02f, p.y, 0)), t = fabsf(atan2f(p.y, p.x + .02f)); if (s < 1) { if (t < .75f) { dab(c, WHITE, in(fabsf(r - .14f) - .022f)); dab(c, WHITE, in(fabsf(r - .23f) - .022f)); } } else { dab(c, WHITE, in(fminf(seg(.1f, .08f, .25f, -.08f, .022f), seg(.1f, -.08f, .25f, .08f, .022f)))); } }
static void musicS(void) { disc(0xb8276a); }
static void musicP(V *c, V p, V n, int s) { discP(c, 0xffc93c); float d = fminf(fminf(seg(-.12f, -.14f, -.12f, .17f, .022f), seg(.14f, -.1f, .14f, .21f, .022f)), fminf(seg(-.12f, .17f, .14f, .21f, .04f), fminf(len(v3((p.x + .165f), (p.y + .15f) * 1.25f, 0)) - .07f, len(v3((p.x - .095f), (p.y + .11f) * 1.25f, 0)) - .07f))); dab(c, WHITE, in(d)); if (s) { dab(c, INK, in(seg(-.25f, -.25f, .27f, .27f, .045f))); } }
#define SIGN(N, name, k) static Model N = {#name, name##S, name##P, -.56f, -.56f, .56f, .56f, 256, k, 0, {{0}}, 1};
SIGN(Back, back, 1) SIGN(Again, again, 1) SIGN(Next, next, 1) SIGN(Sound, sound, 2) SIGN(Music, music, 2)
/* A pot of paint: a new coat was won. */
static void pot(void) { float r = sqrtf(P.x * P.x + P.z * P.z); put(fmaxf(r - .33f, fabsf(P.y - .3f) - .28f) - .025f, 0xf4ead2, 0); put(fmaxf(r - .36f, fabsf(P.y - .56f) - .035f) - .015f, 0x2b6cb8, 0); ov(-.1f, .57f, .2f, .22f, .06f, .17f, 0, 0xe0412f, .02f); ca(-.12f, .5f, .33f, -.12f, .3f, .345f, .05f, .06f, 0xe0412f, .02f); ca(.02f, .55f, .3f, .04f, .4f, .34f, .04f, .045f, 0xe0412f, .02f); ca(.1f, .55f, 0, .4f, 1.05f, 0, .04f, .045f, 0xc4853a, 0); ca(.08f, .5f, 0, .16f, .65f, 0, .07f, .06f, 0xe0412f, .01f); }
static void potP(V *c, V p, V n, int s) { if (c->x > .7f && p.y < .5f) { flower(c, .12f, .25f, .11f, 6, 0, 0x2b6cb8, 0xffc93c); dots(c, -.3f, .1f, 0, .05f, .3f, .1f, 7, .018f, 0xe0412f); } }
static Model Pot = {"pot", pot, potP, -.55f, -.02f, .6f, 1.12f, 256, 1, 0, {{0}}, 1};
static void crownS(void) { float x = fabsf(P.x), y = P.y, r = sqrtf(P.x * P.x + P.z * P.z), t = atan2f(P.z, P.x), w = fabsf(fmodf(t + 6.2832f, 1.0472f) - .5236f) / .5236f; float top = .28f + .3f * (1 - w); float d = fmaxf(fabsf(r - .42f - .08f * (y - .1f)) - .02f, fmaxf(.05f - y, y - top)) * .6f; put(d - .025f, 0xffc62e, 0); for (int i = 0; i < 6; i++) { float a = i * 1.0472f + .5236f; ov(.47f * cosf(a), .62f, .47f * sinf(a), .06f, .06f, .06f, 0, 0xe0412f, .01f); } }
static void crownP(V *c, V p, V n, int s) { if (p.y < .3f) for (int i = -3; i < 4; i++) spot(c, i * .15f, .16f, .04f, i & 1 ? 0xe0412f : 0x2b6cb8); }
static Model Crown = {"crown", crownS, crownP, -.56f, -.1f, .56f, .72f, 256, 1, 0, {{0}}, 1};
/* A small stool. */
static void stool(void) { int c = scheme == 0 ? 0xf4ead2 : scheme == 1 ? 0xe0412f : 0x9a8f80; float r = sqrtf(P.x * P.x + P.z * P.z); put(fmaxf(r - .5f, fabsf(P.y - .3f) - .06f) - .025f, c, 0); put(fmaxf(r - .4f + .1f * P.y, fabsf(P.y - .12f) - .12f) - .01f, scheme == 2 ? 0x7f766a : 0x2b6cb8, .02f); }
static void stoolP(V *c, V p, V n, int s) { if (p.y < .22f) { float t = atan2f(p.z, p.x) * 2.2f; if ((int) floorf(t + 20) & 1) dab(c, s == 2 ? 0x9a8f80 : 0xffc93c, 1); } else for (int i = -4; i < 5; i++) spot(c, i * .12f, .3f, .025f, s == 0 ? 0xe0412f : s == 1 ? 0xffc93c : 0x7f766a); }
static Model Stool = {"stool", stool, stoolP, -.55f, -.02f, .55f, .42f, 256, 3, 0, {{0}}, 1};
static void frameS(void) { float d = fmaxf(fabsf(P.x), fabsf(P.y)); float a = fabsf(d - .46f) - .035f + .012f * cosf((P.x + P.y) * 40) * 0; slab(a, 0xffc93c); }
/* A stop on the road: a drum that carries its number. Red for the one to play, green once won, plain while it waits. */
static void step(void) { int c = scheme == 0 ? 0xe0412f : scheme == 1 ? 0x2f9c6d : 0x8d8b94; float r = sqrtf(P.x * P.x + P.z * P.z); put(fmaxf(r - .47f + .05f * fabsf(P.y - .25f), fabsf(P.y - .24f) - .2f) - .02f, c, 0); put(fmaxf(r - .51f, fabsf(P.y - .47f) - .035f) - .02f, scheme == 2 ? 0xcfc6b4 : 0xf8edd2, .01f); put(fmaxf(r - .51f, fabsf(P.y - .04f) - .02f) - .02f, scheme == 2 ? 0xcfc6b4 : 0xffc93c, .01f); }
static void stepP(V *c, V p, V n, int s) { if (p.y > .43f) for (int i = -5; i < 6; i++) spot(c, i * .1f, .47f, .022f, s == 0 ? 0xe0412f : s == 1 ? 0x2f9c6d : 0x8d8b94); }
static Model Step = {"step", step, stepP, -.56f, -.04f, .56f, .56f, 256, 3, 0, {{0}}, 1};
/* A star for a stop that is won. */
static void star(void) { float r = sqrtf(P.x * P.x + P.y * P.y), t = atan2f(P.x, P.y), w = fabsf(fmodf(t + 6.2832f + .6283f, 1.2566f) - .6283f), d = r * cosf(w - .95f) - .22f; put((d + fabsf(P.z) * 1.1f - .10f) * .6f - .015f, 0xffc62e, 0); }
static void starP(V *c, V p, V n, int s) { ring(c, 0, 0, .13f, .012f, 0xe0412f); spot(c, 0, 0, .05f, 0xe0412f); for (int i = 0; i < 5; i++) spot(c, .27f * sinf(i * 1.2566f), .27f * cosf(i * 1.2566f), .024f, WHITE); }
static Model Star = {"star", star, starP, -.54f, -.54f, .54f, .54f, 256, 1, 0, {{0}}, 1};
/* The front of a present: what can be won stands in it. */
static void gift(void) { put(fmaxf(fmaxf(fabsf(P.x) - .4f, fabsf(P.z) - .3f), fabsf(P.y - .2f) - .18f) - .03f, 0xb8276a, 0); put(fmaxf(fmaxf(fabsf(P.x) - .43f, fabsf(P.z) - .33f), fabsf(P.y - .39f) - .03f) - .02f, 0xd23d80, 0); V q = P; P.x = fabsf(P.x); ov(.13f, .22f, .36f, .12f, .07f, .05f, .4f, 0xffc93c, 0); ov(0, .2f, .38f, .055f, .055f, .05f, 0, 0xffc93c, .01f); P = q; }
static void giftP(V *c, V p, V n, int s) { if (c->y < .3f) { dab(c, 0xffc93c, in(fabsf(p.x) - .05f)); for (int i = 0; i < 4; i++) { spot(c, -.32f + (i & 1) * .14f, .08f + (i >> 1) * .16f, .02f, WHITE); spot(c, .18f + (i & 1) * .14f, .08f + (i >> 1) * .16f, .02f, WHITE); } } }
static Model Gift = {"gift", gift, giftP, -.5f, -.02f, .5f, .5f, 256, 1, 0, {{0}}, 1};
/* Paving of the road, and the boards that hold the other things to do. */
static void pebble(void) { ov(0, 0, 0, .42f + .03f * sinf(atan2f(P.y, P.x) * 3 + 1), .3f, .12f, .1f, scheme ? 0xffc93c : 0xf3e7cc, 0); }
static void pebbleP(V *c, V p, V n, int s) { }
static Model Pebble = {"pebble", pebble, pebbleP, -.5f, -.5f, .5f, .5f, 128, 2, 0, {{0}}, 1};
static float board(float x, float y, float r) { float a = fabsf(P.x) - x + r, b = fabsf(P.y) - y + r; return sqrtf(fmaxf(a, 0) * fmaxf(a, 0) + fmaxf(b, 0) * fmaxf(b, 0)) + fminf(fmaxf(a, b), 0) - r + .012f * sinf(P.x * 11 + P.y * 3) + .01f * sinf(P.y * 13); }
static void card(void) { slab(board(1, .72f, .2f), scheme == 0 ? 0x2b6cb8 : scheme == 1 ? 0xe88a2a : 0x8f4fb0); }
static void cardP(V *c, V p, V n, int s) { float d = board(1, .72f, .2f); dab(c, 0xfdf0d0, in(fabsf(d + .075f) - .012f)); }
static Model Card = {"card", card, cardP, -1.06f, -.78f, 1.06f, .78f, 512, 3, 0, {{0}}, 1};
#define PROPS &Bow, &Seat, &Bell, &Back, &Again, &Next, &Sound, &Music, &Pot, &Crown, &Stool, &Step, &Star, &Gift, &Pebble, &Card
