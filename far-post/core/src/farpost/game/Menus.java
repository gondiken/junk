package farpost.game;

import farpost.U;
import farpost.gfx.Look;
import farpost.gfx.Place;

/** Every screen that is not a pitch. */
final class Menus {
    static final int HOME = 0, TOUR = 1, FOE = 2, CUPS = 3, BRACKET = 4, PIECES = 5, TARGETS = 6, PRACTICE = 7, LOCKER = 8, JOURNAL = 9, SETTINGS = 10;
    private final App a;
    private Ui u;
    int screen = HOME;
    private int page, foe, tab, cupId, from = HOME;
    private int[] pick = new int[Gear.KINDS];
    private float t;

    Menus(App a) { this.a = a; }
    /** Before anything is drawn, by the menus or over a pitch. */
    void use(Ui u) { this.u = u; }

    /** How far the scene is lifted to clear the panel at the bottom. */
    float lift() {
        if (a.play != null) return 0.17f;
        return screen == HOME ? 0.17f : screen == FOE ? 0.46f : screen == LOCKER ? 0.46f : 0;
    }

    void go(int s) {
        screen = s; t = 0; a.ui.scroll = 0; a.ui.consume();
        Save q = a.save;
        if (s == HOME) { a.visit(q.place); a.scene(App.RELAXED); }
        else if (s == FOE) { a.visit(Rival.ALL[foe].place); a.scene(App.RIVAL, foe); }
        else if (s == LOCKER) { for (int i = 0; i < Gear.KINDS; i++) pick[i] = q.worn[i]; look(); }
        else { a.scene(App.VIEW); if (s == TOUR || s == PIECES || s == TARGETS) a.visit(page); }
    }
    void returned() {
        if (screen == FOE) { int n = a.save.next(); if (n >= 0 && a.save.beaten[foe] && n > foe) foe = n; }
        if (screen == HOME) a.save.place = a.world.place.id;
        if (screen == BRACKET && a.cup == null) screen = CUPS;
        go(screen);
    }
    void back() {
        a.sfx(Sfx.BACK, 0.45f, 1, 0);
        if (screen == HOME) a.os.quit();
        else if (screen == FOE) { page = Rival.ALL[foe].place; go(from); }
        else if (screen == BRACKET) go(CUPS);
        else { a.save.write(); go(HOME); }
    }

    void draw(float dt) { t += dt;
        switch (screen) {
            case HOME: home(); break;
            case TOUR: tour(); break;
            case FOE: foe(); break;
            case CUPS: cups(); break;
            case BRACKET: bracket(); break;
            case PIECES: pieces(); break;
            case TARGETS: targets(); break;
            case PRACTICE: practice(); break;
            case LOCKER: locker(); break;
            case JOURNAL: journal(); break;
            default: settings();
        }
    }

    // ------------------------------------------------------------------ shared pieces

    /** Top bar with the way back; returns the height under it. */
    private float bar(String title, String sub) {
        float y = u.top + 44;
        if (u.round("back", u.x0 + 56, y, 36, Ui.PAPER, 0.95f, Ui.INK)) back();
        float w = Math.max(u.font.width(title, 42), sub == null ? 0 : u.font.width(sub, 25)) + 48;
        u.slip(u.x0 + 108, y - 43, w, 86);
        u.text(title, u.x0 + 132, y - (sub == null ? 0 : 15), 42, Ui.INK, 1, 0);
        if (sub != null) u.text(sub, u.x0 + 133, y + 18, 24, Ui.GREY, 1, 0);
        return u.top + 108;
    }

    /** Dots and arrows for the eight grounds. */
    private void grounds(float y) {
        float l = u.x0 + 56, r = u.x0 + 664;
        u.panel(u.x0 + 24, y, 672, 96);
        if (u.hit(l - 44, y, 100, 96)) turn(-1);
        if (u.hit(r - 56, y, 100, 96)) turn(1);
        u.icon("back", l + 6, y + 48, 38, Ui.LEAF, 1); u.icon("fwd", r - 6, y + 48, 38, Ui.LEAF, 1);
        u.text(Place.NAMES[page], u.x0 + 360, y + 36, 38, Ui.INK, 1, 1);
        for (int i = 0; i < Place.COUNT; i++) { float x = u.x0 + 360 + (i - 3.5f) * 26; u.circle(x, y + 74, i == page ? 8 : 5, i == page ? Ui.SAFFRON : 0xBFB59C, 1); }
    }
    private void turn(int d) { a.sfx(Sfx.SWITCH, 0.5f, 1, 0); page = (page + d + Place.COUNT) % Place.COUNT; u.scroll = 0; a.visit(page); a.scene(App.VIEW); u.consume(); }

    /** Pictures of the real thing, printed from the game's own models: gear first, then the rivals' heads. */
    private static final int CELL = 112;
    private void cell(int n, float x, float y, float s) { u.d.picture(n % 9 * CELL, 400 + n / 9 * CELL, CELL, CELL, x - s / 2, y - s / 2, s, s, u.alpha); }
    static int pictureOf(int kind, int i) { int n = i; for (int k = 0; k < kind; k++) n += Gear.ALL[k].length; return n; }
    void swatch(Gear g, float x, float y, float s) { for (int i = 0; i < Gear.ALL[g.kind].length; i++) if (Gear.ALL[g.kind][i] == g) cell(pictureOf(g.kind, i), x, y, s * 1.16f); }

