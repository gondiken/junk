package rule.game;

import rule.sim.World;

/** All the words of the game. */
public final class Say {
    private Say() { }
    public static final String[] PEOPLE = {"Foxes", "Rams", "Peacocks", "Turtles", "Wolves", "Cranes"}, HEAD = {"fox", "ram", "peacock", "turtle", "wolf", "crane"};
    public static final String[] ITEM = {"", "Pomegranates", "Sheep", "Deer", "Fish", "Wheat", "Stone", "Spring", "Bale of thread", "Old book", "Lone camper"},
        WORKED = {"", "Orchard", "Pasture", "Hunting lodge", "Fishing boat", "Wheat field", "Quarry"},
        LAND = {"Grass", "Woods", "Mountain", "Water"};
    public static final String[] TOWN = {"Oakhill", "Riverbend", "Millbrook", "Redgate", "Sunfield", "Highcross", "Applewick", "Stonebridge", "Fairview", "Greenhollow", "Bakerstown", "Northgate", "Ferncastle", "Willowford", "Brightwater",
        "Lambfield", "Longmeadow", "Whitewall", "Cherryton", "Eastmarket", "Honeywell", "Foxglove", "Goldacre", "Silverlake", "Rosebank", "Thistledown", "Woodbury", "Lakeside", "Marblehill", "Cloverdale"};
    public static final String[] LEARN = {"Farming", "Herding", "Hunting", "Boats", "Stonework", "Roads", "Mills", "Riding", "Archery", "Sailing", "Shields", "Markets", "Gardens", "Elephants", "Feasts"};
    public static final String[] LEARN_ICON = {"wheat", "sheep", "deer", "boat", "stone", "road", "mill", "rider0", "archer0", "nets", "shield0", "bazaar", "garden", "elephant0", "feast"};
    public static final String[] LEARN_DOES = {
        "Weave wheat fields: +2 food each.", "Weave pastures from sheep: +1 food each.", "Weave hunting lodges from deer: +1 food each. Soldiers walk on through woods.",
        "Weave fishing boats: +1 food each. Soldiers can cross water.", "Weave quarries from stone: +2 food each. Soldiers can climb mountains.",
        "Weave roads. Every town joined to your capital gives +1 thread each turn. A road to friends gives both +2.",
        "Weave fields on any grass, and a mill: +1 food for each field beside it.", "Train riders, who walk two steps.", "Train archers, who hit from two steps away.",
        "Boats go three steps instead of two.", "Train shield bearers with six hearts, and build walls.", "Weave a market in each town: +1 thread each turn, +2 once four towns are joined.",
        "Weave a garden in each town: +2 stars.", "Train elephants. They hit for four and walls do not stop them.", "Hold a feast in each town whenever it has grown: +2 food."};
    public static final String[] SOLDIER = {"Spearman", "Rider", "Archer", "Shield bearer", "Elephant"};
    public static final String[] WONDER = {"Great Inn", "Star Tower", "Lion Gate", "Hanging Falls", "Royal Stables", "Great Library", "Giant Loom"};
    public static final String[] WONDER_DOES = {"Joined towns give 1 more thread", "Shows the whole carpet", "Walls around all your towns", "+2 food for all your towns", "Riders walk 3, new soldiers cost 1 less", "+4 threads, patterns cost 2 less", "+3 threads every turn"};
    public static String wonderNeeds(int k) {
        int n = World.WONDER_NEEDS[k];
        return n >= 100 ? n - 100 + " towns" : n >= World.LEARNINGS ? n - World.LEARNINGS + " patterns" : LEARN[n];
    }
    public static final String[] HONOUR = {"Most towns on roads", "Most patterns known", "Most land seen", "Most soldiers beaten"}, HONOUR_ICON = {"way", "pages", "eye", "sword"}, HONOUR_SHORT = {"Road honour", "Pattern honour", "Explorer honour", "Battle honour"};
    public static final String[] GIFT = {"Workshop", "Spearman", "Walls", "4 threads", "A good harvest", "Shield bearer", "Royal garden", "Elephant"};
    public static final String[] GIFT_DOES = {"+1 thread every turn from this town", "A soldier joins you, free", "This town is much harder to take", "To use at once", "+3 food for this town", "A soldier with six hearts, free", "+1 star", "The strongest soldier, free"};
    public static final String[] GIFT_ICON = {"wonder6", "walker0", "wall", "bale", "field", "shield0", "garden", "elephant0"};
    public static final String[] MOOD = {"At war", "Angry", "Wary", "Neutral", "Friendly", "Good friends", "Close friends"};

