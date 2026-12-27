package nose.game;

import nose.gfx.M;
import nose.gfx.Stage;
import nose.gfx.V;

/** One face as it is seen: a head, what it wears, and everything that moves on it. Set the wishes, call step, then draw. */
public final class Face {
    public static final int HAIR = 0, EYE_L = 1, EYE_R = 2, NOSE = 3, CHEEK_L = 4, CHEEK_R = 5, TEETH = 6, SLOTS = 7;
    private static final int G = 72, RING = 44, AROUND = 10;

    public final Heads.Head head; private final Stage st;
    /** What sits in each place, like "nose-pear", or null. */
    public final String[] worn = new String[SLOTS];
    /** How loose each part is, 0 to 1. */
    public final float[] loose = new float[SLOTS];
    /** Where the head is, how large, and which way it is turned (radians). */
    public float x, y, z, size = 1, yaw, pitch, roll, squash;
    // wishes and what they have come to
    public float open, pucker, smile, gazeX, gazeY, lidL = 1, lidR = 1, browL, browR, slantL, slantR, stare = 1, bulgeL, bulgeR, tongue;
    private float oOpen, oPucker, oSmile, oGx, oGy, oLidL = 1, oLidR = 1, oBl, oBr, oSl, oSr, oStare = 1, oBuL, oBuR, vOpen, vBuL, vBuR, vSquash, oSquash;
    public float swiftness = 18, blink, clock;
    /** Springs of the parts: how far each is from its place, and its speed. */
    private final float[] sp = new float[SLOTS * 3], sv = new float[SLOTS * 3], turnA = new float[SLOTS], turnV = new float[SLOTS]; private float hx, hy, hvx, hvy, lastX, lastY, lastYaw, lastPitch; private boolean started;
    private final Stage.Bend bend = new Stage.Bend(); private final float[] front = new float[G * G]; private float reach;
    private final Stage.Shape lips; public final float[] base = new float[16];
    /** How much smaller the hair is, so that it doesn't hide what is behind. */
    public float trim = 1;
    private final float[] skin = new float[3];

    public Face(Stage st, String name) {
        this.st = st; head = Heads.of(name); short[] f = new short[RING * AROUND * 6]; int k = 0;
        for (int i = 0; i < RING; i++) for (int j = 0; j < AROUND; j++) { int a = i * AROUND + j, b = i * AROUND + (j + 1) % AROUND, c = (i + 1) % RING * AROUND + j, d = (i + 1) % RING * AROUND + (j + 1) % AROUND; f[k++] = (short) a; f[k++] = (short) b; f[k++] = (short) d; f[k++] = (short) a; f[k++] = (short) d; f[k++] = (short) c; }
        lips = st.loose(RING * AROUND, f); measure();
    }

    /** Learns how far in front the skin is at every place. */
    private void measure() {
        float[] v = st.corners("head-" + head.name); reach = 0; float low = 0; for (int i = 0; i < v.length; i += 13) if (v[i + 12] < .001f) low = Math.min(low, v[i + 1]); head.chin = low + .12f; for (int i = 0; i < v.length; i += 13) if (v[i + 12] < .001f) reach = Math.max(reach, Math.max(Math.abs(v[i]), Math.abs(v[i + 1]))); reach *= 1.02f; java.util.Arrays.fill(front, 9);
        int[] hit = new int[G * G]; for (int i = 0; i < v.length; i += 13) { if (v[i + 2] > .1f || v[i + 12] > .001f) continue; int a = (int) ((v[i] / reach * .5f + .5f) * (G - 1) + .5f), b = (int) ((v[i + 1] / reach * .5f + .5f) * (G - 1) + .5f); int o = b * G + a; if (hit[o]++ == 0) front[o] = v[i + 2]; else front[o] = Math.min(front[o], v[i + 2]); }
        for (int r = 0; r < G; r++) { float[] n = front.clone(); boolean gap = false; for (int b = 0; b < G; b++) for (int a = 0; a < G; a++) if (front[b * G + a] > 8) { gap = true; float s = 0; int c = 0; for (int d = -1; d <= 1; d++) for (int e = -1; e <= 1; e++) { int p = a + d, q = b + e; if (p < 0 || q < 0 || p >= G || q >= G || front[q * G + p] > 8) continue; s += front[q * G + p]; c++; } if (c > 0) n[b * G + a] = s / c; } System.arraycopy(n, 0, front, 0, n.length); if (!gap) break; }
        float[] n = front.clone(); for (int b = 1; b < G - 1; b++) for (int a = 1; a < G - 1; a++) { float s = 0; for (int d = -1; d <= 1; d++) for (int e = -1; e <= 1; e++) s += front[(b + e) * G + a + d]; n[b * G + a] = s / 9; } System.arraycopy(n, 0, front, 0, n.length);
    }
    /** The depth of the skin at x, y. */
    public float skin(float px, float py) {
        float a = V.clamp((px / reach * .5f + .5f) * (G - 1), 0, G - 1.001f), b = V.clamp((py / reach * .5f + .5f) * (G - 1), 0, G - 1.001f); int i = (int) a, j = (int) b; float u = a - i, v = b - j, d = (front[j * G + i] * (1 - u) + front[j * G + i + 1] * u) * (1 - v) + (front[(j + 1) * G + i] * (1 - u) + front[(j + 1) * G + i + 1] * u) * v;
        float mx = px / 1.25f, my = (py - head.mouthY) / 1.25f, r = mx * mx + my * my; return d + .42f * oPucker * (float) Math.exp(-r * 6);
    }

