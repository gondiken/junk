package kickabout.data;

import java.util.ArrayList;
import java.util.List;

import kickabout.Rng;
import kickabout.U;

/** A team: name, kit and squad. The first 11 of the squad start, in formation-slot order. */
public final class Club {
    public static final int SQUAD = 16;
    public String name = "Club", code = "CLB";
    /** Shirt patterns: 0 plain, 1 stripes, 2 hoops, 3 halves, 4 sash, 5 sleeves, then the ones won on the Road: 6 chevron, 7 checks, 8 pinstripe, 9 fade, 10 slant, 11 quarters. */
    public int shirt = 0xE0503C, shirt2 = 0xFFFFFF, shorts = 0xFFFFFF, socks = 0xE0503C, pattern = 0;
    public static final int PATTERNS = 12;
    /** Gear worn by the whole team, 0 for each player's own. */
    public int boots, gloves;
    public int formation = 0;
    /** A tracksuit and a flat cap instead of a kit: the coach. */
    public boolean suit;
    /** 0 defend, 1 balanced, 2 attack. */
    public int tactic = 1;
    public final List<PlayerInfo> squad = new ArrayList<PlayerInfo>();

    public int rating() {
        int s = 0;
        for (int i = 0; i < 11; i++) s += squad.get(i).overall();
        return Math.round(s / 11f);
    }

    public Club copy() {
        Club c = new Club();
        c.name = name; c.code = code;
        c.shirt = shirt; c.shirt2 = shirt2; c.shorts = shorts; c.socks = socks; c.pattern = pattern;
        c.formation = formation; c.tactic = tactic; c.boots = boots; c.gloves = gloves;
        for (PlayerInfo p : squad) c.squad.add(p.copy());
        return c;
    }

    /** The away colours: used when two kits would be hard to tell apart. */
    public Club inAwayKit(int avoid) {
        Club c = copy();
        int[] tries = {shirt2, 0xF4F4F0, 0x2B3350, 0xF2C230, 0x7FD0E8, 0x8E4FB0};
        int best = tries[0];
        float bd = -1;
        for (int i = 0; i < tries.length; i++) {
            // Keep away from grass green as well as from the other team.
            float d = Math.min(U.colorDist(tries[i], avoid), U.colorDist(tries[i], 0x5FA84A) * 1.3f);
            if (i == 0) d *= 1.4f;
            if (d > bd) { bd = d; best = tries[i]; }
        }
        c.shirt = best;
        c.shirt2 = U.colorDist(best, shirt) > 60 ? shirt : 0x2B3350;
        c.pattern = 0;
        c.shorts = U.luma(best) > 0.5f ? 0x2B3350 : 0xF4F4F0;
        c.socks = best;
        return c;
    }

    public static boolean clash(Club a, Club b) {
        return U.colorDist(mainColor(a), mainColor(b)) < 85;
    }

    static int mainColor(Club c) {
        return c.pattern >= 1 && c.pattern <= 3 || c.pattern == 7 || c.pattern >= 9 ? U.mix(c.shirt, c.shirt2, 0.4f) : c.shirt;
    }

    static final String[] FIRST = {"Arlo", "Bram", "Caio", "Dario", "Emre", "Finn", "Goran", "Hugo", "Idris", "Jonas",
        "Kofi", "Luca", "Mateo", "Nils", "Omar", "Pavel", "Quinn", "Rafa", "Sami", "Tariq", "Ugo", "Vito", "Wim", "Yusuf",
        "Zeki", "Ade", "Bilal", "Cem", "Diego", "Elio", "Femi", "Gael", "Hiro", "Ivo", "Jude", "Kaan", "Leo", "Milo", "Noah",
        "Oskar", "Pim", "Remy", "Soren", "Theo", "Umut", "Viggo", "Wale", "Yann", "Zane", "Kenji"};
    static final String[] LAST = {"Abara", "Bellini", "Costa", "Demir", "Eklund", "Farkas", "Greco", "Holm", "Ibe", "Jansen",
        "Kaya", "Lindqvist", "Marsh", "Novak", "Okoro", "Petrov", "Quist", "Rossi", "Silva", "Tanaka", "Ueda", "Varga", "Weiss",
        "Yilmaz", "Zoric", "Alves", "Brandt", "Cole", "Duarte", "Engel", "Fofana", "Gomes", "Hart", "Ito", "Juric", "Keita",
        "Lund", "Moreau", "Nunes", "Olsen", "Pires", "Reyes", "Sato", "Toure", "Vidal", "Walsh", "Young", "Aydin", "Bakker", "Cruz"};
    static final int[] NUMBERS = {1, 2, 4, 5, 3, 7, 6, 8, 11, 9, 10, 12, 14, 15, 17, 19};

    /** Fill a squad with invented players around a given strength. */
    public void generateSquad(long seed, int strength) {
        Rng r = new Rng(seed);
        squad.clear();
        Formation f = Formation.ALL[formation];
        int[] benchRoles = {0, 1, 2, 2, 3};
        for (int i = 0; i < SQUAD; i++) {
            PlayerInfo p = new PlayerInfo();
            p.name = FIRST[r.i(FIRST.length)].charAt(0) + ". " + LAST[(r.i(LAST.length))];
            p.number = NUMBERS[i];
            p.role = i < 11 ? f.role[i] : benchRoles[i - 11];
            int b = strength - (i >= 11 ? 4 : 0);
            p.pace = stat(r, b);
            p.shooting = stat(r, b + (p.role == 3 ? 6 : p.role == 2 ? 0 : p.role == 1 ? -18 : -35));
            p.passing = stat(r, b + (p.role == 2 ? 6 : p.role == 0 ? -8 : -2));
            p.tackling = stat(r, b + (p.role == 0 ? 4 : p.role == 1 ? 6 : p.role == 2 ? -2 : -20));
            p.skin = r.i(6);
            p.hair = r.i(8);
            p.hairColor = p.skin >= 3 ? r.i(3) : r.i(7);
            p.boots = r.i(6);
            squad.add(p);
        }
    }

    private static int stat(Rng r, int b) { return U.clampi(Math.round(b + r.gauss() * 5), 20, 95); }
}
