package knot.sim;

/**
 * A golf ball in the air and on the ground. Drag and lift follow wind-tunnel figures, the bounce follows Penner's
 * measurements of turf giving way under the ball, and spin is carried through all of it. The ball is drawn and
 * collides about five times life size, so it can be seen; its spin behaves like a real one's.
 */
public final class Ball {
    public static final float DT = 1 / 240f, R = 0.11f, CUP = 0.30f, PIN = 3.4f;
    /** A real ball's radius, for spin. */
    private static final float SR = 0.02135f;
    public static final int REST = 0, AIR = 1, ROLL = 2, SUNK = 3, LOST = 4;
    /** Things worth hearing or seeing, in order of happening. */
    public static final int BOUNCE = 1, WOOD = 2, SPRING = 3, SPLASH = 4, DROP = 5, LIP = 6, FLAG = 7, SAND = 8, BRASS = 9, GRASS = 10;

    public interface Ear { void heard(int what, float strength, float x, float y, float z, Prop on); }

    public final Hole hole;
    public Ear ear;
    public float x, y, z, vx, vy, vz;
    /** Spin, radians a second about each axis. */
    public float sx, sy, sz;
    public int state = REST;
    public float still, age;
    /** Last safe place on land, for a ball that is lost. */
    public float safeX, safeZ;
    /** A puff of air: speed each way and how long it still blows. */
    public float gustX, gustY, gustZ, gustLeft;
    public boolean steady; // no wind: for showing the plain shape of a shot
    public float liveliness = 1, drag = 1;
    /** 0 to 5: a steadier ball feels less of the wind. */
    public int gear;
    private boolean lipped;
    private final float[] g = new float[3];

    public Ball(Hole h) { hole = h; }

    public void place(float px, float pz) {
        x = px; z = pz;
        y = hole.height(px, pz) + R;
        vx = vy = vz = sx = sy = sz = 0;
        gustLeft = 0;
        state = REST;
        safeX = px; safeZ = pz;
        age = still = 0;
        lipped = false;
    }

    /** Sends it off: direction as a turn from straight down the hole (right is positive), speed, climb, backspin. */
    public void strike(float dir, float speed, float climb, float back) {
        float c = (float) Math.cos(climb), s = (float) Math.sin(dir), k = (float) Math.cos(dir);
        vx = s * c * speed; vz = -k * c * speed; vy = (float) Math.sin(climb) * speed;
        // Backspin turns about the axis to the right of the way it goes.
        sx = k * back; sz = s * back; sy = 0;
        state = climb < 0.02f ? ROLL : AIR;
        if (state == AIR) y += 0.02f;
        age = still = 0;
        lipped = false;
    }

    /** A swept hand of air, in metres a second. */
    public void gust(float gx, float gy, float gz, float seconds) { gustX = gx; gustY = gy; gustZ = gz; gustLeft = seconds; }

    public boolean moving() { return state == AIR || state == ROLL; }

    public void step() {
        if (!moving()) return;
        age += DT;
        if (state == AIR) fly(); else roll();
        if (gustLeft > 0) gustLeft -= DT;
        if (!moving()) return;
        if (hole.outside(x, z) || y < hole.water - 3) { lose(false); return; }
        if (age > 40) { state = REST; vx = vy = vz = 0; }
    }

    private void lose(boolean wet) {
        if (wet) tell(SPLASH, Math.min(1, speed() / 25), null);
        state = LOST;
    }

    public float speed() { return (float) Math.sqrt(vx * vx + vy * vy + vz * vz); }

    private void tell(int what, float s, Prop on) { if (ear != null) ear.heard(what, s, x, y, z, on); }

    // ---- In the air ------------------------------------------------------------------------------------------

