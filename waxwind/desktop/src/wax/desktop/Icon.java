package wax.desktop;

import java.io.File;
import javax.imageio.ImageIO;
import wax.gfx.Cloth;
import wax.gfx.Gl;
import wax.gfx.Ink;
import wax.gfx.Livery;
import wax.gfx.Paint;
import wax.sim.U;

/** Dyes the picture for the launcher in the game's own bath: a red sail on a curl of wind. Icon out.png size. */
public final class Icon {
    private Icon() { }

    private static Ink ink;

    /** A shape from curved sides, filled from a point inside. */
    private static void shape(float cx, float cy, float scale, float[]... p) {
        for (int i = 0; i < p.length; i++) {
            float[] a = p[i], b = p[(i + 1) % p.length];
            ink.corner(cx, cy, 0, 0, 0, 1, cx * scale, cy * scale);
            ink.corner(a[0], a[1], 0, 0, 0, 1, a[0] * scale, a[1] * scale);
            ink.corner(b[0], b[1], 0, 0, 0, 1, b[0] * scale, b[1] * scale);
        }
    }

    /** Points along a bent side: from a by way of m to b, n of them, the last left out. */
    private static float[][] bend(int n, float... q) {
        float[][] p = new float[n][];
        for (int i = 0; i < n; i++) {
            float t = i / (float) n, u = 1 - t;
            p[i] = new float[]{u * u * q[0] + 2 * u * t * q[2] + t * t * q[4], u * u * q[1] + 2 * u * t * q[3] + t * t * q[5]};
        }
        return p;
    }

    private static float[][] join(float[][]... p) {
        java.util.ArrayList<float[]> l = new java.util.ArrayList<float[]>();
        for (float[][] q : p) l.addAll(java.util.Arrays.asList(q));
        return l.toArray(new float[0][]);
    }

    private static float[][] cloud(float x, float y, float r, float turn) {
        float[][] p = new float[180][];
        for (int i = 0; i < 180; i++) {
            float a = i * U.PI / 90, q = r * (0.90f + 0.13f * U.abs(U.sin(a * 3.5f + turn)));
            p[i] = new float[]{x + U.cos(a) * q * 1.12f, y + U.sin(a) * q};
        }
        return p;
    }

