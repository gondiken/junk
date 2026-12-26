package kickabout;

import java.util.List;

import kickabout.data.Book;
import kickabout.data.Club;
import kickabout.data.Clubs;
import kickabout.data.Cup;
import kickabout.data.Formation;
import kickabout.data.Gear;
import kickabout.data.League;
import kickabout.data.PlayerInfo;
import kickabout.data.Road;
import kickabout.data.Row;
import kickabout.gfx.Stadium;
import kickabout.sim.Match;
import kickabout.sim.Skill;
import kickabout.sim.Team;
import kickabout.sim.Watch;
import kickabout.ui.Ui;

/** Every screen that is not the match itself. */
final class Menus {
    private final Game g;
    private final Ui ui;
    private final Settings set;
    private float scroll, scrollV;
    private int picking, division = 2, selected = -1, editing = -1, field = -1, tab;
    private boolean pickNations, confirm;
    /** Which club the squad screen edits: normally the person's own; during a match the side being played. */
    private Club edit;
    private boolean fromMatch;

    static final int[] KIT = {0xD23A34, 0xE86A2A, 0xF6C431, 0xFFF1C9, 0x7BC8A4, 0x2F8F57, 0x165C45, 0x2BA7A0, 0x8FD0F0, 0x2F7DD1, 0x24408F, 0x222A44,
        0x6B3FA0, 0xE8597A, 0xF29ABF, 0x7A1F3D, 0x8A4B2A, 0x8B95A5, 0x2A2A2A, 0xF4F4F0};
    static final String[] PATTERNS = {"Plain", "Stripes", "Hoops", "Halves", "Sash", "Sleeves", "Chevron", "Checks", "Pinstripe", "Fade", "Slant", "Quarters"};
    static final String[] TACTICS = {"Careful", "Balanced", "Adventurous"};
    static final String[] DIV = {"Division One", "Division Two", "Division Three"};

    Menus(Game g) { this.g = g; ui = g.ui; set = g.set; edit = g.book.own; }

    void enter(int s) {
        scroll = scrollV = 0; confirm = false;
        if (s == Game.CLUB) { if (!fromMatch) edit = g.book.own; }
        if (s != Game.PLAYER && s != Game.CLUB) selected = -1;
    }

    private void tap() { g.sound(Sfx.TAP, 0.45f, 1); }
    private void go(int s) { tap(); g.go(s); }

    // Shared layout values.
    private float L() { return ui.safeL + 36; }
    private float R() { return ui.w - ui.safeR - 36; }

    void draw(float dt) {
        if (g.screen == Game.QUICK) window(); else if (!g.posing()) sheet(); else margins(14);
        if (ui.dy != 0) scrollV = ui.dy / Math.max(dt, 0.004f);
        scroll += ui.dy + (ui.dy == 0 ? scrollV * dt : 0);
        scrollV *= 1 - Math.min(1, dt * 4);
        switch (g.screen) {
            case Game.QUICK: quick(); break;
            case Game.LEAGUE: league(); break;
            case Game.CUP: cup(g.cup, false); break;
            case Game.NATIONS: cup(g.nations, true); break;
            case Game.CLUB: club(); break;
            case Game.KIT: kit(); break;
            case Game.PLAYER: player(); break;
            case Game.SETTINGS: settings(L(), 104, false); break;
            case Game.PICK: pick(); break;
            case Game.ABOUT: about(); break;
            case Game.ROAD: road(); break;
            case Game.GEAR: gearScreen(); break;
            case Game.PRIZE: prize(); break;
            case Game.COACH: title("Coach"); if (g.screen == Game.COACH) g.coach.page(L(), R()); break;
            default: home();
        }
    }

    void back() {
        if (g.screen == Game.PLAY) {
            Match m = g.session.m;
            if (g.pausedTeam) { g.pausedTeam = false; return; }
            if (m.drill != null && m.drill.over) { g.coach.done(false); return; }
            if (m.phase == Match.FULLTIME) { if (m.phaseT > 0.9f) g.finish(-1); return; }
            if (m.phase == Match.HALFTIME) return;
            g.paused = !g.paused; confirm = false;
            g.ctl.reset();
            return;
        }
        switch (g.screen) {
            case Game.HOME: g.saveAll(); g.os.quit(); return;
            case Game.PLAYER: g.sound(Sfx.BACK, 0.4f, 1); if (fromMatch) { backToMatch(); return; } g.go(Game.CLUB); return;
            case Game.KIT: g.sound(Sfx.BACK, 0.4f, 1); g.go(Game.CLUB); return;
            case Game.PICK: g.sound(Sfx.BACK, 0.4f, 1); g.go(picking <= 1 ? Game.QUICK : picking == 2 ? Game.LEAGUE : picking == 3 ? Game.CUP : Game.NATIONS); return;
            case Game.ABOUT: g.sound(Sfx.BACK, 0.4f, 1); g.go(Game.SETTINGS); return;
            case Game.PRIZE: g.won = null; stage = -1; g.go(Game.ROAD); return;
            default: g.sound(Sfx.BACK, 0.4f, 1); g.saveAll(); g.go(Game.HOME);
        }
    }

    private void backToMatch() { fromMatch = false; g.go(Game.PLAY); g.paused = true; g.pausedTeam = true; }

    /** The whole screen as one page of the programme. */
    private void sheet() { ui.rect(-20, -20, ui.w + 40, 760, 0, Ui.PAPER, 1); }

    /** Bare paper round a picture. */
    private void margins(float m) {
        ui.rect(-20, -20, ui.w + 40, 20 + m, 0, Ui.PAPER, 1); ui.rect(-20, 720 - m, ui.w + 40, 20 + m, 0, Ui.PAPER, 1);
        ui.rect(-20, -20, 20 + m, 760, 0, Ui.PAPER, 1); ui.rect(ui.w - m, -20, 20 + m, 760, 0, Ui.PAPER, 1);
    }

    /** Each part of the programme is printed in its own ink. */
    private int band() {
        if (g.screen == Game.PLAY) return Ui.TEXT;
        switch (g.screen) {
            case Game.QUICK: case Game.PICK: return Ui.BLUE;
            case Game.LEAGUE: return Ui.GREEN;
            case Game.CUP: return Ui.OCHRE;
            case Game.NATIONS: return 0x7A3B52;
            case Game.ROAD: case Game.GEAR: return Ui.RED;
            case Game.COACH: return Ui.GREEN;
            default: return Ui.TEXT;
        }
    }

    private void title(String t) { if (heading(t)) back(); }

    private boolean heading(String t) {
        ui.rect(-20, -20, ui.w + 40, 104, 0, band(), 1);
        ui.rect(-20, 88, ui.w + 40, 3, 0, band(), 1);
        ui.fit(t, L() + 62, 43, 48, ui.w * 0.5f, Ui.CARD, 1, 0);
        ui.icon("left", L() + 18, 43, 42, ui.held(L() - 20, 0, 90, 88) ? Ui.TINT : Ui.CARD, 1);
        return ui.hit(L() - 40, 0, 120, 88);
    }

    // ------------------------------------------------------------ home

    private float homeW() { return Math.min(620, (R() - L()) * 0.50f); }

