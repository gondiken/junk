package chalk.desktop;

import chalk.audio.Sound;
import java.io.*;

/** Plays each scene's music into WAV files and says how loud it is: Hear folder seconds "scene land; scene land". With -Dfx=true also every sound the game can make, one a second. */
public final class Hear {
    public static void main(String[] a) throws Exception {
        new File(a[0]).mkdirs(); float seconds = Float.parseFloat(a[1]);
        for (String c : a[2].split(";")) {
            String[] w = c.trim().split("\\s+"); Sound s = new Sound(); s.load(new Desk()); s.scene(Integer.parseInt(w[0]), Integer.parseInt(w[1])); s.heat(.6f);
            boolean fx = Boolean.getBoolean("fx"); if (fx) s.on(true, false);
            int all = (int) (seconds * Sound.RATE), n = 192; short[] b = new short[n * 2]; ByteArrayOutputStream o = new ByteArrayOutputStream(all * 4); double sum = 0; int peak = 0, bent = 0, count = 0, next = 0; double part = 0; int pn = 0; StringBuilder line = new StringBuilder();
            for (int i = 0; i < all; i += n) {
                if (fx && i >= next * Sound.RATE) { s.on(next < 40 ? next : 100 + next - 40, 1, 0); next++; }
                s.render(b, n);
                for (short v : b) { o.write(v); o.write(v >> 8); double q = v / 32768.0; sum += q * q; part += q * q; pn++; count++; peak = Math.max(peak, Math.abs(v)); if (Math.abs(q) > .7) bent++; }
                if (pn >= Sound.RATE * 2 * (fx ? 1 : 5)) { line.append(' ').append(Math.round(10 * Math.log10(part / pn + 1e-9))); part = 0; pn = 0; }
            }
            write(new File(a[0], "s" + w[0] + "_" + w[1] + (fx ? "_fx" : "") + ".wav"), o.toByteArray());
            System.out.printf("%s rms %.1f dB peak %.2f bent %.3f%%  by part:%s%n", c.trim(), 10 * Math.log10(sum / count), peak / 32768f, 100f * bent / count, line);
        }
    }
    private static void write(File f, byte[] d) throws IOException {
        DataOutputStream o = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(f)));
        o.writeBytes("RIFF"); i32(o, 36 + d.length); o.writeBytes("WAVEfmt "); i32(o, 16); i16(o, 1); i16(o, 2); i32(o, Sound.RATE); i32(o, Sound.RATE * 4); i16(o, 4); i16(o, 16); o.writeBytes("data"); i32(o, d.length); o.write(d); o.close();
    }
    private static void i32(OutputStream o, int v) throws IOException { for (int k = 0; k < 4; k++) o.write(v >> 8 * k); }
    private static void i16(OutputStream o, int v) throws IOException { o.write(v); o.write(v >> 8); }
}
