package qc.desktop;

import java.util.Random;
import qc.game.*;
import qc.sim.*;

/** Plays through the same touch input a person uses: watches the ball, then draws a swipe over several frames. */
public final class Bot {
    private final App app;
    private final Random r;
    private final float w, h, sloppy;
    private double swipeT = -1, t0, dur;
    private float x0, y0, x1, y1;
    private int lastHit = -2;
    private double at = -1;
    /** Hits hard only when the ball is a weak one. */
    public boolean plan;

    public Bot(App app, float w, float h, float sloppy, long seed) {
        this.app = app;
        this.w = w;
        this.h = h;
        this.sloppy = sloppy;
        r = new Random(seed);
    }

    private void begin(double now, float dx, float len, float secs) {
        x0 = w * (0.5f + 0.2f * (r.nextFloat() - 0.5f));
        y0 = h * 0.86f;
        float a = dx + (float) r.nextGaussian() * 0.12f * sloppy;
        float l = len * (1 + (float) r.nextGaussian() * 0.15f * sloppy) * app.unit;
        x1 = x0 + (float) Math.sin(a) * l;
        y1 = y0 - (float) Math.cos(a) * l;
        t0 = now;
        dur = secs;
        swipeT = 0;
        app.touch(App.DOWN, 0, x0, y0, now);
    }

    public void step(double now) {
        Play p = app.play();
        if (p == null) return;
        Match m = p.m;
        if (swipeT >= 0) {
            float k = (float) Math.min(1, (now - t0) / dur);
            app.touch(k >= 1 ? App.UP : App.MOVE, 0, x0 + (x1 - x0) * k, y0 + (y1 - y0) * k, now);
            if (k >= 1) swipeT = -1;
            return;
        }
        if (m.serveWaiting(0) && m.breath() > 0.88f - 0.3f * sloppy * r.nextFloat() && m.phaseT > 1) {
            begin(now, (r.nextFloat() - 0.5f) * 0.9f, 105, 0.09f + 0.05f * r.nextFloat());
            return;
        }
        if (m.phase != Match.RALLY) {
            lastHit = -2;
            at = -1;
            return;
        }
        if (m.receiver == 0 && lastHit != m.rallyHits) {
            lastHit = m.rallyHits;
            at = now + 0.25 + r.nextFloat() * 0.25 * (1 + sloppy);
        }
        if (m.receiver == 0 && at > 0 && now >= at) {
            at = -1;
            float to = m.p[1].x > 0 ? -2.6f : 2.6f;
            if (r.nextFloat() < 0.25f) to = -to;
            float tan = (to - m.p[0].x) / 9.5f;
            boolean fast = plan && m.weak;
            begin(now, (float) Math.atan(tan), 105 + 25 * r.nextFloat(), fast ? 0.035f + 0.01f * r.nextFloat() : plan ? 0.08f + 0.04f * r.nextFloat() : 0.055f + 0.05f * r.nextFloat());
        }
    }
}
