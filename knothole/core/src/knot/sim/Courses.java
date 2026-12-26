package knot.sim;

import static knot.sim.Prop.*;

/**
 * The 48 holes, six to a world. Places are x to the right and d down the hole, in metres. A strip is a run of fairway
 * through points of x, d, half width and height.
 */
public final class Courses {
    private Courses() {}
    public static final int WORLDS = 8, HOLES = 6;
    public static final String[] NAMES = {"Applewood", "The Shelves", "Toadstool Hollow", "Whale Water", "Long Dunes", "Clock Meadow", "High Isles", "Pearl Moon"};

    public static Hole make(int world, int n) {
        switch (world) {
            case 0: return apple(n);
            case 1: return shelves(n);
            case 2: return toadstool(n);
            case 3: return whales(n);
            case 4: return dunes(n);
            case 5: return clock(n);
            case 6: return isles(n);
            default: return moon(n);
        }
    }

    // ---- Applewood: gentle hills, ponds, round trees ---------------------------------------------------------

    private static Hole apple(int n) {
        Land l;
        switch (n) {
            case 0: // Down into a saucer that gathers the ball.
                l = new Land(0, 0, 3, 55, 150).strip(9, 16, 0, -6, 7, 6, 0, 12, 6, 5.6f, 0, 55, 9, 1.5f, 0, 108, 15, 0.4f)
                    .green(0, 108, 15, 13, 0, 0, 0, 0, 0, 2).hill(0, 110, 19, -0.7f);
                return l.scatter(ROUND, 6, 30, 7).scatter(POPLAR, 6, 10, 8).scatter(BUSH, 2, 12, 4).done();
            case 1: // A pond to carry, or a wide way round it on the right.
                l = new Land(0, 1, 3, 60, 185).strip(7, 14, 0, -6, 6, 3, 0, 14, 6, 2.6f).strip(6, 14, 0, 20, 6, 2, 26, 60, 9, 1.2f, 22, 105, 10, 1.4f, 4, 140, 12, 1.6f)
                    .water(-1.2f).pond(-6, 78, 19, 30, 0.1f).green(0, 142, 14, 11, 0.2f, 1.8f, 0.01f, 0.015f, -3, 1).sand(-16, 133, 5, 6, 0.3f);
                return l.scatter(ROUND, 6, 30, 6).scatter(POPLAR, 6, 10, 6).wind(-1.5f, 0).via(24, 95).done();
            case 2: // Bends left round the orchard; brave shots go over the trees.
                l = new Land(0, 2, 4, 75, 290).strip(5, 16, 14, -6, 6, 2, 18, 60, 11, 2, 20, 130, 13, 3, 4, 190, 12, 4, -26, 236, 11, 4.5f)
                    .green(-30, 246, 13, 12, 0.5f, 5, 0.018f, 0.012f, 2, 2).sand(28, 150, 6, 10, 0.2f).sand(-13, 246, 5, 7, 0.2f)
                    .put(ROUND, 8, -4, 120, -12, 134, 2, 142, -16, 152, -6, 160, -22, 168, -13, 178, -24, 186);
                l.o.teeX = 14;
                return l.scatter(ROUND, 6, 30, 6).scatter(BUSH, 2, 14, 3).wind(1.5f, 1).via(20, 140, 4, 190).done();
            case 3: // Two ways: high road on the left, low road by the water.
                l = new Land(0, 3, 4, 70, 300).water(-1.5f).strip(6, 12, 0, -6, 6, 2, 0, 16, 6, 2).strip(4, 10, -4, 60, 9, 4, -22, 120, 9, 8, -20, 180, 9, 8.5f, -6, 228, 9, 5)
                    .strip(4, 10, 8, 60, 9, 1, 20, 120, 11, 0.6f, 20, 180, 11, 0.8f, 8, 226, 10, 3).pond(40, 150, 14, 48, 0).pond(2, 146, 9, 24, 0)
                    .green(0, 252, 14, 12, 0, 5.5f, -0.015f, 0.02f, 1, 3).sand(-15, 244, 4, 7, 0.3f).sand(15, 246, 4, 7, -0.3f);
                return l.scatter(ROUND, 6, 26, 6).scatter(POPLAR, 6, 14, 6).wind(-2, 0.5f).via(20, 145, -21, 160).done();
            case 4: // An island green in the mill pond.
                l = new Land(0, 4, 3, 60, 170).water(-0.6f).strip(8, 12, 0, -6, 7, 5, 0, 14, 7, 4.6f, 0, 36, 9, 1.4f).pond(0, 112, 42, 36, 0).bank(4, 6, 0, 108, 13, 1.1f, 1, 122, 13, 1.1f)
                    .green(0, 115, 14, 12, 0, 1.2f, 0.012f, 0, 4, 2).sand(-10, 104, 4, 4, 0);
                return l.scatter(ROUND, 6, 26, 6).scatter(POPLAR, 7, 16, 6).wind(2.5f, 0).done();
            default: // The long way home, over the stream twice.
                l = new Land(0, 5, 5, 75, 420).water(-1.6f).strip(5, 14, 0, -6, 6, 4, 0, 60, 11, 3, 10, 130, 13, 2, 18, 190, 13, 2.5f, 4, 260, 12, 3.5f, -14, 320, 12, 4.5f, -10, 362, 11, 6)
                    .pond(8, 92, 70, 7, 0.15f).pond(-4, 288, 70, 7, -0.2f).green(-8, 370, 14, 12, 0.3f, 6.5f, 0.02f, 0.018f, 3, 3).sand(33, 196, 6, 11, 0).sand(-22, 354, 5, 8, 0.2f).sand(8, 360, 5, 6, 0)
                    .put(ROUND, 9, 14, 246, -14, 232);
                return l.scatter(ROUND, 6, 40, 6).scatter(POPLAR, 6, 14, 6).scatter(BUSH, 2, 12, 3).wind(1.5f, -1.5f).via(14, 160, 0, 262, -13, 315).done();
        }
    }

