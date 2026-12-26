package hoop.desktop;

import hoop.audio.Sound;
import hoop.game.*;
import hoop.sim.Match;
import java.io.*;

/** Records what a match sounds like: Listen out.wav stop kind seconds. Also measures how loud it gets. */
public final class Listen {
    public static void main(String[] a) throws Exception {
        Tour.text = Hands.upTo(Integer.parseInt(a[1]));
        DesktopGl gl = new DesktopGl(320, 144);
        gl.skip = true;
        App app = Tour.app(gl, 320, 144);
        float u = 1.44f, wide = 320 / u;
        Hands h = new Hands(app, Integer.parseInt(a[2]), 3, u, wide);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        short[] b = new short[2 * 534];
        float left = 0;
        double sum = 0;
        long n = 0;
        int most = 0;
        for (float t = 0; t < Float.parseFloat(a[3]); t += 1 / 60f) {
            if (Math.abs(t - 4) < .008f) Hands.tap(app, (wide - 43) * u, 34 * u);
            if (Math.abs(t - 6) < .008f) Hands.tap(app, (wide - 32) * u, 87 * u);
            h.frame();
            left += Sound.RATE / 60f;
            int k = (int) left;
            left -= k;
            app.sound.render(b, k);
            for (int i = 0; i < k * 2; i++) { o.write(b[i]); o.write(b[i] >> 8); sum += b[i] * (double) b[i]; n++; most = Math.max(most, Math.abs(b[i])); }
        }
        byte[] d = o.toByteArray();
        try (DataOutputStream f = new DataOutputStream(new FileOutputStream(a[0]))) {
            f.writeBytes("RIFF"); f.writeInt(Integer.reverseBytes(36 + d.length)); f.writeBytes("WAVEfmt "); f.writeInt(Integer.reverseBytes(16)); f.writeShort(Short.reverseBytes((short) 1)); f.writeShort(Short.reverseBytes((short) 2));
            f.writeInt(Integer.reverseBytes(Sound.RATE)); f.writeInt(Integer.reverseBytes(Sound.RATE * 4)); f.writeShort(Short.reverseBytes((short) 4)); f.writeShort(Short.reverseBytes((short) 16)); f.writeBytes("data"); f.writeInt(Integer.reverseBytes(d.length)); f.write(d);
        }
        System.out.printf("page %d, loudness %.0f, highest %d%n", app.at, Math.sqrt(sum / n), most);
    }
}
