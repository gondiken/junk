package nose.game;

import nose.audio.Sound;
import nose.gfx.*;
import nose.sim.*;
import java.util.ArrayList;
import java.util.List;

/** A duel as it is seen and heard: two faces that feel what happens to them, food in the air, splashes, and the few signs around them. */
public final class Show implements Duel.Ear {
    public Duel duel; public Face you, foe; public Rival rival; private final Stage st; private final Sound sound; private final Platform phone; public boolean shakes = true;
    /** Seconds since the last cheek was cleared; the pace of time; how bright a flash is. */
    /** Where it takes place: 1 to 4 on the road, 0 anywhere. */ public int place;
    public float overFor, pace = 1, pale; private float slowFor, slowTo = 1, shake, clock; public boolean words = true, lesson;

    // what flies about and what sticks
    private static final class Bit { float x, y, z, vx, vy, vz, size, life, turn, spin; int c; String shape; }
    private static final class Spot { int side, slot; float x, y, size, age, turn, run; int c; String shape; }
    private static final class Word { String t; float x, y, age; int c; }
    private final List<Bit> bits = new ArrayList<Bit>(); private final List<Spot> spots = new ArrayList<Spot>(); private final List<Word> said = new ArrayList<Word>(); private int seed;
    // how the two feel: seconds left of a feeling, and the springs of their heads
    private static final class Mood { float shock, laugh, chew, wince, gulp, spitting, no, glad, winceAt; float ry, rp, rr, vy, vp, vr, blink = 2; int part = -1; }
    private final Mood[] mood = {new Mood(), new Mood()}; private float bounce;

    public Show(Stage st, Sound sound, Platform phone) { this.st = st; this.sound = sound; this.phone = phone; }

    public void begin(Rival r, String head, int[] wears) {
        rival = r; if (r.trick == Duel.MIRROR) { r.wears = wears.clone(); r.head = head; } duel = new Duel(r, head, wears, 3); duel.ear = this; you = new Face(st, head); foe = new Face(st, r.head); you.head.neck = null; you.trim = .66f;
        bits.clear(); spots.clear(); said.clear(); mood[0] = new Mood(); mood[1] = new Mood(); overFor = 0; pace = 1; slowFor = 0; shake = 0; clock = 0; paint(st, r); st.mid[3] = place; st.ready("head-" + head); st.ready("head-" + r.head); dress(); feel(0);
        for (int i = 0; i < 40; i++) { you.step(1 / 60f); foe.step(1 / 60f); }
    }
    /** Puts the rival's colours on the wall. */
    public static void paint(Stage s, Rival r) { for (int i = 0; i < 3; i++) { s.dark[i] = r.wall[i]; s.mid[i] = r.wall[3 + i]; s.bright[i] = r.wall[6 + i]; } s.pattern = r.pattern; s.mid[3] = 0; }
    private void dress() { for (int k = 0; k < 2; k++) { Side s = k == 0 ? duel.you : duel.foe; Face f = k == 0 ? you : foe; for (int i = 0; i < 7; i++) { f.worn[i] = s.worn[i] == null ? null : s.worn[i].kind.shape; f.loose[i] = s.worn[i] == null ? 0 : s.worn[i].loose(); } } }

    // ---- colours of food ------------------------------------------------------------------------------------------------
    static final int[] JUICE = {0xe8c070, 0xe02010, 0xa06a30, 0xe01808, 0x7a1a50, 0x6ab020, 0x6a2070, 0xfff0c8, 0xf4ead8, 0xf8d030, 0xe83040, 0xf8b018};
    private static final int[] PART_JUICE = {0x70b030, 0xf4ead8, 0xe8c050, 0xf08050, 0xf4e8c0};
    private float r() { return V.hash(++seed * 1.618); }

    // ---- what the rules tell ------------------------------------------------------------------------------------------------
    private void spray(float x, float y, float z, int c, int n, float speed, float size, String shape) { for (int i = 0; i < n && bits.size() < 170; i++) { Bit b = new Bit(); float a = r() * 6.283f, q = (float) Math.sqrt(r()); b.x = x; b.y = y; b.z = z - .05f; b.vx = V.cos(a) * q * speed; b.vy = V.sin(a) * q * speed + speed * .45f; b.vz = -speed * (.2f + .7f * r()); b.size = size * (.45f + r()); b.life = .9f + .5f * r(); b.turn = r() * 6; b.spin = (r() - .5f) * 14; b.c = c; b.shape = shape; bits.add(b); } }
    private void stick(int side, int slot, float x, float y, int c, float size) {
        Face f = side == 0 ? you : foe; Spot s = new Spot(); s.side = side; s.slot = slot; s.x = (x - f.x) / f.size; s.y = (y - f.y) / f.size; s.size = size; s.c = c; s.turn = r() * 6; s.shape = "splat" + (int) (r() * 2.99f); int n = 0; for (Spot o : spots) if (o.side == side) n++; if (n >= 7) for (int i = 0; i < spots.size(); i++) if (spots.get(i).side == side) { spots.remove(i); break; } spots.add(s);
    }
    private void slow(float to, float seconds) { slowTo = to; slowFor = seconds; }
    public void say(String t, float x, float y, int c) { if (!words) return; for (int k = said.size() - 1; k >= 0; k--) { Word o = said.get(k); if (o.age < .9f && Math.abs(o.y - y) < .4f && Math.abs(o.x - x) < 1.6f) { if (o.t.equals(t)) said.remove(k); else y = o.y + .42f; } } Word w = new Word(); w.t = t; w.x = x; w.y = y; w.c = c; said.add(w); if (said.size() > 4) said.remove(0); }
    private static final String[] WHY = {"Too late!", "Too early!", "Cheeks full!", "Too hot!", "Didn't tap!", "Crying!", "Mid-spit!"};

