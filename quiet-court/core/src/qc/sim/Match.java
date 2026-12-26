package qc.sim;

import java.util.Random;

/**
 * A whole match between the near player (index 0) and the far player (index 1), advanced in fixed steps. It knows
 * nothing about drawing or touch input, so it can be run by itself in tests.
 */
public final class Match {
    public static final int READY = 0, TOSS = 1, RALLY = 2, OVER = 3, FINISHED = 4;
    public static final int PLAY = 0, FREE_RALLY = 1, DRILL = 2, LESSON = 3;
    /** Results of a point. */
    public static final int R_WINNER = 0, R_ACE = 1, R_OUT = 2, R_NET = 3, R_DOUBLE = 4, R_FAULT = 5, R_LET = 6,
            R_FEED = 7;
    public static final float TOSS_TIME = 0.85f, BREATH = 2.6f;

    public interface Listener {
        void onHit(int who, int stroke, float pace, float quality);
        void onBounce(float x, float z, float speed, boolean good);
        void onNet(boolean cord);
        void onPoint(int winner, int result);
        void onServeReady(int who);
    }

    public final Surface surface;
    public final Athlete[] p = new Athlete[2];
    public final Ball ball = new Ball();
    public final Path path = new Path();
    public final Score score;
    public final int mode;
    public final Drill drill;
    public final Random rnd;
    public Listener listener;

    public int phase = READY;
    public float phaseT;
    public float time;
    /** Who has to play the ball next, and how often it has bounced since the last hit. */
    public int receiver;
    public int bounces;
    public int lastHitter = -1;
    public boolean secondServe;
    public int rallyHits;
    public int lastResult = -1, lastWinner = -1;
    public boolean ballVisible;

    /** Footwork help for the near player: 0 off, 1 light, 2 full. */
    public int footwork = 1;
    public boolean tapped;
    /** While set, the computer does not start its serve. */
    public boolean hold;
    /** Which players the computer controls. Index 0 is only true in tests and demos. */
    public final boolean[] cpu = {false, true};
    public final Style[] style = {Style.STEADY, Style.STEADY};

    // Counters for the summary and the journal.
    public final int[] aces = new int[2], doubles = new int[2], winners = new int[2], errors = new int[2],
            pointsWon = new int[2];
    public int longestRally, pointsPlayed, strokes;
    public int drillBall, drillHits;
    public boolean lastDrillGood;
    public float lastLandX, lastLandZ;

    /**
     * The rule that decides most points: whoever has to hit while stretched, running or rushed sends back a weak ball,
     * slower and shorter, and a weak ball can be hit hard without much risk. A high, slow ball is the way out: it
     * stays deep even when it is struck off balance.
     */
    public boolean weak;
    /** How well the last stroke was played, below which a ball is weak. */
    public static final float OFF_BALANCE = 0.72f;
    public float lastQuality = 1;
    /** The last ball struck in a rally, and why the last point was won (see Why). */
    public Stroke last = new Stroke();
    public int why;
    /** The near player could have reached the ball that ended the point, but no swipe came. */
    public boolean untouched;
    /** What the coach asks for, in a lesson. */
    public Task task;

    private final Aim aim = new Aim();
    private final Shot serveShot = new Shot();
    private float serveQuality = 1;
    private boolean serveQueued;
    private float cpuWait;
    private boolean live;
    private boolean serveInFlight;
    private boolean readySent;
    private final boolean[] planned = new boolean[2];
    private final float[] planX = new float[2], planZ = new float[2];
    private float sinceHit;
    private int bounceCountTotal;

    public Match(int mode, Surface surface, Athlete near, Athlete far, Score score, Drill drill, long seed) {
        this.mode = mode;
        this.surface = surface;
        this.score = score;
        this.drill = drill;
        p[0] = near;
        p[1] = far;
        rnd = new Random(seed);
        near.x = 1; near.z = Court.HALF_LEN + 1.2f;
        far.x = -1; far.z = -Court.HALF_LEN - 1.2f;
        startPoint(false);
    }

    public int server() {
        if (mode == LESSON) return 1;
        if (mode == DRILL) return drill.serve ? 0 : 1;
        return mode == FREE_RALLY ? 1 : score.server();
    }

    public boolean deuce() {
        if (mode == DRILL) return drill.serve ? (drillBall & 1) == 0 : true;
        return mode == FREE_RALLY || mode == LESSON || score.deuceSide();
    }

    /** Sign of x of the box the serve has to land in. */
    public int boxSign() {
        int s = p[server()].side;
        // The deuce side is the server's right: +x for the near player, -x for the far one.
        int stand = deuce() ? s : -s;
        return -stand;
    }

    public boolean serveWaiting(int who) {
        return phase == READY && server() == who && phaseT > 0.5f && settled(who) && !serveQueued && !feeds();
    }

    /** Seconds until the ball in flight first lands. */
    public float timeToBounce() {
        return path.firstBounce < 0 ? 0 : path.firstBounce * Ball.DT - (time - pathTime);
    }

    private boolean feeds() {
        return (mode == DRILL && !drill.serve) || mode == FREE_RALLY || mode == LESSON;
    }

    private boolean settled(int who) {
        Athlete a = p[who];
        return Math.abs(a.x - a.tx) < 0.25f && Math.abs(a.z - a.tz) < 0.25f;
    }

