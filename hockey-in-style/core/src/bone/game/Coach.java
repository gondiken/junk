package bone.game;

import bone.gfx.*;
import bone.sim.*;

/** Old Tusk, the walrus. He stands in goal himself, sets up one situation, and only the idea gets past him. */
final class Coach {
    static final int COUNT = 8;
    static final String[] NAME = {"Skate, pass, shoot", "Make him slide", "Use black ice", "Stay in front of him", "When to lunge", "Take the rebound", "Off the planks", "Turn away"};
    /** What he says when a lesson begins, and when it has been understood. */
    static final String[] IDEA = {"Drag to skate", "A sliding keeper comes late", "White ice slows the puck", "Get between him and your goal", "Wait until he is close", "Shoot at the far side, then again", "The puck comes back at an angle", "Let him lunge, then go past"};
    static final String[] DONE = {"Now you can play", "Pass across, shoot at once", "Black ice keeps it fast", "In front of him, then lunge", "Close, then lunge", "Always follow your shot", "Planks go round people", "A lunge leaves him behind"};
    private static final float LONG = 75;

    final int which;
    final Play p;
    final Match m;
    private int stage, good, need = 2, tries;
    /** In the way when he had to shoot, and for how long he has had no way through. */
    private boolean stood;
    private float block;
    private float time, rest = -1, still, slow = 1;
    boolean over;
    private String says;
    private float saysFor;
    private float handT;
    private float evade = -1;

    Coach(int which, Play p) {
        this.which = which;
        this.p = p;
        m = p.m;
        m.lesson = true;
        if (which == 0) need = 3;
        set();
        tell(IDEA[which], 3.2f);
    }

    /** The match a lesson is played in. */
    static Match match(int which, Kind[] mine, int seed) {
        Rink r = new Rink(8.2f, 17.5f, which == 6 ? 0.78f : 0.18f, which == 2 ? 0.3f : 1, 0, 0, new float[0][], new float[0][]);
        Style home = new Style().feet(0.95f).keeper(3.2f, 0.13f, 1.15f), away = new Style().feet(0.8f).defend(0, 1, 0).keeper(which == 0 ? 0.2f : which == 2 ? 1.9f : 2.5f, which == 2 ? 0.19f : 0.15f, 1.1f);
        Kind[] page = {Kind.PAGE, Kind.PAGE, Kind.PAGE};
        Match m = new Match(r, page, page, home, away, 600, seed);
        m.lesson = true;
        return m;
    }

    static int place(int which) { return which == 6 ? 1 : 0; }

    private void tell(String s, float secs) {
        says = s;
        saysFor = secs;
    }

    private void put(int i, float x, float z, float face) {
        Skater s = m.all[i];
        s.out = 0;
        s.x = x;
        s.z = z;
        s.vx = s.vz = s.lunge = s.slow = s.dizzy = s.blind = s.wantX = s.wantZ = 0;
        s.face = face;
        s.swing = s.since = 9;
    }

    /** Takes a piece off the ice. */
    private void off(int i) {
        put(i, i < 3 ? -m.rink.w - 1.3f : m.rink.w + 1.3f, i < 3 ? 1.2f + i : -1.2f - i, i < 3 ? U.PI / 2 : -U.PI / 2);
        m.all[i].out = 9999;
    }

    private void give(int i) {
        m.state = Match.PLAY;
        m.carrier = m.last = m.all[i];
        m.goingTo = null;
        m.px = m.all[i].bladeX();
        m.pz = m.all[i].bladeZ();
        m.py = m.pvx = m.pvy = m.pvz = 0;
        m.grip = 1;
        if (i < 3) m.me = m.all[i];
        m.ready = 0;
        m.shot = false;
        m.flying = 0;
        m.clock = 600;
        for (Keeper k : m.keeper) { k.stand(m.rink, m.px, m.pz); k.saved = 9; }
        m.shotAge = 9;
        m.shots[1] = 0;
    }

    private void set() {
        arrange();
        p.placed();
    }

