package knot.desktop;

import knot.sim.*;

/** Prints how shots fly, to hold against launch-monitor figures. */
public final class Flight {
    public static void main(String[] a) {
        Hole h = new Land(5, 0, 4, 70, 300).bank(80, 5, 0, -30, 70, 0, 0, 290, 70, 0).strip(80, 5, 0, -20, 60, 0, 0, 299, 60, 0).done();
        h.cupX = 60; h.cupZ = -290;
        System.out.println("real launches: speed climb spin -> carry, top, landing angle, seconds");
        // Tour averages: driver 275 yd carry, top 32 yd, lands at 38; 5 iron 194 31 49; 7 iron 172 32 50; wedge 136 29 52.
        float[][] r = {{74.7f, 10.9f, 2686, 251, 29, 38}, {59.0f, 12.1f, 5361, 177, 28, 49}, {53.6f, 16.3f, 7097, 157, 29, 50}, {45.6f, 24.2f, 9304, 124, 27, 52}};
        for (float[] q : r) {
            Ball b = new Ball(h);
            b.place(0, 20);
            b.strike(0, q[0], (float) Math.toRadians(q[1]), q[2] * 0.10472f);
            show(b, String.format("aim %.0f %.0f %.0f |", q[3], q[4], q[5]));
        }
        for (int c = 0; c < 4; c++) for (float p : new float[]{1, 0.75f, 0.5f, 0.25f, 0.1f}) {
            Ball b = new Ball(h);
            b.place(0, 20);
            Club.hit(b, c, 0, p, 1, 1);
            show(b, "club " + c + " power " + p + " share " + Math.round(Club.REACH[c] * p) + " |");
        }
    }

    static void show(Ball b, String s) {
        float z0 = b.z, top = 0, y0 = b.y, carry = 0, ang = 0, t = 0;
        int bounces = 0;
        boolean air = b.state == Ball.AIR;
        while (b.moving()) {
            float vy = b.vy, vh = (float) Math.hypot(b.vx, b.vz);
            b.step();
            top = Math.max(top, b.y - y0);
            if (air && carry == 0 && (b.vy > 0 && vy < 0 || b.state != Ball.AIR)) { carry = z0 - b.z; ang = (float) Math.toDegrees(Math.atan2(-vy, vh)); t = b.age; }
        }
        System.out.printf("%s carry %.0f top %.1f angle %.0f time %.1f total %.0f in %.1f s state %d%n", s, carry, top, ang, t, z0 - b.z, b.age, b.state);
    }
}
