package kickabout.sim;

import kickabout.data.PlayerInfo;

/** One player on the pitch. */
public final class Player {
    public static final int NORMAL = 0, KICK = 1, SLIDE = 2, FALL = 3, DIVE = 4, HOLD = 5, HEADER = 6, THROW = 7,
        CELEBRATE = 8, SAD = 9, THROW_READY = 10;

    public final int side, slot;
    public PlayerInfo info;
    public float x, y, z, vx, vz, heading;
    public int state;
    /** Time in the current state, and how long it lasts (0 = until changed). */
    public float t, dur;
    /** Distance run, drives the leg cycle. */
    public float stride;
    /** Kick strength 0..1 for animation, dive direction (-1/1 along z) and dive height. */
    public float power, diveDir, diveY;
    public float diveV;
    public float energy = 1;
    public boolean sprinting, off;
    public int yellows;
    public int goals;

    /** Seconds until this player may touch the ball again. */
    float noTouch, tackleCd, slow;
    float think, holdTime;
    /** Where the brain wants to go and how hard (0 stand, 1 run, 2 sprint). */
    float tx, tz;
    int effort;
    float runT, sx, sz;
    boolean slideHit, slideOn;
    /** Reaction clock for keepers. */
    float react;

    Player(int side, int slot, PlayerInfo info) {
        this.side = side; this.slot = slot; this.info = info;
    }

    public boolean keeper() { return slot == 0; }
    public boolean free() { return state == NORMAL || (state == KICK && t > 0.16f); }

    void set(int s, float d) { state = s; t = 0; dur = d; }

    float runSpeed() { return 5.5f + info.pace * 0.016f; }
}
