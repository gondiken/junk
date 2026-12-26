package nail.desktop;
import nail.game.*; import nail.sim.*; import nail.audio.Sound; import java.util.*; import java.util.concurrent.*;
/** Whole stories played by robots, several at once: Career [hard] [stories]. Each battle is tried up to three times. */
public final class Career {
    static final String[] KIND = {"lazy", "wild", "plan", "one"};
    public static void main(String[] a) throws Exception {
        final int hard = a.length > 0 ? Integer.parseInt(a[0]) : 1, runs = a.length > 1 ? Integer.parseInt(a[1]) : 8; final Object[][] every = {{Bot.PLAN, 0.05f}, {Bot.PLAN, 0.4f}, {Bot.LAZY, 0.1f}, {Bot.ONE, 0.1f}, {Bot.WILD, 0f}}; String pick = a.length > 2 ? a[2] : "01234"; final Object[][] who = new Object[pick.length()][]; for (int i = 0; i < who.length; i++) who[i] = every[pick.charAt(i) - 48];
        ExecutorService pool = Executors.newFixedThreadPool(4); List<Future<String>> out = new ArrayList<Future<String>>();
        final int[][][] sum = new int[who.length][Levels.COUNT][5]; final String[] ends = new String[who.length]; java.util.Arrays.fill(ends, "");
        for (int r = 0; r < runs; r++) for (int i = 0; i < who.length; i++) { final int k = i, run = r; out.add(pool.submit(new Callable<String>() { public String call() { return story((Integer) who[k][0], (Float) who[k][1], hard, run, sum[k]); } })); }
        for (int q = 0; q < out.size(); q++) ends[q % who.length] += out.get(q).get() + " "; pool.shutdown();
        StringBuilder b = new StringBuilder(String.format("%-20s", "won/tries, s, share ringed")); for (Object[] w : who) b.append(String.format("%17s", KIND[(Integer) w[0]] + " " + w[1])); System.out.println(b);
        for (int at = 0; at < Levels.COUNT; at++) { b = new StringBuilder(String.format("%2d %-19s", at, Levels.name(ends(at), at))); for (int[][] s : sum) b.append(String.format("%3d/%-2d %3ds %3d%%  ", s[at][0], s[at][1], s[at][2] / Math.max(1, s[at][1]), 100 * s[at][3] / Math.max(1, s[at][3] + s[at][4]))); System.out.println(b); }
        for (int i = 0; i < who.length; i++) System.out.println(KIND[(Integer) who[i][0]] + ": friends, caps, broken at the end " + ends[i]);
    }
    static Story ends(int at) { Story s = new Story(); s.first = s.second = 1; s.left = 2; return s; }
    /** One whole story; a battle is tried up to three times, then the story goes on as if it had been won. */
    static String story(int kind, float sloppy, int hard, int s, int[][] sum) {
        Story st = new Story(); st.hard = hard;
        for (int at = 0; at < Levels.COUNT; at++) {
            st.at = at; for (int w = 0; w < Who.COUNT; w++) for (int r = 0; r < Perks.rank(st.fought[w]); r++) if (st.perks.has[w][r] == 0) st.perks.has[w][r] = 1 + (s + w + r) % 2; if (at == Levels.CALL1) st.first = 1 + s % 2; if (at == Levels.FORK) st.second = 1 + s / 2 % 2;
            boolean ok = false; Bot bot = new Bot(kind, sloppy, s * 31 + at); bot.holder = 1 + s % 3;
            for (int t = 0; t < 3 && !ok; t++) {
                Story c = st.copy(); Level l = Levels.get(c); Battle b = new Battle(l, c, null, null, new Sound(), null); float T = 0; while (b.result == Battle.PLAY && T < 400) { bot.act(b, 1 / 30f); b.advance(1 / 30f + 1e-5f); T += 1 / 30f; }
                if (b.result == Battle.PLAY) System.out.println("UNDONE after 400 s: " + l.name + " (" + KIND[kind] + " " + sloppy + ") " + b.goal + " " + b.goalLeft + ", iron " + b.f.filings(0) + ", loose " + b.f.filings(2) + ", rust " + b.f.filings(1) + ", captains " + b.f.count(Pole.CAPTAIN, 0));
                synchronized (sum) { sum[at][1]++; sum[at][2] += b.clock; sum[at][3] += b.f.won; sum[at][4] += b.f.killed; if (b.result == Battle.WON) sum[at][0]++; }
                if (b.result == Battle.WON) { ok = true; l.after(b, c); st = c; for (int w = 0; w < Who.COUNT; w++) if (st.comes(w)) st.fought[w]++; }
            }
            if (!ok) Levels.skip(st, at);
        }
        return st.friends() + "/" + st.caps + "/" + st.broke;
    }
}