    // ---- The Shelves: flat-topped steps, drops, walls to come off ---------------------------------------------

    private static Hole shelves(int n) {
        Land l;
        switch (n) {
            case 0: // One great drop: watch it fall.
                l = new Land(1, 0, 3, 55, 160).strip(4, 5, 0, -8, 8, 24, 0, 10, 7, 24).strip(8, 8, 0, 70, 12, 2, 0, 118, 15, 1).green(0, 118, 15, 12, 0, 1.2f, 0, 0.012f, -3, 1);
                return l.sand(-17, 110, 4, 7, 0).sand(17, 122, 4, 7, 0).scatter(SPIRE, 6, 12, 6).scatter(CACTUS, 3, 18, 4).done();
            case 1: // Three steps up; each has a wall behind it that stops a long ball.
                l = new Land(1, 1, 4, 60, 270).strip(5, 5, 0, -6, 8, 0, 0, 70, 13, 0).strip(4, 4, 0, 96, 14, 6, 0, 140, 14, 6).strip(4, 4, 0, 160, 13, 12, 0, 226, 13, 12)
                    .block(0, 244, 30, 8, 0, 22, 3).green(0, 216, 14, 12, 0, 12.3f, 0, 0.015f, 0, 3);
                return l.sand(-15, 204, 4, 6, 0).scatter(SPIRE, 6, 12, 5).scatter(CACTUS, 3, 20, 4).via(0, 120).done();
            case 2: // Over the canyon, with the river far below.
                l = new Land(1, 2, 3, 60, 200).water(-9).strip(6, 5, 0, -8, 8, 9, 0, 22, 8, 9).block(0, 82, 62, 38, 0, -12, 8).strip(8, 5, -4, 132, 14, 10, 0, 160, 15, 11)
                    .green(-2, 150, 14, 12, 0.2f, 10.8f, 0.012f, 0.012f, 3, -1).put(SPIRE, 8, 22, 76, -30, 92).sand(13, 146, 4, 7, 0.2f);
                return l.scatter(SPIRE, 6, 10, 6).scatter(CACTUS, 3, 14, 4).wind(2, 0).done();
            case 3: // A slot between walls: the walls send a wide ball back.
                l = new Land(1, 3, 4, 60, 300).strip(6, 6, 0, -6, 8, 3, 0, 40, 9, 3, -14, 110, 9, 3, -10, 170, 9, 4, 10, 230, 10, 5).block(-40, 110, 14, 70, 0.12f, 19, 4).block(18, 100, 14, 56, 0.16f, 17, 4)
                    .green(12, 246, 14, 12, 0.3f, 5.4f, -0.015f, 0.01f, -2, 2).block(36, 246, 8, 26, 0, 15, 3).sand(-3, 246, 4, 7, 0);
                return l.scatter(CACTUS, 3, 20, 4).scatter(SPIRE, 6, 8, 5).via(-13, 130, -8, 180).done();
            case 4: // The green sits on a pillar; short falls away, long meets a wall.
                l = new Land(1, 4, 3, 55, 170).strip(6, 6, 0, -6, 8, 8, 0, 20, 8, 8).strip(6, 12, 0, 60, 12, 0, 0, 100, 14, 0).strip(4, 4, 0, 118, 14, 9, 0, 128, 14, 9)
                    .green(0, 122, 14, 11, 0, 9.4f, 0.01f, 0.02f, 4, 1).block(0, 146, 24, 6, 0, 19, 3);
                return l.scatter(SPIRE, 7, 12, 6).scatter(CACTUS, 3, 16, 4).wind(0, -2.5f).done();
            default: // Down the giant's stairs.
                l = new Land(1, 5, 5, 65, 400).water(-9).strip(5, 5, 0, -6, 8, 34, 0, 60, 12, 34).strip(5, 5, 12, 86, 14, 24, 18, 150, 14, 24).strip(5, 5, 4, 176, 14, 14, -8, 240, 14, 14).strip(5, 5, -6, 268, 14, 5, 0, 356, 15, 4)
                    .green(2, 350, 15, 12, 0, 4.4f, 0.015f, -0.01f, -4, 2).sand(-15, 342, 4, 7, 0).sand(19, 352, 4, 7, 0).put(SPIRE, 9, 0, 160, 8, 252);
                return l.scatter(SPIRE, 6, 14, 6).scatter(CACTUS, 3, 20, 4).wind(-2, 1).via(15, 120, -4, 215, -3, 300).done();
        }
    }

