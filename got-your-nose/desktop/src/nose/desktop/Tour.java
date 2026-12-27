package nose.desktop;

import nose.game.App;
import java.io.File;

/** Plays the real game by touches and takes pictures: Tour folder width height command... Times in seconds, places on a screen 1000 wide.
 *  wait:2  press:play  tap:500,900  swipe:300,1500,500,700,0.15  shot:name  film:name,seconds,step  back  buttons  go:page  hit:s (swipes at part s)  teeth (nothing else is left on the rival)  serve:food  catch:n (taps in time until n things came) */
public final class Tour {
    static App app; static DesktopGl g; static double t = 10; static int w, h; static File out; static Disk disk = new Disk();
    static void run(double s) { boolean k = g.skip; int n = Math.max(1, (int) Math.round(s * 60)); for (int i = 0; i < n; i++) { g.skip = i < n - 1 || k; t += 1 / 60.0; app.clock(t); app.frame(1 / 60f, t); } g.skip = k; }
    static void touch(int k, float x, float y) { app.touch(k, 0, x * w / 1000, y * w / 1000, t); }
    static void swipe(float a, float b, float c, float d, float s) { touch(App.DOWN, a, b); int n = Math.max(2, (int) (s * 60)); for (int i = 1; i <= n; i++) { run(1 / 60.0); touch(App.MOVE, a + (c - a) * i / n, b + (d - b) * i / n); } touch(App.UP, c, d); run(1 / 60.0); }
    static void tap(float x, float y) { touch(App.DOWN, x, y); run(.05); touch(App.UP, x, y); run(1 / 60.0); }
    static void press(String id) { run(1 / 60.0); for (String s : app.buttons()) { String[] q = s.split(" "); if (q[0].equals(id)) { tap(Float.parseFloat(q[1]), Float.parseFloat(q[2])); return; } } throw new RuntimeException("no button " + id + " on page " + app.page); }
    static void shot(String n) throws Exception { run(1 / 60.0); javax.imageio.ImageIO.write(g.image(), "jpg", new File(out, n + ".jpg")); }
    static void open(int a, int b) { w = a; h = b; g = new DesktopGl(w, h); app = new App(disk); app.resized(w, h); app.created(g); app.resized(w, h); }
    public static void main(String[] a) throws Exception {
        out = new File(a[0]); out.mkdirs(); open(Integer.parseInt(a[1]), Integer.parseInt(a[2]));
        if (a.length > 3 && a[3].equals("-")) { // one line of commands after the other from the keyboard or a pipe
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(System.in)); for (String l; (l = r.readLine()) != null; ) { try { for (String c : l.trim().split(" +")) if (!c.isEmpty()) one(c); System.out.println("done"); } catch (Exception e) { System.out.println("no: " + e.getMessage()); } } return; }
        for (int i = 3; i < a.length; i++) one(a[i]);
    }
    static final float[] q = new float[3];
    static void one(String a) throws Exception {
        {
            String[] c = a.split(":", 2); String v = c.length > 1 ? c[1] : ""; String[] n = v.split(",");
            if (c[0].equals("wait")) run(Double.parseDouble(v)); else if (c[0].equals("press")) press(v); else if (c[0].equals("tap")) tap(Float.parseFloat(n[0]), Float.parseFloat(n[1])); else if (c[0].equals("swipe")) swipe(Float.parseFloat(n[0]), Float.parseFloat(n[1]), Float.parseFloat(n[2]), Float.parseFloat(n[3]), Float.parseFloat(n[4])); else if (c[0].equals("shot")) shot(v); else if (c[0].equals("back")) { app.back(); run(.1); } else if (c[0].equals("go")) { app.go(Integer.parseInt(v)); run(.1); } else if (c[0].equals("buttons")) System.out.println(String.join(" | ", app.buttons()));
            else if (c[0].equals("film")) { int k = (int) (Double.parseDouble(n[1]) / Double.parseDouble(n[2])); for (int j = 0; j < k; j++) { run(Double.parseDouble(n[2])); javax.imageio.ImageIO.write(g.image(), "jpg", new File(out, n[0] + String.format("%03d.jpg", j))); } }
            else if (c[0].equals("win") || c[0].equals("lose")) { nose.sim.Duel d = app.show.duel; nose.sim.Side x = c[0].equals("win") ? d.foe : d.you, y = c[0].equals("win") ? d.you : d.foe; for (int s = 0; s < 7; s++) { if (s < Integer.parseInt(v)) { y.worn[s] = x.worn[s]; if (y.worn[s] != null) y.worn[s].stolen = true; } x.worn[s] = null; } if (c[0].equals("lose")) { d.why[1] = 3; d.why[2] = 2; d.why[0] = 2; } d.over = c[0].equals("win") ? 0 : 1; d.ear.on(nose.sim.Duel.OVER, d.over, 0, 0, 0, 0); }
            else if (c[0].equals("hit")) { int s = Integer.parseInt(v); app.stage().screen(app.show.duel.foe.x() + app.show.duel.foe.slotX(s), app.show.duel.foe.y() + app.show.duel.foe.slotY(s), -.85f, q); swipe(330, 1500, q[0] / w * 1000, q[1] / w * 1000, .12f); }
            else if (c[0].equals("catch")) { int k = Integer.parseInt(v); for (int f = 0; f < 3000 && k > 0; f++) { run(1 / 60.0); nose.sim.Shot s = app.show.duel.coming(.18f); if (s != null) { tap(300, 1500); k--; } } }
            else if (c[0].equals("teeth")) for (int i = 0; i < 6; i++) app.show.duel.foe.worn[i] = null; else if (c[0].equals("serve")) app.show.duel.serve(Integer.parseInt(v), 1.4f, 3); else if (c[0].equals("down")) touch(App.DOWN, Float.parseFloat(n[0]), Float.parseFloat(n[1])); else if (c[0].equals("move")) { touch(App.MOVE, Float.parseFloat(n[0]), Float.parseFloat(n[1])); run(.02); } else throw new RuntimeException("what is " + a);
        }
    }
}