    private void arrange() {
        float up = U.PI;
        rest = -1;
        still = 0;
        stood = false;
        block = 0;
        evade = -1;
        slow = tries >= 3 * (good + 1) ? 0.45f : tries == 0 && good == 0 || tries > 1 + good ? 0.6f : good == 0 ? 0.8f : 1;
        m.crossed = 9;
        float s = good % 2 == 0 ? 1 : -1, g = -m.rink.goal;
        for (int i = 0; i < 6; i++) off(i);
        m.brain[0].still = m.brain[1].still = true;
        m.rink.sweep();
        p.w.worn.sweep(99);
        switch (which) {
            case 0:
                put(0, 0, stage == 0 ? 3 : -3, up);
                put(1, 3.4f, -7.5f, up);
                if (stage == 0) off(1);
                give(0);
                if (stage == 2) { put(0, 0.5f, -7.5f, up); off(1); give(0); m.keeper[1].x = -0.85f; }
                break;
            case 1:
                // The second time a rival is in the way: skating on opens it.
                put(0, good == 0 ? -3.6f * s : -4.4f * s, g + (good == 0 ? 5.4f : 7.2f), up);
                put(1, 3.3f * s, g + (good == 0 ? 5.0f : 3.4f), up);
                if (good > 0) { put(3, -0.3f * s, g + 5.4f, 0); m.keeper[1].quick = 2.2f; }
                give(0);
                break;
            case 2:
                // The same distance to both; one way is worn white.
                put(0, 0, g + 8.6f, up);
                put(1, -4.3f, g + 3.7f, up);
                put(2, 4.3f, g + 3.7f, up);
                put(3, 0, g + 4.3f, 0);
                m.rink.gentle = false;
                for (int i = 0; i < 60; i++) {
                    float t = i / 59f, x = -s * (0.6f + 3.2f * t), z = g + 7.6f - 3.6f * t;
                    for (int j = 0; j < 7; j++) m.rink.cut(x + 0.5f * U.sin(j * 2.1f + i), z + 0.6f * U.cos(j * 3.3f + i), 2.38f);
                    for (int j = 0; j < 3; j++) {
                        p.w.worn.skate(20 + j, x - 0.8f, z + 0.9f * U.sin(i * 1.3f + j * 2), 0);
                        p.w.worn.skate(20 + j, x + 0.8f, z + 0.9f * U.sin(i * 1.7f + j * 2), 0.3f);
                    }
                }
                give(0);
                break;
            case 3:
                put(3, -2.6f * s, -g - 12.5f, 0);
                put(0, 3.6f * s, -g - 7.0f, up);
                give(3);
                m.me = m.all[0];
                break;
            case 4:
                put(3, 1.5f * s, -2.5f, 0);
                put(0, 0, 5.5f, up);
                give(3);
                m.me = m.all[0];
                break;
            case 5:
                put(0, -2.4f * s, g + 6.6f, up);
                put(1, 2.7f * s, g + 2.6f, up);
                give(0);
                break;
            case 6:
                put(0, 3.6f * s, g + 10.5f, up);
                put(3, 3.0f * s, g + 7.2f, 0);
                put(1, 3.4f * s, g + 3.6f, up);
                m.all[3].since = 9;
                give(0);
                break;
            default:
                put(0, 0, 3, up);
                put(3, 0, -4, 0);
                put(4, 0, 30, 0);
                off(4);
                give(0);
                break;
        }
    }

    private void win(String s) {
        good++;
        tell(s, 1.6f);
        rest = 1.6f;
    }

    private void fail(String s) {
        tries++;
        tell(s, 1.9f);
        rest = 1.9f;
    }

