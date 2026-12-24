package umber.game;

import java.util.ArrayList;
import java.util.List;
import umber.audio.Sound;
import umber.gfx.*;
import umber.sim.*;

/** The whole game: the row of paintings, the wardrobe and the climbs. */
public final class App {
    /** The rests on the big wall above the first one. */
    private static final float WALL_RINGS = 20;

    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    private static final int MAP = 0, WEAR = 1, CLIMB = 2;
    final Platform device;
    public final Sound sound;
    public final Save save = new Save();
    private final byte[] strokes;
    private final String[] routes;
    Paint paint;
    Scene scene;
    Figure figure;
    Letters letters;
    private Props props;
    private Weather weather;
    private float blown;
    final Outfit outfit = new Outfit();
    private final int[] shown = new int[Gear.KINDS];
    int tile = 768;

    /** Behind the curtain there is time to paint a lot at once. */
    float budget() { return sweep == 1 ? 450 : 24; }

    /** Nothing can be seen of what lies under the curtain now. */
    public boolean covered() { return sweep == 1; }
    public float tiltX, tiltY;
    private float wantTiltX, wantTiltY;
    private int w = 1080, h = 2340;
    private float top, bottom;
    public int screen = MAP;
    private int next = -1;
    /** A sweep of the knife that changes the screen: 0 to 1 covers it, 1 to 2 uncovers it. */
    private float sweep = 2;
    private int covered;
    private Look sweepLook = Look.of(0);
    Play play;
    private int playPlace, playRoute;
    private float time;

    // The row of paintings.
    private float at, speed, pressAt, pressX, pressY, fromAt;
    private boolean pressed, dragged;
    private int finger = -1;
    private final Scene[] views = new Scene[3];
    private final Cliff[] peaks = new Cliff[3];
    private final int[] which = {-1, -1, -1};
    private final Route[] hills = new Route[Look.COUNT + 1];
    private float painted;
    private int newPlace = -1, newRoute = -1;
    private float newTime, startUp;

    // The wardrobe.
    private final Climber model = new Climber(), small = new Climber();
    private float tried, turnAbout;

    // Gifts at the top.
    private int giftKind = -1, giftItem;
    private boolean clean;

    private static final class Touch { int what, id; float x, y; }
    private final List<Touch> inbox = new ArrayList<Touch>(), now = new ArrayList<Touch>();

    public App(Platform device, byte[] strokes, String routes, Sound sound) {
        this.device = device;
        this.strokes = strokes;
        this.routes = routes.trim().split("\n");
        this.sound = sound;
        save.read(device.load());
        sound.on = save.sound;
        sound.music = save.music;
        at = save.page;
        dress();
        model.standAt(0, 0);
        model.cx = 0;
        model.cy = 1;
        model.goalX = 0;
        for (Climber.Limb l : model.limbs) {
            l.x = l.index % 2 == 0 ? -0.2f : 0.2f;
            l.y = l.foot ? 0 : 0.75f;
        }
        for (int i = 0; i < 90; i++) model.step(1 / 60f, new ArrayList<Hold>());
        Hold[] s = {new Hold(0, -0.2f, 1.85f, 0, 1, 0.05f, 1), new Hold(0, 0.24f, 1.62f, 0, 1, 0.05f, 2), new Hold(0, -0.18f, 0.35f, 0, 1, 0.05f, 3), new Hold(0, 0.26f, 0.62f, 0, 1, 0.05f, 4)};
        small.place(s, 0, 1);
    }

    void store() { device.save(save.write()); }

    private void dress() { Gear.dress(outfit, save.worn); outfitChanged(); }

    private void outfitChanged() { if (figure != null) figure.changed(); }

    // ---- From the device ------------------------------------------------------------------------------------------------

    public void created(Gl gl) {
        paint = new Paint(gl, strokes);
        scene = new Scene(paint);
        figure = new Figure(paint);
        figure.wear = outfit;
        letters = new Letters(paint);
        props = new Props(paint);
        weather = new Weather(paint);
        fresh = null;
        for (int i = 0; i < 3; i++) {
            views[i] = new Scene(paint);
            peaks[i] = null;
            which[i] = -1;
        }
        if (play != null) {
            scene.make(lookOf(playPlace), playPlace * 7 + 3);
            play.rebuild();
        }
        // The very first time there is no menu: it opens on the rock.
        if (save.moves == 0 && save.count(0) == 0 && play == null) begin(0, 0);
        else if (next < 0) {
            // The first thing seen is the curtain opening on finished paintings.
            sweep = 1;
            covered = 0;
            sweepLook = lookOf(play != null ? playPlace : Math.round(at));
        }
    }

    public void resized(int w, int h) {
        this.w = w;
        this.h = h;
        tile = w > 900 ? 1024 : w > 600 ? 768 : 512;
    }

    public void insets(float top, float bottom) {
        this.top = top;
        this.bottom = bottom;
    }

