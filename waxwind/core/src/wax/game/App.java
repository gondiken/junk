package wax.game;

import java.util.ArrayDeque;
import wax.audio.Sound;
import wax.gfx.Boats;
import wax.gfx.Cam;
import wax.gfx.Cloth;
import wax.gfx.Gl;
import wax.gfx.Ink;
import wax.gfx.Livery;
import wax.gfx.Paint;
import wax.gfx.Turtle;
import wax.gfx.World;
import wax.sim.Boat;
import wax.sim.Course;
import wax.sim.Helm;
import wax.sim.Polar;
import wax.sim.Race;
import wax.sim.Rival;
import wax.sim.Rules;
import wax.sim.U;
import wax.sim.Wind;

/** The pages of the game and what fingers do on them. Everything on a page is cloth, wax or a stamp. */
public final class App implements Race.Listener {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int HOME = 0, MAP = 1, KIT = 2, RACE = 3, RESULT = 4, SCHOOL = 5, TAUGHT = 6;

    private final Platform device;
    public final Sound sound = new Sound();
    public final Save save;
    private Gl g;
    private Cloth cloth;
    private World world;
    private Ink flat, flat2;
    private Paint signs, signs2;
    private int w = 1080, h = 2400;
    private float top = 40, bottom = 30, clock;
    private final float[] page = new float[16];

    public int at = HOME;
    public boolean paused;
    public Race race;
    private Boats.Look[] looks;
    private final Cam cam = new Cam();
    private final World.Show show = new World.Show();
    /** Which race is being sailed or looked at, and which sea the map shows. */
    private int number, sea;
    private float seaAt, drag;

    public App(Platform device) {
        this.device = device;
        save = Save.read(device.load());
        sound.soundOn = save.sound;
        sound.musicOn = save.music;
        number = save.race;
        sea = Journey.sea(number);
        seaAt = sea;
    }

    // ---- Called by the device -----------------------------------------------------------------------------------

    public synchronized void created(Gl g) {
        this.g = g;
        cloth = new Cloth(g);
        world = new World(g, cloth);
        flat = new Ink(g);
        flat2 = new Ink(g);
        signs = new Paint(g);
        signs2 = new Paint(g);
        if (race == null) {
            // The very first launch opens on the water.
            if (save.begun) open(HOME);
            else start(0);
        }
    }

    public synchronized void resized(int w, int h) {
        this.w = w;
        this.h = h;
        cloth.size(w, h);
        java.util.Arrays.fill(page, 0);
        page[0] = 2f / w;
        page[5] = -2f / h;
        page[10] = -1;
        page[12] = -1;
        page[13] = 1;
        page[15] = 1;
    }

    public void insets(float top, float bottom) {
        this.top = top;
        this.bottom = bottom;
    }

    public void foreground() { sound.away = false; }

    public synchronized void background() {
        sound.away = true;
        steer = -1;
        if (at == RACE && race.state != Race.WAIT) paused = true;
        store();
    }

    private void store() { device.save(save.text()); }

    public synchronized void back() {
        if (at == RACE) {
            if (!paused && race.state != Race.WAIT) paused = true;
            else if (lesson >= 0 && !onward) leave();
            else open(MAP);
        } else if (at == TAUGHT) {
            if (onward) open(MAP);
            else leave();
        }
        else if (at == HOME) device.exit();
        else if (at == RESULT) open(MAP);
        else open(HOME);
        sound.play("tap", 0.4f, 0.9f, 0);
    }

    private static final class Touch {
        int kind, id;
        float x, y;
    }

    private final ArrayDeque<Touch> touches = new ArrayDeque<Touch>();

    public void touch(int kind, int id, float x, float y) {
        Touch t = new Touch();
        t.kind = kind;
        t.id = id;
        t.x = x;
        t.y = y;
        synchronized (touches) { touches.add(t); }
    }

    // ---- Pages --------------------------------------------------------------------------------------------------

    public void open(int p) {
        at = p;
        paused = false;
        steer = -1;
        press = null;
        drag = 0;
        pageAge = 0;
        sound.music(1);
        sound.lively(1);
        sea = Journey.sea(number);
        seaAt = sea;
        lesson = -1;
        show.turtle = null;
        if (p != RACE && p != RESULT && p != TAUGHT) scene();
        show.fine = p != MAP && p != SCHOOL;
        if (p == KIT) kind = Math.max(0, kind);
    }

    private float pageAge;

    /** An empty sea with the player's boat for the pages outside a race. */
    private void scene() {
        Course c = new Course(8, new Course.Gate[]{new Course.Gate(0, 40000, 8, 0)}, new Course.Island[0], 40000);
        Wind wi = new Wind(6.6f, 5, 40, 8, 0.5f, c, 9);
        wi.open = true;
        race = new Race(c, wi, new float[0], 0, false, false);
        race.boats[0].place(0, 0, at == KIT ? 0.95f : 0.95f);
        race.boats[0].waiting = false;
        looks = new Boats.Look[]{new Boats.Look(livery(), 3)};
        show.you = null;
        show.gates = false;
        show.finger = false;
        show.hint = 0;
        cam.around = 0;
    }

    private Livery livery() { return Gear.livery(save.worn[0], save.worn[1], save.worn[2]); }

    /** Seconds the camera still flies down the course before the start. */
    private float fly, flown;
    private float ahead, leadX;
    private float[][] tracks;
    private int[] trackLength;
    private float trackWait, rankWait, over, heat;
    private int[] order;
    private float[] slots;
    private boolean fresh;
    private float idle;
    private boolean called;

    /** Opens a race; if the turtle has something to teach that helps in it, the lesson comes first. */
    public void start(int r) {
        number = r;
        save.race = r;
        if (save.coach && !rested) for (int n = 0; n < Lessons.COUNT; n++) if (!save.given[n] && Lessons.BEFORE[n] <= r) {
            teach(n, true);
            return;
        }
        rested = false;
        lesson = -1;
        begin(Journey.make(r, save.ease));
    }

    /** The lesson being given, or -1; whether a race waits behind it; and the turtle itself. */
    public int lesson = -1;
    private boolean onward, rested, leads, well;
    private int tries;
    private boolean giving;
    private String said = "", measured = "";
    private boolean faster;
    private final Turtle turtle = new Turtle();
    private Rival guide;
    private float wrong, sails, led, alone, met;

    public void learn(int n) {
        lesson = -1;
        teach(n, false);
    }

    private void teach(int n, boolean before) {
        tries = lesson == n && at == TAUGHT ? tries + 1 : 0;
        lesson = n;
        onward = before;
        begin(Lessons.make(n));
        guide = Lessons.guide(n, race);
        // It swims ahead the first time and whenever the last try went wrong.
        leads = tries == 0 || !well;
        led = 1;
        wrong = sails = alone = met = 0;
        turtle.lost();
        show.turtle = turtle;
    }

    /** From a lesson on to the race it was for, or back to the turtle's page. */
    private void leave() {
        // Skipped or sailed, it does not come again by itself.
        save.given[lesson] = true;
        store();
        if (onward) {
            rested = true;
            start(number);
        } else open(SCHOOL);
    }

    private int waters() { return lesson >= 0 ? Lessons.sea(lesson) : Journey.sea(number); }

    private void begin(Race made) {
        at = RACE;
        paused = false;
        steer = -1;
        press = null;
        pageAge = 0;
        race = made;
        for (int i = 0; i < race.course.gates.length; i++) race.route(i);
        race.listener = this;
        looks = new Boats.Look[race.boats.length];
        for (int i = 0; i < looks.length; i++) looks[i] = new Boats.Look(i == 0 ? livery() : Livery.RIVALS[(i - 1 + waters()) % 5], number * 7 + i * 11);
        tracks = new float[looks.length][1200];
        trackLength = new int[looks.length];
        books = new float[looks.length][600 * Race.CAUSES];
        foes = new float[looks.length];
        gains = null;
        why = "";
        whyFor = 0;
        tip = -1;
        show.turtle = null;
        show.early = lesson == Lessons.CROSS;
        order = race.order();
        word = "";
        held = slack = stole = wordShown = 0;
        slots = new float[looks.length];
        for (int i = 0; i < order.length; i++) slots[order[i]] = i;
        show.you = race.boats[0];
        show.gates = true;
        show.fine = false;
        show.finger = false;
        show.hint = 0;
        // The first race starts right at the boat; later ones are shown from the finish to the start.
        called = false;
        speed = lesson >= 0 ? 0.7f : SPEED[save.pace];
        fly = flown = save.begun ? 2.2f : 0;
        over = 0;
        idle = 0;
        ahead = race.course.gates[0].y > 6 ? 1 : -1;
        leadX = 0;
        heat = 0;
        placeHeld = 0;
        world.ripple(0, 1e6f);
        blanket = 0;
        cam.around = 0;
        sound.music(0);
        sound.lively(0.1f);
        aim(0.01f, true);
    }

    // ---- Events of the race -------------------------------------------------------------------------------------

    @Override
    public void event(int k, Boat b, float x, float y) {
        boolean me = b == race.boats[0];
        float d = b == null ? 0 : U.sqrt((x - race.boats[0].x) * (x - race.boats[0].x) + (y - race.boats[0].y) * (y - race.boats[0].y));
        float near = U.sat(1.2f - d / 40), pan = U.clamp((x - race.boats[0].x) / 40, -0.7f, 0.7f);
        switch (k) {
            case Race.GO:
                sound.play("go", 0.7f, 1, 0);
                buzz(0.6f);
                break;
            case Race.BEAT: sound.play("beat", 0.55f, race.clock < 3 ? 1.25f : 1, 0); break;
            case Race.EARLY:
                sound.play("foul", 0.7f, 1, 0);
                buzz(0.8f);
                break;
            case Race.TACK:
                sound.play("tack", 0.5f * near, me ? 1 : 0.92f, pan);
                if (me) buzz(0.2f);
                break;
            case Race.GATE:
                if (me) {
                    // Each gate rings a little higher than the one before it.
                    int gone = race.leg(b);
                    sound.play("gate", 0.55f, 1 + 0.10f * gone / race.course.gates.length, 0);
                    world.ripple(x, y);
                    buzz(0.5f);
                    looks[0].cheer = 0.5f;
                }
                break;
            case Race.BUMP:
                sound.play("bump", 0.75f * near, 0.95f, pan);
                world.splash(x, y, 14);
                if (me || d < 7) buzz(0.9f);
                break;
            case Race.GROUND:
                sound.play("ground", 0.7f * near, 1, pan);
                world.splash(x, y, 9);
                if (me) buzz(0.9f);
                break;
            case Race.FOUL:
                if (me) sound.play("foul", 0.7f, 1, 0);
                else sound.play("splash", 0.45f * near, 1, pan);
                world.splash(b.x, b.y, 10);
                break;
            case Race.FINISH:
                int i = race.index(b);
                if (!me) {
                    looks[i].cheer = 1;
                    break;
                }
                if (lesson >= 0) {
                    sound.play("gate", 0.6f, 1.2f, 0);
                    looks[0].cheer = 1;
                    break;
                }
                int p = race.place[0];
                // Glad of a place in the front half; behind that the head goes down a little.
                boolean well = p * 2 <= looks.length;
                looks[0].cheer = p == 1 ? 1.6f : well ? 0.8f : 0;
                looks[0].glum = well ? 0 : 1;
                sound.play(p == 1 ? "win" : "done", 0.75f, 1, 0);
                buzz(1);
                fresh = p == 1 && save.best[number] != 1;
                if (save.best[number] == 0 || p < save.best[number]) save.best[number] = p;
                save.begun = true;
                store();
                break;
            default:
        }
    }

    private void buzz(float s) { if (save.buzz) device.tick(s); }

    // ---- Fingers ------------------------------------------------------------------------------------------------

    private int steer = -1, second = -1;
    private float sx, sy, px, py, pinch, downX, downY, zoomFrom;
    private boolean pinched;
    private Button press;

    private static final class Button {
        float x, y, r;
        int what, arg;
        Button(float x, float y, float r, int what, int arg) {
            this.x = x;
            this.y = y;
            this.r = r;
            this.what = what;
            this.arg = arg;
        }
    }

    private final java.util.ArrayList<Button> buttons = new java.util.ArrayList<Button>();

    private Button find(float x, float y) {
        Button best = null;
        float d = 1e9f;
        for (Button b : buttons) {
            float e = U.sqrt((b.x - x) * (b.x - x) + (b.y - y) * (b.y - y)) / b.r;
            if (e < 1.25f && e < d) {
                d = e;
                best = b;
            }
        }
        return best;
    }

    private void handle(Touch t) {
        if (at == RACE && !paused) {
            helm(t);
            return;
        }
        if (t.kind == DOWN) {
            downX = px = t.x;
            downY = py = t.y;
            steer = t.id;
            press = find(t.x, t.y);
        } else if (t.kind == MOVE && t.id == steer) {
            px = t.x;
            py = t.y;
            if (at == MAP) {
                if (U.abs(px - downX) > w * 0.03f) press = null;
                if (press == null) drag = px - downX;
            } else if (press != null && find(px, py) != press) press = null;
        } else if (t.kind == UP && t.id == steer) {
            if (at == MAP && press == null && U.abs(drag) > w * 0.10f) turn(drag > 0 ? -1 : 1);
            drag = 0;
            steer = -1;
            Button b = press;
            press = null;
            if (b != null) act(b);
        } else if (t.kind == CANCEL) {
            press = null;
            drag = 0;
            steer = -1;
        }
    }

