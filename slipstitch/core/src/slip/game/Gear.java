package slip.game;

import slip.gfx.Outfit;

/**
 * Everything there is to wear. The first of each kind is there from the start, each of the others is the prize of one race.
 * Progress is saved by place in this list: only add new things at the end.
 */
public final class Gear {
    public static final int HAT = 0, COAT = 1, TROUSERS = 2, SKIS = 3, SCARF = 4, THREAD = 5, KINDS = 6;
    public static final String[] BADGE = {"hat", "coat", "trousers", "skis", "scarf", "spool"};

    public final int kind, id;
    public final String name;
    /** Main colour, second colour, motif, shape (hats) or glide 0..5 (skis). */
    public final int main, second, motif, extra;

    private Gear(int id, int kind, String name, int main, int second, int motif, int extra) {
        this.id = id; this.kind = kind; this.name = name;
        this.main = main; this.second = second; this.motif = motif; this.extra = extra;
    }

    private static Gear g(int id, int kind, String name, int main, int second, int motif, int extra) { return new Gear(id, kind, name, main, second, motif, extra); }

    public static final Gear[] ALL = {
        g(0, HAT, "Marmalade bobble", 0xF0B02E, 0xD8432C, 6, Outfit.BEANIE),
        g(1, COAT, "Red band", 0xD8402A, 0xF8EAD0, 1, 0),
        g(2, TROUSERS, "Navy", 0x2B3C66, 0xF8EAD0, 0, 0),
        g(3, SKIS, "First pair", 0xF0B02E, 0xD8432C, 3, 0),
        g(4, SCARF, "Teal stripe", 0xF8EAD0, 0x23828A, 3, 0),
        g(5, THREAD, "Poppy", 0xE8402A, 0, 0, 0),
        // Linen Hill
        g(6, SCARF, "Sea and sand", 0x2E7F8C, 0xF4E3BC, 3, 0),
        g(7, HAT, "Night cap", 0x3A5FA8, 0xF8EAD0, 3, Outfit.TASSEL),
        g(8, SKIS, "Larks", 0x3E93B8, 0xF8EAD0, 2, 1),
        g(9, COAT, "Fir forest", 0x2D6E58, 0xF2C14E, 2, 0),
        g(10, THREAD, "Cornflower", 0x3468C8, 0, 0, 0),
        g(11, HAT, "Trapper", 0x8A5A3C, 0xF1E0C4, 0, Outfit.FLAPS),
        // Indigo Pass
        g(12, TROUSERS, "Butter", 0xF2C14E, 0x2B3C66, 0, 0),
        g(13, COAT, "Moonrise", 0x27386E, 0xF7ECCB, 8, 0),
        g(14, SKIS, "Night train", 0x27386E, 0xF2C14E, 9, 2),
        g(15, HAT, "Snow owl", 0xF6F1E6, 0x5A6A94, 7, Outfit.BEANIE),
        g(16, SCARF, "Lantern", 0xF2B233, 0x27386E, 5, 0),
        g(17, THREAD, "Lamplight", 0xFFC233, 0, 0, 0),
        // Rosehip Ridge
        g(18, COAT, "Rosehip", 0xE77F8E, 0x7A3558, 5, 0),
        g(19, HAT, "Plum helmet", 0x74386A, 0xF6C0A8, 0, Outfit.HELMET),
        g(20, TROUSERS, "Mulberry", 0x74386A, 0xF6C0A8, 0, 0),
        g(21, SKIS, "Swifts", 0xF6EFE2, 0xE0567A, 10, 2),
        g(22, SCARF, "Sunset", 0xF08A5A, 0x8A3F72, 3, 0),
        g(23, COAT, "Two skies", 0xF4B27A, 0x6B4A92, 4, 0),
        // Larchwood
        g(24, HAT, "Larch", 0xD98C2B, 0x4C6A44, 6, Outfit.BEANIE),
        g(25, SKIS, "Woodpeckers", 0x4C6A44, 0xE8412B, 3, 3),
        g(26, COAT, "Harvest", 0xC8782A, 0xFBE9C4, 6, 0),
        g(27, TROUSERS, "Moss", 0x5E7048, 0xF2C14E, 0, 0),
        g(28, THREAD, "Fern", 0x3F9A55, 0, 0, 0),
        g(29, HAT, "Long gnome", 0xC8322E, 0xF8EAD0, 9, Outfit.TASSEL),
        // Silk Glacier
        g(30, SKIS, "Ice pair", 0xC9F0EE, 0x1E8C98, 5, 4),
        g(31, COAT, "Glacier", 0x54BFC4, 0xF9FFFC, 10, 0),
        g(32, TROUSERS, "Fresh snow", 0xF3F6F2, 0x1E8C98, 0, 0),
        g(33, HAT, "Silver helmet", 0xD5DEE4, 0x1E8C98, 1, Outfit.HELMET),
        g(34, SCARF, "Peppermint", 0xE9FBF4, 0x2FA58C, 5, 0),
        g(35, COAT, "Harlequin", 0x2F6FB4, 0xF2C14E, 5, 0),
        // Velvet Night
        g(36, TROUSERS, "Velvet", 0x3E2C6A, 0xF2C14E, 0, 0),
        g(37, HAT, "Aurora", 0x37B58A, 0x4A2F86, 6, Outfit.BEANIE),
        g(38, COAT, "Folk star", 0x4A2F86, 0xF6CF6A, 8, 0),
        g(39, THREAD, "Northern light", 0x49DDA0, 0, 0, 0),
        g(40, SKIS, "Comets", 0x3A2468, 0xF6CF6A, 8, 5),
        g(41, COAT, "Gold thread", 0xF1C04A, 0xFFF6DC, 6, 0),
    };

    /** What race r (0..35) gives. */
    public static Gear prize(int r) { return ALL[6 + r]; }

    public static void wear(Outfit o, Gear g) {
        switch (g.kind) {
            case HAT:
                o.hat = g.extra;
                o.set(Outfit.HAT, g.main, g.second, g.motif);
                o.set(Outfit.POM, g.id % 2 == 0 ? g.second : 0xF6E7CB, g.second, 0);
                break;
            case COAT:
                o.set(Outfit.JACKET, g.main, g.second, g.motif);
                break;
            case TROUSERS:
                o.set(Outfit.TROUSERS, g.main, g.second, g.motif);
                o.set(Outfit.MITTS, g.second, g.main, 0);
                break;
            case SKIS: o.set(Outfit.SKI, g.main, g.second, g.motif); break;
            case SCARF:
                o.set(Outfit.SCARF, g.main, g.second, g.motif);
                o.set(Outfit.COLLAR, g.main, g.second, g.motif);
                break;
            default: o.thread(g.main);
        }
    }
}