    // ---- Toadstool Hollow: caps throw the ball on --------------------------------------------------------------

    private static Hole toadstool(int n) {
        Land l;
        switch (n) {
            case 0: // One huge cap in the way. Land on it and find out.
                l = new Land(2, 0, 3, 55, 160).strip(7, 12, 0, -6, 7, 3, 0, 20, 7, 2.5f, 0, 80, 11, 1, 0, 120, 14, 1).put(TOADSTOOL, 7, 0, 72).green(0, 122, 15, 13, 0, 1.2f, 0, 0.01f, 0, 1);
                return l.put(TOADSTOOL, 4, -16, 96, 17, 92).scatter(TOADSTOOL, 3, 16, 5).scatter(ROUND, 6, 16, 7).scatter(BUSH, 2, 12, 3).done();
            case 1: // Caps as stepping stones over the bog.
                l = new Land(2, 1, 3, 60, 200).water(-0.8f).strip(6, 10, 0, -6, 7, 3, 0, 18, 7, 2.6f).pond(0, 88, 36, 44, 0).bank(2, 4, -7, 62, 2, 0.3f).bank(2, 4, 9, 82, 2, 0.3f).bank(2, 4, -3, 104, 2, 0.3f)
                    .put(TOADSTOOL, 5, -7, 62, 9, 82, -3, 104).strip(6, 10, 0, 142, 12, 1.4f, 0, 160, 13, 1.6f).green(0, 154, 14, 12, 0, 1.6f, 0.012f, 0.01f, 4, 2);
                return l.scatter(TOADSTOOL, 3, 14, 5).scatter(ROUND, 6, 16, 7).done();
            case 2: // Bent hole; a slanting row of caps cuts the corner.
                l = new Land(2, 2, 4, 75, 280).strip(5, 12, -18, -6, 7, 2, -20, 70, 11, 1.5f, -14, 140, 12, 2, 14, 190, 12, 3, 28, 226, 12, 3.4f).put(TOADSTOOL, 5, 2, 104, 11, 124, 20, 146)
                    .green(30, 234, 13, 12, 0.4f, 3.8f, -0.015f, 0.012f, 0, 2).sand(14, 232, 4, 7, 0);
                l.o.teeX = -18;
                return l.scatter(TOADSTOOL, 3, 20, 5).scatter(ROUND, 6, 20, 7).wind(1.5f, 0).via(-15, 135, 12, 188).done();
            case 3: // The green lies in a ring of caps: over, or through the gate.
                l = new Land(2, 3, 4, 60, 270).strip(5, 12, 0, -6, 7, 4, 0, 60, 11, 2, -8, 130, 13, 1, 0, 190, 11, 0.6f, 0, 226, 13, 0.4f).green(0, 226, 13, 12, 0, 0.5f, 0, 0, 0, 1);
                for (int k = 0; k < 9; k++) if (k != 0 && k != 8) {
                    double t = -Math.PI / 2 + (k + 0.5) * 2 * Math.PI / 9;
                    l.put(TOADSTOOL, 4.4f, 19 * (float) Math.cos(t), 226 + 18 * (float) Math.sin(t));
                }
                return l.scatter(TOADSTOOL, 3, 16, 5).scatter(ROUND, 6, 20, 7).scatter(BUSH, 2, 14, 3).via(-8, 130).done();
            case 4: // Up on the stump: only a cap, or a high wedge, will do it.
                l = new Land(2, 4, 3, 55, 150).strip(6, 12, 0, -6, 7, 2, 0, 60, 11, 1, 0, 90, 12, 1).put(TOADSTOOL, 5.5f, 0, 84, -14, 84, 14, 84).block(0, 116, 15, 13, 0, 7, 9).green(0, 116, 14, 12, 0, 7.2f, 0, 0.012f, 2, 2);
                return l.scatter(TOADSTOOL, 3, 16, 5).scatter(ROUND, 6, 16, 7).wind(0, 1).done();
            default: // Long valley with caps along both sides that keep the ball in play.
                l = new Land(2, 5, 5, 65, 400).water(-1.2f).strip(4, 12, 0, -6, 7, 5, 6, 70, 11, 3, -8, 150, 12, 1.5f, 8, 230, 12, 1, -4, 300, 12, 2, 0, 356, 12, 3).pond(0, 186, 66, 9, 0)
                    .green(0, 362, 14, 12, 0, 3.4f, 0.016f, 0.012f, 3, -2).put(TOADSTOOL, 4.5f, 24, 80, -27, 130, 11, 146, -12, 224, 26, 240, -22, 300, 16, 312).sand(-15, 354, 4, 7, 0).sand(15, 366, 4, 6, 0);
                return l.scatter(TOADSTOOL, 3, 22, 5).scatter(ROUND, 6, 26, 7).wind(-2, 0).via(-6, 150, 7, 232, -3, 298).done();
        }
    }