    /** Runs before the match itself. Answers how fast time goes. */
    float run(float dt) {
        time += dt;
        if (rest >= 0) p.heard.clear();
        saysFor -= dt;
        handT += dt;
        if (rest >= 0) {
            rest -= dt;
            p.darken = rest < 0.22f && good < need && time <= LONG;
            if (rest < 0) {
                if (good >= need || time > LONG) finish();
                else set();
            }
            return 0.75f;
        }
        still += dt;
        if (time > LONG + 6) { finish(); return 1; }
        for (Match.Event e : p.heard) hear(e);
        if (rest >= 0) return 0.75f;
        float g = -m.rink.goal;
        Skater me = m.all[0];
        for (Skater s : m.all) s.wantX = s.wantZ = 0;
        switch (which) {
            case 0:
                if (stage == 0 && U.len(me.x - 2.6f, me.z + 2.5f) < 1.2f) { stage = 1; win("Good!"); }
                if (stage == 1 && m.carrier == m.all[1]) { stage = 2; win("Good pass!"); }
                break;
            case 1:
                watchSlide();
                break;
            case 2:
                hold(1);
                hold(2);
                // He goes for any puck that takes its time.
                if (m.carrier == null && m.goingTo != null && m.flying > 0.18f && !m.shot) m.brain[1].meet(m.all[3]);
                if (m.carrier == m.all[3]) fail("Too slow on white ice");
                else if (m.carrier == null && m.flying > 0.9f) fail(m.passWhite > 0.35f ? "Too slow on white ice" : "Again");
                break;
            case 3: comes(dt, g); break;
            case 4: carrierRuns(dt); break;
            case 5:
                if (m.carrier == null && m.flying > 3.5f) fail("Shoot at one side");
                break;
            case 6: {
                Skater b = m.all[3];
                // He stands in the way and follows the puck a little.
                float tx = U.clamp(m.px, -m.rink.w + 1.6f, m.rink.w - 1.6f) * 0.92f;
                b.wantX = U.clamp((tx - b.x) * 0.8f, -0.35f, 0.35f);
                b.wantZ = 0;
                if (m.carrier == b) fail("He caught it");
                else if (m.carrier == m.all[1] && still > 0.3f) win("Round him!");
                break;
            }
            default: chaser(dt);
        }
        // Whoever only waits is shown again.
        if (still > 9 && which != 3 && which != 4) { still = 0; handT = 0; if (m.carrier == null) set(); }
        return slow;
    }

    private void watchSlide() { hold(1); }

    /** A team-mate that waits, stick ready, and comes a step towards a slow puck. */
    private void hold(int i) {
        Skater s = m.all[i];
        if (m.goingTo == s && m.carrier == null && s != m.me) { s.wantX = U.clamp(m.px - s.x, -0.4f, 0.4f); s.wantZ = U.clamp(m.pz - s.z, -0.4f, 0.4f); }
    }

    /** On the way from the puck to our goal, on the goal's side of it. */
    private boolean front() {
        Skater me = m.all[0];
        float line = m.rink.goal;
        return me.z > m.pz + 0.6f && U.line(me.x, me.z, m.px, m.pz, 0, line) < 1.0f;
    }

    /** One comes straight for the goal. With somebody in front of him he has no way and shoots badly; else he walks in. */
    private void comes(float dt, float g) {
        Skater a = m.all[3], me = m.all[0];
        float line = -g;
        if (m.state != Match.PLAY) return;
        if (still > 14) { fail("Again"); return; }
        if (stood) {
            // He has shot with no way through: a moment to see it stopped, and that was it.
            block += dt * slow;
            if (block > 2.1f || m.carrier == me || m.keeper[0].hold > 0) win("He had no way");
            return;
        }
        if (m.carrier == a) {
            boolean shut = front() && U.len(me.x - m.px, me.z - m.pz) < 5;
            if (shut) block += dt * slow;
            float x = -a.x, z = line - a.z, l = Math.max(0.1f, U.len(x, z)), v = shut ? 0.25f : 0.68f;
            a.wantX = x / l * v;
            a.wantZ = z / l * v;
            if (block > 1.3f) { stood = true; m.shoot(a, m.keeper[0].x > 0 ? 0.6f : -0.6f, 0.4f, false); }
            else if (l < 4.6f) m.shoot(a, m.keeper[0].x > 0 ? -1.0f : 1.0f, 1, true);
        } else if (m.carrier == me && block < 0.4f) fail("Get in front of him");
        else if (m.carrier == me) win("He had no way");
        else if (m.keeper[0].hold > 0 || m.shotAge > 1 && m.shotAge < 4) fail("He had a free shot");
    }

    private void carrierRuns(float dt) {
        Skater a = m.all[3], me = m.all[0];
        if (m.state != Match.PLAY) return;
        if (m.carrier == a) {
            float d = U.len(m.px - me.x, m.pz - me.z);
            a.wantZ = 0.62f;
            a.wantX = U.clamp(-a.x * 0.08f, -0.3f, 0.3f);
            // A lunge from too far away is seen, and he steps aside.
            if (me.lunge > 0.1f && d > 3.1f && evade < 0) { evade = me.x < a.x ? 1 : 2; me.blind = 1.6f; }
            if (evade > 0) { a.wantX = evade == 1 ? 0.75f : -0.75f; me.slow = 0.5f; }
            if (evade > 0 && a.z > me.z + 0.6f) { fail("Too early: wait"); return; }
            if (a.z > 11) { fail(evade > 0 ? "Too early: wait" : "Now go to him"); }
        } else if (m.carrier == me || m.carrier == null && m.last == me && still > 0.4f) win("Got it!");
        else if (m.keeper[0].hold > 0) fail("Again");
    }