    /** The cover and contents page: a column of paper beside the picture. */
    private void home() {
        float x = L() - 6, w = homeW(), in = 30, lx = x + in, lw = w - 2 * in;
        ui.panel(x, 30, w, 660);
        // The name, in two inks that do not quite line up.
        // Two big words with the small one between them, as on a cup final poster.
        float gap = 14, size = 100 * (lw - 2 * gap) / (ui.font.width("ROAD", 100) + ui.font.width("CUP", 100) + ui.font.width("TO", 60));
        size = Math.min(size, 128);
        float rw = ui.font.width("ROAD", size), mw = ui.font.width("TO", size * 0.60f), tx = x + w / 2 - (rw + mw + ui.font.width("CUP", size) + 2 * gap) / 2, mx = tx + rw + gap + mw / 2;
        for (int i = 0; i < 2; i++) {
            float o = i == 0 ? 4 : 0, a = i == 0 ? 0.9f : 1;
            int c = i == 0 ? Ui.OCHRE : Ui.RED;
            ui.text("ROAD", tx + o, 110 + o, size, c, a, 0); ui.text("CUP", tx + rw + mw + 2 * gap + o, 110 + o, size, c, a, 0);
        }
        ui.text("TO", mx, 110, size * 0.60f, Ui.TEXT, 1, 1);
        Road r = g.road;
        float y = 188, rh = 104;
        boolean hd = ui.held(lx, y, lw, rh);
        ui.rect(lx, y, lw, rh, 2, hd ? 0x8F2F1E : Ui.RED, 1);
        ui.rect(lx + 6, y + 6, lw - 12, rh - 12, 0, 0, 0);
        ui.text("The Road", lx + 22, y + 38, 50, Ui.CARD, 1, 0);
        ui.fit(r.finished() ? "All 40 matches won" : "Match " + (r.done + 1) + " of 40", lx + 22, y + 78, 22, lw - 270, Ui.CARD, 1, 0);
        ui.circle(lx + lw - 56, y + rh / 2, 36, Ui.CARD, 1); ui.icon("play", lx + lw - 53, y + rh / 2, 44, Ui.RED, 1);
        if (!r.finished()) {
            Gear p = Gear.prize(r.done);
            ui.stamp(lx + lw - 206, y + 8, 90, 88, 4, Ui.CARD, 1);
            gear(p, lx + lw - 161, y + 52, 30);
        }
        if (ui.hit(lx, y, lw, rh)) { stage = -1; go(Game.ROAD); }
        String lg = g.league == null ? "Start a season" : g.league.finished() ? "Season finished" : DIV[g.league.userDiv()] + ", match " + (g.league.round + 1);
        y += rh + 8;
        float eh = 51;
        if (entry("Quick match", "Any two teams", lx, y, lw, eh)) go(Game.QUICK);
        if (entry("League", lg, lx, y + eh, lw, eh)) go(Game.LEAGUE);
        if (entry("Club cup", cupLine(g.cup, "Sixteen clubs"), lx, y + eh * 2, lw, eh)) go(Game.CUP);
        if (entry("Nations cup", cupLine(g.nations, "Thirty-two countries"), lx, y + eh * 3, lw, eh)) go(Game.NATIONS);
        if (entry("Penalties", "A quick shootout", lx, y + eh * 4, lw, eh)) { tap(); g.start(Game.SHOOTOUT, valid(set.home), other(), true, set.ground); return; }
        if (entry("Practice", "Empty pitch, no clock", lx, y + eh * 5, lw, eh)) { tap(); g.start(Game.PRACTICE, Book.OWN, 20, true, 0); return; }
        y += eh * 6 + 8;
        ui.rect(lx, y, lw, 3, 0, Ui.TEXT, 1);
        String[] foot = {"Gear", "My club", "Coach", "Settings"};
        for (int i = 0; i < 4; i++) {
            float cw = lw / 4, cx = lx + i * cw;
            if (i > 0) ui.rect(cx - 1, y + 14, 2, 38, 0, Ui.TEXT, 0.7f);
            ui.fit(foot[i], cx + cw / 2, y + 34, 32, cw - 16, ui.held(cx, y, cw, 66) ? Ui.RED : Ui.TEXT, 1, 1);
            if (ui.hit(cx, y, cw, 70)) go(i == 0 ? Game.GEAR : i == 1 ? Game.CLUB : i == 2 ? Game.COACH : Game.SETTINGS);
        }
    }

    /** A line of the contents: name, dots, and where things stand. */
    private boolean entry(String name, String note, float x, float y, float w, float h) {
        int c = ui.held(x, y, w, h) ? Ui.RED : Ui.TEXT;
        float nw = ui.font.width(name, 36), tw = Math.min(ui.font.width(note, 21), w - nw - 60);
        ui.text(name, x + 2, y + h / 2, 36, c, 1, 0);
        ui.leader(x + nw + 16, x + w - tw - 12, y + h / 2 + 9, c, 0.55f);
        ui.fit(note, x + w - 2, y + h / 2 + 3, 21, tw, c, 1, 2);
        return ui.hit(x, y, w, h);
    }

    /** Right-hand end of what covers the left of a screen with a figure on it. */
    float edge() { return g.screen == Game.HOME ? L() + homeW() - 20 : L() + (g.screen == Game.GEAR ? Math.min(860, (R() - L()) * 0.66f) : Math.min(620, (R() - L()) * 0.56f)); }

    // ------------------------------------------------------------ the Road and what it gives

    /** Open tab on the gear screen; the figure beside it changes to suit. */
    int gearTab;
    private int stage = -1, pickedMatch;

    /** A small picture of a piece of gear. r is about half its height. */
    private void gear(Gear p, float x, float y, float r) {
        switch (p.kind) {
            case Gear.BALL: g.ballIcon(p, x, y, r); break;
            case Gear.BOOTS: case Gear.GLOVES: g.itemIcon(p, null, x, y, r); break;
            case Gear.SHIRT: {
                Club c = new Club();
                c.shirt = g.book.own.shirt; c.shirt2 = g.book.own.shirt2; c.pattern = p.index == 0 ? 1 : p.style;
                kitIcon(c, x, y, r * 2.2f);
                break;
            }
            case Gear.TRAIL:
                for (int i = 11; i >= 0; i--) ui.circle(x + r * 0.55f - i * r * 0.14f, y - r * 0.3f + i * r * 0.10f, r * (0.42f - i * 0.028f), p.style == 1 ? BAND[i / 2] : U.mix(p.a, p.b, i / 11f), p.index == 0 ? 0.35f : 0.9f);
                ui.circle(x + r * 0.62f, y - r * 0.36f, r * 0.40f, 0xFFFFFF, 1);
                break;
            default: g.itemIcon(p, g.book.own, x, y, r * 1.15f);
        }
    }

    private static final int[] BAND = {0xF0637A, 0xF79A4A, 0xF6DC4A, 0x6FD08A, 0x55B4EE, 0x9A7BEA};

    private void road() {
        title("The Road");
        Road r = g.road;
        if (stage < 0) { pickedMatch = Math.min(r.done, Road.MATCHES - 1); stage = Road.stage(pickedMatch); }
        ui.text(r.done + " of 40 won", R(), 43, 34, Ui.CARD, 1, 2);
        float x = L(), w = (R() - L() - 24) * 0.62f, y = 100, h = 590;
        ui.panel(x, y, w, h);
        if (stage > 0 && ui.round("left", x + 50, y + 50, 26, Ui.TINT, 1, Ui.TEXT)) { stage--; tap(); }
        if (stage < 5 && ui.round("right", x + w - 50, y + 50, 26, Ui.TINT, 1, Ui.TEXT)) { stage++; tap(); }
        ui.text(Stadium.NAMES[stage], x + w / 2, y + 36, 34, Ui.TEXT, 1, 1); ui.text(Stadium.MOODS[stage], x + w / 2, y + 68, 21, Ui.DIM, 1, 1);
        int a = Road.STAGE[stage], n = Road.STAGE[stage + 1] - a;
        for (int i = 0; i < n; i++) {
            float px = nodeX(i, n, x, w), py = nodeY(i, n, y);
            if (i + 1 < n) {
                float qx = nodeX(i + 1, n, x, w), qy = nodeY(i + 1, n, y);
                for (int k = 1; k < 9; k++) ui.circle(U.lerp(px, qx, k / 9f), U.lerp(py, qy, k / 9f), 4, a + i < r.done ? Ui.RED : 0xB9A67A, 1);
            }
        }
        for (int i = 0; i < n; i++) {
            int m = a + i;
            float px = nodeX(i, n, x, w), py = nodeY(i, n, y);
            boolean won = m < r.done, next = m == r.done;
            float sw = 96, sh = 100;
            if (m == pickedMatch) ui.rect(px - sw / 2 - 8, py - sh / 2 - 8, sw + 16, sh + 16, 2, Ui.TEXT, 1);
            else ui.stamp(px - sw / 2 + 3, py - sh / 2 + 4, sw, sh, 4, Ui.TEXT, 0.28f);
            ui.stamp(px - sw / 2, py - sh / 2, sw, sh, 4, won ? 0xFFF9E8 : Ui.TINT, 1);
            ui.rect(px - sw / 2 + 9, py - sh / 2 + 9, sw - 18, sh - 18, 0, won ? STAGE[stage] : next ? 0xEBBE63 : 0xCDBB90, 1);
            gear(Gear.prize(m), px, py + 4, 27);
            ui.text("" + (m + 1), px - sw / 2 + 15, py - sh / 2 + 22, 18, won || next ? Ui.TEXT : Ui.DIM, 1, 0);
            if (won) { postmark(px + 26, py + 26); }
            ui.fit(Gear.prize(m).name, px, i % 2 == 0 ? py + 72 : py - 72, 21, 150, Ui.TEXT, won || next ? 1 : 0.75f, 1);
            if (ui.hit(px - 56, py - 56, 112, 132)) { pickedMatch = m; tap(); }
        }
        // The pointer that marks you on the pitch marks where you are here too.
        if (r.done >= a && r.done < a + n) { int i = r.done - a; ui.pointer(nodeX(i, n, x, w), nodeY(i, n, y) - (i % 2 == 0 ? 80 : 112) + 5 * U.sin(g.time * 4), 40, Ui.GOLD, 1); }
        int m = pickedMatch;
        Club us = g.book.own, them = g.book.get(Road.opponent(m));
        Gear p = Gear.prize(m);
        float rx = x + w + 24, rw = R() - rx, cx = rx + rw / 2;
        ui.panel(rx, y, rw, h);
        ui.text("Match " + (m + 1), cx, y + 36, 30, Ui.TEXT, 1, 1);
        kitIcon(us, cx - rw * 0.27f, y + 114, 88); kitIcon(them, cx + rw * 0.27f, y + 114, 88);
        ui.text("v", cx, y + 112, 30, Ui.TEXT, 1, 1);
        ui.fit(us.name, cx - rw * 0.25f, y + 180, 23, rw * 0.44f, Ui.GREEN, 1, 1); ui.fit(them.name, cx + rw * 0.25f, y + 180, 23, rw * 0.44f, Ui.TEXT, 1, 1);
        float gr = Road.grade(m, set.level), bx = rx + 30, bw = rw - 60;
        ui.text(Skill.NAMES[Math.round(gr)], cx, y + 244, 23, Ui.TEXT, 1, 1);
        ui.rect(bx, y + 270, bw, 12, 0, Ui.TINT, 0.8f); ui.rect(bx, y + 270, Math.max(12, bw * (0.06f + 0.94f * gr / 4)), 12, 0, Ui.RED, 1);
        ui.rect(bx, y + 304, bw, 124, 0, Ui.TINT, 0.7f);
        gear(p, bx + 62, y + 366, 38);
        ui.text(m < r.done ? "Won" : "To win", bx + 122, y + 334, 19, m < r.done ? Ui.GREEN : Ui.DIM, 1, 0);
        ui.fit(p.name, bx + 122, y + 364, 28, bw - 136, Ui.TEXT, 1, 0);
        if (p.lifts()) lifts(p, bx + 122, y + 386, bw - 150, 6, false); else ui.fit(Gear.ONE[p.kind], bx + 122, y + 396, 19, bw - 136, Ui.DIM, 1, 0);
        ui.enabled = m <= r.done;
        if (ui.button(m <= r.done ? m < r.done ? "Play again" : "Play" : "", bx, y + 446, bw, 84, true)) { tap(); g.saveAll(); g.roadMatch = m; int l = g.coach.due(m); if (l >= 0) g.coach.before(l, m); else g.start(Game.FOR_ROAD, Book.OWN, Road.opponent(m), true, Road.stage(m)); }
        ui.enabled = true;
        if (m > r.done) ui.icon("lock", cx, y + 488, 54, Ui.TEXT, 0.9f);
    }

