package bone.game;

import bone.audio.Sound;
import bone.gfx.*;
import bone.sim.*;
import java.util.ArrayList;

/** Everything between two touches of the glass: the pages, the matches, what is kept. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int HOME = 0, ROAD = 1, RIVAL = 2, MATCH = 3, RESULT = 4, PRIZE = 5, TEAM = 6, COACH = 7, LESSON = 8;

    final Platform platform;
    public final Sound sound;
    public final Save save = new Save();
    public Ui ui;
    public World world;
    public Play play;
    Coach coach;
    public int screen = HOME;
    /** Which match is looked at. */
    public int match;
    private float age, clock;
    private boolean paused, away;
    private int w = 1, h = 1;
    private float top, bottom;

    public App(Platform p) {
        platform = p;
        sound = new Sound();
        save.read(p.load());
        sound.soundOn = save.sound;
        sound.musicOn = save.music;
        match = suggested();
    }

    void keep() { platform.save(save.text()); }

    void tick(float strength) { if (save.sound) platform.tick(strength); }

    // ---- Touch: comes in on another thread, is used with the next picture ----

    private static final class Touch { int kind, id; float x, y, t; }

    private final ArrayList<Touch> waiting = new ArrayList<Touch>();
    private final long born = System.nanoTime();
    /** Robots bring their own time. */
    public float robotTime = -1;

    public void touch(int kind, int id, float x, float y) {
        Touch t = new Touch();
        t.kind = kind;
        t.id = id;
        t.x = x;
        t.y = y;
        t.t = robotTime >= 0 ? robotTime : (System.nanoTime() - born) / 1e9f;
        synchronized (waiting) { waiting.add(t); }
    }

    private static final class Press { String id; float x0, y0, x1, y1; }

    /** What can be pressed: the picture last shown, and the one being made. */
    private ArrayList<Press> shown = new ArrayList<Press>(), making = new ArrayList<Press>();
    private String held, clicked;
    private int heldBy = -1;
    private float downX, downY, atX, atY;
    /** A swipe over a page that hit no button: -1 or 1. */
    private int swiped;
    private boolean pokedAny;
    private float pokeX, pokeY;

    private Press at(float x, float y) {
        for (int i = shown.size() - 1; i >= 0; i--) {
            Press p = shown.get(i);
            if (x >= p.x0 && x <= p.x1 && y >= p.y0 && y <= p.y1) return p;
        }
        return null;
    }

    private void touches() {
        ArrayList<Touch> now;
        synchronized (waiting) {
            if (waiting.isEmpty()) return;
            now = new ArrayList<Touch>(waiting);
            waiting.clear();
        }
        for (Touch t : now) {
            float x = ui.ux(t.x), y = ui.uy(t.y);
            boolean game = (screen == MATCH || screen == LESSON) && !paused && play != null;
            if (t.kind == DOWN) {
                Press p = at(x, y);
                if (p != null || !game) {
                    if (heldBy >= 0) continue;
                    heldBy = t.id;
                    held = p == null ? null : p.id;
                    downX = x;
                    downY = y;
                    atX = x;
                    atY = y;
                    if (p != null) sound.play("tap", 0.35f, 1, 0);
                    continue;
                }
            } else if (t.id == heldBy) {
                if (t.kind != CANCEL) { atX = x; atY = y; }
                if (t.kind == MOVE) continue;
                heldBy = -1;
                if (t.kind == UP) {
                    Press p = at(x, y);
                    if (held != null) { if (p != null && p.id.equals(held)) clicked = held; }
                    else if (Math.abs(x - downX) > 110 && Math.abs(x - downX) > Math.abs(y - downY)) swiped = x < downX ? 1 : -1;
                    else if (U.len(x - downX, y - downY) < 40) { pokedAny = true; pokeX = x; pokeY = y; }
                }
                held = null;
                continue;
            }
            if (game) play.touch(t.kind, t.id, x, y, t.t);
        }
    }

    // ---- The device ----

    public void created(Gl gl) {
        ui = new Ui(gl);
        world = new World(gl);
        staged = -1;
        if (play != null) play = null;
        if (screen == MATCH || screen == LESSON) {
            // The picture memory is lost, and the match with it: back to where it can begin again.
            screen = RIVAL;
            paused = false;
        }
        if (w > 1) resized(w, h);
    }

    public void insets(float top, float bottom) {
        this.top = top;
        this.bottom = bottom;
        if (ui != null && w > 1) ui.size(w, h, top, bottom);
    }

    public void resized(int w, int h) {
        this.w = w;
        this.h = h;
        world.size(w, h);
        ui.size(w, h, top, bottom);
    }

    public void foreground() { away = false; sound.away = false; }

    public void background() {
        away = true;
        sound.away = true;
        backOut = true;
        keep();
    }

    private volatile boolean backOut, backPressed;

    public void back() { backPressed = true; }

    private void goBack() {
        switch (screen) {
            case HOME: platform.exit(); break;
            case MATCH: if (paused) paused = false; else pause(); break;
            case LESSON: lessonLeft(); break;
            case RESULT: go(ROAD); break;
            case PRIZE: go(RIVAL); break;
            case RIVAL: go(ROAD); break;
            default: go((cameFrom == RIVAL || cameFrom == RESULT) && (screen == TEAM || screen == COACH) ? RIVAL : HOME);
        }
    }

    private int cameFrom;

    // ---- From page to page ----

    private Runnable then;
    private float fade = 1;
    private static final float FADE = 0.16f;

    /** Dips to dark and does it there. */
    private void turn(Runnable r) { if (then == null) then = r; }

    void go(final int to) {
        turn(new Runnable() { public void run() { show(to); } });
    }

    private void show(int to) {
        cameFrom = screen;
        screen = to;
        age = 0;
        play = null;
        coach = null;
        paused = false;
        staged = -1;
        if (to == ROAD) page = match / Places.EACH;
        if (to == TEAM) shelf = tab = 0;
    }

    private int page;

    /** The match the big button offers. */
    int suggested() {
        // A team that has been too hard so far may wait: the one after it comes first.
        for (int i = 0; i < Places.ALL; i++) if (!save.won[i] && save.tries[i] < Save.TRIES && save.open(i)) return i;
        if (!save.finished()) return save.next();
        for (int i = 0; i < Places.ALL; i++) if (!save.crown[i]) return i;
        return Places.ALL - 1;
    }

    private Runnable toRival(final int m) {
        return new Runnable() { public void run() { match = m; show(RIVAL); } };
    }

    // ---- Matches ----

    private int seed = 1;

    Rink rink(int m) { return Places.rink(m / Places.EACH, m % Places.EACH); }

    static final float PERIOD = 45;

    /** Starts the match, or the one lesson that helps most before it. */
    private void faceOff() {
        final int l = Rivals.ALL[match].lesson;
        if (save.coach && l >= 0 && !save.learnt[l]) turn(new Runnable() { public void run() { startLesson(l, true); } });
        else turn(new Runnable() { public void run() { startMatch(); } });
    }

    public void startMatch() {
        Rivals.Team t = Rivals.ALL[match];
        int place = match / Places.EACH;
        save.tries[match]++;
        save.begun = true;
        keep();
        Style home = home();
        Match m = new Match(rink(match), save.kinds(), t.kinds, home, save.gentle ? t.style.gentle() : t.style, PERIOD, match * 97 + save.tries[match] * 13 + seed);
        show(MATCH);
        sound.fresh();
        play = new Play(this, world, m, place, Gear.team(save), Gear.rival(save, t.coat), Gear.puck(save.worn[Gear.PUCK]), Gear.keeper(save));
        play.wide = save.wide ? 1.25f : 1.05f;
        play.say(match == 0 && !save.won[0] ? Play.LANDS : save.tries[match] == 1 && match % Places.EACH == 0 ? Places.NEWS[place] : Rivals.ALL[match].name, Ui.PALE, 1.8f);
    }

    /** How the person's team-mates and keeper play: the same in every match. */
    public static Style home() { return new Style().feet(0.93f).mind(0.2f, 0.8f, -0.1f, 0.7f).defend(0.25f, 1, 1).keeper(2.6f, 0.16f, 1.10f); }

    private boolean before;

    void startLesson(int l, boolean before) {
        this.before = before;
        Match m = Coach.match(l, save.kinds(), 5 + l);
        show(LESSON);
        play = new Play(this, world, m, Coach.place(l), Gear.team(save), Gear.rival(save, Rivals.ALL[0].coat), Gear.puck(save.worn[Gear.PUCK]), Gear.keeper(save));
        play.lookBacks = false;
        coach = new Coach(l, play);
    }

    /** A lesson has come to its end. */
    void taught(final int l, boolean understood) {
        save.learnt[l] = true;
        if (understood) save.passed[l] = true;
        keep();
        sound.play("cheer", 0.4f, 1, 0);
        turn(new Runnable() { public void run() { if (before) startMatch(); else show(COACH); } });
    }

    private void lessonLeft() {
        if (coach == null) return;
        // Skipping counts: nobody is made to sit through it twice.
        save.learnt[coach.which] = true;
        keep();
        coach.over = true;
        turn(new Runnable() { public void run() { if (before) startMatch(); else show(COACH); } });
    }

    private void pause() {
        if (play == null || play.m.state == Match.OVER) return;
        paused = true;
        play.letGo();
    }

    /** A touch while looking back or during the sweep. */
    void skip() {
        if (play == null) return;
        if (play.lookingBack()) play.skipLook();
        else if (play.swept) play.nextPeriod();
    }

    private String halfWord;

    void intermission(Play p) {
        halfWord = p.m.period == 3 ? "Still level. Now the next goal wins!" : p.m.period == 4 ? "The keepers are cold and go home. Shoot from anywhere!" : p.m.period > 4 ? "Nobody is in the goals. Just shoot!" : advice(p, false);
        sound.play("horn", 0.5f, 1, 0);
    }

    // ---- What the coach says ----

    /** Advice that is no lesson of its own, and where the plain sayings begin. */
    private static final int CUT = Coach.COUNT, BACK = CUT + 1, SAYING = 20;
    private int adviceLesson = -1, lastEnd = -1;

    /** The one thing that would have helped most in this match, true by the numbers. */
    private String advice(Play p, boolean end) {
        int[] c = p.count;
        float[] weight = new float[Coach.COUNT + 2];
        for (int[] g : p.m.goals) if (g[0] == 1 && g[1] != Match.REBOUND && g[1] != Match.EMPTY && g[1] != Match.OTHER) weight[3] += p.m.score[1] > p.m.score[0] ? 1 : 0.7f;
        int slid = 0;
        for (int[] g : p.m.goals) if (g[0] == 0 && g[1] == Match.SLID) slid++;
        weight[1] = c[Play.STILL] - 1.5f * slid;
        weight[2] = 1.6f * c[Play.WHITE];
        weight[7] = 0.6f * c[Play.KNOCKED] - 0.8f;
        weight[4] = 0.8f * c[Play.MISSED];
        weight[5] = 0.6f * c[Play.LOOSE];
        for (int[] g : p.m.goals) if (g[0] == 1 && g[1] == Match.REBOUND) weight[BACK] += p.m.score[1] > p.m.score[0] ? 2 : 1;
        weight[CUT] = 0.7f * c[Play.CUT];
        // A clear win is praised, not corrected.
        int across = 0;
        for (int[] g : p.m.goals) if (g[0] == 0 && sort(g) == Play.ACROSS) across++;
        // Nobody who has just done it is told to do it.
        boolean knows = across > 0 && 2 * across >= p.m.score[0];
        if (knows) weight[1] = 0;
        int best = -1;
        for (int i = 0; i < weight.length; i++) if (weight[i] >= 2 && i != save.lastAdvice && !(end && i == lastEnd) && (best < 0 || weight[i] > weight[best])) best = i;
        if (end && p.m.score[0] - p.m.score[1] >= 3) best = -1;
        adviceLesson = best == CUT ? 1 : best == BACK ? -1 : best;
        if (best >= 0) save.lastAdvice = best;
        if (end && best >= 0) lastEnd = best;
        if (best < 0) {
            int k = 0;
            boolean lost = p.m.score[0] < p.m.score[1];
            String[] say = new String[8];
            if (lost) {
                say[0] = across == 0 ? "Pass across their goal, then shoot at once." : "Once more! Pass across, then shoot at once.";
                say[1] = "Shots are weak while you skate sideways. Pass across instead.";
                say[2] = "Make their keeper slide, then shoot at once.";
            } else {
                // The same goals as in the list on the card.
                int won = 0, round = 0, plain = 0;
                for (int[] g : p.m.goals) if (g[0] == 0) { int r = sort(g); if (r == Match.SLID) plain++; if (r == Play.ACROSS + 2) won++; if (r == Play.ACROSS + 3) round++; }
                if (across > 0) say[0] = (across == 1 ? "A goal" : across + " goals") + " straight after a pass across. That is the way!";
                if (won > 1) say[1] = won + " goals right after you won the puck. Their keeper had no time.";
                if (round > 0) say[2] = "You skated round their keeper. He slides late, that is why it works.";
                if (plain > 0) say[3] = plain == 1 ? "You shot while their keeper was out of place. More of that!" : plain + " goals while he was out of place. A pass across opens it too.";
                say[4] = "A pass across makes their keeper slide. Shoot at once then.";
                say[5] = "Shots are weak while you skate sideways. A pass is quicker.";
                say[6] = "Look for the pale trail: that pass should get there.";
            }
            // Never the same twice running, at half-time or at the end.
            while (say[k] == null || k + SAYING == save.lastAdvice || end && k + SAYING == lastEnd) k++;
            save.lastAdvice = k + SAYING;
            if (end) lastEnd = k + SAYING;
            return say[k];
        }
        int k;
        switch (best) {
            case BACK: return "They scored from a rebound. Skate back and clear the puck.";
            case CUT: return "They cut out " + c[Play.CUT] + " passes. A red ring means: he is in the way.";
            case 1: k = c[Play.STILL]; return k + " shots at a keeper standing still. Pass across first.";
            case 2: k = c[Play.WHITE]; return "White ice slowed " + k + (k == 1 ? " pass." : " passes.") + " Look for black ice.";
            case 3: return "They came through too easily. Get in front of him, then lunge.";
            case 4: return c[Play.MISSED] + " lunges from too far away. Wait until he is close.";
            case 5: return "Their keeper dropped " + c[Play.LOOSE] + " pucks. Be there and shoot again.";
            default: k = c[Play.KNOCKED]; return k + " times knocked off the puck. Turn round when they lean.";
        }
    }

    // ---- After a match ----

    private Match done;
    private boolean wonNow, firstWin, crownNow;
    private String remark;
    private int remarkLesson = -1;

    private void finish() {
        done = play.m;
        wonNow = done.score[0] > done.score[1];
        firstWin = wonNow && !save.won[match];
        crownNow = wonNow && done.score[0] - done.score[1] >= 3 && !save.crown[match];
        remark = advice(play, true);
        remarkLesson = adviceLesson;
        if (wonNow) {
            save.won[match] = true;
            if (done.score[0] - done.score[1] >= 3) save.crown[match] = true;
            int p = Gear.PRIZE[match];
            if (p >= 0) save.owned[p] = true;
            if (save.lastAdvice < SAYING) { String t = tip(save.lastAdvice); remark = "You won! Next time: " + Character.toLowerCase(t.charAt(0)) + t.substring(1) + "."; }
        }
        if (firstWin && save.finished()) { remark = "Every team on the road is beaten! Now win the crowns."; remarkLesson = -1; }
        keep();
    }

    private static String tip(int l) {
        switch (l) {
            case BACK: return "Skate back for the rebound";
            case CUT: return "Wait until the red ring is gone";
            case 1: return "Pass across before you shoot";
            case 2: return "Pass over black ice";
            case 3: return "Get in front of him, then lunge";
            case 4: return "Lunge only when he is close";
            case 5: return "Shoot again after a save";
            default: return "Turn right round when they lean back";
        }
    }

    // ---- One picture ----

    private float step;

    public void frame(float dt) {
        if (ui == null) return;
        dt = Math.min(dt, 0.05f);
        step = dt;
        clock += dt;
        if (world != null) world.clock = clock;
        age += dt;
        swiped = 0;
        pokedAny = false;
        clicked = null;
        if (backOut) { backOut = false; if (screen == MATCH && play != null && !paused && !play.lookingBack()) pause(); }
        touches();
        if (backPressed) { backPressed = false; if (then == null) goBack(); }
        if (then != null) {
            fade += dt / FADE;
            clicked = null;
            if (fade >= 1) { fade = 1; Runnable r = then; then = null; r.run(); }
        } else fade = Math.max(0, fade - dt / FADE);

        ArrayList<Press> s = shown;
        shown = making;
        making = s;
        making.clear();

        if (screen == MATCH || screen == LESSON) running(dt);
        else {
            stage();
            idle(dt);
        }
        music();
        world.draw();
        glass();
        if (fade > 0) ui.shade(fade * fade);
        ui.draw();
        s = shown;
        shown = making;
        making = s;
    }

    private void running(float dt) {
        if (play == null) return;
        if (!paused && then == null) {
            float k = 1;
            if (coach != null && !coach.over) k = coach.run(dt);
            play.run(dt * k);
            if (coach == null && play.m.state == Match.OVER && play.m.time < 9) {
                // Written down at once: leaving now, or the phone going off, costs no win.
                if (overFor == 0) finish();
                overFor += dt;
                if (overFor > 2.6f) { sound.play(wonNow ? "cheer" : "aww", 0.8f, 1, 0); go(RESULT); }
            } else overFor = 0;
        } else play.still();
    }

    private float overFor;

    private void music() {
        int t = Sound.MENU;
        if (screen == MATCH || screen == LESSON) {
            // A goal of one's own, and the last whistle of a match won, bring in the whole band.
            t = play != null && !paused && play.sweep < 0 && (play.m.state == Match.GOAL && play.m.scorer == 0 || play.m.state == Match.OVER && play.m.score[0] > play.m.score[1]) ? Sound.PARTY : Sound.PLAY;
        }
        if (screen == RESULT || screen == PRIZE) t = wonNow ? Sound.PARTY : Sound.MENU;
        sound.music(t);
        if (play != null) sound.lively(paused || play.sweep >= 0 ? 0 : play.m.sudden || play.m.period == 3 && play.m.clock < 20 ? 1 : play.m.period == 3 ? 0.8f : play.m.period == 2 ? 0.5f : 0.25f);
    }

    // ---- The pages' ice ----

    private static final class Model {
        Actor a;
        float s, face, topple;
        boolean glad, glum, bounce;
    }

    private final ArrayList<Model> models = new ArrayList<Model>();
    /** What the ice was laid out for. */
    private int staged = -1;
    private int stagedKey;
    private Rink empty;

    private Model stand(String kind, Coat c, float x, float z, float face, float scale) {
        Model m = new Model();
        m.a = new Actor(kind, c);
        m.a.x = x;
        m.a.z = z;
        m.a.face = m.face = face;
        m.a.scale = scale;
        m.a.fine = true;
        m.s = models.size() * 2.3f + 0.7f;
        models.add(m);
        world.actors.add(m.a);
        return m;
    }

    private static final float[][] NONE = new float[0][];
    /** Where the six teams of a page stand, near to far. */
    /** On tall narrow screens the outer two stand closer in and further back, so that all three are whole. */
    private float slim() { return U.mix(0.72f, 1, U.step(0.45f, 0.60f, ui.wide / ui.tall)); }
    private float behind() { return 1.6f * (1 - U.step(0.45f, 0.60f, ui.wide / ui.tall)); }

    static final float[][] STAND = {{-1.7f, 5.4f}, {1.7f, 3.4f}, {-1.75f, 0.8f}, {1.8f, -2.2f}, {-1.8f, -5.6f}, {1.8f, -9.4f}};

    private void stage() {
        int key = screen * 1000000 + (screen == ROAD ? page : screen == TEAM ? pick * 10 + tab + 7 * (save.worn[0] + 50 * save.worn[1] + 7 * save.worn[2] + 3 * save.worn[3]) + 991 * (save.line[0] + 6 * save.line[1] + 36 * save.line[2]) : match);
        if (staged == key) return;
        boolean same = staged >= 0 && staged / 1000000 == screen && screen == TEAM;
        staged = key;
        int place = screen == ROAD ? page : screen == HOME ? suggested() / Places.EACH : match / Places.EACH;
        if (!same) {
            empty = new Rink(8.4f, 17.5f, place == 1 || place == 5 ? 0.78f : 0.18f, 1, 0, 0, NONE, NONE);
            Places.dress(world, place, empty, false);
            world.lines = 0;
        }
        world.actors.clear();
        models.clear();
        Coat mine = Gear.team(save);
        switch (screen) {
            case HOME:
                for (int i = 0; i < 3; i++) stand(save.kinds()[i].id(), mine, (i == 0 ? 0 : i == 1 ? -1.55f : 1.6f) * slim(), i == 0 ? 6.6f : (5.6f - 0.3f * i) - behind(), i == 0 ? 0.1f : i == 1 ? 0.35f : -0.3f, 1);
                break;
            case ROAD:
                for (int i = 0; i < Places.EACH; i++) {
                    int n = page * Places.EACH + i;
                    Rivals.Team t = Rivals.ALL[n];
                    boolean open = save.open(n);
                    Model m = stand(best(t.kinds).id(), open ? Gear.rival(save, t.coat) : FROST, STAND[i][0], STAND[i][1], i % 2 == 0 ? 0.35f : -0.35f, 0.98f);
                    m.a.fine = i < 3;
                    if (save.won[n]) { m.topple = i % 2 == 0 ? 1.42f : -1.42f; m.glum = true; }
                }
                break;
            case RIVAL: {
                Rivals.Team t = Rivals.ALL[match];
                for (int i = 0; i < 3; i++) stand(t.kinds[i].id(), Gear.rival(save, t.coat), (i == 0 ? 0 : i == 1 ? -1.6f : 1.6f) * slim(), i == 0 ? 6.2f : 5.4f - 0.25f * i - behind(), i == 0 ? -0.08f : i == 1 ? 0.35f : -0.4f, 1);
                break;
            }
            case RESULT:
                // At the end of the road the coach stands beside the captain.
                boolean last = wonNow && firstWin && save.finished();
                for (int i = 0; i < 3; i++) {
                    Model m = stand(save.kinds()[i].id(), mine, (i == 0 ? last ? -0.75f : 0 : last ? i == 1 ? -1.9f : 0.05f : i == 1 ? -1.6f : 1.6f) * slim(), i == 0 ? 6.2f : (last ? 4.4f : 5.4f) - behind(), i == 0 ? 0 : i == 1 ? 0.3f : -0.3f, 1);
                    m.glad = m.bounce = wonNow;
                    m.glum = !wonNow;
                }
                if (last) stand("coach", Play.COACH, 0.75f * slim(), 6.2f, -0.1f, 1.0f).bounce = true;
                break;
            case PRIZE: {
                Gear.Item p = Gear.ALL[Math.max(0, Gear.PRIZE[match])];
                show(p, 0, 6.2f, 1.15f);
                break;
            }
            case TEAM:
                if (tab == Gear.KEEPER) stand("keeper", Gear.keeper(save), 0, 6.3f, 0.1f, 1.05f);
                else if (tab == Gear.PUCK) { Model m = stand("thing.puck", Gear.puck(save.worn[Gear.PUCK]), 0, 6.6f, 0, 0.44f); m.a.y = 0.45f; m.a.tiltX = 0; }
                else for (int i = 0; i < 3; i++) {
                    Model m = stand(save.kinds()[i].id(), mine, (i - 1) * 1.28f * slim(), tab == 0 && i == pick ? 6.7f : 5.7f, (1 - i) * 0.25f, 1);
                    m.glad = tab == 0 && i == pick;
                }
                break;
            default:
                stand("coach", Play.COACH, 0, 5.2f, 0.12f, 0.95f);
        }
    }

    private void show(Gear.Item p, float x, float z, float scale) {
        switch (p.type) {
            case Gear.PIECE: stand(Gear.kind(find(p)).id(), Gear.team(save), x, z, 0.1f, scale).glad = true; break;
            case Gear.KEEPER: stand("keeper", new Coat("prize" + p.name, Gear.ALL[save.worn[0]].a, p.b, Gear.ALL[save.worn[1]].a), x, z, 0.1f, scale * 0.95f).glad = true; break;
            case Gear.PUCK: stand("thing.puck", Gear.puck(find(p)), x, z + 0.4f, 0, 0.5f).a.y = 0.45f; break;
            default: {
                Coat c = p.type == Gear.STAIN ? new Coat("prize" + p.name, p.a, p.b, Gear.ALL[save.worn[1]].a) : new Coat("prize" + p.name, Gear.ALL[save.worn[0]].a, Gear.ALL[save.worn[0]].b, p.a);
                stand(save.kinds()[0].id(), c, x, z, p.type == Gear.STICK ? -0.35f : 0.1f, scale).glad = true;
            }
        }
    }

    static int find(Gear.Item p) {
        for (int i = 0; i < Gear.ALL.length; i++) if (Gear.ALL[i] == p) return i;
        return 0;
    }

    private static Kind best(Kind[] k) {
        Kind b = k[0];
        for (Kind q : k) if (q.ordinal() > b.ordinal()) b = q;
        return b;
    }

    private static final Coat FROST = new Coat("frozen", 0xAFC4CE, 0x8FA8B4, 0x93A6AE).plain(0xC4D4DA);

    private void idle(float dt) {
        for (Model m : models) {
            Actor a = m.a;
            float t = clock + m.s * 3;
            if (a.kind.equals("thing.puck")) { a.face += dt * 0.9f; a.tiltX = 0.35f * U.sin(clock * 0.8f); a.tiltZ = 0.45f; continue; }
            a.mood = m.glad ? 1 : m.glum ? -1 : 0;
            if (m.topple != 0) { a.tiltX = m.topple; a.tiltZ = 0.1f; continue; }
            boolean frozen = a.coat == FROST;
            if (frozen) continue;
            a.headTurn = 0.28f * U.sin(t * 0.62f) + 0.10f * U.sin(t * 1.7f);
            a.headNod = 0.05f * U.sin(t * 0.9f) + (m.glum ? 0.28f : 0);
            a.armTurn = 0.10f * U.sin(t * 0.8f);
            a.armLift = m.bounce ? 0.45f + 0.35f * U.sin(t * 3.1f) : 0.03f * U.sin(t * 1.1f);
            a.tiltX = 0.022f * U.sin(t * 0.75f);
            a.tiltZ = 0.016f * U.sin(t * 0.57f);
            a.y = m.bounce ? 0.22f * Math.max(0, U.sin(t * (4.2f + 0.7f * (m.s % 3)))) : 0;
            a.face = m.face + (whole(a) ? 0.08f * U.sin(t * 0.5f) : 0);
        }
        camera(dt);
    }

    private static boolean whole(Actor a) { return a.kind.equals("coach"); }

    private void camera(float dt) {
        World v = world;
        float narrow = Math.max(1, 0.47f / (ui.wide / ui.tall)), sway = 0.12f * U.sin(clock * 0.23f);
        v.yaw = 0;
        v.shift = 0;
        if (screen == ROAD) {
            // Looking down the long pond: the whole path in one picture.
            v.camX = sway;
            v.camY = 9.4f * (0.7f + 0.3f * narrow);
            v.camZ = 14.2f * (0.8f + 0.2f * narrow);
            v.pitch = -0.68f;
            v.tan = 0.52f;
            // On a tablet the headings reach further down.
            v.shift = ui.wide / ui.tall > 0.55f ? 0.12f : 0;
            for (int i = 0; i < Places.EACH; i++) {
                int n = page * Places.EACH + i;
                if (i > 0) v.path(STAND[i - 1][0], STAND[i - 1][1], STAND[i][0], STAND[i][1], 0.07f, 0, save.won[n - 1] ? 0xFFC04A : 0xDCE8EC, save.won[n - 1] ? 0.8f : 0.35f);
                if (n == suggested()) {
                    float p = 1.05f + 0.08f * U.sin(clock * 3.2f);
                    v.mark(1, STAND[i][0], STAND[i][1], 1.9f, 1.9f, 0, 0, 0xFFB030, 0.6f);
                    v.mark(0, STAND[i][0], STAND[i][1], p, p, clock * 0.5f, 0.07f, 0xFFC04A, 1);
                }
            }
            return;
        }
        float big = screen == HOME || screen == RIVAL ? 1 : 1.0f;
        v.camX = sway * 0.6f;
        v.camY = 1.75f;
        v.camZ = 6 + 9.2f * narrow * big;
        v.pitch = -0.085f;
        v.tan = 0.40f;
        // Pages with a lot to read keep the figures in the upper part.
        v.shift = screen == HOME ? 0.10f : screen == RIVAL ? -0.12f : screen == COACH ? -0.52f : screen == RESULT ? -0.50f : -0.14f;
    }

    // ---- On the glass ----

    private boolean button(String id, String kind, float x, float y, float w, float h) {
        boolean down = id.equals(held) && atX >= x - 20 && atX <= x + w + 20 && atY >= y - 20 && atY <= y + h + 20;
        press(id, x, y, w, h);
        float d = down ? 5 : 0;
        ui.tablet(kind, x + d, y + d, w - 2 * d, h - 2 * d, 1);
        return id.equals(clicked);
    }

    private void press(String id, float x, float y, float w, float h) {
        Press p = new Press();
        p.id = id;
        p.x0 = x - 8;
        p.y0 = y - 8;
        p.x1 = x + w + 8;
        p.y1 = y + h + 8;
        making.add(p);
    }

    /** A round piece with a sign. */
    private boolean token(String id, String kind, String sign, float x, float y, float r, int rgb) {
        boolean down = id.equals(held);
        press(id, x - r, y - r, 2 * r, 2 * r);
        ui.token(kind, x, y, down ? r * 0.94f : r, 1);
        ui.sign(sign, x, y, r * 0.60f, rgb, 1);
        return id.equals(clicked);
    }

    /** The big button: always amber, always the way on. */
    private boolean main(String id, String sign, String words, float y, float h) {
        boolean b = button(id, "amber", 110, y, 780, h);
        float s = Math.min(92, h * 0.52f), l = Math.min(560, ui.width(true, words, s)), x = 500 - (l + 110) / 2;
        ui.sign(sign, x + 36, y + h / 2, h * 0.24f, Ui.INK, 1);
        ui.fit(true, words, x + 100, y + h / 2, s, 560, 0, Ui.INK, 1);
        return b;
    }

    private boolean small(String id, String sign, String words, float x, float y, float w, float h) {
        boolean b = button(id, "bone", x, y, w, h);
        ui.sign(sign, x + w / 2, y + h * 0.36f, h * 0.24f, Ui.INK, 1);
        ui.fit(false, words, x + w / 2, y + h * 0.78f, 46, w - 30, 1, Ui.INK, 1);
        return b;
    }

    private boolean backButton() { return token("back", "bone", "back", 82, ui.top + 78, 54, Ui.INK); }

    private void head(String s) {
        float l = Math.min(640, ui.width(true, s, 84));
        ui.tablet("dark", 500 - l / 2 - 50, ui.top + 20, l + 100, 118, 0.94f);
        ui.fit(true, s, 500, ui.top + 82, 84, 640, 1, Ui.PALE, 1);
    }

    private float low() { return ui.tall - ui.bottom - 30; }

    private void glass() {
        switch (screen) {
            case HOME: home(ui); break;
            case ROAD: road(ui); break;
            case RIVAL: rival(ui); break;
            case RESULT: result(ui); break;
            case PRIZE: prize(ui); break;
            case TEAM: team(ui); break;
            case COACH: coachPage(ui); break;
            default: inMatch(ui);
        }
    }

    private String where(int m) { return Places.NAME[m / Places.EACH] + ", match " + (m % Places.EACH + 1); }

    private void home(Ui u) {
        int s = suggested();
        float k = u.tall < 1750 ? 0.8f : 1;
        u.title(500, u.top + 66, 860 * k, 1);
        sounds(u, u.top + 66);
        float y = low() - 170;
        if (small("road", "road", "Road", 110, y, 246, 170)) go(ROAD);
        if (small("team", "team", "Team", 377, y, 246, 170)) { tab = 0; go(TEAM); }
        if (small("coach", "coach", "Coach", 644, y, 246, 170)) go(COACH);
        y -= 230;
        boolean b = button("play", "amber", 110, y, 780, 200);
        u.sign("play", 226, y + 98, 52, Ui.INK, 1);
        u.text(true, "Play", 306, y + 68, 104, 0, Ui.INK, 1);
        u.fit(false, where(s), 308, y + 152, 46, 540, 0, Ui.INK, 1);
        if (b) turn(toRival(s));
    }

    private void sounds(Ui u, float y) {
        if (token("sound", "dark", save.sound ? "sound" : "mute", 66, y, 42, Ui.PALE)) { save.sound = !save.sound; sound.soundOn = save.sound; keep(); }
        if (token("music", "dark", save.music ? "music" : "hush", 934, y, 42, Ui.PALE)) { save.music = !save.music; sound.musicOn = save.music; keep(); }
    }

    private final float[] pt = new float[2];

    private void road(Ui u) {
        head(Places.NAME[page]);
        if (backButton()) go(HOME);
        float nl = Math.min(760, u.width(false, Places.NEWS[page], 46));
        u.tablet("dark", 500 - nl / 2 - 40, u.top + 146, nl + 80, 76, 0.9f);
        u.fit(false, Places.NEWS[page], 500, u.top + 185, 46, 760, 1, Ui.GOLD, 1);
        int last = Math.min(Places.COUNT - 1, save.next() / Places.EACH);
        if (page > 0 && (token("left", "bone", "back", 108, low() - 208, 50, Ui.INK) || swiped < 0)) { page--; staged = -1; swiped = 0; }
        if (page < Places.COUNT - 1 && (token("right", "bone", "next", 892, low() - 208, 50, Ui.INK) || swiped > 0)) { page++; staged = -1; swiped = 0; }
        world.look();
        for (int i = 0; i < Places.EACH; i++) {
            final int n = page * Places.EACH + i;
            world.spot(STAND[i][0], 1.0f, STAND[i][1], pt);
            float x = pt[0] * u.wide - u.left, y = pt[1] * u.tall;
            world.spot(STAND[i][0], 0, STAND[i][1] + (save.won[n] ? 0.3f : 0.9f), pt);
            float yy = pt[1] * u.tall + 6, r = 118 - i * 10;
            boolean open = save.open(n);
            String t = (n + 1) + "  " + Rivals.ALL[n].name;
            float size = 44 - i * 1.6f, l = u.width(false, t, size) + (save.won[n] || !open ? 50 : 0) + 44;
            float cx = U.clamp(x, l / 2 + 10, 990 - l / 2);
            u.tablet(n == suggested() ? "amber" : save.won[n] ? "bone" : "dark", cx - l / 2, yy, l, 66, open ? 1 : 0.75f);
            int ink = n == suggested() || save.won[n] ? Ui.INK : Ui.PALE;
            u.text(false, t, cx - l / 2 + 22, yy + 34, size, 0, ink, 1);
            if (save.crown[n]) u.sign("crown", cx + l / 2 - 38, yy + 32, 21, 0xA86A10, 1);
            else if (save.won[n]) u.sign("tick", cx + l / 2 - 38, yy + 32, 19, Ui.INK, 1);
            else if (!open) u.sign("lock", cx + l / 2 - 38, yy + 32, 19, Ui.PALE, 0.9f);
            press("team" + n, x - r, y - r, 2 * r, yy + 66 - y + r);
            if (("team" + n).equals(clicked)) { if (open) turn(toRival(n)); else shake = 0.4f; }
        }
        int done = 0;
        for (boolean b : save.won) if (b) done++;
        shake = Math.max(0, shake - step);
        float y = low() - 150;
        if (main("play", "play", save.finished() ? "Next crown" : "Next match", y, 150)) turn(toRival(suggested()));
        String s = done + " of " + Places.ALL + " teams beaten";
        u.soft(200, y - 84, 600, 70, 0x0A1216, 0.55f);
        u.text(false, shake > 0 ? "Beat the teams before first" : s, 500, y - 48, 44, 1, shake > 0 ? Ui.GOLD : Ui.PALE, 1);
    }

    private float shake;

    private void rival(Ui u) {
        final Rivals.Team t = Rivals.ALL[match];
        if (backButton()) go(ROAD);
        head(t.name);
        float wide = u.width(false, where(match), 40) + 70;
        u.tablet("bone", 500 - wide / 2, u.top + 142, wide, 72, 1);
        u.text(false, where(match), 500, u.top + 178, 40, 1, Ui.INK, 1);
        float y = low() - 180;
        if (small("lineup", "team", "Team", 40, y, 210, 180)) { tab = 0; go(TEAM); }
        boolean b = button("face", "amber", 270, y, 690, 180);
        u.sign("play", 372, y + 90, 46, Ui.INK, 1);
        u.fit(true, save.tries[match] > 0 && !save.won[match] ? "Try again" : "Face off", 446, y + 92, 100, 480, 0, Ui.INK, 1);
        if (b) faceOff();
        // What there is to win.
        y -= 118;
        int p = Gear.PRIZE[match];
        String s = save.won[match] ? save.crown[match] ? "Crown won" : "Win by 3 for the crown" : p >= 0 ? "Win: " + (Gear.ALL[p].type == Gear.PIECE ? "the " : "") + Gear.ALL[p].name + (Gear.ALL[p].type == Gear.PIECE ? " joins you" : " " + Gear.TYPE[Gear.ALL[p].type].toLowerCase(java.util.Locale.ROOT)) : "Win: the whole road";
        s = s.replace("Shield keeper", "Shield");
        if (p >= 0 && Gear.ALL[p].type == Gear.STAIN && !save.won[match]) s = "Win: " + Gear.ALL[p].name + " stain";
        u.tablet("bone", 40, y, 530, 96, 1);
        u.sign(save.won[match] || p < 0 ? "crown" : "tick", 92, y + 48, 26, 0xA86A10, 1);
        u.fit(false, s, 132, y + 49, 48, 408, 0, Ui.INK, 1);
        gentle("gentle", "Rivals: normal", 590, y, 370, 96);
        // What they do, and what helps.
        y -= 270;
        u.tablet("bone", 40, y, 920, 244, 1);
        u.token("red", 116, y + 70, 42, 1);
        u.sign("swap", 116, y + 70, 25, Ui.PALE, 1);
        u.fit(false, t.way, 180, y + 72, 54, 750, 0, Ui.INK, 1);
        if (save.coach) {
            u.token("amber", 116, y + 172, 42, 1);
            u.sign("coach", 116, y + 172, 28, Ui.INK, 1);
            u.fit(false, t.answer, 180, y + 174, 54, 750, 0, Ui.INK, 1);
        } else u.fit(false, trait(t.kinds), 180, y + 172, 46, 750, 0, 0x6A4A34, 1);
        if (match == 1 && !save.won[1]) news(u, "Three short periods, or first to seven", y);
        if (match == 3 && !save.won[3]) news(u, "Hit a man without the puck: 14 seconds out", y);
        float sl = rink(match).slopeX;
        if (sl != 0 && (match % Places.EACH != 0 || save.won[match])) news(u, sl > 0 ? "The ice slopes to the right" : "The ice slopes to the left", y);
        if (match % Places.EACH == 0 && !save.won[match]) {
            String nw = match == 0 ? "Pond rules: three a side, no offside" : Places.NEWS[match / Places.EACH];
            news(u, nw, y);
        }
    }

    /** The switch for easier rivals: open to see, and free to change at any time. */
    private void gentle(String id, String off, float x, float y, float w, float h) {
        if (button(id, save.gentle ? "amber" : "bone", x, y, w, h)) { save.gentle = !save.gentle; keep(); }
        ui.sign("swap", x + 52, y + h / 2, 24, Ui.INK, 1);
        ui.fit(false, save.gentle ? "Rivals: gentle" : off, x + 88, y + h / 2 + 1, 46, w - 126, 0, Ui.INK, 1);
    }

    private static void news(Ui u, String s, float y) {
        float q = Math.min(840, u.width(false, s, 46)) + 80;
        u.tablet("dark", 500 - q / 2, y - 100, q, 82, 0.9f);
        u.fit(false, s, 500, y - 58, 46, 840, 1, Ui.GOLD, 1);
    }

    private static String trait(Kind[] k) { return best(k).title + ": " + best(k).trait.toLowerCase(java.util.Locale.ROOT); }

    private void dab(Ui u, float x, float y, float r, Coat c) {
        u.token("dark", x, y, r, 1);
        u.sign("dot", x, y, r * 0.72f, c.rgb(0), 1);
        u.sign("dot", x, y, r * 0.32f, c.rgb(6), 1);
    }

    private void result(Ui u) {
        final Rivals.Team t = Rivals.ALL[match];
        head(wonNow && firstWin && save.finished() ? "The whole road is yours!" : wonNow ? "You win!" : "They win");
        Coat mine = Gear.team(save);
        float y = low() - 170;
        boolean on = wonNow;
        // Lost here often enough: the road goes on past this team, for now.
        final int ahead = suggested();
        final boolean past = !on && !save.won[match] && ahead > match;
        // Lost, and no lesson to offer: playing again is the big button, the team the small one.
        final boolean retry = !on && (past || !(remarkLesson >= 0 && save.coach));
        if (button("again", "bone", 40, y, 300, 170)) turn(new Runnable() { public void run() { if (past) { match = ahead; show(RIVAL); } else if (retry) show(TEAM); else startMatch(); } });
        u.sign(past ? "next" : retry ? "team" : "again", 190, y + 60, 40, Ui.INK, 1);
        u.text(false, past ? "Match " + (ahead + 1) : retry ? "Team" : "Again", 190, y + 132, 46, 1, Ui.INK, 1);
        if (button("on", "amber", 360, y, 600, 170)) {
            if (on && firstWin && Gear.PRIZE[match] >= 0) go(PRIZE);
            else if (on) turn(toRival(suggested()));
            else if (!retry) turn(new Runnable() { public void run() { startLesson(remarkLesson, true); } });
            else turn(new Runnable() { public void run() { startMatch(); } });
        }
        String w = on ? firstWin && Gear.PRIZE[match] >= 0 ? "Your prize" : save.finished() ? "Next crown" : "Next match" : retry ? "Play again" : "Show me how";
        u.sign(on ? "next" : retry ? "again" : "coach", 446, y + 86, 42, Ui.INK, 1);
        u.fit(true, w, 512, y + 88, 82, 396, 0, Ui.INK, 1);
        // The coach's one remark.
        if (save.coach) {
            y -= 190;
            u.tablet("bone", 40, y, 920, 168, 1);
            u.token("amber", 120, y + 84, 52, 1);
            u.sign("coach", 120, y + 84, 35, Ui.INK, 1);
            final boolean show = past && remarkLesson >= 0;
            say(u, remark, y + 86, 1, show ? 490 : 690);
            // His lesson is still a touch away when the big button plays again.
            if (show && small("lesson", "next", "Show me", 706, y + 12, 240, 144)) turn(new Runnable() { public void run() { startLesson(remarkLesson, true); } });
        }
        // Every goal, in order, with what let it in.
        int g = done.goals.size(), rows = Math.min(g, 7);
        boolean sums = g > 4;
        ArrayList<int[]> list = new ArrayList<int[]>();
        if (!sums) for (int[] q : done.goals) list.add(new int[]{q[0], sort(q), 1, q[3]});
        else for (int side = 0; side < 2; side++) for (int r = 0; r < Play.COUNT.length; r++) {
            int c = 0;
            for (int[] q : done.goals) if (q[0] == side && sort(q) == r) c++;
            if (c > 0) list.add(new int[]{side, r, c, 0});
        }
        rows = list.size();
        float step = rows > 7 ? 60 : 70, high = 164 + Math.max(1, rows) * step + 20;
        y -= high + 22;
        u.tablet("bone", 40, y, 920, high, 1);
        dab(u, 250, y + 80, 46, mine);
        final Coat theirs = Gear.rival(save, t.coat);
        dab(u, 750, y + 80, 46, theirs);
        u.text(false, "" + done.score[0], 390, y + 84, 120, 1, Ui.INK, 1);
        u.text(false, "" + done.score[1], 610, y + 84, 120, 1, Ui.INK, 1);
        u.text(false, ":", 500, y + 76, 90, 1, Ui.INK, 1);
        u.fill(90, y + 150, 820, 3, 0xB79C74, 1);
        for (int i = 0; i < rows; i++) {
            int[] q = list.get(i);
            float yy = y + 164 + (i + 0.5f) * step;
            dab(u, 116, yy, 26, q[0] == 0 ? mine : theirs);
            String s = (sums ? q[2] + " x " : "") + (q[0] == 1 && q[1] == Match.SLID ? "Your keeper out of place" : q[0] == 1 && q[1] == Play.ACROSS ? "Passed across your keeper" : q[0] == 1 && q[1] == Play.ACROSS + 3 ? "Skated round your keeper" : Play.COUNT[q[1]]);
            u.fit(false, s, 164, yy + 2, 48, 620, 0, q[0] == 0 ? Ui.INK : 0x7A3426, 1);
            if (!sums) u.text(false, q[3] > 3 ? "extra" : "period " + q[3], 910, yy + 2, 38, 2, 0x8A6E50, 1);
        }
        if (past) {
            u.tablet("amber", 140, y - 110, 720, 92, 1);
            u.fit(false, "Match " + (ahead + 1) + " is open now too", 500, y - 62, 48, 660, 1, Ui.INK, 1);
        }
        if (!on) gentle("gentler", "Make rivals gentle", 260, y - (past ? 220 : 110), 480, 96);
        if (crownNow) {
            u.tablet("amber", 220, y - 110, 560, 92, 1);
            u.sign("crown", 286, y - 64, 30, Ui.INK, 1);
            u.fit(false, "By 3 or more: crown!", 332, y - 62, 48, 410, 0, Ui.INK, 1);
        }
    }

    /** What a goal is counted under: those after a pass across have their own line. */
    private static int sort(int[] goal) { return goal[1] != Match.SLID && goal[1] != Match.EDGE ? goal[1] : goal[4] == 1 ? Play.ACROSS : goal[5] > 0 ? Play.ACROSS + goal[5] : Match.SLID; }

    /** The coach's words on his card: two lines at most, smaller if they must be. */
    private static void say(Ui u, String s, float y, float a) { say(u, s, y, a, 690); }

    private static void say(Ui u, String s, float y, float a, float wide) {
        float size = wide < 600 ? 42 : 50;
        while (size > 34 && u.lines(false, s, 0, 0, size, wide, 0, 0, 0) > (wide < 600 ? 3 : 2)) size -= 2;
        int n = u.lines(false, s, 0, 0, size, wide, 0, 0, 0);
        u.lines(false, s, 196, y - (n - 1) * size * 0.56f, size, wide, 0, Ui.INK, a);
    }

    private void prize(Ui u) {
        final int n = Gear.PRIZE[match];
        final Gear.Item p = Gear.ALL[Math.max(0, n)];
        head(p.type == Gear.PIECE ? "The " + p.name + " joins you" : p.name);
        String s = p.type == Gear.PIECE ? Gear.kind(n).trait : p.type == Gear.STAIN ? "A new stain for your team" : p.type == Gear.STICK ? "New sticks for your team" : p.type == Gear.PUCK ? "A new puck" : "New colours for your keeper";
        float y = low() - 170;
        if (button("later", "bone", 40, y, 300, 170)) turn(toRival(suggested()));
        u.sign("next", 190, y + 60, 40, Ui.INK, 1);
        u.text(false, "Later", 190, y + 132, 46, 1, Ui.INK, 1);
        if (button("use", "amber", 360, y, 600, 170)) {
            if (p.type == Gear.PIECE) {
                // It takes the place of a page if one is left; the page makes way for it.
                int k = 2;
                for (int i = 2; i >= 0; i--) if (save.line[i] == 0) { k = i; break; }
                save.line[k] = p.a;
                pick = k;
                tab = 0;
                keep();
                match = suggested();
                turn(new Runnable() { public void run() { show(TEAM); cameFrom = RIVAL; } });
            } else {
                save.worn[p.type] = n;
                keep();
                turn(toRival(suggested()));
            }
        }
        u.sign("tick", 446, y + 86, 42, Ui.INK, 1);
        u.fit(true, p.type == Gear.PIECE ? "Let it play" : "Use it", 512, y + 88, 82, 430, 0, Ui.INK, 1);
        y -= 120;
        float l = Math.min(860, u.width(false, s, 52)) + 80;
        u.tablet("bone", 500 - l / 2, y, l, 96, 1);
        u.fit(false, s, 500, y + 49, 52, 860, 1, Ui.INK, 1);
    }

    // ---- The team ----

    private static final int[] TABS = {Gear.PIECE, Gear.STAIN, Gear.STICK, Gear.PUCK, Gear.KEEPER};
    private int tab, pick;
    /** For stains, sticks and so on tab is their type + 1; 0 is the pieces. */

    private void team(Ui u) {
        head("Your team");
        if (backButton()) goBack();
        float y = low() - 150;
        String[] names = {"Pieces", "Stain", "Sticks", "Puck", "Keeper"}, signs = {"team", "dot", "stick", "puck", "home"};
        for (int i = 0; i < 5; i++) {
            boolean me = i == shelf;
            if (button("tab" + i, me ? "amber" : "bone", 24 + i * 192, y, 184, 150)) { shelf = i; tab = i == 0 ? 0 : TABS[i] == 0 ? 9 : TABS[i]; staged = -2; }
            u.sign(signs[i], 24 + i * 192 + 92, y + 54, 34, i == 1 ? 0x2E6F78 : Ui.INK, 1);
            u.fit(false, names[i], 24 + i * 192 + 92, y + 116, 42, 168, 1, Ui.INK, 1);
        }
        y -= 280;
        u.tablet("bone", 40, y, 920, 252, 1);
        int type = TABS[shelf], now = shelf == 0 ? Gear.piece(Kind.values()[save.line[pick]]) : save.worn[type];
        Gear.Item it = Gear.ALL[now];
        u.fit(true, it.name, 500, y + 66, 84, 560, 1, Ui.INK, 1);
        String line = shelf == 0 ? Kind.values()[save.line[pick]].trait : "You have " + owned(type) + " of " + all(type);
        u.fit(false, line, 500, y + 140, 48, 600, 1, 0x5A3A28, 1);
        // What comes next, and where.
        int soon = -1;
        for (int i = 0; i < Gear.PRIZE.length && soon < 0; i++) if (Gear.PRIZE[i] >= 0 && Gear.ALL[Gear.PRIZE[i]].type == type && !save.owned[Gear.PRIZE[i]]) soon = i;
        u.fit(false, soon < 0 ? "All of them are yours" : "Next: " + Gear.ALL[Gear.PRIZE[soon]].name + ", match " + (soon + 1), 500, y + 202, 42, 640, 1, 0x8A6E50, 1);
        int l = Gear.find(type, now, -1, save.owned), r = Gear.find(type, now, 1, save.owned);
        if (l >= 0 && token("less", "amber", "back", 120, y + 110, 58, Ui.INK)) wear(type, l);
        if (r >= 0 && token("more", "amber", "next", 880, y + 110, 58, Ui.INK)) wear(type, r);
        if (shelf == 0) {
            world.look();
            for (int i = 0; i < 3 && i < models.size(); i++) {
                Actor a = models.get(i).a;
                world.spot(a.x, 0, a.z + 0.3f, pt);
                float x = pt[0] * u.wide - u.left, yy = pt[1] * u.tall;
                press("pick" + i, x - 150, yy - 480, 300, 540);
                if (("pick" + i).equals(clicked)) { pick = i; staged = -2; }
                if (i == pick) {
                    world.mark(0, a.x, a.z, 0.85f, 0.85f, clock * 0.5f, 0.06f, 0xFFC04A, 1);
                }
            }
            u.soft(150, y - 100, 700, 80, 0x0A1216, 0.5f);
            u.text(false, "Tap a piece, then change it", 500, y - 60, 44, 1, Ui.PALE, 1);
        }
    }

    int shelf;

    private int owned(int type) {
        int c = 0;
        for (int i = 0; i < Gear.ALL.length; i++) if (Gear.ALL[i].type == type && save.owned[i]) c++;
        return c;
    }

    private int all(int type) {
        int c = 0;
        for (Gear.Item i : Gear.ALL) if (i.type == type) c++;
        return c;
    }

    private void wear(int type, int item) {
        if (type == Gear.PIECE) save.line[pick] = Gear.ALL[item].a;
        else save.worn[type] = item;
        keep();
        sound.play("wood", 0.5f, 1, 0);
    }

    // ---- The coach's page ----

    private void coachPage(Ui u) {
        head("Coach Tusk");
        if (backButton()) goBack();
        float h = Math.min(132, (u.tall * 0.62f) / 9f), y = low() - h * 9 - 10;
        for (int i = 0; i < Coach.COUNT; i++) {
            final int l = i;
            if (button("learn" + i, "bone", 60, y, 880, h - 14)) turn(new Runnable() { public void run() { startLesson(l, false); } });
            u.sign("play", 124, y + h / 2 - 7, 24, 0xA86A10, 1);
            u.fit(false, Coach.NAME[i], 176, y + h / 2 - 5, 56, 640, 0, Ui.INK, 1);
            if (save.passed[i]) u.sign("tick", 888, y + h / 2 - 7, 24, 0x3A7A4A, 1);
            y += h;
        }
        if (button("switch", save.coach ? "amber" : "dark", 60, y + 6, 880, h)) { save.coach = !save.coach; keep(); }
        u.sign(save.coach ? "coach" : "coachoff", 130, y + 6 + h / 2, 36, save.coach ? Ui.INK : Ui.PALE, 1);
        u.fit(false, save.coach ? "Coach helps before matches: on" : "Coach helps before matches: off", 190, y + 8 + h / 2, 50, 720, 0, save.coach ? Ui.INK : Ui.PALE, 1);
    }

    // ---- During a match ----

    private void inMatch(Ui u) {
        if (play == null) return;
        if (coach != null) {
            coach.hud(u);
            if (!coach.over && button("skip", "bone", 720, low() - 110, 250, 104)) lessonLeft();
            u.text(false, "Skip", 800, low() - 56, 50, 0, Ui.INK, 1);
            u.sign("next", 924, low() - 58, 24, Ui.INK, 1);
            return;
        }
        play.hud(u);
        if (paused) { pausePage(u); return; }
        if (play.lookingBack()) return;
        if (play.sweep >= 0) { between(u); return; }
        if (token("pause", "bone", "pause", 926, u.top + 74, 46, Ui.INK)) pause();
    }

    private void between(Ui u) {
        float a = U.sat(play.sweep * 2 - 0.4f), y = low() - 170;
        if (a <= 0) return;
        if (play.swept) { if (main("next", "next", play.m.period >= 4 ? "Empty nets!" : play.m.period >= 3 ? "Next goal wins" : "Period " + (play.m.period + 1), y, 160)) play.nextPeriod(); }
        if (save.coach) {
            y -= 200;
            u.tablet("bone", 40, y, 920, 172, a);
            u.token("amber", 120, y + 86, 52, a);
            u.sign("coach", 120, y + 86, 35, Ui.INK, a);
            say(u, halfWord, y + 88, a);
        }
        u.soft(200, u.top + 150, 600, 90, 0x0A1216, 0.5f * a);
        u.tablet("dark", 310, u.top + 152, 380, 84, 0.9f * a);
        u.text(false, "Fresh black ice", 500, u.top + 195, 48, 1, Ui.PALE, a);
    }

    private void pausePage(Ui u) {
        u.shade(0.55f);
        float y = u.tall * 0.5f - 460;
        u.fit(true, Rivals.ALL[match].name, 500, y - 60, 90, 860, 1, Ui.PALE, 1);
        if (main("goon", "play", "Play on", y, 170)) paused = false;
        y += 200;
        if (wideButton("restart", "again", "Start again", y)) turn(new Runnable() { public void run() { startMatch(); } });
        if (wideButton("leave", "home", "Leave", y + 134)) go(ROAD);
        if (wideButton("wide", "near", save.wide ? "View: far" : "View: near", y + 268)) { save.wide = !save.wide; play.wide = save.wide ? 1.25f : 1.05f; keep(); }
        if (wideButton("coachy", save.coach ? "coach" : "coachoff", save.coach ? "Coach: on" : "Coach: off", y + 402)) { save.coach = !save.coach; keep(); }
        if (button("sound", "bone", 110, y + 536, 380, 120)) { save.sound = !save.sound; sound.soundOn = save.sound; keep(); }
        u.sign(save.sound ? "sound" : "mute", 180, y + 596, 32, Ui.INK, 1);
        u.text(false, save.sound ? "Sound" : "Silent", 232, y + 598, 50, 0, Ui.INK, 1);
        if (button("music", "bone", 510, y + 536, 380, 120)) { save.music = !save.music; sound.musicOn = save.music; keep(); }
        u.sign(save.music ? "music" : "hush", 580, y + 596, 32, Ui.INK, 1);
        u.text(false, save.music ? "Music" : "No music", 632, y + 598, 50, 0, Ui.INK, 1);
    }

    private boolean wideButton(String id, String sign, String words, float y) {
        boolean b = button(id, "bone", 110, y, 780, 120);
        ui.sign(sign, 184, y + 60, 34, Ui.INK, 1);
        ui.text(false, words, 244, y + 62, 56, 0, Ui.INK, 1);
        return b;
    }

    /** For robots and pictures. */
    public void open(int screen, int match) {
        this.match = match;
        then = null;
        fade = 0;
        show(screen);
    }

    public void openLesson(int l) { then = null; fade = 0; startLesson(l, false); }
    public void openPage(int p) { open(ROAD, p * Places.EACH); }
    public void openShelf(int s) { open(TEAM, match); shelf = s; tab = s == 0 ? 0 : TABS[s] == 0 ? 9 : TABS[s]; }
    public boolean inLesson() { return coach != null; }
    public Match done() { return done; }
    public String remark() { return remark; }
    public boolean isPaused() { return paused; }
    public String[] buttons() { String[] s = new String[shown.size()]; for (int i = 0; i < s.length; i++) s[i] = shown.get(i).id; return s; }
    /** The middle of a button in pixels, or null. */
    public float[] middle(String id) {
        for (Press p : shown) if (p.id.equals(id)) return new float[]{((p.x0 + p.x1) / 2 + ui.left) * ui.unit, (p.y0 + p.y1) / 2 * ui.unit};
        return null;
    }
}