    // ---- Whale Water: islands, whale backs and their spouts ----------------------------------------------------

    /** A whale lying at the surface: a smooth back, a tail behind it, and a spout from its head if it has one. */
    private static Land whale(Land l, float x, float d, float len, float turn, float spout) {
        float c = (float) Math.sin(turn), s = (float) Math.cos(turn);
        l.bare(0.5f, 6, x - c * len, d - s * len, len * 0.22f, 1.2f, x, d, len * 0.42f, 3, x + c * len * 0.8f, d + s * len * 0.8f, len * 0.3f, 1.7f);
        l.put(TAIL, len * 0.34f, x - c * len * 1.45f, d - s * len * 1.45f);
        Prop t = l.o.props.get(l.o.props.size() - 1);
        t.turn = turn;
        t.seed = -1;
        if (spout > 0) l.lift(x + c * len * 0.7f, d + s * len * 0.7f, 3.2f, 19, spout);
        return l;
    }

    private static Hole whales(int n) {
        Land l;
        switch (n) {
            case 0: // One whale halfway.
                l = new Land(3, 0, 3, 55, 180).strip(3, 9, 0, -8, 8, 4, 0, 14, 7, 3.6f).strip(4, 9, 0, 118, 13, 2, 0, 140, 14, 2.4f).green(0, 132, 14, 12, 0, 2.2f, 0, 0.012f, -2, 2);
                return whale(l, 2, 66, 17, 0.5f, 0).scatter(POPLAR, 5, 12, 3).scatter(BUSH, 2, 8, 2).done();
            case 1: // The spout will lift a ball that crosses it.
                l = new Land(3, 1, 3, 55, 200).strip(3, 9, 0, -8, 8, 3, 0, 14, 7, 3).strip(4, 9, 0, 140, 13, 2, 0, 162, 14, 2.6f).green(0, 154, 14, 12, 0, 2.4f, 0.012f, 0.01f, 3, 1).sand(-11, 144, 4, 5, 0);
                return whale(l, -2, 72, 18, 0, 26).scatter(POPLAR, 5, 12, 3).wind(1.5f, 0).done();
            case 2: // Island to island.
                l = new Land(3, 2, 4, 75, 300).strip(3, 9, -10, -8, 8, 3, -10, 16, 7, 3).strip(4, 9, -26, 92, 13, 2, -20, 134, 13, 2).strip(4, 9, 16, 174, 13, 2, 22, 214, 12, 2.4f).strip(4, 9, 6, 252, 13, 3, 4, 264, 13, 3)
                    .green(5, 258, 14, 12, 0, 3.2f, 0.01f, 0.015f, -3, 2);
                l.o.teeX = -10;
                return whale(l, 18, 104, 15, -0.7f, 0).scatter(POPLAR, 5, 16, 3).scatter(ROUND, 5, 14, 4).wind(0, 2).via(-23, 114, 19, 195).done();
            case 3: // A family of whales in line.
                l = new Land(3, 3, 4, 60, 290).strip(3, 9, 0, -8, 8, 3, 0, 14, 7, 3).strip(4, 9, 0, 226, 13, 2, 0, 250, 14, 3).green(0, 242, 14, 12, 0, 2.7f, -0.012f, 0.012f, 2, 3);
                whale(whale(whale(l, -8, 76, 20, 0.15f, 0), 10, 132, 19, -0.1f, 24), -6, 184, 17, 0.2f, 0);
                return l.scatter(POPLAR, 5, 10, 3).wind(-2, 0).via(-7, 80, 10, 130, -5, 186).done();
            case 4: // Green on the biggest back of all.
                l = new Land(3, 4, 3, 55, 180).strip(3, 9, 0, -8, 8, 7, 0, 14, 7, 7);
                whale(l, 0, 128, 34, 0.25f, 0).lift(-20, 96, 3.2f, 18, 22);
                return l.green(1, 130, 11, 13, 0.25f, 3.2f, 0, 0.004f, 0, 3).scatter(BOULDER, 3, 6, 3).wind(2.5f, 0).done();
            default: // Round the lagoon, or straight across by whale and spout.
                l = new Land(3, 5, 5, 80, 400).strip(3, 9, 30, -8, 8, 4, 30, 20, 8, 4).strip(4, 10, 44, 80, 12, 2, 50, 150, 12, 2, 40, 220, 12, 2, 10, 270, 12, 2, -12, 320, 12, 3, -10, 356, 12, 3.4f)
                    .green(-10, 356, 14, 12, 0, 3.5f, 0.014f, 0.014f, 3, 2).sand(4, 350, 4, 7, 0).sand(-26, 346, 4, 6, 0);
                l.o.teeX = 30;
                whale(whale(l, 8, 112, 20, -0.2f, 28), -14, 214, 20, 0.1f, 0);
                return l.scatter(POPLAR, 5, 20, 3).scatter(ROUND, 5, 20, 4).wind(-2, 1).via(48, 135, 42, 215, -8, 300).done();
        }
    }

