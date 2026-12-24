package slip.game;

import slip.gfx.Outfit;
import slip.sim.Course;
import slip.sim.Race;
import slip.sim.Rival;
import slip.sim.U;

/** Six mountains with six races each, every one a little harder than the last. */
public final class Journey {
    private Journey() { }

    public static final int MOUNTAINS = 6, EACH = 6, RACES = MOUNTAINS * EACH;
    public static final int PACK = 0, TWIN = 1, WOODS = 2, JUMPS = 3;
    private static final int[][] KIND = {
        {PACK, TWIN, JUMPS, PACK, WOODS, PACK}, {PACK, WOODS, TWIN, JUMPS, PACK, TWIN}, {JUMPS, PACK, TWIN, WOODS, PACK, JUMPS},
        {WOODS, PACK, WOODS, TWIN, JUMPS, WOODS}, {TWIN, PACK, JUMPS, TWIN, WOODS, PACK}, {PACK, JUMPS, WOODS, TWIN, JUMPS, PACK}};

    public static int kind(int r) { return KIND[r / EACH][r % EACH]; }

    /**
     * What lies between the gates of each race: L log, R ramp, P fast pad, B springy button, I rail, S stream, O rolling ball of
     * wool, G penguins, M swinging pompom. Something new comes along every few races.
     */
    private static final String[] PLAN = {
        "PLRPLR.L", "PLRPL", "BPLRB", "ILPIRL", "LBPRLI", "RILBPLR",
        "OPLRO", "LOIBL", "OPRLO", "OLIBOP", "SPLRSI", "SOLPR",
        "GRPLG", "SGIRLP", "GLPOR", "BGLSI", "RGOLPSI", "GSBPL",
        "MPLRM", "LMISRO", "MGLBPO", "MLRPO", "BMLSPG", "OMILGR",
        "LSPRLO", "GLMIPSOL", "MOBLSP", "SLRPM", "LGOIMLB", "OLSRMGPL",
        "LOLMPSRG", "GMBSLP", "LMOLGSI", "MLOPSL", "OSLBMLG", "LGMROSILPMB"};

    public static Course.Spec spec(int r) {
        int m = r / EACH, k = kind(r);
        float t = r / (RACES - 1f);
        Course.Spec s = new Course.Spec();
        s.seed = 101 + r * 13;
        s.plan = PLAN[r];
        s.slope = 18.5f + 2.5f * t;
        s.steep = 1.6f + 2.2f * t;
        s.bend = 21 + 8 * t;
        s.length = 1120 + 560 * t;
        s.width = 16 - 1.5f * t;
        s.gateEvery = 66 - 6 * t;
        s.swing = 5.2f + 2.6f * t;
        s.gateWide = 8.2f - 1.8f * t;
        s.trees = new float[]{0.7f, 0.6f, 0.7f, 1.0f, 0.5f, 0.7f}[m];
        s.islands = 0.15f + 0.25f * t;
        s.bumps = 0.25f;
        if (m == 4) s.ice = 0.7f;
        if (m == 3) s.gully = 0.35f;
        if (m == 2) s.gully = 0.5f;
        switch (k) {
            case TWIN:
                s.twin = true;
                s.length = 1000 + 400 * t;
                s.bend = 7;
                s.width = 19.5f;
                s.gateEvery = 62 - 4 * t;
                s.swing = 4.2f + 1.0f * t;
                s.gateWide = 6.2f - 0.8f * t;
                s.islands = 0;
                break;
            case WOODS:
                s.trees = 1;
                s.islands = 0.9f + 0.7f * t;
                s.powder = 0.12f;
                s.width = 20;
                s.gateEvery = 68;
                s.swing = 7.5f;
                s.length *= 0.95f;
                break;
            case JUMPS:
                s.jumps = 4 + r / 16;
                s.rollers = 0.5f;
                s.gully = Math.max(s.gully, 0.45f);
                s.bend *= 0.75f;
                break;
            default:
        }
        return s;
    }

    /** The slope for going down as one likes: long, wide, nobody else, and full of things to play with. */
    public static Course.Spec free(int m) {
        Course.Spec s = new Course.Spec();
        s.seed = 900 + m * 7;
        s.plan = new String[]{"RPLBI", "RBOPIL", "BRSIPR", "OBRLIS", "GRPBSI", "RMBIPOG"}[m];
        s.length = 3000;
        s.slope = 18;
        s.steep = 2.4f;
        s.bend = 24;
        s.width = 19;
        s.gateEvery = 0;
        s.trees = new float[]{0.7f, 0.6f, 0.7f, 1.0f, 0.5f, 0.7f}[m];
        s.islands = m == 3 ? 1.0f : 0.5f;
        s.jumps = 6;
        s.gully = 0.3f;
        s.rollers = 0.3f;
        s.powder = m == 3 ? 0.1f : 0;
        return s;
    }

