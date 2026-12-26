package kickabout.sim;

import kickabout.U;

import static kickabout.sim.Pitch.*;

/** The coach's eyes: notes how the ball was won, passed and lost, so that every goal has a reason that is true and the talk afterwards rests on counts. */
public final class Watch {
    /** The ideas the coach teaches, in the order they come along the Road. */
    public static final int FREE = 0, SIDE = 1, CORNER = 2, OVER = 3, RUN = 4, SLIDE = 5, SWITCH = 6, IDEAS = 7;
    /** Why a goal was scored. */
    public static final int PLAIN = 0, SPOT = 1, OWN = 2, FROM_CORNER = 3, REBOUND = 4, OVER_TOP = 5, FREE_PLAYER = 6, KEEPER = 7, WON_HIGH = 8, FREE_KICK = 9, CLEAR_RUN = 10,
        MISSED_SLIDE = 11, CUT_OUT = 12, LOST_DEEP = 13;
    /** For your own goals, then for theirs. */
    private static final String[] OURS = {"Good shot", "Penalty", "Own goal", "From a corner", "Rebound", "Over the top", "Free player", "Away from the keeper", "Won it in their half", "Free kick", "Nobody in the way", "", "", ""},
        THEIRS = {"Good shot", "Penalty", "Own goal", "From a corner", "Rebound", "Over the top", "Left a player free", "Away from the keeper", "Lost it in your half", "Free kick", "Nobody in the way", "Missed slide", "Pass cut out", "Lost it in your half"};
    /** The idea that would have helped against each, or -1. */
    private static final int[] HELP = {-1, -1, -1, -1, -1, SIDE, SIDE, -1, FREE, -1, SIDE, SLIDE, OVER, FREE};

    public static String say(int why, boolean ours) { return (ours ? OURS : THEIRS)[why]; }

    /** How far up the pitch counts as near a goal, in metres from the middle. */
    private static final float NEAR = 15;

    private final Match m;
    private float now;
    // The last pass of each side: when, whether high, whether its line was clear, who should get it.
    private final float[] passT = {-99, -99}, recvT = {-99, -99}, recvRoom = new float[2], wonT = {-99, -99}, wonX = new float[2], lostT = {-99, -99}, lostX = new float[2], hopT = {-99, -99}, tackledT = {-99, -99};
    private final boolean[] passHigh = new boolean[2], lostPass = new boolean[2];
    private final Player[] recvBy = new Player[2];
    private float shotT = -99, shotKeeper, reboundT = -99, restartT = -99;
    private int restartKind = -1, restartSide = -1;
    private boolean shotAlone;
    private Player shooter;
    /** Which side last had the ball under control. */
    private int holder = -1;
    /** Whether the person's last pass was meant for someone with room. */
    private boolean toFree;
    private float tick, freeT = -99;

    /** Counts for the person's side. */
    public int passes, cut, blocked, high, held, shots, away, slides, slidesWon, hops;
    /** Seconds spent near an opponent with the ball, and how many of them between the ball and the goal. */
    public float near, between;
    private final int[] blamed = new int[14];

    Watch(Match m) { this.m = m; }

    private int us() { return m.cfg.human; }

    void step(float dt) {
        now += dt;
        if (us() < 0 || m.phase != Match.PLAY || (tick -= dt) > 0) return;
        tick = 0.2f;
        Player o = m.owner, c = m.controlled;
        if (o == null || c == null || o.state == Player.HOLD) return;
        if (o.side != us()) {
            float d = U.dist(c.x, c.z, o.x, o.z);
            if (d < 11) { near += 0.2f; if (goalside(c, o)) between += 0.2f; }
        } else if (o == c && m.space(o) < 4.2f && open(o) != null) freeT = now;
    }

    /** Whether p stands between the carrier and the goal p defends. */
    boolean goalside(Player p, Player o) {
        float gx = -m.teams[p.side].dir * HL, dx = gx - o.x, dz = -o.z, l = U.len(dx, dz) + 1e-3f, s = ((p.x - o.x) * dx + (p.z - o.z) * dz) / l;
        return s > 0.4f && U.segDist(p.x, p.z, o.x, o.z, gx, 0) < 1.2f + s * 0.35f;
    }