    private void turn(int d) {
        int s = Math.max(0, Math.min(Journey.SEAS - 1, sea + d));
        if (s == sea) return;
        sea = s;
        number = furthest(sea);
        sound.play("cloth", 0.5f, 1, 0);
    }

    private void helm(Touch t) {
        if (t.kind == DOWN) {
            if (t.x > w * 0.84f && t.y < top + w * 0.17f) {
                paused = true;
                pageAge = 0;
                steer = second = -1;
                sound.play("tap", 0.4f, 1, 0);
                return;
            }
            if (t.x > w * 0.84f && t.y < top + w * (lesson < 0 ? 0.30f : 0.215f)) {
                if (lesson < 0) act(new Button(0, 0, 1, PACE, 0));
                else if (onward) act(new Button(0, 0, 1, ON, 0));
                return;
            }
            if (fly > 0) {
                // A touch during the flight goes straight to the boat, and already steers.
                fly = Math.min(fly, 0.35f);
            }
            // Even the shortest tap starts the race.
            called = true;
            if (steer < 0) {
                steer = t.id;
                sx = t.x;
                sy = t.y;
                pinched = false;
            } else if (second < 0) {
                second = t.id;
                px = t.x;
                py = t.y;
                pinch = Math.max(w * 0.05f, U.sqrt((px - sx) * (px - sx) + (py - sy) * (py - sy)));
                zoomFrom = save.zoom;
                pinched = true;
            }
        } else if (t.kind == MOVE) {
            if (t.id == steer) {
                sx = t.x;
                sy = t.y;
            } else if (t.id == second) {
                px = t.x;
                py = t.y;
            }
            if (second >= 0) save.zoom = U.clamp(zoomFrom * pinch / Math.max(w * 0.05f, U.sqrt((px - sx) * (px - sx) + (py - sy) * (py - sy))), 0.6f, 1.6f);
        } else if (t.kind == CANCEL) {
            steer = second = -1;
        } else {
            if (t.id == steer) {
                steer = second;
                sx = px;
                sy = py;
                second = -1;
            } else if (t.id == second) second = -1;
        }
    }

    private static final int GO = 1, AGAIN = 2, TO_MAP = 3, TO_KIT = 4, TO_HOME = 5, SOUND = 6, MUSIC = 7, BUZZ = 8, PICK = 9, KIND = 10, WEAR = 11, RESUME = 12, SEA = 13, EASE = 14, PRIZE = 15, SEEK = 16, PACE = 17, COACH = 18, TO_SCHOOL = 19, LEARN = 20, ON = 21;

    private int kind, tryOn = -1;
    private float tryFor;

    private void act(Button b) {
        sound.play("tap", 0.45f, 1, 0);
        buzz(0.25f);
        switch (b.what) {
            case GO: if (save.open(b.arg)) start(b.arg); break;
            case AGAIN:
                if (lesson >= 0) teach(lesson, onward);
                else {
                    rested = true;
                    start(number);
                }
                break;
            case COACH: save.coach = b.arg == 0; store(); break;
            case TO_SCHOOL: open(SCHOOL); break;
            case LEARN:
                if (at == RESULT) {
                    // The next race waits behind it.
                    if (save.passed(number) && number + 1 < Journey.RACES) number++;
                    lesson = -1;
                    teach(b.arg, true);
                } else learn(b.arg);
                break;
            case ON: leave(); break;
            case TO_MAP:
                if (lesson >= 0) {
                    open(onward ? MAP : SCHOOL);
                    break;
                }
                // From home the map opens where the big button leads.
                if (at == HOME) number = onward();
                open(MAP);
                break;
            case TO_KIT: open(KIT); break;
            case TO_HOME: open(HOME); break;
            case RESUME: paused = false; steer = -1; break;
            case SOUND: sound.soundOn = save.sound = !save.sound; store(); break;
            case MUSIC: sound.musicOn = save.music = !save.music; store(); break;
            case BUZZ: save.buzz = !save.buzz; buzz(0.6f); store(); break;
            case PACE: save.pace = (save.pace + 1) % 3; save.told = true; store(); break;
            case EASE: save.ease = (save.ease + 1) % 3; store(); break;
            case PICK:
                if (number == b.arg && save.open(b.arg)) start(b.arg);
                else number = b.arg;
                break;
            case SEEK:
                number = b.arg;
                open(MAP);
                break;
            case SEA: turn(b.arg - sea); break;
            case KIND: kind = b.arg; tryOn = -1; break;
            case WEAR:
                if (save.owns(b.arg)) {
                    save.worn[Gear.ALL[b.arg].kind] = b.arg;
                    tryOn = -1;
                    store();
                } else {
                    // What is not won yet can be held against the boat for a moment.
                    tryOn = b.arg;
                    tryFor = 2.5f;
                }
                dress();
                sound.play("cloth", 0.5f, 1.1f, 0);
                break;
            case PRIZE:
                save.worn[Gear.ALL[b.arg].kind] = b.arg;
                store();
                looks[0].livery = livery();
                sound.play("cloth", 0.5f, 1.1f, 0);
                worn = true;
                break;
            default:
        }
    }

    private boolean worn;

    private void dress() {
        int[] q = save.worn.clone();
        if (tryOn >= 0) q[Gear.ALL[tryOn].kind] = tryOn;
        looks[0].livery = Gear.livery(q[0], q[1], q[2]);
    }

    // ---- Time ---------------------------------------------------------------------------------------------------

    private float blanket;
    private final float[] xy = new float[2];

    public synchronized void frame(float dt) {
        dt = Math.min(dt, 0.05f);
        while (true) {
            Touch t;
            synchronized (touches) { t = touches.poll(); }
            if (t == null) break;
            handle(t);
        }
        clock += dt;
        pageAge += dt;
        if (at == RACE || at == RESULT || at == TAUGHT) sail(dt);
        else idle(dt);
        if (at != RACE || show.turtle == null || paused) turtle.move(dt);
        draw();
    }

    private void idle(float dt) {
        race.step(dt);
        Boat b = race.boats[0];
        looks[0].greet = at == MAP || at == SCHOOL ? 0 : U.step(-0.2f, 0.3f, U.sin(clock * 0.55f + 1.2f));
        // At home the boat wanders gently from one side of the wind to the other.
        b.hug = 0;
        float q = U.sin(clock * 0.13f);
        b.aim = at == KIT ? b.airFrom + 1.15f : b.airFrom + (q > 0 ? 1.0f : -1.0f) * (1.05f + 0.25f * U.sin(clock * 0.3f));
        if (tryFor > 0 && (tryFor -= dt) <= 0) {
            tryOn = -1;
            dress();
        }
        if (at == MAP || at == SCHOOL) {
            cam.width = 40;
            cam.slant = 0.80f;
            cam.around = 0;
            cam.x = b.x + 60;
            cam.y = b.y + 30;
        } else {
            cam.slant = 0.62f;
            // On a short screen the boat is seen from farther off, so that all of the sail stays in the picture.
            float wide = (at == KIT ? 10.5f : 13.5f) * Math.max(1, w / (0.46f * h) * 1.06f);
            cam.width = wide;
            float H = wide * h / w / U.sin(cam.slant);
            // Seen from the windward side, where the sailor sits and nothing hides the face.
            cam.around = BESIDE;
            float off = (at == KIT ? -H * 0.235f : -H * 0.02f) + 1.2f;
            cam.x = b.x + U.sin(cam.around) * off;
            cam.y = b.y + U.cos(cam.around) * off;
        }
        if (at == MAP || at == SCHOOL) { b.x = 0; b.y = 0; }
        race.wind.eyeX = cam.x;
        race.wind.eyeY = cam.y;
        seaAt += (sea - drag / w * 0.9f - seaAt) * U.ease(dt, 0.10f);
        seaAt = U.clamp(seaAt, -0.12f, Journey.SEAS - 0.88f);
        cam.set(w, h);
        looks[0].from = cam.around + U.PI;
        world.step(race, looks, cam, dt);
        if (at != MAP && at != SCHOOL) sound.work(b, dt * 0.6f);
    }

    /** How much faster than life the three speeds are. */
    public static final float[] SPEED = {1, 1.6f, 2.3f};
    private float speed = 1;
    /** How long a finger has lain still, where, and how many gates were behind when it came to rest. */
    private float rest = -1, restX, restY;
    private int restLeg;
    /** Seconds of play since the start, as the player felt them. */
    private float felt, apart;

    private boolean tight, helped;
    private float cueAge;

    /** Whether a boat is about to cross the finishing line. */
    private boolean near(Boat b, float far) {
        int last = race.course.gates.length - 1;
        Course.Gate q = race.course.gates[last];
        return race.leg(b) == last && U.abs(q.across(b.x, b.y)) < far && U.abs(q.along(b.x, b.y)) < q.half + 6;
    }

    /** Two boats come to the finishing line side by side: time slows and the view comes closer, until the player is in. */
    private boolean tight() {
        Boat b = race.boats[0];
        if (!near(b, 11)) return false;
        Course.Gate q = race.course.gates[race.course.gates.length - 1];
        for (int i = 1; i < race.boats.length; i++) {
            Boat o = race.boats[i];
            float dx = o.x - b.x, dy = o.y - b.y;
            if (race.place[i] == 0 && near(o, 16) && dx * dx + dy * dy < 13 * 13 && q.across(o.x, o.y) * q.across(b.x, b.y) > 0) return true;
        }
        return false;
    }

    private void sail(float dt) {
        final float real = dt;
        if (paused) return;
        Boat b = race.boats[0];
        if (fly > 0) fly -= dt;
        boolean down = steer >= 0 && !pinched && at == RACE;
        if (called && fly <= 0.35f && race.state == Race.WAIT) race.begin();
        show.finger = false;
        if (down && race.place[0] == 0) {
            idle = 0;
            cam.water(sx, sy, xy);
            float dx = xy[0] - b.x, dy = xy[1] - b.y;
            // A finger the view has left behind: the gate it pointed at is passed, or the boat has come up to it.
            if (U.abs(sx - restX) + U.abs(sy - restY) > w * 0.03f || rest < 0) {
                restX = sx;
                restY = sy;
                rest = 0;
                restLeg = race.leg(b);
            } else rest += dt;
            boolean here = dx * dx + dy * dy < 25;
            helped = lesson < 0 && (number < 3 && rest > 1.5f && (here || race.leg(b) != restLeg && rest > 2.5f) || number < 2 && rest > 9);
            if (helped) {
                Helm.alone(race, b);
                show.finger = true;
            } else if (here) {
                // Right under the finger there is no direction to read, so the boat keeps its course.
                show.finger = true;
            } else {
                int side = b.hug;
                Helm.point(b, Helm.into(race, b, (float) Math.atan2(dx, dy), race.done >= race.boats.length - 1 ? 0.9f : lesson >= 0 ? 0.2f : Journey.reach(number)));
                // Up the wind the player chooses when to turn: a finger that only rests never turns the boat over.
                if ((number > 2 || lesson >= 0) && rest > 0.7f && side != 0 && b.hug == -side) Helm.close(b, side);
                show.finger = true;
            }
        } else if (race.state != Race.WAIT && race.place[0] == 0) {
            idle += dt;
            // Once everybody else is home the sailor brings a boat nobody steers in as well.
            if (lesson < 0 && idle > (race.done >= race.boats.length - 1 ? 3 : Journey.patience(number))) Helm.alone(race, b);
        }
        if (!down) {
            rest = -1;
            helped = lesson < 0 && idle > Journey.patience(number);
        }
        // The button that sets the speed is shown once, in the first race after the very first, when nothing else is being said.
        if (race.state != Race.SAIL || race.place[0] > 0) cueAge = 0;
        else if (cueAge > 0) {
            if ((cueAge += dt) > 6 && !save.told) {
                save.told = true;
                store();
            }
        } else if (lesson < 0 && number > 0 && !save.told && race.time - sailedFrom > 9 && word.isEmpty()) cueAge = 0.001f;
        tight = race.place[0] == 0 && race.state == Race.SAIL && (tight ? near(race.boats[0], 18) : tight());
        b.skill = race.place[0] == 0 && helped && Math.max(idle, rest) > 6 ? 0.62f : 1;
        if (steer < 0) pinched = false;
        // The chosen speed holds while one races; the finish is seen at its own pace.
        speed += ((race.place[0] > 0 ? 1 : tight ? 0.75f : lesson >= 0 ? (race.state == Race.SAIL && sails < 4 || wrong > 0.7f ? 0.6f : 1.15f) : SPEED[save.pace]) - speed) * U.ease(dt, 0.25f);
        if (race.state != Race.SAIL) felt = 0;
        else if (race.place[0] == 0) felt += dt;
        // Behind the result the others are brought home quickly, so that the lead can be told.
        dt *= at == RESULT && race.gap() < 0 && pageAge < 12 ? 5 : speed;
        race.step(dt);
        if (lesson >= 0 && at == RACE) lead(dt);
        if (race.place[0] > 0 && lesson < 0) reckon();
        if (race.place[0] > 0) {
            over += dt;
            b.hug = 0;
            b.aim = b.airFrom + (b.x > 0 ? 1.5f : -1.5f);
            if (over > 7) b.waiting = true;
            looks[0].greet = 1;
            if (at == RACE && (over > (lesson >= 0 ? 1.6f : 3.4f) || over > 0.9f && steer >= 0)) {
                at = lesson >= 0 ? TAUGHT : RESULT;
                pageAge = 0;
                if (lesson >= 0) judge();
                order = race.order();
                worn = false;
                steer = -1;
                press = null;
                sound.play("cloth", 0.6f, 0.9f, 0);
            }
        } else record(dt);
        // The first touch is invited by a print of a finger where the course leads.
        show.hint += ((race.state == Race.WAIT && fly <= 0 && pageAge > 0.5f ? 1 : 0) - show.hint) * U.ease(dt, 0.15f);
        if (show.hint < 0.02f) show.hint = 0;
        Course.Gate n = race.course.gates[0];
        float gx = n.x - b.x, gy = n.y - b.y, off = U.wrap((float) Math.atan2(gx, gy)), way = U.abs(off) < 0.9f ? 0.95f * (off < 0 ? -1 : 1) : off;
        // In a lesson the finger lies on the way to the turtle.
        if (lesson >= 0 && race.state == Race.WAIT) way = (float) Math.atan2(turtle.x - b.x, turtle.y - b.y);
        show.hintX = b.x + U.sin(way) * (lesson >= 0 ? 8.5f : 15);
        show.hintY = b.y + U.cos(way) * (lesson >= 0 ? 8.5f : 15);

        aim(real, false);
        looks[0].from = cam.around + U.PI;
        world.step(race, looks, cam, dt);
        sound.work(b, real);
        music(real);
        speak(real);
        if ((rankWait -= real) < 0 && at == RACE) {
            rankWait = 0.4f;
            int[] o = race.order();
            // Boats side by side do not swap places on the rope with every breath.
            order = o;
        }
        for (int i = 0; i < order.length; i++) slots[order[i]] += (i - slots[order[i]]) * U.ease(real, 0.22f);
    }