    /** One ink for each ground's stamps. */
    private static final int[] STAGE = {0x9CC08A, 0x8CBFCB, 0xE9B79E, 0xE88F55, 0x8E95C4, 0x7FB3B0};

    /** The mark of a match won. */
    private void postmark(float x, float y) {
        ui.ring(x, y, 24, 3, Ui.RED, 0.95f); ui.icon("check", x + 1, y, 34, Ui.RED, 1);
    }

    private static float nodeX(int i, int n, float x, float w) { return x + 88 + (w - 176) * i / (n - 1f); }
    private static float nodeY(int i, int n, float y) { return y + 330 + (i % 2 == 0 ? 112 : -112) * (i == 0 || i == n - 1 ? 0.7f : 1); }

    private boolean chosen(Gear p) { return p.kind == Gear.SHIRT ? p.index == 0 ? g.book.own.pattern <= 5 : g.book.own.pattern == p.style : g.road.worn[p.kind] == p.index; }

    private void wear(Gear p) {
        if (p.kind == Gear.SHIRT) { if (!chosen(p)) g.book.own.pattern = p.style; }
        else g.road.worn[p.kind] = p.index;
        g.preview = null;
        g.dress(); g.saveAll();
    }

    /** What a piece adds, as bars in the colours of the buttons they help. Words and the piece in use now (a tick on the bar) only where there is room. */
    private void lifts(Gear p, float x, float y, float w, float h, boolean words) {
        int[] v = p.kind == Gear.GLOVES ? new int[]{p.keeping} : new int[]{p.pace, p.shooting, p.passing}, c = p.kind == Gear.GLOVES ? new int[]{Ui.GREEN} : new int[]{Ui.OCHRE, Ui.RED, Ui.BLUE};
        Gear now = g.road.wearing(p.kind);
        int[] t = p.kind == Gear.GLOVES ? new int[]{now.keeping} : new int[]{now.pace, now.shooting, now.passing};
        String[] n = p.kind == Gear.GLOVES ? new String[]{"Saves"} : new String[]{"Pace", "Shooting", "Passing"};
        float lab = words ? 96 : 0, st = words ? 29 : h + 3, max = p.kind == Gear.GLOVES ? 10 : 7;
        for (int i = 0; i < v.length; i++) {
            float yy = y + i * st, bw = w - lab;
            if (words) ui.text(n[i], x, yy + h / 2, 21, Ui.TEXT, 1, 0);
            ui.rect(x + lab, yy, bw, h, 0, Ui.TINT, 1); if (v[i] > 0) ui.rect(x + lab, yy, bw * v[i] / max, h, 0, c[i], 1);
            if (words && now != p && t[i] > 0) ui.rect(x + lab + bw * t[i] / max - 2, yy - 5, 4, h + 10, 0, Ui.TEXT, 1);
        }
    }

    private void gearScreen() {
        title("Gear");
        float x = L(), w = Math.min(860, (R() - L()) * 0.66f), tw = (w - 5 * 8) / 6;
        for (int i = 0; i < Gear.KINDS; i++) {
            boolean on = i == gearTab;
            float tx = x + i * (tw + 8);
            ui.rect(tx, 104, tw, 52, 2, on ? Ui.TEXT : Ui.CARD, 1);
            if (!on) ui.frame(tx, 104, tw, 52, 2, 3, Ui.TEXT, 1);
            ui.fit(Gear.KIND[i], tx + tw / 2, 130, 28, tw - 16, on ? Ui.CARD : Ui.TEXT, 1, 1);
            if (ui.hit(tx, 98, tw, 58)) { gearTab = i; g.preview = null; g.dress(); g.poseT = 0; g.world.clearTrail(); tap(); }
        }
        Gear[] all = Gear.ALL[gearTab];
        int cols = 4;
        float gap = 12, cw = (w - gap * (cols - 1)) / cols, ch = 162;
        for (int i = 0; i < all.length; i++) {
            Gear p = all[i];
            float px = x + (i % cols) * (cw + gap), py = 172 + (i / cols) * (ch + gap);
            boolean own = g.road.owns(p), on = own && chosen(p), trying = g.preview == p;
            // A collector's card: a printed picture with its caption underneath.
            ui.rect(px, py, cw, ch, 3, ui.held(px, py, cw, ch) ? Ui.TINT : 0xFFF9E8, 1);
            ui.rect(px + 8, py + 8, cw - 16, 92, 0, own ? STAGE[(i + gearTab) % 6] : 0xD6C7A0, 1);
            if (on || trying) ui.frame(px - 3, py - 3, cw + 6, ch + 6, 3, 6, on ? Ui.RED : Ui.OCHRE, 1);
            gear(p, px + cw / 2, py + 54, 37);
            boolean lifts = p.lifts();
            ui.fit(p.name, px + cw / 2, py + (lifts ? 119 : 131), 27, cw - 20, Ui.TEXT, 1, 1);
            if (lifts) lifts(p, px + 14, py + 137, cw - 28, 5, false);
            if (on) postmark(px + cw - 28, py + 82);
            if (!own) ui.icon("lock", px + cw - 26, py + 26, 26, Ui.TEXT, 0.8f);
            if (ui.hit(px, py, cw, ch)) {
                tap(); g.poseT = 0;
                if (own) wear(p); else { g.preview = trying ? null : p; g.dress(); }
            }
        }
        Gear v = g.preview != null ? g.preview : g.wearing(gearTab);
        float fx = x + w + (R() - x - w) / 2;
        if (g.preview != null || v.lifts()) {
            float bw = Math.min(330, R() - x - w - 24), up = v.lifts() ? v.kind == Gear.GLOVES ? 40 : 96 : 0;
            ui.panel(fx - bw / 2, 104, bw, 94 + up - (g.preview == null ? 28 : 0));
            if (up > 0) lifts(v, fx - bw / 2 + 24, 166, bw - 48, 10, true);
            ui.fit(g.preview != null ? v.name : v.name, fx, 134, 30, bw - 24, Ui.TEXT, 1, 1); if (g.preview != null) ui.fit("Win it in match " + (v.match() + 1) + " of the Road", fx, 174 + up, 18, bw - 24, Ui.OCHRE, 1, 1);
        }
    }

