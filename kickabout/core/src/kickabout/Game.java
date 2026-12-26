package kickabout;

import kickabout.data.Book;
import kickabout.data.Club;
import kickabout.data.Clubs;
import kickabout.data.Cup;
import kickabout.data.Gear;
import kickabout.data.League;
import kickabout.data.Road;
import kickabout.data.Store;
import kickabout.gfx.Font;
import kickabout.gfx.Gl;
import kickabout.gfx.World;
import kickabout.sim.Match;
import kickabout.sim.MatchConfig;
import kickabout.sim.Player;
import kickabout.sim.Team;
import kickabout.sim.Pitch;
import kickabout.ui.Ui;

/** The application: owns the current screen, the match in progress and everything that is saved. */
public final class Game {
    /** Screens. */
    public static final int HOME = 0, QUICK = 1, LEAGUE = 2, CUP = 3, NATIONS = 4, CLUB = 5, PLAYER = 6, SETTINGS = 7, PICK = 8, PLAY = 9, KIT = 10, ABOUT = 11, ROAD = 12, GEAR = 13, PRIZE = 14, COACH = 15;
    /** What the match in progress counts towards. */
    public static final int FRIENDLY = 0, FOR_LEAGUE = 1, FOR_CUP = 2, FOR_NATIONS = 3, PRACTICE = 4, SHOOTOUT = 5, FOR_ROAD = 6, DRILL = 7;

    public final Platform os;
    public final Gl gl;
    public final Settings set = new Settings();
    public final Book book = new Book();
    public League league;
    public Cup cup, nations;
    public final Road road;
    /** A piece being tried on without choosing it, the one just won, and which match of the Road is being played. */
    Gear preview, won;
    int roadMatch;
    /** Clock for the figure on the home and gear screens. */
    float poseT;
    // Balls to draw over the menus this frame.
    private final Gear[] balls = new Gear[16];
    private final float[] ballAt = new float[16 * 4];
    private int ballN;
    public final World world;
    public final Ui ui;
    final Menus menus;
    public final Coach coach;
    public final Controls ctl = new Controls();
    public Session session;
    public int screen = HOME, purpose = FRIENDLY;
    public boolean paused;
    private int w = 1600, h = 720;
    private float aspect = 2.2f, safeL, safeR;
    float time, transition;
    private boolean background;
    private int menuPointer = -1;
    /** The person's side plays at home in the fixture; only affects how the score is written down. */
    boolean atHome = true;
    int opponent;
    private float musicV, crowdV, birdsV;
    boolean pausedTeam;

    public Game(Platform os, Gl gl) {
        this.os = os; this.gl = gl;
        set.load(os.load("settings"));
        book.own = Store.club(os.load("club"));
        if (book.own == null) book.own = Clubs.own();
        league = League.load(os.load("league"));
        cup = Cup.load(os.load("cup"));
        nations = Cup.load(os.load("nations"));
        road = Road.load(os.load("road"));
        road.look(book.own);
        Font font = new Font(gl, os);
        world = new World(gl, font);
        dress();
        ui = new Ui(gl, font);
        ui.d.grain = world.grain();
        menus = new Menus(this);
        coach = new Coach(this);
        backdrop();
    }

    /** The piece in use, or the one being tried on. */
    Gear wearing(int kind) { return preview != null && preview.kind == kind ? preview : road.wearing(kind); }

    /** Put the current choice on the figures, the ball and its trail. */
    void dress() {
        world.ballGear = wearing(Gear.BALL); world.trailGear = wearing(Gear.TRAIL);
        book.own.boots = wearing(Gear.BOOTS).index; book.own.gloves = wearing(Gear.GLOVES).index;
        if (session != null && session.m.cfg.human < 0) {
            Club c = session.m.teams[0].club;
            c.boots = book.own.boots; c.gloves = book.own.gloves;
            c.shirt = book.own.shirt; c.shirt2 = book.own.shirt2; c.shorts = book.own.shorts; c.socks = book.own.socks;
            c.pattern = preview != null && preview.kind == Gear.SHIRT ? preview.style : book.own.pattern;
            world.relook(session.m);
        }
    }

    boolean posing() { return screen == HOME || screen == GEAR || screen == PRIZE; }
    int poseKind() {
        int k = screen == PRIZE && won != null ? won.kind : screen == GEAR ? menus.gearTab : Gear.BALL;
        return k == Gear.SHIRT ? kickabout.gfx.Scene.STAND : k == Gear.PARTY ? kickabout.gfx.Scene.PARTY : k == Gear.GLOVES ? kickabout.gfx.Scene.HOLD : k == Gear.TRAIL ? kickabout.gfx.Scene.CIRCLE : kickabout.gfx.Scene.KEEP_UP;
    }