    public void on(int what, int side, int i, float x, float y, float z) {
        Face f = side == 0 ? you : foe; Mood m = mood[side], o = mood[1 - side]; float pan = V.clamp(x * .4f, -.6f, .6f), voice = voice(side); boolean mine = side == 0;
        switch (what) {
            case Duel.SPIT: m.spitting = .16f; m.vp += mine ? 3 : 5; f.jolt(-1.6f); sound.play(i == Food.PIP || i == Food.SEED || i == Food.PEA ? "spit" : "spitbig", mine ? .55f : .5f, pan, vary() * (i == Food.COCO ? .7f : 1), 0); break;
            case Duel.HIT: hit(side, i, x, y, z); break;
            case Duel.OFF: {
                f.worn[i] = null; f.loose[i] = 0; m.shock = 1.1f; m.part = i; o.laugh = .9f; o.glad = 1; int c = PART_JUICE[Part.group(i)]; spray(x, y, z, c, 12, 3.2f, .085f, "drop"); spray(x, y, z, 0xffffff, 6, 2.6f, .10f, "bit"); stick(side, -1, x, y, c, .16f); shake = Math.max(shake, .16f); slow(.28f, mine ? .30f : .38f); pale = .25f;
                sound.play(mine ? "offmine" : "off", .85f, pan, 1, 0); sound.play(mine ? "gasp" : "scream", .45f, pan, voice, .05f); phone(1); for (int k = 0; k < spots.size(); k++) if (spots.get(k).side == side && spots.get(k).slot == i) spots.remove(k--);
                if (mine && !lesson) say(WHY[duel.lastWhy], you.x, you.y + 1.0f, 0xffe9b0); break; }
            case Duel.CAUGHT: m.chew = .45f; m.gulp = 1; f.jolt(2.4f); spray(x, y, z, JUICE[i], 5, 1.5f, .05f, "drop"); sound.play("chomp", mine ? .8f : .6f, pan, vary() * (mine ? 1.1f : .9f), 0); sound.play("gulp", .45f, pan, vary(), .14f); if (mine) phone(.4f); break;
            case Duel.WORN: m.glad = 1.6f; m.laugh = 1.3f; m.chew = 0; f.jolt(3); dress(); f.push(i, 0, 0, -9, 6); ring(x, y, z); sound.play("wear", .85f, pan, 1, 0); if (mine) { say("Got your " + THING[Part.group(i)] + "!", you.x + .2f, you.y + 1.05f, 0xfff27a); phone(.7f); } sound.play("laugh", .40f, pan, voice, .12f); break;
            case Duel.CLACK: f.jolt(1.6f); m.chew = .12f; sound.play("clack", .45f, pan, vary(), 0); break;
            case Duel.FULL: m.no = .5f; f.jolt(1); sound.play("full", .5f, pan, voice, 0); break;
            case Duel.CLASH: spray(x, y, z, JUICE[i], 12, 3f, .07f, "drop"); spray(x, y, z, JUICE[i], 4, 2.4f, .09f, "bit"); sound.play("clash", .65f, pan, vary(), 0); phone(.4f); break;
            case Duel.MISS: sound.play("miss", .3f, pan, vary(), 0); break;
            case Duel.SKIN: stick(side, -1, x, y, JUICE[i], .13f); spray(x, y, z, JUICE[i], 5, 1.6f, .045f, "drop"); nudge(side, x, y, .5f); sound.play("soft", .4f, pan, vary(), 0); break;
            case Duel.LOAD: sound.play("load", .6f, pan, 1, 0); break;
            case Duel.SPILL: spray(f.x, f.y + f.head.mouthY * f.size, f.z - 1.3f * f.size, 0xe04020, 12, 2.6f, .08f, "drop"); m.shock = Math.max(m.shock, .6f); sound.play("spill", .65f, pan, voice, 0); break;
            case Duel.BURN: m.shock = .9f; sound.play("burn", .7f, pan, 1, 0); sound.play("scream", .4f, pan, voice, .1f); if (mine) phone(.8f); for (int k = 0; k < 12; k++) spray(f.x, f.y + f.head.mouthY * f.size, f.z - 1.3f * f.size, k % 2 == 0 ? 0xff7a10 : 0xffd020, 1, 2.4f, .09f, "drop"); break;
            case Duel.CRY: sound.play("squeak", .4f, pan, voice * .8f, 0); break;
            case Duel.SNEEZE: m.vp -= 6; sound.play("sneeze", .75f, pan, voice, 0); break;
            case Duel.POP: for (int k = 0; k < 18; k++) spray(x, y, z, 0xffffff, 1, 4.2f, .085f, "popcorn" + k % 3); sound.play("popcorn", .8f, pan, 1, 0); break;
            case Duel.MUSH: spray(x, y, z, PART_JUICE[Part.KINDS[i].group], 22, 3.6f, .10f, "drop"); sound.play("mush", .8f, pan, 1, 0); break;
            case Duel.BACK: spray(x, y, z, 0xfff27a, 12, 2.6f, .06f, "drop"); say("Back to you!", x, y, 0xfff27a); sound.play("bat", .7f, pan, 1.1f, 0); phone(.5f); break;
            case Duel.SOFT: spray(x, y, z, 0x3a8a30, 9, 2f, .08f, "bit"); f.push(0, 2, 3, 0, 4); sound.play("soft", .6f, pan, vary(), 0); break;
            case Duel.MEND: { f.push(i, 0, 2, 0, 3); sound.play("heal", .3f, pan, 1, 0); f.place(i, w); M.at(f.base, w[0], w[1], w[2] - .3f, q); spray(q[0], q[1], q[2], 0xa8f040, 6, 1.4f, .05f, "drop"); say("+1", q[0], q[1] + .1f, 0xb8f850); break; }
            case Duel.HASTE: say("Losing patience!", foe.x, foe.y + .9f, 0xff9a50); m.shock = 0; foe.jolt(2); sound.play("burp", .5f, pan, voice * .7f, 0); break;
            case Duel.TICKLE: say("Ah… ah…", you.x + .1f, you.y + .9f, 0xfffaf0); say("Ah… ah…", foe.x, foe.y + .9f, 0xfffaf0); sound.play("gasp", .5f, 0, .8f, 0); break;
            case Duel.CHOKE: spray(x, y, z, JUICE[i], 6, 2, .06f, "drop"); sound.play("cough", .6f, pan, voice, 0); break;
            case Duel.POSE: sound.play(rival.trick == Duel.SINGER ? "yawn" : rival.trick == Duel.VAIN ? "kiss" : "laugh", .4f, pan, voice, 0); break;
            case Duel.DROPPED: { Shot s = null; for (Shot h : duel.air) if (h.part != null && h.x == x) s = h; spray(x, y, z, 0xe8d0a0, 8, 2, .07f, "drop"); sound.play("soft", .5f, pan, .8f, 0); break; }
            case Duel.RAGE: sound.play("burp", .45f, pan, voice * .8f, 0); break;
            case Duel.LAYER: for (int k = 0; k < 7; k++) spray(foe.x + (r() - .5f) * 1.6f, foe.y + (r() - .3f) * 1.4f, foe.z - 1.1f, k % 2 == 0 ? 0xc04a80 : 0xe8b8c8, 2, 2.4f, .22f, "bit"); foe.jolt(2); say("An onion skin!", foe.x, foe.y + .6f, 0xffd0e8); sound.play("layer", .7f, pan, 1, 0); break;
            case Duel.BAT: f.push(i, 0, 0, -8, 12); sound.play("bat", .7f, pan, 1, 0); break;
            case Duel.DUCK: sound.play("squeak", .4f, pan, 1.3f, 0); say("Slipped!", foe.x, foe.y + 1.2f, 0xfff0a0); break;
            case Duel.SHUT: spray(x, y, z, 0x6a8a30, 6, 2, .07f, "bit"); sound.play("shut", .6f, pan, vary(), 0); break;
            case Duel.HARD: sound.play("clack", .6f, pan, .7f, 0); m.shock = .4f; break;
            case Duel.OVER: slow(.16f, .9f); pale = .5f; shake = .3f; sound.play(mine ? "cheer" : "boo", .7f, 0, 1, .35f); phone(1); break;
            default:
        }
        if (also != null) also.on(what, side, i, x, y, z);
    }
    static final String[] THING = {"hair", "eye", "nose", "cheek", "teeth"};
    private float vary() { return .92f + .16f * r(); }
    /** Everybody speaks at a height of their own. */
    private float voice(int side) { String n = (side == 0 ? you : foe).head.name; return side == 0 ? 1.45f : .72f + .6f * V.hash(n.hashCode() % 97); }
    private void phone(float k) { if (shakes) phone.tick(k); }
    private void ring(float x, float y, float z) { for (int k = 0; k < 14; k++) { Bit b = new Bit(); float a = k / 14f * 6.283f; b.x = x; b.y = y; b.z = z - .3f; b.vx = V.cos(a) * 2.6f; b.vy = V.sin(a) * 2.6f + .8f; b.size = .055f; b.life = .8f; b.c = k % 2 == 0 ? 0xffe040 : 0xffffff; b.shape = "drop"; bits.add(b); } }
    private void nudge(int side, float x, float y, float k) { Mood m = mood[side]; Face f = side == 0 ? you : foe; float a = (x - f.x) / f.size, b = (y - f.y) / f.size; m.vy -= a * 5 * k; m.vp += (.2f - b) * 4 * k - 2 * k; m.vr -= a * 3 * k; }
    private void hit(int side, int slot, float x, float y, float z) {
        Face f = side == 0 ? you : foe; Side s = side == 0 ? duel.you : duel.foe; Mood m = mood[side]; Shot h = null; for (Shot q : duel.air) if (q.gone && q.part == null && q.x == x && q.y == y) h = q; int food = h == null ? Food.PIP : h.food, hurt = h == null ? 1 : h.hurt; boolean twice = duel.tight(s); float k = Math.min(1.6f, .45f + hurt * .3f + (twice ? .35f : 0));
        int c = JUICE[food]; spray(x, y, z, c, 4 + (int) (6 * k), 1.6f + 1.6f * k, .05f + .02f * k, "drop"); if (food != Food.PIP && food != Food.SEED) stick(side, slot, x, y, c, Food.SIZE[food] * (side == 0 ? .8f : 1.05f)); nudge(side, x, y, k); f.push(slot, (r() - .5f) * 6 * k, (r() - .3f) * 5 * k, 7 * k, (r() - .5f) * 26 * k); m.wince = .28f; m.winceAt = slot; shake = Math.max(shake, .035f * k); if (s.worn[slot] != null) f.loose[slot] = s.worn[slot].loose();
        String q = food == Food.NUT || food == Food.COCO || food == Food.EGG ? "knock" : hurt <= 1 ? "tick" : "splat" + (seed % 3); sound.play(q, V.clamp(.35f + .25f * k, .3f, .9f), V.clamp(x * .4f, -.6f, .6f), vary() * (hurt > 3 ? .85f : 1), 0); if (twice && hurt > 1) sound.play("crunch", .5f, 0, vary(), 0); if (side == 0) phone(.6f); else if (twice) phone(.35f);
        if (side == 1 && twice) say("×2", x, y + .25f, 0xfff27a);
    }

