package fish.gfx;

import java.util.HashMap;

/** The files the game comes with, and where each print lies on its sheet. */
public final class Assets {
    private Assets() { }

    /** Set by the device. */
    public interface Source {
        byte[] read(String name);
        /** Opens a PNG: width and height go to size, the answer is four bytes a pixel, not multiplied by cover. */
        byte[] picture(String name, int[] size);
    }

    public static Source source;
    public static final String[] SHEETS = {"people", "plants", "boats", "thumbs"};

    /** One print: sheet, corners in the sheet 0..1, size in pixels. */
    public static final class Print {
        public int sheet;
        public float u0, v0, u1, v1, w, h;
    }

    /** One letter: its print, how far the next one stands, how far it starts left of its place. */
    public static final class Letter {
        public final Print p = new Print();
        public float step, left;
    }

    public static final HashMap<String, Print> PRINTS = new HashMap<String, Print>();
    public static final Letter[] LETTERS = new Letter[128];
    public static final int[] SIZES = new int[8];

    public static int le(byte[] b, int o) { return b[o] & 255 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | (b[o + 3] & 255) << 24; }

    /** Reads the index once the sheets' sizes are known. */
    static void index() {
        String[] part = new String(source.read("index.txt")).split("\n--font\n");
        for (String l : part[0].split("\n")) {
            String[] q = l.split(" ");
            Print p = new Print();
            p.sheet = Integer.parseInt(q[1]);
            float sw = SIZES[p.sheet * 2], sh = SIZES[p.sheet * 2 + 1], x = Integer.parseInt(q[2]), y = Integer.parseInt(q[3]);
            p.w = Integer.parseInt(q[4]);
            p.h = Integer.parseInt(q[5]);
            p.u0 = x / sw;
            p.v0 = y / sh;
            p.u1 = (x + p.w) / sw;
            p.v1 = (y + p.h) / sh;
            PRINTS.put(q[0], p);
        }
        Print f = PRINTS.get("font");
        float sw = f.w / (f.u1 - f.u0), sh = f.h / (f.v1 - f.v0);
        for (String l : part[1].split("\n")) {
            String[] q = l.split(" ");
            Letter e = LETTERS[q[0].charAt(0)] = new Letter();
            e.p.sheet = f.sheet;
            e.p.w = Integer.parseInt(q[3]);
            e.p.h = 100;
            e.p.u0 = f.u0 + Integer.parseInt(q[1]) / sw;
            e.p.v0 = f.v0 + (Integer.parseInt(q[2]) - 2) / sh;
            e.p.u1 = e.p.u0 + e.p.w / sw;
            e.p.v1 = e.p.v0 + e.p.h / sh;
            e.step = Float.parseFloat(q[4]);
            e.left = Float.parseFloat(q[5]);
        }
    }

    public static Print get(String name) {
        Print p = PRINTS.get(name);
        if (p == null) throw new RuntimeException("No print " + name);
        return p;
    }
}
