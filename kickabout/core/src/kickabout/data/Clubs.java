package kickabout.data;

import java.util.ArrayList;
import java.util.List;

/** The built-in teams. All clubs, towns and players are invented. */
public final class Clubs {
    private Clubs() {}

    /** name, code, shirt, second, shorts, socks, pattern, formation. Ten clubs per division, top first. */
    private static final Object[][] CLUBS = {
        {"Port Merrow", "MER", 0x1F5FBF, 0xFFFFFF, 0xFFFFFF, 0x1F5FBF, 0, 1},
        {"Ashdown City", "ASH", 0xD23A34, 0xFFFFFF, 0xFFFFFF, 0xD23A34, 0, 0},
        {"Vela Rovers", "VEL", 0xF4F4F0, 0x222A44, 0x222A44, 0xF4F4F0, 4, 2},
        {"Castlebrook", "CAS", 0x7A1F3D, 0x8FC7EA, 0xF4F4F0, 0x7A1F3D, 5, 1},
        {"Sunhaven", "SUN", 0xF6C431, 0x1D4FA0, 0x1D4FA0, 0xF6C431, 0, 0},
        {"Northgate Athletic", "NOR", 0x222A3A, 0xF4F4F0, 0x222A3A, 0x222A3A, 1, 4},
        {"Lindenau", "LIN", 0xE86A2A, 0x222A3A, 0x222A3A, 0xE86A2A, 2, 2},
        {"Porto Calma", "CAL", 0x2BA7A0, 0xFFFFFF, 0xFFFFFF, 0x2BA7A0, 3, 5},
        {"Redfern Vale", "RED", 0xC93B5A, 0x2B2F55, 0x2B2F55, 0x2B2F55, 1, 0},
        {"Halcyon", "HAL", 0x8FD0F0, 0xFFFFFF, 0xFFFFFF, 0x8FD0F0, 0, 1},

        {"Millwater", "MIL", 0x274C8F, 0xF6C431, 0x274C8F, 0xF6C431, 5, 0},
        {"Kestrel Town", "KES", 0x8A4B2A, 0xF3D9A4, 0xF3D9A4, 0x8A4B2A, 2, 1},
        {"Old Harbour", "HAR", 0xF4F4F0, 0xD23A34, 0xD23A34, 0xF4F4F0, 1, 6},
        {"Marlowe United", "MAR", 0x6B3FA0, 0xFFFFFF, 0xFFFFFF, 0x6B3FA0, 0, 3},
        {"Fairoak", "FAI", 0x165C45, 0xF4F4F0, 0xF4F4F0, 0x165C45, 2, 0},
        {"Tidewick", "TID", 0x2E86C8, 0x14305C, 0x14305C, 0x14305C, 3, 4},
        {"Brightmoor", "BRI", 0xF29ABF, 0x33324E, 0x33324E, 0xF29ABF, 0, 2},
        {"Copper Hill", "COP", 0xC9702E, 0xFFFFFF, 0xFFFFFF, 0xC9702E, 4, 0},
        {"Stonebridge", "STO", 0x8B95A5, 0xC83232, 0x2B3350, 0x8B95A5, 0, 6},
        {"Larkfield", "LAR", 0xFFF1C9, 0x3E7C4F, 0x3E7C4F, 0xFFF1C9, 5, 1},

        {"Willowmere", "WIL", 0x7BC8A4, 0x23483C, 0x23483C, 0x7BC8A4, 0, 0},
        {"Pebble Bay", "PEB", 0xF4F4F0, 0x3FA3D8, 0x3FA3D8, 0xF4F4F0, 2, 1},
        {"Tarn Valley", "TAR", 0x3B3F8F, 0xE9E9F5, 0xE9E9F5, 0x3B3F8F, 3, 3},
        {"Hazelgrove", "HAZ", 0xB03A2E, 0xF6C431, 0xB03A2E, 0xF6C431, 0, 5},
        {"Little Dunmore", "DUN", 0xF6C431, 0x2A2A2A, 0x2A2A2A, 0xF6C431, 1, 0},
        {"Saltmarsh", "SAL", 0xC9D6DF, 0x33658A, 0x33658A, 0xC9D6DF, 4, 6},
        {"Quarry Lane", "QUA", 0x4A4A55, 0xF08A3C, 0x4A4A55, 0xF08A3C, 5, 4},
        {"Meadow End", "MEA", 0xE8597A, 0xFFFFFF, 0xFFFFFF, 0xE8597A, 1, 2},
        {"Foxley", "FOX", 0xE2762B, 0xFFFFFF, 0xFFFFFF, 0x2A2A2A, 0, 0},
        {"Upper Wren", "WRE", 0x5D8AA8, 0xF7E7CE, 0xF7E7CE, 0x5D8AA8, 3, 1},
    };

