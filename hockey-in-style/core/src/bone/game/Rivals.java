package bone.game;

import bone.gfx.Coat;
import bone.sim.*;

/** Thirty-six teams, each with its own way to play. */
public final class Rivals {
    private Rivals() { }

    public static final class Team {
        public final String name, way, answer;
        public final Kind[] kinds;
        public final Style style;
        public final Coat coat;
        /** The lesson that helps against them, or -1. */
        public final int lesson;

        Team(String name, Coat coat, String kinds, String way, String answer, int lesson, Style style) {
            this.name = name;
            this.coat = coat;
            this.kinds = kinds(kinds);
            this.way = way;
            this.answer = answer;
            this.lesson = lesson;
            this.style = style;
        }
    }

    /** P page, N knight, B bishop, R rook, Q queen, K king. */
    static Kind[] kinds(String s) {
        Kind[] k = new Kind[s.length()];
        for (int i = 0; i < k.length; i++) k[i] = Kind.values()["PNBRQK".indexOf(s.charAt(i))];
        return k;
    }

    private static final Coat RED = new Coat("red", 0xA5281F, 0x4A1712, 0x3A2418), PLUM = new Coat("plum", 0x5E2A4A, 0xB88A5A, 0x3A2418), MOSS = new Coat("moss", 0x4E6426, 0xC2B070, 0x5A3A20),
        SLATE = new Coat("slate", 0x3F78B8, 0x243A5C, 0x2A1E18), RUST = new Coat("rust", 0xB85A1E, 0x3E2A22, 0x4A2E1C), NIGHT = new Coat("night", 0x6A6076, 0xC83A2A, 0x1A1416);

    private static float by;

    private static Style s(float level) {
        // How good a team is, 0..1. Found by letting robot players try every match many times (desktop Tune).
        float l = U.clamp(level + by, 0, 1.4f);
        return new Style().feet(0.77f + 0.25f * l).mind(0.60f - 0.42f * l, 0.05f + 0.95f * l, -0.72f + 0.36f * l, 0.05f + 0.9f * l).defend(0.10f + 0.65f * l, 1, 0)
            .keeper(2.8f + 1.4f * l, 0.155f - 0.06f * l, 1.05f + 0.15f * l).glove(0.42f + 0.40f * U.step(0.35f, 0.8f, l)).read(U.step(0.10f, 0.55f, l)).draw(0.54f - 0.28f * l);
    }

    public static final Team[] ALL = make(0);

