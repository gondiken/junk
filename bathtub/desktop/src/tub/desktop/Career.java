package tub.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import tub.audio.Sound;
import tub.game.App;

/**
 * Plays the whole game through its own buttons, from an empty save to some nights after the end: Career WIDTH HEIGHT FROM TO [pictures folder]
 * FROM is the number of nights already solved. Halfway through, the app is closed and opened again.
 */
public final class Career {
    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[0]), h = Integer.parseInt(a[1]), from = Integer.parseInt(a[2]), to = Integer.parseInt(a[3]);
        String out = a.length > 4 ? a[4] : null;
        Tour.blind = out == null;
        Tour.make(w, h, from == 0 ? null : save(from));
        Set<String> seen = new HashSet<String>();
        int steps = 0, pages = 0, slips = 0;
        boolean again = false;
        while (app().saved().next(43) + app().saved().extra < to) {
            if (++steps > 4000) throw new Exception("Stuck on screen " + app().screen() + ", night " + app().nightNow());
            Tour.run(0.6f);
            int s = app().screen();
            if (s == App.TITLE) { if (app().button("play") != null) Tour.press("play"); }
            else if (s == App.STORY) {
                Tour.run(2.5f);
                if (s == app().screen()) { shot(out, "story" + pages++); Tour.tap(w * 0.6f, h * 0.6f); }
            } else if (s == App.CAUGHT) {
                Tour.run(2);
                if (app().nightNow() % 6 == 0 || app().nightNow() > 41) shot(out, "caught" + (app().nightNow() + app().saved().extra));
                if (app().button("on") != null) Tour.press("on");
                if (!again && app().nightNow() >= (from + to) / 2) { again = true; app().away(); Tour.make(w, h, ((Box) app().box).saved); }
            } else if (s == App.PLAY && app().noteUp()) {
                Tour.run(1);
                shot(out, "slip" + slips++);
                Tour.tap(w * 0.5f, h * 0.5f);
            } else if (s == App.PLAY && app().play().phase() == 0) {
                if (!seen.add(app().nightNow() + " " + app().saved().extra)) throw new Exception("Night " + (app().nightNow() + 1) + " was not solved by its own answer");
                System.out.print(app().nightNow() + 1 + " "); System.out.flush();
                Tour.answer();
                Tour.run(0.3f);
                Tour.press("moon");
            }
        }
        System.out.println("From " + from + " to " + to + ": " + seen.size() + " nights, " + pages + " pages, " + slips + " notes, stars " + app().saved().stars());
        System.exit(0);
    }
    private static App app() { return Tour.app; }
    private static String save(int n) {
        String s = Tour.done(n);
        String[] l = s.split("\n");
        l[1] = "1 1 1 " + pagesBefore(n) + " " + 0 + " 0 0";
        return String.join("\n", l) + "\n";
    }
    private static int pagesBefore(int n) {
        int k = 0;
        for (String l : new String(new Box(null).asset("story.txt")).split("\n")) if (!l.trim().isEmpty() && !l.startsWith("#") && Integer.parseInt(l.split("\\|")[0].trim()) <= n) k++;
        return k;
    }
    private static void shot(String out, String name) throws Exception {
        if (out == null) return;
        BufferedImage s = Tour.gl.image(), m = new BufferedImage(s.getWidth() / 2, s.getHeight() / 2, BufferedImage.TYPE_INT_RGB);
        m.createGraphics().drawImage(s.getScaledInstance(m.getWidth(), m.getHeight(), java.awt.Image.SCALE_AREA_AVERAGING), 0, 0, null);
        ImageIO.write(m, "png", new File(out, name + ".png"));
    }
}
