package penny.desktop;

import penny.game.App;
import penny.game.Platform;

/** The game without a phone around it. */
final class Desk implements Platform {
    String saved;
    App app;

    App open(int w, int h) {
        app = new App(this, new Files());
        app.resized(w, h);
        app.insets(h * .03f, h * .012f);
        app.created(new DesktopGl());
        app.resized(w, h);
        return app;
    }

    void run(float seconds) {
        DesktopGl.quiet = true;
        for (int i = 0; i < Math.round(seconds * 60); i++) app.frame(1 / 60f);
        DesktopGl.quiet = false;
    }

    void tap(float x, float y) {
        app.touch(App.DOWN, 1, x, y);
        app.frame(1 / 60f);
        app.touch(App.UP, 1, x, y);
        app.frame(1 / 60f);
    }

    @Override
    public String load() {
        return saved;
    }

    @Override
    public void save(String text) {
        saved = text;
    }

    @Override
    public void tick(float strength) { }

    @Override
    public void exit() { }
}
