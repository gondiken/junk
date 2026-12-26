package umber.game;

import umber.gfx.Outfit;
import umber.gfx.Paint;
import umber.gfx.Tint;

/** Everything to wear. Ten of each kind: one to start with, then one from each place. Saved by position: never reorder. */
public final class Gear {
    public static final int HAT = 0, TOP = 1, LEGS = 2, SHOES = 3, BAG = 4, ROPE = 5, KINDS = 6, EACH = 10;

    /** Style, main colour, second colour. */
    private static final int[][][] ALL = {
        {{0, 0x9A4420, 0xF2C230}, {1, 0xD8402E, 0xF4DDA8}, {5, 0x2F6FA0, 0xF7E3B0}, {2, 0xE3B65A, 0x9C2E3A}, {4, 0x2F8F5B, 0xF6E7B8}, {3, 0xF07A2C, 0x3A2A50}, {1, 0x6A4BB0, 0xF6D860}, {3, 0xF0C23C, 0x5A2A50}, {6, 0x8A4A2A, 0xF3D27A}, {7, 0xF7C52E, 0x2A4A58}},
        {{0, 0x1F7F86, 0xF4DDA8}, {1, 0xE9DFC8, 0x2F5F9A}, {2, 0xE0902C, 0xFBE9BE}, {1, 0xB93246, 0xF6DDA0}, {2, 0x3B9A5E, 0xF3E9C6}, {0, 0xE85A3C, 0xFFE7A8}, {2, 0x5A49B4, 0xF7D35E}, {4, 0xC7622E, 0xFFE2A0}, {3, 0x2B6F8A, 0xFFF0D0}, {1, 0xF2BE2E, 0x20485A}},
        {{0, 0x7A4E8C, 0}, {0, 0xC08A3E, 0}, {0, 0x2F5D94, 0}, {0, 0x8C2F45, 0}, {0, 0x5E7A34, 0}, {0, 0xE9DEC6, 0}, {0, 0x23246A, 0}, {0, 0x6B5A9A, 0}, {0, 0xB4506A, 0}, {0, 0x24505A, 0}},
        {{0, 0xE8402E, 0x241A28}, {0, 0xF2B32C, 0x3B2230}, {0, 0x35A7A0, 0x1B2740}, {0, 0xF3E6C8, 0x7A2338}, {0, 0x9BCB3C, 0x17352E}, {0, 0x2F7FD0, 0xF6EEDC}, {0, 0xF7D35E, 0x3A2C80}, {0, 0x7A5BD0, 0xF6E2A0}, {0, 0xF59AB0, 0x2A3A66}, {0, 0xFFD23C, 0x123A44}},
        {{0, 0xF2C230, 0}, {0, 0x3F9DA0, 0}, {1, 0xE66A8A, 0}, {2, 0xD79A4A, 0}, {1, 0x6FB246, 0}, {0, 0xE5482F, 0}, {2, 0xB9A4F0, 0}, {1, 0xE07A3A, 0}, {0, 0x7FD0CC, 0}, {2, 0x2F9AA8, 0}},
        {{0, 0xF0E4C8, 0xD8452E}, {0, 0xE98A2C, 0x3A2030}, {0, 0x3FA6B4, 0xF7EED8}, {0, 0xE23F50, 0xF8E0A0}, {0, 0xB5D24A, 0x1E5A48}, {0, 0x2B5DB8, 0xFFF3D8}, {0, 0xF7D35E, 0x7A58D8}, {0, 0xC05A30, 0xFFE3A6}, {0, 0xE66A94, 0xFFF6E6}, {0, 0x38B4C0, 0xFFF3C0}},
    };

    private Gear() { }

    public static void dress(Outfit o, int[] worn) {
        int[] h = ALL[HAT][worn[HAT]], t = ALL[TOP][worn[TOP]], s = ALL[SHOES][worn[SHOES]], b = ALL[BAG][worn[BAG]], r = ALL[ROPE][worn[ROPE]];
        o.head = h[0];
        o.hat = h[1];
        o.hatBand = h[2];
        o.hair = 0x9A4420;
        o.pattern = t[0];
        o.top = t[1];
        o.topMark = t[2];
        o.legs = ALL[LEGS][worn[LEGS]][1];
        o.shoes = s[1];
        o.sole = s[2];
        o.bagShape = b[0];
        o.bag = b[1];
        o.rope = r[1];
        o.ropeMark = r[2];
    }

