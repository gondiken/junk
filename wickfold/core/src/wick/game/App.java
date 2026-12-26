package wick.game;

import java.util.ArrayList;
import java.util.List;
import wick.audio.Sound;
import wick.gfx.*;
import wick.sim.*;

/** The little theatre: curtain, valley road, puppet box, and the play itself. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int ROAD = 0, PLAY = 1, BOX = 2, BOW = 3;

    private final Platform device;
    private final Sound sound;
    public final Save save = new Save();
    private Art art;
    private Brush brush;
    private Ground ground;
    private Land[] lands;
    private int w = 1, h = 1;
    /** Pixels to a point; 400 points across. */
    private float pt = 1, top, bottom;
    private float time;

    public int at = PLAY;
    public Play play;
    /** 1 shut, 0 open, and where it is going. */
    private float shut = 1, shutTo = 1, hold = 1.7f;
    private int then = -1, thenWhich;
    private boolean title = true;

    private final Object lock = new Object();
    private final float[] queue = new float[4 * 512];
    private int queued;
    private boolean back;

    public App(Platform device, Sound sound) {
        this.device = device;
        this.sound = sound;
        save.read(device.load());
        sound.on = save.sound;
        sound.music = save.music;
    }

    // ---- From the device ---------------------------------------------------------------------------------------------------------

    public void created(Gl gl) {
        if (art == null) art = new Art(device.text("art.txt"));
        if (lands == null) lands = Land.read(device.text("lands.txt"));
        byte[] p = device.picture("art");
        int sheet = gl.texture(Art.WIDE, Art.HIGH, p, true, false);
        p = null;
        int tile = gl.texture(1024, 1024, device.picture("tile"), true, true);
        brush = new Brush(gl, sheet, tile);
        ground = new Ground(gl, brush, tile);
        this.gl = gl;
        brush.size(w, h);
        if (road == null) road = road();
        if (play == null && at == PLAY) {
            if (save.next() == 0) begin(0);
            else at = ROAD;
        }
        if (roadScene == null) {
            roadScene = new Scene(art, road);
            roadTo = roadY = nodeY(Math.min(35, save.next()));
        }
    }

    private Gl gl;

    public void resized(int w, int h) {
        this.w = w;
        this.h = h;
        pt = Math.min(w / 400f, h / 700f);
        if (brush != null) brush.size(w, h);
        if (play != null) play.size(w, h, bar());
    }

    public void insets(float top, float bottom) {
        this.top = top;
        this.bottom = bottom;
        if (play != null) play.size(w, h, bar());
    }

    /** The height of the cloth above the screen. */
    private float bar() { return top + 62 * pt; }

    public void touch(int what, int id, float x, float y) {
        synchronized (lock) {
            // A long queue only means that no frame came: moves can go.
            if (queued >= 512 || queued > 400 && what == MOVE) return;
            queue[queued * 4] = what;
            queue[queued * 4 + 1] = id;
            queue[queued * 4 + 2] = x;
            queue[queued * 4 + 3] = y;
            queued++;
        }
    }

    public void back() { back = true; }
    /** Behind the curtain nothing shows. */
    public boolean covered() { return shut >= 1; }

    private void store() { device.save(save.write()); }

    // ---- Going from place to place --------------------------------------------------------------------------------------------------

    private void go(int where, int which) {
        if (then >= 0) return;
        then = where;
        thenWhich = which;
        shutTo = 1;
        sound.play(Sound.CLOTH, 0.7f, 1, 0);
    }

    private int missed, missedAt = -1;

    public void begin(int which) {
        if (which != missedAt) missed = 0;
        missedAt = which;
        play = new Play(art, lands[which], which, missed, save, sound, device);
        play.size(w, h, bar());
        ended = 0;
        given = -1;
        at = PLAY;
        sound.place(lands[which].region - 1, true);
    }

    private void change() {
        title = false;
        if (then == PLAY) begin(thenWhich);
        else {
            play = null;
            at = then;
            if (at == ROAD) roadTo = roadY = nodeY(Math.min(35, Math.max(0, thenWhich)));
            bowed = 0;
            sound.place(at == BOW ? 0 : at == ROAD ? Math.min(35, Math.max(0, thenWhich)) / 6 : 6, false);
        }
        then = -1;
        hold = 0.10f;
    }

    // ---- One frame --------------------------------------------------------------------------------------------------------------------

    public void frame(float dt) {
        dt = Math.min(dt, 0.1f);
        time += dt;
        int n;
        synchronized (lock) {
            n = queued;
            if (now.length < n * 4) now = new float[n * 4];
            System.arraycopy(queue, 0, now, 0, n * 4);
            queued = 0;
        }
        for (int i = 0; i < n; i++) finger((int) now[i * 4], (int) now[i * 4 + 1], now[i * 4 + 2], now[i * 4 + 3]);
        if (back) {
            back = false;
            if (shut < 0.5f) {
                if (at == PLAY) go(ROAD, play.which);
                else if (at == BOX) go(ROAD, save.next());
                else if (at == BOW) go(ROAD, 35);
                else device.exit();
            }
        }
        // The curtain.
        if (hold > 0 && shut >= 1) {
            hold -= dt;
            if (hold <= 0 && then < 0) {
                shutTo = 0;
                sound.play(Sound.CLOTH, 0.8f, 1, 0);
            }
        }
        if (shutTo > shut) {
            shut = Math.min(1, shut + dt / 0.42f);
            if (shut >= 1 && then >= 0) change();
        } else if (shutTo < shut) shut = Math.max(0, shut - dt / 0.75f);
        else if (shut >= 1 && then >= 0) change();
        gl.clear(0.10f, 0.03f, 0.04f);
        if (at == PLAY) playing(dt);
        else if (at == ROAD) onRoad(dt);
        else if (at == BOW) bows(dt);
        else inBox(dt);
        curtain();
        brush.flush();
    }

    private float[] now = new float[64];

    private void lamp(float x, float y, float dim) {
        int c = Gear.LAMPS[save.worn[Gear.LAMP]];
        // A flame is never quite still.
        float flick = 1 + 0.012f * (float) Math.sin(time * 7.3) + 0.010f * (float) Math.sin(time * 12.7 + 1) + 0.008f * (float) Math.sin(time * 3.1);
        brush.lamp(x, y, Math.max(w, h) * 0.62f, c, flick * dim);
    }

    // ---- The play ------------------------------------------------------------------------------------------------------------------------

    private float ended;
    /** How dark it is, and where the dog's light is. */
    private float nightNow, litX, litY;
    private int given = -1;
    private float dim = 1;

    private void playing(float dt) {
        play.frame(dt, shut < 0.6f && then < 0);
        World v = play.world;
        if (v.over != 0) {
            if (ended == 0) finish();
            ended += dt;
        }
        float want = v.over < 0 ? play.land.night ? 0.9f : 0.62f : play.land.storm && v.over == 0 && v.thunder < 2 ? 0.66f : 1;
        dim += (want - dim) * Math.min(1, dt * 2.5f);
        View q = play.view;
        // In the dark there is only the dog's own light, until it is won: then it is morning.
        nightNow = play.land.night && v.over <= 0 ? shut >= 1 ? 1 : Math.min(1, nightNow + dt) : Math.max(0, nightNow - dt * 0.7f);
        if (nightNow > 0) {
            float lx = q.toX(play.lit().x), ly = q.toY(play.lit().y), e = shut >= 1 ? 1 : Math.min(1, dt * 7);
            litX += (lx - litX) * e;
            litY += (ly - litY) * e;
            float m = nightNow * nightNow * (3 - 2 * nightNow);
            lamp(w * 0.5f + (litX - w * 0.5f) * m, h * 0.46f + (litY - h * 0.46f) * m, dim);
            brush.reach(Math.max(w, h) * 0.62f * (1 - m) + 3.6f * q.s * m, m);
        } else lamp(w * 0.5f, h * 0.46f, dim * (1 + 0.10f * play.warm) + 0.75f * v.flash * v.flash);
        ground.take(play.land);
        ground.band(q, 0, h, play.land.region - 1, play.land.region - 1, time, 1);
        brush.wash = 0;
        play.line(brush, 1);
        play.scene.draw(brush, q, play.warm);
        away();
        if (nightNow > 0) {
            // The theatre itself keeps its light.
            brush.flush();
            lamp(w * 0.5f, h * 0.46f, dim);
            brush.reach(Math.max(w, h) * 0.62f, 0);
        }
        coach(dt);
        hint(dt);
        cloth();
        marks();
        sign("map", 28 * pt, top + 26 * pt, 40 * pt, 1);
        sign("again", w - 28 * pt, top + 26 * pt, 40 * pt, 1);
        if (v.over != 0 && ended > 1.0f) ending();
    }

    private void finish() {
        World v = play.world;
        if (v.over > 0) {
            int was = save.done[play.which], is = !play.land.duel && v.lost > 0 ? 1 : 2;
            if (was == 0) given = play.which;
            save.done[play.which] = Math.max(was, is);
            if (was == 0) {
                // New things are put on at once: that is what they are for.
                int[] p = Gear.PRIZE[play.which];
                if (p[0] != Gear.DOG) save.worn[p[0]] = p[1];
            }
            missed = 0;
            save.seen(play.which);
            for (int i = 0; i < WORDS.length; i++) if (i != STEER && has(i, play.which)) save.learn(i);
            store();
            sound.win(is == 2);
            device.tick(1);
        } else {
            missed++;
            sound.fail();
        }
    }

    private static float pop(float t) { return t <= 0 ? 0 : t >= 1 ? 1 : 1 + (float) (Math.pow(2, -9 * t) * Math.sin((t * 9 - 0.75) * 2.094) * -1) * -1; }

    private void ending() {
        float t = ended - 1.0f;
        boolean won = play.world.over > 0;
        if (won) {
            // The prize comes down on its string, out of focus until it touches the screen.
            float y = h * 0.40f, in = Math.min(1, t / 0.7f), e = 1 - (1 - in) * (1 - in) * (1 - in), py = -120 * pt + (y + 120 * pt) * e;
            if (given >= 0) {
                brush.own = 0.6f;
                brush.piece(art.get("blob"), 330 * pt, 0, 0, 330 * pt, w * 0.5f, py, (int) (110 * e) << 24 | 0xFFF2C4);
                brush.own = 0.2f;
                brush.blur = (1 - e) * 3;
                float swing = 0.10f * (float) Math.sin(t * 2.6) / (1 + t * 0.4f);
                string(w * 0.5f, py - 50 * pt, 0);
                prize(Gear.PRIZE[given][0], Gear.PRIZE[given][1], w * 0.5f, py, 118 * pt, swing, -1, 0);
                brush.blur = 0;
                brush.own = 0;
            }
            float g = Math.min(1, Math.max(0, t - 0.45f) / 0.35f);
            sign("go", w * 0.5f, h - bottom - 92 * pt + (1 - g) * 260 * pt, 112 * pt * (1 + 0.04f * (float) Math.sin(time * 5)), 1);
        } else {
            float g = Math.min(1, t / 0.35f);
            brush.own = 0.5f;
            sign("again", w * 0.5f, h - bottom - 92 * pt + (1 - g) * 260 * pt, 112 * pt * (1 + 0.04f * (float) Math.sin(time * 5)), 1);
            brush.own = 0;
        }
    }

    private void string(float x, float y, float from) {
        Art.Piece r = art.get("rod");
        brush.piece(r, 40 * pt, 0, 0, y - from, x, from, 0xFF6A4A3A);
    }

    /** Something for the neck, hung open as on a peg: the half that shows on an animal, and its other half. */
    private void loop(Art.Piece p, float x, float y, float swing, float s, float mid, int tint) {
        float ax = mid * s * (float) Math.cos(swing), ay = mid * s * (float) Math.sin(swing);
        brush.put(p, x + ax, y + ay, swing, s, -1, tint);
        brush.put(p, x - ax, y - ay, swing, s, 1, tint);
    }

    /** One prize, as big as fits in a square. */
    private void prize(int kind, int item, float x, float y, float s, float swing, int tint, int wash) {
        brush.wash = wash;
        switch (kind) {
            case Gear.DOG:
                String d = Gear.DOGS[item];
                float q = s * 1.35f;
                brush.put(art.get(d + ".jaw"), x - 0.10f * q + 0.13f * q, y + 0.06f * q + 0.045f * q, swing + 0.1f, q, 1, tint);
                brush.put(art.get(d + ".head"), x - 0.10f * q, y + 0.06f * q, swing, q, 1, tint);
                brush.put(art.get(d + ".ear"), x - 0.10f * q, y - 0.045f * q, swing - 0.18f, q, 1, tint);
                break;
            case Gear.NECK:
                if (item > 0) loop(art.get("neck." + (item - 1)), x, y - 0.06f * s, swing, s * 1.45f, item == 11 || item == 9 ? 0.10f : 0.125f, tint);
                break;
            case Gear.WEAR:
                if (item == 1 || item == 7) loop(art.get("wear." + item), x, y - 0.06f * s, swing, s * 1.75f, item == 1 ? 0.075f : 0.06f, tint);
                else if (item > 0) brush.put(art.get("wear." + item), x, y + 0.05f * s * 2.2f, swing, s * 2.2f, 1, tint);
                break;
            case Gear.LAMP:
                brush.put(art.get("lamp.1"), x, y - 0.42f * s * 1.35f, swing, s * 1.35f, 1, tint == -1 ? 0xFF000000 | Gear.LAMPS[item] : tint);
                break;
            default:
                float c = (float) Math.cos(swing) * s, z = (float) Math.sin(swing) * s;
                brush.put(art.get("valance." + item), x + 0.28f * z, y - 0.28f * c, swing, s, 1, tint);
        }
        brush.wash = 0;
    }

    /** A sign on its rod. x and y are its middle, s its width. */
    private void sign(String name, float x, float y, float s, float lit) {
        boolean pressed = pressed(x, y, s);
        float k = s / 1.05f * (pressed ? 0.90f : 1);
        if (s > 60 * pt) brush.piece(art.get("rod"), k * 1.1f, 0, 0, h - y, x, y + 0.25f * k, 0xFF503428);
        brush.piece(art.get("blob"), s * 1.5f, 0, 0, s * 1.4f, x, y, 0x58FFE9BC);
        brush.wash = lit < 1 ? 0xB0281418 : 0;
        brush.put(art.get("sign." + name), x, y, pressed ? 0.05f : 0, k, 1, -1);
        brush.wash = 0;
    }

    private boolean fingerDown;
    private float fingerX, fingerY;
    private boolean pressed(float x, float y, float s) { return fingerDown && Math.abs(fingerX - x) < s * 0.6f && Math.abs(fingerY - y) < s * 0.6f; }

    /** The cloth along the top. */
    private void cloth() {
        Art.Piece p = art.get("valance." + save.worn[Gear.CLOTH]);
        float s = w / 5f, y = bar() - 0.42f * s;
        brush.piece(art.get("blob"), w * 2.4f, 0, 0, 60 * pt, w * 0.5f, bar() + 0.06f * s, 0x90180808);
        if (y > 0) brush.piece(art.get("cloth." + save.worn[Gear.CLOTH]), w * 2, 0, 0, (y + 3) * 2, 0, 0, -1);
        for (int i = 0; i < 5; i++) brush.piece(p, s * 1.004f, 0, 0, s, (i + 0.5f) * s, y, -1);
    }

    private static String headOf(Kind k) { return k.art + ".head"; }

    private int[] slots;
    private World slotsOf;

    /** One mark for every animal: a dim head that lights up when it is home, and drops when it is lost. */
    private void marks() {
        World v = play.world;
        int n = v.flock.size();
        float y = top + 24 * pt;
        if (play.land.duel) n = v.worth - v.gone;
        if (play.land.duel) {
            // Lamps between the two dogs: they fill from both sides; the middle one decides.
            float gap = Math.min(22 * pt, 196 * pt / Math.max(1, n)), x = w * 0.5f - (n - 1) * gap / 2;
            // Whose end is whose.
            for (int i = 0; i < 2; i++) {
                String d = play.dogOf(i);
                float q = 40 * pt, dx = w * 0.5f + (i == 0 ? -1 : 1) * ((n - 1) * gap / 2 + 25 * pt), f = i == 0 ? 1 : -1;
                brush.piece(art.get("blob"), 46 * pt, 0, 0, 44 * pt, dx, y, i == 0 ? 0xB0FF8040 : 0xB05080FF);
                brush.wash = i == 0 ? 0 : Play.RIVAL;
                brush.put(art.get(d + ".jaw"), dx + 0.03f * q * f, y + 0.10f * q, 0.1f * f, q, f, -1);
                brush.put(art.get(d + ".head"), dx - 0.10f * q * f, y + 0.055f * q, 0, q, f, -1);
                brush.put(art.get(d + ".ear"), dx - 0.10f * q * f, y - 0.05f * q, -0.18f * f, q, f, -1);
                brush.wash = 0;
            }
            // The golden one's three lamps are golden.
            int gold = 0;
            for (Beast b : v.flock) if (b.kind.worth > 1 && b.home >= 0) gold = play.land.folds.get(b.home).takes == Land.MINE ? 1 : -1;
            for (int i = 0; i < n; i++) {
                boolean golden = gold > 0 && i < 3 || gold < 0 && i >= n - 3;
                boolean mine = i < v.mine, their = i >= n - v.theirs, mid = n % 2 == 1 && i == n / 2;
                float s = (mid ? 50 : 36) * pt * (mine || their ? 1 : 0.92f);
                if (!mine && !their) brush.piece(art.get("blob"), s * 1.1f, 0, 0, s * 1.2f, x + i * gap, y, 0x60FFE9BC);
                brush.own = mine || their ? 0.8f : 0.15f;
                if (golden) brush.piece(art.get("blob"), s * 1.2f, 0, 0, s * 1.2f, x + i * gap, y, mine ? 0xE0FF5020 : 0xE04070FF);
                brush.wash = golden ? 0xB0FFD020 : mine ? 0x70FF5A30 : their ? 0x903C6CFF : 0;
                brush.put(art.get(mine || their ? "lamp.1" : "lamp.0"), x + i * gap, y - 0.27f * s - (mid ? 2 * pt : 0), 0.05f * (float) Math.sin(time * 2 + i), s, 1, -1);
                brush.own = 0;
                brush.wash = 0;
            }
            return;
        }
        // Those that may be lost hang apart, smaller.
        int spare = n - play.land.need, lost = 0, home = 0;
        float room = 270 * pt, gap = Math.min(26 * pt, room / (n + (spare > 0 ? 0.8f : 0)));
        float x = w * 0.5f - (n - 1 + (spare > 0 ? 0.8f : 0)) * gap / 2;
        if (slots == null || slotsOf != v) {
            slotsOf = v;
            slots = new int[n];
            for (int i = 0; i < n; i++) slots[i] = i;
        }
        // A loss is taken from the spare ones first, so that the row left of them shows what must still come home.
        for (int i = 0; i < play.land.need; i++) if (v.flock.get(slots[i]).lost)
            for (int j = n - 1; j >= play.land.need; j--) if (!v.flock.get(slots[j]).lost) {
                int q = slots[i];
                slots[i] = slots[j];
                slots[j] = q;
                break;
            }
        for (int i = 0; i < n; i++) {
            Beast b = v.flock.get(slots[i]);
            float px = x + i * gap + (i >= play.land.need ? 0.8f * gap : 0), s = Math.min(62 * pt, gap * 2.6f) * (i >= play.land.need ? 0.78f : 1) * (b.kind == Kind.RAM || b.kind == Kind.FURY ? 1.1f : b.kind == Kind.LAMB ? 0.8f : b.kind == Kind.GOOSE ? 1.35f : 1);
            float t = play.mark[slots[i]], drop = 0, a = 1;
            boolean in = b.home >= 0;
            if (in && t < 0.5f) s *= 1 + 0.55f * (float) Math.sin(Math.PI * t / 0.5f);
            if (b.lost) {
                drop = t * t * 180 * pt;
                a = Math.max(0, 1 - t * 1.2f);
            }
            brush.alpha = a;
            brush.own = in ? 0.55f : 0;
            brush.wash = b.kind.wash != 0 ? b.kind.wash : in ? 0 : 0x707A5A58;
            if (!in && !b.lost) brush.piece(art.get("blob"), s * 0.95f, 0, 0, s * 0.8f, px, y, 0x50FFE9BC);
            if (in) {
                brush.wash = b.kind.wash;
                brush.piece(art.get("blob"), s * 1.0f, 0, 0, s * 0.8f, px, y, 0x90FFE6A0);
            }
            brush.put(art.get(headOf(b.kind)), px - 0.10f * s, y + 0.02f * s + drop, b.lost ? t * 3 : 0, s, 1, -1);
            if (b.kind == Kind.BELL) brush.put(art.get("sign.bell"), px - 0.02f * s, y + 0.26f * s + drop, 0, s * 0.42f, 1, -1);
            brush.alpha = 1;
            brush.own = 0;
            brush.wash = 0;
        }
    }

    /** Shows at the edge where home is, and where strays are, when they are out of view. */
    private void away() {
        if (play.world.over != 0) return;
        View q = play.view;
        float x0 = 24 * pt, x1 = w - 24 * pt, y0 = bar() + 34 * pt, y1 = h - bottom - 28 * pt;
        for (int i = 0; i < play.land.folds.size(); i++) {
            Land.Fold f = play.land.folds.get(i);
            if (play.land.duel) continue;
            float x = q.toX(f.mouthX()), y = q.toY(f.mouthY()) - q.s;
            float a = fade(i, !(x > -10 && x < w + 10 && y > bar() - 20 * pt && y < h));
            if (a <= 0) continue;
            float px = Math.max(x0, Math.min(x1, x)), py = Math.max(y0, Math.min(y1, y));
            float s = 46 * pt * (0.6f + 0.4f * a);
            brush.alpha = a;
            brush.piece(art.get("blob"), s * 1.7f, 0, 0, s * 1.7f, px, py, 0x80180808);
            brush.own = 0.5f;
            brush.put(art.get("lamp.1"), px, py - 0.28f * s, 0.08f * (float) Math.sin(time * 2.5), s, 1, f.takes == Land.DARK ? 0xFFE0A070 : -1);
            brush.own = 0;
            brush.alpha = 1;
        }
        int shown = 0;
        float lx = -99, ly = -99;
        for (int i = 0; i < play.world.flock.size(); i++) {
            Beast b = play.world.flock.get(i);
            float x = q.toX(b.x), y = q.toY(b.y);
            float px = Math.max(x0, Math.min(x1, x)), py = Math.max(y0, Math.min(y1, y));
            boolean out = b.free() && shown < 4 && !(x > -8 && x < w + 8 && y > bar() - 10 * pt && y < h + 20 * pt) && Math.hypot(px - lx, py - ly) >= 40 * pt;
            if (out) {
                lx = px;
                ly = py;
                shown++;
            }
            float a = fade(4 + i, out);
            if (a <= 0) continue;
            float s = 44 * pt * (0.6f + 0.4f * a), flip = x < px ? -1 : 1;
            brush.alpha = a;
            brush.piece(art.get("blob"), s * 1.3f, 0, 0, s * 1.3f, px, py, b.held != null ? 0xC0A02010 : 0x90180808);
            brush.wash = b.kind.wash;
            brush.own = nightNow * 0.8f;
            brush.put(art.get(headOf(b.kind)), px - 0.10f * s * flip, py + 0.03f * s, 0, s, flip, -1);
            brush.wash = 0;
            brush.own = 0;
            brush.alpha = 1;
        }
    }

    private final float[] faded = new float[64];

    /** Marks at the edge come and go softly. */
    private float fade(int i, boolean shown) {
        faded[i] = Math.max(0, Math.min(1, faded[i] + (shown ? 0.07f : -0.07f)));
        return faded[i];
    }

    // ---- The hand that shows it once ---------------------------------------------------------------------------------------------------------

    /** What can be new in a valley, and the few words for it. A save keeps them by their place: only add at the end. */
    private static final String[] WORDS = {"GET BEHIND THEM", "TAP GOES ROUND", "GATHER THEM", "MOST SHEEP WINS", "MIND THE EDGE", "MATCH THE FLAGS",
        "CHASE THE WOLF", "TWO DOGS NOW", "LET HIM CHASE YOU", "STAY CLOSE", "GOLD COUNTS THREE",
        "ALL FOLLOW THE BELL", "THUNDER COMES", "ONE HOLDS THE GATE"};
    private static final String[] THEN = {"WALK THEM HOME", "SWIPE GOES STRAIGHT", null, null, null, null, null, null, "THEN STEP ASIDE", null, null, null, "KEEP THEM TOGETHER", null};
    private static final int BEHIND = 0, STEER = 1, GATHER = 2, RIVAL = 3, EDGE = 4, FLAGS = 5, WOLF = 6, PAIR = 7, FURY = 8, NIGHT = 9, GOLD = 10, BELL = 11, STORM = 12, GATE = 13;

    private boolean has(int what, int which) {
        Land l = lands[which];
        switch (what) {
            case BEHIND: return which == 0;
            case STEER: return which > 0;
            case GATHER: return which == 2;
            case RIVAL: return l.duel;
            case EDGE: return l.edge();
            case FLAGS: return !l.duel && l.folds.size() > 1;
            case WOLF: return !l.wolves.isEmpty();
            case PAIR: return !l.duel && l.dogs.size() > 1;
            case NIGHT: return l.night;
            case STORM: return l.storm;
            case GATE: return !l.gates.isEmpty();
            default:
                for (Land.Start s : l.starts) if (s.kind == (what == FURY ? Kind.FURY : what == BELL ? Kind.BELL : Kind.GOLD)) return true;
                return false;
        }
    }

    private float hinting, hintIn;
    private boolean stirred;
    /** What is shown one after the other: the word, and 0 or 1 for its first or second half. */
    private final int[] hints = new int[2 * WORDS.length];
    private int hintCount, hintAt;
    private Play hintOf;

    private void hint(float dt) {
        if (hintOf != play) {
            hintOf = play;
            hinting = hintIn = 0;
            stirred = false;
            hintCount = hintAt = 0;
            // What the valley itself brings goes first, how to steer after it.
            for (int n = 0; n < 2; n++) for (int i = WORDS.length - 1; i >= 0; i--) if (i == STEER == (n == 1) && !save.knows(i) && has(i, play.which))
                for (int k = 0; k < (THEN[i] == null ? 1 : 2); k++) hints[hintCount++] = i * 2 + k;
        }
        if (hintAt >= hintCount) return;
        int now = hints[hintAt];
        if (play.which == 0 && !stirred) for (Beast b : play.world.flock) stirred |= b.fear > 0.35f;
        // Each stays until it can have been read and the dog has been led for a while; the very first until the flock has felt the dog.
        if (shut < 0.3f) hinting += play.touched ? dt : dt * 0.6f;
        if (now == 0 && !stirred) hinting = Math.min(hinting, 3);
        boolean on = play.world.over == 0 && hinting < 3.4f;
        hintIn = Math.max(0, Math.min(1, hintIn + (on ? dt / 0.45f : -dt / 0.3f)));
        if (hintIn <= 0) {
            if (!on && play.world.over == 0) {
                // How to steer is known once it has been read; the rest when the valley is won.
                if (now == STEER * 2 + 1) save.learn(STEER);
                hintAt++;
                hinting = 0;
            }
            return;
        }
        String t = now % 2 == 0 ? WORDS[now / 2] : THEN[now / 2];
        float e = 1 - (1 - hintIn) * (1 - hintIn), s = 21 * pt, all = 0;
        for (int i = 0; i < t.length(); i++) all += step(t.charAt(i));
        // Long ones are written smaller.
        s = Math.min(s, (w - 84 * pt) / all);
        // Above the bottom edge, where neither the fold nor the marks are.
        float y = h - bottom - 31 * pt + (1 - e) * 140 * pt, half = all * s * 0.5f + 26 * pt, x = w * 0.5f - all * s * 0.5f;
        brush.piece(art.get("rod"), 60 * pt, 0, 0, h - y, w * 0.5f - half * 0.6f, y, 0xFF503428);
        brush.piece(art.get("rod"), 60 * pt, 0, 0, h - y, w * 0.5f + half * 0.6f, y, 0xFF503428);
        brush.piece(art.get("blob"), half * 2.5f, 0, 0, 90 * pt, w * 0.5f, y + 5 * pt, 0x60180808);
        brush.piece(art.get("plaque"), half, 0, 0, 140 * pt, w * 0.5f, y, -1);
        brush.own = 0.75f;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c != ' ') brush.put(art.get("letter." + c), x, y + 0.47f * s, 0, s, 1, 0xFFFFF0C0);
            x += step(c) * s;
        }
        brush.own = 0;
    }

    private float step(char c) { return c == ' ' ? 0.45f : art.get("letter." + c).wide + 0.10f; }

    private float coaching;

    private float leaving;
    /** Corners of the way the hand shows, and in the last two the place asked for. */
    private final float[] path = new float[10];
    private int pathN;

    private void along(float t) {
        float all = 0, px = play.dog.x, py = play.dog.y;
        for (int i = 0; i < pathN; i++) {
            all += (float) Math.hypot(path[i * 2] - px, path[i * 2 + 1] - py);
            px = path[i * 2];
            py = path[i * 2 + 1];
        }
        float to = all * t;
        px = play.dog.x;
        py = play.dog.y;
        for (int i = 0; i < pathN; i++) {
            float l = (float) Math.hypot(path[i * 2] - px, path[i * 2 + 1] - py) + 1e-4f, u = Math.min(1, to / l);
            path[8] = px + (path[i * 2] - px) * u;
            path[9] = py + (path[i * 2 + 1] - py) * u;
            if (to <= l) return;
            to -= l;
            px = path[i * 2];
            py = path[i * 2 + 1];
        }
    }

    private void coach(float dt) {
        World v = play.world;
        boolean show = v.over == 0 && shut <= 0 && play.untouched() > (play.which == 0 ? play.touched ? 3.5f : 1.0f : 9) && play.which < 3;
        // Touched, it draws back at once, but does not blink out.
        leaving = show ? 1 : Math.max(0, leaving - dt / 0.22f);
        coaching = leaving > 0 && v.over == 0 ? coaching + (show ? dt : 0) : 0;
        if (coaching == 0) return;
        // From the dog to the far side of the flock from home, then towards home.
        Land.Fold f = play.land.folds.get(0);
        float cx = 0, cy = 0;
        int n = 0;
        for (Beast b : v.flock) if (b.free()) {
            cx += b.x;
            cy += b.y;
            n++;
        }
        if (n == 0) return;
        cx /= n;
        cy /= n;
        float dx = f.mouthX() - cx, dy = f.mouthY() - cy, l = (float) Math.hypot(dx, dy) + 0.01f;
        dx /= l;
        dy /= l;
        float t = coaching % 3.2f / 2.4f;
        float bx = cx - dx * 3.0f, by = cy - dy * 3.0f, ex = cx - dx * 0.4f, ey = cy - dy * 0.4f, x, y;
        // From the wrong side it goes round them, not through.
        float ox = play.dog.x - cx, oy = play.dog.y - cy, across = ox * -dy + oy * dx, side = across < 0 ? -1 : 1;
        boolean round = ox * dx + oy * dy > -1.5f && Math.abs(across) < 6;
        if (!round) pathN = 0;
        else {
            path[0] = cx - dy * side * 3.4f + dx * 0.8f;
            path[1] = cy + dx * side * 3.4f + dy * 0.8f;
            path[2] = cx - dy * side * 2.6f - dx * 2.0f;
            path[3] = cy + dx * side * 2.6f - dy * 2.0f;
            pathN = 2;
        }
        path[pathN * 2] = bx;
        path[pathN * 2 + 1] = by;
        path[pathN * 2 + 2] = ex;
        path[pathN * 2 + 3] = ey;
        pathN += 2;
        along(Math.min(1, t));
        x = path[8];
        y = path[9];
        float a = leaving * Math.min(1, coaching * 3) * (t > 1 ? Math.max(0, 1 - (t - 1) * 5) : Math.min(1, t * 8)), px = play.view.toX(x), py = play.view.toY(y), s = 92 * pt;
        brush.alpha = a;
        brush.own = 0.4f;
        for (int i = 0; i < 9; i++) {
            along(Math.min(1, t) * i / 9f);
            float qx = path[8], qy = path[9], z = 12 * pt;
            brush.piece(art.get("blob"), z * 1.6f, 0, 0, z * 1.6f, play.view.toX(qx), play.view.toY(qy), 0xB0200A08);
            brush.piece(art.get("blob"), z, 0, 0, z, play.view.toX(qx), play.view.toY(qy), 0xFFFFF8DC);
        }
        brush.piece(art.get("rod"), s, 0, 0, h, px + 0.09f * s + 0.02f * s, py + 1.0f * s, 0xFF503428);
        brush.put(art.get("sign.hand"), px + 0.03f * s, py + 0.52f * s, 0, s, 1, -1);
        brush.alpha = 1;
        brush.own = 0;
    }

    // ---- The road -------------------------------------------------------------------------------------------------------------------------------

    private static final int BAND = 17;
    private Land road;
    private Scene roadScene;
    private float roadY, roadTo, roadV;
    private final View far = new View();

    private static float nodeX(int i) { return 6 + 2.9f * (float) Math.sin(i * 1.25 + 0.4); }
    private static float nodeY(int i) { return 6 * BAND - 2.6f - i / 6 * BAND - i % 6 * 2.62f; }

    /** The way through all six countries, bottom to top. */
    private Land road() {
        StringBuilder s = new StringBuilder("land 1 12 " + (6 * BAND + 2) + "\nneed 1\ndog 1 1\npath 1.1");
        s.append(" 6 ").append(6 * BAND + 3);
        for (int i = 0; i < 36; i++) s.append(' ').append(nodeX(i)).append(' ').append(nodeY(i));
        s.append(" 6 -3\n");
        String[] tree = {"oak", "willow", "pine", "cypress", "pine", "bare"};
        for (int i = 0; i < 36; i++) {
            int r = i / 6;
            float x = nodeX(i), y = nodeY(i), far = x < 6 ? 11.12f : 1.0f;
            if (i % 6 < 5) s.append(tree[r]).append(' ').append(far).append(' ').append(y + 0.9f).append('\n');
            if (i % 3 == 1) s.append(r == 2 || r == 5 ? "rock " : r == 1 ? "reed " : "flower ").append(x < 6 ? 0.9f : 11.1f).append(' ').append(y + 1.1f).append('\n');
        }
        float b = 5 * BAND;
        s.append("river 2.0 -1 ").append(4.35f * BAND + 2).append(" 4 ").append(4.35f * BAND + 0.6f).append(" 8 ").append(4.35f * BAND + 1.6f).append(" 13 ").append(4.35f * BAND).append('\n');
        s.append("gorge 1.8 -1 ").append(3.4f * BAND).append(" 5 ").append(3.4f * BAND + 0.9f).append(" 9 ").append(3.4f * BAND - 0.4f).append(" 13 ").append(3.4f * BAND + 0.6f).append('\n');
        s.append("house ").append("2.2 ").append(2 * BAND + 9.4f).append("\nmill 10.4 ").append(2 * BAND + 3.4f).append('\n');
        // Bridges wherever the road meets water or the deep.
        for (int i = 0; i < 35; i++) {
            float ax = nodeX(i), ay = nodeY(i), bx = nodeX(i + 1), by = nodeY(i + 1);
            for (float q : new float[]{4.35f * BAND + 1.2f, 3.4f * BAND + 0.3f}) if (by < q && ay > q) s.append("bridge ").append(ax).append(' ').append(ay).append(' ').append(bx).append(' ').append(by).append(" 1.5\n");
        }
        return Land.read(s.toString())[0];
    }

    private void onRoad(float dt) {
        if (!fingerDown) {
            roadTo += roadV * dt;
            roadV *= (float) Math.exp(-dt * 3.2);
        }
        float s = w / 12.4f, high = h / (s * View.FLAT);
        roadTo = Math.max(high / 2 - bar() / (s * View.FLAT) - 1.7f, Math.min(6 * BAND + 2 - high / 2 + 0.3f, roadTo));
        roadY += (roadTo - roadY) * Math.min(1, dt * 18);
        far.w = w;
        far.h = h;
        far.s = s;
        far.x = 6;
        far.y = roadY;
        lamp(w * 0.5f, h * 0.45f, 1);
        ground.take(road);
        // Each country's dyes run into the next one's.
        for (int i = 0; i < 6; i++) {
            float y0 = (5 - i) * BAND + 1.0f, y1 = y0 + BAND;
            // The seam is a narrow band; the rest is plain.
            strip(y0 + 1.5f, i == 0 ? 200 : y1 - 1.5f, i, i);
            if (i < 5) strip(y0 - 1.5f, y0 + 1.5f, i + 1, i);
            else strip(-50, y0 + 1.5f, i, i);
        }
        roadScene.step(dt);
        roadScene.draw(brush, far, 0);
        int next = Math.min(35, save.next());
        for (int i = 35; i >= 0; i--) {
            float x = far.toX(nodeX(i)), y = far.toY(nodeY(i));
            if (y < -160 * pt || y > h + 160 * pt) continue;
            boolean done = save.done[i] > 0, open = save.open(i), here = i == next && !done;
            float z = 82 * pt * (here ? 1.12f + 0.04f * (float) Math.sin(time * 4) : 1) * (pressed(x, y - 24 * pt, 70 * pt) ? 0.92f : 1);
            // Contests have two poles with a flag in the dogs' colours.
            brush.piece(art.get("blob"), 70 * pt, 0, 0, 40 * pt, x, y + 2 * pt, 0x80180808);
            float up = 52 * pt;
            brush.piece(art.get("rod"), 70 * pt, 0, 0, up + 10 * pt, x - 20 * pt, y - up - 8 * pt, -1);
            brush.put(art.get("rod"), x - 21 * pt, y - up - 6 * pt, -(float) Math.PI / 2, 26 * pt, 1, -1);
            if (i % 6 == 5) {
                String d = Gear.DOGS[i / 6 + 1];
                float q = 96 * pt;
                brush.wash = done || open ? 0 : 0xC8301820;
                brush.put(art.get("banner.theirs"), x - 38 * pt, y - up - 4 * pt, 0.03f * (float) Math.sin(time * 1.6 + i), 44 * pt, 1, -1);
                brush.put(art.get(d + ".jaw"), x + (34 - 0.13f * 96) * pt, y - 14 * pt + 0.045f * q, -0.1f, q, -1, -1);
                brush.put(art.get(d + ".head"), x + 34 * pt, y - 14 * pt, 0, q, -1, -1);
                brush.put(art.get(d + ".ear"), x + 34 * pt, y - 14 * pt - 0.105f * q, 0.18f, q, -1, -1);
                brush.wash = 0;
            }
            if (save.fresh(i)) {
                // New since it was won: it calls.
                float q = z * (2.5f + 0.35f * (float) Math.sin(time * 4 + i));
                brush.own = 0.9f;
                brush.piece(art.get("blob"), q, 0, 0, q, x, y - up * 0.55f, 0xC060F0C8);
                brush.own = 0;
            }
            brush.own = done ? 0.75f : here ? 0.35f : 0;
            if (done || here) brush.piece(art.get("blob"), z * 1.7f, 0, 0, z * 1.7f, x, y - up * 0.55f, (done ? 0x90 : 0x60) << 24 | 0xFFE8A8);
            brush.wash = open ? 0 : 0x90301820;
            brush.put(art.get(save.done[i] == 2 ? "lamp.2" : done ? "lamp.1" : "lamp.0"), x, y - up - 6 * pt, (save.fresh(i) ? 0.26f : 0.06f) * (float) Math.sin(time * (save.fresh(i) ? 3.4 : 1.9) + i * 1.3) + (here ? 0.10f * (float) Math.sin(time * 3.1) : 0), z, 1, -1);
            brush.own = 0;
            brush.wash = 0;
            // What it gives hangs on the other side of the road.
            if (i % 6 != 5) {
                float px = far.toX(nodeX(i) < 6 ? nodeX(i) + 3.0f : nodeX(i) - 3.0f), py = y - 14 * pt;
                brush.piece(art.get("blob"), 64 * pt, 0, 0, 58 * pt, px, py, done ? 0x30180808 : 0x60180808);
                prize(Gear.PRIZE[i][0], Gear.PRIZE[i][1], px, py, 40 * pt, 0.05f * (float) Math.sin(time * 1.5 + i), -1, done ? 0 : open ? 0x50301820 : 0xB4301820);
            }
        }
        if (roadDog == null || roadDogKind != save.worn[Gear.DOG] * 100 + save.worn[Gear.NECK]) {
            roadDog = Play.hound(art, save.worn[Gear.DOG], save.worn[Gear.NECK], 0);
            roadDogKind = save.worn[Gear.DOG] * 100 + save.worn[Gear.NECK];
        }
        float dx = nodeX(next) + (nodeX(next) < 6 ? -1.35f : 1.35f), dy = nodeY(next) + 0.55f;
        roadDog.turnTo(nodeX(next) < 6 ? 1 : -1);
        roadDog.wag = 0.8f;
        roadDog.pant = 0.8f;
        roadDog.step(dx, dy, 0, 0, dt);
        brush.piece(art.get("blob"), 100 * pt, 0, 0, 36 * pt, far.toX(dx), far.toY(dy - 0.07f), 0x80180808);
        roadDog.draw(brush, far.toX(dx), far.toY(dy), dx, dy, far.s * 1.15f);
        cloth();
        for (int i = 0; i < NAME.length(); i++) letter(i, w * 0.5f, top + 36 * pt, Math.min(34 * pt, (w - 36 * pt) / (wide(0, NAME.length()) + 0.45f)), 0, false);
        sign("box", w - 52 * pt, h - bottom - 50 * pt, 76 * pt, 1);
    }

    private Puppet roadDog;
    private int roadDogKind = -1;

    private void strip(float a, float b, int from, int to) {
        float y0 = Math.max(0, far.toY(a)), y1 = Math.min(h, far.toY(b));
        if (y1 <= y0) return;
        // A cut band keeps its place in the change.
        ground.band(far, far.toY(a) < 0 && from == to ? 0 : far.toY(a), far.toY(b) > h && from == to ? h : far.toY(b), from, to, time, 1);
    }

    private static final String NAME = "SHADOWSHEPHERD";
    /** Where its second word begins. */
    private static final int SECOND = 6;

    /** How wide the letters from a to b stand, for letters one high. */
    private float wide(int a, int b) {
        float all = 0;
        for (int k = a; k < b; k++) all += art.get("letter." + NAME.charAt(k)).wide + 0.10f;
        return all - 0.10f;
    }

    /** The middle of a letter, from the middle of its row: both words in one row, or one below the other. */
    private float across(int i, boolean two) {
        float half = art.get("letter." + NAME.charAt(i)).wide * 0.5f, gap = 0.45f;
        if (two) {
            int a = i < SECOND ? 0 : SECOND, b = i < SECOND ? SECOND : NAME.length();
            return wide(a, i) + 0.10f + half - wide(a, b) / 2;
        }
        return wide(0, i) + 0.10f + half + (i < SECOND ? 0 : gap) - (wide(0, NAME.length()) + gap) / 2;
    }

    /** One letter of the name, all of them together centred at x. */
    private void letter(int i, float x, float y, float s, float swing, boolean two) {
        brush.own = 0.5f;
        brush.put(art.get("letter." + NAME.charAt(i)), x + (across(i, two) - art.get("letter." + NAME.charAt(i)).wide * 0.5f) * s, y, swing, s, 1, -1);
        brush.own = 0;
    }

    // ---- The puppet box -----------------------------------------------------------------------------------------------------------------------

    private int shelf;
    private Puppet boxDog, boxSheep;
    private int boxHas = -1;
    private Land stage;

    private void dress() {
        int now = save.worn[Gear.DOG] * 10000 + save.worn[Gear.NECK] * 100 + save.worn[Gear.WEAR];
        if (now == boxHas) return;
        boxHas = now;
        boxDog = Play.hound(art, save.worn[Gear.DOG], save.worn[Gear.NECK], 0);
        boxSheep = new Puppet(art, "sheep", 1, 1, 0.4f);
        boxSheep.turnTo(-1);
        int hat = save.worn[Gear.WEAR];
        if (hat > 0) if (hat == 1 || hat == 7) boxSheep.wearNeck = art.get("wear." + hat); else boxSheep.wearHead = art.get("wear." + hat);
    }

    private float cellX(int i) { return w * 0.5f + (i % 4 - 1.5f) * 94 * pt; }
    private float shelfY() { return Math.min(h * 0.50f, top + 400 * pt); }
    private float cellY(int i) { return shelfY() + 108 * pt + i / 4 * 116 * pt; }
    private float tabX(int i) { return w * 0.5f + (i - 2) * 74 * pt; }

    private void inBox(float dt) {
        dress();
        if (stage == null) stage = Land.read("land 1 24 40\nneed 1\nclover 100 100 1\npath 9 -3 21 12 20 27 21")[0];
        float floor = shelfY() - 86 * pt;
        far.w = w;
        far.h = h;
        far.s = 112 * pt;
        far.x = 11.9f;
        far.y = 20 + (h * 0.5f - floor) / (far.s * View.FLAT);
        lamp(w * 0.5f, floor - 80 * pt, 1);
        ground.take(stage);
        ground.band(far, 0, h, 0, 0, time, 1);
        boxDog.wag = 0.7f;
        boxDog.pant = 0.7f;
        boxDog.turnTo(1);
        boxDog.step(11.12f, 20, 0, 0, dt);
        boxSheep.eats = time % 9 > 6;
        boxSheep.step(12.86f, 20.02f, 0, 0, dt);
        brush.piece(art.get("blob"), 230 * pt, 0, 0, 70 * pt, far.toX(11.17f), far.toY(20.02f), 0x80180808);
        brush.piece(art.get("blob"), 190 * pt, 0, 0, 60 * pt, far.toX(12.8f), far.toY(20.12f), 0x80180808);
        boxSheep.draw(brush, far.toX(12.86f), far.toY(20.02f), 12.86f, 20.02f, far.s * 0.98f);
        boxDog.draw(brush, far.toX(11.12f), far.toY(20), 11.12f, 20, far.s * 1.18f);
        // The shelf: a dark cloth to see the pieces against.
        float y = shelfY();
        brush.piece(art.get("cloth." + save.worn[Gear.CLOTH]), w * 2, 0, 0, (h - y + 40 * pt) * 2, 0, y - 40 * pt, -1);
        for (int i = 0; i < Gear.KINDS; i++) {
            float x = tabX(i);
            boolean on = shelf == i;
            if (on) {
                brush.own = 0.6f;
                brush.piece(art.get("blob"), 100 * pt, 0, 0, 90 * pt, x, y, 0xA0FFE8A8);
                brush.own = 0.3f;
            }
            prize(i, i == Gear.DOG ? save.worn[i] : i == Gear.NECK ? 1 : i == Gear.WEAR ? 3 : save.worn[i], x, y, on ? 54 * pt : 44 * pt, on ? 0.05f * (float) Math.sin(time * 2) : 0, -1, on ? 0 : 0x60301820);
            brush.own = 0;
        }
        for (int i = 0; i < Gear.COUNT[shelf]; i++) {
            float x = cellX(i), z = cellY(i);
            boolean have = save.owns(shelf, i), on = save.worn[shelf] == i;
            if (on) {
                brush.own = 0.6f;
                brush.piece(art.get("blob"), 160 * pt, 0, 0, 148 * pt, x, z, 0xB0FFE8A8);
            }
            brush.own = have ? 0.35f : 0;
            float s = 84 * pt * (pressed(x, z, 84 * pt) ? 0.9f : 1);
            if ((shelf == Gear.NECK || shelf == Gear.WEAR) && i == 0) {
                // Nothing at all: the bare neck, the bare head.
                String who = shelf == Gear.NECK ? Gear.DOGS[save.worn[Gear.DOG]] : "sheep";
                brush.put(art.get(who + ".head"), x - 0.1f * s * 1.3f, z, 0, s * 1.3f, 1, -1);
                if (shelf == Gear.NECK) brush.put(art.get(who + ".ear"), x - 0.1f * s * 1.3f, z - 0.105f * s * 1.3f, -0.18f, s * 1.3f, 1, -1);
            } else prize(shelf, i, x, z, s, on ? 0.06f * (float) Math.sin(time * 2.2) : 0, -1, have ? 0 : 0xD0200E14);
            brush.own = 0;
        }
        cloth();
        sign("map", 28 * pt, top + 26 * pt, 42 * pt, 1);
        sign("bell", w * 0.5f - 56 * pt, top + 26 * pt, 40 * pt, save.sound ? 1 : 0.3f);
        sign("lute", w * 0.5f, top + 26 * pt, 40 * pt, save.music ? 1 : 0.3f);
        sign("shake", w * 0.5f + 56 * pt, top + 26 * pt, 40 * pt, save.shake ? 1 : 0.3f);
    }

    // ---- The curtain ----------------------------------------------------------------------------------------------------------------------------

    private void curtain() {
        if (shut <= 0) return;
        float t = shut * shut * (3 - 2 * shut);
        Art.Piece p = art.get("curtain." + save.worn[Gear.CLOTH]);
        // Each half is gathered as it is drawn aside.
        float half = w * 0.5f * t + 1, k = half / 1.0f, tall = (h + 8) / 2.2f;
        brush.own = 0;
        brush.piece(art.get("blob"), 80 * pt, 0, 0, h * 3, half, h * 0.5f, (int) (120 * Math.min(1, (1 - t) * 6)) << 24 | 0x100404);
        brush.piece(art.get("blob"), 80 * pt, 0, 0, h * 3, w - half, h * 0.5f, (int) (120 * Math.min(1, (1 - t) * 6)) << 24 | 0x100404);
        lampForCurtain();
        brush.piece(p, k, 0, 0, tall, 0, 0, -1);
        brush.piece(p, -k, 0, 0, tall, w, 0, -1);
        if (title) {
            float s = Math.min(62 * pt, w * 0.90f / wide(SECOND, NAME.length()));
            // The upper word's strings hang in front of nothing, so the lower word goes first.
            for (int n = 0; n < NAME.length(); n++) {
                int i = (n + SECOND) % NAME.length();
                float y = h * 0.37f + (i < SECOND ? 0 : 1.35f * s), in = Math.max(0, Math.min(1, time * 2.2f - i * 0.08f)), e = 1 - (1 - in) * (1 - in) * (1 - in);
                float lift = (1 - t) * h * 0.7f, ly = y * e - (1 - e) * 60 * pt - lift, lx = w * 0.5f + across(i, true) * s;
                brush.piece(art.get("rod"), 26 * pt, 0, 0, Math.max(0, ly - 0.9f * s), lx, 0, 0xFFB08060);
                brush.blur = (1 - e) * 3;
                letter(i, w * 0.5f, ly, s, 0.03f * (float) Math.sin(time * 1.7 + i), true);
                brush.blur = 0;
            }
        }
    }

    private void lampForCurtain() { }

    // ---- After the last valley ---------------------------------------------------------------------------------------------------------------

    private Land show;
    private float bowed;
    private Puppet[] cast;
    private Keeper host;
    private static final String[] CAST = {"goat", "ram", "goose", "sheep", "dark", "wolf", "lamb", "sheep"};
    private static final float[] CAST_X = {-1.15f, 1.35f, -1.65f, -0.75f, 0.8f, 1.3f, -0.95f, 0.1f}, CAST_Y = {-1.5f, -1.55f, 0.15f, -0.5f, -0.6f, -3.25f, 0.55f, -0.85f};

    public void company() { go(BOW, 35); }

    /** The whole company comes before the curtain and bows. */
    private void bows(float dt) {
        if (show == null) show = Land.read("land 1 24 40\nneed 1\nclover 100 100 1\nbare 12 20.6 2.9 11 19.6 2.2 13.1 21.6 2.4\nflower 10.2 23.4 14 23.6 9.9 18 14.1 17.6")[0];
        if (cast == null) {
            cast = new Puppet[CAST.length + 1];
            for (int i = 0; i < CAST.length; i++) {
                Kind k = Kind.named(CAST[i]);
                cast[i] = new Puppet(art, CAST[i], k == null ? 1.08f : k.size, k == null ? 1.12f : 1, i * 0.37f);
            }
            host = new Keeper(art);
        }
        if (bowed == 0) cast[CAST.length] = Play.hound(art, save.worn[Gear.DOG], save.worn[Gear.NECK], 0);
        if (shut < 0.5f) {
            if (bowed == 0) {
                sound.win(true);
                bowed = 0.01f;
            }
            bowed += dt;
        }
        far.w = w;
        far.h = h;
        // As big as fits between the name and the sign.
        float s = Math.min(46 * pt, w / 8.8f), name = bar() + 20 * pt + s, from = name + 1.64f * s, room = h - bottom - 128 * pt - from;
        far.s = Math.min(w / 4.7f, Math.min(104 * pt, room / 5.1f));
        far.x = 12;
        far.y = 20;
        far.y = 20 - ((from + Math.max(0, room - 5.1f * far.s) * 0.5f - h * 0.5f) / far.s + 2.1f) / View.FLAT;
        float cy = 22.5f;
        lamp(w * 0.5f, h * 0.5f, 1);
        ground.take(show);
        ground.band(far, 0, h, 0, 0, time, 1);
        host.faceTo = 1;
        // One bow after another, then all together; between them the lamp goes up.
        float t = bowed % 9;
        if (t > 6 && t < 6 + dt * 1.5f) host.cheer = 2.2f;
        host.step(dt);
        float hx = 11.7f, hy = cy - 2.3f;
        // From the back to the front.
        float last = -9;
        boolean stood = false;
        for (int n = 0; n < cast.length; n++) {
            int best = -1;
            float by = 9;
            for (int i = 0; i < cast.length; i++) {
                float y = i < CAST.length ? CAST_Y[i] : 1.2f;
                if (y > last && y < by) {
                    by = y;
                    best = i;
                }
            }
            last = by;
            if (!stood && by > hy - cy) {
                stood = true;
                shade(hx, hy, 1.2f);
                host.draw(brush, far.toX(hx), far.toY(hy), far.s * 1.2f);
            }
            boolean dog = best == CAST.length;
            Puppet p = cast[best];
            float x = 12 + (dog ? 0.55f : CAST_X[best]), y = cy + by;
            p.turnTo(x < 12 ? 1 : -1);
            p.eats = t > 0.5f + best * 0.45f && t < 1.6f + best * 0.45f || t > 7.6f;
            p.wag = 1;
            if (t > 6 && t < 7.2f && p.joy <= 0) p.joy = 0.4f;
            p.step(x, y, 0, 0, dt);
            shade(x, dog ? y - 0.07f : y, p.size);
            p.draw(brush, far.toX(x), far.toY(y), x, y, far.s);
        }
        cloth();
        for (int i = 0; i < NAME.length(); i++) {
            float in = Math.max(0, Math.min(1, bowed * 1.6f - 0.6f - i * 0.08f)), e = 1 - (1 - in) * (1 - in) * (1 - in);
            letter(i, w * 0.5f, name - (1 - e) * 240 * pt + (i < SECOND ? 0 : 1.24f) * s, s, 0.03f * (float) Math.sin(time * 1.7 + i), true);
        }
        float g = Math.min(1, Math.max(0, bowed - 2) / 0.35f);
        sign("map", w * 0.5f, h - bottom - 72 * pt + (1 - g) * 260 * pt, 92 * pt, 1);
    }

    private void shade(float x, float y, float s) {
        brush.piece(art.get("blob"), far.s * 1.5f * s, 0, 0, far.s * 0.5f * s, far.toX(x), far.toY(y + 0.03f), 0x80180808);
    }

    // ---- Fingers -------------------------------------------------------------------------------------------------------------------------------------

    private int first = -1;
    private float downX, downY, lastY, moved;
    private boolean onSign;

    private static boolean near(float x, float y, float a, float b, float r) { return Math.abs(x - a) < r && Math.abs(y - b) < r; }

    private void finger(int what, int id, float x, float y) {
        if (what == DOWN && first < 0) {
            first = id;
            fingerDown = true;
            downX = x;
            downY = lastY = y;
            moved = 0;
        }
        if (id == first && what != CANCEL) {
            fingerX = x;
            fingerY = y;
            moved = Math.max(moved, (float) Math.hypot(x - downX, y - downY));
        }
        boolean tap = what == UP && id == first && moved < 16 * pt, mine = id == first;
        if ((what == UP || what == CANCEL) && id == first) {
            first = -1;
            fingerDown = false;
        }
        if (then >= 0) return;
        if (shut > 0.5f) {
            // An impatient touch opens the curtain.
            if (what == DOWN && hold > 0.05f && time > 0.4f) hold = 0.05f;
            if (at != PLAY) return;
        }
        if (at == PLAY) {
            if (what == DOWN && id == first) onSign = y < bar() - 4 * pt;
            if (onSign && mine) {
                if (tap && near(x, y, 28 * pt, top + 26 * pt, 40 * pt)) press(ROAD, play.which);
                else if (tap && near(x, y, w - 28 * pt, top + 26 * pt, 40 * pt)) press(PLAY, play.which);
                return;
            }
            if (play.world.over != 0) {
                if (tap && ended > 1.3f) {
                    if (play.world.over < 0) press(PLAY, play.which);
                    else if (play.which < 35) press(PLAY, play.which + 1);
                    else press(BOW, 35);
                }
                play.up(id);
                return;
            }
            if (what == DOWN) play.down(id, x, y);
            else if (what == MOVE) play.move(id, x, y);
            else play.up(id);
        } else if (at == ROAD) {
            if (!mine) return;
            if (what == MOVE) {
                float d = (y - lastY) / (far.s * View.FLAT);
                roadTo -= d;
                roadV = roadV * 0.6f - d * 60 * 0.4f;
                lastY = y;
            } else if (what == DOWN) roadV = 0;
            if (!tap) return;
            roadV = 0;
            if (near(x, y, w - 52 * pt, h - bottom - 50 * pt, 48 * pt)) {
                press(BOX, 0);
                return;
            }
            int best = -1;
            float bd = 74 * pt;
            for (int i = 0; i < 36; i++) {
                float d = (float) Math.hypot((x - far.toX(nodeX(i))) * 0.7f, y - far.toY(nodeY(i)) + 24 * pt);
                if (d < bd) {
                    bd = d;
                    best = i;
                }
            }
            if (best >= 0 && save.open(best)) press(PLAY, best);
            else if (best >= 0) sound.play(Sound.WOOD, 0.6f, 0.7f, 0);
        } else if (at == BOW) {
            if (tap && bowed > 1.5f) press(ROAD, 35);
        } else {
            if (!tap) return;
            if (near(x, y, 28 * pt, top + 26 * pt, 40 * pt)) press(ROAD, save.next());
            else if (near(x, y, w * 0.5f - 56 * pt, top + 26 * pt, 28 * pt)) {
                save.sound = sound.on = !save.sound;
                click();
            } else if (near(x, y, w * 0.5f, top + 26 * pt, 28 * pt)) {
                save.music = sound.music = !save.music;
                click();
            } else if (near(x, y, w * 0.5f + 56 * pt, top + 26 * pt, 28 * pt)) {
                save.shake = !save.shake;
                click();
                if (save.shake) device.tick(1);
            } else if (near(x, y, x, shelfY(), 36 * pt)) {
                shelf = Math.max(0, Math.min(4, Math.round((x - w * 0.5f) / (74 * pt) + 2)));
                click();
            } else for (int i = 0; i < Gear.COUNT[shelf]; i++) if (near(x, y, cellX(i), cellY(i), 44 * pt)) {
                if (save.owns(shelf, i)) {
                    save.worn[shelf] = i;
                    boxHas = -1;
                    dress();
                    if (shelf == Gear.DOG) {
                        boxDog.joy = 0.7f;
                        sound.play(Sound.BARK, 0.7f, 1, 0);
                    } else if (shelf == Gear.WEAR) {
                        boxSheep.joy = 0.7f;
                        boxSheep.bleat = 1;
                        sound.bleat(Kind.SHEEP, 0.6f, 1, 0);
                    } else {
                        boxDog.joy = 0.5f;
                        sound.play(Sound.CLOTH, 0.6f, 1.2f, 0);
                    }
                    click();
                } else sound.play(Sound.WOOD, 0.6f, 0.7f, 0);
            }
        }
    }

    private void click() {
        sound.play(Sound.TAP, 0.8f, 1, 0);
        device.tick(0.25f);
        store();
    }

    private void press(int where, int which) {
        sound.play(Sound.TAP, 1, 1, 0);
        device.tick(0.3f);
        go(where, which);
    }
}
