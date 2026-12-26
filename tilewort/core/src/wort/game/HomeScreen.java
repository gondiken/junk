package wort.game;

import wort.audio.Sound;
import wort.gfx.Painter;

/** The map: eight gardens one below the other, each with its keeper and five matches. */
final class HomeScreen extends Screen {
    private static final float TALL = 900, HEAD = 560;
    /** Places of the five matches, for a keeper on the left. */
    private static final float[][] AT = {{612, 205}, {812, 205}, {512, 378}, {712, 378}, {912, 378}};
    private static final String[] NAMES = {"Coach", "Puzzles", "2 players", "My things", "Settings"};
    private final Key[] dock;
    private float scroll, speed, startScroll, startY, startX, lastY;
    private boolean held, slid;
    /** The tiny first gardens stand in a row under the name. */
    private static final float YOUNG = 530;
    private int pressed = -1, young = -1;
    private float sink;
    private final Journey.Match ahead;

    HomeScreen(App app) {
        super(app);
        int g = app.save.garden;
        ahead = app.ahead(g);
        if (ahead != null) g = ahead.garden;
        app.save.garden = g;
        app.sound.place(g);
        dock = new Key[]{new Key(124, 0, 164, app.coach, App.BEE), new Key(332, 0, 164, app.signs, App.PUZZLE), new Key(540, 0, 164, app.signs, App.TWO),
            new Key(748, 0, 164, app.signs, App.SHELF), new Key(956, 0, 164, app.signs, App.TOOLS)};
        for (Key k : dock) k.glaze = Painter.DARK;
        scroll = clamp(g == 0 ? 0 : HEAD + g * TALL - (app.painter.h - TALL - 200) / 2);
    }

    private float clamp(float s) {
        return Math.max(0, Math.min(HEAD + app.journey.gardens.size() * TALL + 260 - app.painter.h, s));
    }

    private float youngX(int i) {
        return 540 + (i - (app.journey.sprouts.size() - 1) / 2f) * 142;
    }

    private float matchX(int m) {
        float x = AT[m % 5][0];
        return m / 5 % 2 == 0 ? x : 1080 - x;
    }

    private float matchY(int m) {
        return HEAD + m / 5 * TALL + AT[m % 5][1] + 90;
    }

    @Override
    void update(float dt) {
        for (Key k : dock) {
            k.y = app.painter.h - app.bottom - 144;
            k.update(dt);
        }
        sink += ((pressed >= 0 ? 1 : 0) - sink) * Math.min(1, dt * 22);
        if (!held) {
            scroll += speed * dt;
            speed *= (float) Math.exp(-dt * 2.6f);
            float c = clamp(scroll);
            if (c != scroll) {
                scroll += (c - scroll) * Math.min(1, dt * 12);
                speed *= .8f;
                if (Math.abs(c - scroll) < .5f) scroll = c;
            }
        }
    }

    @Override
    void down(float x, float y) {
        startX = x;
        startY = lastY = y;
        startScroll = scroll;
        slid = Math.abs(speed) > 200;
        speed = 0;
        for (Key k : dock) if (k.over(x, y)) {
            k.held = true;
            app.sound.play(Sound.TAP, .5f, 0);
            return;
        }
        held = true;
        if (slid) return;
        for (Journey.Match m : app.journey.matches) {
            float dx = x - matchX(m.index), dy = y + scroll - matchY(m.index);
            if (dx * dx + dy * dy < 100 * 100 && app.open(m.garden)) pressed = m.index;
        }
        for (int i = 0; i < app.journey.sprouts.size(); i++) {
            float dx = x - youngX(i), dy = y + scroll - YOUNG;
            if (dx * dx + dy * dy < 72 * 72) young = i;
        }
        if (pressed >= 0 || young >= 0) app.sound.play(Sound.TAP, .5f, 0);
    }

