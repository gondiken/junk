package kickabout;

import java.util.ArrayList;
import java.util.List;

import kickabout.data.Gear;
import kickabout.gfx.Scene;
import kickabout.gfx.World;
import kickabout.sim.Match;
import kickabout.sim.MatchConfig;
import kickabout.sim.Pad;
import kickabout.sim.Pitch;
import kickabout.sim.Player;

/** One match being played: fixed-step simulation, smooth drawing in between, sounds, replays. */
public final class Session {
    public final Match m;
    public final Pad pad = new Pad();
    private final Scene prev = new Scene(), cur = new Scene(), show = new Scene();
    private float acc, simTime;
    private final World world;
    private final Game game;
    // Replay ring: 12 seconds at 30 a second.
    private static final int RN = 360;
    private final Scene[] ring = new Scene[RN];
    private int ringAt, ringN, recordStep;
    public boolean replaying;
    private float replayT, replayFrom, replayTo, replayEnd;
    private boolean replayDue;
    /** The reason for the last goal, and where the replay stops to show it: seconds before now, or 0. */
    public String why = "";
    private float holdAt, held;
    private Player holdOn;
    private boolean holdOurs;
    private int holds, told;
    /** A word or two beside something that just went wrong. */
    public String tag = "";
    public float tagT = 9, tagX, tagZ;
    private int cuts, hops, cutsSaid, hopsSaid;
    private final float[] at = new float[2];
    /** Short message: goal, card, stage. */
    public String note = "", noteSub = "";
    public float noteT = 9;
    public float fade;
    /** The team-mate a pass would find now, or the one the switch button would give. */
    public Player mate;
    /** Where a pass would go now. */
    public float passX, passZ;
    /** How far along that pass gets before someone cuts it out; 1 when it arrives. */
    public float cut = 1;
    private float netX, netY, netZ;
    public float crowdLevel;
    private float introT;
    /** Seconds left of the sweep over the ground before kick-off. */
    public float introLeft;
    static final float INTRO = 3.8f;
    private static final int[] FRIENDS = {10, 7}, ALONE = {};
    private boolean posed;
    private int doneCam = -1;
    final World.Markers mk = new World.Markers();

    public final int ground;

    public Session(Game g, MatchConfig c, int ground) { this(g, new Match(c), ground); }

    public Session(Game g, Match match, int ground) {
        game = g; world = g.world; this.ground = ground;
        m = match;
        world.setMatch(m, ground);
        for (int i = 0; i < RN; i++) ring[i] = new Scene();
        prev.capture(m); cur.capture(m); show.copy(cur);
        world.cam.cut();
        introLeft = c0(m) ? INTRO : 0;
    }

    private static boolean c0(Match m) { return m.cfg.human >= 0 && !m.cfg.practice && !m.cfg.shootoutOnly && m.ticks() == 0; }

    private void endIntro() { introLeft = 0; game.sound(Sfx.WHISTLE, 0.35f, 1); }

    public void skip() {
        if (introLeft > 0) { endIntro(); world.cam.cut(); return; }
        if (replaying) endReplay();
        else if (m.phase == Match.GOAL) { m.skipGoal(); replayDue = false; }
    }

    public boolean skippable() { return introLeft > 0 && introLeft < INTRO - 0.3f || replaying || m.phase == Match.GOAL && m.phaseT > 0.5f; }

