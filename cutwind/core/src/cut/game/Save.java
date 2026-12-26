package cut.game;

/** What is kept between visits, as short lines of text. */
final class Save {
    /** Rivals beaten so far, and which were beaten without losing a kite. */
    int done;
    boolean[] clean = new boolean[Rivals.ALL];
    /** Matches lost in a row to the next rival. */
    int lost;
    boolean[] shape = new boolean[Gear.KITE.length], paper = new boolean[Gear.PAPERS], line = new boolean[Gear.LINE.length], tail = new boolean[Gear.TAILS];
    int myShape, myPaper, myLine, myTail;
    boolean sound = true, tune = true, seen;
    /** 0 gentle, 1 as meant, 2 hard. */
    int level = 1;
    /** Most rivals beaten in one go on the long line. */
    int best;
    /** How often each of the first instructions was still to be shown; 0 once it was followed. */
    final int[] teach = new int[Coach.ALL];

    /** The coach: whether lessons and reasons are on; the lessons offered and learnt, as bits; how often each reason was shown again; the last advice. */
    boolean coach = true;
    int offered, learnt, tip;
    final int[] told = new int[Why.ALL];

    Save() { java.util.Arrays.fill(teach, Coach.TIMES); shape[0] = paper[0] = line[0] = tail[0] = true; }

    boolean[] list(int kind) { return kind == 0 ? shape : kind == 1 ? paper : kind == 2 ? line : tail; }
    int mine(int kind) { return kind == 0 ? myShape : kind == 1 ? myPaper : kind == 2 ? myLine : myTail; }
    void wear(int kind, int i) { if (kind == 0) myShape = i; else if (kind == 1) myPaper = i; else if (kind == 2) myLine = i; else myTail = i; }

    private static String bits(boolean[] b) {
        StringBuilder s = new StringBuilder();
        for (boolean x : b) s.append(x ? '1' : '0');
        return s.toString();
    }

    private static void read(String s, boolean[] b) { for (int i = 0; i < b.length && i < s.length(); i++) b[i] = s.charAt(i) == '1'; }

    String text() {
        return "done " + done + "\nclean " + bits(clean) + "\nlost " + lost + "\nshape " + bits(shape) + "\npaper " + bits(paper) + "\nline " + bits(line)
            + "\ntail " + bits(tail) + "\nwear " + myShape + "," + myPaper + "," + myLine + "," + myTail + "\nset " + (sound ? 1 : 0) + "," + (tune ? 1 : 0) + "," + level
            + "," + (seen ? 1 : 0) + "\nbest " + best + "\nwords " + Coach.text(teach) + "\ncoach " + (coach ? 1 : 0) + "," + offered + "," + learnt + "," + tip + "\ntold " + Coach.text(told) + "\n";
    }

    static Save of(String t) {
        Save s = new Save();
        if (t == null) return s;
        for (String l : t.split("\n")) {
            int i = l.indexOf(' ');
            if (i < 0) continue;
            String k = l.substring(0, i), v = l.substring(i + 1).trim();
            try {
                if (k.equals("done")) s.done = Math.max(0, Math.min(Rivals.ALL, Integer.parseInt(v)));
                else if (k.equals("clean")) read(v, s.clean);
                else if (k.equals("lost")) s.lost = Integer.parseInt(v);
                else if (k.equals("shape")) read(v, s.shape);
                else if (k.equals("paper")) read(v, s.paper);
                else if (k.equals("line")) read(v, s.line);
                else if (k.equals("tail")) read(v, s.tail);
                else if (k.equals("best")) s.best = Integer.parseInt(v);
                else if (k.equals("words")) Coach.read(v, s.teach);
                else if (k.equals("told")) { for (int q = 0; q < s.told.length && q < v.length(); q++) s.told[q] = Math.max(0, Math.min(9, v.charAt(q) - '0')); }
                else if (k.equals("coach")) {
                    String[] f = v.split(",");
                    s.coach = f[0].equals("1");
                    s.offered = Integer.parseInt(f[1]);
                    s.learnt = Integer.parseInt(f[2]);
                    s.tip = Integer.parseInt(f[3]);
                } else if (k.equals("wear")) {
                    String[] f = v.split(",");
                    for (int q = 0; q < 4; q++) {
                        int w = Integer.parseInt(f[q]);
                        if (w >= 0 && w < s.list(q).length && s.list(q)[w]) s.wear(q, w);
                    }
                } else if (k.equals("set")) {
                    String[] f = v.split(",");
                    s.sound = f[0].equals("1");
                    s.tune = f[1].equals("1");
                    s.level = Math.max(0, Math.min(2, Integer.parseInt(f[2])));
                    s.seen = f[3].equals("1");
                }
            } catch (RuntimeException e) {
                // A broken line leaves that one thing as it was.
            }
        }
        if (s.done > 0) s.teach[Coach.FLY] = s.teach[Coach.CROSS] = 0;
        return s;
    }
}
