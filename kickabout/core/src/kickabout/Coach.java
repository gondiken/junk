package kickabout;

import kickabout.data.Book;
import kickabout.data.Club;
import kickabout.data.Gear;
import kickabout.data.PlayerInfo;
import kickabout.data.Road;
import kickabout.sim.Drill;
import kickabout.sim.Match;
import kickabout.sim.Pitch;
import kickabout.sim.Player;
import kickabout.sim.Watch;
import kickabout.ui.Ui;

/** The coach: the lessons before some matches, the page they can be replayed from, and one thing said at half-time and at the end. */
final class Coach {
    private final Game g;
    private final Ui ui;
    /** The coach's own clothes. */
    private final Club suit = new Club();
    /** Matches won on the Road before each lesson is offered, in the order of Watch's ideas. */
    private static final int[] FROM = {1, 2, 4, 6, 8, 10, 12};
    /** After a lesson: play this match of the Road, or go to this screen when match is -1. */
    private int match = -1, then = Game.COACH;
    private float overT;

    Coach(Game g) {
        this.g = g; ui = g.ui;
        suit.suit = true;
        suit.shirt = Ui.GREEN; suit.shirt2 = 0xF4E9CF; suit.shorts = 0x1F4A3B; suit.socks = 0x1F4A3B; suit.pattern = 0;
        PlayerInfo p = new PlayerInfo();
        p.skin = 1; p.hair = 7; p.hairColor = 6; p.boots = 1;
        for (int i = 0; i < 10; i++) suit.squad.add(p);
    }

    /** The coach from head to toe. r is half the height. */
    private void figure(float x, float y, float r, boolean cheer) { g.itemIcon(cheer ? Gear.ALL[Gear.PARTY][0] : null, suit, x, y, r); }

    // ------------------------------------------------------------ when lessons come

    /** The lesson to give before this match of the Road, or -1. */
    int due(int m) {
        if (!g.set.coach || m != g.road.done) return -1;
        for (int i = 0; i < FROM.length; i++) if (g.road.done >= FROM[i] && (g.set.lessons >> i & 1) == 0) return i;
        return -1;
    }

    void before(int lesson, int roadMatch) { match = roadMatch; then = Game.ROAD; begin(lesson); }
    void lesson(int lesson, int screen) { match = -1; then = screen; begin(lesson); }

    private void begin(int lesson) {
        g.set.lessons |= 1 << lesson;
        g.saveAll();
        overT = 0;
        g.startDrill(lesson);
    }

    void adopt(Coach old) { match = old.match; then = old.then; }

    /** On to the match, or back to where the lesson was opened from. */
    void done(boolean on) {
        if (on && match >= 0) { g.roadMatch = match; g.start(Game.FOR_ROAD, Book.OWN, Road.opponent(match), true, Road.stage(match)); return; }
        g.backdrop();
        if (then == Game.PRIZE && g.won != null) { g.preview = g.won; g.poseT = 0; }
        g.go(then);
    }

    // ------------------------------------------------------------ during a lesson

    private final float[] hint = new float[4], pt = new float[2];
    private float shown;

    void lessonHud(Session s, float dt) {
        Drill d = s.m.drill;
        float cx = ui.w / 2, w = Math.min(690, ui.w - 560), x = cx - w / 2 + 40;
        if (d.over) { overT += dt; ending(d); return; }
        overT = 0;
        boolean fresh = d.state == Drill.TRY;
        shown = fresh ? shown + dt : 0;
        ui.panel(x, 18, w, 92);
        figure(x - 46, 84, 74, d.state == Drill.GOOD);
        if (fresh) {
            ui.fit(Drill.LINE[d.id], x + 34, 48, 26, w - 60, Ui.TEXT, 1, 0);
        } else {
            int c = d.state == Drill.GOOD ? Ui.GREEN : Ui.RED;
            if (d.state == Drill.GOOD) ui.icon("check", x + 46, 46, 46, c, 1);
            ui.fit(d.said, x + (d.state == Drill.GOOD ? 78 : 34), 48, 30, w - 110, c, 1, 0);
        }
        // Three balls to win.
        for (int i = 0; i < 3; i++) {
            boolean won = i < d.goods;
            ui.circle(x + 46 + i * 34, 86, 11, won ? Ui.GREEN : Ui.TINT, 1); ui.ring(x + 46 + i * 34, 86, 11, 2.5f, Ui.TEXT, 1);
        }
        ui.fit(Drill.TITLE[d.id], x + w - 24, 86, 20, w - 190, Ui.DIM, 1, 2);
        if (ui.button("Skip", ui.w - ui.safeR - 214, 22, 116, 56, false)) { g.sound(Sfx.TAP, 0.4f, 1); done(true); }
    }

