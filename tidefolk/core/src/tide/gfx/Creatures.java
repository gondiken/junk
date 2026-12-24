package tide.gfx;

import static tide.sim.Kind.*;

/** The look and movement of every creature. Models face +z and stand on y = 0. */
public final class Creatures {
    private Creatures() {}

    /** Two looks each: main colour, second colour, underside. */
    public static final int[][][] COAT = {
        {{0xF0703F, 0xFFA15C, 0xFFD9B0}, {0x4F7FC9, 0x86B4EA, 0xE6EFF8}},   // crab
        {{0x9CC3DE, 0x4D86B8, 0xF3F8FA}, {0xF2C14E, 0xE08A3C, 0xFFF4D6}},   // minnow
        {{0xF58A7B, 0xD9544F, 0xFFD5C4}, {0x7FC79A, 0x3F8F6B, 0xE4F5DE}},   // shrimp
        {{0x5B3F86, 0x8E68BF, 0x3B2A5C}, {0xC2476A, 0xF08BA0, 0x7C2A48}},   // urchin
        {{0xE98F4E, 0xC9A27A, 0xFFE3BF}, {0xD9647A, 0x7FB8B0, 0xFFE0E0}},   // hermit
        {{0xB9A7F0, 0xF3C6E8, 0xEDE6FF}, {0x7FD6D0, 0xFFE9A8, 0xE2FBF6}},   // jelly
        {{0xF3CF55, 0xB98A2E, 0xFFFBEA}, {0x7CC4C0, 0x35807F, 0xF4FFFB}},   // puffer
        {{0xE9EDF0, 0x3A4652, 0xFFFFFF}, {0xF6B65A, 0x7A3B2E, 0xFFF2D8}},   // archer
        {{0xC98A5A, 0x7F4B35, 0xF2D3B0}, {0x8FA6C9, 0x4B5F8C, 0xE8EAF2}},   // whelk
        {{0x3F78D6, 0xF7D548, 0xA9CBF5}, {0x2F9E83, 0xF58FB0, 0xBCEBD8}},   // eel
        {{0xE8636B, 0xFFC2A0, 0xF9A79A}, {0x6F7FE0, 0xD7DBFF, 0xA9B2F2}},   // starfish
        {{0xD9598C, 0xF7A8C4, 0xFFD6DF}, {0x6B58B0, 0xB5A2EA, 0xE2DBFA}},   // octopus
        {{0x33A07A, 0xF0573D, 0x8ED8A8}, {0x7A4FC0, 0x35C6C9, 0xC5A8F0}},   // mantis
        {{0x4A92C9, 0xBFE6F7, 0xEAF6FB}, {0xE8795A, 0xFFE0B0, 0xFFF3E6}},   // flyer
        {{0x5C9E5F, 0x7D6A3E, 0xE7E2A8}, {0x4C8C9E, 0x38597F, 0xDDEBD8}},   // turtle
        {{0xB4754E, 0xF1D2A6, 0xF6E6CF}, {0x8C5FA8, 0xE9B9E6, 0xF3E2F7}},   // cuttle
        {{0x3E63D8, 0xFFB53D, 0x9FB6F8}, {0xF27FA5, 0xFFF3C4, 0xFFD0DE}},   // slug
        {{0xF2A93B, 0xFDE08A, 0xFFF0C2}, {0x5FBF9F, 0xD5F2B8, 0xE8FBEF}},   // seahorse
        {{0x9A7654, 0xC8A37B, 0x6B4E38}, {0xB9B2A6, 0xE4DED2, 0x857D72}},   // driftwood
        {{0x4F9A52, 0x9CCB5B, 0x2F6B45}, {0xA8583F, 0xE59B54, 0x6E3530}},   // kelp
        {{0xF08FB8, 0xFFE3EE, 0xB25A86}, {0x79C9B4, 0xF4FFE0, 0x3F8A7C}},   // anemone
    };

    /** How large each creature is shown, and how high it swims. */
    public static final float[] SIZE = {0.95f, 0.9f, 0.95f, 1.0f, 0.95f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 0.95f, 1.12f, 1.0f, 0.95f, 1.0f, 1.0f, 1.0f, 1.0f};
    public static final float[] HOVER = {0, 0.42f, 0.05f, 0, 0, 0.55f, 0.5f, 0.55f, 0, 0.2f, 0, 0, 0, 0.5f, 0.12f, 0.45f, 0, 0.25f, 0, 0, 0};

