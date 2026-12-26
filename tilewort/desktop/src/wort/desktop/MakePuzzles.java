package wort.desktop;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Random;
import wort.rules.Garden;
import wort.rules.Mind;
import wort.rules.Plot;
import wort.rules.Seed;

/**
 * Finds late positions in which exactly one move wins against perfect play, and prints them with their difficulty.
 * Arguments: a file with boards, a number to start the dice, seconds, and the one seed to use (0 for none) if not any.
 */
public final class MakePuzzles {
    private MakePuzzles() { }

    /** The final count for the side to move after a move, with both sides playing perfectly. */
    static int worth(Mind m, Garden g, int move) {
        Garden t = new Garden(g);
        t.play(move);
        int s = m.solve(t, 60);
        return s == Integer.MIN_VALUE ? s : t.turn == g.turn ? s : -s;
    }

    public static void main(String[] args) throws IOException {
        List<String> boards = Files.readAllLines(Paths.get(args[0]), StandardCharsets.UTF_8);
        long until = System.currentTimeMillis() + 1000L * Integer.parseInt(args[2]);
        Random dice = new Random(Long.parseLong(args[1]));
        Mind quick = new Mind(), exact = new Mind();
        quick.limit = 200000;
        exact.limit = 4000000;
        int[] list = new int[600], work = new int[600];
        while (System.currentTimeMillis() < until) {
            String line = boards.get(dice.nextInt(boards.size())).split(" ")[0].replace('*', '.');
            Plot p = new Plot(line.split("/"));
            Garden g = new Garden(p);
            int stop = 5 + dice.nextInt(8);
            for (int k = 0; !g.over(); k++) {
                int free = Long.bitCount(g.free());
                if (free <= stop && g.turn == 0) break;
                int n = g.moves(list);
                g.play(k < 3 ? list[dice.nextInt(n)] : quick.choose(g, 1 + dice.nextInt(3)));
            }
            if (g.over() || g.turn != 0) continue;
            int free = Long.bitCount(g.free());
            if (free < 5) continue;
            int seed = args.length > 3 ? Integer.parseInt(args[3]) : dice.nextInt(3) == 0 ? 1 + dice.nextInt(6) : 0;
            if (seed > 0) g.seeds[0] = 1 << seed;
            int n = g.moves(list), good = 0, win = -1;
            if (n < 4) continue;
            boolean unsure = false;
            for (int i = 0; i < n && good < 2; i++) {
                int s = worth(exact, g, list[i]);
                if (s == Integer.MIN_VALUE) {
                    unsure = true;
                    break;
                }
                if (s > 0) {
                    good++;
                    win = list[i];
                }
            }
            if (unsure || good != 1) continue;
            int hard = free + n / 4;
            for (int d = 1; d <= 4; d++) if (quick.choose(g, d) != win) hard += 2;
            StringBuilder b = new StringBuilder();
            int at = 0;
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (c == '-' || c == '/') {
                    b.append(c);
                    continue;
                }
                int o = g.owner(at++);
                b.append(o == 0 ? 'a' : o == 1 ? 'b' : c == 'o' ? 'o' : '.');
            }
            System.out.println(hard + " " + free + " " + g.seeds[0] + " " + win + " " + b);
        }
    }
}
