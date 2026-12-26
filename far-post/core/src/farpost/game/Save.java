package farpost.game;

import java.util.HashMap;
import java.util.Map;

import farpost.Platform;
import farpost.U;
import farpost.gfx.Look;

/** Everything remembered between visits, as plain key=value lines. */
public final class Save {
    private final Platform os;
    public boolean[] beaten = new boolean[32], pieces = new boolean[Pieces.COUNT], cups = new boolean[Cup.NAMES.length];
    public int[] played = new int[32], wins = new int[32], cupWins = new int[Cup.NAMES.length], targets = new int[8];
    public int[] worn = new int[Gear.KINDS];
    public int skin = 2, hair = 1, hairColor = 0, number = 10;
    /** Shape of the face, 0 to 2. */
    public int face = 0;
    public boolean beard;
    public boolean leftFoot;
    // Settings.
    public int ease, sound = 8, music = 5, touch = 2, rounds = 5, guide = 1, saveStyle, cupEase;
    public boolean buzz = true, calm;
    public int place;
    // Lessons already seen.
    public boolean knowsKick, knowsBend, knowsSave;
    // The journal.
    public int kicks, goals, faced, saved, corners, framed, duels, duelsWon;
    public float fastest, bendiest;
    /** A cup in progress, or empty. */
    public String cup = "";

    /** Nothing saved yet: a new player. */
    public final boolean fresh;

    public Save(Platform os) { this.os = os; fresh = os.load("save") == null; read(os.load("save")); }

    private static String bits(boolean[] b) { StringBuilder s = new StringBuilder(); for (boolean v : b) s.append(v ? '1' : '0'); return s.toString(); }
    private static void bits(String s, boolean[] b) { for (int i = 0; s != null && i < b.length && i < s.length(); i++) b[i] = s.charAt(i) == '1'; }
    private static String ints(int[] a) { StringBuilder s = new StringBuilder(); for (int i = 0; i < a.length; i++) { if (i > 0) s.append(','); s.append(a[i]); } return s.toString(); }
    private static void ints(String s, int[] a) { if (s == null) return; String[] p = s.split(","); for (int i = 0; i < a.length && i < p.length; i++) a[i] = num(p[i], a[i]); }
    static int num(String s, int or) { try { return s == null ? or : Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return or; } }
    private static float real(String s, float or) { try { float f = s == null ? or : Float.parseFloat(s.trim()); return f == f ? f : or; } catch (NumberFormatException e) { return or; } }
    private static boolean yes(String s, boolean or) { return s == null ? or : s.equals("1"); }

    private void read(String s) {
        if (s == null) return;
        Map<String, String> m = new HashMap<String, String>();
        for (String l : s.split("\n")) { int i = l.indexOf('='); if (i > 0) m.put(l.substring(0, i), l.substring(i + 1)); }
        bits(m.get("beaten"), beaten); bits(m.get("pieces"), pieces); bits(m.get("cups"), cups);
        ints(m.get("played"), played); ints(m.get("wins"), wins); ints(m.get("cupwins"), cupWins); ints(m.get("targets"), targets); ints(m.get("worn"), worn);
        int[] l = {skin, hair, hairColor, number, face, beard ? 1 : 0}; ints(m.get("me"), l);
        skin = U.clampi(l[0], 0, Look.SKIN.length - 1); hair = U.clampi(l[1], 0, 11); hairColor = U.clampi(l[2], 0, Look.HAIR.length - 1); number = U.clampi(l[3], 1, 99); face = U.clampi(l[4], 0, 2); beard = l[5] == 1;
        leftFoot = yes(m.get("left"), false);
        int[] q = {ease, sound, music, touch, rounds, guide, saveStyle, place}; ints(m.get("set"), q);
        ease = U.clampi(q[0], -1, 1); sound = U.clampi(q[1], 0, 10); music = U.clampi(q[2], 0, 10); touch = U.clampi(q[3], 0, 4); rounds = q[4] == 3 || q[4] == 7 ? q[4] : 5; guide = U.clampi(q[5], 0, 2); saveStyle = U.clampi(q[6], 0, 1); place = U.clampi(q[7], 0, 7);
        buzz = yes(m.get("buzz"), true); calm = yes(m.get("calm"), false);
        knowsKick = yes(m.get("k1"), false); knowsBend = yes(m.get("k2"), false); knowsSave = yes(m.get("k3"), false);
        int[] j = new int[8]; ints(m.get("journal"), j);
        kicks = j[0]; goals = j[1]; faced = j[2]; saved = j[3]; corners = j[4]; framed = j[5]; duels = j[6]; duelsWon = j[7];
        fastest = real(m.get("fastest"), 0); bendiest = real(m.get("bendiest"), 0);
        cup = m.get("cup") == null ? "" : m.get("cup");
        for (int k = 0; k < Gear.KINDS; k++) if (worn[k] < 0 || worn[k] >= Gear.ALL[k].length || !owns(k, worn[k])) worn[k] = 0;
    }

