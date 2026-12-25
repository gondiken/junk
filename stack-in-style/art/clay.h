/* Shapes, strips of paper and paint shared by everything that is modelled. x right, y up, z towards the viewer. */
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
typedef struct { float x, y, z; } V;
static inline V v3(float x, float y, float z) { V r = {x, y, z}; return r; }
static inline V add(V a, V b) { return v3(a.x + b.x, a.y + b.y, a.z + b.z); }
static inline V sub(V a, V b) { return v3(a.x - b.x, a.y - b.y, a.z - b.z); }
static inline V mul(V a, float k) { return v3(a.x * k, a.y * k, a.z * k); }
static inline float dot(V a, V b) { return a.x * b.x + a.y * b.y + a.z * b.z; }
static inline float len(V a) { return sqrtf(dot(a, a)); }
static inline V unit(V a) { return mul(a, 1 / (len(a) + 1e-9f)); }
static inline V mix3(V a, V b, float t) { return add(mul(a, 1 - t), mul(b, t)); }
static inline float mixf(float a, float b, float t) { return a + (b - a) * t; }
static inline float clampf(float x, float a, float b) { return x < a ? a : x > b ? b : x; }
static inline float ss(float a, float b, float x) { x = clampf((x - a) / (b - a), 0, 1); return x * x * (3 - 2 * x); }
static inline float hash(int x, int y, int z) {
    unsigned h = (unsigned) x * 374761393u + (unsigned) y * 668265263u + (unsigned) z * 2147483647u;
    h = (h ^ (h >> 13)) * 1274126177u; h ^= h >> 16; h *= 2246822519u; h ^= h >> 13;
    return (h & 0xffffff) / 16777216.f;
}
static float noise(V p) {
    int i = floorf(p.x), j = floorf(p.y), k = floorf(p.z);
    float u = p.x - i, v = p.y - j, w = p.z - k, r = 0;
    u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); w = w * w * (3 - 2 * w);
    for (int a = 0; a < 8; a++)
        r += hash(i + (a & 1), j + (a >> 1 & 1), k + (a >> 2)) * (a & 1 ? u : 1 - u) * (a & 2 ? v : 1 - v) * (a & 4 ? w : 1 - w);
    return r;
}
static float fbm(V p) { return noise(p) * .5f + noise(mul(p, 2.03f)) * .27f + noise(mul(p, 4.1f)) * .15f + noise(mul(p, 8.3f)) * .08f; }

/* ---- Building a figure: each call melts another lump into it ---- */
typedef struct { float d; V c; } G;          /* distance and colour so far */
static _Thread_local G g;
static _Thread_local V P;                     /* the point being asked about */
static _Thread_local int wantColour;
static inline V hex(int h) { return v3(powf((h >> 16) / 255.f, 2.2f), powf((h >> 8 & 255) / 255.f, 2.2f), powf((h & 255) / 255.f, 2.2f)); }
static void put(float d, int col, float k) {
    if (g.d > 1e8f) { g.d = d; if (wantColour) g.c = hex(col); return; }
    if (k <= 0) { if (d < g.d) { g.d = d; if (wantColour) g.c = hex(col); } return; }
    float h = clampf(.5f + .5f * (g.d - d) / k, 0, 1);
    /* Paint stays crisp where the lumps melt together. */
    if (wantColour) { float s = ss(.42f, .58f, h); if (s > 0) g.c = mix3(g.c, hex(col), s); }
    g.d = mixf(g.d, d, h) - k * h * (1 - h);
}
static inline V turnz(V p, float a) { float c = cosf(a), s = sinf(a); return v3(c * p.x + s * p.y, -s * p.x + c * p.y, p.z); }
static float dEll(V p, V r) {
    float k0 = len(v3(p.x / r.x, p.y / r.y, p.z / r.z)), k1 = len(v3(p.x / (r.x * r.x), p.y / (r.y * r.y), p.z / (r.z * r.z)));
    return k0 < 1e-4f ? -fminf(r.x, fminf(r.y, r.z)) : k0 * (k0 - 1) / k1;
}
static float dCap(V p, V a, V b, float ra, float rb) {
    V ba = sub(b, a), pa = sub(p, a);
    float h = clampf(dot(pa, ba) / dot(ba, ba), 0, 1);
    return len(sub(pa, mul(ba, h))) - mixf(ra, rb, h);
}
/* Oval at x y z, sizes, turned by a in the picture plane. */
static void ov(float x, float y, float z, float rx, float ry, float rz, float a, int col, float k) {
    put(dEll(turnz(sub(P, v3(x, y, z)), a), v3(rx, ry, rz)), col, k);
}
static void ca(float x, float y, float z, float x2, float y2, float z2, float r, float r2, int col, float k) { put(dCap(P, v3(x, y, z), v3(x2, y2, z2), r, r2), col, k); }
/* A bend through three points. */
static void bend(float x, float y, float z, float mx, float my, float mz, float x2, float y2, float z2, float r, float r2, int col, float k) {
    float best = 1e9f; V a = v3(x, y, z), m = v3(mx, my, mz), b = v3(x2, y2, z2), o = a; 
    for (int i = 1; i <= 8; i++) {
        float t = i / 8.f; V q = add(add(mul(a, (1 - t) * (1 - t)), mul(m, 2 * t * (1 - t))), mul(b, t * t));
        best = fminf(best, dCap(P, o, q, mixf(r, r2, t - .125f), mixf(r, r2, t))); o = q;
    }
    put(best, col, k);
}
/* A soft-cornered block. */
static void bx(float x, float y, float z, float rx, float ry, float rz, float round, float a, int col, float k) {
    V q = turnz(sub(P, v3(x, y, z)), a);
    q = v3(fabsf(q.x) - rx + round, fabsf(q.y) - ry + round, fabsf(q.z) - rz + round);
    put(len(v3(fmaxf(q.x, 0), fmaxf(q.y, 0), fmaxf(q.z, 0))) + fminf(fmaxf(q.x, fmaxf(q.y, q.z)), 0) - round, col, k);
}
/* An upright leg with a flat foot. */
static void leg(float x, float z, float top, float r, float foot, int col, float k) {
    V q = sub(P, v3(x, 0, z));
    float h = clampf(q.y / top, 0, 1), rr = mixf(foot, r, ss(0, .7f, h)), d = sqrtf(q.x * q.x + q.z * q.z) - rr;
    float dy = fmaxf(-q.y, q.y - top), rd = .03f;
    float a = d + rd, b = dy + rd;
    put(sqrtf(fmaxf(a, 0) * fmaxf(a, 0) + fmaxf(b, 0) * fmaxf(b, 0)) + fminf(fmaxf(a, b), 0) - rd, col, k);
}
/* Cuts the figure flat at a height. */
static void flat(float y) { float d = y - P.y; if (d > g.d) g.d = d; }