    private void prize() {
        Gear p = g.won;
        if (p == null) { g.go(Game.ROAD); return; }
        float x = L(), w = Math.min(620, (R() - L()) * 0.56f), k = U.smooth(0, 0.5f, g.poseT);
        ui.panel(x, 110, w, 500);
        ui.text("Match " + (p.match() + 1) + " won", x + w / 2, 158, 28, Ui.GREEN, 1, 1);
        ui.stamp(x + w / 2 - 110 * k, 290 - 104 * k, 220 * k, 208 * k, 6, 0xFFF9E8, 1); ui.rect(x + w / 2 - 94 * k, 290 - 88 * k, 188 * k, 176 * k, 0, STAGE[Road.stage(p.match())], 1);
        gear(p, x + w / 2, 290, 62 * k);
        ui.fit(p.name, x + w / 2, 424, 50, w - 60, Ui.TEXT, 1, 1);
        if (p.lifts()) lifts(p, x + w * 0.2f, p.kind == Gear.GLOVES ? 466 : 452, w * 0.6f, 6, false); else ui.text(Gear.ONE[p.kind], x + w / 2, 470, 23, Ui.DIM, 1, 1);
        float bw = (w - 84) / 2;
        if (ui.button("Keep for later", x + 30, 516, bw, 68, false)) { g.won = null; go(Game.ROAD); stage = -1; return; }
        if (ui.button("Use it now", x + 54 + bw, 516, bw, 68, true)) { wear(p); g.won = null; go(Game.ROAD); stage = -1; }
    }

    private int valid(int id) { return id; }
    private int other() { return set.away == set.home ? (set.home == 3 ? 4 : 3) : set.away; }

    private String cupLine(Cup c, String none) { return c == null ? none : c.won() ? "You won it" : c.over() ? "Finished" : c.stageName(); }

    // ------------------------------------------------------------ quick match

    /** A page with a picture let into it: the ground you are about to play on. */
    private void window() {
        float t = 91, b = 420;
        ui.rect(-20, b, ui.w + 40, 740 - b, 0, Ui.PAPER, 1);
        ui.rect(-20, b, ui.w + 40, 4, 0, Ui.TEXT, 1);
    }

    private void quick() {
        title("Quick match");
        float cx = ui.w / 2, cw = Math.min(420, (R() - L() - 120) / 2);
        teamCard(set.home, cx - 50 - cw, 108, cw, 300, "You", 0);
        teamCard(set.away, cx + 50, 108, cw, 300, "Opponent", 1);
        ui.text("v", cx, 250, 54, Ui.CARD, 1, 1);
        float y = 432, sw = (R() - L() - 60) / 2, lx = L(), rx = L() + sw + 60;
        int d;
        if ((d = ui.stepper("Level", Skill.NAMES[set.level], lx, y, sw, 130)) != 0) { set.level = (set.level + d + 5) % 5; tap(); }
        if ((d = ui.stepper("Length", Settings.LENGTHS[set.length] + " min", rx, y, sw, 130)) != 0) { set.length = (set.length + d + 5) % 5; tap(); }
        y += 72;
        if ((d = ui.stepper("Ground", Stadium.NAMES[set.ground], lx, y, sw, 130)) != 0) { set.ground = (set.ground + d + 6) % 6; tap(); g.backdrop(); }
        if ((d = ui.stepper("Pace", Settings.TEMPOS[set.tempo], rx, y, sw, 130)) != 0) { set.tempo = (set.tempo + d + 3) % 3; tap(); }
        ui.enabled = set.home != set.away;
        if (ui.button("Kick off", cx - 170, 604, 340, 86, true)) { tap(); g.saveAll(); g.start(Game.FRIENDLY, set.home, set.away, true, set.ground); }
        ui.enabled = true;
    }

    private void teamCard(int id, float x, float y, float w, float h, String who, int slot) {
        Club c = g.book.get(id);
        ui.panel(x, y, w, h);
        ui.text(who, x + w / 2, y + 30, 22, Ui.DIM, 1, 1);
        kitIcon(c, x + w / 2, y + 118, 130);
        ui.fit(c.name, x + w / 2, y + 212, 34, w - 30, Ui.TEXT, 1, 1);
        ui.text("Strength " + c.rating() + "   " + Formation.ALL[c.formation].name, x + w / 2, y + 250, 22, Ui.DIM, 1, 1);
        ui.text("Change", x + w / 2, y + 280, 20, Ui.GREEN, 1, 1);
        if (ui.hit(x, y, w, h)) { picking = slot; pickNations = id >= Book.NATION; go(Game.PICK); }
    }

    /** The club's shirt as a solid thing. s is about its width. */
    void kitIcon(Club c, float x, float y, float s) { g.itemIcon(null, c, x, y, s * 0.5f); }

    // ------------------------------------------------------------ team picker

    private void pick() {
        title(picking == 0 || picking > 1 ? "Choose your team" : "Choose an opponent");
        boolean both = picking <= 1;
        if (both) {
            if (ui.button("Clubs", R() - 370, 26, 175, 56, !pickNations)) { pickNations = false; scroll = 0; tap(); }
            if (ui.button("Countries", R() - 180, 26, 180, 56, pickNations)) { pickNations = true; scroll = 0; tap(); }
        }
        boolean nat = both ? pickNations : picking == 4;
        int n = nat ? 32 : 31, cols = Math.max(4, (int) ((R() - L()) / 230));
        float gap = 14, cw = (R() - L() - gap * (cols - 1)) / cols, ch = 186, top = 104;
        int rows = (n + cols - 1) / cols;
        scroll = U.clamp(scroll, Math.min(0, 720 - top - 20 - rows * (ch + gap)), 0);
        ui.clip(top - 6, 720);
        for (int i = 0; i < n; i++) {
            int id = nat ? Book.NATION + i : i == 0 ? Book.OWN : i - 1;
            float x = L() + (i % cols) * (cw + gap), y = top + (i / cols) * (ch + gap) + scroll;
            if (y > 720 || y + ch < top - 40) continue;
            float vis = U.clamp((y - top + 60) / 40, 0, 1);
            Club c = g.book.get(id);
            ui.alpha = vis;
            boolean hd = ui.held(x, y, cw, ch);
            ui.rect(x, y, cw, ch, 2, hd ? Ui.TINT : Ui.CARD, 1); ui.frame(x, y, cw, ch, 2, 2, Ui.TEXT, 0.8f);
            kitIcon(c, x + cw / 2, y + 66, 84);
            ui.fit(c.name, x + cw / 2, y + 127, 29, cw - 20, Ui.TEXT, 1, 1);
            ui.text(id == Book.OWN ? "Your club, " + c.rating() : nat ? "Strength " + c.rating() : "Div " + (id / 10 + 1) + "   " + c.rating(), x + cw / 2, y + 163, 19, Ui.DIM, 1, 1);
            ui.alpha = 1;
            if (ui.hit(x, y, cw, ch)) { picked(id); break; }
        }
        ui.unclip();
    }

    private void picked(int id) {
        tap();
        int seed = (int) (System.nanoTime() & 0xFFFFFF);
        switch (picking) {
            case 0: set.home = id; g.go(Game.QUICK); break;
            case 1: set.away = id; g.go(Game.QUICK); break;
            case 2: g.league = League.start(id, division, seed); g.go(Game.LEAGUE); break;
            case 3: g.cup = Cup.start(false, id, seed); g.go(Game.CUP); break;
            default: g.nations = Cup.start(true, id, seed); g.go(Game.NATIONS);
        }
        g.saveAll();
    }

    // ------------------------------------------------------------ league

