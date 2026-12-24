package tide.gfx;

import java.util.Random;

/** Everything that stands around the pool of each shore. Built once; sway is stored where creatures keep their bone. */
public final class Scenery {
    private final Sculpt s = new Sculpt();
    private final Random r;
    private final int shore;

    private Scenery(int shore) {
        this.shore = shore;
        r = new Random(shore * 77 + 5);
    }

    public static Sculpt build(int shore) {
        Scenery c = new Scenery(shore);
        c.all();
        return c.s;
    }

    private float f(float a, float b) { return a + (b - a) * r.nextFloat(); }

    private static int mix(int a, int b, float t) {
        int o = 0;
        for (int i = 0; i < 24; i += 8) o |= (int) ((a >> i & 255) + ((b >> i & 255) - (a >> i & 255)) * t) << i;
        return o;
    }

    /** A rock from a few overlapping lumps. */
    private void rock(float x, float z, float w, int top, int low) {
        s.bone(0).gloss(0.12f);
        int n = 2 + r.nextInt(2);
        for (int i = 0; i < n; i++) {
            float k = i == 0 ? 1 : f(0.45f, 0.75f);
            s.color(mix(top, low, f(0, 0.25f)), low).at(x + (i == 0 ? 0 : f(-0.6f, 0.6f) * w), w * k * f(0.1f, 0.3f), z + (i == 0 ? 0 : f(-0.5f, 0.5f) * w), f(-0.3f, 0.3f), f(0, 3), f(-0.3f, 0.3f));
            s.ball(w * k * f(0.8f, 1), w * k * f(0.6f, 0.85f), w * k * f(0.7f, 0.95f), f(-0.15f, 0.3f), 9);
        }
    }

    private void kelp(float x, float z, float h, int a, int b) {
        s.gloss(0.4f);
        int n = 2 + r.nextInt(3);
        for (int i = 0; i < n; i++) {
            float bx = x + f(-0.25f, 0.25f), bz = z + f(-0.25f, 0.25f), hh = h * f(0.7f, 1), w = f(0.07f, 0.13f), c = f(-0.3f, 0.3f);
            // Swaying more towards the tip is built in through several pieces.
            for (int j = 0; j < 4; j++) {
                float y0 = hh * j / 4, y1 = hh * (j + 1) / 4;
                s.bone(0).color(mix(a, b, j / 4f), mix(a, b, 0.6f));
                sway = j;
                s.at(0, 0, 0);
                int from = s.n;
                s.tube(5, 0.3f, bx + (float) Math.sin(j * 1.3f + c) * 0.14f, y0, bz, w * (j == 0 ? 0.5f : 1), bx + (float) Math.sin((j + 1) * 1.3f + c) * 0.14f, y1, bz, w * (j == 3 ? 0.12f : 1));
                bend(from, hh);
            }
        }
    }

    private float sway;

    /** Gives plant vertices a sway that grows with height. */
    private void bend(int from, float h) {
        for (int i = from; i < s.n; i += Sculpt.STRIDE) s.v[i + 10] = Math.max(0, s.v[i + 1] / h) * 1.6f;
    }

    private void coral(float x, float z, float h, int c, int kind) {
        s.bone(0).gloss(0.25f);
        if (kind == 0) {
            // Branches.
            int n = 6 + r.nextInt(4);
            for (int i = 0; i < n; i++) {
                float t = f(0, 6.28f), o = f(0.15f, 0.55f) * h, hh = h * f(0.6f, 1), w = h * 0.08f;
                float ex = x + (float) Math.cos(t) * o, ez = z + (float) Math.sin(t) * o;
                s.color(mix(c, 0xFFFFFF, 0.35f), c).at(0, 0, 0).tube(6, 1, x, 0, z, w * 1.2f, x + (ex - x) * 0.6f, hh * 0.45f, z + (ez - z) * 0.6f, w, ex, hh, ez, w * 0.75f);
            }
        } else if (kind == 1) {
            // Round brain coral.
            s.color(mix(c, 0xFFFFFF, 0.25f), mix(c, 0x203040, 0.35f)).at(x, h * 0.12f, z).ball(h * 0.6f, h * 0.45f, h * 0.55f, 0, 14);
            for (int i = 0; i < 16; i++) {
                double y = 0.95 - 0.8 * i / 16, q = Math.sqrt(1 - y * y), t = i * 2.4;
                s.color(mix(c, 0xFFFFFF, 0.5f), c).at(x + (float) (Math.cos(t) * q) * h * 0.58f, h * 0.12f + (float) y * h * 0.44f, z + (float) (Math.sin(t) * q) * h * 0.53f).ball(h * 0.09f, h * 0.05f, h * 0.09f, 0, 6);
            }
        } else {
            // Tubes.
            for (int i = 0; i < 5; i++) {
                float tx = x + f(-0.35f, 0.35f) * h, tz = z + f(-0.35f, 0.35f) * h, hh = h * f(0.4f, 0.95f), w = h * f(0.1f, 0.15f);
                s.color(mix(c, 0xFFFFFF, 0.2f), c).at(tx, 0, tz, f(-0.15f, 0.15f), 0, f(-0.15f, 0.15f)).lathe(9, 1, w, 0, w * 0.85f, hh * 0.7f, w * 1.15f, hh, w * 0.8f, hh * 0.98f, w * 0.6f, hh * 0.7f, 0.001f, hh * 0.68f);
            }
        }
    }

