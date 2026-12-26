package farpost.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import farpost.Platform;
import farpost.U;

/** Movement recorded from people (tools/bake_moves.py): poses, thirty a second. */
final class Clip {
    static final int WALK = 0, RUN = 1, JUMP = 2, RISE = 3;
    /** Kinds with several recordings each: waiting, set for something, glad, sorry, a free kick. */
    static final int IDLE = 4, SET = 5, CHEER = 6, SULK = 7, KICK = 8;
    static final float FPS = 30;
    /** Shared by everyone; read once. */
    static Clip[] all;
    int n, kind, hit;
    /** Metres a second it was recorded at. */
    float speed;
    private float[][] f;
    /** Which feet are on the ground, left then right. */
    private byte[] down;
    /** For a kick: how far the hips still travel before the ball is struck, pose by pose. */
    private float[] left;

    static void load(Platform p) {
        if (all != null) return;
        byte[] file = p.asset("moves.dat"), z = new byte[file.length - 4];
        ByteBuffer b = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
        int size = b.getInt(); b.get(z);
        b = ByteBuffer.wrap(Font.inflate(z, size)).order(ByteOrder.LITTLE_ENDIAN);
        Clip[] c = new Clip[b.getInt()];
        for (int i = 0; i < c.length; i++) {
            Clip a = c[i] = new Clip();
            a.kind = b.getInt(); a.n = b.getInt(); a.speed = b.getFloat(); a.hit = b.getInt(); a.f = new float[a.n][Pose.N]; a.down = new byte[a.n * 2];
            for (float[] v : a.f) for (int k = 0; k < Pose.N; k++) v[k] = b.getShort() / 4000f;
            b.get(a.down);
            if (a.kind == KICK) { a.left = new float[a.hit + 1]; for (int k = a.hit - 1; k >= 0; k--) a.left[k] = a.left[k + 1] + U.len(a.f[k + 1][Pose.PX] - a.f[k][Pose.PX], a.f[k + 1][Pose.PZ] - a.f[k][Pose.PZ]); }
        }
        int[][] k = new int[9][];
        for (int j = 0; j < k.length; j++) {
            int m = 0; for (Clip a : c) if (a.kind == j) m++;
            k[j] = new int[m]; m = 0;
            for (int i = 0; i < c.length; i++) if (c[i].kind == j) k[j][m++] = i;
        }
        kinds = k; all = c;
    }
    private static int[][] kinds;
    /** The recording of a kind that somebody with this seed uses. */
    static int pick(int kind, int seed) { int[] k = kinds[kind]; return k[(seed % k.length + k.length) % k.length]; }

    float seconds() { return (speed > 0 ? n : n - 1) / FPS; }

    /** The pose at t: 0..1 of a cycle for walking and running, seconds for the rest. */
    void at(float[] o, float t, Turn turn) {
        boolean round = speed > 0 || kind == IDLE || kind == SET;
        float q = speed > 0 ? (t - (float) Math.floor(t)) * n : round ? U.mod(t * FPS, n) : U.clamp(t * FPS, 0, n - 1.001f);
        int i = Math.min((int) q, n - 1), j = round ? (i + 1) % n : Math.min(i + 1, n - 1);
        Pose.blend(o, f[i], f[j], q - i);
        if (Math.abs(f[i][Pose.PITCH]) > 1.0f) turn.mix(o, f[i], f[j], q - i);
    }

    /** How long the recorded run-up is, in metres. */
    float run() { return left[0]; }
    /** The moment, in seconds, when the hips are this many metres from where the ball is struck. The last stride runs evenly: hips check there while the leg whips through. */
    float when(float metres) {
        if (metres < LAST) return U.lerp(hit / FPS, when(LAST), metres / LAST);
        int i = hit; while (i > 0 && left[i - 1] <= metres) i--;
        return (i == 0 ? 0 : i - U.clamp((metres - left[i]) / Math.max(1e-4f, left[i - 1] - left[i]), 0, 1)) / FPS;
    }
    private static final float LAST = 1.3f;

    boolean down(float t, int foot) { return down[(speed > 0 ? (int) ((t - Math.floor(t)) * n) % n : kind == IDLE || kind == SET ? (int) U.mod(t * FPS, n) : U.clampi((int) (t * FPS), 0, n - 1)) * 2 + foot] != 0; }
}
