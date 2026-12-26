package farpost.test;

import farpost.game.*;
import farpost.gfx.*;
import farpost.sim.*;

/** Close looks at people, for criticism. Arguments: out dir, size, ground. */
public final class Close {
    public static void main(String[] a) {
        int w = Integer.parseInt(a[1]), h = w;
        DeskGl gl = new DeskGl(w, h, 4);
        Font f = new Font(gl, new Desk());
        World world = new World(gl, f, new Desk());
        world.visit(Integer.parseInt(a[2]));
        Kick k = new Kick(1); k.hasKeeper = false; k.setup(0.6f, 12.3f, 0);
        Save save = new Save(new Desk());
        Look me = save.me(false);
        float[][] c = {
            {0.25f, 1.62f, 13.25f, 0, 1.56f, 12, 0.20f}, {0.9f, 1.55f, 13.9f, 0, 1.25f, 12, 0.24f}, {-1.4f, 1.5f, 10.4f, 0, 1.2f, 12, 0.24f}, {0.45f, 0.35f, 13.0f, 0.02f, 0.12f, 12.05f, 0.24f},
            {0.25f, 1.62f, 13.25f, 0, 1.56f, 12, 0.20f}, {0.3f, 1.4f, 14.2f, 0, 1.1f, 12, 0.24f}, {0.5f, 1.15f, 13.3f, 0.25f, 0.95f, 12.2f, 0.22f}, {0.3f, 1.35f, 17.2f, 0, 0.98f, 12, 0.24f}};
        int[] who = {-1, 1, 6, -1, 13, 19, -2, 28};
        if (a.length > 3) { // Every head, from the front and from behind.
            for (int i = 0; i < 24; i++) {
                world.hideAll();
                Look l = new Look(); l.hair = i % 12; l.skin = (i * 5 + 1) % 6; l.hairColor = i % 7; l.face = i % 3; l.beard = i % 6 == 2; l.number = i; l.shirt = 0x3E7FC0; l.trim = 0xD9573F;
                world.kicker.look = l;
                for (int j = 0; j < 40; j++) world.portrait(world.kicker, 0, 12, 0, 1 / 20f, 3, null);
                if (i < 12) world.cam.want(0.45f, 1.68f, 13.05f, 0, 1.64f, 12, 0.2f); else world.cam.want(-0.8f, 1.72f, 11.2f, 0, 1.64f, 12, 0.2f);
                world.cam.cut();
                gl.clear(0, 0, 0); world.draw(k, 0, w, h); gl.save(a[0] + "/head" + (i < 10 ? "0" : "") + i + ".png");
            }
            return;
        }
        for (int i = 0; i < 8; i++) {
            world.hideAll();
            world.kicker.look = who[i] == -1 ? me : who[i] == -2 ? save.me(true) : i == 5 ? Rival.ALL[who[i]].inGoal() : Rival.ALL[who[i]].look;
            for (int j = 0; j < 40; j++) world.portrait(world.kicker, 0, 12, 0, 1 / 20f, i == 5 || i == 6 ? 2 : i == 7 ? 1 : 3, null);
            world.cam.want(c[i][0], c[i][1], c[i][2], c[i][3], c[i][4], c[i][5], c[i][6]); world.cam.cut();
            gl.clear(0, 0, 0); world.draw(k, 0, w, h); gl.save(a[0] + "/close" + i + ".png");
        }
    }
}