    private void stats(Gear g, float x, float y) {
        if (g.kind == Gear.KIT) { u.text("Just for the look of it", x, y + 12, 24, Ui.GREY, 1, 0); return; }
        for (int i = 0; i < 2; i++) { u.text(Gear.STATS[g.kind][i], x, y + i * 32, 24, Ui.GREY, 1, 0); u.dots(i == 0 ? g.a : g.b, x + 104, y + i * 32, i == 0 ? Ui.LEAF : Ui.SAFFRON); }
    }

    // ------------------------------------------------------------------ home

    private void home() {
        float x = u.x0 + 28, w = 664, b = u.h - u.bottom, cx = u.x0 + 360;
        float lw = u.h > 1400 ? 600 : 420;
        u.d.picture(0, 0, 960, 400, cx - lw * 0.487f, u.top - 4, lw, lw / 2.4f, U.smooth(0, 0.35f, t));
        if (u.round("gear", u.x0 + 660, b - 566 - 48, 36, Ui.PAPER, 0.95f, Ui.INK)) { a.tap(); go(SETTINGS); return; }
        if (u.round("table", u.x0 + 60, b - 566 - 48, 36, Ui.PAPER, 0.95f, Ui.INK)) { a.tap(); go(JOURNAL); return; }
        u.panel(x - 8, b - 566, w + 16, 566);
        int n = a.save.next();
        float y = b - 546;
        if (n >= 0) {
            Rival r = Rival.ALL[n];
            if (u.card(x + 14, y, w - 28, 128, Ui.SEAL)) { a.tap(); foe = n; a.save.place = r.place; a.duel(n, false); return; }
            u.icon("play", x + 60, y + 64, 56, Ui.WHITE, 1);
            head(n, x + 152, y + 62, 88);
            u.fit(r.name, x + 218, y + 62, 46, 270, Ui.WHITE, 1, 0);
            // What there is to win.
            u.rect(x + w - 142, y + 12, 104, 100, 2, Ui.PAPER, 1); swatch(Gear.ALL[r.prizeKind][r.prize], x + w - 90, y + 62, 82);
        } else {
            if (u.card(x + 14, y, w - 28, 128, Ui.SEAL)) { a.tap(); foe = a.rng.i(32); from = HOME; go(FOE); return; }
            u.icon("play", x + 72, y + 64, 58, Ui.WHITE, 1);
            u.text("Play someone again", x + 122, y + 46, 40, Ui.WHITE, 1, 0); u.text("Everyone has been beaten once", x + 122, y + 90, 27, 0xF4D9C4, 1, 0);
        }
        y += 150;
        int done = 0, pieces = 0, cups = 0; float tw = (w - 28 - 20) / 2;
        for (boolean v : a.save.beaten) if (v) done++;
        for (boolean v : a.save.pieces) if (v) pieces++;
        for (boolean v : a.save.cups) if (v) cups++;
        String[] name = {"Rivals", "Cups", "Puzzles", "Targets", "Practice", "Locker"};
        String[] sub = {done + " of 32", a.cup != null && !a.cup.over() ? Cup.NAMES[a.cup.id] : cups + " of 3", pieces + " of 48", "", "", gearCount() + " of 39"};
        int[] to = {TOUR, CUPS, PIECES, TARGETS, PRACTICE, LOCKER};
        for (int i = 0; i < 6; i++) {
            float bx = x + 14 + (i % 2) * (tw + 20), by = y + (i / 2) * 128;
            if (u.card(bx, by, tw, 112, Ui.STONE)) { a.tap(); if (to[i] == TOUR || to[i] == PIECES || to[i] == TARGETS) page = a.world.place.id; if (to[i] == TOUR && n >= 0) page = Rival.ALL[n].place; if (to[i] == PIECES) page = nextPiece() / Pieces.PER; go(to[i]); return; }
            // A picture of what you do there.
            float ps = 106, px = bx + 6, py = by + 2;
            if (i == 1 || i == 5) u.rect(px, py, ps, ps, 1, i == 1 ? Ui.LEAF : U.mix(Ui.SAFFRON, Ui.PAPER, 0.45f), 1);
            else u.d.picture((i == 0 ? 0 : i - 1) * 252, 1296, 224, 224, px, py, ps, ps, u.alpha);
            if (i == 1) u.icon("trophy", px + ps / 2, py + ps / 2, 80, 0xF0BE5C, 1); else if (i == 5) swatch(a.save.wears(Gear.KIT), px + ps / 2, py + ps / 2, 84);
            u.frame(px, py, ps, ps, 1, 2.4f, Ui.INK, 1);
            boolean two = sub[i].length() > 0;
            u.fit(name[i], bx + 128, by + (two ? 40 : 56), 32, tw - 134, Ui.INK, 1, 0); if (two) u.fit(sub[i], bx + 128, by + 78, 23, tw - 134, Ui.GREY, 1, 0);
        }
    }
    private int gearCount() { int n = 0; for (int k = 0; k < Gear.KINDS; k++) for (int i = 0; i < Gear.ALL[k].length; i++) if (a.save.owns(k, i)) n++; return n; }
    private int nextPiece() { for (int i = 0; i < Pieces.COUNT; i++) if (!a.save.pieces[i]) return i; return 0; }