    /** How the phone is held, for the light on the paint. */
    public void tilt(float x, float y) {
        wantTiltX = Math.max(-0.22f, Math.min(0.22f, x));
        wantTiltY = Math.max(-0.18f, Math.min(0.18f, y));
    }

    public void touch(int what, int id, float x, float y) {
        Touch t = new Touch();
        t.what = what;
        t.id = id;
        t.x = x / w * 2 - 1;
        t.y = 1 - y / h * 2;
        synchronized (inbox) { inbox.add(t); }
    }

    private volatile boolean backing;
    public void back() { backing = true; }

    public void frame(float dt) {
        dt = Math.min(dt, 0.05f);
        time += dt;
        tiltX += (wantTiltX - tiltX) * Math.min(1, dt * 5);
        tiltY += (wantTiltY - tiltY) * Math.min(1, dt * 5);
        synchronized (inbox) {
            now.addAll(inbox);
            inbox.clear();
        }
        for (Touch t : now) if (sweep >= 1.35f || t.what != DOWN) take(t);
        now.clear();
        if (backing) {
            backing = false;
            if (screen == MAP && next < 0) device.exit();
            else if (next < 0) go(MAP, lookOf(Math.round(at)));
        }
        // The curtain opens when everything behind it is finished.
        boolean wait = sweep == 1 && ++covered < 90 && (covered < 2 || !ready());
        if (sweep < 2 && !wait) {
            float was = sweep;
            sweep = Math.min(2, sweep + dt * (sweep < 1 ? 2.9f : 2.3f));
            // One whole frame is covered; the change is made behind it.
            if (was < 1 && sweep >= 1) {
                sweep = 1;
                covered = 0;
                change();
            }
        }
        float tall = (float) h / w;
        paint.look(0, 0, 1, tall);
        if (screen == CLIMB && play != null) climb(dt, tall);
        else if (screen == WEAR) wardrobe(dt, tall);
        else map(dt, tall);
        if (sweep < 2) curtain(tall);
        paint.lay();
        sound.place(airOf(screen == CLIMB ? playPlace : Math.round(at)), play == null ? 0 : play.climber.cy / play.route.height, screen == CLIMB);
    }

    private void take(Touch t) {
        if (screen == CLIMB) {
            float tall = (float) h / w;
            // The way out, in the corner.
            if (t.what == DOWN && play != null && play.topped < 0 && t.x < -0.74f && t.y * tall > tall - top() - 0.24f) {
                go(MAP, lookOf(playPlace));
                sound.play(Sound.TAP, 0.6f, 1, -0.5f);
                return;
            }
            if (play != null) play.touch(t.what, t.id, t.x, t.y);
        } else if (screen == WEAR) wearTouch(t);
        else mapTouch(t);
    }

    private boolean ready() { return screen == CLIMB ? play == null || play.ready() : screen != MAP || mapReady; }

    private float top() { return top / w * 2; }
    private float bottom() { return bottom / w * 2; }

    // ---- Changing screens ------------------------------------------------------------------------------------------------

    private void go(int to, Look colours) {
        if (next >= 0) return;
        next = to;
        sweep = 0;
        sweepLook = colours;
        sound.play(Sound.KNIFE, 0.6f, 1, 0);
    }

    void begin(int place, int route) {
        playPlace = place;
        playRoute = route;
        next = CLIMB;
        sweep = 0.999f;
        sweepLook = lookOf(place);
    }

    /** The tunes were numbered before the last mountains came: the big wall is number 6. */
    private static int airOf(int place) { return place >= Look.COUNT ? 6 : place < 6 ? place : place + 1; }

    private static Look lookOf(int place) { return Look.of(place >= Look.COUNT ? 5 : place); }

    private void change() {
        int to = next;
        next = -1;
        if (play != null) {
            play.free();
            play = null;
        }
        if (to == CLIMB) {
            // The paintings make room for the climb.
            for (int i = 0; i < 3; i++) drop(i);
            if (fresh != null) fresh.free();
            fresh = null;
            newPlace = -1;
            scene.make(lookOf(playPlace), playPlace * 7 + 3);
            play = new Play(this, Route.read(routes[playPlace * Save.ROUTES + playRoute]), playPlace, playRoute);
            giftKind = -1;
        } else scene.free();
        if (to == MAP) {
            at = playPlace >= 0 && screen == CLIMB ? playPlace : at;
            speed = 0;
            if (newPlace >= 0) newTime = 0;
        }
        screen = to;
        finger = -1;
        pressed = false;
    }

