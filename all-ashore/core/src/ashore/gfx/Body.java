package ashore.gfx;

/** A plain shape ready to be drawn out of sight. Numbers stay here until the graphics are up, so a lost screen can be filled again. */
public final class Body {
    /** Place, way it faces, material; and with bones: which ones, how much of each, and the place on a painted face. */
    static final int[] VERT = {3, 3, 1}, VERT_B = {3, 3, 1, 1, 3, 2}; static final int F = 7, FB = 13;
    public final boolean bones;
    public float[] verts; public short[] tris;
    public int nTris;
    /** Middle and reach, to leave out what is not in view. */
    public float cx, cy, cz, reach;
    /** Fine drawing on the skin: brows, lips, lashes. Width, height, one number each; null for none. */
    public Skin skin;
    public static final class Skin { public int w, h; public byte[] pic; int tex; Gl owner; }
    private int vb = -1, ib = -1; private Gl owner; private int fresh;

    public Body(boolean bones) { this.bones = bones; }

    void ready(Gl g) {
        if (owner != g) { owner = g; vb = g.buffer(verts, verts.length, bones); ib = g.places(tris, tris.length); fresh = 0; }
        else if (fresh > 0) { g.patch(vb, verts, fresh); fresh = 0; }
        if (skin != null && skin.owner != g) { skin.owner = g; skin.tex = g.texture(skin.w, skin.h, 1, skin.pic, true); }
    }
    /** The first n numbers have been changed and must be sent again. */
    public void changed(int n) { fresh = Math.max(fresh, n); }
    public void free(Gl g) { if (owner == g && g != null) { g.delete(vb); g.delete(ib); } owner = null; }

    void wash(Gl g) { g.bind(vb, bones ? VERT_B : VERT, 0, false); g.triangles(ib, 0, nTris * 3); }
}