    private void league() {
        title("League");
        League l = g.league;
        if (l == null) {
            float w = 700, x = ui.w / 2 - w / 2;
            ui.panel(x, 130, w, 430);
            ui.text("A new season", ui.w / 2, 185, 38, Ui.TEXT, 1, 1);
            ui.para("Ten clubs, eighteen matches, home and away. The top two go up, the bottom two go down. There is no deadline: your next match waits until you want it.", x + 50, 240, 25, w - 100, 36, Ui.DIM, 1);
            int d = ui.stepper("My club starts in", DIV[division], x + 50, 384, w - 100, 230);
            if (d != 0) { division = (division + d + 3) % 3; tap(); }
            if (ui.button("Choose a club", ui.w / 2 - 170, 462, 340, 74, true)) { picking = 2; go(Game.PICK); }
            return;
        }
        float lx = L(), tw = Math.min(760, (R() - L()) * 0.60f);
        ui.panel(lx, 100, tw, 590);
        ui.text(DIV[l.userDiv()] + ", season " + l.season, lx + 26, 132, 26, Ui.TEXT, 1, 0);
        table(l.table(), l.user, lx, 160, tw, 48, l.userDiv() > 0 ? 2 : 0, l.userDiv() < 2 ? 2 : 0);
        float rx = lx + tw + 24, rw = R() - rx;
        ui.panel(rx, 100, rw, 590);
        if (!l.finished()) {
            int[] f = l.next();
            boolean home = f[0] == l.user;
            nextMatch("Match " + (l.round + 1) + " of " + League.ROUNDS, f, l.user, rx, 100, rw, home ? "At home" : "Away");
            if (ui.button("Play", rx + 24, 470, rw - 48, 84, true)) { tap(); int them = home ? f[1] : f[0]; g.start(Game.FOR_LEAGUE, l.user, them, home, ground(f[0])); return; }
            if (l.round > 0) last(l, rx, rw);
        } else {
            int p = l.position(), d = l.userDiv();
            ui.text("Season finished", rx + rw / 2, 160, 32, Ui.TEXT, 1, 1);
            ui.text(ordinal(p), rx + rw / 2, 250, 84, Ui.GREEN, 1, 1);
            ui.fit(p == 1 ? "Champions of " + DIV[d] : p <= 2 && d > 0 ? "Going up to " + DIV[d - 1] : p >= 9 && d < 2 ? "Next season in " + DIV[d + 1] : "Staying in " + DIV[d], rx + rw / 2, 325, 25, rw - 40, Ui.DIM, 1, 1);
            if (ui.button("Next season", rx + 24, 470, rw - 48, 84, true)) { tap(); l.nextSeason(g.book); g.saveAll(); }
        }
        startOver(rx, rw, 2);
    }

    private void last(League l, float rx, float rw) {
        for (int i = l.results.size() - 1; i >= 0; i--) {
            int[] m = l.results.get(i);
            if (m[1] == l.user || m[2] == l.user) { ui.fit("Last time: " + g.book.get(m[1]).code + " " + m[3] + " - " + m[4] + " " + g.book.get(m[2]).code, rx + rw / 2, 440, 22, rw - 40, Ui.DIM, 1, 1); return; }
        }
    }

    private void startOver(float rx, float rw, int kind) {
        if (ui.button(confirm ? "Tap again to start over" : "Start over", rx + 24, 606, rw - 48, 60, false)) {
            tap();
            if (!confirm) { confirm = true; return; }
            confirm = false;
            if (kind == 2) g.league = null; else if (kind == 3) g.cup = null; else g.nations = null;
            g.saveAll();
        }
    }

    /** Each club has a settled home ground. */
    static int ground(int id) { return id == Book.OWN ? 0 : id >= Book.NATION ? 5 : id < 10 ? new int[]{5, 5, 3, 0, 1, 4, 2, 1, 4, 5}[id] : new int[]{1, 0, 2, 3, 4, 0}[id % 6]; }

    private void nextMatch(String head, int[] f, int user, float x, float y, float w, String where) {
        Club a = g.book.get(f[0]), b = g.book.get(f[1]);
        ui.fit(head, x + w / 2, y + 36, 27, w - 30, Ui.TEXT, 1, 1);
        float q = w / 4;
        kitIcon(a, x + q, y + 130, Math.min(110, q)); kitIcon(b, x + w - q, y + 130, Math.min(110, q));
        ui.text("v", x + w / 2, y + 130, 30, Ui.DIM, 1, 1);
        ui.fit(a.name, x + q, y + 212, 25, w / 2 - 20, f[0] == user ? Ui.GREEN : Ui.TEXT, 1, 1); ui.fit(b.name, x + w - q, y + 212, 25, w / 2 - 20, f[1] == user ? Ui.GREEN : Ui.TEXT, 1, 1);
        ui.text("" + a.rating(), x + q, y + 244, 21, Ui.DIM, 1, 1); ui.text("" + b.rating(), x + w - q, y + 244, 21, Ui.DIM, 1, 1);
        ui.fit(where, x + w / 2, y + 290, 22, w - 30, Ui.DIM, 1, 1);
    }

    private void table(List<Row> t, int user, float x, float y, float w, float rh, int up, int down) {
        float[] cx = {w * 0.60f, w * 0.68f, w * 0.75f, w * 0.82f, w * 0.89f, w * 0.96f};
        String[] hd = {"P", "W", "D", "L", "GD", "Pts"};
        for (int i = 0; i < 6; i++) ui.text(hd[i], x + cx[i], y + 12, 18, Ui.DIM, 1, 1);
        y += 28;
        for (int i = 0; i < t.size(); i++) {
            Row r = t.get(i);
            Club c = g.book.get(r.id);
            float ry = y + i * rh, m = ry + rh / 2;
            if (r.id == user) ui.rect(x + 10, ry + 2, w - 20, rh - 4, 0, Ui.GREEN, 0.22f);
            ui.text("" + (i + 1), x + 36, m, 21, i < up ? Ui.GREEN : i >= t.size() - down ? Ui.RED : Ui.DIM, 1, 1);
            ui.rect(x + 60, m - 11, 9, 22, 4, c.shirt, 1); ui.rect(x + 70, m - 11, 5, 22, 2, c.shirt2, 1);
            ui.fit(c.name, x + 88, m, 23, w * 0.57f - 96, Ui.TEXT, 1, 0);
            int gd = r.gf - r.ga;
            String[] v = {"" + r.played, "" + r.won, "" + r.drawn, "" + r.lost, (gd > 0 ? "+" : "") + gd, "" + r.points()};
            for (int k = 0; k < 6; k++) ui.text(v[k], x + cx[k], m, 21, k == 5 ? Ui.TEXT : Ui.DIM, 1, 1);
        }
    }

    static String ordinal(int n) { int t = n % 100; return n + (t >= 11 && t <= 13 ? "th" : n % 10 == 1 ? "st" : n % 10 == 2 ? "nd" : n % 10 == 3 ? "rd" : "th"); }

    // ------------------------------------------------------------ cups

    private void cup(Cup c, boolean nat) {
        title(nat ? "Nations cup" : "Club cup");
        if (c == null) {
            float w = 700, x = ui.w / 2 - w / 2;
            ui.panel(x, 150, w, 370);
            ui.text(nat ? "Thirty-two countries" : "Sixteen clubs", ui.w / 2, 205, 38, Ui.TEXT, 1, 1);
            ui.para(nat ? "Three group matches, then knockout rounds for the top two of each group. Level knockout matches go to a golden goal, then penalties." : "Win four matches to lift the cup. Level matches go to a golden goal, then penalties.", x + 50, 262, 25, w - 100, 36, Ui.DIM, 1);
            if (ui.button(nat ? "Choose a country" : "Choose a club", ui.w / 2 - 180, 416, 360, 74, true)) { picking = nat ? 4 : 3; go(Game.PICK); }
            return;
        }
        float lx = L(), tw = Math.min(780, (R() - L()) * 0.61f);
        ui.panel(lx, 100, tw, 590);
        if (c.groupRound < 3 || nat && c.ko == 0 && tab == 1) {
            int gr = c.group(c.user);
            ui.text("Group " + (char) ('A' + gr), lx + 26, 134, 27, Ui.TEXT, 1, 0);
            table(c.table(gr), c.user, lx, 160, tw, 56, 2, 0);
            ui.text("Results", lx + 26, 436, 24, Ui.TEXT, 1, 0);
            int n = 0;
            for (int[] m : c.results) if (m[0] < 3 && c.group(m[1]) == gr) { resultLine(m, c.user, lx + 26 + (n % 2) * (tw / 2 - 10), 474 + (n / 2) * 44, tw / 2 - 40); n++; }
            if (n == 0) ui.text("Nothing played yet", lx + 26, 476, 22, Ui.DIM, 1, 0);
        } else bracket(c, lx, tw);
        float rx = lx + tw + 24, rw = R() - rx;
        ui.panel(rx, 100, rw, 590);
        int[] f = c.next();
        if (f != null) {
            boolean home = f[0] == c.user;
            nextMatch(c.stageName(), f, c.user, rx, 100, rw, c.inGroups() ? "Top two go through" : "Winner goes through");
            if (ui.button("Play", rx + 24, 470, rw - 48, 84, true)) { tap(); g.start(nat ? Game.FOR_NATIONS : Game.FOR_CUP, c.user, home ? f[1] : f[0], home, c.ko == 3 ? 5 : nat ? (c.group(c.user) + c.groupRound + c.ko) % 6 : ground(f[0])); return; }
        } else {
            ui.icon("trophy", rx + rw / 2, 230, 150, c.won() ? Ui.OCHRE : Ui.TINT, 1);
            ui.fit(c.won() ? "You won the cup" : "Out this time", rx + rw / 2, 350, 34, rw - 30, Ui.TEXT, 1, 1);
            if (!c.won()) ui.fit("Thanks for playing. There is always another one.", rx + rw / 2, 394, 21, rw - 30, Ui.DIM, 1, 1);
        }
        startOver(rx, rw, nat ? 4 : 3);
    }