    // ---- time ----------------------------------------------------------------------------------------------------------------
    private float rest; /** Told about everything that happens, after it was shown. */ public Duel.Ear also;
    public void step(float dt) {
        if (slowFor > 0) { slowFor -= dt; pace += (slowTo - pace) * Math.min(1, dt * 30); } else pace += (1 - pace) * Math.min(1, dt * 7); float d = dt * pace * hold; clock += dt; rest += d; while (rest >= Duel.STEP) { rest -= Duel.STEP; duel.step(); }
        if (duel.over >= 0) overFor += dt; shake *= (float) Math.exp(-dt * 9); pale *= (float) Math.exp(-dt * 8); float s = shakes ? shake : 0; st.shakeX = s * V.sin(clock * 71); st.shakeY = s * V.sin(clock * 83 + 1);
        if (d > 0) { swing += ((duel.foe.x() - before) / d - swing) * Math.min(1, d * 20); before = duel.foe.x(); }
        air(d); dress(); feel(d); you.step(Math.max(d, .001f)); foe.step(Math.max(d, .001f));
        for (int i = bits.size() - 1; i >= 0; i--) { Bit b = bits.get(i); b.life -= d; if (b.life <= 0 || b.y < -4.6f) { bits.remove(i); continue; } b.vy -= 8.5f * d; b.x += b.vx * d; b.y += b.vy * d; b.z += b.vz * d; b.turn += b.spin * d; if (b.z < -6) b.vz = 0; }
        for (int i = spots.size() - 1; i >= 0; i--) { Spot q = spots.get(i); q.age += d; if (q.age > .3f) q.run += d * .05f * q.size * 4; if (q.age > 7) spots.remove(i); }
        for (int i = said.size() - 1; i >= 0; i--) { said.get(i).age += dt; if (said.get(i).age > 1.25f) said.remove(i); }
    }
    private float blow;
    /** What hangs in the air: leaves in the wind, pepper before a sneeze, fire behind hot food. */
    private void air(float d) {
        blow += d; if (blow < .045f) return; blow = 0; float g = duel.gust();
        if (Math.abs(g) > .2f && r() < .75f) { Bit b = new Bit(); b.x = g > 0 ? -2.7f : 2.7f; b.y = -2.6f + 5.6f * r(); b.z = -2.2f + 1.6f * r(); b.vx = g * (5.5f + 2 * r()); b.vy = 2.2f + r(); b.size = .13f + .07f * r(); b.life = 1.1f; b.turn = r() * 6; b.spin = 5; b.c = r() < .5f ? 0x9ad62a : 0xffc81e; b.shape = "bit"; bits.add(b); }
        if (duel.pepper() < 2.2f) for (int k = 0; k < 3; k++) { Bit b = new Bit(); b.x = -2.2f + 4.4f * r(); b.y = 3.6f; b.z = -2.4f + 1.5f * r(); b.vy = -1.5f - r(); b.vx = r() - .5f; b.size = .035f + .02f * r(); b.life = 1.4f; b.c = 0x2a1a14; b.shape = "drop"; bits.add(b); }
        for (Shot h : duel.air) if (h.hot && !h.gone && h.food == Food.CHILI) { Bit b = new Bit(); b.x = h.x; b.y = h.y; b.z = h.z + .1f; b.vx = (r() - .5f) * .8f; b.vy = 1.2f + r(); b.size = .11f; b.life = .32f; b.c = r() < .5f ? 0xffe040 : 0xff9010; b.shape = "drop"; bits.add(b); }
    }
    /** The coach may hold time back. */
    public float hold = 1;

