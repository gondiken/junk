package dive.game;

import dive.audio.Sound;
import dive.gfx.*;
import dive.sim.*;

/** One contest from the first leap to the last splash: whose turn it is, the camera, the score and the few words. */
public final class Play {
    public static final int READY = 0, RIVAL = 1, SHOW = 2, TURN = 3, END = 4;
    private static final int DIVES = 3;

    private Pen p;
    private final Sound sound;
    private final Platform device;
    private final Save save;
    public Scene scene;
    public Level level;
    public Spot spot;
    public Dive me, foe, mate;
    private Dive ahead;
    private Pilot pilot, matePilot;
    public final Figure mine = new Figure(), theirs = new Figure(), third = new Figure();
    private final Body waiting = new Body(), waiting2 = new Body();
    private final Track track = new Track();
    public final Track top = new Track();

    /** Whose turn: false for the rival. Rounds count from 0. */
    public boolean my;
    public int round, state;
    public int score, foeScore, goal;
    private float shown, foeShown;
    private final int[] got = new int[12], foeGot = new int[12];
    private int gotN, foeN;
    /** The starts already used, a bit for each; and by the rival. */
    private int used, foeUsed;
    public boolean won, over;
    /** Seconds since the end, since this state began, and in all. */
    public float ended, t, time;
    private int flops;

    // The wipe: a border of the pot passes over, and behind it the next turn begins.
    private float wipe = -1, wipeT;
    private boolean wiped, swap;
    private final Coach coach = new Coach();
    private float coachIn;

    private float popT = -1;
    private String pop = "";
    private int popHow;
    private float popX, popY;
    private int lastHalves;
    private float tickPulse;
    private boolean rushing;
    private int w = 1, h = 1;
    public float insetTop, insetBottom;
    /** Sideways shift of the whole pot in pixels, for the clay's grain. */
    public float slideX, slideY;
    private boolean synced;
    private float shake;

    public Play(Gl gl, Pen p, Sound sound, Platform device, Save save) {
        this.p = p;
        this.sound = sound;
        this.device = device;
        this.save = save;
        scene = new Scene(gl, p);
    }

    /** A new drawing surface: the dive goes on where it was. */
    public void renew(Gl gl, Pen p) {
        this.p = p;
        scene = new Scene(gl, p);
        scene.size(w, h);
        if (level == null) return;
        scene.set(level.place, spot);
        frameNow(true, 0);
    }

    public void size(int w, int h) {
        this.w = w;
        this.h = h;
        scene.size(w, h);
    }

    /** Dresses a figure in what the player wears. */
    public static void dress(Figure f, Save s) {
        f.who = s.worn[Gear.DIVER];
        f.hat = s.worn[Gear.HAT];
        f.wrap = s.worn[Gear.WRAP];
        f.bandColour = 0;
    }

    /** This one was won before, so there is no new prize. */
    private boolean had;

    public void begin(int n) {
        had = save.done[n] > 0;
        level = Level.of(n);
        spot = level.spot;
        me = new Dive(spot);
        ahead = new Dive(spot);
        foe = level.contest ? new Dive(spot) : null;
        mate = spot.partner > 0 ? new Dive(spot) : null;
        scene.set(level.place, spot);
        scene.water.calm();
        dress(mine, save);
        theirs.who = level.who;
        theirs.hat = level.hat;
        theirs.wrap = level.wrap;
        theirs.bandColour = level.band;
        third.who = Figure.GIRL;
        third.hat = 0;
        third.wrap = 5;
        if (mine.who == Figure.GIRL) third.who = Figure.YOUTH;
        // Each loss in a row takes a little off the goal.
        goal = level.goal - Math.min(level.goal / 15 * 5, save.lost[n] * 5);
        score = foeScore = 0;
        shown = foeShown = 0;
        gotN = foeN = used = foeUsed = 0;
        lastBad = lastPerfect = false;
        lastWrong = null;
        round = 0;
        won = over = false;
        tieT = -1;
        swap = false;
        ended = 0;
        wipe = -1;
        popT = -1;
        flops = 0;
        top.clear();
        my = !level.contest;
        time = 0;
        early = false;
        clearT = -9;
        waiting.set(Body.STAND);
        waiting2.set(Body.STAND);
        turn();
        frameNow(true, 0);
    }

    /** One of my dives, kept for the trainer and for the sums at the end. */
    private boolean lastBad, lastPerfect;
    private String[] lastWrong;
    private final String[][] gotWhy = new String[12][];
    /** What each of my dives would have brought had it gone in straight. */
    private final int[] gotBest = new int[12];
    private final int[] gotHow = new int[12], foeHow = new int[12];

    private int freeStart(int usedNow, boolean best) {
        int free = spot.starts & ~usedNow;
        if (free == 0) free = spot.starts;
        if (best) for (int i = 2; i >= 0; i--) if ((free >> i & 1) != 0) return i;
        return (free & 1) != 0 ? 0 : (free & 2) != 0 ? 1 : 2;
    }

    private boolean free(int start) {
        int f = spot.starts & ~used;
        if (f == 0) f = spot.starts;
        return (f >> start & 1) != 0;
    }

    /** Sets the next diver on the edge. */
    private void turn() {
        state = my ? READY : RIVAL;
        t = 0;
        popT = -1;
        tieT = -1;
        lastHalves = 0;
        track.clear();
        rushing = false;
        synced = false;
        mine.face = theirs.face = third.face = Figure.CALM;
        if (my) {
            float c = me.clock;
            me.begin(freeStart(used, false));
            me.clock = Math.max(c, time);
            if (mate != null) {
                mate.begin(me.start);
                mate.clock = me.clock;
            }
            coachIn = 0;
            advise();
        } else {
            coach.quiet();
            coachIn = 0;
            if (level.number == 4 && round == 0 && save.done[4] == 0) coach.say("YOUR RIVAL DIVES FIRST", "THEN BEAT THAT SCORE");
            foe.clock = Math.max(foe.clock, me.clock);
            foe.whirl = level.whirl;
            foe.begin(freeStart(foeUsed, level.bold > 0.8f && round != 0));
            pilot = new Pilot(foe);
            pilot.power = 0.55f + 0.35f * steady(1);
            if (spot.ringR > 0) pilot.power = aim(foe, spot.ringX);
            else if (spot.rockX > 0) pilot.power = 1;
            int most = Pilot.most(spot, foe.start, pilot.power, 1, 0.20f);
            // The same rival every time, so that a second try is against something known. Each loss makes him content with a little less.
            pilot.want = Math.max(foe.start == Spot.HANDS ? 0 : 1, (int) Math.floor(most * level.bold + 0.3f * steady(2)));
            pilot.late = (steady(3) + steady(4) - 1) * 1.6f * level.unsteady;
            pilot.twists = spot.twist && level.bold > 0.8f && round > 0 ? 1 : 0;
            if (pilot.twists > 0 && pilot.want > 1) pilot.want--;
            if (save.lost[level.number] > 0) ease(1 - 0.07f * Math.min(7, save.lost[level.number]));
            // After two ties he wants too much.
            if (round > DIVES) {
                pilot.want = most + 1;
                pilot.late = 0.25f;
            }
            pilot.wait = 0.9f;
        }
    }

    /** Of the dives he could do, the best worth no more than this part of the one he planned. */
    private void ease(float part) {
        float late = pilot.late, best = late, least = 1e9f, top = -1;
        int want = pilot.want, choice = want, low = 0;
        float cap = worth(want, late) * part + 0.01f, lowLate = 0;
        for (int k = want; k >= (foe.start == Spot.HANDS ? 0 : 1); k--) for (int i = 0; i < 4; i++) {
            float l = i == 0 ? late : i == 1 ? 0 : i == 2 ? 0.07f : -0.07f, v = worth(k, l);
            if (v <= cap && v > top) { top = v; choice = k; best = l; }
            if (v > 0 && v < least) { least = v; low = k; lowLate = l; }
        }
        if (top <= 0) { choice = low; best = lowLate; }
        pilot.want = choice;
        pilot.late = best;
    }

    /** What the rival's dive would bring, tried out beforehand. */
    private float worth(int want, float late) {
        Dive d = new Dive(spot);
        d.whirl = foe.whirl;
        d.begin(foe.start);
        d.clock = foe.clock;
        Pilot q = new Pilot(d);
        q.power = pilot.power;
        q.want = want;
        q.late = late;
        q.twists = pilot.twists;
        q.wait = 0.9f;
        for (int i = 0; i < 600 && d.entry < 0; i++) {
            q.step(1 / 60f);
            d.step(1 / 60f);
        }
        return d.points();
    }

    /** A leap that lands at x. */
    private float aim(Dive d, float x) {
        float best = 0.5f, err = 9;
        for (int i = 0; i <= 20; i++) {
            float q = i / 20f, vx = d.leapX(q), vy = d.leapY(q), at = d.x + vx * (vy + (float) Math.sqrt(vy * vy + 2 * Dive.G * (d.y - 0.9f))) / Dive.G;
            if (Math.abs(at - x) < err) { err = Math.abs(at - x); best = q; }
        }
        return best;
    }

    /** Numbers from 0 to 1 that depend only on the dive and the round: the rival is not a dice roll for each frame. */
    private float steady(int salt) {
        int s = level.number * 7919 + round * 1299709 + salt * 15485863 + 12345;
        s = (s ^ s >>> 13) * 1274126177;
        s ^= s >>> 16;
        return (s & 0xFFFF) / 65536f;
    }

    // ---- The trainer ---------------------------------------------------------------------------------------------------------------

    /** What still has to be done with the dives that are left, or 0. */
    private int missing() { return level.contest ? foeScore - score + (foeN >= DIVES && gotN >= foeN - 1 ? 1 : 0) : goal - score; }

