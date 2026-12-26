package nail.gfx;

/** How one piece of enamelware looks. */
public final class Plate {
    public static final int PLAIN = 0, ROSES = 1, CHECKS = 2, SPECKLE = 3, RINGS = 4, WAVES = 5;
    public final int kind, base, ink, rim; public final float seed, strength, shine; public final boolean dark;
    public Plate(int kind, float seed, int base, int ink, float strength, int rim, float shine) {
        this.kind = kind; this.seed = seed; this.base = base; this.ink = ink; this.strength = strength; this.rim = rim; this.shine = shine;
        dark = (base >> 16 & 255) * 3 + (base >> 8 & 255) * 6 + (base & 255) < 1100;
    }
    public static final Plate TRAY = new Plate(ROSES, 1, 0xEFE8D6, 0x3E62A8, 0.75f, 0x1F3F87, 0.20f);
    public static final Plate STOVE = new Plate(SPECKLE, 3, 0x1C2440, 0xC9D3E6, 0.8f, 0x0B1024, 0.10f);
    public static final Plate SINK = new Plate(CHECKS, 5, 0xE4EBE6, 0x4F9187, 0.9f, 0x23625A, 0.18f);
    public static final Plate SIGN = new Plate(RINGS, 7, 0x22509B, 0xF1ECDD, 0.95f, 0xF1ECDD, 0.10f);
    public static final Plate PAN = new Plate(WAVES, 9, 0xF0C653, 0xFFF4D0, 0.9f, 0x23242C, 0.20f);
}
