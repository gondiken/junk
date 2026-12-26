package nail.desktop;

import nail.audio.Sound;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.FileOutputStream;

/** Writes the sound of a place to a wav file and prints how loud each second is: Listen out.wav menu|battle|tale|effects seconds [heat] */
public final class Listen {
    public static void main(String[] v) throws Exception {
        Sound s = new Sound();
        s.load(new Box(null).asset("sounds.bin"));
        boolean fx = v[1].equals("effects");
        if (fx) s.music = false;
        int n = Sound.RATE * Integer.parseInt(v[2]), peak = 0;
        short[] b = new short[192 * 2];
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        s.place(v[1].equals("battle") ? 1 : v[1].equals("tale") ? 3 : 0, 0.5f); s.heat(v.length > 3 ? Float.parseFloat(v[3]) : 0.6f);
        double sum = 0;
        for (int f = 0; f < n; f += 192) {
            if (fx && f % 72000 == 0) s.play(f / 72000 % nail.game.Sfx.COUNT, 1, 1, 0);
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
