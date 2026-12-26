package farpost.gfx;

import farpost.U;

/** What someone looks like. */
public final class Look {
    public static final int[] SKIN = {0xF7D9C0, 0xEDC2A0, 0xD9A47E, 0xB98058, 0x8E5E40, 0x5F3E2C};
    public static final int[] HAIR = {0x241D1C, 0x4B3023, 0x7C5232, 0xC99A55, 0xA84F2C, 0xB9B4AE, 0x3A4A72};
    public static final int PATTERNS = 9;
    public int skin = 2, hair = 0, hairColor = 0;
    public int shirt = 0xF2EBDD, shirt2 = 0x2E6E5E, shorts = 0x1F2A44, socks = 0xF2EBDD, trim = 0xF0A53A, boots = 0x24262E, boots2 = 0xF0A53A, gloves = 0xF4F1E8, gloves2 = 0xE4683F;
    public int pattern, number = 10;
    /** Shape of the face, 0 to 2. */
    public int face;
    public boolean keeper, beard;

    public Look copy() {
        Look l = new Look();
        l.skin = skin; l.hair = hair; l.hairColor = hairColor; l.shirt = shirt; l.shirt2 = shirt2; l.shorts = shorts; l.socks = socks; l.trim = trim; l.boots = boots; l.boots2 = boots2; l.face = face; l.beard = beard;
        l.gloves = gloves; l.gloves2 = gloves2; l.pattern = pattern; l.number = number; l.keeper = keeper;
        return l;
    }

    private static void set(float[] s, int i, int c) { s[i * 4] = (c >> 16 & 255) / 255f; s[i * 4 + 1] = (c >> 8 & 255) / 255f; s[i * 4 + 2] = (c & 255) / 255f; s[i * 4 + 3] = 1; }

    void slots(float[] s) {
        int sk = SKIN[skin % SKIN.length], hc = HAIR[hairColor % HAIR.length];
        set(s, Figure.SKIN, sk); set(s, Figure.HAIR, hair == 7 ? U.mix(hc, sk, 0.45f) : hc); set(s, Figure.SHIRT, shirt); set(s, Figure.TRIM, trim); set(s, Figure.SHORTS, shorts); set(s, Figure.SOCKS, socks);
        set(s, Figure.BOOTS, boots); set(s, Figure.SOLE, U.mix(boots, U.luma(boots) > 0.5f ? 0x20222A : 0xFFFFFF, 0.35f)); set(s, Figure.DARK, 0x2A2020); set(s, Figure.SLEEVE, pattern == 5 ? shirt2 : shirt);
        set(s, Figure.GLOVE, gloves); set(s, Figure.GLOVE2, gloves2); set(s, Figure.EYE, 0xF8F5F0); set(s, Figure.LACE, U.luma(boots) > 0.55f ? boots2 : 0xF1EEE6); set(s, Figure.BOOT2, boots2); set(s, Figure.BROW, U.mix(hc, 0x1A1210, 0.35f));
    }

    /** The pigment of one part of the clothes; any picks among the colours of a pattern. */
    int of(int slot, float any) {
        switch (slot) {
            case Figure.SHIRT: case Figure.SLEEVE: return pattern != 0 && any < 0.4f ? shirt2 : shirt;
            case Figure.SHORTS: return shorts; case Figure.SOCKS: return any < 0.2f ? trim : socks;
            case Figure.GLOVE: return gloves; case Figure.GLOVE2: return gloves2; case Figure.BOOTS: case Figure.SOLE: return boots2;
            default: return trim;
        }
    }

    /** Iris: mostly browns, lighter for lighter hair and skin. */
    int eyes() { return new int[]{0x4A2E1C, 0x5B7F9A, 0x5E7A4A, 0x6B4526, 0x3A2316, 0x35200F}[skin >= 3 ? 3 + (skin + number) % 3 : (skin * 2 + hairColor + number) % 4]; }

    /** Whichever of these stands out best from the shirt. */
    int numberColor() {
        boolean both = pattern != 0 && pattern != 4 && pattern != 5 && pattern != 6; int best = trim; float most = -1;
        for (int c : new int[]{trim, shorts, 0x2A2433, 0xFFF8EA}) {
            float d = both ? Math.min(U.colorDist(c, shirt), U.colorDist(c, shirt2)) : U.colorDist(c, shirt);
            if (c == trim && d > 170) return c;
            if (d > most) { most = d; best = c; }
        }
        return best;
    }
}
