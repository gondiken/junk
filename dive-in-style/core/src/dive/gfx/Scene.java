package dive.gfx;

import dive.sim.*;

/** One picture of the pot: tower, sea, divers, wreath, hoops. Draws in metres with y up; the caller sets the camera. */
public final class Scene {
    /** Where the middle of the screen is, in metres, and pixels to a metre. */
    public float camX, camY, scale = 100;
    public int w, h;
    /** Seconds, for what sways. */
    public float time;

    private final Pen p;
    private final Gl gl;
    public Look k = Look.DAY;
    public int place;
    public Spot spot;
    public final Water water = new Water();

    public Scene(Gl gl, Pen p) {
        this.gl = gl;
        this.p = p;
    }

    public void size(int w, int h) {
        this.w = w;
        this.h = h;
    }

    public void set(int place, Spot spot) {
        this.place = place;
        this.spot = spot;
        k = Look.PLACE[place];
    }

    public float toX(float x) { return (x - camX) * scale + w * 0.5f; }
    public float toY(float y) { return h * 0.5f - (y - camY) * scale; }

    /** From here on the pen draws in metres. */
    public void metres(float slide) {
        p.plain();
        p.move(w * 0.5f + slide, h * 0.5f);
        p.scale(scale, -scale);
        p.move(-camX, -camY);
    }

    public float left() { return camX - w * 0.5f / scale; }
    public float right() { return camX + w * 0.5f / scale; }
    public float top() { return camY + h * 0.5f / scale; }
    public float bottom() { return camY - h * 0.5f / scale; }

    private static float noise(int i) {
        int s = i * 374761393 + 668265263;
        s = (s ^ s >>> 13) * 1274126177;
        return ((s ^ s >>> 16) & 0xFFFF) / 65536f;
    }

    // ---- Behind everything -----------------------------------------------------------------------------------------------------

    /** Behind the title: only the clay. */
    public boolean quiet;

    public void back() {
        float top = top(), r = right(), l = left();
        int c = k.wall;
        switch (place) {
            case 0:
                if (quiet) break;
                sun(3.7f, spot.high - 0.5f, 0.42f);
                tree(5.5f, 0.0f, 3.4f);
                bird(1.9f + 0.5f * (float) Math.sin(time * 0.21f), spot.high + 2.2f, 0.26f, time);
                break;
            case 1:
                ship(4.9f, 0.02f + 0.04f * (float) Math.sin(time * 1.1f), 0.62f, 0.03f * (float) Math.sin(time * 0.9f));
                bird(2.7f, spot.high + 1.9f, 0.24f, time);
                bird(3.35f, spot.high + 2.25f, 0.20f, time + 0.4f);
                break;
            case 2:
                island(4.9f, 1.5f);
                sun(3.8f, spot.high - 0.6f, 0.34f);
                break;
            case 3: case 6:
                moon(3.7f, spot.high - 0.5f, 0.36f);
                for (int i = 0; i < 26; i++) {
                    float x = (noise(i) * 12) - 3, y = 1.4f + noise(i + 90) * 13, s = 0.045f + 0.05f * noise(i + 50);
                    if (y < top) star(x, y, s * (0.9f + 0.1f * (float) Math.sin(time * 1.5f + i)), i % 5 == 0 ? k.extra : k.skin);
                }
                break;
            case 4:
                for (int i = 0; i < 3; i++) dolphin(3.4f + i * 0.85f, 0.40f + 0.30f * (float) Math.sin(time * 1.4f + i * 1.2f), 0.55f, 0.7f * (float) Math.cos(time * 1.4f + i * 1.2f), 1);
                break;
            case 5:
                for (int i = 0; i < 40; i++) {
                    float x = (i % 5) * 1.35f - 1.2f + (i / 5 % 2) * 0.65f + 0.2f * noise(i), y = 1.35f + (i / 5) * 1.32f + 0.25f * noise(i + 7);
                    float s = 0.10f + 0.06f * noise(i + 3);
                    if (y > top + 0.3f || x < 0.25f && y < spot.high + 0.4f || spot.partner > 0 && x > 4.5f && y < spot.high + 0.4f) continue;
                    if (i % 3 == 0) p.dot(x, y, s * 0.35f, c); else Deco.rosette(p, x, y, s, i % 4 == 1 ? k.red : c, k.ground);
                }
                break;
            default:
                for (int i = 0; i < 7; i++) cloud(1.4f + (i * 1.7f) % 4.4f + 0.25f * (float) Math.sin(time * 0.2f + i), 1.9f + i * 1.45f, 0.42f + 0.16f * noise(i), i);
                bolt(3.5f, spot.high + 1.2f);
        }
    }

