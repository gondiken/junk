package slip.desktop;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import slip.audio.Sound;
import slip.game.Platform;
import slip.game.Run;
import slip.gfx.Outfit;
import slip.sim.U;

/** Skis one race and writes what would be heard: race number, music 0/1, effects 0/1, file. */
public final class Listen {
    public static void main(String[] a) throws Exception {
        Files.use();
        Sound s = new Sound();
        s.musicOn = a[1].equals("1");
        s.soundOn = a[2].equals("1");
        Platform p = new Platform() {
            public String load() { return null; }
            public void save(String t) { }
            public void tick(float x) { }
            public void exit() { }
        };
        int id = Integer.parseInt(a[0]);
        Run r = new Run(id, 1, new Outfit(), 1, null, s, p);
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        int n = 32000 / 60;
        short[] b = new short[n * 2];
        float x = 0;
        for (int i = 0; i < 60 * 80 && r.after < 6; i++) {
            if (i == 90) r.go();
            x += (Hand.see(r, 0.2f) - x) * 0.2f;
            r.held = r.going;
            r.aim = U.clamp(x, -1, 1);
            if (r.going && Hand.works(r, 0.95f) && i % 6 == 0) r.tap();
            r.step(1 / 60f);
            s.music(!r.going ? 2 : r.mountain() == 1 || r.mountain() == 5 ? 1 : 0);
            s.lively(!r.going ? 1 : r.music());
            s.render(b, n);
            ByteBuffer q = ByteBuffer.allocate(b.length * 2).order(ByteOrder.LITTLE_ENDIAN);
            for (short v : b) q.putShort(v);
            o.write(q.array());
        }
        javax.sound.sampled.AudioFormat f = new javax.sound.sampled.AudioFormat(32000, 16, 2, true, false);
        byte[] d = o.toByteArray();
        javax.sound.sampled.AudioSystem.write(new javax.sound.sampled.AudioInputStream(new java.io.ByteArrayInputStream(d), f, d.length / 4), javax.sound.sampled.AudioFileFormat.Type.WAVE, new File(a[3]));
        System.exit(0);
    }
}
