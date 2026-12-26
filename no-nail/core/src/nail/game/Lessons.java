package nail.game;

import nail.gfx.Plate;
import nail.sim.Field;
import nail.sim.Pole;
import nail.sim.Who;

/** Penny's lessons: one real situation each, passed only by the idea it teaches. */
public final class Lessons {
    private Lessons() { }
    public static final int PENNY = 14, CHAIN = 0, RING = 1, BAIT = 2, FED = 3, LUMPS = 4, CROWD = 5, TACKS = 6, COUNT = 7;
    public static final String[] NAME = {"A chain holds", "Shut the ring", "Let them in, then shut", "Keep them fed", "Ring a lump", "Tricks in a crowd", "Tacks make corners"};
    public static final String[] IDEA = {"Rust can't pass a chain.", "A ring wins rust over. Fighting only wears it down.", "Wait until they crowd in. Then close.", "Go back to a tin before you are bare.", "Lumps tear chains, but a ring stops them.", "A trick is best when many are close.", "Two captains and a tack make a ring."};
    public static Lesson get(int i) { return new Lesson(i); }
    /** Which lesson fits a place on the way; -1 for none. */
    public static int before(int at) { return at == Levels.BREAD ? CHAIN : at == Levels.PENNIES ? RING : at == Levels.CALL1 ? BAIT : at == Levels.WINDOW ? LUMPS : at == Levels.DRAIN ? TACKS : at == Levels.TABLE ? FED : at == Levels.TRAPS ? CROWD : -1; }

