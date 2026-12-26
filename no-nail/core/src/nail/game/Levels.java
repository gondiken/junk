package nail.game;

import nail.gfx.Plate;
import nail.sim.Field;
import nail.sim.Pole;
import nail.sim.Who;

/** The battles of the story, in the order of their numbers in Story.at. */
public final class Levels {
    private Levels() { }
    static final int NAIL = Who.NAIL, KEY = Who.KEY, SHOE = Who.SHOE, NEEDLE = Who.NEEDLE, BELL = Who.BELL, SPRING = Who.SPRING, SCISSORS = Who.SCISSORS, LOCK = Who.LOCK;

    static final Plate MINT = new Plate(Plate.CHECKS, 5, 0xE4EBE6, 0x4F9187, 0.9f, 0x23625A, 0.16f), NIGHT = new Plate(Plate.SPECKLE, 3, 0x1C2440, 0xC9D3E6, 0.45f, 0x0B1024, 0.06f), BLUE = new Plate(Plate.RINGS, 7, 0x2E5FA8, 0xF1ECDD, 0.35f, 0xF1ECDD, 0.08f),
        PAN = new Plate(Plate.WAVES, 9, 0xF0C653, 0xFFF4D0, 0.8f, 0x23242C, 0.16f), RED = new Plate(Plate.PLAIN, 12, 0xD9E3EA, 0x9C2F2A, 0.8f, 0xA8342C, 0.18f), GREEN = new Plate(Plate.CHECKS, 21, 0xDDE6C4, 0x5C8A3C, 0.7f, 0x34541F, 0.16f), BREADP = new Plate(Plate.PLAIN, 31, 0xE9D9BC, 0x7A4B22, 0.7f, 0x6A3B1C, 0.18f), LONG = new Plate(Plate.WAVES, 17, 0xCFE0E8, 0xF4FAFC, 0.8f, 0x2C5673, 0.14f), GREY = new Plate(Plate.SPECKLE, 15, 0xD5D8DC, 0x4B5468, 0.6f, 0x333A4C, 0.16f);

    /** The three parts of the story, and which battle comes when. */
    public static final int TRAY = 0, SINK = 1, BREAD = 2, PENNIES = 3, BRIDGE = 4, CALL1 = 5, CALL2 = 6, WINDOW = 7, DRAIN = 8, TABLE = 9, GATE = 10, TRAPS = 11, NIGHT_ = 12, FORK = 13, ROLL = 14, PIPE = 15, STOVE = 16, CORNERS = 17, DRIP = 18, CAMP = 19, CLIMB = 20, FLOOD = 21, LAST = 22, SHELF = 23, COUNT = 24;
    public static Level get(Story s) {
        switch (s.at) {
            case TRAY: return new Tray(); case SINK: return new Sink(); case BREAD: return new Bread(); case PENNIES: return new Pennies(); case BRIDGE: return new Bridge();
            case CALL1: return s.first == 2 ? new Bells(false) : new Springs(false); case CALL2: return s.first == 2 ? new Springs(true) : new Bells(true);
            case WINDOW: return new Window(); case DRAIN: return new Drain(); case TABLE: return new Under(); case GATE: return new Gate(); case TRAPS: return new Traps(); case NIGHT_: return new Night();
            case FORK: return s.second == 2 ? new Pins() : new Shears(); case ROLL: return new Roll(); case PIPE: return new Pipe(); case STOVE: return new Stove(); case CORNERS: return new Corners(); case DRIP: return new Drip();
            case CAMP: return new Camp(); case CLIMB: return new Climb(); case FLOOD: return new Flood(); case LAST: return new Last(); case SHELF: return new Shelf(); default: return null;
        }
    }
    /** How thick rust comes at a place: a slow rise, with a breath at the start of each part. */
    static final float[] THICK = {1, 0.8f, 1.2f, 1.3f, 1.3f, 1.3f, 1.05f, 0.85f, 1.6f, 1.4f, 1.45f, 1.35f, 1.5f, 1.1f, 1.05f, 1.3f, 1.45f, 1.25f, 1.8f, 1.5f, 1.2f, 0.9f, 0.8f, 1.0f};
    public static float thick(Story s) { return s.at < COUNT ? (1 + (THICK[s.at] - 1) * (s.hard == 0 ? 0.6f : s.hard == 1 ? 1 : 1.35f)) * few(s) * (1 - 0.2f * s.thin) : 1; }
    /** Rust comes in proportion to those who stand against it, so that nobody who lost friends stands before a wall. */
    static float few(Story s) { return s.at <= BRIDGE ? 1 : new float[]{0.25f, 0.25f, 0.4f, 0.75f, 1}[Math.min(4, s.coming())]; }
    /** What a place is called on the map before it is reached. */
    public static String name(Story s, int at) { Story c = s.copy(); c.at = at; if (at == CALL1 && s.first == 0 || at == CALL2 && s.first == 0 || at == FORK && s.second == 0) return "?"; if (c.left < 0) c.left = SHOE; return get(c).name; }
    /** For checks: the story goes on as if this battle had been won somehow. */
    public static void skip(Story s, int at) {
        s.follow += 2; if (at == TRAY) { s.join(NAIL); s.join(SHOE); } if (at == SINK) { s.join(KEY); s.join(NEEDLE); } if (at == BRIDGE) { s.left = SHOE; s.is[SHOE] = Story.RED; s.tidy(); }
        if (at == CALL1 || at == CALL2) { int w = (at == CALL1) == (s.first == 1) ? SPRING : BELL; if (s.is[w] == 0) s.join(w); } if (at == GATE && s.is[LOCK] == 0) s.is[LOCK] = Story.RED; if (at == FORK && s.second == 1 && s.is[SCISSORS] == 0) s.join(SCISSORS); if (at == FORK && s.second == 2) { s.pins = true; s.scissorsRed = true; s.is[SCISSORS] = Story.RED; }
        for (int w = 0; w < Who.COUNT; w++) if (s.comes(w)) s.fought[w]++;
    }

    /** The first tray: gathering, a chain, a ring. */
    static final class Tray extends Level {
        Tray() { super("The tray", Plate.TRAY); }
        private final Pole[] pins = new Pole[2]; Pole shoe, gap, nest, two, last; private float help; private boolean after, told;
        /** Points at the first of two who is not yet where they are needed. */
        private static void lead(Battle b, int u, float ux, float uy, int w, float wx, float wy) { Pole p = b.mine(u), q = b.mine(w); if (p != null && Field.dist(p.x, p.y, ux, uy) > 0.4f) b.show(u, ux, uy); else if (q != null && Field.dist(q.x, q.y, wx, wy) > 0.4f) b.show(w, wx, wy); else b.unshow(); }
        public void set(Battle b) {
            b.tricks = false; b.f.soft = 2.4f; b.friend(NAIL, 5, 14.2f, 0); b.f.loose(5, 11.2f, 40, 1.6f); gap = b.tack(GX + 1.65f, GY, 0); gap.steady = true; b.f.bars.add(new float[]{0.2f, GY, GX - 1.75f, GY, 1}); b.f.bars.add(new float[]{GX + 1.75f, GY, 9.8f, GY, 1}); shoe = b.f.captain(SHOE, 0, 5, 3.4f, 0); shoe.steady = true; shoe.fixed = true; b.mine(NAIL).steady = true;
        }
        static final float GX = 5, GY = 7.4f; private float iron = 6;
        public void tick(Battle b) {
            Field f = b.f; Pole n = b.mine(NAIL);
            // Nobody is lost here. Whoever has nothing left finds a little more iron.
            iron -= Field.DT; if (b.stage > 1 && iron <= 0 && (b.stage > 4 ? n.count + shoe.count + (n.lent + shoe.lent) / 2 < 48 : f.filings(0) < 12)) { iron = 10; Pole p = b.stage > 4 && shoe.count < n.count ? shoe : n; f.loose(p.x, Math.min(14.6f, p.y + 1.0f), 22, 0.8f); if (!told) { told = true; b.say(p.who, "More iron! Here!"); } }
            if (b.stage == 0) { if (b.since > 0.8f) { b.say(NAIL, "Ow. Is anyone there?"); b.next(); } }
            else if (b.stage == 1) { if (b.since > 1.5f) b.show(NAIL, 5, 11.2f); b.goal("Gather iron", -1, -1); if (f.filings(0) >= 28) { b.unshow(); b.say(SHOE, "Rust! Shut the gap! Tack to you!"); b.next(); } }
            else if (b.stage == 2) { b.goal("Shut the gap", -1, -1); if (b.since > 1.2f) b.show(NAIL, GX - 1.65f, GY + 0.15f); if (chain(b)) { b.unshow(); f.flakes(6.4f, 1.6f, 22, 1.5f); b.next(); } }
            else if (b.stage == 3) { if (b.since > 5 && b.since < 5.05f) b.say(NAIL, "Ha! They can't get past it!"); b.goal("Hold them off", -1, f.filings(1)); if (f.filings(1) == 0) { shoe.fixed = false; for (float[] q : f.bars) q[4] = 0; b.sound(Sfx.GATE); f.around(shoe, 42); b.say(SHOE, "Ha! Good old Nail!"); b.next(); }
                // Nobody left to come close: they come to him.
                if (b.since > 14) for (int i = 0; i < f.n; i++) if (f.side[i] == 1) f.life[i] -= 0.02f; }
            else if (b.stage == 4) { if (b.since > 2.4f) { gap.gone = true; nest = b.nest(7.2f, 3.0f, 24, 1.6f, 99); pins[0] = b.tack(8.5f, 1.7f, 0); pins[1] = b.tack(5.9f, 1.7f, 0); pins[0].steady = pins[1].steady = true; f.loose(5.4f, 5.4f, 14, 0.9f); b.say(SHOE, "Go round it! Shut it in!"); b.next(); } }
            else if (b.stage == 5) { b.goal("Close a ring", 12, 1); if (b.since > 1.5f) lead(b, SHOE, 7.2f, 4.4f, NAIL, 3.35f, 7.3f); if (nest.gone) { for (Pole p : pins) p.gone = true; b.unshow(); b.say(NAIL, "They shine again. All ours!"); f.around(n, Math.max(0, 14 - n.count)); two = b.nest(2.4f, 6.2f, 14, 1.2f, 14); b.tack(1.2f, 5.2f, 0).steady = true; last = b.nest(6.5f, 13.2f, 12, 1.3f, 14); b.tack(5.0f, 14.2f, 0).steady = true; help = b.clock + 14; b.next(); } }
            else if (b.stage == 6) {
                b.goal("Clean the tray", 12, b.nests()); if (b.since > 3 && b.since < 3.05f) b.say(SHOE, "You that side, me this side!");
                if (two.gone && !after) { after = true; help = b.clock + 12; }
                if (b.clock < help) b.unshow(); else if (!two.gone) lead(b, SHOE, 4.0f, 5.6f, NAIL, 2.1f, 7.9f); else if (!last.gone) lead(b, SHOE, 6.5f, 11.7f, NAIL, 7.8f, 14.0f); else b.unshow();
                if (b.nests() == 0) for (int i = 0; i < f.n; i++) if (f.side[i] == 1) f.life[i] -= 0.01f;
                if (b.nests() == 0 && f.filings(1) < 3) { b.unshow(); b.say(SHOE, "Come. The others are at the sink."); b.next(); } }
            else if (b.quiet()) b.win();
        }
        static boolean chain(Battle b) { for (int i = 0; i < b.f.links.size(); i++) if (b.f.links.get(i).side == 0 && b.f.links.get(i).whole) return true; return false; }
        public void after(Battle b, Story s) { s.join(NAIL); s.join(SHOE); }
    }