    @Override
    void move(float x, float y) {
        for (Key k : dock) if (k.held) {
            if (!k.over(x, y)) k.held = false;
            return;
        }
        if (!held) return;
        if (!slid && Math.abs(y - startY) > 26) {
            slid = true;
            pressed = young = -1;
            startScroll = scroll;
            startY = y;
        }
        if (slid) {
            scroll = startScroll + startY - y;
            float c = clamp(scroll);
            scroll = c + (scroll - c) * .4f;
            speed = speed * .6f + (lastY - y) * 60 * .4f;
        }
        lastY = y;
    }

    @Override
    void up(float x, float y) {
        for (int i = 0; i < dock.length; i++) if (dock[i].held) {
            dock[i].held = false;
            if (i == 0) app.go(new CoachScreen(app));
            if (i == 1) app.go(new PuzzleScreen(app));
            if (i == 2) app.go(new GateScreen(app, app.journey.gardens.get(app.save.garden).matches[2], true));
            if (i == 3) app.go(new ShelfScreen(app));
            if (i == 4) app.go(new ToolScreen(app));
        }
        if (young >= 0 && !slid) app.go(new MatchScreen(app, app.journey.sprouts.get(young), 0, 0, ""));
        else if (pressed >= 0 && !slid) {
            Journey.Match m = app.journey.matches.get(pressed);
            app.save.garden = m.garden;
            app.go(app.toward(m));
        }
        held = false;
        pressed = young = -1;
        if (Math.abs(speed) < 60) speed = 0;
    }

    @Override
    void cancel() {
        held = false;
        pressed = young = -1;
        for (Key k : dock) k.held = false;
    }

    @Override
    void back() {
        app.store();
        app.platform.exit();
    }

    @Override
    void draw(Painter p) {
        int n = app.journey.gardens.size();
        for (int g = 0; g < n; g++) {
            float y0 = g == 0 ? -400 : HEAD + g * TALL - scroll, y1 = HEAD + (g + 1) * TALL - scroll + (g == n - 1 ? 700 : 0);
            if (y1 < 0 || y0 > p.h) continue;
            p.table(app.journey.gardens.get(g).table, Math.max(y0, -50), Math.min(y1, p.h + 50), scroll);
        }
        if (scroll < HEAD) {
            float y = 330 + app.top * .6f - scroll;
            p.text("Garden Rivals", 546, y + 10, 156, .5f, 0x1c1612, .35f, 0);
            p.text("Garden Rivals", 540, y, 156, .5f, 0xffe9b8, 1, 1.6f);
        }
        if (scroll < HEAD + 200) young(p);
        for (int g = 0; g < n; g++) {
            float y0 = HEAD + g * TALL - scroll;
            if (y0 > p.h + 200 || y0 + TALL < -200) continue;
            garden(p, g, y0);
        }
        float dockY = app.painter.h - app.bottom - 138;
        // A ledge of dark clay for the other pages, with its shadow on the gardens.
        p.soft(540, dockY - 108, 1300, 70, 0x000000, .55f);
        p.table(0x3a302b, dockY - 112, p.h, 0);
        app.wear();
        for (int i = 0; i < dock.length; i++) {
            dock[i].draw(p, dock[i].sheet, dock[i].sign, i == 0 ? .84f : .60f);
            p.print(NAMES[i], dock[i].x, dock[i].y + 126, 38, .5f, App.INK, 1);
        }
    }

    private void young(Painter p) {
        int n = app.journey.sprouts.size();
        float y = YOUNG - scroll;
        p.mortar(app.journey.gardens.get(0).mortar);
        app.rival(app.journey.gardens.get(0));
        for (int i = 0; i < n; i++) p.bed(youngX(i), y, 142);
        for (int i = 0; i < n; i++) {
            boolean won = (app.save.sprouts >> i & 1) != 0;
            int glaze = won ? Painter.MINE : Painter.BARE;
            p.tile(youngX(i), y, 142, glaze, glaze, 1, 1, 0, i + 5, false, young == i ? .3f : 0, false);
        }
        for (int i = 0; i < n; i++) {
            boolean won = (app.save.sprouts >> i & 1) != 0;
            // One petal ring more for each garden along the row.
            BoardView.plant(p, app.mine(), youngX(i), y, 142 * .92f, i, Math.min(4, 1 + i * .75f), won ? 1 : .8f);
        }
    }

