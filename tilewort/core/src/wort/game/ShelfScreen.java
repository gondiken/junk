package wort.game;

import wort.audio.Sound;
import wort.gfx.Painter;
import wort.gfx.Sheet;
import wort.rules.Garden;
import wort.rules.Plot;

/** Everything earned: flowers, glazes and tiles to wear, seeds to look at. A small garden shows how it looks together. */
final class ShelfScreen extends Screen {
    private static final int[] COUNT = {20, 8, 8, 7}, FIRST = {0, 0, 0, 1};
    private final Key back;
    private final BoardView sample;
    private Demo demo;
    private float scale, y0;
    private int heldKind = -1, heldItem;
    private float shiver;

    ShelfScreen(App app) {
        super(app);
        back = new Key(140, 0, 168, app.signs, App.BACK);
        back.glaze = Painter.DARK;
        Plot p = new Plot("-a.aa.", "--a.aa-", "-..aa.");
        sample = new BoardView(new Garden(p));
        sample.sow();
    }

    /** Rows: flowers in three, glazes, tiles, seeds. */
    private float itemX(int kind, int i) {
        if (kind != 0) return 540 + (i - (COUNT[kind] - 1) / 2f) * scale;
        int r = i < 7 ? 0 : i < 13 ? 1 : 2, c = i - (r == 0 ? 0 : r == 1 ? 7 : 13), n = r == 1 ? 6 : 7;
        return 540 + (c - (n - 1) / 2f) * scale;
    }

    private float itemY(int kind, int i) {
        if (kind == 0) return y0 + (i < 7 ? 0 : i < 13 ? 1 : 2) * scale * .866f;
        return y0 + (2.93f + (kind - 1) * 1.18f) * scale;
    }

    @Override
    void update(float dt) {
        Painter p = app.painter;
        back.y = p.h - app.bottom - 142;
        back.update(dt);
        shiver = Math.max(0, shiver - dt * 3);
        float room = back.y - 100 - app.top - 40;
        scale = Math.min(131, room * .60f / 5.8f);
        y0 = back.y - 150 - 5.75f * scale;
        sample.fit(540, (app.top + 20 + y0 - scale * .7f) / 2, 1000, y0 - scale * .7f - app.top - 20, 190);
        sample.update(dt);
        if (demo != null) demo.update(dt);
    }

    @Override
    void down(float x, float y) {
        if (back.over(x, y)) back.held = true;
        for (int k = 0; k < 4; k++) for (int i = 0; i < COUNT[k]; i++) {
            float dx = x - itemX(k, i), dy = y - itemY(k, i);
            if (dx * dx + dy * dy < scale * scale * .28f) {
                heldKind = k;
                heldItem = i;
            }
        }
        if (back.held || heldKind >= 0) app.sound.play(Sound.TAP, .5f, 0);
    }

    @Override
    void move(float x, float y) {
        if (back.held && !back.over(x, y)) back.held = false;
    }

    @Override
    void up(float x, float y) {
        if (back.held) back();
        else if (heldKind >= 0) {
            int item = heldItem + FIRST[heldKind];
            if (!app.owns(heldKind, item)) shiver = 1;
            else {
                demo = heldKind == Journey.SEED ? new Demo(app, item, 0, "frostcup") : null;
                if (heldKind == Journey.FLOWER && app.save.flower != item) {
                    app.save.flower = item;
                    sample.sow();
                }
                if (heldKind == Journey.GLAZE) app.save.glaze = item;
                if (heldKind == Journey.TILE) app.save.tile = item;
                app.wear();
                app.store();
                app.sound.play(Sound.LIFT, .6f, 0);
                app.tick(.3f);
            }
        }
        lastKind = heldKind;
        lastItem = heldItem;
        back.held = false;
        heldKind = -1;
    }

    private int lastKind = -1, lastItem;

    @Override
    void cancel() {
        back.held = false;
        heldKind = -1;
    }

    @Override
    void back() {
        app.go(new HomeScreen(app));
    }

    @Override
    void draw(Painter p) {
        p.table(0x7c8478, 0, p.h, 0);
        p.mortar(0xd2c7b0);
        app.wear();
        if (demo != null) demo.draw(p, 540, (app.top + 20 + y0 - scale * .7f) / 2, 175);
        else {
            sample.draw(p);
            sample.drawPlants(p, new Sheet[]{app.mine(), app.mine()}, app.seeds);
        }
        for (int k = 0; k < 4; k++) for (int i = 0; i < COUNT[k]; i++) p.bed(itemX(k, i), itemY(k, i), scale);
        for (int k = 0; k < 4; k++) for (int i = 0; i < COUNT[k]; i++) {
            int item = i + FIRST[k];
            boolean own = app.owns(k, item), worn = worn(k, item);
            float x = itemX(k, i) + (lastKind == k && lastItem == i ? (float) Math.sin(shiver * 25) * shiver * 6 : 0), y = itemY(k, i);
            int g = own ? k == Journey.FLOWER ? worn ? Painter.MINE : Painter.DARK : App.itemGlaze(k, item) : Painter.STONE;
            p.tile(x, y, scale, g, g, 1, 1, 0, k * 31 + i * 7, worn, (own ? 0 : .42f) + (heldKind == k && heldItem == i ? .3f : 0), false);
        }
        for (int k = 0; k < 4; k += 3) for (int i = 0; i < COUNT[k]; i++) {
            int item = i + FIRST[k];
            if (app.owns(k, item)) app.item(p, k, item, itemX(k, i), itemY(k, i), scale * .8f, 1);
            else p.motif(k == 0 ? app.blooms : app.seeds, k == 0 ? item : item - 1, itemX(k, i), itemY(k, i), scale * .74f, scale * .74f, 0, 1, .55f, 0, .22f, .21f, .20f);
        }
        back.draw(p);
    }

    private boolean worn(int kind, int item) {
        return kind == Journey.FLOWER ? app.save.flower == item : kind == Journey.GLAZE ? app.save.glaze == item
            : kind == Journey.TILE && app.save.tile == item;
    }
}