    /** Where a part sits on the head, before the head is placed. */
    public void place(int slot, float[] o) {
        switch (slot) {
            case HAIR: o[0] = 0; o[1] = head.hairY; o[2] = head.hairZ; break;
            case EYE_L: case EYE_R: { float s = slot == EYE_L ? -1 : 1, r = slot == EYE_L ? 1 : head.eye2; o[0] = s * head.eyeX; o[1] = head.eyeY + (1 - r) * .3f; o[2] = skin(o[0], o[1]) + head.eyeR * r * .24f; break; }
            case NOSE: o[0] = .02f; o[1] = head.noseY; o[2] = skin(0, head.noseY) - .17f * head.noseS; break;
            case CHEEK_L: case CHEEK_R: { float s = slot == CHEEK_L ? -1 : 1; o[0] = s * head.cheekX; o[1] = head.cheekY; o[2] = skin(o[0] * .96f, o[1]) - .04f; break; }
            default: o[0] = 0; o[1] = head.mouthY; o[2] = skin(0, head.mouthY); break;
        }
    }
    /** Where a part is in the scene now. */
    public void where(int slot, float[] o) { place(slot, o); M.at(base, o[0], o[1], o[2], o); }
    public void mouth(float[] o) { M.at(base, 0, head.mouthY, skin(0, head.mouthY) - .1f, o); }

    /** Pushes a part: it swings back. */
    public void push(int slot, float dx, float dy, float dz, float spin) { sv[slot * 3] += dx; sv[slot * 3 + 1] += dy; sv[slot * 3 + 2] += dz; turnV[slot] += spin; if (slot == HAIR) { hvx += dx * .6f; hvy += dy * .4f; } }
    public void jolt(float s) { vSquash += s; }

