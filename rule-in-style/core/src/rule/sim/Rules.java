package rule.sim;

/** The numbers of the game in one place. Nothing in here changes while playing, and the same numbers hold for everybody. */
public final class Rules {
    private Rules() { }

    // ---- Land and what lies on it ----------------------------------------------------------------------------------------------
    public static final int GRASS = 0, FOREST = 1, HILL = 2, WATER = 3, DEEP = 4, SAND = 5, LANDS = 6;
    public static final int NONE = 0, FRUIT = 1, SHEEP = 2, DEER = 3, FISH = 4, WHEAT = 5, STONE = 6, PEARL = 7, SPRING = 8, BALE = 9, BOOK = 10, FRIEND = 11, MAP = 12, DYE = 20;
    /** Dyes, each with a power for the whole people that has it. */
    public static final int RED = 0, BLUE = 1, YELLOW = 2, GREEN = 3, BROWN = 4, VIOLET = 5, DYES = 6;

    // ---- What can be woven ------------------------------------------------------------------------------------------------------
    public static final int ORCHARD = 1, PASTURE = 2, LODGE = 3, NETS = 4, FIELD = 5, QUARRY = 6, PEARLS = 7, DYEWORKS = 8, PLOT = 9, MILL = 10, SPINNERY = 11, SAWMILL = 12, MARKET = 13, SCHOOL = 14,
        HARBOUR = 15, GARDEN = 16, THEATRE = 17, FORT = 18, SMITHY = 19, MONUMENT = 20, WORKS = 21, ROAD = 21, FEAST = 22, WALL = 23, TOWN = 24, RICH = 25, FESTIVAL = 26, WONDER = 40, UNIT = 60;
    /** The work that uses each good thing. */
    public static final int[] WORK_OF = {0, ORCHARD, PASTURE, LODGE, NETS, FIELD, QUARRY, PEARLS};

    // ---- Inventions: six lines of six ----------------------------------------------------------------------------------------------
    public static final int FARMING = 0, MILLS = 1, WATERING = 2, GARDENS = 3, FEASTS = 4, HARVEST = 5,
        HERDING = 6, RIDING = 7, SPINNING = 8, LANCES = 9, CARAVANS = 10, ELEPHANTS = 11,
        HUNTING = 12, ARCHERY = 13, SAWMILLS = 14, AMBUSH = 15, LONGBOWS = 16, FORESTERS = 17,
        FISHING = 18, SAILING = 19, HARBOURS = 20, COMPASS = 21, WARSHIPS = 22, FAR_TRADE = 23,
        STONEWORK = 24, SHIELDS = 25, SWORDS = 26, CATAPULTS = 27, FORTS = 28, MASONS = 29,
        ROADS = 30, WRITING = 31, MARKETS = 32, ENVOYS = 33, THEATRES = 34, ACADEMY = 35, LEARNINGS = 36;
    public static int tier(int k) { return k % 6; }
    public static int before(int k) { return k % 6 == 0 ? -1 : k - 1; }
    private static final int[] IDEAS = {12, 30, 58, 100, 150, 200};
    /** Only so many of the six lines can be followed past their third invention: every people has to choose what it will be great at. */
    public static final int LINES = 3;
    /** Stars for an invention at the end of its line. */
    public static final int MASTER_STARS = 6;
    public static int ideas(int k) { return IDEAS[k % 6]; }

    public static final int[] WORK_COST = {0, 4, 5, 5, 5, 6, 7, 12, 10, 7, 14, 14, 14, 16, 16, 16, 24, 32, 16, 18, 46, 2, 20, 16, 0},
        WORK_NEEDS = {-1, -1, HERDING, HUNTING, FISHING, FARMING, STONEWORK, COMPASS, -1, FARMING, MILLS, SPINNING, SAWMILLS, MARKETS, WRITING, HARBOURS, GARDENS, THEATRES, FORTS, SWORDS, MASONS, ROADS, FEASTS, SHIELDS, -1};
    /** Works that can be woven richer, from the second age on, and what more they bring then: food, threads, ideas. */
    public static final int[][] MORE = {null, {2, 0, 0}, {1, 1, 0}, {0, 1, 0}, {2, 0, 0}, {2, 0, 0}, {0, 1, 0}, {0, 2, 0}, {0, 1, 0}, {2, 0, 0}, {3, 0, 0}, {0, 2, 0}, {0, 2, 0}, {0, 2, 0}, {0, 0, 3}, {1, 2, 0}, null, null, null, {0, 2, 0}, null};
    /** What a work brings every turn by itself: food, threads, ideas. */
    public static final int[][] BRINGS = {{0, 0, 0}, {2, 0, 0}, {1, 1, 0}, {0, 2, 0}, {2, 0, 0}, {3, 0, 0}, {0, 2, 0}, {0, 4, 0}, {0, 2, 0}, {1, 0, 0}, {0, 0, 0}, {0, 1, 0}, {0, 1, 0}, {0, 2, 0}, {0, 0, 3}, {1, 2, 0},
        {0, 0, 0}, {0, 0, 1}, {0, 0, 0}, {0, 1, 0}, {0, 0, 0}};
    /** Only one of these for each town. */
    public static boolean single(int k) { return k >= MILL && k != FORT; }

