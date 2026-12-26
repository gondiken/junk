package shine.game;

/** All the words of the story, kept few. Pieces: arm, shoes, eye, bell, cloak. */
final class Story {
    static final String[] LAND = {"The harbour", "The river", "The orchard", "The theatre", "The palace", "The workshop"};
    static final String[] THEME = {"harbour", "river", "orchard", "theatre", "palace", "work"};
    static final int[] FIRST = {0, 8, 16, 24, 32, 40, 45};
    static final String[] WHO = {"Marta", "Nilo", "Old Bas", "Sela", "Gorm"};
    /** The beginning, one line a picture; the rest is shown in play. */
    static final String[] START = {"A town, laid stone by stone.", "A hand came and took their stones.", "Out of them, it made you."};
    static final String[] CLAIM = {"That arm... it's mine.", "Those are my shoes.", "You look at me with my own eye.", "My bell. It rang when I sang.", "That cloak kept my men warm."};
    static final String[] MINE = {"My arm!", "My shoes!", "My eye!", "My bell!", "My cloak!"};
    static final String[] PIECE = {"her arm", "his shoes", "his eye", "her bell", "his cloak"};
    static final String[] LOSE = {"Your throws get shorter", "You walk slower", "Your light gets smaller", "You can't call the flame", "You have one stone less"};
    static final String[] FRIEND = {"Marta joins you. Throw to her: her light goes through people.", "Nilo joins you. The flame flies home twice as fast.", "Old Bas joins you. He carries a lantern of his own.", "Sela joins you. When you are hurt, her song stops them all.", "Gorm joins you. His shield takes a blow for you."};
    /** The same in few words, for the choice. */
    static final String[] BRINGS = {"Marta comes along: her light goes through people", "Nilo comes along: the flame flies home twice as fast", "Old Bas comes along with a lantern of his own", "Sela comes along: if you're hurt, her song stops them", "Gorm comes along: his shield takes a blow for you"};
    static final String[] GAIN = {"Your light goes through people, and no thief can hold it", "You run much faster", "Your light reaches much further", "Calling the flame stops everyone near you", "You carry three more stones"};
    static final String[] STAYS = {"Marta stays in the dark.", "Nilo stays in the dark.", "Bas stays in the dark.", "Sela stays in the dark.", "Gorm stays in the dark."};
    static final String[] THANKS = {"I can hold my nets again!", "Look at me run!", "I see you. I really see you.", "Listen... it still rings.", "I stand with you now."};
    static final String[] LEFT = {"...", "I'll wait here, then.", "Go on. I can't see you leave.", "...", "You of all people."};
    /** What the walls show after each great one, then the last one. */
    static final String[] TALE = {"A night of storm. The lamp was out, and everyone was at sea.", "A child took the flame and climbed.", "The lamp burned. All the boats came home.", "Only the child did not.", "So the mother laid her child in stone, from the best of everyone."};
    static final String[] FLAME = {"Gold", "Blue", "Green", "Red", "Rose", "Falcon"};
    static final String[] FLAMES = {"The flame you know.", "Whoever it hits stands still for a while.", "Its first dark wall throws it back like gold.", "Slower, but every hit counts one more.", "It leaps on to one more person nearby.", "It bends towards people on its way."};
    static final String[] GIVER = {"", "The glassblower", "The gardener", "The smith", "The harpist", "The falconer"};
    static final String[] LESSON = {"Light holds them still", "Gold makes it stronger", "On the way back", "Catch the thief", "They help you back", "The hand follows light", "Leapers"};
    /** What is said in the memories: at the start, half way, at the end. Two for each land. */
    static final String[][] MEMORY = {
        {"There you are! The whole quay hears you laugh.", "Cold hands? Here, take my red sleeve.", "Keep it. It looks better on you."},
        {"The lamp is out. Why is the lamp out?", "Everyone is at sea. My brothers, too.", "Somebody has to climb."},
        {"You run like a duck! Again!", "Blue ones. Too big? You'll grow.", "Faster than the post, you are!"},
        {"The boats can't see the rocks!", "I ran all the way. I can't... the stairs...", "You have my shoes. Go!"},
        {"Apples gone? I saw nothing. Nothing at all.", "Look into the dark, slowly. See? Like me.", "Now you have my eye for it."},
        {"From here I can see all the boats.", "A little light... on the tower stairs?", "Oh, child. Turn round."},
        {"Again, from the top! You are the moon.", "Take the bell. Ring it, and I'll come.", "I'll always come."},
        {"Ring! Let them hear where the land is!", "That is my bell, up there in the storm!", "Why did it stop?"},
        {"Halt! Who goes... oh. It's you.", "Cold? Take the cloak. Guards don't freeze.", "Don't tell the king."},
        {"Nobody goes up tonight. That's an order.", "...Nobody but you.", "I should have gone myself."},
        {"Hand me the brown ones, love. Like your eyes.", "One more floor, and then we eat.", "Go and light the lamp. I'll be right here."},
        {"The storm! Where are you? Wait for me!", "I can see you! Keep climbing!", "It's burning. It's burning! Now come down."}};
    static final String KNOWN = "They had given you those things once before.";
    /** Rooms before which a lesson is offered, and which one. */
    static int lesson(int room) { switch (room) { case 8: return 4; case 10: return 7; case 11: return 5; case 16: return 6; default: return 0; } }

