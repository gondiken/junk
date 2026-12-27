package rule.game;

import static rule.sim.Rules.*;
import rule.gfx.Look;
import rule.sim.World;

/** Every word about the rules, short and plain, and the picture that goes with each thing. */
public final class Say {
    private Say() { }

    static final String[] PEOPLE = {"Foxes", "Rams", "Cranes", "Turtles", "Wolves", "Peacocks"}, FOLKNAME = {"fox", "ram", "crane", "turtle", "wolf", "peacock"},
        PEOPLE_BRIEF = {"Bales and big towns bring more", "Pastures feed more", "Four lines to the end, not three", "Nets and harbours give more", "Soldiers cost less, wins pay more", "Gardens and theatres cost less"},
        PEOPLE_DOES = {"Bales give 15 threads. Towns from size 3 earn 1 more", "Pastures give 1 food more", "Big towns have more ideas. Four lines to the end, not three", "Nets and harbours give 1 more", "Soldiers cost 1 less, and each win brings " + WOLF_THREADS + " threads", "Gardens and theatres cost a quarter less"},
        BEAST_NAME = {"Great Fox", "Great Ram", "Great Crane", "Great Turtle", "Great Wolf", "Great Peacock"},
        BEAST_DOES = {"steals threads with every blow", "breaks through any wall", "flies over everything", "swims and has 32 hearts", "hits harder with friends around", "nobody dares to hit back"},
        BEAST_SHORT = {"Steals threads", "Breaks walls", "Flies", "Swims, 32 hearts", "Strong in a pack", "No hits back"};
    static final String[][] TOWN = {
        {"Rusty", "Brush", "Emberley", "Copper", "Vixen", "Thicket", "Cinder", "Dusk", "Barkhill", "Slybrook", "Autumn", "Redleaf"},
        {"Hornby", "Butterby", "Clover", "Saffron", "Bellbank", "Woolly", "Hayfold", "Gorse", "Honeydew", "Amberley", "Meadow", "Curlhorn"},
        {"Reedham", "Whitewing", "Stilton", "Featherly", "Marsh", "Snowdon", "Longleg", "Mistral", "Paperlake", "Heron", "Plume", "Downy"},
        {"Pebble", "Slowford", "Kelp", "Shellby", "Coral", "Tidewell", "Moss", "Lagoon", "Paddle", "Driftwood", "Harbour", "Brine"},
        {"Moonhowl", "Greyfell", "Night", "Fangdale", "Pinecold", "Stormy", "Packham", "Frost", "Shadow", "Bramble", "Howe", "Winterly"},
        {"Fandale", "Velvet", "Ruby", "Orchid", "Parade", "Sapphire", "Strutley", "Dazzle", "Satin", "Bloom", "Jewel", "Plumeria"}};
    static final String[] LAND = {"Open land", "Woods", "Hills", "Water", "Deep water", "Sand"},
        ITEM = {"", "Fruit", "Sheep", "Deer", "Fish", "Wheat", "Stone", "Pearls", "A spring", "A bale", "An old book", "A traveller", "An old map"},
        ITEM_ICON = {"", "fruit", "sheep", "deer", "fish", "wheat", "stone", "pearl", "spring", "bale", "book", "friend", "map"},
        DYE_NAME = {"Red", "Blue", "Yellow", "Green", "Brown", "Violet"},
        DYE_DOES = {"soldiers hit 1 harder", "every town has 1 idea more", "joined towns bring 1 thread more", "towns need less food to grow", "everything costs 1 less", "3 stars"};

