package shine.desktop;

import shine.game.*;
import shine.sim.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Plays the game page by page as a person would, from a fresh start or from a room on, and lays pictures side by side:
 *  Way out save|- give|keep seconds step [player]. Ten pictures a sheet: out0.png, out1.png... */
public final class Way {
    public static void main(String[] a) throws Exception {
        int w = 540, h = 1170; DesktopGl gl = new DesktopGl(w, h); Desk d = new Desk();
        d.saved = a[1].equals("-") ? null : a[1].startsWith("m") ? Peek.full(Integer.parseInt(a[1].substring(1)), 5) : Peek.save(Integer.parseInt(a[1]), a[2].equals("give") ? 5 : 0);
        App app = new App(d); app.created(gl); app.resized(w, h); if (a[1].startsWith("m")) Peek.open(app, a[1].substring(1));
        float end = Float.parseFloat(a[3]), step = Float.parseFloat(a[4]), next = Float.parseFloat(System.getProperty("from", "" + step / 2)), t = 0, still = 0; int kind = a.length > 5 ? Integer.parseInt(a[5]) : 2;
        gl.skip = true; World world = null; Bot bot = null; int page = -1, card = -1, k = 0; BufferedImage sheet = null; Graphics2D g = null;
        java.util.Map<Body, float[]> seen = new java.util.HashMap<Body, float[]>();
        while (t < end) {
            World now = Peek.page(app) == 2 ? Peek.world(app) : null;
            if (now != world) { world = now; bot = world == null ? null : new Bot(world, kind, 5, .35f, .08f); }
            if (Peek.page(app) != page || Peek.card(app) != card) { page = Peek.page(app); card = Peek.card(app); still = 0; System.out.printf("%5.1f s  page %s%s%n", t, new String[]{"home", "road", "play", "people", "friends", "lessons", "story"}[page], page == 2 ? " " + world.r.name + new String[]{"", ", paused", ", fell", ", room done", ", the choice", ", after", ", a lesson is offered"}[card] : ""); }
            still += 1 / 30f; if ((page != 2 || card != 0) && still > (page == 6 ? 20 : 4)) { if (Peek.onward(app, a[2].equals("give"))) still = 0; } else if (page == 2 && card == 0 && !Peek.demo(app)) bot.step(1 / 30f);
            if (world != null && card == 0) for (Body b : world.all) if (b.free && !b.gone && b.kind != Body.GREAT) { float[] l = seen.get(b); if (l == null || Math.hypot(l[0] - b.x, l[1] - b.y) > .4) seen.put(b, new float[]{b.x, b.y, t, 0}); else if (t - l[2] > 4 && l[3] == 0) { l[3] = 1; if (!world.atGate(b)) System.out.printf("%5.1f s  %s: somebody freed stands about at %.2f, %.2f%n", t, world.r.name, b.x, b.y); } }
            boolean shot = t + 1 / 30f >= next; gl.skip = !shot; app.frame(1 / 30f, t); t += 1 / 30f;
            if (shot) {
                next += step; if (k % 10 == 0) { sheet = new BufferedImage(2000, 455, 1); g = sheet.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); }
                g.drawImage(gl.image(), k % 10 * 200, 0, 198, 429, null); g.setColor(Color.WHITE); g.drawString(String.format("%.0f s", t), k % 10 * 200 + 6, 445); k++;
                if (k % 10 == 0 || t + step >= end) javax.imageio.ImageIO.write(sheet, "png", new File(a[0] + (k - 1) / 10 + ".png"));
            }
        }
        System.exit(0);
    }
}
