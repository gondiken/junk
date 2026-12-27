package ashore.game;

import ashore.gfx.*;
import ashore.sim.Levels;

/** Somebody on the picture: body, clothes, how they move and what their face says. */
public final class Actor {
    public final People.Shape shape; public final Rig rig; public final Body body; public final float[] map; public final Pose pose = new Pose(); private final Pose a = new Pose(), b = new Pose();
    public float phase, t, fear, anger, joy, sad, blink = 2, mouth; public int seed; private final float[] face = new float[People.FACES], said = {9, 0, 0, 0, 0, 0}; /** Moves the mouth. */ public boolean talks; private final boolean own; private float speed; private final People p; public float x, y, z, yaw; public String busy = ""; public float busyT;

    public Actor(People p, String shape, float[] map, int seed, boolean own) { this.p = p; this.shape = p.shape(shape); rig = new Rig(this.shape); this.map = map; this.seed = seed; this.own = own; body = own ? People.own(this.shape) : this.shape.body(); t = seed * 1.37f; }
    static float[] map(int skin, int hair, int top, int scarf, int glove, int legs, int boot, int belt, int hat) { return new float[]{skin, Mat.EYE, hair, top, scarf, glove, legs, boot, belt, hat, Mat.PUPIL, Mat.BRASS, Mat.LIP, 0, 0, 0}; }
    public static Actor hero(People p) { return new Actor(p, "hero", map(Mat.SKIN1, Mat.HAIR1, Mat.TEAL, Mat.OCHRE, Mat.GLOVE, Mat.INDIGO, Mat.BOOT, Mat.BELT, Mat.IRIS), 1, true); }
    /** One of the friends, by number. */
    public static Actor friend(People p, int n) {
        switch (n) {
            case Levels.NETWIFE: return new Actor(p, "netwife", map(Mat.SKIN2, Mat.HAIR3, Mat.MAROON, Mat.CREAM, Mat.SKIN2, Mat.PLUM, Mat.BOOT, Mat.TAN, Mat.CREAM), 11, true);
            case Levels.STOKER: return new Actor(p, "stoker", map(Mat.SKIN3, Mat.HAIR4, Mat.COAL, Mat.PAINT, Mat.TAN, Mat.OLIVE, Mat.BOOT, Mat.BELT, Mat.COAL), 12, true);
            case Levels.DIVER: return new Actor(p, "diver", map(Mat.SKIN4, Mat.HAIR2, Mat.TAN, Mat.BRASS, Mat.TAN, Mat.TAN, Mat.COAL, Mat.BRASS, Mat.BRASS), 13, true);
            case Levels.BELLGIRL: return new Actor(p, "bellgirl", map(Mat.SKIN2, Mat.HAIR2, Mat.PINK, Mat.WOOL, Mat.SKIN2, Mat.NAVY, Mat.BOOT, Mat.BELT, Mat.PAINT), 14, true);
            case Levels.FIDDLER: return new Actor(p, "fiddler", map(Mat.SKIN3, Mat.HAIR4, Mat.PLUM, Mat.OCHRE, Mat.SKIN3, Mat.MAROON, Mat.COAL, Mat.BELT, Mat.PLUM), 15, true);
            case Levels.SAILMAKER: return new Actor(p, "sailmaker", map(Mat.SKIN4, Mat.HAIR4, Mat.WOOL, Mat.SKY, Mat.SKIN4, Mat.TAN, Mat.BOOT, Mat.PAINT, Mat.SAIL), 16, true);
            case Levels.KEEPER: return new Actor(p, "keeper", map(Mat.SKIN2, Mat.HAIR3, Mat.NAVY, Mat.CREAM, Mat.SKIN2, Mat.COAL, Mat.COAL, Mat.BRASS, Mat.NAVY), 17, true);
            case 20: return new Actor(p, "captain", map(Mat.SKIN2, Mat.HAIR3, Mat.NAVY, Mat.CREAM, Mat.SKIN2, Mat.COAL, Mat.BOOT, Mat.BRASS, Mat.COAL), 20, true);
            case 21: return new Actor(p, "warden", map(Mat.SKIN2, Mat.HAIR3, Mat.COAL, Mat.RED, Mat.BELT, Mat.COAL, Mat.COAL, Mat.BRASS, Mat.COAL), 21, true);
            case 22: return new Actor(p, "bo", map(Mat.SKIN3, Mat.HAIR4, Mat.PAINT, Mat.SKY, Mat.SKIN3, Mat.OLIVE, Mat.BOOT, Mat.BELT, Mat.OCHRE), 22, true);
            case 23: return new Actor(p, "cook", map(Mat.SKIN1, Mat.HAIR2, Mat.CREAM, Mat.RED, Mat.SKIN1, Mat.TAN, Mat.COAL, Mat.BELT, Mat.CREAM), 23, true);
            default: return somebody(p, n);
        }
    }
    private static final int[] TOPS = {Mat.MAROON, Mat.OLIVE, Mat.NAVY, Mat.WOOL, Mat.PLUM, Mat.SKY, Mat.MOSS, Mat.TAN, Mat.PINK, Mat.COAL}, LEGS = {Mat.INDIGO, Mat.COAL, Mat.OLIVE, Mat.TAN, Mat.PLUM}, SKIN = {Mat.SKIN1, Mat.SKIN2, Mat.SKIN3, Mat.SKIN4}, HAIR = {Mat.HAIR1, Mat.HAIR2, Mat.HAIR3, Mat.HAIR4};
    public static Actor somebody(People p, int n) { String s = n % 5 == 3 ? "child" : n % 2 == 0 ? "man" : "woman"; int sk = SKIN[(int) (V.hash(n * 3.1) * 3.99f)]; return new Actor(p, s, map(sk, HAIR[(int) (V.hash(n * 5.3 + 1) * 3.99f)], TOPS[(n * 7 + 3) % 10], TOPS[(n * 3 + 1) % 10], sk, LEGS[(n * 2 + 1) % 5], n % 3 == 0 ? Mat.COAL : Mat.BOOT, Mat.BELT, TOPS[(n * 5 + 4) % 10]), 30 + n, false); }

