package heist.game;

import heist.gfx.*;
import heist.sim.*;

/** For checks: plays one job by touch from a script and takes pictures. Script words: name>fl,x[,d][+wait] drags a thief, G presses GO, S makes a picture, wN waits N tenths, Bn presses button n. */
public final class PlayPeek {
    public static void main(Gl gl, Files files, String[] a) throws Exception {
        String[] l = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(a[0])), "UTF-8").split("\n"); Job j = Job.read(l); final Kit kit = new Kit(files); Xray r = new Xray(gl); Pen p = new Pen(gl, files); Ui ui = new Ui(p); ui.size(1080, 2160, 0, 0); r.size(1080, 2160, 1); p.size(1080, 2160);
        final boolean[] done = {false}; Play q = new Play(new Play.Host() { public void sound(int e, float pan) { } public void done(Play p) { done[0] = true; } public void leave() { } public void idea(Play p) { } public Kit kit() { return kit; } public boolean busy() { return false; } }, j, j.name.length() > 0 ? j.name : "Test"); q.par = 100; int shots = 0; java.lang.reflect.Field skip = gl.getClass().getField("skip"); float dt = .05f;
        skip.set(gl, true); q.frame(ui, r, p, dt);
        for (int i = 2; i < a.length; i++) { String c = a[i];
            if (c.equals("S")) { skip.set(gl, false); q.frame(ui, r, p, dt); gl.getClass().getMethod("save", String.class).invoke(gl, a[1] + shots++ + ".jpg"); skip.set(gl, true); }
            else if (c.equals("G")) q.go(); else if (c.charAt(0) == 'w') for (int k = Integer.parseInt(c.substring(1)) * 2; k > 0; k--) q.frame(ui, r, p, dt); else if (c.charAt(0) == 'B') q.button(ui, Integer.parseInt(c.substring(1)));
            else { int g = c.indexOf('>'), w = c.indexOf('+'); int k = Integer.parseInt(c.substring(0, g)); String[] t = c.substring(g + 1, w < 0 ? c.length() : w).split(","); Actor b = q.sc.cast.thief[k]; float x0 = r.sx(b.x, b.y, b.z), y0 = r.sy(b.x, b.y + .8f, b.z), wx = (Integer.parseInt(t[1]) + .5f) * Scene.CW, wy = Integer.parseInt(t[0]) * Scene.FH + (t.length > 2 ? 1.95f : .8f), x1 = r.sx(wx, wy, 0), y1 = r.sy(wx, wy, 0); q.down(ui, r, 0, x0, y0); for (int m = 1; m <= 8; m++) { q.move(ui, r, 0, x0 + (x1 - x0) * m / 8, y0 + (y1 - y0) * m / 8); q.frame(ui, r, p, dt); } if (w >= 0) for (int m = Integer.parseInt(c.substring(w + 1)) * 2; m > 0; m--) q.frame(ui, r, p, dt); q.up(ui, r, 0, x1, y1); for (int m = 0; m < 60; m++) q.frame(ui, r, p, dt); }
            System.out.println(c + " t=" + q.now + " mode=" + q.mode + " " + String.join(" | ", q.texts()) + (done[0] ? " DONE stars " + q.stars : ""));
        }
    }
}
