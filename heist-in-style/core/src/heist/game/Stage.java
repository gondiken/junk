package heist.game;

import heist.gfx.*;
import heist.sim.Job;

/** Pictures outside the jobs: the home screen's conveyor belts and the story, all seen by the same light. */
final class Stage {
    private final Kit kit; private final float[] m = new float[12]; private float t; private final Actor[] who = new Actor[8]; private final Thing belt = new Thing(), roll = new Thing(), arch = new Thing(), title = new Thing(), title2 = new Thing(), hat = new Thing(), cane = new Thing(), desk = new Thing(), lamp = new Thing(); private final Thing[] cases = new Thing[4]; private Xray r;
    static final int STERLING = 4, BOSS = 5, OTHER = 6, KID = 7;

    Stage(Kit k) {
        kit = k; for (int i = 0; i < 8; i++) who[i] = i < 4 ? Cast.gang(k, i) : new Actor(k.people, i == OTHER || i == KID ? 1 : 0); who[STERLING].belly = .12f; who[STERLING].size = 1.03f; who[BOSS].belly = .05f; who[KID].size = .62f;
        belt.of(Thing.PLASTIC, 1.1f).box(0, -.02f, 0, 9, .035f, .8f).box(0, -.24f, 0, 9, .03f, .8f); belt.of(Thing.METAL, 1.1f).box(0, -.13f, .43f, 9, .09f, .02f).box(0, -.13f, -.43f, 9, .09f, .02f); roll.of(Thing.METAL, 1.5f).hose(.095f, .012f, 0, -.13f, -.4f, 0, -.13f, .4f); roll.of(Thing.METAL, 2.4f).rod(.016f, 0, -.13f, -.44f, 0, -.13f, .44f).rod(.008f, -.09f, -.13f, .4f, .09f, -.13f, .4f).rod(.008f, 0, -.22f, .4f, 0, -.04f, .4f);
        arch.of(Thing.METAL, .55f).box(0, .62f, 0, 1.5f, 1.30f, 1.1f, .02f); arch.of(Thing.METAL, 1.4f).box(0, 1.34f, 0, 1.7f, .14f, 1.2f, .02f); arch.of(Thing.DENSE, .8f).box(0, 1.34f, 0, .3f, .10f, .3f); arch.of(Thing.PLASTIC, 1); for (int i = 0; i < 7; i++) arch.box(-.75f, .62f, -.42f + i * .14f, .012f, 1.1f, .11f).box(.75f, .62f, -.42f + i * .14f, .012f, 1.1f, .11f); arch.of(Thing.METAL, 2.6f).gear(.5f, 1.34f, .2f, .10f, 11, .04f, 0);
        for (int i = 0; i < 4; i++) { Thing c = cases[i] = new Thing(); float w = i == 3 ? 2.5f : new float[]{.95f, 1.2f, 1.7f}[i], h = i == 3 ? 1.05f : new float[]{.62f, .78f, 1.02f}[i]; c.of(Thing.WOOD, .9f).box(0, h / 2, 0, w, h, .46f, .018f); c.of(Thing.WOOD, 1.4f).box(-w * .3f, h / 2, 0, .07f, h + .02f, .48f, .018f).box(w * .3f, h / 2, 0, .07f, h + .02f, .48f, .018f); c.of(Thing.METAL, 2.4f).rod(.016f, -.16f, h, 0, -.14f, h + .11f, 0, .14f, h + .11f, 0, .16f, h, 0).box(-w * .3f, h * .82f, .24f, .10f, .09f, .02f).box(w * .3f, h * .82f, .24f, .10f, .09f, .02f); for (int q = 0; q < 4; q++) c.ball(q % 2 == 0 ? -w / 2 + .03f : w / 2 - .03f, q < 2 ? .03f : h - .03f, .2f, .035f, .035f, .035f, .01f); }
        letters(title, "HEIST", 1.0f); letters(title2, "HEIST", 1);
        hat.of(Thing.WOOD, 1.8f).turned(0, 0, 0, 18, .02f, .17f, 0, .115f, .015f, .11f, .24f, .01f, .25f); cane.of(Thing.WOOD, 4).rod(.012f, 0, -.80f, 0, 0, 0, 0); cane.of(Thing.DENSE, 2).ball(0, .02f, 0, .035f, .035f, .035f, 0);
        desk.of(Thing.WOOD, 1).box(0, .74f, 0, 1.3f, .05f, .7f).box(-.5f, .37f, 0, .3f, .70f, .6f, .02f).box(.5f, .37f, 0, .3f, .70f, .6f, .02f); lamp.of(Thing.METAL, 2).rod(.012f, 0, 0, 0, 0, .3f, 0, .12f, .42f, 0); lamp.of(Thing.PLASTIC, 1.2f).turned(.16f, .34f, 0, 14, .012f, .12f, 0, .04f, .1f);
    }
    /** Metal letters out of bars. */
    private static void letters(Thing t, String s, float h) {
        t.of(Thing.METAL, 1.25f); float x = -.96f, w = .29f, r = .042f, z = 0; for (char c : s.toCharArray()) { float a = x, b = x + w, m = x + w / 2, l = .12f, u = .80f, n = .46f; switch (c) { case 'H': t.rod(r, a, l, z, a, u, z).rod(r, b, l, z, b, u, z).rod(r, a, n, z, b, n, z); break; case 'E': t.rod(r, b, u, z, a, u, z).rod(r, a, u, z, a, l, z).rod(r, a, l, z, b, l, z).rod(r, a, n, z, b - .05f, n, z); break; case 'I': t.rod(r, m, l, z, m, u, z).rod(r, m - .1f, u, z, m + .1f, u, z).rod(r, m - .1f, l, z, m + .1f, l, z); break; case 'T': t.rod(r, a - .02f, u, z, b + .02f, u, z).rod(r, m, l, z, m, u, z); break; default: { float[] p = new float[27]; for (int i = 0; i < 9; i++) { float k = i / 8f; double g = Math.PI * (.15 + 1.35 * Math.min(1, k * 2)); float px, py; if (i <= 4) { double q = .5 + i * Math.PI / 4 * .95; px = m + w * .5f * V.cos(q); py = .63f + .17f * V.sin(q); if (i == 4) { px = m; py = n; } } else { double q = Math.PI / 2 - (i - 4) * Math.PI / 4 * .95; px = m + w * .5f * V.cos(q); py = .29f + .17f * V.sin(q); } p[i * 3] = px; p[i * 3 + 1] = py; p[i * 3 + 2] = z; } t.rod(r, p); } } t.of(Thing.METAL, 3); t.ball(a, l - 0f, z, .012f, .012f, .012f, 0); t.of(Thing.METAL, 1.25f); x += w + .12f; }
    }
    private void put(Thing th, float x, float y, float z, float yaw, float roll, float s) { r.draw(th, Scene.to(m, x, y, z, yaw, roll, s), 1); }
    private void belts(float y, float speed) { put(belt, 0, y, 0, 0, 0, 1); float g = .36f, o = (t * speed) % g; if (o < 0) o += g; for (float x = -4.4f; x < 4.4f; x += g) put(roll, x + g / 2, y, 0, 0, -t * speed / .095f, 1); }
    /** A body held some way; pose names are those of the clips, and curl and sit. */
    private Actor body(int k, String pose, float x, float y, float z, float yaw, float dt) { return body(k, pose, x, y, z, yaw, dt, 1); }
    private Actor body(int k, String pose, float x, float y, float z, float yaw, float dt, float big) {
        Actor a = who[k]; float keep = a.size; a.free(); a.start(pose); if (pose.equals("curl")) Cast.curl(a.want, .04f * V.sin(t * 2)); else if (pose.equals("sit")) Cast.sit(a.want, .12f + .05f * V.sin(t * 1.3f)); else if (pose.equals("idle")) Cast.idle(kit, a, t, k + 2); else if (pose.equals("walk") || pose.equals("jog") || pose.equals("trudge")) { People.Clip c = kit.people.clip(pose); a.want.read(c, t / c.sec, true); } else { People.Clip c = kit.people.clip(pose); float u = (t + k * .6f) % (c.sec * 2); a.want.read(c, u > c.sec ? 2 * c.sec - u : u, false); }
        a.size = keep * big; a.place(x, y, z, yaw, dt); a.size = keep * big; return a;
    }
    private void show(Actor a, int k, float keep) { a.solve(.016f); a.draw(r, 1); if (k < 4) Cast.gear(kit, r, a, k, t); else if (k == STERLING) { r.draw(hat, a.off(a.on(People.HEAD, 1.08f), 0, .13f, 0), 1); r.draw(kit.key[0], keyAt(a), 1); r.draw(cane, Scene.to(m, a.at(People.FING_L, 0), a.at(People.FING_L, 1), a.at(People.FING_L, 2), 0, 0, 1), 1); } else if (k == BOSS || k == OTHER) { r.draw(kit.cap, a.off(a.on(People.HEAD, 1.08f), 0, k == OTHER ? .085f : .105f, 0), 1); r.draw(kit.belt, a.off(a.on(People.PELVIS, 1.03f), 0, .07f, 0), 1); } a.size = keep; }
    private float[] keyAt(Actor a) { float[] q = a.off(a.on(People.SPINE, .85f), 0, -.02f, .10f); float x = q[3], y = q[7], z = q[11]; return Scene.to(m, x, y, z, .1f, .25f, .85f * a.size); }
    private void person(int k, String pose, float x, float y, float z, float yaw, float dt) { float keep = who[k].size; Actor a = body(k, pose, x, y, z, yaw, dt); show(a, k, keep); }
    private void loot(int l, float x, float y, float s) { put(kit.loot(l), x, y, 0, .25f, 0, s); }

