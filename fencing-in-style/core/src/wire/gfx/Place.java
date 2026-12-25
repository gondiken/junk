package wire.gfx;

/** One of the rooms: its wall, wood and light. Colours are as seen, light in plain numbers. */
public final class Place {
    public final int wall, wood, light, shade; public final float lx, ly, lz, bright, dim; /** A window's light on the wall: middle, height and strength. */ public final float wx, wy, ws;
    Place(int wall, int wood, int light, int shade, float lx, float ly, float lz, float bright, float dim, float wx, float wy, float ws) { this.wall = wall; this.wood = wood; this.light = light; this.shade = shade; this.lx = lx; this.ly = ly; this.lz = lz; this.bright = bright; this.dim = dim; this.wx = wx; this.wy = wy; this.ws = ws; }
    public static final Place[] ALL = {
        new Place(0xe6d5ad, 0xc98a52, 0xfff0d2, 0x8d8398, -2.4f, 3.9f, 4.4f, 1.12f, 0.40f, 1.4f, 1.5f, 0.50f), // studio
        new Place(0xb4cbc6, 0xd9b27e, 0xfff4e0, 0x6f8496, -1.6f, 4.4f, 4.0f, 1.16f, 0.44f, -1.6f, 1.6f, 0.35f), // kitchen
        new Place(0xefe3cf, 0xa5b4ae, 0xffdcae, 0x7f8fb4, -3.8f, 3.2f, 4.6f, 1.18f, 0.44f, 0, 0, 0), // harbour, evening
        new Place(0xdb9a6a, 0xb06a44, 0xffe9c4, 0x7d5560, 1.8f, 4.0f, 4.2f, 1.20f, 0.38f, 0, 0, 0), // fair
        new Place(0x7f8fb0, 0x8a6a58, 0xffd79a, 0x3d4a78, -1.2f, 2.9f, 3.2f, 1.45f, 0.34f, 0, 0, 0), // night
        new Place(0xc3c79d, 0x9c5a3c, 0xfff1cc, 0x6a7a6a, -2.0f, 4.2f, 4.2f, 1.18f, 0.42f, 1.8f, 1.7f, 0.4f), // palace
    };
}
