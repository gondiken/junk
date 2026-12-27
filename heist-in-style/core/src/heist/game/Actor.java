package heist.game;

import heist.gfx.*;

/** One body on the move: takes clips and poses and never jumps from one to the next. */
final class Actor {
    final Rig rig; final People people; final Pose pose = new Pose(), want = new Pose(), old = new Pose();
    float x, y, z, yaw, size = 1, belly, thick, fat = 1; private float mix; private String key = ""; private boolean fresh = true;
    /** What the insides show, 1 usual. */ float heart = 1, gut = 1, bladder = .15f;
    /** What the hands hold, eased. */ private final float[] had = new float[16]; private final float[] m = new float[12], put = new float[12];

    Actor(People p, int shape) { people = p; rig = new Rig(p.shapes[shape]); }
    /** A new way of moving starts from however the body is held now. */
    boolean start(String k) { if (k.equals(key)) return false; old.copy(pose); key = k; mix = fresh ? 0 : 1; return true; }
    String key() { return key; }
    /** A step to somewhere else is walked, never jumped. */ private float tx, ty, tz, ox, oy, oz; /** How fast a step aside is made, and how quickly one way of moving becomes another. */ float ease = 9, blend = .22f; /** How far the feet have carried the body, ahead as it faces. */ float gone; /** How far the body still is from where it should be. */ float late() { return V.len(ox, oy, oz); }
    void place(float x, float y, float z, float yaw, float dt) { if (fresh || dt <= 0) ox = oy = oz = 0; else { float d = V.len(x - tx, y - ty, z - tz); if (d > .06f + 8 * dt && d < 1.9f) { ox += tx - x; oy += ty - y; oz += tz - z; } float e = (float) Math.exp(-ease * dt); ox *= e; oy *= e; oz *= e; } tx = x; ty = y; tz = z; float was = this.x; this.x = x + ox; if (!fresh && Math.abs(this.x - was) < 1) gone += (this.x - was) * (V.sin(yaw) < 0 ? -1 : 1); this.y = y + oy; this.z = z + oz; if (fresh || dt <= 0) this.yaw = yaw; else { float d = V.turn(yaw - this.yaw); this.yaw = V.turn(this.yaw + d * (1 - (float) Math.exp(-11 * dt))); } }
    /** Works out the bones; want holds the pose, hold in the rig is in the world. */
    void solve(float dt) {
        // a hand takes hold and lets go in a fifth of a second, wherever it is told to go
        for (int k = 0; k < 16; k += 4) { boolean on = rig.hold[k] > 0; if (on) for (int i = 1; i < 4; i++) had[k + i] += (rig.hold[k + i] - had[k + i]) * (fresh || k >= 8 || had[k] < .02f || dt <= 0 ? 1 : 1 - (float) Math.exp(-22 * dt)); float step = dt / .2f, to = on ? rig.hold[k] : 0; had[k] = fresh || dt <= 0 ? to : V.clamp(to, had[k] - step, had[k] + step); float e = had[k] * had[k] * (3 - 2 * had[k]); rig.hold[k] = e; for (int i = 1; i < 4; i++) rig.hold[k + i] = had[k + i]; }
        pose.copy(want); if (mix > 0) { pose.blend(old, mix * mix * (3 - 2 * mix)); mix = Math.max(0, mix - dt / blend); } fresh = false; rig.x = rig.y = rig.z = 0; rig.yaw = yaw; rig.solve(pose);
    }
    void reach(int hand, float weight, float wx, float wy, float wz) { int k = hand * 4; rig.hold[k] = weight; rig.hold[k + 1] = (wx - x) / size; rig.hold[k + 2] = (wy - y) / size; rig.hold[k + 3] = (wz - z) / size; }
    /** Holds a hand at a place seen from the body: to its left, up, ahead. */
    void reachOwn(int hand, float weight, float a, float b, float c) { float s = V.sin(yaw), k = V.cos(yaw); reach(hand, weight, x + (a * k + c * s) * size, y + b * size, z + (-a * s + c * k) * size); }
    void free() { for (int i = 0; i < 4; i++) rig.hold[i * 4] = 0; }
    void draw(Xray r, float gain) { r.person(rig.shape, rig.bones, x, y, z, size, belly, thick, heart, gut, bladder, gain); }
    /** The place of a bone in the world, for things worn or carried. */
    float[] on(int b) { return on(b, 1); }
    float[] on(int b, float big) { float[] q = rig.bones; for (int i = 0; i < 3; i++) { for (int j = 0; j < 3; j++) m[i * 4 + j] = q[b * 12 + i * 4 + j] * size * big; m[i * 4 + 3] = rig.at[b * 3 + i] * size + (i == 0 ? x : i == 1 ? y : z); } return m; }
    float at(int b, int i) { return rig.at[b * 3 + i] * size + (i == 0 ? x : i == 1 ? y : z); }
    /** Moves a place on a bone by its own directions. */
    float[] off(float[] t, float a, float b, float c) { System.arraycopy(t, 0, put, 0, 12); for (int i = 0; i < 3; i++) put[i * 4 + 3] += t[i * 4] * a + t[i * 4 + 1] * b + t[i * 4 + 2] * c; return put; }
}