    /** Size of the breathing ring, 0..1; a serve struck near 1 is the cleanest. */
    public float breath() {
        return 0.5f - 0.5f * (float) Math.cos(phaseT * 2 * Math.PI / BREATH);
    }

    private void startPoint(boolean second) {
        phase = READY;
        phaseT = 0;
        secondServe = second;
        serveQueued = false;
        readySent = false;
        live = false;
        ballVisible = false;
        rallyHits = 0;
        bounces = 0;
        weak = false;
        lastHitter = -1;
        tapped = false;
        cpuWait = 0.9f + rnd.nextFloat() * 0.7f;
        int sv = server();
        for (int i = 0; i < 2; i++) {
            Athlete a = p[i];
            a.armed = false;
            a.hurry = 0.75f;
            planned[i] = false;
        }
        if (mode == LESSON) {
            if (task != null) task.place(this);
            return;
        }
        if (feeds()) {
            p[1].go(0, -Court.HALF_LEN - 0.6f);
            if (mode == DRILL) p[0].go(drill.startX, drill.startZ);
            else p[0].go(0, Court.HALF_LEN + 0.6f);
            return;
        }
        Athlete s = p[sv], r = p[1 - sv];
        int box = boxSign();
        s.go(-box * 0.7f, s.side * (Court.HALF_LEN + 0.35f));
        r.go(box * 3.1f, r.side * (Court.HALF_LEN + 0.9f));
    }

    /** The touch that sent the near player somewhere became a swipe: they find their own way again. */
    public void freeFeet() {
        if (!tapped || footwork == 0) return;
        tapped = false;
        planned[0] = false;
    }

    /** Court tap by the near player. */
    public void tapMove(float x, float z) {
        Athlete a = p[0];
        if (phase == READY && server() == 0 && !feeds()) {
            // The server may choose a spot along the baseline on the correct side.
            int stand = -boxSign();
            float ax = Math.max(0.25f, Math.min(3.9f, x * stand));
            if (!serveQueued) a.go(stand * ax, Court.HALF_LEN + 0.35f);
            return;
        }
        if (phase == TOSS && server() == 0) return;
        if (phase == OVER || phase == FINISHED) return;
        a.hurry = 1;
        a.go(x, Math.max(1.1f, z));
        tapped = true;
    }

    /** Arms or updates the near player's next stroke. Has no effect while it is not their turn. */
    public boolean arm(Shot s) {
        if (phase != RALLY || receiver != 0 || lastHitter == 0) return false;
        Athlete a = p[0];
        if (!a.armed) a.armedAt = time;
        a.armed = true;
        a.shot.set(s.x, s.z, s.pace, s.curl, s.slice);
        return true;
    }

    public void disarm() {
        p[0].armed = false;
    }

    /** Near player's serve. The box is on the far side; x and z are the wished landing spot. */
    public boolean serve(Shot s) {
        if (!serveWaiting(0)) return false;
        startToss(s, breath());
        return true;
    }

    private void startToss(Shot s, float quality) {
        serveShot.set(s.x, s.z, s.pace, s.curl, s.slice);
        serveQuality = quality;
        serveQueued = true;
        phase = TOSS;
        phaseT = 0;
        ballVisible = true;
        Athlete a = p[server()];
        a.stroke = Athlete.SERVE;
        a.stroking = true;
        a.strokeT = -TOSS_TIME;
        a.vx = a.vz = 0;
        a.tx = a.x;
        a.tz = a.z;
        a.hitX = a.x + 0.18f * a.hand * a.side;
        a.hitZ = a.z - 0.35f * a.side;
        a.hitY = 2.62f;
        for (int i = 0; i < 2; i++) p[i].hurry = 1;
    }

    public void step() {
        float dt = Ball.DT;
        time += dt;
        phaseT += dt;
        sinceHit += dt;
        switch (phase) {
            case READY: ready(); break;
            case TOSS: toss(); break;
            case RALLY: rally(); break;
            case OVER:
                if (live || ballVisible) freeBall();
                for (int i = 0; i < 2; i++) p[i].energy = Math.min(1, p[i].energy + dt * (0.034f + 0.04f * p[i].stats.v[Stats.STAMINA]));
                if (phaseT > (lastResult == R_FAULT || lastResult == R_LET || lastResult == R_FEED ? 1.15f : 1.9f)) next();
                break;
            default:
                if (ballVisible) freeBall();
        }
        for (int i = 0; i < 2; i++) p[i].move(dt, surface);
    }

    private void freeBall() {
        int e = ball.step(surface);
        if (e == Ball.BOUNCE && listener != null && ball.vy > 0.8f && bounceCountTotal++ < 4) listener.onBounce(ball.x, ball.z, ball.vy, true);
        fence();
    }

    private void fence() {
        if (Math.abs(ball.z) > 19.5f) {
            ball.z = Math.signum(ball.z) * 19.5f;
            ball.vz *= -0.15f;
            ball.vx *= 0.5f;
        }
        if (Math.abs(ball.x) > 10.5f) {
            ball.x = Math.signum(ball.x) * 10.5f;
            ball.vx *= -0.15f;
        }
    }

