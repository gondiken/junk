package qc.gfx;

import qc.sim.Court;
import qc.sim.Surface;

/** A place to play: its light, colours, scenery and air. */
public final class Venue {
    public static final int P_NONE = 0, P_PETALS = 1, P_FIREFLIES = 2, P_SNOW = 3, P_MOTES = 4, P_GULLS = 5;
    public static final int A_SEA = 0, A_FOREST = 1, A_GARDEN = 2, A_MEADOW = 3, A_CITY = 4, A_DESERT = 5, A_GLASS = 6, A_SNOW = 7;

    public String name, line;
    public Surface surface;
    public int particles, ambience;
    public int skyTop, skyHor, fog, sunCol, ambSky, ambGround;
    public float sunX, sunY, sunZ, sunPower = 0.75f, ambPower = 0.62f, fogDensity = 0.008f, sunGlow = 0.35f;
    /** Where the sun or its glow sits in the sky; lower than the light itself so it can be seen. */
    public float glowX = -0.5f, glowY = 0.75f, glowZ = -0.43f;
    public float aurora, stars, clouds = 0.22f;
    public int court, apron, lineCol = 0xF4F1E6, ground;
    public int accent;
    public boolean water;
    public int waterCol, waterDeep;
    public float waterY = -0.6f;
    /** How much of the sun a shadow takes away. */
    public float shade = 0.86f;
    public int theme;
    /** The colours that dark, dusky, bright and glowing parts of the picture lean towards. */
    public int[] tone;

    private static Venue make(int theme, String name, String line, Surface s, int particles, float sx, float sy, float sz) {
        Venue v = new Venue();
        v.theme = theme;
        v.ambience = theme;
        v.name = name;
        v.line = line;
        v.surface = s;
        v.particles = particles;
        float l = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
        v.sunX = sx / l; v.sunY = sy / l; v.sunZ = sz / l;
        return v;
    }

    private Venue sky(int top, int hor, int fog, float density) {
        skyTop = top; skyHor = hor; this.fog = fog; fogDensity = density;
        return this;
    }

    private Venue light(int sun, float power, int ambS, int ambG, float amb) {
        sunCol = sun; sunPower = power; ambSky = ambS; ambGround = ambG; ambPower = amb;
        return this;
    }

    private Venue paint(int court, int apron, int ground, int accent) {
        this.court = court; this.apron = apron; this.ground = ground; this.accent = accent;
        return this;
    }

    private Venue tone(int dark, int low, int high, int light) {
        tone = new int[]{dark, low, high, light};
        return this;
    }

    public static final Venue[] ALL = {
        make(0, "Heron Lagoon", "Salt air, slow water and a kind bounce.", Surface.HARD, P_GULLS, -0.55f, 0.85f, 0.42f)
            .sky(0x123F5C, 0xF0906C, 0x5B7F88, 0.0065f).light(0xFFB184, 0.36f, 0x5F93B4, 0x3E5560, 0.6f)
            .paint(0x1E7C86, 0x2B6A74, 0xA98C70, 0xE98F6B).tone(0x04161F, 0x14606A, 0xE8967A, 0xFFF0DC).sea(0x1C7C90, 0x0A3850, -0.7f),
        make(1, "Pine Hollow", "A clearing in the woods with short, quick grass.", Surface.GRASS, P_FIREFLIES, 0.6f, 0.8f, 0.42f)
            .sky(0x14383A, 0xD8B65E, 0x3F6450, 0.012f).light(0xFFC878, 0.34f, 0x5E9486, 0x3C5434, 0.58f)
            .paint(0x3F8644, 0x33703A, 0x2F5F34, 0xD9A441).tone(0x061A14, 0x1F5E3C, 0xC9B25C, 0xFFF6D4),
        make(2, "Tea Terraces", "Green steps, paper lanterns and slow red clay.", Surface.CLAY, P_PETALS, -0.45f, 0.75f, 0.35f)
            .sky(0x40264F, 0xF49A94, 0x7F6472, 0.0085f).light(0xFFAC8C, 0.38f, 0x8F7FA6, 0x5E4448, 0.58f)
            .paint(0xB64E3C, 0x93403A, 0x5A7A4C, 0xE8B84B).tone(0x1E0C1C, 0x8A2F3C, 0xEE9A8C, 0xFFEFE2),
        make(3, "Lavender Mill", "Purple rows and a windmill that never hurries.", Surface.CLAY, P_MOTES, 0.6f, 0.62f, 0.4f)
            .sky(0x2B2566, 0xEE92B8, 0x7E6796, 0.0075f).light(0xFFA898, 0.38f, 0x8880C4, 0x57466A, 0.58f)
            .paint(0x9A5488, 0x73447E, 0x6C7050, 0x8E78C2).tone(0x150C33, 0x5C3A8C, 0xE592BE, 0xFFEEF4).glow(-0.16f, 0.15f, 0.35f),
        make(4, "Rooftop Seven", "A quiet roof above the evening lights.", Surface.HARD, P_NONE, -0.7f, 0.6f, 0.45f)
            .sky(0x141B48, 0xE4766A, 0x5C4A74, 0.0075f).light(0xFF9C78, 0.32f, 0x6A70B8, 0x453C5C, 0.6f)
            .paint(0x3448A2, 0x553C78, 0x443F5C, 0xF0B45C).tone(0x080C2A, 0x3A3A8E, 0xF08A6A, 0xFFEFD8).glow(0.12f, 0.12f, 0.35f),
        make(5, "Dune Garden", "Warm sand, tall palms and long shadows.", Surface.CLAY, P_MOTES, 0.75f, 0.5f, 0.3f)
            .sky(0x27315E, 0xFBA048, 0xA8704E, 0.0075f).light(0xFFAA62, 0.42f, 0x8E82A4, 0x74503A, 0.54f)
            .paint(0x5E1F3E, 0xA86A40, 0xBC8450, 0x3E8E86).tone(0x1A1028, 0x7E3138, 0xF2A24E, 0xFFF2D2).glow(-0.2f, 0.2f, 0.4f),
        make(6, "The Glasshouse", "Polished boards under glass and old ferns.", Surface.WOOD, P_MOTES, -0.35f, 0.9f, 0.4f)
            .sky(0x123C40, 0x86C8A0, 0x4F7A68, 0.0095f).light(0xFFDFA0, 0.3f, 0x6FA898, 0x4A5C44, 0.6f)
            .paint(0xC47E34, 0x70462A, 0x55684C, 0x4F8F6B).tone(0x061F20, 0x2C6656, 0xE2A65A, 0xFFF6DC),
        make(7, "North Observatory", "Snow, stars and a soft indoor-fast court.", Surface.CARPET, P_SNOW, 0.35f, 0.85f, 0.3f)
            .sky(0x0B1230, 0x2F4C80, 0x2A426C, 0.0085f).light(0xB8CCFF, 0.3f, 0x6C8CCC, 0x44588A, 0.62f)
            .paint(0x2756B4, 0x3A5E9E, 0x8FA4C8, 0xF3C778).tone(0x050C26, 0x1E469C, 0x8FC0F0, 0xF4FAFF).night(1, 1),
    };

    private Venue glow(float x, float y, float power) {
        float l = (float) Math.sqrt(x * x + y * y + 1);
        glowX = x / l; glowY = y / l; glowZ = -1 / l;
        sunGlow = power;
        return this;
    }