    /** Advance by real time and draw. live=false holds the match still (paused or behind a menu). */
    public void frame(float dt, boolean live, float aspect, Controls ctl, boolean showMarkers) {
        noteT += dt;
        introT += dt;
        fade = Math.max(0, fade - dt * 3.2f);
        crowdLevel = Math.max(0, crowdLevel - dt * 0.25f);
        if (m.cfg.human < 0 && game.screen != Game.PLAY && game.posing()) { pose(dt, aspect); return; }
        if (posed) { posed = false; world.party(-1, 0); world.cam.cut(); }
        if (replaying) { stepReplay(live ? dt : 0, aspect); return; }
        if (introLeft > 0) {
            if (live) introLeft -= dt;
            show.copy(cur);
            world.cam.zoom = game.set.camera;
            world.cam.intro(1 - Math.max(0, introLeft) / INTRO, aspect, dt);
            world.wind(-1, 0);
            world.draw(show, null, dt, aspect);
            if (introLeft <= 0) endIntro();
            return;
        }
        if (live) {
            if (ctl != null) ctl.fill(pad);
            // The ball crossing the line is worth a second look, so time stretches for a moment.
            boolean slow = m.phase == Match.GOAL && m.phaseT < 0.22f && !m.cfg.practice;
            acc += Math.min(dt, 0.1f) * (m.drill != null ? m.drill.slow() : slow ? 0.35f : 1);
            // The crowd warms up as the ball nears either goal.
            if (m.phase == Match.PLAY) crowdLevel = Math.max(crowdLevel, 0.45f * U.smooth(Pitch.HL - 22, Pitch.HL - 6, Math.abs(m.ball.x)));
            boolean first = true;
            while (acc >= Match.DT && !(m.drill != null && m.drill.over)) {
                acc -= Match.DT;
                prev.copy(cur);
                m.setPad(m.cfg.human >= 0 ? pad : null);
                m.step(m.cfg.human >= 0 ? pad : null);
                if (first && ctl != null) { ctl.seen(pad); first = false; }
                simTime += Match.DT;
                Player on = m.controlled;
                if (on != null && m.phase == Match.PLAY && on.y < 0.05f) {
                    float sp = U.len(on.vx, on.vz);
                    stride += sp * Match.DT;
                    // Boots on turf, for the player under your thumb only.
                    if (stride > 1.15f + sp * 0.10f) { stride = 0; if (sp > 2.5f) game.sound(Sfx.STEP, 0.05f + sp * 0.014f, 0.94f + (m.ticks() % 7) * 0.02f); }
                }
                cur.capture(m); cur.time = simTime;
                events(); tags();
                if (++recordStep % 4 == 0 && (m.phase == Match.PLAY || m.phase == Match.GOAL || m.phase == Match.DEAD)) { ring[ringAt].copy(cur); ringAt = (ringAt + 1) % RN; ringN = Math.min(RN, ringN + 1); }
                if (m.phase == Match.GOAL && replayDue && m.phaseT > 2.7f) { startReplay(); break; }
            }
        }
        show.blend(prev, cur, acc / Match.DT);
        camera(live ? dt : dt * 0.25f, aspect);
        if (showMarkers) marks();
        int wf = -1;
        if (m.charge >= 0 && m.chargeShot && m.controlled != null) wf = m.controlled.side * 11 + m.controlled.slot;
        world.wind(wf, Math.max(0, m.charge));
        world.draw(show, showMarkers ? mk : null, live ? dt : 0, aspect);
    }

    private void camera(float dt, float aspect) {
        world.cam.zoom = game.set.camera;
        if (m.cfg.human < 0 && game.screen != Game.PLAY) { world.cam.menu(introT, dt); return; }
        if (m.isPens()) { world.cam.penalty(m.penEnd, dt); return; }
        if (m.phase == Match.GOAL && m.scorer != null && m.phaseT > 0.9f) { world.cam.hero(show.fig[fig(m.scorer) * Scene.F], show.fig[fig(m.scorer) * Scene.F + 2], m.phaseT, dt); return; }
        if (m.phase == Match.FULLTIME && m.cfg.human >= 0) {
            // Stay with someone from the winning side while the figures are read.
            if (doneCam < 0) { Player b = m.scorer != null && m.winner() == m.scorer.side ? m.scorer : m.teams[Math.max(0, m.winner())].p[9]; doneCam = fig(b.off ? m.teams[b.side].p[1] : b); }
            world.cam.hero(show.fig[doneCam * Scene.F], show.fig[doneCam * Scene.F + 2], m.phaseT, dt);
            return;
        }
        float lead = 0;
        if (m.cfg.human >= 0 && m.phase == Match.PLAY) lead = m.attacking() ? 4.5f : -1.5f;
        // Near their goal, look ahead so that the goal itself stays clear of the buttons.
        if (m.cfg.human >= 0 && m.attacking()) lead += 7 * U.smooth(Pitch.HL - 34, Pitch.HL - 20, m.ball.x);
        // In a lesson everyone who matters is in view: ahead of the ball, or between it and your goal.
        if (m.drill != null) lead = m.drill.id == kickabout.sim.Watch.CORNER ? lead : m.attacking() || m.owner == null && m.lastSide == 0 ? 8 : -4;
        lead += U.clamp(m.ball.vx * 0.18f, -3, 3);
        world.cam.follow(show.bx, show.bz, lead, aspect, dt);
    }

