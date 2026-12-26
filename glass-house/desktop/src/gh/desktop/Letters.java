package gh.desktop;

import java.awt.*;
import java.awt.font.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.zip.DeflaterOutputStream;

/** Bakes the lettering into distance fields. Usage: Letters plain.ttf bold.ttf numbers.ttf print.ttf out.bin */
final class Letters {
    static final int SIZE = 46, UP = 5, SPREAD = 6;

    static final class Cell { int w, slot, cw, ch, x, y; float ox, oy, adv; byte[] px; }

    /** Squared distance to the nearest set pixel, by the lower envelope of parabolas, one direction at a time. */
    static void pass(float[] f, int n, int at, int step) {
        float[] g = new float[n], z = new float[n + 1];
        int[] v = new int[n];
        for (int i = 0; i < n; i++) g[i] = f[at + i * step];
        int k = 0;
        z[0] = -1e18f; z[1] = 1e18f;
        for (int q = 1; q < n; q++) {
            float s;
            while (true) { s = ((g[q] + q * (float) q) - (g[v[k]] + v[k] * (float) v[k])) / (2f * (q - v[k])); if (s <= z[k] && k > 0) k--; else break; }
            k++;
            v[k] = q; z[k] = s; z[k + 1] = 1e18f;
        }
        k = 0;
        for (int q = 0; q < n; q++) { while (z[k + 1] < q) k++; f[at + q * step] = (q - v[k]) * (float) (q - v[k]) + g[v[k]]; }
    }

    static float[] distance(boolean[] in, int w, int h, boolean to) {
        float[] f = new float[w * h];
        for (int i = 0; i < f.length; i++) f[i] = in[i] == to ? 0 : 1e9f;
        for (int x = 0; x < w; x++) pass(f, h, x, w);
        for (int y = 0; y < h; y++) pass(f, w, y * w, 1);
        return f;
    }

    public static void main(String[] a) throws Exception {
        List<int[]> want = new ArrayList<int[]>();
        for (int c = 32; c < 127; c++) want.add(new int[]{c, c});
        for (int c = 161; c < 256; c++) want.add(new int[]{c, c});
        want.add(new int[]{1, 0x2013}); want.add(new int[]{2, 0x2019}); want.add(new int[]{3, 0x2026});
        FontRenderContext frc = new FontRenderContext(null, true, true);
        List<Cell> cells = new ArrayList<Cell>();
        int[] count = new int[4];
        for (int w = 0; w < 4; w++) {
            Font f = Font.createFont(Font.TRUETYPE_FONT, new File(a[w])).deriveFont((float) SIZE * UP);
            for (int[] c : want) {
                if (w == 3 && c[0] > 160) continue;
                if (!f.canDisplay(c[1]) && c[1] != 0xB7) continue;
                GlyphVector g = f.createGlyphVector(frc, new String(Character.toChars(c[1])));
                Cell o = new Cell();
                o.w = w; o.slot = c[0]; o.adv = g.getGlyphMetrics(0).getAdvanceX() / UP;
                Shape s = g.getOutline();
                Rectangle b = s.getBounds();
                if (b.width > 0) {
                    int p = (SPREAD + 1) * UP;
                    o.cw = (b.width + 2 * p) / UP + 1; o.ch = (b.height + 2 * p) / UP + 1;
                    BufferedImage im = new BufferedImage(o.cw * UP, o.ch * UP, BufferedImage.TYPE_BYTE_GRAY);
                    Graphics2D q = im.createGraphics();
                    q.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    q.translate(p - b.x, p - b.y);
                    q.fill(s);
                    q.dispose();
                    int iw = o.cw * UP, ih = o.ch * UP;
                    boolean[] in = new boolean[iw * ih];
                    for (int i = 0; i < in.length; i++) in[i] = im.getRaster().getDataBuffer().getElem(i) > 127;
                    float[] out = distance(in, iw, ih, true), ins = distance(in, iw, ih, false);
                    o.px = new byte[o.cw * o.ch];
                    for (int y = 0; y < o.ch; y++) for (int x = 0; x < o.cw; x++) {
                        float t = 0;
                        for (int j = 0; j < UP; j++) for (int i = 0; i < UP; i++) { int k = (y * UP + j) * iw + x * UP + i; t += Math.sqrt(ins[k]) - Math.sqrt(out[k]); }
                        o.px[y * o.cw + x] = (byte) Math.max(0, Math.min(255, Math.round(127.5 + t / (UP * UP * UP) / SPREAD * 127.5)));
                    }
                    o.ox = (b.x - p) / (float) UP; o.oy = (b.y - p) / (float) UP;
                }
                cells.add(o);
                count[w]++;
            }
        }
        List<Cell> order = new ArrayList<Cell>(cells);
        Collections.sort(order, new Comparator<Cell>() { public int compare(Cell p, Cell q) { return q.ch - p.ch; } });
        int tw = 1024, x = 0, y = 0, row = 0;
        for (Cell o : order) { if (x + o.cw > tw) { x = 0; y += row; row = 0; } o.x = x; o.y = y; x += o.cw; row = Math.max(row, o.ch); }
        int th = Integer.highestOneBit(y + row - 1) * 2;
        byte[] sheet = new byte[tw * th];
        for (Cell o : cells) for (int j = 0; j < o.ch; j++) System.arraycopy(o.px, j * o.cw, sheet, (o.y + j) * tw + o.x, o.cw);
        DataOutputStream d = new DataOutputStream(new DeflaterOutputStream(new FileOutputStream(a[4])));
        d.writeInt(SIZE); d.writeFloat(SPREAD); d.writeInt(tw); d.writeInt(th);
        for (int w = 0; w < 4; w++) {
            d.writeInt(count[w]);
            for (Cell o : cells) if (o.w == w) { d.writeInt(o.slot); for (float q : new float[]{o.x, o.y, o.cw, o.ch, o.ox, o.oy, o.adv}) d.writeFloat(q); }
        }
        d.write(sheet);
        d.close();
        System.out.println(cells.size() + " letters on " + tw + " x " + th);
    }
}