    /** A team-mate it would have been safe to pass to. */
    Player open(Player from) {
        for (Player q : m.teams[from.side].p) if (q != from && !q.off && !q.keeper()) {
            float d = U.dist(q.x, q.z, from.x, from.z);
            if (d > 4 && d < 22 && m.open(from, q)) return q;
        }
        return null;
    }

    void passed(Player p, boolean isHigh) {
        passT[p.side] = now; passHigh[p.side] = isHigh;
        if (p.side == us() && p == m.controlled) { passes++; if (isHigh) high++; toFree = m.receiver != null && m.space(m.receiver) > Match.FREE_ROOM; }
    }

    /** Someone takes the ball under control. from is who last kicked it. */
    void gained(Player p, Player from, boolean pass) {
        int s = p.side;
        if (from != null && from.side == s && from != p && pass) { recvT[s] = now; recvBy[s] = p; recvRoom[s] = m.space(p); }
        boolean theirs = holder == 1 - s;
        holder = s;
        if (!theirs) return;
        wonT[s] = now; wonX[s] = p.x;
        lostT[1 - s] = now; lostX[1 - s] = p.x; lostPass[1 - s] = pass && from != null && from.side != s;
        if (1 - s == us()) {
            if (lostPass[1 - s] && !passHigh[1 - s] && now - passT[1 - s] < 3) { cut++; if (toFree) blocked++; }
            else if (now - tackledT[us()] < 2 && tackledT[us()] - freeT < 1.2f) held++;
        }
    }

    void tackled(Player from) { tackledT[from.side] = now; }

    void slid(Player p) { if (p == m.controlled) slides++; }
    void slideWon(Player p) { if (p == m.controlled) slidesWon++; }
    void hopped(Player p) { if (p.side == us() && p != m.controlled) return; hopT[p.side] = now; slider = p; if (p == m.controlled) hops++; }

    void shot(Player p) {
        shotT = now; shooter = p;
        Player k = m.teams[1 - p.side].p[0];
        float dir = m.teams[p.side].dir, gx = dir * HL;
        shotKeeper = k.z;
        shotAlone = true;
        for (Player o : m.teams[1 - p.side].p) if (!o.off && !o.keeper() && U.segDist(o.x, o.z, p.x, p.z, gx, 0) < 1.6f && (o.x - p.x) * dir > 0) shotAlone = false;
        if (p.side == us() && m.phase != Match.PENALTY) {
            shots++;
            float t = Math.abs(gx - m.ball.x) / Math.max(1, Math.abs(m.ball.vx)), z = m.ball.z + m.ball.vz * t;
            if (Math.abs(z - k.z) > 1.5f) away++;
        }
    }

    void rebound() { reboundT = now; }
    void restarted(int kind, int side) { restartT = now; holder = side; restartKind = kind; restartSide = side; }