    public void step(float dt) {
        clock += dt; float k = 1 - (float) Math.exp(-swiftness * dt), q = 1 - (float) Math.exp(-9 * dt);
        int m = Math.max(1, (int) Math.ceil(dt * 240)); float h = dt / m;
        if (!started) { lastX = x; lastY = y; lastYaw = yaw; lastPitch = pitch; started = true; }
        float ax = (x - lastX + (yaw - lastYaw) * .6f) / dt, ay = (y - lastY + (pitch - lastPitch) * -.6f) / dt; lastX = x; lastY = y; lastYaw = yaw; lastPitch = pitch; ax = V.clamp(ax, -14, 14); ay = V.clamp(ay, -14, 14);
        for (int s = 0; s < m; s++) {
            vOpen += ((open - oOpen) * 900 - vOpen * 38) * h; oOpen += vOpen * h; vBuL += ((bulgeL - oBuL) * 500 - vBuL * 19) * h; oBuL += vBuL * h; vBuR += ((bulgeR - oBuR) * 500 - vBuR * 19) * h; oBuR += vBuR * h; vSquash += ((squash - oSquash) * 420 - vSquash * 15) * h; oSquash += vSquash * h;
            hvx += (-hx * 95 - hvx * 7 - ax * 9) * h; hvy += (-hy * 95 - hvy * 7 - ay * 9) * h; hx += hvx * h; hy += hvy * h;
            for (int i = 0; i < SLOTS; i++) { float st = 520 - 400 * loose[i], da = 20 - 13 * loose[i], lag = .4f + 2.4f * loose[i]; for (int c = 0; c < 3; c++) { float a = c == 0 ? ax : c == 1 ? ay : 0; int o = i * 3 + c; sv[o] += (-sp[o] * st - sv[o] * da - a * lag) * h; sp[o] += sv[o] * h; } turnV[i] += (-turnA[i] * st * .8f - turnV[i] * da * .7f - ax * lag * 1.4f) * h; turnA[i] += turnV[i] * h; }
        }
        oPucker += (pucker - oPucker) * q; oSmile += (smile - oSmile) * q; oGx += (gazeX - oGx) * k * 1.0f; oGy += (gazeY - oGy) * k; oBl += (browL - oBl) * q; oBr += (browR - oBr) * q; oSl += (slantL - oSl) * q; oSr += (slantR - oSr) * q; oStare += (stare - oStare) * q; oLidL += (lidL - oLidL) * k; oLidR += (lidR - oLidR) * k; if (blink > 0) blink -= dt;
        if (Math.abs(hx) > 1.2f) hx = Math.signum(hx) * 1.2f; if (Math.abs(hy) > 1.2f) hy = Math.signum(hy) * 1.2f;
    }

    private final float[] p = new float[3], w = new float[3];
    private float[] part(int slot) { place(slot, p); float[] m = base.clone(); M.move(m, p[0] + sp[slot * 3], p[1] + sp[slot * 3 + 1] - .10f * loose[slot], p[2] + sp[slot * 3 + 2] - .05f * loose[slot]); return m; }

    public void draw() {
        java.util.Arrays.fill(base, 0); base[0] = base[5] = base[10] = base[15] = 1; M.move(base, x, y, z); M.size(base, size);
        body(); M.yaw(base, yaw); M.pitch(base, pitch); M.roll(base, roll); float q = V.clamp(oSquash, -.35f, .35f); M.move(base, 0, -1.3f, 0); M.size(base, 1 + q * .5f, 1 - q, 1 + q * .5f); M.move(base, 0, 1.3f, 0);
        // the skin
        float mo = V.clamp(oOpen, 0, 1.25f), mw = head.mouthW * (1 - .72f * oPucker) * (.92f + .12f * Math.max(0, oSmile)) * (.80f + .20f * mo), mh = head.mouthH * mo * (1 - .55f * oPucker); boolean gap = mh > .05f;
        bend.mx = 0; bend.my = head.mouthY; bend.mw = mw * 1.0f; bend.mh = gap ? mh * 1.0f : 0; bend.pucker = oPucker; if (!gap) bend.mh = 0; bend.mw = gap ? mw : .001f;
        cheek(0, -1, oBuL); cheek(1, 1, oBuR); st.add("head-" + head.name, base).bend = bend; M.at(base, 0, 0, .1f, w);
        // the mouth
        lip(mw, mh, gap);
        if (gap) { float d = skin(0, head.mouthY); float[] m = base.clone(); M.move(m, 0, head.mouthY, d + .04f); M.size(m, mw * 1.08f, mh * 1.08f, .95f); st.add("maw", m).shade = false;
            m = base.clone(); M.move(m, 0, head.mouthY - mh * .62f + .04f * V.sin(clock * 3), d + .16f - .26f * tongue); M.pitch(m, .15f + .35f * tongue); M.size(m, Math.min(1, mw * 1.35f), 1, 1 + .5f * tongue); Stage.Item t = st.add("tongue", m); t.shade = false; teeth(mw, mh, d); }
        if (head.ears != null) for (int s = -1; s <= 1; s += 2) { float[] m = base.clone(); M.move(m, s * 1.36f, .10f, .0f); if (s < 0) M.size(m, -1, 1, 1); st.add(head.ears, m); m = base.clone(); M.move(m, s * 1.44f, -.62f, -.42f); M.roll(m, hx * .5f); if (s < 0) M.size(m, -1, 1, 1); st.add("cherries", m); }
        for (int s = 0; s < 2; s++) { eye(s); brow(s); }
        if (worn[NOSE] != null) { float[] m = part(NOSE); M.roll(m, turnA[NOSE]); M.size(m, head.noseS); st.add(worn[NOSE], m); M.at(m, 0, 0, 0, w); st.round(w[0], w[1], w[2], .27f * size * head.noseS); }
        for (int s = CHEEK_L; s <= CHEEK_R; s++) if (worn[s] != null) { float side = s == CHEEK_L ? -1 : 1, b = s == CHEEK_L ? oBuL : oBuR; float[] m = part(s); M.move(m, side * .10f * b, 0, -.14f * b); M.roll(m, turnA[s] + side * .28f); M.yaw(m, side * .42f); float g = head.cheekS * (1 + .30f * b); M.size(m, s == CHEEK_L ? -g : g, g, g); st.add(worn[s], m); M.at(m, 0, 0, 0, w); st.round(w[0], w[1], w[2], .42f * size * g);
            if (worn[s].equals("cheek-apple") && s == CHEEK_L) { m = part(s); M.move(m, -.17f, .02f, -.36f); Stage.Item i = st.add("worm", m); i.sx = .5f * V.sin(clock * 2.1f) * .1f + hx * .3f; i.sy = .02f * V.sin(clock * 3.3f); } }
        if (worn[HAIR] != null) { float[] m = part(HAIR); M.roll(m, turnA[HAIR] * .5f + hx * .10f); M.size(m, head.hairS * trim); if (worn[HAIR].equals("hair-lettuce")) M.move(m, 0, .13f, .10f); Stage.Item i = st.add(worn[HAIR], m); i.sx = hx; i.sy = hy; i.sw = .16f * V.sin(clock * 1.7f); }
    }