    private void fly() {
        float ax = 0, ay = 0, az = 0;
        hole.ground(x, z, g);
        float up = y - R - Math.max(g[0], hole.water);
        if (!steady) {
            // Wind is slower near the ground.
            float k = (0.45f + 0.55f * Math.min(1, Math.max(0, up) / 14)) * (1 - 0.08f * gear);
            ax = hole.windX * k; az = hole.windZ * k;
        }
        if (gustLeft > 0) { ax += gustX; ay += gustY; az += gustZ; }
        for (int i = 0; i < hole.lifts.size(); i++) {
            float[] q = hole.lifts.get(i);
            float dx = x - q[0], dz = z - q[1], d = (dx * dx + dz * dz) / (q[2] * q[2]);
            if (d < 1 && y > q[4] - 1 && y < q[5]) ay += q[3] * (1 - d * d) * (1 - Noise.smooth(q[4] + (q[5] - q[4]) * 0.6f, q[5], y));
        }
        float rx = vx - ax, ry = vy - ay, rz = vz - az, v = (float) Math.sqrt(rx * rx + ry * ry + rz * rz) + 1e-4f;
        float w = (float) Math.sqrt(sx * sx + sy * sy + sz * sz), ratio = w * SR / Math.max(v, 4);
        float cd = 0.238f + 0.20f * Math.min(ratio, 0.6f), cl = Math.min(0.31f, 0.50f * (float) Math.pow(ratio + 1e-6f, 0.4));
        // Half the air's weight times the ball's face over its mass.
        float q = 0.0191f * hole.air * v;
        float fx = -q * cd * drag * rx, fy = -q * cd * drag * ry, fz = -q * cd * drag * rz;
        if (w > 1) {
            float lx = (sy * rz - sz * ry) / w, ly = (sz * rx - sx * rz) / w, lz = (sx * ry - sy * rx) / w;
            fx += q * cl * lx; fy += q * cl * ly; fz += q * cl * lz;
        }
        vx += fx * DT; vy += (fy - hole.gravity) * DT; vz += fz * DT;
        float slow = 1 - 0.045f * DT;
        sx *= slow; sy *= slow; sz *= slow;
        x += vx * DT; y += vy * DT; z += vz * DT;
        things();
        pin();
        hole.ground(x, z, g);
        float n = (float) Math.sqrt(1 + g[1] * g[1] + g[2] * g[2]);
        float dcx = x - hole.cupX, dcz = z - hole.cupZ;
        if (dcx * dcx + dcz * dcz < CUP * CUP && y - R < hole.cupY + 0.04f && vy < 0 && Math.hypot(vx, vz) < 6.5) { sink(); return; }
        if (hole.water > g[0] && y - R < hole.water) {
            y = hole.water + R;
            lose(true);
            return;
        }
        if ((y - g[0]) < R * n) bounce(-g[1] / n, 1 / n, -g[2] / n);
    }

    private void bounce(float nx, float ny, float nz) {
        y = g[0] + R * (float) Math.sqrt(1 + g[1] * g[1] + g[2] * g[2]);
        int on = hole.surface(x, z, g[0], (float) Math.hypot(g[1], g[2]));
        float vn = vx * nx + vy * ny + vz * nz;
        if (vn >= 0) return;
        float hit = -vn, e, mu, soft;
        switch (on) {
            case Hole.GREEN: e = 0.92f; mu = 0.42f; soft = 1; break;
            case Hole.FAIRWAY: e = 1.05f; mu = 0.38f; soft = 0.75f; break;
            case Hole.SAND: e = 0.12f; mu = 0.7f; soft = 1.6f; break;
            case Hole.SMOOTH: e = 1.35f; mu = 0.3f; soft = 0.2f; break;
            case Hole.DISC: e = 1.35f; mu = 0.25f; soft = 0; break;
            case Hole.ROCK: e = 1.35f; mu = 0.35f; soft = 0; break;
            default: e = 0.72f; mu = 0.5f; soft = 1; break;
        }
        // Turf dents, so a steep fast ball climbs out of its own mark.
        float hv = (float) Math.sqrt(Math.max(0, vx * vx + vy * vy + vz * vz - vn * vn));
        if (soft > 0 && hv > 0.5f) {
            float steep = (float) Math.atan2(hit, hv), tilt = Math.min(0.32f, 0.269f * speed() / 18.6f * steep / 0.775f * soft);
            float tx = (vx - vn * nx) / hv, ty = (vy - vn * ny) / hv, tz = (vz - vn * nz) / hv, c = (float) Math.cos(tilt), s = (float) Math.sin(tilt);
            nx = nx * c - tx * s; ny = ny * c - ty * s; nz = nz * c - tz * s;
            vn = vx * nx + vy * ny + vz * nz;
        }
        float cor = (hit < 20 ? 0.51f - 0.0375f * hit + 0.000903f * hit * hit : 0.12f) * e * liveliness;
        rebound(nx, ny, nz, vn, Math.min(cor, 0.75f), mu);
        tell(on == Hole.SAND ? SAND : on == Hole.DISC ? BRASS : on == Hole.ROUGH ? GRASS : BOUNCE, Math.min(1, hit / 16), null);
        if (on == Hole.DISC) carry(0.5f);
        if (on != Hole.ROCK) { safeX = x; safeZ = z; }
        float out = vx * nx + vy * ny + vz * nz;
        if (out < 0.55f || on == Hole.SAND && out < 1.2f) state = ROLL;
    }

