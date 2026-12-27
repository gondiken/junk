package heist.game;

import heist.sim.*;
import java.util.Arrays;

/** The way a thief takes from cell to cell when a finger is ahead of them. */
final class Path {
    private Path() { }
    /** Cells from (not included) to a cell, or null when there is no short way. blocked[0] is set to the edge in the way, or -1. */
    static int[] find(Job j, State s, int k, int from, int to, int[] blocked) { return find(j, s, k, from, to, blocked, 3); }
    /** more: how many cells longer than straight the way may be. */
    static int[] find(Job j, State s, int k, int from, int to, int[] blocked, int more) {
        blocked[0] = -1; if (from == to) return new int[0]; int n = j.nodes, who = j.crew[k]; int[] d = new int[n], b = new int[n]; Arrays.fill(d, 99999); boolean[] done = new boolean[n]; d[from] = 0; b[from] = -1; boolean heavy = s.heavy(k); int c = j.cells;
        while (true) {
            int m = -1; for (int i = 0; i < n; i++) if (!done[i] && d[i] < 99999 && (m < 0 || d[i] < d[m])) m = i; if (m < 0 || m == to) break; done[m] = true; int f = m % c, x = f % j.w, o = m - f;
            int[] near = {x > 0 ? m - 1 : -1, x < j.w - 1 ? m + 1 : -1, f >= j.w ? m - j.w : -1, f + j.w < c ? m + j.w : -1, m < c ? m + c : m - c};
            for (int q : near) { if (q < 0) continue; int w = State.way(j, who, heavy, m, q); if (w < 0) continue; if (o == 0 && q < c && q / j.w == m / j.w) { int e = Math.min(m, q); if (shut(j, s, k, e)) { if (blocked[0] < 0 && (to % j.w - x) * (q - m) > 0 && to % c / j.w == f / j.w) blocked[0] = e; continue; } } if (d[m] + w < d[q]) { d[q] = d[m] + w; b[q] = m; } }
        }
        if (d[to] >= 99999) return null; int len = 0; for (int q = to; q != from; q = b[q]) len++; int[] o = new int[len]; for (int q = to; q != from; q = b[q]) o[--len] = q;
        int a = from % c, z = to % c, straight = Math.abs(a % j.w - z % j.w) + Math.abs(a / j.w - z / j.w); if (o.length > straight + more) return null; blocked[0] = -1; return o;
    }
    /** Whether a way is closed to a thief right now: no key, or a shutter down. */
    static boolean shut(Job j, State s, int k, int e) { int q = j.edge[e]; if (q >= Job.LOCK && q < Job.LOCK + 3 && !s.opened(e) && j.crew[k] != Job.ME) { for (int i = 0; i < j.keys.size(); i++) if (s.key(i) == k && j.keys.get(i).shape == q - Job.LOCK) return false; return true; } return s.shut(e); }
}
