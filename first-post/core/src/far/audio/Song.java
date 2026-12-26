package far.audio;

/**
 * The songs of the band, all written for Football in Style: eight for the menus and six for goals.
 *
 * Every song has two themes, A and B, of eight bars. A bar is written with sixteen signs, or with eight when nothing falls between the quavers.
 * Melody: 1 to 7 are the notes of the scale, a to g the same an octave lower, A to G an octave higher; "-" holds a note and "." is silence.
 * Chords: the note they stand on, then m for minor, M for a major seventh, s for a seventh; two in a bar are joined with "/".
 * Bass: 1, 3, 5, 6 and 8 over the chord, 4 for the fifth below. Arp: 0 to 7, up through the notes of the chord.
 * Strum: D down, u up; x and h are a short and a long chord. Drums: how hard, from 1 to 9.
 */
final class Song {
    static final int WOOD = 0, PLUCK = 1, PAN = 2, BRASS = 3, REED = 4, THUMB = 5, KEYS = 6, ORGAN = 7, GLOCK = 8, CHOP = 9, WHISTLE = 10, HIGH = 11, KINDS = 12;

    /** Beats a minute; how late the second of two steps comes; semitones over the key of the island; and a loudness that makes them all alike. */
    float pace, swing, level = 1;
    int shift;
    String[] chordsA, chordsB, a, b;
    /** Who has the tune in A and B, and who has it when the song comes round again. */
    int[] lead, again;
    /** The second voice under the tune in the full parts, and whether it keeps to the octave. */
    int under = PLUCK;
    boolean octave;
    String bass, strum = "................", arp;
    int strummer = CHOP, picker = PLUCK;
    String kick, clap, block, shake, tick;
    /** The order of the parts: i a start without tune, A and B the themes, a and b the same with everybody, r a breath. */
    String[] order = {"iABarBab", "iaBArbAb"};

    private Song(float pace, float swing, int shift, int leadA, int leadB, int againA, int againB) {
        this.pace = pace; this.swing = swing; this.shift = shift;
        lead = new int[]{leadA, leadB}; again = new int[]{againA, againB};
    }
    private Song tuneA(String chords, String notes) { chordsA = chords.split(" "); a = notes.split(" "); return this; }
    private Song tuneB(String chords, String notes) { chordsB = chords.split(" "); b = notes.split(" "); return this; }
    private Song low(String bass, String kick) { this.bass = bass; this.kick = kick; return this; }
    private Song chords(int who, String strum) { strummer = who; this.strum = strum; return this; }
    private Song picks(int who, String arp) { picker = who; this.arp = arp; return this; }
    private Song hands(String clap, String block, String shake, String tick) { this.clap = clap; this.block = block; this.shake = shake; this.tick = tick; return this; }
    private Song under(int who) { under = who; return this; }
    private Song level(float l) { level = l; return this; }
    private Song party() { order = new String[]{"aBab", "abaB"}; return this; }

    /** The sign at one of the sixteen steps of a bar. */
    static char at(String bar, int step) { return bar.length() == 16 ? bar.charAt(step) : (step & 1) == 0 ? bar.charAt(step >> 1) : '-'; }

    private static final int[] SCALE = {0, 2, 4, 5, 7, 9, 11};
    /** Semitones over the key for a sign of a tune, or -99. */
    static int note(char c) {
        if (c >= '1' && c <= '7') return 12 + SCALE[c - '1'];
        if (c >= 'a' && c <= 'g') return SCALE[c - 'a'];
        if (c >= 'A' && c <= 'G') return 24 + SCALE[c - 'A'];
        return -99;
    }

    /** Root, third, fifth and top of the chord at a step. */
    static void chord(String bar, int step, int[] out) {
        int cut = bar.indexOf('/');
        String c = cut < 0 ? bar : step < 8 ? bar.substring(0, cut) : bar.substring(cut + 1);
        int r = SCALE[c.charAt(0) - '1'];
        char q = c.length() > 1 ? c.charAt(1) : ' ';
        out[0] = r > 6 ? r - 12 : r; out[1] = q == 'm' ? 3 : 4; out[2] = 7; out[3] = q == 'M' ? 11 : q == 's' ? 10 : 12;
    }

    private static final String NONE = "................", BACK = "....9.......9...";