    /** Before each dive: what is new here, or what went wrong, or what it takes. */
    private void advise() {
        coach.quiet();
        int n = level.number, left = Math.max(1, DIVES - gotN), need = missing();
        boolean known = save.done[n] > 0, last = left == 1;
        if (gotN == 0 && !known && save.lost[n] == 0 && Coach.NEW[n] != null) {
            coach.say(Coach.NEW[n][0], spot.partner > 0 ? partnerTurns() + " HALF TURNS EACH, FOR 20" : Coach.NEW[n][1]);
            return;
        }
        if (lastBad && !(last && need > 0)) { coach.say(lastWrong[0], lastWrong[1]); return; }
        if (n == 1 && gotN == 1 && !known) { coach.say("WATCH THE SHAPE IN THE WATER", "WHITE MEANS LET GO"); return; }
        if (n == 3 && gotN == 1 && !known) { coach.say("ONE TURN FEWER, BUT STRAIGHT", "BEATS ONE MORE, LANDED FLAT"); return; }
        // Later on he only speaks when it matters: against a rival, with a partner, before the last dive, or after a loss.
        if (n >= 15 && !last && save.lost[n] == 0 && !level.contest && spot.partner == 0) return;
        if (known && !level.contest && !last) return;
        // The rival will add to the score too, so in a contest the gap is to be closed at once.
        String ask = lastBad ? lastWrong[1] : plan(need, level.contest ? 1 : left);
        if (level.contest) {
            if (need <= 0) coach.say(need == 0 ? "ALL SQUARE" : "YOU ARE " + -need + " AHEAD", need == 0 ? "STRAIGHT IN PAYS EXTRA" : "SAFE AND STRAIGHT WILL DO");
            else if (last && need > reach(bestStart())) coach.say(need + " BEHIND, TOO FAR THIS TIME", "PRACTISE GOING IN STRAIGHT");
            else {
                int five = (need + 4) / 5 * 5;
                coach.say(last ? (gotN >= DIVES ? "TIE BREAK, " : "") + five + " WINS IT" : "YOU ARE " + need + " BEHIND", ask);
            }
        } else if (need > 0) {
            if (last && need > reach(bestStart())) coach.say(need + " MORE, TOO FAR THIS TIME", "PRACTISE GOING IN STRAIGHT");
            else if (lastPerfect && !last && n < 15 && lastTurns + 2 <= Pilot.most(spot, me.start, 0.9f, 1, 0.12f)) coach.say("GOOD! ROOM FOR MORE TURNS", "CROUCH LONGER, HOLD LONGER");
            else coach.say(need + " MORE IN " + (last ? "ONE DIVE" : left + " DIVES"), ask);
        }
    }

    private int partnerTurns() { return spot.partner - (me.start == Spot.HANDS ? 1 : 0); }

    private static int bonus(int start) { return start == Spot.BACK ? 5 : start == Spot.HANDS ? 20 : 0; }

    /** About the most that a dive from this start can bring here: one half turn more than is comfortable. */
    private int reach(int start) {
        int base = Pilot.most(spot, start, 0.95f, 1, 0) * 10 + 10 + bonus(start) + spot.hoopX.length * 10, more = spot.gold ? 20 : spot.ringR > 0 ? 10 : 0, best = Math.round(base * 1.5f) + more;
        if (spot.partner > 0) best = Math.max(best, match(start) + more);
        return best;
    }

    /** What a straight dive in step with the partner brings. */
    private int match(int start) { return Math.round(((spot.partner - (start == Spot.HANDS ? 1 : 0)) * 10 + bonus(start)) * 1.5f) + 20; }

    /** The start still free that can bring the most. */
    private int bestStart() {
        int best = me.start, top = reach(me.start);
        for (int i = 0; i < 3; i++) if (i != me.start && (spot.starts >> i & 1) != 0 && free(i)) {
            int v = reach(i);
            if (v > top) { top = v; best = i; }
        }
        return best;
    }

    /** The plainest dive that brings what is needed from each of the dives left. */
    private String plan(int need, int left) {
        if (need <= 0) return null;
        int per = (need + left - 1) / left, turns = Math.max(1, (int) Math.ceil((per / 1.5f - bonus(me.start)) / 10 - 0.01f)), most = Pilot.most(spot, me.start, 0.9f, 1, 0.05f);
        if (spot.partner > 0 && per <= match(me.start)) return partnerTurns() + " HALF TURNS, LIKE YOUR PARTNER";
        if (turns <= most) return turns == 1 ? "ONE HALF TURN, STRAIGHT IN" : turns + " HALF TURNS, STRAIGHT IN";
        int other = bestStart();
        if (other != me.start) return other == Spot.HANDS ? "TRY THE HANDSTAND" : other == Spot.BACK ? "TRY IT BACKWARDS" : "TRY IT FORWARDS";
        if (spot.hoopX.length > 0) return "TURNS, AND THE HOOPS TOO";
        if (spot.ringR > 0) return "TURNS, AND THE WREATH TOO";
        return "ALL THE TURNS YOU CAN";
    }

    private int lastTurns;

    /** The sum of a dive, line by line. */
    private final String[] sum = new String[8];
    private final int[] sumOf = new int[8];
    private int sumN;

    private void line(String s, int v) {
        if (sumN == sum.length) return;
        sum[sumN] = s;
        sumOf[sumN++] = v;
    }

    private void addUp(Dive d) {
        sumN = 0;
        int start = d.start == Spot.BACK ? 5 : d.start == Spot.HANDS ? 20 : 0, turns = d.worthAtEntry - start - d.twists * 10 - d.hoops * 10;
        line(turns == 10 ? "1 HALF TURN" : turns / 10 + " HALF TURNS", turns);
        if (start > 0) line(d.start == Spot.BACK ? "BACKWARDS" : "HANDSTAND", start);
        if (d.twists > 0) line(d.twists == 1 ? "TWIST" : d.twists + " TWISTS", d.twists * 10);
        if (d.hoops > 0) line(d.hoops == 1 ? "HOOP" : d.hoops + " HOOPS", d.hoops * 10);
        int half = Math.round(d.worthAtEntry * Dive.KEEPS[d.entry]);
        String how = d.entry == Dive.PERFECT ? "STRAIGHT IN" : d.entry == Dive.CLEAN ? "NEARLY STRAIGHT" : d.entry == Dive.ROUGH ? "CROOKED" : d.hitRock ? "HIT THE ROCK" : "FLAT";
        line(how, half - d.worthAtEntry);
        if (d.entry <= Dive.FLOP) return;
        if (d.onRing || d.onGold) line(d.onGold ? "GOLD" : "WREATH", d.onGold ? 20 : 10);
        if (d.gulls > 0) line("GULL", -Math.min(d.gulls * 5, half + (d.onGold ? 20 : d.onRing ? 10 : 0)));
    }

    /** The sum stands above the splash while the diver comes up. */
    private void tally() {
        if (state != SHOW || popT < 0 || tieT >= 0 || sumN == 0) return;
        float row = w * 0.066f, x0 = w * 0.17f, x1 = w * 0.83f, y0 = barPx() + w * 0.10f, in = Math.min(1, popT / 0.15f), was = p.alpha, tall = w * 0.042f;
        p.plain();
        p.alpha = in;
        p.box(x0 - w * 0.006f, y0 - w * 0.006f, x1 + w * 0.006f, y0 + row * (sumN + 0.5f) + w * 0.006f, Look.CLAY);
        p.box(x0, y0, x1, y0 + row * (sumN + 0.5f), Look.BLACK);
        for (int i = 0; i < sumN; i++) {
            float a = Math.max(0, Math.min(1, (popT - 0.10f - i * 0.16f) / 0.12f));
            if (a <= 0) break;
            p.alpha = in * a;
            float y = y0 + row * (i + 1) + w * 0.004f;
            String v = i == 0 ? "" + sumOf[i] : sumOf[i] < 0 ? "" + sumOf[i] : "+" + sumOf[i];
            int c = sumOf[i] < 0 ? 0xFFE0735A : i == 0 ? Look.WHITE : 0xFFFFD98A;
            float wide = Letters.width(sum[i]) * tall;
            Letters.draw(p, sum[i], x0 + w * 0.04f + wide / 2, y, tall, 0.15f, i > 0 && sumOf[i] == 0 ? 0xFFB08A70 : c);
            Letters.draw(p, v, x1 - w * 0.04f - Letters.width(v) * tall / 2, y, tall, 0.15f, i > 0 && sumOf[i] == 0 ? 0xFFB08A70 : c);
        }
        p.alpha = was;
    }

    // ---- The finger ----------------------------------------------------------------------------------------------------------------

    private float downX, downY, downT;
    private boolean swiped, picking;

    public void down(float x, float y) {
        downX = x;
        downY = y;
        downT = time;
        swiped = picking = false;
        if (wipe >= 0) {
            // Read already. A finger that stays down begins the dive as soon as the picture is clear; a tap does not.
            if (wiped && wipe <= 0.5f) wipeT = 0.31f + rest();
            early = true;
            return;
        }
        if (state == END || state == TURN) return;
        if (state == RIVAL || state == SHOW) {
            rushing = true;
            return;
        }
        if (me.state == Dive.READY && spot.starts > 1) {
            int s = startAt(x, y);
            if (s >= 0) {
                picking = true;
                if (free(s) && s != me.start) {
                    float c = me.clock;
                    me.begin(s);
                    me.clock = c;
                    if (mate != null) {
                        mate.begin(s);
                        mate.clock = c;
                    }
                    advise();
                    sound.play(Sound.TAP, 0.8f, 1.1f, 0);
                    device.tick(0.3f);
                } else sound.play(Sound.TAP, 0.4f, 0.7f, 0);
                return;
            }
        }
        boolean ready = me.state == Dive.READY;
        me.press();
        if (ready) {
            sound.play(Sound.CROUCH, 0.7f, 1, -0.2f);
            device.tick(0.25f);
        } else if (me.state == Dive.AIR) sound.play(Sound.CURL, 0.6f, 1, 0);
    }

    public void move(float x, float y) {
        if (state != READY || swiped || me.state != Dive.AIR || !spot.twist) return;
        if (Math.abs(x - downX) > w * 0.10f && Math.abs(x - downX) > Math.abs(y - downY) * 1.2f && time - downT < 0.45f) {
            swiped = true;
            me.hold = false;
            if (me.twist()) {
                sound.play(Sound.TWIST, 0.8f, 1, 0);
                device.tick(0.4f);
            }
        }
    }

