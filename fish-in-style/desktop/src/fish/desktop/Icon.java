package fish.desktop;

import fish.gfx.*;
import fish.sim.*;
import java.io.File;
import javax.imageio.ImageIO;

/** Prints the picture for the launcher: a perch dressed for the occasion. Icon out.png size [share of the picture that is always seen] */
public final class Icon {
    private Icon() { }

    public static void main(String[] a) throws Exception {
        Desk.assets();
        int n = Integer.parseInt(a[1]);
        float seen = a.length > 2 ? Float.parseFloat(a[2]) : 1;
        DesktopGl gl = new DesktopGl(n, n);
        Brush b = new Brush(gl);
        Paper paper = new Paper(gl);
        paper.size(n, n);
        paper.unit = n / 250f * seen;
        paper.rimX = seen < 1 ? -60 : 4;
        paper.rimY = seen < 1 ? -60 : 4;
        // One unit is half of what is seen.
        float z = n * 0.5f * seen;
        b.begin(n, n);
        paper.begin(0.14f);
        b.place(z, n * 0.5f, n * 0.5f);
        b.tone(1, 0.42f);
        b.print("glow", 0, 0.0f, 3.0f, 0.5f, 0.5f, 0, 1);
        b.tone(0.62f, 0.9f);
        for (int i = 0; i < 6; i++) b.plant(i % 2 == 0 ? "plume" : "fern", -1.05f + i * 0.42f, 1.75f, 0.95f + 0.30f * U.abs(i - 2.5f), i % 2 == 0 ? 1 : -1, 0.10f, i);
        b.plain();
        float tilt = -0.20f;
        new Swimmer(b).draw(Kind.PERCH, -0.02f, 0.14f, 1.62f, 1, 1, tilt, 0, 0.8f, 0.55f, 0.05f, 0.10f, 1.22f, 1, 0, 0);
        b.place(z, n * 0.5f, n * 0.5f);
        b.tone(1.05f, 1);
        b.print("hat_top", 0.37f, -0.075f, 0.84f, 0.5f, 0.77f, tilt + 0.02f, 1);
        // The line comes down past the hat to the lip.
        float[] q = new float[3 * 12];
        for (int i = 0; i < 12; i++) {
            float t = i / 11f;
            q[i * 3] = 0.94f - 0.20f * t * t;
            q[i * 3 + 1] = -1.9f + 1.90f * t;
            q[i * 3 + 2] = 0.020f;
        }
        b.tone(1, 1);
        b.strip("stroke", q, 12, 1, 1);
        b.flush();
        paper.show(1, Paper.TINT[0], 1);
        ImageIO.write(gl.image(), "png", new File(a[0]));
    }
}
