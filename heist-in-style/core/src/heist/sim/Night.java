package heist.sim;

import java.util.ArrayList;

/** Plays plans through and remembers every moment, so that time can be pulled back and forth. */
public final class Night {
    public static final int MOST = 2400;
    public final Job j; public final Plan[] plan; private final ArrayList<State> film = new ArrayList<State>(); private int valid; private int ghost;

    public Night(Job j) { this(j, null, -1); }
    Night(Job j, Plan[] p, int ghost) { this.j = j; this.ghost = ghost; plan = new Plan[j.crew.length]; for (int i = 0; i < plan.length; i++) plan[i] = p == null ? new Plan() : p[i]; State s = new State(j); s.ghost = ghost; film.add(s); valid = 1; }

    /** Starts over with other plans, keeping the memory. */
    void again(Plan[] p, int ghost) { for (int i = 0; i < plan.length; i++) plan[i] = p[i]; if (ghost != this.ghost) { this.ghost = ghost; for (State s : film) s.ghost = ghost; } valid = 1; }
    private boolean soft; /** Whether those who have done all they were told so far are left in peace. */ public void soft(boolean on) { if (on != soft) { soft = on; valid = 1; } }
    /** Call after changing a plan: everything after moment t has to be played again. */
    public void changed(int t) { valid = Math.max(1, Math.min(valid, t + 1)); }
    /** The building at moment t. */
    public State at(int t) {
        t = Math.max(0, Math.min(MOST, t));
        while (valid <= t) { State s; if (film.size() > valid) s = film.get(valid); else { s = new State(j); s.ghost = ghost; film.add(s); } s.copy(film.get(valid - 1)); s.soft = soft; s.step(plan); valid++; }
        return film.get(t);
    }
    /** The first moment at which a thief has done all they were told. */
    public int end(int k) { int t = 0; while (t < MOST) { State s = at(t); if (s.caught() >= 0) return t; int pc = s.thief(k, State.PC), n = plan[k].n; if (pc == n - 1 && plan[k].op[pc] == Plan.WAIT && s.thief(k, State.USED) >= plan[k].arg[pc] && s.thief(k, State.PROG) == s.thief(k, State.DUR)) return t; if (pc >= n && s.thief(k, State.PROG) == s.thief(k, State.DUR)) return t; t++; } return t; }
    /** The moment everybody has finished or somebody is caught. */
    public int end() { int e = 0; for (int k = 0; k < plan.length; k++) e = Math.max(e, end(k)); return e; }
    /** The first moment somebody is caught, or -1. Looks until everybody has finished. */
    public int caught() { int e = Math.min(MOST, end() + 1); State s = at(e); if (s.caught() < 0) return -1; while (e > 0 && at(e - 1).caught() >= 0) e--; return e; }
    /** Forgets what a thief was to do from moment t on. */
    public void cut(int k, int t) {
        Plan p = plan[k]; State s = at(t); int pc = Math.min(p.n, s.thief(k, State.PC)), used = s.thief(k, State.USED); boolean go = s.thief(k, State.PROG) < s.thief(k, State.DUR);
        if (pc < p.n && p.op[pc] == Plan.WAIT && used > 0) { p.arg[pc] = Math.min(p.arg[pc], used); pc++; } else if (go) { if (s.thief(k, State.PROG) * 2 >= s.thief(k, State.DUR) || s.riding(k)) pc++; }
        p.n = Math.min(p.n, pc); changed(0);
    }
    public boolean won() { int e = Math.min(MOST, end() + 1); State s = at(e); return s.caught() < 0 && s.done(plan); }
}
