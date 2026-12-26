package wire.desktop;

import java.io.*;
import wire.audio.Sound;

/** Writes what the game plays to sound files and tells how loud each part is: Listen folder. */
public final class Listen {
    static void part(File dir, String name, int scene, int place, float heat, boolean blows) throws IOException {
        Sound s = new Sound(); s.load(new Desk()); s.on(true, true); s.scene(scene, place); s.heat(heat); int n = Sound.RATE * 16, at = 0; short[] all = new short[n * 2], b = new short[192 * 2]; long t0 = System.nanoTime();
        while (at + 192 <= n) { if (blows && at / 192 % 180 == 60) s.clash(0); if (blows && at / 192 % 360 == 130) s.hit(0, true); if (blows && at / 192 % 60 == 0) s.step(0, 1); s.render(b, 192); System.arraycopy(b, 0, all, at * 2, 384); at += 192; }
        double ms = (System.nanoTime() - t0) / 1e6, sum = 0; int peak = 0, clip = 0, quiet = 0; for (int i = 0; i < at * 2; i++) { int a = Math.abs((int) all[i]); peak = Math.max(peak, a); if (a >= 32767) clip++; sum += (double) all[i] * all[i]; }
        for (int i = Sound.RATE * 2; i + 4800 < at * 2; i += 4800) { double e = 0; for (int j = 0; j < 4800; j++) e += all[i + j] * all[i + j]; if (Math.sqrt(e / 4800) < 30) quiet++; }
        System.out.printf("%-10s peak %5.1f dB, mean %5.1f dB, clipped samples %d, silent twentieths of a second %d, made in %.0f ms for 16 s%n", name, 20 * Math.log10(peak / 32768.0 + 1e-9), 10 * Math.log10(sum / at / 2 / 32768 / 32768 + 1e-12), clip, quiet, ms);
        byte[] w = new byte[at * 4]; for (int i = 0; i < at * 2; i++) { w[i * 2] = (byte) all[i]; w[i * 2 + 1] = (byte) (all[i] >> 8); }
        javax.sound.sampled.AudioSystem.write(new javax.sound.sampled.AudioInputStream(new ByteArrayInputStream(w), new javax.sound.sampled.AudioFormat(Sound.RATE, 16, 2, true, false), at), javax.sound.sampled.AudioFileFormat.Type.WAVE, new File(dir, name + ".wav"));
    }
    public static void main(String[] v) throws IOException {
        File d = new File(v[0]); d.mkdirs(); part(d, "menu", 0, 0, 0, false); part(d, "calm", 1, 0, 0, false); part(d, "heated", 1, 3, 1, false); part(d, "blows", 1, 0, 0.5f, true);
    }
}
