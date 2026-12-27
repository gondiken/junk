package trip.desktop;

import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import trip.audio.Sound;

/** Writes the music to a file and measures it: Listen out.wav SECONDS LAND BUSY[,BUSY...] [speak]. Says how loud it is and whether it is ever cut off. */
public final class Listen {
    public static void main(String[] a) throws Exception {
        Sound s = new Sound();
        s.load(Files.readAllBytes(new File("assets/sounds.bin").toPath()));
        s.loadSongs(Files.readAllBytes(new File("assets/songs.bin").toPath()));
        String[] busy = a[3].split(",");   // each for an equal part of the time; 7 is a big jump
        long spent = 0;
        int n = Integer.parseInt(a[1]) * Sound.RATE / 480;
        byte[] o = new byte[n * 480 * 4];
        short[] b = new short[960];
        double sum = 0; int top = 0, full = 0;
        for (int i = 0; i < n; i++) {
            if (a.length > 4 && i % 11 == 0 && i % 300 < 180) s.say(Integer.parseInt(a[4]), i / 11);
            if (a.length > 5 && i % 100 == 0) s.play(i / 100 % 21, 1, 1, 0);
            int now = Integer.parseInt(busy[i * busy.length / n]); s.band(Integer.parseInt(a[2]), now == 7 ? 1 : now); s.lift = now == 7 ? 1 : 0; if (now == 6) s.solo(3);
            long t = System.nanoTime(); s.prepare(); spent += System.nanoTime() - t;
            s.render(b, 480);
            for (int k = 0; k < 960; k++) { o[(i * 960 + k) * 2] = (byte) b[k]; o[(i * 960 + k) * 2 + 1] = (byte) (b[k] >> 8); sum += b[k] * (double) b[k]; top = Math.max(top, Math.abs(b[k])); if (Math.abs(b[k]) > 31500) full++; }
        }
        DataOutputStream d = new DataOutputStream(new FileOutputStream(a[0]));
        d.writeBytes("RIFF"); w(d, 36 + o.length); d.writeBytes("WAVEfmt "); w(d, 16); d.write(new byte[]{1, 0, 2, 0}); w(d, Sound.RATE); w(d, Sound.RATE * 4); d.write(new byte[]{4, 0, 16, 0}); d.writeBytes("data"); w(d, o.length); d.write(o); d.close();
        System.out.println(String.format("%s: %.1f dB on average, top %.2f, %d samples at the limit, reading the songs takes %.1f%% of the time", a[0], 10 * Math.log10(sum / (n * 960.0) / 32768 / 32768), top / 32768f, full, spent / 1e7 / (n / 100.0)));
    }
    private static void w(DataOutputStream d, int v) throws Exception { d.write(new byte[]{(byte) v, (byte) (v >> 8), (byte) (v >> 16), (byte) (v >> 24)}); }
}
