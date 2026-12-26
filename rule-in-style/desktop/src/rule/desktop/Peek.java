package rule.desktop;

import java.io.File;
import javax.imageio.ImageIO;
import rule.game.Rug;
import rule.gfx.Loom;
import rule.gfx.Motifs;
import rule.sim.Land;
import rule.sim.Mind;
import rule.sim.World;

/** One look at a carpet: Peek out.png SEED COUNTRY WIDTH HEIGHT PLAYERS TURN PIXELS_A_KNOT OPEN(0 or 1) [centre x y in tiles]. */
public final class Peek {
    public static void main(String[] a) throws Exception {
        int seed = i(a[1]), land = i(a[2]), n = i(a[5]);
        World w = Land.make(i(a[3]), i(a[4]), n, land, seed, 28, 99);
        w.start();
        Mind[] m = new Mind[n];
        for (int k = 0; k < n; k++) { m[k] = new Mind(k, Mind.even(), 1, seed); w.p[k].people = (k * 2 + seed) % 6; }
        while (w.turn < i(a[6]) && w.winner < 0) { while (m[w.now].step(w)) { } w.end(); }
        int W = 1080, H = 2340;
        DesktopGl gl = new DesktopGl(W, H);
        Loom loom = new Loom(gl);
        loom.size(W, H);
        Box box = new Box(null);
        int[] s = new int[2];
        byte[] pic = box.picture("motifs.png", s);
        Motifs mo = new Motifs(pic, s[0], s[1], new String(box.asset("motifs.txt")));
        Rug r = new Rug(w, 0, land, mo);
        r.open = a[8].equals("1");
        if (r.open) { r.all(); java.util.Arrays.fill(r.shown, 1); }
        r.tie();
        r.lay();
        for (World.Unit u : w.units) if (r.seen(u.at)) r.soldier(u, r.left(u.at), r.top(u.at), u.id & 1, u.owner > 0, u.id % 5 == 4, w.land[u.at] == World.WATER, 1, u.hearts);
        int t = gl.texture(r.view.w, r.view.h, null, false);
        gl.renew(t, r.view.w, 0, r.view.h, r.view.a);
        gl.into(-1, 0, 0);
        gl.clear(0, 0, 0, 1);
        loom.floor(1);
        float k = Float.parseFloat(a[7]);
        float cx = r.view.w / 2f, cy = r.view.h / 2f;
        if (a.length > 9) { cx = Rug.SIDE + 36 * Float.parseFloat(a[9]); cy = Rug.END + 36 * Float.parseFloat(a[10]); }
        loom.cloth(t, r.view.w, r.view.h, W / 2f - cx * k, H / 2f - cy * k, k, 1, 1, 0, true);
        ImageIO.write(gl.image(), "png", new File(a[0]));
    }
    static int i(String s) { return Integer.parseInt(s); }
}
