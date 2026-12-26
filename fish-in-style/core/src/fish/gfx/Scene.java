package fish.gfx;

import fish.sim.*;

/** Everything in and on one water, laid on the paper from the farthest to the nearest. */
public final class Scene {
    private static final String[][] PLANTS = {
        {"plume", "grass", "plume2", "fern"}, {"grass", "ribbon", "plume2", "grass"}, {"plume2", "plume", "fern", "plume2"},
        {"fern", "grass", "plume", "ribbon"}, {"kelp", "bladder", "ribbon", "plume"}, {"kelp", "bladder", "plume", "kelp"}};
    private static final String[] LURES = {"lure_worm", "lure_feather", "lure_spoon", "lure_minnow", "lure_string", "lure_lamp"};

    private final Brush b;
    private final Paper paper;
    public final Swimmer swimmer;
    public final Person[] people;
    private final Paper.Place place = new Paper.Place();
    private Pond pond;
    private int region;
    /** Units to pixels, and where the water's left edge and surface lie on the screen. */
    public float zoom = 100, ox, oy;
    /** The width of the screen, in pixels. */
    private float glass = 1e6f;
    /** Seconds the scene has run, also while the water stands still. */
    public float time;

    // Bubbles, rings on the surface and drops: x, y, vx, vy, age, life, size, kind.
    private static final int BITS = 120, F = 8;
    private final float[] bit = new float[BITS * F];
    private int next;
    /** The broken line: how long ago, from where to where. */
    private final float[] snapT = {9, 9}, snapX = new float[2], snapY = new float[2];
    private final float[] q = new float[3 * 40];

    public Scene(Brush b, Paper paper) {
        this.b = b;
        this.paper = paper;
        swimmer = new Swimmer(b);
        people = new Person[]{new Person(b), new Person(b)};
    }

    public void open(Pond p, int region) {
        pond = p;
        this.region = region;
        java.util.Arrays.fill(bit, 0);
        snapT[0] = snapT[1] = 9;
    }

    public static String lure(int l) { return LURES[l]; }

    // ---- Small things that happen ----------------------------------------------------------------------------------

    public void bit(float x, float y, float vx, float vy, float life, float size, int kind) {
        int o = next * F;
        next = (next + 1) % BITS;
        bit[o] = x;
        bit[o + 1] = y;
        bit[o + 2] = vx;
        bit[o + 3] = vy;
        bit[o + 4] = 0;
        bit[o + 5] = life;
        bit[o + 6] = size;
        bit[o + 7] = kind;
    }

    public static final int BUBBLE = 1, RIPPLE = 2, DROP = 3, FLECK = 4;
    private int roll;

    private float r() { return U.hash(roll++); }

    public void splash(float x, float power) {
        int n = (int) (5 + 12 * power);
        for (int i = 0; i < n; i++) bit(x + (r() - 0.5f) * 0.4f, -0.05f, (r() - 0.5f) * 2.6f * (0.5f + power), -(1.5f + 3.2f * r()) * (0.5f + 0.7f * power), 1.1f, 0.03f + 0.05f * r(), DROP);
        bit(x, 0, 0, 0, 1.3f, 0.5f + 0.8f * power, RIPPLE);
        bit(x, 0, 0, 0, 1.9f, 0.9f + 1.3f * power, RIPPLE);
        for (int i = 0; i < 4 + 6 * power; i++) bit(x + (r() - 0.5f) * 0.6f, 0.2f + 0.5f * r(), 0, -0.4f, 0.8f + r(), 0.05f + 0.06f * r(), BUBBLE);
    }

    public void bubbles(float x, float y, int n) { for (int i = 0; i < n; i++) bit(x + (r() - 0.5f) * 0.3f, y + (r() - 0.5f) * 0.2f, (r() - 0.5f) * 0.4f, -0.5f - 0.5f * r(), 1.2f + r(), 0.04f + 0.07f * r(), BUBBLE); }

    public void snapped(int who, float x, float y) {
        snapT[who] = 0;
        people[who].fright = 1;
        snapX[who] = x;
        snapY[who] = y;
    }