    public static Sculpt build(int k, int coat) {
        Sculpt s = new Sculpt();
        int[] c = COAT[k][coat];
        int a = c[0], b = c[1], u = c[2];
        switch (k) {
            case CRAB: {
                s.bone(1).color(a, u).at(0, 0.36f, 0).ball(0.56f, 0.27f, 0.4f, 0, 20);
                s.color(b, a).at(0, 0.43f, -0.02f).ball(0.44f, 0.24f, 0.31f, 0, 16);
                s.crew(true).color(0xFFFFFF).at(0, 0.6f, -0.12f).ball(0.17f, 0.09f, 0.12f, 0, 10).at(0.24f, 0.57f, -0.08f).ball(0.075f, 0.06f, 0.07f, 0, 8).at(-0.24f, 0.57f, -0.08f).ball(0.075f, 0.06f, 0.07f, 0, 8).crew(false);
                for (int i = -1; i <= 1; i += 2) s.color(a).at(0, 0, 0).tube(7, 1, i * 0.15f, 0.5f, 0.3f, 0.045f, i * 0.17f, 0.74f, 0.36f, 0.04f);
                s.eyes(0.17f, 0.8f, 0.36f, 0.125f, 0.05f, -0.1f);
                s.gloss(0.2f).color(0x9C3F2C).at(0, 0, 0).tube(6, 1, -0.11f, 0.4f, 0.365f, 0.014f, -0.05f, 0.355f, 0.395f, 0.018f, 0.05f, 0.355f, 0.395f, 0.018f, 0.11f, 0.4f, 0.365f, 0.014f).gloss(0.35f);
                for (int side = 0; side < 2; side++) {
                    s.mirror(side == 1);
                    for (int i = 0; i < 3; i++) {
                        float z = 0.12f - i * 0.2f;
                        s.bone(4 + side * 3 + i).color(a, u).at(0, 0, 0).tube(7, 1, 0.42f, 0.34f, z, 0.075f, 0.68f, 0.42f, z - 0.03f - i * 0.05f, 0.062f, 0.82f, 0.02f, z - 0.05f - i * 0.08f, 0.028f);
                    }
                    s.bone(2 + side).color(a, u).at(0, 0, 0).tube(8, 1, 0.42f, 0.38f, 0.2f, 0.09f, 0.66f, 0.5f, 0.36f, 0.09f);
                    s.at(0.68f, 0.6f, 0.46f, 0, -0.35f, 0).ball(0.2f, 0.22f, 0.25f, 0, 14);
                    s.color(b, a).at(0.62f, 0.68f, 0.66f, -0.5f, -0.5f, 0).ball(0.075f, 0.09f, 0.22f, 0.5f, 10);
                    s.color(b, a).at(0.6f, 0.5f, 0.66f, 0.2f, -0.6f, 0).ball(0.065f, 0.065f, 0.18f, 0.5f, 10);
                }
                s.mirror(false);
                break;
            }
            case MINNOW: {
                s.detail = 0.62f;
                s.bone(1).color(b, u).gloss(0.6f).at(0, 0, 0, 0, (float) Math.PI, 0).ball(0.1f, 0.14f, 0.27f, 0.55f, 14);
                s.crew(true).color(0xFFFFFF).at(0, 0.05f, 0).ball(0.092f, 0.055f, 0.2f, 0, 10).crew(false);
                s.color(a).at(0, 0, 0).fin(0.015f, 0.05f, 0.11f, -0.08f, 0.24f, -0.12f, 0.08f);
                s.bone(2).color(b).at(0, 0, 0).fin(0.02f, -0.2f, 0, -0.42f, 0.16f, -0.36f, 0, -0.42f, -0.16f);
                s.bone(1).eyes(0.07f, 0.035f, 0.17f, 0.05f, 0.9f, -0.1f);
                break;
            }
            case SHRIMP: {
                s.detail = 0.75f;
                for (int i = 0; i < 4; i++) {
                    s.bone(i == 0 ? 1 : i < 3 ? 2 : 3).color(i % 2 == 0 ? a : b, u).at(0, 0.3f - i * i * 0.02f + i * 0.015f, 0.08f - i * 0.15f, i * 0.15f, 0, 0).ball(0.16f - i * 0.02f, 0.17f - i * 0.022f, 0.15f, 0, 14);
                }
                s.crew(true).color(0xFFFFFF).at(0, 0.41f, -0.05f).ball(0.1f, 0.075f, 0.11f, 0, 10).crew(false);
                s.bone(3).color(b).at(0.07f, 0.16f, -0.48f, 0.25f, 0.4f, 0).ball(0.07f, 0.02f, 0.13f, 0, 8).at(-0.07f, 0.16f, -0.48f, 0.25f, -0.4f, 0).ball(0.07f, 0.02f, 0.13f, 0, 8);
                s.bone(1).color(a, u).at(0, 0.32f, 0.2f).ball(0.13f, 0.13f, 0.13f, 0, 12);
                s.eyes(0.095f, 0.43f, 0.26f, 0.068f, 0.25f, -0.1f);
                for (int i = -1; i <= 1; i += 2) {
                    s.color(b).at(0, 0, 0).tube(5, 1, i * 0.05f, 0.4f, 0.3f, 0.016f, i * 0.2f, 0.62f, 0.3f, 0.012f, i * 0.34f, 0.6f, 0.02f, 0.006f);
                    s.bone(6).at(0, 0, 0).tube(5, 1, i * 0.08f, 0.22f, 0.05f, 0.03f, i * 0.2f, 0.12f, 0.08f, 0.024f, i * 0.22f, 0, 0.12f, 0.014f);
                    s.tube(5, 1, i * 0.08f, 0.22f, -0.14f, 0.03f, i * 0.19f, 0.12f, -0.14f, 0.024f, i * 0.2f, 0, -0.1f, 0.014f).bone(1);
                }
                s.bone(4).color(b, a).at(0, 0, 0).tube(6, 1, -0.1f, 0.26f, 0.2f, 0.04f, -0.2f, 0.27f, 0.34f, 0.04f).at(-0.21f, 0.28f, 0.42f).ball(0.06f, 0.06f, 0.1f, 0, 8);
                s.bone(5).at(0, 0, 0).tube(6, 1, 0.1f, 0.26f, 0.2f, 0.05f, 0.22f, 0.3f, 0.36f, 0.055f);
                s.color(a, u).at(0.23f, 0.33f, 0.52f).ball(0.12f, 0.12f, 0.17f, 0, 12).color(b).at(0.21f, 0.42f, 0.68f, -0.35f, 0, 0).ball(0.05f, 0.05f, 0.13f, 0.4f, 8);
                break;
            }
            case URCHIN: {
                s.bone(1).color(a, u).at(0, 0.42f, 0).ball(0.4f, 0.37f, 0.4f, 0, 18);
                java.util.Random r = new java.util.Random(4);
                int count = 58;
                for (int i = 0; i < count; i++) {
                    double y = 1 - 1.72 * (i + 0.5) / count, h = Math.sqrt(1 - y * y), t = i * 2.39996;
                    float x = (float) (Math.cos(t) * h), z = (float) (Math.sin(t) * h), l = 0.62f + 0.12f * r.nextFloat();
                    if (z > 0.62f && y > -0.25 && y < 0.6) continue;
                    if (i % 5 == 1) s.crew(true); else s.crew(false);
                    s.color(i % 5 == 1 ? 0xFFFFFF : b, a).at(0, 0, 0).tube(5, 1, x * 0.34f, 0.42f + (float) y * 0.32f, z * 0.34f, 0.042f, x * l, 0.42f + (float) y * l, z * l, 0.006f);
                }
                s.crew(false).eyes(0.15f, 0.47f, 0.33f, 0.115f, 0.2f, -0.05f);
                s.gloss(0.2f).color(0x2B1C44).at(0, 0.32f, 0.385f).ball(0.05f, 0.03f, 0.025f, 0, 8);
                break;
            }
            case HERMIT: {
                s.detail = 0.85f;
                // The shell is its own bone, so it can fall away.
                s.bone(2).color(b, 0x8B6A50).gloss(0.5f).at(0, 0.36f, -0.14f, -0.35f, 0, 0).ball(0.3f, 0.29f, 0.3f, 0, 16);
                s.at(0.04f, 0.56f, -0.3f).ball(0.2f, 0.18f, 0.2f, 0, 12).at(0.08f, 0.69f, -0.42f).ball(0.125f, 0.115f, 0.125f, 0, 10).at(0.11f, 0.78f, -0.5f).ball(0.07f, 0.08f, 0.07f, 0, 8);
                s.crew(true).color(0xFFFFFF).at(0, 0, 0).tube(6, 1, -0.28f, 0.36f, -0.05f, 0.03f, -0.13f, 0.62f, -0.02f, 0.04f, 0.13f, 0.62f, -0.02f, 0.04f, 0.28f, 0.36f, -0.05f, 0.03f).crew(false).gloss(0.35f);
                s.bone(1).color(a, u).at(0, 0.24f, 0.12f).ball(0.19f, 0.16f, 0.2f, 0, 14).at(0, 0.22f, -0.12f).ball(0.15f, 0.13f, 0.2f, 0, 10);
                for (int i = -1; i <= 1; i += 2) s.at(0, 0, 0).tube(6, 1, i * 0.07f, 0.34f, 0.22f, 0.024f, i * 0.09f, 0.52f, 0.28f, 0.022f);
                s.eyes(0.09f, 0.56f, 0.29f, 0.076f, 0.1f, -0.1f);
                for (int side = 0; side < 2; side++) {
                    s.mirror(side == 1);
                    s.bone(3 + side).color(a, u).at(0, 0, 0).tube(6, 1, 0.13f, 0.22f, 0.22f, 0.05f, 0.24f, 0.24f, 0.34f, 0.05f).at(0.23f, 0.27f, 0.44f).ball(side == 0 ? 0.12f : 0.08f, side == 0 ? 0.11f : 0.08f, side == 0 ? 0.15f : 0.12f, 0, 10);
                    s.bone(5 + side);
                    for (int i = 0; i < 2; i++) s.at(0, 0, 0).tube(5, 1, 0.13f, 0.2f, 0.1f - i * 0.16f, 0.04f, 0.32f, 0.22f, 0.12f - i * 0.18f, 0.034f, 0.4f, 0, 0.14f - i * 0.22f, 0.015f);
                }
                s.mirror(false);
                break;
            }
            case JELLY: {
                s.bone(1).color(a, b).gloss(0.8f).at(0, 0.62f, 0).lathe(20, 1, 0.3f, 0, 0.43f, -0.03f, 0.47f, 0.06f, 0.43f, 0.2f, 0.31f, 0.33f, 0.15f, 0.4f, 0.001f, 0.42f);
                s.color(b, u).at(0, 0.62f, 0).lathe(20, 1, 0.001f, 0.06f, 0.3f, 0, 0.43f, -0.03f);
                s.crew(true).color(0xFFFFFF);
                for (int i = 0; i < 4; i++) {
                    double t = i * Math.PI / 2 + 0.78;
                    s.at((float) Math.cos(t) * 0.17f, 0.97f, (float) Math.sin(t) * 0.17f).ball(0.085f, 0.045f, 0.085f, 0, 8);
                }
                s.crew(false).eyes(0.14f, 0.7f, 0.39f, 0.09f, 0.3f, -0.1f);
                s.color(0x8E5F95).gloss(0.2f).at(0, 0.62f, 0.455f).ball(0.035f, 0.02f, 0.02f, 0, 6).gloss(0.6f);
                for (int i = 0; i < 6; i++) {
                    double t = i * Math.PI / 3;
                    float x = (float) Math.cos(t), z = (float) Math.sin(t);
                    s.bone(2 + i).color(i % 2 == 0 ? b : a, u).at(0, 0, 0).tube(6, 0.6f, x * 0.3f, 0.62f, z * 0.3f, 0.05f, x * 0.36f, 0.4f, z * 0.36f, 0.045f, x * 0.27f, 0.2f, z * 0.27f, 0.035f, x * 0.33f, -0.02f, z * 0.33f, 0.012f);
                }
                s.bone(8).color(u, b).at(0, 0, 0).tube(7, 1, 0, 0.62f, 0, 0.12f, 0.05f, 0.42f, 0, 0.1f, -0.04f, 0.2f, 0, 0.05f);
                break;
            }
            case PUFFER: {
                s.bone(1).color(a, u).at(0, 0, 0).ball(0.35f, 0.33f, 0.4f, 0, 20);
                java.util.Random r = new java.util.Random(8);
                for (int i = 0; i < 11; i++) {
                    double t = i * 2.4, h = 0.25 + 0.65 * r.nextFloat();
                    float x = (float) (Math.cos(t) * Math.sqrt(1 - h * h)), z = (float) (Math.sin(t) * Math.sqrt(1 - h * h));
                    if (z > 0.6f) continue;
                    s.color(b).at(x * 0.32f, (float) h * 0.305f, z * 0.37f).ball(0.05f, 0.04f, 0.05f, 0, 7);
                }
                s.bone(3);
                for (int i = 0; i < 44; i++) {
                    double y = 1 - 2 * (i + 0.5) / 44, h = Math.sqrt(1 - y * y), t = i * 2.39996;
                    float x = (float) (Math.cos(t) * h), z = (float) (Math.sin(t) * h);
                    if (z > 0.6f) continue;
                    s.color(u, b).at(0, 0, 0).tube(5, 1, x * 0.3f, (float) y * 0.29f, z * 0.35f, 0.028f, x * 0.44f, (float) y * 0.42f, z * 0.49f, 0.004f);
                }
                s.bone(1).crew(true).color(0xFFFFFF).at(0, 0, 0).fin(0.05f, 0.05f, 0.31f, -0.1f, 0.5f, -0.28f, 0.42f, -0.24f, 0.24f).crew(false);
                s.bone(2).color(b, a).at(0, 0, 0).fin(0.05f, -0.34f, 0.07f, -0.62f, 0.2f, -0.56f, 0, -0.62f, -0.2f, -0.34f, -0.07f);
                s.bone(4).color(b, a).at(0.33f, -0.02f, 0.02f, 0, -0.9f, 0).fin(0.03f, 0, 0.08f, -0.22f, 0.13f, -0.24f, -0.1f, 0, -0.08f);
                s.bone(5).at(-0.33f, -0.02f, 0.02f, 0, 0.9f, 0).fin(0.03f, 0, 0.08f, -0.22f, 0.13f, -0.24f, -0.1f, 0, -0.08f);
                s.bone(1).eyes(0.19f, 0.1f, 0.3f, 0.115f, 0.45f, -0.1f);
                s.color(0xE98C7A).gloss(0.3f).at(0, -0.06f, 0.4f).ball(0.075f, 0.05f, 0.05f, 0, 10).color(0x7A3B34).at(0, -0.06f, 0.435f).ball(0.045f, 0.02f, 0.03f, 0, 8);
                break;
            }
            case ARCHER: {
                s.bone(1).color(a, u).gloss(0.6f).at(0, 0, 0, 0, (float) Math.PI, 0).ball(0.17f, 0.3f, 0.44f, 0.45f, 20);
                s.at(0, 0.05f, 0.4f, -0.35f, 0, 0).ball(0.09f, 0.1f, 0.2f, 0.4f, 12);
                for (int i = 0; i < 3; i++) s.color(b, a).at(0, 0.14f - i * 0.035f, 0.14f - i * 0.2f).ball(0.165f - i * 0.026f, 0.15f - i * 0.02f, 0.05f, 0, 12);
                s.crew(true).color(0xFFFFFF).at(0, 0, 0).fin(0.03f, 0.02f, 0.27f, -0.2f, 0.52f, -0.38f, 0.4f, -0.36f, 0.14f).fin(0.03f, -0.02f, -0.27f, -0.22f, -0.44f, -0.36f, -0.3f, -0.34f, -0.12f).crew(false);
                s.bone(2).color(b).at(0, 0, 0).fin(0.025f, -0.4f, 0.03f, -0.68f, 0.22f, -0.6f, 0, -0.68f, -0.2f, -0.4f, -0.03f);
                s.bone(3).color(a, b).at(0.15f, -0.05f, 0.05f, 0, -0.7f, 0).fin(0.02f, 0, 0.05f, -0.2f, 0.06f, -0.2f, -0.1f, 0, -0.05f);
                s.bone(4).at(-0.15f, -0.05f, 0.05f, 0, 0.7f, 0).fin(0.02f, 0, 0.05f, -0.2f, 0.06f, -0.2f, -0.1f, 0, -0.05f);
                s.bone(1).eyes(0.115f, 0.1f, 0.3f, 0.095f, 0.75f, -0.15f);
                break;
            }
            case WHELK: {
                s.bone(1).color(u, a).at(0, 0.11f, 0.05f).ball(0.27f, 0.12f, 0.46f, 0, 16);
                s.bone(2).gloss(0.55f);
                float[][] w = {{0, 0.36f, -0.02f, 0.33f}, {0.02f, 0.62f, -0.12f, 0.25f}, {0.03f, 0.82f, -0.2f, 0.175f}, {0.035f, 0.97f, -0.26f, 0.11f}, {0.04f, 1.08f, -0.3f, 0.06f}};
                for (int i = 0; i < w.length; i++) {
                    s.color(a, u).at(w[i][0], w[i][1], w[i][2], -0.35f, 0, 0).ball(w[i][3], w[i][3] * 0.82f, w[i][3], 0, 16);
                    if (i == 1) s.crew(true).color(0xFFFFFF); else s.color(b);
                    if (i < 4) s.at(w[i][0], w[i][1] - w[i][3] * 0.38f, w[i][2] + 0.02f, -0.35f, 0, 0).ball(w[i][3] * 1.04f, w[i][3] * 0.16f, w[i][3] * 1.04f, 0, 16);
                    s.crew(false);
                }
                s.bone(3).gloss(0.4f).color(u, a).at(0, 0.24f, 0.36f).ball(0.16f, 0.14f, 0.16f, 0, 14);
                for (int i = -1; i <= 1; i += 2) s.at(0, 0, 0).tube(6, 1, i * 0.07f, 0.32f, 0.4f, 0.03f, i * 0.12f, 0.52f, 0.45f, 0.024f);
                s.eyes(0.125f, 0.56f, 0.46f, 0.082f, 0.1f, -0.05f);
                break;
            }
            case EEL: {
                for (int i = 0; i < 6; i++) {
                    float z = 0.36f - i * 0.2f, rr = i == 0 ? 0.17f : 0.165f - i * 0.018f;
                    s.bone(1 + i).color(a, u).gloss(0.65f).at(0, 0, z).ball(rr, rr * 1.12f, 0.17f, 0, 14);
                    if (i < 5) s.color(b).at(0, 0, 0).fin(0.02f, z + 0.1f, rr * 0.95f, z, rr * 1.12f + 0.12f, z - 0.12f, rr * 1.05f + 0.1f, z - 0.12f, rr * 0.8f);
                    if (i == 1 || i == 3) s.crew(true).color(0xFFFFFF).at(0, 0.02f, z - 0.08f).ball(rr * 1.06f, rr * 1.12f, 0.045f, 0, 14).crew(false);
                }
                s.bone(6).color(b).at(0, 0, 0).fin(0.02f, -0.68f, 0.05f, -0.92f, 0.13f, -0.86f, -0.08f, -0.68f, -0.05f);
                s.bone(1).color(a, u).at(0, 0.0f, 0.5f).ball(0.12f, 0.1f, 0.13f, 0, 12);
                s.color(b).at(0, -0.045f, 0.55f).ball(0.105f, 0.03f, 0.09f, 0, 10);
                s.eyes(0.11f, 0.1f, 0.46f, 0.082f, 0.55f, -0.15f);
                break;
            }
            case STAR: {
                s.bone(1).color(a, u).at(0, 0.2f, 0).ball(0.3f, 0.2f, 0.3f, 0, 18);
                for (int i = 0; i < 5; i++) {
                    double t = Math.PI / 2 + i * Math.PI * 2 / 5 + Math.PI / 5;
                    float x = (float) Math.cos(t), z = (float) Math.sin(t);
                    s.bone(2 + i).color(a, u).at(0, 0, 0).tube(12, 0.95f, x * 0.12f, 0.2f, z * 0.12f, 0.19f, x * 0.4f, 0.17f, z * 0.4f, 0.145f, x * 0.66f, 0.1f, z * 0.66f, 0.075f);
                    for (int j = 0; j < 3; j++) {
                        if (j == 1) s.crew(true).color(0xFFFFFF); else s.color(b);
                        s.at(x * (0.3f + j * 0.14f), 0.33f - j * 0.05f - (j == 2 ? 0.01f : 0), z * (0.3f + j * 0.14f)).ball(0.055f - j * 0.009f, 0.04f, 0.055f - j * 0.009f, 0, 7).crew(false);
                    }
                }
                s.bone(1).eyes(0.1f, 0.38f, 0.15f, 0.095f, 0.1f, -0.35f);
                s.gloss(0.2f).color(0x8F2F3E).at(0, 0.3f, 0.265f).ball(0.05f, 0.02f, 0.025f, 0, 8);
                break;
            }
            case OCTOPUS: {
                s.bone(1).color(a, a).at(0, 0.62f, -0.06f, -0.22f, 0, 0).ball(0.34f, 0.4f, 0.36f, 0, 20);
                s.color(a, u).at(0, 0.34f, 0.04f).ball(0.29f, 0.2f, 0.28f, 0, 16);
                s.crew(true).color(0xFFFFFF).at(0, 0.98f, -0.13f).ball(0.12f, 0.055f, 0.12f, 0, 10).at(0.19f, 0.88f, -0.19f, 0, 0, -0.5f).ball(0.07f, 0.045f, 0.07f, 0, 8).at(-0.19f, 0.88f, -0.19f, 0, 0, 0.5f).ball(0.07f, 0.045f, 0.07f, 0, 8).crew(false);
                s.eyes(0.15f, 0.5f, 0.26f, 0.12f, 0.2f, -0.05f);
                s.gloss(0.2f).color(0x7E2A55).at(0, 0.34f, 0.325f).ball(0.05f, 0.035f, 0.02f, 0, 8).gloss(0.4f);
                for (int i = 0; i < 8; i++) {
                    double t = Math.PI / 8 + i * Math.PI / 4;
                    float x = (float) Math.cos(t), z = (float) Math.sin(t);
                    s.bone(2 + i).color(a, b).at(0, 0, 0).tube(8, 1, x * 0.17f, 0.28f, z * 0.17f, 0.11f, x * 0.4f, 0.13f, z * 0.4f, 0.09f, x * 0.62f, 0.05f, z * 0.62f, 0.055f, x * 0.78f - z * 0.1f, 0.09f, z * 0.78f + x * 0.1f, 0.018f);
                }
                break;
            }
            case MANTIS: {
                for (int i = 0; i < 5; i++) s.bone(i < 2 ? 1 : i < 4 ? 2 : 3).color(i % 2 == 0 ? a : u, b).gloss(0.6f).at(0, 0.3f, 0.1f - i * 0.17f).ball(0.2f - i * 0.012f, 0.16f - i * 0.008f, 0.13f, 0, 14);
                s.bone(1).crew(true).color(0xFFFFFF).at(0, 0.43f, -0.06f).ball(0.13f, 0.06f, 0.11f, 0, 10).crew(false);
                s.bone(3).color(b, a);
                for (int i = -2; i <= 2; i++) s.at(i * 0.09f, 0.28f, -0.74f, 0.2f, i * -0.35f, 0).ball(0.05f, 0.025f, 0.15f, 0, 8);
                s.bone(1).color(a, u).at(0, 0.42f, 0.2f).ball(0.15f, 0.2f, 0.14f, 0, 14);
                s.color(b);
                for (int i = -1; i <= 1; i += 2) {
                    s.color(b).at(i * 0.17f, 0.52f, 0.24f, 0, 0, i * -0.5f).ball(0.14f, 0.07f, 0.05f, 0, 8).color(a).at(0, 0, 0).tube(6, 1, i * 0.07f, 0.58f, 0.22f, 0.03f, i * 0.14f, 0.72f, 0.26f, 0.03f);
                    s.color(b).tube(5, 1, i * 0.04f, 0.58f, 0.3f, 0.016f, i * 0.2f, 0.86f, 0.42f, 0.012f, i * 0.42f, 0.9f, 0.3f, 0.005f);
                }
                s.eyes(0.16f, 0.77f, 0.28f, 0.105f, 0.15f, -0.05f);
                for (int side = 0; side < 2; side++) {
                    s.mirror(side == 1);
                    s.bone(4 + side).color(a, u).at(0, 0, 0).tube(8, 1, 0.13f, 0.34f, 0.24f, 0.06f, 0.24f, 0.24f, 0.34f, 0.07f, 0.22f, 0.4f, 0.46f, 0.06f);
                    s.color(b, 0xFFB08A).gloss(0.8f).at(0.21f, 0.4f, 0.54f).ball(0.115f, 0.13f, 0.12f, 0, 14).gloss(0.6f);
                    s.bone(6 + side).color(b);
                    for (int i = 0; i < 3; i++) s.at(0, 0, 0).tube(5, 1, 0.13f, 0.24f, 0.05f - i * 0.17f, 0.032f, 0.28f, 0.16f, 0.06f - i * 0.18f, 0.026f, 0.32f, 0, 0.08f - i * 0.2f, 0.013f);
                }
                s.mirror(false);
                break;
            }
            case FLYER: {
                s.detail = 0.78f;
                s.bone(1).color(a, u).gloss(0.7f).at(0, 0, 0, 0, (float) Math.PI, 0).ball(0.12f, 0.13f, 0.38f, 0.5f, 16);
                s.crew(true).color(0xFFFFFF).at(0, 0.055f, -0.02f).ball(0.1f, 0.082f, 0.26f, 0, 12).crew(false);
                s.color(a).at(0, 0, 0).fin(0.015f, -0.06f, 0.1f, -0.22f, 0.26f, -0.26f, 0.08f);
                s.bone(2).color(a, b).at(0, 0, 0).fin(0.02f, -0.32f, 0.02f, -0.58f, 0.2f, -0.5f, 0, -0.6f, -0.26f, -0.32f, -0.02f);
                for (int side = 0; side < 2; side++) {
                    s.mirror(side == 1);
                    s.bone(3 + side).color(b, a).at(0.1f, 0.02f, 0.08f, 0, 0, -(float) Math.PI / 2).fin(0.012f, 0.06f, 0, -0.02f, 0.38f, -0.22f, 0.46f, -0.3f, 0.3f, -0.2f, 0);
                }
                s.mirror(false).bone(1).eyes(0.085f, 0.045f, 0.24f, 0.068f, 0.75f, -0.1f);
                break;
            }
            case TURTLE: {
                s.bone(1).color(b, u).gloss(0.45f).at(0, 0.32f, -0.04f).lathe(22, 1.12f, 0.001f, -0.13f, 0.4f, -0.12f, 0.57f, -0.03f, 0.58f, 0.03f, 0.53f, 0.12f, 0.38f, 0.26f, 0.18f, 0.33f, 0.001f, 0.35f);
                // Plates on the shell.
                s.color(a, b).at(0, 0.65f, -0.04f).ball(0.17f, 0.045f, 0.19f, 0, 6);
                for (int i = 0; i < 6; i++) {
                    double t = i * Math.PI / 3 + Math.PI / 6;
                    float x = (float) Math.cos(t), z = (float) Math.sin(t);
                    if (i % 3 == 1) s.crew(true).color(0xFFFFFF); else s.crew(false).color(a, b);
                    s.at(x * 0.36f, 0.565f, -0.04f + z * 0.4f, z * 0.62f, 0, -x * 0.62f).ball(0.145f, 0.04f, 0.155f, 0, 7);
                }
                s.crew(false);
                s.bone(2).color(a, u).at(0, 0.32f, 0.6f).ball(0.11f, 0.1f, 0.18f, 0, 10).at(0, 0.4f, 0.82f).ball(0.185f, 0.165f, 0.2f, 0, 16);
                s.eyes(0.13f, 0.47f, 0.92f, 0.09f, 0.45f, -0.1f);
                s.gloss(0.2f).color(0x3B5B3A).at(0, 0.35f, 1.005f).ball(0.07f, 0.014f, 0.02f, 0, 8).gloss(0.45f);
                for (int side = 0; side < 2; side++) {
                    s.mirror(side == 1);
                    s.bone(3 + side).color(a, u).at(0.72f, 0.2f, 0.36f, 0, 0.45f, -0.15f).ball(0.33f, 0.06f, 0.16f, 0, 14);
                    s.bone(5 + side).at(0.5f, 0.17f, -0.55f, 0, -0.6f, -0.1f).ball(0.2f, 0.05f, 0.12f, 0, 10);
                }
                s.mirror(false);
                break;
            }
            case CUTTLE: {
                s.bone(1).color(a, u).gloss(0.5f).at(0, 0, -0.14f).ball(0.26f, 0.18f, 0.42f, 0, 18);
                for (int i = 0; i < 4; i++) s.color(b).at(0, 0.06f, 0.1f - i * 0.17f).ball(0.21f - i * i * 0.012f, 0.13f, 0.035f, 0, 12);
                s.crew(true).color(0xFFFFFF).at(0, 0.17f, -0.17f).ball(0.07f, 0.035f, 0.2f, 0, 8).crew(false);
                s.bone(2).color(b, u).at(0.24f, 0, -0.14f, 0, 0, -1.5f).fin(0.02f, 0.3f, 0, 0.12f, 0.13f, -0.2f, 0.14f, -0.4f, 0);
                s.bone(3).at(-0.24f, 0, -0.14f, 0, 0, 1.5f).fin(0.02f, 0.3f, 0, 0.12f, 0.13f, -0.2f, 0.14f, -0.4f, 0);
                s.bone(1).color(a, u).at(0, 0, 0.3f).ball(0.19f, 0.16f, 0.17f, 0, 14).eyes(0.16f, 0.055f, 0.32f, 0.1f, 0.65f, -0.1f);
                for (int i = 0; i < 6; i++) {
                    float x = (i % 3 - 1) * 0.09f, y = i < 3 ? 0.03f : -0.07f;
                    s.bone(4 + i).color(a, b).at(0, 0, 0).tube(6, 1, x, y, 0.4f, 0.05f, x * 1.5f, y - 0.03f, 0.58f, 0.04f, x * 1.9f, y - 0.1f, 0.74f, 0.014f);
                }
                break;
            }
            case SLUG: {
                s.detail = 0.85f;
                s.bone(1).color(a, u).gloss(0.6f).at(0, 0.13f, 0.14f).ball(0.17f, 0.15f, 0.24f, 0, 14);
                s.bone(2).at(0, 0.12f, -0.14f).ball(0.16f, 0.14f, 0.25f, 0, 14).bone(3).at(0, 0.09f, -0.36f).ball(0.1f, 0.08f, 0.17f, 0, 10);
                for (int j = 0; j < 4; j++)
                    for (int i = -1; i <= 1; i++) {
                        s.bone(j < 2 ? 1 : 2);
                        if (i == 0) s.crew(true).color(0xFFFFFF); else s.color(b, a);
                        float z = 0.16f - j * 0.14f;
                        s.at(0, 0, 0).tube(6, 1, i * 0.09f, 0.22f, z, 0.035f, i * 0.17f, 0.38f - Math.abs(i) * 0.05f, z - 0.05f, 0.042f, i * 0.2f, 0.45f - Math.abs(i) * 0.06f, z - 0.05f, 0.016f).crew(false);
                    }
                s.bone(1).color(b);
                for (int i = -1; i <= 1; i += 2) s.at(0, 0, 0).tube(6, 1, i * 0.06f, 0.24f, 0.28f, 0.03f, i * 0.1f, 0.42f, 0.34f, 0.026f);
                s.eyes(0.085f, 0.2f, 0.33f, 0.07f, 0.35f, -0.15f);
                break;
            }
            case SEAHORSE: {
                s.bone(2).color(a, u).gloss(0.5f).at(0, 0, 0).tube(12, 1, 0, 0.44f, 0, 0.13f, 0, 0.24f, 0.02f, 0.1f, 0, 0.06f, -0.03f, 0.07f, 0, -0.02f, 0.08f, 0.05f, 0, 0.06f, 0.16f, 0.036f, 0, 0.1f, 0.08f, 0.018f);
                s.bone(1).at(0, 0.52f, 0.02f).ball(0.17f, 0.23f, 0.18f, 0, 16).color(u).at(0, 0.5f, 0.07f).ball(0.125f, 0.19f, 0.15f, 0, 12);
                s.color(a, u).at(0, 0, 0).tube(10, 1, 0, 0.66f, -0.02f, 0.12f, 0, 0.8f, 0.0f, 0.1f);
                s.at(0, 0.88f, 0.05f).ball(0.14f, 0.13f, 0.17f, 0, 16).at(0, 0, 0).tube(8, 1, 0, 0.85f, 0.18f, 0.06f, 0, 0.82f, 0.38f, 0.045f).at(0, 0.82f, 0.4f).ball(0.06f, 0.055f, 0.04f, 0, 8);
                s.crew(true).color(0xFFFFFF);
                for (int i = 0; i < 4; i++) s.at(0, 0, 0).tube(5, 1, 0, 0.94f - i * 0.05f, -0.02f - i * 0.05f, 0.045f, 0, 1.08f - i * 0.09f, -0.09f - i * 0.075f, 0.012f);
                s.crew(false).eyes(0.105f, 0.91f, 0.12f, 0.075f, 0.6f, -0.05f);
                s.bone(3).color(b, a).at(0, 0, 0).fin(0.02f, -0.12f, 0.62f, -0.36f, 0.66f, -0.38f, 0.44f, -0.14f, 0.4f);
                break;
            }
            case DRIFTWOOD: {
                s.gloss(0.1f).bone(1).color(a, u).at(0, 0, 0).tube(11, 1, -0.82f, 0.2f, 0.06f, 0.13f, -0.4f, 0.25f, -0.02f, 0.2f, 0.1f, 0.24f, 0.04f, 0.21f, 0.5f, 0.28f, 0, 0.17f, 0.86f, 0.36f, -0.05f, 0.1f);
                s.color(b, a).tube(9, 1, -0.5f, 0.45f, 0.12f, 0.08f, -0.1f, 0.5f, -0.06f, 0.12f, 0.3f, 0.52f, 0.04f, 0.1f, 0.62f, 0.66f, 0.1f, 0.05f);
                s.color(a, u).tube(7, 1, -0.3f, 0.35f, 0, 0.09f, -0.42f, 0.7f, -0.08f, 0.06f, -0.36f, 0.95f, -0.04f, 0.025f).tube(6, 1, 0.3f, 0.35f, 0, 0.07f, 0.22f, 0.72f, 0.1f, 0.03f);
                s.color(b).at(-0.93f, 0.2f, 0.07f).ball(0.03f, 0.11f, 0.11f, 0, 10).color(0x6DA05C, 0x3E6E45).at(0.12f, 0.45f, 0.14f).ball(0.2f, 0.07f, 0.12f, 0, 10).at(-0.55f, 0.41f, 0).ball(0.14f, 0.05f, 0.12f, 0, 9);
                s.crew(true).gloss(0.4f).color(0xFFFFFF).at(0, 0, 0).tube(8, 1, 0.04f, 0.02f, 0.22f, 0.035f, 0.06f, 0.3f, 0.27f, 0.04f, 0.04f, 0.63f, 0.06f, 0.04f, 0.04f, 0.5f, -0.18f, 0.035f, 0.04f, 0.05f, -0.2f, 0.035f).crew(false);
                break;
            }
            case KELP: {
                s.gloss(0.5f).bone(1).color(u, u).at(0, 0.07f, 0).ball(0.3f, 0.1f, 0.28f, 0, 12);
                for (int i = 0; i < 7; i++) {
                    double t = i * 2.4;
                    float x = (float) Math.cos(t) * (i == 0 ? 0 : 0.24f), z = (float) Math.sin(t) * (i == 0 ? 0 : 0.2f), h = i == 0 ? 1.35f : 0.8f + (i * 37 % 10) * 0.045f, w = i % 2 == 0 ? 0.1f : 0.08f;
                    s.bone(2 + i % 4).color(i % 3 == 0 ? b : a, a).at(0, 0, 0).tube(7, 0.3f, x, 0.03f, z, 0.03f, x + 0.07f, h * 0.35f, z, w, x - 0.06f, h * 0.7f, z + 0.03f, w * 0.9f, x + 0.05f, h, z, 0.02f);
                }
                s.bone(1).crew(true).color(0xFFFFFF).at(0.22f, 0.17f, 0.2f).ball(0.09f, 0.085f, 0.09f, 0, 9).at(-0.24f, 0.15f, 0.16f).ball(0.075f, 0.075f, 0.075f, 0, 9).at(0.02f, 0.15f, 0.28f).ball(0.065f, 0.065f, 0.065f, 0, 9).crew(false);
                break;
            }
            default: { // anemone
                s.gloss(0.45f).bone(1).color(a, u).at(0, 0, 0).lathe(20, 1, 0.5f, 0, 0.42f, 0.08f, 0.36f, 0.24f, 0.38f, 0.4f, 0.44f, 0.5f, 0.4f, 0.56f, 0.2f, 0.52f, 0.001f, 0.5f);
                s.crew(true).color(0xFFFFFF);
                for (int i = 0; i < 9; i++) {
                    double t = i * Math.PI * 2 / 9 + 0.35;
                    s.at((float) Math.cos(t) * 0.385f, 0.17f, (float) Math.sin(t) * 0.385f).ball(0.05f, 0.065f, 0.05f, 0, 7);
                }
                s.crew(false).eyes(0.14f, 0.34f, 0.34f, 0.1f, 0.15f, -0.05f);
                for (int i = 0; i < 24; i++) {
                    double t = i * 2.39996;
                    float q = (float) Math.sqrt((i + 1) / 25.0), x = (float) Math.cos(t) * q, z = (float) Math.sin(t) * q;
                    s.bone(2 + i % 5).color(b, a).at(0, 0, 0).tube(6, 1, x * 0.36f, 0.5f, z * 0.36f, 0.055f, x * 0.5f, 0.74f - q * 0.05f, z * 0.5f, 0.05f, x * 0.68f, 0.98f - q * 0.26f, z * 0.68f, 0.052f);
                    s.color(0xFFFFFF, b).at(x * 0.68f, 0.99f - q * 0.26f, z * 0.68f).ball(0.062f, 0.062f, 0.062f, 0, 7);
                }
            }
        }
        return s;
    }

