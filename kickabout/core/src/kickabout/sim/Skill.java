package kickabout.sim;

/** How well the computer plays. Nothing here changes during a match: no hidden rubber-banding. */
public final class Skill {
    public static final String[] NAMES = {"Gentle", "Easy", "Steady", "Tough", "Fierce"};
    public final int level;
    /** Running speed factor, seconds between decisions, aiming error factor, tackle factor, keeper delay and reach. */
    public final float speed, think, error, tackle, keeperReact, keeperReach, press;

    private Skill(int level, float speed, float think, float error, float tackle, float kr, float reach, float press) {
        this.level = level; this.speed = speed; this.think = think; this.error = error; this.tackle = tackle;
        this.keeperReact = kr; this.keeperReach = reach; this.press = press;
    }

    public static final Skill[] LEVELS = {
        new Skill(0, 0.78f, 0.75f, 2.6f, 0.30f, 0.36f, 0.72f, 0.2f),
        new Skill(1, 0.84f, 0.58f, 2.1f, 0.50f, 0.30f, 0.80f, 0.35f),
        new Skill(2, 0.90f, 0.44f, 1.7f, 0.70f, 0.24f, 0.88f, 0.55f),
        new Skill(3, 0.94f, 0.35f, 1.4f, 0.84f, 0.21f, 0.93f, 0.72f),
        new Skill(4, 0.99f, 0.23f, 1.0f, 1.05f, 0.16f, 1.00f, 1.0f),
    };
    /** A strength between two levels. */
    public static Skill at(float grade) {
        int i = Math.max(0, Math.min(3, (int) grade));
        float k = Math.max(0, Math.min(1, grade - i));
        Skill a = LEVELS[i], b = LEVELS[i + 1];
        return new Skill(i, mix(a.speed, b.speed, k), mix(a.think, b.think, k), mix(a.error, b.error, k), mix(a.tackle, b.tackle, k), mix(a.keeperReact, b.keeperReact, k), mix(a.keeperReach, b.keeperReach, k), mix(a.press, b.press, k));
    }

    private static float mix(float a, float b, float k) { return a + (b - a) * k; }

    /** Team-mates of the person playing: steady and reliable whatever the opponent's level. */
    public static final Skill MATES = new Skill(2, 1.00f, 0.24f, 1.0f, 0.95f, 0.17f, 0.98f, 0.8f);
}