    public void step(float dt) {
        time += dt;
        hang(dt);
        for (int i = 0; i < 2; i++) snapT[i] += dt;
        for (int i = 0; i < BITS; i++) {
            int o = i * F;
            if (bit[o + 7] == 0) continue;
            bit[o + 4] += dt;
            if (bit[o + 4] > bit[o + 5] || bit[o + 7] == BUBBLE && bit[o + 1] < 0.03f || bit[o + 7] == DROP && bit[o + 1] > 0.05f) { bit[o + 7] = 0; continue; }
            if (bit[o + 7] == DROP) bit[o + 3] += 9 * dt;
            if (bit[o + 7] == BUBBLE) bit[o + 2] += (0.5f * U.sin(time * 6 + i) - bit[o + 2]) * U.ease(3, dt);
            bit[o] += bit[o + 2] * dt;
            bit[o + 1] += bit[o + 3] * dt;
        }
        if (pond == null) return;
        for (Tackle t : pond.tackle) {
            float look = t.state == Tackle.FIGHT ? 0.55f : t.state == Tackle.WATER || t.state == Tackle.BITE ? 0.75f : t.state == Tackle.LANDING ? 0.1f : 0.25f;
            float glad = pond.over != 0 ? (pond.over == 1) == (t.who == 0) ? 1 : -0.6f : t.state == Tackle.LANDING ? 1 : t.state == Tackle.BROKEN ? -0.7f : 0;
            people[t.who].mood = pond.over == 0 ? 0 : pond.over == 2 ? 2 : (pond.over == 1) == (t.who == 0) ? 1 : -1;
            people[t.who].swing = t.swing;
            people[t.who].step(look, U.sat(t.tension * 0.75f), glad, dt);
        }
        quiet += ((pond.you.state == Tackle.FIGHT ? 1 : 0) - quiet) * U.ease(5, dt);
        for (Fish f : pond.fish) {
            float full = f.state == Fish.HOOKED ? 1 - f.vigour : 0;
            lit[f.id & 63] += (full - lit[f.id & 63]) * U.ease(9, dt);
            // Runs leave a trail.
            if (f.state == Fish.HOOKED && !f.airborne && f.effort > 0.6f && r() < 7 * dt) bubbles(f.x - f.face * f.size() * 0.3f, f.y, 1);
            if (f.free() && r() < 0.06f * dt) bubbles(f.noseX(), f.noseY(), 2);
        }
    }

    // ---- The picture -----------------------------------------------------------------------------------------------

    public void view(float zoom, float ox, float oy, float wide) {
        this.glass = wide;
        this.zoom = zoom;
        this.ox = ox;
        this.oy = oy;
    }

    public void draw(Person.Look[] looks) {
        Pond p = pond;
        Water w = p.water;
        place.width = p.W;
        place.deep = p.D;
        place.time = time;
        place.seed = w.seed;
        place.swell = p.swell();
        place.rough = 0.4f + w.swell * 3;
        place.night = w.night ? 1 : 0;
        place.flow = w.flow;
        place.ice = w.on == Water.ICE;
        place.holeA = p.you.seatX + 0.15f;
        place.holeB = place.holeA + pond.hole + 0.4f;
        boolean lamp = w.night;
        place.lamp = lamp ? 1 : 0;
        boolean low = p.you.lure == Lure.LAMP && (p.you.state == Tackle.WATER || p.you.state == Tackle.BITE || p.you.state == Tackle.FIGHT);
        place.lampX += ((low ? p.you.x : p.you.seatX + 0.7f) - place.lampX) * (time < 0.1f ? 1 : 0.12f);
        place.lampY += ((low ? p.you.y : 1.2f) - place.lampY) * (time < 0.1f ? 1 : 0.12f);
        paper.begin(place, zoom, ox, oy);
        b.place(zoom, ox, oy);
        float dim = w.night ? 0.75f : 1;
        far(p, dim);
        cover(p, false, dim);
        jellies(p);
        // The faint ones behind, the bright ones before them.
        for (Fish f : p.fish) if (f.free() && !bright(f)) fish(f, dim);
        for (Fish f : p.fish) if (f.free() && bright(f)) fish(f, dim);
        for (Fish f : p.fish) if (f.state == Fish.MOUTH) fish(f, dim);
        // Lines end where the mouths are now.
        swimmer.dry = true;
        for (Fish f : p.fish) if (f.state == Fish.HOOKED || f.state == Fish.MOUTH) fish(f, 1);
        swimmer.dry = false;
        for (Tackle t : p.tackle) if (t.state != Tackle.READY && t.state != Tackle.BROKEN && !hoisted(t)) line(t, p);
        // A fish that goes under a boat passes behind it, like its line.
        for (Fish f : p.fish) if (f.swallowed() >= 0) fish(f, 1);
        // Yours over the rival's, always.
        for (Fish f : p.fish) if (f.state == Fish.HOOKED && f.by != 0 && !hoisted(p.tackle[f.by])) fish(f, dim);
        for (Fish f : p.fish) if (f.state == Fish.HOOKED && p.tackle[f.by].fish == f && f.by == 0) ghost(f);
        for (Fish f : p.fish) if (f.state == Fish.HOOKED && f.by == 0 && !hoisted(p.tackle[0])) fish(f, 1);
        crabs(p, dim);
        cover(p, true, dim);
        bits();
        for (int i = p.tackle.length - 1; i >= 0; i--) boat(p, p.tackle[i], looks[i], dim);
        // What is lifted out or leaps is on this side.
        for (Fish f : p.fish) if (f.state == Fish.HOOKED && hoisted(p.tackle[f.by])) fish(f, 1);
        for (Tackle t : p.tackle) if (hoisted(t)) line(t, p);
        rings(p.you);
        near(p, dim);
    }

