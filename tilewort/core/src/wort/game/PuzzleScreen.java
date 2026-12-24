package wort.game;

import wort.audio.Sound;
import wort.gfx.Painter;

/** All puzzles as one wall of tiles; a solved one is in bloom. */
final class PuzzleScreen extends Screen {
    private final Key back;
    private int pressed = -1;
    private float scale, x0, y0;

    PuzzleScreen(App app) {
        super(app);
        back = new Key(140, 0, 168, app.signs, App.BACK);
        back.glaze = Painter.DARK;
    }

    private float tileX(int i) {
        int r = row(i), c = column(i);
        return x0 + (c + (r % 2) * .5f) * scale;
    }

    private float tileY(int i) {
        return y0 + row(i) * scale * .866f;
    }

    // Rows of six and five in turn.
    private static int row(int i) {
        int pair = i / 11, rest = i % 11;
        return pair * 2 + (rest < 6 ? 0 : 1);
    }

    private static int column(int i) {
        int rest = i % 11;
        return rest < 6 ? rest : rest - 6;
    }

    @Override
    void update(float dt) {
        Painter p = app.painter;
        back.y = p.h - app.bottom - 142;
        back.update(dt);
        int rows = row(app.journey.puzzles.size() - 1) + 1;
        float room = back.y - 130 - app.top - 230;
        scale = Math.min(168, room / ((rows - 1) * .866f + 1.1f));
        x0 = 540 - 2.5f * scale;
        y0 = app.top + 230 + room / 2 - (rows - 1) * .866f * scale / 2;
    }

    @Override
    void down(float x, float y) {
        if (back.over(x, y)) back.held = true;
        for (int i = 0; i < app.journey.puzzles.size(); i++) {
            float dx = x - tileX(i), dy = y - tileY(i);
            if (dx * dx + dy * dy < scale * scale * .27f) pressed = i;
        }
        if (back.held || pressed >= 0) app.sound.play(Sound.TAP, .5f, 0);
    }

    @Override
    void move(float x, float y) {
        if (back.held && !back.over(x, y)) back.held = false;
        if (pressed >= 0) {
            float dx = x - tileX(pressed), dy = y - tileY(pressed);
            if (dx * dx + dy * dy > scale * scale * .5f) pressed = -1;
        }
    }

    @Override
    void up(float x, float y) {
        if (back.held) back();
        else if (pressed >= 0) app.go(MatchScreen.puzzle(app, pressed));
        cancel();
    }

    @Override
    void cancel() {
        back.held = false;
        pressed = -1;
    }

    @Override
    void back() {
        app.go(new HomeScreen(app));
    }

    @Override
    void draw(Painter p) {
        p.table(0x6e6258, 0, p.h, 0);
        p.mortar(0x3a302a);
        int n = app.journey.puzzles.size(), next = 0;
        while (next < n && app.save.solved(next)) next++;
        p.soft(540, app.top + 130, 200, 160, 0x000000, .3f);
        p.motif(app.signs, App.PUZZLE, 540, app.top + 118, 190, 0, 1, 1, .6f);
        for (int i = 0; i < n; i++) p.bed(tileX(i), tileY(i), scale);
        for (int i = 0; i < n; i++) {
            int g = app.save.solved(i) ? Painter.MINE : Painter.BARE;
            p.tile(tileX(i), tileY(i), scale * (pressed == i ? .95f : 1), g, g, 1, 1, 0, i * 3, i == next, pressed == i ? .4f : 0, false);
        }
        for (int i = 0; i < n; i++) if (app.save.solved(i)) p.motif(app.blooms, app.save.flower, tileX(i), tileY(i), scale * .92f, i, 1, 1, .5f);
        for (int i = 0; i < n; i++) if (!app.save.solved(i)) p.text(Integer.toString(i + 1), tileX(i), tileY(i) + scale * .14f, scale * .42f, .5f, 0x5c4630, .85f, .3f);
        back.draw(p);
    }
}