    private float lungeWait;
    private boolean lunged;

    private void chaser(float dt) {
        Skater b = m.all[3], me = m.all[0];
        if (m.state != Match.PLAY) return;
        if (still < 0.1f) { lungeWait = -1; lunged = false; }
        float dx = m.px - b.x, dz = m.pz - b.z, d = U.len(dx, dz);
        if (m.carrier == b || m.carrier == null && still > 0.5f) { fail(lunged ? "Turn round when he leans" : "He took it"); return; }
        if (lunged) {
            b.wantX = b.wantZ = 0;
            if (b.lunge <= 0 && m.carrier == me && b.slow <= 0.35f) win("Past him!");
            return;
        }
        if (lungeWait >= 0) {
            // Leaning back, then the jump: at where the puck is now.
            lungeWait += dt * slow;
            b.wantX = b.wantZ = 0;
            m.brain[1].winder = b;
            if (lungeWait > 0.42f) {
                m.brain[1].winder = null;
                m.lunge(b, aimX - b.x, aimZ - b.z);
                b.slow = 0.9f;
                lunged = true;
            } else if (lungeWait < 0.12f) { aimX = m.px; aimZ = m.pz; }
        } else if (d < 2.6f) { lungeWait = 0; aimX = m.px; aimZ = m.pz; }
        else { b.wantX = dx / d * 0.7f; b.wantZ = dz / d * 0.7f; }
    }

    private float aimX, aimZ;

    private void hear(Match.Event e) {
        if (rest >= 0) return;
        if (which == 2 && e.what == Match.CATCH && e.side == 0) { if (m.passWhite < 0.35f) win("Fast over black ice"); else fail("Too slow on white ice"); return; }
        if (e.what == Match.SCORED) {
            if (which == 3) fail("Get in front of him");
            else if (which == 0 && stage == 2) win("Goal!");
            else if (which == 1) { if (m.why == Match.SLID) win("He was still sliding"); else win("Goal!"); }
            else if (which == 2) win("Goal!");
            else if (which == 5) win(m.why == Match.REBOUND ? "That is a rebound" : "Goal!");
        } else if (e.what == Match.SAVE && e.side == 1) {
            if (which == 5 && e.force > 0.4f) tell("Now! Shoot again", 1.5f);
            else if (which == 2) fail(m.passWhite > 0.35f ? "Too slow on white ice" : "He was ready");
            else if (which > 0) fail("He was ready");
            else set();
        } else if ((e.what == Match.MISS || e.what == Match.POST) && (which == 1 || which == 2)) fail("Just wide");
        else if (e.what == Match.STEAL && e.side == 1 && which < 2) fail(which == 1 && good > 0 ? "He was in the way" : "Again");
    }

    private void finish() {
        if (over) return;
        over = true;
        p.app.taught(which, good > 0);
    }

    /** The hand that shows what to do. */
    void hud(Ui u) {
        float y = u.top + 16;
        u.tablet("bone", 60, y, 880, need > 0 ? 184 : 128, 1);
        u.sign("coach", 134, y + (need > 0 ? 92 : 64), 48, Ui.INK, 1);
        String s = saying();
        u.fit(true, s, 540, y + 64, 60, 680, 1, Ui.INK, 1);
        for (int i = 0; i < need; i++) u.sign("puck", 500 + (i - (need - 1) / 2f) * 64 + 40, y + 144, 25, i < good ? 0xB06A08 : 0x6A5638, i < good ? 1 : 0.8f);
        if (rest < 0 && good < need) hand(u);
    }

    /** Two or three words for what to do now. */
    private String line() {
        switch (which) {
            case 0: return stage == 0 ? "Drag to skate" : stage == 1 ? "Flick to pass" : "Flick to shoot";
            case 1: return m.carrier == m.all[0] ? shut() ? "Red ring: he is in the way" : "Pass across" : "Shoot at once!";
            case 2: return "Pass over black ice";
            case 3: return front() ? "Stay there!" : "Get in front of him";
            case 4: return U.len(m.px - m.all[0].x, m.pz - m.all[0].z) < 2.9f ? "Flick at him!" : "Get in his way";
            case 5: return m.shots[0] > 0 && m.shotAge < 3 ? "Shoot again!" : "Shoot at the far side";
            case 6: return "Flick at the planks";
            default: return m.brain[1].winder != null ? "Now turn!" : "Skate on";
        }
    }

