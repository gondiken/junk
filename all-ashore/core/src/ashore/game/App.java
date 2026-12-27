package ashore.game;

import ashore.audio.Sound;
import ashore.gfx.*;
import ashore.sim.*;
import java.util.ArrayList;
import java.util.List;

/** The whole game: pages, play, story and fingers. */
public final class App implements World.Ear {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    static final int HOME = 0, WAY = 1, PLAY = 2, FOLK = 3, LESSONS = 4, TALE = 5, SET = 6, PICTURE = 7;
    /** Over the play. */ static final int PAUSE = 1, LOST = 2, CLEAR = 3, END = 4;
    private static final int GO = 1, WAYB = 2, FOLKB = 3, LESSONB = 4, SETB = 5, BACK = 6, LEFT = 7, RIGHT = 8, SOUND = 9, MUSIC = 10, COACH = 11, QUIET = 12, RESUME = 13, AGAIN = 14, LEAVE = 15, NEXT = 16, SKIP = 17, FIRST = 18, PAUSEB = 19, SHOW = 20, ROPEUP = 21, FASTER = 22, PICTUREB = 23, TRUTH = 24, SILENCE = 25, VOICES = 26, STRETCH = 100, LESSON = 200;
    private static final int INK = 0x14101c, BONE = 0xf6ecd4, ACID = 0xd7f23a, FIRE = 0xff4a38, TEAL = 0x35e0d2, GOLD = 0xffc83a, NIGHT = 0x1a1c3c;

    private final Platform p; public final Sound sound = new Sound(); final Save save; private Gl gl; Paint pt; private People people; private Props props; Scene scene; private boolean ready;
    private int w = 1080, h = 2340; private float s = 2.34f, cutTop, cutBottom; int page = HOME, card; float pageT, cardT, t; World world; int stretch; private int lesson = -1; Bot guide; private int landShown = -1;
    private final List<float[]> hits = new ArrayList<float[]>(); private int pressed; private float pressT;

    public App(Platform p) { this.p = p; save = Save.read(p.load()); sound.on(save.sound, save.music); sound.voices(save.voices); }
    private void keep() { p.save(save.write()); }

    // ---- the phone's side ------------------------------------------------------------------------------------------------
    public void created(Gl g) {
        gl = g; if (pt == null) { pt = new Paint(p); people = new People(p); props = new Props(); sound.load(p); } pt.created(gl); pt.size(w, h); scene = new Scene(pt, people, props); scene.quiet = save.quiet; ready = true; backdrop = -1; if (page == PLAY && world != null) scene.enter(world, part(stretch)); else if (page == TALE && stage >= 0) { int q = stage; stage = -1; stage(q); }
    }
    public void resized(int w, int h) { this.w = w; this.h = h; s = Math.min(h / 1000f, w / 450f); if (pt != null) pt.size(w, h); }
    public void density(float d) { }
    public void insets(float top, float bottom) { cutTop = top; cutBottom = bottom; }
    public void clock(double now) { }
    public void foreground() { sound.quiet(false); }
    public void background() { sound.quiet(true); if (page == PLAY && card == 0 && world != null) pauseSoon = true; keep(); }
    private volatile boolean pauseSoon; private volatile int backs;
    public void back() { backs++; }
    private final List<float[]> touches = new ArrayList<float[]>();
    /** Fingers arrive on another thread; they are handled when the next picture begins. */
    public void touch(int kind, int id, float x, float y, double time) { synchronized (touches) { touches.add(new float[]{kind, id, x, y}); } }

    // ---- from page to page -------------------------------------------------------------------------------------------------
    private static float part(int n) { int l = Levels.land(n); return Levels.within(n) / (float) Math.max(1, Levels.COUNT[l] - 1); }
    void go(int to) { if (page == TALE && to != TALE) sound.hush(); page = to; pageT = 0; card = 0; cardT = 0; runner = hooker = -1; pressed = 0; music(); }
    private void card(int c) { card = c; cardT = 0; runner = hooker = -1; if (world != null) world.stick(0, 0); music(); }
    private void music() { int land = page == PLAY && lesson < 0 ? Levels.land(stretch) : page == TALE && stage >= 0 ? Levels.land(stage) : Levels.land(Math.min(Levels.ALL - 1, save.open)); sound.scene(page == HOME && card == END ? 6 : page == PLAY && card == 0 ? world != null && world.great != null ? 3 : 1 : page == PLAY ? card == LOST ? 5 : 4 : page == TALE ? 2 : 0, land); }
    private float loadIn = -1; private Runnable load; private String loadName = "", loadLand = "";
    /** Shows a painted name while something heavy is made ready. */
    private void soon(String land, String name, Runnable r) { loadLand = land; loadName = name; load = r; loadIn = .12f; }

    // ---- playing -------------------------------------------------------------------------------------------------------------
    private int tries; private boolean twice; private float watch; private Bot shows;
    void play(final int n) { lesson = -1; if (n != stretch || page != PLAY) tries = 0; stretch = n; soon(Story.LAND[Levels.land(n)], Levels.make(n).name, new Runnable() { public void run() { World.Kit k = save.kit(n); k.hearts += Math.min(3, tries); begin(new World(Levels.make(n), k), part(n)); } }); }
    void lesson(final int i) { lesson = i; soon("Lesson", Levels.LESSON[i], new Runnable() { public void run() { World.Kit k = new World.Kit(); k.hearts = 6; begin(new World(Levels.lesson(i), k), .2f); if (!twice) { shows = new Bot(world, .2f, 0, 1); watch = i > 5 ? 17 : i == 3 || i == 4 ? 22 : 11; } twice = false; } }); }
    private void begin(World v, float part) { scene.leave(gl); world = v; world.ear = this; scene.enter(world, part); backdrop = -1; stage = -1; guide = new Bot(world, 0, 0, 1); guide.advise = true; stuckT = 0; guideAt = 0; words = ""; wordsT = 0; shows = null; go(PLAY); hitBy = new int[11]; if (lesson >= 0 && world.great != null) world.great.gentle = 1.8f; save.last = lesson < 0 ? stretch : save.last; warned = false; signs = 0; }
    private float acc;

    /** What the world tells: seen, heard, and sometimes said. */
    public void on(int e, float x, float y, float z, float how) {
        scene.on(e, x, y, z, how); float pan = pt.spot(x, y, z, spot) ? V.clamp(spot[0] / w * 2 - 1, -1, 1) * .7f : 0, far = V.len(x - world.x, y - world.y, z - world.z); sound.on(e, how * (e == World.STEP ? 1 : V.clamp(1.3f - far / 24, .15f, 1)), pan, Levels.land(stretch));
        if (e == World.CATCH_GRIP || e == World.GRAB || e == World.LETGO) p.tick(.25f); else if (e == World.HURT || e == World.SLAM || e == World.TEAR || e == World.IRON_GIVES) p.tick(.9f); else if (e == World.WAVE) p.tick(1);
        if (e == World.LETGO && save.coach && card == 0 && world.great != null && !world.great.over && t - ropeT < .45f) say(CAPT, "Keep your finger on it!", 2.2f);
        if (e == World.LETGO) { swingY = world.y; swung = true; } if (e == World.LAND && swung) { swung = false; if (save.coach && card == 0 && t - ropeT < 2.5f && world.letWhy > 0 && world.y < swingY - 2.2f && world.y < .6f && world.L.great == 0) say(CAPT, LET[world.letWhy - 1], 2.6f); }
        if (e == World.LETGO || e == World.CATCH_GRIP) ropeT = t;
        if (e == World.HURT) { int i = why(world.lastHurt); if (i == 1 && t - ropeT > 3) i = 8; hitBy[i]++; if (save.coach) say(CAPT, i == 2 && stretch > 2 && stretch < 14 && !told && (told = true) ? "The water carried you back! It has never done that for anybody." : i == 2 && world.washes < 2 ? "Next time touch the rope and climb!" : i == 1 && world.letWhy > 0 ? LET[world.letWhy - 1] : WHY[i], 2.8f); }
        if (e == World.SIGN && save.coach && (signs++ == 0 && stretch < 12 || lesson == 3)) say(CAPT, world.y < world.L.high ? "Dark sand! Get up high!" : "Water is coming. Stay up here!", 3.4f);
        if (e == World.FOUND) { if (lesson < 0) { save.marks[stretch] |= 2; keep(); } say("Nell", save.finds() < 2 ? "Look! A piece of a painting!" : "Another piece of the painting!", 2.4f); } if (e == World.LOST && how < 2) say(CAPT, world.folkLost > 0 ? "We are losing people!" : "We lost one!", 2.2f); if (e == World.IRON_GIVES && world.great != null && !world.great.over) say("Nell", world.great.kind == Great.SEA ? world.great.part == 1 ? "It gave! Once more. Look out, it throws!" : "Nearly! One last time!" : world.great.frees == 1 ? "One link off! Two more!" : "One more!", 2.6f); if (e == World.TEAR && world.great != null && world.great.kind != Great.SEA && !world.great.over && how < 2) say("Nell", changes(world.great), 2.6f);
        if (e == World.NO && how == .5f) say(CAPT, "Not yet! " + (int) x + (x == 1 ? " is" : " are") + " still on the way. Ring the bell when the sand is dry.", 3.4f); if (e == World.BELL && world.L.folk > 0) say(CAPT, world.behind() == 0 ? "All here! Light the lantern." : world.called == 0 ? "They are running already." : world.tide != World.DRY || world.tideT < 7 ? "The water is near! Hurry!" : "Here they come! Keep the crabs away.", 2.6f); if (e == World.BREAK && how == .4f) for (Level.Solid q : world.L.solids) if (q.look == Level.PLATE && !q.on && V.hyp(q.cx() - x, q.cz() - z) < 3.5f) say("Nell", "A crab runs off. I need something heavy.", 2.6f);
        if (e == World.NO && how == .7f) { say(CAPT, "The ring slips! Swing over the wave, then let go.", 2.8f); return; } if (e == World.NO && how > 1) say(CAPT, "It is heavier than you. Stand at a post!", 3.2f);
    }
    private static final String CAPT = "Captain"; private int signs; private boolean warned; private int[] hitBy = new int[11]; private final float[] spot = new float[4];
    private static final String[] LET = {"Too early! Hold on until you swing up.", "Too late! Let go while you swing up.", "Good moment, but slow. Hold on for one more swing!"};
    private static final String[] WHY = {"Careful!", "You fell. Let go when you swing up!", "Dark sand means water. Climb first!", "A crab opens its claws, and then it snaps. Hook it first!", "Eels strike in a beat. Count, then go!", "It bites what comes close.", "Get out of the red ring!", "The bird dives. Hook it, or run!", "That was the edge!", "Run from the foam lines. Hang on a ring when they are everywhere!", "It threw that. Step aside in time!"};
    private static int why(String q) { return q.equals("fall") ? 1 : q.equals("water") ? 2 : q.equals("crab") ? 3 : q.equals("eel") ? 4 : q.equals("jaws") || q.equals("urchin") ? 5 : q.equals("great") ? 6 : q.equals("thrown") ? 10 : q.equals("sea") ? 9 : q.equals("bird") ? 7 : 0; }
    /** What a great one does differently from now on. */
    private String changes(Great g) { int left = g.need() - g.tears; if (left <= 0) return ""; if (g.kind == Great.CRAB && g.tears == 1) return "It covers its front now. Run round it!"; if (g.kind == Great.EEL && g.tears == 1) return "It changes holes now. Watch the rings!"; if (g.kind == Great.OCTOPUS && g.tears == 2) return "It keeps its arms back. Throw its urchins at it!"; if ((g.kind == Great.ANGLER || g.kind == Great.SKUA) && g.tears == 2) return "Now it comes twice in a row!"; return left == 1 ? "One more!" : left == 2 ? "Two more!" : left + " more!"; }
    private float ropeT = -9, swingY; private boolean swung; private boolean told;
    private String speaker = "", words = ""; private float wordsT;
    private final java.util.HashMap<String, Float> spoken = new java.util.HashMap<String, Float>();
    /** Words over the play, also spoken, but no line again and again and none into another. */
    private void say(String who, String what, float secs) { speaker = who; words = what; wordsT = secs; Float at = spoken.get(what); if (sound.talking() || at != null && t - at < 60) return; float len = sound.voice(who, what); if (len > 0) { spoken.put(what, t); wordsT = Math.max(secs, len + .4f); } }