    private void feel(float d) {
        Side a = duel.you, b = duel.foe; you.x = a.x(); you.y = a.y() + .03f * V.sin(clock * 2.3f); you.z = a.z; you.size = a.size; foe.x = b.x(); foe.y = b.y(); foe.z = b.z; foe.size = b.size;
        for (int k = 0; k < 2; k++) { Mood m = mood[k]; m.shock -= d; m.laugh -= d; m.chew -= d; m.wince -= d; m.spitting -= d; m.no -= d; m.glad -= d; m.vy += (-m.ry * 130 - m.vy * 11) * d; m.vp += (-m.rp * 130 - m.vp * 11) * d; m.vr += (-m.rr * 110 - m.vr * 9) * d; m.ry += m.vy * d; m.rp += m.vp * d; m.rr += m.vr * d; m.blink -= d; if (m.blink < 0) { m.blink = 1.6f + 2.6f * r(); (k == 0 ? you : foe).blink = .11f; } }
        yours(d); theirs(d);
    }
    private float full(Side s) { return Math.min(1.15f, s.store.size() / (float) Math.max(1, s.room())); }
    private void look(Face f, float x, float y, float z) { float dx = x - f.x, dy = y - (f.y + f.head.eyeY * f.size), dz = Math.max(1.2f, Math.abs(z - f.z)) * 1.1f; f.gazeX = V.clamp(dx / dz, -.75f, .75f); f.gazeY = V.clamp(dy / dz, -.7f, .7f); }

