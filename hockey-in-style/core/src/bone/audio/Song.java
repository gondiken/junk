package bone.audio;

/**
 * The songs of the rink band, all written for Hockey in Style: six for the pages, five for the ice and six for goals and wins.
 *
 * A bar has sixteen signs, or eight when nothing falls between the quavers.
 * Tune: 1 to 7 are the notes of the scale, a to g the same an octave lower, A to G an octave higher; j and k are the flat third and seventh, J the flat third
 * above. "-" holds a note and "." is silence.
 * Chords: the note they stand on (v: the flat seventh), then m for minor, M for a major seventh, s for a seventh; two in a bar are joined with "/".
 * Bass and riff: 1, 3, 5, 6, 7 (flat) and 8 over the chord, 4 for the fifth below.
 * Guitar: P a power chord that rings, x the same choked, c a clean chord cut short, u a softer one. Keys: h a held chord, x a short one. Drums: how hard, 1 to 9.
 */
final class Song {
    static final int ORGAN = 0, BRASS = 1, FUZZ = 2, TWANG = 3, PIANO = 4, BELL = 5, KINDS = 6;
    private static final String NONE = "................", BACK = "....9.......9...";

    final String name;
    /** Beats a minute; how much longer the first of two steps is; semitones over C; and a loudness that makes all songs alike. */
    final float pace, swing;
    final int key;
    float level = 1;
    String[] chordsA, chordsB, a, b;
    /** Who has the tune in A and B, and in a and b, where everybody plays. */
    final int[] lead;
    int under = BRASS, keys = ORGAN;
    String bass, guitar = NONE, hold = NONE, riff = NONE, kick, snare = BACK, hat = "6.4.6.4.6.4.6.4.", open = NONE, clap = NONE, tamb = NONE;
    /** A and B: the themes; a and b: the same with everybody; i: beat and bass alone, o: the crowd claps along to the organ. */
    String order = "iABaobAb";

    private Song(String name, float pace, float swing, int key, int... lead) { this.name = name; this.pace = pace; this.swing = swing; this.key = key; this.lead = lead; }
    private Song tuneA(String c, String t) { chordsA = c.split(" "); a = t.split(" "); return this; }
    private Song tuneB(String c, String t) { chordsB = c.split(" "); b = t.split(" "); return this; }
    private Song low(String bass, String kick) { this.bass = bass; this.kick = kick; return this; }
    private Song guitar(String g) { guitar = g; return this; }
    private Song keys(int who, String h) { keys = who; hold = h; return this; }
    private Song riff(int who, String r) { under = who; riff = r; return this; }
    private Song drums(String snare, String hat, String open, String clap, String tamb) { this.snare = snare; this.hat = hat; this.open = open; this.clap = clap; this.tamb = tamb; return this; }
    private Song order(String o) { order = o; return this; }
    private Song level(float l) { level = l; return this; }

    static char at(String bar, int step) { return bar.length() == 16 ? bar.charAt(step) : (step & 1) == 0 ? bar.charAt(step >> 1) : '-'; }
    /** In a bar of eight signs a silence lasts two steps, and so does a short note. */
    static int hold(String bar, int step) {
        int n = 1;
        while (step + n < 16 && at(bar, step + n) == '-') n++;
        return n;
    }

    private static final int[] SCALE = {0, 2, 4, 5, 7, 9, 11};
    /** Semitones over the key for a sign of a tune, or -99. */
    static int note(char c) {
        if (c >= '1' && c <= '7') return SCALE[c - '1'];
        if (c >= 'a' && c <= 'g') return SCALE[c - 'a'] - 12;
        if (c >= 'A' && c <= 'G') return SCALE[c - 'A'] + 12;
        return c == 'j' ? 3 : c == 'k' ? 10 : c == 'J' ? 15 : -99;
    }

    /** Root, third, fifth and top of the chord at a step. */
    static void chord(String bar, int step, int[] out) {
        int cut = bar.indexOf('/');
        String c = cut < 0 ? bar : step < 8 ? bar.substring(0, cut) : bar.substring(cut + 1);
        int r = c.charAt(0) == 'v' ? 10 : SCALE[c.charAt(0) - '1'];
        char q = c.length() > 1 ? c.charAt(1) : ' ';
        out[0] = r > 6 ? r - 12 : r; out[1] = q == 'm' ? 3 : 4; out[2] = 7; out[3] = q == 'M' ? 11 : q == 's' ? 10 : 12;
    }