    private void next() {
        if (mode == DRILL && drillBall >= drill.balls) {
            phase = FINISHED;
            phaseT = 0;
            return;
        }
        if (mode == PLAY && score.winner >= 0) {
            phase = FINISHED;
            phaseT = 0;
            return;
        }
        if (mode == LESSON && task.done()) {
            phase = FINISHED;
            phaseT = 0;
            return;
        }
        startPoint(lastResult == R_FAULT || (lastResult == R_LET && secondServe));
    }

    private void ready() {
        int sv = server();
        if (feeds()) {
            if (phaseT > 0.9f && settled(0) && settled(1) && (task == null || task.ready(this))) feed();
            return;
        }
        if (serveWaiting(sv)) {
            if (!readySent) {
                readySent = true;
                if (listener != null) listener.onServeReady(sv);
            }
            if (hold) cpuWait = Math.max(cpuWait, phaseT + 0.1f);
            if (cpu[sv] && phaseT > cpuWait + 0.6f) {
                Athlete a = p[sv];
                float sk = a.stats.v[Stats.SERVE];
                Style st = style[sv];
                Shot s = new Shot();
                float side = rnd.nextFloat();
                float wide = side < 0.45f ? 3.35f : side < 0.85f ? 0.65f : 2f;
                float tight = secondServe ? 0.5f : 0.75f + 0.25f * st.risk;
                wide = 2f + (wide - 2f) * tight;
                s.set(boxSign() * wide, -a.side * (secondServe ? 4.7f : 5.45f),
                        secondServe ? 0.30f + 0.25f * sk : 0.45f + 0.30f * sk + 0.22f * st.risk, 0, false);
                startToss(s, Math.min(1, 0.45f + 0.5f * sk + rnd.nextFloat() * 0.25f));
            }
        }
    }

    /** A gentle ball from the far side that starts a practice rally. */
    private void feed() {
        if (task != null) {
            task.feed(this);
            return;
        }
        ball.x = p[1].x + 0.5f;
        ball.y = 1.1f;
        ball.z = p[1].z + 0.4f;
        ball.spin = 0.25f;
        ball.curl = 0;
        ball.netTouched = false;
        float tx, tz;
        if (mode == DRILL) {
            tx = drill.feedX + (rnd.nextFloat() - 0.5f) * drill.feedSpread;
            tz = drill.feedZ + (rnd.nextFloat() - 0.5f) * 0.8f;
            aim.solve(ball, tx, tz, drill.feedPace, 0.3f, surface);
        } else {
            tx = (rnd.nextFloat() - 0.5f) * 3f;
            aim.solve(ball, tx, 8.8f, 16f, 0.4f, surface);
        }
        Athlete f = p[1];
        f.stroke = Athlete.FOREHAND;
        f.stroking = true;
        f.strokeT = 0;
        f.hitX = ball.x; f.hitY = ball.y; f.hitZ = ball.z;
        ballVisible = true;
        phase = RALLY;
        phaseT = 0;
        rallyHits = 0;
        serveInFlight = false;
        weak = false;
        afterHit(1);
        if (listener != null) listener.onHit(1, Athlete.FOREHAND, 0.3f, 1);
    }

    /** Sets the lesson and puts both players in their places. */
    public void teach(Task t) {
        task = t;
        t.place(this);
        for (int i = 0; i < 2; i++) {
            p[i].x = p[i].tx;
            p[i].z = p[i].tz;
        }
    }

    /** The coach's ball to a chosen spot. */
    public void send(float tx, float tz, float pace, float margin, boolean gold) {
        Athlete f = p[1];
        boolean up = f.z > -7;
        ball.x = f.x + (up ? 0.7f : 0.5f);
        ball.y = 1.1f;
        ball.z = f.z + 0.4f;
        ball.spin = 0.2f;
        ball.curl = 0;
        ball.netTouched = false;
        aim.solve(ball, tx, tz, pace, margin, surface);
        f.stroke = up ? Athlete.FORE_VOLLEY : Athlete.FOREHAND;
        f.stroking = true;
        f.strokeT = 0;
        f.hitX = ball.x; f.hitY = ball.y; f.hitZ = ball.z;
        ballVisible = true;
        phase = RALLY;
        phaseT = 0;
        rallyHits = 0;
        serveInFlight = false;
        weak = gold;
        boolean stay = p[0].z < 7;
        float cx = f.x, cz = f.z;
        afterHit(1);
        f.go(cx, cz); // the coach waits where the lesson wants it
        if (stay) tapped = true;
        if (listener != null) listener.onHit(1, f.stroke, 0.3f, 1);
    }

    private void toss() {
        Athlete a = p[server()];
        float t = phaseT / TOSS_TIME;
        // The ball rises from the hand and is met just after its highest point.
        float k = Math.max(0, (t - 0.25f) / 0.75f);
        ball.x = a.hitX - 0.35f * a.hand * a.side * (1 - k);
        ball.z = a.hitZ;
        float up = 1.15f + (k * 2.35f - k * k * 0.88f) * 1.0f;
        ball.y = t < 0.25f ? 1.0f + 0.15f * t / 0.25f : up;
        ball.vx = ball.vy = ball.vz = 0;
        if (phaseT >= TOSS_TIME) strikeServe(a);
    }