    private void won() {
        if (lesson >= 0) { save.taught |= 1 << lesson; keep(); card(CLEAR); return; }
        int n = stretch; save.marks[n] |= 1; if (world.found > 0) save.marks[n] |= 2; save.lost[n] = world.folkLost; for (Level.Put q : world.L.things) if (q.kind == Level.MAN) { if (q.extra == Levels.CROWD) { int c = n == Save.CALL[0] ? 0 : n == Save.CALL[1] ? 1 : 2; if (world.saved.contains(q.extra)) save.group[c] = 1; else if (save.group[c] != 1) save.group[c] = 2; } else if (world.saved.contains(q.extra)) save.friend[q.extra] = 1; else if (save.friend[q.extra] != 1) save.friend[q.extra] = 2; }
        if (world.great != null) save.great[world.great.kind] = world.great.result; if (save.open < n + 1) save.open = n + 1; if (n == Levels.ALL - 1) save.endings |= 1 << save.ending(); keep(); card(CLEAR); sound.on(102, 1, 0, 0);
    }
    private void next() { if (lesson >= 0) { go(LESSONS); return; } final int n = stretch; List<Story.Shot> a = Story.after(n, save); tell(a, new Runnable() { public void run() { if (n >= Levels.ALL - 1) { go(HOME); card = END; cardT = 0; music(); } else enter(n + 1); } }); }
    /** The story before a stretch, the first time, and then the stretch. */
    private void enter(final int n) { List<Story.Shot> b = (save.seen >> n & 1) == 0 ? Story.before(n, save) : new ArrayList<Story.Shot>(); tell(b, new Runnable() { public void run() { save.seen |= 1L << n; keep(); play(n); } }); }

    // ---- telling ---------------------------------------------------------------------------------------------------------------
    private List<Story.Shot> tale; private int shot; private float shotT; private Runnable then; private int stage = -1, backdrop = -1;
    void tell(List<Story.Shot> l, Runnable after) { if (l.isEmpty()) { after.run(); return; } tale = l; shot = 0; shotT = 0; then = after; if (l.get(0).stage != stage) stage(l.get(0).stage); sound.mood(save.gone() < 8 && l.size() % 2 == 1); go(TALE); }
    private void stage(int n) { if (stage == n) return; scene.leave(gl); stage = n; backdrop = -1; world = new World(Levels.make(n), new World.Kit()); scene.enter(world, part(n)); }
    /** Past everything up to the end, or to the next question: that one is for the player to answer. */
    private void skip() { for (int i = shot; i < tale.size(); i++) if (tale.get(i).ask >= 0) { if (i == shot) return; shot = i; shotT = 0; if (tale.get(i).stage != stage) stage(tale.get(i).stage); return; } Runnable r = then; tale = null; r.run(); }
    private void answer(int a) { Story.Shot q = tale.get(shot); if (q.ask < 0) return; save.told[q.ask] = a; keep(); List<Story.Shot> l = new ArrayList<Story.Shot>(a == 1 ? q.ifYes : q.ifNo); l.addAll(tale.subList(shot + 1, tale.size())); tale = l; shot = -1; q.ask = -1; shot = 0; shotT = 0; if (l.isEmpty()) { Runnable r = then; tale = null; r.run(); } else sound.on(100, 1, 0, 0); }
    private void turnPage() { if (shot < tale.size() && tale.get(shot).ask >= 0) return; shot++; shotT = 0; if (shot >= tale.size()) { Runnable r = then; tale = null; r.run(); return; } if (tale.get(shot).stage != stage) stage(tale.get(shot).stage); sound.on(100, 1, 0, 0); }

    // ---- fingers ----------------------------------------------------------------------------------------------------------------
    private int runner = -1, hooker = -1; private float runX, runY, atX, atY; private float runT; private Object throwAt; private float hookAt = -9;
    private void finger(int kind, int id, float x, float y) {
        if (kind == CANCEL) { if (id == hooker && world != null) world.lift(); if (id == runner || id == hooker) { runner = id == runner ? -1 : runner; hooker = id == hooker ? -1 : hooker; if (world != null) world.stick(0, 0); } pressed = 0; return; }
        if (kind == DOWN) rush = -1; if (load != null) return; boolean live = page == PLAY && card == 0 && shows == null;
        if (kind == DOWN) { pressed = 0; for (int i = hits.size() - 1; i >= 0; i--) { float[] q = hits.get(i); if (x > q[0] && x < q[2] && y > q[1] && y < q[3]) { if (q[4] == ROPEUP) { Object o = scene.pick(x, y, 30 * s); if (o != null && o != world.home && world.canReach(o)) continue; } if ((int) q[4] == PAUSEB && pageT < 1.6f) return; pressed = (int) q[4]; pressT = 0; p.tick(.15f); return; } } if (live) down(id, x, y); else if (page == TALE && shotT > .45f) turnPage(); else if (page == PLAY && shows != null) endShow(); }
        else if (kind == MOVE) { if (id == hooker && runner < 0 && V.hyp(x - runX, y - runY) > 24 * s) { if (t - hookAt < .2f) world.unhook(); runner = id; runT = 9; } if (id == runner) { atX = x; atY = y; } }
        else { if (pressed > 0) { int q = pressed; pressed = 0; for (float[] r : hits) if (r[4] == q && x > r[0] - 20 * s && x < r[2] + 20 * s && y > r[1] - 20 * s && y < r[3] + 20 * s) { sound.on(101, 1, 0, 0); tap(q); break; } return; } if (id == hooker) { hooker = -1; if (world != null) world.lift(); } if (id == runner) { runner = -1; if (world != null) { world.stick(0, 0); if ((runT < .3f || throwAt != null && runT < 1.5f) && V.hyp(atX - runX, atY - runY) < 16 * s && live && world.held != null) { if (throwAt == null || !world.hook(throwAt)) tapGround(runX, runY); } } } }
    }
    private void down(int id, float x, float y) {
        if (world.state == World.ROPE || world.state == World.TOW) { Object o = scene.pick(x, y, 80 * s); if (o != null && o != world.tied && world.canReach(o)) { world.hook(o); hooker = id; return; } if (hooker < 0) { world.letGo(); if (runner < 0) { runner = id; runX = atX = x; runY = atY = y; runT = 9; } return; } }
        if (world.held != null && runner < 0) { runner = id; runX = atX = x; runY = atY = y; runT = 0; throwAt = scene.pick(x, y, 55 * s); if (throwAt instanceof Level.Grip && world.canReach(throwAt) && world.hook(throwAt)) { hooker = id; runner = -1; } return; }
        Object o = scene.pick(x, y, (world.state == World.AIR ? 95 : y > h * .62f && runner < 0 ? 30 : 60) * s); if (o != null && (world.canReach(o) || world.held != null && !(o instanceof Level.Grip))) { if (world.hook(o)) { hookAt = t; hooker = id; if (runner < 0) { runX = atX = x; runY = atY = y; } return; } }
        if (runner < 0) { runner = id; runX = atX = x; runY = atY = y; runT = 0; if (o != null) { scene.aim = o; if (save.coach) { float[] q = world.place(o); say(CAPT, q != null && V.len(q[0] - world.x, q[1] - world.y - 1.2f, q[2] - world.z) < world.kit.reach ? "Something is in the way. Move a little." : "Too far. Go closer.", 1.2f); } } } else if (world.held != null) tapGround(x, y);
    }
    private final float[] ray = new float[8];
    /** A short touch on no thing: what she carries flies there. */
    private void tapGround(float x, float y) { if (world.held == null) return; if (y < h * .62f && x > w * .2f && x < w * .8f) for (Level.Solid q : world.L.solids) if (q.look == Level.BOARDS && !q.gone && q.cz() > world.z - .5f && V.hyp(q.cx() - world.x, q.cz() - world.z) < 9.2f && Math.abs(q.y0 - world.y) < 2.5f) { world.toss(q.cx() + q.dx, q.y0 + 1.2f, q.cz() + q.dz, null); return; } for (Level.Solid q : world.L.solids) if (q.look == Level.PLATE && !q.on || q.look == Level.BOARDS && !q.gone) { boolean gate = q.look == Level.BOARDS; float[] at = {q.cx() + q.dx, gate ? q.y0 + 1.2f : q.y1 + q.dy, q.cz() + q.dz}; if (scene.mark(q, at, .2f, spot) && V.hyp(spot[0] - x, spot[1] - y) < Math.max((gate ? 75 : 50) * s, spot[3] * (gate ? 1.3f : .9f)) && (!gate || q.cz() > world.z)) { if (V.hyp(at[0] - world.x, at[2] - world.z) > 12) { if (save.coach) say(CAPT, "Too far. Go closer.", 1.6f); return; } world.toss(at[0], at[1], at[2], null); return; } } pt.ray(x, y, ray); float best = 14, gy = world.y; float dx = ray[0], dy = ray[1], dz = ray[2]; for (float q = 2; q < 20; q += .15f) { float px = pt.eye[0] + dx * q, py = pt.eye[1] + dy * q, pz = pt.eye[2] + dz * q; if (V.hyp(px - world.x, pz - world.z) > 15) break; best = q; if (py < Math.max(world.L.inHole(px, pz) ? -9 : 0, world.floor(px, pz, py + .3f, 0)) + .05f || world.blocked(px, py, pz, .05f, .1f, 0) != null && q > V.len(world.x - pt.eye[0], world.y + 1 - pt.eye[1], world.z - pt.eye[2])) break; } world.toss(pt.eye[0] + dx * best, pt.eye[1] + dy * best, pt.eye[2] + dz * best, null); }
    private void steer() { if (world == null || shows != null) return; if (runner < 0) return; float dx = atX - runX, dy = runY - atY, d = V.hyp(dx, dy), full = 46 * s; if (d > full * 1.35f) { runX += dx * (1 - full * 1.35f / d); runY -= dy * (1 - full * 1.35f / d); } if (d < 7 * s) { world.stick(0, 0); return; } float k = Math.min(1, d / full) / d, a = dx * k, b = dy * k, c = V.cos(scene.camYaw), q = V.sin(scene.camYaw); world.stick(a * c + b * q, -a * q + b * c); }

