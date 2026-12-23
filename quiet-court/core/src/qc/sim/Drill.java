package qc.sim;

/** A practice drill: a run of fed balls (or serves) and a marked area to aim for. */
public final class Drill {
    public final String name, hint;
    public final boolean serve;
    public final int balls;
    public final float startX, startZ, feedX, feedZ, feedPace, feedSpread;
    /** Target rectangle centre and half size on the far side; mirrored on alternate serves. */
    public final float tx, tz, hw, hl;

    private Drill(String name, String hint, boolean serve, float startX, float startZ, float feedX, float feedZ,
                  float feedPace, float feedSpread, float tx, float tz, float hw, float hl) {
        this(name, hint, serve, startX, startZ, feedX, feedZ, feedPace, feedSpread, tx, tz, hw, hl, 10);
    }

    private Drill(String name, String hint, boolean serve, float startX, float startZ, float feedX, float feedZ,
                  float feedPace, float feedSpread, float tx, float tz, float hw, float hl, int balls) {
        this.balls = balls;
        this.name = name; this.hint = hint; this.serve = serve;
        this.startX = startX; this.startZ = startZ; this.feedX = feedX; this.feedZ = feedZ;
        this.feedPace = feedPace; this.feedSpread = feedSpread;
        this.tx = tx; this.tz = tz; this.hw = hw; this.hl = hl;
    }

    public float targetX(int ball) {
        return serve && (ball & 1) == 1 ? -tx : tx;
    }

    public boolean good(float x, float z, int ball) {
        return Math.abs(x - targetX(ball)) <= hw + 0.05f && Math.abs(z - tz) <= hl + 0.05f;
    }

    public static final Drill[] ALL = {
        new Drill("Deep and steady", "A long, easy swipe sends the ball deep.", false,
                0, 12.5f, 1.0f, 8.6f, 15, 1.5f, 0, -9.4f, 3.2f, 2.3f),
        new Drill("Across the court", "Swipe diagonally, over the low part of the net.", false,
                2, 12.5f, 2.8f, 8.6f, 15, 1.0f, -2.6f, -8.6f, 1.5f, 3.0f),
        new Drill("Down the line", "Swipe straight up from the side of the court.", false,
                2, 12.5f, 2.8f, 8.6f, 15, 1.0f, 2.8f, -8.6f, 1.4f, 3.0f),
        new Drill("Soft drops", "A short, slow swipe lets the ball fall just past the net.", false,
                0, 11.5f, 0.8f, 7.6f, 14, 1.5f, 0, -3.2f, 3.6f, 2.0f),
        new Drill("High lobs", "A long, slow swipe floats the ball high and deep.", false,
                0, 12.5f, 1.0f, 8.4f, 17, 1.5f, 0, -10.0f, 3.4f, 1.8f),
        new Drill("At the net", "Stand close and swipe early, before the bounce.", false,
                0, 3.6f, 0.9f, 8.5f, 17, 1.6f, 0, -8.0f, 3.6f, 3.4f),
        new Drill("Serve down the middle", "Swipe as the ring opens fully. Aim beside the center line.", true,
                0, 12.2f, 0, 0, 0, 0, -0.9f, -5.0f, 1.0f, 1.5f),
        new Drill("Serve out wide", "Swipe as the ring opens fully. Aim for the outer corner.", true,
                0, 12.2f, 0, 0, 0, 0, -3.1f, -5.0f, 1.1f, 1.5f),
    };

    /** A short introduction: returning, angling and serving. */
    public static final Drill[] FIRST_STEPS = {
        new Drill("First steps", "Swipe up as the ball comes to you. A longer swipe lands deeper.", false,
                0, 12.5f, 1.0f, 8.6f, 14, 0.8f, 0, -7.5f, 3.9f, 4.2f, 5),
        new Drill("First steps", "Lean your swipe to send the ball to either side. Tap the court to move.", false,
                0, 12.5f, 0.9f, 8.6f, 14, 2.2f, -2.4f, -7.5f, 1.7f, 4.2f, 5),
        new Drill("First steps", "Your serve. Swipe up as the ring opens fully.", true,
                0, 12.2f, 0, 0, 0, 0, -2.05f, -4.2f, 2.05f, 2.3f, 4),
    };
}
