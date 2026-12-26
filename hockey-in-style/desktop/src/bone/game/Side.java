package bone.game;
import bone.sim.*;
/** After a pass across: which side of the net is open, and for how long? Side quick slow. */
public final class Side {
    public static void main(String[] a) {
        for (float lag = 0; lag < 0.6f; lag += 0.1f) {
            StringBuilder o = new StringBuilder(String.format("shot %.1f s after the pass came:", lag));
            for (float z = 3; z < 7.5f; z += 1) {
                Match m = Coach.match(1, new Kind[]{Kind.PAGE, Kind.PAGE, Kind.PAGE}, 3);
                m.brain[0].still = m.brain[1].still = true;
                m.keeper[1].quick = Float.parseFloat(a[0]); m.keeper[1].slow = Float.parseFloat(a[1]);
                m.state = Match.PLAY;
                for (int i = 2; i < 6; i++) { m.all[i].out = 99; m.all[i].x = 9; }
                float g = -m.rink.goal;
                m.all[0].x = -3.6f; m.all[0].z = g + z + 0.4f; m.all[1].x = 3.3f; m.all[1].z = g + z;
                m.all[0].face = m.all[1].face = U.PI;
                m.carrier = m.me = m.last = m.all[0];
                m.px = m.all[0].bladeX(); m.pz = m.all[0].bladeZ(); m.py = 0;
                m.run(0.8f);
                m.pass(m.all[0], m.all[1], 16);
                float t = 0;
                while (m.carrier != m.all[1] && t < 2) { m.run(1 / 120f); t += 1 / 120f; }
                m.run(lag);
                Keeper k = m.keeper[1];
                o.append(String.format("  %.0f m: near %+.2f far %+.2f (k %.1f v %.1f)", z, k.room(m.rink, m.px, m.pz, 1.02f, 24), k.room(m.rink, m.px, m.pz, -1.02f, 24), k.x, k.vx));
            }
            System.out.println(o);
        }
    }
}
