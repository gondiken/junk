package dive.desktop;

import dive.audio.Sound;
import dive.sim.Dive;
import java.nio.file.*;

/** Writes what the game sounds like to a wav file. Listen out.wav place seconds [play] ; place -1 is the menus */
public final class Listen {
    public static void main(String[] a) throws Exception {
        Sound s = new Sound();
        s.load(Files.readAllBytes(Paths.get("assets/sounds.bin")));
        s.place(Integer.parseInt(a[1]));
        int secs = Integer.parseInt(a[2]), block = 192, n = secs * Sound.RATE / block, dives = 0;
        boolean busy = a.length > 3;
        short[] b = new short[block * 2];
        byte[] out = new byte[44 + n * block * 4];
        long spent = 0;
        for (int i = 0, o = 44; i < n; i++) {
            if (busy) {
                // A dive every seven seconds, better each time.
                int c = i % (7 * 250);
                if (c == 500) s.play(Sound.CROUCH, 0.7f, 1, -0.2f);
                if (c == 650) { s.play(Sound.LEAP, 0.9f, 1, -0.1f); s.air(true); }
                if (c == 700) s.play(Sound.CURL, 0.6f, 1, 0);
                if (c == 800) s.turn(1);
                if (c == 900) s.turn(2);
                if (c == 1000) { s.turn(3); s.play(Sound.OPEN, 0.5f, 1, 0); }
                if (c == 1100) { s.air(false); s.splash(dives % 4, 1, 0.05f); s.result(dives % 4, false, true); dives++; }
                if (i == n - 1000) s.end(true);
            }
            long at = System.nanoTime();
            s.render(b, block);
            spent += System.nanoTime() - at;
            for (short v : b) { out[o++] = (byte) v; out[o++] = (byte) (v >> 8); }
        }
        java.nio.ByteBuffer h = java.nio.ByteBuffer.wrap(out).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        h.put("RIFF".getBytes()).putInt(out.length - 8).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 2).putInt(Sound.RATE).putInt(Sound.RATE * 4).putShort((short) 4).putShort((short) 16).put("data".getBytes()).putInt(out.length - 44);
        Files.write(Paths.get(a[0]), out);
        System.out.printf("%s: %d s made in %.2f s%n", a[0], secs, spent / 1e9);
    }
}
