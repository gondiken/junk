package nose.sim;

/** What a face can wear, and what each thing does for whoever wears it. */
public final class Part {
    public static final int HAIR = 0, EYE_L = 1, EYE_R = 2, NOSE = 3, CHEEK_L = 4, CHEEK_R = 5, TEETH = 6, SLOTS = 7;
    /** One kind of part. group: 0 hair, 1 eyes, 2 nose, 3 cheeks, 4 teeth. */
    public static final class Kind {
        public final int id, group, tough; public final String shape, name, does;
        Kind(int id, int group, String shape, int tough, String name, String does) { this.id = id; this.group = group; this.shape = shape; this.tough = tough; this.name = name; this.does = does; }
    }
    private static final java.util.List<Kind> ALL = new java.util.ArrayList<Kind>();
    private static int k(int g, String s, int t, String n, String d) { ALL.add(new Kind(ALL.size(), g, s, t, n, d)); return ALL.size() - 1; }
    // only add at the end: saves hold these numbers
    public static final int LEAVES = k(0, "hair-leaves", 0, "Lemon leaves", "Just looks fresh"),
        OLIVE = k(1, "eye-plain", 0, "Olive eyes", "They see, that's all"),
        PEAR = k(2, "nose-pear", 0, "Pear nose", "A solid nose"),
        APPLE = k(3, "cheek-apple", 0, "Apple cheeks", "Each holds one bite"),
        CORN = k(4, "teeth-corn", 0, "Corn teeth", "Pop at the rival when they go"),
        SPROUTS = k(0, "hair-sprouts", 0, "Potato sprouts", "Three proud hairs"),
        STRAWBERRY = k(2, "nose-strawberry", 0, "Strawberry nose", "You spit pips in twos"),
        CROWN = k(0, "hair-pineapple", 2, "Pineapple hair", "Takes a lot of hits"),
        KIWI = k(1, "eye-kiwi", 0, "Kiwi eyes", "Your food flies faster"),
        ONION = k(1, "eye-onion", 0, "Onion eyes", "Who hits them has to cry"),
        PEACH = k(3, "cheek-peach", 0, "Peach cheeks", "Each holds two bites"),
        CHILLI = k(2, "nose-chili", 0, "Chilli nose", "Hot pips. Nobody can catch them"),
        MOHAWK = k(0, "hair-chili", 0, "Chilli mohawk", "Burns the teeth of who hits it"),
        BROCCOLI = k(0, "hair-broccoli", 1, "Broccoli hair", "Softens every third hit"),
        PEAS = k(4, "teeth-pea", 0, "Pea teeth", "Your pips are ready sooner"),
        EGG = k(1, "eye-egg", 2, "Boiled egg eyes", "Hard to knock out"),
        GARLIC = k(2, "nose-garlic", 0, "Garlic nose", "Catch, and the rival sneezes"),
        ALMOND = k(4, "teeth-almond", 0, "Almond teeth", "What you catch hits harder"),
        GRAPES = k(0, "hair-grapes", 0, "Grape curls", "Six grapes to spit, harder than pips"),
        TOMATO = k(3, "cheek-tomato", 0, "Tomato cheeks", "What they spit splashes around"),
        CARROT = k(2, "nose-carrot", 1, "Carrot nose", "Bats back what hits it"),
        LETTUCE = k(0, "hair-lettuce", 0, "Lettuce hair", "Slowly mends your loosest part"),
        COCONUT = k(3, "cheek-coconut", 3, "Coconut cheeks", "Very hard to crack"),
        WALNUT = k(4, "teeth-walnut", 1, "Walnut teeth", "They bite nuts and hot things"),
        BERRY = k(1, "eye-berry", 0, "Blueberry eyes", "Small, so hard to hit"),
        ARTICHOKE = k(0, "hair-artichoke", 3, "Artichoke helmet", "Armour for the top"),
        PEEL = k(0, "hair-banana", 0, "Banana peel", "Slow food slips off you"),
        MUSHROOM = k(2, "nose-mushroom", 3, "Mushroom nose", "Big, soft and tough"),
        RADISH = k(3, "cheek-radish", 1, "Radish cheeks", "Hits on them make you spit faster"),
        PITS = k(4, "teeth-melon", 0, "Melon teeth", "Your pips come in threes");
    public static final Kind[] KINDS = ALL.toArray(new Kind[0]);
    public static int group(int slot) { return slot == 0 ? 0 : slot < 3 ? 1 : slot == 3 ? 2 : slot < 6 ? 3 : 4; }

    public final Kind kind; public int hp, max; public boolean stolen, back;
    public Part(int kind, int hp) { this.kind = KINDS[kind]; this.max = this.hp = hp + this.kind.tough; }
    public float loose() { return hp >= max ? 0 : 1 - hp / (float) max; }
}
