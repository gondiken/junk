/* What piles stand on. The top is at y = 0 and the belly is part of a circle whose radius Level.java repeats. */
static float belly(float R, float depth, float zr) { float yy = P.y - (R - depth); return fmaxf((sqrtf(P.x * P.x + yy * yy + P.z * P.z * zr) - R), P.y); }
static void melon(void) { float d = belly(6, .5f, 1.0f); d = fmaxf(d, fabsf(P.z) - .62f); d = fmaxf(d, fabsf(P.x) - 2.25f); put(d - .02f, 0x2c8f4f, 0); }
static void melonP(V *c, V p, V n, int s) { float yy = p.y - 5.5f, r = 6 - sqrtf(p.x * p.x + yy * yy); dab(c, 0x1d6b3a, in(.02f + .03f * noise(v3(p.x * 9, 0, 0)) - r)); dab(c, 0x1d6b3a, in(fabsf(r - .1f - .02f * sinf(p.x * 13)) - .014f)); dab(c, WHITE, in(.17f - r)); dab(c, 0xe23b4e, in(.225f - r)); if (r > .27f) for (int i = -10; i < 11; i++) { float x = i * .2f, y = -.1f - .13f * (i & 1); if (fabsf(x) < 1.75f || !(i & 1)) leaf(c, x, y + .05f, x + .01f, y - .05f, .022f, INK); } dab(c, 0xf26a78, in(fabsf(p.y + .02f) - .025f) * (r > .23f)); }
static Model Melon = {"melon", melon, melonP, -2.35f, -.62f, 2.35f, .1f, 1024, 1, 0, {{0}}, 1};

static void boat(void) { float d = belly(5, .5f, 1.0f); d = fmaxf(d, fabsf(P.z) - .6f); d = fmaxf(d, fabsf(P.x) - 1.95f); put(d - .02f, 0xe0532f, 0); { V q = P; P.x = fabsf(P.x); bend(1.75f, -.1f, 0, 2.2f, .02f, 0, 2.16f, .42f, 0, .13f, .07f, 0xe0532f, .06f); ov(2.13f, .47f, 0, .1f, .1f, .1f, 0, 0xffc93c, .02f); P = q; } }
static void boatP(V *c, V p, V n, int s) { if (c->x > .6f && c->y > .4f) return; float yy = p.y - 4.5f, r = 5 - sqrtf(p.x * p.x + yy * yy); float x = fabsf(p.x); if (x < 2.0f && p.y < .06f) { dab(c, 0x2a5fa8, in(.13f - r)); dab(c, WHITE, in(fabsf(r - .15f) - .02f)); if (p.y > -.28f) { float t = p.x * 3.2f, u = fabsf(t - floorf(t) - .5f) * 2; dab(c, 0xffc93c, in(fabsf(p.y + .13f - .07f * (u - .5f)) - .018f)); } dab(c, 0x7c3320, in(-.025f - p.y)); } }
static Model Boat = {"boat", boat, boatP, -2.35f, -.62f, 2.35f, .62f, 1024, 1, 0, {{0}}, 1};

static void plank(void) { bx(0, -.11f, 0, 2.15f, .11f, .5f, .05f, 0, 0x2a9d8f, 0); }
static void plankP(V *c, V p, V n, int s) { float t = p.x * 1.25f + .5f; int k = (int) floorf(t) & 1; dab(c, 0xf4ead2, k); if (fabsf(p.x) > 1.98f) dab(c, 0xe0412f, 1); for (int i = -2; i < 3; i++) flower(c, i * .8f, -.11f, .075f, 5, 0, i & 1 ? 0xe0412f : 0xffc93c, i & 1 ? 0xffc93c : 0xe0412f); }
static Model Plank = {"plank", plank, plankP, -2.35f, -.62f, 2.35f, .1f, 1024, 1, 0, {{0}}, 1};
static void sawP(V *c, V p, V n, int s) { float t = (p.x + p.y) * 2.2f; dab(c, 0xffc93c, (int) floorf(t) & 1); dab(c, 0xd8432f, 1 - ((int) floorf(t) & 1)); if (fabsf(p.x) > 1.98f) dab(c, 0x2b6cb8, 1); dab(c, WHITE, in(fabsf(fabsf(p.x) - 1.98f) - .02f)); }
static Model Saw = {"saw", plank, sawP, -2.35f, -.62f, 2.35f, .1f, 1024, 1, 0, {{0}}, 1};