    /** The figures on the home and gear screens. */
    private void pose(float dt, float aspect) {
        posed = true;
        int k = game.poseKind();
        int main = k == Scene.HOLD ? 0 : 9;
        show.pose(k, main, game.screen == Game.HOME && aspect > 1.95f ? FRIENDS : ALONE, game.poseT, 0.74f);
        world.party(k == Scene.PARTY ? main : -1, game.wearing(Gear.PARTY).index);
        world.cam.showcase(0, 0, game.time, aspect, U.clamp(game.menus.edge() / (720 * aspect), 0.42f, 0.74f));
        world.wind(-1, 0);
        world.draw(show, null, dt, aspect);
    }

    static int fig(Player p) { return p.side * 11 + p.slot; }

    private void marks() {
        mate = null;
        mk.controlled = mk.target = mk.carrier = mk.cutter = -1; mk.place = false; mk.landing = false; mk.aim = false;
        Player c = m.controlled;
        if (m.isPens() || m.over() || c == null) return;
        if (m.phase == Match.GOAL || m.phase == Match.HALFTIME) return;
        mk.controlled = fig(c);
        // Gold is always the player under your thumb, blue the team-mate a button acts on, red the player to stop.
        mk.color = 0xFFD257;
        float mg = pad.mag();
        if (mg > 0.2f) { mk.aim = true; mk.aimX = pad.mx / mg; mk.aimZ = pad.mz / mg; }
        boolean mine = m.owner == c || m.phase == Match.RESTART && m.taker == c;
        if (mine) {
            float dx = mg > 0.2f ? pad.mx / mg : U.cos(c.heading), dz = mg > 0.2f ? pad.mz / mg : U.sin(c.heading);
            boolean high = m.charge > 0 && !m.chargeShot;
            float reach = high ? 14 + m.charge * 24 : 12;
            Player t = m.meant(c, pad, high ? reach : 13, high);
            // With nobody there the ball still goes that way.
            passX = t != null ? t.x : U.clamp(c.x + dx * reach, 1 - Pitch.HL, Pitch.HL - 1); passZ = t != null ? t.z : U.clamp(c.z + dz * reach, 1 - Pitch.HW, Pitch.HW - 1);
            if (t != null) { mk.target = fig(t); mate = t; }
            // A low ball stops where someone will cut it out.
            Player x = high ? null : m.cutter(c, passX + (t != null ? t.vx * 0.4f : 0), passZ + (t != null ? t.vz * 0.4f : 0));
            cut = x == null ? 1 : m.cutAt;
            if (x != null && m.phase == Match.PLAY) mk.cutter = fig(x);
        } else if (!m.attacking() && m.phase == Match.PLAY) {
            mate = m.nextDefender();
            if (m.owner != null && m.owner.side != c.side && m.owner.state != Player.HOLD) mk.carrier = fig(m.owner);
        }
        if (m.drill != null && m.drill.place(at)) { mk.place = true; mk.placeX = at[0]; mk.placeZ = at[1]; mk.placeColor = 0xFFD257; }
        // Show where a high ball will land.
        if (m.owner == null && m.phase == Match.PLAY && (m.ball.y > 2.2f || m.ball.vy > 5)) {
            float y = m.ball.y - 0.9f, vy = m.ball.vy, g = Pitch.GRAVITY;
            float t = (vy + U.sqrt(Math.max(0, vy * vy + 2 * g * Math.max(0, y)))) / g;
            mk.landing = true; mk.landX = m.ball.x + m.ball.vx * t * 0.97f; mk.landZ = m.ball.z + m.ball.vz * t * 0.97f;
            if (Math.abs(mk.landX) > Pitch.HL + 1 || Math.abs(mk.landZ) > Pitch.HW + 2) mk.landing = false;
        }
    }

    private float stride;

    /** The current message is a goal for the person's side and gets the full treatment. */
    public boolean big;

