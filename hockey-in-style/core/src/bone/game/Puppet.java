package bone.game;

import bone.gfx.Actor;
import bone.gfx.Coat;
import bone.sim.*;

/** Moves one carved piece as its skater or keeper moves: it leans, strides, swings, wobbles, topples and gets up again. */
final class Puppet {
    final Actor a;
    final Skater s;
    final Keeper k;
    private final int n;
    private float phase, topple, toppleX, wave, lift, hop, hopV;
    /** What is left of a way that the rules take in one step, to the bench at the side and back. */
    private float farX, farZ, wasX, wasZ;
    private float look, nod, arm, armUp, twist, lean, leanX, leanZ, meet;

    Puppet(Skater s, Coat c) {
        this.s = s;
        k = null;
        n = s.side * 3 + s.number;
        a = new Actor(s.kind.id(), c);
        phase = n * 1.7f;
    }

    Puppet(Keeper k, Coat c) {
        this.k = k;
        s = null;
        n = 6 + k.side;
        a = new Actor("keeper", c);
        a.scale = 1.07f;
        phase = n * 1.7f;
    }

    /** The swing of a stick t seconds after the puck has gone: right through, then slowly back. */
    private static float swing(float t) {
        if (t < 0.07f) return U.mix(0.25f, -1.0f, t / 0.07f);
        return -1.0f * (1 - U.step(0.16f, 0.62f, t));
    }

    /** How far to the right of its face a skater holds the stick. */
    private static final float STICK = 0.61f;

    private boolean fresh;

    /** Put somewhere else: no gliding there. */
    void placed() { fresh = true; }

