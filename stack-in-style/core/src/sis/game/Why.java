package sis.game;

import java.util.Random;
import sis.sim.*;

/**
 * Finds out why animals fell on a turn, by trying the same drop again on copies of the pile with one thing changed: with everybody asleep, let go
 * lower, on the other side, anywhere else. Whatever would have saved them is the reason, so what the coach says is true.
 */
public final class Why {
    public static final int NONE = 0, JUMP = 1, SIDE = 2, HIGH = 3, EDGE = 4, SLID = 5, FALL = 6, TURN = 7, OTHER = 8, LUCK = 9, COUNT = 10;
    public final Pile before;
    public final int kind, mover;
    public final float x, y, a;
    /** What else lay on the stools. */
    private final int[] tray;
    /** How many fell, the reason, the step to look at, and a place where the same animal would have stayed with everyone. */
    public int lost, reason, key, steps;
    public boolean known, calms;
    public float betterX, betterY, betterA; public int betterKind;
    /** Whether it would have held in the same place, turned. */
    public boolean turns;
    /** The first other animal that fell. */
    public int pushed = -1;
    /** Who woke the one that jumped: a player, or -1; and which animal it was. */
    public int waker = -1, jumper = -1;
    public volatile boolean done;

    public Why(Pile before, int kind, float x, float y, float a, int[] tray) { this.tray = tray; betterKind = kind; betterA = a; this.before = before; this.kind = kind; this.x = x; this.y = y; this.a = a; mover = before.turn; }

    private boolean soothed;
    private int fell(Pile p, float x, float y) { return fell(p, kind, x, y, a); }
    private int fell(Pile p, int kind, float x, float y, float a) {
        int was = p.fallen[mover];
        soothed = false; p.seats = 99; p.hush = false; p.listener = new Pile.Listener() { public void event(int what, Body b, float s) { if (what == Pile.CALMED) soothed = true; } }; p.drop(kind, x, y, a);
        for (int i = 0; i < 700 && p.phase != Pile.READY && p.phase != Pile.OVER; i++) p.step();
        return p.fallen[mover] - was;
    }
    private float landing(float x) { return landing(kind, x, a); }
    private float landing(int kind, float x, float a) { Shape s = before.kinds[kind].shape; return before.world.landing(s, x, before.top() + s.reach + 0.3f, a); }

    public void study() {
        try { find(); } finally { done = true; }
    }