    private void garden(Painter p, int g, float y0) {
        Journey.Garden it = app.journey.gardens.get(g);
        boolean open = app.open(g);
        app.rival(it);
        p.mortar(it.mortar);
        // A frieze of small tiles between two gardens.
        if (g > 0) {
            float s = 98;
            for (int i = -1; i < 12; i++) p.bed(i * s + s * .5f, y0, s);
            for (int i = -1; i < 12; i++) {
                int glaze = !open ? Painter.STONE : i % 2 == 0 ? Painter.BARE : Painter.THEIRS;
                p.tile(i * s + s * .5f, y0, s, glaze, glaze, 1, 1, 0, i + 90 + g * 13, false, open ? 0 : .3f, false);
            }
            if (open) for (int i = -1; i < 12; i++) if (i % 2 != 0) p.motif(app.blooms, Journey.sign(it.flower), i * s + s * .5f, y0, s * .72f, i, 1, 1, .5f);
        }
        float kx = g % 2 == 0 ? 226 : 854, ky = y0 + 376;
        int won = 0;
        for (Journey.Match m : it.matches) if (app.save.won(m.index)) won++;
        p.soft(kx + 8, ky + 18, 250, 240, 0x000000, .45f);
        p.bed(kx, ky, 360);
        int face = open ? Painter.THEIRS : Painter.STONE;
        p.tile(kx, ky, 360, face, face, 1, 1, 0, g * 5 + 3, won == 5, open ? 0 : .35f, false);
        float l = open ? 1 : .34f;
        p.motif(app.gardeners, g, kx, ky + 4, 290, 290, 0, 1, 1, open ? .5f : .1f, l, l, l);
        p.text(it.name, 540, y0 + 720, 92, .5f, App.INK, open ? 1 : .45f, .8f);
        for (Journey.Match m : it.matches) p.bed(matchX(m.index), matchY(m.index) - scroll, 200);
        for (Journey.Match m : it.matches) {
            float x = matchX(m.index), y = matchY(m.index) - scroll, s = 200 * (pressed == m.index ? 1 - .05f * sink : 1);
            boolean w = app.save.won(m.index);
            int glaze = w ? Painter.MINE : open ? Painter.BARE : Painter.STONE;
            if (m == ahead) p.soft(x, y, 190, 180, 0xffd27a, .55f + .15f * (float) Math.sin(age * 3));
            p.tile(x, y, s, glaze, glaze, 1, 1, 0, m.index + 20, m == ahead, (pressed == m.index ? .4f * sink : 0) + (open ? 0 : .35f), false);
        }
        for (Journey.Match m : it.matches) {
            float x = matchX(m.index), y = matchY(m.index) - scroll;
            boolean w = app.save.won(m.index);
            if (w) p.motif(app.blooms, app.save.flower, x, y, 186, m.index, 1, 1, .5f);
            else if (open) {
                boolean beat = m == ahead;
                if (beat) p.print("Play", x, y + 80, 40, .5f, App.DARK_INK, 1);
                float s = 104 * (beat ? 1 + .09f * (float) Math.sin(age * 3) : 1);
                if (m.kind == Journey.FLOWER || m.kind == Journey.SEED) app.item(p, m.kind, m.item, x, y, s * 1.12f, 1);
                else {
                    int gl = App.itemGlaze(m.kind, m.item);
                    p.tile(x, y, s, gl, gl, 1, 1, 0, m.index, false, 0, false);
                }
            }
        }
    }
}
