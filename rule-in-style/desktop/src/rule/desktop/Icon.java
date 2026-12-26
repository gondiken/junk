package rule.desktop;

import java.io.File;
import javax.imageio.ImageIO;
import rule.gfx.Bend;
import rule.gfx.Cords;
import rule.gfx.Loom;
import rule.gfx.Look;

/** Lays the app's icon in cord with the game's own loom: Icon out.png. art/icon.py cuts it into sizes. */
public final class Icon {
    private static final int N = 1200;

    /** A square with round corners, laid with one cord. */
    private static void square(Loom l, float r, float w, int a, int b, float shadow) {
        int m = 0;
        float round = Math.min(r * 0.42f, 130);
        float[] x = new float[49], y = new float[49];
        for (int c = 0; c < 4; c++) for (int i = 0; i < 12; i++) {
            double q = (c + i / 11.0) * Math.PI / 2;
            x[m] = N / 2f + (c == 0 || c == 3 ? 1 : -1) * (r - round) + round * (float) Math.cos(q);
            y[m++] = N / 2f + (c < 2 ? 1 : -1) * (r - round) + round * (float) Math.sin(q);
        }
        x[m] = x[0]; y[m++] = y[0];
        l.cord(x, y, m, w, a, b, 1, shadow);
    }

    public static void main(String[] a) throws Exception {
        DesktopGl gl = new DesktopGl(N, N);
        Loom l = new Loom(gl, new Cords(new Box(null).asset("cords.bin")));
        l.size(N, N);
        gl.into(-1, 0, 0);
        gl.clear(0.08f, 0.15f, 0.2f, 1);
        l.view(1, 0, 0);
        for (int i = 0; i < 25; i++) l.line(i * 50, -40, i * 50, N + 40, 44, i % 2 == 0 ? 0x2C6478 : 0x1D4656, i % 2 == 0 ? 0x3B7A90 : 0x275A6C, 1, 0.3f);
        for (int i = 10; i > 0; i--) square(l, i * 40, 44, i % 2 == 0 ? 0x4FA9A0 : 0x5FBBAF, i % 2 == 0 ? 0x4FA9A0 : 0x5FBBAF, 0);
        square(l, 432, 62, 0xFFF3D6, 0xF0A800, 0.5f);
        Bend b = new Bend();
        b.shadow = 0.5f;
        float k = Float.parseFloat(a.length > 1 ? a[1] : "5.5");
        Cords.Drawing q = l.cords.get("head_fox");
        b.at(N / 2f + 50 * k - (q.left + q.right) / 2 * k, N / 2f + 112 + 100 * k - (q.top + q.bottom) / 2 * k, k);
        l.live(q, Look.TEAM[0], b);
        // A crown between the ears.
        float[] x = {-118, -132, -62, 0, 62, 132, 118, -118}, y = {60, -62, 0, -92, 0, -62, 60, 60};
        for (int i = 0; i < x.length; i++) { x[i] += N / 2f + (a.length > 2 ? Float.parseFloat(a[2]) : 0); y[i] += a.length > 3 ? Float.parseFloat(a[3]) : 372; }
        l.cord(x, y, x.length, 34, 0xF0A800, 0xFFE58A, 1, 0.6f);
        for (int i = 1; i < 6; i += 2) l.bead(x[i], y[i], 26, i == 3 ? 0xD9402C : 0x2F8CC8, 1, 0.5f);
        l.flush();
        ImageIO.write(gl.image(), "png", new File(a[0]));
    }
}