    private Venue sea(int c, int deep, float y) {
        water = true; waterCol = c; waterDeep = deep; waterY = y;
        return this;
    }

    private Venue night(float aurora, float stars) {
        this.aurora = aurora; this.stars = stars; clouds = 0; sunGlow = 0;
        return this;
    }

    // ---- Building ----------------------------------------------------------------------------------------------

    /** Court furniture and scenery go into m. */
    public void build(Mesh m, Mesh waterMesh) {
        if (theme == 0) skirt(m);
        int from = m.n;
        net(m);
        fixtures(m);
        watchers(m);
        switch (theme) {
            case 0: lagoon(m); break;
            case 1: pines(m); break;
            case 2: terraces(m); break;
            case 3: mill(m); break;
            case 4: rooftop(m); break;
            case 5: dunes(m); break;
            case 6: glasshouse(m); break;
            default: observatory(m);
        }
        m.groundShade(from);
        if (water) {
            waterMesh.floor(-260, -330, 260, 60, waterY);
        }
    }

    /** The flat ground, shaded by the court program. The lagoon's sand spit gets its sloping edge from skirt. */
    public void ground(Mesh m) {
        m.origin().sway(0).jitter(0);
        if (theme == 0) {
            int k = 160;
            for (int i = 0; i < k; i++) {
                double a = 2 * Math.PI * i / k, b = 2 * Math.PI * (i + 1) / k;
                float ra = edge(a), rb = edge(b);
                m.tri(0, 0, 0, (float) Math.cos(b) * rb, 0, (float) Math.sin(b) * rb * 1.35f, (float) Math.cos(a) * ra, 0, (float) Math.sin(a) * ra * 1.35f);
            }
        } else if (theme == 4) m.floor(-15, -25, 15, 25, 0);
        else for (int i = -3; i < 3; i++) for (int j = -4; j < 1; j++) m.floor(i * 34, j * 34, i * 34 + 34, j * 34 + 34, 0);
    }

    private void skirt(Mesh m) {
        int k = 160;
        m.origin().sway(0).jitter(0);
        for (int i = 0; i < k; i++) {
            double a = 2 * Math.PI * i / k, b = 2 * Math.PI * (i + 1) / k;
            float ra = edge(a), rb = edge(b);
            float ax = (float) Math.cos(a) * ra, az = (float) Math.sin(a) * ra * 1.35f, bx = (float) Math.cos(b) * rb, bz = (float) Math.sin(b) * rb * 1.35f;
            m.color(0xD9C698);
            m.quad(ax * 1.12f, -0.95f, az * 1.12f, ax, 0, az, bx, 0, bz, bx * 1.12f, -0.95f, bz * 1.12f);
        }
    }

    /** Distance from the middle to the water's edge. The water shader draws its foam along the same curve. */
    private static float edge(double angle) {
        double q = Math.atan2(Math.sin(angle), Math.cos(angle)) * 7.0028;
        return (float) (19.5 + 1.7 * Math.sin(q * 1.9) + 1.1 * Math.sin(q * 0.7 + 1));
    }

    /** What feet leave behind: exposed soil, dusted clay or pale scuffs. */
    public int wear() {
        return surface == Surface.GRASS ? 0xB6A06C : Mesh.mix(court, 0xFFE2C4, 0.45f);
    }

    /** The surface as a number for the court shader. */
    public int kind() {
        return surface == Surface.HARD ? 0 : surface == Surface.CLAY ? 1 : surface == Surface.GRASS ? 2 : surface == Surface.WOOD ? 3 : 4;
    }

    private void net(Mesh m) {
        float h = Court.NET_HALF + 0.25f;
        m.origin().color(0x3E4A50);
        for (int k = -1; k <= 1; k += 2) m.cone(k * h, 0, 0, 0.05f, 0.045f, 1.12f, 8);
        // Real strands, so the far court stays visible through the net.
        m.color(0x57636A);
        int cols = 52, rows = 6;
        float t = 0.007f;
        for (int i = 0; i <= cols; i++) {
            float x = -h + 2 * h * i / cols, top = Court.netHeight(x);
            m.quad(x - t, 0.03f, 0, x + t, 0.03f, 0, x + t, top, 0, x - t, top, 0);
            m.quad(x + t, 0.03f, 0, x - t, 0.03f, 0, x - t, top, 0, x + t, top, 0);
        }
        for (int i = 0; i < 16; i++) {
            float x0 = -h + 2 * h * i / 16, x1 = -h + 2 * h * (i + 1) / 16;
            float a = Court.netHeight(x0), b = Court.netHeight(x1);
            for (int j = 1; j < rows; j++) {
                float f = j / (float) rows;
                m.color(0x57636A);
                m.quad(x0, a * f - t, 0, x1, b * f - t, 0, x1, b * f + t, 0, x0, a * f + t, 0);
            }
            m.color(0xF7F4EA);
            m.quad(x0, a - 0.06f, 0.012f, x1, b - 0.06f, 0.012f, x1, b, 0.012f, x0, a, 0.012f);
            m.quad(x0, a, 0.012f, x1, b, 0.012f, x1, b, -0.012f, x0, a, -0.012f);
            m.quad(x1, b - 0.06f, -0.012f, x0, a - 0.06f, -0.012f, x0, a, -0.012f, x1, b, -0.012f);
        }
        m.color(0xF7F4EA);
        m.quad(-0.03f, 0, 0.014f, 0.03f, 0, 0.014f, 0.03f, 0.91f, 0.014f, -0.03f, 0.91f, 0.014f);
    }