    /** A finger came down while the card was still there; and when the last card was gone. */
    private boolean early;
    private float clearT = -9;

    public void cleared() { clearT = time; }

    public void up() {
        early = false;
        if (state != READY || picking) return;
        if (me.state == Dive.LOAD && downT - clearT < 0.40f && time - downT < 0.28f) {
            // The tail of a tap that was meant for the card: he stands up again.
            float c = me.clock;
            me.begin(me.start);
            me.clock = c;
            return;
        }
        if (me.state == Dive.LOAD) {
            me.release();
            leapt(me);
            if (mate != null) {
                matePilot = new Pilot(mate);
                matePilot.want = spot.partner - (me.start == Spot.HANDS ? 1 : 0);
                mate.whirl = 1.2f;
                mate.modest = true;
                me.drift = mate.drift = -0.45f;
                mate.press();
                mate.power = me.power;
                mate.release();
                // Comes down an arm's length beyond where you do.
                mate.vx = Math.max(mate.leapX(0), across() - APART - lands(me) - mate.x) / fall(mate);
            }
        } else if (me.state == Dive.AIR && me.hold) {
            me.release();
            sound.play(Sound.OPEN, 0.5f, 1, 0);
        }
    }

    private static final float APART = 2.2f;

    /** Seconds until the hands meet the water, and where that is. */
    private static float fall(Dive d) { return (d.vy + (float) Math.sqrt(d.vy * d.vy + 2 * Dive.G * Math.max(0.1f, d.y - 0.9f))) / Dive.G; }
    private float lands(Dive d) { float t = fall(d); return d.x + d.vx * t + 0.5f * spot.wind * t * t; }

    public void cancel() { up(); }

    private void leapt(Dive d) {
        sound.play(spot.plank ? Sound.PLANK : Sound.LEAP, 0.9f, 0.95f + 0.15f * d.power, -0.1f);
        sound.air(true);
        if (d == me) device.tick(0.5f);
    }

    // ---- Time -------------------------------------------------------------------------------------------------------------------------

    /** Slower in the air, where the eye needs it. */
    private float pace = 1;

    public void step(float dt) {
        time += dt;
        t += dt;
        scene.time += dt;
        mine.time += dt;
        theirs.time += dt * 1.07f;
        third.time += dt * 0.93f;
        shake = Math.max(0, shake - dt * 3);
        tickPulse = Math.max(0, tickPulse - dt * 4);
        Dive d = my ? me : foe;
        float want = d.state == Dive.AIR ? 0.62f : d.state == Dive.UNDER ? 0.85f : 1;
        pace += (want - pace) * Math.min(1, dt * (d.state == Dive.AIR ? 14 : 8));
        float go = dt * pace;
        if (!my || state == SHOW) go *= rushing ? 2.6f : my ? 1 : 1.15f;
        scene.water.level = spot.sea(d.clock);
        scene.water.step(go);
        if (state == END) ended += dt;
        run(d, go);
        shown += (score - shown) * Math.min(1, dt * 9);
        foeShown += (foeScore - foeShown) * Math.min(1, dt * 9);
        if (popT >= 0) popT += dt * (rushing ? 2 : 1);
        others(dt);
        if (wipe >= 0) {
            wipeT += dt;
            wipe = Coach.sweep(wipeT, rest());
            if (wipe >= 0.5f && !wiped) {
                wiped = true;
                if (swap) my = !my;
                swap = false;
                turn();
                frameNow(true, 0);
            }
            if (wipe >= 1) {
                wipe = -1;
                cleared();
                if (early) down(downX, downY);
                early = false;
            }
        }
        frameNow(false, dt);
    }

    /** A card covers the picture. */
    public boolean carded() { return wipe >= 0 && wipe <= 0.5f; }

    /** How long the card with whose turn it is stays. */
    private float rest() { return level.contest ? 0.60f : 0.42f; }

    private void run(Dive d, float go) {
        int was = d.state;
        if (state == RIVAL && wipe < 0) {
            pilot.step(go);
            if (was != Dive.AIR && d.state == Dive.AIR) leapt(d);
            if (was == Dive.READY && d.state == Dive.LOAD) sound.play(Sound.CROUCH, 0.5f, 0.9f, -0.2f);
        }
        was = d.state;
        d.pose = my && time > 4 && d.state == Dive.READY && d.t % 6 > 4.2f ? Body.LOOK_ : Body.STAND;
        d.step(go);
        track.see(d);
        if (my && mate != null) {
            int mw = mate.state;
            if (matePilot != null && mate.state == Dive.AIR) matePilot.step(go);
            mate.step(go);
            if (mw == Dive.AIR && mate.state == Dive.UNDER) {
                mateTurns = turns(mate);
                scene.water.splash(across() - mate.entryX, mate.entry, mate.entryV);
                sound.splash(mate.entry, 0.5f, 0.5f);
                if (state == SHOW) settle();
            }
        }
        Figure f = my ? mine : theirs;
        if (d.state == Dive.AIR) {
            f.face = d.hold ? Figure.EFFORT : Figure.CALM;
            // The wind of the fall, in the body's own directions.
            float c = (float) Math.cos(d.roll), s = (float) Math.sin(d.roll), k = -d.vy * 0.12f;
            f.windX = Math.max(-1.2f, Math.min(1.2f, -s * k * (float) Math.cos(d.yaw)));
            f.windY = Math.max(-0.4f, Math.min(1.2f, c * k));
            int n = d.halves();
            if (n > lastHalves) {
                lastHalves = n;
                tickPulse = 1;
                sound.turn(n);
                if (my) device.tick(0.2f);
            }
            if (d.nowHoop >= 0) {
                sound.play(Sound.HOOP, 0.9f, 1, 0.1f);
                tickPulse = 1;
                if (my) device.tick(0.5f);
            }
            if (d.nowGull >= 0) {
                sound.play(Sound.GULL, 0.9f, 1.1f, 0.2f);
                shake = 0.4f;
            }
        } else {
            f.windX *= 0.9f;
            f.windY *= 0.9f;
        }
        if (was == Dive.AIR && d.state == Dive.UNDER) landed(d, f);
        if (was == Dive.UNDER && d.state == Dive.UP) {
            scene.water.stir(d.x + 0.2f);
            sound.play(Sound.RISE, 0.5f, 1, 0.1f);
            f.face = over && my && !won ? Figure.SAD : d.entry >= Dive.CLEAN ? Figure.GLAD : d.entry == Dive.FLOP ? Figure.HURT : Figure.CALM;
        }
        if (state == SHOW && d.state == Dive.UP && d.t > (tieT >= 0 ? 1.7f : 0.7f + 0.16f * sumN + (my && level.number < 10 ? 0.5f : 0)) && wipe < 0) next();
    }

    private void landed(Dive d, Figure f) {
        scene.water.splash(d.entryX, d.entry, d.entryV);
        sound.air(false);
        sound.splash(d.entry, 1, 0.05f);
        if (d.entry == Dive.FLOP) {
            f.face = Figure.HURT;
            shake = my ? 1 : 0.5f;
        }
        int pts = d.points();
        meTurns = turns(d);
        addUp(d);
        if (my) {
            device.tick(d.entry == Dive.FLOP ? 1 : d.entry == Dive.PERFECT ? 0.8f : 0.5f);
            used |= 1 << d.start;
            if ((spot.starts & ~used) == 0) used = 0;
            score += pts;
            gotHow[gotN % 12] = d.entry;
            gotWhy[gotN % 12] = d.entry < Dive.CLEAN ? Coach.wrong(d) : null;
            gotBest[gotN % 12] = Math.round(d.worthAtEntry * 1.5f) + (d.entry > Dive.FLOP ? pts - Math.round(d.worthAtEntry * Dive.KEEPS[d.entry]) : 0);
            got[gotN++ % 12] = pts;
            lastBad = d.entry < Dive.CLEAN;
            lastWrong = lastBad ? Coach.wrong(d) : null;
            lastPerfect = d.entry == Dive.PERFECT;
            lastTurns = d.halves();
            flops = d.entry == Dive.FLOP ? flops + 1 : 0;
            track.points = pts;
            if (pts > top.points) top.copy(track);
        } else {
            foeUsed |= 1 << d.start;
            if ((spot.starts & ~foeUsed) == 0) foeUsed = 0;
            foeScore += pts;
            foeHow[foeN % 12] = d.entry;
            foeGot[foeN++ % 12] = pts;
        }
        pop = Integer.toString(pts);
        popHow = d.entry;
        popT = 0;
        popX = d.entryX;
        popY = 0;
        state = SHOW;
        t = 0;
        rushing = false;
        if (my && mate != null) {
            // The verdict waits for the partner.
            if (mate.state != Dive.AIR) settle();
            return;
        }
        judge();
        sound.result(d.entry, d.onRing || d.onGold, my);
        d.glad = d.entry >= Dive.CLEAN && tieT < 0 && !(over && my && !won);
    }

    private static int turns(Dive d) { return Math.round((d.roll - d.from) / (float) Math.PI); }

    /** Both are in the water: twenty more if both went in well with as many turns. */
    private void settle() {
        if (me.entry > Dive.FLOP && mate.entry > Dive.FLOP && meTurns == mateTurns) {
            synced = true;
            score += 20;
            line("TOGETHER", 20);
            int i = (gotN + 11) % 12;
            got[i] += 20;
            gotBest[i] += 20;
            pop = Integer.toString(got[i]);
            track.points = got[i];
            if (got[i] > top.points) top.copy(track);
        }
        judge();
        sound.result(me.entry, synced, true);
        me.glad = me.entry >= Dive.CLEAN && !(over && !won);
        mate.glad = (synced || mate.entry >= Dive.CLEAN && me.entry > Dive.FLOP) && !(over && !won);
    }

    private int meTurns, mateTurns;

