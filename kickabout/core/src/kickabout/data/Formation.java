package kickabout.data;

/** Outfield shapes. x runs 0 (own goal) to 1 (furthest forward), z runs -1 to 1 across the pitch. */
public final class Formation {
    public final String name;
    public final float[] x = new float[11], z = new float[11];
    public final int[] role = new int[11];

    private Formation(String name, float[]... lines) {
        this.name = name;
        x[0] = 0; z[0] = 0; role[0] = 0;
        int n = 1;
        for (float[] l : lines) {
            for (int i = 2; i < l.length; i++) {
                x[n] = l[0];
                z[n] = l[i];
                role[n] = (int) l[1];
                // Wide players in a line of four or five sit slightly higher.
                if (l.length >= 6 && Math.abs(l[i]) > 0.7f) x[n] += 0.05f;
                n++;
            }
        }
        if (n != 11) throw new IllegalStateException(name + " has " + n);
    }

    public static final Formation[] ALL = {
        new Formation("4-4-2",
            new float[]{0.12f, 1, -0.85f, -0.3f, 0.3f, 0.85f},
            new float[]{0.50f, 2, -0.88f, -0.28f, 0.28f, 0.88f},
            new float[]{0.92f, 3, -0.28f, 0.28f}),
        new Formation("4-3-3",
            new float[]{0.12f, 1, -0.85f, -0.3f, 0.3f, 0.85f},
            new float[]{0.48f, 2, -0.5f, 0f, 0.5f},
            new float[]{0.90f, 3, -0.8f, 0f, 0.8f}),
        new Formation("4-2-3-1",
            new float[]{0.12f, 1, -0.85f, -0.3f, 0.3f, 0.85f},
            new float[]{0.38f, 2, -0.3f, 0.3f},
            new float[]{0.68f, 2, -0.8f, 0f, 0.8f},
            new float[]{0.97f, 3, 0f}),
        new Formation("4-5-1",
            new float[]{0.12f, 1, -0.85f, -0.3f, 0.3f, 0.85f},
            new float[]{0.48f, 2, -0.9f, -0.45f, 0f, 0.45f, 0.9f},
            new float[]{0.94f, 3, 0f}),
        new Formation("3-5-2",
            new float[]{0.12f, 1, -0.55f, 0f, 0.55f},
            new float[]{0.48f, 2, -0.92f, -0.42f, 0f, 0.42f, 0.92f},
            new float[]{0.92f, 3, -0.28f, 0.28f}),
        new Formation("3-4-3",
            new float[]{0.12f, 1, -0.55f, 0f, 0.55f},
            new float[]{0.50f, 2, -0.85f, -0.28f, 0.28f, 0.85f},
            new float[]{0.90f, 3, -0.7f, 0f, 0.7f}),
        new Formation("5-3-2",
            new float[]{0.12f, 1, -0.95f, -0.45f, 0f, 0.45f, 0.95f},
            new float[]{0.50f, 2, -0.5f, 0f, 0.5f},
            new float[]{0.92f, 3, -0.28f, 0.28f}),
    };
}