    private void music(float dt) {
        Boat b = race.boats[0];
        float near = 0;
        boolean covers = false;
        for (int i = 1; i < race.boats.length; i++) {
            Boat o = race.boats[i];
            float d = U.sqrt((o.x - b.x) * (o.x - b.x) + (o.y - b.y) * (o.y - b.y));
            near = Math.max(near, U.sat(1.3f - d / 35));
            // Is it our lee that lies on them?
            float ax = b.mine.ax, ay = b.mine.ay, dx = o.x - b.mine.x, dy = o.y - b.mine.y, al = dx * ax + dy * ay, q = U.abs(dx * ay - dy * ax);
            if (al > 2 && al < 26 && q < 2.4f + 0.08f * al && o.lee > 0.25f && race.place[i] == 0) covers = true;
        }
        if (race.state == Race.SAIL && race.place[0] == 0) {
            // Taking somebody's wind is told once each time it happens.
            if (covers && blanket <= 0) {
                stole = 2.2f;
                sound.play("steal", 0.4f, 1, 0);
                buzz(0.35f);
            }
            blanket = covers ? 2.5f : blanket - dt;
        }
        int left = race.course.gates.length - Math.max(0, race.passed[0]);
        float want = race.state == Race.WAIT ? 0.08f : race.state == Race.COUNT ? 0.32f : 0.30f + 0.30f * near + (left <= 1 ? 0.30f : 0) + 0.12f * U.sat((b.speed - 5) / 3);
        if (at == RESULT || at == TAUGHT) want = 0.35f;
        heat += (want - heat) * U.ease(dt, 1.2f);
        sound.lively(heat);
    }

    private void record(float dt) {
        if (race.state == Race.WAIT || (trackWait -= dt) > 0) return;
        trackWait = 0.5f;
        for (int i = 0; i < tracks.length; i++) {
            int n = trackLength[i];
            if (n + 2 > tracks[i].length || race.place[i] > 0) continue;
            tracks[i][n] = race.boats[i].x;
            tracks[i][n + 1] = race.boats[i].y;
            System.arraycopy(race.lost[i], 0, books[i], n / 2 * Race.CAUSES, Race.CAUSES);
            trackLength[i] = n + 2;
        }
        if (race.state == Race.SAIL) swaps();
    }

    // ---- What made the difference --------------------------------------------------------------------------------

    /** What every boat had lost by each cause at each step of its track. */
    private float[][] books;
    /** For each rival, how far the player is ahead of it as last told: below zero behind. */
    private float[] foes;
    /** Against whom the race was decided, by what, the tip for it, and where on the tracks most of it happened. */
    private float[] gains;
    private int foe, decided, tip, spot;
    private String why = "";
    private float whyFor;

    /** When the player and a rival change places, the reason of the last quarter of a minute is told. */
    private void swaps() {
        int n = trackLength[0] / 2 - 1;
        if (n < 16 || race.place[0] > 0) return;
        float me = race.left(0);
        for (int i = 1; i < race.boats.length; i++) {
            float d = race.left(i) - me;
            // A place counts as changed once there is a clear second between the two.
            if (race.place[i] > 0 || U.abs(d) < 1 || d > 0 == foes[i] > 0 && foes[i] != 0) continue;
            boolean first = foes[i] == 0;
            foes[i] = d;
            if (first || !save.coach || lesson >= 0 || whyFor > 0) continue;
            int from = Math.max(0, n - 32) * Race.CAUSES, best = -1;
            float all = 0, most = 0.8f;
            for (int c = 0; c < Race.CAUSES; c++) {
                float now = race.lost[i][c] - race.lost[0][c] - books[i][from + c] + books[0][from + c];
                if (d < 0) now = -now;
                if (now > 0) all += now;
                if (now > most) {
                    most = now;
                    best = c;
                }
            }
            String t = best < 0 || most < 0.45f * all ? null : d > 0 ? Reasons.PASS[best] : Reasons.PASSED[best];
            if (t != null && best == Race.WATER) {
                // Did the one gain by dark water, or the other lose by pale?
                int a = d > 0 ? 0 : i, z = d > 0 ? i : 0;
                if (race.lost[z][best] - books[z][from + best] > books[a][from + best] - race.lost[a][best]) t = d > 0 ? "Passed: they had pale water!" : "Pale water made you slow";
            }
            if (t == null) continue;
            why = t;
            whyFor = 6;
        }
    }

    /** Once the race is decided: against the boat next to the player, what gained and what lost the most, and where. */
    private void reckon() {
        if (gains != null) return;
        // A winner is told at once, against the boat then nearest to the line.
        int other = -1;
        float near = 1e9f;
        for (int i = 1; i < race.boats.length; i++) {
            if (race.place[0] == 1 ? race.left(i) < near : race.place[i] == 1) {
                other = i;
                near = race.left(i);
            }
        }
        if (other > 0) {
            int i = other;
            foe = i;
            apart = race.place[0] == 1 ? Math.max(0.1f, race.time - race.finish[0] + near) : race.finish[0] - race.finish[i];
            gains = Reasons.gained(race, i);
            boolean won = race.place[0] == 1;
            decided = -1;
            // A quicker boat is nobody's merit, so it only counts as the reason when it far outweighs the others.
            for (int c = 0; c < gains.length; c++) if (c != Race.CREW && (won ? gains[c] : -gains[c]) > (decided < 0 ? 0.34f : won ? gains[decided] : -gains[decided])) decided = c;
            if ((won ? gains[Race.CREW] : -gains[Race.CREW]) > (decided < 0 ? 0.34f : 2 * U.abs(gains[decided]))) decided = Race.CREW;
            tip = Reasons.tip(gains, save.tip, number);
            if (save.coach) {
                save.tip = tip;
                store();
            }
            spot = -1;
            int n = Math.min(trackLength[0], trackLength[i]) / 2;
            float most = 0.5f;
            if (decided >= 0) for (int k = 12; k < n; k++) {
                int a = (k - 12) * Race.CAUSES + decided, b = k * Race.CAUSES + decided;
                float d = books[i][b] - books[0][b] - books[i][a] + books[0][a];
                if (!won) d = -d;
                if (d > most) {
                    most = d;
                    spot = k - 6;
                }
            }
        }
    }

    /** In a lesson the turtle swims ahead of the boat on the course it would take, and calls when the player should turn. */
    private void lead(float dt) {
        Boat b = race.boats[0];
        if (race.state == Race.WAIT) {
            float h = lesson == Lessons.START ? 1.75f : guide.advise(race, 0.02f);
            turtle.follow(b.x + U.sin(h) * 14, b.y + U.cos(h) * 14, h, dt);
            show.up = leads ? 1 : 0;
            return;
        }
        if (race.state == Race.SAIL) sails += dt;
        // It never lasts long, whatever the player does.
        boolean last = race.place[1] > 0 && lesson != Lessons.CROSS && lesson != Lessons.START && race.time > race.finish[1] + 9;
        if ((sails > 75 || last) && race.place[0] == 0) {
            at = TAUGHT;
            pageAge = 0;
            judge();
            return;
        }
        float h = race.state == Race.COUNT ? waitFor(b) : lesson == Lessons.CROSS ? around(b) : guide.advise(race, dt);
        turtle.follow(b.x + U.sin(h) * 11, b.y + U.cos(h) * 11, h, dt);
        // Most of the way it leads; then the player goes on alone.
        if (tries == 0 && sails > 14 && race.left(0) < 8 && lesson != Lessons.CROSS && lesson != Lessons.PALE && led > 0) {
            led = 0;
            alone = 4;
        }
        alone -= dt;
        show.up += ((leads && led > 0 && race.place[0] == 0 ? 1 : 0) - show.up) * U.ease(dt, 0.25f);
        boolean mine = U.wrap(b.airFrom - b.heading) > 0, its = U.wrap(b.airFrom - h) > 0;
        if (lesson == Lessons.CROSS && (world.yield || world.clear)) {
            met = 1.5f;
            giving = world.yield;
        } else met -= dt;
        wrong = met <= 0 && leads && led > 0 && race.state == Race.SAIL && race.place[0] == 0 && mine != its && U.abs(U.wrap(h - b.heading)) > 0.9f ? wrong + dt : 0;
    }

    /** Straight to the gate, but behind a boat that goes first. */
    private float around(Boat b) {
        Course.Gate t = race.next(b);
        float x = t == null ? b.x : t.x, y = t == null ? b.y : t.y;
        if (world.yield) for (int i = 1; i < race.boats.length; i++) {
            Boat o = race.boats[i];
            if (!Rules.yields(b, o) || !b.near(o, 40)) continue;
            x = o.x - U.sin(o.heading) * 17;
            y = o.y - U.cos(o.heading) * 17;
            break;
        }
        float h = (float) Math.atan2(x - b.x, y - b.y), up = Polar.up(b.airSpeed), off = U.wrap(h - b.airFrom);
        return U.abs(off) < up ? b.airFrom + (off < 0 ? -up : up) : h;
    }

    /** Before a start with beads: slowly along behind the line, then up to it on the same side of the wind, so as to meet it on time. */
    private float waitFor(Boat b) {
        float v = Math.max(1.6f, Math.min(b.speed + 1.2f, 0.95f * Polar.speed(Polar.up(b.airSpeed), b.airSpeed)) * 0.62f);
        boolean soon = (-b.y - 0.5f) / v + 0.5f < race.clock;
        return b.airFrom + (b.x > 17 ? -1 : 1) * (soon ? 1.75f : Polar.up(b.airSpeed));
    }

    private void judge() {
        well = race.place[0] > 0 && Lessons.well(lesson, race);
        said = Lessons.verdict(lesson, race, well);
        measured = "";
        faster = false;
        // The two times, so that the reward of the idea can be seen.
        if (race.place[0] > 0 && lesson == Lessons.START) measured = "Across " + tenths(race.lost[0][Race.START]) + " s after the last bead";
        else if (race.place[0] > 0 && lesson != Lessons.CROSS) {
            float me = race.finish[0], it = race.place[1] > 0 ? race.finish[1] : race.time + race.left(1);
            faster = it > me;
            measured = tenths(Math.max(0.1f, U.abs(it - me))) + (it > me ? " s before the other boat" : " s behind the other boat");
        }
        save.given[lesson] = true;
        if (well && Lessons.used(lesson, race)) save.learnt[lesson] = true;
        store();
        sound.play(well ? "win" : "done", 0.6f, 1, 0);
        press = null;
        steer = -1;
    }

    private static final float BESIDE = 2.75f, WIDE = 32;