    static final Song[] MENU = {
        // Two guitars that answer each other, and a steel pan.
        new Song(118, 1, 0, PAN, PLUCK, THUMB, PAN).under(WOOD)
            .tuneA("1 4 5 1 1 4 5 1", "5-3-5-A-..5-3--- 6-4-6-A-..6-4--- 7-5-7-B-..A-7-5- 5---3---1-2-3--- 5-3-5-A-..C-A--- 6-A-6-4-..6-A-6- 5-7-B-A-7-6-5-4- 3---1---1.......")
            .tuneB("4 5 1 6m 4 5 1 1", "A---A-6-..A-B--- B---B-7-..5-7--- C---A-5-..A-C--- C-B-A-6-..6-A--- A---A-6-..A-B--- B-A-7-5-..7-B--- A---5---3---5--- A-......1-3-5-6-")
            .low("1..5..8.1..5..3.", "8.....4.8..4....").picks(PLUCK, "0.2.1.3.2.1.4.2.")
            .hands(BACK, "..5..5....5.5...", "4152415241524152", NONE),
        // The first one: strummed strings off the beat, wooden bars and a whistler.
        first(),
        // Evening lights: a steady beat to dance to, and electric keys.
        new Song(119, 1, 3, WHISTLE, BRASS, PAN, KEYS).under(KEYS)
            .tuneA("6m 4 1 5 6m 4 1 5", "..6-A-B-C---B-A- 6-------..4-6-A- ..5-A-B-C---B-A- B-------..7-B-D- ..C-C-B-C---E--- D---C---A------- ..C-C-B-A---5--- 7---7-A-B-------")
            .tuneB("4 5 3m 6m 4 5 1 1", "6.6.6-A-..A.B--- B.B.B-A-..7-5--- 7.7.7-B-..B.C--- C-B-A-7-6-----.. 6.6.6-A-..A.B--- B.B.B-C-..D---C- E-----C---A----- A---........5-6-")
            .low("1.8.1.8.1.8.1.85", "9...9...9...9...").chords(KEYS, "..x..x....x..x..").picks(PLUCK, NONE)
            .hands(BACK, NONE, "2.4.2.4.2.4.2.42", "..7...7...7...7."),
        // A terrace by the sea: soft chords, a reed and a light step.
        new Song(102, 1.05f, -2, REED, WOOD, WHISTLE, REED).under(PLUCK).level(1.06f)
            .tuneA("1M 1M 2m 5s 3m 6m 2m 5s", "3---5--7--6-5--- 3-----..3-5-3-2- 4---6--A--7-6--- 4-----..2-4-2-g- 5---7--B--A-7--- A-----..6-7-A-6- 6-5-4---2---4--- 7---5---2-5-....")
            .tuneB("4M 5s 3m 6m 2m 5s 1M 1M", "A-6-..A-6-..A-B- B-7-..B-7-..B-C- 7-5-..7-5-..7-B- A---6---3-----.. 4-6-..A-6-..4-6- 5-7-..B---A-7-5- 3---5---7---B--- A-----......5-..")
            .low("1.....4.1.....45", "6......36......3").chords(CHOP, "D..D..D...D..D..")
            .hands("....5.......5...", "6..6..6...6..6..", "4242424242424242", NONE),
        // Knees up: strings on every off beat, a walking bass and two horns.
        new Song(136, 1, 2, BRASS, ORGAN, WOOD, BRASS).under(BRASS).level(1.15f)
            .tuneA("1 1 4 4 5 5 1 5", "5.5.A.5. 3.5.3.1. 4.4.6.A. 6--4.... 5.5.7.B. B.7.6.5. 3-1.5-3. 2--.5.6.")
            .tuneB("6m 3m 4 1 6m 3m 4 5", "C--BA-6. 7--A7-5. 6--A6-4. 5---3-5. C--BA-C. B--A7-5. 6-7-A-C- B---5-6-")
            .low("1...3...5...6...", "7.......7.......").chords(CHOP, "..u...u...u...uu")
            .hands(BACK, "....6.......6...", "4.3.4.3.4.3.4.3.", NONE),
        // Kalimba and a rolling low drum.
        new Song(103, 1.08f, -5, THUMB, PAN, WOOD, WHISTLE).under(PLUCK).level(0.92f)
            .tuneA("1 5 6m 4 1 5 6m 4", "5..3..5.A..5..3. 2..g..2.5..2..g. 3..1..3.6..3..1. 1..1..4.6-5-4--- 5..3..5.C..A..5. B..7..5.7..B..A. A..6..3.6..A..B. A..6..5.4-......")
            .tuneB("4 1 5 6m 4 1 5 5", "..6-A-6-A-B-A--- ..5-A-5-A-B-C--- ..B-A-7-5---7--- A-------..6-7-A- ..6-A-6-A-B-A--- ..C-B-A-5---A--- B---B-A-7---5--- 5-......5-6-7-..")
            .low("1..1..5...1.5...", "9..3..5.9..3..5.").chords(KEYS, "x......x..x.....").picks(PLUCK, "....3.2.....4.3.")
            .hands("...7..7....7..7.", NONE, "3.243.243.243.24", NONE),
        // Everybody on the four: organ, bells and tambourine.
        new Song(124, 1.04f, 5, GLOCK, BRASS, REED, GLOCK).under(ORGAN).level(1.12f)
            .tuneA("1 6m 4 5 1 6m 4 5", "5.53-.35 6--5--3. 4.46-.A6 5------. 5.53-.35 A--6--5. 4-6-A-6- B-7-5---")
            .tuneB("4 5 1 6m 4 5 1 1", "A.AA-.6A B.BB-.7B C-B-A-5- 6-A-C--- A.AA-.6A B-C-D-B- C--A--5- A----...")
            .low("1..11.3.5..55.6.", "8.....6.8.6.....").chords(ORGAN, "h.......h.....x.")
            .hands("5...9...5...9...", NONE, NONE, "4.4.7.4.4.4.7.44"),
        // Hands in pockets: a lazy swing with whistling.
        new Song(94, 1.32f, -4, WHISTLE, KEYS, GLOCK, REED).under(WOOD).level(1.08f)
            .tuneA("1 1 4 4 2m 5 1 5", "5--35--35--6A--- 5--3----1--23--- 6--46--46--AB--- A--6----4--56--- 4--24--24--6A--- B--7----5--67--- A--5C--AB--A5--- 3--12---.......e")
            .tuneB("4 5 1 6m 4 5 1 1", "A---6---A--BC--- B---7---5--7B--- C---A---5--AC--- A-------6--76--- A---6---A--BC--- D---C---B--A7--- A--5E--CA--53--- 1-----......5--6")
            .low("1...5..51...6..5", "8......48..4....").chords(CHOP, "...u...u...u...u")
            .hands(BACK, "3..23..23..23..2", NONE, "4...6..34...6..3"),
    };

