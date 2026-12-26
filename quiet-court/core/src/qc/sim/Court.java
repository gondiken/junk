package qc.sim;

/** Court dimensions in metres. x runs across, y is up, z runs along; the net is at z = 0 and the near player has z > 0. */
public final class Court {
    public static final float HALF_LEN = 11.885f;
    public static final float HALF_WID = 4.115f;
    public static final float DOUBLES = 5.485f;
    public static final float SERVICE = 6.40f;
    public static final float NET_MID = 0.914f;
    public static final float NET_POST = 1.07f;
    public static final float NET_HALF = 5.03f;
    public static final float BALL_R = 0.034f;

    private Court() {}

    public static float netHeight(float x) {
        float a = Math.min(1f, Math.abs(x) / NET_HALF);
        return NET_MID + (NET_POST - NET_MID) * a;
    }

    /** A ball touching any part of the line is in, so the ball radius counts. */
    public static boolean inSingles(float x, float z) {
        return Math.abs(x) <= HALF_WID + BALL_R && Math.abs(z) <= HALF_LEN + BALL_R;
    }

    /** Service box on side boxSide (+1 near, -1 far), covering the half where x has the sign of xSign. */
    public static boolean inServiceBox(float x, float z, int boxSide, int xSign) {
        return z * boxSide > 0 && Math.abs(z) <= SERVICE + BALL_R
                && x * xSign >= -BALL_R && Math.abs(x) <= HALF_WID + BALL_R;
    }
}