    private void yours(float d) {
        Side s = duel.you; Mood m = mood[0]; Face f = you; float open = 0, pucker = 0, smile = .35f, lid = .92f, brow = .1f, slant = 0, stare = 1, bulge = full(s), yaw = .12f, pitch = -.10f, roll = -.03f; Shot c = duel.coming(1.1f);
        if (c != null) { look(f, c.x, c.y, c.z); boolean bad = c.part == null && (c.hot && !strong() || s.full()); if (bad) { pucker = V.step(.6f, .25f, c.left()) * .75f; brow = .5f; slant = -.4f; stare = .75f; yaw += .16f * V.sin(clock * 26) * V.step(.8f, .4f, c.left()); } else { open = V.step(.62f, .16f, c.left()); smile = 0; brow = .3f; } } else { f.gazeX = .28f; f.gazeY = .42f; }
        if (m.chew > 0) { open = m.chew > .34f ? 0 : .22f * Math.abs(V.sin(m.chew * 24)); smile = .5f; }
        if (m.spitting > 0 || s.pursed > 0) { open = 0; pucker = 1; lid = .7f; slant = .5f; }
        if (m.wince > 0) { lid = .12f; slant = .5f; smile = -.5f; if (open < .3f) open = .3f; }
        if (m.shock > 0) { open = Math.max(open, .75f); stare = 1.2f; brow = .9f; slant = -.5f; lid = 1.15f; smile = -.6f; }
        if (m.glad > 0) { smile = 1; brow = .5f; if (c == null) { open = .35f + .2f * V.sin(clock * 22); pitch = -.05f; } }
        if (s.cry > 0) { lid = .45f; slant = -.8f; smile = -.8f; tears(f, d); } if (s.burn > 0) { open = 1; f.tongue = 1; lid = 1.2f; brow = 1; yaw += .1f * V.sin(clock * 40); } else f.tongue = 0; if (s.sneeze > 0) { lid = 0; open = .8f; pitch = -.4f + .9f * V.step(.6f, .3f, s.sneeze); }
        float tickle = duel.pepper(); if (tickle < 1.6f && duel.over < 0) { open = Math.max(open, .3f + .3f * V.sin(clock * 9)); pitch -= .18f * (1.6f - tickle); lid = .4f; }
        if (duel.over == 0) { open = .55f + .3f * V.sin(clock * 13); smile = 1; roll = .16f * V.sin(clock * 6); yaw = .1f; lid = .8f; f.y += .12f * Math.abs(V.sin(clock * 7)); f.gazeX = f.gazeY = 0; bulge = 0; } else if (duel.over == 1) { open = .12f; smile = -1; pitch = .22f; brow = .3f; slant = -1; lid = .5f; f.gazeY = -.3f; bulge = 0; }
        set(f, open, pucker, smile, lid, brow, slant, stare, bulge, yaw + m.ry, pitch + m.rp, roll + m.rr);
    }
    private boolean strong() { Part t = duel.you.worn[Part.TEETH]; return t != null && t.kind.id == Part.WALNUT; }

    private void theirs(float d) {
        Side s = duel.foe; Mood m = mood[1]; Face f = foe; float open = 0, pucker = 0, smile = .45f, lid = .9f, brow = 0, slant = .15f, stare = 1, bulge = full(s) * .9f, yaw = -.05f, pitch = .06f, roll = .05f * V.sin(clock * 1.3f); int lead = s.count() - duel.you.count(); smile = V.clamp(.4f + .16f * lead, -.5f, .9f); slant = V.clamp(.1f - .12f * lead, -.2f, .7f); Shot c = null; for (Shot h : duel.air) if (h.from == 0 && h.part == null && (c == null || h.left() < c.left())) c = h;
        if (duel.target >= 0) look(f, duel.you.x() + duel.you.slotX(duel.target) * .66f, duel.you.y() + duel.you.slotY(duel.target) * .66f, -4); else if (c != null) { look(f, c.x, c.y, c.z); if (!duel.busy()) open = V.step(.35f, .1f, c.left()) * .8f; } else look(f, duel.you.x(), duel.you.y(), -4);
        switch (duel.state) {
            case Duel.WINDING: open = V.step(.75f, .25f, duel.left) * (.75f + .25f * V.sin(clock * 9)); brow = .5f; pitch = -.16f * V.step(.6f, .1f, duel.left); smile = .1f; break;
            case Duel.LOADING: bulge = 1.25f * V.step(rival.load, rival.load * .45f, duel.left) + .06f * V.sin(clock * 30); pucker = .55f; lid = .72f; slant = .8f; brow = .2f; pitch = -.10f; stare = .85f; break;
            case Duel.VOLLEY: bulge = .8f; pucker = .5f; open = .5f; lid = .75f; slant = .9f; if (rival.trick == Duel.SINGER) { open = 1.1f; pucker = 0; bulge = .4f; lid = .3f; brow = 1; slant = -.6f; pitch = -.2f; } break;
            case Duel.POSING: lid = .32f; smile = 1; brow = .7f; slant = -.2f; pitch = -.18f; yaw = .30f * V.sin(clock * 2.2f); roll = .14f * V.sin(clock * 2.2f); if (rival.trick == Duel.SINGER) open = 1; break; default:
        }
        if (m.chew > 0) { open = m.chew > .34f ? 0 : .2f * Math.abs(V.sin(m.chew * 24)); smile = .6f; } if (m.spitting > 0) { pucker = .85f; open = .25f; pitch += .14f; lid = .6f; }
        if (duel.haste() > 0) { slant = Math.max(slant, .5f + .5f * duel.haste()); roll += .012f * duel.haste() * V.sin(clock * 39); } if (duel.rage > 0) { slant = 1; stare = .8f; roll += .02f * V.sin(clock * 47); } if (duel.shut) { lid = 0; smile = -.3f; pucker = .5f; bulge = 0; }
        if (m.wince > 0) { if (m.winceAt == 1) f.lidL = 0; lid = .15f; slant = .4f; smile = -.6f; } if (m.laugh > 0 && duel.state == Duel.REST) { open = .5f + .35f * V.sin(clock * 20); smile = 1; pitch = -.16f; lid = .4f; brow = .6f; slant = -.2f; }
        if (m.shock > 0) { open = .95f; stare = 1.25f; brow = 1; slant = -.6f; lid = 1.2f; smile = -.7f; if (m.part >= 0 && m.part < 6) { f.gazeX = V.clamp(s.slotX(m.part) * .7f, -.6f, .6f); f.gazeY = V.clamp(s.slotY(m.part) * .4f - .1f, -.5f, .5f); } } if (s.stun > 0 && m.shock <= 0) { open = .4f; f.gazeX = .3f * V.sin(clock * 11); f.gazeY = .3f * V.cos(clock * 11); lid = .7f; }
        if (s.cry > 0) { lid = .4f; slant = -.9f; smile = -.9f; tears(f, d); } if (s.burn > 0) { open = 1; f.tongue = 1; lid = 1.2f; } else f.tongue = duel.state == Duel.POSING && rival.trick == 0 ? .6f : 0; if (s.sneeze > 0) { lid = 0; open = .9f; pitch = -.5f + 1.0f * V.step(.7f, .4f, s.sneeze); }
        if (duel.asleep) { lid = 0; open = .22f + .16f * V.sin(clock * 2); pitch = .16f; roll = .10f; smile = 0; bulge = 0; brow = .3f; slant = -.2f; if (m.wince > 0) { lid = .5f; open = .4f; } if (m.shock > 0) { lid = 1.2f; open = .9f; } }
        if (duel.lastTeeth() && duel.over < 0) { open = Math.max(open, .42f); pucker = 0; bulge = Math.min(bulge, .5f); smile = .5f; } float tickle = duel.pepper(); if (tickle < 1.6f) { open = .5f + .3f * V.sin(clock * 9); pitch -= .22f * (1.6f - tickle); lid = .4f; } if (duel.rival.twist == Duel.SWING) roll -= .30f * duel.foe.dx;
        if (duel.over == 1) { open = .5f + .35f * V.sin(clock * 15); smile = 1; pitch = -.1f; lid = .6f; roll = .12f * V.sin(clock * 5); bulge = 0; pucker = 0; } else if (duel.over == 0) { m.shock = 0; open = .30f + .12f * V.sin(clock * 9); smile = -1; slant = -1; brow = .8f; pitch = .20f; yaw = .08f * V.sin(clock * 9); lid = .5f; bulge = 0; pucker = 0; }
        set(f, open, pucker, smile, lid, brow, slant, stare, bulge, yaw + m.ry, pitch + m.rp, roll + m.rr);
    }
    private static void set(Face f, float open, float pucker, float smile, float lid, float brow, float slant, float stare, float bulge, float yaw, float pitch, float roll) { f.open = open; f.pucker = pucker; f.smile = smile; f.lidL = f.lidR = lid; f.browL = brow; f.browR = brow * .8f; f.slantL = f.slantR = slant; f.stare = stare; f.bulgeL = f.bulgeR = bulge; f.yaw = yaw; f.pitch = pitch; f.roll = roll; }
    private float drip; private final float[] w = new float[3], q = new float[3];
    private void tears(Face f, float d) { drip += d; if (drip < .035f) return; drip = 0; for (int i = 1; i < 3; i++) { f.place(i, w); M.at(f.base, w[0], w[1] - .1f, w[2] - .3f, q); Bit b = new Bit(); b.x = q[0]; b.y = q[1]; b.z = q[2]; b.vx = (i == 1 ? -1.6f : 1.6f) * (.7f + r() * .5f); b.vy = 1.6f + r(); b.vz = -.6f; b.size = .05f * f.size + .01f; b.life = .8f; b.c = 0x9adcff; b.shape = "drop"; bits.add(b); } }