    private void find() {
        final int[] leapt = {-1}, hit = {-1}, fall = {-1}, lean = {0}; final int[] step = {0}; final Pile p = before.copy();
        for (int i = 0; i < p.world.bodies.size(); i++) { Body b = p.world.bodies.get(i); if (b.woken >= 0) { jumper = b.kind; waker = b.wokenBy; } }
        final Body[] who = {null, null};
        p.seats = 99; p.hush = false;
        p.listener = new Pile.Listener() { public void event(int what, Body b, float s) {
            if (what == Pile.LEAPT && leapt[0] < 0) { leapt[0] = step[0]; who[0] = b; }
            if (what == Pile.KNOCK && hit[0] < 0) hit[0] = step[0];
            if (what == Pile.FELL && fall[0] < 0) { fall[0] = step[0]; who[1] = b; }
        } };
        int was = p.fallen[mover]; Body mine = p.drop(kind, x, y, a); float most = 0;
        for (; step[0] < 700 && p.phase != Pile.READY && p.phase != Pile.OVER; step[0]++) { p.step(); float l = Math.abs(p.world.base.body.a); if (fall[0] < 0 && l > most + 0.004f) { most = l; lean[0] = step[0]; } }
        steps = step[0]; lost = p.fallen[mover] - was;
        if (lost == 0) return;
        if (who[0] != null) { jumper = who[0].kind; waker = who[0].wokenBy; }
        float tilt = before.world.base.body.a;
        // Everywhere else, let go close to the pile.
        final int N = 21; int[] f = new int[N]; float[] ys = new float[N]; boolean[] calm = new boolean[N];
        for (int i = 0; i < N; i++) { float q = (i - N / 2) * 0.15f; ys[i] = landing(q) + 0.05f; f[i] = ys[i] < before.world.base.body.y - 0.1f ? 9 : fell(before.copy(), q, ys[i]); calm[i] = soothed && f[i] == 0; }
        // The best place has safe places on both sides of it, for fingers are not exact.
        int best = -1, room = -1;
        for (int i = 0; i < N; i++) { int r = 0; if (f[i] > 0) continue; for (int k = 1; k <= 3 && i - k >= 0 && f[i - k] == 0 && i + k < N && f[i + k] == 0; k++) r = k; if (r > room || r == room && Math.abs(i - N / 2) < Math.abs(best - N / 2)) { room = r; best = i; } }
        if (best >= 0) { known = true; betterX = (best - N / 2) * 0.15f; betterY = ys[best]; }
        if (leapt[0] >= 0) {
            Pile q = before.copy();
            for (int i = 0; i < q.world.bodies.size(); i++) { Body b = q.world.bodies.get(i); if (b.woken >= 0) { b.woken = -1; b.asleep = true; } }
            if (fell(q, x, y) < lost) {
                reason = JUMP; key = leapt[0] + 6;
                // Show the way to calm it, if one works here, for that is what the coach teaches.
                int run = 0, most1 = 0; for (int i = 0; i < N; i++) { run = calm[i] ? run + 1 : 0; if (run > most1) { most1 = run; int m = i - run / 2; betterX = (m - N / 2) * 0.15f; betterY = ys[m]; calms = known = true; } }
                return;
            }
        }
        float low = landing(x) + 0.05f;
        if (y - low > 0.30f && fell(before.copy(), x, low) == 0) { reason = HIGH; key = Math.max(0, hit[0]); betterX = x; betterY = low; known = true; return; }
        // On the low side: most of the other side would have held it, and little of this one.
        if (Math.abs(tilt) > 0.035f && x * tilt < -0.25f * Math.abs(tilt)) {
            int up = 0, upOk = 0, down = 0, downOk = 0;
            for (int i = 0; i < N; i++) { float q = (i - N / 2) * 0.15f; if (Math.abs(q) < 0.2f || f[i] == 9) continue; if (q * tilt > 0) { up++; if (f[i] == 0) upOk++; } else { down++; if (f[i] == 0) downOk++; } }
            if (up > 2 && upOk * 2 > up && (down == 0 || downOk / (float) down < 0.6f * upOk / up)) { reason = SIDE; key = lean[0]; if (betterX * tilt <= 0) for (int i = 0; i < N; i++) if (f[i] == 0 && (i - N / 2) * tilt > 0) { betterX = (i - N / 2) * 0.15f; betterY = ys[i]; if (Math.abs(betterX) > 0.4f) break; } return; }
        }
        key = Math.max(0, fall[0] - 24);
        if (known) {
            if (who[1] != mine && who[1] != null) { reason = FALL; pushed = who[1].kind; }
            else reason = Math.abs(x) > 1.05f && closer(f) ? EDGE : SLID;
            if (reason == SLID) for (int i = 1; i < 8 && !turns; i++) { float b = a + (float) (i * Math.PI / 4); turns = fell(before.copy(), kind, x, landing(kind, x, b) + 0.05f, b) == 0; }
            return;
        }
        // No place for it as it was held: turned, or another animal?
        reason = LUCK; long until = System.nanoTime() + 1500000000L;
        for (int i = 1; i < 8 && !known; i++) if (some(kind, a + (float) (i * Math.PI / 4), until)) reason = TURN;
        for (int i = 0; tray != null && i < tray.length && !known; i++) if (tray[i] >= 0 && tray[i] != kind && some(tray[i], 0, until)) reason = OTHER;
    }
    /** Whether a little further in it would have held. */
    private boolean closer(int[] f) {
        for (int i = 0; i < f.length; i++) { float q = (i - f.length / 2) * 0.15f; if (f[i] == 0 && q * x > 0 && Math.abs(q) < Math.abs(x) - 0.1f && Math.abs(q) > Math.abs(x) - 0.75f) return true; }
        return false;
    }
    /** Whether the pile leaned and this went on the low side of it. */
    boolean wrongSide() { float tilt = before.world.base.body.a; return Math.abs(tilt) > 0.035f && x * tilt < 0; }
    /** Looks for two safe places side by side. */
    private boolean some(int k, float turn, long until) {
        boolean last = false;
        for (int i = -5; i <= 5; i++) {
            if (System.nanoTime() > until) return false;
            float q = i * 0.25f, h = landing(k, q, turn) + 0.05f; boolean ok = h > before.world.base.body.y - 0.1f && fell(before.copy(), k, q, h, turn) == 0;
            if (ok && last) { known = true; betterKind = k; betterA = turn; betterX = q; betterY = h; return true; }
            last = ok;
        }
        return false;
    }