    void ballIcon(Gear g, float x, float y, float r) {
        if (ballN == balls.length) return;
        balls[ballN] = g; ballAt[ballN * 4] = x; ballAt[ballN * 4 + 1] = y; ballAt[ballN * 4 + 2] = r;
        ballN++;
    }

    private final Gear[] items = new Gear[64];
    private final kickabout.data.Club[] kits = new kickabout.data.Club[64];
    private final float[] itemAt = new float[64 * 4];
    private int itemN;

    /** A solid boot, glove or shirt over the menus. Give a piece of gear, a club for its shirt, or both for a whole figure. r is half its height. */
    void itemIcon(Gear g, kickabout.data.Club kit, float x, float y, float r) {
        if (itemN == items.length) return;
        items[itemN] = g; kits[itemN] = kit; itemAt[itemN * 4] = x; itemAt[itemN * 4 + 1] = y; itemAt[itemN * 4 + 2] = r; itemAt[itemN * 4 + 3] = ui.alpha;
        itemN++;
    }

    /** A quiet computer match behind the menus. */
    void backdrop() {
        MatchConfig c = new MatchConfig();
        c.human = -1; c.level = 2; c.length = 3600; c.fouls = false; c.tempo = 0.86f;
        c.seed = System.nanoTime();
        c.home = book.own.copy();
        c.away = book.get((int) ((c.seed >>> 8) % 30));
        session = new Session(this, c, set.ground);
        // Home colours on the figures even when the opponent's are close.
        dress();
        paused = false;
    }

    /** Continue a match that was being played when the graphics context was lost. */
    public void adopt(Game old) {
        if (old.screen != PLAY) return;
        roadMatch = old.roadMatch;
        coach.adopt(old.coach);
        purpose = old.purpose; atHome = old.atHome; opponent = old.opponent;
        session = new Session(this, old.session.m, old.session.ground);
        screen = PLAY; paused = true;
    }

    // ------------------------------------------------------------ device callbacks

    public void resize(int w, int h, float safeLeftPx, float safeRightPx) {
        this.w = w; this.h = h;
        gl.viewport(w, h);
        aspect = w / (float) h;
        safeL = safeLeftPx * 720f / h; safeR = safeRightPx * 720f / h;
        ui.d.screenH = h;
    }

    private float vx(float x) { return x * 720f / h; }

    public void down(int id, float x, float y) {
        x = vx(x); y = vx(y);
        if (playing() && !overPause(x, y)) {
            if (session.skippable()) { session.skip(); return; }
            if (ctl.down(id, x, y)) return;
        }
        if (menuPointer < 0) { menuPointer = id; ui.press(x, y); }
    }

    public void move(int id, float x, float y) {
        x = vx(x); y = vx(y);
        if (id == menuPointer) ui.move(x, y); else ctl.move(id, x, y);
    }

    public void up(int id, float x, float y) {
        x = vx(x); y = vx(y);
        if (id == menuPointer) { ui.release(x, y); menuPointer = -1; }
        ctl.up(id);
    }

    public void cancelTouches() { ctl.reset(); ui.cancel(); menuPointer = -1; }

    private boolean overPause(float x, float y) { return x > ui.w - safeR - (session.m.drill != null ? 230 : 100) && y < 100; }

    private boolean playing() { return screen == PLAY && !paused && !(session.m.drill != null && session.m.drill.over) && session.m.phase != Match.HALFTIME && session.m.phase != Match.FULLTIME; }

    /** The app went to the background or came back. */
    public void focus(boolean on) {
        background = !on;
        cancelTouches();
        if (!on) {
            if (playing()) paused = true;
            saveAll();
            os.loop(0, 0); os.loop(1, 0); os.loop(2, 0);
            musicV = crowdV = birdsV = 0;
        }
    }

    /** Android back. */
    public void back() { menus.back(); }

    public void textEntered(String s) { menus.text(s); }

    // ------------------------------------------------------------ saving

    public void saveAll() { os.save("settings", set.save()); os.save("club", Store.club(book.own)); os.save("road", road.save()); saveComps(); }
    void saveComps() {
        os.save("league", league == null ? "" : league.save());
        os.save("cup", cup == null ? "" : cup.save());
        os.save("nations", nations == null ? "" : nations.save());
    }

    // ------------------------------------------------------------ matches

