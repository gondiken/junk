package hoop.gfx;

import hoop.M;
import java.util.ArrayList;

/** Where a match is played: colours of the court and everything that stands round it. */
public final class Place {
    public static final int COURTYARD = 0, BEACH = 1, ROOF = 2, GARDEN = 3, SNOW = 4, NIGHT = 5, COUNT = 6;
    public static final String[] NAMES = {"The courtyard", "The beach", "The rooftop", "The glass garden", "The snow village", "The night fair"};

    static final class Prop {
        Cut c;
        float x, y, z, sx, sy, lean, sway, speed, drift, along;
        int color, seed;
        /** 0 behind the hoop; -1 and 1 on the left and right side of the court, facing it. */
        int side;
    }

    static final class Fan {
        float x, z, size;
        int shirt, skin, hair, style, seed;
    }

    public final int id;
    public int sky, ground, base, line, shade, ring = 0xE2402F;
    /** Colours of the sheets by what they are worth, two of each so that neighbours differ. */
    public final int[][] sheet = new int[6][];
    public float shadeA = .62f;
    final ArrayList<Prop> props = new ArrayList<Prop>();
    final ArrayList<Fan> fans = new ArrayList<Fan>();

    private static final Place[] KEPT = new Place[COUNT];

    /** Whether a shirt of this colour would be lost on the floor of a place. */
    public static boolean floor(int place, int color) {
        if (KEPT[place] == null) KEPT[place] = new Place(place);
        for (int i = 1; i < 5; i++) for (int c : KEPT[place].sheet[i]) if (Math.abs((c >> 16 & 255) - (color >> 16 & 255)) + Math.abs((c >> 8 & 255) - (color >> 8 & 255)) + Math.abs((c & 255) - (color & 255)) < 95) return true;
        return false;
    }

    private Prop add(Cut c, float x, float y, float z, float sx, float sy, int color) {
        Prop p = new Prop();
        p.c = c;
        p.x = x;
        p.y = y;
        p.z = z;
        p.sx = sx;
        p.sy = sy;
        p.color = color;
        p.seed = props.size() + id * 50;
        props.add(p);
        return p;
    }

    private void sway(Prop p, float much, float speed) { p.sway = much; p.speed = speed; }

    private void sheets(int... c) {
        // Two each for 1, 2, 3 and one each for 4 and 5.
        sheet[1] = new int[]{c[0], c[1]};
        sheet[2] = new int[]{c[2], c[3]};
        sheet[3] = new int[]{c[4], c[5]};
        sheet[4] = new int[]{c[6], c[6]};
        sheet[5] = new int[]{c[7], c[7]};
        sheet[0] = sheet[1];
    }

    private static final int[] SKINS = {0xB4693F, 0x6B3A2A, 0xE0A070, 0x8A4B2E, 0xC9845A, 0x4E2A24, 0xEBB88C}, HAIRS = {0x241A22, 0x3B2118, 0x7A3B1E, 0xD9A441, 0xE8E0D2};

    private void crowd(int n, int... shirts) {
        for (int i = 0; i < n; i++) {
            Fan f = new Fan();
            boolean left = i % 2 == 0;
            int k = i / 2;
            // Two rows behind the baseline and along the sides, none right under the hoop.
            f.x = (left ? -1 : 1) * (2.6f + k * 1.05f + .35f * M.hash(i, id + 60));
            f.z = -1.9f - .8f * (k % 2) - .2f * M.hash(i, id + 61);
            if (Math.abs(f.x) > 8.6f) { f.x = (left ? -1 : 1) * (8.75f + .35f * (k % 2)); f.z = 1.2f + (k - 6) * 1.25f; }
            f.size = .95f + .25f * M.hash(i, id + 62);
            f.shirt = shirts[i % shirts.length];
            f.skin = SKINS[(i * 3 + id) % 7];
            f.hair = HAIRS[(i * 2 + id) % 5];
            f.style = (i + id) % 3;
            f.seed = i * 17 + id;
            fans.add(f);
        }
    }