    /** The home screen: the name in a suitcase, and what else goes through tonight. */
    void home(Xray r, float dt, float cy) {
        this.r = r; t += dt; belts(0, 0); put(cases[3], 0, 0, 0, 0, 0, 1.0f); put(title, 0, .02f, 0, 0, 0, 1.03f); loot(1, .98f, .06f, .85f); loot(0, .98f, .60f, .55f);
        float y = -1.62f, v = .42f, span = 9.6f; belts(y, v); for (int i = 0; i < 6; i++) { float x = (t * v + i * span / 6) % span - span / 2; if (Math.abs(x) > 2.9f) continue; int c = i % 2 == 0 ? 2 : i == 3 ? 0 : 1; switch (i) {
            case 0: put(cases[2], x, y, 0, 0, 0, 1); person(Job.MIA, "curl", x + .02f, y + .06f, 0, 1.57f, dt); break; case 1: put(cases[1], x, y, 0, 0, 0, 1); loot(4, x - .2f, y + .04f, 1.1f); loot(2, x + .28f, y + .04f, .95f); break; case 2: put(cases[1], x, y, 0, 0, 0, 1); loot(6, x - .25f, y + .04f, 1.1f); loot(9, x + .27f, y + .04f, 1.1f); break; case 3: put(cases[0], x, y, 0, 0, 0, 1); loot(30, x, y + .04f, 1.3f); break; case 4: put(cases[1], x, y, 0, 0, 0, 1); loot(5, x, y + .04f, 1.2f); loot(7, x + .38f, y + .04f, .9f); break; default: put(cases[1], x, y, 0, 0, 0, 1); loot(3, x - .25f, y + .04f, 1.1f); loot(8, x + .27f, y + .04f, 1); } }
    }

