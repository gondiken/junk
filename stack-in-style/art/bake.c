/* Turns the models into pictures: colour, slope and shade, cover and shine, side by side. ./bake name|all out-dir [quick] */
#include "clay.h"
#include <pthread.h>
static int scheme;
#include "animals.h"
#include "people.h"
#include "bases.h"
#include "props.h"
/* Lettering: a distance field made by words.py, given thickness. */
static float *word; static int wordW, wordH; static char wordName[40];
static float ink(float x, float y) {
    x = x * 200 + 40; y = 240 - y * 200; x = clampf(x, 0, wordW - 1.01f); y = clampf(y, 0, wordH - 1.01f);
    int i = x, j = y; float u = x - i, v = y - j; float *q = word + j * wordW + i;
    return mixf(mixf(q[0], q[1], u), mixf(q[wordW], q[wordW + 1], u), v);
}
static int tint[] = {0xe0412f, 0x2b78c5, 0xf2a51f, 0x2f9c6d, 0xb8276a};
static void lettering(void) {
    int single = wordName[0] == 't' || wordName[0] == 'n';
    float d = ink(P.x, P.y), z = fabsf(P.z);
    if (single) { float r = .07f, a = d - .012f + r, b = z - .13f + r; put((len(v3(fmaxf(a, 0), fmaxf(b, 0), 0)) + fminf(fmaxf(a, b), 0) - r) * .9f, tint[(unsigned) (wordName[2] * 7) % 5], 0); }
    else if (!strcmp(wordName, "w_play")) { float L = (wordW - 80) / 200.f, x = fabsf(P.x - L / 2) - L / 2 - .62f + .3f, y = fabsf(P.y - .34f) - .66f + .3f; slab(sqrtf(fmaxf(x, 0) * fmaxf(x, 0) + fmaxf(y, 0) * fmaxf(y, 0)) + fminf(fmaxf(x, y), 0) - .3f + .012f * sinf(P.x * 9) + .01f * sinf(P.y * 11), 0x2f9c6d); float r = .05f, a = d + r, b = z - .16f + r; put((len(v3(fmaxf(a, 0), fmaxf(b, 0), 0)) + fminf(fmaxf(a, b), 0) - r) * .9f, 0xfff3d6, 0); }
    else { float L = (wordW - 80) / 200.f, bd = fmaxf(fabsf(P.x - L / 2) - L / 2 - .2f - .03f * sinf(P.y * 23), fabsf(P.y - .34f) - .52f - .02f * sinf(P.x * 9)); slab(bd, 0xf4ead2); float r = .04f, a = d + r, b = z - .15f + r; put((len(v3(fmaxf(a, 0), fmaxf(b, 0), 0)) + fminf(fmaxf(a, b), 0) - r) * .9f, 0xc9341f, 0); }
}
static void letteringP(V *c, V p, V n, int s) {
    if (!strcmp(wordName, "w_play")) { float L = (wordW - 80) / 200.f, x = fabsf(p.x - L / 2) - L / 2 - .62f + .3f, y = fabsf(p.y - .34f) - .66f + .3f; if (c->x < .5f) dab(c, 0xffc93c, in(fabsf(sqrtf(fmaxf(x, 0) * fmaxf(x, 0) + fmaxf(y, 0) * fmaxf(y, 0)) + fminf(fmaxf(x, y), 0) - .3f + .10f) - .022f)); return; }
    if (wordName[0] == 'n') { dab(c, 0xfff3d6, 1); return; }
    if (wordName[0] == 't') { float d = ink(p.x, p.y); for (int j = -3; j < 9; j++) for (int i = -1; i < 9; i++) { float x = i * .16f + (j & 1) * .08f, y = j * .14f; if (ink(x, y) < -.06f) spot(c, x, y, .026f, 0xfff0cf); } dab(c, 0xfff0cf, in(fabsf(d + .035f) - .006f)); if (wordName[2] == 'Z') { *c = hex(0x7a2f8f); dab(c, 0xfdf3dc, in(-.045f - d)); } }
}
static Model Word = {wordName, lettering, letteringP, 0, 0, 1, 1, 256, 1, 0, {{0}}, 1};
static Model *all[] = {ANIMALS, PEOPLE, BASES, PROPS, &Word};
#define COUNT (int) (sizeof all / sizeof *all)

static _Thread_local const Model *M;
static float bare(V p) { P = p; g.d = 1e9f; wantColour = 0; M->shape(); return g.d; }

