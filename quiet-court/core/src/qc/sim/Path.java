package qc.sim;

/** Predicted flight of the ball, one sample per simulation step. */
public final class Path {
    public static final int MAX = 540;
    public final float[] x = new float[MAX], y = new float[MAX], z = new float[MAX];
    public final byte[] bounces = new byte[MAX];
    public int n;
    public int firstBounce = -1;
    public float landX, landZ;
    private final Ball b = new Ball();

    public void predict(Ball from, int bouncesSoFar, Surface s) {
        b.set(from);
        int c = bouncesSoFar;
        n = 0;
        firstBounce = -1;
        while (n < MAX) {
            int e = b.step(s);
            if (e == Ball.BOUNCE) {
                c++;
                if (c == 1) {
                    firstBounce = n;
                    landX = b.x;
                    landZ = b.z;
                }
                if (c >= 2) break;
            }
            x[n] = b.x; y[n] = b.y; z[n] = b.z;
            bounces[n] = (byte) c;
            n++;
        }
    }
}
