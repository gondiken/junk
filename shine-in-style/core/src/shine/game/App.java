package shine.game;

import shine.audio.Sound;
import shine.gfx.*;
import shine.sim.*;
import java.util.ArrayList;
import java.util.List;

/** The whole game: pages, play, story and the fingers. */
public final class App implements World.Ear {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    static final int HOME = 0, ROAD = 1, PLAY = 2, FOLK = 3, KIT = 4, LESSONS = 5, TALE = 6;
    /** Over the play: 0 nothing, else a card. */
    static final int PAUSE = 1, FALL = 2, CLEAR = 3, CHOICE = 4, AFTER = 5, OFFER = 6;
    private final Platform p; public final Sound sound = new Sound(); Save save; private Gl gl; private Pen pen; private Stock st; private Words words; Room[] rooms;
    private int w = 1080, h = 2340; float hw = 4.7f, hh = 10; int page = HOME, card, room; float t, pageT, cardT; Scene scene; World world; private final Dust dust = new Dust(); private boolean ready;
    private final Mesh ui = new Mesh(4000); private final List<Hit> hits = new ArrayList<Hit>();
    private static final class Hit { float x, y, rx, ry; int id; }
    static final int GO = 1, ROADB = 2, FOLKB = 3, KITB = 4, LESSONB = 5, SOUND = 6, MUSIC = 7, BACKB = 8, PAUSEB = 9, RESUME = 10, AGAIN = 11, LEAVE = 12, NEXT = 13, GIVE = 14, KEEP = 15, EXTRA = 16, COACH = 17, SKIP = 18, TEACH = 19, PREV = 20, MORE = 21, BEGIN = 22, ROOM = 100, FRIENDB = 200, FLAMEB = 220, LESSON = 240, GIVEL = 260, PIECEB = 280, FOLK1 = 300, MEMORY = 330;
    private int pressed; private float pressT;

    public App(Platform p) { this.p = p; save = Save.read(p.load()); sound.on(save.sound, save.music); }
    private void keep() { p.save(save.write()); }