    /** The last ones are only a little better than those before, or the climbs would get easy. */
    private static float better(int item) { return Math.min(6, item) + 0.25f * Math.max(0, item - 6); }

    /** Later shoes stand better, later chalk holds better. */
    public static float feet(int[] worn) { return better(worn[SHOES]) * 0.03f; }
    public static float hands(int[] worn) { return better(worn[BAG]) * 0.025f; }

    private static int c(int colour, float grey) { return Tint.mix(colour, 0xCFC0A6, grey); }

    /** One thing, painted about size across. Grey, 0 to 1, for what is not won yet. */
    public static void show(Paint p, int kind, int item, float x, float y, float size, float grey) {
        int[] g = ALL[kind][item];
        int[] a = Tint.paint(g[1]), b = Tint.paint(g[2] == 0 ? 0xF4DDA8 : g[2]);
        for (int i = 0; i < 5; i++) {
            a[i] = c(a[i], grey);
            b[i] = c(b[i], grey);
        }
        float s = size;
        p.stroke(Paint.SOFT, x + 0.05f * s, y - 0.10f * s, 0, 1.5f * s, 1.2f * s, 0x1A0C20, 0x1A0C20, 0.45f - 0.25f * grey, 0);
        switch (kind) {
            case HAT:
                if (g[0] == 0) {
                    // Hair ribbon: a bow.
                    p.stroke(Paint.KNIFE + 1, x - 0.22f * s, y + 0.05f * s, 2.7f, 0.5f * s, 0.30f * s, b[2], b[1], 1, 0.6f);
                    p.stroke(Paint.KNIFE + 2, x + 0.22f * s, y + 0.05f * s, 0.45f, 0.5f * s, 0.30f * s, b[3], b[2], 1, 0.6f);
                    p.stroke(Paint.KNIFE + 3, x - 0.12f * s, y - 0.25f * s, -2f, 0.45f * s, 0.16f * s, b[2], b[1], 1, 0.6f);
                    p.stroke(Paint.KNIFE + 4, x + 0.14f * s, y - 0.25f * s, -1.1f, 0.45f * s, 0.16f * s, b[2], b[3], 1, 0.6f);
                    p.stroke(Paint.DAB, x, y + 0.02f * s, 1.5f, 0.24f * s, 0.2f * s, b[4], b[3], 1, 0.7f);
                    break;
                }
                p.stroke(Paint.DAB + 1, x, y + 0.04f * s, 0, (g[0] == 2 ? 0.62f : 0.80f) * s, 0.66f * s, a[1], a[0], 1, 0.5f);
                p.stroke(Paint.KNIFE + 2, x - 0.14f * s, y + 0.08f * s, 1.25f, 0.55f * s, 0.30f * s, a[3], a[2], 1, 0.6f);
                p.stroke(Paint.KNIFE + 5, x + 0.10f * s, y + 0.08f * s, 1.75f, 0.55f * s, 0.30f * s, a[2], a[1], 1, 0.6f);
                if (g[0] == 1) {
                    p.stroke(Paint.RIDGED + 2, x, y - 0.24f * s, 0, 0.86f * s, 0.22f * s, b[2], b[3], 1, 0.7f);
                    p.stroke(Paint.DAB + 4, x, y + 0.40f * s, 0, 0.28f * s, 0.24f * s, b[3], b[4], 1, 0.7f);
                } else if (g[0] == 2) {
                    p.stroke(Paint.DAB + 3, x, y - 0.18f * s, 0, 1.25f * s, 0.34f * s, a[2], a[3], 1, 0.6f);
                    p.stroke(Paint.KNIFE + 6, x, y + 0.08f * s, 0, 0.56f * s, 0.36f * s, a[3], a[2], 1, 0.6f);
                    p.stroke(Paint.RIDGED + 1, x, y - 0.07f * s, 0, 0.62f * s, 0.13f * s, b[2], b[1], 1, 0.7f);
                } else if (g[0] == 3) {
                    for (int i = -1; i < 2; i++) p.stroke(Paint.EDGE + 1, x + i * 0.17f * s, y + 0.14f * s, 1.57f - i * 0.3f, 0.36f * s, 0.09f * s, a[0], a[1], 1, 0.4f);
                    p.stroke(Paint.RIDGED + 3, x, y - 0.24f * s, 0, 0.84f * s, 0.13f * s, b[2], b[3], 1, 0.7f);
                } else if (g[0] == 4) {
                    p.stroke(Paint.KNIFE + 1, x + 0.30f * s, y - 0.26f * s, -0.9f, 0.46f * s, 0.18f * s, a[2], a[3], 1, 0.6f);
                    p.stroke(Paint.KNIFE + 4, x + 0.20f * s, y - 0.32f * s, -1.4f, 0.42f * s, 0.16f * s, a[1], a[2], 1, 0.6f);
                    for (int i = 0; i < 4; i++) p.stroke(Paint.DAB + i, x + (i % 2 == 0 ? -0.18f : 0.12f) * s, y + (i < 2 ? 0.16f : -0.04f) * s, 0, 0.09f * s, 0.08f * s, b[3], b[4], 1, 0.7f);
                } else if (g[0] == 6) {
                    p.stroke(Paint.KNIFE + 3, x - 0.36f * s, y - 0.26f * s, 1.45f, 0.44f * s, 0.18f * s, a[2], a[1], 1, 0.6f);
                    p.stroke(Paint.KNIFE + 4, x + 0.36f * s, y - 0.26f * s, 1.69f, 0.44f * s, 0.18f * s, a[1], a[0], 1, 0.6f);
                    p.stroke(Paint.RIDGED + 1, x, y + 0.02f * s, 0, 0.86f * s, 0.12f * s, a[0], a[1], 1, 0.6f);
                    for (int i = -1; i < 2; i += 2) {
                        p.stroke(Paint.DAB + 2, x + i * 0.19f * s, y + 0.02f * s, 0, 0.36f * s, 0.32f * s, b[1], b[2], 1, 0.8f);
                        p.stroke(Paint.DAB + 4, x + i * 0.19f * s, y + 0.03f * s, 0, 0.21f * s, 0.19f * s, c(0x24506A, grey), c(0xBFEDF4, grey), 1, 0.9f);
                    }
                } else if (g[0] == 7) {
                    p.stroke(Paint.DAB + 3, x, y - 0.20f * s, -0.06f, 1.22f * s, 0.40f * s, a[1], a[2], 1, 0.6f);
                    p.stroke(Paint.KNIFE + 6, x - 0.02f * s, y + 0.12f * s, 0, 0.62f * s, 0.46f * s, a[3], a[2], 1, 0.6f);
                    p.stroke(Paint.KNIFE + 2, x - 0.05f * s, y - 0.21f * s, -0.06f, 1.02f * s, 0.18f * s, a[3], a[4], 1, 0.7f);
                    p.stroke(Paint.EDGE + 1, x, y - 0.06f * s, 0, 0.66f * s, 0.10f * s, b[1], b[2], 1, 0.6f);
                } else p.stroke(Paint.RIDGED + 1, x + 0.30f * s, y - 0.17f * s, -0.12f, 0.70f * s, 0.18f * s, a[3], a[4], 1, 0.7f);
                break;
            case TOP:
                p.stroke(Paint.KNIFE + 1, x - 0.36f * s, y + 0.12f * s, -2.2f, 0.55f * s, 0.26f * s, a[3], a[2], 1, 0.6f);
                p.stroke(Paint.KNIFE + 2, x + 0.36f * s, y + 0.12f * s, -0.95f, 0.55f * s, 0.26f * s, a[1], a[2], 1, 0.6f);
                p.stroke(Paint.KNIFE + 3, x - 0.10f * s, y - 0.04f * s, 1.57f, 0.86f * s, 0.36f * s, a[3], a[2], 1, 0.6f);
                p.stroke(Paint.KNIFE + 4, x + 0.13f * s, y - 0.04f * s, 1.57f, 0.86f * s, 0.32f * s, a[2], a[1], 1, 0.6f);
                if (g[0] == 1) for (int i = 0; i < 4; i++) p.stroke(Paint.RIDGED + i, x, y + (0.20f - 0.18f * i) * s, 0, 0.56f * s, 0.075f * s, b[2], b[3], 1, 0.7f);
                if (g[0] == 3) p.stroke(Paint.KNIFE + 5, x, y - 0.02f * s, 2.25f, 0.92f * s, 0.20f * s, b[2], b[3], 1, 0.7f);
                if (g[0] == 4) for (int i = 0; i < 7; i++) p.stroke(Paint.DAB + i % 6, x + (i % 2 == 0 ? -0.14f : 0.13f) * s, y + (0.26f - 0.11f * i) * s, 0, 0.14f * s, 0.12f * s, b[2], b[3], 1, 0.7f);
                if (g[0] == 2) p.stroke(Paint.KNIFE + 5, x, y + 0.24f * s, 0, 0.62f * s, 0.24f * s, b[3], b[2], 1, 0.7f);
                break;
            case LEGS:
                p.stroke(Paint.KNIFE + 1, x - 0.15f * s, y - 0.06f * s, 1.45f, 0.95f * s, 0.27f * s, a[3], a[2], 1, 0.6f);
                p.stroke(Paint.KNIFE + 6, x + 0.17f * s, y - 0.06f * s, 1.69f, 0.95f * s, 0.27f * s, a[2], a[1], 1, 0.6f);
                p.stroke(Paint.KNIFE + 3, x, y + 0.34f * s, 0, 0.52f * s, 0.26f * s, a[2], a[3], 1, 0.6f);
                p.stroke(Paint.EDGE, x, y + 0.45f * s, 0, 0.50f * s, 0.08f * s, a[0], a[1], 1, 0.6f);
                break;
            case SHOES:
                for (int i = 0; i < 2; i++) {
                    float ox = x + (i * 0.34f - 0.20f) * s, oy = y + (i * -0.16f + 0.10f) * s;
                    p.stroke(Paint.EDGE + 1, ox + 0.05f * s, oy - 0.17f * s, 0.05f, 0.80f * s, 0.17f * s, b[1], b[2], 1, 0.6f);
                    p.stroke(Paint.KNIFE + 2 + i, ox + 0.08f * s, oy - 0.04f * s, -0.22f, 0.62f * s, 0.24f * s, a[2], a[3], 1, 0.6f);
                    p.stroke(Paint.KNIFE + 5, ox - 0.18f * s, oy + 0.06f * s, 1.45f, 0.40f * s, 0.24f * s, a[3], a[2], 1, 0.6f);
                    p.stroke(Paint.EDGE + 2, ox + 0.06f * s, oy + 0.05f * s, -0.5f, 0.26f * s, 0.06f * s, b[3], b[4], 1, 0.7f);
                }
                break;
            case BAG: {
                float t = g[0] == 1 ? 1.2f : 1;
                p.stroke(Paint.KNIFE + 2, x - 0.02f * s, y - 0.10f * s, 1.57f, 0.76f * s * t, 0.62f * s, a[2], a[1], 1, 0.6f);
                p.stroke(Paint.KNIFE + 4, x - 0.13f * s, y - 0.10f * s, 1.57f, 0.70f * s * t, 0.26f * s, a[3], a[4], 1, 0.6f);
                if (g[0] == 2) for (int i = 0; i < 3; i++) p.stroke(Paint.EDGE + i, x, y + (-0.32f + 0.18f * i) * s, 0.06f, 0.60f * s, 0.07f * s, a[0], a[1], 1, 0.5f);
                p.stroke(Paint.DAB + 1, x, y + 0.26f * s * t, 0, 0.68f * s, 0.26f * s, a[1], a[0], 1, 0.6f);
                p.stroke(Paint.DAB + 3, x, y + 0.29f * s * t, 0, 0.52f * s, 0.18f * s, c(0xF7EFE0, grey), c(0xDCCFC0, grey), 1, 0.8f);
                break;
            }
            default: {
                float[] q = new float[2 * 19];
                for (int k = 0; k < 4; k++) {
                    for (int i = 0; i < 19; i++) {
                        float t = i / 18f * 6.283f + k * 1.7f, r = (0.40f - 0.055f * k) * s;
                        q[2 * i] = x + r * 0.92f * (float) Math.cos(t) + 0.02f * k * s;
                        q[2 * i + 1] = y + r * (float) Math.sin(t);
                    }
                    p.ribbon(q, 19, 0.085f * s, 0.085f * s, k % 2 == 0 ? a[2] : a[3], b[2], 1, 0.8f);
                }
                p.stroke(Paint.KNIFE + 2, x + 0.02f * s, y + 0.32f * s, 1.5f, 0.34f * s, 0.17f * s, b[2], b[3], 1, 0.7f);
            }
        }
    }
}
