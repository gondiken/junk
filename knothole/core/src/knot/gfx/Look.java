package knot.gfx;

/** The woods and light of each world. A colour is red, green, blue and the kind of wood. */
public final class Look {
    /** 0-3 rough, 4 5 fairway, 6 green, 7 sand, 8 9 water, 10 cliff, 11 smooth, 12 seams. */
    final float[] pal;
    /** Panel near the sun, panel far off, sun (and its size), clouds (and how many), three ranges, range shape. */
    final float[] sky;
    /** Layer height on slopes, on cliffs, how wavy. */
    final float[] style;
    final float[] haze, amb, sun;
    /** Where the sun stands: turn from straight ahead and height, in radians. */
    final float sunTurn, sunHigh;
    final boolean night;

    private Look(float turn, float high, boolean night, String haze, float far, String amb, String sun, String style, String pal, String sky, float steps, float hills) {
        sunTurn = turn; sunHigh = high; this.night = night;
        float[] h = read(haze);
        this.haze = new float[]{h[0], h[1], h[2], 1 / far};
        this.amb = read(amb); this.sun = read(sun); this.style = nums(style); this.pal = read(pal); this.sky = read(sky);
        this.sky[28] = steps; this.sky[29] = hills; this.sky[31] = turn * 7;
    }

    private static float[] nums(String s) {
        String[] a = s.trim().split(" +");
        float[] o = new float[a.length];
        for (int i = 0; i < o.length; i++) o[i] = Float.parseFloat(a[i]);
        return o;
    }

    /** Reads "rrggbb/wood" pairs into fours. */
    private static float[] read(String s) {
        String[] a = s.trim().split("\\s+");
        float[] o = new float[a.length * 4];
        for (int i = 0; i < a.length; i++) {
            String[] q = a[i].split("/");
            if (q[0].equals("-")) continue;
            int c = Integer.parseInt(q[0], 16);
            o[i * 4] = (c >> 16) / 255f; o[i * 4 + 1] = (c >> 8 & 255) / 255f; o[i * 4 + 2] = (c & 255) / 255f;
            if (q.length > 1) o[i * 4 + 3] = Float.parseFloat(q[1]);
        }
        return o;
    }

    public static final Look[] ALL = {
        // Applewood: smoked oak and green hills, cream fairways, a sky of dyed harewood.
        new Look(-0.75f, 0.55f, false, "e8ecd8", 400, "86929e", "fff0d2", "1.5 0.7 1.6",
            "5a7236/0 7a6a3a/5 46602f/5 87844a/2  f2dba6/1 dfc084/1  a4d49a/1  efb768/3  2b6478/0 4a8c96/1  8a5232/2 a9713f/0 24150b",
            "fbeccb/1 98cfd2/1 fff4c8/0.10 fffaf0/1  4f6f46/0 7d9460/1 aebd8c/1 0/0", 0, 1),
        // The Shelves: padauk and cherry steps under a pale turquoise panel.
        new Look(0.9f, 0.6f, false, "f3cfa8", 620, "a08f8c", "ffe2bd", "1.3 0.62 1.2",
            "a5502c/2 8e3f26/5 b8683a/0 9a5a3a/2  ecd8a8/1 d9be86/1  9fcfa8/1  f0c27c/3  24606a/0 3f8a8c/1  a8492a/2 b9713f/0 2a120a",
            "f6e8c8/1 6fb0a8/0 fff2c0/0.09 fff4e0/0.7  a24a2c/2 c06f42/2 dba276/1 0/0", 1, 1.25f),
        // Toadstool Hollow: bog oak and dyed teal at dusk, so the caps glow.
        new Look(-1.1f, 0.42f, false, "c2b58c", 470, "8597a0", "ffdca6", "1.2 0.7 1.8",
            "2f4a40/5 3f5a40/0 28393a/5 4e5f3e/4  cfcb9c/1 b3b482/1  9fdcc0/1  dba865/3  1f4a55/0 2f6a70/1  5a3f33/2 a9713f/0 0f1512",
            "e9c88a/1 6f8078/0 ffd98c/0.12 d9cfb4/0.8  2c463e/5 4c665a/0 7f907c/1 0/0", 0, 1.2f),
        // Whale Water: a wide blue inlaid sea.
        new Look(-0.5f, 0.66f, false, "d8e2d8", 760, "93a3ae", "fff0d6", "1.1 0.6 1.2",
            "6f8a4a/0 8c8a4e/2 5c7844/5 a3a05c/1  ead9a6/1 d8c48c/1  9acb9f/1  f1d59a/3  1f5f86/0 3b8fae/1  9a6a42/2 3f5f70/0 10202a",
            "fbeccb/1 7fb4c4/1 fff6d0/0.09 ffffff/1.1  3f7f98/0 6fa6b4/1 a9c9c8/1 0/0", 0, 0.45f),
        // Long Dunes: satinwood sand to the horizon.
        new Look(1.0f, 0.42f, false, "f6d4a4", 520, "988a94", "ffdcaa", "1.7 0.7 2.6",
            "d9994e/3 c98644/0 e0a95e/1 bf7a3f/5  c4cf96/1 a9b87c/1  8fcfae/1  f6d08a/3  2b6478/0 4a8c96/1  b06a38/2 a9713f/0 3a1c0c",
            "fbdca0/1 d2705a/0 fff0b0/0.14 f8d9c0/0.5  b5683c/0 cf8a50/1 e3b07a/1 0/0", 0, 0.8f),
        // Clock Meadow: autumn woods and brass under a grey-green sky.
        new Look(-0.9f, 0.6f, false, "e2d6b4", 480, "94968f", "ffe8c0", "1.0 0.6 1.4",
            "6a4a2c/4 7d5a30/5 54402a/0 8c6c38/4  ecdcb0/1 d8c08c/1  a4d0a4/1  eab56c/3  2f5f6c/0 4c8790/1  5f4430/2 a9713f/0 1c1009",
            "f4e4b8/1 8fa38c/0 ffe9a0/0.12 fbf0d8/0.9  5f4a30/4 8a6a3e/5 b79a66/1 0/0", 0.6f, 1),
        // High Isles: rosy islands over a floor of pearl cloud.
        new Look(0.6f, 0.6f, false, "f6dfd6", 640, "a9a0ae", "ffe9d0", "0.9 0.5 1.2",
            "8f9a5a/0 a88a5a/1 7c8a54/5 b3a46a/2  f0dfae/1 dcc690/1  9fdcb4/1  f3c98a/3  e8c4c0/1 fbeee6/1  a8643f/2 a9713f/0 5a2f28",
            "fdebc8/1 e39a92/0 fff4c8/0.11 ffffff/1.3  e0aaa4/1 eec4bc/1 f8dcd2/1 0/0", 0, 0.5f),
        // Pearl Moon: mother-of-pearl ground in an ebony night.
        new Look(-0.7f, 0.5f, true, "2a2a3c", 420, "6a7088", "f4ecff", "1.4 0.7 1.4",
            "8c8f9c/6 767a8a/1 9a9aa8/6 666a7c/2  e6dcc4/1 cdc2a8/1  8fd0c0/1  caa878/3  2b6478/0 4a8c96/1  5a5c70/2 a9713f/0 0a0a12",
            "3a3650/0 14131f/5 dfeee8/0.17 40405a/0  3a3c52/0 4c4e66/1 5c5e76/1 0/0", 0, 0.8f)
    };
}