    /** A hand that shows the thumbs what to do, while the idea is new. */
    void hands(Session s) {
        Drill d = s.m.drill;
        if (!d.showing() || !d.hint(hint)) return;
        Controls c = g.ctl;
        boolean push = Math.abs(hint[0]) + Math.abs(hint[1]) > 0.1f;
        float bx = c.stickOn ? c.stickX : c.left() ? ui.w - 190 : 190, by = c.stickOn ? c.stickY : 540;
        if (push) {
            float k = c.stickOn ? 1 : U.smooth(0, 0.5f, shown % 1.6f), px = bx + hint[0] * 66 * k, py = by + hint[1] * 66 * k;
            ui.circle(bx + hint[0] * 112, by + hint[1] * 112, 15, Ui.INK, 0.9f); ui.circle(bx + hint[0] * 112, by + hint[1] * 112, 11, Ui.GOLD, 1);
            for (int i = 1; i < 4; i++) ui.circle(bx + hint[0] * (28 + i * 20), by + hint[1] * (28 + i * 20), 5, Ui.GOLD, 0.9f);
            if (!c.stickOn) hand(px, py, 1);
        }
        int b = (int) hint[2];
        if (b < 0) return;
        // Pressed for as long as the button should be held, then up again.
        float hold = Math.max(0.16f, hint[3]), wait = b == 2 ? 0 : 0.8f, t = shown % (hold + 1.0f);
        boolean down = b == 2 || t > wait - 0.4f && t < wait - 0.4f + hold;
        float x = c.bx[b], y = c.by[b], r = c.br[b];
        ui.ring(x, y, r + 10 + 5 * U.sin(g.time * 6), 6, Ui.GOLD, 1);
        if (hint[3] > 0.25f && b != 2) {
            // How long: dots fill round the button.
            float k = U.clamp((t - wait + 0.4f) / hold, 0, 1);
            for (int i = 0; i < 12; i++) { float a = -U.PI / 2 + i * U.TAU / 12; ui.circle(x + U.cos(a) * (r + 24), y + U.sin(a) * (r + 24), 6.5f, Ui.INK, 0.9f); ui.circle(x + U.cos(a) * (r + 24), y + U.sin(a) * (r + 24), 4.5f, down && i < k * 12 ? Ui.GOLD : Ui.CREAM, 1); }
        }
        if (!c.held(b)) hand(x + r * 0.2f, y + r * 0.25f - (down ? 0 : 22), down ? 0.94f : 1.04f);
    }

    /** A pointing hand with its fingertip at x, y. */
    private void hand(float x, float y, float k) {
        for (int i = 0; i < 2; i++) {
            float e = i == 0 ? 4 : 0;
            int c = i == 0 ? Ui.INK : Ui.CREAM;
            ui.rect(x - 11 * k - e, y - 8 * k - e, 22 * k + 2 * e, 66 * k + 2 * e, 11 * k + e, c, 1);
            ui.rect(x - 32 * k - e, y + 52 * k - e, 20 * k + 2 * e, 40 * k + 2 * e, 10 * k + e, c, 1);
            ui.rect(x - 11 * k - e, y + 38 * k - e, 66 * k + 2 * e, 62 * k + 2 * e, 18 * k + e, c, 1);
        }
        for (int i = 0; i < 2; i++) ui.rect(x + (16 + i * 18) * k, y + 42 * k, 2.5f, 20 * k, 1, Ui.INK, 0.5f);
    }

    private void ending(Drill d) {
        boolean got = d.goods >= 3, on = match >= 0;
        float w = 620, x = ui.w / 2 - w / 2 + 50, y = 250 + 60 * (1 - U.smooth(0, 0.25f, overT));
        ui.rect(-20, -20, ui.w + 40, 760, 0, 0x16202C, 0.45f);
        ui.panel(x, y, w, 226);
        figure(x - 62, y + 104, 128, got);
        ui.fit(got ? "That's it!" : "Good try", x + 36, y + 42, 42, w - 60, got ? Ui.GREEN : Ui.TEXT, 1, 0);
        ui.fit(Drill.LINE[d.id], x + 36, y + 92, 26, w - 70, Ui.TEXT, 1, 0);
        float bw = (w - 96) / 2;
        if (ui.button("Again", x + 36, y + 132, bw, 68, false)) { g.sound(Sfx.TAP, 0.4f, 1); overT = 0; g.startDrill(d.id); return; }
        if (ui.button(on ? "To the match" : "Done", x + 60 + bw, y + 132, bw, 68, true)) { g.sound(Sfx.TAP, 0.4f, 1); done(true); }
    }

