package qc.sim;

/** How a computer opponent likes to play, each 0..1. */
public final class Style {
    public final String label;
    public final float risk;     // aims near lines and hits hard
    public final float net;      // comes forward
    public final float loop;     // slow, high balls
    public final float touch;    // drop shots and short angles
    public final float patience; // plays through the middle, waiting
    public float back;           // metres further behind the baseline than others

    public Style(String label, float risk, float net, float loop, float touch, float patience) {
        this.label = label;
        this.risk = risk; this.net = net; this.loop = loop; this.touch = touch; this.patience = patience;
    }

    private Style back(float metres) {
        back = metres;
        return this;
    }

    public static final Style STEADY = new Style("Steady baseliner", 0.35f, 0.08f, 0.10f, 0.06f, 0.5f);
    public static final Style HITTER = new Style("Heavy hitter", 0.85f, 0.12f, 0.02f, 0.03f, 0.1f).back(0.5f);
    public static final Style WALL = new Style("Patient defender", 0.12f, 0.02f, 0.28f, 0.05f, 0.85f).back(1.7f);
    public static final Style NET = new Style("Net player", 0.55f, 0.75f, 0.05f, 0.10f, 0.15f);
    public static final Style ARTIST = new Style("Touch player", 0.45f, 0.25f, 0.18f, 0.32f, 0.25f);
    public static final Style SERVER = new Style("Big server", 0.70f, 0.35f, 0.04f, 0.06f, 0.2f);
    public static final Style ROUNDED = new Style("All-court player", 0.55f, 0.30f, 0.10f, 0.14f, 0.3f);
    public static final Style PARTNER = new Style("Rally partner", 0f, 0f, 0f, 0f, 1f);
}