    private void strikeServe(Athlete a) {
        int who = server();
        float sk = a.stats.v[Stats.SERVE];
        float tired = 1 - Math.min(1, a.energy * 2.2f);
        float q = clamp(serveQuality * (1 - 0.25f * tired), 0, 1);
        float sig = (0.18f + 0.9f * (1 - q) + 0.75f * serveShot.pace * serveShot.pace) * (1.25f - 0.75f * sk);
        if (secondServe) sig *= 0.55f;
        ball.x = a.hitX; ball.y = a.hitY; ball.z = a.hitZ;
        ball.netTouched = false;
        ball.spin = 0.30f + (secondServe ? 0.3f : 0);
        ball.curl = serveShot.curl * 0.8f;
        float pace = (28f + 29f * serveShot.pace * (0.55f + 0.45f * sk)) * (0.88f + 0.12f * q);
        float tx = serveShot.x + gauss() * sig * 0.8f, tz = serveShot.z + gauss() * sig;
        aim.solve(ball, tx, tz, pace, 0.05f, surface);
        ball.vy += gauss() * sig * 0.10f;
        a.strokeT = 0;
        a.energy = Math.max(0, a.energy - 0.012f * (0.5f + serveShot.pace) * (1.2f - a.stats.v[Stats.STAMINA]));
        phase = RALLY;
        phaseT = 0;
        serveInFlight = true;
        weak = false;
        strokes++;
        afterHit(who);
        if (listener != null) listener.onHit(who, Athlete.SERVE, serveShot.pace, q);
    }

    private void afterHit(int who) {
        lastHitter = who;
        receiver = 1 - who;
        bounces = 0;
        live = true;
        bounceCountTotal = 0;
        sinceHit = 0;
        ball.netTouched = false;
        path.predict(ball, 0, surface);
        pathTime = time;
        if (who == 1 && mode == LESSON) p[0].hurry = 1;
        p[0].armed = false;
        p[1].armed = false;
        planned[0] = planned[1] = false;
        if (who == 1) tapped = false;
        recover(who);
    }

    /** Sends a player back towards a sensible waiting spot after their own shot. */
    private void recover(int who) {
        Athlete a = p[who];
        if (!cpu[who] && footwork == 0) return;
        a.hurry = cpu[who] || footwork == 2 ? 1 : 0.8f;
        float land = path.firstBounce >= 0 ? path.landX : 0;
        float depth = Court.HALF_LEN + 0.7f;
        if (cpu[who]) {
            float good = path.firstBounce >= 0 && Math.abs(path.landZ) > 7.5f ? 1 : 0.25f;
            depth += style[who].back;
            boolean in = a.z * a.side < 7.2f;
            if (in || rnd.nextFloat() < style[who].net * good * 0.45f) depth = 3.4f;
        } else if (a.z * a.side < 6.5f) {
            depth = 3.4f;
        }
        // Stand slightly across from where the ball was sent, to halve the angle of the reply.
        a.go(-land * 0.16f, a.side * depth);
    }

    private void rally() {
        int e = ball.step(surface);
        fence();
        if (e == Ball.BOUNCE) {
            bounces++;
            boolean good = true;
            if (bounces == 1) {
                lastLandX = ball.x;
                lastLandZ = ball.z;
                good = landedIn();
            }
            if (listener != null) listener.onBounce(ball.x, ball.z, Math.abs(ball.vz), good);
            if (mode == LESSON && (rallyHits >= 2 || bounces == 2 || !good)) {
                end(lastHitter == 0 && good ? 0 : 1, R_FEED);
                return;
            }
            if (bounces == 1) {
                if (mode == DRILL && lastHitter == 0) {
                    drillResult(good && drill.good(ball.x, ball.z, drillBall));
                    return;
                }
                if (!good) {
                    missed(R_OUT);
                    return;
                }
                if (serveInFlight && ball.netTouched) {
                    end(-1, R_LET);
                    return;
                }
            } else {
                if (mode == DRILL) {
                    drillResult(false);
                    return;
                }
                boolean ace = serveInFlight && rallyHits == 0;
                end(lastHitter, ace ? R_ACE : R_WINNER);
                return;
            }
        } else if (e == Ball.NET) {
            if (listener != null) listener.onNet(false);
            if (mode == DRILL && lastHitter == 0) drillResult(false);
            else missed(R_NET);
            return;
        } else if (e == Ball.CORD) {
            if (listener != null) listener.onNet(true);
            path.predict(ball, bounces, surface);
            pathTime = time;
            planned[receiver] = false;
        }
        for (int i = 0; i < 2; i++) if (cpu[i] || (i == 0 && footwork > 0)) think(i);
        tryHit(receiver);
        if (sinceHit > 9) end(lastHitter, R_WINNER);
    }

    private boolean landedIn() {
        Athlete h = p[lastHitter];
        if (ball.z * h.side > 0) return false;
        if (serveInFlight) return Court.inServiceBox(ball.x, ball.z, -h.side, boxSign());
        return Court.inSingles(ball.x, ball.z);
    }

    private void missed(int result) {
        if (serveInFlight) {
            if (mode == DRILL) {
                drillResult(false);
                return;
            }
            if (!secondServe) {
                end(-1, R_FAULT);
                return;
            }
            doubles[lastHitter]++;
            end(1 - lastHitter, R_DOUBLE);
            return;
        }
        end(1 - lastHitter, result);
    }