    private void cheek(int i, float s, float b) { float cx = s * head.cheekX * .93f, cy = head.cheekY; bend.bulge[i * 4] = cx; bend.bulge[i * 4 + 1] = cy; bend.bulge[i * 4 + 2] = skin(cx, cy); bend.bulge[i * 4 + 3] = .30f * b; }

    private void body() {
        float[] m = base.clone(); if (head.neck == null) return; float c = head.chin; M.move(m, x * 0, c - .19f, .10f); st.add(head.neck, m); m = base.clone(); M.move(m, 0, c - .70f, .15f); st.add(head.collar, m); for (int s = -1; s <= 1; s += 2) { m = base.clone(); M.move(m, s * 1.55f, c - 1.66f, .10f); M.roll(m, s * .5f); st.add(head.shoulder, m); }
    }

    private void eye(int s) {
        int slot = s == 0 ? EYE_L : EYE_R; if (worn[slot] == null) return; float r = head.eyeR * (s == 0 ? 1 : head.eye2), lid = blink > 0 ? .02f : s == 0 ? oLidL : oLidR; float[] m = part(slot); M.roll(m, turnA[slot] * .6f); M.size(m, r); M.size(m, 1, 1.05f, .85f);
        M.at(m, 0, 0, 0, w); st.round(w[0], w[1], w[2], r * size * .98f); eyeball(st, worn[slot], m, oGx, oGy, lid < .22f ? 0 : oStare);
        // the lid turns from open (1.25: up and back) to shut
        float[] l = m.clone(); float a = -1.05f + 1.62f * (1 - V.clamp(lid, 0, 1.2f)); M.pitch(l, a); Stage.Item i = st.add("lid", l); tint(i, head.lid); if (head.lashes) st.add("lashes", l);
        if (lid < .6f) { float[] b = m.clone(); M.size(b, .995f); M.pitch(b, Math.min(a, -.95f)); tint(st.add("lid", b), head.lid); b = m.clone(); M.size(b, .997f); M.pitch(b, (a - 1.0f) * .5f); tint(st.add("lid", b), head.lid); }
        if (lid < .45f) { l = m.clone(); M.size(l, 1, -1, 1); M.pitch(l, -1.05f + 1.10f * (1 - lid / .45f)); tint(st.add("lid", l), head.lid); }
    }
    /** An eye by itself, looking along gx, gy; also used when it flies. */
    public static void eyeball(Stage st, String kind, float[] m, float gx, float gy, float big) {
        String iris = "iris-" + kind.substring(4); String ball = kind.replace("eye-", "ball-"); st.add(st.has(ball) ? ball : "eyeball", m); if (big <= 0) return; float[] i = m.clone(); M.face(i, gx, gy, -1); M.move(i, 0, 0, -.80f); M.size(i, big, big, 1); st.add(st.has(iris) ? iris : "iris-plain", i);
    }
    private static void tint(Stage.Item i, float[] c) { i.r = c[0] / .82f; i.g = c[1] / .82f; i.b = c[2] / .82f; }

