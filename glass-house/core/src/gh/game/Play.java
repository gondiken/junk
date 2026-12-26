package gh.game;

import gh.audio.Sound;
import gh.gfx.*;
import gh.gfx.World.Cut;
import gh.sim.*;

/** What happens on the ice: matches, puzzles, two people sharing a phone, the first four throws, and the coach's lessons. */
final class Play {
    static final int MATCH = 0, PUZZLE = 1, PAIR = 2, LESSON = 3, TEACH = 4;
    private static final int INTRO = 0, AIM = 1, RUN = 2, REST = 3, THINK = 4, COUNT = 5, OVER = 6, SAY = 7, LOOK = 8;
    private static final float START = 5f, KEEP = 6.4f;

    final int mode, which, hall;
    private final App app;
    private final Kit kit;
    private final World world;
    private final Ui ui;
    private final Sound sound;
    private final Save save;
    final Sheet sheet = new Sheet();
    private Sheet before;
    private final Sheet probe = new Sheet();
    private int state = INTRO;
    private float t, time;
    private final Data.Rival rival;
    private final int ends, each;
    /** Points of every end played, above zero for side 0. */
    final int[] result = new int[12];
    int end, thrown, first;
    private final Cut[] cuts = new Cut[2];
    private final int[] beast = new int[2];
    final float[] grip = {1, 1};
    private int side;
    final Shot aim = new Shot(0, START, 1);
    private boolean dragging, aimed;
    private float px, py, downX, downY, fromX, fromReach, moved;
    private int finger = -1;
    /** Where the aim was a moment ago, so the finger's slip as it lifts does not count. */
    private final float[] past = new float[3 * 32];
    private int pastN;
    private float energy, rest0, rest1, planned;
    private boolean swept;
    private Shot plan;
    private volatile Shot thought;
    private Thread mind;
    private int lesson, tries;
    private final Camera want = new Camera();
    private boolean cut = true;
    private float leadShown, leadGlow;
    private int leadSide;
    private float sweepPhase, sweepShow;
    private final java.util.List<float[]> dust = new java.util.ArrayList<float[]>(), trail = new java.util.ArrayList<float[]>();
    private int counted, countTotal;
    private float countAt;
    private final java.util.List<float[]> flying = new java.util.ArrayList<float[]>();
    private float shake;
    private boolean goalMet;
    boolean won;
    private float press;
    private boolean hurry;
    private float handT;
    private float flip = 1;

    // The coach.
    private final Coach coach = new Coach();
    /** Whether the coach speaks in this match or lesson. */
    boolean coached;
    /** What the card says, and how far it is in view. */
    private String card;
    private float cardA, cardFor, room;
    private volatile Coach.Advice advice;
    private volatile Shot hint;
    private int mulls;
    private final java.util.List<Coach.Throw> throwsMade = new java.util.ArrayList<Coach.Throw>();
    private Coach.Throw current;
    private final String[] reasons = new String[12];
    /** Ends won, by the lesson that won them. */
    private final int[] goods = new int[4];
    private final int[] faults = new int[Lessons.COUNT];
    private Coach.Reason reason;
    private int looks, lastLook = -1;
    private float lookFrom, lookTo;
    /** Lessons: which position, what the coach will throw, how it went. */
    private int round, fails;
    private Shot answer;
    private float[] spot;
    private boolean missed;
    private boolean answered, passed, closing;
    private float lessonT, sayFor;
    /** The lesson the coach offers after a match, 0 for none. */
    int offer;
    private String word;
    final boolean again;

    Play(App app, int mode, int which) {
        this.app = app; this.mode = mode; this.which = which;
        kit = app.kit; world = app.world; ui = app.ui; sound = app.sound; save = app.save;
        rival = mode == MATCH ? Data.RIVALS[which] : null;
        hall = mode == MATCH ? Data.hall(which) : mode == PUZZLE ? Puzzles.hall(which) : mode == PAIR ? which : 0;
        ends = mode == MATCH ? rival.ends : mode == PAIR ? 3 : 1;
        each = mode == MATCH ? rival.stones : mode == PAIR ? 4 : 1;
        cuts[0] = Data.cut(save.kit[Data.CUT], save.kit[Data.GLASS]);
        cuts[1] = rival != null ? rival.cut : new Cut(4, 0xFFA008, 0xFFD040, 0xFFB52A);
        beast[0] = save.kit[Data.PLAYER];
        beast[1] = rival != null ? rival.beast : mode == PAIR ? (beast[0] == 2 ? 6 : 2) : mode == TEACH ? Kit.COACH : 1;
        coached = mode == TEACH || save.coach && (mode == MATCH || mode == LESSON);
        again = save.taught;
        room = coached ? 1 : 0;
        grip[0] = Data.CUT_BEND[save.kit[Data.CUT]];
        // The first last-stone is yours; it is an advantage.
        first = 1;
        if (mode == MATCH && save.open.length > 4 && save.open[0] == which) {
            end = save.open[1]; first = save.open[2];
            for (int i = 0; i < end; i++) result[i] = save.open[3 + i];
        }
        ice();
        if (mode == LESSON) teach();
        if (mode == PUZZLE) set();
        if (mode == TEACH) setUp();
        side = turn();
        if (mode == TEACH && at().demo) side = 1;
        if (mode != MATCH && mode != PAIR) { state = AIM; world.glow = 1; }
        sound.hall = hall;
    }

    private void ice() {
        sheet.stones.clear();
        sheet.running = null;
        sheet.drag = mode == LESSON || mode == TEACH ? 1 : Data.DRAG[hall];
        sheet.bend = mode == LESSON || mode == TEACH ? 1 : Data.BEND[hall];
        sheet.frost = mode == LESSON || mode == PUZZLE || mode == TEACH ? new float[0] : Data.FROST[hall];
        thrown = 0;
        throwsMade.clear();
        reason = null;
    }

    private void set() {
        sheet.copy(Puzzles.sheet(which));
        sheet.drag = Data.DRAG[hall]; sheet.bend = Data.BEND[hall];
        thrown = 0;
        grip[0] = 1;
        fresh();
    }

    private void teach() {
        ice();
        if (lesson == 2) sheet.stones.add(new Stone(1, -0.36f, 8.9f));
        if (lesson == 3) sheet.stones.add(new Stone(1, 0.05f, 13.05f));
        for (Stone k : sheet.stones) k.turn = 0.8f;
        fresh();
        aim.curl = 1;
        handT = 0;
        if (coached) say(FIRST[lesson], 0);
    }

    private static final String[] FIRST = {"Swipe up and let go. Stop in the rings!", "Too short! Rub to sweep, and it slides further.", "Tap to bend the other way. Go round my stone!", "Swipe long to throw hard. Knock mine out!"};

    // ---- The coach's lessons -------------------------------------------------------------------------------------

    private Lessons.Round at() { return Lessons.ALL[which][round]; }

    private void setUp() {
        ice();
        Lessons.Round r = at();
        for (int i = 0; i < r.stones.length; i += 3) { Stone k = new Stone((int) r.stones[i], r.stones[i + 1], r.stones[i + 2]); k.turn = 0.8f + i; sheet.stones.add(k); }
        grip[0] = 1;
        fresh();
        aim.curl = 1;
        handT = 0;
        answered = passed = false;
        answer = r.reply ? coach.hit(sheet, Coach.best(sheet, 0), 1, 1) : null;
        hint = null;
        spot = null;
        if (answer != null) {
            // The guard belongs where the coach's own stone will come by.
            side = 1; trace(answer); side = 0;
            float z = Coach.best(sheet, 0).z - 2;
            for (int i = 1; i < lineN && spot == null; i++) if (line[i * 2 + 1] >= z) spot = new float[]{line[i * 2], z};
        }
        say(fails == 0 ? r.say : fails == 1 && r.bad.length() > 0 ? r.bad : r.say, 0);
        if (!r.demo && (r.hand || fails >= 3)) mull(r.reply ? 1 : 0);
    }

    /** Shows a card; seconds 0 keeps it until the next. */
    private void say(String what, float seconds) { card = what; cardFor = seconds; if (seconds > 0) cardFor += 0.001f; }