    // ---- drawing -----------------------------------------------------------------------------------------------------------------
    static void tint(Stage.Item i, int c) { float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f; i.r = r * r * 1.2f; i.g = g * g * 1.2f; i.b = b * b * 1.2f; }
    /** A part by itself. */
    public static void part(Stage st, Part.Kind k, float[] m, float size, float clock) {
        M.size(m, size); if (k.group == 1) { M.size(m, .42f); Face.eyeball(st, k.shape, m, .3f * V.sin(clock * 9), .3f * V.cos(clock * 7), 1); return; }
        if (k.group == 4) { String t = k.shape.replace("teeth-", "tooth-"); for (int row = 0; row < 2; row++) for (int i = 0; i < 6; i++) { float a = (i - 2.5f) / 2.5f; float[] n = m.clone(); M.move(n, a * .46f, (row == 0 ? .13f : -.13f) - .14f * a * a * (row == 0 ? 1 : -1), -.12f + .22f * a * a); M.size(n, 1.15f, row == 0 ? -1.15f : 1.15f, 1.15f); st.add(t, n); } return; }
        if (k.group == 0) { float q = 0, lo = 9, hi = -9; float[] v = st.corners(k.shape); for (int i = 0; i < v.length; i += 13) { q = Math.max(q, Math.abs(v[i])); lo = Math.min(lo, v[i + 1]); hi = Math.max(hi, v[i + 1]); } M.size(m, .66f / Math.max(q, (hi - lo) / 2)); M.move(m, 0, -(lo + hi) / 2, 0); } st.add(k.shape, m);
    }
    public static void food(Stage st, int f, float[] m, float size) { M.size(m, size * (f == Food.CHILI ? 1.35f : 1)); st.add(Food.SHAPE[f], m); }