    /** Leaves a surface with normal n: springs back by e, and grips by mu until it rolls. */
    private void rebound(float nx, float ny, float nz, float vn, float e, float mu) {
        float push = -(1 + e) * vn;
        // How fast the touching point slides, spin included.
        float ux = vx - vn * nx - SR * (sy * nz - sz * ny), uy = vy - vn * ny - SR * (sz * nx - sx * nz), uz = vz - vn * nz - SR * (sx * ny - sy * nx);
        float u = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (u > 1e-4f) {
            float j = Math.min(mu * push, u * 2 / 7f), jx = -ux / u * j, jy = -uy / u * j, jz = -uz / u * j;
            vx += jx; vy += jy; vz += jz;
            float k = -2.5f / SR;
            sx += k * (ny * jz - nz * jy); sy += k * (nz * jx - nx * jz); sz += k * (nx * jy - ny * jx);
        }
        vx += push * nx; vy += push * ny; vz += push * nz;
    }

    private void things() {
        for (int i = 0; i < hole.props.size(); i++) {
            Prop p = hole.props.get(i);
            float dx = x - p.x, dz = z - p.z, flat = dx * dx + dz * dz, far = Math.max(p.bodyR, p.postR) + R + 0.05f;
            if (p.kind == Prop.RIB) { rib(p); continue; }
            if (flat > far * far) continue;
            if (p.bodyR > 0) {
                float a = p.bodyR + R, b = p.bodyH + R, dy = y - p.y - p.bodyY, q = flat / (a * a) + dy * dy / (b * b);
                boolean cap = p.kind == Prop.TOADSTOOL;
                if (q < 1 && (!cap || dy > -0.25f * b)) {
                    float nx = dx / (a * a), ny = dy / (b * b), nz = dz / (a * a), l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-6f;
                    nx /= l; ny /= l; nz /= l;
                    float out = (1 / (float) Math.sqrt(q + 1e-6f) - 1), vn = vx * nx + vy * ny + vz * nz;
                    x += dx * out; y += dy * out; z += dz * out;
                    if (vn < 0) {
                        if (cap) {
                            // A cap throws the ball back at least as fast as it came.
                            rebound(nx, ny, nz, vn, Math.max(0.95f, Math.min(4, 7.5f / -vn)), 0.15f);
                            sx *= 0.4f; sy *= 0.4f; sz *= 0.4f;
                            tell(SPRING, Math.min(1, 0.4f - vn / 25), p);
                        } else {
                            rebound(nx, ny, nz, vn, p.spring, 0.3f);
                            if (vn < -0.6f) tell(p.kind == Prop.BUSH ? GRASS : WOOD, Math.min(1, -vn / 25), p);
                        }
                        p.knocked = 0;
                    }
                }
            }
            float r = p.postR + R;
            if (p.postR > 0 && flat < r * r && y < p.y + p.postH + R) {
                float d = (float) Math.sqrt(flat) + 1e-5f, over = p.y + p.postH - (y - R);
                if (over < 0.35f && vy <= 0 && p.kind != Prop.ROUND && p.kind != Prop.CONE && p.kind != Prop.POPLAR && p.kind != Prop.TOADSTOOL) {
                    // Came down on the flat top.
                    float vn = vy;
                    y = p.y + p.postH + R;
                    rebound(dx / d * 0.05f, 0.9987f, dz / d * 0.05f, vn, 0.5f, 0.3f);
                    if (vy < 0.7f) { vx += dx / d * 0.4f; vz += dz / d * 0.4f; vy = 0.7f; }
                    if (vn < -0.8f) tell(p.kind == Prop.GEAR ? BRASS : WOOD, Math.min(1, -vn / 25), p);
                } else {
                    float nx = dx / d, nz = dz / d, vn = vx * nx + vz * nz;
                    x = p.x + nx * r; z = p.z + nz * r;
                    if (vn < 0) {
                        rebound(nx, 0, nz, vn, Math.max(0.4f, p.spring), 0.3f);
                        if (vn < -0.4f) tell(p.kind == Prop.GEAR ? BRASS : WOOD, Math.min(1, -vn / 20), p);
                        p.knocked = 0;
                    }
                }
            }
        }
    }

