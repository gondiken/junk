package sis.game;

import java.util.ArrayList;
import sis.gfx.Draw;

/** What the coach says: plain print on a pale card, so that a child can read it. */
final class Say {
    static final int INK = 0x2b1a24, PAPER = 0xf8eed4, GREEN = 0xdcefc4;
    private Say() { }

    /** Lines no wider than most; a break can also be set by hand. */
    static ArrayList<String> lines(Draw d, String s, float em, float most) {
        ArrayList<String> l = new ArrayList<String>();
        for (String part : s.split("\n")) {
            if (d.width(part) * em <= most) { l.add(part); continue; }
            // Two lines of nearly the same length read better than a long one and a scrap.
            String best = null, rest = null; float low = 1e9f;
            for (int i = part.indexOf(' '); i > 0; i = part.indexOf(' ', i + 1)) { String a = part.substring(0, i), b = part.substring(i + 1); float w = Math.max(d.width(a), d.width(b)); if (w < low) { low = w; best = a; rest = b; } }
            if (low * em > most) for (int i = part.indexOf(' '); i > 0 && d.width(part.substring(0, i)) * em <= most; i = part.indexOf(' ', i + 1)) { best = part.substring(0, i); rest = part.substring(i + 1); }
            if (best == null) l.add(part); else { l.add(best); l.addAll(lines(d, rest, em, most)); }
        }
        return l;
    }

    static float tall(Draw d, String s, float em, float most) { return (0.62f + 1.18f * lines(d, s, em, most).size()) * em; }

    /** The middle of the card lies at x, y; shown runs from 0 to 1 as it comes in. Returns half its width. */
    static float card(Draw d, String s, float x, float y, float em, float most, float shown, int paper) {
        if (shown <= 0) return 0;
        ArrayList<String> l = lines(d, s, em, most);
        float w = 0, h = (0.62f + 1.18f * l.size()) * em, e = Math.min(1, shown), a = Math.min(1, e * 1.6f);
        for (String q : l) w = Math.max(w, d.width(q));
        w = w * em + 0.95f * em;
        y += (1 - e) * (1 - e) * 0.6f * em;
        d.card(x, y, w, h, paper, s.length() * 1.7f + s.charAt(0), a);
        for (int i = 0; i < l.size(); i++) d.text(l.get(i), x, y + h / 2 - (1.14f + 1.18f * i) * em, em, INK, a);
        return w / 2;
    }
}
