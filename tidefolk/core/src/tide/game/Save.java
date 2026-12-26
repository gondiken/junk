package tide.game;

import tide.sim.Kind;

/** Everything that is remembered between visits. Stored as simple "name=value" lines. */
public final class Save {
    public final boolean[] beaten = new boolean[Shore.ALL.length], solved = new boolean[Puzzle.COUNT];
    public int[] line = {Shore.START[0], Shore.START[1], Shore.START[2], Shore.START[3], Shore.START[4], Shore.START[5]};
    public final int[] charm = {-1, -1};
    public final int[] coat = new int[Kind.COUNT];
    public int pennant;
    public float effects = 0.9f, ambience = 0.7f, music = 0.6f;
    public boolean ticks = true, takeBack = true;
    /** 0 gentle, 1 even, 2 keen. */
    public int opponents = 1;
    public int speed;
    /** Whether the coach teaches and explains, and which lessons have been offered. */
    public boolean coach = true;
    public final boolean[] taught = new boolean[Lesson.ALL.length];
    /** No longer used; kept so that older files stay whole. */
    public int hints;
    /** A match that was left in the middle: "keeper level shore|crew charms|state". */
    public String resume = "";

    public boolean owns(int gift, int id) {
        if (gift == Shore.CREATURE) for (int k : Shore.START) if (k == id) return true;
        if (gift == Shore.PENNANT && id == 0) return true;
        for (Shore.Keeper k : Shore.ALL) if (beaten[k.index] && k.gift == gift && k.giftId == id) return true;
        return false;
    }

    /** Whoever brings this, or null. */
    public static Shore.Keeper from(int gift, int id) {
        for (Shore.Keeper k : Shore.ALL) if (k.gift == gift && k.giftId == id) return k;
        return null;
    }

    /** Puts a creature into the crew. If it is there already, the two change places. */
    public void bring(int k, int place) {
        for (int i = 0; i < line.length; i++) if (line[i] == k) line[i] = line[place];
        line[place] = k;
    }

    /** Notes a win. While hands are still growing, a new creature goes straight to the place that opens next. */
    public void won(Shore.Keeper k) {
        beaten[k.index] = true;
        // What was won is put to use at once; it can be changed under Crew.
        if (k.gift == Shore.COAT) coat[k.giftId] = 1;
        if (k.gift == Shore.CHARM) for (int i = 0; i < 2; i++) if (charm[i] < 0) { charm[i] = k.giftId; break; }
        int place = 3 + k.index;
        if (k.gift == Shore.CREATURE && place < Shore.HAND && line[place] == Shore.START[place]) bring(k.giftId, place);
    }

    public int wins(int shore) {
        int n = 0;
        for (int i = 0; i < Shore.KEEPERS; i++) if (beaten[shore * Shore.KEEPERS + i]) n++;
        return n;
    }

    public boolean open(int shore) {
        return shore == 0 || wins(shore - 1) >= Shore.TO_OPEN;
    }

    /** The first keeper on an open shore who has not been beaten, or null when all have. */
    public Shore.Keeper next() {
        for (Shore.Keeper k : Shore.ALL) if (!beaten[k.index] && open(k.shore())) return k;
        return null;
    }

    public int[] charms() {
        int n = (charm[0] >= 0 ? 1 : 0) + (charm[1] >= 0 ? 1 : 0), i = 0;
        int[] o = new int[n];
        for (int c : charm) if (c >= 0) o[i++] = c;
        return o;
    }

    private static String bits(boolean[] b) {
        StringBuilder s = new StringBuilder();
        for (boolean x : b) s.append(x ? '1' : '0');
        return s.toString();
    }

    private static void bits(boolean[] b, String s) {
        for (int i = 0; i < b.length && i < s.length(); i++) b[i] = s.charAt(i) == '1';
    }

    static String ints(int[] a) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < a.length; i++) s.append(i > 0 ? "," : "").append(a[i]);
        return s.toString();
    }

    static int[] ints(String s) {
        if (s.isEmpty()) return new int[0];
        String[] p = s.split(",");
        int[] a = new int[p.length];
        for (int i = 0; i < a.length; i++) a[i] = Integer.parseInt(p[i].trim());
        return a;
    }

    public String write() {
        return "version=1\nbeaten=" + bits(beaten) + "\nsolved=" + bits(solved) + "\nline=" + ints(line) + "\ncharm=" + ints(charm)
            + "\ncoat=" + ints(coat) + "\npennant=" + pennant + "\neffects=" + effects + "\nambience=" + ambience + "\nmusic=" + music
            + "\nticks=" + ticks + "\ntakeBack=" + takeBack + "\nopponents=" + opponents + "\nspeed=" + speed + "\nhints=" + hints
            + "\ncoach=" + coach + "\ntaught=" + bits(taught) + "\nresume=" + resume + "\n";
    }

    public void read(String text) {
        if (text == null) return;
        for (String l : text.split("\n")) {
            int e = l.indexOf('=');
            if (e < 0) continue;
            String k = l.substring(0, e), v = l.substring(e + 1);
            try {
                if (k.equals("beaten")) bits(beaten, v);
                else if (k.equals("solved")) bits(solved, v);
                else if (k.equals("line")) line = ints(v);
                else if (k.equals("charm")) System.arraycopy(ints(v), 0, charm, 0, 2);
                else if (k.equals("coat")) { int[] c = ints(v); System.arraycopy(c, 0, coat, 0, Math.min(c.length, coat.length)); }
                else if (k.equals("pennant")) pennant = Integer.parseInt(v);
                else if (k.equals("effects")) effects = Float.parseFloat(v);
                else if (k.equals("ambience")) ambience = Float.parseFloat(v);
                else if (k.equals("music")) music = Float.parseFloat(v);
                else if (k.equals("ticks")) ticks = v.equals("true");
                else if (k.equals("takeBack")) takeBack = v.equals("true");
                else if (k.equals("opponents")) opponents = Integer.parseInt(v);
                else if (k.equals("speed")) speed = Integer.parseInt(v);
                else if (k.equals("hints")) hints = Integer.parseInt(v);
                else if (k.equals("coach")) coach = v.equals("true");
                else if (k.equals("taught")) bits(taught, v);
                else if (k.equals("resume")) resume = v.contains("|" + Match.FORM) ? v : "";
            } catch (RuntimeException x) {
                // One damaged line should not cost the rest.
            }
        }
        check();
    }

    /** Repairs anything that no longer makes sense, so an old or damaged file can always be played on. */
    private void check() {
        boolean ok = line.length == Match.CREW;
        for (int i = 0; ok && i < line.length; i++) {
            ok = line[i] >= 0 && line[i] < Kind.COUNT && owns(Shore.CREATURE, line[i]);
            for (int j = 0; ok && j < i; j++) ok = line[i] != line[j];
        }
        if (!ok) line = java.util.Arrays.copyOf(Shore.START, Match.CREW);
        for (int i = 0; i < 2; i++) if (charm[i] < -1 || charm[i] >= 0 && !owns(Shore.CHARM, charm[i])) charm[i] = -1;
        if (charm[0] == charm[1]) charm[1] = -1;
        for (int i = 0; i < coat.length; i++) if (coat[i] < 0 || coat[i] > 1 || coat[i] == 1 && !owns(Shore.COAT, i)) coat[i] = 0;
        if (pennant < 0 || pennant > 2 || !owns(Shore.PENNANT, pennant)) pennant = 0;
        opponents = Math.max(0, Math.min(2, opponents));
        speed = Math.max(0, Math.min(2, speed));
    }
}