    /** The fish is out of the water. */
    private boolean hoisted(Tackle t) { return t.state == Tackle.LANDING || t.state == Tackle.FIGHT && t.fish != null && t.fish.airborne; }

    /** The start of the map: sky, one boat, and water far down. What lies in it is drawn between open and boat. */
    public void deep(float night) {
        Pond p = pond;
        place.width = p.W;
        place.deep = p.D;
        place.time = time;
        place.seed = 1;
        place.swell = 0;
        place.rough = 0.4f;
        place.night = night;
        place.flow = 0;
        place.ice = false;
        place.lamp = 0;
        paper.begin(place, zoom, ox, oy);
        b.place(zoom, ox, oy);
    }

    public void you(Person.Look look) { boat(pond, pond.you, look, 1); }

    public void bubbles() { bits(); }

    private void far(Pond p, float dim) {
        int s = p.water.seed * 13 + region * 101;
        String[] set = PLANTS[region];
        for (int i = 0; i < 6; i++) {
            float x = p.W * (0.02f + (i + 0.6f * U.hash(s + i)) / 5.6f), h = p.D * (0.22f + 0.26f * U.hash(s + i * 3));
            b.tone(0.50f * dim, 0.5f);
            b.soft = 2.2f;
            b.plant(set[i % 4], x, p.bed(x) + 0.35f, h, U.hash(s + i * 7) < 0.5f ? 1 : -1, 0.16f + 0.5f * p.water.flow, time * 0.6f + i);
        }
        b.plain();
        if (p.water.on == Water.JETTY) {
            // Behind every fish, its posts in one piece down to the bed.
            float right = p.you.seatX + 0.55f, top = p.you.seatY + 0.10f;
            b.tone(0.62f * dim, 0.95f);
            Assets.Print l = Assets.get("jetty");
            float wide = 2.45f * l.w / l.h * 0.92f;
            for (float r = right; r > 0; r -= wide) {
                b.print("jetty", r, top, 2.45f, 0.97f, 0.05f, 0, 1);
                float foot = p.bed(Math.max(0, r - 0.3f)) + 0.12f;
                boolean up = true;
                for (float y = top + 2.45f * 0.92f; y < foot; y += 2.45f * 0.42f, up = !up) post(r, y, U.sat((foot - y) / (2.45f * 0.42f)), up);
            }
        }
        if (region == 0 && p.water.on != Water.ICE) {
            b.tone(0.62f * dim, 0.8f);
            b.print("lily", p.W * 0.95f, 0.42f + 0.02f * U.sin(time), 1.15f, 0.5f, 0.75f, 0, 1);
        }
        if (region == 0 || region == 3) {
            b.tone(0.88f * dim, 0.9f);
            for (int i = 0; i < 3; i++) {
                float x = p.W * (i == 0 ? 0.04f : i == 1 ? 0.86f : 1.0f);
                b.plant("reeds", x, 0.35f, 2.8f + 0.7f * U.hash(s + i), i == 1 ? -1 : 1, 0.07f, time * 0.7f + i * 2);
            }
            b.plain();
        }
    }

    private void cover(Pond p, boolean front, float dim) {
        int s = p.water.seed * 29;
        for (int[] c : p.water.cover) {
            float cx = c[1] * p.W / 100, wide = c[2] / 10f, high = c[3] / 10f;
            s += 17;
            // Weeds and roots light up while a fish makes for them.
            Fish on = p.you.state == Tackle.FIGHT ? p.you.fish : null;
            boolean goal = on != null && on.refuge && on.move != 'r' && on.vigour > 0 && c[0] != Water.ROCK && (cx - on.x) * on.runX > -0.2f && U.abs(cx - on.x) < 3.6f;
            int g = (s / 17) & 7;
            if (!front) goals[g] += ((goal ? 1 : 0) - goals[g]) * 0.14f;
            float lure = goals[g] * (0.75f + 0.25f * U.sin(time * 9));
            if (c[0] == Water.WEEDS) {
                int n = Math.max(3, (int) (wide * 2.6f));
                String[] set = PLANTS[region];
                for (int i = 0; i < n; i++) {
                    if ((i % 3 == 1) != front) continue;
                    float x = cx + wide * ((i + 0.5f) / n - 0.5f) * 0.8f, h = high * (0.85f + 0.4f * U.hash(s + i)) * (front ? 0.75f : 1.1f);
                    b.tone((front ? 0.92f : 0.80f) * dim * (1 + 0.55f * lure), front ? 0.62f + 0.2f * lure : 0.9f);
                    b.plant(set[(i + c[1]) % 2 == 0 ? 0 : 1], x, p.bed(x) + 0.12f, h, U.hash(s + i * 5) < 0.5f ? 1 : -1, 0.20f + 0.6f * p.water.flow, time * 0.9f + i * 1.3f);
                }
            } else if (c[0] == Water.ROOTS && !front) {
                b.tone(0.80f * dim * (1 + 0.55f * lure), 1);
                b.print("roots", cx, p.bed(cx) + 0.15f, high * 1.25f, 0.5f, 1, 0, c[1] > 50 ? 1 : -1);
            } else if (c[0] == Water.ROCK && !front) {
                b.tone(0.72f * dim, 1);
                b.print(region == 5 ? "ruin" : "rock", cx, p.bed(cx) + 0.2f, high * 1.2f, 0.5f, 1, 0, c[1] % 2 == 0 ? 1 : -1);
            }
        }
        b.plain();
    }

