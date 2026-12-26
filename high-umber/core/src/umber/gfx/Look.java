package umber.gfx;

/** The paints and the kind of rock of each place. */
public final class Look {
    /** Rock from deep shade to full light, and two rarer paints streaked into it. */
    public int[] rock;
    public int rareA, rareB;
    /** Holds from shade to light. */
    public int[] hold;
    /** Holds that are only a crust. */
    public int[] crust = {0x4A1620, 0xA2382E, 0xE0694A, 0xFBB492};
    /** Sky from the top down to the horizon, its clouds, and the far land from back to front. */
    public int[] sky, land;
    public int cloud, sun, haze;
    /** Where the sun stands behind the land: 0 to 1 across and up. */
    public float sunX = 0.3f, sunY = 0.6f;
    public int[] grass, bloom;
    /** The size of a slab of rock, how far its bedding leans, how rounded it is, how much it is banded. */
    public float slabW = 0.95f, slabH = 1.1f, lean = 0.2f, round = 0.3f, bands = 0, crack = 0.5f;
    /** The way the knife runs over the rock, and how much it strays from slab to slab. */
    public float grain = 1.2f, stray = 0.55f;
    /** Sea instead of a valley. */
    public boolean sea, night;
    public float lampX = -0.52f, lampY = 0.6f, gleam = 0.55f;
    public float[] warm = {1f, 0.95f, 0.82f}, cool = {1f, 0.95f, 0.8f};

    public static final int COUNT = 9;
    private static final Look[] ALL = {quarry(), slate(), dunes(), gorge(), chalk(), night(), crumble(), pass(), falls()};

    public static Look of(int place) { return ALL[Math.max(0, Math.min(COUNT - 1, place))]; }

    /** A quarry in the morning: burnt orange stone, a teal sky. */
    private static Look quarry() {
        Look l = new Look();
        l.rock = new int[]{0x452645, 0x7C3B45, 0xA65640, 0xBE704A, 0xCF8A5C};
        l.rareA = 0x6E4468;
        l.rareB = 0xD39A62;
        l.hold = new int[]{0x4A2A3A, 0xB08A78, 0xF2DFC0, 0xFFF6E2};
        l.sky = new int[]{0x1F6E86, 0x3F97A3, 0x86C2B8, 0xF1DDA9};
        l.cloud = 0xFBEBD0;
        l.sun = 0xFFF1C4;
        l.haze = 0xE9CF9F;
        l.land = new int[]{0x7FA9A6, 0x5F8A86, 0x54705A, 0x3E5538};
        l.grass = new int[]{0x26361F, 0x4B6428, 0x7E8E34, 0xB9B04C};
        l.bloom = new int[]{0xF4C542, 0xE8E3D0};
        l.grain = 1.35f;
        l.stray = 0.4f;
        l.crack = 0.3f;
        return l;
    }

    /** Blue slate over a grey-green lake. */
    private static Look slate() {
        Look l = new Look();
        l.rock = new int[]{0x141E33, 0x24395A, 0x375478, 0x55769A, 0x7C9AB4};
        l.rareA = 0x5A4A7A;
        l.rareB = 0x3F8A8C;
        l.hold = new int[]{0x2A2440, 0xA8876A, 0xF6D9A2, 0xFFF3D2};
        l.sky = new int[]{0xB9C7C4, 0xD5D6C6, 0xEBDDC0, 0xF6CFA0};
        l.cloud = 0xF7F1E2;
        l.sun = 0xFFE9BD;
        l.haze = 0xDCD8C6;
        l.land = new int[]{0x9DB3B8, 0x74929E, 0x4E7174, 0x2F4F4C};
        l.grass = new int[]{0x172B2A, 0x2F5148, 0x5E7E55, 0x9FA860};
        l.bloom = new int[]{0xC98BC0, 0xF1E6D6};
        l.slabW = 1.25f;
        l.slabH = 0.42f;
        l.lean = 0.42f;
        l.round = 0.08f;
        l.crack = 0.75f;
        l.sea = true;
        l.grain = 0.05f;
        l.stray = 0.3f;
        return l;
    }