    // ---- Long Dunes: steady wind, great soft slopes, old ribs --------------------------------------------------

    private static Hole dunes(int n) {
        Land l;
        switch (n) {
            case 0: // Feel the wind.
                l = new Land(4, 0, 3, 60, 170).strip(7, 14, 0, -6, 8, 9, 0, 16, 7, 8.6f).strip(8, 14, 0, 96, 12, 3, 0, 130, 15, 3).green(0, 128, 15, 13, 0, 3.2f, 0, 0.01f, 0, 1).hill(0, 128, 22, -0.8f);
                return l.sand(20, 104, 6, 12, 0.2f).sand(-22, 112, 6, 12, 0).scatter(CACTUS, 3, 12, 5).put(RIB, 7, 26, 60).wind(6, 0).done();
            case 1: // Along a sharp ridge with the wind across it.
                l = new Land(4, 1, 4, 65, 290).strip(2, 20, 0, -6, 8, 9, 4, 60, 10, 10, -6, 130, 9, 11, 6, 200, 10, 9, 0, 240, 13, 8).green(0, 246, 14, 12, 0, 8, 0.01f, 0.015f, -3, 3);
                return l.sand(24, 90, 7, 22, 0).sand(-25, 160, 7, 24, 0).sand(17, 238, 5, 8, 0).put(RIB, 8, -4, 110).scatter(CACTUS, 3, 12, 5).wind(-6, 0).via(-5, 130, 3, 190).done();
            case 2: // A bowl: anything that lands on its walls runs to the middle.
                l = new Land(4, 2, 3, 60, 190).strip(6, 14, 0, -6, 8, 6, 0, 16, 7, 6).bank(8, 16, 0, 146, 24, 9).hill(0, 146, 34, -10.5f).strip(0, 1, 0, 146, 14, -1.2f).green(0, 146, 11, 11, 0, -1.2f, 0, 0, 2, 2);
                return l.scatter(CACTUS, 3, 14, 5).put(RIB, 7, -34, 90, 30, 100).wind(4, -4).done();
            case 3: // Through the ribs.
                l = new Land(4, 3, 4, 60, 300).strip(6, 12, 0, -6, 8, 4, 0, 60, 11, 3, 0, 150, 11, 3, 6, 210, 12, 4, 6, 246, 13, 5).put(RIB, 13, 0, 70, 0, 84, 0, 98, 0, 112, 0, 126, 0, 140);
                for (Prop p : l.o.props) p.turn = 0;
                return l.green(6, 250, 14, 12, 0, 5.2f, -0.014f, 0.014f, 3, 1).sand(-10, 244, 5, 8, 0).sand(22, 256, 4, 7, 0).sand(22, 150, 6, 18, 0).scatter(CACTUS, 3, 12, 5).wind(0, 6).via(0, 160).done();
            case 4: // Ride the big slope: play well left and let it bring the ball round.
                l = new Land(4, 4, 3, 65, 190).strip(6, 14, 14, -6, 8, 8, 14, 14, 7, 8).bank(6, 12, 0, 60, 34, 6, 0, 150, 34, 4).hill(-36, 118, 30, 44, 0, 13).strip(1, 6, 10, 146, 15, 3.5f).green(12, 146, 14, 12, 0, 3.6f, 0.02f, 0, 3, 1)
                    .sand(16, 118, 14, 6, 0.1f);
                l.o.teeX = 14;
                return l.scatter(CACTUS, 3, 10, 5).wind(5, 2).done();
            default: // Three ridges, wind behind.
                l = new Land(4, 5, 5, 70, 420).strip(5, 16, 0, -6, 8, 11, 0, 50, 10, 9, 14, 130, 13, 5, 10, 196, 12, 9, -10, 260, 13, 4, -14, 320, 12, 8, -4, 372, 13, 6).green(-4, 376, 14, 12, 0, 6.2f, 0.014f, 0.016f, 2, 3)
                    .sand(-8, 130, 7, 20, 0).sand(30, 200, 6, 14, 0).sand(-32, 270, 7, 20, 0).sand(12, 368, 5, 8, 0).put(RIB, 9, 6, 90, -12, 290);
                return l.scatter(CACTUS, 3, 20, 5).wind(3, 6).via(13, 135, -6, 255, -13, 318).done();
        }
    }

