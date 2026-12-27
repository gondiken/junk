package heist.game;

import heist.gfx.*;
import heist.sim.*;

/** For checks: a picture of a building at any moment of a plan. */
public final class Peek {
    public interface Saver { void save(String n); }
    public static void main(Gl gl, Files files, String[] a) throws Exception {
        String[] l = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(a[0])), "UTF-8").split("\n"); Job j = Job.read(l); Night n = new Night(j); if (a.length > 3 && a[3].equals("solve")) { Solver s = new Solver(j, 3); System.out.println("solved " + s.solve(60, false) + " " + s.bestTime); if (s.best != null) for (int k = 0; k < n.plan.length; k++) { n.plan[k].set(s.best[k]); System.out.println(j.crew[k] + " " + n.plan[k].text()); } n.changed(0); }
        Kit kit = new Kit(files); Scene sc = new Scene(j, kit); sc.cast.plans = n.plan; Xray r = new Xray(gl); Pen p = new Pen(gl, files); r.size(1080, 2160, 1); p.size(1080, 2160); r.zoom = Math.min(1080 / (sc.width() + 1.4f), 1700 / sc.height()); r.cx = sc.width() / 2; r.cy = sc.height() / 2;
        String[] ts = a[2].split(","); for (int i = 0; i < ts.length; i++) { float t = Float.parseFloat(ts[i]) * 4; int k = (int) t; for (int q = 0; q < 12; q++) { r.begin(); sc.draw(r, n.at(k), n.at(k + 1), t - k, .05f, true); r.end(); } sc.light(r, p, n.at(k), n.at(k + 1), t - k, 1); p.flush(); gl.getClass().getMethod("save", String.class).invoke(gl, a[1] + i + ".jpg"); }
        System.out.println("caught " + n.caught() + " won " + n.won() + " end " + n.end());
    }
}
