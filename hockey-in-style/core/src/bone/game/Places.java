package bone.game;

import bone.gfx.*;
import bone.sim.*;

/** The six frozen waters. Each brings something of its own to the ice. */
public final class Places {
    private Places() { }

    public static final int COUNT = 6, EACH = 6, ALL = COUNT * EACH;
    public static final String[] NAME = {"Mill Pond", "Canal Street", "Reed Lake", "Ship Harbour", "High Glacier", "Castle Moat"};
    /** What is new here, in a few words. */
    public static final String[] NEWS = {"Soft snow all round", "Planks send the puck back", "Stones and reeds in the way", "Wet pools stop the puck", "The ice slopes sideways", "Soft ice turns white fast"};

    private static final float[][] NONE = new float[0][];

    /** match is 0..5 within the place: later ones have more of what is special there. */
    public static Rink rink(int place, int match) {
        switch (place) {
            case 0: return new Rink(8.2f, 17.5f, 0.18f, 1, 0, 0, NONE, NONE);
            case 1: return new Rink(7.2f, 18.5f, 0.78f, 1, 0, 0, NONE, NONE);
            case 2: return new Rink(8.6f, 17.5f, 0.18f, 1, 0, 0, STONES[match], NONE);
            case 3: return new Rink(8.2f, 17.5f, match < 2 ? 0.18f : 0.78f, 1, 0, 0, match < 4 ? NONE : new float[][]{{0, 0, 0.6f}}, POOLS[match]);
            case 4: return new Rink(8.4f, 18f, match < 3 ? 0.18f : 0.78f, 1, (match % 2 == 0 ? 1 : -1) * (1.5f + 0.35f * match), 0, match < 4 ? NONE : new float[][]{{-4.2f, 0, 0.6f}, {4.2f, 0, 0.6f}}, NONE);
            default: return new Rink(7.8f, 17.5f, 0.78f, 2.2f, match == 2 || match == 5 ? 1.8f : 0, 0, match == 3 || match == 5 ? new float[][]{{-3.6f, -3.8f, 0.6f}, {3.6f, 3.8f, 0.6f}} : NONE,
                match == 4 || match == 5 ? new float[][]{{3.4f, -4.2f, 1.4f}, {-3.4f, 4.2f, 1.4f}} : NONE);
        }
    }

    private static final float[][][] STONES = {
        {{0, 0, 0.6f}},
        {{-3.4f, -5.0f, 0.6f}, {3.4f, 5.0f, 0.6f}},
        {{0, -6.2f, 0.6f}, {0, 6.2f, 0.6f}},
        {{-3.6f, 0, 0.6f}, {3.6f, 0, 0.6f}, {0, 0, 0.6f}},
        {{-3.2f, -5.6f, 0.6f}, {3.2f, -5.6f, 0.6f}, {-3.2f, 5.6f, 0.6f}, {3.2f, 5.6f, 0.6f}},
        {{0, -6.6f, 0.6f}, {-4.2f, -2.2f, 0.6f}, {4.2f, 2.2f, 0.6f}, {0, 6.6f, 0.6f}},
    };
    private static final float[][][] POOLS = {
        {{0, 0, 2.2f}},
        {{-3.6f, -6, 1.7f}, {3.6f, 6, 1.7f}},
        {{0, -7, 1.8f}, {0, 7, 1.8f}},
        {{-3.8f, -5.5f, 1.6f}, {3.8f, -5.5f, 1.6f}, {-3.8f, 5.5f, 1.6f}, {3.8f, 5.5f, 1.6f}},
        {{0, -6.4f, 1.8f}, {0, 6.4f, 1.8f}, {-5, 0, 1.5f}, {5, 0, 1.5f}},
        {{-3.4f, -7, 1.6f}, {3.4f, -4, 1.6f}, {-3.4f, 4, 1.6f}, {3.4f, 7, 1.6f}},
    };

    private static final Light[] LIGHT = {
        // Late morning: warm sun, deep green water.
        new Light(-0.55f, 0.66f, 0xFFE0B4, 2.3f, 0x9CC4DA, 0.78f, 0x4A7480, 0.45f, 0x0B3A42, 0.9f, 0xC4D3D8, 0xE0CCA4, 0xE8D6B2, 0x2C1C14, 0, "mill.png"),
        // Afternoon in town.
        new Light(0.60f, 0.55f, 0xFFD39A, 2.5f, 0xA6BCD6, 0.72f, 0x50697A, 0.45f, 0x10283E, 1.0f, 0xD2CFCB, 0xDDBE8C, 0xE6CDA0, 0x33201A, 0, "canal.png"),
        // Early mist, everything a little green.
        new Light(-0.35f, 0.60f, 0xFFEFC8, 1.9f, 0xB4D2C8, 0.95f, 0x5C8078, 0.50f, 0x123A2C, 0.9f, 0xD3DCCF, 0xD8CCA0, 0xE2DAB8, 0x26281A, 2, "reeds.png"),
        // Sun going down over the harbour.
        new Light(0.75f, 0.42f, 0xFFB070, 2.9f, 0x9AAED2, 0.70f, 0x5A6484, 0.45f, 0x14203E, 1.1f, 0xE0C2B0, 0xD8AE7E, 0xEAC49A, 0x3A1C18, 1, "harbour.png"),
        // Thin mountain light.
        new Light(-0.50f, 0.80f, 0xFFF6E6, 2.5f, 0x8CC0EE, 0.95f, 0x5C94B4, 0.55f, 0x0A4662, 1.1f, 0xC8DEEC, 0xE4DAC2, 0xE8E0CC, 0x1C2834, 1, "glacier.png"),
        // Moon and lanterns.
        new Light(-0.45f, 0.75f, 0xBFD2FF, 1.35f, 0x5870A8, 0.75f, 0x584A50, 0.60f, 0x0A1430, 1.2f, 0x2C3A58, 0xA89878, 0x8E8CA0, 0x0E1020, 2, "castle.png"),
    };