    /** In the way of the one pass there is. */
    private boolean shut() { return m.carrier == m.all[0] && !m.free(m.all[1]); }

    private final float[] a = new float[2], b = new float[2];

    private void hand(Ui u) {
        if (tries + good > 2 && still < 5) return;
        float s = good % 2 == 0 ? 1 : -1, x0 = m.px, z0 = m.pz, x1, z1, g = -m.rink.goal;
        boolean drag = false;
        switch (which) {
            case 0:
                if (stage == 0) { x1 = 2.6f; z1 = -2.5f; drag = true; p.w.mark(0, x1, z1, 1.1f, 1.1f, handT, 0.08f, 0xFFC04A, 0.9f); }
                else if (stage == 1) { x1 = m.all[1].x; z1 = m.all[1].z; }
                else { x1 = 0.9f; z1 = g; }
                break;
            case 1: if (shut()) { x1 = x0; z1 = g + 4.6f; drag = true; p.w.mark(0, x1, z1, 1.0f, 1.0f, handT, 0.08f, 0xFFC04A, 0.9f); } else if (m.carrier == m.all[0] || m.coming() && m.me == m.all[0]) { x1 = m.all[1].x; z1 = m.all[1].z; } else { x0 = m.all[1].x; z0 = m.all[1].z; x1 = -0.7f * s * -1; z1 = g; x1 = 0.9f * s; } break;
            case 2: if (m.carrier == m.all[0]) { x1 = 4.3f * s; z1 = g + 3.7f; } else return; break;
            case 3: x0 = m.all[0].x; z0 = m.all[0].z; x1 = U.mix(m.px, 0, 0.32f); z1 = U.mix(m.pz, -g, 0.32f); drag = true; p.w.mark(0, x1, z1, 1.0f, 1.0f, handT, 0.08f, 0xFFC04A, 0.9f); break;
            case 4: x0 = m.all[0].x; z0 = m.all[0].z; x1 = m.px; z1 = m.pz; if (U.len(x1 - x0, z1 - z0) > 2.9f) return; break;
            case 5: x1 = 0.95f * s; z1 = g; break;
            case 6: if (m.carrier != m.all[0]) return; x1 = m.rink.w * s; z1 = (z0 + g + 3.6f) / 2 + 0.6f; p.w.path(x1, z1, m.all[1].x, m.all[1].z, 0.06f, -handT * 9, 0xFFC04A, 0.6f); break;
            default: if (m.brain[1].winder == null) return; x0 = m.all[0].x; z0 = m.all[0].z; { float ax = x0 - m.all[3].x, az = z0 - m.all[3].z, al = Math.max(0.1f, U.len(ax, az)); x1 = x0 + (ax * 2.6f + az * 1.4f) / al; z1 = z0 + (az * 2.6f - ax * 1.4f) / al; } drag = true;
        }
        float t = (handT % 1.5f) / 1.5f, q = drag ? U.step(0.1f, 0.8f, t) : U.step(0.25f, 0.55f, t), al = U.sat(t * 8) * U.sat((1 - t) * 6);
        p.w.spot(x0, 0, z0, a);
        p.w.spot(x1, 0, z1, b);
        float ax = a[0] * u.wide - u.left, ay = a[1] * u.tall, bx = b[0] * u.wide - u.left, by = b[1] * u.tall, l = U.len(bx - ax, by - ay), k = l > 330 ? 330 / l : 1;
        float hx = ax + (bx - ax) * k * q, hy = ay + (by - ay) * k * q;
        p.w.path(x0, z0, x1, z1, 0.09f, -handT * 12, 0xFFC04A, 0.75f);
        u.sign("finger", hx + 14 + 4, hy + 60 + 5, 62, 0x20120C, al * 0.6f);
        u.sign("finger", hx + 14, hy + 60, 58, Ui.PALE, al);
    }

    String saying() { return saysFor > 0 && says != null ? says : line(); }

    int right() { return good; }

    int wrong() { return tries; }
}