    private void drillResult(boolean good) {
        lastDrillGood = good;
        if (good) drillHits++;
        drillBall++;
        end(-1, R_FEED);
    }

    private void end(int winner, int result) {
        phase = OVER;
        phaseT = 0;
        live = false;
        lastResult = result;
        lastWinner = winner;
        p[0].armed = p[1].armed = false;
        if (mode == LESSON) task.ended(this, rallyHits > 0);
        if (mode == PLAY && winner >= 0) why = Why.of(this, winner, result);
        for (int i = 0; i < 2; i++) p[i].go(p[i].x + p[i].vx * 0.2f, p[i].z + p[i].vz * 0.2f);
        if (mode == PLAY && winner >= 0) {
            pointsPlayed++;
            pointsWon[winner]++;
            longestRally = Math.max(longestRally, rallyHits + 1);
            if (result == R_ACE) aces[winner]++;
            if (result == R_WINNER || result == R_ACE) winners[winner]++;
            if (result == R_OUT || result == R_NET) errors[1 - winner]++;
            score.award(winner);
        } else if (mode == FREE_RALLY) {
            longestRally = Math.max(longestRally, rallyHits);
        }
        if (listener != null) listener.onPoint(winner, result);
    }

    // ---- Hitting -----------------------------------------------------------------------------------------------

    private void tryHit(int who) {
        Athlete a = p[who];
        if (cpu[who]) cpuArm(who);
        if (phase != RALLY || who == lastHitter) return;
        if (serveInFlight && bounces == 0) return;
        // Balls that are clearly sailing out are left alone.
        if (bounces == 0 && path.firstBounce >= 0 && !Court.inSingles(path.landX * 0.97f, path.landZ * 0.985f)) return;
        float front = (a.z - ball.z) * a.side;
        float dx = ball.x - a.x;
        if (!a.armed) {
            if (who == 0 && front < 0.55f && front > -0.6f && Math.abs(dx) < a.reach() * 0.9f && ball.y < 2.4f) untouched = true;
            if (a.strokeT < 0) a.stroking = false;
            return;
        }
        float ttc = timeToContact(a);
        if (ttc >= 0 && ttc < Athlete.WIND) {
            float lateral = (path.x[contactIndex] - (a.x + a.vx * ttc * 0.5f)) * a.side * a.hand;
            float hy = path.y[contactIndex];
            boolean fore = lateral > -0.12f;
            if (!a.stroking || a.strokeT > 0 || a.strokeT < -0.2f) a.stroke = strokeFor(a, fore, hy);
            a.stroking = true;
            a.strokeT = -ttc;
            a.hitX = path.x[contactIndex];
            a.hitY = hy;
            a.hitZ = path.z[contactIndex];
        }
        if (front > 0.55f || front < -0.6f || Math.abs(dx) > a.reach() || ball.y > 2.75f) return;
        // Let a rising ball come up to a comfortable height while there is still time.
        if (front > 0.05f && ball.y < 0.55f && ball.vy > 0.5f) return;
        strike(who, dx, front);
    }

    private int contactIndex;

    private float timeToContact(Athlete a) {
        for (int i = pathNow(); i < path.n; i += 2) {
            float t = (i - pathNow()) * Ball.DT;
            if (t > 1.2f) break;
            float az = a.z + clampAbs(a.vz * t, Math.abs(a.tz - a.z));
            float ax = a.x + clampAbs(a.vx * t, Math.abs(a.tx - a.x));
            float front = (az - path.z[i]) * a.side;
            if (front < 0.45f && front > -0.6f && Math.abs(path.x[i] - ax) < a.reach() && path.y[i] < 2.75f
                    && (path.bounces[i] > 0 || !serveInFlight)) {
                contactIndex = i;
                return t;
            }
        }
        return -1;
    }

    private float pathTime;

    private int pathNow() {
        // The path is re-predicted on every hit and net cord, and has one sample per step.
        int i = Math.round((time - pathTime) / Ball.DT);
        return Math.max(0, Math.min(path.n - 1, i));
    }

    private int strokeFor(Athlete a, boolean fore, float y) {
        boolean close = a.z * a.side < 7.5f;
        if (y > 1.95f) return Athlete.SMASH;
        if (bouncesAt(contactIndex) == 0 && close) return fore ? Athlete.FORE_VOLLEY : Athlete.BACK_VOLLEY;
        return fore ? Athlete.FOREHAND : Athlete.BACKHAND;
    }

    private int bouncesAt(int i) {
        return i < path.n ? path.bounces[i] : bounces;
    }

    public static float RUN = 0.42f, WIDE = 1.5f, RISK = 2.3f, CHANCE = 0.6f, SHORT = 6.6f, LOB = 10.8f, LOB_PACE = 0.13f;

    public static boolean isDrop(float depth, float pace) {
        return depth < 4.5f && pace < 0.45f;
    }

    public static boolean isLob(float depth, float pace) {
        return depth > 8.4f && pace < LOB_PACE;
    }

    /** How far a ball may stray from where it was aimed, in metres. */
    static float stray(float q, float pace, float skill, boolean chance, boolean lob, boolean drop) {
        return (0.32f + (drop ? 0.12f : 0) + (lob ? 1.1f : 2.1f) * (1 - q) + (chance ? CHANCE : RISK) * pace * pace) * (1.15f - 0.62f * skill);
    }

