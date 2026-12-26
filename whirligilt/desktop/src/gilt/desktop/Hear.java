package gilt.desktop;

import gilt.audio.Sound;
import java.io.*;

/** Writes what the game would sound like and measures it: Hear out.wav seconds save go. A thinking finger plays; without go it stays at the table. */
public final class Hear {
    public static void main(String[] a) throws Exception {
        Desk d = new Desk(); d.saved = a[2].replace(';', '\n'); Tour.s = 1; Tour.gl = new DesktopGl(400, 860); Tour.gl.skip = true; gilt.game.App app = new gilt.game.App(d); Tour.app = app; app.created(Tour.gl); app.resized(400, 860); app.insets(20, 10);
        if (a.length > 3) app.go(Integer.parseInt(a[3])); int n = (int) (Float.parseFloat(a[1]) * 60), per = Sound.RATE / 60; short[] buf = new short[per * 2]; ByteArrayOutputStream o = new ByteArrayOutputStream(); int peak = 0, clip = 0; double sum = 0, loud = 0, sec = 0; StringBuilder s = new StringBuilder();
        for (int i = 0; i < n; i++) { if (a.length > 3) Tour.finger(1); Tour.step(); app.sound.render(buf, per); for (short x : buf) { o.write(x); o.write(x >> 8); int v = Math.abs(x); if (v > peak) peak = v; if (v >= 32700) clip++; sum += x * (double) x; sec += x * (double) x; } if (i % 120 == 119) { s.append(String.format("%.0f ", 10 * Math.log10(sec / (per * 240) / (32768.0 * 32768) + 1e-12))); sec = 0; } }
        byte[] b = o.toByteArray(); try (DataOutputStream f = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(a[0])))) { f.writeBytes("RIFF"); le(f, 36 + b.length); f.writeBytes("WAVEfmt "); le(f, 16); f.write(new byte[]{1, 0, 2, 0}); le(f, Sound.RATE); le(f, Sound.RATE * 4); f.write(new byte[]{4, 0, 16, 0}); f.writeBytes("data"); le(f, b.length); f.write(b); }
        System.out.printf("peak %.2f, samples at the ceiling %d, mean %.0f dB; every two seconds: %s%n", peak / 32768.0, clip, 10 * Math.log10(sum / (n * per * 2.0) / (32768.0 * 32768)), s);
    }
    private static void le(DataOutputStream f, int v) throws IOException { f.write(v); f.write(v >> 8); f.write(v >> 16); f.write(v >> 24); }
}