    private final float[] goals = new float[8];

    private void near(Pond p, float dim) {
        b.tone(0.75f * dim, 0.85f);
        for (float x = 0.2f; x < p.W; x += 4.1f) b.print("shells", x, p.bed(x + 1.7f) + 0.62f, 0.72f, 0, 1, 0.02f, 1);
        // Out of focus, close to the eye.
        b.tone(0.30f * dim, 0.5f);
        b.soft = 3.2f;
        b.plant(PLANTS[region][1], -0.1f, p.D + 1.0f, p.D * 0.42f, 1, 0.12f, time * 0.5f);
        b.plant(PLANTS[region][2], p.W + 0.1f, p.D + 1.0f, p.D * 0.36f, -1, 0.12f, time * 0.5f + 2);
        b.plain();
        // What the current carries shows which way it goes.
        if (p.water.flow != 0) for (int i = 0; i < 7; i++) {
            float y = p.D * (0.06f + 0.86f * U.hash(i * 5 + 2)), v = p.flow(y), span = p.W + 2, x = ((U.hash(i * 11) * span + v * time * 0.9f) % span + span) % span - 1;
            Assets.Print l = Assets.get("leaves");
            leaf(l, i % 4, x, y + 0.15f * U.sin(time + i), 0.17f, 0.35f * U.sin(time * 0.8f + i * 2) + (v < 0 ? U.PI : 0), 0.62f * dim);
        }
    }

    /** The lower part of the jetty again and again, down to the bed; every other piece upside down, so that the posts join. */
    private void post(float right, float y, float much, boolean up) {
        Assets.Print l = Assets.get("jetty");
        part.sheet = l.sheet;
        part.u0 = l.u0;
        part.u1 = l.u1;
        part.v0 = U.mix(l.v0, l.v1, up ? 0.97f : 0.55f);
        part.v1 = U.mix(l.v0, l.v1, up ? 0.97f - 0.42f * much : 0.55f + 0.42f * much);
        part.w = l.w;
        part.h = l.h * 0.42f * much;
        b.print(part, right, y, 2.45f * 0.42f * much, 0.97f, 0, 0, 1);
    }

    private final Assets.Print part = new Assets.Print();

    private void leaf(Assets.Print l, int which, float x, float y, float high, float turn, float gain) {
        part.sheet = l.sheet;
        part.v0 = l.v0;
        part.v1 = l.v1;
        part.u0 = l.u0 + (l.u1 - l.u0) * which / 4;
        part.u1 = l.u0 + (l.u1 - l.u0) * (which + 1) / 4;
        part.w = l.w / 4;
        part.h = l.h;
        b.tone(gain, 0.9f);
        b.print(part, x, y, high * 1.4f, 0.5f, 0.5f, turn, 1);
        b.plain();
    }