    public static String why(int why) {
        switch (why) {
            case World.Y_ROAD: return "They like the road between you.";
            case World.Y_GIFT: return "They liked your present.";
            case World.Y_LAND: return "Your soldiers walk on their land.";
            case World.Y_STRUCK: return "Because of the fighting.";
            case World.Y_AHEAD: return "You were far ahead, and that worried them.";
            case World.Y_TOWN: return "You founded a town close to theirs.";
            case World.Y_TIME: return "Time has calmed them.";
            case World.Y_OLD: return "An old quarrel. Time will not end it.";
            case World.Y_PEACE: return "Peace was made.";
            default: return "They do not know you well yet.";
        }
    }

    public static String kind(World w, int at, int kind) {
        if (kind >= World.UNIT) return SOLDIER[kind - World.UNIT];
        if (kind >= World.WONDER) return WONDER[kind - World.WONDER];
        switch (kind) {
            case World.WORK: return WORKED[w.item[at]];
            case World.MILL: return "Mill";
            case World.BAZAAR: return "Market";
            case World.GARDEN: return "Garden";
            case World.ROAD: return "Road";
            case World.TOWN: return "New town";
            case World.FEAST: return "Feast";
            case World.WALL: return "Walls";
            case World.PLOT: return "Field";
            default: return "";
        }
    }
    public static String does(World w, int who, int at, int kind) {
        if (kind >= World.UNIT) { int k = kind - World.UNIT; return World.HEARTS[k] + " hearts, hits for " + World.HIT[k] + (World.REACH[k] > 1 ? " from 2 steps away" : "") + (World.STEPS[k] > 1 ? ", walks " + World.STEPS[k] : "") + (k == World.ELEPHANT ? ", walls do not help" : ""); }
        if (kind >= World.WONDER) return "+" + w.wonderStars() + " stars. " + WONDER_DOES[kind - World.WONDER] + ". Only one people can have it";
        int f = w.food(at, kind);
        switch (kind) {
            case World.WORK: return "+" + f + " food helps the town grow";
            case World.PLOT: { int more = 0; for (int d = 0; d < 8; d++) { int j = w.next(at, d); if (j >= 0 && w.work[j] == World.MILL && w.owner(j) == who) more++; } return more > 0 ? "+" + (1 + more) + " food, thanks to the mill beside it" : "+1 food. Mills like fields beside them"; }
            case World.MILL: return "+" + f + " food: 1 for each field beside it";
            case World.BAZAAR: return "+" + w.market(who) + " thread" + (w.market(who) > 1 ? "s" : "") + " every turn";
            case World.GARDEN: return "+2 stars. One in each town";
            case World.ROAD: return "Joined towns give +1 thread every turn";
            case World.TOWN: return "+1 star, +1 thread every turn, and new land";
            case World.FEAST: return "+" + f + " food helps the town grow";
            case World.WALL: return "Soldiers inside lose fewer hearts, and the walls throw stones";
            default: return "";
        }
    }
    /** Why the cat thinks this is a good idea. */
    public static String because(World w, int at, int kind) {
        if (w.turn >= w.last() && (at < 0 || kind >= World.UNIT)) return "The last turn: spend what is left.";
        if (at < 0) return "Learn " + LEARN[kind] + ".";
        if (kind >= World.UNIT) return "One more soldier would help.";
        if (kind >= World.WONDER) return "A wonder! Be the first to finish it.";
        switch (kind) {
            case World.TOWN: return "More towns, more threads.";
            case World.ROAD: return "Join your towns by road.";
            case World.BAZAAR: return "A market brings threads every turn.";
            case World.GARDEN: return "A garden is two stars.";
            case World.WALL: return "Enemies are near. Build walls.";
            default: return "Food makes the town grow.";
        }
    }
}