    /** What the n-th person freed in a room says, or null. The town remembers what you did. */
    static String say(int room, int n, int[] p, int given) {
        switch (room) {
            case 0: return n == 0 ? "I can feel my hands!" : n == 1 ? "Who took our stones?" : n == 2 ? "Is it morning yet?" : n == 4 ? "There are more out there!" : null;
            case 1: return n == 0 ? "My fish! Still fresh?" : n == 2 ? "Marta is out there. She lost an arm." : null;
            case 2: return n == 0 ? "I was a drawing. Brrr." : n == 2 ? "Funny. You have Marta's red sleeve." : null;
            case 3: return n == 1 ? "A big hand came from above." : null;
            case 5: return n == 0 ? "Who are you, little one?" : n == 2 ? "I don't know your face. Do I?" : null;
            case 6: return n == 3 ? "She is behind this curtain." : n == 8 ? "Be kind to her." : null;
            case 8: return n == 0 ? p[0] == 2 ? "Marta waved with both arms!" : "Marta still sits there. One arm." : n == 1 ? "Watch your flame. I'm quick." : null;
            case 9: return n == 0 ? "The river always comes back." : null;
            case 10: return n == 1 ? "Nilo ran the letters. Barefoot now." : null;
            case 11: return n == 0 ? "I'll hold this one down!" : null;
            case 13: return n == 2 ? p[0] == 2 ? "The fisherwoman sent you? Good." : "They say you keep things." : n == 6 ? "Nice shoes. Nilo's, no?" : null;
            case 14: return n == 0 ? "Every storm, we lit the tower." : n == 2 ? "The old lampkeeper had a child." : null;
            case 16: return n == 0 ? given >= 2 ? "You give things back. Word travels." : given == 1 ? "Some say you're good. Some don't." : "Please... don't take my hands too." : n == 1 ? "Don't hold the light when it comes." : null;
            case 17: return n == 1 ? "It only takes the best stones." : null;
            case 18: return n == 0 ? "Sorry about the stones!" : null;
            case 19: return n == 1 ? "Whose hand was that? It wept." : null;
            case 20: return n == 4 ? "Bas can't find his own trees." : null;
            case 21: return n == 2 ? "One green eye. Hm. Like Bas." : null;
            case 24: return n == 0 ? "We played it every year: The Lampchild." : null;
            case 25: return n == 1 ? "A child climbs, the boats come home." : null;
            case 26: return n == 1 ? "Nobody liked how it ended." : null;
            case 27: return n == 0 ? given >= 3 ? "You're getting thin. Are you all right?" : given == 0 ? "You shine. We don't." : p[4] == 2 ? "Aren't you cold, dear?" : "Your cloak has a hole, dear." : null;
            case 28: return n == 5 ? "I was in one of those boats." : null;
            case 29: return n == 1 ? "So were we all." : null;
            case 32: return n == 0 ? "The curtains hide empty places." : null;
            case 33: return n == 1 ? "She used to lay our floors." : null;
            case 34: return n == 3 ? "Her child had brown eyes. Both." : null;
            case 35: return n == 0 ? "She only wants one thing." : null;
            case 36: return n == 2 ? "The hand is hers." : null;
            case 37: return n == 1 ? given >= 4 ? "There's hardly any of you left!" : given == 3 ? "Oh. You're half gone, little one." : "You wear half the town." : null;
            case 40: return n == 0 ? "She made us first." : n == 1 ? "We came out wrong." : n == 2 ? "You're the best one." : null;
            case 41: return n == 0 ? "Will you leave us, too?" : null;
            case 43: return n == 4 ? "Everyone is awake. Go to her." : null;
            default: return null;
        }
    }
    /** The last pictures: by how many got back what was theirs. */
    static int ending(int given) { return given == 0 ? 0 : given < 3 ? 1 : given < 5 ? 2 : 3; }
    static String[] end(int given) {
        if (given == 5) return new String[]{"You had nothing left but the flame.", "Then Marta gave a stone. Then Nilo. Then everyone.", "Laid by all of them, you were yourself.", "And she went out, and lit the lamp."};
        if (given == 0) return new String[]{"She has her child, perfect and golden.", "Five people went home without what was theirs.", "The hall is very quiet."};
        String n = new String[]{"", "One friend", "Two friends", "Three friends", "Four friends"}[given], rest = new String[]{"", "Four people", "Three people", "Two people", "One person"}[given];
        if (given < 3) return new String[]{"She held you, and would not let go.", n + (given == 1 ? " came, and gave you a stone." : " came, and gave you a stone each."), "The lamp burns low. " + rest + " went home without what was theirs."};
        return new String[]{"There was little left of you. She wept.", n + " gave you a stone each.", "The lamp burns. But " + rest.toLowerCase() + " went home without what was theirs."};
    }
}
