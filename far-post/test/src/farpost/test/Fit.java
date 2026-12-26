package farpost.test;

import farpost.U;
import farpost.game.*;
import farpost.gfx.*;
import farpost.sim.*;

/**
 * Follows one person closely through a kick, to judge how they move and how their clothes sit.
 * Arguments: out dir, size, who (0 kicker, 1 wall, 2 keeper), way the kick ends (0 goal, 1 wide, 2 saved) + 10 * variation,
 * camera turned round the person (degrees, 0 from the front), height looked at, half height seen, first second from the contact, step, count.
 */
public final class Fit {
    public static void main(String[] a) {
        int size = Integer.parseInt(a[1]), who = Integer.parseInt(a[2]), end = Integer.parseInt(a[3]) % 10, how = Integer.parseInt(a[3]) / 10, n = Integer.parseInt(a[9]);
        float round = Float.parseFloat(a[4]) * U.PI / 180, look = Float.parseFloat(a[5]), half = Float.parseFloat(a[6]), from = Float.parseFloat(a[7]), step = Float.parseFloat(a[8]), t = 0;
        DeskGl gl = new DeskGl(size, size, 4);
        World world = new World(gl, new Font(gl, new Desk()), new Desk());
        world.visit(1); world.kicker.look = new Save(new Desk()).me(false); world.kicker.on = true;
        Kick k = new Kick(5 + how); k.setup(-2 + how, 22, 0); k.wall(4, 0.4f, 9.15f); k.wallJumps = true; k.wallJump = 0.35f; k.keeper.computer = false; if (end == 0) k.hasKeeper = who == 2;
        Strike s = new Strike(); s.aimX = end == 1 ? 4.6f : end == 2 ? 1.4f : -2.6f; s.aimY = 1.5f + how * 0.11f; s.speed = 26 + how * 0.3f; s.dip = Strike.dipFor(26);
        world.pose(k, false, true, 1 / 60f, true);
        for (int i = 0; i < 40; i++) { k.advance(1 / 60f); world.pose(k, false, true, 1 / 60f, false); }
        k.strike(s); float start = 0; boolean hit = false; int shot = 0, frames = 0;
        // How long the run takes is not known beforehand, so it is run once to find out.
        Kick c = new Kick(5 + how); c.setup(-2 + how, 22, 0); for (int i = 0; i < 40; i++) c.advance(1 / 60f); c.strike(s); int lead = 0; while (c.phase != Kick.FLIGHT && lead < 900) { c.advance(1 / 60f); lead++; }
        float[] at = new float[45]; float face = 9;
        for (int f = 0; shot < n && f < 3000; f++) {
            t = (f - lead) / 60f;
            if (t >= from + shot * step - 1e-4f) {
                World.Actor p = who == 0 ? world.kicker : who == 1 ? world.wall[1] : world.keeper; p.joints(at);
                float w = p.facing() + round, r = 5;
                world.cam.want(at[0] + U.sin(w) * r, look + 0.35f, at[2] + U.cos(w) * r, at[0], look, at[2], half / r); world.cam.cut();
                gl.clear(0, 0, 0); world.draw(k, t, size, size); gl.save(a[0] + "/fit" + (shot < 10 ? "0" : "") + shot + ".png"); shot++;
            }
            if (k.phase == Kick.FLIGHT && k.since > 0.4f && k.since < 0.43f) k.steer(end == 2 ? 1.4f : -1.9f, s.aimY);
            k.advance(1 / 60f); world.pose(k, false, true, 1 / 60f, false);
        }
    }
}
