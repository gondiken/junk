package kickabout;

import kickabout.data.Book;
import kickabout.data.Club;
import kickabout.data.Clubs;
import kickabout.data.Cup;
import kickabout.data.League;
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
    public static final int HOME = 0, QUICK = 1, LEAGUE = 2, CUP = 3, NATIONS = 4, CLUB = 5, PLAYER = 6, SETTINGS = 7, PICK = 8, PLAY = 9, KIT = 10, ABOUT = 11;
    /** What the match in progress counts towards. */
    public static final int FRIENDLY = 0, FOR_LEAGUE = 1, FOR_CUP = 2, FOR_NATIONS = 3, PRACTICE = 4, SHOOTOUT = 5;

    public final Platform os;
    public final Gl gl;
    public final Settings set = new Settings();
    public final Book book = new Book();
    public League league;
    public Cup cup, nations;
    public final World world;
    public final Ui ui;
    final Menus menus;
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
        Font font = new Font(gl, os);
        world = new World(gl, font);
        ui = new Ui(gl, font);
        menus = new Menus(this);
        backdrop();
    }

    /** A quiet computer match behind the menus. */
    void backdrop() {
        MatchConfig c = new MatchConfig();
        c.human = -1; c.level = 2; c.length = 3600; c.fouls = false; c.tempo = 0.86f;
        c.seed = System.nanoTime();
        c.home = book.own;
        c.away = book.get((int) ((c.seed >>> 8) % 30));
        session = new Session(this, c, set.ground);
        paused = false;
    }

    /** Continue a match that was being played when the graphics context was lost. */
    public void adopt(Game old) {
        if (old.screen != PLAY) return;
        purpose = old.purpose; atHome = old.atHome; opponent = old.opponent;
        int lesson = old.session.lesson;
        session = new Session(this, old.session.m, old.session.ground);
        session.lesson = lesson;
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

    private boolean overPause(float x, float y) { return x > ui.w - safeR - 100 && y < 100; }

    private boolean playing() { return screen == PLAY && !paused && session.m.phase != Match.HALFTIME && session.m.phase != Match.FULLTIME; }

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

    public void saveAll() { os.save("settings", set.save()); os.save("club", Store.club(book.own)); saveComps(); }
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
        c.human = 0; c.level = set.level; c.length = Settings.SECONDS[set.length]; c.fouls = set.fouls; c.autoSwitch = set.autoSwitch;
        c.tempo = Settings.TEMPO[set.tempo];
        c.knockout = purpose == FOR_CUP || purpose == FOR_NATIONS && !nations.inGroups();
        c.practice = purpose == PRACTICE; c.shootoutOnly = purpose == SHOOTOUT;
        c.seed = System.nanoTime();
        session = new Session(this, c, ground);
        if (purpose == PRACTICE && !set.taught) session.lesson = 0;
        paused = false; pausedTeam = false;
        go(PLAY);
        ctl.reset();
        sound(Sfx.WHISTLE, 0.35f, 1);
    }

    /** Record the finished match once, then return to where it came from. */
    void finish() {
        Match m = session.m;
        int a = m.teams[0].score, b = m.teams[1].score;
        int pens = m.pens[0].isEmpty() && m.pens[1].isEmpty() ? 0 : m.penScore(0) > m.penScore(1) ? 1 : 2;
        int to = HOME;
        if (purpose == FOR_LEAGUE) { league.play(a, b, book); to = LEAGUE; }
        else if (purpose == FOR_CUP) { cup.play(a, b, pens, book); to = CUP; }
        else if (purpose == FOR_NATIONS) { nations.play(a, b, pens, book); to = NATIONS; }
        else if (purpose == FRIENDLY) to = QUICK;
        saveAll();
        backdrop();
        go(to);
    }

    /** Leave without recording anything: the fixture can be played again later. */
    void leave() {
        if (purpose == PRACTICE) { set.taught = true; saveAll(); }
        int to = purpose == FOR_LEAGUE ? LEAGUE : purpose == FOR_CUP ? CUP : purpose == FOR_NATIONS ? NATIONS : purpose == FRIENDLY ? QUICK : HOME;
        backdrop();
        go(to);
    }

    void go(int s) { screen = s; transition = 1; ui.consume(); menus.enter(s); }

    // ------------------------------------------------------------ sound

    public void sound(int id, float v, float pitch) {
        // The match behind the menus stays silent.
        if (screen != PLAY && id < Sfx.TAP) return;
        float k = set.effects / 4f;
        if (k > 0) os.sound(id, U.clamp(v * k * 1.2f, 0, 1), pitch);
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
    }

    private void hud(float dt) {
        Match m = session.m;
        float L = safeL + 24, R = ui.w - safeR - 24;
        boolean clean = session.replaying || paused || m.phase == Match.HALFTIME && m.phaseT > 0.6f || m.over() && m.phaseT > 0.9f;
        if (!clean) {
            if (m.cfg.practice) { ui.rect(L, 18, 200, 50, 25, Ui.PANEL, 0.72f); ui.icon("cone", L + 34, 43, 32, Ui.GOLD, 1); ui.text("Practice", L + 62, 43, 25, Ui.CREAM, 1, 0); }
            else scoreboard(L, 18);
        }
        if (playing()) {
            if (ui.round("pause", R - 34, 52, 32, Ui.PANEL, 0.6f, Ui.CREAM)) { paused = true; pausedTeam = false; ctl.reset(); sound(Sfx.TAP, 0.4f, 1); }
            if (!clean && m.phase != Match.GOAL) {
                boolean att = m.attacking(), pen = m.isPens();
                boolean kick = pen && m.restartSide == 0, keep = pen && !kick;
                boolean hold = m.owner != null && m.owner.state == Player.HOLD && att;
                boolean thr = m.phase == Match.RESTART && m.restart == Match.THROW && att;
                String[] ic = pen ? new String[]{null, kick ? "shoot" : "glove", null} : att ? new String[]{"pass", "shoot", "sprint"} : new String[]{"switch", "slide", "sprint"};
                String[] lb = pen ? new String[]{"", kick ? "SHOOT" : "DIVE", ""} : att ? new String[]{thr ? "THROW" : "PASS", hold ? "KICK" : thr ? "THROW" : "SHOOT", "SPRINT"} : new String[]{"SWITCH", "SLIDE", "SPRINT"};
                ctl.draw(ui, ic, lb, pen);
                if (m.controlled != null && !pen) sprintBar(m.controlled);
                if (m.charge >= 0) power(m);
                if (pen) penaltyHud(m);
                if (set.radar && !pen) radar(m);
                if (set.names && !pen && m.controlled != null) nameTag(m.controlled);
            }
            if (session.skippable()) { float a = 0.55f + 0.2f * U.sin(time * 3); ui.text(session.replaying ? "Replay. Tap to skip" : "Tap to continue", ui.w / 2, 684, 23, Ui.CREAM, a, 1); }
            if (session.lesson >= 0) {
                String s = Session.LESSONS[session.lesson];
                float tw = Math.min(ui.font.width(s, 27) + 60, ui.w - 260);
                ui.rect(ui.w / 2 - tw / 2, 92, tw, 60, 30, Ui.PANEL, 0.86f);
                ui.fit(s, ui.w / 2, 122, 27, tw - 50, Ui.CREAM, 1, 1);
            }
        }
        if (session.noteT < 2.4f && !session.replaying) {
            float t = session.noteT, a = U.clamp(t * 6, 0, 1) * U.clamp((2.4f - t) * 3, 0, 1), y = 150 - 14 * (1 - U.clamp(t * 5, 0, 1));
            float tw = Math.max(ui.font.width(session.note, 46), ui.font.width(session.noteSub, 26)) + 90, th = session.noteSub.length() > 0 ? 112 : 78;
            ui.rect(ui.w / 2 - tw / 2, y, tw, th, 34, Ui.PANEL, 0.80f * a);
            ui.text(session.note, ui.w / 2, y + 40, 46, Ui.CREAM, a, 1);
            if (session.noteSub.length() > 0) ui.text(session.noteSub, ui.w / 2, y + 82, 26, Ui.MINT, a, 1);
        }
        if (paused) menus.pause();
        else if (m.phase == Match.HALFTIME && m.phaseT > 0.6f) menus.interval();
        else if (m.phase == Match.FULLTIME && m.phaseT > 0.9f) menus.result();
    }

    private void scoreboard(float x, float y) {
        Match m = session.m;
        Team a = m.teams[0], b = m.teams[1];
        boolean pens = m.period == 3;
        String score = pens && !m.cfg.shootoutOnly ? a.score + "-" + b.score + "  (" + m.penScore(0) + "-" + m.penScore(1) + ")" : pens ? m.penScore(0) + " - " + m.penScore(1) : a.score + " - " + b.score;
        String clock = pens ? "Pens" : m.goldenGoal ? "Golden goal" : m.minute() + "'";
        float sw = ui.font.width(score, 30), ww = 96 + 96 + sw + 34, cw = ui.font.width(clock, 23) + 32;
        ui.rect(x, y, ww + cw, 52, 26, Ui.PANEL, 0.78f);
        ui.rect(x + 14, y + 14, 9, 24, 4, a.club.shirt, 1); ui.text(a.club.code, x + 32, y + 26, 25, Ui.CREAM, 1, 0);
        ui.text(score, x + ww / 2, y + 26, 30, 0xFFFFFF, 1, 1);
        ui.rect(x + ww - 23, y + 14, 9, 24, 4, b.club.shirt, 1); ui.text(b.club.code, x + ww - 32, y + 26, 25, Ui.CREAM, 1, 2);
        ui.text(clock, x + ww + cw / 2 - 6, y + 26, 23, Ui.MINT, 1, 1);
        if (pens) for (int s = 0; s < 2; s++) {
            int n = m.pens[s].size(), from = Math.max(0, n - 5);
            for (int i = 0; i < 5; i++) {
                float cx = x + 24 + i * 24 + (s == 1 ? ww - 146 : 0), cy = y + 70;
                if (from + i < n) ui.circle(cx, cy, 8, m.pens[s].get(from + i) ? Ui.MINT : Ui.CORAL, 1); else ui.ring(cx, cy, 8, 2, 0xFFFFFF, 0.6f);
            }
        }
    }

    private final float[] pt = new float[2];

    private void nameTag(Player p) {
        if (!world.project(p.x, 2.35f + p.y, p.z, pt)) return;
        float x = pt[0] * ui.w, y = pt[1] * 720;
        ui.text(p.info.name, x + 1, y - 20, 21, Ui.INK, 0.55f, 1);
        ui.text(p.info.name, x, y - 21, 21, 0xFFFFFF, 0.95f, 1);
        ui.icon("tri", x, y - 2, 17, session.m.attacking() ? Ui.GOLD : Ui.SKY, 1);
    }

    private void sprintBar(Player p) {
        float x = ctl.bx[2], y = ctl.by[2] + ctl.br[2] + 12, bw = 90;
        if (p.energy > 0.985f) return;
        ui.rect(x - bw / 2, y, bw, 9, 4.5f, Ui.INK, 0.45f);
        ui.rect(x - bw / 2, y, Math.max(9, bw * p.energy), 9, 4.5f, p.energy < 0.25f ? Ui.CORAL : Ui.SKY, 0.95f);
    }

    private void power(Match m) {
        Player c = m.isPens() ? m.penTaker : m.controlled;
        if (c == null || !world.project(c.x, 0, c.z, pt)) return;
        float x = pt[0] * ui.w, y = pt[1] * 720 + 30, bw = 130;
        if (m.isPens()) { x = ui.w / 2; y = 640; bw = 260; }
        ui.rect(x - bw / 2 - 3, y - 3, bw + 6, 20, 10, Ui.INK, 0.6f);
        boolean high = m.chargeShot && m.charge > 0.86f;
        ui.rect(x - bw / 2, y, Math.max(14, bw * m.charge), 14, 7, high ? Ui.CORAL : m.chargeShot ? Ui.GOLD : Ui.MINT, 1);
        if (m.chargeShot) ui.rect(x - bw / 2 + bw * 0.86f, y, 2, 14, 0, 0xFFFFFF, 0.8f);
    }

    private void penaltyHud(Match m) {
        boolean kick = m.restartSide == 0;
        if (kick && !m.penStruck) {
            float gx = m.penEnd * Pitch.HL, z = m.penEnd * m.penAim * Pitch.GW * 0.93f, y = 0.25f + m.penAimY * 1.95f;
            if (world.project(gx, y, z, pt)) {
                float x = pt[0] * ui.w, yy = pt[1] * 720, r = 24 + 14 * Math.max(0, m.penPower - 0.6f);
                ui.ring(x, yy, r, 4, 0xFFFFFF, 0.95f); ui.circle(x, yy, 5, Ui.CORAL, 1);
            }
        }
        if (m.phaseT < 2.6f && !m.penStruck) ui.text(kick ? "Aim with the stick, hold SHOOT, let go" : "Hold the stick the way you want to dive", ui.w / 2, 96, 26, 0xFFFFFF, U.clamp((2.6f - m.phaseT) * 2, 0, 0.95f), 1);
    }

    private void radar(Match m) {
        float rw = 210, rh = rw * Pitch.HW / Pitch.HL, x = ui.w / 2 - rw / 2, y = 720 - rh - 16;
        // On squarer screens the buttons reach the middle: move the map to the top.
        if (Math.abs(ctl.bx[0] - ui.w / 2) < rw / 2 + ctl.br[0] + 8) y = 16;
        ui.rect(x, y, rw, rh, 10, Ui.INK, 0.28f); ui.frame(x, y, rw, rh, 10, 2, 0xFFFFFF, 0.25f); ui.rect(x + rw / 2 - 1, y, 2, rh, 0, 0xFFFFFF, 0.2f);
        float sx = rw / (2 * Pitch.HL), cy = y + rh / 2, cx = x + rw / 2;
        for (int s = 1; s >= 0; s--) for (Player p : m.teams[s].p) {
            if (p.off) continue;
            boolean c = p == m.controlled;
            float px = cx + U.clamp(p.x, -Pitch.HL, Pitch.HL) * sx, py = cy + U.clamp(p.z, -Pitch.HW, Pitch.HW) * sx;
            if (c) ui.circle(px, py, 7, 0xFFFFFF, 0.95f);
            ui.circle(px, py, 4.6f, m.teams[s].club.shirt, 0.95f);
        }
        ui.circle(cx + U.clamp(m.ball.x, -Pitch.HL, Pitch.HL) * sx, cy + U.clamp(m.ball.z, -Pitch.HW, Pitch.HW) * sx, 3.4f, 0xFFFFFF, 1);
    }
}
