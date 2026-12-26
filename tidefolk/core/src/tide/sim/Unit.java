package tide.sim;

/** One creature in a battle. */
public final class Unit {
    public Kind k;
    public int side, slot, rank, index;
    public float x, z, px, pz, face, pface;
    public float radius, hp, maxHp, shell, maxShell, damage, range, speedK = 1, damageK = 1, takeK = 1, healK = 1;
    public boolean alive = true, fixed;
    /** Seconds until the next attack may start, and time left in a wind-up (0 when not winding up). */
    public float cool, wind;
    public Unit target, aim;
    public boolean puffed, revived;
    /** Time left lying down before growing back. */
    public float down;
    public float slow, special, venom, venomTime;
    public Unit venomFrom;
    public float leap = -1, leapX0, leapZ0, leapX1, leapZ1;
    /** Collected during a step and applied together, so neither side has the first move. */
    float hurt, shellHurt, heal, pushX, pushZ, nx, nz;
    /** On the ground and able to be reached, as it was when the step began. */
    boolean here;
    float hasteAura, guardAura, regenAura;
    // For drawing: seconds since the last attack, hit and fall, and distance walked.
    public float sinceAttack = 9, sinceHit = 9, sinceFall, walked, moving, yaw = 9, stride;

    public boolean up() {
        return alive && down <= 0;
    }
}