    /** What the near player risks with this shot, if they meet the ball well. */
    public float spread(Shot s) {
        float d = Math.abs(s.z);
        return stray(0.95f, s.pace, p[0].skill(Athlete.FOREHAND), weak, isLob(d, s.pace), isDrop(d, s.pace));
    }

    /** Sends the ball off as a stroke asks, with the luck it had. Quality, pace and aim can be changed to ask "what if". */
    private void launch(Ball b, Stroke k, float q, float pace01, boolean safe) {
        int side = p[k.who].side;
        float depth = Math.abs(k.shot.z), top = 26.5f + 8.5f * k.skill;
        boolean lob = k.lob, drop = k.drop, volley = k.stroke == Athlete.FORE_VOLLEY || k.stroke == Athlete.BACK_VOLLEY;
        boolean trouble = q < OFF_BALANCE && !lob;
        if (k.stroke == Athlete.SMASH) top += 7;
        if (volley && !k.chance) top -= 3;
        if (k.chance) top += 3;
        float pace = (12.5f + (top - 12.5f) * pace01) * (0.72f + 0.28f * q);
        float sig = stray(q, pace01, k.skill, k.chance, lob, drop);
        if (volley) sig *= 0.8f;
        if (task != null && k.who == 0) sig *= task.good ? 0 : 0.4f;
        b.spin = drop || k.shot.slice ? -0.85f : 0.18f + 0.55f * pace01 + (k.stroke == Athlete.FOREHAND ? 0.08f : 0);
        if (k.stroke >= Athlete.FORE_VOLLEY) b.spin = -0.1f;
        b.curl = k.shot.curl;
        b.netTouched = false;
        float x = k.shot.x, z = trouble && !drop ? -side * Math.min(depth, SHORT) : k.shot.z;
        if (safe) {
            x = clamp(x, -2.4f, 2.4f);
            z = -side * Math.min(Math.abs(z), 8.6f);
        }
        float tx = x + k.g1 * sig * 0.75f, tz = z + k.g2 * sig * (drop ? 0.7f : 1f);
        if (Math.abs(tz) < 1.2f || tz * side > 0) tz = -side * 1.2f;
        if (trouble) pace = Math.min(pace, 14.5f);
        if (lob) pace = LOB; // High enough to pass over anyone at the net, and slow enough to get back in place
        float margin = 0.10f + 0.16f * (1 - pace01) + (trouble ? 0.35f : 0);
        aim.solve(b, tx, tz, pace, margin, surface);
        b.vy += k.g3 * sig * 0.55f;
    }

    private final Ball trial = new Ball();
    private final Path trialPath = new Path();

    /** Whether a stroke would have landed in, had it been met or played differently with the same luck. */
    boolean wouldLand(Stroke k, float q, float pace01, boolean safe) {
        trial.set(k.from);
        launch(trial, k, q, pace01, safe);
        float half = Math.signum(trial.vz);
        trialPath.predict(trial, 0, surface);
        return trialPath.firstBounce >= 0 && trialPath.landZ * half > 0 && Court.inSingles(trialPath.landX, trialPath.landZ);
    }

    /** How far to the side or forward a player has to go to meet the ball now in flight. */
    private float reachGap(Athlete o) {
        float best = 99;
        for (int i = 0; i < path.n; i += 4) {
            if (path.z[i] * o.side < 0.5f || path.y[i] > 2.4f || path.bounces[i] == 0 && o.z * o.side > 7) continue;
            float dx = path.x[i] - o.x, dz = path.z[i] - o.z;
            best = Math.min(best, (float) Math.sqrt(dx * dx + dz * dz));
        }
        return best == 99 ? 0 : best;
    }

