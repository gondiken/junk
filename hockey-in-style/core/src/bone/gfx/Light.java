package bone.gfx;

/** The light, the sky and the surroundings of one place. */
public final class Light {
    /** Where the sun stands, and the colours of sun, sky, light thrown up from the ice, water below, haze, planks and backdrop. */
    public final float[] sun, warm, sky, low, deep, haze, stain, back, ink;
    /** Which band of the carved frieze the planks carry; which picture stands behind. */
    public int band;
    public String view;

    public Light(float ax, float up, int warm, float w, int sky, float s, int low, float l, int deep, float d, int haze, int stain, int back, int ink, int band, String view) {
        float n = (float) Math.sqrt(ax * ax + up * up + 0.35f * 0.35f);
        sun = new float[]{ax / n, up / n, 0.35f / n, 0};
        this.warm = rgb(warm, w);
        this.sky = rgb(sky, s);
        this.low = rgb(low, l);
        this.deep = rgb(deep, d);
        this.haze = rgb(haze, 1);
        this.stain = rgb(stain, 1);
        this.back = rgb(back, 1);
        this.ink = rgb(ink, 1);
        this.band = band;
        this.view = view;
    }

    static float[] rgb(int c, float k) {
        float[] o = new float[4];
        for (int i = 0; i < 3; i++) o[i] = (float) Math.pow((c >> (16 - 8 * i) & 255) / 255f, 2.2) * k;
        o[3] = 1;
        return o;
    }
}
