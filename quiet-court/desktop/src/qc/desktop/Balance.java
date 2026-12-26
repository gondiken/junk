package qc.desktop;

import qc.sim.*;

/** Plays many computer matches and prints how rallies end, to tune feel and difficulty. */
public final class Balance {
    static String run(float a, float b, Style sa, Style sb, Surface sf, int n) {
        final int[] results = new int[8];
        int won = 0;
        long hits = 0, pts = 0, steps = 0, longest = 0;
        double energy = 0;
        for (int i = 0; i < n; i++) {
            Match m = new Match(Match.PLAY, sf, new Athlete(1, 1, flat(a)), new Athlete(-1, 1, flat(b)), new Score(true, 7, i & 1), null, 1000 + i);
            m.cpu[0] = true;
            m.style[0] = sa;
            m.style[1] = sb;
            m.listener = new Match.Listener() {
                public void onHit(int who, int stroke, float pace, float q) {}
                public void onBounce(float x, float z, float s, boolean g) {}
                public void onNet(boolean c) {}
                public void onPoint(int w, int r) { results[r]++; }
                public void onServeReady(int who) {}
            };
            int guard = 0;
            while (m.phase != Match.FINISHED && guard++ < 2000000) m.step();
            if (guard >= 2000000) throw new RuntimeException("match never ended");
            if (m.score.winner == 0) won++;
            hits += m.strokes;
            pts += m.pointsPlayed;
            steps += guard;
            longest = Math.max(longest, m.longestRally);
            energy += m.p[0].energy;
        }
        return String.format("%.2f %-18s v %.2f %-18s %-6s win %3d%%  hits/pt %.1f (max %d) min/match %.1f energy %.2f | winner %d ace %d out %d net %d double %d fault %d let %d",
                a, sa.label, b, sb.label, sf.name, won * 100 / n, hits / (double) pts, longest, steps / 7200.0 / n, energy / n,
                results[0], results[1], results[2], results[3], results[4], results[5], results[6]);
    }

    static Stats flat(float v) {
        return new Stats(v, v, v, v, v, v);
    }

    public static void main(String[] args) throws Exception {
        final int n = args.length > 0 ? Integer.parseInt(args[0]) : 40;
        java.util.List<java.util.concurrent.Callable<String>> jobs = new java.util.ArrayList<>();
        float[] lv = {0.2f, 0.4f, 0.6f, 0.85f};
        for (float v : lv) jobs.add(() -> run(v, v, Style.ROUNDED, Style.ROUNDED, Surface.HARD, n));
        for (float v : lv) jobs.add(() -> run(0.5f, v, Style.ROUNDED, Style.ROUNDED, Surface.HARD, n));
        Style[] all = {Style.STEADY, Style.HITTER, Style.WALL, Style.NET, Style.ARTIST, Style.SERVER};
        for (Style s : all) jobs.add(() -> run(0.5f, 0.5f, Style.ROUNDED, s, Surface.HARD, n));
        Surface[] sf = {Surface.CLAY, Surface.GRASS, Surface.WOOD, Surface.CARPET};
        for (Surface s : sf) jobs.add(() -> run(0.5f, 0.5f, Style.ROUNDED, Style.ROUNDED, s, n));
        java.util.concurrent.ExecutorService ex = java.util.concurrent.Executors.newFixedThreadPool(4);
        for (java.util.concurrent.Future<String> f : ex.invokeAll(jobs)) System.out.println(f.get());
        ex.shutdown();
    }
}
