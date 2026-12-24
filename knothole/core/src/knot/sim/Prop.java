package knot.sim;

/** Something standing on the land. Solid parts are a round body and an upright post, both optional. */
public final class Prop {
    public static final int ROUND = 0, CONE = 1, POPLAR = 2, TOADSTOOL = 3, BOULDER = 4, RIB = 5, TAIL = 6, GEAR = 7, SPIRE = 8, CACTUS = 9, PEARL = 10, BUSH = 11, STAR = 12;

    public int kind, seed;
    /** Foot of the thing in the world, its size and its turn. */
    public float x, y, z, size, turn;
    /** Round body: centre height above the foot, half width, half height. Zero width means none. */
    public float bodyY, bodyR, bodyH;
    /** Post: radius and top above the foot. */
    public float postR, postH;
    /** How lively the ball leaves the body. */
    public float spring = 0.42f;
    /** Moments since the ball last hit it, for the picture only. */
    public float knocked = 99;

    static Prop make(int kind, float x, float y, float z, float s, int seed) {
        Prop p = new Prop();
        p.kind = kind; p.x = x; p.y = y; p.z = z; p.size = s; p.seed = seed;
        p.turn = Noise.hash(seed, 5, 77) * 6.283f;
        switch (kind) {
            case ROUND: p.bodyY = 1.25f * s; p.bodyR = 0.62f * s; p.bodyH = 0.6f * s; p.postR = 0.09f * s; p.postH = 1.2f * s; break;
            case CONE: p.bodyY = 1.15f * s; p.bodyR = 0.42f * s; p.bodyH = 0.95f * s; p.postR = 0.07f * s; p.postH = 0.6f * s; break;
            case POPLAR: p.bodyY = 1.45f * s; p.bodyR = 0.3f * s; p.bodyH = 1.25f * s; p.postR = 0.06f * s; p.postH = 0.6f * s; break;
            case TOADSTOOL: p.bodyY = 0.8f * s; p.bodyR = s; p.bodyH = 0.42f * s; p.postR = 0.17f * s; p.postH = 0.85f * s; p.spring = 1; break;
            case BOULDER: p.bodyY = 0.25f * s; p.bodyR = 0.75f * s; p.bodyH = 0.55f * s; p.spring = 0.6f; break;
            case SPIRE: p.postR = 0.34f * s; p.postH = 3f * s; p.spring = 0.6f; break;
            case CACTUS: p.postR = 0.16f * s; p.postH = 2.1f * s; break;
            case GEAR: p.postR = 0.7f * s; p.postH = 0.34f * s; p.spring = 0.7f; break;
            case PEARL: p.bodyY = 0.6f * s; p.bodyR = 0.62f * s; p.bodyH = 0.62f * s; p.spring = 0.75f; break;
            case BUSH: p.bodyY = 0.35f * s; p.bodyR = 0.6f * s; p.bodyH = 0.42f * s; p.spring = 0.25f; break;
            default:
        }
        return p;
    }
}
