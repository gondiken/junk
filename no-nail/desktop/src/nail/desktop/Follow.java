package nail.desktop;
import nail.game.*; import nail.sim.*; import nail.audio.Sound; import java.util.*;
/** Somebody who only ever does what the pointing finger shows, late and not quite there: Follow [battle]. The first battle must be won by everyone who obeys, and never get stuck. */
public final class Follow { public static void main(String[] a) {
    int at = a.length > 0 ? Integer.parseInt(a[0]) : 0, won = 0, lost = 0, stuck = 0; float all = 0, longest = 0; String odd = "";
    for (int hard = 0; hard < 3; hard++) for (int s = 0; s < 40; s++) {
        Random r = new Random(s); float off = s % 4 * 0.35f, late = 0.4f + s % 5 * 1.5f; Story st = new Story(); st.hard = hard; for (int q = 0; q < at; q++) { st.at = q; Levels.skip(st, q); } st.at = at;
        Battle b = new Battle(Levels.get(st), st, null, null, new Sound(), null); float time = 0, wait = late;
        while (b.result == Battle.PLAY && time < 300) {
            time += 1 / 30f; float[] h = b.pointed(); if (h == null) wait = late; else if ((wait -= 1 / 30f) < 0) { wait = 2 + late; Pole p = h[0] < 0 ? null : b.mine((int) h[0]); if (h[0] == -3) b.f.grow(b.f.find((int) h[1])); else if (h[1] < 0) b.trick((int) h[0]); else if (p != null) b.f.mind.go(p, h[1] + (r.nextFloat() * 2 - 1) * off, h[2] + (r.nextFloat() * 2 - 1) * off); }
            b.advance(1 / 30f + 1e-5f);
        }
        if (b.result == Battle.PLAY && a.length > 1) { StringBuilder o = new StringBuilder(hard + "/" + s + " " + b.goal + " rust " + b.f.filings(1) + " iron " + b.f.filings(0)); for (Pole p : b.f.poles) o.append(String.format(" | %d:%d side %d (%.1f %.1f) %d+%d h%.2f", p.kind, p.who, p.side, p.x, p.y, p.count, p.lent, p.health)); System.out.println(o); }
        if (b.result == Battle.WON) { won++; all += time; longest = Math.max(longest, time); } else { if (b.result == Battle.PLAY) stuck++; else lost++; if (odd.length() < 300) odd += " " + hard + "/" + s + ":" + b.goal + b.goalLeft; }
    }
    System.out.printf("%d %s: won %d, lost %d, stuck %d, %.0f s on average, longest %.0f%s%n", at, "following the finger", won, lost, stuck, all / Math.max(1, won), longest, odd);
} }
