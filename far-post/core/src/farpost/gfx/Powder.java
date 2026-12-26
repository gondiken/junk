package farpost.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import farpost.Rng;
import farpost.U;

/**
 * Loose pigment: single grains and soft puffs, thrown once and then left to the graphics chip (POWDER_V), in a ring that forgets
 * the oldest first. What comes down on the pitch is printed into a picture of it and stays there.
 */
public final class Powder {
    private static final int N = 14000, STRIDE = 36, LATER = 90;
    /** The part of the pitch that keeps what falls on it: corner and size in metres. */
    static final float X0 = -17, Z0 = -7, W = 34, D = 40;
    static final int SIZE = 1024;
    private final ByteBuffer b = ByteBuffer.allocateDirect(N * STRIDE).order(ByteOrder.nativeOrder());
    private final float[] end = new float[N], born = new float[N];
    private final int[] mesh;
    final int[] stain;
    /** Next to be written, first still to be sent, oldest in the air, first not printed yet. */
    private int head, sent, tail, wet;
    /** How long everything takes to come down before it is printed. */
    private static final float DRY = 1.3f;
    private final Rng r = new Rng(12);
    private final Gl gl;
    private float now;
    /** 0 to 1: how much of it there is, less on slow phones. */
    public float plenty = 1;
    private boolean wipe = true;

    Powder(Gl gl) {
        this.gl = gl;
        mesh = gl.mesh(STRIDE, new int[][]{{4, 0, 0}, {4, 0, 16}, {4, 1, 32}});
        gl.upload(mesh, null, N * STRIDE, null, 0, true);
        stain = gl.target(SIZE, SIZE, false);
    }

    void put(float x, float y, float z, float vx, float vy, float vz, float size, float life, int c) {
        int o = head * STRIDE;
        b.putFloat(o, x).putFloat(o + 4, y).putFloat(o + 8, z).putFloat(o + 12, now).putFloat(o + 16, vx).putFloat(o + 20, vy).putFloat(o + 24, vz).putFloat(o + 28, size);
        b.put(o + 32, (byte) (c >> 16)).put(o + 33, (byte) (c >> 8)).put(o + 34, (byte) c).put(o + 35, (byte) U.clamp((life - 0.3f) / 8 * 255, 0, 255));
        born[head] = now; end[head] = now + life;
        head = (head + 1) % N;
        if (head == tail) tail = (tail + 1) % N;
        if (head == wet) wet = (wet + 1) % N;
        if (head == sent) sent = (sent + 1) % N;
    }

    void grain(float x, float y, float z, float vx, float vy, float vz, float life, int c) { put(x, y, z, vx, vy, vz, r.range(0.007f, 0.017f), life, c); }
    void puff(float x, float y, float z, float vx, float vy, float vz, float size, float life, int c) { put(x, y, z, vx, vy, vz, -size, life, c); }

    /** A cloud going off in all directions. n grains; power in metres a second; the colours are shared out in lumps. */
    public void burst(float x, float y, float z, int n, float power, float up, float size, float life, int... c) {
        n = (int) (n * plenty);
        int puffs = Math.max(1, n / 26);
        for (int i = 0; i < puffs; i++) {
            float a = r.range(0, U.TAU), e = r.range(-0.5f, 1), h = U.sqrt(1 - e * e * 0.9f), s = power * r.range(0.25f, 0.85f);
            puff(x + U.cos(a) * h * size * 0.5f, y + e * size * 0.5f, z + U.sin(a) * h * size * 0.5f, U.cos(a) * h * s, e * s * 0.8f + up * 0.6f, U.sin(a) * h * s, size * r.range(0.55f, 1.15f), life * r.range(0.6f, 1.1f), c[i % c.length]);
        }
        for (int i = 0; i < n; i++) {
            // Thrown in tongues, not evenly.
            int k = r.i(c.length); float a = k * 2.399f + r.range(-1.3f, 1.3f) * r.f(), e = r.range(-0.6f, 1), h = U.sqrt(1 - e * e * 0.9f), s = power * (0.15f + 1.5f * r.f() * r.f());
            if (r.chance(0.4f)) a = r.range(0, U.TAU);
            grain(x + U.cos(a) * h * size * 0.3f, y + e * size * 0.3f, z + U.sin(a) * h * size * 0.3f, U.cos(a) * h * s, e * s + up * r.range(0.5f, 1.3f), U.sin(a) * h * s, life * r.range(0.8f, 1.9f), c[k]);
        }
    }