    /** Where the camera looks: at the boat with more water on the side it is sailing to, or along the course before the start. */
    private void aim(float dt, boolean jump) {
        Boat b = race.boats[0];
        Course.Gate n = race.next(b);
        float gx = n == null ? b.x : n.x, gy = n == null ? b.y : n.y;
        float want = U.clamp((gy - b.y) / 22, -1, 1);
        if (race.state == Race.COUNT || race.holds(b)) want = race.course.gates[0].y > 6 ? 1 : -1;
        ahead += (want - ahead) * (jump ? 1 : U.ease(dt, 0.9f));
        float wide = at == RESULT || at == TAUGHT ? 38 : race.place[0] > 0 ? 10 : WIDE * save.zoom * (tight ? 0.80f : 1), H = wide * h / w / U.sin(cam.slant);
        float side = U.clamp((gx - b.x) * 0.22f, -wide * 0.20f, wide * 0.20f);
        leadX += (side - leadX) * (jump ? 1 : U.ease(dt, 0.8f));
        cam.width += (wide - cam.width) * (jump ? 1 : U.ease(dt, race.place[0] > 0 || tight || cam.width < wide * 0.98f && second < 0 ? 0.5f : 0.12f));
        cam.x = b.x + leadX * cam.width / WIDE;
        cam.y = b.y + ahead * cam.width / wide * H * (race.place[0] > 0 ? 0.03f : ahead > 0 ? 0.155f : 0.105f) + 0.8f;
        inside();
        // After the finish the view goes round to the windward side, where the crew cheers.
        boolean near = race.place[0] > 0 && at == RACE;
        float turn = jump ? 1 : U.ease(dt, 0.55f);
        cam.around += ((near ? BESIDE : 0) - cam.around) * turn;
        cam.slant += ((near ? 0.62f : 0.80f) - cam.slant) * turn;
        if (near) {
            float t = U.sat(over / 1.2f);
            cam.x = U.mix(cam.x, b.x, t);
            cam.y = U.mix(cam.y, b.y + 0.8f * U.cos(cam.around), t);
        }
        if (fly > 0) {
            // From the last gate back to the first and the start, wide at first.
            float k = U.sat(1 - fly / flown), e = k * k * (3 - 2 * k), fx = 0, fy = 0, all = 0;
            Course c = race.course;
            int m = c.gates.length;
            float p = (1 - e) * m;
            int i = Math.min(m - 1, (int) p);
            float f = p - i, ax = i == 0 ? cam.x : c.gates[i - 1].x, ay = i == 0 ? cam.y : c.gates[i - 1].y;
            fx = U.mix(ax, c.gates[i].x, f);
            fy = U.mix(ay, c.gates[i].y, f);
            float wideFly = U.mix(wide, Math.max(wide, 62), U.sin(U.PI * Math.min(1, k * 1.0f + 0.15f)));
            cam.x = fx;
            cam.y = fy;
            cam.width = wideFly;
            inside();
        }
        cam.set(w, h);
    }

    /** Keeps the view on the cloth: a little of its hem shows at an edge, never the dark beyond it. */
    private void inside() {
        Course c = race.course;
        float H = cam.width * h / w / U.sin(cam.slant), lo = c.bottom - 9 + H * 0.46f, hi = c.top + 17 - H * 0.54f, rim = c.side + 6 - cam.width * 0.52f;
        cam.y = lo < hi ? U.clamp(cam.y, lo, hi) : (lo + hi) / 2;
        if (rim > 0) cam.x = U.clamp(cam.x, -rim, rim);
    }

    // ---- Pictures -----------------------------------------------------------------------------------------------

    private void draw() {
        int s = at == RACE || at == RESULT || at == TAUGHT ? waters() : 0;
        if (at == RACE || at == RESULT || at == TAUGHT) cloth.dyes(s);
        else {
            float q = U.clamp(seaAt, 0, Journey.SEAS - 1);
            int a = Math.min(Journey.SEAS - 2, (int) q);
            cloth.mix(a, a + 1, U.step(0, 1, q - a));
        }
        flat.clear();
        flat2.clear();
        signs.clear();
        signs2.clear();
        buttons.clear();
        switch (at) {
            case HOME: home(); break;
            case MAP: map(); break;
            case KIT: kit(); break;
            case RESULT: result(); break;
            case SCHOOL: school(); break;
            case TAUGHT: taught(); break;
            default: if (paused) pausePage(); else hud();
        }
        cloth.begin();
        world.draw(race, looks, cam, show);
        g.depth(false, false);
        g.cull(false);
        g.blend(Gl.OFF);
        flat.draw(cloth, page, 0);
        g.blend(Gl.ALPHA);
        signs.draw(cloth, page);
        g.blend(Gl.OFF);
        flat2.draw(cloth, page, 0);
        g.blend(Gl.ALPHA);
        signs2.draw(cloth, page);
        cloth.show(at == HOME || at == KIT ? 2.4f : 1.9f);
    }

    private static final float[] INK = {1.15f, 0.45f, 0.35f}, SHUT = {0.30f, 0.12f, 0.06f};

    /** A stamped sun with a sign in it: every button of the game. */
    private void seal(Paint p, String sign, float x, float y, float r, float[] d, int what, int arg, float turn, int area) {
        Button b = new Button(x, y, r, what, arg);
        boolean on = press != null && press.what == what && press.arg == arg;
        if (what > 0) buttons.add(b);
        float k = on ? 0.90f : 1;
        // An older stamp, dried at the edges, lies under the fresh one.
        p.wax(1);
        p.sign("seal", x, y, 0, r * 1.16f * k, 0.1f, true, 0.05f, area);
        p.dye(d[0], d[1], d[2], 1);
        p.sign("seal", x, y, 0, r * 1.05f * k, 0.1f, true, 0, area + 1);
        p.wax(1);
        p.sign(sign, x, y, 0, r * 0.62f * k, turn, true, 0.02f, 0);
    }

    private void sign(Paint p, String sign, float x, float y, float r, boolean lit, int what, int arg) {
        buttons.add(new Button(x, y, r * 1.5f, what, arg));
        p.dye(INK[0], INK[1], INK[2], 0.75f);
        p.sign(sign, x, y, 0, r * 1.06f, 0, true, 0.13f, 0);
        p.wax(lit ? 1 : 0.30f);
        p.sign(sign, x, y, 0, r, 0, true, 0, 0);
    }

