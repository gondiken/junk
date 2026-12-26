package wort.game;

import wort.gfx.Painter;

/** One page of the game, in units where the page is 1080 wide. */
abstract class Screen {
    final App app;
    float age;

    Screen(App app) {
        this.app = app;
    }

    void update(float dt) { }
    abstract void draw(Painter p);
    void down(float x, float y) { }
    void move(float x, float y) { }
    void up(float x, float y) { }
    /** The finger was lost to the system: nothing that it held may happen. */
    void cancel() { }
    abstract void back();
}
