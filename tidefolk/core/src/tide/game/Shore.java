package tide.game;

import static tide.sim.Kind.*;
import tide.sim.Charm;

/** The journey: eight shores with six keepers each. Every keeper names what a first win brings before the match. */
public final class Shore {
    public static final String[] NAME = {"Morning Cove", "Shell Flats", "Kelp Hollow", "Basalt Steps", "Mangrove Roots",
        "Old Harbour", "Moonlit Lagoon", "Ice Edge"};
    public static final String[] ABOUT = {
        "Warm, shallow water and a slow start to the day.",
        "Wide white sand, covered in what the sea left behind.",
        "Green light under a swaying roof of kelp.",
        "Dark stone pools, one above the other.",
        "Quiet brown water between the roots.",
        "Rope, rust and a very patient tide.",
        "The water glows a little wherever something moves.",
        "Clear, cold and completely still."};
    public static final int COUNT = 8, KEEPERS = 6, HAND = 5;
    /** Wins on one shore that open the next, so one hard keeper never stands in the way. */
    public static final int TO_OPEN = 4;

    /** What a first win brings: a creature for the crew, a keepsake, another look for a creature, or a pennant. */
    public static final int CREATURE = 0, CHARM = 1, COAT = 2, PENNANT = 3;

    public static final class Keeper {
        public final String name, says;
        public final int[] line, charms;
        public final int level, gift, giftId;
        public int index;

        Keeper(String name, String says, int level, int gift, int giftId, int[] charms, int... line) {
            this.name = name; this.says = says; this.level = level; this.gift = gift; this.giftId = giftId;
            this.charms = charms; this.line = line;
        }

        public int shore() { return index / KEEPERS; }

        /** Creatures each side brings: three at first, and one more after every second keeper. */
        public int size() { return Math.min(HAND, 3 + index / 2); }
    }

    private static int[] c(int... l) { return l; }

    /** The creatures a new player has, in their first order. */
    public static final int[] START = {CRAB, SHRIMP, MINNOW, STAR, JELLY, WHELK, URCHIN, DRIFTWOOD};

