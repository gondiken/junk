package wax.sim;

/** One cloth of sea with its gates. The start line lies on y = 0; the wind comes from the top. */
public final class Course {
    public static final class Gate {
        public final float x, y, half;
        /** Direction of the line between the two buoys. */
        public final float ux, uy;

        /** How far each buoy has been pushed aside: it floats on a line and swims back. */
        public final float[] off = new float[4];

        public Gate(float x, float y, float half, float degrees) {
            this.x = x;
            this.y = y;
            this.half = half;
            ux = U.cos(degrees * U.PI / 180);
            uy = U.sin(degrees * U.PI / 180);
        }

        public float end(int i, boolean isY) { return isY ? y + uy * (i == 0 ? -half : half) : x + ux * (i == 0 ? -half : half); }
        /** Where the buoy itself floats now. */
        public float buoy(int i, boolean isY) { return end(i, isY) + off[i * 2 + (isY ? 1 : 0)]; }
        /** Position along the gate's line, 0 in the middle. */
        public float along(float px, float py) { return (px - x) * ux + (py - y) * uy; }
        public float across(float px, float py) { return (py - y) * ux - (px - x) * uy; }
    }

    public static final class Island {
        public final float x, y, r;
        public final int seed;

        public Island(float x, float y, float r) {
            this.x = x;
            this.y = y;
            this.r = r;
            seed = (int) (x * 7 + y * 13);
        }
    }

    public final Gate line;
    public final Gate[] gates;
    public final Island[] islands;
    public final float side, top, bottom;
    /** Tide: a stream along y between two sides of the cloth, metres a second; tideX is its middle. */
    public float tide, tideX, tideHalf = 22;
    /** Swell: height of the waves, which run down with the wind. */
    public float swell;
    public static final float WAVE = 30, WAVE_SPEED = 6.6f;

    public Course(float half, Gate[] gates, Island[] islands, float side) {
        line = new Gate(0, 0, half, 0);
        this.gates = gates;
        this.islands = islands;
        this.side = side;
        float t = 0, b = 0;
        for (Gate g : gates) {
            t = Math.max(t, g.y + Math.abs(g.uy) * g.half);
            b = Math.min(b, g.y - Math.abs(g.uy) * g.half);
        }
        top = t + 26;
        bottom = b - 40;
    }

    public float tide(float x) {
        if (tide == 0) return 0;
        float d = Math.abs(x - tideX) / tideHalf;
        return tide * (1 - U.step(0.72f, 1.0f, d));
    }

    /** Phase of the swell at a place, a whole turn per wave. */
    public static float phase(float x, float y, float t) { return (y + 0.18f * x + WAVE_SPEED * t) * 2 * U.PI / WAVE; }
    public float wave(float x, float y, float t) { return swell == 0 ? 0 : swell * U.sin(phase(x, y, t)); }
}
