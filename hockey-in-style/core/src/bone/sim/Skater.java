package bone.sim;

/** One piece on the ice. */
public final class Skater {
    public final Kind kind;
    /** 0 attacks towards -z (the player's side), 1 towards +z. */
    public final int side, number;
    public float x, z, vx, vz, face;
    /** Where it wants to go: a direction with length 0..1. */
    public float wantX, wantZ;
    /** Seconds left of a lunge, of getting over one, of being dizzy, of not being able to take the puck, of sitting out. */
    public float lunge, slow, dizzy, blind, out;
    public float lungeX, lungeZ;
    /** Counts up after a shot or pass, for the swing; big when long past. */
    public float swing = 9;
    public float swingHard;
    /** Knocks taken lately, for pieces that stand more than one. */
    public int knocks;
    public float knocked = 9;
    /** Seconds since it last had the puck. */
    public float since = 9;
    /** For the picture: how fast it speeds up along and across. */
    public float leanX, leanZ;
    /** Its speed under this rival: 1 is everything the kind has. */
    public float fit = 1;

    public Skater(Kind kind, int side, int number) {
        this.kind = kind;
        this.side = side;
        this.number = number;
    }

    /** Which way it attacks. */
    public float ahead() { return side == 0 ? -1 : 1; }

    /** Where the blade of its stick is. */
    public float bladeX() { return x + U.sin(face) * 0.88f + U.cos(face) * 0.62f; }
    public float bladeZ() { return z + U.cos(face) * 0.88f - U.sin(face) * 0.62f; }

    public float speed() { return U.len(vx, vz); }

    public boolean free() { return out <= 0 && dizzy <= 0; }

    void move(Rink r, float dt, boolean carries, float lookX, float lookZ) {
        // A lunge that meets nobody costs a moment to get going again.
        if (lunge > 0 && lunge <= dt) slow = Math.max(slow, 0.7f);
        lunge -= dt;
        slow -= dt;
        dizzy -= dt;
        blind -= dt;
        swing += dt;
        knocked += dt;
        if (knocked > 3) knocks = 0;
        since += dt;
        float ox = vx, oz = vz;
        float top = kind.speed * fit * (carries ? 0.93f : 1), push = kind.push * (0.6f + 0.4f * fit);
        float want = Math.min(1, U.len(wantX, wantZ));
        if (lunge > 0) {
            vx = lungeX;
            vz = lungeZ;
        } else if (dizzy > 0) {
            float k = (float) Math.exp(-2.2f * dt);
            vx *= k;
            vz *= k;
        } else {
            if (slow > 0) { top *= 0.42f; push *= 0.55f; }
            float tx = wantX * top, tz = wantZ * top, dx = tx - vx, dz = tz - vz, d = U.len(dx, dz);
            // Letting go means gliding on; steering means pushing off, and stopping takes the edges.
            float a = want < 0.08f ? 2.4f : push * (vx * tx + vz * tz < 0 ? 1.25f : 1);
            if (d > a * dt) { dx *= a * dt / d; dz *= a * dt / d; }
            vx += dx;
            vz += dz;
        }
        x += vx * dt;
        z += vz * dt;
        leanX = U.ease(leanX, (vx - ox) / dt, 9, dt);
        leanZ = U.ease(leanZ, (vz - oz) / dt, 9, dt);
        // Looks where it goes; when hardly moving, at the puck.
        float s = speed(), aim = s > 1.2f || lunge > 0 ? U.atan2(vx, vz) : U.atan2(lookX - x, lookZ - z);
        if (want > 0.3f && s > 0.3f && lunge <= 0) aim = U.atan2(vx * 0.4f + wantX * s * 0.6f, vz * 0.4f + wantZ * s * 0.6f);
        if (dizzy > 0) face += 9 * dt * U.sat(dizzy * 2) * (number % 2 == 0 ? 1 : -1);
        else {
            float t = U.turn(face, aim);
            face += U.clamp(t * 12, -11, 11) * dt;
        }
        float cut = (0.010f + 0.012f * U.sat(U.len(leanX, leanZ) / 16)) * s * dt * 14f * kind.weight;
        if (s > 0.6f) r.cut(x, z, Math.min(0.5f, cut));
    }
}
