package cut.gfx;

/** One of the creatures who fly the kites: a cut-paper puppet beside its spool. */
public final class Beast {
    private static final String[] NAME = {"cat", "bird", "otter", "hare", "goat", "fox", "owl", "tort"};
    /** For each: neck, shoulder and tail on the body's cut, dots from its upper left; the eye on the head's cut and its size. */
    private static final float[][] JOINT = {
        {140, 58, 158, 138, 62, 232, 158, 130, 15}, {146, 54, 150, 130, 88, 214, 146, 124, 18}, {140, 46, 156, 130, 74, 232, 156, 126, 16}, {152, 56, 160, 140, 62, 224, 154, 196, 18},
        {152, 50, 160, 134, 66, 150, 150, 122, 16}, {138, 50, 152, 134, 64, 232, 158, 128, 17}, {134, 60, 150, 130, 82, 214, 120, 124, 27}, {160, 104, 168, 150, 44, 240, 172, 166, 20}};

    public int kind;
    public Art.Paper paper;
    public int accent = 0xf2e2c4;
    public float x, y, flip = 1, size = 0.6f;
    /** Turn of the spool, and how it feels: up for joy, below 0 for gloom. */
    public float spin, mood;
    /** The fur around the eyes. */
    private static final int[] FUR = {0xdcd6cc, 0x2f4f86, 0x7a5535, 0xa87a50, 0xc9b48e, 0xd08a35, 0x9a948c, 0xe9e2c8};
    /** So that two of a kind do not move as one. */
    public float quirk;
    /** It has read the other side, and shows it: eyes closed, smiling. */
    public boolean smug;
    private float grin, cheer, head = 0.6f, tail, time, hop, blink = 2;

    public void step(float dt, float kx, float ky, float reel) {
        time += dt;
        spin += reel * dt;
        float s = size / 100, nx = x, ny = y + 215 * s;
        float a = (float) Math.atan2(ky - ny, (kx - nx) * flip);
        float want = mood < -0.2f - 0.25f * quirk ? -0.35f + 0.3f * quirk : Math.max(-0.25f, Math.min(1.05f, a * 0.8f - 0.12f));
        head += (want - head) * Math.min(1, dt * 7);
        tail = (float) Math.sin(time * (mood > 0.2f ? 7 : 1.7f) + kind) * (mood > 0.2f ? 0.22f : 0.10f);
        mood *= (float) Math.exp(-dt * 0.35f);
        hop = mood > 0.25f ? Math.abs((float) Math.sin(time * (7 - 1.6f * quirk) + quirk)) * 0.35f * mood : 0;
        grin += ((smug ? 1 : 0) - grin) * Math.min(1, dt * 6);
        cheer += ((mood > 0.3f ? 1 : 0) - cheer) * Math.min(1, dt * 8);
        blink -= dt;
        if (blink < -0.14f) blink = 1.4f + 2.2f * Math.abs((float) Math.sin(time * 3.1f + kind));
    }

    private void part(Art art, String p, float px, float py, float a, boolean shade) {
        Art.Cut c = art.get(NAME[kind] + "." + p);
        if (shade) art.shade(c, px + 0.09f, py - 0.08f, size, a, flip, 0x1c1420, 0.30f);
        else art.lay(c, paper, px, py, size, a, flip, 0xffffff, accent, 1);
    }