    // ------------------------------------------------------------------ the tour

    private void tour() {
        bar("Rivals", null);
        float ph = 4 * 142 + 26, y = u.h - u.bottom - ph - 112;
        grounds(y);
        y += 112;
        u.panel(u.x0 + 24, y, 672, ph);
        for (int i = 0; i < 4; i++) {
            Rival r = Rival.ALL[page * 4 + i];
            float ry = y + 16 + i * 142, x = u.x0 + 40;
            boolean won = a.save.beaten[r.id];
            if (u.card(x, ry, 640, 128, Ui.STONE)) { a.tap(); foe = r.id; from = TOUR; go(FOE); return; }
            head(r.id, x + 66, ry + 62, 90);
            u.text(r.name, x + 134, ry + 42, 36, Ui.INK, 1, 0);
            u.fit(r.style(), x + 134, ry + 84, 25, 320, Ui.GREY, 1, 0);
            Gear g = Gear.ALL[r.prizeKind][r.prize];
            swatch(g, x + 520, ry + 62, 76);
            if (won) { u.circle(x + 594, ry + 62, 24, Ui.LEAF, 1); u.icon("check", x + 594, ry + 62, 30, Ui.WHITE, 1); }
            else u.icon("fwd", x + 594, ry + 62, 32, Ui.LEAF, 1);
        }
    }

    /** Someone's portrait, for lists. */
    void head(int rival, float x, float y, float s) {
        float q = s * 1.12f;
        u.rect(x - q / 2, y - q / 2, q, q, 2, U.mix(Rival.ALL[rival].look.shirt, Ui.PAPER, 0.55f), 1);
        cell(pictureOf(Gear.KINDS, 0) + rival, x, y, q);
        u.frame(x - q / 2, y - q / 2, q, q, 1, 2.2f, Ui.INK, 1);
    }

    private void foe() {
        Rival r = Rival.ALL[foe];
        bar(r.name, Place.NAMES[r.place]);
        float ph = 452, y = u.h - u.bottom - ph, x = u.x0 + 60;
        u.panel(u.x0 + 24, y, 672, ph);
        u.para(r.line, x, y + 48, 32, 600, 40, Ui.INK, 1, 0);
        u.text(r.style(), x, y + 104, 26, Ui.GREY, 1, 0);
        int lv = Math.round(r.levelAt(a.save.ease) * 9) + 1;
        u.text("Level", x, y + 152, 26, Ui.GREY, 1, 0);
        for (int i = 0; i < 10; i++) u.rect(x + 96 + i * 34, y + 141, 27, 20, 2, i < lv ? Ui.LEAF : 0xCBC1A8, 1);
        Gear g = Gear.ALL[r.prizeKind][r.prize];
        boolean has = a.save.beaten[foe];
        u.rect(u.x0 + 44, y + 188, 632, 150, 2, Ui.STONE, 1);
        swatch(g, u.x0 + 118, y + 262, 112);
        u.text(has ? "Already won" : "Win to earn", u.x0 + 196, y + 216, 23, has ? Ui.LEAF : Ui.GREY, 1, 0);
        u.fit(g.name, u.x0 + 196, y + 250, 33, 460, Ui.INK, 1, 0);
        stats(g, u.x0 + 196, y + 286);
        if (u.button("Play", "play", u.x0 + 44, y + ph - 104, 632, 86, Ui.SEAL, Ui.WHITE)) { a.tap(); a.save.place = r.place; a.duel(foe, false); }
    }

    // ------------------------------------------------------------------ cups

    private void cups() {
        bar("Cups", "Three rounds: win and go on");
        float ph = 3 * 212 + 24, y = u.h - u.bottom - ph;
        u.panel(u.x0 + 24, y, 672, ph);
        for (int i = 0; i < 3; i++) {
            float cy = y + 18 + i * 212, x = u.x0 + 42;
            boolean on = a.cup != null && a.cup.id == i && !a.cup.over();
            if (u.card(x, cy, 636, 192, Ui.STONE)) {
                a.tap(); cupId = i;
                if (!on) { a.cup = new Cup(i, a.rng.next() >>> 20); a.save.cup = a.cup.write(); a.save.write(); }
                go(BRACKET); a.visit(a.cup.place()); return;
            }
            u.icon("trophy", x + 72, cy + 92, 96, a.save.cups[i] ? Ui.SAFFRON : 0xA89E88, 1);
            u.text(Cup.NAMES[i], x + 150, cy + 46, 38, Ui.INK, 1, 0);
            u.fit(Cup.LINES[i], x + 150, cy + 86, 25, 338, Ui.GREY, 1, 0);
            u.fit(on ? "Under way: " + Cup.ROUND[a.cup.round] : a.save.cupWins[i] > 0 ? "Won " + (a.save.cupWins[i] == 1 ? "once" : a.save.cupWins[i] + " times") : "Prize: " + Gear.ALL[Gear.KIT][9 + i].name + " kit", x + 150, cy + 140, 26, 360, Ui.LEAF, 1, 0);
            swatch(Gear.ALL[Gear.KIT][9 + i], x + 566, cy + 94, 104);
        }
        if (a.cup != null && !a.cup.over()) { u.note("Choosing another cup starts afresh", u.x0 + 360, y - 38, 25, 1); }
    }