    private void tap(int id) {
        if (id >= LESSON) { twice = false; lesson(id - LESSON); return; } if (id >= STRETCH) { final int n = id - STRETCH; enter(n); return; }
        switch (id) {
            case GO: { final int n = Math.min(save.open, Levels.ALL - 1); if (save.open >= Levels.ALL) { go(WAY); wayLand = 6; } else if ((save.seen & 1) == 0 && n > 0) tell(Story.before(0, save), new Runnable() { public void run() { save.seen |= 1; keep(); enter(n); } }); else enter(n); break; }
            case WAYB: wayLand = Levels.land(Math.min(save.open, Levels.ALL - 1)); go(WAY); break; case FOLKB: go(FOLK); break; case PICTUREB: go(PICTURE); break; case LESSONB: go(LESSONS); break; case SETB: go(SET); break; case BACK: go(page == PICTURE ? FOLK : HOME); break; case LEFT: wayLand = Math.max(0, wayLand - 1); break; case RIGHT: wayLand = Math.min(6, wayLand + 1); break;
            case SOUND: save.sound = !save.sound; sound.on(save.sound, save.music); keep(); break; case MUSIC: save.music = !save.music; sound.on(save.sound, save.music); keep(); break; case VOICES: save.voices = !save.voices; sound.voices(save.voices); keep(); break; case COACH: save.coach = !save.coach; keep(); break; case QUIET: save.quiet = !save.quiet; scene.quiet = save.quiet; keep(); break;
            case ROPEUP: if (world != null) world.hook(world.home); break; case FASTER: rush = world.tide; break; case RESUME: card(0); break; case AGAIN: tries += card == LOST ? 1 : 0; twice = true; if (lesson >= 0) lesson(lesson); else play(stretch); break; case LEAVE: if (lesson >= 0) go(LESSONS); else { wayLand = Levels.land(stretch); go(WAY); } break; case NEXT: next(); break;
            case SKIP: skip(); break; case TRUTH: answer(1); break; case SILENCE: answer(2); break; case FIRST: { save.seen &= ~1L; final int back = save.open; tell(Story.before(0, save), new Runnable() { public void run() { if (back == 0) enter(0); else go(HOME); } }); break; } case PAUSEB: if (shows != null) endShow(); else card(PAUSE); break; case SHOW: twice = false; lesson(lesson); break; default:
        }
    }
    boolean busy() { return load != null; } void endShowNow() { if (shows != null) endShow(); }
    private void endShow() { shows = null; twice = true; lesson(lesson); }
    private void pressBack() { if (load != null) return; if (page == PLAY) { if (card == 0) { if (shows != null) go(LESSONS); else card(PAUSE); } else if (card == PAUSE) card(0); else tap(LEAVE); } else if (page == TALE) turnPage(); else if (page == HOME) { if (card == END) card(0); else p.exit(); } else go(page == PICTURE ? FOLK : HOME); }

    /** For tests: goes on without painting. */ public void dry(boolean d) { if (scene != null) scene.dry = d; }
    // ---- each picture -------------------------------------------------------------------------------------------------------------
    public void frame(float dt, double now) {
        if (!ready) return; dt = Math.min(dt, .1f); t += dt; pageT += dt; cardT += dt; pressT += dt; runT += dt; if (wordsT > 0) wordsT -= dt; if (pauseSoon) { pauseSoon = false; if (page == PLAY && card == 0) card(PAUSE); } while (backs > 0) { backs--; pressBack(); }
        List<float[]> l; synchronized (touches) { l = new ArrayList<float[]>(touches); touches.clear(); } for (float[] q : l) finger((int) q[0], (int) q[1], q[2], q[3]); hits.clear();
        if (load != null) { pt.clearLines(); pt.top.clear(); loading(); emptyFrame(); loadIn -= dt; if (loadIn < 0) { Runnable r = load; load = null; r.run(); nameT = 2.2f; } return; } if (nameT > 0) nameT -= dt;
        switch (page) { case PLAY: playing(dt); break; case TALE: telling(dt); break; default: menus(dt); }
    }
    private float nameT;
    private void emptyFrame() { boolean g = pt.ground; pt.ground = false; pt.duo = 0; pt.glitch = 0; pt.seaShow = 0; scene.blank(); pt.ground = g; }
    private void loading() { pt.over.ink(INK, 1).field(-w * .1f, -h * .05f, w * 1.2f, h * 1.1f, 3); pt.over.ink(NIGHT, 1); for (int i = 0; i < 6; i++) pt.over.seed(i * 7 + loadName.length()).dab(w * .5f, h * (.3f + .07f * i), -.12f, w * 1.3f, h * .06f); letters(loadLand, w * .5f, h * .43f, 30, .5f, ACID); big(loadName, w * .5f, h * .51f, 54, BONE); }

    private void playing(float dt) {
        World v = world; if (card == 0) {
            if (rush != v.tide) rush = -1; boolean fast = pressed == FASTER || rush >= 0; acc = Math.min(fast ? .3f : .12f, acc + dt * v.slow * (fast ? 4 : 1)); steer(); while (acc >= World.DT) { acc -= World.DT; if (shows != null) shows.step(); v.step(); if (guide != null && shows == null && v.state != World.DONE) guide.step(); if (v.state == World.GROUND) steps(v); }
            if (v.wordsT > 0 && v.words != null && v.words != said) { said = v.words; say(v.speaker, v.words, v.wordsT + 1); } if (v.helpedT > 2.4f && !v.helped.equals("")) { say("Nell", v.helped.equals("arm") ? "Our friend the octopus caught me!" : "The bird pulled me out!", 2.6f); v.helped = ""; }
            if (shows != null) { watch -= dt; if (watch < 0 || v.won) endShow(); } else if (v.won && v.aliveT > (v.great != null && v.great.kind == Great.SEA ? .6f : 2.1f)) won(); else if (v.lost && v.aliveT > .9f) { sound.on(103, 1, 0, 0); card(LOST); }
            sound.heat(v.great != null ? 1 : v.tide == World.SIGNS ? .5f + .5f * v.sign : v.tide == World.IN ? .8f : v.y < v.L.high && v.L.first < 1e8f ? .35f : .15f, v.tide == World.IN ? 1 : 0);
        }
        scene.hints = card == 0; scene.aim = guide != null && guide.tip == 1 && teaching() ? guide.tipAt : null; scene.showNow = save.coach && (lesson >= 0 || stretch < 23); scene.after = drawPlay; scene.frame(card == 0 ? dt : dt * .12f);
    }
    /** Down on the sand, and the line to the last safe place is not in the picture: a button for it. */
    private boolean climbable() { World v = world; if (v.great != null && v.tide != World.SIGNS && v.tide != World.IN) return false; if (shows != null || v.held != null || !v.canReach(v.home)) return false; float[] q = v.place(v.home); return !(pt.spot(q[0], q[1], q[2], spot) && spot[0] > 20 * s && spot[0] < w - 20 * s && spot[1] > 60 * s && spot[1] < h * .8f && v.clear(q[0], q[1] + .15f, q[2], pt.eye[0], pt.eye[1], pt.eye[2])); }
    /** The ring to catch in the air, if there is nothing to land on before it. */
    private Level.Grip nextRing(World v) { if (!(v.tied instanceof Level.Grip)) return null; Level.Grip a = (Level.Grip) v.tied, b = null; if (a.kind != Level.RING) return null; for (Level.Grip g : v.L.grips) if (g.kind == Level.RING && g != a && g.z > a.z + 1.5f && g.z < a.z + 9 && Math.abs(g.x - a.x) < 4 && v.free(g) && (b == null || g.z < b.z)) b = g; if (b == null) return null; for (float z = a.z + 1.5f; z < b.z; z += .5f) if (v.floor(a.x, z, a.y, .2f) > .5f) return null; return b; }
    private float idleT; private int rush = -1;
    private float pushT, pushX, pushZ; private Level.Solid pushed;
    private Level.Solid nailed;
    /** Boards that are in the way say what they need before anybody runs against them. */
    private void boards(World v) {
        if (!save.coach || shows != null || lesson >= 0 || stretch > 16) return; for (Level.Solid q : v.L.solids) { if (q.look != Level.BOARDS || q.gone) continue; float d = V.hyp(q.cx() - v.x, q.cz() - v.z); if (q.cz() < v.z - .5f || d > 9 || Math.abs(q.y0 - v.y) > 2.5f || !pt.spot(q.cx(), v.held != null ? q.y1 + .9f : Math.min(q.y1, v.y + 1.2f), q.cz(), spot)) continue;
            if (v.held != null) tag("Throw here", V.clamp(spot[0], w * .25f, w * .75f), V.clamp(spot[1], h * .16f, h * .7f), 30, ACID); else if (d < 5.5f && nailed != q && wordsT <= 0) { nailed = q; if (stretch < 4) stuckT = 99; say(CAPT, "Nailed shut. Throw something heavy at it!", 3); } return; }
    }
    /** Somebody runs against something: says what it needs, and lets the hand come sooner. */
    private void pushing(World v) {
        if (!save.coach || shows != null || v.state != World.GROUND || V.hyp(v.stickX(), v.stickZ()) < .5f || V.hyp(v.x - pushX, v.z - pushZ) > .5f) { pushT = 0; pushX = v.x; pushZ = v.z; return; } pushT += 1 / 60f; if (pushT < 1.1f || pushT > 1.1f + 1 / 60f) return;
        float a = (float) Math.atan2(v.stickX(), v.stickZ()); Level.Solid b = null; for (float q = .3f; q < 1.3f && b == null; q += .2f) b = v.blocked(v.x + V.sin(a) * q, v.y, v.z + V.cos(a) * q, .1f, 1.7f, .6f); if (b == null) return; stuckT = 99;
        say(CAPT, b.look == Level.BOARDS ? "Nailed shut. Throw something heavy!" : b.look == Level.DOOR ? "Put something on the yellow plate. That opens it." : b.look == Level.FLOAT ? "Too high. Wait until the water lifts it." : v.free(v.home) && !(guide != null && guide.tip == 1 && guide.tipAt != v.home) ? "Too high. Climb back on your rope." : "Too high. Use your hook.", 3);
    }
    private String said; private float stepWas, upSeen = -9;
    private void steps(World v) { if (v.runs - stepWas > 1.05f || v.runs < stepWas) { stepWas = v.runs; sound.on(World.STEP, v.under == null ? 0 : 1, 0, Levels.land(stretch)); } }
    private final Runnable drawPlay = new Runnable() { public void run() { overPlay(); } }, drawMenu = new Runnable() { public void run() { overMenu(); } }, drawTale = new Runnable() { public void run() { overTale(); } };

