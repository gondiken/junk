package ashore.desktop;

import ashore.game.Props;
import ashore.gfx.*;
import ashore.sim.*;
import java.io.File;
import java.nio.file.Files;

/** Pictures of creatures and places: Zoo out.png beast name  or  Zoo out.png place level z x y */
public final class Zoo {
    public static ashore.gfx.Files files() { return new ashore.gfx.Files() { public byte[] file(String n) { try { return Files.readAllBytes(new File("assets", n).toPath()); } catch (Exception e) { throw new RuntimeException(e); } } }; }
    public static void main(String[] a) throws Exception {
        int w = 480, h = 720; DesktopGl g = new DesktopGl(w, h); Paint pt = new Paint(files()); pt.created(g); pt.size(w, h); Props p = new Props(); float t = 1.7f; pt.time = t;
        pt.look = new Paint.Look().sky(-.5f, .06f, .35f, 1f, 0xfff0b0, 0xffb43a, 0xe8542c, 0xa03a68, 0x4a2468, 0x181c44).sun(-2.2f, .5f, 1.1f).air(0xa04868, .012f);
        if (a[1].equals("beast")) {
            float[] b = new float[42 * 12]; float d = 3, y = .5f; Body o; String n = a[2]; float f = 2.6f;
            if (n.equals("crab")) { Props.crabPose(b, 0, 0, 0, f, 1, 1, 1, .6f, .2f, t); o = p.crab(false); } else if (n.equals("great")) { Props.crabPose(b, 0, 0, 0, f, 3.6f, 1, 1, .7f, 1, t); o = p.crab(true); d = 13; y = 2.6f; }
            else if (n.equals("eel")) { Props.eelPose(b, -1.5f, 1, 2, f, 1, t, .5f); o = p.eel(false); d = 6; } else if (n.equals("bird")) { Props.birdPose(b, 0, 1, 0, f, 0, .2f, 1, .3f, 0, .3f); o = p.bird(false); d = 4; y = 1; } else if (n.equals("ray")) { Props.rayPose(b, 0, 1, 0, .5f, t, 1); o = p.ray(); d = 6; y = 1; }
            else if (n.equals("angler")) { Props.anglerPose(b, 0, 0, 0, f, 1, .7f, t); o = p.angler(false); d = 6; y = 1.2f; } else if (n.equals("octopus")) { Props.octopusPose(b, 0, 0, 0, f, 2.2f, t, 2, 1, 0); o = p.octopus(); d = 15; y = 2.4f; } else if (n.equals("jelly")) { Props.jellyPose(b, 0, 2, 0, 0, t); o = p.jelly(); d = 6; y = 1.2f; }
            else if (n.equals("sea")) { Props.seaPose(b, 0, 0, 0, 1, 0, 0, t, 0); o = p.sea(); d = 24; y = 6; } else if (n.equals("skua")) { Props.birdPose(b, 0, 3, 0, f, .2f, .1f, 3.4f, .4f, 0, .5f); o = p.bird(true); d = 14; y = 3; } else { Props.place(b, 0, 0, 0, 0, .5f, 0, 0, 1); o = n.equals("pot") ? p.pot() : n.equals("urchin") ? p.urchin() : n.equals("harpoon") ? p.harpoon() : n.equals("hook") ? p.hook() : n.startsWith("find") ? p.thing(Level.FIND, Integer.parseInt(n.substring(4))) : n.startsWith("grip") ? p.grip(Integer.parseInt(n.substring(4)), false) : p.thing(Integer.parseInt(n), 0); d = 2; y = .3f; }
            pt.camera(new float[]{0, y + d * .25f, -d}, new float[]{0, y, 0}, .72f, 0); pt.shadows(0, 0, 0, 12); pt.add(o, b, null, 0, y, 0, .08f, 0, 2.4f, .3f, 1, 3);
        } else {
            int n = Integer.parseInt(a[2]); Level l = Levels.make(n); float z = Float.parseFloat(a[3]), x = Float.parseFloat(a[4]), y = Float.parseFloat(a[5]); pt.ground = l.first < 1e8f || l.great > 0; long q = System.nanoTime(); java.util.List<Body> s = p.still(l); int st = 0; for (Body b : s) st += b.nStrokes; System.out.println("built " + (System.nanoTime() - q) / 1000000 + " ms, strokes " + st + " in " + s.size());
            pt.camera(new float[]{x, y + 3.3f, z - 6.6f}, new float[]{x, y + 1.0f, z + 3}, .74f, 0); pt.shadows(x, y, z + 6, 16); for (Body b : s) pt.add(b, 2.2f, true); float[] id = new float[12]; Props.place(id, 0, 0, 0, 0, 0, 0, 0, 1); for (Level.Solid c : l.solids) if (Props.moves(c)) pt.add(p.one(c, l), id, null, c.cx(), c.y0, c.cz(), .02f, 0, 2.2f, 0, 0, 1);
            for (Level.Grip c : l.grips) { float[] b = new float[12]; Props.place(b, 0, c.x, c.y, c.z, 0, 0, 0, 1); if (c.kind != Level.CLEAT) pt.add(p.grip(c.kind, false), b, null, c.x, c.y, c.z, .05f, 0, 2, .3f, 0, 1); } for (Level.Put c : l.things) if (c.kind != Level.MAN) { float[] b = new float[12]; Props.place(b, 0, c.x, c.y, c.z, 0, 0, 0, 1); pt.add(p.thing(c.kind, l.land), b, null, c.x, c.y, c.z, .05f, 0, 2, .3f, 0, 1); }
        }
        long q = System.nanoTime(); pt.frame(); javax.imageio.ImageIO.write(g.image(), "png", new File(a[0])); System.out.println((System.nanoTime() - q) / 1000000 + " ms, strokes " + pt.drawnStrokes + ", triangles " + pt.drawnTris);
    }
}