    /** Which lesson helps against it, or -1. */
    static int lesson(int reason) { return reason == JUMP ? Drill.CALM : reason == SIDE ? Drill.SIDE : reason == HIGH ? Drill.SOFT : reason == SLID || reason == TURN ? Drill.TURN : reason == FALL ? Drill.SIDE : -1; }

    static String name(Road.Stop s, int side) { String n = Road.HEAD_NAME[s.rivals[side - 1]]; return Character.toUpperCase(n.charAt(0)) + n.substring(1); }

    /** Why it fell, for the one who let it fall; a name, or null for the player. */
    String words(String rival) {
        String it = jumper >= 0 ? animal(jumper) : "one";
        if (rival == null) switch (reason) {
            case JUMP: return "The " + it + " was awake";
            case SIDE: return "You filled the low side";
            case HIGH: return "You let go too high";
            case EDGE: return "Too near the edge";
            case SLID: return "It slid off";
            case FALL: return "That made the " + animal(pushed) + " fall";
            case TURN: return "It needed a turn";
            case OTHER: return "Another one fits better";
            default: return "That was hard to place";
        }
        switch (reason) {
            case JUMP: return waker == 0 ? "You woke the " + it + ".\nIt jumped on " + rival + "!" : rival + " left the " + it + " awake";
            case SIDE: return rival + " filled the low side";
            case HIGH: return rival + " let go too high";
            case EDGE: return rival + " went too near the edge";
            case SLID: return rival + " let one slide off";
            case FALL: return rival + " made the " + animal(pushed) + " fall";
            case TURN: return rival + " forgot to turn it";
            case OTHER: return rival + " took the wrong one";
            default: return rival + " had a hard one to place";
        }
    }
    static String animal(int kind) { String n = Kind.ANIMAL[kind]; return n.equals("croc") ? "crocodile" : n.equals("dachs") ? "dog" : n; }

    /** What to say while the better place is shown. */
    String better() {
        return reason == HIGH ? "Lower, it would have held." : calms ? "On it or beside it: calm again!" : reason == TURN ? "Turned, it would have held." : reason == OTHER ? "The " + animal(betterKind) + " would have held." : "Here it would have held.";
    }
    /** What the coach says after a loss, for the reason that cost most; each in two ways, so that the same words never come twice running. */
    static String advice(int reason, int way, boolean solo, boolean level, boolean turns) {
        switch (reason) {
            case JUMP: return way == 0 ? "One awake? Put yours on it or beside it." : "Look for open eyes. Calm that one first.";
            case SIDE: return way == 0 ? "Fill the high side." : "See which side is up. Drop there.";
            case HIGH: return way == 0 ? "Let go lower." : "Bring it close to the pile, then let go.";
            case EDGE: return way == 0 ? "Keep away from the edge." : "Come in a little from the edge.";
            case SLID: return !turns ? way == 0 ? "Look for a place where it lies flat." : "Is there a flatter spot?" : way == 0 ? "Turn it so that a flat side is down." : "Set it on something flat, or turn it.";
            case FALL: return way == 0 && !level ? "Keep the pile level: fill the high side." : way == 0 ? "Watch the others: will it tip them off?" : "Look who might slide when it tips.";
            case TURN: return way == 0 ? "Tap an animal to turn it." : "It won't fit? Turn it.";
            case OTHER: return way == 0 ? "You have three. Pick the one that fits." : "Does another one fit better?";
            default: return solo ? way == 0 ? "Build wide before you build high." : "Take your time. Try turning them." : way == 0 ? "Wake one up for your rival." : "Hard pile? Wake one, then your rival has the trouble.";
        }
    }
    /** The reason in the count after a match. */
    static String count(int reason) { return new String[]{"", "one was awake", "low side", "too high", "too near the edge", "slid off", "made another fall", "not turned", "wrong animal", "hard to place"}[reason]; }
}