/* ---- Paint ---- */
static void dab(V *c, int col, float a) { if (a > 0) *c = mix3(*c, hex(col), a > 1 ? 1 : a); }
static _Thread_local float soft;              /* edge width of paint, about a pixel */
static inline float in(float d) { return ss(soft, -soft, d); }
static float wob(V p, float f) { return (noise(mul(p, f)) - .5f); }
/* A flower with n petals: petal colour, heart colour. */
static void flower(V *c, float x, float y, float r, int n, float turn, int petal, int heart) {
    float dx = P.x - x, dy = P.y - y, d = sqrtf(dx * dx + dy * dy);
    if (d > r * 1.3f) return;
    float a = atan2f(dy, dx) + turn, m = fabsf(cosf(a * n / 2));
    dab(c, petal, in(d - r * (.42f + .58f * powf(m, .7f))));
    dab(c, heart, in(d - r * .3f));
}
static void spot(V *c, float x, float y, float r, int col) { float dx = P.x - x, dy = P.y - y; dab(c, col, in(sqrtf(dx * dx + dy * dy) - r)); }
static void ring(V *c, float x, float y, float r, float w, int col) { float dx = P.x - x, dy = P.y - y; dab(c, col, in(fabsf(sqrtf(dx * dx + dy * dy) - r) - w)); }
/* A leaf-shaped dab from one point to another. */
static void leaf(V *c, float x, float y, float x2, float y2, float w, int col) {
    float ux = x2 - x, uy = y2 - y, l = sqrtf(ux * ux + uy * uy), dx = P.x - x, dy = P.y - y; ux /= l; uy /= l;
    float t = (dx * ux + dy * uy) / l, s = fabsf(-dx * uy + dy * ux);
    if (t <= 0 || t >= 1) return;
    dab(c, col, in(s - w * sinf(3.14159f * powf(t, .75f))));
}
static void line(V *c, float x, float y, float x2, float y2, float w, int col) { dab(c, col, in(dCap(v3(P.x, P.y, 0), v3(x, y, 0), v3(x2, y2, 0), w, w))); }
/* Dots along a curve. */
static void dots(V *c, float x, float y, float mx, float my, float x2, float y2, int n, float r, int col) {
    for (int i = 0; i < n; i++) { float t = n < 2 ? 0 : i / (n - 1.f), a = (1 - t) * (1 - t), b = 2 * t * (1 - t), e = t * t; spot(c, a * x + b * mx + e * x2, a * y + b * my + e * y2, r, col); }
}
static void curve(V *c, float x, float y, float mx, float my, float x2, float y2, float w, int col) {
    float ox = x, oy = y, best = 9;
    for (int i = 1; i <= 10; i++) { float t = i / 10.f, a = (1 - t) * (1 - t), b = 2 * t * (1 - t), e = t * t, qx = a * x + b * mx + e * x2, qy = a * y + b * my + e * y2;
        best = fminf(best, dCap(v3(P.x, P.y, 0), v3(ox, oy, 0), v3(qx, qy, 0), w * (.45f + .55f * sinf(3.14f * (t - .05f))), w * (.45f + .55f * sinf(3.14f * t)))); ox = qx; oy = qy; }
    dab(c, col, in(best));
}

typedef struct { float x, y, r; int lid; } Eye;
typedef struct Model {
    const char *name;
    void (*shape)(void);
    void (*paint)(V *c, V p, V n, int scheme);
    float x0, y0, x1, y1;       /* what the picture covers */
    int size, schemes, neyes;
    Eye eye[2];
    float weight;
} Model;
