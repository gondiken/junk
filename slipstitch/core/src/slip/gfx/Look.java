package slip.gfx;

import slip.sim.U;

/** The cloth and light of one mountain. Colours are 0xRRGGBB. */
public final class Look {
    public String name;
    public int quilt;
    /** Whether lettering on this sky has to be dark. */
    public boolean bright;
    /** Snow threads, the second patch colour, deep snow, seams. */
    public int snow, snow2, deep, seam;
    /** The firm track through the gates. */
    public int track;
    public float patch = 0.3f, thread = 0.16f, seams = 0.5f, sheen = 1;
    public int sun, shade, fog;
    public float haze = 1 / 420f;
    /** Where the sun stands: turn from straight ahead and height, in degrees. */
    public float sunTurn = -38, sunHigh = 34;
    /** Palette for things that stand about, see Props. w above 0 glows by itself. */
    public final int[] things = new int[20];
    public final float[] glow = new float[20];

    static float[] rgb(int c) { return new float[]{(c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f}; }

    float[] sunDir() {
        float a = sunTurn * U.PI / 180, h = sunHigh * U.PI / 180;
        return new float[]{-U.sin(a) * U.cos(h), U.sin(h), U.cos(a) * U.cos(h)};
    }

    private Look things(int firDark, int fir, int firLight, int trunk, int rock, int gate, int gate2, int wood, int roof) {
        int[] t = {snow, firDark, fir, firLight, trunk, rock, gate, gate2, wood, roof, 0xFFD27A, 0xE8803A, 0x2E2A35, 0xF3EBDC, 0xC94A3C, 0x3F7C8C, 0xE9B84A, 0x6B4A6E, 0xFFFFFF, 0x808080};
        System.arraycopy(t, 0, things, 0, 20);
        glow[10] = 0.8f;
        return this;
    }

    private static Look of(String name, int quilt, int snow, int snow2, int deep, int seam, int sun, int shade, int fog) {
        Look l = new Look();
        l.name = name;
        l.quilt = quilt;
        l.snow = snow; l.snow2 = snow2; l.deep = deep; l.seam = seam;
        l.sun = sun; l.shade = shade; l.fog = fog;
        return l;
    }

    private Look sun(float turn, float high, float shine, float patches, float seam, float threads, int firm) {
        track = firm;
        bright = (fog >> 8 & 255) > 150;
        sunTurn = turn; sunHigh = high; sheen = shine; patch = patches; seams = seam; thread = threads;
        return this;
    }

    public static final Look[] ALL = {
        of("Linen Hill", 0, 0xFBF7EE, 0xE4ECF0, 0xEDF3F6, 0xC2A98A, 0xDDD5C8, 0x93ABCB, 0xD5DDDD).sun(33, 34, 1, 0.45f, 0.55f, 0.12f, 0xC9DCEA)
            .things(0x1F4A4C, 0x2F6A62, 0x5A967C, 0x7A5A44, 0x8C93A0, 0xE0482F, 0x2F7FA8, 0xA9764A, 0xC4553D),
        of("Indigo Pass", 4, 0x5B7FC4, 0x4A6CB0, 0x3C5A9C, 0xF2F6FF, 0xDCE8FF, 0x52659E, 0x2F4B88).sun(-24, 40, 0.9f, 0.5f, 0.85f, 0.14f, 0x86A6E6)
            .things(0x16284F, 0x223A6C, 0x3B5C9A, 0x3A2F48, 0x4A5880, 0xFFC247, 0xFF7A5A, 0x8A6248, 0xB04A48),
        of("Rosehip Ridge", 2, 0xFFE3D2, 0xF6BFB4, 0xF3C3C2, 0xC9788A, 0xEBD2B4, 0x9C7FB4, 0xE3A6A4).sun(-18, 26, 1.1f, 0.75f, 0.55f, 0.12f, 0xF0B3A4)
            .things(0x4A3566, 0x6A4480, 0x9A5C92, 0x5A3A48, 0x8A6A90, 0x1F8A8C, 0xE8A83A, 0xA0605A, 0x7A3F6A),
        of("Larchwood", 3, 0xFBF5E6, 0xEBE3CC, 0xF2EBDA, 0xC8923E, 0xDDD6C6, 0x86A2C2, 0xDADFD2).sun(22, 44, 1, 0.55f, 0.6f, 0.12f, 0xE8D49C)
            .things(0xB0632A, 0xDB8F2C, 0xF4C556, 0x6B4A36, 0x8E9298, 0x2E5FA8, 0xC23C6A, 0x8A5E3E, 0x5F7A4C),
        of("Silk Glacier", 1, 0xE9FBF8, 0xC4EDEC, 0xD9F6F4, 0x6CC0C6, 0xE4EAE6, 0x74B4C6, 0xCBE9E6).sun(-34, 38, 2.0f, 0.65f, 0.5f, 0.10f, 0x9ADADB)
            .things(0x14606C, 0x1F8088, 0x54AEA8, 0x5A5A58, 0x6FA0B0, 0xD8327A, 0xF09A3A, 0x7A8A88, 0xD8527A),
        of("Velvet Night", 5, 0xB49AD8, 0x9A7EC6, 0x8E74BC, 0xF4D27A, 0xFFF2EC, 0x6C58A0, 0x6B559A).sun(10, 40, 1.3f, 0.5f, 0.8f, 0.14f, 0xD2BCF2)
            .things(0x2A1F52, 0x3D2E70, 0x62519C, 0x3A2A48, 0x5A4A80, 0xF6C445, 0x5BE0B0, 0x7A5070, 0xC04A7A),
    };
}