    public void draw() {
        foe.draw(); you.draw();
        for (Shot h : duel.air) { float[] m = M.id(); M.move(m, h.x, h.y, h.z); float g = h.number * 2.4f; if (h.part != null) { M.roll(m, .5f * V.sin(h.t * 5 + g)); M.yaw(m, V.sin(h.t * 4) * .8f); part(st, h.part.kind, m, .82f, clock); } else { M.yaw(m, g + h.t * 5); M.pitch(m, g * 1.7f + h.t * 9); food(st, h.food, m, h.size); } }
        for (Spot s : spots) { Face f = s.side == 0 ? you : foe; float k = s.age < .12f ? .5f + s.age / .12f * .6f : 1.1f - Math.min(.1f, (s.age - .12f)); if (s.age > 6) k *= 7 - s.age; float x = s.x, y = s.y - s.run, z; if (s.slot >= 0 && s.slot != Part.TEETH && f.worn[s.slot] != null) { f.place(s.slot, w); float rr = s.slot == Part.HAIR ? 9 : s.slot == Part.NOSE ? .27f : s.slot < 3 ? f.head.eyeR : .42f * f.head.cheekS, u = x - w[0], v = y - w[1], l = u * u + v * v; if (l > rr * rr * .5f) { float n = rr * .7f / (float) Math.sqrt(l); u *= n; v *= n; l = u * u + v * v; } if (rr > 1) continue; x = w[0] + u; y = w[1] + v; z = w[2] - (float) Math.sqrt(Math.max(0, rr * rr - l)) * .95f; } else { if (Math.abs(x) > 1.15f || y > 1.25f || y < f.head.chin) continue; z = f.skin(x, y) - .015f; }
            float[] m = f.base.clone(); M.move(m, x, y, z); M.yaw(m, V.clamp(x, -1, 1) * .75f); M.pitch(m, -V.clamp(y, -1, 1) * .5f); M.roll(m, s.turn); M.size(m, s.size * k * 1.5f / Math.max(.6f, f.size + .1f)); Stage.Item i = st.add(s.shape, m); tint(i, s.c); i.shade = false; }
        for (Bit b : bits) { float[] m = M.id(); M.move(m, b.x, b.y, b.z); M.roll(m, b.turn); M.pitch(m, b.turn * 1.3f); M.size(m, b.size * Math.min(1, b.life * 4)); Stage.Item i = st.add(b.shape, m); if (!b.shape.startsWith("pop")) tint(i, b.c); i.shade = false; }
        // what is in your cheeks lies beside you, one place for each bite
        Side s = duel.you; int room = s.room(); if (duel.over < 0) for (int i = 0; i < s.store.size() && i < room; i++) { slot(i); int fd = s.store.get(i)[0]; float[] m = M.id(); M.move(m, w[0], w[1], w[2]); M.yaw(m, clock * 1.2f + i); M.pitch(m, .35f); food(st, fd, m, Math.min(.17f, .06f + Food.SIZE[fd] * .5f)); }
        st.dark[3] = .05f;
    }
    private void slot(int i) { w[0] = duel.you.homeX + .96f + .39f * (i % 3); w[1] = duel.you.homeY - .88f + .40f * (i / 3); w[2] = -3.6f; }

    private float px(float x, float y, float z) { st.screen(x, y, z, w); w[0] *= 1000f / st.width(); w[1] *= 1000f / st.width(); return w[0]; }
    /** The signs around the faces. */
    public void signs(Print p) {
        if (duel.over < 0) {
            Side s = duel.you; int room = s.room(); boolean full = s.full(); for (int i = 0; i < room; i++) { slot(i); px(w[0], w[1], w[2]); p.ring(w[0], w[1], 50, 7, full ? 0xffd23a : 0xffffff, full ? .75f + .25f * V.sin(clock * 9) : i < s.store.size() ? .8f : .42f, 1); }
            Shot c = duel.coming(1.05f); if (c != null) {
                boolean good = c.part != null || !(c.hot && !strong() || full); float l = Math.max(0, c.left()); you.mouth(q); px(q[0], q[1], q[2]); float x = w[0], y = w[1]; boolean now = l < duel.window(); int col = !good ? 0x1a0410 : now ? 0xfff040 : 0xffffff; float in = V.step(1.05f, .75f, l);
                p.ring(x, y, 92, now && good ? 12 : 6, col, .55f * in, 1); p.ring(x, y, 92 + l * 230, now && good ? 14 : 8, col, .9f * in, 1); if (!good) { p.ring(x, y, 106, 6, 0xffffff, .9f * in, 1); for (int k = -1; k <= 1; k += 2) { p.box(x, y, 176, 34, 17, 0x1a0410, .9f * in, 0, 0, 0, k * .785f); p.box(x, y, 160, 16, 8, 0xffffff, in, 0, 0, 0, k * .785f); } } }
            // the last ones are shown: nobody should have to search
            if (duel.foe.count() <= 2 && !duel.asleep) for (int i = 0; i < 7; i++) if (duel.foe.worn[i] != null && (i != Part.TEETH || duel.lastTeeth())) { float u = clock * 1.4f - (float) Math.floor(clock * 1.4f); foe.where(i, q); px(q[0], q[1] + (i == 0 ? .35f : 0), q[2]); { float a = 1 - Math.abs(2 * u - 1); p.ring(w[0], w[1], 150 - 60 * u, 20, 0x3a0612, .45f * a, 1); p.ring(w[0], w[1], 150 - 60 * u, 11, 0xfff27a, a, 1); } }
            if (duel.tight(duel.foe) && !duel.asleep && !duel.shut) badge(p, foe.x + 1.45f, foe.y + 1.0f, "×2"); if (full) badge(p, duel.you.homeX + 1.15f, duel.you.homeY + .05f, "×2");
        }
        if (rival.twist > 0 && duel.over < 0) sign(p, 500, top + 176); dots(p, duel.foe, 500, top + 118); px(duel.you.homeX, duel.you.homeY - 1.1f, -4.0f); dots(p, duel.you, w[0], Math.min(p.tall() - 42, w[1] + 40));
        for (Word o : said) { px(o.x, o.y, -4); float a = o.age, k = a < .1f ? .5f + a * 6 : 1.1f - Math.min(.1f, (a - .1f)), size = 72 * k, half = p.width(Print.BIG, o.t, size) / 2; p.text(Print.BIG, o.t, V.clamp(w[0], half + 20, 980 - half), w[1] - a * 60, size, .5f, o.c, V.clamp((1.25f - a) * 4, 0, 1), 0x3a0a14, .10f, .5f, -.05f); }
        p.sheet(0xffffff, pale);
    }
    /** What is different here: which way the wind blows, when the pepper comes. */
    private void sign(Print p, float x, float y) {
        float g = duel.gust(), s = duel.pepper(); if (Math.abs(g) > .1f) { for (int i = 0; i < 3; i++) { float u = clock * 1.5f + i / 3f; u -= (float) Math.floor(u); float d = Math.signum(g), a = x + d * (u - .5f) * 330; for (int k = -1; k <= 1; k += 2) p.box(a, y + 24 + k * 21, 62, 21, 10, 0xfffaf0, .95f * V.step(0, .25f, u) * V.step(1, .75f, u), 0x3a0612, 5, 0, d * k * -.785f); } }
        else if (s < 90) { p.box(x, y + 8, 300, 26, 13, 0x2a0410, .6f, 0xfffaf0, 4, 0, 0); float l = Math.max(24, 290 * (1 - s / 9f)); p.box(x - 145 + l / 2, y + 8, l, 16, 8, s < 2 ? 0xffc81e : 0xfffaf0, 1, 0, 0, 0, 0); }
    }
    /** How much of the top is hidden by the phone's camera. */
    public float top;
    private void badge(Print p, float x, float y, String t) { px(x, y, -1); w[0] = Math.min(w[0], 905); float k = 1 + .07f * V.sin(clock * 11); p.oval(w[0], w[1], 150 * k, 118 * k, 0xffc81e, 1, 0xffffff, 9, .8f, -.16f); p.text(Print.BIG, t, w[0], w[1] + 26 * k, 74 * k, .5f, 0x8a1010, 1, 0, 0, 0, -.16f); }
    /** Seven dots: what somebody still wears; golden is what was taken from the other. */
    private void dots(Print p, Side s, float x, float y) { for (int i = 0; i < 7; i++) { Part q = s.worn[ORDER[i]]; float a = x + (i - 3) * 50; if (q == null) p.oval(a, y, 24, 24, 0x200610, .45f, 0, 0, 0, 0); else p.oval(a, y, 40, 40, q.stolen ? 0xffc81e : s.id == 0 ? 0x9ad62a : 0xff6a4a, 1, 0xffffff, 4, .6f, 0); } }
    private static final int[] ORDER = {0, 1, 2, 3, 4, 5, 6};