    /** Is it decided? */
    private void judge() {
        if (!level.contest) {
            if (score >= goal) { over = true; won = true; }
            else if (gotN >= DIVES) { over = true; won = false; }
            return;
        }
        boolean last = gotN >= DIVES && foeN >= DIVES && gotN == foeN;
        if (last && score != foeScore) { over = true; won = score > foeScore; }
        else if (last) {
            tieT = 0;
            sound.tie();
        }
        // The rival has no dive left and is already behind.
        else if (foeN >= DIVES && gotN == foeN - 1 && score > foeScore) { over = true; won = true; }
    }

    private void next() {
        if (over) {
            state = END;
            t = 0;
            ended = 0;
            sound.end(won);
            mine.face = won ? Figure.GLAD : Figure.SAD;
            return;
        }
        if (level.contest) {
            // The other one steps up behind the border, not before.
            if (my) round++;
            swap = true;
        } else round++;
        state = TURN;
        wipe = wipeT = 0;
        wiped = false;
        sound.play(Sound.TURN, 0.5f, 1, 0);
    }

    /** Those who wait on the tower watch and feel with it. */
    private void others(float dt) {
        if (foe == null) return;
        Dive d = my ? me : foe;
        Figure f = my ? theirs : mine;
        float[] to = d.state == Dive.AIR || d.state == Dive.LOAD ? Body.LOOK_ : Body.STAND;
        f.face = Figure.CALM;
        if (state == SHOW && d.state == Dive.UP) {
            boolean good = d.entry >= Dive.CLEAN;
            to = good ? Body.SAD : Body.CHEER;
            f.face = good ? Figure.SAD : Figure.GLAD;
            if (popHow == Dive.ROUGH) { to = Body.LOOK_; f.face = Figure.CALM; }
        }
        if (tieT >= 0 && state == SHOW) {
            // Level: neither glad nor sorry.
            to = Body.LOOK_;
            f.face = Figure.EFFORT;
        }
        waiting.go(to, 6, dt);
    }

    // ---- The camera ----------------------------------------------------------------------------------------------------------------------

    private float barPx() { return insetTop + Math.min(w * 0.235f, h * 0.115f); }

    /** Where a partner's own zero lies. */
    public float across() { return 6.6f; }

    /** Three dives each and still level. */
    private boolean tied() { return foe != null && foeN >= DIVES && gotN >= DIVES && !over; }

    private float tieT = -1;

    private void frameNow(boolean at, float dt) {
        Dive d = my ? me : foe;
        float bar = barPx() / h, tall = d.start == Spot.HANDS ? 0.35f : 0, high = d.state >= Dive.AIR ? Math.min(d.y, spot.high + 1.6f) + 1.35f + tall * 0.5f : spot.high + 2.5f + tall * 0.7f;
        float low = -1.95f - spot.swell * 0.6f, least = 6.9f;
        // Room below for the choice of a start, so that it hides nothing in the water.
        boolean pick = my && d.state < Dive.AIR && spot.starts > 1;
        float foot = pick ? (insetBottom + w * 0.275f) / h : 0;
        if (pick) low += 1.5f;
        if (d.state >= Dive.UNDER) high = 4.4f;
        float span = Math.max(least, (high - low) / (1 - bar - foot)), wide = span * w / h;
        // Always room for the leap itself.
        float need = d.state >= Dive.UNDER ? 3.4f : spot.partner > 0 ? across() + 2.1f : Math.min(4.6f, 1.0f + Math.max(2.4f, spot.ringX + spot.ringGo + 0.7f));
        // And for the one who waits behind.
        boolean both = foe != null && spot.swing == 0;
        if (both && d.state < Dive.AIR) need += 0.6f;
        if (wide < need && d.state < Dive.AIR) span *= Math.min(both ? 1.30f : 1.18f, need / wide);
        if (spot.partner > 0) {
            // Both of them, all the way.
            float apart = d.state < Dive.AIR ? across() + 2.1f : Math.abs(across() - mate.x - d.x) + 2.4f;
            span = Math.max(span, apart * h / w);
        }
        wide = span * w / h;
        float cx, cy = low + span / 2;
        if (spot.partner > 0) cx = d.state < Dive.AIR ? across() / 2 : (across() - mate.x + d.x) / 2;
        else if (d.state < Dive.AIR) cx = wide / 2 - (both ? 1.70f : Math.min(1.05f, wide * 0.27f));
        else {
            float to = d.state == Dive.AIR ? d.x + d.vx * Math.min(0.5f, d.left()) : d.x + 0.35f;
            cx = Math.max(wide / 2 - 1.35f, to);
        }
        if (pick) low = Math.min(low - 1.5f, low - foot * span);
        float s = h / span, e = at ? 1 : 1 - (float) Math.exp(-dt * (d.state == Dive.AIR ? 3.4f : d.state >= Dive.UNDER ? 2.2f : 4));
        // Zoom and place ease together, so that the water never leaves the bottom of the picture.
        scene.scale += (s - scene.scale) * e;
        scene.camX += (cx - scene.camX) * e;
        float bottom = scene.bottom(), want = low;
        float now = at ? want : bottom + (want - bottom) * e;
        scene.camY = now + h * 0.5f / scene.scale;
        // Never let the diver leave through the top.
        if (d.state == Dive.AIR) {
            float over = d.y + 1.0f - (scene.camY + h * (0.5f - bar) / scene.scale);
            if (over > 0) scene.camY += over;
        }
        slideX = scene.camX * scene.scale;
        slideY = -scene.camY * scene.scale;
    }

    // ---- Drawing ------------------------------------------------------------------------------------------------------------------------------

    public void draw() {
        Look k = scene.k;
        Dive d = my ? me : foe;
        float jolt = shake > 0 ? (float) Math.sin(time * 70) * shake * shake * w * 0.008f : 0;
        scene.metres(jolt);
        scene.back();
        scene.tower(d);
        if (mate != null) scene.mirrored(across(), mate);
        int passed = 0, got = 0;
        for (int i = 0; i < spot.hoopX.length; i++) if (d.passed(i)) passed |= 1 << i;
        for (int i = 0; i < spot.hoopX.length; i++) if (d.passed(i) && Math.abs(hoopMiss(d, i)) < spot.hoopR[i]) got |= 1 << i;
        scene.hoops(false, passed, got);
        if (state == READY && me.state <= Dive.LOAD && wipe < 0) scene.path(me, me.state == Dive.LOAD ? me.power : 0.15f);
        Figure f = my ? mine : theirs;
        // Who waits stands further in.
        if (foe != null && spot.swing == 0) {
            Figure o = my ? theirs : mine;
            scene.stander(o, waiting, -1.28f, spot.edgeY(d.clock), 0.12f, state == SHOW && waiting.now[Body.ARM0] > 1.6f && popHow < Dive.CLEAN ? 0.10f * Math.abs((float) Math.sin(time * 7)) : 0);
        }
        // The round picture at the end has the diver in it; nobody is there twice.
        gone = state == END ? Math.max(0, 1 - ended / 0.25f) : 1;
        trail(d);
        scene.gulls(d);
        if (mate != null && my) {
            p.push();
            p.move(across(), 0);
            p.scale(-1, 1);
            diver(third, mate, false);
            p.pop();
        }
        diver(f, d, false);
        scene.hoops(true, passed, got);
        scene.ring(false, d.clock);
        scene.water.draw(p, k, scene.left(), scene.right(), scene.bottom(), 0);
        // Below the surface everything changes its colours.
        boolean see = my && d.state == Dive.AIR && spot.mirror > 0 && level.number < 40;
        if (see || d.state >= Dive.UNDER || d.y < 1.3f) {
            scene.under(d.state >= Dive.UNDER ? d.x : d.state == Dive.AIR ? d.x : 0);
            if (see) {
                d.foresee(ahead);
                float clear = spot.mirror * Math.min(1, d.t * 5);
                if (spot.mirror < 1) clear *= 0.75f + 0.25f * (float) Math.sin(time * 4);
                if (ahead.entry >= 0) scene.mirror(ahead, ahead.entry, clear);
            }
            if (d.state >= Dive.UNDER || d.y < 1.3f) diver(f, d, true);
            if (mate != null && my && mate.y < 1.3f) {
                p.push();
                p.move(across(), 0);
                p.scale(-1, 1);
                diver(third, mate, true);
                p.pop();
            }
            scene.everywhere();
        }
        scene.ring(true, d.clock);
        scene.water.drawSplash(p, k);
        numbers(d);
        tally();
        scene.metres(jolt);
        if (spot.wind != 0) wind();
        p.plain();
        if (state == READY && me.state == Dive.READY && spot.starts > 1 && wipe < 0) starts(k);
        bar(k);
        words(k);
        if (tieT >= 0 && state == SHOW) level(k);
        if (state == END) end(k);
        if (wipe >= 0) border(k);
    }

    private float gone = 1;

    private void diver(Figure f, Dive d, boolean sunk) {
        float was = p.alpha;
        p.alpha *= gone;
        if (gone > 0) scene.diver(f, d, sunk);
        p.alpha = was;
    }

    private float hoopMiss(Dive d, int i) { return hoopX(d, i) - spot.hoopX[i]; }

    /** Where the diver crossed the hoop's height. */
    private float hoopX(Dive d, int i) {
        for (int j = track.n - 1; j > 0; j--) if (track.at[j - 1][1] >= spot.hoopY[i] && track.at[j][1] < spot.hoopY[i]) {
            float a = track.at[j - 1][1], b = track.at[j][1], q = (a - spot.hoopY[i]) / Math.max(1e-3f, a - b);
            return track.at[j - 1][0] + (track.at[j][0] - track.at[j - 1][0]) * q;
        }
        return d.x;
    }

    /** What the diver leaves in the air. */
    private void trail(Dive d) {
        if (d.state < Dive.AIR || track.n < 2) return;
        int kind = my ? save.worn[Gear.TRAIL] : 0;
        float fade = d.state == Dive.AIR ? 1 : Math.max(0, 1 - d.t * 1.6f - (d.state == Dive.UP ? 1 : 0));
        if (fade <= 0) return;
        float was = p.alpha;
        p.alpha *= fade;
        for (int i = 0; i < track.n - 2; i++) mote(p, scene.k, kind, track.at[i][0], track.at[i][1], i, 1, time);
        p.alpha = was;
    }

