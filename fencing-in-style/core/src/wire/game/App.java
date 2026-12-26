package wire.game;

import wire.audio.Sound;
import wire.gfx.*;
import wire.sim.*;

/** The game: its walls to walk along, the fingers, and the fights. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    static final int HOME = 0, ROAD = 1, RACK = 2, FIGHT = 3, SCHOOL = 4;
    static final int INK = 0x2a2422, RED = 0xd8402a, GOLD = 0xd9a02a, STEEL = 0x6f7884, TEAL = 0x1f8a8a;
    /** Distance between two rivals on the road. */
    static final float GAP = 1.12f;

    public final Sound sound = new Sound(); final Platform p; final Stage s; final Save save;
    private int w = 1, h = 1; private float dp = 2, safeL, safeR; int screen = HOME; private float in, time; private boolean ready;
    // The fight.
    Duel d; Brain brain; final Body[] body = new Body[2]; final Look[] looks = new Look[2]; int rival; boolean two, line; int lives, run; Coach coach;
    /** The lesson going on; what came before each touch, shown again; why each touch landed, for both sides; and the lesson that a lost fight asks for. */
    Drill drill; private boolean moves, school; private final Replay again = new Replay(); private int due = -1, dueWho, replays, advice = -1, lastAdvice = -1, lastRival = -1; private final int[][] tally = new int[2][Duel.WHYS]; private String because; private int becauseWho; private float becauseIn; private Wire master;
    private float slow = 1, slowFor, zoom, placeAt, over, leftover, fright, swing, shakeCam; private Wire still; private int stillAt = -1; private float stillL, stillR; private int ringsA, ringsB; private boolean won, fresh; private float prizeT = -1; private boolean paused; private boolean asked;
    private final float[] burst = new float[6], burst2 = new float[6]; private float flyT = -1, flyX, flyY, flyX2, flyY2; private int flyWho; private float ghostly;
    // The road and the rack.
    private float road, roadV, roadGoal = -1; private boolean dragging; private final Wire[] heads = new Wire[Save.ROAD], prizes = new Wire[Save.ROAD]; private final int[] headMood = new int[Save.ROAD]; private Wire cable, title; private final Wire[] items = new Wire[64]; private Fencer poser = new Duel(new Kit(), new Kit()).f[0], poser2 = new Duel(new Kit(), new Kit()).f[1]; private float poseT; private int shown = -1;

    public App(Platform p) {
        this.p = p; s = new Stage(p); save = Save.read(p.load()); sound.load(p); sound.on(save.sound, save.music); looks[0] = new Look(); mine(); looks[1] = Cast.look(Math.min(save.won, Save.ROAD - 1)); body[0] = new Body(looks[0], 1, 0); body[1] = new Body(looks[1], -1, 2.1f); road = Math.min(save.won, Save.ROAD - 1) * GAP;
        // The first time, the game begins in the middle of a lesson.
        if (!save.seen) fight(0); else go(HOME);
    }
    private void mine() { Gear.dress(looks[0], save.wear); looks[0].color = RED; looks[0].nose = 1; looks[0].hair = 6; looks[0].cheer = 0; }
    private void keep() { p.save(save.write()); }
    public String where() { return new String[]{"home", "road", "rack", "fight", "school"}[screen] + (d != null && screen == FIGHT ? " " + rival + " " + d.f[0].score + ":" + d.f[1].score + (d.phase == Duel.OVER ? " over" : "") + (paused ? " paused" : "") + (drill != null ? " lesson " + drill.kind + " " + drill.got : "") + (again.on ? " again" : "") : ""); }

    // ---- The device ---------------------------------------------------------------------------------------------------
    public synchronized void created(Gl g) { s.created(g); ready = true; }
    public synchronized void resized(int w, int h) { this.w = w; this.h = h; s.size(w, h); if (dp <= 0) dp = h / 380f; }
    /** Pixels in one density-independent pixel, and the parts of the screen at the sides that a camera may cover. */
    public synchronized void density(float px) { dp = px; }
    public synchronized void insets(float left, float right) { safeL = left; safeR = right; }
    public synchronized void background() { sound.quiet(true); if (screen == FIGHT && d != null && d.phase != Duel.OVER) paused = true; for (Finger f : fingers) f.on = false; keep(); }
    public synchronized void foreground() { sound.quiet(false); }
    public synchronized void back() { if (screen == FIGHT) { if (paused || d.phase == Duel.OVER) leave(); else pause(); } else if (screen != HOME) go(HOME); else p.exit(); }
    private void pause() { paused = true; sound.tap(); for (Finger f : fingers) f.on = false; d.f[0].touched = d.f[1].touched = false; }
    private void leave() { go(school ? SCHOOL : two || line ? HOME : ROAD); }

    void go(int to) {
        screen = to; in = 0; s.shade = 0; paused = false; d = null; drill = null; again.clear(); s.pool = 0; s.lampX = 0; s.tilt = 0; s.winX = 0; ghostly = 0; for (Body b : body) { b.restart(); b.rest = false; b.masked = false; b.mood = 0.2f; b.sad = false; } mine(); sound.scene(0, Math.min(5, save.won / 5)); roadGoal = -1; roadV = 0; poseT = 0; shown = -1; if (to == ROAD) road = waiting() >= 0 ? drillX(waiting()) : Math.min(save.won, Save.ROAD - 1) * GAP;
        if (to == HOME) { Look l = Cast.look(Math.min(save.won, Save.ROAD - 1)); looks[1] = l; body[1] = new Body(l, -1, 2.1f); body[1].masked = false; }
    }

    // ---- A fight ------------------------------------------------------------------------------------------------------
    /** Begins a fight against a rival of the road. */
    void fight(int who) { two = line = false; begin(who, 5); }
    /** The next thing on the road: the coach, if there is something to learn before the next rival, or that rival. */
    void next() { int k = waiting(); if (k >= 0) learn(k, Math.min(save.won, Save.ROAD - 1)); else fight(Math.min(save.won, Save.ROAD - 1)); }
    /** The lesson that comes before the next rival, or -1. */
    private int waiting() { if (!save.coach) return -1; for (int k = 0; k < Drill.COUNT; k++) if (Drill.BEFORE[k] >= 0 && Drill.BEFORE[k] <= save.won && (save.offered >> k & 1) == 0) return k; return -1; }
    /** The first movements again, with the coach as the partner. */
    private void moves() {
        two = line = false; begin(0, 5); moves = school = true; coach = Coach.again(this); looks[1] = Drill.look(); body[1] = new Body(looks[1], -1, 2.1f); body[1].shows = true; d.left = -3; d.right = 2.8f;
    }
    /** From the school page: afterwards it leads back there. */
    private void study(int k) { if (k < 0) moves(); else { learn(k, Math.min(save.won, Save.ROAD - 1)); school = true; } }
    /** Practice, which nobody wins or loses. */
    private boolean lesson() { return drill != null || moves; }
    /** A lesson with the coach; after it comes the fight against this rival. */
    void learn(int kind, int then) {
        two = line = false; begin(then, 5); drill = new Drill(this, kind); save.offered |= 1 << kind; keep(); coach = null; looks[1] = Drill.look(); body[1] = new Body(looks[1], -1, 2.1f); body[1].shows = true;
        d = new Duel(Gear.kit(save.wear), Drill.kit()); d.watch = watch(); brain = null; drill.shelf(d); d.start(); sound.scene(1, 0);
    }
    private void begin(int who, int goal) {
        screen = FIGHT; in = 0; moves = school = false; rival = who; mine(); Rival r = Rival.ALL[who]; Kit k = Gear.kit(save.wear); looks[1] = two ? friend() : Cast.look(who); body[0] = new Body(looks[0], 1, 0.3f); body[1] = new Body(looks[1], -1, 2.1f + who);
        float ease = two || line || who < save.won ? 0 : Math.min(1, save.lost * 0.2f); d = new Duel(k, two ? k.copy() : r.kit.gentle(ease)); if (two) { d.left = -3.4f; d.right = 3.4f; } else r.shelf(d); d.goal = goal; d.rocks = !two && r.has("rock") ? 0.05f : 0; d.start(); brain = two ? null : new Brain(d, 1, r.habit, 1000 + who * 77 + save.lost * 13 + (long) (time * 60)); if (brain != null) brain.ease = ease;
        d.watch = watch(); drill = null; again.clear(); due = advice = -1; replays = 0; because = null; for (int[] q : tally) java.util.Arrays.fill(q, 0); paused = asked = false; prizeT = -1; ringsA = ringsB = 0; flyT = -1; burst[0] = burst2[0] = 9; slow = 1; slowFor = 0; over = 0; leftover = 0; swing = 0; ghostly = 0; for (Finger f : fingers) f.on = false;
        coach = two || line ? null : Coach.on(this, who); sound.scene(1, who / 5); sound.heat(0);
        for (Body b : body) { b.masked = false; b.mood = 0.1f; b.shows = true; }
    }
    private Duel.Watcher watch() { return new Duel.Watcher() { public void event(int kind, int i) { happened(kind, i); } }; }
    private Look friend() { Look l = Cast.look(3); Gear.dress(l, save.wear); l.color = TEAL; l.metal = 0x4a2e1c; return l; }
    /** A line of rivals, one touch each, until three rings are lost. */
    void longLine() { two = false; line = true; lives = 3; run = 0; begin(lineRival(0), 1); }
    private int lineRival(int n) { return Math.min(Save.ROAD - 1, (n * 7 + 2) % 5 + Math.min(25, n / 2 * 2)); }

    private void flash(float x, float y, float z, int kind) { burst[0] = 0; burst[1] = x; burst[2] = y; burst[3] = z; burst[4] = kind; }
    private void happened(int kind, int i) {
        float pan = (d.f[i].x - s.cx) / 4; if (coach != null) coach.event(kind, i); if (drill != null) drill.event(kind, i);
        switch (kind) {
            case Duel.E_WIND: sound.wind(i, pan); break;
            case Duel.E_LEAP: sound.leap(pan, d.f[i].running); break;
            case Duel.E_FEINT: sound.swish(pan, 1.2f); break;
            case Duel.E_SWISH: sound.swish(pan, 1); break;
            case Duel.E_HOP: sound.hop(pan); break;
            case Duel.E_PARRY: { Body b = body[i], o = body[1 - i]; flash(b.handX * 0.6f + b.tipX * 0.4f, b.handY * 0.6f + b.tipY * 0.4f, 0.75f, 1); b.ring(7); o.ring(-11); sound.clash(pan); p.tick(0.5f); slow(0.35f, 0.10f); fright = 0.6f; break; }
            case Duel.E_HIT: case Duel.E_BOTH: {
                for (int k = 0; k < 2; k++) if (kind == Duel.E_BOTH || k == i) { body[1 - k].quiver(1); Body b = body[k]; if (k == 1 && kind == Duel.E_BOTH) System.arraycopy(burst, 0, burst2, 0, 6); flash(d.f[1 - k].body() + d.f[1 - k].dir * 0.10f, b.tipY, 0.75f, k == 0 ? 2 : 3); }
                body[1].late = kind == Duel.E_BOTH ? 0.28f : 0;
                sound.hit(pan, i == 0 || kind == Duel.E_BOTH); p.tick(1); slow(0.18f, 0.22f); fright = 1; score(kind == Duel.E_BOTH ? d.last == 3 ? 3 : 2 : i); reason(kind == Duel.E_BOTH ? 2 : i); if (kind == Duel.E_BOTH) { flyX = burst2[1]; flyY = burst2[2]; flyX2 = burst[1]; flyY2 = burst[2]; } break; }
            case Duel.E_FALL: sound.fall(pan); p.tick(1); fright = 1; score(1 - i); reason(1 - i); flyX = Math.max(s.cx - s.wide * 0.45f, Math.min(s.cx + s.wide * 0.45f, d.f[i].x)); flyY = 0.9f; break;
            case Duel.E_RESET: if (brain != null) brain.reset(); break;
            case Duel.E_FIGHT: sound.go(); break;
            case Duel.E_OVER: finish(i); break;
            default:
        }
        if (kind == Duel.E_HIT || kind == Duel.E_BOTH || kind == Duel.E_FALL) sound.heat(Math.max(d.f[0].score, d.f[1].score) / (float) d.goal);
    }
    /** Why it was a touch: told in a few words, counted for the end, and shown again slowly while the reason is still new or keeps coming back. */
    private void reason(int who) {
        if (drill != null) { if (!drill.touch(who)) flyT = -1; return; } if (two || moves) return; int w = d.why; if (line && !save.coach) return; if (line) { because = Why.words(w, who, Rival.ALL[rival].name); becauseWho = who; becauseIn = 0; return; } for (int k = 0; k < 2; k++) if (who == k || who == 2 && d.last != 3) tally[k][w]++; if (coach != null && coach.speaks() || !save.coach) return;
        because = d.last == 3 ? "Both hit: again!" : Why.words(w, who, Rival.ALL[rival].name); becauseWho = who; becauseIn = 0; int side = who == 0 ? 0 : 1, n = save.shown[side * Duel.WHYS + w]; if (w == Duel.EDGE || w == Duel.STOOD || w == Duel.LATE || replays >= 2 || Rival.ALL[rival].has("screen")) return;
        if (n < 1 + side || side == 1 && tally[1][w] == 3) { due = w; dueWho = who; }
    }
    private void slow(float much, float time) { slow = much; slowFor = time; }
    private void score(int who) { flyT = 0; flyWho = who; flyX = burst[1]; flyY = burst[2]; for (int k = 0; k < 2; k++) body[k].mood = who >= 2 ? k == 1 ? 0.4f : -0.4f : k == who ? 0.9f : -0.8f; }
    private void finish(int winner) {
        over = 0; if (lesson()) winner = 0; won = winner == 0; for (int k = 0; k < 2; k++) { body[k].masked = false; body[k].party = k == winner ? 1 : 0; body[k].sad = k != winner; body[k].mood = k == winner ? 1 : -0.9f; } if (drill != null && !drill.done()) for (Body b : body) { b.party = 0; b.sad = false; b.mood = 0.1f; } fresh = false; save.seen = true; if (lesson()) { if (moves ? !coach.speaks() : drill.done()) save.known |= 1 << (moves ? 30 : drill.kind); sound.end(true, false); keep(); return; }
        if (!won && !two && !line && save.coach) { int most = 0; for (int k = 0; k < Drill.COUNT; k++) { int n = 0; for (int w = 0; w < Duel.WHYS; w++) if (Why.lesson(w) == k && w != Duel.BOTH) n += tally[1][w]; if (k == lastAdvice && lastRival == rival) continue; /* The same words twice did not help: the next best. */ if (n > most) { most = n; advice = k; } } if (most == 0 && lastRival == rival && lastAdvice >= 0) advice = lastAdvice == Drill.FAKE || lastAdvice == Drill.PARRY ? Drill.MISS : Drill.PARRY; lastAdvice = advice; lastRival = rival; }
        if (line) { if (won) { run++; save.best = Math.max(save.best, run); } else lives--; won = won || lives > 0; }
        else if (!two) { if (won) { if (rival == save.won) { save.won++; fresh = true; prizeT = 0; save.lost = 0; same = 0; } } else if (rival == save.won) { /* A rival grows gentler only for those who try to parry or to mislead. */ if (d.thought[0] >= 3) { save.lost++; same = 0; } else same++; } if (coach != null) coach.done(); }
        sound.end(two || (line ? lives > 0 : won), fresh); keep();
    }
    /** What a tap does once a fight is over. */
    private void onward() {
        if (over < 0.9f) return; sound.tap(); if (school) { go(SCHOOL); return; } if (drill != null) { fight(rival); return; }
        if (line) { if (lives > 0) { int l = lives, r = run; begin(lineRival(run), 1); lives = l; run = r; } else longLine(); }
        else if (two) begin(rival, 5); else if (fresh) { int prize = rival; go(RACK); shown = prize; } else if (won) go(ROAD); else fight(rival);
    }

    // ---- Every frame --------------------------------------------------------------------------------------------------
    public synchronized void frame(float dt, double now) {
        if (!ready) return; dt = Math.min(dt, 0.1f); time += dt; in += dt; s.begin();
        if (screen == FIGHT) fightFrame(dt); else if (screen == HOME) homeFrame(dt); else if (screen == ROAD) roadFrame(dt); else if (screen == SCHOOL) schoolFrame(dt); else rackFrame(dt);
        s.end();
    }
    private void drift(float goalPlace, float dt) { placeAt += Math.max(-dt * 2.4f, Math.min(dt * 2.4f, goalPlace - placeAt)); if (in < 0.02f && screen != ROAD) placeAt = goalPlace; s.place(placeAt); }
    private static float ease(float a) { a = Math.max(0, Math.min(1, a)); return a * a * (3 - 2 * a); }
    /** Overshoots a little, as a thing on a string that comes to rest. */
    private static float drop(float a) { a = Math.max(0, a); return (float) (Math.exp(-5 * a) * Math.cos(a * 9)); }

    private void fightFrame(float dt) {
        int place = two || drill != null ? 0 : rival / 5; Rival r = Rival.ALL[rival]; float real = dt; boolean odd = !two && drill == null;
        if (slowFor > 0) { slowFor -= dt; if (slowFor <= 0) slow = 1; } float speed = slow; if (coach != null) speed *= coach.pace(); if (drill != null) speed *= drill.pace(); if (because != null && !again.on && d.phase == Duel.POINT) speed *= 0.7f; if (paused) speed = 0;
        // Once the touch has been seen, how it came about.
        if (due >= 0 && d.phase == Duel.POINT && d.t > 0.42f && !paused) { save.shown[(dueWho == 0 ? 0 : 1) * Duel.WHYS + due]++; due = -1; replays++; again.start(d, body, dueWho); becauseIn = 0; for (Finger f : fingers) f.on = false; } boolean back = again.on; if (back) speed = 0; float g = dt * speed; swing += g;
        for (Finger f : fingers) f.hold();
        leftover += g; while (leftover >= Duel.DT) { leftover -= Duel.DT; if (brain != null) { r.turn(d, brain); if (coach == null || !coach.calm()) brain.step(Duel.DT); } if (drill != null) { drill.step(Duel.DT); if (drill.done() && d.phase == Duel.POINT && d.t > 1.0f) d.stop(); } if (moves && !coach.speaks() && d.phase == Duel.FIGHT && d.f[0].act == Fencer.GUARD || moves && !coach.speaks() && d.phase == Duel.POINT && d.t > 0.8f) d.stop(); d.step(); }
        if (d.phase == Duel.OVER) over += dt; boolean between = d.phase == Duel.POINT && d.t > 0.45f || d.phase == Duel.OVER; for (int k = 0; k < 2; k++) { Body b = body[k]; b.masked = !(between && (d.phase == Duel.OVER || d.t > 0.45f + 0.35f * k)) && !(d.phase == Duel.READY && d.t < 0.12f && ringsA + ringsB + d.f[0].score + d.f[1].score == 0); if (d.phase == Duel.FIGHT) b.mood += (0 - b.mood) * Math.min(1, dt * 2); if (!back) b.follow(d.f[k], d.f[1 - k].body(), Math.max(1e-4f, g), leftover); if (b.landed > 0) { b.landed = 0; sound.step((d.f[k].x - s.cx) / 4, Math.abs(d.f[k].v)); } }
        // The view keeps both in sight, a little closer when they are close.
        float a = d.f[0].body(), b = d.f[1].body(), gap = b - a, want = Math.max(5.5f, Math.min(7.6f, gap + 2.75f)), mid = (a + b) / 2; if (!back && g > 0 && (d.phase == Duel.FIGHT || d.phase == Duel.POINT && d.t < 0.10f)) again.keep(d, body, mid); if (back && !paused) { float v = again.step(real, body); if (!Float.isNaN(v)) mid = v; } if (d.phase == Duel.OVER && !two) { want = (line || lesson() ? 3.1f : 3.9f) * w / h; } if (paused) want = Math.max(want + 1.2f, 3.65f * w / h); if (hint() || drill != null || because != null && d.phase == Duel.POINT || coach != null && coach.speaks() && d.phase != Duel.OVER) want = Math.max(want, 3.10f * w / h); want = Math.max(want, 2.85f * w / h);
        if (in < 0.03f) { s.wide = want; s.cx = mid; } else { s.wide += (want - s.wide) * Math.min(1, real * 2.6f); s.cx += (mid - s.cx) * Math.min(1, real * 4.5f); } s.cy = 0.33f + s.tall() * 0.235f - 0.38f * (counted += ((d.phase == Duel.OVER && !two && !line && !lesson() ? 1 : 0) - counted) * Math.min(1, real * 3)); if (in < 0.03f) counted = 0; s.shade = counted * counted; s.left = d.left; s.right = d.right; s.begin();
        drift(place, dt); boolean dark = odd && r.has("dark"), sw = odd && r.has("swing"); s.pool += ((back ? 0.93f : dark && d.phase == Duel.OVER ? 0.35f : dark ? 0.90f : place == 4 && !two ? 0.45f : 0) - s.pool) * Math.min(1, dt * (back ? 7 : 3)); s.poolX = mid; s.poolY = 0.95f; s.lampX = sw ? 2.6f * (float) Math.sin(swing * 1.25) : 0; s.tilt = d.slope; ghostly = odd && r.has("screen") ? Math.min(1, ghostly + dt) : 0; s.begin();
        fright = Math.max(0, fright - dt * 1.2f); props(place, mid);
        boolean unseen = odd && r.has("screen") && d.phase != Duel.OVER; body[0].bend(s.live); body[1].bend(unseen ? s.ghost : s.live);
        if (!back) reach(); if (!paused && !(line && lives <= 0)) scoreboard(dt); bursts(g); if (coach != null && !paused) coach.draw(s, dt); if (drill != null && !paused) drill.draw(s, dt); if (back) again.draw(s.over, body, d, GOLD); if (!paused) told(dt); if (!paused) names(dt); if (paused) pauseSign(); else if (d.phase == Duel.OVER) endSigns(dt); else corner(dt);
    }
    /** The reason for the last touch, in the colour of the one who made it. */
    private void told(float dt) {
        if (because == null || drill != null) return; if (d.phase == Duel.FIGHT || d.phase == Duel.OVER) { because = null; return; } if (again.on && !again.tells() || due >= 0) { becauseIn = 0; return; } becauseIn += dt; if (!again.on && d.phase == Duel.POINT && becauseIn < 0.18f) return;
        Coach.words(this, s, because, Math.min(1, becauseIn * 3.5f), becauseWho == 0 ? RED : becauseWho == 1 ? looks[1].color : INK);
    }
    private void props(int place, float watch) {
        int which = place + (screen == HOME ? 10 : 0); if (stillAt != which || stillL != s.left || stillR != s.right) { s.drop(still); still = Props.still(place, s.left, s.right, screen == HOME); stillAt = which; stillL = s.left; stillR = s.right; } s.add(still, 0, 0, 0, 1); Props.moving(s.hang, place, s.left, s.right, time, watch, fright);
    }
    /** A wire along the front of the shelf with a bead for each: that is as far as a lunge reaches. Once the rival stands inside it, the bead opens into a ring. */
    private void reach() {
        Wire v = s.live; float z = Stage.DEEP + 0.03f, y = -Stage.THICK / 2; v.warp = null; v.sides = 6; v.sub = 2; v.color(STEEL, 0.8f); v.begin(0.006f); v.p(d.left - 0.2f, y, z); v.p(d.right + 0.2f, y, z); v.end(false); if (d.phase != Duel.FIGHT) return;
        for (int k = 1; k >= 0; k--) { Fencer f = d.f[k], o = d.f[1 - k]; float at = f.x + f.dir * f.kit.reach(), stand = o.body(); boolean near = f.dir * (stand - at) <= 0; at = Math.max(d.left - 0.15f, Math.min(d.right + 0.15f, at)); v.color(looks[k].color, 0.6f);
            // From the feet of the fencer to the bead the wire is wound with its colour.
            if (k == 0 || two) { v.begin(0.011f); v.p(f.x + f.dir * 0.35f, y, z); v.p(at, y, z); v.end(false); } if (k == 1 && !two && near) { /* How far their lunge would go past you: short, a step back is enough; long, only a parry helps. */ v.begin(0.013f); v.p(Math.min(stand, d.right), y + 0.028f, z); v.p(at, y + 0.028f, z); v.end(false); } v.bead(at, y + (k == 1 && !two ? 0.028f : 0), z + 0.01f, near ? 0.056f : 0.042f); }
        if (d.gap() < d.f[0].kit.reach()) { /* The rival's place on the wire is ringed, in gold while its blade is away. */ boolean open = d.f[1].exposed(); v.color(open ? 0xffb01e : RED, open ? 2 : 0.6f); v.ring(d.f[1].body(), y, z + 0.02f, (open ? 0.085f : 0.062f) + 0.006f * (float) Math.sin(time * 9), open ? 0.015f : 0.009f, 0, 0); }
    }
    /** A balance hangs from above: a ring for each touch, and the side with more goes down. */
    private void scoreboard(float dt) {
        Wire v = s.hang; float top = s.cy + s.tall() / 2, y = top - 0.25f, x = s.cx, z = 0.42f; int goal = line ? 3 : drill != null ? drill.need : d.goal; int a = line ? lives : drill != null ? drill.got : d.f[0].score, b = line || drill != null ? 0 : d.f[1].score; if (flyT >= 0) { flyT += dt; if (flyT > (flyWho == 3 ? 1.1f : 0.75f)) { flyT = -1; if (flyWho >= 0 && flyWho < 3) sound.ring(flyWho); } }
        if (flyT < 0) { ringsA = a; ringsB = b; } float tip = line || drill != null ? 0 : 0.115f * (float) Math.tanh((ringsA - ringsB) * 0.5f); lean += (tip - lean) * 14 * dt + leanV * dt; leanV += ((tip - lean) * 60 - leanV * 3) * dt; float l = 1.12f, c = (float) Math.cos(lean), sn = (float) Math.sin(lean), step = l / (goal + 0.4f); float down = 0.7f * drop(in * 1.2f) * (in < 1.2f ? 1 : 0);
        y += down; v.warp = null; v.sides = 6; v.sub = 3; v.color(INK, 0.6f); v.begin(0.007f); v.p(x, y + 1, z); v.p(x, y + 0.02f, z); v.end(false); if (line && run > 0 && lives > 0) count(v, x + l * 0.55f, y - 0.24f, z, run);
        for (int k = 0; k < 2; k++) { if ((line || drill != null) && k == 1) continue; int sd = k == 0 ? -1 : 1; v.color(INK, 0.6f); v.begin(0.013f); v.p(x, y + 0.02f, z); v.p(x + sd * l * 0.5f * c, y - sd * l * 0.5f * -sn + 0.012f, z); v.p(x + sd * l * c, y + sd * l * sn, z); v.p(x + sd * (l + 0.06f) * c, y + sd * l * sn + 0.045f, z); v.p(x + sd * (l + 0.02f) * c, y + sd * l * sn + 0.055f, z); v.end(false);
            for (int i = 0; i < goal; i++) { float q = step * (i + 0.75f), hx = x + sd * q * c, hy = y + sd * q * sn + 0.010f; v.color(INK, 0.6f); v.begin(0.007f); v.p(hx, hy, z); v.p(hx + 0.012f, hy - 0.035f, z); v.p(hx, hy - 0.058f, z); v.p(hx - 0.016f, hy - 0.044f, z); v.end(false); int have = k == 0 ? ringsA : ringsB; if (i < have) { float sway = 0.12f * (float) Math.sin(time * 2.2f + i + k * 2) + leanV * 0.4f; v.color(k == 0 ? RED : looks[1].color, 0.6f); v.ring(hx + sway * 0.03f, hy - 0.115f, z, 0.066f, 0.0165f, 0.35f + sway, 0); } } }
        // The ring on its way from the touch to its hook.
        if (flyT >= 0 && flyWho == 3) for (int k = 0; k < 2; k++) { // The last point for both: the two rings knock together and fall, and nobody has won it.
            float up = ease(flyT / 0.45f), fall = Math.max(0, flyT - 0.45f), sd = k == 0 ? -1 : 1, fx = k == 0 ? flyX : flyX2, fy = k == 0 ? flyY : flyY2; float hx = x + sd * (0.07f + fall * 0.9f); v.color(k == 0 ? RED : looks[1].color, 0.6f); v.ring(fx + (hx - fx) * up, fy + (y - 0.35f - fy) * up + fall * 0.5f - 4.5f * fall * fall, z + 0.2f, 0.066f, 0.0165f, flyT * 12 * sd, 0.4f); }
        else if (flyT >= 0 && flyWho >= 0) for (int k = 0; k < 2; k++) if (flyWho == k || flyWho == 2) { if ((line || drill != null) && k == 1) continue; int i = k == 0 ? ringsA : ringsB; float q = step * (i + 0.75f), t = ease(flyT / 0.75f), hx = x + (k == 0 ? -1 : 1) * q, hy = y - 0.10f, ax = flyWho == 2 && k == 1 ? flyX2 : flyX, ay = flyWho == 2 && k == 1 ? flyY2 : flyY, fx = ax + (hx - ax) * t, fy = ay + (hy - ay) * t + 0.25f * (float) Math.sin(t * 3.14f); v.color(k == 0 ? RED : looks[1].color, 0.6f); v.ring(fx, fy, z + 0.3f * (1 - t), 0.066f * Math.min(1, 0.3f + flyT * 5), 0.0165f, flyT * 14, 0.4f); }
    }
    /** Fights lost in a row without one parry. */
    private int same;
    private float lean, leanV, counted;
    private void count(Wire v, float x, float y, float z, int n) { v.color(GOLD, 0.8f); String t = "" + n; float k = 0.34f; s.print.write(v, t, x - s.print.width(t, k) / 2, y - 0.1f, z, k, 0.016f, 1); }
    /** Short wires that spring from a touch or a parry. */
    private void bursts(float dt) { bursts(burst, dt); bursts(burst2, dt); }
    private void bursts(float[] burst, float dt) {
        burst[0] += dt; float t = burst[0] / 0.26f; if (t >= 1) return; int kind = (int) burst[4]; Wire v = s.over; v.warp = null; v.sides = 5; v.sub = 1; v.color(kind == 1 ? 0xfff0c0 : kind == 2 ? RED : looks[1].color, 0.5f); int n = kind == 1 ? 7 : 11; float r0 = 0.05f + 0.22f * ease(t), r1 = r0 + (kind == 1 ? 0.10f : 0.17f) * (1 - t * t);
        for (int i = 0; i < n; i++) { float a = i * 6.2832f / n + kind, m = i % 2 == 0 ? 1 : 0.72f; v.begin(0.010f * (1 - 0.6f * t)); v.p(burst[1] + (float) Math.cos(a) * r0 * m, burst[2] + (float) Math.sin(a) * r0 * m, burst[3]); v.p(burst[1] + (float) Math.cos(a) * r1 * m, burst[2] + (float) Math.sin(a) * r1 * m, burst[3]); v.end(false); }
    }
    /** Two words for one who has lost twice without ever trying to parry. */
    private boolean hint() { return save.coach && same >= 2 && !two && !line && coach == null && drill == null && in < 8 && d.thought[0] == 0 && d.phase != Duel.OVER; }
    private void names(float dt) {
        if (hint()) { String n = "Tap to parry"; Coach.words(this, s, n, Math.min(1, in / 0.5f), INK); return; }
        if (two || line || drill != null || in > 3.2f || coach != null || d.phase == Duel.OVER) return; float t = in < 2.4f ? ease((in - 0.2f) / 0.9f) : 1 - ease((in - 2.4f) / 0.7f); t *= ease((d.gap() - 2.3f) / 0.5f); if (t <= 0.02f) return; String n = Rival.ALL[rival].name; Coach.card(s, s.cx, 1.50f + 1.4f * (1 - t), 0.24f, n, looks[1].color, Math.max(0.9f, d.gap() - 1.2f));
    }

    // ---- Signs: small shapes of wire that can be tapped ---------------------------------------------------------------
    private static final int NONE = 0, TIPS = 12, SCHOOLS = 13, CARDS = 20, PLAY = 1, BACK = 2, AGAIN = 3, MAP = 4, MASKS = 5, SPEAK = 6, NOTE = 7, PAIR = 8, STOP = 9, LINE = 10, TEACH = 11;
    private final float[][] signs = new float[24][]; private int signCount; private int pressed = -1; private float pressT;
    private void clearSigns() { signCount = 0; }
    /** Hangs a sign with its middle at (x, y); size is its half height. */
    private void sign(int what, float x, float y, float size) {
        float z = 0.16f; if (signCount < signs.length) signs[signCount++] = new float[]{what, x, y, z, size}; Wire v = s.hang; v.warp = null; v.sides = 7; v.sub = 3; boolean down = pressed == what; float k = size * (down ? 0.88f : 1), t = 0.013f + 0.006f * Math.min(1, size * 2); boolean off = what == SPEAK && !save.sound || what == NOTE && !save.music || what == TIPS && !save.coach; v.color(what == PLAY || what == AGAIN ? RED : what == TEACH || what == TIPS || what == SCHOOLS ? 0x6a4a9a : INK, 0.6f);
        // A bent hook holds each of them.
        v.begin(t * 0.6f); v.p(x, y + k * 1.12f, z); v.p(x + 0.02f, y + k * 1.12f + 0.06f, z); v.p(x, y + k * 1.12f + 0.10f, z); v.p(x - 0.02f, y + k * 1.12f + 0.08f, z); v.end(false); v.ring(x, y, z, k * 1.10f, t * 0.8f, 0, 0);
        switch (what) {
            case PLAY: swords(v, x, y, z, k, t); break;
            case BACK: v.begin(t); v.p(x + k * 0.5f, y + k * 0.05f, z); v.p(x, y + k * 0.02f, z); v.p(x - k * 0.55f, y, z); v.end(false); v.begin(t); v.p(x - k * 0.15f, y + k * 0.42f, z); v.p(x - k * 0.58f, y, z); v.p(x - k * 0.15f, y - k * 0.42f, z); v.sharp(); break;
            case AGAIN: v.begin(t); for (int i = 0; i <= 9; i++) { float a = 1.1f + i * 0.58f; v.p(x + (float) Math.cos(a) * k * 0.55f, y + (float) Math.sin(a) * k * 0.55f, z); } v.end(false); v.begin(t); v.p(x + k * 0.02f, y + k * 0.86f, z); v.p(x + k * 0.33f, y + k * 0.50f, z); v.p(x - k * 0.08f, y + k * 0.26f, z); v.sharp(); break;
            case MAP: v.begin(t); for (int i = 0; i <= 12; i++) v.p(x - k * 0.72f + k * 0.12f * i, y + k * 0.22f * (float) Math.sin(i * 0.9f), z); v.end(false); for (int i = 0; i < 3; i++) { v.color(i == 0 ? RED : INK, 0.6f); v.bead(x - k * 0.5f + k * 0.5f * i, y + k * (0.30f - 0.24f * i % 0.5f), z + 0.02f, k * 0.13f); } break;
            case MASKS: v.begin(t); for (int i = 0; i < 10; i++) { float a = i * 0.6283f; v.p(x + (float) Math.cos(a) * k * 0.46f, y + (float) Math.sin(a) * k * 0.64f, z); } v.end(true); for (int i = -1; i <= 1; i++) { v.begin(t * 0.6f); v.p(x - k * 0.44f, y + i * k * 0.28f, z); v.p(x, y + i * k * 0.28f - k * 0.05f, z + 0.03f); v.p(x + k * 0.44f, y + i * k * 0.28f, z); v.end(false); v.begin(t * 0.6f); v.p(x + i * k * 0.22f, y + k * 0.58f, z); v.p(x + i * k * 0.27f, y, z + 0.03f); v.p(x + i * k * 0.22f, y - k * 0.58f, z); v.end(false); } break;
            case SPEAK: v.begin(t); v.p(x - k * 0.55f, y + k * 0.18f, z); v.p(x - k * 0.28f, y + k * 0.18f, z); v.p(x, y + k * 0.48f, z); v.p(x, y - k * 0.48f, z); v.p(x - k * 0.28f, y - k * 0.18f, z); v.p(x - k * 0.55f, y - k * 0.18f, z); v.p(x - k * 0.55f, y + k * 0.18f, z); v.sharp(); if (!off) for (int i = 1; i < 3; i++) { v.begin(t * 0.8f); for (int q = -2; q <= 2; q++) v.p(x + k * 0.04f + (float) Math.cos(q * 0.42f) * k * 0.27f * i, y + (float) Math.sin(q * 0.42f) * k * 0.30f * i, z); v.end(false); } break;
            case NOTE: v.bead(x - k * 0.30f, y - k * 0.38f, z, k * 0.17f); v.bead(x + k * 0.34f, y - k * 0.26f, z, k * 0.17f); v.begin(t); v.p(x - k * 0.14f, y - k * 0.38f, z); v.p(x - k * 0.14f, y + k * 0.42f, z); v.p(x + k * 0.50f, y + k * 0.55f, z); v.p(x + k * 0.50f, y - k * 0.26f, z); v.sharp(); break;
            case PAIR: for (int i = -1; i <= 1; i += 2) { v.color(i < 0 ? RED : TEAL, 0.6f); v.ring(x + i * k * 0.36f, y + k * 0.34f, z, k * 0.20f, t, 0, 0); v.begin(t); v.p(x + i * k * 0.36f, y + k * 0.12f, z); v.p(x + i * k * 0.36f, y - k * 0.22f, z); v.p(x + i * k * 0.55f, y - k * 0.62f, z); v.end(false); v.begin(t); v.p(x + i * k * 0.36f, y - k * 0.22f, z); v.p(x + i * k * 0.14f, y - k * 0.66f, z); v.end(false); v.begin(t * 0.8f); v.p(x + i * k * 0.36f, y + k * 0.02f, z); v.p(x - i * k * 0.14f, y + k * (0.02f - i * 0.10f), z); v.end(false); } break;
            case STOP: for (int i = -1; i <= 1; i += 2) { v.begin(t * 1.3f); v.p(x + i * k * 0.24f, y + k * 0.42f, z); v.p(x + i * k * 0.24f, y - k * 0.42f, z); v.end(false); } break;
            case TEACH: case TIPS: case SCHOOLS: s.add(master(), x - 0.02f * k, y, z, k * 4.2f); break;
            case LINE: for (int i = 0; i < 3; i++) { v.color(i == 0 ? RED : INK, 0.6f); v.ring(x - k * 0.5f + k * 0.5f * i, y + k * 0.30f, z, k * 0.15f, t * 0.8f, 0, 0); v.begin(t * 0.8f); v.p(x - k * 0.5f + k * 0.5f * i, y + k * 0.13f, z); v.p(x - k * 0.5f + k * 0.5f * i, y - k * 0.50f, z); v.end(false); } break;
            default:
        }
        if (off) { float f = what == TIPS ? 0.22f : 0.03f; v.color(RED, 0.6f); v.begin(t * 1.1f); v.p(x - k * 0.7f, y - k * 0.7f, z + f); v.p(x + k * 0.7f, y + k * 0.7f, z + f); v.end(false); }
    }
    /** The coach's head, small, on every sign that leads to a lesson. */
    private Wire master() {
        if (master != null) return master; Wire v = master = new Wire(); Look l = Drill.look(); v.sides = 6; v.sub = 3; v.color(l.metal, l.polish); Face.bend(v, new Face.Put() { public void p(Wire w, float x, float y, float z) { w.p(-x, y, z); } public void bead(Wire w, float x, float y, float z, float r) { w.bead(-x, y, z, r); } }, l, 0.4f, 1, 0.014f); return v;
    }
    private void swords(Wire v, float x, float y, float z, float k, float t) { for (int i = -1; i <= 1; i += 2) { v.color(i < 0 ? RED : INK, 0.7f); v.begin(t); v.p(x + i * k * 0.72f, y + k * 0.62f, z + i * 0.012f); v.p(x - i * k * 0.60f, y - k * 0.55f, z + i * 0.012f); v.end(false); v.begin(t * 1.1f); v.p(x - i * k * 0.52f, y - k * 0.18f, z + i * 0.012f); v.p(x - i * k * 0.36f, y - k * 0.34f, z + i * 0.012f); v.p(x - i * k * 0.14f, y - k * 0.52f, z + i * 0.012f); v.end(false); } }
    private int signAt(float px, float py) { int best = -1; float near = 1e9f; for (int i = 0; i < signCount; i++) { float[] g = signs[i], c = s.see(g[1], g[2], g[3]), e = s.see(g[1] + g[4] * 1.1f, g[2], g[3]); float r = Math.max(e[0] - c[0], 26 * dp) + 10 * dp, q = (float) Math.hypot(px - c[0], py - c[1]); if (q < r && q < near) { near = q; best = i; } } return best < 0 ? NONE : (int) signs[best][0]; }
    /** The wall's place under a part of the screen: 0 to 1 across and up. */
    private float wx(float a) { return s.cx + (a - 0.5f) * s.wide * 0.98f; }
    private float wy(float a) { return s.cy + (a - 0.5f) * s.tall() * 0.98f; }
    private float edgeL() { return s.cx - s.wide / 2 + safeL / w * s.wide; } private float edgeR() { return s.cx + s.wide / 2 - safeR / w * s.wide; }
    private void corner(float dt) { clearSigns(); sign(STOP, edgeL() + 0.34f, s.cy + s.tall() / 2 - 0.36f, 0.13f); }
    private void pauseSign() { clearSigns(); float k = 0.30f, y = Math.max(2.28f, s.cy + s.tall() / 2 - 0.80f); sign(BACK, s.cx - 1.25f, y, k * 0.9f); sign(PLAY, s.cx, y, k * 1.3f); sign(SPEAK, s.cx + 1.10f, y, k * 0.75f); sign(NOTE, s.cx + 1.75f, y, k * 0.75f); if (!two) { sign(TIPS, s.cx + 2.45f, y, k * 0.75f); label(tips(), s.cx + 2.45f, y - 0.42f); } }
    private void endSigns(float dt) {
        clearSigns(); if (!two && !line && !lesson()) tallies(); if (over < 0.8f) return; float a = 1 - ease((over - 0.8f) / 0.4f), y = 1.25f + a * 2; if (line && lives > 0) { if (over > 1.6f) onward(); return; } if (line) { s.over.warp = null; Coach.print(s, s.over, s.cx - 0.10f, s.cy + s.tall() / 2 - 0.62f + a, 0.80f, 0.22f, run > 0 ? run + " in a row.  Best " + save.best : "Best " + save.best, GOLD, s.wide * 0.55f); sign(AGAIN, s.cx, y, 0.30f); sign(BACK, edgeL() + 0.38f, s.cy + s.tall() / 2 - 0.40f + a, 0.16f); return; }
        // The coach's word: what would have helped, or whether the win was earned.
        if (!two && !line && !lesson() && save.coach) { String n = null; if (!won) n = advice < 0 ? null : advice == Drill.WHEN && rival >= 10 ? "Flick back or parry" /* Too quick by now for a mere step. */ : Drill.advice(advice); else { int all = 0, good = 0; for (int i = 0; i < Duel.WHYS; i++) { all += tally[0][i]; if (Why.earned(i)) good += tally[0][i]; } n = good * 2 >= all ? "Well fenced!" : "Good! Now look for gold"; } if (n != null) Coach.words(this, s, n, ease((over - 0.8f) / 0.9f), rival / 5 == 4 ? 0xb79be6 : 0x6a4a9a, won ? 0.30f : -0.35f); }
        if (fresh && prizeT >= 0) { prizeT += dt; float q = 0.6f; Wire v = s.hang; item(v, Gear.PRIZE[rival], Gear.which(rival), s.cx, y + 0.18f, 0.3f, 1.25f, GOLD, 0.5f * (float) Math.sin(time * 1.6f)); v.color(INK, 0.6f); v.begin(0.007f); v.p(s.cx, y + 0.42f, 0.3f); v.p(s.cx, y + 2, 0.3f); v.end(false); return; }
        if (lesson()) { String n = moves ? coach.speaks() ? "Later, then!" : "Well done!" : drill.done() ? drill.idea() : "Later, then!"; Coach.words(this, s, n, ease((over - 0.8f) / 0.9f), looks[1].color); }
        // After a loss, the lesson that would have helped.
        if (school) sign(AGAIN, s.cx, y, 0.30f); else if (won || two) sign(two ? AGAIN : PLAY, s.cx, y, 0.30f); else { boolean teach = advice >= 0 && advice != Drill.ROOM; sign(AGAIN, s.cx - (teach ? 0.36f : 0), y, 0.30f); if (teach) sign(TEACH, s.cx + 0.42f, y, 0.30f); } sign(BACK, edgeL() + 0.38f, s.cy + s.tall() / 2 - 0.40f + a, 0.16f);
    }

    private static int pale(int c) { return ((c >> 16 & 255) + 0xf4) / 2 << 16 | ((c >> 8 & 255) + 0xea) / 2 << 8 | ((c & 255) + 0xd2) / 2; }
    /** How the fight was decided, below the shelf: for each side, its rings sorted by what earned them. */
    private void tallies() {
        Wire v = s.over; v.warp = null; float z = Stage.DEEP + 0.02f, mid = s.cx; String name = Rival.ALL[rival].name;
        for (int side = 0; side < 2; side++) { int[] n = tally[side].clone(); int rows = 0; for (int q : n) if (q > 0) rows++; float each = Math.min(0.235f, 0.64f / Math.max(1, rows)), k = each * 0.76f, y = -0.13f - 0.10f - each * 0.80f, gap = k * 0.62f;
            for (int row = 0; row < rows; row++) { int w = -1; for (int i = 0; i < n.length; i++) if (n[i] > 0 && (w < 0 || n[i] > n[w])) w = i; float show = ease((over - 0.45f - row * 0.22f) / 0.5f), x = mid + (side == 0 ? -s.wide * 0.40f : s.wide * 0.05f);
                if (show > 0) { boolean gold = side == 0 && Why.earned(w); if (gold) v.color(0xffb01e, 2); else v.color(side == 0 ? RED : pale(looks[1].color), 0.6f); v.sides = 6; v.sub = 3; for (int i = 0; i < n[w]; i++) v.ring(x + gap * (4.5f - i), y + k * 0.28f, z, k * 0.25f * show, k * (gold ? 0.095f : 0.060f), 0, 0); v.color(0xf4ead2, 0.5f); s.print.write(v, Why.words(w, side, name), x + gap * 5.3f, y, z, k, k * 0.082f, show); }
                n[w] = 0; y -= each; } }
    }

    // ---- Home ---------------------------------------------------------------------------------------------------------
    private void homeFrame(float dt) {
        s.wide = Math.max(6.0f, 3.45f * w / h); s.cx = 0; s.cy = 0.33f + s.tall() * 0.285f; s.left = -3.0f; s.right = 3.0f; drift(Math.min(5, save.won / 5), dt); s.pool = 0; s.begin(); props(Math.min(5, save.won / 5), (float) Math.sin(time * 0.4f) * 2); poseT += dt; poser.t += dt; idle(0, -1.72f, dt); idle(1, 1.72f, dt); body[0].bend(s.live); body[1].bend(s.live);
        float top = s.cy + s.tall() / 2, k = Math.min(0.66f, (s.wide - 0.5f) * 0.100f), tw = s.letters.width("Fencing in Style", k); if (title == null) { title = new Wire(); title.color(RED, 0.65f); s.letters.write(title, "Fencing in Style", 0, 0, 0, 1, 0.034f, 1); } s.add(title, -tw / 2, top - k * 1.22f + 1.2f * drop(in) * (in < 1.4f ? 1 : 0), 0.16f, k);
        clearSigns(); float y = 1.12f; sign(PLAY, 0, y, 0.36f); float yy = 0.42f; sign(MAP, -0.75f, yy, 0.155f); sign(SCHOOLS, -0.25f, yy - 0.05f, 0.155f); sign(MASKS, 0.25f, yy - 0.05f, 0.155f); sign(PAIR, 0.75f, yy, 0.155f); String[] n = {"Road", "Coach", "Gear", "Two"}; for (int i = 0; i < 4; i++) Coach.card(s, -0.75f + 0.5f * i, 0.10f, 0.098f, n[i], INK, 1); float cy = Math.max(1.55f, top - 0.95f); cy = 1.28f; sign(SPEAK, edgeR() - 0.42f, cy, 0.125f); sign(NOTE, edgeR() - 0.42f, cy - 0.44f, 0.125f); if (save.won >= 5) sign(LINE, edgeL() + 0.42f, cy, 0.15f);
    }
    /** Stands at ease and now and then tries a pose. */
    private void idle(int k, float at, float dt) {
        Fencer f = k == 0 ? poser : poser2; f.kit = k == 0 ? Gear.kit(save.wear) : new Kit(); if (in < 0.05f || Math.abs(f.x - at) > 0.6f) f.x = f.want = at; float c = (time + k * 3.7f) % 9; f.x += (at + 0.05f * (float) Math.sin(time * 0.7f + k * 2) - f.x) * Math.min(1, dt * 2); body[k].masked = c > 5.6f && c < 8.2f; body[k].rest = true; body[k].mood = k == 0 ? 0.35f : -0.1f + 0.4f * (float) Math.sin(time * 0.5f); body[k].follow(f, k == 0 ? at + 3.4f : at - 3.4f, dt, 0); body[k].landed = 0;
    }

    // ---- The road: every rival hangs on one long wire ------------------------------------------------------------------
    private void roadFrame(float dt) {
        s.wide = Math.max(5.6f, 2.85f * w / h); s.cy = 0.36f + s.tall() * 0.29f; int last = Save.ROAD - 1; if (!dragging) { if (roadGoal >= 0) { road += (roadGoal - road) * Math.min(1, dt * 7); } else { road += roadV * dt; roadV *= Math.max(0, 1 - 2.6f * dt); } road = Math.max(0, Math.min(last * GAP, road)); }
        s.cx = road; s.left = -1.6f; s.right = last * GAP + 1.6f; s.winX = road; drift(Math.max(0, Math.min(5, (road / GAP - 2) / 5f + 0.0f)), dt * 9); s.pool = 0; s.begin(); if (stillAt != -2) { s.drop(still); still = null; stillAt = -2; } if (cable == null) cable = cable(); s.add(cable, 0, 0, 0, 1);
        for (int i = 0; i <= last; i++) { float x = i * GAP; if (Math.abs(x - s.cx) > s.wide * 0.62f) continue; boolean beaten = i < save.won, next = i == save.won; int mood = beaten ? 1 : next ? 2 : 3; if (heads[i] == null || headMood[i] != mood) { s.drop(heads[i]); heads[i] = head(i, mood); headMood[i] = mood; }
            float bob = next ? 0.035f * (float) Math.sin(time * 3) : 0; s.add(heads[i], x, hangY(i) + bob, 0.14f, 1); if (beaten) { s.hang.color(RED, 0.6f); s.hang.ring(x + 0.05f, hangY(i) + 0.27f, 0.17f, 0.082f, 0.018f, 0.3f, 0); }
            // The prize stands below; one not yet won is there only as a shadow, but for the next.
            Wire v = beaten || next ? s.hang : s.ghost; item(v, Gear.PRIZE[i], Gear.which(i), x, 0.23f, 0.30f, beaten ? 0.8f : 1.0f, beaten ? RED : GOLD, next ? 0.5f * (float) Math.sin(time * 1.6f) : 0); if (next && waiting() < 0) { s.hang.color(GOLD, 0.8f); s.hang.ring(x, hangY(i) + bob, 0.15f, 0.40f + 0.012f * (float) Math.sin(time * 3), 0.016f, 0, 0); } }
        // Lessons hang between the rivals, each before the one it helps against.
        for (int k = 0; k < Drill.COUNT; k++) if (Drill.BEFORE[k] >= 0 && Drill.BEFORE[k] <= save.won) { float x = drillX(k), y = drillY(k), q = 0.17f; if (Math.abs(x - s.cx) > s.wide * 0.62f) continue; Wire v = s.hang; v.warp = null; v.color(INK, 0.6f); v.begin(0.007f); v.p(x, y + 0.47f, 0.10f); v.p(x + 0.01f, y + 0.33f, 0.13f); v.p(x, y + q, 0.14f); v.end(false); v.color(0x6a4a9a, 0.7f); v.ring(x, y, 0.15f, q, 0.014f, 0, 0); if ((save.known >> k & 1) != 0) { v.color(RED, 0.6f); v.ring(x + 0.02f, y + q + 0.07f, 0.17f, 0.055f, 0.014f, 0.3f, 0); } if (k == waiting()) { v.color(GOLD, 0.8f); v.ring(x, y, 0.16f, 0.235f + 0.010f * (float) Math.sin(time * 3), 0.016f, 0, 0); } s.add(master(), x - 0.005f, y, 0.15f, q * 0.88f * 1.0f / 0.17f); }
        clearSigns(); sign(BACK, edgeL() + 0.36f, s.cy + s.tall() / 2 - 0.36f, 0.15f); sign(MASKS, edgeR() - 0.36f, s.cy + s.tall() / 2 - 0.36f, 0.15f);
    }
    // ---- The school: every lesson, whenever it is wanted, and whether the coach speaks in the fights ----------------------
    private static final String[] TAUGHT = {"Moves", "Step back", "Fake", "Corner", "Parry low", "Parry", "Far or close?"};
    private static final int[] ORDER = {0, 1, 5, 6, 2, 3, 4};
    private void schoolFrame(float dt) {
        s.wide = Math.max(5.6f, 2.85f * w / h); s.cx = 0; s.cy = 0.36f + s.tall() * 0.29f; s.left = -4.2f; s.right = 4.2f; drift(Math.min(5, save.won / 5), dt); s.pool = 0; s.begin(); if (stillAt != -2) { s.drop(still); still = null; stillAt = -2; } clearSigns(); float top = s.cy + s.tall() / 2, l = edgeL(), wd = edgeR() - l;
        sign(BACK, l + 0.36f, top - 0.36f, 0.15f); sign(TIPS, edgeR() - 0.40f, top - 0.36f, 0.17f); float q = 0.17f; s.hang.color(INK, 0.2f); Coach.card(s, edgeR() - 0.72f - s.print.width(tips(), q) / 2 - 0.13f, top - 0.44f, q, tips(), save.coach ? 0x6a4a9a : RED, 3); 
        float fall = 0.6f * drop(in) * (in < 1.4f ? 1 : 0), high = (top - 0.62f - 0.16f) / 2;
        for (int i = 0; i < 7; i++) { int row = i < 4 ? 0 : 1, n = row == 0 ? 4 : 3, k = ORDER[i]; float each = Math.min(1.62f, (wd - 0.3f) / 4), x = s.cx + (l + edgeR()) / 2 - s.cx + (i - (row == 0 ? 0 : 4) - (n - 1) / 2f) * each, y = top - 0.62f - high * (row + 0.5f) + fall; lessonCard(k, x, y, each - 0.14f, high - 0.14f); }
    }
    private String tips() { return save.coach ? "Coach on" : "Coach off"; }
    private void label(String t, float x, float y) { Coach.card(s, x, y, 0.13f, t, 0x6a4a9a, 2); }
    /** A lesson's card: a picture of its idea, its name, and a red ring once it has been learnt. */
    private void lessonCard(int k, float x, float y, float wide, float high) {
        int id = CARDS + k; boolean down = pressed == id; if (signCount < signs.length) signs[signCount++] = new float[]{id, x, y, 0.16f, 0.42f}; Wire v = s.hang; v.warp = null; float a = wide / 2 * (down ? 0.96f : 1), b = high / 2 * (down ? 0.96f : 1), z = 0.11f; v.color(Coach.PAPER, 0); v.card(x - a, y - b, x + a, y + b, z);
        v.sides = 6; v.sub = 3; v.color(0x6a4a9a, 0.6f); v.begin(0.014f); v.p(x - a, y - b, z); v.p(x + a, y - b, z); v.p(x + a, y + b, z); v.p(x - a, y + b, z); v.p(x - a, y - b, z); v.sharp(); v.color(INK, 0.6f); for (int i = -1; i <= 1; i += 2) { v.begin(0.007f); v.p(x + i * a * 0.7f, y + b - 0.02f, z + 0.02f); v.p(x + i * a * 0.7f + 0.015f, y + b + 0.05f, z); v.p(x + i * a * 0.7f, y + b + 0.10f, z - 0.02f); v.end(false); }
        String t = TAUGHT[k]; float q = Math.min(0.128f, (wide - 0.12f) / s.print.width(t, 1)); v.color(0x1d1a18, 0); s.print.write(v, t, x - s.print.width(t, q) / 2, y - b + 0.075f, z + 0.012f, q, q * 0.066f, 1); float u = Math.min((high - 0.30f) / 1.75f, (wide - 0.10f) / (k == 6 ? 4.3f : 3.6f)); picture(v, k, x, y + b - 0.05f - 0.80f * u, z + 0.02f, u);
        if ((save.known >> (k == 0 ? 30 : k - 1) & 1) != 0) { v.color(RED, 0.6f); v.ring(x + a - 0.12f, y + b - 0.12f, z + 0.03f, 0.055f, 0.014f, 0, 0); }
    }
    private static final int VIOLET = 0x6a4a9a;
    /** Two figures of a few strokes: red is the player, violet the other, whose blade is gold when it is away. */
    private void picture(Wire v, int k, float x, float y, float z, float u) {
        v.sides = 6; v.sub = 3; float me = -0.95f, it = 0.95f, mine = 0.55f, its = 0.55f, up = 0, high = 0; boolean gold = false; int arrow = 0;
        switch (k) { case 0: arrow = 2; break; case 1: me = -1.35f; it = 0.55f; its = 0.95f; gold = true; arrow = -1; break; case 2: arrow = 3; gold = true; high = 0.5f; break; case 3: me = -0.40f; it = 0.85f; its = 0.4f; arrow = 1; break; case 4: up = -0.35f; high = -0.3f; its = 0.9f; it = 0.95f; break; case 5: up = 0.42f; high = 0.42f; its = 0.85f; gold = true; break; default: }
        if (k == 6) { stick(v, x - 1.45f * u, y, z, u * 0.85f, 1, 0.4f, 0, RED); stick(v, x + 0.05f * u, y, z, u * 0.85f, -1, 0.5f, 0, VIOLET); stick(v, x + 0.85f * u, y, z, u * 0.85f, 1, 0.2f, 0.5f, RED); stick(v, x + 1.65f * u, y, z, u * 0.85f, -1, 0.3f, 0, VIOLET); v.color(INK, 0.3f); v.begin(0.008f); v.p(x + 0.42f * u, y - 0.75f * u, z); v.p(x + 0.42f * u, y + 0.75f * u, z); v.end(false); return; }
        stick(v, x + me * u, y, z, u, 1, mine, up, RED); stick(v, x + it * u, y, z, u, -1, its, high, VIOLET); if (gold) { v.color(0xffb01e, 2); v.begin(0.013f); v.p(x + (it - 0.32f) * u, y + 0.18f * u, z + 0.01f); v.p(x + (it - 0.32f - its) * u, y + (0.18f + high) * u, z + 0.01f); v.end(false); }
        if (k == 3) { v.color(INK, 0.4f); v.begin(0.016f); v.p(x + 1.32f * u, y - 0.8f * u, z); v.p(x + 1.32f * u, y + 0.75f * u, z); v.end(false); }
        if (arrow != 0) { v.color(RED, 0.5f); float ay = y - 0.93f * u, ax = x + me * u, len = 0.42f * u; if (arrow == 3) { v.begin(0.010f); v.p(ax - len, ay, z); v.p(ax + len * 1.4f, ay + 0.06f * u, z); v.p(ax + len * 0.2f, ay + 0.16f * u, z); v.end(false); } else for (int i = arrow == 2 ? -1 : arrow; i <= (arrow == 2 ? 1 : arrow); i += 2) { v.begin(0.010f); v.p(ax, ay, z); v.p(ax + i * len, ay, z); v.end(false); v.begin(0.010f); v.p(ax + i * (len - 0.14f * u), ay + 0.12f * u, z); v.p(ax + i * len, ay, z); v.p(ax + i * (len - 0.14f * u), ay - 0.12f * u, z); v.sharp(); } }
    }
    private void stick(Wire v, float x, float y, float z, float u, int dir, float blade, float up, int color) {
        v.color(color, 0.3f); v.ring(x, y + 0.62f * u, z, 0.17f * u, 0.011f, 0, 0); v.begin(0.013f); v.p(x, y + 0.42f * u, z); v.p(x, y - 0.15f * u, z); v.end(false); for (int i = -1; i <= 1; i += 2) { v.begin(0.012f); v.p(x, y - 0.15f * u, z); v.p(x + i * 0.26f * u, y - 0.42f * u, z); v.p(x + i * 0.32f * u, y - 0.80f * u, z); v.end(false); }
        v.begin(0.011f); v.p(x, y + 0.28f * u, z); v.p(x + dir * 0.32f * u, y + 0.18f * u, z); v.end(false); v.color(0x4a4640, 0.5f); v.begin(0.009f); v.p(x + dir * 0.32f * u, y + 0.18f * u, z); v.p(x + dir * (0.32f + blade) * u, y + (0.18f + up) * u, z); v.end(false);
    }
    private float drillX(int k) { return (Drill.BEFORE[k] - 0.5f) * GAP; }
    private float drillY(int k) { int i = Drill.BEFORE[k]; return (hangY(i - 1) + hangY(i)) / 2 + 0.02f; }
    private float hangY(int i) { return 1.38f + 0.10f * (float) Math.sin(i * 1.9f); }
    private Wire cable() { Wire v = new Wire(); v.color(INK, 0.6f); v.sides = 6; v.sub = 3; v.begin(0.012f); for (int i = -2; i <= Save.ROAD + 1; i++) { float x = i * GAP, y = hangY(i) + 0.40f; v.p(x - GAP * 0.5f, y + 0.12f, 0.08f); v.p(x - GAP * 0.25f, y + 0.09f, 0.09f); v.p(x - 0.10f, y + 0.02f, 0.10f); v.p(x + 0.04f, y - 0.05f, 0.13f); v.p(x + 0.05f, y + 0.05f, 0.13f); v.p(x - 0.05f, y + 0.05f, 0.10f); v.p(x + 0.10f, y + 0.02f, 0.09f); } v.end(false); return v; }
    private Wire head(int i, int mood) {
        final Look l = Cast.look(i); Wire v = new Wire(); v.sides = 6; if (mood == 3) l.polish = 0.3f; v.color(l.color, l.polish); final float k = 1.55f; float R = 0.017f; Look c = l; int metal = l.metal; l.metal = mood == 3 ? 0x6b625a : metal; if (mood == 3) l.color = 0x6b625a;
        v.color(l.metal, l.polish); Face.bend(v, new Face.Put() { public void p(Wire w, float x, float y, float z) { w.p(-x * k, y * k, z * k); } public void bead(Wire w, float x, float y, float z, float r) { w.bead(-x * k, y * k, z * k, r); } }, l, mood == 1 ? 0.5f : mood == 2 ? 0.0f : -0.2f, 1, R);
        v.color(INK, 0.6f); v.begin(0.007f); v.p(0.05f, 0.40f, 0.01f); v.p(0.045f, 0.28f, 0.01f); v.p(0.02f, 0.19f, 0.01f); v.end(false); v.color(l.color, 0.6f); v.wrap(0.10f, -0.20f, 0, -0.03f, -0.21f, 0, 0.055f, R, 4); String n = Rival.ALL[i].name; Coach.print(s, v, 0, -0.56f, 0.02f, 0.15f, n, l.color, 1.1f); return v;
    }

    // ---- The rack: what has been won, and what is worn -----------------------------------------------------------------
    private static final int COLS = 7;
    private float cellX(int kind, int i) { return -0.55f + i * Math.min(0.46f, (edgeR() - 0.28f + 0.55f) / 7); } private float cellY(int kind) { float top = s.cy + s.tall() / 2; float room = top - 0.26f; return room - (kind + 0.5f) * (room - 0.10f) / 5f; }
    private void rackFrame(float dt) {
        s.wide = Math.max(5.6f, 2.85f * w / h); s.cx = 0.25f; s.cy = 0.36f + s.tall() * 0.29f; s.left = -3.2f; s.right = 3.6f; drift(Math.min(5, save.won / 5), dt); s.begin(); if (stillAt != -2) { s.drop(still); still = null; stillAt = -2; } poseT += dt;
        // The figure tries what it wears: a lunge, then a parry, then rest.
        Fencer f = poser; f.kit = Gear.kit(save.wear); float at = -2.0f; f.x = f.want = at; f.t += dt; f.sinceHit += dt; float c = poseT % 5.2f; int act = c < 1.0f ? Fencer.GUARD : c < 1.0f + f.kit.wind ? Fencer.WIND : c < 1.5f + f.kit.wind ? Fencer.THRUST : c < 2.4f ? Fencer.RECOVER : c < 3.0f ? Fencer.GUARD : c < 3.0f + f.kit.cover + f.kit.stray ? Fencer.PARRY : Fencer.GUARD; if (act != f.act) { f.act = act; f.t = 0; f.wind = f.kit.wind; f.far = 0.42f; f.fast = 0.16f; if (act == Fencer.PARRY) sound.swish(-0.3f, 0.6f); } f.out = act == Fencer.THRUST ? 0.42f * ease(f.t / 0.16f) : act == Fencer.RECOVER ? Math.max(0, f.out - dt * 1.4f) : 0;
        mine(); body[0].masked = c > 0.4f && c < 4.3f; body[0].mood = 0.5f; body[0].follow(f, 3, dt, 0); body[0].landed = 0; body[0].bend(s.live); Wire v = s.hang;
        for (int k = 0; k < Gear.KINDS; k++) { int own = Gear.owned(k, save.won), all = Gear.all(k); float y = cellY(k); v.color(INK, 0.5f); v.begin(0.008f); v.p(cellX(k, 0) - 0.22f, y + 0.19f, 0.06f); v.p(cellX(k, all - 1) + 0.22f, y + 0.19f, 0.06f); v.end(false);
            for (int i = 0; i < all; i++) { boolean have = i < own, on = save.wear[k] == i, news = shown >= 0 && Gear.PRIZE[shown] == k && Gear.which(shown) == i; float x = cellX(k, i); item(have ? v : s.ghost, k, i, x, y, 0.16f, on ? 0.84f : 0.76f, RED, news ? 0.7f * (float) Math.sin(time * 4) : 0); if (on) { v.color(GOLD, 0.8f); v.ring(x, y, 0.10f, 0.215f, 0.013f, 0, 0); } else if (news) { v.color(GOLD, 0.8f); v.ring(x, y, 0.10f, 0.20f + 0.015f * (float) Math.sin(time * 5), 0.008f, 0, 0); } } }
        // Three wires with beads: reach, quickness, parry.
        int[] m = Gear.measures(save.wear); for (int k = 0; k < 3; k++) { float y = s.cy + s.tall() / 2 - 0.30f - k * 0.155f, x = edgeL() + 0.93f; v.color(INK, 0.6f); v.begin(0.006f); v.p(x, y, 0.12f); v.p(x + 0.60f, y, 0.12f); v.end(false); icon(v, k, x - 0.17f, y); v.color(RED, 0.6f); int n = Math.max(1, Math.min(7, m[k])); for (int i = 0; i < n; i++) v.bead(x + 0.05f + i * 0.083f, y, 0.12f, 0.034f); }
        clearSigns(); sign(BACK, edgeL() + 0.32f, s.cy + s.tall() / 2 - 0.36f, 0.15f); sign(PLAY, edgeR() - 0.32f, 0.30f, 0.17f);
    }
    /** Reach: a long blade. Quickness: an arrow head with lines. Parry: a guard with a blade across. */
    private void icon(Wire v, int k, float x, float y) { float z = 0.12f; v.color(INK, 0.6f); v.sub = 2; if (k == 0) { v.begin(0.008f); v.p(x - 0.11f, y, z); v.p(x + 0.10f, y, z); v.end(false); v.ring(x - 0.06f, y, z, 0.035f, 0.008f, 1.1f, 0); } else if (k == 1) { for (int i = 0; i < 2; i++) { v.begin(0.009f); v.p(x - 0.06f + i * 0.07f, y + 0.055f, z); v.p(x + 0.01f + i * 0.07f, y, z); v.p(x - 0.06f + i * 0.07f, y - 0.055f, z); v.sharp(); } } else { v.ring(x, y, z, 0.055f, 0.009f, 0, 0); v.begin(0.008f); v.p(x - 0.085f, y - 0.06f, z); v.p(x + 0.085f, y + 0.06f, z); v.end(false); } v.sub = 3; }
    /** A thing on its own, about 0.35 high at size 1. */
    private void item(Wire v, int kind, int which, float x, float y, float z, float k, int color, float turn) {
        v.warp = null; v.sides = 6; v.sub = 3; float ct = (float) Math.cos(turn), st = (float) Math.sin(turn); Thing.bend(v, kind, which, x, y, z, k, color, ct, st);
    }

    // ---- Fingers ------------------------------------------------------------------------------------------------------
    /** One finger in a fight: still at first, then a drag, or a flick once it is quick enough. */
    private final class Finger {
        boolean on, moved, spent, parried; int id = -1, who; float x0, y0, x, y, far; double t0; final float[] px = new float[12], py = new float[12]; final double[] pt = new double[12]; int n;
        Fencer me() { return d.f[who]; } float dir() { return who == 0 ? 1 : -1; }
        void put(double t) { if (n == px.length) { System.arraycopy(px, 1, px, 0, n - 1); System.arraycopy(py, 1, py, 0, n - 1); System.arraycopy(pt, 1, pt, 0, n - 1); n--; } px[n] = x; py[n] = y; pt[n++] = t; }
        void down(int id, float x, float y, double t) {
            on = true; this.id = id; this.x = x0 = x; this.y = y0 = y; t0 = t; moved = spent = parried = false; far = 0; n = 0; put(t); who = two && x > w / 2f ? 1 : 0; now = t; if (again.on) { again.stop(body); on = false; return; } if (d.phase == Duel.POINT) d.hurry(); if (d.phase != Duel.FIGHT) return;
            // Straight after a parry any touch is the answer.
            if (me().chance > 0 && me().act != Fencer.WIND) { if (me().lunge(Fencer.HIGH, false)) { spent = true; return; } } me().touched = true;
        }
        double now;
        void move(float nx, float ny, double t) {
            float ox = x; x = nx; y = ny; put(t); now = t; if (d.phase != Duel.FIGHT) { return; } Fencer f = me(); float dx = (x - x0) * dir() / dp, dy = (y0 - y) / dp, dist = (float) Math.hypot(dx, dy);
            if (!moved && dist > 9) { moved = true; f.touched = false; if (parried) { /* A held parry goes on while the feet move. */ } }
            // How fast over the last few hundredths of a second.
            int i = n - 1; while (i > 0 && t - pt[i - 1] < 0.055) i--; if (i > 0 && t - pt[i] < 0.02) i--; float vx = 0, vy = 0, len = 0; double span = t - pt[i]; if (span > 0.004) { float ax = (x - px[i]) * dir() / dp, ay = (py[i] - y) / dp; vx = (float) (ax / span); vy = (float) (ay / span); len = (float) Math.hypot(ax, ay); } float v = (float) Math.hypot(vx, vy);
            if (!spent && len > 20 && v > (t - t0 > 0.25 ? 800 : 560)) {
                float a = (float) Math.toDegrees(Math.atan2(vy, vx)); boolean did = false;
                if (a > -28 && a < 62) did = f.lunge(Fencer.HIGH, false); else if (a <= -28 && a > -66) did = f.lunge(Fencer.LOW, false); else if (a <= -66 && a > -125) { did = f.parry(Fencer.LOW, (float) Math.min(0.1, t - t0)); if (!did && f.act == Fencer.PARRY) { f.turn(Fencer.LOW); did = true; } } else if (a >= 62 && a < 125) did = f.parry(Fencer.HIGH); else if (v > 950) did = f.hop();
                if (did || a > -28 && a < 62) { spent = true; far = x * dir(); if (!did) queue = t; queued = Fencer.HIGH; f.touched = false; return; }
            }
            if (spent) { if (f.riposte && dist > 14) f.aim(Math.toDegrees(Math.atan2(dy, dx)) < -28 ? Fencer.LOW : Fencer.HIGH); far = Math.max(far, x * dir()); if (far - x * dir() > 16 * dp && f.act == Fencer.WIND) { if (f.feint()) queue = -1; } if (f.act == Fencer.GUARD && t - t0 > 0.35 && v < 420) { spent = false; moved = true; t0 = t - 0.26; } return; }
            if (moved) { float step = (x - ox) * s.wide / w * 1.7f; f.want = Math.max(f.x - 0.75f, Math.min(f.x + 0.75f, f.want + step)); }
        }
        double queue = -1; int queued;
        /** A finger that rests without moving is a parry too, from the moment it came down. */
        void hold() {
            if (d == null || d.phase != Duel.FIGHT) { if (on && d != null) d.f[who].touched = false; return; } if (queue >= 0) { if (now - queue > 0.22 || me().act == Fencer.WIND) queue = -1; else if (me().lunge(queued, false)) queue = -1; }
            if (!on || moved || spent || parried) return; double age = clockNow - t0; if (age > 0.085) { parried = me().parry(Fencer.HIGH, (float) age); if (parried || age > 0.25) { me().touched = false; parried = true; } }
        }
        void up(double t) {
            on = false; Fencer f = me(); f.touched = false; if (d.phase != Duel.FIGHT) return; if (!moved && !spent && !parried && t - t0 < 0.30) f.parry(Fencer.HIGH, (float) (t - t0)); else if (moved && !spent) f.want = f.x + f.v * 0.07f;
        }
    }
    private final Finger[] fingers = {new Finger(), new Finger(), new Finger(), new Finger()}; private double clockNow; private float menuX, menuX0, menuY0, menuV; private double menuT; private int menuId = -1; private boolean menuMoved;
    /** Follows the time of the fingers between their messages. */
    public synchronized void clock(double now) { clockNow = now; for (Finger f : fingers) f.now = Math.max(f.now, now); }

    public synchronized void touch(int kind, int id, float x, float y, double t) {
        clockNow = Math.max(clockNow, t); if (!ready) return; boolean fight = screen == FIGHT && !paused && d.phase != Duel.OVER;
        if (kind == DOWN) {
            if (fight && signAt(x, y) == STOP && x < w * 0.2f) { pressed = STOP; menuId = id; return; }
            if (fight) { for (Finger f : fingers) if (!f.on) { f.down(id, x, y, t); break; } return; }
            if (menuId >= 0) return; menuId = id; menuX = menuX0 = x; menuY0 = y; menuT = t; menuMoved = false; menuV = 0; pressed = signAt(x, y); if (pressed == NONE) pressed = -1; if (screen == ROAD) { dragging = true; roadGoal = -1; roadV = 0; } return;
        }
        if (id == menuId) {
            if (kind == MOVE) { float dx = x - menuX; if (Math.hypot(x - menuX0, y - menuY0) > 12 * dp) { menuMoved = true; if (pressed != -1 && signAt(x, y) != pressed) pressed = -1; } if (screen == ROAD && menuMoved && dragging) { float m = -dx * s.wide / w; road = Math.max(0, Math.min((Save.ROAD - 1) * GAP, road + m)); double q = Math.max(0.004, t - menuT); menuV += (float) ((m / q - menuV) * 0.4); } menuX = x; menuT = t; return; }
            menuId = -1; int was = pressed; pressed = -1; dragging = false; if (kind == CANCEL) return; if (screen == ROAD && menuMoved) { roadV = t - menuT < 0.08 ? Math.max(-14, Math.min(14, menuV)) : 0; return; }
            if (was != -1 && signAt(x, y) == was) { tapSign(was); return; } if (!menuMoved) tapWall(x, y); return;
        }
        for (Finger f : fingers) if (f.on && f.id == id) { if (kind == MOVE) f.move(x, y, t); else { f.up(t); } }
    }
    private void tapSign(int what) {
        sound.tap(); switch (what) {
            case STOP: if (screen == FIGHT) pause(); break;
            case BACK: if (screen == FIGHT) leave(); else go(HOME); break;
            case PLAY: if (screen == FIGHT) { if (paused) paused = false; else onward(); } else next(); break;
            case TEACH: learn(advice, rival); break;
            case AGAIN: if (school) study(moves ? -1 : drill.kind); else onward(); break;
            case TIPS: save.coach = !save.coach; keep(); if (!save.coach && screen == FIGHT && !lesson()) { coach = null; because = null; due = advice = -1; if (again.on) again.stop(body); } break;
            case SCHOOLS: go(SCHOOL); break;
            case MAP: go(ROAD); break;
            case MASKS: go(RACK); break;
            case PAIR: two = true; line = false; begin(0, 5); break;
            case LINE: longLine(); break;
            case SPEAK: save.sound = !save.sound; sound.on(save.sound, save.music); keep(); break;
            case NOTE: save.music = !save.music; sound.on(save.sound, save.music); keep(); break;
            default: if (what >= CARDS) study(what - CARDS - 1);
        }
    }
    private void tapWall(float x, float y) {
        if (screen == FIGHT) { if (paused) return; if (d.phase == Duel.OVER) onward(); return; }
        float[] q = s.under(x, y, 0.16f);
        if (screen == HOME) { if (q[1] < 1.7f && q[0] > 1.0f) { sound.tap(); next(); } else if (q[1] < 1.7f && q[0] < -1.0f) { sound.tap(); go(RACK); } }
        else if (screen == ROAD) { for (int k = 0; k < Drill.COUNT; k++) if (Drill.BEFORE[k] >= 0 && Drill.BEFORE[k] <= save.won && Math.hypot(q[0] - drillX(k), q[1] - drillY(k)) < 0.21f) { sound.tap(); learn(k, Math.min(save.won, Save.ROAD - 1)); return; } int i = Math.round(q[0] / GAP); if (i < 0 || i >= Save.ROAD || Math.abs(q[0] - i * GAP) > 0.5f) return; if (i <= save.won) { sound.tap(); fight(i); } else { sound.no(); roadGoal = Math.min(save.won, Save.ROAD - 1) * GAP; } }
        else if (screen == RACK) { for (int k = 0; k < Gear.KINDS; k++) for (int i = 0; i < Gear.all(k); i++) if (Math.abs(q[0] - cellX(k, i)) < 0.25f && Math.abs(q[1] - cellY(k)) < 0.22f) { if (i < Gear.owned(k, save.won)) { save.wear[k] = i; shown = -1; keep(); poseT = k <= Gear.GUARD ? 0.8f : poseT; sound.wear(); } else sound.no(); return; } }
    }
    /** Rival shown and whether its blade is up, for the checks. */
    public Duel duel() { return d; }
    public Body figure(int k) { return body[k]; }
    /** For the checks: the next fight of the road, and the way back to the road. */
    public void fightNext() { fight(Math.min(save.won, Save.ROAD - 1)); }
    public void go2() { go(ROAD); }
    public int wins() { return save.won; }
    public void play() { next(); }
    public void school(int k) { if (k < -1) go(SCHOOL); else study(k); }
    public void lesson(int k) { learn(k, Math.min(save.won, Save.ROAD - 1)); }
}
