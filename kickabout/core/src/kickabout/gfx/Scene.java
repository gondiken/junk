package kickabout.gfx;

import kickabout.U;
import kickabout.sim.Match;
import kickabout.sim.Player;

/** Everything needed to draw one instant. Copied from the match, interpolated between steps, and stored for replays. */
public final class Scene {
    /** Per figure: x y z heading speed stride state t power diveDir diveY flags vx vz. */
    public static final int F = 14, X = 0, Y = 1, Z = 2, H = 3, SP = 4, ST = 5, STATE = 6, T = 7, POW = 8, DD = 9, DY = 10, FL = 11, VX = 12, VZ = 13;
    public final float[] fig = new float[22 * F];
    public float bx, by, bz;
    public float time;

    public void capture(Match m) {
        for (int i = 0; i < 22; i++) {
            Player p = m.teams[i / 11].p[i % 11];
            int o = i * F;
            fig[o + X] = p.x; fig[o + Y] = p.y; fig[o + Z] = p.z; fig[o + H] = p.heading;
            fig[o + SP] = U.len(p.vx, p.vz); fig[o + ST] = p.stride; fig[o + STATE] = p.state; fig[o + T] = p.t;
            fig[o + POW] = p.power; fig[o + DD] = p.diveDir; fig[o + DY] = p.diveY;
            fig[o + FL] = (p.off ? 1 : 0) + (p == m.owner ? 2 : 0);
            fig[o + VX] = p.vx; fig[o + VZ] = p.vz;
        }
        bx = m.ball.x; by = m.ball.y; bz = m.ball.z;
    }

    /** Poses for the home and gear screens: one figure keeping the ball up, celebrating or holding the ball, with friends beside. */
    public static final int KEEP_UP = 0, PARTY = 1, HOLD = 2, STAND = 3, CIRCLE = 4;

    public void pose(int kind, int main, int[] friends, float t, float every) {
        java.util.Arrays.fill(fig, 0);
        for (int i = 0; i < 22; i++) fig[i * F + FL] = 1;
        for (int n = -1; n < friends.length; n++) {
            int o = (n < 0 ? main : friends[n]) * F;
            fig[o + FL] = 0;
            fig[o + X] = n < 0 ? 0 : n % 2 == 0 ? -1.15f - n * 0.3f : 1.1f + n * 0.2f; fig[o + Z] = n < 0 ? 0 : -1.0f - n * 0.5f;
            fig[o + H] = U.PI / 2 + (n < 0 ? 0 : n % 2 == 0 ? -0.18f : 0.18f);
            fig[o + STATE] = Player.NORMAL;
        }
        int o = main * F;
        bx = -0.62f; bz = 0.35f; by = kickabout.sim.Pitch.BALL_R;
        float k = t / every - (float) Math.floor(t / every);
        if (kind == KEEP_UP) { fig[o + STATE] = Animator.JUGGLE; fig[o + T] = k; bx = -0.13f; bz = 0.46f; by = World.keepUp(k, every); }
        else if (kind == PARTY) { fig[o + STATE] = Player.CELEBRATE; fig[o + T] = t; }
        else if (kind == HOLD) { fig[o + STATE] = Player.HOLD; bx = 0; bz = 0.44f; by = 1.0f; }
        else if (kind == CIRCLE) { float a = t * 3.6f; bx = 1.05f * kickabout.U.cos(a); bz = 1.05f * kickabout.U.sin(a); by = 1.0f + 0.35f * kickabout.U.sin(a * 0.5f); }
        time = t;
    }

    public void copy(Scene s) {
        System.arraycopy(s.fig, 0, fig, 0, fig.length);
        bx = s.bx; by = s.by; bz = s.bz; time = s.time;
    }

    /** this = a towards b. Jumps (camera cuts) are not smeared. */
    public void blend(Scene a, Scene b, float k) {
        for (int i = 0; i < 22; i++) {
            int o = i * F;
            boolean jump = U.dist(a.fig[o], a.fig[o + 2], b.fig[o], b.fig[o + 2]) > 1.5f;
            for (int j = 0; j < F; j++) {
                float p = a.fig[o + j], q = b.fig[o + j];
                boolean lerp = !jump && (j <= Z || j == SP || j == ST || j >= VX || j == T && q >= p);
                fig[o + j] = lerp ? p + (q - p) * k : q;
            }
            if (!jump) fig[o + H] = a.fig[o + H] + U.wrap(b.fig[o + H] - a.fig[o + H]) * k;
        }
        boolean jump = U.dist(a.bx, a.bz, b.bx, b.bz) > 2.5f;
        bx = jump ? b.bx : U.lerp(a.bx, b.bx, k); by = jump ? b.by : U.lerp(a.by, b.by, k); bz = jump ? b.bz : U.lerp(a.bz, b.bz, k);
        time = U.lerp(a.time, b.time, k);
    }
}