    private static final Object[][] NATIONS = {
        {"Argentina", "ARG", 0x86C5EC, 0xFFFFFF, 0x222A3A, 0xFFFFFF, 1, 1, 84}, {"France", "FRA", 0x24358F, 0xFFFFFF, 0xFFFFFF, 0xD23A34, 0, 2, 84},
        {"Brazil", "BRA", 0xF7D43A, 0x1E8C4A, 0x2A50A8, 0xFFFFFF, 5, 1, 83}, {"England", "ENG", 0xF8F8F8, 0x24305E, 0x24305E, 0xF8F8F8, 0, 2, 82},
        {"Spain", "ESP", 0xC8282E, 0xF7C832, 0x24305E, 0x24305E, 5, 1, 84}, {"Germany", "GER", 0xF8F8F8, 0x222222, 0x222222, 0xF8F8F8, 4, 2, 80},
        {"Portugal", "POR", 0xB01E32, 0x1C6B40, 0x1C6B40, 0xB01E32, 3, 1, 82}, {"Netherlands", "NED", 0xF27A1E, 0x222222, 0xFFFFFF, 0xF27A1E, 0, 1, 80},
        {"Italy", "ITA", 0x2C62C0, 0xFFFFFF, 0xFFFFFF, 0x2C62C0, 0, 4, 79}, {"Belgium", "BEL", 0xC8282E, 0x222222, 0x222222, 0xC8282E, 5, 2, 78},
        {"Croatia", "CRO", 0xF8F8F8, 0xD8323A, 0xF8F8F8, 0x2C62C0, 1, 1, 78}, {"Morocco", "MAR", 0xB82A30, 0x1C7A48, 0x1C7A48, 0xB82A30, 0, 1, 79},
        {"Uruguay", "URU", 0x74B9E8, 0xFFFFFF, 0x222222, 0x222222, 0, 0, 77}, {"Colombia", "COL", 0xF7D43A, 0x24458F, 0x24458F, 0xC8282E, 0, 2, 77},
        {"Türkiye", "TUR", 0xD62430, 0xFFFFFF, 0xFFFFFF, 0xD62430, 2, 2, 77}, {"Japan", "JPN", 0x20349A, 0xFFFFFF, 0xFFFFFF, 0x20349A, 0, 5, 77},
        {"Senegal", "SEN", 0xF8F8F8, 0x1E8C4A, 0xF8F8F8, 0xF8F8F8, 4, 1, 76}, {"Mexico", "MEX", 0x146B46, 0xFFFFFF, 0xFFFFFF, 0xC8282E, 0, 1, 75},
        {"USA", "USA", 0xF8F8F8, 0xC8283A, 0x24305E, 0xF8F8F8, 2, 1, 75}, {"Denmark", "DEN", 0xC8283A, 0xFFFFFF, 0xFFFFFF, 0xC8283A, 0, 4, 76},
        {"Switzerland", "SUI", 0xD62430, 0xFFFFFF, 0xFFFFFF, 0xD62430, 0, 5, 76}, {"South Korea", "KOR", 0xE0384A, 0x222222, 0x222222, 0xE0384A, 0, 0, 74},
        {"Nigeria", "NGA", 0x1C8A50, 0xFFFFFF, 0xFFFFFF, 0x1C8A50, 2, 1, 75}, {"Ghana", "GHA", 0xF8F8F8, 0x222222, 0xF8F8F8, 0xF8F8F8, 5, 0, 73},
        {"Egypt", "EGY", 0xC8282E, 0x222222, 0xFFFFFF, 0x222222, 0, 1, 73}, {"Ivory Coast", "CIV", 0xF08A28, 0xFFFFFF, 0xFFFFFF, 0x1C8A50, 0, 1, 74},
        {"Poland", "POL", 0xF8F8F8, 0xD62440, 0xD62440, 0xF8F8F8, 0, 6, 73}, {"Sweden", "SWE", 0xF7D43A, 0x2458A8, 0x2458A8, 0xF7D43A, 0, 0, 74},
        {"Norway", "NOR", 0xC8283A, 0x24305E, 0xFFFFFF, 0x24305E, 0, 1, 77}, {"Canada", "CAN", 0xD02A34, 0xFFFFFF, 0xD02A34, 0xD02A34, 3, 0, 74},
        {"Australia", "AUS", 0xF6C431, 0x1C5C40, 0x1C5C40, 0xF6C431, 0, 0, 72}, {"Scotland", "SCO", 0x24305E, 0xFFFFFF, 0xFFFFFF, 0x24305E, 0, 4, 73},
    };

    public static final int DIVISIONS = 3, PER_DIVISION = 10;

    private static Club make(Object[] d, int strength, long seed) {
        Club c = new Club();
        c.name = (String) d[0];
        c.code = (String) d[1];
        c.shirt = (Integer) d[2];
        c.shirt2 = (Integer) d[3];
        c.shorts = (Integer) d[4];
        c.socks = (Integer) d[5];
        c.pattern = (Integer) d[6];
        c.formation = (Integer) d[7];
        c.generateSquad(seed, strength);
        return c;
    }

    public static List<Club> clubs() {
        List<Club> l = new ArrayList<Club>();
        int[] base = {78, 68, 58};
        for (int i = 0; i < CLUBS.length; i++) {
            int d = i / PER_DIVISION, r = i % PER_DIVISION;
            l.add(make(CLUBS[i], base[d] + 4 - r, 1000 + i));
        }
        return l;
    }

    public static List<Club> nations() {
        List<Club> l = new ArrayList<Club>();
        for (int i = 0; i < NATIONS.length; i++) l.add(make(NATIONS[i], (Integer) NATIONS[i][8], 5000 + i));
        return l;
    }

    /** The starting point for the player's own, fully editable club. */
    public static Club own() {
        Club c = new Club();
        c.name = "My Club"; c.code = "MYC";
        c.shirt = 0x2F7DD1; c.shirt2 = 0xFFFFFF; c.shorts = 0xFFFFFF; c.socks = 0x2F7DD1; c.pattern = 0;
        c.generateSquad(4242, 68);
        return c;
    }
}
