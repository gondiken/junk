package farpost.game;

import farpost.sim.Goal;
import farpost.sim.Kick;
import farpost.sim.Thing;

/** The set pieces: forty-eight small puzzles, six at each ground. */
public final class Pieces {
    private Pieces() {}
    public static final int PER = 6, COUNT = 48;

    /** What a finished kick has to have done. */
    public static final int THROUGH_ALL = 0, SCORE = 1, SCORE_THROUGH = 2, FRAME = 3;

    /** The puzzles are written for a goal 6.4 m wide; this lays them out for a real one. */
    static final float WIDE = Goal.HW / 3.2f, LONG = 1.12f;

    public static final class Piece {
        public final String name, hint;
        final float x, z, keeper;
        final int wall, need;
        final float off, dist, jump;
        final Thing[] things;
        Piece(String name, String hint, int need, float x, float z, float keeper, int wall, float off, float dist, float jump, Thing... t) {
            this.name = name; this.hint = hint; this.need = need; this.x = x * WIDE; this.z = z * LONG; this.keeper = keeper; this.wall = wall; this.off = off; this.dist = dist; this.jump = jump; things = new Thing[t.length];
            for (int i = 0; i < t.length; i++) things[i] = t[i].spread(WIDE, LONG);
        }
        public Kick set(long seed) {
            Kick k = new Kick(seed);
            k.hasKeeper = keeper >= 0;
            if (keeper >= 0) k.keeper.skill(keeper);
            for (Thing t : things) k.things.add(t.copy());
            k.wallJump = jump; k.wallJumps = jump > 0;
            k.setup(x, z, x * 0.05f);
            k.wall(wall, off, dist);
            return k;
        }
        public boolean done(Kick k) {
            int rings = 0;
            for (Thing t : things) if (t.kind == Thing.RING || t.kind == Thing.DISC) rings++;
            boolean all = k.through >= rings;
            return need == THROUGH_ALL ? all : need == SCORE ? k.crossed : need == SCORE_THROUGH ? k.crossed && all : k.hitFrame;
        }
        private String goals() {
            int rings = 0, discs = 0;
            for (Thing t : things) { if (t.kind == Thing.RING) rings++; if (t.kind == Thing.DISC) discs++; }
            return rings == 0 ? "Hit the target" : discs == 0 ? "Through both rings".replace("both", rings > 2 ? "all the" : "both") : rings == 1 ? "Through the ring, then the target" : "Through the rings, then the target";
        }
        public String task() { return need == THROUGH_ALL ? goals() : need == SCORE ? "Score" : need == SCORE_THROUGH ? "Through the ring and in" : "Hit a post or the bar"; }
    }

    private static Thing r(float x, float y, float z, float rad) { return Thing.ring(x, y, z, rad); }
    private static Thing d(float x, float y, float rad) { return Thing.disc(x, y, rad, 1); }
    private static Thing b(float x, float y, float z, float w, float h, float dd, int look) { Thing t = Thing.box(x, y, z, w, h, dd); t.look = look; return t; }
    private static Thing m(float x, float z) { return Thing.dummy(x, z); }

