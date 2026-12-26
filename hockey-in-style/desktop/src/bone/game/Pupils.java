package bone.game;

import bone.desktop.*;
import bone.sim.*;

/** Pupils of every kind take every lesson: does it end, is it understood, does only the idea work? */
public final class Pupils {
    static final String[] WHO = {"good", "slow", "wrong", "idle", "wild"};
    static float wait;
    static int n = 1;
    static boolean debug = Boolean.getBoolean("debug");

    static float r() { return U.hash(n++ * 7 + 3); }

    static final class Quiet implements Platform {
        String text;
        public String load() { return text; }
        public void save(String t) { text = t; }
        public void tick(float s) { }
        public void exit() { }
    }

    public static void main(String[] a) {
        Desk.assets();
        DesktopGl gl = new DesktopGl(270, 600);
        gl.skip = true;
        App app = new App(new Quiet());
        app.robotTime = 0;
        app.created(gl);
        app.resized(270, 600);
        boolean talk = a.length > 0;
        for (int l = 0; l < Coach.COUNT; l++) for (int who = 0; who < WHO.length; who++) {
            if (talk && l != Integer.parseInt(a[0])) continue;
            app.openLesson(l);
            Coach c = app.coach;
            float t = 0;
            wait = 0;
            String said = "";
            while (app.coach == c && !c.over && t < 120) {
                hand(who, l, app.play.m, 1 / 60f);
                app.frame(1 / 60f);
                t += 1 / 60f;
                if (talk && !c.saying().equals(said)) { said = c.saying(); System.out.printf("    %5.1f %s (%d right, %d wrong)%n", t, said, c.right(), c.wrong()); }
            }
            System.out.printf("%-20s %-6s %5.1f s  right %d  wrong %d%s%n", Coach.NAME[l], WHO[who], t, c.right(), c.wrong(), t >= 119 ? "  STUCK" : "");
        }
    }

    static void steer(Match m, float x, float z) {
        float l = U.len(x, z);
        if (l < 0.3f) { m.steerX = m.steerZ = 0; return; }
        l = Math.max(l, 1.2f);
        m.steerX = x / l;
        m.steerZ = z / l;
    }

    static void hand(int who, int l, Match m, float dt) {
        if (who == 3 || m.state != Match.PLAY || m.me == null) { m.steerX = m.steerZ = 0; wait = 0; return; }
        wait -= dt;
        float g = -m.rink.goal, lag = who == 1 ? 0.9f : 0.35f;
        Skater me = m.me;
        if (who == 4) {
            if (wait > 0) return;
            wait = 0.4f + 0.5f * r();
            steer(m, r() - 0.5f, r() - 0.5f);
            m.flick(r() - 0.5f, r() - 0.7f, r());
            return;
        }
        if (who == 2) {
            // Straight at the goal, straight at the man.
            if (l == 2 && m.carrier == m.all[0]) {
                // Over the white.
                Skater to = m.rink.white(m.px, m.pz, m.all[1].x, m.all[1].z) > m.rink.white(m.px, m.pz, m.all[2].x, m.all[2].z) ? m.all[1] : m.all[2];
                if (wait < -0.35f) { wait = 0; if (debug) System.out.printf("white %.2f other %.2f travel %.2f %.2f%n", m.rink.white(m.px, m.pz, to.x, to.z), m.rink.white(m.px, m.pz, -to.x, to.z), m.travel(m.px, m.pz, to.x, to.z, 17, false), m.travel(m.px, m.pz, -to.x, to.z, 17, false)); m.flick(to.x - m.px, to.z - m.pz, 0.5f); }
            } else if (l == 2 && m.carrier == me) { if (wait < -0.3f) { wait = 0; m.flick(Math.signum(me.x) * 0.95f - m.px, g - m.pz, 0.7f); } }
            else if (m.carrier == me && l != 7) { wait -= dt; if (wait < -0.8f) { wait = 0; m.flick(-m.px, g - m.pz, 0.9f); } }
            else if (l == 7) steer(m, m.all[3].x - me.x, m.all[3].z - me.z);
            else if (l == 3) steer(m, m.all[3].x - me.x, m.all[3].z - me.z);
            else if (l == 4 && wait < 0) { wait = 1; m.flick(m.px - me.x, m.pz - me.z, 0.5f); }
            return;
        }
        boolean mine = m.carrier == me;
        m.steerX = m.steerZ = 0;
        switch (l) {
            case 0:
                if (m.all[1].out > 0 && me.z > -4) steer(m, 2.6f - me.x, -2.5f - me.z);
                else if (mine && wait < -lag) { wait = 1; if (m.all[1].out <= 0 && me == m.all[0]) m.flick(m.all[1].x - m.px, m.all[1].z - m.pz, 0.4f); else m.flick(0.9f - m.px, g - m.pz, 0.6f); }
                break;
            case 1: case 2: {
                float s = m.all[1].x > 0 ? 1 : -1;
                Skater to = m.all[1];
                if (l == 2) to = m.rink.white(m.px, m.pz, m.all[1].x, m.all[1].z) < m.rink.white(m.px, m.pz, m.all[2].x, m.all[2].z) ? m.all[1] : m.all[2];
                if (l == 1 && mine && me == m.all[0] && !m.free(m.all[1])) { steer(m, 0, -1); wait = Math.max(wait, -0.1f); }
                else if (mine && me == m.all[0] && wait < -lag) { wait = 0; if (debug) System.out.printf("white %.2f to %.1f from %.1f %.1f%n", m.rink.white(m.px, m.pz, to.x, to.z), to.x, m.px, m.pz); m.flick(to.x - m.px, to.z - m.pz, 0.5f); }
                else if (me != m.all[0]) {
                    if (who == 0 && m.coming() && m.ready <= 0) m.flick(Math.signum(me.x) * 0.95f - me.x, g - me.z, 0.7f);
                    else if (mine && wait < -0.45f) { wait = 0; m.flick(Math.signum(me.x) * 0.95f - m.px, g - m.pz, 0.7f); }
                }
                break;
            }
            case 3: steer(m, (m.all[3].x + m.all[4].x) / 2 - me.x, (m.all[3].z + m.all[4].z) / 2 - me.z); break;
            case 4: {
                float d = U.len(m.px - me.x, m.pz - me.z);
                steer(m, m.px + m.all[3].vx * 0.3f - me.x, 0);
                if (debug) System.out.printf("%.1f %.1f d %.1f lunge %.2f him %.1f %.1f%n", me.x, me.z, d, me.lunge, m.all[3].x, m.all[3].z);
                if (d < (who == 0 ? 2.4f : 2.0f) && wait < 0) { wait = 1; m.flick(m.px - me.x, m.pz - me.z, 0.5f); }
                break;
            }
            case 5:
                if (mine && wait < -lag) { wait = 0; float s = m.all[1].x > 0 ? 1 : -1; m.flick(s * 0.95f - m.px, g - m.pz, 0.6f); }
                break;
            case 6:
                if (mine && me == m.all[0] && wait < -lag) { wait = 0; float s = me.x > 0 ? 1 : -1; m.flick(s * m.rink.w - m.px, (m.pz + g + 3.6f) / 2 + 0.6f - m.pz, 0.5f); }
                break;
            default: {
                Skater b = m.all[3];
                float s = b.x > me.x ? -1 : 1;
                if (m.brain[1].winder != null || b.lunge > 0 || b.slow > 0.1f) steer(m, s * 3, -1.2f);
                else steer(m, 0, -1);
            }
        }
    }
}