    private void resultLine(int[] m, int user, float x, float y, float w) {
        Club a = g.book.get(m[1]), b = g.book.get(m[2]);
        ui.fit(a.name, x + w / 2 - 40, y, 20, w / 2 - 44, m[1] == user ? Ui.GREEN : Ui.TEXT, 1, 2);
        ui.text(m[3] + " - " + m[4], x + w / 2, y, 21, Ui.TEXT, 1, 1);
        ui.fit(b.name, x + w / 2 + 40, y, 20, w / 2 - 44, m[2] == user ? Ui.GREEN : Ui.TEXT, 1, 0);
    }

    private void bracket(Cup c, float x, float w) {
        float cw = (w - 40) / 4;
        for (int r = 0; r < 4; r++) {
            float cx = x + 20 + r * cw;
            ui.fit(Cup.ROUNDS[r], cx + cw / 2 - 4, 128, 20, cw - 12, r == c.ko ? Ui.GREEN : Ui.DIM, 1, 1);
            int n = 8 >> r;
            float slot = 536f / n;
            int k = 0;
            for (int[] m : c.results) if (m[0] == 10 + r) { tie(m[1], m[2], m, c.user, cx, 148 + slot * k + slot / 2, cw - 10); k++; }
            if (r == c.ko) for (int[] f : c.fixtures()) { tie(f[0], f[1], null, c.user, cx, 148 + slot * k + slot / 2, cw - 10); k++; }
            for (; k < n; k++) ui.rect(cx, 148 + slot * k + slot / 2 - 28, cw - 10, 56, 0, Ui.TINT, 0.45f);
        }
    }

    private void tie(int a, int b, int[] m, int user, float x, float y, float w) {
        boolean mine = a == user || b == user;
        ui.rect(x, y - 28, w, 56, 0, mine ? 0xC3D3A6 : Ui.TINT, mine ? 0.85f : 0.75f);
        for (int i = 0; i < 2; i++) {
            Club c = g.book.get(i == 0 ? a : b);
            float ly = y - 13 + i * 26;
            boolean lost = m != null && !(m[3 + i] > m[4 - i] || m[3] == m[4] && m[5] == i + 1);
            ui.rect(x + 9, ly - 8, 6, 16, 3, c.shirt, 1);
            ui.fit(c.name, x + 22, ly, 18, w - 66, Ui.TEXT, lost ? 0.5f : 1, 0);
            if (m != null) ui.text(m[3 + i] + (m[3] == m[4] && m[5] == i + 1 ? "p" : ""), x + w - 12, ly, 18, Ui.TEXT, lost ? 0.5f : 1, 2);
        }
    }

    // ------------------------------------------------------------ club, kit and players

    private void club() {
        title(edit.name);
        if (ui.button("Name and kit", R() - 280, 24, 280, 60, false)) go(Game.KIT);
        squad(L(), 100, R() - L(), 590);
    }

    /** Formation on a small pitch, bench beside it. Tap two players to swap them. */
    private void squad(float x, float y, float w, float h) {
        Club c = edit;
        float pw = w * 0.62f;
        ui.panel(x, y, w, h);
        ui.rect(x + 16, y + 16, pw - 16, h - 32, 1, 0x7FA653, 1);
        ui.frame(x + 28, y + 28, pw - 40, h - 56, 8, 2, 0xFFFFFF, 0.5f);
        ui.rect(x + 16 + (pw - 16) / 2, y + 28, 2, h - 56, 0, 0xFFFFFF, 0.5f); ui.ring(x + 17 + (pw - 16) / 2, y + h / 2, 62, 2, 0xFFFFFF, 0.5f);
        Formation f = Formation.ALL[c.formation];
        for (int i = 0; i < 11; i++) {
            float px = i == 0 ? x + 74 : x + 150 + f.x[i] * (pw - 230), py = y + h / 2 + f.z[i] * (h / 2 - 82) - 8;
            chip(c, i, px, py);
        }
        float bx = x + pw + 22, bw = w - pw - 40, by = y + 22;
        int d;
        if ((d = ui.stepper("Shape", f.name, bx, by, bw, 92)) != 0) {
            c.formation = (c.formation + d + Formation.ALL.length) % Formation.ALL.length; tap();
        }
        if ((d = ui.stepper("Style", TACTICS[c.tactic], bx, by + 66, bw, 92)) != 0) { c.tactic = (c.tactic + d + 3) % 3; tap(); }
        ui.text("Bench", bx, by + 152, 23, Ui.DIM, 1, 0);
        for (int i = 11; i < 16; i++) {
            PlayerInfo p = c.squad.get(i);
            float ry = by + 172 + (i - 11) * 52;
            boolean sel = selected == i;
            ui.rect(bx, ry, bw, 46, 0, sel ? Ui.GREEN : Ui.TINT, sel ? 0.95f : 0.7f);
            int fg = sel ? Ui.CARD : Ui.TEXT;
            ui.text(PlayerInfo.ROLES[p.role], bx + 14, ry + 23, 18, sel ? Ui.CARD : Ui.DIM, 1, 0);
            ui.fit(p.name, bx + 66, ry + 23, 22, bw - 130, fg, 1, 0);
            ui.text("" + p.overall(), bx + bw - 14, ry + 23, 21, fg, 1, 2);
            if (ui.hit(bx, ry, bw, 46)) choose(i);
        }
        if (selected >= 0) {
            PlayerInfo p = c.squad.get(selected);
            if (ui.button("Edit " + p.name, bx, y + h - 84, bw, 64, true)) { editing = selected; field = -1; go(Game.PLAYER); }
        } else ui.para("Tap two players to swap them. Tap one to edit everything about them.", bx, y + h - 76, 20, bw, 27, Ui.DIM, 1);
    }

    private void choose(int i) {
        tap();
        if (selected == i) selected = -1;
        else if (selected < 0) selected = i;
        else {
            PlayerInfo a = edit.squad.get(selected), b = edit.squad.get(i);
            edit.squad.set(selected, b); edit.squad.set(i, a);
            selected = -1;
        }
    }

    private void chip(Club c, int i, float x, float y) {
        PlayerInfo p = c.squad.get(i);
        boolean sel = selected == i;
        if (sel) ui.circle(x, y, 40, Ui.GREEN, 0.95f);
        ui.circle(x, y, 31, i == 0 ? 0xB6E04A : c.shirt, 1); ui.ring(x, y, 31, 3, c.shirt2, 1);
        ui.text("" + p.number, x, y, 26, U.luma(i == 0 ? 0xB6E04A : c.shirt) > 0.58f ? Ui.TEXT : 0xFFFFFF, 1, 1);
        float tw = Math.min(130, ui.font.width(p.name, 18) + 16);
        ui.rect(x - tw / 2, y + 34, tw, 24, 0, Ui.CARD, 0.95f);
        ui.fit(p.name, x, y + 46, 18, tw - 10, Ui.TEXT, 1, 1);
        ui.circle(x + 30, y - 24, 15, Ui.CARD, 1);
        ui.text("" + p.overall(), x + 30, y - 24, 16, p.role == Formation.ALL[c.formation].role[i] ? Ui.GREEN : Ui.OCHRE, 1, 1);
        if (ui.hit(x - 40, y - 40, 80, 100)) choose(i);
    }

    private void kit() {
        title("Name and kit");
        Club c = edit;
        float x = L(), w = R() - L();
        ui.panel(x, 100, 330, 590);
        g.itemIcon(Gear.ALL[Gear.BALL][0], c, x + 165, 318, 184);
        ui.fit(c.name, x + 165, 540, 32, 300, Ui.TEXT, 1, 1); ui.text(c.code, x + 165, 578, 24, Ui.DIM, 1, 1);
        if (ui.button("Rename", x + 40, 610, 118, 56, false)) { tap(); field = 0; g.os.askText("Club name", c.name, 18); }
        if (ui.button("Code", x + 172, 610, 118, 56, false)) { tap(); field = 1; g.os.askText("Three letters for the scoreboard", c.code, 3); }
        float rx = x + 354, rw = w - 354;
        ui.panel(rx, 100, rw, 590);
        String[] parts = {"Shirt", "Trim", "Shorts", "Socks"};
        float cw = (rw - 120 - 48) / 20f, cs = Math.min(cw - 5, 44);
        for (int p = 0; p < 4; p++) {
            float y = 128 + p * 112;
            ui.text(parts[p], rx + 24, y + 36, 25, Ui.TEXT, 1, 0);
            for (int k = 0; k < KIT.length; k++) {
                float half = (rw - 144) / 10f, kx = rx + 124 + (k % 10) * half, ky = y + (k / 10) * 50;
                int cur = p == 0 ? c.shirt : p == 1 ? c.shirt2 : p == 2 ? c.shorts : c.socks;
                if (cur == KIT[k]) ui.rect(kx - 6, ky - 6, half + 4, 54, 1, Ui.TEXT, 1);
                ui.rect(kx, ky, half - 8, 42, 1, KIT[k], 1); ui.frame(kx, ky, half - 8, 42, 1, 2, cur == KIT[k] ? Ui.CARD : Ui.TEXT, cur == KIT[k] ? 1 : 0.7f);
                if (ui.hit(kx, ky, half - 6, 44)) { tap(); if (p == 0) c.shirt = KIT[k]; else if (p == 1) c.shirt2 = KIT[k]; else if (p == 2) c.shorts = KIT[k]; else c.socks = KIT[k]; }
            }
        }
        int d = ui.stepper("Pattern", PATTERNS[c.pattern], rx + 24, 600, rw - 48, 130);
        if (d != 0) { do c.pattern = (c.pattern + d + Club.PATTERNS) % Club.PATTERNS; while (c.pattern > 5 && !g.road.owns(Gear.ALL[Gear.SHIRT][c.pattern - 5])); tap(); }
    }