    /** Four together: tins, tacks and tricks. */
    static final class Sink extends Level {
        Sink() { super("The sink", MINT); }
        public void set(Battle b) {
            b.tricks = false; b.friend(NAIL, 3.6f, 14.8f, 34); b.friend(SHOE, 6.4f, 14.8f, 40); b.tin(5, 11.6f, 2); b.tin(8.4f, 6.0f, 2);
            Pole k = b.friend(KEY, 2.0f, 7.0f, 26), n = b.friend(NEEDLE, 3.9f, 6.2f, 22); k.dear = n.dear = true; b.dear(NAIL); b.dear(SHOE); b.nest(2.4f, 2.4f, 14, 1.4f, 15); b.nest(7.4f, 2.6f, 14, 1.4f, 15); b.f.loose(2.2f, 12.0f, 16, 1.0f);
            for (Pole p : b.f.poles) if (p.captain()) p.steady = true;
        }
        public void tick(Battle b) {
            if (b.clock > 25 && b.clock < 25.1f) for (Pole p : b.f.poles) p.steady = false;
            more(b, 0, SHOE, "They come up the drain!", new float[]{1.8f, 13.2f}, new float[]{8.2f, 12.2f});
            b.goal("Clean the sink", 12, b.nests());
            if (b.stage == 0 && b.since > 1) { b.say(KEY, "Nail! We thought you were gone."); b.say(NEEDLE, "Talk later. Rust now."); b.next(); }
            else if (b.stage == 1 && b.quiet()) { b.say(SHOE, "A tin! Pins to fill our ranks."); b.show(NAIL, 5, 12.9f); b.next(); }
            else if (b.stage == 2 && (b.f.count(Pole.TIN, 0) > 0 || b.since > 22)) { b.unshow(); b.next(); }
            else if (b.stage == 3 && b.since > 2 && b.mine(NAIL) != null && b.f.canTrick(b.mine(NAIL))) { b.tricks = true; b.say(NAIL, "I can drop tacks. Tap me."); b.showTap(NAIL); b.next(); }
            else if (b.stage == 4 && (b.f.count(Pole.TACK, 0) > 0 || b.since > 14)) { b.unshow(); b.next(); }
            else if (b.stage == 5 && b.nests() <= 1) { b.say(NEEDLE, "Not bad, for a bent one."); b.next(); }
            if (b.nests() == 0 && b.reds() == 0 && b.f.filings(1) < 4) { if (b.stage < 9) { b.to(9); b.say(KEY, "Listen. Water."); } else if (b.quiet()) b.win(); }
        }
        public void after(Battle b, Story s) { s.join(KEY); s.join(NEEDLE); }
    }


    /** The team, side by side near the lower rim. */
    static void band(Battle b, float x, float y, float gap) {
        int n = 0, i = 0; for (int w = 0; w < Who.COUNT; w++) if (b.st.comes(w)) n++;
        for (int w = 0; w < Who.COUNT; w++) if (b.st.comes(w)) { b.friend(w, x + (i - (n - 1) / 2f) * gap, y + (i % 2) * 0.4f, b.st.start(w)); i++; }
    }
    /** After a battle: whoever is still rusty stays so, whoever was won over is a friend. */
    static void settle(Battle b, Story s) { for (Pole p : b.f.poles) if (p.captain()) { if (p.side == 0) { if (s.is[p.who] != Story.FRIEND) s.join(p.who); } else if (s.is[p.who] == Story.FRIEND) s.is[p.who] = Story.RED; } }
    static final String[] THANKS = {"", "I remember now. All of it.", "Ha! I was asleep!", "Took you long enough.", "Thank you, dear.", "You came! You came!", "We were stuck. I was stuck.", "I am open."};
    static final String[] BREAKS = {"", "Nail... why?", "I only wanted... to be warm.", "So that's you.", "Oh, dear...", "But I'm small...", "Snip.", "Shut. For good."};
    static String on(int who) { return Who.NAME[who]; }

    /** Water behind, bars ahead, and a pedal that somebody has to stand on. */
    static final class Bridge extends Level {
        Bridge() { super("The bridge", PAN); h = 25; }
        static final float PX = 1.9f, PY = 17.2f, BAR = 7.6f; int holder = -1; float rise, wave, chat; boolean light;
        public void set(Battle b) {
            Field f = b.f; f.soft = 1.6f; int[] w = {NAIL, KEY, SHOE, NEEDLE}; for (int i = 0; i < 4; i++) { Pole p = b.friend(w[i], 2.6f + i * 1.6f, 22.0f + (i % 2) * 0.5f, b.st.start(w[i])); p.steady = true; }
            for (int y = 0; y < f.ch; y++) for (int x = 0; x < f.cw; x++) { float px = (x + 0.5f) / Field.CELL, py = (y + 0.5f) / Field.CELL, in = Math.min(py - 6.6f, 15.6f - py), side = Math.abs(px - 5) - 1.6f, v = Math.min(in, side) * 0.8f + 0.5f; f.water[y * f.cw + x] = Math.max(0, Math.min(1, v)); }
            f.bars.add(new float[]{3.1f, BAR, 6.9f, BAR, 1}); b.spots.add(new float[]{PX, PY, 0.75f, 0}); b.nest(6.8f, 18.0f, 18, 1.1f, 16); b.nest(5, 13.2f, 16, 1.2f, 16); b.nest(5, 10.0f, 16, 1.2f, 16); b.nest(3.0f, 3.2f, 16, 1.2f, 16); b.nest(7.2f, 2.8f, 16, 1.2f, 16); b.tin(8.2f, 20.6f, 2);
        }
        public void tick(Battle b) {
            Field f = b.f; float[] bar = f.bars.get(0);
            if (b.stage == 0 && b.since > 0.7f) { b.say(KEY, "Over the bridge! Hurry!"); b.next(); }
            if (b.stage == 1 && b.since > 3.5f) { b.say(NEEDLE, "Bars at the far end. Try the pedal."); b.next(); }
            // The water climbs, and the rust with it.
            rise += Field.DT * 0.035f; float edge = 25.4f - rise; if (edge > 19.4f && f.ticks % 10 == 0) for (int y = 0; y < f.ch; y++) for (int x = 0; x < f.cw; x++) { float py = (y + 0.5f) / Field.CELL; if (py > edge - 1) f.water[y * f.cw + x] = Math.max(f.water[y * f.cw + x], Math.min(1, (py - edge) * 0.8f + 0.5f)); }
            wave -= Field.DT; if (wave <= 0 && b.stage < 4 && f.filings(1) < 200) { wave = 9; int k = 10 + Math.min(14, (int) (b.clock / 8)); f.flakes(1.4f, 24.2f, k / 2, 0.9f); f.flakes(8.6f, 24.2f, k - k / 2, 0.9f); }
            Pole on = null; for (Pole p : f.poles) if (p.captain() && Field.dist(p.x, p.y, PX, PY) < 0.85f && (on == null || on.who == NAIL)) on = p;
            boolean open = on != null && on.who != NAIL; b.spots.get(0)[3] = open ? 1 : on != null ? 0.4f : 0;
            if (on != null && on.who == NAIL && !light) { light = true; b.say(NAIL, "I'm too light for it!"); }
            if (bar[4] == 1 == open) { bar[4] = open ? 0 : 1; b.sound(Sfx.GATE); if (open && holder != on.who) { if (holder < 0) { f.flakes(0.9f, 14.2f, 18, 0.7f); f.flakes(1.2f, 20.6f, 18, 0.9f); } holder = on.who; b.say(holder, holder == SHOE ? "Heavy enough! Go!" : holder == KEY ? "It opens! Go, go!" : "Got it. Move!"); } else if (!open && holder >= 0 && chat < b.clock) { chat = b.clock + 8; b.say(holder, "It shuts when I step off!"); } }
            int over = 0; for (Pole p : f.poles) if (p.captain() && p.y < BAR - 0.6f) over++;
            int far = 0; for (Pole p : f.poles) if (p.kind == Pole.NEST && p.y < BAR) far++;
            b.goal(holder < 0 ? "Open the bars" : "Clear the far side", holder < 0 ? -1 : 12, holder < 0 ? -1 : far); if (holder >= 0 && over < 3) b.bar("Get across", 0, over / 3f);
            if (b.stage >= 2 && b.stage < 4 && over >= 3 && far == 0 && open) { b.hush(); int h = on.who; holder = h; b.tell(h, "That's everyone. Go on."); b.tell(NAIL, "Not without you!"); b.tell(h, h == KEY ? "Somebody has to hold it, Nail." : h == SHOE ? "Ha. My luck held long enough." : "Don't be soft. Go."); b.tell(NAIL, "We'll come back. I promise."); b.to(4); }
            if (b.stage == 4 && b.quiet()) { b.praise = "Three got across, because one stayed."; b.win(); }
        }
        public void after(Battle b, Story s) { if (holder < 0) holder = SHOE; s.left = holder; s.is[holder] = Story.RED; s.tidy(); s.follow = 20; }
    }