    /** A rib is an arch of bone: twelve straight bits, tested as rods. */
    private void rib(Prop p) {
        float dx = x - p.x, dz = z - p.z, s = p.size;
        if (dx * dx + dz * dz > 1.4f * s * s || y > p.y + 1.4f * s) return;
        float c = (float) Math.cos(p.turn), n = (float) Math.sin(p.turn), lx = dx * c - dz * n, lz = dx * n + dz * c, ly = y - p.y;
        double t = Math.atan2((ly + 0.12f * s) / 1.15f, lx);
        if (t < 0) t = t < -1.57 ? Math.PI : 0;
        float qx = (float) Math.cos(t) * s, qy = ((float) Math.sin(t) * 1.15f - 0.12f) * s, qz = 0.12f * (float) Math.sin(t) * s;
        float ex = lx - qx, ey = ly - qy, ez = lz - qz, d = (float) Math.sqrt(ex * ex + ey * ey + ez * ez) + 1e-5f, r = 0.09f * s + R;
        if (d > r) return;
        ex /= d; ey /= d; ez /= d;
        float nx = ex * c + ez * n, nz = -ex * n + ez * c, vn = vx * nx + vy * ey + vz * nz;
        x += nx * (r - d); y += ey * (r - d); z += nz * (r - d);
        if (vn < 0) {
            rebound(nx, ey, nz, vn, 0.5f, 0.3f);
            if (vn < -0.4f) tell(WOOD, Math.min(1, -vn / 20), p);
        }
    }

    /** The flagstick. */
    private void pin() {
        float dx = x - hole.cupX, dz = z - hole.cupZ, d2 = dx * dx + dz * dz, r = R + 0.035f;
        if (d2 > r * r || y > hole.cupY + PIN || y < hole.cupY - 0.5f) return;
        float d = (float) Math.sqrt(d2) + 1e-5f, vn = (vx * dx + vz * dz) / d;
        if (vn >= 0) return;
        float sp = (float) Math.hypot(vx, vz);
        // The stick gives, and takes most of the pace away.
        vx = (vx - 1.25f * vn * dx / d) * 0.3f; vz = (vz - 1.25f * vn * dz / d) * 0.3f; vy *= 0.6f;
        sx *= 0.2f; sy *= 0.2f; sz *= 0.2f;
        x = hole.cupX + dx / d * r; z = hole.cupZ + dz / d * r;
        if (sp > 0.8f) tell(FLAG, Math.min(1, sp / 20), null);
    }

    // ---- On the ground ---------------------------------------------------------------------------------------

