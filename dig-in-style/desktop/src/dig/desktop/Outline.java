package dig.desktop;

import dig.sim.Shape;

/** Prints half the width of every kind of bottle at every row, for the art scripts. */
public final class Outline {
    public static void main(String[] a) {
        for (int k = 0; k < Shape.KINDS; k++) {
            StringBuilder b = new StringBuilder();
            for (float f : Shape.half(k)) b.append(f).append(' ');
            System.out.println(b);
        }
    }
}