    public void start(int purpose, int us, int them, boolean atHome, int ground) {
        this.purpose = purpose; this.atHome = atHome; opponent = them;
        MatchConfig c = new MatchConfig();
        c.home = book.get(us).copy(); c.away = book.get(them).copy();
        preview = null; dress();
        if (us == Book.OWN) road.dress(c.home);
        if (purpose == FOR_ROAD) c.grade = Road.grade(roadMatch, set.level);
        c.human = 0; c.level = set.level; c.length = Settings.SECONDS[set.length]; c.fouls = set.fouls; c.autoSwitch = set.autoSwitch;
        c.tempo = Settings.TEMPO[set.tempo];
        c.knockout = purpose == FOR_CUP || purpose == FOR_ROAD || purpose == FOR_NATIONS && !nations.inGroups();
        c.practice = purpose == PRACTICE; c.shootoutOnly = purpose == SHOOTOUT;
        c.seed = System.nanoTime();
        session = new Session(this, c, ground);
        paused = false; pausedTeam = false;
        go(PLAY);
        ctl.reset(); ctl.begin();
        if (session.introLeft <= 0) sound(Sfx.WHISTLE, 0.35f, 1);
    }

    /** One of the coach's lessons, in the club's own kit. */
    void startDrill(int lesson) {
        purpose = DRILL;
        MatchConfig c = new MatchConfig();
        c.home = book.own.copy(); c.away = book.get(20).copy();
        preview = null; dress(); road.look(c.home);
        c.human = 0; c.level = 2; c.fouls = false; c.autoSwitch = false; c.practice = true; c.drill = lesson; c.seed = System.nanoTime();
        session = new Session(this, c, 0);
        paused = false; pausedTeam = false;
        go(PLAY);
        ctl.reset(); ctl.begin();
        sound(Sfx.WHISTLE, 0.3f, 1.1f);
    }

    /** Record the finished match once, then return to where it came from, by way of a lesson if one was asked for (or -1). */
    void finish(int lesson) {
        Match m = session.m;
        int a = m.teams[0].score, b = m.teams[1].score;
        int pens = m.pens[0].isEmpty() && m.pens[1].isEmpty() ? 0 : m.penScore(0) > m.penScore(1) ? 1 : 2;
        int to = HOME;
        if (purpose == FOR_LEAGUE) { league.play(a, b, book); to = LEAGUE; }
        else if (purpose == FOR_CUP) { cup.play(a, b, pens, book); to = CUP; }
        else if (purpose == FOR_NATIONS) { nations.play(a, b, pens, book); to = NATIONS; }
        else if (purpose == FRIENDLY) to = QUICK;
        else if (purpose == FOR_ROAD) {
            to = ROAD;
            if (m.winner() == 0) { won = road.win(roadMatch); if (won != null) { to = PRIZE; preview = won; poseT = 0; } }
        }
        saveAll();
        if (lesson >= 0) { coach.lesson(lesson, to); return; }
        backdrop();
        go(to);
    }

    /** Leave without recording anything: the fixture can be played again later. */
    void leave() {
        if (purpose == DRILL) { coach.done(false); return; }
        int to = purpose == FOR_LEAGUE ? LEAGUE : purpose == FOR_CUP ? CUP : purpose == FOR_NATIONS ? NATIONS : purpose == FRIENDLY ? QUICK : purpose == FOR_ROAD ? ROAD : HOME;
        backdrop();
        go(to);
    }

    void go(int s) {
        if (s != PRIZE) preview = null;
        dress();
        screen = s; transition = 1; ui.consume(); menus.enter(s); }

    // ------------------------------------------------------------ sound

    public void sound(int id, float v, float pitch) {
        // The match behind the menus stays silent.
        if (screen != PLAY && id < Sfx.TAP) return;
        float k = set.effects / 4f;
        if (k > 0) os.sound(Sfx.take(id), U.clamp(v * k * 1.2f, 0, 1), pitch);
    }

    public void buzz(int ms, int strength) { if (set.haptics && screen == PLAY) os.vibrate(ms, strength); }

    private void loops(float dt) {
        if (background) return;
        boolean play = screen == PLAY;
        boolean quiet = paused || session.m.phase == Match.FULLTIME;
        boolean small = session.ground == 0 || session.m.cfg.practice;
        float c = play && !quiet && !session.m.cfg.practice ? set.crowd / 4f * (0.30f + 0.5f * session.crowdLevel) : 0;
        float mu = set.music / 4f * (play && !quiet ? 0.28f : 0.6f);
        float b = set.crowd / 4f * (play ? (small ? 0.5f : 0.12f) : 0.35f);
        float e = U.ease(2.5f, dt);
        crowdV += (c - crowdV) * e; musicV += (mu - musicV) * e; birdsV += (b - birdsV) * e;
        os.loop(0, crowdV < 0.004f ? 0 : crowdV); os.loop(1, musicV < 0.004f ? 0 : musicV); os.loop(2, birdsV < 0.004f ? 0 : birdsV);
    }

