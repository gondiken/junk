package tide.gfx;

/** The paper and inks of a shore. Each has one colour of its own; vermilion and indigo belong to the two crews. */
public final class Look {
    public final float sx, sy, sz, wash, ripple;
    public final int paper, pigment, ink;
    /** Pale ink on dark paper. */
    public final boolean night;

    Look(float sx, float sz, int paper, int pigment, float wash, float ripple, int ink, boolean night) {
        float l = (float) Math.sqrt(sx * sx + 1 + sz * sz);
        this.sx = sx / l; sy = 1 / l; this.sz = sz / l;
        this.paper = paper; this.pigment = pigment; this.wash = wash; this.ripple = ripple; this.ink = ink; this.night = night;
    }

    /** The light sheet that cards and notes are made of, on every shore. */
    public static final Look SHEET = new Look(-0.5f, 0.6f, 0xF8F1E1, 0x8A7F70, 0, 0, 0x1C171A, false);

    public static final Look[] ALL = {
        new Look(-0.55f, 0.45f, 0xF3EAD6, 0x5F9C8B, 1.0f, 0.60f, 0x1C191C, false), // Morning Cove: plain paper, sea green
        new Look(-0.45f, 0.35f, 0xF6E6DE, 0xC29A62, 0.9f, 0.52f, 0x2A1F22, false), // Shell Flats: blossom paper, ochre
        new Look(-0.60f, 0.30f, 0xE6E8CB, 0x5E8A3A, 1.1f, 0.56f, 0x18201A, false), // Kelp Hollow: tea paper, moss
        new Look(-0.70f, 0.50f, 0xDDDFDD, 0x66727A, 1.2f, 0.68f, 0x14161A, false), // Basalt Steps: ash paper, slate
        new Look(-0.50f, 0.20f, 0xDDBB8B, 0x6E6B2C, 1.1f, 0.64f, 0x24170F, false), // Mangrove Roots: paper tanned with persimmon
        new Look(-0.80f, 0.40f, 0xEBDFC0, 0x4F8088, 1.1f, 0.60f, 0x20201E, false), // Old Harbour: old ledger paper, verdigris
        new Look(-0.40f, 0.50f, 0x1D2C55, 0x5FB5B8, 0.8f, 0.48f, 0xEAF0EE, true),  // Moonlit Lagoon: indigo paper, pale ink
        new Look(-0.60f, 0.50f, 0xE8F1F4, 0x79AEC2, 1.1f, 0.52f, 0x1B2229, false), // Ice Edge: snow paper, ice blue
    };
}
