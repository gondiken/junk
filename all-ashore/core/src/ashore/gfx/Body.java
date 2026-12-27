package ashore.gfx;

/** A thing ready to be drawn: its plain shape, the places of its strokes and its edges. Numbers stay here until the graphics are up, so a lost screen can be filled again. */
public final class Body {
    static final int[] VERT = {3, 3, 1}, VERT_B = {3, 3, 1, 1, 3}, STROKE = {3, 3, 3, 4}, STROKE_B = {3, 3, 3, 4, 1, 3}, EDGE = {3, 3, 3, 3, 1}, EDGE_B = {3, 3, 3, 3, 1, 1, 3};
    public final boolean bones;
    public float[] verts, strokes, edges; public short[] tris;
    public int nTris, nStrokes, nEdges;
    /** Middle and reach, to leave out what is not in view. */
    public float cx, cy, cz, reach;
    /** Usual width of a stroke in metres. */
    public float width = .12f;
    private int vb = -1, ib = -1, sb = -1, eb = -1; private Gl owner; private boolean fresh;

    public Body(boolean bones) { this.bones = bones; }

    void ready(Gl g) {
        if (owner != g) { owner = g; vb = g.buffer(verts, verts.length, bones); ib = g.places(tris, tris.length); sb = g.buffer(strokes, strokes.length, bones); eb = g.buffer(edges, edges.length, false); fresh = false; }
        else if (fresh) { g.update(vb, verts, verts.length); g.update(sb, strokes, strokes.length); fresh = false; }
    }
    /** The numbers have been changed and must be sent again. */
    public void changed() { fresh = true; }
    public void free(Gl g) { if (owner == g && g != null) { g.delete(vb); g.delete(ib); g.delete(sb); g.delete(eb); } owner = null; }

    void wash(Gl g) { g.bind(vb, bones ? VERT_B : VERT, 0, false); g.triangles(ib, 0, nTris * 3); }
    void strokes(Gl g, int n) { g.bind(sb, bones ? STROKE_B : STROKE, 0, true); g.strips(8, Math.min(n, nStrokes)); }
    void edges(Gl g) { if (nEdges == 0) return; g.bind(eb, bones ? EDGE_B : EDGE, 0, true); g.strips(4, nEdges); }
}