    private void brow(int s) {
        float d = s == 0 ? -1 : 1, up = s == 0 ? oBl : oBr, sl = s == 0 ? oSl : oSr, bx = d * (head.eyeX + .06f), by = head.browY + up * .26f; float[] m = base.clone(); M.move(m, bx, by, skin(bx, Math.min(by, reach * .72f)) - .09f - .03f * Math.abs(sl)); M.yaw(m, d * .30f); M.roll(m, d * (.10f - sl * .55f)); M.size(m, (s == 0 ? -1 : 1) * head.browS, head.browS * (1 - .5f * sl), head.browS); st.add(head.brow, m);
    }

    private void lip(float mw, float mh, boolean gap) {
        float[] v = lips.v(), c = st.corners("eyeball"); float open = gap ? 1 : 0, rr = .115f * (mw * .5f + .5f * head.mouthW) / .74f * (1 + .35f * oPucker), g = Math.max(mh, .035f);
        for (int i = 0; i < RING; i++) {
            float a = i * 6.2831853f / RING, ca = V.cos(a), sa = V.sin(a), x0 = mw * 1.02f * ca, bow = oSmile * .24f * (ca * ca - .35f) * (mw / head.mouthW), lob = 1 + .16f * oPucker * V.cos(7 * a), y0 = head.mouthY + g * 1.02f * sa * (1 + .10f * V.cos(2 * a)) * lob + bow; x0 *= lob;
            float r = rr * (1 + .22f * sa * sa - .25f * ca * ca * (1 - oPucker)), z0 = skin(x0, y0) - .05f;
            for (int j = 0; j < AROUND; j++) { float b = j * 6.2831853f / AROUND, cb = V.cos(b), sb = V.sin(b), nx = ca * cb, ny = sa * cb, nz = sb; int o = (i * AROUND + j) * 13; v[o] = x0 + nx * r; v[o + 1] = y0 + ny * r; v[o + 2] = z0 + nz * r; v[o + 3] = nx; v[o + 4] = ny; v[o + 5] = nz; v[o + 6] = -sa; v[o + 7] = ca; v[o + 8] = 0; v[o + 9] = c[9]; v[o + 10] = c[10]; v[o + 11] = 1; v[o + 12] = 0; }
        }
        tint(st.add(lips, base), head.lips);
    }

    private void teeth(float mw, float mh, float d) {
        if (worn[TEETH] == null) return; String t = worn[TEETH].replace("teeth-", "tooth-"); float s = Math.min(1, mh / .30f) * (mw / .74f) * 1.0f, lo = loose[TEETH];
        for (int row = 0; row < 4; row++) {
            boolean top = row < 2; int in = row % 2, n = top ? 11 - in : 9 - in; if (in == 1 && mh < .2f) continue; float sg = top ? 1 : -1;
            for (int i = 0; i < n; i++) { float u = (i - (n - 1) / 2f) / ((n - 1) / 2f), e = (float) Math.sqrt(Math.max(0, 1 - u * u * .64f)), tx = u * mw * .80f, ty = head.mouthY + sg * (mh * e * .92f - .02f - .115f * in * s); float[] m = base.clone(); M.move(m, tx + sp[TEETH * 3], ty + sp[TEETH * 3 + 1] - (top ? .06f * lo : 0), skin(tx, ty) - .05f - .04f * in); M.roll(m, V.sin(i * 7.3f + row) * (.10f + .4f * lo) + turnA[TEETH]); M.size(m, s, -sg * s, s); st.add(t, m); }
        }
    }
}
