package nail.desktop;
import nail.gfx.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** Test pictures of the look, set up by hand. */
public final class Lab {
    static final float FW = 10, FH = 19; static float S; static Draw d; static Random r = new Random(4);
    static float[][] poles; // x y strength side
    static java.util.List<float[]> hairs = new java.util.ArrayList<float[]>();
    static void hair(float x, float y, float a, float l, float t, float lift, int side) { hairs.add(new float[]{x, y, a, l, t, lift, side}); }
    static float[] field(float x, float y) { float fx = 0, fy = 0; for (float[] p : poles) { float dx = x - p[0], dy = y - p[1], q = dx * dx + dy * dy + 0.05f; fx += p[2] * dx / (q * (float) Math.sqrt(q)); fy += p[2] * dy / (q * (float) Math.sqrt(q)); } return new float[]{fx, fy}; }
    static void clump(float x, float y, float R, int n, int side) {
        for (int i = 0; i < n; i++) { double a = r.nextFloat() * 6.283; float l = R * (0.18f + 0.82f * (float) Math.pow(r.nextFloat(), 0.62)); l *= 1 + 0.16f * (float) Math.sin(a * 9 + x);
            float px = x + l * (float) Math.cos(a), py = y + l * (float) Math.sin(a); float[] f = field(px, py); float k = l / R;
            hair(px, py, (float) Math.atan2(f[1], f[0]) + (float) r.nextGaussian() * 0.16f, (0.07f + 0.11f * k) * (0.6f + 0.8f * r.nextFloat()), 0.016f + 0.012f * r.nextFloat(), 1 - k, side); }
    }
    static void chain(float x0, float y0, float x1, float y1, int n, int side) {
        float L = (float) Math.hypot(x1 - x0, y1 - y0), ux = (x1 - x0) / L, uy = (y1 - y0) / L;
        for (int i = 0; i < n; i++) { int s = r.nextInt(7) - 3; float t = r.nextFloat(); float bulge = s * 0.085f * 4 * t * (1 - t) + (float) r.nextGaussian() * 0.03f; float slope = s * 0.085f * 4 * (1 - 2 * t) / L;
            hair(x0 + ux * t * L - uy * bulge, y0 + uy * t * L + ux * bulge, (float) (Math.atan2(uy, ux) + Math.atan(slope) + r.nextGaussian() * 0.10), 0.10f + 0.09f * r.nextFloat(), 0.018f + 0.012f * r.nextFloat(), 0.25f * r.nextFloat(), side); }
    }
    static int tone(int side, boolean dark, float v) {
        int[] iron = dark ? new int[]{0x9AA6BC, 0xC6D0E0, 0x6F7C96} : new int[]{0x2B2F3A, 0x444A58, 0x1A1C24}, rust = dark ? new int[]{0xE07A2C, 0xB9501C, 0xF0A050} : new int[]{0xB4501A, 0x8A3410, 0xD8752A};
        return (side == 0 ? iron : rust)[Math.min(2, (int) (v * 3))];
    }
    public static void main(String[] a) throws Exception {
        int w = 1080, h = 2340; S = w / FW; DesktopGl gl = new DesktopGl(w, h); d = new Draw(gl); d.size(w, h); Box box = new Box(null);
        int[] z = new int[2], z2 = new int[2]; byte[] n = box.picture("things_n.png", z), c = box.picture("things_c.png", z2); d.things(n, c, z[0], z[1]);
        Plate[] ps = {Plate.TRAY, Plate.STOVE, Plate.SINK, Plate.SIGN, Plate.PAN};
        BufferedImage all = new BufferedImage(ps.length * 432, 936, 1);
        for (int k = 0; k < ps.length; k++) {
            if (a.length > 1 && Integer.parseInt(a[1]) != k) continue;
            r = new Random(4); hairs.clear(); BufferedImage im = scene(ps[k], gl, w, h, k); if (a.length > 1) ImageIO.write(im, "png", new File(a[0]));
            java.awt.Graphics2D g = all.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.drawImage(im, k * 432, 0, 432, 936, null);
        }
        if (a.length < 2) ImageIO.write(all, "png", new File(a[0]));
    }
    static BufferedImage scene(Plate p, DesktopGl gl, int w, int h, int k) {
        float FH = h / S; int[] t = gl.target(w, h); d.plate(t, w, h, p, FW, FH);
        int mw = 80, mh = Math.round(80 * FH / FW); int[] m = new int[mw * mh];
        for (int y = 0; y < mh; y++) for (int x = 0; x < mw; x++) { float px = (x + .5f) * FW / mw, py = (y + .5f) * FW / mw;
            float rs = Math.max(0, 1.25f - (float) Math.hypot(px - 7.2, (py - 5.4) * 1.1) / 2.5f); rs = Math.max(rs, 1.1f - (float) Math.hypot(px - 2.1, py - 13.6) / 1.5f);
            float wt = Math.max(0, 1 - (float) Math.hypot((px - 8.6) * 0.8, py - 16.2) / 2.6f), w2 = Math.max(0, 1 - (float) Math.hypot(px - 1.6, py - 7.4) / 1.1f); wt = Math.max(wt, w2);
            m[y * mw + x] = Draw.four(rs, wt, 0, 0); }
        byte[] zero = new byte[mw * mh * 4]; int mask = gl.texture(mw, mh, zero, false); gl.renew(mask, mw, 0, mh, m);
        d.ground(t[1], mask, mw, mh, 0, 0, S, FW, FH, 3, 1);
        poles = new float[][]{{3.1f, 14.2f, 1, 0}, {5.6f, 11.2f, 1, 0}, {8.2f, 12.6f, 1, 0}, {7.1f, 5.6f, 1, 1}, {3.2f, 4.6f, 1, 1}, {5.5f, 16.8f, 1, 0}};
        clump(3.1f, 14.2f, 1.15f, 420, 0); clump(5.6f, 11.2f, 1.35f, 560, 0); clump(8.2f, 12.6f, 0.95f, 260, 0); chain(3.1f, 14.2f, 5.6f, 11.2f, 330, 0); chain(5.6f, 11.2f, 8.2f, 12.6f, 260, 0); chain(3.1f, 14.2f, 5.5f, 16.8f, 260, 0);
        clump(7.1f, 5.6f, 1.5f, 700, 1); clump(3.2f, 4.6f, 0.9f, 260, 1); chain(3.2f, 4.6f, 7.1f, 5.6f, 330, 1); clump(5.5f, 16.8f, 0.7f, 120, 0);
        for (int i = 0; i < 160; i++) { float x = 4 + 4 * r.nextFloat(), y = 7.6f + 2.2f * r.nextFloat(); hair(x, y, 1.6f + (float) r.nextGaussian() * 0.5f, 0.08f + 0.06f * r.nextFloat(), 0.02f, 0.2f, 1); }
        for (int i = 0; i < 260; i++) hair(r.nextFloat() * 10, r.nextFloat() * FH, r.nextFloat() * 6.3f, 0.03f + 0.05f * r.nextFloat(), 0.012f, 0, 0);
        d.shadows(); int sh = Draw.rgba(0x120E18, p.dark ? 0.55f : 0.34f);
        for (float[] q : hairs) { float o = 0.03f + 0.10f * q[5]; float l = q[3] * (1 - 0.35f * q[5]) + 0.05f * q[5]; d.splinter((q[0] + o * 0.8f) * S, (q[1] + o) * S, (float) Math.cos(q[2]), (float) Math.sin(q[2]), l * S, q[4] * 1.5f * S, sh, 0); }
        d.things(); thing(10, 5.5f, 16.8f, 0.95f, 0.2f, 0, 1);
        d.splinters(); for (float[] q : hairs) { int c = Draw.rgba(tone((int) q[6], p.dark, r.nextFloat()), 1); d.splinter(q[0] * S, q[1] * S, (float) Math.cos(q[2]), (float) Math.sin(q[2]), q[3] * (1 - 0.45f * q[5]) * S, q[4] * S, c, Draw.four(q[5], r.nextFloat() * 0.3f, q[6] * 0.8f, r.nextFloat())); }
        d.things(); thing(0, 3.1f, 14.2f, 0.98f, 0.35f, 0, 1); thing(1, 5.6f, 11.2f, 1.05f, -0.25f, 0, 1); thing(3, 8.2f, 12.6f, 1.05f, 0.5f, 0, 1); thing(2, 7.1f, 5.6f, 1.1f, 0.3f, 0.86f, 1); thing(5, 3.2f, 4.6f, 0.9f, -0.4f, 0.55f, 1);
        d.things(); thing(8, 1.7f, 10.6f, 0.36f, 0, 0, 1); d.flush();
        gl.delete(t); return gl.image();
    }
    static void thing(int id, float x, float y, float R, float a, float rust, float l) { d.thingShadow(id, (x + 0.10f) * S, (y + 0.13f) * S, R * S, a, 1, 1, 3.2f, 0.9f); d.thing(id, x * S, y * S, R * S, a, 1, 1, rust, l, 0, 1); }
}