static void sled(void) { float d = belly(7, .3f, 1.0f); d = fmaxf(d, fabsf(P.z) - .55f); d = fmaxf(d, fabsf(P.x) - 1.95f); put(d - .02f, 0x5b7fc7, 0); bend(1.6f, -.14f, 0, 2.35f, -.06f, 0, 2.2f, .3f, 0, .12f, .09f, 0x5b7fc7, .05f); ov(2.13f, .33f, 0, .14f, .14f, .14f, 0, 0xffffff, .02f); }
static void sledP(V *c, V p, V n, int s) { dab(c, 0xeaf6fb, in(-.07f - .03f * sinf(p.x * 9) - .02f * sinf(p.x * 21) - p.y) * (p.x < 2.0f)); if (p.y < -.12f) for (int i = -4; i < 5; i++) { float x = i * .42f; for (int k = 0; k < 3; k++) { float a = k * 1.047f + .5f; line(c, x - .055f * cosf(a), -.175f - .055f * sinf(a), x + .055f * cosf(a), -.175f + .055f * sinf(a), .009f, WHITE); } } }
static Model Sled = {"sled", sled, sledP, -2.4f, -.62f, 2.4f, .5f, 1024, 1, 0, {{0}}, 1};

static void crescent(void) { float yy = P.y - 2.72f, d = sqrtf(P.x * P.x + yy * yy) - 3.3f, y2 = P.y - 5.6f; d = fmaxf(d, 5.75f - sqrtf(P.x * P.x + y2 * y2)); d = fmaxf(d, fabsf(P.z) - .55f); d = fmaxf(d, fabsf(P.x) - 2.15f); put(d - .035f, 0xf0c94f, 0); }
static void crescentP(V *c, V p, V n, int s) { for (int i = -4; i < 5; i++) { float x = i * .42f, y = -.36f + x * x * .1f; flower(c, x, y, i & 1 ? .07f : .11f, i & 1 ? 5 : 8, 0, i & 1 ? 0xe0412f : 0x4a3f9f, WHITE); } dots(c, -1.9f, .13f, 0, -.42f, 1.9f, .13f, 23, .018f, 0xe0412f); }
static Model Crescent = {"crescent", crescent, crescentP, -2.3f, -.7f, 2.3f, .45f, 1024, 1, 0, {{0}}, 1};

static void drum(void) { float r = sqrtf(P.x * P.x + P.z * P.z); float d = fmaxf(r - .42f - .05f * cosf((P.y - .3f) * 3), fabsf(P.y - .3f) - .28f) * .8f; put(d - .02f, 0x2b6cb8, 0); { float a = r - .47f, b = fabsf(P.y - .54f) - .045f; put(fmaxf(a, b) - .015f, 0xffc93c, 0); b = fabsf(P.y - .06f) - .045f; put(fmaxf(a, b) - .015f, 0xffc93c, 0); } }
static void drumP(V *c, V p, V n, int s) { if (p.y > .11f && p.y < .49f) { float t = atan2f(p.z, p.x) * 3.2f, u = fabsf(t - floorf(t) - .5f) * 2; dab(c, WHITE, in(fabsf(p.y - .14f - .32f * u) - .016f)); } }
static Model Drum = {"drum", drum, drumP, -.55f, -.02f, .55f, .75f, 256, 1, 0, {{0}}, 1};
#define BASES &Melon, &Boat, &Plank, &Saw, &Sled, &Crescent, &Drum
