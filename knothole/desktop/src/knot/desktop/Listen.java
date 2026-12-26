package knot.desktop;

import java.io.*;
import knot.audio.Sound;

/** Writes what a landscape sounds like: Listen world seconds out.raw (44.1 kHz stereo, 16 bits, lowest byte first). */
public final class Listen {
    public static void main(String[] a) throws Exception {
        Sound s = new Sound(new Desk().asset("sounds.bin"));
        s.place(Integer.parseInt(a[0]));
        OutputStream o = new BufferedOutputStream(new FileOutputStream(a[2]));
        short[] b = new short[384];
        long t = System.nanoTime();
        int n = (int) (Float.parseFloat(a[1]) * 44100 / 192);
        for (int i = 0; i < n; i++) {
            s.render(b, 192);
            for (short v : b) { o.write(v); o.write(v >> 8); }
        }
        o.close();
        System.out.println("cost, share of real time: " + (System.nanoTime() - t) / 1e9 / Float.parseFloat(a[1]));
    }
}
