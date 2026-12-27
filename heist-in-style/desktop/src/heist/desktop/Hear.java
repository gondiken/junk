package heist.desktop;

import heist.audio.Sound;
import java.io.*;

/** Records the game's sound as it would be heard and tells how loud it is: Hear out.wav. A menu, a plan, the gang on its way, a job done, a story card, with what happens in between. */
public final class Hear {
    public static void main(String[] a) throws Exception {
        Sound s = new Sound(); s.load(Desk.FILES); s.on(true, true); s.quiet(false); ByteArrayOutputStream o = new ByteArrayOutputStream(); short[] b = new short[960]; String[] name = {"menu", "plan", "film", "story", "won"}; int[][] at = {{206, 205}, {200, 1, 2, 3, 4, 201, 202, 8, 11, 15}, {203, 209, 209, 4, 12, 14, 6, 7, 5, 21, 18, 20, 16, 13}, {205, 205}, {204}};
        for (int k : new int[]{0, 1, 2, 4, 3}) { s.scene(k, 1); int n = k == 4 ? 600 : 1500, e = 0; double q = 0; int most = 0, clip = 0; for (int i = 0; i < n; i++) { if (i > 300 && i % 80 == 0 || k == 4 && i == 2) { if (e < at[k].length) s.event(at[k][e++], .3f); } s.render(b, 480); Thread.sleep(1); for (short v : b) { q += v * (double) v; most = Math.max(most, Math.abs(v)); if (Math.abs(v) > 32700) clip++; o.write(v & 255); o.write(v >> 8); } } System.out.printf("%s loud %.3f most %.2f clipped %d%n", name[k], Math.sqrt(q / n / 960) / 32768, most / 32768.0, clip); }
        byte[] d = o.toByteArray(); javax.sound.sampled.AudioFormat f = new javax.sound.sampled.AudioFormat(Sound.RATE, 16, 2, true, false); javax.sound.sampled.AudioSystem.write(new javax.sound.sampled.AudioInputStream(new ByteArrayInputStream(d), f, d.length / 4), javax.sound.sampled.AudioFileFormat.Type.WAVE, new File(a[0]));
    }
}