    public static final class Lesson extends Level {
        public final int idea; private Pole tin, nest; private float held, again; private boolean told; private int round; public boolean passed;
        Lesson(int i) { super(NAME[i], new Plate(Plate.RINGS, 7 + i, 0x2E5FA8, 0xF1ECDD, 0.35f, 0xF1ECDD, 0.08f)); idea = i; }
        public void set(Battle b) { Pole p = b.f.pole(Pole.COIN, 0, 2, 8.7f, 14.6f); p.fixed = true; up(b); }
        /** Sets the situation up, also for another try. */
        private void up(Battle b) {
            Field f = b.f; for (int i = f.poles.size() - 1; i >= 0; i--) if (f.poles.get(i).kind != Pole.COIN) f.poles.get(i).gone = true; f.clearFilings(); f.sweep(); b.stopFingers(); b.hush(); b.unshow(); b.tricks = idea == CROWD || idea == TACKS || idea == FED; held = again = 0; told = false; tin = nest = null; f.soft = 0.7f; round++;
            if (idea == CHAIN) { b.friend(Who.NAIL, 1.6f, 14.4f, 44); b.friend(Who.KEY, 8.0f, 13.2f, 44); tin = b.tin(4.6f, 13.6f, 0); }
            else if (idea == RING) { b.friend(Who.NAIL, 2.0f, 12.6f, 36); b.friend(Who.KEY, 8.4f, 2.6f, 36); b.friend(Who.SHOE, 7.4f, 12.2f, 40); nest = b.nest(5, 6.4f, 26, 1.1f, 99); nest.fixed = true; }
            else if (idea == BAIT) { b.friend(Who.NAIL, 5, 13.0f, 38); b.friend(Who.KEY, 9, 10.4f, 38); b.friend(Who.SHOE, 9, 2.6f, 44); tin = b.tin(5, 6.5f, 0); }
            else if (idea == FED) { b.friend(Who.NAIL, 5, 9.0f, 5); tin = b.tin(2.6f, 12.6f, 0); f.around(tin, 24); }
            else if (idea == LUMPS) { b.friend(Who.NAIL, 5, 13.0f, 40); b.friend(Who.KEY, 9, 10.4f, 40); b.friend(Who.SHOE, 9, 2.6f, 44); tin = b.tin(5, 6.5f, 0); nest = f.lump(0.9f, 5.0f); }
            else if (idea == CROWD) { b.friend(Who.BELL, 5, 11.0f, 44); }
            else { b.friend(Who.NAIL, 3.0f, 12.0f, 44); b.friend(Who.KEY, 7.2f, 12.0f, 40); nest = b.nest(5, 7.6f, 24, 1.1f, 99); nest.fixed = true; }
            b.to(0);
        }
        private boolean help() { return round > 1 || told; }
        private void wrong(Battle b, String words) { if (again == 0) { again = 2.6f; b.hush(); b.say(PENNY, words); } }
        private void right(Battle b) { if (passed) return; passed = true; b.hush(); b.unshow(); b.say(PENNY, idea == BAIT ? "That's it! All of them!" : idea == CHAIN ? "Not one got through!" : idea == FED ? "Full again. That's how." : idea == CROWD ? "Listen to that! Lovely." : "That's it!"); b.to(90); }
        public void tick(Battle b) {
            Field f = b.f; Pole n = b.mine(Who.NAIL), k = b.mine(Who.KEY), s = b.mine(Who.SHOE); b.goal(NAME[idea], -1, -1);
            if (b.stage == 90) { if (b.since > 1.8f) b.win(); return; }
            if (b.clock > 75) { b.hush(); if (b.stage != 80) { b.to(80); b.say(PENNY, "Enough for now. Come back any time."); } else if (b.since > 2.4f) b.win(); return; }
            if (again > 0) { again -= Field.DT; if (again <= 0) up(b); return; }
            if (f.count(Pole.CAPTAIN, 0) < (idea == CROWD || idea == FED ? 1 : idea == CHAIN || idea == TACKS ? 2 : 3)) { wrong(b, "Too few left. Once more."); return; }
            if (idea == CHAIN) {
                if (b.stage == 0) { if (b.since > 0.4f) { b.say(PENNY, "They want your pins. Stretch a chain across!"); b.next(); } }
                else if (b.stage == 1) { if (b.since > 3.0f) { f.flakes(5, 1.4f, 40, 1.8f); b.next(); } }
                if (b.stage > 0) { if (away(n, 3.4f, 11.2f)) b.show(Who.NAIL, 3.4f, 11.2f); else if (away(k, 6.5f, 11.2f)) b.show(Who.KEY, 6.5f, 11.2f); else b.unshow(); }
                if (b.stage > 1) { boolean chain = n != null && k != null && f.between(n, k) != null && f.between(n, k).whole; int by = f.near(5, 11.0f, 3.5f, 1); if (chain && by > 6) held += Field.DT; if (chain && held > 4 && f.filings(1) < 6) held += 9; b.bar(NAME[idea], 0, Math.min(1, held / 8)); if (held > 8) right(b); else if (tin.side != 0) wrong(b, "They got round you. In front of the tin!"); else if (f.filings(1) == 0) wrong(b, "Fought off, but no chain. Try with one!"); }
            } else if (idea == RING || idea == TACKS) {
                if (b.stage == 0 && b.since > 0.4f) { b.say(PENNY, idea == RING ? "Three corners round the nest. Closed!" : "Tap Nail for a tack. That's your third corner."); if (idea == TACKS) b.showTap(Who.NAIL); b.next(); }
                if (idea == RING && b.stage > 0) { if (away(n, 3.6f, 7.6f)) b.show(Who.NAIL, 3.4f, 7.6f); else if (away(s, 6.6f, 7.6f)) b.show(Who.SHOE, 6.6f, 7.6f); else if (away(k, 5, 4.6f)) b.show(Who.KEY, 5, 4.6f); else b.unshow(); }
                if (idea == TACKS && b.stage > 0) { Pole t = null; for (Pole p : f.poles) if (p.kind == Pole.TACK && !p.gone) t = p; if (t == null) { if (Field.dist(n.x, n.y, 5, 9.3f) > 0.45f) b.show(Who.NAIL, 5, 9.3f); else b.showTap(Who.NAIL); } else if (away(n, 3.5f, 6.6f)) b.show(Who.NAIL, 3.5f, 6.6f); else if (away(k, 6.6f, 6.6f)) b.show(Who.KEY, 6.6f, 6.6f); else b.unshow(); }
            } else if (idea == BAIT) {
                int in = f.near(5, 6.5f, 1.5f, 1), all = f.filings(1);
                if (b.stage == 0) { if (b.since > 0.4f) { b.say(PENNY, "They'll crowd the tin. Wait outside."); b.next(); } }
                else if (b.stage == 1) { if (b.since > 1.8f) { f.flakes(0.9f, 5.0f, 24, 0.9f); f.flakes(0.9f, 8.0f, 24, 0.9f); b.next(); } }
                else if (b.stage == 2) { if (in >= 14) { b.hush(); b.say(PENNY, "Now! Shut!"); b.next(); } }
                if (b.stage == 3) { if (away(n, 3.4f, 7.5f)) b.show(Who.NAIL, 3.4f, 7.5f); else if (away(k, 6.6f, 7.5f)) b.show(Who.KEY, 6.6f, 7.5f); else if (away(s, 5, 4.6f)) b.show(Who.SHOE, 5, 4.6f); else b.unshow(); }
                b.bar(NAME[idea], 0, Math.min(1, f.won / 30f)); if (f.won >= 30) right(b); else if (tin.side != 0) wrong(b, "The tin is lost. Close sooner!"); else if (b.stage >= 2 && b.since > 2 && all == 0) wrong(b, "Too few won over. Wait, then shut!");
            } else if (idea == FED) {
                if (b.stage == 0 && b.since > 0.4f) { b.say(PENNY, "Nail is nearly bare. Stand by the tin."); b.show(Who.NAIL, 3.6f, 11.6f); f.flakes(8.6f, 2.0f, 14, 0.8f); b.next(); }
                if (b.stage == 1 && n.count >= 28) { b.unshow(); b.hush(); b.say(PENNY, "Now tap the tin. It will make more."); b.showPour(tin); b.next(); }
                if (b.stage == 2 && tin.grown > 0) right(b); if (tin.side != 0) wrong(b, "The tin is lost. Stay close to it.");
            } else if (idea == LUMPS) {
                if (b.stage == 0 && b.since > 0.4f) { b.say(PENNY, "A lump! It tears chains. Let it come, then go round it."); b.next(); }
                if (b.stage == 1 && nest.x > 3.8f) { b.hush(); b.say(PENNY, "Now! Shut!"); b.next(); }
                if (b.stage == 2 && !nest.gone) { if (away(n, 3.4f, 7.5f)) b.show(Who.NAIL, 3.4f, 7.5f); else if (away(k, 6.6f, 7.5f)) b.show(Who.KEY, 6.6f, 7.5f); else if (away(s, 5, 4.6f)) b.show(Who.SHOE, 5, 4.6f); else b.unshow(); }
            } else {
                if (b.stage == 0 && b.since > 0.4f) { b.say(PENNY, "Let them come close. Then tap Bell."); f.flakes(1.6f, 4, 22, 1.0f); f.flakes(8.4f, 4, 22, 1.0f); b.next(); }
                if (b.stage == 1 && f.near(b.mine(Who.BELL).x, b.mine(Who.BELL).y, 2.6f, 1) >= 18) { b.hush(); b.say(PENNY, "Now! Tap!"); b.showTap(Who.BELL); b.next(); }
                if (b.stage > 0 && b.since > 3 && f.filings(1) == 0) wrong(b, "Next time, ring when they are all around.");
            }
            if (b.stage > 0) told = true;
        }
        private static boolean away(Pole p, float x, float y) { return p == null || Field.dist(p.x, p.y, x, y) > 0.8f; }
        public void news(Battle b, float[] e) {
            if (passed || again > 0) return;
            if (e[0] == Field.NESTGONE && (idea == RING || idea == TACKS)) { if (e[3] == 1) { right(b); } else wrong(b, "Worn down. Slow, and it gave you nothing. Ring it!"); }
            if (e[0] == Field.WON && idea == LUMPS && e[3] < 1000) right(b); else if (e[0] == Field.NESTGONE && idea == LUMPS && nest.health <= 0) wrong(b, "Ground down. A ring is much quicker.");
            if (e[0] == Field.TRICK && idea == CROWD) { int k = 0; for (int i = 0; i < b.f.n; i++) if (b.f.side[i] == 1 && b.f.dizzy[i] > 1) k++; if (k >= 12) right(b); else wrong(b, "Too soon. Only " + k + " heard it."); }
        }
    }
}