    public void draw(Art art, Art.Paper plain, Art.Paper wood, int thread) {
        float[] j = JOINT[kind];
        Art.Cut b = art.get(NAME[kind] + ".body");
        float s = size / 100, breath = 0.012f * (float) Math.sin(time * 2.2f), by = y + hop;
        float ox = x - 0.86f * flip * size / 0.6f, bx = -b.ax * b.w, top = b.ay * b.h;
        float nx = ox + (bx + j[0]) * s * flip, ny = by + (top - j[1]) * s * (1 + breath);
        float shx = ox + (bx + j[2]) * s * flip, shy = by + (top - j[3]) * s;
        float tx = ox + (bx + j[4]) * s * flip, ty = by + (top - j[5]) * s;
        for (int q = 0; q < 2; q++) {
            boolean sh = q == 0;
            part(art, "tail", tx, ty, tail * flip, sh);
            part(art, "body", ox, by, breath * flip, sh);
        }
        // The spool on its post, then the arm that turns it.
        float r = size / 0.6f, px = x, py = y + 0.78f * r;
        Art.Cut post = art.get("post"), spool = art.get("spool");
        art.shade(post, px + 0.08f, y + 0.34f * r, 0.5f * r, 0, 1, 0x1c1420, 0.3f);
        art.lay(post, wood, px, y + 0.36f * r, 0.52f * r, 0, 1, 0xffffff, 0xf2e2c4, 1);
        art.shade(spool, px + 0.09f, py - 0.08f, 0.42f * r, spin, 1, 0x1c1420, 0.3f);
        art.lay(spool, wood, px, py, 0.42f * r, spin, 1, 0xffffff, thread, 1);
        float gx = px + 0.2f * r * (float) Math.cos(spin), gy = py + 0.2f * r * (float) Math.sin(spin);
        // In joy the paw leaves the spool and waves.
        float aa = (float) Math.atan2(gy - shy, (gx - shx) * flip);
        aa += (1.05f + 0.35f * (float) Math.sin(time * (11 - 3 * quirk) + quirk * 2) - aa) * cheer;
        part(art, "arm", shx, shy, aa * flip, true);
        part(art, "arm", shx, shy, aa * flip, false);
        float ha = head * flip;
        part(art, "head", nx, ny, ha, true);
        part(art, "head", nx, ny, ha, false);
        if (blink < 0 || mood < -0.45f - 0.3f * quirk || cheer > 0.3f || grin > 0.5f) {
            Art.Cut h = art.get(NAME[kind] + ".head"), lid = art.get("disc");
            float ex = (j[6] - h.ax * h.w) * s * flip, ey = (h.ay * h.h - j[7]) * s, c = (float) Math.cos(ha), z = (float) Math.sin(ha);
            for (int e = 0; e < (kind == 6 ? 2 : 1); e++) {
                float fx = ex + e * 56 * s * flip, mx = nx + fx * c - ey * z, my = ny + fx * z + ey * c, w = j[8] * s;
                art.shade(lid, mx, my, size * j[8] / 46, ha, 1, FUR[kind], 1);
                // A closed eye is one dark stroke: arched up for joy, down for sleep and gloom.
                Art.Cut t = art.get("thread");
                float up = cheer > 0.3f || grin > 0.5f ? 1 : -1, ax = 0, ay = 0;
                for (int i = 0; i <= 8; i++) {
                    float u = i / 4f - 1, lx = u * w * 0.95f, ly = up * (0.45f - 0.8f * u * u) * w * 0.75f, qx = mx + lx * c - ly * z, qy = my + lx * z + ly * c;
                    if (i > 0) {
                        float dx = qx - ax, dy = qy - ay, l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-5f, bold = 0.030f * size / 0.6f * (1.15f - 0.5f * u * u);
                        art.strand(t, plain, ax, ay, -dy / l * bold, dx / l * bold, qx, qy, -dy / l * bold, dx / l * bold, 0.1f, 0.12f, 0x2a2024, 1);
                    }
                    ax = qx; ay = qy;
                }
            }
        }
    }

    /** Only the face, for signs. */
    public void face(Art art, float px, float py, float size, float a) {
        Art.Cut c = art.get(NAME[kind] + ".head");
        float s = size / 100, ox = px - (0.5f - c.ax) * c.w * s * flip, oy = py - (c.ay - 0.55f) * c.h * s;
        art.shade(c, ox + 0.05f, oy - 0.06f, size, a, flip, 0x1c1420, 0.3f);
        art.lay(c, paper, ox, oy, size, a, flip, 0xffffff, accent, 1);
    }
}