    // ------------------------------------------------------------ frame

    public void frame(float dt) {
        dt = U.clamp(dt, 0, 0.1f);
        time += dt;
        poseT += dt;
        transition = Math.max(0, transition - dt * 5);
        loops(dt);
        float vw = 720f * aspect;
        ctl.layout(vw, safeL, safeR, set.buttonSize, set.leftHanded, set.edgeSprint);
        gl.clear(0.55f, 0.75f, 0.9f);
        boolean inMatch = screen == PLAY;
        boolean live = !paused;
        session.frame(dt, live, aspect, inMatch ? ctl : null, inMatch && !paused);
        ui.begin(vw, safeL, safeR);
        if (inMatch) hud(dt); else menus.draw(dt);
        if (session.fade > 0 && inMatch) ui.rect(0, 0, vw, 720, 0, Ui.INK, session.fade * session.fade * 0.85f);
        if (transition > 0) ui.rect(0, 0, vw, 720, 0, Ui.INK, transition * transition * 0.45f);
        ui.end();
        world.ballIcons(balls, ballAt, transition > 0.5f ? 0 : ballN, vw, 720);
        ballN = 0;
        world.itemIcons(items, kits, itemAt, transition > 0.5f ? 0 : itemN, vw, 720);
        itemN = 0;
    }

    private void hud(float dt) {
        Match m = session.m;
        float L = safeL + 24, R = ui.w - safeR - 24;
        boolean clean = session.replaying || paused || session.introLeft > 0 || m.phase == Match.HALFTIME && m.phaseT > 0.6f || m.over() && m.phaseT > 0.9f;
        if (!clean) {
            if (m.drill != null) coach.lessonHud(session, dt);
            else if (m.cfg.practice) { ui.rect(L, 18, 150, 54, 2, Ui.PAPER, 1); ui.frame(L, 18, 150, 54, 2, 3, Ui.INK, 1); ui.text("Practice", L + 75, 45, 32, Ui.TEXT, 1, 1); }
            else scoreboard(L, 18);
        }
        if (session.replaying && !paused) { ui.rect(L - 3, 15, 126, 60, 2, Ui.INK, 1); ui.rect(L, 18, 120, 54, 0, Ui.RED, 1); ui.text("Replay", L + 60, 45, 32, Ui.CREAM, 1, 1); }
        if (playing() && session.introLeft > 0) { intro(); return; }
        if (playing()) {
            if (ui.round("pause", R - 34, 50, 30, Ui.PAPER, 0.95f, Ui.TEXT)) { paused = true; pausedTeam = false; ctl.reset(); sound(Sfx.TAP, 0.4f, 1); }
            if (!clean && m.phase != Match.GOAL) {
                boolean att = m.attacking(), pen = m.isPens();
                boolean kick = pen && m.restartSide == 0, keep = pen && !kick;
                boolean hold = m.owner != null && m.owner.state == Player.HOLD && att;
                boolean thr = m.phase == Match.RESTART && m.restart == Match.THROW && att;
                boolean mine = att && (m.owner != null && m.owner == m.controlled || m.phase == Match.RESTART);
                String[] lb = pen ? new String[]{null, kick ? "SHOOT" : "DIVE", null} : att ? new String[]{thr ? "THROW" : "PASS", hold ? "KICK" : thr ? "THROW" : "SHOOT", "SPRINT"} : new String[]{"SWITCH", "TACKLE", "SPRINT"};
                shotOn = !pen && m.aimShot(session.pad, aim);
                hot[0] = att ? mine ? 1 : 0.5f : session.mate != null ? 1 : 0.4f;
                hot[1] = pen ? 1 : att ? shotOn || hold ? 1 : 0 : m.owner != null && m.controlled != null && U.dist(m.ball.x, m.ball.z, m.controlled.x, m.controlled.z) < 3.4f ? 1 : 0;
                hot[2] = m.controlled != null ? U.clamp(m.controlled.energy * 3, 0.2f, 1) : 1;
                if (!pen) { if (mine && !hold) passLine(m); goalMark(m, att, dt); mates(m, att, dt); }
                ctl.still = m.drill != null;
                ctl.draw(ui, lb, hot, m.phase == Match.RESTART && att && m.phaseT > 1 || pen && kick && m.phaseT > 0.4f, time, dt);
                if (m.controlled != null && !pen) sprintBar(m.controlled);
                if (m.charge >= 0) power(m);
                if (pen) penaltyHud(m, dt);
                if (set.radar && !pen && m.drill == null) radar(m);
                if (m.drill != null) coach.hands(session);
                if (session.tagT < 1.3f && world.project(session.tagX, 1.6f, session.tagZ, pt)) {
                    float a = U.clamp((1.3f - session.tagT) * 4, 0, 1), tw = ui.font.width(session.tag, 28) + 30, x = U.clamp(pt[0] * ui.w, 120, ui.w - 120), y = pt[1] * 720 - 40 - 12 * U.smooth(0, 0.2f, session.tagT);
                    ui.rect(x - tw / 2, y - 21, tw, 42, 2, Ui.RED, a); ui.text(session.tag, x, y, 28, Ui.CREAM, a, 1);
                }
            }
            if (session.replaying && session.why.length() > 0 && session.whyA > 0) reason(100, session.whyA);
            if (session.skippable()) onward();
        }
        if (session.noteT < 2.4f && !session.replaying && session.big) goalBanner(session.noteT);
        else if (session.noteT < 2.4f && !session.replaying) {
            float t = session.noteT, a = U.clamp(t * 6, 0, 1) * U.clamp((2.4f - t) * 3, 0, 1), y = 150 - 14 * (1 - U.clamp(t * 5, 0, 1));
            float tw = Math.max(ui.font.width(session.note, 46), ui.font.width(session.noteSub, 24)) + 70, th = session.noteSub.length() > 0 ? 112 : 78;
            ui.rect(ui.w / 2 - tw / 2, y, tw, th, 2, Ui.RED, 0.96f * a); ui.frame(ui.w / 2 - tw / 2 + 6, y + 6, tw - 12, th - 12, 0, 1.6f, Ui.CARD, 0.7f * a);
            ui.text(session.note, ui.w / 2, y + 40, 46, Ui.CREAM, a, 1);
            if (session.noteSub.length() > 0) ui.text(session.noteSub, ui.w / 2, y + 84, 24, Ui.CREAM, a, 1);
            if (session.note.equals("Goal") && session.why.length() > 0) reason(y + 156, a);
        }
        if (paused) menus.pause();
        else if (m.phase == Match.HALFTIME && m.phaseT > 0.6f) menus.interval();
        else if (m.phase == Match.FULLTIME && m.phaseT > 0.9f) menus.result();
    }

