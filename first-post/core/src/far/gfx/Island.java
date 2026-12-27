package far.gfx;

/** The twelve islands: colours, light, and the scenery built around each pitch. The goal line is z = 0 and the sea lies all around. */
public final class Island {
    public static final int N = 12;
    public static final String[] NAME = {"Marrow Quay", "Thistledown", "Ember Rock", "Saffron", "Fennick Reach", "Glasswater", "Hollowfrost", "Lastlight", "Red Arches", "Petal Bay", "Tall Timber", "Fairweather"};
    public final int id;
    /** Sky top and low, sun disc, sea and its bands, foam, two mown greens, rough ground, cliff, chalk, light and shade tints, haze, outline ink, accent. */
    public int top, low, disc, sea, sea2, foam, grassA, grassB, rough, cliff, chalk, lit, shade, fog, ink, accent;
    public float sunX, sunY, sunZ, discX, discY, discR, haze = 0.0042f, stars;
    /** Strength of sun and sky, exposure, brightness of the haze and sky colours, glow round the sun, cloud amount, wear of the turf, smoothness and dryness of the rough. */
    public float sun = 2.1f, ambient = 1.0f, exposure = 0.80f, fogK = 1, skyK = 1, glow = 1, cloudy = 0.5f, worn = 1, smooth, dry = 0.6f;
    /** How much brighter than by the sun alone the pitch lies there; people too, by night. */
    public float pitch = 1, folk = 1;
    public int cloud = 0xFFFFFF, dirt = 0x9A7B52, paper = 0xF8EFDA;
    /** The three inks of the island's stamp besides the line: tint, spot colour, and the paper it is all printed on. */
    public int tint, spot, sheet;
    public static final int[] TINT = {0x58ABA0, 0x9C88C4, 0xA0607A, 0xDDA62A, 0x7F9A6A, 0x45B8B4, 0x86ABDA, 0x4A4C98, 0xDFA985, 0xE9A9BD, 0x6FB07A, 0xB3C766};
    /** What drifts in the air: 0 nothing, 1 petals, 2 ash, 3 rain, 4 snow, 5 fireflies. */
    public int air;

    private static final int[][] C = {
        // top, low, disc, sea, sea2, foam, grassA, grassB, rough, cliff, chalk, lit, shade, fog, ink, accent
        {0x5FB3BF, 0xF7E3BE, 0xFFF6E0, 0x2E8C97, 0x3E9FA6, 0xE9F5EA, 0x7DB873, 0x72AD6A, 0x8CBF74, 0xB58D66, 0xFFFBEF, 0xFFFBF0, 0x6E8CA3, 0xCFE3D4, 0x1E3444, 0xE4604C},
        {0x8E9BD0, 0xF6D3CE, 0xFFF1DE, 0x5E7FAE, 0x7190BA, 0xF0EAF2, 0x8DAE6C, 0x82A463, 0xA57FAE, 0x77698A, 0xFFF8EE, 0xFFF6EA, 0x7A74A4, 0xE3CBD6, 0x33294D, 0xB2508C},
        {0xC9563F, 0xF9B26B, 0xFFE2A6, 0x7A3E50, 0x924C55, 0xFFC98F, 0x7E9A5B, 0x748F54, 0x4B4149, 0x332C36, 0xFFF1DB, 0xFFEBCB, 0x7C5570, 0xEE9A67, 0x2A1A28, 0xF0672E},
        {0x4FA7C4, 0xFCE9A9, 0xFFF9DC, 0x2F8FB0, 0x44A2BD, 0xF7F6DF, 0x9DB757, 0x92AC4F, 0xE2B740, 0xC78A45, 0xFFFCEC, 0xFFFBE6, 0x9A8290, 0xF0E0AE, 0x3A2C2B, 0xD9782B},
        {0x7E9A9E, 0xD8DFCB, 0xF4F3DE, 0x56807F, 0x668E8A, 0xDDE8DA, 0x6D9A6C, 0x639064, 0x8C9A5E, 0x6F6650, 0xF7F6E8, 0xF6F6E6, 0x5F7A88, 0xC3D0C2, 0x20333A, 0xD98A3D},
        {0x3FA9B8, 0xD9F3E1, 0xFFFFF0, 0x25B0B0, 0x3FC2BC, 0xF2FFF6, 0x66B486, 0x5BA97C, 0x74BD8C, 0xE8D3A6, 0xFFFFF5, 0xFFFFF2, 0x5C93AC, 0xC9EEDF, 0x173A4A, 0xF08A7B},
        {0x6F9CCB, 0xE9EEF6, 0xFFFFFF, 0x4C77A6, 0x5D88B4, 0xFFFFFF, 0x86AEB0, 0x7BA4A8, 0xEEF3F8, 0xA9BDD2, 0x24405F, 0xFFFFFF, 0x8AA3C8, 0xDFE8F2, 0x20304F, 0xD5495A},
        {0x1B2454, 0x6F5A93, 0xFFE9B8, 0x232E63, 0x303C77, 0xF6C77A, 0x4C7F7A, 0x437570, 0x3F5F70, 0x39365E, 0xFFF3D6, 0xF1DDBD, 0x5D66A5, 0x54508A, 0x10132E, 0xF5B04A},
        {0x5FA9BC, 0xFBE3BC, 0xFFF6DC, 0x2F8896, 0x469FA8, 0xF8F0DE, 0xC2A766, 0xB79C5E, 0xD9935C, 0xA9502F, 0xFFFBEF, 0xFFF6E2, 0x8E86A0, 0xF1D8B6, 0x3A1E20, 0x2C9C94},
        {0x9CC9DC, 0xFCE6E8, 0xFFFDF2, 0x5C9FB4, 0x76B4C4, 0xFFF6F6, 0x9FC58A, 0x93B97F, 0xB5CC96, 0xB59A8C, 0xFFFBF4, 0xFFF9F2, 0x9A90B6, 0xF4E0E4, 0x43203A, 0xD94F7E},
        {0x86B8A8, 0xEBEFCF, 0xFFFBE4, 0x3C7C76, 0x518F86, 0xE6F0DC, 0x74AB60, 0x699F57, 0x5F8449, 0x6A5540, 0xFBFAEC, 0xFFFBE8, 0x6A8894, 0xD2DFC2, 0x15302A, 0xE0A030},
        {0x7C9ADA, 0xFFDFB2, 0xFFF3CC, 0x3D70A8, 0x5486B8, 0xFFF3E0, 0x94BE62, 0x88B259, 0xA8C566, 0xB08A5C, 0xFFFDF0, 0xFFF4DE, 0x8288B8, 0xF3E1C2, 0x23244F, 0xE0457B}};

    public Island(int id) {
        this.id = id;
        int[] c = C[id];
        top = c[0]; low = c[1]; disc = c[2]; sea = c[3]; sea2 = c[4]; foam = c[5]; grassA = c[6]; grassB = c[7]; rough = c[8]; cliff = c[9];
        chalk = c[10]; lit = c[11]; shade = c[12]; fog = c[13]; ink = c[14]; accent = c[15];
        float[][] s = {{-0.68f, 0.70f, 0.16f, -0.62f, 0.17f, 0.050f}, {0.70f, 0.62f, 0.16f, 0.55f, 0.13f, 0.062f}, {-0.72f, 0.52f, 0.14f, -0.46f, 0.10f, 0.095f}, {0.62f, 0.78f, 0.16f, 0.60f, 0.21f, 0.045f},
            {-0.55f, 0.82f, 0.18f, -0.55f, 0.17f, 0.036f}, {0.65f, 0.75f, 0.16f, 0.58f, 0.20f, 0.042f}, {-0.72f, 0.58f, 0.16f, -0.55f, 0.12f, 0.040f}, {0.70f, 0.66f, 0.18f, 0.50f, 0.19f, 0.058f},
            {-0.66f, 0.80f, 0.16f, -0.50f, 0.22f, 0.052f}, {0.60f, 0.72f, 0.18f, 0.52f, 0.18f, 0.046f}, {-0.58f, 0.86f, 0.14f, -0.42f, 0.24f, 0.040f}, {0.74f, 0.50f, 0.16f, 0.46f, 0.12f, 0.070f}};
        // The sun is seen on the side its light comes from.
        s[id][3] *= 2.0f;
        float l = (float) Math.sqrt(s[id][0] * s[id][0] + s[id][1] * s[id][1] + s[id][2] * s[id][2]);
        sunX = s[id][0] / l; sunY = s[id][1] / l; sunZ = s[id][2] / l; discX = s[id][3]; discY = s[id][4]; discR = s[id][5];
        stars = id == 7 ? 0.9f : 0;
        air = new int[]{0, 1, 2, 1, 3, 0, 4, 5, 0, 1, 1, 1}[id];
        // sun, ambient, exposure, haze light, sky light, glow, cloud, worn, smooth, dry
        float[][] g = {{2.3f, 0.95f, 0.78f, 0.85f, 0.95f, 1, 0.52f, 1, 0, 0.5f}, {2.0f, 1.05f, 0.80f, 0.85f, 0.95f, 1.2f, 0.60f, 0.8f, 0, 0.7f}, {2.2f, 1.15f, 0.80f, 0.9f, 1.0f, 1.6f, 0.50f, 1, 1, 0}, {2.5f, 0.95f, 0.76f, 0.9f, 0.95f, 1, 0.42f, 1, 0, 1},
            {1.3f, 1.5f, 0.86f, 0.85f, 0.95f, 0.5f, 0.78f, 1, 0, 0.4f}, {2.4f, 1.0f, 0.78f, 0.9f, 1.0f, 1, 0.40f, 0.5f, 0, 0.2f}, {1.9f, 1.05f, 0.78f, 0.95f, 1.0f, 1, 0.50f, 0.15f, 1, 0}, {1.5f, 1.35f, 1.0f, 0.9f, 1.0f, 1.2f, 0.42f, 0.6f, 0, 0},
            {2.5f, 1.0f, 0.78f, 0.9f, 0.95f, 1.1f, 0.34f, 1, 1, 0.3f}, {2.2f, 1.1f, 0.80f, 0.9f, 1.0f, 1, 0.50f, 0.5f, 0, 0.2f}, {1.9f, 1.15f, 0.82f, 0.85f, 0.95f, 0.8f, 0.55f, 0.7f, 0, 0.3f}, {2.3f, 1.05f, 0.80f, 0.9f, 1.0f, 1.5f, 0.46f, 0.7f, 0, 0.4f}};
        float[] q = g[id];
        sun = q[0]; ambient = q[1]; exposure = q[2]; fogK = q[3]; skyK = q[4]; glow = q[5]; cloudy = q[6]; worn = q[7]; smooth = q[8]; dry = q[9];
        cloud = new int[]{0xFFFFFF, 0xFFF1EE, 0xF6B08A, 0xFFFFFF, 0xE6EBE4, 0xFFFFFF, 0xFFFFFF, 0x7F78AE, 0xFFF6E6, 0xFFF6F6, 0xF3F6E8, 0xFFE9D2}[id];
        paper = new int[]{0xF8EFDA, 0xF7EBE4, 0xFBE9CF, 0xFBF1D2, 0xF0EFE0, 0xF6F8EA, 0xF6F7F6, 0xEDE3D6, 0xFBEFD9, 0xFBEFEF, 0xF3F2DE, 0xFBF2DA}[id];
        tint = TINT[id];
        spot = new int[]{0xE4604C, 0xD9527E, 0xF0762E, 0xD8562B, 0xD98A3D, 0xF08A7B, 0xD5495A, 0xF5B04A, 0xC2512F, 0xD94F7E, 0xC8662E, 0xE0457B}[id];
        sheet = id == 7 ? 0xA9A4D2 : paper;
        dirt = id == 2 ? 0x4A3A3C : id == 3 ? 0xC79A5B : id == 6 ? 0x8FA0A8 : id == 7 ? 0x55506A : id == 8 ? 0xC98A5A : 0x9A7B52;
        if (id == 4) haze = 0.0066f;
        if (id == 7) { haze = 0.0032f; pitch = 1.75f; folk = 1.3f; }
    }

    // ---- Building ----------------------------------------------------------------------------------------------

    private Mesh m, leaf, land;
    /** The whole pitch: from one goal line to the other, and the halfway line. */
    public static final float LONG = 96, MID = 48;

