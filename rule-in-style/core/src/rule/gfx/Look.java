package rule.gfx;

/** Colours of the cords. */
public final class Look {
    private Look() { }
    public static final int INK = 0x2A1E34, IVORY = 0xFFF6DC, PAPER = 0xF4E9D0, NIGHT = 0x14303C, STRING = 0x4C7480, GOLD = 0xF6B828, RED = 0xD93A2A, GREEN = 0x4E8F42, BLUE = 0x2A6FD0, SOFT = 0x6E5A6A, WOOD = 0x8A5A34, STEEL = 0x5C5470;
    /** Peoples: first and second ply, tips, pale; then the ground of their land and its second row. */
    public static final int[][] TEAM = {
        {0xE23A1A, 0xFF7A4A, 0xFFF0DC, 0xF6B49A, 0xE69C7E, 0xEFB095},
        {0xB86A00, 0xF5B21E, 0x5A2E0E, 0xF6DA94, 0xEBC96C, 0xF4DA8C},
        {0xFFFBF0, 0xD9CDB8, 0x2A2436, 0xF2EADA, 0xD9CFBC, 0xE8E0D0},
        {0x00706A, 0x18B39C, 0xF2C230, 0xA6DCCB, 0x82C6B0, 0x9CD6C2},
        {0x34365E, 0x6A72AC, 0xC4CEF4, 0xB4B8D8, 0x9C9CC4, 0xB2B2D4},
        {0x9E1270, 0xE04AAA, 0x18A9A0, 0xEDB4D6, 0xDA8FBC, 0xE8AACE},
    };
    /** Each country: open land and its second row, sand, bank of the water, water, deep water, bare strings' ground. */
    public static final int[][] LAND = {
        {0x9CC183, 0xAACB90, 0xE0C690, 0xF2E6CC, 0x3F8DB4, 0x24648E, 0x14303C},
        {0x7FAE86, 0x90BA92, 0xD2BE92, 0xE8DCC2, 0x3A7F9E, 0x205A78, 0x1C2A3A},
        {0xB9BD84, 0xC7C993, 0xDDBE8C, 0xF0E2C6, 0x4C8CC0, 0x2C6296, 0x2A2A44},
        {0x8CC79A, 0x9CD2A6, 0xE6CE9A, 0xF6ECD4, 0x2F94B8, 0x1B6A92, 0x12323E},
        {0xAECF7E, 0xBCD98C, 0xF0D79C, 0xFFF2D8, 0x26A0AE, 0x147488, 0x10323A},
        {0xE2B874, 0xEBC586, 0xE8C98C, 0xF8E4C0, 0x3C8EA6, 0x226478, 0x3A2230},
    };
    /** Nobody's things. */
    public static final int[] PLAIN = {0x7A6A74, 0xA8939C, 0xFFF6DC, 0xC8B8BC, 0xB0A0A0, 0xC0B0B0};
    public static int abgr(int rgb, float alpha) { return rgb >> 16 & 255 | rgb & 0xFF00 | (rgb & 255) << 16 | Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24; }
    public static int mix(int a, int b, float k) {
        int r = 0;
        for (int s = 0; s < 24; s += 8) r |= Math.max(0, Math.min(255, Math.round((a >> s & 255) * (1 - k) + (b >> s & 255) * k))) << s;
        return r;
    }
}
