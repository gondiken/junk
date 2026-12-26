package qc.game;

import qc.sim.*;

/** Remembers the last seconds of play and shows them again slowly, stopping where the point was decided. */
final class Rewind {
    private static final int N = 840, W = 13, ROW = 4 + 2 * W;
    private final float[] f = new float[N * ROW];
    private int count;
    final Athlete[] p = new Athlete[2];
    final Ball ball = new Ball();
    /** Whether the ball being shown is a weak one. */
    boolean weak;

    boolean on;
    private float at, end, stop, held;
    /** 0..1 while the picture stands still at the deciding moment. */
    float still;

    Rewind(Match m) {
        for (int i = 0; i < 2; i++) p[i] = new Athlete(m.p[i].side, m.p[i].hand, m.p[i].stats);
    }

    void clear() {
        count = 0;
    }

    /** Called after every step of the match. */
    void keep(Match m) {
        int o = count++ % N * ROW;
        f[o] = m.ball.x; f[o + 1] = m.ball.y; f[o + 2] = m.ball.z; f[o + 3] = m.weak ? 1 : 0;
        for (int i = 0; i < 2; i++) {
            Athlete a = m.p[i];
            int k = o + 4 + i * W;
            f[k] = a.x; f[k + 1] = a.z; f[k + 2] = a.vx; f[k + 3] = a.vz; f[k + 4] = a.stroking ? 1 : 0; f[k + 5] = a.strokeT; f[k + 6] = a.stroke;
            f[k + 7] = a.hitX; f[k + 8] = a.hitY; f[k + 9] = a.hitZ; f[k + 10] = a.energy; f[k + 11] = a.tx; f[k + 12] = a.tz;
        }
    }

    /** Goes back to just before a moment that lies this many seconds in the past; the point has been over for a while. */
    boolean start(float ago, float over) {
        int back = Math.round(ago / Ball.DT), lead = Math.round(0.75f / Ball.DT);
        if (back + 2 > Math.min(count, N)) return false;
        stop = count - 1 - back;
        at = Math.max(Math.max(0, count - N + 1), stop - lead);
        end = Math.max(stop + 2, count - 1 - Math.max(0, over - 0.3f) / Ball.DT);
        held = still = 0;
        on = true;
        show();
        return true;
    }

    /** Moves on by real time; ends by itself. */
    void run(float dt) {
        float step = 0.5f * dt / Ball.DT;
        if (at < stop && at + step >= stop) {
            at = stop;
            held += dt;
            still = Math.min(1, held * 4);
        } else if (at == stop && held < 1.7f) {
            held += dt;
            still = Math.min(1, held * 4);
        } else {
            at += at >= stop ? step * 1.5f : step;
        }
        if (at >= end) {
            on = false;
            return;
        }
        show();
    }

    boolean standing() {
        return at == stop;
    }

    private void show() {
        int i0 = (int) at, o = i0 % N * ROW;
        ball.x = f[o]; ball.y = f[o + 1]; ball.z = f[o + 2];
        weak = f[o + 3] > 0.5f;
        int q = Math.min(i0 + 1, count - 1) % N * ROW;
        ball.vx = (f[q] - f[o]) / Ball.DT; ball.vy = (f[q + 1] - f[o + 1]) / Ball.DT; ball.vz = (f[q + 2] - f[o + 2]) / Ball.DT;
        for (int i = 0; i < 2; i++) {
            Athlete a = p[i];
            int k = o + 4 + i * W;
            a.x = f[k]; a.z = f[k + 1]; a.vx = f[k + 2]; a.vz = f[k + 3]; a.stroking = f[k + 4] > 0.5f; a.strokeT = f[k + 5]; a.stroke = (int) f[k + 6];
            a.hitX = f[k + 7]; a.hitY = f[k + 8]; a.hitZ = f[k + 9]; a.energy = f[k + 10]; a.tx = f[k + 11]; a.tz = f[k + 12];
        }
    }
}