    private void say(String a, String b) { note = a; noteSub = b; noteT = 0; if (!a.equals("Goal")) big = false; }

    private void events() {
        for (Match.Event e : m.events) {
            boolean ours = e.side == m.cfg.human;
            switch (e.kind) {
                case Match.E_KICK: game.sound(Sfx.KICK, 0.35f + e.v * 0.6f, 1.12f - e.v * 0.25f + U.sin(m.ticks() * 1.7f) * 0.05f); if (ours && e.p == m.controlled) game.buzz(8, 60); break;
                case Match.E_SHOT: game.sound(Sfx.SHOT, 0.8f, 1); world.cam.nudge(U.clamp((e.v - 17) * 0.012f, 0, 0.10f)); crowdLevel = Math.max(crowdLevel, 0.35f); if (ours) game.buzz(14, 110); break;
                case Match.E_BOUNCE: game.sound(Sfx.BOUNCE, U.clamp(e.v / 12, 0.05f, 0.5f), 1); break;
                case Match.E_POST: game.sound(Sfx.POST, 0.7f, 1); world.cam.nudge(0.12f); game.buzz(20, 90); crowdLevel = 0.6f; break;
                case Match.E_NET: if (m.phase == Match.GOAL || m.isPens() || e.v > 3) game.sound(Sfx.NET, 0.6f, 1); world.netHit(m.ball.x, m.ball.y, m.ball.z, m.ball.speed() + 8); break;
                case Match.E_SAVE: game.sound(Sfx.SAVE, 0.8f, 1); game.sound(Sfx.CLAP, 0.35f, 1); crowdLevel = 0.5f; break;
                case Match.E_CATCH: game.sound(Sfx.SAVE, 0.4f, 1.1f); break;
                case Match.E_TACKLE: game.sound(Sfx.TACKLE, 0.35f + e.v * 0.4f, 1); if (e.p != null) world.puff(e.p.x, e.p.z, 0.55f + e.v * 0.4f); if (e.p == m.controlled) game.buzz(12, 90); break;
                case Match.E_WHISTLE: game.sound(Sfx.WHISTLE, 0.45f, 1); break;
                case Match.E_WHISTLE_END: game.sound(Sfx.WHISTLE_END, 0.45f, 1); break;
                case Match.E_FOUL: say("Free kick", ""); break;
                case Match.E_CARD: say(e.v > 1.5f ? "Red card" : "Yellow card", e.p.info.name); break;
                case Match.E_GOAL: goal(e); break;
                case Match.E_MISS: if (e.v > 0.5f) { game.sound(Sfx.AWW, 0.45f, 1); say("Missed", e.p.info.name); } break;
                case Match.E_NEAR: game.sound(Sfx.AWW, 0.35f, 1); crowdLevel = 0.4f; break;
                case Match.E_CUT: fade = 1; world.cam.cut(); world.clearTrail(); prev.copy(cur); break;
                case Match.E_SWITCH: if (e.v > 0.5f) game.sound(Sfx.SWITCH, 0.35f, 1); break;
                default:
            }
        }
        m.events.clear();
    }

    private void goal(Match.Event e) {
        boolean ours = e.side == m.cfg.human || m.cfg.human < 0;
        big = false;
        game.sound(Sfx.CHEER, ours ? 0.8f : 0.45f, 1);
        crowdLevel = 1;
        world.cheer = ours ? 1 : 0.55f;
        if (ours) game.buzz(40, 120);
        world.cam.nudge(0.12f);
        world.party(ours && e.p != null && m.cfg.human >= 0 && e.side == e.p.side ? fig(e.p) : -1, game.wearing(Gear.PARTY).index);
        if (ours && m.cfg.human >= 0 && !m.isPens()) world.confetti(m.ball.x > 0 ? 1 : -1, m.teams[0].club.shirt, m.teams[0].club.shirt2);
        if (e.v > 0.5f) { say("Scored", e.p == null ? "" : e.p.info.name); return; }
        Match.Goal g = m.goals.isEmpty() ? null : m.goals.get(m.goals.size() - 1);
        if (m.isPens()) { say("Goal", e.p.info.name + " from the spot"); return; }
        if (m.drill != null) return;
        big = ours && m.cfg.human >= 0;
        why = g == null || !game.set.coach || m.cfg.practice || m.cfg.human < 0 ? "" : kickabout.sim.Watch.say(g.why, ours);
        holdAt = 0;
        if (g != null && game.set.coach && holds < 2 && (told >> g.why & 1) == 0 && g.before > 0.35f) { holdAt = g.before; holdOn = g.look; holdOurs = ours; }
        if (g != null) say("Goal", g.own ? g.name + ", own goal" : g.name + (m.cfg.practice ? "" : "  " + g.minute + "'"));
        replayDue = game.set.replays && !m.cfg.practice;
        replayEnd = m.ball.x > 0 ? 1 : -1;
    }

