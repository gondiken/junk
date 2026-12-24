package farpost.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import farpost.Platform;
import farpost.U;

/** Movement recorded from people (tools/bake_moves.py): poses, thirty a second. */
final class Clip {
    static final int WALK = 0, RUN = 1, JUMP = 2, RISE = 3;
    static final float FPS = 30;
    /** Shared by everyone; read once. */
    static Clip[] all;
    int n;
    /** Metres a second it was recorded at. */
    float speed;
    private float[][] f;
    /** Which feet are on the ground, left then right. */
    private byte[] down;

    static void load(Platform p) {
        if (all != null) return;
        byte[] file = p.asset("moves.dat"), z = new byte[file.length - 4];
        ByteBuffer b = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
        int size = b.getInt(); b.get(z);
        b = ByteBuffer.wrap(Font.inflate(z, size)).order(ByteOrder.LITTLE_ENDIAN);
        Clip[] c = new Clip[b.getInt()];
        for (int i = 0; i < c.length; i++) {
            Clip a = c[i] = new Clip();
            a.n = b.getInt(); a.speed = b.getFloat(); a.f = new float[a.n][Pose.N]; a.down = new byte[a.n * 2];
            for (float[] v : a.f) for (int k = 0; k < Pose.N; k++) v[k] = b.getShort() / 4000f;
            b.get(a.down);
        }
        all = c;
    }

    float seconds() { return (speed > 0 ? n : n - 1) / FPS; }

    /** The pose at t: 0..1 of a cycle for walking and running, seconds for the rest. */
    void at(float[] o, float t, Turn turn) {
        float q = speed > 0 ? (t - (float) Math.floor(t)) * n : U.clamp(t * FPS, 0, n - 1.001f);
        int i = Math.min((int) q, n - 1), j = speed > 0 ? (i + 1) % n : Math.min(i + 1, n - 1);
        Pose.blend(o, f[i], f[j], q - i);
        if (Math.abs(f[i][Pose.PITCH]) > 1.0f) turn.mix(o, f[i], f[j], q - i);
    }

    boolean down(float t, int foot) { return down[(speed > 0 ? (int) ((t - Math.floor(t)) * n) % n : U.clampi((int) (t * FPS), 0, n - 1)) * 2 + foot] != 0; }
}