    public Place(int id) {
        this.id = id;
        switch (id) {
            case BEACH: beach(); break;
            case ROOF: roof(); break;
            case GARDEN: garden(); break;
            case SNOW: snow(); break;
            case NIGHT: night(); break;
            default: courtyard();
        }
        round();
        java.util.Collections.sort(props, new java.util.Comparator<Prop>() {
            public int compare(Prop a, Prop b) { return Float.compare(a.z, b.z); }
        });
    }

    /** The backdrop is folded round the court like a paper theatre: whatever reaches past a corner goes on along the side. */
    private void round() {
        for (Prop p : new ArrayList<Prop>(props)) {
            if (p.drift > 0) continue;
            float corner = 20 - p.z, wide = Math.abs(p.sx) * p.c.half();
            if (wide < 40 && Math.abs(p.x) < corner) continue;
            for (int s = -1; s <= 1; s += 2) {
                Prop q = new Prop();
                q.sx = p.sx; q.sy = p.sy; q.y = p.y; q.lean = p.lean; q.sway = p.sway; q.speed = p.speed; q.drift = p.drift; q.color = p.color; q.seed = p.seed;
                q.side = s;
                q.x = s * corner;
                // Behind the hoop is the layer, nearest last; along is where on the side it stands.
                q.z = p.z;
                q.along = p.z + s * p.x - corner;
                q.c = p.c;
                if (wide >= 40) q.c = part(p.c, p.sx, s > 0 ? corner - .04f - p.x : -corner - 14 + p.z - p.x, s > 0 ? corner + 14 - p.z - p.x : -corner + .04f - p.x);
                else if (s * p.x < 0 || q.along > 14) continue;
                props.add(q);
            }
            if (wide >= 40) p.c = part(p.c, p.sx, -corner - .04f - p.x, corner + .04f - p.x);
            else props.remove(p);
        }
    }

    /** The part of a cut between two places, in metres from its middle. */
    private static Cut part(Cut c, float size, float from, float to) {
        float[] x = c.x, y = c.y;
        for (int side = 0; side < 2; side++) {
            // The scissors go straight up at the edge.
            float at = (side == 0 ? from : to) / size, way = side == 0 ? 1 : -1;
            float[] nx = new float[x.length * 2], ny = new float[x.length * 2];
            int n = 0;
            for (int i = 0; i < x.length; i++) {
                int j = (i + 1) % x.length;
                boolean in = (x[i] - at) * way >= 0, next = (x[j] - at) * way >= 0;
                if (in) { nx[n] = x[i]; ny[n++] = y[i]; }
                if (in != next) { nx[n] = at; ny[n++] = M.lerp(y[i], y[j], (at - x[i]) / (x[j] - x[i])); }
            }
            x = java.util.Arrays.copyOf(nx, n);
            y = java.util.Arrays.copyOf(ny, n);
        }
        float[] o = new float[x.length * 2];
        for (int i = 0; i < x.length; i++) { o[i * 2] = x[i]; o[i * 2 + 1] = y[i]; }
        return Cut.of(o);
    }

    private void window(float x, float y, float z, int shutter, int glass) {
        add(Cut.sheet(.95f, 1.35f, .04f, props.size()), x, y, z + .01f, 1, 1, glass);
        for (int s = -1; s <= 1; s += 2) add(Cut.sheet(.50f, 1.42f, .05f, props.size()), x + s * .74f, y, z + .02f, 1, 1, shutter);
    }

    private void plant(float x, float z, float tall, int leaf, int leaf2, int pot) {
        for (int i = 0; i < 4; i++) sway(lean(add(i % 2 == 0 ? Shapes.frond(5, .26f, .1f, i) : Shapes.leaf(.18f), x, .55f, z - .02f * i, tall * (i < 2 ? 1 : .8f), tall * (1 - .1f * i), i % 2 == 0 ? leaf : leaf2), (i - 1.5f) * .42f), .05f, 1.1f + .2f * i);
        add(Shapes.pot(), x, 0, z + .05f, .9f, .75f, pot);
    }

