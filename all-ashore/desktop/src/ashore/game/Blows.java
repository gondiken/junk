package ashore.game;

import ashore.gfx.*;
import ashore.sim.*;

/** When the big frames in two colours come while a robot plays: Blows from to. Prints the seconds of each for every stretch. */
public final class Blows {
    public static void main(String[] q) throws Exception {
        final ashore.gfx.Files f = ashore.desktop.Zoo.files(); ashore.desktop.DesktopGl g = new ashore.desktop.DesktopGl(90, 190); App a = new App(new Platform() { public byte[] file(String n) { return f.file(n); } public String load() { return null; } public void save(String t) { } public void tick(float s) { } public void exit() { } }); a.resized(90, 190); a.created(g); a.resized(90, 190);
        for (int n = Integer.parseInt(q[0]); n <= Integer.parseInt(q[1]); n++) { a.stretch = -1; a.play(n); while (a.busy()) { a.dry(true); a.frame(1 / 60f, 0); } StringBuilder o = new StringBuilder(); int c = 0, i = 0; boolean was = false; Bot b = new Bot(a.world, .12f, 4, 1); World w = a.world; for (; i < 60 * 240 && !a.world.won; i++) { if (a.world != w) { w = a.world; b = new Bot(w, .12f, 4, 1); } b.step(); a.dry(true); a.frame(1 / 60f, 0); boolean on = a.pt.duo == 3; if (on && !was) { c++; o.append(' ').append(i / 60); } was = on; } System.out.println(n + ": " + c + " in " + i / 60 + " s:" + o); }
        System.exit(0);
    }
}