    /** Spring in the middle of three nests. */
    static final class Springs extends Level {
        final boolean late; Pole who; boolean more;
        Springs(boolean late) { super("The sewing box", GREY); this.late = late; }
        public void set(Battle b) {
            band(b, 5, 14.6f, 1.6f); b.nest(2.3f, 5.6f, 14, 1.4f, 15); b.nest(7.7f, 5.6f, 14, 1.4f, 15); b.nest(5, 3.0f, 14, 1.4f, 15); b.f.puddle(1.6f, 9.6f, 0.9f, 0.7f); b.f.puddle(8.5f, 10.4f, 0.8f, 0.9f); b.tin(3.4f, 11.4f, 2);
            if (late) { who = b.f.captain(SPRING, 1, 5, 7.4f, 55); b.nest(5.2f, 10.4f, 12, 1.5f, 15); } else who = b.friend(SPRING, 5, 7.2f, 46);
        }
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.8f) { b.say(SPRING, late ? "I waited. You went to her first." : "Help! They're all around me!"); if (late) b.say(NAIL, "Shut her in. Don't break her!"); else b.say(SHOE, "Hold on, little one!"); b.next(); }
            else if (b.stage == 1 && !late && b.clock > 14 && who.side == 0) { b.say(SPRING, "Tap me! I can jump on them!"); b.next(); }
            if (!more && b.clock > 12 && b.nests() <= 1 && !(who.side == 1 && !who.gone)) { more = true; b.nest(2.0f, 12.4f, 18, 1.2f, 16); b.nest(8.0f, 12.4f, 18, 1.2f, 16); b.nest(5, 14.6f, 16, 1.2f, 16); b.f.flakes(5, 15.6f, 18, 2.2f); b.sound(Sfx.WARN); b.say(who.side == 0 && !who.gone ? SPRING : NAIL, "More! Behind us!"); }
            b.goal(who.side == 1 && !who.gone ? "Win Spring back" : "Clean up the rust", who.side == 1 && !who.gone ? SPRING : 12, who.side == 1 && !who.gone ? 1 : b.nests()); over(b);
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }
    static void over(Battle b) {
        // Rust lets go of the tins once nothing feeds it: no hunt for the last splinters.
        if (b.nests() == 0 && b.reds() == 0 && b.f.beasts() == 0) { for (int i = 0; i < b.f.n; i++) if (b.f.side[i] == 1) b.f.life[i] -= 0.006f; if ((b.letGo += Field.DT) > 6) for (Pole p : b.f.poles) if (p.kind == Pole.TIN && p.side == 1) { p.side = 2; p.count = 0; b.letGo = 4.5f; break; } } else b.letGo = 0;
        if (b.nests() == 0 && b.reds() == 0 && b.f.beasts() == 0 && b.f.filings(1) < 5) { if (b.stage < 90) { b.to(90); } else if (b.quiet() && b.since > 0.8f) b.win(); } }
    static void turned(Battle b, float[] e) {
        int w = (int) e[3];
        if (e[0] == Field.CLEANED) { b.st.rang |= 1 << w; b.say(w, THANKS[w]); }
        else if (e[0] == Field.BROKEN) { b.st.broke++; b.st.is[w] = Story.BROKEN; if (b.mine(NAIL) != null) b.say(NAIL, "..." + on(w) + "."); for (int i = 1; i < Who.COUNT; i++) if (b.mine(i) != null) { b.say(i, i == SHOE ? "Was there no other way?" : i == BELL ? "Oh, Nail." : i == SPRING ? "You broke " + on(w) + "..." : i == NEEDLE ? "That can't be mended." : "We could have closed a ring."); break; } }
        else if (e[0] == Field.RUSTED && b.st.is[w] == Story.FRIEND) { int say = b.mine(NAIL) != null ? NAIL : b.any(); if (say != w && b.mine(say) != null) b.say(say, "Hold on, " + on(w) + "! We'll ring you!"); }
    }

    /** Bell and her tin, attacked from every side. */
    static final class Bells extends Level {
        final boolean late; Pole who, tin; int wave; float wait = 5;
        Bells(boolean late) { super("The front door", BLUE); this.late = late; }
        public void set(Battle b) {
            if (late) { band(b, 5, 14.6f, 1.6f); who = b.f.captain(BELL, 1, 5, 6.4f, 62); tin = b.tin(5, 4.6f, 1); b.nest(2.0f, 6.8f, 16, 1.3f, 16); b.nest(8.0f, 6.8f, 16, 1.3f, 16); b.nest(5, 9.8f, 12, 1.5f, 15); b.tin(8.4f, 11.8f, 2); }
            else { band(b, 5, 11.0f, 1.6f); who = b.friend(BELL, 5, 8.0f, 36); tin = b.tin(5, 6.6f, 0); b.f.loose(1.8f, 8, 14, 0.9f); b.f.loose(8.2f, 8, 14, 0.9f); }
        }
        static final float[][] FROM = {{1.2f, 1.2f}, {8.8f, 15.4f}, {8.8f, 1.2f}, {1.2f, 15.4f}, {5, 0.8f}, {5, 15.8f}, {1, 8}, {9, 8}};
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.8f) { b.say(BELL, late ? "I rang and rang. Nobody came." : "Good evening, dears. More are coming."); b.next(); }
            else if (b.stage == 1 && !late && b.clock > 12) { b.say(BELL, "Tap me when it gets crowded."); b.showTap(BELL); b.next(); }
            else if (b.stage == 2 && b.since > 7) { b.unshow(); b.next(); }
            if (late) { b.goal(who.side == 1 && !who.gone ? "Win Bell back" : "Clean up the rust", who.side == 1 && !who.gone ? BELL : 12, who.side == 1 && !who.gone ? 1 : b.nests()); over(b); return; }
            int all = 7; b.goal("Hold the door", 200, all - wave); wait -= Field.DT;
            if (wave < all && (wait <= 0 || b.f.filings(1) < 3 && wait < 9)) { int k = 14 + wave * 5; float[] p = FROM[wave % 8], q = FROM[(wave + 1) % 8]; b.f.flakes(p[0], p[1], k, 1.4f); if (wave > 1) b.f.flakes(q[0], q[1], k * 2 / 3, 1.2f); if (wave == 4) { Pole n = b.nest(2.2f, 3.4f, 16, 1.4f, 16); n.fixed = false; } wave++; wait = 15; }
            if (wave >= all) over(b);
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** Eight bottle caps have to get past the drain. */
    static final class Drain extends Level {
        Drain() { super("The drain", GREEN); }
        int sent, saved, lost; float wait = 7;
        public void set(Battle b) {
            band(b, 5, 13.0f, 1.6f); Field f = b.f; f.puddle(5, 8.2f, 1.7f, 1.2f); f.puddle(1.0f, 5.2f, 0.9f, 0.7f); b.nest(8.4f, 4.4f, 22, 1.1f, 17); b.nest(1.7f, 8.4f, 22, 1.1f, 17); b.nest(8.2f, 11.2f, 16, 1.3f, 16); b.tin(5, 4.4f, 2);
        }
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.6f) { b.say(NAIL, "Bottle caps! They can't fight."); b.say(b.any(), "Then we walk beside them."); b.next(); }
            wait -= Field.DT; if (sent < 8 && wait <= 0) { boolean left = sent / 2 % 2 == 0; for (int i = 0; i < 2; i++) { Pole p = b.f.pole(Pole.SMALL, 0, 0, 4.4f + i * 1.1f, 15.7f); float x = left ? 2.7f : 7.3f; p.go(5 + (i - 0.5f) * 0.6f, 12.6f); p.add(x + i * 0.5f - 0.25f, 9.8f); p.add(x + i * 0.5f - 0.25f, 6.8f); p.add(5 + (i - 0.5f) * 0.7f, 2.6f + i * 0.2f); p.add(5, 0.7f); sent++; } wait = 15; if (sent == 4) b.say(b.any(), "The other way round now!"); }
            b.goal("Bring them over", 111, 8 - saved - lost);
            if (saved + lost == 8) { if (b.stage < 90) { if (saved < 3) { b.lose(saved == 0 ? "No cap got across." : "Only " + (saved == 1 ? "one cap" : "two caps") + " got across.", "Keep a chain between them and the rust."); return; } b.to(90); b.say(NAIL, saved == 8 ? "All eight!" : saved + " made it."); } else if (b.quiet()) b.win(); }
        }
        public void news(Battle b, float[] e) { if (e[0] == Field.CAPHOME) saved++; else if (e[0] == Field.CAPLOST) { lost++; if (lost == 1) b.say(NAIL, "No! Stay close to them!"); } else turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.caps = saved; s.follow += 2; }
    }

    /** Lock keeps a gate of chains. Those who know who he waits for find another way in. */
    static final class Gate extends Level {
        Gate() { super("The gate", RED); }
        Pole lock, key; boolean met; int wave; float wait = 3;
        public void set(Battle b) {
            band(b, 5, 14.4f, 1.6f); float y = 7.0f; b.tack(0.9f, y, 1); b.tack(3.6f, y, 1); b.tack(6.4f, y, 1); b.tack(9.1f, y, 1); Pole m = b.nest(2.2f, 4.9f, 26, 1.0f, 99), n = b.nest(7.8f, 4.9f, 26, 1.0f, 99); m.fixed = n.fixed = true;
            lock = b.f.captain(LOCK, 1, 5, 4.6f, 60); lock.fixed = true; b.nest(5, 1.8f, 14, 1.3f, 17); b.tin(2.0f, 11.6f, 2); b.tin(8.0f, 11.6f, 2);
            if (b.st.left == KEY) { key = b.f.captain(KEY, 1, 5, 8.6f, 46); key.shy = true; }
        }
        public void tick(Battle b) {
            Pole mine = b.mine(KEY);
            if (b.stage == 0 && b.since > 0.8f) { b.say(LOCK, "Shut. I keep it shut."); if (mine != null) b.say(KEY, "That's Lock! Take me to him."); else if (key != null) { b.say(KEY, "Nobody passes. Not even you, Nail."); } else b.say(b.any(), "He's waiting for somebody."); b.next(); }
            if (mine != null && !met && lock.side == 1 && !lock.gone && Field.dist(mine, lock) < 3.0f) { met = true; b.hush(); b.tell(KEY, "Lock. It's me."); b.tell(LOCK, "...Key?"); b.tell(KEY, "You can open now."); b.to(50); }
            if (b.stage == 50 && !b.holds()) { b.f.turnOver(lock, 0); lock.fixed = false; b.f.around(lock, 40); for (Pole p : b.f.poles) if (p.side == 1 && p.kind == Pole.TACK) b.f.turnOver(p, 0); b.to(51); }
            boolean todo = lock.side == 1 && !lock.gone; if (todo && b.clock > 45 || b.f.count(Pole.TACK, 1) < 3) lock.fixed = false;
            b.goal(todo ? mine != null ? "Take Key to Lock" : "Open the gate" : wave < 5 ? "Hold the gate" : "Clean up the rust", todo ? LOCK : 12, todo ? 1 : wave < 5 ? 5 - wave : b.nests());
            // Once it is open, it has to be held against what comes behind.
            if (!todo && b.nests() <= 1 && wave < 5) { wait -= Field.DT; if (wait <= 0 || b.f.filings(1) < 3 && wait < 7) { if (wave == 0) b.say(lock.gone ? NAIL : LOCK, lock.gone ? "They followed us!" : "They followed you. I shut. Tap me."); b.f.flakes(2.4f, 15.6f, 16 + wave * 5, 1.4f); b.f.flakes(7.6f, 15.6f, 16 + wave * 5, 1.4f); if (wave == 2) b.f.lump(5, 15.6f); if (wave == 4) { b.f.lump(2, 15.6f); b.f.lump(8, 15.6f); } wave++; wait = 14; } }
            if (!todo && wave >= 5 && b.f.beasts() == 0) over(b);
        }
        public void news(Battle b, float[] e) { if (e[0] == Field.FLED) b.say(NAIL, "Key! Wait!"); else if (!(e[0] == Field.CLEANED && met)) turned(b, e); else b.st.rang |= 1 << (int) e[3]; }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** The one who was left behind comes at night. */
    static final class Night extends Level {
        Night() { super("Lights out", NIGHT); }
        Pole boss; int wave; float wait = 14; boolean spoke;
        public void set(Battle b) { band(b, 5, 9.6f, 1.6f); b.tin(5, 11.8f, 0); b.f.loose(2, 12.6f, 16, 1); b.f.loose(8, 6.6f, 16, 1); b.f.puddle(1.2f, 6.8f, 0.9f, 1.1f); b.f.puddle(8.8f, 11.2f, 0.9f, 1.0f); }
        public void tick(Battle b) {
            Field f = b.f; int L = b.st.left;
            if (b.stage == 0 && b.since > 1) { b.say(b.any(), "It's too quiet."); b.next(); }
            else if (b.stage == 1 && b.since > 3) { f.flakes(1, 1.2f, 16, 1.2f); f.flakes(9, 1.2f, 16, 1.2f); f.flakes(5, 16, 14, 1.3f); b.next(); }
            else if (b.stage == 2 && b.since > 13) { boss = f.captain(L, 1, 5, 1.6f, Who.HOLD[L]); boss.shy = true; b.nest(1.9f, 3.2f, 16, 1.2f, 16); b.nest(8.1f, 3.2f, 16, 1.2f, 16); b.next(); }
            else if (b.stage == 3 && b.since > 0.6f) { b.hush(); b.tell(L, "Hello, Nail."); b.tell(NAIL, on(L) + "! We looked for you!"); b.tell(L, "Did you tell them why the shelf fell?"); b.next(); }
            else if (b.stage == 4 && b.since > 30 && !spoke) { spoke = true; b.say(L, L == SHOE ? "It's warm in the rust. Come." : L == KEY ? "I held it. Who holds me?" : "You said you'd come back."); }
            if (boss != null && !boss.gone) { wait -= Field.DT; if (wait <= 0) { wait = 17; float x = wave++ % 2 == 0 ? 1.2f : 8.8f; f.flakes(x, 15.6f, 14, 1.2f); } }
            if (b.stage >= 5) more(b, 0, NEEDLE, "They're not finished.", new float[]{2, 13.2f}, new float[]{8, 13.2f}, new float[]{5, 4.0f});
            b.goal(boss == null ? "Stay together" : !boss.gone ? "Drive off " + on(L) : "Clean up the rust", boss == null ? -1 : !boss.gone ? L : 12, boss == null ? -1 : !boss.gone ? 1 : b.nests());
            if (b.stage == 5 && b.nests() == 0 && b.reds() == 0 && f.filings(1) < 5) {
                b.hush(); b.tell(NAIL, "The shelf hung on me. I bent."); int w = leaver(b.st);
                if (w >= 0) { b.tell(w, "And you broke one of us."); b.tell(w, "I can't walk with you."); } else { b.tell(b.any(), "Everybody bends, Nail."); } b.next(); }
            if (b.stage == 6 && b.quiet()) b.win();
        }
        static int leaver(Story s) { if (s.broke == 0) return -1; for (int w : new int[]{SPRING, BELL, LOCK, NEEDLE, KEY, SHOE}) if (s.friend(w)) return w; return -1; }
        public void news(Battle b, float[] e) { if (e[0] == Field.FLED) { b.hush(); b.say((int) e[3], "Not yet. Not by you."); if (b.stage < 5) b.to(5); } else turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); int w = leaver(s); if (w >= 0) { s.is[w] = Story.AWAY; s.tidy(); } s.follow += 3; }
    }

    /** Scissors in a net of chains. */
    static final class Shears extends Level {
        Shears() { super("The toolbox", BLUE); h = 22; }
        Pole who; boolean more;
        public void set(Battle b) {
            band(b, 5, 21.2f, 1.6f); who = b.friend(SCISSORS, 5, 12.8f, 40); float[][] n = {{2.4f, 11.0f}, {5, 9.6f}, {7.6f, 11.0f}, {7.6f, 14.3f}, {2.4f, 14.3f}, {2.2f, 6.6f}, {5, 4.8f}, {7.8f, 6.6f}}; for (float[] q : n) { Pole p = b.nest(q[0], q[1], q[1] > 9 ? 17 : 22, 1.1f, 99); p.fixed = true; } b.nest(5, 16.8f, 14, 1.2f, 16); b.tin(1.8f, 18.2f, 2); b.tin(8.4f, 9.4f, 2); who.steady = true; b.f.puddle(8.8f, 17.6f, 0.8f, 0.9f);
        }
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.8f) { b.say(SCISSORS, "They tied us in! / Tied ME in."); b.next(); } else if (b.stage == 1 && b.quiet()) { b.say(SCISSORS, "We cut chains. Watch."); b.show(SCISSORS, 5, 15.2f); b.next(); } else if (b.stage == 2 && b.since > 8) { b.unshow(); who.steady = false; b.next(); }
            if (!more && b.nests() < 5) { more = true; b.f.lump(2, 1.2f); b.f.lump(8, 1.2f); b.f.flakes(5, 1.2f, 24, 2.4f); b.sound(Sfx.WARN); }
            b.goal("Clean the toolbox", 12, b.nests()); if (b.f.beasts() == 0) over(b);
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.pins = false; s.follow += 4; }
    }

    /** Three tins full of pins, and rust from three sides. */
    static final class Pins extends Level {
        Pins() { super("The pin tins", Plate.TRAY); }
        int wave; float wait = 8;
        public void set(Battle b) { band(b, 5, 12.0f, 1.6f); b.tin(2.4f, 6.4f, 0); b.tin(7.6f, 6.4f, 0); b.tin(5, 9.6f, 0); b.nest(5, 2.4f, 16, 1.1f, 17); }
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.8f) { b.say(NAIL, "Three tins, all full of pins."); b.say(b.any(), "Hold them together. One chain."); b.next(); }
            int all = 8; wait -= Field.DT; if (wave < all && (wait <= 0 || b.f.filings(1) < 3 && wait < 9)) { int k = 16 + wave * 6; float[][] from = {{1, 1.2f}, {9, 1.2f}, {0.9f, 15.4f}, {9.1f, 15.4f}}; float[] p = from[wave % 4], q = from[(wave + 2) % 4]; b.f.flakes(p[0], p[1], k, 1.4f); if (wave > 1) b.f.flakes(q[0], q[1], k * 2 / 3, 1.2f); if (wave == 3) b.nest(1.8f, 10.4f, 14, 1.3f, 16); if (wave == 5) b.nest(8.2f, 10.4f, 14, 1.3f, 16); wave++; wait = 15; }
            int have = b.f.count(Pole.TIN, 0); b.goal("Save the pins", 9, wave >= all ? 0 : Math.min(3, have)); if (have == 0) b.lose("All the pins have rusted.", "Join the tins with chains."); if (wave >= all) over(b);
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.pins = true; s.is[SCISSORS] = Story.RED; s.scissorsRed = true; s.follow += 11; }
    }

    /** Three burners that have to be held at once. */
    static final class Stove extends Level {
        Stove() { super("The stove", Plate.STOVE); }
        float heat, wait = 12; int n; Pole foe; boolean lit;
        static final float[][] AT = {{2.6f, 5.0f}, {7.4f, 5.0f}, {5, 9.4f}};
        public void set(Battle b) { band(b, 5, 14.6f, 1.6f); for (float[] q : AT) b.spots.add(new float[]{q[0], q[1], 1.0f, 0}); b.nest(5, 2.2f, 18, 1.1f, 17); b.nest(1.5f, 8.6f, 16, 1.2f, 16); b.nest(8.5f, 8.6f, 16, 1.2f, 16); b.nest(5, 6.6f, 16, 1.2f, 16); b.tin(8.2f, 12.6f, 2); b.tin(1.8f, 12.6f, 2); if (b.st.pins) b.tin(5, 12.4f, 0); if (b.st.scissorsRed && b.st.is[SCISSORS] == Story.RED) foe = b.f.captain(SCISSORS, 1, 5, 3.6f, 50); }
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.8f) { b.say(b.any(), "The stove! Light all three rings."); if (foe != null) b.say(SCISSORS, "You left us. We noticed. / I noticed."); b.next(); }
            int on = 0; for (int i = 0; i < 3; i++) { boolean held = false; for (Pole p : b.f.poles) if (p.side == 0 && (p.captain() || p.kind == Pole.TACK) && Field.dist(p.x, p.y, AT[i][0], AT[i][1]) < 1.0f) held = true; if (held) on++; b.spots.get(i)[3] = lit || held ? 1 : 0; }
            wait -= Field.DT; if (!lit && wait <= 0) { wait = 11; float x = n++ % 2 == 0 ? 1.0f : 9.0f; b.f.flakes(x, n % 3 == 0 ? 15.4f : 1.2f, 16 + n * 3, 1.2f); if (n == 2 || n == 6) { b.f.magnet(10 - x, 1.4f); if (n == 2) b.say(b.any(), "A magnet! It plucks us bare. Ring it!"); } if (n % 4 == 0) b.f.lump(10 - x, 1.2f); }
            if (!lit) { heat = on == 3 ? Math.min(1, heat + Field.DT / 24) : Math.max(0, heat - Field.DT / 40); b.bar(on == 3 ? "Hold them!" : "Stand on all three", 1, heat); if (heat >= 1) { lit = true; b.sound(Sfx.WON); b.to(60); b.say(NAIL, "Warm! It's warm!"); b.praise = "You held all three, and the heat dried them out."; } }
            else { b.goal("Dry them out", 12, b.nests()); for (int i = 0; i < b.f.n; i++) if (b.f.side[i] == 1) b.f.life[i] -= Field.DT * 0.35f; for (Pole p : b.f.poles) if (p.kind == Pole.NEST) { p.health -= Field.DT * 0.07f; p.make = 0; if (p.health <= 0) { p.gone = true; b.f.news.add(new float[]{Field.NESTGONE, p.x, p.y, 0}); } }
                // The heat dries whatever crept up here, and the tins as well.
                    else if (p.side == 1 && (p.kind == Pole.MAGNET || p.kind == Pole.LUMP || p.kind == Pole.HOPPER) && b.since > 3) { p.gone = true; b.f.news.add(new float[]{Field.NESTGONE, p.x, p.y, 0}); } else if (p.side == 1 && p.kind == Pole.TIN && b.since > 5) p.side = 2; over(b); }
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** The roof drips: every drop brings a nest. */
    static final class Drip extends Level {
        Drip() { super("Under the hole", GREY); }
        int drops; float wait = 6; float[] next; static final float[][] AT = {{2.4f, 4.6f}, {7.6f, 9.0f}, {5.0f, 3.2f}, {2.2f, 9.4f}, {7.8f, 4.8f}, {5.0f, 13.6f}, {2.6f, 6.8f}, {7.4f, 12.6f}, {5.0f, 5.4f}, {2.4f, 12.4f}};
        public void set(Battle b) { band(b, 5, 9.6f, 1.6f); b.tin(5, 7.6f, 0); if (b.st.pins) b.tin(5, 11.4f, 0); int w = foe(b.st); if (w >= 0) { b.f.captain(w, 1, 5, 1.6f, 60); } }
        static int foe(Story s) { for (int w : new int[]{SCISSORS, SPRING, BELL, LOCK, KEY, SHOE, NEEDLE}) if (s.is[w] == Story.RED && w != s.left) return w; return -1; }
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.8f) { b.say(NAIL, "That's the hole. Up there."); b.say(b.any(), "Drops! Watch the marks."); b.next(); }
            wait -= Field.DT; if (drops < 10 && next == null && wait < 3) { float[] q = AT[drops]; next = new float[]{q[0], q[1], 0.9f, 0}; b.spots.add(next); }
            if (next != null) { next[3] = 1 - Math.max(0, wait) / 3; if (wait <= 0) { float x = next[0], y = next[1]; b.spots.clear(); next = null; b.f.puddle(x, y - 0.1f, 0.42f, 0.36f); boolean caught = false; for (Link2 l : ends(b)) if (l.off(x, y) < 0.7f) caught = true; b.splash(x, y); if (!caught) b.nest(x + 0.9f, y + 0.5f, 12, 1.3f, 15); else b.say(NAIL, "Caught it!"); for (Pole p : b.f.poles) if (p.captain() && Field.dist(p.x, p.y, x, y) < 0.9f) p.stun = 1.2f; drops++; wait = drops < 4 ? 13 : 11; } }
            b.goal(drops < 10 ? "Hold out" : "Clean up the rust", drops < 10 ? 200 : 12, drops < 10 ? 10 - drops : b.nests()); if (drops >= 10) over(b);
        }
        static final class Link2 { float ax, ay, bx, by; float off(float x, float y) { float dx = bx - ax, dy = by - ay, t = Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy + 0.01f))); return Field.dist(x, y, ax + dx * t, ay + dy * t); } }
        static java.util.ArrayList<Link2> ends(Battle b) { java.util.ArrayList<Link2> r = new java.util.ArrayList<Link2>(); for (nail.sim.Link l : b.f.links) if (l.side == 0 && l.whole) { Link2 q = new Link2(); q.ax = l.a.x; q.ay = l.a.y; q.bx = l.b.x; q.by = l.b.y; r.add(q); } return r; }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** Everybody who was saved, lost or left meets here. */
    static final class Shelf extends Level {
        Shelf() { super("The fallen shelf", Plate.TRAY); h = 27; }
        Pole boss; int help, wave; float wait = 22, fall = 6; boolean back, came;
        public void set(Battle b) {
            Story s = b.st; band(b, 5, 25, 1.6f); if (s.pins) { b.tin(2.4f, 22.6f, 0); b.tin(7.6f, 22.6f, 0); } else b.tin(5, 22.0f, 2); b.tin(1.8f, 14.0f, 2); b.tin(8.2f, 9.6f, 2);
            b.nest(2.4f, 18.6f, 20, 1.1f, 17); b.nest(7.6f, 18.6f, 20, 1.1f, 17); b.nest(5, 14.8f, 20, 1.1f, 17); b.nest(2.2f, 8.4f, 20, 1.1f, 18); b.nest(7.8f, 5.4f, 20, 1.1f, 18); b.f.puddle(8.6f, 14.4f, 1.0f, 0.8f); b.f.puddle(4.6f, 10.8f, 1.1f, 0.7f);
            lost(b);
        }
        /** Those who rusted on the way come one after another. */
        private int seen; private boolean lost(Battle b) { for (int w = 1; w < Who.COUNT; w++) if (b.st.is[w] == Story.RED && w != b.st.left && (seen >> w & 1) == 0 && b.f.captain(w) == null) { b.f.captain(w, 1, seen == 0 ? 2.8f : 7.2f, seen == 0 ? 12.6f : 4, 24 + 4 * b.st.coming()); seen |= 1 << w; return true; } return false; }
        public void tick(Battle b) {
            Story s = b.st; int L = s.left; Field f = b.f;
            if (b.stage == 0 && b.since > 0.8f) { b.say(NAIL, on(L) + "! We're coming!"); b.next(); }
            if (b.stage == 1 && b.nests() <= 2 && b.reds() == 0 && !lost(b)) { boss = f.captain(L, 1, 5, 3.0f, Who.HOLD[L]); f.flakes(5, 5.0f, 24, 2.0f); b.see(6); b.tell(L, "You brought friends this time."); b.tell(NAIL, "I came to get you, " + on(L) + "."); b.next(); }
            wait -= Field.DT;
            if (b.stage >= 1 && wait <= 0 && help < s.caps / 2) { wait = 9; help++; for (int i = 0; i < 2; i++) { Pole p = f.pole(Pole.SMALL, 0, 0, 4.3f + i * 1.4f, 26.3f); p.go(4.3f + i * 1.4f, 21.4f); } if (help == 1) b.say(NAIL, "The caps! They came!"); }
            if (!back && b.stage >= 2 && b.clock > 40) { back = true; for (int w = 1; w < Who.COUNT; w++) if (s.is[w] == Story.AWAY && s.caps >= 3) { b.friend(w, 5, 26, 50); b.say(w, "I couldn't stay away."); break; } }
            boolean todo = boss == null || boss.side == 1 && !boss.gone;
            // The last of it: all the rust there is comes down, and everybody who was saved comes up.
            if (b.stage == 2 && !todo && !b.holds()) { b.next(); b.tell(boss.gone ? NAIL : L, "It's coming down. All of it."); }
            if (b.stage == 3 && !b.holds()) { if (!came) { came = true; int k = 0; for (int w = 1; w < Who.COUNT; w++) if (s.is[w] == Story.FRIEND && f.captain(w) == null && !s.comes(w)) { b.friend(w, 2.4f + k * 1.8f, 26, s.start(w)); if (k++ == 0) b.say(w, "Did you think we'd stay home?"); } }
                fall -= Field.DT; if (wave < 6 && (fall <= 0 || f.filings(1) < 3 && fall < 8)) { float y = wave % 2 == 0 ? 1.2f : 25.6f; f.flakes(3, y, 24 + wave * 5, 2.0f); f.flakes(7, y, 24 + wave * 5, 2.0f); if (wave % 2 == 1) { f.lump(2, 1.4f); f.lump(8, 1.4f); } if (wave == 2 || wave == 4) { b.splash(5, 8); b.nest(5, 8, 24, 0.9f, 20); } if (wave > 2) f.splinters(9.2f, 13, 20, 0.8f); if (wave == 3) f.magnet(5, 1.4f); if (wave == 1 || wave == 5) f.hopper(5, y); wave++; fall = 17; } }
            b.goal(todo ? boss == null ? "Up to " + on(L) : "Win " + on(L) + " back" : wave < 6 ? "Stand together" : "Clean up the rust", todo ? L : wave < 6 ? 200 : 12, todo ? boss == null ? b.nests() : 1 : wave < 6 ? 6 - wave : b.nests());
            if (b.stage >= 3 && wave >= 6 && b.nests() == 0 && b.reds() == 0 && f.beasts() == 0 && f.filings(1) < 5) { if (b.stage < 90) b.to(90); else if (b.quiet() && b.since > 1.0f) b.win(); }
        }
        public void news(Battle b, float[] e) {
            if (e[0] == Field.CAPHOME) { b.f.loose(e[1], e[2], 14, 0.7f); return; }
            if (e[0] == Field.CLEANED && (int) e[3] == b.st.left) { b.st.rang |= 1 << b.st.left; b.hush(); b.tell(b.st.left, "You came back."); b.tell(NAIL, "No nail left behind."); return; }
            turned(b, e);
        }
        public void after(Battle b, Story s) { settle(b, s); for (Pole p : b.f.poles) if (p.captain() && p.side == 0 && s.is[p.who] != Story.FRIEND) s.is[p.who] = Story.FRIEND; }
    }

    /** Thin splinters go for the tins, not for you. */
    static final class Bread extends Level {
        Bread() { super("The bread board", BREADP); }
        int wave; float wait = 6;
        public void set(Battle b) { band(b, 5, 12.4f, 1.6f); b.tin(2.6f, 9.0f, 0); b.tin(7.4f, 9.0f, 0); b.nest(5, 2.4f, 16, 1.2f, 16); b.f.loose(5, 14.8f, 16, 1.2f); for (int w = 0; w < Who.COUNT; w++) b.dear(w); }
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.7f) { b.say(NEEDLE, "Splinters! They want the pins!"); b.next(); } else if (b.stage == 1 && b.since > 7) { b.say(KEY, "One chain, tin to tin!"); b.show(KEY, 5, 8.4f); b.next(); } else if (b.stage == 2 && b.since > 7) { b.unshow(); b.next(); }
            else if (b.stage == 3 && b.since > 6 && b.f.count(Pole.TIN, 0) > 0) { b.say(SHOE, "Stand by a tin and tap it. It grows!"); b.next(); }
            int all = 6; wait -= Field.DT; if (wave < all && (wait <= 0 || b.f.filings(1) < 3 && wait < 7)) { float x = wave % 2 == 0 ? 1.4f : 8.6f; b.f.splinters(x, 1.2f, 10 + wave * 4, 1.1f); if (wave > 2) b.f.splinters(10 - x, 15.4f, 8 + wave * 2, 1.0f); if (wave == 3) b.nest(x, 5.0f, 14, 1.3f, 16); wave++; wait = 13; }
            int have = b.f.count(Pole.TIN, 0); b.goal(wave < all ? "Save the pins" : "Clean up the rust", wave < all ? 200 : 12, wave < all ? all - wave : b.nests()); if (have == 0) { b.lose("Both tins have rusted.", "Stretch a chain from tin to tin."); return; } if (wave >= all) over(b);
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 3; }
    }

    /** Copper pennies: iron can't hurt them, but a chain throws them back. */
    static final class Pennies extends Level {
        Pennies() { super("The penny jar", MINT); }
        int n; float wait = 5; int rolled;
        static final float[][] FROM = {{2, 0, 0.5f, 3.2f}, {8, 0, -0.5f, 3.2f}, {0, 5, 3.2f, 1.2f}, {10, 5, -3.2f, 1.2f}, {5, 0, 0, 3.6f}, {0, 12, 3.4f, -0.8f}, {3, 0, 1.0f, 3.6f}, {10, 11, -3.4f, -0.8f}, {7, 0, -1.0f, 3.6f}, {5, 16.6f, 0.2f, -3.6f}, {1, 0, 1.6f, 3.4f}, {9, 0, -1.6f, 3.4f}};
        public void set(Battle b) { band(b, 5, 12.8f, 1.6f); b.tin(5, 10.0f, 0); b.nest(2.0f, 3.4f, 18, 1.2f, 17); b.nest(8.0f, 3.4f, 18, 1.2f, 17); b.nest(5, 5.8f, 14, 1.3f, 16); for (int w = 0; w < Who.COUNT; w++) b.dear(w); }
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.6f) { b.say(SHOE, "Pennies! Copper. Can't pull them!"); b.next(); } else if (b.stage == 1 && b.since > 6) { b.say(NEEDLE, "Then bounce them. Hold a chain!"); b.next(); }
            wait -= Field.DT; if (wait <= 0 && b.nests() > 0) { float[] q = FROM[n++ % FROM.length]; b.f.coin(q[0], q[1], q[2], q[3]); if (n > 6) { q = FROM[(n * 5) % FROM.length]; b.f.coin(q[0], q[1], q[2], q[3]); } wait = 6.5f; b.sound(Sfx.WARN); }
            more(b, 1, KEY, "There! And there!", new float[]{1.8f, 13.6f}, new float[]{8.2f, 13.6f}, new float[]{5, 2.4f});
            b.goal("Clean up the rust", 12, b.nests()); over(b);
        }
        public void news(Battle b, float[] e) { if (e[0] == Field.BOUNCE && rolled++ == 0) b.say(NAIL, "Ha! Off you go!"); turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 3; }
    }

    /** A long way up to the window; the first lump. */
    static final class Window extends Level {
        Window() { super("The window sill", LONG); h = 27; }
        boolean lump, found;
        public void set(Battle b) { band(b, 5, 25, 1.6f); b.tin(2.2f, 21.4f, 2); b.nest(7.6f, 20.4f, 16, 1.2f, 16); b.nest(2.4f, 16.4f, 18, 1.2f, 16); b.tin(7.8f, 15.4f, 2); b.nest(5, 11.6f, 20, 1.1f, 17); b.tin(1.8f, 9.2f, 2); b.nest(7.8f, 7.4f, 20, 1.1f, 17); b.nest(3.0f, 4.2f, 22, 1.0f, 18); b.f.puddle(5.2f, 18.0f, 1.3f, 0.7f); b.f.puddle(1.3f, 12.8f, 1.0f, 0.8f); b.f.puddle(8.8f, 11.0f, 0.9f, 0.9f); b.f.puddle(5.6f, 6.0f, 0.9f, 0.6f); }
        public void tick(Battle b) {
            int L = b.st.left; if (b.stage == 0 && b.since > 0.8f) { b.say(NAIL, on(L) + " must have come this way."); b.next(); }
            float top = 99; for (Pole p : b.f.poles) if (p.captain() && p.side == 0) top = Math.min(top, p.y);
            if (!lump && top < 14.5f) { lump = true; b.f.lump(3.4f, 8.6f); b.say(b.any(), "A lump! It tears chains. Ring it!"); }
            if (!found && b.nests() == 0) { found = true; b.f.lump(2.0f, 1.4f); b.f.lump(8.0f, 1.4f); b.f.flakes(5, 1.4f, 24, 1.6f); }
            b.goal(b.nests() > 0 ? "Clean the sill" : "Stop the lumps", 12, b.nests() > 0 ? b.nests() : b.f.beasts());
            if (found && b.f.beasts() == 0 && b.reds() == 0 && b.f.filings(1) < 5) { if (b.stage < 90) { b.to(90); b.tell(b.any(), "Look. Thread. " + (L == SHOE ? "Green." : L == KEY ? "Blue." : "Pink.")); b.tell(NAIL, on(L) + " got out! We're close."); } else if (b.quiet()) b.win(); }
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** Tins on both sides: who has more of them grows faster. */
    static final class Under extends Level {
        Under() { super("Under the table", GREY); h = 25; }
        public void set(Battle b) {
            band(b, 5, 23, 1.6f); b.tin(5, 20.6f, 0); b.tin(1.8f, 16.4f, 2); b.tin(8.2f, 16.4f, 2); b.tin(5, 12.6f, 2); b.tin(1.8f, 8.6f, 1); b.tin(8.2f, 8.6f, 1); b.tin(5, 4.4f, 1); b.nest(2.6f, 3.0f, 30, 0.9f, 21); b.nest(7.4f, 3.0f, 30, 0.9f, 21); b.nest(5, 14.4f, 18, 1.2f, 16); b.f.puddle(5, 9.4f, 1.3f, 0.8f); b.f.puddle(5, 16.8f, 1.1f, 0.8f); b.f.loose(1.6f, 20, 12, 0.8f); b.f.loose(8.4f, 20, 12, 0.8f);
        }
        float wait = 12; int n;
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.8f) { b.say(b.any(), "Tins everywhere. Take them first!"); b.next(); }
            int theirs = b.f.count(Pole.TIN, 1), ours = b.f.count(Pole.TIN, 0); wait -= Field.DT; if (wait <= 0 && b.nests() > 0) { wait = 20 - theirs * 2; n++; b.f.splinters(n % 2 == 0 ? 1.2f : 8.8f, 1.2f, 8 + theirs * 4, 1); if (n % 4 == 0) b.f.lump(5, 1.6f); if (n % 4 == 1) { b.f.hopper(n % 8 == 1 ? 3 : 7, 1.4f); if (n == 1) b.say(NEEDLE, "It hops over chains! Watch the mark!"); } }
            // The tins of rust feed it.
            if (b.f.ticks % 90 == 0) for (Pole t : b.f.poles) if (t.kind == Pole.TIN && t.side == 1 && t.count > 14) { int k = t.count - 6; for (int i = 0; i < b.f.n && k > 0; i++) if (b.f.home[i] == t.id && b.f.link[i] < 0) { b.f.home[i] = -1; k--; } }
            b.goal("Take every tin", 9, theirs + b.f.count(Pole.TIN, 2)); if (ours == 0 && b.clock > 20) { b.lose("Rust holds every tin.", "More tins mean more filings. Keep a chain on yours."); return; } if (theirs == 0 && b.nests() == 0) over(b);
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** Two gates, two pedals: the team has to split and open the way for one another. */
    static final class Traps extends Level {
        Traps() { super("The mousetraps", PAN); h = 24; }
        static final float[][] PEDAL = {{2, 17.0f}, {8, 10.4f}, {2, 4.4f}}, BAR = {{5.1f, 13.6f, 9.9f, 13.6f}, {0.1f, 7.4f, 4.9f, 7.4f}, {5.1f, 7.4f, 9.9f, 7.4f}};
        public void set(Battle b) {
            band(b, 5, 22, 1.6f); Field f = b.f; wall(b, 0, 4.9f, 13.6f); for (float[] q : BAR) f.bars.add(new float[]{q[0], q[1], q[2], q[3], 1}); for (float[] q : PEDAL) b.spots.add(new float[]{q[0], q[1], 0.75f, 0});
            b.nest(7.8f, 17.0f, 16, 1.2f, 16); b.nest(2.2f, 10.8f, 18, 1.1f, 17); b.nest(5.4f, 10.0f, 16, 1.2f, 16); b.nest(7.6f, 4.0f, 22, 1.0f, 18); b.nest(4.8f, 3.0f, 18, 1.1f, 17); b.f.hopper(7.8f, 11.8f); b.tin(5, 19.0f, 2); b.tin(8.2f, 12.2f, 2); b.tin(2, 2.2f, 2);
        }
        /** A bank of water that nobody gets through. */
        static void wall(Battle b, float x0, float x1, float y) { Field f = b.f; for (int j = 0; j < f.ch; j++) for (int i = 0; i < f.cw; i++) { float px = (i + 0.5f) / Field.CELL, py = (j + 0.5f) / Field.CELL, v = Math.min(0.55f - Math.abs(py - y), Math.min(px - x0 + 0.4f, x1 + 0.1f - px)) * 0.9f + 0.45f; int o = j * f.cw + i; if (v > f.water[o]) f.water[o] = Math.max(0, Math.min(1, v)); } }
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.8f) { b.say(NAIL, "Pedals again. Nobody stays this time."); b.next(); } else if (b.stage == 1 && b.since > 7) { b.say(b.any(), "One holds, the others go."); b.next(); }
            boolean[] on = new boolean[3]; for (int i = 0; i < 3; i++) { for (Pole p : b.f.poles) if (p.side == 0 && (p.captain() || p.kind == Pole.TACK && p.grown > 0) && Field.dist(p.x, p.y, PEDAL[i][0], PEDAL[i][1]) < 0.85f) on[i] = true; b.spots.get(i)[3] = on[i] ? 1 : 0; }
            for (int i = 0; i < 3; i++) { float want = on[i] || i == 0 && on[1] || i == 1 && on[2] ? 0 : 1; float[] q = b.f.bars.get(i); if (q[4] != want) { q[4] = want; b.sound(Sfx.GATE); } }
            b.goal("Clean behind the bars", 12, b.nests()); over(b);
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** Lumps and pennies down a slope. */
    static final class Roll extends Level {
        Roll() { super("The ironing board", RED); h = 22; }
        int wave; float wait = 8, penny = 14; int c;
        public void set(Battle b) { band(b, 5, 17.6f, 1.6f); b.tin(3, 19.8f, 0); b.tin(7, 19.8f, 0); b.tin(5, 13.4f, 2); if (b.st.pins) b.tin(5, 20.4f, 0); b.f.puddle(1.2f, 11, 0.9f, 1.3f); b.f.puddle(8.8f, 11, 0.9f, 1.3f); }
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.7f) { b.say(b.any(), "They're rolling down at us!"); b.next(); }
            int all = 7; wait -= Field.DT; penny -= Field.DT; if (wave < all && (wait <= 0 || b.f.filings(1) < 3 && b.f.beasts() == 0 && wait < 11)) { int k = 1 + wave / 4; for (int i = 0; i < k; i++) b.f.lump(2 + (wave * 3 + i * 4) % 7, 1.2f + i * 0.5f); b.f.flakes(5, 1.2f, 12 + wave * 4, 2.0f); if (wave % 3 == 2) b.f.splinters(1.4f, 3, 16, 1); if (wave == 1 || wave == 4) { b.nest(wave == 1 ? 3 : 7, 1.2f, 16, 1.0f, 15).roams = true; if (wave == 1) b.say(b.any(), "A lid! It rolls, and sheds rust!"); } wave++; wait = 14; }
            if (penny <= 0 && wave < all) { penny = 7.5f; c++; b.f.coin(1.5f + c * 2.3f % 7, 0, c % 2 == 0 ? 0.8f : -0.8f, 3.4f); }
            int have = b.f.count(Pole.TIN, 0); b.goal("Hold the board", 200, all - wave); if (have == 0) { b.lose("Every tin was lost.", "Two chains, one behind the other, stop a lump."); return; } if (wave >= all) over(b);
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** Up a narrow pipe with the water behind. */
    static final class Pipe extends Level {
        Pipe() { super("The gutter", LONG); h = 28; }
        float edge = 30.5f;
        public void set(Battle b) {
            band(b, 5, 25.6f, 1.5f); Field f = b.f; for (int j = 0; j < f.ch; j++) for (int i = 0; i < f.cw; i++) { float px = (i + 0.5f) / Field.CELL, py = (j + 0.5f) / Field.CELL, mid = 5 + 1.7f * (float) Math.sin(py * 0.42f), v = (Math.abs(px - mid) - 3.0f) * 0.8f + 0.5f; f.water[j * f.cw + i] = Math.max(0, Math.min(1, v)); }
            for (int i = 0; i < 6; i++) { float y = 20.8f - i * 3.4f, x = 5 + 1.7f * (float) Math.sin(y * 0.42f); if (i == 2) f.lump(x, y); else if (i == 1 || i == 4) f.hopper(x, y); else b.nest(x + (i % 2 == 0 ? 1.1f : -1.1f), y, 14 + i, 1.2f, 15); f.loose(x + (i % 2 == 0 ? -1.2f : 1.2f), y + 1.4f, 12, 0.7f); }
        }
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.6f) { b.say(NAIL, "Water! Up, up, up!"); b.next(); }
            Field f = b.f; float low = 0, top = 99; for (Pole p : f.poles) if (p.captain() && p.side == 0) { low = Math.max(low, p.y); top = Math.min(top, p.y); }
            edge -= Field.DT * (0.13f + Math.max(0, edge - low - 9) * 0.05f) * (b.st.hard == 0 ? 0.8f : b.st.hard == 2 ? 1.15f : 1); if (f.ticks % 6 == 0) for (int j = 0; j < f.ch; j++) for (int i = 0; i < f.cw; i++) { float v = ((j + 0.5f) / Field.CELL - edge) * 0.7f + 0.5f; int o = j * f.cw + i; if (v > f.water[o]) f.water[o] = Math.min(1, v); }
            for (int i = 0; i < f.n; i++) if (f.side[i] < 2 && f.y[i] > edge + 1.2f) f.life[i] -= Field.DT;
            for (Pole p : f.poles) { if (p.captain() && p.side == 0 && p.y > edge - 0.7f) { p.y = Math.max(0.8f, edge - 0.7f); for (int i = 0; i < f.n; i++) if (f.home[i] == p.id) f.life[i] -= Field.DT * 0.25f; } if (p.kind == Pole.NEST && p.y > edge + 0.8f) p.gone = true; if ((p.kind == Pole.LUMP || p.kind == Pole.HOPPER) && p.y > edge + 0.6f) p.gone = true; }
            int up = 0, all = f.count(Pole.CAPTAIN, 0); for (Pole p : f.poles) if (p.captain() && p.side == 0 && p.y < 2.6f) up++;
            b.bar("Up to the roof", 0, Math.max(0, Math.min(1, (26 - top) / 24))); if (up > 0 && up == all && b.reds() == 0) { if (b.stage < 90) b.to(90); else if (b.since > 0.6f) b.win(); } if (edge < 1.5f) b.lose("The water was faster.", "Don't clean everything. Sweep a way and go.");
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** Everybody at once, two and two in the four corners. */
    static final class Corners extends Level {
        Corners() { super("Four corners", MINT); h = 21; }
        public void set(Battle b) {
            float[][] at = {{2, 18.6f}, {8, 18.6f}, {2, 2.6f}, {8, 2.6f}, {3.6f, 19.0f}, {6.4f, 19.0f}, {3.6f, 2.2f}, {6.4f, 2.2f}}; int i = 0; for (int w = 0; w < Who.COUNT; w++) if (b.st.friend(w)) { float[] q = at[i++]; b.friend(w, q[0], q[1], b.st.start(w) * 3 / 4); }
            b.nest(5, 10.4f, 36, 0.6f, 22).roams = true; b.nest(2.4f, 7.4f, 20, 1.0f, 17); b.nest(7.6f, 7.4f, 20, 1.0f, 17); b.nest(2.4f, 13.6f, 20, 1.0f, 17); b.nest(7.6f, 13.6f, 20, 1.0f, 17); b.tin(1.8f, 10.4f, 2); b.tin(8.2f, 10.4f, 2); b.f.puddle(5, 6.6f, 0.9f, 0.6f); b.f.puddle(5, 14.2f, 0.9f, 0.6f);
        }
        float wait = 14; public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.8f) { b.say(NAIL, "All of us. From every side!"); b.next(); } wait -= Field.DT; if (wait <= 0 && b.nests() > 0) { wait = 16; b.f.lump(5, 10.4f); b.f.flakes(5, 10.4f, 20, 1.5f); }
            more(b, 2, KEY, "The corners! They're behind us!", new float[]{2, 3.0f}, new float[]{8, 3.0f}, new float[]{2, 18}, new float[]{8, 18});
            b.goal("Meet in the middle", 12, b.nests()); if (b.f.beasts() == 0) over(b);
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** Three camps of rust; in one of them sits somebody you know. */
    static final class Camp extends Level {
        Camp() { super("The attic", Levels.NIGHT); h = 29; }
        int prisoner = -1; Pole who;
        public void set(Battle b) {
            band(b, 5, 27, 1.6f); b.tin(5, 24.4f, 0); float[][] c = {{2.6f, 18.4f}, {7.4f, 12.6f}, {3.4f, 5.4f}}; for (int i = 0; i < 3; i++) { float x = c[i][0], y = c[i][1]; Pole t = b.tack(x - 1.5f, y + 1.2f, 1), u = b.tack(x + 1.5f, y + 1.2f, 1); b.nest(x, y - 1.2f, 30, 0.9f, 99).fixed = true; b.nest(i == 1 ? 2.2f : 8.0f, y + 0.4f, 18, 1.1f, 17); }
            b.f.magnet(5, 15.0f); b.tin(7.8f, 21.2f, 2); b.tin(2.0f, 10.0f, 2); b.f.puddle(5.2f, 15.4f, 1.0f, 0.7f); b.f.puddle(6.6f, 8.6f, 1.1f, 0.6f);
            for (int w : new int[]{SPRING, BELL, LOCK, SCISSORS, KEY, NEEDLE, SHOE}) if (w != b.st.left && b.st.is[w] == Story.RED) { prisoner = w; break; } if (prisoner >= 0) { who = b.f.captain(prisoner, 1, 3.4f, 5.6f, 60); }
        }
        float wait = 24; int n; public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.8f) { b.say(b.any(), prisoner >= 0 ? "That's " + on(prisoner) + " up there!" : "Three camps. They hold together."); if (prisoner >= 0) b.say(NAIL, "Then we know where to go."); b.next(); }
            wait -= Field.DT; if (wait <= 0 && b.nests() > 2) { wait = 24; n++; b.f.splinters(n % 2 == 0 ? 1 : 9, 14, 16, 1); if (n % 2 == 0) b.f.lump(5, 1.4f); }
            boolean todo = who != null && who.side == 1 && !who.gone; b.goal(todo ? "Reach " + on(prisoner) : "Clear the camps", todo ? prisoner : 12, todo ? 1 : b.nests()); if (b.f.beasts() == 0) over(b);
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** One unbroken chain from the floor to the shelf. */
    static final class Climb extends Level {
        Climb() { super("The long chain", BLUE); h = 25; }
        Pole low, high; float hold;
        public void set(Battle b) { band(b, 5, 23.4f, 1.6f); low = b.tack(5, 21.4f, 0); high = b.tack(5, 3.0f, 0); low.steady = high.steady = true; b.f.maxTacks = 6; b.tin(2.0f, 17.6f, 2); b.tin(8.0f, 11.4f, 2); b.tin(2.2f, 6.6f, 2); b.nest(7.8f, 17.4f, 18, 1.1f, 17); b.nest(2.2f, 12.4f, 20, 1.0f, 17); b.nest(8.0f, 6.0f, 20, 1.0f, 18); b.nest(5, 9.4f, 20, 1.0f, 17); }
        float wait = 18; int n; public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.8f) { b.say(NAIL, "We need a chain, floor to shelf."); b.say(b.any(), "Tins and tacks can hold it too."); b.next(); } if (b.stage == 1 && b.since > 70) { b.say(NAIL, "I tack, we step on, I tack again."); b.next(); }
            wait -= Field.DT; if (wait <= 0) { wait = 15; n++; float x = n % 2 == 0 ? 0.9f : 9.1f, y = 4 + n * 5.3f % 16; b.f.flakes(x, y, 12 + n, 1.0f); if (n % 4 == 2) b.f.hopper(x, y); if (n % 3 == 0) b.f.coin(x < 5 ? 0 : 10, y, x < 5 ? 3 : -3, 0.6f); }
            boolean on = joined(b.f, low, high); hold = on ? hold + Field.DT / 5 : Math.max(0, hold - Field.DT / 10); b.bar(on ? "Hold it!" : "Chain, floor to shelf", 0, Math.max(hold, 0.0f)); if (hold >= 1) { b.praise = "One chain, from the floor to the shelf."; b.win(); }
        }
        static boolean joined(Field f, Pole a, Pole z) { java.util.ArrayList<Pole> r = new java.util.ArrayList<Pole>(); r.add(a); for (int i = 0; i < r.size(); i++) for (nail.sim.Link l : f.links) if (l.side == 0 && l.whole) { Pole o = l.a == r.get(i) ? l.b : l.b == r.get(i) ? l.a : null; if (o != null && !r.contains(o)) { r.add(o); if (o == z) return true; } } return false; }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** The water comes from all sides; what is dry gets less and less. */
    static final class Flood extends Level {
        Flood() { super("The overflow", GREEN); h = 20; }
        float dry = 11.5f; int n; float wait = 8;
        public void set(Battle b) { band(b, 5, 12, 1.6f); b.tin(5, 10, 0); b.tin(2.4f, 6.4f, 2); b.tin(7.6f, 13.6f, 2); b.nest(7.8f, 5.6f, 18, 1.1f, 17); b.nest(2.2f, 14.4f, 18, 1.1f, 17); int w = Drip.foe(b.st); if (w >= 0) b.f.captain(w, 1, 5, 2.4f, 60); }
        public void tick(Battle b) {
            Field f = b.f; if (b.stage == 0 && b.since > 0.8f) { b.say(b.any(), "It's rising! Back to the middle!"); b.next(); }
            dry = Math.max(4.4f, dry - Field.DT * 0.075f); if (f.ticks % 6 == 0) for (int j = 0; j < f.ch; j++) for (int i = 0; i < f.cw; i++) { float dx = ((i + 0.5f) / Field.CELL - 5) * 1.35f, dy = (j + 0.5f) / Field.CELL - 10, v = ((float) Math.sqrt(dx * dx + dy * dy) - dry) * 0.6f + 0.5f; int o = j * f.cw + i; if (v > f.water[o]) f.water[o] = Math.min(1, v); }
            for (Pole p : f.poles) { if (p.kind == Pole.NEST && f.wet(p.x, p.y)) p.gone = true; if (p.kind == Pole.TIN && p.y != 10 && f.wet(p.x, p.y) && p.side != 0) p.gone = true; if (p.captain() && f.wet(p.x, p.y)) { float dx = 5 - p.x, dy = 10 - p.y, d = Math.max(0.1f, (float) Math.sqrt(dx * dx + dy * dy)); p.x += dx / d * 0.08f; p.y += dy / d * 0.08f; } }
            wait -= Field.DT; int all = 12; if (n < all && (wait <= 0 || f.filings(1) < 3 && wait < 6)) { float a = n * 2.1f, x = 5 + 3.9f * (float) Math.cos(a), y = 10 + 7.5f * (float) Math.sin(a); f.flakes(x, y, 14 + n * 3, 1.4f); if (n % 3 == 1) f.lump(10 - x, 20 - y); if (n % 4 == 3) f.splinters(10 - x, y, 18, 1); if (n == 5) f.magnet(x, y); if (n == 8) f.hopper(10 - x, y); n++; wait = 12; }
            b.goal("Keep the middle dry", 200, all - n); if (f.count(Pole.TIN, 0) == 0) { b.lose("The last tin has rusted.", "Stay close, and keep the ring around the tin."); return; } if (n >= all && f.beasts() == 0) over(b);
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }

    /** All kinds of trouble before the last battle. */
    static final class Last extends Level {
        Last() { super("One night left", Plate.STOVE); h = 24; }
        int wave; float wait = 10; public void set(Battle b) { band(b, 5, 13.6f, 1.6f); b.tin(3, 11.4f, 0); b.tin(7, 11.4f, 0); b.tin(5, 15.4f, 0); b.tin(1.8f, 4.6f, 2); b.tin(8.2f, 19.6f, 2); b.nest(8.0f, 4.4f, 24, 0.9f, 19); b.nest(2.0f, 19.8f, 24, 0.9f, 19); b.nest(5, 3.0f, 24, 0.9f, 19); b.nest(5, 21.6f, 24, 0.9f, 19); }
        public void tick(Battle b) {
            if (b.stage == 0 && b.since > 0.8f) { b.say(b.any(), "Tomorrow we fetch " + on(b.st.left) + "."); b.say(NAIL, "Tonight we hold."); b.next(); }
            wait -= Field.DT; int all = 8; if (wave < all && wait <= 0) { float y = wave % 2 == 0 ? 1.4f : 22.6f; b.f.flakes(5, y, 20 + wave * 5, 2.4f); if (wave % 2 == 1) b.f.lump(2.4f, y); if (wave % 3 == 2) b.f.lump(7.6f, 24 - y); if (wave > 2) b.f.splinters(wave % 2 == 0 ? 0.8f : 9.2f, 12, 14 + wave, 0.8f); if (wave > 3) b.f.coin(0, 9 + wave % 4, 3.2f, 0.5f); if (wave == 3) b.f.magnet(8.6f, y); if (wave == 2 || wave == 5) b.f.hopper(1.4f, y); if (wave == 6) b.nest(5, y, 16, 1, 16).roams = true; wave++; wait = 17; }
            b.goal(wave < all ? "Hold the night" : "Clean up the rust", wave < all ? 200 : 12, wave < all ? all - wave : b.nests()); if (b.f.count(Pole.TIN, 0) == 0) { b.lose("Every tin was lost.", "Clean a nest between two waves. Fewer nests, less rust."); return; } if (wave >= all && b.f.beasts() == 0) over(b);
        }
        public void news(Battle b, float[] e) { turned(b, e); }
        public void after(Battle b, Story s) { settle(b, s); s.follow += 4; }
    }
}