    // ---- the finger ----------------------------------------------------------------------------------------------------------------
    private final float[] g = new float[2];
    /** Where a swipe from a to b (dots of the screen) will land, on the sheet of the rival's face. */
    public float[] aim(float ax, float ay, float bx, float by) { return aim(ax, ay, bx, by, .42f); }
    /** What moves while the food flies is reckoned in: a finger that leads by the right amount hits, one that points straight at it doesn't. */
    public float[] aim(float ax, float ay, float bx, float by, float fly) {
        float off = -duel.gust() * fly + (rival.twist == Duel.SWING ? swing * fly : 0), slack = rival.twist == Duel.WIND_BLOWS || rival.twist == Duel.SWING ? .24f : .38f; float[] t = aimAt(ax, ay, bx, by, off, slack); if (t[2] > 0) t[0] += off; return t;
    }
    private float swing, before;
    private float[] aimAt(float ax, float ay, float bx, float by, float off, float slack) {
        st.sheet(bx, by, -.85f, g); float x0 = g[0], x = g[0] - off, y = g[1]; st.sheet(ax, ay, -.85f, g); float dx = x0 - g[0], dy = y - g[1], l = V.hyp(dx, dy) + 1e-4f; dx /= l; dy /= l; Side f = duel.foe;
        // something of yours, or something hot, can be shot out of the air
        if (duel.lastTeeth() && Math.abs(x - f.x()) < 1.1f && y > f.y() - 1.6f) return new float[]{f.x(), f.y() + f.slotY(Part.TEETH), 1};
        Shot best = null; float near = .55f; for (Shot h : duel.air) if (h.part != null ? h.from == 0 : h.from == 1 && h.left() > .25f && (h.hot || Food.hard(h.food))) { float d = V.hyp(h.sx() - x0, h.sy() - y) + (h.part == null ? .1f : 0); if (d < near) { near = d; best = h; } }
        if (best != null) { float u = Math.min(1, (best.t + .16f) / best.time), k = 4 * u * (1 - u), z = best.z0 + (best.z1 - best.z0) * u - best.arc * k, v = 13.2f / (13.2f + z); return new float[]{(best.x0 + (best.x1 - best.x0) * u + best.bend * k) * v, .35f + (best.y0 + (best.y1 - best.y0) * u + best.lob * k - .35f) * v, 0}; }
        if (y < f.y() - 1.35f) { // a short flick goes on in its direction to what it points at
            float bestA = .42f; int at = -1; for (int s = 0; s < 6; s++) if (f.worn[s] != null) { float u = f.x() + f.slotX(s) + off - g[0], v = f.y() + f.slotY(s) - g[1], a = Math.abs(V.turn((float) (Math.atan2(u, v) - Math.atan2(dx, dy)))); if (a < bestA) { bestA = a; at = s; } } if (at >= 0) return new float[]{f.x() + f.slotX(at), f.y() + f.slotY(at), 1}; float k = (f.y() - .2f - g[1]) / Math.max(.2f, dy); return new float[]{g[0] + dx * k, g[1] + dy * k, 0}; }
        // a finger is wide: what lies right beside the point is meant
        int at = f.at(x, y, duel.gapes(f)); if (at < 0) { float bd = slack; for (int s = 0; s < 6; s++) if (f.worn[s] != null) { float u = f.x() + f.slotX(s) - x, v = f.y() + f.slotY(s) - y, d = V.hyp(u, v) - f.reach(s); if (d < bd) { bd = d; at = s; } } if (at >= 0) return new float[]{f.x() + f.slotX(at), f.y() + f.slotY(at), 1}; }
        return new float[]{x0, y, 0};
    }
    /** Small pips along the way that food will take. */
    public void path(Print p, float[] t, float bend) { t[0] += duel.gust() * .42f; Side s = duel.you; float x0 = s.x(), y0 = s.y() + s.head.mouthY * s.size, z0 = s.z - 1.2f * s.size; for (int i = 2; i <= 9; i++) { float u = i / 9f, k = 4 * u * (1 - u); px(x0 + (t[0] - x0) * u + bend * k, y0 + (t[1] - y0) * u + .4f * k, z0 + (-.85f - z0) * u - 1.4f * k); p.oval(w[0], w[1], 13 + 7 * (1 - u), 13 + 7 * (1 - u), 0xffffff, .75f, 0, 0, 0, 0); } p.ring(w[0], w[1], 34, 7, 0xffffff, .9f, 1); }
}