    // ---- Soldiers and other figures -------------------------------------------------------------------------------------------------
    public static final int SPEAR = 0, SCOUT = 1, RIDER = 2, ARCHER = 3, SHIELD = 4, SWORD = 5, LANCER = 6, LONGBOW = 7, CATAPULT = 8, ELEPHANT = 9, MENDER = 10, FOUNDER = 11, SHIP = 12, WARSHIP = 13, BEAST = 14,
        UNITS = 14, MOTH = 15, GREAT_MOTH = 16, NEST = 17, HUT = 18, KINDS = 19;
    //                                          spear scout rider arch shield sword lance longb cata eleph mend found ship wship beast moth gmoth nest hut
    public static final int[] HEARTS = {        8,    5,    9,    7,   12,    12,   11,   8,    6,   18,   6,   4,    10,  16,   24,   6,   14,   10,  12},
        HIT = {                                 3,    1,    4,    3,   2,     5,    6,    5,    7,   7,    1,   0,    3,   6,    7,    3,   5,    0,   0},
        BACK = {                                3,    1,    2,    1,   4,     4,    3,    2,    1,   5,    1,   0,    2,   4,    6,    1,   3,    1,   3},
        REACH = {                               1,    1,    1,    2,   1,     1,    1,    2,    3,   1,    1,   1,    2,   2,    1,    1,   1,    1,   1},
        STEPS = {                               2,    4,    4,    2,   2,     2,    4,    2,    1,   2,    2,   2,    4,   4,    3,    3,   3,    0,   0},
        COST = {                                5,    4,    9,    8,   8,     14,   18,   16,   18,  26,   9,   9,    14,  26,   40},
        NEEDS = {                               -1,   -1,   RIDING, ARCHERY, SHIELDS, SWORDS, LANCES, LONGBOWS, CATAPULTS, ELEPHANTS, ENVOYS, -1, SAILING, WARSHIPS, 99};

    /** What an old soldier can be trained to be, or -1. */
    public static final int[] BETTER = {SWORD, -1, LANCER, LONGBOW, SWORD, -1, ELEPHANT, -1, -1, -1, -1, -1, WARSHIP, -1, -1, -1, -1, -1, -1};

    // ---- Wonders ------------------------------------------------------------------------------------------------------------------------
    public static final int INN = 0, TOWER = 1, GATE = 2, WHEEL = 3, STABLE = 4, LIBRARY = 5, LOOM = 6, LIGHTHOUSE = 7, GIANT = 8, TERRACES = 9, MASKS = 10, STARGAZER = 11, DRUM = 12, BRIDGE = 13, WONDERS = 14;
    public static final int[] WONDER_NEEDS = {ROADS, HUNTING, SHIELDS, WATERING, RIDING, WRITING, SPINNING, HARBOURS, SWORDS, GARDENS, THEATRES, COMPASS, LANCES, ENVOYS},
        WONDER_COST = {80, 60, 80, 95, 80, 75, 110, 105, 140, 120, 150, 130, 130, 120};
    public static final int WONDER_STARS = 4, FESTIVAL_STARS = 3;

    public static final int WOLF_THREADS = 5;

    // ---- Peoples, crafts, ages and ways -----------------------------------------------------------------------------------------------------
    public static final int FOX = 0, RAM = 1, CRANE = 2, TURTLE = 3, WOLF = 4, PEACOCK = 5, PEOPLES = 6;
    /** The first invention of each people. */
    public static final int[] KNOWS = {HUNTING, HERDING, ROADS, FISHING, STONEWORK, FARMING};
    /** What a town can specialise in once it has size 4. */
    public static final int C_NONE = 0, C_TRADE = 1, C_LEARN = 2, C_ARMS = 3, C_FEAST = 4;
    /** Ways: one of three is chosen in each new age. */
    public static final int W_HAND = 0, W_ARM = 1, W_BARN = 2, W_ROAD = 3, W_MIND = 4, W_WALL = 5, W_WORK = 6, W_FAIR = 7, W_WILL = 8, WAYS = 9;
    /** Inventions that open the second, third and fourth age. */
    public static final int[] AGE = {0, 6, 13, 21};
    public static final int MOST = 16;
    /** From this size on a town is a city: a quarter more threads and ideas, and every size counts two stars. */
    public static final int CITY = 6;
    /** Stars a town gives for its size: one for each, and from the seventh on two. */
    public static int stars(int size) { return size + Math.max(0, size - CITY + 1); }

    // ---- Honours and fairs -------------------------------------------------------------------------------------------------------------------
    public static final int H_ROAD = 0, H_BOOK = 1, H_EYE = 2, H_SWORD = 3, H_DYE = 4, HONOURS = 5, HONOUR_STARS = 2;
    static final int[] HONOUR_LEAST = {3, 5, 0, 4, 2};
    public static final int F_FOOD = 0, F_IDEAS = 1, F_SWORD = 2, F_FRIENDS = 3, F_DYES = 4, F_BUILD = 5, FAIRS = 6, FAIR_EVERY = 12;

    // ---- Gifts when a town grows ----------------------------------------------------------------------------------------------------------------
    public static final int G_THREADS = 0, G_SPEAR = 1, G_WALL = 2, G_SHOP = 3, G_FOOD = 4, G_GUARD = 5, G_STAR = 6, G_BEAST = 7, G_TRADE = 8, G_LEARN = 9, G_ARMS = 10, G_FEAST = 11, G_FOUNDER = 12, G_IDEAS = 13, GIFTS = 14;

    // ---- What the small folk wish for ------------------------------------------------------------------------------------------------------------
    public static final int WISH_NEST = 0, WISH_ROAD = 1, WISH_GIFT = 2, WISH_DYE = 3, WISH_BOOK = 4, WISHES = 5;

    // ---- Offers between peoples --------------------------------------------------------------------------------------------------------------------
    public static final int O_PEACE = 0, O_SWAP = 1, O_ALLY = 2, O_DEMAND = 3, O_PRESENT = 4, O_JOIN = 5;

    /** Special rules of a world. */
    public static final int PEACE = 1, FEUD = 2, FEW = 4, RACE = 8, ALLIES = 16, HEADSTART = 32, QUIET = 64, SWARM = 128, OPEN = 256;
}
