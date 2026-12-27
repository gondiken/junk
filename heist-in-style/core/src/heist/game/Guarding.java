package heist.game;

import heist.gfx.*;

/** The other side: you set the guards, the gang tries to get in. */
final class Guarding {
    Guarding(App app, int n) { }
    void frame(Ui ui, Xray r, Pen p, float dt) { }
    void down(Ui ui, Xray r, int id, float x, float y) { }
    void move(Ui ui, Xray r, int id, float x, float y) { }
    void up(Ui ui, Xray r, int id, float x, float y) { }
    void cancel() { }
}