    static final String[] WORK = {"", "Orchard", "Pasture", "Hunting lodge", "Nets", "Wheat field", "Quarry", "Pearl divers", "Dye works", "Vegetables", "Mill", "Spinning house", "Sawmill", "Market", "School", "Harbour", "Garden", "Theatre", "Fort", "Smithy", "Monument", "Road", "Feast", "Town wall", "Town", "Make it richer", "Festival"},
        WORK_ICON = {"", "orchard", "pasture", "lodge", "nets", "field", "quarry", "pearls", "dyeworks0", "plot", "mill", "spinnery", "sawmill", "market", "school", "harbour", "garden", "theatre", "fort", "smithy", "monument", "road", "feast", "wall", "town1", "rich", "fair"};
    static final String[] WORK_DOES = {"", "", "", "", "", "", "", "", "", "", "Best among fields", "Best among pastures", "Best among woods", "Best among many works", "Ideas for new inventions", "Joins towns over the sea", "2 stars", "3 stars", "Shelters whoever stands in it, and throws stones", "Best beside quarries. Soldiers cost 2 less", "4 stars",
        "Joined towns bring threads", "14 food for this town, once a turn", "One round more to take it, and bigger stones", "", "More from the same work, every turn", "3 stars. Each one costs 8 more than the last"};

    static final String[] SOLDIER = {"Spear", "Scout", "Rider", "Archer", "Shield", "Sword", "Lancer", "Longbow", "Catapult", "Elephant", "Mender", "Founder", "Ship", "Warship", "Beast", "Moth", "Great moth", "Moth nest", "Hut"},
        SOLDIER_ICON = {"spear", "scout", "rider", "archer", "shield", "sword", "lancer", "longbow", "catapult", "elephant", "mender", "founder", "ship", "warship"},
        SOLDIER_DOES = {"Cheap and steady", "Runs far and sees far", "Fast. Can step back after a blow", "Hits from 2 tiles away", "Hard to beat. Holds a town", "Strong in attack", "After a win it may strike again", "Hits hard from 2 tiles away", "Hits from 3 tiles away. Walls don't help", "Huge. Pushes others back", "Heals everyone beside it", "Walks off and founds a new town", "Sails, hits from 2 tiles away", "The strongest thing at sea", "",
            "Eats your works. Beat it for 3 threads", "Eats your works. Beat it for 8 threads", "Moths come from here. Beat it for 15 threads", "Small folk live here"};

    static final String[] LEARN = {"Farming", "Mills", "Watering", "Gardens", "Feasts", "Harvest",
        "Herding", "Riding", "Spinning", "Lances", "Caravans", "Elephants",
        "Hunting", "Archery", "Sawmills", "Ambush", "Longbows", "Foresters",
        "Fishing", "Sailing", "Harbours", "Compass", "Warships", "Far trade",
        "Stonework", "Shields", "Swords", "Catapults", "Forts", "Masons",
        "Roads", "Writing", "Markets", "Envoys", "Theatres", "Academy"},
        LEARN_DOES = {"Weave wheat fields and vegetables: food makes towns grow.", "Mills turn fields around them into even more food.", "Vegetables, and fields beside water, give 1 food more.", "Gardens are worth 2 stars each.", "Feasts make a town grow at once.", "Every town gets 3 food more.",
            "Pastures: food and threads from sheep.", "Riders are fast. Horses carry news.", "Spinning houses make threads from the pastures around them.", "Lancers strike again after every win.", "Friends and trade partners bring 2 threads more.", "Elephants: strong, and they push others back.",
            "Lodges bring threads from deer. Woods don't slow you.", "Archers hit from 2 tiles away.", "Sawmills make threads from the woods around them.", "Woods shelter you, you strike harder from there, and lodges bring 1 food more.", "Longbows hit hard from 2 tiles away.", "Lodges bring 2 threads more.",
            "Nets bring food. Everyone may cross water.", "Ships carry the fight to the sea.", "Harbours bring threads and join towns over the sea.", "Cross deep water, dive for pearls, and nets bring 1 food more.", "Warships rule the sea.", "Harbours bring 3 threads and 2 ideas more.",
            "Quarries, and walking over hills.", "Shields hold towns. Weave town walls.", "Swords strike hard. Smithies make soldiers cheaper.", "Catapults hit from 3 tiles away, walls or not.", "Forts shelter your soldiers anywhere.", "Wonders cost a fifth less. Monuments give cities 4 stars.",
            "Roads: walk twice as far, and joined towns bring threads.", "Schools bring ideas.", "Markets bring threads from the works around them.", "Menders heal soldiers. Envoys make alliances with friends.", "Theatres are worth 3 stars, in towns of size 5 and more.", "Schools bring twice the ideas."},
        LEARN_ICON = {"field", "mill", "plot", "garden", "feast", "bale", "pasture", "rider_fox", "spinnery", "lancer_ram", "deal", "elephant_turtle", "lodge", "archer_peacock", "sawmill", "forest0", "longbow_crane", "deer", "nets", "ship_turtle", "harbour", "pearl", "warship_fox", "thread",
            "quarry", "shield_ram", "sword_wolf", "catapult_wolf", "fort", "monument", "road", "school", "market", "mender_crane", "theatre", "book"};
    static final String[] LINE = {"fields", "herds", "woods", "sea", "stone", "roads"};
    static String learnDoes(int k) { return LEARN_DOES[k] + (tier(k) == 5 ? " The end of the line: " + MASTER_STARS + " stars!" : ""); }
    /** Whose colours the figure in an invention's picture wears. */
    static int[] learnTeam(int k) { String n = LEARN_ICON[k]; for (int i = 0; i < 6; i++) if (n.endsWith("_" + FOLKNAME[i])) return Look.TEAM[i]; return null; }