    /** Crimson sandstone in long rounded bands, late afternoon. */
    private static Look dunes() {
        Look l = new Look();
        l.rock = new int[]{0x35102E, 0x6E1B33, 0xA02C36, 0xC24A3C, 0xDB7350};
        l.rareA = 0x5E2A5C;
        l.rareB = 0xE09A5A;
        l.hold = new int[]{0x3E2036, 0xB58E6E, 0xF5E3B4, 0xFFF8DE};
        l.sky = new int[]{0xE0A24A, 0xEDB65C, 0xF5CF86, 0xF9E6BD};
        l.cloud = 0xFFF0CC;
        l.sun = 0xFFFBE4;
        l.haze = 0xF1C98A;
        l.land = new int[]{0xD79A6A, 0xB56A58, 0x8C4452, 0x5B2B45};
        l.grass = new int[]{0x3C2A2C, 0x6E5A34, 0xA48B45, 0xD6BE6E};
        l.bloom = new int[]{0xF06A4A, 0xFBE7B0};
        l.slabW = 2.1f;
        l.slabH = 0.62f;
        l.lean = -0.08f;
        l.round = 0.9f;
        l.grain = 0.05f;
        l.stray = 0.25f;
        l.bands = 0.8f;
        l.crack = 0.35f;
        return l;
    }

    /** A wet green gorge. */
    private static Look gorge() {
        Look l = new Look();
        l.rock = new int[]{0x0F2A2C, 0x1C4A42, 0x2F6B52, 0x558A5C, 0x8BA868};
        l.rareA = 0x2A5A78;
        l.rareB = 0xA8A04A;
        l.hold = new int[]{0x2B2A3C, 0xB07F68, 0xF7D8B8, 0xFFF2E0};
        l.sky = new int[]{0x4E8F8A, 0x86B79E, 0xC0D3A6, 0xF0E6B4};
        l.cloud = 0xF3F2D6;
        l.sun = 0xFFF8D0;
        l.haze = 0xCFDDB0;
        l.land = new int[]{0x92B79A, 0x639A7C, 0x3B755C, 0x1F4D41};
        l.grass = new int[]{0x0E2E26, 0x246045, 0x5B9A46, 0xB4CB55};
        l.bloom = new int[]{0xF7F3E4, 0xF08FA2};
        l.slabW = 0.7f;
        l.slabH = 1.7f;
        l.grain = 1.5f;
        l.stray = 0.4f;
        l.lean = 0.05f;
        l.round = 0.55f;
        return l;
    }

    /** White cliffs above a deep blue sea; here the holds are the dark, warm ones. */
    private static Look chalk() {
        Look l = new Look();
        l.rock = new int[]{0x5C6A94, 0x8E9DBB, 0xBFC8CF, 0xDEDCCF, 0xF3EBD6};
        l.rareA = 0xD9B79A;
        l.rareB = 0x9FC0C6;
        l.hold = new int[]{0x35204A, 0x7E2B3C, 0xC2452F, 0xF08A4A};
        l.sky = new int[]{0x2C6FB0, 0x4F93C4, 0x8DBCD2, 0xCFE0D8};
        l.cloud = 0xFFFDF4;
        l.sun = 0xFFFFF0;
        l.haze = 0xC4D9DC;
        l.land = new int[]{0x6FA3C4, 0x3F7FAE, 0x2A6398, 0x1C4A7E};
        l.grass = new int[]{0x2A4A2E, 0x55803C, 0x93AE4A, 0xD8D77A};
        l.bloom = new int[]{0xE8485A, 0xF7C64A};
        l.slabW = 1.0f;
        l.slabH = 0.75f;
        l.grain = 0.35f;
        l.stray = 0.5f;
        l.lean = 0.12f;
        l.round = 0.25f;
        l.sea = true;
        return l;
    }

    /** Mustard earth pillars in a hot haze: some of it is hardly more than dried mud. */
    private static Look crumble() {
        Look l = new Look();
        l.rock = new int[]{0x7A5430, 0x9C7032, 0xBC8C36, 0xD0A448, 0xE0BE6A};
        l.rareA = 0xAE7A5C;
        l.rareB = 0xE9DCA0;
        l.hold = new int[]{0x1B1236, 0x382B70, 0x6656B4, 0xC2B6F4};
        l.sky = new int[]{0x7E6FA6, 0xAD8DB2, 0xDDAFA8, 0xF6D3A4};
        l.cloud = 0xFBE4CC;
        l.sun = 0xFFF6D6;
        l.haze = 0xEBC6A6;
        l.land = new int[]{0xB98FA0, 0xA06E7C, 0x85505A, 0x5E3540};
        l.grass = new int[]{0x3E3A24, 0x6C6C34, 0x9C9A4C, 0xCFCB80};
        l.bloom = new int[]{0xB45FC0, 0xFFF1C8};
        l.slabW = 0.62f;
        l.slabH = 0.55f;
        l.lean = 0.02f;
        l.round = 0.45f;
        l.crack = 0.8f;
        l.bands = 0.5f;
        l.grain = 0.2f;
        l.stray = 0.35f;
        return l;
    }

