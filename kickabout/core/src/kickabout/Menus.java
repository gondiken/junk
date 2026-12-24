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
        ui.rect(0, 0, ui.w, 720, 0, 0x0C2030, g.screen == Game.HOME ? 0.10f : g.posing() ? 0.14f : 0.52f);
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
            default: home();
        }
    }

    void back() {
        if (g.screen == Game.PLAY) {
            Match m = g.session.m;
            if (g.pausedTeam) { g.pausedTeam = false; return; }
            if (m.phase == Match.FULLTIME) { if (m.phaseT > 0.9f) g.finish(); return; }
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

    private void title(String t) {
        if (ui.round("back", L() + 28, 54, 28, Ui.PANEL, 0.8f, Ui.CREAM)) back();
        ui.text(t, L() + 78, 54, 40, Ui.CREAM, 1, 0);
    }

    // ------------------------------------------------------------ home

    private void home() {
        float x = L() + 10;
        float bw = 400, bh = 92, gap = 14, y = 196, full = bw * 2 + gap;
        if (roadCard(x, y, full, 106)) { stage = -1; go(Game.ROAD); }
        y += 106 + gap;
        String lg = g.league == null ? "Start a season" : g.league.finished() ? "Season finished" : DIV[g.league.userDiv()] + ", match " + (g.league.round + 1) + " of 18";
        if (card("ball", "Quick match", "Any two teams", x, y, bw, bh, false)) go(Game.QUICK);
        if (card("table", "League", lg, x + bw + gap, y, bw, bh, false)) go(Game.LEAGUE);
        y += bh + gap;
        if (card("trophy", "Cup", cupLine(g.cup, "16 clubs, four rounds"), x, y, bw, bh, false)) go(Game.CUP);
        if (card("globe", "Nations cup", cupLine(g.nations, "32 countries"), x + bw + gap, y, bw, bh, false)) go(Game.NATIONS);
        y += bh + gap;
        if (card("cone", "Practice", "Empty pitch, no clock", x, y, bw, bh, false)) { tap(); g.start(Game.PRACTICE, Book.OWN, 20, true, 0); return; }
        if (card("glove", "Penalties", "A quick shootout", x + bw + gap, y, bw, bh, false)) { tap(); g.start(Game.SHOOTOUT, valid(set.home), other(), true, set.ground); return; }
        float sw = 196, sy = 638;
        if (ui.button("Settings", "gear", R() - sw, sy, sw, 62, 0x2B4E69, Ui.CREAM)) go(Game.SETTINGS);
        if (ui.button("My club", "shirt", R() - sw * 2 - 12, sy, sw, 62, 0x2B4E69, Ui.CREAM)) go(Game.CLUB);
        if (ui.button("Gear", "boot", R() - sw * 3 - 24, sy, sw, 62, 0x2B4E69, Ui.CREAM)) go(Game.GEAR);
    }

    /** Right-hand end of what covers the left of a screen with a figure on it. */
    float edge() { return g.screen == Game.HOME ? L() + 824 : L() + (g.screen == Game.GEAR ? Math.min(860, (R() - L()) * 0.66f) : Math.min(620, (R() - L()) * 0.56f)); }

    private boolean roadCard(float x, float y, float w, float h) {
        Road r = g.road;
        boolean hd = ui.held(x, y, w, h);
        ui.glow(x - 2, y + 4, w + 4, h + 4, 28, 10, 0x061018, 0.25f);
        ui.rect(x, y, w, h, 26, hd ? 0xE8DFCB : Ui.CREAM, 0.98f);
        ui.circle(x + 60, y + h / 2, 38, Ui.CORAL, 1); ui.icon("road", x + 60, y + h / 2, 48, Ui.CREAM, 1);
        ui.text("The Road", x + 118, y + 34, 37, Ui.INK, 1, 0);
        ui.fit(r.finished() ? "All 40 matches won" : "Match " + (r.done + 1) + " of 40 at " + Stadium.NAMES[Road.stage(r.done)], x + 118, y + 66, 22, w - 420, 0x4A6072, 1, 0);
        ui.rect(x + 118, y + 82, w - 420, 9, 4.5f, 0xD8CDB6, 1);
        if (r.done > 0) ui.rect(x + 118, y + 82, Math.max(9, (w - 420) * r.done / Road.MATCHES), 9, 4.5f, Ui.CORAL, 1);
        if (!r.finished()) {
            Gear p = Gear.prize(r.done);
            ui.text("To win", x + w - 122, y + 34, 20, 0x4A6072, 1, 0);
            ui.fit(p.name, x + w - 122, y + 62, 23, 112, Ui.INK, 1, 0);
            ui.circle(x + w - 180, y + h / 2, 43, 0x2B4E69, 1);
            gear(p, x + w - 180, y + h / 2, 29);
        }
        return ui.hit(x, y, w, h);
    }

    // ------------------------------------------------------------ the Road and what it gives

    /** Open tab on the gear screen; the figure beside it changes to suit. */
    int gearTab;
    private int stage = -1, pickedMatch;

    /** A small picture of a piece of gear. r is about half its height. */
    private void gear(Gear p, float x, float y, float r) {
        switch (p.kind) {
            case Gear.BALL: g.ballIcon(p, x, y, r); break;
            case Gear.BOOTS: ui.icon("boot", x, y + r * 0.06f, r * 2.3f, p.b, 1); ui.icon("boot", x, y - r * 0.06f, r * 2.1f, p.index == 0 ? Ui.SOFT : p.a, 1); break;
            case Gear.GLOVES: ui.icon("glove", x, y, r * 2.1f, p.a, 1); break;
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
            default: ui.icon("party", x, y, r * 2.1f, new int[]{Ui.CREAM, Ui.SKY, Ui.MINT, Ui.GOLD, Ui.SOFT, Ui.CORAL}[p.index], 1);
        }
    }

    private static final int[] BAND = {0xF0637A, 0xF79A4A, 0xF6DC4A, 0x6FD08A, 0x55B4EE, 0x9A7BEA};

    private void road() {
        title("The Road");
        Road r = g.road;
        if (stage < 0) { pickedMatch = Math.min(r.done, Road.MATCHES - 1); stage = Road.stage(pickedMatch); }
        ui.text(r.done + " of 40 won", R(), 54, 28, Ui.MINT, 1, 2);
        float x = L(), w = (R() - L() - 24) * 0.62f, y = 100, h = 590;
        ui.panel(x, y, w, h);
        if (stage > 0 && ui.round("back", x + 46, y + 46, 26, 0x2B4E69, 1, Ui.CREAM)) { stage--; tap(); }
        if (stage < 5 && ui.round("fwd", x + w - 46, y + 46, 26, 0x2B4E69, 1, Ui.CREAM)) { stage++; tap(); }
        ui.text(Stadium.NAMES[stage], x + w / 2, y + 36, 34, Ui.CREAM, 1, 1); ui.text(Stadium.MOODS[stage], x + w / 2, y + 68, 21, Ui.SOFT, 1, 1);
        int a = Road.STAGE[stage], n = Road.STAGE[stage + 1] - a;
        for (int i = 0; i < n; i++) {
            float px = nodeX(i, n, x, w), py = nodeY(i, n, y);
            if (i + 1 < n) {
                float qx = nodeX(i + 1, n, x, w), qy = nodeY(i + 1, n, y);
                for (int k = 1; k < 9; k++) ui.circle(U.lerp(px, qx, k / 9f), U.lerp(py, qy, k / 9f), 4.5f, a + i < r.done ? Ui.MINT : 0x4A6A82, 0.9f);
            }
        }
        for (int i = 0; i < n; i++) {
            int m = a + i;
            float px = nodeX(i, n, x, w), py = nodeY(i, n, y);
            boolean won = m < r.done, next = m == r.done;
            if (m == pickedMatch) ui.ring(px, py, 51 + (next ? 2 * U.sin(g.time * 3) : 0), 5, Ui.CREAM, 1);
            ui.circle(px, py + 4, 43, Ui.INK, 0.5f);
            ui.circle(px, py, 43, won ? 0x2F7C67 : next ? Ui.CORAL : 0x2B4E69, 1);
            gear(Gear.prize(m), px, py, 25);
            if (won) { ui.circle(px + 34, py - 32, 16, Ui.MINT, 1); ui.icon("check", px + 34, py - 32, 22, Ui.INK, 1); }
            else { ui.circle(px + 34, py - 32, 16, Ui.INK, 1); ui.text("" + (m + 1), px + 34, py - 32, 18, Ui.CREAM, 1, 1); }
            ui.fit(Gear.prize(m).name, px, i % 2 == 0 ? py + 64 : py - 66, 20, 150, won ? Ui.MINT : Ui.CREAM, 1, 1);
            if (ui.hit(px - 56, py - 56, 112, 132)) { pickedMatch = m; tap(); }
        }
        int m = pickedMatch;
        Club us = g.book.own, them = g.book.get(Road.opponent(m));
        Gear p = Gear.prize(m);
        float rx = x + w + 24, rw = R() - rx, cx = rx + rw / 2;
        ui.panel(rx, y, rw, h);
        ui.text("Match " + (m + 1), cx, y + 36, 30, Ui.CREAM, 1, 1);
        kitIcon(us, cx - rw * 0.27f, y + 114, 88); kitIcon(them, cx + rw * 0.27f, y + 114, 88);
        ui.text("v", cx, y + 112, 30, Ui.CREAM, 1, 1);
        ui.fit(us.name, cx - rw * 0.25f, y + 180, 23, rw * 0.44f, Ui.MINT, 1, 1); ui.fit(them.name, cx + rw * 0.25f, y + 180, 23, rw * 0.44f, Ui.CREAM, 1, 1);
        ui.text("Strength " + us.rating(), cx - rw * 0.25f, y + 208, 18, Ui.SOFT, 1, 1); ui.text("Strength " + them.rating(), cx + rw * 0.25f, y + 208, 18, Ui.SOFT, 1, 1);
        float gr = Road.grade(m, set.level), bx = rx + 30, bw = rw - 60;
        ui.text("How tough", bx, y + 252, 21, Ui.SOFT, 1, 0); ui.text(Skill.NAMES[Math.round(gr)], bx + bw, y + 252, 21, Ui.CREAM, 1, 2);
        ui.rect(bx, y + 270, bw, 12, 6, 0x0E2435, 0.8f); ui.rect(bx, y + 270, Math.max(12, bw * (0.06f + 0.94f * gr / 4)), 12, 6, U.mix(Ui.MINT, Ui.CORAL, gr / 4), 1);
        ui.rect(bx, y + 304, bw, 124, 22, 0x0E2435, 0.7f);
        gear(p, bx + 62, y + 366, 38);
        ui.text(m < r.done ? "Won" : "To win", bx + 122, y + 334, 19, m < r.done ? Ui.MINT : Ui.SOFT, 1, 0);
        ui.fit(p.name, bx + 122, y + 364, 28, bw - 136, Ui.CREAM, 1, 0);
        ui.fit(p.effect().length() > 0 ? p.effect() : Gear.ONE[p.kind], bx + 122, y + 396, 19, bw - 136, Ui.SOFT, 1, 0);
        ui.enabled = m <= r.done;
        if (ui.button(m <= r.done ? m < r.done ? "Play again" : "Play" : "Not yet", m <= r.done ? "ball" : "lock", bx, y + 446, bw, 84, Ui.CREAM, Ui.INK)) { tap(); g.saveAll(); g.roadMatch = m; g.start(Game.FOR_ROAD, Book.OWN, Road.opponent(m), true, Road.stage(m)); }
        ui.enabled = true;
        ui.fit(m > r.done ? "Win match " + (r.done + 1) + " first" : m == r.done ? "If you lose, just try again" : "You have this one already", cx, y + 560, 20, rw - 40, Ui.SOFT, 1, 1);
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

    private void gearScreen() {
        title("Gear");
        float x = L(), w = Math.min(860, (R() - L()) * 0.66f), tw = (w - 5 * 8) / 6;
        for (int i = 0; i < Gear.KINDS; i++) {
            boolean on = i == gearTab;
            float tx = x + i * (tw + 8);
            ui.rect(tx, 98, tw, 58, 20, on ? Ui.CREAM : Ui.PANEL, on ? 1 : 0.86f);
            ui.fit(Gear.KIND[i], tx + tw / 2, 127, 22, tw - 14, on ? Ui.INK : Ui.CREAM, 1, 1);
            if (ui.hit(tx, 98, tw, 58)) { gearTab = i; g.preview = null; g.dress(); g.poseT = 0; tap(); }
        }
        Gear[] all = Gear.ALL[gearTab];
        int cols = 4;
        float gap = 12, cw = (w - gap * (cols - 1)) / cols, ch = 162;
        for (int i = 0; i < all.length; i++) {
            Gear p = all[i];
            float px = x + (i % cols) * (cw + gap), py = 172 + (i / cols) * (ch + gap);
            boolean own = g.road.owns(p), on = own && chosen(p), trying = g.preview == p;
            ui.rect(px, py, cw, ch, 22, ui.held(px, py, cw, ch) ? 0x2B4E69 : Ui.PANEL, 0.90f);
            if (on || trying) ui.frame(px, py, cw, ch, 22, 4, on ? Ui.MINT : Ui.GOLD, 1);
            gear(p, px + cw / 2, py + 56, 36);
            ui.fit(p.name, px + cw / 2, py + 116, 22, cw - 20, own ? Ui.CREAM : Ui.SOFT, 1, 1);
            String sub = !own ? "Road, match " + (p.match() + 1) : on ? "In use" : p.brief().length() > 0 ? p.brief() : "Tap to use";
            ui.fit(sub, px + cw / 2, py + 141, 17, cw - 16, on ? Ui.MINT : Ui.SOFT, 1, 1);
            if (!own) { ui.circle(px + cw - 24, py + 24, 16, Ui.INK, 0.8f); ui.icon("lock", px + cw - 24, py + 23, 22, Ui.SOFT, 1); }
            if (ui.hit(px, py, cw, ch)) {
                tap(); g.poseT = 0;
                if (own) wear(p); else { g.preview = trying ? null : p; g.dress(); }
            }
        }
        Gear v = g.preview != null ? g.preview : g.wearing(gearTab);
        float fx = x + w + (R() - x - w) / 2;
        if (g.preview != null || v.effect().length() > 0) {
            float bw = Math.min(330, R() - x - w - 24);
            ui.rect(fx - bw / 2, 606, bw, 84, 26, Ui.PANEL, 0.9f);
            ui.fit(g.preview != null ? "Trying " + v.name : v.name, fx, 634, 24, bw - 24, Ui.CREAM, 1, 1); ui.fit(g.preview != null ? "Win it in match " + (v.match() + 1) + " of the Road" : v.effect(), fx, 664, 18, bw - 24, g.preview != null ? Ui.GOLD : Ui.SOFT, 1, 1);
        }
    }

    private void prize() {
        Gear p = g.won;
        if (p == null) { g.go(Game.ROAD); return; }
        float x = L(), w = Math.min(620, (R() - L()) * 0.56f), k = U.smooth(0, 0.5f, g.poseT);
        ui.panel(x, 110, w, 500);
        ui.text("Match " + (p.match() + 1) + " won", x + w / 2, 158, 28, Ui.MINT, 1, 1);
        ui.circle(x + w / 2, 290, 92 * k, 0x2B4E69, 1); ui.ring(x + w / 2, 290, 92 * k, 5, Ui.GOLD, 0.9f);
        gear(p, x + w / 2, 290, 58 * k);
        ui.fit(p.name, x + w / 2, 424, 50, w - 60, Ui.CREAM, 1, 1);
        ui.fit(p.effect().length() > 0 ? p.effect() : Gear.ONE[p.kind], x + w / 2, 470, 25, w - 60, Ui.SOFT, 1, 1);
        float bw = (w - 84) / 2;
        if (ui.button("Keep for later", x + 30, 516, bw, 68, false)) { g.won = null; go(Game.ROAD); stage = -1; return; }
        if (ui.button("Use it now", "check", x + 54 + bw, 516, bw, 68, Ui.CREAM, Ui.INK)) { wear(p); g.won = null; go(Game.ROAD); stage = -1; }
    }

    private int valid(int id) { return id; }
    private int other() { return set.away == set.home ? (set.home == 3 ? 4 : 3) : set.away; }

    private String cupLine(Cup c, String none) { return c == null ? none : c.won() ? "You won it" : c.over() ? "Finished" : c.stageName(); }

    private boolean card(String icon, String t, String sub, float x, float y, float w, float h, boolean hot) {
        boolean hd = ui.held(x, y, w, h);
        int bg = hot ? Ui.CREAM : Ui.PANEL, fg = hot ? Ui.INK : Ui.CREAM;
        ui.glow(x - 2, y + 4, w + 4, h + 4, 28, 10, 0x061018, 0.25f);
        ui.rect(x, y, w, h, 26, hd ? U.mix(bg, 0x808080, 0.15f) : bg, hot ? 0.97f : 0.84f);
        ui.circle(x + 58, y + h / 2, 34, hot ? Ui.CORAL : 0x2B4E69, 1);
        ui.icon(icon, x + 58, y + h / 2, 42, Ui.CREAM, 1);
        ui.text(t, x + 112, y + h / 2 - 15, 33, fg, 1, 0);
        ui.fit(sub, x + 112, y + h / 2 + 21, 22, w - 130, hot ? 0x4A6072 : Ui.SOFT, 1, 0);
        return ui.hit(x, y, w, h);
    }

    // ------------------------------------------------------------ quick match

    private void quick() {
        title("Quick match");
        float cx = ui.w / 2, cw = Math.min(420, (R() - L() - 120) / 2);
        teamCard(set.home, cx - 50 - cw, 108, cw, 300, "You", 0);
        teamCard(set.away, cx + 50, 108, cw, 300, "Opponent", 1);
        ui.text("v", cx, 250, 44, Ui.CREAM, 0.9f, 1);
        float y = 432, sw = (R() - L() - 60) / 2, lx = L(), rx = L() + sw + 60;
        int d;
        if ((d = ui.stepper("Level", Skill.NAMES[set.level], lx, y, sw, 130)) != 0) { set.level = (set.level + d + 5) % 5; tap(); }
        if ((d = ui.stepper("Length", Settings.LENGTHS[set.length] + " min", rx, y, sw, 130)) != 0) { set.length = (set.length + d + 5) % 5; tap(); }
        y += 72;
        if ((d = ui.stepper("Ground", Stadium.NAMES[set.ground], lx, y, sw, 130)) != 0) { set.ground = (set.ground + d + 6) % 6; tap(); g.backdrop(); }
        if ((d = ui.stepper("Pace", Settings.TEMPOS[set.tempo], rx, y, sw, 130)) != 0) { set.tempo = (set.tempo + d + 3) % 3; tap(); }
        ui.enabled = set.home != set.away;
        if (ui.button("Kick off", "ball", cx - 170, 604, 340, 86, Ui.CREAM, Ui.INK)) { tap(); g.saveAll(); g.start(Game.FRIENDLY, set.home, set.away, true, set.ground); }
        ui.enabled = true;
    }

    private void teamCard(int id, float x, float y, float w, float h, String who, int slot) {
        Club c = g.book.get(id);
        ui.panel(x, y, w, h);
        ui.text(who, x + w / 2, y + 30, 22, Ui.SOFT, 1, 1);
        kitIcon(c, x + w / 2, y + 118, 130);
        ui.fit(c.name, x + w / 2, y + 212, 34, w - 30, Ui.CREAM, 1, 1);
        ui.text("Strength " + c.rating() + "   " + Formation.ALL[c.formation].name, x + w / 2, y + 250, 22, Ui.SOFT, 1, 1);
        ui.text("Change", x + w / 2, y + 280, 20, Ui.MINT, 1, 1);
        if (ui.hit(x, y, w, h)) { picking = slot; pickNations = id >= Book.NATION; go(Game.PICK); }
    }

    void kitIcon(Club c, float x, float y, float s) {
        ui.icon("shirt", x, y + 3, s * 1.08f, Ui.INK, 0.45f);
        ui.icon("shirt", x, y, s, c.shirt, 1);
        float bw = s * 0.42f, bh = s * 0.52f, bx = x - bw / 2, by = y - s * 0.17f;
        switch (c.pattern) {
            case 1: for (int i = 0; i < 2; i++) ui.rect(bx + bw * (0.18f + i * 0.46f), by, bw * 0.18f, bh, 0, c.shirt2, 1); break;
            case 2: for (int i = 0; i < 3; i++) ui.rect(bx, by + bh * (0.08f + i * 0.32f), bw, bh * 0.15f, 0, c.shirt2, 1); break;
            case 3: ui.rect(x, by - s * 0.05f, bw / 2, bh + s * 0.05f, 2, c.shirt2, 1); break;
            case 4: for (int i = 0; i < 9; i++) ui.rect(bx + bw * i / 9f, by + bh * i / 11f, bw / 9f + 1, bh * 0.22f, 0, c.shirt2, 1); break;
            case 6: for (int i = 0; i < 8; i++) { float q = Math.abs(i - 3.5f) / 3.5f; ui.rect(bx + bw * i / 8f, by + bh * (0.46f - 0.30f * q), bw / 8f + 1, bh * 0.17f, 0, c.shirt2, 1); } break;
            case 7: for (int i = 0; i < 4; i++) for (int j = 0; j < 5; j++) if ((i + j) % 2 == 0) ui.rect(bx + bw * i / 4f, by + bh * j / 5f, bw / 4f, bh / 5f, 0, c.shirt2, 1); break;
            case 8: for (int i = 0; i < 5; i++) ui.rect(bx + bw * (0.08f + i * 0.2f), by, bw * 0.045f, bh, 0, c.shirt2, 1); break;
            case 9: for (int i = 0; i < 10; i++) ui.rect(bx, by + bh * i / 10f, bw, bh / 10f + 0.5f, 0, U.mix(c.shirt, c.shirt2, i / 9f), 1); break;
            case 10: for (int i = 0; i < 8; i++) for (int j = 0; j < 3; j++) { float q = (j * 0.4f + i * 0.05f); if (q < 0.92f) ui.rect(bx + bw * i / 8f, by + bh * q, bw / 8f + 1, bh * Math.min(0.2f, 1 - q), 0, c.shirt2, 1); } break;
            case 11: ui.rect(x, by - s * 0.03f, bw / 2, bh / 2 + s * 0.03f, 0, c.shirt2, 1); ui.rect(bx, by + bh / 2, bw / 2, bh / 2, 0, c.shirt2, 1); break;
            case 5: ui.rect(x - s * 0.385f, y - s * 0.17f, s * 0.11f, s * 0.14f, 3, c.shirt2, 1); ui.rect(x + s * 0.275f, y - s * 0.17f, s * 0.11f, s * 0.14f, 3, c.shirt2, 1); break;
            default: ui.rect(x - s * 0.12f, y - s * 0.27f, s * 0.24f, s * 0.035f, 2, c.shirt2, 0.9f);
        }
    }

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
            ui.rect(x, y, cw, ch, 22, hd ? 0x2B4E69 : Ui.PANEL, 0.88f);
            kitIcon(c, x + cw / 2, y + 66, 84);
            ui.fit(c.name, x + cw / 2, y + 130, 25, cw - 20, Ui.CREAM, 1, 1);
            ui.text(id == Book.OWN ? "Your club, " + c.rating() : nat ? "Strength " + c.rating() : "Div " + (id / 10 + 1) + "   " + c.rating(), x + cw / 2, y + 160, 19, Ui.SOFT, 1, 1);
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
            ui.text("A new season", ui.w / 2, 185, 38, Ui.CREAM, 1, 1);
            ui.para("Ten clubs, eighteen matches, home and away. The top two go up, the bottom two go down. There is no deadline: your next match waits until you want it.", x + 50, 240, 25, w - 100, 36, Ui.SOFT, 1);
            int d = ui.stepper("My club starts in", DIV[division], x + 50, 384, w - 100, 230);
            if (d != 0) { division = (division + d + 3) % 3; tap(); }
            if (ui.button("Choose a club", ui.w / 2 - 170, 462, 340, 74, true)) { picking = 2; go(Game.PICK); }
            return;
        }
        float lx = L(), tw = Math.min(760, (R() - L()) * 0.60f);
        ui.panel(lx, 100, tw, 590);
        ui.text(DIV[l.userDiv()] + ", season " + l.season, lx + 26, 132, 26, Ui.CREAM, 1, 0);
        table(l.table(), l.user, lx, 160, tw, 48, l.userDiv() > 0 ? 2 : 0, l.userDiv() < 2 ? 2 : 0);
        float rx = lx + tw + 24, rw = R() - rx;
        ui.panel(rx, 100, rw, 590);
        if (!l.finished()) {
            int[] f = l.next();
            boolean home = f[0] == l.user;
            nextMatch("Match " + (l.round + 1) + " of " + League.ROUNDS, f, l.user, rx, 100, rw, home ? "At home" : "Away");
            if (ui.button("Play", "ball", rx + 24, 470, rw - 48, 84, Ui.CREAM, Ui.INK)) { tap(); int them = home ? f[1] : f[0]; g.start(Game.FOR_LEAGUE, l.user, them, home, ground(f[0])); return; }
            if (l.round > 0) last(l, rx, rw);
        } else {
            int p = l.position(), d = l.userDiv();
            ui.text("Season finished", rx + rw / 2, 160, 32, Ui.CREAM, 1, 1);
            ui.text(ordinal(p), rx + rw / 2, 250, 84, Ui.MINT, 1, 1);
            ui.fit(p == 1 ? "Champions of " + DIV[d] : p <= 2 && d > 0 ? "Going up to " + DIV[d - 1] : p >= 9 && d < 2 ? "Next season in " + DIV[d + 1] : "Staying in " + DIV[d], rx + rw / 2, 325, 25, rw - 40, Ui.SOFT, 1, 1);
            if (ui.button("Next season", rx + 24, 470, rw - 48, 84, true)) { tap(); l.nextSeason(g.book); g.saveAll(); }
        }
        startOver(rx, rw, 2);
    }

    private void last(League l, float rx, float rw) {
        for (int i = l.results.size() - 1; i >= 0; i--) {
            int[] m = l.results.get(i);
            if (m[1] == l.user || m[2] == l.user) { ui.fit("Last time: " + g.book.get(m[1]).code + " " + m[3] + " - " + m[4] + " " + g.book.get(m[2]).code, rx + rw / 2, 440, 22, rw - 40, Ui.SOFT, 1, 1); return; }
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
        ui.fit(head, x + w / 2, y + 36, 27, w - 30, Ui.CREAM, 1, 1);
        float q = w / 4;
        kitIcon(a, x + q, y + 130, Math.min(110, q)); kitIcon(b, x + w - q, y + 130, Math.min(110, q));
        ui.text("v", x + w / 2, y + 130, 30, Ui.SOFT, 1, 1);
        ui.fit(a.name, x + q, y + 212, 25, w / 2 - 20, f[0] == user ? Ui.MINT : Ui.CREAM, 1, 1); ui.fit(b.name, x + w - q, y + 212, 25, w / 2 - 20, f[1] == user ? Ui.MINT : Ui.CREAM, 1, 1);
        ui.text("" + a.rating(), x + q, y + 244, 21, Ui.SOFT, 1, 1); ui.text("" + b.rating(), x + w - q, y + 244, 21, Ui.SOFT, 1, 1);
        ui.fit(where, x + w / 2, y + 290, 22, w - 30, Ui.SOFT, 1, 1);
    }

    private void table(List<Row> t, int user, float x, float y, float w, float rh, int up, int down) {
        float[] cx = {w * 0.60f, w * 0.68f, w * 0.75f, w * 0.82f, w * 0.89f, w * 0.96f};
        String[] hd = {"P", "W", "D", "L", "GD", "Pts"};
        for (int i = 0; i < 6; i++) ui.text(hd[i], x + cx[i], y + 12, 18, Ui.SOFT, 1, 1);
        y += 28;
        for (int i = 0; i < t.size(); i++) {
            Row r = t.get(i);
            Club c = g.book.get(r.id);
            float ry = y + i * rh, m = ry + rh / 2;
            if (r.id == user) ui.rect(x + 10, ry + 2, w - 20, rh - 4, 14, Ui.MINT, 0.22f);
            ui.text("" + (i + 1), x + 36, m, 21, i < up ? Ui.MINT : i >= t.size() - down ? Ui.CORAL : Ui.SOFT, 1, 1);
            ui.rect(x + 60, m - 11, 9, 22, 4, c.shirt, 1); ui.rect(x + 70, m - 11, 5, 22, 2, c.shirt2, 1);
            ui.fit(c.name, x + 88, m, 23, w * 0.57f - 96, Ui.CREAM, 1, 0);
            int gd = r.gf - r.ga;
            String[] v = {"" + r.played, "" + r.won, "" + r.drawn, "" + r.lost, (gd > 0 ? "+" : "") + gd, "" + r.points()};
            for (int k = 0; k < 6; k++) ui.text(v[k], x + cx[k], m, 21, k == 5 ? Ui.CREAM : Ui.SOFT, 1, 1);
        }
    }

    static String ordinal(int n) { int t = n % 100; return n + (t >= 11 && t <= 13 ? "th" : n % 10 == 1 ? "st" : n % 10 == 2 ? "nd" : n % 10 == 3 ? "rd" : "th"); }

    // ------------------------------------------------------------ cups

    private void cup(Cup c, boolean nat) {
        title(nat ? "Nations cup" : "Cup");
        if (c == null) {
            float w = 700, x = ui.w / 2 - w / 2;
            ui.panel(x, 150, w, 370);
            ui.text(nat ? "Thirty-two countries" : "Sixteen clubs", ui.w / 2, 205, 38, Ui.CREAM, 1, 1);
            ui.para(nat ? "Three group matches, then knockout rounds for the top two of each group. Level knockout matches go to a golden goal, then penalties." : "Win four matches to lift the cup. Level matches go to a golden goal, then penalties.", x + 50, 262, 25, w - 100, 36, Ui.SOFT, 1);
            if (ui.button(nat ? "Choose a country" : "Choose a club", ui.w / 2 - 180, 416, 360, 74, true)) { picking = nat ? 4 : 3; go(Game.PICK); }
            return;
        }
        float lx = L(), tw = Math.min(780, (R() - L()) * 0.61f);
        ui.panel(lx, 100, tw, 590);
        if (c.groupRound < 3 || nat && c.ko == 0 && tab == 1) {
            int gr = c.group(c.user);
            ui.text("Group " + (char) ('A' + gr), lx + 26, 134, 27, Ui.CREAM, 1, 0);
            table(c.table(gr), c.user, lx, 160, tw, 56, 2, 0);
            ui.text("Results", lx + 26, 436, 24, Ui.CREAM, 1, 0);
            int n = 0;
            for (int[] m : c.results) if (m[0] < 3 && c.group(m[1]) == gr) { resultLine(m, c.user, lx + 26 + (n % 2) * (tw / 2 - 10), 474 + (n / 2) * 44, tw / 2 - 40); n++; }
            if (n == 0) ui.text("Nothing played yet", lx + 26, 476, 22, Ui.SOFT, 1, 0);
        } else bracket(c, lx, tw);
        float rx = lx + tw + 24, rw = R() - rx;
        ui.panel(rx, 100, rw, 590);
        int[] f = c.next();
        if (f != null) {
            boolean home = f[0] == c.user;
            nextMatch(c.stageName(), f, c.user, rx, 100, rw, c.inGroups() ? "Top two go through" : "Winner goes through");
            if (ui.button("Play", "ball", rx + 24, 470, rw - 48, 84, Ui.CREAM, Ui.INK)) { tap(); g.start(nat ? Game.FOR_NATIONS : Game.FOR_CUP, c.user, home ? f[1] : f[0], home, c.ko == 3 ? 5 : nat ? (c.group(c.user) + c.groupRound + c.ko) % 6 : ground(f[0])); return; }
        } else {
            ui.icon("trophy", rx + rw / 2, 230, 150, c.won() ? Ui.GOLD : 0x4A6A82, 1);
            ui.fit(c.won() ? "You won the cup" : "Out this time", rx + rw / 2, 350, 34, rw - 30, Ui.CREAM, 1, 1);
            if (!c.won()) ui.fit("Thanks for playing. There is always another one.", rx + rw / 2, 394, 21, rw - 30, Ui.SOFT, 1, 1);
        }
        startOver(rx, rw, nat ? 4 : 3);
    }

    private void resultLine(int[] m, int user, float x, float y, float w) {
        Club a = g.book.get(m[1]), b = g.book.get(m[2]);
        ui.fit(a.name, x + w / 2 - 40, y, 20, w / 2 - 44, m[1] == user ? Ui.MINT : Ui.CREAM, 1, 2);
        ui.text(m[3] + " - " + m[4], x + w / 2, y, 21, Ui.CREAM, 1, 1);
        ui.fit(b.name, x + w / 2 + 40, y, 20, w / 2 - 44, m[2] == user ? Ui.MINT : Ui.CREAM, 1, 0);
    }

    private void bracket(Cup c, float x, float w) {
        float cw = (w - 40) / 4;
        for (int r = 0; r < 4; r++) {
            float cx = x + 20 + r * cw;
            ui.fit(Cup.ROUNDS[r], cx + cw / 2 - 4, 128, 20, cw - 12, r == c.ko ? Ui.MINT : Ui.SOFT, 1, 1);
            int n = 8 >> r;
            float slot = 536f / n;
            int k = 0;
            for (int[] m : c.results) if (m[0] == 10 + r) { tie(m[1], m[2], m, c.user, cx, 148 + slot * k + slot / 2, cw - 10); k++; }
            if (r == c.ko) for (int[] f : c.fixtures()) { tie(f[0], f[1], null, c.user, cx, 148 + slot * k + slot / 2, cw - 10); k++; }
            for (; k < n; k++) ui.rect(cx, 148 + slot * k + slot / 2 - 28, cw - 10, 56, 12, 0x0E2435, 0.45f);
        }
    }

    private void tie(int a, int b, int[] m, int user, float x, float y, float w) {
        boolean mine = a == user || b == user;
        ui.rect(x, y - 28, w, 56, 12, mine ? 0x2F6E62 : 0x0E2435, mine ? 0.85f : 0.75f);
        for (int i = 0; i < 2; i++) {
            Club c = g.book.get(i == 0 ? a : b);
            float ly = y - 13 + i * 26;
            boolean lost = m != null && !(m[3 + i] > m[4 - i] || m[3] == m[4] && m[5] == i + 1);
            ui.rect(x + 9, ly - 8, 6, 16, 3, c.shirt, 1);
            ui.fit(c.name, x + 22, ly, 18, w - 66, Ui.CREAM, lost ? 0.5f : 1, 0);
            if (m != null) ui.text(m[3 + i] + (m[3] == m[4] && m[5] == i + 1 ? "p" : ""), x + w - 12, ly, 18, Ui.CREAM, lost ? 0.5f : 1, 2);
        }
    }

    // ------------------------------------------------------------ club, kit and players

    private void club() {
        title(edit.name);
        if (ui.button("Name and kit", "shirt", R() - 280, 24, 280, 60, 0x2B4E69, Ui.CREAM)) go(Game.KIT);
        squad(L(), 100, R() - L(), 590);
    }

    /** Formation on a small pitch, bench beside it. Tap two players to swap them. */
    private void squad(float x, float y, float w, float h) {
        Club c = edit;
        float pw = w * 0.62f;
        ui.panel(x, y, w, h);
        ui.rect(x + 16, y + 16, pw - 16, h - 32, 18, 0x4F9A4A, 0.9f);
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
        ui.text("Bench", bx, by + 152, 23, Ui.SOFT, 1, 0);
        for (int i = 11; i < 16; i++) {
            PlayerInfo p = c.squad.get(i);
            float ry = by + 172 + (i - 11) * 52;
            boolean sel = selected == i;
            ui.rect(bx, ry, bw, 46, 14, sel ? Ui.MINT : 0x0E2435, sel ? 0.95f : 0.7f);
            int fg = sel ? Ui.INK : Ui.CREAM;
            ui.text(PlayerInfo.ROLES[p.role], bx + 14, ry + 23, 18, sel ? Ui.INK : Ui.SOFT, 1, 0);
            ui.fit(p.name, bx + 66, ry + 23, 22, bw - 130, fg, 1, 0);
            ui.text("" + p.overall(), bx + bw - 14, ry + 23, 21, fg, 1, 2);
            if (ui.hit(bx, ry, bw, 46)) choose(i);
        }
        if (selected >= 0) {
            PlayerInfo p = c.squad.get(selected);
            if (ui.button("Edit " + p.name, bx, y + h - 84, bw, 64, true)) { editing = selected; field = -1; go(Game.PLAYER); }
        } else ui.para("Tap two players to swap them. Tap one to edit everything about them.", bx, y + h - 76, 20, bw, 27, Ui.SOFT, 1);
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
        if (sel) ui.circle(x, y, 40, Ui.MINT, 0.95f);
        ui.circle(x, y, 31, i == 0 ? 0xB6E04A : c.shirt, 1); ui.ring(x, y, 31, 3, c.shirt2, 1);
        ui.text("" + p.number, x, y, 26, U.luma(i == 0 ? 0xB6E04A : c.shirt) > 0.58f ? Ui.INK : 0xFFFFFF, 1, 1);
        float tw = Math.min(130, ui.font.width(p.name, 18) + 16);
        ui.rect(x - tw / 2, y + 34, tw, 24, 12, Ui.INK, 0.72f);
        ui.fit(p.name, x, y + 46, 18, tw - 10, Ui.CREAM, 1, 1);
        ui.circle(x + 30, y - 24, 15, Ui.PANEL, 1);
        ui.text("" + p.overall(), x + 30, y - 24, 16, p.role == Formation.ALL[c.formation].role[i] ? Ui.MINT : Ui.GOLD, 1, 1);
        if (ui.hit(x - 40, y - 40, 80, 100)) choose(i);
    }

    private void kit() {
        title("Name and kit");
        Club c = edit;
        float x = L(), w = R() - L();
        ui.panel(x, 100, 330, 590);
        kitIcon(c, x + 165, 230, 210);
        ui.rect(x + 105, 352, 120, 62, 12, c.shorts, 1);
        ui.rect(x + 108, 424, 46, 70, 10, c.socks, 1); ui.rect(x + 176, 424, 46, 70, 10, c.socks, 1);
        ui.fit(c.name, x + 165, 540, 32, 300, Ui.CREAM, 1, 1); ui.text(c.code, x + 165, 578, 24, Ui.SOFT, 1, 1);
        if (ui.button("Rename", x + 40, 610, 118, 56, false)) { tap(); field = 0; g.os.askText("Club name", c.name, 18); }
        if (ui.button("Code", x + 172, 610, 118, 56, false)) { tap(); field = 1; g.os.askText("Three letters for the scoreboard", c.code, 3); }
        float rx = x + 354, rw = w - 354;
        ui.panel(rx, 100, rw, 590);
        String[] parts = {"Shirt", "Trim", "Shorts", "Socks"};
        float cw = (rw - 120 - 48) / 20f, cs = Math.min(cw - 5, 44);
        for (int p = 0; p < 4; p++) {
            float y = 128 + p * 112;
            ui.text(parts[p], rx + 24, y + 36, 25, Ui.CREAM, 1, 0);
            for (int k = 0; k < KIT.length; k++) {
                float half = (rw - 144) / 10f, kx = rx + 124 + (k % 10) * half, ky = y + (k / 10) * 50;
                int cur = p == 0 ? c.shirt : p == 1 ? c.shirt2 : p == 2 ? c.shorts : c.socks;
                if (cur == KIT[k]) ui.rect(kx - 3, ky - 3, half - 2, 48, 16, Ui.CREAM, 1);
                ui.rect(kx, ky, half - 8, 42, 14, KIT[k], 1);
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
        ui.text("Abilities", ix, y + 14, 30, Ui.CREAM, 1, 0);
        ui.text("" + p.overall(), ix + iw, y + 14, 38, Ui.MINT, 1, 2);
        y += 62;
        String[] n = {"Pace", "Shooting", "Passing", p.role == 0 ? "Goalkeeping" : "Tackling"};
        int[] v = {p.pace, p.shooting, p.passing, p.tackling};
        for (int i = 0; i < 4; i++) {
            ui.text(n[i], ix, y + 14, 24, Ui.CREAM, 1, 0);
            ui.text("" + v[i], ix + iw, y + 14, 24, Ui.CREAM, 1, 2);
            float by = y + 48, bx = ix + 62, bw = iw - 124;
            ui.rect(bx, by - 7, bw, 14, 7, 0x0E2435, 0.9f); ui.rect(bx, by - 7, Math.max(14, bw * v[i] / 99f), 14, 7, Ui.MINT, 1);
            if (ui.round("minus", ix + 24, by, 24, 0x2B4E69, 1, Ui.CREAM)) { v[i] = Math.max(20, v[i] - 3); tap(); }
            if (ui.round("plus", ix + iw - 24, by, 24, 0x2B4E69, 1, Ui.CREAM)) { v[i] = Math.min(99, v[i] + 3); tap(); }
            y += 100;
        }
        p.pace = v[0]; p.shooting = v[1]; p.passing = v[2]; p.tackling = v[3];
        ui.para("Set everyone as you like. Boots and gloves won on the Road add a little on top.", ix, 622, 21, iw, 28, Ui.SOFT, 1);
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
        ui.panel(x, y - 6, w, 594); ui.panel(x + w + 24, y - 6, w, 594);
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
            if (ui.button("Learn the controls", x + 26, yy + st * 8 + 4, w - 52, 54, false)) { tap(); set.taught = false; g.start(Game.PRACTICE, Book.OWN, 20, true, 0); return; }
            if (ui.button("About", ix, yy + st * 8 + 4, iw, 54, false)) go(Game.ABOUT);
        }
    }

    private void about() {
        title("About");
        float w = Math.min(900, R() - L()), x = ui.w / 2 - w / 2;
        ui.panel(x, 120, w, 480);
        ui.para("Kickabout is a small football game made for one person. It has no adverts, no shop, no coins, no daily rewards, no streaks and no connection to the internet. Gear comes only from winning matches on the Road, and you can always see what is next. Stop in the middle of a season and it will be exactly where you left it.", x + 50, 180, 27, w - 100, 40, Ui.CREAM, 1);
        ui.para("All clubs and players are invented, including the players in the national teams. The lettering is Nunito and Lilita One, used under the SIL Open Font License. Everything else, from the stadiums to the sounds, was made for this game.", x + 50, 400, 23, w - 100, 34, Ui.SOFT, 1);
    }

    // ------------------------------------------------------------ over the match

    private void shade() { ui.rect(0, 0, ui.w, 720, 0, 0x0C2030, 0.55f); }

    void pause() {
        shade();
        if (g.pausedTeam) {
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
        if (tab == 9) { if (ui.round("back", L() + 28, 54, 28, Ui.PANEL, 0.8f, Ui.CREAM)) { tab = 0; g.sound(Sfx.BACK, 0.4f, 1); g.saveAll(); } ui.text("Settings", L() + 78, 54, 40, Ui.CREAM, 1, 0); settings(L(), 104, true); return; }
        float w = 440, x = ui.w / 2 - w / 2, y = 130;
        ui.panel(x, y - 60, w, 560);
        ui.text("Paused", ui.w / 2, y - 14, 42, Ui.CREAM, 1, 1);
        y += 32;
        if (ui.button("Carry on", "play", x + 40, y, w - 80, 78, Ui.CREAM, Ui.INK)) { tap(); g.paused = false; confirm = false; g.session.pad.clear(); }
        y += 98;
        if (ui.button("Team", "shirt", x + 40, y, w - 80, 70, 0x2B4E69, Ui.CREAM)) { tap(); selected = -1; g.pausedTeam = true; }
        y += 88;
        if (ui.button("Settings", "gear", x + 40, y, w - 80, 70, 0x2B4E69, Ui.CREAM)) { tap(); tab = 9; }
        y += 88;
        boolean counts = g.purpose == Game.FOR_LEAGUE || g.purpose == Game.FOR_CUP || g.purpose == Game.FOR_NATIONS;
        if (ui.button(confirm ? "Tap again to leave" : "Leave", x + 40, y, w - 80, 70, false)) {
            tap();
            if (confirm || g.purpose == Game.PRACTICE) { confirm = false; g.leave(); return; }
            confirm = true;
        }
        if (counts) ui.text("You can replay this match later", ui.w / 2, y + 92, 20, Ui.SOFT, 1, 1);
    }

    private void stats(Match m, float x, float y, float w) {
        Team a = m.teams[0], b = m.teams[1];
        float pos = 100 * a.possession / Math.max(0.01f, a.possession + b.possession);
        int pa = Math.round(pos);
        String[] n = {"Shots", "On target", "Possession", "Passes completed", "Tackles", "Corners", "Fouls"};
        String[] l = {"" + a.shots, "" + a.onTarget, pa + "%", rate(a), "" + a.tackles, "" + a.corners, "" + a.fouls}, r = {"" + b.shots, "" + b.onTarget, 100 - pa + "%", rate(b), "" + b.tackles, "" + b.corners, "" + b.fouls};
        for (int i = 0; i < n.length; i++) {
            float ly = y + i * 38;
            ui.text(l[i], x + 60, ly, 24, Ui.CREAM, 1, 1); ui.text(n[i], x + w / 2, ly, 22, Ui.SOFT, 1, 1); ui.text(r[i], x + w - 60, ly, 24, Ui.CREAM, 1, 1);
        }
    }

    private static String rate(Team t) { return t.passes == 0 ? "0%" : Math.min(100, Math.round(100f * t.passesDone / t.passes)) + "%"; }

    private void headline(Match m, String t, float x, float y, float w) {
        Team a = m.teams[0], b = m.teams[1];
        ui.text(t, x + w / 2, y + 38, 28, Ui.MINT, 1, 1);
        kitIcon(a.club, x + 90, y + 110, 84); kitIcon(b.club, x + w - 90, y + 110, 84);
        boolean so = m.cfg.shootoutOnly;
        ui.text(so ? m.penScore(0) + " - " + m.penScore(1) : a.score + " - " + b.score, x + w / 2, y + 104, 68, Ui.CREAM, 1, 1);
        if (!so && m.pens[0].size() > 0) ui.text(m.penScore(0) + " - " + m.penScore(1) + " on penalties", x + w / 2, y + 150, 21, Ui.SOFT, 1, 1);
        ui.fit(a.club.name, x + 90, y + 172, 21, 170, Ui.CREAM, 1, 1); ui.fit(b.club.name, x + w - 90, y + 172, 21, 170, Ui.CREAM, 1, 1);
    }

    private void scorers(Match m, float x, float y, float w, int max) {
        int[] n = new int[2];
        for (Match.Goal q : m.goals) {
            int s = q.side;
            if (n[s] >= max) continue;
            String t = q.name + " " + q.minute + "'" + (q.own ? " (og)" : q.pen ? " (pen)" : "");
            ui.fit(t, s == 0 ? x + 24 : x + w - 24, y + n[s] * 26, 19, w / 2 - 40, Ui.SOFT, 1, s == 0 ? 0 : 2);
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
        stats(m, x, 336, w);
        if (ui.button("Carry on", "play", ui.w / 2 - 160, 602, 320, 68, Ui.CREAM, Ui.INK)) { tap(); g.ctl.reset(); g.session.pad.clear(); m.resume(); }
    }

    void result() {
        shade();
        Match m = g.session.m;
        float w = 640, x = ui.w / 2 - w / 2;
        ui.panel(x, 34, w, 652);
        int win = m.winner();
        headline(m, win == 0 ? "You won" : win == 1 ? g.purpose == Game.FOR_ROAD ? "Not this time" : "Full time" : "A draw", x, 34, w);
        if (!m.cfg.shootoutOnly) { scorers(m, x, 242, w, 4); stats(m, x, 356, w); }
        boolean again = g.purpose == Game.FRIENDLY || g.purpose == Game.SHOOTOUT || g.purpose == Game.FOR_ROAD && win != 0;
        if (again && ui.button("Play again", x + 40, 618, 260, 56, false)) { tap(); int p = g.purpose; if (p == Game.FOR_ROAD) { g.start(p, Book.OWN, g.opponent, true, g.session.ground); return; } g.start(p, set.home, p == Game.SHOOTOUT ? other() : set.away, true, set.ground); return; }
        if (ui.button("Done", again ? x + w - 300 : ui.w / 2 - 130, 618, 260, 56, true)) { tap(); g.finish(); }
    }
}