    static final String[] TEXT = {
        "I check bags at the airport.\nI see through everything.", "One night I looked into\nMr. Sterling's case.", "All of it stolen! I told the boss.\nHe threw me out.", "But I knew somebody.\nMia travels in a suitcase.\nI always let her through.", "Now we steal it all back\nand take it home.",
        "He owns half the town.\nHis toy shop comes first.", "His cinema. The guards look after\ntheir keys. One ate his.", "Nana's hip always beeps.\nNobody ever suspects her.\nShe's in!", "Leo once carried a piano\nonto a plane. He's in too!", "His hotel. Guests come and go.\nSo do trolleys.", "His theatre has a new guard.\nHe bites.", "His bank. Every wire leads\nsomewhere. We can see where.", "He is flying off tonight\nwith his last case.\nFrom my old airport.",
        "The teddy went home to Ben.\nBen is 43 now. He cried a bit.", "The telescope is back\non the school roof.", "The crown is back in the\npuppet theatre. It was theirs.", "The engine is back\nin the ice cream van.", "The music box plays\nfor its old owner again.", "The dog came with us.\nHe never liked it there.", "The cup is back with\nthe girls who won it.",
        "One last time through\nmy old scanner.", "The new one looked\nand saw everything.", "And pressed green.", "In his safe was a tin frog.\nHis own, and broken.\nMia mended the spring.", "We left it on his desk.\nNothing has gone missing since.", "Nobody looks at the one\nwho checks the bags.\nGood."};
    static final int INTRO = 0, BEFORE = 5, AFTER = 13, LAST = 20, ALL = 26;
    /** Which cards belong to a moment: before building h, or after it. */
    static int[] before(int h) { return h == 0 ? new int[]{0, 1, 2, 3, 4, 5} : new int[]{BEFORE + h}; }
    static int[] after(int h) { return h < 7 ? new int[]{AFTER + h} : new int[]{20, 21, 22, 23, 24, 25}; }