    static final Song[] MENU = {
        // The rink organ and a rock and roll band.
        new Song("Doors Open", 144, 0, 0, ORGAN, BRASS, ORGAN, FUZZ)
            .tuneA("1 1 5 1 1 4 5 1", "5.56.5A- --6-5--- 5.56.5B- --A-5--- 5.56.5A- C-B-A-6- 5-7-B-7- A--.A...")
            .tuneB("4 4 1 1 2m 2m 5 5", "A.A.C-A- 6---..6A C.C.E-C- A---..5A D.D.F-D- B-A-..AB D-C-B-7- 5-5-6-7-")
            .low("1.1.3.3.5.5.6.5.", "9.......9.9.....").guitar("x.x.P...x.x.P...").keys(PIANO, "..x...x...x...x.").riff(BRASS, "........8.8...5.")
            .drums(BACK, "6.4.6.4.6.4.6.4.", NONE, "....7.......7...", "4.6.4.6.4.6.4.6."),
        // A twangy guitar on a frozen beach.
        new Song("Wave of Ice", 160, 0, -5, TWANG, ORGAN, TWANG, BRASS)
            .tuneA("1 1 6m 6m 4 5 1 5", "55565.3. 5--6--5- AAABA.6. A--B--A- CCCDCA6A B--C--D- E-C-A-5- 7-6-5---")
            .tuneB("4 4 1 1 4 4 5 5", "C---A--- 6---A--- 5---A--- C------- D---C--- A---C--- B---D--- G---D-B-")
            .low("1.1.1.1.5.5.5.5.", "9.....9...9.....").guitar("c.c.c.c.c.c.c.c.").keys(ORGAN, "h...............").riff(BRASS, "............5.8.")
            .drums("....9.9.....9...", "7.5.7.5.7.5.7.5.", NONE, NONE, "..6...6...6...6."),
        // Off the beat, with horns.
        new Song("Hop the Boards", 152, 0, 2, BRASS, ORGAN, BRASS, TWANG)
            .tuneA("1 6m 4 5 1 6m 4/5 1", "3.35--3. A--6--.. 6.6A--6. 5-4-2-g- 3.35--3. C--A--.. D-C-B-7- A--.5-5-")
            .tuneB("4 5 3m 6m 4 5 1 1", "A-ABC--- B-BCD--- B-BA7--- C-A-6--- A-ABC--- B-BCD--- E-DCD-C- A-......")
            .low("1...3...5...6...", "9.......9.......").guitar("..c...c...c...c.").keys(ORGAN, "..x.x...x.x.x...").riff(BRASS, "......5.8.......")
            .drums(BACK, "5.7.5.7.5.7.5.7.", NONE, "....6.......6...", NONE),
        // Mirror balls over the ice.
        new Song("Glitter Skates", 120, 0, 5, PIANO, FUZZ, BRASS, PIANO)
            .tuneA("4 5 3m 6m 4 5 1 1", "A---..A-C-A-6--- B---..B-D-B-7--- B-..7-..5-7-B--- C-B-A-6-A------- A---..A-C-A-6--- B---..B-D-C-B--- E---D-C-..A-C--- A-......5-6-A-..")
            .tuneB("6m 4 1 5 6m 4 1 5", "..E-E-E-D-C-A--- ..C-C-C-D-C-A--- ..G-G-E-D-C-E--- D-------..B-C-D- ..E-E-E-D-C-A--- ..C-C-C-D-E-C--- E-D-C-A-C---E--- D---........5-7-")
            .low("1.8.1.8.1.8.1.85", "9...9...9...9...").guitar("..cu..c...cu..c.").keys(PIANO, "x..x..x.....x...").riff(BRASS, "..........8.8.5.")
            .drums(BACK, "4.4.4.4.4.4.4.4.", "..7...7...7...7.", BACK, NONE),
        // Stamp, stamp, clap.
        new Song("Big Boots", 70, 0.32f, -3, FUZZ, ORGAN, BRASS, FUZZ)
            .tuneA("1 4/1 1 5/1", "5-5A--5-6-5-3--- 4-46--4-5-3-1--- 5-5A--5-6-5-A-B- D--CB-7-A---....")
            .tuneB("4/1 4/1 4/1 2m/5", "6-6A--C-5-5A--C- 6-6A--C-5---3--- 6-6A--C-E--DC-A- D--CA-6-B---7---")
            .low("1..11.3.5..55.6.", "9.9...9.9.9...9.").guitar("P..xP...P..xP...").keys(ORGAN, "..x...x...x...x.").riff(BRASS, "......8.......5.")
            .drums("....9.......9...", "6..46..46..46..4", NONE, "....9..5....9..5", "..5...5...5...5.").order("iABabobAB"),
        // Twelve bars of piano.
        new Song("Zamboni Boogie", 164, 0, -2, PIANO, BRASS, ORGAN, PIANO)
            .tuneA("1 1 1 1s 4 4 1 1 5 4 1 5", "..5A.5A. C-A-6-5- ..5A.5A. C-JCA--- ..6A.6A. J-C-A-6- ..5A.5A. C-A-6-5- D-D.B-7- C-C.A-6- 5-6-5-3- 7-..5-7-")
            .tuneB("1 4 1 1s 4 4 1 1 5 4 1 5", "E--C--A- ..6A6--- E--C--A- k---A-C- F--D--A- ..6AJ--- E--C--A- 5-6-A--- G-F-D-B- F-C-A-6- E-C-A-5- 7---B---")
            .low("1.3.5.6.7.6.5.3.", "9.......9.......").guitar("x.x.x.x.x.x.x.x.").keys(ORGAN, "h...............").riff(BRASS, "......8.....8...")
            .drums(BACK, "7.4.7.4.7.4.7.4.", NONE, NONE, "....6.......6...").order("iABaob"),
    };

