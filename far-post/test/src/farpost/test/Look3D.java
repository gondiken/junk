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
                // Eight moments from the finger going down to the ball well on its way.
                float at = new float[]{0, 0.16f, 0.28f, 0.38f, 0.46f, 0.53f, 0.62f, 0.78f, 0.96f, 1.2f, 1.6f}[p];
                k.run(); world.pose(k, false, true, 1 / 60f, true);
                boolean hit = false;
                for (float t = 0; t < at; t += 1 / 120f) { if (!hit && t > 0.12f) { k.strike(s); hit = true; } k.advance(1 / 120f); world.pose(k, false, true, 1 / 120f, false); }
                world.cam.want(k.bx + 3.8f, 1.2f, k.bz + 1.2f, k.bx + 0.3f, 0.85f, k.bz + 0.4f, 0.48f);
            } else if (what.equals("dive")) {
                k.strike(s); k.keeper.computer = false; k.keeper.agility = 1; k.wall(0, 0, 9);
                float[][] t = {{3.3f, 2.0f}, {-3.0f, 0.3f}, {1.8f, 1.1f}, {0.4f, 2.3f}};
                float[] at = {0.12f, 0.30f, 0.48f, 0.66f, 0.84f, 1.05f, 1.35f, 2.0f};
                while (k.phase != Kick.FLIGHT) { k.advance(1 / 60f); world.pose(k, false, true, 1 / 60f, false); }
                for (float q = 0; q < 0.2f; q += 1 / 60f) { k.advance(1 / 60f); world.pose(k, false, true, 1 / 60f, false); }
                float[] go = t[a.length > 7 ? Integer.parseInt(a[7]) : 0];
                k.keeper.dive(go[0], go[1], -1);
                for (float q = 0; q < at[p]; q += 1 / 60f) { k.advance(1 / 60f); world.pose(k, false, true, 1 / 60f, false); }
                world.cam.want(0, 1.5f, 6.5f, 0, 1.2f, 0, 0.62f);
            } else if (what.equals("keep")) {
                // A person's save seen from behind the goal, a frame every 0.1 s. Extra: 10 * finger pattern + target.
                int code = Integer.parseInt(a[7]), pat = code / 10;
                float[][] t = {{3.0f, 1.9f}, {-2.8f, 0.3f}, {1.6f, 1.1f}, {0.2f, 1.2f}, {-1.0f, 2.2f}, {0.5f, 0.2f}};
                float[] go = t[code % 10];
                k.setup(-1, 21, 0); k.wall(0, 0, 9); k.keeper.computer = false; k.keeper.agility = 1.32f; s = new Strike(); s.aimX = go[0] - (pat == 3 ? 1.5f : 0); s.aimY = go[1]; s.speed = 25; s.dip = Strike.dipFor(25);
                k.strike(s);
                world.pose(k, true, true, 1 / 60f, true);
                int n = 0; float begin = pat == 4 ? 0.06f : 0.30f, when = begin + p * 0.1f;
                while (k.phase < Kick.FLIGHT || k.since < when && n < 900) {
                    if (k.phase == Kick.FLIGHT && k.since > begin) {
                        float u = U.clamp((k.since - begin) / (pat == 0 || pat == 4 ? 0.03f : pat == 1 ? 0.25f : 0.5f), 0, 1);
                        if (pat == 2) k.steer(U.lerp(-go[0], go[0], u), U.lerp(1.05f, go[1], u)); else k.steer(go[0] * u, U.lerp(1.05f, go[1], u));
                    }
                    k.advance(1 / 60f); world.pose(k, true, true, 1 / 60f, false); n++;
                }
                if (a.length > 8) world.cam.want(k.keeper.x + 0.5f, 1.5f, 6.5f, k.keeper.x, 0.95f, 0.4f, 0.24f); else world.cam.want(k.keeper.x, 2.3f, -4.2f, k.keeper.x, 0.9f, 0.4f, 0.34f); world.showNet = false;
            } else if (what.equals("glad")) {
                // What everyone does after the kick, a frame every 0.35 s. Extra: 10 * way it ends (0 goal, 1 wide, 2 saved) + variation, + 100 to look at the wall and 200 at the keeper.
                int code = Integer.parseInt(a[7]), who = code / 100, end = code / 10 % 10, how = code % 10;
                k.setup(-2 + how, 22, 0); k.wall(4, 0.4f, 9.15f); k.wallJumps = true; k.wallJump = 0.35f; k.keeper.computer = false; if (end != 2) k.hasKeeper = who == 2;
                s = new Strike(); s.aimX = end == 1 ? 4.6f : end == 2 ? 1.4f : -2.6f; s.aimY = 1.5f + how * 0.11f; s.speed = 26 + how * 0.3f; s.dip = Strike.dipFor(26);
                k.strike(s); world.pose(k, false, true, 1 / 60f, true);
                float when = p * 0.35f; int n = 0;
                while ((k.phase == Kick.OVER ? k.t : -1) < when && n++ < 2000) {
                    if (k.phase == Kick.FLIGHT && k.since > 0.4f && k.since < 0.43f) k.steer(end == 2 ? 1.4f : -1.9f, s.aimY);
                    k.advance(1 / 60f); world.pose(k, false, true, 1 / 60f, false);
                }
                float[] at = new float[45]; (who == 0 ? world.kicker : who == 1 ? world.wall[1] : world.keeper).joints(at);
                if (who == 1) world.cam.want(at[0] + 1.5f, 1.9f, at[2] + 6.5f, at[0] + 0.4f, 0.85f, at[2], 0.23f); else world.cam.want(at[0] + 1.5f, 1.7f, at[2] + 6.0f, at[0], 0.85f, at[2], 0.20f);
            } else if (what.equals("icon")) {
                // The moment the whole game is about, for the launcher and the title: a ball in the far top corner with the sun going down behind.
                k.setup(-3, 21, 0); k.wall(0, 0, 9);
                world.pose(k, false, true, 1 / 60f, true); world.hideAll(); world.skyOnly = true;
                world.place.sunset(0.47f, 0.15f);
                k.ball.x = 2.35f + 0.185f * 0.51f; k.ball.y = 0.5f + 0.545f * 0.51f; k.ball.z = 2.3f - 1.05f * 0.51f; world.spin(9, 7, 0, 0.13f);
                world.cam.want(2.35f, 0.5f, 2.3f, 2.86f, 1.83f, 0, 0.62f); world.cam.cut();
                world.showBall = false; gl.clear(0, 0, 0); world.draw(k, 0, w, h); gl.save(a[0] + "/icon.png");
                for (int c = 0; c < 2; c++) { gl.clear(c, c, c); world.still(k, 4, w, h); gl.save(a[0] + "/iconball" + (c == 0 ? "k" : "w") + ".png"); }
                return;
            } else if (what.equals("clip") || what.equals("kickclip")) {
                // One recording after another, eight moments of each. Extra: the first one.
                boolean kc = what.equals("kickclip"); int c = Integer.parseInt(a[7]) + (kc ? p / 24 : p / 8); float fr = kc ? (p % 24 + 0.5f) / 24 : (p % 8 + 0.5f) / 8; world.hideAll(); k.wall(0, 0, 9); k.ball.x = 9;
                float all = world.recorded(world.kicker, c, 0, 0, 12, 1 / 60f, true); world.recorded(world.kicker, c, all * fr, 0, 12, 1 / 60f, true);
                float[] j = new float[45]; world.kicker.joints(j); if (kc) world.cam.want(j[0] - 4.9f, 1.2f, j[2] + 0.8f, j[0], 0.95f, j[2], 0.23f); else world.cam.want(j[0] + 1.6f, 1.45f, j[2] + 4.7f, j[0], 0.95f, j[2], 0.23f);
            } else if (what.equals("home")) {
                // The person on the first screen, an instant every so often. Extra: 100 * mood + frames of 1/60 s between two pictures.
                int mood = Integer.parseInt(a[7]) / 100, gap = Integer.parseInt(a[7]) % 100; world.hideAll(); k.wall(0, 0, 9);
                world.kicker.look = new farpost.game.Save(new Desk()).me(false);
                for (int i = 0; i <= p * gap + 30; i++) { world.portrait(world.kicker, 0, 12, 0.16f, 1 / 60f, mood, k.ball); world.tick(1 / 60f); }
                world.cam.want(0.3f, 1.35f, 16.4f, 0.06f, 0.98f, 12, 0.25f);
            } else if (what.equals("faces")) {
                world.hideAll();
                Look l = world.kicker.look; l.hair = p; l.skin = p % 6; l.hairColor = p % 7; l.pattern = p; l.shirt2 = 0xD9573F;
                for (int i = 0; i < 40; i++) world.portrait(world.kicker, 0, 12, 0, 1 / 20f, 3, null);
                world.cam.want(0.4f, 1.5f, a.length > 7 ? 13.6f : 15.4f, 0, a.length > 7 ? 1.55f : 0.95f, 12, 0.22f);
                world.showBall = false;
            } else {
                world.pose(k, false, true, 1 / 60f, true);
                if (what.equals("back")) world.frameSave(k.bx, k.bz, w / (float) h); else world.frameShot(k.bx, k.bz, w / (float) h, 1);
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