    /** Is the pointing hand wanted now? Always at first, later only when somebody has not got on for a while. */
    private boolean teaching() { return shows == null && (lesson >= 0 || save.coach && (stretch < 2 || stuckT > (stretch < 7 ? 7 : 14))); }
    private float stuckT; private int guideAt; private float tipT; private int tipWas;
    private void overPlay() {
        World v = world; float top = cutTop + 26 * s;
        if (card == 0) {
            if (guide != null) { if (guide.at != guideAt || v.state != World.GROUND && v.state != World.PULL || v.tide == World.IN || v.great != null && v.great.mode == Great.HURT) { guideAt = guide.at; stuckT = 0; } else stuckT += 1 / 60f; if (guide.tip != tipWas) { tipWas = guide.tip; tipT = 0; } tipT += 1 / 60f; if (teaching() && v.state != World.DONE) hand(); }
            { float n = Math.max(v.kit.hearts, v.hearts); pt.top.ink(INK, .6f).seed(4); pt.top.straight(6 * s, top + 10 * s, 26 * s + n * 27 * s, top + 10 * s, 36 * s, 4 * s); }
            for (int i = 0; i < Math.max(v.kit.hearts, v.hearts); i++) heart(26 * s + i * 27 * s, top + 8 * s, i < v.hearts, i == v.hearts - 1 && v.hearts == 1);
            if (v.L.folk > 0) { lantern(32 * s, top + 44 * s); letters(v.folkSafe + " of " + v.L.folk + (v.folkLost > 0 ? ", " + v.folkLost + " lost" : ""), 52 * s, top + 54 * s, 25, 0, BONE); }
            if (v.found > 0) scrap(w - 84 * s, top + 8 * s, 9 * s); button("", w - 34 * s, top + 8 * s, 44 * s, pageT > 1 ? 44 * s : -99 * s, PAUSEB, 0); pt.top.ink(INK, .8f).seed(2); pt.top.dab(w - 34 * s, top + 8 * s, .1f, 48 * s, 40 * s); pt.topLine(w - 41 * s, top - 2 * s, w - 41 * s, top + 18 * s, 6 * s, BONE); pt.topLine(w - 27 * s, top - 2 * s, w - 27 * s, top + 18 * s, 6 * s, BONE);
            if (shows != null) { big("Watch", w * .5f, h * .16f, 50, ACID); showHand(); } else if (nameT > 0 && wordsT <= 0) { pt.top.ink(INK, .8f).field(w * .5f - pt.type.width(v.L.name, 42 * s) * .5f - 26 * s, h * .15f - 36 * s, pt.type.width(v.L.name, 42 * s) + 52 * s, 50 * s, 7); big(v.L.name, w * .5f, h * .15f, 42, BONE); }
            if (runner >= 0 && runT < 60) { float r = 46 * s; pt.over.ink(BONE, .35f).seed(3); pt.over.ring(runX, runY, r, r, 0, 1.1f, 4 * s, 1); pt.over.ink(ACID, .8f).seed(4); pt.over.ring(atX, atY, 13 * s, 13 * s, 0, 1.6f, 8 * s, 1); }
            if (lesson < 0 && shows == null && stretch > 0 && v.great == null && v.L.first < 1e8f && v.state == World.GROUND && (v.y > v.L.high || v.under != null && v.under.look == Level.FLOAT) && !v.out && v.tied == null && V.hyp(v.stickX(), v.stickZ()) < .1f) idleT += 1 / 60f; else if (pressed != FASTER && rush < 0) idleT = 0;
            if (idleT > 1.5f) button("Faster", w * .84f, h * .30f, 124 * s, 48 * s, FASTER, 3);
            if (v.great != null && save.coach) fightTags(v);
            Level.Grip nx = v.state == World.ROPE && stretch < 14 ? nextRing(v) : null; if (nx != null) { float[] q = v.place(nx); if (q != null && scene.mark(nx, q, 0, spot)) tag(scene.now ? "Now touch this!" : "Hold...", V.clamp(spot[0], w * .3f, w * .7f), spot[1] - 52 * s, 34, ACID); } else if (scene.now && v.state == World.ROPE && stretch < 12 && pt.spot(v.x, v.y + 2.2f, v.z, spot)) tag("Now!", V.clamp(spot[0] + 92 * s, w * .2f, w * .85f), spot[1], 38, ACID);
            boards(v); pushing(v); boolean up = climbable(); if (up) upSeen = t; else if (t - upSeen < .4f) hits.add(new float[]{6 * s, h * .575f - 32 * s, 172 * s, h * .575f + 32 * s, -1}); if (up) { button("Climb back", 88 * s, h * .575f, 160 * s, 54 * s, ROPEUP, 1); }
            if (wordsT > 0 && words.length() > 0) speech(speaker, words, 0, Math.min(1, wordsT * 3)); return;
        }
        if (card == PAUSE) { shade(.66f); big(v.L.name, w * .5f, h * .22f, 46, BONE); button("Go on", w * .5f, h * .36f, 270 * s, 74 * s, RESUME, 1); button("Start again", w * .5f, h * .47f, 240 * s, 56 * s, AGAIN, 2); if (lesson >= 0) button("Show me once more", w * .5f, h * .56f, 280 * s, 56 * s, SHOW, 2); button(lesson >= 0 ? "Other lessons" : "Leave", w * .5f, h * .65f, 240 * s, 56 * s, LEAVE, 2); toggles(h * .77f); }
        else if (card == LOST) { shade(.72f); big("Not this time", w * .5f, h * .2f, 52, FIRE); int m = most(); lines(REASON[m], w * .5f, h * .30f, 30, BONE, w * .84f); lines(m == 0 ? "" : WHY[m], w * .5f, h * .41f, 27, GOLD, w * .82f); if (tries < 3) letters("The captain lends you one more heart.", w * .5f, h * .56f, 24, .5f, TEAL); button("Again", w * .5f, h * .66f, 270 * s, 76 * s, AGAIN, 1); button("Leave", w * .5f, h * .77f, 200 * s, 52 * s, LEAVE, 2); }
        else if (card == CLEAR) result();
    }
    /** Where to look for the piece of the painting that was not found. */
    private String where() { float z = 0, y = 0, end = 1; for (Level.Solid q : world.L.solids) end = Math.max(end, q.z1); for (Level.Put q : world.L.things) if (q.kind == Level.FIND) { z = q.z; y = q.y; } return "You walked past a piece of a torn painting. It lies " + (z < end * .33f ? "near the start" : z < end * .66f ? "about half way" : "near the end") + (y > 5.5f ? ", high up." : y < 1.5f ? ", down on the sand." : "."); }
    private int most() { int b = 0; for (int i = 1; i < 11; i++) if (hitBy[i] > hitBy[b] || b == 0 && hitBy[i] > 0) b = i; return b; }
    private static final String[] REASON = {"You lost all your hearts.", "You fell most often.", "The water caught you most often.", "The crabs got you most often.", "The eels got you most often.", "You went too close to the teeth.", "It struck you most often.", "The birds got you most often.", "You ran over the edge.", "The sea struck you.", "What it threw hit you most often."};
    private void result() {
        World v = world; shade(.62f); float y = h * .17f; if (lesson >= 0) { big("Well done!", w * .5f, h * .26f, 60, ACID); lines(TAUGHT[lesson], w * .5f, h * .36f, 30, BONE, w * .82f); button("Go on", w * .5f, h * .62f, 270 * s, 76 * s, NEXT, 1); button("Once more", w * .5f, h * .73f, 220 * s, 54 * s, AGAIN, 2); return; }
        String title = v.great != null ? v.great.kind == Great.SEA ? v.great.result == 1 ? "The sea is chained" : "The lock is open" : v.great.result == 1 ? "It has fallen" : "It is free" : v.L.folk > 0 ? v.folkLost == 0 ? "Everybody is over!" : v.folkSafe + " are over" : "The way is open"; big(title, w * .5f, y, 54, ACID); y += 66 * s; List<String[]> o = new ArrayList<String[]>();
        if (v.great != null && v.great.kind != Great.SEA) o.add(new String[]{"g", v.great.result == 1 ? Story.TORN[v.great.kind] : Story.FREED[v.great.kind]}); if (v.L.folk > 0) o.add(new String[]{"l", v.folkLost == 0 ? "All " + v.L.folk + " people made it." : v.folkLost + (v.folkLost == 1 ? " was" : " were") + " too slow for the water. Ring as soon as the sand is dry."});
        for (int q : v.saved) o.add(new String[]{"f", q == Levels.CROWD ? "A whole group follows you now. One more heart for you." : Story.NAME[q] + " comes along. " + Story.GIFT[q]}); for (Level.Put q : v.L.things) if (q.kind == Level.MAN && !v.saved.contains(q.extra)) o.add(new String[]{"x", q.extra == Levels.CROWD ? "The group was lost." : "The " + Story.NAME[q.extra].toLowerCase(java.util.Locale.ROOT) + " was lost."});
        boolean find = false; for (Level.Put q : v.L.things) if (q.kind == Level.FIND) find = true; if (find) o.add(new String[]{v.found > 0 ? "m" : "n", v.found > 0 ? "Piece " + save.finds() + " of 41 of the painting." : where()}); int m = most(); if (v.great == null || v.great.kind != Great.SEA) o.add(new String[]{"h", v.hurts == 0 ? "Not hurt once." : "Hurt " + (v.hurts == 1 ? "once" : v.hurts == 2 ? "twice" : v.hurts + " times") + ". " + (m > 0 ? WHY[m] : "")});
        for (String[] q : o) { if (cardT < .15f + .22f * o.indexOf(q)) break; float x = w * .13f; char c = q[0].charAt(0); if (c == 'l') lantern(x, y + 2 * s); else if (c == 'm') scrap(x, y, 11 * s); else if (c == 'n') { pt.top.ink(BONE, .6f).seed(4); pt.top.ring(x, y, 11 * s, 11 * s, 0, 1.1f, 3 * s, 1); } else if (c == 'h') heart(x, y, v.hurts == 0, false); else if (c == 'x') { pt.topLine(x - 9 * s, y - 9 * s, x + 9 * s, y + 9 * s, 6 * s, FIRE); pt.topLine(x + 9 * s, y - 9 * s, x - 9 * s, y + 9 * s, 6 * s, FIRE); } else { pt.top.ink(c == 'g' ? GOLD : TEAL, 1).seed(4); pt.top.ring(x, y, 11 * s, 11 * s, 0, 2.2f, 5 * s, 2 * s); } List<String> f = pt.type.fold(q[1], 26 * s, w * .72f); for (String r : f) { pt.topWrite(r, w * .2f, y + 9 * s, 26 * s, 0, c == 'x' ? 0xff9a88 : BONE); y += 31 * s; } y += 17 * s; }
        button("Go on", w * .5f, Math.max(y + 60 * s, h * .74f), 280 * s, 78 * s, NEXT, 1); button("Play it again", w * .5f, Math.max(y + 60 * s, h * .74f) + 84 * s, 210 * s, 52 * s, AGAIN, 2);
    }
    /** In the fights only what can be done now has a name: tear, or stand at a post, and there pull. */
    private void fightTags(World v) {
        float s = h / 1000f; boolean sea = v.great.kind == Great.SEA, soft = false, post = scene.atPost(); if (v.great.over || v.tied != null || v.busy() && !sea) return; for (Great.Spot q : v.great.spots) if (q.kind == Great.SOFT && q.open) soft = true; Great.Spot one = null; float most = 1e9f;
        for (Great.Spot q : v.great.spots) { if (!q.open || q == v.tied || !pt.spot(q.x, q.y, q.z, spot) || spot[0] < 0 || spot[0] > w) continue; if (sea) { boolean chain = q.kind == Great.SOFT; tag(chain ? "Pull the chain" : "Open the lock", V.clamp(spot[0], w * .27f, w * .73f), spot[1] + (chain ? 74 : 112) * s, 30, chain ? GOLD : ACID); continue; } if (!v.clear(q.x, q.y + .15f, q.z, pt.eye[0], pt.eye[1], pt.eye[2])) continue; if (q.kind == Great.SOFT) { tag("Tear", V.clamp(spot[0], w * .2f, w * .8f), spot[1] - 62 * s, 30, GOLD); return; } float d = Math.abs(spot[0] - w / 2); if (post && d < most) { most = d; one = q; } }
        if (sea && v.great.mode == Great.TELL && !v.great.throwing() && !v.great.near() && v.state == World.GROUND) { if (v.great.wide()) { Level.Grip r = null; most = 1e9f; for (Level.Grip q : v.L.grips) if (q.kind == Level.RING && Math.abs(q.x - v.x) < most && pt.spot(q.x, q.y, q.z, spot) && spot[0] > 0 && spot[0] < w) { most = Math.abs(q.x - v.x); r = q; } if (r != null && pt.spot(r.x, r.y, r.z, spot)) { for (int i = 0; i < 5; i++) { pt.over.ink(i % 2 == 0 ? ACID : BONE, 1).seed(i + (int) (t * 8)); pt.over.press = i & 1; pt.over.ring(spot[0], spot[1], (58 + 5 * i) * s, (55 + 5 * i) * s, i * 1.9f + (int) (t * 8), .35f + .1f * i, (4 + 3 * (i % 3)) * s, 4 * s); } pt.over.press = 0; tag("Hang on here!", V.clamp(spot[0], w * .27f, w * .73f), spot[1] + 92 * s, 32, ACID); } } else if (Math.abs(v.x - v.great.tx) < 2.5f && pt.spot(v.x, v.y + 2.3f, v.z, spot)) tag("Run!", V.clamp(spot[0], w * .2f, w * .8f), spot[1], 34, FIRE); return; }
        if (sea || soft || v.great.mode == Great.TELL || v.great.mode == Great.STRIKE || v.great.mode == Great.RUSH) return; if (one != null && pt.spot(one.x, one.y, one.z, spot)) { tag("Pull the links", V.clamp(spot[0], w * .27f, w * .73f), spot[1] - 50 * s, 27, ACID); return; } if (post) return;
        float[] near = null; most = 13; for (float[] p : v.L.posts) { float d = V.hyp(p[0] - v.x, p[2] - v.z); if (d < most && pt.spot(p[0], p[1] + 1.2f, p[2], spot) && spot[0] > w * .04f && spot[0] < w * .96f && spot[1] > 0 && spot[1] < h) { most = d; near = p; } } if (near != null && pt.spot(near[0], near[1] + 1.2f, near[2], spot)) tag("Stand here", V.clamp(spot[0], w * .2f, w * .8f), spot[1] - 30 * s, 25, ACID);
    }
    private static final String[] TAUGHT = {"Slide to run. She jumps edges by herself. Touch the iron to climb high walls.", "Touch a ring and hold. Let go when you swing up.", "Light things come to you. Heavy things pull you to them.", "Dark sand means water. Be high up, or hold on.", "In the water, heavy crates float. Then you can pull them.", "Hook a crab, and it comes to you. Throw it at the next one.", "Stand at a post to pull the links off. Or tear at the soft spot when it is stuck.", "Ring the bell when the sand has just dried. Then keep the crabs away."};