    /** One piece of a trail; y up. */
    static void mote(Pen p, Look k, int kind, float x, float y, int i, float s, float time) {
        int c = k.ground == Look.CREAM ? 0xFFB98A3A : k.extra;
        switch (kind) {
            case 1:
                p.leaf(x - 0.05f * s, y, i * 1.9f, 0.17f * s, 0.07f * s, 0xFF6E7F35);
                p.leaf(x, y, i * 1.9f + 2.4f, 0.14f * s, 0.06f * s, 0xFF6E7F35);
                break;
            case 2:
                for (int q = 0; q < 5; q++) p.leaf(x, y, i * 0.7f + q * 1.257f, 0.11f * s, 0.05f * s, Look.OCHRE);
                break;
            case 3: {
                float d = i % 2 == 0 ? 1 : -1;
                p.leaf(x - 0.11f * s * d, y, d > 0 ? 0 : 3.14f, 0.22f * s, 0.10f * s, k.wall);
                p.leaf(x - 0.09f * s * d, y, d > 0 ? 2.5f : 0.64f, 0.09f * s, 0.05f * s, k.wall);
                p.leaf(x - 0.09f * s * d, y, d > 0 ? 3.78f : -0.64f, 0.09f * s, 0.05f * s, k.wall);
                p.dot(x + 0.06f * s * d, y + 0.01f * s, 0.012f * s, k.wallLine);
                break;
            }
            case 4:
                for (int q = 0; q < 6; q++) p.leaf(x, y, i * 0.4f + q * 1.047f, 0.10f * s, 0.075f * s, q % 2 == 0 ? k.red : c);
                p.dot(x, y, 0.025f * s, Look.OCHRE);
                break;
            case 5:
                p.stroke(new float[]{x - 0.09f * s, y + 0.10f * s, x + 0.03f * s, y + 0.02f * s, x - 0.03f * s, y - 0.02f * s, x + 0.08f * s, y - 0.12f * s}, 0.05f * s, 0.06f * s, 0.01f * s, i % 2 == 0 ? Look.OCHRE : k.red);
                break;
            default:
                p.dot(x, y, 0.030f * s, c);
        }
    }

    private void wind() {
        float dir = spot.wind > 0 ? 1 : -1, l = scene.left(), wide = scene.right() - l;
        int c = scene.k.ground == Look.BLACK ? 0xFFA48E70 : scene.k.extra;
        for (int i = 0; i < 7; i++) {
            float u = (time * 0.35f + i * 0.377f) % 1.3f - 0.15f, x = dir > 0 ? l + u * wide : l + (1 - u) * wide, y = 1.4f + (i * 1.31f) % (spot.high + 0.6f), s = 0.55f + 0.1f * (i % 3);
            float was = p.alpha;
            p.alpha *= Math.min(1, Math.min(u + 0.15f, 1.15f - u) * 5);
            p.stroke(new float[]{x - dir * s, y, x - dir * s * 0.4f, y + 0.06f, x, y, x + dir * 0.12f, y + 0.10f, x + dir * 0.03f, y + 0.17f, x - dir * 0.04f, y + 0.10f}, 0.01f, 0.035f, 0.015f, c);
            p.alpha = was;
        }
    }

    /** The count beside the diver, and the verdict where he went in. */
    private void numbers(Dive d) {
        p.plain();
        Look k = scene.k;
        if (d.state == Dive.AIR && d.t > 0.15f && !told) {
            int v = d.worth();
            if (v > 0) {
                boolean enough = my && enough(v);
                float tall = w * (0.066f + 0.022f * tickPulse), y = scene.toY(d.y) + tall * 0.5f;
                // Clear of a stretched body; with a partner, halfway between the two once they come close.
                float beside = mate != null && my ? Math.min(1.75f, (across() - mate.x - d.x) * 0.5f) : 1.75f, x = scene.toX(d.x + beside);
                x = Math.min(x, w - tall * Letters.width("" + v) * 0.5f - w * 0.07f);
                if (enough) wreathNumber(k, "" + v, x, y, tall);
                else number(k, "" + v, x, y, tall, k.ground == Look.CREAM ? Look.BLACK : k.extra);
            }
        }
        if (popT >= 0 && state != END && tieT < 0) {
            float e = Math.min(1, popT / 0.22f), over = 1 + 0.35f * (float) Math.sin(e * Math.PI);
            float gone = Math.max(0, (popT - 1.25f) / 0.35f);
            if (gone < 1) {
                float tall = w * 0.115f * e * over, x = scene.toX(popX), y = scene.toY(1.75f + 0.25f * e);
                x = Math.max(w * 0.2f, Math.min(w * 0.8f, x));
                float was = p.alpha;
                p.alpha = 1 - gone;
                if (popHow == Dive.PERFECT) wreathNumber(k, pop, x, y, tall);
                else if (popHow == Dive.FLOP) {
                    // White in red, which reads on the clay and before any splash.
                    Letters.draw(p, pop, x, y, tall, 0.44f, Look.BLACK);
                    Letters.draw(p, pop, x, y, tall, 0.36f, Look.RED);
                    Letters.draw(p, pop, x, y, tall, 0.135f, Look.WHITE);
                } else number(k, pop, x, y, tall, popHow == Dive.ROUGH ? (k.ground == Look.CREAM ? 0xFF6A5A48 : 0xFFC9B79A) : k.ground == Look.CREAM ? Look.BLACK : k.extra);
                p.alpha = was;
            }
        }
    }

    private boolean enough(int v) {
        if (!level.contest) return score + v >= goal;
        return foeN >= DIVES && score + v > foeScore;
    }

    /** Level after three dives: the two scores with an equals sign, and one more dive each. */
    private void level(Look k) {
        tieT += 1 / 60f;
        float e = Math.min(1, tieT / 0.25f), tall = w * 0.15f * e * (1 + 0.3f * (float) Math.sin(e * Math.PI)), y = h * 0.40f, q = tall * 0.30f;
        if (tall < 2) return;
        p.plain();
        float side = Letters.width("" + score) * tall * 0.5f + tall * 0.75f;
        // A frieze across the picture, like the one the score stands on.
        int clay = k.ground == Look.BLACK ? k.skin : k.ground;
        float mid = y - tall * 0.5f, half = tall * 1.35f, key = w * 0.034f * e;
        p.box(-2, mid - half, w + 2, mid + half, Look.BLACK);
        for (int i = -1; i < 2; i += 2) {
            Deco.meander(p, -2, w + 2, mid + i * (half - key * 0.95f) - key * 0.5f, key, 0, clay);
            p.box(-2, mid + i * half - key * 0.06f, w + 2, mid + i * half + key * 0.06f, clay);
        }
        number(k, "" + score, w * 0.5f - side, y, tall, 0xFFFFD98A);
        number(k, "" + foeScore, w * 0.5f + side, y, tall, 0xFFFFD98A);
        for (int i = -1; i < 2; i += 2) p.line(w * 0.5f - q, y - tall * 0.5f + i * tall * 0.13f, w * 0.5f + q, y - tall * 0.5f + i * tall * 0.13f, tall * 0.13f, Look.WHITE);
    }

    /** Edged, so that it reads on clay, gloss and people alike. */
    private void number(Look k, String s, float x, float y, float tall, int col) {
        if (tall < 2) return;
        int edge = k.ground == Look.CREAM ? Look.CREAM : Look.BLACK;
        Letters.draw(p, s, x, y, tall, 0.30f, edge);
        Letters.draw(p, s, x, y, tall, 0.135f, col);
    }

    private void wreathNumber(Look k, String s, float x, float y, float tall) {
        if (tall < 2) return;
        float r = tall * (0.62f + 0.20f * s.length());
        Deco.wreath(p, x, y - tall * 0.48f, r + tall * 0.03f, Look.BLACK, Look.BLACK, 1);
        Deco.wreath(p, x, y - tall * 0.48f, r, Look.OCHRE, k.red, 1);
        number(k, s, x, y, tall, k.ground == Look.CREAM ? 0xFF7A4E10 : 0xFFFFD98A);
    }

    // ---- The frieze with the score -----------------------------------------------------------------------------------------------------------

    private final Figure bust = new Figure();

    private void bar(Look k) {
        float hBar = barPx(), key = w * 0.034f, body = hBar - insetTop * 0.55f, mid = insetTop * 0.75f + (hBar - insetTop * 0.75f) * 0.50f;
        int dark = Look.BLACK, clay = k.ground == Look.BLACK ? k.skin : k.ground == Look.CREAM ? Look.CREAM : k.ground;
        p.box(-2, -2, w + 2, hBar, dark);
        p.box(-2, hBar, w + 2, hBar + key * 1.42f, k.ground);
        Deco.meander(p, -2, w + 2, hBar + key * 0.30f, key, -(slideX * 0.5f) % (key / 5 * 6), k.ground == Look.BLACK ? clay : dark);
        p.box(-2, hBar + key * 1.42f, w + 2, hBar + key * 1.54f, k.ground == Look.BLACK ? clay : dark);
        float tall = w * 0.098f, u = w * 0.01f;
        // You on the left; on the right the rival, or the wreath with what is needed.
        // Tapping yourself leads out.
        p.stroke(new float[]{w * 0.032f, mid - w * 0.020f, w * 0.015f, mid, w * 0.032f, mid + w * 0.020f}, 2, false, w * 0.008f, w * 0.008f, w * 0.008f, clay);
        head(mine, w * 0.105f, mid + u * 1.5f, w * 0.30f, 0, my || !level.contest ? 1 : 0.55f, clay);
        int s = Math.round(shown), f = Math.round(foeShown);
        boolean lead = level.contest ? score > foeScore : score >= goal;
        Letters.draw(p, "" + s, w * 0.315f, mid + tall * 0.42f, tall, 0.14f, lead ? 0xFFFFD98A : Look.WHITE);
        pips(gotN, w * 0.315f, mid + tall * 0.72f, my && state != END);
        if (level.contest) {
            head(theirs, w * 0.895f, mid + u * 1.5f, w * 0.30f, (float) Math.PI, my ? 0.55f : 1, clay);
            Letters.draw(p, "" + f, w * 0.685f, mid + tall * 0.42f, tall, 0.14f, foeScore > score ? 0xFFFFD98A : Look.WHITE);
            pips(foeN, w * 0.685f, mid + tall * 0.72f, !my && state != END);
            p.leaf(w * 0.5f, mid + tall * 0.42f, -1.57f, tall * 0.84f, tall * 0.13f, clay);
        } else {
            // How full: a branch that puts out leaves until it closes round the goal.
            float x0 = w * 0.475f, x1 = w * 0.715f, y = mid;
            int n = 9;
            p.line(x0, y, x1, y, u * 0.35f, clay);
            float part = Math.min(1, shown / Math.max(1, goal));
            for (int i = 0; i < n; i++) {
                boolean on = part * n >= i + 0.98f;
                float x = x0 + (x1 - x0) * i / n;
                int c = on ? 0xFF8C9A45 : 0xFF3A2A20;
                p.leaf(x, y, -0.75f, u * 4.6f, u * 1.7f, c);
                p.leaf(x, y, 0.75f, u * 4.6f, u * 1.7f, c);
            }
            float r = w * 0.092f, gx = w * 0.86f;
            Deco.wreath(p, gx, y, r, lead ? Look.OCHRE : 0xFF8C9A45, k.red, 1);
            float gt = tall * (goal > 99 ? 0.60f : 0.70f);
            Letters.draw(p, "" + goal, gx, y + gt * 0.5f, gt, 0.14f, lead ? 0xFFFFD98A : Look.WHITE);
        }
    }

