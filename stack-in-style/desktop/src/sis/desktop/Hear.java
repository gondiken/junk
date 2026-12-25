package sis.desktop;

import java.io.*;
import sis.audio.Sound;

/** Writes what the game would sound like and measures it: Hear out.wav seconds save [stop]. A thinking finger plays the stop. */
public final class Hear {
    public static void main(String[] a) throws Exception {
        Tour.start(new String[]{"-", "400", "860"}, a[2].replace(';', '\n')); Tour.gl.skip = true; Tour.app.waitForSound();
        final int n = (int) (Float.parseFloat(a[1]) * 60), per = Sound.RATE / 60; final short[] buf = new short[per * 2]; final ByteArrayOutputStream o = new ByteArrayOutputStream(); final StringBuilder s = new StringBuilder(); final int[] c = new int[3]; final double[] e = new double[2];
        Tour.watch = new Runnable() { public void run() { if (c[0] >= n) return; Tour.app.sound.render(buf, per); for (short x : buf) { o.write(x); o.write(x >> 8); int v = Math.abs(x); if (v > c[1]) c[1] = v; if (v >= 32600) c[2]++; e[0] += x * (double) x; e[1] += x * (double) x; } if (++c[0] % 120 == 0) { s.append(String.format("%.0f ", 10 * Math.log10(e[1] / (per * 240) / (32768.0 * 32768) + 1e-12))); e[1] = 0; } } };
        if (a.length > 3) { Tour.app.open(Integer.parseInt(a[3])); Tour.run(1); }
        sis.sim.Brain b = new sis.sim.Brain(0, 10, .05, .1); while (c[0] < n) if (Tour.app.match() == null || !Tour.turn(b, true)) Tour.run(0.5f);
        byte[] w = o.toByteArray(); try (DataOutputStream f = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(a[0])))) { f.writeBytes("RIFF"); le(f, 36 + w.length); f.writeBytes("WAVEfmt "); le(f, 16); f.write(new byte[]{1, 0, 2, 0}); le(f, Sound.RATE); le(f, Sound.RATE * 4); f.write(new byte[]{4, 0, 16, 0}); f.writeBytes("data"); le(f, w.length); f.write(w); }
        System.out.printf("peak %.2f, samples at the ceiling %d, mean %.0f dB; every two seconds: %s%n", c[1] / 32768.0, c[2], 10 * Math.log10(e[0] / (n * per * 2.0) / (32768.0 * 32768)), s);
    }
    private static void le(DataOutputStream f, int v) throws IOException { f.write(v); f.write(v >> 8); f.write(v >> 16); f.write(v >> 24); }
}
