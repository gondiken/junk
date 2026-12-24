package qc.gfx;

/** Colours and shape of a character. */
public final class Look {
    public static final int SHORT = 0, BUN = 1, TAIL = 2, CURLY = 3, CAP = 4, BOB = 5, SHAVED = 6, BAND = 7;
    /** Shirt designs. The second colour is used by all of them except PLAIN. */
    public static final int PLAIN = 0, HOOPS = 1, PINS = 2, HALVES = 3, SASH = 4, YOKE = 5, FADE = 6, FLECKS = 7, CHECKS = 8, BAND_WIDE = 9;
    public int skin, hair, shirt, bottom, shoe, trim, racket;
    public int second = 0xF6F2E8, pattern;
    /** The upper part of the racket's frame, and its strings. */
    public int racketTip, strings = 0xF5F2E4;
    /** Stripes and rubber edge of the shoes; 0 follows the trim. */
    public int shoeAccent;
    public int style;
    public boolean skirt;
    public float build = 1; // width of the body

    public Look(int skin, int hair, int style, int shirt, int bottom, int trim, boolean skirt, float build) {
        this.skin = skin; this.hair = hair; this.style = style; this.shirt = shirt; this.bottom = bottom;
        this.trim = trim; this.skirt = skirt; this.build = build;
        shoe = 0xF3EFE6;
        racket = racketTip = trim;
    }

    /** Colour of a cap, headband or hair tie. */
    int cloth() {
        return style == CAP || style == BAND ? trim : second;
    }

    int shoeTrim() {
        return shoeAccent != 0 ? shoeAccent : trim;
    }

    /** Which of the two sculpted bodies fits this look. */
    public boolean female() {
        return skirt || style == BUN || style == TAIL || style == BOB;
    }

    /** Strength of each sculpted face change (see art/people/person.py), so that everybody has a face of their own. */
    public float[] face() {
        java.util.Random r = new java.util.Random(skin * 31L + hair * 17L + style * 7919L + (int) (build * 1000));
        r.nextInt();
        float light = ((skin >> 16 & 255) * 2 + (skin >> 8 & 255) * 3 + (skin & 255)) / 6f / 255;
        float dark = Math.max(0, Math.min(1, (0.66f - light) / 0.28f));
        float[] f = new float[11];
        f[0] = dark * (0.55f + 0.35f * r.nextFloat());
        f[1] = r.nextInt(4) == 0 ? 0.8f : 0.1f * r.nextFloat();
        f[2] = Math.max(0, 1 - f[0] - f[1]) * r.nextFloat();
        float nose = r.nextFloat();
        f[3] = Math.max(0, nose - 0.55f) * 1.4f;
        f[4] = Math.max(0, 0.45f - nose) * 1.5f;
        f[5] = female() ? 0.15f * r.nextFloat() : 0.9f * r.nextFloat();
        float width = r.nextFloat();
        f[6] = Math.max(0, width - 0.5f) * 1.5f;
        f[7] = Math.max(0, 0.5f - width) * 1.3f;
        f[8] = r.nextFloat() * 0.8f;
        f[9] = r.nextFloat() * 0.8f;
        f[10] = female() ? 0 : r.nextFloat() * 0.7f;
        return f;
    }

    private static final int[] EYES = {0x5B3A22, 0x3F2A1C, 0x4F6E7E, 0x5E7350, 0x6B4A2A, 0x3E5B78};

    public int eyes() {
        int light = ((skin >> 16 & 255) + (skin >> 8 & 255)) / 2;
        int k = Math.abs(skin * 7 + hair * 13 + style) % 6;
        return light < 150 ? EYES[k & 1] : EYES[k];
    }

    /** Smooth or plain: whether two looks need the same mesh. Colours are only settings of the shader. */
    public boolean sameShape(Look o) {
        return skin == o.skin && hair == o.hair && style == o.style && skirt == o.skirt && build == o.build;
    }

    public boolean same(Look o) {
        return skin == o.skin && hair == o.hair && style == o.style && shirt == o.shirt && bottom == o.bottom && trim == o.trim && shoe == o.shoe && shoeAccent == o.shoeAccent
            && racket == o.racket && racketTip == o.racketTip && strings == o.strings && second == o.second && pattern == o.pattern
            && skirt == o.skirt && build == o.build;
    }

    /** Colour of the shirt at a height (metres) and an angle around the body, where the front is at -PI/2. */
    public int clothAt(float y, double t) {
        switch (pattern) {
            case HOOPS: return ((int) Math.floor((y - 0.955f) / 0.062f) & 1) == 0 ? shirt : second;
            case PINS: return ((int) Math.round(t / (2 * Math.PI) * 48) & 3) == 0 && y < 1.42f ? second : shirt;
            case HALVES: return Math.cos(t) > 0 ? shirt : second;
            case SASH: {
                double q = (y - 1.20f) - Math.cos(t) * 0.20 * (Math.sin(t) < 0 ? 1 : -1);
                return Math.abs(q) < 0.052 ? second : shirt;
            }
            case YOKE: return y > 1.325f ? second : shirt;
            case FADE: return Mesh.mix(second, shirt, Math.max(0, Math.min(1, (y - 1.0f) / 0.36f)));
            case FLECKS: {
                int a = (int) Math.floor(y / 0.026f), b = (int) Math.floor((t + Math.PI * 2) / (2 * Math.PI) * 40);
                int h = a * 73856093 ^ b * 19349663;
                return ((h ^ h >> 13) * 1274126177 >>> 16) % 9 == 0 ? second : shirt;
            }
            case CHECKS: return ((int) Math.floor(y / 0.078f) + (int) Math.floor((t + Math.PI * 2) / (2 * Math.PI) * 12) & 1) == 0 ? shirt : second;
            case BAND_WIDE: return y > 1.20f && y < 1.30f ? second : y > 1.185f && y < 1.315f ? trim : shirt;
            default: return shirt;
        }
    }
}
