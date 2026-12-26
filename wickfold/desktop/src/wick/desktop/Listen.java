package wick.desktop;

import java.io.*;
import java.nio.file.*;
import wick.audio.Sound;

/** Writes what the game sounds like to a wav file. Listen out.wav place seconds [play] */
public final class Listen {
    public static void main(String[] a) throws Exception {
        Sound s = new Sound();
        s.load(Files.readAllBytes(Paths.get("assets/sounds.bin")));
        int place = Integer.parseInt(a[1]), secs = Integer.parseInt(a[2]), block = 192;
        boolean busy = a.length > 3;
        short[] b = new short[block * 2];
        int n = secs * Sound.RATE / block;
        byte[] out = new byte[44 + n * block * 4];
        long spent = 0;
        for (int i = 0, o = 44; i < n; i++) {
            float t = i * block / (float) Sound.RATE;
            s.place(place, busy);
            if (busy) {
                s.paws((float) (3 + 3 * Math.sin(t)), t % 14 > 12, 0);
                if (i % 500 == 0) s.bleat(wick.sim.Kind.ALL[i / 500 % 6], 0.6f, 1, 0.3f);
                if (i % 1500 == 700) s.play(Sound.BARK, 1, 1, -0.2f);
                if (i % 1000 == 900) s.home(i / 1000 + 1, 7);
                if (i == n - 1300) s.win(true);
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