    /** Broad strokes pulled across the whole screen. */
    private void curtain(float tall) {
        paint.lay();
        paint.look(0, 0, 1, tall);
        int rows = 13, cols = 5;
        float step = 2 * tall / rows;
        for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) for (int pass = 0; pass < 2; pass++) {
            // Each touch goes on when the knife has got to it, row by row from the top, and comes off the same way.
            float k = Cliff.hash(i + pass * 9, j, 4), q = Cliff.hash(j, i + pass * 9, 6), when = (j + (j % 2 == 0 ? i : cols - 1 - i) / (float) cols) / rows * 0.72f;
            float in = Math.max(0, Math.min(1, (Math.min(1, sweep) - when) / 0.24f)), out = Math.max(0, Math.min(1, (sweep - 1 - when) / 0.24f)), a = in * (1 - out * out);
            if (a <= 0.02f) continue;
            int c = Tint.ramp(sweepLook.rock, 0.22f + 0.6f * k), d = Tint.ramp(sweepLook.rock, 0.30f + 0.65f * q);
            paint.stroke(pass == 0 ? Paint.KNIFE + (int) (k * 7.9f) : Paint.RIDGED + (int) (q * 5.9f), -1 + (i + 0.5f + 0.4f * (k - 0.5f) + 0.3f * pass) * 2 / cols, tall - (j + 0.5f + 0.5f * pass) * step,
                0.5f * (q - 0.5f), 0.95f * (0.35f + 0.65f * a), step * 1.9f * (0.3f + 0.7f * a), c, d, 1, 0.5f);
        }
    }

    // ---- Climbing ----------------------------------------------------------------------------------------------------------

    private void climb(float dt, float tall) {
        play.step(dt);
        play.draw(dt, tall);
        paint.look(0, 0, 1, tall);
        if (play.topped < 0) arrow(-0.87f, tall - top() - 0.13f, 0.13f);
        else if (giftKind >= 0 && play.topped > 1.6f) {
            // What was won, in thick paint above the climber.
            float t = Math.min(1, (play.topped - 1.6f) / 0.5f), s = 0.42f * (1 + 0.18f * (float) Math.sin(t * 3.14159f)) * t, y = tall * 0.50f;
            for (int i = 0; i < 16; i++) {
                float a = i * 0.3927f + time * 0.12f, r = s * (0.98f + 0.10f * (i % 2));
                paint.stroke(Paint.KNIFE + (i & 7), r * (float) Math.cos(a), y + r * (float) Math.sin(a), a, s * 0.42f, s * 0.14f, 0xFFF3C4, 0xF6C244, t * 0.95f, 0.9f);
            }
            paint.stroke(Paint.DAB + 1, 0, y, 0.2f, s * 1.75f, s * 1.6f, 0xF3E3C2, 0xE9D2A6, t, 0.5f);
            Gear.show(paint, giftKind, giftItem, 0, y, s * 1.08f, 0);
        }
        if (play.over && next < 0) go(MAP, lookOf(playPlace));
    }

    private void arrow(float x, float y, float s) {
        paint.stroke(Paint.SOFT, x + 0.01f, y - 0.015f, 0, s * 2.4f, s * 1.9f, 0x120818, 0x120818, 0.55f, 0);
        paint.stroke(Paint.KNIFE + 3, x + s * 0.12f, y, 0.03f, s * 1.05f, s * 0.24f, 0xFFF6E2, 0xE8D6B4, 1, 0.8f);
        paint.stroke(Paint.KNIFE + 1, x - s * 0.18f, y + s * 0.20f, 0.80f, s * 0.68f, s * 0.24f, 0xFFF6E2, 0xE8D6B4, 1, 0.8f);
        paint.stroke(Paint.KNIFE + 4, x - s * 0.18f, y - s * 0.20f, -0.80f, s * 0.68f, s * 0.24f, 0xFFF6E2, 0xE8D6B4, 1, 0.8f);
    }

    /** The climber stands on the top. */
    void finished(Play p) {
        clean = p.falls == 0;
        sound.win(clean);
        device.tick(0.7f);
        giftKind = -1;
        if (p.wall) {
            save.wallTops++;
            save.wall = 0;
        } else {
            int was = save.done[p.place][p.number];
            if (was == 0) {
                newPlace = p.place;
                newRoute = p.number;
                giftKind = p.number;
                giftItem = p.place + 1;
                // New things are put on at once.
                save.worn[giftKind] = giftItem;
                dress();
            }
            save.done[p.place][p.number] = Math.max(was, clean ? 2 : 1);
        }
        store();
    }

    // ---- The row of paintings ------------------------------------------------------------------------------------------------

    private static final float GAP = 2.35f;
    /** The painting with the newest climb on it, which replaces the one shown. */
    private Cliff fresh;
    private float fade;
    private boolean mapReady;

    private Route hill(int place) {
        if (hills[place] != null) return hills[place];
        Route r = new Route();
        r.seed = 40 + place * 3;
        r.height = place == Look.COUNT ? 4.5f : 3.6f + 0.2f * (place % 3);
        r.middle = new float[]{0.05f, 0.1f, 0.12f - 0.1f * (place % 2), -0.05f + 0.1f * (place % 3), 0.02f, 0};
        r.half = place == Look.COUNT ? new float[]{0.8f, 0.72f, 0.62f, 0.60f, 0.5f, 0.4f} : new float[]{1.42f, 1.16f, 0.88f, 0.52f + 0.05f * (place % 3), 0.16f, 0.1f};
        if (place == 0) {
            // Lower than the others, so that its last climb shows below the title.
            r.height = 3.0f;
            r.half = new float[]{1.42f, 1.10f, 0.72f, 0.26f, 0.1f};
        }
        return hills[place] = r;
    }

    /** Where climb k of a place is on its painting. */
    private float spotX(int place, int k) {
        Route r = hill(place);
        float y = spotY(place, k);
        return r.middle(y) + r_half(r, y) * 0.52f * (k % 2 == 0 ? -1 : 1) * (k == Save.ROUTES - 1 ? 0.2f : 1);
    }

    private static float r_half(Route r, float y) { return (r.right(y) - r.left(y)) / 2; }

    private float spotY(int place, int k) { return 0.62f + (hill(place).height - 0.85f) * k / (Save.ROUTES - 1f); }

    private void drop(int i) {
        if (peaks[i] != null) peaks[i].free();
        views[i].free();
        peaks[i] = null;
        which[i] = -1;
    }

    private int slot(int place) {
        int far = 0;
        for (int i = 0; i < 3; i++) {
            if (which[i] == place) return i;
            if (which[i] < 0 || which[far] >= 0 && Math.abs(which[i] - at) > Math.abs(which[far] - at)) far = i;
        }
        drop(far);
        which[far] = place;
        views[far].make(lookOf(place), place * 7 + 3);
        peaks[far] = new Cliff(paint, place == Look.COUNT ? null : Look.of(place), hill(place), w > 900 ? 768 : 512, 6, false);
        peaks[far].paintedTo = save.open(place) ? height(place) : 0;
        return far;
    }

    /** How far up a painting is in full colour. */
    private float height(int place) {
        if (place == Look.COUNT) return save.wallTops > 0 ? 99 : 0.5f + hill(place).height * save.wall / WALL_RINGS;
        int n = 0;
        for (int i = 0; i < Save.ROUTES; i++) if (save.done[place][i] > 0 && !(place == newPlace && i == newRoute && newTime < 0.5f)) n = i + 1;
        return n == 0 ? 0.35f : n == Save.ROUTES ? 99 : spotY(place, n - 1) + 0.28f;
    }

    /** Half the width of the world on the map: more on short screens, so that the top of the hill still shows. */
    private static float wide(float tall) { return 1.18f * Math.max(1, 2.1f / tall); }

    private void map(float dt, float tall) {
        startUp += dt;
        int last = Look.COUNT;
        if (finger < 0) {
            int to = Math.max(0, Math.min(last, Math.round(at + speed * 0.18f)));
            at += speed * dt;
            speed *= (float) Math.exp(-dt * 6);
            at += (to - at) * (1 - (float) Math.exp(-dt * 8));
            if (Math.round(at) != save.page) save.page = Math.round(at);
        }
        if (newPlace >= 0) {
            float was = newTime;
            // It waits for the curtain.
            if (sweep == 2) newTime += dt;
            if (was < 0.5f && newTime >= 0.5f) {
                // The brighter painting comes up over the one that was there.
                fresh = new Cliff(paint, Look.of(newPlace), hill(newPlace), w > 900 ? 768 : 512, 6, false);
                fresh.paintedTo = height(newPlace);
                sound.play(Sound.KNIFE, 0.5f, 0.8f, 0);
            }
            if (newTime > 2.5f) {
                if (fresh != null) {
                    int i = slot(newPlace);
                    peaks[i].free();
                    peaks[i] = fresh;
                    fresh = null;
                }
                newPlace = -1;
            }
        }
        int a = (int) Math.floor(at + 0.001f);
        // The paintings on both sides are made while nothing moves, so that a swipe always finds them finished.
        mapReady = true;
        if (sweep == 1 || finger < 0 && Math.abs(at - Math.round(at)) < 0.01f) {
            int c = Math.round(at), before = 0;
            for (int i = 0; i < 3; i++) before += which[i] < 0 ? 0 : 1 << which[i];
            for (int k = 0; k < 3; k++) {
                int place = c + (k == 2 ? -1 : k);
                if (place < 0 || place > last) continue;
                boolean had = (before >> place & 1) != 0;
                int i = slot(place);
                peaks[i].ahead(-1.8f, 0, 1.8f, hill(place).height, sweep == 1 ? 450 : 40);
                if (had && peaks[i].ready()) continue;
                mapReady = false;
                break;
            }
        }
        // The world view of one painting: the foot of the hill stands on the lower edge.
        float hw = wide(tall), hh = hw * tall, foot = 0.95f;
        for (int place = a; place <= a + 1; place++) {
            if (place < 0 || place > last) continue;
            float off = (place - at) * GAP * hw;
            if (Math.abs(off) > 2.15f * hw) continue;
            int i = slot(place);
            Look l = lookOf(place);
            boolean open = save.open(place);
            Paint p = paint;
            p.lampX = l.lampX + tiltX;
            p.lampY = l.lampY + tiltY;
            System.arraycopy(l.warm, 0, p.warmth, 0, 3);
            float cx = -off, cy = hh - foot;
            p.look(cx, cy, hw, hh);
            p.show(views[i].canvas(), -hw * 1.05f, -foot, hw * 1.05f, cy + hh, 0.07f, 0.02f, 0.93f, 0.02f + 0.93f * Math.min(1, tall / 2.35f), 1, 0xE4D7BE, open ? 0 : 0.72f);
            float lx = Math.max(-hw * 1.02f, cx - hw);
            peaks[i].draw(-1.8f, 0, 1.8f, hill(place).height, 0, dt, 1, cx, cy, hw, hh);
            if (fresh != null && place == newPlace) {
                boolean done = fresh.ready();
                fade = done ? Math.min(1, fade + dt * 1.6f) : 0;
                fresh.draw(-1.8f, 0, 1.8f, hill(place).height, 120, dt, fade * fade * (3 - 2 * fade), cx, cy, hw, hh);
            }
            props.look = l;
            if (open) air(place, dt, cx, cy, hw, hh);
            props.turf(-hw * 1.05f, hw * 1.05f, 0.06f, 1.1f, 5 + place, (float) Math.sin(time * 0.9f));
            if (open) spots(place, tall, dt, cx, cy, hw, hh);
            p.lay();
        }
        paint.look(0, 0, 1, tall);
        title(tall);
        bench(tall);
    }

    /** What waits on the last mountains can be seen from afar: falling crumbs, wind, water. */
    private void air(final int place, float dt, float cx, float cy, float hw, float hh) {
        final Route r = hill(place);
        if (place == 6) for (int i = 0; i < 12; i++) {
            float t = (time * 0.35f + Cliff.hash(i, 1, 8)) % 1, x = r.middle(1.5f) + (Cliff.hash(i, 2, 8) - 0.5f) * 1.3f, y = 0.7f + 2 * Cliff.hash(i, 3, 8);
            paint.stroke(Paint.DAB + i % 6, x, y - 0.9f * t * t, t * 5 + i, 0.05f, 0.04f, lookOf(place).crust[2], lookOf(place).crust[3], Math.min(1, 4 * t) * (1 - t * t), 0.7f);
        }
        if (place == 7) {
            float f = Climber.gust(time * 1.3f + 3);
            blown += f * dt * 2.6f;
            weather.wind(cx, cy, hw, hh, blown, f, time, 0xF7E36A, 0xF08A9A);
            for (int i = 0; i < 3; i++) weather.pennant(r.middle(1.2f + i) + (i % 2 == 0 ? 0.42f : -0.36f), 1.35f + i * 0.95f, f, time + i, i == 1 ? 0xF7E36A : 0xE8486A, 0xFFF6E2);
        }
        if (place == 8) weather.water(new Weather.Bed() { public float at(float y) { return r.middle(y) + 0.16f * (float) Math.sin(y * 2.1f); } }, 0.12f, 0.12f, r.height - 0.5f, 0, r.height, time, 5);
    }

    private void title(float tall) {
        int page = Math.max(0, Math.min(Look.COUNT, Math.round(at)));
        float off = (page - at) * 2, y = tall - top() - 0.36f;
        if (page == 0) {
            int one = 0x2E101C, two = 0x6A2A1C, under = 0xFFF3D8;
            letters.write("CLIMB", off - 0.14f, y + 0.10f, 0.29f, 0.22f, one, two, under, 1, 0.9f, Math.min(1, startUp * 1.2f));
            letters.write("IN", off - 0.57f, y - 0.20f, 0.14f, 0.22f, one, two, under, 1, 0.9f, Math.max(0, Math.min(1, startUp * 1.2f - 0.25f)));
            letters.write("STYLE", off + 0.10f, y - 0.28f, 0.31f, 0.22f, one, two, under, 1, 0.9f, Math.max(0, Math.min(1, startUp * 1.2f - 0.35f)));
        }
        // Which painting this is, as a row of dabs.
        for (int i = 0; i <= Look.COUNT; i++) {
            Look l = lookOf(i);
            boolean here = i == page, open = save.open(i);
            float s = here ? 0.080f : 0.045f;
            int c = open ? l.rock[3] : 0xCFC2AA;
            paint.stroke(Paint.DAB + i % 6, (i - Look.COUNT / 2f) * 0.071f - 0.12f, -tall + bottom() + 0.20f, 0.3f, s * 1.15f, s, c, open ? l.rock[4] : 0xDDD2BC, 1, 0.8f);
        }
    }

    private void spots(int place, float tall, float dt, float cx, float cy, float hw, float hh) {
        Paint p = paint;
        if (place == Look.COUNT) {
            Route r = hill(place);
            float y = 0.75f + (r.height - 1.0f) * Math.min(WALL_RINGS, save.wall) / WALL_RINGS, x = r.middle(y);
            dab(x, y, true, false, save.wallTops > 0);
            hang(p, x, y, dt, cx, cy, hw, hh);
            return;
        }
        int first = save.firstLeft(place);
        float[] q = new float[4 * Save.ROUTES * 2];
        int n = 0, lit = 0;
        for (int i = 0; i + 1 < Save.ROUTES; i++)
            for (int k = 0; k < 4; k++) {
                float t = k / 4f, s = t * t * (3 - 2 * t);
                q[2 * n] = spotX(place, i) + (spotX(place, i + 1) - spotX(place, i)) * s;
                q[2 * n + 1] = spotY(place, i) + (spotY(place, i + 1) - spotY(place, i)) * t;
                n++;
                if (i < first) lit = n;
            }
        if (lit > 1) p.ribbon(q, Math.min(n, lit + 1), 0.03f, 0.03f, outfit.rope, outfit.ropeMark, 1, 0.8f);
        for (int i = 0; i < Save.ROUTES; i++) {
            float x = spotX(place, i), y = spotY(place, i);
            int d = save.done[place][i];
            boolean open = save.open(place, i);
            if (place == newPlace && i == newRoute && newTime < 0.5f) d = 0;
            dab(x, y, open, d > 0, d == 2);
            // What waits at the top of it.
            if (d == 0) {
                float side = x > hill(place).middle(y) ? 1 : -1, gx = x + side * 0.30f;
                if (gx > hw * 0.86f || gx < -hw * 0.86f) gx = x - side * 0.30f;
                p.stroke(Paint.DAB + i % 6, gx, y + 0.02f, 0.2f, 0.30f, 0.27f, open ? 0xF6E8CB : 0xDCD0BA, open ? 0xEBD5AA : 0xD2C6B0, 1, 0.5f);
                Gear.show(p, i, place + 1, gx, y + 0.02f, 0.18f, open ? 0 : 0.72f);
            }
            if (i == first) hang(p, x, y, dt, cx, cy, hw, hh);
        }
    }

    private void dab(float x, float y, boolean open, boolean done, boolean gold) {
        float beat = open && !done ? 1 + 0.07f * (float) Math.sin(time * 3.2f) : 1;
        paint.stroke(Paint.SOFT, x + 0.02f, y - 0.03f, 0, 0.34f, 0.28f, 0x120818, 0x120818, 0.55f, 0);
        if (gold) for (int i = 0; i < 9; i++) {
            float a = i * 0.698f, r = 0.105f;
            paint.stroke(Paint.KNIFE + (i & 7), x + r * (float) Math.cos(a), y + r * (float) Math.sin(a), a, 0.085f, 0.045f, 0xFFE07A, 0xE9A92C, 1, 1);
        }
        int c = done ? 0xE8492F : open ? 0xFFF6E2 : 0xB9AB98, d = done ? 0xFF8A4A : open ? 0xFFE3A0 : 0xCBBEAA;
        paint.stroke(Paint.DAB + 1, x + 0.006f, y - 0.010f, 0.3f, 0.185f * beat, 0.165f * beat, Tint.times(c, 0.55f), Tint.times(c, 0.7f), 1, 0.6f);
        paint.stroke(Paint.DAB + 3, x, y, 0.3f, 0.165f * beat, 0.145f * beat, c, d, 1, 1);
        paint.stroke(Paint.EDGE + 1, x - 0.018f, y + 0.026f, 0.35f, 0.08f * beat, 0.03f * beat, Tint.mix(d, 0xFFFFFF, 0.6f), d, 1, 0.9f);
    }

    private final List<Hold> none = new ArrayList<Hold>();

    /** The climber hanging from a dab, small. */
    private void hang(Paint p, float x, float y, float dt, float cx, float cy, float hw, float hh) {
        p.lay();
        float k = 4.1f;
        // The hands of the little climber, at (0, 1.8) in their own world, rest on the dab.
        p.look((cx - x) * k + 0.02f, (cy - y) * k + 1.72f, hw * k, hh * k);
        small.step(dt, none);
        figure.draw(small, dt, time, 0.4f * (float) Math.sin(time * 0.4f), 3);
        p.lay();
        p.look(cx, cy, hw, hh);
    }

    private static final float[] BENCH = {-0.66f, 0.40f, 0.70f};

    /** At the foot of the painting: the clothes, the music, the sounds. */
    private void bench(float tall) {
        float y = -tall + bottom() + 0.20f;
        paint.stroke(Paint.DAB + 2, BENCH[0], y, 0.1f, 0.42f, 0.36f, 0xF6E8CB, 0xEBD5AA, 1, 0.5f);
        Gear.show(paint, Gear.TOP, save.worn[Gear.TOP], BENCH[0], y, 0.25f, 0);
        note(BENCH[1], y, 0.24f, save.music);
        horn(BENCH[2], y, 0.24f, save.sound);
    }

    private void plate(float x, float y, float s, boolean on) {
        paint.stroke(Paint.DAB + 4, x, y, -0.1f, s * 1.25f, s * 1.1f, on ? 0xF6E8CB : 0xB7AA98, on ? 0xEBD5AA : 0xA99C8C, 1, 0.5f);
    }

    private void note(float x, float y, float s, boolean on) {
        plate(x, y, s, on);
        int a = on ? 0x7A2A48 : 0x7F7468, b = on ? 0xA83E5A : 0x8D8276;
        paint.stroke(Paint.KNIFE + 1, x - 0.02f * s, y + 0.06f * s, 1.52f, 0.62f * s, 0.10f * s, a, b, 1, 0.7f);
        paint.stroke(Paint.KNIFE + 2, x + 0.27f * s, y + 0.11f * s, 1.52f, 0.56f * s, 0.10f * s, a, b, 1, 0.7f);
        paint.stroke(Paint.KNIFE + 5, x + 0.13f * s, y + 0.36f * s, 0.18f, 0.40f * s, 0.15f * s, b, a, 1, 0.7f);
        paint.stroke(Paint.DAB + 1, x - 0.12f * s, y - 0.23f * s, 0.3f, 0.28f * s, 0.20f * s, b, a, 1, 0.8f);
        paint.stroke(Paint.DAB + 3, x + 0.18f * s, y - 0.17f * s, 0.3f, 0.28f * s, 0.20f * s, b, a, 1, 0.8f);
        if (!on) cross(x, y, s);
    }

    private void horn(float x, float y, float s, boolean on) {
        plate(x, y, s, on);
        int a = on ? 0x24507A : 0x7F7468, b = on ? 0x3E7FA8 : 0x8D8276;
        paint.stroke(Paint.KNIFE + 2, x - 0.26f * s, y, 0, 0.26f * s, 0.24f * s, a, b, 1, 0.7f);
        paint.stroke(Paint.KNIFE + 4, x - 0.10f * s, y + 0.10f * s, 0.75f, 0.36f * s, 0.18f * s, b, a, 1, 0.7f);
        paint.stroke(Paint.KNIFE + 6, x - 0.10f * s, y - 0.10f * s, -0.75f, 0.36f * s, 0.18f * s, a, b, 1, 0.7f);
        paint.stroke(Paint.KNIFE + 1, x + 0.03f * s, y, 1.57f, 0.52f * s, 0.12f * s, b, a, 1, 0.7f);
        if (on) for (int i = 0; i < 2; i++) for (int k = -1; k < 2; k++) {
            float t = k * 0.55f, r = (0.27f + 0.15f * i) * s;
            paint.stroke(Paint.EDGE + (k + 1), x + 0.04f * s + r * (float) Math.cos(t), y + r * (float) Math.sin(t), t + 1.57f, r * 0.75f, 0.075f * s, b, a, 1, 0.8f);
        }
        else cross(x, y, s);
    }

    private void cross(float x, float y, float s) {
        paint.stroke(Paint.RIDGED + 2, x, y, 0.8f, 1.15f * s, 0.12f * s, 0xE8492F, 0xFF8A4A, 1, 0.8f);
    }

    private void mapTouch(Touch t) {
        float tall = (float) h / w, x = t.x, y = t.y * tall;
        if (t.what == DOWN && finger < 0) {
            finger = t.id;
            pressX = x;
            pressY = y;
            pressAt = time;
            fromAt = at;
            speed = 0;
            dragged = false;
            lastX = x;
            lastTime = time;
        } else if (t.what == MOVE && t.id == finger) {
            if (!dragged && Math.abs(x - pressX) > 0.05f) dragged = true;
            if (dragged) {
                float was = at;
                at = Math.max(-0.2f, Math.min(Look.COUNT + 0.2f, fromAt - (x - pressX) / GAP * 1.9f));
                if (time > lastTime) {
                    speed += ((at - was) / Math.max(0.008f, time - lastTime) - speed) * 0.5f;
                    lastTime = time;
                }
            }
        } else if ((t.what == UP || t.what == CANCEL) && t.id == finger) {
            finger = -1;
            if (dragged) {
                // A flick turns one page, never more.
                float to = Math.max(Math.round(fromAt) - 1, Math.min(Math.round(fromAt) + 1, at + speed * 0.18f));
                speed = (to - at) / 0.18f;
                return;
            }
            if (t.what == UP) mapTap(x, y, tall);
        }
    }

    private float lastX, lastTime;

    private void mapTap(float x, float y, float tall) {
        float by = -tall + bottom() + 0.20f;
        for (int i = 0; i < 3; i++) if (Math.abs(x - BENCH[i]) < 0.2f && Math.abs(y - by) < 0.22f) {
            sound.play(Sound.TAP, 0.6f, 1, 0);
            device.tick(0.3f);
            if (i == 0) go(WEAR, lookOf(Math.round(at)));
            else if (i == 1) {
                save.music = sound.music = !save.music;
                store();
            } else {
                save.sound = sound.on = !save.sound;
                store();
            }
            return;
        }
        int place = Math.round(at);
        if (!save.open(place)) {
            sound.play(Sound.TAP, 0.3f, 0.6f, 0);
            return;
        }
        float hw = wide(tall), hh = hw * tall, wx = x * hw, wy = y * hw + hh - 0.95f;
        if (place == Look.COUNT) {
            if (wy > 0.2f && wy < hill(place).height + 0.3f) start(place, 0);
            return;
        }
        int best = -1;
        float near = 0.36f;
        for (int i = 0; i < Save.ROUTES; i++) {
            float dx = wx - spotX(place, i), dy = wy - spotY(place, i), d = (float) Math.sqrt(dx * dx * 0.55f + dy * dy);
            // The small climber hangs below the next one: that is a place to press too.
            if (i == save.firstLeft(place)) d = Math.min(d, (float) Math.sqrt(dx * dx + (dy + 0.2f) * (dy + 0.2f)) * 0.9f);
            if (d < near) {
                near = d;
                best = i;
            }
        }
        if (best < 0) return;
        if (save.open(place, best)) start(place, best);
        else sound.play(Sound.TAP, 0.3f, 0.6f, 0);
    }

    private void start(int place, int route) {
        playPlace = place;
        playRoute = route;
        sound.play(Sound.TAP, 0.7f, 1.1f, 0);
        device.tick(0.4f);
        go(CLIMB, lookOf(place));
    }

    // ---- The wardrobe ------------------------------------------------------------------------------------------------------------

    private float cellX(int kind) { return (kind - 2.5f) * 0.318f; }
    private float cellY(int item, float tall) { return -tall + bottom() + 0.20f + (Gear.EACH - 1 - item) * rowOf(tall); }
    private float rowOf(float tall) { return Math.min(0.21f, tall * 0.091f); }

    private void wardrobe(float dt, float tall) {
        int page = Math.max(0, Math.min(Look.COUNT, Math.round(at)));
        int i = slot(page);
        Look l = lookOf(page);
        paint.lampX = l.lampX + tiltX;
        paint.lampY = l.lampY + tiltY;
        paint.look(0, 0, 1, tall);
        paint.show(views[i].canvas(), -1, -tall, 1, tall, 0.07f, 0.02f, 0.93f, 0.95f, 1, 0xEDDFC4, 0.62f);
        float shelf = cellY(0, tall) + rowOf(tall) * 0.75f, room = tall - top() - shelf, scale = 2.15f / room;
        // The climber, as large as the room above the shelves allows.
        paint.lay();
        float k = scale;
        paint.look(0, -shelf * k - 0.08f, k, tall * k);
        paint.stroke(Paint.SOFT, 0.1f, 0.0f, 0, 1.3f, 0.3f, 0x1A0C20, 0x1A0C20, 0.6f, 0);
        paint.stroke(Paint.KNIFE + 2, 0, -0.04f, 0.02f, 1.35f, 0.14f, l.rock[3], l.rock[4], 1, 0.6f);
        model.step(dt, none);
        tried = Math.max(0, tried - dt * 2);
        figure.wear = outfit;
        figure.draw(model, dt, time, 0.9f * (float) Math.sin(time * 0.6f), 1.6f);
        paint.lay();
        paint.look(0, 0, 1, tall);
        for (int kind = 0; kind < Gear.KINDS; kind++)
            for (int item = 0; item < Gear.EACH; item++) {
                float x = cellX(kind), y = cellY(item, tall), s = rowOf(tall) * 0.62f;
                boolean own = save.owns(kind, item), on = save.worn[kind] == item;
                if (on) for (int q = 0; q < 9; q++) {
                    float a = q * 0.698f + 0.2f, r = s * 0.78f;
                    paint.stroke(Paint.KNIFE + (q & 7), x + r * (float) Math.cos(a), y + r * (float) Math.sin(a), a + 1.57f, s * 0.58f, s * 0.17f, 0xFFE07A, 0xE9A92C, 1, 1);
                }
                if (own) paint.stroke(Paint.DAB + (kind + item) % 6, x, y, 0.2f * (kind % 3 - 1), s * 1.55f, s * 1.42f, 0xFBF0D8, 0xF1DDB6, 1, 0.5f);
                Gear.show(paint, kind, item, x, y, s * (on ? 1.02f : 0.94f), own ? 0 : 0.80f);
            }
        arrow(-0.87f, tall - top() - 0.13f, 0.13f);
    }

    private void wearTouch(Touch t) {
        if (t.what != UP) return;
        float tall = (float) h / w, x = t.x, y = t.y * tall;
        if (x < -0.68f && y > tall - top() - 0.32f) {
            sound.play(Sound.TAP, 0.6f, 1, -0.5f);
            go(MAP, lookOf(Math.round(at)));
            return;
        }
        for (int kind = 0; kind < Gear.KINDS; kind++)
            for (int item = 0; item < Gear.EACH; item++)
                if (Math.abs(x - cellX(kind)) < 0.159f && Math.abs(y - cellY(item, tall)) < rowOf(tall) / 2) {
                    if (!save.owns(kind, item)) {
                        sound.play(Sound.TAP, 0.25f, 0.6f, 0);
                        return;
                    }
                    save.worn[kind] = item;
                    dress();
                    store();
                    sound.play(Sound.WEAR, 0.7f, 1, 0);
                    device.tick(0.35f);
                }
    }
}
