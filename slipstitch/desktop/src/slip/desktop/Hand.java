package slip.desktop;

import slip.game.App;
import slip.sim.Course;
import slip.sim.Skier;
import slip.sim.U;

/** A thumb: sees the slope a little late, aims roughly, moves at a human pace and touches only the glass. */
final class Hand {
    private final App app;
    private final int w, h;
    private final float slop, late;
    private final java.util.ArrayDeque<Float> seen = new java.util.ArrayDeque<Float>();
    private float x, drift;
    private boolean down;
    private final java.util.Random r;
    private float wait;

    /** late: seconds from seeing to moving; slop: how far off the aim is, as a part of the screen. */
    Hand(App app, int w, int h, float skill, float slop, int seed) {
        this.app = app;
        this.w = w;
        this.h = h;
        this.slop = slop;
        this.late = 0.24f;
        r = new java.util.Random(seed);
        x = w / 2f;
    }

    /** Where a watching eye would point the skis now, -1..1 across the screen. */
    static float see(slip.game.Run run, float ahead) {
        Skier s = run.you();
        // People steer for where they are about to be.
        float px = s.x + s.vx * ahead, pz = s.z + s.vz * ahead;
        Course c = run.course;
        // Aims at the next gate, or at the open way between the trees.
        float v = Math.max(6, s.speed()), tx = 0, tz = pz + 10 + v * 0.8f;
        boolean gate = false;
        for (int i = s.nextGate; i < c.gates.size(); i++) {
            Course.Gate g = c.gates.get(i);
            if (g.lane != 0 && g.lane != s.lane) continue;
            if (g.z - pz < 4) continue;
            tx = U.mix(g.x, c.line(g.z, s.lane), 0.6f);
            tz = g.z;
            gate = true;
            break;
        }
        if (!gate || tz - pz > 75) { tz = pz + 14 + v * 0.8f; tx = c.line(tz, s.lane); }
        for (Course.Thing t : c.things) {
            if (t.solid == 0 || t.z < pz + 1 || t.z > s.z + 5 + v * 1.3f) continue;
            float at = px + (tx - px) * (t.z - pz) / (tz - pz), off = at - t.x;
            if (U.abs(off) < 2.6f) tx += (off >= 0 ? 1 : -1) * (2.6f - U.abs(off)) * 1.6f;
        }
        return U.clamp(-((float) Math.atan2(tx - px, tz - pz) - run.eye.yaw) / 1.22f, -1, 1);
    }

    /** Someone who knows the game: looks past the next gate and rides the whole line. */
    static float read(slip.game.Run run, float ahead) {
        Skier s = run.you();
        float look = 4 + s.speed() * 0.55f, z = s.z + s.vz * ahead + look;
        return U.clamp(-((float) Math.atan2(run.course.line(z, s.lane) - s.x - s.vx * ahead, look) - run.eye.yaw) / 1.22f, -1, 1);
    }

    void step(float dt) {
        if (app.page != App.RIDE || app.run == null) return;
        Skier s = app.run.you();
        float rel = see(app.run, late * 0.8f);
        seen.add(rel);
        if (seen.size() <= late / dt) return;
        float see = seen.poll();
        drift += (r.nextGaussian() * slop - drift) * dt * 2.5f;
        float aim = w * (0.5f + 0.46f * (U.abs(see) < 0.03f ? 0 : see) + drift);
        aim = U.clamp(aim, w * 0.03f, w * 0.97f);
        float most = w * 4.0f * dt;
        x += U.clamp((aim - x) * 0.30f, -most, most);
        float y = h * (0.82f + 0.02f * U.sin(s.z / 9));
        if (!down) { app.touch(App.DOWN, 0, x, y); down = true; }
        else app.touch(App.MOVE, 0, x, y);
    }

    void off() { if (down) app.touch(App.UP, 0, x, h * 0.8f); down = false; }
}
