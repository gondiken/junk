package heist.desktop;

import heist.sim.*;

/** Solves a few small buildings to check the rules. */
public final class Try {
    static final String[][] T = {
        {"|. . . . . |", "|V 1 . . P |"},
        {"|V 1 . . .+P |", "guard 0,3,1,8 0,3,-1,8"},
        {"|V 1 . w . . P |", "guard 0,6,-1,6 0,1,1,6"},
        {"|V 1 2 . .1S |", "d 0 2 4 2 4", "guard zb1 0,4,1,0"},
        {"|. . t . .|", "|s . . . .|", "|V 1 2 =S |"},
        {"|V 1 4 .m. S . |", "guard 0,6,-1,12 0,6,1,12"},
        {"|V 1 4 .m. S . . |", "guard h 0,4,-1,4 0,7,1,4"},
        {"|V 1 f . . . . . |", "|e . . . . . . . |".replace("|e", "|e"), "|V 1 . . . . . . |"},
        {"|V 1 a . . . . P |", "dog 0,4,-1,12 0,6,1,12"},
        {"|V 1 k . o .|. S |".replace(".|. S", ". . S"), "guard 0,6,-1,6 0,2,1,4"},
    };
    public static void main(String[] a) {
        for (int i = 0; i < T.length; i++) { Job j = Job.read(T[i]); Solver s = new Solver(j, 5); long t = System.nanoTime(); boolean ok = s.solve(40, true); System.out.println(i + " " + ok + " " + (ok ? s.bestTime / 4f + "s " : "") + s.tasks + " tasks " + (System.nanoTime() - t) / 1000000 + " ms"); if (ok) for (int k = 0; k < j.crew.length; k++) System.out.println("   " + j.crew[k] + ": " + s.best[k].text()); }
    }
}
