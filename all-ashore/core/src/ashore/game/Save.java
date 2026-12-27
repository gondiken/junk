package ashore.game;

import ashore.sim.Great;
import ashore.sim.Levels;
import ashore.sim.World;

/** What is kept between plays. Places never move: only add at the end. */
public final class Save {
    public boolean sound = true, music = true, coach = true, voices = true, quiet;
    /** The furthest stretch open; 54 when all are done. */ public int open;
    /** For each stretch: 1 done, 2 the piece of the painting found. */ public final int[] marks = new int[Levels.ALL];
    /** People lost on each stretch, at the last crossing. */ public final int[] lost = new int[Levels.ALL];
    /** Friends by number: 0 not met, 1 with us, 2 the water took them. The eighth counts groups brought along instead. */ public final int[] friend = new int[9];
    /** Great ones by kind: 0 not met, 1 torn, 2 set free. */ public final int[] great = new int[7];
    /** Groups of people heard at the three calls: 0, 1 with us, 2 taken. */ public final int[] group = new int[3];
    /** What Nell answered when she was asked about that night: 0 not asked, 1 the truth, 2 nothing. Asked by the diver, the bell girl, and the cook in front of everybody. */ public final int[] told = new int[3];
    /** Stories seen, stretches begun and taught ideas, a bit each. */ public long seen; public int taught, endings, last;

    public static final int[] CALL = {10, 19, 27}, GROUP = {6, 9, 8};
    private static final int FERRY = 36; private static final int[] JOIN = {0, 23, 31, 28, 17, 22, 26};

    public static Save read(String t) {
        Save s = new Save(); if (t == null) return s;
        for (String l : t.split("\n")) {
            int i = l.indexOf('='); if (i < 0) continue; String k = l.substring(0, i), v = l.substring(i + 1).trim();
            try {
                if (k.equals("sound")) s.sound = v.equals("1"); else if (k.equals("music")) s.music = v.equals("1"); else if (k.equals("coach")) s.coach = v.equals("1"); else if (k.equals("voices")) s.voices = v.equals("1"); else if (k.equals("quiet")) s.quiet = v.equals("1");
                else if (k.equals("open")) s.open = Math.max(0, Math.min(Levels.ALL, Integer.parseInt(v))); else if (k.equals("marks")) list(v, s.marks); else if (k.equals("lost")) list(v, s.lost); else if (k.equals("friend")) list(v, s.friend); else if (k.equals("great")) list(v, s.great); else if (k.equals("group")) list(v, s.group); else if (k.equals("told")) list(v, s.told);
                else if (k.equals("seen")) s.seen = Long.parseLong(v); else if (k.equals("taught")) s.taught = Integer.parseInt(v); else if (k.equals("endings")) s.endings = Integer.parseInt(v); else if (k.equals("last")) s.last = Math.max(0, Math.min(Levels.ALL - 1, Integer.parseInt(v)));
            } catch (NumberFormatException e) { /* A damaged line costs only itself. */ }
        }
        return s;
    }
    private static void list(String v, int[] o) { String[] q = v.split(","); for (int i = 0; i < q.length && i < o.length; i++) o[i] = Integer.parseInt(q[i].trim()); }
    private static String join(int[] a) { StringBuilder b = new StringBuilder(); for (int i = 0; i < a.length; i++) b.append(i > 0 ? "," : "").append(a[i]); return b.toString(); }
    private static int n(boolean b) { return b ? 1 : 0; }
    public String write() { return "sound=" + n(sound) + "\nmusic=" + n(music) + "\ncoach=" + n(coach) + "\nquiet=" + n(quiet) + "\nopen=" + open + "\nmarks=" + join(marks) + "\nlost=" + join(lost) + "\nfriend=" + join(friend) + "\ngreat=" + join(great) + "\ngroup=" + join(group) + "\nseen=" + seen + "\ntaught=" + taught + "\nendings=" + endings + "\nlast=" + last + "\ntold=" + join(told) + "\nvoices=" + n(voices) + "\n"; }

    public boolean has(int f) { return friend[f] == 1; }
    /** How many people there are to bring over in a land so far: those of the ferry and of every land behind. */
    public int people(int land) { int n = FERRY; for (int i = 1; i <= land; i++) n += JOIN[i]; for (int i = 0; i < 3; i++) if (group[i] == 1 && Levels.land(CALL[i]) <= land) n += GROUP[i]; for (int f = 1; f < 8; f++) if (friend[f] == 1 && met(f) <= land) n++; for (int i = 0; i < Levels.ALL; i++) if (Levels.land(i) <= land) n -= lost[i]; return n; }
    public int gone() { int n = 0; for (int l : lost) n += l; for (int i = 0; i < 3; i++) if (group[i] == 2) n += GROUP[i]; for (int f = 1; f < 8; f++) if (friend[f] == 2) n++; return n; }
    /** Where each friend is met. */
    public static int met(int f) { return f == Levels.NETWIFE ? 1 : f == Levels.STOKER || f == Levels.DIVER ? 2 : f == Levels.BELLGIRL ? 3 : f == Levels.FIDDLER ? 4 : f == Levels.SAILMAKER ? 5 : 6; }
    public int freed() { int n = 0; for (int i = 1; i < 6; i++) if (great[i] == 2) n++; return n; }
    public int finds() { int n = 0; for (int m : marks) if ((m & 2) != 0) n++; return n; }

    /** What she can do on a stretch. In two of them, down in the trench, she is alone, unless she has told the truth: whoever knows it helps her there too. */
    public World.Kit kit(int n) {
        World.Kit k = new World.Kit(); int land = Levels.land(n), in = Levels.within(n); boolean alone = alone(n) && told[2] != 1;
        if (land > 1) k.reach = 11.5f; if (!alone) {
            if (has(Levels.NETWIFE) && n > CALL[0]) k.reach += 2; if (has(Levels.STOKER) && n > CALL[1]) k.strong = true; if (has(Levels.DIVER) && n > 20) k.breath = 9; if (has(Levels.BELLGIRL) && n > CALL[2]) k.early += 2.5f;
            if (has(Levels.FIDDLER) && n > 34) k.calm = true; if (has(Levels.SAILMAKER) && n > 43) k.glide = true; if (has(Levels.KEEPER) && n > 50) k.hearts++; for (int i = 0; i < 3; i++) if (group[i] == 1 && n > CALL[i]) k.hearts++;
        } else { if (has(Levels.DIVER) && told[0] == 1) k.breath = 9; if (has(Levels.BELLGIRL) && told[1] == 1) k.early += 2.5f; }
        k.hearts = Math.min(5, k.hearts); k.claw = great[Great.CRAB] == 1 && n > 14; k.spark = great[Great.EEL] == 1 && n > 22; k.ink = great[Great.OCTOPUS] == 1 && n > 30; k.light = great[Great.ANGLER] == 1 && n > 38; k.feather = great[Great.SKUA] == 1 && n > 46;
        int[] at = {0, 14, 22, 30, 38, 46}; for (int i = 1; i < 6; i++) k.kin[i] = great[i] == 2 && n > at[i]; return k;
    }
    public static boolean alone(int n) { return n == 35 || n == 36; }
    /** What the sea knows of her: great ones set free, and the truth told when it was hard. */ public int trust() { int n = freed(); for (int q : told) if (q == 1) n++; return n; }
    /** 0 the sea is chained again, 1 free and shy, 2 free and near, 3 free, with the great ones. */
    public int ending() { return great[Great.SEA] == 1 ? 0 : trust() < 4 ? 1 : trust() < 7 ? 2 : 3; }
}
