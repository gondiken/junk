package shine.sim;

import shine.gfx.Rig;

/** Somebody on the floor: the child, a friend, or one of the hollow people. */
public final class Body {
    public static final int WALK = 0, SHIELD = 1, CARRY = 2, HOP = 3, WAKE = 4, ARCHER = 5, TWIN = 6, COPY = 7, SECRET = 8, GREAT = 9, FRIEND = 10, HERO = 11, SHY = 12;
    public final int kind, who; public float x, y, homeX, homeY, size = 1;
    public float vx, vy, faceX, faceY = -1, phase, walk; public boolean flip;
    /** Hits needed, hits had, and how full of stones the picture looks. */
    public int need = 2, got; public float dry, shown, stun, rest, t, cool, still; public boolean lit, free, gone, hurtByReturn, seen; public int state; public boolean under; public int wave; public Body twin; World.Plate goal; public float twinT;
    public int act; public float actT, actLen = 1; public boolean hold;
    public final Rig rig = new Rig(); public final float[] fill = {0, 1, 1, 1, 1, 1};
    /** Friends: how long until they can catch the flame or use their gift again. */
    public float gift; public int piece, look, look2;
    public Body(int kind, int who, float x, float y) { this.kind = kind; this.who = who; this.x = homeX = x; this.y = homeY = y; rig.kind = who * 5 + (int) (x * 7 + y * 3); t = (who * 37 % 100) / 100f; }
    public float mid() { return y + 0.75f * size; }
    public void play(int a, float len) { act = a; actT = 0; actLen = len; }
    /** Held fast by a lamp that stands, even while the flame is away. */
    boolean lit0() { return lit && still > 0; }
    public boolean foe() { return kind < FRIEND && kind != SECRET && !free; }
    /** For the great ones: when last hit, and how much in this rest. */
    float t0 = -9; int taken;
}