    public static final Piece[] ALL = {
        // Lantern Bay: where the ball goes.
        new Piece("Right down the middle", "The ball goes where your finger finishes.", THROUGH_ALL, 0, 16, -1, 0, 0, 9, 0, d(0, 1.2f, 0.75f)),
        new Piece("Top left", "Finish the swipe in the corner.", THROUGH_ALL, 0, 18, -1, 0, 0, 9, 0, d(-2.45f, 1.75f, 0.6f)),
        new Piece("Along the grass", "End below the crossbar's shadow to keep it down.", THROUGH_ALL, 1, 17, -1, 0, 0, 9, 0, d(2.4f, 0.45f, 0.5f)),
        new Piece("Up and over", "A gentler swipe climbs higher.", SCORE, 0, 20, -1, 3, 0, 9, 0),
        new Piece("Boathook", "Draw a curve and the ball follows it.", SCORE, 0, 20, -1, 0, 0, 9, 0, b(0, 1.3f, 9, 1.5f, 1.3f, 0.2f, 1)),
        new Piece("Through the lifebelt", "", SCORE_THROUGH, 2, 19, -1, 0, 0, 9, 0, r(0.4f, 1.9f, 6, 0.6f)),
        // Orchard Lane: round things.
        new Piece("Round the scarecrow", "Start outside, come back in.", THROUGH_ALL, 0, 20, -1, 0, 0, 9, 0, m(0, 10), m(-0.55f, 10), m(0.55f, 10), d(0, 0.9f, 0.6f)),
        new Piece("Crate stack", "", SCORE, -4, 20, -1, 0, 0, 9, 0, b(-2.4f, 0.9f, 11, 1.0f, 0.9f, 0.5f, 0), b(-1.6f, 0.6f, 9, 0.8f, 0.6f, 0.5f, 0)),
        new Piece("Windfall", "", THROUGH_ALL, 5, 19, -1, 3, 0.3f, 9, 0, d(2.45f, 0.6f, 0.55f)),
        new Piece("Church bell", "Ring it. Either post or the bar will do.", FRAME, 0, 14, -1, 0, 0, 9, 0),
        new Piece("Two apples", "One ring, then the other.", THROUGH_ALL, 0, 21, -1, 0, 0, 9, 0, r(0.9f, 1.9f, 12, 0.75f), r(0.3f, 1.4f, 2, 0.75f)),
        new Piece("Past the farmer", "The first keeper. Go wide of the gloves.", SCORE, 0, 18, 0.05f, 0, 0, 9, 0),
        // Kite Hill: over things.
        new Piece("Over the hedge", "Softer and higher.", THROUGH_ALL, 0, 20, -1, 0, 0, 9, 0, b(0, 1.0f, 8, 4, 1.0f, 0.4f, 1), d(0, 1.1f, 0.7f)),
        new Piece("High wire", "", SCORE_THROUGH, -2, 21, -1, 0, 0, 9, 0, r(-0.9f, 2.7f, 9, 0.65f)),
        new Piece("Drop it in", "Over the fence, under the bar.", SCORE, 0, 23, -1, 0, 0, 9, 0, b(0, 1.3f, 5, 4, 1.3f, 0.1f, 3)),
        new Piece("Crosswind", "", THROUGH_ALL, 8, 18, -1, 2, 0, 9, 0.3f, d(-2.3f, 1.4f, 0.6f)),
        new Piece("Kite string", "", THROUGH_ALL, 3, 22, -1, 0, 0, 9, 0, r(2.4f, 2.0f, 14, 0.7f), r(0.6f, 2.3f, 7, 0.7f), d(-1.3f, 1.3f, 0.7f)),
        new Piece("Hill keeper", "", SCORE, -3, 20, 0.18f, 3, 0.2f, 9.15f, 0.3f),
        // Old Foundry: gaps.
        new Piece("Loading bay", "Between the crates.", SCORE, 0, 19, -1, 0, 0, 9, 0, b(-1.9f, 1.4f, 6, 1.1f, 1.4f, 0.4f, 0), b(1.9f, 1.4f, 6, 1.1f, 1.4f, 0.4f, 0)),
        new Piece("Shutter", "There is a gap underneath.", SCORE, 0, 16, -1, 0, 0, 9, 0, b(0, 1.85f, 0.6f, 3.2f, 0.85f, 0.08f, 3)),
        new Piece("Letterbox", "", SCORE, 1, 18, -1, 0, 0, 9, 0, b(0, 0.55f, 0.6f, 3.2f, 0.55f, 0.08f, 2), b(0, 2.35f, 0.6f, 3.2f, 0.25f, 0.08f, 2)),
        new Piece("Conveyor", "Wait for it.", THROUGH_ALL, 0, 18, -1, 0, 0, 9, 0, d(0, 1.3f, 0.6f).moving(2.1f, 0, 5)),
        new Piece("Side door", "Only the edge is open.", SCORE, -3, 19, -1, 0, 0, 9, 0, b(-0.75f, 1.2f, 0.6f, 2.45f, 1.2f, 0.08f, 0)),
        new Piece("Shift change", "", SCORE, 2, 20, 0.3f, 4, 0.2f, 9.15f, 0.35f),
        // Saffron Fort: angles.
        new Piece("From the wing", "Almost no angle. Bend makes some.", SCORE, 13, 9, -1, 0, 0, 9, 0),
        new Piece("Archway", "", SCORE_THROUGH, -7, 18, -1, 0, 0, 9, 0, r(-3.9f, 1.3f, 9, 0.7f)),
        new Piece("Four guards", "", THROUGH_ALL, 0, 21, -1, 5, 0, 9.15f, 0.3f, d(2.5f, 1.8f, 0.5f)),
        new Piece("Battlements", "Between the merlons.", SCORE, 0, 21, -1, 0, 0, 9, 0, b(0, 0.8f, 7, 4, 0.8f, 0.3f, 0), b(-1.7f, 1.95f, 7, 0.7f, 0.4f, 0.3f, 0), b(1.7f, 1.95f, 7, 0.7f, 0.4f, 0.3f, 0)),
        new Piece("Sundial", "", THROUGH_ALL, 6, 19, -1, 0, 0, 9, 0, r(3.6f, 1.6f, 11, 0.6f).moving(0, 0.6f, 4), d(-1.6f, 1.2f, 0.65f)),
        new Piece("The gatekeeper", "", SCORE, 7, 17, 0.42f, 3, 0.1f, 9.15f, 0.35f),
        // Rooftop Nine: things that move.
        new Piece("Lift doors", "Through the gap as it comes past.", SCORE, 0, 19, -1, 0, 0, 9, 0, b(-2.3f, 1.3f, 6, 1.3f, 1.3f, 0.15f, 3).moving(0.9f, 0, 4), b(2.3f, 1.3f, 6, 1.3f, 1.3f, 0.15f, 3).moving(0.9f, 0, 4)),
        new Piece("Window cleaner", "", THROUGH_ALL, 2, 20, -1, 0, 0, 9, 0, d(-2.2f, 1.2f, 0.55f).moving(0, 0.65f, 3.6f)),
        new Piece("Passing drone", "", SCORE_THROUGH, 0, 21, -1, 0, 0, 9, 0, r(0, 2.0f, 8, 0.7f).moving(1.7f, 0, 4.4f)),
        new Piece("Aerials", "", SCORE, -5, 21, -1, 0, 0, 9, 0, m(-3.6f, 13), m(-2.6f, 11), m(-1.7f, 9), m(-0.7f, 7), m(-3.0f, 9)),
        new Piece("Rush hour", "", THROUGH_ALL, 0, 20, -1, 0, 0, 9, 0, b(0, 0.7f, 9, 0.9f, 0.7f, 0.4f, 2).moving(2.2f, 0, 3.4f), b(0, 0.9f, 5, 0.7f, 0.9f, 0.3f, 1).moving(-2.4f, 0, 4.6f), d(0, 0.8f, 0.6f)),
        new Piece("Night keeper", "", SCORE, 3, 21, 0.55f, 4, 0.1f, 9.15f, 0.35f),
        // Pine Lake: precision.
        new Piece("Snow hole", "", THROUGH_ALL, 0, 20, -1, 0, 0, 9, 0, d(-2.7f, 1.95f, 0.36f)),
        new Piece("Between the pines", "", SCORE_THROUGH, 4, 22, -1, 0, 0, 9, 0, m(1.6f, 12), m(3.2f, 12), r(1.1f, 1.5f, 6, 0.5f)),
        new Piece("Thin ice", "Low, and round.", THROUGH_ALL, 0, 19, -1, 3, 0, 9.15f, 0, d(-2.6f, 0.4f, 0.42f)),
        new Piece("Icicles", "", SCORE, 0, 20, -1, 0, 0, 9, 0, b(-2.2f, 1.7f, 4, 0.15f, 0.9f, 0.15f, 1), b(-1.1f, 1.7f, 4, 0.15f, 0.9f, 0.15f, 1), b(0, 1.7f, 4, 0.15f, 0.9f, 0.15f, 1), b(1.1f, 1.7f, 4, 0.15f, 0.9f, 0.15f, 1), b(2.2f, 1.7f, 4, 0.15f, 0.9f, 0.15f, 1), b(0, 0.35f, 4, 3.2f, 0.35f, 0.1f, 3)),
        new Piece("Northern lights", "", THROUGH_ALL, -5, 22, -1, 0, 0, 9, 0, r(-4.9f, 1.7f, 15, 0.7f), r(-3.2f, 2.1f, 8, 0.65f), r(-0.6f, 1.6f, 1.5f, 0.65f)),
        new Piece("Old Frost's glove", "", SCORE, -6, 19, 0.68f, 4, 0.1f, 9.15f, 0.4f),
        // The Crescent: everything together.
        new Piece("Opening night", "", THROUGH_ALL, 4, 23, -1, 4, 0, 9.15f, 0.35f, d(-2.55f, 1.85f, 0.45f)),
        new Piece("Spotlight", "", SCORE_THROUGH, 0, 22, 0.35f, 0, 0, 9, 0, r(0, 2.2f, 9, 0.65f).moving(1.2f, 0, 5)),
        new Piece("Off the woodwork", "The frame again, past the wall this time.", FRAME, 2, 18, -1, 3, 0.2f, 9.15f, 0.3f),
        new Piece("Encore", "", THROUGH_ALL, 7, 20, -1, 3, 0.3f, 9.15f, 0.3f, r(1.2f, 1.7f, 4, 0.7f), d(-0.6f, 1.2f, 0.6f)),
        new Piece("Six in the wall", "", SCORE, 0, 24, 0.75f, 6, 0, 9.15f, 0.4f),
        new Piece("Last kick of the night", "", SCORE, -4, 25, 0.9f, 5, 0.1f, 9.15f, 0.4f)};
}
