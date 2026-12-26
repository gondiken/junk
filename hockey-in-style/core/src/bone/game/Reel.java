package bone.game;

import bone.gfx.Actor;

/** Remembers the last seconds, picture by picture, to look back at them. */
final class Reel {
    private static final int LONG = 420, EACH = 13;
    private final float[][] film = new float[LONG][];
    int now = -1, shot = -1;

    void keep(Actor[] a, float gl, float gr, int goal) {
        now++;
        float[] f = film[now % LONG];
        if (f == null) f = film[now % LONG] = new float[a.length * EACH + 3];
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

    /** Puts everybody where they were at picture p; between two pictures, between both places. Answers the gold in the net then. */
    float[] show(Actor[] a, float p) {
        p = Math.max(Math.max(0, now - LONG + 2), Math.min(now - 0.01f, p));
        int j = (int) p;
        float t = p - j;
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

    int first() { return Math.max(0, now - LONG + 2); }
}
