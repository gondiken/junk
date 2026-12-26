package hoop.gfx;

import hoop.M;

/** Where the picture is seen from. Turns places on court into places on the screen. */
public final class Eye {
    public float x, y, z, yaw, pitch, fov = 34;
    public int w, h;
    private float cy, sy, cp, sp, fx, fy;
    /** Moves the middle of the picture, in parts of the screen's height. */
    public float shiftX, shiftY;
    /** The last place given to {@link #see}: on the screen in pixels from the top left, and how far away. */
    public float px, py, depth;

    /** Looks from (x, y, z) at a point; the hoop is towards smaller z. */
    public void aim(float x, float y, float z, float tx, float ty, float tz) {
        this.x = x;
        this.y = y;
        this.z = z;
        yaw = M.atan2(tx - x, z - tz);
        pitch = M.atan2(ty - y, M.len(tx - x, tz - z));
    }

    public void ready(int w, int h) {
        this.w = w;
        this.h = h;
        cy = M.cos(yaw);
        sy = M.sin(yaw);
        cp = M.cos(pitch);
        sp = M.sin(pitch);
        fy = 1 / (float) Math.tan(Math.toRadians(fov / 2));
        fx = fy * h / w;
    }

    /** Fills px, py, depth for a place. False if it is behind the eye. */
    public boolean see(float X, float Y, float Z) {
        float dx = X - x, dy = Y - y, dz = z - Z, a = dx * cy - dz * sy, f = dx * sy + dz * cy, d = f * cp + dy * sp, u = dy * cp - f * sp;
        depth = d;
        if (d < 0.05f) return false;
        px = (a / d * fx + 1) * 0.5f * w + shiftX * h;
        py = (1 - u / d * fy) * 0.5f * h + shiftY * h;
        return true;
    }

    /** Pixels to a metre at a distance. */
    public float scale(float d) { return fy * h * 0.5f / d; }
    public float rightX() { return cy; }
    public float rightZ() { return sy; }
    public float aheadX() { return sy * cp; }
    public float aheadY() { return sp; }
    public float aheadZ() { return -cy * cp; }
}
