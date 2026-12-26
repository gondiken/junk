package nail.desktop;
import nail.game.*; import nail.sim.*; import nail.audio.Sound; import java.util.*; import java.util.concurrent.*;
/** Whole stories played by robots, several at once: Career [hard] [stories]. Each battle is tried up to three times. */
public final class Career {
    static final String[] KIND = {"lazy", "wild", "plan", "one"};
    public static void main(String[] a) throws Exception {
        final int hard = a.length > 0 ? Integer.parseInt(a[0]) : 1, runs = a.length > 1 ? Integer.parseInt(a[1]) : 8; final Object[][] who = {{Bot.PLAN, 0.05f}, {Bot.PLAN, 0.4f}, {Bot.LAZY, 0.1f}, {Bot.ONE, 0.1f}, {Bot.WILD, 0f}};
        ExecutorService pool = Executors.newFixedThreadPool(4); List<Future<String>> out = new ArrayList<Future<String>>();
        for (int i = 0; i < who.length; i++) { final int k = i; out.add(pool.submit(new Callable<String>() { public String call() { return many((Integer) who[k][0], (Float) who[k][1], hard, runs); } })); }
        for (Future<String> f : out) System.out.println(f.get()); pool.shutdown();
    }
    static String many(int kind, float sloppy, int hard, int runs) {
        int[] tried = new int[Levels.COUNT], won = new int[Levels.COUNT]; float[] time = new float[Levels.COUNT], iron = new float[Levels.COUNT]; StringBuilder ends = new StringBuilder(); String[] name = new String[Levels.COUNT]; int[] ringed = new int[Levels.COUNT], broke = new int[Levels.COUNT];
        for (int s = 0; s < runs; s++) { Story st = new Story(); st.hard = hard; int stop = -1;
            for (int at = 0; at < Levels.COUNT; at++) { st.at = at; for (int w = 0; w < Who.COUNT; w++) for (int r = 0; r < Perks.rank(st.fought[w]); r++) if (st.perks.has[w][r] == 0) st.perks.has[w][r] = 1 + (s + w + r) % 2; if (at == Levels.CALL1) st.first = 1 + s % 2; if (at == Levels.FORK) st.second = 1 + s / 2 % 2; boolean ok = false; Bot bot = new Bot(kind, sloppy, s * 31 + at); bot.holder = 1 + s % 3;
                for (int t = 0; t < 3 && !ok; t++) { Story c = st.copy(); Level l = Levels.get(c); name[at] = l.name; Battle b = new Battle(l, c, null, null, new Sound(), null); float T = 0; while (b.result == Battle.PLAY && T < 480) { bot.act(b, 1 / 30f); b.advance(1 / 30f + 1e-5f); T += 1 / 30f; } tried[at]++; time[at] += b.clock; if (b.result == Battle.WON) { ok = true; won[at]++; iron[at] += b.f.filings(0); l.after(b, c); ringed[at] += c.rang - st.rang; broke[at] += c.broke - st.broke; st = c; for (int w = 0; w < Who.COUNT; w++) if (st.comes(w)) st.fought[w]++; } }
                if (!ok) { stop = at; if (kind == Bot.PLAN) { } Story c = st; Levels.skip(c, at); } }
            ends.append(st.friends()).append("f").append(st.caps).append("c").append(st.broke).append("b ");
        }
        StringBuilder b = new StringBuilder(KIND[kind] + " " + sloppy + "  friends/caps/broken at the end: " + ends + "\n"); for (int i = 0; i < Levels.COUNT; i++) b.append(String.format("   %-18s won %2d of %2d tries, %3.0f s, iron left %3.0f, won over %d, broken %d%n", name[i], won[i], tried[i], time[i] / tried[i], won[i] == 0 ? 0 : iron[i] / won[i], ringed[i], broke[i])); return b.toString();
    }
}
