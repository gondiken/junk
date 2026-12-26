package knot.desktop;

import java.util.*;
import knot.game.*;
import knot.gfx.*;
import knot.sim.*;

/** Quick checks of the rules around play: prizes, saving, damaged saves, opening of worlds, courses. */
public final class Check {
    private static int bad;

    private static void ok(boolean b, String what) {
        if (!b) { bad++; System.out.println("FAILED: " + what); }
    }

    /** Recorded movements: soles on the ground and never below it, standing feet do not slide, nothing jumps, both hands reach the club. */
    private static void motion() {
        Pose.Clip[] clips = Pose.read(new Desk().asset("moves.bin"));
        ok(clips.length == Pose.UPSET + 1, "number of movements");
        float[] p = new float[Pose.N], q = new float[Pose.N], head = new float[3], was = new float[3];
        Figure.Stand st = new Figure.Stand();
        for (int c = 0; c < clips.length; c++) {
            Pose.Clip m = clips[c];
            float step = m.fps / 60, slide = 0, low = 9, jump = 0, reach = 0;
            for (float f = 0; f < m.n - 2; f += step) {
                System.arraycopy(p, 0, q, 0, Pose.N);
                m.at(p, f, false);
                for (int i = 0; i < 6; i += 3) {
                    low = Math.min(low, p[Pose.FOOT + i + 1]);
                    if (f > 0 && c != Pose.WALK && p[Pose.FOOT + i + 1] < 0.0535f && q[Pose.FOOT + i + 1] < 0.0535f) slide = Math.max(slide, (float) Math.hypot(p[Pose.FOOT + i] - q[Pose.FOOT + i], p[Pose.FOOT + i + 2] - q[Pose.FOOT + i + 2]));
                }
                st.set(p, 0, 0, 0, 0, 1, c < 2 ? 1 : 0, 0, 0, false);
                st.head(head, 0, 0.8f, 0);
                if (f > 0) jump = Math.max(jump, (float) Math.sqrt(Math.pow(head[0] - was[0], 2) + Math.pow(head[1] - was[1], 2) + Math.pow(head[2] - was[2], 2)));
                System.arraycopy(head, 0, was, 0, 3);
                if (c < 2) reach = Math.max(reach, Math.abs(st.grip[0]) + Math.abs(st.grip[2]));
            }
            ok(low > (c == Pose.WALK ? 0.035f : 0.05f) && slide < 0.012f && jump < 0.035f && reach < 1, "movement " + c + ": lowest ankle " + low + ", slide " + slide + ", jump " + jump + ", reach " + reach);
        }
    }

    public static void main(String[] a) {
        // Every piece but the three first ones is given by exactly one match, and no match gives nothing.
        Set<Integer> given = new TreeSet<Integer>();
        for (int m = 0; m < Rival.MATCHES; m++) ok(given.add(Gear.prize(m)) && Gear.prize(m) % 100 != 0 && Gear.piece(Gear.prize(m)) != null, "prize of match " + m);
        int pieces = 0;
        for (Gear.Piece[] k : Gear.ALL) pieces += k.length - 1;
        ok(pieces == given.size(), pieces + " pieces, " + given.size() + " given");
        for (int m = 1; m < Rival.MATCHES; m++) ok(Rival.aim(m, 1) < Rival.aim(m - 1, 1) && Rival.power(m, 1) < Rival.power(m - 1, 1), "rivals get better at " + m);

        // What is saved comes back the same.
        Save s = new Save();
        for (int m = 0; m < 9; m += 2) s.won[m] = true;
        s.best[13] = 4; s.wear[0] = 1; s.marks[1] = 2; s.match = 5; s.hole = 2; s.mine = 3; s.theirs = 1; s.level = 2; s.music = false; s.tries = 7;
        Save t = new Save();
        t.read(s.write());
        ok(t.write().equals(s.write()), "saving and reading back");
        ok(t.match == 5 && t.best[13] == 4 && t.wear[0] == 1 && !t.music, "saved values");

        // Any cut or damaged save still opens, with nothing worn that was not won.
        Random r = new Random(3);
        String whole = s.write();
        for (int i = 0; i < 4000; i++) {
            StringBuilder b = new StringBuilder(whole.substring(0, r.nextInt(whole.length() + 1)));
            for (int k = r.nextInt(6); k > 0 && b.length() > 0; k--) b.setCharAt(r.nextInt(b.length()), (char) (32 + r.nextInt(95)));
            Save d = new Save();
            d.read(b.toString());
            for (int k = 0; k < 3; k++) ok(d.has(k, d.wear[k]), "worn piece after damage");
            ok(d.match >= -1 && d.match < Rival.MATCHES && d.level >= 0 && d.level < 3, "match after damage");
            for (int v : d.marks) ok(v >= 0 && v <= 3, "marks after damage: " + b);
            for (int v : d.best) ok(v >= 0, "best after damage");
        }

        // Losing never closes the road: there is always a next match in an open world, and two wins open the next world.
        Save n = new Save();
        for (int w = 0; w < 8; w++) {
            ok(n.open(w) && (w == 7 || !n.open(w + 1)) && n.next() / 4 == w, "world " + w + " opens");
            n.won[w * 4 + 1] = n.won[w * 4 + 2] = true;
            if (w < 7) { ok(n.open(w + 1), "two wins open " + (w + 1)); n.won[w * 4] = n.won[w * 4 + 3] = true; }
        }

        // Tee and cup are on firm, fair ground.
        for (int w = 0; w < 8; w++) for (int i = 0; i < 6; i++) {
            Hole h = Courses.make(w, i);
            float d = (float) Math.hypot(h.teeX - h.cupX, h.teeZ - h.cupZ), g = 0;
            for (int k = 0; k < 8; k++) g = Math.max(g, Math.abs(h.height(h.cupX + (float) Math.cos(k * 0.785) , h.cupZ + (float) Math.sin(k * 0.785)) - h.cupY));
            ok(d > 60 && d < 600 && g < 0.12f && h.par >= 3 && h.par <= 5, "hole " + w + "." + (i + 1) + " length " + d + " slope at the cup " + g + " par " + h.par);
        }
        motion();
        System.out.println(bad == 0 ? "All checks passed." : bad + " failed.");
        System.exit(bad == 0 ? 0 : 1);
    }
}