    private static Prop lean(Prop p, float a) { p.lean = a; return p; }

    private void courtyard() {
        sky = 0xF4D9A0; ground = 0xE9C489; base = 0xF8EBD2; line = 0xFFF8E8; shade = 0x7D5CA0;
        sheets(0xF2DDB6, 0xEFD3A4, 0xF3A33C, 0xEE8D3A, 0xE4502F, 0xD83D3A, 0x2B59B8, 0x1D3E93);
        add(Shapes.sun(17, .12f), 6.5f, 6.6f, -16, 5, 5, 0xF6B53A);
        add(Cut.sheet(8.6f, 14, .15f, 1), -8.6f, 5, -8, 1, 1, 0xE98A66);
        add(Cut.sheet(8.2f, 11, .15f, 2), 0, 4, -8.6f, 1, 1, 0xF3B8A0);
        add(Cut.sheet(8.6f, 15, .15f, 3), 8.8f, 5, -8.1f, 1, 1, 0xD9694E);
        for (int i = 0; i < 4; i++) { window(-10.6f + (i % 2) * 3.8f, 3.4f + (i / 2) * 3.3f, -7.9f, 0x2B59B8, 0x39224A); window(7.0f + (i % 2) * 3.6f, 3.6f + (i / 2) * 3.3f, -8f, 0x1F8A6B, 0x39224A); }
        window(-2.2f, 5.6f, -8.5f, 0x2B59B8, 0x39224A);
        window(2.2f, 5.6f, -8.5f, 0x2B59B8, 0x39224A);
        add(Cut.curve(4, -.9f, 0, .9f, 0, .9f, 2.0f, .5f, 2.75f, 0, 2.95f, -.5f, 2.75f, -.9f, 2.0f), 0, 0, -8.4f, 1.1f, 1, 0x39224A);
        // Washing between the houses.
        add(Cut.of(-9, 0, 9, 0, 9, .05f, 0, -.35f, -9, .05f), 0, 7.4f, -6.4f, 1, 1, 0x39224A);
        int[] wash = {0xF6EBD6, 0x2B59B8, 0xE4502F, 0xF6EBD6, 0x1F8A6B, 0xF2B21B};
        for (int i = 0; i < 6; i++) sway(add(i % 2 == 0 ? Shapes.shirt() : Cut.sheet(1, 1, .05f, i), -5.6f + i * 2.25f, 5.95f + (i % 2 == 0 ? 0 : .7f), -6.3f, 1.25f, 1.35f, wash[i]), .06f, 1.3f + i * .17f);
        add(Cut.sheet(150, 1.5f, .1f, 9), 0, .6f, -4.6f, 1, 1, 0x2E7F76);
        plant(-8.4f, -3.4f, 3.0f, 0x1F8A6B, 0x6BA644, 0xD83D3A);
        plant(-6.2f, -3.9f, 2.2f, 0x6BA644, 0x14614F, 0x2B59B8);
        plant(8.2f, -3.5f, 3.2f, 0x14614F, 0x1F8A6B, 0xF2B21B);
        plant(6.0f, -3.9f, 2.0f, 0x6BA644, 0x1F8A6B, 0xD83D3A);
        crowd(10, 0x2B59B8, 0xF6EBD6, 0x1F8A6B, 0xE4502F, 0x39224A);
    }

