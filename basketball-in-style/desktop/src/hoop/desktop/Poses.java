package hoop.desktop;

import hoop.M;
import hoop.gfx.*;

/** Draws one recorded movement in many moments and from many sides: Poses out.png clip [cut] */
public final class Poses {
    public static void main(String[] a) {
        Desk.files();
        DesktopGl gl = new DesktopGl(1800, 1200);
        Letters.load();
        Clip.load();
        Paper p = new Paper(gl);
        p.size(1800, 1200);
        Figure f = new Figure(p);
        Eye e = new Eye();
        e.fov = 30;
        e.aim(0, 3.2f, 17, 0, 1.6f, 0);
        e.ready(1800, 1200);
        p.begin(0xF3E3C3);
        Clip c = Clip.get(a[1]);
        float[][][] w = new float[3][7][];
        Look[] l = new Look[7];
        for (int i = 0; i < 7; i++) {
            l[i] = new Look();
            l[i].cut = a.length > 2 ? Integer.parseInt(a[2]) : i;
            l[i].skin = new int[]{0xB4693F, 0x6B3A2A, 0xE0A070, 0x8A4B2E, 0xC9845A, 0x4E2A24, 0xEBB88C}[i];
            l[i].shirt = new int[]{0xE2402F, 0x1F8A5B, 0xF2B21B, 0x2347A8, 0xE86A9A, 0xF6EBD6, 0x241A32}[i];
            l[i].trim = new int[]{0xF6EBD6, 0xF2B21B, 0x2347A8, 0xF08A24, 0x241A32, 0xE2402F, 0x7FC6C0}[i];
            l[i].shorts = new int[]{0x2347A8, 0x241A32, 0xE2402F, 0xF6EBD6, 0x1F8A5B, 0xE2402F, 0xF2B21B}[i];
            l[i].print = i;
            l[i].beard = i % 3 == 1 ? 1 + i % 2 : 0;
            l[i].number = 7 + i * 3;
            l[i].band = i % 3 == 0 ? 0xF2B21B : 0;
            l[i].socks = 1 + i % 2;
        }
        float[] q = new float[Clip.N];
        for (int r = 0; r < 3; r++)
            for (int i = 0; i < 7; i++) {
                java.util.Arrays.fill(q, 0);
                c.add(q, c.seconds() * (r * 7 + i) / 21f, 1);
                float yaw = i * 2 * M.PI / 7 + r * .5f, fx = M.sin(yaw), fz = M.cos(yaw), x = (i - 3) * 1.75f, z = (r - 1) * 3.1f;
                w[r][i] = new float[Clip.N];
                for (int k = 0; k < Clip.N; k += 3) {
                    w[r][i][k] = x + fz * q[k] + fx * q[k + 2];
                    w[r][i][k + 1] = q[k + 1];
                    w[r][i][k + 2] = z - fx * q[k] + fz * q[k + 2];
                }
            }
        p.shadows();
        for (int r = 0; r < 3; r++) for (int i = 0; i < 7; i++) f.shadow(e, w[r][i], l[i], .45f, -.35f);
        p.shadowsDone();
        p.floor(true);
        Cut s = Cut.sheet(26, 14, .2f, 3);
        if (p.stand(s, e, 0, 0, -2, 1, 0, 0, 0, 0, -1, 5)) p.lay(s, 0xE88B4A, 1);
        p.floor(false);
        Figure.Mood m = new Figure.Mood();
        for (int r = 0; r < 3; r++) for (int i = 0; i < 7; i++) {
            m.mouth = r == 0 ? 1 : r == 1 ? 0 : -1;
            m.open = r == 0 ? .8f : 0;
            f.draw(e, w[r][i], l[i], m, 0, 0);
        }
        p.flush();
        System.out.println("corners " + p.corners);
        Desk.save(gl.image(), a[0]);
    }
}
