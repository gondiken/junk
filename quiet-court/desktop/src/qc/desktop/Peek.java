package qc.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import qc.gfx.*;
import qc.sim.*;

/** Renders each venue and a sheet of strokes for a visual check. */
public final class Peek {
    public static void main(String[] a) throws Exception {
        int w = 540, h = 1170;
        DesktopGl gl = new DesktopGl(w, h);
        Shaders s = new Shaders(gl);
        World wd = new World(gl, s, new Ui.Font(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("assets/font.bin"))));
        Camera c = wd.cam;
        c.size(w, h);
        Look l1 = new Look(0xE8B48E, 0x5A3A28, Look.TAIL, 0xF4F1E8, 0x3F7F86, 0xE98F6B, true, 1);
        Look l2 = new Look(0x9A6644, 0x2A2022, Look.CURLY, 0x7FA7C9, 0x34405C, 0xF0C060, false, 1.08f);
        wd.near = new Figure(l1, 1);
        wd.far = new Figure(l2, 1);
        if (a[0].equals("venues")) {
            BufferedImage out = new BufferedImage(w * 4, h * 2, BufferedImage.TYPE_INT_RGB);
            for (int i = 0; i < 8; i++) {
                wd.setVenue(Venue.ALL[i]);
                Athlete p = new Athlete(1, 1, new Stats(.5f, .5f, .5f, .5f, .5f, .5f)), q = new Athlete(-1, 1, p.stats);
                p.x = 1; p.z = 12.6f; q.x = -1; q.z = -12.4f;
                wd.near.lookX = 0; wd.near.lookY = 2; wd.near.lookZ = -3;
                wd.far.lookX = 0; wd.far.lookY = 2; wd.far.lookZ = 3;
                wd.near.pose(p, 0, 0.016f, 0);
                wd.far.pose(q, (float) Math.PI, 0.016f, 0);
                cam(c);
                Ball b = new Ball();
                b.x = 0; b.y = 2; b.z = -2;
                wd.begin();
                wd.draw(b, 0, 0.016f);
                out.getGraphics().drawImage(gl.image(), (i % 4) * w, i / 4 * h, null);
                System.out.println(Venue.ALL[i].name + " triangles " + wd.triangles());
            }
            ImageIO.write(out, "png", new File(a[1]));
        } else if (a[0].equals("faces")) {
            // Close views of rivals, front and back
            int cw = 360, ch = 640, n = 6, at = a.length > 2 ? Integer.parseInt(a[2]) : 0;
            BufferedImage out = new BufferedImage(cw * n, ch * 2, BufferedImage.TYPE_INT_RGB);
            wd.setVenue(Venue.ALL[a.length > 3 ? Integer.parseInt(a[3]) : 0]);
            wd.far = null;
            wd.portrait = a.length <= 4;
            for (int i = 0; i < n * 2; i++) {
                wd.near = new Figure(qc.game.Data.ALL[at + i % n].look, 1);
                wd.near.z = 12;
                boolean close = i < n;
                wd.near.lookY = 1.6f; wd.near.lookZ = 16;
                wd.near.pose(null, close ? 3.3f : 3.6f + i * 0.9f, 0.016f, 0);
                c.x = 0; c.y = close ? 1.55f : 1.2f; c.z = close ? 14.2f : 16.2f; c.yaw = 0; c.pitch = -0.06f; c.tanV = close ? 0.36f : 0.42f;
                wd.begin();
                wd.draw(null, 0, 0.016f);
                out.getGraphics().drawImage(gl.image().getSubimage((w - cw) / 2, (h - ch) / 2, cw, ch), i % n * cw, i / n * ch, null);
            }
            ImageIO.write(out, "png", new File(a[1]));
        } else {
            // Strokes: rows of kinds, columns of time.
            int[] kinds = {0, 1, 5};
            float[] us = {-0.95f, -0.5f, -0.2f, 0f, 0.15f, 0.35f, 0.7f};
            int cw = 300, ch = 330;
            BufferedImage out = new BufferedImage(cw * us.length, ch * kinds.length, BufferedImage.TYPE_INT_RGB);
            wd.setVenue(Venue.ALL[0]);
            wd.far = null;
            int row = -1;
            for (int k : kinds) {
                row++;
                Figure f = wd.near = new Figure(l1, 1);
                Athlete p = new Athlete(1, 1, new Stats(.5f, .5f, .5f, .5f, .5f, .5f));
                p.z = 12;
                p.stroke = k;
                p.stroking = true;
                boolean over = k >= 4;
                p.hitX = over ? 0.18f : (k & 1) == 0 ? 0.74f : -0.74f;
                p.hitY = over ? 2.62f : 1.0f;
                p.hitZ = 12 - 0.4f;
                float wind = k == 5 ? 0.85f : Athlete.WIND, t = -wind;
                f.lookX = 0; f.lookY = 1.5f; f.lookZ = 4;
                for (int i = 0; i < us.length; i++) {
                    float goal = us[i] < 0 ? us[i] * wind : us[i] * Athlete.FOLLOW;
                    while (t < goal) { t = Math.min(goal, t + 0.008f); p.strokeT = t; f.pose(p, 0, 0.008f, 0); }
                    boolean front = a.length > 2;
                    c.x = front ? -1.6f : 1.4f; c.y = 1.8f; c.z = front ? 7.5f : 16.2f; c.yaw = front ? 3.1416f + 0.34f : 0.32f; c.pitch = -0.12f; c.tanV = 0.82f;
                    wd.begin();
                    Ball b = new Ball();
                    b.x = p.hitX; b.y = p.hitY; b.z = p.hitZ;
                    wd.draw(Math.abs(us[i]) < 0.01f ? b : null, 0, 0.016f);
                    out.getGraphics().drawImage(gl.image().getSubimage((w - cw) / 2, h / 2 - ch / 2 - 10, cw, ch), i * cw, row * ch, null);
                }
            }
            ImageIO.write(out, "png", new File(a[1]));
        }
    }

    static void cam(Camera c) {
        c.x = 0.5f; c.y = 9.0f; c.z = 24.6f; c.yaw = 0; c.pitch = -0.372f; c.tanV = 0.55f;
    }
}