    private void strike(int who, float dx, float front) {
        Athlete a = p[who];
        boolean fore = dx * a.side * a.hand > -0.12f;
        contactIndex = pathNow();
        if (!a.stroking || a.strokeT > 0) a.stroke = strokeFor(a, fore, ball.y);
        int st = a.stroke;
        float sk = a.skill(st);
        float stretch = Math.max(0, (Math.abs(dx) - 0.95f) / Math.max(0.2f, a.reach() - 0.95f));
        float jam = Math.max(0, (0.30f - Math.abs(dx)) / 0.30f);
        float run = Math.min(1.15f, (float) Math.sqrt(a.vx * a.vx + a.vz * a.vz) / 4.2f);
        float low = Math.max(0, (0.60f - ball.y) / 0.60f);
        float tired = 1 - Math.min(1, a.energy * 2.2f);
        float late = Math.max(0, -front) * 0.4f;
        float incoming = Math.min(1, Math.max(0, (Math.abs(ball.vz) - 13f) / 18f));
        float q = 1 - 0.42f * stretch - 0.12f * jam - RUN * run * run - 0.34f * low - 0.20f * tired - late
                - 0.45f * incoming * (1 - 0.8f * sk) * (a.shot.slice ? 0.35f : 1); // a cut ball takes the pace off
        // Preparing in good time adds a little; a last-moment swipe costs a little.
        float lead = time - a.armedAt;
        if (lead < 0.10f) q -= 0.08f;
        q = clamp(q, 0.08f, 1);

        Stroke k = new Stroke();
        k.who = who;
        k.stroke = st;
        k.shot.set(a.shot.x, a.shot.z, clamp(a.shot.pace, 0, 1), clamp(a.shot.curl, -1, 1), a.shot.slice);
        k.from.set(ball);
        k.skill = sk;
        k.quality = q;
        k.chance = weak;
        k.trouble = q < OFF_BALANCE;
        k.lob = isLob(Math.abs(k.shot.z), k.shot.pace);
        k.drop = isDrop(Math.abs(k.shot.z), k.shot.pace);
        k.g1 = gauss();
        k.g2 = gauss();
        k.g3 = gauss();
        k.time = time;
        k.x = a.x; k.z = a.z;
        Athlete o = p[1 - who];
        k.ox = o.x; k.oz = o.z;
        k.depth = o.z * o.side;
        if (task != null && who == 0) task.judge(this, k);
        // Played without need, a high ball is a present for anyone who is not at the net
        weak = k.lob ? !k.trouble && k.depth > 7.5f : k.trouble;
        launch(ball, k, q, k.shot.pace, false);
        a.hitX = ball.x; a.hitY = ball.y; a.hitZ = ball.z;
        lastQuality = q;
        last = k;
        untouched = false;
        float pace01 = k.shot.pace;
        a.stroking = true;
        a.strokeT = 0;
        a.energy = Math.max(0, a.energy - 0.010f * (0.4f + pace01 * pace01 * 1.6f) * (1.2f - a.stats.v[Stats.STAMINA]));
        rallyHits++;
        strokes++;
        serveInFlight = false;
        afterHit(who);
        k.landX = path.landX;
        k.landZ = path.landZ;
        k.run = reachGap(o);
        if (listener != null) listener.onHit(who, st, pace01, q);
    }

    // ---- Computer play and footwork help -----------------------------------------------------------------------

    private void think(int who) {
        Athlete a = p[who];
        if (who != receiver) return;
        boolean human = !cpu[who];
        if (human && tapped) {
            nudge(a);
            return;
        }
        float delay = human ? (footwork == 2 ? 0.12f : 0.30f) : 0.43f - 0.18f * a.stats.v[Stats.AGILITY];
        if (serveInFlight) delay += 0.10f;
        if (planned[who] || sinceHit < delay) return;
        planned[who] = true;
        a.hurry = human && footwork == 1 ? 0.88f : 1;
        choosePlace(a, who);
        a.go(planX[who], planZ[who]);
    }

    /** Small last steps so that a player who is already in the right area is not jammed or overstretched. */
    private void nudge(Athlete a) {
        if (Math.abs(a.x - a.tx) + Math.abs(a.z - a.tz) > 0.35f) return;
        float ttc = timeToContact(a);
        if (ttc < 0.05f || ttc > 0.55f) return;
        float dx = path.x[contactIndex] - a.x;
        float want = dx >= 0 ? 0.72f : -0.72f;
        float d = dx - want;
        if (Math.abs(d) > 0.12f && Math.abs(d) < 0.9f) a.go(a.x + d, a.z);
    }

    /** Picks the most comfortable spot from which the predicted ball can be met in time. */
    private void choosePlace(Athlete a, int who) {
        float best = 1e9f;
        int now = pathNow();
        float sp = a.topSpeed();
        boolean leave = path.firstBounce >= 0 && !Court.inSingles(path.landX * 0.97f, path.landZ * 0.985f);
        planX[who] = a.x;
        planZ[who] = a.z;
        if (leave) return;
        for (int i = now; i < path.n; i += 3) {
            if (path.z[i] * a.side < 0.5f) continue;
            boolean volley = path.bounces[i] == 0;
            if (volley && (serveInFlight || path.z[i] * a.side > 7f)) continue;
            float y = path.y[i];
            if (y > 2.6f) continue;
            float bx = path.x[i], bz = path.z[i] + 0.38f * a.side;
            if (bz * a.side > 16) continue;
            float t = (i - now) * Ball.DT;
            for (int k = -1; k <= 1; k += 2) {
                float off = 0.74f * k; // ball to the right (+x) or left of the player
                float px = bx - off;
                float d = (float) Math.sqrt((px - a.x) * (px - a.x) + (bz - a.z) * (bz - a.z));
                float need = d / sp + 0.16f;
                float lack = Math.max(0, need - t);
                boolean fore = k * a.side * a.hand > 0;
                float comfort = y > 1.95f ? 0.3f : Math.abs(y - 1.0f);
                float prefer = fore ? 0 : 0.10f + 0.5f * (a.stats.v[Stats.FOREHAND] - a.stats.v[Stats.BACKHAND]);
                float deep = Math.max(0, bz * a.side - 13.2f) * 0.22f;
                float cost = lack * 9f + comfort * 0.8f + d * 0.10f + prefer + deep + (volley ? 0.15f : 0) + t * 0.12f;
                if (cost < best) {
                    best = cost;
                    planX[who] = px;
                    planZ[who] = bz;
                }
            }
        }
    }

