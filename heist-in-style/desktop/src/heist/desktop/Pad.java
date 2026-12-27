package heist.desktop;

import heist.game.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;

/** The whole game played by touches in words, for checks and for test players. Arguments: save-file-or-- then words; or "serve port save-file". Words: t:x,y taps; d:x,y;x,y;h1.5;x,y drags (hN holds N seconds); w:N waits; s:file.jpg takes a picture; b goes back; p:file saves progress. Places are pixels on a screen of 1080 x 2160. */
public final class Pad {
    final DesktopGl gl = new DesktopGl(1080, 2160); String saved; final App app; double now; static final float DT = .04f;
    Pad(String save) {
        saved = save; app = new App(new Platform() { public byte[] file(String n) { return Desk.FILES.file(n); } public String load() { return saved; } public void save(String t) { saved = t; } public void tick(float s) { } public void exit() { System.out.println("LEFT THE APP"); } });
        gl.skip = true; app.created(gl); app.resized(1080, 2160); app.insets(70, 40); app.foreground(); run(.2f);
    }
    void frame() { now += DT; app.frame(DT, now); }
    void run(float s) { for (float t = 0; t < s; t += DT) frame(); }
    private static float[] xy(String s) { String[] q = s.split(","); return new float[]{Float.parseFloat(q[0]), Float.parseFloat(q[1])}; }
    void word(String c) throws Exception {
        char k = c.charAt(0); String v = c.length() > 2 ? c.substring(2) : "";
        if (k == 't') { float[] a = xy(v); app.touch(App.DOWN, 0, a[0], a[1], now); frame(); frame(); app.touch(App.UP, 0, a[0], a[1], now); run(.3f); }
        else if (k == 'd') { float[] at = null; for (String s : v.split(";")) { if (s.charAt(0) == 'h') { run(Float.parseFloat(s.substring(1))); continue; } float[] b = xy(s); if (at == null) { app.touch(App.DOWN, 0, b[0], b[1], now); frame(); } else { int n = 2 + (int) (Math.hypot(b[0] - at[0], b[1] - at[1]) / 45); for (int i = 1; i <= n; i++) { app.touch(App.MOVE, 0, at[0] + (b[0] - at[0]) * i / n, at[1] + (b[1] - at[1]) * i / n, now); frame(); } } at = b; } app.touch(App.UP, 0, at[0], at[1], now); run(.3f); }
        else if (k == 'w') run(Float.parseFloat(v)); else if (k == 's') shot(v); else if (k == 'b') { app.back(); run(.2f); } else if (k == 'p') Files.write(Paths.get(v), saved.getBytes("UTF-8")); else throw new IllegalArgumentException(c);
    }
    void shot(String f) { gl.skip = false; frame(); gl.save(f); gl.skip = true; }
    public static void main(String[] a) throws Exception {
        if (a[0].equals("serve")) {
            Pad p = new Pad(a.length > 2 && Files.exists(Paths.get(a[2])) ? new String(Files.readAllBytes(Paths.get(a[2])), "UTF-8") : null); ServerSocket s = new ServerSocket(Integer.parseInt(a[1]), 4, InetAddress.getLoopbackAddress()); System.out.println("ready"); while (true) { Socket c = s.accept(); try { BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8")); String l = r.readLine(), o = "ok"; try { for (String w : l.trim().split("\\s+")) p.word(w); if (a.length > 2 && p.saved != null) Files.write(Paths.get(a[2]), p.saved.getBytes("UTF-8")); } catch (Throwable e) { StringWriter q = new StringWriter(); e.printStackTrace(new PrintWriter(q)); o = "trouble: " + q; System.out.println(o); } c.getOutputStream().write((o + "\n").getBytes("UTF-8")); } catch (IOException e) { System.out.println("" + e); } finally { c.close(); } }
        }
        Pad p = new Pad(a[0].equals("-") ? null : a[0].contains("=") ? a[0].replace("|", "\n") : new String(Files.readAllBytes(Paths.get(a[0])), "UTF-8")); for (int i = 1; i < a.length; i++) p.word(a[i]);
    }
}