    /** The dives left, as small divers: used ones have gone in. */
    private void pips(int gone, float x, float y, boolean now) {
        int n = Math.max(DIVES, level.contest ? Math.max(gotN, foeN) : 0);
        if (level.contest && gotN >= DIVES && foeN >= DIVES && !over) n = Math.max(gotN, foeN) + (gotN == foeN ? 1 : 0);
        float g = w * 0.030f;
        for (int i = 0; i < n; i++) {
            float px = x + (i - (n - 1) / 2f) * g;
            boolean next = i == gone && now;
            float r = w * (next ? 0.0085f + 0.0015f * (float) Math.sin(time * 5) : 0.0065f);
            if (i < gone) p.dot(px, y, r, 0xFF5A3A28);
            else p.dot(px, y, r, next ? Look.OCHRE : Look.WHITE);
        }
    }

    private void head(Figure f, float x, float y, float s, float yaw, float bright, int clay) {
        float r = w * 0.068f;
        p.dot(x, y - w * 0.004f, r, clay);
        if (bright < 1) p.dot(x, y - w * 0.004f, r, 0x66000000);
        bust.who = f.who;
        bust.hat = f.hat;
        bust.bandColour = f.bandColour;
        bust.face = f.face;
        bust.time = f.time;
        bust.windX = bust.windY = 0;
        p.push();
        p.move(x, y + w * 0.010f);
        p.scale(s * 1.12f, -s * 1.12f);
        bust.bust(p, scene.k.ground == Look.CREAM || scene.k.ground == Look.BLACK ? Look.DAY : scene.k, yaw);
        p.pop();
        p.ring(x, y - w * 0.004f, r, w * 0.006f, bright < 1 ? 0xFF6A4A34 : Look.WHITE);
    }

    // ---- The choice of a start -------------------------------------------------------------------------------------------------------------------

    private final Body small = new Body();

    private float startX(int i) {
        int n = Integer.bitCount(spot.starts);
        return w * 0.5f + (i - (n - 1) / 2f) * w * 0.27f;
    }

    private float startY() { return h - insetBottom - w * 0.135f; }

    private int startAt(float x, float y) {
        int n = Integer.bitCount(spot.starts);
        for (int i = 0; i < n; i++) if (Math.abs(x - startX(i)) < w * 0.125f && Math.abs(y - startY()) < w * 0.13f) return i;
        return -1;
    }

    private static final String[] MORE = {"", "+5", "+20"};

    private void starts(Look k) {
        int n = Integer.bitCount(spot.starts);
        for (int i = 0; i < n; i++) {
            boolean on = me.start == i, can = free(i);
            float x = startX(i), y = startY(), r = w * (on ? 0.124f : 0.108f);
            int face = on ? Look.CLAY : 0xFF8A4A26;
            if (!can) face = 0xFF3A2A20;
            p.dot(x, y, r + w * 0.010f, on ? Look.WHITE : Look.BLACK);
            p.dot(x, y, r, face);
            small.set(i == Spot.HANDS ? Body.HANDSTAND : Body.STAND);
            p.push();
            p.move(x - (MORE[i].length() > 0 ? r * 0.26f : 0), y);
            float s = r * 0.92f;
            p.scale(s, -s);
            if (i == Spot.HANDS) p.turn((float) Math.PI);
            p.move(0, i == Spot.HANDS ? -0.20f : 0.12f);
            bust.who = mine.who;
            bust.hat = mine.hat;
            bust.wrap = mine.wrap;
            bust.face = Figure.CALM;
            bust.draw(p, Look.DAY, false, small, i == Spot.FRONT ? 0 : (float) Math.PI);
            p.pop();
            // Small arrow: which way he turns.
            if (MORE[i].length() > 0) Letters.draw(p, MORE[i], x + r * 0.46f, y + r * 0.22f, r * 0.46f, 0.17f, can ? Look.BLACK : 0xFF8A7A6A);
            if (!can) {
                p.line(x - r * 0.62f, y - r * 0.62f, x + r * 0.62f, y + r * 0.62f, r * 0.07f, 0xFF8A7A6A);
            }
        }
    }

    // ---- Words, few and early ---------------------------------------------------------------------------------------------------------------------

    /** A word is up while the diver flies; the count waits, or the two would read as one. */
    private boolean told;

    private void words(Look k) {
        told = false;
        String s = null;
        boolean known = save.done[level.number] > 0;
        if ((state == RIVAL || state == READY && me.state == Dive.READY) && wipe < 0) coachIn = Math.min(1, coachIn + 1 / 15f);
        else if (coachIn > 0) coachIn = Math.max(0, coachIn - 1 / 10f);
        if ((state == READY || state == RIVAL) && coachIn > 0) {
            float foot = h - insetBottom - w * (state == READY && spot.starts > 1 ? 0.285f : 0.05f);
            p.plain();
            coach.draw(p, w * 0.045f, w * 0.955f, foot, w * 0.185f, coachIn, time);
        }
        if (wipe >= 0 || state == END) return;
        if (state == READY && !known) {
            boolean teach = level.number < 3 || flops >= 2 && level.number < 10;
            if (me.state == Dive.READY) s = level.number == 0 ? "HOLD" : null;
            else if (me.state == Dive.LOAD) s = level.number < 2 ? "LET GO" : null;
            else if (me.state == Dive.AIR && teach && level.number > 0) {
                int n = Math.round((ahead.roll - me.from) / (float) Math.PI);
                if (me.hold) s = ahead.entry >= Dive.CLEAN && n >= 2 ? "LET GO" : "HOLD";
                else if (n < 2 && me.left() > 0.7f && me.t > 0.12f) s = "HOLD";
            }
        }
        if (s == null) return;
        told = me.state == Dive.AIR;
        float tall = w * (s.length() < 8 ? 0.088f : 0.056f);
        while (Letters.width(s) * tall > w * 0.68f) tall *= 0.95f;
        float y = barPx() + w * 0.10f + tall;
        float x = w * 0.61f;
        if (mate != null) {
            // Between the two towers.
            x = w * 0.5f;
            y = scene.toY(spot.high - 0.9f);
        }
        number(k, s, x, y, tall, k.ground == Look.CREAM ? Look.BLACK : Look.WHITE);
        if (level.number == 0 && me.state <= Dive.LOAD) hand(w * 0.72f, h * 0.60f, me.state == Dive.LOAD ? 1 : Math.max(0, (float) Math.sin(time * 3)));
    }

    /** A hand that presses. */
    private void hand(float x, float y, float in) {
        float s = w * 0.0042f * (1 - 0.10f * in);
        if (in > 0.3f) p.ring(x, y, w * 0.07f * in, w * 0.008f, Look.WHITE);
        p.push();
        p.move(x, y);
        p.scale(s, s);
        for (int q = 0; q < 2; q++) {
            float g = q == 0 ? 3.0f : 0;
            int c = q == 0 ? Look.BLACK : Look.WHITE;
            p.stroke(new float[]{0, 3, 2, 14, 6, 30}, 8 + g, 10 + g, 12 + g, c);
            p.shape(14, 38, new float[]{0 - g / 2, 28, 8, 22 - g / 2, 26 + g / 2, 24, 32 + g / 2, 36, 28 + g / 2, 54 + g / 2, 10, 56 + g / 2, 2 - g / 2, 44}, true, c);
            p.stroke(new float[]{4, 44, -6, 34, -10, 28}, 9 + g, 9 + g, 6 + g, c);
        }
        for (int i = 0; i < 3; i++) p.stroke(new float[]{13 + i * 6, 24, 14 + i * 6, 34}, 2, false, 1, 1.4f, 0.8f, Look.BLACK);
        p.pop();
    }

    // ---- The end --------------------------------------------------------------------------------------------------------------------------------------

    private final Body endBody = new Body();

    public float endR() { return Math.min(w * 0.40f, h > w * 1.8f ? h * 0.25f : h * 0.18f); }
    public float endY() { return Math.min(h * 0.47f, buttonY() - w * 0.37f - endR()); }
    public float buttonY() { return Math.min(h * 0.47f + endR() + w * 0.38f, h - insetBottom - w * 0.22f); }

