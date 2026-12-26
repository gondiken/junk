package dig.game;

/** What is kept: one digit for every bottle (0 not yet, else its flowers), the tool and glass in use, sound and music. */
public final class Save {
    /** How far a finger or a tool reaches, in cells, and what it takes. Kept by place: only add at the end. */
    public static final float[] REACH = {6, 4, 11, 9, 10};
    public static final int[] TAKES = {0, 0, 1, 0, 2};
    /** The glasses: clear, sea, amber, rose, violet, green, gold, moss, cobalt, copper, plum, smoke, teal, ruby and the one of all colours. Kept by place. */
    private static final int[] GLASS = {0xffffff, 0x8fd6ee, 0xffc873, 0xffa9b8, 0xc9aef5, 0xa9e08a, 0xffe45c, 0xb9c46a, 0x6f9cf6, 0xf0935e, 0xb07ac8, 0x9a9aa8, 0x58cdb8, 0xf4596c, 0};
    public static final int GLASSES = GLASS.length;
    /** The colour of a glass; the last one goes through all of them. */
    public static int glass(int n, float time) {
        if (n < GLASS.length - 1) return GLASS[n];
        int c = 0;
        for (int i = 0; i < 3; i++) c = c << 8 | Math.round(190 + 65 * (float) Math.sin(time * 0.7f + i * 2.1f));
        return c;
    }
    /** What each shelf gives when its last bottle is done: tools as they are, glasses from 100 on. */
    public static final int[] PRIZE = {1, 2, 3, 101, 4, 102, 103, 104, 105, 106, 107, 108, 109, 110, 111, 112, 113, 114};

    /** Bottles, six to a shelf. */
    public static final int ALL = 108, SHELVES = ALL / 6;

    public final int[] flowers = new int[ALL];
    public int tool, glass;
    public boolean sound = true, music = true;

    public static Save read(String t) {
        Save s = new Save();
        if (t == null) return s;
        try {
            String[] l = t.trim().split("\n");
            for (int i = 0; i < ALL && i < l[0].length(); i++) s.flowers[i] = Math.max(0, Math.min(3, l[0].charAt(i) - '0'));
            String[] w = l[1].split(" ");
            s.tool = Integer.parseInt(w[0]); s.glass = Integer.parseInt(w[1]);
            s.sound = w[2].equals("1"); s.music = w[3].equals("1");
        } catch (RuntimeException e) {
            // A damaged line costs the choices, not the game.
        }
        if (s.tool < 0 || s.tool >= REACH.length || !s.has(s.tool)) s.tool = 0;
        if (s.glass < 0 || s.glass >= GLASS.length || s.glass > 0 && !s.has(100 + s.glass)) s.glass = 0;
        return s;
    }
    public String write() {
        StringBuilder b = new StringBuilder();
        for (int f : flowers) b.append(f);
        return b.append('\n').append(tool).append(' ').append(glass).append(' ').append(sound ? 1 : 0).append(' ').append(music ? 1 : 0).append('\n').toString();
    }

    public int won() { int n = 0; for (int f : flowers) if (f > 0) n++; return n; }
    public int all() { int n = 0; for (int f : flowers) n += f; return n; }
    /** One bottle may be left for later. */
    public boolean open(int i) { return i < ALL && (flowers[i] > 0 || i <= won() + 1 && (i < 6 ? i <= won() : true) && before(i) <= 1); }
    private int before(int i) { int n = 0; for (int k = 0; k < i; k++) if (flowers[k] == 0) n++; return n; }
    public int next() { for (int i = 0; i < ALL; i++) if (flowers[i] == 0) return i; return ALL - 1; }
    public boolean shelf(int s) { for (int i = s * 6; i < s * 6 + 6; i++) if (flowers[i] == 0) return false; return true; }
    /** A tool, or 100 + a glass. */
    public boolean has(int prize) {
        if (prize == 0 || prize == 100) return true;
        for (int i = 0; i < PRIZE.length; i++) if (PRIZE[i] == prize) return shelf(i);
        return false;
    }
    public static int where(int prize) { for (int i = 0; i < PRIZE.length; i++) if (PRIZE[i] == prize) return i; return 0; }
}