    private String who(int id) { return id == -1 ? "You" : id < 0 ? "" : Rival.ALL[id].name; }

    private void bracket() {
        Cup c = a.cup;
        if (c == null) { go(CUPS); return; }
        bar(Cup.NAMES[c.id], c.over() ? (c.champion == -1 ? "You won it!" : who(c.champion) + " won it") : Cup.ROUND[c.round] + " at " + Place.NAMES[c.place()]);
        float ph = 760, y = u.h - u.bottom - ph, x = u.x0 + 24;
        u.panel(x, y, 672, ph);
        float cw = 196, rh = 60, gap = 16, y0 = y + 26;
        float[] mid = new float[8];
        for (int i = 0; i < 8; i++) { float ry = y0 + i * (rh + gap) + (i / 2) * 6; mid[i] = ry + rh / 2; name(c.draw[i], x + 18, ry, cw, rh, c.round > 0 && c.semi[i / 2] != c.draw[i]); }
        float[] m2 = new float[4];
        for (int i = 0; i < 4; i++) { m2[i] = (mid[i * 2] + mid[i * 2 + 1]) / 2; link(x + 18 + cw, mid[i * 2], mid[i * 2 + 1], x + 238, m2[i]); name(c.semi[i], x + 238, m2[i] - rh / 2, cw, rh, c.round > 1 && c.fin[i / 2] != c.semi[i]); }
        for (int i = 0; i < 2; i++) { float m = (m2[i * 2] + m2[i * 2 + 1]) / 2; link(x + 238 + cw, m2[i * 2], m2[i * 2 + 1], x + 458, m); name(c.fin[i], x + 458, m - rh / 2, cw, rh, c.round > 2 && c.champion != c.fin[i]); }
        float mm = (m2[0] + m2[1] + m2[2] + m2[3]) / 4;
        u.icon("trophy", x + 556, mm, 74, c.champion == -1 ? Ui.SAFFRON : 0xBFB59C, 1);
        if (c.over()) {
            if (u.button("Play this cup again", x + 20, y + ph - 104, 632, 86, true)) { a.tap(); a.cup = new Cup(c.id, a.rng.next() >>> 20); a.save.cup = a.cup.write(); a.save.write(); go(BRACKET); a.visit(a.cup.place()); }
        } else if (u.button("Play " + who(c.opponent()), "play", x + 20, y + ph - 104, 632, 86, Ui.SEAL, Ui.WHITE)) { a.tap(); a.duel(c.opponent(), true); }
    }
    private void link(float x, float y0, float y1, float x2, float y) { float m = (x + x2) / 2; int c = 0xBFB59C; u.line(x + 3, y0, m, y0, 3, c, 1); u.line(x + 3, y1, m, y1, 3, c, 1); u.line(m, y0, m, y1, 3, c, 1); u.line(m, y, x2 - 3, y, 3, c, 1); }
    private void name(int id, float x, float y, float w, float h, boolean out) {
        if (id == -2) { u.frame(x, y, w, h, 1, 2.2f, 0xA89E88, 1); return; }
        u.rect(x, y, w, h, 2, id == -1 ? Ui.SEAL : Ui.STONE, out ? 0.45f : 1);
        u.fit(who(id), x + w / 2, y + h / 2, 27, w - 24, id == -1 ? Ui.WHITE : Ui.INK, out ? 0.45f : 1, 1);
    }

    // ------------------------------------------------------------------ set pieces, targets, practice

    private void pieces() {
        int all = 0; for (boolean v : a.save.pieces) if (v) all++;
        bar("Puzzles", all + " of 48 done");
        float ph = Pieces.PER * 98 + 26, y = u.h - u.bottom - ph - 112;
        grounds(y);
        y += 112;
        u.panel(u.x0 + 24, y, 672, ph);
        for (int i = 0; i < Pieces.PER; i++) {
            int n = page * Pieces.PER + i;
            Pieces.Piece p = Pieces.ALL[n];
            float ry = y + 16 + i * 98, x = u.x0 + 40;
            if (u.card(x, ry, 640, 86, Ui.STONE)) { a.tap(); a.piece(n); return; }
            boolean d = a.save.pieces[n];
            task(p, x + 52, ry + 43, 62);
            u.fit(p.name, x + 94, ry + 30, 31, 470, Ui.INK, 1, 0); u.text(p.task(), x + 94, ry + 62, 23, Ui.GREY, 1, 0);
            if (d) { u.circle(x + 596, ry + 43, 23, Ui.LEAF, 1); u.icon("check", x + 596, ry + 43, 30, Ui.WHITE, 1); } else u.icon("fwd", x + 600, ry + 43, 28, Ui.LEAF, 1);
        }
    }