    /** Why this goal went in. dec receives how many seconds before now the deciding moment was, and who[0] whom to look at. */
    int why(int side, boolean own, float[] dec, Player[] who) {
        int o = 1 - side, w;
        float at = shotT;
        Player look = shooter;
        boolean fresh = now - restartT < 7 && restartSide == side;
        if (own) { w = OWN; at = now; look = null; }
        else if (fresh && restartKind == Match.SPOTKICK) w = SPOT;
        else if (fresh && restartKind == Match.FREEKICK && now - restartT < 3) w = FREE_KICK;
        else if (shotT - reboundT < 2.5f && shotT >= reboundT) w = REBOUND;
        else if (fresh && restartKind == Match.CORNER) w = FROM_CORNER;
        else if (o == us() && now - hopT[o] < 5 && wonT[o] < hopT[o] && restartT < hopT[o]) { w = MISSED_SLIDE; at = hopT[o]; look = recent(o); }
        else if (o == us() && now - lostT[o] < 7 && lostT[o] > wonT[o] && lostX[o] * m.teams[o].dir < -NEAR) { w = lostPass[o] ? CUT_OUT : LOST_DEEP; at = lostT[o]; look = null; }
        else if (shooter == recvBy[side] && recvT[side] > wonT[side] && shotT - recvT[side] < 4 && passHigh[side] && recvT[side] - passT[side] < 3.5f) { w = OVER_TOP; at = recvT[side]; }
        else if (shooter == recvBy[side] && recvT[side] > wonT[side] && shotT - recvT[side] < 3.5f && recvRoom[side] > Match.FREE_ROOM) { w = FREE_PLAYER; at = recvT[side]; }
        else if (now - wonT[side] < 7 && wonT[side] > lostT[side] && wonX[side] * m.teams[side].dir > NEAR) { w = WON_HIGH; at = wonT[side]; }
        else if (Math.abs(m.ball.z - shotKeeper) > 1.7f) w = KEEPER;
        else if (shotAlone) w = CLEAR_RUN;
        else w = PLAIN;
        dec[0] = Math.max(0, now - at); who[0] = look;
        if (o == us()) blamed[w]++;
        return w;
    }

    private Player slider;
    private Player recent(int side) { return slider != null && slider.side == side ? slider : null; }

    /**
     * What would have helped most so far, as {idea, count}, or null when nothing stands out. not: the idea advised last time.
     */
    public int[] advice(int not) {
        float[] v = new float[IDEAS];
        int[] n = new int[IDEAS];
        for (int i = 0; i < blamed.length; i++) if (HELP[i] >= 0) v[HELP[i]] += blamed[i] * 0.6f;
        if (cut >= 2 && cut * 4 >= passes) { v[blocked * 2 > cut ? OVER : FREE] += cut * 0.45f; n[OVER] = n[FREE] = cut; }
        if (held >= 2) { v[FREE] += held * 0.5f; n[FREE] = 100 + held; }
        if (shots >= 3 && away * 2 < shots) { v[CORNER] += (shots - away) * 0.5f; }
        n[CORNER] = shots - away;
        if (hops >= 2) v[SLIDE] += hops * 0.45f;
        n[SLIDE] = hops;
        if (near > 6 && between < near * 0.4f) v[SIDE] += 1 + near * 0.02f;
        int b = -1;
        for (int i = 0; i < IDEAS; i++) if (i != not && v[i] > 0.85f && (b < 0 || v[i] > v[b])) b = i;
        return b < 0 ? null : new int[]{b, n[b]};
    }

    /** The coach's one thing to say. idea as from advice, or the best of what went right. */
    public String words(int[] adv) {
        if (adv != null) switch (adv[0]) {
            case FREE: return adv[1] > 100 ? "They took it from you " + times(adv[1] - 100) + " with someone free. Pass sooner." : adv[1] > 0 ? adv[1] + " passes were cut out. Pick the player nobody guards." : "Near your own goal, pass early to someone free.";
            case SIDE: return "Get between the ball and your goal first. Then win it.";
            case CORNER: return adv[1] + " of " + shots + " shots went straight at the keeper. Aim for the empty side.";
            case OVER: return adv[1] > 0 ? adv[1] + " passes were cut out. Hold PASS to lift the ball over them." : "When someone blocks the pass, hold PASS to lift it over.";
            case SLIDE: return adv[1] > 1 ? adv[1] + " slides missed. Slide only when the ball runs ahead of them." : "Slide only when the ball runs ahead of them.";
            default:
        }
        int good = passes - cut;
        if (passes >= 6 && cut * 5 <= passes) return good + " of your " + passes + " passes were safe. Lovely.";
        if (shots >= 2 && away * 3 >= shots * 2) return away + " of " + shots + " shots away from the keeper. Keep that up.";
        if (near > 6 && between > near * 0.6f) return "You kept between the ball and your goal. Well defended.";
        return null;
    }

    private static String times(int n) { return n == 2 ? "twice" : n + " times"; }
}
