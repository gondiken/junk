package tub.desktop;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Files;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import tub.audio.Sound;

/** Writes music and sounds to a file: Hear out.wav MOOD NIGHT NOTES SECONDS, or Hear out.wav name name .. for single sounds. */
public final class Hear {
    public static void main(String[] a) throws Exception {
        Sound s = new Sound(); s.load(Files.readAllBytes(new File("assets/sounds.bin").toPath())); boolean music = Character.isDigit(a[1].charAt(0)); s.music = music; float secs = music ? Float.parseFloat(a[4]) : (a.length - 1) * 1.6f;
        if (music) { s.mood(Integer.parseInt(a[1])); s.night(Integer.parseInt(a[2]), false); s.notes = Integer.parseInt(a[3]); if (a.length > 5) s.near = Float.parseFloat(a[5]); }
        int n = (int) (secs * Sound.RATE), k = 480; byte[] o = new byte[n * 4]; short[] b = new short[k * 2]; double sum = 0; int top = 0;
        for (int f = 0; f + k <= n; f += k) {
            if (!music && f % (Sound.RATE * 8 / 5) < k) s.play(a[1 + f / (Sound.RATE * 8 / 5)], 1, 0, 1);
            s.render(b, k); for (int i = 0; i < k * 2; i++) { o[(f * 2 + i) * 2] = (byte) b[i]; o[(f * 2 + i) * 2 + 1] = (byte) (b[i] >> 8); sum += (double) b[i] * b[i]; top = Math.max(top, Math.abs(b[i])); }
        }
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(o), new AudioFormat(Sound.RATE, 16, 2, true, false), n), AudioFileFormat.Type.WAVE, new File(a[0]));
        System.out.printf("%s: loudness %.1f dB, peak %.1f dB%n", a[0], 10 * Math.log10(sum / n / 2 / 32768 / 32768), 20 * Math.log10(top / 32768.0));
    }
}