    /** For the ice: more riff, less tune, and always pushing on. */
    static final Song[] PLAY = {
        new Song("Full Tilt", 150, 0, 0, FUZZ, ORGAN, BRASS, FUZZ)
            .tuneA("1 1 v 4 1 1 4/5 1", "5--5--A- --5-6-5- k--k--D- C---A--- 5--5--A- --C-E--- D-C-B-C- A---....")
            .tuneB("6m 4 1 5 6m 4 5 5", "E-E-D-C- A---C--- E-E-D-E- D------- E-E-D-C- A---C--- D-D-E-D- B---D---")
            .low("1.1.1.1.1.1.1.1.", "9.....9.9.9.....").guitar("P..x.xP.x.x.P.x.").riff(BRASS, "........8..8..5.").keys(ORGAN, "h...............")
            .drums(BACK, "7.4.7.4.7.4.7.4.", NONE, NONE, "..5...5...5...5.").order("iAigBaigAb"),
        new Song("Loose Laces", 108, 0.12f, 3, ORGAN, BRASS, TWANG, ORGAN)
            .tuneA("1s 1s 4s 1s", "5..5..k.5..3.1.. ......1.3.5.k.A. A..A..J.A..6.4.. 5..3..1.......1.")
            .tuneB("4s 4s 1s 1s 2m 2m 5s 5s", "A---6-4-..6-A--- J---D-A-........ E---C-A-..C-E--- E-C-A-5-........ D---A-6-..A-D--- F---E-D-........ F---D-B-..B-D--- 5.5.6.6.7.7.B.B.")
            .low("1..1..7.8..5.71.", "9..5..9...9..5..").guitar("..cu..c.u.cu..cu").riff(BRASS, "8.....7.........").keys(PIANO, "...x..x.....x...")
            .drums("....9..3.3..9..3", "6464646464646464", NONE, "....7.......7...", NONE).order("igABgabgB"),
        new Song("Breakaway", 168, 0, -3, TWANG, BRASS, TWANG, ORGAN)
            .tuneA("6m 6m 4 5 6m 6m 3m 6m", "6.6.A.6. C-B-A--- 6.6.A.C. D-C-B--- E.E.D.C. A-C-6--- 7-7-B-7- 6---....")
            .tuneB("4 5 1 1 4 5 6m 6m", "C--A--C- D--B--D- E---C--- E-D-C-5- C--A--C- D--B--D- E------- 6.6.7.7.")
            .low("1.1.8.1.1.1.8.5.", "9.....9...9.....").guitar("x.x.x.x.x.x.P...").riff(BRASS, "..........5.8...").keys(ORGAN, "h...............")
            .drums("....9.9.....9...", "7.5.7.5.7.5.7.5.", NONE, NONE, "..6...6...6...6.").order("igABgabgB"),
        new Song("Lights and Boards", 128, 0, 1, PIANO, BRASS, FUZZ, ORGAN)
            .tuneA("4 5 6m 1 4 5 1 1", "C---..A-..C-D--- D---..B-..D-E--- E---..C-..A-C--- C-B-A-5--------- C---..A-..C-D--- D---..B-..D-G--- E---D---C---A--- C-------........")
            .tuneB("2m 5 1 6m 2m 5 1 1", "6-6-..6-A---6--- 7-7-..7-B---D--- C-C-..C-E---C--- A-A-..A-C---A--- 6-6-..6-A---D--- 7-7-..7-B---D--- C---E---G---E--- C-------5-6-7-B-")
            .low("..1.1.1...1.1.1.", "9...9...9...9...").guitar("..c...c...c...c.").riff(BRASS, "8..8..8.........").keys(PIANO, "x..x..x...x..x..")
            .drums(BACK, "4.4.4.4.4.4.4.4.", "..7...7...7...7.", BACK, "3.3.3.3.3.3.3.3.").order("igABgabgB"),
        new Song("Five on Three", 172, 0, -2, BRASS, ORGAN, FUZZ, BRASS)
            .tuneA("1 5 6m 4 1 5 4 5", "A.A.B.C. B--7--5- A.A.B.C. C--A--6- E.E.D.C. D--B--D- C.C.A.6. B-A-7-5-")
            .tuneB("4 4 1 1 5 5 1 1", "A-C-A-C- F---C-A- G-E-C-E- C------- B-D-B-D- G---D-B- A-B-C-D- E-C-A---")
            .low("1...3...5...3...", "9.......9.......").guitar("..c...c...c...c.").riff(BRASS, "........5.5.8...").keys(ORGAN, "..x...x...x...x.")
            .drums(BACK, "6.6.6.6.6.6.6.6.", NONE, NONE, "..5...5...5...5.").order("igABgabgB"),
    };