    void move(Match m, float dt) {
        int side = s != null ? s.side : k.side;
        float t = m.tick / 120f, x = s != null ? s.x : k.x, z = s != null ? s.z : k.z, f = s != null ? s.face : k.face;
        boolean over = m.state == Match.OVER, party = m.state == Match.GOAL || over;
        boolean glad = party && (over ? m.score[side] > m.score[1 - side] : m.scorer == side);
        // Each one takes a moment of its own to understand.
        float since = m.time - 0.12f - 0.5f * U.hash(n * 5 + m.goals.size());
        if (m.state == Match.PLAY && U.len(x - wasX, z - wasZ) > 0.8f && (wasX != 0 || wasZ != 0)) { farX += wasX - x; farZ += wasZ - z; }
        if (m.state == Match.DRAW || fresh) farX = farZ = 0;
        fresh = false;
        if (m.state == Match.DRAW && m.time < 0.03f) { topple = wave = hop = leanX = leanZ = arm = armUp = 0; }
        wasX = x;
        wasZ = z;
        float left = U.len(farX, farZ), keep = Math.max(0, left - (3 + left * 2.5f) * dt) / Math.max(1e-3f, left);
        farX *= keep;
        farZ *= keep;
        a.x = x + farX;
        a.z = z + farZ;
        if (k != null) {
            // The shield makes it wider on one side; what the rules guard lies evenly round its middle.
            a.x += 0.09f * U.cos(f);
            a.z -= 0.09f * U.sin(f);
        }
        a.face = f;
        a.mood = party && since > 0 ? glad ? 1 : -1 : 0;
        if (s != null && s.out > 0) a.mood = -1;
        float toLook = U.clamp(U.turn(f, U.atan2(m.px - x, m.pz - z)), -1.25f, 1.25f), toNod = 0, toArm = 0, toLift = 0, toTwist = 0, tx = 0, tz = 0;
        float up = 0;
        if (s != null) {
            float v = s.speed();
            phase += dt * (1.2f + v * 1.05f);
            float go = U.sat(v / 6), st = U.sin(phase * 2.1f);
            // Leaning into a turn or a stop, forward when racing, from foot to foot with every stride.
            tx = U.clamp(s.leanX * 0.016f, -0.30f, 0.30f) + U.sin(f) * 0.09f * go + U.cos(f) * st * 0.055f * go;
            tz = U.clamp(s.leanZ * 0.016f, -0.30f, 0.30f) + U.cos(f) * 0.09f * go - U.sin(f) * st * 0.055f * go;
            toTwist = st * 0.10f * go;
            toArm = 0.10f * U.sin(phase * 0.7f) - 0.16f * st * go;
            if (m.carrier == s) toArm = 0.26f * U.sin(t * 9) * U.sat(v / 5) + 0.05f;
            if (m.goingTo == s && m.carrier == null) toArm = m.ready > 0 && s == m.me ? 0.95f : 0.25f;
            // Turns to bring the stick to a puck that arrives on the wrong side, and is still turned that way when it leaves.
            float toMeet = 0, near = U.len(m.px - x, m.pz - z);
            boolean comes = m.state == Match.PLAY && m.goingTo == s && m.carrier == null && near < 4.5f, has = m.carrier == s;
            if (comes || has && near > 0.4f) toMeet = U.clamp(U.turn(f + STICK, U.atan2(m.px - x, m.pz - z)), -2.4f, 2.4f);
            else if (s.swing < 0.22f) toMeet = meet;
            meet += U.clamp(U.ease(0, toMeet - meet, comes ? 14 : 9, dt), -13 * dt, 13 * dt);
            a.face += meet;
            toLook = U.clamp(toLook - meet, -1.25f, 1.25f);
            if (s.lunge > 0) { tx += U.sin(f) * 0.26f; tz += U.cos(f) * 0.26f; toArm = -0.35f; }
            if (m.brain[side].winder == s) { tx -= U.sin(f) * 0.16f; tz -= U.cos(f) * 0.16f; toArm = 0.6f; }
            if (s.dizzy > 0) {
                float w = 0.30f * U.sat(s.dizzy * 2);
                tx = U.sin(t * 11 + n) * w;
                tz = U.cos(t * 11 + n) * w;
                toLook = 0;
            }
            if (s.out > 0) { up = 0.52f; toNod = 0.35f; toLook = 0.3f * U.sin(t * 0.7f); toArm = 0; }
        } else {
            phase += dt * (2 + Math.abs(k.vx) * 2);
            tx = U.clamp(-k.vx * 0.02f, -0.1f, 0.1f) + 0.55f * (k.right - k.left);
            tz = (k.side == 0 ? -1 : 1) * 0.06f;
            toArm = (k.side == 0 ? k.right - k.left : k.left - k.right) * -0.7f + 0.05f * U.sin(phase);
            toLift = 0.3f * Math.max(k.left, k.right);
            if (k.hold > 0) { toNod = 0.3f; }
            // Down on its shield after a shot it could not hold.
            if (k.down > 0) { tx += 0.42f * (k.vx < 0 ? 1 : -1); toNod = 0.45f; toArm = 0.6f; }
            up = 0.025f * Math.abs(U.sin(phase * 1.1f));
        }
        if (party && since > 0 && (s == null || s.out <= 0)) {
            if (glad) {
                boolean hero = s != null && s == m.shooter;
                toLift = hero ? 1.25f : 0.5f + 0.45f * U.hash(n);
                toLook = 0.5f * U.sin(since * (2.2f + n * 0.31f));
                toNod = -0.22f;
                float beat = hero ? 6.2f : 4.1f + 0.7f * (n % 3);
                hop = Math.max(0, hop + hopV * dt);
                hopV -= 13 * dt;
                if (hop <= 0 && since < 2.4f - 0.3f * (n % 3)) hopV = hero ? 3.0f : n % 3 == 1 ? 0.9f : 1.7f;
                else if (hop <= 0) hopV = 0;
                if (n % 3 == 1 || hero) { tx += 0.13f * U.sin(since * beat); }
                if (n % 3 == 2) toTwist = 0.6f * U.sin(since * 3.1f);
                if (hero) a.face += Math.min(since, 1.1f) / 1.1f * 2 * U.PI;
            } else {
                toNod = 0.32f + 0.12f * U.hash(n * 3);
                toLook = U.clamp(toLook, -0.4f, 0.4f) + 0.35f * U.sin(since * (1.1f + 0.2f * n)) * (n % 2);
                toArm = 0;
                tx *= 0.5f;
                tz *= 0.5f;
                if (n % 3 == 0) { tx += U.sin(f) * 0.08f; tz += U.cos(f) * 0.08f; }
            }
        } else {
            hop = Math.max(0, hop - 4 * dt);
            hopV = 0;
        }
        // A beaten keeper falls over like a king that gives up.
        boolean falls = k != null && !k.away && (m.state == Match.GOAL && m.scorer != k.side || over && !glad) && since > -0.1f;
        if (falls) {
            if (topple == 0) toppleX = m.px < k.x ? 1 : -1;
            wave += dt * (0.6f + 7 * U.sin(Math.min(topple, 1.35f)));
            topple = Math.min(1.42f, topple + wave * dt);
            if (topple >= 1.42f && wave > 0.6f) { wave = -wave * 0.28f; topple = 1.41f; }
        } else if (topple > 0) {
            wave = 0;
            topple = Math.max(0, topple - 3.6f * dt);
        }
        look = U.ease(look, toLook, 9, dt);
        nod = U.ease(nod, toNod, 7, dt);
        arm = U.ease(arm, toArm, 14, dt);
        armUp = U.ease(armUp, toLift, 8, dt);
        twist = U.ease(twist, toTwist, 12, dt);
        leanX = U.ease(leanX, tx, 13, dt);
        leanZ = U.ease(leanZ, tz, 13, dt);
        lift = U.ease(lift, up, 9, dt);
        a.y = lift + hop;
        a.headTurn = look;
        a.headNod = nod;
        a.headTilt = 0.05f * U.sin(phase * 0.5f);
        a.armTurn = arm;
        a.armLift = armUp;
        a.twist = twist;
        if (s != null && s.swing < 0.62f && !party) {
            float w = swing(s.swing) * (0.5f + 0.7f * s.swingHard);
            a.armTurn = w;
            a.twist = twist + w * 0.35f;
        }
        if (topple > 0) {
            a.tiltX = toppleX * topple;
            a.tiltZ = 0.02f;
            a.y = 0;
            a.armLift = 0;
        } else {
            a.tiltX = leanX;
            a.tiltZ = leanZ;
        }
    }
}