    /** The round picture from the inside of a cup: the winner, or a sorry diver. */
    private void end(Look k) {
        float e = Math.min(1, ended / 0.4f);
        e = 1 - (1 - e) * (1 - e) * (1 - e);
        float x = w * 0.5f, y = endY(), r = endR() * e;
        p.box(-2, -2, w + 2, h + 2, (int) (0x88 * e) << 24);
        if (r < 4) return;
        p.dot(x, y, r * 1.10f, Look.BLACK);
        p.dot(x, y, r, won ? Look.CLAY : 0xFFA85A32);
        for (int i = 0; i < 44; i++) {
            double a = i * Math.PI * 2 / 44;
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            p.push();
            p.move(x + c * r * 0.93f, y + s * r * 0.93f);
            p.turn((float) a + 1.5708f);
            float q = r * 0.085f;
            p.box(-q * 0.62f, -q * 0.42f, q * 0.40f, -q * 0.22f, Look.BLACK);
            p.box(q * 0.20f, -q * 0.42f, q * 0.40f, q * 0.42f, Look.BLACK);
            p.box(-q * 0.30f, q * 0.22f, q * 0.40f, q * 0.42f, Look.BLACK);
            p.pop();
        }
        p.ring(x, y, r * 0.865f, r * 0.018f, Look.BLACK);
        float dt = 1 / 60f;
        boolean hop = won && ended > 0.35f;
        endBody.go(won ? Body.CHEER : Body.SAD, 6, dt);
        float s = r * 0.60f, jump = hop ? 0.10f * Math.max(0, (float) Math.sin((ended - 0.35f) * 6)) * Math.max(0.35f, 1 - ended * 0.1f) : 0;
        p.box(x - r * 0.70f, y + r * 0.50f, x + r * 0.70f, y + r * 0.525f, Look.BLACK);
        bust.who = mine.who;
        bust.hat = mine.hat;
        bust.wrap = mine.wrap;
        bust.time = mine.time;
        bust.windX = bust.windY = 0;
        bust.face = won ? Figure.GLAD : Figure.SAD;
        p.push();
        p.move(x - (won ? r * 0.26f : r * 0.22f), y + r * 0.50f);
        p.scale(s, -s);
        p.move(0, -endBody.floor() + jump);
        bust.draw(p, Look.DAY, false, endBody, 0.15f);
        p.pop();
        if (won) {
            // The prize, on a stand.
            float q = Math.max(0, Math.min(1, (ended - 0.45f) / 0.3f));
            q = q * (1 + 0.4f * (1 - q));
            if (had) wreathNumber(Look.DAY, "" + score, x + r * 0.42f, y + r * 0.10f, r * 0.17f * q);
            else prize(p, x + r * 0.42f, y + r * 0.02f, r * 0.27f * q, level.number, true);
            p.box(x + r * 0.38f, y + r * 0.27f, x + r * 0.46f, y + r * 0.50f, Look.BLACK);
            p.box(x + r * 0.26f, y + r * 0.25f, x + r * 0.58f, y + r * 0.29f, Look.BLACK);
        } else {
            // How much was missing.
            int need = level.contest ? foeScore : goal;
            Letters.draw(p, "" + score, x + r * 0.42f, y - r * 0.02f, r * 0.22f, 0.15f, Look.BLACK);
            p.line(x + r * 0.22f, y + r * 0.04f, x + r * 0.62f, y + r * 0.04f, r * 0.025f, Look.BLACK);
            Letters.draw(p, "" + need, x + r * 0.42f, y + r * 0.32f, r * 0.22f, 0.15f, k.red);
        }
        sums(e);
        float under = y + endR() * 1.10f;
        int spare = DIVES - gotN;
        if (won && spare > 0) Coach.edged(p, spare == 1 ? "WITH A DIVE TO SPARE" : "WITH " + spare + " DIVES TO SPARE", x, under + w * 0.070f, w * 0.038f * e, w * 0.86f, Look.WHITE);
        if (won) Coach.edged(p, had ? "WON AGAIN" : NEW_THING[Gear.PRIZE[level.number][0]], x, under + w * (spare > 0 ? 0.145f : 0.110f), w * 0.050f * e, w * 0.86f, 0xFFFFD98A);
        else {
            why();
            coach.draw(p, w * 0.045f, w * 0.955f, under + w * 0.172f, w * 0.150f, Math.min(1, ended / 0.5f), time);
        }
        if (ended > 0.5f) {
            float b = Math.min(1, (ended - 0.5f) / 0.2f), label = buttonY() + w * 0.185f;
            icon(p, won ? NEXT : AGAIN, w * 0.5f, buttonY(), w * 0.125f * b * (1 + 0.03f * (float) Math.sin(time * 4)), true);
            icon(p, ROAD, w * 0.20f, buttonY(), w * 0.078f * b, false);
            if (won) icon(p, AGAIN, w * 0.80f, buttonY(), w * 0.078f * b, false);
            Coach.edged(p, won ? "NEXT" : "TRY AGAIN", w * 0.5f, label, w * 0.042f * b, w * 0.4f, Look.WHITE);
            Coach.edged(p, "MAP", w * 0.20f, label, w * 0.036f * b, w * 0.3f, Look.WHITE);
            if (won) Coach.edged(p, "AGAIN", w * 0.80f, label, w * 0.036f * b, w * 0.3f, Look.WHITE);
        }
    }

    private static final String[] NEW_THING = {"NEW DIVER, READY TO PLAY", "NEW HAT IN YOUR WARDROBE", "NEW CLOTH IN YOUR WARDROBE", "NEW TRAIL IN YOUR WARDROBE"};

    /** The three dives as a sum, above the picture; in a contest the rival's under it. */
    private void sums(float e) {
        float from = barPx() + w * 0.055f, to = endY() - endR() * 1.10f, rows = level.contest ? 2 : 1, tall = Math.min(w * 0.135f, (to - from) / (rows + 0.15f)), y = (from + to) / 2 - rows * tall / 2;
        p.plain();
        sumRow(mine, 0, got, gotHow, gotN, score, y, tall, e, !level.contest || won);
        if (level.contest) sumRow(theirs, (float) Math.PI, foeGot, foeHow, foeN, foeScore, y + tall, tall, e, !won);
    }

    private void sumRow(Figure f, float yaw, int[] of, int[] how, int n, int all, float y, float row, float e, boolean best) {
        float t = row * 0.54f, foot = y + row * 0.5f + t * 0.5f, was = p.alpha;
        int m = Math.min(n, 5);
        float wide = row * 1.0f, gap = t * 0.42f;
        for (int i = 0; i < m; i++) wide += Letters.width("" + of[i]) * t + gap + (i > 0 ? Letters.width("+") * t * 0.7f + gap : 0);
        wide += Letters.width("- ") * t + Letters.width("" + all) * t * 1.15f + gap;
        float s = Math.min(1, w * 0.90f / wide), x = w * 0.5f - wide * s / 2;
        t *= s;
        gap *= s;
        p.alpha = was * e;
        p.box(x - row * 0.15f, y + row * 0.04f, x + wide * s + row * 0.25f, y + row * 0.96f, best ? Look.CLAY : 0xFF6A4A34);
        p.box(x - row * 0.15f + 2, y + row * 0.04f + 2, x + wide * s + row * 0.25f - 2, y + row * 0.96f - 2, Look.BLACK);
        Coach.face(p, f, x + row * 0.42f, y + row * 0.5f, row * 0.40f, yaw);
        x += row * s;
        for (int i = 0; i < m; i++) {
            if (i > 0) x = put("+", x, foot - t * 0.12f, t * 0.7f, 0xFFB08A70) + gap;
            x = put("" + of[i], x, foot, t, how[i] <= Dive.FLOP ? 0xFFE0735A : how[i] == Dive.PERFECT ? 0xFFFFD98A : Look.WHITE) + gap;
        }
        p.line(x + t * 0.05f, foot - t * 0.62f, x + t * 0.42f, foot - t * 0.62f, t * 0.12f, 0xFFB08A70);
        p.line(x + t * 0.05f, foot - t * 0.36f, x + t * 0.42f, foot - t * 0.36f, t * 0.12f, 0xFFB08A70);
        put("" + all, x + Letters.width("- ") * t * 0.8f, foot + t * 0.07f, t * 1.15f, best ? 0xFFFFD98A : Look.WHITE);
        p.alpha = was;
    }

    private float put(String s, float x, float y, float t, int col) {
        float wide = Letters.width(s) * t;
        Letters.draw(p, s, x + wide / 2, y, t, 0.15f, col);
        return x + wide;
    }

    /** What would have made the difference. */
    private void why() {
        int flat = 0, rocks = 0, rough = 0, best = 0, most = 0, need = level.contest ? foeScore + 1 : goal, n = Math.min(gotN, 12);
        String cure = null;
        for (int i = 0; i < n; i++) {
            best += gotBest[i];
            if (gotHow[i] == Dive.ROUGH) rough++;
            if (gotHow[i] > Dive.FLOP) continue;
            flat++;
            if (gotWhy[i][0].endsWith("ROCKS")) rocks++;
            // What went wrong most often; of equals the last.
            int same = 0;
            for (int j = 0; j < n; j++) if (gotHow[j] <= Dive.FLOP && gotWhy[j][1].equals(gotWhy[i][1])) same++;
            if (same >= most) { most = same; cure = gotWhy[i][1]; }
        }
        if (flat > 0) {
            String dives = flat == 1 ? "ONE DIVE " : flat + " DIVES ";
            coach.say(dives + (rocks == flat ? "HIT THE ROCKS, FOR 0" : rocks > 0 ? "PAID NOTHING" : "LANDED FLAT, FOR 0"), cure.startsWith("CROUCH") ? "CROUCH LONGER, JUMP FARTHER" : cure.startsWith("LET") ? "FEWER TURNS, OR LET GO SOONER" : cure);
        }
        else if (best >= need) coach.say("ENOUGH TURNS, NOT STRAIGHT", "STRAIGHT IN PAYS HALF AGAIN");
        else coach.say(rough > 0 ? "TOO FEW TURNS, AND CROOKED" : "GOOD DIVES, TOO FEW POINTS", spot.partner > 0 ? partnerTurns() + " HALF TURNS, LIKE YOUR PARTNER" : spot.hoopX.length > 0 ? "MORE TURNS, OR THE HOOPS" : spot.ringR > 0 ? "MORE TURNS, OR THE WREATH" : spot.starts > 1 ? "MORE TURNS, HARDER STARTS" : "CROUCH LONGER, TURN MORE");
    }