    /** Thrown one way, from a hand or a foot. */
    public void toss(float x, float y, float z, float vx, float vy, float vz, float wide, int n, float size, float life, int... c) {
        n = (int) (n * plenty);
        for (int i = 0; i < n; i++) { float s = r.range(0.2f, 1.1f); grain(x, y, z, vx * s + r.range(-wide, wide), vy * s + r.range(-wide, wide) * 0.6f, vz * s + r.range(-wide, wide), life * r.range(0.6f, 1.5f), c[r.i(c.length)]); }
        for (int i = 0; i < Math.max(1, n / 30); i++) { float s = r.range(0.2f, 0.8f); puff(x, y, z, vx * s + r.range(-wide, wide) * 0.5f, vy * s, vz * s + r.range(-wide, wide) * 0.5f, size * r.range(0.6f, 1.2f), life * r.range(0.5f, 0.9f), c[i % c.length]); }
    }

    /** Nothing in the air; all: a clean pitch as well. */
    public void clear(boolean all) { tail = head; if (all) { wet = head; wipe = true; } }

    /** Before the picture is drawn: sends what is new to the chip, and prints what has landed. */
    void settle(float clock, Prog p, int noise) {
        now = clock;
        if (sent != head) {
            if (head > sent) send(sent, head); else { send(sent, N); if (head > 0) send(0, head); }
            sent = head;
        }
        while (tail != head && end[tail] < now) tail = (tail + 1) % N;
        int to = wet, n = 0;
        while (to != head && born[to] + DRY < now) { to = (to + 1) % N; n++; }
        if (!wipe && n < LATER && !(n > 0 && now - born[wet] > DRY + 0.25f)) return;
        gl.beginTarget(stain);
        if (wipe) { gl.wipe(); wipe = false; }
        if (n > 0) {
            use(p, noise, 1, SIZE / W, null);
            gl.blend(1); gl.depth(false, false);
            range(wet, to);
            gl.blend(0); wet = to;
        }
        gl.endTarget(stain, 1, 1);
    }

    private void send(int from, int to) { b.position(from * STRIDE); b.limit(to * STRIDE); gl.patch(mesh, from * STRIDE, b.slice().order(ByteOrder.nativeOrder()), (to - from) * STRIDE); b.clear(); }
    private void range(int from, int to) { if (to >= from) { if (to > from) gl.points(mesh, from, to - from); } else { gl.points(mesh, from, N - from); if (to > 0) gl.points(mesh, 0, to); } }

    private void use(Prog p, int noise, float flat, float px, float[] vp) {
        gl.use(p.id); gl.bind(0, noise); gl.u1i(p.u("uTex"), 0); gl.u1f(p.u("uNow"), now); gl.u1f(p.u("uFlat"), flat); gl.u1f(p.u("uPx"), px); gl.u4f(p.u("uMap"), X0, Z0, 1 / W, 1 / D);
        if (vp != null) gl.m4(p.u("uVP"), vp);
    }

    /** px: pixels a metre covers one metre away. */
    void draw(Prog p, int noise, float[] vp, Camera c, float px) {
        if (tail == head) return;
        use(p, noise, 0, px, vp); gl.u3f(p.u("uEye"), c.x, c.y, c.z);
        range(tail, head);
    }
}