    private void beach() {
        sky = 0x8AD3CC; ground = 0xF3D79B; base = 0xFBEFD0; line = 0xFFFBEE; shade = 0x4C74A8;
        sheets(0xF6E2B4, 0xF1D7A0, 0xF7A08A, 0xF28A78, 0x1FA79C, 0x168C8C, 0xE4502F, 0x1D4F9E);
        add(Shapes.sun(21, .07f), -6, 5.2f, -18, 5, 5, 0xF26B3A);
        for (int i = 0; i < 3; i++) { Prop p = add(Shapes.cloud(i), -4 + i * 6.5f, 8.4f + (i % 2) * 1.6f, -17, 2.0f, 1.3f, 0xFBF3DF); p.drift = .12f + .05f * i; }
        int[] sea = {0x2F8FC4, 0x2272B0, 0x1D5A9E, 0x1B7FA8, 0x46B1C2};
        for (int i = 0; i < 5; i++) { Prop p = add(Shapes.wave(52 + i * 6, .24f + .05f * i), 0, .2f - .1f * i, -15 + i * 2.1f, 150, 4.0f - i * .75f, sea[i]); sway(p, 0, .5f + .12f * i); p.drift = -1; }
        add(Shapes.hull(), 5.2f, 3.1f, -13.8f, 1.8f, .55f, 0xF6EBD6);
        add(Shapes.sail(), 5.1f, 3.65f, -13.9f, 2.6f, 3.0f, 0xE4502F);
        add(Shapes.hull(), -10.4f, 2.6f, -11.8f, 1.5f, .45f, 0x39224A);
        add(Shapes.sail(), -10.5f, 3.05f, -11.9f, 2.2f, 2.6f, 0xF2B21B);
        for (int s = -1; s <= 1; s += 2) {
            add(Cut.curve(3, -.18f, 0, .18f, 0, .16f, 2.2f, .42f, 4.6f, .22f, 4.65f, -.06f, 2.4f), s * 8.2f, 0, -4.2f, s, 1.25f, 0x8A4B2E);
            sway(add(Shapes.palm(8, s + 3), s * 8.7f, 3.4f, -4.1f, 5.2f, 4.8f, 0x1F8A6B), .03f, .9f);
            sway(add(Shapes.palm(6, s + 9), s * 8.6f, 3.9f, -4.0f, 3.6f, 3.4f, 0x6BA644), .05f, 1.2f);
            add(Cut.round(7, .8f, .55f, .5f, s + 4), s * 5.6f, .2f, -3.4f, 1, 1, 0xF7A08A);
            Prop u = add(Cut.of(-1.5f, 0, -1.0f, .58f, 0, .85f, 1.0f, .58f, 1.5f, 0, .75f, .12f, 0, 0, -.75f, .12f), s * 11, 2.3f, -3.4f, 1, 1.2f, s > 0 ? 0xE4502F : 0xF6EBD6);
            u.lean = s * .12f;
            add(Cut.sheet(.09f, 2.6f, .01f, 4), s * 11, 1.3f, -3.5f, 1, 1, 0x8A4B2E);
        }
        for (int i = 0; i < 4; i++) { Prop b = add(Shapes.bird(), -3 + i * 2.4f, 7 + (i % 3) * .8f, -12, .5f, .42f, 0x24345E); sway(b, .15f, 2 + i * .3f); b.drift = .25f; }
        crowd(10, 0xE4502F, 0xF6EBD6, 0x1D4F9E, 0xF2B21B, 0x1FA79C);
    }