    /** The other end, behind whoever attacks: its lines, its rail, and more of what grows and stands on this island. Only drawn when it is looked at. */
    public void build2(Mesh mesh, Mesh leaves) {
        m = mesh; leaf = leaves;
        m.at(0, 0, LONG, (float) Math.PI, 1).sway(0).jitter(0).color(chalk).surface(Mesh.GRASS, 0.42f, 0.42f);
        float y = 0.014f, w = 0.075f;
        m.floor(-30, -w, 30, w, y);
        box(20.16f, 16.5f, w, y);
        box(9.16f, 5.5f, w, y);
        disc(0, 11, 0.16f, y);
        arc(0, 11, 9.15f, 0.925f, w, y);
        corners(w, y);
        m.jitter(0.05f).surface(Mesh.GRAIN, 0.4f, 0.5f).color(wood());
        for (int i = -8; i <= 8; i++) {
            float x = i * 4.1f;
            m.box(x, 0, -4.6f, 0.16f, 0.95f, 0.16f);
            if (i < 8) { m.box(x + 2.05f, 0.72f, -4.6f, 4.1f, 0.14f, 0.07f); m.box(x + 2.05f, 0.36f, -4.6f, 4.1f, 0.12f, 0.07f); }
        }
        flags();
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 6; i++) grown(s * m.rand(37, 47), 58 + i * 8 + m.rand(-3, 3), i);
        for (int i = 0; i < 16; i++) grown(m.rand(-46, 46), LONG + m.rand(16, 40), i);
        int[] wall = {0xF6E7C8, 0xEFA98F, 0x9CC9C2, 0xF3CF7F}, roof = {accent, mix(ink, tint, 0.4f), accent};
        // Not up here: nobody builds a cottage on a volcano.
        if (id == 11) { int[] c = {accent, 0x3F8FC0, 0xF6C64A, 0x55A878}; for (int i = 0; i < 4; i++) tent(-25 + i * 16.5f, LONG + 13 + i % 2 * 4, 4.2f + i % 3 * 0.8f, 3.8f + i % 2, c[i], 0xFFF6E8); }
        else if (id != 2 && id != 8) for (int i = 0; i < 4; i++) house(-24 + i * 16 + m.rand(-2, 2), LONG + 13 + m.rand(0, 4), (float) Math.PI + m.rand(-0.2f, 0.2f), m.rand(1.05f, 1.3f), wall[i], roof[i % 3], roof[(i + 1) % 3]);
        // Land on the horizon this way too.
        m.origin().sway(0).jitter(0).surface(Mesh.STONE, 0.5f, 0.03f);
        for (int i = 0; i < 6; i++) peak(-230 + i * 90 + m.rand(-20, 20), 420 + m.rand(0, 60), m.rand(30, 62), m.rand(9, 26), 0.35f, 24, 6, new int[]{mix(cliff, rough, 0.5f), rough, rough}, new float[]{0, 0.15f, 1});
        leaf.origin().sway(0.35f).color(mix(grassA, rough, 0.55f));
        for (int i = 0; i < 160; i++) {
            float x = i < 90 ? leaf.rand(-33, 33) : (i % 2 == 0 ? 1 : -1) * (32.9f + leaf.rand(-0.3f, 0.5f)), z = i < 90 ? LONG + 4.6f + leaf.rand(-0.35f, 0.5f) : leaf.rand(52, 100);
            tuft(x, z, leaf.rand(0.22f, 0.42f), leaf.rand(0.75f, 1.1f));
        }
        leaf.sway(0);
    }

    /** Whatever grows on this island, one of it. */
    private void grown(float x, float z, int i) {
        float s = m.rand(0.95f, 1.5f);
        switch (id) {
            case 1: if (i % 4 == 0) pine(x, z, s, 0x5B6E63, 0); else bush(x, z, s, i % 2 == 0 ? 0xB970A9 : 0x8D5A98); break;
            case 2: rock(x, z, s * 1.4f, i % 2 == 0 ? 0x5A4652 : 0x3E3440); break;
            case 5: palm(x, z, s); break;
            case 6: pine(x, z, s * 1.15f, 0x55858B, 0xF7FAFF); break;
            case 7: pine(x, z, s * 1.1f, 0x37607A, 0); break;
            case 8: if (i % 2 == 0) cactus(x, z, s); else rock(x, z, s * 1.5f, i % 3 == 0 ? 0xC06A42 : 0xA9502F); break;
            case 9: cherry(x, z, s); break;
            case 10: if (i % 3 == 0) giant(x, z, s * 0.75f); else pine(x, z, s, 0x4F8054, 0); break;
            default: tree(x, z, s, id == 3 ? 0xB6B347 : id == 4 ? 0x5F7F58 : id == 11 ? 0x8DB04E : 0x5E9E63);
        }
    }

    private int wood() { return id == 8 ? 0xB5673F : id == 10 ? 0x8A6444 : id == 6 ? 0xD8E3EE : id == 2 ? 0x5B4A50 : id == 7 ? 0x6A6394 : 0xF3E9D2; }

    /** Solid things, cut-out leaves, and the ground. */
    public void build(Mesh mesh, Mesh leaves, Mesh flat) {
        m = mesh; leaf = leaves; land = flat;
        ground();
        m.jitter(0.05f);
        switch (id) {
            case 0: quay(); break;
            case 1: moor(); break;
            case 2: ember(); break;
            case 3: saffron(); break;
            case 4: marsh(); break;
            case 5: glass(); break;
            case 6: frost(); break;
            case 7: last(); break;
            case 8: arches(); break;
            case 9: petals(); break;
            case 10: timber(); break;
            default: fair();
        }
        m.origin();
        far();
        rail();
        fringe();
    }

    private void ground() {
        // Island top with an uneven rim, then the cliff down to the water.
        m.origin().sway(0).jitter(0);
        int k = 40;
        float[] x = new float[k + 1], z = new float[k + 1];
        for (int i = 0; i <= k; i++) {
            double a = 2 * Math.PI * (i % k) / k;
            float c = (float) Math.cos(a), s = (float) Math.sin(a), w = 1 + 0.06f * (float) Math.sin(a * 5 + id) + 0.04f * (float) Math.sin(a * 9 + id * 2);
            x[i] = Math.signum(c) * (float) Math.pow(Math.abs(c), 0.7) * 58 * w; z[i] = MID + Math.signum(s) * (float) Math.pow(Math.abs(s), 0.7) * 108 * w;
        }
        for (int i = 0; i < k; i++) {
            land.tri(0, 0, MID, x[i + 1], 0, z[i + 1], x[i], 0, z[i]);
            m.color(cliff).surface(Mesh.STONE, 0.8f, 0.12f);
            float o = 1.05f;
            m.quad(x[i], 0, z[i], x[i + 1], 0, z[i + 1], x[i + 1] * o, -5, MID + (z[i + 1] - MID) * o, x[i] * o, -5, MID + (z[i] - MID) * o);
        }
        // Chalk lines.
        m.color(chalk).sway(0).surface(Mesh.GRASS, 0.42f, 0.42f);
        float y = 0.014f, w = 0.075f;
        m.floor(-30, -w, 30, w, y);
        m.floor(-30 - w, 0, -30 + w, LONG, y);
        m.floor(30 - w, 0, 30 + w, LONG, y);
        m.floor(-30, 48 - w, 30, 48 + w, y);
        box(20.16f, 16.5f, w, y);
        box(9.16f, 5.5f, w, y);
        disc(0, 11, 0.16f, y);
        arc(0, 11, 9.15f, 0.925f, w, y);
        corners(w, y);
        arc2(0, 48, 9.15f, w, y);
        m.sway(0);
    }

    private void box(float hw, float d, float w, float y) {
        m.floor(-hw - w, 0, -hw + w, d, y);
        m.floor(hw - w, 0, hw + w, d, y);
        m.floor(-hw - w, d - w, hw + w, d + w, y);
    }

    private void disc(float x, float z, float r, float y) {
        for (int i = 0; i < 20; i++) {
            double a = i * Math.PI / 10, b = (i + 1) * Math.PI / 10;
            m.tri(x, y, z, x + (float) Math.cos(b) * r, y, z + (float) Math.sin(b) * r, x + (float) Math.cos(a) * r, y, z + (float) Math.sin(a) * r);
        }
    }

    private void band(float cx, float cz, float r, double a, double b, float w, float y) {
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a), cb = (float) Math.cos(b), sb = (float) Math.sin(b), i = r - w, o = r + w;
        m.quad(cx + ca * i, y, cz + sa * i, cx + cb * i, y, cz + sb * i, cx + cb * o, y, cz + sb * o, cx + ca * o, y, cz + sa * o);
    }

    private void arc(float x, float z, float r, float half, float w, float y) {
        for (int i = 0; i < 16; i++) band(x, z, r, Math.PI / 2 - half + 2 * half * i / 16, Math.PI / 2 - half + 2 * half * (i + 1) / 16, w, y);
    }

    /** The quarter circles a corner is taken from. */
    private void corners(float w, float y) {
        for (int i = 0; i < 6; i++) { double a = Math.PI * i / 12, b = Math.PI * (i + 1) / 12; band(-30, 0, 1, a, b, w * 0.8f, y); band(30, 0, 1, a + Math.PI / 2, b + Math.PI / 2, w * 0.8f, y); }
    }

    private void arc2(float x, float z, float r, float w, float y) {
        for (int i = 0; i < 48; i++) band(x, z, r, Math.PI * i / 24, Math.PI * (i + 1) / 24, w, y);
        disc(x, z, 0.16f, y);
    }

    /** Low rail around the pitch, in the island's accent and chalk. */
    private void rail() {
        m.jitter(0.05f).surface(Mesh.GRAIN, 0.4f, 0.5f);
        int wood = wood();
        for (int i = -8; i <= 8; i++) {
            float x = i * 4.1f;
            m.color(wood).box(x, 0, -4.6f, 0.16f, 0.95f, 0.16f);
            if (i < 8) { m.box(x + 2.05f, 0.72f, -4.6f, 4.1f, 0.14f, 0.07f); m.box(x + 2.05f, 0.36f, -4.6f, 4.1f, 0.12f, 0.07f); }
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 26; i++) {
            float z = -4.6f + i * 4.208f, x = s * 32.8f;
            m.color(wood).box(x, 0, z, 0.16f, 0.95f, 0.16f);
            if (i < 25) { m.box(x, 0.72f, z + 2.1f, 0.07f, 0.14f, 4.21f); m.box(x, 0.36f, z + 2.1f, 0.07f, 0.12f, 4.21f); }
        }
        flags();
    }

    private void flags() {
        // Corner flags.
        for (int s = -1; s <= 1; s += 2) {
            m.color(0xF6F1E2).cone(s * 30, 0, 0, 0.035f, 0.03f, 1.55f, 5);
            m.color(accent).sway(0.5f);
            m.tri(s * 30, 1.55f, 0, s * 30, 1.05f, 0, s * 30 + 0.62f, 1.30f, 0);
            m.tri(s * 30, 1.05f, 0, s * 30, 1.55f, 0, s * 30 + 0.62f, 1.30f, 0);
            m.sway(0);
        }
    }

    /** Other islands on the horizon, with ridges of their own. */
    private void far() {
        m.origin().sway(0).jitter(0).surface(Mesh.STONE, 0.5f, 0.03f);
        for (int i = 0; i < 7; i++) peak(-250 + i * 80 + m.rand(-20, 20), -330 - m.rand(0, 60), m.rand(30, 62), m.rand(9, 26), 0.35f, 24, 6, new int[]{mix(cliff, rough, 0.5f), rough, rough}, new float[]{0, 0.15f, 1});
    }

    /** A hill or mountain: rings of points roughened into ridges, coloured by height. */
    private void peak(float x, float z, float w, float h, float rough, int cols, int rows, int[] c, float[] at) {
        float p0 = m.rand(0, 9), p1 = m.rand(0, 9);
        for (int band = 0; band + 1 < c.length; band++) {
            m.color(c[band]);
            int r0 = Math.round(at[band] * rows), r1 = Math.round(at[band + 1] * rows);
            if (r1 <= r0) continue;
            float[][][] p = new float[r1 - r0 + 1][cols + 1][];
            for (int i = r0; i <= r1; i++) for (int k = 0; k <= cols; k++) {
                double t = 2 * Math.PI * (k % cols) / cols;
                float u = i / (float) rows, ridge = (float) (Math.sin(t * 3 + p0) * .5 + Math.sin(t * 7 + p1 + u * 2) * .32 + Math.sin(t * 13 + p0 * 2 - u * 3) * .18);
                float r = w * (1 - u) * (1 + rough * ridge * (0.35f + u * 0.65f)), y = h * (float) Math.pow(u, 1.25) * (1 + rough * 0.25f * ridge * (1 - u));
                p[i - r0][k] = new float[]{x + (float) Math.cos(t) * r, -5 + y, z + (float) Math.sin(t) * r * 0.8f};
            }
            for (int q = 0; q < 1; q++) flip(p);
            m.sheet(p, true);
        }
    }

    private static void flip(float[][][] p) { for (float[][] r : p) for (int i = 0, j = r.length - 1; i < j; i++, j--) { float[] t = r[i]; r[i] = r[j]; r[j] = t; } }

    /** Longer grass along the rail and round the posts, and here and there in the rough. */
    private void fringe() {
        leaf.origin().sway(0.35f).color(mix(grassA, rough, 0.55f));
        for (int i = 0; i < 420; i++) {
            float x, z;
            if (i < 130) { x = leaf.rand(-33, 33); z = -4.6f + leaf.rand(-0.5f, 0.35f); } else if (i < 230) { x = (i % 2 == 0 ? 1 : -1) * (32.9f + leaf.rand(-0.3f, 0.5f)); z = leaf.rand(-4, 52); }
            else { x = leaf.rand(-48, 48); z = i % 3 == 0 && Math.abs(x) > 35 ? leaf.rand(-5, 52) : leaf.rand(-26, -5.5f); }
            tuft(x, z, leaf.rand(0.22f, i < 230 ? 0.42f : 0.55f), leaf.rand(0.75f, 1.1f));
        }
        leaf.sway(0);
    }

    private void tuft(float x, float z, float s, float k) {
        double t = leaf.rand(0, 3.14f);
        for (int i = 0; i < 2; i++, t += 1.5) leaf.card(x, s * 0.92f, z, s, 0.1f, 0.95f, 0.25f, (float) Math.cos(t), 0, (float) Math.sin(t), 0, 1, 0, 1, k);
    }

    public static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), l = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | l;
    }

    // ---- Things ------------------------------------------------------------------------------------------------

    private void gable(float w, float d, float y, float h, float over, int roof) {
        float x = w / 2 + over, z = d / 2 + over, t = y + h, e = y - over * h / (w / 2);
        m.color(roof).surface(Mesh.ROWS, 0.75f, 0.32f);
        m.quad(-x, e, z, 0, t, z, 0, t, -z, -x, e, -z);
        m.quad(0, t, z, x, e, z, x, e, -z, 0, t, -z);
        m.surface(Mesh.GRAIN, 0.3f, 0.5f);
        m.quad(0, t - 0.12f, z, -x, e - 0.12f, z, -x, e, z, 0, t, z);
        m.quad(x, e - 0.12f, z, 0, t - 0.12f, z, 0, t, z, x, e, z);
    }

    private void house(float x, float z, float yaw, float s, int wall, int roof, int door) {
        m.at(x, 0, z, yaw, s).sway(0);
        m.color(wall).surface(Mesh.GRAIN, 0.40f, 0.22f).box(0, 0, 0, 5, 3.2f, 4.2f);
        m.tri(-2.5f, 3.2f, 2.1f, 2.5f, 3.2f, 2.1f, 0, 5.4f, 2.1f);
        m.tri(2.5f, 3.2f, -2.1f, -2.5f, 3.2f, -2.1f, 0, 5.4f, -2.1f);
        // Stone footing and corner stones.
        m.color(mix(cliff, wall, 0.35f)).surface(Mesh.ROWS, 0.6f, 0.5f).box(0, 0, 0, 5.16f, 0.45f, 4.36f);
        for (int k = 0; k < 6; k++) for (int q = -1; q <= 1; q += 2) m.box(q * 2.42f, 0.45f + k * 0.46f, 2.02f, k % 2 == 0 ? 0.42f : 0.28f, 0.38f, 0.24f);
        gable(5, 4.2f, 3.2f, 2.2f, 0.38f, roof);
        m.color(mix(roof, 0xFFFFFF, 0.25f)).surface(Mesh.GRAIN, 0.3f, 1).tube(6, 0.09f, 0, 5.42f, 2.45f, 0, 5.42f, -2.45f);
        int white = 0xFBF6E8;
        m.color(white).surface(Mesh.GRAIN, 0.2f, 1).box(0.95f, 0, 2.12f, 1.24f, 2.12f, 0.10f);
        m.color(door).surface(Mesh.ROWS, 0.4f, 0.3f).box(0.95f, 0.08f, 2.18f, 1.0f, 1.9f, 0.08f);
        m.color(0xE8B64A).surface(Mesh.GRAIN, 0, 1).blob(1.30f, 0.98f, 2.26f, 0.05f, 0.05f, 0.05f, 4, 6, 0);
        m.color(mix(cliff, 0xFFFFFF, 0.3f)).surface(Mesh.STONE, 0.5f, 0.3f).box(0.95f, 0, 2.45f, 1.5f, 0.10f, 0.7f);
        window(-1.25f, 1.05f, 2.12f, 1.15f, 1.25f, door, true);
        window(0, 3.55f, 2.12f, 0.62f, 0.72f, door, false);
        m.color(mix(wall, 0x8A5A48, 0.65f)).surface(Mesh.ROWS, 0.75f, 0.9f).box(1.4f, 4.0f, -0.6f, 0.62f, 1.75f, 0.62f);
        m.color(white).box(1.4f, 5.7f, -0.6f, 0.76f, 0.14f, 0.76f);
        m.color(0xB5654A).cone(1.4f, 5.84f, -0.6f, 0.13f, 0.11f, 0.34f, 8);
        if (id < 6 && id != 2 || id == 9 || id == 11) { leaf.at(x, 0, z, yaw, s).sway(0.05f).color(mix(rough, 0x4E8A4A, 0.5f)); leaf.leafage(-1.25f, 0.95f, 2.36f, 0.62f, 0.16f, 0.14f, 9, 0.24f, 0); leaf.color(accent).leafage(-1.25f, 1.05f, 2.42f, 0.55f, 0.10f, 0.12f, 7, 0.17f, 2); leaf.sway(0); }
    }

    private void window(float x, float y, float z, float w, float h, int shut, boolean shutters) {
        boolean lit = id == 7 || id == 6 || id == 2;
        m.color(0xFBF6E8).surface(Mesh.GRAIN, 0.2f, 1).box(x, y, z, w + 0.16f, h + 0.16f, 0.08f);
        m.box(x, y - 0.06f, z + 0.06f, w + 0.34f, 0.09f, 0.2f);
        if (lit) m.sway(-1).color(0xF2B45C); else m.color(0x4F7480);
        m.box(x, y + 0.08f, z + 0.03f, w, h, 0.06f);
        m.sway(0).color(0xFBF6E8).box(x, y + 0.08f, z + 0.06f, 0.05f, h, 0.06f);
        m.box(x, y + 0.08f + h * 0.55f, z + 0.06f, w, 0.05f, 0.06f);
        if (shutters) for (int q = -1; q <= 1; q += 2) m.color(shut).surface(Mesh.ROWS, 0.75f, 0.45f).box(x + q * (w * 0.5f + 0.32f), y + 0.06f, z, 0.42f, h + 0.06f, 0.08f);
    }

    /** Where a corner is watched from outside, nothing tall stands between. */
    private static float low(float x, float z, float s) { return Math.abs(x) > 32 && Math.abs(x) < 49 && z > -8 && z < 20 ? s * 0.45f : s; }

    private void tree(float x, float z, float s, int c) {
        s = low(x, z, s);
        float yaw = m.rand(0, 6);
        m.at(x, 0, z, yaw, s).sway(0).color(0x7A5A48).surface(Mesh.STONE, 0.7f, 0.5f);
        m.tube(8, 0.17f, 0, 0, 0, 0.05f, 1.2f, 0.03f, -0.03f, 2.4f, 0, 0.05f, 3.3f, 0);
        m.cone(0, 0, 0, 0.34f, 0.16f, 0.5f, 8);
        m.tube(6, 0.08f, 0, 1.9f, 0, 0.5f, 2.6f, 0.2f, 0.95f, 3.2f, 0.4f); m.tube(6, 0.08f, 0, 2.1f, 0, -0.5f, 2.7f, -0.1f, -0.9f, 3.2f, -0.2f);
        leaf.at(x, 0, z, yaw, s).sway(0.35f).color(c);
        leaf.leafage(0, 3.75f, 0, 1.55f, 1.35f, 1.5f, 46, 0.62f, 0);
        leaf.color(mix(c, 0xFFF2B0, 0.12f)).leafage(1.0f, 3.1f, 0.45f, 1.0f, 0.8f, 1.0f, 22, 0.52f, 0);
        leaf.color(mix(c, 0x203040, 0.12f)).leafage(-0.95f, 3.2f, -0.2f, 1.0f, 0.85f, 1.0f, 22, 0.52f, 0);
        leaf.sway(0);
    }

    private void pine(float x, float z, float s, int c, int snow) {
        s = low(x, z, s);
        float yaw = m.rand(0, 6);
        m.at(x, 0, z, yaw, s).sway(0).color(0x6B4C44).surface(Mesh.STONE, 0.7f, 0.5f).cone(0, 0, 0, 0.22f, 0.05f, 4.6f, 7);
        leaf.at(x, 0, z, yaw, s).sway(0.12f);
        int tiers = 7;
        for (int i = 0; i < tiers; i++) {
            float u = i / (float) (tiers - 1), y = 0.95f + (1 - (float) Math.pow(1 - u, 1.4f)) * 3.7f, r = 1.55f * (1 - u) + 0.28f;
            int k = 9 - i / 2;
            for (int j = 0; j < k; j++) {
                double t = 2 * Math.PI * (j + (i % 2) * 0.5) / k + leaf.rand(-0.15f, 0.15f);
                float cx = (float) Math.cos(t), sz = (float) Math.sin(t), drop = 0.62f, l = (float) Math.sqrt(1 + drop * drop), w = r * 0.62f;
                // Boughs hang out and down from the trunk; snow lies on their upper sides.
                for (int q = 0; q < (snow != 0 ? 2 : 1); q++) {
                    leaf.color(q == 1 ? snow : c);
                    float up = q * 0.07f, k2 = q == 1 ? 0.72f : 1;
                    leaf.card(cx * w * 0.95f * k2, y + 0.42f - w * drop * 0.95f * k2 + up, sz * w * 0.95f * k2, w * k2, cx * 0.7f, 0.72f, sz * 0.7f, -sz, 0, cx, -cx / l, drop / l, -sz / l, 3, 0.75f + 0.3f * u + leaf.rand(-0.06f, 0.06f));
                }
            }
        }
        leaf.sway(0);
    }

    private void bush(float x, float z, float s, int c) {
        leaf.at(x, 0, z, m.rand(0, 6), s).sway(0.08f);
        boolean bloom = lively(c);
        leaf.color(bloom ? mix(rough, 0x4E7A48, 0.6f) : c).leafage(0, 0.42f, 0, 0.75f, 0.45f, 0.7f, 16, 0.42f, 0);
        if (bloom) leaf.color(c).leafage(0, 0.52f, 0, 0.80f, 0.50f, 0.75f, 15, 0.34f, 2);
        leaf.sway(0);
    }

    /** Strong colours are flowers; greens are leaves. */
    private static boolean lively(int c) { int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255; return g < Math.max(r, b) - 8 || r > 225; }

    private void rock(float x, float z, float s, int c) { m.at(x, 0, z, m.rand(0, 6), s).sway(0).color(c).surface(Mesh.STONE, 0.85f, 0.35f).jitter(0.05f).blob(0, 0.3f, 0, 1.1f, 0.9f, 0.9f, 7, 11, 0.24f); }

    /** Where a boat lies at anchor off this island. */
    public float boatX, boatZ = -90;

    private void boat(float x, float z, float yaw, float s, int hull, int sail) {
        boatX = x; boatZ = z;
        m.at(x, -5, z, yaw, s).sway(0);
        m.color(hull).surface(Mesh.ROWS, 0.45f, 0.25f);
        // Hull: nine ribs from stem to stern, deck line rising to the bow.
        float[] w = {0.03f, 0.50f, 0.82f, 1.02f, 1.12f, 1.14f, 1.10f, 1.0f, 0.82f}, p = {-3.7f, -3.0f, -2.2f, -1.3f, -0.4f, 0.6f, 1.6f, 2.5f, 3.2f}, h = {1.75f, 1.55f, 1.36f, 1.22f, 1.14f, 1.10f, 1.12f, 1.18f, 1.26f};
        for (int side = -1; side <= 1; side += 2) {
            for (int part = 0; part < 3; part++) {
                // Water line, planks, and a pale rail.
                float v0 = part == 0 ? -0.2f : part == 1 ? 0.22f : 0.86f, v1 = part == 0 ? 0.22f : part == 1 ? 0.86f : 1.0f;
                m.color(part == 0 ? 0x7C3A33 : part == 1 ? hull : 0xFBF3DF).surface(Mesh.ROWS, part == 1 ? 0.45f : 0.15f, 0.22f);
                float[][][] g = new float[2][w.length][];
                for (int r = 0; r < 2; r++) for (int i = 0; i < w.length; i++) { int j = side > 0 ? i : w.length - 1 - i; float v = r == 0 ? v0 : v1, k = (part == 2 ? 1.03f : 1) * (0.62f + 0.38f * (float) Math.sqrt(Math.max(0, v))); g[r][i] = new float[]{side * w[j] * k, h[j] * v, p[j]}; }
                m.sheet(g, false);
            }
        }
        m.color(hull).quad(-.51f, -.2f, 3.2f, .51f, -.2f, 3.2f, .82f, 1.26f, 3.2f, -.82f, 1.26f, 3.2f);
        m.color(0xD9B98C).surface(Mesh.ROWS, 0.4f, 0.16f);
        for (int i = 0; i < w.length - 1; i++) m.quad(-w[i + 1], h[i + 1] - .16f, p[i + 1], w[i + 1], h[i + 1] - .16f, p[i + 1], w[i], h[i] - .16f, p[i], -w[i], h[i] - .16f, p[i]);
        if (sail == 0) {
            // The mailboat: a long cabin with round windows, the wheelhouse on top, funnel, mast and post flag.
            m.color(0xFBF3DF).surface(Mesh.GRAIN, 0.25f, 0.5f).box(0, 0.9f, 0.9f, 1.36f, 0.95f, 2.7f);
            m.color(0x9C5A3C).surface(Mesh.ROWS, 0.4f, 0.2f).box(0, 1.85f, 0.9f, 1.56f, 0.09f, 2.9f);
            m.color(0xFBF3DF).surface(Mesh.GRAIN, 0.25f, 0.5f).box(0, 1.94f, 0.1f, 1.08f, 0.95f, 1.05f);
            m.color(0x2E4A5C).surface(Mesh.GRAIN, 0.1f, 1).box(0, 2.28f, 0.1f, 1.12f, 0.40f, 0.80f).box(0, 2.28f, 0.1f, 0.82f, 0.40f, 1.09f);
            m.color(0x9C5A3C).box(0, 2.89f, 0.1f, 1.30f, 0.10f, 1.28f);
            for (int k = -1; k <= 1; k += 2) for (int i = 0; i < 3; i++) { m.color(0xE8B64A).blob(k * 0.68f, 1.42f, 0.2f + i * 0.72f, 0.04f, 0.20f, 0.20f, 6, 10, 0); m.color(0x2E4A5C).blob(k * 0.70f, 1.42f, 0.2f + i * 0.72f, 0.04f, 0.14f, 0.14f, 6, 10, 0); }
            m.color(0xE4604C).surface(Mesh.ROWS, 0.2f, 0.3f).cone(0, 1.9f, 1.55f, 0.27f, 0.25f, 1.45f, 14);
            m.color(0xFBF3DF).cone(0, 2.55f, 1.55f, 0.285f, 0.28f, 0.30f, 14);
            m.color(0x2A2F3E).cone(0, 3.3f, 1.55f, 0.29f, 0.28f, 0.14f, 14);
            m.color(0x7A5A48).surface(Mesh.GRAIN, 0.3f, 1).cone(0, 1.2f, -1.55f, 0.06f, 0.035f, 3.3f, 7).bar(0, 4.4f, -1.55f, 0, 1.75f, -3.6f, 0.012f, 4);
            m.bar(0, 4.4f, -1.55f, 0, 2.99f, -0.4f, 0.012f, 4);
            m.sway(0.10f);
            for (int i = 0; i < 6; i++) { m.color(i % 2 == 0 ? 0xD8463A : 0x2B4C86); float x0 = 0.04f + i * 0.17f; m.quad(x0, 4.0f, -1.55f, x0 + .17f, 4.0f, -1.55f + .03f * i, x0 + .17f, 4.45f, -1.55f + .03f * i, x0, 4.45f, -1.55f); m.quad(x0 + .17f, 4.0f, -1.56f + .03f * i, x0, 4.0f, -1.56f, x0, 4.45f, -1.56f, x0 + .17f, 4.45f, -1.56f + .03f * i); }
            m.sway(0);
            // Sacks of post on the foredeck.
            m.color(0xD8C08E).surface(Mesh.GRAIN, 0.5f, 0.3f).blob(0.30f, 1.25f, -1.05f, 0.26f, 0.32f, 0.24f, 6, 10, 0.10f).blob(-0.24f, 1.20f, -0.95f, 0.28f, 0.27f, 0.24f, 6, 10, 0.10f);
        } else {
            m.color(0xFBF3DF).surface(Mesh.GRAIN, 0.25f, 0.5f).box(0, 0.9f, 0.9f, 1.1f, 0.62f, 1.7f);
            m.color(0x9C5A3C).box(0, 1.52f, 0.9f, 1.24f, 0.08f, 1.85f);
            m.color(0x7A5A48).surface(Mesh.GRAIN, 0.3f, 1).cone(0, 1, -0.45f, 0.075f, 0.04f, 6.6f, 8).bar(0, 1.95f, -0.45f, 0.5f, 1.95f, 2.9f, 0.05f, 6).bar(0, 7.4f, -0.45f, 0, 1.75f, -3.6f, 0.012f, 4);
            // Sails that belly in the wind, seen from both sides.
            m.color(sail).surface(Mesh.ROWS, 0.35f, 0.7f).sway(0.10f);
            for (int which = 0; which < 2; which++) for (int face = 0; face < 2; face++) {
                float[][][] g = new float[7][6][];
                for (int r = 0; r < 7; r++) for (int i = 0; i < 6; i++) {
                    float v = r / 6f, u = (face == 0 ? i : 5 - i) / 5f, full = (float) Math.sin(Math.PI * u) * (1 - v) * 0.55f;
                    g[r][i] = which == 0 ? new float[]{(face == 0 ? 0.075f : 0.025f) + u * (1 - v) * 0.5f + full, 2.05f + v * 5.1f, -0.38f + u * (1 - v) * 3.2f} : new float[]{(face == 0 ? -0.025f : 0.025f) + full * 0.8f, 1.95f + v * 4.6f - 0.1f * u, -0.55f - (1 - v) * u * 2.9f - v * 0.02f};
                }
                m.sheet(g, false);
            }
            m.sway(0);
        }
    }

    private void tower(float x, float z, float s, int a, int b, int lamp) {
        m.at(x, 0, z, 0, s);
        m.color(cliff).surface(Mesh.STONE, 0.8f, 0.3f).cone(0, 0, 0, 3.6f, 3.0f, 1.2f, 14);
        for (int i = 0; i < 6; i++) m.color(i % 2 == 0 ? a : b).surface(Mesh.GRAIN, 0.35f, 0.25f).cone(0, 1.2f + i * 2.3f, 0, 2.3f - i * 0.17f, 2.3f - (i + 1) * 0.17f, 2.3f, 26);
        m.color(ink).cone(0, 15, 0, 1.75f, 1.75f, 0.3f, 14);
        m.sway(-1).color(lamp).cone(0, 15.3f, 0, 0.9f, 0.9f, 1.7f, 10);
        m.sway(0).color(b).cone(0, 17, 0, 1.35f, 0, 1.5f, 12);
        for (int i = 0; i < 8; i++) { double t = i * Math.PI / 4; m.color(ink).cone((float) Math.cos(t) * 1.6f, 15.3f, (float) Math.sin(t) * 1.6f, 0.05f, 0.05f, 0.9f, 4); }
        m.color(0x2A3050).box(0, 1.2f, 2.25f, 0.9f, 1.8f, 0.2f);
    }

    /** String of lamps between two poles. */
    private void lamps(float x0, float x1, float z, float h, int c) {
        m.origin().color(mix(ink, 0x8A6A50, 0.4f)).cone(x0, 0, z, 0.09f, 0.07f, h, 5);
        m.cone(x1, 0, z, 0.09f, 0.07f, h, 5);
        int k = 10;
        for (int i = 0; i < k; i++) {
            float a = i / (float) k, b = (i + 1) / (float) k, ya = h - 1.2f * 4 * a * (1 - a) - 0.1f, yb = h - 1.2f * 4 * b * (1 - b) - 0.1f;
            m.sway(0).color(ink).bar(x0 + (x1 - x0) * a, ya, z, x0 + (x1 - x0) * b, yb, z, 0.025f, 3);
            if (i > 0) m.sway(-1).color(c).blob(x0 + (x1 - x0) * a, ya - 0.22f, z, 0.17f, 0.21f, 0.17f, 4, 6, 0);
        }
        m.sway(0);
    }

    // ---- The islands -------------------------------------------------------------------------------------------

    private void quay() {
        int[] wall = {0xF6E7C8, 0xEFA98F, 0x9CC9C2, 0xF3CF7F, 0xE8DCCB, 0xC98B77}, roof = {0xC2543F, 0x35606E, 0xB9563F, 0x35606E, 0xC2543F, 0x2C5260};
        for (int i = 0; i < 8; i++) house(-30 + i * 8.4f + m.rand(-0.6f, 0.6f), -17 - m.rand(0, 4), m.rand(-0.15f, 0.15f), m.rand(1.0f, 1.35f), wall[i % 6], roof[i % 6], roof[(i + 1) % 6]);
        for (int i = 0; i < 5; i++) house(-22 + i * 11.4f, -30 - m.rand(0, 5), m.rand(-0.2f, 0.2f), m.rand(1.3f, 1.6f), wall[(i + 3) % 6], roof[(i + 2) % 6], roof[i % 6]);
        m.at(15.5f, 0, -30, 0, 1).color(0xEFE0BF).box(0, 0, 0, 4, 11, 4);
        // The harbour clock.
        m.color(ink).box(0, 7.75f, 2.05f, 2.7f, 2.7f, 0.1f);
        m.color(0xFBF6E8).box(0, 7.95f, 2.12f, 2.3f, 2.3f, 0.1f);
        m.color(ink).box(0, 9.05f, 2.2f, 0.18f, 0.95f, 0.05f); m.box(0.3f, 9.02f, 2.2f, 0.75f, 0.18f, 0.05f);
        m.color(0x35606E).cone(0, 11, 0, 3.2f, 0, 4.2f, 4);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) tree(s * (37 + m.rand(0, 6)), 2 + i * 12 + m.rand(-3, 3), m.rand(1, 1.4f), 0x5E9E63);
        boat(-32, -72, 0.9f, 2.2f, 0xE4604C, 0xFBF3DF); boat(24, -80, -0.7f, 2.4f, 0x2A4658, 0xF6C98A); boat(4, -98, 1.4f, 2.2f, 0xF3E9D2, 0);
        for (int i = 0; i < 5; i++) { m.at(-26 + i * 12.5f, 0, -8.5f, m.rand(0, 1), 1).color(i % 2 == 0 ? 0xC78A55 : 0x9FB9A6).box(0, 0, 0, 1.4f, 1.1f, 1.1f); if (i % 2 == 0) m.box(0.2f, 1.1f, 0, 1.0f, 0.8f, 0.9f); }
        lamps(-16, -4, -11, 5, 0xFFF1C4); lamps(4, 16, -11, 5, 0xFFF1C4);
    }

    private void moor() {
        for (int i = 0; i < 60; i++) { float x = m.rand(-52, 52), z = m.rand(-50, -7); bush(x, z, m.rand(0.7f, 1.8f), i % 3 == 0 ? 0xC77FB4 : i % 3 == 1 ? 0x9A5E9E : 0x7E9A62); }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 14; i++) bush(s * m.rand(35, 50), m.rand(-4, 52), m.rand(0.8f, 1.7f), i % 2 == 0 ? 0xB970A9 : 0x8D5A98);
        // Standing stones in a broken ring.
        for (int i = 0; i < 9; i++) {
            double a = Math.PI * (0.05 + i * 0.113);
            float x = (float) Math.cos(a) * 17, z = -25 - (float) Math.sin(a) * 9, h = m.rand(4, 7.5f);
            m.at(x, 0, z, m.rand(-0.4f, 0.4f), 1).jitter(0.10f).color(0x8C86A0).surface(Mesh.STONE, 0.85f, 0.25f).box(0, 0, 0, 2.2f, h, 1.2f);
            if (i == 3 || i == 4) m.box(-2.4f, h - 0.4f, 0, 5.2f, 1.2f, 1.4f);
        }
        m.jitter(0.05f);
        house(-25, -17, 0.35f, 1.2f, 0xE9DDD6, 0x6D5A86, 0xB2508C);
        for (int i = 0; i < 6; i++) { // sheep
            m.at(m.rand(-30, 30), 0, m.rand(-16, -8), m.rand(0, 6), 1).color(0xFBF4EA).surface(Mesh.GRAIN, 0.6f, 1.2f).blob(0, 0.75f, 0, 0.6f, 0.5f, 0.85f, 9, 14, 0.13f);
            m.color(0x3A3148).blob(0, 0.95f, -0.9f, 0.22f, 0.26f, 0.32f, 5, 6, 0);
            for (int k = 0; k < 4; k++) m.cone(k % 2 == 0 ? -0.3f : 0.3f, 0, k < 2 ? -0.45f : 0.45f, 0.06f, 0.06f, 0.45f, 4);
        }
        pine(28, -20, 1.6f, 0x5B6E63, 0); pine(33, -15, 1.3f, 0x647A69, 0); pine(-36, -10, 1.7f, 0x5B6E63, 0);
        boat(20, -85, 0.8f, 2.2f, 0x6D5A86, 0xFBF0E6);
    }

    private void ember() {
        // The mountain, with a glowing mouth and two streams.
        m.origin().jitter(0).surface(Mesh.STONE, 0.85f, 0.05f);
        cone(6, -190);
        m.jitter(0.05f);
        for (int i = 0; i < 26; i++) rock(m.rand(-50, 50), m.rand(-30, -8), m.rand(0.8f, 2.6f), i % 3 == 0 ? 0x5A4652 : 0x3E3440);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 9; i++) rock(s * m.rand(35, 48), m.rand(-4, 52), m.rand(0.8f, 2.4f), 0x453843);
        for (int i = 0; i < 4; i++) { float x = -22 + i * 15; m.at(x, 0, -14 - i % 2 * 3, 0, 1.15f).color(0x6A4B4E).cone(0, 0, 0, 2.6f, 2.4f, 2.2f, 10); m.color(0xE79A55).cone(0, 2.2f, 0, 3.4f, 0, 2.8f, 10); m.color(0x2A1A28).box(0, 0, 2.5f, 1.1f, 1.7f, 0.2f); }
        lamps(-14, 0, -9, 4.4f, 0xFFC25E); lamps(0, 14, -9, 4.4f, 0xFFC25E);
        boat(-38, -78, 0.8f, 2.0f, 0x2A1A28, 0xFFCF8E);
    }

    /** The volcano, open at the top, with lava finding its way down. */
    private void cone(float x, float z) {
        int cols = 48, rows = 20;
        float[][][] p = new float[rows + 4][cols + 1][];
        for (int i = 0; i < rows + 4; i++) for (int k = 0; k <= cols; k++) {
            double t = -2 * Math.PI * (k % cols) / cols;
            float u = Math.min(1, i / (float) rows), ridge = (float) (Math.sin(t * 5 + 1) * .45 + Math.sin(t * 11 + 2 + u) * .3 + Math.sin(t * 19 + u * 4) * .25);
            float r = 74 * (float) Math.pow(1 - u, 1.55) + 14 + ridge * (6 * (1 - u) + 1.2f), y = 50 * u + (u > .9f ? ridge * 1.6f : 0);
            if (i > rows) { r *= 1 - (i - rows) * 0.16f; y -= (i - rows) * 2.6f; }
            p[i][k] = new float[]{x + (float) Math.cos(t) * r, -5 + y, z + (float) Math.sin(t) * r * 0.85f};
        }
        m.color(0x4A3842).sheet(p, true);
        m.sway(-1).surface(Mesh.STONE, 0.9f, 0.12f).color(0xFF9A3C);
        float[][] run = {{2, 1, 3.4f}, {1, .86f, 2.8f}, {5, .72f, 3.2f}, {3, .58f, 4.2f}, {10, .42f, 3.4f}, {8, .26f, 5.2f}, {15, .10f, 4.0f}};
        for (int q = 0; q < 2; q++) {
            int fine = 36;
            float[][][] l = new float[fine + 1][3][];
            for (int i = 0; i <= fine; i++) {
                float f = i / (float) fine * (run.length - 1);
                int e = Math.min(run.length - 2, (int) f);
                f -= e; f = f * f * (3 - 2 * f);
                float r0 = run[e][0] + (run[e + 1][0] - run[e][0]) * f, r2 = run[e][2] + (run[e + 1][2] - run[e][2]) * f + (float) Math.sin(i * 1.9) * .5f;
                float u = (run[e][1] + (run[e + 1][1] - run[e][1]) * (i / (float) fine * (run.length - 1) - e)) * (q == 0 ? 1 : .985f), dx = q == 0 ? r0 : -r0 * 1.4f - 6, w = r2 * (q == 0 ? 1 : .55f), r = 74 * (float) Math.pow(1 - u, 1.55) + 14;
                for (int k = 0; k < 3; k++) { float ox = dx + (k - 1) * w; l[i][k] = new float[]{x + ox, -5 + 50 * u + 1.2f, z + (float) Math.sqrt(Math.max(1, r * r - ox * ox)) * 0.85f + (k == 1 ? 7.5f : 5.4f)}; }
            }
            m.color(q == 0 ? 0xF2602A : 0xE8502A).sheet(l, false);
        }
        m.color(0xFFC25E).cone(x, 38, z, 11, 11, 0.5f, 24);
        m.sway(0);
    }

    private void saffron() {
        // Stepped fields of flowers rising behind the goal.
        int[] f = {0xF2C53D, 0xE9A92F, 0xF6D463, 0xDD8C2C, 0xF2C53D};
        for (int t = 0; t < 5; t++) {
            float z = -14 - t * 9, y = t * 1.9f;
            m.origin().jitter(0.04f).surface(Mesh.STONE, 0.6f, 0.2f).color(0xB07A45).box(0, 0, z - 4.5f, 92 - t * 9, y + 0.05f, 9);
            for (int r = 0; r < 4; r++) for (int i = 0; i < 26 - t * 2; i++) {
                m.at((i - (25 - t * 2) / 2f) * 3.2f + m.rand(-0.3f, 0.3f), y, z - 1.2f - r * 2.1f, 0, 1).color(f[t]).jitter(0.12f).sway(0.15f);
                leaf.at((i - (25 - t * 2) / 2f) * 3.2f, y, z - 1.2f - r * 2.1f, 0, 1).sway(0.10f).color(f[t]);
                for (int q = 0; q < 4; q++) leaf.card(-1.3f + q * 0.85f, 0.55f, leaf.rand(-0.2f, 0.2f), 0.68f, leaf.rand(-0.3f, 0.3f), 0.8f, 0.5f, 1, 0, 0, 0, 0.92f, -0.38f, 2, leaf.rand(0.85f, 1.1f));
            }
            m.sway(0);
        }
        // Windmill.
        m.at(-13, 5.7f, -46, 0, 1.25f).color(0xFBF1D8).cone(0, 0, 0, 3.0f, 2.1f, 9, 12);
        m.color(0xD9782B).cone(0, 9, 0, 2.5f, 0, 2.6f, 12);
        for (int i = 0; i < 4; i++) {
            double a = 0.5 + i * Math.PI / 2;
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            m.color(0x7A4A34).bar(0, 8.6f, 2.7f, c * 7, 8.6f + s * 7, 2.7f, 0.13f, 4);
            m.color(0xFFF8E6).quad(c * 1.6f, 8.6f + s * 1.6f, 2.75f, c * 7, 8.6f + s * 7, 2.75f, c * 7 - s * 1.5f, 8.6f + s * 7 + c * 1.5f, 2.75f, c * 1.6f - s * 1.5f, 8.6f + s * 1.6f + c * 1.5f, 2.75f);
        }
        house(17, -11.5f, -0.25f, 1.15f, 0xFFF3DA, 0xC65D35, 0x4FA7C4); house(-25, -11, 0.2f, 1.2f, 0xF7DDB0, 0xC65D35, 0x3A7F98);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 5; i++) tree(s * (37 + m.rand(0, 7)), i * 11 + m.rand(-3, 3), m.rand(0.9f, 1.3f), i % 2 == 0 ? 0x8EA63F : 0xB6B347);
        for (int i = 0; i < 6; i++) m.at(-9 + i * 4.2f, 0, -8, 0, 1).color(0xE8C06A).cone(0, 0, 0, 0.75f, 0.9f, 1.2f, 9);
        boat(45, -90, -0.6f, 2.3f, 0xC65D35, 0xFFF8E6);
    }

    private void marsh() {
        // Pools, reeds and huts on legs.
        for (int i = 0; i < 9; i++) { m.origin().sway(0).surface(Mesh.GRAIN, 0.3f, 0.1f).color(mix(sea2, foam, 0.25f)); disc(m.rand(-42, 42), m.rand(-42, -10), m.rand(2, 5.5f), 0.02f); m.sway(0); }
        for (int i = 0; i < 150; i++) {
            boolean side = i % 3 == 0;
            float x = side ? (m.rnd.nextBoolean() ? 1 : -1) * m.rand(34.5f, 50) : m.rand(-50, 50), z = side ? m.rand(-5, 52) : m.rand(-46, -6.5f);
            m.at(x, 0, z, 0, m.rand(0.8f, 1.5f)).sway(0.9f).surface(Mesh.GRAIN, 0.2f, 1);
            leaf.at(x, 0, z, m.rand(0, 6), m.rand(0.9f, 1.5f)).sway(0.7f).color(i % 2 == 0 ? 0xA7AE62 : 0x7F9558);
            for (int k = 0; k < 2; k++) leaf.card(0, 0.95f, 0, 1.0f, 0.1f, 0.8f, 0.5f, k, 0, 1 - k, 0, 1, 0, 1, m.rand(0.8f, 1.1f));
            if (i % 2 == 0) { m.color(0x7B4F35); m.blob(0.1f, 2.1f, 0, 0.09f, 0.34f, 0.09f, 4, 5, 0); }
            m.sway(0);
        }
        for (int i = 0; i < 5; i++) {
            float x = -28 + i * 13.5f, z = -19 - (i % 2) * 8, s = 1.15f;
            m.at(x, 0, z, 0, s).color(0x5E4C3C);
            for (int k = 0; k < 4; k++) m.cone(k % 2 == 0 ? -2.2f : 2.2f, 0, k < 2 ? -1.8f : 1.8f, 0.16f, 0.16f, 2.8f, 5);
            m.color(0x8A7050).box(0, 2.6f, 0.4f, 6.2f, 0.25f, 5.6f);
            m.surface(Mesh.ROWS, 0.6f, 0.35f).color(i % 2 == 0 ? 0xC9B68B : 0xA8B79A).box(0, 2.85f, 0, 4.6f, 2.5f, 3.8f);
            m.tri(-2.3f, 5.35f, 1.9f, 2.3f, 5.35f, 1.9f, 0, 7.35f, 1.9f);
            m.tri(2.3f, 5.35f, -1.9f, -2.3f, 5.35f, -1.9f, 0, 7.35f, -1.9f);
            m.at(x, 2.15f * s, z, 0, s); gable(4.6f, 3.8f, 3.2f, 2.0f, 0.6f, 0x6F6246);
            m.at(x, 0, z, 0, s).sway(-1).color(0xFFD389).box(-1, 3.6f, 1.95f, 1.0f, 1.0f, 0.06f);
            m.sway(0).color(0xD98A3D).box(1.1f, 2.85f, 1.95f, 0.95f, 1.8f, 0.06f);
            m.color(0x5E4C3C); for (int k = 0; k < 5; k++) m.box(1.1f, 0.3f + k * 0.5f, 3.4f - k * 0.05f, 1.0f, 0.08f, 0.1f);
        }
        m.origin().color(0x8A7050).box(0, 0.35f, -10, 74, 0.14f, 1.5f);
        for (int i = 0; i < 19; i++) m.color(0x5E4C3C).cone(-36 + i * 4, 0, -10.6f, 0.1f, 0.1f, 0.9f, 4);
        for (int i = 0; i < 5; i++) tree(-40 + i * 20, -36 - m.rand(0, 8), m.rand(1.3f, 1.9f), 0x5F7F58);
        boat(-14, -84, 1.2f, 2.0f, 0x5E4C3C, 0xE9E4CF);
    }

    private void glass() {
        for (int i = 0; i < 3; i++) {
            // Greenhouses: pale panes on a white frame.
            float x = -22 + i * 22, w = i == 1 ? 7.5f : 5.5f, h = i == 1 ? 6 : 4, z = i == 1 ? -26 : -19;
            for (int k = 0; k < 10; k++) {
                double a = Math.PI * k / 10, b = Math.PI * (k + 1) / 10;
                float xa = (float) Math.cos(a) * w, ya = 2 + (float) Math.sin(a) * h, xb = (float) Math.cos(b) * w, yb = 2 + (float) Math.sin(b) * h;
                m.origin();
                for (int q = 0; q < 4; q++) {
                    float z0 = z - 5 + q * 2.5f;
                    m.surface(Mesh.GRAIN, 0.15f, 0.2f).color((k + q) % 2 == 0 ? 0xA9E2DA : 0x8AD3CF).quad(x + xa, ya, z0 + 2.5f, x + xb, yb, z0 + 2.5f, x + xb, yb, z0, x + xa, ya, z0);
                }
                m.color(0xC8F0E6).tri(x, 2, z + 5, x + xa, ya, z + 5, x + xb, yb, z + 5);
                m.color(0xFFFFFF).bar(x + xa, ya, z + 5.05f, x + xb, yb, z + 5.05f, 0.14f, 4);
                if (k % 2 == 1) m.bar(x, 2, z + 5.05f, x + xa, ya, z + 5.05f, 0.09f, 4);
            }
            m.color(0xFFFFFF).box(x, 0, z, w * 2, 2, 10);
            m.color(0xF08A7B).box(x, 0, z + 5.05f, 1.6f, 2.6f, 0.1f);
        }
        for (int i = 0; i < 9; i++) palm(-38 + i * 9.5f + m.rand(-2, 2), -11 - m.rand(0, 3), m.rand(0.9f, 1.35f));
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) palm(s * (37 + m.rand(0, 5)), i * 13 + m.rand(-3, 3), m.rand(1, 1.4f));
        for (int i = 0; i < 26; i++) bush(m.rand(-46, 46), m.rand(-13, -7), m.rand(0.5f, 1.0f), new int[]{0xF08A7B, 0x4C9F73, 0xF9D06B, 0x58AE80}[i % 4]);
        m.origin().surface(Mesh.GRAIN, 0.4f, 0.2f).color(0xE9D7AE).floor(-54, -44, 54, -34, 0.03f);
        boat(-30, -76, 0.9f, 2.1f, 0xFFFFFF, 0xF08A7B); boat(30, -92, -0.8f, 2.4f, 0x25808C, 0xFFFFF5);
    }

    private void palm(float x, float z, float s) {
        s = low(x, z, s);
        float yaw = m.rand(0, 6);
        m.at(x, 0, z, yaw, s).sway(0).surface(Mesh.ROWS, 0.5f, 0.6f).color(0xA07A56);
        float px = 0, py = 0;
        for (int i = 0; i < 5; i++) { float nx = 0.12f * (i + 1) * (i + 1) * 0.35f, ny = (i + 1) * 1.15f; m.bar(px, py, 0, nx, ny, 0, 0.2f - i * 0.02f, 6); px = nx; py = ny; }
        leaf.at(x, 0, z, 0, s).sway(0.6f);
        for (int i = 0; i < 11; i++) {
            double a = i * Math.PI * 2 / 11 + 0.2;
            float c = (float) Math.cos(a), n = (float) Math.sin(a), up = i % 2 == 0 ? 0.55f : 0.15f;
            leaf.color(i % 2 == 0 ? 0x3E9A6C : 0x5DBB82);
            float yc = (float) Math.cos(yaw), ys = (float) Math.sin(yaw), ox = px * yc, oz = -px * ys;
            for (int k = 0; k < 2; k++) {
                float d = k == 0 ? 0.85f : 2.05f, dy = k == 0 ? up : -0.55f + up * .6f, l = (float) Math.sqrt(1 + dy * dy);
                leaf.card(ox + c * d, py + (k == 0 ? up * .8f : up * 1.3f - 0.28f), oz + n * d, 0.82f, c * .4f, 0.85f, n * .4f, -n, 0, c, -c / l, -dy / l, -n / l, 3, 0.9f + 0.1f * k);
            }
        }
        leaf.sway(0);
    }

    private void frost() {
        for (int i = 0; i < 4; i++) {
            float x = -66 + i * 42, h = 26 + (i * 13) % 17, z = -96 - (i % 2) * 22;
            m.origin().jitter(0).surface(Mesh.STONE, 0.6f, 0.05f);
            peak(x, z, 44, h + 14, 0.5f, 40, 16, new int[]{0x8396B8, 0xF7FAFF, 0xF7FAFF}, new float[]{0, 0.34f, 1});
        }
        m.jitter(0.05f);
        for (int i = 0; i < 26; i++) pine(m.rand(-50, 50), m.rand(-46, -20), m.rand(1.1f, 2.1f), i % 2 == 0 ? 0x4F7D86 : 0x5C8C90, 0xF7FAFF);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 8; i++) pine(s * m.rand(37, 49), m.rand(-3, 52), m.rand(1.1f, 1.8f), 0x55858B, 0xF7FAFF);
        int[] wall = {0xC46A5A, 0x55789F, 0xD9B36A, 0xB5574F};
        for (int i = 0; i < 4; i++) house(-24 + i * 15.5f, -14.5f - (i % 2) * 2.5f, m.rand(-0.15f, 0.15f), 1.15f, wall[i], 0xF7FAFF, 0x2B3D5E);
        for (int i = 0; i < 12; i++) m.at(m.rand(-34, 34), 0, m.rand(-9, -7), 0, m.rand(0.7f, 1.4f)).color(0xFAFCFF).blob(0, 0, 0, 1.5f, 0.6f, 0.8f, 4, 8, 0.1f);
        // Somebody built a goalkeeper out of snow.
        m.at(9.5f, 0, -7.2f, -0.2f, 1).color(0xFFFFFF).blob(0, 0.7f, 0, 0.8f, 0.75f, 0.8f, 6, 9, 0.04f); m.blob(0, 1.7f, 0, 0.55f, 0.5f, 0.55f, 6, 9, 0.04f); m.blob(0, 2.4f, 0, 0.36f, 0.36f, 0.36f, 6, 9, 0.04f);
        m.color(0xD5495A).cone(0, 2.02f, 0, 0.45f, 0.42f, 0.16f, 9); m.color(0xE8893B).bar(0, 2.4f, 0.3f, 0, 2.36f, 0.75f, 0.06f, 5); m.color(0x20304F).bar(-0.5f, 1.8f, 0, -1.4f, 2.6f, 0, 0.05f, 4); m.bar(0.5f, 1.8f, 0, 1.4f, 2.6f, 0, 0.05f, 4);
    }

    private void last() {
        tower(-10.5f, -29, 1.55f, 0xF3E6CF, 0xD65A4A, 0xFFE9A8);
        int[] wall = {0x8C86B4, 0xA58FA8, 0x7A86B0};
        for (int i = 0; i < 5; i++) house(-27 + i * 15 + (i == 1 ? -5 : 0), -14 - (i % 2) * 3, m.rand(-0.2f, 0.2f), 1.15f, wall[i % 3], i % 2 == 0 ? 0x3B3767 : 0x6B3F62, 0xF5B04A);
        for (int i = 0; i < 16; i++) rock(m.rand(-48, 48), m.rand(-48, -22), m.rand(1, 3), 0x4A4878);
        for (int i = 0; i < 7; i++) pine(20 + m.rand(0, 26), -24 - m.rand(0, 16), m.rand(1.2f, 1.9f), 0x37607A, 0);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 6; i++) pine(s * m.rand(37, 48), i * 9 + m.rand(-3, 3), m.rand(1.1f, 1.7f), 0x37607A, 0);
        lamps(-24, -12, -8.5f, 5, 0xFFD37A); lamps(-12, 0, -8.5f, 5, 0xFFD37A); lamps(0, 12, -8.5f, 5, 0xFFD37A); lamps(12, 24, -8.5f, 5, 0xFFD37A);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) { m.origin().color(ink).cone(s * 34, 0, 13 + i * 14, 0.12f, 0.09f, 4.6f, 5); m.sway(-1).color(0xFFD37A).blob(s * 34, 4.9f, 13 + i * 14, 0.38f, 0.46f, 0.38f, 5, 7, 0); m.sway(0); }
        boat(16, -70, -1.0f, 2.3f, 0xF3E6CF, 0); boat(42, -96, 0.7f, 2.2f, 0x10132E, 0xC9B7D8);
    }

    /** Red rock: arches the wind has cut, flat-topped hills in bands, and a village stacked like boxes. */
    private void arches() {
        float[][] a = {{-15, -31, 13, 15, 2.7f, 0.12f}, {15, -39, 10, 20, 3.0f, -0.25f}, {38, -24, 7, 10, 2.0f, 0.5f}, {-40, -20, 6, 8.5f, 1.8f, -0.4f}};
        for (float[] q : a) {
            int n = 13;
            float[] p = new float[n * 3];
            for (int i = 0; i < n; i++) { double t = Math.PI * i / (n - 1); p[i * 3] = (float) Math.cos(t) * q[2] * (1 + 0.05f * (float) Math.sin(i * 2.1)); p[i * 3 + 1] = (float) Math.pow(Math.sin(t), 0.8) * q[3] - 0.4f; p[i * 3 + 2] = (float) Math.sin(i * 1.3) * 0.5f; }
            m.at(q[0], 0, q[1], q[5], 1).sway(0).jitter(0.07f).surface(Mesh.STONE, 0.85f, 0.10f).color(0xC4643C).tube(11, q[4], p);
            m.color(0xA9502F).cone(q[2], -0.2f, 0, q[4] * 1.7f, q[4] * 0.9f, q[3] * 0.32f, 11).cone(-q[2], -0.2f, 0, q[4] * 1.8f, q[4] * 0.9f, q[3] * 0.36f, 11);
        }
        // Flat-topped hills far behind, in bands of colour.
        float[][] mesa = {{-74, -112, 24, 30}, {-20, -140, 30, 38}, {44, -120, 22, 26}, {92, -100, 20, 32}, {-120, -90, 20, 22}};
        int[] band = {0xA9502F, 0xD98A55, 0xB85A36, 0xE7B07A, 0xC4643C};
        for (float[] q : mesa) for (int k = 0; k < 5; k++) m.at(q[0], -5, q[1], k * 0.3f, 1).surface(Mesh.STONE, 0.8f, 0.06f).color(band[k]).cone(0, q[3] * k / 5, 0, q[2] * (1.35f - k * 0.10f), q[2] * (1.30f - k * 0.10f), q[3] / 5 + 0.05f, 18);
        int[] wall = {0xE9B98A, 0xDFA06E, 0xF2CFA4};
        for (int i = 0; i < 6; i++) {
            float x = -27 + i * 10.6f + m.rand(-1, 1), z = -14 - i % 2 * 3.5f, w = m.rand(4.4f, 5.6f);
            m.at(x, 0, z, m.rand(-0.12f, 0.12f), 1).jitter(0.05f).surface(Mesh.GRAIN, 0.5f, 0.3f).color(wall[i % 3]).box(0, 0, 0, w, 2.9f, 4.4f);
            m.color(wall[(i + 1) % 3]).box(w * 0.12f, 2.9f, -0.5f, w * 0.66f, 2.4f, 3.1f);
            if (i % 2 == 0) m.color(wall[(i + 2) % 3]).box(-w * 0.05f, 5.3f, -0.8f, w * 0.36f, 1.9f, 2.0f);
            for (int k = 0; k < 5; k++) m.color(0x6A3A28).surface(Mesh.GRAIN, 0.3f, 1).bar(-w * 0.4f + k * w * 0.2f, 2.55f, 2.1f, -w * 0.4f + k * w * 0.2f, 2.55f, 2.65f, 0.09f, 5);
            m.color(accent).surface(Mesh.ROWS, 0.4f, 0.4f).box(-w * 0.18f, 0, 2.22f, 1.0f, 1.9f, 0.08f);
            m.color(0x4A2A28).box(w * 0.24f, 1.2f, 2.22f, 0.8f, 0.7f, 0.06f).box(w * 0.2f, 3.8f, 1.08f, 0.7f, 0.7f, 0.06f);
            // A ladder up to the roof.
            m.color(0x8A5A3C); m.bar(-w * 0.42f, 0, 3.1f, -w * 0.42f, 3.6f, 2.2f, 0.05f, 4); m.bar(-w * 0.42f + 0.5f, 0, 3.1f, -w * 0.42f + 0.5f, 3.6f, 2.2f, 0.05f, 4);
            for (int k = 1; k < 7; k++) m.bar(-w * 0.42f, k * 0.5f, 3.1f - k * 0.125f, -w * 0.42f + 0.5f, k * 0.5f, 3.1f - k * 0.125f, 0.04f, 4);
        }
        for (int i = 0; i < 16; i++) cactus(m.rand(-48, 48), i % 2 == 0 ? m.rand(-11, -7) : m.rand(-46, -20), m.rand(0.8f, 1.5f));
        for (int i = 0; i < 16; i++) rock(m.rand(-50, 50), m.rand(-46, -8), m.rand(0.6f, 2.2f), i % 2 == 0 ? 0xC4643C : 0xA9502F);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 7; i++) if (i % 2 == 0) cactus(s * m.rand(36, 44), i * 8, m.rand(1, 1.5f)); else rock(s * m.rand(36, 46), i * 8, m.rand(1, 2.4f), 0xB85A36);
        boat(-34, -92, 0.9f, 2.2f, 0x2C9C94, 0xFFF3DA);
    }

    private void cactus(float x, float z, float s) {
        m.at(x, 0, z, m.rand(0, 6), s).sway(0).jitter(0.05f).surface(Mesh.ROWS, 0.7f, 1.4f).color(0x4F8F6E);
        m.cone(0, 0, 0, 0.30f, 0.28f, 2.6f, 9).blob(0, 2.6f, 0, 0.28f, 0.26f, 0.28f, 5, 9, 0);
        m.tube(8, 0.17f, 0, 1.0f, 0, 0.55f, 1.05f, 0, 0.72f, 1.35f, 0, 0.74f, 2.1f, 0); m.tube(8, 0.16f, 0, 1.4f, 0, -0.5f, 1.45f, 0, -0.66f, 1.75f, 0, -0.68f, 2.35f, 0);
        m.blob(0.74f, 2.1f, 0, 0.17f, 0.17f, 0.17f, 4, 8, 0).blob(-0.68f, 2.35f, 0, 0.16f, 0.16f, 0.16f, 4, 8, 0);
        m.color(0xE86A8A).blob(0, 2.92f, 0, 0.13f, 0.10f, 0.13f, 4, 7, 0);
    }

    /** Cherry trees in flower round a pond, a humped bridge, and a tea house with two roofs. */
    private void petals() {
        for (int i = 0; i < 15; i++) cherry(-46 + i * 6.7f + m.rand(-1.5f, 1.5f), i % 2 == 0 ? m.rand(-13, -10) : m.rand(-24, -18), m.rand(1.0f, 1.5f));
        for (int i = 0; i < 12; i++) cherry(m.rand(-50, 50), m.rand(-52, -36), m.rand(1.2f, 1.8f));
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 6; i++) cherry(s * m.rand(37, 47), i * 9.5f + m.rand(-2, 2), m.rand(1.0f, 1.5f));
        m.origin().sway(0).jitter(0).surface(Mesh.GRAIN, 0.3f, 0.1f).color(mix(sea2, foam, 0.35f)); disc(-10, -29, 7.5f, 0.03f); disc(-3, -30, 6.5f, 0.032f); disc(5, -29, 6, 0.034f);
        // The bridge.
        m.jitter(0.05f);
        for (int i = 0; i < 16; i++) {
            float u = (i + 0.5f) / 16 * 2 - 1, x = -3 + u * 9, y = 2.3f * (1 - u * u);
            m.at(x, y, -29, 0, 1).color(0xC8455E).surface(Mesh.ROWS, 0.5f, 0.4f).box(0, 0, 0, 1.2f, 0.22f, 2.6f);
            for (int k = -1; k <= 1; k += 2) { if (i % 3 == 0) m.box(0, 0, k * 1.25f, 0.16f, 1.25f, 0.16f); m.box(0, 0.95f, k * 1.25f, 1.22f, 0.14f, 0.12f); }
        }
        // The tea house.
        for (int h = 0; h < 2; h++) {
            m.at(h == 0 ? 21 : -29, 0, h == 0 ? -21 : -19, h == 0 ? -0.2f : 0.3f, h == 0 ? 1.25f : 0.95f);
            m.color(0x8C7A72).surface(Mesh.STONE, 0.6f, 0.3f).box(0, 0, 0, 8.4f, 0.5f, 6.4f);
            m.color(0xFBF3E6).surface(Mesh.GRAIN, 0.25f, 0.4f).box(0, 0.5f, 0, 6.8f, 2.6f, 4.8f);
            m.color(0x6A3A44).surface(Mesh.GRAIN, 0.3f, 0.6f);
            for (int k = 0; k < 6; k++) m.box(-3.4f + k * 1.36f, 0.5f, 2.42f, 0.16f, 2.6f, 0.12f);
            m.box(0, 1.7f, 2.42f, 6.9f, 0.10f, 0.12f);
            roof(0, 3.1f, 0, 5.2f, 3.9f, 1.7f);
            m.color(0xFBF3E6).surface(Mesh.GRAIN, 0.25f, 0.4f).box(0, 4.4f, 0, 3.4f, 1.5f, 2.6f);
            roof(0, 5.9f, 0, 3.0f, 2.4f, 1.6f);
        }
        // Stone lanterns along the rail.
        for (int i = 0; i < 8; i++) {
            m.at(-26 + i * 7.4f, 0, -7.4f, 0, 1).color(0x9A8E94).surface(Mesh.STONE, 0.6f, 0.4f).cone(0, 0, 0, 0.42f, 0.34f, 0.25f, 6).cone(0, 0.25f, 0, 0.16f, 0.14f, 0.9f, 6).box(0, 1.15f, 0, 0.62f, 0.12f, 0.62f);
            m.sway(-1).color(0xFFE0A0).box(0, 1.27f, 0, 0.36f, 0.42f, 0.36f); m.sway(0).color(0x9A8E94).cone(0, 1.69f, 0, 0.62f, 0.08f, 0.42f, 6);
        }
        boat(28, -84, -0.7f, 2.2f, 0xC8455E, 0xFFF6F0);
    }

    /** A four-sided roof whose corners turn up. */
    private void roof(float x, float y, float z, float w, float d, float h) {
        m.color(0x6E4A7C).surface(Mesh.ROWS, 0.75f, 0.35f);
        float[][] c = {{-w, d}, {w, d}, {w, -d}, {-w, -d}};
        for (int i = 0; i < 4; i++) {
            float[] a = c[i], b = c[(i + 1) % 4];
            float mx = (a[0] + b[0]) / 2, mz = (a[1] + b[1]) / 2;
            m.quad(x + a[0], y + 0.35f, z + a[1], x + mx, y - 0.1f, z + mz, x + mx * 0.42f, y + h * 0.45f, z + mz * 0.42f, x + a[0] * 0.42f, y + h * 0.5f, z + a[1] * 0.42f);
            m.quad(x + mx, y - 0.1f, z + mz, x + b[0], y + 0.35f, z + b[1], x + b[0] * 0.42f, y + h * 0.5f, z + b[1] * 0.42f, x + mx * 0.42f, y + h * 0.45f, z + mz * 0.42f);
            m.quad(x + a[0] * 0.42f, y + h * 0.5f, z + a[1] * 0.42f, x + b[0] * 0.42f, y + h * 0.5f, z + b[1] * 0.42f, x + b[0] * 0.12f, y + h, z + b[1] * 0.12f, x + a[0] * 0.12f, y + h, z + a[1] * 0.12f);
        }
    }

    private void cherry(float x, float z, float s) {
        s = low(x, z, s);
        float yaw = m.rand(0, 6);
        m.at(x, 0, z, yaw, s).sway(0).color(0x5E3F48).surface(Mesh.STONE, 0.7f, 0.5f);
        m.tube(8, 0.18f, 0, 0, 0, 0.18f, 0.9f, 0.05f, -0.05f, 1.8f, 0, 0.12f, 2.6f, 0);
        m.tube(6, 0.09f, 0, 1.6f, 0, 0.8f, 2.3f, 0.3f, 1.5f, 2.7f, 0.5f); m.tube(6, 0.09f, 0, 1.8f, 0, -0.8f, 2.5f, -0.2f, -1.5f, 2.8f, -0.4f);
        int c = m.rnd.nextInt(3) == 0 ? 0xFBE4EC : 0xF4A9C4;
        leaf.at(x, 0, z, yaw, s).sway(0.30f).color(c);
        leaf.leafage(0, 3.2f, 0, 1.7f, 0.95f, 1.6f, 44, 0.55f, 2);
        leaf.color(mix(c, 0xE0709A, 0.35f)).leafage(1.4f, 2.8f, 0.45f, 1.05f, 0.62f, 1.0f, 22, 0.48f, 2);
        leaf.color(mix(c, 0xFFFFFF, 0.35f)).leafage(-1.4f, 2.9f, -0.3f, 1.05f, 0.65f, 1.0f, 22, 0.48f, 2);
        leaf.sway(0);
    }

    /** Trees older than the post, with houses up in them and rope bridges between. */
    private void timber() {
        float[][] g = {{-30, -20, 1.0f}, {-14, -24, 1.25f}, {3, -19, 1.05f}, {18, -25, 1.3f}, {33, -18, 1.0f}, {-44, -30, 1.3f}, {-22, -40, 1.5f}, {10, -42, 1.6f}, {30, -44, 1.4f}, {46, -34, 1.3f}};
        for (float[] q : g) giant(q[0], q[1], q[2]);
        for (int i = 0; i < 5; i++) {
            float x = g[i][0], z = g[i][1], r = 2.0f * g[i][2], y = 5.4f + i % 2 * 1.3f;
            m.at(x, 0, z, 0, 1).sway(0).jitter(0.05f).color(0x9A7048).surface(Mesh.ROWS, 0.5f, 0.3f).cone(0, y, 0, r + 1.9f, r + 2.0f, 0.24f, 14);
            m.color(i % 2 == 0 ? 0xE0B070 : 0xC98A55).cone(0, y + 0.24f, 0, r + 0.9f, r + 0.9f, 2.3f, 12);
            m.color(i % 2 == 0 ? 0xC8662E : 0x4F7A58).surface(Mesh.ROWS, 0.75f, 0.4f).cone(0, y + 2.5f, 0, r + 1.9f, r * 0.6f, 1.9f, 12);
            m.sway(-1).color(0xFFD98A).box(-0.9f, y + 0.9f, r + 0.86f, 0.8f, 0.8f, 0.12f); m.sway(0).color(0x6A4630).box(0.7f, y + 0.24f, r + 0.86f, 0.9f, 1.7f, 0.12f);
            for (int k = 0; k < 14; k++) { double t = k * Math.PI / 7; m.color(0x7A5638).box((float) Math.cos(t) * (r + 1.8f), y + 0.24f, (float) Math.sin(t) * (r + 1.8f), 0.09f, 0.8f, 0.09f); }
            // A rope down to the ground.
            m.color(0xD9B98A).surface(Mesh.GRAIN, 0.3f, 1).bar(1.6f, y, r + 1.7f, 1.7f, 0, r + 2.0f, 0.045f, 5);
            if (i == 4) continue;
            float x1 = g[i + 1][0], z1 = g[i + 1][1], y1 = 5.4f + (i + 1) % 2 * 1.3f, dx = x1 - x, dz = z1 - z, l = (float) Math.hypot(dx, dz), r1 = 2.0f * g[i + 1][2] + 1.8f, r0 = r + 1.8f;
            int n = 14;
            m.origin();
            for (int k = 0; k < n; k++) {
                float a = (r0 + (l - r0 - r1) * k / n) / l, b = (r0 + (l - r0 - r1) * (k + 1) / n) / l, ua = k / (float) n, ub = (k + 1f) / n, ya = y + (y1 - y) * ua - 1.3f * 4 * ua * (1 - ua) + 0.2f, yb = y + (y1 - y) * ub - 1.3f * 4 * ub * (1 - ub) + 0.2f, ox = -dz / l * 0.55f, oz = dx / l * 0.55f;
                m.color(0x9A7048).surface(Mesh.ROWS, 0.5f, 0.6f).quad(x + dx * a - ox, ya, z + dz * a - oz, x + dx * a + ox, ya, z + dz * a + oz, x + dx * b + ox, yb, z + dz * b + oz, x + dx * b - ox, yb, z + dz * b - oz);
                m.color(0xD9B98A); for (int q = -1; q <= 1; q += 2) { m.bar(x + dx * a + ox * q, ya + 0.85f, z + dz * a + oz * q, x + dx * b + ox * q, yb + 0.85f, z + dz * b + oz * q, 0.04f, 4); m.bar(x + dx * a + ox * q, ya, z + dz * a + oz * q, x + dx * a + ox * q, ya + 0.85f, z + dz * a + oz * q, 0.025f, 3); }
            }
        }
        for (int i = 0; i < 18; i++) pine(m.rand(-50, 50), m.rand(-52, -12), m.rand(0.9f, 1.6f), i % 2 == 0 ? 0x4F8054 : 0x5F8F52, 0);
        for (int i = 0; i < 40; i++) bush(m.rand(-50, 50), m.rand(-16, -6.5f), m.rand(0.6f, 1.2f), i % 2 == 0 ? 0x5F9048 : 0x7AA050);
        for (int s = -1; s <= 1; s += 2) { for (int i = 0; i < 3; i++) giant(s * m.rand(40, 46), 6 + i * 17, m.rand(0.8f, 1.1f)); for (int i = 0; i < 7; i++) pine(s * m.rand(36, 48), i * 8 + m.rand(-2, 2), m.rand(0.9f, 1.4f), 0x4F8054, 0); }
        // The wood pile.
        for (int r = 0; r < 3; r++) for (int i = 0; i < 5 - r; i++) { m.at(-18 + i * 1.0f + r * 0.5f, 0.45f + r * 0.85f, -8.6f, 0, 1).color(0x8A5A3C).surface(Mesh.ROWS, 0.5f, 0.4f).bar(0, 0, -1.6f, 0, 0, 1.6f, 0.48f, 10); m.color(0xE8C48E).bar(0, 0, 1.6f, 0, 0, 1.64f, 0.42f, 10); }
        boat(20, -88, 0.8f, 2.1f, 0x7A4A34, 0xF3F0D8);
    }

    private void giant(float x, float z, float s) {
        if (low(x, z, 1) < 1) x += x > 0 ? 9 : -9;
        float yaw = m.rand(0, 6);
        m.at(x, 0, z, yaw, s).sway(0).jitter(0.06f).color(0x9A5E44).surface(Mesh.ROWS, 0.85f, 0.22f);
        m.cone(0, -0.2f, 0, 3.0f, 2.05f, 2.4f, 14).cone(0, 2.2f, 0, 2.05f, 1.75f, 9, 14).cone(0, 11.2f, 0, 1.75f, 1.0f, 15, 12);
        for (int i = 0; i < 5; i++) { double t = i * 1.257 + 0.4; m.tube(7, 0.45f, (float) Math.cos(t) * 1.7f, 1.6f, (float) Math.sin(t) * 1.7f, (float) Math.cos(t) * 2.9f, 0.5f, (float) Math.sin(t) * 2.9f, (float) Math.cos(t) * 4.1f, -0.2f, (float) Math.sin(t) * 4.1f); }
        leaf.at(x, 0, z, yaw, s).sway(0.10f);
        for (int i = 0; i < 6; i++) {
            float y = 13.5f + i * 2.9f, r = 5.4f - i * 0.72f;
            leaf.color(i % 2 == 0 ? 0x4E8A52 : 0x68A05A).leafage((float) Math.sin(i * 2.4) * 1.1f, y, (float) Math.cos(i * 2.4) * 1.1f, r, 1.25f, r, 34, 1.25f, 0);
        }
        leaf.sway(0);
    }

    /** The fair: a big wheel, striped tents, a roundabout, balloons and flags. */
    private void fair() {
        float wx = 3, wz = -62, wy = 17.5f, r = 14;
        int[] car = {0xE0457B, 0xF6C64A, 0x3F8FC0, 0xFFF6E8, 0x55A878, 0xE8743A};
        m.at(wx, 0, wz, 0.12f, 1).sway(0).jitter(0.03f).surface(Mesh.GRAIN, 0.3f, 0.5f);
        for (int k = -1; k <= 1; k += 2) {
            float z = k * 1.1f;
            m.color(0xFFF6E8).bar(-6.5f, 0, z * 2.2f, 0, wy, z, 0.30f, 7).bar(6.5f, 0, z * 2.2f, 0, wy, z, 0.30f, 7);
            for (int i = 0; i < 36; i++) { double a = i * Math.PI / 18, b = (i + 1) * Math.PI / 18; m.color(i % 2 == 0 ? 0xE0457B : 0xFFF6E8).bar((float) Math.cos(a) * r, wy + (float) Math.sin(a) * r, z, (float) Math.cos(b) * r, wy + (float) Math.sin(b) * r, z, 0.24f, 5); }
            for (int i = 0; i < 12; i++) { double a = i * Math.PI / 6; m.color(0xF3E3C6).bar(0, wy, z, (float) Math.cos(a) * r, wy + (float) Math.sin(a) * r, z, 0.10f, 5); }
        }
        m.color(0xF6C64A).bar(0, wy, -1.6f, 0, wy, 1.6f, 0.9f, 12);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6; float x = (float) Math.cos(a) * r, y = wy + (float) Math.sin(a) * r;
            m.color(0x5A4A5C).bar(x, y, -1.1f, x, y, 1.1f, 0.10f, 5);
            m.color(car[i % 6]).cone(x, y - 2.0f, 0, 0.75f, 0.95f, 1.0f, 10).cone(x, y - 0.75f, 0, 1.05f, 0.1f, 0.65f, 10);
        }
        tent(9, -27, 6.4f, 5.0f, 0xE0457B, 0xFFF6E8); tent(27, -21, 4.6f, 3.8f, 0x3F8FC0, 0xFFF6E8); tent(-31, -18, 4.6f, 3.8f, 0xF6C64A, 0xE8743A); tent(-3, -16, 3.4f, 3.0f, 0x55A878, 0xFFF6E8); tent(18, -13.5f, 2.6f, 2.5f, 0xE0457B, 0xF6C64A);
        // The roundabout.
        m.at(-21, 0, -13.5f, 0, 1).jitter(0.03f).surface(Mesh.GRAIN, 0.3f, 0.5f).color(0xE0457B).cone(0, 0, 0, 3.1f, 3.1f, 0.4f, 20); m.color(0xF6C64A).cone(0, 0.4f, 0, 0.6f, 0.5f, 3.2f, 12);
        for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; float x = (float) Math.cos(a) * 2.4f, z = (float) Math.sin(a) * 2.4f, y = 1.15f + i % 2 * 0.35f; m.color(0xFFF6E8).bar(x, 0.4f, z, x, 3.6f, z, 0.05f, 5); m.color(car[i % 6]).blob(x, y, z, 0.48f, 0.30f, 0.48f, 6, 9, 0).blob(x - (float) Math.sin(a) * 0.45f, y + 0.42f, z + (float) Math.cos(a) * 0.45f, 0.18f, 0.32f, 0.18f, 5, 7, 0); }
        cover(0, 3.5f, 0, 3.6f, 1.7f, 0.5f, 0xE0457B, 0xFFF6E8);
        for (int i = 0; i < 7; i++) {
            float x = -36 + i * 12 + m.rand(-2, 2), z = m.rand(-12, -8), y = m.rand(4.5f, 7);
            for (int k = 0; k < 3; k++) { float bx = (k - 1) * 0.6f, by = y + (k == 1 ? 0.7f : 0); m.at(x, 0, z, 0, 1).sway(0).color(0x5A4A5C).bar(0, 0.8f, 0, bx, by - 0.5f, 0, 0.018f, 3); m.sway(0.5f).color(car[(i + k * 2) % 6]).surface(Mesh.GRAIN, 0.1f, 0.5f).blob(bx, by, 0, 0.42f, 0.52f, 0.42f, 8, 11, 0); m.sway(0); }
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) tree(s * (37 + m.rand(0, 6)), 2 + i * 13 + m.rand(-3, 3), m.rand(1, 1.4f), 0x8DB04E);
        for (int i = 0; i < 7; i++) tree(-45 + i * 15, -44 - m.rand(0, 8), m.rand(1.3f, 1.8f), 0x7FA648);
        lamps(-28, -14, -8.2f, 5, 0xFFF1C4); lamps(-14, 0, -8.2f, 5, 0xFFF1C4); lamps(0, 14, -8.2f, 5, 0xFFF1C4); lamps(14, 28, -8.2f, 5, 0xFFF1C4);
        boat(30, -86, -0.7f, 2.3f, 0xF3E9D2, 0); boat(-34, -90, 0.8f, 2.2f, 0x3F8FC0, 0xE0457B);
    }

    private void tent(float x, float z, float r, float h, int a, int b) {
        m.at(x, 0, z, 0.1f, 1).sway(0).jitter(0.03f).surface(Mesh.GRAIN, 0.3f, 0.3f);
        int n = 20;
        for (int i = 0; i < n; i++) { double t = 2 * Math.PI * i / n, u = 2 * Math.PI * (i + 1) / n; float c0 = (float) Math.cos(t) * r, s0 = (float) Math.sin(t) * r, c1 = (float) Math.cos(u) * r, s1 = (float) Math.sin(u) * r; m.color(i % 2 == 0 ? a : b).quad(c1, 0, s1, c0, 0, s0, c0, h * 0.55f, s0, c1, h * 0.55f, s1); }
        cover(0, h * 0.55f, 0, r * 1.12f, h * 0.95f, 0.5f, a, b);
        m.color(0x4A3040).box(0, 0, r - 0.02f, r * 0.36f, h * 0.44f, 0.1f);
        m.color(0xFFF6E8).bar(0, h * 1.5f, 0, 0, h * 1.5f + 1.6f, 0, 0.05f, 5); m.color(a).sway(0.5f).tri(0, h * 1.5f + 1.6f, 0, 0, h * 1.5f + 0.9f, 0, 1.3f, h * 1.5f + 1.25f, 0); m.sway(0);
    }

    /** A striped top that sags between its poles, with a scalloped edge. */
    private void cover(float x, float y, float z, float r, float h, float drop, int a, int b) {
        int n = 20;
        for (int i = 0; i < n; i++) {
            double t = 2 * Math.PI * i / n, u = 2 * Math.PI * (i + 1) / n;
            float c0 = (float) Math.cos(t), s0 = (float) Math.sin(t), c1 = (float) Math.cos(u), s1 = (float) Math.sin(u), k = 0.45f, cm = (c0 + c1) / 2, sm = (s0 + s1) / 2;
            m.color(i % 2 == 0 ? a : b).quad(x + c1 * r, y, z + s1 * r, x + c0 * r, y, z + s0 * r, x + c0 * r * k, y + h * 0.42f, z + s0 * r * k, x + c1 * r * k, y + h * 0.42f, z + s1 * r * k);
            m.tri(x + c1 * r * k, y + h * 0.42f, z + s1 * r * k, x + c0 * r * k, y + h * 0.42f, z + s0 * r * k, x, y + h, z);
            m.color(i % 2 == 0 ? b : a).tri(x + c0 * r, y, z + s0 * r, x + c1 * r, y, z + s1 * r, x + cm * r, y - drop, z + sm * r);
        }
    }
}
