package farpost.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.util.HashMap;

import farpost.Platform;

/**
 * The people in the game: sculpted parts (tools/sculpt.py) over seventeen bones, modelled facing +z, left hand at +x,
 * arms hanging DROOP below level, half way between down and up, so shoulders fold well both ways.
 */
final class Figure {
    static final int PELVIS = 0, CHEST = 1, HEAD = 2, UARM_L = 3, LARM_L = 4, HAND_L = 5, UARM_R = 6, LARM_R = 7, HAND_R = 8,
        THIGH_L = 9, SHIN_L = 10, FOOT_L = 11, THIGH_R = 12, SHIN_R = 13, FOOT_R = 14, TOE_L = 15, TOE_R = 16, BONES = 17;
    static final int SKIN = 0, HAIR = 1, SHIRT = 2, TRIM = 3, SHORTS = 4, SOCKS = 5, BOOTS = 6, SOLE = 7, DARK = 8, SLEEVE = 9, GLOVE = 10, GLOVE2 = 11, EYE = 12, LACE = 13, BOOT2 = 14, BROW = 15, SLOTS = 16;
    static final int HAIRS = 12, FACES = 3;
    /** Joint positions when modelled. */
    static final float PELVIS_Y = 0.96f, CHEST_Y = 1.10f, NECK_Y = 1.485f, SHOULDER_X = 0.172f, SHOULDER_Y = 1.388f, UARM = 0.27f, LARM = 0.25f, HIP_X = 0.092f, HIP_Y = 0.92f, THIGH = 0.42f, SHIN = 0.415f, ANKLE = 0.085f, TOE_Y = 0.018f, TOE_Z = 0.098f;
    static final float DROOP = 0.80f;
    static final int STRIDE = 20;
    private static final String[] ALWAYS = {"eyes", "brows", "shirt", "collar", "shorts", "legs", "socks", "boots", "sole", "laces", "arms"};

    private int[] mesh;
    final Crowd crowd = new Crowd();
    /** First index and count, close and far. */
    private final HashMap<String, int[]> parts = new HashMap<String, int[]>();

    void build(Gl gl, Platform p) {
        byte[] file = p.asset("people.dat");
        ByteBuffer in = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
        byte[] z = new byte[file.length - 4];
        int size = in.getInt();
        in.get(z);
        in = ByteBuffer.wrap(Font.inflate(z, size)).order(ByteOrder.LITTLE_ENDIAN);
        byte[] names = new byte[in.getInt()];
        int nv = in.getInt(), ni = in.getInt();
        in.get(names);
        for (String s : new String(names, Charset.forName("UTF-8")).trim().split("\n")) {
            String[] a = s.split(" ");
            if (a[0].startsWith("fan")) { crowd.part(a[0], Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3])); continue; }
            int[] r = parts.get(a[0]);
            if (r == null) parts.put(a[0], r = new int[4]);
            int lod = Integer.parseInt(a[1]) * 2;
            r[lod] = Integer.parseInt(a[2]); r[lod + 1] = Integer.parseInt(a[3]);
        }
        // Stored one field after another, which packs better.
        int at = in.position();
        ByteBuffer v = ByteBuffer.allocateDirect(nv * STRIDE).order(ByteOrder.nativeOrder()), ix = ByteBuffer.allocateDirect(ni * 4).order(ByteOrder.nativeOrder());
        for (int i = 0; i < nv; i++) {
            for (int k = 0; k < 3; k++) v.putFloat(in.getShort(at + i * 6 + k * 2) / 16000f);
            for (int k = 0; k < 4; k++) v.put(in.get(at + nv * 6 + i * 4 + k));
            for (int k = 0; k < 4; k++) v.put(in.get(at + nv * (10 + k) + i));
        }
        v.flip();
        at += nv * 14;
        for (int i = 0, n = 0; i < ni; i++) { n += in.getInt(at + i * 4); ix.putInt(n); }
        ix.flip();
        crowd.keep(v, ix); keep(v, ix);
        mesh = gl.mesh(STRIDE, new int[][]{{3, 0, 0}, {4, 2, 12}, {4, 3, 16}});
        gl.upload(mesh, v, nv * STRIDE, ix, ni * 4, false);
    }

    /** Points of the clothed body, for powder to come off: place, bones, share and slot. */
    private float[] skin;
    private void keep(ByteBuffer v, ByteBuffer ix) {
        float[] o = new float[7 * 9000]; int n = 0;
        for (String s : new String[]{"shirt", "shorts", "socks", "boots", "gloves"}) {
            int[] r = parts.get(s); int from = r[3] > 0 ? r[2] : r[0], count = r[3] > 0 ? r[3] : r[1];
            for (int i = 0; i < count && n < 9000; i += 2) {
                int q = ix.getInt((from + i) * 4) * STRIDE, slot = v.get(q + 19);
                for (int k = 0; k < 3; k++) o[n * 7 + k] = v.getFloat(q + k * 4);
                o[n * 7 + 3] = v.get(q + 16); o[n * 7 + 4] = v.get(q + 17); o[n * 7 + 5] = (v.get(q + 18) & 255) / 255f; o[n * 7 + 6] = slot; n++;
            }
        }
        skin = java.util.Arrays.copyOf(o, n * 7);
    }
    /** One of those points, now and before; returns its slot. */
    int point(int any, float[] now, float[] was, float[] a, float[] b) {
        int o = any % (skin.length / 7) * 7, p = (int) skin[o + 3] * 12, q = (int) skin[o + 4] * 12; float x = skin[o], y = skin[o + 1], z = skin[o + 2], w = skin[o + 5];
        for (int i = 0; i < 3; i++) {
            int r = i * 4;
            a[i] = (now[p + r] * x + now[p + r + 1] * y + now[p + r + 2] * z + now[p + r + 3]) * (1 - w) + (now[q + r] * x + now[q + r + 1] * y + now[q + r + 2] * z + now[q + r + 3]) * w;
            b[i] = (was[p + r] * x + was[p + r + 1] * y + was[p + r + 2] * z + was[p + r + 3]) * (1 - w) + (was[q + r] * x + was[q + r + 1] * y + was[q + r + 2] * z + was[q + r + 3]) * w;
        }
        return (int) skin[o + 6];
    }

    private void part(Gl gl, String name, int lod) { int[] r = parts.get(name); if (r[lod * 2 + 1] > 0) gl.draw(mesh, r[lod * 2], r[lod * 2 + 1]); }

    /** Pictures of clothes on their own: 1 kit, 2 boots, 3 gloves. */
    static final String[][] ALONE = {{}, {"shirt", "collar", "shorts"}, {"boots", "sole", "laces"}, {"gloves", "glovetrim"}};

    /** lod 0 close, 1 far. */
    void draw(Gl gl, Look l, int lod, int alone, boolean fists) {
        if (alone > 0) { for (String s : ALONE[alone]) part(gl, s, lod); return; }
        for (String s : ALWAYS) part(gl, s, lod);
        part(gl, "head" + l.face % FACES, lod);
        int h = l.hair % HAIRS;
        part(gl, "hair" + h, lod);
        if (h == 9) { part(gl, "hat", lod); part(gl, "brim", lod); }
        if (l.beard) part(gl, "beard", lod);
        if (l.keeper) { part(gl, "gloves", lod); part(gl, "glovetrim", lod); } else part(gl, fists ? "fists" : "hands", lod);
    }
}