    private void sun(float x, float y, float r) {
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8 + time * 0.03f;
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            p.leaf(x + c * r * 1.12f, y + s * r * 1.12f, (float) a, r * (i % 2 == 0 ? 0.62f : 0.42f), r * 0.17f, k.wall);
        }
        p.dot(x, y, r, k.wall);
        p.dot(x, y, r * 0.84f, k.red);
        p.ring(x, y, r * 0.66f, r * 0.05f, k.extra);
        eye(x, y, r * 0.42f);
    }

    /** The great eye painted on cups and ships. */
    private void eye(float x, float y, float r) {
        p.shape(x, y, new float[]{x - r * 1.5f, y, x - r * 0.7f, y + r * 0.62f, x + r * 0.2f, y + r * 0.72f, x + r * 1.2f, y + r * 0.10f, x + r * 1.5f, y - r * 0.30f, x + r * 0.6f, y - r * 0.55f, x - r * 0.5f, y - r * 0.6f}, true, k.extra);
        p.dot(x, y, r * 0.52f, Look.BLACK);
        p.dot(x, y, r * 0.34f, k.red);
        p.dot(x, y, r * 0.15f, Look.BLACK);
    }

    private void moon(float x, float y, float r) {
        p.dot(x, y, r, k.extra);
        p.dot(x + r * 0.42f, y + r * 0.16f, r * 0.86f, k.ground);
    }

    private void star(float x, float y, float r, int c) {
        for (int i = 0; i < 4; i++) {
            float a = i * 0.785f, q = i % 2 == 0 ? r : r * 0.6f, dx = (float) Math.cos(a) * q, dy = (float) Math.sin(a) * q;
            p.line(x - dx, y - dy, x + dx, y + dy, r * 0.22f, c);
        }
    }

    private void tree(float x, float y, float tall) {
        float sway = 0.03f * (float) Math.sin(time * 0.9f);
        p.stroke(new float[]{x, y - 0.3f, x - 0.10f, y + tall * 0.35f, x + 0.08f, y + tall * 0.7f, x - 0.05f + sway, y + tall}, 0.26f, 0.13f, 0.03f, k.wall);
        for (int i = 0; i < 7; i++) {
            float t = 0.36f + i * 0.095f, s = i % 2 == 0 ? -1 : 1, bx = x + 0.02f, by = y + tall * t, l = 0.95f - i * 0.07f;
            float ex = bx + s * l + sway * 2, ey = by + 0.62f;
            p.stroke(new float[]{bx, by, bx + s * l * 0.5f, by + 0.20f, ex, ey}, 0.06f, 0.04f, 0.02f, k.wall);
            float a = (float) Math.atan2(ey - by, ex - bx);
            for (int j = 0; j < 6; j++) for (int q = -1; q < 2; q += 2) {
                float u = 0.25f + j * 0.15f;
                p.leaf(bx + (ex - bx) * u, by + (ey - by) * u - 0.05f, a + q * (0.8f + 0.06f * (float) Math.sin(time * 1.6f + j + i)), 0.20f, 0.075f, k.wall);
            }
            p.dot(bx + (ex - bx) * 0.6f, by + (ey - by) * 0.6f - 0.14f, 0.045f, k.red);
        }
    }

    public void bird(float x, float y, float s, float t) {
        float f = (float) Math.sin(t * 7) * 0.8f;
        int c = k.wall;
        p.shape(x, y, new float[]{x + s * 1.1f, y + s * 0.10f, x + s * 0.7f, y + s * 0.26f, x, y + s * 0.18f, x - s * 0.9f, y + s * 0.05f, x - s * 1.4f, y - s * 0.12f, x - s * 0.7f, y - s * 0.14f, x + s * 0.3f, y - s * 0.20f, x + s * 0.8f, y - s * 0.02f}, true, c);
        for (int i = 0; i < 2; i++) {
            float q = i == 0 ? 1 : 0.82f;
            p.stroke(new float[]{x + s * 0.2f, y + s * 0.05f, x - s * 0.15f, y + s * f * 0.75f * q, x - s * 0.95f * q, y + s * f * 1.25f * q}, s * 0.42f, s * 0.34f, s * 0.04f, i == 0 ? c : k.red);
            p.line(x + s * 0.05f, y + s * f * 0.4f * q, x - s * 0.7f * q, y + s * f * 1.0f * q, s * 0.05f, k.wallLine);
        }
        p.dot(x + s * 0.72f, y + s * 0.10f, s * 0.05f, k.wallLine);
    }

    private void island(float x, float s) {
        p.shape(x, 0.3f, new float[]{x - 1.5f * s, -0.3f, x - 1.1f * s, 0.5f, x - 0.6f * s, 0.9f, x - 0.1f * s, 1.5f, x + 0.5f * s, 1.2f, x + 1.6f * s, 0.9f, x + 2 * s, -0.3f}, true, k.wall);
        for (int i = 0; i < 4; i++) p.stroke(new float[]{x - 0.9f * s + i * 0.35f, 0.25f, x - 0.55f * s + i * 0.35f, 0.65f, x - 0.2f * s + i * 0.35f, 0.7f + 0.1f * i}, 0.01f, 0.025f, 0.01f, k.wallLine);
        float sway = 0.03f * (float) Math.sin(time);
        for (int i = 0; i < 2; i++) {
            float tx = x - 0.15f * s + i * 0.75f, ty = 1.35f * s * (1 - i * 0.15f);
            p.shape(tx, ty + 0.8f, new float[]{tx - 0.16f, ty, tx - 0.22f, ty + 0.55f, tx + sway, ty + 1.75f, tx + 0.22f, ty + 0.55f, tx + 0.16f, ty}, true, 0xFF3C4A2C);
        }
    }

    /** A long ship with an eye at the bow and a crew of oars. */
    private void ship(float x, float y, float s, float tilt) {
        p.push();
        p.move(x, y);
        p.turn(tilt);
        p.scale(s, s);
        p.stroke(new float[]{0.4f, 0.5f, 0.42f, 2.0f, 0.4f, 3.1f}, 0.09f, 0.08f, 0.06f, k.wall);
        p.shape(0.4f, 2.4f, new float[]{-0.75f, 3.0f, 0.4f, 2.92f, 1.65f, 3.0f, 1.5f, 2.3f, 1.62f, 1.6f, 0.4f, 1.75f, -0.72f, 1.6f, -0.62f, 2.3f}, true, k.extra);
        for (int i = 0; i < 4; i++) p.line(-0.45f + i * 0.55f, 1.72f, -0.45f + i * 0.55f, 2.95f, 0.05f, k.red);
        p.line(-0.8f, 3.02f, 1.7f, 3.02f, 0.08f, k.wall);
        p.shape(0.3f, 0.35f, new float[]{-2.3f, 0.30f, -1.85f, 0.42f, -1.7f, 0.85f, -1.45f, 0.62f, 0, 0.52f, 1.8f, 0.62f, 2.35f, 1.1f, 2.3f, 1.65f, 2.05f, 1.75f, 2.62f, 1.9f, 2.75f, 1.2f, 2.35f, 0.4f, 1.6f, -0.2f, -1.4f, -0.25f}, true, k.wall);
        p.stroke(new float[]{-1.6f, 0.42f, 0, 0.32f, 1.9f, 0.44f}, 0.03f, 0.03f, 0.03f, k.wallLine);
        for (int i = 0; i < 6; i++) {
            float a = (float) Math.sin(time * 1.4f) * 0.15f;
            p.line(-0.8f + i * 0.42f, 0.36f, -1.15f + i * 0.42f + a, -0.45f, 0.045f, k.wall);
        }
        eye(-1.45f, 0.36f, 0.12f);
        p.pop();
    }

    private void dolphin(float x, float y, float s, float tilt, float dir) {
        p.push();
        p.move(x, y);
        p.scale(s * dir, s);
        p.turn(tilt);
        p.shape(0, 0.05f, new float[]{0.95f, -0.05f, 0.72f, 0.02f, 0.60f, 0.16f, 0.30f, 0.28f, 0.10f, 0.30f, -0.02f, 0.46f, -0.14f, 0.28f, -0.5f, 0.14f, -0.80f, -0.06f, -1.02f, 0.14f, -0.98f, -0.10f, -1.12f, -0.28f, -0.82f, -0.18f, -0.4f, -0.12f, 0.10f, -0.14f, 0.05f, -0.34f, 0.28f, -0.14f, 0.60f, -0.12f}, true, k.wall);
        p.stroke(new float[]{0.72f, -0.04f, 0.2f, -0.02f, -0.5f, 0.0f}, 0.02f, 0.045f, 0.01f, k.extra);
        p.dot(0.58f, 0.05f, 0.03f, k.extra);
        p.pop();
    }

    private void cloud(float x, float y, float s, int i) {
        for (int q = 0; q < 4; q++) p.oval(x + (q - 1.5f) * s * 0.55f, y + (q == 1 || q == 2 ? s * 0.16f : 0), s * 0.42f, s * 0.34f, k.water);
        for (int q = 0; q < 3; q++) p.arc(x + (q - 1) * s * 0.55f, y, s * 0.22f, s * 0.2f, 0.4, 3.4, s * 0.05f, k.wave);
    }

    private void bolt(float x, float y) {
        for (int i = -1; i < 2; i++) {
            p.stroke(new float[]{x, y, x + i * 0.18f, y + 0.35f, x + i * 0.10f, y + 0.72f}, 0.10f, 0.10f, 0.01f, k.red);
            p.stroke(new float[]{x, y, x + i * 0.18f, y - 0.35f, x + i * 0.10f, y - 0.72f}, 0.10f, 0.10f, 0.01f, k.red);
        }
        p.dot(x, y, 0.10f, k.extra);
    }

    // ---- The tower -----------------------------------------------------------------------------------------------------------------

    private final float[] ax = new float[40], ay = new float[40], bx = new float[40], by = new float[40];

    public void tower(Dive d) {
        float high = spot.high, t = d.clock;
        switch (place) {
            case 0: cliff(high, 0); break;
            case 1: pier(high, d.bend); break;
            case 2: cliff(high - 0.32f, 1); temple(high); break;
            case 3: mast(t); break;
            case 4: serpent(t); break;
            case 5: columns(high); break;
            case 6: walls(high); break;
            default: if (spot.swing > 0) mast(t); else steps(high);
        }
        if (spot.rockX > 0) rocks();
    }

    /** The far tower of a partner. */
    public void mirrored(float across, Dive d) {
        p.push();
        p.move(across, 0);
        p.scale(-1, 1);
        tower(d);
        p.pop();
    }

    private void cliff(float top, int kind) {
        int n = 0;
        float low = Math.min(-1, bottom() - 0.5f);
        for (int i = 0; i < 38; i++) {
            float y = i == 0 ? top : i == 1 ? top - 0.10f : top - 0.10f - (i - 1) * (top - low) / 36f;
            float d = top - y, in = Math.min(1, d / 0.7f), x = -0.30f * in - 0.22f * in * (noise((int) (y * 3) + 40 + kind * 77) - 0.3f) - 0.05f * noise(i + 9) * in + Math.max(0, 1.0f - Math.max(0, y)) * 0.28f;
            ax[n] = x;
            ay[n] = y;
            bx[n] = -9;
            by[n++] = y;
        }
        p.strip(ax, ay, bx, by, n, k.wall);
        // The edge drawn again inside, and cracks.
        float[] o = new float[36];
        for (int q = 0; q < 3; q++) {
            for (int i = 0; i < 18; i++) {
                int j = 2 + i * 2;
                o[i * 2] = ax[j] - 0.12f - q * 0.30f - 0.10f * noise(i * 3 + q * 31);
                o[i * 2 + 1] = ay[j];
            }
            p.stroke(o, 0.02f, q == 0 ? 0.030f : 0.018f, 0.02f, k.wallLine);
        }
        for (int i = 0; i < 16; i++) {
            float y = top - 0.35f - i * 0.62f, x = -0.75f - noise(i + 60) * 1.4f;
            if (y < 0.1f) break;
            p.stroke(new float[]{x, y, x + 0.25f, y - 0.10f, x + 0.33f, y - 0.32f}, 0.008f, 0.022f, 0.008f, k.wallLine);
        }
        if (kind == 0) {
            p.stroke(new float[]{-6, top - 0.06f, -2, top - 0.05f, -0.06f, top - 0.06f}, 0.02f, 0.025f, 0.02f, k.wallLine);
            for (int i = 0; i < 5; i++) p.leaf(-1.75f - i * 0.05f, top - 0.02f, 1.57f + (i - 2) * 0.35f + 0.05f * (float) Math.sin(time * 1.3f + i), 0.34f, 0.06f, k.wall);
        }
    }

    private void temple(float high) {
        p.box(-9, high - 0.34f, 0, high, k.wall);
        p.line(-9, high - 0.17f, 0, high - 0.17f, 0.022f, k.wallLine);
        for (int i = 0; i < 6; i++) p.line(-0.7f - i * 0.8f, high - 0.17f, -0.7f - i * 0.8f, high - 0.33f, 0.018f, k.wallLine);
        column(-2.05f, high, 2.5f, 0.17f);
        column(-3.4f, high, 2.5f, 0.17f);
        p.box(-9, high + 2.5f, -1.65f, high + 2.75f, k.red);
        p.box(-9, high + 2.75f, -1.55f, high + 2.86f, k.wall);
        for (int i = 0; i < 5; i++) p.box(-2.0f - i * 0.45f, high + 2.53f, -1.82f - i * 0.45f, high + 2.75f, k.wall);
    }

    private void column(float x, float y, float tall, float r) {
        ax[0] = x - r * 1.05f; bx[0] = x + r * 1.05f;
        ax[1] = x - r; bx[1] = x + r;
        ax[2] = x - r * 0.78f; bx[2] = x + r * 0.78f;
        ay[0] = by[0] = y; ay[1] = by[1] = y + tall * 0.4f; ay[2] = by[2] = y + tall * 0.93f;
        p.strip(ax, ay, bx, by, 3, k.wall);
        for (int i = -1; i < 2; i++) p.line(x + i * r * 0.48f, y + 0.06f, x + i * r * 0.38f, y + tall * 0.90f, 0.02f, k.wallLine);
        // Two scrolls.
        p.box(x - r * 1.7f, y + tall * 0.955f, x + r * 1.7f, y + tall, k.wall);
        for (int s = -1; s < 2; s += 2) {
            p.dot(x + s * r * 1.35f, y + tall * 0.94f, r * 0.62f, k.wall);
            p.arc(x + s * r * 1.35f, y + tall * 0.94f, r * 0.36f, r * 0.36f, 0, 5, 0.02f, k.wallLine);
        }
        p.box(x - r * 1.5f, y, x + r * 1.5f, y + 0.07f, k.wall);
    }

    private void pier(float high, float bend) {
        int c = k.wall;
        for (int i = 0; i < 4; i++) {
            float x = -0.85f - i * 1.25f;
            p.box(x - 0.13f, -1.6f, x + 0.13f, high - 0.05f, c);
            for (int j = 0; j < (int) (high * 1.3f); j++) p.line(x - 0.05f, 0.35f + j * 0.75f, x + 0.02f, 0.75f + j * 0.75f, 0.018f, k.wallLine);
            p.line(x, high * 0.30f, x - 1.25f, high * 0.62f, 0.10f, c);
            p.line(x, high * 0.62f, x - 1.25f, high * 0.30f, 0.10f, c);
            p.box(x - 0.17f, high * 0.60f, x + 0.17f, high * 0.65f, k.red);
        }
        float deck = spot.plank ? -0.62f : 0;
        p.box(-9, high - 0.20f, deck, high, c);
        p.line(-9, high - 0.10f, deck - 0.02f, high - 0.10f, 0.022f, k.wallLine);
        if (spot.plank) {
            // The plank hangs by its far end and bends under the diver.
            for (int i = 0; i < 12; i++) {
                float t = i / 11f, y = high - bend * t * t * 1.0f;
                ax[i] = -1.5f + 1.5f * t; ay[i] = y + 0.005f;
                bx[i] = ax[i]; by[i] = y - 0.10f + 0.045f * t;
            }
            p.strip(ax, ay, bx, by, 12, c);
            for (int i = 0; i < 12; i++) { ax[i] += 0.02f; ay[i] -= 0.030f; }
            p.along(ax, ay, 11, 0.02f, 0.022f, 0.02f, k.extra);
        }
        // Jars waiting for a ship.
        for (int i = 0; i < 3; i++) jar(-2.15f - i * 0.42f, high, 0.62f - (i % 2) * 0.08f);
    }

    private void jar(float x, float y, float s) {
        p.shape(x, y + s * 0.5f, new float[]{x - 0.05f * s, y, x - 0.12f * s, y + 0.12f * s, x - 0.27f * s, y + 0.45f * s, x - 0.25f * s, y + 0.65f * s, x - 0.09f * s, y + 0.80f * s, x - 0.09f * s, y + 0.95f * s, x - 0.13f * s, y + s, x + 0.13f * s, y + s, x + 0.09f * s, y + 0.95f * s,
            x + 0.09f * s, y + 0.80f * s, x + 0.25f * s, y + 0.65f * s, x + 0.27f * s, y + 0.45f * s, x + 0.12f * s, y + 0.12f * s, x + 0.05f * s, y}, true, k.wall);
        for (int q = -1; q < 2; q += 2) p.stroke(new float[]{x + q * 0.09f * s, y + 0.92f * s, x + q * 0.24f * s, y + 0.88f * s, x + q * 0.23f * s, y + 0.66f * s}, 0.045f * s, 0.045f * s, 0.045f * s, k.wall);
        p.line(x - 0.24f * s, y + 0.50f * s, x + 0.24f * s, y + 0.50f * s, 0.03f * s, k.wallLine);
        p.line(x - 0.25f * s, y + 0.57f * s, x + 0.25f * s, y + 0.57f * s, 0.05f * s, k.red);
    }

    private void mast(float t) {
        float ex = spot.edgeX(t), ey = spot.edgeY(t), fx = -1.0f, tilt = spot.lean(t);
        // The hull under it.
        p.push();
        p.move(-1.0f, 0);
        p.turn(-tilt * 0.6f);
        p.shape(-1.5f, 0.4f, new float[]{-8, 0.75f, -3, 0.62f, -0.6f, 0.66f, 0.45f, 0.95f, 0.95f, 1.6f, 0.85f, 2.05f, 0.60f, 2.10f, 1.12f, 2.35f, 1.32f, 1.6f, 1.0f, 0.6f, 0.3f, -0.4f, -1.2f, -0.9f, -8, -0.9f}, true, k.wall);
        p.stroke(new float[]{-6, 0.48f, -2, 0.42f, 0.2f, 0.60f, 0.85f, 1.10f}, 0.02f, 0.03f, 0.02f, k.wallLine);
        p.stroke(new float[]{-6, 0.36f, -2, 0.28f, 0.2f, 0.44f, 0.85f, 0.85f}, 0.02f, 0.05f, 0.02f, k.red);
        eye(0.12f, 0.20f, 0.13f);
        for (int i = 0; i < 5; i++) p.line(-0.7f - i * 0.5f, 0.32f, -1.0f - i * 0.5f + 0.12f * (float) Math.sin(time * 1.3f), -0.7f, 0.05f, k.wall);
        p.pop();
        // The mast, its ropes, and the yard to leap from.
        float mx = ex - 0.62f, my = ey;
        p.stroke(new float[]{fx, 0.5f, (fx + mx) / 2, my / 2, mx, my + 0.5f}, 0.17f, 0.15f, 0.10f, k.wall);
        p.line(mx, my + 0.4f, -4.5f, 0.6f, 0.025f, k.wall);
        p.line(mx, my - 0.3f, -0.10f, 1.7f, 0.025f, k.wall);
        p.push();
        p.move(ex, ey);
        p.turn(-tilt * 0.5f);
        p.box(-6, -0.14f, 0, 0, k.wall);
        p.line(-6, -0.07f, -0.03f, -0.07f, 0.02f, k.wallLine);
        // The sail is furled below the yard.
        for (int i = 0; i < 7; i++) {
            float x = -1.05f - i * 0.45f;
            p.oval(x, -0.27f, 0.27f, 0.15f, k.extra);
            p.line(x - 0.22f, -0.13f, x - 0.22f, -0.42f, 0.035f, k.red);
        }
        p.pop();
    }

    private void serpent(float t) {
        float ex = spot.edgeX(t), ey = spot.edgeY(t), breath = 0.04f * (float) Math.sin(time * 1.1f);
        float[] o = {-2.2f, -1.4f, -0.75f, ey * 0.16f, -1.0f, ey * 0.36f, -2.5f - breath, ey * 0.56f, -2.55f, ey * 0.78f, ex - 1.75f, ey - 0.46f, ex - 1.0f, ey - 0.36f};
        p.stroke(o, 1.25f, 0.95f, 0.62f, k.wall);
        p.stroke(o, 0.10f, 0.13f, 0.06f, k.red);
        // A coil further out, and the fin along the back.
        int m = 26;
        float px = 0, py = 0;
        for (int i = 0; i <= m; i++) {
            float u = i / (float) m * 6, f = u - (int) Math.min(5, u);
            int j = (int) Math.min(5, u), a = Math.max(0, j - 1), b = Math.min(6, j + 1), c = Math.min(6, j + 2);
            float x = Pen.curve(o[a * 2], o[j * 2], o[b * 2], o[c * 2], f), y = Pen.curve(o[a * 2 + 1], o[j * 2 + 1], o[b * 2 + 1], o[c * 2 + 1], f);
            if (i > 0 && i < m - 1) {
                float an = (float) Math.atan2(y - py, x - px), wide = 0.42f - 0.10f * i / m;
                for (int q = -1; q < 2; q += 2) for (int r = 1; r < 3; r++) {
                    float cx = x - (float) Math.sin(an) * wide * 0.42f * r * q, cy = y + (float) Math.cos(an) * wide * 0.42f * r * q;
                    p.arc(cx, cy, 0.075f, 0.075f, an - 1.3, an + 1.3, 0.018f, k.wallLine);
                }
                p.leaf(x - (float) Math.sin(an) * wide * 1.0f, y + (float) Math.cos(an) * wide * 1.0f, an + 2.3f, 0.30f, 0.11f, i % 2 == 0 ? k.red : k.wall);
            }
            px = x;
            py = y;
        }
        // The head: flat enough to stand on.
        p.push();
        p.move(ex, ey);
        p.turn(-spot.lean(t) * 0.5f);
        float jaw = 0.05f + 0.03f * (float) Math.sin(time * 0.8f);
        p.shape(-0.8f, -0.42f, new float[]{-0.10f, -0.42f - jaw, -0.5f, -0.44f - jaw, -0.95f, -0.62f - jaw, -1.25f, -0.55f, -0.9f, -0.34f, -0.4f, -0.32f}, true, k.wall);
        for (int i = 0; i < 5; i++) p.shape(-0.16f - i * 0.13f, -0.33f, new float[]{-0.11f - i * 0.13f, -0.27f, -0.16f - i * 0.13f, -0.40f, -0.21f - i * 0.13f, -0.27f}, false, k.extra);
        p.shape(-0.7f, -0.14f, new float[]{0.02f, 0, 0.05f, -0.10f, 0.0f, -0.24f, -0.3f, -0.29f, -0.8f, -0.30f, -1.3f, -0.45f, -1.65f, -0.35f, -1.6f, -0.05f, -1.35f, 0.10f, -1.15f, 0.02f, -0.6f, 0.0f}, true, k.wall);
        eye(-0.86f, -0.13f, 0.085f);
        p.dot(-0.07f, -0.10f, 0.022f, k.wallLine);
        p.stroke(new float[]{-0.02f, -0.25f, -0.4f, -0.27f, -0.9f, -0.30f}, 0.012f, 0.022f, 0.01f, k.wallLine);
        for (int i = 0; i < 4; i++) p.leaf(-1.30f - i * 0.06f, -0.02f - i * 0.08f, 2.2f + i * 0.28f, 0.55f - i * 0.05f, 0.12f, i % 2 == 0 ? k.red : k.wall);
        p.pop();
    }

    private void columns(float high) {
        float beam = 0.62f;
        column(-0.62f, -0.6f, high - beam + 0.6f, 0.26f);
        column(-2.5f, -0.6f, high - beam + 0.6f, 0.26f);
        column(-4.4f, -0.6f, high - beam + 0.6f, 0.26f);
        p.box(-9, high - beam, -0.10f, high - 0.10f, k.wall);
        p.box(-9, high - 0.12f, 0, high, k.wall);
        p.line(-9, high - 0.14f, -0.12f, high - 0.14f, 0.02f, k.wallLine);
        for (int i = 0; i < 9; i++) {
            float x = -0.36f - i * 0.52f;
            Deco.rosette(p, x, high - 0.37f, 0.15f, k.red, k.wallLine);
            p.line(x - 0.26f, high - 0.18f, x - 0.26f, high - 0.58f, 0.02f, k.wallLine);
        }
    }

    private void walls(float high) {
        p.box(-9, -2, -0.30f, high, k.wall);
        p.box(-9, high - 0.20f, 0, high, k.wall);
        p.line(-9, high - 0.10f, -0.02f, high - 0.10f, 0.022f, k.wallLine);
        float bot = Math.max(-0.4f, bottom()), l = left();
        for (float y = high - 0.24f; y > bot; y -= 0.40f) {
            p.line(Math.max(-9, l), y, -0.31f, y, 0.020f, k.wallLine);
            int r = Math.round(y * 10);
            for (float x = -0.31f - (Math.round((high - y) / 0.4f) % 2) * 0.35f; x > l; x -= 0.70f) if (x < -0.35f) p.line(x, y, x, y - 0.40f, 0.018f, k.wallLine);
        }
        for (float y = high - 1.9f; y > 0.6f; y -= 2.2f) {
            p.box(-1.55f, y - 0.62f, -1.05f, y + 0.18f, k.wallLine);
            p.oval(-1.30f, y + 0.18f, 0.25f, 0.25f, k.wallLine);
            p.box(-1.50f, y - 0.60f, -1.10f, y + 0.16f, k.ground);
            p.oval(-1.30f, y + 0.17f, 0.20f, 0.20f, k.ground);
        }
        // The bull's horns on the battlement.
        for (int i = 0; i < 2; i++) {
            float x = -2.5f - i * 1.5f;
            p.shape(x, high + 0.10f, new float[]{x - 0.45f, high, x - 0.42f, high + 0.75f, x - 0.22f, high + 0.35f, x, high + 0.24f, x + 0.22f, high + 0.35f, x + 0.42f, high + 0.75f, x + 0.45f, high}, false, k.wall);
        }
    }

    private void steps(float high) {
        for (int i = 0; i < 5; i++) {
            p.box(-9, high - 0.26f * (i + 1), -0.14f * i, high - 0.26f * i, k.wall);
            p.line(-9, high - 0.26f * (i + 1), -0.14f * i, high - 0.26f * (i + 1), 0.022f, k.wallLine);
        }
        float top = high - 1.3f;
        column(-1.05f, -0.6f, top + 0.6f, 0.30f);
        column(-2.7f, -0.6f, top + 0.6f, 0.30f);
        for (int i = 0; i < 5; i++) cloud(-1.2f - (i % 2) * 1.3f + 0.1f * (float) Math.sin(time * 0.3f + i), 0.9f + i * (top - 1) / 5, 0.52f, i);
        column(-2.4f, high, 2.3f, 0.16f);
        p.box(-9, high + 2.3f, -2.0f, high + 2.5f, k.wall);
    }

    private void rocks() {
        float x = spot.rockX, y = spot.rockY;
        p.shape(x * 0.45f, 0, new float[]{-0.5f, -0.8f, -0.4f, y * 0.8f, 0.10f, y * 0.75f, x * 0.35f, y * 1.02f, x * 0.55f, y * 0.62f, x * 0.78f, y * 0.86f, x * 0.96f, y * 0.35f, x + 0.12f, -0.2f, x + 0.2f, -0.8f}, false, k.wall);
        p.stroke(new float[]{x * 0.35f, y * 0.92f, x * 0.40f, y * 0.45f, x * 0.30f, y * 0.10f}, 0.01f, 0.028f, 0.01f, k.wallLine);
        p.stroke(new float[]{x * 0.78f, y * 0.78f, x * 0.72f, y * 0.40f, x * 0.80f, y * 0.10f}, 0.01f, 0.028f, 0.01f, k.wallLine);
        p.stroke(new float[]{0.05f, y * 0.65f, 0.15f, y * 0.35f, 0.05f, y * 0.05f}, 0.01f, 0.028f, 0.01f, k.wallLine);
    }

    // ---- What to aim at --------------------------------------------------------------------------------------------------------------

    /** Hoops of laurel; the front half goes before the diver. */
    public void hoops(boolean front, int passed, int got) {
        for (int i = 0; i < spot.hoopX.length; i++) {
            boolean done = (passed >> i & 1) != 0, mine = (got >> i & 1) != 0;
            float x = spot.hoopX[i], y = spot.hoopY[i] + 0.03f * (float) Math.sin(time * 1.6f + i), r = spot.hoopR[i] + 0.10f;
            int c = done && mine ? Look.OCHRE : k.extra;
            float a = done && !mine ? 0.35f : 1;
            float was = p.alpha;
            p.alpha *= a;
            double from = front ? Math.PI : 0;
            p.arc(x, y, r, r * 0.30f, from, from + Math.PI, 0.075f, Look.BLACK);
            p.arc(x, y, r, r * 0.30f, from, from + Math.PI, 0.045f, c);
            for (int j = 0; j < 8; j++) {
                double t = from + (j + 0.5) * Math.PI / 8;
                float lx = x + r * (float) Math.cos(t), ly = y + r * 0.30f * (float) Math.sin(t), an = (float) Math.atan2(0.30 * Math.cos(t), -Math.sin(t));
                for (int q = -1; q < 2; q += 2) {
                    p.leaf(lx, ly, an + q * 0.65f, 0.185f, 0.085f, Look.BLACK);
                    p.leaf(lx, ly, an + q * 0.65f, 0.165f, 0.060f, c);
                }
            }
            p.alpha = was;
        }
    }

    /** The wreath that floats where to land; a dolphin carries it when it moves. */
    public void ring(boolean front, float clock) {
        if (spot.ringR <= 0) return;
        float x = spot.ring(clock), y = water.at(x) + 0.03f, r = spot.ringR + 0.06f;
        if (!front && spot.ringGo > 0) {
            float v = (float) Math.cos(clock * spot.ringPace);
            dolphin(x + (v > 0 ? r + 0.45f : -r - 0.45f), y + 0.04f + 0.05f * (float) Math.sin(time * 3), 0.62f, 0.12f * (float) Math.sin(time * 3 + 1), v > 0 ? 1 : -1);
        }
        for (int g = 0; g < (spot.gold ? 2 : 1); g++) {
            float q = g == 0 ? r : r * 0.45f;
            int c = g == 0 ? k.extra : Look.OCHRE;
            double from = front ? Math.PI : 0;
            p.arc(x, y, q, q * 0.26f, from, from + Math.PI, 0.085f, Look.BLACK);
            p.arc(x, y, q, q * 0.26f, from, from + Math.PI, 0.05f, c);
            int n = g == 0 ? 9 : 5;
            for (int j = 0; j < n; j++) {
                double t = from + (j + 0.5) * Math.PI / n;
                float lx = x + q * (float) Math.cos(t), ly = y + q * 0.26f * (float) Math.sin(t), an = (float) Math.atan2(0.26 * Math.cos(t), -Math.sin(t));
                for (int s = -1; s < 2; s += 2) {
                    p.leaf(lx, ly, an + s * 0.6f, 0.20f, 0.10f, Look.BLACK);
                    p.leaf(lx, ly, an + s * 0.6f, 0.175f, 0.070f, c);
                }
            }
        }
    }

    public void gulls(Dive d) {
        for (int i = 0; i < spot.gullY.length; i++) {
            float x = spot.gullX(i, d.clock), y = spot.gullY[i] + 0.08f * (float) Math.sin(time * 2 + i);
            p.push();
            p.move(x, y);
            p.scale(spot.gullV[i] > 0 ? 1 : -1, 1);
            if (d.hitGull(i)) p.turn(time * 9);
            gull();
            p.pop();
        }
    }

    private void gull() {
        float f = (float) Math.sin(time * 9), s = 0.36f;
        for (int q = 0; q < 2; q++) {
            float g = q == 0 ? 0.030f : 0;
            int c = q == 0 ? Look.BLACK : k.extra;
            p.shape(0, 0, new float[]{s * 1.05f + g, s * 0.12f, s * 0.75f, s * 0.30f + g, 0, s * 0.20f + g, -s * 0.9f, s * 0.02f + g, -s * 1.3f - g, -s * 0.10f, -s * 0.7f, -s * 0.18f - g, s * 0.3f, -s * 0.22f - g, s * 0.85f, 0 - g}, true, c);
            p.stroke(new float[]{s * 0.25f, s * 0.05f, -s * 0.10f, s * f * 0.7f + s * 0.2f, -s * 0.95f, s * f * 1.25f + s * 0.1f}, s * 0.42f + g * 2, s * 0.32f + g * 2, s * 0.04f + g * 2, c);
        }
        p.line(s * 0.98f, s * 0.12f, s * 1.32f, s * 0.05f, 0.045f, k.red);
        p.dot(s * 0.78f, s * 0.14f, 0.016f, Look.BLACK);
        p.line(s * 0.02f, s * f * 0.45f + s * 0.12f, -s * 0.7f, s * f * 1.0f + s * 0.1f, 0.016f, Look.BLACK);
    }

    /** The path a leap would take, in drops of white. */
    public void path(Dive d, float power) {
        float t0 = d.clock, vx = d.leapX(power), vy = d.leapY(power), x = d.x, y = d.y, dt = 0.055f, all = 0;
        boolean ground = k.ground == Look.CREAM;
        for (int i = 1; i < 60; i++) {
            float t = i * dt, px = x + vx * t + 0.5f * spot.wind * t * t, py = y + vy * t - 0.5f * Dive.G * t * t;
            float sea = water.at(px);
            if (py < sea + 0.02f) break;
            if (spot.rockX > 0 && px < spot.rockX + 0.12f && py < spot.rockY + 0.30f) {
                for (int q = -1; q < 2; q += 2) p.line(px - 0.12f, py - 0.12f * q, px + 0.12f, py + 0.12f * q, 0.05f, k.red);
                break;
            }
            float falls = (y - py) / Math.max(1, y);
            if (falls > spot.path) break;
            float r = 0.040f * (falls > spot.path - 0.15f && spot.path < 1 ? (spot.path - falls) / 0.15f : 1);
            if (i % 2 == 0) {
                p.dot(px, py, r + 0.014f, Look.BLACK);
                p.dot(px, py, r, ground ? k.red : k.extra);
            }
        }
    }

    // ---- People ------------------------------------------------------------------------------------------------------------------------

    /** Puts the pen on a diver: the body's own directions, its pelvis at the start. */
    public void on(float x, float y, float roll, Body b, float yaw) {
        p.push();
        p.move(x, y);
        p.turn(-roll);
        p.move(-b.cx * (float) Math.cos(yaw), -b.cy);
    }

    public void diver(Figure f, Dive d, boolean sunk) {
        on(d.x, d.y, d.roll, d.body, d.yaw);
        f.draw(p, k, sunk, d.body, d.yaw);
        p.pop();
    }

    /** Someone standing on the tower; x is where the feet are. */
    public void stander(Figure f, Body b, float x, float y, float yaw, float hop) {
        p.push();
        p.move(x, y + hop - b.floor());
        p.turn(-b.now[Body.LEAN] * (float) Math.cos(yaw));
        f.draw(p, k, false, b, yaw);
        p.pop();
    }

    /** What the water shows: the diver as he would go in if he opened now. good: 0 bad to 1 straight. */
    public void mirror(Dive a, int how, float clear) {
        float x = a.entryX, sea = water.at(x);
        int c = how == Dive.PERFECT ? k.extra : how == Dive.CLEAN ? mix(k.water, k.ground == Look.BLACK ? Look.BLACK : k.ground, 0.92f) : how == Dive.ROUGH ? mix(k.water, k.red, 0.85f) : mix(k.water, k.red, 0.55f);
        float was = p.alpha;
        p.alpha *= clear;
        p.push();
        p.move(x, sea - 1.12f);
        p.turn(-a.roll);
        p.move(-a.body.cx * (float) Math.cos(a.yaw), -a.body.cy);
        Shade.draw(p, a.body, a.yaw, c, k.water);
        p.pop();
        p.alpha = was;
    }

    static int mix(int a, int b, float t) {
        int o = 0xFF;
        for (int s = 16; s >= 0; s -= 8) {
            int x = a >> s & 255, y = b >> s & 255;
            o = o << 8 | Math.round(x + (y - x) * t);
        }
        return o;
    }

    /** Below the surface at x, only: for what is under water. */
    public void under(float x) {
        p.flush();
        int y = Math.round(toY(water.at(x)));
        gl.band(Math.max(0, Math.min(h, y)), h);
    }

    public void everywhere() {
        p.flush();
        gl.band(0, -1);
    }
}
