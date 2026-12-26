package bone.desktop;

import bone.game.*;
import bone.gfx.*;
import bone.sim.*;
import java.io.File;
import javax.imageio.ImageIO;

/** The launcher icon, taken from the game's own king: Icon out.png size */
public final class Icon {
    public static void main(String[] a) throws Exception {
        Desk.assets();
        int n = Integer.parseInt(a[1]);
        DesktopGl gl = new DesktopGl(n, n);
        World v = new World(gl);
        v.size(n, n);
        Rink r = new Rink(8.2f, 17.5f, 0.2f, 1, 0, 0, new float[0][], new float[0][]);
        v.set(r, new Light(-0.60f, 0.55f, 0xFFDCA8, 2.7f, 0x9CC4DA, 0.80f, 0x4A7480, 0.45f, 0x0B3A42, 1.0f, 0x0F3A44, 0x0F3A44, 0x175260, 0x0B2A33, 0, "mill.png"));
        v.lines = 0;
        Actor k = new Actor("king", new Coat("icon", 0xB8402E, 0xE8D5AE, 0x9A6A38));
        k.fine = true;
        k.x = -0.28f;
        k.z = 6;
        k.face = 0.30f;
        k.headTurn = -0.16f;
        v.actors.add(k);
        k.armLift = a.length > 5 ? Float.parseFloat(a[5]) : 0;
        k.armTurn = a.length > 6 ? Float.parseFloat(a[6]) : 0;
        Actor q = new Actor("thing.puck", new Coat("icon puck", 0, 0, 0).gilt(0xF0962A));
        q.fine = true;
        q.scale = a.length > 7 ? Float.parseFloat(a[7]) : 0.2f;
        q.x = 0.80f;
        q.y = 0.10f;
        q.z = 6.95f;
        q.tiltX = 0.25f;
        q.glow[0] = 1;
        q.glow[1] = 0.6f;
        q.glow[2] = 0.15f;
        q.glow[3] = 0.35f;
        v.actors.add(q);
        v.camX = 0.15f;
        v.camY = Float.parseFloat(a[2]);
        v.camZ = 6 + Float.parseFloat(a[3]);
        v.pitch = Float.parseFloat(a[4]);
        v.tan = 0.30f;
        v.draw();
        ImageIO.write(gl.image(), "png", new File(a[0]));
    }
}
