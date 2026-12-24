package umber.desktop;

import java.io.*;
import java.nio.file.*;
import umber.audio.Sound;

/** Writes what the game sounds like to a wav file. Listen out.wav place seconds [climb] */
public final class Listen {
    public static void main(String[] a) throws Exception {
        Sound s = new Sound();
        s.load(Files.readAllBytes(Paths.get("assets/sounds.bin")));
        int place = Integer.parseInt(a[1]), secs = Integer.parseInt(a[2]), block = 192;
        boolean climb = a.length > 3;
        short[] b = new short[block * 2];
        int n = secs * Sound.RATE / block;
        byte[] out = new byte[44 + n * block * 4];
        long spent = 0;
        for (int i = 0, o = 44; i < n; i++) {
            float t = i * block / (float) Sound.RATE;
            s.place(place, t / secs, climb);
            if (climb && i % 440 == 0) { s.play(Sound.GRAB, 0.7f, 1, 0.2f); s.chord((int) t); }
            if (climb && i % 440 == 220) s.play(Sound.STEP, 0.7f, 1, -0.2f);
            if (climb && i == n - 1500) s.win(true);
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