    // ------------------------------------------------------------ replays

    private void startReplay() {
        replayDue = false;
        if (ringN < 60) return;
        replaying = true; whyA = 0;
        fade = 1;
        world.cam.cut(); world.clearTrail(); world.clearPaper();
        // From about three seconds before the ball crossed the line to just after.
        replayTo = 1.0f; replayT = 0; replayFrom = 0;
        float goalAge = 2.7f;
        if (holdAt > 0) holdAt += goalAge;
        replayFrom = Math.min(ringN / 30f - 0.1f, Math.max(goalAge + 3.2f, holdAt > 0 ? holdAt + 1.1f : 0));
        held = 0;
        // Only when there is a moment's run-up to it, or nobody would know what they are looking at.
        if (holdAt > replayFrom - 0.5f) holdAt = 0;
        if (holdAt > 0) { holds++; told |= 1 << m.goals.get(m.goals.size() - 1).why; }
        replayTo = goalAge - 0.9f;
    }

    private void stepReplay(float dt, float aspect) {
        float age = replayFrom - replayT;
        // Slow down for the finish.
        float sp = age < 2.7f + 1.0f ? 0.5f : 0.95f;
        boolean stop = holdAt > 0 && age <= holdAt && held < HOLD;
        if (stop) { held += dt; sp = 0; }
        replayT += dt * sp;
        age = replayFrom - replayT;
        if (age <= replayTo) { endReplay(); }
        float idx = Math.max(0.01f, age * 30);
        int i = (int) idx;
        float f = 1 - (idx - i);
        Scene a = ring[((ringAt - 2 - i) % RN + RN) % RN], b = ring[((ringAt - 1 - i) % RN + RN) % RN];
        show.blend(a, b, f);
        world.cam.replay(show.bx, show.by, show.bz, replayEnd, dt);
        world.wind(-1, 0);
        mk.controlled = mk.target = mk.carrier = mk.cutter = -1; mk.aim = mk.landing = mk.place = false;
        if (stop) {
            int o = holdOn != null ? fig(holdOn) * Scene.F : -1;
            mk.place = true; mk.placeX = o >= 0 ? show.fig[o] : show.bx; mk.placeZ = o >= 0 ? show.fig[o + 2] : show.bz; mk.placeColor = holdOurs ? 0xFFD257 : 0xE8502F;
        }
        whyA = holdAt == 0 || held > 0 ? Math.min(1, whyA + dt * 5) : 0;
        world.draw(show, mk, dt * sp, aspect);
    }

    /** How long a replay stands still, and how far the reason has appeared. */
    private static final float HOLD = 1.5f;
    public float whyA;

    /** Says so when a pass is cut out or a slide comes too soon; three times each is enough for one match. */
    private void tags() {
        tagT += Match.DT;
        kickabout.sim.Watch w = m.watch;
        boolean c = w.cut > cuts, h = w.hops > hops;
        cuts = w.cut; hops = w.hops;
        if (!game.set.coach || m.drill != null || m.cfg.human < 0) return;
        if (c && cutsSaid < 3) { cutsSaid++; tag("Cut out"); } else if (h && hopsSaid < 3) { hopsSaid++; tag("Too soon"); }
    }
    private void tag(String s) { tag = s; tagT = 0; tagX = m.ball.x; tagZ = m.ball.z; }

    private void endReplay() {
        if (!replaying) return;
        replaying = false;
        fade = 1;
        world.cam.cut(); world.clearTrail();
        m.skipGoal();
    }
}
