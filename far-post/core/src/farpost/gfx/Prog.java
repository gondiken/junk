package farpost.gfx;

import java.util.HashMap;

/** A program for the graphics chip and where its settings are. */
final class Prog {
    final int id;
    private final HashMap<String, Integer> u = new HashMap<String, Integer>();
    private final Gl gl;
    Prog(Gl gl, String v, String f) { this.gl = gl; id = gl.program(v, f); }
    int u(String n) { Integer i = u.get(n); if (i == null) { i = gl.uniform(id, n); u.put(n, i); } return i; }
}