    /** level: 0 gentle, 1 even, 2 keen. */
    public static Rival[] rivals(int r, float level) {
        float best = skill(r, level);
        int n = kind(r) == TWIN ? 1 : kind(r) == WOODS ? 3 : 5;
        Rival[] v = new Rival[n];
        for (int i = 0; i < n; i++) v[i] = new Rival(Math.max(-1.6f, best - i * (0.11f + 0.03f * (i & 1))), 40 + r * 7 + i * 3);
        if (r < 9) v[0].chase = true;
        // In the first two races the whole field stays in sight, however someone finds their feet.
        if (r < 2) for (Rival q : v) { q.chase = true; q.wait = r == 0 ? 3 : 1.4f; }
        return v;
    }

    /** How good the best rival is, up to 1. */
    static float skill(int r, float level) {
        float t = r / (RACES - 1f), step = (r % EACH) / (EACH - 1f) * 0.10f - 0.05f;
        return Math.min(1, 0.16f + (r == 0 ? -0.55f : r == 1 ? -0.05f : r == 2 ? -0.15f : r == 5 || r == 8 ? 0.14f : 0) + 0.08f * U.sat((r - 4) / 6f) + 0.68f * t - (kind(r) == TWIN ? 0.06f : 0.16f) * Math.max(0, 3 - r) + step + (level - 1) * 0.22f - (kind(r) == TWIN ? -0.06f : 0.08f));
    }

    /** The eight others one meets, each always dressed the same. */
    private static final int[][] CAST = {
        // jacket, second, motif, trousers, hat, hat second, hat motif, hat shape, skis, thread
        {0x2F7FB8, 0xF8F1E0, 10, 0xE9E2D2, 0x2F7FB8, 0xF8F1E0, 3, Outfit.TASSEL, 0x2F7FB8, 0x2B86D0},
        {0xF0B52E, 0x35303C, 5, 0x35303C, 0x35303C, 0xF0B52E, 1, Outfit.HELMET, 0xF0B52E, 0xF0AE1C},
        {0x3D8B57, 0xF2E6C2, 3, 0x6B4A36, 0xF2E6C2, 0x3D8B57, 6, Outfit.BEANIE, 0x3D8B57, 0x37A05A},
        {0x7D55A8, 0xF2A5B4, 4, 0x3B2F5C, 0xF2A5B4, 0x7D55A8, 7, Outfit.BEANIE, 0xF2A5B4, 0x9A62D0},
        {0xF4EFE4, 0x23304E, 2, 0x23304E, 0x9A6A44, 0xF1E0C4, 0, Outfit.FLAPS, 0xF4EFE4, 0x33425F},
        {0xE8752A, 0xFFF1D8, 9, 0x2D6E78, 0x2D6E78, 0xFFF1D8, 3, Outfit.TASSEL, 0xE8752A, 0xF07A24},
        {0x23888E, 0xF6D27C, 6, 0x23304E, 0xF6D27C, 0x23888E, 0, Outfit.HELMET, 0x23888E, 0x17A0A4},
        {0xD94F86, 0xFFF3EA, 8, 0xF6EDE0, 0xFFF3EA, 0xD94F86, 5, Outfit.BEANIE, 0xD94F86, 0xE84A8C}};
    private static final int[] SKIN = {0xF0C8A8, 0xC98F66, 0x8A5A3E, 0xE4B48E, 0xB57A52, 0xF2CDB0, 0x6E4630, 0xD9A67E};
    private static final int[] HAIR = {0xD9A441, 0x4A2E22, 0x2A2024, 0xB4552C, 0x33242A, 0xC8752E, 0x241C22, 0x6B3F28};

    public static Outfit rival(int r, int i) {
        int k = (r * 3 + i + (r / 2)) % 8;
        int[] c = CAST[k];
        Outfit o = new Outfit();
        o.set(Outfit.JACKET, c[0], c[1], c[2]).set(Outfit.COLLAR, c[1], c[0], 0).set(Outfit.TROUSERS, c[3], c[1], 0).set(Outfit.MITTS, c[4], c[0], 0);
        o.set(Outfit.HAT, c[4], c[5], c[6]).set(Outfit.POM, c[5], c[5], 0).set(Outfit.SKI, c[8], c[1], c[2] % 4).set(Outfit.FACE, SKIN[k], HAIR[k], 0);
        o.set(Outfit.SCARF, c[5], c[0], 3).set(Outfit.LENS, 0x2B3550, new int[]{0x9AD0E6, 0xF4A65A, 0xE58A92, 0xBFE0A0}[k % 4], 0);
        o.hat = c[7];
        o.scarf = k % 3 != 1;
        if (o.scarf) o.set(Outfit.COLLAR, c[5], c[0], 3);
        o.thread(c[9]);
        return o;
    }
}