    private void scallop(float x, float z, float w, int c) {
        s.bone(0).gloss(0.5f);
        float yaw = f(0, 6.28f);
        for (int i = -3; i <= 3; i++) {
            float a = yaw + i * 0.27f, l = w * (1 - Math.abs(i) * 0.07f);
            s.color(i % 2 == 0 ? c : mix(c, 0xFFFFFF, 0.45f), mix(c, 0x604040, 0.3f)).at(x + (float) Math.sin(a) * l * 0.5f, w * 0.09f, z + (float) Math.cos(a) * l * 0.5f, 0.2f, a, 0).ball(w * 0.13f, w * 0.12f, l * 0.52f, -0.3f, 7);
        }
    }

    private void spiral(float x, float z, float w, int c) {
        s.bone(0).gloss(0.5f);
        float a = f(0, 6.28f);
        for (int i = 0; i < 5; i++) {
            float k = 1 - i * 0.19f, d = i * 0.33f * w;
            s.color(i % 2 == 0 ? c : mix(c, 0xFFFFFF, 0.4f), mix(c, 0x504040, 0.3f)).at(x + (float) Math.sin(a) * d, w * 0.3f * k, z + (float) Math.cos(a) * d).ball(w * 0.36f * k, w * 0.34f * k, w * 0.32f * k, 0, 9);
        }
    }

    private void pebbles(int n, int a, int b, float lo, float hi) {
        s.bone(0).gloss(0.3f);
        for (int i = 0; i < n; i++) {
            float x = f(-5.6f, 5.6f), z = f(-8.4f, 8.4f);
            // Keep most of the field itself clear, so creatures stay easy to read.
            if (Math.abs(x) < 4.9f && Math.abs(z) < 6.8f && r.nextFloat() < 0.72f) continue;
            float w = f(lo, hi);
            s.color(mix(a, b, r.nextFloat()), mix(b, 0x303848, 0.4f)).at(x, w * 0.2f, z, 0, f(0, 3), 0).ball(w, w * 0.55f, w * f(0.7f, 1), 0, 7);
        }
    }

    /** Hexagonal basalt columns. */
    private void columns(float x, float z, int n, float h) {
        s.bone(0).gloss(0.15f);
        for (int i = 0; i < n; i++) {
            float cx = x + (i % 3 - 1) * 0.78f + (i / 3 % 2) * 0.39f, cz = z + (i / 3) * 0.68f, hh = h * f(0.35f, 1);
            int c = mix(0x5A6473, 0x414A59, r.nextFloat());
            for (int k = 0; k < 6; k++) {
                double a = k * Math.PI / 3 + 0.52, b = a + Math.PI / 3;
                side(cx + (float) Math.cos(a) * 0.43f, cz + (float) Math.sin(a) * 0.43f, cx + (float) Math.cos(b) * 0.43f, cz + (float) Math.sin(b) * 0.43f, cx, cz, hh, c);
            }
        }
    }

    private void side(float ax, float az, float bx, float bz, float cx, float cz, float h, int c) {
        float nx = (ax + bx) / 2 - cx, nz = (az + bz) / 2 - cz;
        flat(ax, 0, az, bx, 0, bz, bx, h, bz, nx, 0, nz, c);
        flat(ax, 0, az, bx, h, bz, ax, h, az, nx, 0, nz, c);
        flat(cx, h, cz, ax, h, az, bx, h, bz, 0, 1, 0, mix(c, 0xA9B4C0, 0.35f));
    }