/* Overlapping torn strips: each patch lies at its own height and ends in a soft step. */
static float strips(V p, float *edge) {
    p = mul(p, 4.2f); p.x += .35f * p.y;
    int bi = floorf(p.x), bj = floorf(p.y * 1.5f), bk = floorf(p.z);
    V q = v3(p.x, p.y * 1.5f, p.z);
    float d1 = 9, d2 = 9, h1 = 0, h2 = 0;
    for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) for (int c = -1; c <= 1; c++) {
        int i = bi + a, j = bj + b, k = bk + c;
        V o = v3(i + hash(i, j, k), j + hash(i + 71, j, k), k + hash(i, j + 37, k));
        float d = len(sub(o, q)), h = hash(i, j, k + 91);
        if (d < d1) { d2 = d1; h2 = h1; d1 = d; h1 = h; } else if (d < d2) { d2 = d; h2 = h; }
    }
    float t = ss(0, .10f, d2 - d1);
    *edge = 1 - ss(0, .06f, d2 - d1);
    return mixf((h1 + h2) / 2, h1, t);
}
static float relief(V p) {
    float e, s = strips(p, &e);
    return .013f * s + .006f * noise(mul(p, 16)) + .0016f * noise(mul(p, 60));
}
static V slope(V p) {
    const float e = .0035f;
    float d = bare(p) - relief(p);
    V n = v3(0, 0, 0);
    n.x = bare(v3(p.x + e, p.y, p.z)) - relief(v3(p.x + e, p.y, p.z)) - d;
    n.y = bare(v3(p.x, p.y + e, p.z)) - relief(v3(p.x, p.y + e, p.z)) - d;
    n.z = bare(v3(p.x, p.y, p.z + e)) - relief(v3(p.x, p.y, p.z + e)) - d;
    return unit(n);
}
static V smoothSlope(V p) {
    const float e = .01f; float d = bare(p);
    return unit(v3(bare(v3(p.x + e, p.y, p.z)) - d, bare(v3(p.x, p.y + e, p.z)) - d, bare(v3(p.x, p.y, p.z + e)) - d));
}
/* Rows of small print, as on newspaper. */
static float print(V p) {
    float a = .5f * floorf(p.x * 2.3f + p.y * .8f), c = cosf(a), s = sinf(a), u = c * p.x + s * p.y, v = -s * p.x + c * p.y;
    float row = v * 26, r = row - floorf(row), w = u * 60;
    int k = floorf(w / 1.0f);
    return (r > .3f && r < .72f && hash(k, (int) floorf(row), 5) > .3f) ? 1 : 0;
}

typedef struct { float r, gg, b, nx, ny, ao, a, shine; } Px;
static int quick, W, HH;
static float X0, Y0, S;
static Px *out;

