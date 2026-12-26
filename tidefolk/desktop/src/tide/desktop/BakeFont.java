package tide.desktop;

import java.awt.*;
import java.awt.font.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.zip.DeflaterOutputStream;

/**
 * Turns three typefaces into one distance-field atlas: one for reading, one for headings, and one written with a brush,
 * which comes as a folder of parts. Usage: BakeFont text.ttf heading.ttf brushfolder out.bin
 */
public final class BakeFont {
    static final int SIZE = 40, SPREAD = 5, UP = 6, TW = 1024;

    public static void main(String[] a) throws Exception {
        String chars = "\u2013\u2019\u2026\u201c\u201d\u00b7\u00d7\u00e9\u00f1\u00fc\u00f6\u00e7\u00ef\u00e0\u00e8\u00f8\u00e5";
        for (char c = 32; c < 127; c++) chars += c;
        byte[] px = new byte[TW * 2048];
        int cx = 1, cy = 1, rowH = 0;
        ByteArrayOutputStream head = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(head);
        for (int w = 0; w < 3; w++) {
            File[] files = w < 2 ? new File[]{new File(a[w])} : new File(a[w]).listFiles();
            java.util.Arrays.sort(files);
            Font[] fonts = new Font[files.length];
            for (int i = 0; i < files.length; i++) fonts[i] = Font.createFont(Font.TRUETYPE_FONT, files[i]).deriveFont((float) SIZE * UP);
            if (w == 2) {
                chars = tide.gfx.Ui.KANJI;
                for (char c = 32; c < 127; c++) chars += c;
            }
            FontRenderContext frc = new FontRenderContext(null, true, true);
            d.writeInt(chars.length());
            for (char c : chars.toCharArray()) {
                Font f = null;
                for (Font q : fonts) if (f == null && q.canDisplay(c)) f = q;
                if (f == null) throw new RuntimeException("font has no " + c);
                GlyphVector gv = f.createGlyphVector(frc, String.valueOf(c));
                Rectangle2D r = gv.getVisualBounds();
                float adv = gv.getGlyphMetrics(0).getAdvanceX() / UP;
                d.writeInt(tide.gfx.Ui.slot(c));
                if (r.getWidth() < 1) {
                    for (float q : new float[]{0, 0, 0, 0, 0, 0, adv}) d.writeFloat(q);
                    continue;
                }
                int ox = (int) Math.floor(r.getX() / UP) - SPREAD, oy = (int) Math.floor(r.getY() / UP) - SPREAD;
                int gw = (int) Math.ceil(r.getMaxX() / UP) + SPREAD - ox, gh = (int) Math.ceil(r.getMaxY() / UP) + SPREAD - oy;
                BufferedImage im = new BufferedImage(gw * UP, gh * UP, BufferedImage.TYPE_BYTE_GRAY);
                Graphics2D g = im.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(-ox * UP, -oy * UP);
                g.fill(gv.getOutline());
                int W = gw * UP, H = gh * UP;
                byte[] in = ((java.awt.image.DataBufferByte) im.getRaster().getDataBuffer()).getData();
                if (cx + gw + 1 > TW) { cx = 1; cy += rowH + 1; rowH = 0; }
                rowH = Math.max(rowH, gh);
                int R = SPREAD * UP;
                for (int y = 0; y < gh; y++) for (int x = 0; x < gw; x++) {
                    int sx = x * UP + UP / 2, sy = y * UP + UP / 2;
                    boolean me = (in[sy * W + sx] & 255) > 127;
                    int best = R * R;
                    for (int j = Math.max(0, sy - R); j < Math.min(H, sy + R); j++) {
                        int dy = (j - sy) * (j - sy);
                        if (dy >= best) continue;
                        for (int i = Math.max(0, sx - R); i < Math.min(W, sx + R); i++)
                            if (((in[j * W + i] & 255) > 127) != me) best = Math.min(best, dy + (i - sx) * (i - sx));
                    }
                    double v = Math.sqrt(best) / R * (me ? 1 : -1);
                    px[(cy + y) * TW + cx + x] = (byte) Math.round((v * 0.5 + 0.5) * 255);
                }
                for (float q : new float[]{cx, cy, gw, gh, ox, oy, adv}) d.writeFloat(q);
                cx += gw + 1;
            }
        }
        int th = 1;
        while (th < cy + rowH + 1) th *= 2;
        try (DataOutputStream o = new DataOutputStream(new DeflaterOutputStream(new FileOutputStream(a[3])))) {
            o.writeInt(SIZE);
            o.writeFloat(SPREAD);
            o.writeInt(TW);
            o.writeInt(th);
            head.writeTo(o);
            o.write(px, 0, TW * th);
        }
        System.out.println("atlas " + TW + "x" + th);
    }
}
