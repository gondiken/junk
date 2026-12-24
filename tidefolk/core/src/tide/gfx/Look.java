package tide.gfx;

/** Light and colour of a shore. */
public final class Look {
    public final float sx, sy, sz, sunK, skyK, deepK, caustic, ripple;
    public final int sun, sky, bounce, deep, sandA, sandB, top, low;

    /** top and low colour the water behind the menus. */
    Look(float sx, float sy, float sz, int sun, float sunK, int sky, int bounce, float skyK, int deep, float deepK, float caustic, int sandA, int sandB, float ripple, int top, int low) {
        float l = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
        this.sx = sx / l; this.sy = sy / l; this.sz = sz / l;
        this.sun = sun; this.sunK = sunK; this.sky = sky; this.bounce = bounce; this.skyK = skyK; this.deep = deep; this.deepK = deepK;
        this.caustic = caustic; this.sandA = sandA; this.sandB = sandB; this.ripple = ripple; this.top = top; this.low = low;
    }

    /** Even, friendly light for pictures of single creatures. */
    static final Look STUDIO = new Look(-0.45f, 0.75f, 0.8f, 0xFFF6E8, 0.62f, 0xDDF1F5, 0xB9B0A8, 0.6f, 0, 0, 0, 0, 0, 0, 0, 0);

    public static final Look[] ALL = {
        // Morning Cove, Shell Flats, Kelp Hollow, Basalt Steps, Mangrove Roots, Old Harbour, Moonlit Lagoon, Ice Edge
        new Look(-0.5f, 1, 0.45f, 0xFFF0CC, 0.68f, 0xBFEFF0, 0xC9A97E, 0.52f, 0x1F8F9C, 0.92f, 0.85f, 0xF2D7A2, 0xE3BC86, 1, 0x5CC9C6, 0x1C7F95),
        new Look(-0.4f, 1, 0.35f, 0xFFF6E2, 0.5f, 0xC9E8F5, 0xE2C4B8, 0.5f, 0x3A9CC0, 0.9f, 0.8f, 0xF6E9DA, 0xEFCFC2, 0.8f, 0x7FCBE0, 0x3B8DB8),
        new Look(-0.6f, 1, 0.3f, 0xE9F7B0, 0.66f, 0x9FDCB4, 0x6F8F5A, 0.5f, 0x145C50, 0.95f, 0.95f, 0xB9C68C, 0x8FA96F, 0.7f, 0x4FA883, 0x14594E),
        new Look(-0.7f, 1, 0.5f, 0xFFE3C2, 0.72f, 0x9CC4DA, 0x5F6A7A, 0.55f, 0x1C3F5C, 0.95f, 0.8f, 0x8791A0, 0x6B7688, 0.5f, 0x5A8FB0, 0x1E3E5B),
        new Look(-0.5f, 1, 0.2f, 0xFFD79A, 0.7f, 0xC6D6A2, 0x8A6A4A, 0.5f, 0x4A4A2A, 0.93f, 0.7f, 0xC9A878, 0xA58358, 0.8f, 0x9DAA6A, 0x4C5230),
        new Look(-0.8f, 0.9f, 0.4f, 0xFFC79A, 0.76f, 0xA9C3D9, 0x8C7466, 0.5f, 0x2C5468, 0.92f, 0.65f, 0xBDAF9A, 0x9A8E80, 0.9f, 0xE0A484, 0x35586E),
        new Look(-0.4f, 1, 0.5f, 0xA8C4FF, 0.62f, 0x7C93E0, 0x40508F, 0.56f, 0x111C4A, 0.96f, 1.0f, 0x7C86C2, 0x5E6BAE, 0.9f, 0x4256A8, 0x121C4C),
        new Look(-0.6f, 0.9f, 0.5f, 0xFFF4EA, 0.5f, 0xD5EEFA, 0xA9C4DA, 0.58f, 0x4F9CC2, 0.9f, 0.7f, 0xDCE9F1, 0xB9D3E3, 0.6f, 0xA9DDEE, 0x4C95BC),
    };
}
