package kickabout.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.zip.Inflater;

/** The game's name as a picture, drawn over the home screen. */
public final class Logo {
    private final Gl gl;
    private final int prog, uAt, uTex, tex;
    private final int[] mesh;
    /** Width over height. */
    public final float shape;

    public Logo(Gl gl, byte[] file) {
        this.gl = gl;
        int w = (file[0] & 255) << 8 | file[1] & 255, h = (file[2] & 255) << 8 | file[3] & 255;
        shape = w / (float) h;
        byte[] raw = new byte[w * h * 4];
        try {
            Inflater inf = new Inflater();
            inf.setInput(file, 4, file.length - 4);
            int n = 0;
            while (n < raw.length && !inf.finished()) { int k = inf.inflate(raw, n, raw.length - n); if (k == 0) break; n += k; }
            inf.end();
        } catch (java.util.zip.DataFormatException e) { throw new RuntimeException(e); }
        ByteBuffer b = ByteBuffer.allocateDirect(raw.length);
        b.put(raw); b.position(0);
        tex = gl.texture(w, h, 4, b, true, false);
        prog = gl.program(Shaders.LOGO_V, Shaders.LOGO_F, null);
        uAt = gl.uniform(prog, "uAt"); uTex = gl.uniform(prog, "uTex");
        mesh = gl.mesh(8, new int[][]{{2, 0, 0}});
        ByteBuffer v = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()), i = ByteBuffer.allocateDirect(24).order(ByteOrder.nativeOrder());
        for (float f : new float[]{0, 0, 1, 0, 1, 1, 0, 1}) v.putFloat(f);
        for (int k : new int[]{0, 1, 2, 0, 2, 3}) i.putInt(k);
        v.position(0); i.position(0);
        gl.upload(mesh, v, 32, i, 24, false);
    }

    /** Left, top and width on a screen of sw by sh. */
    public void draw(float x, float y, float w, float sw, float sh) {
        gl.use(prog); gl.blend(1); gl.depth(false, false);
        gl.u4f(uAt, x / sw * 2 - 1, 1 - y / sh * 2, w / sw * 2, -w / shape / sh * 2);
        gl.bind(0, tex); gl.u1i(uTex, 0);
        gl.draw(mesh, 0, 6);
        gl.blend(0);
    }
}