    // ---- the hand that points ------------------------------------------------------------------------------------------------------------
    private void hand() {
        Bot g = guide; World v = world; float beat = (t * .9f) % 1; String said = "";
        if (climbable() && (g.tip == 1 && g.tipAt == v.home || g.tip == 2 && g.tipZ < v.z)) press(w * .23f, h * .58f, beat); else if (v.held != null && g.tip == 4) { if (scene.mark(g.tipAt, new float[]{g.tipX, g.tipY, g.tipZ}, .4f, spot)) { press(spot[0], spot[1], beat); said = "Touch there to throw"; } }
        else if (g.tip == 1 && g.tipAt != null) { float[] q = v.place(g.tipAt); if (q != null && scene.mark(g.tipAt, q, 0, spot)) { boolean ring = g.tipAt instanceof Level.Grip && ((Level.Grip) g.tipAt).kind == Level.RING || g.tipAt instanceof World.Beast && ((World.Beast) g.tipAt).kind >= Level.GULL; press(V.clamp(spot[0], 30 * s, w - 60 * s), V.clamp(spot[1], 60 * s, h - 120 * s), ring ? .4f : beat); said = ring ? "Touch and hold" : "Touch"; } }
        else if (g.tip == 3) said = hooker < 0 ? "Tap to let go!" : "Let go!"; else if (v.state == World.ROPE || v.state == World.TOW) said = v.wantsHold() ? "Hold..." : "Let go!"; else if (v.state == World.PULL) said = "Hold and pull...";
        else if (g.tip == 2 && v.great == null && v.state == World.GROUND && v.y > v.L.high && (v.tide == World.SIGNS || v.tide == World.IN) && v.floor(g.tipX, g.tipZ, v.y + 1, 0) < v.L.high) said = v.tide == World.IN ? "Wait up here" : "The water is coming. Wait!";
        else if (g.tip == 2) { float a = (float) Math.atan2(g.tipX - v.x, g.tipZ - v.z) - scene.camYaw, k = V.step(0, .7f, beat), x0 = w * .5f, y0 = h * .75f, r = 74 * s; float x = x0 + V.sin(a) * r * k, y = y0 - V.cos(a) * r * k; pt.over.ink(ACID, .9f).seed(5); pt.over.straight(x0, y0, x, y, 9 * s, 1); thumb(x, y, 1); said = stretch < 2 || lesson >= 0 ? "Slide and hold to run" : ""; }
        else if (v.tide == World.IN && v.y > v.L.high && v.state == World.GROUND) said = "Wait up here"; else if (v.tide == World.SIGNS && v.y > v.L.high) said = "The water is coming. Wait!"; if (said.length() > 0 && tipT > .12f && wordsT <= 0) big(said, w * .5f, h * .955f - cutBottom, 36, ACID);
    }
    /** The finger of the one who shows. */
    private void showHand() { World v = world; if (v.tied != null && pt.spot(v.hx, v.hy, v.hz, spot)) thumb(spot[0], spot[1], 1); float d = V.hyp(v.stickX(), v.stickZ()); if (d > .15f) { float a = (float) Math.atan2(v.stickX(), v.stickZ()) - scene.camYaw, x0 = w * .5f, y0 = h * .82f, r = 60 * s * d; pt.over.ink(BONE, .5f).seed(3); pt.over.ring(x0, y0, 60 * s, 60 * s, 0, 1.1f, 4 * s, 1); thumb(x0 + V.sin(a) * r, y0 - V.cos(a) * r, 1); } }
    private void press(float x, float y, float beat) { float k = V.step(0, .35f, beat) * (1 - V.step(.75f, 1, beat)); float o = (1 - k) * 26 * s; if (k > .8f) { pt.over.ink(ACID, 1).seed((int) (t * 12)); pt.over.ring(x, y, 30 * s, 30 * s, 0, 1.4f, 5 * s, 2 * s); } thumb(x + o, y + o, 1); }
    /** A pointing hand, its fingertip at x, y. */
    private void thumb(float x, float y, float a) {
        Lines l = pt.over; float q = s * 1.15f; for (int k = 0; k < 2; k++) { float e = k == 0 ? 7 * q : 0; l.ink(k == 0 ? INK : BONE, a); l.seed(11).straight(x + 2 * q, y + 3 * q, x + 15 * q, y + 40 * q, 13 * q + e, 0); l.seed(12).straight(x + 13 * q, y + 27 * q, x + 30 * q, y + 56 * q, 14 * q + e, 0); l.seed(13).straight(x + 22 * q, y + 25 * q, x + 38 * q, y + 52 * q, 13 * q + e, 0); l.seed(14).straight(x + 31 * q, y + 26 * q, x + 44 * q, y + 48 * q, 12 * q + e, 0); l.seed(15).dab(x + 27 * q, y + 52 * q, .9f, 44 * q + e, 34 * q + e); l.seed(16).straight(x + 0 * q, y + 38 * q, x + 18 * q, y + 58 * q, 12 * q + e, 0); }
        l.ink(FIRE, a).seed(17); l.straight(x + 22 * q, y + 78 * q, x + 54 * q, y + 62 * q, 15 * q, 0);
    }

