package bone.game;

import bone.gfx.Actor;
import bone.sim.U;

/** Remembers the last seconds, picture by picture, to look back at them. Time is counted in sixtieths of a second, however many pictures the screen shows. */
final class Reel {
    private static final int LONG = 1000, EACH = 13;
    private final float[][] film = new float[LONG][];
    private final float[] at = new float[LONG];
    private int last = -1;
    /** The time of the newest picture. */
    float now = -1;

    void keep(Actor[] a, float gl, float gr, int goal, float dt) {
        now += dt * 60;
        last++;
        at[last % LONG] = now;
        float[] f = film[last % LONG];
        if (f == null) f = film[last % LONG] = new float[a.length * EACH + 3];
        int i = 0;
        for (Actor c : a) {
            f[i++] = c.x;
            f[i++] = c.y;
            f[i++] = c.z;
            f[i++] = c.face;
            f[i++] = c.tiltX;
            f[i++] = c.tiltZ;
            f[i++] = c.headTurn;
            f[i++] = c.headNod;
            f[i++] = c.headTilt;
            f[i++] = c.armTurn;
            f[i++] = c.armLift;
            f[i++] = c.twist;
            f[i++] = c.mood;
        }
        f[i++] = gl;
        f[i++] = gr;
        f[i] = goal;
    }

    /** Puts everybody where they were at time p; between two pictures, between both places. Answers the gold in the net then. */
    float[] show(Actor[] a, float p) {
        int old = Math.max(0, last - LONG + 1), j = last - 1;
        while (j > old && at[j % LONG] > p) j--;
        float a0 = at[j % LONG], a1 = at[(j + 1) % LONG], t = U.sat((p - a0) / Math.max(1e-3f, a1 - a0));
        float[] f = film[j % LONG], g = film[(j + 1) % LONG];
        int i = 0;
        for (Actor c : a) {
            float[] v = new float[EACH];
            for (int k = 0; k < EACH; k++, i++) {
                float d = g[i] - f[i];
                if (k == 3 && Math.abs(d) > 3) d = 0;
                v[k] = f[i] + d * t;
            }
            c.x = v[0];
            c.y = v[1];
            c.z = v[2];
            c.face = v[3];
            c.tiltX = v[4];
            c.tiltZ = v[5];
            c.headTurn = v[6];
            c.headNod = v[7];
            c.headTilt = v[8];
            c.armTurn = v[9];
            c.armLift = v[10];
            c.twist = v[11];
            c.mood = Math.round(f[i - 1]);
        }
        return new float[]{f[i], f[i + 1], f[i + 2]};
    }

    float first() { return at[Math.max(0, last - LONG + 1) % LONG]; }
}