    /** What a puzzle asks for, drawn: a goal with the ball in it, a struck post, rings or discs to go through. */
    void task(Pieces.Piece p, float x, float y, float s) {
        float w = s, h = s * 0.62f, l = x - w / 2, t = y - h / 2, k = s * 0.085f;
        boolean frame = p.need == Pieces.FRAME, rings = false, disc = false;
        for (farpost.sim.Thing q : p.set(1).things) { rings |= q.kind == farpost.sim.Thing.RING; disc |= q.kind == farpost.sim.Thing.DISC; }
        int c = frame ? Ui.SEAL : Ui.INK;
        u.rect(l, t, w, h, 0, Ui.WHITE, 0.75f);
        u.rect(l, t, k, h, 0, c, 1); u.rect(l + w - k, t, k, h, 0, c, 1); u.rect(l, t, w, k, 0, c, 1);
        if (frame) { u.icon("ball", l + w - k / 2, t + k / 2, s * 0.40f, Ui.INK, 1); return; }
        if (p.need == Pieces.SCORE) { u.icon("ball", x, y + h * 0.12f, s * 0.38f, Ui.INK, 1); return; }
        if (disc) { float d = rings ? s * 0.17f : 0; u.circle(x + d, y + s * 0.04f, s * 0.21f, 0x2F7F9E, 1); u.circle(x + d, y + s * 0.04f, s * 0.13f, Ui.WHITE, 1); u.circle(x + d, y + s * 0.04f, s * 0.07f, 0x2F7F9E, 1); if (rings) u.ring(x - s * 0.16f, y + s * 0.04f, s * 0.22f, k * 0.9f, Ui.SAFFRON, 1); return; }
        u.ring(x, y + s * 0.04f, s * 0.30f, k * 1.1f, Ui.SAFFRON, 1); if (p.need == Pieces.SCORE_THROUGH) u.icon("ball", x, y + s * 0.04f, s * 0.28f, Ui.INK, 1);
    }

    private void targets() {
        bar("Targets", null);
        float ph = 238, y = u.h - u.bottom - ph - 112;
        grounds(y);
        y += 112;
        u.panel(u.x0 + 24, y, 672, ph);
        int b = a.save.targets[page];
        u.text(b > 0 ? "Your best here: " + b : "Not tried yet", u.x0 + 360, y + 46, 34, Ui.INK, 1, 1);
        u.text("The same ten kicks every time", u.x0 + 360, y + 90, 25, Ui.GREY, 1, 1);
        if (u.button("Play", "play", u.x0 + 44, y + ph - 106, 632, 86, Ui.SEAL, Ui.WHITE)) { a.tap(); a.save.place = page; a.targets(page); }
    }

    private void practice() {
        bar("Practice", null);
        float ph = 2 * 168 + 24, y = u.h - u.bottom - ph - 112;
        page = a.world.place.id;
        grounds(y);
        y += 112;
        u.panel(u.x0 + 24, y, 672, ph);
        String[] n = {"Free kicks", "In goal"}, ic = {"ball", "glove"};
        for (int i = 0; i < 2; i++) {
            float ry = y + 18 + i * 168, x = u.x0 + 42;
            if (u.card(x, ry, 636, 150, Ui.STONE)) { a.tap(); a.save.place = page; a.practise(i == 1); return; }
            u.icon(ic[i], x + 84, ry + 75, 96, Ui.LEAF, 1);
            u.text(n[i], x + 168, ry + 75, 42, Ui.INK, 1, 0);
        }
    }

    // ------------------------------------------------------------------ locker

    private static final String[] TABS = {"You", "Kit", "Boots", "Ball", "Gloves"};

    private void look() {
        int k = tab - 1;
        a.visit(a.save.place);
        a.scene(tab == 0 ? App.FACE : k == Gear.KIT ? App.RELAXED : k == Gear.BOOTS ? App.BOOTS : k == Gear.BALL ? App.BALL : App.GLOVES);
        if (tab > 0) a.tryOn(Gear.ALL[k][pick[k]]);
    }

