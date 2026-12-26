package dig.desktop;

import dig.audio.Sound;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.FileOutputStream;

/** Writes the sound of a place to a wav file and prints how loud each second is: Listen out.wav place seconds [dig] */
public final class Listen {
    public static void main(String[] v) throws Exception {
        Sound s = new Sound();
        s.load(new Box(null).asset("sounds.bin"));
        boolean dig = v.length > 3;
        int n = Sound.RATE * Integer.parseInt(v[2]), peak = 0;
        short[] b = new short[192 * 2];
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        s.place(Integer.parseInt(v[1]), dig);
        double sum = 0;
        for (int f = 0; f < n; f += 192) {
            float t = f / (float) Sound.RATE % 12;
            if (dig) {
                s.flow(t > 3 && t < 7 ? 0.8f : 0, t > 1 && t < 3 ? 0.7f : 0);
                int k = f / 192 % 3000;
                int[][] when = {{400, Sound.BUMP}, {800, Sound.POUR}, {1200, Sound.SIP}, {1700, Sound.BLOOM}, {2000, Sound.HISS}, {2150, Sound.CRACK}, {2300, Sound.LEAF}, {2500, Sound.CORK}, {2650, Sound.PRIZE}};
                for (int[] w : when) if (w[0] == k) s.play(w[1], 1, 1, 0);
            }
            s.render(b, 192);
            for (short x : b) { o.write(x); o.write(x >> 8); peak = Math.max(peak, Math.abs(x)); sum += x * (double) x; }
            if ((f / 192 + 1) % 250 == 0) { System.out.print(Math.round(20 * Math.log10(Math.sqrt(sum / 96000) / 32768 + 1e-9)) + " "); sum = 0; }
        }
        byte[] d = o.toByteArray();
        DataOutputStream w = new DataOutputStream(new FileOutputStream(v[0]));
        w.writeBytes("RIFF"); w.writeInt(Integer.reverseBytes(36 + d.length)); w.writeBytes("WAVEfmt "); w.writeInt(Integer.reverseBytes(16)); w.writeShort(0x100); w.writeShort(0x200);
        w.writeInt(Integer.reverseBytes(Sound.RATE)); w.writeInt(Integer.reverseBytes(Sound.RATE * 4)); w.writeShort(0x400); w.writeShort(0x1000);
        w.writeBytes("data"); w.writeInt(Integer.reverseBytes(d.length)); w.write(d);
        w.close();
        System.out.println("\npeak " + peak);
    }
}
