package far.gfx;

import far.sim.*;

/** Whose shoulder a hand goes to when the scorer is mobbed. Everybody's arms are led to places on the others as they stand at that moment. */
public final class Embrace {
    private Embrace() {}

    /** Before the bodies of step i are worked out; star is the scorer. */
    public static void lead(Motion[] m, Track[] t, Body[] shape, boolean[] ours, int star, int i) {
        for (Motion q : m) q.leave();
        float sx = t[star].x(i), sz = t[star].z(i), sf = t[star].face(i), c = (float) Math.cos(sf), s = (float) Math.sin(sf);
        boolean[] side = new boolean[2];
        for (int k = 0; k < m.length; k++) {
            int mood = t[k].mood(i);
            if (k == star || !ours[k] || mood != Man.HUG && mood != Man.BESIDE_L && mood != Man.BESIDE_R) continue;
            float dx = t[k].x(i) - sx, dz = t[k].z(i) - sz, d = (float) Math.hypot(dx, dz), out = dx * c + dz * s, on = dx * s - dz * c;
            if (d > 1.15f) continue;
            float w = Math.min(1, (1.15f - d) * 4);
            Body b = shape[star];
            if (on < -0.32f) {
                // From behind: a hand on each shoulder.
                for (int h = 0; h < 2; h++) { float[] u = b.rest[Body.UARM + h * Body.LEFT]; m[k].want(h, m[star].out, u[0] * 0.80f, u[1] + 0.085f, u[2] + 0.02f, 0, 1, 0.3f, w); }
                continue;
            }
            int e = out > 0 ? 0 : 1;
            float d1 = e == 0 ? 1 : -1;
            float[] far = b.rest[Body.UARM + (1 - e) * Body.LEFT], near = b.rest[Body.UARM + e * Body.LEFT];
            // The arm on that side goes round behind the neck, the other hand to the chest. A hand that is in front of somebody stays there.
            if (front(m[k], 1 - e, m[star])) m[k].want(1 - e, m[star].out, near[0] * 0.75f, near[1] + 0.02f, near[2] - 0.12f, 0, 0.3f, -1, w);
            else m[k].want(1 - e, m[star].out, far[0] * 0.75f, far[1] + 0.07f, far[2] + 0.085f, 0, 0.5f, 1, w);
            if (mood == Man.HUG) m[k].want(e, m[star].out, near[0] * 0.35f, near[1] - 0.14f, near[2] - 0.18f, 0, 0, -1, w * 0.9f);
            if (side[e]) continue;
            side[e] = true;
            // And the scorer has them round the waist, or by the arm.
            float[] h = shape[k].rest[Body.SPINE], u = shape[k].rest[Body.UARM];
            float in = -d1;
            if (front(m[star], e, m[k])) m[star].want(e, m[k].out, in * u[0] * 0.6f, u[1] - 0.10f, u[2] - 0.15f, 0, 0, -1, w);
            else m[star].want(e, m[k].out, d1 * 0.06f, h[1] + 0.10f, h[2] + 0.14f, 0, 0, 1, w);
        }
    }

    /** Whether somebody's hand is on the front side of somebody else. */
    private static boolean front(Motion who, int hand, Motion of) {
        float[] h = who.joint(Body.HAND + hand * Body.LEFT), m = of.out, c = of.joint(Body.CHEST);
        int e = Body.CHEST * 12;
        return m[e + 2] * (h[0] - c[0]) + m[e + 6] * (h[1] - c[1]) + m[e + 10] * (h[2] - c[2]) < 0;
    }
}
