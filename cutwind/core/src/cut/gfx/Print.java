package cut.gfx;

import java.util.HashMap;

/** Plain print for everything that is read, on strips of pale paper: clear enough for someone who is still learning to read. */
public final class Print {
    /** Dots of the letters' picture from line to line. */
    private static final float HIGH = 62;
    private final HashMap<Character, Float> wide = new HashMap<Character, Float>();

    public Print(String table) {
        for (String l : table.split("\n")) if (l.length() > 1) wide.put(l.charAt(0), Float.parseFloat(l.substring(1).trim()));
    }

    /** Width for letters whose capitals are high units tall. */
    public float width(String s, float high) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += wide.containsKey(s.charAt(i)) ? wide.get(s.charAt(i)) : 0;
        return w * high / HIGH;
    }

    /** Writes with its middle at x and its foot at y. */
    public void write(Art art, Art.Paper paper, String s, float x, float y, float high, int colour, float alpha) {
        float at = x - width(s, high) / 2;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!wide.containsKey(c)) continue;
            if (c != ' ') art.lay(art.get("p." + (int) c), paper, at, y, high / HIGH * 100, 0, 1, 0xffffff, colour, alpha);
            at += wide.get(c) * high / HIGH;
        }
    }

    /** One line on a strip of paper that fits it, no wider than most; returns half the strip's width. The edge of the strip has the colour of the one who speaks. */
    public float card(Art art, Art.Paper paper, String s, float x, float y, float high, float most, int edge, int ink, float alpha) {
        float w = width(s, high), side = high * 0.75f;
        if (w + side * 2 > most) { high *= most / (w + side * 2); side = high * 0.75f; w = width(s, high); }
        float half = w / 2 + side;
        strip(art, paper, x, y, half, high * 1.05f, edge, alpha);
        write(art, paper, s, x, y - high * 0.47f, high, ink, alpha);
        return half;
    }

    /** An empty strip: half its width and height. */
    public void strip(Art art, Art.Paper paper, float x, float y, float half, float tall, int edge, float alpha) {
        Art.Cut c = art.get("card");
        art.stretch(c, null, x + 0.07f, y - 0.10f, half + 0.07f, tall + 0.07f, 0x1c1420, 0.28f * alpha);
        art.stretch(c, paper, x, y, half + 0.07f, tall + 0.07f, edge, alpha);
        art.stretch(c, paper, x, y, half, tall, 0xffffff, alpha);
    }
}
