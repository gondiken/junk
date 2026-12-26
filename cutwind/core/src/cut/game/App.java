package cut.game;

import cut.audio.Sound;
import cut.gfx.Art;
import cut.gfx.Beast;
import cut.gfx.Gl;
import cut.gfx.Look;
import cut.gfx.Print;
import cut.gfx.Sky;
import cut.sim.Duel;
import cut.sim.Kite;

/** The whole game: the page of each place, the matches, the prints and prizes, and the shed with everything won. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    private static final int PAGE = 0, FLY = 1, AWARD = 2, LOST = 3, SHED = 4, SCHOOL = 5, LEARNT = 6;

    private final Platform device;
    private final Sound sound;
    final Save save;
    private Gl gl;
    private Art art;
    private Print print;
    private static final int INK = 0x33242e;
    private Sky sky;
    private int w = 1080, h = 2340;
    private float insetTop, insetBottom;
    /** Units: the sky is 10 wide and tall high; a wide screen shows more to both sides. */
    private float tall = 21.6f, wide = 10, unit = 108;
    private int state = PAGE, place, rival;
    private float time, clock, since;
    private Match match;

    public App(Platform device, Sound sound) {
        this.device = device;
        this.sound = sound;
        save = Save.of(device.load());
        sound.on = save.sound;
        sound.music = save.tune;
        place = Math.min(Rivals.PLACES - 1, save.done / Rivals.EACH);
        rival = Math.min(Rivals.ALL - 1, save.done);
    }

    // ---- Pictures -----------------------------------------------------------------------------------------------------------------------------

    private int papers, prints, land = -1, scene = -1, shown = -1, tile = -1;
    private byte[] printed;
    private Art.Cut[] strips = new Art.Cut[3];
    private Art.Paper plain, soot, wood, gold;
    private static final int CELL = 256, SHEET = CELL * 4, PRINT = 768;
    private int[] sheet;

    /** A place's three pictures, unpacked beside the game so that nothing stops. */
    private final class Load extends Thread {
        final int what;
        final byte[][] data = new byte[3][];
        final int[][] size = new int[3][2];
        volatile boolean ready;
        Load(int what) { super("place"); this.what = what; }
        @Override
        public void run() {
            data[0] = device.picture("sky" + what + ".jpg", size[0]);
            data[1] = device.picture("land" + what + ".jpg", size[1]);
            data[2] = device.picture("place" + what + ".png", size[2]);
            ready = true;
        }
    }

    private Load load;
    /** Waits for pictures at once; for checks. */
    public boolean patient;

    private int upload(String name, boolean mips) {
        int[] s = new int[2];
        byte[] b = device.picture(name, s);
        return gl.texture(s[0], s[1], b, mips);
    }

    public void created(Gl gl) {
        this.gl = gl;
        art = new Art(gl);
        int[] s = new int[2];
        byte[] b = device.picture("cuts.png", s);
        art.cuts(gl.texture(s[0], s[1], b, true), s[0], s[1], new String(device.asset("cuts.txt")));
        print = new Print(new String(device.asset("print.txt")));
        byte[] sheets = device.picture("papers.jpg", s);
        papers = gl.texture(s[0], s[1], sheets, true);
        for (int i = 0; i < 16; i++) mean(sheets, s[0], i % 4 * s[0] / 4, i / 4 * s[1] / 4, s[0] / 4, mean[i]);
        printed = device.picture("prints", s);
        if (printed == null || printed.length != SHEET * SHEET * 4) {
            printed = new byte[SHEET * SHEET * 4];
            java.util.Arrays.fill(printed, (byte) 230);
        }
        prints = gl.texture(SHEET, SHEET, printed, true);
        for (int i = 16; i < Gear.PAPERS; i++) mean(printed, SHEET, (i - 16) % 4 * CELL, (i - 16) / 4 * CELL, CELL, mean[i]);
        sheet = gl.target(PRINT, PRINT);
        plain = new Art.Paper(papers, 12, 4);
        soot = new Art.Paper(papers, 13, 4);
        wood = new Art.Paper(papers, 14, 4);
        gold = new Art.Paper(papers, 15, 4);
        land = scene = tile = -1;
        shown = -1;
        sky = new Sky(gl, 10, tall);
        if (match != null) match = null;
        lesson = -1;
        if (state != SHED && state != SCHOOL) state = PAGE;
        // The very first visit starts in the air, not in a menu.
        if (!save.seen && save.done == 0) want(FLY, 0); else want(PAGE, place);
        cover = 1;
        open(true);
        paint();
    }

    public void resized(int w, int h) {
        this.w = w;
        this.h = h;
        unit = Math.min(w / 10f, h / 17.5f);
        wide = w / unit;
        float t = h / unit;
        if (gl != null && sky != null && Math.abs(t - tall) > 0.01f) {
            sky.free();
            tall = t;
            sky = new Sky(gl, 10, tall);
            sky.tile = tile;
            if (state == FLY && match != null) {
                // The phone was folded or turned: the kites go up again, the count stays.
                int a = match.won[0], b = match.won[1], l = match.losses;
                sky.clear();
                begin();
                match.won[0] = Math.min(match.need - 1, a); match.won[1] = Math.min(match.need - 1, b); match.losses = l;
            }
        }
        tall = t;
        if (match == null) paint();
    }

    public void insets(float top, float bottom) { insetTop = top; insetBottom = bottom; }
    private float roof() { return tall - insetTop / unit; }
    private float floor() { return insetBottom / unit; }

    private void show(Load l) {
        if (tile >= 0) { gl.deleteTexture(tile); gl.deleteTexture(land); gl.deleteTexture(scene); }
        tile = gl.texture(l.size[0][0], l.size[0][1], l.data[0], true);
        gl.repeat(tile);
        sky.tile = tile;
        land = gl.texture(l.size[1][0], l.size[1][1], l.data[1], true);
        scene = gl.texture(l.size[2][0], l.size[2][1], l.data[2], true);
        for (int i = 0; i < 3; i++) strips[i] = Art.cut(scene, 0, i / 3f, 1200, 360, 1200, 1200, 0.5f, 1);
        shown = l.what;
        load = null;
        float n = shown == 5 ? 1 : 0;
        sky.night = n;
        art.airR = 1 - 0.18f * n;
        art.airG = 1 - 0.13f * n;
        art.airB = 1;
    }

    // ---- Changing pages, behind a sheet of paper ------------------------------------------------------------------------------------------------

    /** How far the sheet covers the screen: 0 none, 1 all; then it moves on. */
    private float cover;
    private int coverWay, coverPaper;
    private int nextState = -1, nextPlace;

    private void want(int state, int place) {
        nextState = state;
        nextPlace = place;
        coverPaper = (coverPaper + 5) % 12;
        coverWay = 1;
        if (place != shown && (load == null || load.what != place)) { load = new Load(place); if (patient) load.run(); else load.start(); }
        sound.play(Sound.PAPER, 0.7f, 1, 0);
    }

    public boolean covered() { return cover >= 1; }

    /** Behind the sheet: puts up the new page. */
    private void open(boolean now) {
        if (now && load != null && !load.ready) load.run();
        if (load != null) { if (!load.ready) return; show(load); }
        if (nextPlace != place || nextState != state) sky.clear();
        place = nextPlace;
        state = nextState;
        nextState = -1;
        coverWay = -1;
        time = 0;
        match = null;
        if (state == FLY) begin();
        else if (state == PAGE) { rival = Math.min(Rivals.ALL - 1, Math.max(place * Rivals.EACH, Math.min(place * Rivals.EACH + Rivals.EACH - 1, save.done))); paint(); }
        else if (state == SHED) paintShed();
        else if (state == SCHOOL) paint();
        sound.place(place, state == FLY, 0);
    }

    // ---- Looks ------------------------------------------------------------------------------------------------------------------------------------

    private Art.Paper sheet(int i) {
        if (i >= 16) { Art.Paper p = new Art.Paper(prints, i - 16, 4); p.dense = 1.2f; return p; }
        Art.Paper p = new Art.Paper(papers, i, 4);
        p.dense = i == 5 || i == 10 || i == 2 ? 0.95f : 1;
        return p;
    }

    private void dress(Look l) {
        l.shape = save.myShape;
        l.paper = sheet(save.myPaper);
        l.accent = Gear.ACCENT[save.myPaper];
        l.tail = save.myTail;
        l.line = own();
    }

    /** Your line; the dark ones are lit up a little where the sky is dark. */
    private int own() {
        int c = Gear.LINE[save.myLine];
        if (place != 5 || save.myLine < 3 || save.myLine > 5) return c;
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        return r + (255 - r) * 2 / 5 << 16 | g + (255 - g) * 2 / 5 << 8 | b + (255 - b) * 2 / 5;
    }

    /** The rivals' line: dark, and light where the sky is dark; never close to yours. */
    private int theirs() {
        int l = save.myLine;
        if (place == 5) return l == 2 || l == 4 ? 0xf0a63c : 0x7cc4c4;
        return l == 2 || l == 4 ? 0x5a1f4e : 0x1d5560;
    }

    /** The mean colour of each sheet, own prints included. */
    private final float[][] mean = new float[Gear.PAPERS][3];

    private static void mean(byte[] b, int side, int x, int y, int size, float[] to) {
        float r = 0, g = 0, l = 0;
        int n = 0;
        for (int j = 4; j < size; j += 9) for (int i = 4; i < size; i += 9) {
            int o = ((y + j) * side + x + i) * 4;
            r += b[o] & 255; g += b[o + 1] & 255; l += b[o + 2] & 255;
            n++;
        }
        to[0] = r / n; to[1] = g / n; to[2] = l / n;
    }

    private float apart(int a, int b) { return Math.abs(mean[a][0] - mean[b][0]) + Math.abs(mean[a][1] - mean[b][1]) + Math.abs(mean[a][2] - mean[b][2]); }

    /** The paper a rival flies: its own, unless yours looks like it. */
    private int paper(int r) {
        int p = Rivals.paper(r);
        if (apart(p, save.myPaper) > 105) return p;
        int best = p;
        for (int c : new int[]{1, 13, 9, 7}) if (apart(c, save.myPaper) > apart(best, save.myPaper) + 1) best = c;
        return best;
    }

    private void dress(Look l, int r) {
        l.shape = Rivals.shape(r);
        int p = paper(r);
        l.paper = sheet(p);
        l.accent = p == 1 ? 0xe7c67c : p == 13 ? 0x5fa39b : 0x2b3440;
        l.tail = Rivals.tail(r);
        l.line = theirs();
        inks();
    }

    /** Each side's ink has the colour of its line. */
    private void inks() {
        for (int i = 0; i < 3; i++) {
            sky.red[i] = (own() >> 16 - 8 * i & 255) / 270f;
            sky.blue[i] = (theirs() >> 16 - 8 * i & 255) / 270f;
        }
    }

    private void cat(Beast b) {
        b.kind = 0;
        b.paper = sheet(7);
        b.accent = 0xf3e6cf;
    }

    private void creature(Beast b, int place) {
        b.kind = place + 1;
        b.paper = new Art.Paper(land, 3, 2);
        b.accent = new int[]{0x35508a, 0xe3c79a, 0xf3e2c4, 0xb79f7f, 0xf5e2c0, 0xe0cfae}[place];
    }

    // ---- A match -------------------------------------------------------------------------------------------------------------------------------------

    private boolean two, endless;
    /** The match stands still and asks: go on, or leave. */
    private boolean paused;
    private float ask;
    private int streak;

    /** The lesson in the air, or -1, and whether the rival it was for comes next. */
    private int lesson = -1;
    private boolean onward;

    /** The lesson that is due before the next rival, or -1. */
    private int waiting() {
        if (!save.coach) return -1;
        int best = -1;
        for (int k = 0; k < Drill.COUNT; k++) if (Drill.BEFORE[k] >= 0 && Drill.BEFORE[k] <= save.done && save.done < Rivals.ALL && (save.offered >> k & 1) == 0 && (best < 0 || Drill.BEFORE[k] < Drill.BEFORE[best])) best = k;
        return best;
    }

    private void teach(int kind, boolean then) {
        lesson = kind;
        onward = then;
        two = endless = false;
        if (then) { save.offered |= 1 << kind; keep(); }
        want(FLY, place);
    }

    /** The lesson's own match: the tortoise at the other spool. */
    private void school() {
        match = new Match(this, sky, sound, 2, tall);
        Drill l = new Drill(lesson);
        match.drill = l;
        Kite me = match.d.kites[0], it = match.d.kites[1];
        Gear.fit(me, save.myShape, save.myLine);
        l.fit(me, it);
        dress(match.looks[0]);
        cat(match.beasts[0]);
        tortoise(match.beasts[1], match.looks[1]);
        inks();
        match.need = 99;
        // Below the words, which would hide the kites.
        match.d.top = roof() - 4.2f;
        if (lesson == Drill.MOVES) {
            Rivals.set(0, 2, it, match.pilot(1));
            int[] all = new int[Coach.ALL];
            java.util.Arrays.fill(all, Coach.TIMES);
            match.coach = new Coach(all);
        }
        match.launch();
        paused = false;
        state = FLY;
        since = 0;
    }

    private void tortoise(Beast b, Look l) {
        b.kind = 7;
        b.paper = sheet(9);
        b.accent = 0xe4bd62;
        if (l == null) return;
        l.shape = 3;
        l.paper = sheet(apart(9, save.myPaper) > 105 ? 9 : paper(0));
        l.accent = 0xe4bd62;
        l.tail = 2;
        l.line = theirs();
    }

    private void learnt() {
        if (match.drill.good >= match.drill.need) save.learnt |= 1 << match.drill.kind;
        save.offered |= 1 << match.drill.kind;
        keep();
        sound.win(true);
        match.beasts[0].mood = match.beasts[1].mood = 1;
        match.letGo();
        // It is over: nothing is cut behind the words.
        for (Kite k : match.d.kites) k.bite = 0;
        state = LEARNT;
        time = 0;
    }

    private int who() { return endless ? (streak * 7 + 11) % Rivals.ALL : rival; }

    private void begin() {
        if (lesson >= 0) { school(); return; }
        int r = who();
        match = new Match(this, sky, sound, !two && Rivals.pair(r) ? 3 : 2, tall);
        match.humans = two;
        Kite me = match.d.kites[0];
        Gear.fit(me, save.myShape, save.myLine);
        // The first lines hold longer; the help fades within a few rivals.
        if (!two && !endless) me.tough *= Math.max(1, 1.9f - 0.16f * r) * (save.level == 0 ? 1.35f : save.level == 2 ? 0.85f : 1);
        dress(match.looks[0]);
        cat(match.beasts[0]);
        for (int i = 0; i < match.n; i++) match.looks[i].blink = 1.2f + i * 1.3f;
        for (int i = 1; i < match.n; i++) {
            if (two) {
                Gear.fit(match.d.kites[i], save.myShape, save.myLine);
                dress(match.looks[i], 0);
                match.looks[i].shape = save.myShape;
            } else {
                Rivals.set(r, endless ? 1.5f - streak * 0.25f : Math.min(5, save.lost) + (save.level == 0 ? 2f : save.level == 2 ? -1 : 0), match.d.kites[i], match.pilot(i));
                dress(match.looks[i], r);
                if (i == 2) { match.looks[i].shape = (match.looks[i].shape + 3) % 5; }
            }
            creature(match.beasts[i], place);
        }
        match.need = two ? 3 : endless ? 1 : Rivals.cuts(r);
        if (two) Rivals.blow(place, 2, match.d); else Rivals.wind(r, match.d);
        if (two) match.d.whirl *= 0.7f;
        me.steady = !two && !endless && r < 3;
        match.coach = two || endless || !save.coach ? null : new Coach(save.teach);
        match.told = save.coach && !two && !endless;
        match.launch();
        paused = false;
        state = FLY;
        since = 0;
    }

    /** From the match: one kite was cut. */
    void cut(int by) { since = 0; }

    void tick(float s) { device.tick(s); }

    private int prize = -1, tip;
    private boolean fresh;

    private void finish() {
        boolean good = match.won[0] >= match.need;
        if (!save.seen) save.seen = true;
        time = 0;
        if (two) { state = good || match.won[1] >= match.need ? AWARD : LOST; prize = -1; pull(); keep(); return; }
        if (endless) {
            if (good) { streak++; save.best = Math.max(save.best, streak); keep(); want(FLY, place); }
            else { state = LOST; tip = 0; }
            return;
        }
        if (!good) {
            // The next try is easier, unless this one was flown on a beat or always at one height, without looking.
            if (rival < Rivals.EACH || match.read + 0.5f * match.dizzy + match.same < 0.25f * match.fought) save.lost++;
            tip = match.told ? advice() : 0;
            save.tip = tip;
            state = LOST;
            keep();
            return;
        }
        fresh = rival == save.done;
        prize = rival;
        if (match.losses == 0) save.clean[rival] = true;
        if (fresh) { save.done++; save.lost = 0; }
        int[] p = Gear.PRIZE[rival];
        save.list(p[0])[p[1]] = true;
        save.paper[16 + place] = true;
        // What was just won is put on at once.
        if (fresh) save.wear(p[0], p[1]);
        pull();
        keep();
        state = AWARD;
        sound.play(Sound.PAPER, 0.8f, 0.9f, 0);
    }

    private void keep() { device.save(save.text()); }

    /** Lays a sheet of paper on the sky and pulls the print. */
    private void pull() {
        float side = 10, y = Math.max(5, Math.min(tall - 6, match.punchY));
        gl.into(sheet[0], PRINT, PRINT);
        gl.clear(1, 1, 1, 1);
        sky.draw(2 / side, 2 / side, -1, -y * 2 / side);
        int[] small = gl.target(CELL, CELL);
        gl.into(small[0], CELL, CELL);
        gl.clear(1, 1, 1, 1);
        sky.draw(2 / side, 2 / side, -1, -y * 2 / side);
        byte[] b = new byte[CELL * CELL * 4];
        gl.look(CELL, CELL, b);
        gl.into(-1, 0, 0);
        gl.delete(small);
        int cx = place % 4 * CELL, cy = place / 4 * CELL;
        for (int j = 0; j < CELL; j++) System.arraycopy(b, j * CELL * 4, printed, ((cy + j) * SHEET + cx) * 4, CELL * 4);
        mean(printed, SHEET, cx, cy, CELL, mean[16 + place]);
        gl.deleteTexture(prints);
        prints = gl.texture(SHEET, SHEET, printed, true);
        if (!patient) {
            final byte[] copy = printed.clone();
            new Thread(new Runnable() { @Override public void run() { device.keep("prints", SHEET, copy); } }, "print").start();
        }
    }

    // ---- The page of a place --------------------------------------------------------------------------------------------------------------------------

    private final Look mine = new Look(), other = new Look();
    private final Beast cat = new Beast(), host = new Beast();
    private final Kite pet = new Kite();
    private final Duel calm = new Duel(1);

    private void paint() {
        if (art == null || land < 0) return;
        dress(mine);
        cat(cat);
        creature(host, place);
        cat.x = 2.35f; cat.y = 1.6f; cat.flip = 1;
        host.x = 7.65f; host.y = 1.6f; host.flip = -1;
        host.mood = 0;
        pet.x = 2.4f; pet.y = 6.2f; pet.strands = 3; pet.a = 1.57f;
        mine.reset(pet.x, pet.y - 0.7f);
    }

    /** 1 on a long screen, down to 0 on a square one: then the page draws together. */
    private float squeeze() { return Math.max(0, Math.min(1, (roof() - 16.5f) / 3.5f)); }
    private float nodeX(int i) { return 5 + (new float[]{6.9f, 3.1f, 7.1f, 3.0f, 6.6f}[i] - 5) * Math.max(1, Math.min(1.7f, wide / 10)); }
    private float nodeY(int i) { float q = squeeze(), a = 7.1f + 0.5f * q, b = roof() - 4.3f - 1.6f * q; return a + (b - a) * i / 4; }

    private void stepPage(float dt) {
        Kite k = pet;
        k.hx = 2.35f; k.hy = 2.5f;
        float px = k.x, py = k.y;
        k.x = 1.9f + 0.35f * (float) Math.sin(clock * 0.7f);
        k.y = 6.1f + 0.4f * (float) Math.sin(clock * 1.1f);
        k.vx = (k.x - px) / Math.max(dt, 1e-3f); k.vy = (k.y - py) / Math.max(dt, 1e-3f);
        k.a = 1.57f + 0.14f * (float) Math.sin(clock * 0.9f);
        k.taut = 0.7f;
        k.lay();
        mine.lookX = 1; mine.lookY = 0.8f;
        mine.step(k, 0, 0, dt);
        int i = rival - place * Rivals.EACH;
        cat.step(dt, k.x, k.y, 0.5f * (float) Math.sin(clock));
        host.step(dt, nodeX(i), nodeY(i), 0.4f * (float) Math.sin(clock * 0.8f + 1));
        sky.step(dt, 0.45f, 0.03f);
        // A slow comb goes through the sky, so that it lives.
        float a = clock * 0.23f, x = 5 + 5.5f * (float) Math.sin(a), y = 6 + (tall - 8) * (0.5f + 0.5f * (float) Math.sin(a * 0.71f));
        sky.drag(x, y, 5.5f * (float) Math.cos(a) * 0.23f * dt, (tall - 8) * 0.355f * (float) Math.cos(a * 0.71f) * 0.23f * dt, 0.7f);
    }

    private void scene() {
        float k = Math.max(1, wide / 11.6f);
        int[][] second = {{0xb58878, 0x5c2a28, 0xa54f3a}, {0xf4ecd8, 0x1c4650, 0x3c8482}, {0xc9c47c, 0x475728, 0xb4b765}, {0xa6a5c0, 0x3a3d5a, 0x787a9c}, {0xe9b995, 0x7c3b27, 0xd98a58}, {0x90a5c4, 0x151e38, 0x334870}};
        if (place == 5) {
            Art.Cut disc = art.get("disc");
            for (int i = 0; i < 6; i++) art.shade(disc, 7.5f, tall * 0.66f, 2.55f + 0.27f * i, 0, 1, 0xbfd0ea, 0.075f);
            art.lay(disc, plain, 7.5f, tall * 0.66f, 2.4f, 0, 1, 0xf2ead2, 0xffffff, 1);
        }
        float[] base = {1.35f, 0.62f, 0};
        for (int i = 0; i < 3; i++) {
            Art.Paper p = new Art.Paper(land, i, 2);
            // The ground stays under the creatures' feet, however wide the screen.
            float y = base[i] * k - 1.6f * (k - 1);
            art.shade(strips[i], 5.1f, y + 0.12f * k, k, 0, 1, 0x1c1420, 0.22f);
            art.lay(strips[i], p, 5, y, k, 0, 1, 0xffffff, second[place][i], 1);
        }
    }

    /** A thing that can be won or worn, as a small picture. */
    private void gear(int kind, int i, float x, float y, float size, float a, float alpha) {
        if (kind == Gear.SHAPE) {
            other.shape = i;
            other.paper = sheet(save.myPaper);
            other.accent = Gear.ACCENT[save.myPaper];
            other.size = 0.30f * size;
            other.lookX = 0.3f; other.lookY = 0.6f; other.blink = 1;
            art.shade(art.get("kite" + i), x + 0.07f, y - 0.09f, 0.30f * size, a, 1, 0x1c1420, 0.28f);
            other.body(art, x, y, 1.57f + a, plain, false);
        } else if (kind == Gear.PAPER) {
            Art.Cut c = art.get("sign");
            art.shade(c, x + 0.07f, y - 0.09f, 0.58f * size, a, 1, 0x1c1420, 0.3f);
            art.lay(c, sheet(i), x, y, 0.56f * size, a, 1, 0xffffff, 0xffffff, 1);
        } else if (kind == Gear.THREAD) {
            Art.Cut c = art.get("spool");
            art.shade(c, x + 0.07f, y - 0.09f, 0.6f * size, a, 1, 0x1c1420, 0.3f);
            art.lay(c, wood, x, y, 0.6f * size, a + clock * 0.3f, 1, 0xffffff, Gear.LINE[i], 1);
        } else {
            Kite k = shown2;
            k.strands = 0;
            other.tail = i;
            other.paper = sheet(save.myPaper);
            other.accent = Gear.ACCENT[save.myPaper];
            other.size = 0.44f * size * 0.95f;
            other.shape = 1;
            size *= 1.75f;
            for (int q = 0; q < other.rope.n; q++) {
                other.rope.x[q] = x + 0.10f * size * (float) Math.sin(q * 0.55f + clock * 2) ;
                other.rope.y[q] = y + (0.62f - q * 0.092f) * size;
                if (q < other.twin.n) { other.twin.x[q] = other.rope.x[q] + 0.02f * q * size; other.twin.y[q] = other.rope.y[q]; }
            }
            if (i == 0) {
                Art.Cut b = art.get("bow");
                for (int q = 0; q < 3; q++) art.lay(b, plain, x + 0.08f * (float) Math.sin(q + clock * 2), y + (0.45f - q * 0.45f) * size, 0.42f * size, 0, 1, own(), 0xffffff, 1);
            } else other.ribbon(art, plain);
        }
    }

    private final Kite shown2 = new Kite();

    private void thread(float x1, float y1, float x2, float y2, float sag, int colour, float thick, String kind) {
        Art.Cut t = art.get(kind);
        float px = x1, py = y1, at = 0;
        for (int i = 1; i <= 16; i++) {
            float f = i / 16f, x = x1 + (x2 - x1) * f, y = y1 + (y2 - y1) * f - sag * 4 * f * (1 - f), dx = x - px, dy = y - py, l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-5f;
            float nx = -dy / l * thick, ny = dx / l * thick;
            art.strand(t, plain, px, py, nx, ny, x, y, nx, ny, at, at + Math.min(1, l * 1.2f), colour, 1);
            at += l * 1.2f;
            px = x; py = y;
        }
    }

    private void drawPage() {
        scene();
        cat.draw(art, plain, wood, own());
        host.draw(art, plain, wood, theirs());
        mine.shadow(art, pet, 0.16f, -0.22f, 0.22f);
        mine.line(art, pet, plain, 0, 0);
        int base = place * Rivals.EACH, now = save.done - base;
        // The string of rivals, from the first to the last; yours up to where you got.
        for (int i = 1; i < Rivals.EACH; i++) thread(nodeX(i - 1), nodeY(i - 1), nodeX(i), nodeY(i), 0.35f, i <= now ? own() : 0xd9c6a2, i <= now ? 0.06f : 0.045f, i <= now ? "glass" : "thread");
        thread(7.65f, 2.5f, nodeX(0), nodeY(0), 0.2f, 0xd9c6a2, 0.045f, "thread");
        for (int i = Rivals.EACH - 1; i >= 0; i--) {
            int r = base + i;
            float x = nodeX(i), y = nodeY(i), sway = 0.10f * (float) Math.sin(clock * 1.3f + i * 1.7f);
            boolean beaten = r < save.done, next = r == save.done;
            float s = (0.78f + 0.22f * squeeze()) * (next ? 1.3f + 0.05f * (float) Math.sin(clock * 3) : beaten ? 0.85f : 0.98f) * (held == HOLD + i ? 0.92f : 1);
            dress(other, r);
            other.size = Look.SIZE * 0.82f * s;
            other.lookX = pet.x - x; other.lookY = pet.y - y; other.blink = (clock + i) % 3.1f < 0.12f ? -1 : 1;
            if (Rivals.pair(r)) {
                int was = other.shape;
                other.shape = (was + 3) % 5;
                art.shade(art.get("kite" + other.shape), x + 0.75f, y + 0.45f, other.size * 0.8f, sway + 0.3f, 1, 0x1c1420, 0.25f);
                other.size *= 0.8f;
                other.body(art, x + 0.62f, y + 0.62f, 1.57f + sway + 0.3f, plain, false);
                other.size /= 0.8f;
                other.shape = was;
            }
            float a = 1.57f + sway + (beaten ? 2.5f : 0);
            // What it gives up hangs beside it, with the face of its flyer.
            float side = x > 5 ? 1 : -1, gx = x + side * -2.05f * (next ? 1.12f : 0.96f), gy = y - 0.5f;
            if (r <= save.done) spot(HOLD + i, x - side * 0.6f, y, 1.7f);
            int[] p = Gear.PRIZE[r];
            if (!beaten) {
                thread(x, y, gx, gy + (p[0] == Gear.TAIL ? 0.85f : 0.45f) * (next ? 1.2f : 0.85f), -0.05f, 0xcdb893, 0.025f, "thread");
            } else {
                art.shade(art.get("disc"), gx + 0.95f * side + 0.05f, gy + 0.27f, 0.62f, 0, 1, 0x1c1420, 0.3f);
                art.lay(art.get("disc"), save.clean[r] ? gold : sheet(0), gx + 0.95f * side, gy + 0.33f, 0.62f, 0, 1, save.clean[r] ? 0xffd06a : 0xffffff, 0, 1);
                art.lay(art.get("tick"), plain, gx + 0.95f * side, gy + 0.33f, 0.34f, 0, 1, 0xffffff, 0, 1);
            }
            art.shade(art.get("kite" + other.shape), x + 0.13f, y - 0.18f, other.size, a - 1.57f, 1, 0x1c1420, 0.25f);
            other.body(art, x, y, a, plain, beaten);
            if (!beaten) gear(p[0], p[1], gx, gy, next ? 1.2f : 0.85f, 0.5f * sway, 1);
            // After the last rival any of them can be flown against again.
            if (save.done >= Rivals.ALL && i % Rivals.EACH == Rivals.EACH - 1) print.card(art, plain, "Play", x, y - 1.28f, 0.34f, 4, own(), INK, 1);
            if (next) {
                // What to press; and the coach's face when a lesson comes first.
                float half = print.card(art, plain, "Play", x, y - 1.28f, 0.34f, 4, own(), INK, 1);
                if (waiting() >= 0) coachFace(x + half + 0.42f, y - 1.22f, 0.27f);
            }
        }
        mine.draw(art, pet, plain);
        title();
        // Marks below: the places to both sides, the shed, two players on one phone.
        if (place > 0) button(LEFT, "back", 1.05f, 1.18f + floor(), 0.62f, 13);
        if (place < Rivals.PLACES - 1 && save.done >= (place + 1) * Rivals.EACH) button(RIGHT, "next", 8.95f, 1.18f + floor(), 0.62f, 13);
        float low = 1.18f + floor();
        button(KIT, "shed", 3.1f, low, 0.62f, 0);
        face(COACH, 5, low, 0.62f);
        button(TWO, "two", 6.9f, low, 0.62f, 1);
        label("Kites", 3.1f, low - 0.86f);
        label("Coach", 5, low - 0.86f);
        label("2 players", 6.9f, low - 0.86f);
        button(SET, "gear", 9.05f, roof() - 1.0f, 0.5f, 13);
        if (place == Rivals.PLACES - 1 && save.done >= Rivals.ALL) {
            button(LONG, "long", 8.7f, 1.18f + floor(), 0.72f, 1);
            label("All 30", 8.7f, low - 0.86f);
            for (int i = 0; i < Math.min(30, save.best); i++) art.lay(art.get("bow"), plain, 5 + (i - (Math.min(30, save.best) - 1) / 2f) * 0.31f, roof() - 3.05f - 1.3f * squeeze(), 0.27f, 0, 1, 0xd8452f, 0xffffff, 1);
        }
        if (panel > 0.01f) drawPanel();
    }

    private void title() {
        Art.Cut t = art.get("title");
        float q = squeeze(), s = (4.6f + 2.8f * q) / t.w * 100, y = roof() - 1.5f - 0.85f * q, k = s, beads = roof() - 2.55f - 1.3f * q;
        art.shade(t, 4.75f, y - 0.12f, k, 0.02f, 1, 0x1c1420, 0.35f);
        art.lay(t, sheet(0), 4.65f, y, k, 0.02f, 1, 0xffffff, 0xffffff, 1);
        // The six places as beads.
        for (int i = 0; i < Rivals.PLACES; i++) {
            boolean here = i == place, open = save.done >= i * Rivals.EACH;
            art.lay(art.get("disc"), here ? sheet(0) : plain, 4.65f + (i - 2.5f) * 0.55f, beads, here ? 0.36f : 0.22f, 0, 1, open ? 0xffffff : 0x9a93a0, 0, open ? 1 : 0.55f);
        }
    }

    // ---- Buttons are cut paper too -------------------------------------------------------------------------------------------------------------------------

    private static final int NONE = 0, LEFT = 1, RIGHT = 2, TWO = 3, KIT = 4, SET = 5, SND = 6, TUN = 7, WND = 8, LONG = 9, AGAIN = 10, HOME = 11, GO = 12, OUT = 13, COACH = 14, SWITCH = 15, ON = 16, LEARN = 17, HOLD = 20, LESSON = 40, ITEM = 100;
    private int held;
    private final float[][] spot = new float[24][];
    private int spots;

    private void button(int id, String mark, float x, float y, float size, int paper) {
        boolean on = held == id;
        float s = size * (on ? 0.9f : 1), a = 0.05f * (float) Math.sin(clock * 1.1f + id);
        Art.Cut c = art.get("sign");
        art.shade(c, x + (on ? 0.03f : 0.08f), y - (on ? 0.04f : 0.11f), s * 1.02f, a, 1, 0x1c1420, 0.38f);
        art.lay(c, sheet(paper), x, y, s, a, 1, on ? 0xd8d0d0 : 0xffffff, 0xffffff, 1);
        art.shade(art.get(mark), x + 0.03f, y - 0.05f, s * 0.86f, a, 1, 0x1c1420, 0.5f);
        art.lay(art.get(mark), plain, x, y, s * 0.86f, a, 1, 0xffffff, 0xffffff, 1);
        spot(id, x, y, Math.max(0.85f, size * 1.15f));
    }

    private void spot(int id, float x, float y, float r) { if (spots < spot.length) spot[spots++] = new float[]{id, x, y, r}; }

    private int at(float x, float y) {
        int best = NONE;
        float d = 1e9f;
        for (int i = 0; i < spots; i++) {
            float q = Math.max(Math.abs(spot[i][1] - x), Math.abs(spot[i][2] - y)) / spot[i][3];
            if (q < 1 && q < d) { d = q; best = (int) spot[i][0]; }
        }
        return best;
    }

    private float panel;
    private boolean panelOpen;

    private void drawPanel() {
        spots = 0;
        float f = panel * panel * (3 - 2 * panel), y = roof() - 1.9f + (1 - f) * 5;
        Art.Cut c = art.get("sign");
        art.shade(c, 5.15f, y - 0.35f, 4.7f, 0, 1, 0x1c1420, 0.4f * f);
        Art.Paper p = new Art.Paper(papers, 14, 4);
        p.dense = 3;
        art.lay(c, p, 5, y - 0.1f, 4.6f, 0, 1, 0xffffff, 0xffffff, 1);
        float by = y - 1.2f;
        button(SND, save.sound ? "sound" : "hush", 2.6f, by, 0.85f, save.sound ? 0 : 13);
        button(TUN, save.tune ? "tune" : "quiet", 5, by, 0.85f, save.tune ? 0 : 13);
        button(WND, "wind" + save.level, 7.4f, by, 0.85f, save.level == 0 ? 4 : save.level == 1 ? 1 : 3);
        label("Sound", 2.6f, by - 1.12f);
        label("Music", 5, by - 1.12f);
        label(save.level == 0 ? "Easy" : save.level == 1 ? "Normal" : "Hard", 7.4f, by - 1.12f);
    }

    // ---- The shed -------------------------------------------------------------------------------------------------------------------------------------------

    private final float[] roll = new float[4], push = new float[4];
    private int row = -1;
    private float grabX, grabRoll, grabMove;
    private int[][] rack = new int[4][];
    private boolean leading;
    private float leadX, leadY, lastX, lastY;

    private void paintShed() {
        for (int k = 0; k < 4; k++) {
            boolean[] b = save.list(k);
            int n = 0;
            for (int i = 0; i < b.length; i++) if (b[i] || !(k == 1 && (i == 12 || i == 15 || i >= 16))) n++;
            int[] o = new int[n];
            int q = 0;
            // What you have comes first, then blanks for what is still out there.
            for (int i = 0; i < b.length; i++) if (b[i]) o[q++] = i;
            for (int i = 0; i < b.length; i++) if (!b[i] && !(k == 1 && (i == 12 || i == 15 || i >= 16))) o[q++] = i;
            rack[k] = o;
            // Opened where what you wear can be seen.
            int on = 0;
            for (int i = 0; i < n; i++) if (o[i] == save.mine(k)) on = i;
            roll[k] = Math.max(0, Math.min(Math.max(0, n * 2.15f - 9.6f), on * 2.15f - 4.3f));
            push[k] = 0;
        }
        fitPet(true);
    }

    private void fitPet(boolean place) {
        dress(mine);
        Kite k = calm.kites[0];
        Gear.fit(k, save.myShape, save.myLine);
        calm.top = tall - 2.3f;
        calm.ground = rackY(0) + 1.1f;
        k.hx = 5; k.hy = rackY(0) + 1.6f;
        if (place) {
            k.x = 5; k.y = tall * 0.74f; k.vx = k.vy = 0; k.a = 1.57f; k.strands = 3; k.cut = false;
            k.lay();
            mine.reset(k.x, k.y - 0.7f);
        }
    }

    private float rackY(int k) { return floor() + 1.15f + (3 - k) * Math.min(2.35f, tall * 0.108f); }

    private void stepShed(float dt) {
        Kite k = calm.kites[0];
        if (leading) {
            float ax = leadX - k.x, ay = leadY - k.y, l = (float) Math.sqrt(ax * ax + ay * ay), p = Math.min(1, Math.max(0, l - 0.08f) / 1.1f);
            k.hold = true;
            k.cx = l < 0.01f ? 0 : ax / l * p; k.cy = l < 0.01f ? 0 : ay / l * p;
        } else {
            // It shows itself: a figure of eight.
            float ty = (k.hy + 2 + tall - 2) / 2 + 0.3f, tx = 5 + 3.1f * (float) Math.sin(clock * 1.5f), yy = ty + 2.0f * (float) Math.sin(clock * 3);
            float ax = tx - k.x, ay = yy - k.y, l = (float) Math.sqrt(ax * ax + ay * ay) + 0.01f, p = Math.min(1, l / 1.4f);
            k.hold = true;
            k.cx = ax / l * p; k.cy = ay / l * p;
        }
        for (float left = dt; left > 1e-5f; left -= Duel.STEP) calm.step(Math.min(left, Duel.STEP));
        mine.lookX = k.cx; mine.lookY = k.cy;
        mine.step(k, 0, 0, dt);
        sky.drag(k.x, k.y, k.vx * dt, k.vy * dt, 0.34f);
        sky.step(dt, 0.35f, 0.04f);
        for (int i = 0; i < 4; i++) {
            if (row != i) { roll[i] += push[i] * dt; push[i] *= (float) Math.exp(-dt * 4); }
            float most = Math.max(0, rack[i].length * 2.15f - 9.6f), r = Math.max(0, Math.min(most, roll[i]));
            if (row != i) roll[i] += (r - roll[i]) * Math.min(1, dt * 12);
        }
    }

    private void drawShed() {
        Kite k = calm.kites[0];
        art.shade(art.get("spool"), k.hx + 0.09f, k.hy - 0.1f, 0.5f, clock, 1, 0x1c1420, 0.3f);
        art.lay(art.get("spool"), wood, k.hx, k.hy, 0.5f, k.length() * 0.8f, 1, 0xffffff, own(), 1);
        mine.shadow(art, k, 0.16f, -0.22f, 0.24f);
        mine.line(art, k, plain, 0, 0);
        mine.draw(art, k, plain);
        for (int r = 0; r < 4; r++) {
            float y = rackY(r);
            thread(5 - wide / 2 - 0.2f, y + 0.95f, 5 + wide / 2 + 0.2f, y + 0.95f, 0.08f, 0xe9dcc2, 0.04f, "thread");
            for (int i = 0; i < rack[r].length; i++) {
                float x = 1.2f + i * 2.15f - roll[r];
                if (x < 5 - wide / 2 - 1.4f || x > 5 + wide / 2 + 1.4f) continue;
                int g = rack[r][i];
                boolean have = save.list(r)[g], on = save.mine(r) == g;
                float a = 0.05f * (float) Math.sin(clock * 1.2f + i + r), s = on ? 0.98f : 0.82f;
                if (held == ITEM + r * 30 + i) s *= 0.92f;
                if (!have) {
                    // A blank where something still to win will hang.
                    String c = r == 0 ? "kite" + g : r == 1 ? "sign" : r == 2 ? "spool" : "bow";
                    art.shade(art.get(c), x, y, (r == 0 ? 0.28f : r == 1 ? 0.56f : r == 2 ? 0.6f : 0.6f) * 0.8f, a, 1, place == 5 ? 0x8fa3c8 : 0x3a3040, 0.17f);
                    continue;
                }
                if (on) {
                    art.lay(art.get("disc"), gold, x, y, 1.62f, a, 1, 0xffdc8c, 0xffffff, 1);
                }
                gear(r, g, x, y, s, a, 1);
                spot(ITEM + r * 30 + i, x, y, 0.98f);
            }
        }
        button(HOME, "back", 1.05f, roof() - 1.0f, 0.55f, 13);
    }

    // ---- The print and the prize -----------------------------------------------------------------------------------------------------------------------------

    private void drawAward() {
        // The sheet comes down on the sky, is pressed, and is pulled off with the sky on it.
        float t = time, down = ease((t) / 0.5f), press = t > 0.5f && t < 0.75f ? (float) Math.sin((t - 0.5f) * 12.6f) * 0.05f : 0, turn = ease((t - 0.85f) / 0.55f);
        float cy = tall * 0.60f, y = cy + (1 - down) * tall * 0.9f, s = 3.5f - press;
        Art.Cut c = art.get("sign");
        float a = -0.05f + 0.12f * (1 - down), flat = Math.abs((float) Math.cos(turn * 3.1416f));
        if (prize == Rivals.ALL - 1 && fresh) parade(t);
        art.shade(c, 5.2f, y - 0.35f - (float) Math.sin(turn * 3.14f) * 0.5f, s * 1.02f, a, 1, 0x1c1420, 0.42f);
        Art.Paper p = plain;
        if (turn > 0.5f) { p = new Art.Paper(sheet[1], 0, 1); p.whole = true; }
        art.tilt(c, p, 5, y, s, a, Math.max(0.02f, flat), 0xffffff, 0xffffff);
        if (two && turn > 0.5f) {
            // Two players: the winner's creature holds the print.
            Beast b = match.won[0] >= match.need ? match.beasts[0] : match.beasts[1];
            float f = ease((t - 1.5f) / 0.4f);
            if (f > 0) b.face(art, 5, cy - 4.4f, 1.5f * f, 0.1f * (float) Math.sin(clock * 6));
        }
        if (prize >= 0) {
            float f = ease((t - 1.6f) / 0.45f);
            if (f > 0) {
                int[] g = Gear.PRIZE[prize];
                float gy = cy - 4.9f, k = f * (1 + 0.25f * (float) Math.sin(f * 3.14f));
                art.shade(art.get("disc"), 5.1f, gy - 0.15f, 2.7f * k, 0, 1, 0x1c1420, 0.4f);
                art.lay(art.get("disc"), gold, 5, gy, 2.6f * k, 0.1f * (float) Math.sin(clock), 1, 0xffdc8c, 0xffffff, 1);
                gear(g[0], g[1], 5, gy, (g[0] == Gear.TAIL ? 1.35f : 1.75f) * k, 0.08f * (float) Math.sin(clock * 1.6f), 1);
            }
        }
        if (t > 2.3f) button(two ? AGAIN : RIGHT, two ? "again" : "next", two ? 6.6f : 5, 2.1f + floor(), 0.95f * ease((t - 2.3f) / 0.3f), 0);
        if (t > 2.6f) label(two ? "Again" : "Next", two ? 6.6f : 5, 0.86f + floor());
        if (two && t > 2.6f) label("Back", 3.4f, 0.86f + floor());
        if (prize >= 0 && match.told) {
            // How the kites were cut, all told.
            int above = match.reasons[Why.OVER], low = match.reasons[Why.LOW];
            String say = above > 0 ? above + (above == 1 ? " cut from above" : " cuts from above") + (low > 0 ? ", " + low + " low" : "") : low > 0 ? low + (low == 1 ? " low cut" : " low cuts") : null;
            print.card(art, plain, "You win!", 5, roof() - 1.45f, 0.5f, 9, own(), deep(own()), ease((t - 0.9f) / 0.3f));
            if (say != null && above + low == match.won[0]) print.card(art, plain, say, 5, roof() - 2.65f, 0.38f, 9, own(), INK, ease((t - 1.2f) / 0.3f));
        }
        if (two && t > 2.3f) button(HOME, "back", 3.4f, 2.1f + floor(), 0.95f, 13);
    }

    /** After the very last rival every kite of the thirty comes by, on one long string. */
    private void parade(float t) {
        float px = 0, py = 0;
        for (int i = 0; i < Rivals.ALL; i++) {
            float at = (t - 0.4f) * 2.6f - i * 1.7f, turn = 13.4f, lap = (float) Math.floor(at / turn), f = at - lap * turn;
            if (at < 0 || lap > 3) continue;
            boolean right = ((int) lap & 1) == 0;
            float x = right ? f - 1.7f : 11.7f - f, y = tall * (0.93f - 0.15f * lap) + 0.5f * (float) Math.sin(at * 0.9f);
            dress(other, i);
            other.size = Look.SIZE * 0.62f;
            other.lookX = 5 - x; other.lookY = tall * 0.6f - y; other.blink = 1;
            if (px != 0 && Math.abs(px - x) < 3) thread(px, py, x, y, 0.12f, 0xe9dcc2, 0.03f, "thread");
            px = x; py = y;
            float a = 0.25f * (float) Math.sin(clock * 3 + i);
            art.shade(art.get("kite" + other.shape), x + 0.1f, y - 0.14f, other.size, a, 1, 0x1c1420, 0.25f);
            other.body(art, x, y, 1.57f + a, plain, false);
        }
    }

    static float ease(float t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

    private void drawLost() {
        float f = ease((time - 0.15f) / 0.35f);
        // A card with both faces and the kites each side has left; on the long line, a bow for each one beaten, and pale ones up to the best yet.
        Art.Cut c = art.get("sign");
        float cy = tall * 0.70f - 0.6f, k = 3.0f * f;
        art.tilt(c, null, 5.15f, cy - 0.2f, k, 0.02f, 1.55f, 0x1c1420, 0);
        art.tilt(c, plain, 5, cy, k, 0.02f, 1.55f, 0xffffff, 0xffffff);
        if (endless) {
            if (streak + save.best == 0) match.beasts[1].face(art, 5, cy, 1.2f * f, 0.06f * (float) Math.sin(clock * 6));
            int most = Math.min(30, Math.max(streak, save.best)), rows = Math.max(1, (most + 9) / 10);
            for (int i = 0; i < most; i++) {
                int row = i / 10, n = Math.min(10, most - row * 10);
                art.lay(art.get("bow"), plain, 5 + (i % 10 - (n - 1) / 2f) * 0.72f, cy + ((rows - 1) / 2f - row) * 1.0f, 0.62f * f, 0, 1, i < streak ? 0xd8452f : 0xb9aa94, 0xffffff, i < streak ? 1 : 0.45f);
            }
        } else {
            for (int s = 0; s < 2; s++) {
                float x = s == 0 ? 2.7f : 7.3f, y = tall * 0.70f, big = (s == 0 ? 0.8f : 1.05f) * f;
                match.beasts[s].face(art, x, y, big, s == 0 ? -0.12f : 0.06f * (float) Math.sin(clock * 6));
                for (int i = 0; i < match.need; i++) kiteOf(s, i, x + (i - (match.need - 1) / 2f) * 1.0f, y - 1.95f, 1.15f * f);
            }
        }
        if (endless) {
            String say = streak == 0 ? "No kite cut" : streak == 1 ? "1 kite cut" : streak + " kites cut";
            print.card(art, plain, streak > 0 && streak >= save.best ? say + ". Your best!" : say, 5, Math.min(cy + 3.75f, roof() - 1.3f), 0.48f, 9, own(), INK, f);
        } else {
            float ky = Math.min(cy + 3.75f, roof() - 1.3f);
            print.card(art, plain, "They win", 5, ky, 0.56f, 9, deep(match.looks[1].line), deep(match.looks[1].line), f);
        }
        if (tip > 0) {
            float ty = tall * 0.48f - 3.15f, g = ease((time - 0.7f) / 0.3f);
            String[] say = Why.TIP[tip];
            print.strip(art, plain, 5.75f, ty, 3.75f, 1.0f, 0xb8923c, g);
            for (int i = 0; i < 2; i++) {
                float high = Math.min(0.36f, 0.36f * 7 / print.width(say[i], 0.36f));
                print.write(art, plain, say[i], 5.75f, ty + (i == 0 ? 0.26f : -0.60f), high, INK, g);
            }
            coachFace(1.45f, ty + 0.05f, 0.75f * g);
            if (g > 0.5f) {
                float half = print.card(art, plain, "Practice this", 5.6f, ty - 1.85f, 0.36f, 7, own(), INK, g);
                for (float q = -1.4f; q <= 1.5f; q += 1.4f) spot(LEARN, 5.6f + q, ty - 1.85f, 0.8f);
            }
        }
        button(AGAIN, "again", 6.4f, tall * 0.48f, 1.35f * f, 0);
        button(HOME, "back", 3.4f, tall * 0.48f, 0.95f * f, 13);
        label("Try again", 6.4f, tall * 0.48f - 1.62f);
        label("Back", 3.4f, tall * 0.48f - 1.24f);
    }

    /** Kites side s still has, the one in the air among them. */
    private int left(int s) { return Math.max(0, match.need - match.won[1 - s]); }

    /** Kite i of those side s brought: ready, or gone, with only its mark left. One that has just been cut drops away. */
    private void kiteOf(int s, int i, float x, float y, float size) {
        int have = left(s);
        boolean lost = i >= have;
        float k = size * 0.25f, fall = lost && i == have && state == FLY ? Math.min(1, since / 0.9f) : 1;
        if (lost) {
            Art.Cut mark = art.get("kite" + match.looks[s].shape);
            art.lay(mark, plain, x, y, k * 0.86f, 0, 1, 0xffffff, 0xffffff, 0.38f);
            art.shade(mark, x, y, k * 0.62f, 0, 1, 0x1c1420, 0.22f);
        }
        if (lost && fall >= 1) return;
        float way = s == 0 ? -1 : 1, px = x + (lost ? way * fall * 0.5f : 0), py = y - (lost ? 2.6f * fall * fall : 0), a = lost ? way * 2.4f * fall : 0, seen = lost ? Math.min(1, 3 - 3 * fall) : 1;
        // A pair flies as one.
        for (int q = s == 1 && match.n == 3 ? 2 : s; q >= s; q--) {
            // Of the pair in the air, one may be gone already.
            if (!lost && i == have - 1 && state == FLY && match.n == 3 && s == 1 && match.state == Match.FIGHT && match.d.kites[q].cut) continue;
            Look l = match.looks[q];
            Art.Cut c = art.get("kite" + l.shape);
            boolean pair = s == 1 && match.n == 3;
            float b = (l.shape == 4 ? k * 0.8f : k) * (pair ? 0.56f : 1), ox = pair ? q > s ? 0.2f : -0.2f : 0, oy = pair ? q > s ? 0.1f : -0.1f : 0;
            art.shade(c, px + ox + 0.05f, py + oy - 0.07f, b, a, 1, 0x1c1420, 0.32f * seen);
            art.lay(c, l.paper, px + ox, py + oy, b, a, 1, 0xffffff, l.accent, seen);
        }
    }

    /** What is left of a line: three strands that part one by one. */
    private void strands(int s, int kite, float x, float y) {
        Kite k = match.d.kites[kite];
        Art.Cut c = art.get("glass");
        int have = k.cut ? 0 : (int) Math.ceil(k.strands);
        for (int i = 0; i < 3; i++) {
            float x1 = x + (s == 0 ? i : -i - 1) * 0.5f + 0.04f, x2 = x1 + 0.42f;
            art.strand(c, plain, x1, y, 0, 0.075f, x2, y, 0, 0.075f, 0.1f, 0.12f, 0xfffaf0, i < have ? 0.8f : 0.4f);
            if (i < have) art.strand(c, plain, x1 + 0.03f, y, 0, 0.05f, x2 - 0.03f, y, 0, 0.05f, 0, 0.5f, match.looks[s].line, 1);
        }
    }

    /** The count: each side's face, the kites it has left, and what is left of the line in the air. Whoever has more is ahead. */
    private void drawCount() {
        float y = roof() - 0.85f;
        if (match.drill != null) {
            // A bow for each time it went well.
            Drill l = match.drill;
            coachFace(0.95f, y, 0.5f);
            for (int i = 0; i < l.need; i++) {
                float bx = 9.2f - (l.need - 1 - i) * 0.95f;
                art.shade(art.get("bow"), bx + 0.05f, y - 0.07f, 0.95f, 0, 1, 0x1c1420, 0.3f);
                art.lay(art.get("bow"), plain, bx, y, 0.95f, 0, 1, i < l.good ? 0xe4a92e : 0xe9dfcc, 0xffffff, i < l.good ? 1 : 0.75f);
            }
        } else for (int s = 0; s < 2; s++) {
            float way = s == 0 ? 1 : -1, x = s == 0 ? 0.72f : 9.28f;
            boolean glad = since < 1.6f && match.state == Match.FALL && match.last == s;
            match.beasts[s].face(art, x, y, glad ? 0.5f + 0.05f * (float) Math.sin(clock * 14) : 0.46f, glad ? 0.16f * (float) Math.sin(clock * 11) : 0);
            for (int i = match.need - 1; i >= 0; i--) kiteOf(s, i, x + way * (1.12f + i * 0.92f), y + 0.12f, 1);
            if (state == FLY) for (int q = s; q <= (s == 1 ? match.n - 1 : 0); q++) strands(s, q, x + way * 0.68f, y - 0.52f - (q - s) * 0.2f);
        }
        if (state != FLY) return;
        ask += ((paused ? 1 : 0) - ask) * 0.25f;
        if (!paused) {
            button(HOME, "still", 5, roof() - 0.7f, 0.3f, 13);
            spots = 0;
            spot(HOME, 5, roof() - 0.6f, 0.6f);
        }
        if (ask > 0.02f) {
            // Tapping anywhere but on the way out goes on with the match.
            button(GO, "next", 6.2f, tall * 0.55f, 1.35f * ask, 0);
            button(OUT, "back", 3.3f, tall * 0.55f, 0.95f * ask, 13);
            label(match.drill != null ? "End lesson" : "Leave", 3.3f, tall * 0.55f - 1.35f);
            label("Go on", 6.2f, tall * 0.55f - 1.7f);
            if (!two && !endless && match.drill == null && ask > 0.5f) onOff(4.4f, tall * 0.55f - 3.1f);
            if (!paused) { spots = 0; spot(HOME, 5, roof() - 0.6f, 0.6f); }
        }
    }

    /** A few words in plain print: what to do, or how the round went and why. */
    private float veil = 1;
    private String last;

    private void drawWord() {
        String word = null, why = null;
        float in = 0, high = 0.46f, x = 5;
        int colour = INK;
        int one = match.last;
        boolean big = false;
        if (match.state == Match.LOOK) return;
        if (match.drill != null) {
            word = match.drill.words;
            if (match.state == Match.RISE && match.drill.time < 2) word = Drill.NAME[match.drill.kind];
            if (word == null && match.coach != null && match.state == Match.FIGHT) { word = match.coach.word(); in = match.coach.in; } else in = 1;
            colour = INK;
        } else if (match.state == Match.FALL || match.state == Match.OVER) {
            boolean end = match.won[one] >= match.need;
            in = ease((since - (end ? 0.35f : 0.1f)) / 0.22f);
            word = two ? end ? "Winner!" : "Cut!" : end ? one == 0 ? "You win!" : "They win" : one == 0 ? "Cut!" : "Line lost!";
            if (match.told) why = Why.WORDS[match.reason];
            colour = deep(match.looks[one].line);
            big = true;
        } else if (match.state == Match.RISE && !two && match.need > 1 && Math.min(left(0), left(1)) == 1) {
            in = ease(match.time / 0.2f) * ease((1.15f - match.time) / 0.2f);
            word = left(0) == 1 ? "Last kite!" : "One more!";
            colour = deep(match.looks[left(0) == 1 ? 1 : 0].line);
            big = true;
        } else if (match.state == Match.FIGHT && since < 1.1f && match.n == 3 && (match.d.kites[1].cut || match.d.kites[2].cut)) {
            in = ease(since / 0.2f) * ease((1.1f - since) / 0.2f);
            word = "One left!";
            colour = deep(match.looks[0].line);
            big = true;
        } else if (match.coach != null && match.state == Match.FIGHT) {
            word = match.coach.word();
            in = match.coach.in;
        }
        if (word == null || in < 0.02f) return;
        if (big) high = 0.62f;
        if (two && word.equals("Winner!")) x = one == 0 ? 2.6f : 7.4f;
        high *= 0.8f + 0.2f * in;
        float y = roof() - 2.55f;
        // Your kite shows through when it flies behind a word.
        Kite me = match.d.kites[0];
        float near = Math.max(Math.abs(me.x - x) - print.width(word, high) / 2 - 0.4f, Math.abs(me.y - y) - 0.6f);
        veil += ((near < 0.6f && !me.cut && match.drill == null ? 0.6f : 1) - veil) * 0.15f;
        in *= veil;
        print.card(art, plain, word, x, y, high, 9.4f, big ? colour : match.drill != null ? 0xb8923c : own(), colour, in);
        if (why != null) print.card(art, plain, why, x, y - 1.32f, 0.36f, 9.4f, colour, INK, in * ease((since - 0.45f) / 0.25f));
    }

    private void label(String s, float x, float y) { print.card(art, plain, s, x, y, 0.23f, 2.3f, 0xcdb893, INK, 1); }

    /** The old tortoise's face on a button, and alone. */
    private final Beast old = new Beast();

    private void coachFace(float x, float y, float size) {
        tortoise(old, null);
        old.flip = 1;
        old.face(art, x, y, size, 0.05f * (float) Math.sin(clock * 1.7f));
    }

    private void face(int id, float x, float y, float size) {
        boolean on = held == id;
        float s = size * (on ? 0.9f : 1);
        Art.Cut c = art.get("sign");
        art.shade(c, x + 0.08f, y - 0.11f, s * 1.02f, 0, 1, 0x1c1420, 0.38f);
        art.lay(c, sheet(4), x, y, s, 0, 1, on ? 0xd8d0d0 : 0xffffff, 0xffffff, 1);
        coachFace(x, y + 0.02f, s * 0.44f / 0.62f * 0.62f);
        spot(id, x, y, Math.max(0.85f, size * 1.15f));
    }

    /** Where to fly: the outline of your own kite, breathing. */
    private void ghost(float x, float y) {
        Art.Cut c = art.get("kite" + save.myShape);
        float k = Look.SIZE * (1 + 0.05f * (float) Math.sin(clock * 5));
        art.shade(c, x, y, k, 0, 1, 0xffffff, 0.75f);
        art.shade(c, x, y, k * 0.82f, 0, 1, own(), 0.42f);
    }

    /** The painted hand shows a movement below the kites. */
    private void hand(int kind) {
        if (kind == Drill.NONE) return;
        float t = clock % 1.8f / 1.8f, go = ease((t - 0.2f) / 0.45f), x = 5, y = 4.6f, size = 1.15f, in = Math.min(1, t * 8) * Math.min(1, (1 - t) * 8);
        if (kind == Drill.UP) y += 2.8f * go;
        else if (kind == Drill.DOWN) y += 2.8f * (1 - go);
        else if (kind == Drill.ACROSS) x += -1.6f + 3.4f * go;
        else if (kind == Drill.SWING) { x += 1.8f * (float) Math.sin(clock * 5); in = 1; }
        else { float up = ease((t - 0.3f) / 0.2f); y += 0.7f * up; size *= 1 + 0.18f * up; }
        // Never on the place where the lines meet.
        float[] q = match.met();
        if (q != null && q[1] < 7.5f && Math.abs(q[0] - 5) < 2.2f) x += q[0] < 5 ? 2.4f : -2.4f;
        Art.Cut c = art.get("hand");
        art.shade(c, x + 0.12f + (size - 1.15f) * 2, y - 0.15f - (size - 1.15f) * 2, size, 0.1f, 1, 0x1c1420, 0.35f * in);
        art.lay(c, plain, x, y, size, 0.1f, 1, 0xf6d3b4, 0xffffff, in);
    }

    /** The look back: the moment that decided it, ringed, with the reason. */
    private void drawLook() {
        float[] q = match.met();
        boolean own = match.last == 1;
        float in = ease(match.time / 0.25f), ring = ease(match.stood / 0.2f);
        if (q != null && match.stood > 0) for (int i = 0; i < 26; i++) {
            float a = i * 0.2417f, r = 1.25f + 0.5f * (1 - ring), b = a + 0.16f;
            art.strand(art.get("thread"), plain, q[0] + r * (float) Math.cos(a), q[1] + r * (float) Math.sin(a), 0.09f * (float) Math.cos(a), 0.09f * (float) Math.sin(a), q[0] + r * (float) Math.cos(b), q[1] + r * (float) Math.sin(b), 0.09f * (float) Math.cos(b), 0.09f * (float) Math.sin(b), 0.1f, 0.12f, 0xffd45e, ring);
        }
        String s = match.shownAt < match.stopAt ? "Look again" : Why.WORDS[match.reason];
        // Out of the way of kites that fly high.
        float y = roof() - 2.55f;
        for (Kite k : match.d.kites) if (!k.cut && k.y > roof() - 4.5f) y = 5.2f;
        float half = print.card(art, plain, s, 5.4f, y, 0.46f, 8, deep(match.looks[own ? 1 : 0].line), INK, in);
        coachFace(5.4f - half - 0.35f, y + 0.05f, 0.42f * in);
    }

    /** Which words end the lesson, and on to the rival or back to the coach. */
    private void drawLearnt() {
        float f = ease((time - 0.1f) / 0.3f), y = tall * 0.62f;
        boolean well = match.drill.good >= match.drill.need;
        coachFace(5, y + 2.2f, 1.25f * f);
        print.card(art, plain, well ? "Well done!" : "Good try!", 5, y, 0.6f * f + 0.01f, 9.2f, 0xb8923c, INK, f);
        String[] keep = Drill.KEEP[match.drill.kind];
        for (int i = 0; i < keep.length; i++) print.card(art, plain, keep[i], 5, y - 1.45f - i * 1.05f, 0.40f, 9.4f, 0xcdb893, INK, ease((time - 0.5f - 0.4f * i) / 0.25f));
        button(AGAIN, "again", 3.2f, y - 4.6f, 0.85f * f, 13);
        button(GO, "next", 6.6f, y - 4.6f, 1.1f * f, 0);
        label("Again", 3.2f, y - 5.75f);
        label(onward ? "Play" : "Coach", 6.6f, y - 6.05f);
    }

    // ---- The coach's page: every lesson, to be flown again ------------------------------------------------------------------------------------------------

    private float cardX(int k) { return k == 0 ? 5 : k % 2 == 1 ? 2.65f : 7.35f; }
    private float cardY(int k) { float gap = Math.min(4.1f, (roof() - 7.5f) / 3.2f); return roof() - 2.6f - gap * 0.62f - (k + 1) / 2 * gap; }

    private void drawSchool() {
        scene();
        old.x = 2.35f; old.y = 1.6f; old.flip = 1; old.size = 0.6f;
        tortoise(old, null);
        old.step(1 / 60f, 5, 12, 0.3f * (float) Math.sin(clock));
        old.draw(art, plain, wood, theirs());
        for (int k = 0; k < Drill.COUNT; k++) {
            float x = cardX(k), y = cardY(k), gap = cardY(1) - cardY(3), tall = Math.min(1.72f, gap * 0.44f) * (held == LESSON + k ? 0.95f : 1), half = 2.15f * (held == LESSON + k ? 0.95f : 1);
            print.strip(art, plain, x, y, half, tall, (save.learnt >> k & 1) != 0 ? 0xe4b24a : 0xcdb893, 1);
            small(k, x, y + tall * 0.22f, tall / 1.72f);
            float high = 0.31f, w = print.width(Drill.NAME[k], high), most = half * 2 - 0.5f;
            if (w > most) high *= most / w;
            print.write(art, plain, Drill.NAME[k], x, y - tall * 0.82f, high, INK, 1);
            if ((save.learnt >> k & 1) != 0) {
                art.lay(art.get("disc"), gold, x + half - 0.25f, y + tall - 0.2f, 0.62f, 0, 1, 0xffd06a, 0, 1);
                art.lay(art.get("tick"), plain, x + half - 0.25f, y + tall - 0.2f, 0.34f, 0, 1, 0xffffff, 0, 1);
            }
            if (spots < spot.length) spot[spots++] = new float[]{LESSON + k, x, y, 2.0f};
        }
        button(HOME, "back", 1.05f, roof() - 1.0f, 0.55f, 13);
        onOff(6.7f, roof() - 1.0f);
    }

    /** The coach's switch. */
    private void onOff(float x, float y) {
        float half = print.card(art, plain, save.coach ? "Coach on" : "Coach off", x, y, 0.36f, 5, save.coach ? 0x3f8f63 : 0x8a8088, INK, 1);
        coachFace(x + half + 0.5f, y + 0.02f, 0.36f);
        if (!save.coach) { Art.Cut t = art.get("thread"); float cx = x + half + 0.5f; art.strand(t, plain, cx - 0.5f, y - 0.5f, -0.05f, 0.05f, cx + 0.5f, y + 0.5f, -0.05f, 0.05f, 0.1f, 0.12f, 0xc8372d, 1); }
        for (float q = -1.2f; q <= 1.3f; q += 1.2f) spot(SWITCH, x + 0.3f + q, y, 0.75f);
    }

    private final Kite tiny = new Kite();

    /** One kite on its line, small, for the picture on a card. */
    private void mini(boolean own, float x, float y, float hx, float hy, float a, float s, boolean loose) {
        Kite k = tiny;
        k.hx = hx; k.hy = hy; k.x = x; k.y = y; k.taut = loose ? -0.6f : 1; k.coat = 5.5f;
        k.lay();
        float whole = k.length(), along = 0;
        for (int i = 1; i < Kite.N; i++) {
            float dx = k.lx[i] - k.lx[i - 1], dy = k.ly[i] - k.ly[i - 1], l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-5f, from = whole - along - l / 2;
            boolean g = from > k.glassTop() && from < k.glassEnd();
            float w = g ? 0.055f * s : 0.025f * s;
            art.strand(art.get(g ? "glass" : "thread"), plain, k.lx[i - 1], k.ly[i - 1], -dy / l * w, dx / l * w, k.lx[i], k.ly[i], -dy / l * w, dx / l * w, 0, 0.6f, g ? own ? own() : theirs() : 0xb9a67e, 1);
            along += l;
        }
        if (own) dress(other); else { other.shape = 3; other.paper = sheet(9); other.accent = 0xe4bd62; }
        other.size = 0.17f * s; other.blink = 1; other.lookX = own ? 1 : -1; other.lookY = 0;
        other.body(art, x, y, a, plain, false);
    }

    /** What each lesson is about, in one small picture. */
    private void small(int k, float x, float y, float s) {
        float d = 1.5f * s, l = y - 0.95f * s, h = y + 0.8f * s;
        Art.Cut burst = art.get("burst");
        if (k == Drill.MOVES) { mini(false, x + 0.35f * d, h - 0.25f * s, x + d, l, 1.7f, s, false); mini(true, x + 0.8f * d, y + 0.25f * s, x - d, l, 1.2f, s, false); }
        else if (k == Drill.ABOVE) { mini(false, x + 0.2f * d, y + 0.02f * s, x + 0.75f * d, l, 1.8f, s, false); mini(true, x + 0.62f * d, h + 0.05f * s, x - 0.75f * d, l, 1.2f, s, false); }
        else if (k == Drill.LETGO) { mini(true, x + 0.1f * d, y + 0.2f * s, x - 0.8f * d, l, 1.5f, s, true); mini(false, x - 0.55f * d, h, x + 0.9f * d, l, 2, s, false); art.lay(art.get("hand"), plain, x + 0.95f * d, y + 0.35f * s, 0.42f * s, 0.1f, 1, 0xf6d3b4, 0xffffff, 1); }
        else if (k == Drill.WHEN) {
            mini(true, x - 0.78f * d, y - 0.05f * s, x - 1.15f * d, l, 1.6f, s * 0.8f, false); mini(false, x - 0.35f * d, h - 0.1f * s, x - 0.1f * d, l, 1.8f, s * 0.8f, false);
            art.strand(art.get("thread"), plain, x, l, -0.02f, 0, x, h + 0.15f, -0.02f, 0, 0.1f, 0.12f, 0x6a5a50, 1);
            mini(true, x + 0.75f * d, y - 0.02f * s, x + 0.2f * d, l, 1.6f, s * 0.8f, true); mini(false, x + 0.35f * d, h - 0.1f * s, x + 1.15f * d, l, 2, s * 0.8f, false);
        } else {
            for (int i = 0; i < 3; i++) { float q = 0.24f * s * (i - 1); art.strand(art.get("thread"), plain, x - 0.95f * d, y + q, 0, 0.03f, x - 0.25f * d, y + q, 0, 0.03f, 0.1f, 0.12f, own(), 1); }
            creature(host, place); host.smug = true; host.flip = -1; host.face(art, x + 0.55f * d, y, 0.42f * s, 0); host.smug = false;
        }
    }

    /** What the coach says after a lost match: one thing that would have helped, and the lesson for it; not the same twice running. */
    private int advice() {
        int best = 0, second = 0;
        for (int i = Why.HELD; i < Why.ALL; i++) { int n = match.reasons[i]; if (n > 0 && (best == 0 || n > match.reasons[best])) { second = best; best = i; } else if (n > 0 && (second == 0 || n > match.reasons[second])) second = i; }
        return best == save.tip && second != 0 ? second : best == save.tip ? 0 : best;
    }

    /** A line's colour, dark enough to read on white paper. */
    private static int deep(int c) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        float k = Math.min(1, 115 / (0.3f * r + 0.59f * g + 0.11f * b + 1));
        return (int) (r * k) << 16 | (int) (g * k) << 8 | (int) (b * k);
    }

    // ---- Frames -------------------------------------------------------------------------------------------------------------------------------------------------

    public void frame(float dt) {
        if (gl == null || shown < 0) return;
        dt = Math.min(dt, 0.05f);
        clock += dt;
        time += dt;
        since += dt;
        input();
        turnPage(dt);
        panel += ((panelOpen ? 1 : 0) - panel) * Math.min(1, dt * 12);
        if (state == PAGE) stepPage(dt);
        else if (state == SHED) stepShed(dt);
        else if (state == SCHOOL) stepPage(dt);
        else if (match != null) {
            // The kites sink out of the way of the coach's words.
            if (state == LEARNT) match.d.top = Math.max(5.5f, match.d.top - 5 * dt);
            if ((cover < 0.5f || state != FLY) && !paused) match.step(dt);
            if (state == FLY && nextState < 0) if (match.drill != null) { if (match.drill.over) learnt(); } else if (match.state == Match.OVER) finish();
            sound.place(place, state == FLY, match == null ? 0 : match.heat);
        }
        draw();
    }

    private void turnPage(float dt) {
        if (coverWay > 0) {
            cover = Math.min(1, cover + dt * 3.2f);
            if (cover >= 1 && (load == null || load.ready)) open(false);
        } else if (coverWay < 0) {
            cover -= dt * 2.6f;
            if (cover <= 0) { cover = 0; coverWay = 0; }
        }
    }

    /** Plays without showing anything; for checks. */
    public boolean blind;

    private void draw() {
        sky.asleep = blind;
        if (blind) { spots = 0; if (state == FLY && match != null) { if (paused) spot(OUT, 3.3f, tall * 0.55f, 1.1f); else spot(HOME, 5, roof() - 0.6f, 0.6f); } return; }
        float sx = 2 * unit / w, sy = 2 * unit / h, ox = -5 * sx, oy = -1;
        if (match != null && state != PAGE && state != SHED && state != SCHOOL) {
            // Leans in on the cut, and shakes a little.
            float z = 1 + 0.14f * match.punch, px = match.punchX, py = match.punchY;
            float jx = match.shake * (float) Math.sin(clock * 71) * 0.6f, jy = match.shake * (float) Math.sin(clock * 83) * 0.6f;
            float lx = 5 + (px - 5) * (1 - 1 / z), ly = tall / 2 + (Math.max(0, Math.min(tall, py)) - tall / 2) * (1 - 1 / z);
            sx *= z; sy *= z;
            ox = -(lx + jx) * sx;
            oy = -(ly + jy) * sy;
        }
        spots = 0;
        gl.clear(0.9f, 0.86f, 0.78f, 1);
        sky.draw(sx, sy, ox, oy);
        art.view(sx, sy, ox, oy);
        float fx = 2 * unit / w, fy = 2 * unit / h;
        if (state == PAGE) drawPage();
        else if (state == SHED) drawShed();
        else if (state == SCHOOL) drawSchool();
        else if (match != null) {
            scene();
            match.drawGround(art, plain, wood);
            match.drawSky(art, plain);
            if (state == FLY && match.drill != null && match.drill.aimX >= 0 && match.state == Match.FIGHT) ghost(match.drill.aimX, match.drill.aimY);
            art.view(fx, fy, -5 * fx, -1);
            if (state == FLY) {
                drawWord();
                drawCount();
                float[] q = match.hint();
                if (q != null) {
                    Art.Cut c = art.get("hand");
                    art.shade(c, q[0] + 0.12f, q[1] - 0.15f, 1.15f, 0.1f, 1, 0x1c1420, 0.35f * q[2]);
                    art.lay(c, plain, q[0], q[1], 1.15f, 0.1f, 1, 0xf6d3b4, 0xffffff, q[2]);
                }
                if (match.state == Match.LOOK) drawLook(); else if (match.drill != null && match.state == Match.FIGHT) hand(match.drill.hand);
            } else if (state == LEARNT) drawLearnt();
            else if (state == AWARD) drawAward();
            else drawLost();
        }
        if (cover > 0) curtain(fx, fy);
        art.flush();
    }

    /** One big sheet slides across. */
    private void curtain(float fx, float fy) {
        art.view(fx, fy, -5 * fx, -1);
        float t = coverWay < 0 ? 2 - cover : cover, e = t < 1 ? ease(t) : 1 + ease(t - 1), x = 5 + (1 - e) * (wide + 8);
        Art.Cut c = art.get("sign");
        float s = Math.max(tall, wide) / 1.36f, a = 0.10f * (1 - e);
        Art.Paper p = new Art.Paper(papers, coverPaper, 4);
        p.dense = 3.2f;
        art.tilt(c, null, x + 0.4f, tall / 2 - 0.3f, s, a, (wide + 5) / (s * 1.6f), 0x1c1420, 0);
        art.tilt(c, p, x, tall / 2, s, a, (wide + 5) / (s * 1.6f), 0xffffff, 0xffffff);
    }

    // ---- Fingers ----------------------------------------------------------------------------------------------------------------------------------------------------

    private final float[] qx = new float[256], qy = new float[256];
    private final int[] qw = new int[256], qi = new int[256];
    private int qn, main = -1;
    private float downX, downY, firstX;

    /** From the screen, in its pixels, at any time. */
    public void touch(int what, int id, float x, float y) {
        synchronized (qx) {
            if (qn == qx.length) {
                // Never lose a lift: old moves go first.
                int k = 0;
                for (int i = 0; i < qn; i++) if (qw[i] != MOVE) { qw[k] = qw[i]; qi[k] = qi[i]; qx[k] = qx[i]; qy[k] = qy[i]; k++; }
                qn = Math.min(k, qx.length - 1);
            }
            qw[qn] = what; qi[qn] = id; qx[qn] = x; qy[qn] = y; qn++;
        }
    }

    private void input() {
        synchronized (qx) {
            for (int i = 0; i < qn; i++) if (qw[i] == 9) goBack(); else if (qw[i] == 8) { if (state == FLY && match != null) { paused = true; match.letGo(); } } else finger(qw[i], qi[i], (qx[i] - w / 2f) / unit + 5, (h - qy[i]) / unit);
            qn = 0;
        }
    }

    private void finger(int what, int id, float x, float y) {
        if (cover > 0.45f && coverWay != 0) { if (what != DOWN && match != null && state == FLY) match.touch(what, id, x, y); if (what != DOWN) { held = 0; leading = false; row = -1; } return; }
        if (what == DOWN) {
            int b = at(x, y);
            if (state == FLY && match != null && paused) { if (b != OUT && b != SWITCH) { paused = false; b = NONE; if (match.state == Match.LOOK) return; } }
            if (state == FLY && match != null && b == NONE) { match.touch(what, id, x, y); return; }
            // A drag may begin on the small mark on top as well: it only counts as a press when the finger leaves it at once.
            if (state == FLY && match != null && b == HOME) match.touch(what, id, x, y);
            if (main >= 0 && main != id) return;
            main = id;
            downX = x; downY = y;
            held = b;
            if (b != NONE && b < ITEM) sound.play(Sound.TAP, 0.6f, 1, 0);
            if (panelOpen && b == NONE) { panelOpen = false; held = 0; return; }
            if (state == SHED) {
                row = -1;
                for (int r = 0; r < 4; r++) if (Math.abs(y - rackY(r)) < 1.05f) { row = r; grabX = x; grabRoll = roll[r]; grabMove = 0; push[r] = 0; }
                if (row < 0 && b == NONE) { leading = true; leadX = calm.kites[0].x; leadY = calm.kites[0].y; }
                lastX = x; lastY = y;
            }
            return;
        }
        if (state == FLY && match != null && (id != main || held != OUT && held != SWITCH)) {
            if (id == main && what == UP && held == HOME && at(x, y) == HOME) match.letGo(); else match.touch(what, id, x, y);
            if (id != main) return;
        }
        if (id != main) return;
        if (what == MOVE) {
            if (state == SHED && row >= 0) {
                roll[row] = grabRoll + grabX - x;
                push[row] = push[row] * 0.6f + (lastX - x) * 60 * 0.4f;
                grabMove = Math.max(grabMove, Math.abs(x - grabX));
                if (grabMove > 0.35f) held = 0;
            } else if (state == SHED && leading) {
                Kite k = calm.kites[0];
                leadX += (x - lastX) * 1.9f; leadY += (y - lastY) * 1.9f;
                float ax = leadX - k.x, ay = leadY - k.y, l = (float) Math.sqrt(ax * ax + ay * ay);
                if (l > 3.2f) { leadX = k.x + ax / l * 3.2f; leadY = k.y + ay / l * 3.2f; }
            } else if (held != 0 && at(x, y) != held) held = 0;
            lastX = x; lastY = y;
            return;
        }
        main = -1;
        int b = held;
        held = 0;
        leading = false;
        row = -1;
        if (what == CANCEL) return;
        if (state == PAGE && b == NONE && !panelOpen && Math.abs(x - downX) > 2 && Math.abs(x - downX) > Math.abs(y - downY) * 1.5f) b = x > downX ? LEFT : RIGHT;
        if (state == PAGE && b >= HOLD && b < LESSON && Math.abs(x - downX) > 2) b = x > downX ? LEFT : RIGHT;
        if (b != NONE) press(b);
    }

    private void press(int b) {
        if (nextState >= 0) return;
        if (b >= ITEM) {
            int r = (b - ITEM) / 30, i = rack[r][(b - ITEM) % 30];
            save.wear(r, i);
            keep();
            fitPet(false);
            sound.play(Sound.WEAR, 0.7f, 0.94f + 0.04f * r, 0);
            return;
        }
        if (b >= LESSON) { teach(b - LESSON, false); return; }
        if (b >= HOLD) {
            int r = place * Rivals.EACH + b - HOLD;
            if (r > save.done) return;
            rival = r;
            two = endless = false;
            lesson = -1;
            if (r == save.done && waiting() >= 0) { teach(waiting(), true); return; }
            want(FLY, place);
            return;
        }
        switch (b) {
            case LEFT: if (state == PAGE && place > 0) want(PAGE, place - 1); break;
            case RIGHT:
                if (state == AWARD) {
                    // On to the next rival, by way of the page that shows it.
                    want(PAGE, fresh ? Math.min(Rivals.PLACES - 1, save.done / Rivals.EACH) : place);
                } else if (state == PAGE && place < Rivals.PLACES - 1 && save.done >= (place + 1) * Rivals.EACH) want(PAGE, place + 1);
                break;
            case COACH: want(SCHOOL, place); break;
            case SWITCH:
                save.coach = !save.coach;
                if (match != null && match.drill == null) { match.told = save.coach && !two && !endless; match.coach = match.told ? new Coach(save.teach) : null; }
                keep();
                break;
            case LEARN: teach(Why.LESSON[tip], true); break;
            case GO: if (state == LEARNT) { lesson = -1; want(onward ? FLY : SCHOOL, place); } break;
            case TWO: lesson = -1; two = true; endless = false; want(FLY, place); break;
            case LONG: lesson = -1; endless = true; two = false; streak = 0; want(FLY, place); break;
            case KIT: want(SHED, place); break;
            case SET: panelOpen = !panelOpen; break;
            case SND: save.sound = !save.sound; sound.on = save.sound; keep(); break;
            case TUN: save.tune = !save.tune; sound.music = save.tune; keep(); break;
            case WND: save.level = (save.level + 1) % 3; save.lost = 0; keep(); break;
            case AGAIN: if (endless) streak = 0; want(FLY, place); break;
            case HOME: if (state == FLY) { paused = true; match.letGo(); } else { lesson = -1; want(PAGE, place); } break;
            case OUT: want(lesson >= 0 && !onward ? SCHOOL : PAGE, place); lesson = -1; break;
            default:
        }
    }

    /** The phone's back gesture. */
    public void back() { synchronized (qx) { if (qn < qx.length) { qw[qn] = 9; qn++; } } }

    private void goBack() {
        if (nextState >= 0) return;
        if (panelOpen) panelOpen = false;
        else if (state == PAGE) device.exit();
        else if (state == FLY && !paused) { paused = true; if (match != null) match.letGo(); }
        else { boolean s = lesson >= 0 && !onward; lesson = -1; want(s ? SCHOOL : PAGE, place); }
    }

    /** The app was left for another: the match waits. */
    public void away() { synchronized (qx) { if (qn < qx.length) { qw[qn] = 8; qn++; } } }

    // ---- For checks ------------------------------------------------------------------------------------------------------------------------------------------------------

    public int state() { return state; }
    public void pair() { press(TWO); cover = 1; open(true); cover = 0; coverWay = 0; }
    Match match() { return match; }
    /** Starts a lesson at once. */
    public void lesson(int kind) { teach(kind, false); cover = 1; open(true); cover = 0; coverWay = 0; }
    public int done() { return save.done; }
    public void go(int state, int place, int rival) { this.rival = rival; two = false; endless = false; panelOpen = false; lesson = -1; want(state, place); cover = 1; open(true); cover = 0; coverWay = 0; }
}