    /** A fish wakes to the lure that hangs ready: those that would take it print bright, the others stay faint. */
    private void fish(Fish f, float dim) {
        int kind = index(f.kind);
        Pond p = pond;
        float gain = 1.0f, cover = 0.96f, bones = 0.16f, fill = 0, curl = 0;
        if (f.free()) {
            boolean likes = p.likes(f, p.you.lure);
            float want = likes ? 1 : 0;
            shine[f.id & 63] += (want - shine[f.id & 63]) * 0.10f;
            float s = shine[f.id & 63];
            if (f.state == Fish.STALK) s = 1;
            // A flatfish on the bed looks like the bed until something stirs it.
            if (kind == Kind.FLOUNDER && f.state == Fish.ROAM) s = hide(p, f);
            s *= 1 - 0.85f * quiet;
            gain = U.mix(0.60f, 1.15f, s) * U.mix(dim, 1, 0.5f * s) * (1 - 0.35f * quiet);
            cover = U.mix(0.66f, 0.97f, s);
            if (p.water.night) {
                float d = U.len(f.x - place.lampX, f.y - place.lampY);
                gain *= 0.45f + 0.75f * U.exp(-d * d * 0.07f);
            }
            if (f.wary && f.state == Fish.FLEE) {
                // Frightened: it lights up while it makes for cover.
                float a = U.sat((2.3f - f.t) * 2);
                gain = U.mix(gain, 0.80f, a);
                cover = U.mix(cover, 0.88f, a);
            }
        } else if (f.state == Fish.HOOKED || f.state == Fish.MOUTH) {
            gain = kind == Kind.SQUID || kind == Kind.OCTOPUS ? 1.0f : 0.95f;
            bones = 0.62f;
            cover = 0.95f;
            fill = f.state == Fish.MOUTH ? 0 : lit[f.id & 63];
            Tackle t = p.tackle[f.by];
            if (t.fish != null) fill = lit[t.fish.id & 63];
            if (t.state == Tackle.LANDING) fill = 1;
            curl = 0.10f * f.effort * U.clamp(t.px * f.runY - t.py * f.runX, -1, 1) * f.wantFace;
            // A turn goes through it like a flash.
            gain += 0.7f * U.sat(1 - f.turned * 2.6f);
            if (f.by != 0) {
                // The rival's fish brightens as a whole while it tires: half a white fish beside yours would look cut in two.
                gain *= (1 - 0.30f * quiet) * (0.95f + 0.30f * fill);
                bones *= 1 - fill;
                fill = 0;
            }
        }
        float power = f.beatPower;
        swimmer.over = f.bow;
        float edge = f.free() && !swimmer.dry ? inFront(f) : 0;
        if (edge > 0) {
            // Two pale fish would melt into one: the nearer one gets a dark edge.
            swimmer.stout = 1.24f;
            swimmer.draw(kind, f.x, f.y, f.size() * 1.03f, f.face, f.wantFace, f.pitch, f.roll, f.beat, power, f.gape, curl, 0.12f, 0.75f * edge, 0, 0);
            swimmer.stout = 1;
        }
        swimmer.draw(kind, f.x, f.y, f.size() * (1 - 0.45f * Math.max(0, f.swallowed())), f.face, f.wantFace, f.pitch, f.roll, f.beat, power, f.gape, curl, gain, cover, bones, fill);
        mouth[(f.id & 63) * 2] = swimmer.mouthX;
        mouth[(f.id & 63) * 2 + 1] = swimmer.mouthY;
        swimmer.over = 1;
        if (swimmer.dry) return;
        b.place(zoom, ox, oy);
        if (kind == Kind.ANGLER) {
            // Its own little light.
            b.tone(1, 0.50f + 0.12f * U.sin(time * 3.1f + f.id));
            b.print("glow", swimmer.mouthX + 0.17f * f.size() * U.sin(f.pitch) * f.face, swimmer.mouthY - 0.17f * f.size() * U.cos(f.pitch), 1.5f, 0.5f, 0.5f, 0, 1);
            b.plain();
        }
    }

    /** Printed twice, like a plate that was moved: the pale copy slides to where the fish will bolt. */
    private void ghost(Fish f) {
        if (pond.tackle[f.by].state != Tackle.FIGHT || f.move == 'r' || f.answered || f.vigour <= 0) return;
        float tell = pond.tell(f), k = f.moveT / tell, on = f.airborne ? 0 : f.coiled ? U.sat(k * 5) : U.sat(1 - (f.moveT - tell) / 0.25f);
        if (on <= 0 || f.feint) return;
        float reach = 0.75f + 0.38f * f.size();
        // A strong run throws more of them, and much further.
        int n = f.strong ? 5 : 3;
        if (f.strong) reach *= 2.1f;
        for (int i = 0; i < n; i++) {
            // Copy after copy leaves the fish and fades ahead of it.
            float a = f.moveT * (f.strong ? 1.5f : 2.1f) + i / (float) n;
            a -= (int) a;
            float face = U.abs(f.runX) < 0.35f ? f.wantFace : f.runX > 0 ? 1 : -1, pitch = U.clamp(U.atan2(f.runY, U.abs(f.runX) + 0.001f), -1.4f, 1.4f);
            swimmer.draw(index(f.kind), f.x + f.runX * reach * (0.25f + a), f.y + f.runY * reach * (0.25f + a), f.size() * (1 - 0.05f * a), face, face, pitch, 0, f.beat - a, 0.6f, 0.1f, 0, 1.05f, 0.66f * on * U.sin(U.PI * a), 0, 0);
        }
        b.plain();
    }

    /** Where the rings hang, measured from your fish: over it, or under it close to the surface. They glide from one to the other. */
    private float ringAt;
    public float ringTo;

    private void hang(float dt) {
        Fish f = pond.you.fish;
        if (f == null) { ringTo = 0; full = 0; return; }
        out += dt;
        int now = filled(pond.you);
        if (now < full) out = 0;
        full = now;
        float up = 0.42f + 0.20f * f.size() + 0.25f * U.abs(U.sin(f.pitch)) * f.size(), most = 0.42f + 0.45f * f.size();
        boolean first = ringTo == 0, under = ringTo > 0 ? f.y - most < 0.75f : f.y - up < 0.35f;
        ringTo = under && !f.airborne ? up : -up;
        ringAt = first ? ringTo : ringAt + (ringTo - ringAt) * U.ease(9, dt);
    }