    private void roof() {
        sky = 0xB7457F; ground = 0x6A4B8C; base = 0xE9D7E6; line = 0xFFF3E0; shade = 0x35205F; shadeA = .66f;
        sheets(0xE3C9D6, 0xD8B7CC, 0xF2B632, 0xEE9E2C, 0xE2465A, 0xCF3557, 0x3F5BC4, 0x1E1B4B);
        add(Cut.sheet(150, 7, .1f, 3), 0, 5.6f, -19.5f, 1, 1, 0xEE7A62);
        add(Cut.round(20, 2.4f, 2.4f, .15f, 3), 5.4f, 6.2f, -19, 1, 1, 0xF9C74A);
        for (int r = 0; r < 3; r++)
            for (int i = -14; i < 25; i++) {
                float h = 3.2f + 5.5f * M.hash(i, r + 70) - r * .7f, w = 1.7f + 1.3f * M.hash(i, r + 80), x = -15 + i * 3 + r * .9f, z = -17 + r * 3.4f;
                add(Cut.sheet(1, 1, .02f, i), x, h / 2 - .2f, z, w, h, r == 0 ? 0x7E3B86 : r == 1 ? 0x4B2C72 : 0x2C1D55);
                if (r > 0) for (int k = 0; k < 6; k++) if (M.hash(i * 7 + k, r + 90) > .45f) add(Cut.sheet(.26f, .36f, .03f, k), x + ((k % 3) - 1) * w * .27f, h * (.88f - .24f * (k / 3)) - .3f, z + .01f, 1, 1, k % 2 == 0 ? 0xF9C74A : 0xF28A50);
            }
        // A water tower and the wall of the roof.
        for (int s = -1; s <= 1; s += 2) add(Cut.of(-.05f, 0, .05f, 0, .05f, 3, -.05f, 3), -9.2f + s * .65f, 0, -6, 1.6f, 1, 0x1E1B4B);
        add(Cut.sheet(2.1f, 2.0f, .06f, 4), -9.2f, 3.7f, -5.9f, 1, 1, 0xD8693F);
        add(Cut.of(-1.3f, 0, 1.3f, 0, 0, .9f), -9.2f, 4.65f, -5.8f, 1, 1, 0x1E1B4B);
        add(Cut.sheet(150, 1.5f, .06f, 9), 0, .55f, -5, 1, 1, 0xA3466E);
        add(Cut.sheet(150, .28f, .04f, 10), 0, 1.4f, -4.95f, 1, 1, 0xF0C7A0);
        for (int i = 0; i < 3; i++) sway(add(Shapes.frond(4, .3f, .08f, i + 4), 7.6f + i * .9f, .6f, -4.4f, 1.6f, 1.7f - .25f * i, i == 1 ? 0x2A9D8F : 0x1C6E6A), .06f, 1.3f);
        add(Cut.sheet(3.4f, .8f, .04f, 11), 8.4f, .35f, -4.2f, 1, 1, 0xD8693F);
        // A string of small lamps.
        for (int i = 0; i < 12; i++) add(Cut.round(8, .13f, .15f, .3f, i), -9.4f + i * 1.7f, 5.1f - 1.2f * M.sin(((i % 6) + .5f) / 6f * M.PI), -4.6f, 1, 1, i % 2 == 0 ? 0xFCE08A : 0xF6EBD6);
        crowd(10, 0xF9C74A, 0x3F5BC4, 0xF6EBD6, 0xE2465A, 0x2A9D8F);
    }

