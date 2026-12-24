package gh.desktop;

import gh.gfx.*;
import gh.sim.*;

/** One still of the hall. Look out.png hall w h view */
public final class Look {
    public static void main(String[] a) throws Exception {
        int hall = Integer.parseInt(a[1]), w = Integer.parseInt(a[2]), h = Integer.parseInt(a[3]);
        DesktopGl gl = new DesktopGl(w, h);
        World d = new World(new Desk());
        d.created(gl);
        String v = a[4];
        if (v.equals("aim")) d.cam.frame(0, -0.74f, 14.7f, 0.66f, 0.78f, w, h);
        else if (v.equals("near")) d.cam.frame(5, -0.8f, 14.7f, 0.66f, 0.85f, w, h);
        else if (v.equals("house")) d.cam.frame(9.6f, -0.8f, 14.8f, 0.62f, 1.0f, w, h);
        else if (v.equals("home")) { d.cam.set(0.35f, 1.25f, 5.2f, 0.02f, -0.02f); d.cam.wide = 0.36f; }
        else { d.cam.set(-0.6f, 1.0f, 11.2f, 0.42f, 0.25f); d.cam.wide = 0.3f; }
        World.Cut me = new World.Cut(1, 0xE0203C, 0xFFB0A0, 0xE8283C), it = new World.Cut(2, 0xF5A81C, 0xFFF0B0, 0xF7B030);
        float[][] st = {{0.1f, 13.1f, 0, .4f}, {-0.6f, 12.2f, 1, 1.4f}, {0.75f, 13.9f, 1, 2.5f}, {0.3f, 10.4f, 0, -.7f}, {-1.05f, 13.6f, 0, 3}, {0, 0, 0, 1.2f}};
        d.leadR = 0.9f; d.leadA = 0.55f; d.leadC = me.main;
        d.begin(hall, w, h);
        for (float[] s : st) d.shade(s[0], s[1], s[2] == 0 ? me : it, 1, 0);
        float[] path = new float[60];
        for (int i = 0; i < 30; i++) { path[i * 2 + 1] = i * 0.33f; path[i * 2] = -0.5f * (float) Math.sin(i * 0.105); }
        d.onLight();
        d.ribbon(0, path, 30, 0.07f, 0.09f, 0xFF8070, 0.75f, 0.9f, 1.1f, 0.3f);
        d.floor();
        d.stones(true);
        for (float[] s : st) d.stone(s[0], 0, s[1], s[3], 1, s[2] == 0 ? me : it, 0.22f, 1, true);
        d.stones(false);
        for (float[] s : st) d.stone(s[0], 0, s[1], s[3], 1, s[2] == 0 ? me : it, 1, 1, false);
        d.lights();
        javax.imageio.ImageIO.write(gl.image(), "png", new java.io.File(a[0]));
    }
}