    private static final String[] HAIR = {"Short", "Side part", "Curls", "Afro", "Tied back", "Quiff", "Long", "Shaved"}, HAIRC = {"Black brown", "Brown", "Black", "Chestnut", "Blond", "Red", "Grey"},
        BOOTS = {"Black", "White", "Orange", "Teal", "Yellow", "Purple"};

    private void player() {
        PlayerInfo p = edit.squad.get(U.clampi(editing, 0, 15));
        title(p.name);
        float x = L(), w = (R() - L() - 24) / 2;
        ui.panel(x, 100, w, 590);
        ui.panel(x + w + 24, 100, w, 590);
        float ix = x + 26, iw = w - 52, y = 122;
        if (ui.button("Change name", ix, y, iw, 62, false)) { tap(); field = 2; g.os.askText("Player name", p.name, 16); }
        y += 80;
        int d;
        if ((d = ui.stepper("Number", "" + p.number, ix, y, iw, 150)) != 0) { p.number = (p.number - 1 + d + 99) % 99 + 1; tap(); }
        y += 72;
        if ((d = ui.stepper("Position", new String[]{"Goalkeeper", "Defender", "Midfielder", "Forward"}[p.role], ix, y, iw, 150)) != 0) { p.role = (p.role + d + 4) % 4; tap(); }
        y += 72;
        if ((d = ui.stepper("Hair", HAIR[p.hair % 8], ix, y, iw, 150)) != 0) { p.hair = (p.hair + d + 8) % 8; tap(); }
        y += 72;
        if ((d = ui.stepper("Hair colour", HAIRC[p.hairColor % 7], ix, y, iw, 150)) != 0) { p.hairColor = (p.hairColor + d + 7) % 7; tap(); }
        y += 72;
        if ((d = ui.stepper("Skin", "Tone " + (p.skin % 6 + 1), ix, y, iw, 150)) != 0) { p.skin = (p.skin + d + 6) % 6; tap(); }
        y += 72;
        if ((d = ui.stepper("Boots", BOOTS[p.boots % 6], ix, y, iw, 150)) != 0) { p.boots = (p.boots + d + 6) % 6; tap(); }
        ix = x + w + 50; y = 130;
        ui.text("Abilities", ix, y + 14, 30, Ui.TEXT, 1, 0);
        ui.text("" + p.overall(), ix + iw, y + 14, 38, Ui.GREEN, 1, 2);
        y += 62;
        String[] n = {"Pace", "Shooting", "Passing", p.role == 0 ? "Goalkeeping" : "Tackling"};
        int[] v = {p.pace, p.shooting, p.passing, p.tackling};
        for (int i = 0; i < 4; i++) {
            ui.text(n[i], ix, y + 14, 24, Ui.TEXT, 1, 0);
            ui.text("" + v[i], ix + iw, y + 14, 24, Ui.TEXT, 1, 2);
            float by = y + 48, bx = ix + 62, bw = iw - 124;
            ui.rect(bx, by - 7, bw, 14, 0, Ui.TINT, 0.9f); ui.rect(bx, by - 7, Math.max(14, bw * v[i] / 99f), 14, 0, Ui.GREEN, 1);
            if (ui.round("minus", ix + 24, by, 24, Ui.TINT, 1, Ui.TEXT)) { v[i] = Math.max(20, v[i] - 3); tap(); }
            if (ui.round("plus", ix + iw - 24, by, 24, Ui.TINT, 1, Ui.TEXT)) { v[i] = Math.min(99, v[i] + 3); tap(); }
            y += 100;
        }
        p.pace = v[0]; p.shooting = v[1]; p.passing = v[2]; p.tackling = v[3];
        ui.para("Set everyone as you like. Boots and gloves won on the Road add a little on top.", ix, 622, 21, iw, 28, Ui.DIM, 1);
    }

    void text(String s) {
        if (s == null) return;
        StringBuilder b = new StringBuilder();
        for (char ch : s.trim().toCharArray()) if (ch >= 32 && ui.font.has(ch)) b.append(ch);
        s = b.toString();
        if (s.length() == 0) return;
        if (field == 0) edit.name = s;
        else if (field == 1) edit.code = s.toUpperCase(java.util.Locale.ROOT);
        else if (field == 2 && editing >= 0) edit.squad.get(editing).name = s;
        g.saveAll();
    }

    // ------------------------------------------------------------ settings

    private void settings(float x, float y, boolean inMatch) {
        if (!inMatch) title("Settings");
        float w = (R() - L() - 24) / 2;
        ui.panel(x, y - 6, w, 534); ui.panel(x + w + 24, y - 6, w, 534);
        float ix = x + 26, iw = w - 52, yy = y + 8, st = 64;
        int d;
        String[] vol = {"Off", "Quiet", "Medium", "Full", "Loud"};
        if ((d = ui.stepper("Level", Skill.NAMES[set.level], ix, yy, iw, 170)) != 0) { set.level = (set.level + d + 5) % 5; tap(); }
        if ((d = ui.stepper("Match length", Settings.LENGTHS[set.length] + " min", ix, yy + st, iw, 170)) != 0) { set.length = (set.length + d + 5) % 5; tap(); }
        if ((d = ui.stepper("Pace of play", Settings.TEMPOS[set.tempo], ix, yy + st * 2, iw, 170)) != 0) { set.tempo = (set.tempo + d + 3) % 3; tap(); }
        if ((d = ui.stepper("Camera", Settings.CAMERAS[set.camera], ix, yy + st * 3, iw, 170)) != 0) { set.camera = (set.camera + d + 3) % 3; tap(); }
        if ((d = ui.stepper("Buttons", Settings.SIZES[set.buttonSize], ix, yy + st * 4, iw, 170)) != 0) { set.buttonSize = (set.buttonSize + d + 3) % 3; tap(); }
        if ((d = ui.stepper("Effects", vol[set.effects], ix, yy + st * 5, iw, 170)) != 0) { set.effects = (set.effects + d + 5) % 5; tap(); }
        if ((d = ui.stepper("Surroundings", vol[set.crowd], ix, yy + st * 6, iw, 170)) != 0) { set.crowd = (set.crowd + d + 5) % 5; tap(); }
        if ((d = ui.stepper("Music", vol[set.music], ix, yy + st * 7, iw, 170)) != 0) { set.music = (set.music + d + 5) % 5; tap(); }
        ix = x + w + 50;
        if (ui.toggle("Switch to the nearest defender for me", set.autoSwitch, ix, yy, iw)) { set.autoSwitch ^= true; tap(); }
        if (ui.toggle("Sprint by pushing the stick to its edge", set.edgeSprint, ix, yy + st, iw)) { set.edgeSprint ^= true; tap(); }
        if (ui.toggle("Fouls, cards and penalties", set.fouls, ix, yy + st * 2, iw)) { set.fouls ^= true; tap(); }
        if (ui.toggle("Goal replays", set.replays, ix, yy + st * 3, iw)) { set.replays ^= true; tap(); }
        if (ui.toggle("Small map", set.radar, ix, yy + st * 4, iw)) { set.radar ^= true; tap(); }
        if (ui.toggle("Player name above the marker", set.names, ix, yy + st * 5, iw)) { set.names ^= true; tap(); }
        if (ui.toggle("Vibration", set.haptics, ix, yy + st * 6, iw)) { set.haptics ^= true; tap(); }
        if (ui.toggle("Left-handed", set.leftHanded, ix, yy + st * 7, iw)) { set.leftHanded ^= true; tap(); }
        if (!inMatch) {
            if (ui.button("About", R() - 150, 18, 150, 52, false)) go(Game.ABOUT);
        }
    }