    static final String[] WONDER_NAME = {"Endless Inn", "Cloud Tower", "Gate of Lions", "Water Wheel", "Dream Stables", "House of Books", "World Loom", "Lighthouse", "Rope Giant", "Hanging Fields", "Theatre of Masks", "Star Gazer", "Thunder Drum", "Bridge of Hands"},
        WONDER_DOES = {"Every joined town brings 1 thread more", "The whole world lies open to you", "All your towns get walls", "Every town gets 2 food more", "Riders walk 1 further, soldiers cost 1 less", "Teaches you an invention at once", "8 threads every turn", "Ships sail further, harbours bring 2 more", "A second great beast joins you", "Gardens are worth 1 star more", "Everybody likes you 2 better", "8 ideas every turn", "Your soldiers heal 2 every turn, anywhere", "Friendly folk bring 2 more"};

    static final String[] AGE = {"the first age", "the age of towns", "the age of crafts", "the age of wonders"},
        WAY = {"Open hand", "Sharp eye", "Full barns", "Long roads", "Bright minds", "High walls", "Master builders", "Grand fairs", "Iron will"},
        WAY_DOES = {"Presents to folk cost half, and friendly folk bring 1 more", "Soldiers cost 2 threads less", "From size 5 on, towns need a quarter less food to grow", "Joined towns bring 2 threads more: good with many towns", "Cities have 4 ideas more, other towns 1: good with large towns", "All your towns get walls, and walled towns bring 2 threads more", "Wonders cost a quarter less and give 2 stars more", "Every city gives 3 stars more", "All your soldiers get 4 hearts more"},
        WAY_ICON = {"peace", "sword", "bale", "road", "idea", "wall", "wonder1", "fair", "heart"};

    static final String[] HONOUR = {"Longest road", "Most inventions", "Seen the most", "Best fighters", "Most dyes"},
        HONOUR_HOW = {"Most towns joined to the first town", "Most things invented", "Most of the world unveiled", "Most figures beaten", "Most dyes at hand"}, HONOUR_ICON = {"road", "book", "eye", "sword", "hank0"};
    static final String[] FAIR = {"Food fair", "Fair of ideas", "Fair of swords", "Fair of friends", "Dye fair", "Builders' fair"},
        FAIR_HOW = {"the most food a turn", "the most inventions", "the most figures beaten since the last fair", "the most friends, folk and peoples", "the most dyes", "the most works"}, FAIR_ICON = {"food", "idea", "sword", "peace", "hank5", "sawmill"};

