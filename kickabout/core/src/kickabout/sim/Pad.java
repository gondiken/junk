package kickabout.sim;

/** What the thumbs are doing right now. World directions: mx along the pitch, mz across it (down the screen). */
public final class Pad {
    public float mx, mz;
    public boolean sprint, pass, shoot;
    boolean pPass, pShoot;
    float passT, shootT, passAgo = 9, shootAgo = 9, passHeld, shootHeld;
    boolean passDown, passUp, shootDown, shootUp;
    float idle;

    public float mag() { return (float) Math.sqrt(mx * mx + mz * mz); }

    void begin(float dt) {
        passDown = pass && !pPass; passUp = !pass && pPass;
        shootDown = shoot && !pShoot; shootUp = !shoot && pShoot;
        pPass = pass; pShoot = shoot;
        if (passDown) passT = 0;
        if (shootDown) shootT = 0;
        if (pass) passT += dt;
        if (shoot) shootT += dt;
        passAgo += dt; shootAgo += dt;
        if (passUp) { passAgo = 0; passHeld = passT; }
        if (shootUp) { shootAgo = 0; shootHeld = shootT; }
        idle = mag() > 0.12f ? 0 : idle + dt;
    }

    public void clear() {
        mx = mz = 0; sprint = pass = shoot = pPass = pShoot = false;
        passAgo = shootAgo = 9; passT = shootT = 0;
    }
}
