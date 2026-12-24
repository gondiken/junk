package farpost.test;

import farpost.U;
import farpost.gfx.*;
import farpost.sim.*;

/** Stills of the grounds and movements, for looking at. Arguments: out dir, what (places, back, swing, dive, faces), width, height. */
public final class Look3D {
    public static void main(String[] a) {
        String what = a[1];
        int w = Integer.parseInt(a[2]), h = Integer.parseInt(a[3]);
        DeskGl gl = new DeskGl(w, h, 4);
        Font f = new Font(gl, new Desk());
        World world = new World(gl, f, new Desk());
        world.keeper.look.keeper = true; world.keeper.look.shirt = 0xF0A53A; world.keeper.look.shorts = 0x31405C; world.keeper.look.socks = 0xF0A53A; world.keeper.look.number = 1;
        for (int i = 0; i < World.WALL; i++) { Look l = world.wall[i].look; l.shirt = 0xD9573F; l.shirt2 = 0xFBF6EA; l.pattern = 1; l.shorts = 0xFBF6EA; l.socks = 0xD9573F; l.skin = i; l.hair = (i * 5 + 1) % 12; l.hairColor = i; l.number = i + 2; }
        int from = a.length > 4 ? Integer.parseInt(a[4]) : 0, to = a.length > 5 ? Integer.parseInt(a[5]) : 8;
        for (int p = from; p < to; p++) {
            Kick k = new Kick(p);
            boolean pl = what.equals("places") || what.equals("back");
            world.visit(pl ? p : a.length > 6 ? Integer.parseInt(a[6]) : 1);
            k.setup(what.equals("back") ? 2 : -3.5f + p, 21, 0);
            k.wall(4, 0.6f, 9.15f); k.wallJump = 0.35f;
            Strike s = new Strike(); s.aimX = 2.6f; s.aimY = 1.7f; s.speed = 25; s.curl = 10; s.dip = Strike.dipFor(25);
            world.kicker.on = true;
            if (what.equals("swing")) {
                k.strike(s);
                float at = new float[]{0, 0.07f, 0.13f, 0.17f, 0.20f, 0.26f, 0.38f, 0.7f}[p];
                for (float t = 0; t < at; t += 1 / 60f) { k.advance(1 / 60f); world.pose(k, false, true, 1 / 60f, false); }
                world.pose(k, false, true, 1 / 60f, at == 0);
                world.cam.want(k.bx + 2.6f, 1.3f, k.bz + 1.5f, k.bx - 0.3f, 0.8f, k.bz, 0.32f);
            } else if (what.equals("dive")) {
                k.strike(s); k.keeper.computer = false;
                float[][] t = {{2.7f, 1.9f}, {2.7f, 1.9f}, {2.7f, 1.9f}, {2.7f, 1.9f}, {-2.5f, 0.3f}, {-2.5f, 0.3f}, {0.3f, 2.3f}, {-0.5f, 0.3f}};
                float[] at = {0.10f, 0.25f, 0.45f, 0.8f, 0.25f, 0.5f, 0.3f, 0.35f};
                for (float q = 0; q < 0.3f; q += 1 / 60f) { k.advance(1 / 60f); world.pose(k, false, true, 1 / 60f, false); }
                k.keeper.dive(t[p][0], t[p][1]);
                for (float q = 0; q < at[p]; q += 1 / 60f) { k.advance(1 / 60f); world.pose(k, false, true, 1 / 60f, false); }
                world.cam.want(0, 1.5f, 6.5f, 0, 1.2f, 0, 0.62f);
            } else if (what.equals("faces")) {
                world.hideAll();
                Look l = world.kicker.look; l.hair = p; l.skin = p % 6; l.hairColor = p % 7; l.pattern = p; l.shirt2 = 0xD9573F;
                for (int i = 0; i < 40; i++) world.portrait(world.kicker, 0, 12, 0, 1 / 20f, 0);
                world.cam.want(0.4f, 1.5f, a.length > 7 ? 13.6f : 15.4f, 0, a.length > 7 ? 1.55f : 0.95f, 12, 0.22f);
                world.showBall = false;
            } else {
                world.pose(k, false, true, 1 / 60f, true);
                if (what.equals("back")) world.frameSave(k.bx, k.bz, w / (float) h); else world.frameShot(k.bx, k.bz, w / (float) h);
            }
            world.cam.cut();
            gl.clear(0, 0, 0);
            world.draw(k, 0, w, h);
            gl.save(a[0] + "/" + what + p + ".png");
            System.out.println(what + p + " triangles " + world.triangles());
        }
        gl.check("end");
    }
}
