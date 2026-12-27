package far.game;

/** The words of the story, and the name of every move. */
final class Story {
    private Story() {}

    /** One letter on arriving at each island and one on leaving. */
    static final String[][] ARRIVE = {
        {"The envelope", "Your first morning on the mailboat Marigold. At the bottom of the sack lies an envelope thirty years late. The ink has run, and all it says is: To whoever is standing at the far post.",
            "Skipper Odile shrugs. \"Ask around. And while you're here, Marrow Quay are a player short.\""},
        {"Up on the moor", "Thistledown has more sheep than people, and the sheep hold their line better. Bram, who minds the gate, turns the envelope over twice.",
            "\"There was a team once. Postcard FC, one from every island. I kept their gate. Play for us and I'll tell you what I remember.\""},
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
            "\"Ten of us,\" says Odile, tying up the Marigold and pulling on a very old pair of boots. \"We seem to be a player short.\""},
        {"Next week", "Next week turns out to have a letter in it. News travels by mailboat, and past the end of the old route there are places that never got to play Postcard FC at all.",
            "Red Arches is the first. \"We've been practising for thirty years,\" says Tamsin from the top of a ladder. \"No hurry. But do hurry.\""},
        {"Mind the blossom", "At Petal Bay the trees drop so much pink on the pitch that they sweep the lines free with a broom before every match. Old Hisae has a lantern lit for each guest. There are eleven.",
            "\"In my day somebody always wrote first,\" Hisae says, \"and only then turned up. You did it the other way round. I like that.\""},
        {"Look up", "Tall Timber keeps its houses in the trees, so the crowd is overhead. They lower tea in a basket and advice in a louder voice.",
            "Bo, eight years old, wants to know who stands at the far post these days. Ten people point at you. Bo thinks about it and says, \"I could do that.\""},
        {"The big wheel", "Fairweather is all tents, and from the top of the wheel you can see every island you have played on, with the Marigold's wake drawn between them like string.",
            "Bo has come along in the mail sack, officially as a parcel. \"I'm only watching,\" says Bo, and puts on boots."}};

    static final String[] LEAVE = {
        "Marrow Quay waves you off with a bag of oranges. Nobody there knew the handwriting, but the harbour master knew the postmark: Thistledown.",
        "Bram walks you to the boat. \"They wore green,\" he says. \"Green and gold. You could see them from the next island.\"",
        "Ishka gives you a loaf for the crossing. Folded in the paper is an old fixture list with one match left unplayed.",
        "Teodor presses a dried flower into your delivery book to mark the page. \"For the final,\" he says, and goes in to see to the mill.",
        "Nell lends you the photograph. On the back is a list of ten names and a blank line, ruled very straight.",
        "Sunniva packs lemons around the envelope to keep it flat. \"Hollowfrost next. Take a scarf. Take two.\"",
        "Aksel stamps the envelope at last, thirty years late. \"First class,\" he says. \"It ought to get there now.\"",
        "You open it in the lamplight. It says: \"Good, you made it. We kept you a place. Same time next week?\" Outside, someone is already putting the nets back up.",
        "Tamsin hands over a jar of red dust. \"For the photograph,\" she says. The photograph has eleven people in it now, and one of them is you.",
        "Hisae gives you the eleventh lantern to take aboard. That night the whole crossing smells of cherry wood.",
        "They let Bo down in the tea basket to say goodbye. The basket goes back up empty. Nobody notices until the boat is well out.",
        "On the last evening you take a clean envelope and write on the front: To whoever is standing at the far post. You leave the gap in the line-up where it always was. Bo is already in it."};

    static final String[][] MOVES = {
        {"Clear morning", "Past the harbour wall", "Two for the ferry", "Low tide", "Pass the salt", "Between the crates", "Over the lobster pots", "Change at the quay", "Gangway", "Harbour Cup"},
        {"Through the gate", "One loose sheep", "Round the back", "There and back", "Gap in the wall", "Seven stones", "Heather underfoot", "Head for the hill", "Borrow it a moment", "Moorland Shield"},
        {"Hot air rising", "Hand to hand", "Black sand", "Steam from the corner", "The long crack", "Doubling back", "Over the ridge", "Ash on the wind", "Before it cools", "Ember Bowl"},
        {"Downhill all the way", "Row by row", "Bees", "The miller's angle", "From field to field", "Lend and return", "Petals at the flag", "Round the haystack", "Harvest run", "Golden Sheaf"},
        {"Stepping stones", "Eel", "Puddle", "Umbrella up", "Ahead of the rain", "Reeds at the corner", "Two dry planks", "Low cloud", "The long way over", "Fenland Plate"},
        {"Refraction", "Back from the glass", "Lemon curl", "Cut and return", "Hothouse corner", "Window to window", "Light gets in", "Clear pane", "Across the lagoon", "Glass Slipper"},
        {"Icicle", "Sledge", "Thin ice", "Four pairs of mittens", "Snow on the bar", "Over the drift", "Lamp to lamp", "Out and in", "The long night", "Midwinter Bell"},
        {"First lamp", "Second lamp", "Round the lighthouse", "Beam", "Tide turning", "Last ferry", "One clear look", "Somebody at the far post", "All of us", "The unplayed match"},
        {"Thirty years' practice", "Under the arch", "Ladder", "Dust devil", "Shade at noon", "Flat top", "Prickly", "Echo", "Long shadow", "Sandstone Jug"},
        {"First petal", "Over the bridge", "Eleven lanterns", "Slow pond", "Sweep the lines", "Two roofs", "Paper door", "Upwind", "Branch to branch", "Blossom Bowl"},
        {"Tea in a basket", "Knot", "Between the roots", "Rope bridge", "Advice from above", "Woodpecker", "Ring by ring", "Swing", "Knock on wood", "Old Oak Spoon"},
        {"All the way round", "Striped tent", "One more go", "Balloon", "Helter-skelter", "Candyfloss", "Brass band", "Lights on the wheel", "The parcel", "To whoever comes next"}};

    static final String[] TIERS = {"Gentle", "Steady", "Brisk"};
    static final String[] TIER_NOTES = {"Slow defenders and roomy goals.", "A little thought before each touch.", "Quick keepers, narrow gaps."};
}
