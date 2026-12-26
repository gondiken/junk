package penny.desktop;

import java.io.File;
import java.nio.file.Files;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import penny.audio.Sound;

/** Writes the game's sound to wav files and measures it: ./run.sh Listen folder */
final class Listen {
    public static void main(String[] a) throws Exception {
        String[] fx = {"key", "whistle", "flip", "locked", "ratchet", "bump", "spring", "couple", "wheel", "wheel2", "crash", "crash2", "won", "bell", "gate", "stamp", "prize", "slide"};
        for (String n : fx) {
            Sound s = new Sound(new penny.desktop.Files());
            s.level = 1;
            s.play(n, 1, 0, 1);
            measure(a[0], n, render(s, 3));
        }
        for (int i = 0; i < 8; i++) {
            Sound s = new Sound(new penny.desktop.Files());
            s.tune(i);
            measure(a[0], "tune" + (i + 1), render(s, 30));
        }
        // Everything at once, as in a crash with five trains running.
        Sound s = new Sound(new penny.desktop.Files());
        s.tune(7);
        render(s, 4);
        for (String n : fx) s.play(n, .9f, 0, 1);
        measure(a[0], "all-at-once", render(s, 3));
    }

    private static short[] render(Sound s, int seconds) {
        short[] o = new short[seconds * Sound.RATE * 2], b = new short[384];
        for (int i = 0; i + 384 <= o.length; i += 384) {
            s.render(b, 192);
            System.arraycopy(b, 0, o, i, 384);
        }
        return o;
    }

    private static void measure(String dir, String n, short[] d) throws Exception {
        int peak = 0, full = 0, last = 0, start = -1;
        double sum = 0;
        for (int i = 0; i < d.length; i++) {
            int v = Math.abs(d[i]);
            peak = Math.max(peak, v);
            if (v >= 32700) full++;
            if (v > 200) {
                last = i;
                if (start < 0) start = i;
            }
            sum += (double) v * v;
        }
        System.out.printf("%-12s peak %.2f  loudness %.1f dB  at the limit %d samples  starts %.0f ms  lasts %.2f s%n", n, peak / 32768f, 10 * Math.log10(sum / d.length / 32768 / 32768 + 1e-12), full, start / 96f, last / 96000f);
        ByteBuffer b = ByteBuffer.allocate(44 + d.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + d.length * 2).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 2).putInt(Sound.RATE).putInt(Sound.RATE * 4).putShort((short) 4).putShort((short) 16).put("data".getBytes()).putInt(d.length * 2);
        for (short v : d) b.putShort(v);
        Files.write(new File(dir, n + ".wav").toPath(), b.array());
    }
}