    public static Light light(int place) { return LIGHT[place]; }

    // Stains for what stands about.
    private static final Coat WOOD = new Coat("wood", 0xC9A36A, 0x8A5A2E, 0x6A4322), GREEN = new Coat("green", 0x5E7A54, 0x8A9A5A, 0x6A4322).plain(0xF2F2EA), STONE = new Coat("stone", 0xB9B2A0, 0x8E8674, 0x6A4322).plain(0xF4F6F4),
        FROST = new Coat("frost", 0xD6E4EA, 0x9FB8C6, 0x6A4322).plain(0xF6FAFC);
    public static final Coat GOAL = new Coat("goal", 0xB8402E, 0xB8402E, 0x6A4322).plain(0xEFE6D2);

    /** Sets up the world for a match, or an empty sheet of the same place for the pages. */
    public static void dress(World w, int place, Rink r, boolean goals) {
        w.set(r, light(place));
        w.things.clear();
        if (goals) for (int i = -1; i <= 1; i += 2) w.things.add(new World.Thing("thing.goal", GOAL, 0, 0, i * r.goal, i < 0 ? 0 : U.PI, 1));
        for (float[] q : r.rocks) {
            boolean reed = place == 2 && Math.abs(q[0]) > 1;
            w.things.add(new World.Thing(reed ? "thing.reed" : "thing.rock", place == 4 ? FROST : STONE, q[0], -0.05f, q[1], q[0] + q[1], reed ? 1.25f : 1.15f));
        }
        if (goals) for (int i = -1; i <= 1; i += 2) w.things.add(new World.Thing("thing.bench", WOOD, i * (r.w + 1.6f), 0.35f, -i * 1.2f, -i * U.PI / 2, 1.4f));
        for (int i = 0; i < 26; i++) {
            float a = U.hash(i * 7 + place * 131), b = U.hash(i * 13 + place * 57), side = i % 2 == 0 ? -1 : 1;
            float z = -r.l - 3 + (i / 2) * 3.2f + a * 1.6f, x = side * (r.w + 4.4f + b * 3.6f), s = 1.0f + 0.5f * a;
            boolean back = i >= 18;
            if (back) { x = (i - 22) * 3.6f + a; z = -r.l - 4.4f - 2.2f * b; }
            String n;
            Coat c = WOOD;
            float turn = a * 6;
            switch (place) {
                case 0: n = i % 9 == 4 ? "thing.house" : "thing.pine"; if (n.endsWith("pine")) c = GREEN; else turn = -side * 1.2f; break;
                case 1: n = i % 3 == 0 ? "thing.house" : i % 3 == 1 ? "thing.lantern" : "thing.pine"; if (n.endsWith("pine")) c = GREEN; else if (n.endsWith("house")) { turn = back ? 0 : -side * U.PI / 2; s = 1.3f; } break;
                case 2: n = i % 4 == 0 ? "thing.rock" : "thing.reed"; c = STONE; s *= 1.4f; break;
                case 3: n = i % 4 == 0 ? "thing.boat" : i % 4 == 2 ? "thing.lantern" : i % 8 == 1 ? "thing.house" : "thing.rock"; if (n.endsWith("rock")) c = STONE; s *= n.endsWith("boat") ? 1.25f : 1; break;
                case 4: n = i % 5 == 0 ? "thing.pine" : "thing.rock"; c = FROST; s *= n.endsWith("rock") ? 1.6f + 1.4f * b : 0.9f; break;
                default: n = i % 5 == 0 ? "thing.tower" : i % 5 < 3 ? "thing.lantern" : "thing.pine"; c = n.endsWith("pine") ? GREEN : STONE; s *= n.endsWith("tower") ? 1.2f : 1; break;
            }
            World.Thing t = new World.Thing(n, c, x, n.endsWith("tower") ? 0 : 0.35f, z, turn, s);
            if (n.endsWith("lantern") && (place == 5 || place == 3 || place == 1)) { t.glow[0] = 1.0f; t.glow[1] = 0.62f; t.glow[2] = 0.22f; t.glow[3] = place == 5 ? 0.35f : 0.12f; }
            t.shade = false;
            w.things.add(t);
        }
    }
}