    /** Stands or goes: the feet keep step with the ground. idle picks one of the ways of standing. */
    public Pose go(float v, float dt, int idle) {
        t += dt; speed += (v - speed) * Math.min(1, dt * 12); a.read(p.clip("idle" + idle % 3), t % (p.clip("idle" + idle % 3).sec * 2) > p.clip("idle" + idle % 3).sec ? 2 * p.clip("idle" + idle % 3).sec - t % (p.clip("idle" + idle % 3).sec * 2) : t % (p.clip("idle" + idle % 3).sec * 2), false); pose.copy(a); pose.gripL = pose.gripR = .3f; if (speed < .1f) return pose;
        String lo, hi; float k; if (speed < 1.5f) { lo = hi = "walk"; k = 0; } else if (speed < 3.2f) { lo = "walk"; hi = "jog"; k = (speed - 1.5f) / 1.7f; } else { lo = "jog"; hi = "run"; k = Math.min(1, (speed - 3.2f) / 2f); } People.Clip c = p.clip(lo), d = p.clip(hi); float way = (c.way * (1 - k) + d.way * k) * rig.legs; phase += speed * dt / way; pose.read(c, phase, true); if (k > 0) pose.blend(b.read(d, phase, true), k); pose.blend(a, 1 - V.step(.1f, 1.1f, speed)); pose.gripL = pose.gripR = .55f; return pose;
    }
    /** Plays a recording once over whatever the body does. */
    public Pose act(String clip, float at) { People.Clip c = p.clip(clip); pose.read(c, c.way > 0 ? at : at % c.sec, c.way > 0); return pose; }
    public Pose over(String clip, float at, float k, int from, int to) { People.Clip c = p.clip(clip); b.read(c, c.way > 0 ? at : at % c.sec, c.way > 0); pose.blend(b, k, from, to); return pose; }
    public float secs(String clip) { return p.clip(clip).sec; }

    public void set(float dt) {
        rig.x = x; rig.y = y; rig.z = z; rig.yaw = yaw; rig.solve(pose, dt); if (!own) return; blink -= dt; if (blink < 0) blink = 2.2f + 2.6f * V.hash(t * 3.1 + seed); float bl = blink > .0f && blink < .14f ? 1 : 0;
        float q = Math.min(1, dt * 9); face[0] = bl * (1 - fear * .8f); face[1] += (fear - face[1]) * q; face[2] += (anger - face[2]) * q; face[3] += (joy - face[3]) * q; face[4] += (sad - face[4]) * q; face[5] = talks ? .34f + .34f * V.sin(t * 17) * V.sin(t * 7.3) : Math.max(0, face[5] - dt * 6); float ch = 0; for (int i = 0; i < 6; i++) ch = Math.max(ch, Math.abs(face[i] - said[i])); if (ch > .012f) { People.face(shape, body, face); System.arraycopy(face, 0, said, 0, 6); }
    }
    public void draw(Paint pt, int kind, float loose) { pt.as(kind).add(body, rig.bones, map, rig.at[0], rig.at[1], rig.at[2], loose); }
    public float headY() { return rig.at[People.HEAD * 3 + 1] + .25f; }
}
