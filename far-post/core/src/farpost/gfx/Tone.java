package farpost.gfx;

import farpost.U;

/** The handful of pigments one ground is made of, and the floor they lie on. */
public final class Tone {
    /** The bare floor, the powder in the air high up and low down, the pitch in two shades, its lines, and writing. */
    public int paper, sky, sky2, grassA, grassB, line = 0xFFFDF6, ink = 0x2A2433;
    /** Colours for people, houses and everything else. */
    public int[] pigment;
    public boolean dark;

    private static Tone of(boolean dark, int paper, int sky, int sky2, int grassA, int grassB, int... pigment) {
        Tone t = new Tone(); t.dark = dark; t.paper = paper; t.sky = sky; t.sky2 = sky2; t.grassA = grassA; t.grassB = grassB; t.pigment = pigment;
        if (dark) t.ink = 0xFFF8EA;
        return t;
    }

    static final Tone[] ALL = {
        of(false, 0xFBF6EC, 0x7CD3E4, 0xFFE6C0, 0x3CC494, 0x8ADB78, 0x17A3B8, 0xFF7350, 0xFFC52E, 0x2B6FD8, 0xF59AA4, 0x7F57C8),
        of(false, 0xFCF7EA, 0x92DAF0, 0xFDE8CC, 0x4EC46E, 0xA0DC58, 0xEA3E48, 0xFF9428, 0xFFCE34, 0x2FA7A0, 0xF08FB4, 0x7A5CD0),
        of(false, 0xF9F8F2, 0x74C6F8, 0xD6ECF4, 0x5CCB62, 0xB6E64E, 0xF2433E, 0xFFB91E, 0x2B7FE8, 0x9A48C8, 0x18B0A0, 0xFF7FA8),
        of(false, 0xFCF1E3, 0xF7BC8C, 0xFFDDA0, 0x8CBE44, 0xC4D850, 0xD0452C, 0xF7892A, 0x7A4BA8, 0x3E70B8, 0xFFC247, 0xB06A54),
        of(false, 0xFFF4DE, 0xFFCB74, 0xFFA788, 0x44BE8C, 0x96D66A, 0xEE8F26, 0xF9C340, 0x149E9E, 0xDC4530, 0x9148B4, 0xF7B088),
        of(false, 0xFFEEE8, 0xB79AF0, 0xFF9AA6, 0x2EB6A8, 0x6AD6B2, 0x7657D8, 0xFF5F82, 0xFFAC34, 0x3B6BE4, 0x32B9C6, 0xD85CC0),
        of(true, 0x252B5C, 0x3F56B4, 0x3E9FB4, 0x2C86A4, 0x45A6B8, 0x6B8CF0, 0x49CFC4, 0xE9EEFF, 0xC278EA, 0xFF8A78, 0xFFD162),
        of(true, 0x2D2150, 0x5A3FAA, 0xB04A9A, 0x2BA260, 0x64C25C, 0xFFB02E, 0xFF5C9A, 0x3EC6E2, 0x8D6EFF, 0xFFE272, 0xFF7A40)};

    static void hsv(int c, float[] o) {
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f, hi = Math.max(r, Math.max(g, b)), lo = Math.min(r, Math.min(g, b)), d = hi - lo;
        float h = d < 1e-4f ? 0 : hi == r ? (g - b) / d : hi == g ? 2 + (b - r) / d : 4 + (r - g) / d;
        o[0] = (h < 0 ? h + 6 : h) / 6; o[1] = hi < 1e-4f ? 0 : d / hi; o[2] = hi;
    }
    private final float[] p = new float[3], q = new float[3];

    /** What a thing of this colour is made of here: the nearest pigment, keeping how light or dark it was. */
    int lay(int c) {
        hsv(c, p);
        int best;
        if (p[1] < 0.20f) best = U.mix(c, p[2] > 0.6f ? 0xFFFDF8 : pigment[3], p[2] > 0.6f ? 0.35f : 0.45f);
        else {
            float least = 9; best = c;
            for (int k : pigment) { hsv(k, q); float d = Math.abs(p[0] - q[0]); d = Math.min(d, 1 - d) + 0.12f * Math.abs(p[2] - q[2]); if (d < least) { least = d; best = k; } }
            // Greens stay green: trees and hills are nobody's team.
            boolean green = p[0] > 0.17f && p[0] < 0.47f;
            if (green) best = p[0] < 0.27f ? U.mix(grassB, 0xD8E24A, 0.25f) : U.mix(grassA, grassB, p[2]);
            float l = U.clamp((U.luma(c) - 0.45f) * 0.9f, -0.42f, 0.42f);
            best = U.mix(best, l > 0 ? 0xFFF9EC : 0x3A2A5C, Math.abs(l));
            best = U.mix(c, best, 0.80f);
        }
        return dark ? U.mix(best, paper, 0.30f) : best;
    }
}