    private void garden() {
        sky = 0x123F3A; ground = 0x1F6B55; base = 0xF3E8C8; line = 0xFFF8E0; shade = 0x23405C; shadeA = .64f;
        sheets(0xEFE2BC, 0xE6D5A6, 0x9CCB5C, 0x7FB64B, 0xF07EA6, 0xE2608F, 0xF2B21B, 0x4C2A7A);
        int[] g = {0x1B5C4C, 0x237A58, 0x2F9A62, 0x7FB64B, 0x0F4C52, 0xE2608F, 0x4C2A7A, 0xF2B21B, 0x2B59B8, 0xE4502F};
        add(Cut.sheet(150, 9, .1f, 1), 0, 9.5f, -19, 1, 1, 0x9FD8C6);
        for (int i = -10; i < 19; i++) add(Cut.sheet(.16f, 12, .02f, i), -16 + i * 4, 8, -18.5f, 1, 1, 0xF6EBD6);
        add(Cut.sheet(150, .16f, .02f, 12), 0, 9.4f, -18.4f, 1, 1, 0xF6EBD6);
        for (int r = 0; r < 3; r++)
            for (int i = -18; i < 30; i++) {
                float x = -14 + i * 2.55f + r * 1.1f, z = -15 + r * 4.2f, h = 8.4f - r * 1.9f + 2.2f * M.hash(i, r + 20);
                int j = i + 70, c = (j * 3 + r) % 7 == 5 ? g[5 + (j + r) % 5] : g[(j + r * 2) % 5];
                Prop p = add((j + r) % 3 == 0 ? Shapes.leaf(.2f) : Shapes.frond(5 + j % 3, .24f, .14f * (j % 2 == 0 ? 1 : -1), i + r * 12), x, -.4f, z, h * .9f, h, c);
                p.lean = (M.hash(i, r + 30) - .5f) * .5f;
                sway(p, .02f + .008f * r, .6f + .3f * M.hash(i, r + 40));
            }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) {
            Prop p = add(Shapes.frond(6, .28f, -.18f * s, i), s * (8.8f + i * .8f), -.2f, -3.2f + i * .3f, 3.6f, 3.9f - .5f * i, g[(i * 2 + 1) % 5]);
            p.lean = -s * (.1f + .12f * i);
            sway(p, .035f, .9f + .2f * i);
        }
        add(Cut.sheet(150, 1.0f, .08f, 9), 0, .35f, -4.4f, 1, 1, 0xF07EA6);
        for (int i = 0; i < 3; i++) { Prop b = add(Shapes.bird(), -5 + i * 4.8f, 6.2f + (i % 2), -7, .7f, .55f, g[7 + i]); sway(b, .2f, 2.4f + .4f * i); b.drift = .3f; }
        crowd(10, 0xF07EA6, 0xF6EBD6, 0xF2B21B, 0x4C2A7A, 0x9CCB5C);
    }

    private void snow() {
        sky = 0xA9CBE4; ground = 0xEDF1F2; base = 0xFBFBF6; line = 0xFFFFFF; shade = 0x6C86BE;
        sheets(0xE4ECEE, 0xD5E3EA, 0x7DB2D6, 0x5E9AC6, 0xD9363E, 0xBE2A3A, 0x23306B, 0xF2B21B);
        add(Shapes.hill(21, .55f, 3), -6, 0, -19, 150, 10, 0x7C9CC8);
        add(Shapes.hill(19, .6f, 8), 10, 0, -18, 150, 9, 0x93B3D6);
        add(Shapes.hill(16, .4f, 12), 0, 0, -15, 150, 5.4f, 0xDFE9F0);
        add(Shapes.hill(15, .45f, 15), 4, 0, -11.5f, 150, 3.6f, 0xF4F7F7);
        int[] h = {0xD9363E, 0xF2B21B, 0x23306B, 0xE77B3A, 0xBE2A3A, 0x3E7F8C};
        for (int i = 0; i < 6; i++) {
            float x = -11 + i * 4.4f, z = -10 + (i % 2) * 1.4f;
            add(Shapes.house(.32f), x, .6f, z, 2.6f, 3.4f + (i % 3) * .5f, h[i]);
            add(Cut.of(-.62f, .62f, 0, 1.06f, .62f, .62f, .62f, .74f, 0, 1.20f, -.62f, .74f), x, .6f, z + .01f, 2.6f, 3.4f + (i % 3) * .5f, 0xFBFBF6);
            for (int k = -1; k <= 1; k += 2) add(Cut.sheet(.42f, .58f, .03f, k), x + k * .5f, 2.1f, z + .02f, 1, 1, 0xFCDD8A);
            add(Cut.sheet(.5f, 1.0f, .03f, 5), x, 1.05f, z + .02f, 1, 1, 0x2B2140);
        }
        for (int i = 0; i < 9; i++) {
            float x = i < 4 ? -13 + i * 1.6f : 6.6f + (i - 4) * 1.6f, z = -6 + (i % 3) * .7f, t = 3 + 1.8f * M.hash(i, 4);
            add(Cut.of(-.42f, .1f, .42f, .1f, .2f, .42f, .32f, .42f, .13f, .72f, .2f, .72f, 0, 1, -.2f, .72f, -.13f, .72f, -.32f, .42f, -.2f, .42f), x, 0, z, t * .8f, t, i % 2 == 0 ? 0x1F5E57 : 0x2D7A66);
            add(Cut.of(-.12f, .78f, .02f, .74f, .13f, .77f, 0, 1.01f), x, 0, z + .01f, t * .8f, t, 0xFBFBF6);
        }
        add(Shapes.hill(27, .5f, 22), 0, -.1f, -4.2f, 150, 1.3f, 0xFBFBF6);
        for (int i = 0; i < 4; i++) { Prop b = add(Shapes.bird(), -6 + i * 3.4f, 7.4f + (i % 3) * .7f, -12, .5f, .42f, 0x2B2140); sway(b, .15f, 2 + i * .3f); b.drift = .2f; }
        crowd(10, 0xD9363E, 0x23306B, 0xF2B21B, 0x3E7F8C, 0xF6EBD6);
    }

    private void night() {
        sky = 0x17132B; ground = 0x2A2147; base = 0x3A2C60; line = 0xFCE9B8; shade = 0x0B0818; shadeA = .72f;
        sheets(0x5A4A8A, 0x4C3E7A, 0x1E9C94, 0x17837F, 0xF05A3C, 0xE2402F, 0xF7C531, 0xF07EA6);
        for (int i = 0; i < 34; i++) { Prop p = add(Shapes.star(i), -20 + 40 * M.hash(i, 1), 4.5f + 9 * M.hash(i, 2), -19, .35f + .5f * M.hash(i, 3), .35f + .5f * M.hash(i, 3), i % 4 == 0 ? 0xF7C531 : 0xF6EBD6); sway(p, .25f, .7f + M.hash(i, 5)); }
        // A big wheel turns in the distance.
        Prop w = add(Shapes.sun(12, .10f), -6.5f, .8f, -16, 9, 9, 0x4C3E9A); w.speed = -9;
        w = add(Shapes.sun(12, .30f), -6.5f, 2.15f, -15.9f, 6.3f, 6.3f, 0xF05A3C); w.speed = -9;
        w = add(Cut.round(14, .5f, .5f, .1f, 2), -6.5f, 5.3f, -15.8f, 1.8f, 1.8f, 0xF7C531);
        add(Cut.of(-1.8f, 0, -.9f, 0, 0, 4.4f, .9f, 0, 1.8f, 0, .3f, 5.2f, -.3f, 5.2f), -6.5f, 0, -15.7f, 1, 1, 0x1E9C94);
        for (int i = 0; i < 5; i++) {
            float x = 1.5f + i * 3.1f;
            add(Cut.sheet(2.5f, 2.6f, .05f, i), x, 1.3f, -11, 1, 1, new int[]{0xF05A3C, 0x1E9C94, 0xF07EA6, 0xF7C531, 0x4C3E9A}[i]);
            for (int k = 0; k < 5; k += 2) add(Cut.sheet(.5f, 2.6f, .03f, k), x - 1 + k * .5f, 1.3f, -10.95f, 1, 1, 0xF6EBD6);
            add(Cut.of(-1.55f, 0, 1.55f, 0, 0, 1.7f), x, 2.5f, -10.9f, 1, 1, new int[]{0xF7C531, 0xF05A3C, 0x1E9C94, 0xF07EA6, 0xF05A3C}[i]);
        }
        for (int r = 0; r < 2; r++) for (int i = 0; i < 11; i++) {
            float x = -10 + i * 2, y = 5.6f + r * 1.7f - 1.1f * M.sin((i + r * .5f) / 10f * M.PI);
            sway(add(Shapes.lantern(), x, y, -6 - r, .85f, 1.0f, new int[]{0xF7C531, 0xF05A3C, 0xF07EA6, 0xF6EBD6}[(i + r) % 4]), .08f, 1 + .13f * i);
        }
        add(Cut.sheet(150, 1.2f, .08f, 9), 0, .45f, -4.6f, 1, 1, 0xE2402F);
        for (int i = -16; i < 45; i++) add(Cut.of(-.45f, 1, .45f, 1, 0, 0), -21.7f + i * 1.5f, .1f, -4.55f, 1, .85f, i % 2 == 0 ? 0xF7C531 : 0xF6EBD6);
        crowd(12, 0xF7C531, 0xF05A3C, 0xF6EBD6, 0x1E9C94, 0xF07EA6);
    }
}
