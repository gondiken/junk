package nail.desktop;
import nail.sim.*;
/** What the rules are worth: the same numbers against each other, fought in different ways. */
public final class Duel {
    interface Way { void set(Field f); void act(Field f); }
    static void go(String t, Way w) { Field f = new Field(16.6f); w.set(f); int i0 = f.filings(0), r0 = f.filings(1); int k = 0; for (; k < 30 * 60; k++) { f.news.clear(); w.act(f); f.step(); if (f.filings(1) == 0 && f.count(Pole.CAPTAIN, 1) == 0 && f.count(Pole.NEST, 1) == 0 || f.count(Pole.CAPTAIN, 0) == 0) break; }
        System.out.printf("%-46s iron %3d -> %3d   rust %3d -> %3d  won over %d in %.0f s, captains left %d%n", t, i0, f.filings(0), r0, f.filings(1), f.won, k / 30f, f.count(Pole.CAPTAIN, 0)); }
    public static void main(String[] a) {
        for (final int n : new int[]{40, 70, 110}) {
            go(n + " flakes, one captain stands", new Way() { public void set(Field f) { f.captain(0, 0, 5, 12, 60); f.flakes(5, 5, n, 1.6f); } public void act(Field f) { } });
            go(n + " flakes, two captains close together", new Way() { public void set(Field f) { f.captain(0, 0, 4.6f, 12, 30); f.captain(1, 0, 5.5f, 12, 30); f.flakes(5, 5, n, 1.6f); } public void act(Field f) { } });
            go(n + " flakes, chain of two across", new Way() { public void set(Field f) { f.captain(0, 0, 3.4f, 12, 30); f.captain(1, 0, 6.6f, 12, 30); f.flakes(5, 5, n, 1.6f); } public void act(Field f) { } });
            go(n + " flakes, chain of two sweeps to and fro", new Way() { public void set(Field f) { f.captain(0, 0, 3.4f, 12, 30); f.captain(1, 0, 6.6f, 12, 30); f.flakes(5, 5, n, 1.6f); } public void act(Field f) { float cy = 0; int k = 0; for (int i = 0; i < f.n; i++) if (f.side[i] == 1) { cy += f.y[i]; k++; } if (k == 0) return; cy /= k; float y = 0; for (Pole p : f.poles) if (p.captain()) y += p.y / 2; for (Pole p : f.poles) if (p.captain() && !p.busy()) p.go(p.x, y > cy ? Math.max(1, cy - 1.6f) : Math.min(15.6f, cy + 1.6f)); } });
            go(n + " flakes, three make a ring round them", new Way() { public void set(Field f) { f.captain(0, 0, 3.4f, 12, 20); f.captain(1, 0, 6.6f, 12, 20); f.captain(2, 0, 5, 12, 20); f.flakes(5, 5, n, 1.6f); } public void act(Field f) { float cx = 0, cy = 0; int k = 0; for (int i = 0; i < f.n; i++) if (f.side[i] == 1) { cx += f.x[i]; cy += f.y[i]; k++; } if (k == 0) return; cx /= k; cy /= k; int i = 0; for (Pole p : f.poles) if (p.captain()) { float q = 1.57f + i++ * 2.094f; p.go(cx + 1.8f * (float) Math.cos(q), cy + 1.8f * (float) Math.sin(q)); } } });
        }
        go("nest 34, one captain stands on it", new Way() { public void set(Field f) { f.captain(0, 0, 5, 12, 60); Pole p = f.pole(Pole.NEST, 0, 1, 5, 6); p.pace = 1.1f; f.around(p, 18); } public void act(Field f) { if (f.ticks == 1) f.captain(0).go(5, 6.6f); } });
        go("nest, ring of three", new Way() { public void set(Field f) { f.captain(0, 0, 4, 12, 20); f.captain(1, 0, 6, 12, 20); f.captain(2, 0, 5, 12, 20); Pole p = f.pole(Pole.NEST, 0, 1, 5, 6); p.pace = 1.1f; f.around(p, 18); } public void act(Field f) { if (f.ticks == 1) { f.captain(0).go(3.4f, 7); f.captain(1).go(6.6f, 7); f.captain(2).add(7.5f, 7); f.captain(2).add(6.8f, 4.5f); f.captain(2).add(5, 4.2f); } } });
        for (int w = 1; w < 8; w++) { final int who = w; go("red " + Who.NAME[w] + " with 50 against two of 40", new Way() { public void set(Field f) { f.captain(0, 0, 3.4f, 12, 40); f.captain(who == 1 ? 2 : 1, 0, 6.6f, 12, 40); f.captain(who, 1, 5, 4, 50); } public void act(Field f) { } }); }
    }
}