    /** For goals and wins: everybody from the first beat, and straight into the best part. */
    static final Song[] PARTY = {
        new Song("In the Net", 148, 0, 0, BRASS, FUZZ, ORGAN, BRASS)
            .tuneA("1 4 1 5 1 4 5 1", "5-A-C-A- D-C-A--- 5-A-C-A- B---5--- 5-A-C-A- D-C-D-F- D-B-7-B- A-A-A...")
            .tuneB("4 1 5 1 4 1 2m 5", "F-F-F-D- E-E-D-C- D-D-C-B- C---5-A- F-F-F-D- E-E-D-C- A-C-D-F- D---B---")
            .low("1.1.3.3.5.5.6.5.", "9.....9.9.9.....").guitar("P...x.x.P...x.x.").riff(BRASS, "........8.8.8...").keys(PIANO, "..x...x...x...x.")
            .drums(BACK, "7.4.7.4.7.4.7.4.", NONE, BACK, "4.6.4.6.4.6.4.6.").order("abab"),
        new Song("Everybody on the Ice", 126, 0, 3, BRASS, ORGAN, BRASS, PIANO)
            .tuneA("1 1 5 5 5 5 1 1", "E-E-..E-D-C-A-C- G-G-..G-E-D-C-A- D-D-..D-C-B-7-B- F-F-..F-D-C-B--- D-D-..D-C-B-7-B- F-F-..F-D-C-B-7- E-E-..E-D-C-A-C- A---A---........")
            .tuneB("4 1 5 1 4 1 5 1", "A-A-C-A-..A-C-D- C-C-E-C-..C-E--- B-B-D-B-..B-D-E- C---A---5------- A-A-C-A-..A-C-D- E-E-G-E-..E-G--- G-F-E-D-C-B-7-B- A---A---........")
            .low("1..5..8.1..5..5.", "9..4..9.9..4..9.").guitar("..c.uc.u..c.uc.u").riff(BRASS, "......8.....8.8.").keys(PIANO, "x..x..x...x.x...")
            .drums("...6..6....6.6..", "7455745574557455", NONE, BACK, "5.5.5.5.5.5.5.5.").order("abab"),
        new Song("Lift the Cup", 74, 0.32f, 0, FUZZ, BRASS, BRASS, FUZZ)
            .tuneA("1/4 1/5 1/4 5/1", "C--CA-C-D--DC-A- C--CA-5-7-5-7-B- C--CA-C-D--DE-F- G--FE-D-C---A---")
            .tuneB("4/1 5/1 4/1 5", "F--FE-D-E---C--- D--DC-B-C---A--- F--FE-D-E---G--- F-E-D-C-B---D---")
            .low("1..11.3.5..55.6.", "9.9...9.9.9...9.").guitar("P..xP...P..xP...").riff(BRASS, "......8.......5.").keys(ORGAN, "..x...x...x...x.")
            .drums("....9.......9...", "7..57..57..57..5", NONE, "....9..5....9..5", "..5...5...5...5.").order("ababab"),
        new Song("Gold on Every Shelf", 124, 0, -2, PIANO, BRASS, BRASS, FUZZ)
            .tuneA("6m 4 1 5 6m 4 1 5", "E---E---D-C-D-E- C-------A---C--- E---E---D-C-E-G- D-------..B-C-D- E---E---D-C-D-E- F---E-D-C---A--- C-D-E-C-G---E--- D---D---........")
            .tuneB("4 5 1 6m 4 5 1 1", "A-..A-..A-C-D-C- B-..B-..B-D-E-D- C-..C-..C-E-G-E- E---C---A------- A-..A-..A-C-D-C- B-..B-..B-D-E-D- G-E-C-E-G-E-C-E- C---C---........")
            .low("1.8.1.8.1.8.1.88", "9...9...9...9...").guitar("..cu..c...cu..cu").riff(BRASS, "............8.8.").keys(PIANO, "x..x..x...x..x..")
            .drums(BACK, "4.4.4.4.4.4.4.4.", "..7...7...7...7.", BACK, "3.3.3.3.3.3.3.3.").order("abab"),
        new Song("Splash of Slush", 166, 0, -5, TWANG, BRASS, TWANG, BRASS)
            .tuneA("1 1 4 4 5 4 1 5", "AACA.AC. E-C-A--- AACA.AC. F-C-A--- DDFD.DF. C-A-6--- 5-A-C-E- D-B-7-5-")
            .tuneB("4 1 4 1 4 1 5 5", "F---D--- E---C--- F---D--- E-C-A-C- F---D--- E---G--- G-F-D-B- 7-7-B-B-")
            .low("1.1.1.1.5.5.5.5.", "9.....9...9.....").guitar("c.c.c.c.c.c.c.c.").riff(BRASS, "............5.8.").keys(ORGAN, "h...............")
            .drums("....9.9.....9...", "7.5.7.5.7.5.7.5.", NONE, "....8.8.....8...", "..6...6...6...6.").order("abab"),
        new Song("Horns Up", 156, 0, 2, BRASS, ORGAN, BRASS, BRASS)
            .tuneA("1 4 1 5 1 4 5 1", "1.3.5.A. D-C-A-6- 5.A.C.A. B---7-5- 1.3.5.A. D-C-A-D- F-D-B-7- A--.A...")
            .tuneB("6m 4 1 5 6m 4 5 1", "C-C.A-C. D-C.A-6. E-E.C-E. D-B-7-B- C-C.A-C. F-F.D-C. B-B.D-B. A--.A...")
            .low("1...3...5...6...", "9.......9.....5.").guitar("..c...c...c...cu").riff(BRASS, "......8...8.....").keys(ORGAN, "..x.x...x.x.x...")
            .drums(BACK, "5.7.5.7.5.7.5.7.", NONE, BACK, NONE).order("abab"),
    };
}