    /** Benches and an umpire's chair, standing at every court. */
    private void fixtures(Mesh m) {
        m.origin();
        for (int k = -1; k <= 1; k += 2) {
            m.color(0xB98A5A);
            m.box(7.2f, 0.42f, k * 2.6f, 0.45f, 0.06f, 1.7f);
            m.box(7.42f, 0.48f, k * 2.6f, 0.05f, 0.42f, 1.7f);
            m.color(0x6B5644);
            m.box(7.2f, 0, k * 2.6f - 0.65f, 0.4f, 0.42f, 0.07f);
            m.box(7.2f, 0, k * 2.6f + 0.65f, 0.4f, 0.42f, 0.07f);
            m.color(accent);
            m.box(7.15f, 0.48f, k * 2.6f + 0.35f, 0.3f, 0.26f, 0.45f);
        }
        m.color(0xEDE6D6);
        m.box(6.6f, 1.45f, 0, 0.6f, 0.07f, 0.6f);
        m.box(6.88f, 1.5f, 0, 0.05f, 0.6f, 0.6f);
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2)
            m.bar(6.6f + a * 0.4f, 0, b * 0.4f, 6.6f + a * 0.25f, 1.45f, b * 0.25f, 0.03f, 4);
        for (int i = 1; i < 4; i++) m.box(6.27f, i * 0.36f, 0, 0.04f, 0.04f, 0.62f);
    }

    /** Someone sitting quietly: x and z place them, y is the seat height, yaw 0 faces the camera. */
    private void sitter(Mesh m, float x, float y, float z, float yaw, int shirt, int skin, int hair, int legs) {
        Models.load();
        int[] c = new int[Models.MATERIALS];
        java.util.Arrays.fill(c, 0xF1EFE9);
        c[Models.SKIN] = skin; c[Models.SHIRT] = shirt; c[Models.BOTTOM] = legs; c[Models.HAIR] = hair;
        c[Models.OUTSOLE] = 0x6B4A3A; c[Models.ACCENT] = shirt;
        boolean she = ((shirt >> 3 ^ skin >> 9 ^ hair) & 1) == 0;
        m.at(x, y, z, yaw + 3.14159f, 1).jitter(0).sway(0);
        m.piece((she ? Models.female : Models.male).pieces.get("sitter"), c);
        m.origin();
    }

    /** An umpire and a handful of friends of the club, so that no court feels abandoned. */
    private void watchers(Mesh m) {
        int[] skin = {0xF0C9A4, 0x8A5A3C, 0xC58A60, 0xE2AE86, 0x5E3D2B, 0xDDA57C};
        int[] hair = {0x3A2A24, 0x1F1A1C, 0x8B5A36, 0xD0A860, 0x2A2224, 0x9A9A9C};
        int[] cloth = {0xF6F2E8, 0xE98F6B, 0x7FB2A0, 0xF0C060, 0x8FB3D9, 0xC9728A, 0x3F7F86};
        sitter(m, 6.62f, 1.55f, 0, -1.5708f, 0x2F3E57, skin[theme % 6], hair[(theme + 2) % 6], 0xEDE6D6);
        sitter(m, 7.2f, 0.52f, -3.0f, -1.5708f, cloth[(theme + 1) % 7], skin[(theme + 3) % 6], hair[(theme + 4) % 6], 0x565A66);
        // A bench behind the far baseline.
        float bz = theme == 4 ? -20.6f : theme == 6 ? -20.4f : -19.9f;
        for (int k = -1; k <= 1; k += 2) {
            float cx = k * 4.1f;
            m.color(0xB98A5A).box(cx, 0.42f, bz, 3.0f, 0.07f, 0.45f);
            m.box(cx, 0.72f, bz - 0.24f, 3.0f, 0.22f, 0.05f);
            m.color(0x6B5644).box(cx - 1.3f, 0, bz, 0.08f, 0.42f, 0.4f);
            m.box(cx + 1.3f, 0, bz, 0.08f, 0.42f, 0.4f);
            for (int i = 0; i < 3; i++) {
                int q = theme * 3 + i + (k > 0 ? 3 : 0);
                if (q % 4 == 1) continue; // an empty seat here and there
                sitter(m, cx + (i - 1) * 0.92f, 0.52f, bz + 0.02f, -k * 0.12f, cloth[q % 7], skin[(q * 5 + 1) % 6], hair[(q * 7 + 2) % 6], q % 2 == 0 ? 0x565A66 : 0x8A7A66);
            }
        }
    }

    private void bush(Mesh m, float x, float z, float s, int c) {
        m.origin().jitter(0).sway(0.12f).color(c);
        int cell = m.rnd.nextInt(3) == 0 ? Mesh.BROAD : Mesh.SMALL;
        m.crown(cell, x, 0.34f * s, z, 0.62f * s, 0.48f * s, 0.6f * s, 20, 0.62f * s);
        m.crown(cell, x + 0.5f * s, 0.24f * s, z + 0.15f * s, 0.42f * s, 0.34f * s, 0.4f * s, 11, 0.5f * s);
        m.sway(0);
    }

    private void tree(Mesh m, float x, float z, float s, int leaf, int trunk) {
        tree(m, x, z, s, leaf, trunk, Mesh.BROAD, 1);
    }

    private void tree(Mesh m, float x, float z, float s, int leaf, int trunk, int cell, float full) {
        m.at(x, 0, z, m.rand(0, 6), s).sway(0).jitter(0.03f).mat(Mesh.BARK).color(trunk);
        m.cone(0, 0, 0, 0.20f, 0.12f, 0.5f, 9);
        m.cone(0, 0.5f, 0, 0.12f, 0.085f, 1.3f, 9);
        m.bar(0, 1.5f, 0, 0.55f, 2.3f, 0.12f, 0.055f, 6);
        m.bar(0, 1.4f, 0, -0.50f, 2.2f, -0.2f, 0.050f, 6);
        m.bar(0, 1.7f, 0, 0.05f, 2.7f, 0.1f, 0.06f, 6);
        m.mat(0).sway(0.8f).jitter(0).color(leaf);
        int k = Math.round(46 * full);
        m.crown(cell, 0, 2.75f, 0, 1.10f, 0.85f, 1.05f, k, 0.78f);
        m.crown(cell, 0.78f, 2.30f, 0.2f, 0.72f, 0.56f, 0.7f, k * 5 / 9, 0.70f);
        m.crown(cell, -0.72f, 2.25f, -0.2f, 0.76f, 0.58f, 0.7f, k * 5 / 9, 0.70f);
        m.crown(cell, 0.1f, 2.15f, 0.62f, 0.62f, 0.46f, 0.5f, k * 4 / 9, 0.66f);
        m.origin().sway(0);
    }

    private void pine(Mesh m, float x, float z, float s, int leaf) {
        pine(m, x, z, s, leaf, Mesh.PINE);
    }

    /** Whorls of drooping branches; trees far away get fewer and bigger ones. */
    private void pine(Mesh m, float x, float z, float s, int leaf, int cell) {
        boolean far = z < -48 || Math.abs(x) > 38;
        m.at(x, 0, z, m.rand(0, 6), s).sway(0).jitter(0.03f).mat(Mesh.BARK).color(0x6F5440);
        m.cone(0, 0, 0, 0.15f, 0.015f, 4.55f, far ? 5 : 8);
        m.mat(0).jitter(0).color(leaf);
        int tiers = far ? 7 : 12;
        for (int i = 0; i < tiers; i++) {
            float t = i / (tiers - 1f), y = 0.70f + 3.95f * (1 - (float) Math.pow(1 - t, 1.35)), r = 1.45f * (float) Math.pow(1 - t * 0.93f, 0.9) * m.rand(0.9f, 1.08f);
            int n = far ? 5 : t > 0.6f ? 5 : 7;
            m.sway(0.2f + t);
            for (int k = 0; k < n; k++) {
                float a = 6.2832f * (k + (i & 1) * 0.5f) / n + m.rand(-0.2f, 0.2f);
                float l = r * m.rand(0.9f, 1.1f);
                m.frond(cell, 0, y, 0, a, l, l * 0.98f, 0.10f + 1.15f * t * t, 0.75f * (1 - 0.6f * t), far ? 1 : 2);
                // The same branch seen from the side
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a), h = l * 0.62f, d = 0.24f - 0.95f * t * t;
                m.card(cell, 0, y + h * 0.5f, 0, ca * l, -d * l, sa * l, 0, -h, 0, ca * 0.5f, 0.8f, sa * 0.5f, 0.95f, 0.62f);
            }
        }
        m.origin().sway(0);
    }

    private void palm(Mesh m, float x, float z, float s) {
        m.at(x, 0, z, m.rand(0, 6), s).sway(0).jitter(0.10f).mat(Mesh.BARK).color(0x9A7A58);
        float px = 0, py = 0;
        for (int i = 0; i < 14; i++) {
            float q = (i + 1) * 0.45f, nx = 0.02f * q * q, ny = py + 0.31f;
            float r = 0.15f - i * 0.0045f + (i == 0 ? 0.04f : 0);
            m.bar(px, py, 0, nx, ny + 0.03f, 0, r, 9);
            px = nx;
            py = ny;
        }
        m.jitter(0).mat(0).sway(0.9f);
        int[] green = {0x7FB05E, 0x5F9A52, 0x8DB868, 0x4F8A4C};
        for (int i = 0; i < 17; i++) {
            float up = i < 6 ? 1.05f : i < 12 ? 0.55f : -0.05f;
            m.color(i > 14 ? 0xB59A5C : green[i & 3]);
            m.frond(Mesh.FROND, px, py + 0.05f, 0, i * 2.39996f, m.rand(1.9f, 2.35f), 0.95f, up + m.rand(-0.12f, 0.12f), i < 6 ? 1.7f : 1.9f, 6);
        }
        m.sway(0).jitter(0.05f).color(0x7A5B3A);
        for (int i = 0; i < 4; i++) m.blob(px + 0.16f * (float) Math.cos(i * 1.7f), py - 0.08f, 0.16f * (float) Math.sin(i * 1.7f), 0.10f, 0.12f, 0.10f, 6, 8, 0);
        m.origin().jitter(0);
    }

    /** Tufts of grass or wild flowers scattered beside the court. */
    private void tufts(Mesh m, int cell, int n, float x0, float x1, float w, float h, int c) {
        m.origin().jitter(0).sway(0.35f).color(c);
        for (int i = 0; i < n; i++) {
            float s = m.rnd.nextBoolean() ? 1 : -1, k = m.rand(0.7f, 1.25f);
            m.tuft(cell, s * m.rand(x0, x1), -0.02f, m.rand(-25, 10), w * k, h * k, 2);
        }
        m.sway(0);
    }

    private void rock(Mesh m, float x, float z, float s, int c) {
        m.at(x, 0, z, m.rand(0, 6), s).jitter(0.03f).mat(Mesh.STONE + 20).color(c);
        m.blob(0, 0.12f, 0, 0.6f, 0.42f, 0.5f, 9, 14, 0.13f);
        m.origin().mat(0);
        m.jitter(0);
    }

    private void fence(Mesh m, int post, int rail, float x, float z) {
        m.origin().mat(Mesh.BARK);
        for (int k = -1; k <= 1; k += 2) {
            for (int i = 0; i <= 12; i++) {
                m.color(post);
                m.box(k * x, 0, -z + i * z / 6, 0.1f, 1.0f, 0.1f);
            }
            m.color(rail);
            m.box(k * x, 0.82f, 0, 0.06f, 0.09f, 2 * z);
            m.box(k * x, 0.45f, 0, 0.06f, 0.07f, 2 * z);
        }
        for (int i = 0; i <= 8; i++) {
            m.color(post);
            m.box(-x + i * x / 4, 0, -z, 0.1f, 1.0f, 0.1f);
        }
        m.color(rail);
        m.box(0, 0.82f, -z, 2 * x, 0.09f, 0.06f);
        m.box(0, 0.45f, -z, 2 * x, 0.07f, 0.06f);
        m.mat(0);
    }

    private void hills(Mesh m, final float base, final float amp, final float fx, final float phase, int c, float z0, float z1) {
        m.origin().jitter(0).mat(theme == 7 ? Mesh.SNOW : Mesh.WOODS).color(c);
        final float a = z0, b = z1;
        m.terrain(-190, 190, z0, z1, 46, 5, new Mesh.Height() {
            public float y(float x, float z) {
                float k = (z - b) / (a - b);
                return -0.3f + (base + amp * (float) (Math.sin(x * fx + phase) + 0.5 * Math.sin(x * fx * 2.3 + phase * 2))) * (float) Math.sin(Math.min(1, k * 1.25f) * Math.PI / 2);
            }
        });
        m.jitter(0).mat(0);
    }

    // ---- The eight places --------------------------------------------------------------------------------------

    private void lagoon(Mesh m) {
        m.origin();
        // Boardwalk leading out over the water behind the far baseline.
        m.jitter(0.12f).color(0xC7A67A);
        for (int i = 0; i < 40; i++) m.box(-9.5f, -0.02f, -24 - i * 0.62f, 2.0f, 0.08f, 0.54f);
        m.color(0x8E7355).jitter(0);
        for (int i = 0; i < 9; i++) for (int k = -1; k <= 1; k += 2) m.cone(-9.5f + k * 0.95f, -1.2f, -25 - i * 2.9f, 0.08f, 0.08f, 2.0f, 6);
        // Boat house on stilts.
        m.at(-9.5f, 0, -52, 0.15f, 1.35f).color(0xEFE4CF).box(0, 0.2f, 0, 4.2f, 2.5f, 3.4f);
        m.mat(Mesh.TILES).color(0xD97F5C);
        m.quad(-2.5f, 2.6f, 2.1f, 2.5f, 2.6f, 2.1f, 2.5f, 4.0f, 0, -2.5f, 4.0f, 0);
        m.quad(2.5f, 2.6f, -2.1f, -2.5f, 2.6f, -2.1f, -2.5f, 4.0f, 0, 2.5f, 4.0f, 0);
        m.mat(0);
        m.color(0xEFE4CF);
        m.tri(2.1f, 2.7f, 1.7f, 2.1f, 2.7f, -1.7f, 2.1f, 3.85f, 0);
        m.tri(-2.1f, 2.7f, -1.7f, -2.1f, 2.7f, 1.7f, -2.1f, 3.85f, 0);
        m.color(0x4F8C93).box(0, 0.3f, 1.72f, 0.9f, 1.8f, 0.06f);
        m.box(-1.35f, 1.1f, 1.72f, 0.7f, 0.7f, 0.06f);
        m.box(1.35f, 1.1f, 1.72f, 0.7f, 0.7f, 0.06f);
        // Sail boats at rest.
        float[][] boats = {{16, -62, 1.5f}, {30, -95, 2.0f}, {-32, -88, 1.8f}, {4, -120, 2.2f}};
        int[] sails = {0xFFF6E4, 0xF2B79B, 0xFFF6E4, 0xCFE3DF};
        for (int i = 0; i < boats.length; i++) {
            m.at(boats[i][0], waterY, boats[i][1], 0.5f + i, boats[i][2]).color(0x8A5B45);
            m.blob(0, 0.1f, 0, 1.6f, 0.45f, 0.55f, 6, 10, 0);
            m.color(0xE8D9BC).box(0, 0.36f, 0, 1.9f, 0.1f, 0.6f);
            m.color(0x6B5644).cone(0.1f, 0.4f, 0, 0.05f, 0.04f, 4.4f, 5);
            m.sway(-1).color(sails[i]);
            m.tri(0.02f, 0.9f, 0, 0.02f, 4.6f, 0, -1.7f, 0.95f, 0.1f);
            m.tri(0.02f, 0.9f, 0, -1.7f, 0.95f, 0.1f, 0.02f, 4.6f, 0);
            m.tri(0.2f, 1.0f, 0, 1.5f, 0.9f, 0.1f, 0.2f, 4.0f, 0);
            m.tri(0.2f, 1.0f, 0, 0.2f, 4.0f, 0, 1.5f, 0.9f, 0.1f);
            m.sway(0);
        }
        hills(m, 7, 3.5f, 0.045f, 0.6f, 0x86ADA6, -235, -190);
        hills(m, 4, 2.5f, 0.06f, 2.2f, 0x9DBDB2, -190, -160);
        float[][] pl = {{-11.5f, -14, 1.15f}, {12.2f, -19, 1.3f}, {-12.8f, -4, 1.0f}, {12.8f, -8, 1.1f}, {-13, 7, 1.1f}, {13.2f, 5, 1.2f}, {9.0f, -24, 1.1f}, {-5.5f, -23.5f, 1.2f}};
        for (float[] q : pl) palm(m, q[0], q[1], q[2]);
        for (int i = 0; i < 26; i++) {
            float s = m.rnd.nextBoolean() ? 1 : -1;
            float x = s * m.rand(9.6f, 14.5f), z = m.rand(-21, 10);
            if (i % 3 == 0) rock(m, x, z, m.rand(0.6f, 1.5f), 0xB9B3A4);
            else bush(m, x, z, m.rand(0.6f, 1.2f), i % 2 == 0 ? 0x7FAE78 : 0x95BC86);
        }
        reeds(m, 40, 0x9DB57A);
    }

    private void reeds(Mesh m, int n, int c) {
        tufts(m, Mesh.GRASS, n * 2, 9.8f, 16, 1.0f, 0.95f, c);
    }

    private void pines(Mesh m) {
        fence(m, 0x8A6A4B, 0xA58460, 10.2f, 21);
        for (int i = 0; i < 190; i++) {
            float x = m.rand(-60, 60), z = m.rand(-78, 14);
            if (Math.abs(x) < 12 && z > -25) continue;
            if (z > -5 && Math.abs(x) < 14) continue;
            if (z > -34 && Math.abs(x + 9) < 6.5f) continue; // keeps the cabin in view
            int[] c = {0x3F6B4B, 0x4C7A52, 0x567F4E, 0x36604A};
            pine(m, x, z, m.rand(1.3f, 2.7f) * (z < -40 ? 1.4f : 1), c[i & 3]);
        }
        hills(m, 15, 5, 0.04f, 1, 0x7DA088, -190, -110);
        hills(m, 9, 4, 0.05f, 3, 0x5E8A68, -115, -80);
        // Cabin with warm windows.
        m.at(-7.5f, 0, -30, 0.25f, 1.25f).jitter(0.08f).mat(Mesh.PLANKS).color(0x9B6E4A);
        for (int i = 0; i < 9; i++) m.box(0, i * 0.28f, 0, 5, 0.26f, 3.6f);
        m.jitter(0).mat(Mesh.TILES).color(0x5A4336);
        m.quad(-2.9f, 2.4f, 2.3f, 2.9f, 2.4f, 2.3f, 2.9f, 4.3f, 0, -2.9f, 4.3f, 0);
        m.quad(2.9f, 2.4f, -2.3f, -2.9f, 2.4f, -2.3f, -2.9f, 4.3f, 0, 2.9f, 4.3f, 0);
        m.mat(Mesh.PLANKS).color(0x9B6E4A).tri(2.5f, 2.5f, 1.8f, 2.5f, 2.5f, -1.8f, 2.5f, 4.0f, 0);
        m.tri(-2.5f, 2.5f, -1.8f, -2.5f, 2.5f, 1.8f, -2.5f, 4.0f, 0);
        m.mat(0).sway(-1).color(0xFFE2A0).box(-1.4f, 0.9f, 1.82f, 0.9f, 0.8f, 0.05f);
        m.box(1.4f, 0.9f, 1.82f, 0.9f, 0.8f, 0.05f);
        m.sway(0).color(0x6B4C36);
        for (int s = -1; s <= 1; s += 2) {
            m.box(1.4f * s, 0.78f, 1.85f, 1.15f, 0.12f, 0.12f);
            m.box(1.4f * s, 1.68f, 1.85f, 1.15f, 0.10f, 0.10f);
            m.box(1.4f * s, 0.9f, 1.86f, 0.05f, 0.8f, 0.05f);
            m.box(1.4f * s, 1.27f, 1.86f, 0.9f, 0.05f, 0.05f);
        }
        m.color(0x5A4336).box(0, 0, 1.82f, 0.85f, 1.8f, 0.05f);
        m.mat(Mesh.STONE).color(0x9A938A).box(1.5f, 2.6f, -0.6f, 0.6f, 2.2f, 0.6f);
        m.mat(0);
        for (int i = 0; i < 40; i++) {
            float s = m.rnd.nextBoolean() ? 1 : -1, x = s * m.rand(10.8f, 16), z = m.rand(-24, 10);
            if (i % 4 == 0) rock(m, x, z, m.rand(0.6f, 1.6f), 0x9CA093);
            else bush(m, x, z, m.rand(0.5f, 1.1f), i % 2 == 0 ? 0x5E9152 : 0x7BA55C);
        }
        flowers(m, 66, new int[]{0xE4E6A8, 0xD8DFA0, 0xE8EAC8});
        tufts(m, Mesh.GRASS, 90, 9.0f, 15.5f, 0.7f, 0.42f, 0x8FB765);
    }

    private void flowers(Mesh m, int n, int[] cs) {
        for (int i = 0; i < cs.length; i++) tufts(m, Mesh.FLOWERS, n / cs.length, 9.2f, 15, 0.62f, 0.5f, cs[i]);
    }

    private void terraces(Mesh m) {
        // Stepped hillsides planted with rows of tea.
        for (int side = -1; side <= 1; side++) {
            for (int i = 0; i < 9; i++) {
                float h = 1.0f * (i + 1);
                m.origin().jitter(0).mat(Mesh.WOODS).color(i % 2 == 0 ? 0x93AE62 : 0x86A35B);
                if (side == 0) m.box(0, h - 1.2f, -34 - i * 4.4f - 30, 150, 1.2f, 60 + 4.4f);
                else m.box(side * (17 + i * 3.6f + 25), h - 1.2f, -20, 50, 1.2f, 90);
            }
        }
        for (int i = 0; i < 8; i++) {
            for (int k = 0; k < 34; k++) {
                m.origin().sway(0.08f).color(k % 3 == 0 ? 0x6FA050 : 0x5E9148);
                m.crown(Mesh.SMALL, -40 + k * 2.4f, i + 1.05f, -35.3f - i * 4.4f, 1.45f, 0.62f, 0.8f, 13, 1.25f);
            }
            for (int k = 0; k < 14; k++) for (int s = -1; s <= 1; s += 2) {
                m.color(k % 3 == 0 ? 0x6FA050 : 0x5E9148);
                m.crown(Mesh.SMALL, s * (18.4f + i * 3.6f), i + 1.05f, -34 + k * 3.2f, 0.75f, 0.56f, 1.6f, 12, 1.2f);
            }
        }
        m.sway(0).jitter(0);
        // A small open pavilion.
        m.mat(Mesh.STONE).at(6.5f, 0, -27.5f, 0, 1.25f).color(0xD8C7A5).box(0, 0, 0, 5.4f, 0.3f, 3.8f);
        m.mat(0).color(0x8E4B3A);
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) m.cone(a * 2.2f, 0.3f, b * 1.4f, 0.12f, 0.11f, 2.5f, 8);
        m.mat(Mesh.TILES).color(0x54616B);
        float[][] e = {{-3.3f, 2.5f}, {3.3f, 2.5f}, {3.3f, -2.5f}, {-3.3f, -2.5f}};
        for (int i = 0; i < 4; i++) {
            float[] a = e[i], b = e[(i + 1) % 4];
            m.quad(a[0], 2.9f, a[1], b[0], 2.9f, b[1], b[0] * 0.45f, 3.7f, b[1] * 0.3f, a[0] * 0.45f, 3.7f, a[1] * 0.3f);
            m.quad(a[0] * 0.45f, 3.7f, a[1] * 0.3f, b[0] * 0.45f, 3.7f, b[1] * 0.3f, 0.4f * Math.signum(b[0]), 4.6f, 0, 0.4f * Math.signum(a[0]), 4.6f, 0);
        }
        m.mat(0).color(0xB9975F).box(0, 0.3f, -0.4f, 1.5f, 0.55f, 0.8f);
        // Lantern strings along both sides.
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 6; i++) {
                float z = -20 + i * 6;
                m.origin().color(0x7A5B45).cone(s * 9.6f, 0, z, 0.07f, 0.05f, 3.1f, 6);
                if (i == 5) continue;
                for (int k = 0; k < 5; k++) {
                    float f = (k + 0.5f) / 5, y = 3.0f - 0.55f * (1 - (2 * f - 1) * (2 * f - 1));
                    m.sway(-1).color((k & 1) == 0 ? 0xF9D98F : 0xF3AE86);
                    m.blob(s * 9.6f, y - 0.2f, z + f * 6, 0.17f, 0.2f, 0.17f, 5, 8, 0);
                }
                m.sway(0);
            }
        }
        // Blossom trees.
        float[][] t = {{-11, -23, 1.7f}, {-12.6f, -11, 1.4f}, {12.4f, -15, 1.5f}, {12.6f, -2, 1.3f}, {-12.8f, 3, 1.4f}, {-4, -26, 1.5f}};
        for (int i = 0; i < t.length; i++) tree(m, t[i][0], t[i][1], t[i][2], i % 2 == 0 ? 0xF6B9C6 : 0xF8CFD2, 0x6B4E42, Mesh.BLOSSOM, 1.35f);
        tufts(m, Mesh.GRASS, 80, 9.4f, 15, 0.7f, 0.42f, 0x9DBB66);
        flowers(m, 26, new int[]{0xE8EAC8, 0xF0D8C8});
        for (int i = 0; i < 22; i++) bush(m, (m.rnd.nextBoolean() ? 1 : -1) * m.rand(10.5f, 14), m.rand(-26, 9), m.rand(0.5f, 1), 0x6E9A55);
        hills(m, 22, 8, 0.035f, 2, 0xA7BFA6, -230, -140);
    }

    private void mill(Mesh m) {
        // Lavender rows running to the horizon.
        for (int s = -1; s <= 1; s += 2)
            for (int i = 0; i < 16; i++) lavender(m, s * (12 + i * 2.1f), -95, 12, 1.5f);
        for (int i = 0; i < 9; i++) lavender(m, -8.4f + i * 2.1f, -95, -27, 1.5f);
        fence(m, 0xE8DFCB, 0xF3ECDC, 10, 21.5f);
        // The mill tower; its sails are drawn separately because they turn.
        m.at(MILL_X, 0, MILL_Z, 0, 1).mat(Mesh.STONE).color(0xE6DAC2).cone(0, 0, 0, 3.0f, 2.1f, 8.2f, 28);
        m.mat(Mesh.TILES).color(0x9A5A45).cone(0, 8.2f, 0, 2.45f, 0.1f, 2.4f, 28);
        m.mat(0);
        m.color(0x6B5C73).box(0, 0, 2.85f, 1.1f, 2.0f, 0.3f);
        m.box(0, 4.6f, 2.35f, 0.7f, 0.9f, 0.3f);
        m.color(0x6B5644).bar(0, 8.0f, 1.6f, 0, 8.0f, 3.1f, 0.16f, 6);
        // Farm house.
        m.at(-17, 0, -52, 0.4f, 1.6f).color(0xF0E2C8).box(0, 0, 0, 6, 2.6f, 4);
        m.mat(Mesh.TILES).color(0xC2704F);
        m.quad(-3.3f, 2.5f, 2.4f, 3.3f, 2.5f, 2.4f, 3.3f, 4.2f, 0, -3.3f, 4.2f, 0);
        m.quad(3.3f, 2.5f, -2.4f, -3.3f, 2.5f, -2.4f, -3.3f, 4.2f, 0, 3.3f, 4.2f, 0);
        m.mat(0);
        m.color(0x7788A8).box(-1.5f, 1, 2.02f, 0.8f, 1, 0.05f);
        m.box(1.5f, 1, 2.02f, 0.8f, 1, 0.05f);
        // Cypresses.
        for (int i = 0; i < 12; i++) {
            float x = -34 + i * 6.2f + m.rand(-1, 1), z = -64 + m.rand(-6, 6);
            m.origin().jitter(0).sway(0.4f).color(0x5F8258).crown(Mesh.SMALL, x, 2.4f, z, 0.95f, 2.6f, 0.95f, 46, 1.25f);
            m.crown(Mesh.SMALL, x, 5.0f, z, 0.58f, 2.0f, 0.58f, 26, 0.95f);
        }
        m.sway(0);
        float[][] t = {{-12.5f, -23, 1.5f}, {12.8f, -12, 1.4f}, {-13, 2, 1.3f}};
        for (float[] q : t) tree(m, q[0], q[1], q[2], 0x9DB36B, 0x6C5744, Mesh.LONG, 1.2f);
        tufts(m, Mesh.GRASS, 80, 9.2f, 11.2f, 0.7f, 0.40f, 0xB7B870);
        hills(m, 9, 4, 0.04f, 0.4f, 0xA99FC0, -210, -140);
        hills(m, 5, 2.5f, 0.05f, 2.4f, 0xB4AE92, -145, -100);
    }

    public static final float MILL_X = 9.5f, MILL_Z = -40;

    private void lavender(Mesh m, float x, float z0, float z1, float step) {
        for (float z = z1; z > z0; z -= step) {
            boolean away = z < -45;
            step = away ? 1.7f : 0.62f;
            m.origin().sway(0.30f).jitter(0).color(m.rnd.nextBoolean() ? 0xB9A6E0 : 0x9F8CD2);
            float w = away ? 2.0f : 1.25f, h = away ? 1.0f : 0.86f;
            m.tuft(Mesh.LAVENDER, x + m.rand(-0.12f, 0.12f), -0.02f, z, w, h, away ? 2 : 3);
        }
        m.sway(0);
    }

    private void rooftop(Mesh m) {
        // Parapet of the roof the court stands on.
        m.origin().color(0x8D8296);
        m.box(-14.8f, -0.02f, 0, 0.4f, 0.9f, 50);
        m.box(14.8f, -0.02f, 0, 0.4f, 0.9f, 50);
        m.box(0, -0.02f, -24.8f, 30, 0.9f, 0.4f);
        m.color(0x5D566B).box(0, -40, 0, 30, 39.9f, 50);
        // Neighbouring buildings with some lights on.
        int[] body = {0x5B5876, 0x6A6282, 0x7B6C88, 0x514F6E, 0x857390};
        for (int i = 0; i < 95; i++) {
            float x = m.rand(-85, 85), z = m.rand(-150, -8);
            if (Math.abs(x) < 24 && z > -36) continue;
            float w = m.rand(7, 13), d = m.rand(7, 13), h = m.rand(-9, 5) + Math.max(0, (-z - 60) * 0.16f);
            if (Math.abs(x) < 34 && z > -65) h = Math.min(h, 1.5f);
            m.origin().mat(i % 3 == 0 ? Mesh.PLASTER : Mesh.STONE).color(body[i % 5]).box(x, -40, z, w, 40 + h, d);
            m.mat(0).color(Mesh.mix(body[i % 5], 0xFFFFFF, 0.12f)).box(x, h, z, w + 0.4f, 0.35f, d + 0.4f);
            m.color(0x474560).box(x + 1, h, z, 1.6f, 1.1f, 1.6f);
            for (int a = 0; a < 5; a++) for (int b = 0; b < 7; b++) {
                if (m.rnd.nextFloat() > 0.42f) continue;
                float wx = x - w / 2 + (a + 0.7f) * w / 5.4f, wy = h - 1.7f - b * 1.7f;
                m.sway(-1).color(m.rnd.nextFloat() < 0.7f ? 0xFFD997 : 0xF6B98A);
                m.box(wx, wy, z + d / 2 + 0.01f, 0.6f, 0.85f, 0.05f);
                if (x > 0) m.box(x - w / 2 - 0.01f, wy, z - d / 2 + (a + 0.7f) * d / 5.4f, 0.05f, 0.85f, 0.6f);
                else m.box(x + w / 2 + 0.01f, wy, z - d / 2 + (a + 0.7f) * d / 5.4f, 0.05f, 0.85f, 0.6f);
                m.sway(0);
            }
        }
        // Water tower.
        m.at(-9.5f, 0, -21, 0, 1).color(0x6B5A56);
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) m.bar(a * 1.0f, 0, b * 1.0f, a * 0.8f, 2.6f, b * 0.8f, 0.07f, 5);
        m.jitter(0.1f).color(0xA5795F).cone(0, 2.6f, 0, 1.4f, 1.35f, 2.4f, 14);
        m.jitter(0).color(0x5E5560).cone(0, 5.0f, 0, 1.55f, 0.05f, 1.1f, 14);
        // Planters and string lights.
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 7; i++) {
            float z = -21 + i * 5.4f;
            m.origin().color(0xB98463).box(s * 12.6f, 0, z, 1.1f, 0.6f, 2.6f);
            bush2(m, s * 12.6f, z, i);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 7; i++) {
            float z = -23 + i * 5.6f;
            m.origin().color(0x4A4658).cone(s * 11, 0, z, 0.06f, 0.05f, 3.6f, 6);
            for (int k = 0; k < 7 && i < 6; k++) {
                float f = (k + 0.5f) / 7;
                m.sway(-1).color(0xFFE9B5).blob(s * 11, 3.45f - 0.6f * (1 - (2 * f - 1) * (2 * f - 1)), z + f * 5.6f, 0.085f, 0.1f, 0.085f, 4, 6, 0);
            }
            m.sway(0);
        }
        for (int k = 0; k < 15; k++) {
            float f = (k + 0.5f) / 15;
            m.sway(-1).color(0xFFE9B5).blob(-11 + 22 * f, 3.45f - 0.8f * (1 - (2 * f - 1) * (2 * f - 1)), -23, 0.085f, 0.1f, 0.085f, 4, 6, 0);
        }
        m.sway(0);
    }

    private void bush2(Mesh m, float x, float z, int i) {
        m.origin().jitter(0).sway(0.25f).color(i % 2 == 0 ? 0x7DA873 : 0x93B271);
        m.crown(i % 3 == 0 ? Mesh.LONG : Mesh.SMALL, x, 0.95f, z, 0.62f, 0.55f, 1.25f, 40, 0.72f);
        m.sway(0);
    }

    private void dunes(Mesh m) {
        m.origin().jitter(0).mat(Mesh.SAND).color(0xE9C08A);
        m.terrain(-180, 180, -210, -30, 60, 26, new Mesh.Height() {
            public float y(float x, float z) {
                float k = Math.min(1, (-30 - z) / 50f);
                return -0.1f + k * (4 + (-z - 30) * 0.05f) * (float) (0.7 + 0.6 * Math.sin(x * 0.05 + z * 0.02) + 0.35 * Math.sin(x * 0.11 - z * 0.05));
            }
        });
        for (int s = -1; s <= 1; s += 2) {
            final int sg = s;
            m.terrain(s > 0 ? 17 : -100, s > 0 ? 100 : -17, -30, 24, 20, 12, new Mesh.Height() {
                public float y(float x, float z) {
                    float k = Math.min(1, (Math.abs(x) - 17) / 30f);
                    return -0.1f + k * (float) (3.5 + 2 * Math.sin(x * 0.12 + z * 0.09 + sg));
                }
            });
        }
        // Low garden wall with a painted cap.
        m.origin().mat(Mesh.PLASTER).color(0xE2B183);
        m.box(0, 0, -23, 23, 1.0f, 0.5f);
        m.color(0x3E8E86).box(0, 1.0f, -23, 23.2f, 0.1f, 0.6f);
        for (int s = -1; s <= 1; s += 2) {
            m.color(0xE2B183).box(s * 11.4f, 0, -7, 0.5f, 1.0f, 32);
            m.color(0x3E8E86).box(s * 11.4f, 1.0f, -7, 0.6f, 0.1f, 32.2f);
        }
        // Shade tents.
        float[][] tt = {{-6.5f, -28, 1.5f}, {7.5f, -31, 1.8f}};
        int[] tc = {0xF4E3C5, 0xD9785A};
        for (int i = 0; i < 2; i++) {
            m.at(tt[i][0], 0, tt[i][1], 0.2f, tt[i][2]).color(0x8A6547);
            for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) m.cone(a * 1.6f, 0, b * 1.4f, 0.06f, 0.06f, 1.9f, 6);
            for (int k = 0; k < 4; k++) {
                float a0 = k == 0 || k == 3 ? -1.9f : 1.9f, b0 = k < 2 ? 1.7f : -1.7f, a1 = k == 0 || k == 1 ? 1.9f : -1.9f, b1 = k == 0 || k == 3 ? 1.7f : -1.7f;
                m.color(k % 2 == 0 ? tc[i] : 0x3E8E86);
                m.tri(a0, 1.85f, b0, a1, 1.85f, b1, 0, 3.0f, 0);
                m.tri(a1, 1.85f, b1, a0, 1.85f, b0, 0, 3.0f, 0);
            }
        }
        float[][] pl = {{-13, -20, 1.4f}, {-14, -9, 1.2f}, {13.4f, -17, 1.35f}, {14, -5, 1.2f}, {-14, 4, 1.25f}, {1, -27, 1.4f}, {13, -27, 1.5f}, {-11, -31, 1.3f}};
        for (float[] q : pl) palm(m, q[0], q[1], q[2]);
        for (int i = 0; i < 24; i++) {
            float s = m.rnd.nextBoolean() ? 1 : -1, x = s * m.rand(9.4f, 11), z = m.rand(-22, 8);
            if (i % 3 == 0) rock(m, x, z, m.rand(0.4f, 0.9f), 0xC99B72);
            else {
                float k = m.rand(0.8f, 1.5f);
                m.origin().sway(0).color(0x9DBE96).tuft(Mesh.AGAVE, x, -0.02f, z, k, k * 0.8f, 3);
            }
        }
        m.jitter(0);
    }

    private void glasshouse(Mesh m) {
        // Iron ribs of a long arched roof.
        float w = 13.5f, wall = 4.2f, rise = 6.5f;
        for (int i = 0; i < 9; i++) {
            float z = -30 + i * 6;
            m.origin().color(0xE9EFE4);
            for (int s = -1; s <= 1; s += 2) m.box(s * w, 0, z, 0.22f, wall, 0.22f);
            float px = -w, py = wall;
            for (int k = 1; k <= 14; k++) {
                double a = Math.PI * k / 14;
                float x = -w * (float) Math.cos(a), y = wall + rise * (float) Math.sin(a);
                m.bar(px, py, z, x, y, z, 0.09f, 5);
                if (i < 8 && k < 14) m.bar(x, y, z, x, y, z + 6, 0.045f, 4);
                px = x; py = y;
            }
        }
        // Far gable.
        for (int k = 1; k < 14; k++) {
            double a = Math.PI * k / 14;
            float x = -w * (float) Math.cos(a), y = wall + rise * (float) Math.sin(a);
            m.bar(x, 0, -30, x, y, -30, 0.055f, 4);
        }
        m.box(0, 1.9f, -30, 2 * w, 0.12f, 0.12f);
        m.box(0, wall, -30, 2 * w, 0.14f, 0.14f);
        m.mat(Mesh.STONE).color(0xB9805F);
        for (int s = -1; s <= 1; s += 2) m.box(s * (w - 1.1f), 0, -4, 2.0f, 0.55f, 52);
        m.box(0, 0, -28.6f, 24, 0.55f, 2);
        m.jitter(0);
        m.mat(0);
        // Dense planting on the beds.
        for (int i = 0; i < 46; i++) {
            float s = i % 2 == 0 ? 1 : -1, x = s * (w - m.rand(0.6f, 1.7f)), z = -28 + i * 0.8f;
            fern(m, x, 0.5f, z, m.rand(0.8f, 1.7f));
        }
        for (int i = 0; i < 18; i++) fern(m, -11 + i * 1.3f, 0.5f, -28.6f + m.rand(-0.5f, 0.5f), m.rand(1.0f, 2.0f));
        float[][] pl = {{-11.9f, -24, 1.35f}, {11.9f, -20, 1.4f}, {-12, -8, 1.2f}, {12, -3, 1.2f}, {5, -28, 1.35f}, {-4, -28.5f, 1.5f}};
        for (float[] q : pl) palm(m, q[0], q[1], q[2]);
        for (int i = 0; i < 40; i++) {
            m.origin().sway(0.2f).color(i % 3 == 0 ? 0xF0D2D4 : i % 3 == 1 ? 0xECEAC8 : 0xE8D8B0);
            float s = m.rnd.nextBoolean() ? 1 : -1;
            m.tuft(Mesh.FLOWERS, s * m.rand(11.5f, 12.3f), 0.52f, m.rand(-28, 14), 0.7f, 0.55f, 2);
        }
        m.sway(0);
        // Trees outside, seen through the glass.
        for (int i = 0; i < 40; i++) tree(m, m.rand(-60, 60), m.rand(-85, -40), m.rand(2, 3.6f), 0x9CBF8E, 0x8A7A66, Mesh.BROAD, 0.7f);
    }

    private void fern(Mesh m, float x, float y, float z, float s) {
        m.at(x, y, z, m.rand(0, 6), s).jitter(0).sway(0.4f);
        for (int i = 0; i < 11; i++) {
            m.color(i % 2 == 0 ? 0x5F9F5E : 0x7DB46C);
            m.frond(Mesh.FERN, 0, 0, 0, i * 2.39996f, m.rand(0.8f, 1.15f), 0.42f, i < 4 ? 1.25f : 0.85f, 1.7f, 4);
        }
        m.origin().sway(0);
    }

    private void observatory(Mesh m) {
        m.origin();
        // Low snow banks around a cleared court.
        for (int i = 0; i < 90; i++) {
            float s = m.rnd.nextBoolean() ? 1 : -1;
            m.jitter(0).mat(Mesh.SNOW).color(0xDCE7F4);
            if (i % 3 == 0) m.blob(m.rand(-11, 11), 0, -21 + m.rand(-1, 1), 1.6f, m.rand(0.4f, 0.8f), 0.9f, 9, 16, 0.03f);
            else m.blob(s * m.rand(9.8f, 12), 0, m.rand(-22, 12), 0.9f, m.rand(0.35f, 0.75f), 1.7f, 9, 16, 0.03f);
        }
        // The dome.
        m.at(-9.5f, 0, -44, 0, 1).mat(Mesh.STONE).color(0xD5DEEA).cone(0, 0, 0, 6.2f, 6.0f, 3.6f, 40);
        m.mat(Mesh.METAL).color(0xAEBFD6).blob(0, 3.6f, 0, 5.9f, 5.6f, 5.9f, 24, 40, 0);
        m.mat(0);
        m.jitter(0).color(0x2D3C5E).box(1.2f, 4.0f, 5.0f, 1.3f, 4.2f, 1.4f);
        m.color(0x8FA5C4).bar(1.2f, 6.0f, 4.0f, 2.2f, 8.4f, 7.2f, 0.42f, 10);
        m.sway(-1).color(0xFFD98F);
        for (int i = -2; i <= 2; i++) m.box(i * 2.0f, 1.1f, (float) Math.sqrt(6.1f * 6.1f - 4 * i * i) + 0.12f, 0.8f, 1.2f, 0.4f);
        m.sway(0).color(0x5B4B4B).box(0, 0, 6.15f, 1.0f, 0.95f, 0.2f);
        // Snowy pines.
        for (int i = 0; i < 170; i++) {
            float x = m.rand(-70, 70), z = m.rand(-90, 14);
            if (Math.abs(x) < 14 && z > -27) continue;
            if (x > -19 && x < 0 && z > -55 && z < -28) continue;
            float s = m.rand(1.2f, 2.3f);
            pine(m, x, z, s, 0x8FA9B4, Mesh.SNOWY);
        }
        hills(m, 20, 9, 0.045f, 0.2f, 0x7F97BD, -200, -130);
        hills(m, 9, 5, 0.05f, 2, 0xA5B9D8, -135, -95);
        // Lamp posts with warm light.
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) {
            float z = -18 + i * 9;
            m.origin().color(0x36456A).cone(s * 9.3f, 0, z, 0.08f, 0.06f, 2.7f, 7);
            m.sway(-1).color(0xFFE2A6).blob(s * 9.3f, 2.85f, z, 0.22f, 0.25f, 0.22f, 6, 9, 0);
            m.sway(0).color(0x36456A).cone(s * 9.3f, 3.05f, z, 0.3f, 0.03f, 0.2f, 8);
        }
    }

    /** The turning sails of the mill, built around the origin. */
    public static void sails(Mesh m) {
        m.origin().color(0x7A5B45).blob(0, 0, 0, 0.3f, 0.3f, 0.25f, 6, 8, 0);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            m.color(0x7A5B45).bar(0, 0, 0, c * 5, s * 5, 0, 0.08f, 5);
            m.color(0xFBF3E2);
            float ax = c * 1.0f, ay = s * 1.0f, bx = c * 4.9f, by = s * 4.9f, ox = -s * 1.1f, oy = c * 1.1f;
            m.quad(ax, ay, 0.05f, bx, by, 0.05f, bx + ox, by + oy, 0.05f, ax + ox, ay + oy, 0.05f);
            m.quad(ax + ox, ay + oy, 0.04f, bx + ox, by + oy, 0.04f, bx, by, 0.04f, ax, ay, 0.04f);
        }
    }
}