    private void cpuArm(int who) {
        Athlete a = p[who];
        if (a.armed || who == lastHitter || sinceHit < 0.25f) return;
        Athlete o = p[1 - who];
        Style st = style[who];
        if (mode == LESSON) {
            // The right answer is out of reach; any other comes back to the open side
            if (task.good) return;
            a.armed = true;
            a.armedAt = time;
            a.shot.set(o.x > 0 ? -2.8f : 2.8f, 8.6f, 0.6f, 0, false);
            return;
        }
        a.armed = true;
        a.armedAt = time;
        float far = -a.side;
        if (mode == FREE_RALLY || mode == DRILL) {
            // Keep the ball coming back to a friendly spot near the other player.
            a.shot.set(clamp(o.x * 0.5f + (rnd.nextFloat() - 0.5f) * 2.4f, -2.4f, 2.4f), far * (8.4f + rnd.nextFloat()), 0.22f, 0, false);
            return;
        }
        float mean = (a.stats.v[Stats.FOREHAND] + a.stats.v[Stats.BACKHAND]) * 0.5f;
        // Hurried players play safer.
        float d = (float) Math.sqrt((planX[who] - a.x) * (planX[who] - a.x) + (planZ[who] - a.z) * (planZ[who] - a.z));
        float hurried = clamp(d / 4f, 0, 1);
        float nerve = clamp((0.12f + st.risk) * (0.7f + 0.5f * mean) * (1 - 0.6f * hurried), 0, 1);
        boolean chance = weak;
        // Nobody waits for ever: after a dozen strokes they begin to go for more
        float itch = clamp((rallyHits - 9) / 14f, 0, 1), bored = clamp((rallyHits - 22) / 16f, 0, 1);
        float oDepth = o.z * o.side;
        float r = rnd.nextFloat();
        if (oDepth < 6.5f) {
            // Opponent at the net: pass them or go over them.
            if (rnd.nextFloat() < hurried * (1.25f - 0.6f * mean)) {
                // No time to pick a side
                a.shot.set(clamp(o.x + (rnd.nextFloat() - 0.5f) * 3, -3, 3), far * 8, 0.4f, 0, false);
                return;
            }
            if (r < 0.35f + st.loop) {
                a.shot.set(clamp(-o.x * 0.6f, -2.5f, 2.5f), far * 10.4f, 0.1f, 0, false);
            } else {
                float sd = o.x > 0 ? -1 : 1;
                a.shot.set(sd * (2.7f + 0.8f * nerve), far * 8.5f, 0.55f + 0.35f * nerve, 0, false);
            }
            return;
        }
        if (r < st.touch * (1 - hurried) && a.z * a.side < 12.6f && oDepth > 10.5f) {
            float sd = o.x > 0 ? -1 : 1;
            a.shot.set(sd * (1.6f + rnd.nextFloat() * 1.4f), far * 3.2f, 0.12f, 0, true);
            return;
        }
        if (r > 1 - st.loop * (hurried > 0.6f ? 1 : 0.4f * (1 - itch)) || hurried > 0.85f - 0.4f * mean && rnd.nextFloat() < (1.1f * mean - 0.15f) * (1 - 0.85f * itch)) {
            a.shot.set((rnd.nextFloat() - 0.5f) * 5f, far * 10.2f, 0.1f, 0, false);
            return;
        }
        float open = o.x > 0.2f ? -1 : o.x < -0.2f ? 1 : (rnd.nextBoolean() ? 1 : -1);
        if (rnd.nextFloat() < 0.04f + 0.38f * (1 - mean)) open = -open; // sometimes behind them, or simply the wrong choice
        float width = rnd.nextFloat() < st.patience * (1.15f - 0.9f * mean) * (1 - itch) ? 1.4f * rnd.nextFloat() : 2.0f + 1.65f * (0.35f * rnd.nextFloat() + 0.65f * nerve);
        float dep = 8.3f + 2.2f * (0.4f * rnd.nextFloat() + 0.6f * mean);
        float pc = 0.30f + 0.26f * mean + 0.26f * nerve - 0.15f * hurried + 0.22f * itch + 0.30f * bored + (rnd.nextFloat() - 0.5f) * 0.16f;
        if (chance && rnd.nextFloat() < 0.35f + 0.6f * mean) {
            // A weak ball: this is the moment to go for it
            pc = 0.62f + 0.3f * nerve;
            width = 2.4f + 0.8f * nerve;
        }
        pc = clamp(pc, 0.1f, 1);
        // Nobody aims closer to the lines than their own hand allows
        float sig = (0.32f + 0.5f * hurried + (chance ? CHANCE : RISK) * pc * pc) * (1.15f - 0.62f * mean), room = WIDE - 0.7f * st.risk - 0.5f * itch - 0.5f * bored;
        width = Math.min(width, Math.max(0.6f, Court.HALF_WID - sig * 0.75f * room));
        dep = Math.min(dep, Math.max(6.5f, Court.HALF_LEN - sig * room));
        a.shot.set(open * width, far * dep, pc, 0, false);
    }

    private float gauss() {
        float g = (float) rnd.nextGaussian();
        return Math.max(-2.4f, Math.min(2.4f, g));
    }

    private static float clamp(float v, float a, float b) {
        return v < a ? a : v > b ? b : v;
    }

    private static float clampAbs(float v, float m) {
        return v > m ? m : v < -m ? -m : v;
    }
}