    static final String[] GIFT = {"Threads", "A veteran spear", "Town wall", "Workshops", "Full barn", "A guard", "Festival", "A great beast", "Town of trade", "Town of learning", "Town of arms", "Grand festival", "A founder", "Ideas"},
        GIFT_DOES = {"", "Joins you now, with 4 hearts more", "Harder to take, and it throws bigger stones", "2 threads more every turn", "Food towards the next size", "A strong veteran joins you now", "2 stars", "", "3 threads more every turn", "4 ideas more every turn", "Soldiers from here get 3 hearts more", "3 stars", "Walks off and founds a new town", ""},
        GIFT_ICON = {"thread", "spear", "wall", "thread", "food", "guard", "star", "beast", "market", "school", "smithy", "star", "founder", "idea"};

    static final String[] FOLK = {"Button", "Thimble", "Bobbin", "Tassel", "Pompom", "Ribbon", "Knot", "Toggle", "Spool", "Fringe", "Patch", "Lace"},
        FOLK_BRINGS = {"2 threads", "2 ideas", "2 food"};
    static String wish(World w, World.Folk f) {
        switch (f.wish) {
            case WISH_NEST: return "Drive the moths out of their nest";
            case WISH_ROAD: return "A road from your first town";
            case WISH_GIFT: return "A present of " + w.folkGift(0) + " threads";
            case WISH_DYE: return "Something " + DYE_NAME[f.arg].toLowerCase() + ": get that dye";
            default: return "To hear about " + LEARN[f.arg].toLowerCase();
        }
    }
    static String wishIcon(World.Folk f) { return f.wish == WISH_NEST ? "nest" : f.wish == WISH_ROAD ? "road" : f.wish == WISH_GIFT ? "gift" : f.wish == WISH_DYE ? "hank" + f.arg : LEARN_ICON[f.arg]; }

    static final String[] MOOD = {"At war", "Angry", "Cool", "Neutral", "Friendly", "Good friends", "Best friends"},
        WHY = {"", "Your road brings trade", "They liked the present", "Soldiers in their land", "A blow was struck", "They fear you are too far ahead", "Your town is close to theirs", "Time heals", "Peace was made", "An old quarrel", "You swap dyes", "You hurt their friends", "You turned them down", "You fought their ally"};

    static String offer(World w, int[] o) {
        switch (o[1]) {
            case O_PEACE: return o[2] > 0 ? "Peace, please! We will pay you " + o[2] + " threads." : "This war helps nobody. Peace?";
            case O_SWAP: return "Our " + DYE_NAME[o[2]].toLowerCase() + " for your " + DYE_NAME[o[3]].toLowerCase() + "? Both of us keep our own.";
            case O_ALLY: return "Let us stand together and share what we see.";
            case O_DEMAND: return "Give us " + o[2] + " threads, or we will be angry.";
            case O_JOIN: return "Fight the " + PEOPLE[w.p[o[2]].people] + " with us! We pay " + o[3] + " threads.";
            default: return "A present for you.";
        }
    }

    static final String[] SOURCE = {"Town sizes", "Sights", "Wonders", "Honours", "Prizes", "Friends, dyes"}, SOURCE_ICON = {"town1", "garden", "wonder1", "horn", "fair", "peace"};