    private void locker() {
        bar("Locker", null);
        Save s = a.save;
        float ph = 660, y = u.h - u.bottom - ph, x = u.x0 + 24;
        u.panel(x, y, 672, ph);
        for (int i = 0; i < 5; i++) {
            float bx = x + 16 + i * 128.5f;
            boolean on = i == tab;
            if (on) u.rect(bx, y + 18, 124, 58, 2, Ui.INK, 1);
            u.text(TABS[i], bx + 62, y + 46, 27, on ? Ui.WHITE : Ui.GREY, 1, 1);
            if (u.hit(bx, y + 6, 126, 78)) { a.sfx(Sfx.SWITCH, 0.5f, 1, 0); tab = i; u.scroll = 0; look(); return; }
        }
        float iy = y + 96;
        if (tab == 0) {
            int d; boolean ch = false;
            if ((d = u.stepper("Hair", (s.hair + 1) + " of 12", x + 30, iy, 612, 200)) != 0) { s.hair = (s.hair + d + 12) % 12; ch = true; }
            u.text("Hair colour", x + 30, iy + 126, 30, Ui.INK, 1, 0);
            for (int i = 0; i < Look.HAIR.length; i++) if (chip(x + 266 + i * 60, iy + 126, 23, Look.HAIR[i], s.hairColor == i)) { s.hairColor = i; ch = true; }
            u.text("Skin", x + 30, iy + 206, 30, Ui.INK, 1, 0);
            for (int i = 0; i < Look.SKIN.length; i++) if (chip(x + 266 + i * 60, iy + 206, 23, Look.SKIN[i], s.skin == i)) { s.skin = i; ch = true; }
            if ((d = u.stepper("Number", "" + s.number, x + 30, iy + 256, 612, 200)) != 0) { s.number = (s.number - 1 + d + 99) % 99 + 1; ch = true; }
            if ((d = u.stepper("Kicking foot", s.leftFoot ? "Left" : "Right", x + 30, iy + 346, 612, 200)) != 0) { s.leftFoot = !s.leftFoot; ch = true; }
            int f = s.face + (s.beard ? 3 : 0);
            if ((d = u.stepper("Face", (f + 1) + " of 6", x + 30, iy + 436, 612, 200)) != 0) { f = (f + d + 6) % 6; s.face = f % 3; s.beard = f > 2; ch = true; }
            if (ch) { a.tap(); s.write(); look(); }
            return;
        }
        int k = tab - 1;
        Gear[] all = Gear.ALL[k];
        float cell = 106, gx = x + 18;
        for (int i = 0; i < all.length; i++) {
            float bx = gx + (i % 6) * cell, by = iy + (i / 6) * cell;
            boolean own = s.owns(k, i), sel = pick[k] == i;
            u.rect(bx + 4, by + 4, cell - 8, cell - 8, 2, sel ? 0xE9C98A : Ui.STONE, 1);
            if (sel) u.frame(bx + 4, by + 4, cell - 8, cell - 8, 1, 3, Ui.INK, 1);
            float al = u.alpha; if (!own) u.alpha = 0.38f;
            swatch(all[i], bx + cell / 2, by + cell / 2, 74);
            u.alpha = al;
            if (s.worn[k] == i) { u.circle(bx + cell - 22, by + cell - 22, 14, Ui.LEAF, 1); u.icon("check", bx + cell - 22, by + cell - 22, 18, Ui.WHITE, 1); }
            if (u.hit(bx, by, cell, cell)) { a.tap(); pick[k] = i; if (own) { s.worn[k] = i; s.write(); } a.tryOn(all[i]); }
        }
        Gear g = all[pick[k]];
        float dy = iy + 2 * cell + 18;
        u.text(g.name, x + 30, dy + 30, 38, Ui.INK, 1, 0);
        stats(g, x + 30, dy + 78);
        boolean own = s.owns(k, pick[k]);
        if (own) u.text(s.worn[k] == pick[k] ? "Wearing it" : "Yours", x + 642, dy + 30, 26, Ui.LEAF, 1, 2);
        else if (k == Gear.KIT && pick[k] >= 9) { if (u.button("Win the " + Cup.NAMES[pick[k] - 9], "trophy", x + 20, dy + 220, 632, 84, Ui.SEAL, Ui.WHITE)) { a.tap(); go(CUPS); } }
        else {
            int r = Save.from(k, pick[k]);
            if (u.button("Win it from " + Rival.ALL[r].name, "play", x + 20, dy + 220, 632, 84, Ui.SEAL, Ui.WHITE)) { a.tap(); foe = r; from = LOCKER; go(FOE); }
        }
        if (own) u.para(k == Gear.KIT ? "Kits change nothing about how you play." : "Gear helps a little. Everything can be done with what you started with.", x + 30, dy + 176, 24, 610, 32, Ui.GREY, 1, 0);
    }
    private boolean chip(float x, float y, float r, int c, boolean on) { u.circle(x, y, r, c, 1); u.ring(x, y, r, 2, Ui.INK, 1); if (on) u.ring(x, y, r + 7, 4, Ui.SEAL, 1); return u.hit(x - 30, y - 34, 60, 68); }

    // ------------------------------------------------------------------ journal and settings

    private void journal() {
        float t0 = bar("Journal", null);
        Save s = a.save;
        String[][] r = {{"Duels won", s.duelsWon + " of " + s.duels}, {"Free kicks taken", "" + s.kicks}, {"Goals", s.goals + (s.kicks > 0 ? " (" + Math.round(100f * s.goals / s.kicks) + "%)" : "")}, {"Top corners", "" + s.corners}, {"Off the frame", "" + s.framed},
            {"Fastest kick", s.fastest > 0 ? Math.round(s.fastest) + " km/h" : "-"}, {"Biggest bend", s.bendiest > 0 ? Play.tenth(s.bendiest) + " m" : "-"}, {"Shots faced", "" + s.faced}, {"Saves", s.saved + (s.faced > 0 ? " (" + Math.round(100f * s.saved / s.faced) + "%)" : "")}, {"Cups won", "" + (s.cupWins[0] + s.cupWins[1] + s.cupWins[2])}};
        float ph = r.length * 74 + 40, y = Math.max(t0, u.h - u.bottom - ph), x = u.x0 + 24;
        u.panel(x, y, 672, ph);
        for (int i = 0; i < r.length; i++) {
            float ry = y + 20 + i * 74 + 37;
            u.text(r[i][0], x + 36, ry, 30, Ui.INK, 1, 0); u.text(r[i][1], x + 636, ry, 32, Ui.LEAF, 1, 2);
            if (i > 0) u.rect(x + 36, ry - 38, 600, 2, 1, 0xE4DAC8, 1);
        }
    }