    /** Rings over a hooked fish, one for each turn it takes; a turn fills one with light. */
    private void rings(Tackle t) {
        Fish f = t.fish;
        if (t.who != 0 || t.state != Tackle.FIGHT || f == null) return;
        int n = (int) Math.ceil(pond.grit(f) / t.power - 0.4f), done = filled(t);
        float r = 0.095f, gap = Math.min(0.32f, 2.1f / n), y = f.y + ringAt;
        for (int i = 0; i < n; i++) {
            float half = (n - 1) * 0.5f * gap + 0.35f, x = middle(f, half) + (i - (n - 1) * 0.5f) * gap, pop = i == done - 1 ? U.sat(1 - f.turned * 2) : 0;
            b.tone(1.1f, 0.95f);
            if (i < done) b.print("dot", x, y, r * 2.2f * (1 + 1.3f * pop), 0.5f, 0.5f, 0, 1);
            for (int j = 0; j < 14; j++) b.line(x + r * U.cos(j * 0.4488f), y + r * U.sin(j * 0.4488f), x + r * U.cos((j + 1) * 0.4488f), y + r * U.sin((j + 1) * 0.4488f), 0.013f);
        }
        if (out < 0.6f && done < n) {
            // The one that a miss put out drops away.
            float half = (n - 1) * 0.5f * gap + 0.35f, x = middle(f, half) + (done - (n - 1) * 0.5f) * gap;
            b.tone(1.1f, 0.95f * (1 - out / 0.6f));
            b.print("dot", x, y + 1.6f * out * out, r * 2.2f, 0.5f, 0.5f, 0, 1);
        }
        b.plain();
    }

    /** Seconds since a ring went out, and how many were full before. */
    private float out = 9;
    private int full;

    /** The row stays inside the picture, also when the view has moved in. */
    private float middle(Fish f, float half) {
        float left = Math.max(0, -ox / zoom), right = Math.min(pond.W, (glass - ox) / zoom);
        return U.clamp(f.x, left + half, right - half);
    }

    private int filled(Tackle t) {
        float all = pond.grit(t.fish) / t.power;
        return (int) Math.ceil(all - 0.4f) - (int) Math.ceil(t.fish.vigour * all - 0.4f);
    }

    /** How far the light has come through each fish; it follows its strength a little later. */
    private final float[] lit = new float[64];

    private boolean bright(Fish f) { return f.state == Fish.STALK || shine[f.id & 63] > 0.5f; }

    /** 0..1: how much this fish covers one that was drawn before it. */
    private float inFront(Fish f) {
        float most = 0;
        boolean after = false;
        for (Fish o : pond.fish) {
            if (o == f) { after = true; continue; }
            if (!o.free() || (bright(o) == bright(f) ? after : bright(o))) continue;
            float reach = 0.5f * (f.size() + o.size());
            most = Math.max(most, U.sat((reach * 1.15f - U.len(f.x - o.x, f.y - o.y)) / (reach * 0.25f)));
        }
        return most;
    }

    /** While yours is on the hook the others stand back. */
    private float quiet;

    private float hide(Pond p, Fish f) {
        float near = 0;
        if (p.you.state == Tackle.WATER) near = U.sat(1.6f - 0.5f * U.len(p.you.x - f.x, p.you.y - f.y));
        return 0.38f + 0.7f * Math.max(near, U.sat(U.len(f.vx, f.vy) * 1.5f - 0.3f) * 0.5f) + 0.12f * U.sin(time * 1.4f + f.id);
    }

    /** Where each mouth was drawn: a line ends there. */
    private final float[] shine = new float[64], mouth = new float[128];

    static int index(Kind k) {
        for (int i = 0; i < Kind.ALL.length; i++) if (Kind.ALL[i] == k) return i;
        return 0;
    }

    private static final float ICE_DEEP = 0.42f;