    private static final java.util.HashMap<Integer, int[]> SEEN = new java.util.HashMap<Integer, int[]>();
    private static World was;
    private static int wasTurn, wasThreads;
    /** What a work here would bring each turn, for buttons and labels: {food, threads, ideas, stars}. */
    static int[] gain(World w, int at, int kind) {
        if (kind == RICH) { int[] m = MORE[w.work[at]]; if (m == null) return new int[4];
            // What it really changes, neighbours and all, is found by doing it on a copy.
            if (w != was || w.turn != wasTurn || w.p[0].threads != wasThreads) { was = w; wasTurn = w.turn; wasThreads = w.p[0].threads; SEEN.clear(); }
            int[] g = SEEN.get(at);
            if (g == null) {
                World c = w.copy();
                c.news = null;
                if (c.rich[at]) c.grand[at] = true; else c.rich[at] = true;
                c.count();
                g = new int[]{c.p[0].food - w.p[0].food, c.p[0].income - w.p[0].income, c.p[0].ideas - w.p[0].ideas, w.rich[at] ? 1 : 0};
                SEEN.put(at, g);
            }
            return g; }
        if (kind == FESTIVAL) return new int[]{0, 0, 0, FESTIVAL_STARS};
        if (kind < WORKS) { int[] b = w.brings(0, at, kind); return new int[]{b[0], b[1], b[2], kind == GARDEN ? 2 : kind == THEATRE ? 3 : kind == MONUMENT ? 4 : 0}; }
        return new int[]{0, 0, 0, kind >= WONDER && kind < UNIT ? w.wonderStars() : 0};
    }
    static String name(World w, int at, int kind) {
        if (kind >= UNIT) return SOLDIER[kind - UNIT];
        if (kind >= WONDER) return WONDER_NAME[kind - WONDER];
        if (kind == DYEWORKS && at >= 0 && w.item[at] >= DYE) return DYE_NAME[w.item[at] - DYE] + " dye works";
        if (kind == RICH && at >= 0 && w.rich[at]) return "Masterwork";
        return WORK[kind];
    }
    static String does(World w, int at, int kind) {
        if (kind >= UNIT) return SOLDIER_DOES[kind - UNIT];
        if (kind >= WONDER) return WONDER_DOES[kind - WONDER];
        if (kind == DYEWORKS && at >= 0 && w.item[at] >= DYE) return DYE_NAME[w.item[at] - DYE] + ": " + DYE_DOES[w.item[at] - DYE];
        if (kind == RICH && at >= 0 && w.rich[at]) return "A city's finest: far more every turn, and 1 star";
        return WORK_DOES[kind];
    }
    static String icon(World w, int at, int kind) {
        if (kind >= UNIT) return SOLDIER_ICON[kind - UNIT] + "_" + FOLKNAME[w.p[0].people];
        if (kind >= WONDER) return "wonder" + (kind - WONDER);
        if (kind == DYEWORKS && at >= 0 && w.item[at] >= DYE) return "dyeworks" + (w.item[at] - DYE);
        return WORK_ICON[kind];
    }
    /** The drawing of a figure. */
    static String figure(World w, int kind, int owner, int id) {
        if (kind == MOTH) return "moth0"; if (kind == GREAT_MOTH) return "gmoth0"; if (kind == NEST) return "nest"; if (kind == HUT) return "hut" + id % 3;
        String p = FOLKNAME[w.p[owner].people];
        return kind == BEAST ? "beast_" + p : SOLDIER_ICON[kind] + "_" + p;
    }
    static int[] team(World w, int owner) { return owner >= 0 && owner < w.players ? Look.TEAM[w.p[owner].people] : null; }

    /** Why the cat proposes to weave something. */
    static String because(World w, int at, int kind) {
        if (kind >= UNIT) return kind == UNIT + FOUNDER ? "A founder! More towns, more of everything." : kind == UNIT + SCOUT ? "A scout finds springs, bales and folk." : "You have few soldiers. " + (kind == UNIT + ARCHER || kind == UNIT + ELEPHANT ? "An " : "A ") + SOLDIER[kind - UNIT].toLowerCase() + " helps.";
        if (kind >= WONDER) return "Only one people can finish it. " + w.wonderStars() + " stars!";
        if (kind == ROAD) return "Joined towns bring threads every turn.";
        if (kind == WALL) return "Walls make a town hard to take.";
        if (kind == RICH) return "This work can bring more, without taking any room.";
        if (kind == FESTIVAL) return "Threads turn into stars. The first ones are cheap.";
        if (kind == FEAST) return "The town grows a lot faster.";
        if (kind == DYEWORKS) return DYE_DOES[w.item[at] - DYE].substring(0, 1).toUpperCase() + DYE_DOES[w.item[at] - DYE].substring(1) + ".";
        int[] g = gain(w, at, kind);
        if (g[3] > 0) return "That is " + g[3] + " stars at once.";
        return g[0] > g[1] && g[0] >= g[2] ? "Food makes the town grow. Size is stars!" : g[2] > g[1] ? "Ideas bring new inventions sooner." : g[1] > 0 ? "Threads every turn, for ever." : "It pays off with neighbours.";
    }
}