    public static void main(String[] a) throws Exception {
        Still.assets();
        int n = Integer.parseInt(a[1]);
        DesktopGl gl = new DesktopGl(n, n);
        Cloth cloth = new Cloth(gl);
        cloth.size(n, n);
        cloth.dyes(0);
        ink = new Ink(gl);
        Paint wind = new Paint(gl), marks = new Paint(gl);
        float[] page = new float[16];
        page[0] = page[5] = page[15] = 1;
        page[10] = -1;
        cloth.begin();
        gl.depth(false, false);
        gl.cull(false);
        gl.blend(Gl.OFF);
        // Three dips of blue, the darkest in the middle, like a gust on the game's sea.
        ink.dye(0.42f, 0.03f, 0).area(1);
        ink.quad(-1, -1, 1, 1, 0, 0, 1.4f, 1.4f);
        float[] deep = {0.66f, 0.86f, 1.06f};
        for (int i = 0; i < 3; i++) {
            ink.dye(deep[i], 0.05f + 0.06f * i, 0.03f + 0.05f * i).with(i == 2 ? 0 : -1, 0, 0, 0).area(2 + i);
            if (i < 2) ink.pattern = -1;
            shape(0.04f, 0.06f, 1.0f, cloud(0.04f, 0.05f, 0.98f - 0.17f * i, 0.4f + i * 0.35f));
        }
        ink.draw(cloth, page, 0);
        ink.clear();
        // Launchers cut a circle out of the middle.
        page[0] = page[5] = 0.82f;
        page[13] = 0.01f;
        // The wind comes over the top and curls round before the sail.
        gl.blend(Gl.ALPHA);
        for (int k = 0; k < 2; k++) {
            wind.wax(1).kind(Paint.BAND, 0.02f, 0);
            wind.from();
            float x = -1.30f, y = k == 0 ? 0.20f : -0.12f, h = k == 0 ? 0.42f : 0.50f;
            float len = k == 0 ? 1.80f : 0.84f, size = k == 0 ? 0.205f : 0.150f, wide = k == 0 ? 0.034f : 0.027f;
            for (int i = 0; i <= 30; i++) {
                float t = i / 30f;
                wind.to(x, y, wide * (0.35f + 0.65f * t), 1);
                x += U.cos(h * (1 - t * 1.15f)) * len / 30;
                y += U.sin(h * (1 - t * 1.15f)) * len / 30;
            }
            float d = -h * 0.15f;
            for (int i = 0; i < 60; i++) {
                float t = i / 59f, r = size * (1 - 0.72f * t);
                d -= 7.0f / 60;
                x += U.cos(d) * r * 7.0f / 60;
                y += U.sin(d) * r * 7.0f / 60;
                wind.to(x, y, wide * (1 + 0.2f * t), 1);
            }
            wind.lay(0, 1);
            wind.kind(Paint.DISC, 0.02f, 0);
            wind.disc(x, y, 0, wide * 1.9f);
        }
        wind.draw(cloth, page);
        gl.blend(Gl.OFF);
        // Hull with its curled bow, then the sail.
        ink.dye(Livery.GOLD).area(20);
        ink.pattern = -1;
        float[][] top = join(bend(26, -0.60f, -0.22f, -0.10f, -0.52f, 0.42f, -0.34f), bend(16, 0.42f, -0.34f, 0.60f, -0.27f, 0.66f, 0.02f));
        float[][] keel = join(bend(26, -0.60f, -0.22f, -0.18f, -0.74f, 0.38f, -0.60f), bend(16, 0.38f, -0.60f, 0.70f, -0.48f, 0.66f, 0.02f));
        for (int i = 0; i < 42; i++) {
            float[] p0 = top[i], q0 = keel[i], p1 = i == 41 ? new float[]{0.66f, 0.02f} : top[i + 1], q1 = i == 41 ? p1 : keel[i + 1];
            for (float[] p : new float[][]{p0, q0, p1, q0, q1, p1}) ink.corner(p[0], p[1], 0, 0, 0, 1, p[0], p[1]);
        }
        ink.dye(Livery.GOLD).with(4, Livery.NIGHT).area(22);
        float[] foot = {-0.36f, -0.30f}, head = {0.06f, 0.66f}, clew = {0.52f, -0.10f};
        float[][] luff = bend(24, foot[0], foot[1], -0.34f, 0.32f, head[0], head[1]), inner = bend(24, foot[0] + 0.07f, foot[1] + 0.02f, -0.20f, 0.28f, head[0] + 0.03f, head[1] - 0.03f);
        for (int i = 0; i < 24; i++) {
            float[] p0 = luff[i], q0 = inner[i], p1 = i == 23 ? head : luff[i + 1], q1 = i == 23 ? new float[]{head[0] + 0.03f, head[1] - 0.03f} : inner[i + 1];
            float u0 = i / 24f * 1.05f, u1 = (i + 1) / 24f * 1.05f;
            ink.corner(p0[0], p0[1], 0, 0, 0, 1, u0, 0.98f);
            ink.corner(q0[0], q0[1], 0, 0, 0, 1, u0, 0.02f);
            ink.corner(p1[0], p1[1], 0, 0, 0, 1, u1, 0.98f);
            ink.corner(q0[0], q0[1], 0, 0, 0, 1, u0, 0.02f);
            ink.corner(q1[0], q1[1], 0, 0, 0, 1, u1, 0.02f);
            ink.corner(p1[0], p1[1], 0, 0, 0, 1, u1, 0.98f);
        }
        ink.dye(Livery.RED).with(0, Livery.GOLD).area(24);
        shape(0.10f, 0.04f, 1.6f, join(inner, bend(24, head[0] + 0.03f, head[1] - 0.03f, 0.22f, 0.24f, clew[0], clew[1]), bend(20, clew[0], clew[1], 0.12f, -0.30f, foot[0] + 0.07f, foot[1] + 0.02f)));
        ink.draw(cloth, page, 0);
        // Two rows of drops for the water.
        gl.blend(Gl.ALPHA);
        for (int k = 0; k < 2; k++) for (int i = 0; i < 18; i++) {
            float s = ((i + 0.5f * k) / 17 * 2 - 1) * 1.25f;
            marks.wax(1).kind(Paint.DISC, 0.02f, 0);
            marks.disc(s, -0.70f - 0.13f * k + 0.035f * U.sin(s * 7 + k * 2), 0, 0.026f - 0.004f * k);
        }
        marks.draw(cloth, page);
        cloth.show(9.5f);
        ImageIO.write(gl.image(), "png", new File(a[0]));
    }
}