    private void line(Tackle t, Pond p) {
        float ex = t.x, ey = t.y, taut = t.state == Tackle.FIGHT || t.state == Tackle.LANDING ? U.sat(t.tension * 2.2f) : t.state == Tackle.BITE ? 0.5f : 0.25f + 0.6f * t.stir;
        boolean hooked = t.busy() || t.state == Tackle.BITE;
        if (hooked && t.fish != null) {
            ex = mouth[(t.fish.id & 63) * 2];
            ey = mouth[(t.fish.id & 63) * 2 + 1];
        }
        float dx = ex - t.tipX, dy = ey - t.tipY, l = U.len(dx, dy), sag = (1 - taut) * Math.min(1.1f, l * 0.09f) * (t.fish != null && t.fish.comes ? 1.9f : 1), hum = U.sat((t.tension - 0.75f) * 2.2f) * 0.022f + 0.045f * t.strain * t.strain;
        int n = 28;
        float half = 0.0155f + 0.004f * U.sat(t.tension);
        for (int i = 0; i <= n; i++) {
            float k = i / (float) n, bow = 4 * k * (1 - k), w = hum * U.sin(k * U.PI * 9) * U.sin(time * 95) * bow;
            q[i * 3] = t.tipX + dx * k + sag * bow * (dx > 0 ? -0.5f : 0.5f) - dy / l * w;
            q[i * 3 + 1] = t.tipY + dy * k + sag * bow * 0.8f + dx / l * w;
            q[i * 3 + 2] = half * (1 - 0.35f * t.strain);
        }
        if (p.water.on == Water.ICE && t.who == 0 && ey > ICE_DEEP) {
            // Where the fish has gone under the ice the line bends round the edge of the hole.
            float a = p.you.seatX + 0.32f, z = p.you.seatX + 0.02f + p.hole + 0.4f, at = t.tipX + dx * (ICE_DEEP - t.tipY) / dy, to = U.clamp(at, a, z);
            if (at != to) for (int i = 0; i <= n; i++) {
                float k = i / (float) n, y = q[i * 3 + 1], s = y < ICE_DEEP ? (y - t.tipY) / (ICE_DEEP - t.tipY) : (ey - y) / (ey - ICE_DEEP);
                q[i * 3] += (to - at) * U.sat(s);
            }
        }
        b.tone(1, t.who == 0 ? 0.95f : 0.6f);
        b.strip("stroke", q, n + 1, 1, 1);
        // Strands part before it breaks.
        if (t.strain > 0.12f) {
            int m = 3 + (int) (t.strain * 20);
            for (int i = 0; i < m; i++) {
                float k = 0.12f + 0.80f * U.hash(i * 3 + 1);
                int o = (int) (k * n) * 3;
                // Loose fibres: they leave along the line, bend away from it and droop, each with a curl of its own.
                float side = i % 2 == 0 ? 1 : -1, s = (0.26f + 0.30f * t.strain) * (0.6f + 0.8f * U.hash(i * 5 + 2));
                float a = U.atan2(dy, dx) + (i % 3 == 0 ? U.PI : 0) + side * (0.25f + 0.10f * U.sin(time * 40 + i)), hx = q[o], hy = q[o + 1];
                float turn = side * (0.10f + 0.12f * U.hash(i * 7));
                for (int j = 0; j < 10; j++) {
                    float gx = hx + s * 0.14f * U.cos(a), gy = hy + s * 0.14f * U.sin(a) + 0.0012f * j;
                    b.line(hx, hy, gx, gy, 0.0125f - 0.0008f * j);
                    hx = gx;
                    hy = gy;
                    a += j < 5 ? turn : -turn * 1.5f;
                }
            }
        }
        b.plain();
        if (!hooked) bait(t.lure, t.x, t.y, t.stir, t.t, t.vx, 1);
        else if (t.lure == Lure.STRING) bait(t.lure, t.x, t.y - 0.4f, 0.2f, t.t, 0, 0.8f);
    }

    /** The lure on the end of the line, hanging from its eye. */
    public void bait(int lure, float x, float y, float stir, float t, float vx, float gain) {
        float high = lure == Lure.MINNOW ? 0.34f : lure == Lure.STRING ? 1.15f : lure == Lure.LAMP ? 0.66f : 0.58f, turn = 0.16f * U.sin(time * 2.3f) + 0.7f * stir * U.sin(time * 17);
        // A quiet glow keeps it easy to find.
        b.tone(0.75f, 0.34f + 0.2f * stir);
        b.print("glow", x, y + 0.15f, lure == Lure.LAMP ? 2.4f : 1.15f, 0.5f, 0.5f, 0, 1);
        b.tone(1.15f * gain, 1);
        if (lure == Lure.MINNOW) b.print("lure_minnow", x, y, high, 0.94f, 0.38f, 0.10f * U.sin(time * 3) + 0.5f * stir * U.sin(time * 21), 1);
        else if (lure == Lure.FEATHER) b.print("lure_feather", x, y - 0.02f, high * 0.95f, 0.5f, 0.22f, 0.10f * U.sin(time * 2) + turn * 0.4f, 1);
        else if (lure == Lure.SPOON) b.print("lure_spoon", x, y, high, 0.5f, 0.08f, 0.55f * U.sin(t * 5 + 1.2f) + turn * 0.3f, U.cos(t * 7) > 0 ? 1 : -1);
        else b.print(LURES[lure], x, y, high, 0.5f, 0.06f, turn, 1);
        b.plain();
    }

    private void bits() {
        for (int i = 0; i < BITS; i++) {
            int o = i * F, k = (int) bit[o + 7];
            if (k == 0) continue;
            float a = bit[o + 4] / bit[o + 5], fade = 1 - a;
            if (k == BUBBLE) {
                b.tone(0.95f, 0.8f * U.sat(fade * 4));
                b.print("bubble", bit[o], bit[o + 1], bit[o + 6] * 2, 0.5f, 0.5f, 0, 1);
            } else if (k == DROP) {
                b.tone(1, 0.95f);
                b.print("dot", bit[o], bit[o + 1], bit[o + 6] * 2, 0.5f, 0.5f, 0, 1);
            } else if (k == RIPPLE) {
                float w = bit[o + 6] * (0.25f + 0.95f * a);
                b.tone(1, 0.75f * fade);
                for (int s = -1; s <= 1; s += 2) {
                    q[0] = bit[o] + s * w * 0.45f; q[1] = -0.02f; q[2] = 0.012f;
                    q[3] = bit[o] + s * w * 0.75f; q[4] = -0.07f * fade; q[5] = 0.034f;
                    q[6] = bit[o] + s * w; q[7] = -0.01f; q[8] = 0.010f;
                    b.strip("stroke", q, 3, 1, 1);
                }
            }
        }
        b.plain();
    }