    /** All teams, each better or worse by the same step. */
    static Team[] make(float more) {
        by = more;
        return new Team[]{
            // Mill Pond: soft snow, everything to learn.
            new Team("Pond Pages", RED, "PPP", "Slow, and new to the ice", "Make their keeper slide", 0, new Style().feet(0.32f).range(20f).tries(0).mind(0.8f, 0, -9f, 0).defend(0, 1, 0).keeper(1.7f, 0.24f, 0.8f).glove(0.25f).draw(1.0f).helps(1)),
            new Team("Millers", RED, "PPP", "They stay in front of the goal", "Pass across, then shoot", 1, s(0.18f).feet(0.64f).mind(0.7f, 0.10f, -0.70f, 0.1f).defend(0.08f, 1, 0).keeper(2.95f, 0.15f, 1.05f).draw(0.7f).helps(0.75f)),
            new Team("Bakers", RED, "PRP", "Two come for the puck at once", "Come close, then lunge", 4, s(0.20f).feet(0.60f).mind(0.65f, 0.15f, -0.60f, 0.1f).defend(0.15f, 2, 0).draw(0.65f).helps(0.6f)),
            new Team("Night Watch", RED, "RPR", "Hard to knock over", "Cut out their passes", 3, s(0.24f).feet(0.68f).slips().helps(0.5f)),
            new Team("Bell Ringers", RED, "PNP", "They would rather pass than shoot", "Get in front of him, then lunge", 3, s(0.32f).feet(0.72f).slips().mind(0.5f, 0.6f, -0.5f, 0.5f).helps(0.4f)),
            new Team("Mill Masters", RED, "RNP", "They stay with their man", "Pass across, then shoot", 1, s(0.42f).feet(0.76f).defend(0.2f, 1, 1).helps(0.3f)),
            // Canal Street: planks.
            new Team("Bargemen", SLATE, "RRP", "Slow and strong", "Pass round them off the planks", 6, s(0.48f).planks()),
            new Team("Fish Sellers", SLATE, "PPN", "Two chase the puck", "Pass early, over black ice", 2, s(0.60f).defend(0.35f, 2, 0).planks()),
            new Team("Lamplighters", SLATE, "BPP", "They wait in the passes", "Use the planks", 6, s(0.66f).defend(0.2f, 1, 2).planks()),
            new Team("Bridge Guards", SLATE, "RBR", "They lunge a lot", "Turn away, then go past", 7, s(0.58f).defend(1.0f, 1, 0).planks().wild()),
            new Team("Rope Makers", SLATE, "PQP", "They pass, pass and shoot", "Get in front of him, then lunge", 3, s(0.75f).slips().mind(0.38f, 0.85f, -0.36f, 0.7f).planks()),
            new Team("Mayor's Men", SLATE, "QRB", "They pass well and wait well", "Make their keeper slide", 1, s(0.70f).defend(0.4f, 1, 2).planks()),
            // Reed Lake: stones.
            new Team("Duck Hunters", MOSS, "PPQ", "They shoot at every chance", "Take your own rebounds", 5, s(0.53f).mind(0.3f, 0.3f, -0.6f, 0.5f).glove(0.10f).tries(8).bold(1)),
            new Team("Weavers", MOSS, "QPP", "Their queen passes over white ice", "Get in front of him, then lunge", 3, s(0.51f).slips().mind(0.26f, 0.8f, -0.34f, 0.8f)),
            new Team("Frog Catchers", MOSS, "NPN", "Very fast", "Let them come, then lunge", 4, s(0.66f).defend(0.6f, 2, 0)),
            new Team("Eel Fishers", MOSS, "BBP", "Long sticks everywhere", "Wait until the red ring is gone", 1, s(0.62f).defend(0.3f, 1, 2)),
            new Team("Marsh Riders", MOSS, "NNN", "Three knights: fast, but wide turns", "Turn away when one lunges", 7, s(0.94f).defend(0.5f, 1, 1)),
            new Team("Old Herons", MOSS, "BQB", "They wait for one mistake", "Black ice, quick passes", 2, s(0.87f).tries(0).defend(0.35f, 1, 2)),
            // Ship Harbour: pools.
            new Team("Deckhands", RUST, "PRN", "They send it deep and chase", "Turn away from the first one", 7, s(0.80f).dump().defend(0.6f, 2, 0)),
            new Team("Net Menders", RUST, "QBP", "A keeper far out", "Pass across behind him", 1, s(0.76f).keeper(3.0f, 0.13f, 1.75f)),
            new Team("Oarsmen", RUST, "RRK", "Heavy, with a hard shot", "Turn away when they lunge", 7, s(1.18f).defend(0.9f, 1, 1).planks()),
            new Team("Shipwrights", RUST, "KRB", "They shoot from further out", "Get close, then lunge", 4, s(0.66f).mind(0.32f, 0.4f, -0.55f, 0.6f).range(13).tries(3).bold(0.5f).planks()),
            new Team("Harbour Guard", RUST, "RBN", "They stay with their man", "Pass across, then shoot", 1, s(1.06f).defend(0.55f, 1, 1).planks()),
            new Team("Captains", RUST, "KQN", "A king who takes the puck with ease", "Get in front of him, then lunge", 3, s(0.72f).slips().mind(0.22f, 1, -0.32f, 1).planks()),
            // High Glacier: slopes.
            new Team("Goatherds", PLUM, "NPQ", "A fast knight and a nimble queen", "Make their keeper slide", 1, s(0.52f).mind(0.24f, 0.8f, -0.33f, 0.8f)),
            new Team("Rope Team", PLUM, "RBR", "They stay in front of the goal", "Shoot, then take the rebound", 5, s(0.60f).defend(0.5f, 1, 0).glove(0.10f)),
            new Team("Snow Diggers", PLUM, "KRN", "They chase in twos", "Turn away from the first one", 7, s(0.91f).defend(0.8f, 2, 1)),
            new Team("Ice Cutters", PLUM, "NQN", "They race through the middle", "Shut the middle, then lunge", 4, s(0.95f).lane(0).planks()),
            new Team("Avalanche", PLUM, "KKN", "Two kings shoot hard", "Lunge before they shoot", 4, s(0.72f).mind(0.2f, 0.7f, -0.38f, 1).planks()),
            new Team("Mountain Kings", PLUM, "KBQ", "Good at everything", "Make the keeper slide twice", 1, s(0.90f).defend(0.6f, 1, 2).planks()),
            // Castle Moat: soft ice.
            new Team("Kitchen Crew", NIGHT, "PPQ", "Small, and quick to turn", "Pass over the dark, quick ice", 2, s(0.81f).mind(0.2f, 0.8f, -0.35f, 1).planks()),
            new Team("Stable Riders", NIGHT, "NNQ", "They slip past whoever rushes", "Get close, then lunge", 4, s(0.87f).slips().defend(0.7f, 1, 1).planks()),
            new Team("Chapel Choir", NIGHT, "BQB", "Quick passes, long sticks", "Get in front of him, then lunge", 3, s(0.84f).slips().defend(0.5f, 1, 2).planks()),
            new Team("Tower Guards", NIGHT, "RRK", "A wall with a big shot", "Off the planks", 6, s(0.76f).defend(0.8f, 1, 0).planks()),
            new Team("Queen's Court", NIGHT, "QNQ", "Queens pass over white ice", "Get close, then lunge", 4, s(0.96f).slips().defend(0.7f, 1, 1).planks()),
            new Team("The King's Own", NIGHT, "KQR", "Strong everywhere, quickest keeper", "Everything you know", -1, s(0.99f).defend(0.8f, 1, 2).keeper(4.9f, 0.07f, 1.25f).planks().bold(0.15f)),
        };
    }
}