    /** The match about to start, over the sweep in. */
    private void intro() {
        Match m = session.m;
        float k = Session.INTRO - session.introLeft, a = U.clamp(k * 3, 0, 1) * U.clamp(session.introLeft * 3, 0, 1), s = 60 * (1 - U.smooth(0, 0.5f, k)) * (1 - U.smooth(0, 0.5f, k));
        Club x = m.teams[0].club, y = m.teams[1].club;
        float bw = Math.min(980, ui.w - 120), bx = ui.w / 2 - bw / 2, by = 486 + s, half = bw / 2;
        ui.alpha = a;
        ui.panel(bx, by, bw, 130);
        ui.rect(bx + 14, by + 110, half - 70, 8, 0, x.shirt, 1); ui.rect(bx + half + 56, by + 110, half - 70, 8, 0, y.shirt, 1);
        menus.kitIcon(x, bx + 76, by + 54, 84); menus.kitIcon(y, bx + bw - 76, by + 54, 84);
        ui.fit(x.name, bx + 142, by + 46, 46, half - 220, Ui.TEXT, 1, 0); ui.fit(y.name, bx + bw - 142, by + 46, 46, half - 220, Ui.TEXT, 1, 2);
        ui.text("Strength " + x.rating(), bx + 142, by + 86, 21, Ui.DIM, 1, 0); ui.text("Strength " + y.rating(), bx + bw - 142, by + 86, 21, Ui.DIM, 1, 2);
        ui.circle(ui.w / 2, by + 65, 44, Ui.RED, 1); ui.text("v", ui.w / 2, by + 60, 46, Ui.CREAM, 1, 1);
        String where = kickabout.gfx.Stadium.NAMES[session.ground] + (purpose == FOR_ROAD ? ", match " + (roadMatch + 1) + " of " + Road.MATCHES : purpose == FOR_LEAGUE ? ", league" : purpose == FOR_CUP || purpose == FOR_NATIONS ? ", cup" : "");
        float tw = ui.font.width(where, 32) + 60;
        ui.rect(ui.w / 2 - tw / 2, by - 50, tw, 50, 0, Ui.INK, 1); ui.text(where, ui.w / 2, by - 25, 32, Ui.CREAM, 1, 1);
        onward();
        ui.alpha = 1;
    }

    private static final String GOAL = "GOAL!";

