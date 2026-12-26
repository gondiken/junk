package gh.desktop;

import gh.audio.Sound;
import java.io.*;

/** Writes what a minute of play and the music of a hall sound like: Listen out.raw hall music(0/1) */
public final class Listen {
    public static void main(String[] a) throws Exception {
        Sound s = new Sound();
        Desk d = new Desk();
        for (int i = 0; i < Sound.FILES.length; i++) s.recording(i, d.file("sounds/" + Sound.FILES[i] + ".wav"));
        s.hall = Integer.parseInt(a[1]);
        boolean m = a[2].equals("1");
        s.on(true, m);
        s.inPlay = !m;
        short[] b = new short[192 * 2];
        DataOutputStream o = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(a[0])));
        int frames = (m ? 40 : 20) * 250;
        for (int i = 0; i < frames; i++) {
            float t = i / 250f;
            if (!m) {
                if (i == 250) s.play(Sound.LET_GO, .55f, 0, 1);
                float v = t < 1 ? 0 : (float) Math.pow(Math.max(0, 1 - (t - 1) / 9), .667) * 2.2f;
                s.slide(v, t > 5 && t < 8 ? 0.9f : 0);
                if (i == 12 * 250) s.play(Sound.CLACK_HARD, .9f, 0, 1);
                if (i == 13 * 250) s.play(Sound.CLACK, .6f, 0, 1);
                if (i == 14 * 250) s.play(Sound.CLACK_SOFT, .3f, 0, 1);
                if (i == 15 * 250) s.play(Sound.WIN, .9f, 0, 1);
            }
            s.render(b, 192);
            for (short v : b) { o.writeByte(v & 255); o.writeByte(v >> 8); }
        }
        o.close();
    }
}