    /** One card of the story, age seconds old. The floor is at y = 0, the picture about 3.6 wide. */
    void card(Xray r, int n, float age, float dt) {
        this.r = r; t += dt; float in = V.step(0, .8f, age), slide = (1 - in) * .8f, half = 1.57f; int g = n - AFTER;
        switch (n) {
            case 0: belts(.55f, .4f); for (int i = 0; i < 3; i++) { float x = (t * .4f + i * 2.2f) % 6.6f - 3.0f; put(cases[i == 1 ? 1 : 0], x, .55f, 0, 0, 0, 1); loot(new int[]{9, 7, 3}[i], x, .6f, 1.2f); } put(arch, .55f, .55f, 0, 0, 0, 1); put(kit.chair, -1.25f, 0, .35f, half * .8f, 0, 1); person(0, "sit", -1.25f, 0, .35f, half * .85f, dt); break;
            case 1: belts(.55f, 0); put(cases[2], -.45f, .55f, 0, 0, 0, 1.15f); loot(1, -1.05f, .62f, 1.2f); loot(4, -.62f, .62f, 1.3f); loot(2, -.2f, .62f, 1.1f); loot(3, .20f, .62f, 1.15f); person(STERLING, "idle", 1.15f + slide, 0, .2f, -half * .8f, dt); break;
            case 2: person(BOSS, "point", -.8f, 0, 0, half * .8f, dt); person(0, "sulk", .75f + V.step(.5f, 3, age) * .5f, 0, .1f, half * .9f, dt); break;
            case 3: belts(.55f, .22f * (1 - V.step(1, 3, age))); { float x = -1.2f + V.step(0, 3.2f, age) * 1.3f; put(cases[2], x, .55f, 0, 0, 0, 1.1f); person(1, "curl", x, .62f, 0, half, dt); } put(arch, .25f, .55f, 0, 0, 0, 1.05f); person(0, "wave", 1.45f, 0, .3f, -half * .5f, dt); break;
            case 4: case 25: { if (n == 4) { put(cases[1], .95f, 0, 0, 0, 0, 1); loot(4, .75f, .05f, 1.1f); loot(3, 1.2f, .05f, 1); person(0, "point", -.75f, 0, 0, half * .7f, dt); person(1, "cheer", .1f, 0, .2f, .3f, dt); } else { belts(.55f, .4f); float x = (t * .4f) % 5 - 2.5f; put(cases[0], x, .55f, 0, 0, 0, 1); loot(4, x, .6f, 1.1f); put(arch, .6f, .55f, 0, 0, 0, 1); person(OTHER, "idle", -1.2f, 0, .35f, half * .8f, dt); } break; }
            case 5: loot(4, -1.0f, 0, 2.6f); loot(7, .1f, 0, 2.6f); loot(6, 1.1f, 0, 2.3f); break;
            case 6: { put(kit.chair, -.1f, 0, 0, half * .8f, 0, 1.35f); float keep = who[BOSS].size; Actor a = body(BOSS, "sit", -.1f, 0, 0, half * .8f, dt, 1.35f); a.solve(.016f); a.draw(r, 1); r.draw(kit.cap, a.off(a.on(People.HEAD, 1.08f), 0, .105f, 0), 1); float[] k = keyAt(a); r.draw(kit.key[1], k, 1); a.size = keep; break; }
            case 7: Thing d = gate(); put(d, .1f, 0, 0, 0, 0, 1.05f); person(3, "walk", -.7f + in * .3f, 0, 0, half, dt); break;
            case 8: person(2, "trudge", -.2f, 0, 0, half, dt); loot(22, .55f, .55f, 1.15f); break;
            case 9: put(kit.trolley, .55f, 0, 0, 0, 0, 1); person(1, "curl", .55f, .27f, 0, half, dt); for (int i = 0; i < 4; i++) put(kit.wheel, .55f + (i % 2 == 0 ? -.34f : .34f), .08f, i < 2 ? -.22f : .22f, 0, -t * 6, 1); { float keep = who[BOSS].size; Actor a = body(BOSS, "walk", -.5f, 0, 0, half, dt); a.reachOwn(0, 1, .19f, 1.05f, .44f); a.reachOwn(1, 1, -.19f, 1.05f, .44f); show(a, BOSS, keep); } break;
            case 10: dog(-.1f, true); break; case 18: dog(-.7f, false); person(1, "cheer", .7f, 0, .1f, -half * .6f, dt); break;
            case 11: for (int i = 0; i < 3; i++) put(kit.shutter, -1 + i * .9f, 0, 0, 0, 0, 1); { Thing l = lever(); put(l, 1.35f, 0, 0, 0, 0, 1.2f); put(kit.handle, 1.35f, .62f, .02f, 0, .7f * V.sin(t * 2), 1.2f); } put(wire(), 0, 0, 0, 0, 0, 1); break;
            case 12: belts(.55f, 0); put(cases[1], -.75f, .55f, 0, 0, 0, 1.1f); loot(31, -.75f, .62f, 1.6f); person(STERLING, "walk", .65f, 0, .2f, half, dt); break;
            case 13: person(OTHER, "cheer", -.55f, 0, 0, .5f, dt); loot(4, .7f, 0, 2.5f); break; case 14: person(KID, "point", -.6f, 0, 0, half * .6f, dt); person(1, "idle", -1.25f, 0, .1f, half * .5f, dt); loot(5, .7f, 0, 2.4f); break; case 15: for (int i = 0; i < 3; i++) person(i == 0 ? KID : i == 1 ? 1 : 3, i == 0 ? "dance" : i == 1 ? "cheer" : "laugh", -1.1f + i * .8f, 0, 0, .4f, dt); loot(1, 1.25f, .0f, 1.9f); break;
            case 16: loot(23, .5f, .2f, 2.0f); person(2, "laugh", -.95f, 0, .1f, half * .5f, dt); break; case 17: loot(6, .75f, 0, 2.6f); person(3, "dance", -.6f, 0, 0, .5f, dt); break; case 19: for (int i = 0; i < 3; i++) person(i == 0 ? KID : i == 1 ? OTHER : 1, i == 1 ? "jump" : i == 0 ? "cheer" : "dance2", -1.1f + i * .75f, 0, 0, .3f - i * .2f, dt); loot(3, 1.2f, 0, 2.1f); break;
            case 20: case 21: case 22: { belts(.2f, n == 20 ? .3f : 0); float x = n == 20 ? -1.4f + V.step(0, 4, age) * 1.2f : -.2f; put(cases[2], x, .2f, 0, 0, 0, 1.35f); person(1, "curl", x - .55f, .3f, .1f, half, dt); person(0, "curl", x + .02f, .3f, 0, half, dt); person(3, "curl", x + .5f, .3f, -.1f, -half, dt); put(arch, -.15f, .2f, 0, 0, 0, 1.5f); person(OTHER, n == 22 ? "wave" : "idle", 1.45f, 0, .3f, n == 20 ? .2f : -half * .6f, dt); if (n == 22) { Thing l = green(); put(l, -.15f, 2.55f, 0, 0, 0, .7f + .3f * V.clamp(age * 3 - 1, 0, 1)); } break; }
            case 23: loot(31, .45f, 0, 4.2f); person(1, "scoop", -.85f, 0, .1f, half * .8f, dt); break;
            case 24: put(desk, .25f, 0, 0, 0, 0, 1); put(lamp, .65f, .77f, 0, 0, 0, 1); loot(31, .1f, .78f + Math.max(0, .10f * V.sin(t * 5)), 1.1f); person(STERLING, "idle", -.9f, 0, .1f, half * .7f, dt); break;
            default:
        }
    }
    private Thing gate, lever, wire, green; private Thing gate() { if (gate == null) { Thing q = gate = new Thing(); q.of(Thing.PLASTIC, .75f).box(-.42f, 1.02f, 0, .16f, 2.04f, .3f, .016f).box(.42f, 1.02f, 0, .16f, 2.04f, .3f, .016f).box(0, 2.10f, 0, 1.0f, .16f, .3f, .016f); q.of(Thing.METAL, 3.4f); for (int s = -1; s < 2; s += 2) { float[] z = new float[27]; for (int i = 0; i < 9; i++) { z[i * 3] = s * .42f + (i % 2 == 0 ? -.05f : .05f); z[i * 3 + 1] = .14f + i * .22f; } q.rod(.008f, z); } } return gate; }
    private Thing lever() { if (lever == null) Things.lever(lever = new Thing()); return lever; }
    private Thing wire() { if (wire == null) (wire = new Thing()).of(Thing.DENSE, 1.6f).rod(.009f, 1.4f, .7f, 0, 1.4f, 2.5f, 0, -1, 2.5f, 0, -1, 2.2f, 0); return wire; }
    private Thing green() { if (green == null) (green = new Thing()).of(Thing.PLASTIC, 2).ball(0, 0, 0, .16f, .16f, .16f, 0); return green; }
    private Scene kennel; private void dog(float x, boolean mad) { if (kennel == null) { kennel = new Scene(Job.read("|. . . |", "crew 1 0 0", "dog 0,1,1,0"), kit); } kennel.cast.hound(r, x, 0, .1f, mad ? 1 : 1, mad, !mad, t, 1.5f); }
    void clear() { for (Actor a : who) a.start(""); }
}
