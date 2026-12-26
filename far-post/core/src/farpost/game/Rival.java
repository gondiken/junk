package farpost.game;

import farpost.Rng;
import farpost.U;
import farpost.gfx.Look;
import farpost.sim.Keeper;
import farpost.sim.Kicker;

/** Everyone there is to play against: four at each ground, a little harder each time. */
public final class Rival {
    public final int id, place, slot;
    public final String name, line;
    /** 0 to 1. */
    public final float level;
    public final Kicker kicker;
    public final Look look;
    /** The one thing beating them brings: kind and number in Gear.ALL. */
    public final int prizeKind, prize;

    private static final String[][] WHO = {
        {"Wren", "Takes a kick between ferry runs.", "Tomas", "Mends nets. Knows every knot in this one.", "Ines", "Sends it round the wall like a harbour road.", "Captain Oda", "Has kept goal in worse weather than this."},
        {"Bram", "Smells of apples. Hits it straight.", "Odile", "Bakes at five, plays at six.", "Hugo", "Likes the low corner by the bench.", "Maribel", "Nobody here has seen her hurry."},
        {"Tavi", "Reads the wind before every kick.", "Senna", "Bends it as if it were on a string.", "Osei", "All patience, then one clean strike.", "Gale", "The hill's best, and quietly sure of it."},
        {"Marek", "Hits it like a dropped anvil.", "Lotte", "Third generation at the works.", "Dov", "Goes over the wall, never round it.", "Ironside", "Two hands like shovels, soft as felt."},
        {"Zahra", "Low, early and into the corner.", "Idris", "Watches your eyes, not the ball.", "Noor", "Paints tiles. Aims the same way.", "The Warden", "Has guarded this gate for years."},
        {"Kiko", "Practises between two water tanks.", "Yusra", "Fast feet from small spaces.", "Dax", "Swerves it past aerials for fun.", "Nine", "Lives upstairs. Owns the skyline."},
        {"Aino", "Learned to curl it on a frozen lake.", "Petra", "Nothing rushes her, not even snow.", "Lumi", "The ball leaves cold and dips late.", "Old Frost", "Says little. Saves plenty."},
        {"Rafa", "Fifty thousand people and a slow smile.", "Celeste", "Finds the top corner from anywhere.", "Moreau", "Remembers every kick you ever took.", "Luna Vale", "The last word in free kicks."}};

    private static final int[][] KITS = {{0x2C7F93, 0xF3E7CE, 0x23485E}, {0xD8412F, 0xF3EAD3, 0x3F5B45}, {0x3E7FC0, 0xF6F0E0, 0xE4A63C}, {0xC4602E, 0xE9DFC8, 0x31485E}, {0x2F7F86, 0xE8A93A, 0x7A3F30}, {0x3D4A86, 0xE86F53, 0x20284A}, {0xD9573F, 0xEAF1FB, 0x274E7C}, {0x2B3A6B, 0xF0A53A, 0x1B2036}};
    /** Hair fits the names; the rest is dealt once and never changes. */
    private static final int[] HAIR = {4, 5, 6, 9, 0, 8, 1, 6, 2, 4, 3, 5, 7, 1, 0, 7, 10, 3, 6, 0, 2, 10, 11, 5, 9, 8, 6, 9, 1, 4, 7, 11};

    public static final Rival[] ALL = new Rival[32];
    static { for (int i = 0; i < 32; i++) ALL[i] = new Rival(i); }

