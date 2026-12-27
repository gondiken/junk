package ashore.game;

import ashore.gfx.Files;
import ashore.sim.*;
import java.awt.image.BufferedImage;
import java.io.*;

/** Films the running game with its sound: Clip out.mp4 width height frames-a-second play level from to tear|free, or Clip out.mp4 width height frames-a-second tale b|a level shot seconds. */
public final class Clip {
    static App a; static final short[] pcm = new short[1600]; static OutputStream ear;
    static void go(boolean paint, boolean hear) throws IOException { a.dry(!paint); a.frame(1 / 60f, 0); a.sound.render(pcm, 800); if (hear) { byte[] b = new byte[3200]; for (int i = 0; i < 1600; i++) { b[i * 2] = (byte) pcm[i]; b[i * 2 + 1] = (byte) (pcm[i] >> 8); } ear.write(b); } }
    public static void main(String[] q) throws Exception {
        int w = Integer.parseInt(q[1]), h = Integer.parseInt(q[2]), every = 60 / Integer.parseInt(q[3]); final Files f = ashore.desktop.Zoo.files(); final ashore.desktop.DesktopGl g = new ashore.desktop.DesktopGl(w, h);
        a = new App(new Platform() { public byte[] file(String n) { return f.file(n); } public String load() { String n = System.getenv("SAVE"); try { return n == null ? null : new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(n))); } catch (IOException e) { throw new IllegalStateException(e); } } public void save(String t) { } public void tick(float s) { } public void exit() { } }); a.resized(w, h); a.created(g); a.resized(w, h); a.save.coach = System.getenv("COACH") != null; // words only when asked for
        boolean tale = q[4].equals("tale"); int level = Integer.parseInt(q[tale ? 6 : 5]); float from = tale ? .4f : Float.parseFloat(q[6]), to = tale ? from + Float.parseFloat(q[8]) : Float.parseFloat(q[7]); Bot b = null; World seen = null;
        if (tale) { java.util.List<Story.Shot> l = q[5].equals("b") ? Story.before(level, a.save) : Story.after(level, a.save); int s = Integer.parseInt(q[7]); a.tell(s < 0 ? l : l.subList(s, s + 1), new Runnable() { public void run() { } }); } else { a.stretch = -1; a.play(level); }
        while (a.busy()) go(false, false); if (!tale) for (int i = 0; i < 40; i++) go(false, false);
        File sound = new File(q[0] + ".raw"); ear = new BufferedOutputStream(new FileOutputStream(sound)); File film = new File(q[0] + ".film.mp4");
        Process p = new ProcessBuilder("ffmpeg", "-y", "-v", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", w + "x" + h, "-r", q[3], "-i", "-", "-c:v", "libx264", "-crf", "14", "-preset", "veryfast", "-pix_fmt", "yuv420p", film.getPath()).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.INHERIT).start(); OutputStream eye = new BufferedOutputStream(p.getOutputStream(), 1 << 20); byte[] row = new byte[w * h * 3];
        for (int i = 0; i < to * 60; i++) { float t = i / 60f; if (!tale) { if (a.world != seen) { seen = a.world; b = new Bot(seen, .12f, 4, 1); b.frees = q[8].equals("free"); } if (!a.world.won) b.step(); } boolean on = t >= from, take = on && i % every == 0; go(take, on); if (!take) continue;
            BufferedImage m = g.image(); for (int y = 0, k = 0; y < h; y++) for (int x = 0; x < w; x++) { int c = m.getRGB(x, y); row[k++] = (byte) (c >> 16); row[k++] = (byte) (c >> 8); row[k++] = (byte) c; } eye.write(row); }
        eye.close(); p.waitFor(); ear.close(); new ProcessBuilder("ffmpeg", "-y", "-v", "error", "-i", film.getPath(), "-f", "s16le", "-ar", "48000", "-ac", "2", "-i", sound.getPath(), "-c:v", "copy", "-c:a", "aac", "-b:a", "160k", "-shortest", q[0]).inheritIO().start().waitFor(); film.delete(); sound.delete();
    }
}