    // ---- Clock Meadow: turning plates and brass wheels ---------------------------------------------------------

    private static Hole clock(int n) {
        Land l;
        switch (n) {
            case 0: // One slow wheel carries the ball round toward the green.
                l = new Land(5, 0, 3, 55, 160).strip(10, 14, 0, -6, 8, 2, 0, 16, 7, 1.8f, 0, 70, 12, 0.6f, 0, 124, 15, 0.4f).disc(0, 84, 10, 0.5f).green(0, 122, 15, 13, 0, 0.5f, 0, 0.01f, 3, 1);
                return l.put(GEAR, 5, -22, 98, 22, 106).scatter(ROUND, 6, 20, 7).scatter(GEAR, 3, 10, 5).done();
            case 1: // Three wheels in mesh.
                l = new Land(5, 1, 4, 60, 260).strip(8, 14, 0, -6, 8, 2, 0, 60, 12, 1, 0, 150, 15, 0.8f, 0, 214, 13, 1).disc(-8, 112, 10, 0.7f).disc(11, 128, 10, -0.7f).disc(-7, 146, 10, 0.7f)
                    .green(0, 218, 14, 12, 0, 1.2f, -0.012f, 0.012f, -3, 2).sand(16, 210, 4, 7, 0);
                return l.put(GEAR, 6, 24, 96, -24, 166).scatter(ROUND, 6, 22, 7).scatter(GEAR, 3, 12, 5).via(0, 172).done();
            case 2: // Brass posts: a table for bank shots.
                l = new Land(5, 2, 3, 55, 150).strip(10, 12, 0, -6, 8, 3, 0, 14, 8, 3).strip(8, 10, 0, 50, 16, 0, 0, 120, 18, 0).green(0, 112, 14, 12, 0, 0.2f, 0, 0.008f, 0, 3)
                    .put(GEAR, 5, -9, 88, 10, 92, 0, 78, -20, 104, 21, 108).block(0, 136, 34, 5, 0, 7, 2);
                return l.scatter(ROUND, 6, 16, 7).scatter(GEAR, 3, 10, 5).wind(1.5f, 0).done();
            case 3: // The great wheel sits in the bend.
                l = new Land(5, 3, 4, 75, 280).strip(6, 12, 16, -6, 8, 3, 18, 70, 12, 1, 14, 140, 15, 0.6f, -10, 186, 13, 0.8f, -28, 226, 13, 1).disc(15, 138, 14, -0.55f).green(-30, 232, 14, 12, 0, 1.2f, 0.012f, 0.012f, 2, 2)
                    .water(-1.4f).pond(-22, 130, 22, 40, 0).sand(-13, 232, 4, 7, 0);
                l.o.teeX = 16;
                return l.put(GEAR, 6, 34, 160, 32, 110).scatter(ROUND, 6, 24, 7).scatter(GEAR, 3, 10, 5).via(8, 160).done();
            case 4: // The green is ringed by wheels that push the ball off, or on.
                l = new Land(5, 4, 3, 55, 170).strip(8, 12, 0, -6, 8, 5, 0, 16, 8, 5).strip(12, 12, 0, 80, 14, 1, 0, 140, 20, 0.5f).disc(-15, 114, 8, 0.8f).disc(15, 114, 8, -0.8f).disc(0, 100, 7, 0.8f).green(0, 126, 12, 11, 0, 0.8f, 0, 0.01f, 0, 3);
                return l.sand(0, 142, 10, 3, 0).put(GEAR, 5, -28, 134, 28, 134).scatter(ROUND, 6, 16, 7).scatter(GEAR, 3, 10, 5).wind(-2, 0).done();
            default: // The whole movement.
                l = new Land(5, 5, 5, 70, 400).water(-1.4f).strip(6, 14, 0, -6, 8, 6, 0, 60, 11, 3, -14, 130, 14, 1, 2, 200, 14, 0.8f, 16, 262, 14, 1, 4, 330, 12, 2, 0, 362, 13, 3).disc(-14, 128, 11, 0.6f).disc(3, 204, 11, -0.6f).disc(17, 262, 10, 0.6f)
                    .pond(30, 176, 14, 30, 0).pond(-22, 256, 16, 30, 0).green(0, 366, 14, 12, 0, 3.2f, 0.014f, 0.014f, 3, 2).sand(-15, 358, 4, 7, 0).sand(16, 362, 4, 6, 0);
                return l.put(GEAR, 6, -34, 120, 24, 212, 36, 268, -10, 320).scatter(ROUND, 6, 28, 7).scatter(GEAR, 3, 14, 5).wind(1.5f, 1).via(-10, 150, 6, 184, 10, 290).done();
        }
    }