    public static final int NEXT = 0, AGAIN = 1, ROAD = 2, HAT = 3, POTS = 4, SOUND = 5, MUSIC = 6, HOME = 7;

    /** Pictures on round shards of pottery. */
    public static void icon(Pen p, int what, float x, float y, float r, boolean strong) {
        if (r < 2) return;
        int ground = strong ? Look.CLAY : Look.BLACK, ink = strong ? Look.BLACK : Look.CLAY;
        float[] o = new float[28];
        for (int q = 0; q < 2; q++) {
            float g = q == 0 ? r * 1.09f : r;
            for (int i = 0; i < 14; i++) {
                double a = i * Math.PI / 7;
                float d = g * (1 + 0.035f * (float) Math.sin(i * 2.7f + what * 1.9f));
                o[i * 2] = x + d * (float) Math.cos(a);
                o[i * 2 + 1] = y + d * (float) Math.sin(a);
            }
            p.shape(x, y, o, true, q == 0 ? (strong ? Look.BLACK : Look.CLAY) : ground);
        }
        p.ring(x, y, r * 0.86f, r * 0.03f, ink);
        p.push();
        p.move(x, y);
        p.scale(r, r);
        switch (what) {
            case NEXT: {
                // A diver going in.
                p.stroke(new float[]{-0.60f, -0.50f, -0.36f, -0.34f, -0.12f, -0.18f}, 0.07f, 0.17f, 0.20f, ink);
                p.stroke(new float[]{-0.16f, -0.21f, 0.02f, -0.08f, 0.16f, 0.06f}, 0.20f, 0.25f, 0.19f, ink);
                p.stroke(new float[]{0.12f, 0.00f, 0.36f, 0.12f, 0.58f, 0.36f}, 0.13f, 0.11f, 0.05f, ink);
                p.dot(0.20f, 0.20f, 0.125f, ink);
                up(p);
                for (int i = 0; i < 3; i++) Deco.curl(p, -0.60f + i * 0.40f, -0.62f, 0.40f, 0.26f, 0.09f, ink);
                p.pop();
                break;
            }
            case AGAIN:
                p.arc(0, 0, 0.44f, 0.44f, -0.9, 3.9, 0.14f, ink);
                p.shape(0.30f, -0.34f, new float[]{0.06f, -0.42f, 0.52f, -0.62f, 0.48f, -0.10f}, false, ink);
                break;
            case ROAD:
                for (int i = 0; i < 5; i++) p.dot(-0.42f + i * 0.21f, 0.35f * (float) Math.sin(i * 1.7f + 0.6f), i == 4 ? 0.17f : 0.09f, i == 4 ? Look.WHITE : ink);
                break;
            case HAT: {
                Figure f = new Figure();
                f.hat = Figure.HELMET;
                p.push();
                p.move(0.05f, 0.18f);
                p.scale(2.1f, -2.1f);
                f.bust(p, strong ? Look.DAY : Look.NIGHT, 0);
                p.pop();
                break;
            }
            case POTS:
                p.shape(0, 0, new float[]{-0.10f, 0.55f, -0.16f, 0.46f, -0.34f, 0.10f, -0.32f, -0.16f, -0.13f, -0.32f, -0.13f, -0.46f, -0.22f, -0.55f, 0.22f, -0.55f, 0.13f, -0.46f, 0.13f, -0.32f, 0.32f, -0.16f, 0.34f, 0.10f, 0.16f, 0.46f, 0.10f, 0.55f}, true, ink);
                for (int q = -1; q < 2; q += 2) p.stroke(new float[]{q * 0.12f, -0.46f, q * 0.38f, -0.42f, q * 0.32f, -0.12f}, 0.07f, 0.07f, 0.07f, ink);
                p.box(-0.32f, -0.10f, 0.32f, -0.03f, ground);
                p.box(-0.33f, 0.14f, 0.33f, 0.19f, ground);
                break;
            case SOUND: case MUSIC:
                // A lyre.
                for (int q = -1; q < 2; q += 2) p.stroke(new float[]{q * 0.12f, 0.42f, q * 0.46f, 0.10f, q * 0.26f, -0.30f, q * 0.42f, -0.52f}, 0.16f, 0.11f, 0.06f, ink);
                p.oval(0, 0.36f, 0.27f, 0.17f, ink);
                p.line(-0.40f, -0.34f, 0.40f, -0.34f, 0.08f, ink);
                for (int i = -1; i < 2; i++) p.line(i * 0.10f, 0.28f, i * 0.12f, -0.34f, 0.035f, ink);
                break;
            default:
                p.stroke(new float[]{0.35f, 0, -0.35f, 0}, 2, false, 0.16f, 0.16f, 0.16f, ink);
                p.shape(-0.32f, 0, new float[]{-0.10f, -0.38f, -0.58f, 0, -0.10f, 0.38f}, false, ink);
        }
        p.pop();
    }

    private static Pen up(Pen p) {
        p.push();
        p.scale(1, -1);
        return p;
    }

    /** What a dive gives, drawn about (x, y) within r. */
    public static void prize(Pen p, float x, float y, float r, int level, boolean clay) { item(p, x, y, r, Gear.PRIZE[level][0], Gear.PRIZE[level][1], clay ? Look.DAY : Look.NIGHT, 0); }

    public static void item(Pen p, float x, float y, float r, int kind, int item, Look k, float time) {
        if (r < 2) return;
        Figure f = new Figure();
        f.time = time + 1;
        p.push();
        p.move(x, y);
        p.scale(r, r);
        if (kind == Gear.DIVER || kind == Gear.HAT) {
            if (kind == Gear.DIVER) f.who = item; else f.hat = item;
            p.move(0.05f, kind == Gear.HAT ? 0.40f : 0.14f);
            p.scale(3.4f, -3.4f);
            f.bust(p, k, 0);
        } else if (kind == Gear.WRAP) {
            p.move(-0.05f, 0.05f);
            p.scale(3.0f, -3.0f);
            f.wrap = item;
            f.cloth(p, k);
        } else {
            p.scale(1, -1);
            for (int i = 0; i < 5; i++) mote(p, k, item, -0.75f + i * 0.36f, 0.45f - (i - 1.2f) * (i - 1.2f) * 0.16f, i, 2.3f, time);
        }
        p.pop();
    }

    // ---- The wipe --------------------------------------------------------------------------------------------------------------------------------------

    private void border(Look k) {
        border(p, k, wipe, w, h);
        boolean mineNext = wiped ? my : swap ? !my : my;
        int n = round;
        String dive = n >= DIVES ? "ONE MORE EACH" : "DIVE " + (n + 1) + " OF " + DIVES;
        if (!level.contest) Coach.card(p, wipe, w, h, null, 0, null, dive, goal - score > 0 ? goal - score + " TO GO" : null, -1);
        else Coach.card(p, wipe, w, h, mineNext ? mine : theirs, mineNext ? 0 : (float) Math.PI, null, mineNext ? "YOUR TURN" : "RIVAL DIVES", dive, -1);
    }

    /** The card before a level: what to reach, whom to beat, what there is to win. */
    void announce(float u, int n) {
        Level l = level != null && level.number == n ? level : Level.of(n);
        int prize = save.done[n] > 0 ? -1 : n;
        if (l.contest) {
            Figure f = new Figure();
            f.who = l.who;
            f.hat = l.hat;
            f.bandColour = l.band;
            f.time = 1;
            Coach.card(p, u, w, h, f, (float) Math.PI, "LEVEL " + (n + 1), "BEAT THIS RIVAL", "3 DIVES EACH, MOST POINTS WIN", prize);
        } else Coach.card(p, u, w, h, null, 0, "LEVEL " + (n + 1), "REACH " + (l.goal - Math.min(l.goal / 15 * 5, save.lost[n] * 5)), "IN 3 DIVES", prize);
    }

    /** An upright border of palms that passes from right to left and covers all in the middle of its way. u from 0 to 1. */
    public static void border(Pen p, Look k, float u, int w, int h) {
        float e = u * u * (3 - 2 * u), wide = w * 1.5f, x0 = w - e * (w + wide) , x1 = x0 + wide, edge = w * 0.10f;
        int ink = Look.BLACK, clay = k.ground == Look.BLACK ? k.skin : k.ground;
        p.box(x0, -2, x1, h + 2, ink);
        p.box(x0 + edge * 0.25f, -2, x0 + edge * 0.32f, h + 2, clay);
        p.box(x1 - edge * 0.32f, -2, x1 - edge * 0.25f, h + 2, clay);
        p.push();
        p.move(x0 + edge * 1.5f, 0);
        p.turn((float) Math.PI / 2);
        Deco.meander(p, 0, h, 0, edge, 0, clay);
        p.pop();
        p.push();
        p.move(x1 - edge * 0.5f, 0);
        p.turn((float) Math.PI / 2);
        Deco.meander(p, 0, h, 0, edge, 0, clay);
        p.pop();
        float s = w * 0.34f;
        for (int j = 0; j * s < h + s; j++) for (int i = 0; i < 3; i++) Deco.palm(p, x0 + wide * 0.5f + (i - 1) * s * 1.0f, (j + (i == 1 ? 0.75f : 0.25f)) * s + s * 0.3f, s * 0.72f, clay, k.red);
    }

    /** Which button of the end is at a place: NEXT, AGAIN, ROAD or -1. */
    public int button(float x, float y) {
        if (state != END || ended < 0.55f) return -1;
        if (Math.abs(y - buttonY()) < w * 0.16f) {
            if (x < w * 0.33f) return ROAD;
            if (x > w * 0.67f && won) return AGAIN;
            return won ? NEXT : AGAIN;
        }
        // Anywhere else goes on.
        float dx = x - w * 0.5f, dy = y - endY();
        return dx * dx + dy * dy < endR() * endR() ? won ? NEXT : AGAIN : -1;
    }
}