    private void settings() {
        float t0 = bar("Settings", null), ph = 10 * 84 + 32, y = Math.max(t0, u.h - u.bottom - ph), x = u.x0 + 24, b = u.h - u.bottom;
        u.panel(x, y, 672, b - y);
        float ly = u.list(y + 12, b - 12, ph - 16);
        Save s = a.save;
        int i = 0, d;
        boolean ch = false;
        for (int n = 0; n < 10; n++) {
            float ry = ly + 6 + n * 84;
            u.alpha = u.edge(ry, 72);
            if (u.alpha <= 0) continue;
            float sx = x + 32, sw = 608, lw = 238;
            switch (n) {
                case 0: d = u.stepper("Opponents", new String[]{"Easier", "As they are", "Harder"}[s.ease + 1], sx, ry, sw, lw); if (d != 0) { s.ease = (s.ease + 1 + d + 3) % 3 - 1; ch = true; } break;
                case 1: d = u.stepper("Swipe power", new String[]{"Much lighter", "Lighter", "Normal", "Stronger", "Much stronger"}[s.touch], sx, ry, sw, lw); if (d != 0) { s.touch = U.clampi(s.touch + d, 0, 4); ch = true; } break;
                case 2: d = u.stepper("Show the shot", new String[]{"Never", "Easier rivals", "Always"}[s.guide], sx, ry, sw, lw); if (d != 0) { s.guide = (s.guide + d + 3) % 3; ch = true; } break;
                case 3: d = u.stepper("Duel length", "Best of " + s.rounds, sx, ry, sw, lw); if (d != 0) { s.rounds = U.clampi(s.rounds + 2 * d, 3, 7); ch = true; } break;
                case 4: d = u.stepper("Sound", s.sound == 0 ? "Off" : "" + s.sound, sx, ry, sw, lw); if (d != 0) { s.sound = U.clampi(s.sound + d, 0, 10); ch = true; } break;
                case 5: d = u.stepper("Music", s.music == 0 ? "Off" : "" + s.music, sx, ry, sw, lw); if (d != 0) { s.music = U.clampi(s.music + d, 0, 10); ch = true; } break;
                case 6: if (u.toggle("Vibration", s.buzz, sx, ry, sw)) { s.buzz = !s.buzz; ch = true; } break;
                case 7: if (u.toggle("Slow down at the goal", s.slow, sx, ry, sw)) { s.slow = !s.slow; ch = true; } break;
                case 8: if (u.toggle("Kick with the left foot", s.leftFoot, sx, ry, sw)) { s.leftFoot = !s.leftFoot; ch = true; } break;
                default: if (u.button("Show me again", sx, ry, sw, 72, false)) { s.knowsKick = s.knowsBend = s.knowsSave = false; ch = true; }
            }
        }
        u.alpha = 1;
        u.unclip();
        if (ch) { a.tap(); s.write(); }
    }

    // ------------------------------------------------------------------ over a pitch

    void paused() {
        Play p = a.play;
        u.rect(-2, -2, u.w + 4, u.h + 4, 0, Ui.INK, 0.45f);
        float w = 560, h = 430, x = u.x0 + 80, y = u.h / 2 - h / 2;
        u.panel(x, y, w, h);
        u.text("Resting", x + w / 2, y + 60, 46, Ui.INK, 1, 1);
        if (u.button("Carry on", "play", x + 36, y + 114, w - 72, 86, Ui.SEAL, Ui.WHITE)) { a.tap(); a.paused = false; u.consume(); }
        if (u.button(a.save.sound > 0 || a.save.music > 0 ? "Sound off" : "Sound on", x + 36, y + 216, w - 72, 80, false)) { boolean on = a.save.sound > 0 || a.save.music > 0; a.save.sound = on ? 0 : 8; a.save.music = on ? 0 : 5; a.tap(); a.save.write(); }
        if (u.button(p.mode == Play.DUEL ? "Leave this duel" : "Leave", x + 36, y + 312, w - 72, 80, false)) { a.tap(); a.leave(); }
    }

