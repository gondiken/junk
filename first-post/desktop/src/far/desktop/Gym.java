package far.desktop;

import far.gfx.*;
import far.sim.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

/** One body going through its paces, for looking at movement on its own. Usage: Gym out.png what cols count every island [side|front|back|hand|hand2|hand3|elbow|elbow2|elbow3] */
final class Gym {
    public static void main(String[] a) throws Exception {
        int cols = Integer.parseInt(a[2]), count = Integer.parseInt(a[3]), every = Integer.parseInt(a[4]), w = 300, h = 380;
        String what = a[1], view = a.length > 6 ? a[6] : "side";
        DesktopGl gl = new DesktopGl(w, h);
        World o = new World(gl, new Shaders(gl), new Ui.Font(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("assets/font.bin"))));
        o.ballLook(0, 0xFFFBF0, 0x1E3444, 0);
        o.island(new Island(Integer.parseInt(a[5])));
        Look l = new Look(0xCF9468, 0x4A2F22, Look.SHORT, 0xD9483B, 0xFFF6E3, Look.BAND, 0x22385A, 0xFFF6E3, 0x3A2F33, 0xF1E4C8).number(10).who(13, false);
        Track t = new Track();
        List<Act> acts = new ArrayList<Act>();
        Man m = new Man();
        m.x = 0; m.z = 20; m.face = 0;
        float kx = 0, kz = 0, ky = Ball.R;
        int hit = 80;
        // k:how:foot:at:goes:body:power:height, angles in degrees: one touch with one part of one foot.
        String[] part = what.startsWith("k:") ? what.split(":") : null;
        float goes = part == null ? 0 : Float.parseFloat(part[4]) * 0.017453f, body = part == null ? 0 : Float.parseFloat(part[5]) * 0.017453f;
        for (int i = 0; i < 260; i++) {
            if (what.equals("run")) m.legs(0, i < 30 ? 0 : i < 150 ? -7 : 0);
            else if (what.equals("walk")) m.legs(0, i < 30 ? 0 : i < 150 ? -1.5f : 0);
            else if (what.equals("back")) { m.mood = Man.ALERT; m.legs(0, i < 30 ? 0 : i < 150 ? 2.5f : 0); }
            else if (what.equals("shuffle")) { m.mood = Man.ALERT; m.legs(i < 30 ? 0 : i < 90 ? 3f : i < 160 ? -3 : 0, 0); }
            else if (what.equals("turn")) { m.legs(i < 90 ? 0 : 5, i < 30 ? 0 : i < 90 ? -5 : 0); m.face += (Math.atan2(m.vx, -m.vz + 0.3) - m.face) * 0.12f; }
            else if (what.startsWith("mood")) m.mood = Integer.parseInt(what.substring(4));
            else { m.legs(0, i < hit ? -4.3f : -2.2f); if (i == 0) m.vz = -4.3f; if (i == hit) { kx = m.x; kz = m.z; } if (part != null && i > hit - 20 && i < hit + 20) m.face += (body - m.face) * 0.15f; }
            t.add(m);
        }
        float pw = 1;
        if (what.equals("shot")) acts.add(new Act(0, Act.KICK, hit, 0.13f, ky, kz - 0.30f, 0, -1, 1, 1));
        if (what.equals("pass")) acts.add(new Act(0, Act.KICK, hit, 0.13f, ky, kz - 0.30f, 0.6f, -0.8f, 0.2f, 1));
        if (what.equals("left")) acts.add(new Act(0, Act.KICK, hit, -0.13f, ky, kz - 0.30f, 0, -1, 0.8f, -1));
        if (what.equals("volley")) acts.add(new Act(0, Act.KICK, hit, 0.3f, ky = 0.7f, kz - 0.30f, 0, -1, 0.9f, 1));
        if (what.equals("head")) acts.add(new Act(0, Act.HEAD, hit, 0, ky = 2.05f, kz - 0.12f, 0.6f, -0.8f, 0.6f, 0));
        if (what.equals("trap")) acts.add(new Act(0, Act.TRAP, hit, 0.05f, ky = 0.25f, kz - 0.35f, 0, -1, 0.6f, 0));
        if (what.equals("nudge")) for (int k = 30; k < 200; k += 38) acts.add(new Act(0, Act.NUDGE, k, t.x(k) + 0.05f, ky, t.z(k) - 0.45f, 0, -1, 0.6f, 0));
        if (what.equals("chest")) acts.add(new Act(0, Act.CHEST, hit, 0, ky = 1.3f, kz - 0.2f, 0, -1, 0.6f, 0));
        if (what.equals("slide")) acts.add(new Act(0, Act.SLIDE, hit, 0.05f, ky, kz - 0.9f, 0, -1, 0.6f, 1));
        if (what.equals("block")) acts.add(new Act(0, Act.BLOCK, hit, 0.35f, ky = 0.3f, kz - 0.35f, 0, -1, 0.6f, 1));
        // t:from:height:habit: taking a ball that comes from that way. n:way: a touch at a run, that way.
        if (what.startsWith("t:") || what.startsWith("n:")) {
            String[] q = what.split(":");
            float w1 = Float.parseFloat(q[1]) * 0.017453f;
            boolean take = q[0].equals("t");
            ky = take ? Float.parseFloat(q[2]) : ky;
            Act c = new Act(0, take ? Act.TRAP : Act.NUDGE, hit, kx + 0.05f, ky, kz - 0.38f, take ? 0 : (float) Math.sin(w1), take ? -1 : -(float) Math.cos(w1), 0.6f, 0);
            if (take) { c.touch = new Touch(); c.touch.foot = 0; c.touch.face = w1; c.touch.hard = Float.parseFloat(q[3]); }
            acts.add(c);
        }
        if (part != null) {
            Touch u = new Touch();
            u.how = Integer.parseInt(part[1]); u.foot = Integer.parseInt(part[2]); u.at = Float.parseFloat(part[3]); u.face = body;
            ky = Float.parseFloat(part[7]);
            float bx = (float) Math.sin(body), bz = -(float) Math.cos(body);
            Act c = new Act(0, Act.KICK, hit, kx + bx * 0.30f - bz * u.foot * 0.13f, ky, kz + bz * 0.30f + bx * u.foot * 0.13f, (float) Math.sin(goes), -(float) Math.cos(goes), Float.parseFloat(part[6]), u.foot);
            c.touch = u; acts.add(c);
        }
        // over:height and scorpion:height, lying in the air.
        if (what.startsWith("over:") || what.startsWith("scorpion:")) {
            boolean over = what.startsWith("over");
            Touch u = new Touch();
            u.form = over ? Touch.OVERHEAD : Touch.SCORPION; u.face = 0; ky = Float.parseFloat(what.split(":")[1]);
            Act c = new Act(0, Act.KICK, hit, kx, ky, kz + (over ? -0.06f : 0.38f), 0, over ? 1 : -1, 1, 1);
            c.touch = u; acts.add(c);
        }
        Motion q = new Motion(Body.of(l.her), 1.03f, 3);
        BufferedImage all = new BufferedImage(w * cols, h * ((count + cols - 1) / cols), BufferedImage.TYPE_INT_RGB);
        boolean ball = !acts.isEmpty();
        int first = a.length > 7 ? Integer.parseInt(a[7]) : ball ? hit - 20 : 24;
        for (int i = 0, n = 0; n < count && i < 260; i++) {
            o.begin(1 / 60f);
            float bx = ball ? acts.get(0).x : 0, bz = ball ? acts.get(0).z : -40;
            if (ball && i < hit && what.startsWith("t:")) { bx += Math.sin(acts.get(0).touch.face) * (hit - i) * 0.1f; bz -= Math.cos(acts.get(0).touch.face) * (hit - i) * 0.1f; }
            if (ball && i > hit && !what.equals("trap") && !what.startsWith("t:")) { bx += acts.get(0).dx * (i - hit) * 0.2f; bz += acts.get(0).dz * (i - hit) * 0.2f; }
            q.step(t, i, acts, 0, bx, ball ? ky : 1.5f, bz);
            if (i < first || (i - first) % every != 0) continue;
            float x = t.x(i), z = t.z(i);
            o.cam.size(w, h); o.cam.tanV = 0.30f; o.cam.y = 1.35f; o.cam.pitch = -0.05f;
            float far = 4.6f, an = view.equals("side") ? -1.35f : view.equals("front") ? 2.8f : view.equals("back") ? 0.3f : 0.9f;
            if (view.equals("up")) { o.cam.y = 2.9f; o.cam.pitch = -0.42f; far = 4.4f; an = -0.9f; }
            o.cam.x = x + (float) Math.sin(an) * far; o.cam.z = z + (float) Math.cos(an) * far; o.cam.yaw = an;
            if (view.startsWith("hand") || view.startsWith("elbow") || view.startsWith("foot") || view.startsWith("chest")) {
                float[] j = q.joint(view.startsWith("foot") ? Body.FOOT : view.startsWith("chest") ? Body.CHEST : view.startsWith("hand") ? Body.HAND : Body.FARM);
                an = view.endsWith("2") ? 2.6f : view.endsWith("3") ? 0.6f : 1.35f; far = 1.1f; o.cam.tanV = Float.parseFloat(System.getProperty("tan", "0.3"));
                o.cam.x = j[0] + (float) Math.sin(an) * far; o.cam.y = j[1]; o.cam.z = j[2] + (float) Math.cos(an) * far; o.cam.yaw = an; o.cam.pitch = -0.05f;
                if (view.startsWith("foot")) { o.cam.y += 0.32f; o.cam.pitch = -0.32f; }
                if (view.startsWith("chest")) { o.cam.y += 0.12f; o.cam.x += (float) Math.sin(an) * 1.1f; o.cam.z += (float) Math.cos(an) * 1.1f; }
            }
            o.cam.update();
            o.ballAt(bx, ky, bz);
            o.close(true); o.person(q.out, l, x, z, 0, 0);
            o.scenery(); if (ball) o.ballShade(); o.marks(0, 0, 0, false); o.people(); if (ball) o.drawBall();
            all.getRaster().setRect(n % cols * w, n / cols * h, gl.image().getRaster());
            n++;
        }
        javax.imageio.ImageIO.write(all, "png", new File(a[0]));
    }
}
