package rule.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import rule.gfx.Cloth;
import rule.gfx.Loom;
import rule.gfx.Look;
import rule.gfx.Motifs;

/** Knots the app's icon with the game's own loom: Icon out.png */
public final class Icon {
    public static void main(String[] a) throws Exception {
        int px = 1200, n = 60;
        DesktopGl gl = new DesktopGl(px, px);
        Box box = new Box(null);
        int[] s = new int[2];
        byte[] b = box.picture("motifs.png", s);
        Motifs m = new Motifs(b, s[0], s[1], new String(box.asset("motifs.txt")));
        Loom loom = new Loom(gl);
        loom.size(px, px);
        Cloth c = new Cloth(n, n);
        int blue = Cloth.wool(0x1F3A66), light = Cloth.wool(0x2C5488), gold = Cloth.wool(0xF2B83C), deep = Cloth.wool(0xB97A1C), dark = Cloth.wool(Look.WALNUT), red = Cloth.wool(0xC23A2E), ivory = Cloth.wool(0xF6E8C8);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int e = Math.min(Math.min(x, n - 1 - x), Math.min(y, n - 1 - y)), row = y / 6, q = Math.abs((x + (row & 1) * 4) % 8 - 4) + Math.abs(y % 6 - 3);
            int along = Math.min(x, n - 1 - x) < Math.min(y, n - 1 - y) ? y : x;
            c.px(x, y, e < 11 ? red : e == 11 || e == 13 ? dark : e == 12 ? (along % 4 < 2 ? gold : ivory) : q == 1 ? light : blue);
        }
        // The head twice as thick would lose its drawing, so it is tied knot by knot.
        int[] r = m.size("fox0");
        int hx = n / 2 - r[2] / 2, hy = 25;
        for (int d = 0; d < 9; d++) { int[] o = {-1, 0, 1, -1, 0, 1, -1, 0, 1}, v = {-1, -1, -1, 0, 0, 0, 1, 1, 1}; m.wash = 0xF6E8C8; m.washed = 1; m.draw(c, "fox0", hx + o[d], hy + v[d], null); }
        m.plain();
        m.draw(c, "fox0", hx, hy, null);
        // A crown with three points.
        int cx = n / 2, top = 17;
        for (int pass = 0; pass < 2; pass++) for (int y = 0; y < 11; y++) for (int x = -10; x <= 9; x++) {
            int ax = Math.abs(2 * x + 1) / 2, h = Math.min(ax < 4 ? ax * 2 : 99, Math.min(Math.abs(ax - 8) * 2 + 1, 6));
            boolean in = ax <= 8 && y >= h && y < 10;
            if (!in) continue;
            if (pass == 0) c.rect(cx + x - 1, top + y - 1, 3, 3, dark); else c.px(cx + x, top + y, y == 9 ? deep : y == 7 && ax % 4 == 0 ? red : gold);
        }
        int t = gl.texture(n, n, null, false);
        gl.into(-1, 0, 0);
        gl.clear(0, 0, 0, 1);
        gl.renew(t, n, 0, n, c.a);
        loom.cloth(t, n, n, 0, 0, px / (float) n, 1.18f, 1, 0, false);
        ImageIO.write(gl.image(), "png", new File(a[0]));
    }
}
