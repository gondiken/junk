package nail.game;

import nail.gfx.Plate;
import nail.sim.Field;
import nail.sim.Pole;
import nail.sim.Who;

/** Battles outside the story: a place, a captain team and an amount of rust of one's own choice. */
public final class Free extends Level {
    public static final int CLEAN = 0, HOLD = 1;
    public static final String[] PLACE = {"The table", "Two ponds", "The canal", "Five tins", "The long board", "Night shift", "The corners", "The narrow way"};
    private static final Plate[] LOOK = {Plate.TRAY, Levels.MINT, Levels.PAN, Levels.RED, Levels.LONG, Levels.NIGHT, Levels.GREEN, Levels.BLUE};
    private static final float[] H = {16.6f, 16.6f, 20, 18, 27, 22, 20, 30};
    /** Tins {x, y}, nests {x, y}, puddles {x, y, rx, ry}; where the team begins. */
    private static final float[][][] TINS = {{{5, 9.6f}}, {{5, 8.3f}, {5, 13.6f}}, {{2, 13}, {8, 6.6f}}, {{2, 5}, {8, 5}, {5, 9}, {2, 13}, {8, 13}}, {{2, 20}, {8, 14}, {2, 8}}, {{3, 12}, {7, 9}}, {{5, 10}}, {{5, 24}, {5, 15}, {5, 7}}};
    private static final float[][][] NESTS = {{{2.2f, 4}, {7.8f, 4}, {5, 2.4f}, {1.8f, 9}, {8.2f, 9}}, {{2, 3.4f}, {8, 3.4f}, {5, 5}, {1.6f, 12.6f}, {8.4f, 12.6f}}, {{2, 4}, {5, 2.6f}, {8, 3.6f}, {8.2f, 13.4f}, {2, 7}}, {{5, 2.4f}, {1.6f, 9}, {8.4f, 9}, {5, 5.6f}, {5, 12.6f}}, {{7.6f, 20}, {5, 16}, {2, 13}, {7.6f, 9}, {5, 4}}, {{2, 4}, {8, 4}, {5, 6.6f}, {1.6f, 16}, {8.4f, 16}}, {{2, 3}, {8, 3}, {2, 17}, {8, 17}, {5, 5}}, {{5, 20}, {5, 11}, {3.8f, 4}, {6.2f, 4}, {5, 17.6f}}};
    private static final float[][][] POOLS = {{}, {{2.2f, 8.3f, 1.4f, 1.6f}, {7.8f, 8.3f, 1.4f, 1.6f}}, {}, {{1.4f, 7, 0.8f, 0.7f}, {8.6f, 11, 0.8f, 0.7f}}, {{5, 19, 1.0f, 0.6f}, {8.4f, 11.6f, 0.9f, 0.8f}, {4.4f, 10, 0.9f, 0.6f}}, {{5, 15, 1.2f, 0.7f}, {8.8f, 12, 0.8f, 1.0f}}, {{5, 7.2f, 1.2f, 0.6f}, {5, 13, 1.2f, 0.6f}}, {}};
    private static final float[] START = {13, 11, 17, 15.6f, 25, 13, 11.6f, 27.4f};
    public static final int PLACES = PLACE.length;

