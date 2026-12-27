package heist.game;

import heist.gfx.*;

/** Draws the picture of the app: a suitcase going through the scanner, with somebody in it. */
public final class IconPeek {
    public static void main(Gl gl, final Files f, int size) {
        Kit kit = new Kit(f); Stage s = new Stage(kit); Xray r = new Xray(gl); r.size(size, size, 1); r.yaw = .16f; r.zoom = size / 2.36f; r.cx = 0; r.cy = .60f; r.grey = 0; for (int i = 0; i < 40; i++) { r.begin(); s.icon(r, .04f); } r.end();
    }
}