    // ---- telling, drawn ---------------------------------------------------------------------------------------------------------------------
    private float speaking;
    private void telling(float dt) { Story.Shot q = tale.get(shot); if (shotT == 0) speaking = sound.voice(q.who.isEmpty() ? "Nell" : q.who, q.words); shotT += dt; float read = Math.max(q.secs, 1.8f + .062f * q.words.length()); if (q.ask < 0 && shotT > (speaking > 0 ? Math.max(q.secs, speaking + .35f) : read + .8f)) { turnPage(); if (page != TALE || tale == null) { emptyFrame(); return; } q = tale.get(shot); } scene.after = drawTale; scene.show(q, shotT, dt); }
    private void overTale() { Story.Shot q = tale.get(shot); if (q.map >= 0) map(q.map); if (q.ask >= 0) { float y = h - cutBottom; big("What do you say?", w * .5f, y - 262 * s, 40, BONE); button(q.yes, w * .5f, y - 192 * s, 430 * s, 76 * s, TRUTH, 1); button(q.no, w * .5f, y - 100 * s, 430 * s, 76 * s, SILENCE, 2); return; } if (shotT > .25f) speech(q.who, q.words, h - cutBottom - 74 * s, Math.min(1, (shotT - .25f) * 4)); button("Skip", w - 52 * s, cutTop + 36 * s, 82 * s, 40 * s, SKIP, 3); }
    private static final int[] PAPER = {0xe6cf9c, 0xdcc08a, 0xeedcb0, 0xd4b47c};
    /** The whole way on one sheet: the ferry at the foot, the harbour and the land at the top, and the ships in between. */
    private void map(int land) {
        Lines l = pt.over; float x0 = w * .06f, x1 = w * .94f, y0 = cutTop + 66 * s, y1 = h - cutBottom - 272 * s, d = (y1 - y0) / 7.6f; int m = 34, tick = save.quiet ? 0 : (int) (shotT * 5);
        for (int k = 0; k < 2; k++) for (int i = 0; i < m; i++) { l.press = 3; l.ink(PAPER[(i * 5 + k) % 4], 1).seed(i + k * 50); float y = y0 + (y1 - y0) * (i + .5f) / m; l.straight(x0 - 14 * s * V.hash(i + k * 9), y, x1 + 14 * s * V.hash(i * 3 + k), y + 6 * s * (V.hash(i * 7) - .5f), (y1 - y0) / m * 2.1f, 2 * s); }
        for (int i = 0; i < 9; i++) { l.ink(i % 2 == 0 ? 0x6f9a58 : 0x8db468, 1).seed(i + 90); float y = y0 + d * .62f * (i + .5f) / 9; l.straight(x0 - 8 * s, y, x1 + 8 * s, y + 5 * s * V.sin(i), d * .13f, 2 * s); } l.press = 0;
        float[] q = new float[7 * 8 * 2], at = new float[14]; int n = 0; for (int i = 0; i < 7; i++) { at[i * 2] = w * (.5f + (i == 6 ? -.07f : i == 0 ? -.08f : i % 2 == 0 ? -.22f : .17f)); at[i * 2 + 1] = y1 - d * (.55f + i * 1.02f); }
        float u = land + (land > 0 ? Math.min(0, shotT * .7f - 1.6f) : 0); // the mark walks up from the last place
        for (int i = 0; i < 6; i++) for (int j = 0; j < 8; j++) { float t = j / 8f, e = t * t * (3 - 2 * t), a = at[i * 2] + (at[i * 2 + 2] - at[i * 2]) * e, b = at[i * 2 + 1] + (at[i * 2 + 3] - at[i * 2 + 1]) * t; if (j % 2 == 0) { l.ink(i + t < u ? FIRE : 0x7a5a3a, 1).seed(i * 8 + j); float t2 = t + .075f, e2 = t2 * t2 * (3 - 2 * t2); l.straight(a, b, at[i * 2] + (at[i * 2 + 2] - at[i * 2]) * e2, at[i * 2 + 1] + (at[i * 2 + 3] - at[i * 2 + 1]) * t2, 7 * s, 1 * s); } }
        for (int i = 0; i < 7; i++) { float x = at[i * 2], y = at[i * 2 + 1]; mark(l, i, x, y, 34 * s); boolean left = x < w * .45f; String name = Story.LAND[i]; pt.write(name, i == 6 ? x + 62 * s : left ? x + 62 * s : x - 62 * s, y + 8 * s, 29 * s, i == 6 || left ? 0 : 1, i == land ? 0xb01c14 : INK, 1); }
        int k = Math.max(0, Math.min(5, (int) u)); float t = V.clamp(u - k, 0, 1), e = t * t * (3 - 2 * t), px = at[k * 2] + (at[k * 2 + 2] - at[k * 2]) * e, py = at[k * 2 + 1] + (at[k * 2 + 3] - at[k * 2 + 1]) * t; l.ink(FIRE, 1).seed(tick); l.ring(px, py, 50 * s, 40 * s, 0, 2.2f, 6 * s, 3 * s);
        pt.write("Land", x0 + 16 * s, y0 + 34 * s, 33 * s, 0, INK, 1);
    }
    /** What stands for each part of the way: ships in a few strokes, a gap, a wall, houses. */
    private void mark(Lines l, int i, float x, float y, float r) {
        l.press = 0; l.ink(INK, 1).seed(i * 7 + 3); float t = r * .13f; if (i < 4) { float k = i == 2 ? 1.25f : 1; float[] c = {x - r * k, y, x - r * .7f * k, y + r * .42f, x, y + r * .5f, x + r * .7f * k, y + r * .42f, x + r * k, y - r * .05f}; l.line(c, null, 5, t * 1.4f, 1 * s, true); l.straight(x - r * k, y, x + r * k, y - r * .05f, t * 1.2f, 1 * s);
            if (i == 0) { l.straight(x - r * .6f, y - r * .3f, x + r * .6f, y - r * .3f, t * 2.4f, 1 * s); l.straight(x + r * .1f, y - r * .3f, x + r * .1f, y - r * .85f, t * 2, 1 * s); } else if (i == 1) { l.straight(x, y, x, y - r, t, 1 * s); l.straight(x, y - r, x + r * .7f, y - r * .12f, t, 1 * s); } else if (i == 2) { l.straight(x - r * .4f, y, x - r * .4f, y - r * .85f, t * 2.6f, 1 * s); l.straight(x + r * .35f, y, x + r * .35f, y - r * .85f, t * 2.6f, 1 * s); } else { l.straight(x, y, x, y - r * .8f, t * 1.6f, 1 * s); l.ink(0xf0a01c, 1).seed(9); l.ring(x, y - r * .95f, r * .16f, r * .16f, 0, 2, t * 2, 1 * s); } }
        else if (i == 4) { for (int j = 0; j < 7; j++) { l.ink(j % 2 == 0 ? INK : 0x2c3a5c, 1).seed(j); l.straight(x - r * (1.1f - .12f * j), y - r * .35f + r * .14f * j, x + r * (1.1f - .12f * j), y - r * .35f + r * .14f * j, t * 1.9f, 1 * s); } }
        else if (i == 5) for (int j = 0; j < 5; j++) { l.ink(j % 2 == 0 ? 0x6a4a38 : 0x8a6448, 1).seed(j); l.straight(x - r + r * .5f * j, y + r * .5f, x - r * .95f + r * .5f * j, y - r * (.5f + .3f * V.hash(j * 3)), r * .42f, 1 * s); }
        else for (int j = 0; j < 3; j++) { float a = x + (j - 1) * r * .72f, b = y + r * .1f * (j % 2); l.ink(0xf3e9d2, 1).seed(j); l.straight(a - r * .28f, b + r * .2f, a + r * .28f, b + r * .2f, r * .5f, 1 * s); l.ink(0xc4402c, 1).seed(j + 5); l.straight(a - r * .4f, b, a, b - r * .42f, t * 1.8f, 1 * s); l.straight(a, b - r * .42f, a + r * .4f, b, t * 1.8f, 1 * s); }
    }
    /** Who says what, on painted ground at the foot of the picture. */
    private void speech(String who, String what, float bottom, float a) {
        if (what.length() == 0) return; float px = 29 * s; List<String> l = pt.type.fold(what, px, w * .69f); float hh = l.size() * 34 * s + (who.length() > 0 ? 30 * s : 8 * s), wide = w * .94f, y = bottom > 0 ? bottom - hh : cutTop + (world != null && world.L.folk > 0 ? 112 : 80) * s; if (bottom <= 0 && l.size() == 1) wide = Math.min(wide, pt.type.width(what, px) + w * .13f); pt.over.ink(INK, .86f * a).field(w * .03f, y - 12 * s, wide, hh + 24 * s, 5 + what.length()); y += 22 * s; if (who.length() > 0) { pt.write(who, w * .08f, y, 23 * s, 0, tint(who), a); y += 31 * s; } else y += 6 * s; for (String q : l) { pt.write(q, w * .08f, y, px, 0, who.length() > 0 ? BONE : 0xfff0c0, a); y += 34 * s; }
    }
    private static int tint(String who) { return who.equals("Nell") ? TEAL : who.equals("Bo") ? GOLD : who.equals("Warden") ? FIRE : who.equals(CAPT) ? 0x9ab8ff : ACID; }