    private void about() {
        title("About");
        float w = Math.min(900, R() - L()), x = ui.w / 2 - w / 2;
        ui.panel(x, 120, w, 480);
        ui.para("This is a small football game made for one person. It has no adverts, no shop, no coins, no daily rewards, no streaks and no connection to the internet. Gear comes only from winning matches on the Road, and you can always see what is next. Stop mid-season and it all waits for you.", x + 50, 180, 25, w - 100, 40, Ui.TEXT, 1);
        ui.para("All clubs and players are invented, including the players in the national teams. The lettering is League Gothic and Barlow, used under the SIL Open Font License. The ball, whistle and crowd sounds are shaped from public domain recordings by way of Leon Lin's earshot (MIT licence). Everything else was made for this game.", x + 50, 400, 23, w - 100, 34, Ui.DIM, 1);
    }

    // ------------------------------------------------------------ over the match

    private void shade() { ui.rect(-20, -20, ui.w + 40, 760, 0, 0x16202C, 0.55f); }

    void pause() {
        shade();
        if (g.pausedTeam) {
            sheet();
            title("Team");
            Team t = g.session.m.teams[0];
            edit = t.club;
            fromMatch = true;
            if (editing >= 0) editing = -1;
            squad(L(), 100, R() - L(), 590);
            t.refresh();
            g.world.relook(g.session.m);
            if (g.screen != Game.PLAY) return;
            fromMatch = false;
            return;
        }
        if (tab == 9) { sheet(); if (heading("Settings")) { tab = 0; g.sound(Sfx.BACK, 0.4f, 1); g.saveAll(); } settings(L(), 104, true); return; }
        boolean counts = g.purpose == Game.FOR_LEAGUE || g.purpose == Game.FOR_CUP || g.purpose == Game.FOR_NATIONS, drill = g.purpose == Game.DRILL;
        float w = 440, x = ui.w / 2 - w / 2, y = drill ? 200 : 104;
        ui.panel(x, y - 60, w, drill ? 380 : counts ? 572 : 540);
        ui.text("Paused", ui.w / 2, y - 14, 42, Ui.TEXT, 1, 1);
        y += 32;
        if (ui.button("Carry on", x + 40, y, w - 80, 78, true)) { tap(); g.paused = false; confirm = false; g.session.pad.clear(); }
        y += 98;
        if (!drill) {
            if (ui.button("Team", x + 40, y, w - 80, 70, false)) { tap(); selected = -1; g.pausedTeam = true; }
            y += 88;
        }
        if (ui.button("Settings", x + 40, y, w - 80, 70, false)) { tap(); tab = 9; }
        y += 88;
        if (!drill) {
            if (ui.toggle("Coach's tips", set.coach, x + 46, y - 10, w - 88)) { set.coach ^= true; tap(); }
            y += 54;
        }
        if (ui.button(confirm ? "Tap again to leave" : "Leave", x + 40, y, w - 80, drill ? 70 : 66, false)) {
            tap();
            if (confirm || g.purpose == Game.PRACTICE || drill) { confirm = false; g.leave(); return; }
            confirm = true;
        }
        if (counts) ui.text("You can replay this match later", ui.w / 2, y + 88, 20, Ui.DIM, 1, 1);
    }

    private void stats(Match m, float x, float y, float w, int rows, float step) {
        Team a = m.teams[0], b = m.teams[1];
        float pos = 100 * a.possession / Math.max(0.01f, a.possession + b.possession);
        int pa = Math.round(pos);
        String[] n = {"Shots", "On target", "Possession", "Passes completed", "Tackles", "Corners", "Fouls"};
        String[] l = {"" + a.shots, "" + a.onTarget, pa + "%", rate(a), "" + a.tackles, "" + a.corners, "" + a.fouls}, r = {"" + b.shots, "" + b.onTarget, 100 - pa + "%", rate(b), "" + b.tackles, "" + b.corners, "" + b.fouls};
        for (int i = 0; i < rows; i++) {
            float ly = y + i * step;
            ui.text(l[i], x + 60, ly, 24, Ui.TEXT, 1, 1); ui.text(n[i], x + w / 2, ly, 22, Ui.DIM, 1, 1); ui.text(r[i], x + w - 60, ly, 24, Ui.TEXT, 1, 1);
        }
    }

    private static String rate(Team t) { return t.passes == 0 ? "0%" : Math.min(100, Math.round(100f * t.passesDone / t.passes)) + "%"; }

    private void headline(Match m, String t, float x, float y, float w) {
        Team a = m.teams[0], b = m.teams[1];
        ui.text(t, x + w / 2, y + 38, 28, Ui.GREEN, 1, 1);
        kitIcon(a.club, x + 90, y + 110, 84); kitIcon(b.club, x + w - 90, y + 110, 84);
        boolean so = m.cfg.shootoutOnly;
        ui.text(so ? m.penScore(0) + " - " + m.penScore(1) : a.score + " - " + b.score, x + w / 2, y + 104, 68, Ui.TEXT, 1, 1);
        if (!so && m.pens[0].size() > 0) ui.text(m.penScore(0) + " - " + m.penScore(1) + " on penalties", x + w / 2, y + 150, 21, Ui.DIM, 1, 1);
        ui.fit(a.club.name, x + 90, y + 172, 21, 170, Ui.TEXT, 1, 1); ui.fit(b.club.name, x + w - 90, y + 172, 21, 170, Ui.TEXT, 1, 1);
    }

    private void scorers(Match m, float x, float y, float w, int max) {
        int[] n = new int[2];
        for (Match.Goal q : m.goals) {
            int s = q.side;
            if (n[s] >= max) continue;
            // The minute, who, and why it went in.
            String t = q.minute + "' " + q.name, r = Watch.say(q.why, s == 0);
            float at = s == 0 ? x + 24 : x + w - 24, room = w / 2 - 34, tw = Math.min(ui.font.width(t, 19), room * 0.5f), rw = Math.min(ui.font.width(r, 19), room - tw - 8);
            ui.fit(t, s == 0 ? at : at - rw - 8, y + n[s] * 26, 19, room * 0.5f, Ui.DIM, 1, s == 0 ? 0 : 2);
            ui.fit(r, s == 0 ? at + tw + 8 : at, y + n[s] * 26, 19, room - tw - 8, s == 0 ? Ui.GREEN : Ui.RED, 1, s == 0 ? 0 : 2);
            n[s]++;
        }
    }

    void interval() {
        shade();
        Match m = g.session.m;
        float w = 640, x = ui.w / 2 - w / 2;
        ui.panel(x, 34, w, 652);
        headline(m, m.period == 0 ? "Half-time" : m.period == 1 ? "Full time. Golden goal next" : "Still level. Penalties next", x, 34, w);
        scorers(m, x, 242, w, 3);
        boolean talk = g.coach.hasTalk(m);
        stats(m, x, talk ? 332 : 336, w, talk ? 5 : 7, talk ? 34 : 38);
        if (talk) g.coach.talk(x + 24, 496, w - 48, 96, false);
        if (ui.button("Carry on", ui.w / 2 - 160, 602, 320, 68, true)) { tap(); g.ctl.reset(); g.session.pad.clear(); m.resume(); }
    }

    void result() {
        shade();
        Match m = g.session.m;
        float w = 640, x = ui.w / 2 - w / 2;
        ui.panel(x, 34, w, 652);
        int win = m.winner();
        headline(m, win == 0 ? "You won" : win == 1 ? g.purpose == Game.FOR_ROAD ? "Not this time" : "Full time" : "A draw", x, 34, w);
        if (!m.cfg.shootoutOnly) { scorers(m, x, 242, w, 4); }
        if (!m.cfg.shootoutOnly) {
            boolean talk = g.coach.hasTalk(m);
            stats(m, x, 356, w, talk ? 5 : 7, talk ? 33 : 38);
            if (talk) { int l = g.coach.talk(x + 24, 512, w - 48, 94, true); if (l >= 0) { tap(); g.finish(l); return; } }
        }
        boolean again = g.purpose == Game.FRIENDLY || g.purpose == Game.SHOOTOUT || g.purpose == Game.FOR_ROAD && win != 0;
        if (again && ui.button("Play again", x + 40, 618, 260, 56, false)) { tap(); int p = g.purpose; if (p == Game.FOR_ROAD) { g.start(p, Book.OWN, g.opponent, true, g.session.ground); return; } g.start(p, set.home, p == Game.SHOOTOUT ? other() : set.away, true, set.ground); return; }
        if (ui.button("Done", again ? x + w - 300 : ui.w / 2 - 130, 618, 260, 56, true)) { tap(); g.finish(-1); }
    }
}