    /** After a duel, a puzzle or a round of targets. */
    void after(Play p) {
        float x = u.x0 + 24, cx = u.x0 + 360;
        if (p.mode == Play.PIECE) {
            u.over("Done!", cx, u.top + 120, 84, 0xF6D27A, 1, 1);
            float h = 326, y = u.h - u.bottom - h;
            u.panel(x, y, 672, h);
            u.fit(Pieces.ALL[p.piece].name, cx, y + 48, 38, 600, Ui.INK, 1, 1);
            u.text(p.tries == 1 ? "First time" : "In " + p.tries + " tries", cx, y + 92, 27, Ui.GREY, 1, 1);
            boolean more = p.piece + 1 < Pieces.COUNT;
            if (u.button(more ? "Next: " + Pieces.ALL[p.piece + 1].name : "Back to the list", "fwd", x + 20, y + 124, 632, 86, Ui.SEAL, Ui.WHITE)) { a.tap(); page = (more ? p.piece + 1 : p.piece) / Pieces.PER; if (more) a.piece(p.piece + 1); else a.leave(); return; }
            if (u.button("Again", x + 20, y + 226, 306, 78, false)) { a.tap(); a.piece(p.piece); return; }
            if (u.button("List", x + 346, y + 226, 306, 78, false)) { a.tap(); page = p.piece / Pieces.PER; a.leave(); }
            return;
        }
        if (p.mode == Play.TARGETS) {
            u.over(p.score + " points", cx, u.top + 120, 84, 0xF6D27A, 1, 1);
            float h = 326, y = u.h - u.bottom - h;
            u.panel(x, y, 672, h);
            u.text(p.best ? "Your best at " + Place.NAMES[p.place] : "Your best here is " + a.save.targets[p.place], cx, y + 46, 32, Ui.INK, 1, 1);
            for (int i = 0; i < 10; i++) { int v = p.shots[i]; float bx = cx - 252 + i * 56; u.circle(bx, y + 96, 20, v == 0 ? Ui.STONE : v == 1 ? 0x2F7F9E : v == 2 ? Ui.SAFFRON : 0xD9483B, 1); u.text("" + v, bx, y + 96, 24, v == 0 ? Ui.GREY : Ui.WHITE, 1, 1); }
            if (u.button("Same ten again", "play", x + 20, y + 134, 632, 86, Ui.SEAL, Ui.WHITE)) { a.tap(); a.targets(p.place); return; }
            if (u.button("Done", x + 20, y + 234, 632, 74, false)) { a.tap(); a.leave(); }
            return;
        }
        int m = Play.goals(p.me), t = Play.goals(p.them);
        u.over(p.won ? "You won" : p.rival.name + " won", cx, u.top + 106, 84, p.won ? 0xF6D27A : Ui.WHITE, 1, 1);
        u.over(m + " - " + t, cx, u.top + 186, 56, Ui.WHITE, 1, 1);
        boolean prize = p.won && p.prizeNew, cupKit = p.cup && a.cup.champion == -1;
        Gear g = cupKit ? Gear.ALL[Gear.KIT][9 + a.cup.id] : Gear.ALL[p.rival.prizeKind][p.rival.prize];
        int gn = cupKit ? 9 + a.cup.id : p.rival.prize;
        boolean show = prize || cupKit;
        float ch = g.kind == Gear.KIT ? 222 : 312, h = show ? ch + 254 : 316, y = u.h - u.bottom - h;
        u.panel(x, y, 672, h);
        float by = y + h - 210;
        if (show) {
            // The old piece and the new one side by side; the ticked one is on the player above.
            for (int i = 0; i < 2; i++) {
                int n = i == 0 ? p.before : gn;
                Gear q = Gear.ALL[g.kind][n];
                float bx = x + 20 + i * 322, bw = 310, bh = ch;
                boolean on = a.save.worn[g.kind] == n;
                if (u.card(bx, y + 20, bw, bh, on ? 0xE9C98A : Ui.PAPER) && !on) { a.tap(); a.save.worn[g.kind] = n; a.save.write(); a.scene(g.kind == Gear.GLOVES ? App.GLOVES : App.HAPPY); }
                swatch(q, bx + bw / 2, y + 102, 138);
                u.fit(q.name, bx + bw / 2, y + 196, 28, bw - 24, Ui.INK, 1, 1);
                if (g.kind != Gear.KIT) stats(q, bx + 40, y + 246);
                if (on) { u.circle(bx + bw - 36, y + 52, 21, Ui.LEAF, 1); u.icon("check", bx + bw - 36, y + 52, 28, Ui.WHITE, 1); }
            }
        } else u.para(p.won ? "Well played. " + p.rival.name + " would like another go some day." : p.rival.name + " had the better of it this time.", cx, y + 42, 28, 600, 36, Ui.INK, 1, 1);
        if (p.cup) {
            if (u.button(a.cup.over() ? "See the draw" : "On to the " + Cup.ROUND[a.cup.round].toLowerCase(), "fwd", x + 20, by + 20, 632, 86, Ui.SEAL, Ui.WHITE)) { a.tap(); a.leave(); return; }
            u.text(a.cup.over() && !p.won ? who(a.cup.champion) + " went on to win it." : "", cx, by + 150, 26, Ui.GREY, 1, 1);
            return;
        }
        int next = a.save.next();
        if (p.won && next >= 0) { if (u.button(Rival.ALL[next].name, "fwd", x + 20, by, 632, 86, Ui.SEAL, Ui.WHITE)) { a.tap(); foe = next; a.save.place = Rival.ALL[next].place; a.duel(next, false); return; } }
        else if (u.button("Play again", "play", x + 20, by, 632, 86, Ui.SEAL, Ui.WHITE)) { a.tap(); a.duel(p.rival.id, false); return; }
        if (p.won && next >= 0) { if (u.button("Again", x + 20, by + 104, 306, 78, false)) { a.tap(); a.duel(p.rival.id, false); return; } }
        else if (u.button("Someone else", x + 20, by + 104, 306, 78, false)) { a.tap(); page = p.rival.place; screen = TOUR; a.leave(); return; }
        if (u.button("Home", x + 346, by + 104, 306, 78, false)) { a.tap(); screen = HOME; a.leave(); }
    }
}