    public void write() {
        StringBuilder s = new StringBuilder("v=1\n");
        s.append("beaten=").append(bits(beaten)).append("\npieces=").append(bits(pieces)).append("\ncups=").append(bits(cups));
        s.append("\nplayed=").append(ints(played)).append("\nwins=").append(ints(wins)).append("\ncupwins=").append(ints(cupWins)).append("\ntargets=").append(ints(targets)).append("\nworn=").append(ints(worn));
        s.append("\nme=").append(ints(new int[]{skin, hair, hairColor, number, face, beard ? 1 : 0})).append("\nleft=").append(leftFoot ? 1 : 0);
        s.append("\nset=").append(ints(new int[]{ease, sound, music, touch, rounds, guide, saveStyle, place}));
        s.append("\nbuzz=").append(buzz ? 1 : 0).append("\ncalm=").append(calm ? 1 : 0);
        s.append("\nk1=").append(knowsKick ? 1 : 0).append("\nk2=").append(knowsBend ? 1 : 0).append("\nk3=").append(knowsSave ? 1 : 0);
        s.append("\njournal=").append(ints(new int[]{kicks, goals, faced, saved, corners, framed, duels, duelsWon})).append("\nfastest=").append(fastest).append("\nbendiest=").append(bendiest);
        s.append("\ncup=").append(cup).append('\n');
        os.save("save", s.toString());
    }

    /** Whether a piece of gear has been won. Its opponent or cup is always the same one. */
    public boolean owns(int kind, int n) {
        if (n == 0) return true;
        if (kind == Gear.KIT && n >= 9) return cups[n - 9];
        return beaten[from(kind, n)];
    }
    /** Which rival brings it. */
    public static int from(int kind, int n) { return (n - 1) * 4 + (kind == Gear.KIT ? 0 : kind == Gear.GLOVES ? 1 : kind == Gear.BALL ? 2 : 3); }

    public Gear wears(int kind) { return Gear.ALL[kind][worn[kind]]; }

    public Look me(boolean inGoal) { return me(inGoal, 0x6ABF6A); }
    /** other: what the rivals wear, which a goalkeeper must not be mistaken for. */
    public Look me(boolean inGoal, int other) {
        Look l = new Look();
        l.skin = skin; l.hair = hair; l.hairColor = hairColor; l.number = number; l.face = face; l.beard = beard;
        for (int k = 0; k < Gear.KINDS; k++) wears(k).wear(l);
        if (inGoal) {
            // Your colours, the other way round, so the goalkeeper is easy to pick out.
            l.keeper = true; int s = l.shirt, best = l.shirt2;
            // Whichever of your colours is easiest to see against the grass and is not the players' own shirt.
            int most = -1;
            for (int c : new int[]{l.shirt2, l.trim, 0x22B8CF, 0xFF8A1E, 0xE81E7F, 0x8E3FD8}) { int d = (int) Math.min(U.colorDist(c, other), Math.min(U.colorDist(c, 0x6ABF6A), U.colorDist(c, s))); if (d > most) { most = d; best = c; } }
            l.shirt = best; l.pattern = 0; l.trim = s; l.socks = l.shirt;
        }
        return l;
    }

    /** The next opponent not yet beaten, or the last. */
    public int next() { for (int i = 0; i < 32; i++) if (!beaten[i]) return i; return -1; }
    public int beatenAt(int p) { int n = 0; for (int i = 0; i < 4; i++) if (beaten[p * 4 + i]) n++; return n; }
    public int piecesAt(int p) { int n = 0; for (int i = 0; i < Pieces.PER; i++) if (pieces[p * Pieces.PER + i]) n++; return n; }
}