    /** Rose rock at a high pass, lilac morning, strips of cloth in the wind. */
    private static Look pass() {
        Look l = new Look();
        l.rock = new int[]{0x46213F, 0x7F3A57, 0xB4606F, 0xD48E88, 0xEBBBA6};
        l.rareA = 0x7E5C94;
        l.rareB = 0xF0CFA0;
        l.hold = new int[]{0x0C2234, 0x17566A, 0xBFEDE0, 0xF6FFF8};
        l.sky = new int[]{0x8FA6D8, 0xB6BEE2, 0xE0CFE0, 0xFBE3D2};
        l.cloud = 0xFFFFFF;
        l.sun = 0xFFF9E6;
        l.haze = 0xE6DAEA;
        l.land = new int[]{0xE9EDF6, 0xB2BCDC, 0x8088B4, 0x565A86};
        l.grass = new int[]{0x2E3A3A, 0x547060, 0x8BA57C, 0xCBD6A0};
        l.bloom = new int[]{0xF7E36A, 0xFFFFFF};
        l.slabW = 0.8f;
        l.slabH = 1.5f;
        l.lean = 0.55f;
        l.round = 0.12f;
        l.crack = 0.55f;
        l.grain = 0.95f;
        l.stray = 0.35f;
        return l;
    }

    /** Black basalt behind falling water. */
    private static Look falls() {
        Look l = new Look();
        l.rock = new int[]{0x0F161C, 0x1E2B32, 0x32464B, 0x506A69, 0x86A09A};
        l.rareA = 0x4E6E34;
        l.rareB = 0x8A5A3C;
        l.hold = new int[]{0x3A1C12, 0xB4602A, 0xF8B94C, 0xFFEBA8};
        l.crust = new int[]{0x3E1A2A, 0xA04A5A, 0xE79A98, 0xFFD9CC};
        l.sky = new int[]{0x5E8C96, 0x92B4B2, 0xC8D4C4, 0xF4E0C2};
        l.cloud = 0xFAF6EA;
        l.sun = 0xFFF6DA;
        l.haze = 0xD2DED6;
        l.land = new int[]{0x9CBCB8, 0x6C9890, 0x3F6E5E, 0x234A3C};
        l.grass = new int[]{0x12301F, 0x2A5E30, 0x5C9434, 0xAECB4E};
        l.bloom = new int[]{0xFFFFFF, 0xF2A0B8};
        l.slabW = 0.42f;
        l.slabH = 2.3f;
        l.lean = 0.02f;
        l.round = 0.3f;
        l.crack = 0.7f;
        l.grain = 1.57f;
        l.stray = 0.15f;
        l.gleam = 0.8f;
        return l;
    }

    /** Violet granite under a big moon. */
    private static Look night() {
        Look l = new Look();
        l.rock = new int[]{0x120F2C, 0x251F52, 0x3E3478, 0x5E539A, 0x8B84BE};
        l.rareA = 0x1F5078;
        l.rareB = 0x8A4A86;
        l.hold = new int[]{0x1D1740, 0x8C7AA0, 0xF1E6C8, 0xFFFBE8};
        l.sky = new int[]{0x0C1236, 0x18245A, 0x2F4180, 0x6A78A8};
        l.cloud = 0x8E9AC8;
        l.sun = 0xFFF6D8;
        l.haze = 0x5A6699;
        l.land = new int[]{0x4A5890, 0x34407A, 0x222C5E, 0x141A40};
        l.grass = new int[]{0x0E1530, 0x1F3550, 0x3E6470, 0x86A894};
        l.bloom = new int[]{0xF3E9B8, 0xB59AE0};
        l.slabW = 0.85f;
        l.slabH = 0.95f;
        l.lean = 0.3f;
        l.round = 0.2f;
        l.night = true;
        l.sunX = 0.68f;
        l.sunY = 0.78f;
        l.warm = new float[]{0.86f, 0.92f, 1.08f};
        return l;
    }
}