    private Rival(int id) {
        this.id = id; place = id / 4; slot = id % 4;
        name = WHO[place][slot * 2]; line = WHO[place][slot * 2 + 1];
        level = U.clamp((place * 3.6f + slot * 1.5f) / 29.7f, 0, 1);
        Rng r = new Rng(400 + id);
        float p = U.clamp(level + r.range(-0.2f, 0.2f), 0, 1), b = U.clamp(level + r.range(-0.2f, 0.2f), 0, 1);
        if (name.equals("Marek") || name.equals("Bram")) { p = Math.min(1, p + 0.35f); b = 0.1f; }
        if (name.equals("Ines") || name.equals("Senna") || name.equals("Dax") || name.equals("Aino")) b = Math.min(1, b + 0.35f);
        kicker = new Kicker(p, b, level);
        look = new Look();
        look.skin = new int[]{1, 2, 3, 4, 0, 5, 2, 1, 3, 2, 5, 4, 0, 1, 2, 4, 3, 5, 4, 3, 2, 3, 5, 1, 0, 1, 0, 1, 2, 4, 1, 3}[id]; look.hair = HAIR[id]; look.hairColor = new int[]{4, 0, 1, 5, 2, 0, 3, 1, 0, 1, 0, 4, 2, 3, 1, 0, 0, 0, 0, 5, 0, 1, 0, 6, 3, 2, 3, 5, 0, 1, 5, 0}[id];
        int[] k = KITS[place];
        look.shirt = k[slot % 2]; look.shirt2 = k[(slot + 1) % 2]; look.shorts = k[2]; look.socks = k[slot % 2]; look.trim = k[(slot + 1) % 2];
        look.pattern = new int[]{0, 5, 1, 6, 2, 0, 4, 3, 3, 6, 5, 8, 0, 4, 1, 6, 5, 2, 8, 0, 8, 1, 7, 4, 6, 0, 2, 5, 7, 5, 4, 8}[id];
        look.number = new int[]{7, 4, 11, 1, 9, 6, 8, 5, 14, 10, 3, 2, 9, 17, 8, 1, 11, 21, 7, 1, 99, 13, 19, 9, 16, 5, 22, 1, 11, 18, 6, 10}[id];
        look.boots = new int[]{0x24262E, 0xF4F1E8, 0xE4683F, 0x2F7F86}[r.i(4)];
        look.boots2 = new int[]{0xF0A53A, 0x3E7FC0, 0xF6EEDC, 0xF0C860}[(id * 3 + id / 4) % 4];
        look.face = new int[]{1, 0, 1, 2, 2, 1, 0, 1, 0, 1, 2, 0, 2, 1, 0, 2, 1, 2, 1, 0, 0, 1, 0, 2, 1, 1, 1, 2, 0, 1, 2, 1}[id];
        look.beard = id == 3 || id == 4 || id == 12 || id == 14 || id == 15 || id == 27 || id == 30;
        prizeKind = new int[]{Gear.KIT, Gear.GLOVES, Gear.BALL, Gear.BOOTS}[slot]; prize = place + 1;
    }

    /** In goal: a plain bright shirt that stands out from both teams. */
    public Look inGoal() {
        Look l = look.copy();
        l.keeper = true; l.pattern = 0; l.number = 1;
        l.shirt = new int[]{0xF0A53A, 0x8FC24A, 0xE4683F, 0xE8C23F, 0x8E6FC0, 0x3FC0A8, 0xF0A53A, 0xE4683F}[place];
        l.shorts = 0x2B3248; l.socks = l.shirt; l.trim = 0x2B3248; l.gloves = 0xF4F1E8; l.gloves2 = 0x2B3248;
        return l;
    }

    /** ease: -1 easier, 0 as they are, 1 harder. */
    public float levelAt(int ease) { return U.clamp(level * (ease < 0 ? 0.65f : 1) + ease * 0.13f, 0, 1); }
    public void guard(Keeper k, int ease) { k.computer = true; k.skill(levelAt(ease)); }
    public Kicker kicks(int ease) { float d = levelAt(ease) - level; return new Kicker(U.clamp(kicker.power + d, 0, 1), U.clamp(kicker.bend + d, 0, 1), U.clamp(kicker.aim + d, 0, 1)); }
    public String style() {
        String a = kicker.bend > kicker.power + 0.15f ? "Bends it" : kicker.power > kicker.bend + 0.15f ? "Hits it hard" : "A bit of everything";
        return a + (level > 0.7f ? ", reads the game" : level > 0.35f ? ", good hands" : ", easy company");
    }
}