    /** A cloth hanging from a rope, moving a little in the wind. */
    private void hang(Ink ink, float x0, float y0, float x1, float y1, int pattern, float[] a, float[] b, float scale, int area, float lift) {
        ink.dye(a).with(pattern, b).area(area);
        int cols = 9, rows = 12;
        float[] p = new float[cols * rows * 5];
        for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
            float s = i / (cols - 1f), t = j / (rows - 1f), sway = t * t;
            float x = U.mix(x0, x1, s) + sway * w * 0.006f * U.sin(clock * 1.1f + x0 * 0.01f), y = U.mix(y0, y1, t) + lift;
            y += w * 0.010f * U.sin(s * 9 + clock * 1.3f + x0 * 0.02f) * sway + w * 0.006f * (1 - t) * U.abs(U.sin(s * U.PI * 4));
            int o = (j * cols + i) * 5;
            p[o] = x;
            p[o + 1] = y;
            p[o + 3] = x / (w * scale);
            p[o + 4] = y / (w * scale);
        }
        ink.grid(p, cols, rows);
    }

    /** The big pale cloth of the pages, with its spear hem along the foot. */
    private void sheet(float x0, float y0, float x1, float y1, float lift) {
        float hem = w * 0.075f;
        hang(flat, x0, y0, x1, y1 - hem, 0, Livery.PALE, new float[]{0.2f, 0.3f, 0.05f}, 0.6f, 200, lift);
        // Hem: the spears stand on the edge and point up into the cloth.
        flat.dye(Livery.RED).with(4, Livery.GOLD).area(201);
        int cols = 9;
        float[] p = new float[cols * 2 * 5];
        for (int j = 0; j < 2; j++) for (int i = 0; i < cols; i++) {
            float s = i / (cols - 1f), t = 1;
            int o = (j * cols + i) * 5;
            p[o] = U.mix(x0, x1, s) + w * 0.006f * U.sin(clock * 1.1f + x0 * 0.01f);
            p[o + 1] = (j == 0 ? y1 - hem : y1) + lift + w * 0.010f * U.sin(s * 9 + clock * 1.3f + x0 * 0.02f);
            p[o + 3] = s * 3.2f;
            p[o + 4] = j == 0 ? 0.02f : 0.98f;
        }
        flat.grid(p, cols, 2);
    }

    private void rope(Paint p, float y, float lift) {
        float px = 0, py = 0;
        for (int i = 0; i <= 24; i++) {
            float s = i / 24f, x = s * w, yy = y + lift - w * 0.02f + w * 0.03f * (1 - (2 * s - 1) * (2 * s - 1));
            if (i > 0) {
                p.dye(0.1f, 0.55f, 0.15f, 1).kind(Paint.BAND, 0.2f, 0);
                p.line(px, py, x, yy, 0, w * 0.0045f, w * 0.0045f, 0, 1, 1, 1);
            }
            px = x;
            py = yy;
        }
    }

    private void title(Paint p, String s, float x, float y, float size) {
        p.dye(INK[0], INK[1], INK[2], 0.55f);
        p.text(s, x + size * 0.03f, y + size * 0.05f, size, 0.10f, 0);
        p.wax(1);
        p.text(s, x, y, size, 0.17f, 240);
        p.dye(0.05f, 0.10f, 1.05f, 1);
        p.text(s, x, y, size, 0, 0);
    }

    private static String tenths(float v) {
        int t = Math.round(v * 10);
        return t / 10 + "." + t % 10;
    }

    private int onward() {
        int next = save.open(save.race) ? save.race : save.next();
        return save.best[next] == 1 ? save.next() : next;
    }

    private void home() {
float size = Math.min(w * 0.200f, h * 0.095f), ty = Math.max(top + size * 0.95f, h * 0.135f);
        float one = size * 3.05f * size / Paint.width("Sail in", size), two = size * 3.45f * size / Paint.width("Style", size);
        title(signs, "Sail in", w * 0.5f, ty, Math.min(one, size));
        title(signs, "Style", w * 0.5f, ty + size * 1.10f, Math.min(two, size * 1.35f));
        float y = h - bottom - w * 0.49f, beat = 1 + 0.025f * U.sin(clock * 2.6f);
        int next = onward();
        seal(signs, "go", w * 0.5f, y, w * 0.155f * beat, Livery.RED, GO, next, 0, 242);
        seal(signs, "cloths", w * 0.18f, y + w * 0.04f, w * 0.095f, Livery.NIGHT, TO_MAP, 0, 0, 244);
        seal(signs, "sail", w * 0.82f, y + w * 0.04f, w * 0.095f, Livery.NIGHT, TO_KIT, 0, 0, 246);
        label("Map", w * 0.18f, y + w * 0.185f);
        label("Sail!", w * 0.5f, y + w * 0.215f);
        label("Your boat", w * 0.82f, y + w * 0.185f);
        // The turtle waits on its own stamp: a tap leads to its lessons.
        float ly = y - w * 0.235f, r = w * 0.095f * (press != null && press.what == TO_SCHOOL ? 0.9f : 1);
        buttons.add(new Button(w * 0.82f, ly, r, TO_SCHOOL, 0));
        signs.wax(1);
        signs.sign("seal", w * 0.82f, ly, 0, r * 1.16f, 0.1f, true, 0.05f, 238);
        signs.dye(Livery.SEA[0], Livery.SEA[1], Livery.SEA[2], 1);
        signs.sign("seal", w * 0.82f, ly, 0, r * 1.05f, 0.1f, true, 0, 239);
        turtle.draw(signs, w * 0.82f, ly + r * 0.06f, 0, r * 0.52f, 0.35f, true, 1);
        label("Lessons", w * 0.82f, ly + w * 0.145f);
        settings(signs, h - bottom - w * 0.12f);
    }

    private void settings(Paint p, float y) {
        float r = w * 0.036f;
        sign(p, "bell", w * 0.15f, y, r, save.sound, SOUND, 0);
        sign(p, "note", w * 0.27f, y, r, save.music, MUSIC, 0);
        sign(p, "buzz", w * 0.39f, y, r, save.buzz, BUZZ, 0);
        // How sharp the rivals are: one, two or three sails.
        buttons.add(new Button(w * 0.80f, y, r * 2.2f, EASE, 0));
        buttons.add(new Button(w * 0.565f, y, r * 1.9f, PACE, 0));
        arrows(p, w * 0.565f, y, r * 0.78f, 0.75f);
        for (int i = 0; i < 3; i++) {
            p.dye(INK[0], INK[1], INK[2], 0.75f);
            float q = 0.62f + 0.26f * i;
            p.sign("sail", w * (0.745f + i * 0.052f), y + r * (0.9f - q), 0, r * q * 1.06f, 0, true, 0.13f, 0);
            p.wax(i <= save.ease ? 1 : 0.30f);
            p.sign("sail", w * (0.745f + i * 0.052f), y + r * (0.9f - q), 0, r * q, 0, true, 0, 0);
        }
    }

    /** How fast the game runs: one, two or three arrows. */
    private void arrows(Paint p, float x, float y, float r, float rim) {
        for (int i = 0; i < 3; i++) {
            float ax = x + (i - 1) * r * 1.15f;
            if (rim > 0) {
                p.dye(INK[0], INK[1], INK[2], rim);
                p.sign("chevron", ax, y, 0, r * 1.06f, U.PI / 2, true, 0.13f, 0);
            }
            p.wax(i <= save.pace ? 1 : 0.30f);
            p.sign("chevron", ax, y, 0, r, U.PI / 2, true, 0, 0);
        }
    }

    // ---- The race's own signs -----------------------------------------------------------------------------------

    /** A little sail for the rope that tells the order. */
    private void flag(Ink ink, float x, float y, float s, Livery l, int area) {
        // A dark rim, so that a pale sail shows on pale cloth as well.
        rag(ink.dye(INK), x, y - s * 0.04f, s * 1.13f, area);
        rag(ink.dye(l.sail).with(l.sailPattern, l.sail2), x, y, s, area);
    }

    private void rag(Ink ink, float x, float y, float s, int area) {
        ink.area(area);
        float a = 0.05f * U.sin(clock * 2.2f + x * 0.01f), c = U.cos(a), t = U.sin(a);
        float[][] p = {{-0.5f, 0}, {0.5f, 0}, {0.42f, 0.62f}, {0, 1.0f}, {-0.42f, 0.62f}};
        int[] f = {0, 1, 2, 0, 2, 3, 0, 3, 4};
        for (int i : f) {
            float u = p[i][0] * s, v = p[i][1] * s;
            ink.corner(x + u * c - v * t, y + u * t + v * c, 0, 0, 0, 1, p[i][0] * 0.42f + 0.3f, p[i][1] * 0.42f);
        }
    }

    private void line(Paint p, float x0, float x1, float y, float sag) {
        float px = 0, py = 0;
        for (int i = 0; i <= 12; i++) {
            float s = i / 12f, x = U.mix(x0, x1, s), yy = y + sag * (1 - (2 * s - 1) * (2 * s - 1));
            if (i > 0) {
                p.wax(1).kind(Paint.BAND, 0.2f, 0);
                p.line(px, py, x, yy, 0, w * 0.003f, w * 0.003f, 0, 1, 1, 1);
            }
            px = x;
            py = yy;
        }
    }

    // ---- A few words ---------------------------------------------------------------------------------------------

    private String word = "", next = "";
    private float wordAge, wordShown, held, slack;

    /** What to say now: two to four words, only while a race is unwon, about the one thing that is new in it. */
    private String words() {
        Boat b = race.boats[0];
        if (fly > 0 || race.place[0] > 0) return "";
        if (b.spin > 0) return "Foul! Turn around once";
        if (race.state == Race.SAIL && race.holds(b)) return "Too early! Go back";
        if (lesson >= 0) return lessonWords();
        if (whyFor > 0 && save.coach) return why;
        if (!save.coach && number > 0) return race.state == Race.COUNT && number < 14 ? "Wait for the beads" : edge > 1.5f ? "Point the other way" : "";
        if (save.best[number] == 1) return "";
        if (race.state == Race.COUNT && number >= 12) return "Wait for the beads";
        float t = race.state == Race.SAIL ? race.time - sailedFrom : -1;
        int at = race.leg(b), last = race.course.gates.length - 1;
        if (race.state == Race.WAIT) return number == 0 ? "Hold to steer" : "";
        if (t < 0) return "";
        if (number == 0) return held < 1.5f ? "Hold to steer" : at == 0 ? "Sail through the gate" : at == last ? "Race to the finish" : "Follow the arrow";
        // The arrows of who must give way get their words the moment they show.
        if (number >= 12 && world.yield) return "Give way";
        if (number >= 12 && number < 18 && world.clear) return "Your right of way";
        if (number < 12 && stole > 0) return "You took their wind";
        if (number < 12 && slack > 1.2f) return "No wind here";
        if (edge > 1.5f) return "Point the other way";
        if (number < 9 && lost > 25) return "Follow the arrow";
        if (t > 7) return "";
        switch (number) {
            case 1: return "Zigzag up to the gate";
            case 2: return "Dark water is fast";
            case 3: return "Pale water is slow";
            case 6: return "Islands stop the wind";
            case 18: return "Ride the current";
            case 24: return "The wind keeps turning";
            case 30: return "Surf the waves";
            default: return "";
        }
    }

    /** What the turtle says in a lesson: first why, then only when to turn. */
    private String lessonWords() {
        String[] q = Lessons.SAYS[lesson];
        if (race.state == Race.WAIT) return q[0] + "\n" + q[1];
        if (race.state == Race.COUNT) return leads ? "Wait with me behind the line" : "Wait behind the line";
        if (wrong > 0.7f) return "Turn now!";
        // Held for a moment, so that the word does not flicker with the arrows.
        if (met > 0) return giving ? "Pass behind that boat" : "You go first. Sail on";
        if (sails < 5) return leads ? "Follow me!" : q[1];
        if (lesson == Lessons.CHOOSE && race.wind.later(race.boats[0].x, race.boats[0].y, 0) > 1.18f && race.left(0) > 9) return "Dark here? Stay in it!";
        if (leads && alone > 0) return "Now you! The gate is close";
        return "";
    }

    private boolean cue() { return cueAge > 0 && cueAge < 6; }

    private float sailedFrom, stole, placePop;
    private int placeHeld, lostLeg;
    private float lost, edge;
    private boolean gusty;
    private boolean wordLow;

    private void speak(float dt) {
        if (race.state != Race.SAIL) sailedFrom = race.time;
        if (show.finger) held += dt;
        // A gust that fills the sail is felt and heard as well as seen.
        boolean blown = world.surge[0] > (gusty ? 0.25f : 0.6f) && race.state == Race.SAIL && race.place[0] == 0;
        if (blown && !gusty) {
            sound.play("splash", 0.30f, 1.15f, 0);
            buzz(0.35f);
        }
        gusty = blown;
        stole -= dt;
        whyFor -= dt;
        // A new leg starts the count of how long no gate was found.
        if (race.state != Race.SAIL || race.leg(race.boats[0]) != lostLeg) lost = 0;
        else lost += dt;
        lostLeg = race.leg(race.boats[0]);
        edge = race.boats[0].bounded ? edge + dt : 0;
        placePop = Math.max(0, placePop - dt * 1.8f);
        slack = race.boats[0].lee > 0.45f && race.state == Race.SAIL ? slack + dt : 0;
        next = words();
        wordAge += dt;
        // A line stays long enough to be read, then makes way for the next.
        // Written above the boat, or under it when the boat itself is up there.
        cam.screen(race.boats[0].x, race.boats[0].y, 0, xy);
        boolean under = xy[1] < top + w * (wordLow ? 0.72f : 0.60f);
        // Nor does it stand on the hem of the cloth or on the gate to be read.
        cam.screen(cam.x, race.course.top, 0, xy);
        under |= xy[1] > top + w * 0.16f;
        Course.Gate q = race.next(race.boats[0]);
        if (q != null) {
            cam.screen(q.x, q.y, 0, xy);
            under |= U.abs(xy[1] - top - w * 0.25f) < w * (wordLow ? 0.13f : 0.08f) && xy[0] > 0 && xy[0] < w;
        }
        under |= cue();
        // What is wrong is said at once, and no longer than it is.
        boolean now = next.startsWith("Foul") || next.startsWith("Too") || next.startsWith("Turn now"), was = word.startsWith("Foul") || word.startsWith("Too") || word.startsWith("Turn now");
        boolean leave = !next.equals(word) && (wordAge > (was ? 0.7f : 1.6f) || word.isEmpty() || now) || under != wordLow && (wordAge > 4 || cue());
        if (now && leave) wordShown = Math.min(wordShown, 0.04f);
        wordShown += ((leave || word.isEmpty() ? 0 : 1) - wordShown) * U.ease(dt, 0.10f);
        if (leave && wordShown < 0.05f) {
            word = next;
            wordLow = under;
            wordAge = 0;
        }
    }

    private void saying() {
        if (word.isEmpty() || wordShown < 0.02f) return;
        String[] lines = word.split("\n");
        boolean from = save.coach && !word.startsWith("Hold") || lesson >= 0;
        float size = w * 0.056f, wide = 0, room = w * (from ? 0.72f : 0.86f);
        for (String l : lines) wide = Math.max(wide, Paint.wide(l, size));
        if (wide > room) {
            size *= room / wide;
            wide = room;
        }
        float tall = Math.max(size * (1.32f * lines.length + 0.75f), from ? w * 0.135f : 0), left = from ? w * 0.125f : 0, all = wide + left + w * 0.07f;
        float y = wordLow ? h - bottom - w * 0.30f - tall / 2 : top + w * 0.215f, x0 = w * 0.5f - all / 2, k = U.sat(wordShown * 1.15f);
        // The card unrolls from its middle; the words come once there is room for them.
        card(w * 0.5f - all / 2 * k, y, w * 0.5f + all / 2 * k, y + tall, 228);
        if (k < 0.93f) return;
        ink(signs2);
        float y1 = y + tall / 2 - size * 0.66f * lines.length;
        for (int i = 0; i < lines.length; i++) signs2.print(lines[i], x0 + left + w * 0.035f, y1 + size * (0.98f + 1.32f * i), size, 0);
        if (from) turtle.draw(signs2, x0 + w * 0.078f, y + tall / 2 + w * 0.004f, 0, w * 0.040f, 0.35f, true, 1);
    }

    private static void ink(Paint p) { p.dye(INK[0], INK[1], INK[2], 1); }

    /** A pale card of cloth for everything that has to be read. */
    private void card(float x0, float y0, float x1, float y1, int area) {
        flat2.dye(Livery.PALE).with(0, 0.10f, 0.14f, 0.03f).area(area);
        flat2.quad(x0, y0, x1, y1, x0 / (w * 0.6f), y0 / (w * 0.6f), x1 / (w * 0.6f), y1 / (w * 0.6f));
    }

    /** Breaks a sentence into lines that fit; returns the height they took. */
    private float say(Paint p, String t, float x, float y, float size, float room, int at) {
        String line = "";
        float y0 = y;
        for (String q : t.split(" ")) {
            String more = line.isEmpty() ? q : line + " " + q;
            if (!line.isEmpty() && Paint.wide(more, size) > room) {
                p.print(line, x, y, size, at);
                y += size * 1.30f;
                line = q;
            } else line = more;
        }
        p.print(line, x, y, size, at);
        return y + size * 1.30f - y0;
    }

    private static int lines(String t, float size, float room) {
        int n = 1;
        String line = "";
        for (String q : t.split(" ")) {
            String more = line.isEmpty() ? q : line + " " + q;
            if (!line.isEmpty() && Paint.wide(more, size) > room) {
                n++;
                line = q;
            } else line = more;
        }
        return n;
    }

    /** A word under a button that says where it leads. */
    private void label(String t, float x, float y) {
        float size = w * 0.040f, half = Paint.wide(t, size) / 2 + w * 0.022f;
        card(x - half, y - size * 1.10f, x + half, y + size * 0.45f, 229);
        ink(signs2);
        signs2.print(t, x, y, size, 1);
    }

    /** The turtle's words, on or off, for the page and the pause. */
    private void tips(float x0, float x1, float y) {
        float size = w * 0.046f;
        turtle.draw(signs2, x0 + w * 0.05f, y, 0, w * 0.034f, 0.35f, true, 1);
        ink(signs2);
        signs2.print("Turtle's tips", x0 + w * 0.115f, y + size * 0.35f, size, 0);
        for (int i = 0; i < 2; i++) {
            boolean lit = save.coach == (i == 0);
            float a = x1 - w * (i == 0 ? 0.285f : 0.140f), b = a + w * 0.135f;
            float[] d = lit ? i == 0 ? Livery.RED : INK : Livery.PALE;
            flat2.dye(d).area(230 + i);
            flat2.quad(a, y - w * 0.040f, b, y + w * 0.040f, 0, 0, 0.1f, 0.1f);
            if (lit) signs2.wax(1); else ink(signs2);
            signs2.print(i == 0 ? "On" : "Off", (a + b) / 2, y + size * 0.35f, size, 1);
            // Each box sets its own side, over its whole width.
            for (int k = 0; k < 2; k++) buttons.add(new Button(U.mix(a, b, 0.3f + 0.4f * k), y, w * 0.045f, COACH, i));
        }
    }

    /** The turtle's page: every lesson, to be sailed as often as one likes. */
    private void school() {
        float lift = -h * 0.3f * (float) Math.pow(1 - U.sat(pageAge / 0.35f), 3), y0 = top + w * 0.13f, x0 = w * 0.05f, x1 = w * 0.95f, y1 = h - bottom - w * 0.26f;
        rope(signs, y0, lift);
        sheet(x0, y0, x1, y1, lift);
        float size = Math.min(w * 0.082f, h * 0.045f), y = y0 + size * 1.5f + lift;
        turtle.draw(signs2, x0 + w * 0.14f, y - size * 0.1f, 0, size * 0.80f, 0.35f, true, 1);
        ink(signs2);
        signs2.print("Sailing lessons", x0 + w * 0.26f, y + size * 0.22f, size * 0.90f, 0);
        float a = y + size * 0.95f, b = y1 - w * 0.20f + lift, step = Math.min(w * 0.135f, (b - a) / Lessons.COUNT);
        for (int i = 0; i < Lessons.COUNT; i++) {
            float yy = a + step * (i + 0.5f), r = step * 0.37f, z = Math.min(w * 0.052f, step * 0.46f);
            boolean on = press != null && press.what == LEARN && press.arg == i;
            float[] d = save.learnt[i] ? Livery.RED : Livery.SEA;
            card(x0 + w * 0.04f, yy - step * 0.44f, x1 - w * 0.04f, yy + step * 0.44f, 206 + i);
            signs2.dye(d[0], d[1], d[2], 1);
            signs2.sign("seal", x0 + w * 0.11f, yy, 0, r * (on ? 0.9f : 1.08f), 0, true, 0, 0);
            signs2.wax(1);
            if (save.learnt[i]) signs2.sign("tick", x0 + w * 0.11f, yy, 0, r * 0.60f, 0, true, 0.02f, 0);
            else signs2.print("" + (i + 1), x0 + w * 0.11f, yy + z * 0.36f, z, 1);
            ink(signs2);
            signs2.print(Lessons.NAMES[i], x0 + w * 0.185f, yy + z * 0.36f, z, 0);
            signs2.dye(Livery.RED[0], Livery.RED[1], Livery.RED[2], 1);
            signs2.sign("go", x1 - w * 0.10f, yy, 0, r * 0.70f, 0, true, 0, 0);
            for (int k = 0; k < 6; k++) buttons.add(new Button(U.mix(x0 + w * 0.10f, x1 - w * 0.10f, k / 5f), yy, step * 0.42f, LEARN, i));
        }
        tips(x0 + w * 0.05f, x1 - w * 0.05f, y1 - w * 0.125f + lift);
        seal(signs2, "home", w * 0.5f, h - bottom - w * 0.125f, w * 0.085f, Livery.NIGHT, TO_HOME, 0, 0, 244);
    }

    /** After a lesson: how it went, in one line, and whether to try again. */
    private void taught() {
        float lift = -h * 0.8f * (float) Math.pow(1 - U.sat(pageAge / 0.45f), 3), y0 = h * 0.20f, x0 = w * 0.07f, x1 = w * 0.93f, y1 = y0 + w * 0.86f;
        rope(signs, y0, lift);
        sheet(x0, y0, x1, y1, lift);
        turtle.draw(signs2, w * 0.5f, y0 + w * 0.20f + lift, 0, w * 0.095f, 0.25f * U.sin(clock * 0.9f), true, 1);
        ink(signs2);
        float y = y0 + w * 0.42f + lift;
        y += say(signs2, said, w * 0.5f, y, w * 0.058f, x1 - x0 - w * 0.12f, 1);
        float[] d = faster ? Livery.RED : INK;
        signs2.dye(d[0], d[1], d[2], 1);
        signs2.print(measured, w * 0.5f, y + w * 0.035f, w * 0.050f, 1);
        float by = h - bottom - w * 0.25f;
        seal(signs2, well ? onward ? "go" : "tick" : "again", w * 0.5f, by, w * 0.145f * (1 + 0.02f * U.sin(clock * 2.6f)), Livery.RED, well ? ON : AGAIN, 0, 0, 242);
        label(well ? onward ? "To the race" : "All lessons" : "Try again", w * 0.5f, by + w * 0.215f);
        seal(signs2, well ? "again" : onward ? "go" : "tick", w * 0.18f, by + w * 0.03f, w * 0.085f, Livery.NIGHT, well ? AGAIN : ON, 0, 0, 244);
        label(well ? "Again" : onward ? "Race" : "Lessons", w * 0.18f, by + w * 0.185f);
    }

    private void hud() {
        int n = looks.length;
        float step = Math.min(w * 0.115f, w * 0.62f / n), x0 = w * 0.05f, y = top + w * 0.035f;
        line(signs, 0, w * 0.86f, y, w * 0.012f);
        // The gates still to come hang on the rope as beads; those behind are dyed.
        int gates = race.course.gates.length, behind = race.place[0] > 0 ? gates : race.leg(race.boats[0]);
        float from = x0 + step * n + w * 0.03f, gap = Math.min(w * 0.045f, (w * 0.85f - from) / gates);
        for (int i = 0; i < gates; i++) {
            float bx = w * 0.85f - gap * (gates - i - 0.4f), s = Math.min(w * 0.0135f, gap * 0.42f) * (i == behind ? 1.25f + 0.15f * U.sin(clock * 4) : 1);
            float[] d = i < behind ? Livery.RED : i == gates - 1 ? Livery.GOLD : Livery.PALE;
            signs.dye(INK[0], INK[1], INK[2], 1).kind(Paint.DISC, 0.1f, 0);
            signs.disc(bx, y + w * 0.011f, 0, s * 1.4f);
            signs.dye(d[0], d[1], d[2], 1).kind(Paint.DISC, 0.1f, 0);
            signs.disc(bx, y + w * 0.011f, 0, s);
        }
        for (int k = 0; k < 2; k++) for (int i = n - 1; i >= 0; i--) {
            // The player's flag hangs in front of the others when they change places.
            if (i == 0 != (k == 1)) continue;
            float s = (i == 0 ? 0.098f : 0.078f) * w, x = x0 + step * (slots[i] + 0.5f);
            flag(flat, x, y + w * 0.006f, s, looks[i].livery, 210 + i);
        }
        // The place one holds, as a number under one's own flag.
        if (race.state == Race.SAIL) {
            int p = 1;
            while (order[p - 1] != 0) p++;
            if (p != placeHeld) {
                placePop = placeHeld == 0 ? 0 : 1;
                placeHeld = p;
            }
            float x = x0 + step * (slots[0] + 0.5f), yy = y + w * 0.142f, big = 1 + 0.55f * U.sin(U.PI * placePop);
            signs2.wax(1);
            signs2.sign("seal", x, yy, 0, w * 0.039f * big, 0, true, 0, 0);
            float[] d = p == 1 ? Livery.RED : INK;
            signs2.dye(d[0], d[1], d[2], 1);
            signs2.sign("seal", x, yy, 0, w * 0.034f * big, 0, true, 0, 253);
            signs2.wax(1);
            signs2.text("" + p, x, yy + w * 0.0145f * big, w * 0.042f * big, 0.02f, 0);
        }
        saying();
        signs.dye(INK[0], INK[1], INK[2], 1);
        signs.sign("seal", w * 0.92f, top + w * 0.070f, 0, w * 0.050f, 0, true, 0, 251);
        signs.wax(0.95f);
        signs.sign("pause", w * 0.92f, top + w * 0.070f, 0, w * 0.028f, 0, true, 0, 0);
        if (lesson >= 0 && onward && race.place[0] == 0) {
            label("Skip", w * 0.905f, top + w * 0.182f);
        }
        if (cue()) {
            float size = w * 0.050f, wide = Paint.wide("Faster or slower", size), x = w * 0.965f - wide - w * 0.05f;
            card(x, top + w * 0.262f, w * 0.965f, top + w * 0.262f + size * 1.7f, 227);
            ink(signs2);
            signs2.print("Faster or slower", x + w * 0.025f, top + w * 0.262f + size * 1.17f, size, 0);
        }
        if (cue()) for (int k = 0; k < 2; k++) {
            float q = (clock * 0.8f + k * 0.5f) % 1;
            signs.wax(1 - q).kind(Paint.RING, 0.86f, 0);
            signs.disc(w * 0.92f, top + w * 0.190f, 0, w * (0.050f + 0.055f * q));
        }
        signs.dye(INK[0], INK[1], INK[2], 1);
        if (lesson < 0) {
            signs.sign("seal", w * 0.92f, top + w * 0.190f, 0, w * 0.050f, 0, true, 0, 252);
            arrows(signs, w * 0.92f, top + w * 0.190f, w * 0.019f, 0);
        }
        // The way to the next gate, when it lies outside the picture.
        Course.Gate q = race.next(race.boats[0]);
        if (q == null || fly > 0) return;
        cam.screen(q.x, q.y, 0, xy);
        float m = w * 0.085f, hi = top + w * (word.isEmpty() && !cue() ? 0.27f : 0.43f), lo = h - bottom - m, cx = U.clamp(xy[0], m, w - m), cy = U.clamp(xy[1], hi, lo);
        float out = Math.max(U.abs(cx - xy[0]), U.abs(cy - xy[1]));
        if (out < w * 0.04f) return;
        cam.screen(race.boats[0].x, race.boats[0].y, 0, xy);
        float bx = xy[0], by = xy[1];
        cam.screen(q.x, q.y, 0, xy);
        // Where the line from the boat to the gate leaves the picture.
        float dx = xy[0] - bx, dy = xy[1] - by, t = 1;
        if (dx > 0) t = Math.min(t, (w - m - bx) / dx); else if (dx < 0) t = Math.min(t, (m - bx) / dx);
        if (dy > 0) t = Math.min(t, (lo - by) / dy); else if (dy < 0) t = Math.min(t, (hi - by) / dy);
        cx = bx + dx * t;
        cy = by + dy * t;
        float c = U.sat((out - w * 0.04f) / (w * 0.05f)), a = (float) Math.atan2(dx, -dy), r = w * 0.052f * (0.6f + 0.4f * c);
        signs.wax(1);
        signs.sign("seal", cx, cy, 0, r * 1.18f, 0, true, 0.05f, 248);
        signs.dye(0.05f, 0.10f, 1.05f, 1);
        signs.sign("seal", cx, cy, 0, r * 1.05f, 0, true, 0, 249);
        signs.wax(1);
        signs.sign("chevron", cx, cy, 0, r * 0.52f, a, true, 0.02f, 0);
    }

    private void pausePage() {
        float lift = -h * 0.5f * (float) Math.pow(1 - U.sat(pageAge / 0.35f), 3), x0 = w * 0.08f, x1 = w * 0.92f, y0 = Math.max(top + w * 0.16f, h * 0.19f), y1 = y0 + w * 1.20f;
        rope(signs, y0, lift);
        sheet(x0, y0, x1, y1, lift);
        // In a lesson the turtle's words stand where a race shows its chart.
        if (lesson >= 0) {
            ink(signs2);
            float y = y0 + w * 0.15f + lift;
            signs2.print(Lessons.NAMES[lesson], w * 0.5f, y, w * 0.066f, 1);
            y += w * 0.10f;
            for (String l : Lessons.SAYS[lesson]) y += say(signs2, l, w * 0.5f, y, w * 0.050f, x1 - x0 - w * 0.12f, 1) + w * 0.01f;
        } else chart(signs, race.course, x0 + w * 0.08f, y0 + w * 0.05f, x1 - w * 0.08f, y0 + w * 0.50f, lift, 1);
        float y = y0 + w * 0.67f + lift;
        seal(signs2, "go", w * 0.5f, y, w * 0.120f, Livery.RED, RESUME, 0, 0, 242);
        seal(signs2, "again", w * 0.23f, y, w * 0.085f, Livery.NIGHT, AGAIN, 0, 0, 244);
        seal(signs2, lesson >= 0 && onward ? "go" : "cloths", w * 0.77f, y, w * 0.085f, Livery.NIGHT, lesson >= 0 ? ON : TO_MAP, 0, 0, 246);
        label("Go on", w * 0.5f, y + w * 0.180f);
        label("Start again", w * 0.23f, y + w * 0.150f);
        label(lesson < 0 ? "Map" : onward ? "Skip" : "Lessons", w * 0.77f, y + w * 0.150f);
        tips(x0 + w * 0.05f, x1 - w * 0.05f, y1 - w * 0.150f + lift);
        float sy = h - bottom - w * 0.14f;
        hang(flat, x0 - w * 0.03f, sy - w * 0.075f, x1 + w * 0.03f, sy + w * 0.075f, 0, Livery.NIGHT, Livery.NIGHT, 0.6f, 202, 0);
        settings(signs, sy);
    }

    // ---- The chart: a course drawn in dye on pale cloth ----------------------------------------------------------

    /** Draws a course into a frame; with tracks, how far the race's own lines have run is told by run, 0..1. */
    private void chart(Paint p, Course c, float x0, float y0, float x1, float y1, float lift, float run) {
        float minX = -c.line.half, maxX = c.line.half, minY = -8, maxY = 4;
        for (Course.Gate q : c.gates) {
            minX = Math.min(minX, q.x - q.half);
            maxX = Math.max(maxX, q.x + q.half);
            minY = Math.min(minY, q.y - 4);
            maxY = Math.max(maxY, q.y + 4);
        }
        for (Course.Island l : c.islands) {
            minX = Math.min(minX, l.x - l.r);
            maxX = Math.max(maxX, l.x + l.r);
        }
        if (at != MAP) for (int i = 0; i < tracks.length; i++) for (int k = 0; k < trackLength[i]; k += 2) {
            minX = Math.min(minX, tracks[i][k]);
            maxX = Math.max(maxX, tracks[i][k]);
            minY = Math.min(minY, tracks[i][k + 1]);
            maxY = Math.max(maxY, tracks[i][k + 1]);
        }
        float s = Math.min((x1 - x0) / (maxX - minX), (y1 - y0) / (maxY - minY));
        float ox = (x0 + x1) / 2 - (minX + maxX) / 2 * s, oy = (y0 + y1) / 2 + (minY + maxY) / 2 * s + lift, thin = w * 0.0035f;
        if (c.tide != 0) {
            p.dye(0.45f, 0.20f, 0, 0.30f).kind(Paint.BAND, 0.1f, 0);
            float hw = c.tideHalf * 0.9f * s, tx = U.clamp(ox + c.tideX * s, x0 + hw * 0.5f, x1 - hw * 0.5f);
            p.line(tx, oy - minY * s, tx, oy - maxY * s, 0, hw * 0.9f, hw * 0.9f, 0, 1, 1, 1);
            for (int i = 0; i < 4; i++) {
                float q = (i + (clock * 0.35f) % 1) / 4;
                p.wax(U.sin(q * U.PI));
                p.sign("chevron", tx, c.tide > 0 ? U.mix(oy - minY * s, oy - maxY * s, q) : U.mix(oy - maxY * s, oy - minY * s, q), 0, w * 0.018f, c.tide > 0 ? 0 : U.PI, true, 0, 0);
            }
        }
        for (Course.Island l : c.islands) {
            p.dye(0.30f, 0.85f, 0.30f, 1).kind(Paint.DISC, 0.02f, 0);
            p.disc(ox + l.x * s, oy - l.y * s, 0, l.r * s);
            p.dye(0.45f, 1.0f, 0.50f, 1).kind(Paint.DISC, 0.02f, 0);
            p.disc(ox + l.x * s, oy - l.y * s, 0, l.r * s * 0.55f);
        }
        if (at == MAP || tracks == null) {
            // The way round, as a dotted thread through the gates.
            float px = ox, py = oy;
            for (int i = 0; i < c.gates.length; i++) {
                float x = ox + c.gates[i].x * s, y = oy - c.gates[i].y * s, l = U.sqrt((x - px) * (x - px) + (y - py) * (y - py));
                p.dye(0.05f, 0.10f, 0.95f, 0.85f).kind(Paint.DOTS, 1.3f, 0);
                p.line(px, py, x, y, 0, thin * 1.5f, thin * 1.5f, -clock * 0.8f, l / (w * 0.021f) - clock * 0.8f, 1, 1);
                px = x;
                py = y;
            }
        } else for (int i = tracks.length - 1; i >= 0; i--) {
            // Only the first boat home beside one's own: the rest would be a tangle.
            if (i > 0 && i != (order[0] == 0 ? order[1] : order[0])) continue;
            float[] t = tracks[i], d = i == 0 ? Livery.RED : looks[i].livery.sail;
            if (i > 0 && d == Livery.PALE) d = looks[i].livery.sail2;
            // Both run by the same clock.
            int m = Math.min(trackLength[i], (int) (trackLength[0] * run) / 2 * 2);
            for (int k = 2; k < m; k += 2) {
                p.dye(d[0], d[1], d[2], i == 0 ? 1 : 0.55f).kind(Paint.BAND, 0.2f, 0);
                float q = i == 0 ? thin * 1.5f : thin * 0.8f;
                p.line(ox + t[k - 2] * s, oy - t[k - 1] * s, ox + t[k] * s, oy - t[k + 1] * s, 0, q, q, 0, 1, 1, 1);
            }
            if (m >= 2) {
                p.dye(d[0], d[1], d[2], 1).kind(Paint.DISC, 0.1f, 0);
                p.disc(ox + t[m - 2] * s, oy - t[m - 1] * s, 0, i == 0 ? thin * 3.4f : thin * 2.2f);
            }
        }
        if (at == MAP) {
            p.dye(0.05f, 0.10f, 1.05f, 1);
            p.sign("sail", ox, oy + 7 * s + w * 0.012f, 0, w * 0.026f, 0, true, 0, 0);
        }
        if (at == RESULT && spot >= 0) {
            spotX = ox + tracks[0][spot * 2] * s;
            spotY = oy - tracks[0][spot * 2 + 1] * s;
        }
        for (int i = -1; i < c.gates.length; i++) {
            Course.Gate q = i < 0 ? c.line : c.gates[i];
            boolean last = i == c.gates.length - 1;
            float ax = ox + q.end(0, false) * s, ay = oy - q.end(0, true) * s, bx = ox + q.end(1, false) * s, by = oy - q.end(1, true) * s;
            p.dye(INK[0], INK[1], INK[2], 1).kind(Paint.BAND, 0.2f, 0);
            p.line(ax, ay, bx, by, 0, thin, thin, 0, 1, 1, 1);
            for (int k = 0; k < 2; k++) {
                p.dye(INK[0], INK[1], INK[2], 1).kind(Paint.DISC, 0.1f, 0);
                p.disc(k == 0 ? ax : bx, k == 0 ? ay : by, 0, thin * (last ? 3.6f : 2.8f));
                p.dye(0.05f, last ? 0.9f : 0.1f, last ? 0.1f : 0.95f, i < 0 ? 0 : 1);
                p.disc(k == 0 ? ax : bx, k == 0 ? ay : by, 0, thin * (last ? 2.4f : 1.7f));
            }
        }
    }

    private void swatch(Ink ink, Paint p, int item, float x, float y, float r, boolean mine, int area) {
        Gear q = Gear.ALL[item];
        float k = mine ? 1 : 0.22f;
        float[] a = q.a, b = q.b;
        ink.dye(a[0] * k, a[1] * k, a[2] * k).with(q.pattern, b[0] * k, b[1] * k, b[2] * k).area(area);
        float s = 0.62f;
        ink.quad(x - r, y - r, x + r, y + r, 0.1f, 0.1f, 0.1f + s, 0.1f + s);
        String n = q.kind == Gear.SAIL ? "sail" : q.kind == Gear.HULL ? "hull" : "hat";
        // What it is for, stamped in the corner.
        p.dye(INK[0], INK[1], INK[2], 1).kind(Paint.DISC, 0.05f, 0);
        p.disc(x + r * 0.62f, y + r * 0.62f, 0, r * 0.42f);
        if (q.kind == Gear.WEAR) p.dye(q.c[0] * 0.5f, q.c[1] * 0.5f, q.c[2] * 0.5f, mine ? 1 : 0.5f); else p.wax(mine ? 1 : 0.5f);
        p.sign(n, x + r * 0.62f, y + r * 0.62f, 0, r * 0.30f, 0, true, 0.02f, 0);
    }

    // ---- After the race -----------------------------------------------------------------------------------------

    private void result() {
        float in = U.sat(pageAge / 0.55f), lift = -h * 0.95f * (float) Math.pow(1 - in, 3);
        int p = race.place[0], n = looks.length;
        float x0 = w * 0.07f, x1 = w * 0.93f, y0 = top + w * 0.13f, y1 = Math.min(h - bottom - w * 0.42f, y0 + w * 1.55f);
        rope(signs, y0, lift);
        sheet(x0, y0, x1, y1, lift);
        // The fleet in the order it came in, first on the left, the player's sail large.
        float step = Math.min(w * 0.145f, (x1 - x0 - w * 0.08f) / n), sx0 = w * 0.5f - step * n / 2, fy = y0 + w * 0.075f + lift;
        for (int i = 0; i < n; i++) {
            float s = order[i] == 0 ? 0.150f : 0.092f, x = sx0 + step * (i + 0.5f), wait = U.sat((pageAge - 0.5f - i * 0.10f) / 0.25f);
            if (wait > 0) flag(flat2, x, fy, s * w * (0.6f + 0.4f * wait), looks[order[i]].livery, 210 + i);
        }
        int mine = 0;
        while (order[mine] != 0) mine++;
        float mx = sx0 + step * (mine + 0.5f), my = fy + w * 0.182f, seen = U.sat((pageAge - 0.8f - mine * 0.10f) / 0.2f);
        if (seen > 0) {
            float[] d = p == 1 ? Livery.RED : p * 2 <= n ? Livery.GOLD : INK;
            signs2.dye(d[0], d[1], d[2], 1);
            signs2.sign("seal", mx, my, 0, w * 0.036f * seen, 0, true, 0, 0);
            signs2.wax(1);
            signs2.text("" + p, mx, my + w * 0.0145f, w * 0.042f * seen, 0.02f, 0);
        }
        // By how much: against the first when beaten, against the second as soon as that one is in.
        float gap = gains == null ? -1 : apart * felt / Math.max(1, race.finish[0] - sailedFrom);
        if (seen >= 1 && gap >= 0) {
            ink(signs2);
            signs2.print(tenths(Math.max(0.1f, gap)) + (p == 1 ? " s ahead" : " s behind"), w * 0.5f, y0 + w * 0.336f + lift, w * 0.054f, 1);
        }
        float under = y0 + w * 0.37f;
        if (gains != null && seen >= 1) under = reasons(p == 1, x0 + w * 0.07f, x1 - w * 0.07f, under, lift, felt / Math.max(1, race.finish[0] - sailedFrom));
        int prize = Gear.prize(number);
        boolean won = p == 1;
        if (won && number == Journey.RACES - 1) {
            // The last race of all is won.
            title(signs2, "Master of the wind", w * 0.5f, under + w * 0.08f + lift, w * 0.105f * 0.74f * w / Paint.width("Master of the wind", w * 0.105f));
            under += w * 0.11f;
        }
        float cy1 = y1 - w * 0.10f - (won ? w * 0.285f : !save.owns(prize) ? w * 0.13f : 0);
        // On a short screen the words are worth more than the chart. It waits for them, so that it need not move.
        if (seen >= 1 && cy1 - under > w * 0.24f) {
            // The two boats run their race again, and stop for a moment where it was decided.
            float all = 3.2f, t = pageAge - 1.6f, stop = spot >= 0 && gains != null ? all * spot * 2 / Math.max(2, trackLength[0]) : 1e9f, hold = 1.5f;
            float run = t < stop ? t : t < stop + hold ? stop : t - hold;
            chart(signs, race.course, x0 + w * 0.07f, under + w * 0.02f, x1 - w * 0.07f, cy1 - w * 0.02f, lift, U.sat(run / all));
            if (t > stop) {
                float q = U.sat((t - stop) / 0.3f), beat = t < stop + hold ? 1 + 0.12f * U.sin(clock * 9) : 1;
                signs2.wax(1);
                signs2.sign("star", spotX, spotY, 0, w * 0.040f * q * beat, 0, true, 0.10f, 0);
                signs2.dye(Livery.RED[0], Livery.RED[1], Livery.RED[2], 1);
                signs2.sign("star", spotX, spotY, 0, w * 0.036f * q * beat, 0, true, 0, 0);
            }
        }
        if (won) {
            // Where the words need the room the prize is hung a little smaller.
            float full = Math.min(w * 0.095f, (y1 - w * 0.085f - under) / 3.1f), r = full * (0.7f + 0.3f * U.sat((pageAge - 1.0f) / 0.3f)), y = y1 - w * 0.085f - full * 1.42f + lift;
            swatch(flat2, signs2, prize, w * 0.5f, y, r, true, 220);
            if (fresh && !worn) {
                signs2.dye(0.05f, 0.10f, 1.0f, 1).kind(Paint.DOTS, 1.2f, 0);
                for (int i = 0; i < 40; i++) {
                    float a = 2 * U.PI * i / 40 + clock * 0.4f, q = r * 1.62f + w * 0.008f * U.sin(clock * 3 + i * 2);
                    signs2.kind(Paint.DISC, 0.1f, 0);
                    signs2.disc(w * 0.5f + U.sin(a) * q, y + U.cos(a) * q, 0, w * (i % 2 == 0 ? 0.0065f : 0.004f));
                }
            }
            buttons.add(new Button(w * 0.5f, y, r * 1.3f, PRIZE, prize));
        } else if (!save.owns(prize)) swatch(flat2, signs2, prize, w * 0.5f, y1 - w * 0.150f + lift, w * 0.050f, false, 220);
        float y = h - bottom - w * 0.235f, up = h * 0.3f * (float) Math.pow(1 - U.sat((pageAge - 0.4f) / 0.35f), 3);
        boolean more = save.passed(number) && number + 1 < Journey.RACES;
        // The way on is the big one: to the next race, or once more.
        seal(signs2, more ? "go" : "again", w * 0.5f, y + up, w * 0.145f * (1 + 0.02f * U.sin(clock * 2.6f)), Livery.RED, more ? GO : AGAIN, more ? number + 1 : 0, 0, 242);
        if (more) seal(signs2, "again", w * 0.19f, y + up + w * 0.03f, w * 0.085f, Livery.NIGHT, AGAIN, 0, 0, 244);
        else seal(signs2, "sail", w * 0.19f, y + up + w * 0.03f, w * 0.085f, Livery.NIGHT, TO_KIT, 0, 0, 244);
        seal(signs2, "cloths", w * 0.81f, y + up + w * 0.03f, w * 0.085f, Livery.NIGHT, TO_MAP, 0, 0, 246);
        label(more ? "Next race" : "Again", w * 0.5f, y + up + w * 0.195f);
        label(more ? "Again" : "Your boat", w * 0.19f, y + up + w * 0.165f);
        label("Map", w * 0.81f, y + up + w * 0.165f);
    }

    private float spotX, spotY;

    /** What the boat next to the player and the player gained on each other, the weightiest first, and the turtle's tip. */
    private float reasons(boolean won, float x0, float x1, float y, float lift, float scale) {
        float size = w * 0.046f;
        ink(signs2);
        signs2.print(won ? "Why you won:" : "Why you were behind:", x0, y + size + lift, size, 0);
        flag(flat2, x1 - w * 0.035f, y + w * 0.004f + lift, w * 0.058f, looks[foe].livery, 235);
        y += size * 1.62f;
        int[] rows = Reasons.top(gains, 3, won, decided, won != ((won ? apart : -apart) - gains[Race.CREW] > 0));
        for (int i = 0; i < rows.length; i++) {
            int c = rows[i];
            boolean good = gains[c] > 0;
            float in = U.sat((pageAge - 1.2f - i * 0.25f) / 0.3f), yy = y + size + lift;
            // Every line has its place from the start, so that nothing below moves.
            y += size * 1.45f;
            if (in <= 0) continue;
            float[] d = good ? Livery.RED : INK;
            if (c == decided) {
                signs2.dye(Livery.RED[0], Livery.RED[1], Livery.RED[2], in);
                signs2.sign("star", x0 + w * 0.020f, yy - size * 0.34f, 0, w * 0.027f, 0, true, 0, 0);
            }
            signs2.dye(d[0], d[1], d[2], in);
            String s = (good ? "+" : "-") + tenths(Math.max(0.1f, U.abs(gains[c]) * scale)) + " s", t = good ? Reasons.gain(c, race, foe) : Reasons.loss(c, race, foe);
            signs2.print(t, x0 + w * 0.058f, yy, Math.min(size, size * (x1 - x0 - w * 0.075f - Paint.wide(s, size)) / Paint.wide(t, size)), 0);
            signs2.print(s, x1, yy, size, 2);
        }
        float rest = won ? apart : -apart;
        for (int c : rows) rest -= gains[c];
        if (rows.length > 0 && U.abs(rest) * scale >= 1) {
            // So that the count adds up to the seconds between the two boats.
            signs2.dye(INK[0], INK[1], INK[2], 0.8f * U.sat((pageAge - 1.2f - rows.length * 0.25f) / 0.3f));
            signs2.print("All the rest", x0 + w * 0.058f, y + size * 0.85f + lift, size * 0.82f, 0);
            signs2.print((rest > 0 ? "+" : "-") + tenths(U.abs(rest) * scale) + " s", x1, y + size * 0.85f + lift, size * 0.82f, 2);
            y += size * 1.2f;
        }
        if (rows.length == 0) {
            ink(signs2);
            signs2.print("So close! Nothing between you.", x0, y + size + lift, size, 0);
            y += size * 1.45f;
        }
        y += w * 0.018f;
        if (!save.coach || tip < 0 || won && number == Journey.RACES - 1) return y;
        int n = Reasons.lesson(tip);
        float small = w * 0.043f, room = x1 - x0 - w * (n >= 0 ? 0.315f : 0.12f);
        int lines = lines(Reasons.tip(tip), small, room);
        float tall = Math.max(w * 0.115f, small * (1.30f * lines + 0.75f));
        card(x0 - w * 0.025f, y + lift, x1 + w * 0.025f, y + tall + lift, 236);
        turtle.draw(signs2, x0 + w * 0.040f, y + tall / 2 + lift, 0, w * 0.037f, 0.35f, true, 1);
        ink(signs2);
        say(signs2, Reasons.tip(tip), x0 + w * 0.105f, y + tall / 2 - small * (0.65f * lines - 1.0f) + lift, small, room, 0);
        if (n >= 0) {
            // The lesson that practises it is one tap away.
            float a = x1 - w * 0.195f, yy = y + tall / 2 + lift, k = press != null && press.what == LEARN ? 0.004f : 0;
            flat2.dye(Livery.SEA).area(237);
            flat2.quad(a + w * k, yy - w * (0.036f - k), x1 + w * (0.005f - k), yy + w * (0.036f - k), 0, 0, 0.1f, 0.1f);
            signs2.wax(1);
            signs2.print("Try it", (a + x1 + w * 0.005f) / 2, yy + small * 0.35f, small * 0.95f, 1);
            buttons.add(new Button(a + w * 0.05f, yy, w * 0.06f, LEARN, n));
            buttons.add(new Button(x1 - w * 0.05f, yy, w * 0.06f, LEARN, n));
        }
        return y + tall;
    }

    // ---- The map: one cloth for every sea -----------------------------------------------------------------------

    private static final String[] MOTIFS = {"fish", "turtle", "lotus", "ray", "bird", "fish"};
    /** The race whose chart each sea's cloth shows. */
    private final int[] lookAt = new int[Journey.SEAS];
    private final Race[] look = new Race[Journey.SEAS];

    private int furthest(int s) {
        int n = s * Journey.EACH, end = n + Journey.EACH;
        for (int r = n; r < end; r++) if (save.open(r)) n = r;
        return n;
    }

    private void map() {
        float lift = -h * 0.3f * (float) Math.pow(1 - U.sat(pageAge / 0.35f), 3), y0 = top + w * 0.16f;
        rope(signs, y0, lift);
        for (int s = 0; s < Journey.SEAS; s++) if (U.abs(s - seaAt) < 0.97f) seaCloth(s, y0, lift);
        // The six seas, for a tap instead of a swipe.
        float by = h - bottom - w * 0.345f;
        for (int i = 0; i < 6; i++) {
            float x = w * (0.20f + 0.12f * i), near = U.sat(1 - U.abs(i - seaAt));
            boolean open = save.open(i * 6);
            buttons.add(new Button(x, by, w * 0.045f, SEA, i));
            signs2.dye(INK[0], INK[1], INK[2], 0.6f);
            signs2.sign(MOTIFS[i], x, by, 0, w * (0.036f + 0.016f * near), i == 5 ? -0.5f : 0, true, 0.13f, 0);
            signs2.wax(U.mix(open ? 0.75f : 0.35f, 1, near));
            signs2.sign(MOTIFS[i], x, by, 0, w * (0.034f + 0.016f * near), i == 5 ? -0.5f : 0, true, 0, 0);
        }
        float gy = h - bottom - w * 0.165f;
        // A closed race leaves the stamp undyed.
        if (save.open(number)) seal(signs2, "go", w * 0.5f, gy, w * 0.125f * (1 + 0.02f * U.sin(clock * 2.6f)), Livery.RED, GO, number, 0, 242);
        else seal(signs2, "go", w * 0.5f, gy, w * 0.110f, SHUT, 0, 0, 0, 242);
        seal(signs2, "home", w * 0.17f, gy + w * 0.03f, w * 0.080f, Livery.NIGHT, TO_HOME, 0, 0, 244);
        seal(signs2, "sail", w * 0.83f, gy + w * 0.03f, w * 0.080f, Livery.NIGHT, TO_KIT, 0, 0, 246);
    }

    private void seaCloth(int s, float y0, float lift) {
        boolean here = s == sea;
        int show = here ? number : furthest(s);
        if (look[s] == null || lookAt[s] != show * 3 + save.ease) {
            look[s] = Journey.make(show, save.ease);
            lookAt[s] = show * 3 + save.ease;
        }
        float slide = (s - seaAt) * w * 1.05f, x0 = w * 0.06f + slide, x1 = w * 0.94f + slide, y1 = h - bottom - w * 0.42f;
        sheet(x0, y0, x1, y1, lift);
        float cx = (x0 + x1) / 2, y = y0 + w * 0.145f + lift;
        signs.dye(INK[0], INK[1], INK[2], 1);
        signs.text(Journey.NAMES[s], cx, y, w * 0.092f, 0, 0);
        // Six medals on a wave.
        float r = w * 0.052f, my = y + w * 0.135f, px = 0, py = 0;
        for (int i = 0; i < 6; i++) {
            int n = s * 6 + i;
            float x = U.mix(x0 + w * 0.09f, x1 - w * 0.09f, i / 5f), yy = my + w * 0.022f * (i % 2 == 0 ? -1 : 1);
            if (i > 0) {
                float l = U.sqrt((x - px) * (x - px) + (yy - py) * (yy - py));
                signs.dye(INK[0], INK[1], INK[2], save.open(n) ? 0.9f : 0.3f).kind(Paint.DOTS, 1.3f, 0);
                signs.line(px, py, x, yy, 0, w * 0.004f, w * 0.004f, 0, l / (w * 0.02f), 1, 1);
            }
            px = x;
            py = yy;
        }
        for (int i = 0; i < 6; i++) {
            int n = s * 6 + i;
            float x = U.mix(x0 + w * 0.09f, x1 - w * 0.09f, i / 5f), yy = my + w * 0.022f * (i % 2 == 0 ? -1 : 1), q = n == show ? r * 1.18f : r;
            boolean open = save.open(n);
            int best = save.best[n];
            float[] d = best == 1 ? Livery.RED : best > 0 ? Livery.GOLD : open ? Livery.SEA : Livery.PALE;
            if (here) buttons.add(new Button(x, yy, r, PICK, n));
            if (n == show) {
                signs.dye(INK[0], INK[1], INK[2], 1).kind(Paint.RING, 0.90f, 0);
                signs.disc(x, yy, 0, q * 1.36f);
            }
            signs.dye(INK[0], INK[1], INK[2], open ? 1 : 0.45f);
            signs.sign("seal", x, yy, 0, q * 1.12f, 0, true, 0.03f, 0);
            signs.dye(d[0], d[1], d[2], 1);
            signs.sign("seal", x, yy, 0, q * 1.04f, 0, true, 0, 0);
            if (best == 1) {
                signs.wax(1);
                signs.sign("star", x, yy, 0, q * 0.62f, 0, true, 0, 0);
            } else {
                if (open) signs.wax(1); else signs.dye(INK[0], INK[1], INK[2], 0.45f);
                signs.text("" + (i + 1), x, yy + q * 0.40f, q * 1.15f, 0.02f, 0);
            }
        }
        // What the chosen race is like: its course, who sails, what can be won.
        float cy0 = my + w * 0.13f, cy1 = y1 - w * 0.30f + lift;
        chart(signs, look[s].course, x0 + w * 0.09f, cy0, x1 - w * 0.09f, cy1, 0, 1);
        float fy = y1 - w * 0.245f + lift;
        int n = look[s].boats.length;
        for (int i = 0; i < n; i++) flag(flat2, x0 + w * 0.10f + i * w * 0.082f, fy, w * (i == 0 ? 0.095f : 0.070f), i == 0 ? livery() : Livery.RIVALS[(i - 1 + s) % 5], 210 + i);
        swatch(flat2, signs2, Gear.prize(show), x1 - w * 0.135f, fy + w * 0.055f, w * 0.062f, true, 220);
        if (save.best[show] == 1) {
            signs2.wax(1);
            signs2.sign("tick", x1 - w * 0.15f, fy + w * 0.045f, 0, w * 0.055f, 0, true, 0.12f, 0);
            signs2.dye(0.05f, 0.10f, 1.05f, 1);
            signs2.sign("tick", x1 - w * 0.15f, fy + w * 0.045f, 0, w * 0.050f, 0, true, 0, 0);
        }
    }

    // ---- The chest: sails, hulls and clothes ---------------------------------------------------------------------

    private void kit() {
        float lift = h * 0.4f * (float) Math.pow(1 - U.sat(pageAge / 0.35f), 3), x0 = w * 0.05f, x1 = w * 0.95f, y0 = h * 0.475f, y1 = h - bottom - w * 0.20f;
        rope(signs, y0, lift);
        sheet(x0, y0, x1, y1, lift);
        String[] tabs = {"sail", "hull", "hat"};
        for (int i = 0; i < 3; i++) {
            float x = w * (0.30f + 0.20f * i), y = y0 + w * 0.095f + lift, r = w * (i == kind ? 0.062f : 0.046f);
            buttons.add(new Button(x, y, w * 0.07f, KIND, i));
            float[] d = i == kind ? Livery.RED : INK;
            signs.dye(d[0], d[1], d[2], i == kind ? 1 : 0.55f);
            signs.sign(tabs[i], x, y, 0, r, 0, true, 0, 0);
        }
        if (tryOn >= 0) {
            // Held up before it is won: the race that gives it.
            int r = Gear.race(tryOn), s6 = r / Journey.EACH;
            float x = x1 - w * 0.10f, y = y0 - w * 0.11f - lift;
            buttons.add(new Button(x, y, w * 0.08f, SEEK, r));
            signs.wax(1);
            signs.sign(MOTIFS[s6], x - w * 0.085f, y, 0, w * 0.050f, s6 == 5 ? -0.5f : 0, true, 0, 0);
            signs.wax(1);
            signs.sign("seal", x + w * 0.025f, y, 0, w * 0.064f, 0, true, 0.03f, 0);
            signs.dye(Livery.RED[0], Livery.RED[1], Livery.RED[2], 1);
            signs.sign("seal", x + w * 0.025f, y, 0, w * 0.058f, 0, true, 0, 0);
            signs.wax(1);
            signs.text("" + (r % Journey.EACH + 1), x + w * 0.025f, y + w * 0.023f, w * 0.066f, 0.02f, 0);
        }
        int count = 0;
        for (Gear q : Gear.ALL) if (q.kind == kind) count++;
        int cols = count > 15 ? 5 : 4, rows = (count + cols - 1) / cols;
        float room = y1 - w * 0.10f - (y0 + w * 0.17f), cell = Math.min((x1 - x0 - w * 0.06f) / cols, room / rows), i0 = w * 0.5f - cell * cols / 2;
        int i = 0;
        for (int n = 0; n < Gear.ALL.length; n++) {
            if (Gear.ALL[n].kind != kind) continue;
            float x = i0 + cell * (i % cols + 0.5f), y = y0 + w * 0.17f + cell * (i / cols + 0.5f) + lift, r = cell * 0.40f;
            boolean mine = save.owns(n), on = save.worn[kind] == n;
            if (on || tryOn == n) {
                signs.dye(0.05f, 0.10f, 1.05f, 1).kind(Paint.BAND, 0.02f, 0);
                signs.line(x - r * 1.17f, y, x + r * 1.17f, y, 0, r * 1.17f, r * 1.17f, 0, 1, 1, 1);
            }
            swatch(flat2, signs2, n, x, y, r, mine, 206 + i % 30);
            buttons.add(new Button(x, y, cell * 0.48f, WEAR, n));
            i++;
        }
        float gy = h - bottom - w * 0.10f;
        seal(signs2, "home", w * 0.17f, gy, w * 0.075f, Livery.NIGHT, TO_HOME, 0, 0, 244);
        seal(signs2, "cloths", w * 0.83f, gy, w * 0.075f, Livery.NIGHT, TO_MAP, 0, 0, 246);
        seal(signs2, "go", w * 0.5f, gy - w * 0.01f, w * 0.095f, Livery.RED, GO, save.open(number) ? number : save.next(), 0, 242);
    }
}
