package cut.desktop;

import cut.gfx.*;
import cut.sim.Kite;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Paints the icon with the game's own paper: Icon android/res [big.png] */
public final class Icon {
    static BufferedImage fit(BufferedImage s, int w, int h) {
        while (s.getWidth() / 2 >= w) { BufferedImage o = new BufferedImage(s.getWidth() / 2, s.getHeight() / 2, BufferedImage.TYPE_INT_ARGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.drawImage(s, 0, 0, o.getWidth(), o.getHeight(), null); s = o; }
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.drawImage(s, 0, 0, w, h, null); return o;
    }

    public static void main(String[] v) throws Exception {
        int S = 1728;
        DesktopGl gl = new DesktopGl(S, S);
        Box box = new Box(null); int[] z = new int[2]; byte[] b = box.picture("cuts.png", z);
        Art art = new Art(gl); art.cuts(gl.texture(z[0], z[1], b, true), z[0], z[1], new String(box.asset("cuts.txt")));
        b = box.picture("papers.jpg", z); int papers = gl.texture(z[0], z[1], b, true);
        Sky sky = new Sky(gl, 10, 10, 40);
        b = box.picture("sky1.jpg", z); sky.tile = gl.texture(z[0], z[1], b, true); gl.repeat(sky.tile);
        // The whole picture is 6 units across; phones show the middle 4.
        for (int i = 1; i <= 30; i++) sky.drop(5.95f, 3.95f, (i - 1) * 0.034f, i * 0.034f, 1);
        for (int i = 0; i < 40; i++) sky.drag(3.0f + i * 0.09f, 3.6f + i * 0.062f, 0.09f, 0.062f, 0.42f);
        float k = 2 / 6f;
        gl.into(-1, 0, 0);
        gl.clear(1, 1, 1, 1);
        sky.draw(k, k, -5 * k, -5 * k);
        art.view(k, k, -5 * k, -5 * k);
        Look l = new Look(); l.paper = new Art.Paper(papers, 0, 4); l.accent = 0xf3c46a; l.size = 0.78f; l.line = 0xd8452f; l.lookX = 1; l.lookY = -0.7f; l.blink = 1;
        Kite q = new Kite(); q.hx = 1.2f; q.hy = 0.6f; q.x = 4.95f; q.y = 5.3f; q.a = 1.05f; q.taut = 1; q.lay(); l.reset(4, 4);
        Art.Paper plain = new Art.Paper(papers, 12, 4);
        l.shadow(art, q, 0.13f, -0.19f, 0.4f);
        Art.Cut t = art.get("glass");
        for (int i = 0; i < 14; i++) { float x = 5.0f - i * 0.36f, y = 5.0f - i * 0.36f; art.strand(t, plain, x, y, -0.06f, 0.06f, x - 0.36f, y - 0.36f, -0.06f, 0.06f, i * 0.5f % 1, i * 0.5f % 1 + 0.5f, 0xd8452f, 1); }
        l.body(art, q.x, q.y, q.a, plain, false);
        art.flush();
        BufferedImage all = gl.image();
        String[] dens = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"}; float[] m = {1, 1.5f, 2, 3, 4};
        for (int i = 0; i < 5; i++) {
            File d = new File(v[0], "mipmap-" + dens[i]); d.mkdirs();
            int big = Math.round(108 * m[i]), n = Math.round(48 * m[i]);
            BufferedImage a = fit(all, big, big), rgb = new BufferedImage(big, big, BufferedImage.TYPE_INT_RGB); rgb.createGraphics().drawImage(a, 0, 0, null);
            ImageIO.write(rgb, "png", new File(d, "icon_back.png"));
            BufferedImage mid = all.getSubimage(S / 6, S / 6, S * 2 / 3, S * 2 / 3), o = new BufferedImage(1152, 1152, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setPaint(new TexturePaint(mid, new Rectangle(0, 0, 1152, 1152))); g.fill(new RoundRectangle2D.Float(12, 12, 1128, 1128, 300, 300));
            ImageIO.write(fit(o, n, n), "png", new File(d, "icon.png"));
            if (v.length > 1) ImageIO.write(o, "png", new File(v[1]));
        }
    }
}
