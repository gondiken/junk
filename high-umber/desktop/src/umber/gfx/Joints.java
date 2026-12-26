package umber.gfx;

/** Where the figure was last painted, for checks. */
public final class Joints {
    /** Elbows and knees, then wrists and ankles: x and y of each. */
    public static float[] of(Figure f) {
        float[] j = new float[16];
        for (int i = 0; i < 4; i++) {
            j[2 * i] = f.jx[i];
            j[2 * i + 1] = f.jy[i];
            j[8 + 2 * i] = f.ex[i];
            j[9 + 2 * i] = f.ey[i];
        }
        return j;
    }
}