    // ---- High Isles: islands over cloud, and rising air --------------------------------------------------------

    private static Hole isles(int n) {
        Land l;
        switch (n) {
            case 0: // Step off the edge of the world.
                l = new Land(6, 0, 3, 55, 160).strip(4, 5, 0, -8, 9, 16, 0, 12, 8, 16).strip(6, 5, 0, 104, 15, 0, 0, 122, 16, 0).green(0, 114, 15, 13, 0, 0.2f, 0, 0.01f, -2, 1).hill(0, 114, 20, -0.6f);
                return l.scatter(ROUND, 5, 8, 2).scatter(POPLAR, 5, 8, 2).done();
            case 1: // Rising air holds the ball up over the gap.
                l = new Land(6, 1, 3, 55, 210).strip(4, 5, 0, -8, 9, 4, 0, 14, 8, 4).strip(5, 5, 0, 156, 14, 5, 0, 174, 15, 5).green(0, 166, 14, 12, 0, 5.2f, 0.012f, 0.012f, 3, 1).strip(2, 4, 0, 78, 6, -2).lift(0, 78, 7, 13, 40);
                return l.scatter(ROUND, 5, 8, 2).scatter(POPLAR, 5, 8, 2).done();
            case 2: // Stepping isles, each a little higher.
                l = new Land(6, 2, 4, 70, 290).strip(4, 5, -16, -8, 9, 0, -16, 16, 8, 0).strip(4, 5, -20, 84, 14, 4, -14, 124, 14, 4).strip(4, 5, 14, 164, 14, 9, 20, 200, 14, 9).strip(5, 5, 0, 240, 14, 14, -4, 254, 14, 14)
                    .green(-2, 248, 14, 12, 0, 14.2f, 0.01f, 0.016f, 2, 2);
                l.o.teeX = -16;
                return l.scatter(ROUND, 5, 14, 2).scatter(POPLAR, 5, 12, 2).wind(1.5f, 0).via(-16, 108, 17, 184).done();
            case 3: // A thin bridge of land, or the lifts beside it.
                l = new Land(6, 3, 4, 60, 300).strip(4, 5, 0, -8, 9, 6, 0, 40, 10, 6).strip(2, 4, 0, 36, 9, 6, 6, 80, 6, 5, -6, 130, 6, 5, 4, 180, 8, 6).strip(5, 5, 4, 190, 13, 6, 0, 250, 15, 6).green(0, 246, 14, 12, 0, 6.4f, -0.012f, 0.014f, -3, 2)
                    .lift(22, 110, 7, 13, 34).lift(-22, 150, 7, 13, 34).sand(-14, 232, 4, 6, 0);
                return l.scatter(ROUND, 5, 12, 2).scatter(POPLAR, 5, 12, 2).wind(-2, 0).via(0, 160).done();
            case 4: // A small high isle; the air at its foot helps a short ball up.
                l = new Land(6, 4, 3, 55, 170).strip(4, 5, 0, -8, 9, 0, 0, 14, 8, 0).strip(3, 4, 0, 124, 13, 12, 0, 132, 13, 12).green(0, 128, 13, 11, 0, 12.2f, 0, 0.018f, 2, 1).strip(2, 4, 0, 92, 8, -3).lift(0, 94, 8, 17, 34);
                return l.scatter(ROUND, 5, 6, 2).scatter(POPLAR, 5, 6, 2).wind(0, -2).done();
            default: // Down the long chain.
                l = new Land(6, 5, 5, 75, 420).strip(4, 5, 10, -8, 9, 30, 10, 20, 9, 30).strip(4, 5, 0, 110, 14, 18, -14, 160, 14, 17).strip(4, 5, 14, 214, 14, 11, 24, 262, 14, 10).strip(5, 5, -2, 316, 13, 4, -8, 372, 15, 3)
                    .green(-6, 366, 14, 12, 0, 3.4f, 0.015f, 0.012f, 3, 1).lift(20, 170, 7, 13, 34).lift(-14, 262, 7, 13, 34).sand(-22, 356, 4, 7, 0).sand(9, 362, 4, 6, 0);
                l.o.teeX = 10;
                return l.scatter(ROUND, 5, 20, 2).scatter(POPLAR, 5, 18, 2).wind(2, 1).via(-7, 136, 19, 240, -4, 330).done();
        }
    }