    private void roll() {
        hole.ground(x, z, g);
        float slope = (float) Math.hypot(g[1], g[2]), sp = (float) Math.hypot(vx, vz);
        if (hole.water > g[0] + R * 0.5f) { lose(true); return; }
        int on = hole.surface(x, z, g[0], slope);
        float grip;
        switch (on) {
            case Hole.GREEN: grip = 0.062f; break;
            case Hole.FAIRWAY: grip = 0.15f; break;
            case Hole.SAND: grip = 0.85f; break;
            case Hole.SMOOTH: grip = 0.055f; break;
            case Hole.DISC: grip = 0.035f; break;
            case Hole.ROCK: grip = 0.06f; break;
            default: grip = 0.24f; break;
        }
        float bx = 0, bz = 0;
        if (on == Hole.DISC) {
            float[] w = plate();
            if (w != null) { bx = -(z - w[1]) * w[3]; bz = (x - w[0]) * w[3]; }
        }
        grip *= 1 + sp * (on == Hole.DISC || on == Hole.ROCK ? 0.02f : 0.075f);
        float gr = hole.gravity, k = 5 / 7f * gr / (1 + slope * slope);
        float ax = -g[1] * k, az = -g[2] * k;
        // Rolling drag, measured against the ground, which may itself be turning.
        float rx = vx - bx, rz = vz - bz, rs = (float) Math.hypot(rx, rz), lose = grip * gr * DT;
        if (rs > lose) { vx -= rx / rs * lose; vz -= rz / rs * lose; }
        else if (slope * 5 / 7f < grip) { vx = bx; vz = bz; ax = az = 0; }
        if (gustLeft > 0) { ax += gustX * 0.05f; az += gustZ * 0.05f; }
        vx += ax * DT; vz += az * DT;
        float ox = x, oz = z, was = g[0], wasUp = vx * g[1] + vz * g[2];
        x += vx * DT; z += vz * DT;
        hole.ground(x, z, g);
        // Over a brow faster than gravity can pull it down, the ball takes off.
        float rise = (g[0] - was) / DT;
        if (rise < wasUp - gr * DT * 3 && sp > 1.5f) {
            vy = wasUp;
            y += vy * DT;
            state = AIR;
            sx = vz / SR; sz = -vx / SR; sy = 0;
            return;
        }
        vy = 0;
        y = g[0] + R * (float) Math.sqrt(1 + g[1] * g[1] + g[2] * g[2]);
        sx = vz / SR; sz = -vx / SR;
        if (on != Hole.ROCK && on != Hole.DISC && slope < 0.5f) { safeX = x; safeZ = z; }
        things();
        if (y > g[0] + R + 0.3f) { state = AIR; return; }
        if (cup(ox, oz, sp)) return;
        if (sp < 0.09f && on != Hole.DISC && slope * 5 / 7f < grip * 1.02f) {
            still += DT;
            if (still > 0.12f) { state = REST; vx = vz = 0; }
        } else still = 0;
    }

    private float[] plate() {
        for (int i = 0; i < hole.discs.size(); i++) {
            float[] q = hole.discs.get(i);
            if ((x - q[0]) * (x - q[0]) + (z - q[1]) * (z - q[1]) < q[2] * q[2]) return q;
        }
        return null;
    }
    private void carry(float share) {
        float[] w = plate();
        if (w == null) return;
        vx += (-(z - w[1]) * w[3] - vx) * share * 0.4f; vz += ((x - w[0]) * w[3] - vz) * share * 0.4f;
    }

    private boolean cup(float ox, float oz, float sp) {
        float dx = x - hole.cupX, dz = z - hole.cupZ;
        if (dx * dx + dz * dz > CUP * CUP || sp < 1e-3f) { if (dx * dx + dz * dz > 4 * CUP * CUP) lipped = false; return false; }
        // How far off the middle it crosses, and whether it has time to fall in.
        float off = Math.abs((dx * vz - dz * vx) / sp), chord = 2 * (float) Math.sqrt(Math.max(0, CUP * CUP - off * off));
        float most = Math.max(0.25f, (chord - R * 0.7f) * (float) Math.sqrt(hole.gravity / (2 * R)));
        if (sp < most || sp < 0.6f) { sink(); return true; }
        if (!lipped) {
            lipped = true;
            float side = Math.signum(dx * vz - dz * vx), bend = 0.55f * (off / CUP) * side, c = (float) Math.cos(bend), s = (float) Math.sin(bend);
            float ux = vx * c - vz * s, uz = vx * s + vz * c;
            vx = ux * 0.72f; vz = uz * 0.72f;
            tell(LIP, Math.min(1, sp / 6), null);
        }
        return false;
    }

    private void sink() {
        state = SUNK;
        x = hole.cupX; z = hole.cupZ; y = hole.cupY - 0.12f;
        vx = vy = vz = 0;
        tell(DROP, 1, null);
    }
}