    /** Thinks about the best idea for the position without holding up the picture. */
    private void mull(final int left) {
        final int id = ++mulls;
        advice = null; hint = null;
        final Sheet s = new Sheet();
        s.copy(sheet);
        final float g = grip[0];
        final int kind = mode == TEACH ? at().kind : -1;
        Thread h = new Thread("coach") {
            @Override public void run() {
                try {
                    Coach c = new Coach();
                    Coach.Advice a = kind == Coach.NEARER || kind == Coach.ROUND ? new Coach.Advice(kind, c.draw(s, 0, 13, 0, g), 0, 13)
                        : kind == Coach.GUARD ? new Coach.Advice(kind, c.draw(s, spot[0], spot[1], 0, g), spot[0], spot[1]) : c.advise(s, left, g);
                    if (id == mulls) { advice = a; hint = a.shot; }
                } catch (RuntimeException e) { /* No advice is no harm. */ }
            }
        };
        h.start();
        if (app.wait) try { h.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private void judgeRound() {
        Lessons.Round r = at();
        int n = sheet.count();
        if (r.reply && !answered) {
            // The coach's own throw decides whether the guard was a good one.
            answered = true;
            side = 1;
            state = THINK; t = 0;
            plan = null; thought = answer;
            if (!r.demo) say(Coach.covered(sheet, before.stones.get(0)) && kept(0) ? "Let us see if it holds!" : "My turn!", 0);
            return;
        }
        side = 0;
        t = 0; state = SAY;
        if (r.demo) { passed = true; say(r.good, 0); sayFor = 2.6f; return; }
        passed = n >= r.need && (!r.reply || kept(0));
        if (passed) {
            fails = 0; lessonT = 0;
            say(praise(r, n), 0);
            sayFor = 3.0f;
            sound.play(Sound.POINT, 0.8f, 0, 1);
        } else {
            fails++;
            say(miss(r, n), 0);
            sayFor = 2.4f;
            sound.play(Sound.REWIND, 0.5f, 0, 1);
        }
    }

    /** Whether the stone that was there first still lies where it was, or near it. */
    private boolean kept(int i) {
        Stone k = sheet.stones.size() > i ? sheet.stones.get(i) : null;
        float[] a = at().stones;
        return k != null && k.side == 0 && Math.hypot(k.x - a[i * 3 + 1], k.z - a[i * 3 + 2]) < 0.6;
    }

    private String praise(Lessons.Round r, int n) {
        String points = n + (n == 1 ? " point!" : " points!");
        Stone foe = null;
        for (int i = 0; i < before.stones.size(); i++) if (before.stones.get(i).side == 1 && (foe == null || before.stones.get(i).far() < foe.far())) foe = before.stones.get(i);
        boolean gone = true;
        if (foe != null) for (Stone k : sheet.stones) if (k.side == 1 && Math.hypot(k.x - foe.x, k.z - foe.z) < 0.12) gone = false;
        boolean idea = r.kind == Coach.HIT ? gone : r.kind == Coach.ROUND ? current != null && current.shot.reach < 16 && !gone || current != null && current.shot.reach < 16 : r.kind == Coach.GUARD ? current != null : true;
        if (r.good == null) return Coach.best(sheet, 1) == null ? n + " in the rings, none of mine: " + points : n + " nearer than my best: " + points;
        if (!idea) return "That works too! Yours is nearest now.";
        return r.good + (r.kind == Coach.GUARD || r.good.startsWith("Right") ? "" : " " + points);
    }

    private String miss(Lessons.Round r, int n) {
        Stone k = null;
        for (Coach.Throw w : throwsMade) if (w.side == 0) { java.util.List<Stone> l = w.after.stones; k = l.get(l.size() - 1); if (r.kind != Coach.HIT && w.firstKnock < 0) {
            if (k.in && k.z < Ice.HOG + Ice.R) return "Too short. Swipe a little further.";
            if (!k.in && k.z > Ice.TEE) return "Too far. Swipe a little less.";
        } }
        if (r.kind == Coach.HIT && n == 0) return "Mine is gone, but so is yours. Hit it straight.";
        if (r.need == 2 && n == 1) return "1 point. One more in the rings makes 2.";
        return r.bad;
    }

    private void nextRound() {
        if (closing) { app.lessonOver(which, !missed); return; }
        boolean on = passed || fails >= 5;
        if (on && !passed) missed = true;
        if (on) { fails = 0; round++; lessonT = 0; }
        if (round >= Lessons.ALL[which].length) { round--; closing = true; state = SAY; t = 0; say(Lessons.END[which], 0); sayFor = 3.6f; sound.play(Sound.WIN, 0.6f, 0, 1); return; }
        setUp();
        side = 0;
        if (at().demo) side = 1;
        state = AIM; t = 0;
    }

    private void fresh() {
        before = new Sheet();
        before.copy(sheet);
        aim.x = 0; aim.reach = START;
        aimed = false;
    }

    private int total() { return each * 2; }
    private int turn() { return mode == PUZZLE || mode == LESSON || mode == TEACH ? 0 : thrown % 2 == 0 ? first : 1 - first; }
    int points(int s) { int n = 0; for (int i = 0; i < end; i++) if (s == 0 ? result[i] > 0 : result[i] < 0) n += Math.abs(result[i]); return n; }
    private boolean person() { return side == 0 || mode == PAIR; }

    boolean busy() { return state == RUN || state == THINK; }

    // ---- Touch ---------------------------------------------------------------------------------------------------

    /** Coordinates in points. */
    void touch(int kind, int id, float x, float y, double when) {
        if (kind == App.DOWN) {
            if (finger >= 0) return;
            finger = id;
            downX = px = x; downY = py = y; moved = 0;
            hurry = false;
            if (x < 52 && y < ui.top + 52 && state != OVER) { press = 1; return; }
            if (coached && (mode == TEACH || mode == LESSON) && x > 330 && y < ui.top + 52 && !closing) { press = 2; return; }
            if (switchable() && x > 344 && y < ui.top + 56) { press = 3; return; }
            if (state == INTRO) { t = Math.max(t, 2.2f); return; }
            if (state == SAY && t > 0.5f) { t = Math.max(t, sayFor); return; }
            if (state == LOOK && t > 0.3f) { t = 99; return; }
            if (state == COUNT && counted == Math.abs(countTotal) && flying.isEmpty()) { t = 99; return; }
            if (state == AIM && person()) { dragging = true; fromX = aim.x; fromReach = aim.reach; pastN = 0; }
            if (state == RUN) sweepBy(9);
            if ((state == RUN || state == THINK) && !person()) hurry = true;
            return;
        }
        if (id != finger) return;
        if (kind == App.MOVE) {
            float d = Math.abs(x - px) + Math.abs(y - py);
            moved = Math.max(moved, Math.abs(x - downX) + Math.abs(y - downY));
            if (state == RUN) sweepBy(d);
            if (press > 0 && moved > 30) press = 0;
            px = x; py = y;
            if (dragging && (moved > 9 || aimed)) {
                aimed = true;
                aimAt(x - downX, downY - y);
                if (pastN * 3 + 3 > past.length) { System.arraycopy(past, 48, past, 0, past.length - 48); pastN -= 16; }
                past[pastN * 3] = (float) (when % 1000); past[pastN * 3 + 1] = aim.x; past[pastN * 3 + 2] = aim.reach;
                pastN++;
            }
            return;
        }
        finger = -1;
        hurry = false;
        if (press > 0) {
            boolean skip = press == 2, change = press == 3;
            press = 0;
            if (kind != App.UP) return;
            if (change) {
                save.coach = coached = !coached;
                app.store();
                sound.play(Sound.TAP, 0.7f, 0, 1);
                if (!coached) { card = null; cardFor = 0; if (state == LOOK) t = 99; }
                else { say("I am back! Look for the gold rings.", 2.6f); if (state == AIM && person()) mull(total() - thrown - 1); }
                return;
            }
            if (!skip) app.leave(); else if (mode == TEACH) app.lessonOver(which, false); else skipFirst();
            return;
        }
        if (state == OVER && kind == App.UP && t > 1.2f) { over(x, y); return; }
        if (!dragging) return;
        dragging = false;
        if (kind == App.CANCEL) { aim.reach = START; aim.x = 0; aimed = false; return; }
        if (!aimed) {
            // A tap turns the handle the other way, and the path with it.
            aim.curl = -aim.curl;
            sound.play(Sound.TURN, 0.8f, 0, 1);
            app.files.tick(0.25f);
            return;
        }
        // Fingers slip a little as they lift: if the aim had come to rest, keep where it rested.
        float now = (float) (when % 1000);
        for (int i = pastN - 1; i >= 0; i--) {
            float ago = now - past[i * 3];
            if (ago < 0.05f) continue;
            if (ago < 0.2f && Math.abs(past[i * 3 + 2] - aim.reach) < 0.35f && Math.abs(past[i * 3 + 1] - aim.x) < 0.12f) { aim.x = past[i * 3 + 1]; aim.reach = past[i * 3 + 2]; }
            break;
        }
        if (aim.reach < KEEP) { aim.reach = START; aim.x = 0; aimed = false; return; }
        launch(aim);
    }

    /** How far the finger has moved, right and up, sets where the stone will go. Beyond the house it is thrown harder. */
    private void aimAt(float dx, float up) {
        float x = fromX + dx * 0.0128f, r = fromReach + up * 0.0345f;
        float edge = 15.2f;
        if (r > edge) r = edge + (float) (Math.pow(1 + (r - edge) * 0.42f, 2.05) - 1) / (0.42f * 2.05f);
        aim.x = Math.max(-2.0f, Math.min(2.0f, x));
        aim.reach = Math.max(2.5f, Math.min(Ice.MAX_REACH, r));
    }

    private void sweepBy(float d) {
        if (!person() || sheet.running == null) return;
        energy = Math.min(1.25f, energy + d / 115f);
        swept = true;
    }

    // ---- Throwing ------------------------------------------------------------------------------------------------

    /** In a match the coach's head turns them on and off. */
    private boolean switchable() { return mode == MATCH && state != OVER && Math.max(ends, end + 1) < 6; }

    private void skipFirst() { save.taught = true; app.store(); if (again) app.coachPage(); else app.taught(); }

    private void launch(Shot s) {
        current = new Coach.Throw();
        current.before.copy(sheet);
        current.shot = s.copy(); current.side = side; current.grip = grip[side];
        current.advice = side == 0 ? advice : null;
        throwsMade.add(current);
        mulls++;
        if (mode == MATCH) say(null, 0);
        before = new Sheet();
        before.copy(sheet);
        sheet.broom = side == 0 ? Data.BROOM_HELP[save.kit[Data.BROOM]] : 1;
        sheet.launch(s, side, grip[side]);
        planned = s.reach;
        thrown++;
        energy = 0; swept = false;
        state = RUN; t = 0;
        dust.clear(); trail.clear();
        sound.play(Sound.LET_GO, 0.55f, 0, 0.94f + s.reach * 0.006f);
        app.files.tick(0.35f);
    }

    private void think() {
        state = THINK; t = 0;
        thought = null; plan = null;
        final Sheet s = new Sheet();
        s.copy(sheet);
        final int left = total() - thrown - 1;
        mind = new Thread("rival") {
            @Override public void run() {
                Shot h;
                try { h = new Brain().plan(s, 1, left, rival.style, 1); } catch (RuntimeException e) { h = new Shot(0, 13, 1); }
                thought = h;
            }
        };
        mind.start();
        if (app.wait) try { mind.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private void next() {
        if (current != null) current.after.copy(sheet);
        sheet.clear();
        if (coached && mode == MATCH && current != null) {
            Coach.Throw w = current;
            if (w.side == 0 && Coach.did(w)) {
                int k = w.advice.kind;
                if (save.good[k] < 6) say(Coach.PRAISE[k], 2.6f);
                save.good[k] = Math.min(9, save.good[k] + 1);
            }
        }
        side = turn();
        if (mode == LESSON) { judgeLesson(); return; }
        if (mode == PUZZLE) { judgePuzzle(); return; }
        if (mode == TEACH) { judgeRound(); return; }
        if (thrown >= total()) { state = COUNT; t = 0; counted = 0; countTotal = sheet.count(); countAt = 1.0f; explain(); return; }
        fresh();
        if (!person()) think(); else ready();
    }

    /** Your throw: the coach looks at the position with you. */
    private void ready() {
        state = AIM; t = 0;
        advice = null; tipped = false;
        if (coached && mode == MATCH) mull(total() - thrown - 1);
    }

    private boolean tipped;

    /** Finds out what decided the end, while its stones are being counted. */
    private void explain() {
        if (!coached || mode != MATCH || throwsMade.isEmpty()) return;
        reason = coach.why(throwsMade);
        Coach.faults(throwsMade, reason, countTotal, faults);
        reasons[end] = reason.text;
        if (reason.good && reason.lesson < goods.length) goods[reason.lesson]++;
        int n = Math.abs(countTotal);
        if (n == 0) say(reason.text, 0);
        else say(countTotal > 0 ? n == 1 ? "Yours is nearest: 1 point!" : n + " of yours are nearer than their best: " + n + " points!"
            : n == 1 ? "Theirs is nearest: 1 point for them." : n + " of theirs are nearer than your best: " + n + " points.", 0);
    }

    /** Shows the throw that decided once more, slowly. */
    private boolean look() {
        if (reason == null || reason.at < 0 || looks >= 2 && reason.lesson != 3 || looks >= 3) return false;
        Coach.Throw w = throwsMade.get(reason.at);
        if (w.film.size() < 10) return false;
        looks++;
        float last = w.film.get(w.film.size() - 1)[0];
        lookFrom = Math.max(0, w.firstKnock > 0 ? w.firstKnock - 1.3f : last - 3.5f);
        lookTo = w.firstKnock > 0 ? Math.min(last, w.firstKnock + 1.8f) : last;
        state = LOOK; t = 0;
        flying.clear();
        say(reason.text, 0);
        sound.play(Sound.REWIND, 0.45f, 0, 1);
        shown.copy(w.before);
        Stone k = new Stone(w.side, 0, 0);
        shown.stones.add(k);
        sheet.copy(shown);
        film(lookFrom);
        return true;
    }

    private final Sheet shown = new Sheet();

    private void film(float at) {
        java.util.List<float[]> f = throwsMade.get(reason.at).film;
        int i = 0;
        while (i < f.size() - 2 && f.get(i + 1)[0] < at) i++;
        float[] a = f.get(i), b = f.get(Math.min(f.size() - 1, i + 1));
        float u = b[0] > a[0] ? Math.max(0, Math.min(1, (at - a[0]) / (b[0] - a[0]))) : 0;
        for (int n = 0; n < sheet.stones.size() && n * 4 + 4 < a.length; n++) {
            Stone k = sheet.stones.get(n);
            k.x = a[n * 4 + 1] + (b[n * 4 + 1] - a[n * 4 + 1]) * u; k.z = a[n * 4 + 2] + (b[n * 4 + 2] - a[n * 4 + 2]) * u;
            k.turn = a[n * 4 + 3] + (b[n * 4 + 3] - a[n * 4 + 3]) * u; k.gone = a[n * 4 + 4] + (b[n * 4 + 4] - a[n * 4 + 4]) * u;
            k.in = k.gone == 0;
        }
    }

    private static final float SLOW = 0.62f, HOLD = 2.2f;

    private void judgeLesson() {
        boolean ok;
        Stone mine = null;
        for (Stone k : sheet.stones) if (k.side == 0) mine = k;
        if (lesson == 3) ok = sheet.count() > 0; else ok = mine != null && mine.biting();
        t = 0;
        if (ok) {
            lesson++; tries = 0;
            sound.play(Sound.POINT, 0.8f, 0, 1);
            if (lesson == 4) { save.taught = true; save.lessons[0] = 2; app.store(); if (again) app.coachPage(); else app.taught(); return; }
        } else tries++;
        state = AIM;
        teach();
        if (lesson == 1) { state = REST; t = -0.2f; }
    }

    private void judgePuzzle() {
        goalMet = sheet.count() >= Puzzles.need(which);
        if (goalMet) {
            won = true;
            save.solved[which] = true;
            app.store();
            state = OVER; t = 0;
            sound.play(Sound.WIN, 0.8f, 0, 1);
        } else {
            sound.play(Sound.REWIND, 0.6f, 0, 1);
            sheet.copy(before);
            thrown = 0; tries++;
            aim.x = 0; aim.reach = START; aimed = false;
            state = AIM; t = 0;
        }
    }

    private void endDone() {
        result[end++] = countTotal;
        if (countTotal != 0) first = countTotal > 0 ? 0 : 1;
        int a = points(0), b = points(1);
        if (end >= ends && a != b || end >= result.length) {
            won = a > b;
            state = OVER; t = 0;
            app.lessonHad = false;
            save.open = new int[0];
            if (coached && mode == MATCH) advise(); else say(null, 0);
            if (mode == MATCH && won) { firstWin = !save.won[which]; save.won[which] = true; }
            app.store();
            sound.play(won || mode == PAIR ? Sound.WIN : Sound.LOSE, 0.9f, 0, 1);
            return;
        }
        ice();
        fresh();
        store();
        side = turn();
        say(null, 0);
        if (person()) ready(); else think();
    }

    /** One thing to take home from a match: what cost the most, but never the same thing twice running. */
    private void advise() {
        say(null, 0);
        int best = -1;
        for (int i = 0; i < Coach.RULE.length; i++) if (faults[i] > 0 && i + 1 != save.advised && (best < 0 || faults[i] > faults[best])) best = i;
        if (won && best != 5) {
            // A win says what won it.
            int by = 1;
            for (int i = 2; i < goods.length; i++) if (goods[i] >= goods[by]) by = i;
            word = goods[by] == 0 ? "Well played!" : new String[]{"", "Getting nearest won it. Well played!", "Your hits won it. Well played!", "Your guard won it. Well played!"}[by];
            offer = 0;
            return;
        }
        offer = best < 0 ? 0 : best == 0 ? 2 : best;
        word = best >= 0 ? Coach.RULE[best] : points(1) - points(0) == 1 ? "So close! Try again." : "Try again. You can do it!";
        save.advised = best + 1;
    }

    private boolean firstWin;

    private void store() {
        if (mode != MATCH) return;
        save.open = new int[3 + Math.max(end, 2)];
        save.open[0] = which; save.open[1] = end; save.open[2] = first;
        for (int i = 0; i < end; i++) save.open[3 + i] = result[i];
        app.store();
    }

    private void over(float x, float y) {
        float by = ui.h - ui.bottom - 62;
        if (mode == PUZZLE) {
            if (Math.abs(y - by) < 46 && x > 210) { int n = which + 1; while (n < Puzzles.COUNT && save.solved[n]) n++; if (n < Puzzles.COUNT) app.play(PUZZLE, n); else app.leave(); }
            else if (Math.abs(y - by) < 46 && x < 190) app.play(PUZZLE, which);
            return;
        }
        if (offer > 0 && Math.abs(y - showY) < 24 && x > 220) { app.lesson(offer); return; }
        if (Math.abs(y - by) > 50) return;
        if (x < 190) { if (won && mode == MATCH) app.leave(); else app.leave(); } else if (won && mode == MATCH) app.leave(); else app.play(mode, which);
    }

    // ---- Time ----------------------------------------------------------------------------------------------------

    void update(float dt) {
        if (hurry && !person() && (state == RUN || state == THINK)) dt *= 2.6f;
        t += dt; time += dt; handT += dt;
        if (cardFor > 0) { cardFor -= dt; if (cardFor <= 0) { cardFor = 0; card = null; } }
        room += ((coached ? 1 : 0) - room) * Math.min(1, dt * 4);
        cardA += ((card != null ? 1 : 0) - cardA) * Math.min(1, dt * 9);
        if (card != null) written = card;
        if (mode == TEACH && state == AIM && !dragging) {
            if ((lessonT += dt) > 75) { app.lessonOver(which, false); lessonT = -999; }
            if (at().demo && t > 2.4f) judgeRound();
        }
        if (state == AIM && mode == MATCH && coached && !tipped && advice != null && t > 0.3f) {
            tipped = true;
            if (save.good[advice.kind] < 3) say(Coach.TIP[advice.kind], 0);
        }
        flip += (aim.curl - flip) * Math.min(1, dt * 14);
        shake *= Math.exp(-dt * 9);
        energy = Math.max(0, energy - dt * 2.6f * Math.max(0.35f, energy));
        float level = 0, rumble = 0;
        if (state == INTRO && t > 3.0f) { side = turn(); if (person()) ready(); else think(); }
        else if (state == SAY && t > sayFor) nextRound();
        else if (state == THINK && thought != null && plan == null && t > 0.45f) { plan = thought; t = 0.45f; }
        else if (state == THINK && plan != null && t > 1.35f) {
            Shot h = mode == TEACH ? plan.copy() : Brain.throwIt(plan, rival.style.skill, which * 100000L + end * 1000L + thrown * 10);
            launch(h);
            planned = plan.reach;
        } else if (state == RUN) {
            Stone k = sheet.running;
            if (k != null && k.moving && sheet.knocks == 0) {
                if (person()) sheet.sweep = Math.min(1, energy);
                else {
                    // Rivals sweep when their stone is going to stop short of what they meant.
                    sheet.rest(k, rest);
                    boolean need = planned < 16 && rest[1] < Math.min(planned, 14.4f) - 0.12f && k.z > 1.5f && rival != null && rival.style.skill > 0.05f;
                    energy += ((need ? 0.9f : 0) - energy) * Math.min(1, dt * 6);
                    sheet.sweep = Math.min(1, energy);
                }
            } else sheet.sweep = 0;
            level = sheet.sweep;
            sheet.knock = 0;
            boolean any = sheet.advance(dt);
            if (sheet.knock > 0.05f) { if (current.firstKnock < 0) current.firstKnock = t; knock(); }
            for (Stone s : sheet.stones) {
                if (!s.in) { if (s.gone == 0) sound.play(Sound.OUT, 0.5f, s.x / 3, 1); s.gone += dt * 1.6f; }
                if (s.moving && s.in) rumble = Math.max(rumble, s.speed());
            }
            if (level > 0.15f && k != null) sweepMarks(k, dt, level);
            if (coached) record();
            if (!any) { state = REST; t = 0; sound.play(Sound.STOP, 0.25f, 0, 1); }
            // Do not wait for stones that are already lost.
            else if (t > 1) { boolean live = false; for (Stone s : sheet.stones) if (s.moving && s.in) live = true; if (!live) { state = REST; t = 0; for (Stone s : sheet.stones) { s.moving = false; s.vx = s.vz = 0; } } }
        } else if (state == REST) {
            for (Stone s : sheet.stones) if (!s.in || s.z < Ice.HOG + Ice.R) s.gone += dt * 2.2f;
            if (mode == LESSON && lesson == 1 && thrown == 0) { if (t > 0.6f) { aim.curl = 1; launch(new Shot(0, 10.75f, 1)); } }
            else if (t > (mode == LESSON || mode == PUZZLE ? 0.9f : 0.55f)) next();
        } else if (state == COUNT) count(dt);
        else if (state == LOOK) {
            film(Math.min(lookTo, lookFrom + t * SLOW));
            if (t > (lookTo - lookFrom) / SLOW + HOLD) endDone();
        }
        sweepShow += (level - sweepShow) * Math.min(1, dt * 9);
        sweepPhase += dt * (3 + 17 * level);
        sound.slide(rumble, level);
        for (int i = dust.size() - 1; i >= 0; i--) { float[] d = dust.get(i); d[4] += dt; d[0] += d[2] * dt; d[1] += d[3] * dt; d[2] *= 1 - dt * 2; d[3] *= 1 - dt * 2; if (d[4] > d[5]) dust.remove(i); }
        for (int i = flying.size() - 1; i >= 0; i--) { float[] f = flying.get(i); f[4] += dt * 1.7f; if (f[4] >= 1) { flying.remove(i); sound.play(Sound.PIP, 0.7f, 0, 1 + 0.12f * f[5]); } }
        lead(dt);
        camera(dt);
    }

    private final float[] rest = new float[2];
    private String written = "";

    private void record() {
        float[] f = new float[1 + sheet.stones.size() * 4];
        f[0] = t;
        for (int i = 0; i < sheet.stones.size(); i++) { Stone k = sheet.stones.get(i); f[i * 4 + 1] = k.x; f[i * 4 + 2] = k.z; f[i * 4 + 3] = k.turn; f[i * 4 + 4] = k.gone; }
        current.film.add(f);
    }

    private void knock() {
        float v = sheet.knock, g = Math.min(1, 0.12f + v * 0.42f);
        sound.play(v > 1.3f ? Sound.CLACK_HARD : v > 0.45f ? Sound.CLACK : Sound.CLACK_SOFT, g, sheet.knockX / 3, 0.96f + 0.08f * (float) Math.sin(sheet.knockX * 40));
        app.files.tick(Math.min(1, 0.2f + v * 0.4f));
        shake = Math.min(1, v * 0.35f);
        int n = (int) (6 + v * 12);
        for (int i = 0; i < n; i++) {
            double a = i * 2.399, s = (0.25 + (i * 37 % 11) / 11.0) * (0.3 + v * 0.55);
            dust.add(new float[]{sheet.knockX, sheet.knockZ, (float) (Math.cos(a) * s), (float) (Math.sin(a) * s), 0, 0.35f + (i * 53 % 7) * 0.06f, 1});
        }
    }

    private float dustAt;

    private void sweepMarks(Stone k, float dt, float level) {
        dustAt += dt * 60 * level;
        while (dustAt > 1) {
            dustAt -= 1;
            float a = (float) Math.sin(sweepPhase * 2.2f);
            dust.add(new float[]{k.x + a * 0.16f, k.z + 0.36f, a * 0.5f + k.vx, k.vz * 0.9f + 0.1f, 0, 0.45f, 0});
        }
        if (trail.isEmpty() || Math.abs(trail.get(trail.size() - 1)[1] - k.z) > 0.10f) trail.add(new float[]{k.x, k.z + 0.3f, level});
    }

    private void lead(float dt) {
        int c = mode == LESSON && lesson < 3 && state != REST ? 0 : sheet.count();
        float want0 = c == 0 ? 0 : 1;
        if (c != 0) {
            int s = c > 0 ? 0 : 1;
            float r = Math.min(Ice.HOUSE, sheet.nearest(1 - s) - Ice.R * 0.8f);
            if (s != leadSide && leadGlow > 0.05f) want0 = 0;
            else {
                if (leadGlow < 0.05f) leadShown = 0.2f;
                leadSide = s;
                leadShown += (Math.max(0.25f, r) - leadShown) * Math.min(1, dt * 7);
            }
        }
        leadGlow += (want0 - leadGlow) * Math.min(1, dt * (want0 > 0 ? 5 : 9));
        world.leadR = leadShown;
        world.leadC = leadSide == 0 ? cuts[0].main : 0xFFB01C;
        world.leadA = leadGlow * (state == COUNT ? 0.72f : 0.50f);
    }

    private void count(float dt) {
        int n = Math.abs(countTotal), s = countTotal > 0 ? 0 : 1;
        if (t > countAt && counted < n) {
            // The counting stones light one after another, nearest first, and go up to the board.
            Stone k = ranked(s, counted);
            world.cam.project(k.x, 0.12f, k.z, pt);
            float[] p = slot(end);
            flying.add(new float[]{pt[0] / ui.scale(), pt[1] / ui.scale(), p[0], p[1], 0, counted, s});
            app.files.tick(0.3f);
            counted++;
            countAt += 0.42f;
        }
        float more = coached && mode == MATCH ? 1.5f : 0;
        if (n == 0 && t > 1.6f + more || n > 0 && counted == n && flying.isEmpty() && t > countAt + 0.95f + more) { if (!look()) endDone(); }
    }

    private final float[] pt = new float[3];

    private Stone ranked(int s, int place) {
        java.util.List<Stone> l = new java.util.ArrayList<Stone>();
        for (Stone k : sheet.stones) if (k.side == s) l.add(k);
        java.util.Collections.sort(l, new java.util.Comparator<Stone>() { public int compare(Stone a, Stone b) { return Float.compare(a.far(), b.far()); } });
        return l.get(place);
    }

    // ---- Camera --------------------------------------------------------------------------------------------------

    private void camera(float dt) {
        int w = app.width, h = app.height;
        float wide = 0.2f * Math.max(1, 1.9f * w / h);
        want.wide = wide;
        float rate = 3.2f;
        if (state == INTRO && t < 1.1f) {
            want.wide = 0.36f * Math.max(1, 1.9f * w / h);
            want.set(0, 1.5f, 4.6f, 0.02f, 0);
            cut = true;
        } else if (state == OVER && mode != PUZZLE) {
            want.wide = 0.36f * Math.max(1, 1.9f * w / h);
            want.set(0, 1.3f, 5.4f, -0.02f, 0);
            rate = 1.5f;
        } else if (state == AIM || state == INTRO || state == THINK) {
            float k = state == AIM ? smooth((aim.reach - 6) / 6) : 0;
            want.wide = 0.13f * Math.max(1, 1.9f * w / h);
            want.frame(0, -0.66f - 0.24f * k, 14.8f, far(0.62f + 0.03f * k), 0.52f, w, h);
            rate = state == INTRO ? 2.0f : 4.0f;
        } else {
            float z = 0;
            if (state == COUNT || state == LOOK || state == SAY) z = 11;
            else if (sheet.running != null && sheet.running.in) z = sheet.running.z; else z = 13;
            if (state == REST && thrown == 0) z = 0;
            float near = Math.max(-0.1f, Math.min(9.5f, z - 1.5f)), k = smooth(near / 9.5f);
            want.wide = (0.13f + 0.05f * k) * Math.max(1, 1.9f * w / h);
            want.frame(near - 0.3f * k, -0.66f, 14.8f, far(0.60f), 0.52f + 0.48f * k, w, h);
            rate = 3.0f;
        }
        Camera c = world.cam;
        if (cut) { c.copy(want); cut = state == INTRO && t < 1.1f; }
        else c.mix(c, want, 1 - (float) Math.exp(-dt * rate));
    }

    /** Where the far end of the ice shows on the screen: lower when the coach's card needs the room above it. */
    private float far(float s) { return s + Math.min(0, 1 - 2 * (ui.top + (mode == MATCH ? 160 : 133)) / ui.h - s) * room; }

    static float smooth(float v) { v = Math.max(0, Math.min(1, v)); return v * v * (3 - 2 * v); }

    // ---- Drawing -------------------------------------------------------------------------------------------------

    private final float[] line = new float[2 * 400];
    private final float[] line2 = new float[2 * 120];
    private int lineN, line2N;
    private boolean touching;
    private float touchX, touchZ, endX, endZ;

    /** Follows a throw on a copy of the ice until it stops or meets a stone, and a little of what the stone it meets does. */
    private void trace(Shot s) {
        probe.copy(sheet);
        probe.sweep = 0;
        Stone k = probe.launch(s, side, grip[side]);
        lineN = 0; line2N = 0; touching = false;
        line[lineN * 2] = 0; line[lineN++ * 2 + 1] = 0;
        Stone hit = null;
        int after = 0;
        for (int i = 0; i < 4000; i++) {
            float lx = k.x, lz = k.z;
            boolean any = probe.step(Ice.STEP);
            if (hit == null && probe.knocks > 0) {
                touching = true; touchX = lx; touchZ = lz;
                float best = 9;
                for (Stone o : probe.stones) if (o != k && o.moving) { float d = (float) Math.hypot(o.x - k.x, o.z - k.z); if (d < best) { best = d; hit = o; } }
                if (hit == null) break;
                line2[0] = hit.x; line2[1] = hit.z; line2N = 1;
            }
            if (hit == null) {
                float dx = k.x - line[lineN * 2 - 2], dz = k.z - line[lineN * 2 - 1];
                if (dx * dx + dz * dz > 0.05f * 0.05f && lineN < 398) { line[lineN * 2] = k.x; line[lineN++ * 2 + 1] = k.z; }
                if (k.z > 15.6f) break;
            } else {
                float dx = hit.x - line2[line2N * 2 - 2], dz = hit.z - line2[line2N * 2 - 1];
                if (dx * dx + dz * dz > 0.03f * 0.03f && line2N < 118) { line2[line2N * 2] = hit.x; line2[line2N++ * 2 + 1] = hit.z; }
                float gx = hit.x - line2[0], gz = hit.z - line2[1];
                if (++after > 240 || gx * gx + gz * gz > 0.75f * 0.75f) break;
            }
            if (!any) break;
        }
        endX = k.x; endZ = k.z;
    }

    private void path(Shot s, float strength, boolean stub) {
        trace(s);
        int c = Kit.mix(cuts[side].main, 0xFFFFFF, 0.42f);
        float hard = smooth((s.reach - 15) / 14);
        world.onLight();
        float grow = 0.055f + 0.035f * hard;
        world.ribbon(3, line, lineN, 0.13f + 0.05f * hard, 0.17f + 0.06f * hard, cuts[side].main, 0.30f * strength, 0.55f * strength, 1, 1f);
        world.ribbon(0, line, lineN, grow, grow * 1.25f, c, 0.75f * strength, stub ? 0.15f : 0.95f * strength, 0.9f + hard * 1.2f, 0.3f);
        if (stub) return;
        if (touching) {
            world.disc(1, touchX, touchZ, Ice.R, Ice.R, 0, 0xFFFFFF, 0.95f * strength, 0.16f);
            if (line2N > 2) {
                world.ribbon(3, line2, line2N, 0.045f, 0.045f, 0xFFFFFF, 0.9f * strength, 0.25f * strength, 1, 0.5f);
                int m = line2N - 1;
                arrow(line2[m * 2], line2[m * 2 + 1], line2[m * 2] - line2[Math.max(0, m - 3) * 2], line2[m * 2 + 1] - line2[Math.max(0, m - 3) * 2 + 1], 0.13f, 0xFFFFFF, 0.8f * strength);
            }
        } else if (endZ < 15.5f) {
            // A pool of the stone's own light where it will come to rest.
            float b = 0.9f + 0.1f * (float) Math.sin(time * 5);
            world.disc(2, endX, endZ, 0.55f * b, 0.55f * b, 0, cuts[side].main, 0.85f * strength, 1.1f);
            world.disc(1, endX, endZ, Ice.R * 1.05f, Ice.R * 1.05f, 0, 0xFFFFFF, 0.95f * strength, 0.2f);
        }
    }

    private void arrow(float x, float z, float dx, float dz, float s, int c, float a) {
        float l = (float) Math.hypot(dx, dz);
        if (l < 1e-4f) return;
        dx /= l; dz /= l;
        float tx = x + dx * s, tz = z + dz * s;
        world.ribbon(3, new float[]{tx, tz, x - dx * s * .4f - dz * s * .9f, z - dz * s * .4f + dx * s * .9f}, 2, 0.032f, 0.032f, c, a, a, 1, 0.5f);
        world.ribbon(3, new float[]{tx, tz, x - dx * s * .4f + dz * s * .9f, z - dz * s * .4f - dx * s * .9f}, 2, 0.032f, 0.032f, c, a, a, 1, 0.5f);
    }

    void draw() {
        World w = world;
        if (dragging && aimed) ghost.set(0);
        w.time = time;
        float dim = state == INTRO ? 0.55f + 0.45f * smooth(t / 1.4f) : 1;
        w.glow = dim;
        if (shake > 0.01f) { w.cam.x += Math.sin(time * 71) * shake * 0.012f; w.cam.y += Math.sin(time * 83) * shake * 0.012f; }
        w.begin(hall, app.width, app.height);
        marks();
        if (state == AIM && person() && !(mode == TEACH && at().demo)) {
            // The way the coach's stone will come.
            if (answer != null && (at().hand || fails > 0)) { side = 1; path(answer, 0.35f, false); side = 0; }
            if (aimed && aim.reach >= KEEP - 0.6f) path(aim, 1, false);
            else if (mode == LESSON && ghost.reach > KEEP && lesson != 1) path(new Shot(0, ghost.reach, aim.curl), 0.8f, false);
            else if (mode == TEACH && ghost.reach > KEEP && hint != null) path(new Shot(ghost.x, ghost.reach, hint.curl), 0.8f, false);
            else if (mode == TEACH && fails >= 3 && hint != null && hint.curl == aim.curl) path(hint, 0.45f, false);
            else {
                // Two ways a stone can bend; a tap changes between them.
                float a = 0.75f + 0.25f * (float) Math.sin(time * 3.4f);
                path(new Shot(0.0f, 9f, -aim.curl), 0.13f, true);
                path(new Shot(0.0f, 9f, aim.curl), 0.9f * a, true);
            }
        }
        if (state == THINK && plan != null) path(plan, smooth((t - 0.45f) * 4) * 0.7f, plan.reach > 16);
        if (state == RUN && sheet.running != null && sheet.running.moving && sheet.knocks == 0) {
            Stone k = sheet.running;
            sheet.rest(k, rest);
            if (rest[1] < 15.2f && rest[1] - k.z > 0.25f) {
                world.onLight();
                world.disc(2, rest[0], rest[1], 0.5f, 0.5f, 0, cuts[k.side].main, 0.75f, 1.1f);
                world.disc(1, rest[0], rest[1], Ice.R * 1.05f, Ice.R * 1.05f, 0, 0xFFFFFF, 0.85f, 0.18f);
            }
        }
        rings();
        people();
        for (Stone k : sheet.stones) { float a = seen(k); if (a > 0) w.shade(k.x, k.z, cuts[k.side], a, 0); }
        boolean hand = state == AIM && person() && !(mode == TEACH && at().demo);
        if (hand) w.shade(0, 0, cuts[side], 1, 0);
        w.floor();
        for (int pass = 0; pass < 2; pass++) {
            w.stones(pass == 0);
            for (Stone k : sheet.stones) {
                float a = seen(k);
                if (a <= 0) continue;
                float g = state == COUNT ? glow(k) : 1;
                w.stone(k.x, 0, k.z, k.turn, 1, cuts[k.side], pass == 0 ? 0.20f * a : a, g, pass == 0);
            }
            if (hand) w.stone(0, 0, 0, 1.57f - flip * 0.9f, 1, cuts[side], pass == 0 ? 0.2f : 1, 1, pass == 0);
        }
        w.onTop();
        for (float[] d : dust) {
            float k = d[4] / d[5];
            float r = d[6] > 0 ? 0.03f : 0.05f + 0.09f * k;
            w.disc(2, d[0], d[1], r, r * 1.2f, 0, d[6] > 0 ? 0xFFFFFF : 0xDDEEFF, (1 - k) * (d[6] > 0 ? 0.95f : 0.30f), 1.2f);
        }
        w.lights();
        hud();
    }

    private float seen(Stone k) { return Math.max(0, 1 - k.gone) * (state == OVER && mode != PUZZLE ? 1 - smooth(t * 1.2f - 0.3f) : 1); }

    private float glow(Stone k) {
        int s = countTotal > 0 ? 0 : 1;
        if (countTotal == 0) return 0.75f;
        if (k.side != s) return 0.45f;
        for (int i = 0; i < Math.abs(countTotal); i++) if (ranked(s, i) == k) return i < counted ? 1.75f : 1.1f;
        return 0.45f;
    }

    /** Gold rings of light: the stone or the place the coach talks about. */
    private void rings() {
        float a = cardA * (0.75f + 0.25f * (float) Math.sin(time * 4)), x = 0, z = -1, r = Ice.R * 1.7f;
        if (state == LOOK && reason != null && reason.z > 0) {
            x = reason.x; z = reason.z;
            float hit = (throwsMade.get(reason.at).firstKnock - lookFrom) / SLOW;
            a *= reason.missing ? smooth((t - (lookTo - lookFrom) / SLOW) * 3) : 1 - smooth((t - hit) * 3);
        }
        else if (state == AIM && person() && mode == TEACH && !at().demo && (at().hand || fails > 1)) {
            Lessons.Round q = at();
            Stone foe = Coach.best(sheet, 1), me = Coach.best(sheet, 0);
            if (q.kind == Coach.HIT && foe != null) { x = foe.x; z = foe.z; }
            else if (q.kind == Coach.GUARD && spot != null) { x = spot[0]; z = spot[1]; }
            else if (q.kind == Coach.SECOND) { x = me != null && me.x > 0 ? -0.55f : 0.55f; z = 13; r = 0.4f; }
            else { x = 0; z = 13; r = 0.4f; }
        } else if (state == AIM && mode == MATCH && card != null && advice != null && tipped && !(dragging && aimed && advice.kind != Coach.GUARD)) { x = advice.x; z = advice.z; if (advice.kind != Coach.HIT && advice.kind != Coach.GUARD) r = 0.4f; }
        if (z < 0 || a <= 0) return;
        world.onLight();
        world.disc(2, x, z, r * 2.0f, r * 2.0f, 0, 0xFF9A00, 0.55f * a, 1.1f);
        world.disc(1, x, z, r, r, 0, 0xFFA000, 0.75f * a, 0.2f);
    }

    /** Swept streaks and frost. */
    private void marks() {
        world.onLight();
        for (int i = 0; i + 2 < sheet.frost.length; i += 3) {
            float x = sheet.frost[i], z = sheet.frost[i + 1], r = sheet.frost[i + 2];
            world.disc(6, x, z, r * 1.15f, r * 1.15f, 0, 0xE8F4FF, 0.85f, 1);
        }
        if (trail.size() > 1) {
            int n = Math.min(trail.size(), 190);
            float[] p = new float[n * 2];
            for (int i = 0; i < n; i++) { p[i * 2] = trail.get(i)[0]; p[i * 2 + 1] = trail.get(i)[1]; }
            float a = state == RUN ? 0.28f : 0.28f * Math.max(0, 1 - t);
            if (a > 0) world.ribbon(3, p, n, 0.18f, 0.18f, 0xBFE4FF, a, a, 1, 0.5f);
        }
    }

    private void people() {
        if (state == AIM || state == THINK || (state == RUN && t < 0.7f)) {
            Stone k = state == RUN ? sheet.running : null;
            float x = k == null ? 0 : k.x, z = k == null ? 0 : k.z, a = state == RUN ? 1 - smooth((t - 0.12f) / 0.50f) : smooth(t * 2.5f);
            if (k != null && !k.in) a = 0;
            // The thrower lies stretched behind the stone, hand on the handle, and lets go.
            if (mode == TEACH && at().demo) { if (state == AIM) a = 0; }
            kit.figure(x - 1.0f, z - 0.75f - (state == RUN ? t * 0.55f : 0), 1, beast[side], cuts[side].main, -1, state == RUN ? -t * 0.6f : 0.05f * (float) Math.sin(time * 2), 0.6f, 0.80f * a);
        }
        if (state == RUN && sheet.running != null && sheet.running.in && sheet.knocks == 0) {
            Stone k = sheet.running;
            float a = smooth(Math.min((k.z - 1.0f) / 0.8f, (t - 0.55f) / 0.35f)) * (k.moving ? 1 : 0);
            int m = k.x < -0.35f ? -1 : 1;
            float sw = (float) Math.sin(sweepPhase * 2.2f) * sweepShow;
            float bx = k.x + sw * 0.15f, bz = k.z + 0.36f - 0.15f * (1 - sweepShow);
            kit.figure(Kit.standX(bx, m), Kit.standZ(bz), m, beast[k.side], cuts[k.side].main, k.side == 0 ? save.kit[Data.BROOM] : 0, -sw * 0.05f, (float) Math.sin(time * 5) * 0.25f + sw * 0.3f, 0.80f * a);
        }
    }

    // ---- Board ---------------------------------------------------------------------------------------------------

    private float boardW() { return 26; }

    /** Middle of the pane of an end. */
    private float[] slot(int e) {
        int n = Math.max(ends, end + (state == OVER ? 0 : 1));
        float w = boardW(), x0 = 210 - (n - 1) * (w + 2) / 2;
        return new float[]{x0 + e * (w + 2), ui.top + 27};
    }

    private void hud() {
        float y = ui.top + 27;
        // The way out: a small pointed window.
        if (state != OVER) { ui.pane(21, 25, y, 14 - press, 19 - press, 0x2A5C9C, 1 - press * 0.4f, 0.95f); kit.sign(Kit.BACK, 25, y + 2, 8, 0xFFFFFF, 0.95f); }
        if (mode == MATCH || mode == PAIR) board(y);
        if (mode == PUZZLE) {
            int need = Puzzles.need(which), have = Math.max(0, sheet.count());
            for (int i = 0; i < need; i++) {
                float x = 210 - (need - 1) * 17 + i * 34;
                boolean lit = i < have;
                ui.soft(x - 17, y - 17, 34, 34, 17, lit ? cuts[0].main : 0x05070C, lit ? 0.8f : 0.6f, 8);
                ui.gem(kit.stones, x, y, 15, cuts[0], 0, lit ? 1 : 0.30f);
                ui.ring(x, y, 16, 1.8f, 0xFFFFFF, lit ? 1 : 0.55f);
            }
        }
        if (mode == LESSON) guide();
        if (mode == TEACH) lessonHud(y);
        if (coached && (mode == LESSON || mode == TEACH) && !closing) {
            ui.pane(22, 366, y, 25 - (press == 2 ? 1 : 0), 15, 0x2A5C9C, press == 2 ? 0.6f : 1, 0.95f);
            ui.print = true; ui.text("Skip", 366, y, 14, 0.5f, 0xFFFFFF, 1, false); ui.print = false;
        }
        if (switchable()) {
            ui.soft(352, y - 22, 44, 44, 22, 0x05070C, 0.5f, 6);
            kit.head(Kit.COACH, 374, y - 2, press == 3 ? 40 : 44, coached ? 1 : 0.5f, 1);
            if (!coached) { ui.line(360, y + 14, 388, y - 14, 5, 0x05070C, 1); ui.line(360, y + 14, 388, y - 14, 2.6f, 0xFFFFFF, 1); }
        }
        if (state == LOOK) {
            // Dark edges and a word say that this is a look back.
            ui.soft(-40, ui.h - 70, 480, 140, 0, 0x05070C, 0.6f, 40);
            ui.print = true;
            kit.text("Slow replay", 200, ui.h - ui.bottom - 40, 18, 0.5f, 0xFFFFFF, 0.75f + 0.25f * (float) Math.sin(time * 4), false);
            kit.text("Tap to skip", 200, ui.h - ui.bottom - 17, 13, 0.5f, 0xD8E4F4, 0.9f, false);
            ui.print = false;
        }
        if (cardA > 0.02f && state != OVER) kit.card(written, ui.top + (mode == MATCH ? 97 : 70), cardA);
        if (state == OVER) finale();
    }

    private void board(float y) {
        int n = Math.max(ends, end + (state == OVER ? 0 : 1));
        float w = boardW(), l = slot(0)[0] - w / 2, r = slot(n - 1)[0] + w / 2;
        ui.soft(l - 52, y - 24, r - l + 104, 60, 22, 0x05070C, 0.50f, 10);
        for (int s = 0; s < 2; s++) {
            float x = s == 0 ? l - 27 : r + 27;
            boolean on = side == s && (state == AIM || state == THINK || state == RUN);
            if (on) ui.ring(x, y, 25, 2.2f, 0xFFFFFF, 0.55f + 0.35f * (float) Math.sin(time * 4));
            ui.pane(20, x, y, 22, 22, s == 0 ? cuts[0].main : 0xF0A020, 1, 1);
            ui.italic = true;
            ui.weightUp = 0.28f; ui.text("" + points(s), x, y, 25, 0.5f, 0x1A0C10, 0.75f, false);
            ui.weightUp = 0; ui.text("" + points(s), x, y, 25, 0.5f, 0xFFFFFF, 1, false);
            ui.italic = false;
        }
        for (int e = 0; e < n; e++) {
            float[] p = slot(e);
            int v = e < end ? result[e] : 0;
            int c = v > 0 ? cuts[0].main : v < 0 ? 0xF0A020 : 0x6F8FB8;
            ui.pane(22, p[0], p[1], w / 2, 18, c, e < end ? 1 : e == end ? 0.32f : 0.0f, 1);
            pips(p[0], p[1], e == end && state == COUNT ? counted - flying.size() : Math.abs(v));
            if (e == end && state != OVER) ui.rule(p[0] - w / 2, p[1] - 18, w, 36, 1.4f, 0xFFE9B0, 0.85f);
        }
        for (float[] f : flying) {
            float k = smooth(f[4]), x = f[0] + (f[2] - f[0]) * k, yy = f[1] + (f[3] - f[1]) * k - (float) Math.sin(k * Math.PI) * 40;
            int c = f[6] == 0 ? cuts[0].main : 0xF7A516;
            ui.soft(x - 15, yy - 15, 30, 30, 15, c, 0.7f, 9);
            ui.circle(x, yy, 6, Kit.mix(c, 0xFFFFFF, 0.55f), 1);
        }
        // Stones still to be thrown, in the order they will come.
        if (state == OVER || state == COUNT) return;
        int left = total() - thrown;
        float step = 15, x0 = 210 - (total() - 1) * step / 2;
        for (int i = 0; i < total(); i++) {
            int s = i % 2 == 0 ? first : 1 - first;
            float x = x0 + i * step, yy = y + 30;
            if (i < thrown) { ui.circle(x, yy, 2, 0x8FA2BC, 0.6f); continue; }
            boolean now = i == thrown && state != RUN;
            if (i == total() - 1 && coached) { ui.soft(x - 10, yy - 10, 20, 20, 10, 0xFFC040, 0.55f, 5); ui.ring(x, yy, 9.5f, 1.8f, 0xFFE08A, 1); }
            kit.ui.gem(kit.stones, x, yy, now ? 7.5f : 5.6f, cuts[s], 0, 1);
        }
    }

    private void pips(float x, float y, int n) {
        float[][] at = {{}, {0, 0}, {0, -6, 0, 6}, {0, -9, 0, 0, 0, 9}, {-5, -6, 5, -6, -5, 6, 5, 6}, {-5, -8, 5, -8, 0, 0, -5, 8, 5, 8}};
        float[] a = at[Math.min(n, 5)];
        for (int i = 0; i + 1 < a.length; i += 2) ui.circle(x + a[i], y + a[i + 1], 3.1f, 0xFFFFFF, 1);
    }

    /** Which throws are still to come in a lesson, the last one in gold, and how far the lesson is. */
    private void lessonHud(float y) {
        int n = Lessons.ALL[which].length;
        for (int i = 0; i < n; i++) ui.pane(20, 200 - (n - 1) * 11 + i * 22, y - 8, 8, 8, cuts[0].main, i < round || closing ? 1 : i == round ? 0.35f : 0, 0.95f);
        Lessons.Round r = at();
        if (!closing && state != SAY) {
            int all = r.demo ? 1 : r.reply ? 2 : 1, first = r.demo ? 1 : 0;
            for (int i = 0; i < all; i++) {
                float x = 200 - (all - 1) * 11 + i * 22, yy = y + 18;
                if (i < thrown) { ui.circle(x, yy, 2, 0x8FA2BC, 0.8f); continue; }
                if (i == all - 1) { ui.soft(x - 12, yy - 12, 24, 24, 12, 0xFFC040, 0.55f, 5); ui.ring(x, yy, 11.5f, 2, 0xFFE08A, 1); }
                ui.gem(kit.stones, x, yy, 8, cuts[(first + i) % 2], 0, 1);
            }
        }
        // The hand shows the first try, and again after three misses.
        ghost.set(0);
        Shot h = hint;
        if (state != AIM || !person() || r.demo || dragging || h == null || fails == 0 && !r.hand || fails > 0 && fails < 3) return;
        world.cam.project(0, 0, 0, pt);
        float sx = pt[0] / ui.scale(), sy = pt[1] / ui.scale(), tt = t - 0.8f;
        if (tt < 0) return;
        float k = (tt % 3.8f) / 3.8f, a = Math.min(1, Math.min(k * 9, (1 - k) * 6));
        if (h.curl != aim.curl) { float p = k % 0.5f * 2, d = p > 0.35f && p < 0.6f ? 1 : 0; kit.hand(sx + 4, sy + 6 + (1 - d) * 7, 0.95f, d, a); return; }
        float g = smooth((k - 0.16f) / 0.50f), up = (Math.min(h.reach, 15.2f) - START) / 0.0345f;
        if (h.reach > 15.2f) up += (float) (Math.pow((h.reach - 15.2f) * 0.42f * 2.05f + 1, 1 / 2.05) - 1) / 0.42f / 0.0345f;
        kit.hand(sx + 4 + g * h.x / 0.0128f, sy + 6 - g * Math.min(up, sy - 120), 0.95f, k > 0.10f && k < 0.80f ? 1 : 0, a);
        if (k > 0.14f && k < 0.86f) { ghost.set(START + g * (h.reach - START)); ghost.x = h.x * g; }
    }

    /** A glass hand shows the move once in a while, until the move is made. */
    private void guide() {
        float mid = 200, by = ui.h * 0.80f;
        ghost.set(0);
        world.cam.project(0, 0, 0, pt);
        float sx = pt[0] / ui.scale(), sy = pt[1] / ui.scale();
        if (state == AIM && !dragging && t > 0.5f) {
            float k = (handT % 3.4f) / 3.4f;
            float a = Math.min(1, Math.min(k * 9, (1 - k) * 6));
            boolean tap = lesson == 2 && aim.curl > 0;
            if (tap) { float p = k % 0.5f * 2; float d = p > 0.35f && p < 0.6f ? 1 : 0; kit.hand(sx + 4, sy + 6 + (1 - d) * 7, 0.95f, d, a); }
            else {
                float g = smooth((k - 0.16f) / 0.55f), far = lesson == 3 ? 350 : 238;
                kit.hand(sx + 4, sy + 6 - g * far, 0.95f, k > 0.10f && k < 0.80f ? 1 : 0, a);
                if (k > 0.14f && k < 0.86f) ghost.set(lesson == 3 ? 5 + g * 23 : 5 + g * 8.1f);
            }
        }
        if (lesson == 1 && state == RUN && !swept && sheet.running != null) {
            float a = smooth(t * 1.5f);
            kit.hand(mid + 46 * (float) Math.sin(time * 9), by - 40 + 8 * (float) Math.cos(time * 18), 1.0f, 1, a);
        }
        for (int i = 0; i < 4; i++) ui.pane(20, 200 - 33 + i * 22, ui.top + 27, 8, 8, cuts[0].main, i < lesson ? 1 : 0, 0.95f);
    }

    private static final class Ghost { float reach, x; void set(float r) { reach = r; } }
    private final Ghost ghost = new Ghost();

    private void finale() {
        float a = smooth(t * 1.4f - 0.4f), by = ui.h - ui.bottom - 62;
        if (mode == PUZZLE) {
            if (a <= 0) return;
            kit.button(Kit.AGAIN, 130, by, 27 * a, 0x2A5C9C, 0);
            kit.button(Kit.NEXT, 270, by, 35 * a, Kit.RED, 0);
            return;
        }
        if (mode == MATCH) {
            // The rival's window: dark until beaten, then the light comes up in it.
            float lit = won ? firstWin ? smooth((t - 1.0f) / 1.6f) : 1 : save.won[which] ? 1 : 0.42f;
            float w = Math.min(214, (ui.h - 330) * 0.42f), cy = ui.top + 78 + (ui.h - ui.top - ui.bottom) * 0.255f;
            if (coached) { w = Math.min(176, (ui.h - ui.top - ui.bottom - 62 - 110 - tellH() - (won ? 92 : 14)) / 1.32f); cy = ui.top + 62 + w * 0.66f; }
            if (lit > 0) ui.soft(200 - w * 0.8f, cy - w * .9f, w * 1.6f, w * 1.8f, w * .8f, 0xFFE2A0, 0.20f * lit * a, 60);
            kit.beast(rival.beast, 200, cy, w, lit, a);
            if (won) {
                float p = firstWin ? smooth((t - 2.0f) * 1.6f) : 1, py = cy + w * 0.66f + (coached ? 46 : 62);
                if (p > 0) {
                    ui.soft(200 - 60, py - 60, 120, 120, 60, 0xFFE2A0, 0.35f * p, 30);
                    int[] z = Data.PRIZES[which];
                    if (firstWin) kit.prize(which, 200, py, 34 * p * (1 + 0.08f * (float) Math.sin(Math.max(0, 3.14 * (t - 2.0f) * 1.2f)) * (t < 2.9f ? 1 : 0)), save.kit[Data.GLASS], p, 1);
                }
            }
            if (coached && a > 0) tell(cy + w * 0.66f + (won ? 88 : 14), smooth(t * 1.4f - 1.0f));
            if (a > 0) kit.button(won ? Kit.NEXT : Kit.AGAIN, won ? 200 : 268, by, 36 * a, Kit.RED, 0);
            if (a > 0 && !won) kit.button(Kit.BACK, 132, by, 27 * a, 0x2A5C9C, 0);
        } else {
            int s = won ? 0 : 1;
            kit.head(beast[s], 200, ui.h * 0.42f, 230, 1, a);
            ui.gem(kit.stones, 200, ui.h * 0.62f, 40 * a, cuts[s], time * 0.4f, a);
            if (a > 0) { kit.button(Kit.BACK, 132, by, 27 * a, 0x2A5C9C, 0); kit.button(Kit.AGAIN, 268, by, 36 * a, Kit.RED, 0); }
        }
        board(ui.top + 27);
    }

    /** Long matches show their last ends. */
    private int rows() { return Math.min(5, end); }
    private float tellH() { return rows() * 24 + 20 + (offer > 0 ? 88 : 54); }
    private float showY = -99;

    /** The coach's card after a match: what decided each end, and one word for next time. */
    private void tell(float y, float a) {
        float h = tellH(), x0 = 18, w = 364;
        kit.slab(x0, y, w, h, a);
        ui.print = true;
        for (int i = end - rows(), at = 0; i < end; i++, at++) {
            float yy = y + 22 + at * 24;
            int v = result[i], c = v > 0 ? cuts[0].main : v < 0 ? 0xE89010 : 0x8C97AB;
            ui.circle(x0 + 24, yy, 10.5f, c, a);
            ui.text(v == 0 ? "0" : "" + Math.abs(v), x0 + 24, yy, 14, 0.5f, v < 0 || v > 0 && light(c) ? 0x20180C : 0xFFFFFF, a, false);
            String s = reasons[i] == null ? v > 0 ? "Your points" : v < 0 ? "Their points" : "No points" : reasons[i];
            ui.text(s, x0 + 44, yy, 14.5f, 0, Kit.INK, a, false);
        }
        float yy = y + 22 + rows() * 24;
        ui.rect(x0 + 14, yy - 10, w - 28, 1.4f, 0, Kit.INK, 0.35f * a);
        kit.head(Kit.COACH, x0 + 30, yy + 17, 46, 1, a);
        ui.text(word, x0 + 60, yy + 15, 15, 0, Kit.INK, a, false);
        if (offer > 0) {
            showY = yy + 47;
            ui.pane(22, 306, showY, 62, 16, 0x147A6A, 1, a);
            ui.text("Show me", 306, showY, 15, 0.5f, 0xFFFFFF, a, false);
        }
        ui.print = false;
    }

    private static boolean light(int c) { return (c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255) > 1750; }

    /** For checks: the state in words. */
    String state() { return new String[]{"intro", "aim", "run", "rest", "think", "count", "over", "say", "look"}[state] + " side " + side + " end " + end + " thrown " + thrown + " score " + points(0) + "-" + points(1); }
    boolean aiming() { return state == AIM && person(); }
    boolean finished() { return state == OVER; }
    boolean running() { return state == RUN; }
    int side() { return side; }
    int lesson() { return lesson; }
    int round() { return round; }
    Shot hint() { return hint; }
    Coach.Advice advice() { return advice; }
    int fails() { return fails; }
    boolean passed() { return passed; }
    String card() { return card; }
    Coach.Reason reason() { return reason; }
    java.util.List<Coach.Throw> made() { return throwsMade; }
    /** For checks: the last end is over, with three stones counting for one side. */
    void demo(boolean mine) {
        int s = mine ? 0 : 1;
        sheet.stones.clear();
        float[] at = {0.1f, 13.1f, s, 0.5f, 12.6f, s, -0.6f, 13.5f, s, 0.2f, 14.3f, 1 - s, -1.1f, 12.4f, 1 - s, -0.2f, 10.4f, 1 - s};
        for (int i = 0; i < at.length; i += 3) { Stone k = new Stone((int) at[i + 2], at[i], at[i + 1]); sheet.stones.add(k); }
        for (int i = 0; i < ends; i++) result[i] = 0;
        end = ends - 1; thrown = total(); state = REST; t = 0;
    }

    int left() { return total() - thrown - 1; }
    float restZ() { return rest[1]; }
    int remaining() { return total() - thrown; }
}
