package cut.desktop;

import cut.audio.Sound;
import java.io.*;

/** Writes the sound of a place to a wav file: Listen out.wav place seconds fight */
public final class Listen {
    public static void main(String[] v) throws Exception {
        Sound s = new Sound(); s.load(new Box(null).asset("sounds.bin"));
        int place = Integer.parseInt(v[1]), secs = Integer.parseInt(v[2]); boolean fight = v.length > 3;
        int n = Sound.RATE * secs; short[] b = new short[192 * 2]; ByteArrayOutputStream o = new ByteArrayOutputStream(); int peak = 0;
        for (int f = 0; f < n; f += 192) {
            float t = f / (float) Sound.RATE;
            s.place(place, fight, fight && t % 8 > 5 ? 0.9f : 0);
            if (fight) { int k = f / 192; if (k % 30 == 0 && t % 8 > 5) s.play(Sound.SAW, .8f, 1, 0); if (k % 250 == 60) s.play(Sound.DART, .8f, 1, 0); if (k % 2000 == 1900) { s.play(Sound.SNAP, 1, 1, 0); s.win(k > 2500); } }
            s.render(b, 192);
            for (short x : b) { o.write(x); o.write(x >> 8); peak = Math.max(peak, Math.abs(x)); }
        }
        byte[] d = o.toByteArray();
        try (DataOutputStream w = new DataOutputStream(new FileOutputStream(v[0]))) {
            w.writeBytes("RIFF"); w.writeInt(Integer.reverseBytes(36 + d.length)); w.writeBytes("WAVEfmt "); w.writeInt(Integer.reverseBytes(16)); w.writeShort(0x100); w.writeShort(0x200);
            w.writeInt(Integer.reverseBytes(Sound.RATE)); w.writeInt(Integer.reverseBytes(Sound.RATE * 4)); w.writeShort(0x400); w.writeShort(0x1000); w.writeBytes("data"); w.writeInt(Integer.reverseBytes(d.length)); w.write(d);
        }
        System.out.println("peak " + peak);
    }
}