    /** Shorter, louder and with everybody from the first beat. */
    static final Song[] PARTY = {
        cheer(),
        // Drums of a street parade, and horns.
        new Song(126, 1, 0, BRASS, PAN, BRASS, WHISTLE).under(WOOD).party().level(0.86f)
            .tuneA("1 6m 2m 5 1 6m 2m 5", "5.5.5-..A-..5-.. C.C.C-..A-..6-.. 6.6.6-..D-..A-.. B---7---5-6-7-.. A.A.A-..C-..A-.. E---C-A-6---A--- D-C-A-6-D-C-A-6- B---B.B.B---....")
            .tuneB("4 5 1 1 4 5 1 1", "A-6-A-C-..D-C-A- B-7-B-D-..C-B-7- A-5-A-C-..B-A-5- 3---5---A------- A-6-A-C-..D-C-A- B-7-B-D-..E---D- C---A---5---A--- A-......5-6-7-..")
            .low("1..1..5.1..1..5.", "4..39..34..39..3").chords(CHOP, "D.uD.uD.D.uD.uD.")
            .hands("..6..6....6.6...", "6.4.66.46.4.6.46", "5353535353535353", NONE),
        // Lights up.
        new Song(122, 1, 3, WHISTLE, BRASS, PAN, BRASS).under(KEYS).party().level(0.85f)
            .tuneA("1 5 6m 4 1 5 6m 4/5", "C---C-B-A---5--- B---B-A-7---5--- A---A-7-6---A--- A-6-A-B-C---D--- E---C-C-E---C--- D---B-B-D---B--- C-B-A-C-..A-B-C- D---C---B---7---")
            .tuneB("4 5 1 6m 4 5 1 1", "..D.D.C-D---C-A- ..D.D.C-B---7--- ..C.C.B-C---A-5- A-------6-A-C--- ..D.D.C-D---C-A- ..D.D.C-D---E--- E-C-A-5-E-C-A-5- A---A...........")
            .low("1.8.1.8.1.8.1.88", "9...9...9...9...").chords(KEYS, "..x..x....x..x..")
            .hands("....9.......9..5", NONE, "2.4.2.4.2.4.2.42", "..8...8...8...8."),
        // The horns run up the stairs.
        new Song(140, 1, 2, BRASS, WOOD, BRASS, ORGAN).under(BRASS).party().level(1.12f)
            .tuneA("1 4 1 5 1 4 5 1", "1.3.5.A. D-C-A-6- 5.A.C.A. B---7-5- 1.3.5.A. D-C-A-C- B-BA7-B- A--.A...")
            .tuneB("6m 4 1 5 6m 4 5 1", "C-C.A-C. D-C.A-6. C-B.A-5. B-5-7-B- C-C.A-C. D-D.C-A. 7-7.B-7. A--.A...")
            .low("1...3...5...6...", "8.......8.....5.").chords(CHOP, "..u...u...u...uu")
            .hands(BACK, "....6.......6...", "4.3.4.3.4.3.4.3.", "..5...5...5...5."),
        // Feet and hands on the wooden stand, and a whole terrace whistling.
        new Song(108, 1.05f, -3, WHISTLE, BRASS, ORGAN, PAN).under(ORGAN).party()
            .tuneA("1 4 1 5 6m 4 1/5 1", "5---A---C-B-A--- A-----6-4---6--- 5---A---C-D-E--- D---C---B------- C---C-B-A---C--- D-----C-A---6--- 5-A-C---B---7--- A-------....5-..")
            .tuneB("4 4 1 1 5 5 1 1", "A.A..A.A..D-C--- A-6---..4-6-A--- C.C..C.C..D-C--- A-5---..5-A-C--- B.B..B.B..C-B--- 7-5---..5-7-B--- C---B---A-5-A--- A---............")
            .low("1..1....1..1..5.", "9..9....9..9..6.").chords(ORGAN, "h.......h.......")
            .hands("....9.......9.68", NONE, NONE, "3.3.6.3.3.3.6.3."),
        // Round and round on the pans.
        new Song(124, 1, 0, PAN, WOOD, THUMB, PAN).under(PLUCK).party().level(0.88f)
            .tuneA("1 5 4 1 1 5 4/5 1", "C-A-5-A-C-A-5-A- B-7-5-7-B-7-5-7- A-6-4-6-A-6-4-6- C---A-B-C------- E-C-A-C-E-C-A-C- D-B-7-B-D-B-7-B- D-C-A-6-B-A-7-5- A---A-..........")
            .tuneB("4 1 5 6m 4 1 5 1", "..A-A-A---D-C-A- ..C-C-C---E-D-C- ..B-B-B---D-C-B- A---6---C------- ..A-A-A---D-C-A- ..C-C-C---E-D-C- D---B---7---5--- A---A-..........")
            .low("1..5..8.1..5..3.", "9.....5.9..5..5.").chords(CHOP, "....D..u..u.D.u.").picks(PLUCK, "0.2.1.3.2.1.4.2.")
            .hands(BACK, "..5..5....5.5...", "4152415241524152", NONE),
    };

    private static final String WALK = "3.53.21. 2.g2.ge. 1.36.53. 4.6A.64. 5.35.A.5 6.46.A.6 54.2.42. g25...2.",
        LIFT = "6-.6A.6- 5-.57.5- A-.53.5A C.BA.6-. 6-.6A.B- B-.75.7B A.CA.53- 1-.12.3-";
    private static Song calypso(float pace) {
        Song s = new Song(pace, 1.12f, 0, WOOD, HIGH, PAN, HIGH).under(PLUCK)
            .tuneA("1 5 6m 4 1 4 5 5", WALK).tuneB("4 5 1 6m 4 5 1 1", LIFT)
            .low("1.....5...1.8..5", "8..3......7.....").chords(CHOP, "....D..u..u.D.u.")
            .hands(BACK, "...2..2.6..2..2.", NONE, NONE);
        s.octave = true;
        return s;
    }
    private static Song first() { return calypso(112); }
    /** The lift of the first one, for goals. */
    private static Song cheer() {
        Song s = calypso(118);
        s.order = new String[]{"bAbB", "bBab"};
        return s;
    }
}