    /** What a creature is doing at this moment. */
    public static final class State {
        /** Own clock, distance walked, how much it is moving (0..1), seconds since attacking and being hit. */
        public float t, walk, move, attack = 9, hit = 9, leap = -1;
        public boolean bare, puffed;
        /** Lying down before getting up again. */
        public float down;
    }

    private static float sin(float a) { return (float) Math.sin(a); }

    /** Quick rise, slower fall: the shape of a strike. */
    private static float punch(float t, float peak, float end) {
        if (t < 0 || t > end) return 0;
        float k = t < peak ? t / peak : 1 - (t - peak) / (end - peak);
        return k * k * (3 - 2 * k);
    }

    public static void pose(Rig r, int k, State s) {
        float t = s.t, w = s.walk * 7, m = s.move, at = punch(s.attack, 0.16f, 0.5f), h = punch(s.hit, 0.04f, 0.22f);
        float idle = sin(t * 2.1f), lean = at * 0.25f - h * 0.18f;
        switch (k) {
            case CRAB: {
                r.bone(1, -1, 0, 0.2f, 0, lean, 0, sin(w) * 0.07f * m, 0, idle * 0.012f + Math.abs(sin(w)) * 0.04f * m, at * 0.16f, 1, 1 + idle * 0.02f, 1);
                float up = sin(t * 2.1f + 0.6f) * 0.07f;
                r.bone(2, 1, 0.42f, 0.38f, 0.2f, -0.15f + up - at * 0.7f, -at * 0.5f, 0, 0, 0, at * 0.18f, 1, 1, 1);
                r.bone(3, 1, -0.42f, 0.38f, 0.2f, -0.15f - up - at * 0.5f, at * 0.5f, 0, 0, 0, at * 0.18f, 1, 1, 1);
                for (int i = 0; i < 6; i++) {
                    float p = w + i * 2.1f + (i > 2 ? 3.1f : 0), sg = i < 3 ? 1 : -1;
                    r.turn(4 + i, 1, sg * 0.42f, 0.34f, 0.12f - i % 3 * 0.2f, 0, sin(p) * 0.3f * m, sg * Math.max(0, (float) Math.cos(p)) * 0.3f * m);
                }
                break;
            }
            case MINNOW: case FLYER: case ARCHER: case PUFFER: {
                float beat = t * (k == PUFFER ? 6 : 8) * (1 + 0.6f * m), sw = k == PUFFER ? 0.05f : 0.13f;
                float g = k == PUFFER ? s.puffed ? 1.5f : 1 + at * 0.12f : 1;
                float nose = k == ARCHER ? -at * 0.4f + sin(t * 1.3f) * 0.05f : at * 0.15f;
                r.bone(1, -1, 0, 0, 0, nose + h * 0.2f + (s.leap >= 0 ? (s.leap - 0.45f) * 1.6f : 0), sin(beat) * sw, sin(t * 1.7f) * 0.06f, 0, sin(t * 2.3f) * 0.035f, at * (k == ARCHER ? -0.1f : 0.26f), g, g, g);
                r.turn(2, 1, 0, 0, k == MINNOW ? -0.2f : k == PUFFER ? -0.34f : k == FLYER ? -0.32f : -0.4f, 0, -sin(beat - 0.9f) * 0.5f, 0);
                if (k == PUFFER) {
                    float e = s.puffed ? 1.12f : 0.86f;
                    r.bone(3, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, e, e, e);
                    r.turn(4, 1, 0.33f, 0, 0, 0, sin(t * 13) * 0.45f, 0);
                    r.turn(5, 1, -0.33f, 0, 0, 0, -sin(t * 13) * 0.45f, 0);
                } else if (k == FLYER) {
                    float open = s.leap >= 0 ? sin(t * 26) * 0.35f + 0.25f : -0.95f + sin(t * 5) * 0.12f, fold = s.leap >= 0 ? 0 : 0.35f;
                    r.turn(3, 1, 0.1f, 0.02f, 0.08f, 0, fold, open);
                    r.turn(4, 1, -0.1f, 0.02f, 0.08f, 0, -fold, -open);
                } else if (k == ARCHER) {
                    r.turn(3, 1, 0.15f, -0.05f, 0.05f, 0, sin(t * 7) * 0.4f, 0);
                    r.turn(4, 1, -0.15f, -0.05f, 0.05f, 0, -sin(t * 7) * 0.4f, 0);
                }
                break;
            }
            case SHRIMP: {
                r.bone(1, -1, 0, 0.2f, 0, -at * 0.18f - h * 0.2f, 0, 0, 0, idle * 0.012f + Math.abs(sin(w)) * 0.03f * m, -at * 0.1f, 1, 1, 1);
                r.turn(2, 1, 0, 0.3f, -0.05f, 0.06f * idle + at * 0.2f, 0, 0);
                r.turn(3, 2, 0, 0.25f, -0.32f, 0.1f * idle + at * 0.35f, 0, 0);
                r.turn(4, 1, -0.1f, 0.26f, 0.2f, sin(t * 2.6f) * 0.12f, 0, 0);
                r.turn(5, 1, 0.1f, 0.26f, 0.2f, -at * 0.55f + sin(t * 2.2f) * 0.06f, 0, 0);
                r.turn(6, 1, 0, 0.2f, 0, sin(w * 1.5f) * 0.3f * m, 0, 0);
                break;
            }
            case URCHIN:
                r.bone(1, -1, 0, 0.42f, 0, at * 0.7f - h * 0.2f, 0, sin(w * 0.7f) * 0.18f * m, 0, idle * 0.012f, at * 0.18f, 1 + h * 0.08f, 1 + idle * 0.02f + h * 0.08f, 1 + h * 0.08f);
                break;
            case HERMIT: {
                r.bone(1, -1, 0, 0.1f, 0, lean, 0, sin(w) * 0.05f * m, 0, Math.abs(sin(w)) * 0.03f * m + idle * 0.008f, at * 0.14f, 1, 1, 1);
                float gone = s.bare ? 0.001f : 1;
                r.bone(2, 1, 0, 0.3f, -0.1f, -h * 0.12f + sin(w) * 0.04f * m, 0, 0, 0, 0, 0, gone, gone, gone);
                r.bone(3, 1, 0.13f, 0.22f, 0.22f, -at * 0.8f + sin(t * 2) * 0.08f, 0, 0, 0, 0, at * 0.12f, 1, 1, 1);
                r.turn(4, 1, -0.13f, 0.22f, 0.22f, -at * 0.4f - sin(t * 2) * 0.08f, 0, 0);
                r.turn(5, 1, 0.13f, 0.2f, 0, 0, sin(w * 1.4f) * 0.35f * m, 0);
                r.turn(6, 1, -0.13f, 0.2f, 0, 0, sin(w * 1.4f) * 0.35f * m, 0);
                break;
            }
            case JELLY: {
                float p = sin(t * 2.4f), q = 1 + p * 0.07f + at * 0.12f;
                r.bone(1, -1, 0, 0.62f, 0, m * 0.15f - h * 0.2f, 0, sin(t * 0.9f) * 0.06f, 0, sin(t * 2.4f - 1.1f) * 0.05f, 0, q, 2 - q, q);
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3;
                    float x = (float) Math.cos(a), z = (float) Math.sin(a), o = sin(t * 2.4f - 1.3f - i * 0.25f) * 0.22f;
                    r.turn(2 + i, 1, x * 0.3f, 0.62f, z * 0.3f, -z * o - m * 0.25f, 0, x * o);
                }
                r.turn(8, 1, 0, 0.62f, 0, sin(t * 1.7f) * 0.12f - m * 0.2f, 0, sin(t * 1.3f) * 0.12f);
                break;
            }
            case WHELK: {
                float creep = sin(w * 0.8f) * 0.08f * m;
                r.bone(1, -1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1 - creep, 1, 1 + creep);
                r.bone(2, -1, 0, 0.15f, 0, -at * 0.4f - h * 0.12f + sin(w * 0.8f) * 0.06f * m, 0, idle * 0.025f, 0, 0, at * 0.06f, 1, 1, 1);
                r.turn(3, 1, 0, 0.15f, 0.3f, sin(t * 1.6f) * 0.08f + at * 0.25f, sin(t * 0.8f) * 0.15f, 0);
                break;
            }
            case EEL: {
                float sp = t * 4 * (1 + m * 0.5f);
                r.bone(1, -1, 0, 0, 0.3f, -at * 0.2f, sin(sp) * 0.16f, 0, sin(sp + 0.6f) * 0.05f, sin(t * 2) * 0.03f, at * 0.2f, 1, 1, 1);
                for (int i = 1; i < 6; i++) r.turn(1 + i, i, 0, 0, 0.46f - i * 0.2f, sin(t * 2 - i) * 0.05f, -(float) Math.cos(sp - i * 0.75f) * 0.34f, 0);
                break;
            }
            case STAR: {
                r.bone(1, -1, 0, 0.1f, 0, -0.1f + lean, at * 1.25f + s.walk * 0.6f, 0, 0, Math.abs(sin(w * 0.8f)) * 0.07f * m, at * 0.14f, 1, 1 + idle * 0.03f, 1);
                for (int i = 0; i < 5; i++) {
                    double a = Math.PI / 2 + i * Math.PI * 2 / 5 + Math.PI / 5;
                    float x = (float) Math.cos(a), z = (float) Math.sin(a), o = 0.08f + sin(t * 2.1f + i * 1.3f) * 0.07f + Math.max(0, sin(w * 0.8f + i * 1.26f)) * 0.3f * m + at * 0.3f;
                    r.turn(2 + i, 1, x * 0.12f, 0.2f, z * 0.12f, -z * o, 0, x * o);
                }
                break;
            }
            case OCTOPUS: {
                r.bone(1, -1, 0, 0.2f, 0, lean, 0, sin(t * 1.3f) * 0.04f, 0, idle * 0.02f + sin(w) * 0.03f * m, at * 0.1f, 1 + idle * 0.02f, 1 - idle * 0.02f, 1 + idle * 0.02f);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 8 + i * Math.PI / 4;
                    float x = (float) Math.cos(a), z = (float) Math.sin(a);
                    float o = Math.max(-0.05f, sin(t * 1.9f + i * 1.9f) * 0.1f + sin(w + i * 2.3f) * 0.3f * m) + (z > 0.3f ? at * 0.85f : 0);
                    r.bone(2 + i, -1, x * 0.17f, 0.28f, z * 0.17f, -z * o, sin(t * 1.4f + i) * 0.1f, x * o, 0, 0, z > 0.3f ? at * 0.12f : 0, 1, 1, 1);
                }
                break;
            }
            case MANTIS: {
                // A long wind-up, then a very fast punch.
                float back = punch(s.attack, 0.34f, 0.46f), out = punch(s.attack - 0.4f, 0.05f, 0.45f);
                r.bone(1, -1, 0, 0.2f, 0, -back * 0.22f + out * 0.2f - h * 0.15f, 0, 0, 0, idle * 0.012f + Math.abs(sin(w)) * 0.03f * m, -back * 0.12f + out * 0.22f, 1, 1, 1);
                r.turn(2, 1, 0, 0.3f, -0.15f, idle * 0.05f + back * 0.12f, sin(w * 0.5f) * 0.08f * m, 0);
                r.turn(3, 2, 0, 0.3f, -0.5f, idle * 0.08f + back * 0.25f, sin(w * 0.5f - 0.7f) * 0.1f * m, 0);
                for (int i = 0; i < 2; i++) {
                    float sg = i == 0 ? 1 : -1;
                    r.bone(4 + i, 1, sg * 0.13f, 0.34f, 0.24f, sin(t * 2.3f + i * 2) * 0.07f + back * 0.35f - out * 0.25f, sg * back * 0.2f, 0, 0, 0, -back * 0.1f + out * 0.42f, 1, 1, 1);
                    r.turn(6 + i, 1, 0, 0.2f, 0, sin(w * 1.4f + i * 3.1f) * 0.25f * m, 0, 0);
                }
                break;
            }
            case TURTLE: {
                float p = sin(t * 1.5f + s.walk * 3), f = 0.18f + 0.3f * m;
                r.bone(1, -1, 0, 0.3f, 0, lean * 0.5f, 0, sin(t * 0.9f) * 0.03f, 0, sin(t * 1.5f - 1) * 0.03f, at * 0.12f, 1, 1, 1);
                r.bone(2, 1, 0, 0.32f, 0.5f, -at * 0.3f + sin(t * 1.1f) * 0.07f, sin(t * 0.6f) * 0.12f, 0, 0, 0, at * 0.2f - h * 0.1f, 1, 1, 1);
                r.turn(3, 1, 0.45f, 0.24f, 0.3f, 0, p * f * 0.8f, p * f);
                r.turn(4, 1, -0.45f, 0.24f, 0.3f, 0, -p * f * 0.8f, -p * f);
                r.turn(5, 1, 0.4f, 0.2f, -0.45f, 0, -p * f * 0.5f, -p * f * 0.5f);
                r.turn(6, 1, -0.4f, 0.2f, -0.45f, 0, p * f * 0.5f, p * f * 0.5f);
                break;
            }
            case CUTTLE: {
                r.bone(1, -1, 0, 0, 0, -at * 0.12f, 0, sin(t * 1.4f) * 0.05f, 0, sin(t * 2) * 0.04f, -at * 0.14f, 1, 1, 1);
                r.turn(2, 1, 0.24f, 0, -0.14f, 0, 0, sin(t * 7) * 0.35f);
                r.turn(3, 1, -0.24f, 0, -0.14f, 0, 0, -sin(t * 7) * 0.35f);
                for (int i = 0; i < 6; i++) {
                    float x = (i % 3 - 1) * 0.09f;
                    r.turn(4 + i, 1, x, 0, 0.4f, sin(t * 2.4f + i * 1.1f) * 0.16f - at * (i < 3 ? 0.6f : -0.3f), at * (i % 3 - 1) * 0.6f, 0);
                }
                break;
            }
            case SLUG: {
                float c = sin(w * 1.1f) * 0.12f * m + idle * 0.02f;
                r.bone(1, -1, 0, 0, -0.1f, -at * 0.35f, 0, 0, 0, 0, c * 0.3f, 1, 1 - c * 0.5f, 1 + c);
                r.bone(2, 1, 0, 0.1f, 0, sin(t * 1.6f) * 0.04f, sin(t * 1.2f) * 0.08f, 0, 0, 0, 0, 1, 1 + c, 1 - c);
                r.turn(3, 2, 0, 0.1f, -0.3f, sin(t * 1.6f - 1) * 0.08f, sin(t * 1.2f - 1) * 0.16f, 0);
                break;
            }
            case SEAHORSE: {
                r.bone(1, -1, 0, 0.4f, 0, 0.1f * m + at * 0.3f - h * 0.2f, 0, sin(t * 1.6f) * 0.05f, 0, sin(t * 2.2f) * 0.05f, at * 0.1f, 1, 1, 1);
                r.turn(2, 1, 0, 0.42f, 0, sin(t * 1.8f) * 0.12f + 0.2f * m, 0, 0);
                r.turn(3, 1, 0, 0.55f, -0.12f, 0, sin(t * 17) * 0.4f, 0);
                break;
            }
            case DRIFTWOOD:
                r.bone(1, -1, 0, 0.1f, 0, 0, h * 0.05f, h * 0.05f, 0, 0, 0, 1, 1, 1);
                break;
            case KELP:
                for (int i = 0; i < 4; i++) r.turn(2 + i, -1, 0, 0.05f, 0, sin(t * 1.1f + i * 1.4f) * 0.11f, 0, sin(t * 0.9f + i * 2.1f) * 0.13f + h * 0.1f);
                break;
            default: {
                float e = at * 0.14f;
                r.bone(1, -1, 0, 0, 0, 0, 0, sin(t) * 0.03f, 0, 0, 0, 1 + idle * 0.015f + e, 1 - idle * 0.02f - e * 0.4f, 1 + idle * 0.015f + e);
                for (int i = 0; i < 5; i++) r.bone(2 + i, 1, 0, 0.5f, 0, sin(t * 1.7f + i * 1.25f) * 0.16f, 0, sin(t * 1.4f + i * 2.2f) * 0.16f, 0, 0, 0, 1 + at * 0.4f, 1 - at * 0.15f, 1 + at * 0.4f);
            }
        }
        if (s.down > 0) {
            // Lying flat, gathering itself.
            for (int i = 0; i < Rig.BONES; i++) for (int c = 0; c < 4; c++) r.b[i * 12 + 4 + c] = r.b[i * 12 + 4 + c] * 0.45f;
        }
    }
}
