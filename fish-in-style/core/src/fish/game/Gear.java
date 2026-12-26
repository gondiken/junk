package fish.game;

import fish.gfx.Person;

/** Everything there is to win and wear. Saved by place in ALL: only add at the end. */
public final class Gear {
    public static final int HAT = 0, CLOTHES = 1, BOAT = 2, ROD = 3, REEL = 4;
    public final int type;
    public final String print;
    /** What a rod or a reel is worth. */
    public final float worth;

    private Gear(int type, String print, float worth) {
        this.type = type;
        this.print = print;
        this.worth = worth;
    }

    public static final Gear[] ALL = {
        new Gear(HAT, "hat_straw", 0), new Gear(CLOTHES, "knit", 0), new Gear(BOAT, "boat_plank", 0), new Gear(ROD, "rod_twig", 1), new Gear(REEL, "", 1),
        new Gear(HAT, "hat_wool", 0), new Gear(ROD, "rod_bamboo", 1.07f), new Gear(CLOTHES, "stripe", 0), new Gear(HAT, "hat_cap", 0), new Gear(REEL, "", 1.10f),
        new Gear(BOAT, "boat_canoe", 0), new Gear(HAT, "hat_oil", 0), new Gear(ROD, "rod_cane", 1.14f), new Gear(CLOTHES, "oil", 0), new Gear(REEL, "", 1.20f),
        new Gear(BOAT, "boat_basket", 0), new Gear(HAT, "hat_wide", 0), new Gear(ROD, "rod_bone", 1.21f), new Gear(HAT, "hat_flowers", 0), new Gear(REEL, "", 1.30f),
        new Gear(BOAT, "boat_dory", 0), new Gear(CLOTHES, "vest", 0), new Gear(ROD, "rod_glass", 1.28f), new Gear(HAT, "hat_top", 0), new Gear(REEL, "", 1.40f), new Gear(BOAT, "boat_dragon", 0),
    };
    /** Yours from the start: one of each. */
    public static final int FIRST = 5;

    public static void wear(Person.Look l, int[] worn) {
        l.hat = ALL[worn[HAT]].print;
        l.torso = ALL[worn[CLOTHES]].print;
        l.boat = ALL[worn[BOAT]].print;
        l.rod = ALL[worn[ROD]].print;
    }
}
