package heist.desktop;

import heist.gfx.*;

/** Every recorded movement on one sheet, for looking at bodies: out.png, seconds between pictures, clips. */
public final class Zoo {
    public static void main(String[] a) {
        int W = 1800, H = 1500; DesktopGl gl = new DesktopGl(W, H); People pp = new People(Desk.FILES); Xray x = new Xray(gl); x.size(W, H, 1); int cols = 8, rows = a.length - 2; x.zoom = H / (rows * 2.2f); x.cx = 0; x.cy = rows * 1.1f; x.begin();
        for (int r = 0; r < rows; r++) for (int i = 0; i < cols; i++) { People.Shape sh = pp.shapes[(r + i / 4) % 2]; Rig g = new Rig(sh); People.Clip c = pp.clip(a[r + 2]); Pose p = new Pose().read(c, c.way > 0 ? i / 8f : i * Float.parseFloat(a[1]), c.way > 0); g.yaw = i % 4 == 3 ? 0 : 1.57f; g.solve(p); x.person(sh, g.bones, (i - 3.5f) * W / x.zoom / cols, (rows - 1 - r) * 2.2f + .2f, 0, 1, 0, 0, 1, 1, 1, 1); }
        x.end(); gl.save(a[0]);
    }
}
