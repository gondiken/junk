package wort.game;

import wort.audio.Sound;
import wort.gfx.Painter;

/** Music, sounds, touch ticks, and how keen the rivals are. */
final class ToolScreen extends Screen {
    private final Key back;
    private final Key[] keys = new Key[6];
    private static final String[] CREDITS = {"Sounds: BigSoundBank, Freesound and Kenney (CC0)", "by way of earshot, Leon Lin; sounds-for-focus,",
        "planetabhi (MIT). Harp and guitar notes: tonejs-", "instruments, N. Brosowsky (CC BY 3.0).", "Lettering: Milonga, Impallari Type (OFL)."};

    ToolScreen(App app) {
        super(app);
        back = new Key(140, 0, 168, app.signs, App.BACK);
        back.glaze = Painter.DARK;
        for (int i = 0; i < 6; i++) keys[i] = new Key(270 + i % 3 * 270, 0, 236, app.signs, i < 3 ? App.TUNE + i : App.LEAVES + i - 3);
    }

    private boolean on(int i) {
        return i == 0 ? app.save.music : i == 1 ? app.save.sound : i == 2 ? app.save.buzz : app.save.keen == i - 3;
    }

    @Override
    void update(float dt) {
        float h = app.painter.h;
        back.y = h - app.bottom - 142;
        back.update(dt);
        for (int i = 0; i < 6; i++) {
            Key k = keys[i];
            k.y = h * (i < 3 ? .26f : .47f);
            k.glaze = on(i) ? Painter.MINE : Painter.STONE;
            k.quiet = !on(i);
            k.update(dt);
        }
    }

    @Override
    void down(float x, float y) {
        if (back.over(x, y)) back.held = true;
        for (Key k : keys) if (k.over(x, y)) k.held = true;
        app.sound.play(Sound.TAP, .5f, 0);
    }

    @Override
    void move(float x, float y) {
        if (back.held && !back.over(x, y)) back.held = false;
        for (Key k : keys) if (k.held && !k.over(x, y)) k.held = false;
    }

    @Override
    void up(float x, float y) {
        if (back.held) back();
        for (int i = 0; i < 6; i++) if (keys[i].held) {
            if (i == 0) app.sound.music = app.save.music = !app.save.music;
            if (i == 1) app.sound.effects = app.save.sound = !app.save.sound;
            if (i == 2) app.save.buzz = !app.save.buzz;
            if (i > 2) app.save.keen = i - 3;
            app.tick(.5f);
            app.store();
        }
        cancel();
    }

    @Override
    void cancel() {
        back.held = false;
        for (Key k : keys) k.held = false;
    }

    @Override
    void back() {
        app.go(new HomeScreen(app));
    }

    @Override
    void draw(Painter p) {
        p.table(0x58626e, 0, p.h, 0);
        app.wear();
        for (Key k : keys) k.draw(p);
        for (int i = 0; i < CREDITS.length; i++) p.text(CREDITS[i], 540, p.h * .64f + i * 52, 38, .5f, App.INK, .75f, .2f);
        back.draw(p);
    }
}
