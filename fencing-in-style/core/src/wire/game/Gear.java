package wire.game;

import wire.gfx.Look;
import wire.sim.Kit;

/** What can be won: one thing from each rival. Kinds: blade, guard, mask, sash, and the wire you are bent from. Only add at the end. */
final class Gear {
    static final int BLADE = 0, GUARD = 1, MASK = 2, SASH = 3, METAL = 4, KINDS = 5;
    /** For each rival in turn, the kind of its prize; the number within the kind follows by counting. */
    static final int[] PRIZE = {SASH, MASK, GUARD, BLADE, METAL, SASH, BLADE, MASK, GUARD, SASH, BLADE, METAL, GUARD, MASK, SASH, BLADE, GUARD, SASH, METAL, MASK, BLADE, SASH, GUARD, MASK, METAL, BLADE, SASH, GUARD, MASK, METAL};
    static final int[] METALS = {0x1d1a1c, 0x8a4b22, 0x2b4a6b, 0x9b7424, 0x3f4a3a, 0xb98a1e};

    /** How many of a kind are yours after so many wins, the first one included. */
    static int owned(int kind, int won) { int n = 1; for (int i = 0; i < won && i < PRIZE.length; i++) if (PRIZE[i] == kind) n++; return n; }
    static int all(int kind) { return owned(kind, PRIZE.length); }
    /** The number within its kind of the prize from a rival. */
    static int which(int rival) { return owned(PRIZE[rival], rival); }
    /** The rival that a thing is won from. */
    static int from(int kind, int item) { int n = 0; for (int i = 0; i < PRIZE.length; i++) if (PRIZE[i] == kind && ++n == item) return i; return -1; }

    /** Blades: metres of reach and seconds of wind-up to add. Longer is slower. */
    private static final float[][] BLADES = {{0, 0}, {0.09f, 0.025f}, {-0.05f, -0.035f}, {0.04f, 0.005f}, {0.15f, 0.045f}, {-0.09f, -0.055f}, {0.05f, -0.010f}};
    /** Guards: seconds a parry covers, and seconds lost when it meets nothing. */
    private static final float[][] GUARDS = {{0, 0}, {0.04f, 0.04f}, {-0.03f, -0.09f}, {0.02f, -0.01f}, {0.07f, 0.09f}, {-0.02f, -0.12f}, {0.04f, -0.03f}};

    static Kit kit(int[] wear) {
        Kit k = new Kit(); float[] b = BLADES[wear[BLADE]], g = GUARDS[wear[GUARD]]; k.arm += b[0]; k.wind += b[1]; k.cover += g[0]; k.stray += g[1]; return k;
    }
    /** Three measures from 1 to 7: reach, quickness, parry. */
    static int[] measures(int[] wear) {
        float[] b = BLADES[wear[BLADE]], g = GUARDS[wear[GUARD]]; return new int[]{Math.round(3 + b[0] * 25), Math.round(3 - b[1] * 50), Math.round(3 + g[0] * 28), Math.round(3 - g[1] * 22)};
    }
    static void dress(Look l, int[] wear) { l.blade = wear[BLADE]; l.guard = wear[GUARD]; l.mask = wear[MASK]; l.sash = wear[SASH]; l.metal = METALS[wear[METAL]]; l.polish = wear[METAL] == 0 ? 0.55f : 0.8f; }
}