    // ---- The phone's side ----------------------------------------------------------------------------------------------
    public void created(Gl g) {
        gl = g; pen = new Pen(gl); if (st == null) { st = new Stock(p); words = new Words(st, p); try { rooms = Room.read(new String(p.file("rooms.txt"), "UTF-8")); } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); } sound.load(p); } else st.lost();
        walls.clear(); if (world != null) scene = new Scene(pen, st, world, dust); ready = true;
    }
    public void resized(int w, int h) { this.w = w; this.h = h; hw = 4.7f; hh = hw * h / w; if (hh < 8.4f) { hh = 8.4f; hw = hh * w / h; } gl.viewport(w, h); }
    public void density(float d) { } private float cutTop, cutBottom; /** What a camera hole takes from the top and the bottom, in pixels. */ public void insets(float top, float bottom) { cutTop = top; cutBottom = bottom; } private double clock; public void clock(double now) { clock = now; }
    public void foreground() { sound.quiet(false); }
    public void background() { sound.quiet(true); if (page == PLAY && card == 0 && world != null && !world.fallen) card(PAUSE); keep(); fingers.clear(); if (world != null) world.steerX = world.steerY = 0; }
    public void back() { tasks.add(-1); }
    private final List<Integer> tasks = java.util.Collections.synchronizedList(new ArrayList<Integer>());
    private final List<float[]> touches = new ArrayList<float[]>();
    /** Fingers arrive on another thread; they are handled at the start of the next frame, with their own times. */
    public void touch(int kind, int id, float x, float y, double time) { synchronized (touches) { touches.add(new float[]{kind, id, x, y, (float) (time - base)}); } }
    private double base = -1; { base = System.nanoTime() / 1e9; }

    // ---- Moving between pages ------------------------------------------------------------------------------------------
    void go(int to) { if (to != PLAY && scene != null) { scene.close(); scene = null; world = null; } page = to; pageT = 0; card = 0; cardT = 0; scroll = 0; fingers.clear(); buffer = null; hint = null; says.clear(); floats.clear(); music(); }
    private void card(int c) { card = c; cardT = 0; if (world != null) { world.steerX = world.steerY = 0; } fingers.clear(); music(); }
    private void music() { int land = page == PLAY ? land(room) : page == TALE ? Math.min(5, tale) : Math.min(5, land(Math.min(44, save.open))); sound.scene(page == PLAY ? (world != null && world.great != null || room == 44 ? 3 : world != null && world.chase > 0 ? 2 : 1) : page == TALE ? 4 : 0, land); }
    /** Lessons are rooms 45 to 51, memories 52 to 63. */ private boolean isLesson() { return room >= 45 && room < Room.MEMORY; } private boolean story() { return room < 45; } private boolean memory() { return room >= Room.MEMORY; }
    static int land(int r) { if (r >= Room.MEMORY) return (r - Room.MEMORY) / 2; if (r >= 45) return 0; for (int i = 5; i >= 0; i--) if (r >= Story.FIRST[i]) return i; return 0; }
    private boolean extra; private int lessonFrom = -1, tries; private float clearT;
    /** Starts a room; from 45 on they are lessons. */
    void play(int r) { demo = false; if (scene != null) scene.close(); if (r != room) { tries = 0; extra = false; } room = r; int ls = isLesson() ? r - 44 : 0; World.Kit k = r >= 45 ? new World.Kit() : save.kit(); int gr = r < 45 ? (int) rooms[r].opt("great") - 1 : -1; if (gr >= 0 && save.ended == 1) { k.piece[gr] = 0; for (int i = 0; i < 2; i++) if (k.with[i] == gr) k.with[i] = -1; } told = 0; toldT = 0; about = null; found = -1; claimed = 0; if (r == 44) finalParty = true;
        world = new World(rooms[r], k, this); if (extra) { world.life++; world.extra = 1; } if (r == 44) crowd(); if (memory()) world.ally(land(r), 0); scene = new Scene(pen, st, world, dust); dust.clear(); go(PLAY); shownHint = 0; leaveT = 0; slow = 0; choice = 0; lessonDone = 0; lessonT = 0; hand = 0; bounced = false; if (ls == 0) lessonFrom = -1; music(); }
    private boolean finalParty; private int hand;
    /** At the end everybody who got something back stands with the child, and everybody who didn't comes out of the dark. */
    private void crowd() { world.friends.clear(); int n = 0; for (int i = 0; i < 5; i++) { if (save.piece[i] == 2) world.ally(i, n++); else if (save.piece[i] == 1) world.grudge(i); } }
    /** Whether a great one was visited again from the friends' page, and the room to return to from there. */
    private boolean backTo; private int kitFrom = -1;
    private void start(int r) { backTo = false; int l = Story.lesson(r); if (l > 0 && save.coach && (save.taught >> l & 1) == 0) { lessonFrom = r; play(44 + l); lessonFrom = r; card(OFFER); } else play(r); }
    // ---- Memories: what happened before, played again. They open as people come home. -----------------------------------
    private int told; private float toldT; private int memoryFrom = -1;
    /** People of a land still to bring home before its first (0) or second (1) memory opens; -1 while its great one hasn't been met. */
    private int missing(int land, int which) { if (save.open < Story.FIRST[land + 1]) return -1; int a = 0, n = 0; for (int i = Story.FIRST[land]; i < Story.FIRST[land + 1]; i++) { int c = rooms[i].people(); n += c; for (int k = 0; k < c; k++) if (save.folk.get(rooms[i].folk + k)) a++; } return Math.max(0, (which == 0 ? n * 3 / 4 : n) - a); }
    private boolean remembered(int m) { return (save.memory >> m & 1) != 0; }
    /** Offers a memory of this land that is open and still unseen. */
    private boolean offer(int land) { for (int w = 0; w < 1; w++) if (missing(land, w) == 0 && !remembered(land * 2 + w)) { play(Room.MEMORY + land * 2 + w); memoryFrom = land; card(OFFER); return true; } return false; }
    private void onward() { int l = memoryFrom; memoryFrom = -1; if (l >= 0 && l < 5) start(Story.FIRST[l + 1]); else { go(ROAD); scroll = -1; } }
    private void tell(float dt) { toldT += dt; int m = room - Room.MEMORY; Body f = world.friends.get(0); if (told == 0 && toldT > .9f) { told = 1; say(f, Story.MEMORY[m][0]); } else if (told == 1 && (world.chase > 0 ? world.hero.y > world.r.h * .5f : freed * 2 >= world.needed())) { told = 2; say(f, Story.MEMORY[m][1]); } else if (told == 2 && world.done) { told = 3; say(f, Story.MEMORY[m][2]); } }
    private int tale; private float taleT;
    // ---- The beginning: three pictures, then the game plays itself for a moment and shows its one rule ---------------------
    private static final float ZOOM = .76f; private int begun; private boolean demo, replay; private int step; private float stepT, stolen, homeY, press = -1; private Body first, second;
    private void begin(boolean again) { replay = again; begun = 0; plucked = 0; cast.clear(); made = null; dust.clear(); tale(-1); }
    private void showHow() {
        play(45); demo = true; step = 0; stepT = 0; press = -1; stolen = 0; first = world.all.get(1); second = world.all.get(0); world.safe = 999;
        first.x = 4.3f; first.y = 10.6f; second.x = 9.6f; homeY = world.hero.y + 1.1f; second.y = homeY + .3f; first.need = second.need = 2; first.seen = second.seen = true; first.still = 1.0f; second.still = 999;
    }
    private void endShow() { demo = false; hint = null; if (replay) go(LESSONS); else start(0); }
    private void next(int s) { step = s; stepT = 0; press = -1; }
    /** 0 the child walks, 1 they come, 2 they stop, 3 a finger taps the first one, 4 the light is away and the other takes a stone, 5 the finger taps on until everybody is back, 6 the end. */
    private void show(float dt) {
        World o = world; stepT += dt; o.steerX = o.steerY = 0; o.safe = 999; first.dry = second.dry = 0; Body aim = !first.free ? first : second; boolean near = Math.hypot(aim.x - o.hero.x, aim.y - o.hero.y) < 5.2f && aim.lit; if (step < 4) second.still = 999;
        if (step == 0) { hint = "Drag to walk."; first.still = 1; if (stepT > 1.2f && o.hero.y < homeY) o.steerY = .5f; if (stepT > 2.4f && o.hero.y >= homeY) { first.still = 0; next(1); } }
        else if (step == 1) { hint = "In the dark, they come for you."; if (first.lit && first.still <= 0 && stepT > 2) next(2); }
        else if (step == 2) { hint = "In your light, they stop."; if (stepT > 2.8f) next(3); }
        else if (step == 4) {
            hint = o.hurts > 0 ? "One touch costs you a stone." : "While it is away, they come closer."; if (o.hurts == 0) { o.safe = 0; second.still = 0; if (o.flame == World.HOME && stepT < 5) { o.fx = first.x; o.fy = first.mid(); } stolen = 0; } else stolen += dt; if (stolen > 2.6f && o.held()) next(5);
        } else if (step == 3 || step == 5) {
            hint = step == 3 ? "Tap one to throw your light." : first.free ? (first.shown > .95f ? "One is back! Now the other." : "Two quick hits make them whole.") : "Two quick hits make them whole."; if (second.free) { if (second.shown > 1.0f) next(6); return; } if (first.free && first.shown < 1.0f) stepT = 0;
            if (press < 0 && stepT > (step == 3 ? 1.4f : .7f) && near && o.held() && o.hero.stun <= 0 && aim.stun <= 0) press = 0;
            if (press >= 0) { press += dt; if (press > .75f && press - dt <= .75f) o.toss(aim.x, aim.mid()); if (press > 1.05f) { press = -1; next(step == 3 ? 4 : 5); } }
        } else { hint = "Everybody is back. Your turn!"; if (stepT > 2.4f) endShow(); }
        if (stepT > 14) endShow();
    }
    /** Stones along the way a finger has been dragged. */
    private void trace(float x, float y0, float y1) { for (float y = y0; y < y1 - .1f; y += .34f) ui.add(x, y, 0, .15f, .15f, GOLD, Mesh.FIRE); }
    private void dragged(World o, float k) { showX = o.hero.x + 1.5f; showFrom = o.hero.y + .9f; showY = showFrom + 2.6f * clamp((k - .3f) / .5f, 0, 1); showK = k < .3f ? k * 2 : .58f; }
    /** A hand that shows where to press: k from 0 (coming) over .7 (down) to 1. */
    private void finger(float x, float y, float k) {
        float in = Math.min(1, k / .55f), off = (1 - in) * (1 - in) * .8f, down = k > .6f && k < .85f ? 1 : 0; if (down > 0) { int n = 16; float r = .45f + (k - .6f) * 2.4f; for (int i = 0; i < n; i++) { float a = i * 6.283f / n; ui.add(x + (float) Math.cos(a) * r, y + (float) Math.sin(a) * r, a, .10f, .16f, GOLD, Mesh.FIRE); } }
        int f = ui.n; ui.add(st.thing("finger"), x + off + (1 - down) * .14f, y - off - (1 - down) * .20f, 1.15f - .08f * down); ui.flat(f);
    }
    private void tale(int n) { go(TALE); tale = n; music(); }

    // ---- What happens in the room --------------------------------------------------------------------------------------
    private static final class Say { Body b; String s; float t; } private final List<Say> says = new ArrayList<Say>(); private static final class Float { String s; float x, y, t; int c; } private final List<Float> floats = new ArrayList<Float>(); private float slow; private int freed;
    private void say(Body b, String s) { if (s == null) return; Say q = new Say(); q.b = b; q.s = s; for (Say o : says) o.t = Math.max(o.t, 3.3f); says.add(q); }
    private void floating(String s, float x, float y, int c) { for (int i = floats.size() - 1; i >= 0; i--) if (floats.get(i).c == c || floats.size() > 1) { floats.remove(i); } Float f = new Float(); f.s = s; f.x = x; f.y = y; f.c = c; floats.add(f); }
    @Override public void on(int e, float x, float y, float k) {
        float pan = (x - (scene == null ? x : scene.cx)) / 5; sound.on(e, k, pan); if (scene == null) return;
        switch (e) {
            case World.THROW: p.tick(.2f); break;
            case World.BOUNCE: dust.burst(x, y, 9, 3.5f, 0xffd060, Mesh.GOLD, .13f); scene.shake += .03f; p.tick(.25f); break;
            case World.CLANG: if (k > .3f) dust.burst(x, y, 6, 2.6f, 0xb8b0a0, Mesh.STONE, .11f); break;
            case World.HIT: if (world.bounces > 0) bounced = true; dust.gather(x, y, 14 + (int) (k * 6), 1.6f, 0xffe0a0, Mesh.GOLD, .12f); scene.shake += .05f; p.tick(.4f); slow = Math.max(slow, .05f); break;
            case World.FREE: { if (world.bounces > 0) bounced = true; dust.gather(x, y, 34, 2.4f, 0xffd070, Mesh.GOLD, .13f); dust.burst(x, y, 14, 4, 0xe8dcc0, Mesh.STONE, .12f); scene.shake += .08f; p.tick(.6f); Body b = world.last; if (b != null && b.kind != Body.COPY && story() && b.who >= 15) save.folk.set(b.who - 15); if (b != null && b.kind == Body.SHY) say(b, "We made it!"); else if (b != null && (story() && (save.marks[room] & 1) == 0 || freed == 0)) say(b, Story.say(room, freed, save.piece, save.given())); freed++; if (world.ready() && world.great == null && world.chase == 0) slow = .55f; else slow = Math.max(slow, .09f); break; }
            case World.SECRET: { dust.gather(x, y, 40, 2.4f, 0xffd070, Mesh.GOLD, .13f); Body b = world.last; if (b != null) { if (b.who >= 10 && b.who < 15) { int f = new int[]{1, 3, 2, 4, 5}[b.who - 10]; if ((save.flames >> f & 1) == 0) { save.flames |= 1 << f; save.flame = f; world.kit.flame = f; found = f; } say(b, "Take my flame!"); } else { if (b.who >= 15 && story()) save.folk.set(b.who - 15); say(b, "You found me!"); } } p.tick(.6f); break; }
            case World.MANY: floating(k == 2 ? "Two at once!" : k == 3 ? "Three!" : k == 4 ? "Four!" : (int) k + "!!", x, y + 1.6f, 0xffd860); break;
            case World.HEAL: floating("+1", x, y + 1.4f, 0xffd860); dust.gather(x, y - .4f, 12, 1.6f, 0xffd070, Mesh.GOLD, .14f); break;
            case World.HURT: dust.burst(x, y, 16, 5, 0xffc840, Mesh.GOLD, .16f); scene.shake += .22f; slow = Math.max(slow, .10f); p.tick(1); break;
            case World.GUARD: floating("Blocked!", x, y + 1.4f, 0xe8f0ff); dust.burst(x, y, 12, 4, 0xc8d8e8, Mesh.SILVER, .13f); scene.shake += .1f; break;
            case World.PASS: if (world.kit.flame != 4) save.taught |= 1 << 20; break; case World.LAMP: dust.burst(x, y, 12, 3, 0xffc050, Mesh.FIRE, .11f); p.tick(.4f); break; case World.OUT: dust.burst(x, y, 6, 1.5f, 0x584858, Mesh.STONE, .1f); break;
            case World.STEAL: floating("Thief!", x, y + 1.6f, 0xff9070); p.tick(.5f); break;
            case World.DOOR: scene.shake += .08f; dust.burst(x, y + 1, 18, 3, 0xffd060, Mesh.GOLD, .12f); break;
            case World.SLAM: scene.shake += .32f * k; dust.burst(x, y, 26, 5, 0xc8b898, Mesh.STONE, .16f); p.tick(.9f); break; case World.BREAK: dust.burst(x, y, 16, 4.5f, 0xa89880, Mesh.STONE, .22f); break;
            case World.HANDHIT: dust.gather(x, y, 30, 2, 0xffe0a0, Mesh.GOLD, .14f); scene.shake += .15f; slow = Math.max(slow, .08f); p.tick(.6f); break;
            case World.RISE: dust.burst(x, y + .3f, 14, 3, 0xcec0a6, Mesh.STONE, .13f); break;
            case World.AWAY: dust.gather(x, y + 4, 30, 3, 0xffd070, Mesh.GOLD, .13f); dust.burst(x, y, 22, 4, 0xe8dcc0, Mesh.STONE, .13f); break;
            case World.KNEEL: dust.gather(x, y, 60, 3.5f, 0xffd070, Mesh.GOLD, .15f); dust.burst(x, y, 40, 6, 0xe8dcc0, Mesh.STONE, .16f); slow = 1.0f; scene.shake += .3f; p.tick(1); break;
            case World.FALL: dust.burst(x, y - .5f, 40, 3, 0x2a8a62, Mesh.GLASS, .11f); dust.burst(x, y, 30, 3.4f, 0xe0b45a, Mesh.GLASS, .11f); dust.burst(x, y - .2f, 30, 2.6f, 0xc8302a, Mesh.GLASS, .11f); save.falls++; tries++; break;
            default:
        }
    }
    private Body at(float x, float y) { Body best = null; float d = .3f; for (Body b : world.all) { float q = Math.abs(b.x - x) + Math.abs(b.mid() - y); if (q < d) { d = q; best = b; } } return best; }
    private int found = -1;
    /** What cost the most stones, said so that it is true for this room and for what the child still has. */
    private String why() {
        World o = world; int[] c = {o.hitsNear, o.hitsFar, o.hitsHop, o.hitsStolen, o.hitsShard, o.hitsHand, o.hitsDark, o.hitsRing, o.hitsGreat}; int b = 0; for (int i = 1; i < c.length; i++) if (c[i] > c[b]) b = i;
        boolean call = o.kit.call(), wake = o.hitsWake * 2 > o.hitsNear + o.hitsFar; int g = o.great == null ? 0 : o.great.piece;
        if (g > 0 && (b == 8 || g == 3 && b == 4 || g == 4 && b == 7)) return new String[]{"", "Only gold gets past her net. Or wait till she has thrown it, then strike.", "He dodges straight throws. Bounce them, or wait till he is out of breath.", "He aims at your light. Throw it to one side.", "Hide behind a wall while she rings, then hit her when she rests.", "Step aside when he charges, then hit his back."}[g];
        switch (b) {
            case 0: return wake ? "These walk in the light, too, only slower. Keep away and keep throwing." : "They stood too close when you threw. Step back first: they walk in the dark.";
            case 1: return wake ? "These walk in the light, too, only slower. Keep away and keep throwing." : "Your light was away too long. Shorter throws come back sooner." + (call ? " A tap calls it home." : "");
            case 2: return "Leapers jump the moment you throw. Throw, then step aside.";
            case 3: return "A thief had your light. Run him down" + (call ? ", or tap to burn his fingers." : ".");
            case 4: return "They stop throwing stones while your light is on them. Keep moving, or get behind a wall.";
            case 5: return "The hand strikes where the light is. Throw the light away from you.";
            case 6: return o.shy > 0 ? "The dark caught up. They only walk while your light is on them, so stay close and throw short." : "The dark caught up. Everyone you free holds it back.";
            default: return "Get behind a wall when the bell rings.";
        }
    }
    private int whyLesson() { World o = world; if (o.hitsStolen > 1) return 4; if (o.hitsHand > 1) return 6; if (o.hitsHop > 1) return 7; return o.hitsNear + o.hitsFar - o.hitsWake > 1 && o.hitsWake * 2 <= o.hitsNear + o.hitsFar ? 1 : 0; }

    // ---- Every frame ---------------------------------------------------------------------------------------------------
    private float leaveT; private int choice; private float choiceT; private String hint; private int shownHint; private float hintT; private int lessonDone; private float lessonT;
    public void frame(float dt, double now) {
        if (!ready) return; t += dt; pageT += dt; cardT += dt; pressT -= dt; while (!tasks.isEmpty()) if (tasks.remove(0) < 0) goBack(); List<float[]> q; synchronized (touches) { q = new ArrayList<float[]>(touches); touches.clear(); } for (float[] a : q) finger((int) a[0], (int) a[1], a[2] / w * 2 * hw + 4.7f - hw, 10 + hh - a[3] / h * 2 * hh, a[4]);
        if (page == PLAY) playing(dt); else other(dt);
        Integer g = pending; if (g != null) { pending = null; press(g); }
    }
    private Integer pending;
    private void playing(float dt) {
        holdFingers(dt); if (slow > 0) slow -= dt; float k = card == PAUSE || card == OFFER ? 0 : demo ? step == 4 && world.hurts == 0 || press > .7f ? .45f : .62f : slow > 0 ? .22f : 1; boolean stop = card == CHOICE || card == FALL && cardT > 1 || card == CLEAR;
        if (k > 0) { World o = world; if (stop) o.steerX = o.steerY = 0; o.run(dt * k); dust.move(dt * k); if (o != world) return; }
        float heat = 0; for (Body b : world.all) if (b.foe() && !b.under && !b.gone) heat += Math.hypot(b.x - world.hero.x, b.y - world.hero.y) < 5 ? .16f : .07f; if (world.life <= 2) heat += .2f; sound.heat(world.done ? .15f : Math.min(1, heat));
        scene.camera(dt, hw * (demo ? ZOOM : 1), hh * (demo ? ZOOM : 1)); scene.pathN = 0; scene.bright = card == PAUSE || card == FALL || card == CLEAR || card == OFFER ? Math.max(.35f, 1 - cardT * 3) : pageT < .5f ? pageT * 2 : 1;
        for (Fin f : fingers) if (f.mode == AIM && world.canThrow() && !demo) { scene.pathN = world.path(wx(f.x), wy(f.y), scene.path); if (Math.hypot(wx(f.x) - world.hero.x, wy(f.y) - world.hero.mid()) < .6f) scene.pathN = 0; }
        if (demo) { World was = world; if (card == 0) show(dt); if (page != PLAY || world != was) return; } else if (isLesson()) { World was = world; lesson(dt); if (page != PLAY || world != was) return; } if (memory() && card == 0) tell(dt); if (room == 44 && card == 0) { int turn = 0; for (Body b : world.all) if (b.kind == Body.WAKE && b.who < 6 && !b.free) { if (pageT > 2.8f + turn * 1.1f && (claimed >> b.piece & 1) == 0) { claimed |= 1 << b.piece; say(b, Story.MINE[b.piece]); } turn++; } } scene.draw(t); overlay(dt);
        if (card == 0 && world.fallen && world.fallT > 1.3f) card(FALL);
        if (card == 0 && world.great != null && world.great.free && choice == 0 && world.great.t > 1.7f) { choice = 1; if (save.piece[world.great.piece - 1] == 2 && save.ended == 0) { decide(true, true); } else card(CHOICE); }
        if (choice >= 2) choiceTick(dt);
        if (card == 0 && !isLesson() && world.outside()) { leaveT += dt; world.steerX = 0; world.steerY = .8f; if (leaveT > .45f) finish(); }
    }
    /** The room is done: count, keep, tell. */
    private void finish() {
        if (memory()) { save.memory |= 1 << room - Room.MEMORY; keep(); marksNow = 0; card(CLEAR); sound.on(100, 0, 0); return; }
        int m = 1; boolean all = true; for (Body b : world.all) if (b.kind != Body.COPY && !b.free) all = false; if (all) m |= 2; if (world.life >= world.kit.life() + world.extra && world.hurts == 0) m |= 4; save.marks[room] |= m; boolean fresh = save.open <= room; save.open = Math.max(save.open, room + 1); marksNow = m; keep(); freshRoom = fresh;
        if (room == 44) { tale(5 + 0); endFrom = save.given(); save.endings |= 1 << endFrom; save.ended = 1; keep(); return; } sound.on(100, 0, 0);
        // the first way through goes on without a stop
        if (fresh && world.great == null && found < 1 && room < 43) { before = m; beforeLeft = 0; for (Body b : world.all) if (b.kind != Body.COPY && b.who >= 15 && !b.free) beforeLeft++; start(room + 1); beforeT = 0; return; } card(CLEAR);
    }
    private int before = -1, beforeLeft; private float beforeT; private int marksNow, endFrom; private boolean freshRoom;
    /** Whose voice was heard in the last hall, among those who want their own back. */
    private int claimed;
    private String news;
    private void decide(boolean give, boolean quick) {
        int i = world.great.piece - 1; Body g = world.great; boolean late = give && !quick && save.piece[i] == 1; if (!quick) { save.piece[i] = give ? 2 : 1; news = null; if (give) { news = Story.FRIEND[i]; if (save.with[0] == i || save.with[1] == i) { } else if (save.with[0] < 0) save.with[0] = i; else if (save.with[1] < 0) save.with[1] = i; else { news = Story.WHO[i] + " joins you, and " + Story.WHO[save.with[0]] + " goes home for now. Two can come: change them under Friends."; save.with[0] = save.with[1]; save.with[1] = i; } } else { if (save.with[0] == i) save.with[0] = -1; if (save.with[1] == i) save.with[1] = -1; if (save.with[0] < 0) { save.with[0] = save.with[1]; save.with[1] = -1; } } keep(); }
        choice = give ? 2 : 3; choiceT = 0; card = 0; music(); if (give) { sound.on(101, 0, 0); for (int k = 0; k < 3; k++) dust.gather(g.x, g.mid(), 24, 3, new int[]{0xc8302a, 0x2c62d0, 0x2fae62, 0xffcc50, 0x2a8a62}[i], i == 3 ? Mesh.GOLD : Mesh.GLASS, .14f); say(g, late ? "You came back! " + Story.THANKS[i] : Story.THANKS[i]); g.play(Rig.CHEER, 2.2f); } else { sound.on(102, 0, 0); say(g, Story.LEFT[i]); g.play(Rig.SAD, 0); }
    }
    private void choiceTick(float dt) { choiceT += dt; int i = world.great.piece - 1; Body g = world.great; if (choice == 2) { g.fill[i + 1] = Math.min(1.2f, choiceT * 1.1f); world.hero.fill[i + 1] = Math.max(0, 1 - choiceT * 1.1f); if (choiceT > 2.4f && g.act == 0) g.play(Rig.WAVE, 1.8f); } world.finishGreat(); }

    // ---- Lessons -------------------------------------------------------------------------------------------------------
    private static final String[][] TIP = {{"In your light, they stand still.", "Throw. While it is away, they walk.", "Got it back? They stop again."}, {"He needs three hits.", "But gold adds one each bounce.", "Hold a finger: see the way it flies."}, {"The shield stops light from the front.", "Throw past him.", "It comes home through his back."}, {"He grabs a flying flame.", "Run after him!"}, {"The door needs both plates down.", "Free somebody: people help you back.", "Take the other plate yourself."}, {"The hand strikes where the light is.", "Stand far from the cracks.", "Throw your light at the cracks."}, {"He jumps the moment you throw.", "Throw, then step aside at once.", "Landed! Now he is out of breath."}};
    private void lesson(float dt) {
        int l = room - 45; if (card != 0) return; lessonT += dt; int i = Math.min(TIP[l].length - 1, (int) (lessonT / 4.5f)); hint = TIP[l][i]; boolean ok; if (l == 4 || l == 5) { ok = l == 4 ? world.doors.get(0).open : broken(); } else ok = world.ready() && (l != 1 || bounced); if (l == 1 && lessonDone == 0 && world.ready() && !bounced && lessonT > 1) { int from = lessonFrom; play(room); lessonFrom = from; lessonT = 4.5f; floating("Off the gold!", world.hero.x, world.hero.y + 2.6f, 0xffd860); return; }
        if (l == 6 && lessonDone == 0 && world.hurts > 1) { int from = lessonFrom; play(room); lessonFrom = from; lessonT = 4.5f; return; }
        if (lessonDone == 0 && ok) { lessonDone = 1; clearT = 0; save.taught |= 1 << l + 1; keep(); hint = null; sound.on(101, 0, 0); floating("That's it!", world.hero.x, world.hero.y + 2.6f, 0xffd860); } if (lessonDone == 1) { hint = null; clearT += dt; if (clearT > 1.8f) endLesson(); }
        if (lessonDone == 0 && lessonT > 75) endLesson();
    }
    private boolean bounced; private boolean broken() { for (World.Block b : world.blocks) if (b.broken) return true; return false; }
    private void endLesson() { if (memory()) { onward(); return; } save.taught |= 1 << room - 44; keep(); if (lessonFrom >= 0) { int r = lessonFrom; play(r); } else go(LESSONS); }

    // ---- Fingers -------------------------------------------------------------------------------------------------------
    private static final int WAIT = 0, WALK = 1, AIM = 2, PRESS = 3; private static final class Fin { int id, mode, hit; float x, y, x0, y0, ox, oy; float t0, age; } private final List<Fin> fingers = new ArrayList<Fin>(); private float[] buffer; private float bufferT; float scroll, scrollV; private float scrollMax;
    private float wx(float x) { return x - 4.7f + scene.cx; } private float wy(float y) { return y - 10 + scene.cy; }
    private Fin fin(int id) { for (Fin f : fingers) if (f.id == id) return f; return null; }
    private void finger(int kind, int id, float x, float y, float time) {
        if (kind == DOWN) { Fin f = new Fin(); f.id = id; f.x = f.x0 = f.ox = x; f.y = f.y0 = f.oy = y; f.t0 = time; Hit b = under(x, y); if (b != null) { f.mode = PRESS; f.hit = b.id; pressed = b.id; pressT = .12f; } else if (page != PLAY || card != 0) f.mode = PRESS; Fin old = fin(id); if (old != null) fingers.remove(old); fingers.add(f); scrollV = 0; return; }
        Fin f = fin(id); if (f == null) return; float dx = x - f.x, dy = y - f.y; f.x = x; f.y = y; float far = (float) Math.hypot(x - f.x0, y - f.y0);
        if (kind == MOVE) {
            if (f.mode == PRESS) { if (far > .35f) { f.hit = 0; pressed = 0; } if (f.hit == 0 && page != PLAY) { scroll += dy; scrollV = dy * 60; } return; }
            if (f.mode == WAIT && far > .22f) { boolean walking = false; for (Fin o : fingers) walking |= o != f && o.mode == WALK; if (!walking) { f.mode = WALK; f.ox = f.x0; f.oy = f.y0; } else f.mode = WAIT; } return;
        }
        fingers.remove(f); if (kind == CANCEL) { if (f.mode == WALK && world != null) world.steerX = world.steerY = 0; return; }
        if (f.mode == PRESS) { if (f.hit != 0) { Hit b = under(x, y); if (b != null && b.id == f.hit) { pending = f.hit; sound.on(103, 0, 0); p.tick(.15f); } } else if (far < .3f) tapped(); return; }
        if (world == null || card != 0 || demo) return; float held = time - f.t0;
        if (f.mode == WALK) { world.steerX = world.steerY = 0; if (held < .20f && far > .45f && far > held * 9) ask(world.hero.x + (x - f.x0) * 9 / far, world.hero.mid() + (y - f.y0) * 9 / far); return; }
        if (f.mode == AIM) { if (Math.hypot(wx(x) - world.hero.x, wy(y) - world.hero.mid()) >= .6f) ask(wx(x), wy(y)); return; }
        if (far > .45f && held < .3f && far > held * 9) ask(world.hero.x + (x - f.x0) * 9 / far, world.hero.mid() + (y - f.y0) * 9 / far); else ask(wx(x), wy(y));
    }
    /** A throw is wanted: at once if the flame is in hand, else it is called home and thrown on. */
    private void ask(float x, float y) { throwsAsked++; if (world.toss(x, y)) { buffer = null; return; } if (world.flame == World.OUT_ || world.flame == World.TAKEN) { if (world.call()) { buffer = new float[]{x, y}; bufferT = world.kit.ring() ? 0 : .0f; if (bufferT == 0) buffer = null; return; } } buffer = new float[]{x, y}; bufferT = .45f; }
    private int throwsAsked;
    private void holdFingers(float dt) {
        if (buffer != null) { bufferT -= dt; if (world.toss(buffer[0], buffer[1]) || bufferT <= 0) buffer = null; }
        for (Fin f : fingers) { f.age += dt; if (f.mode == WAIT && f.age > .22f && Math.hypot(f.x - f.x0, f.y - f.y0) < .22f) f.mode = AIM; if (f.mode == WALK && card == 0 && !demo) { float dx = f.x - f.ox, dy = f.y - f.oy, d = (float) Math.hypot(dx, dy), r = 1.0f; if (d > r * 1.25f) { f.ox += dx * (1 - r * 1.25f / d); f.oy += dy * (1 - r * 1.25f / d); } float s = Math.min(1, d / (r * .62f)); if (d > .08f) { world.steerX = dx / d * s; world.steerY = dy / d * s; } else world.steerX = world.steerY = 0; } }
    }
    private Hit under(float x, float y) { Hit best = null; float bd = 1.0f; for (Hit a : hits) { float d = Math.max(Math.abs(x - a.x) / a.rx, Math.abs(y - a.y) / a.ry); if (d <= bd) { bd = d; best = a; } } return best; }
    private void tapped() { if (page == TALE && taleT > .8f) nextTale(); }
    private void goBack() { if (page == HOME) { keep(); p.exit(); } else if (page == PLAY) { if (card == 0) card(PAUSE); else if (card == PAUSE) press(RESUME); else if (card == OFFER) press(SKIP); else if (card != CHOICE) press(card == CLEAR ? NEXT : LEAVE); } else if (page == TALE) nextTale(); else press(BACKB); }
    private void press(int id) {
        if (id >= MEMORY && id < MEMORY + 12) { int m = id - MEMORY, miss = missing(m / 2, m % 2); if (miss == 0) { play(Room.MEMORY + m); memoryFrom = -1; } else about = "A memory. Bring " + miss + (miss == 1 ? " more person" : " more people") + " of this land home to open it."; return; }
        if (id >= FOLK1 && id < FOLK1 + 15) { int n = folkPage * 15 + id - FOLK1; for (int i = 0; i < 45; i++) if (n >= rooms[i].folk && n < rooms[i].folk + rooms[i].people()) about = (save.folk.get(n) ? "Home again from room " : "Still in room ") + (i + 1) + ", " + rooms[i].name; return; }
        if (id >= ROOM && id < ROOM + 45) { start(id - ROOM); return; } if (id >= LESSON && id < LESSON + 7) { play(45 + id - LESSON); lessonFrom = -1; return; }
        if (id >= FRIENDB && id < FRIENDB + 5) { int f = id - FRIENDB; if (save.with[0] == f) { save.with[0] = save.with[1]; save.with[1] = -1; } else if (save.with[1] == f) save.with[1] = -1; else if (save.with[0] < 0) save.with[0] = f; else if (save.with[1] < 0) save.with[1] = f; else { save.with[0] = save.with[1]; save.with[1] = f; } about = Story.FRIEND[f]; keep(); return; }
        if (id >= FLAMEB && id < FLAMEB + 6) { int f = id - FLAMEB; if ((save.flames >> f & 1) != 0) { save.flame = f; about = Story.FLAMES[f]; keep(); } else about = Story.GIVER[f] + " has it. Look in " + Story.LAND[new int[]{0, 1, 2, 4, 3, 5}[f]].toLowerCase() + "."; return; }
        if (id >= GIVEL && id < GIVEL + 5) { play(Story.FIRST[id - GIVEL + 1] - 1); backTo = true; return; }
        if (id >= PIECEB && id < PIECEB + 5) { int f = id - PIECEB; about = save.piece[f] == 1 ? "You kept " + Story.PIECE[f] + ". " + Story.GAIN[f] + "." : "It isn't yours. Somebody will know it."; return; }
        switch (id) {
            case BEGIN: begin(true); break; case GO: if (save.tales == 0) { save.tales = 1; keep(); begin(false); } else start(Math.min(44, save.open)); break; case ROADB: about = null; go(ROAD); scroll = -1; break; case FOLKB: about = null; go(FOLK); break; case KITB: kitFrom = page == PLAY ? room : -1; go(KIT); about = null; break; case LESSONB: go(LESSONS); break; case BACKB: if (page == KIT && kitFrom >= 0) { int r = kitFrom; kitFrom = -1; play(r); } else go(HOME); break;
            case SOUND: save.sound = !save.sound; sound.on(save.sound, save.music); keep(); break; case MUSIC: save.music = !save.music; sound.on(save.sound, save.music); keep(); break; case COACH: save.coach = !save.coach; keep(); break;
            case PAUSEB: card(PAUSE); break; case RESUME: card = 0; music(); break; case AGAIN: if (demo) showHow(); else play(room); break; case EXTRA: extra = true; play(room); break; case LEAVE: memoryFrom = -1; if (demo) { demo = false; hint = null; go(replay ? LESSONS : HOME); } else if (backTo) { backTo = false; go(KIT); } else if (isLesson()) go(LESSONS); else go(ROAD); scroll = -1; break;
            case NEXT: if (memory()) onward(); else if (world != null && world.great != null) { tale(land(room)); } else start(Math.min(44, room + 1)); break; case GIVE: decide(true, false); break; case KEEP: decide(false, false); break; case SKIP: if (demo) endShow(); else endLesson(); break; case TEACH: if (card == OFFER) { card = 0; music(); } else { int r = room; play(44 + whyLesson()); lessonFrom = r; } break;
            case PREV: folkPage = Math.max(0, folkPage - 1); break; case MORE: folkPage = Math.min(folkPages() - 1, folkPage + 1); break; default:
        }
    }
    private String about; private int folkPage;

    // ---- Drawing pages -------------------------------------------------------------------------------------------------
    private final java.util.HashMap<String, Mesh> walls = new java.util.HashMap<String, Mesh>(); private final float[] id = new float[64]; { for (int i = 0; i < 16; i++) id[i * 4] = 1; }
    private Mesh wall(String n) { Mesh m = walls.get(n); if (m == null) { m = st.wall(n); walls.put(n, m); } return m; }
    private float top() { return 10 + hh - cutTop / h * 2 * hh; } private float bottom() { return 10 - hh + cutBottom / h * 2 * hh; }
    static final int GOLD = 0xffcc50, WHITE = 0xf4ead2, NAVY = 0x12245a, RED = 0xb0222c, INK = 0x241822;
    private void hit(int id, float x, float y, float rx, float ry) { Hit a = new Hit(); a.id = id; a.x = x; a.y = y; a.rx = rx; a.ry = ry; hits.add(a); }
    private float text(String s, float x, float y, float z, int align, int rgb) { return words.put(ui, s, x, y, z, align, rgb, Mesh.STONE); }
    private float paragraph(String s, float x, float y, float z, float width, int rgb) { for (String l : words.lines(s, z, width)) { text(l, x, y, z, 0, rgb); y -= z * 1.18f; } return y; }
    /** A slab of laid stones with a gold edge. */
    private void slab(float x, float y, float sw, float sh, int fill, int edge) {
        ui.seed(77); ui.bed(x, y, sw + .30f, sh + .30f, 0x0a0810, Mesh.MORTAR); float z = .2f; int nx = Math.max(1, Math.round(sw / z)), ny = Math.max(1, Math.round(sh / z)); float ax = sw / nx, ay = sh / ny; for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) ui.add(x - sw / 2 + (i + .5f) * ax, y - sh / 2 + (j + .5f) * ay, 0, ax * .93f, ay * .93f, shade(fill, i * 7 + j * 13), Mesh.STONE);
        int ex = Math.round((sw + .14f) / .17f), ey = Math.round((sh + .14f) / .17f); float gx = (sw + .14f) / ex, gy = (sh + .14f) / ey; for (int i = 0; i <= ex; i++) for (int s = -1; s <= 1; s += 2) ui.add(x - sw / 2 - .07f + i * gx, y + s * (sh / 2 + .07f), 0, gx * .92f, .14f, edge, edge == GOLD ? Mesh.GOLD : Mesh.STONE); for (int i = 1; i < ey; i++) for (int s = -1; s <= 1; s += 2) ui.add(x + s * (sw / 2 + .07f), y - sh / 2 - .07f + i * gy, 0, .14f, gy * .92f, edge, edge == GOLD ? Mesh.GOLD : Mesh.STONE);
    }
    /** What somebody says: one pale slab, so that the words stay clear. */
    private void bubble(float x, float y, float bw, float bh) { ui.bed(x, y, bw + .20f, bh + .20f, 0x2a1c18, Mesh.MORTAR); ui.bed(x, y, bw, bh, 0xf6ecd4, Mesh.PLASTER); }
    private static int shade(int c, int k) { float f = .88f + .24f * ((k * 2654435761L >>> 7 & 255) / 255f); return Math.min(255, (int) ((c >> 16 & 255) * f)) << 16 | Math.min(255, (int) ((c >> 8 & 255) * f)) << 8 | Math.min(255, (int) ((c & 255) * f)); }
    /** A round sign to press. */
    private void sign(int id, String pic, float x, float y, float r, String label, boolean on) {
        float g = pressed == id && pressT > 0 ? 1.08f : 1; r *= g; ui.seed(31); ui.add(x, y, 0, r * 2.5f, r * 2.5f, 0x000000, Mesh.SHADE); ui.alpha(.8f); for (float q = r - .10f; q > 0; q -= .19f) { int n = Math.max(1, (int) (q * 6.283f / .19f)); for (int i = 0; i < n; i++) { float a = i * 6.283f / n + q; ui.add(x + (float) Math.cos(a) * q, y + (float) Math.sin(a) * q, a, .18f, q * 6.283f / n * .93f, shade(on ? 0x1c4a9a : 0x3a3448, i * 11 + (int) (q * 50)), Mesh.STONE); } }
        int n = (int) (r * 6.283f / .17f); for (int i = 0; i < n; i++) { float a = i * 6.283f / n; ui.add(x + (float) Math.cos(a) * (r + .06f), y + (float) Math.sin(a) * (r + .06f), a, .13f, .155f, on ? GOLD : 0x8a7a60, on ? Mesh.GOLD : Mesh.STONE); } if (pic != null) icon(pic, x, y, r * 1.55f); if (label != null) { float z = .34f; float tw = words.width(label, z); ui.add(x, y - r - .36f, 0, tw * 1.5f + .6f, 1.0f, 0x000000, Mesh.SHADE); ui.alpha(.75f); text(label, x, y - r - .50f, z, 0, WHITE); } if (id > 0) hit(id, x, y, r + .28f, r + .30f);
    }
    private void icon(String pic, float x, float y, float s) { int f = ui.n; ui.add(st.thing(pic), x, y, s); ui.flat(f); }
    private void button(int id, String s, float x, float y, float bw, float z, int fill) { float g = pressed == id && pressT > 0 ? .04f : 0; slab(x, y, bw + g, z * 1.9f + g, fill, GOLD); text(s, x, y - z * .34f, z, 0, WHITE); hit(id, x, y, bw / 2 + .2f, z * 1.2f); }
    private void show() { java.util.Arrays.fill(pen.act, 0); pen.actors(); pen.dark = -999; pen.map(null); pen.view(4.7f, 10, hw, hh); pen.look(1, 1, 1); pen.plain(.95f); pen.loose(ui); pen.plain(0); }
    private void wallLight(float bright, float mx, float my) { pen.time = t; pen.begin(.01f, .01f, .018f); pen.dark = -999; pen.view(4.7f, 10, hw, hh); pen.map(null); pen.ambient(.10f * bright, .10f * bright, .13f * bright); pen.light(0, mx, my, 9, 1.15f * bright, .8f * bright, .48f * bright); pen.light(1, 4.7f + 3 * (float) Math.sin(t * .3f), 15 + 2 * (float) Math.cos(t * .23f), 7, .55f * bright, .5f * bright, .45f * bright); pen.lights(); pen.actors(); }
    private final java.util.HashMap<Integer, Body> cast = new java.util.HashMap<Integer, Body>();
    /** Somebody on a page. */
    private void person(int who, float x, float y, float s, boolean full, boolean flip, int act, float dt) {
        Body b = cast.get(who); if (b == null) { b = new Body(who == 0 ? Body.HERO : Body.FRIEND, who, x, y); b.rig.t = who * .7f; cast.put(who, b); } if (b.act != act) b.play(act, 0); b.x = x; b.y = y; b.hold = who == 0; b.actT += dt; b.rig.move(dt, 0, 0, 0, 0, b.act, Math.min(1, b.actT * 3), b.hold, !full); b.rig.solve();
        float[] f = b.fill; f[0] = full ? 1.2f : .13f; for (int i = 1; i < 6; i++) f[i] = who == 0 ? save.piece[i - 1] == 2 && !(page == HOME && save.ended == 1) ? 0 : 1.2f : who < 6 ? save.piece[who - 1] == 2 || i != who ? 1.2f : 0 : 1.2f; pen.figure(st.man(who, full && who > 5), b.rig.m, x, y, s * st.size[who], flip, f);
    }
    private void other(float dt) {
        hits.clear(); ui.clear(); ui.seed(5); if (fingers.isEmpty()) { scroll += scrollV * dt; scrollV *= Math.exp(-dt * 4); }
        switch (page) { case HOME: home(dt); break; case ROAD: road(dt); break; case FOLK: folk(dt); break; case KIT: kit(dt); break; case LESSONS: lessons(dt); break; default: taleDraw(dt); }
    }
    private void heading(String s) { slab(4.7f, top() - 1.55f, 5.4f, .9f, NAVY, GOLD); text(s, 4.7f, top() - 1.76f, .56f, 0, GOLD); sign(BACKB, "back", 4.7f - Math.min(hw, 4.7f) + .85f, top() - 1.55f, .46f, null, true); }

    private void home(float dt) {
        float fade = Math.min(1, pageT * 2); wallLight(fade, 4.7f + .55f, 6.4f); float by = Math.max(bottom() + 3.55f, 3.0f), up = by - 3.37f; pen.view(4.7f, 10 - up, hw, hh); pen.ground(wall("home")); pen.view(4.7f, 10, hw, hh);
        int n = save.folk.cardinality(), shown = 0; for (int i = save.folk.nextSetBit(0); i >= 0 && shown < 6; i = save.folk.nextSetBit(i + 1 + (n > 12 ? (int) (n / 7) : 0))) { float[] X = {1.5f, 7.9f, 2.75f, 6.75f, .75f, 8.65f}, Y = {5.35f, 5.3f, 5.8f, 5.75f, 5.95f, 6.0f}; person(15 + i, X[shown], Y[shown] + up, .82f, true, X[shown] > 4.7f, shown % 3 == 1 && (int) (t / 4 + shown) % 3 == 0 ? Rig.WAVE : 0, dt); shown++; }
        for (int i = 0; i < 5; i++) if (save.piece[i] == 2) person(1 + i, 1.2f + i * 1.75f + (i > 1 ? .2f : 0), 4.55f + up, .9f, true, i > 2, 0, dt); person(0, 4.7f, 4.3f + up, 1.6f, true, false, 0, dt);
        Body h = cast.get(0); float px = h.rig.x(Rig.PROP, .42f, 2.6f) * 1.6f * .86f + 4.7f, py = h.rig.y(Rig.PROP, .42f, 2.6f) * 1.6f * .86f + 4.3f + up; int f = ui.n; ui.add(px, py + .1f, 0, 5, 5, 0xffb050, Mesh.GLOW); ui.alpha(.6f); ui.add(st.thing("fire"), px, py, 1.5f + .08f * (float) Math.sin(t * 13)); ui.flat(f + 1);
        float y = top() - 2.6f; title("Shine", 4.7f, y - .35f, 2.65f); title("in Style", 4.7f, y - 1.75f, 1.35f);
        int r = Math.min(44, save.open); String go = save.open == 0 ? "Play" : save.open >= 45 ? "The end, again" : "Go on"; button(GO, go, 4.7f, by, save.open >= 45 ? 5.6f : 4.6f, .74f, RED); slab(4.7f, by - 1.02f, 5.6f, .46f, NAVY, NAVY); text(save.open >= 45 ? endingsSeen() + (endingsSeen() == 1 ? " ending" : " endings") + " of 4 seen" : (r + 1) + " of 45   " + rooms[r].name, 4.7f, by - 1.15f, .36f, 0, WHITE);
        float sy = bottom() + 1.45f; sign(ROADB, "flame", 1.45f, sy, .56f, "Road", true); sign(FOLKB, "folk", 3.62f, sy, .56f, "People", true); sign(KITB, "heart", 5.78f, sy, .56f, "Friends", true); sign(LESSONB, "book", 7.95f, sy, .56f, "Lessons", true);
        float ty = top() - .95f; sign(SOUND, "ear", 8.55f, ty, .38f, null, save.sound); if (!save.sound) icon("off", 8.55f, ty, .7f); sign(MUSIC, "note", .85f, ty, .38f, null, save.music); if (!save.music) icon("off", .85f, ty, .7f); show();
    }
    private int endingsSeen() { int n = 0; boolean[] e = new boolean[4]; for (int g = 0; g < 6; g++) if ((save.endings >> g & 1) != 0) e[Story.ending(g)] = true; for (boolean b : e) if (b) n++; return n; }
    private void title(String s, float x, float y, float z) { float w0 = words.width(s, z); ui.add(x, y + z * .32f, 0, w0 * 1.35f, z * 2.0f, 0x02040c, Mesh.SHADE); ui.alpha(.75f); words.put(ui, s, x + .05f, y - .07f, z, 0, 0x7a1820, Mesh.STONE, 'T'); words.put(ui, s, x, y, z, 0, GOLD, Mesh.GOLD, 'T'); }

    private static float nodeX(int r, int k) { return 4.7f + 2.75f * (float) Math.sin(k * 1.35 + r * 2.1); } private static float nodeY(int r, int k) { int n = Story.FIRST[r + 1] - Story.FIRST[r]; return 1.7f + k * 14.4f / Math.max(1, n - .4f); }
    private void road(float dt) {
        int cur = Math.min(44, save.open), cr = land(cur); if (scroll == -1) { scroll = -(cr * 17 + nodeY(cr, cur - Story.FIRST[cr]) - 8.5f); } scroll = Math.max(-(6 * 17 - 2 * hh + .9f), Math.min(.6f, scroll)); pen.time = t; pen.begin(.01f, .01f, .018f); pen.dark = -999; float off = bottom() + scroll;
        for (int r = 0; r < 6; r++) { float y0 = off + r * 17; if (y0 > 10 + hh || y0 + 17 < bottom()) continue; boolean open = r <= cr; pen.view(4.7f, 10 - y0, hw, hh); pen.map(null); pen.ambient(open ? .42f : .10f, open ? .40f : .10f, open ? .38f : .14f); float cy = nodeY(cr, cur - Story.FIRST[cr]); pen.light(0, r == cr ? nodeX(cr, cur - Story.FIRST[cr]) : 4.7f, r == cr ? cy : -20, 5, 1, .7f, .4f); pen.lights(); pen.actors(); pen.ground(wall("road" + r)); }
        for (int i = 0; i < 45; i++) { int r = land(i), k = i - Story.FIRST[r]; float x = nodeX(r, k), y = off + r * 17 + nodeY(r, k); if (y < bottom() - 1 || y > 11 + hh) continue; boolean open = i <= save.open, won = (save.marks[i] & 1) != 0; boolean great = rooms[i].opt("great") > 0 || i == 44; float s = great ? .62f : .47f;
            if (k == 0) { float ly = y + 1.05f; if (r > 0) ly = y - 1.25f; slab(4.7f, ly, 4.2f, .62f, NAVY, WHITE); text(Story.LAND[r], 4.7f, ly - .15f, .44f, 0, WHITE); }
            sign(open ? ROOM + i : 0, null, x, y, s, null, open); if (i == save.open) { ui.add(x, y, 0, 3.4f, 3.4f, 0xffb040, Mesh.GLOW); ui.alpha(.5f + .2f * (float) Math.sin(t * 4)); } if (won || i == cur) { int f = ui.n; ui.add(st.thing("flame"), x, y + .06f, s * 1.35f); ui.flat(f); } else text("" + (i + 1), x, y - .14f, .40f, 0, open ? GOLD : 0x9a90a0);
            if (won) for (int m = 0; m < 3; m++) { boolean has = (save.marks[i] >> m & 1) != 0; ui.add(x + (m - 1) * .27f, y - s - .28f, .785f, .19f, .19f, has ? 0xffd050 : 0x4a4050, has ? Mesh.FIRE : Mesh.STONE); } }
        for (int m = 0; m < 12; m++) { int r = m / 2, n = Story.FIRST[r + 1] - Story.FIRST[r], k = n - (m % 2 == 0 ? 2 : 1), miss = missing(r, m % 2); float x = nodeX(r, k) > 4.7f ? 1.25f : 8.15f, y = off + r * 17 + nodeY(r, k); if (miss < 0 || y < bottom() - 1 || y > 11 + hh) continue; if (miss == 0 && !remembered(m)) { ui.add(x, y, 0, 3.0f, 3.0f, 0xff8040, Mesh.GLOW); ui.alpha(.5f + .25f * (float) Math.sin(t * 4)); } sign(MEMORY + m, "heart", x, y, .5f, null, miss == 0); if (miss > 0) text("" + miss, x, y - .95f, .32f, 0, WHITE); else if (remembered(m)) ui.add(x, y - .82f, .785f, .22f, .22f, 0xffd050, Mesh.FIRE); }
        if (about != null) { slab(4.7f, bottom() + 1.3f, 8.4f, 1.2f, NAVY, WHITE); List<String> l = words.lines(about, .38f, 8.0f); for (int i = 0; i < l.size(); i++) text(l.get(i), 4.7f, bottom() + 1.17f + (l.size() - 1) * .23f - i * .46f, .38f, 0, WHITE); }
        heading("The road"); show();
    }
    private int folkPages() { int n = 0; for (int i = 0; i < 45; i++) n += rooms[i].people(); return (n + 14) / 15; }
    private void folk(float dt) {
        wallLight(.8f, 4.7f, 11); pen.ground(wall("home")); int all = 0; for (int i = 0; i < 45; i++) all += rooms[i].people(); float rowH = Math.min(5.0f, (2 * hh - 5.6f) / 3), y0 = top() - 2.6f - rowH; for (int r = 0; r < 3; r++) for (int c = 0; c < 5; c++) { int i = folkPage * 15 + r * 5 + c; if (i >= all) continue; boolean on = save.folk.get(i); person(15 + i, 1.15f + c * 1.78f, y0 - r * rowH + rowH * .12f, Math.min(1.25f, rowH / 2.9f), on, c > 2, on && (int) (t * .4f + i * 1.3f) % 6 == 0 ? Rig.WAVE : 0, dt); hit(FOLK1 + r * 5 + c, 1.15f + c * 1.78f, y0 - r * rowH + rowH * .45f, .85f, rowH * .45f); }
        heading("People"); text(about != null ? about : save.folk.cardinality() + " of " + all + " are back", 4.7f, bottom() + 1.95f, about != null ? .36f : .50f, 0, GOLD); if (folkPage > 0) sign(PREV, "back", 1.4f, bottom() + 1.2f, .5f, null, true); if (folkPage < folkPages() - 1) sign(MORE, "go", 8.0f, bottom() + 1.2f, .5f, null, true); text((folkPage + 1) + " / " + folkPages(), 4.7f, bottom() + 1.0f, .46f, 0, WHITE); show();
    }
    private void kit(float dt) {
        wallLight(.9f, 4.7f, 12); pen.ground(wall("home")); float y = top() - 6.1f; person(0, 4.7f, y, 1.5f, true, false, 0, dt); heading("Friends and flames"); int f0 = ui.n;
        // what the child wears, on both sides
        for (int i = 0; i < 5; i++) { float x = i % 2 == 0 ? 1.3f : 8.1f, py = y + 2.85f - (i / 2) * 1.2f; if (i == 4) { x = 1.3f; } boolean gone = save.piece[i] == 2; if (!gone) sign(PIECEB + i, "p" + (i + 1), x, py, .46f, null, true); }
        float fy = y - 4.05f; text(save.ended == 1 ? "Two come with you. Go back to choose again." : "Who comes with you? Two at most.", 4.7f, y - .75f, .38f, 0, WHITE); for (int i = 0; i < 5; i++) { float x = 1.1f + i * 1.8f; boolean met = save.piece[i] > 0, with = save.with[0] == i || save.with[1] == i, given = save.piece[i] == 2; if (with) { ui.add(x, fy + 1.1f, 0, 2.6f, 3.6f, 0xffb040, Mesh.GLOW); ui.alpha(.8f); }
            if (met) { person(1 + i, x, fy, 1.0f, given, i > 2, with ? Rig.WAVE : 0, dt); text(Story.WHO[i], x, fy - .54f, .35f, 0, with ? GOLD : WHITE); if (given) hit(FRIENDB + i, x, fy + .9f, .85f, 1.5f); if (!given || save.ended == 1) button(GIVEL + i, "Go back", x, fy - 1.0f, 1.42f, .27f, given ? NAVY : RED); } else { ui.add(x, fy + .9f, 0, 1.0f, 1.9f, 0x000000, Mesh.SHADE); text("?", x, fy + .7f, .7f, 0, 0x8a8498); } }
        float gy = fy - 2.35f; for (int i = 0; i < 6; i++) { boolean has = (save.flames >> i & 1) != 0; float x = 1.0f + i * 1.48f; sign(FLAMEB + i, null, x, gy, .50f, null, save.flame == i); if (has) { int f = ui.n; ui.add(st.thing("fire"), x, y0(gy), .9f); int c = Scene.FLAMES[i]; ui.recolour(f, c); } else text("?", x, gy - .2f, .5f, 0, 0x8a8498); text(Story.FLAME[i], x, gy - .98f, .33f, 0, save.flame == i ? GOLD : WHITE); }
        if (about != null) { slab(4.7f, bottom() + 1.35f, 8.4f, 1.25f, NAVY, WHITE); List<String> l = words.lines(about, .36f, 8.0f); for (int i = 0; i < l.size(); i++) text(l.get(i), 4.7f, bottom() + 1.23f + (l.size() - 1) * .22f - i * .44f, .36f, 0, WHITE); } show();
    }
    private static float y0(float y) { return y - .22f; }
    private void lessons(float dt) {
        wallLight(.7f, 4.7f, 12); pen.ground(wall("home")); heading("Lessons"); float y = top() - 3.2f; { float g = pressed == BEGIN && pressT > 0 ? .05f : 0; slab(4.7f, y, 7.6f + g, 1.1f + g, 0x7a2430, GOLD); icon("go", 1.55f, y, .8f); text("How it began", 2.2f, y - .15f, .42f, -1, WHITE); hit(BEGIN, 4.7f, y, 3.9f, .65f); y -= 1.42f; } for (int i = 0; i < 7; i++) { boolean done = (save.taught >> i + 1 & 1) != 0; float g = pressed == LESSON + i && pressT > 0 ? .05f : 0; slab(4.7f, y, 7.6f + g, 1.1f + g, done ? NAVY : 0x2a3a78, GOLD); icon("flame", 1.55f, y, .8f); text(Story.LESSON[i], 2.2f, y - .15f, .42f, -1, WHITE); hit(LESSON + i, 4.7f, y, 3.9f, .65f); y -= 1.42f; }
        button(COACH, save.coach ? "Lessons on the way: on" : "Lessons on the way: off", 4.7f, y - .35f, 7.0f, .42f, save.coach ? RED : 0x3a3448); show();
    }

    // ---- The story on the wall ----------------------------------------------------------------------------------------
    /** -1 is the beginning, 0 to 4 follow the great ones, 5 is the end. */
    private float share(int land) { int a = 0, n = 0; for (int i = Story.FIRST[land]; i < Story.FIRST[land + 1]; i++) { int c = rooms[i].people(); for (int k = 0; k < c; k++) if (save.folk.get(rooms[i].folk + k)) a++; n += c; } return n == 0 ? 1 : a / (float) n; }
    private int line;
    private void nextTale() { if (tale == 5) { String[] e = ending(endFrom); if (line < e.length - 1) { line++; taleT = 0; pageT = 1; return; } line = 0; taleT = 0; go(HOME); return; } line = 0; taleT = 0; if (tale < 0) { if (++begun < 3) { tale = -1; return; } showHow(); } else if (backTo) { backTo = false; about = null; go(KIT); } else if (!freshRoom) { go(ROAD); scroll = -1; } else if (!offer(tale)) start(Story.FIRST[tale + 1]); }
    /** Whoever has seen all memories knows one thing more. */
    private String[] ending(int g) { String[] e = Story.end(g); if (g < 5 || save.memory != 4095) return e; String[] o = new String[e.length + 1]; System.arraycopy(e, 0, o, 0, 2); o[2] = Story.KNOWN; System.arraycopy(e, 2, o, 3, e.length - 2); return o; }
    private void taleDraw(float dt) {
        taleT += dt; float f = Math.min(1, pageT * 1.5f); wallLight(f, 4.7f + 3.2f * (float) Math.sin(t * .7f), 11 + 5 * (float) Math.sin(t * .43f)); float[] fill = {0, 1.2f, 1.2f, 1.2f, 1.2f, 1.2f}; String s; float k = Math.min(1, taleT / 2.6f); k = k * k * (3 - 2 * k);
        if (tale < 0) { beginDraw(dt); return; }
        if (tale == 5) { int g = endFrom, end = ending(g).length - 1; if (g > 0) { float dawn = line >= end ? Math.min(1, .2f + taleT * .5f) : .2f; wallLight(f * dawn, 4.7f + 3.2f * (float) Math.sin(t * .7f), 11 + 5 * (float) Math.sin(t * .43f)); pen.light(0, 4.6f, 3.6f, 4.2f, .95f, .72f, .45f); if (line >= end) pen.light(1, 7.9f, 11.9f, 2 + 9 * Math.min(1, taleT * .5f), 1.3f, 1.0f, .55f); pen.lights(); if (line < end) { ui.add(7.92f, 11.8f, 0, 2.3f, 2.1f, 0x05060c, Mesh.SHADE); ui.add(7.92f, 11.8f, 0, 2.3f, 2.1f, 0x05060c, Mesh.SHADE); } fill[0] = g == 5 ? 1.2f : .55f + .1f * g; pen.figure(wall("m6"), id, 0, 0, 1, false, fill); } else pen.ground(wall("m5")); if (g > 0) { float all = g == 5 ? line >= 2 ? 1.2f : line == 1 ? .1f + 1.1f * k : .06f : line >= 1 ? 1.2f : .1f; Body b = new Body(Body.HERO, 0, 0, 0); b.hold = true; intro2(b, all, g); int n = 0; for (int i = 0; i < 5; i++) if (save.piece[i] == 2) { float x = i < 2 ? 1.0f + i * 1.3f : 6.1f + (i - 2) * 1.25f; person(1 + i, x, 3.6f - (i % 2) * .5f, 1.05f, true, i > 1, line > 1 ? Rig.CHEER : Rig.GIVE, dt); } if (line >= 1 || g < 5) person(6, 2.9f, 2.4f, 1.2f, true, false, g == 5 && line == 3 ? Rig.WAVE : Rig.GIVE, dt); } s = ending(g)[Math.min(line, ending(g).length - 1)]; }
        else { float sh = share(tale); fill[0] = .1f + Math.min(1.1f, (.45f + .6f * sh) * k); boolean whole = sh >= .999f; if (whole) fill[0] = .1f + 1.1f * k; pen.figure(wall("m" + (tale + 1)), id, 0, 0, 1, false, fill); s = Story.TALE[tale]; if (sh < .999f) { int miss = 0; for (int i = Story.FIRST[tale]; i < Story.FIRST[tale + 1]; i++) for (int c = 0; c < rooms[i].people(); c++) if (!save.folk.get(rooms[i].folk + c)) miss++; slab(4.7f, top() - 1.3f, 8.4f, .75f, NAVY, WHITE); text(miss + (miss == 1 ? " person of " : " people of ") + Story.LAND[tale].toLowerCase() + (miss == 1 ? " is" : " are") + " still missing", 4.7f, top() - 1.43f, .37f, 0, WHITE); } }
        if (taleT > .5f) { List<String> l = words.lines(s, .46f, 7.3f); float hgt = l.size() * .56f + .5f, y = bottom() + 1.0f + hgt / 2; slab(4.7f, y, 8.5f, hgt, NAVY, GOLD); for (int i = 0; i < l.size(); i++) text(l.get(i), 4.7f, y + (l.size() - 1) * .28f - i * .56f - .16f, .46f, 0, WHITE); } if (taleT > .8f) sign(0, "go", 8.6f, bottom() + .85f, .36f, null, true); show();
    }
    private int plucked; private static final int[] TOWN = {16, 23, 31, 38, 44}; private static final float[] TX = {1.35f, 3.0f, 4.75f, 6.45f, 8.05f}, TY = {4.5f, 5.0f, 4.6f, 5.05f, 4.5f};
    /** The town, the hand that takes its stones, and the child made of them. */
    private void beginDraw(float dt) {
        float full = begun == 0 ? 1 : begun == 1 ? Math.max(.42f, 1 - taleT * .16f) : .42f; wallLight(Math.min(1, pageT * 1.5f) * (.35f + 1.1f * full), 4.7f, 8.5f); pen.ground(wall("home")); dust.move(dt);
        float hx = 4.7f, hy = 21; if (begun == 1) { float q = clamp((taleT - .7f) / .85f, 0, 4.4f); int i = (int) q; float r = clamp((q - i) * 1.6f, 0, 1); r = r * r * (3 - 2 * r); hx = i < 4 ? TX[i] + (TX[i + 1] - TX[i]) * r : TX[4]; hy = 8.6f + 9 * Math.max(0, .7f - taleT) + .7f * (float) Math.sin(Math.min(1, q - i) * 3.14f) + Math.max(0, taleT - 5.0f) * 7; }
        float k = begun == 2 ? clamp((taleT - .5f) / 2.4f, 0, 1) : 0; k = k * k * (3 - 2 * k); if (begun == 2) { hx = 4.7f + .5f * (float) Math.sin(taleT * 5) * (1 - k); hy = 13.4f - 1.4f * k + 7 * Math.max(0, .5f - taleT) + Math.max(0, taleT - 3.2f) * 5; }
        for (int i = 0; i < 5; i++) { float at = .7f + (i + .35f) * .85f, left = begun == 0 ? 1.2f : begun == 1 ? clamp(1.2f - (taleT - at) * 2.2f, .13f, 1.2f) : .13f; if (begun == 1 && taleT > at && plucked == i) { plucked++; sound.on(World.HURT, 0, (i - 2) * .4f); }
            if (begun == 1 && taleT > at && taleT < at + .55f && ((int) (t * 60) & 1) == 0) { int[] c = {0xc8302a, 0x2c62d0, 0x2fae62, 0xffcc50, 0x9a5ab0}; dust.gather(hx, hy + .6f, 2, 3.2f, c[i], Mesh.GLASS, .17f); }
            standing(TOWN[i], TX[i], TY[i], 1.25f, left, i > 2, begun == 0 ? i == 1 ? Rig.CHEER : i == 3 ? Rig.WAVE : i == 2 ? Rig.GIVE : 0 : left > .2f && begun == 1 && taleT > at - .5f ? Rig.LOOK : 0, dt); }
        if (begun == 2) { if (k > 0 && k < .95f && ((int) (t * 60) & 1) == 0) dust.gather(4.5f, 4.6f + 3 * k, 2, 2.6f, new int[]{0xc8302a, 0x2c62d0, 0x2fae62, 0xffcc50, 0x9a5ab0}[(int) (t * 9) % 5], Mesh.GLASS, .15f); intro(null, k); }
        if (begun > 0) pen.figure(st.thing("hand"), id, hx, hy, 1.15f, false, fill1); dust.draw(ui);
        if (begun == 2 && k >= 1) { Body b = made; float px = 4.5f + b.rig.x(Rig.PROP, .42f, 2.6f) * BIG, py = 3.3f + b.rig.y(Rig.PROP, .42f, 2.6f) * BIG, z = Math.min(1, (taleT - 2.9f) * 2.5f); ui.add(px, py, 0, 6 * z, 6 * z, 0xffb050, Mesh.GLOW); ui.alpha(.7f); int f = ui.n; ui.add(st.thing("fire"), px, py - .1f, 1.5f * z); ui.flat(f); }
        if (taleT > .3f) { String s = Story.START[begun]; float y = bottom() + 1.5f; slab(4.7f, y, 8.5f, 1.05f, NAVY, GOLD); text(s, 4.7f, y - .17f, .46f, 0, WHITE); } if (taleT > .5f) sign(0, "go", 8.6f, bottom() + .7f, .36f, null, true); show();
        if (taleT > (begun == 0 ? 2.8f : begun == 1 ? 5.9f : 4.6f)) nextTale();
    }
    private static final float BIG = 1.9f * .86f;
    /** Somebody with any share of the stones. */
    private void standing(int who, float x, float y, float s, float full, boolean flip, int act, float dt) {
        Body b = cast.get(who); if (b == null) { b = new Body(Body.FRIEND, who, x, y); b.rig.t = who * .7f; cast.put(who, b); } if (b.act != act) b.play(act, 0); b.actT += dt; b.rig.move(dt, 0, 0, 0, 0, b.act, Math.min(1, b.actT * 3), false, full < .2f); b.rig.solve(); float[] f = {full, 1.2f, 1.2f, 1.2f, 1.2f, 1.2f}; pen.figure(st.man(who, full > 1.1f), b.rig.m, x, y, s * st.size[who], flip, f);
    }
    private final float[] fill1 = {1.2f, 1.2f, 1.2f, 1.2f, 1.2f, 1.2f};
    private Body made; private void intro(Body b, float k) { if (made == null) made = new Body(Body.HERO, 0, 0, 0); b = made; b.hold = true; b.rig.move(.016f, 0, 0, 0, 0, 0, 0, true, k < .98f && b.rig.t > .1f); b.rig.solve(); float[] f = {.10f + 1.1f * k, .1f + 1.1f * k, .1f + 1.1f * k, .1f + 1.1f * k, .1f + 1.1f * k, .1f + 1.1f * k}; pen.figure(st.man(0, false), b.rig.m, 4.5f, 3.3f, BIG, false, f); }
    private void intro2(Body b, float all, int g) { if (made == null) made = b; b = made; b.hold = true; b.rig.move(.016f, 0, 0, 0, 0, 0, 0, true, false); b.rig.solve(); float[] f = {all, all, all, all, all, all}; if (g < 5) { f[0] = 1.2f; for (int i = 0; i < 5; i++) f[i + 1] = save.piece[i] == 2 ? all : 1.2f; } pen.figure(st.man(0, false), b.rig.m, 4.6f, 3.2f, 1.7f * .86f, false, f); }

    // ---- Over the play ------------------------------------------------------------------------------------------------
    private void overlay(float dt) {
        hits.clear(); ui.clear(); ui.seed(5); float x0 = 4.7f - hw, x1 = 4.7f + hw; float dx = 4.7f - scene.cx, dy = 10 - scene.cy;
        if (card == 0 || card == AFTER) {
            int n = Math.max(world.kit.life() + world.extra, world.life); for (int i = 0; i < n; i++) { boolean on = i < world.life; float x = x0 + .55f + i * .42f, y = top() - 1.0f; ui.add(x, y, .785f, .40f, .40f, 0x120c14, Mesh.STONE); ui.add(x, y, .785f, on ? .30f : .16f, on ? .30f : .16f, on ? 0xffc840 : 0x584a50, on ? Mesh.FIRE : Mesh.STONE); } float lost = demo ? world.hurts > 0 ? stolen : -1 : why != null && why.startsWith("They") ? hurtT : -1; if (lost >= 0 && lost < 2 && world.life < n) for (int i = 0; i < 10; i++) { float a = i * .6283f, q = .34f + .5f * (lost * 1.5f % 1); ui.add(x0 + .55f + world.life * .42f + (float) Math.cos(a) * q, top() - 1.0f + (float) Math.sin(a) * q, a, .09f, .14f, 0xff5030, Mesh.FIRE); }
            if (demo) { slab(4.7f, top() - 2.5f, 3.2f, .85f, NAVY, GOLD); text("Watch", 4.7f, top() - 2.66f, .46f, 0, WHITE); }
            if (world.great == null && !isLesson() && !world.done && world.handNeed == 0) { int lamps = 0; for (World.Lamp l : world.lamps) if (l.group == 0 && !l.lit) lamps++; int people = Math.max(0, world.needed() - world.have() - (world.chase > 0 ? 0 : lamps)); float ix = x0 + .62f, iy = top() - 1.72f; if (people > 0) { icon("folk", ix, iy, .8f); text("" + people, ix + .5f, iy - .17f, .50f, -1, WHITE); ix += 1.6f; } if (lamps > 0 && world.chase == 0) { icon("flame", ix, iy, .8f); text("" + lamps, ix + .5f, iy - .17f, .50f, -1, WHITE); } } sign(PAUSEB, "pause", x1 - .75f, top() - 1.05f, .40f, null, true);
            if (!isLesson() && pageT < 2.6f && choice == 0) { float a = Math.min(1, Math.min(pageT * 3, (2.6f - pageT) * 3)); int f = ui.n; slab(4.7f, top() - 3.0f, 7.0f, 1.0f, NAVY, GOLD); text((memory() ? "" : (room + 1) + "  ") + rooms[room].name, 4.7f, top() - 3.2f, .50f, 0, WHITE); ui.fade(f, a); }
            if (before >= 0 && !isLesson() && (beforeT += dt) < 3.0f && card == 0) { float a = Math.min(1, Math.min(beforeT * 3, (3.0f - beforeT) * 3)); int f = ui.n; slab(4.7f, top() - 4.35f, 7.0f, .72f, 0x24407a, WHITE); for (int i = 0; i < 3; i++) { boolean on = (before >> i & 1) != 0; float pop = .32f * Math.min(1, Math.max(0, beforeT * 4 - i * .7f)); ui.add(1.7f + i * .42f, top() - 4.35f, .785f, pop, pop, on ? 0xffd050 : 0x4a4050, on ? Mesh.FIRE : Mesh.STONE); } text(before == 7 ? "All back, no stone lost!" : (before & 2) == 0 ? beforeLeft + (beforeLeft == 1 ? " person left behind" : " people left behind") : "Everybody is back", 5.5f, top() - 4.49f, .40f, 0, WHITE); ui.fade(f, a); } else if (beforeT >= 3.0f) before = -1;
            hints(dt); if (demo && press >= 0) { Body q = !first.free ? first : second; finger(4.7f + (q.x - scene.cx) / ZOOM, 10 + (q.mid() - scene.cy) / ZOOM, press); } if (demo && step == 0) { float k = clamp((world.hero.y - homeY + 1.1f) / 1.1f, 0, 1); trace(6.9f, 5.2f, 5.2f + 3 * k); finger(6.9f, 5.2f + 3 * k, .58f); } if (showFrom >= 0) trace(showX + dx, showFrom + dy, showY + dy); if (showK >= 0) finger(showX + dx, showY + dy, showK); if (hint != null) { List<String> l = words.lines(hint, .46f, 8.0f); float y = bottom() + 1.7f, hgt = l.size() * .55f + .4f; slab(4.7f, y, 8.4f, hgt, NAVY, WHITE); for (int i = 0; i < l.size(); i++) text(l.get(i), 4.7f, y + (l.size() - 1) * .275f - i * .55f - .16f, .46f, 0, WHITE); }
            if (isLesson()) button(SKIP, "Skip", x1 - 2.6f, top() - 1.05f, 1.5f, .36f, 0x3a3448);
            for (int i = floats.size() - 1; i >= 0; i--) { Float f = floats.get(i); f.t += dt; if (f.t > 1.3f) { floats.remove(i); continue; } float z = .62f * Math.min(1, f.t * 8), x = clamp(f.x + dx, x0 + words.width(f.s, .62f) / 2 + .3f, x1 - words.width(f.s, .62f) / 2 - .3f); int from = ui.n; text(f.s, x + .04f, f.y + dy + f.t * .8f - .04f, z, 0, 0x180c14); text(f.s, x, f.y + dy + f.t * .8f, z, 0, f.c); ui.fade(from, Math.min(1, (1.3f - f.t) * 4)); }
            for (int i = says.size() - 1; i >= 0; i--) { Say q = says.get(i); q.t += dt; if (q.t > 3.4f) { says.remove(i); continue; } List<String> l = words.lines(q.s, .40f, 4.4f); float ww = 0; for (String s : l) ww = Math.max(ww, words.width(s, .40f)); float hgt = l.size() * .50f + .28f, x = clamp(q.b.x + dx, x0 + ww / 2 + .4f, x1 - ww / 2 - .4f), y = clamp(q.b.y + 2.35f * st.size[q.b.kind == Body.GREAT ? q.b.look : q.b.who] * q.b.size + dy + .3f + hgt / 2, bottom() + 1, top() - 2.1f); float hx = world.hero.x + dx, hy = world.hero.y + dy; if (Math.abs(x - hx) < ww / 2 + .9f && y - hgt / 2 < hy + 2.7f && y + hgt / 2 > hy - .1f) y = clamp(hy + 2.9f + hgt / 2, bottom() + 1, top() - 2.1f); int from = ui.n; bubble(x, y, ww + .5f, hgt); for (int k = 0; k < l.size(); k++) text(l.get(k), x, y + (l.size() - 1) * .25f - k * .50f - .14f, .40f, 0, INK); ui.fade(from, Math.min(1, Math.min(q.t * 6, (3.4f - q.t) * 4))); }
        }
        if (card == PAUSE) { float y = 12.6f; slab(4.7f, y, 6.4f, 1.0f, NAVY, GOLD); text(isLesson() ? Story.LESSON[room - 45] : rooms[room].name, 4.7f, y - .17f, .46f, 0, GOLD); button(RESUME, "Go on", 4.7f, y - 1.9f, 4.4f, .60f, RED); button(AGAIN, "Start again", 4.7f, y - 3.5f, 4.4f, .50f, NAVY); button(LEAVE, isLesson() ? "Leave" : "To the road", 4.7f, y - 5.0f, 4.4f, .50f, NAVY); sign(SOUND, "ear", 3.7f, y - 6.6f, .42f, null, save.sound); if (!save.sound) icon("off", 3.7f, y - 6.6f, .75f); sign(MUSIC, "note", 5.7f, y - 6.6f, .42f, null, save.music); if (!save.music) icon("off", 5.7f, y - 6.6f, .75f); button(COACH, save.coach ? "Lessons on the way: on" : "Lessons on the way: off", 4.7f, y - 8.0f, 6.4f, .36f, save.coach ? NAVY : 0x3a3448); }
        if (card == OFFER && cardT > .1f) { float y = 11.6f; slab(4.7f, memory() ? y + .95f : y + 1.2f, 8.2f, memory() ? 2.6f : 2.0f, NAVY, GOLD); text(memory() ? "A memory of " + (land(room) < 5 ? Story.WHO[land(room)] : "the maker") : "Something new ahead", 4.7f, y + 1.45f, .40f, 0, WHITE); text(memory() ? rooms[room].name : Story.LESSON[room - 45], 4.7f, y + .72f, .56f, 0, GOLD); if (memory()) text("Fill in the people you have forgotten", 4.7f, y - .05f, .34f, 0, WHITE); button(TEACH, memory() ? "Go in" : "Try it", 4.7f, y - 1.3f, 4.4f, .60f, RED); button(SKIP, memory() ? "Later" : "Skip", 4.7f, y - 2.9f, 3.0f, .44f, 0x3a3448); }
        if (card == FALL && cardT > .1f) { float y = 13.2f; String s = why(); List<String> l = words.lines(s, .44f, 7.8f); slab(4.7f, y, 8.3f, l.size() * .56f + .6f, NAVY, WHITE); for (int i = 0; i < l.size(); i++) text(l.get(i), 4.7f, y + (l.size() - 1) * .28f - i * .56f - .15f, .44f, 0, WHITE); y -= l.size() * .28f + 1.6f; button(AGAIN, "Again", 4.7f, y, 4.6f, .70f, RED); y -= 1.7f; if (tries >= 3 && !extra) { button(EXTRA, "With one more stone", 4.7f, y, 6.0f, .44f, NAVY); y -= 1.35f; } if (!isLesson() && whyLesson() > 0) { button(TEACH, "Practise: " + Story.LESSON[whyLesson() - 1], 4.7f, y, 7.6f, .34f, NAVY); y -= 1.3f; } if (!isLesson() && !memory() && (save.given() > 0 || save.flames > 1)) { button(KITB, "Friends", 2.75f, y, 3.4f, .40f, NAVY); button(LEAVE, "Road", 6.65f, y, 3.4f, .40f, 0x3a3448); } else button(LEAVE, "To the road", 4.7f, y, 4.0f, .40f, 0x3a3448); }
        if (card == CLEAR && cardT > .1f) clear(dt);
        if (card == CHOICE && cardT > .2f) choose(dt); if (choice == 2 && card == 0 && choiceT > .4f && choiceT < 5.5f && news != null) { List<String> l = words.lines(news, .42f, 8.0f); float ny = bottom() + 1.7f; slab(4.7f, ny, 8.4f, l.size() * .52f + .45f, NAVY, GOLD); for (int i = 0; i < l.size(); i++) text(l.get(i), 4.7f, ny + (l.size() - 1) * .26f - i * .52f - .15f, .42f, 0, WHITE); } if (choice == 3 && card == 0 && choiceT < 3) { slab(4.7f, bottom() + 1.7f, 7.4f, .9f, NAVY, WHITE); text(Story.STAYS[world.great.piece - 1], 4.7f, bottom() + 1.55f, .44f, 0, WHITE); }
        show();
    }
    private void clear(float dt) {
        if (memory()) { int n = Integer.bitCount(save.memory); slab(4.7f, 13.6f, 7.6f, 1.9f, NAVY, GOLD); text(rooms[room].name, 4.7f, 13.75f, .56f, 0, GOLD); text(n + (n == 1 ? " memory" : " memories") + " of 12", 4.7f, 12.95f, .40f, 0, WHITE); int other = (room - Room.MEMORY ^ 1); if (!remembered(other)) { int miss = missing(other / 2, other % 2); if (miss >= 0) slab(4.7f, 12.05f, 7.6f, .66f, 0x24407a, GOLD); text(miss == 0 ? "One more waits here, on the road" : miss > 0 ? miss + " more " + (miss == 1 ? "person" : "people") + " home, and one more opens" : "", 4.7f, 11.92f, .36f, 0, WHITE); } button(NEXT, "Go on", 4.7f, 10.6f, 4.4f, .62f, RED); button(AGAIN, "Again", 2.9f, 9.2f, 2.8f, .40f, NAVY); button(LEAVE, "Road", 6.5f, 9.2f, 2.8f, .40f, NAVY); return; }
        float y = 14.2f; slab(4.7f, y, 7.6f, 1.2f, NAVY, GOLD); text(world.chase > 0 ? "You got out!" : "Light again!", 4.7f, y - .24f, .72f, 0, GOLD); int hid = 0, back = 0; for (Body b : world.all) if (b.kind != Body.COPY && b.who >= 15) { if (b.free) back++; else hid++; } String[] m = {"Room done", back == 1 ? "One person is back" : "All " + back + " people are back", "Not one stone lost"}; for (int i = 0; i < 3; i++) { boolean on = (marksNow >> i & 1) != 0; float my = y - 1.7f - i * .85f, pop = Math.min(1, Math.max(0, cardT * 3 - .5f - i * .6f)); slab(4.7f, my, 7.0f, .62f, on ? 0x24407a : 0x2c2838, on ? GOLD : 0x6a6070); ui.add(1.75f, my, .785f, .36f * pop, .36f * pop, on ? 0xffd050 : 0x4a4050, on ? Mesh.FIRE : Mesh.STONE); text(i == 1 && !on ? hid + (hid == 1 ? " person is still here" : " people are still here") : i == 2 && !on ? "Lose no stone next time" : m[i], 2.3f, my - .14f, .40f, -1, on ? WHITE : 0xb0a8b8); }
        float by = y - 5.4f; if (found > 0) { slab(4.7f, by, 8.2f, 1.5f, NAVY, GOLD); int f = ui.n; ui.add(st.thing("fire"), 1.25f, by - .2f, 1.1f); ui.recolour(f, Scene.FLAMES[found]); text("New flame: " + Story.FLAME[found], 1.9f, by + .2f, .44f, -1, GOLD); text(Story.FLAMES[found], 1.9f, by - .38f, .31f, -1, WHITE); by -= 1.9f; }
        button(NEXT, world.great != null ? "What the wall shows" : room == 43 ? "To the maker" : "Next room", 4.7f, by, world.great != null ? 6.6f : 5.4f, .62f, RED); button(AGAIN, "Again", 2.9f, by - 1.7f, 2.8f, .40f, NAVY); button(LEAVE, "Road", 6.5f, by - 1.7f, 2.8f, .40f, NAVY);
    }
    private void choose(float dt) {
        int i = world.great.piece - 1; float y = Math.min(top() - 2.4f, 17.2f); bubble(4.7f, y, words.width(Story.CLAIM[i], .56f) + .8f, 1.1f); text(Story.CLAIM[i], 4.7f, y - .2f, .56f, 0, INK); if (cardT < 1.2f) return;
        y = bottom() + 4.9f; pick(GIVE, 2.55f, y, "Give it back", 0x2a6a4a, Story.LOSE[i], Story.BRINGS[i], i, false); pick(KEEP, 6.85f, y, "Keep it", 0x7a2430, Story.GAIN[i], Story.WHO[i] + " stays in the dark", i, true);
    }
    private void pick(int id, float x, float y, String s, int fill, String a, String b, int i, boolean mine) { float g = pressed == id && pressT > 0 ? .06f : 0; slab(x, y, 3.85f + g, 6.6f + g, fill, GOLD); text(s, x, y + 2.5f, .58f, 0, WHITE); icon("p" + (i + 1), x, y + 1.35f, 1.5f); float ty = paragraph(a, x, y + .1f, .44f, 3.7f, mine ? GOLD : WHITE); paragraph(b, x, ty - .3f, .44f, 3.7f, mine ? WHITE : GOLD); hit(id, x, y, 2.0f, 3.4f); }
    static float clamp(float v, float lo, float hi) { return v < lo ? lo : v > hi ? hi : v; }
    /** A few words at the very start, each until it has been done. */
    private float showX, showY, showFrom = -1, showK = -1, hurtT = -1; private int hurtN, farN, nearN, gotN; private String why;
    private void hints(float dt) {
        showK = showFrom = -1; if (page != PLAY || world.time < .1f) { hurtN = farN = nearN = gotN = 0; hurtT = -1; }
        if (isLesson() || choice != 0) { if (!isLesson()) hint = null; return; } hintT += dt; String s = null; World o = world;
        if (room == 0) { if (o.hero.y < 5.5f && o.time < 30 && shownHint == 0) { s = "Drag to walk"; if (fingers.isEmpty() && o.time > .8f) { float k = o.time * .55f % 1; showX = o.hero.x + 1.5f; dragged(o, k); } } else { shownHint = Math.max(1, shownHint); if (throwsAsked == 0) { s = "Tap somebody to throw your light"; Body n = null; float d = 8; for (Body b : o.all) if (b.foe() && !b.under && b.lit) { float e = (float) Math.hypot(b.x - o.hero.x, b.y - o.hero.y); if (e < d) { d = e; n = b; } } if (n != null && fingers.isEmpty()) { showX = n.x; showY = n.mid(); showK = o.time * .7f % 1; } } else if (freed < 2 && o.held()) s = "In your light they stand still"; else if (freed < 2) s = "In the dark they walk!"; if (o.time < 40) for (Body b : o.all) if (b.foe() && b.got > 0) s = "Quick, once more!"; } }
        else if (memory()) { if (o.time > 4.5f && o.time < 10 && save.memory == 0) s = "In a memory every wall throws light back"; } else if (room == 1 && !o.lamps.get(0).lit && o.time < 14) { s = "Tap a lamp to light it"; World.Lamp l = o.lamps.get(0); for (World.Lamp m : o.lamps) if (Math.hypot(m.x - o.hero.x, m.y - o.hero.y) < Math.hypot(l.x - o.hero.x, l.y - o.hero.y)) l = m; if (fingers.isEmpty() && o.time > .8f) { showX = l.x; showY = l.y + 1; showK = o.time * .7f % 1; } } else if (room == 2 && o.time > 3 && o.time < 14 && save.open <= 2) s = "Hold a finger to aim. Gold throws light back."; else if (room == 3 && o.time > 1 && o.time < 14 && save.open <= 3) s = o.time < 7 ? "The shield stops light. Throw past him." : "It comes home through his back."; else if (room == 4 && o.time < 9) s = o.time < 3f ? "Run!" : o.time < 6 ? "Everyone you free holds the dark back" : "Free three to open the gate"; else if (o.shy > 0 && o.time < 9) s = o.time < 5 ? (o.shy == 1 ? "Old legs. This one only walks in your light." : "These two only walk in your light.") : "Lead the way up to the gate"; else if (o.chase > 0 && o.time < 5 && o.shy == 0 && !memory()) s = "Free " + (o.quota() == 5 ? "five" : o.quota() == 4 ? "four" : "three") + " to open the gate"; else if (room == 5 && o.time < 9) s = "Both lamps in one throw"; else if (room == 24 && o.time < 8) s = "Tied together: free both at once"; else if (room == 27 && o.time < 7) s = "These walk in the light, too"; else if (room == 40 && o.time < 7) s = "They do what you do, the other way round"; else if (o.great != null && o.great.piece == 4 && o.time > 2.7f && o.time < 9) s = "Hide behind a wall when the bell rings"; else if (room == 44 && o.time < 9) s = "Hit the hand while it lies still"; else if (o.friends.size() > 0 && (save.taught >> 20 & 1) == 0 && o.great == null && room < 12 && o.time < 9) s = "Throw to your friend, who throws on";
        if (room < 5 && save.open < 6 && o.chase == 0) { if (o.hurts > hurtN) { why = o.hitsNear > nearN ? "They took a stone! Step back before you throw." : o.hitsFar > farN ? "They took a stone! Your light was away too long." : "They took a stone from you!"; hurtN = o.hurts; farN = o.hitsFar; nearN = o.hitsNear; hurtT = 0; slow = Math.max(slow, .12f); } int got = 0; for (Body b : o.all) got += b.got; if (got < gotN && (hurtT < 0 || hurtT >= 4)) { why = "Too slow! Their stones fell out again."; hurtT = 1; } gotN = got; if (hurtT >= 0 && hurtT < 4) { hurtT += dt; s = why; } if (o.done && save.open <= room) { s = "Up through the gate"; if (fingers.isEmpty() && o.gateX > 0) { float k = o.time * .55f % 1; showX = o.gateX; showFrom = o.gateY - 3; showY = showFrom + 3 * clamp((k - .3f) / .5f, 0, 1); showK = k < .3f ? k * 2 : .58f; } } }
        hint = s;
    }
}