    private void goalBanner(float t) {
        float out = U.clamp((2.4f - t) * 3.5f, 0, 1), size = Math.min(190, ui.w * 0.14f), tw = ui.font.width(GOAL, size) * 1.04f, x = ui.w / 2 - tw / 2, y = 205;
        int c = m0().shirt, tint = U.luma(c) < 0.35f ? U.mix(c, 0xFFFFFF, 0.35f) : c;
        for (int i = 0; i < GOAL.length(); i++) {
            String s = GOAL.substring(i, i + 1);
            float k = U.clamp((t - i * 0.055f) * 4.2f, 0, 1), over = 1 + 1.5f * (1 - k) * (1 - k) - 0.10f * U.sin(k * U.PI), w = ui.font.width(s, size) * 1.04f, z = size * over, cx = x + w / 2, a = Math.min(1, k * 2) * out;
            for (int e = 0; e < 8; e++) ui.text(s, cx + U.cos(e * U.TAU / 8) * 7, y + 4 + U.sin(e * U.TAU / 8) * 7, z, Ui.INK, a * 0.9f, 1);
            ui.text(s, cx, y + 5, z, tint, a, 1); ui.text(s, cx, y - 3, z, Ui.CREAM, a, 1);
            x += w;
        }
        float k = U.smooth(0.28f, 0.6f, t), bw = ui.font.width(session.noteSub, 34) + 76;
        ui.rect(ui.w / 2 - bw / 2 * k, 306, bw * k, 58, 0, Ui.INK, out);
        if (t > 0.5f && session.why.length() > 0) reason(392, U.clamp((t - 0.5f) * 5, 0, 1) * out);
        if (k > 0.8f) ui.text(session.noteSub, ui.w / 2, 335, 34, Ui.CREAM, (k - 0.8f) * 5 * out, 1);
    }

    /** Why the goal went in, on a slip of pale card. */
    private void reason(float y, float a) {
        float tw = ui.font.width(session.why, 40) + 60;
        ui.rect(ui.w / 2 - tw / 2 - 3, y - 33, tw + 6, 66, 2, Ui.INK, a); ui.rect(ui.w / 2 - tw / 2, y - 30, tw, 60, 0, Ui.CARD, a);
        ui.text(session.why, ui.w / 2, y, 40, Ui.TEXT, a, 1);
    }

    private Club m0() { return session.m.teams[0].club; }

    private static int on(int c) { return U.luma(c) > 0.58f ? Ui.INK : Ui.CREAM; }

    private void scoreboard(float x, float y) {
        Match m = session.m;
        Team a = m.teams[0], b = m.teams[1];
        boolean pens = m.period == 3;
        String score = pens && !m.cfg.shootoutOnly ? a.score + "-" + b.score + "  (" + m.penScore(0) + "-" + m.penScore(1) + ")" : pens ? m.penScore(0) + " - " + m.penScore(1) : a.score + " - " + b.score;
        String clock = pens ? "Pens" : m.goldenGoal ? "Golden goal" : m.minute() + "'";
        // A printed ticket: each side in its own colour, the score between them, the minute on the stub.
        float sw = Math.max(74, ui.font.width(score, 34) + 34), ww = 92 * 2 + sw, cw = ui.font.width(clock, 28) + 30, h = 54;
        ui.rect(x - 3, y - 3, ww + cw + 6, h + 6, 2, Ui.INK, 1);
        ui.rect(x, y, 92, h, 0, a.club.shirt, 1); ui.rect(x + 92, y, sw, h, 0, Ui.PAPER, 1); ui.rect(x + 92 + sw, y, 92, h, 0, b.club.shirt, 1);
        ui.text(a.club.code, x + 46, y + h / 2, 33, on(a.club.shirt), 1, 1); ui.text(b.club.code, x + 138 + sw, y + h / 2, 33, on(b.club.shirt), 1, 1);
        float pop = session.note.equals("Goal") ? Math.max(0, 1 - session.noteT * 1.6f) : 0;
        ui.text(score, x + ww / 2, y + h / 2, 36 * (1 + 0.45f * pop), pop > 0 ? U.mix(Ui.TEXT, Ui.RED, pop) : Ui.TEXT, 1, 1);
        ui.text(clock, x + ww + cw / 2, y + h / 2, 28, Ui.CREAM, 1, 1);
        if (pens) for (int s = 0; s < 2; s++) {
            int n = m.pens[s].size(), from = Math.max(0, n - 5);
            for (int i = 0; i < 5; i++) {
                float cx = x + 12 + i * 22 + (s == 1 ? ww - 112 : 0), cy = y + 74;
                if (from + i < n) ui.circle(cx, cy, 8, m.pens[s].get(from + i) ? Ui.MINT : Ui.CORAL, 1); else ui.ring(cx, cy, 8, 2, 0xFFFFFF, 0.6f);
            }
        }
    }

