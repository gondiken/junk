package hoop.desktop;

import hoop.gfx.*;

/** Prints all letters, to look for faults in their outlines: Alphabet out.jpg. */
public final class Alphabet {
    public static void main(String[] a) {
        Desk.files();
        DesktopGl gl = new DesktopGl(1600, 900);
        Paper p = new Paper(gl);
        Letters.load();
        p.size(1600, 900);
        p.begin(0xF9F0DC);
        String[] rows = {"ABCDEFGHIJKLM", "NOPQRSTUVWXYZ", "abcdefghijklmn", "opqrstuvwxyz", "0123456789 .,:!?'+-"};
        for (int f = 0; f < 2; f++) for (int i = 0; i < 5; i++) Letters.write(p, f, rows[i], 30, 60 + (f * 5 + i) * 88, 48, 0, 0x241A32, 0);
        p.flush();
        Desk.save(gl.image(), a[0]);
    }
}