static int shootZ(float x, float y, V *hit) {
    float z = 2.2f;
    for (int i = 0; i < 110; i++) {
        float d = bare(v3(x, y, z));
        if (d < .0012f) { *hit = v3(x, y, z); return 1; }
        z -= d * .85f;
        if (z < -2.2f) return 0;
    }
    return bare(v3(x, y, z)) < .01f ? (*hit = v3(x, y, z), 1) : 0;
}
static void pixel(int i, int j) {
    int n = quick ? 1 : 3;
    Px s = {0};
    for (int a = 0; a < n * n; a++) {
        float x = X0 + (i + (a % n + .5f) / n) * S / W, y = Y0 + S * HH / W - (j + (a / n + .5f) / n) * S / W;
        V p;
        if (!shootZ(x, y, &p)) continue;
        V nn = slope(p), ns = smoothSlope(p);
        P = p; g.d = 1e9f; wantColour = 1; M->shape(); V c = g.c; wantColour = 0;
        /* A brush is never quite where it was meant to be. */
        V q = p; q.x += .016f * wob(p, 7); q.y += .016f * wob(add(p, v3(9, 3, 1)), 7);
        P = q; soft = .7f * S / W + .002f;
        M->paint(&c, q, ns, scheme);
        /* Streaks of the brush and thin places. */
        float st = noise(v3(p.x * 5 + p.y * 3, p.y * 38 + p.x * 8, p.z * 5)), th = fbm(mul(p, 3.1f));
        c = mul(c, .84f + .2f * st + .16f * th);
        float e; strips(p, &e);
        c = mul(c, 1 - .16f * e);
        /* Worn places: more on whatever sticks out. */
        float out1 = clampf(bare(add(p, mul(ns, -.09f))) + .09f, 0, .09f) / .09f;
        float seed = M->name[0] * 1.7f + M->name[1] * 3.1f + M->name[2];
        float wear = fbm(mul(add(p, v3(fmodf(seed, 17), fmodf(seed * 1.3f, 13), 2)), 5.2f)) - (M->schemes == 4 ? .045f : M->size < 512 ? .06f : 0) + .11f * out1 + .05f * e;
        float chip = ss(.712f, .727f, wear), rim = ss(.682f, .712f, wear) * (1 - chip);
        c = mix3(c, v3(.86f, .83f, .75f), rim * .75f);
        if (chip > 0) { V paper = mul(v3(.66f, .63f, .54f), .9f + .2f * th); paper = mix3(paper, v3(.16f, .15f, .15f), .7f * print(p)); c = mix3(c, paper, chip); }
        float ao = 1;
        for (int k = 1; k <= 5; k++) { float h = .035f * k * k; ao -= (h - clampf(bare(add(p, mul(ns, h))), 0, h)) / h * .2f * (1.3f - .15f * k); }
        ao = clampf(ao, .15f, 1);
        s.r += c.x; s.gg += c.y; s.b += c.z; s.nx += nn.x; s.ny += nn.y; s.ao += ao; s.a += 1; s.shine += 1 - .85f * fmaxf(chip, rim);
    }
    if (s.a > 0) { float k = 1 / s.a; s.r *= k; s.gg *= k; s.b *= k; s.nx *= k; s.ny *= k; s.ao *= k; s.shine *= k; s.a /= n * n; }
    out[j * W + i] = s;
}
static int row; static pthread_mutex_t lock = PTHREAD_MUTEX_INITIALIZER;
static const Model *current;
static void *work(void *x) {
    M = current;
    for (;;) { pthread_mutex_lock(&lock); int j = row++; pthread_mutex_unlock(&lock); if (j >= HH) return 0; for (int i = 0; i < W; i++) pixel(i, j); }
}
static unsigned char b8(float x) { return (unsigned char) clampf(x * 255 + .5f, 0, 255); }
int main(int n, char **a) {
    const char *dir = a[2]; quick = n > 3;
    char path[400]; FILE *info;
    for (int k = 0; k < COUNT; k++) {
        Model *m = all[k];
        if (m == &Word) {
            if (n < 5) continue;
            strcpy(wordName, a[1]); sprintf(path, "%s/%s.sdf", a[4], a[1]); FILE *f = fopen(path, "rb"); if (!f) return 1;
            fread(&wordW, 4, 1, f); fread(&wordH, 4, 1, f); word = malloc(4 * wordW * wordH); fread(word, 4, wordW * wordH, f); fclose(f);
            quick = a[3][0] == 'q'; float L = (wordW - 80) / 200.f;
            if (wordName[0] == 'w') { m->x0 = -.3f; m->x1 = L + .3f; m->y0 = -.25f; m->y1 = .95f; m->size = 512; if (!strcmp(wordName, "w_play")) { m->x0 = -.7f; m->x1 = L + .7f; m->y0 = -.4f; m->y1 = 1.08f; } } else { m->x0 = L / 2 - .62f; m->x1 = L / 2 + .62f; m->y0 = -.3f; m->y1 = .94f; m->size = wordName[0] == 'n' ? 128 : 256; }
        }
        if (strcmp(a[1], "all") && strcmp(a[1], m->name)) continue;
        current = m;
        for (scheme = 0; scheme < (quick && !strchr(a[3], 'a') ? 1 : m->schemes); scheme++) {
            W = quick ? 300 : m->size; float w = m->x1 - m->x0, h = m->y1 - m->y0; S = fmaxf(w, h);
            X0 = (m->x0 + m->x1 - S) / 2; HH = w > 3.2f * h ? W / 4 : W; Y0 = (m->y0 + m->y1 - S * HH / W) / 2;
            out = calloc(W * HH, sizeof *out); row = 0;
            pthread_t t[4]; for (int i = 0; i < 4; i++) pthread_create(t + i, 0, work, 0); for (int i = 0; i < 4; i++) pthread_join(t[i], 0);
            sprintf(path, "%s/%s_%d.rgb", dir, m->name, scheme); FILE *f = fopen(path, "wb");
            for (int j = 0; j < HH; j++) for (int q = 0; q < 3; q++) for (int i = 0; i < W; i++) {
                Px *p = out + j * W + i; unsigned char c[3];
                if (q == 0) { c[0] = b8(powf(p->r, 1 / 2.2f)); c[1] = b8(powf(p->gg, 1 / 2.2f)); c[2] = b8(powf(p->b, 1 / 2.2f)); }
                else if (q == 1) { c[0] = b8(p->nx * .5f + .5f); c[1] = b8(p->ny * .5f + .5f); c[2] = b8(p->ao); }
                else { c[0] = b8(p->a); c[1] = b8(p->shine); c[2] = 0; }
                fwrite(c, 3, 1, f);
            }
            fclose(f); free(out);
        }
        sprintf(path, "%s/%s.txt", dir, m->name); info = fopen(path, "w");
        fprintf(info, "%s %d %d %g %g %g %g %d", m->name, m->size, m->size * HH / W, X0, Y0, S, m->weight, m->neyes);
        for (int i = 0; i < m->neyes; i++) fprintf(info, " %g %g %g %06x", m->eye[i].x, m->eye[i].y, m->eye[i].r, m->eye[i].lid);
        fprintf(info, "\n"); fclose(info);
        printf("%s ", m->name); fflush(stdout);
    }
    puts("");
}
