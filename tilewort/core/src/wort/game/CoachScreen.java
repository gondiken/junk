package wort.game;

import java.util.List;
import wort.audio.Sound;
import wort.gfx.Painter;

/** The coach's page: every lesson, as often as one likes, and the switch for help during matches. */
final class CoachScreen extends Screen {
    private final Key back, help;
    private final List<Lessons.Lesson> all;
    private int pressed = -1;
    private float listY, tall, seedY;

    CoachScreen(App app) {
        super(app);
        all = app.lessons.all;
        back = new Key(140, 0, 168, app.signs, App.BACK);
        back.glaze = Painter.DARK;
        help = new Key(940, 0, 168, app.coach, App.BEE);
    }

    private float x(int i) {
        return all.get(i).seed == 0 ? 540 : 540 + (all.get(i).seed - 4) * 146;
    }

    private float y(int i) {
        return all.get(i).seed == 0 ? listY + i * tall : seedY;
    }

    @Override
    void update(float dt) {
        float h = app.painter.h;
        back.y = help.y = h - app.bottom - 152;
        help.glaze = app.save.coach ? Painter.MINE : Painter.STONE;
        help.quiet = !app.save.coach;
        back.update(dt);
        help.update(dt);
        seedY = back.y - 250;
        float top = app.top + 330;
        tall = Math.min(192, (seedY - 170 - top) / 6);
        listY = top + tall / 2 + Math.max(0, (seedY - 170 - top - tall * 6) / 2);
    }

    @Override
    void down(float x, float y) {
        if (back.over(x, y)) back.held = true;
        if (help.over(x, y)) help.held = true;
        pressed = at(x, y);
        if (back.held || help.held || pressed >= 0) app.sound.play(Sound.TAP, .5f, 0);
    }

    private int at(float x, float y) {
        for (int i = 0; i < all.size(); i++)
            if (all.get(i).seed == 0 ? Math.abs(x - 540) < 470 && Math.abs(y - y(i)) < tall * .47f : Math.abs(x - x(i)) < 72 && Math.abs(y - y(i)) < 78) return i;
        return -1;
    }

    @Override
    void move(float x, float y) {
        if (back.held && !back.over(x, y)) back.held = false;
        if (help.held && !help.over(x, y)) help.held = false;
        if (pressed >= 0 && at(x, y) != pressed) pressed = -1;
    }

    @Override
    void up(float x, float y) {
        if (back.held) back();
        else if (help.held) {
            app.save.coach = !app.save.coach;
            app.tick(.5f);
            app.store();
        } else if (pressed >= 0) app.go(new LessonScreen(app, all.get(pressed), null));
        cancel();
    }

    @Override
    void cancel() {
        back.held = help.held = false;
        pressed = -1;
    }

    @Override
    void back() {
        app.go(new HomeScreen(app));
    }

    @Override
    void draw(Painter p) {
        p.table(0x6b7a4e, 0, p.h, 0);
        app.wear();
        app.note(p, "Play a lesson. Each one takes a minute.", 250, app.top + 70, 1040, app.top + 270, 330, 1000, 52, 1);
        app.bee(p, 160, app.top + 170, 270, false, 0, 1);
        for (int i = 0; i < all.size(); i++) {
            Lessons.Lesson l = all.get(i);
            boolean done = (app.save.learnt >> i & 1) != 0;
            float x = x(i), y = y(i), sink = pressed == i ? 5 : 0;
            if (l.seed == 0) {
                float r = tall * .44f;
                p.soft(x + 6, y + 14, 560, r * 1.35f, 0x000000, .4f);
                p.slab(app.coach, App.SLAB, 70 + sink, y - r + sink, 1010 - sink, y + r - sink, Math.min(50, r * .8f), 1);
                p.print(Integer.toString(i + 1), 150, y + 20, 58, .5f, 0xb0461f, 1);
                p.print(l.name, 214, y + 19, 54, 0, App.DARK_INK, 1);
                if (done) p.motif(app.coach, App.TICK, 930, y, 84, 0, 1, 1, .5f);
            } else {
                p.soft(x + 4, y + 10, 92, 88, 0x000000, .45f);
                p.tile(x, y, 144 - sink, Painter.MINE, Painter.MINE, 1, 1, 0, 60 + l.seed, false, 0, false);
                p.motif(app.seeds, l.seed - 1, x, y, 96, 0, 1, 1, .5f);
                if (done) p.motif(app.coach, App.TICK, x + 44, y + 52, 60, 0, 1, 1, .5f);
            }
        }
        p.print("When to use each special plant", 540, seedY - 104, 46, .5f, App.INK, 1);
        back.draw(p);
        help.draw(p, app.coach, App.BEE, .84f);
        p.print("Help in matches", help.x - 120, help.y - 6, 46, 1, App.INK, 1);
        p.print(app.save.coach ? "On" : "Off", help.x - 120, help.y + 50, 46, 1, app.save.coach ? 0xffe08a : App.INK, 1);
    }
}