    // ------------------------------------------------------------ half-time and full time

    private Match spokenOf;
    private int spokenAt = -1, idea = -1;
    private String words;

    /** The one thing to say now, worked out once. False when there is nothing worth saying. */
    boolean hasTalk(Match m) {
        if (!g.set.coach || m.cfg.human < 0 || m.cfg.shootoutOnly || m.cfg.practice) return false;
        int at = m.phase == Match.FULLTIME ? 9 : m.period;
        if (spokenOf != m || spokenAt != at) {
            spokenOf = m; spokenAt = at;
            int[] a = m.watch.advice(g.set.tip);
            words = m.watch.words(a);
            if (words != null && a != null && at == 9 && m.winner() == m.cfg.human) words = "Good win. " + words;
            idea = a == null ? -1 : a[0];
            g.set.tip = idea;
        }
        return words != null;
    }

    /** The coach's card. Returns the lesson asked for, or -1. */
    int talk(float x, float y, float w, float h, boolean practise) {
        ui.rect(x, y, w, h, 2, Ui.TINT, 0.75f);
        figure(x + 44, y + h / 2, h * 0.47f, false);
        boolean b = practise && idea >= 0;
        float room = w - 104 - (b ? 164 : 0);
        int more = ui.font.width(words, 22) <= room ? 0 : (int) (ui.font.width(words, 22) / (room - 20));
        ui.para(words, x + 90, y + h / 2 - 13 * more, 22, room, 26, Ui.TEXT, 1);
        return b && ui.button("Practise", x + w - 156, y + h / 2 - 28, 142, 56, false) ? idea : -1;
    }

    // ------------------------------------------------------------ the page

    void page(float L, float R) {
        float gap = 16, w = (R - L - gap * 3) / 4, h = 286;
        for (int i = 0; i < Watch.IDEAS; i++) {
            float x = L + (i % 4) * (w + gap), y = 106 + (i / 4) * (h + gap);
            ui.rect(x, y, w, h, 3, ui.held(x, y, w, h) ? Ui.TINT : 0xFFF9E8, 1); ui.frame(x, y, w, h, 3, 3, Ui.TEXT, 1);
            picture(i, x + 12, y + 12, w - 24, 164);
            ui.fit(Drill.TITLE[i], x + w / 2, y + 200, 30, w - 28, Ui.TEXT, 1, 1);
            two(Drill.LINE[i], x + w / 2, y + 238, 22, w - 20);
            if ((g.set.lessons >> i & 1) != 0) { ui.circle(x + w - 34, y + 34, 21, 0xFFF9E8, 1); ui.ring(x + w - 34, y + 34, 21, 3, Ui.RED, 1); ui.icon("check", x + w - 33, y + 34, 30, Ui.RED, 1); }
            if (ui.hit(x, y, w, h)) { g.sound(Sfx.TAP, 0.45f, 1); lesson(i, Game.COACH); return; }
        }
        float x = L + 3 * (w + gap), y = 106 + h + gap;
        figure(x + w / 2, y + 96, 100, false);
        ui.panel(x, y + h - 84, w, 84);
        if (ui.toggle(g.set.coach ? "Coach is on" : "Coach is off", g.set.coach, x + 18, y + h - 70, w - 32)) { g.set.coach ^= true; g.sound(Sfx.TAP, 0.45f, 1); g.saveAll(); }
    }

