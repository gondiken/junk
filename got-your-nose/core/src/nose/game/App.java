package nose.game;

import nose.audio.Sound;
import nose.gfx.*;
import nose.sim.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The whole game: its pages, what the finger does on them, and what is remembered. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int HOME = 0, ROAD = 1, PLAY = 2, RESULT = 3, FACE = 4, LESSONS = 5, SETTINGS = 6, CREDITS = 7, END = 8;
    public final Sound sound = new Sound(); private final Platform phone; private Stage st; private Print p; public Show show; public final Coach coach = new Coach(); public int page = HOME; private boolean ready;

    // what is remembered
    public int stop, bowl = 1, bowlBest, tries; public final int[] cherries = new int[Rivals.COUNT]; public final boolean[] own = new boolean[Part.KINDS.length]; public final int[] wears = {Part.LEAVES, Part.OLIVE, Part.OLIVE, Part.PEAR, Part.APPLE, Part.APPLE, Part.CORN}; public String head = "lemon"; public final boolean[] learnt = new boolean[Coach.COUNT]; private boolean soundOn = true, musicOn = true, ticks = true, coachOn = true;

    public App(Platform phone) { this.phone = phone; for (int k : wears) own[k] = true; read(phone.load()); }
    private void read(String t) {
        if (t == null) return; Map<String, String> m = new HashMap<String, String>(); for (String l : t.split("\n")) { int i = l.indexOf('='); if (i > 0) m.put(l.substring(0, i), l.substring(i + 1)); }
        try {
            stop = V0(m, "stop"); bowl = Math.max(1, V0(m, "bowl")); bowlBest = V0(m, "best"); tries = V0(m, "tries"); int f = V0(m, "flags"); soundOn = (f & 1) == 0; musicOn = (f & 2) == 0; ticks = (f & 4) == 0; coachOn = (f & 8) == 0; int[] a = list(m.get("cherries")); for (int i = 0; i < a.length && i < cherries.length; i++) cherries[i] = a[i];
            for (int k : list(m.get("own"))) if (k >= 0 && k < own.length) own[k] = true; a = list(m.get("wears")); if (a.length == 7) for (int i = 0; i < 7; i++) if (a[i] >= 0 && a[i] < own.length && own[a[i]] && Part.KINDS[a[i]].group == Part.group(i)) wears[i] = a[i]; for (int k : list(m.get("learnt"))) if (k >= 0 && k < learnt.length) learnt[k] = true; if (m.get("head") != null) for (String n : heads()) if (n.equals(m.get("head"))) head = n;
        } catch (RuntimeException e) { /* what can't be read keeps its start value */ }
    }
    private static int V0(Map<String, String> m, String k) { String s = m.get(k); return s == null ? 0 : Integer.parseInt(s.trim()); }
    private static int[] list(String s) { if (s == null || s.trim().isEmpty()) return new int[0]; String[] q = s.trim().split(","); int[] o = new int[q.length]; for (int i = 0; i < o.length; i++) o[i] = Integer.parseInt(q[i].trim()); return o; }
    private void save() {
        StringBuilder b = new StringBuilder("v=1\nstop=" + stop + "\nbowl=" + bowl + "\nbest=" + bowlBest + "\ntries=" + tries + "\nflags=" + ((soundOn ? 0 : 1) | (musicOn ? 0 : 2) | (ticks ? 0 : 4) | (coachOn ? 0 : 8)) + "\nhead=" + head + "\ncherries="); for (int c : cherries) b.append(c).append(','); b.append("\nown="); for (int i = 0; i < own.length; i++) if (own[i]) b.append(i).append(','); b.append("\nwears="); for (int c : wears) b.append(c).append(','); b.append("\nlearnt="); for (int i = 0; i < learnt.length; i++) if (learnt[i]) b.append(i).append(','); phone.save(b.append('\n').toString());
    }
    /** Heads one may wear: the lemon, and everybody beaten twice. */
    public List<String> heads() { List<String> o = new ArrayList<String>(); o.add("lemon"); for (int i = 0; i < stop && i < Rivals.COUNT; i++) if (Rivals.again(i)) { String h = Rivals.road(i).head; if (!o.contains(h)) o.add(h); } return o; }

    // ---- the frame around it -------------------------------------------------------------------------------------------------------
    private float w = 1080, h = 2160, top, foot; private double now;
    public void created(Gl g) { if (st == null) { st = new Stage(phone); p = new Print(phone); show = new Show(st, sound, phone); coach.on(st); } st.created(g); p.created(g); st.size((int) w, (int) h); p.size((int) w, (int) h); if (!ready) { ready = true; new Thread("sounds") { public void run() { sound.load(phone); } }.start(); sound.on(soundOn, musicOn); go(HOME); } }
    public void resized(int a, int b) { w = a; h = b; if (st != null) { st.size(a, b); p.size(a, b); } }
    public void density(float d) { }
    public void insets(float t, float b) { top = t; foot = b; }
    public void foreground() { sound.quiet(false); }
    public void background() { sound.quiet(true); if (page == PLAY && show != null && show.duel != null && show.duel.over < 0) paused = true; }
    public void clock(double n) { now = n; }

    private static final class Touch { int kind, id; float x, y; double t; }
    private final List<Touch> queue = new ArrayList<Touch>();
    public void touch(int kind, int id, float x, float y, double t) { Touch q = new Touch(); q.kind = kind; q.id = id; q.x = x; q.y = y; q.t = t; synchronized (queue) { queue.add(q); } }
    public void back() { Touch q = new Touch(); q.kind = 9; synchronized (queue) { queue.add(q); } }

    private float clock, since; private boolean paused;
    private float T() { return p.tall(); }
    private float topU() { return Math.max(34, top / w * 1000 + 14); }
    private float footU() { return Math.max(30, foot / w * 1000 + 20); }

    // ---- stickers that can be pressed ---------------------------------------------------------------------------------------------
    private static final class Spot { String id; float x, y, w, h; }
    private final List<Spot> spots = new ArrayList<Spot>(); private String held; private float heldFor; private final Map<String, Float> wob = new HashMap<String, Float>();
    private void hot(String id, float x, float y, float bw, float bh) { Spot s = new Spot(); s.id = id; s.x = x; s.y = y; s.w = bw; s.h = bh; spots.add(s); }
    private String find(float x, float y) { x = x / w * 1000; y = y / w * 1000; for (int i = spots.size() - 1; i >= 0; i--) { Spot s = spots.get(i); if (Math.abs(x - s.x) < s.w / 2 + 14 && Math.abs(y - s.y) < s.h / 2 + 14) return s.id; } return null; }
    private float press(String id) { Float f = wob.get(id); return f == null ? 0 : f; }
    /** An oval label like the ones stuck on fruit; one corner lifts while it is pressed. */
    private void sticker(String id, String t, float x, float y, float bw, float bh, float size, int c, float tilt) {
        hot(id, x, y, bw, bh); float k = press(id), s = 1 - .06f * k; p.shade(x + 6 * k, y + 12 + 6 * k, bw * .84f, bh * .72f, bh * .36f, .34f); p.oval(x, y - 3 * k, bw * s, bh * s, c, 1, 0xfffaf0, bh * .055f, .9f, tilt + .03f * k); p.oval(x, y - 3 * k, bw * s * .88f, bh * s * .80f, 0, 0, 0xfffaf0, 3, 0, tilt + .03f * k);
        String[] l = t.split("\\|"); float y0 = y - 3 * k + size * .36f - (l.length - 1) * size * .5f; for (int i = 0; i < l.length; i++) p.text(Print.BIG, l[i], x, y0 + i * size * 1.0f, size * s, .5f, 0xfffaf0, 1, 0x4a0a14, .085f, .5f, tilt);
    }
    private void round(String id, float x, float y, float d, int c, int sign) {
        hot(id, x, y, d, d); float k = press(id), s = d * (1 - .07f * k); p.shade(x, y + 8, d * .7f, d * .7f, d * .35f, .30f); p.oval(x, y, s, s, c, 1, 0xfffaf0, 6, .9f, 0); int i = 0xfffaf0; float u = s / 100;
        if (sign == 0) { p.box(x - 13 * u, y, 13 * u, 42 * u, 5, i, 1, 0, 0, 0, 0); p.box(x + 13 * u, y, 13 * u, 42 * u, 5, i, 1, 0, 0, 0, 0); }
        else if (sign == 1 || sign == 2) { float q = sign == 1 ? -1 : 1; p.box(x - q * 0 + 2 * q, y - 13 * u, 38 * u, 13 * u, 6, i, 1, 0, 0, 0, q * .785f); p.box(x + 2 * q, y + 13 * u, 38 * u, 13 * u, 6, i, 1, 0, 0, 0, -q * .785f); }
        else { p.oval(x, y, 24 * u, 24 * u, 0, 0, i, 7 * u, 0, 0); for (int j = 0; j < 8; j++) { float a = j * .7854f; p.box(x + 25 * u * V.cos(a), y + 25 * u * V.sin(a), 15 * u, 11 * u, 3, i, 1, 0, 0, 0, a); } p.ring(x, y, 19 * u, 8 * u, i, 1, 1); }
    }
    private void title(String t, float y, float size) { while (p.width(Print.BIG, t, size) > 800) size -= 4; p.text(Print.BIG, t, 500, y + 5, size, .5f, 0x3a0612, .5f, 0x3a0612, .10f, 0, 0); p.text(Print.BIG, t, 500, y, size, .5f, 0xfffaf0, 1, 0x4a0a14, .09f, .4f, 0); }
    private void panel(float y0, float y1, float a) { p.box(500, (y0 + y1) / 2, 940, y1 - y0, 60, 0x2a0410, a, 0, 0, 0, 0); }

    // ---- going from page to page -----------------------------------------------------------------------------------------------------
    private Face mine, theirs; private int sel; private Rival chosen; private int lessonBack; private int queueAt; private int[] lessonsNow = {}; private boolean endless; private int number; private String told = ""; private final List<Integer> fresh = new ArrayList<Integer>(); private int marks; private boolean first;
    private void dress(Face f, int[] w) { for (int i = 0; i < 7; i++) { f.worn[i] = w[i] < 0 ? null : Part.KINDS[w[i]].shape; f.loose[i] = 0; } }
    private void me() { mine = new Face(st, head); mine.head.neck = null; dress(mine, wears); st.ready("head-" + head); }
    private int place(int s) { return Rivals.place(Math.min(s, Rivals.COUNT - 1)); }

    public void go(int to) {
        page = to; since = 0; held = null; st.shakeX = st.shakeY = 0; st.zoom = 1; st.panY = 0; coach.talk = 0; coach.end(); paused = false; fresh2 = -1;
        switch (to) {
            case HOME: { me(); Rival r = Rivals.road(Math.min(stop, Rivals.COUNT - 1)); Show.paint(st, r); st.pattern = 1; sound.scene(0, 1); if (stop == 0 && tries == 0) coach.say("Psst. Somebody wants your nose. Press PLAY!", 9); break; }
            case ROAD: pick(sel); sound.scene(0, 1); break;
            case FACE: me(); tab = 0; look = wears[0]; Show.paint(st, Rivals.road(Math.min(stop, Rivals.COUNT - 1))); st.pattern = 0; sound.scene(0, .7f); break;
            case LESSONS: me(); Show.paint(st, Rivals.road(4)); st.pattern = 0; sound.scene(0, .7f); break;
            case SETTINGS: case CREDITS: me(); st.pattern = 0; sound.scene(0, .7f); break; default:
        }
    }
    private void pick(int s) { sel = Math.max(0, Math.min(Math.min(stop + 1, Rivals.COUNT - 1), s)); chosen = Rivals.road(sel); if (chosen.trick == Duel.MIRROR) { chosen.head = head; chosen.wears = wears.clone(); } theirs = new Face(st, chosen.head); dress(theirs, chosen.wears); st.ready("head-" + chosen.head); Show.paint(st, chosen); st.mid[3] = 1 + place(sel); slide = 1; }
    private float slide;

    /** Starts a duel; what must be learnt first comes first. */
    private void fight(boolean bowlRow, int n) {
        endless = bowlRow; number = n; List<Integer> l = new ArrayList<Integer>(); if (!bowlRow && coachOn) for (int s = 0; s <= n && s < Coach.BEFORE.length; s++) for (int k : Coach.BEFORE[s]) if (!learnt[k]) l.add(k); lessonsNow = new int[l.size()]; for (int i = 0; i < lessonsNow.length; i++) lessonsNow[i] = l.get(i); lessonBack = PLAY; queueAt = 0; tries++; save(); next();
    }
    private void next() {
        page = PLAY; since = 0; paused = false; st.zoom = 1; st.panY = 0; swipe = -1; spots.clear();
        if (queueAt < lessonsNow.length) { int k = lessonsNow[queueAt++]; Rival r = Coach.pupilOf(k); show.place = 1; show.begin(r, "lemon", new int[]{Part.LEAVES, Part.OLIVE, Part.OLIVE, Part.PEAR, Part.APPLE, Part.APPLE, Part.CORN}); show.lesson = true; coach.begin(k, show); show.also = new Duel.Ear() { public void on(int what, int side, int i, float x, float y, float z) { coach.heard(what, side, i); } }; sound.scene(1, .55f); return; }
        coach.end(); if (lessonBack == LESSONS) { go(LESSONS); return; }
        Rival r = endless ? Rivals.bowl(number) : Rivals.road(number); show.place = endless ? number % 4 + 1 : 1 + place(number); show.begin(r, head, wears.clone()); show.lesson = false; show.also = null; sound.scene(endless ? 5 : 1 + place(number), 1); coach.talk = 0; full = 0; if (coachOn) { if (!endless && number == 0) coach.say("Now he's awake. Knock off everything on his face before yours is bare!", 5); else if (endless && number == 1) coach.say("This row never ends. Every face is new, and each is meaner than the last.", 4.5f); else if (!endless || r.twist > 0) coach.say(r.twist > 0 ? Rivals.TWIST[r.twist] : Coach.ABOUT[Rivals.kind(number)], 3.8f); }
    }
    private float full;

    private void ended() {
        Duel d = show.duel; boolean won = d.over == 0; fresh.clear(); marks = 0; first = false;
        if (won) { for (int i = 0; i < 7; i++) { Part q = d.you.worn[i]; if (q != null && q.stolen && !own[q.kind.id]) { own[q.kind.id] = true; if (!fresh.contains(q.kind.id)) fresh.add(q.kind.id); } } if (d.trophy >= 0 && !own[d.trophy]) { own[d.trophy] = true; if (!fresh.contains(d.trophy)) fresh.add(d.trophy); } for (int k : fresh) for (int i = 0; i < 7; i++) if (Part.group(i) == Part.KINDS[k].group) wears[i] = k; int left = d.you.count(); marks = left >= 7 ? 3 : left >= 4 ? 2 : 1; if (endless) { bowlBest = Math.max(bowlBest, number); bowl = number + 1; } else { first = number == stop; cherries[number] = Math.max(cherries[number], marks); if (number == stop) stop++; } }
        told = coach.advice(d); save(); page = RESULT; since = 0; st.shakeX = st.shakeY = 0; sound.scene(0, .8f); if (won) sound.play("ding", .5f, 0, 1.2f, .3f);
        mine = new Face(st, d.you.head.name); mine.head.neck = null; theirs = new Face(st, d.foe.head.name); for (int i = 0; i < 7; i++) { mine.worn[i] = d.you.worn[i] == null ? null : d.you.worn[i].kind.shape; theirs.worn[i] = d.foe.worn[i] == null ? null : d.foe.worn[i].kind.shape; } if (won) for (int k : fresh) for (int i = 0; i < 7; i++) if (Part.group(i) == Part.KINDS[k].group) mine.worn[i] = Part.KINDS[k].shape; fresh2 = fresh.isEmpty() ? -1 : 0; last = won && !endless && first && stop >= Rivals.COUNT; if (last) sound.scene(1, 1);
    }
    private boolean last;

    private void act(String id) {
        sound.play(id.equals("play") || id.equals("fight") ? "sticker" : "tap", .6f, 0, 1, 0); if (ticks) phone.tick(.3f);
        if (id.equals("play")) { if (stop == 0) fight(false, 0); else { sel = Math.min(stop, Rivals.COUNT - 1); go(ROAD); } }
        else if (id.equals("face")) { from = page == ROAD ? ROAD : page == RESULT ? ROAD : HOME; go(FACE); } else if (id.equals("lessons")) go(LESSONS); else if (id.equals("settings")) go(SETTINGS); else if (id.equals("credits")) go(CREDITS); else if (id.equals("home")) go(HOME); else if (id.equals("toroad")) go(ROAD);
        else if (id.equals("bowl")) { if (stop >= 4) fight(true, bowl); else coach.say("The bowl is endless. Beat the first four on the road, then you may.", 3.5f); }
        else if (id.equals("fight")) { if (sel <= stop) fight(false, sel); } else if (id.equals("left")) { pick(sel - 1); sound.play("peel", .4f, 0, 1, 0); } else if (id.equals("right")) { pick(sel + 1); sound.play("peel", .4f, 0, 1.1f, 0); }
        else if (id.startsWith("dot")) pick(Integer.parseInt(id.substring(3))); else if (id.equals("again")) fight(endless, number); else if (id.equals("next")) { if (last) { last = false; me(); page = END; since = 0; Show.paint(st, Rivals.road(0)); st.pattern = 1; sound.play("cheer", .7f, 0, 1, 0); phone.tick(1); } else if (endless) fight(true, bowl); else { sel = Math.min(number + 1, Rivals.COUNT - 1); go(ROAD); } }
        else if (id.equals("resume")) paused = false; else if (id.equals("pause")) paused = true; else if (id.equals("quit")) { if (lessonBack == LESSONS && coach.lesson >= 0) go(LESSONS); else if (endless) go(HOME); else { sel = number; go(stop == 0 ? HOME : ROAD); } }
        else if (id.equals("restart")) { if (coach.lesson >= 0) { queueAt--; next(); } else { lessonsNow = new int[0]; queueAt = 0; lessonBack = PLAY; tries++; next(); } } else if (id.equals("skip")) { learnt[coach.lesson] = true; save(); next(); }
        else if (id.startsWith("tab")) { tab = Integer.parseInt(id.substring(3)); look = tab < 5 ? wears[SLOT[tab]] : -1; if (tab < 5) hop(SLOT[tab]); } else if (id.startsWith("kind")) { int k = Integer.parseInt(id.substring(4)); look = k; if (own[k]) { int g = Part.KINDS[k].group; for (int s = 0; s < 7; s++) if (Part.group(s) == g) { wears[s] = k; hop(s); } dress(mine, wears); sound.play("wear", .5f, 0, 1, 0); save(); } else sound.play("clack", .4f, 0, .8f, 0); }
        else if (id.startsWith("head")) { head = id.substring(4); me(); sound.play("wear", .5f, 0, .8f, 0); save(); } else if (id.startsWith("lesson")) { lessonsNow = new int[]{Integer.parseInt(id.substring(6))}; queueAt = 0; lessonBack = LESSONS; next(); }
        else if (id.equals("s0")) soundOn = !soundOn; else if (id.equals("s1")) musicOn = !musicOn; else if (id.equals("s2")) ticks = !ticks; else if (id.equals("s3")) coachOn = !coachOn; else if (id.equals("poke")) poke();
        if (id.length() == 2 && id.charAt(0) == 's') { sound.on(soundOn, musicOn); save(); }
    }
    private int from = HOME; private static final int[] SLOT = {0, 1, 3, 4, 6};
    private void hop(int s) { mine.push(s, 0, 2, -6, 5); }
    private int pokes; private float ouch;
    private void poke() { int s = pokes++ % 6; mine.push(s, 3, 4, 9, 20); mine.jolt(3); ouch = .7f; sound.play(s % 3 == 0 ? "squeak" : s % 3 == 1 ? "gasp" : "laugh", .5f, 0, 1.4f, 0); }

    // ---- fingers --------------------------------------------------------------------------------------------------------------------------
    private int swipe = -1; private float sx, sy, ex, ey, far, mx, my; private double st0; private boolean aiming, tapped; private float dragX;
    private void take(Touch q) {
        if (q.kind == 9) { goBack(); return; } boolean play = page == PLAY && !paused;
        if (q.kind == DOWN) { String f = find(q.x, q.y); if (f != null && !(f.equals("poke"))) { if (held == null) { held = f; heldId = q.id; } return; } if (play) { swipe = q.id; sx = ex = q.x; sy = ey = q.y; st0 = q.t; far = 0; mx = my = 0; aiming = false; tapped = false; return; } if (held == null) { swipe = q.id; sx = ex = q.x; sy = ey = q.y; held = f; heldId = q.id; } return; }
        if (q.id == swipe && play) {
            if (q.kind == CANCEL) { swipe = -1; aiming = false; return; } ex = q.x; ey = q.y; float dx = ex - sx, dy = ey - sy, l = V.hyp(dx, dy); if (l > far) far = l; if (l > w * .035f && !tapped) aiming = true; float side = l > 1 ? ((q.x - sx) * dy - (q.y - sy) * dx) / l : 0; mx = Math.abs(side) > Math.abs(mx) ? side : mx;
            path.add(new float[]{q.x, q.y}); if (path.size() > 400) path.remove(0);
            if (q.kind == UP) { swipe = -1; boolean a = aiming; aiming = false; if (a) spit((float) Math.max(.02, q.t - st0)); else if (!tapped) show.duel.tap(); path.clear(); } return;
        }
        if (q.kind == MOVE) { if (q.id == swipe && page == ROAD) { ex = q.x; dragX = (ex - sx) / w; } if (held != null && q.id == heldId && !held.equals(find(q.x, q.y))) held = null; return; }
        if (q.id == swipe && page == ROAD && q.kind == UP) { if (Math.abs(q.x - sx) > w * .12f) act(q.x < sx ? "right" : "left"); held = null; dragX = 0; swipe = -1; return; }
        if (q.kind == UP) { String f = held; if (q.id == swipe) swipe = -1; if (f != null && q.id == heldId) { held = null; if (f.equals(find(q.x, q.y))) act(f); } } else if (q.kind == CANCEL) { held = null; swipe = -1; dragX = 0; }
    }
    private int heldId = -1; private final List<float[]> path = new ArrayList<float[]>();
    private float bent() { // how far the way of the finger lies beside the straight line
        float dx = ex - sx, dy = ey - sy, l = V.hyp(dx, dy), b = 0; if (l < 1) return 0; for (float[] q : path) { float s = ((q[0] - sx) * -dy + (q[1] - sy) * dx) / l; if (Math.abs(s) > Math.abs(b)) b = s; } b = -b / w * 4.5f; return Math.abs(b) < .22f ? 0 : V.clamp(b, -1.6f, 1.6f);
    }
    private void spit(float seconds) { if (ey > sy + h * .02f) return; float v = far / h / seconds, fly = V.clamp(.72f - .16f * v, .30f, .66f); float[] t = show.aim(sx, sy, ex, ey, fly * (show.duel.you.has(Part.KIWI) ? .8f : 1)); show.duel.spit(t[0], t[1], fly, bent()); }
    private void goBack() { if (page == HOME) { phone.exit(); return; } if (page == PLAY) { if (paused) act("resume"); else paused = true; return; } if (page == CREDITS) go(SETTINGS); else if (page == FACE) go(from); else go(HOME); sound.play("tap", .5f, 0, .9f, 0); }

    // ---- one picture ------------------------------------------------------------------------------------------------------------------------
    private int tab, look, fresh2 = -1;
    public void frame(float dt, double t) {
        clock += dt; since += dt; List<Touch> q; synchronized (queue) { q = new ArrayList<Touch>(queue); queue.clear(); } for (Touch x : q) take(x); if (swipe >= 0 && page == PLAY && !paused && !aiming && !tapped && now - st0 > .11 && far < w * .02f) { tapped = true; show.duel.tap(); }
        for (Spot s : spots) { float a = press(s.id); a += ((s.id.equals(held) ? 1 : 0) - a) * Math.min(1, dt * 22); wob.put(s.id, a); } spots.clear(); ouch -= dt; st.clock = clock; show.shakes = ticks; show.top = topU();
        st.clear(); st.camera(); switch (page) { case HOME: home(dt); break; case ROAD: road(dt); break; case PLAY: play(dt); break; case RESULT: result(dt); break; case FACE: face(dt); break; case LESSONS: lessons(dt); break; case END: end(dt); break; default: settings(dt); }
        st.draw(-1); p.draw(); if (signs == 0) return;
        // small things lie on top of the panels
        st.clear(); for (int i = 0; i < signs; i++) { float[] c = sign[i], m = M.id(); at(c[0], c[1], -4.6f); M.move(m, g[0], g[1], -4.6f); M.size(m, .955f); M.yaw(m, c[4]); if (c[2] >= 0) Show.part(st, Part.KINDS[(int) c[2]], m, c[3], clock); else if (c[2] == -1) { M.size(m, c[3]); st.add("worm", m).sy = .04f * V.sin(clock * 3); } else { M.size(m, c[3]); st.add("head-" + heads().get((int) (-c[2] - 2)), m); } }
        st.over = true; st.draw(-1); st.over = false; signs = 0;
    }
    private final float[][] sign = new float[40][]; private int signs;
    /** Lays a part (its number), the worm (-1) or a head (-2 and down) on a panel. */
    private static float small(int kind, float size) { int g = Part.KINDS[kind].group; return size * (g == 4 ? .74f : g == 0 ? .80f : 1); }
    private void icon(float x, float y, int what, float size, float yaw) { if (signs < sign.length) sign[signs++] = new float[]{x, y, what, size, yaw}; }
    /** Your own face, looking about, when nothing hurts. */
    private void idle(Face f, float dt, float x, float y, float z, float size) {
        f.x = x; f.y = y + .02f * V.sin(clock * 2.2f); f.z = z; f.size = size; float a = clock * .5f; f.gazeX = .45f * V.sin(a * 1.7f) * V.sin(a * .6f); f.gazeY = .25f * V.sin(a * 1.1f); f.smile = .7f; f.open = ouch > 0 ? .7f : 0; f.pucker = ouch > 0 ? 0 : V.step(.92f, 1, V.sin(a * .9f)); f.lidL = f.lidR = ouch > .3f ? .15f : .92f; f.browL = f.browR = .2f + .2f * V.sin(a); f.slantL = f.slantR = 0; f.yaw = .16f * V.sin(a * .8f); f.pitch = -.03f; f.roll = .04f * V.sin(a * 1.3f); f.bulgeL = f.bulgeR = 0; if (V.hash((int) (clock * .5f)) > .5f && clock % 2 < dt * 1.5f) f.blink = .11f; f.step(dt);
    }
    private final float[] g = new float[3];
    /** The place in the scene under a point of the page. */
    private float[] at(float x, float y, float z) { st.sheet(x * w / 1000, y * w / 1000, z, g); return g; }

    private void home(float dt) {
        float H = T(), y0 = topU() + 150; float[] q = at(500, H * .555f, 0); idle(mine, dt, q[0], q[1], 0, 1.0f); mine.draw(); hot("poke", 500, H * .55f, 620, 620);
        // the name, with a real nose for its o
        logo(y0, 1);
        float y = H - footU() - 330; sticker("play", stop == 0 ? "PLAY" : stop >= Rivals.COUNT ? "THE ROAD" : "PLAY", 500, y, 520, 220, stop >= Rivals.COUNT ? 78 : 118, 0xf02c3c, -.04f); if (stop > 0 && stop < Rivals.COUNT) p.text(Print.PLAIN, "Next: " + Rivals.road(stop).name, 500, y + 148, 46, .5f, 0xfffaf0, 1, 0x3a0612, .10f, 0, 0);
        y = H - footU() - 80; sticker("face", "MY FACE", 190, y, 290, 140, 50, 0x3a9a30, .03f); sticker("bowl", "ENDLESS", 500, y, 290, 140, 50, stop >= 4 ? 0x8a3ab0 : 0x8a7078, -.03f); sticker("lessons", "LESSONS", 810, y, 290, 140, 50, 0xe88a10, .02f); round("settings", 930, topU() + 52, 92, 0x8a3040, 3); if (stop < 4 && coach.talk <= 0 && false) p.text(Print.PLAIN, "", 0, 0, 1, 0, 0);
        coach.step(dt); coach.body(st, dt, clock, -1.78f); st.screen(1.3f, -1.18f, -3.6f, g); coach.words(p, g[1] / w * 1000 - 40);
    }
    private void logo(float y, float a) {
        String[] l = {"GOT YOUR", "N", "SE"}; float s1 = 136, s2 = 262; p.text(Print.BIG, l[0], 500, y + 8, s1, .5f, 0x3a0612, .5f, 0x3a0612, .10f, 0, -.05f); p.text(Print.BIG, l[0], 500, y, s1, .5f, 0xffe14a, 1, 0x6a0a1a, .10f, .7f, -.05f);
        float nw = p.width(Print.BIG, "N", s2), sw = p.width(Print.BIG, "SE", s2), o = 215, all = nw + o + sw, x = 500 - all / 2, y2 = y + 225; p.text(Print.BIG, "N", x, y2 + 10, s2, 0, 0x3a0612, .5f, 0x3a0612, .09f, 0, -.05f); p.text(Print.BIG, "SE", x + nw + o, y2 + 10 - (nw + o) * .05f, s2, 0, 0x3a0612, .5f, 0x3a0612, .09f, 0, -.05f);
        p.text(Print.BIG, "N", x, y2, s2, 0, 0xfffaf0, 1, 0x6a0a1a, .09f, .7f, -.05f); p.text(Print.BIG, "SE", x + nw + o, y2 - (nw + o) * .05f, s2, 0, 0xfffaf0, 1, 0x6a0a1a, .09f, .7f, -.05f);
        float[] q = at(x + nw + o / 2, y2 - s2 * .35f - (nw + o / 2) * .05f, -3); float[] m = M.id(); M.move(m, q[0], q[1], -3); M.roll(m, .08f * V.sin(clock * 3)); M.size(m, 1.02f + .05f * V.sin(clock * 3)); st.add("nose-strawberry", m);
    }

    private void road(float dt) {
        float H = T(); slide += (0 - slide) * Math.min(1, dt * 12); boolean open = sel <= stop, beaten = sel < stop; Face f = theirs; f.x = dragX * 3 + (slide > .02f ? slide * .4f : 0); f.y = .72f; f.z = .2f; f.size = .94f; float a = clock; f.smile = beaten ? -.6f : .5f + .3f * V.sin(a * .7f); f.open = beaten ? .1f : V.step(.7f, 1, V.sin(a * 1.1f)) * (.5f + .3f * V.sin(a * 17)); f.gazeX = .3f * V.sin(a * .8f); f.gazeY = -.25f; f.lidL = f.lidR = beaten ? .5f : .85f; f.slantL = f.slantR = beaten ? -.8f : .25f; f.browL = f.browR = .15f; f.yaw = .12f * V.sin(a * .6f); f.roll = .05f * V.sin(a * .9f); f.pitch = 0; f.step(dt); f.draw(); if (!open) st.dim(.02f);
        title(Rivals.PLACE[place(sel)], topU() + 88, 74); round("home", 74, topU() + 58, 92, 0x8a3040, 1);
        // the strip of everybody in this place, eight in a row
        int b = Rivals.start(place(sel)), all = Rivals.start(place(sel) + 1) - b; for (int i = 0; i < all; i++) { int s = b + i, rows = (all + 7) / 8, n = Math.min(8, all - i / 8 * 8); float x = 500 + (i % 8 - (n - 1) / 2f) * 96, y = topU() + 168 + i / 8 * 84; boolean me = s == sel; if (s <= stop) hot("dot" + s, x, y, 80, 80); p.oval(x, y, me ? 74 : 56, me ? 74 : 56, s < stop ? 0x7ac020 : s == stop ? 0xffc81e : 0x5a2030, s <= stop ? 1 : .7f, 0xfffaf0, me ? 7 : 4, .7f, 0); p.text(Print.BIG, "" + (s + 1), x, y + 13, 36, .5f, s <= stop ? 0x4a0a14 : 0xc09098); }
        float y = H - footU() - 640; panel(y, H - footU() - 215, .58f); 
        if (open) {
            p.text(Print.BIG, chosen.name, 500, y + 92, Math.min(84, 84 * 860 / p.width(Print.BIG, chosen.name, 84)), .5f, 0xffe14a, 1, 0x3a0612, .08f, .5f, 0); if (chosen.twist > 0) p.lines(Print.PLAIN, Rivals.TWIST[chosen.twist], 500, y + 112, 46, 840, .5f, 0xc8f07a, 1); else p.lines(Print.PLAIN, "“" + chosen.joke + "”", 500, y + 112, 46, 840, .5f, 0xfffaf0, 1);
            int k = Rivals.pride(chosen), id = chosen.wears[k]; Part.Kind d = Part.KINDS[id]; icon(140, y + 290, id, small(id, .60f), .5f * V.sin(clock * 1.3f)); p.ring(140, y + 290, 78, 5, 0xfffaf0, .6f, 1); p.text(Print.PLAIN, d.name + (own[id] ? "" : "  · new for you"), 245, y + 282, 48, 0, 0xffe14a); p.lines(Print.PLAIN, d.does, 245, y + 294, 44, 700, 0, 0xfffaf0, 1); if (beaten) cherry(cherries[sel], 500, y - 40, 1);
        } else { p.text(Print.BIG, "Who's next?", 500, y + 120, 84, .5f, 0xffe14a, 1, 0x3a0612, .08f, .5f, 0); p.lines(Print.PLAIN, "Beat " + Rivals.road(stop).name + " to find out.", 500, y + 160, 50, 800, .5f, 0xfffaf0, 1); }
        y = H - footU() - 100; if (sel > 0) round("left", 70, H * .47f, 104, 0x8a3040, 1); if (sel < Math.min(stop + 1, Rivals.COUNT - 1)) round("right", 930, H * .47f, 104, 0x8a3040, 2); if (open) sticker("fight", beaten ? "AGAIN" : "FIGHT", 620, y, 480, 190, 104, 0xf02c3c, -.03f); sticker("face", "MY|FACE", 200, y, 270, 180, 56, 0x3a9a30, .03f);
    }
    /** Up to three cherries: won, with four parts left, with a whole face. */
    private void cherry(int n, float x, float y, float s) { for (int i = 0; i < 3; i++) { float a = x + (i - 1) * 92 * s; boolean on = i < n; p.box(a + 14 * s, y - 34 * s, 7 * s, 44 * s, 3, on ? 0x4a7a20 : 0x4a2030, on ? 1 : .6f, 0, 0, 0, .35f); p.oval(a, y, 62 * s, 60 * s, on ? 0xe01828 : 0x3a0a18, on ? 1 : .6f, on ? 0xfffaf0 : 0x8a5060, 4, on ? 1 : 0, 0); } }

    private void play(float dt) {
        float H = T(); Duel d = show.duel; if (!paused) { if (d.over < 0 && coach.lesson < 0 && coachOn && d.time > 5) { full = d.you.full() ? full + dt : 0; if (full > 2.2f && number < 6 && !endless) coach.say("Cheeks full! Swipe to spit it out.", 1.2f); } if (coach.lesson < 0) show.hold = 1; coach.step(dt); show.step(dt); }
        show.draw(); coach.body(st, dt, clock, -2.42f); show.signs(p); if (aiming && !paused && show.duel.over < 0) show.path(p, show.aim(sx, sy, ex, ey), bent());
        st.screen(1.3f, -1.82f, -3.6f, g); coach.words(p, g[1] / w * 1000 - 40); String n = coach.lesson >= 0 ? Coach.TITLE[coach.lesson] : show.rival.name; if (d.over < 0 || d.over == 0) title(n, topU() + 74, 62);
        if (!paused && d.over < 0) { round("pause", 930, topU() + 52, 92, 0x8a3040, 0); if (coach.lesson >= 0) { hot("skip", 90, topU() + 52, 150, 90); p.text(Print.BIG, "Skip", 90, topU() + 68, 46, .5f, 0xfffaf0, .8f, 0x3a0612, .09f, 0, 0); } }
        if (d.over >= 0) { float a = V.step(.5f, .8f, show.overFor), s = 170 * (1.3f - .3f * a); String t = d.over == 0 ? "BARE FACE!" : "ALL GONE!"; if (a > 0) p.text(Print.BIG, t, 500, H * .60f, s * .82f, .5f, d.over == 0 ? 0xffe14a : 0xfffaf0, a, 0x5a0a1a, .10f, .7f, -.06f); if (show.overFor > 3.0f) ended(); }
        if (coach.finished) { learnt[coach.lesson] = true; save(); coach.finished = false; sound.play("ding", .5f, 0, 1, 0); next(); return; }
        if (paused) { p.sheet(0x2a0410, .62f); title("Pause", H * .24f, 130); sticker("resume", "GO ON", 500, H * .40f, 520, 200, 104, 0xf02c3c, -.03f); sticker("restart", "START OVER", 500, H * .53f, 460, 160, 62, 0xe88a10, .02f); sticker("quit", "LEAVE", 500, H * .64f, 400, 150, 62, 0x8a3ab0, -.02f); sticker("s0", soundOn ? "SOUND|ON" : "SOUND|OFF", 180, H * .78f, 270, 170, 50, soundOn ? 0x3a9a30 : 0x8a7078, .02f); sticker("s1", musicOn ? "MUSIC|ON" : "MUSIC|OFF", 500, H * .78f, 270, 170, 50, musicOn ? 0x3a9a30 : 0x8a7078, -.02f); sticker("s3", coachOn ? "WORM|ON" : "WORM|OFF", 820, H * .78f, 270, 170, 50, coachOn ? 0x3a9a30 : 0x8a7078, .02f); }
    }

    private void result(float dt) {
        float H = T(); Duel d = show.duel; boolean won = d.over == 0; Face a = won ? mine : theirs, b = won ? theirs : mine; float in = V.step(0, .5f, since);
        if (won) idle(a, dt, -.62f, .98f, -.5f, .74f); else { idle(a, dt, .45f, .95f, 0, .72f); a.open = .4f + .3f * V.sin(clock * 14); } a.smile = 1; if (won) { a.open = since < 2.5f ? .5f + .3f * V.sin(clock * 13) : 0; } a.draw();
        b.x = won ? 1.28f : -.95f; b.y = won ? .55f : .30f; b.z = won ? .8f : -1.2f; b.size = won ? .52f : .52f; b.head.neck = null; b.smile = -1; b.slantL = b.slantR = -1; b.lidL = b.lidR = .55f; b.gazeX = won ? -.4f : .3f; b.gazeY = -.2f; b.pitch = .1f; b.step(dt); b.draw();
        title(won ? endless ? "RIVAL " + number + " BEATEN!" : stop >= Rivals.COUNT && first ? "THE LAST NOSE!" : "NOSE KEPT!" : "BARE FACED!", topU() + 110, 112); if (won) cherry(marks, 500, topU() + 205, 1.1f);
        float y1 = H - footU() - 225, y = Math.max(H * .535f, y1 - used), y2 = y; panel(y, y1, .62f); y += 20;
        if (won && !fresh.isEmpty()) { int n = Math.min(3, fresh.size()); p.text(Print.BIG, n == 1 ? "Yours now, and it stays on:" : "Yours now, and they stay on:", 500, y + 46, 50, .5f, 0xffe14a); y += 70; for (int i = 0; i < n; i++) { Part.Kind k = Part.KINDS[fresh.get(i)]; icon(135, y + 56, k.id, small(k.id, .46f) * in, .6f * V.sin(clock * 1.5f + i)); p.text(Print.PLAIN, k.name, 235, y + 48, 48, 0, 0xffe14a); p.text(Print.PLAIN, k.does, 235, y + 96, 42, 0, 0xfffaf0); y += 118; } }
        else if (won) { p.text(Print.PLAIN, d.you.count() == 7 ? "Your whole face is still there." : d.you.count() + " of 7 parts still on your face.", 500, y + 54, 50, .5f, 0xffe14a); p.text(Print.PLAIN, "What you still wear of theirs, you keep.", 500, y + 108, 42, .5f, 0xfffaf0); y += 130; }
        int total = 0; for (int i = 0; i < 7; i++) total += d.why[i]; if (total > 0 && (!won || fresh.size() < 2)) { p.text(Print.PLAIN, "Why you lost " + (total == 1 ? "a part" : total + " parts") + ":", 70, y + 52, 46, 0, 0xffe14a); y += 66; int shown = 0; for (int r = 0; r < 7 && shown < (won ? 2 : 4); r++) { int m = -1; for (int i = 0; i < 7; i++) { int c = d.why[i] * 10 - i, o = 0; for (int j = 0; j < 7; j++) if (d.why[j] * 10 - j > c) o++; if (o == r) m = i; } if (m < 0 || d.why[m] == 0) continue; for (int i = 0; i < Math.min(7, d.why[m]); i++) p.oval(86 + i * 34, y + 26, 28, 28, 0xff5a3a, 1, 0xfffaf0, 4, .6f, 0); p.text(Print.PLAIN, REASON[m], 86 + Math.min(7, d.why[m]) * 34 + 10, y + 42, 44, 0, 0xfffaf0); y += 54; shown++; } }
        { icon(135, y + 118, -1, .72f, -.2f); y += Math.max(130, 26 + p.lines(Print.PLAIN, told, 205, y + 22, 44, 730, 0, 0xc8f07a, 1)); } used = y - y2 + 14;
        y = H - footU() - 95; if (since < .5f) return; if (won) { sticker("next", "NEXT", 640, y, 460, 180, 104, 0xf02c3c, -.03f); sticker("home", "HOME", 215, y, 270, 150, 58, 0x8a3ab0, .03f); } else { sticker("again", "AGAIN!", 640, y, 460, 180, 100, 0xf02c3c, -.03f); sticker("face", "MY|FACE", 330, y, 0, 0, 1, 0x3a9a30, 0); spots.remove(spots.size() - 1); sticker("quit", "BACK", 215, y, 270, 150, 58, 0x8a3ab0, .03f); }
    }
    private float used = 400;
    private static final String[] REASON = {"tapped too late", "tapped too early", "your cheeks were full", "hot or hard: not food", "didn't tap", "tears in your eyes", "bit while still spitting"};

    /** After the last duel: every nose of the road dances round yours. */
    private void end(float dt) {
        float H = T(), in = V.step(0, 1.2f, since); float[] q = at(500, H * .43f, 0); idle(mine, dt, q[0], q[1] + .10f * Math.abs(V.sin(clock * 5)), 0, .80f); mine.smile = 1; mine.open = since < 6 ? .45f + .3f * V.sin(clock * 12) : .1f; mine.roll = .10f * V.sin(clock * 5); mine.draw(); hot("poke", 500, H * .43f, 480, 480);
        for (int i = 0; i < 16; i++) { boolean inner = i % 2 == 0; float a = i * .3927f + clock * (inner ? .5f : .5f), rx = (inner ? 1.62f : 1.95f) * in, ry = (inner ? 1.62f : 2.0f) * in; Rival r = NOSES[i] == null ? NOSES[i] = Rivals.road(LASTOF[i]) : NOSES[i]; float[] m = M.id(); M.move(m, q[0] + rx * V.cos(a), q[1] + ry * V.sin(a) + .10f * V.sin(clock * 6 + i), .5f); Show.part(st, Part.KINDS[r.wears[Part.NOSE]], m, 1.05f, clock); }
        title("EVERY NOSE!", topU() + 110, 124); panel(H - footU() - 560, H - footU() - 225, .62f); p.text(Print.BIG, "Sixteen faces, and all of them bare.", 500, H - footU() - 480, 46, .5f, 0xffe14a); int c = 0; for (int k : cherries) c += k; p.text(Print.PLAIN, c + " of " + Rivals.COUNT * 3 + " cherries. " + (c == Rivals.COUNT * 3 ? "Not one is missing!" : "The road stays open."), 500, H - footU() - 418, 46, .5f, 0xfffaf0);
        icon(135, H - footU() - 300, -1, .72f, -.2f); p.lines(Print.PLAIN, "All right. That was not bad at all. But the endless row has a new face behind every face.", 205, H - footU() - 390, 44, 730, 0, 0xc8f07a, 1);
        float y = H - footU() - 95; if (since < 1) return; sticker("bowl", "ENDLESS", 640, y, 480, 180, 84, 0xf02c3c, -.03f); sticker("home", "HOME", 215, y, 270, 150, 58, 0x8a3ab0, .03f);
    }
    private static final Rival[] NOSES = new Rival[16]; private static final int[] LASTOF = {0, 1, 2, 3, 8, 9, 10, 11, 20, 21, 22, 23, 32, 33, 34, 35};

    private void face(float dt) {
        float H = T(); float[] q = at(500, H * .31f, 0); idle(mine, dt, q[0], q[1], 0, .82f); mine.draw(); hot("poke", 500, H * .31f, 520, 520); title("My face", topU() + 88, 78); round("home2", 74, topU() + 58, 92, 0x8a3040, 1); spots.get(spots.size() - 1).id = from == ROAD ? "toroad" : "home"; float y = H * .535f; panel(y, H - footU() + 10, .60f);
        String[] n = {"HAIR", "EYES", "NOSE", "CHEEKS", "TEETH", "HEAD"}; List<String> hs = heads(); int tabs = hs.size() > 1 ? 6 : 5; for (int i = 0; i < tabs; i++) { float ww = 900f / tabs, x = 50 + ww * (i + .5f); hot("tab" + i, x, y + 58, ww - 8, 84); boolean me = i == tab; p.box(x, y + 58, ww - 10, 80, 40, me ? 0xf02c3c : 0x5a1a28, 1, 0xfffaf0, me ? 6 : 3, .7f, 0); p.text(Print.BIG, n[i], x, y + 72, tabs == 6 ? 29 : 36, .5f, 0xfffaf0); }
        y += 200; float size = 170;
        if (tab == 5) { for (int i = 0; i < hs.size(); i++) { float x = 140 + i % 5 * 180, yy = y + i / 5 * 175; hot("head" + hs.get(i), x, yy, 160, 160); icon(x, yy, -2 - i, .17f, 0); p.ring(x, yy, 80, hs.get(i).equals(head) ? 10 : 4, hs.get(i).equals(head) ? 0xffe14a : 0xfffaf0, hs.get(i).equals(head) ? 1 : .4f, 1); } p.text(Print.PLAIN, "Beat somebody twice to look like them.", 500, H - footU() - 40, 44, .5f, 0xfffaf0); return; }
        int c = 0; for (Part.Kind k : Part.KINDS) if (k.group == tab) { int per = tab == 0 ? 5 : 5; float x = 140 + c % per * 180, yy = y + c / per * 180; c++; boolean has = own[k.id], on = wears[SLOT[tab]] == k.id, sel = look == k.id; hot("kind" + k.id, x, yy, 160, 160); if (has) icon(x, yy, k.id, small(k.id, .54f), sel ? .6f * V.sin(clock * 2) : 0); else p.text(Print.BIG, "?", x, yy + 34, 96, .5f, 0xfffaf0, .35f, 0, 0, 0, 0); p.ring(x, yy, 80, on ? 10 : 4, on ? 0xffe14a : sel ? 0xffffff : 0xfffaf0, on || sel ? 1 : .4f, 1); }
        if (look >= 0) { Part.Kind k = Part.KINDS[look]; float yy = H - footU() - 150; p.text(Print.BIG, own[look] ? k.name : "Not yours yet", 500, yy + 30, 58, .5f, 0xffe14a); if (own[look]) p.text(Print.PLAIN, k.does, 500, yy + 92, 48, .5f, 0xfffaf0); else p.text(Print.PLAIN, k.name + ": win while you wear " + (k.group == 2 || k.group == 0 ? "it" : "them") + ".", 500, yy + 92, 46, .5f, 0xfffaf0); }
    }
    private void lessons(float dt) {
        float H = T(); title("Lessons", topU() + 88, 78); round("home", 74, topU() + 58, 92, 0x8a3040, 1); float y = topU() + 190, step = Math.min(168, (H - footU() - y - (H < 1950 ? 430 : 330)) / 8); for (int i = 0; i < Coach.COUNT; i++) { float yy = y + step * (i + .5f), k = press("lesson" + i); hot("lesson" + i, 500, yy, 820, step - 20); p.shade(500, yy + 8, 800, step - 40, 40, .25f); p.box(500, yy, 820 - 14 * k, step - 26, 60, new int[]{0xf02c3c, 0xe88a10, 0x3a9a30, 0x8a3ab0}[i % 4], 1, 0xfffaf0, 6, .8f, 0); p.text(Print.BIG, (i + 1) + "  " + Coach.TITLE[i], 140, yy + 20, 60, 0, 0xfffaf0, 1, 0x4a0a14, .08f, .4f, 0); if (learnt[i]) cherryOne(850, yy); }
        coach.say("One minute each, at most. I'm a busy worm.", 1); coach.body(st, dt, clock, -2.85f); st.screen(1.3f, -2.25f, -3.6f, g); coach.words(p, g[1] / w * 1000 - 40);
    }
    private void cherryOne(float x, float y) { p.box(x + 12, y - 26, 7, 36, 3, 0x2a5a10, 1, 0, 0, 0, .35f); p.oval(x, y + 6, 50, 48, 0xe01828, 1, 0xfffaf0, 4, 1, 0); }
    private void settings(float dt) {
        float H = T(); round("home", 74, topU() + 58, 92, 0x8a3040, 1); if (page == CREDITS) { spots.get(spots.size() - 1).id = "settings"; title("Thanks to", topU() + 88, 78); panel(topU() + 150, H - footU(), .6f); if (credits == null) credits = new String(phone.file("credits.txt"), UTF).trim(); p.lines(Print.PLAIN, credits, 500, topU() + 190, 36, 860, .5f, 0xfffaf0, 1); return; }
        title("Settings", topU() + 88, 78); float[] q = at(500, H * .27f, 0); idle(mine, dt, q[0], q[1], 0, .62f); mine.draw(); String[] n = {"Sound", "Music", "Shaking", "The worm's advice"}; boolean[] on = {soundOn, musicOn, ticks, coachOn}; for (int i = 0; i < 4; i++) { float y = H * .47f + i * 150; hot("s" + i, 500, y, 860, 130); p.box(500, y, 860, 124, 62, 0x5a1a28, .85f, 0xfffaf0, 4, .3f, 0); p.text(Print.PLAIN, n[i], 110, y + 20, 58, 0, 0xfffaf0); p.box(840, y, 150, 76, 38, on[i] ? 0x6ab820 : 0x8a7078, 1, 0xfffaf0, 5, .7f, 0); p.oval(840 + (on[i] ? 36 : -36), y, 62, 62, 0xfffaf0, 1, 0xd8c0b0, 3, .6f, 0); }
        sticker("credits", "THANKS TO", 500, H * .47f + 660, 420, 140, 54, 0x8a3ab0, .02f);
    }
    private String credits; private static final java.nio.charset.Charset UTF = java.nio.charset.Charset.forName("UTF-8");

    // for checks
    public boolean paused() { return paused; }
    public Stage stage() { return st; }
    public String[] buttons() { String[] o = new String[spots.size()]; for (int i = 0; i < o.length; i++) { Spot s = spots.get(i); o[i] = s.id + " " + (int) s.x + " " + (int) s.y; } return o; }
}
