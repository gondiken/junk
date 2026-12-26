package fish.game;

import fish.audio.Sound;
import fish.gfx.*;
import fish.sim.*;

/** The pages of the game and what fingers do on them. Everything on a page is a print on the same blue paper. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    /** MAP is also home: the boat at the top, and the thirty-six waters hanging below it. */
    public static final int MAP = 0, WATER = 1, PRINT = 2, RESULT = 3, ALBUM = 4, BOX = 5;
    private static final int GO = 0, BACK = 1, AGAIN = 2, SOUND = 3, MUSIC = 4, LINE = 5;

    private final Platform device;
    public final Sound sound = new Sound();
    public final Save save = new Save();
    private Gl gl;
    private Brush b;
    private Paper paper;
    private Scene scene;
    private int w = 1080, h = 2400;
    private float top = 40, bottom = 30, u = 2.7f, wide = 400, tall = 889, clock;

    public int at = MAP;
    private int last = MAP;
    /** Seconds on this page, and how far the sheet has developed. */
    private float since, develop = 1, slow = 1;

    public Pond pond;
    public int number;
    private Rival rival;
    private int region;
    private final Person.Look you = new Person.Look();
    private Person.Look[] looks = {you, you};

    public App(Platform device) {
        this.device = device;
        save.read(device.load());
        sound.soundOn = save.sound;
        sound.musicOn = save.music;
        Gear.wear(you, save.worn);
        Water q = new Water();
        q.deep = nodeY(Journey.COUNT - 1) + 3.4f;
        q.seat = 0.40f;
        home = new Pond(q, 6.8f);
        number = save.next();
    }

    // ---- Called by the device --------------------------------------------------------------------------------------

    public synchronized void created(Gl g) {
        gl = g;
        b = new Brush(g);
        paper = new Paper(g);
        scene = new Scene(b, paper);
        if (pond != null) scene.open(at == MAP ? home : pond, region);
        else if (!save.begun) start(0);
        else map(true);
    }

    public synchronized void resized(int w, int h) {
        this.w = w;
        this.h = h;
        paper.size(w, h);
        u = paper.unit;
        wide = w / u;
        tall = h / u;
        z = Math.min(w / 6.8f, h / 14.9f);
        if (at == MAP) scroll = since < 0.01f ? -homeUp() : U.clamp(scroll, -homeUp(), deepest());
        if (at == WATER) frameWater();
    }

    /** Pixels taken by the camera hole and by the edge below. */
    public synchronized void insets(float top, float bottom) {
        this.top = top;
        this.bottom = bottom;
    }

    public synchronized void foreground() { sound.away = false; }

    public synchronized void background() {
        sound.away = true;
        lift();
        store();
    }

    private void store() { device.save(save.text()); }

    public synchronized void back() {
        if (gl == null) return;
        sound.play("tap", 0.5f, 0.9f, 0);
        if (at == MAP) {
            if (scroll > -homeUp() + 0.5f) aimAt = -homeUp();
            else device.exit();
        } else if (at == PRINT) leavePrint();
        else map(false);
    }

    private void go(int page) {
        last = at;
        at = page;
        since = 0;
        develop = 0;
        lift();
        drag = flick = 0;
        b.plain();
    }

    // ---- Time ------------------------------------------------------------------------------------------------------

    public synchronized void frame(float dt) {
        if (gl == null) return;
        dt = Math.min(dt, 0.1f);
        clock += dt;
        since += dt;
        develop = Math.min(1, develop + dt / (at == PRINT ? 1.7f : at == RESULT ? 0.9f : 0.50f));
        switch (at) {
            case MAP: stepMap(dt); break;
            case WATER: stepWater(dt); break;
            default: stepSheet(dt);
        }
        b.begin(w, h);
        switch (at) {
            case MAP: drawMap(); break;
            case WATER: drawWater(); break;
            case PRINT: drawPrint(); break;
            case RESULT: drawResult(); break;
            case ALBUM: drawAlbum(); break;
            default: drawBox();
        }
        b.flush();
        tinted(tintAt(at == MAP ? regionAt(scroll + 0.5f * h / z) : at == ALBUM || at == BOX ? 0 : region));
        paper.show(develop, tint, 1);
    }

    private final float[] tint = new float[3];
    private float tintNow = -1;

    private float tintAt(float region) { return region; }

    /** The blue changes slowly from region to region. */
    private void tinted(float r) {
        tintNow = tintNow < 0 || develop < 0.2f ? r : tintNow + (r - tintNow) * 0.08f;
        int a = Math.min(5, (int) tintNow), c = Math.min(5, a + 1);
        for (int i = 0; i < 3; i++) tint[i] = U.mix(Paper.TINT[a][i], Paper.TINT[c][i], tintNow - a);
    }

    // ---- Drawing helpers, in small steps of which 400 make the width ---------------------------------------------------

    private void sheet(float density) {
        paper.begin(density);
        b.place(u, 0, 0);
        b.plain();
    }

    private void flat() {
        b.place(u, 0, 0);
        b.plain();
    }

    private final float[] pts = new float[3 * 64];

    /** A hand-drawn stroke through points given as x, y pairs in a box from -1 to 1. */
    private void ink(float x, float y, float r, float half, float... p) {
        int n = p.length / 2;
        for (int i = 0; i < n; i++) {
            float k = n == 1 ? 0 : i / (float) (n - 1);
            pts[i * 3] = x + p[i * 2] * r;
            pts[i * 3 + 1] = y + p[i * 2 + 1] * r;
            pts[i * 3 + 2] = half * (0.72f + 0.5f * U.sin(k * U.PI));
        }
        b.strip("stroke", pts, n, 1, 1);
    }

    private void loop(float x, float y, float r, float from, float to, float half, float wobble) {
        int n = 34;
        for (int i = 0; i < n; i++) {
            float k = i / (float) (n - 1), a = U.mix(from, to, k), q = r * (1 + wobble * U.sin(a * 3 + x) + 0.5f * wobble * U.sin(a * 5));
            pts[i * 3] = x + q * U.cos(a);
            pts[i * 3 + 1] = y + q * U.sin(a);
            pts[i * 3 + 2] = half * (0.55f + 0.6f * U.sin(k * U.PI));
        }
        b.strip("stroke", pts, n, 1, 1);
    }

    /** A sign to press: a round of fishing line with a mark in it. */
    private void sign(int kind, float x, float y, float r, boolean on) {
        float press = pressed == 100 + kind ? 0.9f : 1;
        r *= press;
        b.tone(0.10f, 0.55f);
        b.print("dot", x, y, r * 2.05f, 0.5f, 0.5f, 0, 1);
        b.tone(on ? 1 : 0.6f, 1);
        loop(x, y, r, -1.3f + kind, 5.4f + kind, r * 0.055f + 0.4f, 0.025f);
        mark(kind, x, y, r * 0.5f);
        if (!on) ink(x, y, r * 0.62f, 1.6f, -1, 0.8f, 0, 0.05f, 1, -0.8f);
        b.plain();
        spot(kind, x, y, Math.max(r * 1.25f, 26));
    }

    private void mark(int kind, float x, float y, float r) {
        float t = r * 0.13f + 0.5f;
        switch (kind) {
            case GO:
                ink(x, y, r, t * 1.3f, -0.95f, 0.04f, -0.3f, -0.03f, 0.3f, 0.03f, 0.92f, 0);
                ink(x, y, r, t * 1.3f, 0.22f, -0.68f, 0.55f, -0.32f, 0.95f, 0, 0.55f, 0.34f, 0.20f, 0.70f);
                break;
            case BACK:
                ink(x, y, r, t * 1.3f, 0.95f, 0.04f, 0.3f, -0.03f, -0.3f, 0.03f, -0.92f, 0);
                ink(x, y, r, t * 1.3f, -0.22f, -0.68f, -0.55f, -0.32f, -0.95f, 0, -0.55f, 0.34f, -0.20f, 0.70f);
                break;
            case AGAIN:
                loop(x, y, r * 0.82f, -0.6f, 4.6f, t * 1.2f, 0.01f);
                ink(x + r * 0.10f, y - r * 0.82f, r * 0.5f, t * 1.2f, -0.9f, -0.75f, 0, 0, -0.85f, 0.8f);
                break;
            case SOUND:
                ink(x, y, r, t, -0.9f, -0.25f, -0.5f, -0.28f, 0.05f, -0.8f, 0.08f, 0, 0.05f, 0.8f, -0.5f, 0.28f, -0.9f, 0.25f, -0.92f, 0, -0.9f, -0.25f);
                loop(x + r * 0.1f, y, r * 0.42f, -0.9f, 0.9f, t, 0);
                loop(x + r * 0.1f, y, r * 0.82f, -0.9f, 0.9f, t, 0);
                break;
            case MUSIC:
                ink(x, y, r, t, -0.35f, 0.65f, -0.33f, 0, -0.35f, -0.75f, 0.2f, -0.85f, 0.68f, -0.95f, 0.70f, -0.2f, 0.68f, 0.45f);
                b.print("dot", x - r * 0.55f, y + r * 0.65f, r * 0.55f, 0.5f, 0.5f, 0, 1);
                b.print("dot", x + r * 0.48f, y + r * 0.45f, r * 0.55f, 0.5f, 0.5f, 0, 1);
                break;
            default:
                hook(x, y, r, t, 1);
        }
    }

    /** A bare hook. */
    private void hook(float x, float y, float r, float half, float whole) {
        loop(x + r * 0.42f, y - r * 1.05f, r * 0.20f, 1.4f, 7.8f, half * 0.8f, 0);
        if (whole > 0.5f) {
            ink(x, y, r, half, 0.42f, -0.84f, 0.44f, -0.3f, 0.42f, 0.22f, 0.26f, 0.68f, -0.10f, 0.92f, -0.48f, 0.78f, -0.68f, 0.42f, -0.70f, -0.02f);
            ink(x, y, r, half * 0.9f, -0.70f, -0.06f, -0.52f, 0.16f, -0.30f, 0.30f);
        } else ink(x, y, r, half, 0.42f, -0.84f, 0.46f, -0.5f, 0.30f, -0.25f, 0.50f, -0.05f);
    }

    // ---- What can be pressed -------------------------------------------------------------------------------------------

    private static final int SPOTS = 80;
    private final float[] spots = new float[SPOTS * 4];
    private int spotCount;
    private int pressed = -1;

    /** Marks kinds 0..99 as signs (100 + kind when pressed); other things count from 1000. */
    private void spot(int id, float x, float y, float r) {
        if (spotCount == SPOTS) return;
        int o = spotCount++ * 4;
        spots[o] = id < 100 ? 100 + id : id;
        spots[o + 1] = x;
        spots[o + 2] = y;
        spots[o + 3] = r;
    }

    private int find(float x, float y) {
        int best = -1;
        float near = 1;
        for (int i = 0; i < spotCount; i++) {
            float d = U.len(x - spots[i * 4 + 1], y - spots[i * 4 + 2]) / spots[i * 4 + 3];
            if (d < near) { near = d; best = (int) spots[i * 4]; }
        }
        return best;
    }

    // ---- Fingers ---------------------------------------------------------------------------------------------------

    private int finger = -1;
    private float downX, downY, nowX, nowY, moved, downAt;
    private float drag, flick;
    // The last few places, to tell how fast a flick was.
    private final float[] trail = new float[3 * 8];
    private int trails;
    private boolean castable;

    private void lift() {
        finger = -1;
        pressed = -1;
        if (pond != null) pond.you.release();
    }

    public synchronized void touch(int what, int id, float px, float py) {
        if (gl == null) return;
        float x = px / u, y = py / u;
        if (what == DOWN) {
            if (finger >= 0) return;
            finger = id;
            downX = nowX = x;
            downY = nowY = y;
            moved = 0;
            downAt = clock;
            trails = 0;
            flick = 0;
            pressed = find(x, y);
            if (pressed >= 0) {
                device.tick(0.15f);
                return;
            }
            if (at == WATER) downWater();
            return;
        }
        if (id != finger) return;
        if (what == MOVE) {
            float dx = x - nowX, dy = y - nowY;
            nowX = x;
            nowY = y;
            moved = Math.max(moved, U.len(x - downX, y - downY));
            int o = trails++ % 8 * 3;
            trail[o] = x;
            trail[o + 1] = y;
            trail[o + 2] = clock;
            if (pressed >= 0 && moved > 14) {
                boolean fixed = at == WATER;
                pressed = -1;
                if (fixed) return;
            }
            if (at == WATER) { if (pressed < 0 && pond.you.held) pond.you.drag(dx * u / wideZ, dy * u / wideZ); }
            else if (pressed < 0) {
                drag -= dy;
                flick = -dy;
            }
            return;
        }
        int hit = pressed;
        boolean tap = moved < 14 && what == UP;
        finger = -1;
        pressed = -1;
        if (hit >= 0) {
            if (what == UP) press(hit);
            return;
        }
        if (at == WATER) upWater(tap && clock - downAt < 0.35f, what == UP);
        else if (tap) tapped();
    }

    private void press(int id) {
        sound.play("tap", 0.5f, 1, 0);
        if (id == 100 + SOUND) {
            save.sound = sound.soundOn = !save.sound;
            store();
            sound.play("tap", 0.6f, 1.1f, 0);
        } else if (id == 100 + MUSIC) {
            save.music = sound.musicOn = !save.music;
            store();
        } else if (id == 100 + BACK) {
            if (at == PRINT) leavePrint();
            else map(false);
        } else if (id == 100 + GO) {
            // Now and then by way of the map, so that everybody sees how far down it goes and what waits there.
            if (at == PRINT) leavePrint();
            else if (pond.over == 1 && number + 1 < Journey.COUNT && number != 0 && number != 2 && !pond.water.contest()) start(number + 1);
            else map(false);
        } else if (id == 100 + AGAIN) start(number);
        else if (id == TO_ALBUM) go(ALBUM);
        else if (id == TO_BOX) go(BOX);
        else if (id >= NODE && id < NODE + Journey.COUNT) start(id - NODE);
        else if (id >= LURE && id < LURE + 10) {
            pond.choose(pond.you, id - LURE);
            sound.play("lure", 0.6f, 1, 0);
        } else if (id >= WEAR && id < WEAR + Gear.ALL.length) wear(id - WEAR);
        else if (id >= SEE && id < SEE + Kind.ALL.length) print(id - SEE);
    }

    private static final int TO_ALBUM = 1000, TO_BOX = 1001, NODE = 1100, LURE = 1200, WEAR = 1300, SEE = 1400;

    // ---- The map -----------------------------------------------------------------------------------------------------

    private final Pond home;
    /** What lies at the top edge of the screen, in units of the water; where it glides to. */
    private float scroll, aimAt = Float.NaN;
    private float z = 158;

    private static float nodeY(int i) { return 4.0f + i * 1.75f + (i / 6) * 1.9f; }

    private static float nodeX(int i) { return 3.4f + 1.55f * U.sin(i * 1.9f + 0.9f); }

    private float homeUp() { return 0.60f * h / z; }

    private float deepest() { return home.D + 0.4f - h / z; }

    private static float regionAt(float y) {
        for (int i = 5; i > 0; i--) {
            float edge = nodeY(i * 6) - 2.2f;
            if (y > edge) return Math.min(5, i - 1 + U.sat((y - edge) / 2 + 0.0f));
        }
        return 0;
    }

    private void map(boolean fresh) {
        go(MAP);
        z = Math.min(w / 6.8f, h / 14.9f);
        int n = save.next();
        home.you.sit();
        scroll = fresh ? -homeUp() : U.clamp(nodeY(number) - 0.5f * h / z, -homeUp(), deepest());
        aimAt = Float.NaN;
        if (!fresh && n != number) aimAt = U.clamp(nodeY(n) - 0.52f * h / z, -homeUp(), deepest());
        region = Journey.region(n);
        scene.open(home, 0);
        sound.music(Sound.CALM);
    }

    private void tapped() {
        if (at == MAP) {
            sound.play("tap", 0.4f, 1, 0);
            aimAt = U.clamp(nodeY(save.next()) - 0.52f * h / z, -homeUp(), deepest());
            if (U.abs(aimAt - scroll) > 6) sound.play("dive", 0.5f, 1, 0);
        } else if (at == PRINT && since > 0.5f) leavePrint();
    }

    private void stepMap(float dt) {
        z = Math.min(w / 6.8f, h / 14.9f);
        if (drag != 0 || finger >= 0 && moved > 14) {
            scroll += drag * u / z;
            drag = 0;
            aimAt = Float.NaN;
        } else if (!Float.isNaN(aimAt)) {
            float d = aimAt - scroll, v = U.clamp(d * 3.2f, -26, 26);
            scroll += v * dt;
            if (U.abs(d) < 0.01f) aimAt = Float.NaN;
        } else if (U.abs(flick) > 0.05f) {
            scroll += flick * u / z * dt * 60;
            flick *= 1 - U.ease(2.6f, dt);
        }
        scroll = U.clamp(scroll, -homeUp(), deepest());
        // The lure hangs at the next water.
        int n = save.next();
        Tackle t = home.you;
        t.wantSide(nodeX(0) + 0.4f);
        home.step(dt);
        t.x = nodeX(n);
        t.y = nodeY(n);
        scene.step(dt);
        if (U.hash((int) (clock * 60)) < 0.02f) scene.bubbles(6.8f * U.hash((int) (clock * 77)), scroll + h / z, 1);
    }

    private static final String[][] LEDGE = {{"reeds", "plume", "fern"}, {"grass", "ribbon", "grass"}, {"plume2", "fern", "plume2"}, {"fern", "grass", "plume"}, {"kelp", "bladder", "kelp"}, {"plume", "kelp", "fern"}};

    private void drawMap() {
        spotCount = 0;
        float ox = (w - 6.8f * z) / 2, oy = -scroll * z, low = scroll + h / z;
        scene.view(z, ox, oy, w);
        scene.deep(0);
        ledges(low);
        int n = save.next();
        boolean all = save.won[Journey.COUNT - 1];
        line(n, all, low);
        for (int i = 0; i < Journey.COUNT; i++) {
            if (i % 6 == 0 && nodeY(i) - 2 < low && nodeY(i) > scroll) {
                String name = Journey.REGIONS[i / 6];
                float half = Brush.width(name, 0.72f) / 2;
                b.tone(0.16f, 0.9f);
                for (int j = 0; j < 2; j++) for (float q = -half - 0.1f; q <= half + 0.15f; q += 0.3f) b.print("glow", 3.4f + q, nodeY(i) - 1.66f, 1.25f, 0.5f, 0.5f, 0, 1);
                b.tone(i <= n ? 1 : 0.62f, 1);
                b.text(name, 3.4f, nodeY(i) - 1.45f, 0.72f, 0.5f);
            }
            if (nodeY(i) > scroll - 1.5f && nodeY(i) < low + 1.5f) node(i, n, all, ox, oy);
        }
        scene.bubbles();
        if (scroll < 1.5f) scene.you(you);
        flat();
        // The title hangs in the sky over the boat.
        float sky = (oy) / u, size = Math.min(300, wide * 0.75f), ty = sky - 0.60f * tall + top / u + 26;
        if (ty > -size) {
            float room = 0.60f * tall - top / u - 26 - 2.7f * z / u;
            size = Math.min(size, room * 1.234f);
            b.tone(1, 1);
            b.print("title", wide / 2, ty + Math.max(0, room - size / 1.234f) * 0.4f, size / 1.234f, 0.5f, 0, 0, 1);
            b.plain();
        }
        if (sky > 0) {
            sign(SOUND, wide - 30, sky - 26, 15, save.sound);
            sign(MUSIC, wide - 68, sky - 26, 15, save.music);
        }
        // Album and tackle box stay in reach.
        float y = tall - bottom / u - 44;
        corner(TO_ALBUM, 50, y);
        corner(TO_BOX, wide - 50, y);
        spotsNear(ox, oy);
    }

    private void spotsNear(float ox, float oy) {
        // Signs lie over the waters.
        for (int i = 0; i < spotCount; i++) if (spots[i * 4] >= NODE && spots[i * 4] < LURE && spots[i * 4 + 2] > tall - bottom / u - 84 && U.abs(spots[i * 4 + 1] - wide / 2) > wide / 2 - 96) spots[i * 4 + 3] = 1;
    }

    private void corner(int id, float x, float y) {
        float r = pressed == id ? 32 : 35;
        b.tone(0.10f, 0.6f);
        b.print("dot", x, y, r * 2.1f, 0.5f, 0.5f, 0, 1);
        b.tone(1, 1);
        loop(x, y, r, id - 1.2f, id + 5.5f, 1.9f, 0.022f);
        if (id == TO_ALBUM) {
            // Two prints, one over the other.
            for (int i = 0; i < 2; i++) {
                float a = i == 0 ? -0.16f : 0.07f, cx = x + (i == 0 ? -3 : 2), cy = y + (i == 0 ? -4 : 3);
                float c = U.cos(a), s = U.sin(a), p = 20, q = 13;
                b.tone(i == 0 ? 0.6f : 0.85f, 1);
                b.line(cx - p * c + q * s, cy - p * s - q * c, cx + p * c + q * s, cy + p * s - q * c, 1.2f);
                b.line(cx - p * c - q * s, cy - p * s + q * c, cx + p * c - q * s, cy + p * s + q * c, 1.2f);
                b.line(cx - p * c + q * s, cy - p * s - q * c, cx - p * c - q * s, cy - p * s + q * c, 1.2f);
                b.line(cx + p * c + q * s, cy + p * s - q * c, cx + p * c - q * s, cy + p * s + q * c, 1.2f);
            }
            b.tone(1, 1);
            b.print("t_perch", x + 2, y + 3, 16, 0.5f, 0.5f, 0.07f, 1);
        } else {
            b.print(you.hat, x, y + 3, 34, 0.5f, 0.6f, -0.05f, 1);
        }
        b.plain();
        spot(id, x, y, 44);
    }

    private void ledges(float low) {
        for (int i = 0; i < 46; i++) {
            float y = 3.0f + i * 1.72f, side = i % 2 == 0 ? 0 : 1;
            if (y < scroll - 0.8f || y - 3.4f > low || y > home.D - 1) continue;
            int r = Math.min(5, (int) (regionAt(y) + 0.5f));
            float x = side == 0 ? -0.05f : 6.85f, lean = side == 0 ? 1 : -1, big = 1.7f + 1.3f * U.hash(i * 7);
            b.tone(0.62f, 0.85f);
            b.plant(LEDGE[r][i % 3], x + lean * 0.35f, y - 0.25f, big, lean, 0.16f * lean + 0.10f, clock * 0.7f + i);
            b.tone(0.52f, 1);
            b.print(r == 1 || r == 3 ? "roots" : r == 5 ? "ruin" : "rock", x, y + 0.35f, r == 5 ? 1.5f : 1.1f, 0.5f, 1, 0, lean);
        }
        b.tone(0.6f, 0.9f);
        for (float x = 0; x < 6.8f; x += 4.1f) b.print("shells", x, home.bed(x + 1.7f) + 0.55f, 0.72f, 0, 1, 0, 1);
        b.plain();
    }

    private void line(int n, boolean all, float low) {
        // From the rod's tip through every water that is won, down to the next.
        float px = home.you.tipX, py = home.you.tipY;
        for (int i = 0; i < Journey.COUNT; i++) {
            float x = nodeX(i), y = nodeY(i);
            if (y > scroll - 0.5f && py < low + 0.5f) {
                int m = 14;
                for (int k = 0; k < m; k++) {
                    float t = k / (m - 1f), e = t * t * (3 - 2 * t);
                    pts[k * 3] = U.mix(px, x, e) + 0.03f * U.sin(clock * 1.3f + i + t * 5) * U.sin(t * U.PI);
                    pts[k * 3 + 1] = U.mix(py, y, t);
                    pts[k * 3 + 2] = i <= n ? 0.022f : 0.013f;
                }
                b.tone(i <= n ? 1 : 0.55f, i <= n ? 0.9f : 0.5f);
                b.strip("stroke", pts, m, 1, 1);
            }
            px = x;
            py = y;
        }
        b.plain();
    }

    private void node(int i, int n, boolean all, float ox, float oy) {
        float x = nodeX(i), y = nodeY(i), beat = i == n && !all ? 1 : 0;
        boolean won = save.won[i], open = i <= n;
        float g = open ? 1 : 0.62f, c = open ? 1 : 0.8f;
        if (beat > 0) {
            b.tone(1, 0.42f + 0.16f * U.sin(clock * 3));
            b.print("glow", x, y + 0.1f, 3.5f, 0.5f, 0.5f, 0, 1);
        }
        // A clear patch, so that nothing shines through.
        b.tone(0.12f, 0.75f);
        b.print("glow", x, y, 1.9f, 0.5f, 0.5f, 0, 1);
        b.tone(1, 1);
        Water q = waters[i] == null ? waters[i] = Journey.water(i, 0) : waters[i];
        if (q.contest()) {
            Person.Look r = Journey.RIVALS[Journey.region(i)];
            float nod = 0.05f * U.sin(clock * 1.1f + i);
            b.tone(open ? 0.35f : 0.2f, 0.9f);
            b.print("dot", x, y, 1.9f, 0.5f, 0.5f, 0, 1);
            b.tone(g, 1);
            loop(x, y, 0.95f, 0.4f, 6.9f, 0.035f, 0.02f);
            scene.people[1].head(r, x - 0.05f, y + 0.42f, 1.12f, 1, nod, open ? 1 : 0.62f);
        } else {
            int m = 0;
            for (int[] a : q.want) m += a[1];
            int k = 0;
            for (int[] a : q.want) for (int j = 0; j < a[1]; j++, k++) {
                float size = m == 1 ? 1.15f : m == 2 ? 0.86f : 0.70f, big = size * (0.80f + 0.12f * Kind.ALL[a[0]].size);
                float fx = m == 1 ? 0 : k % 2 == 0 ? -0.42f : 0.42f, fy = m == 1 ? 0 : (k - (m - 1) / 2f) * 0.50f;
                b.tone(won ? 1.1f : g, c);
                b.print("t_" + Kind.ALL[a[0]].name.toLowerCase(java.util.Locale.ROOT), x + fx, y + fy + 0.03f * U.sin(clock * 1.7f + i + k), big, 0.5f, 0.5f, 0.05f * U.sin(clock * 1.2f + i * 2 + k), k % 2 == 0 ? 1 : -1);
            }
        }
        if (won) {
            // Hooks through it: done, and how well. The pale ones are still to be earned.
            for (int k = 0; k < 3; k++) {
                boolean has = k < Math.max(1, save.marks[i]);
                b.tone(has ? 1 : 0.75f, has ? 1 : 0.65f);
                hook(x + (x < 3.4f ? -1.15f : 1.15f), y - 0.62f + k * 0.56f, 0.17f, has ? 0.035f : 0.022f, 1);
            }
        } else if (beat > 0) scene.bait(Lure.WORM, x + (x < 3.4f ? -1.2f : 1.2f), y - 0.3f, 0, clock, 0, 1);
        int p = Journey.PRIZE[i];
        if (p >= 0) {
            float px = x < 3.4f ? x + 2.45f : x - 2.45f;
            b.tone(0.10f, 0.6f);
            b.print("glow", px, y, 1.5f, 0.5f, 0.5f, 0, 1);
            b.tone(open ? 0.8f : 0.45f, 0.8f);
            gear(Gear.ALL[p], px, y, 0.52f, won ? 1.05f : open ? 0.85f : 0.48f, won ? 1 : 0.85f);
        }
        b.plain();
        if (open) spot(NODE + i, (x * z + ox) / u, (y * z + oy) / u, Math.max(50, 1.05f * z / u));
    }

    private final Water[] waters = new Water[Journey.COUNT];

    /** A thing to win, about r to each side. */
    private void gear(Gear g, float x, float y, float r, float gain, float cover) {
        b.tone(gain, cover);
        switch (g.type) {
            case Gear.HAT: b.print(g.print, x, y + r * 0.3f, r * 1.9f, 0.5f, 0.62f, 0, 1); break;
            case Gear.CLOTHES: {
                String arm = "upper_" + (g.print.equals("knit") ? "knit" : g.print.equals("oil") ? "weave" : "fine");
                b.tone(gain * 0.82f, cover);
                b.print(arm, x - r * 0.26f, y - r * 0.56f, r * 0.66f, 0.17f, 0.5f, 1.95f, 1);
                b.print(arm, x + r * 0.26f, y - r * 0.56f, r * 0.66f, 0.17f, 0.5f, 1.19f, 1);
                b.tone(gain, cover);
                b.print("torso_" + g.print, x, y, r * 1.9f, 0.5f, 0.5f, 0, 1);
                break;
            }
            case Gear.BOAT: {
                Assets.Print p = Assets.get(g.print);
                b.print(p, x, y, r * 2.3f * p.h / p.w, 0.5f, 0.5f, 0, 1);
                break;
            }
            case Gear.ROD:
                for (int i = 0; i < 12; i++) {
                    float t = i / 11f;
                    pts[i * 3] = x + r * U.mix(-0.95f, 0.85f, t);
                    pts[i * 3 + 1] = y + r * (0.75f - 1.45f * t + 0.45f * t * t * t);
                    pts[i * 3 + 2] = r * 0.11f * (1 - 0.6f * t);
                }
                b.strip(g.print, pts, 12, 1, 1);
                break;
            default:
                reel(x, y, r, g.worth, gain, cover);
        }
        b.plain();
    }

    /** Stronger reels are larger and hold thicker line. */
    private void reel(float x, float y, float r, float worth, float gain, float cover) {
        float s = r * (0.52f + 0.95f * (worth - 1));
        b.tone(0.22f, cover);
        b.print("dot", x, y, s * 2, 0.5f, 0.5f, 0, 1);
        b.tone(gain, cover);
        float half = r * (0.035f + 0.12f * (worth - 1));
        for (int i = 0; i < 3; i++) loop(x, y, s * (0.96f - 0.22f * i), i, i + 6.4f, half, 0.012f);
        for (int i = 0; i < 5; i++) {
            float a = i * 1.257f + 0.3f;
            b.line(x, y, x + s * 0.5f * U.cos(a), y + s * 0.5f * U.sin(a), half);
        }
        b.line(x + s * 0.3f, y, x + s * 1.15f, y - s * 0.35f, half * 1.3f);
        b.print("dot", x + s * 1.15f, y - s * 0.35f, s * 0.42f, 0.5f, 0.5f, 0, 1);
    }

    // ---- On the water ------------------------------------------------------------------------------------------------

    private float zx, zy;
    /** Shown hints fade in and out. */
    private String hint = "";
    private float hintA, hintX, hintY;
    private int early;
    private boolean hintLow;
    private float[] shown = new float[8];
    private int newKind = -1;
    private final java.util.ArrayDeque<Integer> fresh = new java.util.ArrayDeque<Integer>();
    /** The other side's last fish is on the hook, and yours are all in. */
    private boolean theirs, beneath;
    private float rush, tilt, flash, lost, idle, caught;
    private final float[] flyT = new float[2];

    public synchronized void start(int water) {
        go(WATER);
        number = water;
        region = Journey.region(water);
        frameWater();
        pond = new Pond(Journey.water(water, 0), units);
        pond.you.power = save.power();
        pond.you.line = save.line();
        rival = pond.water.contest() ? new Rival(pond.tackle[1], pond.water.rival, pond.W) : null;
        looks = new Person.Look[]{you, pond.water.contest() ? Journey.RIVALS[region] : you};
        scene.open(pond, region);
        for (int k = 0; k < Kind.ALL.length; k++) {
            boolean here = false;
            for (int[] f : pond.water.fish) here |= f[0] == k;
            if (here) b.ready(k);
            else b.drop(k);
        }
        hint = "";
        hintA = rush = tilt = flash = lost = idle = caught = hideT = nextT = 0;
        early = 0;
        java.util.Arrays.fill(upT, 0);
        fresh.clear();
        save.begun = true;
        sound.music(Sound.PLAY);
        sound.play("start", 0.5f, 1, 0);
    }

    private float units = 6.8f;

    private void frameWater() {
        z = Math.min(w / 6.8f, h / 14.9f);
        units = Math.min(10, w / z);
        if (pond != null && at == WATER && pond.time > 0) z = Math.min(z, w / pond.W);
        float width = pond != null && at == WATER && pond.time > 0 ? pond.W : units;
        zx = (w - width * z) / 2;
        // Room for the sky above and the lures below, whatever the shape of the screen.
        float free = h - 14.0f * z;
        zy = 3.9f * z + U.clamp(free * 0.4f, 0, 1.2f * z);
        wideZ = z;
        wideX = zx;
        wideY = zy;
        near = 0;
        camX = camY = 0;
    }

    /** The whole water, and how near the camera has come to a fight. */
    private float wideZ, wideX, wideY, near, camX, camY;

    /** In a fight it moves in on the fish, as long as the tip of the rod stays in the picture. */
    private void camera(float dt) {
        Tackle t = theirs ? pond.tackle[1] : pond.you;
        Fish f = t.fish;
        boolean close = t.state == Tackle.FIGHT && f != null && f.vigour > 0 && pond.over == 0;
        near += ((close ? 1 : 0) - near) * U.ease(close ? 3.2f : 2.6f, dt);
        if (near < 0.002f) near = 0;
        if (close) {
            float reach = 1.1f + 0.75f * f.size(), top = Math.min(t.tipY - 0.7f, f.y - reach - 0.6f), low = f.y + reach + 0.9f, left = Math.min(t.tipX, f.x) - reach, right = Math.max(t.tipX, f.x) + reach;
            // The angler stays in the picture.
            if (t.who == 0) left = Math.min(left, t.seatX - 0.95f);
            else right = Math.max(right, t.seatX + 0.95f);
            if (pond.water.on == Water.JETTY) { left = 0; top = Math.min(top, -3.2f); }
            float most = pond.water.contest() ? wide > 0.6f * tall ? 1.1f : 1.3f : 1.65f, zoom = U.clamp(Math.min(w / (right - left), h / Math.max(1, low - top + 1.6f)) / wideZ, 1, most);
            float cx = (left + right) / 2, cy = (top + low) / 2;
            if (near < 0.05f) { camX = cx; camY = cy; camZ = zoom; }
            camX += (cx - camX) * U.ease(3, dt);
            camY += (cy - camY) * U.ease(3, dt);
            camZ += (zoom - camZ) * U.ease(2, dt);
        }
        z = wideZ * (1 + (camZ - 1) * near);
        // Never past the edges of the whole view.
        float k = z / wideZ, x = w / 2f - camX * z, y = h / 2f - camY * z;
        zx = U.mix(wideX, x, near);
        zy = U.mix(wideY, y, near);
        zx = U.clamp(zx, w - (w - wideX) * k, wideX * k);
        zy = U.clamp(zy, h - (h - wideY) * k, wideY * k);
    }

    private float camZ = 1;

    private float unitX(float x) { return (x * u - zx) / z; }

    private float unitY(float y) { return (y * u - zy) / z; }

    private float paperX(float x) { return (x * z + zx) / u; }

    private float paperY(float y) { return (y * z + zy) / u; }

    private void downWater() {
        Tackle t = pond.you;
        castable = t.state == Tackle.READY;
        if (castable && !fresh.isEmpty()) {
            // The print of the last catch comes before the next cast, not in the middle of another fight.
            finger = -1;
            print(fresh.poll());
            return;
        }
        if (t.state == Tackle.FLYING) pond.brake(t);
        boolean bite = t.state == Tackle.BITE;
        t.press();
        if (bite) {
            // Any touch strikes.
            t.drag(0, -0.5f);
            t.press();
        }
    }

    /** A tap while a fish comes aboard: where the next cast goes, and how long it is still wanted. */
    private float nextX, nextT;

    private void upWater(boolean tap, boolean real) {
        Tackle t = pond.you;
        t.release();
        if (!real || pond.over != 0) return;
        float x = unitX(nowX);
        if (t.state == Tackle.READY && castable) {
            if (tap || moved < 14) pond.castTo(t, x);
            else {
                // How fast the finger left the glass.
                float vx = 0, vy = 0;
                int n = Math.min(trails, 8);
                for (int i = 1; i <= n; i++) {
                    int o = ((trails - i) % 8 + 8) % 8 * 3;
                    if (clock - trail[o + 2] > 0.11f) break;
                    float dt = Math.max(0.016f, clock - trail[o + 2] + 0.008f);
                    vx = (nowX - trail[o]) * u / z / dt;
                    vy = (nowY - trail[o + 1]) * u / z / dt;
                }
                pond.cast(t, U.abs(vx) + U.abs(vy) < 0.5f ? nowX - downX : vx, vy);
            }
        } else if (t.state == Tackle.LANDING && tap) {
            // Ahead of its time: the cast follows as soon as the fish is aboard.
            nextX = x;
            nextT = 1.6f;
        } else if (t.state == Tackle.WATER && tap) {
            if (U.abs(x - t.x) > 1.5f) pond.castTo(t, x);
            else t.drag(0, -0.45f);
        }
    }

    private void stepWater(float dt) {
        Pond p = pond;
        Tackle t = p.you;
        // A leap hangs in the air a little.
        boolean air = t.state == Tackle.FIGHT && t.fish != null && t.fish.airborne;
        // The first bolts of all wait for the finger.
        boolean wait = teach();
        slow += ((wait ? 0.07f : air ? 0.62f : 1) - slow) * U.ease(wait ? 14 : 7, dt);
        taught = wait ? taught + dt : 0;
        // Out of hooks: the wait for the other's last cast is short, but its fight is there to be seen.
        boolean done = p.water.contest() && t.lures <= 0 && !t.busy() && t.state != Tackle.BITE && p.over == 0;
        if (p.over != 0) rush = 0;
        theirs = done && p.tackle[1].busy() && p.tackle[1].fish != null;
        rush += ((done && t.state != Tackle.BROKEN ? theirs ? p.total(1) + p.tackle[1].fish.weight() < p.total(0) ? 0.3f : 0.09f : 0.8f : 0) - rush) * U.ease(theirs ? 14 : 3, dt);
        float d = dt * slow * (1 + 11 * rush);
        for (float left = d; left > 0; left -= 1 / 60f) {
            float s = Math.min(left, 1 / 60f);
            if (rival != null && p.over == 0) rival.play(p, s);
            p.step(s);
        }
        scene.step(dt * slow);
        camera(dt * Math.max(0.5f, slow));
        events();
        if (nextT > 0) {
            nextT -= dt;
            if (p.over != 0 || !fresh.isEmpty()) nextT = 0;
            else if (t.state == Tackle.READY) {
                nextT = 0;
                p.castTo(t, nextX);
            }
        }
        idle = finger >= 0 || t.state != Tackle.READY ? 0 : idle + dt;
        flash = Math.max(0, flash - dt * 2);
        saidT = Math.max(0, saidT - dt * 1.1f);
        hideT = p.over != 0 ? 0 : Math.max(0, hideT - dt);
        // The next bolt is coming: no word from before may hold the hand back.
        if (said.equals("Too early") && t.fish != null && p.open(t.fish)) saidT = 0;
        for (int i = 0; i < 2; i++) heavier[i] = Math.max(0, heavier[i] - dt * 1.2f);
        lost = Math.max(0, lost - dt * 1.2f);
        caught = Math.max(0, caught - dt * 1.4f);
        for (int i = 0; i < 4; i++) {
            if (upT[i] > 0 && upT[i] <= dt && upPlace[i] >= 0) { caught = 1; popped = upPlace[i]; }
            if (upT[i] > 0 && back(i)) {
                float was = BACK_IN - upT[i];
                if (was < dives(i) && was + dt >= dives(i)) {
                    sound.play("splash", 0.6f, 1, 0);
                    scene.splash(backX(i, 1), 0.8f);
                    scene.bubbles(backX(i, 1), 0.5f, 6);
                }
            }
            upT[i] = Math.max(0, upT[i] - dt);
        }
        if (p.water.contest()) tilt += (U.clamp((p.total(0) - p.total(1)) * 0.05f, -dip(), dip()) - tilt) * U.ease(3, dt);
        sound.work(p, dt);
        sound.lively(t.state == Tackle.FIGHT ? 0.45f + 0.5f * U.sat(t.tension) : t.state == Tackle.BITE ? 0.4f : p.over != 0 ? 0 : 0.14f);
        hints(dt);
        if (!fresh.isEmpty() && t.state == Tackle.READY && caught <= 0.2f && !flying()) print(fresh.poll());
        else if (p.over != 0 && p.overT > 1.3f && fresh.isEmpty()) finish();
    }

    private void events() {
        Pond p = pond;
        for (int i = 0; i < p.events; i++) {
            int e = p.event[i], who = p.eventWho[i];
            float x = p.eventX[i], y = p.eventY[i], pan = U.clamp(x / p.W * 1.2f - 0.6f, -0.6f, 0.6f), v = who == 0 ? 1 : 0.45f;
            switch (e) {
                case Pond.THROW: sound.play("cast", 0.5f * v, 1, pan); break;
                case Pond.PLOP:
                    sound.play("plop", 0.6f * v, 1, pan);
                    scene.splash(x, 0.05f);
                    break;
                case Pond.NOTICE: if (who == 0) sound.play("notice", 0.16f, 1, pan); break;
                case Pond.STARTLE: if (who == 0) sound.play("swish", 0.35f, 1.1f, pan); break;
                case Pond.BITE:
                    sound.play("bite", 0.8f * v, 1, pan);
                    scene.bubbles(x, y, 6);
                    if (who == 0) {
                        flash = 1;
                        device.tick(1);
                    }
                    break;
                case Pond.HOOK:
                    sound.play("hook", 0.7f * v, 1, pan);
                    scene.bubbles(x, y, 8);
                    if (who == 0) device.tick(0.7f);
                    break;
                case Pond.MISS: sound.play("swish", 0.5f * v, 0.8f, pan); break;
                case Pond.RUN: if (who == 0) sound.play("swish", 0.28f, 0.7f, pan); break;
                case Pond.LEAP:
                    sound.play("leap", 0.6f * v, 1, pan);
                    scene.splash(x, 0.6f);
                    break;
                case Pond.FALL:
                    sound.play("splash", 0.8f * v, 1, pan);
                    scene.splash(x, 1);
                    break;
                case Pond.TIRED: if (who == 0) sound.play("tired", 0.5f, 1, pan); break;
                case Pond.STOLEN:
                    sound.play("bite", 1, 0.7f, pan);
                    scene.bubbles(x, y, 16);
                    if (who == 0) device.tick(1);
                    break;
                case Pond.TURN:
                    // Every turn in a row sounds a step higher.
                    sound.play("hook", 0.8f * v, 1 + 0.09f * Math.min(6, p.tackle[who].streak - 1), pan);
                    sound.play("swish", 0.5f * v, 1.2f, pan);
                    scene.bubbles(x, y, who == 0 ? 16 : 6);
                    if (who == 0) {
                        slow = 0.25f;
                        turns++;
                        if (p.you.quick && (number > 0 || turns > 3)) say("Quick!", x, y);
                        device.tick(1);
                    }
                    break;
                case Pond.MISSED:
                    sound.play("strain", 0.6f * v, 1.1f, pan);
                    if (who == 0) {
                        device.tick(0.6f);
                        say(p.you.wrong ? "Wrong way" : "Too late", x, y);
                    }
                    break;
                case Pond.HELD:
                    sound.play("hook", 0.75f * v, 0.8f, pan);
                    sound.play("strain", 0.5f * v, 1.2f, pan);
                    scene.bubbles(x, y, 18);
                    if (who == 0) {
                        device.tick(0.9f);
                        say("Held!", x, y);
                    }
                    break;
                case Pond.FORCED:
                    sound.play("strain", 0.7f * v, 1, pan);
                    if (who == 0) {
                        device.tick(0.9f);
                        say("Too strong!", x, y);
                    }
                    break;
                case Pond.SLACK: if (who == 0) say("Slack line", x, y); break;
                case Pond.LOOSE: sound.play("swish", 0.7f * v, 0.8f, pan); break;
                case Pond.SPENT:
                    scene.bubbles(x, y, 12);
                    if (who == 0) {
                        device.tick(0.5f);
                        say("Worn down!", x, y);
                    }
                    break;
                case Pond.TANGLED:
                    sound.play("strain", 0.7f * v, 0.9f, pan);
                    scene.bubbles(x, y, 20);
                    if (who == 0) {
                        device.tick(0.9f);
                        say(p.you.rub() == 1 ? "In the roots" : "In the weeds", x, y);
                    }
                    break;
                case Pond.SCARED: if (number > 2 && number < 12) shy(p); break;
                case Pond.EARLY:
                    // It costs nothing: said a few times, and never over a word that matters more.
                    if (who == 0 && saidT <= 0.1f && early++ < 3) say("Too early", x, y);
                    break;
                case Pond.SHAKEN:
                    sound.play("hook", 0.6f * v, 0.8f, pan);
                    scene.bubbles(x, y, 14);
                    if (who == 0) {
                        device.tick(0.7f);
                        say("Again!", x, y);
                    }
                    break;
                case Pond.SNAP:
                case Pond.SNIP:
                    sound.play(e == Pond.SNIP ? "snip" : "snap", 0.9f * v, 1, pan);
                    scene.snapped(who, x, y);
                    if (who == 0) {
                        lost = 1;
                        say(e == Pond.SNIP ? "Cut!" : broke(), x, y);
                        saidT = 1.5f;
                        device.tick(1);
                    }
                    break;
                case Pond.LAND:
                    sound.play("land", 0.75f * v, 1, pan);
                    if (y > -0.5f || true) scene.splash(x, 0.35f);
                    if (who == 0 && p.water.contest()) caught = 1;
                    if (p.water.contest()) heavier[who] = 1;
                    break;
                case Pond.WIN: sound.play(p.over == 2 ? "draw" : "win", 0.75f, 1, 0); break;
                case Pond.LOSE: sound.play("lose", 0.6f, 1, 0); break;
                default:
            }
        }
        p.events = 0;
        for (Fish f : p.fish) if (f.state == Fish.LANDED && f.t == 0) {
            f.t = 1;
            int i = flown++ % 4;
            upT[i] = !p.water.contest() && f.place < 0 ? BACK_IN : 0.55f;
            upX[i] = f.x;
            upY[i] = f.y;
            upKind[i] = kind(f);
            upWho[i] = f.by;
            upPlace[i] = p.water.contest() ? -1 : f.place;
        }
        // What has just come aboard goes into the album.
        for (Fish f : p.fish) if (f.state == Fish.LANDED && f.by == 0 && f.train != -7) {
            f.train = -7;
            int k = kind(f);
            if (save.count[k]++ == 0) fresh.add(k);
            save.best[k] = Math.max(save.best[k], f.scale);
            store();
        }
    }

    private static int kind(Fish f) {
        for (int i = 0; i < Kind.ALL.length; i++) if (Kind.ALL[i] == f.kind) return i;
        return 0;
    }

    /** Two or three words, only while something is new and the water not yet won. */
    private void hints(float dt) {
        Pond p = pond;
        Tackle t = p.you;
        String s = "";
        float x = t.x, y = t.y + 1.7f;
        int n = number;
        if (!save.won[n] && p.over == 0 && p.water.contest() && n < 12 && (p.time < 4.5f && t.state == Tackle.READY || p.time < 3)) {
            s = "Heaviest catch wins";
            x = p.W * 0.5f;
            y = 1.0f;
        } else if (!save.won[n] && p.over == 0) {
            Fish f = t.fish, near = null;
            for (Fish o : p.fish) if (o.by == 0 && (o.state == Fish.CURIOUS || o.state == Fish.LUNGE) && U.len(o.noseX() - t.x, o.noseY() - t.y) < 1.5f) near = o;
            switch (t.state) {
                case Tackle.READY:
                    if (p.water.contest() && t.lures <= 0) {
                        if (idle > 0.3f && !theirs) s = p.tackle[1].lures > 1 ? "Last casts" : "Last cast";
                        x = p.tackle[1].seatX;
                        y = 2.2f;
                    } else if (fresh.isEmpty() && (n < 3 && idle > 0.6f || idle > 7)) {
                        s = "Tap the water";
                        x = p.W * 0.62f;
                        y = 2.2f;
                    }
                    if (n == 4 && idle > 1.2f && p.tackle[0].lures == 3 && p.time < 12) {
                        s = "Pick a lure";
                        x = p.W * 0.5f;
                        y = p.D - 1.1f;
                    }
                    break;
                case Tackle.WATER:
                    if (near != null && n < 4) s = near.state == Fish.LUNGE ? "" : "Wait";
                    else if (n < 4 && t.t > 1.8f && near == null) s = "Drag to move it";
                    // Never over the lure or the fish that comes for it.
                    if (t.y > p.D - 3.4f || near != null && near.y > t.y + 0.4f) y = t.y - 1.9f;
                    break;
                case Tackle.BITE:
                    if (n < 4) s = "Pull up!";
                    else if (n == 24 && t.trains < 2 && t.t < 2.5f) s = "Wait for more";
                    else if (n == 24) s = "Pull up!";
                    if (t.y > p.D - 3.4f) y = t.y - 1.9f;
                    break;
                case Tackle.FIGHT:
                    if (f == null) break;
                    x = f.x;
                    y = beyond(f);
                    if (f.airborne && n < 12 && pond.open(f)) {
                        s = "Swipe down!";
                        y = 2.4f;
                    }
                    else if (f.strong && (n < 18 || t.forced + t.tangled > 0) && (p.open(f) || f.answered && f.move != 'r')) s = f.refuge ? p.open(f) ? "Hold it!" : "" : "Let it run";
                    else if (f.comes && n < 12 && p.open(f)) s = "Slack! Reel up";
                    else if (n < 3 && p.open(f)) s = "Swipe against it!";
                    break;
                default:
            }
        }
        // When the rings change sides the words fade over, too.
        boolean low = t.state == Tackle.FIGHT && t.fish != null && y > t.fish.y, same = s.equals(hint) && low == hintLow;
        if (same && s.length() > 0) hintA = Math.min(1, hintA + dt * 5);
        else {
            hintA -= dt * 5;
            if (hintA <= 0) {
                hint = s;
                hintA = 0;
                hintX = x;
                hintY = y;
                hintLow = low;
            }
        }
        if (same) {
            float follow = U.ease(t.state == Tackle.FIGHT ? 18 : 6, dt);
            hintX += (x - hintX) * follow;
            hintY += (y - hintY) * follow;
        }
    }

    /** How the last swipe went, in a word that rises from the fish. */
    private String said = "";
    private float saidX, saidY, saidT;

    /** What broke the line: the mistake just made, or all the wear from before. */
    private String broke() {
        if (saidT > 0) {
            if (said.equals("Too strong!")) return "Too strong, it broke";
            if (said.equals("Wrong way")) return "Wrong way, it broke";
            if (said.equals("Too late")) return "Too late, it broke";
            if (said.startsWith("In the")) return "Tangled, it broke";
        }
        return "The worn line broke";
    }

    private void say(String s, float x, float y) {
        said = s;
        saidX = x;
        saidY = U.clamp(y - 1.4f, 0.8f, pond.D);
        saidT = 1;
    }

    /** One of the fish that were just frightened, and how long the word beside it still stays. */
    private Fish hider;
    private float hideT;

    private void shy(Pond p) {
        hider = null;
        Fish by = p.you.fish;
        for (Fish f : p.fish) if (f.wary && f.free() && f.state == Fish.FLEE && by != null && (hider == null || U.abs(f.x - by.x) > U.abs(hider.x - by.x))) hider = f;
        hideT = 2.4f;
    }

    /** Beside the fish that hide, and out of the way of what is said about the fight. */
    private void hiding(Tackle t) {
        if (hider == null || hideT <= 0 || hideT > 1.9f || t.state != Tackle.FIGHT || hider.state != Fish.FLEE) return;
        String s = "Scared off";
        float half = Brush.width(s, 22) / 2 + 10, x = U.clamp(paperX(hider.x), half + 10, wide - half - 10), y = paperY(hider.y) + 46;
        if (t.state == Tackle.FIGHT && t.fish != null && U.abs(paperY(t.fish.y) - y) < 105 && U.abs(paperX(t.fish.x) - x) < half + 85) return;
        word(s, x, y, 22, U.sat(hideT * 3) * U.sat((1.9f - hideT) * 5));
    }

    /** The far side of the rings: words there cover neither them nor the fish. */
    private float beyond(Fish f) {
        float a = scene.ringTo;
        // Not over the boat either: then it goes below the fish.
        if (a < 0 && f.y + a < 0.95f) return f.y - a + 0.27f;
        return f.y + a + (a < 0 ? -0.42f : 0.54f);
    }

    /** The place nearest to x where a word leaves the line free. */
    private float clear(Tackle t, float x, float y, float half) {
        float at = U.clamp(paperX(x), half + 10, wide - half - 10);
        if (t.state != Tackle.FIGHT || y > t.y + 0.1f) return at;
        float line = paperX(t.tipX + (t.x - t.tipX) * U.sat((y - t.tipY) / Math.max(0.1f, t.y - t.tipY))), side = at < line ? -1 : 1;
        if (line + side * 2 * half < 10 || line + side * 2 * half > wide - 10) side = -side;
        return U.abs(at - line) >= half ? at : line + side * half;
    }

    private final float[] heavier = new float[2];

    /** How far the scales lean: less where the anglers sit close below. */
    private float dip() { return wide > 0.6f * tall ? 0.10f : wide > 0.52f * tall ? 0.05f : 0.30f; }

    private static String kilos(float w) {
        int t = Math.round(w * 10);
        if (t == 0) return "0 kg";
        return t / 10 + "." + t % 10 + " kg";
    }

    private int turns;
    private float taught;

    /** In the first water time all but stops until the first three bolts have been answered. */
    private boolean teach() {
        Tackle t = pond.you;
        return number == 0 && turns < 3 && t.state == Tackle.FIGHT && t.fish != null && pond.open(t.fish) && t.fish.moveT > 0.6f * pond.tell(t.fish) && taught < 6;
    }

    /** A stroke of the finger, drawn away from where the fish will bolt. */
    private void stroke() {
        Tackle t = pond.you;
        Fish f = t.fish;
        if (number > 1 || turns >= 5 || t.state != Tackle.FIGHT || f == null || !pond.open(f) || f.feint) return;
        float a = clock * 1.1f, r = z / u;
        a -= (int) a;
        float from = 0.35f, to = from + 1.7f * U.step(0, 0.7f, a), on = U.sat(a * 6) * U.sat((1 - a) * 4), x = paperX(f.x), y = paperY(f.y), nx = -f.runY, ny = f.runX;
        float gx = f.comes ? 0 : f.runX, gy = f.comes ? 1 : f.runY;
        for (int i = 0; i < 12; i++) {
            float k = i / 11f, d = U.mix(from, to, k) * r * 1.2f, bow = 0.10f * r * U.sin(U.PI * k);
            pts[i * 3] = x - gx * d + nx * bow;
            pts[i * 3 + 1] = y - gy * d + ny * bow;
            pts[i * 3 + 2] = r * (0.02f + 0.11f * k);
        }
        b.tone(1.2f, 0.9f * on);
        b.strip("stroke", pts, 12, 0.1f, 1);
        b.print("dot", pts[33], pts[34], r * 0.5f, 0.5f, 0.5f, 0, 1);
        b.plain();
    }

    /** What the other side's last fish weighs, while it is on the line. */
    private void weigh() {
        Tackle t = pond.tackle[pond.tackle.length - 1];
        if (!theirs || pond.over != 0 || t.fish == null) return;
        Fish f = t.fish;
        String s = kilos(f.weight());
        float half = Brush.width(s, 28) / 2 + 12, y = f.y - 0.5f - 0.4f * f.size();
        // Near the surface it hangs below, and it does not hop back at once.
        beneath = y < (beneath ? 1.8f : 1.0f);
        if (beneath) y = f.y + 0.9f + 0.4f * f.size();
        word(s, U.clamp(paperX(f.x), half, wide - half), paperY(y), 28, 1);
    }

    private void drawWater() {
        spotCount = 0;
        Pond p = pond;
        Tackle t = p.you;
        scene.view(z, zx, zy, w);
        scene.draw(looks);
        flat();
        finger();
        if (p.water.contest()) balance();
        else wanted();
        flights();
        weigh();
        stroke();
        sign(BACK, 30, top / u + 26, 16, true);
        lures();
        if (t.state == Tackle.LANDING) saidT = 0;
        hiding(t);
        if (saidT > 0) {
            float half = Brush.width(said, 26) / 2 + 10;
            Fish f = t.fish;
            if (t.state == Tackle.FIGHT && f != null && !f.airborne) {
                saidX = f.x;
                saidY = beyond(f);
            }
            word(said, clear(t, saidX, saidY, half), paperY(saidY), 26, U.sat(saidT * 3));
        } else if (hintA > 0 && hint.length() > 0) {
            float size = 27, half = Brush.width(hint, size) / 2 + 10, x = U.clamp(paperX(hintX), half + 16, wide - half - 16), y = U.clamp(paperY(hintY), 200, tall - bottom / u - 100);
            b.tone(0.08f, 0.42f * hintA);
            b.print("glow", x, y - 8, 1, 0.5f, 0.5f, 0, 1);
            word(hint, x, y, size, hintA);
        }
        if (t.state == Tackle.READY && !save.won[number] && number < 3 && idle > 0.6f && p.over == 0 && fresh.isEmpty()) target();
        b.plain();
    }

    /** Words over a picture: a dark breath behind each keeps them readable. */
    private void word(String s, float x, float y, float size, float a) {
        float half = Brush.width(s, size) / 2;
        b.tone(0.06f, 0.55f * a);
        for (float q = -half; q <= half + 1; q += size * 0.7f) b.print("glow", x + q, y - size * 0.28f, size * 2.0f, 0.5f, 0.5f, 0, 1);
        b.tone(1, a);
        b.text(s, x, y, size, 0.5f);
        b.plain();
    }

    /** Rings on the water where a first cast would do well. */
    private void target() {
        Fish best = null;
        for (Fish f : pond.fish) for (int i = 0; i < pond.left.length; i++) if (pond.left[i] > 0 && Kind.ALL[pond.water.want[i][0]] == f.kind && f.free() && (best == null || U.abs(f.x - pond.W * 0.6f) < U.abs(best.x - pond.W * 0.6f))) best = f;
        if (best == null) return;
        float a = clock * 0.8f % 1, x = paperX(U.clamp(best.x + 0.7f, 1, pond.W - 0.7f)), y = paperY(0.1f);
        for (int i = 0; i < 2; i++) {
            float k = (a + i * 0.5f) % 1;
            b.tone(1, 0.9f * (1 - k));
            loop(x, y, 6 + 30 * k, 0, 6.3f, 1.4f, 0.01f);
        }
        b.plain();
    }

    /** While pulling: a mark where the finger came down and a band to where it is now. */
    private void finger() {
        Tackle t = pond.you;
        if (finger < 0 || pressed >= 0 || !t.held || t.state != Tackle.FIGHT) return;
        float k = Tackle.REACH * z / u, x = nowX - t.px * k, y = nowY - t.py * k, l = U.len(nowX - x, nowY - y);
        b.tone(0.9f, 0.5f);
        loop(x, y, 7, 0, 6.4f, 1.2f, 0.02f);
        if (l > 10) {
            float dx = (nowX - x) / l, dy = (nowY - y) / l;
            b.tone(0.9f, 0.42f);
            for (float s = 13; s < l - 4; s += 9) b.line(x + dx * s, y + dy * s, x + dx * Math.min(l, s + 5), y + dy * Math.min(l, s + 5), 1.1f + 1.6f * s / k);
        }
        b.plain();
    }

    private boolean flying() {
        for (float t : upT) if (t > 0) return true;
        return false;
    }

    private static String thumb(Kind k) { return "t_" + k.name.toLowerCase(java.util.Locale.ROOT); }

    /** What has just been landed flies up to where it counts, or goes back into the water when nobody asked for it. */
    private void flights() {
        for (int i = 0; i < 4; i++) {
            if (upT[i] <= 0) continue;
            float a = 1 - upT[i] / 0.55f, e = a * a * (3 - 2 * a), d = upWho[i] == 0 ? -1 : 1;
            float tx = pond.water.contest() ? wide / 2 + d * 82 : wide / 2, ty = top / u + (pond.water.contest() ? 50 : 27), end = 28;
            if (back(i)) {
                back(i, BACK_IN - upT[i]);
                continue;
            }
            if (!pond.water.contest()) {
                tx = wantX(upPlace[i]);
                end = wantSize();
            }
            b.tone(1.15f, 1);
            b.print(thumb(Kind.ALL[upKind[i]]), U.mix(paperX(upX[i]), tx, e), U.mix(paperY(upY[i]), ty, e), U.mix(z / u * 0.62f * Kind.ALL[upKind[i]].size, end, e), 0.5f, 0.5f, -1.45f * (1 - e), 1);
        }
        b.plain();
    }

    /** Letting one go: a hop, head over tail, and down it dives into the deep. */
    private static final float BACK_IN = 1.75f, HOP = 2.6f, DROP = 12;

    private boolean back(int i) { return !pond.water.contest() && upPlace[i] < 0; }

    /** When it goes through the surface. */
    private float dives(int i) { return (HOP + (float) Math.sqrt(HOP * HOP + 2 * DROP * Math.max(0, -upY[i]))) / DROP; }

    /** It comes down in open water, clear of boat, planks and ice. */
    private float backX(int i, float k) {
        float seat = pond.you.seatX, x = upX[i];
        if (pond.water.on == Water.ICE) x = U.clamp(x, seat + 0.95f, seat + pond.hole);
        else if (x > seat) x = Math.max(x, seat + (pond.water.on == Water.JETTY ? 1.2f : 1.9f));
        else x = Math.max(0.5f, Math.min(x, seat - 1.9f));
        return U.mix(upX[i], x, U.step(0, 1, k));
    }

    private void back(int i, float s) {
        float in = dives(i), wet = Math.max(0, s - in), k = Math.min(1, s / in);
        // Slower and slower under water, and out of sight.
        float y = wet > 0 ? 4.2f * (1 - U.exp(-1.4f * wet)) : upY[i] - HOP * s + DROP / 2 * s * s;
        b.tone(U.mix(1.15f, 0.7f, U.sat(wet * 3)), 1 - U.step(0.35f, BACK_IN - in, wet));
        b.print(thumb(Kind.ALL[upKind[i]]), paperX(backX(i, k)), paperY(y), z / u * 0.62f * Kind.ALL[upKind[i]].size, 0.5f, 0.5f, U.mix(-1.45f, 1.45f, U.step(0, 1, k)), 1);
    }

    private final float[] upT = new float[4], upX = new float[4], upY = new float[4];
    private final int[] upKind = new int[4], upWho = new int[4], upPlace = new int[4];
    private int flown, popped;

    private int wantCount() {
        int n = 0;
        for (int[] a : pond.water.want) n += a[1];
        return n;
    }

    private float wantSize() { int n = wantCount(); return n > 5 ? 19 : n > 3 ? 27 : 34; }

    private float wantX(int i) { return wide / 2 + (i - (wantCount() - 1) * 0.5f) * (wantSize() * 2 + 4) + 2; }

    /** The fish asked for, faint until they are aboard, and the hooks left. */
    private void wanted() {
        Pond p = pond;
        float y = top / u + 27, size = wantSize();
        int at = 0;
        for (int i = 0; i < p.water.want.length; i++) for (int j = 0; j < p.water.want[i][1]; j++) {
            boolean got = j < p.water.want[i][1] - p.left[i];
            // It lights up when the fish gets there, not before.
            for (int l = 0; l < 4; l++) if (upT[l] > 0 && upPlace[l] == at) got = false;
            float pop = got && at == popped ? caught : 0, x = wantX(at++);
            if (!got) {
                b.tone(0.05f, 0.45f);
                b.print("glow", x, y, size * 1.9f, 0.5f, 0.5f, 0, 1);
            }
            b.tone(got ? 1.25f : 0.92f, got ? 1 : 0.85f);
            b.print(thumb(Kind.ALL[p.water.want[i][0]]), x, y, size * (1 + 0.4f * pop), 0.5f, 0.5f, 0, 1);
            if (got) {
                b.tone(1, 1);
                ink(x, y + size * 0.62f, size * 0.7f, 1.3f, -1, 0, -0.3f, 0.08f, 0.4f, -0.02f, 1, 0.04f);
            }
        }
        hooks(p.you, wide - 24, y, -1, p.water.lures);
    }

    private void hooks(Tackle t, float x, float y, float dir, int of) {
        for (int i = 0; i < of; i++) {
            boolean left = i < t.lures;
            float a = i == t.lures && t.who == 0 ? lost : 0;
            b.tone(left ? 1 : 0.5f + 0.5f * a, left ? 1 : 0.6f);
            hook(x + dir * i * 17, y + 14 * a * a, 11.5f, 1.4f, left ? 1 : 0);
        }
        b.plain();
    }

    /** A contest: what each side has caught, on a beam that dips to the heavier one. */
    private void balance() {
        Pond p = pond;
        float cx = wide / 2, y = top / u + 22, arm = 82, c = U.cos(tilt), s = U.sin(tilt);
        b.tone(0.05f, 0.5f);
        b.print("glow", cx - arm, y + 42, 150, 0.5f, 0.5f, 0, 1);
        b.print("glow", cx + arm, y + 42, 150, 0.5f, 0.5f, 0, 1);
        b.tone(1, 1);
        b.line(cx, y - 14, cx, y, 1.6f);
        loop(cx, y, 5, 0, 6.4f, 1.6f, 0);
        b.line(cx - arm * c, y + arm * s, cx + arm * c, y - arm * s, 2.0f);
        for (int who = 0; who < 2; who++) {
            float d = who == 0 ? -1 : 1, ex = cx + d * arm * c, ey = y - d * arm * s;
            b.tone(1, 0.9f);
            b.line(ex, ey, ex, ey + 12, 1);
            // Whose side it is.
            Person.Look l = looks[who];
            scene.people[who].head(l, ex + d * 43, ey + 26, 33, who == 0 ? 1 : -1, 0, 1);
            word(kilos(p.total(who)), ex, ey + 42, 22 + 8 * heavier[who], 1);
            for (int i = 0; i < p.water.hooks; i++) {
                boolean left = i < p.tackle[who].lures;
                b.tone(left ? 1 : 0.45f, left ? 1 : 0.6f);
                // They hang from the beam, well above the rods.
                float at = d * (43 + (i - (p.water.hooks - 1) / 2f) * 13);
                hook(cx + at, y - at * s / c + 12, 8.0f, 1.2f, left ? 1 : 0);
            }
        }
        b.plain();
    }

    private float dimmed = 1;

    private void lures() {
        int[] box = pond.water.box;
        if (box.length < 2) return;
        float y = tall - bottom / u - 40, step = 66, x = wide / 2 - (box.length - 1) * step / 2;
        boolean can = pond.you.lures > 0 && !pond.you.busy() && pond.you.state != Tackle.BITE;
        // They step back while something goes on behind them.
        dimmed += ((pond.you.lures <= 0 ? 0.15f : pond.you.state == Tackle.READY ? 1 : pond.you.state == Tackle.WATER ? 0.45f : 0.30f) - dimmed) * 0.12f;
        for (int l : box) {
            boolean on = l == pond.you.lure;
            b.tone(0.06f, 0.55f * dimmed);
            b.print("dot", x, y, 58, 0.5f, 0.5f, 0, 1);
            b.tone(on ? 1 : 0.75f, dimmed);
            loop(x, y, on ? 29 : 26, l, l + 6.5f, on ? 2.1f : 1, 0.02f);
            float big = l == Lure.MINNOW ? 17 : l == Lure.STRING ? 46 : 36;
            b.tone(on ? 1.15f : 1, dimmed);
            b.print(Scene.lure(l), x, y, big, 0.5f, 0.5f, 0, 1);
            if (can) spot(LURE + l, x, y, 34);
            x += step;
        }
        b.plain();
    }

    // ---- After it ------------------------------------------------------------------------------------------------------

    private int prize = -1, earned;

    private void finish() {
        boolean won = pond.over == 1;
        prize = -1;
        save.tries[number]++;
        if (won) {
            int p = Journey.PRIZE[number];
            if (p >= 0 && !save.owned[p]) {
                // A new thing is put on at once.
                prize = p;
                save.owned[p] = true;
                save.worn[Gear.ALL[p].type] = p;
                Gear.wear(you, save.worn);
            }
            save.won[number] = true;
            earned = pond.marks();
            save.marks[number] = Math.max(save.marks[number], earned);
        }
        store();
        go(RESULT);
        sound.music(Sound.CALM);
        if (prize >= 0) sound.play("prize", 0.6f, 1, 0);
    }

    private void stepSheet(float dt) {
        if (at == ALBUM || at == BOX) {
            shift += drag + (finger < 0 ? flick * dt * 60 : 0);
            if (finger < 0) flick *= 1 - U.ease(2.6f, dt);
            shift = U.clamp(shift, 0, Math.max(0, long1 - tall));
        }
        drag = 0;
        scene.time += dt;
        for (int i = 0; i < 2; i++) {
            scene.people[i].mood = at != RESULT ? 0 : pond.over == 2 ? 2 : (pond.over == 1) == (i == 0) ? 1 : -1;
            scene.people[i].swing = 0;
            scene.people[i].step(0.3f, 0, mood(i), dt);
        }
    }

    private float mood(int who) {
        if (at != RESULT) return 0.3f;
        if (pond.over == 2) return 0.2f;
        return (pond.over == 1) == (who == 0) ? 1 : -0.6f;
    }

    private int listed() { return wide > 0.6f * tall ? 4 : 5; }

    /** The heaviest few are drawn, the rest only counted. */
    private boolean shown(Pond p, int who, Fish f) {
        for (int i = 0; i < listed(); i++) if (p.best[who][i] == f) return true;
        return false;
    }

    private String reason(Pond p) {
        Tackle t = p.you;
        String worn = t.stopped > 1 ? "Fight in open water" : t.snaps > 0 ? "The worn line broke" : "Hooks lost";
        if (p.water.contest() && p.total(1) > 0) {
            int[] many = new int[2];
            for (Fish f : p.fish) if (f.state == Fish.LANDED && f.by >= 0 && f.by < 2) many[f.by]++;
            if (t.snaps + t.cuts == 0 && t.missed * 2 <= t.turned || many[0] > 0 && many[0] >= many[1]) return "Catch heavier fish";
        }
        if (t.cuts > t.snaps) return "Line cut";
        // The mistake made most often.
        int late = t.missed - t.wrongs - t.forced - t.tangled, most = Math.max(Math.max(late, t.wrongs), Math.max(t.forced, t.tangled));
        if (most == 0) return worn;
        if (t.forced == most) return "Let strong ones run";
        if (t.tangled == most) return most > 1 ? "Tangled too often" : "It got tangled";
        return most == 1 ? worn : t.wrongs == most ? "Wrong way too often" : "Too late too often";
    }

    /** Room for the three hooks above the buttons. */
    private static final float HOOKS = 74;

    private void drawResult() {
        spotCount = 0;
        sheet(0.17f);
        Pond p = pond;
        boolean won = p.over == 1, tie = p.over == 2;
        float y0 = top / u + 24, mid = wide / 2;
        weeds(0.62f);
        boolean end = won && number + 1 == Journey.COUNT;
        if (end) finale(y0);
        else if (p.water.contest()) {
            // Both boats side by side, and the catch below each.
            float hy = Math.max(y0 + 142, tall * 0.31f - Math.max(0, 760 - tall) * 0.12f), grow = U.clamp((tall - 640) / 200, 0, 1) * 0.45f + 1;
            // The catches hang from the scales, which go down on the heavier side: weight decides, not number.
            float more = p.total(0) - p.total(1), lean = tie ? 0 : (more > 0 ? 1 : -1) * U.clamp(U.abs(more) * 0.05f, 0.10f, 0.22f) * U.step(0.3f, 1.1f, since), by0 = hy + 50, down = 92 * U.sin(lean);
            b.tone(1, 1);
            b.line(mid, by0 - 13, mid, by0, 1.8f);
            loop(mid, by0, 5.5f, 0, 6.4f, 1.8f, 0);
            b.line(mid - 92, by0 + down, mid + 92, by0 - down, 2.4f);
            float longest = 0.5f;
            for (Fish[] c : p.best) for (Fish f : c) if (f != null) longest = Math.max(longest, f.size());
            for (int who = 0; who < 2; who++) {
                float d = who == 0 ? -1 : 1, x = mid + d * 92, low = 0;
                boat(looks[who], who, x + d * 2, hy + low, 54, -d);
                // As large as the room allows.
                float need = 0, hang = by0 - d * down, y = hy + 74 + 20;
                int many = 0;
                for (Fish f : p.best[who]) if (f != null) many++;
                for (Fish f : p.best[who]) if (f != null && shown(p, who, f)) need += 0.80f * (14 + 24 * f.size());
                float fit = Math.min(grow, (tall - bottom / u - 74 - 60 - HOOKS - 46 - (many > listed() ? 18 : 0) - y) / Math.max(1, Math.max(need, 110)));
                y = hang + 16;
                b.tone(1, 0.9f);
                b.line(x, hang, x, y + 6, 1.1f);
                for (Fish f : p.best[who]) {
                    if (f == null || !shown(p, who, f)) continue;
                    // Side by side they keep their proportions, with room for the weight.
                    Assets.Print m = Assets.get(thumb(f.kind));
                    float s = Math.min((14 + 24 * f.size()) * fit * 1.15f, 108 * (0.35f + 0.65f * f.size() / longest) * m.h / m.w);
                    b.tone(1.1f, 1);
                    b.print(thumb(f.kind), x - d * 27, y + s * 0.4f, s, 0.5f, 0.5f, 0, -d);
                    b.tone(1, 0.9f);
                    b.text(kilos(f.weight()), mid + d * 122, y + s * 0.4f + 5, 17, who == 0 ? 1 : 0);
                    y += Math.max(15, s * 0.80f);
                }
                if (many > listed()) {
                    b.tone(1, 0.9f);
                    float rest = 0;
                    for (Fish f : p.best[who]) if (f != null && !shown(p, who, f)) rest += f.weight();
                    b.text("and " + (many - listed()) + " more, " + kilos(rest), x, y + 13, 16, 0.5f);
                    y += 18;
                }
                b.tone(1, 1);
                b.text(kilos(p.total(who)), x, y + 24, won == (who == 0) && !tie ? 30 : 24, 0.5f);
                y += 26;
                // The heavier side is underlined.
                if (won == (who == 0) && !tie) {
                    b.tone(1, 1);
                    ink(x, y + 9, 62, 2.6f, -1, 0, -0.3f, 0.06f, 0.4f, -0.02f, 1, 0.03f);
                    ink(x + 4, y + 17, 46, 2.0f, -1, 0.02f, 0, -0.03f, 1, 0.02f);
                }
            }
            if (tie) {
                b.tone(1, 1);
                b.line(mid - 9, hy + 120, mid + 9, hy + 119, 2.2f);
                b.line(mid - 9, hy + 129, mid + 9, hy + 130, 2.2f);
            }
        } else {
            float k = Math.min(96, tall * 0.108f);
            boat(you, 0, mid - 4, y0 + k * 2.24f, k, 1);
            float y = y0 + k * 2.24f + 56, low = tall - bottom / u - (prize >= 0 ? 274 : 130) - HOOKS;
            if (won) {
                int n = 0;
                for (Fish f : p.fish) if (f.state == Fish.LANDED && f.by == 0) n++;
                int i = 0;
                int rows = n == 1 ? 1 : (Math.min(n, 8) + 1) / 2;
                float s = Math.min(n == 1 ? 104 : 84, (low - y) / (rows * 0.92f));
                y += s * 0.4f;
                for (Fish f : p.fish) if (f.state == Fish.LANDED && f.by == 0 && i < 8) {
                    int cols = n == 1 ? 1 : 2;
                    float x = mid + (cols == 1 ? 0 : (i % 2 - 0.5f) * 2.05f * s), fy = y + (i / cols) * s * 0.92f;
                    b.tone(1.1f, 1);
                    b.print(thumb(f.kind), x, fy, s * U.clamp(0.7f + 0.15f * f.size(), 0.7f, 1.1f), 0.5f, 0.5f, 0.04f * U.sin(clock + i), 1);
                    i++;
                }
            } else {
                // All that was asked for: what came aboard is lit, the rest got away.
                int n = 0, at = 0;
                for (int[] a : p.water.want) n += a[1];
                int cols = Math.min(n, 3);
                float s = n < 3 ? 74 : 52, step = n < 3 ? 150 : Math.min(112, (wide - 40) / 3);
                for (int k0 = 0; k0 < p.water.want.length; k0++) for (int j = 0; j < p.water.want[k0][1]; j++, at++) {
                    boolean got = j < p.water.want[k0][1] - p.left[k0];
                    int row = at / cols, inRow = Math.min(cols, n - row * cols);
                    float x = mid + (at % cols - (inRow - 1) / 2f) * step, fy = y + 6 + row * s * 0.95f;
                    b.tone(got ? 1.15f : 0.68f, got ? 1 : 0.85f);
                    b.print(thumb(Kind.ALL[p.water.want[k0][0]]), x, fy, s, 0.5f, 0.5f, 0, 1);
                    if (!got) continue;
                    b.tone(1, 1);
                    ink(x, fy + s * 0.46f, s * 0.6f, 1.5f, -1, 0, -0.3f, 0.08f, 0.4f, -0.02f, 1, 0.04f);
                }
            }
        }
        float by = tall - bottom / u - 74;
        if (prize >= 0 && !end) {
            float r = p.water.contest() ? 30 : 46, y = p.water.contest() ? y0 + 30 : by - 128 - HOOKS, at = p.water.contest() ? 74 : mid, pop = U.step(0.35f, 0.8f, since);
            b.tone(1, 0.5f * pop);
            b.print("glow", at, y, 5 * r, 0.5f, 0.5f, 0, 1);
            b.tone(1, pop);
            loop(at, y, r * 1.35f, 0, 6.6f, 2.4f, 0.03f);
            gear(Gear.ALL[prize], at, y, r * (0.7f + 0.3f * pop), 1.1f, pop);
        }
        if (end) {
            b.tone(1, 1);
            b.text(kilos(p.total(0)) + " to " + kilos(p.total(1)), mid, by - 98, 24, 0.5f);
            if (p.you.turned > 0) b.text("Turned " + p.you.turned + " of " + (p.you.turned + p.you.missed), mid, by - 72, 20, 0.5f);
        }
        if (!end) {
            // What the hand did, in numbers; after a loss, what broke the line most.
            Tackle t = p.you;
            int all = t.turned + t.missed;
            b.tone(1, 1);
            if (all > 0) b.text("Turned " + t.turned + " of " + all, mid, by - (won ? 104 : 72), 24, 0.5f);
            if (!won && !tie) b.text(reason(p), mid, by - 102, 28, 0.5f);
        }
        if (won && !end) {
            // One hook for winning, one if no lure was lost, one if every bolt was turned.
            for (int k = 0; k < 3; k++) {
                float hx = mid + (k - 1) * 40, hy = by - 74, on = U.step(0.5f + 0.35f * k, 0.8f + 0.35f * k, since);
                b.tone(0.75f, 0.65f);
                hook(hx, hy, 15, 1.4f, 1);
                if (k >= earned || on <= 0) continue;
                b.tone(1, on);
                hook(hx, hy, 15 + 9 * (1 - on), 2.6f, 1);
            }
            sign(AGAIN, mid - 104, by, 24, true);
            sign(GO, mid, by, 42, true);
            sign(LINE, mid + 104, by, 24, true);
        } else {
            sign(won ? LINE : AGAIN, mid, by, 42, true);
            sign(won ? AGAIN : LINE, mid + 104, by, 24, true);
        }
        b.plain();
    }

    /** The last water is won: every kind swims round your boat's shadow, and those you beat nod to you. */
    private void finale(float y0) {
        float mid = wide / 2, k = Math.min(84, tall * 0.095f), end = tall - bottom / u - 176, top0 = y0 + k * 2.6f + 20;
        // On short screens your boat floats inside the ring.
        boolean low = end - top0 < 230;
        if (low) top0 = y0 + 6;
        float cy = (top0 + end) / 2, ry = (end - top0) / 2 - 24, rx = Math.min(wide / 2 - 44, low ? 330 : 190), small = Math.min(1, ry / 150);
        if (low) k = Math.min(54, ry * 0.40f);
        boat(you, 0, mid - 4, low ? cy + k * 0.5f : y0 + k * 2.24f, k, 1);
        int n = Kind.ALL.length;
        for (int i = 0; i < n; i++) {
            float a = clock * 0.22f + i * 6.2832f / n, c = U.cos(a), s = U.sin(a), big = (26 + 11 * Kind.ALL[i].size) * (low ? 0.8f : 0.6f + 0.4f * small), come = U.step(0.2f + i * 0.09f, 0.9f + i * 0.09f, since);
            b.tone(1.1f, come);
            // Clockwise: above to the right, below to the left.
            float dx = -s * rx, dy = c * ry, turn = U.atan2(dy, U.abs(dx) + 20) * (dx >= 0 ? 1 : -1) * 0.8f;
            b.print(thumb(Kind.ALL[i]), mid + c * rx, cy + s * ry + 4 * U.sin(clock * 1.7f + i), big, 0.5f, 0.5f, turn, dx >= 0 ? 1 : -1);
        }
        for (int i = 0; i < Journey.RIVALS.length; i++) {
            float side = i < 3 ? -1 : 1, x = low ? mid + side * (k * 2.0f + 30 + (i % 3) * 38) : mid + (i % 3 - 1) * 66 * small, y = low ? cy + k * 0.5f : cy + ((i / 3 - 0.5f) * 86 + 26) * small, come = U.step(1.2f + i * 0.22f, 1.7f + i * 0.22f, since);
            if (come <= 0) continue;
            scene.people[1].head(Journey.RIVALS[i], x, y + 3 * U.abs(U.sin(clock * (2.1f + i * 0.23f) + i)), 52 * (low ? 0.7f : small) * Math.max(0.01f, come), x > mid ? -1 : 1, 0.10f * U.sin(clock * (1.7f + 0.2f * i) + i), 1);
        }
        b.plain();
    }

    /** Someone in a boat on a strip of water; k is the size of one unit. */
    private void boat(Person.Look l, int who, float x, float y, float k, float side) {
        float bob = 2 * U.sin(clock * 1.4f + who * 2);
        b.place(u * k, 0, 0);
        float s = 1 / k, joy = mood(who);
        float hop = joy > 0.5f ? Math.max(0, U.sin(clock * (5.0f + who * 0.7f))) * 0.07f * U.exp(-since * 0.2f) : 0;
        float lift = joy > 0.5f ? 1.3f + 0.2f * U.sin(clock * 3.1f) : joy < 0 ? -0.30f : 0.75f, hx = x * s, hy = (y + bob) * s - hop, tx = hx + side * 1.45f, ty = hy - 0.85f - lift;
        scene.people[who].draw(l, hx, hy, side, tx, ty, tx, ty, clock + who * 3, 1, false);
        b.tone(1, 1);
        b.print(l.boat, hx - 0.12f * side, (y + bob) * s + 0.24f, 0.93f, 0.5f, 0.88f, 0.03f * U.sin(clock * 1.1f + who), side);
        b.place(u, 0, 0);
        b.tone(1, 0.9f);
        for (int i = 0; i < 3; i++) {
            float half = k * (1.45f - 0.35f * i);
            for (int j = 0; j < 12; j++) {
                float t = j / 11f;
                pts[j * 3] = x + (t * 2 - 1) * half;
                pts[j * 3 + 1] = y + k * 0.16f + i * 6 + 2.2f * U.sin(t * 13 + clock * 1.5f + i);
                pts[j * 3 + 2] = 1.6f * U.sin(t * U.PI) + 0.2f;
            }
            b.strip("stroke", pts, 12, 1, 1);
        }
        b.plain();
    }

    /** Plants laid along the foot of a sheet. */
    private void weeds(float gain) {
        String[] set = LEDGE[region];
        for (int i = 0; i < 6; i++) {
            float x = wide * (i + 0.5f) / 6 + 20 * (U.hash(i * 3 + region) - 0.5f);
            b.tone(gain, 0.8f);
            b.plant(set[i % 3], x, tall + 14, 150 + 130 * U.abs(i - 2.5f) / 2.5f, i % 2 == 0 ? 1 : -1, 0.12f, clock * 0.5f + i);
        }
        b.plain();
    }

    // ---- A print, and the album ---------------------------------------------------------------------------------------------

    private int shownKind;
    private float shift, long1;

    private void print(int kind) {
        shownKind = kind;
        go(PRINT);
        b.ready(kind);
        sound.play("print", 0.5f, 1, 0);
    }

    private void leavePrint() {
        if (last == ALBUM) {
            go(ALBUM);
            return;
        }
        // Back to where the fish was caught.
        int k = shownKind;
        go(WATER);
        if (pond.water.contest() || pond.over == 0) develop = 0.3f;
        last = MAP;
    }

    private void drawPrint() {
        spotCount = 0;
        sheet(0.13f);
        Kind k = Kind.ALL[shownKind];
        float mid = wide / 2, y = tall * 0.38f, size = Math.min(wide * 0.86f, 360);
        int home = homeOf(shownKind);
        String[] set = LEDGE[home];
        for (int i = 0; i < 5; i++) {
            float x = wide * (0.12f + 0.19f * i);
            b.tone(0.42f, 0.9f);
            b.plant(set[i % 3], x, tall + 14, 210 + 110 * U.hash(i + shownKind * 7), i % 2 == 0 ? 1 : -1, 0.10f, clock * 0.4f + i);
        }
        b.plain();
        boolean tallOne = shownKind == Kind.OCTOPUS || shownKind == Kind.SQUID;
        scene.swimmer.draw(shownKind, mid, y, size * 0.90f, 1, 1, -0.05f, 0, clock * 2.2f, 0.16f, 0.10f, 0, 1.12f, 1, 0.10f, 0);
        b.place(u, 0, 0);
        b.tone(1, 1);
        float ty = tall * 0.66f;
        b.text(k.name, mid, ty, 58, 0.5f);
        b.tone(0.95f, 1);
        b.text(Journey.cm(shownKind, Math.max(0.6f, save.best[shownKind])) + " cm", mid, ty + 34, 26, 0.5f);
        b.plain();
        if (since > 0.8f) sign(last == ALBUM ? BACK : GO, mid, ty + 104, 26, true);
    }

    private static int homeOf(int kind) { return kind < 3 ? 0 : kind < 6 ? 1 : kind < 9 ? 2 : kind < 12 ? 3 : kind < 16 ? 4 : 5; }

    private void drawAlbum() {
        spotCount = 0;
        sheet(0.15f);
        float cell = (Math.min(wide, 520) - 20) / 3, high = 118, y0 = top / u + 74 - shift;
        long1 = top / u + 74 + 7 * high + bottom / u + 24;
        for (int k = 0; k < Kind.ALL.length; k++) {
            float x = wide / 2 + cell * (k % 3 - 1), y = y0 + (k / 3 + 0.45f) * high;
            if (y < -high || y > tall + high) continue;
            boolean got = save.count[k] > 0;
            float a = 0.02f * (U.hash(k) - 0.5f) * 3, p = 53, q = 44, c = U.cos(a), s = U.sin(a);
            // Each on its own small sheet.
            b.tone(got ? 0.34f : 0.20f, 1);
            float cx = x, cy = y;
            b.print("dot", cx, cy, 0.01f, 0.5f, 0.5f, 0, 1);
            b.tone(got ? 0.95f : 0.42f, 1);
            b.line(cx - p * c + q * s, cy - p * s - q * c, cx + p * c + q * s, cy + p * s - q * c, 1.1f);
            b.line(cx - p * c - q * s, cy - p * s + q * c, cx + p * c - q * s, cy + p * s + q * c, 1.1f);
            b.line(cx - p * c + q * s, cy - p * s - q * c, cx - p * c - q * s, cy - p * s + q * c, 1.1f);
            b.line(cx + p * c + q * s, cy + p * s - q * c, cx + p * c - q * s, cy + p * s + q * c, 1.1f);
            b.tone(got ? 1.12f : 0.50f, got ? 1 : 0.9f);
            b.print(thumb(Kind.ALL[k]), cx, cy - (got ? 9 : 0), pressed == SEE + k ? 47 : 50, 0.5f, 0.5f, a, 1);
            if (got) {
                b.tone(1, 1);
                b.text(Kind.ALL[k].name, cx, cy + 34, 19, 0.5f);
                spot(SEE + k, cx, cy, 58);
            }
        }
        head("Album");
    }

    /** The name of a page, over whatever scrolls below it. */
    private void head(String s) {
        float y = top / u + 26;
        b.tone(0.15f, 0.94f);
        if (shift > 1) for (float x = 0; x <= wide; x += 24) b.print("glow", x, y - 12, 130, 0.5f, 0.5f, 0, 1);
        b.tone(1, 1);
        b.text(s, wide / 2, y + 12, 40, 0.5f);
        sign(BACK, 30, y, 16, true);
    }

    // ---- The tackle box -----------------------------------------------------------------------------------------------------

    private void wear(int g) {
        if (!save.owned[g]) return;
        save.worn[Gear.ALL[g].type] = g;
        Gear.wear(you, save.worn);
        store();
        sound.play("lure", 0.7f, 0.9f, 0);
    }

    private void drawBox() {
        spotCount = 0;
        sheet(0.15f);
        shift = 0;
        float y = top / u + 40, room = tall - y - bottom / u, row = Math.min(92, (room - 230) / 5), k = Math.min(104, (room - row * 5) / 2.45f);
        boat(you, 0, wide / 2 - 0.02f * k, y + k * 1.95f, k, 1);
        float ry = tall - bottom / u - row * 5 + row * 0.5f - 8;
        for (int type = 0; type < 5; type++, ry += row) {
            int n = 0;
            for (Gear g : Gear.ALL) if (g.type == type) n++;
            float step = Math.min(78, (wide - 44) / n), x = wide / 2 - (n - 1) * step / 2 - (type >= Gear.ROD ? 4 : 0), r = Math.min(step * 0.42f, row * 0.38f);
            b.tone(0.5f, 0.6f);
            b.line(26, ry - row * 0.5f, wide - 26, ry - row * 0.5f + 1, 0.7f);
            for (int i = 0; i < Gear.ALL.length; i++) {
                Gear g = Gear.ALL[i];
                if (g.type != type) continue;
                boolean own = save.owned[i], on = save.worn[type] == i;
                if (on) {
                    b.tone(1, 0.35f);
                    b.print("glow", x, ry, r * 3.6f, 0.5f, 0.5f, 0, 1);
                    b.tone(1, 1);
                    ink(x, ry + r * 1.12f, r * 0.8f, 1.7f, -1, 0, -0.3f, 0.10f, 0.4f, -0.03f, 1, 0.05f);
                }
                gear(g, x, ry, r * (pressed == WEAR + i ? 0.92f : 1), own ? 1.05f : 0.50f, own ? 1 : 0.9f);
                if (type == Gear.ROD) {
                    // What it can lift.
                    b.tone(own ? 0.95f : 0.50f, own ? 1 : 0.9f);
                    b.print("t_salmon", x + r * 0.42f, ry + r * 0.50f, r * (0.42f + 2.0f * (g.worth - 1)), 0.5f, 0.5f, 0, 1);
                }
                if (own) spot(WEAR + i, x, ry, Math.max(r * 1.2f, step * 0.5f));
                x += step;
            }
        }
        head("Tackle");
    }

    // ---- For checks -------------------------------------------------------------------------------------------------------

    public synchronized void open(int page) {
        if (page == MAP) map(false);
        else go(page);
    }

    /** Where a place in the water lies on the screen, how many pixels one unit has, and where a sign is. */
    public float[] spotOf(float x, float y) { return new float[]{x * z + zx, y * z + zy}; }

    public float unit() { return z; }

    public float[] signOf(int id) {
        for (int i = 0; i < spotCount; i++) if ((int) spots[i * 4] == id) return new float[]{spots[i * 4 + 1] * u, spots[i * 4 + 2] * u};
        return null;
    }

    public synchronized void look(float y) { scroll = U.clamp(y, -homeUp(), deepest()); }
}