    // ---- Pearl Moon: slow high flight, bowls and rims ----------------------------------------------------------

    private static Hole moon(int n) {
        Land l;
        switch (n) {
            case 0: // Everything hangs in the air.
                l = new Land(7, 0, 3, 60, 180).strip(7, 14, 0, -6, 8, 4, 0, 16, 7, 4, 0, 90, 12, 1, 0, 140, 15, 1).green(0, 138, 15, 13, 0, 1.2f, 0, 0.008f, 0, 1).hill(0, 138, 22, -0.9f);
                return l.scatter(PEARL, 4, 14, 5).scatter(BOULDER, 3, 14, 4).done();
            case 1: // Green in the bottom of a great bowl.
                l = new Land(7, 1, 3, 60, 200).strip(7, 14, 0, -6, 8, 6, 0, 16, 7, 6).bank(6, 18, 0, 150, 30, 4).bowl(0, 150, 26, 7).strip(0, 1, 0, 150, 11, -2.6f).green(0, 150, 11, 11, 0, -2.6f, 0, 0, -3, 2);
                return l.scatter(PEARL, 4, 14, 5).scatter(BOULDER, 3, 14, 4).done();
            case 2: // Rim to rim.
                l = new Land(7, 2, 4, 70, 300).strip(5, 14, -10, -6, 8, 5, -12, 60, 11, 4, 8, 130, 12, 4, 18, 200, 12, 5, 4, 256, 13, 5).bowl(12, 90, 18, 5).bowl(-12, 168, 20, 6).bowl(36, 220, 18, 5).green(2, 258, 14, 12, 0, 5.4f, 0.01f, 0.012f, 3, 2);
                l.o.teeX = -10;
                return l.scatter(PEARL, 4, 14, 5).scatter(BOULDER, 3, 18, 4).via(6, 128, 17, 198).done();
            case 3: // Pearls stand about the green like skittles.
                l = new Land(7, 3, 4, 60, 290).strip(6, 14, 0, -6, 8, 3, 0, 70, 12, 2, -10, 150, 13, 1, 0, 220, 14, 1, 0, 244, 15, 1).green(0, 242, 14, 12, 0, 1.2f, 0.008f, 0.008f, 0, 2)
                    .put(PEARL, 5, -14, 222, -4, 216, 7, 215, 17, 224, 21, 238, -20, 236).bowl(20, 130, 16, 5);
                return l.scatter(PEARL, 4, 10, 5).scatter(BOULDER, 3, 18, 4).via(-9, 145).done();
            case 4: // On top of the peak in the middle of the biggest bowl.
                l = new Land(7, 4, 3, 65, 200).strip(6, 12, 0, -6, 8, 9, 0, 16, 7, 9).bowl(0, 146, 42, 9).bank(3, 20, 0, 146, 13, 5).green(0, 146, 13, 12, 0, 5.2f, 0, 0.012f, 3, 1);
                return l.scatter(PEARL, 4, 12, 5).scatter(BOULDER, 3, 14, 4).done();
            default: // The last hole of all.
                l = new Land(7, 5, 5, 75, 430).strip(5, 14, 0, -6, 8, 14, 0, 50, 11, 12, -16, 130, 13, 6, 0, 210, 13, 5, 20, 280, 13, 5, 8, 340, 12, 8, 0, 380, 14, 9).bowl(16, 120, 22, 6).bowl(-24, 220, 22, 6).bowl(-6, 292, 16, 5)
                    .green(0, 384, 15, 13, 0, 9.4f, 0.012f, 0.012f, -4, 2).put(PEARL, 7, -18, 372, 19, 376, 24, 330).sand(-14, 360, 5, 6, 0);
                return l.scatter(PEARL, 4, 16, 5).scatter(BOULDER, 3, 22, 4).via(-13, 140, 4, 218, 18, 285).done();
        }
    }
}