    public static final Keeper[] ALL = {
        // Morning Cove
        new Keeper("Odile", "New here? Take your time. The tide always does.", 0, CREATURE, HERMIT, c(), SHRIMP, STAR, MINNOW, CRAB, SHRIMP, MINNOW),
        new Keeper("Tomasz", "I put the big ones in front. That is the whole plan.", 0, CREATURE, PUFFER, c(), URCHIN, CRAB, SHRIMP, STAR, CRAB, DRIFTWOOD),
        new Keeper("Wren", "Small fish, many fish.", 0, CHARM, Charm.PEBBLE, c(), MINNOW, HERMIT, SHRIMP, MINNOW, HERMIT, MINNOW),
        new Keeper("Ishaan", "I like to keep my distance.", 0, COAT, CRAB, c(), SHRIMP, WHELK, MINNOW, SHRIMP, CRAB, WHELK),
        new Keeper("Bettina", "Nobody gets left behind with me.", 1, CREATURE, EEL, c(), STAR, JELLY, CRAB, HERMIT, JELLY, STAR),
        new Keeper("Old Fenn", "Show me what you have learned so far.", 1, CREATURE, FLYER, c(), CRAB, SHRIMP, PUFFER, JELLY, WHELK, HERMIT),
        // Shell Flats
        new Keeper("Pia", "Ever seen a fish fly?", 0, CREATURE, ARCHER, c(), FLYER, MINNOW, CRAB, FLYER, SHRIMP, STAR),
        new Keeper("Marlow", "Careful, they are prickly today.", 1, COAT, MINNOW, c(), URCHIN, CRAB, URCHIN, WHELK, JELLY, HERMIT),
        new Keeper("Soledad", "One spark is usually enough.", 1, CHARM, Charm.HOOK, c(), EEL, STAR, HERMIT, EEL, CRAB, PUFFER),
        new Keeper("Jun", "I aim for the back.", 1, COAT, SHRIMP, c(), ARCHER, DRIFTWOOD, CRAB, ARCHER, STAR, SHRIMP),
        new Keeper("Ragna", "Mind the bang.", 1, CREATURE, OCTOPUS, c(Charm.PEBBLE), PUFFER, HERMIT, PUFFER, SHRIMP, MINNOW, CRAB),
        new Keeper("Captain Abiola", "A tidy crew is a happy crew.", 1, CHARM, Charm.GLASS, c(Charm.PEBBLE), CRAB, SHRIMP, EEL, JELLY, FLYER, WHELK),
        // Kelp Hollow
        new Keeper("Moss", "Everything heals here, if you let it.", 1, CREATURE, KELP, c(), KELP, STAR, CRAB, KELP, HERMIT, JELLY),
        new Keeper("Lucasta", "Come a little closer.", 1, COAT, OCTOPUS, c(Charm.HOOK), OCTOPUS, ANEMONE, STAR, OCTOPUS, EEL, URCHIN),
        new Keeper("Dov", "Rooted and content.", 1, CREATURE, ANEMONE, c(Charm.PEBBLE), ANEMONE, WHELK, KELP, ANEMONE, SHRIMP, CRAB),
        new Keeper("Ngaio", "They go up, they come down.", 1, COAT, FLYER, c(Charm.HOOK), FLYER, HERMIT, FLYER, ARCHER, PUFFER, KELP),
        new Keeper("Emeric", "I have all afternoon.", 1, CHARM, Charm.SPOON, c(Charm.GLASS), JELLY, CRAB, URCHIN, JELLY, STAR, KELP),
        new Keeper("Grandmother Yuki", "Good. Now surprise me.", 2, CREATURE, TURTLE, c(Charm.SPOON), OCTOPUS, KELP, SHRIMP, CRAB, EEL, JELLY),
        // Basalt Steps
        new Keeper("Corin", "Slow is steady.", 1, COAT, TURTLE, c(Charm.PEBBLE), TURTLE, SHRIMP, HERMIT, TURTLE, WHELK, JELLY),
        new Keeper("Zeynep", "One punch. Watch.", 1, CREATURE, MANTIS, c(Charm.HOOK), MANTIS, CRAB, STAR, MANTIS, EEL, MINNOW),
        new Keeper("Halvor", "You will have to come up here.", 2, CHARM, Charm.CORK, c(Charm.CORK), ARCHER, TURTLE, WHELK, CRAB, ARCHER, DRIFTWOOD),
        new Keeper("Amara", "Together, everyone. Together!", 1, COAT, HERMIT, c(Charm.HOOK), HERMIT, MINNOW, TURTLE, HERMIT, FLYER, KELP),
        new Keeper("Quill", "Sharp things in small places.", 2, COAT, URCHIN, c(Charm.PEBBLE), URCHIN, MANTIS, ANEMONE, URCHIN, SHRIMP, JELLY),
        new Keeper("The Mason", "Built to last. Are you?", 2, CHARM, Charm.BELL, c(Charm.PEBBLE, Charm.CORK), TURTLE, MANTIS, WHELK, DRIFTWOOD, OCTOPUS, SHRIMP),
        // Mangrove Roots
        new Keeper("Itzel", "Patience is a kind of venom.", 2, CREATURE, SLUG, c(), SLUG, CRAB, SLUG, TURTLE, STAR, SHRIMP),
        new Keeper("Beau", "Now you see me.", 2, CREATURE, CUTTLE, c(Charm.GLASS), CUTTLE, SHRIMP, CRAB, CUTTLE, MANTIS, EEL),
        new Keeper("Saoirse", "The roots hold everything up.", 1, COAT, KELP, c(Charm.SPOON), KELP, ANEMONE, SLUG, TURTLE, WHELK, KELP),
        new Keeper("Kofi", "Quick feet, short match.", 2, CHARM, Charm.NET, c(Charm.BELL), FLYER, MINNOW, HERMIT, PUFFER, FLYER, SLUG),
        new Keeper("Marguerite", "I do so enjoy a tangle.", 2, COAT, EEL, c(Charm.HOOK), EEL, OCTOPUS, CUTTLE, URCHIN, EEL, STAR),
        new Keeper("Auntie Dao", "Sit. Drink something. Then we play.", 3, PENNANT, 1, c(Charm.SPOON), SLUG, TURTLE, JELLY, CUTTLE, OCTOPUS, SHRIMP),
        // Old Harbour
        new Keeper("Rigby", "Heave!", 2, CREATURE, SEAHORSE, c(), SEAHORSE, HERMIT, CRAB, SEAHORSE, SHRIMP, MINNOW),
        new Keeper("Constance", "Every rope has two ends.", 2, COAT, SEAHORSE, c(), OCTOPUS, SEAHORSE, HERMIT, FLYER, SHRIMP, ANEMONE),
        new Keeper("Vasco", "I never miss the boat.", 2, COAT, ARCHER, c(Charm.GLASS), ARCHER, CUTTLE, CRAB, SLUG, ARCHER, TURTLE),
        new Keeper("Nell", "Rust never hurt anyone.", 2, CHARM, Charm.BUTTON, c(Charm.BUTTON), MANTIS, STAR, KELP, URCHIN, MANTIS, SEAHORSE),
        new Keeper("Dmitri", "The pots go out at dawn.", 3, COAT, DRIFTWOOD, c(Charm.CORK), DRIFTWOOD, WHELK, SHRIMP, JELLY, SLUG, DRIFTWOOD),
        new Keeper("The Harbourmaster", "Papers, please. No? A match, then.", 3, CHARM, Charm.ANCHOR, c(Charm.ANCHOR), CRAB, SEAHORSE, OCTOPUS, EEL, MANTIS, JELLY),
        // Moonlit Lagoon
        new Keeper("Liora", "Look, the water is awake.", 2, COAT, JELLY, c(Charm.SPOON), JELLY, TURTLE, EEL, SEAHORSE, JELLY, URCHIN),
        new Keeper("Tamsin", "Shh. Listen.", 3, COAT, CUTTLE, c(Charm.GLASS), CUTTLE, SLUG, TURTLE, ARCHER, CUTTLE, CRAB),
        new Keeper("Oyelaran", "The moon does half the work.", 2, CHARM, Charm.LANTERN, c(Charm.BELL), MINNOW, SEAHORSE, HERMIT, SLUG, MINNOW, FLYER),
        new Keeper("Petra", "I counted them. Twice.", 3, COAT, SLUG, c(Charm.NET), SLUG, SHRIMP, HERMIT, TURTLE, SEAHORSE, SLUG),
        new Keeper("Little Cass", "I have never lost! Well. Once.", 3, COAT, PUFFER, c(Charm.LANTERN), PUFFER, FLYER, OCTOPUS, PUFFER, MANTIS, EEL),
        new Keeper("The Night Heron", "Stand very still.", 4, CHARM, Charm.BOTTLE, c(Charm.GLASS, Charm.BUTTON), ARCHER, TURTLE, SLUG, SEAHORSE, SHRIMP, OCTOPUS),
        // Ice Edge
        new Keeper("Aputsiaq", "Mind the edge. It moves.", 3, COAT, MANTIS, c(Charm.ANCHOR), MANTIS, TURTLE, CUTTLE, MANTIS, SHRIMP, KELP),
        new Keeper("Solveig", "Cold hands, calm heart.", 3, COAT, ANEMONE, c(Charm.SPOON), ANEMONE, OCTOPUS, KELP, SLUG, JELLY, CRAB),
        new Keeper("Bao", "Bigger is only bigger.", 3, COAT, STAR, c(Charm.BUTTON), STAR, SEAHORSE, STAR, EEL, URCHIN, SLUG),
        new Keeper("Ilse", "I used to be in a hurry, too.", 3, COAT, WHELK, c(Charm.GLASS), WHELK, CRAB, SHRIMP, TURTLE, WHELK, CUTTLE),
        new Keeper("Mirembe", "Your crew, please. I will read them.", 4, CHARM, Charm.TABLE, c(Charm.TABLE), OCTOPUS, EEL, HERMIT, SLUG, CRAB, SEAHORSE),
        new Keeper("The Tide Itself", "You came all this way.", 4, PENNANT, 2, c(Charm.BUTTON), TURTLE, SEAHORSE, SHRIMP, MANTIS, SLUG, OCTOPUS),
    };

    static {
        for (int i = 0; i < ALL.length; i++) ALL[i].index = i;
    }
}
