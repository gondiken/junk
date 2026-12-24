package wort.gfx;

/** A pair of pictures with several motifs in equal cells: their paint, and their surface with the order of growth. */
public final class Sheet {
    final int paint, slope, columns, rows;
    private final Gl gl;

    public Sheet(Gl gl, Assets assets, String name, int columns, int rows) {
        this.gl = gl;
        paint = gl.texture(assets.picture(name + ".paint.png"), false);
        slope = gl.texture(assets.picture(name + ".clay.png"), false);
        this.columns = columns;
        this.rows = rows;
    }

    public void delete() {
        gl.delete(paint);
        gl.delete(slope);
    }
}