    /** Centred, on one line or two. */
    private void two(String s, float x, float y, float size, float max) {
        if (ui.font.width(s, size) <= max * 0.8f) { ui.text(s, x, y + 10, size, Ui.DIM, 1, 1); return; }
        int best = -1;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == ' ' && (best < 0 || Math.abs(i - s.length() / 2) < Math.abs(best - s.length() / 2))) best = i;
        ui.fit(s.substring(0, best), x, y, size, max, Ui.DIM, 1, 1); ui.fit(s.substring(best + 1), x, y + 25, size, max, Ui.DIM, 1, 1);
    }

    private void man(float x, float y, int c) { ui.circle(x, y, 13, Ui.INK, 1); ui.circle(x, y, 10, c, 1); }

    /** dots from one place to another, bent by lift; the head is a pointer's worth of dot. */
    private void path(float x0, float y0, float x1, float y1, float lift, int c) {
        int n = Math.max(4, (int) (U.dist(x0, y0, x1, y1) / 14));
        for (int i = 1; i < n; i++) { float t = i / (float) n; ui.circle(U.lerp(x0, x1, t), U.lerp(y0, y1, t) - lift * 4 * t * (1 - t), i == n - 1 ? 7 : 4, c, 1); }
    }

    /** Each lesson as a chalkboard would show it: gold is you, blue a team-mate, red the others. */
    private void picture(int id, float x, float y, float w, float h) {
        ui.rect(x, y, w, h, 0, 0x4F8F5C, 1);
        for (int i = 1; i < 6; i += 2) ui.rect(x + w * i / 6, y, w / 6, h, 0, 0x5A9B66, 1);
        ui.frame(x, y, w, h, 0, 2.5f, Ui.CREAM, 0.7f);
        int me = Ui.GOLD, us = Ui.SKY, them = Ui.CORAL, dot = Ui.CREAM;
        float cy = y + h / 2, gx = id == Watch.CORNER ? x + w - 12 : x + 12;
        boolean goal = id == Watch.SIDE || id == Watch.SWITCH || id == Watch.CORNER || id == Watch.SLIDE;
        if (goal) { ui.rect(gx - 5, cy - 34, 10, 68, 0, Ui.INK, 1); ui.rect(gx - 3, cy - 32, 6, 64, 0, Ui.CREAM, 1); }
        switch (id) {
            case Watch.FREE:
                path(x + w * 0.2f, cy, x + w * 0.76f, y + h * 0.26f, 0, dot);
                man(x + w * 0.2f, cy, me); man(x + w * 0.8f, y + h * 0.24f, us); man(x + w * 0.8f, y + h * 0.78f, us); man(x + w * 0.68f, y + h * 0.70f, them); break;
            case Watch.SIDE:
                path(x + w * 0.62f, y + h * 0.2f, x + w * 0.42f, cy, 0, dot);
                man(x + w * 0.66f, y + h * 0.18f, me); man(x + w * 0.72f, cy, them); ui.ring(x + w * 0.38f, cy, 15, 4, me, 1); break;
            case Watch.CORNER:
                path(x + w * 0.3f, cy + 6, gx - 4, cy - 24, 0, dot);
                man(x + w * 0.3f, cy + 6, me); man(gx - 22, cy + 16, them); break;
            case Watch.OVER:
                path(x + w * 0.18f, y + h * 0.66f, x + w * 0.82f, y + h * 0.66f, 58, dot);
                man(x + w * 0.18f, y + h * 0.66f, me); man(x + w * 0.5f, y + h * 0.66f, them); man(x + w * 0.84f, y + h * 0.66f, us); break;
            case Watch.RUN:
                path(x + w * 0.14f, y + h * 0.27f, x + w * 0.6f, y + h * 0.27f, 0, me); man(x + w * 0.14f, y + h * 0.27f, me);
                path(x + w * 0.14f, y + h * 0.76f, x + w * 0.76f, y + h * 0.62f, 0, dot); man(x + w * 0.14f, y + h * 0.76f, me); man(x + w * 0.28f, y + h * 0.84f, them); man(x + w * 0.8f, y + h * 0.6f, us);
                ui.rect(x, cy - 1, w, 2.5f, 0, Ui.CREAM, 0.7f); break;
            case Watch.SLIDE:
                man(x + w * 0.3f, y + h * 0.24f, me); path(x + w * 0.76f, y + h * 0.24f, x + w * 0.42f, y + h * 0.24f, 0, them); man(x + w * 0.8f, y + h * 0.24f, them);
                man(x + w * 0.8f, y + h * 0.66f, them); path(x + w * 0.58f, y + h * 0.9f, x + w * 0.62f, y + h * 0.72f, 0, me); man(x + w * 0.52f, y + h * 0.9f, me); ui.circle(x + w * 0.63f, y + h * 0.66f, 7, 0xFFFFFF, 1); break;
            default:
                man(x + w * 0.62f, y + h * 0.74f, us); man(x + w * 0.76f, y + h * 0.34f, them); man(x + w * 0.36f, y + h * 0.42f, me); ui.pointer(x + w * 0.36f, y + h * 0.42f - 27, 26, me, 1);
                path(x + w * 0.58f, y + h * 0.70f, x + w * 0.4f, y + h * 0.5f, 0, me);
        }
    }
}
