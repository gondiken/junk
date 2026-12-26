package wort.gfx;

/** A pair of pictures with several motifs in equal cells: their paint, and their surface with the order of growth. */
public final class Sheet {
    int paint, slope;
    final int columns, rows;
    private final Assets assets;
    private final String name;
    private Gl gl;

    public Sheet(Gl gl, Assets assets, String name, int columns, int rows) {
        this.assets = assets;
        this.name = name;
        this.columns = columns;
        this.rows = rows;
        load(gl);
    }

    /** Loads the pictures, also again when the graphics chip has forgotten everything. */
    public void load(Gl gl) {
        this.gl = gl;
        paint = gl.texture(assets.picture(name + ".paint.png"), false);
        slope = gl.texture(assets.picture(name + ".clay.png"), false);
    }

    public void delete() {
        gl.delete(paint);
        gl.delete(slope);
    }
}
