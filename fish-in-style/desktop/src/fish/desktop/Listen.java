package fish.desktop;

import java.io.DataOutputStream;
import java.io.FileOutputStream;
import fish.audio.Sound;
import fish.game.*;
import fish.sim.*;

/** Writes what a water sounds like to a wav file: Listen water music(0/1) effects(0/1) out.wav. */
public final class Listen {
    private Listen() { }

    public static void main(String[] a) throws Exception {
        Desk.assets();
        Save v = new Save();
        v.begun = true;
        v.music = a[1].equals("1");
        v.sound = a[2].equals("1");
        final String save = v.text();
        App app = new App(new Platform() {
            public String load() { return save; }
            public void save(String t) { }
            public void tick(float s) { }
            public void exit() { }
        });
        app.created(new DesktopGl(90, 200));
        app.insets(6, 4);
        app.resized(90, 200);
        app.start(Integer.parseInt(a[0]) - 1);
        int per = Sound.RATE / 60, most = 200 * 60, n = 0;
        short[] all = new short[most * per * 2], part = new short[per * 2];
        Robot mind = new Robot(Robot.GOOD, 1);
        float after = 0;
        for (; n < most && after < 5; n++) {
            if (app.at == App.WATER) mind.play(app.pond, 1 / 60f);
            else if (app.at == App.PRINT) app.back();
            else after += 1 / 60f;
            app.frame(1 / 60f);
            app.sound.render(part, per);
            System.arraycopy(part, 0, all, n * per * 2, per * 2);
        }
        int len = n * per * 4;
        java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(44 + len).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + len).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 2).putInt(Sound.RATE).putInt(Sound.RATE * 4)
            .putShort((short) 4).putShort((short) 16).put("data".getBytes()).putInt(len);
        for (int i = 0; i < n * per * 2; i++) b.putShort(all[i]);
        try (DataOutputStream o = new DataOutputStream(new FileOutputStream(a[3]))) { o.write(b.array()); }
        System.out.println(n / 60 + " s written");
    }
}
