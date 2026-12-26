package gh.desktop;

import gh.gfx.*;
import java.lang.reflect.*;
import java.nio.file.*;

/** Writes every shader to a folder, for a strict compiler to look at: Dump folder */
public final class Dump {
    public static void main(final String[] a) throws Exception {
        final int[] n = {0};
        Gl g = (Gl) Proxy.newProxyInstance(Dump.class.getClassLoader(), new Class<?>[]{Gl.class}, new InvocationHandler() {
            public Object invoke(Object o, Method m, Object[] q) throws Exception {
                if (m.getName().equals("program")) {
                    Files.write(Paths.get(a[0], n[0] + ".vert"), ((String) q[0]).getBytes("UTF-8"));
                    Files.write(Paths.get(a[0], n[0]++ + ".frag"), ((String) q[1]).getBytes("UTF-8"));
                }
                return m.getReturnType() == int.class ? (Object) 1 : null;
            }
        });
        new Shaders(g);
    }
}