    /** Two pointers, forward: a tap moves things on. */
    private void onward() {
        float x = ui.w / 2, y = 672, n = 3 * U.sin(time * 5);
        ui.circle(x, y, 30, Ui.INK, 0.9f); ui.icon("right", x - 6 + n, y, 32, Ui.CREAM, 0.6f); ui.icon("right", x + 9 + n, y, 32, Ui.CREAM, 1);
    }

    private final float[] pt = new float[2], aim = new float[2], hot = new float[3];
    private boolean shotOn;
    /** Whether the target is lying on the goal. */
    public boolean aiming() { return shotOn && session.m.charge > 0.25f; }
    private float aimZ, aimY, diveZ, diveY, edgeA;
    // The pointer over your player slides across when control moves, so the eye can follow it.
    private Player you;
    private float youX, youY, fromX, fromY, glide, named;

    private void mates(Match m, boolean att, float dt) {
        Player c = m.controlled, q = session.mate;
        if (q != null && m.charge < 0 | !m.chargeShot && world.project(q.x, 2.35f + q.y, q.z, pt)) ui.pointer(pt[0] * ui.w, pt[1] * 720 - 4, 22, Ui.SKY, att && session.cut < 1 ? 0.35f : 1);
        if (c == null || !world.project(c.x, 2.35f + c.y, c.z, pt)) return;
        float x = pt[0] * ui.w, y = pt[1] * 720 - 8;
        if (c != you) { if (you == null || Math.abs(youX - x) + Math.abs(youY - y) > 900) glide = 0; else { fromX = youX; fromY = youY; glide = 1; } you = c; named = 0; }
        glide = Math.max(0, glide - dt * 4.5f); named += dt;
        float k = glide * glide * (3 - 2 * glide);
        youX = U.lerp(x, fromX, k); youY = U.lerp(y, fromY, k) - 40 * U.sin(k * U.PI);
        ui.pointer(youX, youY, 36, Ui.GOLD, 1);
        float a = U.clamp((1.7f - named) * 4, 0, 1);
        if (set.names && a > 0 && glide == 0) { ui.text(c.info.name, x + 1, y - 30, 21, Ui.INK, 0.6f * a, 1); ui.text(c.info.name, x, y - 31, 21, 0xFFFFFF, a, 1); }
    }

    /** Dots running along the path the ball would take to the team-mate it would find; they lift off the grass for a high ball. */
    private void passLine(Match m) {
        Player c = m.controlled;
        if (c == null || m.charge >= 0 && m.chargeShot) return;
        float d = U.dist(m.ball.x, m.ball.z, session.passX, session.passZ), top = m.charge >= 0 ? Math.min(1, m.charge * 3) * (1.5f + d * 0.14f) : 0;
        int n = Math.max(4, Math.min(14, (int) (d / 1.6f)));
        for (int i = 0; i < n; i++) {
            float t = (i + time * 2.2f % 1) / n;
            if (t < 0.06f || !world.project(U.lerp(m.ball.x, session.passX, t), 0.12f + top * 4 * t * (1 - t), U.lerp(m.ball.z, session.passZ, t), pt)) continue;
            boolean lost = t > session.cut;
            float a = Math.min(1, Math.min(t, 1 - t) * 6) * (lost ? 0.45f : 1), x = pt[0] * ui.w, y = pt[1] * 720;
            ui.circle(x, y, lost ? 5.5f : 7.5f, Ui.INK, 0.6f * a); ui.circle(x, y, lost ? 3.6f : 5.2f, lost ? Ui.CORAL : 0xA9E0F2, a);
        }
    }

    /** The goal you attack: the same red target lies on it when a shot is on, and waits at the edge of the screen when it is far away. */
    private void goalMark(Match m, boolean att, float dt) {
        Player c = m.controlled;
        boolean far = false;
        if (shotOn) {
            float e = U.ease(18, dt);
            aimZ += (aim[0] - aimZ) * e; aimY += (aim[1] - aimY) * e;
            if (world.project(Pitch.HL, aimY, aimZ, pt) && pt[0] * ui.w < ui.w - safeR - 20) {
                boolean over = aimY > Pitch.GH - 0.1f;
                ui.target(pt[0] * ui.w, pt[1] * 720, m.charge >= 0 && m.chargeShot ? 22 : 17, over ? Ui.SOFT : Ui.CORAL, 1);
            } else far = true;
        } else far = att && c != null && c.x < Pitch.HL - Match.SHOT_RANGE + 4;
        edgeA += ((far ? 1 : 0) - edgeA) * U.ease(6, dt);
        if (edgeA < 0.02f || !world.project(Pitch.HL, 1, 0, pt)) return;
        float x = ui.w - safeR - 74 + 5 * U.sin(time * 4), y = U.clamp(pt[1] * 720, 150, 300);
        ui.icon("right", x + 38, y, 62, Ui.INK, edgeA); ui.icon("right", x + 37, y, 44, Ui.CORAL, edgeA); ui.target(x, y, 19, Ui.CORAL, edgeA);
    }

