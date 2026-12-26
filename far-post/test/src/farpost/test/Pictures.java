package farpost.test;

import farpost.game.*;
import farpost.gfx.*;
import farpost.sim.*;

/** Pictures every piece of gear and every rival's head, twice each on black and white, for tools/make_icon.py. Argument: out dir. */
public final class Pictures {
    public static void main(String[] a) {
        int w = 448, h = w, n = 0;
        DeskGl gl = new DeskGl(w, h, 4);
        World world = new World(gl, new Font(gl, new Desk()), new Desk());
        world.visit(2);
        Kick k = new Kick(1); k.setup(0, 12, 0);
        for (int kind = 0; kind < 5; kind++) for (int i = 0; i < (kind < 4 ? Gear.ALL[kind].length : 32); i++, n++) {
            world.hideAll();
            Look l = kind < 4 ? new Look() : Rival.ALL[i].look;
            l.number = kind < 4 ? 10 : l.number;
            if (kind < 4) { l.keeper = kind == Gear.GLOVES; Gear.ALL[kind][i].wear(l); }
            if (kind == Gear.BALL) Gear.ALL[kind][i].on(world);
            world.kicker.look = l;
            for (int j = 0; j < 40; j++) world.portrait(world.kicker, 0, 12, kind == Gear.KIT ? 0.25f : 0, 1 / 20f, kind == Gear.GLOVES ? 2 : 3, null);
            float x = k.ball.x, y = k.ball.y, z = k.ball.z;
            if (kind == Gear.KIT) world.cam.want(0, 1.10f, 16, 0, 1.03f, 12, 0.135f);
            else if (kind == Gear.BOOTS) world.cam.want(1.6f, 0.75f, 13.1f, 0.0f, 0.045f, 12.07f, 0.125f);
            else if (kind == Gear.BALL) world.cam.want(x + 0.5f, y + 0.6f, z + 1.8f, x, y, z, 0.066f);
            else if (kind == Gear.GLOVES) { float[] at = new float[45]; world.kicker.joints(at); float hx = at[15], hy = at[16], hz = at[17]; world.cam.want(hx + 0.25f, hy + 0.15f, hz + 1.9f, hx, hy - 0.05f, hz, 0.12f); }
            else { float[] at = new float[45]; world.kicker.joints(at); float hx = at[6], hy = at[4] + 0.135f, hz = at[8]; world.cam.want(hx + 0.32f, hy + 0.06f, hz + 1.3f, hx, hy, hz, 0.178f); }
            world.cam.cut();
            for (int b = 0; b < 2; b++) { gl.clear(b, b, b); world.still(k, kind == 4 ? 0 : kind == Gear.BALL ? 4 : kind + 1 - (kind == 3 ? 1 : 0), w, h); gl.save(a[0] + "/pic" + (n < 10 ? "0" : "") + n + (b == 0 ? "k" : "w") + ".png"); }
        }
    }
}