    public final int place, mode, much; public int wave; private float wait = 9; private final int[] team;
    public Free(int place, int mode, int much, int[] team) { super(PLACE[place], LOOK[place]); this.place = place; this.mode = mode; this.much = much; this.team = team; h = H[place]; }
    public static Plate look(int p) { return LOOK[p]; }
    static float tall(int p) { return H[p]; } static float[][] tins(int p) { return TINS[p]; } static float[][] nests(int p) { return NESTS[p]; }
    static float[][] pools(int p) { return p == 2 ? new float[][]{{5, 10, 1.6f, 0.7f}, {0.4f, 10, 0.5f, 0.7f}, {9.6f, 10, 0.5f, 0.7f}} : p == 7 ? new float[][]{{0.9f, 15, 0.9f, 12.5f}, {9.1f, 15, 0.9f, 12.5f}} : POOLS[p]; }
    public void set(Battle b) {
        Field f = b.f; f.thick = 0.75f + 0.25f * much; int n = team.length; for (int i = 0; i < n; i++) b.friend(team[i], 5 + (i - (n - 1) / 2f) * 1.6f, START[place] + (i % 2) * 0.4f, Math.min(Who.HOLD[team[i]], 24 + n * 3));
        for (float[] q : POOLS[place]) f.puddle(q[0], q[1], q[2], q[3]);
        if (place == 2) for (int j = 0; j < f.ch; j++) for (int i = 0; i < f.cw; i++) { float x = (i + 0.5f) / Field.CELL, y = (j + 0.5f) / Field.CELL, v = Math.min(0.8f - Math.abs(y - 10), Math.min(Math.abs(x - 2) - 1.1f, Math.abs(x - 8) - 1.1f)) + 0.5f; f.water[j * f.cw + i] = Math.max(0, Math.min(1, v)); }
        if (place == 7) for (int j = 0; j < f.ch; j++) for (int i = 0; i < f.cw; i++) { float x = (i + 0.5f) / Field.CELL, v = (Math.abs(x - 5) - 3.1f) + 0.5f; f.water[j * f.cw + i] = Math.max(0, Math.min(1, v)); }
        for (float[] q : TINS[place]) b.tin(q[0], q[1], mode == HOLD ? 0 : 2);
        int k = mode == HOLD ? 1 : Math.min(5, 2 + much); for (int i = 0; i < k; i++) { float[] q = NESTS[place][i]; b.nest(q[0], q[1], 14 + much * 2, 1.3f - 0.06f * much, 15 + much); }
    }
    public void tick(Battle b) {
        Field f = b.f; float x0 = place == 7 ? 3 : 1.4f, x1 = 10 - x0; wait -= Field.DT; int tins = f.count(Pole.TIN, 0);
        if (mode == HOLD) {
            if (tins == 0) { b.lose("Every tin was lost.", "Keep the ring where the tins are."); return; }
            if (wait <= 0 || f.filings(1) < 3 && wait < 8 && wave > 0) { float y = wave % 2 == 0 ? 1.2f : h - 1.2f; int k = 10 + wave * 4; f.flakes(x0, y, k, 1.2f); f.flakes(x1, wave % 3 == 0 ? h - y : y, k, 1.2f); if (wave % 4 == 2) f.splinters(5, y, 10 + wave * 2, 1.0f); if (wave % 4 == 3) for (int i = 0; i <= wave / 8; i++) f.lump(i % 2 == 0 ? x0 : x1, h - y); if (wave > 3 && wave % 2 == 0) f.coin(wave % 4 == 0 ? 0 : 10, h * 0.45f, wave % 4 == 0 ? 3.4f : -3.4f, 0.7f); if (wave % 5 == 2) f.hopper(x0, y); if (wave % 6 == 5) f.magnet(x1, h - y); if (wave % 7 == 6) b.nest(5, y, 16, 1, 16).roams = true; if (wave % 5 == 4) { float[] q = NESTS[place][wave / 5 % 5]; b.nest(q[0], q[1], 18, 1.1f, 18); } wave++; wait = 15; b.sound(Sfx.WARN); }
            b.goal("Wave", -1, wave);
        } else {
            if (wait <= 0) { wait = 24 - much; wave++; f.flakes(wave % 2 == 0 ? x0 : x1, 1.2f, 8 + much * 3 + wave * 2, 1.2f); if (much > 2 && wave % 3 == 0) f.lump(5, 1.4f); if (much > 1 && wave % 3 == 1) f.splinters(x1, h - 1.4f, 8 + much * 3, 0.9f); if (much > 1 && wave % 4 == 2) f.hopper(x0, 1.4f); if (much > 2 && wave % 5 == 4) f.magnet(x1, 1.4f); if (much > 3 && wave % 5 == 0) b.nest(5, 1.4f, 16, 1, 16).roams = true; if (much > 3 && wave % 2 == 0) f.coin(0, h / 2, 3.4f, 0.5f); }
            b.goal("Clean up the rust", 12, b.nests()); if (b.nests() == 0) { f.thick = 0.2f; wait = Math.max(wait, 5); if (f.filings(1) < 5 && f.beasts() == 0) b.win(); }
        }
    }
}
