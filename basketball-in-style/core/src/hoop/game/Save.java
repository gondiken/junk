package hoop.game;

/** What is remembered between visits. */
public final class Save {
    /** Stars at each stop: 1 for the win, 2 and 4 for the two extra ones. */
    public final int[] stars = new int[Road.COUNT], lost = new int[Road.COUNT], easier = new int[Road.COUNT];
    public final int[] worn = {0, 1, 2, 3}, extra = new int[3];
    public int skin = 3, hair = 0, cut = 0, number = 7;
    public boolean sound = true, music = true, coach = true;
    /** Lessons done, and how often each reason was looked back at. */
    public final int[] taught = new int[Coach.COUNT], seen = new int[40];
    public int advice = -1, games;
    /** The last choices for a free match. */
    public final int[] free = {0, 1, 0, 2};
    /** Prizes not looked at yet. */
    public int fresh;

    /** The first stop not won yet; COUNT when all are. */
    public int next() { for (int i = 0; i < Road.COUNT; i++) if ((stars[i] & 1) == 0) return i; return Road.COUNT; }
    public boolean owns(Gear.Item i) { return i.stop < 0 || (stars[i.stop] & 1) != 0; }
    public int total() { int n = 0; for (int s : stars) n += Integer.bitCount(s); return n; }

    private static String join(int[] a) { StringBuilder b = new StringBuilder(); for (int v : a) b.append(b.length() > 0 ? "," : "").append(v); return b.toString(); }

    public String text() {
        return "stars=" + join(stars) + "\nlost=" + join(lost) + "\neasier=" + join(easier) + "\nworn=" + join(worn) + "\nextra=" + join(extra) + "\ntaught=" + join(taught) + "\nseen=" + join(seen) + "\nfree=" + join(free)
            + "\nyou=" + skin + "," + hair + "," + cut + "," + number + "," + advice + "," + games + "," + fresh + "\nset=" + (sound ? 1 : 0) + "," + (music ? 1 : 0) + "," + (coach ? 1 : 0) + "\n";
    }

    public void read(String t) {
        if (t == null) return;
        for (String line : t.split("\n")) {
            int e = line.indexOf('=');
            if (e < 0) continue;
            String k = line.substring(0, e);
            String[] v = line.substring(e + 1).split(",");
            int[] n = new int[v.length];
            try { for (int i = 0; i < n.length; i++) n[i] = Integer.parseInt(v[i].trim()); } catch (NumberFormatException x) { continue; }
            if (k.equals("stars")) fill(stars, n, 7);
            else if (k.equals("lost")) fill(lost, n, 99);
            else if (k.equals("easier")) fill(easier, n, 3);
            else if (k.equals("worn")) { fill(worn, n, Gear.ALL.length - 1); for (int i = 0; i < 4; i++) if (Gear.ALL[worn[i]].kind != i) worn[i] = i; }
            else if (k.equals("extra")) { fill(extra, n, Gear.ALL.length - 1); for (int i = 0; i < 3; i++) if (Gear.ALL[extra[i]].kind != Gear.EXTRA) extra[i] = 0; }
            else if (k.equals("taught")) fill(taught, n, 99);
            else if (k.equals("seen")) fill(seen, n, 99);
            else if (k.equals("free")) fill(free, n, 9);
            else if (k.equals("you") && n.length >= 7) { skin = Math.abs(n[0]) % 7; hair = Math.abs(n[1]) % 8; cut = Math.abs(n[2]) % 9; number = Math.abs(n[3]) % 100; advice = n[4]; games = n[5]; fresh = n[6]; }
            else if (k.equals("set") && n.length >= 3) { sound = n[0] == 1; music = n[1] == 1; coach = n[2] == 1; }
        }
    }

    private static void fill(int[] to, int[] from, int most) { for (int i = 0; i < Math.min(to.length, from.length); i++) to[i] = Math.max(0, Math.min(most, from[i])); }
}
