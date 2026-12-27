package ashore.desktop;

import ashore.game.*;
import ashore.gfx.*;
import java.io.*;


/** The whole game driven by typed fingers: Desk folder [width height]. Reads lines: tap x y | hold x y secs | drag x0 y0 x1 y1 secs | wait secs | down id x y | move id x y | up id x y | shot | film every secs | back | quit. Places run from 0 to 100 across and down. Saves pictures in the folder. */
public final class Desk {
    static final class Phone implements Platform { final File f; final Files a = Zoo.files(); Phone(File f) { this.f = f; } public byte[] file(String n) { return a.file(n); } public String load() { try { return f.exists() ? new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8") : null; } catch (IOException e) { return null; } } public void save(String t) { try { java.nio.file.Files.write(f.toPath(), t.getBytes("UTF-8")); } catch (IOException e) { } } public void tick(float s) { } public void exit() { System.out.println("the app was left"); } }
    final App app; final DesktopGl g; final int w, h; final File dir; int shots; static final float DT = 1 / 30f; double now;
    Desk(File dir, int w, int h) { this.dir = dir; dir.mkdirs(); this.w = w; this.h = h; g = new DesktopGl(w, h); app = new App(new Phone(new File(dir, "save.txt"))); app.resized(w, h); app.created(g); app.resized(w, h); }
    void run(float secs) { int n = Math.max(1, Math.round(secs / DT)); for (int i = 0; i < n; i++) { app.dry(i < n - 1); now += DT; app.frame(DT, now); } }
    void finger(int kind, int id, float x, float y) { app.touch(kind, id, x * w / 100, y * h / 100, now); }
    void shot() throws IOException { app.dry(false); String n = String.format("%03d.jpg", ++shots); javax.imageio.ImageIO.write(g.image(), "jpg", new File(dir, n)); System.out.println("picture " + n); }
    public static void main(String[] a) throws Exception {
        Desk d = new Desk(new File(a[0]), a.length > 1 ? Integer.parseInt(a[1]) : 450, a.length > 2 ? Integer.parseInt(a[2]) : 950); d.run(.3f); BufferedReader in = new BufferedReader(new InputStreamReader(System.in)); String l;
        while ((l = in.readLine()) != null) { String[] q = l.trim().split("\\s+"); float[] v = new float[8]; for (int i = 1; i < q.length && i < 8; i++) try { v[i] = Float.parseFloat(q[i]); } catch (NumberFormatException e) { }
            try { if (q[0].equals("tap")) { d.finger(0, 1, v[1], v[2]); d.run(.09f); d.finger(2, 1, v[1], v[2]); d.run(.1f); } else if (q[0].equals("hold")) { d.finger(0, 1, v[1], v[2]); d.run(v[3]); d.finger(2, 1, v[1], v[2]); d.run(.05f); } else if (q[0].equals("drag")) { d.finger(0, 1, v[1], v[2]); int n = Math.max(2, Math.round(v[5] / DT)); for (int i = 1; i <= n; i++) { float u = Math.min(1, i / Math.min(6f, n)); d.finger(1, 1, v[1] + (v[3] - v[1]) * u, v[2] + (v[4] - v[2]) * u); d.run(DT); } d.finger(2, 1, v[3], v[4]); d.run(DT); }
                else if (q[0].equals("wait")) d.run(v[1]); else if (q[0].equals("down")) d.finger(0, (int) v[1], v[2], v[3]); else if (q[0].equals("move")) d.finger(1, (int) v[1], v[2], v[3]); else if (q[0].equals("up")) d.finger(2, (int) v[1], v[2], v[3]); else if (q[0].equals("shot")) d.shot(); else if (q[0].equals("film")) { for (float t = 0; t < v[2]; t += v[1]) { d.run(v[1]); d.shot(); } } else if (q[0].equals("back")) { d.app.back(); d.run(.1f); } else if (q[0].equals("quit")) break; } catch (RuntimeException e) { e.printStackTrace(); }
            System.out.println("ok"); System.out.flush(); }
    }
}