    private void flat(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float nx, float ny, float nz, int c) {
        if (s.n + Sculpt.STRIDE * 3 > s.v.length) s.v = java.util.Arrays.copyOf(s.v, s.v.length * 2);
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        float[] p = {ax, ay, az, bx, by, bz, cx, cy, cz};
        for (int i = 0; i < 3; i++) {
            float[] v = s.v;
            v[s.n++] = p[i * 3]; v[s.n++] = p[i * 3 + 1]; v[s.n++] = p[i * 3 + 2];
            v[s.n++] = nx / l; v[s.n++] = ny / l; v[s.n++] = nz / l;
            v[s.n++] = (c >> 16 & 255) / 255f; v[s.n++] = (c >> 8 & 255) / 255f; v[s.n++] = (c & 255) / 255f;
            v[s.n++] = 0.12f; v[s.n++] = 0;
        }
    }

    private void box(float x, float y, float z, float w, float h, float d, float yaw, int c) {
        float co = (float) Math.cos(yaw), si = (float) Math.sin(yaw);
        float[][] q = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int k = 0; k < 4; k++) {
            float[] a = q[k], b = q[(k + 1) % 4];
            float ax = a[0] * w / 2, az = a[1] * d / 2, bx = b[0] * w / 2, bz = b[1] * d / 2, mx = (ax + bx) / 2, mz = (az + bz) / 2;
            float x0 = x + ax * co + az * si, z0 = z + az * co - ax * si, x1 = x + bx * co + bz * si, z1 = z + bz * co - bx * si;
            float nx = mx * co + mz * si, nz = mz * co - mx * si;
            flat(x0, y, z0, x1, y, z1, x1, y + h, z1, nx, 0, nz, c);
            flat(x0, y, z0, x1, y + h, z1, x0, y + h, z0, nx, 0, nz, c);
            flat(x, y + h, z, x0, y + h, z0, x1, y + h, z1, 0, 1, 0, mix(c, 0xFFFFFF, 0.12f));
        }
    }

    private void rope(float... q) { s.bone(0).gloss(0.1f).color(0xCDB083, 0x8A6E4C).at(0, 0, 0).tube(6, 1, q); }

    private void ice(float x, float z, float w, float h) {
        s.bone(0).gloss(0.9f);
        for (int i = 0; i < 3; i++) s.color(0xFFFFFF, 0x9CCBE6).at(x + f(-0.5f, 0.5f) * w, h * 0.3f, z + f(-0.4f, 0.4f) * w, f(-0.2f, 0.2f), f(0, 3), f(-0.25f, 0.25f)).ball(w * f(0.4f, 0.7f), h * f(0.6f, 1), w * f(0.4f, 0.7f), 0.2f, 6);
    }

    private void glow(float x, float z, float h, int c) {
        for (int i = 0; i < 4; i++) {
            float gx = x + f(-0.4f, 0.4f), gz = z + f(-0.4f, 0.4f), hh = h * f(0.5f, 1);
            int from = s.n;
            s.bone(0).gloss(0.4f).color(0x4B5AA6, 0x2C3672).at(0, 0, 0).tube(5, 1, gx, 0, gz, 0.04f, gx + 0.05f, hh, gz, 0.03f);
            s.gloss(1.9f).color(c).at(gx + 0.05f, hh + 0.04f, gz).ball(0.11f, 0.11f, 0.11f, 0, 8);
            bend(from, hh * 2);
        }
    }

    private interface Edge { void put(float x, float z, float near); }

    /** Walks around the pool. near is 1 along the sides, less at the far and near ends. */
    private void around(float step, Edge e) {
        for (float z = -9.6f; z < 9.8f; z += step) {
            for (int i = -1; i <= 1; i += 2) e.put(i * (f(6.0f, 6.9f)), z + f(-0.3f, 0.3f), 1);
        }
        for (float x = -5.2f; x < 5.4f; x += step) {
            e.put(x + f(-0.3f, 0.3f), -9.2f - f(0, 0.9f), 0.6f);
            e.put(x + f(-0.3f, 0.3f), 9.4f + f(0, 0.8f), 0.6f);
        }
    }

    private void all() {
        final int[][] stone = {{0xC4A98C, 0x7D6A60}, {0xE8D6C8, 0xA98F8A}, {0x7F8E62, 0x46553F}, {0x6A7484, 0x3A4250}, {0x8C7452, 0x54432F}, {0x9B948A, 0x5E5A58}, {0x5F6CB0, 0x2E3870}, {0xCFE2EE, 0x86AAC4}};
        final int a = stone[shore][0], b = stone[shore][1];
        around(shore == 3 ? 1.7f : 1.05f, new Edge() {
            @Override
            public void put(float x, float z, float near) {
                if (shore == 7 && r.nextFloat() < 0.65f) ice(x, z, f(0.8f, 1.3f), f(0.5f, 1.1f));
                else if (shore == 4 && r.nextFloat() < 0.35f) return;
                else rock(x, z, f(0.55f, 0.95f), a, b);
            }
        });
        // A second, larger row behind the first.
        around(2.3f, new Edge() {
            @Override
            public void put(float x, float z, float near) {
                float k = near == 1 ? 1.22f : 1;
                rock(x * k, near == 1 ? z : z * 1.15f, f(1.1f, 1.7f), mix(a, b, 0.4f), b);
            }
        });
        switch (shore) {
            case 0:
                pebbles(90, 0xE9D9BE, 0xB59B80, 0.06f, 0.16f);
                for (int i = 0; i < 12; i++) kelp(side(i) * f(5.6f, 6.6f), f(-8.5f, 8.5f), f(0.9f, 1.8f), 0x8FC36A, 0x3F8F6A);
                for (int i = 0; i < 6; i++) coral(side(i) * f(5.5f, 6.3f), f(-8, 8), f(0.6f, 0.9f), i % 2 == 0 ? 0xF0785F : 0xF3A64E, i % 3);
                scallop(-5.2f, 0.2f, 0.42f, 0xF3A58F); spiral(5.15f, -0.4f, 0.42f, 0xE9C08E);
                break;
            case 1:
                pebbles(60, 0xFFF7EC, 0xE7C9BC, 0.05f, 0.12f);
                for (int i = 0; i < 26; i++) {
                    float x = side(i) * f(5.05f, 6), z = f(-8.4f, 8.4f);
                    if (i % 2 == 0) scallop(x, z, f(0.3f, 0.62f), new int[]{0xF4A7A0, 0xF7CFA2, 0xC9A7D8, 0xF2E3D0}[i / 2 % 4]);
                    else spiral(x, z, f(0.3f, 0.6f), new int[]{0xE8B48C, 0xD98E8E, 0xEAD3B4}[i / 2 % 3]);
                }
                for (int i = 0; i < 7; i++) coral(side(i) * f(5.7f, 6.4f), f(-8, 8), f(0.6f, 1), i % 2 == 0 ? 0xF7B0B5 : 0xF6D7A0, i % 3);
                break;
            case 2:
                pebbles(50, 0xA9B585, 0x6D7D57, 0.06f, 0.15f);
                for (int i = 0; i < 46; i++) kelp(side(i) * f(5.5f, 7.4f), f(-9.5f, 9.5f), f(1.3f, 3.0f), i % 3 == 0 ? 0xC2C653 : 0x74B05A, 0x2E7350);
                for (int i = 0; i < 12; i++) kelp(f(-5.5f, 5.5f), -8.7f - f(0, 1.2f), f(1.2f, 2.2f), 0x9CBF57, 0x2E7350);
                break;
            case 3:
                pebbles(80, 0x8C97A6, 0x505B6B, 0.07f, 0.2f);
                for (int i = 0; i < 10; i++) columns(side(i) * f(6.5f, 7.1f), -9 + i * 1.8f, 6, 1.9f);
                columns(-3, -10.4f, 9, 1.6f); columns(1, -10.6f, 9, 2); columns(4.2f, -10.3f, 6, 1.4f);
                for (int i = 0; i < 8; i++) coral(side(i) * f(5.5f, 6), f(-8, 8), f(0.5f, 0.8f), i % 2 == 0 ? 0xE2695A : 0xE9A23F, 2 - i % 3);
                break;
            case 4:
                pebbles(40, 0xB08F66, 0x6E5638, 0.06f, 0.15f);
                for (int i = 0; i < 18; i++) {
                    float sd = side(i), z = -9 + i * 1.05f, x = sd * f(5.3f, 5.8f);
                    s.bone(0).gloss(0.1f).color(0x9A7850, 0x5A432C).at(0, 0, 0).tube(8, 1, x, -0.1f, z, 0.11f, x + sd * 0.5f, 0.8f, z + f(-0.3f, 0.3f), 0.15f, x + sd * 1.3f, 1.5f, z + f(-0.6f, 0.6f), 0.2f, x + sd * 2.6f, 1.9f, z + f(-0.8f, 0.8f), 0.3f);
                }
                for (int i = 0; i < 16; i++) {
                    // Fallen leaves.
                    s.bone(0).gloss(0.2f).color(i % 2 == 0 ? 0xD9A441 : 0x9DAF4C).at(side(i) * f(4.7f, 5.6f), 0.05f, f(-8, 8), 0.1f, f(0, 6), 0).ball(0.1f, 0.025f, 0.24f, 0.3f, 7);
                }
                for (int i = 0; i < 10; i++) kelp(side(i) * f(5.5f, 6.4f), f(-8.5f, 8.5f), f(0.7f, 1.3f), 0xB2C06A, 0x5F7A3E);
                break;
            case 5:
                pebbles(60, 0xB6ACA0, 0x6F6A66, 0.06f, 0.15f);
                for (int i = 0; i < 5; i++) {
                    float x = side(i) * f(6, 6.5f), z = -7.5f + i * 3.6f, y = f(0.1f, 0.7f);
                    box(x, 0, z, 1.15f, 0.85f, 0.95f, y, 0x9A6B48);
                    for (int k = 0; k < 3; k++) box(x, 0.12f + k * 0.27f, z, 1.21f, 0.08f, 1.01f, y, 0xC08F62);
                }
                rope(-5.6f, 0.1f, 8, 0.1f, -5.1f, 0.1f, 5, 0.1f, -5.7f, 0.1f, 2.5f, 0.1f, -5.15f, 0.1f, -1, 0.1f, -5.8f, 0.3f, -4, 0.1f);
                rope(5.8f, 0.6f, 4.5f, 0.1f, 5.2f, 0.1f, 2, 0.1f, 5.5f, 0.1f, -2, 0.1f, 5.1f, 0.1f, -5, 0.1f, 6, 0.4f, -8, 0.1f);
                // An old anchor at the far end.
                s.bone(0).gloss(0.3f).color(0xA5653F, 0x5F3B2E).at(0, 0, 0).tube(8, 1, -2.4f, 0.2f, -8.4f, 0.13f, 0.4f, 0.75f, -9.1f, 0.13f).tube(8, 1, -2.9f, 0.2f, -7.7f, 0.05f, -2.75f, 0.2f, -8.3f, 0.13f, -2.5f, 0.25f, -8.75f, 0.13f, -2.1f, 0.2f, -9.4f, 0.05f);
                s.at(0.6f, 0.8f, -9.15f, 1.3f, 0.4f, 0).lathe(12, 1, 0.24f, -0.05f, 0.33f, 0, 0.24f, 0.05f, 0.16f, 0, 0.24f, -0.05f);
                for (int i = 0; i < 8; i++) kelp(side(i) * f(5.6f, 6.6f), f(-8.5f, 8.5f), f(0.8f, 1.5f), 0x7FA06A, 0x3F6A58);
                break;
            case 6:
                pebbles(50, 0x8F9AD8, 0x4A5698, 0.06f, 0.15f);
                for (int i = 0; i < 22; i++) glow(side(i) * f(5.5f, 6.5f), f(-9, 9), f(0.5f, 1.2f), new int[]{0x7DF3E1, 0xB79CFF, 0xFFD58A}[i % 3]);
                for (int i = 0; i < 8; i++) glow(f(-5, 5), -8.7f - f(0, 1), f(0.5f, 1.2f), 0x7DF3E1);
                for (int i = 0; i < 8; i++) coral(side(i) * f(5.7f, 6.3f), f(-8, 8), f(0.6f, 0.9f), i % 2 == 0 ? 0x7E6BE0 : 0x4FA3D9, i % 3);
                break;
            default:
                pebbles(60, 0xF3FAFF, 0xA9C9DC, 0.06f, 0.17f);
                for (int i = 0; i < 9; i++) coral(side(i) * f(5.5f, 6), f(-8, 8), f(0.45f, 0.75f), i % 2 == 0 ? 0xF29BA8 : 0xE8D6F2, i % 3);
                for (int i = 0; i < 6; i++) kelp(side(i) * f(5.6f, 6.4f), f(-8.5f, 8.5f), f(0.6f, 1.1f), 0x9CCFB0, 0x4F9C96);
        }
    }

    private static int side(int i) { return (i & 1) == 0 ? -1 : 1; }
}