    private void jellies(Pond p) {
        for (int i = 0; i < p.jellyX.length; i++) {
            float beat = U.sin(time * 1.8f + i * 2);
            b.tone(0.95f, 0.95f);
            b.plant("jelly", p.jellyX[i], p.jellyY[i] + 1.5f, 2.1f * (1 + 0.05f * beat), 1 - 0.09f * beat, 0.05f, time + i);
        }
        b.plain();
    }

    private void crabs(Pond p, float dim) {
        for (int i = 0; i < p.crabX.length; i++) {
            float x = p.crabX[i], up = p.crabGrip[i];
            b.tone(0.95f * dim, 1);
            b.print("crab", x, p.bed(x) + 0.08f - 0.05f * U.abs(U.sin(time * 7 + i)), 0.85f * (1 + 0.15f * up), 0.5f, 1, 0.08f * U.sin(time * 5 + i), 1);
        }
        b.plain();
    }

    private void boat(Pond p, Tackle t, Person.Look l, float dim) {
        int on = t.who == 0 ? p.water.on : p.water.on == Water.ICE ? Water.ICE : Water.BOAT;
        float bob = 0.03f * U.sin(time * 1.3f + t.who), sy = t.seatY - p.swell() + bob, k = Person.SCALE, rock = 0.025f * U.sin(time * 1.1f + t.who * 2) + 0.05f * p.water.swell * U.cos(time * 1.25f), d = t.seatX < p.W * 0.5f ? 1 : -1;
        if (on == Water.JETTY) {
            bob = 0;
            sy = t.seatY;
        } else if (on == Water.ICE) {
            sy = t.seatY;
            b.tone(0.9f, 1);
            b.print("stool", t.seatX - 0.05f, -0.13f, 0.52f, 0.5f, 1, 0, 1);
            sy = -0.60f;
        }
        Person me = people[t.who];
        me.draw(l, t.seatX, on == Water.BOAT ? 0.10f - p.swell() + bob : sy + 0.12f, t.face(), t.tipX, t.tipY + bob, t.freeX, t.freeY + bob, time + t.who * 5, 1, on != Water.BOAT);
        if (on == Water.BOAT) {
            float lx = t.seatX + 1.12f * d, ly = -1.12f - p.swell() + bob;
            if (p.water.night) {
                // On a bent pole at the bow.
                b.tone(0.9f, 1);
                b.line(lx - 0.34f * d, 0.20f - p.swell() + bob, lx - 0.26f * d, ly + 0.16f, 0.028f);
                b.line(lx - 0.26f * d, ly + 0.16f, lx - 0.13f * d, ly, 0.024f);
                b.line(lx - 0.13f * d, ly, lx, ly + 0.05f, 0.020f);
            }
            b.tone(1, 1);
            b.print(l.boat, t.seatX - 0.12f * d, 0.34f - p.swell() + bob, 0.95f * 0.98f, 0.5f, 0.88f, rock, d);
            if (p.water.night) {
                b.tone(1.1f, 1);
                b.print("lantern", lx, -0.52f - p.swell() + bob, 0.55f, 0.5f, 1, rock, 1);
                b.tone(1, 0.55f);
                b.print("glow", lx, -0.78f - p.swell() + bob, 1.8f, 0.5f, 0.5f, 0, 1);
            }
        }
        b.plain();
        if (t.state == Tackle.READY) {
            b.line(t.tipX, t.tipY + bob, t.x, t.y + bob, 0.014f);
            bait(t.lure, t.x, t.y + bob, 0, time, 0, 1);
        }
        int w = t.who;
        if (snapT[w] < 0.7f) {
            // The loose end springs back.
            float a = snapT[w] / 0.7f, ex = U.mix(snapX[w], t.tipX + 0.3f * d, U.sat(a * 2.2f)), ey = U.mix(snapY[w], t.tipY + 1.1f, U.sat(a * 2.2f));
            for (int i = 0; i <= 20; i++) {
                float s = i / 20f, curl = 0.35f * (1 - a) * s;
                q[i * 3] = U.mix(t.tipX, ex, s) + curl * U.sin(s * 16 + a * 22);
                q[i * 3 + 1] = U.mix(t.tipY, ey, s) + curl * U.cos(s * 14 + a * 20);
                q[i * 3 + 2] = 0.015f;
            }
            b.tone(1, 1 - a);
            b.strip("stroke", q, 21, 1, 1);
            b.plain();
        }
    }
}