    // ---- menus ---------------------------------------------------------------------------------------------------------------------------------
    private int wayLand; private Story.Shot view;
    /** Which pieces of the torn painting are there, spread over it so that early ones already show something. */
    private boolean piece(int i) { int k = 0; for (int n = 0; n < Levels.ALL; n++) if (Levels.make(n).finds() && (k++ * 17 % 41) == i) return (save.marks[n] & 2) != 0; return false; }
    private final boolean[] pieces = new boolean[41]; private int counted = -1;
    private void painting() {
        if (counted != save.finds()) { counted = save.finds(); for (int i = 0; i < 41; i++) pieces[i] = piece(i); } big("The painting", w * .5f, cutTop + 92 * s, 46, BONE); letters(counted + " of 41 pieces", w * .5f, cutTop + 124 * s, 25, .5f, GOLD);
        float x0 = w * .05f, y0 = cutTop + 150 * s, ww = w * .9f, hh = h - cutBottom - 30 * s - y0, d = hh / 9; int i = 0; Lines l = pt.top; l.ink(INK, 1).seed(3); l.straight(0, y0 / 2 + d * .02f, w, y0 / 2 + d * .02f, 0, 0);
        for (int row = 0; row < 9; row++) { int c = row % 2 == 0 ? 5 : 4; for (int col = 0; col < c; col++, i++) { if (pieces[i]) continue; float cw = ww / c, x = x0 + cw * (col + .5f), y = y0 + d * (row + .5f), t = (V.hash(i * 3.3) - .5f) * .16f; l.ink(0x2a2440, 1).seed(i * 5 + 1); l.straight(x - cw * .53f, y + t * cw, x + cw * .53f, y - t * cw, d * 1.1f, 0); l.ink(0x3a3254, 1).seed(i * 5 + 2); l.straight(x - cw * .42f, y + t * cw, x + cw * .40f, y - t * cw, d * .72f, 3 * s); } }
        if (counted == 0) lines("The water leaves pieces of it on the way.", w * .5f, h * .5f, 28, BONE, w * .7f);
    }
    private void menus(float dt) {
        if (page == PICTURE) { if (backdrop != 1000) { stage = -1; stage(53); stage = -1; backdrop = 1000; view = Story.painting(); } scene.after = drawMenu; scene.show(view, 2 + pageT % 40, dt); return; }
        int land = page == WAY ? wayLand : Levels.land(Math.min(save.open, Levels.ALL - 1)), n = Levels.first(land); if (backdrop != n) { stage = -1; stage(n); stage = -1; backdrop = n; view = new Story.Shot(); view.stage = n; view.secs = 60; view.a = new float[]{-2.6f, 6.0f, -5.4f, .6f, 5.4f, 6}; view.b = new float[]{2.2f, 6.4f, -5.0f, -.4f, 5.6f, 6}; view.fov = .8f; float ey = n == 0 ? .5f : 0; view.a[1] += ey; view.b[1] += ey; view.who("nell", .5f, 1.3f, 6, "idle1"); if (land > 0) { view.who("captain", -1.5f, .4f, 12, "idle0"); for (int i = 0; i < Math.min(5, land + 1); i++) view.who("p" + (i * 3 + 1), 1.9f + .9f * (i % 2), .8f - .8f * i, -10 + i * 9, "idle" + i % 3); } }
        scene.after = drawMenu; float u = pageT % 120; view.secs = 60; view.duo = page == HOME && card == 0 && blow() < .26f ? blow() < .12f ? 3 : 1 : 0; scene.show(view, 1 + (u < 60 ? u : 120 - u), dt);
    }
    private void overMenu() {
        if (page == HOME) {
            if (card == END) { ended(); return; }
            float y = h * .16f + cutTop * .5f; title(w * .5f, y); pt.top.ink(INK, .8f).field(w * .20f, y + 128 * s, w * .64f, 40 * s, 9); letters("Get everyone to land.", w * .5f, y + 157 * s, 27, .5f, GOLD);
            boolean fresh = save.open == 0, all = save.open >= Levels.ALL; button(fresh ? "Play" : all ? "Choose a stretch" : "Go on", w * .5f, h * .70f, 300 * s, 88 * s, GO, 1); if (!fresh && !all) { String q = Story.LAND[Levels.land(save.open)] + ": " + nameOf(save.open); float ww = pt.type.width(q, 24 * s) + 30 * s; pt.top.ink(INK, .8f).field(w * .5f - ww / 2, h * .70f + 52 * s, ww, 34 * s, 6); letters(q, w * .5f, h * .70f + 77 * s, 24, .5f, BONE); }
            float yy = h * .86f; if (!fresh) { button("The way", w * .2f, yy, 128 * s, 58 * s, WAYB, 2); button("With you", w * .5f, yy, 128 * s, 58 * s, FOLKB, 2); button("Lessons", w * .8f, yy, 128 * s, 58 * s, LESSONB, 2); } else button("Lessons", w * .5f, yy, 150 * s, 58 * s, LESSONB, 2); button("Settings", w * .5f, h * .945f - cutBottom * .5f, 140 * s, 48 * s, SETB, 3); return;
        }
        if (page == PICTURE) { painting(); button("Back", 58 * s, cutTop + 40 * s, 90 * s, 46 * s, BACK, 3); return; }
        shade(page == WAY ? .42f : .7f); button("Back", 58 * s, cutTop + 40 * s, 90 * s, 46 * s, BACK, 3);
        if (page == WAY) way(); else if (page == FOLK) folk(); else if (page == LESSONS) lessons(); else settings();
    }
    private final java.util.HashMap<Integer, String> names = new java.util.HashMap<Integer, String>(); private String nameOf(int n) { String q = names.get(n); if (q == null) names.put(n, q = Levels.make(n).name); return q; }
    // the letters of the name, each as the strokes of a broad brush: x and y from 0 to 1, down
    private static final float[][][] NAME = {{{0, 1, .2f, .5f, .42f, 0}, {.40f, .02f, .62f, .5f, .84f, 1}, {.14f, .68f, .42f, .64f, .70f, .67f}}, {{.08f, 0, .06f, .5f, .08f, .97f}, {.04f, .96f, .3f, .97f, .56f, .93f}}, {{.08f, 0, .06f, .5f, .08f, .97f}, {.04f, .96f, .3f, .97f, .56f, .93f}},
        {{0, 1, .2f, .5f, .42f, 0}, {.40f, .02f, .62f, .5f, .84f, 1}, {.14f, .68f, .42f, .64f, .70f, .67f}}, {{.60f, .10f, .32f, 0, .08f, .20f, .20f, .44f, .52f, .56f, .62f, .80f, .34f, 1, .04f, .88f}}, {{.08f, 0, .06f, .5f, .08f, 1}, {.62f, 0, .64f, .5f, .62f, 1}, {.06f, .52f, .35f, .49f, .64f, .51f}}, {{.40f, 0, .10f, .14f, .04f, .52f, .16f, .90f, .44f, 1, .72f, .84f, .78f, .48f, .66f, .12f, .36f, .01f}},
        {{.08f, 0, .06f, .5f, .08f, 1}, {.06f, .04f, .48f, 0, .62f, .24f, .44f, .48f, .08f, .52f}, {.26f, .50f, .46f, .72f, .68f, 1}}, {{.08f, 0, .06f, .5f, .08f, .97f}, {.04f, .03f, .3f, .04f, .56f, .0f}, {.06f, .5f, .28f, .49f, .48f, .47f}, {.04f, .96f, .3f, .97f, .58f, .94f}}};
    private static final float[] WIDE = {.84f, .56f, .56f, .84f, .64f, .70f, .80f, .68f, .58f};
    private final float[] ink = new float[2 * 40];
    /** The name, painted in broad strokes that never keep still; the sea runs through its feet, and now and then a blow goes through all of it. */
    private void title(float x, float y) {
        int tick = save.quiet ? 0 : (int) (t * 8); float blow = blow(); int hit = blow < .12f ? 2 : blow < .26f ? 1 : 0; float jump = hit > 0 ? 9 * s : 2.4f * s; line(0, 3, x, y - 74 * s, 66 * s, tick, hit, jump); line(3, 9, x, y + 26 * s, 84 * s, tick + 40, hit, jump);
    }
    /** Seconds since the last blow on the first page: the first one comes soon, the others now and then. */
    private float blow() { return save.quiet || pageT < 1.8f ? 9 : (pageT - 1.8f) % 11; }
    private void line(int from, int to, float x, float y, float high, int tick, int hit, float jump) {
        float gap = .20f, k = high, wide = -gap; for (int i = from; i < to; i++) wide += WIDE[i] + gap; k = Math.min(high, w * .84f / wide); float left = x - wide * k / 2; Lines l = pt.top;
        for (int p = 0; p < 4; p++) { float at = left; float dx = p == 0 ? jump + V.hash(tick) * jump * .6f : p == 1 ? -jump - V.hash(tick + 3) * jump * .6f : 0, dy = p == 0 ? jump * .5f : p == 1 ? -jump * .5f : 0; int c = hit == 1 ? p == 3 ? INK : p == 2 ? BONE : FIRE : hit == 2 ? p == 3 ? BONE : INK : p == 0 ? FIRE : p == 1 ? TEAL : p == 2 ? INK : BONE;
            for (int i = from; i < to; i++) { float[][] q = NAME[i]; for (int j = 0; j < q.length; j++) { int m = trace(q[j], at + dx, y + dy, k, high, tick / 2 + i * 7 + j); l.press = 3; l.ink(c, 1).seed(i * 31 + j * 7 + p + (p == 3 ? tick / 3 : tick)); l.line(ink, null, m, k * (p == 3 ? .205f : p == 2 ? .30f : .23f), 0, true);
                    if (p == 3 && hit == 0) { int n = 0; for (int b = 0; b < m; b++) if (ink[b * 2 + 1] > sea(ink[b * 2], y, high)) { ink[n * 2] = ink[b * 2]; ink[n * 2 + 1] = ink[b * 2 + 1]; n++; } else if (n > 0) { if (n > 2) dip(n, k, i * 13 + j, tick); n = 0; } if (n > 2) dip(n, k, i * 13 + j, tick); } } at += (WIDE[i] + gap) * k; } }
        l.press = 0; if (hit == 0) for (int f = 0; f < 2; f++) { int m = 38; for (int b = 0; b < m; b++) { float px = left - 14 * s + (wide * k + 28 * s) * b / (m - 1); ink[b * 2] = px; ink[b * 2 + 1] = sea(px, y, high) + f * 6 * s; } l.ink(f == 0 ? 0xffffff : 0x8ff0dc, 1).seed(tick + f); l.line(ink, null, m, (f == 0 ? 5 : 3) * s, 1.6f * s, false); }
    }
    private void dip(int n, float k, int seed, int tick) { pt.top.ink(seed % 2 == 0 ? 0x35e0d2 : 0x1c9aa0, 1).seed(seed + tick / 3); pt.top.line(ink, null, n, k * .215f, 0, true); }
    private float sea(float x, float y, float high) { return y + high * .70f + (save.quiet ? 0 : 1) * high * (.05f * V.sin(x / w * 13 + t * 2.1f) + .03f * V.sin(x / w * 29 - t * 3)); }
    /** A stroke of a letter as a smooth line of many points. */
    private int trace(float[] q, float x, float y, float k, float high, int seed) { int n = q.length / 2, m = Math.min(39, (n - 1) * 5 + 1); for (int i = 0; i < m; i++) { float u = i / (float) (m - 1) * (n - 1); int a = Math.min(n - 2, (int) u); float f = u - a; for (int c = 0; c < 2; c++) { float p0 = q[Math.max(0, a - 1) * 2 + c], p1 = q[a * 2 + c], p2 = q[a * 2 + 2 + c], p3 = q[Math.min(n - 1, a + 2) * 2 + c], v = .5f * (2 * p1 + (p2 - p0) * f + (2 * p0 - 5 * p1 + 4 * p2 - p3) * f * f + (3 * p1 - p0 - 3 * p2 + p3) * f * f * f); ink[i * 2 + c] = c == 0 ? x + v * k : y + v * high; } } return m; }

    private void way() {
        int land = wayLand, n0 = Levels.first(land), c = Levels.COUNT[land]; boolean open = save.open >= n0; big(Story.LAND[land], w * .5f, cutTop + 92 * s, 50, BONE); letters("Part " + (land + 1) + " of 7", w * .5f, cutTop + 124 * s, 24, .5f, GOLD); if (land > 0) button("<", 40 * s, cutTop + 112 * s, 60 * s, 60 * s, LEFT, 3); if (land < 6) button(">", w - 40 * s, cutTop + 112 * s, 60 * s, 60 * s, RIGHT, 3);
        float y0 = h * .885f - cutBottom, y1 = cutTop + 200 * s; float[] pts = new float[(c * 8 + 1) * 2]; int m = 0; for (int i = 0; i < c; i++) for (int j = 0; j < 8 && (i < c - 1 || j == 0); j++) { float u = i + j / 8f; pts[m * 2] = knotX(u); pts[m * 2 + 1] = y0 + (y1 - y0) * u / (c - 1); m++; } pt.top.ink(INK, .9f).seed(2); pt.top.line(pts, null, m, 13 * s, 1, true); pt.top.ink(0xe8cc90, 1).seed(3); pt.top.line(pts, null, m, 7 * s, 1.5f * s, true);
        for (int i = 0; i < c; i++) { int n = n0 + i; float x = knotX(i), y = y0 + (y1 - y0) * i / (c - 1); boolean can = n <= save.open, done = (save.marks[n] & 1) != 0, now = n == save.open; boolean right = x < w * .5f; float r = now ? 25 * s : 19 * s; pt.top.ink(INK, 1).seed(i); pt.top.ring(x, y, r * .62f, r * .62f, 0, 2.2f, r * 1.35f, 2 * s); pt.top.ink(now ? ACID : done ? GOLD : 0x6a6880, 1).seed(i + 9); pt.top.ring(x, y, r * .48f, r * .48f, 1, 2.2f, r * 1.05f, 2 * s); if (now) { pt.top.ink(ACID, 1).seed((int) (t * 8)); pt.top.ring(x, y, r * 1.45f, r * 1.45f, 0, 2.1f, 4 * s, 2 * s); } pt.topWrite("" + (i + 1), x, y + 9 * s, 27 * s, .5f, can ? INK : 0x2a2840);
            float tx = right ? x + 42 * s : x - 42 * s; String q = can ? nameOf(n) : "?"; float ww = pt.type.width(q, 26 * s); pt.top.ink(INK, .72f).field(right ? tx - 8 * s : tx - ww - 8 * s, y - 19 * s, ww + 16 * s, 36 * s, i + 3); pt.topWrite(q, tx, y + 9 * s, 26 * s, right ? 0 : 1, now ? ACID : can ? BONE : 0x9a98b0); if ((save.marks[n] & 2) != 0) scrap(right ? tx + ww + 22 * s : tx - ww - 22 * s, y, 8 * s); if (save.lost[n] > 0) letters(save.lost[n] + " lost", right ? tx : tx - ww, y + 36 * s, 21, 0, 0xff9a88); if (can) hits.add(new float[]{Math.min(x - 34 * s, right ? x : tx - ww - 10 * s), y - 27 * s, Math.max(x + 34 * s, right ? tx + ww + 10 * s : x), y + 27 * s, STRETCH + n}); }
        lantern(26 * s, h - cutBottom - 30 * s); if (open) letters(save.people(Math.min(land, Levels.land(Math.min(save.open, Levels.ALL - 1)))) + " people with you", 46 * s, h - cutBottom - 20 * s, 24, 0, BONE);
    }
    private float knotX(float u) { return w * (.5f + .27f * V.cos(u * (float) Math.PI) * -1); }

