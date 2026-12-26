package wire.game;

import java.util.*;
import wire.sim.*;

/** Players of different kinds, for checking that thought wins and habit does not. */
final class Robot {
    static final String[] KINDS = {"still", "tap", "stab", "walkstab", "hopstab", "mash", "onlyparry", "stabtap", "misser", "faker", "presser", "learner", "beginner", "thinker", "good"};
    static final String[] WHY = {"parried", "missed", "fooled", "early", "line", "late", "cornered", "hopped", "stood", "both", "edge", "walked", "backed", "down", "tardy"};
    final String kind; final Duel d; final Fencer me, it; final Random r; double next, act; int saw = -1; double seen = -1, react; int phase;
    double parryAt = -1, goAt = -1; int parryLine; float feet = 0.3f; double feetAt; boolean feinting; double againAt = -1;
    Robot(String k, Duel d, int side, long seed) { kind = k; this.d = d; me = d.f[side]; it = d.f[1 - side]; r = new Random(seed); }
    float reach() { return me.kit.reach(); }
    void step(float dt) {
        if (d.phase != Duel.FIGHT) { saw = -1; parryAt = goAt = againAt = -1; feinting = false; return; }
        double c = d.clock; float g = d.gap();
        if (kind.equals("still")) return;
        if (kind.equals("tap")) { if (c > next) { me.parry(0); if (me.chance > 0) me.lunge(0, false); next = c + 0.16 + 0.2 * r.nextFloat(); } return; }
        if (kind.equals("stab")) { if (c > next) { me.lunge(0, false); next = c + 0.25 + 0.2 * r.nextFloat(); } me.want = me.x + me.dir * 0.05f; return; }
        if (kind.equals("walkstab")) { me.want = it.body() - me.dir * (reach() - 0.12f); if (g < reach() - 0.05f && c > next) { me.lunge(r.nextInt(5) == 0 ? 1 : 0, false); next = c + 0.15 + 0.3 * r.nextFloat(); } return; }
        if (kind.equals("hopstab")) { me.want = it.body() - me.dir * (reach() - 0.10f); if (c > next) { if (phase++ % 2 == 0) { if (g < reach()) { me.lunge(0, false); next = c + 0.8; } else phase--; } else { if (Math.abs(me.x - d.left) > 1.2f) me.hop(); next = c + 0.5; } } return; }
        if (kind.equals("mash")) { if (c > next) { int q = r.nextInt(6); if (q < 2) me.lunge(q, false); else if (q < 4) me.parry(q - 2); else me.want = me.x + me.dir * (r.nextFloat() - 0.4f) * 1.5f; next = c + 0.12 + 0.35 * r.nextFloat(); } return; }
        // Stabs whenever in reach and taps when something moves, without a thought for distance.
        double lag = kind.equals("beginner") ? 0.42 : kind.equals("thinker") ? 0.33 : 0.27, shake = kind.equals("beginner") ? 0.22 : kind.equals("thinker") ? 0.13 : 0.08;
        // One idea of the coach's each, done with the slow hands of a beginner; the learner uses them all.
        if (kind.equals("misser") || kind.equals("faker") || kind.equals("presser") || kind.equals("learner")) { idea(c, g); return; }
        boolean only = kind.equals("onlyparry"), st = kind.equals("stabtap"); if (only || st) { lag = 0.30; shake = 0.12; }
        if (it.act != saw) {
            int old = saw; saw = it.act;
            if (it.act == Fencer.WIND) { parryLine = r.nextFloat() < (kind.equals("beginner") ? 0.35 : 0.12) ? 0 : it.line; double when = it.wind + 0.02 - 0.12; parryAt = c + Math.max(lag, only || st ? 0 : when) + shake * (r.nextFloat() - 0.4); if (kind.equals("beginner") && r.nextFloat() < 0.3) parryAt = -1; }
            else if (old == Fencer.WIND && it.act == Fencer.GUARD) { if (parryAt - c > lag * 0.7) parryAt = -1; }
            else if (!only && (it.act == Fencer.RECOVER || it.act == Fencer.PARRY || it.act == Fencer.OPEN || it.act == Fencer.HOP)) { goAt = c + lag * (it.act == Fencer.PARRY ? 1.0 : 0.6) + shake * r.nextFloat(); if (kind.equals("beginner") && r.nextFloat() < 0.4) goAt = -1; }
        }
        if (parryAt >= 0 && c >= parryAt) { parryAt = -1; me.parry(parryLine); }
        if (me.chance > 0 && againAt < 0 && me.act == Fencer.GUARD) againAt = c + 0.16 + shake * r.nextFloat(); if (againAt >= 0 && c >= againAt) { againAt = -1; if (g < reach() + 0.1f) me.lunge(0, false); }
        if (goAt >= 0 && c >= goAt) { goAt = -1; if (g < reach() - 0.03f && it.exposed()) me.lunge(0, false); }
        if (only) { me.want = it.body() - me.dir * (it.kit.reach() - 0.1f); return; }
        if (feinting && me.act == Fencer.WIND && me.t > 0.15) { me.feint(); feinting = false; }
        if (st) { me.want = it.body() - me.dir * (reach() - 0.1f); if (g < reach() - 0.05f && c > next && parryAt < 0) { me.lunge(0, false); next = c + 0.7; } return; }
        // The ones that think: wait just outside, step in to strike or to show a strike, step back from trouble.
        if (c > feetAt) { feetAt = c + 0.5 + 0.7 * r.nextFloat(); feet = 0.05f + 0.25f * r.nextFloat(); if (r.nextFloat() < 0.40f) { feet = -0.25f; } }
        me.want = it.body() - me.dir * (it.kit.reach() + feet); if (it.act == Fencer.WIND && c - 0 > 0 && parryAt >= 0 && g > it.kit.reach() - 0.25f) me.want = me.x - me.dir * 0.8f;
        if (g < reach() - 0.08f && c > next && parryAt < 0 && it.act == Fencer.GUARD) { feinting = !kind.equals("beginner") && r.nextFloat() < 0.5; me.lunge(r.nextFloat() < 0.25 && !kind.equals("beginner") ? 1 : 0, false); next = c + (feinting ? 0.32 : 0.7) + 0.6 * r.nextFloat(); }
    }
    private int plan = 0; private double planAt = 0, hitAt = -1;
    private void idea(double c, float g) {
        boolean all = kind.equals("learner"); if (all && c > planAt) { planAt = c + 3; plan = r.nextInt(3); } int now = all ? plan : kind.equals("misser") ? 0 : kind.equals("faker") ? 1 : 2; double lag = 0.34 + 0.12 * r.nextFloat();
        if (it.act != saw) { int old = saw; saw = it.act;
            if (it.act == Fencer.WIND) { parryLine = r.nextFloat() < 0.2 ? 0 : it.line; seen = c + lag; if (all && now != 0 || now == 2 || now == 1) parryAt = c + Math.max(lag, it.wind - 0.10) + 0.15 * (r.nextFloat() - 0.4); }
            else if (old == Fencer.WIND && it.act == Fencer.GUARD) { if (parryAt - c > lag * 0.7) parryAt = -1; }
            else if (it.exposed()) goAt = c + lag * 0.85; }
        if (parryAt >= 0 && c >= parryAt) { parryAt = -1; me.parry(parryLine); }
        if (me.chance > 0 && me.act == Fencer.GUARD) { if (againAt < 0) againAt = c + 0.24; } if (againAt >= 0 && c >= againAt) { againAt = -1; me.lunge(0, false); }
        if (goAt >= 0 && c >= goAt) { goAt = -1; if (g < reach() + 0.05f && it.exposed()) me.lunge(0, false); }
        if (feinting && me.act == Fencer.WIND && me.t > 0.16) { me.feint(); feinting = false; hitAt = c + 0.28 + 0.12 * r.nextFloat(); } if (hitAt >= 0 && c >= hitAt) { hitAt = -1; if (it.act != Fencer.WIND) me.lunge(0, false); }
        if (now == 0) { // Waits a little out of reach, draws the lunge, steps back from it.
            float hold = it.kit.reach() - 0.20f + 0.10f * (float) Math.sin(c * 2); me.want = g > hold + 0.1f ? it.body() - me.dir * hold : me.x; if (g < hold - 0.25f) me.want = me.x - me.dir * 0.3f; if (it.act == Fencer.WIND && c > seen || it.act == Fencer.THRUST) me.want = me.x - me.dir * 0.8f; if (it.act == Fencer.RECOVER) me.want = me.x + me.dir * 0.2f;
        } else if (now == 1) { me.want = it.body() - me.dir * (reach() - 0.15f); if (g < reach() - 0.05f && c > next && it.act == Fencer.GUARD && parryAt < 0) { feinting = true; me.lunge(0, false); next = c + 1.1 + 0.5 * r.nextFloat(); } }
        else { me.want = it.body() - me.dir * (reach() - 0.35f); float room = me.dir > 0 ? d.right - it.x : it.x - d.left; if (g < reach() - 0.15f && room < 0.35f && c > next && parryAt < 0 && it.act == Fencer.GUARD) { feinting = r.nextFloat() < 0.4; me.lunge(0, false); next = c + 0.9; } }
    }
    /** Plays one duel; the first number is the score of the robot, the second its rival's, the third the seconds. */
    static float[] play(String kind, Rival v, Kit kit, float ease, long seed) {
        Duel d = new Duel(kit, v.kit.gentle(ease)); v.shelf(d); d.start(); Robot a = new Robot(kind, d, 0, seed); Brain b = new Brain(d, 1, v.habit, seed * 31 + 7); b.ease = ease;
        final Brain bb = b; d.watch = new Duel.Watcher() { public void event(int k, int w) { if (k == Duel.E_RESET) bb.reset(); } };
        while (d.phase != Duel.OVER && d.clock < 400) { v.turn(d, b); a.step(Duel.DT); b.step(Duel.DT); d.step(); }
        return new float[]{d.f[0].score, d.f[1].score, (float) d.clock, d.thought[0]};
    }
    /** A career on the road with the gear won so far and the help after lost fights: how far each kind gets in 150 fights, and the most fights one rival took. */
    static void career() {
        for (String k : KINDS) { StringBuilder o = new StringBuilder(); for (int s = 0; s < 6; s++) { int won = 0, lost = 0, help = 0, most = 0, worst = 0; for (int f = 0; f < 150 && won < 30; f++) { int[] wear = new int[Gear.KINDS]; Random g = new Random(s * 31 + f); wear[Gear.BLADE] = g.nextInt(Gear.owned(Gear.BLADE, won)); wear[Gear.GUARD] = g.nextInt(Gear.owned(Gear.GUARD, won)); float[] q = play(k, Rival.ALL[won], Gear.kit(wear), Math.min(1, help * 0.2f), s * 977 + f * 13); if (q[0] > q[1]) { if (lost > most) { most = lost; worst = won + 1; } won++; lost = 0; help = 0; } else { lost++; if (q[3] >= 3) help++; } } o.append(String.format("%4d(%d@%d)", won, most, worst)); } System.out.printf("%-10s%s%n", k, o); }
    }
    /** What rivals were doing when a kind of player touched them, and how often that player's lunges met a parry or nothing. */
    static void how(String k, int from, int to) {
        final String[] act = {"guard", "wind", "thrust", "recover", "parry", "open", "hop", "fall", "struck"};
        for (int i = from; i < to; i++) { final TreeMap<String, Integer> m = new TreeMap<String, Integer>(); int wins = 0; for (int s = 0; s < 60; s++) { Rival q = Rival.ALL[i]; final Duel d = new Duel(new Kit(), q.kit); q.shelf(d); d.start(); Robot a = new Robot(k, d, 0, s * 97 + i); final Brain b = new Brain(d, 1, q.habit, s * 31 + 7); final int[] was = new int[1];
                d.watch = new Duel.Watcher() { public void event(int e, int w) { if (e == Duel.E_RESET) b.reset(); String t = e == Duel.E_HIT ? (w == 0 ? "+" : "-") + WHY[d.why] : e == Duel.E_BOTH ? "both" : e == Duel.E_PARRY && w == 1 ? "parried" : e == Duel.E_SHORT && w == 0 ? "short" : null; if (t != null) { Integer c = m.get(t); m.put(t, c == null ? 1 : c + 1); } } };
                while (d.phase != Duel.OVER && d.clock < 400) { q.turn(d, b); a.step(Duel.DT); b.step(Duel.DT); was[0] = d.f[1].act; d.step(); } if (d.winner() == 0) wins++; }
            System.out.println(k + " " + Rival.ALL[i].name + " " + wins * 100 / 60 + "% " + m); }
    }
    public static void main(String[] v) {
        if (v.length > 0 && v[0].equals("how")) { how(v[1], Integer.parseInt(v[2]), Integer.parseInt(v[3])); return; }
        if (v.length > 0 && v[0].equals("career")) { career(); return; }
        int n = v.length > 0 ? Integer.parseInt(v[0]) : 40; System.out.print("rival     "); for (String k : KINDS) System.out.printf("%10s", k); System.out.println("   seconds");
        for (int i = v.length > 1 ? Integer.parseInt(v[1]) : 0, z = v.length > 2 ? Integer.parseInt(v[2]) : Rival.ALL.length; i < z; i++) {
            System.out.printf("%2d %-7s", i + 1, Rival.ALL[i].name); float sec = 0;
            for (String k : KINDS) { int w = 0; for (int s = 0; s < n; s++) { float[] o = play(k, Rival.ALL[i], new Kit(), 0, s * 97 + i); if (o[0] > o[1]) w++; if (k.equals("thinker")) sec += o[2]; } System.out.printf("%9d%%", w * 100 / n); }
            System.out.printf("  %5.0f%n", sec / n);
        }
    }
}
