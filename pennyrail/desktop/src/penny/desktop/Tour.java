package penny.desktop;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Takes pictures of the running game side by side: ./run.sh Tour out.png 540 1170 words...
 * save=done|half|WLtext, wait=seconds, tap=x,y (parts of the screen), hold=x,y,seconds, swipe=x0,x1, shot, raw=left,top, back, at=world,layout.
 */
final class Tour {
    public static void main(String[] a) throws Exception {
        System.loadLibrary("glshim");
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        DesktopGl.init(w * 2, h * 2);
        Desk d = new Desk();
        int from = 3;
        if (a.length > 3 && a[3].startsWith("save=")) {
            d.saved = save(a[3].substring(5));
            from++;
        }
        penny.game.App app = d.open(w * 2, h * 2);
        List<BufferedImage> shots = new ArrayList<BufferedImage>();
        for (int i = from; i < a.length; i++) {
            String[] k = a[i].split("=");
            String[] v = k.length > 1 ? k[1].split(",") : new String[0];
            if (k[0].equals("wait")) d.run(Float.parseFloat(v[0]));
            else if (k[0].equals("tap")) d.tap(Float.parseFloat(v[0]) * w * 2, Float.parseFloat(v[1]) * h * 2);
            else if (k[0].equals("hold")) {
                app.touch(0, 7, Float.parseFloat(v[0]) * w * 2, Float.parseFloat(v[1]) * h * 2);
                d.run(Float.parseFloat(v[2]));
                if (v.length < 4) app.touch(2, 7, Float.parseFloat(v[0]) * w * 2, Float.parseFloat(v[1]) * h * 2);
            } else if (k[0].equals("swipe")) {
                app.touch(0, 3, Float.parseFloat(v[0]) * w * 2, h);
                d.run(.05f);
                app.touch(1, 3, Float.parseFloat(v[1]) * w * 2, h);
                app.touch(2, 3, Float.parseFloat(v[1]) * w * 2, h);
            } else if (k[0].equals("back")) app.back();
            else if (k[0].equals("shot")) {
                app.frame(1 / 60f);
                shots.add(Files.shot(w * 2, h * 2));
            } else if (k[0].equals("raw")) {
                // Every pixel as a phone without smoothing would show it.
                app.frame(1 / 60f);
                shots.add(Files.raw(w * 2, h * 2, Integer.parseInt(v[0]), Integer.parseInt(v[1]), w, h));
            }
        }
        BufferedImage o = new BufferedImage(w * shots.size(), h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        for (int i = 0; i < shots.size(); i++) g.drawImage(shots.get(i), i * w, 0, null);
        ImageIO.write(o, "png", new File(a[0]));
    }

    /** "all", or how many layouts are done, then the world and layout to stand at: 20,2,3 */
    static String save(String s) {
        String[] t = s.split(",");
        int n = Integer.parseInt(t[0]);
        StringBuilder b = new StringBuilder("done ");
        for (int i = 0; i < 64; i++) b.append(i >= n ? '0' : i % 3 == 1 ? '1' : '2');
        b.append("\nbest 12 0 0 0 0 0 0 0\ntoys ").append(t.length > 3 ? t[3] : "0").append(' ').append(t.length > 4 ? t[4] : "0").append(' ').append(t.length > 5 ? t[5] : "0");
        return b + "\nsound 0\nat " + t[1] + " " + t[2] + "\n";
    }
}
