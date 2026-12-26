package gh.game;

import gh.gfx.World.Cut;
import gh.sim.Brain;

/** Halls, rivals and what can be won. Saves refer to things by their place here, so only add at the end of a list. */
public final class Data {
    private Data() { }

    public static final String[] HALLS = {"Frost Chapel", "Orchard Hall", "Night Choir", "Harbour Nave", "Silver Cloister", "Aurora Minster"};
    /** Slowing and bending of each hall's ice, 1 is usual. */
    public static final float[] DRAG = {1, 1, 0.92f, 1.05f, 0.9f, 0.95f}, BEND = {1, 1.15f, 1, 0.85f, 1.2f, 1.1f};
    /** Frost patches: x, z, radius. */
    public static final float[][] FROST = {{}, {}, {0.95f, 9.4f, 0.55f}, {-0.9f, 10.0f, 0.55f, 1.1f, 6.2f, 0.6f}, {0, 6.4f, 0.55f}, {-0.95f, 9.2f, 0.55f, 0.95f, 10.6f, 0.5f}};

    public static final String[] BEASTS = {"Hare", "Goose", "Fox", "Badger", "Heron", "Boar", "Owl", "Lynx", "Raven", "Bear", "Wolf", "Stag"};

    public static final class Rival {
        public final int beast, ends, stones;
        public final Brain.Style style;
        public final Cut cut;
        Rival(int beast, int ends, int stones, float skill, float hit, float guard, int pattern) {
            this.beast = beast; this.ends = ends; this.stones = stones;
            style = new Brain.Style(skill, hit, guard);
            cut = new Cut(pattern, 0xFFA008, 0xFFD040, 0xFFB52A);
        }
    }

    /** Four to a hall. */
    public static final Rival[] RIVALS = {
        new Rival(1, 2, 2, 0.02f, 0.4f, 1.0f, 0), new Rival(2, 2, 3, 0.10f, 0.7f, 0.8f, 4), new Rival(3, 2, 3, 0.18f, 1.0f, 1.3f, 5), new Rival(4, 3, 3, 0.26f, 0.6f, 1.1f, 2),
        new Rival(5, 3, 3, 0.30f, 1.8f, 0.6f, 9), new Rival(6, 3, 3, 0.36f, 0.9f, 1.5f, 8), new Rival(1, 3, 4, 0.40f, 0.6f, 1.2f, 0), new Rival(3, 3, 4, 0.45f, 1.1f, 1.6f, 5),
        new Rival(7, 3, 4, 0.48f, 1.3f, 1.0f, 3), new Rival(8, 3, 4, 0.52f, 1.0f, 1.4f, 10), new Rival(2, 3, 4, 0.55f, 1.0f, 1.0f, 4), new Rival(4, 3, 4, 0.58f, 0.7f, 1.5f, 2),
        new Rival(9, 3, 4, 0.60f, 1.9f, 0.7f, 7), new Rival(6, 3, 4, 0.63f, 0.9f, 1.6f, 8), new Rival(5, 3, 4, 0.66f, 2.0f, 0.7f, 9), new Rival(8, 4, 4, 0.69f, 1.0f, 1.4f, 10),
        new Rival(10, 4, 4, 0.72f, 1.5f, 1.0f, 11), new Rival(7, 4, 4, 0.75f, 1.3f, 1.1f, 3), new Rival(9, 4, 4, 0.78f, 1.8f, 0.9f, 7), new Rival(6, 4, 5, 0.81f, 1.0f, 1.5f, 8),
        new Rival(8, 4, 5, 0.84f, 1.0f, 1.4f, 10), new Rival(10, 4, 5, 0.87f, 1.5f, 1.1f, 11), new Rival(9, 4, 5, 0.90f, 1.7f, 1.0f, 7), new Rival(11, 4, 5, 0.95f, 1.2f, 1.2f, 6)};

    public static int hall(int match) { return match / 4; }

    // ---- What you carry ----------------------------------------------------------------------------------------

    public static final int CUT = 0, GLASS = 1, BROOM = 2, PLAYER = 3;
    /** How much each cut bends, by pattern. */
    public static final float[] CUT_BEND = {1, 1.04f, 1.08f, 1.12f, 1.06f, 1.2f, 1.1f, 1.14f, 1.18f, 1.22f, 1.26f, 1.3f};
    /** Main and second glass colours. Amber is always the rival's. */
    public static final int[][] GLASS_COLOURS = {{0xE0203C, 0xFF7A66}, {0xE83A8C, 0xFF9CC8}, {0x8B3FE0, 0xC89AFF}, {0x12B06A, 0x86F0A8}, {0x2A5CF0, 0x9CC4FF}, {0x14B8C8, 0x9CF4F0}, {0xB01030, 0xF0C060}, {0xF4F6FF, 0xE0203C}};
    /** Broom head colours and how much they help. */
    public static final int[] BROOM_COLOURS = {0xF0DCA8, 0x7FC4E8, 0xF08A70, 0x9AE08A, 0xC79AF0, 0xFFD24A, 0xFFFFFF};
    public static final float[] BROOM_HELP = {1, 1.06f, 1.12f, 1.18f, 1.24f, 1.30f, 1.36f};

    /** What beating each rival gives: kind, number. */
    public static final int[][] PRIZES = {
        {CUT, 1}, {BROOM, 1}, {GLASS, 1}, {CUT, 2}, {CUT, 4}, {GLASS, 2}, {BROOM, 2}, {CUT, 3}, {GLASS, 3}, {CUT, 6}, {BROOM, 3}, {CUT, 7},
        {GLASS, 4}, {CUT, 5}, {BROOM, 4}, {CUT, 8}, {GLASS, 5}, {CUT, 9}, {BROOM, 5}, {GLASS, 6}, {CUT, 10}, {BROOM, 6}, {GLASS, 7}, {CUT, 11}};

    public static Cut cut(int pattern, int glass) {
        int[] g = GLASS_COLOURS[glass];
        return new Cut(pattern, g[0], g[1], glass == 7 ? g[1] : g[0]);
    }
}