    private void sprintBar(Player p) {
        float x = ctl.bx[2], y = ctl.by[2] + ctl.br[2] + 12, bw = 90;
        if (p.energy > 0.985f) return;
        ui.rect(x - bw / 2 - 3, y - 3, bw + 6, 15, 0, Ui.INK, 0.9f);
        ui.rect(x - bw / 2, y, Math.max(2, bw * p.energy), 9, 0, p.energy < 0.25f ? Ui.CORAL : Ui.GOLD, 1);
    }

    private void power(Match m) {
        Player c = m.isPens() ? m.penTaker : m.controlled;
        if (c == null || !world.project(c.x, 0, c.z, pt)) return;
        float x = pt[0] * ui.w, y = pt[1] * 720 + 30, bw = 130;
        if (m.isPens()) { x = ui.w / 2; y = 640; bw = 260; }
        ui.rect(x - bw / 2 - 3, y - 3, bw + 6, 20, 0, Ui.INK, 0.9f);
        boolean high = m.chargeShot && m.charge > 0.86f;
        ui.rect(x - bw / 2, y, Math.max(4, bw * m.charge), 14, 0, high ? Ui.SOFT : m.chargeShot ? Ui.CORAL : Ui.SKY, 1);
        if (m.chargeShot) ui.rect(x - bw / 2 + bw * 0.86f, y, 2, 14, 0, 0xFFFFFF, 0.8f);
    }

    private void penaltyHud(Match m, float dt) {
        boolean kick = m.restartSide == 0;
        if (kick && !m.penStruck) {
            float gx = m.penEnd * Pitch.HL, z = m.penEnd * m.penAim * Pitch.GW * 0.93f, y = 0.25f + m.penAimY * 1.95f;
            if (world.project(gx, y, z, pt)) {
                float x = pt[0] * ui.w, yy = pt[1] * 720, r = 24 + 14 * Math.max(0, m.penPower - 0.6f);
                ui.target(x, yy, r, Ui.CORAL, 1);
            }
        } else if (!kick && !m.penStruck) {
            m.aimDive(session.pad, aim);
            diveZ += (aim[0] - diveZ) * U.ease(16, dt); diveY += (aim[1] - diveY) * U.ease(16, dt);
            if (world.project(m.penEnd * Pitch.HL, diveY, diveZ, pt)) ui.target(pt[0] * ui.w, pt[1] * 720, 26, Ui.GOLD, 1);
        }
    }

    private void radar(Match m) {
        float rw = 210, rh = rw * Pitch.HW / Pitch.HL, x = ui.w / 2 - rw / 2, y = 720 - rh - 16;
        // On squarer screens the buttons reach the middle: move the map to the top.
        if (Math.abs(ctl.bx[0] - ui.w / 2) < rw / 2 + ctl.br[0] + 8) y = 16;
        ui.rect(x, y, rw, rh, 1, Ui.INK, 0.38f); ui.frame(x, y, rw, rh, 1, 2.5f, Ui.CREAM, 0.75f); ui.rect(x + rw / 2 - 1, y, 2, rh, 0, Ui.CREAM, 0.45f);
        // Each end in the colours of the side defending it.
        ui.rect(x, y, 9, rh, 0, m.teams[0].club.shirt, 1); ui.rect(x + rw - 9, y, 9, rh, 0, m.teams[1].club.shirt, 1);
        float sx = rw / (2 * Pitch.HL), cy = y + rh / 2, cx = x + rw / 2;
        for (int s = 1; s >= 0; s--) for (Player p : m.teams[s].p) {
            if (p.off) continue;
            boolean c = p == m.controlled;
            float px = cx + U.clamp(p.x, -Pitch.HL, Pitch.HL) * sx, py = cy + U.clamp(p.z, -Pitch.HW, Pitch.HW) * sx;
            if (c) ui.circle(px, py, 8, Ui.GOLD, 1);
            ui.circle(px, py, 4.6f, m.teams[s].club.shirt, 0.95f);
        }
        ui.circle(cx + U.clamp(m.ball.x, -Pitch.HL, Pitch.HL) * sx, cy + U.clamp(m.ball.z, -Pitch.HW, Pitch.HW) * sx, 3.4f, 0xFFFFFF, 1);
    }
}
