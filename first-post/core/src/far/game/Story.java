package far.game;

/** The words of the story, and the name of every move. */
final class Story {
    private Story() {}

    /** One letter on arriving at each island and one on leaving. */
    static final String[][] ARRIVE = {
        {"The envelope", "Your first morning on the mailboat Marigold. At the bottom of the sack lies an envelope thirty years late. The ink has run, and all it says is: To whoever is standing at the far post.",
            "Skipper Odile shrugs. \"Ask around. And while you're here, Marrow Quay are a player short.\""},
        {"Up on the moor", "Thistledown has more sheep than people, and the sheep hold their line better. Bram, who minds the gate, turns the envelope over twice.",
            "\"There was a team once. The First Post Eleven, one from every island. I kept their gate. Play for us and I'll tell you what I remember.\""},
        {"Warm ground", "The pitch at Ember Rock is never quite cold. Ishka bakes bread in a hole in the ground and will not discuss business until you have eaten.",
            "\"They never lost a match,\" Ishka says. \"They just stopped. One autumn the ferry timetable changed, and that was that.\""},
        {"Five fields high", "Everything on Saffron is yellow or about to be. Old Teodor watches from the windmill door and calls out passes before you have seen them.",
            "\"Look for the one who is not running yet,\" he says. \"That one will be free.\""},
        {"Weather coming", "It is raining at Fennick Reach, as it was yesterday. The ground is soft, the ball is heavy and nobody seems to mind.",
            "Nell keeps the records here, in a tin. There is a team photograph. Ten people are smiling. The eleventh place is only a gap at the far post."},
        {"Under the panes", "Glasswater grows lemons in houses made of light. Sunniva plays in sandals and never miskicks.",
            "\"The gap? That was how we lined up. We always left the far post open,\" Sunniva says. \"In case somebody turned up.\""},
        {"Boots by the stove", "Hollowfrost clears its pitch by asking everyone to walk to the match the long way round. Someone has built a goalkeeper out of snow and it has not conceded.",
            "Aksel wrote the letter. He says so quite simply, and will not tell you what is in it. \"It isn't addressed to me.\""},
        {"The last stop", "Lastlight is where the mail route ends. The lamps are lit, and along the rail stand people you know: Bram, Ishka, Teodor, Nell, Sunniva, Aksel.",
            "\"Ten of us,\" says Odile, tying up the Marigold and pulling on a very old pair of boots. \"We seem to be a player short.\""}};

    static final String[] LEAVE = {
        "Marrow Quay waves you off with a bag of oranges. Nobody there knew the handwriting, but the harbour master knew the postmark: Thistledown.",
        "Bram walks you to the boat. \"They wore green,\" he says. \"Green and gold. You could see them from the next island.\"",
        "Ishka gives you a loaf for the crossing. Folded in the paper is an old fixture list with one match left unplayed.",
        "Teodor presses a dried flower into your delivery book to mark the page. \"For the final,\" he says, and goes in to see to the mill.",
        "Nell lends you the photograph. On the back is a list of ten names and a blank line, ruled very straight.",
        "Sunniva packs lemons around the envelope to keep it flat. \"Hollowfrost next. Take a scarf. Take two.\"",
        "Aksel stamps the envelope at last, thirty years late. \"First class,\" he says. \"It ought to get there now.\"",
        "You open it in the lamplight. It says: \"Good, you made it. We kept you a place. Same time next week?\" Outside, someone is already putting the nets back up."};

    static final String[][] MOVES = {
        {"Clear morning", "Past the harbour wall", "Two for the ferry", "Low tide", "Pass the salt", "Between the crates", "Over the lobster pots", "Change at the quay", "Gangway", "Harbour Cup"},
        {"Through the gate", "One loose sheep", "Round the back", "There and back", "Gap in the wall", "Seven stones", "Heather underfoot", "Head for the hill", "Borrow it a moment", "Moorland Shield"},
        {"Hot air rising", "Hand to hand", "Black sand", "Steam from the corner", "The long crack", "Doubling back", "Over the ridge", "Ash on the wind", "Before it cools", "Ember Bowl"},
        {"Downhill all the way", "Row by row", "Bees", "The miller's angle", "From field to field", "Lend and return", "Petals at the flag", "Round the haystack", "Harvest run", "Golden Sheaf"},
        {"Stepping stones", "Eel", "Puddle", "Umbrella up", "Ahead of the rain", "Reeds at the corner", "Two dry planks", "Low cloud", "The long way over", "Fenland Plate"},
        {"Refraction", "Back from the glass", "Lemon curl", "Cut and return", "Hothouse corner", "Window to window", "Light gets in", "Clear pane", "Across the lagoon", "Glass Slipper"},
        {"Icicle", "Sledge", "Thin ice", "Four pairs of mittens", "Snow on the bar", "Over the drift", "Lamp to lamp", "Out and in", "The long night", "Midwinter Bell"},
        {"First lamp", "Second lamp", "Round the lighthouse", "Beam", "Tide turning", "Last ferry", "One clear look", "Somebody at the far post", "All of us", "The unplayed match"}};

    static final String[] TIERS = {"Gentle", "Steady", "Brisk"};
    static final String[] TIER_NOTES = {"Slow defenders and roomy goals.", "A little thought before each touch.", "Quick keepers, narrow gaps."};
}