    private void folk() {
        float y = cutTop + 96 * s; big("With you", w * .5f, y, 48, BONE); y += 34 * s; int land = Levels.land(Math.min(save.open, Levels.ALL - 1)); lantern(w * .12f, y + 12 * s); letters(save.people(land) + " people. " + (save.gone() == 0 ? "Nobody lost." : save.gone() + " lost to the water."), w * .18f, y + 21 * s, 25, 0, BONE); y += 32 * s; scrap(w * .12f, y + 14 * s, 10 * s); letters(save.finds() + " of 41 pieces", w * .18f, y + 23 * s, 25, 0, BONE); button("The painting", w * .76f, y + 20 * s, 160 * s, 42 * s, PICTUREB, 2); y += 64 * s; int k = 0;
        for (int f = 1; f < 8; f++) if (save.friend[f] != 0) { k++; y = item(Story.NAME[f], save.friend[f] == 1 ? Story.GIFT[f] : "Lost to the water.", y, save.friend[f] == 1 ? TEAL : 0xff9a88); } for (int g = 1; g < 6; g++) if (save.great[g] != 0) { k++; y = item(Story.BEAST[g], save.great[g] == 1 ? Story.TORN[g] : Story.FREED[g], y, save.great[g] == 1 ? FIRE : ACID); } if (k == 0) lines("Whom you help on the way comes along and helps you.", w * .5f, y + 40 * s, 28, BONE, w * .8f);
    }
    private float item(String a, String b, float y, int c) { pt.topWrite(a, w * .07f, y, 26 * s, 0, c); y += 25 * s; for (String q : pt.type.fold(b, 22 * s, w * .86f)) { pt.topWrite(q, w * .07f, y, 22 * s, 0, BONE); y += 24 * s; } return y + 12 * s; }
    private void lessons() { float y = cutTop + 92 * s; big("Lessons", w * .5f, y, 48, BONE); letters("Watch first, then try it yourself.", w * .5f, y + 34 * s, 24, .5f, GOLD); y += 92 * s; float d = Math.min(74 * s, (h - y - cutBottom - 60 * s) / 8.6f); for (int i = 0; i < 8; i++) { button(Levels.LESSON[i], w * .5f, y + i * d, 330 * s, d * .82f, LESSON + i, (save.taught >> i & 1) != 0 ? 4 : 2); } button("How it began", w * .5f, y + 8 * d + 6 * s, 220 * s, d * .75f, FIRST, 3); }
    private void settings() { big("Settings", w * .5f, h * .18f, 50, BONE); toggles(h * .32f); lines("Calmer pictures: no flashes, no shaking.", w * .5f, h * .71f, 24, GOLD, w * .8f); lines("Movement: mocap.cs.cmu.edu, created with funding from NSF EIA-0196217. People: MakeHuman. Letters: Caveat Brush. Instruments: tonejs-instruments, CC BY 3.0. The voices are made by a computer: Kokoro.", w * .5f, h * .80f, 18, 0xb8b0c8, w * .84f); }
    private void toggles(float y) { boolean in = page == PLAY; float d = in ? 0 : 68 * s; if (in) { button("Sound", w * .14f, y, 112 * s, 52 * s, SOUND, save.sound ? 4 : 5); button("Music", w * .38f, y, 112 * s, 52 * s, MUSIC, save.music ? 4 : 5); button("Voices", w * .62f, y, 112 * s, 52 * s, VOICES, save.voices ? 4 : 5); button("Coach", w * .86f, y, 112 * s, 52 * s, COACH, save.coach ? 4 : 5); return; } button(save.sound ? "Sound is on" : "Sound is off", w * .5f, y, 290 * s, 60 * s, SOUND, save.sound ? 4 : 5); button(save.music ? "Music is on" : "Music is off", w * .5f, y + d, 290 * s, 60 * s, MUSIC, save.music ? 4 : 5); button(save.voices ? "Voices are on" : "Voices are off", w * .5f, y + d * 2, 290 * s, 60 * s, VOICES, save.voices ? 4 : 5); button(save.coach ? "Coach helps" : "Coach is quiet", w * .5f, y + d * 3, 290 * s, 60 * s, COACH, save.coach ? 4 : 5); button(save.quiet ? "Calmer pictures" : "Full pictures", w * .5f, y + d * 4, 290 * s, 60 * s, QUIET, save.quiet ? 4 : 5); }
    private void ended() {
        shade(.6f); int e = save.ending(); big("The end", w * .5f, h * .2f, 64, BONE); letters("This was ending " + (e + 1) + " of 4.", w * .5f, h * .26f, 28, .5f, GOLD); lines(save.freed() + " of 5 great ones set free. " + (save.gone() == 0 ? "Nobody lost. " : save.gone() + " people lost. ") + save.finds() + " of 41 pieces of the painting.", w * .5f, h * .34f, 27, BONE, w * .8f); lines(e == 3 ? "It trusted you. You set the chained ones free, and told the truth when it was hard." : e == 0 ? "You pulled the chain tight. What if you had opened the lock?" : "The sea trusts whoever frees the great ones, and whoever tells the truth. You can go back and choose again.", w * .5f, h * .46f, 27, TEAL, w * .8f); button("The way", w * .5f, h * .68f, 260 * s, 74 * s, WAYB, 1);
    }

    // ---- small drawn things ------------------------------------------------------------------------------------------------------------------------
    private void shade(float a) { pt.over.ink(INK, a).seed(1); pt.over.straight(w * .5f, -h * 1.5f, w * .5f, h * 2.5f, w * 3f, 0); }
    /** Letters over the busy picture, on a dark stroke. */
    private void tag(String q, float x, float y, float px, int rgb) { float half = q.length() * px * s * .24f; pt.top.ink(INK, .72f).seed(q.length()); pt.top.straight(x - half - 10 * s, y - px * .32f * s, x + half + 10 * s, y - px * .32f * s, px * 1.35f * s, 3 * s); letters(q, x, y, px, .5f, rgb); }
    private void letters(String q, float x, float y, float px, float where, int rgb) { pt.topWrite(q, x + 1.5f * s, y + 1.5f * s, px * s, where, INK); pt.topWrite(q, x, y, px * s, where, rgb); }
    private void big(String q, float x, float y, float px, int rgb) { float z = px * s; float ww = pt.type.width(q, z); if (ww > w * .92f) z *= w * .92f / ww; pt.topWrite(q, x + 2.5f * s, y + 2.5f * s, z, .5f, INK); pt.topWrite(q, x, y, z, .5f, rgb); }
    private void lines(String q, float x, float y, float px, int rgb, float wide) { for (String r : pt.type.fold(q, px * s, wide)) { letters(r, x, y, px, .5f, rgb); y += px * 1.18f * s; } }
    /** kind: 0 nothing drawn, 1 the main one, 2 others, 3 small, 4 switched on or done, 5 switched off. */
    private void button(String q, float x, float y, float ww, float hh, int id, int kind) {
        hits.add(new float[]{x - ww / 2 - 6 * s, y - hh / 2 - 6 * s, x + ww / 2 + 6 * s, y + hh / 2 + 6 * s, id}); if (kind == 0) return; boolean on = pressed == id; float g = on ? .95f : 1; int bg = kind == 1 ? ACID : kind == 4 ? 0x1c8a84 : kind == 5 ? 0x4a4860 : kind == 3 ? 0x2a2c50 : 0xf0dcb0, fg = kind == 1 || kind == 2 ? INK : kind == 5 ? 0xb8b6cc : BONE; float a = ww * g, b = hh * g * .84f; pt.top.ink(INK, .9f).field(x - a / 2 + 3 * s, y - b / 2 + 5 * s, a, b, id + 3); pt.top.ink(bg, 1).field(x - a / 2, y - b / 2, a, b, id); if (kind == 1) { pt.top.ink(FIRE, 1).seed(id + (int) (t * 5)); pt.top.straight(x - a * .42f, y + b * .43f, x + a * .42f, y + b * .40f, 5 * s, 2 * s); }
        float px = Math.min(b * .66f, 44 * s), l = pt.type.width(q, px); if (l > a * .88f) px *= a * .88f / l; pt.topWrite(q, x, y + px * .3f, px, .5f, fg);
    }
    private void heart(float x, float y, boolean full, boolean beat) { float r = 9 * s * (beat ? 1 + .15f * V.sin(t * 9) : 1); Lines l = pt.top; l.ink(INK, .9f).seed(8); l.ring(x - r * .5f, y - r * .4f, r * .3f, r * .3f, 0, 2.2f, r * 1.1f, 0); l.ring(x + r * .5f, y - r * .4f, r * .3f, r * .3f, 0, 2.2f, r * 1.1f, 0); l.ink(INK, .9f).seed(3); l.dab(x - r * .3f, y, .95f, r * 2.5f, r * 1.5f); l.dab(x + r * .3f, y, 2.19f, r * 2.5f, r * 1.5f); if (full) { l.ink(FIRE, 1).seed(8); l.ring(x - r * .5f, y - r * .4f, r * .22f, r * .22f, 0, 2.2f, r * .8f, 0); l.ring(x + r * .5f, y - r * .4f, r * .22f, r * .22f, 0, 2.2f, r * .8f, 0); l.seed(3); l.dab(x - r * .32f, y, .95f, r * 2, r); l.dab(x + r * .32f, y, 2.19f, r * 2, r); } else { l.ink(0x6a5868, 1).seed(4); l.dab(x - r * .3f, y, .95f, r * 1.3f, r * .4f); } }
    private void lantern(float x, float y) { Lines l = pt.top; l.ink(INK, 1).seed(2); l.dab(x, y, 1.57f, 30 * s, 22 * s); l.ink(GOLD, 1).seed(3); l.dab(x, y + 1 * s, 1.57f, 20 * s, 15 * s); l.ink(0xfff6c0, 1).seed(4); l.dab(x, y + 2 * s, 1.57f, 10 * s, 6 * s); l.ink(BONE, 1).seed(5); l.ring(x, y - 13 * s, 6 * s, 6 * s, 3.1f, .5f, 3 * s, 0); }
    /** A torn piece of painted canvas. */
    private void scrap(float x, float y, float r) { Lines l = pt.top; l.ink(INK, 1).seed(2).field(x - r * 1.35f, y - r * 1.1f, r * 2.7f, r * 2.2f, 5); l.ink(BONE, 1).seed(3).field(x - r * 1.1f, y - r * .85f, r * 2.2f, r * 1.7f, 7); l.ink(TEAL, 1).seed(4).dab(x - r * .2f, y + r * .3f, -.1f, r * 1.5f, r * .55f); l.ink(FIRE, 1).seed(5).dab(x + r * .3f, y - r * .35f, .3f, r * .9f, r * .45f); }
}
